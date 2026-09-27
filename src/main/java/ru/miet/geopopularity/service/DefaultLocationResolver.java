package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;
import ru.miet.geopopularity.util.AppErrLog;

/**
 * Реализация LocationResolver с логированием ошибок.
 */
public class DefaultLocationResolver implements LocationResolver {
    
    private final IpValidator ipValidator;
    private final IpGeocoder ipGeocoder;
    private final AddressGeocoder addressGeocoder;
    private final AppErrLog errLog; // Добавляем логгер
    
    private static final double MATCH_THRESHOLD_METERS = 50_000.0;

    // Конструктор с логгером
    public DefaultLocationResolver(IpValidator ipValidator, 
                                    IpGeocoder ipGeocoder, 
                                    AddressGeocoder addressGeocoder,
                                    AppErrLog errLog) {
        this.ipValidator = ipValidator;
        this.ipGeocoder = ipGeocoder;
        this.addressGeocoder = addressGeocoder;
        this.errLog = errLog;
    }

    // Старый конструктор (для обратной совместимости с тестами)
    public DefaultLocationResolver(IpValidator ipValidator, 
                                    IpGeocoder ipGeocoder, 
                                    AddressGeocoder addressGeocoder) {
        this(ipValidator, ipGeocoder, addressGeocoder, null);
    }

    @Override
    public GeoLocation resolve(DataPacket packet) {
        GeoLocation fromIp = null;
        GeoLocation fromAddress = null;

        try {
            // 1. Пробуем определить по IP
            if (packet.ipAddress() != null && ipValidator.isValid(packet.ipAddress())) {
                fromIp = ipGeocoder.geocode(packet.ipAddress());
            }

            // 2. Пробуем определить по адресу
            if (packet.rawAddress() != null && !packet.rawAddress().isBlank()) {
                fromAddress = addressGeocoder.geocode(packet.rawAddress());
            }

            // 3. Разрешаем конфликт
            if (fromIp != null && fromAddress != null) {
                double distance = calculateDistance(
                        fromIp.latitude(), fromIp.longitude(),
                        fromAddress.latitude(), fromAddress.longitude()
                );

                if (distance <= MATCH_THRESHOLD_METERS) {
                    return fromAddress.withSource(LocationSource.IP_AND_ADDRESS_MATCH);
                } else {
                    // Логируем конфликт через AppErrLog
                    String conflictMsg = "Конфликт геолокации: IP=" + fromIp.city() + 
                                        ", Адрес=" + fromAddress.city();
                    if (errLog != null) {
                        errLog.addErrWithLog(new Exception(conflictMsg));
                    }
                    System.out.println("️ " + conflictMsg);
                    return fromAddress.withSource(LocationSource.IP_AND_ADDRESS_CONFLICT);
                }
            } else if (fromAddress != null) {
                return fromAddress.withSource(LocationSource.FROM_ADDRESS);
            } else if (fromIp != null) {
                return fromIp.withSource(LocationSource.FROM_IP);
            }

            return GeoLocation.unknown();
            
        } catch (Exception e) {
            // Обрабатываем критические ошибки через AppErrLog
            if (errLog != null) {
                errLog.addErrWithLog(e);
                errLog.showErrText(e);
            }
            return GeoLocation.unknown();
        }
    }

    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6_371_000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
package ru.miet.geopopularity.util;

import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;

/**
 * Маппер между GeoLocation из simulator и GeoLocation из dto.
 * Позволяет использовать данные симулятора в бизнес-логике.
 * Демонстрирует обработку исключений при маппинге (требование ЛР 3).
 */
public class GeoLocationMapper {

    /**
     * Конвертирует simulator.GeoLocation в dto.GeoLocation.
     * Используется при интеграции сгенерированных данных с бизнес-логикой.
     * 
     * @param simLocation локация из симулятора
     * @param errLog логгер для обработки ошибок (может быть null)
     * @return локация в формате dto, или null при ошибке
     */
    public static GeoLocation fromSimulator(simulator.GeoLocation simLocation, AppErrLog errLog) {
        try {
            // Проверяем входные данные
            if (simLocation == null) {
                throw new IllegalArgumentException("simLocation не может быть null");
            }
            
            if (simLocation.city() == null || simLocation.city().isBlank()) {
                throw new IllegalArgumentException("Город не может быть пустым");
            }

            return new GeoLocation(
                    simLocation.country(),
                    simLocation.region(),
                    null, // district не используется в симуляторе
                    simLocation.city(),
                    null, // building не используется в симуляторе
                    simLocation.latitude(),
                    simLocation.longitude(),
                    LocationSource.FROM_IP // По умолчанию считаем, что локация получена по IP
            );
        } catch (Exception e) {
            // Если передан логгер, логируем ошибку
            if (errLog != null) {
                errLog.addErrWithLog(e);
                errLog.showErrText(e);
            }
            return null;
        }
    }

    /**
     * Перегруженная версия без логгера (для обратной совместимости).
     */
    public static GeoLocation fromSimulator(simulator.GeoLocation simLocation) {
        return fromSimulator(simLocation, null);
    }

    /**
     * Конвертирует dto.GeoLocation в simulator.GeoLocation.
     * Используется при сохранении результатов в CSV/PostgreSQL.
     * 
     * @param dtoLocation локация в формате dto
     * @return локация в формате симулятора
     */
    public static simulator.GeoLocation toSimulator(GeoLocation dtoLocation) {
        if (dtoLocation == null) {
            throw new IllegalArgumentException("dtoLocation не может быть null");
        }
        
        return new simulator.GeoLocation(
                dtoLocation.country(),
                dtoLocation.region(),
                dtoLocation.city(),
                dtoLocation.latitude(),
                dtoLocation.longitude(),
                0, // population не известен в dto
                false // urban не известен в dto
        );
    }
}
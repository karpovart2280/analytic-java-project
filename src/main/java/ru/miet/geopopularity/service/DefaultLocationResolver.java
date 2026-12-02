package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;
import ru.miet.geopopularity.util.AppErrLog;
import ru.miet.geopopularity.util.DistanceCalculator;

public class DefaultLocationResolver implements LocationResolver {
    
    private final IpValidator ipValidator;
    private final IpGeocoder ipGeocoder;
    private final AddressGeocoder addressGeocoder;
    private final AppErrLog errLog;
    
    private double conflictThresholdMeters = 50_000.0;

    public void setConflictThresholdMeters(double meters) {
        this.conflictThresholdMeters = meters;
    }

    public DefaultLocationResolver(IpValidator ipValidator, 
                                    IpGeocoder ipGeocoder, 
                                    AddressGeocoder addressGeocoder,
                                    AppErrLog errLog) {
        this.ipValidator = ipValidator;
        this.ipGeocoder = ipGeocoder;
        this.addressGeocoder = addressGeocoder;
        this.errLog = errLog;
    }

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
            if (packet.ipAddress() != null && ipValidator.isValid(packet.ipAddress())) {
                fromIp = ipGeocoder.geocode(packet.ipAddress());
            }

            if (packet.rawAddress() != null && !packet.rawAddress().isBlank()) {
                fromAddress = addressGeocoder.geocode(packet.rawAddress());
            }

            if (fromIp != null && fromAddress != null) {
                double distance = DistanceCalculator.calculateDistanceInMeters(
                        fromIp.latitude(), fromIp.longitude(),
                        fromAddress.latitude(), fromAddress.longitude()
                );

                if (distance <= conflictThresholdMeters) {
                    return fromAddress.withSource(LocationSource.IP_AND_ADDRESS_MATCH);
                } else {
                    return fromAddress.withSource(LocationSource.IP_AND_ADDRESS_CONFLICT);
                }
            }
            
            if (fromAddress != null) {
                return fromAddress.withSource(LocationSource.FROM_ADDRESS);
            }
            
            if (fromIp != null) {
                return fromIp.withSource(LocationSource.FROM_IP);
            }

            return GeoLocation.unknown();
            
        } catch (Exception e) {
            if (errLog != null) {
                errLog.addErrWithLog(e);
            }
            return GeoLocation.unknown();
        }
    }
}
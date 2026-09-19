package simulator;

public interface GeoIpResolver {

    GeoLocation resolve(String ipAddress);
}

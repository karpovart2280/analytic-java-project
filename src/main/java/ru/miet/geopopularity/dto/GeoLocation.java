package ru.miet.geopopularity.dto;

public record GeoLocation(
        String country,
        String region,
        String district,
        String city,
        String building,
        double latitude,
        double longitude,
        LocationSource source
) {
    public GeoLocation withSource(LocationSource newSource) {
        return new GeoLocation(country, region, district, city, building, 
                               latitude, longitude, newSource);
    }

    public static GeoLocation unknown() {
        return new GeoLocation("Unknown", "Unknown", "Unknown", "Unknown", 
                               null, 0.0, 0.0, LocationSource.UNKNOWN);
    }
}

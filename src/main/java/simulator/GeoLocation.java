package simulator;

public record GeoLocation(
        String country,
        String region,
        String city,
        double latitude,
        double longitude,
        int population,
        boolean urban
) {
}

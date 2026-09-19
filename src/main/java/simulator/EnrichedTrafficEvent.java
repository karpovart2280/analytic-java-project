package simulator;

import java.time.LocalDateTime;

public record EnrichedTrafficEvent(
        LocalDateTime timestamp,
        String ipAddress,
        GeoLocation location,
        int trafficVolume,
        boolean productUsed
) {
}

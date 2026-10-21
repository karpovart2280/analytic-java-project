package ru.miet.geopopularity.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record DataPacket(
        String appKey,           // ключ компании
        String deviceId,         // UUID устройства
        String ipAddress,        // временный IP
        String rawAddress,       // адрес от клиента (может быть null)
        Map<String, Integer> moduleUsage, // метрики: {"calculator": 45}
        LocalDateTime timestamp,
        int trafficVolume,
        boolean productUsed,
        List<ProductInteraction> productInteractions
) {
    public DataPacket {
        productInteractions = List.copyOf(productInteractions);
    }

    public DataPacket(
            String appKey,
            String deviceId,
            String ipAddress,
            String rawAddress,
            Map<String, Integer> moduleUsage,
            LocalDateTime timestamp,
            int trafficVolume,
            boolean productUsed
    ) {
        this(appKey, deviceId, ipAddress, rawAddress, moduleUsage, timestamp, trafficVolume, productUsed, List.of());
    }

    public DataPacket(
            String appKey,
            String deviceId,
            String ipAddress,
            String rawAddress,
            Map<String, Integer> moduleUsage
    ) {
        this(appKey, deviceId, ipAddress, rawAddress, moduleUsage, null, 0, false, List.of());
    }
}
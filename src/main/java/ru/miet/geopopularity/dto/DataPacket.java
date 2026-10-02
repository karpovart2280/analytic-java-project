package ru.miet.geopopularity.dto;

import java.util.Map;

public record DataPacket(
        String appKey,           // ключ компании
        String deviceId,         // UUID устройства
        String ipAddress,        // временный IP
        String rawAddress,       // адрес от клиента (может быть null)
        Map<String, Integer> moduleUsage // метрики: {"calculator": 45}
) {}
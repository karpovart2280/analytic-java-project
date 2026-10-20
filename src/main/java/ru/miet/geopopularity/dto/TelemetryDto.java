package ru.miet.geopopularity.dto;

import java.util.Map;

public record TelemetryDto(
    String appKey,              // Ключ компании (принадлежность)
    String deviceId,            // Хэшированный ID устройства
    String ipHash,              // Хэшированный IP (для приватности)
    String rawAddress,          // Сырой адрес от пользователя (может быть null)
    String resolvedCity,        // Город, который мы определили (при конфликте - из адреса!)
    String resolvedRegion,      // Регион
    double latitude,            // Широта для теплокарты
    double longitude,           // Долгота для теплокарты
    String scenario,            // "SUCCESS", "IP_ONLY", "ADDRESS_ONLY", "CONFLICT_TRUSTED_ADDRESS"
    Map<String, Integer> moduleUsage, // Активность модулей
    String timestamp            // Время события в формате ISO-8601
) {}
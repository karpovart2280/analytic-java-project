package ru.miet.geopopularity.dto;

/**
 * DTO для передачи данных на веб-фронтенд.
 * Содержит только то, что нужно для отображения теплокарты и статистики.
 */
public record TelemetryDto(
    String userId,              // Хэш пользователя (вместо deviceId)
    String appKey,              // Ключ компании
    String region,              // Регион
    String city,                // Город
    double latitude,            // Широта для теплокарты
    double longitude,           // Долгота для теплокарты
    String clothingCategory,    // Категория: ШУБА, ПАНАМКА, ФУТБОЛКА...
    String season,              // ЗИМА / ЛЕТО / МЕЖСЕЗОН
    int priceRub,               // Цена за единицу
    int quantity,               // Количество
    String scenario,            // SUCCESS / IP_ONLY / ADDRESS_ONLY / CONFLICT
    String timestamp            // Время события ISO-8601
) {}
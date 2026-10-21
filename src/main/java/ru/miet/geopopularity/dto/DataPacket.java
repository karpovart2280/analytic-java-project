package ru.miet.geopopularity.dto;

import java.util.Map;

/**
 * Протокол передачи данных от стороннего приложения
 * Теперь включает данные о покупках одежды.
 */
public record DataPacket(
    String appKey,              // Ключ компании (принадлежность)
    String deviceId,            // Уникальный ID устройства (будет использоваться как userId)
    String ipAddress,           // IP-адрес (для геокодирования и бана)
    String rawAddress,          // Сырой адрес
    Map<String, Integer> moduleUsage, // Активность модулей
    
    String clothingCategory,    // Например: "ШУБА", "ПАНАМКА", "ФУТБОЛКА"
    String season,              // "ЗИМА", "ЛЕТО", "МЕЖСЕЗОН"
    int priceRub,               // Цена за единицу
    int quantity                // Количество в покупке
) {
    // Конструктор для обратной совместимости (если где-то используется старый)
    public DataPacket(String appKey, String deviceId, String ipAddress, String rawAddress, Map<String, Integer> moduleUsage) {
        this(appKey, deviceId, ipAddress, rawAddress, moduleUsage, "НЕИЗВЕСТНО", "МЕЖСЕЗОН", 0, 1);
    }
    
    public int totalAmount() {
        return priceRub * quantity;
    }
}
package ru.miet.geopopularity.dto;

import java.time.LocalDateTime;

/**
 * Запись о продаже одежды — основная транзакционная сущность.
 * Каждая запись = одна покупка от одного пользователя в одном городе.
 */
public record ClothingSale(
    LocalDateTime timestamp,    // Время покупки
    String ipHash,              // Хэш IP (для приватности + бана)
    String appKey,              // Ключ компании-покупателя
    String region,              // Регион (Краснодарский край)
    String city,                // Город (Краснодар)
    double latitude,            // Широта для теплокарты
    double longitude,           // Долгота для теплокарты
    String clothingCategory,    // Категория: ШУБА, ПАНАМКА, ФУТБОЛКА...
    String season,              // ЗИМА / ЛЕТО / МЕЖСЕЗОН
    int priceRub,               // Цена за единицу в рублях
    int quantity                // Количество единиц в покупке
) {
    /** Общая сумма покупки */
    public int totalAmount() {
        return priceRub * quantity;
    }
}
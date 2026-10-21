package ru.miet.geopopularity.dto;

import java.util.Map;

/**
 * Агрегированные данные по городу для теплокарты.
 * Обновляется в реальном времени при обработке новых продаж.
 */
public record CityHeatData(
    String city,
    String region,
    double latitude,
    double longitude,
    Map<String, Integer> categoryCounts,  // "ПАНАМКА" → 150, "ШУБА" → 12
    int totalSales,                        // Всего покупок
    int totalRevenue                       // Общая выручка в рублях
) {
    /** Получить количество продаж конкретной категории */
    public int getCategoryCount(String category) {
        return categoryCounts.getOrDefault(category, 0);
    }

    /** Самая популярная категория в городе */
    public String topCategory() {
        return categoryCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("НЕИЗВЕСТНО");
    }
}
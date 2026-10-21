package ru.miet.geopopularity.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SuspiciousActivityDetector {

    // История покупок по IP: ipHash → список категорий
    private final Map<String, List<String>> recentPurchases = new ConcurrentHashMap<>();

    public enum RiskLevel { LOW, MEDIUM, HIGH }

    public record SuspiciousEvent(String ipHash, RiskLevel risk, String reason) {}

    // Категории зимней одежды
    private static final List<String> WINTER_ITEMS = List.of(
        "ШУБА", "ПУХОВИК", "ШАПКА-УШАНКА", "ВАЛЕНКИ", "ТЕРМОБЕЛЬЁ", "ШАРФ", "ПЕРЧАТКИ"
    );

    // Категории летней одежды
    private static final List<String> SUMMER_ITEMS = List.of(
        "ПАНАМКА", "ФУТБОЛКА", "ШОРТЫ", "САНДАЛИИ", "КУПАЛЬНИК", "МАЙКА"
    );

    // Дорогие товары (потенциальная перепродажа)
    private static final List<String> EXPENSIVE_ITEMS = List.of(
        "ШУБА", "ПУХОВИК", "ПАЛЬТО", "САПОГИ"
    );

    public Optional<SuspiciousEvent> analyze(String ipHash, String category, String season) {
        recentPurchases.computeIfAbsent(ipHash, k -> new ArrayList<>()).add(category);

        // Ограничиваем историю
        List<String> history = recentPurchases.get(ipHash);
        if (history.size() > 50) history.remove(0);

        // Паттерн 1: Зима + Лето одновременно (аномалия)
        boolean hasWinter = history.stream().anyMatch(this::isWinterItem);
        boolean hasSummer = history.stream().anyMatch(this::isSummerItem);

        if (hasWinter && hasSummer) {
            return Optional.of(new SuspiciousEvent(ipHash, RiskLevel.HIGH,
                "Одновременная покупка зимней и летней одежды"));
        }

        // Паттерн 2: Много одинаковых дорогих товаров (перепродажа?)
        long expensiveCount = history.stream()
            .filter(this::isExpensiveItem)
            .count();

        if (expensiveCount > 10) {
            return Optional.of(new SuspiciousEvent(ipHash, RiskLevel.MEDIUM,
                "Много дорогих покупок (возможна перепродажа)"));
        }

        return Optional.empty();
    }

    private boolean isWinterItem(String category) {
        return WINTER_ITEMS.contains(category.toUpperCase());
    }

    private boolean isSummerItem(String category) {
        return SUMMER_ITEMS.contains(category.toUpperCase());
    }

    private boolean isExpensiveItem(String category) {
        return EXPENSIVE_ITEMS.contains(category.toUpperCase());
    }
}
package ru.miet.geopopularity.util;

import java.util.List;
import java.util.Map;

public class ClothingCatalog {

    public enum Season { WINTER, SUMMER, OFF_SEASON }

    public record ClothingItem(String name, Season season, int basePriceRub) {}

    // Зимняя одежда
    private static final List<ClothingItem> WINTER_ITEMS = List.of(
        new ClothingItem("ШУБА", Season.WINTER, 80000),
        new ClothingItem("ПУХОВИК", Season.WINTER, 25000),
        new ClothingItem("ШАПКА-УШАНКА", Season.WINTER, 2500),
        new ClothingItem("ВАЛЕНКИ", Season.WINTER, 3500),
        new ClothingItem("ТЕРМОБЕЛЬЁ", Season.WINTER, 4000)
    );

    // Летняя одежда
    private static final List<ClothingItem> SUMMER_ITEMS = List.of(
        new ClothingItem("ПАНАМКА", Season.SUMMER, 1500),
        new ClothingItem("ФУТБОЛКА", Season.SUMMER, 1200),
        new ClothingItem("ШОРТЫ", Season.SUMMER, 2000),
        new ClothingItem("САНДАЛИИ", Season.SUMMER, 3500),
        new ClothingItem("КУПАЛЬНИК", Season.SUMMER, 2500)
    );

    // Межсезон
    private static final List<ClothingItem> OFF_SEASON_ITEMS = List.of(
        new ClothingItem("КУРТКА-ВЕТРОВКА", Season.OFF_SEASON, 8000),
        new ClothingItem("ДЖИНСЫ", Season.OFF_SEASON, 4500),
        new ClothingItem("КРОССОВКИ", Season.OFF_SEASON, 7000),
        new ClothingItem("ЗОНТ", Season.OFF_SEASON, 1500),
        new ClothingItem("ХУДИ", Season.OFF_SEASON, 3500)
    );

    // Коэффициенты спроса по регионам (широта → сезонный профиль)
    // Чем выше широта, тем больше зимнего спроса
    public static Map<Season, Double> getSeasonalWeights(double latitude) {
        if (latitude > 60) {
            // Север (Якутск, Мурманск): зима доминирует
            return Map.of(Season.WINTER, 0.70, Season.OFF_SEASON, 0.20, Season.SUMMER, 0.10);
        } else if (latitude > 55) {
            // Средняя полоса (Москва, СПб)
            return Map.of(Season.WINTER, 0.40, Season.OFF_SEASON, 0.35, Season.SUMMER, 0.25);
        } else if (latitude > 47) {
            // Юг (Краснодар, Ростов)
            return Map.of(Season.WINTER, 0.15, Season.OFF_SEASON, 0.35, Season.SUMMER, 0.50);
        } else {
            // Крайний юг (Сочи, Махачкала)
            return Map.of(Season.WINTER, 0.05, Season.OFF_SEASON, 0.25, Season.SUMMER, 0.70);
        }
    }

    public static List<ClothingItem> getItemsBySeason(Season season) {
        return switch (season) {
            case WINTER -> WINTER_ITEMS;
            case SUMMER -> SUMMER_ITEMS;
            case OFF_SEASON -> OFF_SEASON_ITEMS;
        };
    }
}
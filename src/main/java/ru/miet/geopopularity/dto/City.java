package ru.miet.geopopularity.dto;

public record City(
        String cityId,       // Уникальный ID (из 1-й колонки CSV)
        String region,       // Область/край/республика
        String regionCode,   // Код региона (RU-MOW)
        String city,         // Название города
        double latitude,     // Широта (для карты)
        double longitude,    // Долгота (для карты)
        int population,      // Население (для весов)
        String urbanType,    // Тип (MEGACITY, URBAN и т.д.)
        double weight        // Вес для рандомайзера (вероятность выбора)
) {}
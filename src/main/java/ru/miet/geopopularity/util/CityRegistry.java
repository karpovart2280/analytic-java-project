package ru.miet.geopopularity.util;

import java.util.Collections;
import java.util.List;

/**
 * Единый реестр городов, которые распознаёт StubAddressGeocoder.
 * Используется для генерации конфликтов и валидации адресов.
 */
public final class CityRegistry {

    // Города, которые распознаёт StubAddressGeocoder (совпадают с TrafficSimulator)
    private static final List<String> KNOWN_CITIES = List.of(
            "Москва", "Санкт-Петербург", "Казань", "Екатеринбург",
            "Новосибирск", "Нижний Новгород", "Самара", "Ростов-на-Дону",
            "Челябинск", "Омск", "Уфа", "Красноярск", "Пермь", "Воронеж",
            "Владивосток", "Волгоград", "Краснодар", "Саратов", "Тюмень",
            "Ижевск", "Барнаул", "Ульяновск", "Иркутск", "Хабаровск",
            "Ярославль", "Махачкала", "Томск", "Оренбург", "Пенза",
            "Тула", "Киров", "Чебоксары", "Калининград", "Рязань",
            "Астрахань", "Липецк", "Белгород", "Курск", "Брянск",
            "Тамбов", "Иваново", "Кострома", "Вологда", "Мурманск",
            "Сыктывкар", "Великий Новгород", "Смоленск", "Псков",
            "Архангельск", "Петрозаводск", "Новокузнецк", "Ставрополь",
            "Нальчик", "Владикавказ", "Грозный", "Магас", "Йошкар-Ола",
            "Саранск", "Якутск", "Улан-Удэ", "Чита", "Благовещенск",
            "Биробиджан", "Петропавловск-Камчатский", "Магадан", "Южно-Сахалинск",
            "Курган", "Сургут", "Новый Уренгой", "Нарьян-Мар", "Ханты-Мансийск",
            "Салехард", "Зеленоград", "Элиста", "Черкесск", "Анадырь"
    );

    private CityRegistry() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Возвращает неизменяемый список известных городов. 
     */
    public static List<String> getKnownCities() {
        return Collections.unmodifiableList(KNOWN_CITIES);
    }

    /**
     * Проверяет, является ли город известным.
     */
    public static boolean isKnown(String city) {
        return KNOWN_CITIES.contains(city);
    }

    /**
     * Возвращает случайный город, отличный от указанного.
     * Используется для генерации гео-конфликтов.
     */
    public static String getRandomDifferentCity(String excludeCity, java.util.Random random) {
        String candidate;
        do {
            candidate = KNOWN_CITIES.get(random.nextInt(KNOWN_CITIES.size()));
        } while (candidate.equals(excludeCity));
        return candidate;
    }
}
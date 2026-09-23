package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;

public class StubAddressGeocoder implements AddressGeocoder {
    @Override
    public GeoLocation geocode(String address) {
        // Заглушка: парсит адрес и возвращает фиктивные координаты
        if (address != null && address.toLowerCase().contains("зеленоград")) {
            return new GeoLocation(
                    "Россия", "Москва", "ЗелАО", "Зеленоград", "к. 1512",
                    55.9834, 37.1832,
                    LocationSource.FROM_ADDRESS
            );
        }
        // Если адрес не распознан — возвращаем Москву
        return new GeoLocation(
                "Россия", "Москва", null, "Москва", null,
                55.7558, 37.6173,
                LocationSource.FROM_ADDRESS
        );
    }
}
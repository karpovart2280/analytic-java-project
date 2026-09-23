package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;

public class StubIpGeocoder implements IpGeocoder {
    @Override
    public GeoLocation geocode(String ip) {
        // Заглушка: всегда возвращает Зеленоград для любого IP
        return new GeoLocation(
                "Россия", "Москва", "ЗелАО", "Зеленоград", null,
                55.9834, 37.1832,
                LocationSource.FROM_IP
        );
    }
}
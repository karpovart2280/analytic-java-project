package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.GeoLocation;

public interface AddressGeocoder {
    GeoLocation geocode(String address);
}

package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.GeoLocation;

public interface IpGeocoder {
    GeoLocation geocode(String ip); 
}

package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;

public interface LocationResolver {
    GeoLocation resolve(DataPacket packet);
}

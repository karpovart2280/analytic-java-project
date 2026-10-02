package ru.miet.geopopularity.dto;

public enum LocationSource {
    FROM_IP,
    FROM_ADDRESS,
    IP_AND_ADDRESS_MATCH,
    IP_AND_ADDRESS_CONFLICT,
    UNKNOWN
}

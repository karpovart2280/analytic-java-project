package ru.miet.geopopularity.dto;

public record Settlement(
    String region,
    String city,
    int population,
    double latitude,
    double longitude,
    boolean urban
) {}
package ru.miet.geopopularity.service;

public class StubIpValidator implements IpValidator {
    @Override
    public boolean isValid(String ip) {
        // Простая проверка: содержит точки и цифры
        return ip != null && ip.matches("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}");
    }
}
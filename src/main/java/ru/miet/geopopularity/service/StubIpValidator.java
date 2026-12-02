package ru.miet.geopopularity.service;

/**
 * Валидатор IP-адресов.
 * Проверяет формат IPv4: xxx.xxx.xxx.xxx, где каждое число от 0 до 255.
 */
public class StubIpValidator implements IpValidator {

    @Override
    public boolean isValid(String ip) {
        if (ip == null || ip.isBlank()) {
            return false;
        }

        String[] parts = ip.trim().split("\\.");
        if (parts.length != 4) {
            return false;
        }

        try {
            for (String part : parts) {
                int value = Integer.parseInt(part);
                if (value < 0 || value > 255) {
                    return false;
                }
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
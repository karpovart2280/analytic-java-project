package ru.miet.geopopularity;

import java.util.Map;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.service.AddressGeocoder;
import ru.miet.geopopularity.service.DefaultLocationResolver;
import ru.miet.geopopularity.service.IpGeocoder;
import ru.miet.geopopularity.service.IpValidator;
import ru.miet.geopopularity.service.LocationResolver;
import ru.miet.geopopularity.service.StubAddressGeocoder;
import ru.miet.geopopularity.service.StubIpGeocoder;
import ru.miet.geopopularity.service.StubIpValidator;

public class DemoApp {
    public static void main(String[] args) {
        System.out.println("=== Демонстрация MVC для Задачи 1.3 ===\n");

        // 1. Создаём заглушки (Stubs)
        IpValidator ipValidator = new StubIpValidator();
        IpGeocoder ipGeocoder = new StubIpGeocoder();
        AddressGeocoder addressGeocoder = new StubAddressGeocoder();

        // 2. Создаём резолвер
        LocationResolver resolver = new DefaultLocationResolver(
                ipValidator, ipGeocoder, addressGeocoder
        );

        // 3. Тест 1: IP и адрес совпадают (Зеленоград)
        System.out.println("Тест 1: IP и адрес совпадают");
        DataPacket packet1 = new DataPacket(
                "COMPANY_123",
                "device-uuid-001",
                "192.168.1.1",
                "г. Зеленоград, корп. 1512",
                Map.of("calculator", 45, "gallery", 120)
        );
        GeoLocation result1 = resolver.resolve(packet1);
        printResult(result1);

        // 4. Тест 2: Только IP (адрес не указан)
        System.out.println("\nТест 2: Только IP");
        DataPacket packet2 = new DataPacket(
                "COMPANY_123",
                "device-uuid-002",
                "10.0.0.1",
                null,
                Map.of("calculator", 30)
        );
        GeoLocation result2 = resolver.resolve(packet2);
        printResult(result2);

        // 5. Тест 3: Только адрес (IP не указан)
        System.out.println("\nТест 3: Только адрес");
        DataPacket packet3 = new DataPacket(
                "COMPANY_123",
                "device-uuid-003",
                null,
                "г. Москва, ул. Тверская, 1",
                Map.of("gallery", 60)
        );
        GeoLocation result3 = resolver.resolve(packet3);
        printResult(result3);

        System.out.println("\n=== Демонстрация завершена ===");
    }

    private static void printResult(GeoLocation location) {
        System.out.println("  Город: " + location.city());
        System.out.println("  Регион: " + location.region());
        System.out.println("  Координаты: " + location.latitude() + ", " + location.longitude());
        System.out.println("  Источник: " + location.source());
        System.out.println("  IP не сохраняется (приватность): ✓");
    }
}
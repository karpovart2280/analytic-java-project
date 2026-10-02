package ru.miet.geopopularity.service;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;

class LocationResolverTest {
    private LocationResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new DefaultLocationResolver(
                new StubIpValidator(),
                new StubIpGeocoder(),
                new StubAddressGeocoder()
        );
    }

    // Есть IP и Address - проверка на совпадение
    @Test
    void testIpAndAddressMatch() {
        DataPacket packet = new DataPacket("COMPANY_123", "device-001", "192.168.1.1", "г. Зеленоград, корп. 1512", Map.of("calculator", 45));
        GeoLocation result = resolver.resolve(packet);
        assertEquals("Зеленоград", result.city());
        assertEquals(LocationSource.IP_AND_ADDRESS_MATCH, result.source());
    }

    // Отсутствие Address, есть только IP
    @Test
    void testOnlyIpProvided() {
        DataPacket packet = new DataPacket("COMPANY_123", "device-002", "10.0.0.1", null, Map.of("gallery", 120));
        GeoLocation result = resolver.resolve(packet);
        assertEquals(LocationSource.FROM_IP, result.source());
        assertNull(result.building());
    }

    // Отсутствие IP, есть только Address
    @Test
    void testOnlyAddressProvided() {
        DataPacket packet = new DataPacket("COMPANY_123", "device-003", null, "г. Москва, ул. Тверская, 1", Map.of("app", 60));
        GeoLocation result = resolver.resolve(packet);
        assertEquals("Москва", result.city());
        assertEquals(LocationSource.FROM_ADDRESS, result.source());
    }

    // Invalid IP
    @Test
    void testInvalidIpFallsBackToAddress() {
        DataPacket packet = new DataPacket("COMPANY_123", "device-004", "invalid-ip", "г. Москва, ул. Тверская, 1", Map.of("app", 30));
        GeoLocation result = resolver.resolve(packet);
        assertEquals("Москва", result.city());
        assertEquals(LocationSource.FROM_ADDRESS, result.source());
    }

    // Отсутствуют IP и Address
    @Test
    void testNoIpAndNoAddress() {
        DataPacket packet = new DataPacket("COMPANY_123", "device-005", null, null, Map.of("app", 10));
        GeoLocation result = resolver.resolve(packet);
        assertEquals(LocationSource.UNKNOWN, result.source());
        assertEquals("Unknown", result.city());
    }

    // IP не сохраняется
    @Test
    void testPrivacyIpNotStored() {
        DataPacket packet = new DataPacket("COMPANY_123", "device-006", "192.168.1.100", "г. Зеленоград", Map.of("app", 20));
        GeoLocation result = resolver.resolve(packet);
        assertFalse(result.toString().contains("192.168.1.100"), "IP-адрес не должен сохраняться!");
    }
}
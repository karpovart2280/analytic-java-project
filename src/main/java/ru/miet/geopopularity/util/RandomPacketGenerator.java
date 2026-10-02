package ru.miet.geopopularity.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import ru.miet.geopopularity.dto.DataPacket;

/**
 * Генератор случайных пакетов данных для тестирования.
 * Создаёт пакеты со всеми возможными сценариями в случайном порядке.
 */
public class RandomPacketGenerator {

    private final Random random = new Random();
    
    // Базы данных для генерации
    private static final String[] CITIES = {
            "Зеленоград", "Москва", "Санкт-Петербург", "Казань", "Новосибирск"
    };
    private static final String[] STREETS = {
            "ул. Ленина", "пр. Мира", "ул. Советская", "ул. Центральная", "пр. Победы"
    };

    /**
     * Генерирует указанное количество пакетов со случайными сценариями.
     * 
     * Сценарии (равновероятные):
     * 1. IP + адрес совпадают (нормальный случай)
     * 2. Только IP (адрес = null)
     * 3. Только адрес (IP = null)
     * 4. IP и адрес РАЗНЫЕ (конфликт)
     * 5. Невалидный IP + адрес
     * 6. Оба null (полное отсутствие данных)
     */
/**
 * Генерирует указанное количество пакетов с реалистичным распределением сценариев.
 * 
 * Распределение:
 * - 75%: IP + адрес совпадают (нормальный случай)
 * - 10%: Только IP (адрес = null)
 * - 5%: Только адрес (IP = null)
 * - 5%: Конфликт IP/адрес (разные города)
 * - 3%: Невалидный IP + адрес
 * - 2%: Оба null (критическая ошибка)
 */
public List<DataPacket> generate(int count) {
    List<DataPacket> packets = new ArrayList<>(count);
    int[] scenarioCounts = new int[6];

    for (int i = 0; i < count; i++) {
        int scenario = getWeightedScenario();
        scenarioCounts[scenario]++;
        
        DataPacket packet = createPacketByScenario(scenario, i);
        packets.add(packet);
    }

    // Вывод статистики
    System.out.println("\nСтатистика сгенерированных пакетов:");
    System.out.printf("  1. IP + адрес совпадают (75%%): %d (%.1f%%)%n", 
        scenarioCounts[0], scenarioCounts[0] * 100.0 / count);
    System.out.printf("  2. Только IP (10%%):            %d (%.1f%%)%n", 
        scenarioCounts[1], scenarioCounts[1] * 100.0 / count);
    System.out.printf("  3. Только адрес (5%%):          %d (%.1f%%)%n", 
        scenarioCounts[2], scenarioCounts[2] * 100.0 / count);
    System.out.printf("  4. Конфликт IP/адрес (5%%):     %d (%.1f%%)%n", 
        scenarioCounts[3], scenarioCounts[3] * 100.0 / count);
    System.out.printf("  5. Невалидный IP (3%%):         %d (%.1f%%)%n", 
        scenarioCounts[4], scenarioCounts[4] * 100.0 / count);
    System.out.printf("  6. Оба null (2%%):              %d (%.1f%%)%n", 
        scenarioCounts[5], scenarioCounts[5] * 100.0 / count);
    System.out.println("  Итого: " + count + " пакетов");

    return packets;
}

/**
 * Возвращает номер сценария с учётом весовых коэффициентов.
 */
private int getWeightedScenario() {
    double value = random.nextDouble() * 100; // 0.0 .. 100.0
    
    if (value < 75) return 0;        // 0-75: IP + адрес совпадают
    if (value < 85) return 1;        // 75-85: Только IP
    if (value < 90) return 2;        // 85-90: Только адрес
    if (value < 95) return 3;        // 90-95: Конфликт
    if (value < 98) return 4;        // 95-98: Невалидный IP
    return 5;                          // 98-100: Оба null
}

    private DataPacket createPacketByScenario(int scenario, int index) {
        String appKey = "COMPANY_" + (100 + random.nextInt(900));
        String deviceId = "device-" + index;
        String city = CITIES[random.nextInt(CITIES.length)];
        String street = STREETS[random.nextInt(STREETS.length)];
        int building = 1 + random.nextInt(100);
        Map<String, Integer> usage = Map.of(
                "calculator", random.nextInt(100),
                "gallery", random.nextInt(200),
                "map", random.nextInt(50)
        );

        switch (scenario) {
            case 0: // IP + адрес совпадают
                return new DataPacket(appKey, deviceId, 
                        generateValidIp(), "г. " + city + ", " + street + ", д. " + building, usage);
            
            case 1: // Только IP
                return new DataPacket(appKey, deviceId, 
                        generateValidIp(), null, usage);
            
            case 2: // Только адрес
                return new DataPacket(appKey, deviceId, 
                        null, "г. " + city + ", " + street + ", д. " + building, usage);
            
            case 3: // Конфликт: IP указывает на один город, адрес на другой
                String ipCity = CITIES[random.nextInt(CITIES.length)];
                String addrCity;
                do {
                    addrCity = CITIES[random.nextInt(CITIES.length)];
                } while (addrCity.equals(ipCity)); // гарантируем РАЗНЫЕ города
                return new DataPacket(appKey, deviceId, 
                        generateValidIp(), "г. " + addrCity + ", " + street + ", д. " + building, usage);
            
            case 4: // Невалидный IP + адрес
                return new DataPacket(appKey, deviceId, 
                        "INVALID_" + random.nextInt(9999), 
                        "г. " + city + ", " + street + ", д. " + building, usage);
            
            case 5: // Оба null
                return new DataPacket(appKey, deviceId, null, null, usage);
            
            default:
                throw new IllegalStateException("Неизвестный сценарий: " + scenario);
        }
    }

    private String generateValidIp() {
        return "10.0." + random.nextInt(256) + "." + (1 + random.nextInt(254));
    }
}
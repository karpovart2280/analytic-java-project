package ru.miet.geopopularity;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;
import ru.miet.geopopularity.service.AddressGeocoder;
import ru.miet.geopopularity.service.DataBatchProcessor;
import ru.miet.geopopularity.service.DatabaseManager;
import ru.miet.geopopularity.service.DefaultLocationResolver;
import ru.miet.geopopularity.service.IpGeocoder;
import ru.miet.geopopularity.service.IpValidator;
import ru.miet.geopopularity.service.LocationResolver;
import ru.miet.geopopularity.service.StubAddressGeocoder;
import ru.miet.geopopularity.service.StubIpGeocoder;
import ru.miet.geopopularity.service.StubIpValidator;
import ru.miet.geopopularity.util.AppErrLog;
import ru.miet.geopopularity.util.ConfigLoader;
import ru.miet.geopopularity.util.PerformanceProfiler;
import ru.miet.geopopularity.util.PrivacyVerifier;
import ru.miet.geopopularity.util.RandomPacketGenerator;

public class DemoApp {
        public static void main(String[] args) {

                System.setProperty("file.encoding", "UTF-8");

                System.out.println("=== Демонстрация MVC для Задачи 1.3 ===\n");

                // 1. Профилирование производительности (ЛР3)
                System.out.println("=== Профилирование производительности ===");
                PerformanceProfiler profiler = new PerformanceProfiler();
                try {
                        int[] sizes = {10, 100, 1000, 10000, 100000};
                        String logFile = "collection_benchmark.log";
                        String recommended = profiler.runBenchmark(sizes, logFile);
                        System.out.println("Рекомендуемая коллекция для пакетов: " + recommended);
                        System.out.println("Лог сохранён в: " + logFile);
                } catch (IOException e) {
                        System.err.println("Ошибка профилирования: " + e.getMessage());
                }
                System.out.println("");

                // 2. Создаём заглушки
                IpValidator ipValidator = new StubIpValidator();
                IpGeocoder ipGeocoder = new StubIpGeocoder();
                AddressGeocoder addressGeocoder = new StubAddressGeocoder();
                AppErrLog errLog = new AppErrLog();

                // 3. Создаём резолвер
                LocationResolver resolver = new DefaultLocationResolver(
                        ipValidator, ipGeocoder, addressGeocoder, errLog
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
                printResult(result1, "192.168.1.1");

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
                printResult(result2, "10.0.0.1");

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
                printResult(result3, null);

                System.out.println("\n=== Демонстрация завершена ===");


                // 4. Демонстрация обработки батча с динамическим выбором коллекции (ЛР3)
                System.out.println("\n=== Демонстрация обработки батча данных ===");

                // Получаем рекомендацию от профилировщика
                String recommendedCollection = profiler.getRecommendedCollection();
                System.out.println("PerformanceProfiler рекомендует: " + recommendedCollection);

                // Создаем процессор с рекомендованной коллекцией
                DataBatchProcessor processor = new DataBatchProcessor(resolver, errLog, recommendedCollection);

                // Генерируем тестовые данные
                List<DataPacket> testPackets = generateTestPackets(100);

                // Обрабатываем
                Map<String, Integer> heatmap = processor.processBatch(testPackets);

                errLog.printSummary();
                
                // Тест "реальных" пакетов + замеры времени
                runRealisticDataSimulation(resolver, errLog);

                errLog.close(); // Закрытие app_errors.log
                
                // 6. Демонстрация ЛР4: Ввод-вывод и конфигурация
                runFileIODemo(errLog);
        }

        private static List<DataPacket> generateTestPackets(int count) {
                List<DataPacket> packets = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                        packets.add(new DataPacket(
                                "COMPANY_123",
                                "device-" + i,
                                "192.168.1." + (i % 255),
                                "г. Зеленоград",
                                Map.of("calculator", i * 10)
                        ));
                }
                
                // Пакет с невалидным IP для демонстрации работы логгера
                packets.add(new DataPacket(
                        "COMPANY_123",
                        "device-BROKEN",
                        "INVALID_IP_ADDRESS",  // Невалидный IP -> вызовет исключение
                        null,
                        Map.of("calculator", 999)
                ));
                
                        return packets;
        }

        private static void runRealisticDataSimulation(LocationResolver resolver, AppErrLog errLog) {
                System.out.println("\n=== Realistic-test: случайная генерация пакетов ===");
                
                RandomPacketGenerator generator = new RandomPacketGenerator();
                int totalPackets = 500; // Количество генерируемых пакетов
                
                List<DataPacket> packets = generator.generate(totalPackets);
                
                // Счётчики результатов
                int successCount = 0;
                int conflictCount = 0;
                int unknownCount = 0;
                int privacyViolations = 0;
                
                long startTime = System.nanoTime();
                
                for (DataPacket packet : packets) {
                        try {
                        GeoLocation result = resolver.resolve(packet);
                        successCount++;
                        
                        // Считаем конфликты и неизвестные
                        if (result.source() == LocationSource.IP_AND_ADDRESS_CONFLICT) {
                                conflictCount++;
                        } else if (result.source() == LocationSource.UNKNOWN) {
                                unknownCount++;
                        }
                        
                        // РЕАЛЬНАЯ проверка приватности
                        if (packet.ipAddress() != null) {
                                if (!PrivacyVerifier.isPrivate(result, packet.ipAddress())) {
                                privacyViolations++;
                                }
                        }
                        } catch (Exception e) {
                        errLog.addErrWithLog(e);
                        }
                }
                
                long endTime = System.nanoTime();
                long totalTimeMs = (endTime - startTime) / 1_000_000;
                
                System.out.println("\nРезультаты обработки:");
                System.out.println("  Успешно обработано: " + successCount);
                System.out.println("  Конфликтов IP/адрес: " + conflictCount);
                System.out.println("  Неизвестных локаций: " + unknownCount);
                System.out.println("  Нарушений приватности: " + privacyViolations);
                System.out.println("  Общее время: " + totalTimeMs + " мс");
                System.out.println("  Среднее на пакет: " + (totalTimeMs * 1000 / totalPackets) + " мкс");
                
                if (privacyViolations > 0) {
                        System.err.println("[WARNING] КРИТИЧНО: обнаружены нарушения приватности!");
                } else {
                        System.out.println("[SUCCESS] Приватность соблюдена во всех пакетах");
                }
        }

        private static void printResult(GeoLocation location, String ipAddress) {
                System.out.println("  Город: " + location.city());
                System.out.println("  Регион: " + location.region());
                System.out.println("  Координаты: " + location.latitude() + ", " + location.longitude());
                System.out.println("  Источник: " + location.source());
                
                boolean isPrivate = PrivacyVerifier.isPrivate(location, ipAddress);
                System.out.println("  IP не сохраняется (проверено рефлексией): " + isPrivate);

                if (!isPrivate) {
                        System.err.println(" КРИТИЧЕСКАЯ ОШИБКА: IP-адрес обнаружен в GeoLocation!");
                }
        }

        /**
         * Демонстрация требований ЛР4: работа с конфигурационными файлами, 
         * классом File, буферизованными потоками (BufferedReader/Writer).
         */
        private static void runFileIODemo(AppErrLog errLog) {
                System.out.println("\n=== Демонстрация ЛР4: Ввод-вывод и конфигурация ===");
                
                // 1. Загрузка конфигурации из файла config.properties
                ConfigLoader config = new ConfigLoader(errLog);
                boolean configLoaded = config.loadConfig("config.properties");
                
                if (!configLoaded) {
                        System.err.println("[Warning] Не удалось загрузить конфигурацию. Используем значения по умолчанию.");
                }
                
                // 2. Инициализация менеджера БД с путём, взятым из конфига
                String dbPath = config.getDatabaseFile();
                DatabaseManager dbManager = new DatabaseManager(dbPath, errLog);
                
                // 3. Генерация и сохранение данных в файл (Write)
                System.out.println("\n[Шаг 1] Генерация и сохранение данных в файл...");
                List<DataPacket> packetsToSave = new ArrayList<>();
                for (int i = 0; i < 5; i++) {
                        packetsToSave.add(new DataPacket(
                                "COMPANY_LR4", 
                                "device-lr4-" + i, 
                                "10.0.0." + i, 
                                "г. Зеленоград, корп. " + (1000 + i), 
                                Map.of("test_module", i * 10)
                        ));
                }
                dbManager.writeAll(packetsToSave);
                
                // 4. Чтение данных из файла (Read)
                System.out.println("\n[Шаг 2] Чтение данных из файла...");
                List<DataPacket> loadedPackets = dbManager.readAll();
                
                // 5. Проверка целостности
                System.out.println("\n[Шаг 3] Проверка целостности данных после чтения:");
                for (DataPacket p : loadedPackets) {
                        System.out.println("  Загружен пакет: " + p.deviceId() + " | IP: " + p.ipAddress() + " | Адрес: " + p.rawAddress());
                }
                
                System.out.println("\n[ЛР4] Файл базы данных успешно создан по пути: " + new File(dbPath).getAbsolutePath());
        }
}
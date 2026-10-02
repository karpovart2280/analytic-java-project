package ru.miet.geopopularity.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.util.AppErrLog;

/**
 * Процессор пакетов данных для анализа геолокации.
 * Демонстрирует работу с коллекциями и обработку исключений.
 * Динамически выбирает оптимальную коллекцию на основе рекомендации PerformanceProfiler.
 */
public class DataBatchProcessor {

    private final LocationResolver resolver;
    private final AppErrLog errLog;
    private final String collectionType; // "ArrayList" или "HashMap"

    public DataBatchProcessor(LocationResolver resolver, AppErrLog errLog, String collectionType) {
        this.resolver = resolver;
        this.errLog = errLog;
        this.collectionType = collectionType;
    }

    /**
     * Обрабатывает батч данных и возвращает агрегированную статистику.
     * Использует коллекцию, рекомендованную PerformanceProfiler.
     */
    public Map<String, Integer> processBatch(List<DataPacket> packets) {
        System.out.println("\n=== Обработка батча с использованием: " + collectionType + " ===");
        
        // Карта для тепло-карты (всегда HashMap — быстрый поиск по городу)
        Map<String, Integer> heatmapData = new HashMap<>();
        long startTime = System.nanoTime();
        int successCount = 0;

        if ("ArrayList".equals(collectionType)) {
            // ArrayList для хранения результатов геокодирования (сохраняет порядок)
            List<GeoLocation> processedLocations = new ArrayList<>();
            
            for (int i = 0; i < packets.size(); i++) {
                DataPacket packet = packets.get(i);
                try {
                    if (packet.ipAddress() == null || packet.ipAddress().isBlank()) {
                        throw new IllegalArgumentException("IP-адрес не указан в пакете #" + i);
                    }

                    GeoLocation location = resolver.resolve(packet);
                    processedLocations.add(location);

                    int activity = packet.moduleUsage().values().stream()
                            .mapToInt(Integer::intValue)
                            .sum();
                    heatmapData.merge(location.city(), activity, Integer::sum);
                    successCount++;

                } catch (Exception e) {
                    errLog.addErrWithLog(e);
                }
            }
            
            long endTime = System.nanoTime();
            long totalTime = endTime - startTime;
            
            System.out.println("Обработано пакетов: " + packets.size());
            System.out.println("Успешно: " + successCount);
            System.out.println("Время обработки: " + (totalTime / 1_000_000) + " мс");
            System.out.println("Среднее время на пакет: " + (totalTime / packets.size() / 1_000) + " мкс");
            System.out.println("Использована коллекция: ArrayList (для сохранения порядка результатов)");
            
        } else {
            // HashMap для хранения результатов по индексу пакета (быстрый доступ)
            Map<Integer, GeoLocation> locationMap = new HashMap<>();
            
            for (int i = 0; i < packets.size(); i++) {
                DataPacket packet = packets.get(i);
                try {
                    if (packet.ipAddress() == null || packet.ipAddress().isBlank()) {
                        throw new IllegalArgumentException("IP-адрес не указан в пакете #" + i);
                    }

                    GeoLocation location = resolver.resolve(packet);
                    locationMap.put(i, location); // Ключ — индекс пакета, значение — локация

                    int activity = packet.moduleUsage().values().stream()
                            .mapToInt(Integer::intValue)
                            .sum();
                    heatmapData.merge(location.city(), activity, Integer::sum);
                    successCount++;

                } catch (Exception e) {
                    errLog.addErrWithLog(e);
                }
            }
            
            long endTime = System.nanoTime();
            long totalTime = endTime - startTime;
            
            System.out.println("Обработано пакетов: " + packets.size());
            System.out.println("Успешно: " + successCount);
            System.out.println("Время обработки: " + (totalTime / 1_000_000) + " мс");
            System.out.println("Среднее время на пакет: " + (totalTime / packets.size() / 1_000) + " мкс");
            System.out.println("Использована коллекция: HashMap (для быстрого доступа по индексу пакета)");
        }

        System.out.println("Данные для тепло-карты: " + heatmapData);
        return heatmapData;
    }
}
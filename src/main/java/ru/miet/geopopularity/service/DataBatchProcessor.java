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
 */
public class DataBatchProcessor {

    private final LocationResolver resolver;
    private final AppErrLog errLog;
    private final IpValidator ipValidator;

    public DataBatchProcessor(LocationResolver resolver, AppErrLog errLog, IpValidator ipValidator) {
        this.resolver = resolver;
        this.errLog = errLog;
        this.ipValidator = ipValidator;
    }

    /**
     * Обрабатывает батч данных и возвращает агрегированную статистику.
     * Использует ArrayList для сырых данных и HashMap для агрегации по городам.
     */
    public Map<String, Integer> processBatch(List<DataPacket> packets) {
        // Коллекция 1: ArrayList для обработки (требование ЛР 3)
        List<GeoLocation> processedLocations = new ArrayList<>();
        
        // Коллекция 2: HashMap для тепло-карты (требование ЛР 3)
        Map<String, Integer> heatmapData = new HashMap<>();

        long startTime = System.nanoTime(); // Замер времени (требование ЛР 3)

        for (int i = 0; i < packets.size(); i++) {
            DataPacket packet = packets.get(i);
            try {
                // Валидация данных
                if (packet.ipAddress() == null || !ipValidator.isValid(packet.ipAddress())) {
                    throw new IllegalArgumentException("Невалидный IP в пакете #" + i + ": " + packet.ipAddress());
                }

                // Обработка пакета
                GeoLocation location = resolver.resolve(packet);
                processedLocations.add(location);

                // Агрегация для тепло-карты
                int activity = packet.moduleUsage().values().stream()
                        .mapToInt(Integer::intValue)
                        .sum();
                heatmapData.merge(location.city(), activity, Integer::sum);

            } catch (Exception e) {
                // Централизованная обработка ошибок (требование ЛР 3)
                errLog.addErrWithLog(e);
            }
        }

        long endTime = System.nanoTime();
        long totalTime = endTime - startTime;

        System.out.println("Обработано пакетов: " + packets.size());
        System.out.println("Время обработки: " + (totalTime / 1_000_000) + " мс");
        System.out.println("Среднее время на пакет: " + (totalTime / packets.size() / 1_000) + " мкс");

        return heatmapData;
    }
}
package ru.miet.geopopularity.util;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import ru.miet.geopopularity.dto.DataPacket;

/**
 * Профилировщик производительности коллекций.
 * Определяет оптимальную структуру данных для текущей нагрузки и логирует результаты.
 * Интегрирован в систему мониторинга производительности проекта.
 */
public class PerformanceProfiler {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private final List<String> logLines = new ArrayList<>();
    private final Random random = new Random();
    private String recommendedCollection = "ArrayList"; // По умолчанию

    /**
     * Запускает полный бенчмарк и определяет оптимальную коллекцию.
     * 
     * @param sizes размеры для тестирования (например, {10, 100, 1000, 10000, 100000})
     * @param logFile путь к файлу лога
     * @return рекомендуемая коллекция ("ArrayList" или "HashMap")
     */
    /**
     * Запускает бенчмарк с учётом профиля нагрузки проекта.
     */
    public String runBenchmark(int[] sizes, String logFile) throws IOException {
        logLines.clear();
        logLines.add("Start program: " + LocalDateTime.now().format(DATE_FORMAT));
        logLines.add("");

        // Веса операций для нашего проекта
        double addWeight = 0.25;
        double getWeight = 0.25;
        double updateWeight = 0.25;
        double removeWeight = 0.25;

        double totalArrayListScore = 0;
        double totalHashMapScore = 0;

        for (int size : sizes) {
            logLines.add("=== Benchmark: " + size + " elements ===");

            // ArrayList
            long[] arrayListTimes = benchmarkArrayList(size);
            double arrayListScore = 
                arrayListTimes[0] * addWeight +
                arrayListTimes[1] * getWeight +
                arrayListTimes[2] * updateWeight +
                arrayListTimes[3] * removeWeight;
            totalArrayListScore += arrayListScore;
            logLines.add("ArrayList weighted score: " + (long)arrayListScore);
            logLines.add("");

            // HashMap
            long[] hashMapTimes = benchmarkHashMap(size);
            double hashMapScore = 
                hashMapTimes[0] * addWeight +
                hashMapTimes[1] * getWeight +
                hashMapTimes[2] * updateWeight +
                hashMapTimes[3] * removeWeight;
            totalHashMapScore += hashMapScore;
            logLines.add("HashMap weighted score: " + (long)hashMapScore);
            logLines.add("");
        }

        // Определяем победителя
        if (totalArrayListScore < totalHashMapScore) {
            recommendedCollection = "ArrayList";
        } else {
            recommendedCollection = "HashMap";
        }

        logLines.add("=== Recommendation ===");
        logLines.add("ArrayList weighted total: " + (long)totalArrayListScore);
        logLines.add("HashMap weighted total: " + (long)totalHashMapScore);
        logLines.add("Recommended collection: " + recommendedCollection);

        writeLogToFile(logFile);
        return recommendedCollection;
    }

    /**
     * Бенчмарк для ArrayList.
     */
    private long[] benchmarkArrayList(int size) {
        logLines.add("ArrayList (size=" + size + ")");

        List<DataPacket> list = new ArrayList<>();
        List<Long> addTimes = new ArrayList<>();
        List<Long> getTimes = new ArrayList<>();
        List<Long> updateTimes = new ArrayList<>();
        List<Long> removeTimes = new ArrayList<>();

        // 1. Добавление (add)
        for (int i = 0; i < size; i++) {
            DataPacket packet = generatePacket(i);
            long start = System.nanoTime();
            list.add(packet);
            long end = System.nanoTime();
            long time = end - start;
            addTimes.add(time);
            logLines.add("add, ID=" + i + ", " + time);
        }

        long addTotalTime = addTimes.stream().mapToLong(Long::longValue).sum();
        long addMedianTime = calculateMedian(addTimes);
        logLines.add("addTotalCount=" + size);
        logLines.add("addTotalTime=" + addTotalTime);
        logLines.add("addMedianTime=" + addMedianTime);

        // 2. Получение (get) - случайные индексы
        int getCount = Math.max(1, size / 10);
        for (int i = 0; i < getCount; i++) {
            int index = random.nextInt(size);
            long start = System.nanoTime();
            list.get(index);
            long end = System.nanoTime();
            getTimes.add(end - start);
        }
        long getTotalTime = getTimes.stream().mapToLong(Long::longValue).sum();
        long getMedianTime = calculateMedian(getTimes);
        logLines.add("getTotalCount=" + getCount);
        logLines.add("getTotalTime=" + getTotalTime);
        logLines.add("getMedianTime=" + getMedianTime);

        // 3. Обновление (update)
        int updateCount = Math.max(1, size / 10);
        for (int i = 0; i < updateCount; i++) {
            int index = random.nextInt(size);
            DataPacket newPacket = generatePacket(size + i);
            long start = System.nanoTime();
            list.set(index, newPacket);
            long end = System.nanoTime();
            updateTimes.add(end - start);
        }
        long updateTotalTime = updateTimes.stream().mapToLong(Long::longValue).sum();
        long updateMedianTime = calculateMedian(updateTimes);
        logLines.add("updateTotalCount=" + updateCount);
        logLines.add("updateTotalTime=" + updateTotalTime);
        logLines.add("updateMedianTime=" + updateMedianTime);

        // 4. Удаление (remove)
        int removeCount = Math.max(1, size / 10);
        for (int i = 0; i < removeCount; i++) {
            int index = random.nextInt(list.size());
            long start = System.nanoTime();
            list.remove(index);
            long end = System.nanoTime();
            removeTimes.add(end - start);
        }
        long removeTotalTime = removeTimes.stream().mapToLong(Long::longValue).sum();
        long removeMedianTime = calculateMedian(removeTimes);
        logLines.add("removeTotalCount=" + removeCount);
        logLines.add("removeTotalTime=" + removeTotalTime);
        logLines.add("removeMedianTime=" + removeMedianTime);

        // Возвращаем массив из 4 значений
        return new long[]{addTotalTime, getTotalTime, updateTotalTime, removeTotalTime};
    }

    /**
     * Бенчмарк для HashMap.
     */
    private long[] benchmarkHashMap(int size) {
        logLines.add("HashMap (size=" + size + ")");

        Map<String, DataPacket> map = new HashMap<>();
        List<Long> addTimes = new ArrayList<>();
        List<Long> getTimes = new ArrayList<>();
        List<Long> updateTimes = new ArrayList<>();
        List<Long> removeTimes = new ArrayList<>();

        // 1. Добавление (put)
        for (int i = 0; i < size; i++) {
            DataPacket packet = generatePacket(i);
            String key = "device-" + i;
            long start = System.nanoTime();
            map.put(key, packet);
            long end = System.nanoTime();
            long time = end - start;
            addTimes.add(time);
            logLines.add("add, ID=" + i + ", " + time);
        }

        long addTotalTime = addTimes.stream().mapToLong(Long::longValue).sum();
        long addMedianTime = calculateMedian(addTimes);
        logLines.add("addTotalCount=" + size);
        logLines.add("addTotalTime=" + addTotalTime);
        logLines.add("addMedianTime=" + addMedianTime);

        // 2. Получение (get) - случайные ключи
        int getCount = Math.max(1, size / 10);
        for (int i = 0; i < getCount; i++) {
            String key = "device-" + random.nextInt(size);
            long start = System.nanoTime();
            map.get(key);
            long end = System.nanoTime();
            getTimes.add(end - start);
        }
        long getTotalTime = getTimes.stream().mapToLong(Long::longValue).sum();
        long getMedianTime = calculateMedian(getTimes);
        logLines.add("getTotalCount=" + getCount);
        logLines.add("getTotalTime=" + getTotalTime);
        logLines.add("getMedianTime=" + getMedianTime);

        // 3. Обновление (put с существующим ключом)
        int updateCount = Math.max(1, size / 10);
        for (int i = 0; i < updateCount; i++) {
            String key = "device-" + random.nextInt(size);
            DataPacket newPacket = generatePacket(size + i);
            long start = System.nanoTime();
            map.put(key, newPacket);
            long end = System.nanoTime();
            updateTimes.add(end - start);
        }
        long updateTotalTime = updateTimes.stream().mapToLong(Long::longValue).sum();
        long updateMedianTime = calculateMedian(updateTimes);
        logLines.add("updateTotalCount=" + updateCount);
        logLines.add("updateTotalTime=" + updateTotalTime);
        logLines.add("updateMedianTime=" + updateMedianTime);

        // 4. Удаление (remove)
        int removeCount = Math.max(1, size / 10);
        for (int i = 0; i < removeCount; i++) {
            String key = "device-" + random.nextInt(size);
            long start = System.nanoTime();
            map.remove(key);
            long end = System.nanoTime();
            removeTimes.add(end - start);
        }
        long removeTotalTime = removeTimes.stream().mapToLong(Long::longValue).sum();
        long removeMedianTime = calculateMedian(removeTimes);
        logLines.add("removeTotalCount=" + removeCount);
        logLines.add("removeTotalTime=" + removeTotalTime);
        logLines.add("removeMedianTime=" + removeMedianTime);

        // Возвращаем массив из 4 значений
        return new long[]{addTotalTime, getTotalTime, updateTotalTime, removeTotalTime};
    }

    /**
     * Вычисляет медиану списка значений.
     */
    private long calculateMedian(List<Long> values) {
        if (values.isEmpty()) return 0;
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 0) {
            return (sorted.get(middle - 1) + sorted.get(middle)) / 2;
        } else {
            return sorted.get(middle);
        }
    }

    /**
     * Генерирует тестовый пакет данных.
     */
    private DataPacket generatePacket(int index) {
        return new DataPacket(
                "COMPANY_" + (100 + random.nextInt(900)),
                "device-" + index,
                "10.0." + random.nextInt(256) + "." + (1 + random.nextInt(254)),
                "г. Зеленоград, корп. " + (1000 + random.nextInt(500)),
                Map.of("calculator", random.nextInt(100), "gallery", random.nextInt(200))
        );
    }

    /**
     * Записывает лог в файл.
     */
    private void writeLogToFile(String logFile) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(logFile))) {
            for (String line : logLines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    /**
     * Возвращает рекомендуемую коллекцию.
     */
    public String getRecommendedCollection() {
        return recommendedCollection;
    }

    /**
     * Точка входа для запуска профилировщика.
     */
    public static void main(String[] args) throws IOException {
        PerformanceProfiler profiler = new PerformanceProfiler();
        int[] sizes = {10, 100, 1000, 10000, 100000};
        String logFile = "collection_benchmark.log";
        
        System.out.println("Запуск профилировщика производительности...");
        String recommended = profiler.runBenchmark(sizes, logFile);
        System.out.println("Профилирование завершено.");
        System.out.println("Рекомендуемая коллекция: " + recommended);
        System.out.println("Лог сохранён в: " + logFile);
    }
}
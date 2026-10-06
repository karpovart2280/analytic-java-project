package ru.miet.geopopularity.gui;

/**
 * Вычисляет оптимальные параметры обработки батча.
 * 
 * Цели:
 * 1. Общее время обработки: 25-30 секунд
 * 2. Количество обновлений UI: ~25 за весь батч
 * 3. Минимальная задержка на пакет: 1 мс (иначе цикл проходит мгновенно)
 */
public class BatchUpdateCalculator {
    
    /** Целевое время обработки в миллисекундах (25 секунд) */
    private static final long TARGET_TIME_MS = 25_000;
    
    /** Желаемое количество обновлений UI за весь батч */
    private static final int TARGET_UPDATES_COUNT = 25;
    
    /** Минимальная задержка на пакет в мс (защита от мгновенного прохода) */
    private static final long MIN_DELAY_PER_PACKET = 1;
    
    /** Минимальное количество пакетов в интервале */
    private static final int MIN_PACKETS_PER_INTERVAL = 50;
    
    /** Максимальное количество пакетов в интервале */
    private static final int MAX_PACKETS_PER_INTERVAL = 10_000;
    
    /**
     * Вычисляет задержку на один пакет в миллисекундах.
     * Гарантирует минимум 1 мс, чтобы цикл не проходил мгновенно.
     */
    public static long calculateDelayPerPacket(int totalPackets) {
        if (totalPackets <= 0) return MIN_DELAY_PER_PACKET;
        
        long delay = TARGET_TIME_MS / totalPackets;
        
        // КРИТИЧЕСКИ ВАЖНО: минимум 1 мс
        return Math.max(MIN_DELAY_PER_PACKET, delay);
    }
    
    /**
     * Вычисляет интервал обновления UI в количестве пакетов.
     */
    public static int calculateUpdateInterval(int totalPackets) {
        if (totalPackets <= 1000) {
            return 50;
        }
        
        int interval = totalPackets / TARGET_UPDATES_COUNT;
        return Math.max(MIN_PACKETS_PER_INTERVAL, 
                       Math.min(MAX_PACKETS_PER_INTERVAL, interval));
    }
    
    /**
     * Вычисляет реальное время обработки с учётом минимальной задержки.
     */
    public static long estimateRealProcessingTime(int totalPackets, long delayPerPacket) {
        return totalPackets * delayPerPacket;
    }
    
    /**
     * Возвращает описание стратегии обработки.
     */
    public static String describeStrategy(int totalPackets, long delayPerPacket, int updateInterval) {
        long totalTime = estimateRealProcessingTime(totalPackets, delayPerPacket);
        int updatesCount = totalPackets / updateInterval;
        
        return String.format(
            "Batch: %d packets, delay: %d ms/packet, " +
            "interval: %d packets, ~%d UI updates, " +
            "estimated time: ~%d sec",
            totalPackets, delayPerPacket, updateInterval, 
            updatesCount, totalTime / 1000
        );
    }
}
package ru.miet.geopopularity.gui;

public class BatchUpdateCalculator {
    
    /** Целевое общее время обработки в мс */
    private static final long TARGET_TOTAL_TIME_MS = 15_000;
    
    /** Желаемое количество обновлений UI за весь батч */
    private static final int TARGET_UPDATES_COUNT = 25;
    
    /** Минимальное количество пакетов в интервале */
    private static final int MIN_PACKETS_PER_INTERVAL = 1;
    
    /** Максимальное количество пакетов в интервале */
    private static final int MAX_PACKETS_PER_INTERVAL = 1_000_000_000;
    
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
     * Вычисляет задержку в мс, которую нужно добавить ПРИ ОБНОВЛЕНИИ UI, 
     * чтобы растянуть обработку на целевое время.
     */
    public static long calculateStepDelay(int totalPackets, int updateInterval) {
        int totalSteps = totalPackets / updateInterval;
        if (totalSteps <= 0) return 0;
        
        // Делим общее целевое время на количество шагов
        long delayPerStep = TARGET_TOTAL_TIME_MS / totalSteps;
        
        // Ограничиваем разумными пределами (от 50 мс до 500 мс на шаг)
        return Math.max(50, Math.min(500, delayPerStep));
    }
    
    public static String describeStrategy(int totalPackets, int updateInterval, long stepDelay) {
        int steps = totalPackets / updateInterval;
        long estimatedTime = steps * stepDelay;
        
        return String.format(
            "Batch: %d packets, interval: %d packets, steps: %d, " +
            "step delay: %d ms, estimated total time: ~%d sec",
            totalPackets, updateInterval, steps, stepDelay, estimatedTime / 1000
        );
    }
}
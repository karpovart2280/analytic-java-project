package ru.miet.geopopularity.util;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Менеджер банов по IP.
 * 
 * Правила:
 * - Лимит: 100 запросов за 5 минут с одного IP
 * - Бан: 10 минут
 * - Хранение: in-memory (для прототипа)
 */
public class IpBanManager {

    private static final int REQUEST_LIMIT = 100;         // запросов
    private static final int WINDOW_MINUTES = 5;          // за период
    private static final int BAN_MINUTES = 10;            // бан на

    private final Map<String, AtomicInteger> requestCounts = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> bannedUntil = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> windowStart = new ConcurrentHashMap<>();

    public boolean isBanned(String ipHash) {
        LocalDateTime banEnd = bannedUntil.get(ipHash);
        if (banEnd == null) return false;
        
        if (LocalDateTime.now().isAfter(banEnd)) {
            // Бан истёк — очищаем
            bannedUntil.remove(ipHash);
            requestCounts.remove(ipHash);
            windowStart.remove(ipHash);
            return false;
        }
        return true;
    }

    /**
     * Регистрирует запрос. Возвращает true, если запрос разрешён.
     */
    public boolean recordRequest(String ipHash) {
        if (isBanned(ipHash)) return false;

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime window = windowStart.get(ipHash);
        
        // Если новое окно или старое истекло
        if (window == null || now.isAfter(window.plusMinutes(WINDOW_MINUTES))) {
            windowStart.put(ipHash, now);
            requestCounts.put(ipHash, new AtomicInteger(1));
            return true;
        }

        int count = requestCounts.get(ipHash).incrementAndGet();
        if (count > REQUEST_LIMIT) {
            bannedUntil.put(ipHash, now.plusMinutes(BAN_MINUTES));
            System.out.println("[BAN] IP " + ipHash + " забанен до " + now.plusMinutes(BAN_MINUTES));
            return false;
        }
        return true;
    }

    public int getActiveBans() {
        return (int) bannedUntil.entrySet().stream()
            .filter(e -> LocalDateTime.now().isBefore(e.getValue()))
            .count();
    }
}
package ru.miet.geopopularity.util;

/**
 * Интерфейс для передачи событий в GUI.
 * Реализуется DashboardApp для получения уведомлений о warnings и errors.
 */
public interface EventBus {
    void onWarning(String timestamp, String device, String message);
    void onError(String timestamp, String device, String message);
}
package ru.miet.geopopularity.util;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Общий класс обработки ошибок, сообщений и логирования.
 * Реализует требования ЛР 3: централизованная обработка, счетчик ошибок, запись в лог-файл.
 */
public class AppErrLog {
    
    private final List<Exception> errList;
    private final Logger log;
    private FileHandler fileHandler;
    private int errCounter; // Счетчик ошибок (требование ЛР 3)
    private EventBus eventBus;

    public AppErrLog() {
        this.errList = new ArrayList<>();
        this.errCounter = 0;
        
        // Инициализация стандартного логгера Java
        this.log = Logger.getLogger(AppErrLog.class.getName());
        this.log.setLevel(Level.ALL);

        try {
            // Создаем обработчик для записи в файл "app_errors.log" (true = дописывать в конец)
            this.fileHandler = new FileHandler("app_errors.log", true);
            this.fileHandler.setFormatter(new SimpleFormatter());
            this.log.addHandler(this.fileHandler);
        } catch (IOException e) {
            System.err.println("Критическая ошибка: не удалось инициализировать файловый логгер. " + e.getMessage());
        }
    }

    public void setEventBus(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    /**
     * Добавляет ошибку в список и увеличивает счетчик.
     */
    public int addErr(Exception e) {
        errList.add(e);
        errCounter++;
        return errCounter;
    }

    /**
     * Добавляет ошибку в список, увеличивает счетчик и записывает в лог-файл.
     */
    public int addErrWithLog(Exception e) {
        errList.add(e);
        errCounter++;
        log.log(Level.SEVERE, "Ошибка #" + errCounter + ": " + e.getMessage(), e);
        return errCounter;
    }

    /**
     * Возвращает общее количество зафиксированных ошибок.
     */
    public int getErrCount() {
        return errCounter;
    }

    /**
     * Выводит текст ошибки в консоль ошибок (System.err).
     */
    public void showErrText(Exception e) {
        System.err.println("[ОШИБКА] " + e.getMessage());
    }

    /**
     * Фиксирует ошибку в списке и возвращает новое обернутое исключение 
     * для проброса (throw) на вышестоящий уровень (требование ЛР 3).
     */
    public Exception makeErr(Exception e) {
        addErrWithLog(e);
        return new Exception("Обернутое исключение: " + e.getMessage(), e);
    }

    /**
     * Выводит итоговую сводку по ошибкам в конце работы программы.
     */
    public void printSummary() {
        System.out.println("\n=== Сводка обработки ошибок ===");
        System.out.println("Всего зафиксировано ошибок: " + getErrCount());
        if (getErrCount() > 0) {
            System.out.println("Подробный отчет сохранен в файле: app_errors.log");
        }
    }

    /**
     * Записывает информационное сообщение в лог.
     */
    public void logInfo(String message) {
        log.log(Level.INFO, message);
        System.out.println("[INFO] " + message);
    }

    /**
     * Освобождает ресурсы логгера (хорошая практика).
     */
    public void close() {
        if (fileHandler != null) {
            fileHandler.close();
        }
    }
}
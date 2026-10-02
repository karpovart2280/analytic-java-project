package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.util.AppErrLog;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Менеджер для работы с файлом "базы данных".
 * Реализует CRUD операции: Create, Read, Update, Delete.
 * Использует буферизованные потоки (требование ЛР4).
 */
public class DatabaseManager {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static final String RECORD_SEPARATOR = "---";
    private static final String FIELD_SEPARATOR = "=";

    private final String databaseFilePath;
    private final AppErrLog errLog;
    private final List<DataPacket> cache; // Кэш для быстрого доступа

    public DatabaseManager(String databaseFilePath, AppErrLog errLog) {
        this.databaseFilePath = databaseFilePath;
        this.errLog = errLog;
        this.cache = new ArrayList<>();
    }

    /**
     * Читает все объекты из файла базы данных.
     * Использует BufferedReader для эффективного чтения (требование ЛР4).
     * 
     * @return список прочитанных пакетов
     */
    public List<DataPacket> readAll() {
        cache.clear();
        File dbFile = new File(databaseFilePath);

        // Проверяем существование файла (требование ЛР4: использование класса File)
        if (!dbFile.exists()) {
            System.out.println("[DB] Файл базы данных не существует: " + databaseFilePath);
            return cache;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(dbFile))) {
            String line;
            DataPacket currentPacket = null;
            String appKey = null, deviceId = null, ipAddress = null, rawAddress = null;
            Map<String, Integer> moduleUsage = new HashMap<>();

            while ((line = reader.readLine()) != null) {
                line = line.trim();

                if (line.equals(RECORD_SEPARATOR)) {
                    // Конец записи — сохраняем пакет
                    if (currentPacket != null) {
                        cache.add(currentPacket);
                    }
                    currentPacket = null;
                    moduleUsage = new HashMap<>();
                    continue;
                }

                if (line.startsWith("appKey")) {
                    appKey = line.split(FIELD_SEPARATOR, 2)[1];
                } else if (line.startsWith("deviceId")) {
                    deviceId = line.split(FIELD_SEPARATOR, 2)[1];
                } else if (line.startsWith("ipAddress")) {
                    ipAddress = line.split(FIELD_SEPARATOR, 2)[1];
                } else if (line.startsWith("rawAddress")) {
                    rawAddress = line.split(FIELD_SEPARATOR, 2)[1];
                } else if (line.startsWith("moduleUsage.")) {
                    String[] parts = line.substring(12).split(FIELD_SEPARATOR, 2);
                    if (parts.length == 2) {
                        moduleUsage.put(parts[0], Integer.parseInt(parts[1]));
                    }
                }

                // Создаём пакет, когда все поля заполнены
                if (appKey != null && deviceId != null && currentPacket == null) {
                    currentPacket = new DataPacket(appKey, deviceId, ipAddress, rawAddress, moduleUsage);
                }
            }

            // Добавляем последний пакет
            if (currentPacket != null) {
                cache.add(currentPacket);
            }

            System.out.println("[DB] Прочитано записей: " + cache.size());
            errLog.logInfo("Чтение из БД: " + cache.size() + " записей");

        } catch (IOException e) {
            errLog.addErrWithLog(e);
            System.err.println("[DB] Ошибка чтения: " + e.getMessage());
        }

        return cache;
    }

    /**
     * Записывает все объекты в файл базы данных.
     * Использует BufferedWriter для эффективной записи (требование ЛР4).
     * 
     * @param packets список пакетов для записи
     * @return true если запись успешна
     */
    public boolean writeAll(List<DataPacket> packets) {
        File dbFile = new File(databaseFilePath);

        // Создаём директории, если их нет (требование ЛР4: использование mkdirs)
        File parentDir = dbFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(dbFile))) {
            for (DataPacket packet : packets) {
                writer.write("appKey" + FIELD_SEPARATOR + packet.appKey());
                writer.newLine();
                writer.write("deviceId" + FIELD_SEPARATOR + packet.deviceId());
                writer.newLine();
                writer.write("ipAddress" + FIELD_SEPARATOR + (packet.ipAddress() != null ? packet.ipAddress() : "null"));
                writer.newLine();
                writer.write("rawAddress" + FIELD_SEPARATOR + (packet.rawAddress() != null ? packet.rawAddress() : "null"));
                writer.newLine();

                // Записываем модули использования
                for (Map.Entry<String, Integer> entry : packet.moduleUsage().entrySet()) {
                    writer.write("moduleUsage." + entry.getKey() + FIELD_SEPARATOR + entry.getValue());
                    writer.newLine();
                }

                writer.write(RECORD_SEPARATOR);
                writer.newLine();
            }

            System.out.println("[DB] Записано записей: " + packets.size());
            errLog.logInfo("Запись в БД: " + packets.size() + " записей");
            return true;

        } catch (IOException e) {
            errLog.addErrWithLog(e);
            System.err.println("[DB] Ошибка записи: " + e.getMessage());
            return false;
        }
    }

    /**
     * Добавляет новый пакет в базу данных.
     * 
     * @param packet пакет для добавления
     * @return true если добавление успешно
     */
    public boolean add(DataPacket packet) {
        cache.add(packet);
        return writeAll(cache);
    }

    /**
     * Удаляет пакет по deviceId.
     * 
     * @param deviceId идентификатор устройства
     * @return true если удаление успешно
     */
    public boolean delete(String deviceId) {
        boolean removed = cache.removeIf(p -> p.deviceId().equals(deviceId));
        if (removed) {
            writeAll(cache);
            System.out.println("[DB] Удалён пакет: " + deviceId);
        }
        return removed;
    }

    /**
     * Обновляет пакет по deviceId.
     * 
     * @param deviceId идентификатор устройства
     * @param newPacket новый пакет
     * @return true если обновление успешно
     */
    public boolean update(String deviceId, DataPacket newPacket) {
        for (int i = 0; i < cache.size(); i++) {
            if (cache.get(i).deviceId().equals(deviceId)) {
                cache.set(i, newPacket);
                writeAll(cache);
                System.out.println("[DB] Обновлён пакет: " + deviceId);
                return true;
            }
        }
        return false;
    }

    /**
     * Получает размер кэша.
     */
    public int size() {
        return cache.size();
    }
}
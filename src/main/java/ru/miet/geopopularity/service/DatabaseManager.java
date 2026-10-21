package ru.miet.geopopularity.service;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.util.AppErrLog;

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

        if (!dbFile.exists()) {
            System.out.println("[DB] Файл базы данных не существует: " + databaseFilePath);
            return cache;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(dbFile))) {
            String appKey = "";
            String deviceId = "";
            String ipAddress = null;
            String rawAddress = null;
            Map<String, Integer> moduleUsage = new HashMap<>();
            
            // Переменные для новых полей
            String clothingCategory = "НЕИЗВЕСТНО";
            String season = "МЕЖСЕЗОН";
            int priceRub = 0;
            int quantity = 1;

            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                if (line.equals(RECORD_SEPARATOR)) {
                    // При встрече разделителя создаем объект и добавляем в кэш
                    DataPacket packet = new DataPacket(
                        appKey, deviceId, ipAddress, rawAddress, 
                        moduleUsage, clothingCategory, season, priceRub, quantity
                    );
                    cache.add(packet);

                    // Сбрасываем переменные для следующей записи
                    appKey = ""; deviceId = ""; ipAddress = null; rawAddress = null;
                    moduleUsage = new HashMap<>();
                    clothingCategory = "НЕИЗВЕСТНО"; season = "МЕЖСЕЗОН";
                    priceRub = 0; quantity = 1;
                    continue;
                }

                // Парсинг полей
                if (line.startsWith("appKey" + FIELD_SEPARATOR)) {
                    appKey = line.substring(line.indexOf(FIELD_SEPARATOR) + 1).trim();
                } else if (line.startsWith("deviceId" + FIELD_SEPARATOR)) {
                    deviceId = line.substring(line.indexOf(FIELD_SEPARATOR) + 1).trim();
                } else if (line.startsWith("ipAddress" + FIELD_SEPARATOR)) {
                    String val = line.substring(line.indexOf(FIELD_SEPARATOR) + 1).trim();
                    ipAddress = "null".equals(val) ? null : val;
                } else if (line.startsWith("rawAddress" + FIELD_SEPARATOR)) {
                    String val = line.substring(line.indexOf(FIELD_SEPARATOR) + 1).trim();
                    rawAddress = "null".equals(val) ? null : val;
                } else if (line.startsWith("moduleUsage.")) {
                    String[] parts = line.split("\\" + FIELD_SEPARATOR);
                    if (parts.length == 2) {
                        String key = parts[0].substring("moduleUsage.".length());
                        moduleUsage.put(key, Integer.parseInt(parts[1].trim()));
                    }
                } 
                else if (line.startsWith("clothingCategory" + FIELD_SEPARATOR)) {
                    clothingCategory = line.substring(line.indexOf(FIELD_SEPARATOR) + 1).trim();
                } else if (line.startsWith("season" + FIELD_SEPARATOR)) {
                    season = line.substring(line.indexOf(FIELD_SEPARATOR) + 1).trim();
                } else if (line.startsWith("priceRub" + FIELD_SEPARATOR)) {
                    priceRub = Integer.parseInt(line.substring(line.indexOf(FIELD_SEPARATOR) + 1).trim());
                } else if (line.startsWith("quantity" + FIELD_SEPARATOR)) {
                    quantity = Integer.parseInt(line.substring(line.indexOf(FIELD_SEPARATOR) + 1).trim());
                }
            }
            
            System.out.println("[DB] Прочитано записей из файла: " + cache.size());
            return cache;

        } catch (IOException | NumberFormatException e) {
            errLog.addErrWithLog(e);
            System.err.println("[DB] Ошибка чтения: " + e.getMessage());
            return cache;
        }
    }

    /**
     * Записывает все объекты в файл базы данных.
     * 
     * @param packets список пакетов для записи
     * @return true если запись успешна
     */
        public boolean writeAll(List<DataPacket> packets) {
        File dbFile = new File(databaseFilePath);

        // Создаём директории, если их нет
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

                writer.write("clothingCategory" + FIELD_SEPARATOR + (packet.clothingCategory() != null ? packet.clothingCategory() : "НЕИЗВЕСТНО"));
                writer.newLine();
                writer.write("season" + FIELD_SEPARATOR + (packet.season() != null ? packet.season() : "МЕЖСЕЗОН"));
                writer.newLine();
                writer.write("priceRub" + FIELD_SEPARATOR + packet.priceRub());
                writer.newLine();
                writer.write("quantity" + FIELD_SEPARATOR + packet.quantity());
                writer.newLine();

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
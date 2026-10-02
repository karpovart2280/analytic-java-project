package ru.miet.geopopularity.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Загрузчик конфигурационного файла.
 * Читает настройки из config.properties при старте приложения.
 */
public class ConfigLoader {

    private final Properties properties;
    private final AppErrLog errLog;

    public ConfigLoader(AppErrLog errLog) {
        this.properties = new Properties();
        this.errLog = errLog;
    }

    /**
     * Загружает конфигурацию из файла.
     * Сначала ищет файл по указанному пути, затем в ресурсах класса.
     * 
     * @param configPath путь к конфигурационному файлу
     * @return true если загрузка успешна
     */
    public boolean loadConfig(String configPath) {
        InputStream inputStream = null;
        
        try {
            File configFile = new File(configPath);
            
            // Проверяем существование файла (требование ЛР4: использование класса File)
            if (configFile.exists() && configFile.canRead()) {
                inputStream = new FileInputStream(configFile);
                System.out.println("[Config] Загрузка конфигурации из файла: " + configFile.getAbsolutePath());
            } else {
                // Пытаемся загрузить из ресурсов класса (для работы из JAR)
                inputStream = ConfigLoader.class.getResourceAsStream("/" + configPath);
                if (inputStream == null) {
                    throw new FileNotFoundException("Конфигурационный файл не найден: " + configPath);
                }
                System.out.println("[Config] Загрузка конфигурации из ресурсов класса");
            }
            
            // Загружаем свойства (требование ЛР4: работа с Properties)
            properties.load(inputStream);
            System.out.println("[Config] Конфигурация успешно загружена");
            System.out.println("[Config] Пользователь: " + getUsername());
            System.out.println("[Config] Группа: " + getUserGroup());
            System.out.println("[Config] Режим отладки: " + isDebugMode());
            
            return true;
            
        } catch (FileNotFoundException e) {
            errLog.addErrWithLog(e);
            System.err.println("[Config] Ошибка: " + e.getMessage());
            return false;
        } catch (IOException e) {
            errLog.addErrWithLog(e);
            System.err.println("[Config] Ошибка чтения конфигурации: " + e.getMessage());
            return false;
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close(); // Требование ЛР4: закрытие потоков
                } catch (IOException e) {
                    errLog.addErrWithLog(e);
                }
            }
        }
    }

    // Геттеры для параметров конфигурации
    
    public String getUsername() {
        return properties.getProperty("username", "default_user");
    }

    public String getPassword() {
        return properties.getProperty("password", "");
    }

    public String getUserGroup() {
        return properties.getProperty("userGroup", "user");
    }

    public boolean isDebugMode() {
        return Boolean.parseBoolean(properties.getProperty("debugMode", "false"));
    }

    public boolean isAutoTestMode() {
        return Boolean.parseBoolean(properties.getProperty("autoTestMode", "false"));
    }

    public String getLogFile() {
        return properties.getProperty("logFile", "app_errors.log");
    }

    public String getDatabaseFile() {
        return properties.getProperty("databaseFile", "data/geo_database.dat");
    }

    public int getMatchThresholdMeters() {
        return Integer.parseInt(properties.getProperty("matchThresholdMeters", "50000"));
    }

    public int getBatchSize() {
        return Integer.parseInt(properties.getProperty("batchSize", "1000"));
    }

    /**
     * Получает значение любого параметра по ключу.
     */
    public String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }
}
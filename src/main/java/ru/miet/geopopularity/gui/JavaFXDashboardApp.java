package ru.miet.geopopularity.gui;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;
import ru.miet.geopopularity.service.AddressGeocoder;
import ru.miet.geopopularity.service.DataBatchProcessor;
import ru.miet.geopopularity.service.DefaultLocationResolver;
import ru.miet.geopopularity.service.IpGeocoder;
import ru.miet.geopopularity.service.IpValidator;
import ru.miet.geopopularity.service.LocationResolver;
import ru.miet.geopopularity.service.StubAddressGeocoder;
import ru.miet.geopopularity.service.StubIpValidator;
import ru.miet.geopopularity.util.AppErrLog;
import ru.miet.geopopularity.util.CityRegistry;
import simulator.EnrichedTrafficEvent;
import simulator.EventGenerator;


public class JavaFXDashboardApp extends Application {

    private AppErrLog errLog;
    private LocationResolver resolver;
    private DataBatchProcessor processor;
    
    private volatile boolean isRunning = false;
    private Thread processingThread;
    
    // UI Components
    private TabPane tabPane;
    private ListView<String> warningsList;
    private ListView<String> errorsList;
    private TextArea statisticsArea;
    private TextField batchSizeField;
    private TextField conflictThresholdField;
    private Button startButton;
    private Button stopButton;
    private ComboBox<String> warningFilterCombo;
    private ComboBox<String> errorFilterCombo;
    
    // Data
    private ObservableList<String> warningsData = FXCollections.observableArrayList();
    private ObservableList<String> errorsData = FXCollections.observableArrayList();
    
    private Map<String, Integer> cityStats = new HashMap<>();
    private int scenarioMatch = 0;
    private int scenarioIpOnly = 0;
    private int scenarioAddrOnly = 0;
    private int scenarioConflict = 0;
    private int scenarioInvalidIp = 0;
    private int scenarioBothNull = 0;

    @Override
    public void start(Stage primaryStage) {
        errLog = new AppErrLog();
        
        primaryStage.setTitle("GeoPopularity Dashboard - JavaFX");
        
        tabPane = new TabPane();
        
        // Вкладка 1: Statistics
        Tab statsTab = createStatisticsTab();
        statsTab.setText("Statistics");
        statsTab.setClosable(false);
        
        // Вкладка 2: Warnings
        Tab warningsTab = createWarningsTab();
        warningsTab.setText("Warnings");
        warningsTab.setClosable(false);
        
        // Вкладка 3: Errors
        Tab errorsTab = createErrorsTab();
        errorsTab.setText("Errors");
        errorsTab.setClosable(false);
        
        // Вкладка 4: Management
        Tab controlTab = createControlTab();
        controlTab.setText("Management");
        controlTab.setClosable(false);
        
        tabPane.getTabs().addAll(statsTab, warningsTab, errorsTab, controlTab);
        tabPane.setStyle("-fx-background-color: #1e1e1e;");
        
        Scene scene = new Scene(tabPane, 1200, 800);
        
        // Подключаем CSS если есть
        java.net.URL cssUrl = getClass().getResource("/css/dark-theme.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private Tab createStatisticsTab() {
        Tab tab = new Tab();
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.setStyle("-fx-background-color: #252525;");
        
        Label titleLabel = new Label("Статистика обработки");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        
        statisticsArea = new TextArea();
        statisticsArea.setEditable(false);
        statisticsArea.getStyleClass().add("statistics-area");
        statisticsArea.setPrefHeight(600);
        
        content.getChildren().addAll(titleLabel, statisticsArea);
        tab.setContent(content);
        return tab;
    }

    private Tab createWarningsTab() {
        Tab tab = new Tab();
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.setStyle("-fx-background-color: #252525;");
        
        Label titleLabel = new Label("Warnings");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ffaa00;");
        
        // Фильтр
        HBox filterBox = new HBox(10);
        Label filterLabel = new Label("Фильтр:");
        filterLabel.setStyle("-fx-text-fill: #ffffff;");
        warningFilterCombo = new ComboBox<>();
        warningFilterCombo.getItems().addAll("Все", "Конфликт IP/Адрес", "Только адрес", "Только IP");
        warningFilterCombo.setValue("Все");
        warningFilterCombo.setOnAction(e -> applyWarningFilter());
        
        filterBox.getChildren().addAll(filterLabel, warningFilterCombo);
        
        // Список предупреждений
        warningsList = new ListView<>();
        warningsList.setStyle("-fx-background-color: #1e1e1e;");
        warningsList.setCellFactory(param -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #ffaa00; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
                }
            }
        });
        
        content.getChildren().addAll(titleLabel, filterBox, warningsList);
        tab.setContent(content);
        return tab;
    }

    private Tab createErrorsTab() {
        Tab tab = new Tab();
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.setStyle("-fx-background-color: #252525;");
        
        Label titleLabel = new Label("Errors");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ff4444;");
        
        // Фильтр
        HBox filterBox = new HBox(10);
        Label filterLabel = new Label("Фильтр:");
        filterLabel.setStyle("-fx-text-fill: #ffffff;");
        errorFilterCombo = new ComboBox<>();
        errorFilterCombo.getItems().clear();
        errorFilterCombo.getItems().addAll("Все", "Невалидный IP", "Оба null", "Утечка IP", "Системная ошибка");
        errorFilterCombo.setValue("Все");
        errorFilterCombo.setOnAction(e -> applyErrorFilter());
        
        filterBox.getChildren().addAll(filterLabel, errorFilterCombo);
        
        // Список ошибок
        errorsList = new ListView<>();
        errorsList.setStyle("-fx-background-color: #1e1e1e;");
        errorsList.setCellFactory(param -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #ff4444; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
                }
            }
        });
        
        content.getChildren().addAll(titleLabel, filterBox, errorsList);
        tab.setContent(content);
        return tab;
    }

    private Tab createControlTab() {
        Tab tab = new Tab();
        VBox content = new VBox(15);
        content.setPadding(new Insets(20));
        content.setStyle("-fx-background-color: #252525;");
        content.setAlignment(Pos.CENTER);
        
        Label titleLabel = new Label("Управление обработкой");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        
        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        
        // Размер батча
        Label batchSizeLabel = new Label("Размер батча:");
        batchSizeLabel.setStyle("-fx-text-fill: #ffffff;");
        batchSizeField = new TextField("500");
        batchSizeField.setPrefWidth(200);
        batchSizeField.setStyle("-fx-background-color: #3c3c3c; -fx-text-fill: #ffffff;");
        
        // Порог конфликта
        Label thresholdLabel = new Label("Порог конфликта (км):");
        thresholdLabel.setStyle("-fx-text-fill: #ffffff;");
        conflictThresholdField = new TextField("50");
        conflictThresholdField.setPrefWidth(200);
        conflictThresholdField.setStyle("-fx-background-color: #3c3c3c; -fx-text-fill: #ffffff;");
        
        grid.add(batchSizeLabel, 0, 0);
        grid.add(batchSizeField, 1, 0);
        grid.add(thresholdLabel, 0, 1);
        grid.add(conflictThresholdField, 1, 1);
        
        // Кнопки
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        
        startButton = new Button("Старт");
        startButton.setPrefWidth(120);
        startButton.setStyle("-fx-background-color: #0078d4; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20 10 20;");
        startButton.setOnAction(e -> startProcessing());
        
        stopButton = new Button("Стоп");
        stopButton.setPrefWidth(120);
        stopButton.setDisable(true);
        stopButton.setStyle("-fx-background-color: #d44040; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20 10 20;");
        stopButton.setOnAction(e -> stopProcessing());
        
        buttonBox.getChildren().addAll(startButton, stopButton);
        
        content.getChildren().addAll(titleLabel, grid, buttonBox);
        tab.setContent(content);
        return tab;
    }

    private void startProcessing() {
        isRunning = true;
        startButton.setDisable(true);
        stopButton.setDisable(false);
        
        int batchSize = Integer.parseInt(batchSizeField.getText());
        int conflictThreshold = Integer.parseInt(conflictThresholdField.getText());
        
        processingThread = new Thread(() -> {
            try {
                processBatch(batchSize, conflictThreshold);
            } catch (Exception e) {
                Platform.runLater(() -> showError("Критическая ошибка: " + e.getMessage()));
                e.printStackTrace();
            } finally {
                Platform.runLater(() -> {
                    isRunning = false;
                    startButton.setDisable(false);
                    stopButton.setDisable(true);
                });
            }
        });
        processingThread.setDaemon(true);
        processingThread.start();
    }

    private void stopProcessing() {
        isRunning = false;
        if (processingThread != null) {
            processingThread.interrupt();
        }
    }

    private void processBatch(int batchSize, int conflictThreshold) {
        AtomicInteger scenarioIpLeakCount = new AtomicInteger(0);
        Platform.runLater(() -> {
            warningsData.clear();
            errorsData.clear();
            cityStats.clear();
            scenarioMatch = 0;
            scenarioIpOnly = 0;
            scenarioAddrOnly = 0;
            scenarioConflict = 0;
            scenarioInvalidIp = 0;
            scenarioBothNull = 0;
            statisticsArea.clear();
            warningsList.getItems().clear();
            errorsList.getItems().clear();
            scenarioIpLeakCount.set(0);
        });
        
        IpValidator ipValidator = new StubIpValidator();
        IpGeocoder ipGeocoder = ipAddress -> {
            simulator.GeoIpResolver geoIpResolver = new simulator.SyntheticGeoIpResolver();
            simulator.GeoLocation simLocation = geoIpResolver.resolve(ipAddress);
            return convertSimulatorLocation(simLocation);
        };
        
        AddressGeocoder addressGeocoder = new StubAddressGeocoder();
        resolver = new DefaultLocationResolver(ipValidator, ipGeocoder, addressGeocoder, errLog);
        ((DefaultLocationResolver) resolver).setConflictThresholdMeters(conflictThreshold * 1000.0);
        
        EventGenerator generator = new EventGenerator();
        LocalDateTime to = LocalDateTime.now();
        LocalDateTime from = to.minusHours(24);
        List<EnrichedTrafficEvent> enrichedEvents = generator.generate(batchSize, from, to);
        
        List<DataPacket> packets = new ArrayList<>();
        Random random = new Random();
        
        for (EnrichedTrafficEvent event : enrichedEvents) {
            int roll = random.nextInt(100);
            
            if (roll < 75) {
                packets.add(convertToDataPacket(event, false, random));
            } else if (roll < 85) {
                DataPacket p = convertToDataPacket(event, false, random);
                packets.add(new DataPacket(p.appKey(), p.deviceId(), p.ipAddress(), null, p.moduleUsage()));
            } else if (roll < 90) {
                DataPacket p = convertToDataPacket(event, false, random);
                packets.add(new DataPacket(p.appKey(), p.deviceId(), null, p.rawAddress(), p.moduleUsage()));
            } else if (roll < 95) {
                packets.add(convertToDataPacket(event, true, random));
            } else if (roll < 98) {
                DataPacket p = convertToDataPacket(event, false, random);
                packets.add(new DataPacket(p.appKey(), p.deviceId(), "999.999.999.999", p.rawAddress(), p.moduleUsage()));
            } else {
                DataPacket p = convertToDataPacket(event, false, random);
                packets.add(new DataPacket(p.appKey(), p.deviceId(), null, null, p.moduleUsage()));
            }
        }
        
        long startTime = System.currentTimeMillis();
        long delayPerPacket = 10000L / packets.size();
        
        AtomicInteger warningCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);
        AtomicInteger scenarioMatchCount = new AtomicInteger(0);
        AtomicInteger scenarioIpOnlyCount = new AtomicInteger(0);
        AtomicInteger scenarioAddrOnlyCount = new AtomicInteger(0);
        AtomicInteger scenarioConflictCount = new AtomicInteger(0);
        AtomicInteger scenarioInvalidIpCount = new AtomicInteger(0);
        AtomicInteger scenarioBothNullCount = new AtomicInteger(0);
        
        for (int i = 0; i < packets.size() && isRunning; i++) {
            DataPacket packet = packets.get(i);
            
            try {
                boolean hasInvalidIp = packet.ipAddress() != null && !ipValidator.isValid(packet.ipAddress());
                boolean bothNull = packet.ipAddress() == null && packet.rawAddress() == null;
                
                if (hasInvalidIp) {
                    String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date());
                    String errorMsg = "Невалидный IP-адрес: " + packet.ipAddress();
                    Platform.runLater(() -> addError(timestamp, packet.deviceId(), errorMsg, "Невалидный IP"));
                    errorCount.incrementAndGet();
                    scenarioInvalidIpCount.incrementAndGet();
                    continue;
                }
                
                if (bothNull) {
                    String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date());
                    String errorMsg = "Критическая ошибка: отсутствуют и IP, и адрес";
                    Platform.runLater(() -> addError(timestamp, packet.deviceId(), errorMsg, "Оба null"));
                    errorCount.incrementAndGet();
                    scenarioBothNullCount.incrementAndGet();
                    continue;
                }
                
                // Определяем тип пакета для статистики
                boolean isLeak = checkIpLeak(packet);

                if (isLeak) {
                    // Утечка IP — это отдельная категория ошибки
                    scenarioIpLeakCount.incrementAndGet();
                    String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date());
                    String errorMsg = "Обнаружена утечка IP-адреса в непредназначенные поля пакета";
                    Platform.runLater(() -> addError(timestamp, packet.deviceId(), errorMsg, "Утечка IP"));
                    errorCount.incrementAndGet();
                }

                if (packet.ipAddress() != null && packet.rawAddress() == null) {
                    scenarioIpOnlyCount.incrementAndGet();
                } else if (packet.ipAddress() == null && packet.rawAddress() != null) {
                    scenarioAddrOnlyCount.incrementAndGet();
                } else if (packet.ipAddress() != null && packet.rawAddress() != null) { }
                
                GeoLocation location = resolver.resolve(packet);
                String city = location.city();
                Platform.runLater(() -> cityStats.merge(city, 1, Integer::sum));
                
                if (location.source() == LocationSource.IP_AND_ADDRESS_CONFLICT) {
                    String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date());
                    String message = String.format("Несовпадение локации: IP=%s, адрес=%s", 
                            packet.ipAddress(), packet.rawAddress());
                    Platform.runLater(() -> addWarning(timestamp, packet.deviceId(), message, "Конфликт IP/Адрес"));
                    warningCount.incrementAndGet();
                    scenarioConflictCount.incrementAndGet();
                } else if (packet.ipAddress() != null && packet.rawAddress() != null) {
                    scenarioMatchCount.incrementAndGet();
                }
                
                // Для "Только IP" и "Только адрес" добавляем предупреждения
                if (packet.rawAddress() == null && packet.ipAddress() != null) {
                    String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date());
                    String message = "Отсутствует адрес, используется только IP: " + packet.ipAddress();
                    Platform.runLater(() -> addWarning(timestamp, packet.deviceId(), message, "Только IP"));
                    warningCount.incrementAndGet();
                }
                
                if (packet.ipAddress() == null && packet.rawAddress() != null) {
                    String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date());
                    String message = "Отсутствует IP, используется только адрес: " + packet.rawAddress();
                    Platform.runLater(() -> addWarning(timestamp, packet.deviceId(), message, "Только адрес"));
                    warningCount.incrementAndGet();
                }
                
            } catch (Exception e) {
                String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date());
                final String errorMsg = e.getMessage();
                Platform.runLater(() -> addError(timestamp, packet.deviceId(), errorMsg, "Системная ошибка"));
                errorCount.incrementAndGet();
            }
            
            try {
                Thread.sleep(delayPerPacket);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            
            if ((i + 1) % 50 == 0) {
                final int finalI = i + 1;
                Platform.runLater(() -> 
                    updateStatistics(finalI, packets.size(), warningCount.get(), errorCount.get(),
                        scenarioMatchCount.get(), scenarioIpOnlyCount.get(), scenarioAddrOnlyCount.get(),
                        scenarioConflictCount.get(), scenarioInvalidIpCount.get(), scenarioBothNullCount.get(), scenarioIpLeakCount.get()));
            }
        }
        
        long endTime = System.currentTimeMillis();
        Platform.runLater(() -> {
            updateStatistics(packets.size(), packets.size(), warningCount.get(), errorCount.get(),
                scenarioMatchCount.get(), scenarioIpOnlyCount.get(), scenarioAddrOnlyCount.get(),
                scenarioConflictCount.get(), scenarioInvalidIpCount.get(), scenarioBothNullCount.get(), scenarioIpLeakCount.get());
            statisticsArea.appendText("\n=== Обработка завершена ===\n");
            statisticsArea.appendText("Время: " + (endTime - startTime) + " мс\n");
            statisticsArea.appendText("Обработано: " + packets.size() + " пакетов\n");
            statisticsArea.appendText("Предупреждений: " + warningCount.get() + "\n");
            statisticsArea.appendText("Ошибок: " + errorCount.get() + "\n");
        });
    }

    private void addWarning(String timestamp, String device, String message, String category) {
        String entry = String.format("[%s] %s: %s", timestamp, device, message);
        warningsData.add(entry + " |" + category);
        warningsList.getItems().add(entry);
        warningsList.scrollTo(warningsList.getItems().size() - 1);
    }

    private void addError(String timestamp, String device, String message, String category) {
        String entry = String.format("[%s] %s: %s", timestamp, device, message);
        errorsData.add(entry + " |" + category);
        errorsList.getItems().add(entry);
        errorsList.scrollTo(errorsList.getItems().size() - 1);
    }

    private boolean isIpLeak(String message) {
        // Проверяем, содержит ли сообщение IP-адрес (потенциальная утечка)
        if (message == null) return false;
        
        // Паттерн для поиска IP-адреса в тексте
        String ipPattern = "\\b\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\b";
        return message.matches(".*" + ipPattern + ".*");
    }

    private void updateStatistics(int processed, int totalPackets, int warnings, int errors,
                              int match, int ipOnly, int addrOnly, int conflict, int invalidIp, int bothNull, int ipLeak) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Статистика обработки ===\n\n");
        sb.append("Распределение по сценариям:\n");
        sb.append(String.format("[SUCCESS]\tIP + Адрес совпадают:\t%d (%.1f%%)\n", 
                match, 100.0 * match / totalPackets));
        sb.append(String.format("[WARNING]\tТолько IP:\t\t%d (%.1f%%)\n", 
                ipOnly, 100.0 * ipOnly / totalPackets));
        sb.append(String.format("[WARNING]\tТолько адрес:\t\t%d (%.1f%%)\n", 
                addrOnly, 100.0 * addrOnly / totalPackets));
        sb.append(String.format("[WARNING]\tКонфликт:\t\t%d (%.1f%%)\n", 
                conflict, 100.0 * conflict / totalPackets));
        sb.append(String.format("[WARNING]\tНевалидный IP:\t\t%d (%.1f%%)\n", 
                invalidIp, 100.0 * invalidIp / totalPackets));
        sb.append(String.format("[ERROR]\t\tОба null:\t\t%d (%.1f%%)\n\n", 
                bothNull, 100.0 * bothNull / totalPackets));
        sb.append(String.format("[ERROR]\tУтечка IP:\t\t%d (%.1f%%)\n\n", 
            ipLeak, 100.0 * ipLeak / totalPackets));
        
        sb.append(String.format("Предупреждений: %d\n", warnings));
        sb.append(String.format("Ошибок: %d\n\n", errors));
        
        sb.append("Распределение по городам:\n");
        cityStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .forEach(entry -> 
                    sb.append(String.format("  %-25s: %d\n", entry.getKey(), entry.getValue())));
        
        statisticsArea.setText(sb.toString());
    }

    private void applyWarningFilter() {
        String filter = warningFilterCombo.getValue();
        warningsList.getItems().clear();
        
        for (String entry : warningsData) {
            String category = entry.substring(entry.lastIndexOf("|") + 1);
            String displayText = entry.substring(0, entry.lastIndexOf("|"));
            
            if (filter.equals("Все") || category.equals(filter)) {
                warningsList.getItems().add(displayText);
            }
        }
    }

    private void applyErrorFilter() {
        String filter = errorFilterCombo.getValue();
        errorsList.getItems().clear();
        
        for (String entry : errorsData) {
            String category = entry.substring(entry.lastIndexOf("|") + 1);
            String displayText = entry.substring(0, entry.lastIndexOf("|"));
            
            if (filter.equals("Все") || category.equals(filter)) {
                errorsList.getItems().add(displayText);
            }
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private GeoLocation convertSimulatorLocation(simulator.GeoLocation simLocation) {
        if (simLocation == null) {
            return GeoLocation.unknown();
        }

        return new GeoLocation(
                "Россия",
                simLocation.region(),
                null,
                simLocation.city(),
                null,
                simLocation.latitude(),
                simLocation.longitude(),
                LocationSource.FROM_IP
        );
    }

    private DataPacket convertToDataPacket(EnrichedTrafficEvent event, boolean createConflict, Random random) {
        String ipAddress = event.ipAddress();
        String rawAddress;
        
        if (createConflict) {
            String conflictCity = CityRegistry.getRandomDifferentCity(event.location().city(), random);
            rawAddress = "г. " + conflictCity + ", ул. Ленина, д. 1";
        } else {
            rawAddress = "г. " + event.location().city() + ", ул. Ленина, д. 1";
        }
        
        return new DataPacket(
                "APP_KEY_" + (100 + random.nextInt(900)),
                event.ipAddress().replace(".", "-"),
                ipAddress,
                rawAddress,
                Map.of(
                    "calculator", random.nextInt(100),
                    "gallery", random.nextInt(200),
                    "database", random.nextInt(50)
                )
        );
    }

    /**
     * Проверяет объект DataPacket на "утечку" IP-адреса в непредназначенные поля
     * с использованием рефлексии. IP должен храниться только в поле ipAddress.
     * Если IP обнаружен в appKey, deviceId или moduleUsage — это утечка.
     */
    private boolean checkIpLeak(DataPacket packet) {
        if (packet == null || packet.ipAddress() == null) {
            return false;
        }
        
        String ipPattern = "\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}";
        String ipValue = packet.ipAddress();
        
        try {
            Class<?> clazz = packet.getClass();
            for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
                field.setAccessible(true);
                
                // Пропускаем само поле ipAddress — там IP быть должен
                if (field.getName().equals("ipAddress")) {
                    continue;
                }
                
                Object value = field.get(packet);
                if (value == null) {
                    continue;
                }
                
                // Проверяем String-поля
                if (value instanceof String) {
                    String strValue = (String) value;
                    if (strValue.contains(ipValue) || strValue.matches(".*" + ipPattern + ".*")) {
                        System.err.println("[SECURITY] Утечка IP в поле '" + field.getName() 
                                + "': " + strValue);
                        return true;
                    }
                }

                if (value instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<Object, Object> mapValue = (Map<Object, Object>) value;
                    for (Map.Entry<?, ?> entry : mapValue.entrySet()) {
                        String keyStr = String.valueOf(entry.getKey());
                        String valStr = String.valueOf(entry.getValue());
                        if (keyStr.contains(ipValue) || valStr.contains(ipValue)
                                || keyStr.matches(".*" + ipPattern + ".*")
                                || valStr.matches(".*" + ipPattern + ".*")) {
                            System.err.println("[SECURITY] Утечка IP в Map-поле '" 
                                    + field.getName() + "': ключ=" + keyStr + ", значение=" + valStr);
                            return true;
                        }
                    }
                }
            }
        } catch (IllegalAccessException e) {
            System.err.println("[SECURITY] Ошибка рефлексии при проверке утечки IP: " + e.getMessage());
        }
        
        return false;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
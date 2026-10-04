package ru.miet.geopopularity.gui;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;
import ru.miet.geopopularity.service.AddressGeocoder;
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
    
    private volatile boolean isRunning = false;
    private Thread processingThread;
    
    // UI Components
    private TabPane tabPane;
    private ListView<String> warningsList;
    private ListView<String> errorsList;
    private Label statisticsLabel;
    private TextField batchSizeField;
    private TextField conflictThresholdField;
    private Button startButton;
    private Button stopButton;
    private ComboBox<String> warningFilterCombo;
    private ComboBox<String> errorFilterCombo;
    private ImageView cityChartView;
    private Label warningStatsText;
    private Label errorStatsText;

    // Данные для графиков
    private List<Integer> processedPackets = new ArrayList<>();
    private List<Long> processingTime = new ArrayList<>();
    private List<Integer> cumulativeWarnings = new ArrayList<>();
    private List<Integer> cumulativeErrors = new ArrayList<>();

    // UI компоненты для вкладки Graphics
    private ImageView performanceChartView;
    private ImageView stabilityChartView;
    
    // Data
    private ObservableList<String> warningsData = FXCollections.observableArrayList();
    private ObservableList<String> errorsData = FXCollections.observableArrayList();
    private FilteredList<String> filteredWarnings;
    private FilteredList<String> filteredErrors;
    
    private final Map<String, Integer> cityStats = new HashMap<>();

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

        // Вкладка 4: Graphics
        Tab graphicsTab = createGraphicsTab();
        graphicsTab.setText("Graphics");
        graphicsTab.setClosable(false);
        
        // Вкладка 5: Management
        Tab controlTab = createControlTab();
        controlTab.setText("Management");
        controlTab.setClosable(false);
        
        tabPane.getTabs().addAll(statsTab, warningsTab, errorsTab, graphicsTab, controlTab);
        tabPane.setStyle("-fx-background-color: #1e1e1e;");

        tabPane.setTabMinWidth(120);
        tabPane.setTabMaxWidth(120);
        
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
        
        VBox content = new VBox(15);
        content.setPadding(new Insets(15));
        content.setStyle("-fx-background-color: #252525;");
        
        Label titleLabel = new Label("Статистика обработки");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        
        // Label вместо TextArea — автоматически подстраивается под высоту текста
        statisticsLabel = new Label();
        statisticsLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-family: 'Consolas'; -fx-font-size: 13px;");
        statisticsLabel.setWrapText(true);
        statisticsLabel.setMaxWidth(Double.MAX_VALUE);
        
        // Место для графика
        cityChartView = new ImageView();
        cityChartView.setFitWidth(800);
        cityChartView.setPreserveRatio(true);
        cityChartView.setStyle("-fx-background-color: #1e1e1e;");
        
        content.getChildren().addAll(titleLabel, statisticsLabel, cityChartView);
        
        // ScrollPane для всей вкладки — чтобы можно было проскроллить к графику
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #252525;");
        
        tab.setContent(scrollPane);
        tab.setText("Statistics");
        tab.setClosable(false);
        return tab;
    }

        private Tab createWarningsTab() {
            Tab tab = new Tab();
            
            VBox content = new VBox(10);
            content.setPadding(new Insets(15));
            content.setStyle("-fx-background-color: #252525;");
            
            Label titleLabel = new Label("Warnings");
            titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ffaa00;");
            
            HBox filterBox = new HBox(10);
            Label filterLabel = new Label("Фильтр:");
            filterLabel.setStyle("-fx-text-fill: #ffffff;");
            warningFilterCombo = new ComboBox<>();
            warningFilterCombo.getItems().addAll("Все", "Конфликт IP/Адрес", "Только адрес", "Только IP");
            warningFilterCombo.setValue("Все");
            warningFilterCombo.setOnAction(e -> applyWarningFilter());
            filterBox.getChildren().addAll(filterLabel, warningFilterCombo);
            
            warningsList = new ListView<>();
            warningsList.setStyle("-fx-background-color: #1e1e1e;");
            warningsList.setPrefHeight(400);

            // Инициализация FilteredList и привязка к ListView
            filteredWarnings = new FilteredList<>(warningsData, p -> true);
            warningsList.setItems(filteredWarnings);

            warningsList.setCellFactory(param -> new ListCell<String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        // Обрезаем служебный суффикс "|Категория" перед отображением
                        String displayText = item.contains("|") 
                            ? item.substring(0, item.lastIndexOf("|")) 
                            : item;
                        setText(displayText);
                        setStyle("-fx-text-fill: #ffaa00; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
                    }
                }
            });
            
            // 1. Статичный заголовок мини-статистики
            Label statsTitle = new Label("Статистика предупреждений:");
            statsTitle.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px;");
            
            // 2. Динамический текст (присваиваем полю класса!)
            warningStatsText = new Label("Всего: 0 | Конфликтов: 0 | Только IP: 0 | Только адрес: 0");
            warningStatsText.setStyle("-fx-text-fill: #ffaa00; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
            
            content.getChildren().addAll(titleLabel, filterBox, warningsList, statsTitle, warningStatsText);
            
            ScrollPane scrollPane = new ScrollPane(content);
            scrollPane.setFitToWidth(true);
            scrollPane.setStyle("-fx-background-color: #252525;");
            
            tab.setContent(scrollPane);
            tab.setText("Warnings");
            tab.setClosable(false);
            return tab;
        }

        private Tab createErrorsTab() {
            Tab tab = new Tab();
            
            VBox content = new VBox(10);
            content.setPadding(new Insets(15));
            content.setStyle("-fx-background-color: #252525;");
            
            Label titleLabel = new Label("Errors");
            titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ff4444;");
            
            HBox filterBox = new HBox(10);
            Label filterLabel = new Label("Фильтр:");
            filterLabel.setStyle("-fx-text-fill: #ffffff;");
            errorFilterCombo = new ComboBox<>();
            errorFilterCombo.getItems().addAll("Все", "Невалидный IP", "Оба null", "Утечка IP", "Системная ошибка");
            errorFilterCombo.setValue("Все");
            errorFilterCombo.setOnAction(e -> applyErrorFilter());
            filterBox.getChildren().addAll(filterLabel, errorFilterCombo);
            
            errorsList = new ListView<>();
            errorsList.setStyle("-fx-background-color: #1e1e1e;");
            errorsList.setPrefHeight(400);

            // Инициализация FilteredList и привязка к ListView
            filteredErrors = new FilteredList<>(errorsData, p -> true);
            errorsList.setItems(filteredErrors);

            errorsList.setCellFactory(param -> new ListCell<String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        // Обрезаем служебный суффикс "|Категория"
                        String displayText = item.contains("|") 
                            ? item.substring(0, item.lastIndexOf("|")) 
                            : item;
                        setText(displayText);
                        setStyle("-fx-text-fill: #ff4444; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
                    }
                }
            });
            
            // 1. Статичный заголовок мини-статистики
            Label statsTitle = new Label("Статистика ошибок:");
            statsTitle.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px;");
            
            // 2. Динамический текст (присваиваем полю класса!)
            errorStatsText = new Label("Всего: 0 | Невалидный IP: 0 | Оба null: 0 | Утечка IP: 0 | Системные: 0");
            errorStatsText.setStyle("-fx-text-fill: #ff4444; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
            
            content.getChildren().addAll(titleLabel, filterBox, errorsList, statsTitle, errorStatsText);
            
            ScrollPane scrollPane = new ScrollPane(content);
            scrollPane.setFitToWidth(true);
            scrollPane.setStyle("-fx-background-color: #252525;");
            
            tab.setContent(scrollPane);
            tab.setText("Errors");
            tab.setClosable(false);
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

  private Tab createGraphicsTab() {
        Tab tab = new Tab();
        
        VBox content = new VBox(15);
        content.setPadding(new Insets(15));
        content.setStyle("-fx-background-color: #252525;");
        
        Label titleLabel = new Label("Графики производительности и стабильности");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        
        Label performanceLabel = new Label("Производительность системы");
        performanceLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 14px;");
        
        performanceChartView = new ImageView();
        performanceChartView.setFitWidth(800);
        performanceChartView.setPreserveRatio(true);
        performanceChartView.setStyle("-fx-background-color: #1e1e1e;");
        
        Label stabilityLabel = new Label("Стабильность обработки");
        stabilityLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 14px;");
        
        stabilityChartView = new ImageView();
        stabilityChartView.setFitWidth(800);
        stabilityChartView.setPreserveRatio(true);
        stabilityChartView.setStyle("-fx-background-color: #1e1e1e;");
        
        content.getChildren().addAll(titleLabel, performanceLabel, performanceChartView, 
                                    stabilityLabel, stabilityChartView);
        
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #252525;");
        
        tab.setContent(scrollPane);
        tab.setText("Graphics");
        tab.setClosable(false);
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
                Platform.runLater(() -> showError("Ошибка: " + e.getMessage()));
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
            statisticsLabel.setText("");
            warningsList.getItems().clear();
            errorsList.getItems().clear();
            
            // Очищаем данные графиков
            processedPackets.clear();
            processingTime.clear();
            cumulativeWarnings.clear();
            cumulativeErrors.clear();
            if (performanceChartView != null) performanceChartView.setImage(null);
            if (stabilityChartView != null) stabilityChartView.setImage(null);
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
                    String errorMsg = "Ошибка: отсутствуют и IP, и адрес";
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
                long currentTime = System.currentTimeMillis();
                
                Platform.runLater(() -> {
                    processedPackets.add(finalI);
                    processingTime.add(currentTime - startTime);
                    cumulativeWarnings.add(warningCount.get());
                    cumulativeErrors.add(errorCount.get());
                    
                    updateStatistics(finalI, packets.size(), warningCount.get(), errorCount.get(),
                        scenarioMatchCount.get(), scenarioIpOnlyCount.get(), scenarioAddrOnlyCount.get(),
                        scenarioConflictCount.get(), scenarioInvalidIpCount.get(), scenarioBothNullCount.get(),
                        scenarioIpLeakCount.get());
                });
            }
        }
        
        long endTime = System.currentTimeMillis();
        Platform.runLater(() -> {
            updateStatistics(packets.size(), packets.size(), warningCount.get(), errorCount.get(),
                scenarioMatchCount.get(), scenarioIpOnlyCount.get(), scenarioAddrOnlyCount.get(),
                scenarioConflictCount.get(), scenarioInvalidIpCount.get(), scenarioBothNullCount.get(), scenarioIpLeakCount.get());
            StringBuilder finalText = new StringBuilder(statisticsLabel.getText());
            finalText.append("\n=== Обработка завершена ===\n");
            finalText.append("Время: " + (endTime - startTime) + " мс\n");
            finalText.append("Обработано: " + packets.size() + " пакетов\n");
            finalText.append("Предупреждений: " + warningCount.get() + "\n");
            finalText.append("Ошибок: " + errorCount.get() + "\n");
            statisticsLabel.setText(finalText.toString());
        });
    }

    private void addWarning(String timestamp, String device, String message, String category) {
        String entry = String.format("[%s] %s: %s", timestamp, device, message);
        // Сохраняем категорию отдельно для фильтрации
        warningsData.add(entry + " |" + category);
    }

    private void addError(String timestamp, String device, String message, String category) {
        String entry = String.format("[%s] %s: %s", timestamp, device, message);
        errorsData.add(entry + " |" + category);
    }

    private void updateStatistics(int processed, int totalPackets, int warnings, int errors,
                              int match, int ipOnly, int addrOnly, int conflict, int invalidIp, int bothNull, int ipLeak) {

        StringBuilder sb = new StringBuilder();
        sb.append("Распределение по сценариям:\n");
        sb.append(String.format("[SUCCESS]\tIP + Адрес совпадают:\t%d (%.1f%%)\n", 
                match, 100.0 * match / totalPackets));
        sb.append(String.format("[WARNING]\tТолько IP:\t\t%d (%.1f%%)\n", 
                ipOnly, 100.0 * ipOnly / totalPackets));
        sb.append(String.format("[WARNING]\tТолько адрес:\t\t%d (%.1f%%)\n", 
                addrOnly, 100.0 * addrOnly / totalPackets));
        sb.append(String.format("[WARNING]\tКонфликт:\t\t%d (%.1f%%)\n", 
                conflict, 100.0 * conflict / totalPackets));
        sb.append(String.format("[ERROR]\t\tНевалидный IP:\t\t%d (%.1f%%)\n", 
                invalidIp, 100.0 * invalidIp / totalPackets));
        sb.append(String.format("[ERROR]\t\tОба null:\t\t%d (%.1f%%)\n\n", 
                bothNull, 100.0 * bothNull / totalPackets));
        sb.append(String.format("[ERROR]\t\tУтечка IP:\t\t%d (%.1f%%)\n\n", 
            ipLeak, 100.0 * ipLeak / totalPackets));
        
        sb.append(String.format("Предупреждений: %d\n", warnings));
        sb.append(String.format("Ошибок: %d\n\n", errors));
        
        sb.append("Распределение по городам (Топ-10):\n");
        cityStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .forEach(entry -> 
                    sb.append(String.format("  %-25s: %d\n", entry.getKey(), entry.getValue())));
        
        statisticsLabel.setText(sb.toString());

        // Обновляем график по городам
        Image cityChartImage = createCityBarChartImage();
        if (cityChartView != null && cityChartImage != null) {
            cityChartView.setImage(cityChartImage);
        }

        // Обновляем графики производительности и стабильности
        Image performanceChartImage = createPerformanceChartImage();
        if (performanceChartView != null && performanceChartImage != null) {
            performanceChartView.setImage(performanceChartImage);
        }

        Image stabilityChartImage = createStabilityChartImage();
        if (stabilityChartView != null && stabilityChartImage != null) {
            stabilityChartView.setImage(stabilityChartImage);
        }

        // Обновляем мини-статистику Warnings
        if (warningStatsText != null) {
            warningStatsText.setText(String.format(
                "Всего: %d | Конфликтов: %d | Только IP: %d | Только адрес: %d",
                warnings, conflict, ipOnly, addrOnly));
        }
        
        // Обновляем мини-статистику Errors
        if (errorStatsText != null) {
            int systemicErrors = errors - invalidIp - bothNull - ipLeak;
            errorStatsText.setText(String.format(
                "Всего: %d | Невалидный IP: %d | Оба null: %d | Утечка IP: %d | Системные: %d",
                errors, invalidIp, bothNull, ipLeak, systemicErrors));
        }
    }

    private void applyWarningFilter() {
        String filter = warningFilterCombo.getValue();
        filteredWarnings.setPredicate(item -> {
            if (filter.equals("Все")) return true;
            String category = item.substring(item.lastIndexOf("|") + 1);
            return category.equals(filter);
        });
    }

    private void applyErrorFilter() {
        String filter = errorFilterCombo.getValue();
        filteredErrors.setPredicate(item -> {
            if (filter.equals("Все")) return true;
            String category = item.substring(item.lastIndexOf("|") + 1);
            return category.equals(filter);
        });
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

    /**
     * Создаёт столбчатую диаграмму распределения по городам через XChart
     * и возвращает её как JavaFX Image для отображения.
     */
    private Image createCityBarChartImage() {
        if (cityStats.isEmpty()) {
            return null;
        }
        
        CategoryChart chart = new CategoryChartBuilder()
                .width(800)
                .height(400)
                .title("Распределение пакетов по городам (Топ-10)")
                .xAxisTitle("Город")
                .yAxisTitle("Количество пакетов")
                .build();
        
        // Настройка стиля для тёмной темы
        chart.getStyler().setChartBackgroundColor(new java.awt.Color(30, 30, 30));
        chart.getStyler().setPlotBackgroundColor(new java.awt.Color(37, 37, 37));
        chart.getStyler().setAxisTickLabelsColor(java.awt.Color.WHITE);
        chart.getStyler().setChartFontColor(java.awt.Color.WHITE);
        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setXAxisLabelRotation(45);
        
        // Сортируем города по убыванию и берём топ-10
        List<Map.Entry<String, Integer>> sortedCities = cityStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .collect(java.util.stream.Collectors.toList());
        
        List<String> xData = new ArrayList<>();
        List<Integer> yData = new ArrayList<>();
        
        for (Map.Entry<String, Integer> entry : sortedCities) {
            xData.add(entry.getKey());
            yData.add(entry.getValue());
        }
        
        chart.addSeries("Пакеты", xData, yData);
        
        try {
            byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapEncoder.BitmapFormat.PNG);
            return new Image(new ByteArrayInputStream(pngBytes));
        } catch (Exception e) {
            System.err.println("Ошибка создания графика: " + e.getMessage());
            return null;
        }
    }

    /**
     * Создаёт график зависимости времени обработки от количества пакетов.
     */
    private Image createPerformanceChartImage() {
        if (processedPackets.isEmpty()) {
            return null;
        }
        
        CategoryChart chart = new CategoryChartBuilder()
                .width(800)
                .height(350)
                .title("Производительность: время обработки от количества пакетов")
                .xAxisTitle("Обработано пакетов")
                .yAxisTitle("Время (мс)")
                .build();
        
        // Настройка стиля для тёмной темы
        chart.getStyler().setChartBackgroundColor(new java.awt.Color(30, 30, 30));
        chart.getStyler().setPlotBackgroundColor(new java.awt.Color(37, 37, 37));
        chart.getStyler().setAxisTickLabelsColor(java.awt.Color.WHITE);
        chart.getStyler().setChartFontColor(java.awt.Color.WHITE);
        chart.getStyler().setLegendVisible(true);
        chart.getStyler().setXAxisLabelRotation(45);
        
        // Добавляем данные
        List<String> xData = new ArrayList<>();
        List<Long> yData = new ArrayList<>();
        
        for (int i = 0; i < processedPackets.size(); i++) {
            xData.add(String.valueOf(processedPackets.get(i)));
            yData.add(processingTime.get(i));
        }
        
        chart.addSeries("Время обработки (мс)", xData, yData);
        
        try {
            byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapEncoder.BitmapFormat.PNG);
            return new Image(new ByteArrayInputStream(pngBytes));
        } catch (Exception e) {
            System.err.println("Ошибка создания графика производительности: " + e.getMessage());
            return null;
        }
    }

    /**
     * Создаёт график накопительного количества ошибок и предупреждений.
     */
    private Image createStabilityChartImage() {
        if (processedPackets.isEmpty()) {
            return null;
        }
        
        CategoryChart chart = new CategoryChartBuilder()
                .width(800)
                .height(350)
                .title("Стабильность: накопительные ошибки и предупреждения")
                .xAxisTitle("Обработано пакетов")
                .yAxisTitle("Количество")
                .build();
        
        // Настройка стиля для тёмной темы
        chart.getStyler().setChartBackgroundColor(new java.awt.Color(30, 30, 30));
        chart.getStyler().setPlotBackgroundColor(new java.awt.Color(37, 37, 37));
        chart.getStyler().setAxisTickLabelsColor(java.awt.Color.WHITE);
        chart.getStyler().setChartFontColor(java.awt.Color.WHITE);
        chart.getStyler().setLegendVisible(true);
        chart.getStyler().setXAxisLabelRotation(45);
        
        // Добавляем данные
        List<String> xData = new ArrayList<>();
        List<Integer> warningsData = new ArrayList<>();
        List<Integer> errorsData = new ArrayList<>();
        
        for (int i = 0; i < processedPackets.size(); i++) {
            xData.add(String.valueOf(processedPackets.get(i)));
            warningsData.add(cumulativeWarnings.get(i));
            errorsData.add(cumulativeErrors.get(i));
        }
        
        chart.addSeries("Предупреждения", xData, warningsData);
        chart.addSeries("Ошибки", xData, errorsData);
        
        try {
            byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapEncoder.BitmapFormat.PNG);
            return new Image(new ByteArrayInputStream(pngBytes));
        } catch (Exception e) {
            System.err.println("Ошибка создания графика стабильности: " + e.getMessage());
            return null;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
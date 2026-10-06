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
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.style.Styler;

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
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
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
    private List<Integer> cumulativeWarnings = new ArrayList<>();
    private List<Integer> cumulativeErrors = new ArrayList<>();

    // UI компоненты для вкладки Graphics
    private InteractiveChartView stabilityChartView;

    // Данные для графика активности по приложениям
    private List<Integer> appProcessedPackets = new ArrayList<>();
    private List<Integer> calculatorUsage = new ArrayList<>();
    private List<Integer> galleryUsage = new ArrayList<>();
    private List<Integer> databaseUsage = new ArrayList<>();

    // Состояние переключателя вида графика активности
    private boolean isCumulativeView = true; // Общий режим для всех графиков
    private Label cumulativeModeLabel;       // Подпись "Накопительный"
    private Label differentialModeLabel;     // Подпись "Дифференциальный"

    // UI компонент для графика активности
    private InteractiveChartView appActivityChartView;
    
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
        
        // === Заголовок ===
        Label titleLabel = new Label("Warnings");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ffaa00;");
        
        // === Фильтр ===
        Label filterLabel = new Label("Фильтр:");
        filterLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 12px;");
        
        warningFilterCombo = new ComboBox<>();
        warningFilterCombo.getItems().addAll("Все", "Только IP", "Только адрес", "Конфликт", "Невалидный IP");
        warningFilterCombo.setValue("Все");
        warningFilterCombo.setStyle("-fx-background-color: #333333; -fx-text-fill: #ffffff;");
        warningFilterCombo.setOnAction(e -> applyWarningFilter());
        
        HBox filterRow = new HBox(10);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.getChildren().addAll(filterLabel, warningFilterCombo);
        
        // === ListView ===
        warningsList = new ListView<>();
        warningsList.setStyle("-fx-background-color: #1e1e1e; -fx-control-inner-background: #1e1e1e;");
        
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
                    String displayText = item.contains("|") 
                        ? item.substring(0, item.lastIndexOf("|")) 
                        : item;
                    setText(displayText);
                    setStyle("-fx-text-fill: #ffaa00; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
                }
            }
        });
        
        // === Статистика внизу ===
        warningStatsText = new Label("Всего: 0 | Конфликтов: 0 | Только IP: 0 | Только адрес: 0");
        warningStatsText.setStyle("-fx-background-color: #1e1e1e; -fx-text-fill: #aaaaaa; -fx-font-size: 12px; -fx-padding: 10;");
        warningStatsText.setMaxWidth(Double.MAX_VALUE);
        
        // Верхняя часть: заголовок + фильтр + список
        VBox topContainer = new VBox(10);
        topContainer.setPadding(new Insets(10, 10, 5, 10));
        topContainer.getChildren().addAll(titleLabel, filterRow, warningsList);
        VBox.setVgrow(warningsList, Priority.ALWAYS);
        topContainer.setStyle("-fx-background-color: #1e1e1e;");
        
        // BorderPane: центр = верхний контейнер, низ = статистика
        BorderPane mainLayout = new BorderPane();
        mainLayout.setCenter(topContainer);
        mainLayout.setBottom(warningStatsText);
        mainLayout.setStyle("-fx-background-color: #1e1e1e;");
        
        tab.setContent(mainLayout);
        tab.setText("Warnings");
        tab.setClosable(false);
        return tab;
    }

    private Tab createErrorsTab() {
        Tab tab = new Tab();
        
        // === Заголовок ===
        Label titleLabel = new Label("Errors");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ff4444;");
        
        // === Фильтр ===
        Label filterLabel = new Label("Фильтр:");
        filterLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 12px;");
        
        errorFilterCombo = new ComboBox<>();
        errorFilterCombo.getItems().addAll("Все", "Оба null", "Невалидный IP", "Утечка IP", "Системные");
        errorFilterCombo.setValue("Все");
        errorFilterCombo.setStyle("-fx-background-color: #333333; -fx-text-fill: #ffffff;");
        errorFilterCombo.setOnAction(e -> applyErrorFilter());
        
        HBox filterRow = new HBox(10);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.getChildren().addAll(filterLabel, errorFilterCombo);
        
        // === ListView ===
        errorsList = new ListView<>();
        errorsList.setStyle("-fx-background-color: #1e1e1e; -fx-control-inner-background: #1e1e1e;");
        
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
                    String displayText = item.contains("|") 
                        ? item.substring(0, item.lastIndexOf("|")) 
                        : item;
                    setText(displayText);
                    setStyle("-fx-text-fill: #ff4444; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
                }
            }
        });
        
        // === Статистика внизу ===
        errorStatsText = new Label("Всего: 0 | Невалидный IP: 0 | Оба null: 0 | Утечка IP: 0 | Системные: 0");
        errorStatsText.setStyle("-fx-background-color: #1e1e1e; -fx-text-fill: #aaaaaa; -fx-font-size: 12px; -fx-padding: 10;");
        errorStatsText.setMaxWidth(Double.MAX_VALUE);
        
        // === Собираем layout ===
        VBox topContainer = new VBox(10);
        topContainer.setPadding(new Insets(10, 10, 5, 10));
        topContainer.getChildren().addAll(titleLabel, filterRow, errorsList);
        VBox.setVgrow(errorsList, Priority.ALWAYS);
        topContainer.setStyle("-fx-background-color: #1e1e1e;");
        
        BorderPane mainLayout = new BorderPane();
        mainLayout.setCenter(topContainer);
        mainLayout.setBottom(errorStatsText);
        mainLayout.setStyle("-fx-background-color: #1e1e1e;");
        
        tab.setContent(mainLayout);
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
        
        // Основной контейнер — растягивается на всю ширину
        VBox content = new VBox(15);
        content.setPadding(new Insets(15));
        content.setStyle("-fx-background-color: #252525;");
        
        Label titleLabel = new Label("Графики анализа данных");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        
        // === Переключатель режимов ===
        Label modeTitle = new Label("Режим отображения:");
        modeTitle.setStyle("-fx-text-fill: #aaaaaa; -fx-font-size: 12px;");
        
        cumulativeModeLabel = new Label("Накопительный");
        cumulativeModeLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px; " +
                                    "-fx-underline: true; -fx-cursor: hand; -fx-padding: 5 10 5 10;");
        cumulativeModeLabel.setOnMouseClicked(e -> switchToCumulativeMode(true));
        
        Label separator = new Label(" | ");
        separator.setStyle("-fx-text-fill: #555555; -fx-font-size: 13px;");
        
        differentialModeLabel = new Label("Дифференциальный");
        differentialModeLabel.setStyle("-fx-text-fill: #aaaaaa; -fx-font-size: 13px; " +
                                        "-fx-cursor: hand; -fx-padding: 5 10 5 10;");
        differentialModeLabel.setOnMouseClicked(e -> switchToCumulativeMode(false));
        
        HBox modeSelector = new HBox(5);
        modeSelector.setAlignment(Pos.CENTER_LEFT);
        modeSelector.getChildren().addAll(modeTitle, cumulativeModeLabel, separator, differentialModeLabel);
        
        // === График стабильности ===
        Label stabilityLabel = new Label("Стабильность обработки");
        stabilityLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 14px;");
        
        stabilityChartView = new InteractiveChartView();
        stabilityChartView.setStyle("-fx-background-color: #1e1e1e; -fx-border-color: #444444; -fx-border-width: 1;");
        stabilityChartView.setPrefSize(800, 400);
        
        // Оборачиваем график в контейнер с ограниченной шириной
        HBox stabilityContainer = new HBox(stabilityChartView);
        stabilityContainer.setMaxWidth(800);
        stabilityContainer.setAlignment(Pos.CENTER_LEFT);
        
        // === График активности по приложениям ===
        Label appActivityLabel = new Label("Активность пользователя по приложениям");
        appActivityLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 14px;");
        
        appActivityChartView = new InteractiveChartView();
        appActivityChartView.setStyle("-fx-background-color: #1e1e1e; -fx-border-color: #444444; -fx-border-width: 1;");
        appActivityChartView.setPrefSize(800, 400);
        
        HBox appActivityContainer = new HBox(appActivityChartView);
        appActivityContainer.setMaxWidth(800);
        appActivityContainer.setAlignment(Pos.CENTER_LEFT);
        
        // Собираем всё вместе — контент растягивается на всю ширину
        content.getChildren().addAll(
            titleLabel, 
            modeSelector,
            stabilityLabel, stabilityContainer,
            appActivityLabel, appActivityContainer
        );
        
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);  // Фон растягивается на всю ширину
        scrollPane.setFitToHeight(false);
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
            cumulativeWarnings.clear();
            cumulativeErrors.clear();
            if (stabilityChartView != null) stabilityChartView.resetZoom();
            
             // Очищаем данные графиков
            appProcessedPackets.clear();
            calculatorUsage.clear();
            galleryUsage.clear();
            databaseUsage.clear();
            if (appActivityChartView != null) appActivityChartView.resetZoom();

            if (appActivityChartView != null) {
                appActivityChartView.resetZoom();
            }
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
                
                // Собираем данные для графиков производительности и стабильности
                processedPackets.add(finalI);
                cumulativeWarnings.add(warningCount.get());
                cumulativeErrors.add(errorCount.get());
                
                // Собираем данные по приложениям (суммируем usage за последние 50 пакетов)
                appProcessedPackets.add(finalI);
                
                int calcSum = 0, galSum = 0, dbSum = 0;
                for (int j = Math.max(0, i - 49); j <= i; j++) {
                    Map<String, Integer> usage = packets.get(j).moduleUsage();
                    calcSum += usage.getOrDefault("calculator", 0);
                    galSum += usage.getOrDefault("gallery", 0);
                    dbSum += usage.getOrDefault("database", 0);
                }
                
                // Накапливаем значения (чтобы график рос, как cumulative)
                int prevCalc = calculatorUsage.isEmpty() ? 0 : calculatorUsage.get(calculatorUsage.size() - 1);
                int prevGal = galleryUsage.isEmpty() ? 0 : galleryUsage.get(galleryUsage.size() - 1);
                int prevDb = databaseUsage.isEmpty() ? 0 : databaseUsage.get(databaseUsage.size() - 1);
                
                calculatorUsage.add(prevCalc + calcSum);
                galleryUsage.add(prevGal + galSum);
                databaseUsage.add(prevDb + dbSum);
                
                Platform.runLater(() -> 
                    updateStatistics(finalI, packets.size(), warningCount.get(), errorCount.get(),
                        scenarioMatchCount.get(), scenarioIpOnlyCount.get(), scenarioAddrOnlyCount.get(),
                        scenarioConflictCount.get(), scenarioInvalidIpCount.get(), scenarioBothNullCount.get(),
                        scenarioIpLeakCount.get()));
                
                Platform.runLater(() -> {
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
        sb.append(String.format("[SUCCESS]\tIP + Адрес совпадают:\t%d\t(%.1f%%)\n", 
                match, 100.0 * match / totalPackets));
        sb.append(String.format("[WARNING]\tТолько IP:\t\t%d\t(%.1f%%)\n", 
                ipOnly, 100.0 * ipOnly / totalPackets));
        sb.append(String.format("[WARNING]\tТолько адрес:\t\t%d\t(%.1f%%)\n", 
                addrOnly, 100.0 * addrOnly / totalPackets));
        sb.append(String.format("[WARNING]\tКонфликт:\t\t%d\t(%.1f%%)\n", 
                conflict, 100.0 * conflict / totalPackets));
        sb.append(String.format("[ERROR]\t\tНевалидный IP:\t\t%d\t(%.1f%%)\n", 
                invalidIp, 100.0 * invalidIp / totalPackets));
        sb.append(String.format("[ERROR]\t\tОба null:\t\t%d\t(%.1f%%)\n\n", 
                bothNull, 100.0 * bothNull / totalPackets));
        sb.append(String.format("[ERROR]\t\tУтечка IP:\t\t%d\t(%.1f%%)\n\n", 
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

        updateAllCharts();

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

    private void updateAllCharts() {
        // Обновляем график стабильности
        if (stabilityChartView != null && !processedPackets.isEmpty()) {
            List<Double> xData = new ArrayList<>();
            List<List<Double>> ySeries = new ArrayList<>();
            List<String> seriesNames = List.of("Предупреждения", "Ошибки");
            
            for (int i = 0; i < processedPackets.size(); i++) {
                xData.add((double) processedPackets.get(i));
            }
            
            List<Double> warnings = new ArrayList<>();
            List<Double> errors = new ArrayList<>();
            for (int i = 0; i < processedPackets.size(); i++) {
                if (isCumulativeView) {
                    warnings.add((double) cumulativeWarnings.get(i));
                    errors.add((double) cumulativeErrors.get(i));
                } else {
                    int warnDiff = cumulativeWarnings.get(i) - (i > 0 ? cumulativeWarnings.get(i - 1) : 0);
                    int errDiff = cumulativeErrors.get(i) - (i > 0 ? cumulativeErrors.get(i - 1) : 0);
                    warnings.add((double) warnDiff);
                    errors.add((double) errDiff);
                }
            }
            
            ySeries.add(warnings);
            ySeries.add(errors);
            
            stabilityChartView.initialize(xData, ySeries, seriesNames, this::generateStabilityChart);
        }
        
        // Обновляем график активности
        if (appActivityChartView != null && !appProcessedPackets.isEmpty()) {
            List<Double> xData = new ArrayList<>();
            List<List<Double>> ySeries = new ArrayList<>();
            List<String> seriesNames = List.of("Calculator", "Gallery", "Database");
            
            for (int i = 0; i < appProcessedPackets.size(); i++) {
                xData.add((double) appProcessedPackets.get(i));
            }
            
            List<Double> calc = new ArrayList<>();
            List<Double> gal = new ArrayList<>();
            List<Double> db = new ArrayList<>();
            for (int i = 0; i < appProcessedPackets.size(); i++) {
                if (isCumulativeView) {
                    calc.add((double) calculatorUsage.get(i));
                    gal.add((double) galleryUsage.get(i));
                    db.add((double) databaseUsage.get(i));
                } else {
                    int calcDiff = calculatorUsage.get(i) - (i > 0 ? calculatorUsage.get(i - 1) : 0);
                    int galDiff = galleryUsage.get(i) - (i > 0 ? galleryUsage.get(i - 1) : 0);
                    int dbDiff = databaseUsage.get(i) - (i > 0 ? databaseUsage.get(i - 1) : 0);
                    calc.add((double) calcDiff);
                    gal.add((double) galDiff);
                    db.add((double) dbDiff);
                }
            }
            
            ySeries.add(calc);
            ySeries.add(gal);
            ySeries.add(db);
            
            appActivityChartView.initialize(xData, ySeries, seriesNames, this::generateAppActivityChart);
        }
    }

    /**
     * Обновляет визуальное выделение активной подписи режима.
     * Активная подпись подчеркивается белой тонкой линией.
     */
    private void updateModeLabelsStyle() {
        if (cumulativeModeLabel != null) {
            if (isCumulativeView) {
                cumulativeModeLabel.setStyle(
                    "-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px; " +
                    "-fx-underline: true; -fx-cursor: hand; -fx-padding: 5 10 5 10;");
            } else {
                cumulativeModeLabel.setStyle(
                    "-fx-text-fill: #aaaaaa; -fx-font-size: 13px; " +
                    "-fx-cursor: hand; -fx-padding: 5 10 5 10;");
            }
        }
        
        if (differentialModeLabel != null) {
            if (!isCumulativeView) {
                differentialModeLabel.setStyle(
                    "-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px; " +
                    "-fx-underline: true; -fx-cursor: hand; -fx-padding: 5 10 5 10;");
            } else {
                differentialModeLabel.setStyle(
                    "-fx-text-fill: #aaaaaa; -fx-font-size: 13px; " +
                    "-fx-cursor: hand; -fx-padding: 5 10 5 10;");
            }
        }
    }

    /**
     * Переключает режим отображения графиков и обновляет UI.
     */
    private void switchToCumulativeMode(boolean cumulative) {
        if (isCumulativeView == cumulative) {
            return; // Режим уже активен, ничего не делаем
        }
        
        isCumulativeView = cumulative;
        updateModeLabelsStyle();
        updateAllCharts();
    }

    /**
 * Генерирует график стабильности для заданного диапазона X.
 */
private Image generateStabilityChart(double xMin, double xMax) {
    if (processedPackets.isEmpty()) return null;
    
    // Фильтруем данные по диапазону
    List<Double> filteredX = new ArrayList<>();
    List<Double> filteredWarnings = new ArrayList<>();
    List<Double> filteredErrors = new ArrayList<>();
    
    for (int i = 0; i < processedPackets.size(); i++) {
        double x = processedPackets.get(i);
        if (x >= xMin && x <= xMax) {
            filteredX.add(x);
            
            if (isCumulativeView) {
                filteredWarnings.add((double) cumulativeWarnings.get(i));
                filteredErrors.add((double) cumulativeErrors.get(i));
            } else {
                int warnDiff = cumulativeWarnings.get(i) - (i > 0 ? cumulativeWarnings.get(i - 1) : 0);
                int errDiff = cumulativeErrors.get(i) - (i > 0 ? cumulativeErrors.get(i - 1) : 0);
                filteredWarnings.add((double) warnDiff);
                filteredErrors.add((double) errDiff);
            }
        }
    }
    
    if (filteredX.isEmpty()) return null;
    
    String chartTitle = isCumulativeView ? 
            "Стабильность: накопительные ошибки и предупреждения" : 
            "Стабильность: ошибки и предупреждения по интервалам";

    XYChart chart = new XYChartBuilder()
            .width(800)
            .height(400)
            .title(chartTitle)
            .xAxisTitle("Обработано пакетов")
            .yAxisTitle(isCumulativeView ? "Накопительное количество" : "Количество за интервал")
            .build();
    
    chart.getStyler().setChartBackgroundColor(new java.awt.Color(30, 30, 30));
    chart.getStyler().setPlotBackgroundColor(new java.awt.Color(37, 37, 37));
    chart.getStyler().setAxisTickLabelsColor(java.awt.Color.WHITE);
    chart.getStyler().setChartFontColor(java.awt.Color.WHITE);
    chart.getStyler().setLegendVisible(true);
    chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNE);
    chart.getStyler().setLegendBackgroundColor(new java.awt.Color(50, 50, 50));
    chart.getStyler().setLegendBorderColor(new java.awt.Color(80, 80, 80));
    
    chart.getStyler().setSeriesColors(new java.awt.Color[]{
            new java.awt.Color(255, 170, 0),
            new java.awt.Color(255, 68, 68)
    });
    
    chart.getStyler().setMarkerSize(5);
    
    chart.addSeries("Предупреждения", filteredX, filteredWarnings);
    chart.addSeries("Ошибки", filteredX, filteredErrors);
    
    try {
        byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapEncoder.BitmapFormat.PNG);
        return new javafx.scene.image.Image(new ByteArrayInputStream(pngBytes));
    } catch (Exception e) {
        return null;
    }
}

    /**
     * Генерирует график активности для заданного диапазона X.
     */
    private Image generateAppActivityChart(double xMin, double xMax) {
        if (appProcessedPackets.isEmpty()) return null;
        
        List<Double> filteredX = new ArrayList<>();
        List<Double> filteredCalc = new ArrayList<>();
        List<Double> filteredGal = new ArrayList<>();
        List<Double> filteredDb = new ArrayList<>();
        
        for (int i = 0; i < appProcessedPackets.size(); i++) {
            double x = appProcessedPackets.get(i);
            if (x >= xMin && x <= xMax) {
                filteredX.add(x);
                
                if (isCumulativeView) {
                    filteredCalc.add((double) calculatorUsage.get(i));
                    filteredGal.add((double) galleryUsage.get(i));
                    filteredDb.add((double) databaseUsage.get(i));
                } else {
                    int calcDiff = calculatorUsage.get(i) - (i > 0 ? calculatorUsage.get(i - 1) : 0);
                    int galDiff = galleryUsage.get(i) - (i > 0 ? galleryUsage.get(i - 1) : 0);
                    int dbDiff = databaseUsage.get(i) - (i > 0 ? databaseUsage.get(i - 1) : 0);
                    filteredCalc.add((double) calcDiff);
                    filteredGal.add((double) galDiff);
                    filteredDb.add((double) dbDiff);
                }
            }
        }
        
        if (filteredX.isEmpty()) return null;
        
        String chartTitle = isCumulativeView ? 
                "Активность пользователя по приложениям (Накопительно)" : 
                "Активность пользователя по приложениям (По интервалам)";

        XYChart chart = new XYChartBuilder()
                .width(800)
                .height(400)
                .title(chartTitle)
                .xAxisTitle("Обработано пакетов")
                .yAxisTitle(isCumulativeView ? "Общее использование" : "Использование за интервал")
                .build();
        
        chart.getStyler().setChartBackgroundColor(new java.awt.Color(30, 30, 30));
        chart.getStyler().setPlotBackgroundColor(new java.awt.Color(37, 37, 37));
        chart.getStyler().setAxisTickLabelsColor(java.awt.Color.WHITE);
        chart.getStyler().setChartFontColor(java.awt.Color.WHITE);
        chart.getStyler().setLegendVisible(true);
        chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNE);
        chart.getStyler().setLegendBackgroundColor(new java.awt.Color(50, 50, 50));
        chart.getStyler().setLegendBorderColor(new java.awt.Color(80, 80, 80));
        
        chart.getStyler().setSeriesColors(new java.awt.Color[]{
                new java.awt.Color(0, 120, 212),
                new java.awt.Color(255, 68, 68),
                new java.awt.Color(0, 204, 102)
        });
        
        chart.getStyler().setMarkerSize(5);
        
        chart.addSeries("Calculator", filteredX, filteredCalc);
        chart.addSeries("Gallery", filteredX, filteredGal);
        chart.addSeries("Database", filteredX, filteredDb);
        
        try {
            byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapEncoder.BitmapFormat.PNG);
            return new javafx.scene.image.Image(new ByteArrayInputStream(pngBytes));
        } catch (Exception e) {
            return null;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
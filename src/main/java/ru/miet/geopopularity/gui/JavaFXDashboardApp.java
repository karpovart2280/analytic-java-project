package ru.miet.geopopularity.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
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
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.beans.property.ReadOnlyStringWrapper;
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
import ru.miet.geopopularity.dto.ProductOffer;
import ru.miet.geopopularity.dto.ProductOffer;
import ru.miet.geopopularity.service.AddressGeocoder;
import ru.miet.geopopularity.service.DefaultLocationResolver;
import ru.miet.geopopularity.service.IpGeocoder;
import ru.miet.geopopularity.service.IpValidator;
import ru.miet.geopopularity.service.LocationResolver;
import ru.miet.geopopularity.service.StubIpValidator;
import ru.miet.geopopularity.util.AppErrLog;
import ru.miet.geopopularity.util.CityRegistry;
import ru.miet.geopopularity.util.MarketplaceCsvRepository;

public class JavaFXDashboardApp extends Application {

    // Буфер для лог-записей
    private static class LogEntry {
        final String device;
        final String message;
        final String category;
        LogEntry(String device, String message, String category) {
            this.device = device;
            this.message = message;
            this.category = category;
        }
    }

    private final List<LogEntry> pendingWarnings = new ArrayList<>();
    private final List<LogEntry> pendingErrors = new ArrayList<>();

    private AppErrLog errLog;
    private LocationResolver resolver;
    private volatile boolean isRunning = false;
    private Thread processingThread;
    
    // Состояние приложения (все данные вынесены сюда)
    private final DashboardState state = new DashboardState();
    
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
    private InteractiveChartView stabilityChartView;
    private InteractiveChartView appActivityChartView;
    private boolean isGraphicsTabVisible = false;
    private ScrollPane statisticsScrollPane;
    private TableView<ProductOffer> marketplaceCatalogTable;
    private javafx.collections.transformation.FilteredList<ProductOffer> filteredCatalogOffers;
    private ComboBox<String> marketplaceSeasonFilter;
    private ImageView seasonCategoryChart;
    private ImageView seasonShopRevenueChart;
    private Label marketplaceCatalogSummary;

    
    // Состояние переключателя вида графика
    private boolean isCumulativeView = true;
    private Label cumulativeModeLabel;
    private Label differentialModeLabel;

    @Override
    public void start(Stage primaryStage) {
        errLog = new AppErrLog();
        primaryStage.setTitle("GeoPopularity Dashboard - JavaFX");
        
        tabPane = new TabPane();
        tabPane.setStyle("-fx-background-color: #1e1e1e;");
        tabPane.setTabMinWidth(120);
        tabPane.setTabMaxWidth(120);
        
        tabPane.getTabs().addAll(
            createStatisticsTab(),
            createWarningsTab(),
            createErrorsTab(),
            createGraphicsTab(),
            createMarketplaceTab(),
            createControlTab()
        );

        // Отслеживаем переключение вкладок для оптимизации отрисовки графиков
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            isGraphicsTabVisible = (newTab != null && "Graphics".equals(newTab.getText()));
            if (isGraphicsTabVisible) {
                updateAllCharts(); // Перерисовать при переходе на вкладку
            }
            if (newTab != null && "Marketplace".equals(newTab.getText())) {
                updateMarketplaceVisuals();
            }
        });
        
        Scene scene = new Scene(tabPane, 1200, 800);
        java.net.URL cssUrl = getClass().getResource("/css/dark-theme.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        
        primaryStage.setScene(scene);
        primaryStage.show();
        try {
            state.catalogOffers.setAll(MarketplaceCsvRepository.loadOffers(Path.of("data", "products.csv")));
            updateMarketplaceCatalogFilter();
            updateMarketplaceVisuals();
        } catch (RuntimeException exception) {
            showError("Не удалось загрузить каталог маркетплейса: " + exception.getMessage());
        }
    }

    // ==================== UI BUILDERS ====================

    private Tab createStatisticsTab() {
        Tab tab = new Tab("Statistics");
        tab.setClosable(false);
        
        VBox content = new VBox(15);
        content.setPadding(new Insets(15));
        content.setStyle("-fx-background-color: #252525;");
        
        Label titleLabel = new Label("Статистика обработки");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        
        statisticsLabel = new Label();
        statisticsLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-family: 'Consolas'; -fx-font-size: 13px;");
        statisticsLabel.setWrapText(true);
        statisticsLabel.setMaxWidth(Double.MAX_VALUE);
        statisticsLabel.setMinHeight(500); // Увеличиваем минимальную высоту
        statisticsLabel.setMaxHeight(Double.MAX_VALUE); // Разрешаем расти
        
        cityChartView = new ImageView();
        cityChartView.setFitWidth(800);
        cityChartView.setPreserveRatio(true);
        cityChartView.setStyle("-fx-background-color: #1e1e1e;");
        
        // Оборачиваем label в VBox с приоритетом роста
        VBox statsContainer = new VBox(statisticsLabel);
        VBox.setVgrow(statisticsLabel, Priority.ALWAYS);
        
        content.getChildren().addAll(titleLabel, statsContainer, cityChartView);
        
        statisticsScrollPane = new ScrollPane(content);
        statisticsScrollPane.setFitToWidth(true);
        statisticsScrollPane.setFitToHeight(true);
        statisticsScrollPane.setStyle("-fx-background-color: #252525;");

        tab.setContent(statisticsScrollPane);
        return tab;
    }

    private Tab createWarningsTab() {
        Tab tab = new Tab("Warnings");
        tab.setClosable(false);
        
        Label titleLabel = new Label("Warnings");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ffaa00;");
        
        Label filterLabel = new Label("Фильтр:");
        filterLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 12px;");
        
        warningFilterCombo = new ComboBox<>();
        warningFilterCombo.getItems().addAll("Все", "Только IP", "Только адрес", "Конфликт", "Невалидный IP");
        warningFilterCombo.setValue("Все");
        warningFilterCombo.setStyle("-fx-background-color: #333333; -fx-text-fill: #ffffff;");
        warningFilterCombo.setOnAction(e -> {
            String filter = warningFilterCombo.getValue();
            state.filteredWarnings.setPredicate(item -> filter.equals("Все") || item.substring(item.lastIndexOf("|") + 1).equals(filter));
        });
        
        HBox filterRow = new HBox(10, filterLabel, warningFilterCombo);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        
        warningsList = new ListView<>();
        warningsList.setFixedCellSize(24); // Фиксированная высота ячейки = виртуализация
        warningsList.setStyle("-fx-background-color: #1e1e1e; -fx-control-inner-background: #1e1e1e;");
        warningsList.setItems(state.filteredWarnings);
        warningsList.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.contains("|") ? item.substring(0, item.lastIndexOf("|")) : item);
                    setStyle("-fx-text-fill: #ffaa00; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
                }
            }
        });
        
        warningStatsText = new Label("Всего: 0 | Конфликтов: 0 | Только IP: 0 | Только адрес: 0");
        warningStatsText.setStyle("-fx-background-color: #1e1e1e; -fx-text-fill: #aaaaaa; -fx-font-size: 12px; -fx-padding: 10;");
        warningStatsText.setMaxWidth(Double.MAX_VALUE);
        
        VBox topContainer = new VBox(10, titleLabel, filterRow, warningsList);
        topContainer.setPadding(new Insets(10, 10, 5, 10));
        VBox.setVgrow(warningsList, Priority.ALWAYS);
        topContainer.setStyle("-fx-background-color: #1e1e1e;");
        
        BorderPane mainLayout = new BorderPane();
        mainLayout.setCenter(topContainer);
        mainLayout.setBottom(warningStatsText);
        mainLayout.setStyle("-fx-background-color: #1e1e1e;");
        
        tab.setContent(mainLayout);
        return tab;
    }

    private Tab createErrorsTab() {
        Tab tab = new Tab("Errors");
        tab.setClosable(false);
        
        Label titleLabel = new Label("Errors");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ff4444;");
        
        Label filterLabel = new Label("Фильтр:");
        filterLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 12px;");
        
        errorFilterCombo = new ComboBox<>();
        errorFilterCombo.getItems().addAll("Все", "Оба null", "Невалидный IP", "Утечка IP", "Системные");
        errorFilterCombo.setValue("Все");
        errorFilterCombo.setStyle("-fx-background-color: #333333; -fx-text-fill: #ffffff;");
        errorFilterCombo.setOnAction(e -> {
            String filter = errorFilterCombo.getValue();
            state.filteredErrors.setPredicate(item -> filter.equals("Все") || item.substring(item.lastIndexOf("|") + 1).equals(filter));
        });
        
        HBox filterRow = new HBox(10, filterLabel, errorFilterCombo);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        
        errorsList = new ListView<>();
        errorsList.setFixedCellSize(24);
        errorsList.setStyle("-fx-background-color: #1e1e1e; -fx-control-inner-background: #1e1e1e;");
        errorsList.setItems(state.filteredErrors);
        errorsList.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.contains("|") ? item.substring(0, item.lastIndexOf("|")) : item);
                    setStyle("-fx-text-fill: #ff4444; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");
                }
            }
        });
        
        errorStatsText = new Label("Всего: 0 | Невалидный IP: 0 | Оба null: 0 | Утечка IP: 0 | Системные: 0");
        errorStatsText.setStyle("-fx-background-color: #1e1e1e; -fx-text-fill: #aaaaaa; -fx-font-size: 12px; -fx-padding: 10;");
        errorStatsText.setMaxWidth(Double.MAX_VALUE);
        
        VBox topContainer = new VBox(10, titleLabel, filterRow, errorsList);
        topContainer.setPadding(new Insets(10, 10, 5, 10));
        VBox.setVgrow(errorsList, Priority.ALWAYS);
        topContainer.setStyle("-fx-background-color: #1e1e1e;");
        
        BorderPane mainLayout = new BorderPane();
        mainLayout.setCenter(topContainer);
        mainLayout.setBottom(errorStatsText);
        mainLayout.setStyle("-fx-background-color: #1e1e1e;");
        
        tab.setContent(mainLayout);
        return tab;
    }

    private Tab createControlTab() {
        Tab tab = new Tab("Management");
        tab.setClosable(false);
        
        VBox content = new VBox(15);
        content.setPadding(new Insets(20));
        content.setStyle("-fx-background-color: #252525;");
        content.setAlignment(Pos.CENTER);
        
        Label titleLabel = new Label("Управление обработкой");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        
        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        
        Label batchSizeLabel = new Label("Размер батча:");
        batchSizeLabel.setStyle("-fx-text-fill: #ffffff;");
        batchSizeField = new TextField("500");
        batchSizeField.setPrefWidth(200);
        batchSizeField.setStyle("-fx-background-color: #3c3c3c; -fx-text-fill: #ffffff;");
        
        Label thresholdLabel = new Label("Порог конфликта (км):");
        thresholdLabel.setStyle("-fx-text-fill: #ffffff;");
        conflictThresholdField = new TextField("50");
        conflictThresholdField.setPrefWidth(200);
        conflictThresholdField.setStyle("-fx-background-color: #3c3c3c; -fx-text-fill: #ffffff;");
        
        grid.add(batchSizeLabel, 0, 0);
        grid.add(batchSizeField, 1, 0);
        grid.add(thresholdLabel, 0, 1);
        grid.add(conflictThresholdField, 1, 1);
        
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
        Tab tab = new Tab("Graphics");
        tab.setClosable(false);
        
        VBox content = new VBox(15);
        content.setPadding(new Insets(15));
        content.setStyle("-fx-background-color: #252525;");
        
        Label titleLabel = new Label("Графики анализа данных");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        
        Label modeTitle = new Label("Режим отображения:");
        modeTitle.setStyle("-fx-text-fill: #aaaaaa; -fx-font-size: 12px;");
        
        cumulativeModeLabel = new Label("Накопительный");
        cumulativeModeLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px; -fx-underline: true; -fx-cursor: hand; -fx-padding: 5 10 5 10;");
        cumulativeModeLabel.setOnMouseClicked(e -> switchToCumulativeMode(true));
        
        Label separator = new Label(" | ");
        separator.setStyle("-fx-text-fill: #555555; -fx-font-size: 13px;");
        
        differentialModeLabel = new Label("Дифференциальный");
        differentialModeLabel.setStyle("-fx-text-fill: #aaaaaa; -fx-font-size: 13px; -fx-cursor: hand; -fx-padding: 5 10 5 10;");
        differentialModeLabel.setOnMouseClicked(e -> switchToCumulativeMode(false));
        
        HBox modeSelector = new HBox(5, modeTitle, cumulativeModeLabel, separator, differentialModeLabel);
        modeSelector.setAlignment(Pos.CENTER_LEFT);
        
        Label stabilityLabel = new Label("Стабильность обработки");
        stabilityLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 14px;");
        
        stabilityChartView = new InteractiveChartView();
        stabilityChartView.setStyle("-fx-background-color: #1e1e1e; -fx-border-color: #444444; -fx-border-width: 1;");
        stabilityChartView.setPrefSize(800, 400);
        HBox stabilityContainer = new HBox(stabilityChartView);
        stabilityContainer.setMaxWidth(800);
        stabilityContainer.setAlignment(Pos.CENTER_LEFT);
        
        Label appActivityLabel = new Label("Активность на маркетплейсе");
        appActivityLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 14px;");
        
        appActivityChartView = new InteractiveChartView();
        appActivityChartView.setStyle("-fx-background-color: #1e1e1e; -fx-border-color: #444444; -fx-border-width: 1;");
        appActivityChartView.setPrefSize(800, 400);
        HBox appActivityContainer = new HBox(appActivityChartView);
        appActivityContainer.setMaxWidth(800);
        appActivityContainer.setAlignment(Pos.CENTER_LEFT);
        
        content.getChildren().addAll(titleLabel, modeSelector, stabilityLabel, stabilityContainer, appActivityLabel, appActivityContainer);
        
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setStyle("-fx-background-color: #252525;");
        
        tab.setContent(scrollPane);
        return tab;
    }

    private Tab createMarketplaceTab() {
        Tab tab = new Tab("Marketplace");
        tab.setClosable(false);

        Label title = new Label("Каталог и сезонная аналитика маркетплейса");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0078d4;");
        Label seasonLabel = new Label("Сезон:");
        seasonLabel.setStyle("-fx-text-fill: #ffffff;");
        marketplaceSeasonFilter = new ComboBox<>();
        marketplaceSeasonFilter.getItems().addAll("Все сезоны", "лето", "зима", "межсезонье", "круглогодичный");
        marketplaceSeasonFilter.setValue("Все сезоны");
        marketplaceSeasonFilter.setOnAction(event -> {
            updateMarketplaceCatalogFilter();
            updateMarketplaceVisuals();
        });
        HBox filterRow = new HBox(10, seasonLabel, marketplaceSeasonFilter);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        marketplaceCatalogSummary = new Label("Предложений каталога: 0");
        marketplaceCatalogSummary.setStyle("-fx-text-fill: #aaaaaa;");
        marketplaceCatalogTable = new TableView<>();
        filteredCatalogOffers = new javafx.collections.transformation.FilteredList<>(state.catalogOffers, offer -> true);
        marketplaceCatalogTable.setItems(filteredCatalogOffers);
        marketplaceCatalogTable.setPrefHeight(280);
        marketplaceCatalogTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        marketplaceCatalogTable.getColumns().addAll(
                textColumn("Товар", ProductOffer::productName),
                textColumn("Категория", ProductOffer::category),
                textColumn("Магазин", ProductOffer::shopName),
                textColumn("Цена", offer -> offer.price().toPlainString() + " руб."),
                textColumn("Сезон", ProductOffer::season)
        );

        seasonCategoryChart = new ImageView();
        seasonCategoryChart.setFitWidth(900);
        seasonCategoryChart.setFitHeight(420);
        seasonCategoryChart.setPreserveRatio(true);
        seasonShopRevenueChart = new ImageView();
        seasonShopRevenueChart.setFitWidth(900);
        seasonShopRevenueChart.setFitHeight(420);
        seasonShopRevenueChart.setPreserveRatio(true);

        VBox content = new VBox(14, title, filterRow, marketplaceCatalogSummary, marketplaceCatalogTable,
                seasonCategoryChart, seasonShopRevenueChart);
        content.setPadding(new Insets(16));
        content.setStyle("-fx-background-color: #252525;");
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #252525;");
        tab.setContent(scrollPane);
        return tab;
    }

    private TableColumn<ProductOffer, String> textColumn(
            String title,
            java.util.function.Function<ProductOffer, String> value
    ) {
        TableColumn<ProductOffer, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private void updateMarketplaceCatalogFilter() {
        if (marketplaceCatalogTable == null) {
            return;
        }
        String selectedSeason = marketplaceSeasonFilter.getValue();
        filteredCatalogOffers.setPredicate(offer -> "Все сезоны".equals(selectedSeason)
                || selectedSeason.equals(offer.season()));
    }

    private void updateMarketplaceVisuals() {
        if (marketplaceSeasonFilter == null || marketplaceCatalogSummary == null) {
            return;
        }
        String season = marketplaceSeasonFilter.getValue();
        long offerCount = state.catalogOffers.stream()
                .filter(offer -> "Все сезоны".equals(season) || season.equals(offer.season()))
                .count();
        marketplaceCatalogSummary.setText(String.format(
                "Предложений: %d | Событий телеметрии: %d",
                offerCount,
                state.productInteractions.size()
        ));
        seasonCategoryChart.setImage(ChartFactory.createSeasonCategoryChart(state.productInteractions, season));
        seasonShopRevenueChart.setImage(ChartFactory.createSeasonShopRevenueChart(state.productInteractions, season));
    }

    // ==================== LOGIC & PROCESSING ====================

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
        AtomicInteger warningCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);
        AtomicInteger scenarioMatchCount = new AtomicInteger(0);
        AtomicInteger scenarioIpOnlyCount = new AtomicInteger(0);
        AtomicInteger scenarioAddrOnlyCount = new AtomicInteger(0);
        AtomicInteger scenarioConflictCount = new AtomicInteger(0);
        AtomicInteger scenarioInvalidIpCount = new AtomicInteger(0);
        AtomicInteger scenarioBothNullCount = new AtomicInteger(0);
        AtomicInteger scenarioIpLeakCount = new AtomicInteger(0);

        Platform.runLater(() -> {
            state.reset();
            statisticsLabel.setText("");
            warningsList.getItems().clear();
            errorsList.getItems().clear();
            if (stabilityChartView != null) stabilityChartView.resetZoom();
            if (appActivityChartView != null) appActivityChartView.resetZoom();

            // Очищаем буферы
            pendingWarnings.clear();
            pendingErrors.clear();
        });
        
        IpValidator ipValidator = new StubIpValidator();
        CityRegistry cityRegistry = new CityRegistry(Path.of("data", "cities.csv"));
        simulator.GeoIpResolver geoIpResolver = new simulator.SyntheticGeoIpResolver(cityRegistry);
        IpGeocoder ipGeocoder = ipAddress -> {
            return convertSimulatorLocation(geoIpResolver.resolve(ipAddress));
        };
        
        AddressGeocoder addressGeocoder = address -> {
            if (address == null || address.isBlank()) {
                return null;
            }
            return cityRegistry.getCities().stream()
                    .filter(city -> address.contains(city.city()))
                    .max(java.util.Comparator.comparingInt(city -> city.city().length()))
                    .map(city -> new GeoLocation(
                            "Россия", city.region(), null, city.city(), null,
                            city.latitude(), city.longitude(), LocationSource.FROM_ADDRESS
                    ))
                    .orElse(null);
        };
        resolver = new DefaultLocationResolver(ipValidator, ipGeocoder, addressGeocoder, errLog);
        ((DefaultLocationResolver) resolver).setConflictThresholdMeters(conflictThreshold * 1000.0);
        
        List<DataPacket> packets = MarketplaceCsvRepository.loadPackets(
                Path.of("data", "traffic.csv"),
                Path.of("data", "telemetry.csv"),
                Path.of("data", "products.csv"),
                batchSize
        );
        List<ProductOffer> catalogOffers = MarketplaceCsvRepository.loadOffers(Path.of("data", "products.csv"));
        Platform.runLater(() -> {
            state.catalogOffers.setAll(catalogOffers);
            updateMarketplaceCatalogFilter();
            updateMarketplaceVisuals();
        });
        
        long startTime = System.currentTimeMillis();

        // Вычисляем параметры для плавного UI (без задержки на каждый пакет)
        int updateInterval = BatchUpdateCalculator.calculateUpdateInterval(packets.size());
        long stepDelay = BatchUpdateCalculator.calculateStepDelay(packets.size(), updateInterval);

        System.out.println("[OPTIMIZATION] " + BatchUpdateCalculator.describeStrategy(packets.size(), updateInterval, stepDelay));
        
        for (int i = 0; i < packets.size() && isRunning; i++) {
            DataPacket packet = packets.get(i);
            
        try {
            boolean hasInvalidIp = packet.ipAddress() != null && !ipValidator.isValid(packet.ipAddress());
            boolean bothNull = packet.ipAddress() == null && packet.rawAddress() == null;
            
            if (hasInvalidIp) {
                pendingErrors.add(new LogEntry(packet.deviceId(), "Невалидный IP-адрес: " + packet.ipAddress(), "Невалидный IP"));
                errorCount.incrementAndGet();
                scenarioInvalidIpCount.incrementAndGet();
                continue;
            }
            
            if (bothNull) {
                pendingErrors.add(new LogEntry(packet.deviceId(), "Ошибка: отсутствуют и IP, и адрес", "Оба null"));
                errorCount.incrementAndGet();
                scenarioBothNullCount.incrementAndGet();
                continue;
            }
            
            if (checkIpLeak(packet)) {
                scenarioIpLeakCount.incrementAndGet();
                pendingErrors.add(new LogEntry(packet.deviceId(), "Обнаружена утечка IP-адреса в непредназначенные поля пакета", "Утечка IP"));
                errorCount.incrementAndGet();
            }
            
            // Определяем сценарий ДО resolver, чтобы не делать лишнюю работу
            if (packet.ipAddress() != null && packet.rawAddress() == null) {
                scenarioIpOnlyCount.incrementAndGet();
                pendingWarnings.add(new LogEntry(packet.deviceId(), "Отсутствует адрес, используется только IP: " + packet.ipAddress(), "Только IP"));
                warningCount.incrementAndGet();
            } else if (packet.ipAddress() == null && packet.rawAddress() != null) {
                scenarioAddrOnlyCount.incrementAndGet();
                pendingWarnings.add(new LogEntry(packet.deviceId(), "Отсутствует IP, используется только адрес: " + packet.rawAddress(), "Только адрес"));
                warningCount.incrementAndGet();
            }
            
            GeoLocation location = resolver.resolve(packet);
            String city = location.city();
            
            // БЕЗОПАСНОЕ и быстрое обновление без Platform.runLater
            state.cityStats.merge(city, 1, Integer::sum);
            packet.productInteractions().forEach(interaction -> {
                state.productInteractions.add(interaction);
                String productKey = interaction.offer().productName();
                if ("product_views".equals(interaction.action())) {
                    state.productViewStats.merge(productKey, 1, Integer::sum);
                } else if ("orders".equals(interaction.action())) {
                    state.shopOrderRevenue.merge(
                            interaction.offer().shopName(),
                            interaction.offer().price().multiply(java.math.BigDecimal.valueOf(interaction.quantity())),
                            java.math.BigDecimal::add
                    );
                }
            });
            
            if (location.source() == LocationSource.IP_AND_ADDRESS_CONFLICT) {
                pendingWarnings.add(new LogEntry(packet.deviceId(), "Несовпадение локации: IP=" + packet.ipAddress() + ", адрес=" + packet.rawAddress(), "Конфликт IP/Адрес"));
                warningCount.incrementAndGet();
                scenarioConflictCount.incrementAndGet();
            } else if (packet.ipAddress() != null && packet.rawAddress() != null) {
                scenarioMatchCount.incrementAndGet();
            }
            
        } catch (Exception e) {
            pendingErrors.add(new LogEntry(packet.deviceId(), e.getMessage(), "Системная ошибка"));
            errorCount.incrementAndGet();
        }

            // updateInterval = BatchUpdateCalculator.calculateUpdateInterval(packets.size(), delayPerPacket);
            // System.out.println("[DEBUG] totalPackets=" + packets.size() + ", delayPerPacket=" + delayPerPacket + ", updateInterval=" + updateInterval);
            
            if ((i + 1) % updateInterval == 0) {
                final int finalI = i + 1;
                
                // Собираем данные для графиков
                state.processedPackets.add(finalI);
                state.cumulativeWarnings.add(warningCount.get());
                state.cumulativeErrors.add(errorCount.get());
                
                state.appProcessedPackets.add(finalI);
                int calcSum = 0, galSum = 0, dbSum = 0;
                
                int startJ = Math.max(0, i - updateInterval + 1);
                for (int j = startJ; j <= i; j++) {
                    Map<String, Integer> usage = packets.get(j).moduleUsage();
                    calcSum += usage.getOrDefault("product_views", 0);
                    galSum += usage.getOrDefault("cart_additions", 0);
                    dbSum += usage.getOrDefault("orders", 0);
                }
                
                int prevCalc = state.productViews.isEmpty() ? 0 : state.productViews.get(state.productViews.size() - 1);
                int prevGal = state.cartAdditions.isEmpty() ? 0 : state.cartAdditions.get(state.cartAdditions.size() - 1);
                int prevDb = state.orders.isEmpty() ? 0 : state.orders.get(state.orders.size() - 1);
                
                state.productViews.add(prevCalc + calcSum);
                state.cartAdditions.add(prevGal + galSum);
                state.orders.add(prevDb + dbSum);
                
                // Сбрасываем буферы лог-записей в локальные копии
                final List<LogEntry> warningsToFlush = new ArrayList<>(pendingWarnings);
                final List<LogEntry> errorsToFlush = new ArrayList<>(pendingErrors);
                pendingWarnings.clear();
                pendingErrors.clear();
                
                final String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
                
                // === ПЛАВНАЯ ЗАДЕРЖКА ТОЛЬКО В МОМЕНТ ОБНОВЛЕНИЯ UI ===
                try {
                    Thread.sleep(stepDelay);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
                
                Platform.runLater(() -> {
                    if (!warningsToFlush.isEmpty()) {
                        for (LogEntry entry : warningsToFlush) {
                            state.warningsData.add(String.format("[%s] %s: %s |%s", 
                                timestamp, entry.device, entry.message, entry.category));
                        }
                    }
                    if (!errorsToFlush.isEmpty()) {
                        for (LogEntry entry : errorsToFlush) {
                            state.errorsData.add(String.format("[%s] %s: %s |%s", 
                                timestamp, entry.device, entry.message, entry.category));
                        }
                    }
                    
                    updateStatistics(finalI, packets.size(), warningCount.get(), errorCount.get(),
                            scenarioMatchCount.get(), scenarioIpOnlyCount.get(), scenarioAddrOnlyCount.get(),
                            scenarioConflictCount.get(), scenarioInvalidIpCount.get(), scenarioBothNullCount.get(),
                            scenarioIpLeakCount.get());
                });
            }
        }

        // === ЗАВЕРШЕНИЕ ОБРАБОТКИ ===

        // 1. Забираем остатки из буферов
        final List<LogEntry> remainingWarnings = new ArrayList<>(pendingWarnings);
        final List<LogEntry> remainingErrors = new ArrayList<>(pendingErrors);
        pendingWarnings.clear();
        pendingErrors.clear();

        long endTime = System.currentTimeMillis();
        final long processingTime = endTime - startTime;

        // === ПЛАВНАЯ ЗАДЕРЖКА ДЛЯ ПОСЛЕДНЕГО ШАГА ===
        try {
            Thread.sleep(stepDelay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 2. Отправляем всё в UI-поток
        Platform.runLater(() -> {
            if (!remainingWarnings.isEmpty()) {
                String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
                for (LogEntry entry : remainingWarnings) {
                    state.warningsData.add(String.format("[%s] %s: %s |%s", 
                        timestamp, entry.device, entry.message, entry.category));
                }
            }
            
            if (!remainingErrors.isEmpty()) {
                String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
                for (LogEntry entry : remainingErrors) {
                    state.errorsData.add(String.format("[%s] %s: %s |%s", 
                        timestamp, entry.device, entry.message, entry.category));
                }
            }
            
            // 3. Финальное обновление статистики
            updateStatistics(packets.size(), packets.size(), warningCount.get(), errorCount.get(),
                    scenarioMatchCount.get(), scenarioIpOnlyCount.get(), scenarioAddrOnlyCount.get(),
                    scenarioConflictCount.get(), scenarioInvalidIpCount.get(), scenarioBothNullCount.get(),
                    scenarioIpLeakCount.get());
            
            // 4. Добавляем итоговое время
            Platform.runLater(() -> {
                String currentText = statisticsLabel.getText();
                if (currentText != null && !currentText.isEmpty()) {
                    statisticsLabel.setText(currentText + String.format("\nВремя: %d мс\n", processingTime));
                }
            });
        });
    }

    private void updateStatistics(int processed, int totalPackets, int warnings, int errors,
                                int match, int ipOnly, int addrOnly, int conflict, 
                                int invalidIp, int bothNull, int ipLeak) {
        
        StringBuilder sb = new StringBuilder();
        sb.append("Распределение по сценариям:\n");
        sb.append(String.format("[SUCCESS]\tIP + Адрес совпадают:\t%d\t(%.1f%%)\n", 
                match, totalPackets > 0 ? 100.0 * match / totalPackets : 0.0));
        sb.append(String.format("[WARNING]\tТолько IP:\t\t%d\t(%.1f%%)\n", 
                ipOnly, totalPackets > 0 ? 100.0 * ipOnly / totalPackets : 0.0));
        sb.append(String.format("[WARNING]\tТолько адрес:\t\t%d\t(%.1f%%)\n", 
                addrOnly, totalPackets > 0 ? 100.0 * addrOnly / totalPackets : 0.0));
        sb.append(String.format("[WARNING]\tКонфликт:\t\t%d\t(%.1f%%)\n", 
                conflict, totalPackets > 0 ? 100.0 * conflict / totalPackets : 0.0));
        sb.append(String.format("[ERROR]\t\tНевалидный IP:\t\t%d\t(%.1f%%)\n", 
                invalidIp, totalPackets > 0 ? 100.0 * invalidIp / totalPackets : 0.0));
        sb.append(String.format("[ERROR]\t\tОба null:\t\t%d\t(%.1f%%)\n", 
                bothNull, totalPackets > 0 ? 100.0 * bothNull / totalPackets : 0.0));
        sb.append(String.format("[ERROR]\t\tУтечка IP:\t\t%d\t(%.1f%%)\n\n", 
                ipLeak, totalPackets > 0 ? 100.0 * ipLeak / totalPackets : 0.0));
        
        sb.append("Распределение по городам (Топ-10):\n");
        state.cityStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .forEach(entry -> 
                    sb.append(String.format("  %-25s: %d\n", entry.getKey(), entry.getValue())));

        sb.append("\nТоп товаров по просмотрам:\n");
        state.productViewStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .forEach(entry -> sb.append(String.format("  %-25s: %d\n", entry.getKey(), entry.getValue())));
        sb.append("Выручка по магазинам:\n");
        state.shopOrderRevenue.entrySet().stream()
                .sorted(Map.Entry.<String, java.math.BigDecimal>comparingByValue().reversed())
                .limit(5)
                .forEach(entry -> sb.append(String.format("  %-25s: %s руб.\n", entry.getKey(), entry.getValue())));
        
        // REAL-TIME ИНФОРМАЦИЯ
        sb.append(String.format("\nОбработано: %d/%d пакетов\n", processed, totalPackets));
        sb.append(String.format("Предупреждений: %d\n", warnings));
        sb.append(String.format("Ошибок: %d\n", errors));
        
        // Устанавливаем текст
        Platform.runLater(() -> {
            statisticsLabel.setText(sb.toString());
        });

        // Обновляем график по городам
        Image cityChartImage = ChartFactory.createCityBarChartImage(state.cityStats);
        if (cityChartView != null && cityChartImage != null) {
            cityChartView.setImage(cityChartImage);
        }

        // Обновляем графики только если вкладка активна
        if (isGraphicsTabVisible) {
            updateAllCharts();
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
        if (tabPane.getSelectionModel().getSelectedItem() != null
                && "Marketplace".equals(tabPane.getSelectionModel().getSelectedItem().getText())) {
            Platform.runLater(this::updateMarketplaceVisuals);
        }
    }

    private void updateAllCharts() {
        if (stabilityChartView != null && !state.processedPackets.isEmpty()) {
            stabilityChartView.initialize(
                state.processedPackets.stream().map(Double::valueOf).toList(),
                List.of(
                    state.cumulativeWarnings.stream().map(Double::valueOf).toList(),
                    state.cumulativeErrors.stream().map(Double::valueOf).toList()
                ),
                List.of("Предупреждения", "Ошибки"),
                ChartFactory.createStabilityChartGenerator(state.processedPackets, state.cumulativeWarnings, state.cumulativeErrors, isCumulativeView)
            );
        }
        
        if (appActivityChartView != null && !state.appProcessedPackets.isEmpty()) {
            appActivityChartView.initialize(
                state.appProcessedPackets.stream().map(Double::valueOf).toList(),
                List.of(
                state.productViews.stream().map(Double::valueOf).toList(),
                state.cartAdditions.stream().map(Double::valueOf).toList(),
                state.orders.stream().map(Double::valueOf).toList()
                ),
                List.of("Просмотры товаров", "Добавления в корзину", "Заказы"),
                ChartFactory.createAppActivityChartGenerator(state.appProcessedPackets, state.productViews, state.cartAdditions, state.orders, isCumulativeView)
            );
        }
    }

    private void updateModeLabelsStyle() {
        if (cumulativeModeLabel != null) {
            cumulativeModeLabel.setStyle(isCumulativeView ? 
                "-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px; -fx-underline: true; -fx-cursor: hand; -fx-padding: 5 10 5 10;" :
                "-fx-text-fill: #aaaaaa; -fx-font-size: 13px; -fx-cursor: hand; -fx-padding: 5 10 5 10;");
        }
        if (differentialModeLabel != null) {
            differentialModeLabel.setStyle(!isCumulativeView ? 
                "-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px; -fx-underline: true; -fx-cursor: hand; -fx-padding: 5 10 5 10;" :
                "-fx-text-fill: #aaaaaa; -fx-font-size: 13px; -fx-cursor: hand; -fx-padding: 5 10 5 10;");
        }
    }

    private void switchToCumulativeMode(boolean cumulative) {
        if (isCumulativeView == cumulative) return;
        isCumulativeView = cumulative;
        updateModeLabelsStyle();
        updateAllCharts();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private GeoLocation convertSimulatorLocation(simulator.GeoLocation simLocation) {
        if (simLocation == null) return GeoLocation.unknown();
        return new GeoLocation("Россия", simLocation.region(), null, simLocation.city(), null, simLocation.latitude(), simLocation.longitude(), LocationSource.FROM_IP);
    }

    private boolean checkIpLeak(DataPacket packet) {
        if (packet == null || packet.ipAddress() == null) return false;
        String ipPattern = "\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}";
        String ipValue = packet.ipAddress();
        
        try {
            for (java.lang.reflect.Field field : packet.getClass().getDeclaredFields()) {
                field.setAccessible(true);
                if (field.getName().equals("ipAddress")) continue;
                
                Object value = field.get(packet);
                if (value == null) continue;
                
                if (value instanceof String strValue && (strValue.contains(ipValue) || strValue.matches(".*" + ipPattern + ".*"))) {
                    return true;
                }
                if (value instanceof Map<?, ?> mapValue) {
                    for (Map.Entry<?, ?> entry : mapValue.entrySet()) {
                        String keyStr = String.valueOf(entry.getKey());
                        String valStr = String.valueOf(entry.getValue());
                        if (keyStr.contains(ipValue) || valStr.contains(ipValue) || keyStr.matches(".*" + ipPattern + ".*") || valStr.matches(".*" + ipPattern + ".*")) {
                            return true;
                        }
                    }
                }
            }
        } catch (IllegalAccessException e) {
            System.err.println("[SECURITY] Ошибка рефлексии: " + e.getMessage());
        }
        return false;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
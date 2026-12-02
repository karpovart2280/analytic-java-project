package ru.miet.geopopularity.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import ru.miet.geopopularity.dto.ProductInteraction;
import ru.miet.geopopularity.dto.ProductOffer;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class DashboardState {
    // Данные для вкладок Warnings и Errors
    public final ObservableList<String> warningsData = FXCollections.observableArrayList();
    public final ObservableList<String> errorsData = FXCollections.observableArrayList();
    public FilteredList<String> filteredWarnings;
    public FilteredList<String> filteredErrors;
    
    // Данные для статистики
    public final Map<String, Integer> cityStats = new java.util.concurrent.ConcurrentHashMap<>();
    public final Map<String, Integer> productViewStats = new ConcurrentHashMap<>();
    public final Map<String, BigDecimal> shopOrderRevenue = new ConcurrentHashMap<>();
    public final List<ProductInteraction> productInteractions = new CopyOnWriteArrayList<>();
    public final ObservableList<ProductOffer> catalogOffers = FXCollections.observableArrayList();

    // Данные для графиков стабильности
    public final List<Integer> processedPackets = new ArrayList<>();
    public final List<Integer> cumulativeWarnings = new ArrayList<>();
    public final List<Integer> cumulativeErrors = new ArrayList<>();

    // Данные для графика активности маркетплейса
    public final List<Integer> appProcessedPackets = new ArrayList<>();
    public final List<Integer> productViews = new ArrayList<>();
    public final List<Integer> cartAdditions = new ArrayList<>();
    public final List<Integer> orders = new ArrayList<>();

    public DashboardState() {
        // Инициализируем фильтры, которые по умолчанию показывают всё
        this.filteredWarnings = new FilteredList<>(warningsData, p -> true);
        this.filteredErrors = new FilteredList<>(errorsData, p -> true);
    }

    /**
     * Очищает все данные перед новым запуском обработки.
     */
    public void reset() {
        warningsData.clear();
        errorsData.clear();
        cityStats.clear();
        productViewStats.clear();
        shopOrderRevenue.clear();
        productInteractions.clear();
        
        processedPackets.clear();
        cumulativeWarnings.clear();
        cumulativeErrors.clear();
        
        appProcessedPackets.clear();
        productViews.clear();
        cartAdditions.clear();
        orders.clear();
    }
}
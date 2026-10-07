package ru.miet.geopopularity.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

public class DashboardState {
    // Данные для вкладок Warnings и Errors
    public final ObservableList<String> warningsData = FXCollections.observableArrayList();
    public final ObservableList<String> errorsData = FXCollections.observableArrayList();
    public FilteredList<String> filteredWarnings;
    public FilteredList<String> filteredErrors;
    
    // Данные для статистики
    public final Map<String, Integer> cityStats = new java.util.concurrent.ConcurrentHashMap<>();

    // Данные для графиков стабильности
    public final List<Integer> processedPackets = new ArrayList<>();
    public final List<Integer> cumulativeWarnings = new ArrayList<>();
    public final List<Integer> cumulativeErrors = new ArrayList<>();

    // Данные для графика активности по приложениям
    public final List<Integer> appProcessedPackets = new ArrayList<>();
    public final List<Integer> calculatorUsage = new ArrayList<>();
    public final List<Integer> galleryUsage = new ArrayList<>();
    public final List<Integer> databaseUsage = new ArrayList<>();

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
        
        processedPackets.clear();
        cumulativeWarnings.clear();
        cumulativeErrors.clear();
        
        appProcessedPackets.clear();
        calculatorUsage.clear();
        galleryUsage.clear();
        databaseUsage.clear();
    }
}
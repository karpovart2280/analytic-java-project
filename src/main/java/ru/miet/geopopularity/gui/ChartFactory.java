package ru.miet.geopopularity.gui;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.style.Styler;

import javafx.scene.image.Image;

public class ChartFactory {

    /**
     * Генерирует столбчатую диаграмму по городам.
     */
    public static Image createCityBarChartImage(Map<String, Integer> cityStats) {
        if (cityStats == null || cityStats.isEmpty()) {
            return null;
        }
        
        CategoryChart chart = new CategoryChartBuilder()
                .width(800)
                .height(400)
                .title("Распределение пакетов по городам (Топ-10)")
                .xAxisTitle("Город")
                .yAxisTitle("Количество пакетов")
                .build();
        
        chart.getStyler().setChartBackgroundColor(new java.awt.Color(30, 30, 30));
        chart.getStyler().setPlotBackgroundColor(new java.awt.Color(37, 37, 37));
        chart.getStyler().setAxisTickLabelsColor(java.awt.Color.WHITE);
        chart.getStyler().setChartFontColor(java.awt.Color.WHITE);
        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setXAxisLabelRotation(45);
        
        List<Map.Entry<String, Integer>> sortedCities = cityStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .toList();
        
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
            System.err.println("Ошибка создания графика городов: " + e.getMessage());
            return null;
        }
    }

    /**
     * Возвращает функцию-генератор для графика стабильности (для InteractiveChartView).
     */
    public static BiFunction<Double, Double, Image> createStabilityChartGenerator(
            List<Integer> processedPackets, List<Integer> cumulativeWarnings, List<Integer> cumulativeErrors, boolean isCumulativeView) {
        
        return (xMin, xMax) -> {
            if (processedPackets == null || processedPackets.isEmpty()) return null;
            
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
                return new Image(new ByteArrayInputStream(pngBytes));
            } catch (Exception e) {
                return null;
            }
        };
    }

    /**
     * Возвращает функцию-генератор для графика активности (для InteractiveChartView).
     */
    public static BiFunction<Double, Double, Image> createAppActivityChartGenerator(
            List<Integer> appProcessedPackets, List<Integer> calculatorUsage, 
            List<Integer> galleryUsage, List<Integer> databaseUsage, boolean isCumulativeView) {
        
        return (xMin, xMax) -> {
            if (appProcessedPackets == null || appProcessedPackets.isEmpty()) return null;
            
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
                return new Image(new ByteArrayInputStream(pngBytes));
            } catch (Exception e) {
                return null;
            }
        };
    }
}
package ru.miet.geopopularity.gui;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.math.BigDecimal;
import java.util.function.BiFunction;

import ru.miet.geopopularity.dto.ProductInteraction;
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.style.Styler;

import javafx.scene.image.Image;

public class ChartFactory {

    public static Image createSeasonCategoryChart(List<ProductInteraction> interactions, String season) {
        Map<String, Integer> categoryCounts = new LinkedHashMap<>();
        for (ProductInteraction interaction : interactions) {
            if (!"Все сезоны".equals(season) && !season.equals(interaction.offer().season())) {
                continue;
            }
            String key = interaction.offer().category() + " · " + actionLabel(interaction.action());
            categoryCounts.merge(key, 1, Integer::sum);
        }
        if (categoryCounts.isEmpty()) {
            return null;
        }

        CategoryChart chart = createCategoryChart(
                "Действия по категориям · " + season,
                "Категория и действие",
                "Количество действий"
        );
        chart.getStyler().setXAxisLabelRotation(35);
        chart.getStyler().setLegendVisible(false);
        chart.addSeries("Действия", new ArrayList<>(categoryCounts.keySet()), new ArrayList<>(categoryCounts.values()));
        return encodeCategoryChart(chart);
    }

    public static Image createSeasonShopRevenueChart(List<ProductInteraction> interactions, String season) {
        Map<String, BigDecimal> revenueByShop = new LinkedHashMap<>();
        for (ProductInteraction interaction : interactions) {
            if (!"orders".equals(interaction.action())
                    || (!"Все сезоны".equals(season) && !season.equals(interaction.offer().season()))) {
                continue;
            }
            BigDecimal revenue = interaction.offer().price().multiply(BigDecimal.valueOf(interaction.quantity()));
            revenueByShop.merge(interaction.offer().shopName(), revenue, BigDecimal::add);
        }
        if (revenueByShop.isEmpty()) {
            return null;
        }

        Map<String, BigDecimal> topShops = revenueByShop.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(10)
                .collect(LinkedHashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), Map::putAll);
        CategoryChart chart = createCategoryChart(
                "Выручка магазинов по заказам · " + season,
                "Магазин",
                "Выручка, руб."
        );
        chart.getStyler().setXAxisLabelRotation(30);
        chart.getStyler().setLegendVisible(false);
        chart.addSeries("Выручка", new ArrayList<>(topShops.keySet()),
                topShops.values().stream().map(BigDecimal::doubleValue).toList());
        return encodeCategoryChart(chart);
    }

    private static String actionLabel(String action) {
        return switch (action) {
            case "product_views" -> "Просмотры";
            case "cart_additions" -> "Корзина";
            case "orders" -> "Заказы";
            default -> action;
        };
    }

    private static CategoryChart createCategoryChart(String title, String xAxis, String yAxis) {
        CategoryChart chart = new CategoryChartBuilder()
                .width(1200)
                .height(450)
                .title(title)
                .xAxisTitle(xAxis)
                .yAxisTitle(yAxis)
                .build();
        chart.getStyler().setChartBackgroundColor(new java.awt.Color(30, 30, 30));
        chart.getStyler().setPlotBackgroundColor(new java.awt.Color(37, 37, 37));
        chart.getStyler().setAxisTickLabelsColor(java.awt.Color.WHITE);
        chart.getStyler().setChartFontColor(java.awt.Color.WHITE);
        chart.getStyler().setSeriesColors(new java.awt.Color[]{
                new java.awt.Color(0, 120, 212),
                new java.awt.Color(0, 204, 102),
                new java.awt.Color(255, 170, 0),
                new java.awt.Color(155, 89, 182),
                new java.awt.Color(26, 188, 156)
        });
        chart.getStyler().setPlotGridLinesVisible(true);
        chart.getStyler().setPlotGridLinesColor(new java.awt.Color(60, 60, 60));
        return chart;
    }

    private static Image encodeCategoryChart(CategoryChart chart) {
        try {
            byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapEncoder.BitmapFormat.PNG);
            return new Image(new ByteArrayInputStream(pngBytes));
        } catch (Exception exception) {
            throw new IllegalStateException("Не удалось построить график маркетплейса", exception);
        }
    }

    /**
     * Генерирует столбчатую диаграмму по городам.
     */
    public static Image createCityBarChartImage(Map<String, Integer> cityStats) {
        if (cityStats == null || cityStats.isEmpty()) {
            return null;
        }
        
        CategoryChart chart = new CategoryChartBuilder()
                .width(1200)
                .height(500)
                .title("Распределение пакетов по городам (Топ-10)")
                .xAxisTitle("Город")
                .yAxisTitle("Количество пакетов")
                .build();
        
        chart.getStyler().setChartBackgroundColor(new java.awt.Color(30, 30, 30));
        chart.getStyler().setPlotBackgroundColor(new java.awt.Color(37, 37, 37));
        chart.getStyler().setAxisTickLabelsColor(java.awt.Color.WHITE);
        chart.getStyler().setChartFontColor(java.awt.Color.WHITE);
        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setXAxisLabelRotation(90);
        chart.getStyler().setSeriesColors(new java.awt.Color[]{
                new java.awt.Color(0, 120, 212)
        });
        chart.getStyler().setPlotGridLinesVisible(true);
        chart.getStyler().setPlotGridLinesColor(new java.awt.Color(60, 60, 60));
        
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
                    .width(1200)
                    .height(450)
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
            chart.getStyler().setLegendBackgroundColor(new java.awt.Color(50, 50, 50, 200));
            chart.getStyler().setLegendBorderColor(new java.awt.Color(80, 80, 80));
            chart.getStyler().setSeriesColors(new java.awt.Color[]{
                    new java.awt.Color(255, 170, 0),
                    new java.awt.Color(255, 68, 68)
            });
            chart.getStyler().setMarkerSize(8);
            chart.getStyler().setPlotGridLinesVisible(true);
            chart.getStyler().setPlotGridLinesColor(new java.awt.Color(60, 60, 60));
            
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
            List<Integer> appProcessedPackets, List<Integer> productViews,
            List<Integer> cartAdditions, List<Integer> orders, boolean isCumulativeView) {
        
        return (xMin, xMax) -> {
            if (appProcessedPackets == null || appProcessedPackets.isEmpty()) return null;
            
            List<Double> filteredX = new ArrayList<>();
            List<Double> filteredViews = new ArrayList<>();
            List<Double> filteredCart = new ArrayList<>();
            List<Double> filteredOrders = new ArrayList<>();
            
            for (int i = 0; i < appProcessedPackets.size(); i++) {
                double x = appProcessedPackets.get(i);
                if (x >= xMin && x <= xMax) {
                    filteredX.add(x);
                    if (isCumulativeView) {
                        filteredViews.add((double) productViews.get(i));
                        filteredCart.add((double) cartAdditions.get(i));
                        filteredOrders.add((double) orders.get(i));
                    } else {
                        int viewsDiff = productViews.get(i) - (i > 0 ? productViews.get(i - 1) : 0);
                        int cartDiff = cartAdditions.get(i) - (i > 0 ? cartAdditions.get(i - 1) : 0);
                        int ordersDiff = orders.get(i) - (i > 0 ? orders.get(i - 1) : 0);
                        filteredViews.add((double) viewsDiff);
                        filteredCart.add((double) cartDiff);
                        filteredOrders.add((double) ordersDiff);
                    }
                }
            }
            
            if (filteredX.isEmpty()) return null;
            
            String chartTitle = isCumulativeView ? 
                    "Активность на маркетплейсе (Накопительно)" :
                    "Активность на маркетплейсе (По интервалам)";

            XYChart chart = new XYChartBuilder()
                    .width(1200)
                    .height(450)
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
            chart.getStyler().setLegendBackgroundColor(new java.awt.Color(50, 50, 50, 200));
            chart.getStyler().setLegendBorderColor(new java.awt.Color(80, 80, 80));
            chart.getStyler().setSeriesColors(new java.awt.Color[]{
                    new java.awt.Color(0, 120, 212),
                    new java.awt.Color(255, 68, 68),
                    new java.awt.Color(0, 204, 102)
            });
            chart.getStyler().setMarkerSize(8);
            chart.getStyler().setPlotGridLinesVisible(true);
            chart.getStyler().setPlotGridLinesColor(new java.awt.Color(60, 60, 60));
            
            chart.addSeries("Просмотры товаров", filteredX, filteredViews);
            chart.addSeries("Добавления в корзину", filteredX, filteredCart);
            chart.addSeries("Заказы", filteredX, filteredOrders);
            
            try {
                byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapEncoder.BitmapFormat.PNG);
                return new Image(new ByteArrayInputStream(pngBytes));
            } catch (Exception e) {
                return null;
            }
        };
    }
}
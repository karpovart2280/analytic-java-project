package ru.miet.geopopularity.util;

/**
 * Утилита для расчета расстояния между двумя географическими точками.
 * Использует формулу гаверсинусов (Haversine formula) для расчета по сфере.
 */
public class DistanceCalculator {

    // Средний радиус Земли в метрах
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;

    /**
     * Вычисляет расстояние в метрах между двумя точками по их координатам.
     *
     * @param lat1 Широта первой точки
     * @param lon1 Долгота первой точки
     * @param lat2 Широта второй точки
     * @param lon2 Долгота второй точки
     * @return Расстояние в метрах
     */
    public static double calculateDistanceInMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);
                   
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return EARTH_RADIUS_METERS * c;
    }
}
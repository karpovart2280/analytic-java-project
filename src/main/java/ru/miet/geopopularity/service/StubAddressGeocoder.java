package ru.miet.geopopularity.service;

import java.util.HashMap;
import java.util.Map;

import ru.miet.geopopularity.dto.GeoLocation;
import ru.miet.geopopularity.dto.LocationSource;

public class StubAddressGeocoder implements AddressGeocoder {

    private static final Map<String, double[]> CITY_COORDINATES = new HashMap<>();

    static {
        CITY_COORDINATES.put("Москва", new double[]{55.7558, 37.6176});
        CITY_COORDINATES.put("Санкт-Петербург", new double[]{59.9343, 30.3351});
        CITY_COORDINATES.put("Казань", new double[]{55.7887, 49.1221});
        CITY_COORDINATES.put("Екатеринбург", new double[]{56.8389, 60.6057});
        CITY_COORDINATES.put("Новосибирск", new double[]{55.0084, 82.9357});
        CITY_COORDINATES.put("Нижний Новгород", new double[]{56.2965, 43.9361});
        CITY_COORDINATES.put("Самара", new double[]{53.1959, 50.1002});
        CITY_COORDINATES.put("Ростов-на-Дону", new double[]{47.2357, 39.7015});
        CITY_COORDINATES.put("Челябинск", new double[]{55.1644, 61.4368});
        CITY_COORDINATES.put("Омск", new double[]{54.9885, 73.3242});
        CITY_COORDINATES.put("Уфа", new double[]{54.7388, 55.9721});
        CITY_COORDINATES.put("Красноярск", new double[]{56.0153, 92.8932});
        CITY_COORDINATES.put("Пермь", new double[]{58.0105, 56.2502});
        CITY_COORDINATES.put("Воронеж", new double[]{51.6755, 39.2089});
        CITY_COORDINATES.put("Владивосток", new double[]{43.1155, 131.8855});
        CITY_COORDINATES.put("Иркутск", new double[]{52.2864, 104.2807});
        CITY_COORDINATES.put("Тюмень", new double[]{57.1530, 65.5343});
        CITY_COORDINATES.put("Махачкала", new double[]{42.9849, 47.5047});
        CITY_COORDINATES.put("Псков", new double[]{57.8194, 28.3318});
        CITY_COORDINATES.put("Архангельск", new double[]{64.5393, 40.5187});
        CITY_COORDINATES.put("Петрозаводск", new double[]{61.7891, 34.3596});
        CITY_COORDINATES.put("Новокузнецк", new double[]{53.7596, 87.1216});
        CITY_COORDINATES.put("Волгоград", new double[]{48.7080, 44.5133});
        CITY_COORDINATES.put("Саратов", new double[]{51.5336, 46.0343});
        CITY_COORDINATES.put("Ставрополь", new double[]{45.0445, 41.9691});
        CITY_COORDINATES.put("Хабаровск", new double[]{48.4802, 135.0719});
        CITY_COORDINATES.put("Барнаул", new double[]{53.3474, 83.7783});
        CITY_COORDINATES.put("Томск", new double[]{56.4846, 84.9482});
        CITY_COORDINATES.put("Ижевск", new double[]{56.8527, 53.2115});
        CITY_COORDINATES.put("Оренбург", new double[]{51.7682, 55.0969});
        CITY_COORDINATES.put("Ульяновск", new double[]{54.3142, 48.4031});
        CITY_COORDINATES.put("Пенза", new double[]{53.1950, 45.0183});
        CITY_COORDINATES.put("Ярославль", new double[]{57.6261, 39.8845});
        CITY_COORDINATES.put("Тула", new double[]{54.1930, 37.6178});
        CITY_COORDINATES.put("Рязань", new double[]{54.6296, 39.7425});
        CITY_COORDINATES.put("Калининград", new double[]{54.7104, 20.4522});
        CITY_COORDINATES.put("Тверь", new double[]{56.8587, 35.9176});
        CITY_COORDINATES.put("Владимир", new double[]{56.1290, 40.4070});
        CITY_COORDINATES.put("Калуга", new double[]{54.5138, 36.2612});
        CITY_COORDINATES.put("Белгород", new double[]{50.5956, 36.5873});
        CITY_COORDINATES.put("Липецк", new double[]{52.6102, 39.5947});
        CITY_COORDINATES.put("Курск", new double[]{51.7304, 36.1926});
        CITY_COORDINATES.put("Брянск", new double[]{53.2436, 34.3634});
        CITY_COORDINATES.put("Орел", new double[]{52.9704, 36.0635});
        CITY_COORDINATES.put("Тамбов", new double[]{52.7212, 41.4523});
        CITY_COORDINATES.put("Иваново", new double[]{56.9995, 40.9728});
        CITY_COORDINATES.put("Кострома", new double[]{57.7679, 40.9269});
        CITY_COORDINATES.put("Вологда", new double[]{59.2205, 39.8915});
        CITY_COORDINATES.put("Мурманск", new double[]{68.9707, 33.0749});
        CITY_COORDINATES.put("Сыктывкар", new double[]{61.6688, 50.8357});
        CITY_COORDINATES.put("Великий Новгород", new double[]{58.5213, 31.2755});
        CITY_COORDINATES.put("Смоленск", new double[]{54.7826, 32.0453});
        CITY_COORDINATES.put("Астрахань", new double[]{46.3497, 48.0408});
        CITY_COORDINATES.put("Элиста", new double[]{46.3078, 44.2558});
        CITY_COORDINATES.put("Нальчик", new double[]{43.4853, 43.6071});
        CITY_COORDINATES.put("Черкесск", new double[]{44.2269, 42.0468});
        CITY_COORDINATES.put("Владикавказ", new double[]{43.0205, 44.6818});
        CITY_COORDINATES.put("Грозный", new double[]{43.3178, 45.6980});
        CITY_COORDINATES.put("Магас", new double[]{43.1688, 44.8131});
        CITY_COORDINATES.put("Йошкар-Ола", new double[]{56.6344, 47.8998});
        CITY_COORDINATES.put("Чебоксары", new double[]{56.1439, 47.2489});
        CITY_COORDINATES.put("Саранск", new double[]{54.1874, 45.1839});
        CITY_COORDINATES.put("Киров", new double[]{58.6035, 49.6679});
        CITY_COORDINATES.put("Анадырь", new double[]{64.7333, 177.5167});
        CITY_COORDINATES.put("Якутск", new double[]{62.0355, 129.6755});
        CITY_COORDINATES.put("Улан-Удэ", new double[]{51.8335, 107.5840});
        CITY_COORDINATES.put("Чита", new double[]{52.0515, 113.4712});
        CITY_COORDINATES.put("Благовещенск", new double[]{50.2907, 127.5272});
        CITY_COORDINATES.put("Биробиджан", new double[]{48.7946, 132.9218});
        CITY_COORDINATES.put("Петропавловск-Камчатский", new double[]{53.0370, 158.6559});
        CITY_COORDINATES.put("Магадан", new double[]{59.5682, 150.8085});
        CITY_COORDINATES.put("Южно-Сахалинск", new double[]{46.9591, 142.7380});
        CITY_COORDINATES.put("Курган", new double[]{55.4649, 65.3052});
        CITY_COORDINATES.put("Сургут", new double[]{61.2540, 73.3962});
        CITY_COORDINATES.put("Новый Уренгой", new double[]{66.0833, 76.6333});
        CITY_COORDINATES.put("Нарьян-Мар", new double[]{67.6381, 53.0069});
        CITY_COORDINATES.put("Ханты-Мансийск", new double[]{61.0032, 69.0189});
        CITY_COORDINATES.put("Салехард", new double[]{66.5299, 66.6145});
        CITY_COORDINATES.put("Зеленоград", new double[]{55.9834, 37.1832});
    }

    @Override
    public GeoLocation geocode(String address) {
        if (address == null || address.isBlank()) {
            return null;
        }

        String city = "Unknown";
        String region = "Unknown";
        for (String knownCity : CITY_COORDINATES.keySet()) {
            if (address.contains(knownCity)) {
                city = knownCity;
                region = "Россия";
                break;
            }
        }

        double[] coords = CITY_COORDINATES.getOrDefault(city, new double[]{55.7558, 37.6176});

        return new GeoLocation(
                "Россия",
                region,
                null,
                city,
                null,
                coords[0],
                coords[1],
                LocationSource.FROM_ADDRESS
        );
    }
}
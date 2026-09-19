package simulator;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public class TrafficSimulator {

    private static final List<Settlement> RUSSIAN_SETTLEMENTS = List.of(
            new Settlement("Москва", "Москва", 13_100_000, 55.7558, 37.6176, true),
            new Settlement("Санкт-Петербург", "Санкт-Петербург", 5_600_000, 59.9343, 30.3351, true),
            new Settlement("Московская область", "Балашиха", 520_000, 55.7963, 37.9382, true),
            new Settlement("Краснодарский край", "Краснодар", 1_100_000, 45.0355, 38.9753, true),
            new Settlement("Республика Татарстан", "Казань", 1_300_000, 55.7887, 49.1221, true),
            new Settlement("Свердловская область", "Екатеринбург", 1_600_000, 56.8389, 60.6057, true),
            new Settlement("Новосибирская область", "Новосибирск", 1_600_000, 55.0084, 82.9357, true),
            new Settlement("Нижегородская область", "Нижний Новгород", 1_300_000, 56.2965, 43.9361, true),
            new Settlement("Самарская область", "Самара", 1_170_000, 53.1959, 50.1002, true),
            new Settlement("Ростовская область", "Ростов-на-Дону", 1_140_000, 47.2357, 39.7015, true),
            new Settlement("Челябинская область", "Челябинск", 1_180_000, 55.1644, 61.4368, true),
            new Settlement("Омская область", "Омск", 1_100_000, 54.9885, 73.3242, true),
            new Settlement("Республика Башкортостан", "Уфа", 1_150_000, 54.7388, 55.9721, true),
            new Settlement("Красноярский край", "Красноярск", 1_200_000, 56.0153, 92.8932, true),
            new Settlement("Пермский край", "Пермь", 1_050_000, 58.0105, 56.2502, true),
            new Settlement("Воронежская область", "Воронеж", 1_050_000, 51.6755, 39.2089, true),
            new Settlement("Приморский край", "Владивосток", 620_000, 43.1155, 131.8855, true),
            new Settlement("Иркутская область", "Иркутск", 620_000, 52.2864, 104.2807, true),
            new Settlement("Тюменская область", "Тюмень", 850_000, 57.1530, 65.5343, true),
            new Settlement("Республика Дагестан", "Махачкала", 630_000, 42.9849, 47.5047, true),
            new Settlement("Псковская область", "Псков", 190_000, 57.8194, 28.3318, false),
            new Settlement("Архангельская область", "Архангельск", 350_000, 64.5393, 40.5187, true),
            new Settlement("Республика Карелия", "Петрозаводск", 280_000, 61.7891, 34.3596, true),
            new Settlement("Кемеровская область", "Новокузнецк", 530_000, 53.7596, 87.1216, true),
            new Settlement("Волгоградская область", "Волгоград", 1_000_000, 48.7080, 44.5133, true),
            new Settlement("Саратовская область", "Саратов", 830_000, 51.5336, 46.0343, true),
            new Settlement("Ставропольский край", "Ставрополь", 560_000, 45.0445, 41.9691, true),
            new Settlement("Хабаровский край", "Хабаровск", 615_000, 48.4802, 135.0719, true),
            new Settlement("Алтайский край", "Барнаул", 630_000, 53.3474, 83.7783, true),
            new Settlement("Томская область", "Томск", 570_000, 56.4846, 84.9482, true),
            new Settlement("Удмуртская Республика", "Ижевск", 650_000, 56.8527, 53.2115, true),
            new Settlement("Оренбургская область", "Оренбург", 560_000, 51.7682, 55.0969, true),
            new Settlement("Ульяновская область", "Ульяновск", 620_000, 54.3142, 48.4031, true),
            new Settlement("Пензенская область", "Пенза", 510_000, 53.1950, 45.0183, true),
            new Settlement("Ярославская область", "Ярославль", 570_000, 57.6261, 39.8845, true),
            new Settlement("Тульская область", "Тула", 470_000, 54.1930, 37.6178, true),
            new Settlement("Рязанская область", "Рязань", 530_000, 54.6296, 39.7425, true),
            new Settlement("Калининградская область", "Калининград", 490_000, 54.7104, 20.4522, true),
            new Settlement("Тверская область", "Тверь", 410_000, 56.8587, 35.9176, true),
            new Settlement("Владимирская область", "Владимир", 350_000, 56.1290, 40.4070, true),
            new Settlement("Калужская область", "Калуга", 340_000, 54.5138, 36.2612, true),
            new Settlement("Белгородская область", "Белгород", 340_000, 50.5956, 36.5873, true),
            new Settlement("Липецкая область", "Липецк", 500_000, 52.6102, 39.5947, true),
            new Settlement("Курская область", "Курск", 440_000, 51.7304, 36.1926, true),
            new Settlement("Брянская область", "Брянск", 400_000, 53.2436, 34.3634, true),
            new Settlement("Орловская область", "Орел", 300_000, 52.9704, 36.0635, true),
            new Settlement("Тамбовская область", "Тамбов", 280_000, 52.7212, 41.4523, true),
            new Settlement("Ивановская область", "Иваново", 360_000, 56.9995, 40.9728, true),
            new Settlement("Костромская область", "Кострома", 265_000, 57.7679, 40.9269, true),
            new Settlement("Вологодская область", "Вологда", 310_000, 59.2205, 39.8915, true),
            new Settlement("Мурманская область", "Мурманск", 265_000, 68.9707, 33.0749, true),
            new Settlement("Республика Коми", "Сыктывкар", 245_000, 61.6688, 50.8357, true),
            new Settlement("Новгородская область", "Великий Новгород", 225_000, 58.5213, 31.2755, true),
            new Settlement("Смоленская область", "Смоленск", 315_000, 54.7826, 32.0453, true),
            new Settlement("Астраханская область", "Астрахань", 525_000, 46.3497, 48.0408, true),
            new Settlement("Республика Калмыкия", "Элиста", 105_000, 46.3078, 44.2558, true),
            new Settlement("Кабардино-Балкарская Республика", "Нальчик", 245_000, 43.4853, 43.6071, true),
            new Settlement("Карачаево-Черкесская Республика", "Черкесск", 125_000, 44.2269, 42.0468, true),
            new Settlement("Республика Северная Осетия — Алания", "Владикавказ", 325_000, 43.0205, 44.6818, true),
            new Settlement("Чеченская Республика", "Грозный", 330_000, 43.3178, 45.6980, true),
            new Settlement("Республика Ингушетия", "Магас", 15_000, 43.1688, 44.8131, true),
            new Settlement("Республика Марий Эл", "Йошкар-Ола", 280_000, 56.6344, 47.8998, true),
            new Settlement("Чувашская Республика", "Чебоксары", 490_000, 56.1439, 47.2489, true),
            new Settlement("Республика Мордовия", "Саранск", 310_000, 54.1874, 45.1839, true),
            new Settlement("Кировская область", "Киров", 475_000, 58.6035, 49.6679, true),
            new Settlement("Чукотский автономный округ", "Анадырь", 15_000, 64.7333, 177.5167, true),
            new Settlement("Республика Саха (Якутия)", "Якутск", 360_000, 62.0355, 129.6755, true),
            new Settlement("Республика Бурятия", "Улан-Удэ", 435_000, 51.8335, 107.5840, true),
            new Settlement("Забайкальский край", "Чита", 335_000, 52.0515, 113.4712, true),
            new Settlement("Амурская область", "Благовещенск", 240_000, 50.2907, 127.5272, true),
            new Settlement("Еврейская автономная область", "Биробиджан", 70_000, 48.7946, 132.9218, true),
            new Settlement("Камчатский край", "Петропавловск-Камчатский", 165_000, 53.0370, 158.6559, true),
            new Settlement("Магаданская область", "Магадан", 90_000, 59.5682, 150.8085, true),
            new Settlement("Сахалинская область", "Южно-Сахалинск", 185_000, 46.9591, 142.7380, true),
            new Settlement("Курганская область", "Курган", 300_000, 55.4649, 65.3052, true),
            new Settlement("Ханты-Мансийский автономный округ — Югра", "Сургут", 400_000, 61.2540, 73.3962, true),
            new Settlement("Ямало-Ненецкий автономный округ", "Новый Уренгой", 120_000, 66.0833, 76.6333, true),
            new Settlement("Ненецкий автономный округ", "Нарьян-Мар", 25_000, 67.6381, 53.0069, true),
            new Settlement("Ханты-Мансийский автономный округ — Югра", "Ханты-Мансийск", 105_000, 61.0032, 69.0189, true),
            new Settlement("Ямало-Ненецкий автономный округ", "Салехард", 50_000, 66.5299, 66.6145, true)
    );

    private final Random random;
    private final double totalPopulationWeight;

    public TrafficSimulator() {
        this(System.nanoTime());
    }

    public TrafficSimulator(long seed) {
        random = new Random(seed);
        totalPopulationWeight = RUSSIAN_SETTLEMENTS.stream()
                .mapToDouble(Settlement::population)
                .sum();
    }

    /**
     * Генерирует события использования продукта только в пределах выбранных
     * российских населённых пунктов.
     */
    public List<TrafficEvent> generate(int eventCount, LocalDateTime from, LocalDateTime to) {
        if (eventCount < 0) {
            throw new IllegalArgumentException("eventCount не может быть отрицательным");
        }
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (!from.isBefore(to)) {
            throw new IllegalArgumentException("from должен быть раньше to");
        }

        List<TrafficEvent> events = new ArrayList<>(eventCount);
        for (int i = 0; i < eventCount; i++) {
            Settlement settlement = chooseSettlementByPopulation();
            LocalDateTime timestamp = randomTimestamp(from, to);

            double activity = activityFactor(timestamp, settlement.urban());
            int trafficVolume = Math.max(1, (int) Math.round(
                    (settlement.population() / 2_500.0) * activity
                            * (0.75 + random.nextDouble() * 0.5)));
            double usageProbability = Math.min(0.98,
                    (settlement.urban() ? 0.16 : 0.08) * activity);
            boolean productUsed = random.nextDouble() < usageProbability;

            events.add(new TrafficEvent(
                    timestamp,
                    generateSyntheticIp(settlement),
                    trafficVolume,
                    productUsed
            ));
        }
        return events;
    }

    private String generateSyntheticIp(Settlement settlement) {
        // 10.0.0.0/8 зарезервирован для локальных сетей. Третий октет
        // кодирует населённый пункт, последний делает IP неповторяющимся.
        int cityCode = RUSSIAN_SETTLEMENTS.indexOf(settlement) + 1;
        return "10.0." + cityCode + "." + (1 + random.nextInt(254));
    }

    private Settlement chooseSettlementByPopulation() {
        double value = random.nextDouble() * totalPopulationWeight;
        for (Settlement settlement : RUSSIAN_SETTLEMENTS) {
            value -= settlement.population();
            if (value <= 0) {
                return settlement;
            }
        }
        return RUSSIAN_SETTLEMENTS.get(RUSSIAN_SETTLEMENTS.size() - 1);
    }

    static GeoLocation locationForSyntheticCityCode(int cityCode) {
        if (cityCode < 1 || cityCode > RUSSIAN_SETTLEMENTS.size()) {
            throw new IllegalArgumentException("Неизвестный код населённого пункта: " + cityCode);
        }
        Settlement settlement = RUSSIAN_SETTLEMENTS.get(cityCode - 1);
        return new GeoLocation(
                "Россия",
                settlement.region(),
                settlement.city(),
                settlement.latitude(),
                settlement.longitude(),
                settlement.population(),
                settlement.urban()
        );
    }

    private LocalDateTime randomTimestamp(LocalDateTime from, LocalDateTime to) {
        long minutes = ChronoUnit.MINUTES.between(from, to);
        long selectedMinute = random.nextLong(minutes);
        LocalDateTime timestamp = from.plusMinutes(selectedMinute);

        // Небольшая коррекция к часам повышенной активности.
        int hour = timestamp.getHour();
        if (random.nextDouble() < 0.65) {
            int[] activeHours = {8, 9, 10, 12, 13, 17, 18, 19, 20, 21};
            hour = activeHours[random.nextInt(activeHours.length)];
            timestamp = timestamp.withHour(hour).withMinute(random.nextInt(60));
            if (timestamp.isBefore(from)) {
                timestamp = from;
            } else if (!timestamp.isBefore(to)) {
                timestamp = to.minusMinutes(1);
            }
        }
        return timestamp;
    }

    private double activityFactor(LocalDateTime timestamp, boolean urban) {
        int hour = timestamp.getHour();
        boolean weekend = timestamp.getDayOfWeek() == DayOfWeek.SATURDAY
                || timestamp.getDayOfWeek() == DayOfWeek.SUNDAY;
        double factor;

        if (weekend) {
            factor = (hour >= 11 && hour <= 20) ? 1.25 : 0.55;
        } else if (hour >= 7 && hour <= 10) {
            factor = urban ? 1.65 : 1.25;
        } else if (hour >= 17 && hour <= 20) {
            factor = urban ? 1.85 : 1.35;
        } else if (hour >= 22 || hour < 6) {
            factor = 0.25;
        } else {
            factor = urban ? 0.95 : 0.75;
        }
        return factor * (0.9 + random.nextDouble() * 0.2);
    }

    public record TrafficEvent(
            LocalDateTime timestamp,
            String ipAddress,
            int trafficVolume,
            boolean productUsed
    ) {
    }

    private record Settlement(
            String region,
            String city,
            int population,
            double latitude,
            double longitude,
            boolean urban
    ) {
    }
}

package simulator;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import ru.miet.geopopularity.dto.Settlement;
import ru.miet.geopopularity.util.SettlementLoader;

public class TrafficSimulator {

    // Список городов загружается из CSV
    private static final List<Settlement> settlements = SettlementLoader.loadFromResources();
    private static final double totalPopulationWeight = settlements.stream()
        .mapToDouble(Settlement::population)
        .sum();

    private final Random random;

    public TrafficSimulator() {
        this(System.nanoTime());
    }

    public TrafficSimulator(long seed) {
        random = new Random(seed);
    }

    public static GeoLocation locationForSyntheticCityCode(int cityCode) {
        if (cityCode < 1 || cityCode > settlements.size()) {
            throw new IllegalArgumentException("Неизвестный код населённого пункта: " + cityCode);
        }
        Settlement settlement = settlements.get(cityCode - 1);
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
        int cityCode = settlements.indexOf(settlement) + 1;
        return "10.0." + cityCode + "." + (1 + random.nextInt(254));
    }

    private Settlement chooseSettlementByPopulation() {
        double value = random.nextDouble() * totalPopulationWeight;
        for (Settlement settlement : settlements) {
            value -= settlement.population();
            if (value <= 0) {
                return settlement;
            }
        }
        return settlements.get(settlements.size() - 1);
    }

    public GeoLocation locationForSyntheticCityCode(int cityCode) {
        if (cityCode < 1 || cityCode > settlements.size()) {
            throw new IllegalArgumentException("Неизвестный код населённого пункта: " + cityCode);
        }
        Settlement settlement = settlements.get(cityCode - 1);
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

package simulator;

import ru.miet.geopopularity.dto.City;
import ru.miet.geopopularity.util.CityRegistry;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TrafficSimulator {
    private final Random random;
    private final CityRegistry cityRegistry;

    public TrafficSimulator(CityRegistry cityRegistry, long seed) {
        this.random = new Random(seed);
        this.cityRegistry = cityRegistry;
    }

    public List<TrafficEvent> generate(int eventCount, LocalDateTime from, LocalDateTime to) {
        List<TrafficEvent> events = new ArrayList<>(eventCount);
        for (int i = 0; i < eventCount; i++) {
            City city = cityRegistry.getRandomCity(random);
            LocalDateTime timestamp = randomTimestamp(from, to);

            // Имитируем нагрузку в зависимости от населения
            int trafficVolume = Math.max(1, (int) Math.round((city.population() / 2500.0) * (0.75 + random.nextDouble() * 0.5)));

            // 5% вероятность покупки
            boolean productUsed = random.nextDouble() < 0.05;

            // Синтетический IP (для совместимости со старым GeoIpResolver)
            String ip = "10.0." + (cityRegistry.getCities().indexOf(city) + 1) + "." + (1 + random.nextInt(254));

            events.add(new TrafficEvent(timestamp, ip, trafficVolume, productUsed));
        }
        return events;
    }

    private LocalDateTime randomTimestamp(LocalDateTime from, LocalDateTime to) {
        long minutes = ChronoUnit.MINUTES.between(from, to);
        return from.plusMinutes(random.nextLong(minutes));
    }

    public record TrafficEvent(
            LocalDateTime timestamp,
            String ipAddress,
            int trafficVolume,
            boolean productUsed
    ) {}
}
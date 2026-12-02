package simulator;

import ru.miet.geopopularity.dto.City;
import ru.miet.geopopularity.util.CityRegistry;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class EventGenerator {
    private final TrafficSimulator simulator;
    private final CityRegistry cityRegistry;

    public EventGenerator(CityRegistry cityRegistry, long seed) {
        this.cityRegistry = cityRegistry;
        this.simulator = new TrafficSimulator(cityRegistry, seed);
    }

    public List<EnrichedTrafficEvent> generate(int eventCount, LocalDateTime from, LocalDateTime to) {
        List<TrafficSimulator.TrafficEvent> rawEvents = simulator.generate(eventCount, from, to);
        List<EnrichedTrafficEvent> enriched = new ArrayList<>(rawEvents.size());

        for (TrafficSimulator.TrafficEvent raw : rawEvents) {
            int cityCode = Integer.parseInt(raw.ipAddress().split("\\.")[2]);
            City city = cityRegistry.getCityBySyntheticCode(cityCode);

            // Создаем GeoLocation для симулятора
            GeoLocation location = new GeoLocation(
                    "Россия", city.region(), city.city(),
                    city.latitude(), city.longitude(), city.population(),
                    !"RURAL".equals(city.urbanType())
            );

            enriched.add(new EnrichedTrafficEvent(
                    raw.timestamp(), raw.ipAddress(), location, raw.trafficVolume(), raw.productUsed()
            ));
        }
        return enriched;
    }
}
package simulator;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class EventGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final String CSV_HEADER = String.join(",",
            "timestamp",
            "ip_address",
            "country",
            "region",
            "city",
            "latitude",
            "longitude",
            "population",
            "urban",
            "traffic_volume",
            "product_used"
    );

    private final TrafficSimulator simulator;
    private final GeoIpResolver geoIpResolver;

    public EventGenerator() {
        this(new TrafficSimulator(), new SyntheticGeoIpResolver());
    }

    public EventGenerator(long seed) {
        this(new TrafficSimulator(seed), new SyntheticGeoIpResolver());
    }

    public EventGenerator(TrafficSimulator simulator, GeoIpResolver geoIpResolver) {
        this.simulator = Objects.requireNonNull(simulator, "simulator");
        this.geoIpResolver = Objects.requireNonNull(geoIpResolver, "geoIpResolver");
    }

    /**
     * Первый этап: получаем только сырые события с IP, без готовой локации.
     */
    public List<TrafficSimulator.TrafficEvent> generateRaw(
            int eventCount,
            LocalDateTime from,
            LocalDateTime to
    ) {
        return simulator.generate(eventCount, from, to);
    }

    /**
     * Второй этап: определяем локацию по IP через выбранный GeoIP-resolver.
     */
    public List<EnrichedTrafficEvent> generate(
            int eventCount,
            LocalDateTime from,
            LocalDateTime to
    ) {
        List<TrafficSimulator.TrafficEvent> rawEvents =
                generateRaw(eventCount, from, to);
        List<EnrichedTrafficEvent> enrichedEvents = new ArrayList<>(rawEvents.size());

        for (TrafficSimulator.TrafficEvent rawEvent : rawEvents) {
            GeoLocation location = geoIpResolver.resolve(rawEvent.ipAddress());
            enrichedEvents.add(new EnrichedTrafficEvent(
                    rawEvent.timestamp(),
                    rawEvent.ipAddress(),
                    location,
                    rawEvent.trafficVolume(),
                    rawEvent.productUsed()
            ));
        }
        return enrichedEvents;
    }

    public void writeCsv(
            Path output,
            int eventCount,
            LocalDateTime from,
            LocalDateTime to
    ) throws IOException {
        List<EnrichedTrafficEvent> events = generate(eventCount, from, to);
        Path parent = output.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write(CSV_HEADER);
            writer.newLine();
            for (EnrichedTrafficEvent event : events) {
                writer.write(toCsvRow(event));
                writer.newLine();
            }
        }
    }

    public void writeToPostgres(
            PostgresEventRepository repository,
            int eventCount,
            LocalDateTime from,
            LocalDateTime to
    ) throws SQLException {
        Objects.requireNonNull(repository, "repository");
        repository.saveAll(generate(eventCount, from, to));
    }

    private String toCsvRow(EnrichedTrafficEvent event) {
        GeoLocation location = event.location();
        return String.join(",",
                event.timestamp().format(DATE_FORMAT),
                event.ipAddress(),
                escapeCsv(location.country()),
                escapeCsv(location.region()),
                escapeCsv(location.city()),
                Double.toString(location.latitude()),
                Double.toString(location.longitude()),
                Integer.toString(location.population()),
                Boolean.toString(location.urban()),
                Integer.toString(event.trafficVolume()),
                Boolean.toString(event.productUsed())
        );
    }

    private String escapeCsv(String value) {
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public static void main(String[] args) throws IOException, SQLException {
        int eventCount = args.length > 0 ? Integer.parseInt(args[0]) : 1_000;
        LocalDateTime to = LocalDateTime.now();
        LocalDateTime from = to.minusDays(30);

        EventGenerator generator = new EventGenerator();
        if (args.length > 1 && "postgres".equalsIgnoreCase(args[1])) {
            generator.writeToPostgres(
                    PostgresEventRepository.fromEnvironment(),
                    eventCount,
                    from,
                    to
            );
            System.out.printf("Сгенерировано и сохранено в PostgreSQL: %d событий%n",
                    eventCount);
            return;
        }

        Path output = Path.of(args.length > 1 ? args[1] : "data/traffic.csv");
        generator.writeCsv(output, eventCount, from, to);
        System.out.printf("Сгенерировано %d событий: %s%n", eventCount, output);
    }
}

package simulator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;

public final class PostgresEventRepository {

    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS traffic_events (
                id BIGSERIAL PRIMARY KEY,
                event_timestamp TIMESTAMP NOT NULL,
                ip_address VARCHAR(45) NOT NULL,
                country VARCHAR(100) NOT NULL,
                region VARCHAR(150) NOT NULL,
                city VARCHAR(150) NOT NULL,
                latitude DOUBLE PRECISION NOT NULL,
                longitude DOUBLE PRECISION NOT NULL,
                population INTEGER NOT NULL,
                urban BOOLEAN NOT NULL,
                traffic_volume INTEGER NOT NULL,
                product_used BOOLEAN NOT NULL,
                created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """;

    private static final String INSERT_SQL = """
            INSERT INTO traffic_events (
                event_timestamp, ip_address, country, region, city,
                latitude, longitude, population, urban, traffic_volume, product_used
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final String url;
    private final String username;
    private final String password;

    public PostgresEventRepository(String url, String username, String password) {
        this.url = requireText(url, "url");
        this.username = requireText(username, "username");
        this.password = Objects.requireNonNull(password, "password");
    }

    public static PostgresEventRepository fromEnvironment() {
        return new PostgresEventRepository(
                environment("POSTGRES_URL", "jdbc:postgresql://localhost:5432/traffic"),
                environment("POSTGRES_USER", "postgres"),
                environment("POSTGRES_PASSWORD", null)
        );
    }

    public void saveAll(List<EnrichedTrafficEvent> events) throws SQLException {
        Objects.requireNonNull(events, "events");
        if (events.isEmpty()) {
            return;
        }

        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            connection.setAutoCommit(false);
            try {
                createTable(connection);
                try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
                    for (EnrichedTrafficEvent event : events) {
                        bind(statement, event);
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void createTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(CREATE_TABLE_SQL);
        }
    }

    private void bind(PreparedStatement statement, EnrichedTrafficEvent event)
            throws SQLException {
        GeoLocation location = event.location();
        statement.setObject(1, event.timestamp());
        statement.setString(2, event.ipAddress());
        statement.setString(3, location.country());
        statement.setString(4, location.region());
        statement.setString(5, location.city());
        statement.setDouble(6, location.latitude());
        statement.setDouble(7, location.longitude());
        statement.setInt(8, location.population());
        statement.setBoolean(9, location.urban());
        statement.setInt(10, event.trafficVolume());
        statement.setBoolean(11, event.productUsed());
    }

    private static String environment(String name, String defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            if (defaultValue == null) {
                throw new IllegalStateException("Не задана переменная окружения " + name);
            }
            return defaultValue;
        }
        return value;
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " не может быть пустым");
        }
        return value;
    }
}

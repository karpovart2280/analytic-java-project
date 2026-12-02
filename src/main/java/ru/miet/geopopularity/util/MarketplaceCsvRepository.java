package ru.miet.geopopularity.util;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.ProductInteraction;
import ru.miet.geopopularity.dto.ProductOffer;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MarketplaceCsvRepository {
    private MarketplaceCsvRepository() {
    }

    public static List<DataPacket> loadPackets(Path trafficPath, Path telemetryPath, Path productsPath, int limit) {
        return loadBatch(trafficPath, telemetryPath, productsPath, limit).packets();
    }

    public static BatchData loadBatch(Path trafficPath, Path telemetryPath, Path productsPath, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Размер пакета должен быть больше нуля");
        }

        Map<OfferKey, ProductOffer> offers = readOffers(productsPath);
        List<PendingTrafficEvent> selectedTraffic = new ArrayList<>(limit);
        try {
            try (BufferedReader reader = Files.newBufferedReader(trafficPath)) {
                String header = reader.readLine();
                if (header == null) {
                    throw new IllegalArgumentException("CSV с трафиком пуст: " + trafficPath);
                }

                Map<String, Integer> columns = columns(parseCsvLine(header, trafficPath, 1));
                requireColumns(columns, trafficPath, "timestamp", "ip_address", "traffic_volume", "product_used");
                String line;
                int lineNumber = 1;
                while (selectedTraffic.size() < limit && (line = reader.readLine()) != null) {
                    lineNumber++;
                    if (line.isBlank()) {
                        continue;
                    }
                    List<String> row = parseCsvLine(line, trafficPath, lineNumber);
                    try {
                        String timestamp = value(row, columns, "timestamp", trafficPath, lineNumber);
                        String ipAddress = value(row, columns, "ip_address", trafficPath, lineNumber);
                        if (ipAddress.isBlank()) {
                            throw new IllegalArgumentException("ip_address обязателен");
                        }
                        EventKey key = new EventKey(timestamp, ipAddress);
                        LocalDateTime eventTimestamp = LocalDateTime.parse(timestamp);
                        selectedTraffic.add(new PendingTrafficEvent(
                                key,
                                key,
                                eventTimestamp,
                                Integer.parseInt(value(row, columns, "traffic_volume", trafficPath, lineNumber)),
                                parseBoolean(value(row, columns, "product_used", trafficPath, lineNumber)),
                                rowMap(row, columns),
                                0
                        ));
                    } catch (RuntimeException exception) {
                        throw malformed(trafficPath, lineNumber, "неверный формат данных события", exception);
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать CSV с трафиком: " + trafficPath, exception);
        }
        if (selectedTraffic.isEmpty()) {
            throw new IllegalArgumentException("В CSV с трафиком нет событий: " + trafficPath);
        }

        Set<EventKey> selectedEvents = new java.util.HashSet<>();
        selectedTraffic.forEach(event -> selectedEvents.add(event.key()));
        TelemetryData telemetry = readTelemetry(telemetryPath, offers, selectedEvents);
        List<PendingTrafficEvent> batchTraffic = expandTraffic(selectedTraffic, limit);
        List<DataPacket> packets = new ArrayList<>(batchTraffic.size());
        List<Map<String, Object>> telemetryRows = new ArrayList<>();
        for (int i = 0; i < batchTraffic.size(); i++) {
            PendingTrafficEvent event = batchTraffic.get(i);
            TelemetryRow eventTelemetry = telemetry.byEvent().get(event.sourceKey());
            packets.add(new DataPacket(
                    eventTelemetry == null ? "TRAFFIC_CSV" : eventTelemetry.appKey(),
                    eventTelemetry == null ? "traffic-" + i : eventTelemetry.deviceId(),
                    event.key().ipAddress(),
                    eventTelemetry == null ? null : eventTelemetry.rawAddress(),
                    eventTelemetry == null ? Map.of() : eventTelemetry.moduleUsage(),
                    event.timestamp(),
                    event.trafficVolume(),
                    event.productUsed(),
                    eventTelemetry == null ? List.of() : eventTelemetry.interactions()
            ));
            List<Map<String, Object>> eventRows = telemetry.rowsByEvent()
                    .getOrDefault(event.sourceKey(), List.of());
            if (event.replicaIndex() == 0) {
                telemetryRows.addAll(eventRows);
            } else {
                eventRows.stream()
                        .map(row -> copyRowForEvent(row, event))
                        .forEach(telemetryRows::add);
            }
        }
        return new BatchData(
                packets,
                batchTraffic.stream().map(PendingTrafficEvent::row).toList(),
                telemetryRows
        );
    }

    private static List<PendingTrafficEvent> expandTraffic(List<PendingTrafficEvent> traffic, int limit) {
        if (traffic.size() >= limit) {
            return traffic;
        }

        int sourceSize = traffic.size();
        LocalDateTime firstTimestamp = traffic.stream()
                .map(PendingTrafficEvent::timestamp)
                .min(LocalDateTime::compareTo)
                .orElseThrow();
        LocalDateTime lastTimestamp = traffic.stream()
                .map(PendingTrafficEvent::timestamp)
                .max(LocalDateTime::compareTo)
                .orElseThrow();
        Duration cycleOffset = Duration.between(firstTimestamp, lastTimestamp).plusSeconds(1);
        List<PendingTrafficEvent> expanded = new ArrayList<>(limit);
        expanded.addAll(traffic);

        while (expanded.size() < limit) {
            int replicaIndex = expanded.size() / sourceSize;
            PendingTrafficEvent source = traffic.get(expanded.size() % sourceSize);
            LocalDateTime timestamp = source.timestamp().plus(cycleOffset.multipliedBy(replicaIndex));
            String timestampValue = timestamp.toString();
            EventKey key = new EventKey(timestampValue, source.key().ipAddress());
            Map<String, Object> row = copyRowForEvent(source.row(), key, timestamp, replicaIndex);
            expanded.add(new PendingTrafficEvent(
                    key,
                    source.sourceKey(),
                    timestamp,
                    source.trafficVolume(),
                    source.productUsed(),
                    row,
                    replicaIndex
            ));
        }
        return expanded;
    }

    private static Map<String, Object> copyRowForEvent(Map<String, Object> row, PendingTrafficEvent event) {
        return copyRowForEvent(row, event.key(), event.timestamp(), event.replicaIndex());
    }

    private static Map<String, Object> copyRowForEvent(
            Map<String, Object> row,
            EventKey key,
            LocalDateTime timestamp,
            int replicaIndex
    ) {
        Map<String, Object> copy = new LinkedHashMap<>(row);
        copy.put("timestamp", timestamp.toString());
        copy.put("ip_address", key.ipAddress());
        if (replicaIndex > 0 && copy.containsKey("interaction_id")) {
            copy.put("interaction_id", copy.get("interaction_id") + "-batch-" + replicaIndex);
        }
        return copy;
    }

    public static List<ProductOffer> loadOffers(Path path) {
        return List.copyOf(readOffers(path).values());
    }

    private static Map<OfferKey, ProductOffer> readOffers(Path path) {
        Map<OfferKey, ProductOffer> offers = new HashMap<>();
        List<String> lines = readLines(path, "каталог товаров");
        Map<String, Integer> columns = columns(parseCsvLine(lines.get(0), path, 1));
        requireColumns(columns, path, "product_id", "product_name", "category", "shop_id", "shop_name", "price",
                "season");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            List<String> row = parseCsvLine(lines.get(i), path, i + 1);
            try {
                ProductOffer offer = new ProductOffer(
                        value(row, columns, "product_id", path, i + 1),
                        value(row, columns, "product_name", path, i + 1),
                        value(row, columns, "category", path, i + 1),
                        value(row, columns, "shop_id", path, i + 1),
                        value(row, columns, "shop_name", path, i + 1),
                        new BigDecimal(value(row, columns, "price", path, i + 1)),
                        value(row, columns, "season", path, i + 1)
                );
                if (offer.productId().isBlank() || offer.shopId().isBlank()
                        || offer.productName().isBlank() || offer.shopName().isBlank()
                        || offer.price().signum() <= 0 || !isKnownSeason(offer.season())) {
                    throw new IllegalArgumentException(
                            "поля товара обязательны, цена должна быть положительной, сезон: лето/зима/межсезонье/круглогодичный");
                }
                if (offers.putIfAbsent(new OfferKey(offer.productId(), offer.shopId()), offer) != null) {
                    throw new IllegalArgumentException("повторяется предложение product_id + shop_id");
                }
            } catch (RuntimeException exception) {
                throw malformed(path, i + 1, "неверный формат предложения товара", exception);
            }
        }
        if (offers.isEmpty()) {
            throw new IllegalArgumentException("В каталоге товаров нет предложений: " + path);
        }
        return offers;
    }

    private static boolean isKnownSeason(String season) {
        return "лето".equals(season)
                || "зима".equals(season)
                || "межсезонье".equals(season)
                || "круглогодичный".equals(season);
    }

    private static TelemetryData readTelemetry(
            Path path,
            Map<OfferKey, ProductOffer> offers,
            Set<EventKey> selectedEvents
    ) {
        Map<EventKey, TelemetryRow> telemetry = new LinkedHashMap<>();
        Map<EventKey, List<Map<String, Object>>> rowsByEvent = new HashMap<>();
        Map<String, Integer> interactionIds = new HashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String header = reader.readLine();
            if (header == null) {
                throw new IllegalArgumentException("CSV с данными (телеметрия) пуст: " + path);
            }
            Map<String, Integer> columns = columns(parseCsvLine(header, path, 1));
            requireColumns(columns, path, "interaction_id", "timestamp", "ip_address", "app_key", "device_id", "raw_address",
                    "product_id", "shop_id", "action", "quantity");
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                List<String> row = parseCsvLine(line, path, lineNumber);
                EventKey key = new EventKey(
                        value(row, columns, "timestamp", path, lineNumber),
                        value(row, columns, "ip_address", path, lineNumber)
                );
                if (!selectedEvents.contains(key)) {
                    continue;
                }
                try {
                    String interactionId = value(row, columns, "interaction_id", path, lineNumber);
                    if (interactionId.isBlank() || interactionIds.putIfAbsent(interactionId, lineNumber) != null) {
                        throw new IllegalArgumentException("interaction_id отсутствует или повторяется");
                    }
                    rowsByEvent.computeIfAbsent(key, ignored -> new ArrayList<>()).add(rowMap(row, columns));
                    String appKey = value(row, columns, "app_key", path, lineNumber);
                    String deviceId = value(row, columns, "device_id", path, lineNumber);
                    String rawAddress = value(row, columns, "raw_address", path, lineNumber);
                    if (appKey.isBlank() || deviceId.isBlank() || rawAddress.isBlank()) {
                        throw new IllegalArgumentException("app_key, device_id и raw_address обязательны");
                    }

                    OfferKey offerKey = new OfferKey(
                            value(row, columns, "product_id", path, lineNumber),
                            value(row, columns, "shop_id", path, lineNumber)
                    );
                    ProductOffer offer = offers.get(offerKey);
                    if (offer == null) {
                        throw new IllegalArgumentException("товар не найден в каталоге: " + offerKey);
                    }
                    String action = value(row, columns, "action", path, lineNumber);
                    int quantity = parsePositiveInt(value(row, columns, "quantity", path, lineNumber));
                    ProductInteraction interaction = new ProductInteraction(offer, action, quantity);

                    TelemetryRow existing = telemetry.get(key);
                    if (existing == null) {
                        existing = new TelemetryRow(appKey, deviceId, rawAddress);
                        telemetry.put(key, existing);
                    } else if (!existing.appKey().equals(appKey)
                            || !existing.deviceId().equals(deviceId)
                            || !existing.rawAddress().equals(rawAddress)) {
                        throw new IllegalArgumentException("метаданные сессии различаются у одного события");
                    }
                    existing.add(interaction);
                } catch (RuntimeException exception) {
                    throw malformed(path, lineNumber, "неверный формат телеметрии", exception);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать CSV (телеметрия): " + path, exception);
        }
        return new TelemetryData(telemetry, rowsByEvent);
    }

    private static List<String> readLines(Path path, String description) {
        try {
            List<String> lines = Files.readAllLines(path);
            if (lines.isEmpty()) {
                throw new IllegalArgumentException("CSV с данными (" + description + ") пуст: " + path);
            }
            return lines;
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать CSV (" + description + "): " + path, exception);
        }
    }

    private static int parsePositiveInt(String value) {
        int parsed = Integer.parseInt(value);
        if (parsed <= 0) {
            throw new IllegalArgumentException("значение должно быть больше нуля");
        }
        return parsed;
    }

    private static boolean parseBoolean(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException("ожидалось true или false");
    }

    private static Map<String, Integer> columns(List<String> header) {
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < header.size(); i++) {
            if (columns.putIfAbsent(header.get(i).trim(), i) != null) {
                throw new IllegalArgumentException("В CSV повторяется имя колонки: " + header.get(i));
            }
        }
        return columns;
    }

    private static Map<String, Object> rowMap(List<String> row, Map<String, Integer> columns) {
        Map<String, Object> values = new LinkedHashMap<>();
        columns.forEach((column, index) -> {
            if (index < row.size()) {
                values.put(column, row.get(index));
            }
        });
        return values;
    }

    private static void requireColumns(Map<String, Integer> columns, Path path, String... required) {
        for (String column : required) {
            if (!columns.containsKey(column)) {
                throw new IllegalArgumentException("В CSV " + path + " отсутствует колонка " + column);
            }
        }
    }

    private static String value(List<String> row, Map<String, Integer> columns, String column,
                                Path path, int lineNumber) {
        int index = columns.get(column);
        if (index >= row.size()) {
            throw malformed(path, lineNumber, "отсутствует значение колонки " + column);
        }
        return row.get(index);
    }

    private static List<String> parseCsvLine(String line, Path path, int lineNumber) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (current == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (current == ',' && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(current);
            }
        }
        if (quoted) {
            throw malformed(path, lineNumber, "незакрытая кавычка");
        }
        fields.add(field.toString());
        return fields;
    }

    private static IllegalArgumentException malformed(Path path, int lineNumber, String message) {
        return new IllegalArgumentException("CSV " + path + ", строка " + lineNumber + ": " + message);
    }

    private static IllegalArgumentException malformed(Path path, int lineNumber, String message,
                                                       RuntimeException cause) {
        return new IllegalArgumentException(
                "CSV " + path + ", строка " + lineNumber + ": " + message, cause);
    }

    private record EventKey(String timestamp, String ipAddress) {
    }

    private record PendingTrafficEvent(
            EventKey key,
            EventKey sourceKey,
            LocalDateTime timestamp,
            int trafficVolume,
            boolean productUsed,
            Map<String, Object> row,
            int replicaIndex
    ) {
    }

    private record TelemetryData(
            Map<EventKey, TelemetryRow> byEvent,
            Map<EventKey, List<Map<String, Object>>> rowsByEvent
    ) {
    }

    public record BatchData(
            List<DataPacket> packets,
            List<Map<String, Object>> trafficRows,
            List<Map<String, Object>> telemetryRows
    ) {
        public BatchData {
            packets = List.copyOf(packets);
            trafficRows = immutableRows(trafficRows);
            telemetryRows = immutableRows(telemetryRows);
        }

        private static List<Map<String, Object>> immutableRows(List<Map<String, Object>> rows) {
            return rows.stream().map(Map::copyOf).toList();
        }
    }

    private record OfferKey(String productId, String shopId) {
    }

    private static final class TelemetryRow {
        private final String appKey;
        private final String deviceId;
        private final String rawAddress;
        private final List<ProductInteraction> interactions = new ArrayList<>();
        private final Map<String, Integer> moduleUsage = new HashMap<>();

        private TelemetryRow(String appKey, String deviceId, String rawAddress) {
            this.appKey = appKey;
            this.deviceId = deviceId;
            this.rawAddress = rawAddress;
        }

        private void add(ProductInteraction interaction) {
            interactions.add(interaction);
            moduleUsage.merge(interaction.action(), 1, Integer::sum);
        }

        private String appKey() {
            return appKey;
        }

        private String deviceId() {
            return deviceId;
        }

        private String rawAddress() {
            return rawAddress;
        }

        private List<ProductInteraction> interactions() {
            return List.copyOf(interactions);
        }

        private Map<String, Integer> moduleUsage() {
            return Map.copyOf(moduleUsage);
        }
    }
}

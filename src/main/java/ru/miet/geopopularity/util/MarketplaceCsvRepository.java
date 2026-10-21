package ru.miet.geopopularity.util;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.ProductInteraction;
import ru.miet.geopopularity.dto.ProductOffer;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MarketplaceCsvRepository {
    private MarketplaceCsvRepository() {
    }

    public static List<DataPacket> loadPackets(Path trafficPath, Path telemetryPath, Path productsPath, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Размер пакета должен быть больше нуля");
        }

        Map<OfferKey, ProductOffer> offers = readOffers(productsPath);
        Map<EventKey, TelemetryRow> telemetry = readTelemetry(telemetryPath, offers);
        List<DataPacket> packets = new ArrayList<>(limit);
        try {
            List<String> lines = Files.readAllLines(trafficPath);
            if (lines.isEmpty()) {
                throw new IllegalArgumentException("CSV с трафиком пуст: " + trafficPath);
            }

            Map<String, Integer> columns = columns(parseCsvLine(lines.get(0), trafficPath, 1));
            requireColumns(columns, trafficPath, "timestamp", "ip_address", "traffic_volume", "product_used");
            for (int i = 1; i < lines.size() && packets.size() < limit; i++) {
                if (lines.get(i).isBlank()) {
                    continue;
                }
                List<String> row = parseCsvLine(lines.get(i), trafficPath, i + 1);
                String timestamp = value(row, columns, "timestamp", trafficPath, i + 1);
                String ipAddress = value(row, columns, "ip_address", trafficPath, i + 1);
                EventKey key = new EventKey(timestamp, ipAddress);
                TelemetryRow eventTelemetry = telemetry.get(key);
                if (eventTelemetry == null) {
                    throw malformed(trafficPath, i + 1,
                            "не найдена телеметрия для события " + timestamp + " / " + ipAddress);
                }

                try {
                    packets.add(new DataPacket(
                            eventTelemetry.appKey(),
                            eventTelemetry.deviceId(),
                            ipAddress,
                            eventTelemetry.rawAddress(),
                            eventTelemetry.moduleUsage(),
                            LocalDateTime.parse(timestamp),
                            Integer.parseInt(value(row, columns, "traffic_volume", trafficPath, i + 1)),
                            parseBoolean(value(row, columns, "product_used", trafficPath, i + 1)),
                            eventTelemetry.interactions()
                    ));
                } catch (RuntimeException exception) {
                    throw malformed(trafficPath, i + 1, "неверный формат данных события", exception);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать CSV с трафиком: " + trafficPath, exception);
        }
        if (packets.isEmpty()) {
            throw new IllegalArgumentException("В CSV с трафиком нет событий: " + trafficPath);
        }
        return packets;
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

    private static Map<EventKey, TelemetryRow> readTelemetry(Path path, Map<OfferKey, ProductOffer> offers) {
        Map<EventKey, TelemetryRow> telemetry = new LinkedHashMap<>();
        List<String> lines = readLines(path, "телеметрия");
        Map<String, Integer> columns = columns(parseCsvLine(lines.get(0), path, 1));
        requireColumns(columns, path, "interaction_id", "timestamp", "ip_address", "app_key", "device_id", "raw_address",
                "product_id", "shop_id", "action", "quantity");
        Map<String, Integer> interactionIds = new HashMap<>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            List<String> row = parseCsvLine(lines.get(i), path, i + 1);
            try {
                String interactionId = value(row, columns, "interaction_id", path, i + 1);
                if (interactionId.isBlank() || interactionIds.putIfAbsent(interactionId, i) != null) {
                    throw new IllegalArgumentException("interaction_id отсутствует или повторяется");
                }
                EventKey key = new EventKey(
                        value(row, columns, "timestamp", path, i + 1),
                        value(row, columns, "ip_address", path, i + 1)
                );
                String appKey = value(row, columns, "app_key", path, i + 1);
                String deviceId = value(row, columns, "device_id", path, i + 1);
                String rawAddress = value(row, columns, "raw_address", path, i + 1);
                if (appKey.isBlank() || deviceId.isBlank() || rawAddress.isBlank()) {
                    throw new IllegalArgumentException("app_key, device_id и raw_address обязательны");
                }

                OfferKey offerKey = new OfferKey(
                        value(row, columns, "product_id", path, i + 1),
                        value(row, columns, "shop_id", path, i + 1)
                );
                ProductOffer offer = offers.get(offerKey);
                if (offer == null) {
                    throw new IllegalArgumentException("товар не найден в каталоге: " + offerKey);
                }
                String action = value(row, columns, "action", path, i + 1);
                int quantity = parsePositiveInt(value(row, columns, "quantity", path, i + 1));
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
                throw malformed(path, i + 1, "неверный формат телеметрии", exception);
            }
        }
        return telemetry;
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
        private EventKey {
            LocalDateTime.parse(timestamp);
            if (ipAddress.isBlank()) {
                throw new IllegalArgumentException("ip_address обязателен");
            }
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

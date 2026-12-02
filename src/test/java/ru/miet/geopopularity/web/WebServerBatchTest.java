package ru.miet.geopopularity.web;

import org.junit.jupiter.api.Test;
import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.util.MarketplaceCsvRepository;

import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WebServerBatchTest {
    @Test
    void analyticsEndpointsReturnOnlyTheActiveBatch() throws Exception {
        GeneratedBatchStore store = GeneratedBatchStore.getInstance();
        Map<String, Object> trafficRow = Map.of(
                "timestamp", "2026-09-06T09:35:26.597415",
                "ip_address", "10.0.1.1",
                "region", "Москва",
                "city", "Москва",
                "latitude", "55.7558",
                "longitude", "37.6176",
                "traffic_volume", "12"
        );
        DataPacket packet = new DataPacket(
                "APP_123", "device-1", "10.0.1.1", null, Map.of(),
                LocalDateTime.parse("2026-09-06T09:35:26.597415"), 12, false
        );
        List<Map<String, Object>> telemetryRows = List.of(
                Map.of("timestamp", "2026-09-06T09:35:26.597415", "ip_address", "10.0.1.1",
                        "product_id", "coat", "shop_id", "shop-a", "action", "product_views", "quantity", "1"),
                Map.of("timestamp", "2026-09-06T09:35:26.597415", "ip_address", "10.0.1.1",
                        "product_id", "coat", "shop_id", "shop-a", "action", "cart_additions", "quantity", "2")
        );
        store.publish(new MarketplaceCsvRepository.BatchData(
                List.of(packet), List.of(trafficRow), telemetryRows));

        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        WebServer server = new WebServer(port);
        try {
            server.start();
            HttpClient client = HttpClient.newHttpClient();
            String stats = get(client, port, "/api/stats");
            String traffic = get(client, port, "/api/traffic");

            assertTrue(stats.contains("\"batch_size\":1"));
            assertTrue(stats.contains("\"total_traffic_events\":1"));
            assertTrue(stats.contains("\"total_interactions\":2"));
            assertTrue(stats.contains("\"views\":1"));
            assertTrue(stats.contains("\"cart_additions\":1"));
            assertTrue(traffic.contains("\"city\":\"Москва\""));
            assertTrue(!traffic.contains("\"city\":\"Казань\""));
        } finally {
            server.stop();
            store.publish(new MarketplaceCsvRepository.BatchData(List.of(), List.of(), List.of()));
        }
    }

    private static String get(HttpClient client, int port, String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }
}
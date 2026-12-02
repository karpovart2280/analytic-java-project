package ru.miet.geopopularity.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.ProductInteraction;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketplaceCsvRepositoryTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void joinsTrafficAndTelemetryAndParsesQuotedAddress() throws Exception {
        Path traffic = temporaryDirectory.resolve("traffic.csv");
        Path telemetry = temporaryDirectory.resolve("telemetry.csv");
        Path products = temporaryDirectory.resolve("products.csv");
        Files.writeString(traffic, """
                timestamp,ip_address,country,region,city,latitude,longitude,population,urban,traffic_volume,product_used
                2026-09-06T09:35:26.597415,10.0.1.6,Россия,Москва,Москва,55.7558,37.6176,13100000,true,2098,false
                """);
        Files.writeString(telemetry, """
                interaction_id,timestamp,ip_address,app_key,device_id,raw_address,product_id,shop_id,action,quantity
                event-1,2026-09-06T09:35:26.597415,10.0.1.6,APP_123,device-1,"г. Москва, ул. Ленина, д. 1",coat,shop-a,product_views,1
                event-2,2026-09-06T09:35:26.597415,10.0.1.6,APP_123,device-1,"г. Москва, ул. Ленина, д. 1",coat,shop-b,cart_additions,1
                event-3,2026-09-06T09:35:26.597415,10.0.1.6,APP_123,device-1,"г. Москва, ул. Ленина, д. 1",hat,shop-a,orders,2
                """);
        Files.writeString(products, """
                product_id,product_name,category,shop_id,shop_name,price,season
                coat,Шуба,Одежда,shop-a,Магазин А,12000.00,зима
                coat,Шуба,Одежда,shop-b,Магазин Б,13500.00,зима
                hat,Шапка,Аксессуары,shop-a,Магазин А,2500.00,межсезонье
                mug,Кружка,Дом и быт,shop-a,Магазин А,500.00,круглогодичный
                """);

        List<DataPacket> packets = MarketplaceCsvRepository.loadPackets(traffic, telemetry, products, 1);

        assertEquals(1, packets.size());
        DataPacket packet = packets.get(0);
        assertEquals("APP_123", packet.appKey());
        assertEquals("device-1", packet.deviceId());
        assertEquals("г. Москва, ул. Ленина, д. 1", packet.rawAddress());
        assertEquals(1, packet.moduleUsage().get("product_views"));
        assertEquals(1, packet.moduleUsage().get("cart_additions"));
        assertEquals(1, packet.moduleUsage().get("orders"));
        assertEquals(3, packet.productInteractions().size());
        ProductInteraction view = packet.productInteractions().get(0);
        assertEquals("Шуба", view.offer().productName());
        assertEquals("Магазин А", view.offer().shopName());
        assertEquals("12000.00", view.offer().price().toPlainString());
        assertEquals("зима", view.offer().season());
        assertEquals("круглогодичный", MarketplaceCsvRepository.loadOffers(products).stream()
                .filter(offer -> "mug".equals(offer.productId()))
                .findFirst().orElseThrow().season());
        assertEquals("Магазин Б", packet.productInteractions().get(1).offer().shopName());
        assertEquals("13500.00", packet.productInteractions().get(1).offer().price().toPlainString());
        assertEquals(2, packet.productInteractions().get(2).quantity());
        assertEquals(2098, packet.trafficVolume());
    }

    @Test
    void loadsBatchWithTrafficEventWithoutTelemetry() {
        MarketplaceCsvRepository.BatchData batch = MarketplaceCsvRepository.loadBatch(
                Path.of("data", "traffic.csv"),
                Path.of("data", "telemetry.csv"),
                Path.of("data", "products.csv"),
                1_001
        );

        assertEquals(1_001, batch.packets().size());
        assertEquals(1_001, batch.trafficRows().size());
        assertEquals("Тольятти", batch.trafficRows().get(1_000).get("city"));
        assertTrue(batch.packets().get(1_000).productInteractions().isEmpty());
    }

    @Test
    void loadsRequestedBatchLargerThanBundledTrafficCsv() {
        MarketplaceCsvRepository.BatchData batch = MarketplaceCsvRepository.loadBatch(
                Path.of("data", "traffic.csv"),
                Path.of("data", "telemetry.csv"),
                Path.of("data", "products.csv"),
                1_500
        );

        assertEquals(1_500, batch.packets().size());
        assertEquals(1_500, batch.trafficRows().size());
    }

    @Test
    void expandsBatchWhenRequestedSizeExceedsAvailableTraffic() throws Exception {
        Path traffic = temporaryDirectory.resolve("expanded-traffic.csv");
        Path telemetry = temporaryDirectory.resolve("expanded-telemetry.csv");
        Path products = temporaryDirectory.resolve("expanded-products.csv");
        Files.writeString(traffic, """
                timestamp,ip_address,country,region,city,latitude,longitude,population,urban,traffic_volume,product_used
                2026-09-06T09:00:00,10.0.1.1,Россия,Москва,Москва,55.7558,37.6176,13100000,true,12,false
                2026-09-06T10:00:00,10.0.1.2,Россия,Татарстан,Казань,55.7961,49.1064,1300000,true,9,false
                """);
        Files.writeString(telemetry, """
                interaction_id,timestamp,ip_address,app_key,device_id,raw_address,product_id,shop_id,action,quantity
                event-1,2026-09-06T09:00:00,10.0.1.1,APP_123,device-1,"г. Москва",coat,shop-a,product_views,1
                event-2,2026-09-06T10:00:00,10.0.1.2,APP_123,device-2,"г. Казань",coat,shop-a,product_views,1
                """);
        Files.writeString(products, """
                product_id,product_name,category,shop_id,shop_name,price,season
                coat,Шуба,Одежда,shop-a,Магазин А,12000.00,зима
                """);

        MarketplaceCsvRepository.BatchData batch = MarketplaceCsvRepository.loadBatch(
                traffic, telemetry, products, 5
        );

        assertEquals(5, batch.packets().size());
        assertEquals(5, batch.trafficRows().size());
        assertEquals(5, batch.telemetryRows().size());
        assertEquals(5, batch.trafficRows().stream()
                .map(row -> row.get("timestamp"))
                .collect(java.util.stream.Collectors.toSet()).size());
        assertEquals(5, batch.telemetryRows().stream()
                .map(row -> row.get("interaction_id"))
                .collect(java.util.stream.Collectors.toSet()).size());
        assertTrue(batch.packets().stream().allMatch(packet -> !packet.productInteractions().isEmpty()));
        assertTrue(batch.trafficRows().stream().allMatch(trafficRow -> batch.telemetryRows().stream()
                .anyMatch(telemetryRow -> trafficRow.get("timestamp").equals(telemetryRow.get("timestamp"))
                        && trafficRow.get("ip_address").equals(telemetryRow.get("ip_address")))));
    }

    @Test
    void countsProductActionsSeparatelyFromTrafficEvents() {
        MarketplaceCsvRepository.BatchData batch = MarketplaceCsvRepository.loadBatch(
                Path.of("data", "traffic.csv"),
                Path.of("data", "telemetry.csv"),
                Path.of("data", "products.csv"),
                500
        );

        assertEquals(500, batch.trafficRows().size());
        assertEquals(2_500, batch.telemetryRows().size());
        assertEquals(1_991, batch.telemetryRows().stream()
                .filter(row -> "product_views".equals(row.get("action"))).count());
        assertEquals(401, batch.telemetryRows().stream()
                .filter(row -> "cart_additions".equals(row.get("action"))).count());
        assertEquals(108, batch.telemetryRows().stream()
                .filter(row -> "orders".equals(row.get("action"))).count());
    }

    @Test
    void loadsOnlyTrafficAndTelemetryRowsInRequestedBatch() throws Exception {
        Path traffic = temporaryDirectory.resolve("batch-traffic.csv");
        Path telemetry = temporaryDirectory.resolve("batch-telemetry.csv");
        Path products = temporaryDirectory.resolve("batch-products.csv");
        Files.writeString(traffic, """
                timestamp,ip_address,country,region,city,latitude,longitude,population,urban,traffic_volume,product_used
                2026-09-06T09:35:26.597415,10.0.1.1,Россия,Москва,Москва,55.7558,37.6176,13100000,true,12,false
                2026-09-06T10:35:26.597415,10.0.1.2,Россия,Татарстан,Казань,55.7961,49.1064,1300000,true,9,false
                """);
        Files.writeString(telemetry, """
                interaction_id,timestamp,ip_address,app_key,device_id,raw_address,product_id,shop_id,action,quantity
                event-1,2026-09-06T09:35:26.597415,10.0.1.1,APP_123,device-1,"г. Москва, ул. Ленина, д. 1",coat,shop-a,product_views,1
                event-2,2026-09-06T10:35:26.597415,10.0.1.2,APP_123,device-2,"г. Казань, ул. Ленина, д. 1",coat,shop-a,product_views,1
                """);
        Files.writeString(products, """
                product_id,product_name,category,shop_id,shop_name,price,season
                coat,Шуба,Одежда,shop-a,Магазин А,12000.00,зима
                """);

        MarketplaceCsvRepository.BatchData batch = MarketplaceCsvRepository.loadBatch(
                traffic, telemetry, products, 1
        );

        assertEquals(1, batch.packets().size());
        assertEquals(1, batch.trafficRows().size());
        assertEquals("Москва", batch.trafficRows().get(0).get("city"));
        assertEquals(1, batch.telemetryRows().size());
        assertEquals("10.0.1.1", batch.telemetryRows().get(0).get("ip_address"));
    }

    @Test
    void loadsBundledTrafficAndTelemetryTogether() {
        List<DataPacket> packets = MarketplaceCsvRepository.loadPackets(
                Path.of("data", "traffic.csv"),
                Path.of("data", "telemetry.csv"),
                Path.of("data", "products.csv"),
                1_000
        );

        assertEquals(1_000, packets.size());
        assertTrue(packets.get(0).moduleUsage().containsKey("product_views"));
        assertTrue(packets.get(0).productInteractions().stream()
                .anyMatch(interaction -> "product_views".equals(interaction.action())));
        assertTrue(packets.stream().allMatch(packet -> !packet.productInteractions().isEmpty()));
        assertTrue(MarketplaceCsvRepository.loadOffers(Path.of("data", "products.csv")).size() >= 500);
    }
}

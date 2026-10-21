package ru.miet.geopopularity.web;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import ru.miet.geopopularity.dto.TelemetryDto;

public class SimpleWebServer {
    private final List<TelemetryDto> recentEvents = new CopyOnWriteArrayList<>();
    private final AtomicInteger totalProcessed = new AtomicInteger(0); // Счётчик всех обработанных
    private final HttpServer server;

    public SimpleWebServer(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        
        server.createContext("/", new HtmlHandler());
        server.createContext("/api/events", new ApiHandler());
        server.createContext("/api/clear", new ClearHandler());
        server.createContext("/api/stats", new StatsHandler());
        
        server.setExecutor(null);
        server.start();
        System.out.println("[WEB] Сервер запущен на порту " + port);
    }

    public void addEvent(TelemetryDto event) {
        recentEvents.add(event);
        totalProcessed.incrementAndGet();
        if (recentEvents.size() > 200) {
            recentEvents.remove(0);
        }
    }

    // Очистка списка событий
    public void clearEvents() {
        recentEvents.clear();
        System.out.println("[WEB] Список событий очищен");
    }

    public int getTotalProcessed() {
        return totalProcessed.get();
    }

    // Обработчик HTML
    private class HtmlHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Path htmlPath = Path.of("src/main/resources/web/index.html");
            if (Files.exists(htmlPath)) {
                byte[] html = Files.readAllBytes(htmlPath);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, html.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(html);
                }
            } else {
                String error = "HTML файл не найден. Создайте src/main/resources/web/index.html";
                exchange.sendResponseHeaders(500, error.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(error.getBytes(StandardCharsets.UTF_8));
                }
            }
        }
    }

    // Обработчик API событий
    private class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            StringBuilder json = new StringBuilder("[\n");
            for (int i = 0; i < recentEvents.size(); i++) {
                TelemetryDto e = recentEvents.get(i);
                json.append("  {\n")
                    .append("    \"userId\": \"").append(e.userId()).append("\",\n")
                    .append("    \"appKey\": \"").append(e.appKey()).append("\",\n")
                    .append("    \"scenario\": \"").append(e.scenario()).append("\",\n")
                    .append("    \"city\": \"").append(e.city()).append("\",\n")
                    .append("    \"region\": \"").append(e.region()).append("\",\n")
                    .append("    \"clothingCategory\": \"").append(e.clothingCategory()).append("\",\n")
                    .append("    \"season\": \"").append(e.season()).append("\",\n")
                    .append("    \"price\": ").append(e.priceRub()).append(",\n")
                    .append("    \"quantity\": ").append(e.quantity()).append(",\n")
                    .append("    \"coords\": [").append(e.latitude()).append(", ").append(e.longitude()).append("],\n")
                    .append("    \"timestamp\": \"").append(e.timestamp()).append("\"\n")
                    .append("  }").append(i < recentEvents.size() - 1 ? "," : "").append("\n");
            }
            json.append("]");

            byte[] response = json.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
    }

    // Обработчик очистки
    private class ClearHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            clearEvents();
            String response = "{\"status\": \"ok\", \"message\": \"Данные очищены\"}";
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    // Обработчик статистики
    private class StatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String response = String.format(
                "{\"totalProcessed\": %d, \"recentCount\": %d}",
                totalProcessed.get(), recentEvents.size()
            );
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    public void stop() {
        server.stop(0);
    }
}
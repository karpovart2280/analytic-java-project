package ru.miet.geopopularity.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import ru.miet.geopopularity.dto.Settlement;

public class SettlementLoader {

    public static List<Settlement> loadFromResources() {
        List<Settlement> settlements = new ArrayList<>();
        try (InputStream is = SettlementLoader.class.getResourceAsStream("/data/settlements.csv");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            
            String line = reader.readLine(); // пропускаем заголовок
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                
                String[] parts = line.split(",");
                if (parts.length >= 6) {
                    settlements.add(new Settlement(
                        parts[0].trim(),
                        parts[1].trim(),
                        Integer.parseInt(parts[2].trim()),
                        Double.parseDouble(parts[3].trim()),
                        Double.parseDouble(parts[4].trim()),
                        Boolean.parseBoolean(parts[5].trim())
                    ));
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Не удалось загрузить settlements.csv: " + e.getMessage(), e);
        }
        return settlements;
    }
}
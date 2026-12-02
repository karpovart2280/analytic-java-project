package ru.miet.geopopularity.util;

import ru.miet.geopopularity.dto.City;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public class CityRegistry {
    private final List<City> cities;
    private final double totalWeight;

    public CityRegistry(Path csvPath) {
        this.cities = new ArrayList<>();
        try (var lines = Files.lines(csvPath)) {
            lines.skip(1).forEach(line -> {
                String[] p = line.split(",", -1);
                if (p.length >= 9) {
                    cities.add(new City(
                            p[0], p[1], p[2], p[3],
                            Double.parseDouble(p[4]), Double.parseDouble(p[5]),
                            Integer.parseInt(p[6]), p[7], Double.parseDouble(p[8])
                    ));
                }
            });
        } catch (IOException e) {
            throw new RuntimeException("Не удалось прочитать CSV с городами: " + csvPath, e);
        }
        this.totalWeight = cities.stream().mapToDouble(City::weight).sum();
        if (cities.isEmpty() || !Double.isFinite(totalWeight) || totalWeight <= 0) {
            throw new IllegalArgumentException("CSV с городами пуст или содержит некорректные веса: " + csvPath);
        }
    }

    public City getRandomCity(Random random) {
        Objects.requireNonNull(random, "random");
        double val = random.nextDouble() * totalWeight;
        for (City city : cities) {
            val -= city.weight();
            if (val <= 0) return city;
        }
        return cities.get(cities.size() - 1);
    }

    public City getCityBySyntheticCode(int cityCode) {
        if (cityCode < 1 || cityCode > cities.size()) {
            throw new IllegalArgumentException("Неизвестный код города: " + cityCode);
        }
        return cities.get(cityCode - 1);
    }

    public String getRandomDifferentCity(String currentCity, Random random) {
        Objects.requireNonNull(random, "random");
        List<City> alternatives = cities.stream()
                .filter(city -> !city.city().equals(currentCity))
                .toList();
        if (alternatives.isEmpty()) {
            throw new IllegalStateException("В CSV нет другого города для создания конфликта");
        }
        return alternatives.get(random.nextInt(alternatives.size())).city();
    }

    public List<City> getCities() {
        return Collections.unmodifiableList(cities);
    }
}
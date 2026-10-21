package simulator;

import ru.miet.geopopularity.dto.City;
import ru.miet.geopopularity.util.CityRegistry;

import java.util.Objects;

/**
 * Локальный resolver для искусственного датасета.
 *
 * IP из диапазона 10.0.0.0/8 не будут найдены настоящей внешней GeoIP-базой.
 * Этот класс имитирует её поведение и нужен для разработки без сторонних
 * сервисов и реальных персональных данных.
 */
public final class SyntheticGeoIpResolver implements GeoIpResolver {
    private final CityRegistry cityRegistry;

    public SyntheticGeoIpResolver(CityRegistry cityRegistry) {
        this.cityRegistry = Objects.requireNonNull(cityRegistry, "cityRegistry");
    }

    @Override
    public GeoLocation resolve(String ipAddress) {
        Objects.requireNonNull(ipAddress, "ipAddress");
        String[] octets = ipAddress.split("\\.", -1);
        if (octets.length != 4 || !isPrivateSyntheticAddress(octets)) {
            throw new IllegalArgumentException(
                    "Ожидался synthetic IP формата 10.0.<код города>.<хост>: " + ipAddress
            );
        }

        int cityCode;
        try {
            cityCode = Integer.parseInt(octets[2]);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Некорректный IP: " + ipAddress, exception);
        }

        City city = cityRegistry.getCityBySyntheticCode(cityCode);
        return new GeoLocation(
                "Россия",
                city.region(),
                city.city(),
                city.latitude(),
                city.longitude(),
                city.population(),
                !"RURAL".equals(city.urbanType())
        );
    }

    private boolean isPrivateSyntheticAddress(String[] octets) {
        return "10".equals(octets[0])
                && "0".equals(octets[1])
                && isOctet(octets[2])
                && isOctet(octets[3])
                && Integer.parseInt(octets[2]) > 0;
    }

    private boolean isOctet(String value) {
        try {
            int number = Integer.parseInt(value);
            return number >= 0 && number <= 255;
        } catch (NumberFormatException exception) {
            return false;
        }
    }
}

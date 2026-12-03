package ua.restaurant.io;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

public final class AppProperties {
    private final Properties properties;

    public AppProperties(Properties properties) {
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
    }

    public Path path(String key) {
        String value = requiredValue(key);
        return Path.of(value);
    }

    public int port(String key) {
        String value = requiredValue(key);
        try {
            int port = Integer.parseInt(value);
            if (port < 0 || port > 65535) {
                throw new IllegalArgumentException("Port must be between 0 and 65535: " + key);
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid port property: " + key, exception);
        }
    }

    private String requiredValue(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing property: " + key);
        }
        return value.trim();
    }
}

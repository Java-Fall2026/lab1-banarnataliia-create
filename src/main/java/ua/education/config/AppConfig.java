package ua.education.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {
    private final Properties properties = new Properties();

    public AppConfig(String resourceName) throws IOException {
        try (InputStream input = AppConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (input == null) throw new IOException("Configuration resource not found: " + resourceName);
            properties.load(input);
        }
    }

    public AppConfig(Properties properties) {
        this.properties.putAll(properties);
    }

    public String required(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required configuration key: " + key);
        }
        return value.trim();
    }
}

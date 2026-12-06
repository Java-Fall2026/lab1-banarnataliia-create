package ua.education.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

public enum DataFormat {
    JSON, YAML;

    public static DataFormat fromPath(Path path) throws IOException {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".json")) return JSON;
        if (name.endsWith(".yaml") || name.endsWith(".yml")) return YAML;
        throw new IOException("Unsupported data file extension: " + name);
    }
}

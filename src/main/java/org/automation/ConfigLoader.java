package org.automation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class ConfigLoader {

    public static Map<String, String> load(String filePath) {
        Map<String, String> config = new HashMap<>();
        try {
            Files.lines(Paths.get(filePath))
                    .filter(line -> !line.trim().isEmpty())
                    .filter(line -> !line.startsWith("#"))
                    .forEach(line -> {
                        String[] parts = line.split("=", 2);
                        config.put(parts[0].trim(), parts[1].trim());
                    });
        } catch (IOException e) {
            throw new RuntimeException("Failed to load config file: " + filePath, e);
        }
        return config;
    }
}

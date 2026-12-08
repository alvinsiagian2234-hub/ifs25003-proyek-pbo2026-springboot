package org.delcom.ifs25003springbootdefectwise;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads key=value pairs from a local .env file into system properties without overwriting
 * existing OS environment variables or explicitly supplied JVM system properties.
 */
public final class DotEnv {

    private DotEnv() {
    }

    public static void loadDefault() {
        load(Path.of(".env"));
    }

    public static Map<String, String> load(Path envFile) {
        Map<String, String> loaded = new LinkedHashMap<>();
        if (envFile == null || !Files.isRegularFile(envFile)) {
            return loaded;
        }
        try {
            List<String> lines = Files.readAllLines(envFile, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                parseLine(rawLine, loaded);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read .env file: " + envFile.getFileName(), ex);
        }
        return loaded;
    }

    private static void parseLine(String rawLine, Map<String, String> loaded) {
        String trimmed = rawLine.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            return;
        }
        int eqIdx = trimmed.indexOf('=');
        if (eqIdx <= 0) {
            return;
        }
        String key = trimmed.substring(0, eqIdx).trim();
        String value = stripQuotes(trimmed.substring(eqIdx + 1).trim());
        loaded.put(key, value);
        if (System.getenv(key) == null && System.getProperty(key) == null) {
            System.setProperty(key, value);
        }
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }
}

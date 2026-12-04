package com.innomarket.briefings.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Process environment first, then a local {@code .env} file.
 * Maven does not source {@code .env}, so tests and {@code mvn spring-boot:run}
 * can still see values that {@code run-local.sh} would export.
 */
public final class LocalEnv {

    private static final Map<String, String> FILE_VALUES = loadFile();

    private LocalEnv() {
    }

    public static String get(String name) {
        String fromProcess = System.getenv(name);
        if (fromProcess != null && !fromProcess.isBlank()) {
            return fromProcess;
        }

        String fromFile = FILE_VALUES.get(name);
        if (fromFile == null || fromFile.isBlank()) {
            return null;
        }

        return fromFile;
    }

    private static Map<String, String> loadFile() {
        String userDir = System.getProperty("user.dir", ".");
        Path directory = Path.of(userDir);
        Path parent = directory.getParent();

        List<Path> candidates = parent == null
                ? List.of(
                        directory.resolve(".env"),
                        directory.resolve("backend").resolve(".env")
                )
                : List.of(
                        directory.resolve(".env"),
                        directory.resolve("backend").resolve(".env"),
                        parent.resolve(".env"),
                        parent.resolve("backend").resolve(".env")
                );

        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                return parse(candidate);
            }
        }

        return Map.of();
    }

    private static Map<String, String> parse(Path file) {
        Map<String, String> values = new HashMap<>();

        List<String> lines;
        try {
            lines = Files.readAllLines(file);
        } catch (IOException exception) {
            return Map.of();
        }

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("export ")) {
                line = line.substring("export ".length()).trim();
            }

            int separator = line.indexOf('=');
            if (separator <= 0) {
                continue;
            }

            String key = line.substring(0, separator).trim();
            String value = unquote(line.substring(separator + 1).trim());
            if (!key.isEmpty()) {
                values.put(key, value);
            }
        }

        return Map.copyOf(values);
    }

    private static String unquote(String value) {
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

package org.delcom.ifs25037springbootsmartcanteen;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DotEnv {

    private static final String ENV_FILE_NAME = ".env";

    private DotEnv() {
    }

    public static void load() {
        load(Path.of(ENV_FILE_NAME));
    }

    static void load(Path envFile) {
        if (!Files.exists(envFile)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(envFile, StandardCharsets.UTF_8)) {
                applyLine(line);
            }
        } catch (IOException ignored) {
            // Abaikan jika .env tidak dapat dibaca
        }
    }

    private static void applyLine(String line) {
        String trimmed = line.trim();
        int eq = trimmed.indexOf('=');
        if (trimmed.startsWith("#") || eq <= 0) {
            return;
        }
        String key = trimmed.substring(0, eq).trim();
        if (System.getenv(key) == null && System.getProperty(key) == null) {
            System.setProperty(key, unquote(trimmed.substring(eq + 1).trim()));
        }
    }

    private static String unquote(String value) {
        boolean quoted = value.length() >= 2
                && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")));
        return quoted ? value.substring(1, value.length() - 1) : value;
    }
}

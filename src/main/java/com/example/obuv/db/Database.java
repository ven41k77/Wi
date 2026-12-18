package com.example.obuv.db;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class Database {

    private static final Properties SETTINGS = loadSettings();

    private Database() {
    }

    public static boolean discountsEnabled() {
        return Boolean.parseBoolean(SETTINGS.getProperty("pricing.discounts", "false"));
    }

    public static Connection openConnection() throws SQLException {
        return DriverManager.getConnection(
                setting("db.url", "CHUDO_DB_URL"),
                setting("db.user", "CHUDO_DB_USER"),
                setting("db.password", "CHUDO_DB_PASSWORD"));
    }

    /** Переменная окружения имеет приоритет над db.properties. */
    private static String setting(String key, String environmentName) {
        String fromEnvironment = System.getenv(environmentName);
        if (fromEnvironment != null && !fromEnvironment.isBlank()) {
            return fromEnvironment;
        }
        return SETTINGS.getProperty(key, "");
    }

    private static Properties loadSettings() {
        Properties properties = new Properties();
        try (InputStream stream = Database.class.getResourceAsStream("/db.properties")) {
            if (stream != null) {
                properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        java.nio.file.Path local = java.nio.file.Path.of("db.properties");
        if (java.nio.file.Files.isRegularFile(local)) {
            try (var reader = java.nio.file.Files.newBufferedReader(local, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return properties;
    }
}

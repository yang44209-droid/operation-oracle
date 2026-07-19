package com.ee5805.oracle.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConfig {
    private static final String LOCAL_PROPERTIES = "application.properties";

    private DatabaseConfig() {
    }

    public static Connection getConnection() throws SQLException {
        Properties local = loadLocalProperties();
        String url = requiredSetting("ORACLE_DB_URL", "db.url", local);
        String user = requiredSetting("ORACLE_DB_USER", "db.user", local);
        String password = requiredSetting("ORACLE_DB_PASSWORD", "db.password", local);
        return DriverManager.getConnection(url, user, password);
    }

    private static String requiredSetting(String environmentName, String propertyName, Properties local) {
        String value = System.getenv(environmentName);
        if (value == null || value.isBlank()) {
            value = local.getProperty(propertyName);
        }
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Database configuration is incomplete. Set " + environmentName + ".");
        }
        return value;
    }

    private static Properties loadLocalProperties() {
        Properties properties = new Properties();
        try (InputStream input = DatabaseConfig.class.getClassLoader().getResourceAsStream(LOCAL_PROPERTIES)) {
            if (input != null) {
                properties.load(input);
            }
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("Local database configuration could not be read.", exception);
        }
    }
}

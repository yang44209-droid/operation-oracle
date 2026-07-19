package com.ee5805.oracle.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ee5805.oracle.security.PasswordHasher;
import java.net.URI;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Time;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class MySqlPersistenceIntegrationTest {
    private static final String EXPECTED_DATABASE = "operation_oracle_test";

    @Test
    void persistsAuthenticationAndReadingDataWithRealConstraints() throws Exception {
        TestDatabase settings = TestDatabase.fromEnvironment();
        Assumptions.assumeTrue(settings.isConfigured(),
                "ORACLE_TEST_DB_URL, ORACLE_TEST_DB_USER and ORACLE_TEST_DB_PASSWORD are required");
        assertEquals(EXPECTED_DATABASE, settings.databaseName(),
                "Integration tests refuse every database except operation_oracle_test");
        assertNotEquals("root", settings.user().toLowerCase(Locale.ROOT),
                "Integration tests must not use root");

        String username = "codex_it_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String passwordHash = new PasswordHasher().hash("integration-password".toCharArray());
        assertFalse(passwordHash.contains("integration-password"));

        try (Connection connection = DriverManager.getConnection(settings.url(), settings.user(), settings.password())) {
            connection.setAutoCommit(false);
            try {
                long userId = insertUser(connection, username, passwordHash);
                verifyUser(connection, username, passwordHash, "重庆市");
                assertThrows(SQLIntegrityConstraintViolationException.class,
                        () -> insertUser(connection, username, passwordHash));
                verifyFortune(connection, 1);
                verifyFortune(connection, 96);
                insertReading(connection, userId, 1);
                assertThrows(SQLIntegrityConstraintViolationException.class,
                        () -> insertReading(connection, Long.MAX_VALUE, 1));
            } finally {
                connection.rollback();
            }
        }
    }

    private long insertUser(Connection connection, String username, String hash) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, birth_place, birth_date, birth_time, "
                + "birth_zone_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"user_id"})) {
            statement.setString(1, username);
            statement.setString(2, hash);
            statement.setString(3, "重庆市");
            statement.setDate(4, Date.valueOf("2000-01-02"));
            statement.setTime(5, Time.valueOf("13:45:00"));
            statement.setString(6, "Asia/Hong_Kong");
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                assertTrue(keys.next());
                return keys.getLong(1);
            }
        }
    }

    private void verifyUser(Connection connection, String username, String expectedHash, String expectedPlace) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT password_hash, birth_place FROM users WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(expectedHash, result.getString("password_hash"));
                assertEquals(expectedPlace, result.getString("birth_place"));
            }
        }
    }

    private void verifyFortune(Connection connection, int fortuneId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT fortune_category, poem FROM fortunes WHERE fortune_id = ?")) {
            statement.setInt(1, fortuneId);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next(), "Expected seeded fortune " + fortuneId);
                assertFalse(result.getString("fortune_category").isBlank());
                assertFalse(result.getString("poem").isBlank());
            }
        }
    }

    private void insertReading(Connection connection, long userId, int fortuneId) throws SQLException {
        String sql = "INSERT INTO fortune_readings (user_id, fortune_id, interest_codes, response_language, "
                + "bazi_snapshot, interpretation, is_mock) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setInt(2, fortuneId);
            statement.setString(3, "integration-test");
            statement.setString(4, "en");
            statement.setString(5, "integration-test");
            statement.setString(6, "integration-test");
            statement.setBoolean(7, true);
            statement.executeUpdate();
        }
    }

    private static final class TestDatabase {
        private final String url;
        private final String user;
        private final String password;

        private TestDatabase(String url, String user, String password) {
            this.url = url;
            this.user = user;
            this.password = password;
        }

        static TestDatabase fromEnvironment() {
            return new TestDatabase(System.getenv("ORACLE_TEST_DB_URL"),
                    System.getenv("ORACLE_TEST_DB_USER"), System.getenv("ORACLE_TEST_DB_PASSWORD"));
        }

        boolean isConfigured() {
            return present(url) && present(user) && present(password);
        }

        String databaseName() {
            if (!isConfigured() || !url.startsWith("jdbc:mysql://")) {
                return "";
            }
            try {
                URI uri = URI.create(url.substring("jdbc:".length()));
                String path = uri.getPath();
                return path != null && path.length() > 1 ? path.substring(1) : "";
            } catch (IllegalArgumentException exception) {
                return "";
            }
        }

        private static boolean present(String value) {
            return value != null && !value.isBlank();
        }

        String url() { return url; }
        String user() { return user; }
        String password() { return password; }
    }
}

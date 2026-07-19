package com.ee5805.oracle.dao;

import com.ee5805.oracle.application.port.FortuneCatalog;
import com.ee5805.oracle.config.DatabaseConfig;
import com.ee5805.oracle.model.Fortune;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class JdbcFortuneCatalog implements FortuneCatalog {
    private static final String SELECT = "SELECT fortune_id, fortune_category, poem FROM fortunes WHERE fortune_id = ?";
    private final ConnectionProvider connections;

    public JdbcFortuneCatalog() { this(DatabaseConfig::getConnection); }
    public JdbcFortuneCatalog(ConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override public Optional<Fortune> findById(int fortuneId) {
        if (fortuneId < 1 || fortuneId > 96) return Optional.empty();
        try (Connection connection = connections.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT)) {
            statement.setInt(1, fortuneId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return Optional.empty();
                Fortune.Level level = Fortune.Level.valueOf(
                        result.getString("fortune_category").toUpperCase(Locale.ROOT));
                return Optional.of(new Fortune(result.getInt("fortune_id"), level, result.getString("poem")));
            }
        } catch (SQLException | IllegalArgumentException exception) {
            throw new FortunePersistenceException("Fortune catalog is unavailable.", exception);
        }
    }
}

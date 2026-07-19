package com.ee5805.oracle.dao;

import com.ee5805.oracle.config.DatabaseConfig;
import com.ee5805.oracle.model.User;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Types;
import java.util.Optional;

public class UserDao {
    private static final String SELECT_COLUMNS =
            "user_id, username, password_hash, birth_place, birth_date, birth_time, birth_zone_id";

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE username = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapUser(result)) : Optional.empty();
            }
        }
    }

    public Optional<User> findById(long userId) throws SQLException {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE user_id = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapUser(result)) : Optional.empty();
            }
        }
    }

    public boolean usernameExists(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public void create(User user) throws SQLException {
        String sql = "INSERT INTO users "
                + "(username, password_hash, birth_place, birth_date, birth_time, birth_zone_id, "
                + "beijing_birth_datetime, bazi) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.getUsername());
            statement.setString(2, user.getPasswordHash());
            statement.setString(3, user.getBirthPlace());
            statement.setDate(4, Date.valueOf(user.getBirthDate()));
            statement.setTime(5, Time.valueOf(user.getBirthTime()));
            statement.setString(6, user.getBirthZoneId());
            statement.setNull(7, Types.TIMESTAMP);
            statement.setNull(8, Types.VARCHAR);
            statement.executeUpdate();
        }
    }

    private User mapUser(ResultSet result) throws SQLException {
        return new User(result.getLong("user_id"), result.getString("username"),
                result.getString("password_hash"), result.getString("birth_place"),
                result.getDate("birth_date").toLocalDate(), result.getTime("birth_time").toLocalTime(),
                result.getString("birth_zone_id"));
    }
}

package com.ee5805.oracle.dao;

import com.ee5805.oracle.application.FortuneReadingDraft;
import com.ee5805.oracle.application.port.FortuneReadingSink;
import com.ee5805.oracle.config.DatabaseConfig;
import com.ee5805.oracle.model.FortuneInterpretation;
import com.ee5805.oracle.model.Interest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Collectors;

public final class JdbcFortuneReadingSink implements FortuneReadingSink {
    private static final String INSERT = "INSERT INTO fortune_readings "
            + "(user_id, fortune_id, interest_codes, response_language, bazi_snapshot, interpretation, is_mock, created_at) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private final ConnectionProvider connections;

    public JdbcFortuneReadingSink() { this(DatabaseConfig::getConnection); }
    public JdbcFortuneReadingSink(ConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override public void save(FortuneReadingDraft draft) {
        Objects.requireNonNull(draft, "draft");
        try (Connection connection = connections.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setLong(1, draft.getUserId());
            statement.setInt(2, draft.getFortuneId());
            statement.setString(3, encodeInterests(draft));
            statement.setString(4, draft.getResponseLanguage().getCode());
            statement.setString(5, draft.getBaziSnapshot());
            statement.setString(6, encodeInterpretation(draft.getInterpretationSnapshot()));
            statement.setBoolean(7, draft.isMock());
            statement.setTimestamp(8, Timestamp.from(draft.getGeneratedAt()));
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Unexpected insert count");
            }
        } catch (SQLException exception) {
            throw new FortunePersistenceException("Fortune reading could not be saved.", exception);
        }
    }

    private static String encodeInterests(FortuneReadingDraft draft) {
        return draft.getInterests().stream().map(Interest::getCode).sorted().collect(Collectors.joining(","));
    }

    private static String encodeInterpretation(FortuneInterpretation value) {
        String details = value.getInterestInterpretations().entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().getCode()))
                .map(entry -> json(entry.getKey().getCode()) + ":" + json(entry.getValue()))
                .collect(Collectors.joining(","));
        return "{\"summary\":" + json(value.getSummary()) + ",\"interests\":{" + details
                + "},\"practicalAdvice\":" + json(value.getPracticalAdvice())
                + ",\"disclaimer\":" + json(value.getDisclaimer()) + "}";
    }

    private static String json(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\"' || c == '\\') out.append('\\').append(c);
            else if (c == '\n') out.append("\\n");
            else if (c == '\r') out.append("\\r");
            else if (c == '\t') out.append("\\t");
            else if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
            else out.append(c);
        }
        return out.append('\"').toString();
    }
}

package com.ee5805.oracle.dao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ee5805.oracle.application.FortuneReadingDraft;
import com.ee5805.oracle.model.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class JdbcFortuneReadingSinkTest {
    @Test void performsExactlyOneParameterizedInsert() throws Exception {
        Connection connection = mock(Connection.class); PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement); when(statement.executeUpdate()).thenReturn(1);
        Map<Interest,String> details = new EnumMap<>(Interest.class); details.put(Interest.CAREER, "steady");
        FortuneReadingDraft draft = new FortuneReadingDraft(7, 96, Set.of(Interest.CAREER), ResponseLanguage.EN,
                "甲子 乙丑 丙寅 丁卯", new FortuneInterpretation("summary", details, "advice", "disclaimer", ResponseLanguage.EN),
                true, LocalDate.of(2026, 7, 19), Instant.parse("2026-07-19T01:02:03Z"));
        new JdbcFortuneReadingSink(() -> connection).save(draft);
        verify(statement, times(1)).executeUpdate(); verify(statement).setLong(1, 7); verify(statement).setInt(2, 96);
        verify(statement).setString(3, "career"); verify(statement).setString(4, "en");
        verify(statement).setString(5, "甲子 乙丑 丙寅 丁卯"); verify(statement).setBoolean(7, true);
    }

    @Test void propagatesControlledFailure() throws Exception {
        Connection connection = mock(Connection.class); when(connection.prepareStatement(anyString())).thenThrow(new SQLException("secret SQL"));
        Map<Interest,String> details = Map.of(Interest.HEALTH, "detail");
        FortuneReadingDraft draft = new FortuneReadingDraft(1, 1, Set.of(Interest.HEALTH), ResponseLanguage.EN, "a b c d",
                new FortuneInterpretation("s", details, "a", "d", ResponseLanguage.EN), true, LocalDate.now(), Instant.now());
        FortunePersistenceException failure = assertThrows(FortunePersistenceException.class,
                () -> new JdbcFortuneReadingSink(() -> connection).save(draft));
        assertFalse(failure.getMessage().contains("secret SQL"));
    }
}

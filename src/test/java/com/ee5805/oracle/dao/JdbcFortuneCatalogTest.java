package com.ee5805.oracle.dao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ee5805.oracle.model.Fortune;
import java.sql.*;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class JdbcFortuneCatalogTest {
    @Test void mapsDatabaseFortuneAndChinesePoem() throws Exception {
        Connection connection = mock(Connection.class); PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet result = mock(ResultSet.class); when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(result); when(result.next()).thenReturn(true);
        when(result.getInt("fortune_id")).thenReturn(1); when(result.getString("fortune_category")).thenReturn("good");
        when(result.getString("poem")).thenReturn("中文签诗");
        Optional<Fortune> fortune = new JdbcFortuneCatalog(() -> connection).findById(1);
        assertTrue(fortune.isPresent()); assertEquals(Fortune.Level.GOOD, fortune.get().getLevel());
        assertEquals("中文签诗", fortune.get().getText()); verify(statement).setInt(1, 1);
    }

    @Test void returnsEmptyForMissingAndOutOfRangeIds() throws Exception {
        Connection connection = mock(Connection.class); PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet result = mock(ResultSet.class); when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(result); when(result.next()).thenReturn(false);
        JdbcFortuneCatalog catalog = new JdbcFortuneCatalog(() -> connection);
        assertTrue(catalog.findById(96).isEmpty()); assertTrue(catalog.findById(97).isEmpty());
    }

    @Test void obtainsAnIndependentConnectionForEveryQuery() {
        AtomicInteger calls = new AtomicInteger();
        JdbcFortuneCatalog catalog = new JdbcFortuneCatalog(() -> {
            calls.incrementAndGet(); Connection c = mock(Connection.class); PreparedStatement s = mock(PreparedStatement.class);
            ResultSet r = mock(ResultSet.class); when(c.prepareStatement(anyString())).thenReturn(s);
            when(s.executeQuery()).thenReturn(r); when(r.next()).thenReturn(false); return c;
        });
        catalog.findById(1); catalog.findById(2); assertEquals(2, calls.get());
    }
}

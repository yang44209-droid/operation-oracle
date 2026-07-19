package com.ee5805.oracle.integration;

import static org.junit.jupiter.api.Assertions.*;
import com.ee5805.oracle.application.FortuneReadingDraft;
import com.ee5805.oracle.dao.FortunePersistenceException;
import com.ee5805.oracle.dao.JdbcFortuneCatalog;
import com.ee5805.oracle.dao.JdbcFortuneReadingSink;
import com.ee5805.oracle.model.*;
import java.net.URI;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;

class JdbcFortuneAdaptersIntegrationTest {
    @Test void queriesAndPersistsThroughRealAdapters() throws Exception {
        Settings db = Settings.load();
        Assumptions.assumeTrue(db.configured(), "ORACLE_TEST_DB_* are required");
        assertEquals("operation_oracle_test", db.database());
        assertNotEquals("root", db.user.toLowerCase(Locale.ROOT));
        JdbcFortuneCatalog catalog = new JdbcFortuneCatalog(db::connect);
        assertEquals(1, catalog.findById(1).orElseThrow().getNumber());
        assertFalse(catalog.findById(1).orElseThrow().getText().isBlank());
        assertEquals(96, catalog.findById(96).orElseThrow().getNumber());
        assertTrue(catalog.findById(97).isEmpty());

        String username = "phase3_it_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        long userId = insertUser(db, username);
        try {
            Map<Interest,String> details = new EnumMap<>(Interest.class); details.put(Interest.WEALTH, "稳健前行");
            FortuneReadingDraft draft = new FortuneReadingDraft(userId, 1, Set.of(Interest.WEALTH), ResponseLanguage.ZH_CN,
                    "甲子 乙丑 丙寅 丁卯", new FortuneInterpretation("摘要", details, "建议", "声明", ResponseLanguage.ZH_CN),
                    true, LocalDate.of(2026, 7, 19), Instant.parse("2026-07-19T03:04:05Z"));
            new JdbcFortuneReadingSink(db::connect).save(draft);
            try (Connection c = db.connect(); PreparedStatement s = c.prepareStatement(
                    "SELECT fortune_id, interest_codes, response_language, bazi_snapshot, interpretation, is_mock FROM fortune_readings WHERE user_id=?")) {
                s.setLong(1, userId); try (ResultSet r = s.executeQuery()) { assertTrue(r.next());
                    assertEquals(1, r.getInt(1)); assertEquals("wealth", r.getString(2)); assertEquals("zh-CN", r.getString(3));
                    assertEquals("甲子 乙丑 丙寅 丁卯", r.getString(4)); assertTrue(r.getString(5).contains("稳健前行")); assertTrue(r.getBoolean(6)); }
            }
            FortuneReadingDraft invalid = new FortuneReadingDraft(Long.MAX_VALUE, 1, Set.of(Interest.WEALTH), ResponseLanguage.ZH_CN,
                    "甲子 乙丑 丙寅 丁卯", draft.getInterpretationSnapshot(), true, LocalDate.now(), Instant.now());
            assertThrows(FortunePersistenceException.class, () -> new JdbcFortuneReadingSink(db::connect).save(invalid));
        } finally { deleteOwnData(db, userId); }
    }

    private static long insertUser(Settings db, String username) throws SQLException {
        try (Connection c = db.connect(); PreparedStatement s = c.prepareStatement(
                "INSERT INTO users(username,password_hash,birth_place,birth_date,birth_time,birth_zone_id) VALUES(?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            s.setString(1, username); s.setString(2, "integration-only-hash"); s.setString(3, "Test");
            s.setDate(4, java.sql.Date.valueOf("2000-01-02")); s.setTime(5, Time.valueOf("03:04:05")); s.setString(6, "Asia/Shanghai"); s.executeUpdate();
            try (ResultSet keys = s.getGeneratedKeys()) { assertTrue(keys.next()); return keys.getLong(1); }
        }
    }
    private static void deleteOwnData(Settings db, long userId) throws SQLException {
        try (Connection c = db.connect()) {
            try (PreparedStatement s = c.prepareStatement("DELETE FROM fortune_readings WHERE user_id=?")) { s.setLong(1,userId); s.executeUpdate(); }
            try (PreparedStatement s = c.prepareStatement("DELETE FROM users WHERE user_id=?")) { s.setLong(1,userId); s.executeUpdate(); }
        }
    }
    private static final class Settings {
        final String url,user,password; Settings(String u,String n,String p){url=u;user=n;password=p;}
        static Settings load(){return new Settings(System.getenv("ORACLE_TEST_DB_URL"),System.getenv("ORACLE_TEST_DB_USER"),System.getenv("ORACLE_TEST_DB_PASSWORD"));}
        boolean configured(){return url!=null&&!url.isBlank()&&user!=null&&!user.isBlank()&&password!=null&&!password.isBlank();}
        Connection connect() throws SQLException{return DriverManager.getConnection(url,user,password);}
        String database(){try{return URI.create(url.substring(5)).getPath().substring(1);}catch(Exception e){return "";}}
    }
}

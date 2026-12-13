package server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * DB settings for the @Tag("db") tests. Read from the environment so no password is committed:
 * DB_URL (default jdbc:mysql://localhost:3306/crisissync_proto), DB_USER (root), DB_PASSWORD (root).
 */
public final class TestDb {

    private TestDb() {
    }

    public static DBConnector connector() {
        return new DBConnector(
                env("DB_URL", "jdbc:mysql://localhost:3306/crisissync_proto"),
                env("DB_USER", "root"),
                env("DB_PASSWORD", "root"));
    }

    /** The statement of database/reset_race_demo.sql. */
    public static void resetItem101(DBConnector db) throws SQLException {
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE Equipment SET status = 'Available', current_station_id = 1, "
                     + "last_status_update = NOW(), version = 1 WHERE equipment_id = 101")) {
            ps.executeUpdate();
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}

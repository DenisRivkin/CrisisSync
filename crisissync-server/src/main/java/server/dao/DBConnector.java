package server.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Holds the MySQL connection details typed on the Server Monitor (ADR-0004) and opens JDBC connections.
 * Only the server has these details; clients never talk to MySQL.
 * Not a Singleton: ServerMonitorController creates one per Start.
 */
public class DBConnector {

    private final String url;
    private final String user;
    private final String password;

    public DBConnector(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public String getUrl() {
        return url;
    }

    /** Opens a new JDBC connection; the caller closes it (try-with-resources). Auto-commit stays ON. */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}

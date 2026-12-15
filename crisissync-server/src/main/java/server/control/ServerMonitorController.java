package server.control;

import common.entity.AuditLogEntry;
import common.entity.ConnectedClientInfo;
import common.entity.ConnectionStatus;
import ocsf.server.ConnectionToClient;
import server.dao.DBConnector;

import java.io.IOException;
import java.net.InetAddress;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Starts / stops the server and keeps the Server Monitor up to date (class diagram, server.control).
 * Called from the JavaFX thread (Start / Stop) AND from OCSF client threads (connect / disconnect / log),
 * so the methods that touch {@code clients} are synchronized. This is NOT the race-condition mechanism:
 * equipment updates are arbitrated by MySQL only.
 * <p>
 * The server reference has its own lock ({@code lifecycle}): stopServer() must not hold the monitor lock
 * while OCSF closes the clients, because OCSF calls markClientDisconnected() while holding the server lock.
 */
public class ServerMonitorController {

    private final MonitorView view;
    private final List<ConnectedClientInfo> clients = new ArrayList<>();
    private final Object lifecycle = new Object();
    private CrisisSyncServer server;

    public ServerMonitorController(MonitorView view) {
        this.view = view;
    }

    /**
     * Start (ADR-0004). Blocking: the screen calls it from a background thread.
     * The DB is tested first, so a wrong password fails here and not on the first client request.
     * A closed OCSF server is never reused: every Start creates a NEW CrisisSyncServer.
     */
    public void startServer(int port, String dbUrl, String dbUser, String dbPassword) throws SQLException, IOException {
        synchronized (lifecycle) {
            if (server != null) {
                throw new IllegalStateException("The server is already running");
            }
            DBConnector db = new DBConnector(dbUrl, dbUser, dbPassword);
            try (Connection ignored = db.getConnection()) {
                // fail fast: wrong URL / user / password -> SQLException to the screen
            }
            CrisisSyncServer newServer = new CrisisSyncServer(port, db, this);
            newServer.listen();                      // port in use -> IOException
            server = newServer;
        }
        logSystem("Server listening on port " + port + " (DB " + dbUrl + ")");
    }

    /** Stop. Closes every client connection too. Safe to call twice (window close + Stop button). */
    public void stopServer() {
        CrisisSyncServer toClose;
        synchronized (lifecycle) {
            toClose = server;
            server = null;
        }
        if (toClose == null) {
            return;
        }
        try {
            toClose.shutdown();
        } catch (IOException ignored) {
            // the port is released anyway
        }
        logSystem("Server stopped");
    }

    public boolean isRunning() {
        synchronized (lifecycle) {
            return server != null;
        }
    }

    /**
     * A client connected (CrisisSyncServer.onClientConnected). Runs on that client's thread, so it stays fast.
     * ADR-0008: a DISCONNECTED row with the same IP is reused. ADR-0002: the host name is resolved on another thread.
     */
    public void registerClient(String clientId, ConnectionToClient client) {
        InetAddress address = client.getInetAddress();          // read NOW, while the socket is open
        String ip = address != null ? address.getHostAddress() : "?";
        ConnectedClientInfo row;
        synchronized (this) {
            row = findDisconnectedByIp(ip);
            if (row != null) {
                row.setClientId(clientId);
                row.setStatus(ConnectionStatus.CONNECTED);
                row.setLastChange(LocalDateTime.now());
            } else {
                row = new ConnectedClientInfo(clientId, ip);
                clients.add(row);
            }
        }
        publishClients();
        logSystem(clientId + " connected from " + ip);

        if (address != null) {
            final ConnectedClientInfo target = row;
            Thread.ofVirtual().name("dns-" + clientId).start(() -> {
                String host = address.getHostName();            // reverse DNS: may take seconds on a lab LAN
                synchronized (ServerMonitorController.this) {
                    target.setHostName(host);
                }
                publishClients();
            });
        }
    }

    /** A client disconnected: clean disconnect, killed window or lost network. */
    public void markClientDisconnected(String clientId, String reason) {
        boolean found = false;
        synchronized (this) {
            for (ConnectedClientInfo row : clients) {
                if (row.getClientId().equals(clientId) && row.getStatus() == ConnectionStatus.CONNECTED) {
                    row.setStatus(ConnectionStatus.DISCONNECTED);
                    row.setLastChange(LocalDateTime.now());
                    found = true;
                }
            }
        }
        if (found) {
            publishClients();
        }
        logSystem(clientId + " disconnected: " + reason);
    }

    /** One audit line per request (called by EquipmentController). */
    public void logEvent(AuditLogEntry entry) {
        view.appendLogLine(entry.toLogLine());
    }

    private ConnectedClientInfo findDisconnectedByIp(String ip) {
        for (ConnectedClientInfo row : clients) {
            if (row.getIpAddress().equals(ip) && row.getStatus() == ConnectionStatus.DISCONNECTED) {
                return row;
            }
        }
        return null;
    }

    /** A server event line (also used by CrisisSyncServer). */
    void logSystem(String message) {
        view.appendLogLine(AuditLogEntry.TIME_FORMAT.format(LocalDateTime.now()) + "  SERVER    " + message);
    }

    /** Hands the screen a snapshot (copies), never the live list. */
    private void publishClients() {
        List<ConnectedClientInfo> snapshot = new ArrayList<>();
        synchronized (this) {
            for (ConnectedClientInfo row : clients) {
                snapshot.add(row.copy());
            }
        }
        view.displayClients(snapshot);
    }
}

package server.control;

import common.protocol.RequestType;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import il.ac.braude.ocsfplus.server.EnhancedServer;
import ocsf.server.ConnectionToClient;
import server.dao.DBConnector;
import server.dao.EquipmentDAO;

import java.io.IOException;

/**
 * The OCSF+ server (class diagram, server.control): EnhancedServer of braude-ocsf-plus 2.0.0 (not modified).
 * One instance per Start: ServerMonitorController creates it in startServer(...) and closes it in stopServer().
 */
public class CrisisSyncServer extends EnhancedServer {

    private static final long RESTART_PAUSE_MS = 100;

    private final ServerMonitorController monitor;
    private final EquipmentController equipmentController;

    /** Guards {@code shutDown}, so the listener is never restarted while the server is being stopped. */
    private final Object listenerLock = new Object();
    private boolean shutDown;
    /** Why the listener stopped by itself; null after a normal stop. */
    private volatile Throwable listenerFailure;

    public CrisisSyncServer(int port, DBConnector db, ServerMonitorController monitor) {
        super(port);
        this.monitor = monitor;
        this.equipmentController = new EquipmentController(new EquipmentDAO(db), db, this, monitor);
        registerHandlers();
    }

    /** Command dispatcher: each RequestType mapped to its handler (no switch-case). */
    private void registerHandlers() {
        registerHandler(RequestType.LOAD_EQUIPMENT, equipmentController::getEquipment);
        registerHandler(RequestType.UPDATE_EQUIPMENT, equipmentController::updateEquipment);
    }

    /** Runs on the client's own thread before its first request: kept fast (DNS lookup is async in the monitor). */
    @Override
    protected void onClientConnected(String clientId, ConnectionToClient client) {
        monitor.registerClient(clientId, client);
    }

    /** Called for a clean disconnect AND for clientException (pulled cable / killed window). */
    @Override
    protected void onClientDisconnected(String clientId, ConnectionToClient client, String reason) {
        monitor.markClientDisconnected(clientId, reason);
    }

    /** Stops the server for good. Use this instead of close(), which is final in OCSF. */
    void shutdown() throws IOException {
        synchronized (listenerLock) {
            shutDown = true;
        }
        close();
    }

    /** OCSF ends its listener thread after ANY failed connection, e.g. a port probe that sends no data. */
    @Override
    protected void listeningException(Throwable exception) {
        listenerFailure = exception;
    }

    /** Last call of the listener thread: after a failure, listen again on the same open port. */
    @Override
    protected void serverStopped() {
        Throwable failure = listenerFailure;
        listenerFailure = null;
        if (failure == null) {
            return;                                 // normal stop
        }
        try {
            Thread.sleep(RESTART_PAUSE_MS);         // no busy loop if the failure repeats
            synchronized (listenerLock) {
                if (shutDown) {
                    return;
                }
                listen();
            }
            monitor.logSystem("A connection failed before the handshake (" + failure
                    + "); still accepting clients");
        } catch (IOException e) {
            monitor.logSystem("The server stopped accepting clients: " + e + ". Press Stop, then Start");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Live synchronization: the push goes to EVERY connected client (OCSF sendToAllClients). */
    public void broadcast(MessageEnvelope event) {
        sendToAllClients(event);
    }
}

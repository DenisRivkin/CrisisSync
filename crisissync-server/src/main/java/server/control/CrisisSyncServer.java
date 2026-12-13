package server.control;

import common.protocol.RequestType;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import il.ac.braude.ocsfplus.server.EnhancedServer;
import ocsf.server.ConnectionToClient;
import server.dao.DBConnector;
import server.dao.EquipmentDAO;

/**
 * The OCSF+ server (class diagram, server.control): EnhancedServer of braude-ocsf-plus 2.0.0 (not modified).
 * One instance per Start: ServerMonitorController creates it in startServer(...) and closes it in stopServer().
 */
public class CrisisSyncServer extends EnhancedServer {

    private final ServerMonitorController monitor;
    private final EquipmentController equipmentController;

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

    /** Live synchronization: the push goes to EVERY connected client (OCSF sendToAllClients). */
    public void broadcast(MessageEnvelope event) {
        sendToAllClients(event);
    }
}

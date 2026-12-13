package server.control;

import common.entity.AuditAction;
import common.entity.AuditLogEntry;
import common.entity.AuditOutcome;
import common.entity.Equipment;
import common.entity.EquipmentType;
import common.protocol.BroadcastType;
import common.protocol.EquipmentUpdateRequest;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import ocsf.server.ConnectionToClient;
import server.dao.DBConnector;
import server.dao.EquipmentDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Business rules for equipment requests (class diagram, server.control).
 * Registered in CrisisSyncServer.registerHandlers(): LOAD_EQUIPMENT -> getEquipment, UPDATE_EQUIPMENT -> updateEquipment.
 * Every request runs on that client's own OCSF thread, concurrently with other clients. Do NOT add synchronized.
 */
public class EquipmentController extends RequestController {

    private final EquipmentDAO equipmentDao;
    private final DBConnector db;
    private final CrisisSyncServer server;
    private final ServerMonitorController monitor;

    public EquipmentController(EquipmentDAO equipmentDao, DBConnector db,
                               CrisisSyncServer server, ServerMonitorController monitor) {
        this.equipmentDao = equipmentDao;
        this.db = db;
        this.server = server;
        this.monitor = monitor;
    }

    /** LOAD_EQUIPMENT (defense step 2): READ, one "Read" log line with the SELECT, and the list back. */
    public MessageEnvelope getEquipment(MessageEnvelope request, ConnectionToClient client) {
        EquipmentType filter = request.payloadAs(EquipmentType.class);   // null = all types
        String sql = filter == null ? EquipmentDAO.SELECT_ALL_SQL : EquipmentDAO.SELECT_BY_TYPE_SQL;
        try {
            List<Equipment> items = equipmentDao.findAll(filter);
            monitor.logEvent(new AuditLogEntry(clientIdOf(client), ipOf(client), AuditAction.Load, 0,
                    "filter=" + (filter == null ? "all" : filter),
                    items.size() + (items.size() == 1 ? " row [" : " rows [") + sql + "]",
                    AuditOutcome.Read));
            return MessageEnvelope.ok(request, new ArrayList<>(items));
        } catch (SQLException e) {
            return MessageEnvelope.error(request, "Database error: " + e.getMessage());
        }
    }

    /**
     * UPDATE_EQUIPMENT (defense steps 3 and 4). The decision is ONLY "rows == 1" from the atomic UPDATE:
     * versions are never compared in Java (that would re-open the race).
     */
    public MessageEnvelope updateEquipment(MessageEnvelope request, ConnectionToClient client) {
        EquipmentUpdateRequest req = request.payloadAs(EquipmentUpdateRequest.class);
        if (req == null || req.getNewStatus() == null) {
            return MessageEnvelope.badRequest(request, "Choose a new status");
        }
        if (req.getNewStationId() < 1) {
            return MessageEnvelope.badRequest(request, "Station ID must be a whole number of at least 1");
        }
        int id = req.getEquipmentId();
        String sql = EquipmentDAO.sqlFor(req.getNewStatus());

        try (Connection conn = db.getConnection()) {
            Equipment before = equipmentDao.findById(conn, id);       // for the log line only
            if (before == null) {
                return MessageEnvelope.notFound(request, "Equipment " + id + " does not exist");
            }
            int rows = equipmentDao.updateOptimistic(conn, id, req.getNewStatus(),
                    req.getNewStationId(), req.getExpectedVersion());
            Equipment current = equipmentDao.findById(conn, id);
            if (current == null) {
                return MessageEnvelope.notFound(request, "Equipment " + id + " was deleted");
            }

            if (rows == 1) {
                monitor.logEvent(new AuditLogEntry(clientIdOf(client), ipOf(client), AuditAction.Update, id,
                        stateOf(before), stateOf(current) + " [" + sql + " -> 1 row]", AuditOutcome.LockWon));
                server.broadcast(MessageEnvelope.push(BroadcastType.EQUIPMENT_UPDATED, current));
                return MessageEnvelope.ok(request, current);
            }

            monitor.logEvent(new AuditLogEntry(clientIdOf(client), ipOf(client), AuditAction.Update, id,
                    "client saw v" + req.getExpectedVersion(),
                    "kept " + stateOf(current) + " [" + sql + " -> 0 rows]", AuditOutcome.BlockedByConflict));
            return MessageEnvelope.conflict(request, conflictMessage(req, current));
        } catch (SQLException e) {
            return MessageEnvelope.error(request, "Database error: " + e.getMessage());
        }
    }

    private static String conflictMessage(EquipmentUpdateRequest req, Equipment current) {
        if (current.getVersion() == req.getExpectedVersion()) {
            // same version, but the reserve guard (status = 'Available') failed
            return "Equipment " + current.getResourceId() + " cannot be reserved: it is "
                    + current.getStatus().dbLabel() + " at station " + current.getCurrentStationId() + ".";
        }
        return "Equipment " + current.getResourceId() + " was already changed by another station: now "
                + current.getStatus().dbLabel() + " at station " + current.getCurrentStationId()
                + " (you saw version " + req.getExpectedVersion() + ", current version " + current.getVersion() + ").";
    }

    /** OCSF+ stores the client ID (e.g. CLIENT-2) in the connection info under "clientId". */
    private static String clientIdOf(ConnectionToClient client) {
        Object id = client.getInfo("clientId");
        return id != null ? id.toString() : "UNKNOWN";
    }

    private static String ipOf(ConnectionToClient client) {
        return client.getInetAddress() != null ? client.getInetAddress().getHostAddress() : "?";
    }

    /** Short state text for log lines, e.g. "Available st.1 v1". */
    private static String stateOf(Equipment e) {
        return e.getStatus().dbLabel() + " st." + e.getCurrentStationId() + " v" + e.getVersion();
    }
}

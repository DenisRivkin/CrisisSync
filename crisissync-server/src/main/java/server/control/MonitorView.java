package server.control;

import common.entity.ConnectedClientInfo;

import java.util.List;

/**
 * Observer of ServerMonitorController (class diagram, server.control; Observer pattern note).
 * It lives in server.control so that control never imports server.boundary (acyclic packages).
 * server.control does NOT depend on JavaFX: every implementation must hand the call to the
 * JavaFX thread itself (Platform.runLater), because these methods are called from OCSF threads.
 */
public abstract class MonitorView {

    /** Replace the whole connected-clients table with this snapshot. */
    public abstract void displayClients(List<ConnectedClientInfo> clients);

    /** Append one audit / concurrency log line (AuditLogEntry.toLogLine()). */
    public abstract void appendLogLine(String line);
}

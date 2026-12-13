package common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * One line of the server's Audit &amp; Concurrency log (class diagram, common.entity).
 * Kept in memory only in the prototype (no AuditLogDAO, no table; CONTEXT.md "Audit log line").
 */
public class AuditLogEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final LocalDateTime timestamp;
    /** OCSF+ client ID, e.g. CLIENT-2. */
    private final String actorId;
    private final String clientAddress;
    private final AuditAction action;
    private final int entityId;
    /** Before the request, e.g. "Available st.1 v1"; or the filter of a READ. */
    private final String previousState;
    /** After the request, plus the SQL and its row count, e.g. "Reserved st.2 v2 [UPDATE ... -> 1 row]". */
    private final String newState;
    private final AuditOutcome outcome;

    public AuditLogEntry(String actorId, String clientAddress, AuditAction action, int entityId,
                         String previousState, String newState, AuditOutcome outcome) {
        this.timestamp = LocalDateTime.now();
        this.actorId = actorId;
        this.clientAddress = clientAddress;
        this.action = action;
        this.entityId = entityId;
        this.previousState = previousState;
        this.newState = newState;
        this.outcome = outcome;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public String getActorId() { return actorId; }
    public String getClientAddress() { return clientAddress; }
    public AuditAction getAction() { return action; }
    public int getEntityId() { return entityId; }
    public String getPreviousState() { return previousState; }
    public String getNewState() { return newState; }
    public AuditOutcome getOutcome() { return outcome; }

    /**
     * One readable line for the Server Monitor ListView:
     * time  actorId  clientAddress  action  outcome  #entityId  previousState -> newState.
     * The outcome name always appears: ServerMonitorScreen colors the line by it.
     */
    public String toLogLine() {
        String target = entityId > 0 ? "#" + entityId : "-";
        return String.format("%s  %-9s %-15s %-7s %-17s %-5s %s -> %s",
                TIME_FORMAT.format(timestamp), actorId, clientAddress, action, outcome, target,
                previousState, newState);
    }
}

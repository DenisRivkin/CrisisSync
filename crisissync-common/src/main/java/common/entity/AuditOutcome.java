package common.entity;

/**
 * Outcome recorded in an {@link AuditLogEntry}.
 * Prototype: {@code Read} (SELECT, blue), {@code LockWon} (UPDATE changed 1 row, green),
 * {@code BlockedByConflict} (UPDATE changed 0 rows, red). {@code Updated} and {@code Rejected} are not used.
 */
public enum AuditOutcome {
    Read,
    Updated,
    LockWon,
    BlockedByConflict,
    Rejected
}

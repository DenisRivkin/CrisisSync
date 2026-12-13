package common.entity;

/** Action recorded in an {@link AuditLogEntry}. The prototype uses only {@code Load} and {@code Update}. */
public enum AuditAction {
    Reserve,
    Release,
    Complete,
    Cancel,
    Unblock,
    Update,
    Generate,
    Load,
    Login
}

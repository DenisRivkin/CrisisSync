package common.protocol;

/**
 * Actions a client can request (class diagram, common.protocol).
 * The prototype registers handlers ONLY for LOAD_EQUIPMENT and UPDATE_EQUIPMENT; the others belong to Assignment 3.
 */
public enum RequestType {
    LOGIN,
    LOGOUT,
    LOAD_INCIDENTS,
    OPEN_INCIDENT,
    ADD_TASK,
    CHANGE_PREDECESSORS,
    LOAD_RESOURCES,
    LOAD_EQUIPMENT,       // payload: EquipmentType, or null for all types
    UPDATE_EQUIPMENT,     // payload: EquipmentUpdateRequest
    RESERVE_PACKAGE,
    AUTO_ALLOCATE,
    CANCEL_TASK,
    COMPLETE_TASK,
    LIST_SLA_MONTHS,
    GET_SLA_REPORT,
    GENERATE_SLA_REPORT
}

package common.protocol;

/** Push actions sent by the server (class diagram, common.protocol). The prototype uses only EQUIPMENT_UPDATED. */
public enum BroadcastType {
    EQUIPMENT_UPDATED,    // payload: the single updated Equipment (ADR-0003)
    INCIDENT_UPDATED,
    SLA_GENERATION_FAILED
}

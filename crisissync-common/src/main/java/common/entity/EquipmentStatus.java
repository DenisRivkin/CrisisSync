package common.entity;

/**
 * Domain status of an equipment item (class diagram, common.entity).
 * The prototype DB and the screens use the labels mandated by the assignment, mapped one-to-one
 * (ARCHITECTURE.md 8.5, CONTEXT.md "Equipment status").
 */
public enum EquipmentStatus {
    Available("Available"),
    ReservedForTask("Reserved"),
    FaultyInMaintenance("OutOfService");

    private final String dbLabel;

    EquipmentStatus(String dbLabel) {
        this.dbLabel = dbLabel;
    }

    /** @return the label stored in the {@code status} column and shown in ComboBox / TableView cells. */
    public String dbLabel() {
        return dbLabel;
    }
}

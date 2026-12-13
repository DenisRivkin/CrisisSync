package common.entity;

import java.time.LocalDateTime;

/**
 * One row of the MySQL {@code Equipment} table (class diagram, common.entity).
 * {@code currentStationId} realizes the association {@code Resource -- Station : is stationed at}.
 * Immutable: an update creates a new object read back from the DB.
 */
public class Equipment extends Resource {
    private static final long serialVersionUID = 1L;

    private final EquipmentType equipmentType;
    private final EquipmentStatus status;
    private final int currentStationId;
    private final int engineHours;
    private final LocalDateTime lastStatusUpdate;

    public Equipment(int equipmentId, EquipmentType equipmentType, EquipmentStatus status,
                     int currentStationId, int engineHours, LocalDateTime lastStatusUpdate, int version) {
        super(equipmentId, version);
        this.equipmentType = equipmentType;
        this.status = status;
        this.currentStationId = currentStationId;
        this.engineHours = engineHours;
        this.lastStatusUpdate = lastStatusUpdate;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }

    public EquipmentStatus getStatus() {
        return status;
    }

    public int getCurrentStationId() {
        return currentStationId;
    }

    public int getEngineHours() {
        return engineHours;
    }

    public LocalDateTime getLastStatusUpdate() {
        return lastStatusUpdate;
    }

    @Override
    public boolean isAvailable() {
        return status == EquipmentStatus.Available;
    }

    /** For equipment the operating hours are the engine hours. */
    @Override
    public int getOperatingHours() {
        return engineHours;
    }

    @Override
    public String toString() {
        return "Equipment#" + getResourceId() + " " + equipmentType + " " + status.dbLabel()
                + " st." + currentStationId + " v" + getVersion();
    }
}

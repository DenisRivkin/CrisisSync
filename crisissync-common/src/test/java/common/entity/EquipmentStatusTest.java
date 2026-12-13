package common.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Smoke test: proves JUnit runs in the default build (mvn clean package). */
class EquipmentStatusTest {

    @Test
    void dbLabelsMatchTheAssignmentVocabulary() {
        assertEquals("Available", EquipmentStatus.Available.dbLabel());
        assertEquals("Reserved", EquipmentStatus.ReservedForTask.dbLabel());
        assertEquals("OutOfService", EquipmentStatus.FaultyInMaintenance.dbLabel());
    }
}

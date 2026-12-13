package server.dao;

import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Race-condition test against a REAL MySQL (needs database/crisissync_proto.sql).
 * Runs only with: mvn verify -Pdb-tests
 */
@Tag("db")
class EquipmentDAORaceTest {

    private static final int ROUNDS = 20;

    private DBConnector db;
    private EquipmentDAO dao;

    @BeforeEach
    void setUp() throws Exception {
        db = TestDb.connector();
        dao = new EquipmentDAO(db);
        TestDb.resetItem101(db);
    }

    @AfterEach
    void tearDown() throws Exception {
        TestDb.resetItem101(db);
    }

    @Test
    void exactlyOneOfThreeConcurrentReservationsWins() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            for (int round = 1; round <= ROUNDS; round++) {
                TestDb.resetItem101(db);
                CountDownLatch go = new CountDownLatch(1);
                List<Future<Integer>> results = new ArrayList<>();
                for (int station = 2; station <= 4; station++) {
                    final int st = station;
                    results.add(pool.submit(() -> {
                        try (Connection conn = db.getConnection()) {       // each thread its own connection
                            go.await();
                            return dao.updateOptimistic(conn, 101, EquipmentStatus.ReservedForTask, st, 1);
                        }
                    }));
                }
                go.countDown();

                int winners = 0;
                int losers = 0;
                for (Future<Integer> f : results) {
                    int rows = f.get(10, TimeUnit.SECONDS);
                    if (rows == 1) {
                        winners++;
                    } else if (rows == 0) {
                        losers++;
                    }
                }
                assertEquals(1, winners, "round " + round + ": exactly one reservation must win");
                assertEquals(2, losers, "round " + round + ": the two others must change 0 rows");

                try (Connection conn = db.getConnection()) {
                    Equipment after = dao.findById(conn, 101);
                    assertEquals(EquipmentStatus.ReservedForTask, after.getStatus());
                    assertEquals(2, after.getVersion(), "version is raised exactly once");
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void reservingAnItemThatIsNotAvailableChangesNothing() throws Exception {
        try (Connection conn = db.getConnection()) {
            assertEquals(1, dao.updateOptimistic(conn, 101, EquipmentStatus.FaultyInMaintenance, 1, 1));
            // version 2 is current, but the item is OutOfService: the reserve guard must refuse it
            assertEquals(0, dao.updateOptimistic(conn, 101, EquipmentStatus.ReservedForTask, 2, 2));
            assertEquals(EquipmentStatus.FaultyInMaintenance, dao.findById(conn, 101).getStatus());
        }
    }

    @Test
    void readMapsTheSeedRows() throws Exception {
        List<Equipment> all = dao.findAll(null);
        assertEquals(5, all.size());
        assertEquals(101, all.get(0).getResourceId());

        List<Equipment> trucks = dao.findAll(EquipmentType.FireTruck);
        assertEquals(1, trucks.size());
        assertEquals(102, trucks.get(0).getResourceId());
        assertNotNull(trucks.get(0).getLastStatusUpdate());
        assertFalse(dao.findAll(EquipmentType.Bulldozer).get(0).isAvailable());

        try (Connection conn = db.getConnection()) {
            assertNull(dao.findById(conn, 999));
        }
    }
}

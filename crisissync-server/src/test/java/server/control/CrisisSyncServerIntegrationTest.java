package server.control;

import common.entity.ConnectedClientInfo;
import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.protocol.BroadcastType;
import common.protocol.EquipmentUpdateRequest;
import common.protocol.RequestType;
import il.ac.braude.ocsfplus.client.EnhancedClient;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import il.ac.braude.ocsfplus.protocol.ResponseStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import server.dao.DBConnector;
import server.dao.TestDb;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end test: real CrisisSyncServer + MySQL + 3 OCSF+ clients in code.
 * Runs only with: mvn verify -Pdb-tests
 */
@Tag("db")
class CrisisSyncServerIntegrationTest {

    private static final int PORT = 5599;

    private DBConnector db;
    private ServerMonitorController monitor;
    private final List<String> logLines = new CopyOnWriteArrayList<>();
    private final List<EnhancedClient> clients = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        db = TestDb.connector();
        TestDb.resetItem101(db);
        monitor = new ServerMonitorController(new MonitorView() {
            @Override
            public void displayClients(List<ConnectedClientInfo> rows) {
            }

            @Override
            public void appendLogLine(String line) {
                logLines.add(line);
            }
        });
        monitor.startServer(PORT, TestDb.connector().getUrl(), envOr("DB_USER", "root"), envOr("DB_PASSWORD", "root"));
    }

    @AfterEach
    void tearDown() throws Exception {
        for (EnhancedClient c : clients) {
            c.disconnect();
        }
        monitor.stopServer();
        TestDb.resetItem101(db);
    }

    @Test
    void oneWinnerTwoConflictsAndEveryClientGetsThePush() throws Exception {
        CountDownLatch pushes = new CountDownLatch(3);
        List<AtomicInteger> pushCounts = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            EnhancedClient c = new EnhancedClient("localhost", PORT);
            AtomicInteger count = new AtomicInteger();
            c.onPush(BroadcastType.EQUIPMENT_UPDATED, e -> {
                count.incrementAndGet();
                pushes.countDown();
            });
            c.connect();
            clients.add(c);
            pushCounts.add(count);
        }

        // all three stations saw version 1 and press Update together
        CountDownLatch go = new CountDownLatch(1);
        List<CompletableFuture<MessageEnvelope>> answers = new ArrayList<>();
        List<Thread> senders = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            CompletableFuture<MessageEnvelope> answer = new CompletableFuture<>();
            answers.add(answer);
            EnhancedClient c = clients.get(i);
            int station = i + 2;
            Thread t = new Thread(() -> {
                try {
                    go.await();
                    c.sendRequest(RequestType.UPDATE_EQUIPMENT,
                                    new EquipmentUpdateRequest(101, EquipmentStatus.ReservedForTask, station, 1))
                            .whenComplete((r, err) -> {
                                if (err != null) {
                                    answer.completeExceptionally(err);
                                } else {
                                    answer.complete(r);
                                }
                            });
                } catch (InterruptedException e) {
                    answer.completeExceptionally(e);
                }
            });
            t.start();
            senders.add(t);
        }
        go.countDown();

        int ok = 0;
        int conflict = 0;
        for (CompletableFuture<MessageEnvelope> a : answers) {
            MessageEnvelope r = a.get(10, TimeUnit.SECONDS);
            if (r.getStatus() == ResponseStatus.OK) {
                ok++;
                assertEquals(2, r.payloadAs(Equipment.class).getVersion());
            } else if (r.getStatus() == ResponseStatus.CONFLICT) {
                conflict++;
                assertTrue(r.getErrorMessage().contains("101"), r.getErrorMessage());
            }
        }
        assertEquals(1, ok, "exactly one station wins");
        assertEquals(2, conflict, "the two others get CONFLICT");

        assertTrue(pushes.await(10, TimeUnit.SECONDS), "every client receives the push");
        Thread.sleep(300);                                   // no second push may arrive
        for (AtomicInteger count : pushCounts) {
            assertEquals(1, count.get(), "one push per client for one successful update");
        }

        assertEquals(1, logLines.stream().filter(l -> l.contains(" LockWon ")).count());
        assertEquals(2, logLines.stream().filter(l -> l.contains(" BlockedByConflict ")).count());
    }

    @Test
    void loadReturnsTheRowsAndBadInputIsRejected() throws Exception {
        EnhancedClient c = new EnhancedClient("localhost", PORT);
        c.connect();
        clients.add(c);

        MessageEnvelope all = c.sendRequestSync(RequestType.LOAD_EQUIPMENT, null, 10);
        assertEquals(ResponseStatus.OK, all.getStatus());
        assertEquals(5, ((List<?>) all.getPayload()).size());

        MessageEnvelope bad = c.sendRequestSync(RequestType.UPDATE_EQUIPMENT,
                new EquipmentUpdateRequest(101, EquipmentStatus.Available, 0, 1), 10);
        assertEquals(ResponseStatus.BAD_REQUEST, bad.getStatus());

        MessageEnvelope missing = c.sendRequestSync(RequestType.UPDATE_EQUIPMENT,
                new EquipmentUpdateRequest(999, EquipmentStatus.Available, 1, 1), 10);
        assertEquals(ResponseStatus.NOT_FOUND, missing.getStatus());

        assertTrue(logLines.stream().anyMatch(l -> l.contains(" Read ")), "the READ is logged");
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }
}

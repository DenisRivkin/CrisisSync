package server.control;

import common.entity.ConnectedClientInfo;
import il.ac.braude.ocsfplus.client.EnhancedClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import server.dao.DBConnector;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A connection that fails before the OCSF handshake (a port probe, a browser) must not stop the server
 * from accepting real clients. No MySQL needed: no request is sent.
 */
class CrisisSyncServerRecoveryTest {

    private static final Duration LIMIT = Duration.ofSeconds(5);

    private final List<String> logLines = new CopyOnWriteArrayList<>();
    private int port;
    private CrisisSyncServer server;

    @BeforeEach
    void setUp() throws IOException {
        try (ServerSocket free = new ServerSocket(0)) {
            port = free.getLocalPort();
        }
        ServerMonitorController monitor = new ServerMonitorController(new MonitorView() {
            @Override
            public void displayClients(List<ConnectedClientInfo> rows) {
            }

            @Override
            public void appendLogLine(String line) {
                logLines.add(line);
            }
        });
        server = new CrisisSyncServer(port, new DBConnector("jdbc:mysql://unused", "", ""), monitor);
        server.listen();
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void acceptsClientsAfterPortProbes() {
        for (int i = 0; i < 3; i++) {
            assertTimeoutPreemptively(LIMIT, () -> {
                new Socket("localhost", port).close();          // what Test-NetConnection does
                connectAndDisconnect();
            });
        }
        assertTrue(logLines.stream().anyMatch(l -> l.contains("still accepting clients")), logLines.toString());
    }

    @Test
    void acceptsClientsAfterNonOcsfData() {
        assertTimeoutPreemptively(LIMIT, () -> {
            try (Socket browser = new Socket("localhost", port)) {
                browser.getOutputStream().write("GET / HTTP/1.1\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
                browser.getOutputStream().flush();
                connectAndDisconnect();
            }
        });
    }

    @Test
    void shutdownReleasesThePortAndDoesNotRestart() throws Exception {
        new Socket("localhost", port).close();
        server.shutdown();
        Thread.sleep(1000);                                     // longer than the recovery pause
        assertFalse(server.isListening());
        new ServerSocket(port).close();                         // throws BindException if still held
    }

    private void connectAndDisconnect() throws IOException {
        EnhancedClient client = new EnhancedClient("localhost", port);
        client.connect();
        client.disconnect();
    }
}

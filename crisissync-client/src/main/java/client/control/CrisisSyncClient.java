package client.control;

import common.protocol.BroadcastType;
import il.ac.braude.ocsfplus.client.EnhancedClient;
import javafx.application.Platform;

/**
 * The OCSF+ client (class diagram, client.control): EnhancedClient of braude-ocsf-plus 2.0.0 (not modified).
 * Host and port come from the connection screen: localhost is never hard-coded.
 */
public class CrisisSyncClient extends EnhancedClient {

    public CrisisSyncClient(String host, int port) {
        super(host, port);
    }

    /**
     * Subscribes a controller to a push action. Pushes arrive on the OCSF reader thread,
     * so the controller is called on the JavaFX thread.
     */
    public void subscribe(BroadcastType action, ClientController controller) {
        onPush(action, event -> Platform.runLater(() -> controller.onBroadcast(event)));
    }
}

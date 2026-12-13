package client.control;

import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import javafx.application.Platform;

import java.io.IOException;

/**
 * Opens and closes the connection to the server (class diagram, client.control).
 * The prototype has no log-in (ADR-0002): login() / logout() are not implemented.
 */
public class ClientSessionController extends ClientController {

    private volatile CrisisSyncClient client;
    /** The screen to notify when the connection is lost (set by ClientApp when the equipment screen opens). */
    private volatile ClientView view;

    /** BLOCKING: the connection screen calls it on a background thread. */
    public boolean connect(String host, int port) {
        CrisisSyncClient newClient = new CrisisSyncClient(host, port);
        newClient.setOnDisconnected(this::onConnectionLost);
        try {
            newClient.connect();
            client = newClient;
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Safe to call twice (Disconnect + window close). The server then shows this client as DISCONNECTED. */
    public void disconnect() {
        CrisisSyncClient current = client;
        client = null;                       // so onConnectionLost knows the user asked for it
        if (current != null) {
            current.disconnect();
        }
    }

    /** Called by EnhancedClient on an OCSF thread when the server closes or the network drops. */
    public void onConnectionLost(String reason) {
        ClientView target = view;
        if (client == null || target == null) {
            return;                          // the user's own disconnect, or no screen yet
        }
        Platform.runLater(() -> target.showError("Connection to the server was lost: " + reason
                + ". Restart the client to reconnect."));
    }

    public CrisisSyncClient getClient() {
        return client;
    }

    public void setView(ClientView view) {
        this.view = view;
    }

    /** No requests of its own in the prototype (no LOGIN). */
    @Override
    public void onResponse(MessageEnvelope response) {
    }

    @Override
    public void onBroadcast(MessageEnvelope event) {
    }
}

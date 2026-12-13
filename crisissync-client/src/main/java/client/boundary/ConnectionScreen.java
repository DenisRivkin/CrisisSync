package client.boundary;

import client.control.ClientSessionController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/**
 * Connection screen (class diagram, client.boundary): server IP and port typed by the user, never localhost
 * in code. Only hostField, portField and onConnectClicked() are implemented in the prototype (ADR-0002).
 */
public class ConnectionScreen {

    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private Button connectButton;
    @FXML private Label errorLabel;

    private ClientApp app;
    private ClientSessionController session;

    /** Called by ClientApp right after the FXML is loaded. */
    void init(ClientApp app, ClientSessionController session) {
        this.app = app;
        this.session = session;
    }

    @FXML
    public void onConnectClicked() {
        String host = hostField.getText() == null ? "" : hostField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            port = -1;
        }
        if (host.isEmpty()) {
            showError("Enter the server IP address.");
            return;
        }
        if (port < 1 || port > 65535) {
            showError("The port must be a whole number between 1 and 65535.");
            return;
        }

        connectButton.setDisable(true);
        errorLabel.setStyle("-fx-text-fill: #444444;");
        errorLabel.setText("Connecting to " + host + ":" + port + " ...");
        final int chosenPort = port;
        // a wrong IP can block for several seconds: never on the JavaFX thread
        Thread connector = new Thread(() -> {
            boolean ok = session.connect(host, chosenPort);
            Platform.runLater(() -> {
                if (!ok) {
                    showError("Cannot reach the server at " + host + ":" + chosenPort
                            + ". Check the IP, the port and that the server was started.");
                    connectButton.setDisable(false);
                    return;
                }
                try {
                    app.showEquipmentScreen();
                } catch (Exception e) {
                    showError("Cannot open the equipment screen: " + e.getMessage());
                    connectButton.setDisable(false);
                }
            });
        }, "client-connect");
        connector.setDaemon(true);
        connector.start();
    }

    private void showError(String message) {
        errorLabel.setStyle("-fx-text-fill: #b00020;");
        errorLabel.setText(message);
    }
}

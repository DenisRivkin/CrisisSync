package server.boundary;

import common.entity.ConnectedClientInfo;
import common.entity.ConnectionStatus;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import server.control.MonitorView;
import server.control.ServerMonitorController;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Server Monitor screen (class diagram, server.boundary): fx:controller of ServerMonitorScreen.fxml.
 * Talks ONLY to ServerMonitorController (boundary -> control). Never imports java.sql or ocsf.*.
 * displayClients / appendLogLine are called from OCSF threads, so they hand the work to the JavaFX thread.
 */
public class ServerMonitorScreen extends MonitorView {

    private static final DateTimeFormatter CHANGE_FORMAT = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");
    private static final int MAX_LOG_LINES = 2000;

    @FXML private TextField portField;
    @FXML private TextField dbUrlField;
    @FXML private TextField dbUserField;
    @FXML private PasswordField dbPasswordField;
    @FXML private TableView<ConnectedClientInfo> clientsTable;
    @FXML private TableColumn<ConnectedClientInfo, String> ipColumn;
    @FXML private TableColumn<ConnectedClientInfo, String> hostColumn;
    @FXML private TableColumn<ConnectedClientInfo, String> statusColumn;
    @FXML private TableColumn<ConnectedClientInfo, String> lastChangeColumn;
    @FXML private ListView<String> auditLogList;
    @FXML private Button startButton;
    @FXML private Button stopButton;
    @FXML private Label serverInfoLabel;

    private ServerMonitorController controller;

    /** Called by ServerApp right after the FXML is loaded. */
    public void setController(ServerMonitorController controller) {
        this.controller = controller;
    }

    @FXML
    private void initialize() {
        portField.setText("5555");
        dbUrlField.setText("jdbc:mysql://localhost:3306/crisissync_proto");
        dbUserField.setText("root");
        stopButton.setDisable(true);

        ipColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIpAddress()));
        hostColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getHostName()));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().name()));
        lastChangeColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getLastChange() == null ? "" : CHANGE_FORMAT.format(c.getValue().getLastChange())));

        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                if (empty || item == null) {
                    setStyle("");
                } else if (ConnectionStatus.CONNECTED.name().equals(item)) {
                    setStyle("-fx-text-fill: #1b7f2a; -fx-font-weight: bold;");
                } else {
                    setStyle("-fx-text-fill: #b00020; -fx-font-weight: bold;");
                }
            }
        });

        auditLogList.setStyle("-fx-font-family: 'Consolas', 'monospace';");
        auditLogList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(String line, boolean empty) {
                super.updateItem(line, empty);
                setText(empty ? null : line);
                setStyle(empty || line == null ? "" : colorFor(line));
            }
        });

        serverInfoLabel.setText("Server IP: " + String.join(", ", localIPv4Addresses()));
    }

    /** Read blue, LockWon green, BlockedByConflict red (the outcome word is in every audit line). */
    private static String colorFor(String line) {
        if (line.contains(" BlockedByConflict ")) {
            return "-fx-text-fill: #b00020; -fx-font-weight: bold;";
        }
        if (line.contains(" LockWon ")) {
            return "-fx-text-fill: #1b7f2a; -fx-font-weight: bold;";
        }
        if (line.contains(" Read ")) {
            return "-fx-text-fill: #1a56b0;";
        }
        return "-fx-text-fill: #444444;";
    }

    private static List<String> localIPv4Addresses() {
        List<String> result = new ArrayList<>();
        try {
            for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) {
                    continue;
                }
                for (InetAddress a : Collections.list(nic.getInetAddresses())) {
                    if (a instanceof Inet4Address) {
                        result.add(a.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) {
            // keep what was found
        }
        if (result.isEmpty()) {
            result.add("unknown");
        }
        return result;
    }

    public void onStartServerClicked() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            port = -1;
        }
        if (port < 1024 || port > 65535) {
            showAlert("Invalid port", "The port must be a whole number between 1024 and 65535.");
            return;
        }
        String url = dbUrlField.getText().trim();
        String user = dbUserField.getText().trim();
        String password = dbPasswordField.getText();
        if (url.isEmpty() || user.isEmpty()) {
            showAlert("Missing details", "Enter the MySQL URL and user.");
            return;
        }

        setRunningControls(true);
        startButton.setDisable(true);
        stopButton.setDisable(true);
        final int chosenPort = port;
        Thread starter = new Thread(() -> {
            try {
                controller.startServer(chosenPort, url, user, password);
                Platform.runLater(() -> stopButton.setDisable(false));
            } catch (Exception e) {
                Platform.runLater(() -> {
                    setRunningControls(false);
                    showAlert("Cannot start the server", describe(e));
                });
            }
        }, "server-start");
        starter.setDaemon(true);
        starter.start();
    }

    public void onStopServerClicked() {
        controller.stopServer();
        setRunningControls(false);
    }

    /** Locks the start fields while the server runs. */
    private void setRunningControls(boolean running) {
        startButton.setDisable(running);
        stopButton.setDisable(!running);
        portField.setDisable(running);
        dbUrlField.setDisable(running);
        dbUserField.setDisable(running);
        dbPasswordField.setDisable(running);
    }

    private static String describe(Exception e) {
        String type = e.getClass().getSimpleName();
        if (type.contains("SQL")) {
            return "MySQL refused the connection: " + e.getMessage();
        }
        if (e instanceof java.net.BindException) {
            return "The port is already in use: " + e.getMessage();
        }
        return type + ": " + e.getMessage();
    }

    private static void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.showAndWait();
    }

    @Override
    public void displayClients(List<ConnectedClientInfo> clients) {
        Platform.runLater(() -> clientsTable.getItems().setAll(clients));
    }

    @Override
    public void appendLogLine(String line) {
        Platform.runLater(() -> {
            ObservableList<String> items = auditLogList.getItems();
            items.add(line);
            if (items.size() > MAX_LOG_LINES) {
                items.remove(0, items.size() - MAX_LOG_LINES);
            }
            auditLogList.scrollTo(items.size() - 1);
        });
    }
}

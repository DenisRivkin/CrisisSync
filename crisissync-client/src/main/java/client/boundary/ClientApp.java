package client.boundary;

import client.control.ClientSessionController;
import client.control.CrisisSyncClient;
import client.control.EquipmentClientController;
import common.protocol.BroadcastType;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX entry point of the client (class diagram, client.boundary): initializes ClientSessionController
 * and switches between the two screens.
 */
public class ClientApp extends Application {

    private Stage stage;
    private final ClientSessionController session = new ClientSessionController();

    @Override
    public void start(Stage primaryStage) throws Exception {
        this.stage = primaryStage;
        FXMLLoader loader = new FXMLLoader(ClientApp.class.getResource("ConnectionScreen.fxml"));
        Parent root = loader.load();
        ConnectionScreen screen = loader.getController();
        screen.init(this, session);

        stage.setTitle("CrisisSync G06 - Client");
        stage.setScene(new Scene(root));
        // closing the window shows this client as DISCONNECTED on the server at once
        stage.setOnCloseRequest(e -> session.disconnect());
        stage.show();
    }

    @Override
    public void stop() {
        session.disconnect();
    }

    /** Called by ConnectionScreen after a successful connect (on the JavaFX thread). */
    void showEquipmentScreen() throws IOException {
        FXMLLoader loader = new FXMLLoader(ClientApp.class.getResource("EquipmentScreen.fxml"));
        Parent root = loader.load();
        EquipmentScreen screen = loader.getController();

        CrisisSyncClient client = session.getClient();
        EquipmentClientController controller = new EquipmentClientController(client, screen);
        client.subscribe(BroadcastType.EQUIPMENT_UPDATED, controller);     // live sync
        screen.setController(controller);
        session.setView(screen);

        stage.setScene(new Scene(root));
        stage.setTitle("CrisisSync G06 - Equipment (server " + client.getHost() + ":" + client.getPort() + ")");
        controller.loadEquipment(null);                                    // first READ: all types
    }
}

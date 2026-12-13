package server.boundary;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import server.control.ServerMonitorController;

/** JavaFX entry point of the server (class diagram, server.boundary). Loads the monitor screen and wires it to its controller. */
public class ServerApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(ServerApp.class.getResource("ServerMonitorScreen.fxml"));
        Parent root = loader.load();
        ServerMonitorScreen screen = loader.getController();
        ServerMonitorController controller = new ServerMonitorController(screen);
        screen.setController(controller);

        primaryStage.setTitle("CrisisSync G06 - Server Monitor");
        primaryStage.setScene(new Scene(root));
        // closing the window frees the port and disconnects every client
        primaryStage.setOnCloseRequest(e -> controller.stopServer());
        primaryStage.show();
    }
}

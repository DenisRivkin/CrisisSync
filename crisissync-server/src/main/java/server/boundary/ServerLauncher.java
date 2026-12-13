package server.boundary;

import javafx.application.Application;

/**
 * Main-Class of G06_Prototype_Server.jar. It does NOT extend Application, so "java -jar" works
 * on Liberica Full JDK 25 without module-path options. Done.
 */
public final class ServerLauncher {

    private ServerLauncher() {
    }

    public static void main(String[] args) {
        Application.launch(ServerApp.class, args);
    }
}

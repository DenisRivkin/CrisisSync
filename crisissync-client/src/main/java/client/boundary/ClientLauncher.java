package client.boundary;

import javafx.application.Application;

/**
 * Main-Class of G06_Prototype_Client.jar. It does NOT extend Application, so "java -jar" works
 * on Liberica Full JDK 25 without module-path options. Done.
 */
public final class ClientLauncher {

    private ClientLauncher() {
    }

    public static void main(String[] args) {
        Application.launch(ClientApp.class, args);
    }
}

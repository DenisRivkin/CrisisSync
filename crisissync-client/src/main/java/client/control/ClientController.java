package client.control;

import il.ac.braude.ocsfplus.protocol.MessageEnvelope;

/** Base class of the client controllers (class diagram, client.control). */
public abstract class ClientController {

    /** A response to one of this controller's requests. Called on the JavaFX thread. */
    public abstract void onResponse(MessageEnvelope response);

    /** A push this controller subscribed to with CrisisSyncClient.subscribe(...). Called on the JavaFX thread. */
    public abstract void onBroadcast(MessageEnvelope event);
}

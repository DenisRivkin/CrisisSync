package client.control;

import il.ac.braude.ocsfplus.protocol.MessageEnvelope;

/**
 * Observer implemented by every JavaFX screen (class diagram, client.control; Observer pattern note).
 * It lives in client.control so that control never imports client.boundary (acyclic packages).
 * Controllers call these methods ON THE JAVAFX THREAD (they wrap the call in Platform.runLater).
 * See ADR-0007: status handling is done by the controller; only data reaches the screen as an envelope.
 */
public abstract class ClientView {

    public abstract void showSuccess(String message);

    public abstract void showConflictAlert(int resourceId, String message);

    public abstract void showError(String message);

    /** An OK response that carries data the screen must display (prototype: the LOAD_EQUIPMENT list). */
    public abstract void onData(MessageEnvelope response);

    /** A server push (prototype: EQUIPMENT_UPDATED with one Equipment). */
    public abstract void onBroadcast(MessageEnvelope event);
}

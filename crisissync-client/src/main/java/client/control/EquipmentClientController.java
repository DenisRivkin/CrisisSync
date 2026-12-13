package client.control;

import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;
import common.protocol.EquipmentUpdateRequest;
import common.protocol.RequestType;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import il.ac.braude.ocsfplus.protocol.ResponseStatus;
import javafx.application.Platform;

import java.io.Serializable;
import java.util.concurrent.CompletableFuture;

/**
 * The only class EquipmentScreen calls (class diagram, client.control). Sends requests through
 * CrisisSyncClient and turns every answer into a typed ClientView call ON THE JAVAFX THREAD (ADR-0007).
 * Never blocks on a future: that would freeze the screen.
 */
public class EquipmentClientController extends ClientController {

    private final CrisisSyncClient client;
    private final ClientView view;
    /** The filter of the last load, reused after a Conflict so the table keeps the user's filter. */
    private EquipmentType lastFilter;
    /** The equipment of the last update request (a CONFLICT response carries no payload). */
    private int lastUpdateId;

    public EquipmentClientController(CrisisSyncClient client, ClientView view) {
        this.client = client;
        this.view = view;
    }

    /** READ (defense step 2). {@code null} = all types. */
    public void loadEquipment(EquipmentType filter) {
        lastFilter = filter;
        send(RequestType.LOAD_EQUIPMENT, filter);
    }

    /** WRITE (defense steps 3 and 4). {@code expectedVersion} is the version of the row the user selected. */
    public void requestEquipmentUpdate(int equipmentId, EquipmentStatus newStatus, int newStationId, int expectedVersion) {
        lastUpdateId = equipmentId;
        send(RequestType.UPDATE_EQUIPMENT,
                new EquipmentUpdateRequest(equipmentId, newStatus, newStationId, expectedVersion));
    }

    private void send(RequestType type, Serializable payload) {
        CompletableFuture<MessageEnvelope> future = client.sendRequest(type, payload);
        future.whenComplete((response, error) -> Platform.runLater(() -> {
            if (error != null) {
                view.showError("The request did not reach the server: " + error.getMessage());
            } else {
                onResponse(response);
            }
        }));
    }

    /** The one place that decides what the user sees. Called on the JavaFX thread. */
    @Override
    public void onResponse(MessageEnvelope response) {
        ResponseStatus status = response.getStatus();
        if (status == ResponseStatus.OK) {
            if (response.isAction(RequestType.LOAD_EQUIPMENT)) {
                view.onData(response);
            } else if (response.isAction(RequestType.UPDATE_EQUIPMENT)) {
                Equipment updated = response.payloadAs(Equipment.class);
                view.showSuccess("Equipment " + updated.getResourceId() + " updated: "
                        + updated.getStatus().dbLabel() + " at station " + updated.getCurrentStationId()
                        + " (version " + updated.getVersion() + ")");
            }
        } else if (status == ResponseStatus.CONFLICT) {
            view.showConflictAlert(lastUpdateId, response.getErrorMessage());
            loadEquipment(lastFilter);                        // show the real current state
        } else {
            view.showError(response.getErrorMessage());
        }
    }

    /** EQUIPMENT_UPDATED push: already on the JavaFX thread (CrisisSyncClient.subscribe). */
    @Override
    public void onBroadcast(MessageEnvelope event) {
        view.onBroadcast(event);
    }
}

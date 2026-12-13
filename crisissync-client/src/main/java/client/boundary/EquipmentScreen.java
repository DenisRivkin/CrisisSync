package client.boundary;

import client.control.ClientView;
import client.control.EquipmentClientController;
import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/**
 * Equipment screen (class diagram, client.boundary): fx:controller of EquipmentScreen.fxml.
 * Calls ONLY EquipmentClientController. Every method below is called on the JavaFX thread.
 * Never imports java.sql or ocsf.*; never inspects a response status (ADR-0007).
 */
public class EquipmentScreen extends ClientView {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Number> idColumn;
    @FXML private TableColumn<Equipment, String> typeColumn;
    @FXML private TableColumn<Equipment, String> statusColumn;
    @FXML private TableColumn<Equipment, Number> stationColumn;
    @FXML private TableColumn<Equipment, Number> engineHoursColumn;
    @FXML private TableColumn<Equipment, String> lastUpdateColumn;
    @FXML private TableColumn<Equipment, Number> versionColumn;
    @FXML private ComboBox<EquipmentType> typeFilterCombo;
    @FXML private ComboBox<EquipmentStatus> statusCombo;
    @FXML private TextField stationField;
    @FXML private Label feedbackLabel;

    private EquipmentClientController controller;
    /** The filter of the rows on screen (a broadcast of another type is left out). */
    private EquipmentType shownFilter;
    /** True while the screen re-selects a row itself: the edit fields are then left as the user typed them. */
    private boolean reselecting;

    /** Called by ClientApp.showEquipmentScreen(). */
    public void setController(EquipmentClientController controller) {
        this.controller = controller;
    }

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getResourceId()));
        typeColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEquipmentType().name()));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().dbLabel()));
        stationColumn.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getCurrentStationId()));
        engineHoursColumn.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getEngineHours()));
        lastUpdateColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getLastStatusUpdate() == null ? "" : TIME_FORMAT.format(c.getValue().getLastStatusUpdate())));
        versionColumn.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getVersion()));

        // filter: "All types" (null) + the five types
        typeFilterCombo.getItems().add(null);
        typeFilterCombo.getItems().addAll(EquipmentType.values());
        typeFilterCombo.setCellFactory(list -> new TypeCell());
        typeFilterCombo.setButtonCell(new TypeCell());
        typeFilterCombo.setValue(null);

        // status shown with the assignment's labels: Available / Reserved / OutOfService
        statusCombo.getItems().addAll(EquipmentStatus.values());
        statusCombo.setCellFactory(list -> new StatusCell());
        statusCombo.setButtonCell(new StatusCell());

        equipmentTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null && !reselecting) {
                statusCombo.setValue(selected.getStatus());
                stationField.setText(String.valueOf(selected.getCurrentStationId()));
            }
        });
        equipmentTable.setPlaceholder(new Label("No equipment loaded"));
    }

    @FXML
    public void onLoadClicked() {
        feedbackLabel.setText("");
        controller.loadEquipment(typeFilterCombo.getValue());
    }

    @FXML
    public void onUpdateClicked() {
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select an equipment row first.");
            return;
        }
        EquipmentStatus status = statusCombo.getValue();
        if (status == null) {
            showError("Choose a new status.");
            return;
        }
        int station;
        try {
            station = Integer.parseInt(stationField.getText().trim());
        } catch (NumberFormatException e) {
            station = 0;
        }
        if (station < 1) {
            showError("The station ID must be a whole number of at least 1.");
            return;
        }
        feedbackLabel.setText("");
        // the version THIS screen saw: the heart of the optimistic lock
        controller.requestEquipmentUpdate(selected.getResourceId(), status, station, selected.getVersion());
    }

    /** Replaces the table rows and keeps the selected equipment selected. */
    public void displayEquipment(List<Equipment> items) {
        Integer selectedId = selectedId();
        equipmentTable.getItems().setAll(items);
        shownFilter = typeFilterCombo.getValue();
        reselect(selectedId);
    }

    /** The LOAD_EQUIPMENT answer (the controller already checked it is OK). */
    @Override
    public void onData(MessageEnvelope response) {
        @SuppressWarnings("unchecked")
        List<Equipment> items = (List<Equipment>) response.getPayload();
        displayEquipment(items);
    }

    /** Live sync (ADR-0003): one updated Equipment replaces its row; what the user is typing is kept. */
    @Override
    public void onBroadcast(MessageEnvelope event) {
        Equipment updated = event.payloadAs(Equipment.class);
        if (updated == null) {
            return;
        }
        Integer selectedId = selectedId();
        ObservableList<Equipment> items = equipmentTable.getItems();
        boolean matchesFilter = shownFilter == null || shownFilter == updated.getEquipmentType();
        int index = indexOf(items, updated.getResourceId());
        if (index >= 0 && matchesFilter) {
            items.set(index, updated);
        } else if (index >= 0) {
            items.remove(index);
        } else if (matchesFilter) {
            items.add(updated);
            items.sort(Comparator.comparingInt(Equipment::getResourceId));
        }
        reselect(selectedId);
    }

    @Override
    public void showSuccess(String message) {
        feedbackLabel.setStyle("-fx-text-fill: #1b7f2a; -fx-font-weight: bold;");
        feedbackLabel.setText(message);
    }

    /** Defense step 4: a clear Conflict alert. The controller reloads the table right after. */
    @Override
    public void showConflictAlert(int resourceId, String message) {
        feedbackLabel.setStyle("-fx-text-fill: #b00020; -fx-font-weight: bold;");
        feedbackLabel.setText("Conflict on equipment " + resourceId + ": the table was reloaded.");
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setTitle("Conflict");
        alert.setHeaderText("Equipment " + resourceId + " was not updated");
        alert.showAndWait();
    }

    @Override
    public void showError(String message) {
        feedbackLabel.setStyle("-fx-text-fill: #b00020;");
        feedbackLabel.setText(message);
    }

    private Integer selectedId() {
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        return selected == null ? null : selected.getResourceId();
    }

    private void reselect(Integer id) {
        if (id == null) {
            return;
        }
        int index = indexOf(equipmentTable.getItems(), id);
        reselecting = true;
        try {
            if (index >= 0) {
                equipmentTable.getSelectionModel().select(index);
            } else {
                equipmentTable.getSelectionModel().clearSelection();
            }
        } finally {
            reselecting = false;
        }
    }

    private static int indexOf(List<Equipment> items, int id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getResourceId() == id) {
                return i;
            }
        }
        return -1;
    }

    private static final class TypeCell extends ListCell<EquipmentType> {
        @Override
        protected void updateItem(EquipmentType item, boolean empty) {
            super.updateItem(item, empty);
            // the button cell is "empty" when the value is null: it still shows "All types"
            setText(item == null ? "All types" : item.name());
        }
    }

    private static final class StatusCell extends ListCell<EquipmentStatus> {
        @Override
        protected void updateItem(EquipmentStatus item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty || item == null ? null : item.dbLabel());
        }
    }
}

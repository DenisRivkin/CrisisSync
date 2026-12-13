# ADR-0006: Screens are FXML files with the Screen class as their controller

- **Status:** Accepted (supported by the model and by Exercise 6; open to team objection)
- **Date:** 2026-12-13

## Context

The plan left open "screens in code or in FXML / Scene Builder". The class diagram already labels
`client.boundary` as "JavaFX FXML controllers", and `ARCHITECTURE.md` §4 says "JavaFX FXML screens".
Exercise 6 built its GUI with FXML and Gluon Scene Builder 25.

## Decision

- One FXML file per screen in `src/main/resources/...`: `ConnectionScreen.fxml`,
  `EquipmentScreen.fxml` and `ServerMonitorScreen.fxml`.
- The Screen class is the `fx:controller`. Its `@FXML` fields and handler methods have the names in
  the class diagram (`hostField`, `portField`, `onConnectClicked`, `equipmentTable`,
  `typeFilterCombo`, `statusCombo`, `stationField`, `onLoadClicked`, `onUpdateClicked`, ...).
- `TableColumn`s use lambda cell-value factories rather than `PropertyValueFactory`, as in Exercise 6.
- Every UI change caused by a network callback is wrapped in `Platform.runLater` (Exercise 6, TODO 3).

## Consequences

- The shade plugin must keep the `.fxml` resources. Check this once by running the JAR, not the IDE.
- A visual change during the defense is a one-line edit in the `.fxml` file.

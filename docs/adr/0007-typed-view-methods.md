# ADR-0007: Controllers call typed view methods; only pushes reach the screen as envelopes

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

The model's `ClientView` has `onData(response: MessageEnvelope)` and `onBroadcast(event: MessageEnvelope)`
next to the typed methods `displayEquipment`, `showSuccess`, `showConflictAlert` and `showError`.
The development plan and Exercise 6 keep protocol handling out of the Boundary.

## Decision

- `EquipmentClientController` reads every response (`isOk()`, `getStatus()`, `isAction(...)`) and calls
  the typed method on its `ClientView`: `showSuccess(msg)` after an OK update, `showConflictAlert(id, msg)`
  and then `loadEquipment(filter)` on `CONFLICT`, and `showError(msg)` on `BAD_REQUEST`, `NOT_FOUND`,
  `ERROR` or a failed future.
- Data reaches the screen through the two envelope methods of `ClientView`, and only after the
  controller has decided that the status is OK: an OK `LOAD_EQUIPMENT` response goes to
  `EquipmentScreen.onData(response)`, which takes the `ArrayList<Equipment>` and calls
  `displayEquipment(items)`, and an `EQUIPMENT_UPDATED` push goes to `EquipmentScreen.onBroadcast(event)`,
  which takes the `Equipment` with `payloadAs` and replaces the row with the same `resourceId` (ADR-0003).
- Why `onData` is used: `displayEquipment` is an operation of `EquipmentScreen` only, not of `ClientView`.
  If the controller called it directly, `client.control` would depend on `client.boundary` and the
  package diagram would get a cycle.
- The controller does every hand-over through `Platform.runLater` (javafx `<<access>>` in the package diagram).

## Consequences

No model change. The only protocol type the Boundary uses is `MessageEnvelope`, inside `onData`
and `onBroadcast`, which the package diagram already allows (`client.boundary ..> ocsfplus.protocol`).
The screen never inspects the response status.

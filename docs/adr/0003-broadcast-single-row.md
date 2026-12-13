# ADR-0003: `EQUIPMENT_UPDATED` carries the single updated row

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

The plan pushed the one updated `Equipment`. The sample code in `ARCHITECTURE.md` §7.4 pushed the
whole list (`findAll(null)`). A full list makes the client call `setAll`, which loses the table
selection and the half-typed station number, and runs a full `SELECT` on every update.

## Decision

After `updateOptimistic` returns 1, `EquipmentController` reads the row with `findById` and pushes
`MessageEnvelope.push(BroadcastType.EQUIPMENT_UPDATED, equipment)` through
`CrisisSyncServer.broadcast()` (that is, `sendToAllClients`). Each `EquipmentClientController`
replaces the row with the same `resourceId` and keeps the selection. A row whose type does not
match the active type filter is left out of the view.

## Consequences

- The code sample in `ARCHITECTURE.md` §7.4 must be changed to `findById`.
- The winner also gets the push, and it is harmless: the winner replaces its own row with the same data.

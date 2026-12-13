# ADR-0008: A reconnecting client reuses its DISCONNECTED row on the Server Monitor

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Defense step 1: a client disconnects (its row turns `DISCONNECTED`) and then reconnects (its row
turns `CONNECTED` again). `ClientSessionManager` gives each new connection a new ID
(`CLIENT-2` comes back as `CLIENT-4`). During development all clients run on one computer and share one IP.

## Decision

- `ServerMonitorController.registerClient(clientId, client)`: if there is a `DISCONNECTED` row with
  the same IP, set it back to `CONNECTED` and give it the new `clientId`. Otherwise add a new row.
- `markClientDisconnected(clientId, reason)` marks the row with that `clientId`.
- `lastChange` is updated on every change. All table changes go through `Platform.runLater`.

## Required model change

`ConnectedClientInfo` gets the attribute `-clientId: String` (class diagram, `.vpp`, PNG).

## Consequences

The monitor is correct on four computers and on one development computer.

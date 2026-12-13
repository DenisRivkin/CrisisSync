# ADR-0002: No log-in in the prototype; the server resolves the client host name

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

The model's `ConnectionScreen` has `usernameField`, `passwordField` and `onLoginClicked()`, and
`RequestType` has `LOGIN`. The prototype requirement is only "enter the server IP and port". The
Server Monitor must show each client's IP **and host name**. The development plan invented a
`REGISTER_CLIENT` message, which is not in the model.

## Decision

- The prototype implements only `ConnectionScreen.hostField`, `portField` and `onConnectClicked()`,
  and `ClientSessionController.connect(host, port)` / `disconnect()`. Login is Assignment 3 (PBI-13).
- No registration message. In `CrisisSyncServer.onClientConnected(clientId, client)` the server
  stores the IP at once (`client.getInetAddress().getHostAddress()`) and hands it to
  `ServerMonitorController.registerClient(clientId, client)`.
- The host name is resolved with `InetAddress.getHostName()` **on a separate thread**, and the row is
  updated when it returns. Reason (checked in the braude-ocsf-plus 2.0.0 source):
  `ConnectionToClient.run()` calls `server.clientConnected(this)` on that client's own thread
  before its read loop, so a slow reverse-DNS lookup there would delay that client's first request
  (`LOAD_EQUIPMENT`) by several seconds.

## Consequences

- If the lab network cannot resolve names, the Host column shows the IP. That is acceptable.
- Server role checks (`RequestController.hasRole`) are not used in the prototype.

# ADR-0004: MySQL credentials are typed on the Server Monitor screen

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

`ARCHITECTURE.md` §10.1 says the server reads `config/db.properties` (git-ignored). The plan uses
fields on the server screen. The model's `ServerMonitorScreen` has only `portField`. The MySQL
password differs between lab computers, and a properties file next to the JAR is easy to forget
on the defense computer.

## Decision

The Server Monitor screen has editable fields for the port, the JDBC URL (default
`jdbc:mysql://localhost:3306/crisissync_proto`), the user and the password. **Start** creates the
`DBConnector`, tests one connection and only then calls `listen()`. **Stop** calls `stopListening()`
and closes the server.

## Required model change (class diagram first, then code; see ADR-0001)

```
ServerMonitorScreen
  + -dbUrlField: TextField
  + -dbUserField: TextField
  + -dbPasswordField: PasswordField
  + +onStopServerClicked(): void
ServerMonitorController
  ~ +startServer(port: int, dbUrl: String, dbUser: String, dbPassword: String): void
  + +stopServer(): void
```

No sequence or activity diagram uses these elements, so only `03_class_ecb.puml`, the `.vpp` and
the exported PNG change.

## Consequences

- `ARCHITECTURE.md` §10.1 is rewritten. The `config/db.properties` line in `.gitignore` can stay; it does no harm.
- The password is not stored anywhere on disk.

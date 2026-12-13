# Prototype: work breakdown by member

**Status (13.12.2026): every code item below is implemented** and the TODO comments were removed.
`mvn verify -Pdb-tests` passes against MySQL 8.4 (7 tests, including 20 rounds of the 3-thread race).
This file remains the map of which member owns which part. Still open: MORIEL-12 (diagram in the `.vpp` +
PNG export) and MORIEL-13 (run both JARs outside IntelliJ on the lab computers, build the ZIP).
The class names follow `diagrams/puml/03_class_ecb.puml` (ADR-0001). Do not rename anything without updating the diagram.

Already done in the skeleton: all POMs and shade, `braude-ocsf-plus` (unchanged), every entity and
protocol class except DENIS-1/2, the launchers, `ServerApp` / `ClientApp` loading their first FXML,
three minimal FXML files, `database/reset_race_demo.sql`, and a smoke test.

## Recommended order (dependencies)

```
ASAF-1..5 (DAO) ─┐
DENIS-1..2 ──────┼─> ASAF-6..7 ─> DENIS-3..5 ─> MORIEL-1..5 ─┐
                 │                                          ├─> run on 2 computers ─> ASAF-8, DENIS-13 ─> 4 computers
DENIS-6..12 ─────┴─> YAIR-1..10 ────────────────────────────┘
MORIEL-6..9 (screen) can start at once: the FXML already opens.
```

## Asaf: DB, DAO and concurrency (`crisissync-server`)

| TODO | File | What |
|---|---|---|
| ASAF-1 | `server/dao/DBConnector.java` | `getConnection()` with `DriverManager` |
| ASAF-2 | `server/dao/EquipmentDAO.java` | `mapRow(rs)` and `statusFromDbLabel(label)` |
| ASAF-3 | `server/dao/EquipmentDAO.java` | `findAll(filter)`: all types or `WHERE equipment_type = ?` |
| ASAF-4 | `server/dao/EquipmentDAO.java` | `findById(conn, id)` |
| ASAF-5 | `server/dao/EquipmentDAO.java` | `updateOptimistic(...)`: the one atomic UPDATE (`RESERVE_SQL` / `UPDATE_SQL`) |
| ASAF-6 | `server/control/EquipmentController.java` | `getEquipment(...)`: READ + `Read` log line with the SELECT |
| ASAF-7 | `server/control/EquipmentController.java` | `updateEquipment(...)`: validation, `LockWon` / `BlockedByConflict`, broadcast, `ok` / `conflict` / `notFound` |
| ASAF-8 | `src/test/.../EquipmentDAORaceTest.java` | 3 threads, exactly one winner, version 2 (`@Tag("db")`) |

## Denis: common, OCSF+ and broadcast (`crisissync-common`, `-server`, `-client`)

| TODO | File | What |
|---|---|---|
| DENIS-1 | `common/entity/Equipment.java` | `isAvailable()`, `getOperatingHours()` |
| DENIS-2 | `common/entity/AuditLogEntry.java` | `toLogLine()` (the outcome word must appear) |
| DENIS-3 | `server/control/CrisisSyncServer.java` | `registerHandlers()` |
| DENIS-4a/b | `server/control/CrisisSyncServer.java` | `onClientConnected` / `onClientDisconnected` → monitor |
| DENIS-5 | `server/control/CrisisSyncServer.java` | `broadcast(event)` → `sendToAllClients` |
| DENIS-6 | `client/control/CrisisSyncClient.java` | `subscribe(...)`: `onPush` + `Platform.runLater` |
| DENIS-7 | `client/control/ClientSessionController.java` | `connect(host, port)` |
| DENIS-8a/b | `client/control/ClientSessionController.java` | `disconnect()`, `onConnectionLost(reason)` |
| DENIS-9 | `client/control/EquipmentClientController.java` | `loadEquipment(filter)` (async, never `.get()`) |
| DENIS-10 | `client/control/EquipmentClientController.java` | `requestEquipmentUpdate(...)` with `expectedVersion` |
| DENIS-11 | `client/control/EquipmentClientController.java` | `onResponse(...)`: OK / CONFLICT (+ reload) / errors |
| DENIS-12 | `client/control/EquipmentClientController.java` | `onBroadcast(event)` → view |
| DENIS-13 | `src/test/.../CrisisSyncServerIntegrationTest.java` | real server + 3 clients: 1 OK, 2 CONFLICT, 3 pushes (`@Tag("db")`) |

## Yair: client screens (`crisissync-client`, `client.boundary`)

| TODO | File | What |
|---|---|---|
| YAIR-1 | `client/boundary/ClientApp.java` | `showEquipmentScreen()`: load FXML, create controller, subscribe, first load |
| YAIR-2 | `client/boundary/ConnectionScreen.java` | `onConnectClicked()`: validation, background connect, error label |
| YAIR-3 | `client/boundary/EquipmentScreen.java` | `initialize()`: columns, filter combo, status combo with `dbLabel()` |
| YAIR-4 | `client/boundary/EquipmentScreen.java` | `onLoadClicked()` |
| YAIR-5 | `client/boundary/EquipmentScreen.java` | `onUpdateClicked()`: validation, send the selected row's version |
| YAIR-6 | `client/boundary/EquipmentScreen.java` | `displayEquipment(items)`, keeping the selection |
| YAIR-7 | `client/boundary/EquipmentScreen.java` | `onData(response)` |
| YAIR-8 | `client/boundary/EquipmentScreen.java` | `onBroadcast(event)`: replace one row, respect the filter |
| YAIR-9a/b/c | `client/boundary/EquipmentScreen.java` | green success, Conflict Alert, red error |
| YAIR-10 | `client/boundary/ClientApp.java` | window close → `session.disconnect()` |
| YAIR-11 | `ConnectionScreen.fxml`, `EquipmentScreen.fxml` | polish in Scene Builder 25 (keep every `fx:id`) |

## Moriel: Server Monitor, build and model (`crisissync-server`, `server.boundary`)

| TODO | File | What |
|---|---|---|
| MORIEL-1 | `server/control/ServerMonitorController.java` | `startServer(...)`: test the DB, then a NEW `CrisisSyncServer`, `listen()` |
| MORIEL-2 | `server/control/ServerMonitorController.java` | `stopServer()` |
| MORIEL-3 | `server/control/ServerMonitorController.java` | `registerClient(...)`: reuse the DISCONNECTED row of the same IP; host name on another thread |
| MORIEL-4 | `server/control/ServerMonitorController.java` | `markClientDisconnected(...)` |
| MORIEL-5 | `server/control/ServerMonitorController.java` | `logEvent(entry)` |
| MORIEL-6 | `server/boundary/ServerMonitorScreen.java` | `initialize()`: defaults, columns, colors, server IP label |
| MORIEL-7 | `server/boundary/ServerMonitorScreen.java` | `onStartServerClicked()` on a background thread |
| MORIEL-8 | `server/boundary/ServerMonitorScreen.java` | `onStopServerClicked()` |
| MORIEL-9a/b | `server/boundary/ServerMonitorScreen.java` | `displayClients` / `appendLogLine` with `Platform.runLater` |
| MORIEL-10 | `server/boundary/ServerApp.java` | window close → `stopServer()` |
| MORIEL-11 | `ServerMonitorScreen.fxml` | polish in Scene Builder 25 (keep every `fx:id`) |
| MORIEL-12 | model | class-diagram changes in the `.vpp` and PNG export (see ADR-0004 and ADR-0008) |
| MORIEL-13 | release | `mvn clean package`, run both JARs with `java -jar` outside IntelliJ, build the ZIP (5 files) |

## Build and run

```
mvn clean package                      # any computer, no MySQL needed
mvn verify -Pdb-tests                  # also ASAF-8 and DENIS-13 (needs MySQL; DB_PASSWORD env var, default root)
java -jar crisissync-server/target/G06_Prototype_Server.jar
java -jar crisissync-client/target/G06_Prototype_Client.jar
```

Rules that every TODO keeps: no `synchronized` on the equipment path (MySQL decides the winner), every UI change from a
network thread goes through `Platform.runLater`, screens never import `java.sql` or `ocsf.*`, and no `localhost` in code.

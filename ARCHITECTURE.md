# CrisisSync — Architecture Document

**Assignment 2: System Design (UML 2.5 + ECB), 4-Station Distributed Prototype (OCSF + JDBC) and SCRUM Planning**

| | |
|---|---|
| **Institution** | ORT Braude College of Engineering, Department of Software Engineering |
| **Course** | 61756 — Engineering Methods for Software Systems Development |
| **Academic year** | 2026–2027 |
| **Group** | G06 |
| **Document version** | 1.0 (Assignment 2 submission) |
| **Baseline** | `REQUIREMENTS.md` (Assignment 1, Part B) and the CrisisSync project story |

---

## Table of Contents

1. [Group Details and Responsibilities]
2. [Scope and Traceability]
3. [System Overview and Deployment Topology]
4. [Layered Package Architecture]
5. [UML Design Model]
6. [Design Patterns]
7. [Concurrency Control and Race-Condition Prevention]
8. [Distributed Prototype]
9. [Live Defense Test Scenario (4 Stations)]
10. [Build, Run and Repository Structure]
11. [Conventions and Tooling]

---

## 1. Group Details and Responsibilities

| # | Full name | Student ID | Academic email | SCRUM role | Area of responsibility |
|---|---|---|---|---|---|
| 1 | Moriel Golbachar | `207580242` | `moriel.golbachar@e.braude.ac.il` | Product Owner | Architecture and UML model (Activity, ECB Class, Sequence, Package), `ARCHITECTURE.md`; Server Monitor (`server.boundary`, `ServerMonitorController`), Maven build and JAR packaging |
| 2 | Asaf Shochat | `318736287` | `asaf.shohat@e.braude.ac.il` | Scrum Master | MySQL schema, DAO layer, server `EquipmentController`, concurrency control (optimistic locking), race-condition test |
| 3 | Denis Zuravlov | `318547007` | `denis.zuravlov@e.braude.ac.il` | Developer | `common.*`, OCSF+ server and client (`CrisisSyncServer`, `CrisisSyncClient`), message protocol, `sendToAllClients` broadcast, client controllers |
| 4 | Yair Zaidsher | `206019747` | `yair.zaidsher@e.braude.ac.il` | Developer | JavaFX client boundary (FXML connection screen, equipment `TableView`, update form, success / Conflict Alert feedback) |

**GitHub repository:** https://github.com/DenisRivkin/CrisisSync

All four members commit to the repository within their area of responsibility. Every member understands the entire model and code base and can explain and modify any part of it during the defense.

---

## 2. Scope and Traceability

Assignment 2 designs the two business processes specified in `REQUIREMENTS.md` and implements a distributed prototype that demonstrates live synchronization and race-condition prevention.

| Use Case (Assignment 1) | Actor | Design artifacts | Requirements |
|---|---|---|---|
| `UC46` Reserve resources | Dispatcher | Activity 1, Sequence 1 [a] [b] [c], Class | FR-01 – FR-08, FR-14, FR-15 |
| `UC47` Automatically reserve resources (`<<extend>>` UC46) | Dispatcher | Activity 1, Class (Strategy) | FR-09, FR-10 |
| `UC55` Close Task | Field Commander | Activity 1, Sequence 1 [d] | FR-11 – FR-15 |
| `UC48` View incident live status / `UC51` View Commanded Incidents and Tasks | Dispatcher / Field Commander | Sequence 1 (broadcast), Class (Observer) | FR-14 |
| `UC36` Generate management reports | System Administrator, System Clock | Activity 2, Sequence 2 | FR-16 – FR-23 |
| `UC31` Log In | All users | Class (`UserRole`, server-side role checks) | FR-21 |

**Design constraints applied throughout the model**

- No class, lifeline or partition named `System` exists: the model describes the software itself.
- `<<boundary>>` classes communicate with `<<control>>` classes only, never directly with `<<entity>>` classes or with the data layer.
- Logic is divided between focused controllers on both tiers (no single "super-controller").
- The relational database is the single source of truth. Clients never access MySQL; only the server's DAO layer does.

---

## 3. System Overview and Deployment Topology

CrisisSync is a desktop (non-web) client–server system built as a layered full stack: JavaFX presentation, OCSF communication over TCP/IP on the LAN, server-side business logic, and a MySQL persistence layer accessed through JDBC DAOs.

```text
  Station 2                    Station 3                    Station 4
+---------------------+      +---------------------+      +---------------------+
| Client 1 (JavaFX)   |      | Client 2 (JavaFX)   |      | Client 3 (JavaFX)   |
| G06_Prototype_      |      | G06_Prototype_      |      | G06_Prototype_      |
|   Client.jar        |      |   Client.jar        |      |   Client.jar        |
+----------+----------+      +----------+----------+      +----------+----------+
           |                            |                            |
           +----------------------------+----------------------------+
                                        |  OCSF over TCP/IP (LAN)
                                        |  server IP + port entered at login
                                        v
                         +-----------------------------+
                Station 1| Central Server + Monitor UI |
                         | G06_Prototype_Server.jar    |
                         +--------------+--------------+
                                        |  JDBC (MySQL Connector/J)
                                        v
                         +-----------------------------+
                         | MySQL - schema              |
                         |   crisissync_proto          |
                         +-----------------------------+
```

| Node | Runs | Responsibility |
|---|---|---|
| Station 1 | `G06_Prototype_Server.jar` + MySQL | Holds the only DB credentials; executes all SQL through the DAO layer; broadcasts every committed change; shows connected clients and the concurrency/audit log |
| Stations 2–4 | `G06_Prototype_Client.jar` | Three dispatcher / logistics stations; each connects to the server IP and port typed on the connection screen |

---

## 4. Layered Package Architecture

![Package Diagram](diagrams/png/06_package.png)

| Package | Tier | Contents | May depend on |
|---|---|---|---|
| `client.boundary` | Client | JavaFX FXML screens: `ClientApp`, `ConnectionScreen`, `IncidentScreen`, `EquipmentScreen`, `ReservationScreen`, `CommanderTaskScreen`, `SLAReportScreen` | `client.control`, `javafx`, `common.entity`, `il.ac.braude.ocsfplus.protocol` |
| `client.control` | Client | `CrisisSyncClient` (extends `EnhancedClient` of braude-ocsf-plus), `ClientSessionController`, the `ClientController` family, abstract observer `ClientView` | `il.ac.braude.ocsfplus.client`, `il.ac.braude.ocsfplus.protocol`, `common.protocol`, `common.entity`, `javafx` (access) |
| `common.protocol` | Shared | Serializable payloads carried inside `MessageEnvelope`: `LoginRequest`, `ReservationRequest`, `AllocationRequest`, `TaskChangeRequest`, `EquipmentUpdateRequest`, `CompletionReport`, `IncidentUpdate`; enums `RequestType`, `BroadcastType` | `common.entity` |
| `common.entity` | Shared | Domain entities and enums (`User`, `Incident`, `Task`, `Resource`, `Equipment`, `CrewMember`, `Station`, `ResourcePackage`, `ResourceAssignment`, `SLAReport`, `AuditLogEntry`, …) | — |
| `server.boundary` | Server | `ServerApp`, `ServerMonitorScreen`, `SLAReportScheduler` (interface to the System Clock actor) | `server.control`, `javafx`, `common.entity` |
| `server.control` | Server | `CrisisSyncServer` (extends `EnhancedServer` of braude-ocsf-plus), abstract `RequestController` and its seven request controllers, `ServerMonitorController`, `AllocationStrategy` hierarchy, abstract observer `MonitorView` | `il.ac.braude.ocsfplus.server`, `il.ac.braude.ocsfplus.protocol`, `ocsf.server`, `common.protocol`, `common.entity`, `server.dao` (access), `jdbc` (access) |
| `server.dao` | Server | `DBConnector` and one DAO per aggregate; all SQL via `PreparedStatement` | `common.entity`, `jdbc` |

The course library braude-ocsf-plus 2.0.0 (`il.ac.braude.ocsfplus.*` on top of `ocsf.client` / `ocsf.server`) is packaged in both JARs and is not modified.

**Acyclic by construction.** Every dependency points downward. When a controller must notify a screen, it does so through an abstract observer that lives in the control package (`ClientView` in `client.control`, `MonitorView` in `server.control`) and is extended by the concrete JavaFX screen. Control packages therefore never import boundary packages, and there are no circular dependencies.

`<<import>>` marks a public import (the imported types appear in the importing package's public API, for example `Connection` in the DAO signatures); `<<access>>` marks a private import used only internally (for example, `Platform.runLater()` in `client.control`, or the controllers' use of `server.dao` and `java.sql`).

---

## 5. UML Design Model

The complete model is maintained in Visual Paradigm 18.1 in `G06_Assignment2.vpp`. PlantUML sources (`diagrams/puml/*.puml`) were produced first, imported into Visual Paradigm and then refined manually (layout, ECB icons, relationships) according to the course standard. The PNG images below are exported from the Visual Paradigm model.

### 5.1 Activity Diagram 1 — Reserve Resource Package, Report Completion, Release Resources

![Activity Diagram 1](diagrams/png/01_activity_reservation.png)

Partitions separate the external actors (`Dispatcher`, `FieldCommander`) from the server controllers (`ReservationController`, `TaskCompletionController`). The server first checks the requester's role from the session (FR-01, NFR-04): a request from another role is rejected before any transaction is opened. It then checks the task state and its predecessors (FR-01) and the package composition, including exactly one Field Commander (FR-02). The reservation runs in one all-or-nothing transaction that locks the task row first and then the resource rows in ascending ID order, and re-checks inside the transaction that the task is still `Ready` and every resource still `Available` (FR-03, FR-05, FR-06, FR-08). In automatic mode a `while` loop rolls back, replaces each lost resource with the next-ranked candidate and locks again, at most two times (FR-10); a resource that is still lost, an `SQLException` or a failed commit rolls back the whole transaction. A rejected request or a Conflict shows the conflicting resource ID and its current status, and the resource list is reloaded (FR-03, FR-07). The resource assignments and one audit entry per state change are written before the commit (FR-05, FR-15); only the push to all stations and the confirmation run in parallel after it (Fork/Join; FR-14). A completion report is checked inside its transaction: only the task's assigned Field Commander and only an `Active` task are accepted (FR-11). Faulty equipment stays `FaultyInMaintenance` (FR-12). A `while` loop checks each `Blocked` dependent task and moves it to `Ready` only when all its predecessors are `Completed` (FR-13). A failed commit rolls back the completion: the task stays `Active` and no resource changes.

### 5.2 Activity Diagram 2 — Generate SLA Report and View It

![Activity Diagram 2](diagrams/png/02_activity_sla_report.png)

The diagram has a single initial node and one generation flow for both triggers. The monthly trigger comes from the `SystemClock` actor at 00:05 on day 1 and selects the previous calendar month (FR-16); it is an internal trigger, so no user role is checked. A request from the `SystemAdministrator` is checked first for the role (FR-21, NFR-04), then either loads a stored report or asks for generation, which is allowed only for a past month (FR-17). Generation runs in one transaction. If a report for the month is already stored, the transaction is rolled back and the stored report is kept (no duplicate). Otherwise the eligible incidents are collected (FR-19) and a `while` loop calculates the count and mean minutes for each of the five incident types, or count 0 and mean N/A (FR-18, FR-20). The metrics are calculated in sequence inside the transaction: Fork/Join is not used inside a transaction. The report is stored under a `UNIQUE` reporting month. A failed generation is rolled back and stores nothing partial (FR-22). If the failure is a `UNIQUE` violation because a concurrent run stored the same month first, that stored report is kept; any other failure notifies only the System Administrators, who can later generate the month on demand (FR-23).

### 5.3 ECB Class Diagram

![ECB Class Diagram](diagrams/png/03_class_ecb.png)

| Rule (course standard) | How it is met |
|---|---|
| ECB stereotypes and icons | Every class carries `<<boundary>>`, `<<control>>` or `<<entity>>` with its ECB icon. Enumerations model all statuses and roles |
| Single-arrow rule | The only arrowhead is generalization (`<|--`). Associations are plain lines with a verb and multiplicities; aggregation (hollow diamond) and composition (filled diamond) carry no arrowhead |
| Boundary ↔ Control only | Every boundary class is linked only to control classes; data reaches screens through the `ClientView` / `MonitorView` observers |
| Focused controllers | Client side: `ClientSessionController`, `IncidentClientController`, `EquipmentClientController`, `ReservationClientController`, `TaskClientController`, `SLAReportClientController`. Server side: the abstract `RequestController` (role and user ID from the session: `hasRole`, `getUserId`) with `SessionController`, `IncidentController`, `TaskTreeController`, `EquipmentController`, `ReservationController`, `TaskCompletionController`, `SLAReportController`; plus `ServerMonitorController` |
| Infrastructure | OCSF `AbstractClient` → braude-ocsf-plus `EnhancedClient` → `CrisisSyncClient`; OCSF `AbstractServer` → `EnhancedServer` → `CrisisSyncServer` (with `ConnectionToClient`, `ClientSessionManager`, `RequestHandler`); every message is a `MessageEnvelope`; JavaFX `Application` → `ClientApp`, `ServerApp`; DAO layer over JDBC `Connection` via `DBConnector` |
| Design Pattern | Strategy (`AllocationStrategy`, two concrete strategies) and Observer (`ClientView`, `MonitorView`), each documented in a visible note on the diagram (see §6). Two more notes explain the OCSF+ command dispatcher with the server-side role check, and the transaction rules of the DAO layer (§7.6) |
| Associations instead of IDs | `Incident "1" *-- "0..*" Task`; the `Task`–`Task` association carries the role names `predecessor` and `dependent`; `ResourcePackage *-- ResourceAssignment -- Resource` records which resource serves which task. Every two classes that exchange a message in a sequence diagram are linked |
| No trivial operations | Constructors, getters and setters are omitted |

### 5.4 Sequence Diagram 1 — Reserve Resource Package (4 scenarios)

![Sequence Diagram 1](diagrams/png/04_sequence_reservation.png)

A single top-level `alt` fragment contains the four required scenarios:

| Fragment | Scenario | Key messages |
|---|---|---|
| `[a]` | Successful reservation and live update to every connected client | `reservePackage`, `hasRole`, `updateStatus(conn, taskId, Ready, Active)` → 1, `updateOptimistic` → 1 per resource in ascending ID order, `saveAssignments`, `<<create>> AuditLogEntry`, `insertAll` before `commit`, `<<create>> MessageEnvelope.push(INCIDENT_UPDATED, IncidentUpdate)`, `broadcast` → `sendToAllClients` |
| `[b]` | Race condition: two dispatchers reserve equipment 101 concurrently (`par`) | Both `updateOptimistic` calls reach row 101; the second waits for the InnoDB row lock until `commit(txA)` and then returns 0. Loser: `rollback(txB)`, `conflict(reqB, "Equipment 101 is ReservedForTask")`, `showConflictAlert` and `loadResources` (the client reloads the list itself); winner: `commit` + `broadcast` |
| `[c]` | Task cancellation (cascades to non-final dependent tasks, resources released) | `cancelTask`, `isCancellable`, `findNonFinalDependents`, `updateStatus(…, Cancelled)`, `release`, `closeAssignments`, `insertAll`, `commit`, `broadcast`; the client shows `showSuccess` or `showError` by the response status |
| `[d]` | Completion report by the assigned Field Commander and release of resources | `completeTask`, `getUserId`, `canBeCompletedBy(commanderId)` inside the transaction, `updateStatus(…, Active, Completed)`, `markFaulty`, `release` (only rows still `ReservedForTask`), `closeAssignments`, `unblockDependents`, `insertAll`, `commit`, `broadcast` |

### 5.5 Sequence Diagram 2 — Generate and View SLA Reports

![Sequence Diagram 2](diagrams/png/05_sequence_sla_report.png)

The diagram covers scheduled generation by `clock : SystemClock` through the `SLAReportScheduler` boundary, the failure path (`alt`, `notifyAdministrators` to the administrators' group only), listing the stored months, viewing reports for different months (`loop`), and on-demand generation for a selected past month (`opt` + `alt`). All three request handlers (`listAvailableMonths`, `getReport`, `requestOnDemandReport`) check the role with `hasRole`; current or future months and non-administrators are rejected, and a failed on-demand generation is rolled back and reported with `showError` (FR-22).

### 5.6 Cross-diagram consistency (iterative refinement)

Every lifeline in both sequence diagrams is an instance (`objectName : ClassType`) of a class defined in the class diagram, and every message name and parameter list matches an operation of the receiving class exactly (inherited operations such as `sendToAllClients` and `handleMessageFromServer` included). Each activity partition corresponds to an actor or to a server controller in the class diagram.

---

## 6. Design Patterns

### 6.1 Strategy — automatic allocation criteria (primary pattern)

| Role | Class |
|---|---|
| Context | `ReservationController` (association end `strategies`, one object per `AllocationCriterion`; operation `selectStrategy(criterion)`) |
| Strategy | `AllocationStrategy` (abstract): `rankCandidates(candidates, incident): List<Resource>` |
| Concrete strategies | `NearestToIncidentStrategy`: sorts by `Resource.distanceTo(incident)`, ties broken by ascending resource ID (`REQUIREMENTS.md` §1.3 rule 7). `LowestOperatingHoursStrategy`: sorts by `getOperatingHours()` |

**Requirement served.** UC47 / FR-09 / FR-10, and the project-story requirement that *it must be possible to add allocation criteria in the future*. The Dispatcher chooses the criterion on `ReservationScreen`; it travels in `AllocationRequest.criterion`. `autoAllocatePackage()` calls `selectStrategy(criterion)` for each request, so the controller, which all clients share, keeps no request state. It asks the selected strategy for a ranked candidate list per required role/type, builds the package from the top candidates and, if a candidate is lost to a concurrent transaction, takes the next-ranked one (at most `MAX_ALTERNATIVE_ATTEMPTS = 2`). A new criterion, for example by readiness, is one new subclass and one new `AllocationCriterion` literal; `ReservationController` is not modified (Open/Closed principle).

### 6.2 Observer — live synchronization without polling

| Role | Class |
|---|---|
| Subject | `CrisisSyncServer.broadcast()` → OCSF `sendToAllClients()` with `MessageEnvelope.push(INCIDENT_UPDATED, IncidentUpdate)`; on the client, `EnhancedClient.onPush()`, to which each `ClientController` subscribes through `CrisisSyncClient.subscribe()` |
| Observer | `ClientView` (abstract, in `client.control`), extended by every JavaFX screen; `MonitorView` on the server |

**Requirement served.** FR-14 / NFR-02 (server push to every station, no client polling). `IncidentUpdate` carries the changed tasks and resources, so every screen shows the new task state without asking again. The same pattern keeps the control packages independent of the boundary packages, which removes circular package dependencies (§4).

### 6.3 Command dispatcher with server-side authorization (OCSF+)

`CrisisSyncServer.registerHandlers()` maps every `RequestType` to a controller method with the `RequestHandler` signature, for example `registerHandler(RESERVE_PACKAGE, reservationController::reservePackage)`. `EnhancedServer` routes each incoming `MessageEnvelope` to its handler and returns the handler's response to the requesting client. `SessionController.login()` stores the user ID and role in `ConnectionToClient.setInfo()`; every request controller extends `RequestController` and reads them with `hasRole()` / `getUserId()`, never from the payload. A crafted message that bypasses the GUI is therefore rejected as well (FR-11, FR-21, NFR-04, AT-25, AT-31).

---

## 7. Concurrency Control and Race-Condition Prevention

### 7.1 The problem

OCSF serves each `ConnectionToClient` on its own thread, so reservation requests from different stations reach the server concurrently. Without control, two dispatchers who both see equipment 101 as `Available` could both reserve it ("lost update"), which would violate the rule that *a resource is reserved for at most one task at any time* (FR-08).

### 7.2 Chosen mechanism — Option A: optimistic locking with a `version` column

Every `Equipment` row carries `version INT NOT NULL DEFAULT 1`. The client sends, with every update request, the `version` it saw in its table. The server executes one atomic conditional `UPDATE` that both validates and changes the row:

```sql
UPDATE Equipment
   SET status = ?, current_station_id = ?, last_status_update = NOW(), version = version + 1
 WHERE equipment_id = ? AND status = 'Available' AND version = ?;
```

- `executeUpdate()` returns **1**: no other station changed the row since it was displayed. The update is applied, `version` is incremented, the server logs `LockWon` and broadcasts the new state to **all** clients.
- `executeUpdate()` returns **0**: another station updated the row first (the version no longer matches, or the status is no longer `Available`). Nothing is changed, the server logs `BlockedByConflict` and returns a `CONFLICT` response, with the equipment ID, its current status, its station and the current `version`, to the losing client only. That client shows the Conflict Alert and reloads the list itself, so its screen is refreshed even if it missed the winner's broadcast (FR-07).

For status changes other than a reservation (for example `OutOfService` → `Available`), the same statement is used without the `status = 'Available'` condition, so the version check alone prevents lost updates.

### 7.3 Why it is correct under true concurrency

1. MySQL InnoDB evaluates an `UPDATE … WHERE` with a *current read* and takes an exclusive row lock on the matching row until the statement (or transaction) ends.
2. When two `UPDATE`s on row 101 arrive at the same moment, InnoDB serializes them: the second waits for the first.
3. After the first one commits, the second re-evaluates `version = 1` against the committed value `2` and matches **0 rows**.

The database is therefore the single arbiter. The Java method is deliberately **not** `synchronized`. A JVM-level lock would hide the race inside one process instead of demonstrating database-level concurrency control, and it would serialize unrelated requests.

### 7.4 Server implementation (DAO + controller)

```java
// server.dao.EquipmentDAO
private static final String RESERVE_SQL = """
        UPDATE Equipment
           SET status = ?, current_station_id = ?, last_status_update = NOW(), version = version + 1
         WHERE equipment_id = ? AND status = 'Available' AND version = ?
        """;
private static final String UPDATE_SQL = """
        UPDATE Equipment
           SET status = ?, current_station_id = ?, last_status_update = NOW(), version = version + 1
         WHERE equipment_id = ? AND version = ?
        """;

/** @return number of rows updated: 1 = lock won, 0 = concurrent change detected */
public int updateOptimistic(Connection conn, int equipmentId, EquipmentStatus newStatus,
                            int newStationId, int expectedVersion) throws SQLException {
    String sql = (newStatus == EquipmentStatus.ReservedForTask) ? RESERVE_SQL : UPDATE_SQL;
    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, newStatus.dbLabel());   // "Available" | "Reserved" | "OutOfService"
        stmt.setInt(2, newStationId);
        stmt.setInt(3, equipmentId);
        stmt.setInt(4, expectedVersion);
        return stmt.executeUpdate();
    }
}
```

```java
// server.control.EquipmentController extends RequestController
// registered in CrisisSyncServer.registerHandlers():
//   registerHandler(RequestType.UPDATE_EQUIPMENT, equipmentController::updateEquipment);
public MessageEnvelope updateEquipment(MessageEnvelope request, ConnectionToClient client) {
    EquipmentUpdateRequest req = (EquipmentUpdateRequest) request.payloadAs(EquipmentUpdateRequest.class);
    String station = client.getInetAddress().getHostAddress();
    if (req.getNewStationId() < 1) {
        return MessageEnvelope.badRequest(request, "Station ID must be a positive number");
    }
    try (Connection conn = db.getConnection()) {
        int rows = equipmentDao.updateOptimistic(conn, req.getEquipmentId(), req.getNewStatus(),
                                                 req.getNewStationId(), req.getExpectedVersion());
        Equipment current = equipmentDao.findById(conn, req.getEquipmentId());
        if (current == null) {
            return MessageEnvelope.notFound(request, "Equipment " + req.getEquipmentId() + " does not exist");
        }
        if (rows == 1) {
            monitor.logEvent(new AuditLogEntry(station, AuditAction.Update, req.getEquipmentId(), AuditOutcome.LockWon));
            // push only the changed row; every client replaces it in its table (no full reload)
            server.broadcast(MessageEnvelope.push(BroadcastType.EQUIPMENT_UPDATED, current));
            return MessageEnvelope.ok(request, current);
        }
        monitor.logEvent(new AuditLogEntry(station, AuditAction.Update, req.getEquipmentId(), AuditOutcome.BlockedByConflict));
        return MessageEnvelope.conflict(request,             // the client shows the alert and reloads the list
                "Equipment " + req.getEquipmentId() + " was already changed by another station: now "
                + current.getStatus().dbLabel() + " at station " + current.getCurrentStationId()
                + " (you saw version " + req.getExpectedVersion() + ", current version " + current.getVersion() + ")");
    } catch (SQLException e) {
        return MessageEnvelope.error(request, "Database error: " + e.getMessage());
    }
}
```

### 7.5 Race timeline — three clients, item 101 (defense step 4)

| t | Client 1 (→ station 2) | Client 2 (→ station 3) | Client 3 (→ station 4) | `Equipment` row 101 |
|---|---|---|---|---|
| t0 | sees `Available`, v=1 | sees `Available`, v=1 | sees `Available`, v=1 | `Available`, v=1 |
| t1 | `UPDATE … version = 1` | `UPDATE … version = 1` | `UPDATE … version = 1` | three statements queued on the row lock |
| t2 | **1 row** → success (green) | — | — | `Reserved`, station 2, v=2 |
| t3 | — | **0 rows** → Conflict Alert | **0 rows** → Conflict Alert | unchanged |
| t4 | broadcast refreshes all 3 screens | refreshed | refreshed | identical on all screens and in MySQL Workbench |

The server log records the winner (`LockWon`) and both blocked clients (`BlockedByConflict`) with their IP addresses. Which client wins depends only on arrival order; the outcome is always exactly one winner.

### 7.6 Package reservations in the full design (FR-05, FR-06, FR-08, FR-10)

A package reservation runs the same conditional `UPDATE` for every resource of the package inside **one** JDBC transaction (`DBConnector.beginTransaction()` → `conn.setAutoCommit(false)`):

- The task row is changed first with `TaskDAO.updateStatus(conn, taskId, Ready, Active)`, which changes the row only if it is still `Ready` and returns the number of changed rows. Two dispatchers can therefore never reserve two packages for the same task (FR-01, FR-05).
- Each successful `UPDATE` keeps its exclusive row lock until `commit()`, so the transaction *locks the requested resource rows*, as FR-05 requires.
- If any `UPDATE` returns 0, `rollback()` undoes every row of the package. The task stays `Ready` and no partial package remains (FR-06, NFR-06).
- Resources are always updated in **ascending resource ID order**, so two overlapping packages can never wait on each other in a cycle (deadlock prevention).
- `TaskDAO.saveAssignments()` stores one `ResourceAssignment` per reserved resource, and `AuditLogDAO.insertAll(conn, entries)` writes the audit entries, both before `commit()`. State changes and their audit entries are therefore stored together or not at all (FR-05, FR-15).
- For automatic allocation, a lost candidate is replaced by the next-ranked one and the transaction is retried at most two times (FR-10).
- Completion and cancellation read the stored assignments back. `EquipmentDAO.release()` and `CrewMemberDAO.release()` change only rows that are still `ReservedForTask`, so equipment that broke during the task stays `FaultyInMaintenance` (FR-12).

### 7.7 Alternative considered — Option B: pessimistic locking

`SELECT status FROM Equipment WHERE equipment_id = ? FOR UPDATE` inside an explicit transaction, followed by a status check, `UPDATE` and `commit()` / `rollback()`. This option is equally correct. Option A was chosen because the read and the decision are a single statement, there is no lock held while the dispatcher is looking at the screen, and the `version` column additionally detects stale screens (a client acting on data that changed after it was displayed).

---

## 8. Distributed Prototype

### 8.1 Components

| Artifact | Contents |
|---|---|
| `G06_Prototype_Server.jar` | Module `crisissync-server` (`server.*`, `ServerLauncher`, `ServerMonitorScreen.fxml`) + `crisissync-common` + `braude-ocsf-plus` 2.0.0 + MySQL Connector/J |
| `G06_Prototype_Client.jar` | Module `crisissync-client` (`client.*`, `ClientLauncher`, `ConnectionScreen.fxml`, `EquipmentScreen.fxml`) + `crisissync-common` + `braude-ocsf-plus` 2.0.0. No database driver |

Both are built with `maven-shade-plugin` and run on **BellSoft Liberica Full JDK 25 LTS**, which provides JavaFX (including FXML). There is no `org.openjfx` dependency. Each `Main-Class` is a plain launcher that does not extend `Application`, so `java -jar` works without module-path options. The design decisions behind the prototype are recorded in `docs/adr/` and the terms in `CONTEXT.md`.

### 8.2 Client (three concurrent instances)

- **Connection screen.** The user types the server IP address and port; `localhost` is never hard-coded. `ClientSessionController.connect(host, port)` opens the OCSF connection. The prototype has no log-in: of the model's `ConnectionScreen` only `hostField`, `portField` and `onConnectClicked()` are implemented (log-in is PBI-13, Assignment 3).
- **Equipment table.** A `TableView` shows the `Equipment` rows received from the server. `LOAD_EQUIPMENT` carries the type selected in `typeFilterCombo` (or `null` for all types), and the server filters in SQL (`WHERE equipment_type = ?`).
- **Update / reserve.** The user selects a row, chooses a new status from a closed `ComboBox` (`Available`, `Reserved`, `OutOfService`) and enters a new `current_station_id`. The request carries the row's `version`. The server sets `last_status_update = NOW()`.
- **Feedback.** A green confirmation appears on success. A red *Conflict Alert* appears only when the server rejects the request because of a race condition, after which the client reloads its table. Invalid input and missing items are shown with `showError`.
- **Live sync.** Every committed change is pushed with `sendToAllClients` as `EQUIPMENT_UPDATED` carrying the single updated `Equipment`. Each client replaces that row in its table, keeping the selection and the active type filter, with no Refresh button and no polling. All screen updates from network threads go through `Platform.runLater`.

### 8.3 Server Monitor (one instance)

- **Start / Stop.** The operator types the port and the MySQL URL, user and password (default URL `jdbc:mysql://localhost:3306/crisissync_proto`). **Start** creates the `DBConnector`, tests one connection and only then calls `listen()`; **Stop** stops the server.
- **Connected clients.** A table shows, for each client, its IP address, host name, status and time of last change. `onClientConnected()` sets `CONNECTED`; both a clean disconnect and `clientException()` reach `onClientDisconnected()` and set `DISCONNECTED` immediately. A reconnecting client reuses its `DISCONNECTED` row with the same IP, so the row returns to `CONNECTED`. The host name is resolved on a separate thread, so a slow reverse-DNS lookup never delays the client.
- **Concurrency and audit log.** A `ListView` shows one `AuditLogEntry.toLogLine()` per request, kept in memory: time, client ID, IP, the SQL with its row count, and the outcome: `Read` for a `SELECT` (blue), `LockWon` for an `UPDATE` that changed one row (green) and `BlockedByConflict` for an `UPDATE` that changed none (red).

### 8.4 Protocol

Every OCSF message is a `MessageEnvelope` of braude-ocsf-plus 2.0.0. Its payload is a `Serializable` object from `common.protocol` or `common.entity`:

| Direction | Message | Purpose |
|---|---|---|
| Client → Server | `MessageEnvelope.request(action, payload)`, sent with `EnhancedClient.sendRequest()` | `action` is a `RequestType`: `LOGIN`, `LOAD_EQUIPMENT`, `UPDATE_EQUIPMENT`, `RESERVE_PACKAGE`, `AUTO_ALLOCATE`, `CANCEL_TASK`, `COMPLETE_TASK`, `GET_SLA_REPORT`, `GENERATE_SLA_REPORT`, … The requester's ID and role are **not** part of the message; the server reads them from the session. The prototype registers handlers only for `LOAD_EQUIPMENT` (payload `EquipmentType` or `null`) and `UPDATE_EQUIPMENT` (payload `EquipmentUpdateRequest`); the other actions belong to Assignment 3 |
| Server → requesting client | `ok`, `conflict`, `notFound`, `badRequest`, `error` (status `ResponseStatus`) | the answer, matched to its request by `correlationId` |
| Server → all clients | `MessageEnvelope.push(action, payload)`, sent with `broadcast()` → `sendToAllClients()` | `action` is a `BroadcastType`: `EQUIPMENT_UPDATED`, `INCIDENT_UPDATED` (payload `IncidentUpdate`); `SLA_GENERATION_FAILED` is sent with `notifyAdministrators()` to the administrators' group only |

### 8.5 Status vocabulary

The domain model follows `REQUIREMENTS.md`. The prototype `Equipment` table uses the labels mandated by the assignment, mapped one-to-one:

| Domain enum `EquipmentStatus` | Prototype DB label |
|---|---|
| `Available` | `Available` |
| `ReservedForTask` | `Reserved` |
| `FaultyInMaintenance` | `OutOfService` |

Crew members use `CrewStatus` = `Available`, `ReservedForTask`, `Unavailable`.

---

## 9. Live Defense Test Scenario (4 Stations)

| Step | Action | Expected result |
|---|---|---|
| 1. Connections | Station 1 starts the server (connected to MySQL). Stations 2, 3 and 4 each start a client and connect to the server's IP and port. One client is then disconnected and reconnected. | The Monitor shows 3 × `CONNECTED`; the disconnected client switches immediately to `DISCONNECTED`, then back to `CONNECTED` |
| 2. READ | One client loads / filters the equipment table. | The server log shows the `SELECT`; the data appears on that client |
| 3. WRITE + live sync | One client updates an equipment item. | The server log shows the `UPDATE`; the two other clients refresh automatically; the change is visible in MySQL Workbench |
| 4. Race condition | All three clients see item 101 as `Available`, choose `Reserved` for stations 2, 3 and 4 respectively, and press **Update** simultaneously. | Exactly one client succeeds; the other two receive a Conflict Alert; all three screens converge to the state stored in MySQL; the server log lists the winner and the two blocked clients |

Before repeating step 4, item 101 is reset with `database/reset_race_demo.sql` (back to `Available`, version 1).

---

## 10. Build, Run and Repository Structure

### 10.1 Run

```bash
# Station 1 (server) - MySQL schema prepared beforehand with database/crisissync_proto.sql
java -jar G06_Prototype_Server.jar        # enter port + MySQL URL/user/password in the Monitor, press Start

# Stations 2-4 (clients)
java -jar G06_Prototype_Client.jar        # enter server IP and port, press Connect

# Build (any computer, no MySQL needed)
mvn clean package
# Also run the tests that need MySQL (race-condition and integration tests)
mvn verify -Pdb-tests
```

The server's database URL, user and password are typed on the Server Monitor screen and are never stored on disk, so a different MySQL password on the defense computer needs no rebuild. Clients have no database credentials. Allow Java through the Windows firewall on the server station on first run.

### 10.2 Repository layout

```text
CrisisSync/
├── pom.xml                 parent (packaging pom, Java 25)
├── braude-ocsf-plus/       course-provided 2.0.0, unchanged
├── crisissync-common/      common.entity, common.protocol
├── crisissync-server/      server.boundary, server.control, server.dao, ServerLauncher (+ MySQL Connector/J)
├── crisissync-client/      client.boundary, client.control, ClientLauncher
├── ARCHITECTURE.md
├── SPRINT_BACKLOG.md
├── CONTEXT.md              glossary of prototype terms
├── docs/adr/               architecture decision records
├── .gitignore
├── G06_Assignment2.vpp
├── database/
│   ├── crisissync_proto.sql
│   └── reset_race_demo.sql
└── diagrams/
    ├── puml/      01_activity_reservation.puml … 06_package.puml
    └── png/       exported from Visual Paradigm 18.1
```

`crisissync-common` exists once and both JARs are built from it, so the serialized classes are identical on the server and the clients. Only `crisissync-server` depends on MySQL. Tests that need MySQL are tagged `db` and run only with the `db-tests` profile.

### 10.3 Moodle submission

`G06_Assignment2.zip` contains exactly five files at the archive root (no nested folders): `G06_Assignment2.vpp`, `SPRINT_BACKLOG.md`, `ARCHITECTURE.md`, `G06_Prototype_Server.jar` and `G06_Prototype_Client.jar`. The GitHub repository link is pasted in the submission comments.

---

## 11. Conventions and Tooling

| Item | Choice |
|------------|---------------------------------------------------------------|
| Modeling | Visual Paradigm 18.1 (PlantUML import), UML 2.5, ECB |
| IDE / JDK | IntelliJ IDEA Ultimate, BellSoft Liberica Full JDK 25 LTS (JavaFX built in) |
| Communication | OCSF (Object Client-Server Framework) over TCP/IP |
| Persistence | MySQL, JDBC (`PreparedStatement` only), DAO layer |
| Version control | Git + GitHub (`.gitignore`: `.idea/`, `*.iml`, `target/`, `out/`, `*.class`, `*.vpp.bak`, `*.vpp.lck`) |
| Language | All model text, code, SQL and documentation are in professional English |
| AI assistance | AI tools were used, as the course permits, to draft PlantUML skeletons and SQL statements and to review edge cases against `REQUIREMENTS.md`. All submitted artifacts were reviewed and corrected by the team, which takes full responsibility for them |

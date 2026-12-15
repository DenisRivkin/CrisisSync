# CrisisSync — Product Backlog and Sprint Backlog (SCRUM)

**Group:** G06
**Course:** 61756 — Engineering Methods for Software Systems Development, ORT Braude College of Engineering
**Project:** CrisisSync — Assignment 2 (design + distributed prototype), planning through Assignment 3 (full build)

| # | Full name | Student ID | Academic email |
|---|---|---|---|
| 1 | Moriel Golbachar | 207580242 | moriel.golbachar@e.braude.ac.il |
| 2 | Asaf Shochat | 318736287 | asaf.shohat@e.braude.ac.il |
| 3 | Denis Zuravlov | 318547007 | denis.zuravlov@e.braude.ac.il |
| 4 | Yair Zaidsher | 206019747 | yair.zaidsher@e.braude.ac.il |

---

## 1. Team Roles and Areas of Responsibility

| Member | SCRUM role | Area of responsibility |
|---|---|---|
| **M1** — Moriel Golbachar | **Product Owner** | Architecture and UML model (Activity, ECB Class, Sequence, Package), requirements traceability, `ARCHITECTURE.md`; Server Monitor (`server.boundary`, `ServerMonitorController`), Maven build and JAR packaging |
| **M2** — Asaf Shochat | **Scrum Master** | MySQL schema, DAO layer, server `EquipmentController`, concurrency control (optimistic locking / race-condition prevention), race-condition test, DB verification |
| **M3** — Denis Zuravlov | Developer | `common.*`, OCSF+ server and client (`CrisisSyncServer`, `CrisisSyncClient`), protocol, `sendToAllClients` broadcast, client controllers, integration test |
| **M4** — Yair Zaidsher | Developer | JavaFX client boundary (FXML): connection screen (IP/port), `TableView` with type filter, update form, success / Conflict Alert feedback |

**Ceremonies.** Sprint Planning at the start of each weekly sprint (Thursday); a 15-minute stand-up every two days (online); Sprint Review and Retrospective at the end of each sprint. The Scrum Master updates this file after every review.

**Definition of Done.** Code or model element merged to `main` on GitHub through a reviewed commit; consistent with `REQUIREMENTS.md` and the UML model; English only; demonstrated on at least two stations, where relevant.

**Status legend.** `Done` = met the Definition of Done by the end of its sprint. `In review` = implemented and tested locally, waiting for its reviewed merge to `main`; set to `Done` once merged. `Carried over` = moved to a later sprint. `Planned` = not started yet; set to `Done` or `Carried over` at that sprint's review.

---

## 2. Product Backlog

Derived from the Use Cases and requirements of Assignment 1 (`REQUIREMENTS.md`) and from the CrisisSync project story. Priority: **M** = Must, **S** = Should, **C** = Could. Estimates are in hours.

### 2.1 Assignment 2 — design model and 4-station prototype

| ID | Backlog item | Source | Priority | Est. (h) |
|---|---|---|---|---|
| PBI-01 | Activity diagrams with swimlanes: Process 1 (reservation, completion, release) and Process 2 (SLA report) | UC46, UC47, UC55, UC36 | M | 10 |
| PBI-02 | Package diagram — layered architecture with `<<import>>` / `<<access>>`, acyclic | Assignment 2 §1.4 | M | 4 |
| PBI-03 | ECB Class diagram incl. OCSF, JavaFX, DAO/JDBC and Strategy pattern note | Assignment 2 §1.2 | M | 12 |
| PBI-04 | Sequence diagrams: reservation (4 `alt` scenarios incl. race condition) and SLA report | UC46, UC55, UC36 | M | 12 |
| PBI-05 | GitHub repository, `.gitignore`, Docs-as-Code skeleton | Assignment 2 §3.2 | M | 3 |
| PBI-06 | MySQL schema `crisissync_proto` and `Equipment` seed script (MySQL Workbench) | Assignment 2 §2.2 | M | 3 |
| PBI-07 | OCSF server + JavaFX Server Monitor (IP, host name, CONNECTED / DISCONNECTED, audit log) | Assignment 2 §2.3 | M | 12 |
| PBI-08 | `EquipmentDAO` with optimistic locking and Conflict response | FR-05, FR-08 | M | 10 |
| PBI-09 | Live synchronization via OCSF broadcast (`sendToAllClients`) | FR-14 | M | 6 |
| PBI-10 | JavaFX client: connection screen (IP + port), equipment `TableView`, update form, green / Conflict feedback | Assignment 2 §2.3 | M | 14 |
| PBI-11 | 4-station integration test and race-condition drill | FR-08, AT-07 | M | 6 |
| PBI-12 | Build JARs, export PNGs from Visual Paradigm, finalize `ARCHITECTURE.md`, ZIP | Assignment 2 submission | M | 5 |

### 2.2 Assignment 3 — full system build

| ID | Backlog item | Source | Priority | Est. (h) |
|---|---|---|---|---|
| PBI-13 | Log-in and server-side role-based authorization for the five user types | UC31, FR-21, NFR-04 | M | 10 |
| PBI-14 | TLS 1.2+ transport for client–server connections | NFR-05 | S | 6 |
| PBI-15 | Incident management: open, cancel (cascade), close with external billing adapter (stub / mock) | Project story | M | 14 |
| PBI-16 | Task tree (DAG) with predecessor editing, cycle detection and task state machine | Project story, FR-13 | M | 14 |
| PBI-17 | Manual package reservation in one SQL transaction, all-or-nothing, Conflict Alert with refresh | UC46, FR-01 – FR-08, NFR-06 | M | 16 |
| PBI-18 | Automatic allocation via `AllocationStrategy` (Nearest to Incident) with ≤ 2 alternative attempts | UC47, FR-09, FR-10 | M | 12 |
| PBI-19 | Task completion by the assigned Field Commander, resource release, faulty equipment, dependent unblocking | UC55, FR-11 – FR-13 | M | 10 |
| PBI-20 | Live incident status screens for Dispatcher and Field Commander (server push, accessible state labels) | UC48, UC51, FR-14, NFR-02, NFR-11 | M | 14 |
| PBI-21 | Audit log for every state change + read-only incident history for the System Administrator | FR-15, project story | M | 8 |
| PBI-22 | SLA report: monthly scheduler (00:05, day 1), on-demand past month, failure handling, no duplicates | UC36, FR-16 – FR-23, NFR-07 | M | 14 |
| PBI-23 | Resource-utilization report on an extensible report framework | UC36, project story | S | 10 |
| PBI-24 | Logistics Officer screens: equipment maintenance status, station transfers, crew availability | Project story | S | 10 |
| PBI-25 | Field Crew Member screens: shift readiness, assigned task details, real-time equipment fault report | Project story | S | 8 |
| PBI-26 | Data-loader utility (SQL / JSON / CSV) launched by the System Administrator | Project story, note 2 | S | 6 |
| PBI-27 | Persistence layer migration from JDBC DAOs to an ORM layer with pessimistic / optimistic locking | Project story | C | 12 |
| PBI-28 | Automated acceptance tests AT-01 – AT-27 (JUnit) and performance tests AT-28 – AT-30 | REQUIREMENTS.md §5 | M | 16 |
| PBI-29 | Usability tests AT-34 – AT-37 (UI-action counts, WCAG contrast) | NFR-08 – NFR-11 | S | 6 |
| PBI-30 | Assignment 3 packaging, user guide and final documentation | Assignment 3 | M | 6 |

---

## 3. Sprint Backlog

### Sprint 1 — 20.11 – 26.11

**Sprint Goal:** Activity and Package diagrams completed, ECB architecture defined, repository ready.

| Task | Description | PBI | Owner | Est. (h) | Status |
|---|---|---|---|---|---|
| T1.1 | Define actors, partitions and Activity diagrams for Process 1 and Process 2 | PBI-01 | M1 | 8 | Done |
| T1.2 | Draft Package diagram and layer dependencies | PBI-02 | M1 | 4 | Done |
| T1.3 | Create GitHub repository, `.gitignore` and Docs-as-Code structure | PBI-05 | M2 | 3 | Done |

### Sprint 2 — 27.11 – 03.12

**Sprint Goal:** ECB Class diagram with Design Pattern and both Sequence diagrams finalized and cross-checked; DB schema prepared.

| Task | Description | PBI | Owner | Est. (h) | Status |
|---|---|---|---|---|---|
| T2.1 | ECB Class diagram: entities, enums, focused controllers, OCSF / JavaFX / DAO infrastructure | PBI-03 | M1 | 8 | Done |
| T2.2 | Strategy pattern (`AllocationStrategy`) and Observer (`ClientView`, `MonitorView`) with diagram notes | PBI-03 | M1 | 3 | Done |
| T2.3 | Sequence diagram 1 — scenarios [a] success and [b] race condition | PBI-04 | M3 | 5 | Done |
| T2.4 | Sequence diagram 1 — scenarios [c] cancellation and [d] completion | PBI-04 | M4 | 4 | Done |
| T2.5 | Sequence diagram 2 — SLA generation and viewing for different months | PBI-04 | M2 | 4 | Done |
| T2.6 | Import PlantUML into Visual Paradigm 18.1 and polish layout, ECB icons and relationships (import done; layout of the Class and Package diagrams finished in T4.5) | PBI-01 – PBI-04 | M1 | 4 | Carried over |
| T2.7 | Cross-consistency review: every lifeline / message matches the Class diagram | PBI-03, PBI-04 | M2 | 2 | Done |
| T2.8 | SQL script `crisissync_proto.sql`; create schema in MySQL Workbench | PBI-06 | M2 | 3 | Done |

### Sprint 3 — 04.12 – 10.12

**Sprint Goal:** Working server with MySQL access through the DAO layer, OCSF protocol and race-condition prevention; client can connect by IP and port.

| Task | Description | PBI | Owner | Est. (h) | Status |
|---|---|---|---|---|---|
| T3.1 | `common.protocol` and `common.entity` classes (serializable messages, enums) | PBI-07 | M3 | 4 | Carried over |
| T3.2 | `CrisisSyncServer` (extends `EnhancedServer` of braude-ocsf-plus): routing, `clientConnected` / `clientDisconnected` / `clientException` | PBI-07 | M3 | 5 | Carried over |
| T3.3 | Server Monitor UI: connected-clients table and concurrency / audit `ListView` | PBI-07 | M1 | 5 | Carried over |
| T3.4 | `DBConnector` and `EquipmentDAO.findAll` (READ) | PBI-08 | M2 | 3 | Carried over |
| T3.5 | `EquipmentDAO.updateOptimistic` + `EquipmentController.updateEquipment` (Conflict path) | PBI-08 | M2 | 6 | Carried over |
| T3.6 | Concurrency unit test: N parallel threads update item 101 — exactly one succeeds | PBI-08 | M2 | 2 | Carried over |
| T3.7 | Client connection screen (IP + port, no hard-coded `localhost`) and `CrisisSyncClient` | PBI-10 | M4 | 4 | Carried over |
| T3.8 | Iterative refinement: align Class / Sequence diagrams with the implemented server code | PBI-03, PBI-04 | M1 | 3 | Carried over |

**Sprint 3 Review / Retrospective (10.12).** No prototype code was merged in Sprint 3: the team finished the UML model and settled the design decisions for the prototype (Maven multi-module build, FXML screens, no log-in, database credentials on the Monitor screen, single-row broadcast). These decisions were recorded on 13.12 as `docs/adr/0001`–`0008`. All Sprint 3 tasks are carried over to Sprint 4 (T4.0b – T4.0h; T3.8 is covered by T4.5) with the owners of the updated role table. Action: a working skeleton (`mvn clean package` on all four stations) is the first Sprint 4 deliverable.

### Sprint 4 — 11.12 – 17.12

**Sprint Goal:** Complete JavaFX client with live broadcast, verified on 4 stations; Assignment 2 submitted (deadline 17.12, 08:30) and defended.

| Task | Description | PBI | Owner | Est. (h) | Status |
|---|---|---|---|---|---|
| T4.0a | Maven multi-module skeleton (`braude-ocsf-plus`, `crisissync-common`, `-server`, `-client`), shade plugin, `db-tests` profile | PBI-05, PBI-12 | M1 | 3 | Done |
| T4.0b | `common.entity` / `common.protocol` classes (carried over T3.1) | PBI-07 | M3 | 4 | Done |
| T4.0c | `DBConnector`, `EquipmentDAO.findAll(filter)` / `findById` (carried over T3.4) | PBI-08 | M2 | 3 | Done |
| T4.0d | `EquipmentDAO.updateOptimistic` + server `EquipmentController` with audit entries and Conflict path (carried over T3.5) | PBI-08 | M2 | 6 | Done |
| T4.0e | Concurrency test on item 101, `@Tag("db")` (carried over T3.6) | PBI-08 | M2 | 2 | Done |
| T4.0f | `CrisisSyncServer` (extends `EnhancedServer`): handlers, hooks, `broadcast` → `sendToAllClients` (carried over T3.2) | PBI-07 | M3 | 5 | Done |
| T4.0g | Server Monitor: FXML screen, `ServerMonitorController`, DB fields, Start/Stop, client table, colored log (carried over T3.3) | PBI-07 | M1 | 6 | Done |
| T4.0h | `CrisisSyncClient`, `ClientSessionController` and FXML connection screen (carried over T3.7) | PBI-10 | M3, M4 | 4 | Done |
| T4.1 | Equipment `TableView`, type filter, update form (`ComboBox` status, station ID) | PBI-10 | M4 | 6 | Done |
| T4.2 | Green success message and red Conflict Alert dialogs | PBI-10 | M4 | 2 | Done |
| T4.3 | Broadcast after every committed update; client-side refresh without polling | PBI-09 | M3 | 5 | Done |
| T4.4 | 4-station LAN test: connect / disconnect, READ, WRITE + sync, race drill; verify in MySQL Workbench (run on 15.12 with the stations in different locations, connected over a Tailscale VPN) | PBI-11 | All | 6 | Done |
| T4.5 | Apply the class-diagram changes of ADR-0004 / ADR-0008 in Visual Paradigm; lay out the Class and Package diagrams (carried over T2.6); export all PNGs (incl. `03_class_ecb.png`, `06_package.png`); finalize documentation | PBI-12 | M1 | 3 | Done |
| T4.6 | Build `G06_Prototype_Server.jar` and `G06_Prototype_Client.jar`; create `G06_Assignment2.zip` (5 files) | PBI-12 | M1 | 2 | Done |
| T4.7 | Defense rehearsal: each member explains the model and code and performs a live change | — | All | 3 | Planned |

### Sprint 5 (forecast) — 18.12 – 24.12

**Sprint Goal:** Start the Assignment 3 build with authentication and the task-tree core.

| Task | Description | PBI | Owner | Est. (h) | Status |
|---|---|---|---|---|---|
| T5.1 | Log-in screen and server-side role checks | PBI-13 | M3 | 6 | Planned |
| T5.2 | Full relational schema (Incident, Task, TaskDependency, CrewMember, Equipment, SLAReport, AuditLog) | PBI-16 | M2 | 6 | Planned |
| T5.3 | Task DAG model with cycle detection | PBI-16 | M1 | 6 | Planned |
| T5.4 | Dispatcher incident-list screen skeleton | PBI-20 | M4 | 5 | Planned |

---

## 4. Capacity Summary (Sprints 1–4, planned hours)

| Member | Sprint 1 | Sprint 2 | Sprint 3 | Sprint 4 | Total (h) |
|---|---|---|---|---|---|
| M1 | 12 | 15 | (3, carried over) | 23 | 50 |
| M2 | 3 | 9 | (11, carried over) | 20 | 32 |
| M3 | 0 | 5 | (9, carried over) | 25 | 30 |
| M4 | 0 | 4 | (9, carried over) | 19 | 23 |

Sprint 3 hours are shown in brackets and are not added to the total, because those tasks were carried over and are counted again in Sprint 4 (T4.0a – T4.0h). T4.0h is shared equally by M3 and M4. The shared tasks T4.4 (6 h) and T4.7 (3 h) count fully for every member. T2.6 stays in Sprint 2: the import was done there, and only the layout of the Class and Package diagrams moved to T4.5. Actual hours and the final status of each task are recorded at every Sprint Review.

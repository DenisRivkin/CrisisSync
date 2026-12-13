# CrisisSync Prototype: Glossary

Terms used in the code, the UML model and the team discussions for the Assignment 2 prototype.
Code names follow `diagrams/puml/03_class_ecb.puml` (see `docs/adr/0001`).

| Term | Meaning | In code |
|---|---|---|
| Resource | Anything that can be reserved for a task. In the prototype it is only equipment | `common.entity.Resource` (abstract, `Serializable`): `resourceId`, `version` |
| Equipment | One row of the MySQL `Equipment` table | `common.entity.Equipment extends Resource`: `equipmentType`, `status`, `engineHours`, `lastStatusUpdate`, `currentStationId` |
| Station | The place where equipment is stationed. Not a table in the prototype | No class. The `Resource -- Station : is stationed at` association is realized by the `int currentStationId` field of `Equipment` |
| version | Optimistic-locking counter of an equipment row. Raised by 1 on every successful update | `Resource.version`, column `version` |
| Equipment status | Domain literal / DB and screen label: `Available` / `Available`, `ReservedForTask` / `Reserved`, `FaultyInMaintenance` / `OutOfService` | `common.entity.EquipmentStatus`. `dbLabel()` gives the label for SQL and for the `ComboBox` / `TableView` cell factories. The DAO maps a DB label back by looping over `values()` (no extra operation in the model) |
| Reserve | An update whose new status is `ReservedForTask`. Only a reserve adds `AND status = 'Available'` to the `UPDATE` | `EquipmentDAO.updateOptimistic(...)` |
| Type filter | The `EquipmentType` the user picked in `typeFilterCombo`, or `null` for all types. It travels as the payload of `LOAD_EQUIPMENT` and becomes `WHERE equipment_type = ?` in `EquipmentDAO.findAll(filter)` | `EquipmentClientController.loadEquipment(filter)` |
| Audit log line | One line per client request on the Server Monitor, in memory only (no `AuditLogDAO`, no table in the prototype). It shows the time, client ID, IP, action, outcome, the before and after state, and the SQL with its row count | `AuditLogEntry.toLogLine()` → `ServerMonitorController.logEvent(entry)` → `MonitorView.appendLogLine(line)` |
| Outcome | `Read` (SELECT, blue), `LockWon` (UPDATE changed 1 row, green), `BlockedByConflict` (UPDATE changed 0 rows, red). `Updated` and `Rejected` are not used in the prototype | `AuditOutcome` |
| expectedVersion | The `version` the client saw when the user pressed Update | `EquipmentUpdateRequest.expectedVersion` |

Not implemented in the prototype: `latitude` / `longitude` of `Resource` (the code is a subset of the model).

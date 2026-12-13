# ADR-0001: The ECB class diagram is the source of truth for prototype names

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

The Part B development plan proposed its own class names (`EquipmentView`, `DatabaseConfig`,
`JdbcEquipmentDAO`, `MessageType`, `ServerEventListener`, ...) and an `il.ac.braude.crisissync`
package prefix. The ECB class diagram (`diagrams/puml/03_class_ecb.puml`), the package diagram
(`06_package.puml`) and `ARCHITECTURE.md` use different names. At the defense the team must show
that the code matches the UML model.

## Decision

The prototype code is a **subset of the class diagram**. Every class, package, operation and
parameter name in the code is the name used in `03_class_ecb.puml`. Packages are the bare names
from the diagram and the assignment (`client.boundary`, `client.control`, `common.entity`,
`common.protocol`, `server.boundary`, `server.control`, `server.dao`), with no prefix.

Classes that the prototype does not need (`ReservationScreen`, `TaskDAO`, `AllocationStrategy`, ...)
are not implemented. A class is added to the code only if it is in the diagram. If an element is
truly missing, the diagram is changed first and the code second.

## Consequences

- The class table in the development plan is rewritten with the diagram names.
- At the defense, every source file can be pointed at in the diagram.
- Any later rename uses IntelliJ Refactor and updates the `.puml` and `.vpp` in the same commit.

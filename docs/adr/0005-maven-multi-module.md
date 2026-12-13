# ADR-0005: Maven multi-module build; MySQL tests only in a profile

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

`ARCHITECTURE.md` §10.2 shows two folders (`prototype-server/`, `prototype-client/`), each with its
own copy of `common` and `ocsf`. Two copies of a `Serializable` class drift apart and break
deserialization. The course lecture (05-Architecture-Design, slide 26) splits the system into
Client, `common` (entity DTOs + protocol) and Server + DB, with braude-ocsf-plus as a reused
component. The course ships braude-ocsf-plus 2.0.0 as a Maven module (`il.ac.braude:braude-ocsf-plus:2.0.0`).
The Exercise 5 integration test connects to a real MySQL during every `mvn package`.

## Decision

```
G06-CrisisSync/
├── pom.xml                  parent, <packaging>pom</packaging>, Java 25
├── braude-ocsf-plus/        copied unchanged from the course (2.0.0)
├── crisissync-common/       common.entity, common.protocol
├── crisissync-server/       server.boundary, server.control, server.dao, ServerLauncher; MySQL Connector/J
└── crisissync-client/       client.boundary, client.control, ClientLauncher
```

- No `org.openjfx` dependency at all, as in Exercise 6: JavaFX (including `javafx.fxml`) comes from
  BellSoft Liberica Full JDK 25 at compile time and at run time. Optional libraries such as AtlantaFX
  exclude `org.openjfx:*`.
- `maven-shade-plugin` in the server and client modules builds `G06_Prototype_Server.jar` and
  `G06_Prototype_Client.jar`. Each main class is a plain launcher that does not extend `Application`.
- Tests that need MySQL are marked `@Tag("db")`. Surefire excludes the tag by default, and the
  `db-tests` profile (`mvn verify -Pdb-tests`) includes it. `mvn clean package` works on any computer.

## Consequences

- `ARCHITECTURE.md` §8.1 and §10.2 are rewritten to show this layout.
- Only `crisissync-server` depends on MySQL, so the client JAR does not contain the driver.

# CrisisSync — Assignment 1, Part B

## Requirements, Traceability Matrix and Acceptance Tests

**Group:** G6

| Full name | Student ID | Academic email |
|---|---|---|
| Moriel Golbachar | 207580242 | moriel.golbachar@e.braude.ac.il |
| Denis Zuravlov |318547007 | denis.zuravlov@e.braude.ac.il |
| Yair Zaidsher |206019747 | Yair.Zaidsher@e.braude.ac.il |
| Asaf Shohat|3158736287 | Asaf.shohat@e.braude.ac.il |

## 1. Scope, terminology and model references

This document covers **only** the two operations required for Assignment 1, Part B:

1. Reserve a resource package for a task, including reporting task completion.
2. Generate a timeliness and service-level (SLA) report.

### 1.1 Related Use Cases

The following Use Cases are defined in the Part A Use Case model.

| Use Case ID | Use Case name | Actor / responsibility |
|---|---|---|
| `UC31` | Log In | Authenticates system users and their roles |
| `UC36` | Generate management reports | System Administrator; automatic trigger by System Clock (scheduler) |
| `UC46` | Reserve resources | Dispatcher; task resource reservation |
| `UC47` | Automatically reserve resources | Dispatcher; automatically selects a package (`<<extend>>` of `UC46`) |
| `UC48` | View incident live status | Dispatcher; incident and task status updates |
| `UC51` | View Commanded Incidents and Tasks | Field Commander; assigned task information and live updates |
| `UC55` | Close Task | Field Commander; task completion and resource release |

### 1.2 Domain rules used by the requirements

- Task states: `Blocked`, `Ready`, `Active`, `Completed` and `Cancelled`; the final states are `Completed` and `Cancelled`.
- A task is reservable only when it is `Ready` and **all** predecessor tasks are `Completed`.
- A resource is an individual crew member or equipment item; each resource may be assigned to **at most one** task at any time.
- A complete package matches the task's specified personnel roles and equipment types/quantities and contains **exactly one Field Commander**.
- Crew statuses: `Available`, `Reserved for Task`, `Unavailable`. Equipment statuses: `Available`, `Reserved for Task`, `Faulty/In Maintenance`.
- A Field Commander is both a user and a crew resource. Reservation for a task does **not** disable that user's access to the system.
- A faulty equipment item is **not** made `Available` by task completion; its maintenance status is managed by the Logistics Manager.
- All status changes originate on the server. The relational SQL database is the authoritative source of reservation state.

### 1.3 SLA reporting rules

The following rules define how monthly SLA reports are calculated and tested:

1. **Eligible incident:** An incident with at least one task, all tasks in a final state, and an incident status other than `Cancelled`. An incident awaiting external billing approval is eligible once its tasks are final.
2. **SLA end time:** The latest time at which a task of the incident entered `Completed` or `Cancelled`.
3. **Reporting month:** The calendar month of the SLA end time, using the server time zone `Asia/Jerusalem`. Durations are calculated from timestamp instants, including across month boundaries.
4. **SLA duration:** `(last task finalization time - incident opening time)` in minutes. The report displays the arithmetic mean for each incident type, rounded to two decimal places.
5. **Empty groups:** An incident type with no eligible incidents has count `0` and average `N/A`.
6. **Monthly generation:** The previous calendar month's report is generated at 00:05 on the first day of the next month, local server time. An authorized System Administrator may generate a report for any past month.
7. **Automatic allocation:** Under the `Nearest to Incident` criterion, suitable resources are ranked by distance to the incident and then by ascending resource ID to resolve ties.

## 2. Functional requirements (FR)

All functional requirements use **shall** and identify an observable system behavior.

### 2.1 Operation 1 — Reserve resource package and report task completion

| ID | Requirement |
|---|---|
| **FR-01** | The system **shall** reject a resource-package reservation unless the task is in `Ready` state and every predecessor task is `Completed`, without changing the task or any resource state. |
| **FR-02** | The system **shall** reject a package that does not match the task's required resource roles/types and quantities, or does not contain exactly one Field Commander, without changing any task or resource state. |
| **FR-03** | The system **shall** reject the entire reservation if any requested resource is not `Available`, including unavailable crew, faulty equipment and resources already reserved for another task. |
| **FR-04** | The system **shall** prevent a Field Commander reserved for one task from being reserved for another task, without restricting that Commander's ability to log in, view the assigned task and report its completion. |
| **FR-05** | The system **shall** perform each manual or automatic package reservation in one SQL transaction that locks the requested resource rows, validates availability and commits all resource assignments together with the task's transition from `Ready` to `Active`. |
| **FR-06** | If a reservation cannot be committed, the system **shall** roll back the entire transaction, leaving the task `Ready` and leaving all resources of the requested package unmodified. |
| **FR-07** | Following a failed reservation, the system **shall** display the conflicting resource ID and current status to the Dispatcher and refresh the displayed resource states from the server. |
| **FR-08** | For concurrent reservation requests sharing a resource, the system **shall** commit at most one assignment of that resource and reject competing reservations without leaving partial packages. |
| **FR-09** | The system **shall** allow a Dispatcher to request automatic allocation using a selected ranking criterion and shall choose a complete package of currently available resources that satisfies the task's specified roles/types. |
| **FR-10** | If an automatically selected resource is lost to a concurrent reservation, the system **shall** try the next-ranked available resource of the same role/type without another Dispatcher request, for at most two alternative attempts; when no complete alternative package is available, it shall leave the task `Ready` without partial reservations. |
| **FR-11** | The system **shall** accept a completion report only from the Field Commander assigned to an `Active` task; reports from other users or for a task in any other state shall be rejected without changing task or resource states. |
| **FR-12** | On an accepted completion report, the system **shall** set the task to `Completed`, record the completion timestamp and release its reserved resources in one database transaction, returning non-faulty resources to `Available` while keeping equipment already marked `Faulty/In Maintenance` in that status. |
| **FR-13** | After task completion, the system **shall** change a dependent task from `Blocked` to `Ready` if and only if **all** that dependent task's predecessors are `Completed`; otherwise it shall remain `Blocked`. |
| **FR-14** | The system **shall** push task-state and resource-status changes caused by reservation or completion to all connected stations displaying the affected incident, without client polling. |
| **FR-15** | The system **shall** record each committed task-state transition and resource-status change in an audit log with an event timestamp, actor/user ID (or `SYSTEM`), affected entity ID, previous state and new state. |

### 2.2 Operation 2 — Generate timeliness and SLA report

| ID | Requirement |
|---|---|
| **FR-16** | The system **shall** automatically generate and store the SLA report for the preceding calendar month at 00:05 server local time on the first day of each month. |
| **FR-17** | The system **shall** allow a System Administrator to generate and view an SLA report for any selected past calendar month and shall reject the current month or a future month without generating a report. |
| **FR-18** | For each of the five incident types, the system **shall** calculate the mean elapsed minutes from incident opening to the latest finalization of an incident task for eligible incidents assigned to the selected month and display the count and mean rounded to two decimal places. |
| **FR-19** | The system **shall** include in the SLA calculation only eligible incidents as defined in Section 1.3, regardless of whether external billing has been approved or rejected. |
| **FR-20** | For each incident type with no eligible incidents in the selected reporting month, the system **shall** display incident count `0` and mean duration `N/A`. |
| **FR-21** | The system **shall** permit only authenticated users with the `System Administrator` role to manually generate or view SLA reports and shall reject requests from all other users at the server, including requests that bypass the GUI. Automatic monthly report generation by the internal scheduler (FR-16) is not a human-user request and is not restricted by this role check. |
| **FR-22** | If SLA report generation fails, the system **shall** display a generation-failure notice to the System Administrator without publishing a partial report or changing incident, task, or resource records. |
| **FR-23** | Following a failed scheduled report generation, the system **shall** allow an authenticated System Administrator to generate the report for that past month on demand after service is restored. |

## 3. Non-functional requirements (NFR)

Performance tests use a reference environment with a server containing **4 CPU cores and 16 GB RAM**, a relational SQL database, and client stations connected through a **1 Gbps LAN**. Test loads and sample sizes are defined in the corresponding acceptance scenarios.

| ID | Attribute | Measurable requirement |
|---|---|---|
| **NFR-01** | Performance — reservation | With **20 concurrently active Dispatcher clients**, **1,000 registered resources** and **100 independent reservation requests**, the system **shall** display a success/rejection result within **2.0 seconds** for at least **95 of 100** requests. |
| **NFR-02** | Performance — live updates | With **50 connected clients** displaying the affected incident, the system **shall** deliver and display at least **95%** of **100 × 50** pushed task/resource updates within **1.0 second** after their database commits. |
| **NFR-03** | Performance — reporting | With **10,000 eligible historical incidents** and **100** on-demand report requests, the system **shall** display a completed SLA report within **5.0 seconds** for at least **95** requests. |
| **NFR-04** | Security — authorization | Server-side role/assignment checks **shall** reject **100% of 100 unauthorized attempts each** to reserve resources, report task completion, generate an SLA report and view an SLA report, with **zero** unauthorized state changes or report disclosures. |
| **NFR-05** | Security — transport | The system **shall** use **TLS 1.2 or higher** for **100% of 20 successful client–server connections** and reject **100% of 20** connections that support only TLS 1.1 or lower or unencrypted TCP. |
| **NFR-06** | Reliability — atomic rollback | When a database exception is injected after the first resource update but before reservation commit, the system **shall** roll back within **3.0 seconds** in **100 of 100 isolated trials**, leaving **zero partially reserved packages**; a new valid reservation after the fault is cleared shall succeed. |
| **NFR-07** | Reliability — report integrity | In **100** simulated report-generation failures before completion, the system **shall** store **0** partial reports and modify **0** existing incident, task, or resource records. After the database is restored, an authorized manual generation request shall produce **1** complete report for the selected month without duplicate report records. |
| **NFR-08** | Usability — Dispatcher | In a test with **10 Dispatchers** who received at most **30 minutes of training**, at least **9** **shall** reserve a valid four-resource package from the task-details screen within **90 seconds** and at most **6 UI actions**. |
| **NFR-09** | Usability — Field Commander | In a test with **10 Field Commanders** who received at most **30 minutes of training**, at least **9** **shall** report completion of an assigned `Active` task within **30 seconds** and at most **3 UI actions**, including confirmation. |
| **NFR-10** | Usability — reporting | From the home screen, the System Administrator **shall** reach and generate an on-demand report for a past month using at most **4 UI actions**, including selecting the report month. |
| **NFR-11** | Usability — state visibility | All **5** task states **shall** have a visible text label in addition to color, and task-state text **shall** meet a contrast ratio of at least **4.5:1** against its background (WCAG 2.1 AA normal-text criterion). |

For NFR-08 to NFR-10, a **UI action** means one intentional click, tap, selection or confirmation; typing a value into a single control counts as one action. Each participant starts from the screen stated in the test.

## 4. Requirements traceability matrix (RTM)

Each requirement is mapped to an implementing Use Case and to **one or more test IDs** that occur verbatim in the BDD scenarios. A single test may verify several requirements.

| Requirement | Type | Use Case(s) | Acceptance test ID(s) |
|---|---|---|---|
| FR-01 | FR | UC46, UC47 | AT-01 |
| FR-02 | FR | UC46, UC47 | AT-02 |
| FR-03 | FR | UC46, UC47 | AT-03 |
| FR-04 | FR | UC46, UC51, UC55 | AT-04 |
| FR-05 | FR | UC46, UC47 | AT-05, AT-07 |
| FR-06 | FR | UC46, UC47 | AT-06, AT-07 |
| FR-07 | FR | UC46, UC48 | AT-06, AT-07 |
| FR-08 | FR | UC46, UC47 | AT-07 |
| FR-09 | FR | UC47 | AT-08 |
| FR-10 | FR | UC47 | AT-09, AT-10 |
| FR-11 | FR | UC55 | AT-11, AT-12, AT-13 |
| FR-12 | FR | UC55 | AT-11, AT-14 |
| FR-13 | FR | UC55 | AT-11, AT-15 |
| FR-14 | FR | UC46, UC48, UC51, UC55 | AT-16, AT-29 |
| FR-15 | FR | UC46, UC55 | AT-17 |
| FR-16 | FR | UC36 | AT-18 |
| FR-17 | FR | UC36 | AT-19, AT-20, AT-27 |
| FR-18 | FR | UC36 | AT-21, AT-22 |
| FR-19 | FR | UC36 | AT-21, AT-23 |
| FR-20 | FR | UC36 | AT-24 |
| FR-21 | FR | UC36, UC31 | AT-25, AT-31 |
| FR-22 | FR | UC36 | AT-26 |
| FR-23 | FR | UC36 | AT-27 |
| NFR-01 | Performance | UC46 | AT-28 |
| NFR-02 | Performance | UC46, UC48, UC51, UC55 | AT-29 |
| NFR-03 | Performance | UC36 | AT-30 |
| NFR-04 | Security | UC31, UC46, UC55, UC36 | AT-31 |
| NFR-05 | Security | UC31, UC46, UC55, UC36 | AT-32 |
| NFR-06 | Reliability | UC46, UC47 | AT-33 |
| NFR-07 | Reliability | UC36 | AT-26, AT-27 |
| NFR-08 | Usability | UC46 | AT-34 |
| NFR-09 | Usability | UC55 | AT-35 |
| NFR-10 | Usability | UC36 | AT-36 |
| NFR-11 | Usability | UC48, UC51 | AT-37 |

## 5. BDD acceptance tests (Given–When–Then)

Each acceptance test has a unique `AT` identifier and follows Given–When–Then syntax. Unless explicitly stated, scenarios use independent test data.

### 5.1 Resource package reservation and task completion

```gherkin
Feature: Resource package reservation and task completion

  @AT-01 @FR-01
  Scenario Outline: AT-01 - A task is not eligible for resource reservation
    Given task "T-01" is in state "<state>"
    And its predecessor task is in state "<predecessor>"
    And all resources of its required package are Available
    When a Dispatcher requests reservation of the complete package for "T-01"
    Then the server shall reject the request
    And "T-01" shall remain in state "<state>"
    And no resource status shall change

    Examples:
      | state     | predecessor |
      | Blocked   | Active      |
      | Active    | Completed   |
      | Completed | Completed   |
      | Cancelled | Completed   |

  @AT-02 @FR-02
  Scenario Outline: AT-02 - Incomplete or invalid resource package is rejected
    Given task "T-02" is Ready and requires one Field Commander, one Medic and one Ambulance
    And all selected resources are Available
    When the Dispatcher requests a package with "<contents>"
    Then the system shall reject the package with reason "<reason>"
    And task "T-02" shall remain Ready
    And all selected resources shall remain Available

    Examples:
      | contents                                                   | reason               |
      | Medic M-01, Ambulance A-01                                 | No Field Commander   |
      | Commander C-01, Commander C-02, Medic M-01, Ambulance A-01 | Two Field Commanders |
      | Commander C-01, Medic M-01                                 | Missing Ambulance    |
      | Commander C-01, Medic M-01, Bulldozer B-01                 | Wrong equipment type |

  @AT-03 @FR-03
  Scenario Outline: AT-03 - An unavailable resource blocks the whole reservation
    Given task "T-03" is Ready and requires a valid package including "<resource>"
    And "<resource>" has status "<status>"
    And every other required resource is Available
    When the Dispatcher attempts to reserve the complete package
    Then the system shall reject the reservation
    And the task shall remain Ready
    And none of the other resources shall become Reserved for Task

    Examples:
      | resource       | status                |
      | Medic M-03     | Unavailable           |
      | Bulldozer B-03 | Faulty/In Maintenance |
      | Commander C-03 | Reserved for Task     |

  @AT-04 @FR-04
  Scenario: AT-04 - A reserved Field Commander remains a system user
    Given Field Commander "C-04" is reserved for Active task "T-04"
    And another task "T-05" is Ready
    When a Dispatcher requests a package for "T-05" containing "C-04"
    Then the reservation for "T-05" shall be rejected without changing "T-04"
    And "C-04" shall remain reserved only for "T-04"
    And "C-04" shall still be able to log in, view "T-04" and submit its completion report

  @AT-05 @FR-05
  Scenario: AT-05 - A complete available package is reserved atomically
    Given task "T-06" is Ready and all predecessor tasks are Completed
    And Commander "C-06", Medic "M-06" and Ambulance "A-06" are Available
    And the task requires exactly these three resource roles and types
    When a Dispatcher confirms the reservation of these resources for "T-06"
    Then the server shall lock the requested resource rows inside one SQL transaction
    And the transaction shall commit reservations for all three resources for "T-06"
    And task "T-06" shall become Active in that transaction
    And no other task shall be assigned any of these resources

  @AT-06 @FR-06 @FR-07
  Scenario: AT-06 - A failed reservation rolls back and refreshes a stale Dispatcher screen
    Given task "T-07" is Ready and requires Commander "C-07", Medic "M-07" and Ambulance "A-07"
    And "C-07" and "A-07" are Available
    And "M-07" is Unavailable in the database but still appears Available on the Dispatcher's screen
    When the Dispatcher confirms reservation of all three resources
    Then the system shall roll back the entire reservation
    And task "T-07" shall remain Ready
    And "C-07" and "A-07" shall remain Available
    And the Dispatcher shall receive an error identifying "M-07" and status Unavailable
    And the Dispatcher's screen shall refresh to display "M-07" as Unavailable
    And the Dispatcher shall be able to select a different available Medic and retry

  @AT-07 @FR-05 @FR-06 @FR-07 @FR-08
  Scenario: AT-07 - Concurrent Dispatchers cannot reserve the same bulldozer twice
    Given 10 Dispatcher stations each have a different Ready task
    And each task requests a complete package containing available bulldozer "B-07"
    And all other package resources are available and distinct between the tasks
    When all 10 Dispatchers confirm their requests concurrently
    Then exactly one transaction shall commit and assign "B-07" to one Active task
    And the other 9 transactions shall roll back without partial reservations
    And each unsuccessful Dispatcher shall see a conflict message and refreshed resource status
    And "B-07" shall be assigned to exactly one task

  @AT-08 @FR-09
  Scenario: AT-08 - Automatic allocation uses the chosen ranking criterion
    Given task "T-08" is Ready and needs a Commander, a Medic and an Ambulance
    And the selected criterion is "Nearest to Incident"
    And the nearest Available matching resources are "C-08", "M-08" and "A-08"
    And every other available resource of each required role or type is farther away
    When the Dispatcher requests automatic allocation for "T-08"
    Then the system shall reserve "C-08", "M-08" and "A-08" as one complete package
    And "T-08" shall become Active
    And the Dispatcher shall see the selected resources

  @AT-09 @FR-10
  Scenario: AT-09 - Automatic allocation recovers from a concurrent conflict
    Given tasks "T-09" and "T-10" are Ready and need a Bulldozer in their packages
    And "B-09" is the top-ranked bulldozer for both tasks
    And "B-10" is the next-ranked Available bulldozer
    And both tasks have distinct available resources for their other package roles
    When the two Dispatchers request automatic allocation concurrently
    Then one task shall reserve "B-09"
    And the other task shall automatically retry with "B-10" without another Dispatcher request
    And both tasks shall become Active with complete, non-overlapping packages

  @AT-10 @FR-10
  Scenario: AT-10 - Automatic allocation stops safely when no alternatives remain
    Given task "T-11" is Ready and requires a Bulldozer
    And the initial selected Bulldozer is reserved by another transaction before commit
    And at most two next-ranked candidates exist and neither can be reserved
    And there is no other Available Bulldozer in the resource pool
    When the Dispatcher requests automatic allocation for "T-11"
    Then the system shall make no more than two alternative attempts
    And "T-11" shall remain Ready
    And no resource from the incomplete package shall be reserved
    And the Dispatcher shall receive an allocation-failed message

  @AT-11 @FR-11 @FR-12 @FR-13
  Scenario: AT-11 - Assigned Field Commander completes a task successfully
    Given task "T-12" is Active and assigned to logged-in Commander "C-12"
    And "C-12" is reserved as the Field Commander resource for "T-12"
    And Medic "M-12" and Ambulance "A-12" are reserved for "T-12"
    And dependent task "T-13" is Blocked and depends only on "T-12"
    When "C-12" reports completion of "T-12"
    Then the completion report shall be accepted
    And "T-12" shall become Completed with a recorded completion timestamp
    And "C-12", "M-12" and "A-12" shall become Available in the same transaction
    And "T-13" shall become Ready

  @AT-12 @FR-11
  Scenario: AT-12 - Another Field Commander cannot complete an Active task
    Given task "T-14" is Active and assigned to Field Commander "C-14"
    And another Field Commander "C-99" is authenticated
    When "C-99" submits a completion request for "T-14" directly to the server
    Then the server shall reject the request
    And "T-14" shall remain Active
    And no resource status shall change

  @AT-13 @FR-11
  Scenario Outline: AT-13 - A task outside Active state cannot be completed
    Given task "T-14" is in state "<state>"
    And Field Commander "C-14" is authenticated
    When "C-14" submits a completion request for "T-14" directly to the server
    Then the server shall reject the request because the task is not Active
    And "T-14" shall remain in state "<state>"
    And no resource status shall change

    Examples:
      | state     |
      | Blocked   |
      | Ready     |
      | Completed |
      | Cancelled |

  @AT-14 @FR-12
  Scenario: AT-14 - Completing a task does not restore faulty equipment
    Given task "T-15" is Active with Commander "C-15" and equipment "B-15"
    And equipment "B-15" was reported Faulty/In Maintenance during the task
    And "C-15" is logged in and assigned to "T-15"
    When "C-15" reports completion of "T-15"
    Then "T-15" shall become Completed
    And "C-15" shall become Available
    And "B-15" shall remain Faulty/In Maintenance
    And "B-15" shall not be reservable for another task

  @AT-15 @FR-13
  Scenario: AT-15 - A dependent task becomes Ready only after all predecessors complete
    Given task "T-16" is Active
    And task "T-17" is Blocked and depends only on "T-16"
    And task "T-18" is Blocked and depends on "T-16" and Active task "T-19"
    When the assigned Field Commander reports completion of "T-16"
    Then "T-17" shall become Ready
    And "T-18" shall remain Blocked

  @AT-16 @FR-14
  Scenario: AT-16 - Updated task and resource states are pushed without polling
    Given two Dispatcher stations and the assigned Commander station display incident "E-15"
    And task "T-20" of "E-15" is Active with Ambulance "A-20" reserved
    And no client uses periodic polling for task or resource changes
    When the assigned Commander reports completion of "T-20"
    Then all three displayed incident screens shall show "T-20" as Completed
    And all three displayed screens shall show "A-20" as Available
    And the screens shall have received the updates through server push, not polling

  @AT-17 @FR-15
  Scenario: AT-17 - Every committed state change is traceable in the audit log
    Given task "T-21" is Ready and its three required resources are Available
    When a Dispatcher reserves its complete resource package
    And its assigned Field Commander reports completion
    Then the audit log shall include the Ready-to-Active and Active-to-Completed transitions of "T-21"
    And the audit log shall include each resource's Available-to-Reserved and Reserved-to-Available transitions
    And every entry shall contain timestamp, actor ID, entity ID, previous state and new state
    And the number of committed task/resource state changes shall equal the number of corresponding audit entries
```

### 5.2 Timeliness and SLA report generation

```gherkin
Feature: Timeliness and SLA reporting

  @AT-18 @FR-16
  Scenario: AT-18 - Automatic generation runs after month end
    Given the server time zone is Asia/Jerusalem
    And the system clock reads 2026-12-01 00:04:59
    And eligible incidents for November 2026 exist
    When the clock reaches 2026-12-01 00:05:00
    Then the system shall generate and store the November 2026 SLA report
    And the stored report shall identify its reporting month and generation timestamp
    And an authorized System Administrator shall be able to view it

  @AT-19 @FR-17
  Scenario: AT-19 - An Administrator generates a past-month report on demand
    Given the server month is December 2026
    And an authenticated System Administrator is on the report screen
    When the Administrator requests an SLA report for October 2026
    Then the system shall generate and display the October 2026 report

  @AT-20 @FR-17
  Scenario Outline: AT-20 - Current and future months are rejected
    Given the current server month is December 2026
    And an authenticated System Administrator is on the report screen
    When the Administrator requests a report for "<month>"
    Then the system shall reject the request as not a past month
    And no report for "<month>" shall be generated

    Examples:
      | month         |
      | December 2026 |
      | January 2027  |

  @AT-21 @FR-18 @FR-19
  Scenario: AT-21 - SLA averages are grouped correctly by incident type
    Given the October 2026 test dataset contains these incidents:
      | Incident | Type              | Opened           | Last task final  | Incident status         |
      | E-201    | Fire              | 2026-10-03 08:00 | 2026-10-03 12:00 | Closed                  |
      | E-202    | Fire              | 2026-10-10 10:00 | 2026-10-10 16:00 | Open (billing rejected) |
      | E-203    | Building Collapse | 2026-10-15 06:00 | 2026-10-16 06:00 | Closed                  |
      | E-204    | Road Accident     | 2026-09-30 22:00 | 2026-10-01 02:30 | Closed                  |
    And every task of these four incidents is in a final state
    And the System Administrator is authenticated
    When the Administrator generates the October 2026 SLA report
    Then the report shall show these results:
      | Incident type     | Count | Mean minutes |
      | Fire              | 2     | 300.00       |
      | Building Collapse | 1     | 1440.00      |
      | Road Accident     | 1     | 270.00       |
    And the billing-rejected incident "E-202" shall be included

  @AT-22 @FR-18
  Scenario: AT-22 - A cross-month incident belongs to its finalization month
    Given Road Accident incident "E-205" opened on October 31 2026 at 20:00
    And its last task reached Completed on November 1 2026 at 01:00
    And all its tasks are final and the incident is not Cancelled
    And an authenticated System Administrator is viewing the report screen
    When the Administrator generates the October and November 2026 SLA reports
    Then "E-205" shall not appear in the October 2026 calculation
    And "E-205" shall contribute 300.00 minutes to the November 2026 Road Accident calculation

  @AT-23 @FR-19
  Scenario: AT-23 - Cancelled and unfinished incidents are excluded
    Given Fire incident "E-206" was cancelled in November 2026, 10 minutes after it was opened
    And Hazmat Leak incident "E-207" still has an Active task
    And "E-207" still has no last-task finalization timestamp
    And an authenticated System Administrator is on the report screen
    When the Administrator generates the November 2026 SLA report
    Then neither "E-206" nor "E-207" shall be counted in any incident-type average

  @AT-24 @FR-20
  Scenario: AT-24 - A valid past month with no eligible incidents shows N/A
    Given the server month is December 2026
    And no incident of any of the five types is eligible for November 2026
    And an authenticated System Administrator is on the report screen
    When the Administrator generates the November 2026 SLA report
    Then the report shall be displayed without a calculation error
    And each of the five incident-type rows shall display count 0 and mean N/A

  @AT-25 @FR-21
  Scenario Outline: AT-25 - Non-Administrators cannot generate or view reports
    Given user "<user>" has role "<role>" and is logged in
    When the user directly requests "<operation>" through a crafted OCSF message that bypasses the GUI
    Then the server shall reject the request with Access Denied
    And no SLA report shall be disclosed to that user
    And no report shall be generated by that request

    Examples:
      | user | role              | operation                    |
      | D-01 | Dispatcher        | Generate October 2026 report |
      | D-01 | Dispatcher        | View October 2026 report     |
      | C-01 | Field Commander   | View October 2026 report     |
      | L-01 | Logistics Manager | Generate October 2026 report |
      | F-01 | Field Crew Member | View October 2026 report     |

  @AT-26 @FR-22 @NFR-07
  Scenario: AT-26 - A report-generation failure preserves operational records
    Given the November 2026 SLA report is scheduled for December 1, 2026 at 00:05
    And the report database will become unavailable during generation
    And the test dataset contains unchanged incident, task, and resource records
    When the scheduled generation is attempted and fails in 100 isolated trials
    Then the system shall display a generation-failure notice to the System Administrator in each trial
    And zero partial November 2026 SLA reports shall be stored across the 100 trials
    And zero incident, task, or resource records shall be changed by those failed attempts

  @AT-27 @FR-17 @FR-23 @NFR-07
  Scenario: AT-27 - The Administrator generates the missing report after recovery
    Given scheduled generation of the November 2026 SLA report has failed
    And no complete November 2026 SLA report exists
    And the database connection has been restored
    And an authenticated System Administrator is on the reports screen
    When the Administrator requests generation of the November 2026 SLA report
    Then one complete November 2026 SLA report shall be generated and available to view
    And no duplicate or partial report shall be stored
    And incident, task, and resource records shall remain unchanged
```

### 5.3 Measurable non-functional acceptance tests

```gherkin
Feature: Measurable quality attributes of the two operations

  @AT-28 @NFR-01
  Scenario: AT-28 - Reservation response times meet the performance target
    Given the reference server and 1 Gbps LAN are in use
    And the database contains 1,000 resources
    And 20 Dispatcher clients have separate Ready tasks and non-overlapping resource packages
    When the clients execute 100 total reservations while 20 clients are active concurrently
    Then at least 95 of the 100 requests shall display success or rejection within 2.0 seconds of confirmation

  @AT-29 @FR-14 @NFR-02
  Scenario: AT-29 - Server push latency meets the performance target
    Given 50 connected clients display the same incident
    And 100 committed state changes are generated for that incident
    When the server pushes each committed change to all 50 clients
    Then at least 4,750 of the 5,000 update deliveries shall be displayed within 1.0 second after commit
    And every client shall receive each change without polling

  @AT-30 @NFR-03
  Scenario: AT-30 - On-demand SLA report generation meets the performance target
    Given the reference server and 1 Gbps LAN are in use
    And the database contains 10,000 eligible historical incidents
    And an authenticated System Administrator has selected a past reporting month
    When the Administrator requests the report 100 times and response times are recorded
    Then at least 95 of the 100 reports shall be displayed within 5.0 seconds

  @AT-31 @FR-21 @NFR-04
  Scenario: AT-31 - Server authorization rejects unauthorized requests for all operations
    Given the test clients can send requests directly to the server without using the GUI
    And test identities are authenticated but do not have permission for the target action
    When the clients send 100 unauthorized reservation requests
    And 100 unauthorized task-completion requests
    And 100 unauthorized SLA-generation requests
    And 100 unauthorized SLA-view requests
    Then all 400 requests shall be rejected by the server
    And zero unauthorized task or resource changes shall occur
    And zero SLA reports shall be disclosed to unauthorized clients

  @AT-32 @NFR-05
  Scenario: AT-32 - Client connections require approved TLS versions
    Given 20 client connections offer TLS 1.2 or higher
    And 20 other client connections offer only TLS 1.1 or lower or unencrypted TCP
    When all 40 clients attempt to connect
    Then all 20 supported connections shall negotiate TLS 1.2 or higher
    And all 20 unsupported or unencrypted connections shall be rejected

  @AT-33 @NFR-06
  Scenario: AT-33 - An injected database failure rolls back and allows retry
    Given each isolated trial starts with a Ready task and three Available package resources
    And the database is configured to raise an exception after the first resource update before commit
    When the Dispatcher performs 100 isolated reservation attempts with the injected failure
    And the database fault is then removed and a valid reservation is submitted
    Then each of the 100 failed transactions shall have rolled back within 3.0 seconds
    And after every failed transaction the task shall have remained Ready with all three resources Available
    And zero partial packages shall remain after the failure trials
    And the new valid reservation shall commit successfully

  @AT-34 @NFR-08
  Scenario: AT-34 - Dispatchers can reserve a package within the usability target
    Given 10 Dispatchers have each received no more than 30 minutes of training
    And each starts on a task-details screen for a Ready task with four Available required resources
    When each Dispatcher manually reserves the complete package
    Then at least 9 of the 10 Dispatchers shall finish within 90 seconds
    And each of those 9 shall use no more than 6 UI actions

  @AT-35 @NFR-09
  Scenario: AT-35 - Commanders can report completion within the usability target
    Given 10 Field Commanders have each received no more than 30 minutes of training
    And each starts on the details screen of an Active task assigned to that Commander
    When each Commander reports completion and confirms the action
    Then at least 9 of the 10 Commanders shall finish within 30 seconds
    And each of those 9 shall use no more than 3 UI actions, including confirmation

  @AT-36 @NFR-10
  Scenario: AT-36 - The Administrator can open a past-month report in four actions
    Given an authenticated System Administrator starts from the home screen
    When the Administrator selects Reports, selects SLA Report, selects a past month and selects Generate
    Then the selected past-month SLA report shall be displayed
    And the Administrator shall have used no more than 4 UI actions

  @AT-37 @NFR-11
  Scenario: AT-37 - All task states have accessible text labels
    Given the task-status screen displays a task in each of the five possible states
    When each displayed state is inspected using a WCAG contrast checker
    Then all 5 states shall have a visible textual state label in addition to their color
    And every task-state label shall have a text-to-background contrast ratio of at least 4.5:1
```

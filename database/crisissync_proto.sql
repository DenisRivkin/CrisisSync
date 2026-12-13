-- =====================================================================
-- CrisisSync - Group G06 - Assignment 2 prototype
-- Schema preparation script. Run ONCE in MySQL Workbench before the demo
-- (the prototype code never creates or alters the schema).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS crisissync_proto;
USE crisissync_proto;

CREATE TABLE Equipment (
    equipment_id       INT PRIMARY KEY,                -- unique equipment item ID
    equipment_type     VARCHAR(50) NOT NULL,           -- Ambulance, FireTruck, Bulldozer, DecontaminationTent, Generator
    status             VARCHAR(30) NOT NULL,           -- Available, Reserved, OutOfService
    current_station_id INT NOT NULL,                   -- station where the item is currently placed
    engine_hours       INT NOT NULL,                   -- accumulated engine hours
    last_status_update DATETIME NOT NULL,              -- set by the server to NOW() on every update
    version            INT NOT NULL DEFAULT 1          -- optimistic-locking counter (race-condition prevention)
);

INSERT INTO Equipment VALUES
(101, 'Ambulance',           'Available',    1, 420,  NOW(), 1),
(102, 'FireTruck',           'Available',    1, 890,  NOW(), 1),
(103, 'Bulldozer',           'OutOfService', 2, 1540, NOW(), 1),
(104, 'DecontaminationTent', 'Available',    3, 110,  NOW(), 1),
(105, 'Generator',           'Reserved',     2, 630,  NOW(), 1);

-- ---------------------------------------------------------------------
-- Demo helpers (run manually in MySQL Workbench during the defense)
-- ---------------------------------------------------------------------
-- Verify the state after a WRITE or after the race-condition drill:
--   SELECT * FROM Equipment ORDER BY equipment_id;
--
-- Reset item 101 before repeating the race-condition drill:
--   UPDATE Equipment
--      SET status = 'Available', current_station_id = 1,
--          last_status_update = NOW(), version = 1
--    WHERE equipment_id = 101;

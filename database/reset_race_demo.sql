-- =====================================================================
-- CrisisSync - Group G06 - reset item 101 before every race-condition drill
-- (defense step 4). Run in MySQL Workbench.
-- =====================================================================
USE crisissync_proto;

UPDATE Equipment
   SET status = 'Available', current_station_id = 1,
       last_status_update = NOW(), version = 1
 WHERE equipment_id = 101;

SELECT * FROM Equipment ORDER BY equipment_id;

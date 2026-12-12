-- ForgeMS drop policy cleanup
--
-- 152-drop-data.sql contains the v83 per-monster drop table and is intentionally
-- left intact.  This migration removes only the five custom global injections
-- that were added by ForgeMS in 151-global-drop-data.sql.  Quest drops,
-- equipment, normal scrolls, consumables, skill books, and mob-specific v83
-- drops are not touched here; they must remain data-driven and quest-safe.

START TRANSACTION;

DELETE FROM drop_data_global
WHERE continent = -1
  AND itemid IN (4031865, 4031866, 4001126, 2049100, 2340000);

COMMIT;

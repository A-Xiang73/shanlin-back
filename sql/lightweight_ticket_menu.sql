-- Lightweight local ticket system menu trim.
-- Run this against the copied local database, not the original production data.
-- Current local copy name: shanlin_ticket_local
-- If menu names show as ???? after database copy/import, run:
-- source E:/dev/project/shanlin-base/sql/fix_ticket_local_menu_names.sql

-- Hide monitor, developer tools, external link, and non-core system menus.
UPDATE sys_menu
SET visible = '1'
WHERE menu_id IN (
  2, 3, 4,
  103, 104, 105, 106, 107, 108,
  109, 110, 111, 112, 113, 114, 115, 116, 117,
  500, 501
);

UPDATE sys_menu
SET visible = '1'
WHERE parent_id IN (
  103, 104, 105, 106, 107, 108,
  109, 110, 111, 112, 113, 114, 115, 116, 117,
  500, 501
);

-- Keep these visible:
-- system/user, system/role, system/menu
-- system/warehouse, system/stock, system/goods
-- system/summary, system/region, system/customer, system/bill, system/statistics/customer

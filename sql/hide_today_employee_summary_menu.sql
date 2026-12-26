-- 隐藏并停用「今日员工汇总」菜单
UPDATE sys_menu
SET visible = '1', status = '1', update_time = NOW()
WHERE menu_id = 2018 OR (menu_name = '今日员工汇总' AND path = 'summary');

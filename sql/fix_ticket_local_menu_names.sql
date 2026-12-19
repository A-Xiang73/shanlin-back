-- Fix menu names in the copied local ticket database.
-- This file must be sourced by mysql with --default-character-set=utf8mb4.

UPDATE sys_menu SET menu_name='系统管理' WHERE menu_id=1;
UPDATE sys_menu SET menu_name='系统监控' WHERE menu_id=2;
UPDATE sys_menu SET menu_name='系统工具' WHERE menu_id=3;
UPDATE sys_menu SET menu_name='若依官网' WHERE menu_id=4;
UPDATE sys_menu SET menu_name='业务管理' WHERE menu_id=5;

UPDATE sys_menu SET menu_name='用户管理' WHERE menu_id=100;
UPDATE sys_menu SET menu_name='角色管理' WHERE menu_id=101;
UPDATE sys_menu SET menu_name='菜单管理' WHERE menu_id=102;
UPDATE sys_menu SET menu_name='部门管理' WHERE menu_id=103;
UPDATE sys_menu SET menu_name='岗位管理' WHERE menu_id=104;
UPDATE sys_menu SET menu_name='字典管理' WHERE menu_id=105;
UPDATE sys_menu SET menu_name='参数设置' WHERE menu_id=106;
UPDATE sys_menu SET menu_name='通知公告' WHERE menu_id=107;
UPDATE sys_menu SET menu_name='日志管理' WHERE menu_id=108;

UPDATE sys_menu SET menu_name='在线用户' WHERE menu_id=109;
UPDATE sys_menu SET menu_name='定时任务' WHERE menu_id=110;
UPDATE sys_menu SET menu_name='数据监控' WHERE menu_id=111;
UPDATE sys_menu SET menu_name='服务监控' WHERE menu_id=112;
UPDATE sys_menu SET menu_name='缓存监控' WHERE menu_id=113;
UPDATE sys_menu SET menu_name='缓存列表' WHERE menu_id=114;

UPDATE sys_menu SET menu_name='表单构建' WHERE menu_id=115;
UPDATE sys_menu SET menu_name='代码生成' WHERE menu_id=116;
UPDATE sys_menu SET menu_name='系统接口' WHERE menu_id=117;

UPDATE sys_menu SET menu_name='操作日志' WHERE menu_id=500;
UPDATE sys_menu SET menu_name='登录日志' WHERE menu_id=501;

UPDATE sys_menu SET menu_name='仓库出入库' WHERE menu_id=2000;
UPDATE sys_menu SET menu_name='库存管理' WHERE menu_id=2006;
UPDATE sys_menu SET menu_name='商品管理' WHERE menu_id=2012;
UPDATE sys_menu SET menu_name='今日员工汇总' WHERE menu_id=2018;
UPDATE sys_menu SET menu_name='区域管理' WHERE menu_id=2060;
UPDATE sys_menu SET menu_name='商家管理' WHERE menu_id=2066;
UPDATE sys_menu SET menu_name='票据台账' WHERE menu_id=2072;
UPDATE sys_menu SET menu_name='数据统计' WHERE menu_id=2078;

UPDATE sys_menu SET menu_name='仓库查询' WHERE menu_id=2001;
UPDATE sys_menu SET menu_name='仓库新增' WHERE menu_id=2002;
UPDATE sys_menu SET menu_name='仓库修改' WHERE menu_id=2003;
UPDATE sys_menu SET menu_name='仓库删除' WHERE menu_id=2004;
UPDATE sys_menu SET menu_name='仓库导出' WHERE menu_id=2005;

UPDATE sys_menu SET menu_name='库存查询' WHERE menu_id=2007;
UPDATE sys_menu SET menu_name='库存新增' WHERE menu_id=2008;
UPDATE sys_menu SET menu_name='库存修改' WHERE menu_id=2009;
UPDATE sys_menu SET menu_name='库存删除' WHERE menu_id=2010;
UPDATE sys_menu SET menu_name='库存导出' WHERE menu_id=2011;

UPDATE sys_menu SET menu_name='商品查询' WHERE menu_id=2013;
UPDATE sys_menu SET menu_name='商品新增' WHERE menu_id=2014;
UPDATE sys_menu SET menu_name='商品修改' WHERE menu_id=2015;
UPDATE sys_menu SET menu_name='商品删除' WHERE menu_id=2016;
UPDATE sys_menu SET menu_name='商品导出' WHERE menu_id=2017;

UPDATE sys_menu SET menu_name='汇总查询' WHERE menu_id=2019;
UPDATE sys_menu SET menu_name='汇总新增' WHERE menu_id=2020;
UPDATE sys_menu SET menu_name='汇总修改' WHERE menu_id=2021;
UPDATE sys_menu SET menu_name='汇总删除' WHERE menu_id=2022;
UPDATE sys_menu SET menu_name='汇总导出' WHERE menu_id=2023;

UPDATE sys_menu SET menu_name='区域查询' WHERE menu_id=2061;
UPDATE sys_menu SET menu_name='区域新增' WHERE menu_id=2062;
UPDATE sys_menu SET menu_name='区域修改' WHERE menu_id=2063;
UPDATE sys_menu SET menu_name='区域删除' WHERE menu_id=2064;
UPDATE sys_menu SET menu_name='区域导出' WHERE menu_id=2065;

UPDATE sys_menu SET menu_name='商家查询' WHERE menu_id=2067;
UPDATE sys_menu SET menu_name='商家新增' WHERE menu_id=2068;
UPDATE sys_menu SET menu_name='商家修改' WHERE menu_id=2069;
UPDATE sys_menu SET menu_name='商家删除' WHERE menu_id=2070;
UPDATE sys_menu SET menu_name='商家导出' WHERE menu_id=2071;

UPDATE sys_menu SET menu_name='票据查询' WHERE menu_id=2073;
UPDATE sys_menu SET menu_name='票据新增' WHERE menu_id=2074;
UPDATE sys_menu SET menu_name='票据修改' WHERE menu_id=2075;
UPDATE sys_menu SET menu_name='票据删除' WHERE menu_id=2076;
UPDATE sys_menu SET menu_name='票据导出' WHERE menu_id=2077;

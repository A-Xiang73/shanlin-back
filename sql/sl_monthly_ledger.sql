-- 月度经营总账明细表（对应 Excel《汇总》页，《每日汇总》由其聚合实时计算）
CREATE TABLE IF NOT EXISTS `sl_monthly_ledger` (
  `id`                   bigint         NOT NULL COMMENT '主键ID(雪花)',
  `ledger_book`          varchar(64)    NOT NULL DEFAULT '宜宾' COMMENT '账套/分部(如: 宜宾, 泸州)',
  `ledger_month`         char(7)        NOT NULL COMMENT '所属账期(yyyy-MM, 如 2026-11)',
  `biz_date`             date           NOT NULL COMMENT '业务日期(yyyy-MM-dd)',
  `entry_type`           varchar(32)    NOT NULL COMMENT '类型: OPENING期初 / SALE员工销售 / TICKET_CLEAR商家消票 / EXTRA_INCOME额外收款 / CASH_OUT资金转出开支 / TRANSFER内部互转 / STOCK_IN采购入库 / STOCK_ADJUST盘库报损',
  `subject_name`         varchar(128)   NOT NULL COMMENT '名称/摘要(员工名、商家名、事由如转王/入库等)',
  `employee_id`          bigint         DEFAULT NULL COMMENT '关联员工ID(可选, sys_user.user_id)',
  `customer_id`          bigint         DEFAULT NULL COMMENT '关联商家ID(可选, sl_customer.id)',
  `cash_amount`          decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '现金',
  `wechat_amount`        decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '微信',
  `cash_wechat_total`    decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '现金+微信(后端自动计算)',
  `ticket_count`         int            NOT NULL DEFAULT 0    COMMENT '票张数(开票为正, 消票为负)',
  `ticket_amount`        decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '票钱(开票为正, 消票为负)',
  `out_weight`           decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '出库重量(斤)',
  `in_weight`            decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '入库/退回重量(斤)',
  `sold_weight`          decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '卖出重量(斤)',
  `weight_error`         decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '误差(员工销售自动算=出库-入库-卖出)',
  `stock_change`         decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '库存变动(销售=入库-出库; 期初/入库/盘库直接记录)',
  `damaged_sold_weight`  decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '损蛋卖出(斤)',
  `no_commission_weight` decimal(12,2)  NOT NULL DEFAULT 0.00 COMMENT '不计入提成好蛋(斤)',
  `purchase_boxes`       int            NOT NULL DEFAULT 0    COMMENT '进货数量(件数)',
  `source_type`          varchar(32)    DEFAULT 'MANUAL'      COMMENT '来源: MANUAL手工 / EXCEL导入 / SUMMARY同步 / BILL同步',
  `source_ref_id`        varchar(64)    DEFAULT NULL          COMMENT '来源关联ID(防重复同步)',
  `sort_order`           int            NOT NULL DEFAULT 0    COMMENT '同日排序号',
  `remark`               varchar(512)   DEFAULT NULL          COMMENT '备注',
  `create_by`            varchar(64)    DEFAULT NULL          COMMENT '创建者',
  `create_time`          datetime       DEFAULT NULL          COMMENT '创建时间',
  `update_by`            varchar(64)    DEFAULT NULL          COMMENT '更新者',
  `update_time`          datetime       DEFAULT NULL          COMMENT '更新时间',
  `deleted`              tinyint        NOT NULL DEFAULT 0    COMMENT '逻辑删除(0正常 1删除)',
  PRIMARY KEY (`id`),
  KEY `idx_book_month_date` (`ledger_book`, `ledger_month`, `biz_date`, `deleted`),
  KEY `idx_entry_type` (`entry_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='月度经营总账明细表';

-- 菜单与按钮权限（业务管理 parent_id = 5）
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
VALUES (2080, '月度经营账本', 5, 2, 'ledger', 'system/ledger/index', '', '', 1, 0, 'C', '0', '0', 'system:ledger:list', 'money', 'admin', NOW(), '月度经营账本（汇总与每日汇总）')
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`), `visible` = '0', `status` = '0', `component` = VALUES(`component`), `perms` = VALUES(`perms`);

INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
VALUES
  (2081, '账本查询', 2080, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'system:ledger:query',  '#', 'admin', NOW(), ''),
  (2082, '账本新增', 2080, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'system:ledger:add',    '#', 'admin', NOW(), ''),
  (2083, '账本修改', 2080, 3, '#', '', '', '', 1, 0, 'F', '0', '0', 'system:ledger:edit',   '#', 'admin', NOW(), ''),
  (2084, '账本删除', 2080, 4, '#', '', '', '', 1, 0, 'F', '0', '0', 'system:ledger:remove', '#', 'admin', NOW(), ''),
  (2085, '账本导入', 2080, 5, '#', '', '', '', 1, 0, 'F', '0', '0', 'system:ledger:import', '#', 'admin', NOW(), ''),
  (2086, '账本导出', 2080, 6, '#', '', '', '', 1, 0, 'F', '0', '0', 'system:ledger:export', '#', 'admin', NOW(), '')
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`), `perms` = VALUES(`perms`);

INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
VALUES (2, 2080), (2, 2081), (2, 2082), (2, 2083), (2, 2084), (2, 2085), (2, 2086);

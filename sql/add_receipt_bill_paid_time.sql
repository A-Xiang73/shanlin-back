-- 为票据台账表 sl_receipt_bill 增加打款/结算时间字段，用于「商家月度总览」精确追踪打款日期
ALTER TABLE sl_receipt_bill
  ADD COLUMN paid_time datetime DEFAULT NULL COMMENT '打款/结算时间' AFTER out_ticket_time;

-- 历史已结算票据回填打款时间与实收金额
UPDATE sl_receipt_bill
SET paid_time = COALESCE(update_time, out_ticket_time),
    paid_amount = CASE WHEN IFNULL(paid_amount, 0) = 0 THEN amount ELSE paid_amount END
WHERE status = 2 AND paid_time IS NULL;

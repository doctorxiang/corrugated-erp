-- 财务模块升级脚本（适用于已初始化过的旧库）
-- 全新部署无需执行：init.sql 已包含本模块
-- 执行：mysql -u erp -p corrugated_erp < sql/V2__finance.sql
USE `corrugated_erp`;
SET NAMES utf8mb4;

DROP TABLE IF EXISTS `fin_ar`;
CREATE TABLE `fin_ar` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `ar_no` VARCHAR(32) NOT NULL COMMENT '应收单号',
  `customer_id` BIGINT NOT NULL,
  `sale_order_id` BIGINT DEFAULT NULL COMMENT '来源销售订单',
  `source_type` VARCHAR(16) NOT NULL DEFAULT 'manual' COMMENT 'sale销售生成 manual手工',
  `amount` DECIMAL(14,2) NOT NULL COMMENT '应收金额',
  `received_amount` DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '已收金额',
  `balance` DECIMAL(14,2) NOT NULL COMMENT '未收余额',
  `due_date` DATE DEFAULT NULL COMMENT '到期日',
  `status` VARCHAR(16) NOT NULL DEFAULT 'unpaid' COMMENT 'unpaid/partial/paid',
  `remark` VARCHAR(256) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ar_no` (`ar_no`),
  KEY `idx_ar_customer` (`customer_id`),
  KEY `idx_ar_order` (`sale_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应收账款';

DROP TABLE IF EXISTS `fin_ap`;
CREATE TABLE `fin_ap` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `ap_no` VARCHAR(32) NOT NULL COMMENT '应付单号',
  `supplier_id` BIGINT NOT NULL,
  `purchase_order_id` BIGINT DEFAULT NULL COMMENT '来源采购订单',
  `source_type` VARCHAR(16) NOT NULL DEFAULT 'manual' COMMENT 'purchase采购生成 manual手工',
  `amount` DECIMAL(14,2) NOT NULL COMMENT '应付金额',
  `paid_amount` DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '已付金额',
  `balance` DECIMAL(14,2) NOT NULL COMMENT '未付余额',
  `due_date` DATE DEFAULT NULL COMMENT '到期日',
  `status` VARCHAR(16) NOT NULL DEFAULT 'unpaid' COMMENT 'unpaid/partial/paid',
  `remark` VARCHAR(256) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ap_no` (`ap_no`),
  KEY `idx_ap_supplier` (`supplier_id`),
  KEY `idx_ap_order` (`purchase_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应付账款';

DROP TABLE IF EXISTS `fin_payment`;
CREATE TABLE `fin_payment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `payment_no` VARCHAR(32) NOT NULL COMMENT '收付款单号',
  `direction` VARCHAR(8) NOT NULL COMMENT 'in收款 out付款',
  `partner_id` BIGINT NOT NULL COMMENT '客户或供应商ID',
  `partner_type` VARCHAR(16) NOT NULL COMMENT 'customer/supplier',
  `amount` DECIMAL(14,2) NOT NULL,
  `pay_date` DATE NOT NULL,
  `method` VARCHAR(16) NOT NULL DEFAULT 'bank' COMMENT 'bank银行 cash现金 acceptance承兑',
  `ref_type` VARCHAR(8) NOT NULL DEFAULT 'ar' COMMENT 'ar/ap',
  `ref_id` BIGINT DEFAULT NULL COMMENT '对应应收/应付ID',
  `remark` VARCHAR(256) DEFAULT NULL,
  `operator` VARCHAR(32) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_no` (`payment_no`),
  KEY `idx_payment_direction` (`direction`,`pay_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收付款流水';

DROP TABLE IF EXISTS `fin_expense`;
CREATE TABLE `fin_expense` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `expense_no` VARCHAR(32) NOT NULL COMMENT '费用单号',
  `category` VARCHAR(32) NOT NULL COMMENT 'office办公 travel差旅 transport运输 repair维修 other其他',
  `amount` DECIMAL(14,2) NOT NULL,
  `expense_date` DATE NOT NULL,
  `department` VARCHAR(64) DEFAULT NULL,
  `pay_method` VARCHAR(16) DEFAULT 'bank',
  `remark` VARCHAR(256) DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/approved',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_expense_no` (`expense_no`),
  KEY `idx_expense_date` (`expense_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='费用管理';

-- 为存量销售订单补生成应收（仅在不存在时插入）
INSERT INTO `fin_ar` (`ar_no`,`customer_id`,`sale_order_id`,`source_type`,`amount`,`received_amount`,`balance`,`due_date`,`status`,`remark`)
SELECT CONCAT('AR', so.id), so.customer_id, so.id, 'sale', so.total_amount, 0, so.total_amount,
       DATE_ADD(COALESCE(so.delivery_date, so.order_date), INTERVAL 30 DAY), 'unpaid', CONCAT('销售订单', so.order_no, '自动生成')
FROM `sale_order` so
WHERE so.total_amount > 0
  AND NOT EXISTS (SELECT 1 FROM `fin_ar` a WHERE a.sale_order_id = so.id AND a.source_type = 'sale');

-- 为已入库采购订单补生成应付
INSERT INTO `fin_ap` (`ap_no`,`supplier_id`,`purchase_order_id`,`source_type`,`amount`,`paid_amount`,`balance`,`due_date`,`status`,`remark`)
SELECT CONCAT('AP', po.id), po.supplier_id, po.id, 'purchase', po.amount, 0, po.amount,
       DATE_ADD(po.order_date, INTERVAL 30 DAY), 'unpaid', CONCAT('采购订单', po.order_no, '自动生成')
FROM `purchase_order` po
WHERE po.amount > 0 AND po.status = 'done'
  AND NOT EXISTS (SELECT 1 FROM `fin_ap` a WHERE a.purchase_order_id = po.id AND a.source_type = 'purchase');

SELECT '财务模块升级完成' AS result;

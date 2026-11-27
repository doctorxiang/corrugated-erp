-- 瓦楞纸 ERP 建表脚本 (MySQL 8.0)
-- 容器首次启动时自动执行
CREATE DATABASE IF NOT EXISTS `corrugated_erp` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `corrugated_erp`;

SET NAMES utf8mb4;

-- 系统用户
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL COMMENT '登录账号',
  `password` VARCHAR(128) NOT NULL COMMENT 'BCrypt密码',
  `real_name` VARCHAR(64) DEFAULT NULL COMMENT '姓名',
  `role` VARCHAR(32) NOT NULL DEFAULT 'user' COMMENT '角色: admin/user',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

-- 客户 / 供应商
DROP TABLE IF EXISTS `base_partner`;
CREATE TABLE `base_partner` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `type` VARCHAR(16) NOT NULL COMMENT 'customer客户 supplier供应商',
  `name` VARCHAR(128) NOT NULL,
  `contact` VARCHAR(64) DEFAULT NULL,
  `phone` VARCHAR(32) DEFAULT NULL,
  `address` VARCHAR(256) DEFAULT NULL,
  `credit_limit` DECIMAL(14,2) DEFAULT 0 COMMENT '信用额度',
  `status` TINYINT NOT NULL DEFAULT 1,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户与供应商';

-- 原纸品类（规格主数据）
DROP TABLE IF EXISTS `base_paper`;
CREATE TABLE `base_paper` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `paper_code` VARCHAR(32) NOT NULL COMMENT '原纸编码',
  `paper_name` VARCHAR(128) NOT NULL COMMENT '名称，如 180g 牛卡纸',
  `paper_type` VARCHAR(16) NOT NULL COMMENT '类型: face面纸 core瓦楞芯纸 liner里纸',
  `grammage` DECIMAL(8,2) NOT NULL COMMENT '克重 g/m2',
  `width_mm` INT NOT NULL COMMENT '幅宽 mm',
  `unit_price_ton` DECIMAL(12,2) NOT NULL COMMENT '吨价(元/吨)',
  `supplier_id` BIGINT DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_paper_code` (`paper_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原纸品类主数据';

-- 产品（纸板/纸箱规格）
DROP TABLE IF EXISTS `base_product`;
CREATE TABLE `base_product` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `product_code` VARCHAR(32) NOT NULL,
  `product_name` VARCHAR(128) NOT NULL,
  `category` VARCHAR(16) NOT NULL COMMENT 'sheet纸板 carton纸箱',
  `flute` VARCHAR(4) NOT NULL COMMENT '楞型 A/B/C/E/BC',
  `ply` TINYINT NOT NULL COMMENT '层数 3/5/7',
  `face_grammage` DECIMAL(8,2) NOT NULL COMMENT '面纸克重',
  `core_grammage` DECIMAL(8,2) NOT NULL COMMENT '瓦楞/芯纸克重',
  `liner_grammage` DECIMAL(8,2) NOT NULL COMMENT '里纸克重',
  `length_mm` INT DEFAULT NULL COMMENT '长(纸箱)',
  `width_mm` INT DEFAULT NULL COMMENT '宽',
  `height_mm` INT DEFAULT NULL COMMENT '高',
  `print_colors` TINYINT DEFAULT 0 COMMENT '印刷色数',
  `status` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_code` (`product_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品规格主数据';

-- 计价规则
DROP TABLE IF EXISTS `pricing_rule`;
CREATE TABLE `pricing_rule` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `flute` VARCHAR(4) NOT NULL COMMENT '楞型',
  `ply` TINYINT NOT NULL COMMENT '层数',
  `flute_coefficient` DECIMAL(8,4) NOT NULL COMMENT '楞型系数(换算米重)',
  `waste_rate` DECIMAL(6,4) NOT NULL DEFAULT 0.0500 COMMENT '损耗率',
  `processing_fee_m2` DECIMAL(10,4) NOT NULL DEFAULT 0 COMMENT '加工费 元/m2',
  `print_fee_per_color` DECIMAL(10,4) NOT NULL DEFAULT 0 COMMENT '每色印刷费 元/m2',
  `remark` VARCHAR(128) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_flute_ply` (`flute`,`ply`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='规格计价规则';

-- 销售订单
DROP TABLE IF EXISTS `sale_order`;
CREATE TABLE `sale_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(32) NOT NULL COMMENT '订单号',
  `customer_id` BIGINT NOT NULL,
  `order_date` DATE NOT NULL,
  `delivery_date` DATE DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/ordered/producing/done',
  `total_amount` DECIMAL(14,2) DEFAULT 0,
  `remark` VARCHAR(256) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售订单';

DROP TABLE IF EXISTS `sale_order_item`;
CREATE TABLE `sale_order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `quantity` DECIMAL(14,2) NOT NULL COMMENT '数量(纸板m2 / 纸箱个)',
  `unit` VARCHAR(8) NOT NULL COMMENT 'm2 或 pcs',
  `unit_price` DECIMAL(12,4) NOT NULL COMMENT '单价',
  `amount` DECIMAL(14,2) NOT NULL COMMENT '金额',
  `price_type` VARCHAR(8) NOT NULL DEFAULT 'm2' COMMENT '计价方式 m2/ton/pcs',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售订单明细';

-- 原纸卷
DROP TABLE IF EXISTS `paper_roll`;
CREATE TABLE `paper_roll` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `roll_no` VARCHAR(32) NOT NULL COMMENT '卷号',
  `paper_id` BIGINT NOT NULL,
  `supplier_id` BIGINT DEFAULT NULL,
  `batch_no` VARCHAR(64) DEFAULT NULL COMMENT '批次',
  `width_mm` INT NOT NULL COMMENT '幅宽mm',
  `full_length_m` DECIMAL(12,2) NOT NULL COMMENT '初始长度(米)',
  `remain_length_m` DECIMAL(12,2) NOT NULL COMMENT '剩余长度(米)',
  `weight_kg` DECIMAL(12,2) DEFAULT 0 COMMENT '卷重kg',
  `is_remnant` TINYINT NOT NULL DEFAULT 0 COMMENT '是否余卷 1是',
  `location` VARCHAR(64) DEFAULT NULL COMMENT '库位',
  `status` VARCHAR(16) NOT NULL DEFAULT 'in_stock' COMMENT 'in_stock/using/used',
  `in_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_roll_no` (`roll_no`),
  KEY `idx_paper_status` (`paper_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原纸卷(含余料)';

-- 采购订单
DROP TABLE IF EXISTS `purchase_order`;
CREATE TABLE `purchase_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(32) NOT NULL,
  `supplier_id` BIGINT NOT NULL,
  `paper_id` BIGINT NOT NULL,
  `quantity_ton` DECIMAL(12,3) NOT NULL,
  `unit_price_ton` DECIMAL(12,2) NOT NULL,
  `amount` DECIMAL(14,2) NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'pending',
  `order_date` DATE NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_po_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单';

-- 生产排程
DROP TABLE IF EXISTS `production_plan`;
CREATE TABLE `production_plan` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `plan_no` VARCHAR(32) NOT NULL COMMENT '排程单号',
  `plan_date` DATE NOT NULL COMMENT '生产日期',
  `machine` VARCHAR(32) NOT NULL DEFAULT '瓦楞机1线' COMMENT '机台',
  `status` VARCHAR(16) NOT NULL DEFAULT 'planned' COMMENT 'planned/running/done',
  `total_changeovers` INT DEFAULT 0 COMMENT '换单次数(引擎计算)',
  `estimated_waste_m` DECIMAL(12,2) DEFAULT 0 COMMENT '预计损耗米数(引擎计算)',
  `algorithm` VARCHAR(32) DEFAULT 'cluster' COMMENT '排产算法',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_plan_no` (`plan_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产排程主表';

DROP TABLE IF EXISTS `production_task`;
CREATE TABLE `production_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `plan_id` BIGINT NOT NULL,
  `seq` INT NOT NULL COMMENT '排产顺序',
  `sale_order_item_id` BIGINT DEFAULT NULL,
  `product_id` BIGINT NOT NULL,
  `flute` VARCHAR(4) NOT NULL,
  `quantity` DECIMAL(14,2) NOT NULL COMMENT '生产数量m2',
  `estimate_waste_m` DECIMAL(10,2) DEFAULT 0 COMMENT '本单预计损耗',
  `changeover` TINYINT NOT NULL DEFAULT 0 COMMENT '是否换单(引擎标记)',
  `status` VARCHAR(16) NOT NULL DEFAULT 'pending',
  PRIMARY KEY (`id`),
  KEY `idx_plan_seq` (`plan_id`,`seq`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产任务明细';

-- 库存流水
DROP TABLE IF EXISTS `stock_transaction`;
CREATE TABLE `stock_transaction` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `biz_type` VARCHAR(32) NOT NULL COMMENT 'purchase_in/production_out/sale_out/remnant_return',
  `biz_no` VARCHAR(64) DEFAULT NULL,
  `paper_id` BIGINT DEFAULT NULL,
  `roll_id` BIGINT DEFAULT NULL,
  `quantity` DECIMAL(14,3) NOT NULL COMMENT '变动量(吨/米)',
  `unit` VARCHAR(8) NOT NULL,
  `after_qty` DECIMAL(14,3) DEFAULT NULL,
  `remark` VARCHAR(128) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_biz` (`biz_type`,`biz_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存流水';

-- 种子数据

-- 管理员账号 admin / admin123 (BCrypt)
INSERT INTO `sys_user` (`username`,`password`,`real_name`,`role`) VALUES
('admin','$2a$10$PIk9Y7Ai.DBkMMcGFqQZVOKd7ogzj9fjf0iEPZEPnsHU4633Hn0tW','系统管理员','admin');

-- 客户与供应商（示例数据：企业名、联系人、电话、地址均为虚构）
INSERT INTO `base_partner` (`type`,`name`,`contact`,`phone`,`address`,`credit_limit`) VALUES
('customer','星禾包装制品有限公司','张经理','13800138001','深圳市宝安区','500000'),
('customer','恒益纸箱厂','李经理','13800138002','东莞市厚街镇','300000'),
('customer','广源实业集团','王经理','13800138003','广州市黄埔区','800000'),
('supplier','华泰纸业(东莞)有限公司','陈经理','13800138004','东莞市麻涌镇',0),
('supplier','中盛造纸有限公司','刘经理','13800138005','东莞市洪梅镇',0);

-- 原纸品类
INSERT INTO `base_paper` (`paper_code`,`paper_name`,`paper_type`,`grammage`,`width_mm`,`unit_price_ton`,`supplier_id`) VALUES
('F180','180g牛卡纸(面纸)','face',180,2500,4200,1),
('L140','140g瓦楞原纸(里纸)','liner',140,2500,3200,1),
('C110','110g高强瓦楞芯纸','core',110,2500,3000,2),
('F250','250g牛卡纸(面纸)','face',250,2500,4600,1),
('C130','130g高强瓦楞芯纸','core',130,2500,3300,2);

-- 产品（纸板 + 纸箱）
INSERT INTO `base_product` (`product_code`,`product_name`,`category`,`flute`,`ply`,`face_grammage`,`core_grammage`,`liner_grammage`,`length_mm`,`width_mm`,`height_mm`,`print_colors`) VALUES
('SH-B-3','B楞三层纸板','sheet','B',3,180,110,140,NULL,NULL,NULL,0),
('SH-BC-5','BC楞五层纸板','sheet','BC',5,180,110,140,NULL,NULL,NULL,0),
('SH-C-3','C楞三层纸板','sheet','C',3,250,130,140,NULL,NULL,NULL,0),
('CT-B-001','电子产品包装箱','carton','B',3,180,110,140,400,300,200,2),
('CT-BC-002','家电包装箱','carton','BC',5,180,110,140,600,400,350,3);

-- 计价规则（楞型系数 + 损耗率 + 加工费）
INSERT INTO `pricing_rule` (`flute`,`ply`,`flute_coefficient`,`waste_rate`,`processing_fee_m2`,`print_fee_per_color`) VALUES
('A',3,1.5000,0.0500,0.3000,0),
('B',3,1.3800,0.0500,0.2800,0),
('C',3,1.4500,0.0500,0.2900,0),
('E',3,1.3000,0.0600,0.3200,0),
('BC',5,2.6000,0.0600,0.4500,0),
('AB',5,2.8000,0.0650,0.4800,0);

-- 原纸卷（含一卷余卷，用于验证余料统计）
INSERT INTO `paper_roll` (`roll_no`,`paper_id`,`supplier_id`,`batch_no`,`width_mm`,`full_length_m`,`remain_length_m`,`weight_kg`,`is_remnant`,`location`) VALUES
('R20260001',1,1,'B260101',2500,3000,3000,850,0,'A区-01'),
('R20260002',2,1,'B260101',2500,3000,3000,720,0,'A区-02'),
('R20260003',3,2,'B260102',2500,3500,3500,690,0,'A区-03'),
('R20260004',1,1,'B260102',2500,3000,420,118,1,'余料区-01');

-- 销售订单
INSERT INTO `sale_order` (`order_no`,`customer_id`,`order_date`,`delivery_date`,`status`,`total_amount`) VALUES
('SO20260001',1,'2026-11-27','2026-11-30','producing',15680.00),
('SO20260002',2,'2026-11-27','2026-12-02','pending',9200.00);

INSERT INTO `sale_order_item` (`order_id`,`product_id`,`quantity`,`unit`,`unit_price`,`amount`,`price_type`) VALUES
(1,1,12000,'m2',0.8600,10320.00,'m2'),
(1,4,8000,'pcs',0.6700,5360.00,'pcs'),
(2,2,10000,'m2',0.9200,9200.00,'m2');

-- 采购订单
INSERT INTO `purchase_order` (`order_no`,`supplier_id`,`paper_id`,`quantity_ton`,`unit_price_ton`,`amount`,`order_date`) VALUES
('PO20260001',1,1,20.000,4200.00,84000.00,'2026-11-26'),
('PO20260002',2,3,15.000,3000.00,45000.00,'2026-11-26');

-- 库存流水
INSERT INTO `stock_transaction` (`biz_type`,`biz_no`,`paper_id`,`quantity`,`unit`,`remark`) VALUES
('purchase_in','PO20260001',1,20.000,'ton','原纸入库'),
('purchase_in','PO20260002',3,15.000,'ton','原纸入库');

-- 财务模块

-- 应收账款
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

-- 应付账款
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

-- 收付款单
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

-- 费用管理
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

-- 财务种子数据

-- 应收：由销售订单自动生成的两条
INSERT INTO `fin_ar` (`ar_no`,`customer_id`,`sale_order_id`,`source_type`,`amount`,`received_amount`,`balance`,`due_date`,`status`,`remark`) VALUES
('AR20260001',1,1,'sale',15680.00,0.00,15680.00,'2026-12-30','unpaid','销售订单SO20260001自动生成'),
('AR20260002',2,2,'sale',9200.00,3000.00,6200.00,'2026-12-20','partial','销售订单SO20260002自动生成');

-- 应收：手工录入的历史欠款，用于验证账龄分桶
INSERT INTO `fin_ar` (`ar_no`,`customer_id`,`sale_order_id`,`source_type`,`amount`,`received_amount`,`balance`,`due_date`,`status`,`remark`) VALUES
('AR-M001',3,NULL,'manual',12000.00,0.00,12000.00,'2026-09-25','unpaid','手工期初应收'),
('AR-M002',1,NULL,'manual',8000.00,2000.00,6000.00,'2026-10-20','partial','手工期初应收'),
('AR-M003',2,NULL,'manual',5000.00,0.00,5000.00,'2026-11-15','unpaid','手工期初应收');

-- 应付：由采购订单生成
INSERT INTO `fin_ap` (`ap_no`,`supplier_id`,`purchase_order_id`,`source_type`,`amount`,`paid_amount`,`balance`,`due_date`,`status`,`remark`) VALUES
('AP20260001',1,1,'purchase',84000.00,0.00,84000.00,'2026-12-26','unpaid','采购订单PO20260001自动生成'),
('AP20260002',2,2,'purchase',45000.00,45000.00,0.00,'2026-12-26','paid','采购订单PO20260002自动生成');

-- 收付款流水
INSERT INTO `fin_payment` (`payment_no`,`direction`,`partner_id`,`partner_type`,`amount`,`pay_date`,`method`,`ref_type`,`ref_id`,`remark`,`operator`) VALUES
('RC20260001','in',2,'customer',3000.00,'2026-11-25','bank','ar',2,'客户回款','admin'),
('PY20260001','out',2,'supplier',45000.00,'2026-11-26','bank','ap',2,'支付原纸货款','admin');

-- 费用
INSERT INTO `fin_expense` (`expense_no`,`category`,`amount`,`expense_date`,`department`,`remark`,`status`) VALUES
('EX20260001','transport',1200.00,'2026-11-20','物流部','成品送货油费','approved'),
('EX20260002','repair',850.00,'2026-11-22','生产部','瓦楞机保养','approved'),
('EX20260003','office',360.00,'2026-11-24','财务部','办公用品','pending');

SELECT '数据库初始化完成' AS result;

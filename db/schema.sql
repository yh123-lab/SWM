-- ============================================================
-- 智慧仓储管理系统（课程设计版）建库脚本
-- 数据库：MySQL 8.0+
-- 用法：mysql -uroot -p < db/schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS smart_warehouse
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;
USE smart_warehouse;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS stocktake_item;
DROP TABLE IF EXISTS stocktake_order;
DROP TABLE IF EXISTS stock_movement;
DROP TABLE IF EXISTS stock_order;
DROP TABLE IF EXISTS alert_record;
DROP TABLE IF EXISTS inventory;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS sys_user;
SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 1. 用户表：角色 ADMIN 系统管理员 / OPERATOR 仓管员 / VIEWER 查询员
-- ------------------------------------------------------------
CREATE TABLE sys_user (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username     VARCHAR(32)  NOT NULL COMMENT '登录名',
    password     VARCHAR(100) NOT NULL COMMENT 'BCrypt 口令摘要',
    display_name VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '显示名',
    role         VARCHAR(20)  NOT NULL DEFAULT 'VIEWER' COMMENT '角色 ADMIN/OPERATOR/VIEWER',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 0停用 1正常',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户';

-- ------------------------------------------------------------
-- 2. 商品表（逻辑删除）
-- ------------------------------------------------------------
CREATE TABLE product (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    sku_code     VARCHAR(50)   NOT NULL COMMENT 'SKU 编码',
    product_name VARCHAR(200)  NOT NULL COMMENT '商品名称',
    category_id  BIGINT        NOT NULL DEFAULT 0 COMMENT '分类ID',
    unit         VARCHAR(20)   NOT NULL DEFAULT '件' COMMENT '计量单位',
    weight       DECIMAL(10,3) NOT NULL DEFAULT 0 COMMENT '单重(kg)',
    volume       DECIMAL(10,3) NOT NULL DEFAULT 0 COMMENT '体积(m³)',
    min_stock    INT           NOT NULL DEFAULT 0 COMMENT '最低库存阈值（安全库存）',
    max_stock    INT           NOT NULL DEFAULT 0 COMMENT '最高库存阈值（补货上限）',
    barcode      VARCHAR(50)   NOT NULL DEFAULT '' COMMENT '条形码',
    description  VARCHAR(500)  NOT NULL DEFAULT '' COMMENT '商品描述',
    status       TINYINT       NOT NULL DEFAULT 1 COMMENT '状态 0下架 1上架',
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除 0正常 1已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sku_code (sku_code),
    KEY idx_product_name (product_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品档案';

-- ------------------------------------------------------------
-- 3. 库存表：一个 SKU 在一个仓库一条记录，version 用于乐观锁
-- ------------------------------------------------------------
CREATE TABLE inventory (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    sku_code        VARCHAR(50) NOT NULL COMMENT 'SKU 编码',
    warehouse_id    BIGINT      NOT NULL DEFAULT 1 COMMENT '仓库ID',
    shelf_code      VARCHAR(50) NOT NULL DEFAULT '' COMMENT '货架编码',
    quantity        INT         NOT NULL DEFAULT 0 COMMENT '实际库存',
    locked_quantity INT         NOT NULL DEFAULT 0 COMMENT '锁定库存',
    last_check_time DATETIME    NULL COMMENT '最后盘点时间',
    version         INT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_time     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sku_warehouse (sku_code, warehouse_id),
    KEY idx_quantity (quantity)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '库存';

-- ------------------------------------------------------------
-- 4. 出入库单
-- ------------------------------------------------------------
CREATE TABLE stock_order (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    order_no    VARCHAR(64)  NOT NULL COMMENT '单据编号',
    order_type  VARCHAR(10)  NOT NULL COMMENT 'IN 入库 / OUT 出库',
    sku_code    VARCHAR(50)  NOT NULL COMMENT 'SKU 编码',
    quantity    INT          NOT NULL COMMENT '数量',
    status      VARCHAR(20)  NOT NULL DEFAULT 'COMPLETED' COMMENT '单据状态',
    operator    VARCHAR(50)  NOT NULL DEFAULT 'system' COMMENT '操作人',
    remark      VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_type_time (order_type, create_time),
    KEY idx_sku_code (sku_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '出入库单';

-- ------------------------------------------------------------
-- 5. 库存流水：每一次库存变化一条，用于追溯
-- ------------------------------------------------------------
CREATE TABLE stock_movement (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    sku_code    VARCHAR(50)  NOT NULL COMMENT 'SKU 编码',
    biz_type    VARCHAR(20)  NOT NULL COMMENT 'IN/OUT/CHECK_GAIN/CHECK_LOSS',
    biz_no      VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '关联单号',
    change_qty  INT          NOT NULL COMMENT '变化量，正增负减',
    before_qty  INT          NOT NULL COMMENT '变化前库存',
    after_qty   INT          NOT NULL COMMENT '变化后库存',
    operator    VARCHAR(50)  NOT NULL DEFAULT 'system' COMMENT '操作人',
    remark      VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_sku_time (sku_code, create_time),
    KEY idx_biz_no (biz_no),
    KEY idx_biz_type (biz_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '库存流水';

-- ------------------------------------------------------------
-- 6. 预警记录
-- ------------------------------------------------------------
CREATE TABLE alert_record (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    sku_code     VARCHAR(50)  NOT NULL COMMENT 'SKU 编码',
    alert_type   VARCHAR(30)  NOT NULL DEFAULT 'LOW_STOCK' COMMENT '预警类型',
    alert_level  VARCHAR(20)  NOT NULL DEFAULT 'WARNING' COMMENT '级别 CRITICAL/WARNING/NOTICE',
    current_stock INT         NOT NULL DEFAULT 0 COMMENT '当时可用库存',
    threshold    INT          NOT NULL DEFAULT 0 COMMENT '阈值',
    handled      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已处理 0否 1是',
    handled_by   VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '处理人',
    handled_time DATETIME     NULL COMMENT '处理时间',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_sku_type_handled (sku_code, alert_type, handled),
    KEY idx_handled_time (handled, create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '库存预警记录';

-- ------------------------------------------------------------
-- 7. 盘点单
-- ------------------------------------------------------------
CREATE TABLE stocktake_order (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    take_no      VARCHAR(64)  NOT NULL COMMENT '盘点单号',
    warehouse_id BIGINT       NOT NULL DEFAULT 0 COMMENT '仓库ID，0 表示全部',
    status       VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT 草稿 / SUBMITTED 已提交',
    operator     VARCHAR(50)  NOT NULL DEFAULT 'system' COMMENT '盘点人',
    remark       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submit_time  DATETIME     NULL COMMENT '提交时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_take_no (take_no),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '盘点单';

-- ------------------------------------------------------------
-- 8. 盘点明细
-- ------------------------------------------------------------
CREATE TABLE stocktake_item (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    take_no     VARCHAR(64) NOT NULL COMMENT '盘点单号',
    sku_code    VARCHAR(50) NOT NULL COMMENT 'SKU 编码',
    book_qty    INT         NOT NULL DEFAULT 0 COMMENT '账面库存',
    actual_qty  INT         NOT NULL DEFAULT 0 COMMENT '实盘数量',
    diff_qty    INT         NOT NULL DEFAULT 0 COMMENT '差异 = 实盘 - 账面',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_take_no (take_no),
    KEY idx_sku_code (sku_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '盘点明细';

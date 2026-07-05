-- ============================================================
-- 购物车 + 订单模块  建表脚本（B 组负责）
-- 命名统一前缀 ro_ (restaurant-order)，避免与 A 组冲突
-- 适用 MySQL 8.0+
-- ============================================================

-- 1. 购物车表
-- 设计要点：
--   * (user_id, dish_id) 联合唯一 → 同一用户对同一菜品只有一条记录，重复加车走 +1 而不是新增行
--   * quantity 默认 1，避免 0 数量的脏数据
--   * 不存价格/菜品名：结算时实时从菜品表读取，防止价格漂移
DROP TABLE IF EXISTS ro_cart;
CREATE TABLE ro_cart (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '购物车记录ID',
    user_id     BIGINT       NOT NULL                COMMENT '用户ID（关联A组的user表）',
    dish_id     BIGINT       NOT NULL                COMMENT '菜品ID（关联A组的dish表）',
    quantity    INT          NOT NULL DEFAULT 1       COMMENT '数量',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP           COMMENT '加入时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最近修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_dish (user_id, dish_id),
    KEY idx_cart_user (user_id),
    KEY idx_cart_dish (dish_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

-- 2. 订单主表
-- 订单号：年月日时分秒+4位随机数（业务可读，演示项目足够）
-- 状态机：0待支付 → 1已支付 → 2已完成；任意非终态 → 3已取消
-- total_amount 用 DECIMAL(10,2) 而非 DOUBLE —— 钱不能丢精度
DROP TABLE IF EXISTS ro_orders;
CREATE TABLE ro_orders (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    order_no        VARCHAR(32)   NOT NULL                COMMENT '业务订单号',
    user_id         BIGINT        NOT NULL                COMMENT '下单用户ID',
    table_id        BIGINT        DEFAULT NULL            COMMENT '桌台ID（堂食场景，可空）',
    total_amount    DECIMAL(10,2) NOT NULL DEFAULT 0      COMMENT '订单总金额',
    pay_amount      DECIMAL(10,2) NOT NULL DEFAULT 0      COMMENT '实付金额（与total一致，预留优惠位）',
    status          TINYINT       NOT NULL DEFAULT 0      COMMENT '订单状态 0待支付 1已支付 2已完成 3已取消',
    remark          VARCHAR(255)  DEFAULT NULL            COMMENT '订单备注',
    pay_time        DATETIME      DEFAULT NULL            COMMENT '支付时间',
    finish_time     DATETIME      DEFAULT NULL            COMMENT '完成时间',
    cancel_time     DATETIME      DEFAULT NULL            COMMENT '取消时间',
    cancel_reason   VARCHAR(255)  DEFAULT NULL            COMMENT '取消原因',
    create_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP           COMMENT '创建时间',
    update_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_orders_user_status (user_id, status),
    KEY idx_orders_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

-- 3. 订单明细表
-- 价格快照：下单瞬间把 dish_name/dish_price 落库
-- 即使后续菜品涨价/下架，历史订单也能正确显示与对账
DROP TABLE IF EXISTS ro_order_item;
CREATE TABLE ro_order_item (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    order_id        BIGINT        NOT NULL                COMMENT '订单ID（关联ro_orders.id）',
    dish_id         BIGINT        NOT NULL                COMMENT '菜品ID',
    dish_name       VARCHAR(100)  NOT NULL                COMMENT '菜品名（下单快照）',
    dish_price      DECIMAL(10,2) NOT NULL                COMMENT '菜品单价（下单快照）',
    quantity        INT           NOT NULL                COMMENT '购买数量',
    subtotal_amount DECIMAL(10,2) NOT NULL                COMMENT '小计金额 = price × quantity',
    create_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_item_order (order_id),
    KEY idx_item_dish (dish_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';
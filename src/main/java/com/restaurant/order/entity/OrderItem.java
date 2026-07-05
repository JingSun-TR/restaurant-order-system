package com.restaurant.order.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单明细实体
 * 对应表 ro_order_item
 *
 * 价格快照字段：下单瞬间 dish_name/dish_price 落库，避免后续菜品涨价/下架导致历史订单错乱
 */
@Data
public class OrderItem {
    private Long id;
    private Long orderId;
    private Long dishId;
    /** 下单时菜品名（快照） */
    private String dishName;
    /** 下单时单价（快照） */
    private BigDecimal dishPrice;
    private Integer quantity;
    /** 小计 = price × quantity */
    private BigDecimal subtotalAmount;
    private LocalDateTime createTime;
}
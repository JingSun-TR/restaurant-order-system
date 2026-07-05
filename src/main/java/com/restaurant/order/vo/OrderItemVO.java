package com.restaurant.order.vo;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 订单明细展示对象
 */
@Data
public class OrderItemVO {
    private Long id;
    private Long dishId;
    private String dishName;
    private BigDecimal dishPrice;
    private Integer quantity;
    private BigDecimal subtotalAmount;
}
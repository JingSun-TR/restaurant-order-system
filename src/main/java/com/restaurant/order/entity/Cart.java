package com.restaurant.order.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 购物车实体
 * 对应表 ro_cart
 */
@Data
public class Cart {
    private Long id;
    private Long userId;
    private Long dishId;
    private Integer quantity;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
package com.restaurant.order.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 购物车展示项（带菜品信息）
 *
 * 这里出现 DishSnapshotVO 的设计取舍：
 *   - Cart 表本身只存 user_id + dish_id + quantity
 *   - 前端展示需要菜品名/价格/图片
 *   - 用 SQL JOIN 在 service 层组装，避免后端再做二次查询
 */
@Data
public class CartVO {
    private Long cartId;
    private Long userId;
    private Long dishId;
    private String dishName;
    private BigDecimal dishPrice;
    private String dishImage;     // 图片，可空
    private Integer dishStatus;   // 菜品上下架状态（0下架 1在售）
    private Integer quantity;
    private BigDecimal subtotal;  // 实时小计 = price × quantity
    private LocalDateTime updateTime;
}
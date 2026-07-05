package com.restaurant.order.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

/**
 * 取消订单请求
 */
@Data
public class OrderCancelDTO {
    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    private String reason;
}
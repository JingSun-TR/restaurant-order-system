package com.restaurant.order.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

/**
 * 加入购物车请求
 */
@Data
public class CartAddDTO {
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "菜品ID不能为空")
    private Long dishId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量必须≥1")
    private Integer quantity;
}
package com.restaurant.order.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

/**
 * 修改购物车数量请求
 */
@Data
public class CartUpdateDTO {
    @NotNull(message = "购物车记录ID不能为空")
    private Long cartId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量必须≥1")
    private Integer quantity;
}
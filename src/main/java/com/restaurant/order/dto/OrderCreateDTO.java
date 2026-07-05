package com.restaurant.order.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 批量结算购物车 → 创建订单
 *
 * 业务规则：
 *   * 必传 userId
 *   * cartIds 非空（不允许传空数组）
 *   * 后端会校验这批 cartId 是否都属于该 userId，防止越权结算别人的购物车
 *   * tableId/remark 可选
 */
@Data
public class OrderCreateDTO {
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotEmpty(message = "购物车记录ID列表不能为空")
    private List<Long> cartIds;

    /** 桌台ID，可选（堂食场景） */
    private Long tableId;

    /** 订单备注，可选 */
    private String remark;
}
package com.restaurant.order.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单主实体
 * 对应表 ro_orders
 *
 * 状态机：
 *   0 待支付  → 1 已支付  → 2 已完成
 *                 ↓
 *              3 已取消（任意非终态可转，已完成/已取消为终态）
 */
@Data
public class Orders {
    private Long id;
    /** 业务订单号，业务层可读 */
    private String orderNo;
    private Long userId;
    private Long tableId;
    private BigDecimal totalAmount;
    private BigDecimal payAmount;
    /** 0待支付 1已支付 2已完成 3已取消 */
    private Integer status;
    private String remark;
    private LocalDateTime payTime;
    private LocalDateTime finishTime;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /** 状态常量 */
    public static final int STATUS_UNPAID   = 0;
    public static final int STATUS_PAID     = 1;
    public static final int STATUS_FINISHED = 2;
    public static final int STATUS_CANCELED = 3;

    /** 终态判定（已完成/已取消） */
    public static boolean isFinalStatus(int status) {
        return status == STATUS_FINISHED || status == STATUS_CANCELED;
    }
}
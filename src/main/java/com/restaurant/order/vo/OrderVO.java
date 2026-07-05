package com.restaurant.order.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单展示对象（含明细）
 *
 * 列表查询时 items 为 null，仅详情查询时填充
 */
@Data
public class OrderVO {
    private Long id;
    private String orderNo;
    private Long userId;
    private Long tableId;
    private BigDecimal totalAmount;
    private BigDecimal payAmount;
    /** 0待支付 1已支付 2已完成 3已取消 */
    private Integer status;
    private String statusText;
    private String remark;
    private LocalDateTime payTime;
    private LocalDateTime finishTime;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private LocalDateTime createTime;
    private List<OrderItemVO> items;
}
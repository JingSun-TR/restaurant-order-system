package com.restaurant.order.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 订单统计结果
 *
 * 提供 4 类指标，足够老师演示用：
 *   - totalOrders/totalAmount：累计
 *   - statusCount：按状态分布
 *   - dailyAmount：近 N 天每日成交额（最多7天，演示项目够用）
 */
@Data
public class OrderStatisticsVO {
    private Long totalOrders;
    private BigDecimal totalAmount;
    /** key = 状态码，value = 数量 */
    private Map<Integer, Long> statusCount;
    /** key = yyyy-MM-dd，value = 当日成交额（仅已支付+已完成计入） */
    private Map<String, BigDecimal> dailyAmount;
}
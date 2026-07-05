package com.restaurant.order.mapper;

import com.restaurant.order.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrdersMapper {
    int insert(Orders orders);

    Orders selectById(@Param("id") Long id);

    Orders selectByOrderNo(@Param("orderNo") String orderNo);

    /**
     * 用户订单列表（按时间倒序）
     */
    List<Orders> selectByUserId(@Param("userId") Long userId,
                                @Param("status") Integer status);

    /**
     * 状态机更新（仅当前状态匹配时才更新，乐观锁）
     *
     * @return 影响行数。0 表示状态已被并发修改
     */
    int updateStatusIfMatch(@Param("id") Long id,
                            @Param("fromStatus") int fromStatus,
                            @Param("toStatus") int toStatus,
                            @Param("cancelReason") String cancelReason,
                            @Param("now") LocalDateTime now);

    /** ===== 统计相关 ===== */

    Long countTotal();

    BigDecimal sumTotalAmount();

    /** 按状态分组统计 */
    List<Map<String, Object>> countGroupByStatus();

    /**
     * 近 N 天每日成交额（仅已支付+已完成）
     *
     * 兼容 MySQL 和 H2：直接传 java.sql.Date 起始日期，避免 INTERVAL ? DAY 在 H2 MySQL 模式下的语法差异
     */
    List<Map<String, Object>> sumDailyAmount(@Param("startDate") java.sql.Date startDate);

    /**
     * 按ID批量查询（用于 where in）
     */
    List<Orders> selectByIds(@Param("ids") Collection<Long> ids);
}
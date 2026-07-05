package com.restaurant.order.mapper;

import com.restaurant.order.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
public interface OrderItemMapper {
    /** 批量插入明细 */
    int batchInsert(@Param("list") List<OrderItem> items);

    /** 按订单ID查明细 */
    List<OrderItem> selectByOrderId(@Param("orderId") Long orderId);

    /** 按订单ID批量查 */
    List<OrderItem> selectByOrderIds(@Param("orderIds") Collection<Long> orderIds);
}
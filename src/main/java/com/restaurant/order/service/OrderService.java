package com.restaurant.order.service;

import com.restaurant.order.dto.OrderCancelDTO;
import com.restaurant.order.dto.OrderCreateDTO;
import com.restaurant.order.entity.Orders;
import com.restaurant.order.vo.OrderStatisticsVO;
import com.restaurant.order.vo.OrderVO;

import java.util.List;

public interface OrderService {

    /** 创建订单（购物车 → 订单，事务） */
    Orders createOrder(OrderCreateDTO dto);

    /** 模拟支付：0待支付 → 1已支付 */
    Orders pay(Long orderId, Long userId);

    /** 取消订单：非终态 → 3已取消 */
    Orders cancel(OrderCancelDTO dto);

    /** 完成订单：1已支付 → 2已完成（管理员操作） */
    Orders finish(Long orderId);

    /** 订单详情 */
    OrderVO detail(Long orderId, Long userId);

    /** 订单列表（按用户/状态筛选） */
    List<OrderVO> list(Long userId, Integer status);

    /** 统计 */
    OrderStatisticsVO statistics();
}
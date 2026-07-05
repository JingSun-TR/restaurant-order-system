package com.restaurant.order.service.impl;

import com.restaurant.order.dto.OrderCancelDTO;
import com.restaurant.order.dto.OrderCreateDTO;
import com.restaurant.order.entity.OrderItem;
import com.restaurant.order.entity.Orders;
import com.restaurant.order.exception.OrderException;
import com.restaurant.order.mapper.OrderItemMapper;
import com.restaurant.order.mapper.OrdersMapper;
import com.restaurant.order.service.CartService;
import com.restaurant.order.service.OrderService;
import com.restaurant.order.vo.CartVO;
import com.restaurant.order.vo.OrderItemVO;
import com.restaurant.order.vo.OrderStatisticsVO;
import com.restaurant.order.vo.OrderVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderServiceImpl implements OrderService {

    @Autowired private OrdersMapper ordersMapper;
    @Autowired private OrderItemMapper orderItemMapper;
    @Autowired private CartService cartService;

    private static final DateTimeFormatter ORDER_NO_FMT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Orders createOrder(OrderCreateDTO dto) {
        // 1. 校验购物车（越权、下架、菜品存在）
        List<CartVO> items = cartService.previewCheckout(dto.getUserId(), dto.getCartIds());
        if (items.isEmpty()) {
            throw new OrderException("结算的购物车为空");
        }

        // 2. 算总金额（价格快照）
        BigDecimal total = BigDecimal.ZERO;
        for (CartVO vo : items) {
            total = total.add(vo.getSubtotal());
        }

        // 3. 生成订单号
        String orderNo = genOrderNo();

        // 4. 写订单主表
        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setUserId(dto.getUserId());
        order.setTableId(dto.getTableId());
        order.setTotalAmount(total);
        order.setPayAmount(total);
        order.setStatus(Orders.STATUS_UNPAID);
        order.setRemark(dto.getRemark());
        ordersMapper.insert(order);

        // 5. 写订单明细（带价格快照）
        List<OrderItem> orderItems = new ArrayList<>(items.size());
        for (CartVO vo : items) {
            OrderItem oi = new OrderItem();
            oi.setOrderId(order.getId());
            oi.setDishId(vo.getDishId());
            oi.setDishName(vo.getDishName());
            oi.setDishPrice(vo.getDishPrice());
            oi.setQuantity(vo.getQuantity());
            oi.setSubtotalAmount(vo.getSubtotal());
            orderItems.add(oi);
        }
        orderItemMapper.batchInsert(orderItems);

        // 6. 清掉已结算购物车条目
        cartService.consumeCheckedOut(dto.getUserId(), dto.getCartIds());

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Orders pay(Long orderId, Long userId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) throw new OrderException("订单不存在");
        if (!order.getUserId().equals(userId)) throw new OrderException("无权支付他人订单");

        // CAS 状态机：仅 UNPAID → PAID
        int rows = ordersMapper.updateStatusIfMatch(
                orderId, Orders.STATUS_UNPAID, Orders.STATUS_PAID, null, LocalDateTime.now());
        if (rows == 0) {
            throw new OrderException("订单当前状态不可支付（可能已被取消或已支付）");
        }
        order.setStatus(Orders.STATUS_PAID);
        order.setPayTime(LocalDateTime.now());
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Orders cancel(OrderCancelDTO dto) {
        Orders order = ordersMapper.selectById(dto.getOrderId());
        if (order == null) throw new OrderException("订单不存在");
        if (!order.getUserId().equals(dto.getUserId())) throw new OrderException("无权取消他人订单");

        if (Orders.isFinalStatus(order.getStatus())) {
            throw new OrderException("订单已是终态，无法取消");
        }

        // CAS：仅从前置状态匹配时才更新
        int rows = ordersMapper.updateStatusIfMatch(
                dto.getOrderId(), order.getStatus(), Orders.STATUS_CANCELED,
                dto.getReason(), LocalDateTime.now());
        if (rows == 0) {
            throw new OrderException("订单状态变更失败，请重试");
        }
        order.setStatus(Orders.STATUS_CANCELED);
        order.setCancelTime(LocalDateTime.now());
        order.setCancelReason(dto.getReason());
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Orders finish(Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) throw new OrderException("订单不存在");

        // CAS：仅 PAID → FINISHED
        int rows = ordersMapper.updateStatusIfMatch(
                orderId, Orders.STATUS_PAID, Orders.STATUS_FINISHED, null, LocalDateTime.now());
        if (rows == 0) {
            throw new OrderException("订单当前状态不可完成");
        }
        order.setStatus(Orders.STATUS_FINISHED);
        order.setFinishTime(LocalDateTime.now());
        return order;
    }

    @Override
    public OrderVO detail(Long orderId, Long userId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) throw new OrderException("订单不存在");
        if (!order.getUserId().equals(userId)) throw new OrderException("无权查看他人订单");

        List<OrderItem> items = orderItemMapper.selectByOrderId(orderId);
        OrderVO vo = toVO(order, items);
        return vo;
    }

    @Override
    public List<OrderVO> list(Long userId, Integer status) {
        List<Orders> orders = ordersMapper.selectByUserId(userId, status);
        if (orders.isEmpty()) return List.of();

        // 批量取明细
        List<Long> orderIds = orders.stream().map(Orders::getId).toList();
        List<OrderItem> items = orderItemMapper.selectByOrderIds(orderIds);
        Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
        for (OrderItem it : items) {
            itemsByOrder.computeIfAbsent(it.getOrderId(), k -> new ArrayList<>()).add(it);
        }

        List<OrderVO> result = new ArrayList<>(orders.size());
        for (Orders o : orders) {
            result.add(toVO(o, itemsByOrder.getOrDefault(o.getId(), List.of())));
        }
        return result;
    }

    @Override
    public OrderStatisticsVO statistics() {
        OrderStatisticsVO vo = new OrderStatisticsVO();
        vo.setTotalOrders(ordersMapper.countTotal());
        vo.setTotalAmount(ordersMapper.sumTotalAmount());

        Map<Integer, Long> statusCount = new HashMap<>();
        for (Map<String, Object> row : ordersMapper.countGroupByStatus()) {
            // key 在 XML 别名为 k / v
            Object kObj = row.get("k");
            Object vObj = row.get("v");
            if (kObj != null && vObj != null) {
                statusCount.put(((Number) kObj).intValue(), ((Number) vObj).longValue());
            }
        }
        vo.setStatusCount(statusCount);

        Map<String, BigDecimal> daily = new HashMap<>();
        // 计算"近7天"的起始日期，传入 SQL，避免各数据库方言的 INTERVAL 语法差异
        java.sql.Date startDate = java.sql.Date.valueOf(LocalDate.now().minusDays(7));
        for (Map<String, Object> row : ordersMapper.sumDailyAmount(startDate)) {
            Object dayObj = row.get("day");
            Object amountObj = row.get("amount");
            if (dayObj != null) {
                String day;
                if (dayObj instanceof LocalDate ld) day = ld.toString();
                else if (dayObj instanceof java.sql.Date sd) day = sd.toLocalDate().toString();
                else day = dayObj.toString();
                BigDecimal amt = amountObj == null ? BigDecimal.ZERO
                        : new BigDecimal(amountObj.toString());
                daily.put(day, amt);
            }
        }
        vo.setDailyAmount(daily);
        return vo;
    }

    // ===== 工具 =====

    private OrderVO toVO(Orders o, List<OrderItem> items) {
        OrderVO vo = new OrderVO();
        vo.setId(o.getId());
        vo.setOrderNo(o.getOrderNo());
        vo.setUserId(o.getUserId());
        vo.setTableId(o.getTableId());
        vo.setTotalAmount(o.getTotalAmount());
        vo.setPayAmount(o.getPayAmount());
        vo.setStatus(o.getStatus());
        vo.setStatusText(statusText(o.getStatus()));
        vo.setRemark(o.getRemark());
        vo.setPayTime(o.getPayTime());
        vo.setFinishTime(o.getFinishTime());
        vo.setCancelTime(o.getCancelTime());
        vo.setCancelReason(o.getCancelReason());
        vo.setCreateTime(o.getCreateTime());

        List<OrderItemVO> itemVOs = new ArrayList<>(items.size());
        for (OrderItem it : items) {
            OrderItemVO iv = new OrderItemVO();
            iv.setId(it.getId());
            iv.setDishId(it.getDishId());
            iv.setDishName(it.getDishName());
            iv.setDishPrice(it.getDishPrice());
            iv.setQuantity(it.getQuantity());
            iv.setSubtotalAmount(it.getSubtotalAmount());
            itemVOs.add(iv);
        }
        vo.setItems(itemVOs);
        return vo;
    }

    private String statusText(Integer s) {
        if (s == null) return "未知";
        return switch (s) {
            case 0 -> "待支付";
            case 1 -> "已支付";
            case 2 -> "已完成";
            case 3 -> "已取消";
            default -> "未知";
        };
    }

    private String genOrderNo() {
        String ts = LocalDateTime.now().format(ORDER_NO_FMT);
        int rnd = ThreadLocalRandom.current().nextInt(0, 10000);
        return ts + String.format("%04d", rnd);
    }
}
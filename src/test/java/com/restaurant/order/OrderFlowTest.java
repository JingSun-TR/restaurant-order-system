package com.restaurant.order;

import com.restaurant.order.dto.CartAddDTO;
import com.restaurant.order.dto.CartUpdateDTO;
import com.restaurant.order.dto.OrderCancelDTO;
import com.restaurant.order.dto.OrderCreateDTO;
import com.restaurant.order.entity.Cart;
import com.restaurant.order.entity.Orders;
import com.restaurant.order.exception.OrderException;
import com.restaurant.order.service.CartService;
import com.restaurant.order.service.OrderService;
import com.restaurant.order.vo.CartVO;
import com.restaurant.order.vo.OrderStatisticsVO;
import com.restaurant.order.vo.OrderVO;
import com.restaurant.restaurant.RestaurantApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 订单模块端到端业务流测试
 *
 * 覆盖：
 *   1. 加车（增量、不重复插入）
 *   2. 修改数量
 *   3. 越权删除
 *   4. 创建订单（下架菜品拦截）
 *   5. 支付 → 已支付 → 已完成
 *   6. 取消订单（终态不可取消）
 *   7. 统计接口
 *
 * 用 @ActiveProfiles("test") 切到 H2 内存库
 */
@SpringBootTest(classes = RestaurantApplication.class)
@ActiveProfiles("test")
@Transactional
class OrderFlowTest {

    @Autowired private CartService cartService;
    @Autowired private OrderService orderService;

    // ===== 购物车 =====

    @Test
    void testAddItem_incrementsOnDuplicate() {
        // 测试数据：ro_cart (user=1, dish=1, qty=2)
        // 本测试：再 addItem(qty=2) 两次 → 2 + 2 + 2 = 6
        CartAddDTO dto = new CartAddDTO();
        dto.setUserId(1L); dto.setDishId(1L); dto.setQuantity(2);

        cartService.addItem(dto);
        cartService.addItem(dto);

        List<CartVO> carts = cartService.listByUser(1L);
        CartVO vo = carts.stream().filter(c -> c.getDishId().equals(1L)).findFirst().orElseThrow();
        assertEquals(6, vo.getQuantity(), "加车应累计，不应新增行");
        assertEquals(carts.size(), carts.stream().map(CartVO::getDishId).distinct().count(),
                "同一用户同一菜品只有一条购物车记录");
    }

    @Test
    void testAddItem_offShelfRejected() {
        CartAddDTO dto = new CartAddDTO();
        dto.setUserId(1L); dto.setDishId(4L); dto.setQuantity(1); // 4L 是下架菜品

        OrderException ex = assertThrows(OrderException.class, () -> cartService.addItem(dto));
        assertTrue(ex.getMessage().contains("下架"));
    }

    @Test
    void testAddItem_nonexistentRejected() {
        CartAddDTO dto = new CartAddDTO();
        dto.setUserId(1L); dto.setDishId(999L); dto.setQuantity(1);

        assertThrows(OrderException.class, () -> cartService.addItem(dto));
    }

    @Test
    void testUpdateQuantity() {
        CartAddDTO add = new CartAddDTO();
        add.setUserId(1L); add.setDishId(2L); add.setQuantity(1);
        Cart c = cartService.addItem(add);

        CartUpdateDTO up = new CartUpdateDTO();
        up.setCartId(c.getId()); up.setQuantity(10);
        Cart updated = cartService.updateQuantity(up);
        assertEquals(10, updated.getQuantity());
    }

    @Test
    void testDeleteOthersCart_forbidden() {
        // 用户1的购物车被用户2尝试删除
        List<CartVO> user1Carts = cartService.listByUser(1L);
        Long cartId = user1Carts.get(0).getCartId();

        assertThrows(OrderException.class,
                () -> cartService.removeItem(cartId, 2L));
    }

    // ===== 订单 =====

    @Test
    void testCreateOrder_snapshotPrice() {
        // 用户1的购物车有：1号菜×2（28）+ 2号菜×1（18） = 74
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setUserId(1L);
        dto.setCartIds(List.of(
                cartService.listByUser(1L).stream()
                        .filter(c -> c.getDishId().equals(1L)).findFirst().orElseThrow().getCartId(),
                cartService.listByUser(1L).stream()
                        .filter(c -> c.getDishId().equals(2L)).findFirst().orElseThrow().getCartId()
        ));
        dto.setRemark("请少辣");

        Orders order = orderService.createOrder(dto);
        assertEquals(0, order.getStatus());
        assertEquals(0, new BigDecimal("74.00").compareTo(order.getTotalAmount()),
                "总金额应为 28×2 + 18×1 = 74.00");

        // 详情
        OrderVO detail = orderService.detail(order.getId(), 1L);
        assertEquals(2, detail.getItems().size(), "订单应有2个明细");
        assertEquals("待支付", detail.getStatusText());
        assertEquals("请少辣", detail.getRemark());

        // 创建订单后，购物车已被清掉
        List<CartVO> afterCarts = cartService.listByUser(1L);
        assertTrue(afterCarts.isEmpty(), "创建订单后购物车应被清空");
    }

    @Test
    void testCreateOrder_othersCart_forbidden() {
        // 用户1尝试结算用户2的购物车
        List<CartVO> user2Carts = cartService.listByUser(2L);
        Long cartId = user2Carts.get(0).getCartId();

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setUserId(1L);
        dto.setCartIds(List.of(cartId));

        assertThrows(OrderException.class, () -> orderService.createOrder(dto));
    }

    @Test
    void testOrderStateMachine_pay_finish() {
        // 创建订单
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setUserId(1L);
        dto.setCartIds(List.of(
                cartService.listByUser(1L).stream()
                        .filter(c -> c.getDishId().equals(1L)).findFirst().orElseThrow().getCartId()
        ));
        Orders order = orderService.createOrder(dto);

        // 支付
        Orders paid = orderService.pay(order.getId(), 1L);
        assertEquals(Orders.STATUS_PAID, paid.getStatus());
        assertNotNull(paid.getPayTime());

        // 完成
        Orders finished = orderService.finish(order.getId());
        assertEquals(Orders.STATUS_FINISHED, finished.getStatus());
        assertNotNull(finished.getFinishTime());

        // 二次完成应失败（终态不可变更）
        assertThrows(OrderException.class, () -> orderService.finish(order.getId()));
    }

    @Test
    void testOrderStateMachine_cancel_unpaid_ok() {
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setUserId(1L);
        dto.setCartIds(List.of(
                cartService.listByUser(1L).stream()
                        .filter(c -> c.getDishId().equals(2L)).findFirst().orElseThrow().getCartId()
        ));
        Orders order = orderService.createOrder(dto);

        OrderCancelDTO cancel = new OrderCancelDTO();
        cancel.setOrderId(order.getId());
        cancel.setUserId(1L);
        cancel.setReason("不想要了");
        Orders canceled = orderService.cancel(cancel);

        assertEquals(Orders.STATUS_CANCELED, canceled.getStatus());
        assertEquals("不想要了", canceled.getCancelReason());
    }

    @Test
    void testOrderStateMachine_cancel_finished_forbidden() {
        // 走完支付+完成
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setUserId(1L);
        dto.setCartIds(List.of(
                cartService.listByUser(1L).stream()
                        .filter(c -> c.getDishId().equals(2L)).findFirst().orElseThrow().getCartId()
        ));
        Orders order = orderService.createOrder(dto);
        orderService.pay(order.getId(), 1L);
        orderService.finish(order.getId());

        OrderCancelDTO cancel = new OrderCancelDTO();
        cancel.setOrderId(order.getId());
        cancel.setUserId(1L);
        assertThrows(OrderException.class, () -> orderService.cancel(cancel),
                "已完成的订单不可取消");
    }

    @Test
    void testOrderStateMachine_doublePay_forbidden() {
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setUserId(1L);
        dto.setCartIds(List.of(
                cartService.listByUser(1L).stream()
                        .filter(c -> c.getDishId().equals(1L)).findFirst().orElseThrow().getCartId()
        ));
        Orders order = orderService.createOrder(dto);
        orderService.pay(order.getId(), 1L);
        // 二次支付应失败（不是待支付状态）
        assertThrows(OrderException.class, () -> orderService.pay(order.getId(), 1L));
    }

    @Test
    void testStatistics() {
        // 至少跑过一个订单
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setUserId(1L);
        dto.setCartIds(List.of(
                cartService.listByUser(1L).stream()
                        .filter(c -> c.getDishId().equals(1L)).findFirst().orElseThrow().getCartId()
        ));
        Orders order = orderService.createOrder(dto);
        orderService.pay(order.getId(), 1L);

        OrderStatisticsVO vo = orderService.statistics();
        assertNotNull(vo.getTotalOrders());
        assertNotNull(vo.getTotalAmount());
        assertNotNull(vo.getStatusCount());
        assertTrue(vo.getStatusCount().getOrDefault(1, 0L) >= 1,
                "应至少有1个已支付订单");
    }
}
package com.restaurant.order.controller;

import com.restaurant.order.dto.OrderCancelDTO;
import com.restaurant.order.dto.OrderCreateDTO;
import com.restaurant.order.entity.Orders;
import com.restaurant.order.service.OrderService;
import com.restaurant.order.vo.OrderStatisticsVO;
import com.restaurant.order.vo.OrderVO;
import common.Result;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 订单 REST 接口
 * 路径前缀：/order
 */
@RestController
@RequestMapping("/order")
public class OrderController {

    @Autowired private OrderService orderService;

    /** 创建订单（购物车结算） POST /order/create */
    @PostMapping("/create")
    public Result<Orders> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.success(orderService.createOrder(dto));
    }

    /** 模拟支付 GET /order/pay/{orderId}?userId=1 */
    @GetMapping("/pay/{orderId}")
    public Result<Orders> pay(@PathVariable Long orderId,
                              @RequestParam Long userId) {
        return Result.success(orderService.pay(orderId, userId));
    }

    /** 取消订单 POST /order/cancel */
    @PostMapping("/cancel")
    public Result<Orders> cancel(@Valid @RequestBody OrderCancelDTO dto) {
        return Result.success(orderService.cancel(dto));
    }

    /** 完成订单（管理员） GET /order/finish/{orderId} */
    @GetMapping("/finish/{orderId}")
    public Result<Orders> finish(@PathVariable Long orderId) {
        return Result.success(orderService.finish(orderId));
    }

    /** 订单详情 GET /order/detail/{orderId}?userId=1 */
    @GetMapping("/detail/{orderId}")
    public Result<OrderVO> detail(@PathVariable Long orderId,
                                  @RequestParam Long userId) {
        return Result.success(orderService.detail(orderId, userId));
    }

    /** 订单列表 GET /order/list?userId=1&status=0 */
    @GetMapping("/list")
    public Result<List<OrderVO>> list(@RequestParam Long userId,
                                      @RequestParam(required = false) Integer status) {
        return Result.success(orderService.list(userId, status));
    }

    /** 订单统计 GET /order/statistics */
    @GetMapping("/statistics")
    public Result<OrderStatisticsVO> statistics() {
        return Result.success(orderService.statistics());
    }
}
package com.restaurant.order.service;

import java.math.BigDecimal;
import java.util.List;

/**
 * 菜品查询接口（与 A 组 Dish 模块解耦）
 *
 * 设计动机：
 *   - 订单/购物车模块不能直接 JOIN A 组的 Dish 实体/Mapper，否则耦合死
 *   - 这里定义"订单模块需要的最小菜品视图"
 *   - A 组只需写一个 DishClientImpl 注入进来即可
 *
 * A 组实现时只需要：
 *   1. 实现 DishClient 接口
 *   2. 在 DishService / DishRepository 里调用真实 DishMapper 查询
 *   3. Spring 自动注入
 *
 * 如果 A 组 Dish 模块还没就绪，本接口的 H2/Mock 实现仍可让订单模块独立跑测试
 */
public interface DishClient {
    /**
     * 单菜品查询（用于下单时取价格/名称快照）
     *
     * @return null 表示菜品不存在
     */
    DishInfo getById(Long dishId);

    /**
     * 批量查询（用于购物车列表 JOIN）
     */
    List<DishInfo> listByIds(List<Long> dishIds);

    /**
     * 菜品在售状态校验（用于加车前校验）
     *
     * @return true=在售可加车，false=下架
     */
    boolean isOnSale(Long dishId);

    /**
     * 订单模块关心的菜品字段子集
     */
    record DishInfo(
            Long id,
            String name,
            BigDecimal price,
            String image,
            Integer status
    ) {}
}
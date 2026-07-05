package com.restaurant.order.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 菜品查询的 Mock 实现（演示用）
 *
 * 启用条件：app.dish.mock=true
 *   - application.yml 默认不放这个 property
 *   - application-dev.yml 里写上 app.dish.mock=true（演示场景无真实 dish 表）
 *   - A 组上线 DishClient 真实实现后，要么删掉 dev 配置，要么把 A 组的实现也加上
 *     @ConditionalOnProperty(name="app.dish.mock", havingValue="false", matchIfMissing=false)
 *
 * 这样：
 *   - 生产（无 app.dish.mock）：要求 A 组提供真实 DishClient
 *   - 演示（app.dish.mock=true）：自动启用本 Mock
 */
@Component
@ConditionalOnMissingBean(value = DishClient.class, ignored = MockDishClient.class)
@ConditionalOnProperty(name = "app.dish.mock", havingValue = "true", matchIfMissing = true)
public class MockDishClient implements DishClient {

    private static final Map<Long, DishInfo> MOCK_DB = new ConcurrentHashMap<>();

    static {
        MOCK_DB.put(1L, new DishInfo(1L, "宫保鸡丁",   new BigDecimal("28.00"), "/img/gongbao.jpg", 1));
        MOCK_DB.put(2L, new DishInfo(2L, "麻婆豆腐",   new BigDecimal("18.00"), "/img/mapo.jpg",    1));
        MOCK_DB.put(3L, new DishInfo(3L, "红烧牛肉面", new BigDecimal("32.00"), "/img/hongshao.jpg", 1));
        MOCK_DB.put(4L, new DishInfo(4L, "凉拌黄瓜",   new BigDecimal("8.00"),  "/img/huanggua.jpg", 0)); // 下架
        MOCK_DB.put(5L, new DishInfo(5L, "西湖醋鱼",   new BigDecimal("58.00"), "/img/xihu.jpg",    1));
    }

    @Override
    public DishInfo getById(Long dishId) {
        return MOCK_DB.get(dishId);
    }

    @Override
    public List<DishInfo> listByIds(List<Long> dishIds) {
        if (dishIds == null || dishIds.isEmpty()) return Collections.emptyList();
        return dishIds.stream().map(MOCK_DB::get).filter(java.util.Objects::nonNull).toList();
    }

    @Override
    public boolean isOnSale(Long dishId) {
        DishInfo info = MOCK_DB.get(dishId);
        return info != null && info.status() != null && info.status() == 1;
    }
}
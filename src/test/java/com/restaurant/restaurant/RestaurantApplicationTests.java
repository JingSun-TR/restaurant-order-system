package com.restaurant.restaurant;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 上下文加载冒烟测试
 * 切到 test profile，使用 H2 内存库（src/test/resources/application-test.yml）
 * 避免连真实的 MySQL
 */
@SpringBootTest
@ActiveProfiles("test")
class RestaurantApplicationTests {

    @Test
    void contextLoads() {
    }

}
package com.restaurant.restaurant;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * 启动类
 *
 * 扫描范围：
 *   - com.restaurant.**     （含 com.restaurant.restaurant、com.restaurant.order）
 *   - common.**             （A 组的全局 Result/异常处理器在这里，不在 com.restaurant 包下）
 *
 * MapperScan 范围：com.restaurant.** （B 组的 order.mapper）
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.restaurant", "common"})
@MapperScan(basePackages = "com.restaurant.order.mapper")
public class RestaurantApplication {

    public static void main(String[] args) {
        SpringApplication.run(RestaurantApplication.class, args);
    }

}
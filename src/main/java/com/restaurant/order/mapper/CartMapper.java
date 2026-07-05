package com.restaurant.order.mapper;

import com.restaurant.order.entity.Cart;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 购物车 Mapper（合并版）
 *
 * 历史说明：早期版本还有 CartVOMapper 用 SQL JOIN dish 表，
 *   后来改为 Service 层用 DishClient 拼装 —— 这样订单模块不依赖 A 组表结构
 */
@Mapper
public interface CartMapper {

    Cart selectByUserAndDish(@Param("userId") Long userId, @Param("dishId") Long dishId);

    Cart selectById(@Param("id") Long id);

    List<Cart> selectByIds(@Param("ids") Collection<Long> ids);

    List<Cart> selectByUserId(@Param("userId") Long userId);

    int insert(Cart cart);

    /**
     * 已存在则增量更新数量，未存在则插入
     * 依赖 ro_cart 表的 uk_user_dish 唯一键
     */
    int upsertAddQuantity(@Param("userId") Long userId,
                          @Param("dishId") Long dishId,
                          @Param("quantity") Integer quantity);

    int updateQuantity(@Param("id") Long id, @Param("quantity") Integer quantity);

    int deleteById(@Param("id") Long id);

    int deleteByIds(@Param("ids") Collection<Long> ids);

    int deleteByUserAndIds(@Param("userId") Long userId, @Param("ids") Collection<Long> ids);
}
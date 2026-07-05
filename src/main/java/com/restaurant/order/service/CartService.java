package com.restaurant.order.service;

import com.restaurant.order.dto.CartAddDTO;
import com.restaurant.order.dto.CartUpdateDTO;
import com.restaurant.order.dto.OrderCreateDTO;
import com.restaurant.order.entity.Cart;
import com.restaurant.order.vo.CartVO;

import java.util.List;

public interface CartService {

    /** 加车（同一菜品 +1，不重复插入） */
    Cart addItem(CartAddDTO dto);

    /** 修改数量（直接覆盖） */
    Cart updateQuantity(CartUpdateDTO dto);

    /** 单条删除 */
    void removeItem(Long cartId, Long userId);

    /** 批量删除 */
    void removeItems(List<Long> cartIds, Long userId);

    /** 查询某用户购物车（带菜品信息快照） */
    List<CartVO> listByUser(Long userId);

    /** 清空某用户购物车 */
    void clear(Long userId);

    /** 创建订单前的"批量结算预览"，返回购物车快照给 OrderService */
    List<CartVO> previewCheckout(Long userId, List<Long> cartIds);

    /** 订单创建成功后清掉已结算的购物车条目 */
    void consumeCheckedOut(Long userId, List<Long> cartIds);
}
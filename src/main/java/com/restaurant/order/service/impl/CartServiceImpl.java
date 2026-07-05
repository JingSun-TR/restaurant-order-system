package com.restaurant.order.service.impl;

import com.restaurant.order.dto.CartAddDTO;
import com.restaurant.order.dto.CartUpdateDTO;
import com.restaurant.order.entity.Cart;
import com.restaurant.order.exception.OrderException;
import com.restaurant.order.mapper.CartMapper;
import com.restaurant.order.service.CartService;
import com.restaurant.order.service.DishClient;
import com.restaurant.order.vo.CartVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CartServiceImpl implements CartService {

    @Autowired private CartMapper cartMapper;
    @Autowired private DishClient dishClient;

    @Override
    @Transactional
    public Cart addItem(CartAddDTO dto) {
        // 1. 菜品必须存在
        if (dishClient.getById(dto.getDishId()) == null) {
            throw new OrderException("菜品不存在");
        }
        // 2. 必须在售
        if (!dishClient.isOnSale(dto.getDishId())) {
            throw new OrderException("该菜品已下架，无法加车");
        }
        // 3. ON DUPLICATE KEY UPDATE 加数量（幂等）
        cartMapper.upsertAddQuantity(dto.getUserId(), dto.getDishId(), dto.getQuantity());
        // 4. 查回最新行返回
        return cartMapper.selectByUserAndDish(dto.getUserId(), dto.getDishId());
    }

    @Override
    @Transactional
    public Cart updateQuantity(CartUpdateDTO dto) {
        Cart cart = cartMapper.selectById(dto.getCartId());
        if (cart == null) {
            throw new OrderException("购物车记录不存在");
        }
        cartMapper.updateQuantity(dto.getCartId(), dto.getQuantity());
        cart.setQuantity(dto.getQuantity());
        return cart;
    }

    @Override
    @Transactional
    public void removeItem(Long cartId, Long userId) {
        Cart cart = cartMapper.selectById(cartId);
        if (cart == null) {
            throw new OrderException("购物车记录不存在");
        }
        // 越权校验：只能删自己的
        if (!cart.getUserId().equals(userId)) {
            throw new OrderException("无权操作他人的购物车");
        }
        cartMapper.deleteById(cartId);
    }

    @Override
    @Transactional
    public void removeItems(List<Long> cartIds, Long userId) {
        if (cartIds == null || cartIds.isEmpty()) return;
        List<Cart> carts = cartMapper.selectByIds(cartIds);
        // 越权校验
        for (Cart c : carts) {
            if (!c.getUserId().equals(userId)) {
                throw new OrderException("无权操作他人的购物车");
            }
        }
        cartMapper.deleteByIds(cartIds);
    }

    @Override
    public List<CartVO> listByUser(Long userId) {
        List<Cart> carts = cartMapper.selectByUserId(userId);
        if (carts.isEmpty()) return List.of();

        // 批量取菜品信息，减少远程/DB 调用次数
        List<Long> dishIds = carts.stream().map(Cart::getDishId).toList();
        Map<Long, DishClient.DishInfo> dishMap = dishClient.listByIds(dishIds).stream()
                .collect(Collectors.toMap(DishClient.DishInfo::id, d -> d));

        List<CartVO> result = new ArrayList<>(carts.size());
        for (Cart c : carts) {
            CartVO vo = new CartVO();
            vo.setCartId(c.getId());
            vo.setUserId(c.getUserId());
            vo.setDishId(c.getDishId());
            vo.setQuantity(c.getQuantity());
            vo.setUpdateTime(c.getUpdateTime());

            DishClient.DishInfo info = dishMap.get(c.getDishId());
            if (info != null) {
                vo.setDishName(info.name());
                vo.setDishPrice(info.price());
                vo.setDishImage(info.image());
                vo.setDishStatus(info.status());
                vo.setSubtotal(info.price().multiply(java.math.BigDecimal.valueOf(c.getQuantity())));
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional
    public void clear(Long userId) {
        List<Cart> carts = cartMapper.selectByUserId(userId);
        if (carts.isEmpty()) return;
        List<Long> ids = carts.stream().map(Cart::getId).toList();
        cartMapper.deleteByIds(ids);
    }

    @Override
    public List<CartVO> previewCheckout(Long userId, List<Long> cartIds) {
        // 1. 查出全部请求 cart
        List<Cart> carts = cartMapper.selectByIds(cartIds);
        if (carts.size() != cartIds.size()) {
            throw new OrderException("部分购物车记录不存在");
        }
        // 2. 越权校验
        for (Cart c : carts) {
            if (!c.getUserId().equals(userId)) {
                throw new OrderException("无权结算他人的购物车");
            }
        }
        // 3. 检查下架
        Map<Long, Cart> cartMap = new HashMap<>();
        for (Cart c : carts) cartMap.put(c.getId(), c);

        List<Long> dishIds = carts.stream().map(Cart::getDishId).toList();
        Map<Long, DishClient.DishInfo> dishMap = dishClient.listByIds(dishIds).stream()
                .collect(Collectors.toMap(DishClient.DishInfo::id, d -> d));

        List<CartVO> vos = new ArrayList<>(carts.size());
        for (Cart c : carts) {
            DishClient.DishInfo info = dishMap.get(c.getDishId());
            if (info == null) {
                throw new OrderException("菜品已不存在，请移除后重试");
            }
            if (info.status() == null || info.status() != 1) {
                throw new OrderException("菜品【" + info.name() + "】已下架，请移除后结算");
            }
            CartVO vo = new CartVO();
            vo.setCartId(c.getId());
            vo.setUserId(c.getUserId());
            vo.setDishId(c.getDishId());
            vo.setDishName(info.name());
            vo.setDishPrice(info.price());
            vo.setDishImage(info.image());
            vo.setDishStatus(info.status());
            vo.setQuantity(c.getQuantity());
            vo.setSubtotal(info.price().multiply(java.math.BigDecimal.valueOf(c.getQuantity())));
            vo.setUpdateTime(c.getUpdateTime());
            vos.add(vo);
        }
        return vos;
    }

    @Override
    @Transactional
    public void consumeCheckedOut(Long userId, List<Long> cartIds) {
        if (cartIds == null || cartIds.isEmpty()) return;
        cartMapper.deleteByUserAndIds(userId, cartIds);
    }
}
package com.restaurant.order.controller;

import com.restaurant.order.dto.CartAddDTO;
import com.restaurant.order.dto.CartUpdateDTO;
import com.restaurant.order.entity.Cart;
import com.restaurant.order.service.CartService;
import com.restaurant.order.vo.CartVO;
import common.Result;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 购物车 REST 接口
 * 路径前缀：/cart
 */
@RestController
@RequestMapping("/cart")
public class CartController {

    @Autowired private CartService cartService;

    /** 加车 POST /cart/add */
    @PostMapping("/add")
    public Result<Cart> add(@Valid @RequestBody CartAddDTO dto) {
        return Result.success(cartService.addItem(dto));
    }

    /** 修改数量 POST /cart/update */
    @PostMapping("/update")
    public Result<Cart> update(@Valid @RequestBody CartUpdateDTO dto) {
        return Result.success(cartService.updateQuantity(dto));
    }

    /** 单删 GET /cart/delete/{cartId}?userId=1 */
    @GetMapping("/delete/{cartId}")
    public Result<Void> deleteOne(@PathVariable Long cartId,
                                  @RequestParam Long userId) {
        cartService.removeItem(cartId, userId);
        return Result.success();
    }

    /** 批量删除 POST /cart/delete/batch */
    @PostMapping("/delete/batch")
    public Result<Void> deleteBatch(@RequestParam Long userId,
                                    @RequestBody List<Long> cartIds) {
        cartService.removeItems(cartIds, userId);
        return Result.success();
    }

    /** 查询某用户购物车 GET /cart/list?userId=1 */
    @GetMapping("/list")
    public Result<List<CartVO>> list(@RequestParam Long userId) {
        return Result.success(cartService.listByUser(userId));
    }

    /** 清空购物车 GET /cart/clear?userId=1 */
    @GetMapping("/clear")
    public Result<Void> clear(@RequestParam Long userId) {
        cartService.clear(userId);
        return Result.success();
    }
}
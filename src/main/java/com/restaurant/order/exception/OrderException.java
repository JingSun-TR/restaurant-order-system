package com.restaurant.order.exception;

/**
 * 订单模块业务异常
 *
 * 与 common.BusinessException 区别：
 *   - common.BusinessException 是全局通用
 *   - 这里补一个订单模块专属的，方便后面按模块聚合异常码（如 ORDER_001/002...）
 *
 * 现阶段直接复用父类构造即可，保留独立类以便后续扩展（如 ORDER_NOT_FOUND 等枚举码）
 */
public class OrderException extends RuntimeException {
    public OrderException(String message) {
        super(message);
    }
}
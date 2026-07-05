# 订单 + 购物车 模块（组员B）

> B 组核心交付：系统最核心的点餐交易流程。
> 路径：`com.restaurant.order.*`，REST 前缀 `/cart` 与 `/order`。
>
> ⚠️ 本模块的代码边界（如其他组补全代码）见顶层 [README.md §"B 组稳定性契约"](../README.md) 与 [ACKNOWLEDGEMENTS.md §三](../ACKNOWLEDGEMENTS.md)。

## 模块结构

```
src/main/java/com/restaurant/order/
├── entity/         Cart, Orders, OrderItem
├── dto/            CartAddDTO, CartUpdateDTO, OrderCreateDTO, OrderCancelDTO
├── vo/             CartVO, OrderVO, OrderItemVO, OrderStatisticsVO
├── mapper/         CartMapper, OrdersMapper, OrderItemMapper (MyBatis)
├── service/        DishClient(接口), MockDishClient, CartService, OrderService + impl
├── exception/      OrderException
└── controller/     CartController, OrderController
```

## 数据库

执行 `src/main/resources/sql/cart_order.sql` 建表：
- `ro_cart` 购物车（联合唯一 `(user_id, dish_id)`）
- `ro_orders` 订单主表（含状态机、金额、时间戳）
- `ro_order_item` 订单明细（**价格快照**：dish_name/dish_price 落库）

## 与 A 组的对接点（关键！）

订单模块**不直接依赖** A 组的 Dish 表，通过 `DishClient` 接口访问：
- A 组只需写一个 `DishClient` 实现注入 Spring 容器，`MockDishClient` 自动让位
- 字段名 `id, name, price, image, status` 是约定；不一致时改 `DishClient` 实现即可

## 核心设计亮点（老师重点关注）

| 问题 | 解法 |
|---|---|
| 同一菜品重复加车 | `INSERT ... ON DUPLICATE KEY UPDATE` + `(user_id, dish_id)` 联合唯一键 |
| 订单并发安全 | `UPDATE WHERE status = #{fromStatus}` CAS，影响行数=0 即状态变更失败 |
| 历史订单价格漂移 | `ro_order_item` 落 `dish_name/dish_price/subtotal_amount` 快照 |
| 金额精度 | 全用 `DECIMAL(10,2)`，禁止 `double` |
| 越权结算 | 批量结算时校验 `cart.userId == request.userId` |
| 跨模块解耦 | `DishClient` 接口 + `@ConditionalOnMissingBean`，A 组 Dish 上线自动替换 |

## 订单状态机

```
        创建订单
            │
            ▼
   ┌─→ 0 待支付 ──pay──→ 1 已支付 ──finish──→ 2 已完成 (终态)
   │        │
   │        └─cancel──────→ 3 已取消 (终态)
   │
   └──cancel（从 0 或 1 状态都可以）
```

终态判定：`isFinalStatus()` 返回 true 后，任何状态变更都会被 CAS 拒绝。

## REST 接口列表

### 购物车 `/cart`

| 方法 | 路径 | 入参 | 说明 |
|---|---|---|---|
| POST | `/cart/add` | `{userId, dishId, quantity}` | 加车（同一菜品自动+1） |
| POST | `/cart/update` | `{cartId, quantity}` | 改数量 |
| GET | `/cart/delete/{cartId}?userId=` | — | 单删 |
| POST | `/cart/delete/batch?userId=` | `[cartId,...]` | 批量删 |
| GET | `/cart/list?userId=` | — | 查购物车（含菜品快照） |
| GET | `/cart/clear?userId=` | — | 清空 |

### 订单 `/order`

| 方法 | 路径 | 入参 | 说明 |
|---|---|---|---|
| POST | `/order/create` | `{userId, cartIds[], tableId?, remark?}` | 创建订单（事务） |
| GET | `/order/pay/{orderId}?userId=` | — | 模拟支付 |
| POST | `/order/cancel` | `{orderId, userId, reason?}` | 取消 |
| GET | `/order/finish/{orderId}` | — | 完成（管理员） |
| GET | `/order/detail/{orderId}?userId=` | — | 订单详情 |
| GET | `/order/list?userId=&status=` | — | 订单列表（status 可选） |
| GET | `/order/statistics` | — | 统计（累计/状态分布/近7日） |

返回统一封装 `common.Result<T>`： `{code:200, msg:"操作成功", data:{...}}`。

## 测试

`mvn test` 在 H2 内存库上跑（`@ActiveProfiles("test")`），**13/13 全绿**。

`src/test/java/com/restaurant/order/OrderFlowTest.java` 覆盖：
- 加车增量不重复
- 下架/不存在菜品拦截
- 越权删除/结算拦截
- 价格快照正确性
- 状态机：支付→完成、取消→终态、二次支付失败

## 运行

```bash
# 1. 启动 MySQL，执行 sql/cart_order.sql
mysql -u root -p restaurant_db < src/main/resources/sql/cart_order.sql

# 2. 启动 Spring Boot（组长 A 跑这一步）
mvn spring-boot:run

# 3. 跑 B 组的单测（不需要真 MySQL）
mvn test
```

## 数据库兼容性

- 生产：MySQL 8.0+
- 测试：H2 (MySQL 兼容模式)
- SQL 已规避方言差异：起始日期由 Java 层 `LocalDate.now().minusDays(7)` 算好后传 `java.sql.Date`，避免 `INTERVAL ? DAY` 在 H2 报错
- 关键字 `day` 在 SQL 中加双引号转义，MySQL/H2 双兼容
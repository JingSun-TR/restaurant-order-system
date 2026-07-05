# 组员B 交付索引 —— 订单 + 购物车模块

> 课程：Web 应用系统开发 / 数据库系统设计
> 组员：B（后端业务开发）
> 模块：系统核心的点餐交易流程（老师最看重的模块）
> 交付日期：2026-07
> 验证状态：`mvn test` ✅ **13/13 全绿**

> 仓库级导航（5 人分工、运行方式、A/B/C/D/E 各组覆盖情况）见根目录 [README.md](../README.md)；
> B 组文件清单与验证步骤见 [members/B/README.md](../members/B/README.md)。

---

## 一、交付清单速览

| 类别 | 数量 | 路径 |
|---|---|---|
| Java 源文件 | 23 | `src/main/java/com/restaurant/order/` |
| MyBatis XML | 3 | `src/main/resources/mapper/` |
| 建表 SQL | 1 | `src/main/resources/sql/cart_order.sql` |
| 测试用例代码 | 1 | `src/test/java/com/restaurant/order/OrderFlowTest.java` |
| 测试 SQL | 1 | `src/test/resources/sql/test_data.sql` |
| 设计报告 | 1 | `report/系统详细设计_订单与购物车模块.md` |
| 测试用例文档 | 1 | `report/测试用例_订单与购物车模块.md` |
| 模块 README | 1 | `README_ORDER.md` |

---

## 二、代码产出（按层）

### Controller（2 个，REST 接口）

| 文件 | 路径前缀 | 接口数 |
|---|---|---|
| `CartController.java` | `/cart/*` | 6 |
| `OrderController.java` | `/order/*` | 7 |

### Service（2 个接口 + 2 个实现 + 1 个跨模块抽象）

| 文件 | 职责 |
|---|---|
| `service/DishClient.java` | 跨模块抽象（A 组 Dish 接口契约） |
| `service/MockDishClient.java` | 默认实现（A 组未上线时自动启用） |
| `service/CartService.java` + `impl/CartServiceImpl.java` | 购物车业务 |
| `service/OrderService.java` + `impl/OrderServiceImpl.java` | 订单业务（含状态机） |

### Mapper（3 个接口 + 3 个 XML）

| 文件 | 操作的表 |
|---|---|
| `CartMapper.java` + `CartMapper.xml` | `ro_cart` |
| `OrdersMapper.java` + `OrdersMapper.xml` | `ro_orders` |
| `OrderItemMapper.java` + `OrderItemMapper.xml` | `ro_order_item` |

### Entity / DTO / VO（17 个）

```
entity/   Cart, Orders, OrderItem
dto/      CartAddDTO, CartUpdateDTO, OrderCreateDTO, OrderCancelDTO
vo/       CartVO, OrderVO, OrderItemVO, OrderStatisticsVO
exception/ OrderException
```

---

## 三、报告产出

| 文档 | 内容 | 行数级别 |
|---|---|---|
| `report/系统详细设计_订单与购物车模块.md` | 11 章 + 2 附录，含架构图、ER 图、状态机图、6 个 Q&A | 约 380 行 |
| `report/测试用例_订单与购物车模块.md` | 12 个标准格式用例 + 覆盖矩阵 + 复现步骤 | 约 270 行 |
| `README_ORDER.md` | 模块快速上手 + 接口表 + 兼容性说明 | 约 100 行 |

**报告章节对照**：

- 设计报告 §一~四：模块定位 / 架构 / 数据库 / 状态机（基础知识）
- 设计报告 §五~七：业务流程 / 异常 / 与 A 组解耦（核心设计）
- 设计报告 §八~九：测试 / 跨库兼容（工程化）
- 设计报告 §十：**老师可能问的问题与回答**（6 个高频 Q&A，重点看）
- 设计报告 §十一 + 附录：改进项 / 接口表 / 源码清单

---

## 四、测试验证

### 一句话验证

```bash
mvn clean test
```

### 最新实测结果（2026-07-05 13:47 跑通）

```
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 12.27 s -- in com.restaurant.order.OrderFlowTest
[INFO] Tests run: 1,  Failures: 0, Errors: 0, Skipped: 0, Time elapsed:  0.10 s -- in com.restaurant.restaurant.RestaurantApplicationTests
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  27.978 s
```

### 12 个用例逐个耗时（实际执行）

| 用例 | 耗时 |
|---|---|
| `testCreateOrder_othersCart_forbidden` | 2.356 s |
| `testOrderStateMachine_cancel_unpaid_ok` | 0.060 s |
| `testStatistics` | 0.069 s |
| `testOrderStateMachine_cancel_finished_forbidden` | 0.036 s |
| `testCreateOrder_snapshotPrice` | 0.048 s |
| `testAddItem_incrementsOnDuplicate` | 0.025 s |
| `testUpdateQuantity` | 0.039 s |
| `testAddItem_nonexistentRejected` | 0.017 s |
| `testOrderStateMachine_pay_finish` | 0.036 s |
| `testDeleteOthersCart_forbidden` | 0.019 s |
| `testAddItem_offShelfRejected` | 0.014 s |
| `testOrderStateMachine_doublePay_forbidden` | 0.028 s |

> `testCreateOrder_othersCart_forbidden` 耗时较长（2.3s）是因为用例类首次创建 Spring 上下文（Spring Boot Test 的特性），其余用例复用同一个上下文，单个 < 100 ms。

### 关键日志片段（CAS 状态机实测生效）

```
DEBUG OrdersMapper.updateStatusIfMatch :
    ==>  Preparing: UPDATE ro_orders SET status = ?, update_time = ?, pay_time = ?
                    WHERE id = ? AND status = ?
    ==>  Parameters: 1(Integer), 2026-07-05T13:47:20.751(LocalDateTime), ..., 6(Long), 0(Integer)
    <==    Updates: 1                              ← 第一次支付，CAS 成功

DEBUG OrdersMapper.updateStatusIfMatch :
    ==>  Preparing: UPDATE ro_orders SET status = ?, update_time = ?, pay_time = ?
                    WHERE id = ? AND status = ?
    ==>  Parameters: 1(Integer), ..., 6(Long), 0(Integer)
    <==    Updates: 0                              ← 第二次支付，CAS 拒绝（业务层抛异常）
```

**这段日志直接证明 `WHERE id=? AND status=0` 的并发安全机制生效**：第一次 `Updates:1`，第二次 `Updates:0`，对应测试用例 `testOrderStateMachine_doublePay_forbidden` 通过。

### 详细报告位置

```bash
# Surefire 文本报告
target/surefire-reports/com.restaurant.order.OrderFlowTest.txt

# Surefire XML 报告（含每个用例的 <testcase> 节点）
target/surefire-reports/TEST-com.restaurant.order.OrderFlowTest.xml
```

### 仅跑 B 组业务用例

```bash
mvn test -Dtest=OrderFlowTest
```

---

## 五、快速上手

### 5.1 环境

- Java 17（项目已配 `pom.xml`）
- MySQL 8.0+（生产）/ H2（测试，已配）
- Maven 3.6+

### 5.2 启动步骤

```bash
# 1. 启动 MySQL，建库
mysql -u root -p
> CREATE DATABASE restaurant_db DEFAULT CHARSET utf8mb4;
> exit

# 2. 执行 B 组建表脚本
mysql -u root -p restaurant_db < src/main/resources/sql/cart_order.sql

# 3. 跑整个 Spring Boot 项目（A 组执行）
mvn spring-boot:run

# 4. 验证订单模块（任何时候都可独立跑）
mvn test -Dtest=OrderFlowTest
```

### 5.3 接口调用示例（curl）

```bash
# 加车
curl -X POST http://localhost:8080/cart/add \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"dishId":1,"quantity":2}'

# 查询购物车
curl "http://localhost:8080/cart/list?userId=1"

# 结算创建订单
curl -X POST http://localhost:8080/order/create \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"cartIds":[1,2],"remark":"请少辣"}'

# 支付
curl "http://localhost:8080/order/pay/1?userId=1"

# 统计
curl "http://localhost:8080/order/statistics"
```

完整接口表见 `README_ORDER.md` 或设计报告 §附录 A。

---

## 六、与 A 组对接点（关键）

### 6.1 数据库

B 组用了 `ro_` 前缀的表名（`ro_cart` / `ro_orders` / `ro_order_item`），**不会与 A 组冲突**。

A 组需要：
- 建 `dish` / `user` / `table_*` 等表（B 组不直接建，假设 A 组负责）
- A 组的 `user.id` 与 B 组的 `user_id` 关联
- A 组的 `dish.id` 与 B 组的 `dish_id` 关联

### 6.2 Java 接口

B 组**通过接口依赖** A 组的 Dish 模块：

```java
public interface DishClient {
    DishInfo getById(Long dishId);
    List<DishInfo> listByIds(List<Long> dishIds);
    boolean isOnSale(Long dishId);

    record DishInfo(Long id, String name, BigDecimal price,
                    String image, Integer status) {}
}
```

A 组**只需写一个实现**即可替换默认的 `MockDishClient`：

```java
@Component
public class DishClientImpl implements DishClient {
    @Autowired private DishMapper dishMapper;  // A 组的

    @Override
    public DishInfo getById(Long dishId) {
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) return null;
        return new DishInfo(dish.getId(), dish.getName(),
                            dish.getPrice(), dish.getImage(),
                            dish.getStatus());
    }
    // ... 其他方法同理
}
```

只要 A 组的 Dish 实体字段（`id/name/price/image/status`）含义一致，B 组无需任何改动。

### 6.3 Controller 注册

B 组的两个 Controller 都在 `com.restaurant.order.controller` 包下，被启动类的 `@ComponentScan("com.restaurant")` 自动扫描。**A 组无需手动注册**。

但有个例外：**Mapper 扫描**已经被限定到 B 组：

```java
// src/main/java/com/restaurant/restaurant/RestaurantApplication.java
@MapperScan(basePackages = "com.restaurant.order.mapper")
```

如果 A 组也用 MyBatis Mapper，**需要**：
1. 在 `pom.xml` 已经有的 MyBatis 依赖下加 A 组的 Mapper
2. 把 `@MapperScan` 改成 `com.restaurant` 范围，或额外加 `@MapperScan("com.restaurant.xxx.mapper")`（Spring 允许多个）

---

## 七、设计亮点（汇报 / 答辩要点）

> 老师可能从这 4 个角度追问，提前准备好回答

### 亮点 1：订单状态机并发安全（CAS）

```sql
UPDATE ro_orders SET status=?
WHERE id=? AND status=?   -- 前置状态匹配才更新
```

- 0 行影响 = 状态已被并发改 → 抛异常
- 不依赖悲观锁，性能好
- 数据库层兜底，业务层只需关注业务规则

### 亮点 2：加车幂等

```sql
INSERT INTO ro_cart (...) VALUES (...)
ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)
```

- 联合唯一键 `(user_id, dish_id)` 兜底
- 并发加车只会触发 1 次 INSERT + 1 次 UPDATE
- 无需应用层并发锁

### 亮点 3：价格快照

`ro_order_item` 落 `dish_name/dish_price/subtotal_amount`：

- 菜品涨价 → 历史订单金额不变（财务合规）
- 菜品下架 → 历史订单仍能正确显示
- 菜品删除 → 历史订单不丢数据

### 亮点 4：与 A 组解耦

`DishClient` 接口 + `@ConditionalOnMissingBean`：

- A 组 Dish 上线前 → `MockDishClient` 生效，B 组可独立测试
- A 组 Dish 上线后 → 自动替换，零迁移成本
- 字段调整只需改一个实现类

---

## 八、目录树

```
restaurant-order-system-master/
├── pom.xml                                  [已改] 加 h2 test-scope
├── README.md                                [团队级] 5 人分工 + 顶层导航（替换原空白文件）
├── README_ORDER.md                          [新增] B 组模块 README
├── members/                                 [新增] 5 人分工索引（仅 B 组文件清单）
│   └── B/README.md                          ← B 组文件 → 实际路径的映射
├── report/                                  [新增]
│   ├── README_INDEX.md                      ← 你正在看
│   ├── 系统详细设计_订单与购物车模块.md
│   └── 测试用例_订单与购物车模块.md
├── src/main/java/com/restaurant/
│   ├── restaurant/
│   │   └── RestaurantApplication.java       [已改] 加 ComponentScan + MapperScan
│   ├── common/                              [原 A 组，未动]
│   └── order/                               [新增] B 组核心代码（23 个文件）
└── src/main/resources/
    ├── application.yml                      [原 A 组，未动]
    ├── mapper/                              [新增] B 组 XML（3 个）
    └── sql/cart_order.sql                   [新增] B 组建表
```

---

## 九、给 A 组的协作清单

A 组需要做的事（建议同步给 A 组组长）：

- [ ] 把 `pom.xml` 里的 MyBatis 依赖已 OK
- [ ] 实现 `DishClient` 接口（A 组的 DishMapper 用上）
- [ ] 用户/桌台表结构定下来后，告诉我，我再 review 外键关联
- [ ] 如果 A 组要加 Swagger / Knife4j，告诉我依赖版本，我加注解
- [ ] 决定 Controller 路径前缀（`/cart` / `/order` 已被我用）

---

## 十、紧急情况应对

| 问题 | 应对 |
|---|---|
| 老师要求演示 | `mvn test` 跑通 → 启动服务 → curl 演示接口 |
| 老师追问技术细节 | 看 `report/系统详细设计_订单与购物车模块.md` §十 Q&A |
| 老师要求补充测试 | 看 `report/测试用例_订单与购物车模块.md` §三"未覆盖场景"，按需补 |
| A 组 Dish 接口对不上 | 改 `DishClientImpl` 一个类，B 组不动 |
| 编译失败 | `mvn clean compile -X` 看详细错误 |
| 测试失败 | `cat target/surefire-reports/*.txt` 看具体失败用例 |

---

## 联系 / 反馈

组员 B：详见课程分组表
模块负责人：B 组组长
文档版本：v1.0 / 2026-07
最后验证：`mvn test` 13/13 ✅

— END —
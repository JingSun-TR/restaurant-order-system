# 组员 B 交付清单 — 订单 + 购物车核心模块

> 仓库里 **只有 B 组的产出** 是完整交付。
> A / C / D / E 组的代码暂未并入本仓库，需各组补齐。
> 本目录是 B 组文件的导航清单，**不**复制源代码（保持 Spring Boot 默认 `src/` 结构，运行零影响）。
>
> ⚠️ **代码边界（其他组改动禁止项）见顶层 [README.md §"B 组稳定性契约"](../README.md) 与 [ACKNOWLEDGEMENTS.md §三](../ACKNOWLEDGEMENTS.md)。**

---

## 0. 代码归属声明（验收口径）

本仓库由**三家代码混编**，给出精确分账以避免误把整仓归到 B 组名下：

### 0.1 B 组新增文件（37 个） —— **核心交付**

| 类别 | 路径 | 文件数 |
|---|---|---|
| 业务代码 | `src/main/java/com/restaurant/order/**` | **23 Java** |
| MyBatis XML | `src/main/resources/mapper/*.xml` | **3 XML** |
| SQL 脚本 | `src/main/resources/sql/cart_order.sql` `demo_data.sql`；`src/test/resources/sql/test_data.sql` | 3 |
| 测试 | `src/test/java/com/restaurant/order/OrderFlowTest.java`；`src/test/resources/application-test.yml` | 2 |
| dev profile 配置 | `src/main/resources/application-dev.yml` | 1 |
| 模块 README | `README_ORDER.md` | 1 |
| 设计/测试报告 | `report/PROJECT_FOR_MIMO.md` `README_INDEX.md` `系统详细设计_订单与购物车模块.md` `测试用例_订单与购物车模块.md` | 4 |

**合计 37 个文件，全部 B 组所写。**

### 0.2 B 组改过的 A 组原始文件（4 个）

| 文件 | B 组做了什么 |
|---|---|
| `pom.xml` | 加 H2 依赖（默认 compile）；spring-boot-maven-plugin 的 `<skip>true</skip>` → `<skip>false</skip>` |
| `src/main/java/com/restaurant/restaurant/RestaurantApplication.java` | 最简启动类上叠加 `@ComponentScan({"com.restaurant","common"})` + `@MapperScan("com.restaurant.order.mapper")` |
| `src/test/java/com/restaurant/restaurant/RestaurantApplicationTests.java` | 加 `@ActiveProfiles("test")` 切到 H2 测试库 |
| `src/main/resources/static/index.html` | 上游是 5 行 `hello word`；B 组替换为 500 行演示 SPA |

### 0.3 A 组原始、**未动过**（6 个）—— 是 A 组留在仓里的成品

| 文件 | 是什么 |
|---|---|
| `src/main/java/common/Result.java` | 统一返回包装 `{code, msg, data}` |
| `src/main/java/common/Constant.java` | 全局常量 |
| `src/main/java/common/BusinessException.java` | 业务异常基类 |
| `src/main/java/common/GlobalExceptionHandler.java` | `@RestControllerAdvice` 全局异常处理（注：异常时 HTTP status 仍返回 200，已记入 [VERIFY.md 第 6 节](../VERIFY.md)） |
| `src/main/resources/application.yml` | 生产 MySQL 配置（`root/root`） |
| `.gitignore` | 标准 Spring Boot / IDEA 忽略项 |

> A 组的"登录/注册/权限/菜品表/管理员后台"业务**未实现或未并入**本仓库。验收时**不要假设**这部分代码存在。

### 0.4 仓库包装层 / 文档（我加的，6 个文件）—— **不属于任何组**

| 文件 | 作用 |
|---|---|
| 根目录 `README.md` | 5 人分工 + 项目状态 + 运行方式（替换原 0 字节空文件） |
| `LICENSE` | MIT（上游未指定 LICENSE，按惯例补） |
| `ACKNOWLEDGEMENTS.md` | 上游 gitee 致谢 + B 组代码边界契约 |
| `.gitattributes` | 强制文本 LF 行尾 |
| `VERIFY.md` | 在另一台电脑 IDEA 上跑通本项目的完整指南（验收必读） |
| `members/B/README.md` | 本文件（B 组文件清单 + 归属声明） |

---

### 一句话归属口径

> 本仓库 = **B 组完整实现（37 新增 + 4 改过）+ A 组基础骨架（6 个文件）+ 项目包装层（5 个文档）**。
> 验收交付给老师时别说"B 组独写"，应说"B 组完整实现 + A 组基础骨架，A/C/D/E 组业务代码后续并入"。

---

## 1. 负责范围（来自团队分工）

- 购物车全套逻辑（加车 / 增减数量 / 删除 / 批量删除 / 批量结算）
- 订单全套逻辑（创建 / 模拟支付 / 取消 / 完成 / 详情 / 列表 / 统计）
- 订单状态机：0 待支付 → 1 已支付 → 2 已完成（终态）；任意非终态 → 3 已取消（终态）
- 与 A 组通过 `DishClient` 接口解耦：A 组 Dish 上线后 `MockDishClient` 自动让位

---

## 2. 文件清单（实际位置）

### 2.1 业务代码（23 个 Java 文件）

所有文件在 `src/main/java/com/restaurant/order/` 下：

| 子包 | 文件 | 职责 |
|---|---|---|
| `entity/` | `Cart.java` | 购物车实体，对应 `ro_cart` 表 |
| `entity/` | `Orders.java` | 订单实体（状态常量 + 终态判定 `isFinalStatus()`） |
| `entity/` | `OrderItem.java` | 订单明细（含价格快照字段） |
| `dto/` | `CartAddDTO.java` | 加车请求 |
| `dto/` | `CartUpdateDTO.java` | 改数量请求 |
| `dto/` | `OrderCreateDTO.java` | 结算请求 `{userId, cartIds[], tableId?, remark?}` |
| `dto/` | `OrderCancelDTO.java` | 取消请求 |
| `vo/` | `CartVO.java` | 购物车展示（含菜品快照 + 小计） |
| `vo/` | `OrderVO.java` | 订单展示（含明细列表 + `statusText`） |
| `vo/` | `OrderItemVO.java` | 订单明细展示 |
| `vo/` | `OrderStatisticsVO.java` | 统计结果（累计 / 状态分布 / 近 7 日） |
| `mapper/` | `CartMapper.java` | 8 个方法：CRUD + `upsertAddQuantity`（关键） |
| `mapper/` | `OrdersMapper.java` | 含 `updateStatusIfMatch`（CAS 状态机核心） |
| `mapper/` | `OrderItemMapper.java` | `batchInsert` + 按订单查 |
| `service/` | `DishClient.java` | 跨模块抽象（A 组 Dish 接口契约） |
| `service/` | `MockDishClient.java` | 默认实现，5 个测试菜品（4 号下架） |
| `service/` | `CartService.java` | 购物车业务接口 |
| `service/impl/` | `CartServiceImpl.java` | 购物车业务实现（加车幂等、越权防护） |
| `service/` | `OrderService.java` | 订单业务接口 |
| `service/impl/` | `OrderServiceImpl.java` | 订单业务实现（状态机 + 价格快照 + 统计） |
| `exception/` | `OrderException.java` | 模块业务异常（继承 RuntimeException） |
| `controller/` | `CartController.java` | `/cart/*` 6 个接口 |
| `controller/` | `OrderController.java` | `/order/*` 7 个接口 |

### 2.2 MyBatis XML（3 个）

```
src/main/resources/mapper/CartMapper.xml        upsertAddQuantity 用 ON DUPLICATE KEY UPDATE
src/main/resources/mapper/OrdersMapper.xml      updateStatusIfMatch CAS；sumDailyAmount 注意 "day" 双引号转义
src/main/resources/mapper/OrderItemMapper.xml   batchInsert 用 foreach
```

### 2.3 SQL 脚本

| 文件 | 用途 |
|---|---|
| `src/main/resources/sql/cart_order.sql` | 生产建表（MySQL 8.0）— 3 张表 `ro_cart` `ro_orders` `ro_order_item` |
| `src/main/resources/sql/demo_data.sql` | 演示种子数据（`dev` profile 自动加载） |
| `src/test/resources/sql/test_data.sql` | 测试种子数据（`test` profile 自动加载） |

3 张表统一前缀 `ro_`（restaurant-order），不与 A 组的表冲突。索引命名都加表前缀
（`idx_cart_*` / `idx_orders_*` / `idx_item_*`），避免 H2 MySQL 模式下同名冲突。

### 2.4 配置改动（B 组调整过的原有文件）

| 文件 | 改动 |
|---|---|
| `pom.xml` | ① H2 依赖去 `<scope>test</scope>` 让默认 compile，演示模式也能用 ② `spring-boot-maven-plugin` 的 `<skip>true</skip>` 改 `<skip>false</skip>`，让 `mvn package` 能打 fat jar |
| `src/main/java/com/restaurant/restaurant/RestaurantApplication.java` | 加 `@ComponentScan({"com.restaurant", "common"})` 扫描 A 组基础包；加 `@MapperScan("com.restaurant.order.mapper")` 仅扫 B 组 mapper |
| `src/main/resources/application-dev.yml` | **新增**——H2 内存库 + 自动建表 + 加载 `demo_data.sql` + `app.dish.mock:true` 启用 MockDishClient |

> A 组的 `application.yml` / `RestaurantApplication.java` 骨架 / `common/*` 是 A 组基础组件，B 组只做了最小修改（添加注解），未动业务逻辑。

### 2.5 演示页

| 文件 | 说明 |
|---|---|
| `src/main/resources/static/index.html` | 单页 SPA，500 行。所有按钮通过 `fetch` 调用 REST 接口，浏览器直接打开 `http://localhost:8080/` 即可演示，无需任何额外服务器 |

### 2.6 测试

| 文件 | 说明 |
|---|---|
| `src/test/java/com/restaurant/order/OrderFlowTest.java` | **12 个业务用例**：加车幂等、下架/不存在菜品拦截、越权删除/结算、价格快照正确性、状态机四种路径、统计 |
| `src/test/java/com/restaurant/restaurant/RestaurantApplicationTests.java` | **1 个冒烟用例**（Spring 上下文加载） |

合计 **13 / 13 全绿**。运行 `mvn test` 验证。

### 2.7 B 组负责的文档

| 文件 | 内容 |
|---|---|
| `report/系统详细设计_订单与购物车模块.md` | 11 章 + 2 附录，含架构图、ER 图、状态机图、6 个老师 Q&A |
| `report/测试用例_订单与购物车模块.md` | 12 个标准格式测试用例 |
| `report/PROJECT_FOR_MIMO.md` | 喂给 AI 审查用的项目导航 |
| `report/README_INDEX.md` | B 组交付索引 |
| `README_ORDER.md` | B 组模块快速上手 |

---

## 3. 核心设计点（老师重点关注）

> 完整解释见 `report/系统详细设计_订单与购物车模块.md`，这里只指路。

1. **CAS 状态机并发安全** — `OrdersMapper.xml` 的 `updateStatusIfMatch`：
   `WHERE id=? AND status=?` 仅当前置状态匹配才更新，返回影响行数 = 0 即并发拒绝
2. **加车幂等** — `CartMapper.xml` 的 `upsertAddQuantity`：
   `INSERT ... ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)`，依赖 `(user_id, dish_id)` 联合唯一键
3. **价格快照** — `OrderServiceImpl.createOrder` 写明细时不查菜品表，**写死** `dish_name` / `dish_price` / `subtotal_amount`；下游菜品涨价/下架/删除都不影响历史订单
4. **与 A 组解耦** — `DishClient` 接口 + `MockDishClient` 上的
   `@ConditionalOnMissingBean(value = DishClient.class, ignored = MockDishClient.class)`；
   A 组 `@Component` 实现一上线，Mock 自动让位，零迁移成本

---

## 4. 验证步骤

### 4.1 跑单测（无需 MySQL）

```bash
export PATH=/home/jsuns/miniconda3/envs/java17-build/bin:$PATH  # 自带 Java 17
mvn test -Dtest=OrderFlowTest
```

预期：`Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`

### 4.2 演示模式（H2 内存库）

```bash
mvn package -DskipTests
java -jar target/restaurant-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

浏览器打开 `http://localhost:8080/` 即可。

### 4.3 一组 curl 示例

```bash
# 加车
curl -X POST http://localhost:8080/cart/add \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"dishId":1,"quantity":2}'

# 查购物车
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

---

## 5. 与 A 组的契约

A 组的 Dish 模块需要：

1. **数据库**：建 `dish` `category` 表（字段约定：`id, name, price, image, status`）
2. **Java**：实现 `com.restaurant.order.service.DishClient` 接口（3 方法：`getById` `listByIds` `isOnSale`），用 `@Component` 注入 Spring 容器
3. **生效机制**：A 组 `DishClient` 实现注册为 Bean 后，`MockDishClient` 因 `@ConditionalOnMissingBean(DishClient.class)` 自动让位，订单模块零改动

如果 A 组字段命名与约定不一致，改 A 组的 `DishClientImpl` 单文件即可，**不动 B 组任何一行**。

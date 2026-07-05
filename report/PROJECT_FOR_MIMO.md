# 项目说明 —— 给 MiMo Code 检查用

> 餐厅点餐系统，B 组（订单 + 购物车模块）的完整说明
> 检查重点：后端业务代码 + 演示页 + 测试 + 配置改动

---

## 一、项目位置

**根目录**：
```
/mnt/c/Users/jsuns/Downloads/feire/restaurant-order-system-master/restaurant-order-system-master
```

> ⚠️ 路径在 Windows 挂载的 `/mnt/c/` 下，访问速度可能慢一点，但不影响运行。

**建议检查时直接进入**：
```bash
cd /mnt/c/Users/jsuns/Downloads/feire/restaurant-order-system-master/restaurant-order-system-master
```

---

## 二、技术栈

| 项 | 版本/选型 |
|---|---|
| Java | 17 |
| Spring Boot | 3.0.2 |
| MyBatis | 3.0.0 (`mybatis-spring-boot-starter`) |
| MySQL | 8.0（生产）/ H2（演示与测试，MySQL 兼容模式） |
| Lombok | ✅ 用了 |
| Maven | 3.6+ |

---

## 三、Maven 命令速查

```bash
# 必须先用 conda env 的 java/mvn（系统里没装）
export PATH=/home/jsuns/miniconda3/envs/java17-build/bin:$PATH

# 编译
mvn compile

# 跑测试（13 个用例，应全绿）
mvn test

# 打 jar 包（演示模式需要）
mvn package -DskipTests

# 清理
mvn clean
```

**预期输出**：`Tests run: 13, Failures: 0, Errors: 0, Skipped: 0` + `BUILD SUCCESS`

---

## 四、B 组新增/修改的文件清单

> 这是核心检查范围。A 组的原始文件（`common/*`、`application.yml`、`RestaurantApplication.java` 起点）不在 B 组职责范围内，但其中部分被 B 组微调过，会单独标出。

### 4.1 Java 源文件（B 组新增，23 个）

全部在 `src/main/java/com/restaurant/order/` 下：

```
com/restaurant/order/
├── entity/
│   ├── Cart.java              购物车实体，对应 ro_cart 表
│   ├── Orders.java            订单实体（含状态常量 + 终态判定 isFinalStatus）
│   └── OrderItem.java         订单明细实体（含价格快照字段）
│
├── dto/
│   ├── CartAddDTO.java        加车请求
│   ├── CartUpdateDTO.java     修改数量请求
│   ├── OrderCreateDTO.java    结算请求（userId + cartIds[] + tableId? + remark?）
│   └── OrderCancelDTO.java    取消请求
│
├── vo/
│   ├── CartVO.java            购物车展示（含菜品快照）
│   ├── OrderVO.java           订单展示（含明细列表 + statusText）
│   ├── OrderItemVO.java       订单明细展示
│   └── OrderStatisticsVO.java 统计结果
│
├── mapper/
│   ├── CartMapper.java        8 个方法：CRUD + upsertAddQuantity（关键）
│   ├── OrdersMapper.java      含 updateStatusIfMatch（CAS 状态机核心）
│   └── OrderItemMapper.java   batchInsert + 按订单查
│
├── service/
│   ├── DishClient.java        接口（与 A 组 Dish 模块解耦）
│   ├── MockDishClient.java    默认实现，5 个测试菜品
│   ├── CartService.java       接口
│   ├── CartServiceImpl.java   购物车业务
│   ├── OrderService.java      接口
│   └── OrderServiceImpl.java  订单业务（含状态机 + 价格快照 + 统计）
│
├── exception/
│   └── OrderException.java    模块业务异常（继承 RuntimeException）
│
└── controller/
    ├── CartController.java    /cart/* 共 6 个接口
    └── OrderController.java   /order/* 共 7 个接口
```

### 4.2 MyBatis XML 映射（3 个）

```
src/main/resources/mapper/
├── CartMapper.xml          upsertAddQuantity 用 ON DUPLICATE KEY UPDATE
├── OrdersMapper.xml        sumDailyAmount 注意 "day" 关键字用双引号转义
└── OrderItemMapper.xml     批量插入用 foreach
```

### 4.3 SQL 脚本（2 个）

```
src/main/resources/sql/cart_order.sql       生产建表（MySQL 8.0）
src/main/resources/sql/demo_data.sql        演示种子数据（dev profile 用）
```

⚠️ **注意**：还有一份 `src/test/resources/sql/test_data.sql` 是测试专用的，不要和 demo_data.sql 混淆。

### 4.4 配置改动（B 组调整的原有文件）

#### ① `pom.xml` —— B 组改过

**改动点**：
- 加 H2 依赖：原来是 `<scope>test</scope>`，B 组改成无 scope（runtime 隐式），因为演示模式也需要 H2
- Spring Boot Maven plugin 的 `<skip>true</skip>` → `<skip>false</skip>`，让 `mvn package` 能打 fat jar

```xml
<!-- B 组新增 -->
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <!-- 不写 scope，默认 compile → 演示/测试都能用 -->
</dependency>

<!-- B 组修改 -->
<plugin>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-maven-plugin</artifactId>
    ...
    <configuration>
        <skip>false</skip>  <!-- 原值 true，改 false -->
    </configuration>
</plugin>
```

#### ② `RestaurantApplication.java` —— B 组改过

**改动点**：
- 加 `@ComponentScan(basePackages = {"com.restaurant", "common"})` —— 必须包含 `common` 包，因为 A 组的 `GlobalExceptionHandler` 在那里（不在 `com.restaurant` 子包下）
- 加 `@MapperScan(basePackages = "com.restaurant.order.mapper")` —— 只扫 B 组 mapper，避免误识别 Service 接口

**⚠️ 重要**：A 组如果加自己的 mapper，需要扩展 `@MapperScan` 或再加一个。

#### ③ B 组新增的 `application-dev.yml`

演示用 H2 profile。**A 组的 `application.yml` 完全没动**，MySQL 配置原封不动。

切回 MySQL：去掉 `--spring.profiles.active=dev` 即可。

### 4.5 前端演示页（B 组新增）

```
src/main/resources/static/index.html
```

单页 SPA，含 6 个区块。所有按钮通过 fetch 调用 REST 接口，不需要任何额外服务器。

### 4.6 测试代码（B 组新增）

```
src/test/java/com/restaurant/order/OrderFlowTest.java   12 个业务用例
src/test/resources/application-test.yml                 H2 + test profile
src/test/resources/sql/test_data.sql                    测试种子数据
```

---

## 五、数据库设计

3 张表，统一前缀 `ro_`（restaurant-order），不与 A 组冲突：

| 表 | 关键字段 | 关键索引 |
|---|---|---|
| `ro_cart` | id, user_id, dish_id, quantity, create_time, update_time | `uk_user_dish (user_id, dish_id)` UNIQUE |
| `ro_orders` | id, order_no (业务订单号), user_id, total_amount (DECIMAL 10,2), status (0/1/2/3), pay_time, cancel_reason | `uk_order_no` UNIQUE, `idx_orders_user_status` |
| `ro_order_item` | id, order_id, dish_id, dish_name (快照), dish_price (快照), quantity, subtotal_amount (快照) | `idx_item_order`, `idx_item_dish` |

**索引命名**：所有索引都加了表前缀（`idx_cart_*` / `idx_orders_*` / `idx_item_*`），避免 H2 模式下重名冲突。

---

## 六、核心设计（老师重点）

### 6.1 状态机 CAS（最关键）

文件：`OrdersMapper.updateStatusIfMatch` + `OrdersMapper.xml` 对应 SQL

```sql
UPDATE ro_orders
SET status = #{toStatus},
    update_time = #{now},
    <if test="toStatus == 1">pay_time = #{now},</if>
    <if test="toStatus == 2">finish_time = #{now},</if>
    <if test="toStatus == 3">
        cancel_time = #{now},
        <if test="cancelReason != null">cancel_reason = #{cancelReason},</if>
    </if>
WHERE id = #{id} AND status = #{fromStatus}
```

返回受影响行数：=1 成功，=0 状态已被并发改。

### 6.2 加车幂等（关键）

文件：`CartMapper.xml` 的 `upsertAddQuantity`

```sql
INSERT INTO ro_cart (user_id, dish_id, quantity)
VALUES (#{userId}, #{dishId}, #{quantity})
ON DUPLICATE KEY UPDATE
    quantity   = quantity + VALUES(quantity),
    update_time = CURRENT_TIMESTAMP
```

依赖 `uk_user_dish (user_id, dish_id)` UNIQUE 键。

### 6.3 价格快照（关键）

`OrderItem` 实体里的 `dishName`、`dishPrice`、`subtotalAmount` 三个字段**不查菜品表**，下单瞬间写入。下游菜品涨价/下架都不影响历史订单。

### 6.4 与 A 组解耦（关键）

- `DishClient` 接口：订单模块只通过这个接口问菜品信息
- `MockDishClient` 默认实现，5 个测试菜品（4号是下架的，用于演示）
- A 组上线 DishClient 后会自动让位，无需改 B 组代码

---

## 七、REST 接口列表

### 购物车 `/cart`

| 方法 | 路径 | 入参 | 业务含义 |
|---|---|---|---|
| POST | `/cart/add` | `{userId, dishId, quantity}` | 加车（幂等累加） |
| POST | `/cart/update` | `{cartId, quantity}` | 改数量（直接覆盖） |
| GET | `/cart/delete/{cartId}?userId=` | — | 单删 |
| POST | `/cart/delete/batch?userId=` | `[cartId, ...]` | 批删 |
| GET | `/cart/list?userId=` | — | 查询（含菜品快照） |
| GET | `/cart/clear?userId=` | — | 清空 |

### 订单 `/order`

| 方法 | 路径 | 入参 | 业务含义 |
|---|---|---|---|
| POST | `/order/create` | `{userId, cartIds[], tableId?, remark?}` | 结算创建订单 |
| GET | `/order/pay/{orderId}?userId=` | — | 模拟支付 |
| POST | `/order/cancel` | `{orderId, userId, reason?}` | 取消 |
| GET | `/order/finish/{orderId}` | — | 完成（管理员） |
| GET | `/order/detail/{orderId}?userId=` | — | 详情（含明细） |
| GET | `/order/list?userId=&status=` | — | 列表（status 可选） |
| GET | `/order/statistics` | — | 统计 |

---

## 八、运行方式

### 8.1 演示模式（H2 内存库，最快）

```bash
export PATH=/home/jsuns/miniconda3/envs/java17-build/bin:$PATH
cd /mnt/c/Users/jsuns/Downloads/feire/restaurant-order-system-master/restaurant-order-system-master

# 打 jar
mvn package -DskipTests

# 启动
java -jar target/restaurant-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

**预期启动日志**（看到这两行就 OK）：
```
Tomcat started on port(s): 8080 (http)
Started RestaurantApplication in X.XXX seconds
```

然后浏览器打开：`http://localhost:8080/`

### 8.2 生产模式（MySQL）

```bash
# 1. 启动 MySQL，建库
mysql -u root -p
> CREATE DATABASE restaurant_db DEFAULT CHARSET utf8mb4;
> exit

# 2. 执行建表脚本
mysql -u root -p restaurant_db < src/main/resources/sql/cart_order.sql

# 3. 修改 application.yml 的 username/password（A 组预设的是 root/root）

# 4. 启动
java -jar target/restaurant-0.0.1-SNAPSHOT.jar
```

### 8.3 跑测试

```bash
mvn test
```

**预期**：`Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`

---

## 九、当前运行状态（截至 2026-07-05）

✅ **服务正在运行**：
- 进程：PID 19819（`proc_ac63c716cabf`）
- 端口：8080
- profile：dev（H2 内存库）
- 启动时间：14:01:56，已运行约 30 分钟

⚠️ **历史进程通知**：之前几次失败的启动尝试（缺 H2、缺 main-class 等）的退出通知，可能还会延迟到达几次，但都是死信，**不影响当前服务**。

---

## 十、检查时建议的关注点

如果 MiMo Code 要审查，建议按这个顺序：

1. **核心代码入口**：
   - `OrderServiceImpl.java`（业务逻辑核心，状态机、事务、价格快照）
   - `CartServiceImpl.java`（加车幂等、越权防护）
   - `OrdersMapper.xml` 的 `updateStatusIfMatch`（CAS 核心）

2. **关键 SQL**：
   - `CartMapper.xml` 的 `upsertAddQuantity`（ON DUPLICATE KEY UPDATE）
   - `OrdersMapper.xml` 的 `sumDailyAmount`（注意 `"day"` 双引号转义）

3. **测试覆盖**：
   - `OrderFlowTest.java` 12 个用例覆盖所有核心流程

4. **配置改动**：
   - `pom.xml` 两处改动
   - `RestaurantApplication.java` 扫描范围
   - `application-dev.yml` 新文件

5. **演示页**：
   - `static/index.html` 单文件 SPA，含 fetch 调用所有接口

---

## 十一、关键命令汇总（贴给 MiMo Code 直接复制用）

```bash
# 切换工作目录
cd /mnt/c/Users/jsuns/Downloads/feire/restaurant-order-system-master/restaurant-order-system-master

# 设置环境
export PATH=/home/jsuns/miniconda3/envs/java17-build/bin:$PATH

# 编译
mvn compile

# 测试（应 13/13 全绿）
mvn test

# 启动演示
mvn package -DskipTests && java -jar target/restaurant-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev

# 验证服务在跑
curl -s -o /dev/null -w "HTTP %{http_code}\n" http://localhost:8080/

# 看进程
ps aux | grep restaurant-0.0.1 | grep -v grep

# 停服务
kill 19819
```

---

## 十二、报告位置（如果需要交叉对照）

```
report/
├── README_INDEX.md                            交付索引（先看这个）
├── 系统详细设计_订单与购物车模块.md           11 章 + 2 附录，含架构图、ER图、Q&A
└── 测试用例_订单与购物车模块.md               12 个用例的标准表格

README_ORDER.md                                模块快速上手
```

---

## 十三、可能踩的坑（提前告知）

| 坑 | 现象 | 解决 |
|---|---|---|
| Maven 找不到 | `mvn: command not found` | 必须 `export PATH=/home/jsuns/miniconda3/envs/java17-build/bin:$PATH` |
| H2 ClassNotFound | `Cannot load driver class: org.h2.Driver` | H2 已改成 runtime scope，重打 jar 即可 |
| 端口占用 | `Web server failed to start. Port 8080 was already in use` | `lsof -i:8080` 查谁在用，杀掉 |
| 全局异常处理失效 | 业务异常返回 Spring 默认 500 JSON | 检查 `RestaurantApplication` 的 `@ComponentScan` 是否包含 `common` 包 |
| Mapper 找不到 Bean | `No qualifying bean of type 'xxxMapper'` | `@MapperScan` 必须覆盖 mapper 包 |
| `@SpringBootTest` 找不到主类 | `Unable to find a @SpringBootConfiguration` | 测试类加 `@SpringBootTest(classes = RestaurantApplication.class)` |

---

END — MiMo Code 可按这份文档直接进入项目排查任何细节问题。
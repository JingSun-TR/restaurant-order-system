# 验证指南 —— 在另一台电脑 IDEA 上跑通本项目

> 此文档写给**接手验收的人**：拿到本仓库的代码，在自己电脑的 IntelliJ IDEA 上从 0 跑通。
> 目标是：**`mvn test` 全绿 + 浏览器打开 `http://localhost:8080/` 看到 B 组演示页**。

---

## 一、前置准备清单

| 项 | 要求 | 检查方式 |
|---|---|---|
| JDK | **17**（项目要求；用了 `String switch` / `record` 等 17 特性） | `java -version` 必须输出 `17.x.x` |
| Maven | 3.6+ | `mvn -v` 看版本；`mvn -v` 同时会显示用的 JDK，要 `17` 不是 `1.8`/`11`/`21` |
| IntelliJ IDEA | 2022.3 或更新（支持 Spring Boot 3） | `Help → About` |
| Lombok 插件 | **必装**（B 组用了 `@Data` `@AllArgsConstructor` 等注解，**IDEA 没装插件 = 全屏红波浪 "cannot find symbol"**） | `Settings → Plugins` 搜 "Lombok" |
| 网络 | 能访问 Maven 仓库（已配置阿里云镜像） | `mvn dependency:resolve` 不超时即可 |
| 磁盘 | ≥ 2 GB（首次拉依赖 ~ 500 MB） | 任意 |

> ⚠️ IDEA **默认用自带的 JBR**（与系统 Java 无关），但 Maven 用的是系统 `PATH` 里的 Java。如果 `mvn -v` 显示 Java 1.8，单测直接 **编译失败**（B 组用了 `String switch` 表达式只在 17 通过）。务必把系统 Java 升 17 或告诉 Maven 用 17。

---

## 二、克隆仓库

GitHub 仓库（业务版，**甲方验收用**）：

```bash
git clone https://github.com/JingSun-TR/restaurant-order-system.git
cd restaurant-order-system
```

GitHub 仓库（上游骨架版，可选）：

```bash
git clone https://github.com/JingSun-TR/restaurant-order-system-upstream.git
```

---

## 三、在 IDEA 里打开

1. **启动 IDEA** → `File → Open` → 选仓库根目录里的 **`pom.xml`**（不是根目录文件夹）
2. 弹窗问"Open as Project / Open as File"——选 **Open as Project**
3. IDEA 会自动：
   - 把 `pom.xml` 识别为 Maven 项目
   - 创建 `.idea/` 目录
   - 在右下角弹"Loading Maven dependencies..."进度条
4. **首次导入等 2-5 分钟**（下载 Spring Boot / MyBatis / H2 / Lombok / MySQL driver 等依赖）

---

## 四、必装 Lombok 插件

不装，下面第六步跑测试会**全屏飘红**说"找不到 getter/setter"。

1. `File → Settings → Plugins`（macOS：`IntelliJ IDEA → Preferences → Plugins`）
2. 搜索 `Lombok`
3. 点 **Install** → 等装完 → **重启 IDEA**（必须）
4. 重启后 `Settings → Build, Execution, Deployment → Compiler → Annotation Processors` → 勾上 **Enable annotation processing**

> 如果你之前打开过项目才发现要装 Lombok，装完后再做一次：**右键项目 → Maven → Reload project** —— IDEA 会重新编译，业务类 getter/setter 才能被识别。

---

## 五、检查 JDK 版本（最常见的翻车点）

打开 IDEA 的 `Maven` 工具窗（右侧边栏）→ 戳项目根 → 右键 → `Set Maven JDK` → 选 **17**。

或在 `Settings → Build, Execution, Deployment → Build Tools → Maven → Runner` → 把 **JRE** 改成 `17`。

也可在 Maven 命令行工具中验证：

```bash
mvn -v
# 期望输出含 java version 17
#  如果是 1.8 / 11 → 见 §六 坑 1
```

---

## 六、跑单测（必过项）

### 方式一：Maven 工具窗（推荐新手）

1. IDEA 右边的 **Maven** 工具窗
2. 展开项目 → **Lifecycle** → **test** → 双击
3. 等底部 Run 工具窗输出 `BUILD SUCCESS` 和 `Tests run: 13`

### 方式二：命令行

在项目根目录打开终端：

```bash
mvn test
```

预期最后 3 行：

```
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0  -- in com.restaurant.order.OrderFlowTest
[INFO] Tests run: 1,  Failures: 0, Errors: 0, Skipped: 0  -- in com.restaurant.restaurant.RestaurantApplicationTests
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### 可能失败 + 解决

| 报错关键词 | 原因 | 解法 |
|---|---|---|
| `class file has wrong version 61.0` / `needs to be 52` | Maven 还在用 JDK 1.8 | `mvn -v` 看 Java 版本，设为 17（见 §五） |
| `cannot find symbol method getXxx()` / 全屏红 | Lombok 没装或没启用注解处理 | 见 §四 |
| `Cannot load driver class: org.h2.Driver` | H2 包未下载到 | `mvn dependency:tree \| grep h2` 看版本；或 `mvn clean test` 让 Maven 重拉 |
| `Unable to find @SpringBootConfiguration` | 测试类找不到主类 | 检查 `OrderFlowTest.java` 第 41 行 `@SpringBootTest(classes = RestaurantApplication.class)` 还在 |
| 网络超时 / 依赖拉不下来 | 阿里云镜像不可达 | 在 `~/.m2/settings.xml` 临时换成默认 `https://repo.maven.apache.org/maven2/` |

---

## 七、启动 dev profile（最省事的演示模式）

dev profile 已经预配好：**H2 内存库 + 自动建表 + 自动加载 demo 种子 + 启用 MockDishClient**。**无需** MySQL。

### 方式一：IDEA 启动（适合演示）

1. IDEA 顶部 `Run → Edit Configurations...`
2. 点左上 `+` → 选 **Application**
3. 填：
   - Name: `Dev Demo`
   - Main class: `com.restaurant.restaurant.RestaurantApplication`
   - **VM options: 不填**
   - **Program arguments: `--spring.profiles.active=dev`**（**注意是两个短横线**，Maven 插件要用 `--spring-boot.run.profiles`）
   - Working directory: 项目根
4. 点 OK → 回到主界面 → **点绿色 ▶ 按钮**（或 `Shift + F10`）
5. 看 Run 工具窗底部输出，**看到这两行就 OK**：

```
Tomcat started on port(s): 8080 (http)
Started RestaurantApplication in X.XXX seconds (JVM running for X.XXX)
```

### 方式二：Maven 命令行

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### 方式三：打 fat jar 跑

```bash
mvn package -DskipTests
java -jar target/restaurant-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

---

## 八、浏览器验证

打开 <http://localhost:8080/>

应该看到 B 组的演示 SPA —— 页面分 6 个区：

1. **用户列表**（加车表单）
2. **购物车**（看购物车按钮）
3. **下单**（结算按钮）
4. **订单**（我的订单、详情、支付、完成、取消）
5. **菜品**（DishClient 解耦验证：演示页展示了 5 个菜品，菜 4 是下架）
6. **统计**（访问 `/order/statistics` 看 JSON）

可以挨个点按钮测试，全部按钮都通过 `fetch` 调 B 组的 REST 接口。

### 一组 curl 也可验证（任意目录）

```bash
curl "http://localhost:8080/cart/list?userId=1"
# 期望：{"code":200,"msg":"操作成功","data":[{"cartId":1,"userId":1,"dishId":1,...}]}
# （两条 demo seed：菜 1 × 2 + 菜 2 × 1）

curl "http://localhost:8080/order/statistics"
# 期望：{"code":200,"msg":"操作成功","data":{"totalOrders":0,...}}
```

---

## 九、跑通检查清单（验收 sign-off）

完成后逐条勾选：

- [ ] IDEA 装好 Lombok 插件，重启后生效
- [ ] `mvn test` 在 IDEA 或命令行跑通：**13/13 全绿，BUILD SUCCESS**
- [ ] dev profile 启动，Run 工具窗看到 `Tomcat started on port(s): 8080`
- [ ] 浏览器打开 `http://localhost:8080/` 看到 B 组演示 SPA（不是 `hello word`！）
- [ ] 点页面"加车"按钮 → 弹出成功提示
- [ ] `/cart/list?userId=1` 返回种子的两条 cart
- [ ] `/order/statistics` 返回 200 + 初始全 0 数据

---

## 十、最常见的 7 个坑（按出现频率排序）

### 坑 1：Maven 用错 Java 版本（出现率最高）

**症状**：`mvn test` 报 `class file has wrong version 61.0, should be 55.0` 或 `52.0`，或 `需要 '--release 17' 才支持 var`  

**原因**：系统 `PATH` 里 `java` 指向 1.8/11，但 `pom.xml` 配的是 17  

**修法**：
1. `java -version` 看版本
2. 如果不是 17，装 JDK 17（推荐 Temurin / Microsoft Build of OpenJDK）
3. IDEA：`File → Project Structure → Project SDK → 17`，`Project language level → 17`
4. IDEA：`Settings → Build Tools → Maven → Runner → JRE → 17`

### 坑 2：Lombok 没装（出现率第二）

**症状**：红波浪线 `cannot find symbol method getId() / setQuantity() / isFinalStatus()` 等

**修法**：见 §四

### 坑 3：端口被占

**症状**：`Web server failed to start. Port 8080 was already in use`  

**修法（任选一）**：
- 杀掉占用进程：`lsof -i:8080` (mac/Linux) → `kill <pid>`
- 改端口：`src/main/resources/application-dev.yml` 改 `server.port: 8080` 为 `8081` 等

### 坑 4：H2 Class 找不到

**症状**：`Cannot load driver class: org.h2.Driver`  

**原因**：跑的是 `mvn test` 没问题，但跑 jar 包时 H2 没打进去  

**修法**：`pom.xml:40-43` 应有 `<dependency><groupId>com.h2database</groupId><artifactId>h2</artifactId></dependency>` **没有 `<scope>`**，B 组已配。如果你的版本里多了 `<scope>test</scope>`，删掉，重新 `mvn package`

### 坑 5：API 调通但 JSON 看不到业务数据

**症状**：API 返回 `{"code":200,"msg":"操作成功","data":[]}` 看起来正常，但所有 cart/order 是空  

**原因**：你跑的是生产 profile（默认），连 MySQL 但没建表 → 业务表不存在 → 列表为空。dev profile 才会自动建 H2 表

**修法**：启动时**必须**带 `--spring.profiles.active=dev`（别只写 `dev`，缺 `--spring.profiles.active=` 会被认成无效参数）

### 坑 6：`application.yml` 全局异常处理没生效，500 返回的是 Spring 默认错误页

**症状**：调用失败时返回 HTML（Tomcat 错误页）而非 B 组 `Result.fail` 包装的 JSON `{code:500, msg:"..."}`  

**原因**：项目用了 `RestaurantApplication` 里加的 `@ComponentScan({"com.restaurant","common"})` 才能扫到 A 组 `common` 包里的 `GlobalExceptionHandler`。如果你**重写了** `RestaurantApplication` 把这些注解删了，异常处理就退回 Spring 默认。检查 `src/main/java/com/restaurant/restaurant/RestaurantApplication.java` 里的 `@ComponentScan` 注解还在不在。

### 坑 7：`mvn` 命令本身找不到

**症状**：`mvn: command not found`（macOS/Linux 新装机的常见问题）  

**修法**：
- mac：`brew install maven`，或装 IntelliJ IDEA 自带的 Maven（`File → Settings → Build Tools → Maven → Maven home directory`，IDEA 帮你装）
- Linux：`sudo apt install maven`
- Windows：装 Apache Maven 官网二进制，加 `MAVEN_HOME` 与 `%MAVEN_HOME%\bin` 到 `PATH`，或用 IDEA 自带 Maven

---

## 附录 A：跑通 MySQL（选做）

如果你想跑生产模式（不再是 H2 in-memory，而是真的 MySQL 持久化）：

1. 装 MySQL 8.0+ 并启动
2. 登录 MySQL 建库：
   ```sql
   CREATE DATABASE restaurant_db DEFAULT CHARSET utf8mb4;
   ```
3. 执行 B 组建表脚本（**仅这 3 张表，不含 A 组的 user/dish 表**）：
   ```bash
   mysql -u root -p restaurant_db < src/main/resources/sql/cart_order.sql
   ```
4. 改 `src/main/resources/application.yml` 的 `username/password`（默认 root/root）
5. **去掉** `--spring.profiles.active=dev` 参数，再启动

如果第 5 步忘了去掉，会**走 H2 演示库**（无报错，但不连你的 MySQL）。

---

## 附录 B：服务停不下来 / 杀进程

```bash
# macOS / Linux / WSL
lsof -i:8080                    # 查谁占用 8080
kill <pid>                      # 杀 pid
# 或一刀切：
pkill -f "restaurant-0.0.1"

# Windows (PowerShell)
Get-NetTCPConnection -LocalPort 8080
Stop-Process -Id <pid>
# 或：
Get-Process -Name "java" | Where-Object { $_.CommandLine -like "*restaurant*" } | Stop-Process
```

---

## 附录 C：服务在跑但页面是 `hello word` —— 说明你跑的是另一个仓库

如果你浏览器看到 `hello word!!!`，那是**gitee 上游骨架**的 `static/index.html`，**不是本业务仓**。本业务仓的首页是 B 组的 500 行演示 SPA。请确认你 clone 的是 `https://github.com/JingSun-TR/restaurant-order-system.git`（业务版）而不是 `restaurant-order-system-upstream.git`（骨架版）。

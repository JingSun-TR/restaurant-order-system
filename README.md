# 餐厅网上点餐系统

> 5 人组 Web 课程项目（Web 应用系统开发 + 数据库系统设计）。
> 验收方：课程老师 / 甲方。

---

## 项目状态（截至 2026-07-05）

| 项 | 状态 |
|---|---|
| 仓库内已实现的模块 | **仅 B 组（订单 + 购物车）—— 完整** |
| 单测 | **13 / 13 全绿**（OrderFlowTest 12 + RestaurantApplicationTests 1） |
| 演示服务 | `dev` profile 在本机已跑通，端口 8080，浏览器访问 `http://localhost:8080/` |
| A / C / D / E 组 | **本仓库暂缺** —— A 组基础骨架（启动类 + `common/*`）已并入，但各组的业务代码与文档需各组补齐 |

> ⚠️ 当前仓库只包含 B 组的完整交付。A/C/D/E 组的代码、文档未在本仓库内（或散落在各组员本地）。下方"分工说明"按团队约定的标准切片展示仓库目前的覆盖情况，便于验收时快速定位"谁负责什么"。

---

## 5 人分工（团队约定）

| 组员 | 角色 | 主要交付 | 本仓库覆盖 |
|---|---|---|---|
| **A** | 项目负责人 + 后端核心 + 整体架构 | 需求/可行性分析、整体架构、数据库全部表结构、登录/注册/权限、管理员后台 REST、全局异常处理、CORS、最终联调 | **部分覆盖**（A 组骨架）：`RestaurantApplication.java` + `common/{Result,Constant,BusinessException,GlobalExceptionHandler}.java` + `application.yml`（MySQL 生产配置）<br>**缺**：用户/菜品/分类/评价/桌台表的 SQL；登录注册 / 权限 / 管理员 REST 接口；需求 / 可行性 / 架构等文档 |
| **B** | 后端业务（订单 + 购物车） | 状态机、加车幂等、价格快照、与 A 组解耦、统计接口 | **完整覆盖** —— 见 [members/B/README.md](./members/B/README.md) |
| **C** | 后端菜品 + 分类 + 评价 | 菜品 CRUD、上下架、热门推荐、分类管理、用户评价 | **缺**：全部代码与文档 |
| **D** | 前端用户端 | 首页、菜品展示、分类筛选、购物车页、下单/支付页、我的订单、个人中心、适配与交互 | **部分覆盖**：`src/main/resources/static/index.html`（B 组写的演示页——非 D 组完整前端） |
| **E** | 前端管理端 + 文档测试 | 管理后台 UI、全部测试用例、BUG 记录、答辩 PPT、演示视频 | **部分覆盖**：`report/` 下 4 份文档中是 B 组所写 3 份 + 1 份导航。E 组完整测试报告与 PPT 待补 |

---

## 一句话跑起来

```bash
# 切到项目根目录
cd restaurant-order-system-master

# 加载 Java 17（如果系统未自带）
export PATH=/home/jsuns/miniconda3/envs/java17-build/bin:$PATH

# 跑单测 —— 应 13/13 全绿
mvn test

# 打 jar + 演示模式启动（H2 内存库）
mvn package -DskipTests
java -jar target/restaurant-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev

# 浏览器打开
# http://localhost:8080/
```

> ⚠️ 在另一台电脑（IDEA 上）跑：先确认本机有 Maven 3.6+ 与 Java 17，然后 `mvn spring-boot:run` 或 `mvn package && java -jar` 即可。MySQL 生产模式需要 A 组先建库（`mysql -u root -p restaurant_db < src/main/resources/sql/cart_order.sql`）。

---

## 详细文档索引

- **代码归属声明**（精确分账）→ [members/B/README.md §0](./members/B/README.md)
- **B 组模块导航** → [members/B/README.md](./members/B/README.md)
- **B 组快速上手** → [README_ORDER.md](./README_ORDER.md)
- **B 组详细设计**（老师重点）→ [report/系统详细设计_订单与购物车模块.md](./report/系统详细设计_订单与购物车模块.md)
- **B 组测试用例** → [report/测试用例_订单与购物车模块.md](./report/测试用例_订单与购物车模块.md)
- **喂给 AI 审查的项目导航** → [report/PROJECT_FOR_MIMO.md](./report/PROJECT_FOR_MIMO.md)
- **B 组交付索引** → [report/README_INDEX.md](./report/README_INDEX.md)
- **在 IDEA 上跑通的完整指南**（验收必读）→ [VERIFY.md](./VERIFY.md)

---

## 环境要求

| 项 | 版本 |
|---|---|
| Java | 17 |
| Maven | 3.6+ |
| MySQL | 8.0+（生产）/ H2 已内置（演示 + 测试，MySQL 兼容模式） |
| Lombok | IDE 需要装 Lombok 插件 |

---

## B 组稳定性契约（其他组改动必须尊重的边界）

> 本次交付甲方**只看 B 组**。A / C / D / E 组如补全代码，**不得影响 B 组运行**。

| 项 | 边界 |
|---|---|
| B 组专属 Java 包 | `com.restaurant.order.**`（含 `entity` `dto` `vo` `mapper` `service` `service.impl` `exception` `controller`）—— 其他组**勿侵入** |
| B 组专属数据库表 | `ro_cart` / `ro_orders` / `ro_order_item`（统一前缀 `ro_`）—— 其他组表命名**避让**此前缀 |
| B 组对外接口契约 | `com.restaurant.order.service.DishClient`（跨模块抽象）—— A 组需要**实现**此接口，不应改此接口 |
| B 组配置文件 | `application-dev.yml` / `application-test.yml` 是 B 组新增；`pom.xml` 与 `RestaurantApplication.java` 是 B 组做了最小注解级改动的原有文件，**不要删除** B 组加的 H2 scope 调整 / `skip=false` / `@MapperScan` / `@ComponentScan` |
| B 组 REST 路径 | `/cart/*` 与 `/order/*` —— 已占用，其他组**勿复用** |

任何违反上述边界的"补全" PR，导致 `mvn test` 不全绿或 dev profile 启动失败，**应回退**。

完整契约见 [ACKNOWLEDGEMENTS.md §三](./ACKNOWLEDGEMENTS.md)。

---

## 上游致谢

本仓库基于开源课设骨架（fork 自 <https://gitee.com/zhao-shayue/restaurant-order-system>，A 组未指定 LICENSE），在 A 组集成的骨架上由 B 组完成订单 + 购物车核心模块。详见 [ACKNOWLEDGEMENTS.md](./ACKNOWLEDGEMENTS.md)。

许可协议见根目录 [LICENSE](./LICENSE)（MIT）。

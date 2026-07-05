# 致谢与上游声明（ACKNOWLEDGEMENTS）

## 一、课程项目性质

本仓库为 **Web 应用系统开发 / 数据库系统设计** 课程的课设交付件。
本仓库主要由 B 组（订单 + 购物车模块）负责交付，A / C / D / E 组的代码在
本仓库内尚未完整并入，仅保留最小骨架（A 组的基础启动类与公共包）。

**验收方**：课程教师 / 校内甲方  
**许可协议**：本仓库根目录 `LICENSE`（MIT）  
**对外承诺**：仅按上述许可公开课设代码，不作商业用途。

## 二、上游来源

本项目 fork 自以下开源课设骨架（**A 组最初集成时克隆**）：

- 来源 gitee：<https://gitee.com/zhao-shayue/restaurant-order-system>
- 上游 GitHub 镜像（团队维护，课设骨架原貌）：<https://github.com/JingSun-TR/restaurant-order-system-upstream>
- 作者：zhao-shayue
- 内容：Spring Boot 3 + MyBatis + MySQL 的项目骨架（`common`、`controller`、`entity`、`mapper`、`service`、`service.impl` 包结构）
- 上游 LICENSE：未指定（gitee 仓库页声明 "doesn't specify license"）

本仓库在 A 组的初始骨架基础上，由 B 组完成 `com.restaurant.order` 包下
订单与购物车模块的全部业务代码、配置文件改动、测试和文档。其他组
（A / C / D / E）的代码如后续并入，**不得影响 B 组模块在 dev profile 下的运行
与单测全绿**（详见顶层 `README.md` §"B 组稳定性契约"）。

## 三、B 组稳定性契约（关键约束）

> 本节是项目验收时的硬约束。

| 项 | 边界 |
|---|---|
| **B 组专属 Java 包** | `com.restaurant.order.**`（含 `entity` / `dto` / `vo` / `mapper` / `service` / `service.impl` / `exception` / `controller`）—— 其他组的代码不应侵入此包 |
| **B 组专属数据库表** | `ro_cart` / `ro_orders` / `ro_order_item`（统一前缀 `ro_`）—— 其他组的表命名避让此前缀 |
| **B 组对外契约接口** | `com.restaurant.order.service.DishClient`（跨模块抽象）—— 其他组（特别是 A 组）需 **实现** 此接口，不应改此接口 |
| **B 组配置文件** | `src/main/resources/application-dev.yml`、`src/test/resources/application-test.yml` 是 B 组新增；`pom.xml` 与 `RestaurantApplication.java` 是 B 组做了最小注解级改动的原有文件，**不要删除 B 组加的 `<scope>` 调整 / `skip=false` / `@MapperScan` / `@ComponentScan`** |
| **B 组 REST 路径前缀** | `/cart/*` 与 `/order/*` —— 已占用，其他组不要重复使用 |

任何"补全 A / C / D / E 组代码"的 PR，如果违反上述任一边界，导致 B 组 13/13
单测失败或 dev profile 演示服务不能正常返回数据，**应回退该 PR**。

## 四、运行验证（任何变更提交前必须跑）

```bash
export PATH=/home/jsuns/miniconda3/envs/java17-build/bin:$PATH  # 自带 Java 17
mvn test
```

预期：`Tests run: 13, Failures: 0, Errors: 0, Skipped: 0` 且 `BUILD SUCCESS`。
不通过 = 不要 merge。

## 五、联系

如对 B 组模块有任何疑问，参考：

- B 组模块快速上手：[README_ORDER.md](./README_ORDER.md)
- B 组文件清单：[members/B/README.md](./members/B/README.md)
- B 组详细设计：[report/系统详细设计_订单与购物车模块.md](./report/系统详细设计_订单与购物车模块.md)
- B 组测试用例：[report/测试用例_订单与购物车模块.md](./report/测试用例_订单与购物车模块.md)
- 喂给 AI 审查的项目导航：[report/PROJECT_FOR_MIMO.md](./report/PROJECT_FOR_MIMO.md)

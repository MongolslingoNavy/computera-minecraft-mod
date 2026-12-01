# Agent 工作指引 — 计算纪元 / Computera (`cpera`)

> 本文件是参与 `Computera` 开发与重构的所有 AI Agent 的权威工程约束。**一读即开工的分阶段施工计划见 [`REFACTOR-PLAN.md`](./REFACTOR-PLAN.md)**，遗留项审计明细见 [`REFACTOR-REPORT.md`](./REFACTOR-REPORT.md)。

## 1. 项目与生态定位

- **计算纪元 / Computera（`cpera`）**（注：中文名统一为 **“计算纪元”**，不再使用旧称“计算时代”）是 **纪元（Era）科技模组生态** 的可编程计算机集群、CRT/液晶终端、Python 风格脚本自动化与可视化网络物流模组。
- **开源许可规范**：代码统一采用 **`LGPL-3.0-only`**（根目录配齐 `LICENSE`、`COPYING`、`NOTICE.md`），原创游戏美术采用 **`CC BY-SA 4.0`**（`LICENSE-ASSETS`），移除旧版 `All Rights Reserved` 声明。
- **当前阶段保留项**：游戏内现有**机器与道具显示名称**（如 `EU 适配器 / EU Adapter`、机柜、计算卡、打孔机等）**暂不修改**。

## 2. 纪元（Era）模组生态统一规范表

行文、语言包、百科与文档中禁止将 `mhera` 全大写写作 `MHERA`（中文统一写 **`机电纪元`**，英文写 **`Machinera`**，指代 Mod ID 时写 `` `mhera` ``）：

| 正式中文名 | 正式英文名 | Mod ID | Maven Group / 目标 Java 根包名 | 主入口类 (`@Mod`) | 与本仓关系 |
|---|---|---|---|---|---|
| **机电纪元** | **Machinera** | `mhera` | `com.machinera.mhera` | `Machinera` | 可选软联动（通过反射桥接 EU 电网） |
| **环保纪元** | **Ecolera** | `ecera` | `com.ecolera.ecera` | `Ecolera` | 同生态新能源扩展 |
| **物流纪元** | **Transitera** | `trera` | `com.transitera.trera` | `TransiteraMod` / `TransiteraForgeMod` | 同生态远洋与无人机物流扩展 |
| **经贸纪元** | **Monetera** | `mnera` | `com.monetera.mnera` | `MoneteraMod` / `MoneteraForgeMod` | 同生态宏观经贸模组 |
| **计算纪元** | **Computera** | `cpera` | `com.computera.cpera`（待由裸包 `computera` 迁移） | `Computera` | **本仓** |
| **百科纪元** | **Wikiera** | `wikiera` | `com.wikiera` | `WikieraNeoForgeMod` / `WikieraForgeMod` | 自动加载 `assets/cpera/era_wiki/` |

## 3. 架构、软兼容桥接与本地化铁律

- **目标包结构**：根包名统一使用反向域名规范 `com.computera.cpera.*`（替换原裸包 `computera.*`）。
- **跨模组电网软桥接（零硬依赖）**：
  - 兼容类命名为 `com.computera.cpera.compat.MachineraEu`（替换旧名 `IndustrialCraftEu`）。
  - 严禁在编译期硬依赖 `Machinera`；所有电网交互必须通过受保护的反射绑定 `com.machinera.mhera.*`（如 `com.machinera.mhera.platform.CapabilityFacade$Face`、`com.machinera.mhera.energy.graph.EnergyGraph$Ports`、`com.machinera.mhera.power.WorldPowerPort`、`com.machinera.mhera.gameplay.EnergyNetwork`），确保未安装 `Machinera` 时 100% 独立运行。
- **全面本地化（严禁硬编码玩家可见文本）**：
  - 所有玩家可见界面标题、手册页面（如 `GuideBookScreen`）、方块右键/连线反馈消息均必须通过 `Component.translatable(...)` 走 `assets/cpera/lang/zh_cn.json` 与 `en_us.json` 双语键，禁止在 Java 代码中硬编码纯中文或纯英文提示（注：若单元测试断言终端 CLI 标准输出语法，保持脚本引擎 CLI 输出契约稳定）。
  - 内置百科 `assets/cpera/era_wiki/` 须保持 `zh_cn` 与 `en_us` 词条及逻辑锚点 `cpera:<entry>#<section>` 一致。

## 4. 常用构建与验证命令

```bash
# 编译、运行全部脚本与自动化单元测试并打包
./gradlew check build

# 隔离客户端 / 服务端验收运行
./gradlew runAuditClient
./gradlew runAuditServer
```

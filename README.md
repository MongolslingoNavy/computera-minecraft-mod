<h1><img src="assets/brand/icon.jpg" width="56" height="56" align="absmiddle" alt=""> 计算纪元 (Computera)</h1>

**简体中文** · [English](README.en.md)

![计算纪元 (Computera) 项目封面](assets/brand/cover.jpg)

> `main` 分支维护 4.x，3.9.9 保留在 `Legacy` 分支。

计算纪元（Computera，Mod ID：`cpera`）是纪元（Era）科技模组生态的可编程计算机集群、终端脚本自动化与容器网络物流模组，可独立安装运行，也可与机电纪元（Machinera，`mhera`）联动。

## 下载与安装

将本地构建的 `cpera-neoforge-26.1.2-4.2.0.jar` 放入对应 NeoForge 实例的 `mods/` 目录。多人联机时客户端与专服需安装同一份 JAR，升级版本前请先备份存档。

[中文使用说明](docs/README_zh.md) · [实现规格文档](docs/DESIGN.md)

| Minecraft | 加载器 | Java | 可选联动 | 构建产物 |
| --- | --- | ---: | --- | --- |
| 26.1.2 | NeoForge 26.1.2.128 | 25 | 机电纪元（Machinera，`mhera` 4.x） | `cpera-neoforge-26.1.2-4.2.0.jar` |

## 核心内容

1. 计算机集群与多型终端：单台计算机机柜可装载计算卡与硬盘，并通过相邻接触或数据线缆组成同维度算力集群，程序可通过硬盘、闪存模块或打孔机与打孔卡迁移。电传打字机终端提供消耗纸带的纯文本命令行，CRT 显示终端提供支持多人同时查看与操作的图形调度界面。
2. 内置字节码脚本引擎：终端支持缩进结构的 Python 风格脚本子集，在自研字节码虚拟机中按集群指令预算运行，支持条件分支、循环、函数、列表、字典以及 `sleep`、`time`、`log` 等内置函数，并设有嵌套深度、容器容量与资源守恒限制（不支持 `import`、类定义、`try/except` 或外部第三方库）。
3. 容器网络物流与拼接显示屏：接入集群或经网络连接器无线绑定的标准物品、流体能力方块可由脚本与 CRT 物流界面统一检索与调度；搭配物流端口、物流管道、可合并翻页的集装箱与支持相邻拼接的网络显示屏，可实现按过滤条件自动搬运、定时规则分发、就近打开原版容器界面与实时状态看板。
4. 标准 FE 供电与机电纪元软联动：机柜与集群电源适配器均使用标准 FE 能量接口；同时安装机电纪元 4.x 时，合成配方自动兼容机电纪元铜质导线，机电纪元各类加工机器与发电机也可直接通过数据线缆、物流端口和显示屏接入集群。

终端命令清单、脚本语法边界与接线方法见 [中文使用说明](docs/README_zh.md) 与 [实现规格文档](docs/DESIGN.md)，游戏内亦可合成《计算纪元手册》或搭配百科纪元（Wikiera）查阅。

## 从源码构建与反馈

构建需准备 JDK 25（将 `JAVA_HOME` 指向 JDK 25）并使用仓库自带的 Gradle Wrapper。`tools/` 目录下的程序化纹理与模型生成脚本依赖 Python 与 Pillow，日常 Java 编译打包无需额外执行。

开发调试可运行 `runClient` 或 `runServer`，隔离环境验收可使用 `runAuditClient` 与 `runAuditServer`（启动专服需同意 Minecraft EULA）。使用 `./gradlew -PcperaAudit runAuditServer` 启用开发专用命令，发行包不包含这些命令。 `/cpera selftest` 与 `/cpera selftestpower` 会在玩家附近临时放置并清理测试方块，请仅在独立测试存档中使用。反馈问题时请附上 Minecraft 与 NeoForge 版本、计算纪元及相关联动模组版本号，并提供复现步骤与脱敏日志。 [提交问题](https://github.com/MongolslingoNavy/computera-minecraft-mod/issues)

```sh
# Linux / macOS：编译打包并运行脚本引擎自测
./gradlew check build

# Windows PowerShell：产物位于 build/libs/cpera-neoforge-26.1.2-4.2.0.jar
.\gradlew.bat check build
```

## 开源协议与声明

- 源代码采用 `LGPL-3.0-only` 许可（见 [LICENSE](LICENSE) 与 [COPYING](COPYING)）。
- 原创及程序化生成的游戏美术资源采用 `CC BY-SA 4.0` 许可（见 [LICENSE-ASSETS](LICENSE-ASSETS)）。
- 详细署名与第三方组件说明见 [NOTICE.md](NOTICE.md)。纪元生态各仓库分布在 `spectrum527`、`Alexme9125` 与 `MongolslingoNavy` 三个 GitHub 账号下，均由同一维护团队（Alex9125 / Era Ecosystem）开发维护。

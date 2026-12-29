<h1><img src="assets/brand/icon.jpg" width="56" height="56" align="absmiddle" alt=""> Computera (计算纪元)</h1>

[简体中文](README.md) · **English**

![Computera (计算纪元) project cover](assets/brand/cover.jpg)

> `main` tracks 4.x, and `Legacy` retains 3.9.9.

Computera (`cpera`) is the programmable computer cluster, terminal scripting, and container network logistics mod of the Era tech mod ecosystem. It runs standalone or integrates optionally with Machinera (`mhera`).

## Download and install

Place the locally built `cpera-neoforge-26.1.2-4.2.0.jar` in your NeoForge instance's `mods/` directory. In multiplayer, install the same JAR on both the client and the dedicated server, and back up existing saves before upgrading.

[Player guide (Chinese)](docs/README_zh.md) · [Implementation spec (Chinese)](docs/DESIGN.md)

| Minecraft | Mod loader | Java | Optional integration | Artifact |
| --- | --- | ---: | --- | --- |
| 26.1.2 | NeoForge 26.1.2.128 | 25 | Machinera (`mhera` 4.x) | `cpera-neoforge-26.1.2-4.2.0.jar` |

## Core features

1. Computer clusters and terminals: Computer Cabinets hold tiered Compute Cards and Hard Drives, linking into a shared cluster across adjacent faces or Data Cables within the same dimension. Programs can be transferred with Hard Drives, Flash Modules, or a Card Punch with Punched Cards. Teletype Terminals provide a paper-tape text console, while CRT Terminals provide a multi-user graphical scheduling and logistics screen.
2. Bytecode scripting VM: Terminals compile an indentation-based Python-style scripting subset to custom bytecode executed under a shared per-tick cluster instruction budget. Scripts support conditionals, loops, functions, lists, dictionaries, and built-ins such as `sleep`, `time`, and `log`, with depth, memory, and item-conservation safeguards (`import`, classes, `try/except`, and external Python packages are not supported).
3. Container network logistics and display walls: Connected blocks exposing standard NeoForge item or fluid capabilities (plus remote containers linked via the wireless Network Connector) appear in scripts and the CRT Logistics tab. Logistics Ports, Logistics Pipes, multi-block mergeable Crates, and tileable Network Displays support filtered item routing, scheduled transfers, local-anchored access to standard vanilla container menus, and live status boards.
4. Standard FE power and Machinera integration: Cabinets and the Cluster Power Adapter use standard FE capabilities. When Machinera 4.x is installed, crafting recipes accept Machinera Copper Cables and Machinera machines and generators connect directly to Data Cables, Logistics Ports, and display panels.

Terminal commands, scripting rules, and wiring details are documented in [docs/README_zh.md](docs/README_zh.md) and [docs/DESIGN.md](docs/DESIGN.md), as well as the craftable in-game Computera Manual and Wikiera handbook entries.

## Build from source and feedback

Building from source requires JDK 25 (`JAVA_HOME` pointing to JDK 25) and uses the included Gradle Wrapper. The procedural texture and model scripts in `tools/` require Python and Pillow and are not needed for normal Java builds.

Use `runClient` and `runServer` for development runs, or `runAuditClient` and `runAuditServer` for isolated verification (dedicated server runs require accepting the Minecraft EULA). Use `./gradlew -PcperaAudit runAuditServer` for development commands. The published JAR omits these commands. `/cpera selftest` and `/cpera selftestpower` place and clean up temporary blocks near the player and should only be used in dedicated test worlds. When reporting an issue, include your Minecraft, NeoForge, Computera, and companion mod versions, reproduction steps, and sanitized logs. [Report an issue](https://github.com/MongolslingoNavy/computera-minecraft-mod/issues)

```sh
# Linux / macOS: run checks, script self-tests, and build the JAR
./gradlew check build

# Windows PowerShell: output is written to build/libs/cpera-neoforge-26.1.2-4.2.0.jar
.\gradlew.bat check build
```

## License and notice

- Source code is licensed under `LGPL-3.0-only` (see [LICENSE](LICENSE) and [COPYING](COPYING)).
- Original and procedurally generated game artwork is licensed under `CC BY-SA 4.0` (see [LICENSE-ASSETS](LICENSE-ASSETS)).
- Attribution and third-party dependency notices are in [NOTICE.md](NOTICE.md). All Era ecosystem repositories across the `spectrum527`, `Alexme9125`, and `MongolslingoNavy` GitHub accounts are developed and maintained by the same team (Alex9125 / Era Ecosystem).

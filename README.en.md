<h1><img src="assets/brand/icon.jpg" width="56" height="56" align="absmiddle" alt=""> Computera (计算纪元)</h1>

[简体中文](README.md) · **English**

![Computera (计算纪元) project cover](assets/brand/cover.jpg)

> `main` tracks 4.x. Use `Legacy` for 3.9.9.

**Computera (Mod ID: `cpera`)** is a programmable computer and logistics automation addon for **Machinera (`mhera`)** that can also run standalone.

## Download and install

Place the locally built `cpera-neoforge-26.1.2-4.0.0.jar` in your NeoForge instance's `mods/` directory. In multiplayer, install the same JAR on both the client and the dedicated server. Back up your worlds before upgrading. [Player guide (Chinese)](docs/README_zh.md) · [Implementation spec (Chinese)](docs/DESIGN.md)

| Minecraft | Mod loader | Java | Optional integration | Artifact |
| --- | --- | ---: | --- | --- |
| 26.1.2 | NeoForge 26.1.2.128 | 25 | Machinera (`mhera`) 4.x | `cpera-neoforge-26.1.2-4.0.0.jar` |

A computer cluster starts with a Computer Cabinet. Each cabinet holds 8 compute card slots and 2 hard drive slots, and Compute Cards from tier I to V provide 2, 4, 8, 16, or 32 threads. Blocks connected by direct face contact or Data Cables in the same dimension form a single cluster, with a 64-block cable search range and a cap of 32 cabinets (up to 8,192 threads). Teletype Terminals run a text-only console that consumes Paper Tape at one line per output line (8,192 lines per roll). CRT Terminals draw 3 FE/t from the primary cabinet while viewed or running a program, and provide a multi-user scheduling screen where several players can share one thread and output stream or switch back to the text console. Terminals run a built-in Python-style scripting subset compiled to bytecode and share a cluster budget of 200,000 instructions per tick across active terminals. Programs live in cabinet memory or on Hard Drives (16 files per drive under `hd1:` and `hd2:`), and can be copied with Flash Modules or a Card Punch using Punched Cards. Craft the in-game Computera Manual for an 11-page walkthrough. [Player guide and terminal commands](docs/README_zh.md)

Any connected block that exposes standard NeoForge item or fluid capabilities registers under `devices` for scripts and GUIs. Right-clicking a cabinet with a Network Connector sets it as a hub, and right-clicking a distant container binds it to that cabinet without running cables (sneak-right-click a bound container to unlink). Logistics Ports attach to containers, accept right-click item filters, and build a cluster-wide item index for terminal commands (`count`, `find`, `store`, `take`, `ports`) and script calls (`logistics.count`, `logistics.find`, `logistics.ports`). Adding Logistics Pipes to the cluster moves items from unfiltered source ports to filter-matched destination ports in atomic transactions at 4 items per tick per pipe. The CRT Logistics tab uses paged network sync and supports full-stack, half-stack, and single-item mouse actions, container renaming and grouping, even distribution across selected containers, per-chest batch delivery, and timed move rules with an item icon picker. Clicking Native on the logistics tab opens the native GUI of whitelisted standard vanilla containers (including 54-slot double chests, barrels, furnaces, hoppers, dispensers/droppers, brewing stands, and shulker boxes) and Computera Crates/Cabinets, anchoring the server distance check to the terminal or display panel you used while the target remains loaded and connected; third-party mod machines safely decline remote native menus in favor of the logistics view or local interaction. Adjacent Crates placed face to face merge up to 64 blocks (27 slots each, up to 1,728 slots total) into one paged inventory with 54 slots per page; breaking one crate drops only its own 27 slots and regroups the remaining blocks. Network Displays mount on block sides, combine into a display wall when placed adjacent with the same facing, and refresh every 3 seconds (60 ticks) to show a cluster overview, item totals, or container working states. Right-clicking a display opens the cluster terminal GUI, and sneak-right-clicking opens the display status view. [Implementation spec and remote sessions](docs/DESIGN.md)

Cabinets, data cables and other wiring recipes use uninsulated Machinera Copper Cable (`mhera:copper_cable`). Without Machinera, use copper ingots or wires tagged `#c:wires/copper`.

When installed alongside **Machinera (`mhera`)** on Minecraft 26.1.2, Machinera machines such as macerators, electric furnaces, compressors, and generators expose standard NeoForge item and fluid capabilities. Data cables, logistics ports, pipes, scripts, and display walls interact with their inventories and tanks respecting each physical contact face. Cabinets can draw FE directly. The Cluster Power Adapter stores 100,000 FE, accepts or releases up to 10,000 FE per call and feeds adjacent or networked cabinets at a combined 1,000 FE/t. Both work without Machinera. [Wiring guide](docs/README_zh.md#集群电源适配器)

## Advancements

Obtain a Computera Manual, Computer Cabinet, Compute Card I, terminal or Data Cable to reveal 11 advancements. Start a saved program on a terminal to earn “Hello, World!”. Set up a scheduled transfer between two different containers for “Right on Schedule”.

## Implementation boundaries, artwork and rights

The scripting engine is a custom bytecode virtual machine. It supports indentation blocks, conditionals, loops, functions, lists, dictionaries, and built-ins such as `sleep`, `time`, and `log`. It does not support `import`, classes, `try/except`, or third-party Python libraries; the parser, compiler, and VM enforce nesting depth, string/collection size, cycle-safe formatting/equality, and instruction-budget protections. To keep resources conserved, container devices expose only `size`, `get`, `id`, `count`, and intra-container `move(from, to, n)`, and fluid devices expose read-only queries; older `put` and `take` calls that created or destroyed items without a source or destination are disabled and return a runtime error. Each terminal connected to a cluster occupies 1 thread, plus 1 additional thread while running a program. Cabinets do not generate power and currently charge no standby or per-thread energy cost, though losing power while a CRT terminal runs a script stops the program without auto-resume. Drones and custom sound effects are not included in this release. [Scripting and usage boundaries](docs/README_zh.md#脚本与使用边界)

Gradle runs `scriptSelfTest` during the build. The server self-test covers cluster discovery, logistics, remote menus and transactional energy transfers. With Machinera installed, the power test checks direct supply, copper cables, adapter routing and disconnection. All block textures, item icons, and cable models are generated procedurally by the Python scripts in `tools/` and use no third-party art assets. [Verification entry points](docs/DESIGN.md#验证入口)

Project source code is licensed under **`LGPL-3.0-only`** (see [`LICENSE`](LICENSE) and [`COPYING`](COPYING)). Original and procedurally generated in-game artwork is licensed under **`CC BY-SA 4.0`** (see [`LICENSE-ASSETS`](LICENSE-ASSETS)). See [`NOTICE.md`](NOTICE.md) for attribution details. Third-party dependencies follow their respective licenses.

## Build from source and feedback

Building from source requires JDK 25 (with `JAVA_HOME` pointing to JDK 25) and uses the included Gradle Wrapper. `gradle/wrapper/gradle-wrapper.properties` and `settings.gradle` use official Gradle and NeoForge repositories. The asset generation and preview scripts in `tools/` require Python and Pillow, and are not needed for regular Java builds.

Use `runClient` and `runServer` for development runs, or `runAuditClient` and `runAuditServer` for isolated verification under `build/audit-client` and `build/audit-server-4` (dedicated server runs require accepting the Minecraft EULA). The operator command `/cpera selftest` places temporary blocks near the player and cleans them up after running, so use it only in a dedicated test world. When a compatible Machinera (`mhera`) build is installed, `/cpera selftestpower` tests live direct and cable-based FE transfer. When reporting a bug, include your Minecraft, NeoForge, Computera (`cpera`), and related mod versions, reproduction steps, and sanitized logs without auth tokens, personal data, or private server addresses. [Report an issue](https://github.com/MongolslingoNavy/computera-minecraft-mod/issues)

```sh
# Linux / macOS: build JAR and run the scriptSelfTest suite
./gradlew build

# Windows PowerShell: output is written to build/libs/cpera-neoforge-26.1.2-4.0.0.jar
.\gradlew.bat build
```

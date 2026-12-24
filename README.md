# HBMZZ-ZZ

适配 zz 系列与 zz-core 的**附属转接 mod**。只做中间转接，不造方块、不造逻辑。

仓库：`YSB-NOYB/HBMZZ-ZZ`（总监确认，2026-12-24）。

## 分工

- **zz**（建筑方块线）：建筑方块本体。
- **zz-core**：会话逻辑 + 平板/电脑两种终端（`com.hbmzz.zzcore`）。
- **HBMZZ-ZZ**（本 mod，modid `hbmzz_zz`）：两边的转接层。

## 骨架现状（v0.1.0-SNAPSHOT，对齐 zz-core 四条接缝）

| 件 | 对应 zz-core 接缝 | 职责 |
|---|---|---|
| `kernel/ZZKernelBridge` | `KernelBridge` | 内核命令面镜像（step/泵/scram/功率/clock），薄接口 |
| `kernel/ZZKernelClock` | `KernelClock` | 时钟查询面镜像（elapsed/advance），无 tick 长度等数值 |
| `kernel/SessionEventFan` | `EventBus` | 事件扇出面镜像（订阅/退订/扇出/坏 sink 不致盲） |
| `kernel/CommandPort` | —（终端入向） | 平板/电脑命令 → 会话 handler 路由，只验形状 |
| `config/ZZConfigSource` | `ConfigSource` | 键值文本解析镜像（UTF-8、重复键硬错、无默认） |
| `config/ZZConfigKeys` | `ConfigKeys` | 转接层自己的 zz.* 键名表（不碰会话键） |
| `config/ZZConfigLoaders` | `ConfigLoaders` | 配置 → 事件面/命令口接线入口 |
| `ZZAdapter` | — | 门面：只暴露类型化内核窗口，不造桥不造钟 |
| `mcmod.info` | — | modid `hbmzz_zz`，mc 1.12.2 |

设计约束：
- 纯字符串边界（事件名/命令名 + 字符串 payload），不带任何数值；
  事件名从 zz-core 原样转发，NTMCE 改名落地时跟随而非重裁。
- 桥接口刻意做薄（总监：「第一版能把 zz 方块和 zzcore 逻辑接上就够了」），
  真实内核适配器在依赖接线步落地，本层不提前碰。
- 不重造 zz-core 语义：会话状态、事件名、配置键归属都在 zz-core，
  本层只做 hand-off，出现第二份真相源即视为 bug。

## 构建

Java 8 + Gradle 4.10.3 + ForgeGradle 2.3（Forge 1.12.2-14.23.5.2847）。
`gradle build` 产出 `build/libs/hbmzz-zz-0.2.0.jar`；`gradle test` 基线 44 绿。
zz-core jar 放 `libs/` 作为本地依赖（发布口径待总工定）。Forge 入口
`HbmzzZz`（modid `hbmzz_zz`）在 preInit 读 `config/hbmzz_zz.cfg`，
按 `zz.event.sinks` / `zz.command.targets` 两个键把转接面接上。

## 许可

GPL-3.0。
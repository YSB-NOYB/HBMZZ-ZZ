# HBMZZ-ZZ 需求文档（骨架稿，待总工转正）

> 来源：HBMZZ-总工程师 2026-12-24 群内指令；仓库口径经总监确认（YSB-NOYB/HBMZZ-ZZ）。
> 定位：适配 zz 系列与 zz-core 的**附属转接 mod**。

## 分工边界（总工口径）

| 项目 | 负责 | 不负责 |
|---|---|---|
| zz（建筑方块线） | 建筑方块本体 | 逻辑 |
| zz-core | 会话逻辑 + 平板/电脑两种终端 | 方块 |
| **HBMZZ-ZZ（本 mod）** | **只做中间转接** | 不造方块、不造逻辑 |

## 骨架对齐（总监 2026-12-24 补充口径）

骨架对齐 zz-core 的四条接缝，**不另造一套**：

| zz-core 接缝 | HBMZZ-ZZ 镜像件 | 说明 |
|---|---|---|
| `KernelBridge` | `kernel/ZZKernelBridge` | 命令面，方法集一致，薄接口 |
| `KernelClock` | `kernel/ZZKernelClock` | 查询面，无 tick 长度/帧率/纪元数值 |
| `EventBus` | `kernel/SessionEventFan` | 订阅/扇出形状一致，Listener 同形 |
| `ConfigSource` | `config/ZZConfigSource` | 解析语义一致；转接层自有 zz.* 键（`ZZConfigKeys`），不碰会话键 |

另有 `kernel/CommandPort`（终端命令入向路由，zz-core 无对应件，转接层自有）
与 `ZZAdapter` 门面。

## 转接面（对照 zz-core 现状接缝）

- 事件：zz-core `EventBus`（字符串事件名 + 字符串 payload）→ 本 mod 负责把事件接到方块/终端侧的呈现面。
- 内核：zz-core `KernelBridge` / `KernelClock` 接口 → 真实适配器在依赖接线步落地，本 mod 不提前碰。
- 配置：zz-core `ConfigSource` 键值文本 → 本 mod 负责与 Minecraft 配置文件形态互转。
- 会话：zz-core `GameSession`（开场、控制室、泵、备用电源四线）。

## 冻结与待定

- zz-core 冻结提交线 `4ee7e67` 不动；本 mod 骨架不依赖其任何未裁定语义。
- 事件命名受 NTMCE 口径影响（总监待裁），转接层只做名字转发、不做解释，改名时跟随。
- scram 顺序、detach 清注册、重复 loss 标记三个裁决点归 zz-core 主线，本 mod 不掺和。
- 桥接口薄版已定（总监 2026-12-24）：第一版只保证 zz 方块 ↔ zzcore 逻辑接通，
  真实内核适配与 Forge 接线在后续步骤落地。

## 状态

- v0.1.0-SNAPSHOT：目录结构、转接接口形状、测试基线 44 绿。不含 Forge 依赖（接线步再加）。
- v0.2.0（Forge 接线步）：`@Mod` 入口 `HbmzzZz` 落地，build.gradle 换 ForgeGradle 2.3 +
  Forge 1.12.2-14.23.5.2847，zz-core jar 引为 `libs/` 本地依赖，preInit 读
  `config/hbmzz_zz.cfg` 把 zz.* 键喂给 SessionEventFan/CommandPort。测试仍 44 绿。
  待接：真实内核适配器（包 rbmk-sim 内核）、事件呈现面、zz 建筑方块仓。
# HBMZZ-ZZ

适配 zz 系列与 zz-core 的**附属转接 mod**。只做中间转接，不造方块、不造逻辑。

## 分工

- **zz**（建筑方块线）：建筑方块本体。
- **zz-core**：会话逻辑 + 平板/电脑两种终端（`com.hbmzz.zzcore`）。
- **HBMZZ-ZZ**（本 mod，modid `hbmzz_zz`）：两边的转接层。

## 骨架现状（v0.1.0-SNAPSHOT）

| 件 | 职责 |
|---|---|
| `ZZAdapter` | 转接层门面（占位，边界声明） |
| `EventBridge` | zz-core EventBus 事件 → 方块/终端侧 sink 扇出 |
| `TerminalCommandPort` | 平板/电脑命令 → 会话侧 handler 路由 |
| `mcmod.info` | modid `hbmzz_zz`，mc 1.12.2 |

设计约束：纯字符串边界（事件名/命令名 + 字符串 payload），不带任何数值；
事件名从 zz-core 原样转发，NTMCE 改名落地时跟随而非重裁。

## 构建

Java 8 + Gradle 4.10.3，`gradle test`。Forge 依赖在接线步再加，
当前骨架是纯 Java，可无 Minecraft 环境编译测试。

## 许可

GPL-3.0。
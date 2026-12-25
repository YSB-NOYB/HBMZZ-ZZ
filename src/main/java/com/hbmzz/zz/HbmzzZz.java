/*
 * HBMZZ-ZZ - GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz;

import com.hbmzz.zz.config.ZZConfigKeys;
import com.hbmzz.zz.config.ZZConfigLoaders;
import com.hbmzz.zz.config.ZZConfigSource;
import com.hbmzz.zz.kernel.CommandPort;
import com.hbmzz.zz.kernel.SessionEventFan;
import com.hbmzz.zz.kernel.SessionTickDriver;
import com.hbmzz.zz.kernel.ZZCoreWiring;
import com.hbmzz.zzcore.session.GameSession;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;

/**
 * HbmzzZz - Forge 入口（接线步 v2）。
 *
 * <p>职责边界（总监 2026-12-24）：zz 管建筑方块，zz-core 管逻辑与终端，
 * 本 mod 只做中间转接。入口只负责两件事：
 * <ul>
 *   <li>preInit：读 {@code config/hbmzz_zz.cfg}，把 zz.* 键喂给
 *       {@link SessionEventFan}（事件呈现面）和 {@link CommandPort}（命令路由）；</li>
 *   <li>init：按配置把转接面接上；真实内核适配器与呈现面在后续接线步落地，
 *       入口不发明任何事件名、命令名或数值。</li>
 * </ul>
 *
 * <p>STRUCTURE ONLY：不碰 GameSession 状态机（状态在 zz-core，转接层
 * 复制它就是两个真相源），也不碰未裁定语义（scram 顺序 / detach 清注册 /
 * 重复 loss 归 zz-core 主线）。
 */
@Mod(
        modid = HbmzzZz.MODID,
        name = "HBMZZ-ZZ",
        version = HbmzzZz.VERSION,
        acceptedMinecraftVersions = "[1.12,1.13)"
        // 注意：不声明 required-after:zzcore —— zz-core 是纯 Java 库（无 @Mod），
        // Forge 找不到名为 zzcore 的 mod 会直接拒载。zz-core 的 jar 只作为
        // 类路径依赖存在（libs/），不是 mod 依赖。
)
public class HbmzzZz {

    public static final String MODID = "hbmzz_zz";
    public static final String VERSION = "0.2.0";

    /** 转接层的两条接缝（接线步前是空转的，事件/命令经这里转手）。 */
    public static SessionEventFan events;
    public static CommandPort commands;

    /**
     * 同 JVM 接线的会话（总监 2026-12-25："mod同jvm直接api怼上"）。
     * init 里拉起：zz-core jar 在类路径上时，GameSession 经
     * {@link ZZCoreWiring} 与呈现面接好；内核实现由后续接线步提供
     * （zz-core 以外部 jar 形态存在，mod 侧只留对接点）。
     */
    public static GameSession session;

    /**
     * 服务端 tick 驱动（接线步收尾件）。attach 的契约把 tick 驱动留给
     * caller，本字段就是那个 caller：每次 ServerTickEvent 推一次
     * session.tick(dt)，dt 来自配置键 zz.session.tick.seconds（缺键大声失败）。
     */
    public static SessionTickDriver tickDriver;

    /** 事件总线监听器实例（注册/注销用同一对象）。 */
    private ServerTickListener tickListener;

    /** preInit 读到的配置（init 阶段取 tick 间隔键用；同一份，不重读）。 */
    private static ZZConfigSource lastConfig;

    @Mod.Instance(MODID)
    public static HbmzzZz instance;

    public static Logger logger;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        logger.info("HBMZZ-ZZ preInit: adapter seam between zz blocks and zz-core logic");

        events = new SessionEventFan();
        commands = new CommandPort();

        File config = event.getSuggestedConfigurationFile();
        ZZConfigSource cfg = loadConfig(config);
        lastConfig = cfg;
        // 配置接线：zz.* 键喂给呈现面与命令口；缺失键大声失败（不猜默认）
        ZZConfigLoaders.wireEventSinks(events, cfg);
        ZZConfigLoaders.wireCommandTargets(commands, cfg);
        logger.info("HBMZZ-ZZ wiring: "
                + ZZConfigLoaders.eventSinks(cfg).size() + " event sink(s), "
                + ZZConfigLoaders.commandTargets(cfg).size() + " command target(s)");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (event.getSide() == Side.CLIENT) {
            // 呈现面在后续接线步落地；客户端入口先空着，不发明渲染语义
            logger.info("HBMZZ-ZZ init: client side, presentation sinks pending wiring step");
        } else {
            // 服务端：同 JVM 接线。zz-core 以普通 jar 在类路径上，这里把
            // GameSession 怼到呈现面上，并挂 tick 驱动（attach 契约留给
            // caller 的那一半）。zz-core 不在类路径时如实报缺，不伪造会话。
            try {
                Class.forName("com.hbmzz.zzcore.session.GameSession");
            } catch (ClassNotFoundException e) {
                logger.error("HBMZZ-ZZ init: zz-core jar not on classpath; "
                        + "adapter seams stay unwired. Put zz-core on the runtime classpath "
                        + "(it is a plain library, NOT a mod dependency).");
                return;
            }

            // tick 间隔：唯一数值键，缺键/坏值大声失败（不猜默认）
            double tickSeconds = ZZConfigLoaders.sessionTickSeconds(lastConfig);

            // 内核实现是后续接线步的事：本步先把会话骨架与 tick 驱动接好，
            // 内核缺位时用 headless 占位内核顶住契约形状（零数值、零状态机，
            // 与转接层同口径），真实内核落地后替换 attach 的第一个参数即可。
            // 注意：占位内核不产任何真实工况，会话在占位期内空转属预期，
            // 不是接线失败。
            com.hbmzz.zzcore.kernel.KernelBridge kernel = placeholderKernel();
            session = ZZCoreWiring.attach(kernel, events);
            tickDriver = new SessionTickDriver(session, tickSeconds);

            tickListener = new ServerTickListener();
            MinecraftForge.EVENT_BUS.register(tickListener);
            logger.info("HBMZZ-ZZ init: server side, session wired and tick driver active "
                    + "(dt=" + tickSeconds + "s per server tick; kernel is headless placeholder "
                    + "until the wiring step lands the real one)");
        }
    }

    /**
     * headless 占位内核：只满足 KernelBridge 契约形状，不持任何状态与数值。
     * 真实内核（zz-core 主线提供）落地后由接线步替换；本占位仅保证
     * attach→tick 这条链在测试环境里可跑通。
     */
    private static com.hbmzz.zzcore.kernel.KernelBridge placeholderKernel() {
        return new com.hbmzz.zzcore.kernel.KernelBridge() {
            private final com.hbmzz.zzcore.kernel.KernelClock clock =
                    new com.hbmzz.zzcore.kernel.KernelClock() {
                        private double seconds;
                        @Override public double elapsedSeconds() { return seconds; }
                        @Override public void advance(double dt) {
                            if (dt < 0) throw new IllegalArgumentException("dt must be >= 0");
                            seconds += dt;
                        }
                    };
            @Override public void step() { }
            @Override public void setPumpDemand(double v) { }
            @Override public void setAuxPumpDemand(double v) { }
            @Override public void scram() { }
            @Override public double powerMw() { return 0.0; }
            @Override public com.hbmzz.zzcore.kernel.KernelClock clock() { return clock; }
        };
    }

    /**
     * 服务端 tick 监听：只过滤 phase（START 才推进），把一次 tick 转给
     * {@link SessionTickDriver}。监听器本身零逻辑——数值与会话推进都在
     * 驱动器和 GameSession 里。
     */
    private static final class ServerTickListener {
        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.START) {
                return;
            }
            if (tickDriver != null) {
                tickDriver.onServerTick();
            }
        }
    }

    private static ZZConfigSource loadConfig(File config) {
        if (!config.exists()) {
            // 无配置：不伪造空源、不静默猜默认。loader 的契约是"缺键大声失败"，
            // 这里就如实硬失败，并说清该建什么配置，而不是打一句"seams idle"
            // 再让 loader 抛一个对不上的 IllegalStateException。
            throw new IllegalStateException(
                    "HBMZZ-ZZ: missing config " + config + ". "
                    + "Create it with at least these keys (no defaults are guessed):\n"
                    + "  " + ZZConfigKeys.EVENT_SINKS + " = <comma-separated sink names>\n"
                    + "  " + ZZConfigKeys.COMMAND_TARGETS + " = <comma-separated target names>\n"
                    + "Adapter seams stay unwired until both keys are present.");
        }
        try {
            return ZZConfigSource.parseBytes(
                    java.nio.file.Files.readAllBytes(config.toPath()));
        } catch (IOException e) {
            throw new RuntimeException("HBMZZ-ZZ: cannot read config " + config, e);
        }
    }
}
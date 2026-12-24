/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz.kernel;

import com.hbmzz.rbmk.sim.SimConfig;
import com.hbmzz.rbmk.sim.Simulator;

/**
 * RbmkKernelAdapter — 包着 rbmk-sim 内核的真实 {@link ZZKernelBridge} 实现。
 *
 * <p>薄桥的落地形态：zz-core 会话层只认 KernelBridge，本类把会话的
 * step / 泵需求 / scram / 功率查询转手给 {@code com.hbmzz.rbmk.sim.Simulator}
 * （rbmk-sim main 1c0b905），不碰任何内核内部状态，不加数值。
 *
 * <p><b>SINGLE DRIVER 规则</b>：{@link #step()} 只转发内核 tick，绝不挪时钟；
 * 时钟（{@link KernelClock}）由会话层通过 {@link #advance(double)} 显式驱动。
 * 如果 step() 也挪钟，每 tick 时间走两遍——正是 ZZKernelClock 注释里警告的
 * 漂移 bug。内核自己的 elapsedSeconds 由内核按 tick 累计，但会话层的
 * "现在"以本适配器的时钟为准（advance 累计），二者天然一致：内核每 tick
 * 加 0.05s，advance 由会话层按同一 dt 驱动。
 *
 * <p>构造用默认原型几何（{@link SimConfig#prototype()}：1314 通道 / 221 棒 /
 * 4 环路 / 3200 MW），初始功率 0.2——与 rbmk-sim 的 {@code new Simulator(cfg)}
 * 默认行为一致。几何切换是后续呈现面的事，不进接缝。
 */
public final class RbmkKernelAdapter implements ZZKernelBridge {

    private final Simulator sim;
    private final KernelClockImpl clock;

    /** 默认原型几何 + 默认初始功率（0.2），与 rbmk-sim 默认构造一致。 */
    public RbmkKernelAdapter() {
        this(SimConfig.prototype(), 0.2);
    }

    /** 显式几何与初始功率（呈现面接线时用；接缝本身不带数值）。 */
    public RbmkKernelAdapter(SimConfig cfg, double initialPower) {
        if (cfg == null) {
            throw new IllegalArgumentException("kernel config must not be null");
        }
        this.sim = new Simulator(cfg, initialPower);
        this.clock = new KernelClockImpl();
    }

    // ------------------------------------------------------------- 命令面

    @Override
    public void step() {
        sim.step();
        // SINGLE DRIVER：时钟不挪。时间由会话层经 advance() 驱动。
    }

    @Override
    public void setPumpDemand(double v) {
        sim.setPumpDemand(v);
    }

    @Override
    public void setAuxPumpDemand(double v) {
        sim.setAuxPumpDemand(v);
    }

    @Override
    public void scram() {
        sim.scram();
    }

    @Override
    public double powerMw() {
        return sim.powerMw();
    }

    @Override
    public ZZKernelClock clock() {
        return clock;
    }

    /**
     * 供测试观察内核自身状态（遥测，不进接缝契约）。
     */
    Simulator sim() {
        return sim;
    }

    // ------------------------------------------------------------- 时钟实现

    /**
     * KernelClock 的真实实现：显式推进的模拟时钟。
     *
     * <p>为什么不用内核自己的 elapsedSeconds：内核的钟按 tick 累计，
     * 而会话层 tick(dt) 的 dt 是外部给定的——如果直接读内核的钟，
     * 会话 advance(0.1) 之后内核还没 step()，读数就落后了。
     * 所以时钟必须由会话层的 advance 驱动，内核只负责物理。
     */
    private static final class KernelClockImpl implements ZZKernelClock {

        private double elapsedSeconds;

        @Override
        public double elapsedSeconds() {
            return elapsedSeconds;
        }

        @Override
        public void advance(double dt) {
            if (dt < 0) {
                throw new IllegalArgumentException(
                        "dt must be >= 0; time does not run backwards");
            }
            elapsedSeconds += dt;
        }
    }
}
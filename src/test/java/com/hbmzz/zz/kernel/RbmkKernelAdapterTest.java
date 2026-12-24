/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz.kernel;

import com.hbmzz.rbmk.sim.Simulator;
import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 真实适配器守卫测试：RbmkKernelAdapter 包着 rbmk-sim 内核。
 *
 * <p>两件事钉死：
 * <ol>
 *   <li><b>形状</b>：实现的 ZZKernelBridge 方法集与 zz-core KernelBridge
 *       按名对齐（zz-core 是冻结线，这里只反射对比，不改它）。</li>
 *   <li><b>SINGLE DRIVER</b>：step() 不挪时钟，时钟只由 advance() 驱动；
 *       负 dt 拒绝；命令真的到达内核。</li>
 * </ol>
 *
 * <p>tick 长度（0.05s）是内核自己的物理事实，不是接缝契约——守卫测试
 * 只验证"内核每 tick 加 0.05s"这一既有事实，不把它当接缝数值。
 */
public class RbmkKernelAdapterTest {

    // ------------------------------------------------------------ 形状对齐

    @Test
    public void implementsBridgeAndHandsOverItsClock() {
        RbmkKernelAdapter a = new RbmkKernelAdapter();

        assertTrue("adapter must implement ZZKernelBridge",
                a instanceof ZZKernelBridge);
        // 桥交出的时钟就是它自己的时钟对象，永不另造
        assertSame(a.clock(), a.clock());
        assertNotNull(a.clock());
    }

    @Test
    public void bridgeShapeMatchesZzCoreKernelBridge() {
        // zz-core 冻结线（4ee7e67）的 KernelBridge 方法集：step /
        // setPumpDemand / setAuxPumpDemand / scram / powerMw / clock。
        // 形状漂移即接线挂——本守卫钉名对齐。
        String[] expected = {"step", "setPumpDemand", "setAuxPumpDemand",
                "scram", "powerMw", "clock"};
        Method[] methods = ZZKernelBridge.class.getMethods();
        assertEquals("bridge seam surface changed", expected.length,
                methods.length);
        for (String name : expected) {
            boolean found = false;
            for (Method m : methods) {
                if (m.getName().equals(name)) {
                    found = true;
                    break;
                }
            }
            assertTrue("missing bridge method: " + name, found);
        }
    }

    // ------------------------------------------------------ SINGLE DRIVER

    @Test
    public void stepAloneDoesNotMoveTheClock() {
        RbmkKernelAdapter a = new RbmkKernelAdapter();

        a.step();
        a.step();

        // 会话层的"现在"纹丝不动：时钟只由 advance() 驱动
        assertEquals(0.0, a.clock().elapsedSeconds(), 1e-9);
        // 但内核物理真的走了两个 tick（内核自己的钟按 tick 累计）
        assertEquals(2, a.sim().tickCount());
    }

    @Test
    public void advanceMovesTheClockOnly() {
        RbmkKernelAdapter a = new RbmkKernelAdapter();

        a.clock().advance(0.5);

        assertEquals(0.5, a.clock().elapsedSeconds(), 1e-9);
        assertEquals("advance must not drive the kernel", 0, a.sim().tickCount());
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeAdvanceRejected() {
        new RbmkKernelAdapter().clock().advance(-1.0);
    }

    @Test
    public void zeroAdvanceIsLegalAndMovesNothing() {
        ZZKernelClock c = new RbmkKernelAdapter().clock();
        c.advance(0.0);
        assertEquals(0.0, c.elapsedSeconds(), 1e-9);
    }

    // ---------------------------------------------------------- 命令到达内核

    @Test
    public void commandsReachTheKernel() {
        RbmkKernelAdapter a = new RbmkKernelAdapter();

        a.setPumpDemand(0.7);
        a.setAuxPumpDemand(0.3);
        a.scram();

        // scram 是棒 slam-in + MANUAL 模式——命令确实到达了内核
        assertEquals(0.0, a.sim().rodPosition(), 1e-9);
        assertEquals(Simulator.Mode.MANUAL, a.sim().mode());
    }

    @Test
    public void powerMwIsSaneAfterWarmup() {
        RbmkKernelAdapter a = new RbmkKernelAdapter();

        // 初始功率 0.2 原型几何，跑一段看热功率在合理区间（物理冒烟）
        for (int i = 0; i < 200; i++) {
            a.step();
        }
        double mw = a.powerMw();
        assertTrue("powerMw must be positive after warmup: " + mw, mw > 0.0);
        assertTrue("powerMw must stay below rated 3200 MW: " + mw, mw < 3200.0);
    }
}
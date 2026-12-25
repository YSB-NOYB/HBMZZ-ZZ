/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz.kernel;

import com.hbmzz.zzcore.kernel.KernelBridge;
import com.hbmzz.zzcore.kernel.KernelClock;
import com.hbmzz.zzcore.session.GameSession;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * tick 驱动器守卫：每次服务端 tick 恰好推一次会话，时钟与内核步数
 * 按 SINGLE DRIVER 规则走，不重不漏。
 */
public class SessionTickDriverTest {

    /** 计数内核：step 一次记一次，钟可显式推进（GameSession.tick 会推）。 */
    private static final class CountingKernel implements KernelBridge {
        final CountingClock clock = new CountingClock();
        int stepCount;

        @Override public void step() { stepCount++; }
        @Override public void setPumpDemand(double v) { }
        @Override public void setAuxPumpDemand(double v) { }
        @Override public void scram() { }
        @Override public double powerMw() { return 0.0; }
        @Override public KernelClock clock() { return clock; }
    }

    private static final class CountingClock implements KernelClock {
        double seconds;
        @Override public double elapsedSeconds() { return seconds; }
        @Override public void advance(double dt) {
            if (dt < 0) throw new IllegalArgumentException("dt must be >= 0");
            seconds += dt;
        }
    }

    private static GameSession wiredSession(CountingKernel kernel) {
        return ZZCoreWiring.attach(kernel, new SessionEventFan());
    }

    @Test
    public void eachServerTickAdvancesSessionOnce() {
        CountingKernel kernel = new CountingKernel();
        GameSession session = wiredSession(kernel);
        SessionTickDriver driver = new SessionTickDriver(session, 0.05);

        driver.onServerTick();
        driver.onServerTick();
        driver.onServerTick();

        // SINGLE DRIVER：3 次 tick = 时钟 0.15s、内核 step 恰好 3 次
        assertEquals(0.15, session.worldSeconds(), 1e-9);
        assertEquals(3, kernel.stepCount);
        assertEquals(0.05, driver.tickSeconds(), 0.0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullSessionRejected() {
        new SessionTickDriver(null, 0.05);
    }

    @Test(expected = IllegalArgumentException.class)
    public void zeroSecondsRejected() {
        CountingKernel kernel = new CountingKernel();
        new SessionTickDriver(wiredSession(kernel), 0.0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeSecondsRejected() {
        CountingKernel kernel = new CountingKernel();
        new SessionTickDriver(wiredSession(kernel), -0.05);
    }

    @Test(expected = IllegalArgumentException.class)
    public void nanSecondsRejected() {
        CountingKernel kernel = new CountingKernel();
        new SessionTickDriver(wiredSession(kernel), Double.NaN);
    }

    @Test(expected = IllegalArgumentException.class)
    public void infiniteSecondsRejected() {
        CountingKernel kernel = new CountingKernel();
        new SessionTickDriver(wiredSession(kernel), Double.POSITIVE_INFINITY);
    }
}
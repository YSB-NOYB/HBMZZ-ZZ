/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz;

import com.hbmzz.zz.kernel.StubClock;
import com.hbmzz.zz.kernel.StubKernel;
import com.hbmzz.zz.kernel.ZZKernelBridge;
import org.junit.Test;

import static org.junit.Assert.assertSame;

/**
 * 门面测试：ZZAdapter 只暴露类型化的内核窗口，不自己造桥、不自己造钟。
 */
public class ZZAdapterTest {

    @Test
    public void acceptsAWellFormedBridge() {
        StubKernel k = new StubKernel();
        // 不抛异常即通过；桥带着自己的钟，钟永不缺失
        ZZAdapter.requireKernelBridge(k);
        assertSame(k.stubClock(), k.clock());
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullBridgeRejected() {
        ZZAdapter.requireKernelBridge(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void bridgeWithoutClockRejected() {
        // 桥可以没有实现，但钟缺失的桥必须被拒——否则每个调用方都得
        // 特判"没有时间"，那是没有测试覆盖的分支
        ZZKernelBridge broken = new ZZKernelBridge() {
            @Override public void step() { }
            @Override public void setPumpDemand(double v) { }
            @Override public void setAuxPumpDemand(double v) { }
            @Override public void scram() { }
            @Override public double powerMw() { return 0.0; }
            @Override public StubClock clock() { return null; }
        };
        ZZAdapter.requireKernelBridge(broken);
    }
}
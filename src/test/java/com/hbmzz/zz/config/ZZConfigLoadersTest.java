/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz.config;

import com.hbmzz.zz.kernel.CommandPort;
import com.hbmzz.zz.kernel.SessionEventFan;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 配置装载测试：ZZConfigLoaders 把 zz.* 配置键喂给事件扇出面和命令口，
 * 缺失键大声失败，且只认本模块的键表。
 */
public class ZZConfigLoadersTest {

    private static ZZConfigSource sample() {
        return ZZConfigSource.parse(
                "zz.event.sinks = panel-a, panel-b\n"
                        + "zz.command.targets = session, terminal\n");
    }

    @Test
    public void wiresEveryConfiguredSink() {
        SessionEventFan fan = new SessionEventFan();
        ZZConfigLoaders.wireEventSinks(fan, sample());

        assertEquals(1, fan.listenerCount("panel-a"));
        assertEquals(1, fan.listenerCount("panel-b"));
    }

    @Test
    public void wiresEveryConfiguredTarget() {
        CommandPort port = new CommandPort();
        ZZConfigLoaders.wireCommandTargets(port, sample());

        assertEquals(2, port.handlerCount());
    }

    @Test
    public void rawListsFollowConfigOrder() {
        List<String> sinks = ZZConfigLoaders.eventSinks(sample());
        List<String> targets = ZZConfigLoaders.commandTargets(sample());

        assertEquals(Arrays.asList("panel-a", "panel-b"), sinks);
        assertEquals(Arrays.asList("session", "terminal"), targets);
    }

    @Test(expected = IllegalStateException.class)
    public void missingKeyFailsLoudly() {
        ZZConfigLoaders.wireEventSinks(new SessionEventFan(),
                ZZConfigSource.parse("zz.command.targets = t\n"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullConfigRejected() {
        ZZConfigLoaders.eventSinks(null);
    }

    @Test
    public void onlyAdapterKeysAreKnown() {
        // 守卫：会话键归会话层，转接层键表只认 zz.* 前缀，不替会话层背书
        for (String key : ZZConfigKeys.ALL) {
            assertTrue("adapter key must be zz.*: " + key,
                    key.startsWith("zz."));
        }
        assertTrue(ZZConfigKeys.isKnown(ZZConfigKeys.EVENT_SINKS));
        assertTrue(ZZConfigKeys.isKnown(ZZConfigKeys.COMMAND_TARGETS));
        assertTrue(!ZZConfigKeys.isKnown("control.room.nodes"));
    }
}
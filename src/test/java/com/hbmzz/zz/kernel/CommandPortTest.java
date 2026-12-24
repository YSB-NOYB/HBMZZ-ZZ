/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz.kernel;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * 命令口测试：CommandPort 是平板/电脑命令进入会话的路由口，
 * 只验形状不验语义，坏 handler 不卡死端口。
 */
public class CommandPortTest {

    @Test
    public void handlerReceivesRoutedCommands() {
        CommandPort port = new CommandPort();
        final List<String> seen = new ArrayList<String>();
        port.addHandler(new CommandPort.CommandHandler() {
            @Override
            public void onCommand(String name, java.util.Map<String, String> payload) {
                seen.add(name);
            }
        });

        port.route("pump.demand", Collections.<String, String>emptyMap());

        assertEquals(1, seen.size());
        assertEquals("pump.demand", seen.get(0));
    }

    @Test
    public void sameHandlerTwiceIsNoOp() {
        CommandPort port = new CommandPort();
        CommandPort.CommandHandler h = new CommandPort.CommandHandler() {
            @Override
            public void onCommand(String name, java.util.Map<String, String> payload) {
            }
        };
        port.addHandler(h);
        port.addHandler(h);

        assertEquals(1, port.handlerCount());
    }

    @Test
    public void throwingHandlerDoesNotJamThePort() {
        CommandPort port = new CommandPort();
        port.addHandler(new CommandPort.CommandHandler() {
            @Override
            public void onCommand(String name, java.util.Map<String, String> payload) {
                throw new RuntimeException("broken handler");
            }
        });
        final List<String> order = new ArrayList<String>();
        port.addHandler(new CommandPort.CommandHandler() {
            @Override
            public void onCommand(String name, java.util.Map<String, String> payload) {
                order.add(name);
            }
        });

        port.route("scram", Collections.<String, String>emptyMap());

        assertEquals(1, order.size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void emptyCommandRejected() {
        new CommandPort().route(null, Collections.<String, String>emptyMap());
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullHandlerRejected() {
        new CommandPort().addHandler(null);
    }
}
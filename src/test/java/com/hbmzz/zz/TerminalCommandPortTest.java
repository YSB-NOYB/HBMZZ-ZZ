/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class TerminalCommandPortTest {

    @Test
    public void handlerReceivesRoutedCommands() {
        TerminalCommandPort port = new TerminalCommandPort();
        final List<String> seen = new ArrayList<String>();
        port.addHandler(new TerminalCommandPort.CommandHandler() {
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
        TerminalCommandPort port = new TerminalCommandPort();
        TerminalCommandPort.CommandHandler h = new TerminalCommandPort.CommandHandler() {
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
        TerminalCommandPort port = new TerminalCommandPort();
        port.addHandler(new TerminalCommandPort.CommandHandler() {
            @Override
            public void onCommand(String name, java.util.Map<String, String> payload) {
                throw new RuntimeException("broken handler");
            }
        });
        final List<String> order = new ArrayList<String>();
        port.addHandler(new TerminalCommandPort.CommandHandler() {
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
        new TerminalCommandPort().route(null, Collections.<String, String>emptyMap());
    }
}
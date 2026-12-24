/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class EventBridgeTest {

    private static final class Recorder implements EventBridge.Sink {
        final List<String> seen = new ArrayList<String>();

        @Override
        public void onSessionEvent(String name, java.util.Map<String, String> payload) {
            seen.add(name);
        }
    }

    @Test
    public void sinkReceivesEveryDeliveredEvent() {
        EventBridge bridge = new EventBridge();
        Recorder r = new Recorder();
        bridge.addSink(r);

        bridge.deliver("session.opening.started", Collections.<String, String>emptyMap());
        bridge.deliver("power.transfer", null);

        assertEquals(2, r.seen.size());
        assertEquals("session.opening.started", r.seen.get(0));
        assertEquals("power.transfer", r.seen.get(1));
    }

    @Test
    public void sameSinkTwiceIsNoOp() {
        EventBridge bridge = new EventBridge();
        Recorder r = new Recorder();
        bridge.addSink(r);
        bridge.addSink(r);

        assertEquals(1, bridge.sinkCount());
    }

    @Test
    public void throwingSinkDoesNotBlindTheOthers() {
        EventBridge bridge = new EventBridge();
        final List<String> order = new ArrayList<String>();
        bridge.addSink(new EventBridge.Sink() {
            @Override
            public void onSessionEvent(String name, java.util.Map<String, String> payload) {
                throw new RuntimeException("broken sink");
            }
        });
        bridge.addSink(new EventBridge.Sink() {
            @Override
            public void onSessionEvent(String name, java.util.Map<String, String> payload) {
                order.add(name);
            }
        });

        bridge.deliver("power.shed", Collections.<String, String>emptyMap());

        assertEquals(1, order.size());
        assertEquals("power.shed", order.get(0));
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullSinkRejected() {
        new EventBridge().addSink(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void emptyNameRejected() {
        new EventBridge().deliver("", Collections.<String, String>emptyMap());
    }
}
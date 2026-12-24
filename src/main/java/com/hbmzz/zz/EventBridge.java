/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * EventBridge — forwards zz-core session events to block-side sinks.
 *
 * <p>zz-core's EventBus emits plain strings with string payloads; the block
 * side (zz) renders them on buildings and the terminal side shows them on
 * tablets/computers. This bridge subscribes once and fans out, so the
 * session layer never learns who is listening.
 *
 * <p>Delivery rules mirror zz-core's EventBus: synchronous, last errors
 * swallowed per sink (one broken sink must not blind the others), and the
 * payload is handed over read-only.
 */
public final class EventBridge {

    /** A block-side or terminal-side sink. */
    public interface Sink {
        void onSessionEvent(String name, Map<String, String> payload);
    }

    private final List<Sink> sinks = new ArrayList<Sink>();

    /**
     * Register a sink. Same instance twice is a no-op (no double delivery).
     */
    public void addSink(Sink sink) {
        if (sink == null) {
            throw new IllegalArgumentException("sink must not be null");
        }
        if (!sinks.contains(sink)) {
            sinks.add(sink);
        }
    }

    public void removeSink(Sink sink) {
        sinks.remove(sink);
    }

    /**
     * Fan one event out. A sink that throws is skipped and the fan-out
     * continues — the bridge's job is delivery, not sink debugging.
     */
    public void deliver(String name, Map<String, String> payload) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("event name must not be empty");
        }
        Map<String, String> snapshot = payload == null
                ? Collections.<String, String>emptyMap()
                : Collections.unmodifiableMap(payload);
        for (Sink s : new ArrayList<Sink>(sinks)) {
            try {
                s.onSessionEvent(name, snapshot);
            } catch (RuntimeException e) {
                // a broken sink must not blind the rest
            }
        }
    }

    public int sinkCount() {
        return sinks.size();
    }
}
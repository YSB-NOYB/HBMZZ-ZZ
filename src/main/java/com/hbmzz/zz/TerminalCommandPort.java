/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * TerminalCommandPort — the tablet/computer side's way IN.
 *
 * <p>zz-core owns both terminals (tablet and computer) and the session
 * logic behind them. When a terminal UI needs to command the session
 * (pump demand, scram, opening sequence), the command travels through
 * this port and out to a registered handler. The port validates shape
 * (non-empty command name) but not meaning: which commands exist is
 * zz-core's business, and this layer does not invent any.
 *
 * <p>COMMANDS ARE NAMES ONLY. Payloads are string maps, exactly like
 * EventBus payloads — no numbers cross this boundary, so a pending
 * numeric ruling never lands here by accident.
 */
public final class TerminalCommandPort {

    /** One handler of terminal-originated commands. */
    public interface CommandHandler {
        void onCommand(String name, java.util.Map<String, String> payload);
    }

    private final List<CommandHandler> handlers = new ArrayList<CommandHandler>();

    public void addHandler(CommandHandler handler) {
        if (handler == null) {
            throw new IllegalArgumentException("handler must not be null");
        }
        if (!handlers.contains(handler)) {
            handlers.add(handler);
        }
    }

    public void removeHandler(CommandHandler handler) {
        handlers.remove(handler);
    }

    /**
     * Route one command. As with EventBridge, a throwing handler is
     * skipped so one bad terminal cannot jam the others.
     */
    public void route(String name, java.util.Map<String, String> payload) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("command name must not be empty");
        }
        java.util.Map<String, String> snapshot = payload == null
                ? Collections.<String, String>emptyMap()
                : Collections.unmodifiableMap(payload);
        for (CommandHandler h : new ArrayList<CommandHandler>(handlers)) {
            try {
                h.onCommand(name, snapshot);
            } catch (RuntimeException e) {
                // one bad handler must not jam the port
            }
        }
    }

    public int handlerCount() {
        return handlers.size();
    }
}
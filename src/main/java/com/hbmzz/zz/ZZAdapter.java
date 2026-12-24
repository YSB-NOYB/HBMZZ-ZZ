/*
 * HBMZZ-ZZ - adapter between the zz-series buildings and zz-core logic.
 * Copyright (C) 2026 Yang Sibo (ysb-discowave)
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, version 3.
 *
 * See NOTICE.md / LICENSE for details.
 */

package com.hbmzz.zz;

/**
 * ZZAdapter — the middle layer's front door.
 *
 * <p>Division of labour (director's ruling, 2026-12-24):
 * <ul>
 *   <li>zz (building line) owns blocks;</li>
 *   <li>zz-core owns logic plus the tablet and computer terminals;</li>
 *   <li>this mod owns ONLY the hand-off between them.</li>
 * </ul>
 *
 * <p>v1 shape: the adapter is a pair of ports — the block side subscribes to
 * session events it cares about, and the terminal side forwards operator
 * commands into the session. It holds no state machine of its own: the
 * state lives in zz-core's GameSession, and duplicating any of it here
 * would give two sources of truth.
 *
 * <p>STRUCTURE ONLY. No numeric constants, no tick lengths, no event-name
 * inventing: event names arrive from zz-core's SessionEvents, and this layer
 * forwards them verbatim so a pending NTMCE rename propagates by following,
 * not by re-deciding.
 */
public final class ZZAdapter {

    private ZZAdapter() {
        // front door, not instantiable on its own
    }
}
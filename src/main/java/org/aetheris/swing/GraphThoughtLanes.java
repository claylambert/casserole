/*
 * Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
 * All rights reserved.
 *
 * Author: Clay Lambert
 *
 * Licensed under the MIT License.
 * If you use or modify this source, you must include this copyright notice
 * and the MIT License permission notice in all copies or substantial portions
 * of the software, including modifications.
 */

package org.aetheris.swing;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Each login keeps its own reasoning buffer.
 * A chunk for one login stays out of every other buffer.
 * The event thread drains one login at a time.
 *
 * @author clayl (2026-11-29)
 */
// @aa-sdd L40 aetheris-plan-f-346.001.md FINESSE:f-346
final class GraphThoughtLanes {

    private final Map<String, GraphThoughtDrain> drains = new LinkedHashMap<String, GraphThoughtDrain>();
    private final GraphThoughtDrain.Poster poster;

    /**
     * The constructor posts each paint on the event thread.
     */
    GraphThoughtLanes() {
        this(null);
    }

    /**
     * The constructor posts each paint through {@code poster}.
     * A null poster uses the event thread.
     *
     * @param poster the poster, or null for the event thread
     */
    GraphThoughtLanes(GraphThoughtDrain.Poster poster) {
        this.poster = poster;
    }

    /**
     * The method keeps one chunk on that login's buffer.
     * A null or empty login returns without a buffer.
     * The first chunk for a login builds that buffer.
     * A later chunk for the same login joins that buffer.
     *
     * @param login the login that owns the walk
     * @param chunk the reasoning text
     * @param publish the paint for that login
     */
    void offer(String login, String chunk, Runnable publish) {
        if (login == null || login.isEmpty()) {
            return;
        }
        GraphThoughtDrain drain;
        synchronized (drains) {
            drain = drains.get(login);
            if (drain == null) {
                if (publish == null) {
                    return;
                }
                if (poster == null) {
                    drain = new GraphThoughtDrain(publish);
                } else {
                    drain = new GraphThoughtDrain(publish, poster);
                }
                drains.put(login, drain);
            }
        }
        drain.offer(chunk);
    }

    /**
     * The method returns the text waiting for one login and clears that wait.
     * A login with no buffer returns empty.
     *
     * @param login the login that owns the walk
     * @return the text, or empty
     */
    String take(String login) {
        if (login == null || login.isEmpty()) {
            return "";
        }
        GraphThoughtDrain drain;
        synchronized (drains) {
            drain = drains.get(login);
        }
        if (drain == null) {
            return "";
        }
        return drain.take();
    }
}

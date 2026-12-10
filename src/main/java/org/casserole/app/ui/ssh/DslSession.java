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

package org.casserole.app.ui.ssh;

import java.util.ArrayList;
import java.util.List;

/**
 * The class keeps one DSL session.
 * A cold session starts with the preamble.
 * A later ask continues the text the session already holds.
 * A later round keeps each window label.
 * The words on that window line stay on the current ask.
 * The shell chat and the canvas chat are not this session.
 *
 * @author clayl (2026-11-30)
 */
final class DslSession { // @aa-sdd PK-1480 PK-1512 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md

    /** The boot id for the fast DSL session. An empty boot does not keep a hold. */
    static final String BOOT = "dsl";

    /** The boot id for the deep DSL session. Fast keeps {@link #BOOT}. */
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    static final String BOOT_DEEP = "dsl-deep";

    private final List<String[]> rounds = new ArrayList<String[]>();
    private String held = "";
    private String pending = "";
    private String sent = "";
    private boolean warm;
    private boolean flying;
    /** Deep is the grammar until a walk selects Fast. A later door of this session keeps that choice. */
    private boolean grammarSet = true;
    private boolean fastGrammar;

    /**
     * The method opens a new session.
     * The next ask sends the preamble.
     * The window this session holds is cleared.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    synchronized void begin() {
        held = "";
        pending = "";
        sent = "";
        warm = false;
        flying = false;
        rounds.clear();
    }

    /**
     * The method keeps the grammar this session already chose.
     * The first Fast after Deep opens a new session. Deep after Fast does the same.
     * The same grammar leaves the hold. A new door does not clear it.
     *
     * @param fast The flag is true when this walk sends the fast preamble.
     */
    synchronized void useGrammar(boolean fast) {
        if (grammarSet && fastGrammar != fast) {
            begin();
        }
        fastGrammar = fast;
        grammarSet = true;
    }

    /**
     * The method builds the text this ask sends.
     * A cold session is the preamble, a newline, and the ask.
     * A warm session is the held text and the ask.
     *
     * @param preamble The preamble is the session grammar.
     * @param ask The ask is this brief. A null ask is empty.
     * @return The return value is the session text.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    synchronized String compose(String preamble, String ask) {
        String grammar = preamble == null ? "" : preamble;
        pending = ask == null ? "" : ask;
        String body;
        if (!warm) {
            body = grammar + "\n" + pending;
        } else {
            body = held + pending;
        }
        sent = body;
        flying = true;
        return body;
    }

    /**
     * The method stores a finished ask.
     * A non-empty reply is stored as an assistant block.
     * An empty reply stores the sent text alone.
     * A thrown ask does not call this method.
     * The stored ask keeps each window label.
     * The words on that window line stay off the later round.
     *
     * @param sent The sent text is the session text this ask used.
     * @param reply The reply is the assistant text. The value may be empty.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    // @aa-sdd L40 aetheris-plan-f-382.001.md FINESSE:f-382
    synchronized void land(String sent, String reply) {
        String body = sent == null ? "" : sent;
        String answer = reply == null ? "" : reply;
        String block = "";
        if (answer.length() > 0) {
            block = "assistant\n" + answer + "\n\n";
        }
        String ask = pending == null ? "" : pending;
        String kept = heldAsk(ask);
        String prefix = body;
        if (ask.length() > 0 && body.endsWith(ask)) {
            prefix = body.substring(0, body.length() - ask.length());
        }
        held = prefix + kept + block;
        rounds.add(new String[] {kept, answer});
        warm = true;
        flying = false;
        this.sent = "";
    }

    /**
     * The method returns the DSL window this session is holding.
     * An ask in flight returns the text that ask sent.
     * A quiet session returns the text the last ask left.
     * A new session returns an empty string.
     * The shell chat and the canvas chat are not this window.
     *
     * @return The return value is that window. It may be empty.
     */
    synchronized String context() {
        if (flying) {
            return sent == null ? "" : sent;
        }
        return held == null ? "" : held;
    }

    /**
     * The method keeps one finished ask for a later round.
     * A window line keeps the turn label.
     * The words after that label stay off.
     * A line outside the window stays as it was.
     *
     * @param ask The ask is the brief that just finished. The value may be empty.
     * @return The return value is the ask a later round keeps.
     */
    // @aa-sdd L40 aetheris-plan-f-382.001.md FINESSE:f-382
    static String heldAsk(String ask) {
        if (ask == null || ask.length() == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(ask.length());
        int at = 0;
        boolean window = false;
        while (at < ask.length()) {
            int end = ask.indexOf('\n', at);
            if (end < 0) {
                end = ask.length();
            }
            String line = ask.substring(at, end);
            if (line.endsWith("\r")) {
                line = line.substring(0, line.length() - 1);
            }
            boolean nl = end < ask.length();
            if ("window:".equals(line)) {
                window = true;
                sb.append(line);
            } else if (window && line.startsWith("- ")) {
                int cut = line.indexOf(' ', 2);
                sb.append(cut > 0 ? line.substring(0, cut) : line);
            } else {
                window = false;
                sb.append(line);
            }
            if (nl) {
                sb.append('\n');
            }
            if (end == ask.length()) {
                break;
            }
            at = end + 1;
        }
        return sb.toString();
    }

    /**
     * The method returns the finished rounds.
     * Each pair is the ask and then the reply.
     * The ask still in flight is not included.
     *
     * @return The return value is a copy of those pairs.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    synchronized List<String[]> rounds() {
        return new ArrayList<String[]>(rounds);
    }
}

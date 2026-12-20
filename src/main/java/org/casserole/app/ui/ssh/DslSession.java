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

import org.casserole.mood.MoodDesk;
import org.roux.token.HeuristicTokenCounter;

/**
 * The class keeps one DSL session.
 * A cold session starts with the preamble.
 * A later ask continues the text the session already holds.
 * A later round keeps each window label.
 * The words on that window line stay on the current ask.
 * A quiet ask leaves a stored mood block off the later round.
 * An ask that carries the mood block leaves that block.
 * The shell chat and the canvas chat are not this session.
 *
 * @author clayl (2026-11-30)
 */
final class DslSession {

    /** The boot id for the fast DSL session. An empty boot does not keep a hold. */
    static final String BOOT = "dsl";

    /** The boot id for the deep DSL session. Fast keeps {@link #BOOT}. */
    static final String BOOT_DEEP = "dsl-deep";

    private final List<String[]> rounds = new ArrayList<String[]>();
    private String held = "";
    private String pending = "";
    private String sent = "";
    private boolean warm;
    private boolean flying;
    /** The window the event thread may read. The read does not take this session's lock. */
    private volatile String face = "";
    /** The token count of {@link #face}. The model lane writes it. */
    private volatile int heatTokens;
    /** The character count of {@link #face}. The model lane writes it. */
    private volatile int heatChars;
    /** The row count of {@link #face}. The model lane writes it. */
    private volatile int heatBlocks;
    /** Deep is the grammar until a walk selects Fast. A later door of this session keeps that choice. */
    private boolean grammarSet = true;
    private boolean fastGrammar;

    /** The sentence that follows the mood closer in the block this walk writes. */
    private static final String MOOD_GROUP = "Do not write a mood group in the reply.";

    /** The mapping check this walk writes after a live mood block. */
    private static final String MAP_CHECK = "This is an intent mapping check.";

    /**
     * The method opens a new session.
     * The held text, the pending ask, and the sent text are cleared.
     * The warm flag and the in-flight flag are cleared.
     * The finished rounds are cleared.
     * The published window is cleared.
     * The token count, the character count, and the row count are set to zero.
     * The next ask sends the preamble.
     * The grammar choice stays.
     */
    synchronized void begin() {
        held = "";
        pending = "";
        sent = "";
        warm = false;
        flying = false;
        rounds.clear();
        face = "";
        heatTokens = 0;
        heatChars = 0;
        heatBlocks = 0;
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
     * A quiet ask leaves a stored mood block off that text.
     *
     * @param preamble The preamble is the session grammar.
     * @param ask The ask is this brief. A null ask is empty.
     * @return The return value is the session text.
     */
    synchronized String compose(String preamble, String ask) { // @aa-sdd PK-1480 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        String grammar = preamble == null ? "" : preamble;
        pending = ask == null ? "" : ask;
        if (warm && !askCarriesMood(pending)) {
            held = dropQuietMood(held);
            quietRounds();
        }
        String body;
        if (!warm) {
            body = grammar + "\n" + pending;
        } else {
            body = held + pending;
        }
        sent = body;
        flying = true;
        face = body;
        return body;
    }

    /**
     * The method stores a finished ask.
     * A non-empty reply is stored as an assistant block.
     * An empty reply stores the sent text alone.
     * A thrown ask does not call this method.
     * The stored ask keeps each window label.
     * The words on that window line stay off the later round.
     * A quiet ask leaves a stored mood block off that round.
     *
     * @param sent The sent text is the session text this ask used.
     * @param reply The reply is the assistant text. The value may be empty.
     */
    synchronized void land(String sent, String reply) { // @aa-sdd PK-1512 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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
        if (!askCarriesMood(ask)) {
            prefix = dropQuietMood(prefix);
            kept = dropQuietMood(kept);
        }
        held = prefix + kept + block;
        rounds.add(new String[] {kept, answer});
        warm = true;
        flying = false;
        this.sent = "";
        face = held;
    }

    /**
     * The method returns the window last published.
     * The caller does not take this session's lock.
     * A null window returns empty.
     * The session stays.
     *
     * @return The return value is that window. It may be empty.
     */
    String face() {
        String text = face;
        return text == null ? "" : text;
    }

    /**
     * The method publishes the heat of one window.
     * A null text counts as empty.
     * The character count is the length.
     * The row count is the non-blank rows.
     * The token count is the heuristic count of that text.
     * The caller is the model lane. The count runs here.
     * The event thread reads {@link #heat()} and does not take this session's lock.
     * The held window stays.
     *
     * @param text The text is the window. A null text counts as empty.
     */
    void note(String text) {
        String body = text == null ? "" : text;
        heatChars = body.length();
        heatBlocks = rows(body);
        heatTokens = new HeuristicTokenCounter().count(body);
    }

    /**
     * The method returns the published token count.
     * The caller does not take this session's lock.
     *
     * @return The return value is that count.
     */
    int heat() {
        return heatTokens;
    }

    /**
     * The method returns the published character count.
     * The caller does not take this session's lock.
     *
     * @return The return value is that count.
     */
    int heatChars() {
        return heatChars;
    }

    /**
     * The method returns the published row count.
     * The caller does not take this session's lock.
     *
     * @return The return value is that count.
     */
    int heatBlocks() {
        return heatBlocks;
    }

    /**
     * The method counts the non-blank rows in one window.
     * A null text returns zero. An empty text returns zero.
     *
     * @param text The text is the window.
     * @return The return value is that count.
     */
    private static int rows(String text) {
        if (text == null || text.length() == 0) {
            return 0;
        }
        int count = 0;
        int start = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i == text.length() || text.charAt(i) == '\n') {
                int left = start;
                int right = i;
                while (left < right && text.charAt(left) <= ' ') {
                    left++;
                }
                while (right > left && text.charAt(right - 1) <= ' ') {
                    right--;
                }
                if (right > left) {
                    count++;
                }
                start = i + 1;
            }
        }
        return count;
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
     * The method reports whether this ask carries the mood block.
     * A line that is exactly {@code mood:} carries it.
     * A quiet ask does not.
     *
     * @param ask The ask is this brief. The value may be empty.
     * @return The return value is true when that line is present.
     */
    static boolean askCarriesMood(String ask) {
        int at = 0;
        if (ask == null || ask.length() == 0) {
            return false;
        }
        while (at < ask.length()) {
            Mark line = readLine(ask, at);
            if (line == null) {
                break;
            }
            if ("mood:".equals(line.text)) {
                return true;
            }
            if (line.next <= at) {
                break;
            }
            at = line.next;
        }
        return false;
    }

    /**
     * The method drops a stored mood block from one quiet conversation.
     * The assistant reply stays.
     * A line outside that block stays.
     * A stored mapping check leaves with the block.
     *
     * @param text The text is the held conversation. The value may be empty.
     * @return The return value is that conversation. An unchanged text is the same string.
     */
    static String dropQuietMood(String text) {
        if (text == null || text.length() == 0) {
            return text == null ? "" : text;
        }
        if (text.indexOf("mood:") < 0 && text.indexOf(MAP_CHECK) < 0) {
            return text;
        }
        StringBuilder sb = new StringBuilder(text.length());
        boolean changed = false;
        boolean assistant = false;
        int at = 0;
        while (at < text.length()) {
            int end = text.indexOf('\n', at);
            boolean nl = end >= 0;
            if (!nl) {
                end = text.length();
            }
            String raw = text.substring(at, end);
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            int next = nl ? end + 1 : end;
            if (assistant) {
                if ("intent-ask: 1".equals(line)) {
                    assistant = false;
                } else {
                    sb.append(raw);
                    if (nl) {
                        sb.append('\n');
                    }
                    at = next;
                    continue;
                }
            }
            if ("assistant".equals(line)) {
                assistant = true;
                sb.append(raw);
                if (nl) {
                    sb.append('\n');
                }
                at = next;
                continue;
            }
            if ("mood:".equals(line)) {
                int skip = moodBlockEnd(text, next);
                if (skip >= 0) {
                    changed = true;
                    at = skip;
                    continue;
                }
            }
            if (line.startsWith(MAP_CHECK)) {
                changed = true;
                at = next;
                continue;
            }
            sb.append(raw);
            if (nl) {
                sb.append('\n');
            }
            if (next <= at) {
                break;
            }
            at = next;
        }
        if (!changed) {
            return text;
        }
        return sb.toString();
    }

    /**
     * The method finds the end of the mood block this walk writes.
     * The line after {@code mood:} is where the read starts.
     * A line that is not that shape returns -1.
     *
     * @param text The text is the conversation that holds the block.
     * @param at The index is the first character after the {@code mood:} line.
     * @return The return value is the index just after the block. A miss is -1.
     */
    private static int moodBlockEnd(String text, int at) {
        int cursor = at;
        while (cursor < text.length()) {
            Mark line = readLine(text, cursor);
            if (line == null) {
                return -1;
            }
            if (line.text.startsWith("- ")) {
                if (line.next <= cursor) {
                    return -1;
                }
                cursor = line.next;
                continue;
            }
            if (!MoodDesk.OPENER.equals(line.text)) {
                return -1;
            }
            cursor = line.next;
            break;
        }
        if (cursor >= text.length() && (cursor == at || cursor == 0)) {
            return -1;
        }
        Mark moodLine = readLine(text, cursor);
        if (moodLine == null) {
            return -1;
        }
        cursor = moodLine.next;
        Mark closer = readLine(text, cursor);
        if (closer == null || !MoodDesk.CLOSER.equals(closer.text)) {
            return -1;
        }
        cursor = closer.next;
        Mark tail = readLine(text, cursor);
        if (tail != null && tail.text.indexOf(MOOD_GROUP) >= 0) {
            cursor = tail.next;
        }
        return cursor;
    }

    /**
     * The method reads one line.
     * A carriage return at the end of the line stays off the text.
     *
     * @param text The text is the conversation.
     * @param at The index is the first character of the line.
     * @return The return value is that line. The end of the text returns null.
     */
    private static Mark readLine(String text, int at) {
        if (text == null || at < 0 || at >= text.length()) {
            return null;
        }
        int end = text.indexOf('\n', at);
        if (end < 0) {
            end = text.length();
        }
        String line = text.substring(at, end);
        if (line.endsWith("\r")) {
            line = line.substring(0, line.length() - 1);
        }
        int next = end < text.length() ? end + 1 : end;
        return new Mark(line, next);
    }

    /**
     * The method leaves the mood block off each finished ask.
     * The reply on that round stays.
     */
    private void quietRounds() {
        for (int i = 0; i < rounds.size(); i++) {
            String[] round = rounds.get(i);
            if (round == null || round.length == 0 || round[0] == null) {
                continue;
            }
            round[0] = dropQuietMood(round[0]);
        }
    }

    /**
     * One line and the index of the next line.
     * The text is the line with a trailing carriage return already removed.
     * The index is the first character after that line.
     * The mark does not read the conversation again.
     */
    private static final class Mark {
        private final String text;
        private final int next;

        /**
         * The constructor stores the line and the next index.
         * The text is not trimmed.
         * The conversation stays.
         *
         * @param text The text is the line.
         * @param next The index is the first character of the following line.
         */
        private Mark(String text, int next) {
            this.text = text;
            this.next = next;
        }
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
    synchronized List<String[]> rounds() {
        return new ArrayList<String[]>(rounds);
    }
}
/*****************************************************************************************
 * End of Class: DslSession.java 122026
 ****************************************************************************************/

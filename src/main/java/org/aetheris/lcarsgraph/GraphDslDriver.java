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

package org.aetheris.lcarsgraph;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.casserole.mood.MoodDesk;

/**
 * One empty graph hydrates from the conversation.
 * A graph that already holds an intent is left as the vault restored it.
 * The ask is the EN-IR brief. One repair follows a fault.
 * A message that misses the block yields the thought when that thought passes.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1477 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
// @aa-sdd L40 aetheris-plan-f-310.001.md FINESSE:f-310
public final class GraphDslDriver {

    /** One step stays inside this many characters. A longer turn stands alone. */
    static final int STEP_CHARS = 12000;

    private static final String[] GLUE = {"and", "a", "the", "then"};
    private static final String[] RELATIONS = {"pulls against", "supports", "refines", "contains"};
    private static final String[] ACTS = {"born", "reinforced", "revised", "retired"};
    private static final String[] SHIFTS = {"added", "dropped", "changed"};

    private GraphDslDriver() {
    }

    /**
     * The method receives one committed step.
     * The feeds are the card and node pairs that step wrote.
     */
    public interface Land {
        /**
         * The method stores the step that just passed.
         *
         * @param feeds The feeds are card and node pairs.
         */
        void land(List<String[]> feeds);
    }

    /**
     * The method hears how many turns still sit after the ask that is about to start.
     * A count of zero is the last turn.
     * A null listener is left alone.
     */
    // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
    static abstract class Remain {
        /**
         * The method receives the turns that still sit after this ask.
         *
         * @param count The count is those later turns.
         */
        abstract void left(int count);
    }

    /**
     * The method fills an empty model from the turns.
     * A model that already holds an aim returns zero and does not ask.
     * Mood seeds do not count as that aim.
     * A model whose every intent is the map phrase is not a kept map. That model is cleared and asked.
     * A missing door, a missing model, or an empty turn list returns zero.
     * Each passing step is applied before the next ask.
     * A second fault leaves that step off the model.
     *
     * @param model The model receives a passing block.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     * @param land The land stores one passing step. A null land only fills the model.
     * @return The return value is the number of steps applied.
     * @throws Exception The exception is a door that does not send.
     */
    public static int importEmpty(GraphModel model, List<GraphTurn> turns, GraphDoor door, Land land)
            throws Exception {
        return importEmpty(model, turns, door, land, false);
    }

    /**
     * The method fills an empty model from the turns.
     * Fast on and fast off send the same situation. The door sends the preamble for the flag.
     * The door opens one session before the first cell. The flag stays for the whole walk.
     *
     * @param model The model receives a passing block.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     * @param land The land stores one passing step. A null land only fills the model.
     * @param fast The flag is true when the fast preamble is sent.
     * @return The return value is the number of steps applied.
     * @throws Exception The exception is a door that does not send.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    public static int importEmpty(GraphModel model, List<GraphTurn> turns, GraphDoor door, Land land,
            boolean fast) throws Exception {
        if (model == null || door == null || turns == null || turns.isEmpty()) {
            return 0;
        }
        if (phraseGraph(model)) {
            model.vacant();
        }
        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
        if (model.intentCount() > 0 && !model.moodOnly()) {
            return 0;
        }
        door.fast(fast);
        door.begin();
        List<List<GraphTurn>> plan = steps(turns);
        String opening = turns.size() == 1 ? "fresh" : "import";
        int applied = 0;
        for (int s = 0; s < plan.size(); s++) {
            List<GraphTurn> window = plan.get(s);
            String sent = fast
                    ? briefFast(model, turns, window, s + 1, plan.size(), opening)
                    : brief(model, turns, window, s + 1, plan.size(), opening);
            String reply = resolve(model, turns, window, opening, door, sent);
            if (reply == null) {
                continue;
            }
            List<String[]> feeds = new ArrayList<String[]>();
            apply(model, turns, window, reply, feeds);
            if (land != null) {
                land.land(feeds);
            }
            applied++;
        }
        return applied;
    }

    /**
     * The method walks a fresh graph, then each later turn.
     * An empty model births the first turn and folds each later turn.
     * Mood seeds do not count as a held aim.
     * A model that already holds an aim asks once for the newest turn.
     * That ask also carries each earlier turn the desk marked carried.
     * The import walk stays on {@link #importEmpty}.
     *
     * @param model The model receives a passing block.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     * @param land The land stores one passing step. A null land only fills the model.
     * @return The return value is the number of steps applied.
     * @throws Exception The exception is a door that does not send.
     */
    public static int grow(GraphModel model, List<GraphTurn> turns, GraphDoor door, Land land)
            throws Exception {
        return grow(model, turns, door, land, false);
    }

    /**
     * The method walks a fresh graph, then each later turn.
     * Fast on and fast off send the same situation. The door sends the preamble for the flag.
     * An empty model opens one session. A model that already holds an aim continues the session.
     * The flag stays for the whole walk.
     * Opening turn keeps one ask. The window lists each earlier carried turn, then the sealed turn.
     *
     * @param model The model receives a passing block.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     * @param land The land stores one passing step. A null land only fills the model.
     * @param fast The flag is true when the fast preamble is sent.
     * @return The return value is the number of steps applied.
     * @throws Exception The exception is a door that does not send.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    public static int grow(GraphModel model, List<GraphTurn> turns, GraphDoor door, Land land, boolean fast)
            throws Exception {
        return grow(model, turns, door, land, fast, null);
    }

    /**
     * The method walks a fresh graph, then each later turn.
     * Before each ask the listener hears how many turns still sit after that ask.
     * The last turn hears zero. A null listener is left alone.
     * A model that already holds an aim asks once and hears zero.
     *
     * @param model The model receives a passing block.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     * @param land The land stores one passing step. A null land only fills the model.
     * @param fast The flag is true when the fast preamble is sent.
     * @param remain The listener hears the turns still waiting. It may be null.
     * @return The return value is the number of steps applied.
     * @throws Exception The exception is a door that does not send.
     */
    // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
    static int grow(GraphModel model, List<GraphTurn> turns, GraphDoor door, Land land, boolean fast,
            Remain remain) throws Exception {
        if (model == null || door == null || turns == null || turns.isEmpty()) {
            return 0;
        }
        if (phraseGraph(model)) {
            model.vacant();
        }
        door.fast(fast);
        int applied = 0;
        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
        if (model.intentCount() == 0 || model.moodOnly()) {
            door.begin();
            for (int i = 0; i < turns.size(); i++) {
                GraphTurn turn = turns.get(i);
                if (turn == null) {
                    continue;
                }
                reportLeft(remain, turns, i);
                List<GraphTurn> window = new ArrayList<GraphTurn>();
                window.add(turn);
                String opening = applied == 0 ? "fresh" : "turn";
                // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
                // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
                if (moodOpen(model)) {
                    window = moodThrough(turns, i);
                } else if ("turn".equals(opening)) {
                    window = openingWindow(turns, turn);
                }
                List<GraphTurn> known = "fresh".equals(opening) ? window : turns;
                applied += askOne(model, known, window, opening, door, land, fast);
            }
            return applied;
        }
        GraphTurn newest = null;
        for (int i = turns.size() - 1; i >= 0; i--) {
            if (turns.get(i) != null) {
                newest = turns.get(i);
                break;
            }
        }
        if (newest == null) {
            return 0;
        }
        // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
        if (remain != null) {
            remain.left(0);
        }
        // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
        // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
        List<GraphTurn> window = moodOpen(model)
                ? moodThrough(turns, indexOfTurn(turns, newest))
                : openingWindow(turns, newest);
        return askOne(model, turns, window, "turn", door, land, fast);
    }

    /**
     * The method lists every turn through the one being asked.
     * A new mood intent is resolved against that span.
     * A turn that is not carried still sits in the span.
     *
     * @param turns The turns are the conversation, oldest first.
     * @param index The index is the turn being asked.
     * @return The return value is that span.
     */
    // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
    /**
     * The method reports a live mood aim that the conversation still has to relate.
     * An unborn aim is this case. A bare mood intent on a graph that already holds another aim is this case.
     * A quiet switch is not this case. A mood aim that already has meat, an edge, evidence, a carry, or a referent is not this case.
     *
     * @param model The model is the graph already accepted.
     * @return True when the ask hears every turn through the one being asked.
     */
    // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
    static boolean moodOpen(GraphModel model) {
        if (model == null) {
            return false;
        }
        if (model.moodNew()) {
            return true;
        }
        if (!model.moodLive()) {
            return false;
        }
        boolean bare = false;
        boolean other = false;
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (model.moodAim(id)) {
                if (model.bareAim(id)) {
                    bare = true;
                }
            } else if (!model.moodSpent(id)) {
                other = true;
            }
        }
        return bare && other;
    }

    /**
     * The method lists the turns this ask hears.
     * A reactivated mood aim hears every turn through the one being asked.
     * A carried mark does not drop an earlier turn in that case.
     * A mapping check keeps the carried window.
     *
     * @param model The model is the graph already accepted.
     * @param known The known list is the conversation, oldest first.
     * @param window The window is the step the caller built.
     * @param opening The opening is fresh, import, turn, or map.
     * @return The return value is the span the brief and the cite check use.
     */
    // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
    static List<GraphTurn> moodSpan(GraphModel model, List<GraphTurn> known, List<GraphTurn> window,
            String opening) {
        if (window == null) {
            return new ArrayList<GraphTurn>();
        }
        if ("map".equals(opening) || !moodOpen(model) || known == null || window.isEmpty()) {
            return window;
        }
        GraphTurn newest = window.get(window.size() - 1);
        int index = indexOfTurn(known, newest);
        if (index < 0 && newest != null) {
            for (int i = 0; i < known.size(); i++) {
                GraphTurn turn = known.get(i);
                if (turn != null && newest.label().equals(turn.label()) && newest.card().equals(turn.card())) {
                    index = i;
                }
            }
        }
        if (index < 0) {
            return window;
        }
        List<GraphTurn> span = moodThrough(known, index);
        if (span.isEmpty()) {
            return window;
        }
        return span;
    }

    static List<GraphTurn> moodThrough(List<GraphTurn> turns, int index) {
        List<GraphTurn> window = new ArrayList<GraphTurn>();
        if (turns == null || index < 0) {
            return window;
        }
        int end = Math.min(index, turns.size() - 1);
        for (int i = 0; i <= end; i++) {
            GraphTurn turn = turns.get(i);
            if (turn != null) {
                window.add(turn);
            }
        }
        return window;
    }

    private static int indexOfTurn(List<GraphTurn> turns, GraphTurn newest) {
        if (turns == null || newest == null) {
            return -1;
        }
        for (int i = 0; i < turns.size(); i++) {
            if (turns.get(i) == newest) {
                return i;
            }
        }
        return turns.size() - 1;
    }

    /**
     * The method tells the listener how many turns still sit after this index.
     * A null listener returns.
     * A null turn is not a remaining turn.
     *
     * @param remain The listener hears the count. It may be null.
     * @param turns The turns are the conversation, oldest first.
     * @param index The index is the turn about to be asked.
     */
    // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
    private static void reportLeft(Remain remain, List<GraphTurn> turns, int index) {
        if (remain == null || turns == null) {
            return;
        }
        int left = 0;
        for (int j = index + 1; j < turns.size(); j++) {
            if (turns.get(j) != null) {
                left++;
            }
        }
        remain.left(left);
    }

    /**
     * The method builds the window for opening turn.
     * Earlier turns stay in list order.
     * A carried turn is listed. A turn that is not carried is left out.
     * The sealed turn is last. A turn after that sealed turn stays out.
     * Opening fresh does not call this method.
     *
     * @param turns The turns are the conversation, oldest first.
     * @param newest The newest turn is the sealed turn.
     * @return The return value is the window for that ask.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    static List<GraphTurn> openingWindow(List<GraphTurn> turns, GraphTurn newest) {
        List<GraphTurn> window = new ArrayList<GraphTurn>();
        if (turns != null) {
            for (int i = 0; i < turns.size(); i++) {
                GraphTurn turn = turns.get(i);
                if (turn == null) {
                    continue;
                }
                if (turn == newest) {
                    break;
                }
                if (turn.carried()) {
                    window.add(turn);
                }
            }
        }
        if (newest != null) {
            window.add(newest);
        }
        return window;
    }

    /**
     * The method takes one passing reply for this step.
     * A passing message is that reply.
     * A message that fails yields the thought when that thought passes.
     * One repair follows when both fail. The repair hears the message, then the thought.
     * A second miss returns null. The caller leaves the model as it stands.
     *
     * @param model The model the fault reads.
     * @param known The known list maps a protocol label to a vault card.
     * @param window The window is this step.
     * @param opening The opening is fresh, import, or turn.
     * @param door The door sends one brief and keeps the thought from that ask.
     * @param sent The sent text is the brief.
     * @return The return value is the passing text, or null when the step misses.
     * @throws Exception The exception is a door that does not send.
     */
    // @aa-sdd L40 aetheris-plan-f-334.001.md FINESSE:f-334
    private static String resolve(GraphModel model, List<GraphTurn> known, List<GraphTurn> window,
            String opening, GraphDoor door, String sent) throws Exception {
        String reply = door.ask(sent);
        String problem = fault(model, known, window, opening, reply);
        if (problem == null) {
            return reply;
        }
        String taken = passingThought(model, known, window, opening, door);
        if (taken != null) {
            return taken;
        }
        reply = door.ask(repair(problem, sent));
        problem = fault(model, known, window, opening, reply);
        if (problem == null) {
            return reply;
        }
        return passingThought(model, known, window, opening, door);
    }

    /**
     * The method reads the thought that arrived with the last ask.
     * An empty thought returns null.
     * A thought that fails the fault returns null.
     *
     * @param model The model the fault reads.
     * @param known The known list maps a protocol label to a vault card.
     * @param window The window is this step.
     * @param opening The opening is fresh, import, or turn.
     * @param door The door kept the thought.
     * @return The return value is the thought when it passes, or null.
     */
    private static String passingThought(GraphModel model, List<GraphTurn> known, List<GraphTurn> window,
            String opening, GraphDoor door) {
        String thought = door.thought();
        if (thought == null || thought.length() == 0) {
            return null;
        }
        if (fault(model, known, window, opening, thought) == null) {
            return thought;
        }
        return null;
    }

    private static int askOne(GraphModel model, List<GraphTurn> known, List<GraphTurn> window,
            String opening, GraphDoor door, Land land, boolean fast) throws Exception {
        String sent = fast
                ? briefFast(model, known, window, 1, 1, opening)
                : brief(model, known, window, 1, 1, opening);
        String reply = resolve(model, known, window, opening, door, sent);
        if (reply == null) {
            return 0;
        }
        List<String[]> feeds = new ArrayList<String[]>();
        apply(model, known, window, reply, feeds);
        if (land != null) {
            land.land(feeds);
        }
        return 1;
    }

    /**
     * The method groups the next unread turns while their words fit in one step.
     * A turn longer than the step stands in its own group.
     *
     * @param turns The turns are oldest first.
     * @return The return value is the steps.
     */
    public static List<List<GraphTurn>> steps(List<GraphTurn> turns) {
        List<List<GraphTurn>> out = new ArrayList<List<GraphTurn>>();
        if (turns == null) {
            return out;
        }
        List<GraphTurn> step = new ArrayList<GraphTurn>();
        int chars = 0;
        for (int i = 0; i < turns.size(); i++) {
            GraphTurn turn = turns.get(i);
            int size = turn == null || turn.words() == null ? 0 : turn.words().length();
            if (!step.isEmpty() && chars + size > STEP_CHARS) {
                out.add(step);
                step = new ArrayList<GraphTurn>();
                chars = 0;
            }
            if (turn != null) {
                step.add(turn);
                chars += size;
            }
        }
        if (!step.isEmpty()) {
            out.add(step);
        }
        return out;
    }

    /**
     * The method writes already-read when an earlier turn sits outside this window.
     * Opening turn omits the group. An empty group is omitted.
     *
     * @param sb The brief receives the group.
     * @param all The all list is the whole conversation.
     * @param window The window is this step.
     * @param opening The opening is fresh, import, or turn.
     */
    // @aa-sdd L40 aetheris-plan-f-347.001.md FINESSE:f-347
    private static void appendAlreadyRead(StringBuilder sb, List<GraphTurn> all, List<GraphTurn> window,
            String opening) {
        if ("turn".equals(opening) || "map".equals(opening) || all == null || window == null
                || window.isEmpty()) {
            return;
        }
        StringBuilder lines = new StringBuilder();
        for (int i = 0; i < all.size(); i++) {
            GraphTurn turn = all.get(i);
            if (turn == null || inWindow(window, turn)) {
                continue;
            }
            if (indexOf(all, turn) >= indexOf(all, window.get(0))) {
                continue;
            }
            lines.append("- ").append(turn.label()).append('\n');
        }
        if (lines.length() == 0) {
            return;
        }
        sb.append("already-read:\n");
        sb.append(lines);
    }

    /**
     * The method builds one intent ask.
     * The grammar stays in the preamble. This ask names the cell and the graph.
     * The aim list names each live aim and leaves the meat words off the wire.
     *
     * @param model The model is the graph already accepted.
     * @param all The all list is the whole conversation.
     * @param window The window is this step.
     * @param step The step is one-based.
     * @param count The count is the number of steps.
     * @param opening The opening is fresh, import, or turn.
     * @return The return value is the brief.
     */
    // @aa-sdd L40 aetheris-plan-f-347.001.md FINESSE:f-347
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    public static String brief(GraphModel model, List<GraphTurn> all, List<GraphTurn> window,
            int step, int count, String opening) {
        StringBuilder sb = new StringBuilder();
        sb.append("intent-ask: 1\n");
        sb.append("opening: ").append(opening).append('\n');
        if ("import".equals(opening)) {
            sb.append("step: ").append(step).append(" of ").append(count).append('\n');
        }
        // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
        List<GraphTurn> span = moodSpan(model, all, window, opening);
        GraphTurn newest = span.get(span.size() - 1);
        sb.append("turn: ").append(newest.label()).append('\n');
        sb.append("window:\n");
        for (int i = 0; i < span.size(); i++) {
            GraphTurn turn = span.get(i);
            sb.append("- ").append(turn.label()).append(' ').append(turn.words()).append('\n');
        }
        appendAlreadyRead(sb, all, window, opening);
        sb.append("graph:\n");
        boolean named = false;
        if (model != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (model.quiet(id)) {
                    continue;
                }
                sb.append("- ").append(bracket(id)).append(' ').append(markOf(model, id)).append('\n');
                named = true;
            }
        }
        if (!named) {
            sb.append("- none\n");
        }
        sb.append("quiet:\n");
        boolean quiet = false;
        if (model != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (model.quiet(id)) {
                    sb.append("- ").append(id).append('\n');
                    quiet = true;
                }
            }
        }
        if (!quiet) {
            sb.append("- none\n");
        }
        sb.append("constraint:\n");
        boolean held = false;
        if (model != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (model.pinned(id)) {
                    sb.append("- pin ").append(id).append('\n');
                    held = true;
                }
                if (model.excluded(id)) {
                    sb.append("- exclude ").append(id).append('\n');
                    held = true;
                }
                if (model.rejected(id)) {
                    sb.append("- reject ").append(id).append('\n');
                    held = true;
                }
            }
        }
        if (!held) {
            sb.append("- none\n");
        }
        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
        if (model != null && model.moodLive()) {
            sb.append("mood:\n");
            List<String> mood = model.moodAimIds();
            for (int i = 0; i < mood.size(); i++) {
                sb.append("- ").append(bracket(mood.get(i))).append('\n');
            }
            sb.append(MoodDesk.OPENER).append('\n');
            sb.append(oneLine(model.moodLine())).append('\n');
            sb.append(MoodDesk.CLOSER).append('\n');
            // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
            if (model.moodNew()) {
                sb.append("An aim that is not on the graph yet is a new intent node. ");
                sb.append("Insert each new aim through this ask. ");
                sb.append("Resolve each new aim against the turns up to this point. ");
                sb.append("Do not write a mood group in the reply.\n");
            } else if (moodOpen(model)) {
                // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
                sb.append("Resolve each mood aim against the turns up to this point. ");
                sb.append("Do not retire them. Do not drop them. ");
                sb.append("Do not write a mood group in the reply.\n");
            } else {
                sb.append("These aims are already intents. Do not retire them. Do not drop them. ");
                sb.append("Relate another aim when the cell sits with that mood. ");
                sb.append("Do not write a mood group in the reply.\n");
            }
        }
        if ("map".equals(opening)) {
            sb.append("This is an intent mapping check. The graph stays. Do not reload it. ");
            sb.append("Re-read how the aims sit across this window against the mood. ");
            sb.append("A relation may change. Omit a birth you are not sure of.\n");
        }
        return sb.toString();
    }

    /**
     * The method keeps the turns that still sit in the context window.
     * A turn that is not carried stays out.
     * The order stays the conversation order.
     *
     * @param turns The turns are the conversation, oldest first.
     * @return The return value is that window. It may be empty.
     */
    public static List<GraphTurn> mapWindow(List<GraphTurn> turns) {
        List<GraphTurn> window = new ArrayList<GraphTurn>();
        if (turns == null) {
            return window;
        }
        for (int i = 0; i < turns.size(); i++) {
            GraphTurn turn = turns.get(i);
            if (turn != null && turn.carried()) {
                window.add(turn);
            }
        }
        return window;
    }

    /**
     * The method reports whether a mood token change asks for a mapping check.
     * The first seat records the words and does not ask.
     * A later change asks only while the mood is live.
     * A quiet switch does not ask.
     *
     * @param seen True after the first seat.
     * @param prior The prior list is the last seated mood words.
     * @param next The next list is the mood words now.
     * @param live True when the switch is on and the line named a word.
     * @return True when this change asks for one mapping check.
     */
    public static boolean moodMapAsk(boolean seen, List<String> prior, List<String> next, boolean live) {
        if (!seen) {
            return false;
        }
        return live && !sameAims(prior, next);
    }

    /**
     * The method asks once for intent mappings on the current window.
     * The call does not open a new session.
     * The call does not clear the model.
     * An empty carried window does not ask.
     * A passing reply may change a relation.
     *
     * @param model The model is the graph already accepted.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     * @param land The land stores one passing step. A null land only fills the model.
     * @param fast The flag is true when the fast preamble is the session in use.
     * @return The return value is 1 when a reply is applied, or 0.
     * @throws Exception The exception is a door that does not send.
     */
    public static int mapCheck(GraphModel model, List<GraphTurn> turns, GraphDoor door, Land land,
            boolean fast) throws Exception {
        List<GraphTurn> window = mapWindow(turns);
        if (model == null || door == null || window.isEmpty()) {
            return 0;
        }
        return askOne(model, window, window, "map", door, land, fast);
    }

    private static boolean sameAims(List<String> prior, List<String> next) {
        int left = prior == null ? 0 : prior.size();
        int right = next == null ? 0 : next.size();
        if (left != right) {
            return false;
        }
        for (int i = 0; i < left; i++) {
            String one = prior.get(i);
            String two = next.get(i);
            if (one == null || two == null || !one.equalsIgnoreCase(two)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The method builds the same ask as {@link #brief}.
     * The grammar stays in the preamble. Fast on and fast off send this situation.
     *
     * @param model The model is the graph already accepted.
     * @param all The all list is the whole conversation.
     * @param window The window is this step.
     * @param step The step is one-based.
     * @param count The count is the number of steps.
     * @param opening The opening is fresh, import, or turn.
     * @return The return value is the ask.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-347.001.md FINESSE:f-347
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    public static String briefFast(GraphModel model, List<GraphTurn> all, List<GraphTurn> window,
            int step, int count, String opening) {
        return brief(model, all, window, step, count, opening);
    }

    /**
     * The method builds the one repair.
     * The original ask follows the fault. The first reply's talk does not.
     *
     * @param problem The problem is the fault name.
     * @param brief The brief is the ask that faulted.
     * @return The return value is the repair brief.
     */
    public static String repair(String problem, String brief) {
        String rule = ruleFor(problem);
        String ask = brief == null ? "" : brief;
        return "intent-repair: 1\nfault: " + problem + "\nrule: " + rule + "\n" + ask;
    }

    /**
     * The method checks one reply.
     * A null return is a passing block.
     *
     * @param model The model is the graph already accepted.
     * @param known The known list is every turn in the conversation.
     * @param window The window is this step.
     * @param opening The opening is fresh, import, or turn.
     * @param reply The reply is the model text.
     * @return The return value is the fault, or null when the block passes.
     */
    public static String fault(GraphModel model, List<GraphTurn> known, List<GraphTurn> window,
            String opening, String reply) {
        Pass pass = read(reply);
        if (pass == null) {
            return "missing block";
        }
        if (pass.color) {
            return "color";
        }
        if (!pass.sawAct) {
            return "missing act";
        }
        if (!pass.sawShift) {
            return "missing shift";
        }
        if (pass.badLine) {
            return "line";
        }
        if (forbiddenAim(pass)) {
            return "name";
        }
        if (pass.badShift) {
            return "shift";
        }
        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
        if (moodHeld(model, pass)) {
            return "mood held";
        }
        if ("fresh".equals(opening)) {
            if (hasShift(pass, "dropped") || hasWordDrop(pass)) {
                return "dropped on fresh";
            }
            if (hasShift(pass, "changed")) {
                return "changed on fresh";
            }
        }
        String paired = pairs(model, pass);
        if (paired != null) {
            return paired;
        }
        // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
        String cited = cites(pass, known, moodSpan(model, known, window, opening));
        if (cited != null) {
            return cited;
        }
        return echo(model, pass);
    }

    /**
     * The method applies a passing block.
     * A cell line does not create an intent.
     * A glue word on a meat line is dropped.
     * A meat word already tethered to another aim links those aims.
     * There is no cap on the meat lines one aim holds.
     *
     * @param model The model receives the block.
     * @param known The known list maps a protocol label to a vault card.
     * @param window The window is this step.
     * @param reply The reply is the passing text.
     * @param feeds The feeds receive card and node pairs.
     */
    public static void apply(GraphModel model, List<GraphTurn> known, List<GraphTurn> window,
            String reply, List<String[]> feeds) {
        Pass pass = read(reply);
        if (pass == null || model == null) {
            return;
        }
        for (int i = 0; i < pass.acts.size(); i++) {
            String[] act = pass.acts.get(i);
            if (!"born".equals(act[1])) {
                continue;
            }
            if (act[0].length() > 64 || model.hasIntent(act[0]) || forbidden(act[0])) {
                continue;
            }
            if (alreadyHeld(model, pass, act[0])) {
                continue;
            }
            // A name that is already meat stays meat.
            // @aa-sdd L40 aetheris-plan-f-374.001.md FINESSE:f-374
            if (model.node(act[0])) {
                continue;
            }
            model.addIntent(act[0]);
            String mark = act[2];
            if (!"stated".equals(mark)) {
                model.setMark(act[0], "inferred");
            }
        }
        for (int i = 0; i < pass.acts.size(); i++) {
            String[] act = pass.acts.get(i);
            if (!model.hasIntent(act[0])) {
                continue;
            }
            if ("revised".equals(act[1]) && ("stated".equals(act[2]) || "inferred".equals(act[2]))) {
                model.setMark(act[0], act[2]);
            }
            if ("retired".equals(act[1])) {
                model.setQuiet(act[0], true);
            }
        }
        for (int i = 0; i < pass.referents.size(); i++) {
            String[] row = pass.referents.get(i);
            String intent = model.tether(row[1]);
            if (intent == null) {
                continue;
            }
            String ref = model.referentOf(row[1]);
            if (ref == null) {
                ref = referentId(intent, row[1]);
                model.referent(ref, intent, row[1]);
            }
            model.referent(ref, intent, row[0]);
        }
        for (int i = 0; i < pass.meats.size(); i++) {
            String[] row = pass.meats.get(i);
            if (glue(row[0]) || row[1].length() > 64 || !model.hasIntent(row[1])) {
                continue;
            }
            String prior = model.tether(row[0]);
            if (prior != null && !prior.equals(row[1])) {
                model.linkWord(row[0], prior, row[1]);
            }
            String ref = model.referentOf(row[0]);
            if (ref == null) {
                ref = referentId(row[1], row[0]);
            }
            model.referent(ref, row[1], row[0]);
        }
        for (int i = 0; i < pass.mentions.size(); i++) {
            String[] row = pass.mentions.get(i);
            String intent = model.tether(row[1]);
            if (intent != null) {
                model.takeWords(intent, row[1] + " " + row[0]);
            }
        }
        for (int i = 0; i < pass.relations.size(); i++) {
            String[] row = pass.relations.get(i);
            String[] targets = new String[row.length - 2];
            for (int t = 2; t < row.length; t++) {
                targets[t - 2] = row[t];
            }
            model.relate(row[1], row[0], targets);
        }
        String card = window == null || window.isEmpty() ? "" : window.get(window.size() - 1).card();
        for (int i = 0; i < pass.evidence.size(); i++) {
            String[] row = pass.evidence.get(i);
            String cited = row.length > 2 ? cardOf(known, row[2]) : card;
            if (cited == null || cited.length() == 0) {
                cited = card;
            }
            if (model.hasIntent(row[0])) {
                model.evidence(row[0], cited, row[1]);
            }
        }
        for (int i = 0; i < pass.quiet.size(); i++) {
            model.setQuiet(pass.quiet.get(i), true);
        }
        for (int i = 0; i < pass.wordDrops.size(); i++) {
            String[] row = pass.wordDrops.get(i);
            detach(model, row[1], row[0]);
        }
        for (int i = 0; i < pass.cells.size(); i++) {
            String[] row = pass.cells.get(i);
            String id = cardOf(known, row[0]);
            if (id != null && model.hasIntent(row[1])) {
                model.carry(row[1], id);
                if (feeds != null) {
                    feeds.add(new String[] {id, row[1]});
                }
            }
        }
        model.settleMoodNew();
    }

    private static boolean alreadyHeld(GraphModel model, Pass pass, String intent) {
        boolean any = false;
        for (int i = 0; i < pass.meats.size(); i++) {
            String[] row = pass.meats.get(i);
            if (!intent.equals(row[1]) || glue(row[0])) {
                continue;
            }
            any = true;
            if (model.referentOf(row[0]) == null) {
                return false;
            }
        }
        return any;
    }

    private static void detach(GraphModel model, String intent, String word) {
        if (!model.hasIntent(intent)) {
            return;
        }
        List<String> words = model.meatWords(intent);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.size(); i++) {
            if (words.get(i).equals(word)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(words.get(i));
        }
        model.update(intent, sb.toString());
    }

    private static String referentId(String intent, String word) {
        String key = intent + "\n" + word;
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private static String echo(GraphModel model, Pass pass) {
        if (model == null) {
            return null;
        }
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (model.pinned(id) && !kept(pass, "pin", id)) {
                return "missing echo";
            }
            if (model.excluded(id) && !kept(pass, "exclude", id)) {
                // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
                if (!model.moodAim(id) && !model.moodSpent(id)) {
                    return "missing echo";
                }
            }
            if (model.rejected(id) && !kept(pass, "reject", id)) {
                return "missing echo";
            }
            if (model.pinned(id) && hasIntentShift(pass, id, "dropped")) {
                return "pinned drop";
            }
        }
        return null;
    }

    private static boolean kept(Pass pass, String act, String id) {
        for (int i = 0; i < pass.kept.size(); i++) {
            String[] row = pass.kept.get(i);
            if (act.equals(row[0]) && id.equals(row[1])) {
                return true;
            }
        }
        return false;
    }

    private static String cites(Pass pass, List<GraphTurn> known, List<GraphTurn> window) {
        for (int i = 0; i < pass.cells.size(); i++) {
            if (cardOf(known, pass.cells.get(i)[0]) == null) {
                return "unknown card";
            }
        }
        for (int i = 0; i < pass.evidence.size(); i++) {
            String[] row = pass.evidence.get(i);
            if (row.length > 2 && cardOf(known, row[2]) == null) {
                return "unknown card";
            }
        }
        for (int i = 0; i < pass.acts.size(); i++) {
            String[] act = pass.acts.get(i);
            if (!"born".equals(act[1])) {
                continue;
            }
            if (!citesWindow(pass, act[0], window)) {
                return "birth card";
            }
        }
        return null;
    }

    private static boolean citesWindow(Pass pass, String intent, List<GraphTurn> window) {
        if (window == null || window.isEmpty()) {
            return false;
        }
        for (int i = 0; i < pass.cells.size(); i++) {
            String[] row = pass.cells.get(i);
            if (intent.equals(row[1]) && inLabels(window, row[0])) {
                return true;
            }
        }
        for (int i = 0; i < pass.evidence.size(); i++) {
            String[] row = pass.evidence.get(i);
            if (!intent.equals(row[0])) {
                continue;
            }
            if (row.length <= 2 || inLabels(window, row[2])) {
                return true;
            }
        }
        return false;
    }

    private static boolean inLabels(List<GraphTurn> window, String token) {
        for (int i = 0; i < window.size(); i++) {
            GraphTurn turn = window.get(i);
            if (turn.label().equals(token) || turn.card().equals(token)) {
                return true;
            }
        }
        return false;
    }

    private static String cardOf(List<GraphTurn> known, String token) {
        if (known == null || token == null) {
            return null;
        }
        for (int i = 0; i < known.size(); i++) {
            GraphTurn turn = known.get(i);
            if (turn != null && (token.equals(turn.label()) || token.equals(turn.card()))) {
                return turn.card();
            }
        }
        return null;
    }

    private static String pairs(GraphModel model, Pass pass) {
        for (int i = 0; i < pass.acts.size(); i++) {
            String[] act = pass.acts.get(i);
            if (act[0].length() > 64) {
                return "length";
            }
            if ("reinforced".equals(act[1]) && (model == null || !model.hasIntent(act[0]))) {
                return "reinforced";
            }
            if ("reinforced".equals(act[1]) && hasIntentShift(pass, act[0], "added")) {
                return "reinforced";
            }
            if ("reinforced".equals(act[1]) && hasIntentShift(pass, act[0], "dropped")) {
                return "reinforced";
            }
            if ("reinforced".equals(act[1]) && hasIntentShift(pass, act[0], "changed")) {
                return "reinforced";
            }
        }
        for (int i = 0; i < pass.shifts.size(); i++) {
            String[] shift = pass.shifts.get(i);
            if (!"intent".equals(shift[0])) {
                continue;
            }
            if (shift[1].length() > 64) {
                return "length";
            }
            if ("added".equals(shift[2]) && !hasAct(pass, shift[1], "born")) {
                return "added";
            }
            if ("changed".equals(shift[2]) && !hasAct(pass, shift[1], "revised")) {
                return "changed";
            }
            if ("dropped".equals(shift[2]) && !hasAct(pass, shift[1], "retired")) {
                return "dropped";
            }
            if ("dropped".equals(shift[2]) && model != null && !model.hasIntent(shift[1]) && !hasAct(pass, shift[1], "born")) {
                return "dropped unknown";
            }
            if ("dropped".equals(shift[2]) && (model == null || !model.hasIntent(shift[1]))) {
                return "dropped unknown";
            }
        }
        return null;
    }

    private static boolean hasAct(Pass pass, String intent, String act) {
        for (int i = 0; i < pass.acts.size(); i++) {
            String[] row = pass.acts.get(i);
            if (intent.equals(row[0]) && act.equals(row[1])) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasIntentShift(Pass pass, String intent, String kind) {
        for (int i = 0; i < pass.shifts.size(); i++) {
            String[] row = pass.shifts.get(i);
            if ("intent".equals(row[0]) && intent.equals(row[1]) && kind.equals(row[2])) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasShift(Pass pass, String kind) {
        for (int i = 0; i < pass.shifts.size(); i++) {
            if (kind.equals(pass.shifts.get(i)[2]) && "intent".equals(pass.shifts.get(i)[0])) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasWordDrop(Pass pass) {
        return !pass.wordDrops.isEmpty();
    }

    /**
     * The method reports a reply that retires or drops a live mood intent.
     * A quiet switch does not hold those words.
     *
     * @param model The model is the graph already accepted.
     * @param pass The pass is the parsed reply.
     * @return True when a live mood intent is retired or dropped.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    private static boolean moodHeld(GraphModel model, Pass pass) {
        if (model == null || !model.moodLive()) {
            return false;
        }
        for (int i = 0; i < pass.acts.size(); i++) {
            String[] act = pass.acts.get(i);
            if ("retired".equals(act[1]) && model.moodAim(act[0])) {
                return true;
            }
        }
        for (int i = 0; i < pass.shifts.size(); i++) {
            String[] shift = pass.shifts.get(i);
            if ("intent".equals(shift[0]) && "dropped".equals(shift[2]) && model.moodAim(shift[1])) {
                return true;
            }
        }
        return false;
    }

    private static Pass read(String reply) {
        if (reply == null) {
            return null;
        }
        String[] lines = reply.split("\n", -1);
        int start = -1;
        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.startsWith("intent-pass:")) {
                start = i;
                break;
            }
        }
        if (start < 0) {
            return null;
        }
        Pass pass = new Pass();
        String group = "";
        for (int i = start; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.startsWith("```")) {
                continue;
            }
            if (trimmed.length() == 0) {
                break;
            }
            if (trimmed.startsWith("- ")) {
                if (!takeList(pass, group, trimmed.substring(2).trim())) {
                    if ("shift".equals(group)) {
                        pass.badShift = true;
                    } else {
                        pass.badLine = true;
                    }
                }
                continue;
            }
            int colon = trimmed.indexOf(':');
            if (colon < 1) {
                break;
            }
            String key = trimmed.substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String value = trimmed.substring(colon + 1).trim();
            if (!known(key)) {
                break;
            }
            if ("color".equals(key)) {
                pass.color = true;
                break;
            }
            if ("intent-pass".equals(key)) {
                pass.sawPass = "1".equals(value);
                if (!pass.sawPass) {
                    return null;
                }
                group = "";
                continue;
            }
            if ("none".equalsIgnoreCase(value)) {
                if ("act".equals(key)) {
                    pass.sawAct = true;
                    pass.actNone = true;
                }
                if ("shift".equals(key)) {
                    pass.sawShift = true;
                    pass.shiftNone = true;
                }
                group = "";
                continue;
            }
            if ("act".equals(key)) {
                pass.sawAct = true;
            }
            if ("shift".equals(key)) {
                pass.sawShift = true;
            }
            group = key;
        }
        if (!pass.sawPass) {
            return null;
        }
        return pass;
    }

    private static boolean takeList(Pass pass, String group, String line) {
        if ("none".equalsIgnoreCase(line)) {
            return true;
        }
        String[] parts = split(line);
        if ("act".equals(group)) {
            int verb = verbAt(parts, ACTS);
            if (verb <= 0 || verb + 1 < parts.length - 1) {
                return false;
            }
            String aim = joinRange(parts, 0, verb);
            if (!aimOk(aim)) {
                return false;
            }
            String mark = verb + 1 < parts.length ? parts[verb + 1].toLowerCase(Locale.ROOT) : "";
            pass.acts.add(new String[] {aim, parts[verb].toLowerCase(Locale.ROOT), mark});
            return true;
        }
        if ("shift".equals(group)) {
            int drop = verbAt(parts, new String[] {"dropped"});
            if (drop > 0 && drop + 3 < parts.length && "word".equalsIgnoreCase(parts[drop + 1])
                    && "on".equalsIgnoreCase(parts[drop + 2])) {
                String from = joinRange(parts, 0, drop);
                String on = joinRange(parts, drop + 3, parts.length);
                if (!aimOk(from) || !aimOk(on)) {
                    return false;
                }
                pass.wordDrops.add(new String[] {from, on});
                pass.sawShift = true;
                return true;
            }
            int verb = verbAt(parts, SHIFTS);
            if (verb <= 0 || verb != parts.length - 1) {
                return false;
            }
            String aim = joinRange(parts, 0, verb);
            if (!aimOk(aim)) {
                return false;
            }
            pass.shifts.add(new String[] {"intent", aim, parts[verb].toLowerCase(Locale.ROOT)});
            return true;
        }
        if ("meat".equals(group) && parts.length >= 3 && "on".equalsIgnoreCase(parts[1])) {
            if (parts[0].indexOf(' ') >= 0) {
                return false;
            }
            String aim = joinRange(parts, 2, parts.length);
            if (!aimOk(aim)) {
                return false;
            }
            pass.meats.add(new String[] {parts[0], aim});
            return true;
        }
        if ("cell".equals(group) && parts.length >= 2) {
            String aim = joinRange(parts, 1, parts.length);
            if (!aimOk(aim)) {
                return false;
            }
            pass.cells.add(new String[] {parts[0], aim});
            return true;
        }
        if ("evidence".equals(group)) {
            int sees = verbAt(parts, new String[] {"sees"});
            if (sees > 0 && sees + 1 < parts.length) {
                String aim = joinRange(parts, 0, sees);
                if (!aimOk(aim)) {
                    return false;
                }
                int rest = parts.length - (sees + 1);
                if (rest == 1) {
                    if (parts[sees + 1].indexOf(' ') >= 0) {
                        return false;
                    }
                    pass.evidence.add(new String[] {aim, parts[sees + 1]});
                    return true;
                }
                if (rest == 2 && parts[sees + 1].indexOf(' ') < 0) {
                    pass.evidence.add(new String[] {aim, parts[sees + 1], parts[sees + 2]});
                    return true;
                }
                return false;
            }
            if (parts.length == 2) {
                if (!aimOk(parts[0])) {
                    return false;
                }
                pass.evidence.add(new String[] {parts[0], parts[1]});
                return true;
            }
            return false;
        }
        if ("relation".equals(group)) {
            String[] row = relation(parts);
            if (row == null) {
                return false;
            }
            pass.relations.add(row);
            return true;
        }
        if ("referent".equals(group)) {
            int same = verbAt(parts, new String[] {"same"});
            if (same <= 0 || same + 1 >= parts.length) {
                return false;
            }
            String left = joinRange(parts, 0, same);
            String right = joinRange(parts, same + 1, parts.length);
            if (!aimOk(left) || !aimOk(right)) {
                return false;
            }
            pass.referents.add(new String[] {left, right});
            return true;
        }
        if ("mention".equals(group) && parts.length == 3 && "sees".equalsIgnoreCase(parts[1])) {
            pass.mentions.add(new String[] {parts[0], parts[2]});
            return true;
        }
        if ("constraint-kept".equals(group) && parts.length >= 2) {
            String aim = joinRange(parts, 1, parts.length);
            if (!aimOk(aim)) {
                return false;
            }
            pass.kept.add(new String[] {parts[0].toLowerCase(Locale.ROOT), aim});
            return true;
        }
        if ("quiet".equals(group) && parts.length >= 1) {
            String aim = joinRange(parts, 0, parts.length);
            if (!aimOk(aim)) {
                return false;
            }
            pass.quiet.add(aim);
            return true;
        }
        return false;
    }

    private static String[] relation(String[] parts) {
        if (parts == null || parts.length < 3) {
            return null;
        }
        int at = -1;
        int width = 1;
        String name = null;
        for (int i = 1; i < parts.length - 1; i++) {
            if ("pulls".equalsIgnoreCase(parts[i]) && i + 1 < parts.length - 1
                    && "against".equalsIgnoreCase(parts[i + 1])) {
                at = i;
                width = 2;
                name = "pulls against";
                break;
            }
            if (word(new String[] {"supports", "refines", "contains"}, parts[i]) && i < parts.length - 1) {
                at = i;
                width = 1;
                name = parts[i].toLowerCase(Locale.ROOT);
                break;
            }
        }
        if (at <= 0 || name == null || at + width >= parts.length) {
            return null;
        }
        String from = joinRange(parts, 0, at);
        if (!aimOk(from)) {
            return null;
        }
        int targets = parts.length - (at + width);
        String[] row = new String[targets + 2];
        row[0] = from;
        row[1] = name;
        for (int t = 0; t < targets; t++) {
            String aim = parts[at + width + t];
            if (!aimOk(aim)) {
                return null;
            }
            row[t + 2] = aim;
        }
        return row;
    }

    private static String join(String[] parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    private static String[] split(String line) {
        List<String> out = new ArrayList<String>();
        if (line == null) {
            return new String[0];
        }
        int i = 0;
        int n = line.length();
        while (i < n) {
            char c = line.charAt(i);
            if (c == ' ' || c == '\t') {
                i++;
                continue;
            }
            if (c == '[') {
                int close = line.indexOf(']', i + 1);
                if (close < 0) {
                    out.add(line.substring(i).trim());
                    break;
                }
                out.add(collapse(line.substring(i + 1, close)));
                i = close + 1;
                continue;
            }
            int j = i;
            while (j < n && line.charAt(j) != ' ' && line.charAt(j) != '\t') {
                j++;
            }
            out.add(line.substring(i, j));
            i = j;
        }
        return out.toArray(new String[out.size()]);
    }

    private static String oneLine(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        boolean gap = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                gap = sb.length() > 0;
                continue;
            }
            if (gap) {
                sb.append(' ');
                gap = false;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String collapse(String text) {
        StringBuilder sb = new StringBuilder();
        boolean gap = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t') {
                gap = sb.length() > 0;
                continue;
            }
            if (gap) {
                sb.append(' ');
                gap = false;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String joinRange(String[] parts, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to && i < parts.length; i++) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    private static String bracket(String id) {
        if (id != null && id.indexOf(' ') >= 0) {
            return "[" + id + "]";
        }
        return id;
    }

    private static boolean aimOk(String aim) {
        if (aim == null) {
            return false;
        }
        String text = aim.trim();
        if (text.length() == 0 || text.indexOf('[') >= 0 || text.indexOf(']') >= 0) {
            return false;
        }
        int words = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == ' ') {
                words++;
                if (words > 3) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int verbAt(String[] parts, String[] verbs) {
        if (parts == null) {
            return -1;
        }
        for (int i = 0; i < parts.length; i++) {
            if (word(verbs, parts[i])) {
                return i;
            }
        }
        return -1;
    }

    private static boolean known(String key) {
        return "intent-pass".equals(key) || "turn".equals(key) || "mention".equals(key)
                || "referent".equals(key) || "meat".equals(key) || "relation".equals(key)
                || "evidence".equals(key) || "constraint-kept".equals(key) || "quiet".equals(key)
                || "cell".equals(key) || "act".equals(key) || "shift".equals(key);
    }

    private static boolean word(String[] words, String token) {
        if (token == null) {
            return false;
        }
        String lower = token.toLowerCase(Locale.ROOT);
        for (int i = 0; i < words.length; i++) {
            if (words[i].equals(lower)) {
                return true;
            }
        }
        return false;
    }

    private static boolean glue(String word) {
        return word(GLUE, word);
    }

    private static String markOf(GraphModel model, String id) {
        String mark = model.mark(id);
        if ("inferred".equals(mark)) {
            return "inferred";
        }
        return "stated";
    }

    private static boolean inWindow(List<GraphTurn> window, GraphTurn turn) {
        for (int i = 0; i < window.size(); i++) {
            if (window.get(i) == turn) {
                return true;
            }
        }
        return false;
    }

    private static int indexOf(List<GraphTurn> turns, GraphTurn turn) {
        for (int i = 0; i < turns.size(); i++) {
            if (turns.get(i) == turn) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The method reports a graph that holds only the map phrase.
     * A real aim keeps the graph. An empty graph is not this case.
     * A mood seed does not keep the graph and does not count as the phrase.
     *
     * @param model The model is the graph already restored.
     * @return The return value is true when every intent is forbidden.
     */
    public static boolean phraseGraph(GraphModel model) {
        if (model == null || model.intentCount() == 0) {
            return false;
        }
        List<String> ids = model.intentIds();
        boolean phrase = false;
        for (int i = 0; i < ids.size(); i++) {
            // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
            if (model.moodAim(ids.get(i)) || model.moodSpent(ids.get(i))) {
                continue;
            }
            if (!forbidden(ids.get(i))) {
                return false;
            }
            phrase = true;
        }
        return phrase;
    }

    private static boolean forbiddenAim(Pass pass) {
        for (int i = 0; i < pass.acts.size(); i++) {
            if (forbidden(pass.acts.get(i)[0])) {
                return true;
            }
        }
        for (int i = 0; i < pass.shifts.size(); i++) {
            String[] shift = pass.shifts.get(i);
            if (shift.length > 1 && forbidden(shift[1])) {
                return true;
            }
        }
        for (int i = 0; i < pass.meats.size(); i++) {
            String[] meat = pass.meats.get(i);
            if (meat.length > 1 && forbidden(meat[1])) {
                return true;
            }
        }
        for (int i = 0; i < pass.cells.size(); i++) {
            String[] cell = pass.cells.get(i);
            if (cell.length > 1 && forbidden(cell[1])) {
                return true;
            }
        }
        for (int i = 0; i < pass.evidence.size(); i++) {
            if (forbidden(pass.evidence.get(i)[0])) {
                return true;
            }
        }
        return false;
    }

    private static boolean forbidden(String id) {
        String name = flat(id);
        return "conversation map".equals(name)
                || "intent pass".equals(name)
                || "intent ask".equals(name)
                || "intent repair".equals(name);
    }

    private static String flat(String id) {
        if (id == null) {
            return "";
        }
        String lower = id.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        boolean gap = false;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c == '-' || c == ' ') {
                gap = sb.length() > 0;
                continue;
            }
            if (gap) {
                sb.append(' ');
                gap = false;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String ruleFor(String problem) {
        if ("missing act".equals(problem)) {
            return "name one act line or the line act none";
        }
        if ("missing shift".equals(problem)) {
            return "name one shift line or the line shift none";
        }
        if ("color".equals(problem)) {
            return "a color line is a fault";
        }
        if ("dropped on fresh".equals(problem)) {
            return "a fresh canvas has no dropped line";
        }
        if ("changed on fresh".equals(problem)) {
            return "a fresh canvas has no changed line";
        }
        if ("pinned drop".equals(problem)) {
            return "a pinned intent stays on the graph";
        }
        if ("unknown card".equals(problem)) {
            return "name a card the conversation already holds";
        }
        if ("birth card".equals(problem)) {
            return "a birth cites a card inside the window";
        }
        if ("missing echo".equals(problem)) {
            return "echo every stored user act";
        }
        if ("length".equals(problem)) {
            return "a name stays within 64 characters";
        }
        if ("line".equals(problem)) {
            return "a meat line is one word, the word on, and one aim. An aim is at most three words. Two or three words sit in brackets";
        }
        if ("reinforced".equals(problem)) {
            return "a new intent is born and added. Reinforced names an intent the graph already holds";
        }
        if ("name".equals(problem)) {
            return "an aim is one to three words the window holds. conversation-map is not an aim. name each distinct aim";
        }
        if ("dropped unknown".equals(problem)) {
            return "a node the walk has not accepted cannot be dropped";
        }
        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
        if ("mood held".equals(problem)) {
            return "a mood intent stays. do not retire it. do not drop it. relate another aim when the cell sits with that mood";
        }
        return "pair each act with its shift";
    }

    private static final class Pass {
        private boolean sawPass;
        private boolean sawAct;
        private boolean actNone;
        private boolean sawShift;
        private boolean shiftNone;
        private boolean badShift;
        private boolean badLine;
        private boolean color;
        private final List<String[]> acts = new ArrayList<String[]>();
        private final List<String[]> shifts = new ArrayList<String[]>();
        private final List<String[]> meats = new ArrayList<String[]>();
        private final List<String[]> relations = new ArrayList<String[]>();
        private final List<String[]> evidence = new ArrayList<String[]>();
        private final List<String[]> cells = new ArrayList<String[]>();
        private final List<String[]> kept = new ArrayList<String[]>();
        private final List<String[]> referents = new ArrayList<String[]>();
        private final List<String[]> mentions = new ArrayList<String[]>();
        private final List<String[]> wordDrops = new ArrayList<String[]>();
        private final List<String> quiet = new ArrayList<String>();
    }
}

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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The layered layout writes one rank for each intent and seats each rank as a row.
 * A target already on the walk stack is not used as a forward link.
 * That back edge stays in the model for the picture and is not a rank step.
 * The model is not edited. Only the seats this layout holds are replaced.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1473 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class LayeredLayout {

    private static final String[] RELATIONS = {
        "supports", "refines", "contains", "pulls against", "sits", "heads", "founded", "parent", "partner"
    };

    private final Object gate = new Object();
    private final Map<String, Integer> xs = new LinkedHashMap<>();
    private final Map<String, Integer> ys = new LinkedHashMap<>();

    /**
     * The method writes ranks at the factory point size.
     * It calls {@link #place(GraphModel, int)} with 20.
     * This method does not build the seats itself and does not edit the model.
     *
     * @param model The model supplies the ids. A null model clears the seats.
     */
    public void place(GraphModel model) {
        place(model, 20);
    }

    /**
     * The method writes ranks at this point size.
     * It builds two new maps. A null model swaps those empty maps in and returns.
     * Each intent starts with an empty forward list.
     * A walk from each unseen intent collects the forward links and drops a back edge.
     * Every rank starts at 0. The topological order then raises a target to one past its source.
     * A point size below 1 is read as 1. The model is not edited.
     * Rank 0 places its first cluster at the origin.
     * Each later rank places its first cluster just under the shelf the previous rank left.
     * A further cluster on the same rank sits to the right, aligned with that rank's first top.
     * Each meat word is stored at its intent center plus the halo shift.
     * The shelf then drops by the pad, and the new maps replace the seats this layout held.
     *
     * @param model The model supplies the ids. A null model clears the seats.
     * @param points The points are the seated font size.
     */
    public void place(GraphModel model, int points) {
        Map<String, Integer> nextX = new LinkedHashMap<String, Integer>();
        Map<String, Integer> nextY = new LinkedHashMap<String, Integer>();
        if (model == null) {
            swap(nextX, nextY);
            return;
        }
        List<String> ids = model.intentIds();
        Map<String, List<String>> forward = new LinkedHashMap<>();
        for (String id : ids) {
            forward.put(id, new ArrayList<>());
        }
        List<String> stack = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (String id : ids) {
            if (!seen.contains(id)) {
                collect(model, id, stack, seen, forward);
            }
        }
        Map<String, Integer> rank = new LinkedHashMap<>();
        for (String id : ids) {
            rank.put(id, 0);
        }
        List<String> order = topo(ids, forward);
        for (String id : order) {
            int base = rank.get(id);
            for (String next : forward.get(id)) {
                int candidate = base + 1;
                if (candidate > rank.get(next)) {
                    rank.put(next, candidate);
                }
            }
        }
        int max = 0;
        for (String id : ids) {
            if (rank.get(id) > max) {
                max = rank.get(id);
            }
        }
        int size = points < 1 ? 1 : points;
        int shelfTop = 0;
        for (int rung = 0; rung <= max; rung++) {
            int edge = 0;
            int floor = shelfTop;
            int align = shelfTop;
            boolean open = false;
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (rank.get(id) != rung) {
                    continue;
                }
                int[] box = GraphSpan.box(id, true, GraphSpan.gather(model, id), size);
                List<String> words = model.meatWords(id);
                int[][] wordBoxes = GraphSpan.wordBoxes(words, size);
                int[][] halo = GraphSpan.wordSeats(box, wordBoxes);
                int[] bounds = GraphSpan.bounds(box, wordBoxes, halo);
                int cx;
                int cy;
                if (!open) {
                    if (rung == 0) {
                        cx = 0;
                        cy = 0;
                        align = bounds[2];
                        edge = bounds[1] + GraphSpan.PAD;
                        floor = bounds[3];
                    } else {
                        cx = -bounds[0];
                        cy = shelfTop - bounds[2];
                        align = shelfTop;
                        edge = cx + bounds[1] + GraphSpan.PAD;
                        floor = cy + bounds[3];
                    }
                    open = true;
                } else {
                    cx = edge - bounds[0];
                    cy = align - bounds[2];
                    edge = cx + bounds[1] + GraphSpan.PAD;
                    int bot = cy + bounds[3];
                    if (bot > floor) {
                        floor = bot;
                    }
                }
                nextX.put(id, cx);
                nextY.put(id, cy);
                for (int w = 0; w < words.size(); w++) {
                    nextX.put(words.get(w), cx + halo[w][0]);
                    nextY.put(words.get(w), cy + halo[w][1]);
                }
            }
            shelfTop = floor + GraphSpan.PAD;
        }
        swap(nextX, nextY);
    }

    /**
     * The method reads the horizontal seat under the gate.
     * A missing id returns 0. A stored 0 also returns 0.
     * The maps are not written. The model is not read.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that seat, or 0 when the id is absent.
     */
    public int x(String id) {
        synchronized (gate) {
            Integer value = xs.get(id);
            return value == null ? 0 : value;
        }
    }

    /**
     * The method reads the vertical seat under the gate.
     * A missing id returns 0. A stored 0 also returns 0.
     * The maps are not written. The model is not read.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that seat, or 0 when the id is absent.
     */
    public int y(String id) {
        synchronized (gate) {
            Integer value = ys.get(id);
            return value == null ? 0 : value;
        }
    }

    /**
     * The method reports whether the horizontal map holds the id.
     * The check takes the gate. A stored seat of 0 still counts as placed.
     * The maps are not written. The vertical map is not consulted.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is true when this layout has seated that id.
     */
    public boolean placed(String id) {
        synchronized (gate) {
            return xs.containsKey(id);
        }
    }

    /**
     * The method stores one id at a point.
     * A null id returns and writes nothing.
     * Under the gate, both coordinates replace any seat that id already had.
     * Other ids stay. The model is not edited.
     *
     * @param id The id is an intent or a meat word.
     * @param px The px is the horizontal seat.
     * @param py The py is the vertical seat.
     */
    public void seat(String id, int px, int py) {
        if (id == null) {
            return;
        }
        synchronized (gate) {
            put(id, px, py);
        }
    }

    /**
     * The method clears the seats this layout holds.
     * Under the gate, both maps are emptied.
     * The model is not edited. A later read of a cleared id returns 0.
     */
    public void clearSeats() {
        synchronized (gate) {
            xs.clear();
            ys.clear();
        }
    }

    /**
     * The method returns the ids this layout holds.
     * Under the gate, it copies the horizontal map's keys into a new list.
     * The list is the insertion order of those seats.
     * A later edit of the list does not change the maps. The maps are not cleared.
     *
     * @return The return value is those ids.
     */
    public List<String> seatedIds() {
        synchronized (gate) {
            return new ArrayList<String>(xs.keySet());
        }
    }

    /**
     * The method moves one seated id.
     * A null id returns and writes nothing.
     * Under the gate, the stored x and y are read and the deltas are added.
     * A missing id reads as 0, so it is seated at the delta.
     * Other ids stay. The model is not edited.
     *
     * @param id The id is an intent or a meat word.
     * @param dx The dx is the horizontal move.
     * @param dy The dy is the vertical move.
     */
    public void nudge(String id, int dx, int dy) {
        if (id == null) {
            return;
        }
        synchronized (gate) {
            xs.put(id, x(id) + dx);
            ys.put(id, y(id) + dy);
        }
    }

    /**
     * The method replaces both seat maps under the gate.
     * The old seats are cleared, then each new map is copied in.
     * The argument maps are not cleared. The model is not edited.
     * An empty pair leaves this layout with no seats.
     *
     * @param nextX The nextX map is the horizontal seats to keep.
     * @param nextY The nextY map is the vertical seats to keep.
     */
    private void swap(Map<String, Integer> nextX, Map<String, Integer> nextY) {
        synchronized (gate) {
            xs.clear();
            ys.clear();
            xs.putAll(nextX);
            ys.putAll(nextY);
        }
    }

    /**
     * The method records the forward links reachable from one intent.
     * The intent is marked seen and pushed on the stack before its targets are read.
     * A target already on the stack is skipped, so a back edge is not a forward link.
     * A target that is not yet a link of this intent is added.
     * A target that has not been seen is collected from there.
     * The intent is then popped. The model is not edited.
     *
     * @param model The model supplies the targets.
     * @param id The id is the intent being walked.
     * @param stack The stack is the path from the walk's start to this intent.
     * @param seen The seen list is every intent this walk has entered.
     * @param forward The forward map receives the links that are not back edges.
     */
    private void collect(
            GraphModel model,
            String id,
            List<String> stack,
            List<String> seen,
            Map<String, List<String>> forward) {
        seen.add(id);
        stack.add(id);
        for (String next : outgoing(model, id)) {
            if (stack.contains(next)) {
                continue;
            }
            List<String> links = forward.get(id);
            if (!links.contains(next)) {
                links.add(next);
            }
            if (!seen.contains(next)) {
                collect(model, next, stack, seen, forward);
            }
        }
        stack.remove(stack.size() - 1);
    }

    /**
     * The method orders the intents so each forward link points later.
     * Every intent starts at indegree 0, then each forward target is counted once.
     * The intents whose indegree is 0 become the ready list, in the given id order.
     * Each ready intent is appended, and each of its targets loses one count.
     * A target whose count reaches 0 joins the ready list.
     * An intent that never became ready is appended afterward, still in id order.
     * The forward map is not edited.
     *
     * @param ids The ids are the intents, in model order.
     * @param forward The forward map is the links {@link #collect} kept.
     * @return The return value is that order.
     */
    private static List<String> topo(List<String> ids, Map<String, List<String>> forward) {
        Map<String, Integer> indegree = new LinkedHashMap<>();
        for (String id : ids) {
            indegree.put(id, 0);
        }
        for (String id : ids) {
            for (String next : forward.get(id)) {
                indegree.put(next, indegree.get(next) + 1);
            }
        }
        List<String> ready = new ArrayList<>();
        for (String id : ids) {
            if (indegree.get(id) == 0) {
                ready.add(id);
            }
        }
        List<String> order = new ArrayList<>();
        int cursor = 0;
        while (cursor < ready.size()) {
            String id = ready.get(cursor);
            cursor++;
            order.add(id);
            for (String next : forward.get(id)) {
                int left = indegree.get(next) - 1;
                indegree.put(next, left);
                if (left == 0) {
                    ready.add(next);
                }
            }
        }
        for (String id : ids) {
            if (!order.contains(id)) {
                order.add(id);
            }
        }
        return order;
    }

    /**
     * The method lists the intents one intent points at.
     * The nine relations are walked in fixed order, and each target list is walked in model order.
     * A target already in the result is not added again.
     * The model is not edited.
     *
     * @param model The model holds the relations.
     * @param from The from id is the source intent.
     * @return The return value is those targets, with duplicates removed.
     */
    private static List<String> outgoing(GraphModel model, String from) {
        List<String> found = new ArrayList<>();
        for (String relation : RELATIONS) {
            for (String target : model.targets(from, relation)) {
                if (!found.contains(target)) {
                    found.add(target);
                }
            }
        }
        return found;
    }

    /**
     * The method stores both coordinates for one id.
     * It does not take the gate. The caller already holds it.
     * One axis is not written alone. Other ids stay. The model is not edited.
     *
     * @param id The id is an intent or a meat word.
     * @param px The px is the horizontal seat.
     * @param py The py is the vertical seat.
     */
    private void put(String id, int px, int py) {
        xs.put(id, px);
        ys.put(id, py);
    }
}
/*****************************************************************************************
 * End of Class: LayeredLayout.java 122026
 ****************************************************************************************/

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
 * The force layout seats each intent and its meat words around one place.
 * The first intent keeps that place. Each later intent takes the next clear compass ray.
 * A pin is not read, so a pinned intent still moves.
 * The model is not edited. Only the seats this layout holds are replaced.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1473 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class ForceLayout {

    private final Object gate = new Object();
    private final Map<String, Integer> xs = new LinkedHashMap<>();
    private final Map<String, Integer> ys = new LinkedHashMap<>();

    /**
     * The method writes a fresh force picture at the factory point size.
     * It calls {@link #place(GraphModel, int, int, int)} with 20.
     * This method does not build the seats itself and does not edit the model.
     *
     * @param model The model supplies the ids. A null model clears the seats.
     * @param atX The atX is the place.
     * @param atY The atY is the place.
     */
    public void place(GraphModel model, int atX, int atY) {
        place(model, atX, atY, 20);
    }

    /**
     * The method writes a fresh force picture at this point size.
     * It builds two new maps. A null model skips the walk, so those maps stay empty.
     * A point size below 1 is read as 1. The model is not edited.
     * Each intent is measured with its meat words, the word boxes, the halo, and the cluster bounds.
     * The first intent stays at the place. Each meat word is stored at that center plus its halo shift.
     * Each later intent asks {@link GraphSpan#ray} for a clear center.
     * The ray is east, south, west, then north, and then that order repeats.
     * The cluster just seated is recorded and the next ray must clear it.
     * The new maps then replace the seats this layout held.
     *
     * @param model The model supplies the ids. A null model clears the seats.
     * @param atX The atX is the place.
     * @param atY The atY is the place.
     * @param points The points are the seated font size.
     */
    public void place(GraphModel model, int atX, int atY, int points) {
        Map<String, Integer> nextX = new LinkedHashMap<String, Integer>();
        Map<String, Integer> nextY = new LinkedHashMap<String, Integer>();
        if (model != null) {
            int size = points < 1 ? 1 : points;
            List<String> ids = model.intentIds();
            List<int[]> placed = new ArrayList<int[]>();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                int[] box = GraphSpan.box(id, true, GraphSpan.gather(model, id), size);
                List<String> words = model.meatWords(id);
                int[][] wordBoxes = GraphSpan.wordBoxes(words, size);
                int[][] halo = GraphSpan.wordSeats(box, wordBoxes);
                int[] bounds = GraphSpan.bounds(box, wordBoxes, halo);
                int cx = atX;
                int cy = atY;
                if (i > 0) {
                    int[] spot = GraphSpan.ray(atX, atY, (i - 1) % 4, bounds, placed);
                    cx = spot[0];
                    cy = spot[1];
                }
                nextX.put(id, cx);
                nextY.put(id, cy);
                for (int w = 0; w < words.size(); w++) {
                    nextX.put(words.get(w), cx + halo[w][0]);
                    nextY.put(words.get(w), cy + halo[w][1]);
                }
                placed.add(new int[] {cx, cy, bounds[0], bounds[1], bounds[2], bounds[3]});
            }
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
            put(id, x(id) + dx, y(id) + dy);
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
 * End of Class: ForceLayout.java 122026
 ****************************************************************************************/

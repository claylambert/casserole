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
 * The radial layout seats rings around the selected intent.
 * The selected intent stays at the origin. Each later hop takes the next ring.
 * No selection keeps the positions already stored.
 * The model is not edited. A completed place replaces only the seats this layout holds.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1473 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class RadialLayout {

    private static final String[] RELATIONS = {
        "supports", "refines", "contains", "pulls against", "sits", "heads", "founded", "parent", "partner"
    };

    private final Object gate = new Object();
    private final Map<String, Integer> xs = new LinkedHashMap<>();
    private final Map<String, Integer> ys = new LinkedHashMap<>();

    /**
     * The method writes rings at the factory point size.
     * It calls {@link #place(GraphModel, String, int)} with 20.
     * This method does not build the seats itself and does not edit the model.
     * A missing selection is left to that method, which keeps the seats already stored.
     *
     * @param model The model supplies the ids.
     * @param selectedIntent The selected intent sits at the origin.
     */
    public void place(GraphModel model, String selectedIntent) {
        place(model, selectedIntent, 20);
    }

    /**
     * The method writes rings at this point size.
     * A null model, a null selection, or a selection the model does not hold returns at once.
     * Those three cases keep the seats already stored and do not edit the model.
     * A point size below 1 is read as 1.
     * The selected intent is stored at the origin and its box is marked occupied.
     * Its meat words are then seated on a full circle around that origin.
     * The seen set and the frontier both start as that intent.
     * While an intent is still unseen, the next ring is every unseen intent that shares a relation with the frontier.
     * An empty ring takes the first unseen intent instead.
     * That ring is seated, becomes the frontier, and is marked seen.
     * The new maps then replace the seats this layout held. The model is not edited.
     *
     * @param model The model supplies the ids.
     * @param selectedIntent The selected intent sits at the origin.
     * @param points The points are the seated font size.
     */
    public void place(GraphModel model, String selectedIntent, int points) {
        if (model == null || selectedIntent == null || !model.hasIntent(selectedIntent)) {
            return;
        }
        int size = points < 1 ? 1 : points;
        Map<String, Integer> nextX = new LinkedHashMap<String, Integer>();
        Map<String, Integer> nextY = new LinkedHashMap<String, Integer>();
        List<int[]> occupied = new ArrayList<int[]>();
        int[] hub = GraphSpan.box(selectedIntent, true, GraphSpan.gather(model, selectedIntent), size);
        nextX.put(selectedIntent, 0);
        nextY.put(selectedIntent, 0);
        occupy(occupied, 0, 0, hub);
        seatWords(model, selectedIntent, 0, 0, -Math.PI / 2.0, true, size, nextX, nextY, occupied);
        List<String> seen = new ArrayList<String>();
        List<String> frontier = new ArrayList<String>();
        seen.add(selectedIntent);
        frontier.add(selectedIntent);
        List<String> ids = model.intentIds();
        while (seen.size() < ids.size()) {
            List<String> ring = new ArrayList<String>();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (seen.contains(id)) {
                    continue;
                }
                if (touches(model, id, frontier)) {
                    ring.add(id);
                }
            }
            if (ring.isEmpty()) {
                for (int i = 0; i < ids.size(); i++) {
                    if (!seen.contains(ids.get(i))) {
                        ring.add(ids.get(i));
                        break;
                    }
                }
            }
            seatRing(model, ring, size, nextX, nextY, occupied);
            frontier = ring;
            for (int i = 0; i < ring.size(); i++) {
                seen.add(ring.get(i));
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
            xs.put(id, x(id) + dx);
            ys.put(id, y(id) + dy);
        }
    }

    /**
     * The method seats one ring of intents outside everything already occupied.
     * Each intent box is measured, and the reach is the largest extent on those boxes, at least 1.
     * The radius starts at the occupied outer edge plus that reach plus the pad.
     * When the ring has more than one intent, the radius also fits the chord of that reach.
     * The radius then grows by the pad, up to 48 times, until the ring boxes clear one another and the occupied list.
     * Each intent is stored on that circle, from the top and turning clockwise, and its box is marked occupied.
     * Its meat words are seated in a fan that faces away from the origin.
     * The model is not edited. Intents outside this ring are not moved.
     *
     * @param model The model supplies the meat words and the gather count.
     * @param ring The ring is the intents to seat, in order.
     * @param size The size is the point size already clamped to at least 1.
     * @param nextX The nextX map receives the horizontal seats.
     * @param nextY The nextY map receives the vertical seats.
     * @param occupied The occupied list receives each new box.
     */
    private void seatRing(
            GraphModel model,
            List<String> ring,
            int size,
            Map<String, Integer> nextX,
            Map<String, Integer> nextY,
            List<int[]> occupied) {
        int count = ring.size();
        int[][] boxes = new int[count][];
        int reach = 1;
        for (int i = 0; i < count; i++) {
            boxes[i] = GraphSpan.box(ring.get(i), true, GraphSpan.gather(model, ring.get(i)), size);
            reach = farther(reach, boxes[i]);
        }
        int radius = outer(occupied) + reach + GraphSpan.PAD;
        if (count > 1) {
            double sin = Math.sin(Math.PI / count);
            if (sin > 0.0) {
                int chord = (int) Math.ceil((reach + (GraphSpan.PAD / 2.0)) / sin);
                if (chord > radius) {
                    radius = chord;
                }
            }
        }
        for (int guard = 0; guard < 48; guard++) {
            if (ringClears(boxes, radius, occupied)) {
                break;
            }
            radius += GraphSpan.PAD;
        }
        int[] cx = new int[count];
        int[] cy = new int[count];
        for (int i = 0; i < count; i++) {
            double angle = ringAngle(i, count);
            cx[i] = (int) Math.round(Math.cos(angle) * radius);
            cy[i] = (int) Math.round(Math.sin(angle) * radius);
            nextX.put(ring.get(i), cx[i]);
            nextY.put(ring.get(i), cy[i]);
            occupy(occupied, cx[i], cy[i], boxes[i]);
        }
        for (int i = 0; i < count; i++) {
            seatWords(model, ring.get(i), cx[i], cy[i], ringAngle(i, count), false, size, nextX, nextY, occupied);
        }
    }

    /**
     * The method seats the meat words of one intent.
     * A full circle is used when the words go around the intent.
     * A fan of one sixth of a circle is used when they face away from the origin.
     * Each word is measured as a meat box, then walked out along its angle until the box clears.
     * The word is stored at that point and the box is marked occupied.
     * An intent with no meat words writes nothing. The model is not edited.
     *
     * @param model The model supplies the meat words.
     * @param id The id is the intent that owns the words.
     * @param cx The cx is the intent center.
     * @param cy The cy is the intent center.
     * @param facing The facing is the fan's middle angle. A full circle ignores it.
     * @param around The around flag selects the full circle.
     * @param size The size is the point size already clamped to at least 1.
     * @param nextX The nextX map receives the horizontal seats.
     * @param nextY The nextY map receives the vertical seats.
     * @param occupied The occupied list receives each word box.
     */
    private void seatWords(
            GraphModel model,
            String id,
            int cx,
            int cy,
            double facing,
            boolean around,
            int size,
            Map<String, Integer> nextX,
            Map<String, Integer> nextY,
            List<int[]> occupied) {
        List<String> words = model.meatWords(id);
        int count = words.size();
        double span = around ? (2.0 * Math.PI) : (Math.PI / 3.0);
        for (int i = 0; i < count; i++) {
            double angle = around ? ringAngle(i, count) : fanAngle(facing, span, i, count);
            int[] box = GraphSpan.box(words.get(i), false, 0, size);
            int distance = clearOf(cx, cy, angle, box, occupied);
            int wx = cx + (int) Math.round(Math.cos(angle) * distance);
            int wy = cy + (int) Math.round(Math.sin(angle) * distance);
            nextX.put(words.get(i), wx);
            nextY.put(words.get(i), wy);
            occupy(occupied, wx, wy, box);
        }
    }

    /**
     * The method returns the angle of one seat on a ring.
     * A count of 1 or less returns the upward angle.
     * Any larger count starts at that upward angle and steps clockwise by a full turn divided by the count.
     * The index is not wrapped. No list is edited.
     *
     * @param index The index is the seat number on the ring.
     * @param count The count is the number of seats.
     * @return The return value is that angle in radians.
     */
    private static double ringAngle(int index, int count) {
        if (count <= 1) {
            return -Math.PI / 2.0;
        }
        return (-Math.PI / 2.0) + ((2.0 * Math.PI * index) / count);
    }

    /**
     * The method returns one angle inside a fan.
     * A count of 1 or less returns the facing angle.
     * Any larger count starts at half the span before the facing and steps to half the span after it.
     * The last index lands on the far edge. No list is edited.
     *
     * @param facing The facing is the middle of the fan.
     * @param span The span is the fan width in radians.
     * @param index The index is the word number.
     * @param count The count is the number of words.
     * @return The return value is that angle in radians.
     */
    private static double fanAngle(double facing, double span, int index, int count) {
        if (count <= 1) {
            return facing;
        }
        return facing - (span / 2.0) + ((span * index) / (count - 1));
    }

    /**
     * The method reports whether one trial ring is clear.
     * Each box is placed on the circle at the ring angle for its index.
     * A box that hits the occupied list, or a box already accepted on this trial, fails the ring.
     * A clear box is kept only on the trial list. The occupied list is not changed.
     *
     * @param boxes The boxes are the intent extents, in ring order.
     * @param radius The radius is the trial distance from the origin.
     * @param occupied The occupied list is everything already seated.
     * @return The return value is true when every box on the trial is clear.
     */
    private static boolean ringClears(int[][] boxes, int radius, List<int[]> occupied) {
        int count = boxes.length;
        List<int[]> trial = new ArrayList<int[]>();
        for (int i = 0; i < count; i++) {
            double angle = ringAngle(i, count);
            int cx = (int) Math.round(Math.cos(angle) * radius);
            int cy = (int) Math.round(Math.sin(angle) * radius);
            if (hits(cx, cy, boxes[i], occupied) || hits(cx, cy, boxes[i], trial)) {
                return false;
            }
            trial.add(edges(cx, cy, boxes[i]));
        }
        return true;
    }

    /**
     * The method walks one ray until the box clears the occupied list.
     * The distance starts at 0 and steps by 1.
     * The first distance whose box does not hit returns.
     * The walk stops at 8000 and returns that distance even if the box still hits.
     * The occupied list is not changed.
     *
     * @param ox The ox is the ray start.
     * @param oy The oy is the ray start.
     * @param angle The angle is the ray direction in radians.
     * @param box The box is left, right, up, down around the trial center.
     * @param occupied The occupied list is everything already seated.
     * @return The return value is that distance.
     */
    private static int clearOf(int ox, int oy, double angle, int[] box, List<int[]> occupied) {
        int distance = 0;
        while (distance < 8000) {
            int x = ox + (int) Math.round(Math.cos(angle) * distance);
            int y = oy + (int) Math.round(Math.sin(angle) * distance);
            if (!hits(x, y, box, occupied)) {
                return distance;
            }
            distance++;
        }
        return distance;
    }

    /**
     * The method reports whether one box overlaps an occupied rectangle.
     * The box is placed around the center. Each occupied row is left, right, top, bottom.
     * An overlap counts when the two rectangles meet after the pad is added on every side.
     * An empty occupied list returns false. The list is not changed.
     *
     * @param cx The cx is the box center.
     * @param cy The cy is the box center.
     * @param box The box is left, right, up, down.
     * @param occupied The occupied list is the rectangles already seated.
     * @return The return value is true when any rectangle meets the box.
     */
    private static boolean hits(int cx, int cy, int[] box, List<int[]> occupied) {
        int left = cx - box[0];
        int right = cx + box[1];
        int top = cy - box[2];
        int bottom = cy + box[3];
        for (int i = 0; i < occupied.size(); i++) {
            int[] other = occupied.get(i);
            if (left < other[1] + GraphSpan.PAD && other[0] < right + GraphSpan.PAD
                    && top < other[3] + GraphSpan.PAD && other[2] < bottom + GraphSpan.PAD) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method appends one seated rectangle.
     * The row is the left, right, top, and bottom edges of the box around the center.
     * Earlier rows stay. The box array is not edited.
     *
     * @param occupied The occupied list receives the row.
     * @param cx The cx is the box center.
     * @param cy The cy is the box center.
     * @param box The box is left, right, up, down.
     */
    private static void occupy(List<int[]> occupied, int cx, int cy, int[] box) {
        occupied.add(edges(cx, cy, box));
    }

    /**
     * The method returns the four edges of a box around a center.
     * The order is left, right, top, bottom.
     * The box array is not edited.
     *
     * @param cx The cx is the box center.
     * @param cy The cy is the box center.
     * @param box The box is left, right, up, down.
     * @return The return value is those four edges.
     */
    private static int[] edges(int cx, int cy, int[] box) {
        return new int[] {cx - box[0], cx + box[1], cy - box[2], cy + box[3]};
    }

    /**
     * The method keeps the larger of the reach and each box extent.
     * The box array is not edited.
     *
     * @param reach The reach is the largest extent seen so far.
     * @param box The box is left, right, up, down.
     * @return The return value is that larger extent.
     */
    private static int farther(int reach, int[] box) {
        int next = reach;
        for (int i = 0; i < box.length; i++) {
            if (box[i] > next) {
                next = box[i];
            }
        }
        return next;
    }

    /**
     * The method returns the farthest absolute edge in the occupied list.
     * Left, right, top, and bottom are each measured from 0.
     * An empty list returns 0. The list is not changed.
     *
     * @param occupied The occupied list is the rectangles already seated.
     * @return The return value is that distance.
     */
    private static int outer(List<int[]> occupied) {
        int far = 0;
        for (int i = 0; i < occupied.size(); i++) {
            int[] edge = occupied.get(i);
            int left = Math.abs(edge[0]);
            int right = Math.abs(edge[1]);
            int top = Math.abs(edge[2]);
            int bottom = Math.abs(edge[3]);
            if (left > far) {
                far = left;
            }
            if (right > far) {
                far = right;
            }
            if (top > far) {
                far = top;
            }
            if (bottom > far) {
                far = bottom;
            }
        }
        return far;
    }

    /**
     * The method reports whether one intent shares a relation with the frontier.
     * Each frontier intent is tested in order. The first share returns true.
     * An empty frontier returns false. The model is not edited.
     *
     * @param model The model holds the relations.
     * @param id The id is the intent being tested.
     * @param frontier The frontier is the intents of the previous ring.
     * @return The return value is true when any frontier intent shares a relation.
     */
    private static boolean touches(GraphModel model, String id, List<String> frontier) {
        for (int i = 0; i < frontier.size(); i++) {
            if (shares(model, id, frontier.get(i))) {
                return true;
            }
        }
        return false;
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
     * The method reports whether two intents share a relation in either direction.
     * The left intent's targets are checked first. The right intent's targets are checked second.
     * The model is not edited.
     *
     * @param model The model holds the relations.
     * @param left The left id is one intent.
     * @param right The right id is the other intent.
     * @return The return value is true when either intent points at the other.
     */
    private static boolean shares(GraphModel model, String left, String right) {
        if (outgoing(model, left).contains(right)) {
            return true;
        }
        return outgoing(model, right).contains(left);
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
 * End of Class: RadialLayout.java 122026
 ****************************************************************************************/

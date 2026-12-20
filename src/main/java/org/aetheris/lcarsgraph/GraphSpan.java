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
import java.util.List;

/**
 * The span measures one node and the gap a layout keeps around it.
 * A box is the left, right, up, and down extents of the glyph and the letters.
 * The measures do not store a seat and do not edit the model.
 *
 * @author clayl (2026-11-24)
 */
final class GraphSpan {

    private static final String[] RELATIONS = {
        "supports", "refines", "contains", "pulls against", "sits", "heads", "founded", "parent", "partner"
    };

    /**
     * The constructor blocks an instance.
     * Every measure is static. No span is stored and the model is not read.
     */
    private GraphSpan() {
    }

    static final int PAD = 16;

    /**
     * The method returns the letter face for a seated size.
     * A size below 1 is read as 1. Any other size is kept.
     * The face is that size times 3, divided by 2 in integer arithmetic.
     * The argument is not stored. No box is built.
     *
     * @param points The points are the seated font size.
     * @return The return value is the letter face.
     */
    static int letterFace(int points) { // @aa-sdd PK-1518 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        int size = points < 1 ? 1 : points;
        return size * 3 / 2;
    }

    /**
     * The method returns the widest box in this model.
     * A point size below 1 is read as 1. The four extents start at 1.
     * A null model returns the sum of the starting left and right, which is 2.
     * Each intent box is measured, then each of its meat words is measured as a meat box.
     * Any larger left, right, up, or down replaces the extent kept so far.
     * The width is left plus right. The height is up plus down.
     * The larger of those two is returned. No seat is stored and the model is not edited.
     *
     * @param model The model supplies the ids. A null model skips the walk.
     * @param points The points are the seated font size.
     * @return The return value is that width, or the height when the height is larger.
     */
    static int step(GraphModel model, int points) {
        int size = points < 1 ? 1 : points;
        int maxLeft = 1;
        int maxRight = 1;
        int maxUp = 1;
        int maxDown = 1;
        if (model == null) {
            return maxLeft + maxRight;
        }
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            int[] box = box(id, true, gather(model, id), size);
            if (box[0] > maxLeft) {
                maxLeft = box[0];
            }
            if (box[1] > maxRight) {
                maxRight = box[1];
            }
            if (box[2] > maxUp) {
                maxUp = box[2];
            }
            if (box[3] > maxDown) {
                maxDown = box[3];
            }
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                int[] word = box(words.get(w), false, 0, size);
                if (word[0] > maxLeft) {
                    maxLeft = word[0];
                }
                if (word[1] > maxRight) {
                    maxRight = word[1];
                }
                if (word[2] > maxUp) {
                    maxUp = word[2];
                }
                if (word[3] > maxDown) {
                    maxDown = word[3];
                }
            }
        }
        int wide = maxLeft + maxRight;
        int high = maxUp + maxDown;
        if (high > wide) {
            return high;
        }
        return wide;
    }

    /**
     * The method returns the extents around one center.
     * The letter face is taken from the point size. A null id contributes no letters.
     * Any other id contributes the face times the character count.
     * An intent uses the stone for the reached count. A meat word uses a glyph of 28.
     * The radius is half that glyph, in integer arithmetic.
     * Left is the radius. Right is the radius plus 8 plus the letters.
     * Up is the radius plus 8 plus the face. Down is the radius.
     * The order is left, right, up, down. No seat is stored.
     *
     * @param id The id is the painted name. A null id has no letters.
     * @param intent The intent flag selects the intent glyph.
     * @param reached The reached count widens an intent. A meat word ignores it.
     * @param points The points are the seated font size.
     * @return The return value is those four extents.
     */
    static int[] box(String id, boolean intent, int reached, int points) {
        int size = letterFace(points);
        int letters = 0;
        if (id != null) {
            letters = size * id.length();
        }
        int glyph = intent ? stone(reached) : 28;
        int radius = glyph / 2;
        return new int[] {
            radius,
            radius + 8 + letters,
            radius + 8 + size,
            radius
        };
    }

    /**
     * The method returns the intent stone for a reached count.
     * A count below 0 is read as 0. The integer square root of that count is taken.
     * The diameter is 48 plus 12 times that root. A count of 0 is 48.
     * No box is built.
     *
     * @param reached The reached count is the gathered intents.
     * @return The return value is the stone diameter.
     */
    static int stone(int reached) { // @aa-sdd PK-1521 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        int count = reached < 0 ? 0 : reached;
        return 48 + 12 * root(count);
    }

    /**
     * The method returns the integer square root.
     * A value below 1 returns 0.
     * The guess starts at 0 and steps by 1 while the guess is below 46340.
     * The next guess is tried as a long. When its square is greater than the value, the current guess returns.
     * A guess that reaches 46340 returns 46340. No table is stored.
     *
     * @param value The value is the reached count.
     * @return The return value is the greatest integer whose square fits in the value.
     */
    private static int root(int value) {
        if (value < 1) {
            return 0;
        }
        int guess = 0;
        while (guess < 46340) {
            long next = (long) guess + 1L;
            if (next * next > value) {
                return guess;
            }
            guess++;
        }
        return guess;
    }

    /**
     * The method counts the intents reached from one start.
     * A null model or a null start returns 0.
     * The start is marked seen and queued, and it is not itself counted.
     * Each queued intent is removed from the front.
     * Its nine relations are walked in fixed order, and each new target is marked seen, queued, and counted.
     * A target already seen is skipped. The model is not edited.
     *
     * @param model The model holds the relations. A null model returns 0.
     * @param start The start is one intent id. A null start returns 0.
     * @return The return value is that count, not including the start.
     */
    static int gather(GraphModel model, String start) {
        if (model == null || start == null) {
            return 0;
        }
        List<String> seen = new ArrayList<String>();
        List<String> queue = new ArrayList<String>();
        seen.add(start);
        queue.add(start);
        int count = 0;
        while (!queue.isEmpty()) {
            String id = queue.remove(0);
            for (int r = 0; r < RELATIONS.length; r++) {
                List<String> targets = model.targets(id, RELATIONS[r]);
                for (int t = 0; t < targets.size(); t++) {
                    String next = targets.get(t);
                    if (seen.contains(next)) {
                        continue;
                    }
                    seen.add(next);
                    queue.add(next);
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * The method returns the spiral cell for one index.
     * The walk starts at the origin, facing east, with a leg of 1.
     * An index below 0 is read as 0, and that index returns the origin without a step.
     * Each step moves one cell, and the step count advances.
     * When the steps in the current leg are done, the facing becomes the pair (-dy, dx) and the turn count advances.
     * Every second turn lengthens the next leg by 1.
     * The walk stops when the step count reaches the index. No grid is stored.
     *
     * @param index The index is the cell number. A negative index is read as 0.
     * @return The return value is the column and the row.
     */
    static int[] spiral(int index) {
        int x = 0;
        int y = 0;
        int dx = 1;
        int dy = 0;
        int leg = 1;
        int walked = 0;
        int turns = 0;
        int cursor = 0;
        if (index < 0) {
            index = 0;
        }
        while (cursor < index) {
            x += dx;
            y += dy;
            walked++;
            cursor++;
            if (walked == leg) {
                walked = 0;
                int turn = dx;
                dx = -dy;
                dy = turn;
                turns++;
                if (turns == 2) {
                    turns = 0;
                    leg++;
                }
            }
        }
        return new int[] {x, y};
    }

    /**
     * The method seats meat words in one row under the intent.
     * A null word array is read as no words. The result has one pair per word, starting at 0, 0.
     * No words, or a null intent box, returns those zeros and does not read a box.
     * The row width is each word's left plus right, plus the pad between words.
     * The drop is the largest of the intent's down extent plus that word's up extent plus the pad.
     * The cursor starts at half the row width to the left of the intent, negated.
     * Each word's horizontal shift is the cursor plus its left extent, and its vertical shift is that drop.
     * The cursor then advances by the word's right extent plus the pad.
     * The boxes are not edited.
     *
     * @param intentBox The intent box is left, right, up, down. A null box returns zeros.
     * @param wordBoxes Each word box uses that same order. A null array is no words.
     * @return Each row is the horizontal and vertical shift.
     */
    static int[][] wordSeats(int[] intentBox, int[][] wordBoxes) {
        int count = wordBoxes == null ? 0 : wordBoxes.length;
        int[][] seats = new int[count][2];
        if (count == 0 || intentBox == null) {
            return seats;
        }
        int total = 0;
        int drop = 0;
        for (int i = 0; i < count; i++) {
            total += wordBoxes[i][0] + wordBoxes[i][1];
            if (i > 0) {
                total += PAD;
            }
            int gap = intentBox[3] + wordBoxes[i][2] + PAD;
            if (gap > drop) {
                drop = gap;
            }
        }
        int cursor = -(total / 2);
        for (int i = 0; i < count; i++) {
            int dx = cursor + wordBoxes[i][0];
            seats[i][0] = dx;
            seats[i][1] = drop;
            cursor = dx + wordBoxes[i][1] + PAD;
        }
        return seats;
    }

    /**
     * The method returns the boxes of the meat words.
     * A null list is read as no words and returns an empty array.
     * Each word is measured as a meat box at the point size, with a reached count of 0.
     * The word list is not edited. No seat is stored.
     *
     * @param words The words are the meat ids. A null list is no words.
     * @param points The points are the seated font size.
     * @return Each row is left, right, up, down.
     */
    static int[][] wordBoxes(List<String> words, int points) {
        int count = words == null ? 0 : words.size();
        int[][] boxes = new int[count][];
        for (int i = 0; i < count; i++) {
            boxes[i] = box(words.get(i), false, 0, points);
        }
        return boxes;
    }

    /**
     * The method returns the cluster around one intent center.
     * The cluster starts as the intent's own edges: left negated, right, up negated, and down.
     * A null word array returns that intent cluster and does not read the seats.
     * Each word's edges are its seat plus or minus the word box.
     * A word edge past the cluster replaces that side.
     * The order is minimum x, maximum x, minimum y, maximum y.
     * The arrays are not edited.
     *
     * @param intentBox The intent box is left, right, up, down.
     * @param wordBoxes The word boxes use that same order. A null array keeps the intent cluster.
     * @param seats The seats are the word shifts, one pair per word box.
     * @return The return value is that cluster.
     */
    static int[] bounds(int[] intentBox, int[][] wordBoxes, int[][] seats) {
        int minX = -intentBox[0];
        int maxX = intentBox[1];
        int minY = -intentBox[2];
        int maxY = intentBox[3];
        if (wordBoxes == null) {
            return new int[] {minX, maxX, minY, maxY};
        }
        for (int i = 0; i < wordBoxes.length; i++) {
            int left = seats[i][0] - wordBoxes[i][0];
            int right = seats[i][0] + wordBoxes[i][1];
            int up = seats[i][1] - wordBoxes[i][2];
            int down = seats[i][1] + wordBoxes[i][3];
            if (left < minX) {
                minX = left;
            }
            if (right > maxX) {
                maxX = right;
            }
            if (up < minY) {
                minY = up;
            }
            if (down > maxY) {
                maxY = down;
            }
        }
        return new int[] {minX, maxX, minY, maxY};
    }

    /**
     * The method walks one compass ray until the cluster clears.
     * Direction 0 steps east. Direction 1 steps south. Direction 2 steps west. Any other direction steps north.
     * The center starts at the anchor. Up to 64 passes measure the deepest overlap with a placed cluster.
     * A pass with no overlap returns that center.
     * Any overlap moves the center by that depth along the ray, and the pass repeats.
     * After 64 passes the center returns even if a cluster still overlaps.
     * The placed list and the bounds are not edited.
     *
     * @param ox The ox is the anchor.
     * @param oy The oy is the anchor.
     * @param dir The dir selects the ray. Values other than 0, 1, and 2 step north.
     * @param bounds The bounds are the cluster being seated.
     * @param placed Each placed row is the center and its bounds.
     * @return The return value is the clear center, or the center after 64 pushes.
     */
    static int[] ray(int ox, int oy, int dir, int[] bounds, List<int[]> placed) {
        int sx = 0;
        int sy = 0;
        if (dir == 0) {
            sx = 1;
        } else if (dir == 1) {
            sy = 1;
        } else if (dir == 2) {
            sx = -1;
        } else {
            sy = -1;
        }
        int cx = ox;
        int cy = oy;
        int guard = 0;
        while (guard < 64) {
            guard++;
            int push = 0;
            for (int i = 0; i < placed.size(); i++) {
                int pen = penetration(cx, cy, bounds, placed.get(i), sx, sy);
                if (pen > push) {
                    push = pen;
                }
            }
            if (push == 0) {
                return new int[] {cx, cy};
            }
            cx += sx * push;
            cy += sy * push;
        }
        return new int[] {cx, cy};
    }

    /**
     * The method returns how far one cluster still overlaps another along a ray.
     * The moving edges are the center plus the cluster bounds.
     * The other edges are that row's center plus its own bounds.
     * The pad is added on every side of the test.
     * No overlap on both axes returns 0.
     * An east ray returns the distance from this left edge to the other's right edge plus the pad.
     * A west ray returns the distance from the other's left edge minus the pad to this right edge.
     * A south ray returns the distance from this top to the other's bottom plus the pad.
     * A north ray returns the distance from the other's top minus the pad to this bottom.
     * Neither rectangle is moved.
     *
     * @param cx The cx is the moving center.
     * @param cy The cy is the moving center.
     * @param bounds The bounds are the moving cluster.
     * @param other The other row is a placed center and its bounds.
     * @param sx The sx is the horizontal step, -1, 0, or 1.
     * @param sy The sy is the vertical step, -1, 0, or 1.
     * @return The return value is that depth, or 0 when the clusters are clear.
     */
    private static int penetration(int cx, int cy, int[] bounds, int[] other, int sx, int sy) {
        int thisLeft = cx + bounds[0];
        int thisRight = cx + bounds[1];
        int thisTop = cy + bounds[2];
        int thisBot = cy + bounds[3];
        int otherLeft = other[0] + other[2];
        int otherRight = other[0] + other[3];
        int otherTop = other[1] + other[4];
        int otherBot = other[1] + other[5];
        boolean across = thisLeft < otherRight + PAD && otherLeft < thisRight + PAD;
        boolean down = thisTop < otherBot + PAD && otherTop < thisBot + PAD;
        if (!across || !down) {
            return 0;
        }
        if (sx > 0) {
            return (otherRight + PAD) - thisLeft;
        }
        if (sx < 0) {
            return thisRight - (otherLeft - PAD);
        }
        if (sy > 0) {
            return (otherBot + PAD) - thisTop;
        }
        return thisBot - (otherTop - PAD);
    }
}
/*****************************************************************************************
 * End of Class: GraphSpan.java 122026
 ****************************************************************************************/

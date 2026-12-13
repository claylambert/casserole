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

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/**
 * The inspector lists intents.
 * It does not send.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1474 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphInspector extends JComponent {

    private static final Color PANE = new Color(0x2A1B42);
    private static final Color INK = new Color(0xE0F4FF);
    private static final Color SELECT = new Color(0x00D7FF);
    /** The selection sapphire. A mood intent name wears it. A derived intent keeps {@link #INK}. */
    private static final Color SAPPHIRE = new Color(0x2E, 0x86, 0xFF);

    private final GraphPane pane;
    private int typePoints = 20;
    /** Rows the last paint drew. A clip keeps this inside the clip. */
    private int rowsDrawn;

    public GraphInspector(GraphPane pane) {
        this.pane = pane;
        setOpaque(true);
        setBackground(PANE);
        setToolTipText("Inspector. Read the intents on this graph.");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                // @aa-sdd L40 aetheris-plan-f-339.001.md FINESSE:f-339
                if (!SwingUtilities.isLeftMouseButton(event)) {
                    return;
                }
                String id = intentAt(event.getY());
                if (id == null) {
                    return;
                }
                if (event.isControlDown()) {
                    // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
                    pane.centerIntent(id, true);
                } else {
                    pane.centerIntent(id);
                }
            }
        });
    }

    /**
     * The method names the intent on one inspector row.
     * A click above the list names nothing.
     * A click below the list names nothing.
     *
     * @param y The y is the click in this component.
     * @return The return value is the intent on that row.
     */
    String intentAt(int y) {
        List<String> shown = names();
        if (shown.isEmpty() || y < 4) {
            return null;
        }
        int index = (y - 4) / lineStep();
        if (index < 0 || index >= shown.size()) {
            return null;
        }
        return shown.get(index);
    }

    private int lineStep() {
        return typePoints + 6;
    }

    public List<String> names() {
        List<String> ids = pane.model().intentIds();
        if (!"REICHENBACH".equals(pane.filter())) {
            return ids;
        }
        List<String> shown = new ArrayList<>();
        for (String id : ids) {
            if (pane.allowed(id)) {
                shown.add(id);
            }
        }
        return shown;
    }

    /**
     * The method seats one point size on the inspector lines.
     *
     * @param size The size is the seated point size.
     */
    public void seatType(int size) {
        typePoints = size;
        repaint();
    }

    /**
     * The method reports the seated point size.
     *
     * @return The return value is that size.
     */
    public int typePoints() {
        return typePoints;
    }

    /**
     * The method reports the electric blue of a selected inspector line.
     * The stroke matches the orange active stroke.
     *
     * @return The return value is that color.
     */
    // @aa-sdd L40 aetheris-plan-f-341.001.md FINESSE:f-341
    static Color selectInk() {
        return SELECT;
    }

    @Override
    public Dimension getPreferredSize() {
        // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
        // The height is the intent count the model lane already stored.
        // This call does not walk the names.
        int lines = Math.max(1, pane.model().intentCount());
        int step = lineStep();
        int wide = Math.max(180, typePoints * 12);
        int high = Math.max(240, 8 + lines * step);
        return new Dimension(wide, high);
    }

    /**
     * The method counts the rows the last paint drew.
     * A clip keeps the count inside the clip.
     *
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    int rowsDrawn() {
        return rowsDrawn;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
        // The paint draws the rows inside the clip. It does not copy the key set.
        graphics.setColor(PANE);
        graphics.fillRect(0, 0, Math.max(1, getWidth()), Math.max(1, getHeight()));
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, typePoints));
        int step = lineStep();
        if (step < 1) {
            rowsDrawn = 0;
            return;
        }
        Rectangle clip = graphics.getClipBounds();
        int first = 0;
        int last = Integer.MAX_VALUE;
        if (clip != null) {
            int top = clip.y - 4;
            if (top < 0) {
                top = 0;
            }
            first = top / step;
            int bottom = clip.y + clip.height;
            if (bottom <= 4) {
                rowsDrawn = 0;
                return;
            }
            last = (bottom - 4) / step;
            if (last < first) {
                rowsDrawn = 0;
                return;
            }
        }
        int wide = Math.max(1, getWidth());
        int[] row = new int[] {0};
        int[] drawn = new int[] {0};
        int firstRow = first;
        int lastRow = last;
        pane.model().eachIntentUntil(new Predicate<String>() {
            @Override
            public boolean test(String name) {
                if (row[0] > lastRow) {
                    return false;
                }
                if (!listed(name)) {
                    return true;
                }
                int index = row[0];
                row[0] = index + 1;
                if (index > lastRow) {
                    return false;
                }
                if (index < firstRow) {
                    return true;
                }
                drawn[0] = drawn[0] + 1;
                if (pane.picked(name)) {
                    // @aa-sdd L40 aetheris-plan-f-341.001.md FINESSE:f-341
                    // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
                    graphics.setColor(SELECT);
                    int rowTop = 4 + index * step;
                    int rowHigh = step - 1;
                    graphics.drawRoundRect(2, rowTop, Math.max(1, wide - 5), Math.max(1, rowHigh - 1), 8, 8);
                }
                if (pane.model().disabled(name)) {
                    // @aa-sdd L40 aetheris-plan-f-343.001.md FINESSE:f-343
                    graphics.setColor(Color.DARK_GRAY);
                } else if (pane.model().moodAim(name)) {
                    graphics.setColor(SAPPHIRE);
                } else {
                    graphics.setColor(INK);
                }
                graphics.drawString(name, 8, typePoints + 4 + index * step);
                return index < lastRow;
            }
        });
        rowsDrawn = drawn[0];
    }

    /**
     * The method reports whether one intent is a row in this list.
     * A Reichenbach picture keeps an allowed intent.
     *
     * @param id The id is one intent.
     * @return The return value is true when the row is listed.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private boolean listed(String id) {
        if ("REICHENBACH".equals(pane.filter()) && !pane.allowed(id)) {
            return false;
        }
        return true;
    }
}

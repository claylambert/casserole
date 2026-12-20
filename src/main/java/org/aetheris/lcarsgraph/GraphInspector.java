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
import javax.swing.JScrollBar;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * The inspector lists the intents on the graph.
 * It paints one row for each listed intent. A primary click asks the pane to center that intent.
 * It does not send and it does not edit the model.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1474 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphInspector extends JComponent implements Scrollable {

    private static final Color PANE = new Color(0x2A1B42);
    private static final Color INK = new Color(0xE0F4FF);
    private static final Color SELECT = new Color(0x00D7FF);
    /** The selection sapphire. A mood intent name wears it. A derived intent keeps {@link #INK}. */
    private static final Color SAPPHIRE = new Color(0x2E, 0x86, 0xFF);

    private final GraphPane pane;
    private int typePoints = 20;
    /** Rows the last paint drew. A clip keeps this inside the clip. */
    private int rowsDrawn;

    /**
     * The constructor seats the list on one pane.
     * The component is opaque and the background is the pane color.
     * The tooltip says the inspector reads the intents on this graph.
     * A primary press listens for a row. The point size starts at 20. The model is not edited.
     *
     * @param pane The pane supplies the model, the filter, and the center request.
     */
    public GraphInspector(GraphPane pane) {
        this.pane = pane;
        setOpaque(true);
        setBackground(PANE);
        setToolTipText("Inspector. Read the intents on this graph.");
        addMouseListener(new MouseAdapter() {
            /**
             * The method centers the intent under a primary press.
             * A button that is not the primary button returns.
             * The row at the press is named. A miss returns and the pane is not asked.
             * Control down asks the pane to center that intent with the extra flag set.
             * Any other primary press asks the pane to center that intent.
             * The model is not edited here.
             *
             * @param event The event is the press.
             */
            @Override
            public void mousePressed(MouseEvent event) {
                if (!SwingUtilities.isLeftMouseButton(event)) {
                    return;
                }
                String id = intentAt(event.getY());
                if (id == null) {
                    return;
                }
                if (event.isControlDown()) {
                    pane.centerIntent(id, true);
                } else {
                    pane.centerIntent(id);
                }
            }
        });
    }

    /**
     * The method names the intent on one inspector row.
     * The shown names are read. An empty list returns null. A y below 4 returns null.
     * The index is y minus 4, divided by the line step.
     * An index below 0 or at or past the list returns null.
     * Any other index returns that name. A click above the list names nothing.
     * A click below the list names nothing. The selection is not changed and the model is not edited.
     *
     * @param y The y is the click in this component.
     * @return The return value is the intent on that row, or null when the point misses.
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

    /**
     * The method returns the height of one row.
     * The height is the seated point size plus 6. The list is not walked and nothing is painted.
     *
     * @return The return value is that height in pixels.
     */
    private int lineStep() {
        return typePoints + 6;
    }

    /**
     * The method lists the intent ids the inspector shows.
     * The model order is read first. A filter other than Reichenbach returns that list.
     * A Reichenbach filter keeps each id the pane allows, in that same order, in a new list.
     * The model is not edited.
     *
     * @return The return value is those ids.
     */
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
     * The size is stored as given, including a size below 1. It is not clamped here.
     * The list then revalidates and repaints. The model is not edited.
     *
     * @param size The size is the seated point size.
     */
    public void seatType(int size) {
        typePoints = size;
        revalidate();
        repaint();
    }

    /**
     * The method reports the seated point size.
     * The stored size is returned. Nothing is painted and the model is not read.
     *
     * @return The return value is that size.
     */
    public int typePoints() {
        return typePoints;
    }

    /**
     * The method reports the electric blue of a selected inspector line.
     * It returns the select color and does not paint.
     * The stroke matches the orange active stroke. The pane is not read.
     *
     * @return The return value is that color.
     */
    static Color selectInk() {
        return SELECT;
    }

    /**
     * The method returns the preferred size of the list.
     * The line count is the model's intent count, and a count below 1 is read as 1.
     * The names are not walked. The width is the larger of 180 and 12 times the point size.
     * The height is the larger of 240 and 8 plus the line count times the line step.
     * The model is not edited.
     *
     * @return The return value is that size.
     */
    @Override
    public Dimension getPreferredSize() {
        // The height is the intent count the model lane already stored.
        // This call does not walk the names.
        int lines = Math.max(1, pane.model().intentCount());
        int step = lineStep();
        int wide = Math.max(180, typePoints * 12);
        int high = Math.max(240, 8 + lines * step);
        return new Dimension(wide, high);
    }

    /**
     * The method returns the row count the last paint stored.
     * It does not count again and it does not paint.
     * A clip keeps the count inside the clip.
     *
     * @return The return value is that count.
     */
    int rowsDrawn() {
        return rowsDrawn;
    }

    /**
     * The method paints the rows inside the clip.
     * The list height is seated first. The pane color fills the component, at least one pixel on each axis.
     * The font is the sans serif face at the seated point size. A line step below 1 stores a drawn count of 0 and returns.
     * A clip measures the first and last row from the clip top and bottom, after the 4 pixel lead.
     * A clip that ends at or above that lead, or whose last row is above the first, stores 0 and returns.
     * No clip paints from row 0 with no last row.
     * Each intent is visited in model order until the row index passes the last row.
     * An intent the list does not show is skipped and does not take a row.
     * A shown intent before the first row takes a number and is not drawn.
     * A shown intent inside the clip is counted, and a picked name draws a round electric-blue outline.
     * A disabled intent is drawn in dark gray. A mood aim is drawn in sapphire. Any other intent is drawn in the list ink.
     * The drawn count is stored. The key set is not copied and the model is not edited.
     *
     * @param graphics The graphics Swing passed for this list.
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        // The paint draws the rows inside the clip. It does not copy the key set.
        seatSpan();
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
            /**
             * The method draws one intent when the row is inside the clip.
             * A row index already past the last row returns false and stops the walk.
             * An intent the list does not show returns true and does not take a number.
             * A shown intent takes the next row number.
             * A number past the last row returns false. A number before the first row returns true and is not drawn.
             * A number inside the clip counts as drawn. A picked name draws a round electric-blue outline.
             * A disabled name is drawn in dark gray. A mood aim is drawn in sapphire. Any other name is drawn in the list ink.
             * The walk continues while the number is still below the last row.
             * The model is not edited.
             *
             * @param name The name is the intent being visited.
             * @return The return value is true when the walk should continue.
             */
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
                    graphics.setColor(SELECT);
                    int rowTop = 4 + index * step;
                    int rowHigh = step - 1;
                    graphics.drawRoundRect(2, rowTop, Math.max(1, wide - 5), Math.max(1, rowHigh - 1), 8, 8);
                }
                if (pane.model().disabled(name)) {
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
     * A Reichenbach filter returns false when the pane does not allow the id.
     * A Reichenbach filter returns true when the pane allows the id.
     * Any other filter returns true. The method does not add or remove a row.
     *
     * @param id The id is one intent.
     * @return The return value is true when the row is listed.
     */
    private boolean listed(String id) {
        if ("REICHENBACH".equals(pane.filter()) && !pane.allowed(id)) {
            return false;
        }
        return true;
    }

    /**
     * The method asks the scroll pane to adopt the list height.
     * A list taller than this component is seated on the next layout.
     * A list shorter than the viewport stays the height of that viewport.
     * A height that already fits returns without a layout.
     */
    private void seatSpan() {
        int want = getPreferredSize().height;
        int high = getHeight();
        if (want > high) {
            revalidate();
            return;
        }
        if (!(getParent() instanceof JViewport)) {
            return;
        }
        int view = ((JViewport) getParent()).getHeight();
        int fit = want;
        if (view > fit) {
            fit = view;
        }
        if (high > fit) {
            revalidate();
        }
    }

    /**
     * The method reports the visible size the scroll pane should prefer.
     * The width is the list width.
     * The height is the list height, and a list above 240 pixels prefers 240.
     *
     * @return The return value is that size.
     */
    @Override
    public Dimension getPreferredScrollableViewportSize() {
        Dimension full = getPreferredSize();
        int high = full.height;
        if (high > 240) {
            high = 240;
        }
        return new Dimension(full.width, high);
    }

    /**
     * The method reports one row as the scroll step.
     * A horizontal bar uses the point size, and a size below 8 becomes 8.
     * The visible rectangle and the direction do not change the step.
     *
     * @param visible The visible rectangle is the current view, and it is ignored.
     * @param orientation The orientation is the scroll axis Swing asked about.
     * @param direction The direction is the sign Swing asked about, and it is ignored.
     * @return The return value is the step in pixels.
     */
    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        if (orientation == SwingConstants.HORIZONTAL || orientation == JScrollBar.HORIZONTAL) {
            int step = typePoints;
            if (step < 8) {
                step = 8;
            }
            return step;
        }
        return lineStep();
    }

    /**
     * The method reports the visible span as one block step.
     * A missing rectangle uses {@link #getScrollableUnitIncrement(Rectangle, int, int)}.
     * A span below 1 uses that same unit step.
     *
     * @param visible The visible rectangle is the current view, or null.
     * @param orientation The orientation is the scroll axis Swing asked about.
     * @param direction The direction is the sign Swing asked about.
     * @return The return value is the block step in pixels.
     */
    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        if (visible == null) {
            return getScrollableUnitIncrement(visible, orientation, direction);
        }
        int span = orientation == SwingConstants.HORIZONTAL || orientation == JScrollBar.HORIZONTAL
                ? visible.width : visible.height;
        if (span < 1) {
            return getScrollableUnitIncrement(visible, orientation, direction);
        }
        return span;
    }

    /**
     * The method keeps the list as wide as the viewport.
     * The names use that width.
     *
     * @return The return value is true.
     */
    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    /**
     * The method keeps the list as tall as the intent count.
     * A list taller than the viewport scrolls.
     *
     * @return The return value is false.
     */
    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
/*****************************************************************************************
 * End of Class: GraphInspector.java 122026
 ****************************************************************************************/

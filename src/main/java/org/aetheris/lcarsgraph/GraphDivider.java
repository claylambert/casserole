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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;

/**
 * The divider is eleven pixels between the picture and the inspector.
 * Two arrow buttons sit around the vertical center.
 * A drag on the bar body moves the share at once.
 * The share stays on the instance.
 * A finished drag tells the pane.
 * An arrow tells the pane.
 * A recalled share does not.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1474 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphDivider extends JComponent { // @aa-sdd PK-1497 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md

    public static final int BREADTH = 11;

    private static final double WEIGHT = 0.72;
    private static final int ARROW_H = 14;
    private static final int ARROW_GAP = 4;
    private static final int ARROW_INSET = 2;
    private static final Color FILL = new Color(0x3A3A3A);
    private static final Color EDGE = new Color(0x8A8A8A);
    private static final Color ARROW_FILL = new Color(0x5C5C5C);
    private static final Color ARROW_HOT = new Color(0x6E6E6E);
    private static final Color ARROW_EDGE = new Color(0x9A9A9A);
    private static final Color ARROW_ICON = new Color(0xDCDCDC);

    private final GraphPane pane;
    private double ratio = WEIGHT;
    private double parked = WEIGHT;
    private boolean parkedHeld;
    private int lastSpan = -1;
    private boolean hotPicture;
    private boolean hotInspector;
    private int pressZone;
    private int pressX;
    private boolean dragged;

    /**
     * The constructor seats the bar on one pane.
     * The component is opaque, the fill is the bar color, and the cursor is the east-west resize cursor.
     * The tooltip is a single space until a mouse point asks for the real text.
     * A press, a release, an exit, a drag, and a move are listened for.
     * The share starts at 72 percent. The pane is stored and is not laid out by this constructor.
     *
     * @param pane The pane is told when a drag finishes or an arrow is pressed. It may be null.
     */
    public GraphDivider(GraphPane pane) {
        this.pane = pane;
        setOpaque(true);
        setBackground(FILL);
        setCursor(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR));
        setToolTipText(" ");
        addMouseListener(new MouseAdapter() {
            /**
             * The method records a primary press.
             * Any other button returns and leaves the press zone alone.
             * The screen x is stored and the drag flag is cleared.
             * A point in the picture arrow sets zone 1. A point in the inspector arrow sets zone 2.
             * Any other point sets zone 3, the bar body. The share is not changed.
             *
             * @param event The event is the press.
             */
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1) {
                    return;
                }
                pressX = event.getXOnScreen();
                dragged = false;
                if (pictureArrow().contains(event.getPoint())) {
                    pressZone = 1;
                } else if (inspectorArrow().contains(event.getPoint())) {
                    pressZone = 2;
                } else {
                    pressZone = 3;
                }
            }

            /**
             * The method finishes a primary press.
             * Any other button returns and leaves the press zone alone.
             * Zone 1 fires the picture arrow when the release is still inside that arrow.
             * Zone 2 fires the inspector arrow when the release is still inside that arrow.
             * Zone 3 tells the pane only when the press became a drag.
             * The zone and the drag flag are then cleared. A click on the bar body does not tell the pane.
             *
             * @param event The event is the release.
             */
            @Override
            public void mouseReleased(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1) {
                    return;
                }
                if (pressZone == 1 && pictureArrow().contains(event.getPoint())) {
                    pressUpper();
                } else if (pressZone == 2 && inspectorArrow().contains(event.getPoint())) {
                    pressLower();
                } else if (pressZone == 3 && dragged) {
                    tell();
                } else {
                    // A release that matched no zone leaves the pane untold.
                }
                pressZone = 0;
                dragged = false;
            }

            /**
             * The method clears a hot arrow when the pointer leaves.
             * When neither arrow is hot, it returns and does not repaint.
             * Otherwise both hot flags are cleared and the bar repaints.
             * The share is not changed.
             *
             * @param event The event is the exit.
             */
            @Override
            public void mouseExited(MouseEvent event) {
                if (hotPicture || hotInspector) {
                    hotPicture = false;
                    hotInspector = false;
                    repaint();
                }
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            /**
             * The method drags the bar body.
             * A press that was not zone 3 returns and does not move the share.
             * The drag flag is set. The horizontal screen delta is applied, then the press x becomes the new screen x.
             * An arrow press is left alone.
             *
             * @param event The event is the drag.
             */
            @Override
            public void mouseDragged(MouseEvent event) {
                if (pressZone != 3) {
                    return;
                }
                dragged = true;
                int dx = event.getXOnScreen() - pressX;
                pressX = event.getXOnScreen();
                dragBy(dx);
            }

            /**
             * The method tracks which arrow is under the pointer.
             * The picture arrow and the inspector arrow are tested.
             * When either hot flag changed, both flags are stored and the bar repaints.
             * A hot arrow sets the hand cursor. A clear bar sets the east-west resize cursor.
             * The share is not changed.
             *
             * @param event The event is the move.
             */
            @Override
            public void mouseMoved(MouseEvent event) {
                boolean picture = pictureArrow().contains(event.getPoint());
                boolean inspector = inspectorArrow().contains(event.getPoint());
                if (picture != hotPicture || inspector != hotInspector) {
                    hotPicture = picture;
                    hotInspector = inspector;
                    repaint();
                }
                if (picture || inspector) {
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                } else {
                    setCursor(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR));
                }
            }
        });
    }

    /**
     * The method returns the bar width.
     * The value is the fixed breadth of 11. The share is not read and the pane is not laid out.
     *
     * @return The return value is that width in pixels.
     */
    public int breadth() {
        return BREADTH;
    }

    /**
     * The method returns the picture's share of the open width.
     * The stored ratio is read. It is not clamped again and it is not written.
     *
     * @return The return value is that share, from 0 through 1.
     */
    public double share() {
        return ratio;
    }

    /**
     * The method returns the share in parts per thousand.
     * The ratio is multiplied by 1000 and rounded to an int.
     * A value below 0 returns 0. A value above 1000 returns 1000.
     * The ratio is not written.
     *
     * @return The return value is that count, from 0 through 1000.
     */
    public int perMille() {
        int value = (int) Math.round(ratio * 1000.0);
        if (value < 0) {
            return 0;
        }
        if (value > 1000) {
            return 1000;
        }
        return value;
    }

    /**
     * The method returns no shell key.
     * The result is null. The share is not read and no preference is written.
     *
     * @return The return value is null.
     */
    public String shellKey() {
        return null;
    }

    /**
     * The method returns the bar fill.
     * The color is the fixed fill. The component background is not read again.
     *
     * @return The return value is that color.
     */
    public Color fillColor() {
        return FILL;
    }

    /**
     * The method returns the bar edge.
     * The color is the fixed edge. Nothing is painted.
     *
     * @return The return value is that color.
     */
    public Color edgeColor() {
        return EDGE;
    }

    /**
     * The method reports whether the picture share is closed.
     * A ratio at or below 0 returns true. Any larger ratio returns false.
     * The ratio is not written.
     *
     * @return The return value is true when the picture is hidden.
     */
    public boolean pictureHidden() {
        return ratio <= 0.0;
    }

    /**
     * The method reports whether the inspector share is closed.
     * A ratio at or above 1 returns true. Any smaller ratio returns false.
     * The ratio is not written.
     *
     * @return The return value is true when the inspector is hidden.
     */
    public boolean inspectorHidden() {
        return ratio >= 1.0;
    }

    /**
     * The method stores a share for one measured span.
     * A span below 1 does not write. The ratio, the parked share, and the last span stay.
     * Any other span clamps the parts per thousand to 0 through 1000.
     * The ratio becomes that count divided by 1000. The bar then settles.
     * The pane is not told. The last span is not changed.
     *
     * @param span The width the caller measured.
     * @param nextPerMille The share to store, from 0 through 1000. A value outside that range is clamped.
     */
    public void move(int span, int nextPerMille) {
        if (span < 1) {
            return;
        }
        int stored = nextPerMille;
        if (stored < 0) {
            stored = 0;
        }
        if (stored > 1000) {
            stored = 1000;
        }
        ratio = stored / 1000.0;
        settle();
    }

    /**
     * The method stores a share the operator already set.
     * The parts per thousand are clamped to 0 through 1000.
     * The ratio becomes that count divided by 1000, and the last span is cleared to -1.
     * The bar then settles. The saver is not called and the pane is not told.
     * The next layout uses this share.
     *
     * @param nextPerMille The share is from 0 through 1000. A value outside that range is clamped.
     */
    public void recall(int nextPerMille) {
        int stored = nextPerMille;
        if (stored < 0) {
            stored = 0;
        }
        if (stored > 1000) {
            stored = 1000;
        }
        ratio = stored / 1000.0;
        lastSpan = -1;
        settle();
    }

    /**
     * The method handles the picture arrow.
     * A ratio at or above 1 restores the parked share and clears the parked flag.
     * A ratio already at or below 0 stays at 0.
     * Any open share is parked, the parked flag is set, and the ratio becomes 0, hiding the picture.
     * The bar then settles and the pane is told. The inspector arrow is not this path.
     */
    public void pressUpper() {
        if (ratio >= 1.0) {
            ratio = restoreShare();
            parkedHeld = false;
        } else if (ratio <= 0.0) {
            ratio = 0.0;
        } else {
            parked = ratio;
            parkedHeld = true;
            ratio = 0.0;
        }
        note();
    }

    /**
     * The method handles the inspector arrow.
     * A ratio at or below 0 restores the parked share and clears the parked flag.
     * A ratio already at or above 1 stays at 1.
     * Any open share is parked, the parked flag is set, and the ratio becomes 1, hiding the inspector.
     * The bar then settles and the pane is told. The picture arrow is not this path.
     */
    public void pressLower() {
        if (ratio <= 0.0) {
            ratio = restoreShare();
            parkedHeld = false;
        } else if (ratio >= 1.0) {
            ratio = 1.0;
        } else {
            parked = ratio;
            parkedHeld = true;
            ratio = 1.0;
        }
        note();
    }

    /**
     * The method returns the picture width for one host width.
     * The span is the host width minus the bar breadth, and a negative span is read as 0.
     * When a previous span is known and this span differs, an open share on a positive span is reseated.
     * The old picture width is kept, and 72 percent of the extra width is added to it.
     * That width is clamped to at least 1 and at most one less than the span, then stored as the new ratio.
     * A closed side keeps its share. The first call, or a repeated span, only records the span.
     * The picture width is the span times the ratio, rounded. A non-positive span returns 0.
     * A width below 0 returns 0. A width past the span returns the span.
     * The pane is not told.
     *
     * @param hostWidth The host width is the row width in pixels.
     * @return The return value is the picture width.
     */
    int pictureEdge(int hostWidth) {
        int span = hostWidth - BREADTH;
        if (span < 0) {
            span = 0;
        }
        if (lastSpan >= 0 && span != lastSpan) {
            if (ratio > 0.0 && ratio < 1.0 && lastSpan > 0 && span > 0) {
                int oldLeft = (int) Math.round(lastSpan * ratio);
                int extra = span - lastSpan;
                int neu = oldLeft + (int) Math.round(extra * WEIGHT);
                if (neu < 1) {
                    neu = 1;
                }
                if (neu > span - 1) {
                    neu = span - 1;
                }
                ratio = neu / (double) span;
            }
            lastSpan = span;
        } else {
            lastSpan = span;
        }
        int left = span <= 0 ? 0 : (int) Math.round(span * ratio);
        if (left < 0) {
            return 0;
        }
        if (left > span) {
            return span;
        }
        return left;
    }

    /**
     * The method returns the tooltip for one point.
     * A null event returns null.
     * A point in the picture arrow says the picture hides and the inspector takes the width.
     * A point in the inspector arrow says the inspector hides and the picture takes the width.
     * Any other point says the bar is dragged and the two sides share the width.
     * The share is not changed.
     *
     * @param event The event is the point, or null.
     * @return The return value is that text, or null when the event is null.
     */
    @Override
    public String getToolTipText(MouseEvent event) {
        if (event == null) {
            return null;
        }
        if (pictureArrow().contains(event.getPoint())) {
            return "Hide the picture. The inspector takes the width.";
        }
        if (inspectorArrow().contains(event.getPoint())) {
            return "Hide the inspector. The picture takes the width.";
        }
        return "Drag the bar. The picture and the inspector share the width.";
    }

    /**
     * The method returns the preferred size of the bar.
     * The width is the fixed breadth. The height is 160.
     * The parent is not measured and the share is not read.
     *
     * @return The return value is that size.
     */
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(BREADTH, 160);
    }

    /**
     * The method returns the minimum size of the bar.
     * The width is the fixed breadth. The height is 32.
     * The parent is not measured and the share is not read.
     *
     * @return The return value is that size.
     */
    @Override
    public Dimension getMinimumSize() {
        return new Dimension(BREADTH, 32);
    }

    /**
     * The method returns the maximum size of the bar.
     * The width stays the fixed breadth. The height is the largest int.
     * The share is not read.
     *
     * @return The return value is that size.
     */
    @Override
    public Dimension getMaximumSize() {
        return new Dimension(BREADTH, Integer.MAX_VALUE);
    }

    /**
     * The method paints the bar and the two arrows.
     * A copy of the graphics is taken and antialiasing is turned on.
     * The fill covers the component, then a one-pixel edge is drawn inset by the last pixel.
     * The picture arrow is painted pointing left. The inspector arrow is painted pointing right.
     * Each arrow uses its hot flag. The graphics copy is disposed. The share is not changed.
     *
     * @param graphics The graphics Swing passed for this bar.
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            g2.setColor(FILL);
            g2.fillRect(0, 0, width, height);
            g2.setColor(EDGE);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRect(0, 0, width - 1, height - 1);
            paintArrow(g2, pictureArrow(), true, hotPicture);
            paintArrow(g2, inspectorArrow(), false, hotInspector);
        } finally {
            g2.dispose();
        }
    }

    /**
     * The method moves the share by one horizontal delta.
     * A parent span below 1 returns and the ratio stays.
     * The delta is divided by that span and added to the ratio, then clamped to 0 through 1.
     * A rounded picture width at or below 0 sets the ratio to 0.
     * A rounded picture width at or past the span sets the ratio to 1.
     * The bar then settles. The pane is not told until the drag is released.
     *
     * @param dx The dx is the horizontal move in screen pixels.
     */
    private void dragBy(int dx) {
        int span = openSpan();
        if (span < 1) {
            return;
        }
        ratio = clampShare(ratio + (dx / (double) span));
        int left = (int) Math.round(span * ratio);
        if (left <= 0) {
            ratio = 0.0;
        }
        if (left >= span) {
            ratio = 1.0;
        }
        settle();
    }

    /**
     * The method returns the share an arrow should reopen.
     * A parked flag with a parked share strictly between 0 and 1 returns that parked share.
     * Any other case returns 72 percent. The ratio is not written.
     *
     * @return The return value is that share.
     */
    private double restoreShare() {
        if (parkedHeld && parked > 0.0 && parked < 1.0) {
            return parked;
        }
        return WEIGHT;
    }

    /**
     * The method asks the row to lay out again.
     * The bar repaints. When a parent is present, that parent revalidates and repaints.
     * When the parent is absent and the pane is present, the pane revalidates.
     * The ratio is not changed and the pane is not told.
     */
    private void settle() {
        repaint();
        if (getParent() != null) {
            getParent().revalidate();
            getParent().repaint();
        } else if (pane != null) {
            pane.revalidate();
        }
    }

    /**
     * The method settles the bar and tells the pane.
     * Settle runs first. Tell runs second. The ratio is not changed here.
     * A recalled share does not call this method.
     */
    private void note() {
        settle();
        tell();
    }

    /**
     * The method tells the pane that the divider moved.
     * A null pane returns. Any other pane receives {@link GraphPane#noteDivider()}.
     * The ratio is not changed.
     */
    private void tell() {
        if (pane != null) {
            pane.noteDivider();
        }
    }

    /**
     * The method returns the width the two sides can share.
     * A missing parent returns 0. Otherwise the span is the parent width minus the bar breadth.
     * A negative span returns 0. The ratio is not read.
     *
     * @return The return value is that span in pixels.
     */
    private int openSpan() {
        if (getParent() == null) {
            return 0;
        }
        int span = getParent().getWidth() - BREADTH;
        if (span < 0) {
            return 0;
        }
        return span;
    }

    /**
     * The method returns the picture arrow's rectangle.
     * The upper arrow is requested. A new rectangle is built. The share is not read.
     *
     * @return The return value is that rectangle.
     */
    private Rectangle pictureArrow() {
        return arrowAt(true);
    }

    /**
     * The method returns the inspector arrow's rectangle.
     * The lower arrow is requested. A new rectangle is built. The share is not read.
     *
     * @return The return value is that rectangle.
     */
    private Rectangle inspectorArrow() {
        return arrowAt(false);
    }

    /**
     * The method builds one arrow rectangle around the vertical center.
     * The arrow width is the component width, capped at the bar breadth, and at least 1.
     * The step is the arrow height plus the gap, divided by 2.
     * An upper arrow sits that step above the center. A lower arrow sits that step below the center.
     * The height is the fixed arrow height. The share is not read.
     *
     * @param upper The upper flag selects the picture arrow. False selects the inspector arrow.
     * @return The return value is that rectangle.
     */
    private Rectangle arrowAt(boolean upper) {
        int width = getWidth();
        int height = getHeight();
        int arrowWidth = width;
        if (arrowWidth > BREADTH) {
            arrowWidth = BREADTH;
        }
        if (arrowWidth < 1) {
            arrowWidth = 1;
        }
        int step = (ARROW_H + ARROW_GAP) / 2;
        int centerX = width / 2;
        int centerY = height / 2;
        int x = centerX - (arrowWidth / 2);
        int y;
        if (upper) {
            y = centerY - step - (ARROW_H / 2);
        } else {
            y = centerY + step - (ARROW_H / 2);
        }
        return new Rectangle(x, y, arrowWidth, ARROW_H);
    }

    /**
     * The method paints one arrow button.
     * A rectangle narrower than 2 or shorter than 2 returns and draws nothing.
     * A round rectangle with an arc of 4 is filled with the hot color or the idle color.
     * A one-pixel edge is stroked around it.
     * A left-pointing triangle uses the left inset as its tip. A right-pointing triangle uses the right inset as its tip.
     * The icon color fills that triangle. The share is not changed.
     *
     * @param g2 The g2 is the graphics copy already created for this paint.
     * @param rect The rect is the arrow bounds.
     * @param pointsLeft The pointsLeft flag selects the picture arrow.
     * @param hot The hot flag selects the hot fill.
     */
    private void paintArrow(Graphics2D g2, Rectangle rect, boolean pointsLeft, boolean hot) {
        if (rect.width < 2 || rect.height < 2) {
            return;
        }
        RoundRectangle2D box = new RoundRectangle2D.Double(
                rect.x, rect.y, rect.width, rect.height, 4, 4);
        if (hot) {
            g2.setColor(ARROW_HOT);
        } else {
            g2.setColor(ARROW_FILL);
        }
        g2.fill(box);
        g2.setColor(ARROW_EDGE);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(box);
        int left = rect.x + ARROW_INSET;
        int top = rect.y + ARROW_INSET;
        int right = rect.x + rect.width - ARROW_INSET;
        int bottom = rect.y + rect.height - ARROW_INSET;
        int mid = (top + bottom) / 2;
        int[] xs;
        int[] ys;
        if (pointsLeft) {
            xs = new int[] {left, right, right};
            ys = new int[] {mid, bottom, top};
        } else {
            xs = new int[] {left, right, left};
            ys = new int[] {top, mid, bottom};
        }
        g2.setColor(ARROW_ICON);
        g2.fillPolygon(xs, ys, 3);
    }

    /**
     * The method clamps a share to the closed unit interval.
     * A value below 0 returns 0. A value above 1 returns 1. Any other value returns itself.
     * No field is written.
     *
     * @param value The value is the candidate share.
     * @return The return value is that clamped share.
     */
    private static double clampShare(double value) {
        if (value < 0.0) {
            return 0.0;
        }
        if (value > 1.0) {
            return 1.0;
        }
        return value;
    }
}
/*****************************************************************************************
 * End of Class: GraphDivider.java 122026
 ****************************************************************************************/

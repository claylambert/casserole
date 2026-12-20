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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;

import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * The first plate is the portal plus one viewport of margin.
 * A wheel inside that margin does not ask. A shift that leaves asks once.
 * A later repaint still asks. The inspector draws the rows inside the clip.
 * The window stayed closed.
 *
 * @author clayl (2026-12-12)
 */
class GraphPortalPlateTest {

    /**
     * The first plate covers the portal plus one viewport of margin, and the canvas is larger.
     * The caller is not the event thread. The view is seated at the origin, then the picture is measured.
     * Measure adds plate paints, and the plate is posted.
     * The canvas is more than four viewports wide and more than four viewports high.
     * The plate span is at most three viewports on each side, and it is smaller than the canvas.
     * The plate origin is at or before the view, and the plate covers the view.
     * The test does not turn the wheel and does not open a window.
     */
    @Test
    void theFirstPlateIsThePortalPlusOneViewport() {
        Seat seat = wideSeat();
        assertFalse(EventQueue.isDispatchThread());
        seatOrigin(seat);
        int before = seat.picture.platePaints();
        seat.picture.measure(seat.model);
        assertTrue(seat.picture.platePaints() > before);
        assertTrue(seat.picture.platePosted());
        int viewWide = seat.port.getWidth();
        int viewHigh = seat.port.getHeight();
        assertTrue(seat.picture.getWidth() > viewWide * 4, "canvas " + seat.picture.getWidth());
        assertTrue(seat.picture.getHeight() > viewHigh * 4, "canvas " + seat.picture.getHeight());
        assertTrue(seat.picture.plateSpanWide() <= viewWide * 3, "plate wide " + seat.picture.plateSpanWide());
        assertTrue(seat.picture.plateSpanHigh() <= viewHigh * 3, "plate high " + seat.picture.plateSpanHigh());
        assertTrue(seat.picture.plateSpanWide() < seat.picture.getWidth());
        assertTrue(seat.picture.plateSpanHigh() < seat.picture.getHeight());
        assertTrue(seat.picture.plateOriginX() <= seat.port.getViewPosition().x);
        assertTrue(seat.picture.plateOriginY() <= seat.port.getViewPosition().y);
        assertTrue(seat.picture.plateOriginX() + seat.picture.plateSpanWide()
                >= seat.port.getViewPosition().x + viewWide);
        assertTrue(seat.picture.plateOriginY() + seat.picture.plateSpanHigh()
                >= seat.port.getViewPosition().y + viewHigh);
    }

    /**
     * A wheel that stays inside the margin does not ask, and a later repaint does.
     * The plate is seated at the origin. The ask count and the paint count are recorded.
     * One notch leaves the view position's y above three.
     * The ask count and the paint count stay.
     * A repaint adds one ask.
     * The test does not open a window.
     */
    @Test
    void aWheelInsideTheMarginDoesNotAsk() {
        Seat seat = plateAtOrigin();
        int asks = seat.picture.plateAsks();
        int paints = seat.picture.platePaints();
        seat.picture.dispatchEvent(wheel(seat.picture, 1));
        assertTrue(seat.port.getViewPosition().y > 3, "moved " + seat.port.getViewPosition().y);
        assertEquals(asks, seat.picture.plateAsks(), "a wheel inside the margin does not ask");
        assertEquals(paints, seat.picture.platePaints(), "a wheel does not paint");
        seat.picture.repaint();
        assertEquals(asks + 1, seat.picture.plateAsks(), "a repaint still asks");
    }

    /**
     * A wheel that leaves the plate asks once, and the next notch does not ask again.
     * The plate is seated at the origin.
     * A rotation of 40 puts the bottom of the view past the plate.
     * The ask count grows by one.
     * A following rotation of one leaves that count.
     * The test does not open a window.
     */
    @Test
    void aShiftThatLeavesTheMarginAsksOnce() {
        Seat seat = plateAtOrigin();
        int asks = seat.picture.plateAsks();
        seat.picture.dispatchEvent(wheel(seat.picture, 40));
        assertTrue(seat.port.getViewPosition().y + seat.port.getHeight()
                > seat.picture.plateOriginY() + seat.picture.plateSpanHigh(),
                "left the plate");
        assertEquals(asks + 1, seat.picture.plateAsks(), "one ask");
        int held = seat.picture.plateAsks();
        seat.picture.dispatchEvent(wheel(seat.picture, 1));
        assertEquals(held, seat.picture.plateAsks(), "the next step does not ask again");
    }

    /**
     * A thumb drag asks while the thumb is adjusting, and the lift keeps that plate.
     * The plate is seated at the origin. The vertical bar is marked adjusting.
     * The value moves by 30, and the picture is repainted three times.
     * The value has moved, and the ask count has grown.
     * Clearing the adjusting flag does not drop the ask count.
     * The horizontal bar is not moved. The test does not open a window.
     */
    @Test
    void aThumbDragAsksWhileTheThumbMoves() {
        Seat seat = plateAtOrigin();
        JScrollPane scroll = (JScrollPane) seat.port.getParent();
        JScrollBar vertical = scroll.getVerticalScrollBar();
        int asks = seat.picture.plateAsks();
        vertical.setValueIsAdjusting(true);
        vertical.setValue(vertical.getValue() + 30);
        seat.picture.repaint();
        seat.picture.repaint();
        seat.picture.repaint();
        assertTrue(vertical.getValue() > 3, "moved " + vertical.getValue());
        assertTrue(seat.picture.plateAsks() > asks, "a drag asks while the thumb moves");
        int during = seat.picture.plateAsks();
        vertical.setValueIsAdjusting(false);
        assertTrue(seat.picture.plateAsks() >= during, "the lift keeps the latest plate");
    }

    /**
     * The inspector's preferred height follows the intent count, and a clip draws one row.
     * The model holds forty intents. The row step is 26.
     * The preferred height is the larger of 240 and 8 plus forty steps.
     * The inspector is sized to that preference.
     * Paint is clipped to row 5. One row is drawn.
     * The test does not open a window.
     */
    @Test
    void theInspectorHeightsTheIntentCountAndDrawsTheClip() {
        GraphModel model = new GraphModel("inspect-clip");
        for (int i = 0; i < 40; i++) {
            model.addIntent("intent-" + i);
        }
        GraphPane pane = new GraphPane(model);
        GraphInspector inspector = pane.inspector();
        int step = 26;
        Dimension pref = inspector.getPreferredSize();
        assertEquals(Math.max(240, 8 + 40 * step), pref.height);
        inspector.setSize(pref);
        BufferedImage image = new BufferedImage(pref.width, pref.height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            int row = 5;
            graphics.setClip(0, 4 + row * step, pref.width, step - 6);
            inspector.paintComponent(graphics);
        } finally {
            graphics.dispose();
        }
        assertEquals(1, inspector.rowsDrawn());
    }

    /**
     * The method puts the view at the origin after the layout queue has run.
     * The view is first seated at 4000, 3000, and the scroll is validated.
     * The event queue is flushed. The view and both bars are set to zero.
     * The queue is flushed again, and the view is set to zero once more.
     * The model is not measured.
     *
     * @param seat The seat whose view is put at the origin.
     */
    // A live event thread lays the pane out after the seat and can put the view back.
    // The layout finishes, then the origin is written again.
    private static void seatOrigin(Seat seat) {
        seat.picture.seatView(4000, 3000);
        JScrollPane scroll = (JScrollPane) seat.port.getParent();
        scroll.validate();
        flushSwing();
        seat.port.setViewPosition(new Point(0, 0));
        scroll.getHorizontalScrollBar().setValue(0);
        scroll.getVerticalScrollBar().setValue(0);
        flushSwing();
        seat.port.setViewPosition(new Point(0, 0));
    }

    /**
     * The method waits until an empty task has run on the event thread.
     * An interrupt restores the interrupt status and throws IllegalStateException.
     * An invocation failure throws IllegalStateException.
     * The picture is not touched.
     */
    private static void flushSwing() {
        try {
            SwingUtilities.invokeAndWait(() -> {
            });
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        } catch (InvocationTargetException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * The method seats a wide picture at the origin and measures it.
     * The plate is posted. The plate height is at most three viewports.
     * The picture is taller than four viewports.
     * The test does not open a window.
     *
     * @return The seated picture.
     */
    private static Seat plateAtOrigin() {
        Seat seat = wideSeat();
        seatOrigin(seat);
        seat.picture.measure(seat.model);
        assertTrue(seat.picture.platePosted());
        assertTrue(seat.picture.plateSpanHigh() <= seat.port.getHeight() * 3);
        assertTrue(seat.picture.getHeight() > seat.port.getHeight() * 4);
        return seat;
    }

    /**
     * The method builds a pane with house and bird in a scroll of 420 by 300.
     * The port is wider than 40 and taller than 40.
     * The view is not moved and the picture is not measured.
     *
     * @return The wide seat.
     */
    private static Seat wideSeat() {
        GraphModel model = new GraphModel("portal-plate");
        model.addIntent("house");
        model.addIntent("bird");
        GraphPane pane = new GraphPane(model);
        JScrollPane scroll = pane.canvasScroll();
        GraphPicture picture = pane.picture();
        scroll.setSize(420, 300);
        scroll.doLayout();
        JViewport port = scroll.getViewport();
        assertTrue(port.getWidth() > 40, "port wide " + port.getWidth());
        assertTrue(port.getHeight() > 40, "port high " + port.getHeight());
        return new Seat(model, picture, port);
    }

    /**
     * The method builds a unit wheel event and does not dispatch it.
     * The point is 30, 30. The scroll amount is 3. No modifier is set.
     *
     * @param picture The picture is the event source.
     * @param rotation The rotation is the wheel notches.
     * @return The event.
     */
    private static MouseWheelEvent wheel(GraphPicture picture, int rotation) {
        return new MouseWheelEvent(picture, MouseWheelEvent.MOUSE_WHEEL, System.currentTimeMillis(), 0,
                30, 30, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, rotation);
    }

    private static final class Seat {
        private final GraphModel model;
        private final GraphPicture picture;
        private final JViewport port;

        /**
         * The constructor stores the model, the picture, and the viewport.
         * It does not scroll.
         *
         * @param model The model is the graph.
         * @param picture The picture is the canvas.
         * @param port The port is the viewport.
         */
        private Seat(GraphModel model, GraphPicture picture, JViewport port) {
            this.model = model;
            this.picture = picture;
            this.port = port;
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphPortalPlateTest.java 122026
 ****************************************************************************************/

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

    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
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

    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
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

    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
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

    // @aa-sdd L40 aetheris-plan-f-464.001.md FINESSE:f-464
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

    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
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

    private static Seat plateAtOrigin() {
        Seat seat = wideSeat();
        seatOrigin(seat);
        seat.picture.measure(seat.model);
        assertTrue(seat.picture.platePosted());
        assertTrue(seat.picture.plateSpanHigh() <= seat.port.getHeight() * 3);
        assertTrue(seat.picture.getHeight() > seat.port.getHeight() * 4);
        return seat;
    }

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

    private static MouseWheelEvent wheel(GraphPicture picture, int rotation) {
        return new MouseWheelEvent(picture, MouseWheelEvent.MOUSE_WHEEL, System.currentTimeMillis(), 0,
                30, 30, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, rotation);
    }

    private static final class Seat {
        private final GraphModel model;
        private final GraphPicture picture;
        private final JViewport port;

        private Seat(GraphModel model, GraphPicture picture, JViewport port) {
            this.model = model;
            this.picture = picture;
            this.port = port;
        }
    }
}

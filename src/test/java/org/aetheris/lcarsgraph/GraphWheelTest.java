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

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.MouseWheelEvent;

import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.event.ChangeListener;

import org.junit.jupiter.api.Test;

/**
 * A wheel writes the scroll bar the way a thumb drag writes it.
 * One notch moves one eighth of the visible span.
 * The write is one value.
 * The plate is not asked.
 * A later repaint still asks.
 * Shift writes the horizontal bar.
 * A block wheel writes one visible span.
 * The window stayed closed.
 *
 * @author clayl (2026-12-12)
 */
class GraphWheelTest {

    // @aa-sdd L40 aetheris-plan-f-431.001.md FINESSE:f-431
    @Test
    void aWheelWritesTheBarTheWayADragDoes() {
        Seat seat = seat();
        JScrollBar vertical = seat.scroll.getVerticalScrollBar();
        int step = unitStep(vertical);
        assertTrue(step > 3, "step " + step);
        int jumps = countJumps(vertical, () -> seat.picture.dispatchEvent(wheel(seat.picture, 1, 0,
                MouseWheelEvent.WHEEL_UNIT_SCROLL)));
        assertEquals(1, jumps, "one write");
        assertEquals(step, vertical.getValue());
        assertEquals(step, seat.port.getViewPosition().y);
        assertEquals(0, seat.port.getViewPosition().x);
        int held = vertical.getValue();
        int back = countJumps(vertical, () -> seat.picture.dispatchEvent(wheel(seat.picture, -1, 0,
                MouseWheelEvent.WHEEL_UNIT_SCROLL)));
        assertEquals(1, back, "one write back");
        assertEquals(held - step, vertical.getValue());
        assertEquals(0, seat.scroll.getHorizontalScrollBar().getValue());
    }

    // @aa-sdd L40 aetheris-plan-f-431.001.md FINESSE:f-431
    @Test
    void aShiftWheelWritesTheHorizontalBar() {
        Seat seat = seat();
        JScrollBar horizontal = seat.scroll.getHorizontalScrollBar();
        JScrollBar vertical = seat.scroll.getVerticalScrollBar();
        int step = unitStep(horizontal);
        assertTrue(step > 3, "step " + step);
        int jumps = countJumps(horizontal, () -> seat.scroll.dispatchEvent(wheel(seat.scroll, 1,
                InputEvent.SHIFT_DOWN_MASK, MouseWheelEvent.WHEEL_UNIT_SCROLL)));
        assertEquals(1, jumps, "one write");
        assertEquals(step, horizontal.getValue());
        assertEquals(step, seat.port.getViewPosition().x);
        assertEquals(0, vertical.getValue());
    }

    // @aa-sdd L40 aetheris-plan-f-431.001.md FINESSE:f-431
    @Test
    void aBlockWheelWritesOnePortal() {
        Seat seat = seat();
        JScrollBar vertical = seat.scroll.getVerticalScrollBar();
        int portal = vertical.getVisibleAmount();
        assertTrue(portal > 16, "portal " + portal);
        int jumps = countJumps(vertical, () -> seat.picture.dispatchEvent(wheel(seat.picture, 1, 0,
                MouseWheelEvent.WHEEL_BLOCK_SCROLL)));
        assertEquals(1, jumps, "one write");
        assertEquals(portal, vertical.getValue());
        assertEquals(portal, seat.port.getViewPosition().y);
    }

    // @aa-sdd L40 aetheris-plan-f-431.001.md FINESSE:f-431
    @Test
    void aWheelLeavesThePlate() {
        Seat seat = seat();
        seat.picture.paintPlate(seat.picture.getWidth(), seat.picture.getHeight());
        assertTrue(seat.picture.platePosted());
        int asks = seat.picture.plateAsks();
        int paints = seat.picture.platePaints();
        JScrollBar vertical = seat.scroll.getVerticalScrollBar();
        vertical.getModel().addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(javax.swing.event.ChangeEvent event) {
                seat.picture.repaint();
            }
        });
        seat.picture.dispatchEvent(wheel(seat.picture, 1, 0, MouseWheelEvent.WHEEL_UNIT_SCROLL));
        assertTrue(vertical.getValue() > 3, "moved " + vertical.getValue());
        assertEquals(asks, seat.picture.plateAsks(), "a wheel does not ask");
        assertEquals(paints, seat.picture.platePaints(), "a wheel does not paint");
        seat.picture.repaint();
        assertEquals(asks + 1, seat.picture.plateAsks(), "a repaint still asks");
    }

    private static int countJumps(JScrollBar bar, Runnable move) {
        int[] jumps = new int[1];
        int[] held = new int[] {bar.getValue()};
        ChangeListener listener = new ChangeListener() {
            @Override
            public void stateChanged(javax.swing.event.ChangeEvent event) {
                int now = bar.getValue();
                if (now != held[0]) {
                    jumps[0] = jumps[0] + 1;
                    held[0] = now;
                }
            }
        };
        bar.getModel().addChangeListener(listener);
        try {
            move.run();
        } finally {
            bar.getModel().removeChangeListener(listener);
        }
        return jumps[0];
    }

    private static int unitStep(JScrollBar bar) {
        int visible = bar.getVisibleAmount();
        int span = visible / 8;
        if (span < 16) {
            span = 16;
        }
        if (visible > 0 && span > visible) {
            span = visible;
        }
        if (span < 1) {
            span = 1;
        }
        return span;
    }

    private static MouseWheelEvent wheel(Component source, int rotation, int modifiers, int scrollType) {
        return new MouseWheelEvent(source, MouseWheelEvent.MOUSE_WHEEL, System.currentTimeMillis(), modifiers,
                30, 30, 0, false, scrollType, 3, rotation);
    }

    private static Seat seat() {
        GraphModel model = new GraphModel("wheel");
        model.addIntent("house");
        GraphPane pane = new GraphPane(model);
        JScrollPane scroll = pane.canvasScroll();
        GraphPicture picture = pane.picture();
        scroll.setSize(420, 300);
        scroll.doLayout();
        JViewport port = scroll.getViewport();
        port.setViewSize(new Dimension(1600, 1200));
        scroll.getVerticalScrollBar().setVisible(true);
        scroll.getHorizontalScrollBar().setVisible(true);
        assertEquals(JViewport.SIMPLE_SCROLL_MODE, port.getScrollMode());
        assertFalse(scroll.isWheelScrollingEnabled());
        assertEquals(1600, picture.getWidth());
        assertEquals(1200, picture.getHeight());
        assertTrue(port.getHeight() >= 128, "port high " + port.getHeight());
        assertTrue(port.getWidth() >= 128, "port wide " + port.getWidth());
        assertTrue(scroll.getVerticalScrollBar().getMaximum() > port.getHeight() + 16, "vertical room");
        assertTrue(scroll.getHorizontalScrollBar().getMaximum() > port.getWidth() + 16, "horizontal room");
        assertEquals(new Point(0, 0), port.getViewPosition());
        return new Seat(scroll, picture, port);
    }

    private static final class Seat {
        private final JScrollPane scroll;
        private final GraphPicture picture;
        private final JViewport port;

        private Seat(JScrollPane scroll, GraphPicture picture, JViewport port) {
            this.scroll = scroll;
            this.picture = picture;
            this.port = port;
        }
    }
}

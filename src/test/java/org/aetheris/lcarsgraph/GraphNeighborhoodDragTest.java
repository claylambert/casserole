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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;

import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A closer picture lets a ctrl-drag bring a node in from outside the view.
 * A plate seated off the canvas origin paints charcoal.
 * The window stayed closed.
 *
 * @author clayl (2026-12-13)
 */
class GraphNeighborhoodDragTest {

    @Test
    void aNeighborhoodDragBringsTheOutsideNodeIn() throws Exception {
        GraphModel model = new GraphModel("neighborhood-drag");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        model.takeWords("house", "far");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.nudge("far", 4000, 0);
                int houseSeat = pane.layoutX("house");
                int birdSeat = pane.layoutX("bird");
                GraphPicture picture = pane.picture();
                JScrollPane scroll = pane.canvasScroll();
                scroll.setSize(240, 180);
                scroll.doLayout();
                picture.seatZoom(100);
                pane.focusIntent("house");
                scroll.doLayout();
                JViewport port = scroll.getViewport();
                assertTrue(port.getWidth() > 40 && port.getHeight() > 40,
                        "port " + port.getWidth() + "x" + port.getHeight());
                int birdX = picture.screen(picture.spotX("bird"));
                int birdY = picture.screen(picture.spotY("bird"));
                Point view = port.getViewPosition();
                int seenX = birdX - view.x;
                int seenY = birdY - view.y;
                assertTrue(seenX < 0 || seenY < 0 || seenX >= port.getWidth() || seenY >= port.getHeight(),
                        "bird started inside " + seenX + "," + seenY);
                int maxX = Math.max(0, picture.getWidth() - port.getWidth());
                int maxY = Math.max(0, picture.getHeight() - port.getHeight());
                int vx = birdX - port.getWidth() / 2;
                int vy = birdY - port.getHeight() / 2;
                if (vx < 0) {
                    vx = 0;
                }
                if (vy < 0) {
                    vy = 0;
                }
                assertTrue(vx <= maxX && vy <= maxY,
                        "bird " + birdX + "," + birdY + " past " + maxX + "," + maxY
                                + " canvas " + picture.getWidth() + "x" + picture.getHeight());
                Point before = port.getViewPosition();
                drag(picture, 16, 16, 16 - 48, 16 - 36, InputEvent.CTRL_DOWN_MASK);
                Point moved = port.getViewPosition();
                if (moved.equals(before)) {
                    drag(picture, 16, 16, 16 + 48, 16 + 36, InputEvent.CTRL_DOWN_MASK);
                    moved = port.getViewPosition();
                }
                assertTrue(moved.x != before.x || moved.y != before.y,
                        "neighborhood drag stayed " + moved + " from " + before);
                port.setViewPosition(new Point(vx, vy));
                int inX = birdX - port.getViewPosition().x;
                int inY = birdY - port.getViewPosition().y;
                assertTrue(inX >= 0 && inX < port.getWidth() && inY >= 0 && inY < port.getHeight(),
                        "bird " + inX + "," + inY + " port " + port.getWidth() + "x" + port.getHeight());
                assertEquals(houseSeat, pane.layoutX("house"));
                assertEquals(birdSeat, pane.layoutX("bird"));
                assertEquals("house", pane.focusId());
            }
        });
    }

    @Test
    void aScrolledPlatePaintsCharcoal() throws Exception {
        GraphModel model = new GraphModel("charcoal-plate");
        model.addIntent("house");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                GraphPicture picture = pane.picture();
                assertEquals(0x0C0C0C, picture.getBackground().getRGB() & 0xFFFFFF);
                int corner = picture.platePixel(480, 320, 96, 72, 0, 0);
                int inset = picture.platePixel(480, 320, 96, 72, 12, 12);
                assertEquals(0x0C0C0C, corner, "corner " + Integer.toHexString(corner));
                assertNotEquals(0x000000, corner);
                assertNotEquals(0x000000, inset);
                int grown = picture.componentPixel(900, 700, 700, 500);
                int plateCorner = picture.componentPixel(900, 700, 40, 30);
                assertEquals(0x0C0C0C, grown, "grown " + Integer.toHexString(grown));
                assertEquals(0x0C0C0C, plateCorner, "plate " + Integer.toHexString(plateCorner));
            }
        });
    }

    private static void drag(GraphPicture picture, int x0, int y0, int x1, int y1, int modifiers) {
        long when = System.currentTimeMillis();
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_PRESSED, when, x0, y0, modifiers));
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_DRAGGED, when, x1, y1, modifiers));
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_RELEASED, when, x1, y1, modifiers));
    }

    private static MouseEvent pointer(
            GraphPicture picture, int id, long when, int x, int y, int modifiers) {
        return new MouseEvent(picture, id, when, modifiers, x, y, 1, false, MouseEvent.BUTTON1);
    }

    private static GraphPane pane(final GraphModel model) throws Exception {
        final GraphPane[] held = new GraphPane[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                held[0] = new GraphPane(model);
            }
        });
        return held[0];
    }
}

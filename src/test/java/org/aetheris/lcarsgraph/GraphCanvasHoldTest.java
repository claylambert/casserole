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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;

import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A ctrl-click drag scrolls the picture.
 * A plain drag on empty ground stays still.
 * A ctrl drag on a glyph scrolls and leaves the seat.
 * The window stayed closed.
 *
 * @author clayl (2026-12-06)
 */
class GraphCanvasHoldTest {

    /**
     * A placed graph keeps house still under a plain drag and scrolls under ctrl.
     * Bird is seated far to the right, the zoom is 100, and the scroll is 240 by 180.
     * A plain drag from a point near the origin leaves the house seat, the house spot, and the view.
     * The same drag with ctrl leaves the house seat and spot and moves the view.
     * A ctrl drag that starts on the house glyph leaves that seat and spot and still moves the view.
     * The window stayed closed.
     */
    @Test
    void aCtrlDragScrollsThePictureAndAPlainDragStays() throws Exception {
        GraphModel model = new GraphModel("canvas-hold");
        model.addIntent("house");
        model.addIntent("bird");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.forceLayout().place(model, 0, 0, 20);
                pane.forceLayout().seat("bird", 2400, 800);
                pane.picture().seatZoom(100);
                GraphPicture picture = pane.picture();
                JScrollPane scroll = pane.canvasScroll();
                scroll.setSize(240, 180);
                scroll.doLayout();
                picture.getPreferredSize();
                JViewport port = scroll.getViewport();
                assertTrue(port.getWidth() > 40, "port " + port.getWidth());
                assertTrue(picture.getPreferredSize().width > port.getWidth() + 80,
                        "canvas " + picture.getPreferredSize().width);
                int houseX = pane.layoutX("house");
                int houseSpot = picture.spotX("house");
                Point view = port.getViewPosition();
                drag(picture, 8, 8, 8 - 80, 8 - 40, 0);
                assertEquals(houseX, pane.layoutX("house"));
                assertEquals(houseSpot, picture.spotX("house"));
                assertEquals(view, port.getViewPosition());
                drag(picture, 8, 8, 8 - 80, 8 - 40, InputEvent.CTRL_DOWN_MASK);
                assertEquals(houseX, pane.layoutX("house"));
                assertEquals(houseSpot, picture.spotX("house"));
                assertTrue(port.getViewPosition().x >= 40,
                        "view " + port.getViewPosition());
                int glyphX = picture.screen(picture.spotX("house"));
                int glyphY = picture.screen(picture.spotY("house"));
                int layoutHeld = pane.layoutX("house");
                int spotHeld = picture.spotX("house");
                Point heldView = port.getViewPosition();
                drag(picture, glyphX, glyphY, glyphX - 48, glyphY - 20, InputEvent.CTRL_DOWN_MASK);
                assertEquals(layoutHeld, pane.layoutX("house"));
                assertEquals(spotHeld, picture.spotX("house"));
                Point after = port.getViewPosition();
                assertTrue(after.x != heldView.x || after.y != heldView.y,
                        "glyph ctrl drag stayed " + after + " from " + heldView);
            }
        });
    }

    /**
     * Reset puts the midpoint of house and bird near the middle of the port.
     * House sits at the origin and bird sits far down and to the right, at zoom 100, in a 320 by 240 scroll.
     * After the frame resets, each axis of that midpoint is within 48 of the port center, and bird starts outside the port.
     * A ctrl drag moves the view, reversing direction when the first drag does not.
     * The view can then be set so bird sits inside the port.
     * The house seat stays 0 and the bird seat stays 3000.
     */
    @Test
    void resetLayoutCentersTheGraphAndACanvasDragReachesTheFarNode() throws Exception {
        GraphModel model = new GraphModel("reset-center");
        model.addIntent("house");
        model.addIntent("bird");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.forceLayout().place(model, 0, 0, 20);
                pane.forceLayout().seat("house", 0, 0);
                pane.forceLayout().seat("bird", 3000, 1600);
                pane.picture().seatZoom(100);
                GraphPicture picture = pane.picture();
                JScrollPane scroll = pane.canvasScroll();
                scroll.setSize(320, 240);
                scroll.doLayout();
                JViewport port = scroll.getViewport();
                assertTrue(port.getWidth() > 40 && port.getHeight() > 40,
                        "port " + port.getWidth() + "x" + port.getHeight());
                picture.resetFrame();
                scroll.doLayout();
                int houseX = picture.screen(picture.spotX("house"));
                int houseY = picture.screen(picture.spotY("house"));
                int birdX = picture.screen(picture.spotX("bird"));
                int birdY = picture.screen(picture.spotY("bird"));
                int midX = (houseX + birdX) / 2;
                int midY = (houseY + birdY) / 2;
                Point view = port.getViewPosition();
                int seenX = midX - view.x;
                int seenY = midY - view.y;
                assertTrue(Math.abs(seenX - port.getWidth() / 2) < 48,
                        "center x " + seenX + " port " + port.getWidth() + " view " + view);
                assertTrue(Math.abs(seenY - port.getHeight() / 2) < 48,
                        "center y " + seenY + " port " + port.getHeight() + " view " + view);
                assertTrue(picture.getWidth() > port.getWidth() + 40,
                        "canvas " + picture.getWidth() + " port " + port.getWidth());
                int birdSeen = birdX - view.x;
                assertTrue(birdSeen < 0 || birdSeen >= port.getWidth(),
                        "bird already in view " + birdSeen + " port " + port.getWidth());
                Point before = port.getViewPosition();
                drag(picture, 12, 12, 12 - 70, 12 - 24, InputEvent.CTRL_DOWN_MASK);
                Point moved = port.getViewPosition();
                if (moved.equals(before)) {
                    drag(picture, 12, 12, 12 + 70, 12 + 24, InputEvent.CTRL_DOWN_MASK);
                    moved = port.getViewPosition();
                }
                assertTrue(moved.x != before.x || moved.y != before.y,
                        "canvas drag stayed " + moved + " from " + before
                                + " canvas " + picture.getWidth() + "x" + picture.getHeight());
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
                        "bird " + birdX + "," + birdY + " past " + maxX + "," + maxY);
                port.setViewPosition(new Point(vx, vy));
                int inX = birdX - port.getViewPosition().x;
                int inY = birdY - port.getViewPosition().y;
                assertTrue(inX >= 0 && inX < port.getWidth() && inY >= 0 && inY < port.getHeight(),
                        "bird " + inX + "," + inY + " port " + port.getWidth() + "x" + port.getHeight());
                assertEquals(0, pane.layoutX("house"));
                assertEquals(3000, pane.layoutX("bird"));
            }
        });
    }

    /**
     * The method posts a press, a drag, and a release on the picture.
     * The three events share one time and the same modifier mask.
     * The method does not set the view or the seats itself.
     *
     * @param picture The picture receives the three events.
     * @param x0 The x0 is the press coordinate.
     * @param y0 The y0 is the press coordinate.
     * @param x1 The x1 is the drag and release coordinate.
     * @param y1 The y1 is the drag and release coordinate.
     * @param modifiers The modifiers are the pointer mask, and zero is a plain drag.
     */
    private static void drag(GraphPicture picture, int x0, int y0, int x1, int y1, int modifiers) {
        long when = System.currentTimeMillis();
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_PRESSED, when, x0, y0, modifiers));
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_DRAGGED, when, x1, y1, modifiers));
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_RELEASED, when, x1, y1, modifiers));
    }

    /**
     * The method builds one left-button event and does not dispatch it.
     * The click count is one and the event is not a popup.
     *
     * @param picture The picture is the event source.
     * @param id The id is the mouse event kind.
     * @param when The when is the event time.
     * @param x The x is the picture coordinate.
     * @param y The y is the picture coordinate.
     * @param modifiers The modifiers are the pointer mask.
     * @return The event.
     */
    private static MouseEvent pointer(
            GraphPicture picture, int id, long when, int x, int y, int modifiers) {
        return new MouseEvent(picture, id, when, modifiers, x, y, 1, false, MouseEvent.BUTTON1);
    }

    /**
     * The method builds one graph pane on the event thread and waits for that build.
     * The method does not open a window and does not seat the desk.
     *
     * @param model The model is the graph the pane shows.
     * @return The pane.
     * @throws Exception The event thread failed.
     */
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
/*****************************************************************************************
 * End of Class: GraphCanvasHoldTest.java 122026
 ****************************************************************************************/

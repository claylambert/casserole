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

import java.awt.event.MouseEvent;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A node drag paints the marks inside the portal.
 * An interior drag does not fit the whole graph.
 * A drag that leaves the canvas still fits.
 * The window stayed closed.
 *
 * @author clayl (2026-12-16)
 */
class GraphDragPlateTest {

    /**
     * A crowded graph drags house a short way inside the canvas.
     * The model holds house, bird, a supports edge, and thirty more intents.
     * The picture is measured at zoom 100, then house is dragged 24 across and 10 down with no modifier.
     * The house seat moves by 48 and the measure count stays the same.
     * The drag does not run another full fit.
     */
    @Test
    void anInteriorDragSkipsTheFullFit() throws Exception {
        GraphModel model = new GraphModel("drag-fit");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        for (int i = 0; i < 30; i++) {
            model.addIntent("n" + i);
        }
        final GraphPane pane = new GraphPane(model);
        final GraphPicture picture = pane.picture();
        picture.seatZoom(100);
        picture.measure(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                int x = picture.screen(picture.spotX("house"));
                int y = picture.screen(picture.spotY("house"));
                int seat = pane.layoutX("house");
                int walks = picture.measureWalks();
                drag(picture, x, y, x + 24, y + 10, 0);
                assertEquals(seat + 48, pane.layoutX("house"), "seat");
                assertEquals(walks, picture.measureWalks(), "fit");
            }
        });
    }

    /**
     * A long drag of house still fits the canvas.
     * House and bird are measured at zoom 100, then house is dragged 5000 pixels to the right.
     * The house seat moves by 10000, the measure count grows, and the preferred width grows.
     * The drag does not leave the old canvas width in place.
     */
    @Test
    void aDragPastTheCanvasStillFits() throws Exception {
        GraphModel model = new GraphModel("drag-grow");
        model.addIntent("house");
        model.addIntent("bird");
        final GraphPane pane = new GraphPane(model);
        final GraphPicture picture = pane.picture();
        picture.seatZoom(100);
        picture.measure(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                int x = picture.screen(picture.spotX("house"));
                int y = picture.screen(picture.spotY("house"));
                int seat = pane.layoutX("house");
                int walks = picture.measureWalks();
                int wide = picture.getPreferredSize().width;
                drag(picture, x, y, x + 5000, y, 0);
                assertEquals(seat + 10000, pane.layoutX("house"), "seat");
                assertTrue(picture.measureWalks() > walks, "fit");
                assertTrue(picture.getPreferredSize().width > wide, "canvas " + picture.getPreferredSize().width);
            }
        });
    }

    /**
     * A plate that covers house keeps that pixel when lamp is sent far away.
     * Bird is nudged onto house and lamp starts just beside house, at zoom 100.
     * The first plate read covers house and skips nothing.
     * After lamp moves by 8000 on each axis, the house pixel matches the covered read and the skip count is above zero.
     * House is not nudged.
     */
    @Test
    void aPortalPlateKeepsTheNearNode() throws Exception {
        GraphModel model = new GraphModel("drag-plate");
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("lamp");
        model.relate("supports", "house", "bird");
        final GraphPane pane = new GraphPane(model);
        final GraphPicture picture = pane.picture();
        picture.seatZoom(100);
        picture.measure(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                int hx = picture.spotX("house");
                int hy = picture.spotY("house");
                pane.nudge("bird", pane.layoutX("house") - pane.layoutX("bird"), pane.layoutY("house") - pane.layoutY("bird"));
                pane.nudge("lamp", pane.layoutX("house") - pane.layoutX("lamp") + 20, pane.layoutY("house") - pane.layoutY("lamp"));
                int covered = picture.platePixel(0, 0, Math.max(hx + 80, 200), Math.max(hy + 80, 200), hx, hy);
                assertEquals(0, picture.portalSkips(), "covered");
                pane.nudge("lamp", 8000, 8000);
                int near = picture.platePixel(hx - 40, hy - 40, 80, 80, 40, 40);
                assertEquals(covered, near, "near pixel");
                assertTrue(picture.portalSkips() > 0, "skipped " + picture.portalSkips());
            }
        });
    }

    /**
     * The method posts a press, a drag, and a release on the picture.
     * The three events share one time and the same modifier mask.
     * The method does not set the zoom or the seats itself.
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
        return new MouseEvent(
                picture, id, when, modifiers, x, y, 1, false, MouseEvent.BUTTON1);
    }
}
/*****************************************************************************************
 * End of Class: GraphDragPlateTest.java 122026
 ****************************************************************************************/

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

    private static void drag(GraphPicture picture, int x0, int y0, int x1, int y1, int modifiers) {
        long when = System.currentTimeMillis();
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_PRESSED, when, x0, y0, modifiers));
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_DRAGGED, when, x1, y1, modifiers));
        picture.dispatchEvent(pointer(picture, MouseEvent.MOUSE_RELEASED, when, x1, y1, modifiers));
    }

    private static MouseEvent pointer(
            GraphPicture picture, int id, long when, int x, int y, int modifiers) {
        return new MouseEvent(
                picture, id, when, modifiers, x, y, 1, false, MouseEvent.BUTTON1);
    }
}

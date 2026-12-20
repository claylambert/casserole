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

import javax.swing.JFrame;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A zoom keeps the point at the center of the pane.
 * A node that would leave the pane centers the graph.
 * The picture sits off the screen.
 *
 * @author clayl (2026-12-06)
 */
class GraphZoomViewTest {

    /**
     * A zoom to 150 keeps the pane center on the same graph point.
     * The model holds house and bird on page 12.
     * The frame sits off the screen.
     * House is seated at the center of the view. Bird sits 40 to the right and 20 down.
     * The view center and both layout seats are recorded, then the zoom is set to 150.
     * The recorded center, scaled by 150 over 100, is the new view center.
     * The layout seats stay. The zoom reads 150.
     * The frame is disposed.
     */
    @Test
    void aZoomKeepsThePointAtTheCenterOfThePane() throws Exception {
        GraphModel model = new GraphModel("zoom-place");
        model.addIntent("house");
        model.addIntent("bird");
        final GraphPane pane = new GraphPane(model);
        pane.showPage(12);
        final JFrame[] held = new JFrame[1];
        try {
            show(pane, held);
            final int[] mark = new int[6];
            onEdt(new Runnable() {
                @Override
                public void run() {
                    held[0].validate();
                    JViewport port = pane.canvasScroll().getViewport();
                    pane.forceLayout().seat("house", 0, 0);
                    int originX = pane.picture().spotX("house");
                    int originY = pane.picture().spotY("house");
                    int halfW = port.getWidth() / 2;
                    int halfH = port.getHeight() / 2;
                    int spotX = halfW * GraphPicture.ZOOM_BASIS / pane.picture().zoomPercent();
                    int spotY = halfH * GraphPicture.ZOOM_BASIS / pane.picture().zoomPercent();
                    pane.forceLayout().seat("house", spotX - originX, spotY - originY);
                    pane.forceLayout().seat("bird", spotX - originX + 40, spotY - originY + 20);
                    held[0].validate();
                    pane.picture().getPreferredSize();
                    held[0].validate();
                    Point view = port.getViewPosition();
                    mark[0] = view.x + halfW;
                    mark[1] = view.y + halfH;
                    mark[2] = pane.layoutX("house");
                    mark[3] = pane.layoutY("house");
                    mark[4] = pane.layoutX("bird");
                    mark[5] = pane.layoutY("bird");
                    pane.picture().seatZoom(150);
                    held[0].validate();
                }
            });
            final int[] after = new int[4];
            onEdt(new Runnable() {
                @Override
                public void run() {
                    JViewport port = pane.canvasScroll().getViewport();
                    Point view = port.getViewPosition();
                    int zx = mark[0] * 150 / 100;
                    int zy = mark[1] * 150 / 100;
                    after[0] = (zx - view.x) - port.getWidth() / 2;
                    after[1] = (zy - view.y) - port.getHeight() / 2;
                    after[2] = pane.layoutX("house");
                    after[3] = pane.layoutX("bird");
                }
            });
            assertEquals(0, after[0], "x");
            assertEquals(0, after[1], "y");
            assertEquals(mark[2], after[2]);
            assertEquals(mark[4], after[3]);
            assertEquals(mark[3], pane.layoutY("house"));
            assertEquals(mark[5], pane.layoutY("bird"));
            assertEquals(150, pane.picture().zoomPercent());
        } finally {
            close(held);
        }
    }

    /**
     * A zoom to 400 centers the graph, and the layout seats stay.
     * The model holds house and bird on page 12.
     * The frame sits off the screen.
     * House starts inside the view, near the right edge and on the vertical center. Bird sits 16 to its right.
     * The zoom is set to 400.
     * The midpoint of the two spots is within two pixels of the view center on each axis.
     * The layout seats stay. The zoom reads 400.
     * The frame is disposed.
     */
    @Test
    void aZoomCentersTheGraphWhenANodeLeaves() throws Exception {
        GraphModel model = new GraphModel("zoom-center");
        model.addIntent("house");
        model.addIntent("bird");
        final GraphPane pane = new GraphPane(model);
        pane.showPage(12);
        final JFrame[] held = new JFrame[1];
        try {
            show(pane, held);
            final int[] seats = new int[4];
            onEdt(new Runnable() {
                @Override
                public void run() {
                    held[0].validate();
                    JViewport port = pane.canvasScroll().getViewport();
                    pane.forceLayout().seat("house", 0, 0);
                    int originX = pane.picture().spotX("house");
                    int originY = pane.picture().spotY("house");
                    int spotX = (port.getWidth() - 24) * GraphPicture.ZOOM_BASIS / pane.picture().zoomPercent();
                    int spotY = (port.getHeight() / 2) * GraphPicture.ZOOM_BASIS / pane.picture().zoomPercent();
                    pane.forceLayout().seat("house", spotX - originX, spotY - originY);
                    pane.forceLayout().seat("bird", spotX - originX + 16, spotY - originY);
                    held[0].validate();
                    pane.picture().getPreferredSize();
                    held[0].validate();
                    seats[0] = pane.layoutX("house");
                    seats[1] = pane.layoutY("house");
                    seats[2] = pane.layoutX("bird");
                    seats[3] = pane.layoutY("bird");
                    assertTrue(inside(pane, "house"), "house started outside");
                    pane.picture().seatZoom(400);
                    held[0].validate();
                }
            });
            int[] gap = gap(pane);
            assertTrue(Math.abs(gap[0]) <= 2, "x " + gap[0]);
            assertTrue(Math.abs(gap[1]) <= 2, "y " + gap[1]);
            assertEquals(seats[0], pane.layoutX("house"));
            assertEquals(seats[1], pane.layoutY("house"));
            assertEquals(seats[2], pane.layoutX("bird"));
            assertEquals(seats[3], pane.layoutY("bird"));
            assertEquals(400, pane.picture().zoomPercent());
        } finally {
            close(held);
        }
    }

    /**
     * A held view is seated, and home returns the view to the origin while the zoom stays.
     * The model holds house. The frame sits off the screen.
     * The view is held at 180, 90. That position is read back. The zoom is 100.
     * Home runs, then the held view is seated again.
     * The view reads 0, 0. The zoom is still 100.
     * The frame is disposed.
     */
    @Test
    void aSavedViewReturnsAndZoomStays() throws Exception {
        GraphModel model = new GraphModel("view-place");
        model.addIntent("house");
        final GraphPane pane = new GraphPane(model);
        final JFrame[] held = new JFrame[1];
        try {
            show(pane, held);
            final int[] at = new int[3];
            onEdt(new Runnable() {
                @Override
                public void run() {
                    held[0].validate();
                    pane.holdView(180, 90);
                    held[0].validate();
                    Point view = pane.viewPosition();
                    at[0] = view.x;
                    at[1] = view.y;
                    at[2] = pane.picture().zoomPercent();
                }
            });
            assertEquals(180, at[0]);
            assertEquals(90, at[1]);
            assertEquals(100, at[2]);
            onEdt(new Runnable() {
                @Override
                public void run() {
                    pane.picture().home();
                    held[0].validate();
                    pane.seatHeldView();
                }
            });
            Point home = pane.viewPosition();
            assertEquals(0, home.x);
            assertEquals(0, home.y);
            assertEquals(100, pane.picture().zoomPercent());
        } finally {
            close(held);
        }
    }

    /**
     * The method tests whether the screen spot of one node lies in the viewport.
     * The view position is subtracted. The right edge and the bottom edge are open.
     * The view is not moved.
     *
     * @param pane The pane that holds the viewport.
     * @param id The id is the node.
     * @return True when the spot is inside the view.
     */
    private static boolean inside(GraphPane pane, String id) {
        GraphPicture picture = pane.picture();
        JViewport port = pane.canvasScroll().getViewport();
        int zx = picture.screen(picture.spotX(id));
        int zy = picture.screen(picture.spotY(id));
        Point view = port.getViewPosition();
        int x = zx - view.x;
        int y = zy - view.y;
        return x >= 0 && y >= 0 && x < port.getWidth() && y < port.getHeight();
    }

    /**
     * The method measures how far the midpoint of house and bird sits from the view center.
     * The work runs on the event thread.
     * The spots are ordered so the lower value is first on each axis.
     * The seats and the zoom are not changed.
     *
     * @param pane The pane that holds the two nodes.
     * @return The horizontal offset and the vertical offset.
     * @throws Exception The event thread failed.
     */
    private static int[] gap(final GraphPane pane) throws Exception {
        final int[] held = new int[2];
        onEdt(new Runnable() {
            @Override
            public void run() {
                GraphPicture picture = pane.picture();
                JViewport port = pane.canvasScroll().getViewport();
                int minX = picture.spotX("house");
                int maxX = picture.spotX("bird");
                int minY = picture.spotY("house");
                int maxY = picture.spotY("bird");
                if (maxX < minX) {
                    int swap = minX;
                    minX = maxX;
                    maxX = swap;
                }
                if (maxY < minY) {
                    int swap = minY;
                    minY = maxY;
                    maxY = swap;
                }
                int zx = picture.screen((minX + maxX) / 2);
                int zy = picture.screen((minY + maxY) / 2);
                Point view = port.getViewPosition();
                held[0] = (zx - view.x) - port.getWidth() / 2;
                held[1] = (zy - view.y) - port.getHeight() / 2;
            }
        });
        return held;
    }

    /**
     * The method shows the canvas scroll in a frame off the screen.
     * The frame is titled zoom-view, placed at -2400, -2400, and sized to 900 by 700.
     * The frame is validated, the preferred size is read, and the frame is validated again.
     * The frame is left visible.
     *
     * @param pane The pane whose scroll is shown.
     * @param held The first slot receives the frame.
     * @throws Exception The event thread failed.
     */
    private static void show(final GraphPane pane, final JFrame[] held) throws Exception {
        onEdt(new Runnable() {
            @Override
            public void run() {
                JFrame frame = new JFrame("zoom-view");
                frame.setLocation(-2400, -2400);
                frame.getContentPane().add(pane.canvasScroll());
                frame.setSize(900, 700);
                frame.setVisible(true);
                frame.validate();
                pane.picture().getPreferredSize();
                frame.validate();
                held[0] = frame;
            }
        });
    }

    /**
     * The method hides and disposes the frame on the event thread.
     * A missing frame returns without a call.
     * The pane model is not changed.
     *
     * @param held The first slot is the frame.
     * @throws Exception The event thread failed.
     */
    private static void close(final JFrame[] held) throws Exception {
        if (held[0] == null) {
            return;
        }
        onEdt(new Runnable() {
            @Override
            public void run() {
                held[0].setVisible(false);
                held[0].dispose();
            }
        });
    }

    /**
     * The method runs the work on the event thread and waits.
     * It does not catch a failure from the work.
     *
     * @param work The work to run.
     * @throws Exception The event thread failed.
     */
    private static void onEdt(Runnable work) throws Exception {
        SwingUtilities.invokeAndWait(work);
    }
}
/*****************************************************************************************
 * End of Class: GraphZoomViewTest.java 122026
 ****************************************************************************************/

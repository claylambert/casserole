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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A layout button centers the shown cluster.
 * Reset returns the view to the origin.
 * The picture sits off the screen.
 *
 * @author clayl (2026-12-02)
 */
class GraphClusterCenterTest {

    /**
     * Page 12 seats house, bird, lane, and the meat word home far from the origin, then opens the picture off the screen.
     * At zoom 125 the cluster center starts more than 200 pixels off the port center on each axis.
     * Force centers that cluster and leaves the four seats, the zoom, page 12, and an empty focus in place.
     * Parking the view at the origin and showing page 12 again leaves the view at 0,0 and leaves house seated.
     * A second force centers again and still leaves the house seat and the zoom.
     * Layered moves the house seat, centers the cluster, and lands on page 11 with the zoom and an empty focus.
     * Radial centers the cluster on page 13 and leaves the zoom.
     * Reset returns the view origin to 0,0, does not shrink the picture width, and leaves the zoom and an empty focus.
     * The frame is closed at the end.
     */
    @Test
    void aLayoutClickCentersTheCluster() throws Exception {
        GraphModel model = new GraphModel("cluster");
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("lane");
        model.relate("supports", "house", "bird");
        model.takeWords("house", "home");
        final GraphPane pane = new GraphPane(model);
        pane.showPage(12);
        pane.forceLayout().seat("house", 2400, 1800);
        pane.forceLayout().seat("bird", 3200, 1800);
        pane.forceLayout().seat("lane", 2400, 2600);
        pane.forceLayout().seat("home", 2800, 2100);
        final int houseX = pane.layoutX("house");
        final int houseY = pane.layoutY("house");
        final int birdX = pane.layoutX("bird");
        final int laneY = pane.layoutY("lane");
        final int homeX = pane.layoutX("home");
        final JFrame[] held = new JFrame[1];
        try {
            show(pane, held);
            onEdt(new Runnable() {
                @Override
                public void run() {
                    pane.picture().seatZoom(125);
                }
            });
            int[] blank = gap(pane);
            assertTrue(Math.abs(blank[0]) > 200, "x " + blank[0]);
            assertTrue(Math.abs(blank[1]) > 200, "y " + blank[1]);
            press(pane, "FORCE");
            waitCentered(pane);
            assertEquals(houseX, pane.layoutX("house"));
            assertEquals(houseY, pane.layoutY("house"));
            assertEquals(birdX, pane.layoutX("bird"));
            assertEquals(laneY, pane.layoutY("lane"));
            assertEquals(homeX, pane.layoutX("home"));
            assertEquals(125, pane.picture().zoomPercent());
            assertEquals("force", pane.layoutName());
            assertEquals(12, pane.page());
            assertNull(pane.focusId());
            final int[] wide = new int[1];
            onEdt(new Runnable() {
                @Override
                public void run() {
                    held[0].validate();
                    wide[0] = pane.picture().getWidth();
                    pane.canvasScroll().getViewport().setViewPosition(new Point(0, 0));
                }
            });
            pane.showPage(12);
            int[] parked = gap(pane);
            assertEquals(0, parked[2]);
            assertEquals(0, parked[3]);
            assertTrue(Math.abs(parked[0]) > 200);
            assertEquals(houseX, pane.layoutX("house"));
            press(pane, "FORCE");
            waitCentered(pane);
            assertEquals(houseX, pane.layoutX("house"));
            assertEquals(125, pane.picture().zoomPercent());
            press(pane, "LAYERED");
            waitMoved(pane, "layered", houseX);
            waitCentered(pane);
            assertEquals(11, pane.page());
            assertEquals(125, pane.picture().zoomPercent());
            assertNull(pane.focusId());
            press(pane, "RADIAL");
            waitName(pane, "radial");
            waitCentered(pane);
            assertEquals(13, pane.page());
            assertEquals(125, pane.picture().zoomPercent());
            press(pane, "RESET LAYOUT");
            waitOrigin(pane);
            onEdt(new Runnable() {
                @Override
                public void run() {
                    held[0].validate();
                    wide[0] = pane.picture().getWidth() - wide[0];
                }
            });
            assertTrue(wide[0] >= 0, "reset trimmed the canvas " + wide[0]);
            assertEquals(125, pane.picture().zoomPercent());
            assertNull(pane.focusId());
        } finally {
            close(held);
        }
    }

    /**
     * Page 11 seats a near cluster around house and seats lane and barn far away, then opens the picture off the screen.
     * Focusing house hides barn and lane and keeps the open layout layered.
     * Force centers the shown cluster, stays on the house focus, moves the page to 12, and leaves the open layout and every stored seat.
     * The zoom stays 100.
     * Everything keeps the view origin at 0,0 while it is watched, then clears the focus, returns the layout name and the page to layered page 11, and leaves the house seat, the barn seat, and the zoom.
     * The frame is closed at the end.
     */
    @Test
    void aFocusedLayoutCentersTheShownCluster() throws Exception {
        GraphModel model = new GraphModel("focus-cluster");
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("lane");
        model.addIntent("barn");
        model.relate("supports", "house", "bird");
        model.takeWords("house", "home");
        final GraphPane pane = new GraphPane(model);
        pane.showPage(11);
        pane.layeredLayout().seat("house", 2600, 2000);
        pane.layeredLayout().seat("bird", 3000, 2000);
        pane.layeredLayout().seat("lane", 12000, 12000);
        pane.layeredLayout().seat("barn", 12000, 2000);
        pane.layeredLayout().seat("home", 2700, 2200);
        final int houseX = pane.layoutX("house");
        final int birdX = pane.layoutX("bird");
        final int laneX = pane.layoutX("lane");
        final int barnX = pane.layoutX("barn");
        final int homeX = pane.layoutX("home");
        final JFrame[] held = new JFrame[1];
        try {
            show(pane, held);
            onEdt(new Runnable() {
                @Override
                public void run() {
                    pane.focusIntent("house");
                }
            });
            assertEquals("house", pane.focusId());
            assertEquals("layered", pane.openLayout());
            assertFalse(pane.shown("barn"));
            assertFalse(pane.shown("lane"));
            press(pane, "FORCE");
            waitName(pane, "force");
            waitCentered(pane);
            assertEquals("house", pane.focusId());
            assertEquals(12, pane.page());
            assertEquals("layered", pane.openLayout());
            assertEquals(houseX, pane.layoutX("house"));
            assertEquals(birdX, pane.layoutX("bird"));
            assertEquals(laneX, pane.layoutX("lane"));
            assertEquals(barnX, pane.layoutX("barn"));
            assertEquals(homeX, pane.layoutX("home"));
            assertEquals(100, pane.picture().zoomPercent());
            press(pane, "EVERYTHING");
            long start = System.currentTimeMillis();
            while (System.currentTimeMillis() - start < 600) {
                int[] view = gap(pane);
                assertEquals(0, view[2]);
                assertEquals(0, view[3]);
                Thread.sleep(20);
            }
            assertNull(pane.focusId());
            assertEquals("layered", pane.layoutName());
            assertEquals(11, pane.page());
            assertEquals("layered", pane.openLayout());
            assertEquals(houseX, pane.layoutX("house"));
            assertEquals(barnX, pane.layoutX("barn"));
            assertEquals(100, pane.picture().zoomPercent());
        } finally {
            close(held);
        }
    }

    /**
     * The method opens a frame off the screen, adds the canvas scroll, and stores the frame.
     * The frame is placed at -2400, -2400 and sized 640 by 480.
     * The view is set to the origin after the picture reports its preferred size.
     * The method does not dispose the frame.
     *
     * @param pane The pane supplies the canvas scroll.
     * @param held The held slot receives the frame.
     * @throws Exception The event thread failed.
     */
    private static void show(final GraphPane pane, final JFrame[] held) throws Exception {
        onEdt(new Runnable() {
            @Override
            public void run() {
                JFrame frame = new JFrame("f-373");
                frame.setLocation(-2400, -2400);
                frame.getContentPane().add(pane.canvasScroll());
                frame.setSize(640, 480);
                frame.setVisible(true);
                frame.validate();
                pane.picture().getPreferredSize();
                frame.validate();
                pane.canvasScroll().getViewport().setViewPosition(new Point(0, 0));
                held[0] = frame;
            }
        });
    }

    /**
     * The method hides and disposes the frame on the event thread.
     * A null slot returns without a call to the event thread.
     *
     * @param held The held slot is the frame to close.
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
     * The method presses the named strip control on the event thread.
     * It does not wait for the layout to finish.
     *
     * @param pane The pane owns the strip.
     * @param name The name is the control label.
     * @throws Exception The event thread failed.
     */
    private static void press(final GraphPane pane, final String name) throws Exception {
        onEdt(new Runnable() {
            @Override
            public void run() {
                pane.strip().press(name);
            }
        });
    }

    /**
     * The method runs the work on the event thread and waits until it returns.
     * It does not catch a failure inside the work.
     *
     * @param work The work is the runnable to run.
     * @throws Exception The event thread failed.
     */
    private static void onEdt(Runnable work) throws Exception {
        SwingUtilities.invokeAndWait(work);
    }

    /**
     * The method polls the center gap for up to two seconds, until both offsets are zero.
     * It then checks that both offsets are zero.
     * It does not move the layout seats.
     *
     * @param pane The pane is the graph being centered.
     * @throws Exception The wait was interrupted.
     */
    private static void waitCentered(GraphPane pane) throws Exception {
        long start = System.currentTimeMillis();
        int[] gap = gap(pane);
        while (gap[0] != 0 || gap[1] != 0) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            Thread.sleep(15);
            gap = gap(pane);
        }
        assertEquals(0, gap[0], "x view " + gap[2]);
        assertEquals(0, gap[1], "y view " + gap[3]);
    }

    /**
     * The method polls for up to two seconds until the layout name matches and the house seat is no longer the old x.
     * It then checks that name and that the house x changed.
     * It does not press a control.
     *
     * @param pane The pane is the graph being laid out.
     * @param name The name is the layout name to wait for.
     * @param away The away value is the house x that must change.
     * @throws Exception The wait was interrupted.
     */
    private static void waitMoved(GraphPane pane, String name, int away) throws Exception {
        long start = System.currentTimeMillis();
        while (!name.equals(pane.layoutName()) || pane.layoutX("house") == away) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            Thread.sleep(15);
        }
        assertEquals(name, pane.layoutName());
        assertTrue(pane.layoutX("house") != away);
    }

    /**
     * The method polls for up to two seconds until the layout name matches.
     * It then checks that name.
     * It does not check a seat.
     *
     * @param pane The pane is the graph being laid out.
     * @param name The name is the layout name to wait for.
     * @throws Exception The wait was interrupted.
     */
    private static void waitName(GraphPane pane, String name) throws Exception {
        long start = System.currentTimeMillis();
        while (!name.equals(pane.layoutName())) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            Thread.sleep(15);
        }
        assertEquals(name, pane.layoutName());
    }

    /**
     * The method polls for up to two seconds until the view origin is 0,0.
     * It then checks both view coordinates.
     * It does not check the center gap.
     *
     * @param pane The pane is the graph being reset.
     * @throws Exception The wait was interrupted.
     */
    private static void waitOrigin(GraphPane pane) throws Exception {
        long start = System.currentTimeMillis();
        int[] gap = gap(pane);
        while (gap[2] != 0 || gap[3] != 0) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            Thread.sleep(15);
            gap = gap(pane);
        }
        assertEquals(0, gap[2]);
        assertEquals(0, gap[3]);
    }

    /**
     * The method reads the shown-cluster midpoint on the event thread and compares it with the port center.
     * The first two numbers are the x and y offsets from that center.
     * The last two numbers are the view x and view y.
     * The method does not move the view.
     *
     * @param pane The pane is the graph to measure.
     * @return The offsets and the view origin.
     * @throws Exception The event thread failed.
     */
    private static int[] gap(final GraphPane pane) throws Exception {
        final int[] held = new int[4];
        onEdt(new Runnable() {
            @Override
            public void run() {
                GraphPicture picture = pane.picture();
                JViewport port = pane.canvasScroll().getViewport();
                int[] mid = mid(pane, picture);
                int zx = picture.screen(mid[0]);
                int zy = picture.screen(mid[1]);
                Point view = port.getViewPosition();
                held[0] = (zx - view.x) - port.getWidth() / 2;
                held[1] = (zy - view.y) - port.getHeight() / 2;
                held[2] = view.x;
                held[3] = view.y;
            }
        });
        return held;
    }

    /**
     * The method walks shown intents and their shown meat words and returns the center of that box.
     * A node the pane does not show is skipped.
     * When nothing is shown, both numbers stay 0.
     * The method does not move a seat.
     *
     * @param pane The pane says which ids are shown.
     * @param picture The picture supplies the spot of each shown id.
     * @return The midpoint x and y.
     */
    private static int[] mid(GraphPane pane, GraphPicture picture) {
        GraphModel model = pane.model();
        boolean any = false;
        int minX = 0;
        int maxX = 0;
        int minY = 0;
        int maxY = 0;
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (pane.shown(id)) {
                int x = picture.spotX(id);
                int y = picture.spotY(id);
                if (!any) {
                    minX = x;
                    maxX = x;
                    minY = y;
                    maxY = y;
                    any = true;
                } else {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                if (!pane.shown(word)) {
                    continue;
                }
                int x = picture.spotX(word);
                int y = picture.spotY(word);
                if (!any) {
                    minX = x;
                    maxX = x;
                    minY = y;
                    maxY = y;
                    any = true;
                } else {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return new int[] {(minX + maxX) / 2, (minY + maxY) / 2};
    }
}
/*****************************************************************************************
 * End of Class: GraphClusterCenterTest.java 122026
 ****************************************************************************************/

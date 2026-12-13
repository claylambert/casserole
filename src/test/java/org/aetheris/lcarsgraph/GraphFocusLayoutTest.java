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

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A closer picture opens on the door ring.
 * Layered, force, and radial lay out that picture alone.
 * The stored seats stay on the open layout.
 * The window stayed closed.
 *
 * @author clayl (2026-12-02)
 */
class GraphFocusLayoutTest {

    @Test
    void aFocusedViewKeepsItsOwnLayout() throws Exception {
        GraphModel model = new GraphModel("focus-layout");
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("lane");
        model.addIntent("barn");
        model.relate("supports", "house", "bird", "lane");
        model.takeWords("house", "home");
        final GraphPane pane = new GraphPane(model);
        pane.showPage(11);
        pane.nudge("bird", 900, 0);
        pane.nudge("lane", 0, 900);
        final int houseX = pane.layoutX("house");
        final int houseY = pane.layoutY("house");
        final int birdX = pane.layoutX("bird");
        final int birdY = pane.layoutY("bird");
        final int laneX = pane.layoutX("lane");
        final int laneY = pane.layoutY("lane");
        final int barnX = pane.layoutX("barn");
        final int barnY = pane.layoutY("barn");
        final int homeX = pane.layoutX("home");
        final int homeY = pane.layoutY("home");
        assertTrue(span(birdX - houseX, birdY - houseY) > 800 * 800);
        assertTrue(span(laneX - houseX, laneY - houseY) > 800 * 800);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.focusIntent("house");
            }
        });
        GraphPicture picture = pane.picture();
        GraphStrip strip = pane.strip();
        assertEquals("house", pane.focusId());
        assertEquals(100, picture.zoomPercent());
        assertTrue(strip.visible("LAYERED"));
        assertTrue(strip.visible("FORCE"));
        assertTrue(strip.visible("RADIAL"));
        assertEquals("layered", pane.openLayout());
        assertEquals(11, pane.page());
        Color idle = strip.fill("MODEL");
        Color chosen = strip.fill("WHOLE");
        assertEquals(idle, strip.fill("LAYERED"));
        assertEquals(idle, strip.fill("FORCE"));
        assertEquals(idle, strip.fill("RADIAL"));
        assertNearRing(picture, "house", "bird");
        assertNearRing(picture, "house", "lane");
        assertSeats(pane, houseX, houseY, birdX, birdY, laneX, laneY, barnX, barnY, homeX, homeY);
        press(pane, "RADIAL");
        waitFor(picture, "house", pane.shownCopy(), "radial");
        assertEquals("radial", pane.layoutName());
        assertEquals(13, pane.page());
        assertEquals("layered", pane.openLayout());
        assertEquals(chosen, strip.fill("RADIAL"));
        assertEquals(idle, strip.fill("LAYERED"));
        assertEquals(idle, strip.fill("FORCE"));
        assertSeats(pane, houseX, houseY, birdX, birdY, laneX, laneY, barnX, barnY, homeX, homeY);
        int stayX = picture.closeX("house");
        int stayY = picture.closeY("house");
        press(pane, "FORCE");
        waitFor(picture, "house", pane.shownCopy(), "force");
        assertEquals(stayX, picture.closeX("house"));
        assertEquals(stayY, picture.closeY("house"));
        assertEquals("force", pane.layoutName());
        assertEquals(12, pane.page());
        assertEquals(chosen, strip.fill("FORCE"));
        assertEquals(idle, strip.fill("RADIAL"));
        assertSeats(pane, houseX, houseY, birdX, birdY, laneX, laneY, barnX, barnY, homeX, homeY);
        press(pane, "LAYERED");
        waitFor(picture, "house", pane.shownCopy(), "layered");
        assertEquals("layered", pane.layoutName());
        assertEquals(11, pane.page());
        assertEquals(chosen, strip.fill("LAYERED"));
        assertEquals(idle, strip.fill("FORCE"));
        assertSeats(pane, houseX, houseY, birdX, birdY, laneX, laneY, barnX, barnY, homeX, homeY);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.focusIntent("bird");
            }
        });
        assertEquals("bird", pane.focusId());
        assertEquals("layered", pane.layoutName());
        assertEquals("layered", pane.openLayout());
        assertEquals(idle, strip.fill("LAYERED"));
        assertEquals(idle, strip.fill("FORCE"));
        assertEquals(idle, strip.fill("RADIAL"));
        assertEquals(0, picture.spotX("house") - picture.spotX("bird"));
        assertEquals(-96, picture.spotY("house") - picture.spotY("bird"));
        assertSeats(pane, houseX, houseY, birdX, birdY, laneX, laneY, barnX, barnY, homeX, homeY);
        press(pane, "EVERYTHING");
        assertEquals(null, pane.focusId());
        assertEquals("layered", pane.layoutName());
        assertEquals(11, pane.page());
        assertEquals(chosen, strip.fill("LAYERED"));
        assertEquals(idle, strip.fill("RADIAL"));
        assertEquals(100, picture.zoomPercent());
        assertEquals(birdX - houseX, picture.spotX("bird") - picture.spotX("house"));
        assertEquals(laneY - houseY, picture.spotY("lane") - picture.spotY("house"));
        assertSeats(pane, houseX, houseY, birdX, birdY, laneX, laneY, barnX, barnY, homeX, homeY);
        press(pane, "RADIAL");
        assertEquals("radial", pane.layoutName());
        assertEquals(13, pane.page());
        assertEquals(null, pane.focusId());
        RadialLayout radial = new RadialLayout();
        radial.place(model, pane.selected(), pane.typePoints());
        long start = System.currentTimeMillis();
        while (pane.layoutX("bird") != radial.x("bird") || pane.layoutY("barn") != radial.y("barn")) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            Thread.sleep(15);
        }
        assertEquals(radial.x("bird"), pane.layoutX("bird"));
        assertEquals(radial.y("barn"), pane.layoutY("barn"));
        assertEquals(radial.x("house"), pane.layoutX("house"));
    }

    /**
     * A double-click from the working page keeps the layout buttons.
     * Layered, force, and radial lay out that picture alone.
     * The working page hides those buttons until the closer picture opens.
     * Everything mode lays out the stored picture.
     */
    // @aa-sdd L40 aetheris-plan-f-426.001.md FINESSE:f-426
    @Test
    void aCloserPictureFromTheWorkingPageKeepsTheLayoutButtons() throws Exception {
        GraphModel model = new GraphModel("focus-page");
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("barn");
        model.relate("supports", "house", "bird");
        model.takeWords("house", "home");
        final GraphPane pane = new GraphPane(model);
        pane.showPage(12);
        pane.nudge("bird", 900, 0);
        final int houseX = pane.layoutX("house");
        final int houseY = pane.layoutY("house");
        final int birdX = pane.layoutX("bird");
        final int birdY = pane.layoutY("bird");
        final int barnX = pane.layoutX("barn");
        final int barnY = pane.layoutY("barn");
        final int homeX = pane.layoutX("home");
        final int homeY = pane.layoutY("home");
        pane.showPage(1);
        assertFalse(pane.strip().visible("LAYERED"));
        assertFalse(pane.strip().visible("FORCE"));
        assertFalse(pane.strip().visible("RADIAL"));
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.focusIntent("house");
            }
        });
        assertEquals("house", pane.focusId());
        assertEquals(12, pane.page());
        assertEquals("force", pane.openLayout());
        assertTrue(pane.strip().visible("LAYERED"));
        assertTrue(pane.strip().visible("FORCE"));
        assertTrue(pane.strip().visible("RADIAL"));
        Color idle = pane.strip().fill("MODEL");
        assertEquals(idle, pane.strip().fill("LAYERED"));
        assertEquals(idle, pane.strip().fill("FORCE"));
        assertEquals(idle, pane.strip().fill("RADIAL"));
        assertSeats(pane, houseX, houseY, birdX, birdY, barnX, barnY, homeX, homeY);
        press(pane, "LAYERED");
        waitFor(pane.picture(), "house", pane.shownCopy(), "layered");
        assertEquals("layered", pane.layoutName());
        assertEquals("force", pane.openLayout());
        assertEquals(11, pane.page());
        assertSeats(pane, houseX, houseY, birdX, birdY, barnX, barnY, homeX, homeY);
        press(pane, "EVERYTHING");
        assertEquals(null, pane.focusId());
        assertEquals(12, pane.page());
        assertEquals("force", pane.layoutName());
        assertSeats(pane, houseX, houseY, birdX, birdY, barnX, barnY, homeX, homeY);
        press(pane, "RADIAL");
        assertEquals(null, pane.focusId());
        assertEquals("radial", pane.layoutName());
        assertEquals(13, pane.page());
    }

    private static void assertSeats(GraphPane pane, int houseX, int houseY, int birdX, int birdY,
            int barnX, int barnY, int homeX, int homeY) {
        assertEquals(houseX, pane.layoutX("house"));
        assertEquals(houseY, pane.layoutY("house"));
        assertEquals(birdX, pane.layoutX("bird"));
        assertEquals(birdY, pane.layoutY("bird"));
        assertEquals(barnX, pane.layoutX("barn"));
        assertEquals(barnY, pane.layoutY("barn"));
        assertEquals(homeX, pane.layoutX("home"));
        assertEquals(homeY, pane.layoutY("home"));
    }

    private static void press(final GraphPane pane, final String name) throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.strip().press(name);
            }
        });
    }

    private static void waitFor(GraphPicture picture, String focus, GraphModel copy, String name)
            throws Exception {
        Map<String, int[]> seats = expect(copy, name, focus);
        long start = System.currentTimeMillis();
        while (!matches(picture, focus, seats)) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    picture.revalidate();
                }
            });
            Thread.sleep(15);
        }
        assertTrue(matches(picture, focus, seats), name);
    }

    private static Map<String, int[]> expect(GraphModel copy, String name, String focus) {
        int points = 20;
        Map<String, int[]> seats = new LinkedHashMap<String, int[]>();
        if ("layered".equals(name)) {
            LayeredLayout layout = new LayeredLayout();
            layout.place(copy, points);
            read(copy, seats, layout);
        } else if ("force".equals(name)) {
            ForceLayout layout = new ForceLayout();
            layout.place(copy, 0, 0, points);
            read(copy, seats, layout);
        } else {
            RadialLayout layout = new RadialLayout();
            layout.place(copy, focus, points);
            read(copy, seats, layout);
        }
        return seats;
    }

    private static void read(GraphModel copy, Map<String, int[]> seats, LayeredLayout layout) {
        List<String> ids = copy.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            seats.put(id, new int[] {layout.x(id), layout.y(id)});
            List<String> words = copy.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                seats.put(word, new int[] {layout.x(word), layout.y(word)});
            }
        }
    }

    private static void read(GraphModel copy, Map<String, int[]> seats, ForceLayout layout) {
        List<String> ids = copy.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            seats.put(id, new int[] {layout.x(id), layout.y(id)});
            List<String> words = copy.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                seats.put(word, new int[] {layout.x(word), layout.y(word)});
            }
        }
    }

    private static void read(GraphModel copy, Map<String, int[]> seats, RadialLayout layout) {
        List<String> ids = copy.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            seats.put(id, new int[] {layout.x(id), layout.y(id)});
            List<String> words = copy.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                seats.put(word, new int[] {layout.x(word), layout.y(word)});
            }
        }
    }

    private static boolean matches(GraphPicture picture, String focus, Map<String, int[]> seats) {
        int[] origin = seats.get(focus);
        if (origin == null) {
            return false;
        }
        int fx = picture.spotX(focus);
        int fy = picture.spotY(focus);
        for (Map.Entry<String, int[]> entry : seats.entrySet()) {
            int[] seat = entry.getValue();
            if (picture.spotX(entry.getKey()) - fx != seat[0] - origin[0]) {
                return false;
            }
            if (picture.spotY(entry.getKey()) - fy != seat[1] - origin[1]) {
                return false;
            }
        }
        return true;
    }

    private static void assertNearRing(GraphPicture picture, String focus, String id) {
        int near = span(picture.spotX(id) - picture.spotX(focus), picture.spotY(id) - picture.spotY(focus));
        assertTrue(near < 400 * 400);
        assertTrue(near > 70 * 70);
    }

    private static void assertSeats(GraphPane pane, int houseX, int houseY, int birdX, int birdY,
            int laneX, int laneY, int barnX, int barnY, int homeX, int homeY) {
        assertEquals(houseX, pane.layoutX("house"));
        assertEquals(houseY, pane.layoutY("house"));
        assertEquals(birdX, pane.layoutX("bird"));
        assertEquals(birdY, pane.layoutY("bird"));
        assertEquals(laneX, pane.layoutX("lane"));
        assertEquals(laneY, pane.layoutY("lane"));
        assertEquals(barnX, pane.layoutX("barn"));
        assertEquals(barnY, pane.layoutY("barn"));
        assertEquals(homeX, pane.layoutX("home"));
        assertEquals(homeY, pane.layoutY("home"));
    }

    private static int span(int dx, int dy) {
        return dx * dx + dy * dy;
    }
}

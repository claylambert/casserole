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

    /**
     * Page 11 nudges bird and lane far from house, then focuses house.
     * The zoom stays 100, the three layout controls are visible, and their fills match the idle model fill.
     * Bird and lane sit on the near ring, and every stored seat stays.
     * Radial, force, and layered each lay out the closer picture only, keep the open layout layered, and leave the stored seats.
     * Force keeps the close seat that radial wrote for house.
     * A later focus on bird returns the three layout fills to idle and seats house just above bird in the picture.
     * Everything clears the focus, restores the stored picture offsets, and leaves the stored seats.
     * A radial press after that writes the open radial seats for house, bird, and barn.
     * The window stayed closed.
     */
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
     * The working page is page 1, and layered, force, and radial are hidden there.
     * Focusing house returns to page 12, keeps the open layout force, shows the three buttons at the idle fill, and leaves the stored seats.
     * Layered, force, and radial lay out that picture alone.
     * Layered leaves the open layout force and leaves the stored seats.
     * The working page hides those buttons until the closer picture opens.
     * Everything mode lays out the stored picture.
     * Everything clears the focus and returns page 12 with the force name and the stored seats.
     * A radial press after that writes the open radial layout and leaves the focus empty.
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

    /**
     * Reset Layout in the closer picture lays that picture again.
     * Page 11 nudges bird, focuses house, and sets the zoom to 150.
     * A drag of bird on the opening ring returns. The focus stays house. The zoom stays 150. The stored seats stay.
     * Layered then lays the closer picture. A drag of bird returns to that layout.
     * The stored seats stay and the zoom stays 150.
     * The window stayed closed.
     */
    // @aa-sdd L40 aetheris-plan-f-478.001.md FINESSE:f-478
    @Test
    void resetLayoutInTheCloserPictureKeepsTheZoom() throws Exception {
        GraphModel model = new GraphModel("focus-reset");
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("lane");
        model.relate("supports", "house", "bird", "lane");
        model.takeWords("house", "home");
        final GraphPane pane = new GraphPane(model);
        pane.showPage(11);
        pane.nudge("bird", 900, 0);
        final int houseX = pane.layoutX("house");
        final int houseY = pane.layoutY("house");
        final int birdX = pane.layoutX("bird");
        final int birdY = pane.layoutY("bird");
        final int laneX = pane.layoutX("lane");
        final int laneY = pane.layoutY("lane");
        final int homeX = pane.layoutX("home");
        final int homeY = pane.layoutY("home");
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.focusIntent("house");
            }
        });
        GraphPicture picture = pane.picture();
        picture.seatZoom(150);
        int ringX = picture.closeX("bird");
        int ringY = picture.closeY("bird");
        picture.shiftClose("bird", 80, 40);
        assertEquals(ringX + 80, picture.closeX("bird"));
        assertEquals(ringY + 40, picture.closeY("bird"));
        press(pane, "RESET LAYOUT");
        assertEquals("house", pane.focusId());
        assertEquals(150, picture.zoomPercent());
        assertEquals(11, pane.page());
        assertEquals("layered", pane.openLayout());
        assertEquals(ringX, picture.closeX("bird"));
        assertEquals(ringY, picture.closeY("bird"));
        assertEquals(houseX, pane.layoutX("house"));
        assertEquals(houseY, pane.layoutY("house"));
        assertEquals(birdX, pane.layoutX("bird"));
        assertEquals(birdY, pane.layoutY("bird"));
        assertEquals(laneX, pane.layoutX("lane"));
        assertEquals(laneY, pane.layoutY("lane"));
        assertEquals(homeX, pane.layoutX("home"));
        assertEquals(homeY, pane.layoutY("home"));
        press(pane, "LAYERED");
        waitFor(picture, "house", pane.shownCopy(), "layered");
        assertEquals("layered", pane.layoutName());
        assertEquals(150, picture.zoomPercent());
        picture.shiftClose("bird", 120, -30);
        press(pane, "RESET LAYOUT");
        waitFor(picture, "house", pane.shownCopy(), "layered");
        assertEquals("house", pane.focusId());
        assertEquals(150, picture.zoomPercent());
        assertEquals("layered", pane.layoutName());
        assertEquals("layered", pane.openLayout());
        assertEquals(houseX, pane.layoutX("house"));
        assertEquals(birdX, pane.layoutX("bird"));
        assertEquals(laneX, pane.layoutX("lane"));
        assertEquals(homeX, pane.layoutX("home"));
    }

    /**
     * The method checks the stored seats of house, bird, barn, and home.
     * Lane is not in this check.
     * The method does not read the picture spots.
     *
     * @param pane The pane holds the stored seats.
     * @param houseX The houseX is the stored house x.
     * @param houseY The houseY is the stored house y.
     * @param birdX The birdX is the stored bird x.
     * @param birdY The birdY is the stored bird y.
     * @param barnX The barnX is the stored barn x.
     * @param barnY The barnY is the stored barn y.
     * @param homeX The homeX is the stored home x.
     * @param homeY The homeY is the stored home y.
     */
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

    /**
     * The method presses the named strip control on the event thread.
     * It does not wait for the layout to finish.
     *
     * @param pane The pane owns the strip.
     * @param name The name is the control label.
     * @throws Exception The event thread failed.
     */
    private static void press(final GraphPane pane, final String name) throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.strip().press(name);
            }
        });
    }

    /**
     * The method builds the expected closer seats for the layout name and polls for up to two seconds.
     * Each wait step revalidates the picture on the event thread.
     * It then checks that every picture spot matches those seats relative to the focus.
     * It does not write the stored seats.
     *
     * @param picture The picture is the closer picture.
     * @param focus The focus is the node the picture is opened on.
     * @param copy The copy is the shown graph the layout places.
     * @param name The name is layered, force, or another layout treated as radial.
     * @throws Exception The event thread failed or the wait was interrupted.
     */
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

    /**
     * The method places a fresh layout on the copy at 20 points and reads every intent and meat word.
     * Layered places the copy alone.
     * Force places the copy from the origin.
     * Any other name places a radial layout around the focus.
     * The method does not touch the pane.
     *
     * @param copy The copy is the graph to place.
     * @param name The name selects the layout.
     * @param focus The focus is the radial center, and the other layouts do not use it.
     * @return The expected x and y of each id.
     */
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

    /**
     * The method copies the layered x and y of every intent and every meat word into the map.
     * It does not skip a hidden word.
     * It does not place the layout again.
     *
     * @param copy The copy supplies the ids and the meat words.
     * @param seats The seats map receives each id.
     * @param layout The layout supplies the x and y.
     */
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

    /**
     * The method copies the force x and y of every intent and every meat word into the map.
     * It does not skip a hidden word.
     * It does not place the layout again.
     *
     * @param copy The copy supplies the ids and the meat words.
     * @param seats The seats map receives each id.
     * @param layout The layout supplies the x and y.
     */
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

    /**
     * The method copies the radial x and y of every intent and every meat word into the map.
     * It does not skip a hidden word.
     * It does not place the layout again.
     *
     * @param copy The copy supplies the ids and the meat words.
     * @param seats The seats map receives each id.
     * @param layout The layout supplies the x and y.
     */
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

    /**
     * The method compares each picture spot with the expected seat, both measured from the focus.
     * It returns false when the focus has no expected seat.
     * It does not write a seat.
     *
     * @param picture The picture supplies the spots.
     * @param focus The focus is the origin of the comparison.
     * @param seats The seats are the expected x and y of each id.
     * @return True when every offset matches.
     */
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

    /**
     * The method checks that the squared distance from the focus to the id is under 400 squared and over 70 squared.
     * It does not move the node.
     *
     * @param picture The picture supplies the spots.
     * @param focus The focus is the ring center.
     * @param id The id is the node that should sit on the ring.
     */
    private static void assertNearRing(GraphPicture picture, String focus, String id) {
        int near = span(picture.spotX(id) - picture.spotX(focus), picture.spotY(id) - picture.spotY(focus));
        assertTrue(near < 400 * 400);
        assertTrue(near > 70 * 70);
    }

    /**
     * The method checks the stored seats of house, bird, lane, barn, and home.
     * It does not read the picture spots.
     *
     * @param pane The pane holds the stored seats.
     * @param houseX The houseX is the stored house x.
     * @param houseY The houseY is the stored house y.
     * @param birdX The birdX is the stored bird x.
     * @param birdY The birdY is the stored bird y.
     * @param laneX The laneX is the stored lane x.
     * @param laneY The laneY is the stored lane y.
     * @param barnX The barnX is the stored barn x.
     * @param barnY The barnY is the stored barn y.
     * @param homeX The homeX is the stored home x.
     * @param homeY The homeY is the stored home y.
     */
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

    /**
     * The method returns the squared length of the two offsets.
     * It does not take a square root.
     *
     * @param dx The dx is the horizontal offset.
     * @param dy The dy is the vertical offset.
     * @return The sum of the squared offsets.
     */
    private static int span(int dx, int dy) {
        return dx * dx + dy * dy;
    }
}
/*****************************************************************************************
 * End of Class: GraphFocusLayoutTest.java 122026
 ****************************************************************************************/

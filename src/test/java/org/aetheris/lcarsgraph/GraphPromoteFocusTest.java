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

import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A promoted meat word opens as its own intent.
 * A double-click on that intent shows it.
 * The window stayed closed.
 *
 * @author clayl (2026-12-01)
 */
class GraphPromoteFocusTest {

    /**
     * A promoted meat word opens on itself, and a second double-click on its name does the same.
     * Shelter holds the words house and bird. The layout is placed and the zoom is 100.
     * House is picked and PROMOTE runs.
     * House is an intent, bird stays a meat word, and house has no tether.
     * The shelter box does not contain the house spot.
     * A double-click on the house spot focuses house.
     * House and shelter are shown, bird is not, the zoom stays 100, and the page is 12.
     * Focus is released. The name point sits outside the house box.
     * A double-click on that point focuses house again, and house and shelter stay shown.
     * The test does not open a window.
     */
    @Test
    void aPromotedIntentOpensOnItself() throws Exception {
        GraphModel model = new GraphModel("promote-focus");
        model.addIntent("shelter");
        model.takeWords("shelter", "house bird");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.forceLayout().place(model, 0, 0, 20);
                pane.picture().seatZoom(100);
                pane.pick("house", false);
                pane.onControl("PROMOTE");
                GraphPicture picture = pane.picture();
                assertTrue(model.hasIntent("house"));
                assertFalse(model.meatWords("shelter").contains("house"));
                assertTrue(model.meatWords("shelter").contains("bird"));
                assertEquals(null, model.tether("house"));
                assertFalse(contains(picture, "shelter", picture.spotX("house"), picture.spotY("house")));
                doubleClick(picture, picture.screen(picture.spotX("house")), picture.screen(picture.spotY("house")));
                assertEquals("house", pane.focusId());
                assertTrue(pane.shown("house"));
                assertTrue(pane.shown("shelter"));
                assertFalse(pane.shown("bird"));
                assertEquals(100, picture.zoomPercent());
                assertEquals(12, pane.page());
                pane.releaseFocus();
                int nameX = picture.spotX("house") + picture.width("house") / 2 + 4;
                int nameY = picture.spotY("house") - 8;
                assertFalse(ringContains(picture, "house", nameX, nameY));
                doubleClick(picture, picture.screen(nameX), picture.screen(nameY));
                assertEquals("house", pane.focusId());
                assertTrue(pane.shown("house"));
                assertTrue(pane.shown("shelter"));
                assertEquals(100, picture.zoomPercent());
            }
        });
    }

    /**
     * A name point inside the old shelter box focuses the promoted intent.
     * Shelter holds house. Twelve mates are related from shelter.
     * The layout is placed, the zoom is 100, and house is promoted.
     * House is seated on the shelter point.
     * The name point is inside the shelter box and outside the house box.
     * A double-click there focuses house. House and shelter are shown. The zoom stays 100.
     * The test does not open a window.
     */
    @Test
    void aNameInsideTheOldRingFocusesThePromotedIntent() throws Exception {
        GraphModel model = new GraphModel("promote-nest");
        model.addIntent("shelter");
        model.takeWords("shelter", "house");
        for (int i = 0; i < 12; i++) {
            String other = "mate" + i;
            model.addIntent(other);
            model.relate("supports", "shelter", other);
        }
        final GraphPane pane = pane(model);
        pane.picture().measure(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.forceLayout().place(model, 0, 0, 20);
                pane.picture().seatZoom(100);
                assertTrue(model.promote("house"));
                int sx = pane.layoutX("shelter");
                int sy = pane.layoutY("shelter");
                pane.forceLayout().seat("house", sx, sy);
                GraphPicture picture = pane.picture();
                int nameX = picture.spotX("house") + picture.width("house") / 2 + 4;
                int nameY = picture.spotY("house") - 8;
                assertTrue(contains(picture, "shelter", nameX, nameY));
                assertFalse(ringContains(picture, "house", nameX, nameY));
                doubleClick(picture, picture.screen(nameX), picture.screen(nameY));
                assertEquals("house", pane.focusId());
                assertTrue(pane.shown("house"));
                assertTrue(pane.shown("shelter"));
                assertEquals(100, picture.zoomPercent());
            }
        });
    }

    /**
     * A promoted word stays on a contains link to its parent and to the linked intent.
     * Shelter holds house and bird. House is linked from shelter to yard.
     * Shelter is focused, house is picked, and PROMOTE runs.
     * House is an intent, bird stays a meat word, and house has no tether and no word edges.
     * Shelter and yard each contain house. Focus stays on shelter.
     * Shelter, house, and bird are shown.
     * A double-click on the house spot focuses house.
     * House, shelter, and yard are shown. Bird is not. The zoom stays 100.
     * The test does not open a window.
     */
    @Test
    void aPromotedIntentStaysLinkedToItsParent() throws Exception {
        GraphModel model = new GraphModel("promote-link");
        model.addIntent("shelter");
        model.addIntent("yard");
        model.takeWords("shelter", "house bird");
        model.linkWord("house", "shelter", "yard");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.forceLayout().place(model, 0, 0, 20);
                pane.picture().seatZoom(100);
                pane.focusIntent("shelter");
                pane.pick("house", false);
                pane.onControl("PROMOTE");
                assertTrue(model.hasIntent("house"));
                assertFalse(model.meatWords("shelter").contains("house"));
                assertTrue(model.meatWords("shelter").contains("bird"));
                assertEquals(null, model.tether("house"));
                assertEquals(List.of(), model.wordEdges("house"));
                assertEquals(List.of("house"), model.targets("shelter", "contains"));
                assertEquals(List.of("house"), model.targets("yard", "contains"));
                assertEquals("shelter", pane.focusId());
                assertTrue(pane.shown("shelter"));
                assertTrue(pane.shown("house"));
                assertTrue(pane.shown("bird"));
                GraphPicture picture = pane.picture();
                doubleClick(picture, picture.screen(picture.spotX("house")), picture.screen(picture.spotY("house")));
                assertEquals("house", pane.focusId());
                assertTrue(pane.shown("house"));
                assertTrue(pane.shown("shelter"));
                assertTrue(pane.shown("yard"));
                assertFalse(pane.shown("bird"));
                assertEquals(100, picture.zoomPercent());
            }
        });
    }

    /**
     * The method tests a point against the box centered on one spot.
     * The box uses the picture width and height. The right edge and the bottom edge are open.
     * The method does not paint.
     *
     * @param picture The picture that holds the spot.
     * @param id The id is the node.
     * @param x The x value is the point.
     * @param y The y value is the point.
     * @return True when the point is inside the box.
     */
    private static boolean contains(GraphPicture picture, String id, int x, int y) {
        int wide = picture.width(id);
        int high = picture.height(id);
        int left = picture.spotX(id) - wide / 2;
        int top = picture.spotY(id) - high / 2;
        return x >= left && x < left + wide && y >= top && y < top + high;
    }

    /**
     * The method asks contains for the same point.
     * It does not measure a second ring and it does not paint.
     *
     * @param picture The picture that holds the spot.
     * @param id The id is the node.
     * @param x The x value is the point.
     * @param y The y value is the point.
     * @return The contains result.
     */
    private static boolean ringContains(GraphPicture picture, String id, int x, int y) {
        return contains(picture, id, x, y);
    }

    /**
     * The method posts a button press and release, then a second press and release.
     * Both pairs use button one, the same time, and the same point. The second pair has click count two.
     * The method does not set the zoom.
     *
     * @param picture The picture that receives the events.
     * @param x The x value is the point.
     * @param y The y value is the point.
     */
    private static void doubleClick(GraphPicture picture, int x, int y) {
        long when = System.currentTimeMillis();
        picture.dispatchEvent(new MouseEvent(
                picture, MouseEvent.MOUSE_PRESSED, when, 0, x, y, 1, false, MouseEvent.BUTTON1));
        picture.dispatchEvent(new MouseEvent(
                picture, MouseEvent.MOUSE_RELEASED, when, 0, x, y, 1, false, MouseEvent.BUTTON1));
        picture.dispatchEvent(new MouseEvent(
                picture, MouseEvent.MOUSE_PRESSED, when, 0, x, y, 2, false, MouseEvent.BUTTON1));
        picture.dispatchEvent(new MouseEvent(
                picture, MouseEvent.MOUSE_RELEASED, when, 0, x, y, 2, false, MouseEvent.BUTTON1));
    }

    /**
     * The method builds the pane on the event thread.
     * The model is left as it was passed.
     *
     * @param model The model is the graph.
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
 * End of Class: GraphPromoteFocusTest.java 122026
 ****************************************************************************************/

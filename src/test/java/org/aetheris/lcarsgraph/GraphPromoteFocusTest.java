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

    private static boolean contains(GraphPicture picture, String id, int x, int y) {
        int wide = picture.width(id);
        int high = picture.height(id);
        int left = picture.spotX(id) - wide / 2;
        int top = picture.spotY(id) - high / 2;
        return x >= left && x < left + wide && y >= top && y < top + high;
    }

    private static boolean ringContains(GraphPicture picture, String id, int x, int y) {
        return contains(picture, id, x, y);
    }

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

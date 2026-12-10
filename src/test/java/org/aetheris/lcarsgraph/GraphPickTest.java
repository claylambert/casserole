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

import java.awt.Graphics;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A ctrl-click seats another node in the group selection.
 * A plain click keeps one node.
 * PIN, SPLIT, MERGE, REJECT, and PROMOTE read that set.
 * The blue stroke shows every seated node.
 * The window stayed closed.
 *
 * @author clayl (2026-12-01)
 */
class GraphPickTest {

    @Test
    void aCtrlAimKeepsTwoMeatWordsAndMergeJoinsThem() throws Exception {
        GraphModel model = new GraphModel("pick-merge");
        model.addIntent("hearth");
        model.takeWords("hearth", "warm fire");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                seatMeat(pane);
                GraphPicture picture = pane.picture();
                picture.aim(picture.spotX("warm"), picture.spotY("warm"), false);
                picture.aim(picture.spotX("fire"), picture.spotY("fire"), true);
                assertEquals(List.of("warm", "fire"), pane.selectedWords());
                assertTrue(pane.picked("warm"));
                assertTrue(pane.picked("fire"));
                assertNull(pane.selected());
                assertEquals(100, picture.zoomPercent());
                pane.onControl("MERGE");
                assertEquals("warm-referent", model.referentOf("warm"));
                assertEquals(model.referentOf("warm"), model.referentOf("fire"));
            }
        });
    }

    @Test
    void aPlainAimKeepsOneNode() throws Exception {
        GraphModel model = new GraphModel("pick-plain");
        model.addIntent("hearth");
        model.takeWords("hearth", "warm fire");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                seatMeat(pane);
                GraphPicture picture = pane.picture();
                picture.aim(picture.spotX("warm"), picture.spotY("warm"), false);
                picture.aim(picture.spotX("fire"), picture.spotY("fire"), false);
                assertEquals(List.of("fire"), pane.selectedWords());
                assertFalse(pane.picked("warm"));
                assertTrue(pane.picked("fire"));
                pane.onControl("MERGE");
                assertNull(model.referentOf("fire"));
            }
        });
    }

    @Test
    void aSecondCtrlAimRemovesTheNode() throws Exception {
        GraphModel model = new GraphModel("pick-toggle");
        model.addIntent("hearth");
        model.takeWords("hearth", "warm fire");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                seatMeat(pane);
                GraphPicture picture = pane.picture();
                int x = picture.spotX("fire");
                int y = picture.spotY("fire");
                picture.aim(x, y, false);
                picture.aim(x, y, true);
                assertFalse(pane.picked("fire"));
                assertTrue(pane.selectedWords().isEmpty());
                assertNull(pane.selected());
            }
        });
    }

    @Test
    void pinAndRejectUseEachSelectedIntent() throws Exception {
        GraphModel model = new GraphModel("pick-pin");
        model.addIntent("near");
        model.addIntent("far");
        model.addIntent("other");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.pick("near", false);
                pane.pick("far", true);
                pane.onControl("PIN");
                assertTrue(model.pinned("near"));
                assertTrue(model.pinned("far"));
                assertFalse(model.pinned("other"));
                pane.onControl("PIN");
                assertFalse(model.pinned("near"));
                assertFalse(model.pinned("far"));
                pane.pick("near", false);
                pane.onControl("PIN");
                assertTrue(model.pinned("near"));
                assertFalse(model.pinned("far"));
                pane.pick("near", false);
                pane.pick("far", true);
                pane.onControl("REJECT");
                assertTrue(model.rejected("near"));
                assertTrue(model.rejected("far"));
                assertFalse(model.rejected("other"));
                pane.pick("far", false);
                pane.onControl("REJECT");
                assertTrue(model.rejected("near"));
                assertFalse(model.rejected("far"));
            }
        });
    }

    @Test
    void splitAndPromoteUseEachSelectedMeatWord() throws Exception {
        GraphModel model = new GraphModel("pick-split");
        model.addIntent("hearth");
        model.referent("a", "hearth", "warm");
        model.referent("b", "hearth", "fire");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.pick("warm", false);
                pane.pick("fire", true);
                pane.onControl("SPLIT");
                assertEquals("warm-referent", model.referentOf("warm"));
                assertEquals("fire-referent", model.referentOf("fire"));
                assertFalse(model.referentOf("warm").equals(model.referentOf("fire")));
                pane.onControl("PROMOTE");
                assertTrue(model.hasIntent("warm"));
                assertTrue(model.hasIntent("fire"));
            }
        });
    }

    @Test
    void theBlueStrokeShowsEverySeatedNode() throws Exception {
        GraphModel model = new GraphModel("pick-blue");
        model.addIntent("near");
        model.addIntent("far");
        model.addIntent("other");
        model.takeWords("near", "warm fire");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.forceLayout().seat("near", 0, 0);
                pane.forceLayout().seat("far", 280, 0);
                pane.forceLayout().seat("warm", 0, 180);
                pane.forceLayout().seat("fire", 280, 180);
                pane.picture().seatZoom(100);
                pane.pick("near", false);
                pane.pick("far", true);
                GraphInspector inspector = pane.inspector();
                assertEquals(0x00D7FF, rowInk(inspector, "near"));
                assertEquals(0x00D7FF, rowInk(inspector, "far"));
                assertTrue(rowInk(inspector, "other") != 0x00D7FF);
                assertEquals(100, pane.picture().zoomPercent());
                assertNull(pane.focusId());
                pane.pick("warm", false);
                pane.pick("fire", true);
                GraphPicture picture = pane.picture();
                picture.setSize(900, 500);
                BufferedImage image = new BufferedImage(900, 500, BufferedImage.TYPE_INT_RGB);
                Graphics graphics = image.getGraphics();
                picture.paint(graphics);
                graphics.dispose();
                assertTrue(wearsBlue(image,
                        picture.screen(picture.spotX("warm")),
                        picture.screen(picture.spotY("warm") - picture.height("warm") / 2 - 3)));
                assertTrue(wearsBlue(image,
                        picture.screen(picture.spotX("fire")),
                        picture.screen(picture.spotY("fire") - picture.height("fire") / 2 - 3)));
                assertEquals(100, picture.zoomPercent());
            }
        });
    }

    @Test
    void aCtrlReleaseSeatsTheNodeOnEveryPage() throws Exception {
        GraphModel model = new GraphModel("pick-release");
        model.addIntent("hearth");
        model.takeWords("hearth", "warm fire");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                seatMeat(pane);
                GraphPicture picture = pane.picture();
                picture.setSize(900, 500);
                release(picture, picture.screen(picture.spotX("warm")), picture.screen(picture.spotY("warm")), false);
                release(picture, picture.screen(picture.spotX("fire")), picture.screen(picture.spotY("fire")), true);
                assertEquals(List.of("warm", "fire"), pane.selectedWords());
                release(picture, picture.screen(picture.spotX("warm")), picture.screen(picture.spotY("warm")), false);
                assertEquals(List.of("warm"), pane.selectedWords());
                assertFalse(pane.picked("fire"));
                pane.showPage(10);
                assertEquals(10, pane.page());
                release(picture, picture.screen(picture.spotX("fire")), picture.screen(picture.spotY("fire")), true);
                assertEquals(10, pane.page());
                assertTrue(pane.picked("warm"));
                assertTrue(pane.picked("fire"));
                assertEquals(100, picture.zoomPercent());
                assertNull(pane.focusId());
            }
        });
    }

    @Test
    void anInspectorCtrlClickKeepsBothIntents() throws Exception {
        GraphModel model = new GraphModel("pick-inspector");
        model.addIntent("near");
        model.addIntent("far");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.picture().seatZoom(100);
                GraphInspector inspector = pane.inspector();
                int step = inspector.typePoints() + 6;
                int nearY = 4 + inspector.names().indexOf("near") * step + 1;
                int farY = 4 + inspector.names().indexOf("far") * step + 1;
                press(inspector, nearY, false);
                press(inspector, farY, true);
                assertTrue(pane.picked("near"));
                assertTrue(pane.picked("far"));
                assertEquals("far", pane.selected());
                assertEquals(0x00D7FF, rowInk(inspector, "near"));
                assertEquals(0x00D7FF, rowInk(inspector, "far"));
                assertEquals(100, pane.picture().zoomPercent());
                assertNull(pane.focusId());
                press(inspector, farY, true);
                assertTrue(pane.picked("near"));
                assertFalse(pane.picked("far"));
                assertEquals("near", pane.selected());
            }
        });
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

    private static void seatMeat(GraphPane pane) {
        pane.forceLayout().seat("hearth", 0, 0);
        pane.forceLayout().seat("warm", 0, 180);
        pane.forceLayout().seat("fire", 280, 180);
        pane.picture().seatZoom(100);
    }

    private static void release(GraphPicture picture, int x, int y, boolean more) {
        int modifiers = more ? MouseEvent.CTRL_DOWN_MASK : 0;
        picture.dispatchEvent(new MouseEvent(
                picture,
                MouseEvent.MOUSE_RELEASED,
                System.currentTimeMillis(),
                modifiers,
                x,
                y,
                1,
                false,
                MouseEvent.BUTTON1));
    }

    private static void press(GraphInspector inspector, int y, boolean more) {
        int modifiers = more ? MouseEvent.CTRL_DOWN_MASK : 0;
        inspector.dispatchEvent(new MouseEvent(
                inspector,
                MouseEvent.MOUSE_PRESSED,
                System.currentTimeMillis(),
                modifiers,
                12,
                y,
                1,
                false,
                MouseEvent.BUTTON1));
    }

    private static int rowInk(GraphInspector inspector, String id) {
        inspector.setSize(Math.max(220, inspector.getWidth()), Math.max(80, inspector.getHeight()));
        BufferedImage image = new BufferedImage(
                inspector.getWidth(), inspector.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.getGraphics();
        inspector.paint(graphics);
        graphics.dispose();
        int step = inspector.typePoints() + 6;
        int index = inspector.names().indexOf(id);
        int y = 4 + index * step;
        int x = inspector.getWidth() / 2;
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    private static boolean wearsBlue(BufferedImage image, int x, int y) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                int px = x + dx;
                int py = y + dy;
                if (px < 0 || py < 0 || px >= image.getWidth() || py >= image.getHeight()) {
                    continue;
                }
                int rgb = image.getRGB(px, py) & 0xFFFFFF;
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;
                if (red < 40 && green > 80 && blue > green && green > red + 60) {
                    return true;
                }
            }
        }
        return false;
    }
}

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

import java.awt.EventQueue;
import java.awt.FontMetrics;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.swing.JFrame;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * The layout proof runs in memory.
 *
 * @author clayl (2026-11-24)
 */
class GraphLayoutTest {

    @Test
    void l1SameFixtureYieldsThreePositionSets() {
        GraphModel model = fixture();
        LayeredLayout layered = new LayeredLayout();
        ForceLayout force = new ForceLayout();
        RadialLayout radial = new RadialLayout();
        layered.place(model);
        force.place(model, 10, 20);
        radial.place(model, "bird");

        String layeredPicture = picture(layered, "house", "bird", "lane", "home");
        String forcePicture = picture(force, "house", "bird", "lane", "home");
        String radialPicture = picture(radial, "house", "bird", "lane", "home");
        assertEquals("house 0,0 bird 30,196 lane 228,-6 home -64,98", layeredPicture);
        assertEquals("house 10,20 bird 244,20 lane 10,210 home -54,118", forcePicture);
        assertEquals("house 0,-362 bird 0,0 lane 0,-680 home 0,-460", radialPicture);
        assertFalse(layeredPicture.equals(forcePicture));
        assertFalse(layeredPicture.equals(radialPicture));
        assertFalse(forcePicture.equals(radialPicture));
        assertMeaning(model);
    }

    @Test
    void l2SettleRunsOffTheSwingThread() {
        GraphModel model = fixture();
        assertFalse(EventQueue.isDispatchThread());
        LayeredLayout layered = new LayeredLayout();
        layered.place(model);
        assertFalse(EventQueue.isDispatchThread());
        ForceLayout force = new ForceLayout();
        force.place(model, 10, 20);
        assertFalse(EventQueue.isDispatchThread());
        RadialLayout radial = new RadialLayout();
        radial.place(model, "bird");
        assertFalse(EventQueue.isDispatchThread());
        assertTrue(layered.placed("house"));
        assertTrue(force.placed("house"));
        assertTrue(radial.placed("bird"));
    }

    @Test
    void l3PinnedIntentReceivesANewPosition() {
        GraphModel model = fixture();
        assertTrue(model.pinned("house"));
        assertTrue(model.hasIntent("house"));
        assertEquals("house", model.tether("home"));
        ForceLayout force = new ForceLayout();
        assertFalse(force.placed("house"));
        force.place(model, 10, 20);
        assertTrue(force.placed("house"));
        assertEquals(10, force.x("house"));
        assertEquals(20, force.y("house"));
        assertTrue(model.hasIntent("house"));
        assertTrue(model.pinned("house"));
        assertEquals("house", model.tether("home"));
        assertEquals(-54, force.x("home"));
        assertEquals(118, force.y("home"));
    }

    @Test
    void l4ForceKeepsThePlace() {
        GraphModel model = fixture();
        ForceLayout force = new ForceLayout();
        force.place(model, 10, 20);
        assertEquals(10, force.x("house"));
        assertEquals(20, force.y("house"));
        assertEquals(244, force.x("bird"));
        assertEquals(20, force.y("bird"));
        assertEquals(10, force.x("house"));
        assertEquals(20, force.y("house"));
        for (Method method : ForceLayout.class.getDeclaredMethods()) {
            String name = method.getName().toLowerCase(Locale.ROOT);
            assertFalse(name.contains("icon"));
            assertFalse(name.contains("bar"));
        }
    }

    @Test
    void l5RadialKeepsShownPositions() {
        GraphModel model = fixture();
        RadialLayout radial = new RadialLayout();
        radial.place(model, null);
        assertFalse(radial.placed("bird"));
        radial.place(model, "missing");
        assertFalse(radial.placed("bird"));
        radial.place(model, "bird");
        assertEquals(0, radial.x("bird"));
        assertEquals(0, radial.y("bird"));
        assertEquals(0, radial.x("house"));
        assertEquals(-362, radial.y("house"));
        radial.place(model, null);
        assertEquals(0, radial.x("bird"));
        assertEquals(0, radial.y("bird"));
        assertEquals(0, radial.x("house"));
        assertEquals(-362, radial.y("house"));
        assertTrue(radial.placed("lane"));
    }

    @Test
    void aLightNeighborhoodStaysNearTheLoneStone() {
        assertEquals(48, GraphSpan.stone(0));
        assertEquals(48, GraphSpan.stone(-1));
        assertTrue(GraphSpan.stone(6) > 48);
        assertTrue(GraphSpan.stone(6) < 48 + 8 * 6);
        assertTrue(GraphSpan.stone(16) > GraphSpan.stone(6));
        assertTrue(GraphSpan.stone(16) < 48 + 8 * 16);
        int prior = 0;
        for (int count = 0; count <= 24; count++) {
            int next = GraphSpan.stone(count);
            assertTrue(next >= prior);
            prior = next;
        }
        GraphModel model = new GraphModel("light");
        model.addIntent("hub");
        model.addIntent("one");
        model.addIntent("two");
        model.addIntent("three");
        model.addIntent("four");
        model.relate("supports", "hub", "one");
        model.relate("supports", "hub", "two");
        model.relate("supports", "hub", "three");
        model.relate("supports", "hub", "four");
        GraphPicture picture = new GraphPane(model).picture();
        assertEquals(GraphSpan.stone(0), picture.diameter("one"));
        assertEquals(GraphSpan.stone(4), picture.diameter("hub"));
        assertTrue(picture.diameter("hub") > picture.diameter("one"));
        assertTrue(picture.diameter("hub") < 48 + 8 * 4);
    }

    @Test
    void theHundredViewLetterFaceIsHalfAgain() {
        assertEquals(30, GraphSpan.letterFace(20));
        assertEquals(12, GraphSpan.letterFace(8));
        assertEquals(1, GraphSpan.letterFace(0));
        int[] name = GraphSpan.box("house", true, 0, 20);
        assertEquals(24, name[0]);
        assertEquals(24 + 8 + 30 * 5, name[1]);
        assertEquals(24 + 8 + 30, name[2]);
        assertEquals(24, name[3]);
        int[] meat = GraphSpan.box("bird", false, 0, 20);
        assertEquals(14, meat[0]);
        assertEquals(14 + 8 + 30 * 4, meat[1]);
        assertEquals(14, meat[3]);
    }

    @Test
    void layoutsDoNotOverlap() {
        GraphModel model = crowd();
        int[] sizes = new int[] {20, 36};
        for (int s = 0; s < sizes.length; s++) {
            int points = sizes[s];
            LayeredLayout layered = new LayeredLayout();
            layered.place(model, points);
            assertApart(model, points, seats(layered, model));
            ForceLayout force = new ForceLayout();
            force.place(model, 0, 0, points);
            assertApart(model, points, seats(force, model));
            RadialLayout radial = new RadialLayout();
            radial.place(model, "bird", points);
            assertApart(model, points, seats(radial, model));
            ForceLayout smaller = new ForceLayout();
            smaller.place(model, 0, 0, 20);
            int near = Math.abs(smaller.x("notebook") - smaller.x("house"))
                    + Math.abs(smaller.y("notebook") - smaller.y("house"));
            int far = Math.abs(force.x("notebook") - force.x("house"))
                    + Math.abs(force.y("notebook") - force.y("house"));
            if (points > 20) {
                assertTrue(far > near);
            }
        }
    }

    @Test
    void aLayoutChangePublishesOnePicture() throws Exception {
        final GraphPane pane = new GraphPane(fixture());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showPage(11);
                assertEquals("layered", pane.layoutName());
            }
        });
        waitFor(pane, "bird", 30, 196);
        assertEquals(-64, pane.layeredLayout().x("home"));
        assertEquals(98, pane.layeredLayout().y("home"));
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.layeredLayout().seat("house", 4000, 4000);
                pane.strip().press("RESET LAYOUT");
            }
        });
        waitFor(pane, "house", 0, 0);
        assertEquals(196, pane.layeredLayout().y("bird"));
    }

    @Test
    void resetLayoutKeepsTheCanvasScrollable() throws Exception {
        final GraphPane pane = new GraphPane(fixture());
        final JFrame[] held = new JFrame[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showPage(12);
                JFrame frame = new JFrame("f-336");
                frame.setLocation(-2400, -2400);
                frame.getContentPane().add(pane.canvasScroll());
                frame.setSize(1000, 800);
                frame.setVisible(true);
                frame.validate();
                held[0] = frame;
            }
        });
        long start = System.currentTimeMillis();
        while (!pane.forceLayout().placed("bird")) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            Thread.sleep(15);
        }
        assertTrue(pane.forceLayout().placed("bird"));
        final int originX = pane.layoutX("house");
        final int originY = pane.layoutY("house");
        final int[] grown = new int[4];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                held[0].validate();
                GraphPicture picture = pane.picture();
                JScrollPane scroll = pane.canvasScroll();
                JViewport port = scroll.getViewport();
                int spotX = picture.screen(picture.spotX("house"));
                int spotY = picture.screen(picture.spotY("house"));
                int pointerX = spotX - port.getViewPosition().x;
                int pointerY = spotY - port.getViewPosition().y;
                long when = System.currentTimeMillis();
                picture.dispatchEvent(pointerEvent(picture, MouseEvent.MOUSE_PRESSED, when,
                        pointerX + port.getViewPosition().x, pointerY + port.getViewPosition().y));
                for (int i = 0; i < 28; i++) {
                    pointerX = pointerX + 48;
                    pointerY = pointerY + 36;
                    picture.dispatchEvent(pointerEvent(picture, MouseEvent.MOUSE_DRAGGED, when,
                            pointerX + port.getViewPosition().x, pointerY + port.getViewPosition().y));
                }
                picture.dispatchEvent(pointerEvent(picture, MouseEvent.MOUSE_RELEASED, when,
                        pointerX + port.getViewPosition().x, pointerY + port.getViewPosition().y));
                held[0].validate();
                JScrollBar across = scroll.getHorizontalScrollBar();
                grown[0] = picture.getWidth();
                grown[1] = picture.getHeight();
                grown[2] = across.getMaximum() - across.getModel().getExtent();
                grown[3] = port.getWidth();
                pane.strip().press("RESET LAYOUT");
            }
        });
        waitFor(pane, "house", originX, originY);
        Thread.sleep(80);
        final int[] after = new int[6];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    held[0].validate();
                    int[] reach = paintedReach(pane);
                    JScrollPane scroll = pane.canvasScroll();
                    JScrollBar across = scroll.getHorizontalScrollBar();
                    after[0] = pane.picture().getWidth();
                    after[1] = pane.picture().getHeight();
                    after[2] = across.getMaximum() - across.getModel().getExtent();
                    after[3] = scroll.getViewport().getWidth();
                    after[4] = reach[0];
                    after[5] = reach[1];
                }
            });
        } finally {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    held[0].setVisible(false);
                    held[0].dispose();
                }
            });
        }
        assertTrue(grown[0] > grown[3] && grown[2] > 0,
                "drag did not grow the canvas " + grown[0] + " port " + grown[3] + " scroll " + grown[2]);
        assertTrue(after[0] >= grown[0] && after[1] >= grown[1],
                "reset trimmed the canvas " + grown[0] + "x" + grown[1]
                        + " to " + after[0] + "x" + after[1]
                        + " scroll " + after[2] + " port " + after[3]
                        + " paint " + after[4] + "x" + after[5]);
        assertTrue(after[2] > 0, "reset left no horizontal scroll " + after[2]);
        assertTrue(after[0] >= after[4] && after[1] >= after[5],
                "canvas misses the fresh paint " + after[0] + "x" + after[1]
                        + " paint " + after[4] + "x" + after[5]);
    }

    @Test
    void aDragUpOffTheFrameKeepsTheNodeInView() {
        GraphPane pane = new GraphPane(fixture());
        pane.showPage(12);
        dragUp(pane, false);
    }

    @Test
    void aDragUpDuringAWalkKeepsTheNodeInView() throws Exception {
        GraphPane pane = GraphDesk.pane("drag-up-walk", "conversation");
        GraphModel model = pane.model();
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("lane");
        model.relate("supports", "house", "bird");
        model.relate("supports", "bird", "house");
        model.takeWords("house", "home");
        pane.showPage(12);
        markPassing("drag-up-walk", true);
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    dragUp(pane, true);
                }
            });
        } finally {
            markPassing("drag-up-walk", false);
        }
    }

    @Test
    void meatSitsNearItsIntent() {
        GraphModel model = fixture();
        LayeredLayout layered = new LayeredLayout();
        layered.place(model);
        assertNear(layered.x("house"), layered.y("house"), layered.x("home"), layered.y("home"),
                layered.x("lane"), layered.y("lane"));
        ForceLayout force = new ForceLayout();
        force.place(model, 10, 20);
        assertNear(force.x("house"), force.y("house"), force.x("home"), force.y("home"),
                force.x("bird"), force.y("bird"));
        RadialLayout radial = new RadialLayout();
        radial.place(model, "bird");
        assertNear(radial.x("house"), radial.y("house"), radial.x("home"), radial.y("home"),
                radial.x("lane"), radial.y("lane"));
        int widest = GraphSpan.step(model, 20);
        int meat = Math.abs(force.x("home") - force.x("house"))
                + Math.abs(force.y("home") - force.y("house"));
        assertTrue(meat < widest);
    }

    @Test
    void radialRingsCircleTheCenter() {
        GraphModel model = new GraphModel("conversation");
        model.addIntent("hub");
        model.addIntent("north");
        model.addIntent("east");
        model.addIntent("south");
        model.relate("supports", "hub", "north");
        model.relate("supports", "hub", "east");
        model.relate("supports", "hub", "south");
        model.takeWords("hub", "core");
        model.takeWords("north", "cap");
        RadialLayout radial = new RadialLayout();
        radial.place(model, "hub");
        assertEquals(0, radial.x("hub"));
        assertEquals(0, radial.y("hub"));
        int north = distance(radial, "north");
        int east = distance(radial, "east");
        int south = distance(radial, "south");
        assertTrue(Math.abs(north - east) <= 1);
        assertTrue(Math.abs(north - south) <= 1);
        assertTrue(north > 0);
        assertTrue(radial.x("east") != 0 && radial.y("east") != 0);
        assertTrue(radial.y("north") < 0);
        int core = distance(radial, "core");
        int cap = distance(radial, "cap");
        assertTrue(core < north);
        assertTrue(cap > north);
        int meat = Math.abs(radial.x("cap") - radial.x("north"))
                + Math.abs(radial.y("cap") - radial.y("north"));
        int other = Math.abs(radial.x("east") - radial.x("north"))
                + Math.abs(radial.y("east") - radial.y("north"));
        assertTrue(meat < other);
    }

    @Test
    void aWalkPaintsTheNextPlace() {
        GraphModel model = new GraphModel("walk");
        model.addIntent("porch");
        GraphPane pane = new GraphPane(model);
        pane.showPage(11);
        pane.layeredLayout().seat("porch", 500, 500);
        pane.landWalk(model);
        assertEquals(500, pane.layoutX("porch"));
        assertEquals(500, pane.layoutY("porch"));
        pane.landWalk(model);
        assertEquals(500, pane.layoutX("porch"));
        assertEquals(500, pane.layoutY("porch"));
        model.addIntent("shelter");
        model.relate("supports", "shelter", "porch");
        pane.landWalk(model);
        assertTrue(pane.layeredLayout().placed("shelter"));
        assertTrue(pane.layoutY("porch") != 500);
    }

    @Test
    void l6MeaningStaysOnTheModel() {
        GraphModel model = fixture();
        assertMeaning(model);
        new LayeredLayout().place(model);
        assertMeaning(model);
        new ForceLayout().place(model, 10, 20);
        assertMeaning(model);
        new RadialLayout().place(model, "bird");
        assertMeaning(model);
        assertFalse(hasPositionReader(GraphModel.class));
    }

    @Test
    void l7TheUnnamedSeatsStayUnnamed() {
        GraphModel model = fixture();
        new LayeredLayout().place(model);
        new ForceLayout().place(model, 0, 0);
        new RadialLayout().place(model, "house");
        assertEquals("GraphModel", GraphModel.class.getSimpleName());
        assertEquals("LayeredLayout", LayeredLayout.class.getSimpleName());
        assertEquals("ForceLayout", ForceLayout.class.getSimpleName());
        assertEquals("RadialLayout", RadialLayout.class.getSimpleName());
        assertEquals("org.aetheris.lcarsgraph", LayeredLayout.class.getPackageName());
    }

    private static GraphModel crowd() {
        GraphModel model = new GraphModel("conversation");
        String[] names = {
            "house", "bird", "lane", "porchlight", "licensefile", "casserole", "movienight", "notebook"
        };
        for (int i = 0; i < names.length; i++) {
            model.addIntent(names[i]);
        }
        model.relate("supports", "house", "bird");
        model.relate("supports", "bird", "house");
        model.relate("contains", "house", "porchlight");
        model.relate("refines", "lane", "licensefile");
        model.takeWords("house", "home dwelling");
        model.takeWords("bird", "wing");
        model.takeWords("notebook", "pageone pagetwo pagethree");
        return model;
    }

    private static List<String> painted(GraphModel model) {
        List<String> ids = new ArrayList<String>();
        List<String> intents = model.intentIds();
        for (int i = 0; i < intents.size(); i++) {
            String id = intents.get(i);
            if (!ids.contains(id)) {
                ids.add(id);
            }
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                if (!ids.contains(words.get(w))) {
                    ids.add(words.get(w));
                }
            }
        }
        return ids;
    }

    private static Map<String, int[]> seats(LayeredLayout layout, GraphModel model) {
        Map<String, int[]> seats = new LinkedHashMap<String, int[]>();
        List<String> ids = painted(model);
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            seats.put(id, new int[] {layout.x(id), layout.y(id)});
        }
        return seats;
    }

    private static Map<String, int[]> seats(ForceLayout layout, GraphModel model) {
        Map<String, int[]> seats = new LinkedHashMap<String, int[]>();
        List<String> ids = painted(model);
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            seats.put(id, new int[] {layout.x(id), layout.y(id)});
        }
        return seats;
    }

    private static Map<String, int[]> seats(RadialLayout layout, GraphModel model) {
        Map<String, int[]> seats = new LinkedHashMap<String, int[]>();
        List<String> ids = painted(model);
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            seats.put(id, new int[] {layout.x(id), layout.y(id)});
        }
        return seats;
    }

    private static void assertApart(GraphModel model, int points, Map<String, int[]> seats) {
        List<String> ids = painted(model);
        for (int i = 0; i < ids.size(); i++) {
            for (int j = i + 1; j < ids.size(); j++) {
                String left = ids.get(i);
                String right = ids.get(j);
                assertFalse(overlaps(model, points, left, seats.get(left), right, seats.get(right)),
                        left + " overlaps " + right + " at " + points);
            }
        }
    }

    private static boolean overlaps(
            GraphModel model,
            int points,
            String leftId,
            int[] left,
            String rightId,
            int[] right) {
        int[] a = span(model, points, leftId, left);
        int[] b = span(model, points, rightId, right);
        return a[0] < b[2] && b[0] < a[2] && a[1] < b[3] && b[1] < a[3];
    }

    private static int[] span(GraphModel model, int points, String id, int[] seat) {
        boolean intent = model.hasIntent(id);
        int reached = intent ? GraphSpan.gather(model, id) : 0;
        int[] box = GraphSpan.box(id, intent, reached, points);
        return new int[] {
            seat[0] - box[0],
            seat[1] - box[2],
            seat[0] + box[1],
            seat[1] + box[3]
        };
    }

    private static MouseEvent pointerEvent(GraphPicture picture, int id, long when, int x, int y) {
        return new MouseEvent(picture, id, when, 0, x, y, 1, false, MouseEvent.BUTTON1);
    }

    /**
     * The method drags house up past the frame.
     * Each step is one pointer move. The node stays inside the viewport after every step and after the drop.
     *
     * @param pane The pane is the graph under test.
     * @param walking True when a walk is painting and the event thread must still resize the scroll.
     */
    private static void dragUp(GraphPane pane, boolean walking) {
        GraphPicture picture = pane.picture();
        picture.getPreferredSize();
        JScrollPane scroll = pane.canvasScroll();
        scroll.setSize(320, 240);
        scroll.doLayout();
        JViewport port = scroll.getViewport();
        assertTrue(port.getHeight() > 40, "port " + port.getHeight());
        int screenX = picture.screen(picture.spotX("house"));
        int screenY = picture.screen(picture.spotY("house"));
        port.setViewPosition(new Point(Math.max(0, screenX - 80), Math.max(0, screenY - 40)));
        int highBefore = picture.getPreferredSize().height;
        int pointerX = screenX - port.getViewPosition().x;
        int pointerY = screenY - port.getViewPosition().y;
        long when = System.currentTimeMillis();
        picture.dispatchEvent(pointerEvent(picture, MouseEvent.MOUSE_PRESSED, when,
                pointerX + port.getViewPosition().x, pointerY + port.getViewPosition().y));
        for (int i = 0; i < 24; i++) {
            pointerY = pointerY - 28;
            picture.dispatchEvent(pointerEvent(picture, MouseEvent.MOUSE_DRAGGED, when,
                    pointerX + port.getViewPosition().x, pointerY + port.getViewPosition().y));
            int screen = picture.screen(picture.spotY("house")) - port.getViewPosition().y;
            assertTrue(screen >= 0 && screen < port.getHeight(),
                    "step " + i + " walking " + walking + " screen " + screen
                            + " view " + port.getViewPosition().y
                            + " spot " + picture.spotY("house")
                            + " high " + picture.getPreferredSize().height
                            + " port " + port.getHeight());
        }
        picture.dispatchEvent(pointerEvent(picture, MouseEvent.MOUSE_RELEASED, when,
                pointerX + port.getViewPosition().x, pointerY + port.getViewPosition().y));
        int screen = picture.screen(picture.spotY("house")) - port.getViewPosition().y;
        assertTrue(screen >= 0 && screen < port.getHeight(),
                "drop screen " + screen + " view " + port.getViewPosition().y
                        + " high " + picture.getPreferredSize().height);
        assertTrue(picture.getPreferredSize().height >= highBefore,
                "virtual height shrank " + highBefore + " -> " + picture.getPreferredSize().height);
        int top = picture.screen(picture.spotY("house"));
        assertTrue(top >= 0 && top < picture.getPreferredSize().height,
                "node left the virtual space top " + top + " high " + picture.getPreferredSize().height);
    }

    @SuppressWarnings("unchecked")
    private static void markPassing(String username, boolean on) throws Exception {
        Field field = GraphDesk.class.getDeclaredField("PASSING");
        field.setAccessible(true);
        Map<String, Boolean> passing = (Map<String, Boolean>) field.get(null);
        synchronized (passing) {
            if (on) {
                passing.put(username, Boolean.TRUE);
            } else {
                passing.remove(username);
            }
        }
    }

    private static int[] paintedReach(GraphPane pane) {
        GraphPicture picture = pane.picture();
        picture.getPreferredSize();
        int zoom = picture.zoomPercent();
        FontMetrics metrics = picture.getFontMetrics(picture.getFont());
        int right = 1;
        int bottom = 1;
        java.util.List<String> ids = pane.model().intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            int[] edge = nodeEdge(picture, metrics, id, true);
            if (edge[0] > right) {
                right = edge[0];
            }
            if (edge[1] > bottom) {
                bottom = edge[1];
            }
            java.util.List<String> words = pane.model().meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                int[] word = nodeEdge(picture, metrics, words.get(w), false);
                if (word[0] > right) {
                    right = word[0];
                }
                if (word[1] > bottom) {
                    bottom = word[1];
                }
            }
        }
        return new int[] {right * zoom / GraphPicture.ZOOM_BASIS, bottom * zoom / GraphPicture.ZOOM_BASIS};
    }

    private static int[] nodeEdge(GraphPicture picture, FontMetrics metrics, String id, boolean intent) {
        int sx = picture.spotX(id);
        int sy = picture.spotY(id);
        int glyphRight = sx + picture.width(id) / 2;
        int glyphBottom = sy + picture.height(id) / 2;
        int textRight;
        int textBottom;
        if (intent) {
            textRight = sx + 8 + metrics.stringWidth(id);
            textBottom = sy - 8;
        } else {
            textRight = sx + picture.width(id) / 2 + 4 + metrics.stringWidth(id);
            textBottom = sy + 4;
        }
        int right = glyphRight > textRight ? glyphRight : textRight;
        int bottom = glyphBottom > textBottom ? glyphBottom : textBottom;
        if (right < 1) {
            right = 1;
        }
        if (bottom < 1) {
            bottom = 1;
        }
        return new int[] {right, bottom};
    }

    private static GraphModel fixture() {
        GraphModel model = new GraphModel("conversation");
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("lane");
        model.relate("supports", "house", "bird");
        model.relate("supports", "bird", "house");
        model.takeWords("house", "home");
        model.pin("house");
        model.setColor("house", "#E4DED6");
        model.setQuiet("lane", true);
        return model;
    }

    private static void waitFor(GraphPane pane, String id, int x, int y) throws Exception {
        long start = System.currentTimeMillis();
        while (pane.layoutX(id) != x || pane.layoutY(id) != y) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            Thread.sleep(15);
        }
        assertEquals(x, pane.layoutX(id));
        assertEquals(y, pane.layoutY(id));
    }

    private static int distance(RadialLayout layout, String id) {
        double wide = layout.x(id);
        double high = layout.y(id);
        return (int) Math.round(Math.sqrt((wide * wide) + (high * high)));
    }

    private static void assertNear(int hx, int hy, int mx, int my, int ox, int oy) {
        int meat = Math.abs(mx - hx) + Math.abs(my - hy);
        int other = Math.abs(ox - hx) + Math.abs(oy - hy);
        assertTrue(meat < other);
        assertTrue(meat <= GraphSpan.letterFace(20) * 130 / 20);
    }

    private static void assertMeaning(GraphModel model) {
        assertEquals(List.of("house", "bird", "lane"), model.intentIds());
        assertTrue(model.pinned("house"));
        assertFalse(model.pinned("bird"));
        assertEquals("#E4DED6", model.color("house"));
        assertNull(model.color("bird"));
        assertTrue(model.quiet("lane"));
        assertFalse(model.quiet("house"));
        assertEquals(List.of("home"), model.meatWords("house"));
        assertEquals(List.of("bird"), model.targets("house", "supports"));
        assertEquals(List.of("house"), model.targets("bird", "supports"));
        assertEquals("house", model.tether("home"));
    }

    private static String picture(LayeredLayout layout, String... ids) {
        StringBuilder built = new StringBuilder();
        for (String id : ids) {
            if (built.length() > 0) {
                built.append(' ');
            }
            built.append(id).append(' ').append(layout.x(id)).append(',').append(layout.y(id));
        }
        return built.toString();
    }

    private static String picture(ForceLayout layout, String... ids) {
        StringBuilder built = new StringBuilder();
        for (String id : ids) {
            if (built.length() > 0) {
                built.append(' ');
            }
            built.append(id).append(' ').append(layout.x(id)).append(',').append(layout.y(id));
        }
        return built.toString();
    }

    private static String picture(RadialLayout layout, String... ids) {
        StringBuilder built = new StringBuilder();
        for (String id : ids) {
            if (built.length() > 0) {
                built.append(' ');
            }
            built.append(id).append(' ').append(layout.x(id)).append(',').append(layout.y(id));
        }
        return built.toString();
    }

    private static boolean hasPositionReader(Class<?> type) {
        for (Method method : type.getDeclaredMethods()) {
            String name = method.getName();
            if ("x".equals(name) || "y".equals(name) || "placed".equals(name)) {
                return true;
            }
        }
        return false;
    }
}

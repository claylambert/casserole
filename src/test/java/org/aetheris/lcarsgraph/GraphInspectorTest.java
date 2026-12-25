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

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.casserole.app.ui.ssh.AppleScrollBar;
import org.junit.jupiter.api.Test;

/**
 * A click on an intent in the inspector centers that intent.
 * That click selects the intent.
 * The selected node and that inspector line wear the electric blue stroke.
 * The zoom stays. The closer picture stays.
 * The frame sits off the screen and is disposed.
 *
 * @author clayl (2026-11-28)
 */
class GraphInspectorTest {

    /**
     * Near sits at the origin and far sits at five thousand by four thousand.
     * The zoom is one hundred fifty. The frame sits off the screen.
     * The far row and the near row name those intents. A point above the first row and a point past the list name nothing.
     * A press on the far row selects far, paints the electric blue stroke, and centers far.
     * A press past the list leaves that selection and that stroke.
     * A press on the near row selects near, paints near, and centers near. The far row loses the stroke.
     * The zoom stays. The focus id stays empty. The frame is disposed.
     */
    @Test
    void aClickCentersTheNamedIntent() throws Exception {
        GraphModel model = new GraphModel("inspector-click");
        model.addIntent("near");
        model.addIntent("far");
        final GraphPane pane = new GraphPane(model);
        final JFrame[] held = new JFrame[1];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    pane.forceLayout().seat("near", 0, 0);
                    pane.forceLayout().seat("far", 5000, 4000);
                    pane.picture().seatZoom(150);
                    JFrame frame = new JFrame("f-339");
                    frame.setLocation(-2400, -2400);
                    frame.getContentPane().add(pane.canvasScroll());
                    frame.setSize(900, 700);
                    frame.setVisible(true);
                    frame.validate();
                    held[0] = frame;
                    GraphInspector inspector = pane.inspector();
                    List<String> names = inspector.names();
                    int step = inspector.typePoints() + 6;
                    int farY = 4 + names.indexOf("far") * step + 1;
                    int nearY = 4 + names.indexOf("near") * step + 1;
                    int missY = 4 + names.size() * step;
                    assertEquals("far", inspector.intentAt(farY));
                    assertEquals("near", inspector.intentAt(nearY));
                    assertNull(inspector.intentAt(3));
                    assertNull(inspector.intentAt(missY));
                    press(inspector, farY);
                    assertEquals("far", pane.selected());
                    assertEquals(new Color(0x00D7FF), GraphInspector.selectInk());
                    assertEquals(new Color(0x00D7FF), GraphPicture.selectInk());
                    assertEquals(0x00D7FF, rowInk(inspector, "far"));
                    assertEquals(150, pane.picture().zoomPercent());
                    assertNull(pane.focusId());
                    assertCentered(pane, "far");
                    press(inspector, missY);
                    assertEquals("far", pane.selected());
                    assertEquals(0x00D7FF, rowInk(inspector, "far"));
                    press(inspector, nearY);
                    assertEquals("near", pane.selected());
                    assertEquals(0x00D7FF, rowInk(inspector, "near"));
                    assertTrue(rowInk(inspector, "far") != 0x00D7FF);
                    assertEquals(150, pane.picture().zoomPercent());
                    assertNull(pane.focusId());
                    assertCentered(pane, "near");
                }
            });
        } finally {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    if (held[0] != null) {
                        held[0].setVisible(false);
                        held[0].dispose();
                    }
                }
            });
        }
    }

    /**
     * Home is selected at the origin with the zoom at one hundred.
     * The picture is painted at six hundred forty by four hundred eighty.
     * The top of the home node wears the electric blue stroke.
     * The test does not open a window.
     */
    @Test
    void aSelectedNodeWearsTheBlueStroke() throws Exception {
        GraphModel model = new GraphModel("select-stroke");
        model.addIntent("home");
        final GraphPane pane = new GraphPane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.forceLayout().seat("home", 0, 0);
                pane.picture().seatZoom(100);
                pane.select("home");
                GraphPicture picture = pane.picture();
                picture.setSize(640, 480);
                BufferedImage image = picture.fieldImage(640, 480);
                int cx = picture.screen(picture.spotX("home"));
                int top = picture.screen(picture.spotY("home") - picture.height("home") / 2 - 3);
                assertTrue(wearsBlue(image, cx, top), Integer.toHexString(image.getRGB(cx, top)));
            }
        });
    }

    /**
     * A waiting count sits on a fixed row under the inspector.
     * The row reads pending updates and the count.
     * A zero count hides the row.
     * Scrolling the list leaves the row at the bottom.
     */
    // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
    @Test
    void aPendingRowStaysUnderTheInspector() throws Exception {
        GraphModel model = new GraphModel("pending-row");
        for (int i = 0; i < 30; i++) {
            model.addIntent("aim-" + i);
        }
        final GraphPane pane = new GraphPane(model);
        final JFrame[] held = new JFrame[1];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    JFrame frame = new JFrame("f-371");
                    frame.setLocation(-2400, -2400);
                    frame.getContentPane().add(pane);
                    frame.setSize(900, 500);
                    frame.setVisible(true);
                    frame.validate();
                    held[0] = frame;
                    pane.pendingUpdates(2);
                    frame.validate();
                    assertEquals("pending updates: 2", pane.pendingLine());
                    assertTrue(pane.pendingRow().isVisible());
                    JScrollPane scroll = pane.inspectorScroll();
                    assertFalse(SwingUtilities.isDescendingFrom(pane.pendingRow(), scroll.getViewport()));
                    assertSameParentFoot(pane);
                    int rowY = pane.pendingRow().getY();
                    scroll.getViewport().setViewPosition(new java.awt.Point(0, 80));
                    frame.validate();
                    assertEquals(rowY, pane.pendingRow().getY());
                    assertEquals("pending updates: 2", pane.pendingLine());
                    pane.pendingUpdates(0);
                    frame.validate();
                    assertNull(pane.pendingLine());
                    assertFalse(pane.pendingRow().isVisible());
                    assertEquals(pane.pendingRow().getParent().getHeight(), scroll.getHeight());
                }
            });
        } finally {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    if (held[0] != null) {
                        held[0].setVisible(false);
                        held[0].dispose();
                    }
                }
            });
        }
    }

    /**
     * The pending strip wears the intent-label ground.
     * The top of the fill is the label top. The bottom of the fill is the label bottom.
     * A one-pixel rule sits above that strip.
     */
    @Test
    void thePendingStripWearsTheIntentLabelGround() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("pending-ground"));
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.pendingUpdates(2);
                JComponent row = pane.pendingRow();
                row.setSize(180, 28);
                BufferedImage image = new BufferedImage(180, 28, BufferedImage.TYPE_INT_RGB);
                Graphics graphics = image.getGraphics();
                row.paint(graphics);
                graphics.dispose();
                int top = image.getRGB(90, 0) & 0xFFFFFF;
                int bottom = image.getRGB(90, 27) & 0xFFFFFF;
                assertTrue(near(top, 0x994444), Integer.toHexString(top));
                assertTrue(near(bottom, 0x662E2E), Integer.toHexString(bottom));
            }
        });
    }

    /**
     * The method reports whether two colors stay within twelve counts on each channel.
     *
     * @param rgb The painted color.
     * @param want The expected color.
     * @return True when red, green, and blue each differ by at most twelve.
     */
    private static boolean near(int rgb, int want) {
        int red = ((rgb >> 16) & 0xFF) - ((want >> 16) & 0xFF);
        int green = ((rgb >> 8) & 0xFF) - ((want >> 8) & 0xFF);
        int blue = (rgb & 0xFF) - (want & 0xFF);
        return Math.abs(red) <= 12 && Math.abs(green) <= 12 && Math.abs(blue) <= 12;
    }

    /**
     * The pending row and the inspector scroll share one parent.
     * The row sits on the bottom of that parent.
     * The scroll ends at or above the row.
     *
     * @param pane The pane is the graph under test.
     */
    private static void assertSameParentFoot(GraphPane pane) {
        java.awt.Component row = pane.pendingRow();
        java.awt.Component parent = row.getParent();
        assertTrue(parent != null);
        assertEquals(parent.getHeight(), row.getY() + row.getHeight());
        JScrollPane scroll = pane.inspectorScroll();
        assertTrue(scroll.getParent() == parent);
        assertTrue(scroll.getY() + scroll.getHeight() <= row.getY());
    }

    /**
     * A disabled intent name paints grey.
     * The selected row still wears the electric blue stroke.
     */
    // @aa-sdd L40 aetheris-plan-f-343.001.md FINESSE:f-343
    @Test
    void aDisabledIntentNameIsGrey() throws Exception {
        GraphModel model = new GraphModel("inspector-grey");
        model.addIntent("live");
        model.addIntent("gone");
        model.seatDisabled("gone", true);
        final GraphPane pane = new GraphPane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.select("gone");
                GraphInspector inspector = pane.inspector();
                inspector.seatType(20);
                inspector.setSize(240, 120);
                BufferedImage image = new BufferedImage(240, 120, BufferedImage.TYPE_INT_RGB);
                Graphics graphics = image.getGraphics();
                inspector.paint(graphics);
                graphics.dispose();
                assertEquals("gone", pane.selected());
                assertTrue(brightInk(image, 8, 90, 10, 22), "live");
                assertFalse(brightInk(image, 8, 90, 36, 48));
                assertTrue(greyInk(image, 8, 90, 36, 48), "gone");
                assertTrue(wearsBlue(image, 120, 30), Integer.toHexString(image.getRGB(120, 30)));
            }
        });
    }

    /**
     * A mood intent name paints sapphire.
     * A derived intent name stays the ice ink.
     * A disabled mood name stays grey.
     * The selected row still wears the electric blue stroke.
     */
    @Test
    void aMoodIntentNameIsSapphire() throws Exception {
        GraphModel model = new GraphModel("inspector-mood");
        model.addIntent("house");
        model.seatMood(List.of("calm"), true, "calm");
        model.addIntent("spent");
        model.seatMood(List.of("calm", "quiet"), true, "calm quiet");
        model.seatDisabled("quiet", true);
        final GraphPane pane = new GraphPane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.select("calm");
                GraphInspector inspector = pane.inspector();
                inspector.seatType(20);
                inspector.setSize(240, 160);
                BufferedImage image = new BufferedImage(240, 160, BufferedImage.TYPE_INT_RGB);
                Graphics graphics = image.getGraphics();
                inspector.paint(graphics);
                graphics.dispose();
                assertEquals(List.of("house", "calm", "spent", "quiet"), inspector.names());
                assertTrue(brightInk(image, 8, 90, 10, 22), "house");
                assertTrue(sapphireInk(image, 8, 90, 36, 48), "calm");
                assertFalse(brightInk(image, 8, 90, 36, 48));
                assertTrue(brightInk(image, 8, 90, 62, 74), "spent");
                assertTrue(greyInk(image, 8, 90, 88, 100), "quiet");
                assertTrue(wearsBlue(image, 120, 30), Integer.toHexString(image.getRGB(120, 30)));
            }
        });
    }

    /**
     * The method scans a rectangle for ice ink.
     *
     * @param image The painted inspector.
     * @param x0 The left of the rectangle.
     * @param x1 The right of the rectangle.
     * @param y0 The top of the rectangle.
     * @param y1 The bottom of the rectangle.
     * @return True when a pixel has red above one hundred eighty and blue above two hundred.
     */
    private static boolean brightInk(BufferedImage image, int x0, int x1, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int rgb = image.getRGB(x, y) & 0xFFFFFF;
                int red = (rgb >> 16) & 0xFF;
                int blue = rgb & 0xFF;
                if (red > 180 && blue > 200) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The method scans a rectangle for sapphire ink.
     *
     * @param image The painted inspector.
     * @param x0 The left of the rectangle.
     * @param x1 The right of the rectangle.
     * @param y0 The top of the rectangle.
     * @param y1 The bottom of the rectangle.
     * @return True when a pixel has red under one hundred forty, green above ninety and under one hundred eighty, and blue above two hundred and above green.
     */
    private static boolean sapphireInk(BufferedImage image, int x0, int x1, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int rgb = image.getRGB(x, y) & 0xFFFFFF;
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;
                if (red < 140 && green > 90 && green < 180 && blue > 200 && blue > green) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The method scans a rectangle for grey ink.
     * The ground color 0x2A1B42 is skipped.
     *
     * @param image The painted inspector.
     * @param x0 The left of the rectangle.
     * @param x1 The right of the rectangle.
     * @param y0 The top of the rectangle.
     * @param y1 The bottom of the rectangle.
     * @return True when red sits from forty-nine through one hundred forty-three and the channel gaps sum to less than eighty.
     */
    private static boolean greyInk(BufferedImage image, int x0, int x1, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int rgb = image.getRGB(x, y) & 0xFFFFFF;
                if (rgb == 0x2A1B42) {
                    continue;
                }
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;
                int apart = Math.abs(red - green) + Math.abs(red - blue);
                if (red > 0x30 && red < 0x90 && apart < 80) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The method paints the inspector and reads the middle of the named row.
     * The inspector is sized at least two hundred twenty wide and eighty high.
     *
     * @param inspector The inspector under test.
     * @param id The intent name on the row.
     * @return The row color without the alpha byte.
     */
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

    /**
     * The method looks two pixels each way from the point.
     * A pixel outside the image is skipped.
     *
     * @param image The painted picture.
     * @param x The center across.
     * @param y The center down.
     * @return True when a nearby pixel has red under forty, green above eighty, blue above green, and green more than sixty above red.
     */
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

    /**
     * The method posts a left press at x twelve and the given row.
     * No modifier keys are held.
     *
     * @param inspector The inspector that receives the press.
     * @param y The row coordinate.
     */
    private static void press(GraphInspector inspector, int y) {
        inspector.dispatchEvent(new MouseEvent(
                inspector,
                MouseEvent.MOUSE_PRESSED,
                System.currentTimeMillis(),
                0,
                12,
                y,
                1,
                false,
                MouseEvent.BUTTON1));
    }

    /**
     * The method checks that the named node sits at the center of the viewport.
     * The viewport must already be wider and taller than one pixel.
     *
     * @param pane The pane is the graph under test.
     * @param id The intent that should sit at the center.
     */
    private static void assertCentered(GraphPane pane, String id) {
        JViewport port = (JViewport) pane.picture().getParent();
        assertTrue(port.getWidth() > 1 && port.getHeight() > 1);
        int zx = pane.picture().screen(pane.picture().spotX(id));
        int zy = pane.picture().screen(pane.picture().spotY(id));
        assertEquals(port.getWidth() / 2, zx - port.getViewPosition().x);
        assertEquals(port.getHeight() / 2, zy - port.getViewPosition().y);
    }

    /**
     * A list that arrives after the inspector is shown grows past the view.
     * The Apple bar then moves that list.
     * The pending row stays under the scroll pane.
     * The frame sits off the screen and is disposed.
     */
    // @aa-sdd L40 aetheris-plan-f-443.001.md FINESSE:f-443
    @Test
    void theInspectorListScrollsOnTheAppleBar() throws Exception {
        GraphModel model = new GraphModel("inspector-scroll");
        final GraphPane pane = new GraphPane(model);
        final JFrame[] held = new JFrame[1];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    JFrame frame = new JFrame("f-443");
                    frame.setLocation(-2400, -2400);
                    frame.getContentPane().add(pane);
                    frame.setSize(1111, 520);
                    frame.setVisible(true);
                    frame.validate();
                    held[0] = frame;
                    JScrollPane scroll = pane.inspectorScroll();
                    JViewport port = scroll.getViewport();
                    assertTrue(port.getHeight() > 80, "port " + port.getHeight());
                    int added = 0;
                    while (pane.inspector().getPreferredSize().height <= port.getHeight() + 400 && added < 80) {
                        model.addIntent("row-" + added);
                        added = added + 1;
                    }
                    assertTrue(added > 1, "rows " + added);
                    int want = pane.inspector().getPreferredSize().height;
                    assertTrue(pane.inspector().getHeight() < want,
                            "height " + pane.inspector().getHeight() + " want " + want);
                    Graphics graphics = new BufferedImage(Math.max(1, pane.inspector().getWidth()),
                            Math.max(1, pane.inspector().getHeight()), BufferedImage.TYPE_INT_RGB).getGraphics();
                    pane.inspector().paint(graphics);
                    graphics.dispose();
                    assertFalse(pane.inspector().isValid());
                }
            });
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    JScrollPane scroll = pane.inspectorScroll();
                    JViewport port = scroll.getViewport();
                    GraphInspector inspector = pane.inspector();
                    int want = inspector.getPreferredSize().height;
                    assertEquals(want, inspector.getHeight(),
                            "view " + inspector.getHeight() + " port " + port.getHeight());
                    assertTrue(inspector.getHeight() > port.getHeight());
                    assertFalse(inspector.getScrollableTracksViewportHeight());
                    assertTrue(inspector.getScrollableTracksViewportWidth());
                    assertEquals(240, inspector.getPreferredScrollableViewportSize().height);
                    int step = inspector.getScrollableUnitIncrement(port.getViewRect(), 1, 1);
                    assertTrue(step >= 8, "step " + step);
                    AppleScrollBar.install(scroll);
                    held[0].validate();
                    assertEquals(Boolean.TRUE, scroll.getClientProperty("casserole.apple.scroll"));
                    assertTrue(scroll.getVerticalScrollBar().isVisible());
                    assertEquals(AppleScrollBar.BAR_PX, scroll.getVerticalScrollBar().getWidth());
                    assertFalse(scroll.getHorizontalScrollBar().isVisible());
                    assertEquals(want, inspector.getHeight());
                    pane.pendingUpdates(2);
                    held[0].validate();
                    int rowY = pane.pendingRow().getY();
                    port.setViewPosition(new Point(0, 80));
                    assertEquals(80, port.getViewPosition().y);
                    assertEquals(rowY, pane.pendingRow().getY());
                    int before = port.getViewPosition().y;
                    scroll.dispatchEvent(new MouseWheelEvent(scroll, MouseWheelEvent.MOUSE_WHEEL,
                            System.currentTimeMillis(), 0, 30, 30, 0, false,
                            MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, 1));
                    assertTrue(port.getViewPosition().y >= before + step,
                            "wheel " + port.getViewPosition().y + " from " + before + " step " + step);
                    assertEquals(rowY, pane.pendingRow().getY());
                }
            });
        } finally {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    if (held[0] != null) {
                        held[0].setVisible(false);
                        held[0].dispose();
                    }
                }
            });
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphInspectorTest.java 122026
 ****************************************************************************************/

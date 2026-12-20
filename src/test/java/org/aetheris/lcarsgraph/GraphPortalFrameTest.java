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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;

import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JViewport;

import org.casserole.app.ui.ssh.AppleScrollBar;
import org.junit.jupiter.api.Test;

/**
 * The orange frame is the border of the view.
 * A larger canvas leaves it. A scroll leaves it. A resize of the view moves it.
 * The ink is #FF6600.
 * The stroke is one device pixel. The square corner stays open.
 * The window stayed closed.
 *
 * @author clayl (2026-12-07)
 */
class GraphPortalFrameTest {

    private static final int INK = 0xFF6600;

    @Test
    void theOrangeFrameIsTheViewport() {
        GraphModel model = new GraphModel("portal");
        model.addIntent("house");
        GraphPane pane = new GraphPane(model);
        JScrollPane scroll = pane.canvasScroll();
        GraphPicture picture = pane.picture();
        scroll.setSize(420, 300);
        scroll.doLayout();
        picture.setSize(1600, 1200);
        JViewport port = scroll.getViewport();
        port.setViewSize(new Dimension(1600, 1200));
        scroll.doLayout();
        assertEquals(JViewport.SIMPLE_SCROLL_MODE, port.getScrollMode());
        assertTrue(port.getWidth() > 40, "port " + port.getWidth());
        assertTrue(picture.getWidth() > port.getWidth() + 40,
                "canvas " + picture.getWidth() + " port " + port.getWidth());
        BufferedImage image = paint(picture);
        Rect frame = orangeBox(image);
        assertNear(frame.x, port.getViewPosition().x + 1, "left");
        assertNear(frame.y, port.getViewPosition().y + 1, "top");
        assertNear(frame.maxX, port.getViewPosition().x + port.getWidth() - 2, "right");
        assertNear(frame.maxY, port.getViewPosition().y + port.getHeight() - 2, "bottom");
        assertTrue(frame.maxX + 40 < picture.getWidth(), "frame reached the canvas " + frame.maxX);
        assertEquals(INK, image.getRGB(frame.x, frame.midY()) & 0xFFFFFF);
        int heldRight = frame.maxX;
        int heldBottom = frame.maxY;
        picture.setSize(2400, 1800);
        port.setViewSize(new Dimension(2400, 1800));
        image = paint(picture);
        frame = orangeBox(image);
        assertNear(frame.maxX, heldRight, "growth moved the right");
        assertNear(frame.maxY, heldBottom, "growth moved the bottom");
        assertTrue(frame.maxX + 40 < picture.getWidth(), "grown frame reached the canvas");
        port.setViewPosition(new Point(140, 90));
        image = paint(picture);
        frame = orangeBox(image);
        assertNear(frame.x, 141, "scroll left");
        assertNear(frame.y, 91, "scroll top");
        assertNear(frame.maxX - frame.x, heldRight - 1, "scroll width");
        assertTrue(frame.maxX + 40 < picture.getWidth(), "scrolled frame reached the canvas");
        int wide = port.getWidth();
        int high = port.getHeight();
        scroll.setSize(wide + 80, high + 50);
        scroll.doLayout();
        port.setViewSize(new Dimension(picture.getWidth(), picture.getHeight()));
        assertTrue(port.getWidth() > wide + 40, "resized port " + port.getWidth());
        assertTrue(port.getHeight() > high + 20, "resized port high " + port.getHeight());
        image = paint(picture);
        frame = orangeBox(image);
        assertNear(frame.x, port.getViewPosition().x + 1, "resize left");
        assertNear(frame.y, port.getViewPosition().y + 1, "resize top");
        assertNear(frame.maxX, port.getViewPosition().x + port.getWidth() - 2, "resize right");
        assertNear(frame.maxY, port.getViewPosition().y + port.getHeight() - 2, "resize bottom");
        assertTrue(frame.maxX > heldRight + 40, "resize left the old right " + frame.maxX);
        assertTrue(frame.maxX + 40 < picture.getWidth(), "resized frame reached the canvas");
    }

    // @aa-sdd L40 aetheris-plan-f-404.001.md FINESSE:f-404
    @Test
    void theViewportBorderIsAThinRoundCorner() {
        GraphModel model = new GraphModel("portal-round");
        model.addIntent("house");
        GraphPane pane = new GraphPane(model);
        JScrollPane scroll = pane.canvasScroll();
        GraphPicture picture = pane.picture();
        scroll.setSize(420, 300);
        scroll.doLayout();
        picture.setSize(1600, 1200);
        JViewport port = scroll.getViewport();
        port.setViewSize(new Dimension(1600, 1200));
        scroll.doLayout();
        BufferedImage image = paint(picture);
        Rect frame = orangeBox(image);
        int side = 0;
        int y = frame.midY();
        for (int x = Math.max(0, frame.x - 1); x <= frame.x + 2; x++) {
            if ((image.getRGB(x, y) & 0xFFFFFF) == INK) {
                side = side + 1;
            }
        }
        assertEquals(1, side, "the side is one pixel");
        assertNotEquals(INK, image.getRGB(frame.x, frame.y) & 0xFFFFFF, "the square corner stays open");
        int arcRed = 0;
        for (int dy = 1; dy <= 5; dy++) {
            for (int dx = 1; dx <= 5; dx++) {
                int red = (image.getRGB(frame.x + dx, frame.y + dy) >> 16) & 0xFF;
                if (red > arcRed) {
                    arcRed = red;
                }
            }
        }
        assertTrue(arcRed > 180, "the corner arc is orange " + arcRed);
    }

    // @aa-sdd L40 aetheris-plan-f-405.001.md FINESSE:f-405
    @Test
    void theScaledWindowKeepsAOnePixelRoundBorder() {
        GraphModel model = new GraphModel("portal-scale");
        model.addIntent("house");
        GraphPane pane = new GraphPane(model);
        JScrollPane scroll = pane.canvasScroll();
        GraphPicture picture = pane.picture();
        scroll.setSize(420, 300);
        scroll.doLayout();
        picture.setSize(1600, 1200);
        JViewport port = scroll.getViewport();
        port.setViewSize(new Dimension(1600, 1200));
        scroll.doLayout();
        picture.paintPlate(picture.getWidth(), picture.getHeight());
        int devW = (int) Math.ceil(picture.getWidth() * 1.25d);
        int devH = (int) Math.ceil(picture.getHeight() * 1.25d);
        BufferedImage image = new BufferedImage(devW, devH, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.scale(1.25d, 1.25d);
            picture.paint(graphics);
        } finally {
            graphics.dispose();
        }
        int side = 0;
        int y = 40;
        for (int x = 0; x <= 6; x++) {
            int red = (image.getRGB(x, y) >> 16) & 0xFF;
            if (red > 40) {
                side = side + 1;
            }
        }
        assertEquals(1, side, "the scaled side is one pixel");
        assertEquals(INK, image.getRGB(1, y) & 0xFFFFFF, "the scaled side is the orange ink");
        assertNotEquals(INK, image.getRGB(1, 1) & 0xFFFFFF, "the scaled square corner stays open");
        int blend = 0;
        for (int dy = 1; dy <= 8; dy++) {
            for (int dx = 1; dx <= 8; dx++) {
                int red = (image.getRGB(dx, dy) >> 16) & 0xFF;
                if (red > 30 && red < 250) {
                    blend = blend + 1;
                }
            }
        }
        assertTrue(blend > 4, "the scaled corner is a round arc " + blend);
    }

    // @aa-sdd L40 aetheris-plan-f-461.001.md FINESSE:f-461
    @Test
    void theOrangeFrameSitsOnTheInnerEdgeOfTheBar() {
        GraphModel model = new GraphModel("portal-bar");
        model.addIntent("house");
        GraphPane pane = new GraphPane(model);
        JScrollPane scroll = pane.canvasScroll();
        GraphPicture picture = pane.picture();
        scroll.setSize(420, 300);
        scroll.doLayout();
        picture.seatView(200, 120);
        AppleScrollBar.install(scroll);
        scroll.doLayout();
        JViewport port = scroll.getViewport();
        JScrollBar vertical = scroll.getVerticalScrollBar();
        JScrollBar horizontal = scroll.getHorizontalScrollBar();
        assertTrue(vertical.isVisible(), "the upright bar shows");
        assertTrue(horizontal.isVisible(), "the bottom bar shows");
        int rightInset = port.getX() + port.getWidth() - vertical.getX();
        int bottomInset = port.getY() + port.getHeight() - horizontal.getY();
        assertTrue(rightInset >= 8, "right inset " + rightInset);
        assertTrue(bottomInset >= 8, "bottom inset " + bottomInset);
        BufferedImage image = paint(picture);
        Rect frame = orangeBox(image);
        try {
            assertNear(frame.x, port.getViewPosition().x + 1, "left");
            assertNear(frame.y, port.getViewPosition().y + 1, "top");
            assertNear(frame.maxX, port.getViewPosition().x + port.getWidth() - rightInset, "right");
            assertNear(frame.maxY, port.getViewPosition().y + port.getHeight() - bottomInset, "bottom");
        } finally {
            // The fade timer is process-wide. A later plate test lays out on its own thread.
            scroll.updateUI();
        }
    }

    private static void assertNear(int got, int want, String seat) {
        assertTrue(Math.abs(got - want) <= 2, seat + " " + got + " wanted " + want);
    }

    private static BufferedImage paint(GraphPicture picture) {
        picture.paintPlate(picture.getWidth(), picture.getHeight());
        BufferedImage image = new BufferedImage(
                picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.createGraphics();
        try {
            picture.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static Rect orangeBox(BufferedImage image) {
        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = -1;
        int maxY = -1;
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) & 0xFFFFFF) != INK) {
                    continue;
                }
                count = count + 1;
                if (x < minX) {
                    minX = x;
                }
                if (y < minY) {
                    minY = y;
                }
                if (x > maxX) {
                    maxX = x;
                }
                if (y > maxY) {
                    maxY = y;
                }
            }
        }
        assertTrue(count > 40, "orange pixels " + count);
        return new Rect(minX, minY, maxX, maxY);
    }

    private static final class Rect {
        private final int x;
        private final int y;
        private final int maxX;
        private final int maxY;

        private Rect(int x, int y, int maxX, int maxY) {
            this.x = x;
            this.y = y;
            this.maxX = maxX;
            this.maxY = maxY;
        }

        private int midY() {
            return (y + maxY) / 2;
        }
    }
}

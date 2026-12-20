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

    /**
     * The orange frame tracks the viewport and stays off the canvas edge.
     * The model holds house. The scroll is 420 by 300. The picture is 1600 by 1200.
     * The scroll mode is simple, and the picture is wider than the port.
     * The left and the top are within two pixels of one pixel inside the view.
     * The right and the bottom are within two pixels of two pixels inside the port.
     * The mid-side pixel is the orange ink. The frame stops short of the canvas.
     * Growing the picture to 2400 by 1800 leaves the right and the bottom.
     * A view at 140, 90 moves the frame and keeps its width.
     * A larger scroll moves the frame with the new port, past the old right.
     * The test does not open a window.
     */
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

    /**
     * The viewport border is one pixel thick, and the square corner stays open.
     * The model holds house. The scroll is 420 by 300. The picture is 1600 by 1200.
     * A horizontal scan through the left side finds one orange pixel.
     * The corner pixel of the box is not the orange ink.
     * The five-by-five block inside that corner holds a red above 180.
     * The test does not scroll, resize, or open a window.
     */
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

    /**
     * A picture painted at a scale of 1.25 keeps a one-pixel orange side and an open corner.
     * The model holds house. The scroll is 420 by 300. The picture is 1600 by 1200.
     * The plate is painted, then the picture is drawn into an image scaled by 1.25.
     * Row 40 has one pixel whose red is above 40, and that side pixel is the orange ink.
     * The pixel at 1, 1 is not the orange ink.
     * The eight-by-eight corner holds more than four pixels whose red is above 30 and below 250.
     * The picture size stays 1600 by 1200. The test does not open a window.
     */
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

    /**
     * The orange frame sits inside the scroll bars.
     * The model holds house. The scroll is 420 by 300. The view is seated at 200, 120.
     * The Apple bars are installed. Both bars are visible.
     * The right inset and the bottom inset are each at least 8.
     * The left and the top are within two pixels of one pixel inside the view.
     * The right and the bottom are within two pixels of the port edge minus those insets.
     * The scroll updates its UI after the checks. The test does not open a window.
     */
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

    /**
     * The method checks that two edges are within two pixels.
     * The failure text names the edge, the measured value, and the wanted value.
     * Neither value is changed.
     *
     * @param got The measured edge.
     * @param want The edge the view should meet.
     * @param seat The name of the edge in the failure text.
     */
    private static void assertNear(int got, int want, String seat) {
        assertTrue(Math.abs(got - want) <= 2, seat + " " + got + " wanted " + want);
    }

    /**
     * The method paints the plate, then paints the picture into a new image of that size.
     * The graphics are disposed.
     * The picture size is left as it was. The test does not open a window.
     *
     * @param picture The picture to paint.
     * @return The painted image.
     */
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

    /**
     * The method bounds the pixels whose color is the orange ink.
     * Every pixel is read. The image is not written.
     * The orange count must be above 40.
     *
     * @param image The painted picture.
     * @return The bounds of the orange pixels.
     */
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

        /**
         * The constructor stores the four edges.
         * The values are left as they were passed.
         *
         * @param x The left edge.
         * @param y The top edge.
         * @param maxX The right edge.
         * @param maxY The bottom edge.
         */
        private Rect(int x, int y, int maxX, int maxY) {
            this.x = x;
            this.y = y;
            this.maxX = maxX;
            this.maxY = maxY;
        }

        /**
         * The method returns the middle row of the box.
         * The edges are not changed.
         *
         * @return The middle row.
         */
        private int midY() {
            return (y + maxY) / 2;
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphPortalFrameTest.java 122026
 ****************************************************************************************/

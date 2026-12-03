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

import java.awt.Graphics;
import java.awt.image.BufferedImage;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A rejected intent wears an orange slash.
 * The slash stays full while the ring stays quiet.
 * An unrejected intent keeps its color.
 * The window stayed closed.
 *
 * @author clayl (2026-12-01)
 */
class GraphRejectMarkTest {

    @Test
    void aRejectedIntentWearsAnOrangeSlash() throws Exception {
        GraphModel model = new GraphModel("mark-reject");
        model.addIntent("refused");
        model.addIntent("hushed");
        model.addIntent("open");
        assertTrue(model.reject("refused"));
        model.setQuiet("hushed", true);
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showPage(1);
                pane.forceLayout().seat("refused", 0, 0);
                pane.forceLayout().seat("hushed", 280, 0);
                pane.forceLayout().seat("open", 560, 0);
                pane.picture().seatZoom(100);
                GraphPicture picture = pane.picture();
                assertTrue(model.rejected("refused"));
                assertTrue(model.quiet("refused"));
                assertFalse(model.rejected("hushed"));
                assertTrue(model.quiet("hushed"));
                assertFalse(model.rejected("open"));
                assertFalse(model.quiet("open"));
                assertEquals(0.28f, picture.alpha("refused"));
                assertEquals(0.28f, picture.alpha("hushed"));
                assertEquals(1f, picture.alpha("open"));
                assertEquals(100, picture.zoomPercent());
                int refused = orangeOn(picture, "refused");
                int hushed = orangeOn(picture, "hushed");
                int open = orangeOn(picture, "open");
                assertTrue(refused > 2, "slash " + refused);
                assertEquals(0, hushed);
                assertEquals(0, open);
                assertFalse(model.reject("refused"));
                assertFalse(model.rejected("refused"));
                assertFalse(model.quiet("refused"));
                assertEquals(1f, picture.alpha("refused"));
                assertEquals(100, picture.zoomPercent());
                assertEquals(0, orangeOn(picture, "refused"));
                assertTrue(model.reject("hushed"));
                assertFalse(model.reject("hushed"));
                assertFalse(model.rejected("hushed"));
                assertTrue(model.quiet("hushed"));
                assertEquals(0.28f, picture.alpha("hushed"));
                assertEquals(0, orangeOn(picture, "hushed"));
                assertEquals(0, orangeOn(picture, "open"));
                model.setQuiet("open", true);
                model.seatRejected("open", true);
                assertFalse(model.reject("open"));
                assertFalse(model.rejected("open"));
                assertFalse(model.quiet("open"));
                assertEquals(1f, picture.alpha("open"));
                assertEquals(0, orangeOn(picture, "open"));
            }
        });
    }

    private static int orangeOn(GraphPicture picture, String id) {
        picture.setSize(980, 640);
        BufferedImage image = new BufferedImage(980, 640, BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.getGraphics();
        picture.paint(graphics);
        graphics.dispose();
        int scale = picture.zoomPercent();
        int cx = picture.spotX(id) * scale / 100;
        int cy = picture.spotY(id) * scale / 100;
        int orange = 0;
        for (int step = -4; step <= 4; step++) {
            int x = cx + step;
            int y = cy + step;
            if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) {
                continue;
            }
            if (orange(image.getRGB(x, y))) {
                orange++;
            }
        }
        return orange;
    }

    private static boolean orange(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return red > 170 && green > 40 && green < 170 && blue < 50 && red > green + 40;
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

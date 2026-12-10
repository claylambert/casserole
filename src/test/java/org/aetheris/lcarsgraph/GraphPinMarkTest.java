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
 * A pinned intent wears a solid disk inside a thin ring.
 * A second plain click on that selected intent lifts the pin.
 * The window stayed closed.
 *
 * @author clayl (2026-12-02)
 */
class GraphPinMarkTest {

    @Test
    void aPinnedIntentWearsASolidDisk() throws Exception {
        GraphModel model = new GraphModel("mark-pin");
        model.addIntent("held");
        model.addIntent("open");
        assertTrue(model.pin("held"));
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showPage(1);
                pane.forceLayout().seat("held", 0, 0);
                pane.forceLayout().seat("open", 280, 0);
                pane.picture().seatZoom(100);
                GraphPicture picture = pane.picture();
                assertTrue(model.pinned("held"));
                assertFalse(model.pinned("open"));
                assertEquals(100, picture.zoomPercent());
                int span = picture.width("held");
                assertTrue(bright(picture, "held", 0, 0));
                assertFalse(bright(picture, "open", 0, 0));
                assertFalse(bright(picture, "held", span / 3, 0));
                assertTrue(bright(picture, "held", span / 2 - 3, 0));
                picture.aim(picture.spotX("held"), picture.spotY("held"));
                assertTrue(model.pinned("held"));
                assertTrue(pane.picked("held"));
                picture.aim(picture.spotX("held"), picture.spotY("held"));
                assertFalse(model.pinned("held"));
                assertTrue(pane.picked("held"));
                assertFalse(bright(picture, "held", 0, 0));
                assertEquals(100, picture.zoomPercent());
                picture.aim(picture.spotX("open"), picture.spotY("open"));
                picture.aim(picture.spotX("open"), picture.spotY("open"));
                assertFalse(model.pinned("open"));
                assertTrue(pane.picked("open"));
            }
        });
    }

    private static boolean bright(GraphPicture picture, String id, int dx, int dy) {
        picture.setSize(980, 640);
        BufferedImage image = new BufferedImage(980, 640, BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.getGraphics();
        picture.paint(graphics);
        graphics.dispose();
        int x = picture.screen(picture.spotX(id) + dx);
        int y = picture.screen(picture.spotY(id) + dy);
        if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) {
            return false;
        }
        int rgb = image.getRGB(x, y);
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return red + green + blue > 280;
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

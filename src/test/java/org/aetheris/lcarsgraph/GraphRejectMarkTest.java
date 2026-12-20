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

    /**
     * A rejected intent wears an orange slash, and a quiet intent does not.
     * Refused is rejected. Hushed is quiet. Open is neither.
     * Page one seats the three intents and the zoom is 100.
     * Refused and hushed share the quiet alpha. Open stays at full alpha.
     * The diagonal through refused has orange pixels. Hushed and open have none.
     * Rejecting refused again clears the reject and the quiet state, and the slash is gone.
     * Two reject calls on hushed return true and then false.
     * Hushed stays quiet, keeps the quiet alpha, and has no slash.
     * Open is set quiet and seated rejected, then reject returns false.
     * Open is neither rejected nor quiet, the alpha is full, and the slash is absent.
     * The zoom stays 100. The test does not open a window.
     */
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

    /**
     * The method counts orange pixels on the diagonal through one intent.
     * The picture is sized to 980 by 640 and painted.
     * Nine steps are read, from four pixels before the spot to four after it.
     * A step outside the image is skipped.
     * The model is left as it was.
     *
     * @param picture The picture to paint.
     * @param id The id is the intent.
     * @return The orange count.
     */
    private static int orangeOn(GraphPicture picture, String id) {
        picture.setSize(980, 640);
        BufferedImage image = new BufferedImage(980, 640, BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.getGraphics();
        picture.paint(graphics);
        graphics.dispose();
        int cx = picture.screen(picture.spotX(id));
        int cy = picture.screen(picture.spotY(id));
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

    /**
     * The method reads one pixel as slash ink.
     * Red is above 170, green is above 40 and below 170, and blue is below 50.
     * Red also leads green by more than 40.
     * The pixel is not changed.
     *
     * @param rgb The packed pixel.
     * @return True when the pixel is the slash.
     */
    private static boolean orange(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return red > 170 && green > 40 && green < 170 && blue < 50 && red > green + 40;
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
 * End of Class: GraphRejectMarkTest.java 122026
 ****************************************************************************************/

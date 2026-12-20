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
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A shared referent wears a diamond.
 * A focused intent draws its referent mates on a dotted edge.
 * The window stayed closed.
 *
 * @author clayl (2026-12-01)
 */
class GraphReferentMarkTest {

    /**
     * A merged pair wears the referent shape, and a split returns both to circles.
     * Shelter holds house, home, and bird. House and home are merged.
     * Page one seats the four nodes and the zoom is 100.
     * House and home are referent shapes. Bird is a chip.
     * Shelter has no referent mates. The house fill is not 0xFFC14D.
     * On page 12, house stays a referent, bird is a circle, and the house diameter is 32.
     * Focusing shelter keeps the zoom at 100, shows house and bird, and draws no referent link from shelter to itself.
     * EVERYTHING clears the focus.
     * Splitting home makes house and home circles.
     * The test does not open a window.
     */
    @Test
    void aSharedReferentWearsADiamond() throws Exception {
        GraphModel model = new GraphModel("mark-same");
        model.addIntent("shelter");
        model.takeWords("shelter", "house home bird");
        model.merge("house", "home");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showPage(1);
                pane.forceLayout().seat("shelter", 0, 0);
                pane.forceLayout().seat("house", 0, 160);
                pane.forceLayout().seat("home", 180, 160);
                pane.forceLayout().seat("bird", 360, 160);
                pane.picture().seatZoom(100);
                GraphPicture picture = pane.picture();
                assertEquals("referent", picture.shape("house"));
                assertEquals("referent", picture.shape("home"));
                assertEquals("chip", picture.shape("bird"));
                assertTrue(model.referentMates("shelter").isEmpty());
                assertFalse(new java.awt.Color(0xFFC14D).equals(picture.fill("house")));
                pane.showPage(12);
                assertEquals("referent", picture.shape("house"));
                assertEquals("circle", picture.shape("bird"));
                assertEquals(32, picture.diameter("house"));
                pane.focusIntent("shelter");
                assertEquals("shelter", pane.focusId());
                assertEquals(100, picture.zoomPercent());
                assertEquals("referent", picture.shape("house"));
                assertEquals("chip", picture.shape("bird"));
                assertTrue(pane.shown("house"));
                assertTrue(pane.shown("bird"));
                assertEquals("none", picture.referentLink("shelter", "shelter"));
                pane.strip().press("EVERYTHING");
                assertEquals(null, pane.focusId());
                model.split("home");
                assertEquals("circle", picture.shape("house"));
                assertEquals("circle", picture.shape("home"));
            }
        });
    }

    /**
     * A focused intent draws its referent mates on a dotted edge and hides the unrelated word.
     * Shelter, lane, and path share the dwelling referent. House is linked from shelter to path.
     * Page 12 seats the nodes at zoom 100.
     * House, home, and place are referent shapes. Bird and stone are circles.
     * Shelter's mates are lane and path. The shelter-to-lane link is none, and the paint has no lilac.
     * Focusing shelter keeps the zoom and the page.
     * Shelter, house, bird, lane, path, home, and place are shown. Stone is not.
     * Home stays a referent. Bird becomes a chip.
     * The shelter-to-lane link and the path-to-shelter link are dotted. Lane to path stays none.
     * The house fill is 0xFFC14D. The lilac count and the gap count each beat 8 times the zoom over the zoom basis.
     * Releasing focus clears it, keeps the zoom, shows stone, drops the dotted link, and clears the lilac.
     * The test does not open a window.
     */
    @Test
    void aFocusedIntentDrawsItsReferentMates() throws Exception {
        GraphModel model = new GraphModel("mark-mates");
        model.addIntent("shelter");
        model.addIntent("lane");
        model.addIntent("path");
        model.takeWords("shelter", "house bird");
        model.takeWords("lane", "home stone");
        model.takeWords("path", "place");
        model.referent("dwelling", "shelter", "house");
        model.referent("dwelling", "lane", "home");
        model.referent("dwelling", "path", "place");
        model.linkWord("house", "shelter", "path");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showPage(12);
                pane.picture().seatZoom(100);
                pane.forceLayout().seat("shelter", 200, 180);
                pane.forceLayout().seat("lane", 520, 180);
                pane.forceLayout().seat("path", 360, 400);
                pane.forceLayout().seat("house", 200, 250);
                pane.forceLayout().seat("home", 640, 180);
                pane.forceLayout().seat("place", 400, 400);
                pane.forceLayout().seat("bird", 140, 250);
                pane.forceLayout().seat("stone", 700, 180);
                GraphPicture picture = pane.picture();
                assertEquals("referent", picture.shape("house"));
                assertEquals("referent", picture.shape("home"));
                assertEquals("referent", picture.shape("place"));
                assertEquals("circle", picture.shape("bird"));
                assertEquals("circle", picture.shape("stone"));
                assertEquals(List.of("lane", "path"), model.referentMates("shelter"));
                assertEquals("none", picture.referentLink("shelter", "lane"));
                assertFalse(wearsLilac(picture));
                pane.focusIntent("shelter");
                assertEquals("shelter", pane.focusId());
                assertEquals(100, picture.zoomPercent());
                assertEquals(12, pane.page());
                assertTrue(pane.shown("shelter"));
                assertTrue(pane.shown("house"));
                assertTrue(pane.shown("bird"));
                assertTrue(pane.shown("lane"));
                assertTrue(pane.shown("path"));
                assertTrue(pane.shown("home"));
                assertTrue(pane.shown("place"));
                assertFalse(pane.shown("stone"));
                assertEquals("referent", picture.shape("home"));
                assertEquals("chip", picture.shape("bird"));
                assertEquals("dotted", picture.referentLink("shelter", "lane"));
                assertEquals("dotted", picture.referentLink("path", "shelter"));
                assertEquals("none", picture.referentLink("lane", "path"));
                assertEquals(new java.awt.Color(0xFFC14D), picture.fill("house"));
                int[] ink = sample(picture);
                int least = 8 * picture.zoomPercent() / GraphPicture.ZOOM_BASIS;
                assertTrue(ink[0] > least, "lilac " + ink[0] + " gap " + ink[1] + " rgb " + Integer.toHexString(ink[2]));
                assertTrue(ink[1] > least, "gap " + ink[1] + " lilac " + ink[0]);
                pane.releaseFocus();
                assertEquals(null, pane.focusId());
                assertEquals(100, picture.zoomPercent());
                assertTrue(pane.shown("stone"));
                assertEquals("none", picture.referentLink("shelter", "lane"));
                assertFalse(wearsLilac(picture));
            }
        });
    }

    /**
     * The method asks whether the shelter-to-lane sample found any lilac.
     * It does not change the model.
     *
     * @param picture The picture to sample.
     * @return True when the lilac count is above zero.
     */
    private static boolean wearsLilac(GraphPicture picture) {
        return sample(picture)[0] > 0;
    }

    /**
     * The method paints the picture and walks the middle of the shelter-to-lane line.
     * The picture is sized to 980 by 640.
     * A line shorter than eight pixels returns three zeros.
     * A lilac pixel has blue above 90, red above 70, and green above 60.
     * Its blue plus 15 is at least its red, and its blue is greater than its green minus 10.
     * A gap pixel has every channel below 40.
     * The kept pixel is the one with the highest blue. The model is left as it was.
     *
     * @param picture The picture to paint.
     * @return The lilac count, the gap count, and the pixel with the highest blue.
     */
    private static int[] sample(GraphPicture picture) {
        picture.setSize(980, 640);
        BufferedImage image = new BufferedImage(980, 640, BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.getGraphics();
        picture.paint(graphics);
        graphics.dispose();
        int x1 = picture.screen(picture.spotX("shelter"));
        int y1 = picture.screen(picture.spotY("shelter"));
        int x2 = picture.screen(picture.spotX("lane"));
        int y2 = picture.screen(picture.spotY("lane"));
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len = Math.hypot(dx, dy);
        int lilac = 0;
        int gap = 0;
        int brightest = 0;
        if (len < 8d) {
            return new int[] {0, 0, 0};
        }
        for (double t = 0.28d; t <= 0.72d; t += 2d / len) {
            int x = (int) Math.round(x1 + dx * t);
            int y = (int) Math.round(y1 + dy * t);
            if (y < 0 || y >= image.getHeight() || x < 0 || x >= image.getWidth()) {
                continue;
            }
            int rgb = image.getRGB(x, y) & 0xFFFFFF;
            int red = (rgb >> 16) & 0xFF;
            int green = (rgb >> 8) & 0xFF;
            int blue = rgb & 0xFF;
            if (blue > (brightest & 0xFF)) {
                brightest = rgb;
            }
            boolean mark = blue > 90 && red > 70 && green > 60 && blue + 15 >= red && blue > green - 10;
            if (mark) {
                lilac++;
            } else if (red < 40 && green < 40 && blue < 40) {
                gap++;
            }
        }
        return new int[] {lilac, gap, brightest};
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
 * End of Class: GraphReferentMarkTest.java 122026
 ****************************************************************************************/

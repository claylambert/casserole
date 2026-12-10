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

import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A posted picture returns the stored box.
 * The event thread does not fit that box again.
 * The window stayed closed.
 *
 * @author clayl (2026-12-09)
 */
class GraphStoredBoxTest {

    @Test
    void theShellAnswersWithTheEmptyBox() throws Exception {
        GraphModel model = new GraphModel("shell-box");
        model.addIntent("house");
        final GraphPane pane = new GraphPane(model);
        final GraphPicture picture = pane.picture();
        picture.holdShell();
        picture.setSize(800, 500);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                int walks = picture.measureWalks();
                int gathers = GraphPicture.gatherWalks();
                Dimension box = picture.getPreferredSize();
                assertEquals(640, box.width);
                assertEquals(480, box.height);
                paint(picture);
                assertEquals(walks, picture.measureWalks());
                assertEquals(gathers, GraphPicture.gatherWalks());
                assertFalse(picture.reachPosted());
            }
        });
    }

    @Test
    void thePlatePaintsOffTheEventThread() throws Exception {
        GraphModel model = new GraphModel("plate");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        final GraphPane pane = new GraphPane(model);
        final GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        assertFalse(EventQueue.isDispatchThread());
        int before = picture.platePaints();
        picture.measure(model);
        assertTrue(picture.platePaints() > before);
        assertTrue(picture.platePosted());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                int paints = picture.platePaints();
                int walks = picture.measureWalks();
                int gathers = GraphPicture.gatherWalks();
                paint(picture);
                assertEquals(paints, picture.platePaints());
                assertEquals(walks, picture.measureWalks());
                assertEquals(gathers, GraphPicture.gatherWalks());
            }
        });
    }

    @Test
    void theEventThreadReturnsTheStoredBox() throws Exception {
        GraphModel model = new GraphModel("stored-box");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        final GraphPane pane = new GraphPane(model);
        final GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        picture.measure(model);
        assertTrue(picture.reachPosted());
        long quiet = System.currentTimeMillis() + 2000L;
        while (System.currentTimeMillis() < quiet && pictureThreadAlive()) {
            Thread.sleep(10L);
        }
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                int walks = picture.measureWalks();
                int gathers = GraphPicture.gatherWalks();
                picture.getPreferredSize();
                paint(picture);
                assertEquals(walks, picture.measureWalks());
                assertEquals(gathers, GraphPicture.gatherWalks());
            }
        });
    }

    private static boolean pictureThreadAlive() {
        Thread[] all = new Thread[Thread.activeCount() + 8];
        int count = Thread.enumerate(all);
        for (int i = 0; i < count; i++) {
            Thread one = all[i];
            if (one != null && one.isAlive() && "graph-picture".equals(one.getName())) {
                return true;
            }
        }
        return false;
    }

    private static void paint(GraphPicture picture) {
        BufferedImage image = new BufferedImage(
                Math.max(1, picture.getWidth()), Math.max(1, picture.getHeight()), BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.createGraphics();
        try {
            picture.paint(graphics);
        } finally {
            graphics.dispose();
        }
    }
}

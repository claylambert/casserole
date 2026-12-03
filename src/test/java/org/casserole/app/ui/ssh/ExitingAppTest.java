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

package org.casserole.app.ui.ssh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import org.junit.jupiter.api.Test;

/**
 * The exit modal says Exiting App.
 * The arc sits on the ring and turns.
 * The arc thread turns while the event thread waits.
 * The window stayed closed.
 *
 * @author clayl (2026-12-01)
 */
class ExitingAppTest {

    @Test
    void theExitModalSaysExitingApp() throws Exception {
        final Color ground = new Color(0x121212);
        final Color word = new Color(0xDCDCDC);
        final Color ink = new Color(0xFF6600);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                JDialog dialog = ExitingApp.dialog(null, ground, word, ink);
                assertTrue(dialog.isModal());
                assertFalse(dialog.isVisible());
                assertEquals(WindowConstants.DO_NOTHING_ON_CLOSE, dialog.getDefaultCloseOperation());
                assertEquals(ExitingApp.WORD, dialog.getTitle());
                assertEquals(ExitingApp.WORD, label(dialog.getContentPane()));
                ExitingApp.Mark mark = mark(dialog.getContentPane());
                assertTrue(mark != null);
                int right = orangeAt(mark, 0, 31, 18);
                int left = orangeAt(mark, 0, 5, 18);
                assertTrue(right > 0, "right " + right);
                assertEquals(0, left);
                int turnedRight = orangeAt(mark, 180, 31, 18);
                int turnedLeft = orangeAt(mark, 180, 5, 18);
                assertEquals(0, turnedRight);
                assertTrue(turnedLeft > 0, "left " + turnedLeft);
                dialog.dispose();
            }
        });
    }

    /**
     * The method blocks the event thread.
     * The arc degree still changes.
     * The painter is the arc thread.
     */
    // @aa-sdd L40 aetheris-plan-f-381.001.md FINESSE:f-381
    @Test
    void theArcTurnsWhileTheEventThreadWaits() throws Exception {
        final Color ground = new Color(0x121212);
        final Color word = new Color(0xDCDCDC);
        final Color ink = new Color(0xFF6600);
        final JDialog[] dialogs = new JDialog[1];
        final ExitingApp.Mark[] marks = new ExitingApp.Mark[1];
        final Thread[] event = new Thread[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                event[0] = Thread.currentThread();
                JDialog dialog = ExitingApp.dialog(null, ground, word, ink);
                dialogs[0] = dialog;
                marks[0] = mark(dialog.getContentPane());
                marks[0].start();
            }
        });
        int before = marks[0].arc();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(250L);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        int after = marks[0].arc();
        Thread painter = marks[0].painter();
        assertTrue(after != before, "before " + before + " after " + after);
        assertEquals("exiting-app-arc", painter.getName());
        assertTrue(painter.isDaemon());
        assertTrue(painter != event[0]);
        assertFalse(marks[0].paintsOnEventThread());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                marks[0].stop();
                dialogs[0].dispose();
            }
        });
        painter.join(1000L);
        assertFalse(painter.isAlive());
    }

    private static int orangeAt(ExitingApp.Mark mark, int degrees, int x, int y) {
        mark.setSize(36, 36);
        mark.place(degrees);
        BufferedImage image = new BufferedImage(36, 36, BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.getGraphics();
        mark.paint(graphics);
        graphics.dispose();
        int orange = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int px = x + dx;
                int py = y + dy;
                if (px < 0 || py < 0 || px >= 36 || py >= 36) {
                    continue;
                }
                if (orange(image.getRGB(px, py))) {
                    orange++;
                }
            }
        }
        return orange;
    }

    private static boolean orange(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return red > 170 && green > 40 && green < 180 && blue < 60 && red > green + 40;
    }

    private static String label(Component node) {
        if (node instanceof JLabel) {
            return ((JLabel) node).getText();
        }
        if (node instanceof Container) {
            Component[] children = ((Container) node).getComponents();
            for (int i = 0; i < children.length; i++) {
                String text = label(children[i]);
                if (text != null) {
                    return text;
                }
            }
        }
        return null;
    }

    private static ExitingApp.Mark mark(Component node) {
        if (node instanceof ExitingApp.Mark) {
            return (ExitingApp.Mark) node;
        }
        if (node instanceof Container) {
            Component[] children = ((Container) node).getComponents();
            for (int i = 0; i < children.length; i++) {
                ExitingApp.Mark found = mark(children[i]);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}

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

    /**
     * The method builds the exit dialog on the event thread with ground {@code 0x121212}, word {@code 0xDCDCDC}, and ink {@code 0xFF6600}.
     * The dialog is modal and not visible. Close does nothing. The title and the label are {@link ExitingApp#WORD}.
     * The method paints the mark at degree {@code 0} and at degree {@code 180}.
     * At degree {@code 0} the right sample has orange pixels and the left sample has none.
     * At degree {@code 180} the right sample has none and the left sample has orange pixels.
     * The method disposes the dialog.
     * The window stayed closed.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void theExitModalSaysExitingApp() throws Exception {
        final Color ground = new Color(0x121212);
        final Color word = new Color(0xDCDCDC);
        final Color ink = new Color(0xFF6600);
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method builds the dialog, checks the modal flag, the title, the label, and the arc samples, then disposes the dialog.
             * The method does not call {@code setVisible}.
             *
             * @return The method returns nothing.
             */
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
     * The method builds the exit dialog on the event thread, starts the mark, and records that thread.
     * The method blocks the event thread.
     * The event-thread body sleeps {@code 250} milliseconds.
     * The arc degree still changes.
     * The painter is the arc thread.
     * The painter is named {@code exiting-app-arc}, is a daemon, is not the event thread, and the mark does not paint on the event thread.
     * The method stops the mark, disposes the dialog, and joins the painter for up to {@code 1000} milliseconds.
     * The painter is no longer alive.
     * The window stayed closed.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void theArcTurnsWhileTheEventThreadWaits() throws Exception {
        final Color ground = new Color(0x121212);
        final Color word = new Color(0xDCDCDC);
        final Color ink = new Color(0xFF6600);
        final JDialog[] dialogs = new JDialog[1];
        final ExitingApp.Mark[] marks = new ExitingApp.Mark[1];
        final Thread[] event = new Thread[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method records the event thread, builds the dialog, stores the mark, and starts the arc.
             * The method does not sleep and does not stop the arc.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method sleeps {@code 250} milliseconds on the event thread.
             * An interrupt restores the interrupt flag and leaves the sleep.
             * The method does not read the arc.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method stops the mark and disposes the dialog.
             * The method does not join the painter.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                marks[0].stop();
                dialogs[0].dispose();
            }
        });
        painter.join(1000L);
        assertFalse(painter.isAlive());
    }

    /**
     * The method sizes the mark to {@code 36} by {@code 36}, places it at {@code degrees}, and paints it into a {@code 36} by {@code 36} image.
     * The method counts orange pixels in the three-by-three neighborhood of {@code (x, y)}, skipping pixels outside the image.
     * The method disposes the graphics.
     * The method does not show a window.
     *
     * @param mark The mark is the arc component.
     * @param degrees The degrees value is the arc position to paint.
     * @param x The x value is the sample column.
     * @param y The y value is the sample row.
     * @return The method returns the number of orange pixels in that neighborhood.
     */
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

    /**
     * The method splits {@code rgb} into red, green, and blue.
     * Orange means red above {@code 170}, green between {@code 40} and {@code 180}, blue below {@code 60}, and red at least {@code 40} above green.
     * The method does not change the image.
     *
     * @param rgb The rgb value is one packed pixel.
     * @return The method returns true when that pixel is orange.
     */
    private static boolean orange(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return red > 170 && green > 40 && green < 180 && blue < 60 && red > green + 40;
    }

    /**
     * The method returns the text when {@code node} is a label.
     * Otherwise the method walks the children and returns the first text it finds.
     * A node with no label returns null.
     * The method does not change the tree.
     *
     * @param node The node is the dialog content or one child.
     * @return The method returns the label text, or null.
     */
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

    /**
     * The method returns {@code node} when it is an {@link ExitingApp.Mark}.
     * Otherwise the method walks the children and returns the first mark it finds.
     * A tree with no mark returns null.
     * The method does not change the tree.
     *
     * @param node The node is the dialog content or one child.
     * @return The method returns the mark, or null.
     */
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
/*****************************************************************************************
 * End of Class: ExitingAppTest.java 122026
 ****************************************************************************************/

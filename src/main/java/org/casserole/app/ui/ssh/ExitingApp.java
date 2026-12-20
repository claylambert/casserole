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

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

/**
 * The class shows the exit modal.
 * The words are Exiting App. The arc turns while the client stores its state.
 * The class does not store that state and does not stop the process.
 *
 * @author clayl (2026-12-01)
 */
final class ExitingApp { // @aa-sdd PK-1495 PK-1511 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md

    static final String WORD = "Exiting App";

    /**
     * The constructor blocks instances.
     * The dialog is built by {@link #dialog}.
     * No window is opened.
     */
    private ExitingApp() {
    }

    /**
     * The method builds the modal the exit shows.
     * The dialog is modal, stays above other windows, and does not resize.
     * The dialog does not close from its frame control.
     * The arc and the words sit on the ground color.
     * The dialog is packed and centered on the owner.
     * The arc starts when the dialog opens.
     * The arc stops when the dialog is closed.
     * The owner window stays open.
     *
     * @param owner The owner is the application frame.
     * @param ground The ground is the panel fill.
     * @param word The word is the letter color.
     * @param ink The ink is the arc color.
     * @return The return value is the modal.
     */
    static JDialog dialog(Window owner, Color ground, Color word, Color ink) {
        JDialog dialog = new JDialog(owner, WORD);
        dialog.setModal(true);
        dialog.setAlwaysOnTop(true);
        dialog.setResizable(false);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        Mark mark = new Mark(ground, ink);
        JPanel spinRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        spinRow.setOpaque(false);
        spinRow.add(mark);
        JLabel label = new JLabel(WORD, SwingConstants.CENTER);
        label.setForeground(word);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 16f));
        JPanel box = new JPanel(new BorderLayout(0, 14));
        box.setBackground(ground);
        box.setBorder(new EmptyBorder(22, 36, 22, 36));
        box.add(spinRow, BorderLayout.NORTH);
        box.add(label, BorderLayout.CENTER);
        dialog.setContentPane(box);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.addWindowListener(new WindowAdapter() {
            /**
             * The method starts the arc.
             * The event is not read.
             * The words stay.
             *
             * @param event The event is the open.
             */
            @Override
            public void windowOpened(WindowEvent event) {
                mark.start();
            }

            /**
             * The method stops the arc.
             * The event is not read.
             * The degree stays.
             *
             * @param event The event is the close.
             */
            @Override
            public void windowClosed(WindowEvent event) {
                mark.stop();
            }
        });
        return dialog;
    }

    /**
     * The class paints the turning arc.
     * Its own thread moves the arc while the dialog is open.
     * A blocked event thread does not stall that turn.
     */
    static final class Mark extends JComponent {

        private final Color ground;
        private final Color ink;
        private final Thread clock;
        private volatile boolean live;
        private volatile int sweep;
        private volatile boolean onEvent;

        /**
         * The constructor stores the ground and the ink.
         * The mark is opaque, ignores repaint, and prefers 36 by 36.
         * The arc thread is named exiting-app-arc and is a daemon.
         * The thread is not started.
         * The live flag stays clear and the degree stays zero.
         *
         * @param ground The ground is the panel fill.
         * @param ink The ink is the arc color.
         */
        private Mark(Color ground, Color ink) {
            this.ground = ground;
            this.ink = ink;
            setOpaque(true);
            setIgnoreRepaint(true);
            setPreferredSize(new Dimension(36, 36));
            clock = new Thread(new Runnable() {
                /**
                 * The method turns the arc until stop.
                 * Each turn records whether this thread is the event thread.
                 * The degree advances by 24 and wraps at 360.
                 * The arc is painted, then the thread sleeps 50 milliseconds.
                 * An interrupt sets the interrupt flag and leaves the loop.
                 * The words stay.
                 */
                @Override
                public void run() {
                    while (live && !Thread.currentThread().isInterrupted()) {
                        onEvent = EventQueue.isDispatchThread();
                        sweep = (sweep + 24) % 360;
                        paintLive();
                        try {
                            Thread.sleep(50L);
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
            }, "exiting-app-arc");
            clock.setDaemon(true);
        }

        /**
         * The method starts the arc thread.
         * The live flag is set before the thread is checked.
         * A thread that is alive returns.
         * A thread that is not new returns, so a stopped thread is not started again.
         * The degree stays.
         */
        void start() {
            live = true;
            if (clock.isAlive() || clock.getState() != Thread.State.NEW) {
                return;
            }
            clock.start();
        }

        /**
         * The method stops the arc thread.
         * The live flag is cleared and the thread is interrupted.
         * The method does not wait for the thread.
         * The degree stays.
         */
        void stop() {
            live = false;
            clock.interrupt();
        }

        /**
         * The method paints the arc on the caller.
         * A null graphics object returns without painting.
         * Otherwise the component is painted and that graphics object is disposed.
         * The degree is left as the caller set it.
         */
        private void paintLive() {
            Graphics graphics = getGraphics();
            if (graphics == null) {
                return;
            }
            try {
                paintComponent(graphics);
            } finally {
                graphics.dispose();
            }
        }

        /**
         * The method returns the arc degree.
         * Zero is the right side of the ring.
         * The degree stays.
         *
         * @return The return value is that degree.
         */
        int arc() {
            return sweep;
        }

        /**
         * The method returns the thread that turns the arc.
         * The thread is not started and is not stopped.
         *
         * @return The return value is that thread.
         */
        Thread painter() {
            return clock;
        }

        /**
         * The method reports whether the arc thread is the event thread.
         * The method returns the flag the last turn stored.
         * A turn that has not run returns false.
         * The flag stays.
         *
         * @return The return value is true when the last turn ran on the event thread.
         */
        boolean paintsOnEventThread() {
            return onEvent;
        }

        /**
         * The method seats the arc at one degree.
         * The degree is stored and the mark is repainted.
         * Zero is the right side of the ring.
         * The thread is not started.
         * The live flag stays.
         *
         * @param degrees The degrees follow the Java arc origin.
         */
        void place(int degrees) {
            sweep = degrees;
            repaint();
        }

        /**
         * The method returns the preferred size.
         * The size is 36 by 36.
         * The current size is not read.
         * The mark stays.
         *
         * @return The return value is that size.
         */
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(36, 36);
        }

        /**
         * The method paints the ground and the arc.
         * The paint holds the mark lock.
         * A copy of the graphics is filled with the ground.
         * Antialiasing and pure stroke are turned on.
         * The ink is a butt stroke 4 pixels wide.
         * The arc is inset by 4 pixels, starts at the stored degree, and spans 80 degrees.
         * The copy is disposed. The caller's graphics object stays open.
         * The degree stays.
         *
         * @param graphics The graphics is the surface. The method paints a copy.
         */
        @Override
        protected void paintComponent(Graphics graphics) {
            synchronized (this) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    int wide = getWidth();
                    int high = getHeight();
                    g.setColor(ground);
                    g.fillRect(0, 0, wide, high);
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                    g.setColor(ink);
                    g.setStroke(new BasicStroke(4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                    int pad = 4;
                    g.drawArc(pad, pad, wide - pad * 2, high - pad * 2, sweep, 80);
                } finally {
                    g.dispose();
                }
            }
        }
    }
}
/*****************************************************************************************
 * End of Class: ExitingApp.java 122026
 ****************************************************************************************/

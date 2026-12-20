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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.Rectangle;

import javax.swing.AbstractButton;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A shown bar keeps each button word.
 * A shown menu keeps each title.
 * The measure is the one the font control already runs.
 * The window is opened by the test and then disposed.
 *
 * @author clayl (2026-12-10)
 */
class ShownFontFitTest {

    /**
     * The method builds a folding panel, seats File, Tools, Transfer Conversation, and Help, and shows a frame at {@code 1600} by {@code 900}.
     * The open window measures the bar and the menu at the stored size.
     * Connect, Disconnect, Reconnect, Clear Terminal, Load File, New Term, and Close Pane keep their words.
     * File, Tools, Transfer Conversation, and Help keep their titles.
     * The method applies bar and menu fonts at {@code 14}, {@code 20}, and {@code 32} and validates the frame after each size.
     * The same measure at 14, 20, and 32 keeps those words.
     * The frame minimum covers the menu and the frame insets.
     * The method disposes the frame.
     * The method does not leave the frame open.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aShownWindowKeepsTheFullWord() throws Exception {
        final JFrame[] held = new JFrame[1];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                /**
                 * The method builds the folding panel, the menu, and the frame, then shows the frame.
                 * The method does not apply the later font sizes.
                 *
                 * @return The method returns nothing.
                 */
                @Override
                public void run() {
                    SshClientProperties properties = new SshClientProperties();
                    SshClientTheme theme = new SshClientTheme(properties);
                    SshConnectionPanel connection = new SshConnectionPanel(properties, theme, quiet());
                    JTabbedPane tabs = new JTabbedPane();
                    tabs.addTab("SSH", new javax.swing.JPanel());
                    tabs.addTab("Aetheris", new javax.swing.JPanel());
                    tabs.addTab("Graph", new javax.swing.JPanel());
                    FoldingPanel folding = new FoldingPanel(connection, tabs, theme, quietPick());
                    JMenuBar bar = new JMenuBar();
                    bar.add(new JMenu("File"));
                    bar.add(new JMenu("Tools"));
                    bar.add(new JMenu("Transfer Conversation"));
                    bar.add(new JMenu("Help"));
                    folding.seatMenu(bar);
                    folding.applyMenuFont(connection.getFontSize());
                    JFrame frame = new JFrame("shown-font");
                    held[0] = frame;
                    frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                    frame.add(folding);
                    frame.setSize(1600, 900);
                    frame.setVisible(true);
                }
            });
            SwingUtilities.invokeAndWait(new Runnable() {
                /**
                 * The method applies the three font sizes and checks the painted words and the frame minimum.
                 * The method does not dispose the frame.
                 *
                 * @return The method returns nothing.
                 */
                @Override
                public void run() {
                    JFrame frame = held[0];
                    FoldingPanel folding = (FoldingPanel) frame.getContentPane().getComponent(0);
                    SshConnectionPanel connection = null;
                    Component[] kids = frame.getContentPane().getComponents();
                    connection = findConnection(kids[0]);
                    int[] sizes = new int[] { 14, 20, 32 };
                    for (int i = 0; i < sizes.length; i++) {
                        connection.applyBarFont(sizes[i]);
                        folding.applyMenuFont(sizes[i]);
                        frame.validate();
                        assertWords(frame, sizes[i]);
                    }
                    Insets insets = frame.getInsets();
                    int chrome = 0;
                    if (insets != null) {
                        chrome = insets.left + insets.right;
                    }
                    int sum = menuSum(frame);
                    Dimension min = frame.getMinimumSize();
                    assertTrue(min.width >= sum + chrome);
                }
            });
        } finally {
            SwingUtilities.invokeAndWait(new Runnable() {
                /**
                 * The method disposes the frame when one was stored.
                 * A null frame is left alone.
                 *
                 * @return The method returns nothing.
                 */
                @Override
                public void run() {
                    if (held[0] != null) {
                        held[0].dispose();
                    }
                }
            });
        }
    }

    /**
     * The method finds the connection bar under the frame.
     * The method returns {@code node} when it is a connection panel.
     * Otherwise the method walks the children and returns the first panel it finds.
     * A tree with no connection panel returns null.
     * The method does not change the tree.
     *
     * @param node The node is the folding panel.
     * @return The return value is the connection bar.
     */
    private static SshConnectionPanel findConnection(Component node) {
        if (node instanceof SshConnectionPanel) {
            return (SshConnectionPanel) node;
        }
        if (node instanceof Container) {
            Component[] kids = ((Container) node).getComponents();
            for (int i = 0; i < kids.length; i++) {
                SshConnectionPanel found = findConnection(kids[i]);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The method adds the preferred width of each menu title.
     * The method finds the menu bar and adds each child's preferred width when that width is above {@code 0}.
     * A missing menu bar returns {@code 0}.
     * The method does not change the fonts.
     *
     * @param frame The frame is the open window.
     * @return The return value is that sum.
     */
    private static int menuSum(JFrame frame) {
        JMenuBar bar = findMenu(frame.getContentPane());
        int sum = 0;
        if (bar == null) {
            return sum;
        }
        int count = bar.getComponentCount();
        for (int i = 0; i < count; i++) {
            Component node = bar.getComponent(i);
            Dimension pref = node.getPreferredSize();
            if (pref != null && pref.width > 0) {
                sum = sum + pref.width;
            }
        }
        return sum;
    }

    /**
     * The method finds the menu bar.
     * The method returns {@code node} when it is a menu bar.
     * Otherwise the method walks the children and returns the first menu bar it finds.
     * A tree with no menu bar returns null.
     * The method does not change the tree.
     *
     * @param node The node is a container in the frame.
     * @return The return value is the menu bar, or null.
     */
    private static JMenuBar findMenu(Component node) {
        if (node instanceof JMenuBar) {
            return (JMenuBar) node;
        }
        if (node instanceof Container) {
            Component[] kids = ((Container) node).getComponents();
            for (int i = 0; i < kids.length; i++) {
                JMenuBar found = findMenu(kids[i]);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The method checks every button word in the window.
     * When {@code node} is a button with text, the painted word is the full text.
     * A button with no text is skipped.
     * The preferred width covers the text and the insets.
     * When {@code node} is a container, the method checks each child the same way.
     * The method does not change the font.
     *
     * @param node The node is the frame.
     * @param size The size is the point size just applied.
     * @return The method returns nothing.
     */
    private static void assertWords(Component node, int size) {
        if (node instanceof AbstractButton) {
            AbstractButton button = (AbstractButton) node;
            String label = button.getText();
            if (label != null && label.length() > 0) {
                String painted = paintedWord(button);
                assertEquals(label, painted, label + " at " + size);
                FontMetrics metrics = button.getFontMetrics(button.getFont());
                Insets insets = button.getInsets();
                int side = 0;
                if (insets != null) {
                    side = insets.left + insets.right;
                }
                int need = metrics.stringWidth(label) + side;
                Dimension pref = button.getPreferredSize();
                assertTrue(pref.width >= need, label + " at " + size);
            }
        }
        if (node instanceof Container) {
            Component[] kids = ((Container) node).getComponents();
            for (int i = 0; i < kids.length; i++) {
                assertWords(kids[i], size);
            }
        }
    }

    /**
     * The method lays the button word out in the button's own box.
     * A width or height below {@code 1} uses the preferred size.
     * The view rectangle is the box inside the insets.
     * The result is the string the button would paint.
     * The method calls {@link SwingUtilities#layoutCompoundLabel} and does not change the button text.
     *
     * @param button The button is one bar button or one menu title.
     * @return The return value is that string.
     */
    private static String paintedWord(AbstractButton button) {
        int width = button.getWidth();
        int height = button.getHeight();
        Dimension pref = button.getPreferredSize();
        if (width < 1 && pref != null) {
            width = pref.width;
        }
        if (height < 1 && pref != null) {
            height = pref.height;
        }
        Insets insets = button.getInsets();
        int left = 0;
        int right = 0;
        int top = 0;
        int bottom = 0;
        if (insets != null) {
            left = insets.left;
            right = insets.right;
            top = insets.top;
            bottom = insets.bottom;
        }
        Rectangle view = new Rectangle(left, top, Math.max(0, width - left - right), Math.max(0, height - top - bottom));
        Rectangle icon = new Rectangle();
        Rectangle text = new Rectangle();
        String label = button.getText();
        if (label == null) {
            label = "";
        }
        return SwingUtilities.layoutCompoundLabel(
                button,
                button.getFontMetrics(button.getFont()),
                label,
                button.getIcon(),
                button.getVerticalAlignment(),
                button.getHorizontalAlignment(),
                button.getVerticalTextPosition(),
                button.getHorizontalTextPosition(),
                view,
                icon,
                text,
                button.getIconTextGap());
    }

    /**
     * The method returns a listener whose callbacks do nothing.
     * The method does not open a socket.
     *
     * @return The method returns that listener.
     */
    private static SshConnectionPanel.Listener quiet() {
        return new SshConnectionPanel.Listener() {
            /**
             * The method ignores a connect request.
             * The method does not open a socket.
             *
             * @return The method returns nothing.
             */
            @Override
            public void connectRequested() {
            }

            /**
             * The method ignores a disconnect request.
             * The method does not close a socket.
             *
             * @return The method returns nothing.
             */
            @Override
            public void disconnectRequested() {
            }

            /**
             * The method ignores a reconnect request.
             * The method does not open a socket.
             *
             * @return The method returns nothing.
             */
            @Override
            public void reconnectRequested() {
            }

            /**
             * The method ignores the font size.
             * The method does not change a font.
             *
             * @param fontSize The font size is unused.
             * @return The method returns nothing.
             */
            @Override
            public void fontSizeChanged(int fontSize) {
            }

            /**
             * The method ignores the session mode.
             * The method does not change the mode.
             *
             * @param mode The mode is unused.
             * @return The method returns nothing.
             */
            @Override
            public void modeChangeRequested(SshSessionMode mode) {
            }

            /**
             * The method ignores a clear request.
             * The method does not clear a terminal.
             *
             * @return The method returns nothing.
             */
            @Override
            public void clearTerminalRequested() {
            }

            /**
             * The method ignores a send-file request.
             * The method does not open a file.
             *
             * @return The method returns nothing.
             */
            @Override
            public void sendFileRequested() {
            }

            /**
             * The method ignores a new-term request.
             * The method does not open a terminal.
             *
             * @return The method returns nothing.
             */
            @Override
            public void newTermRequested() {
            }

            /**
             * The method ignores a close-pane request.
             * The method does not close a pane.
             *
             * @return The method returns nothing.
             */
            @Override
            public void closePaneRequested() {
            }

            /**
             * The method ignores a username choice.
             * The method does not change the user.
             *
             * @return The method returns nothing.
             */
            @Override
            public void usernameChosen() {
            }

            /**
             * The method ignores the graph flag.
             * The method does not open a graph.
             *
             * @param on The flag is unused.
             * @return The method returns nothing.
             */
            @Override
            public void graphEnabled(boolean on) {
            }
        };
    }

    /**
     * The method returns a bar pick whose press does nothing.
     * The method does not show a window.
     *
     * @return The method returns that pick.
     */
    private static FoldingPanel.BarPick quietPick() {
        return new FoldingPanel.BarPick() {
            /**
             * The method ignores the pressed index.
             * The method does not change a tab.
             *
             * @param index The index is unused.
             * @return The method returns nothing.
             */
            @Override
            public void pressed(int index) {
            }
        };
    }
}
/*****************************************************************************************
 * End of Class: ShownFontFitTest.java 122026
 ****************************************************************************************/

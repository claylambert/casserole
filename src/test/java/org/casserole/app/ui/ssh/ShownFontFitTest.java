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
     * The open window measures the bar and the menu at the stored size.
     * Connect, Disconnect, Reconnect, Clear Terminal, Load File, New Term, and Close Pane keep their words.
     * File, Tools, Transfer Conversation, and Help keep their titles.
     * The same measure at 14, 20, and 32 keeps those words.
     * The frame minimum covers the menu and the frame insets.
     */
    // @aa-sdd L40 aetheris-plan-f-411.001.md FINESSE:f-411
    @Test
    void aShownWindowKeepsTheFullWord() throws Exception {
        final JFrame[] held = new JFrame[1];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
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
     * A button with no text is skipped.
     * The painted word is the full text.
     * The preferred width covers the text and the insets.
     *
     * @param node The node is the frame.
     * @param size The size is the point size just applied.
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
     * The result is the string the button would paint.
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

    private static SshConnectionPanel.Listener quiet() {
        return new SshConnectionPanel.Listener() {
            @Override
            public void connectRequested() {
            }

            @Override
            public void disconnectRequested() {
            }

            @Override
            public void reconnectRequested() {
            }

            @Override
            public void fontSizeChanged(int fontSize) {
            }

            @Override
            public void modeChangeRequested(SshSessionMode mode) {
            }

            @Override
            public void clearTerminalRequested() {
            }

            @Override
            public void sendFileRequested() {
            }

            @Override
            public void newTermRequested() {
            }

            @Override
            public void closePaneRequested() {
            }

            @Override
            public void usernameChosen() {
            }

            @Override
            public void graphEnabled(boolean on) {
            }
        };
    }

    private static FoldingPanel.BarPick quietPick() {
        return new FoldingPanel.BarPick() {
            @Override
            public void pressed(int index) {
            }
        };
    }
}

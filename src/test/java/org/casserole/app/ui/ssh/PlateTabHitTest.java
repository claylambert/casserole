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
import java.awt.Rectangle;
import java.awt.event.MouseEvent;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

import org.junit.jupiter.api.Test;

/**
 * A mouse move over a fresh tab painter misses.
 * A laid-out plate tab still hits.
 * The window stayed closed.
 *
 * @author clayl (2026-12-02)
 */
class PlateTabHitTest {

    /**
     * The method, on the event thread, builds a tab strip with SSH and Aetheris and installs the plate painter.
     * A painter installed on a strip that already has tabs has an empty rectangle list.
     * The method moves the mouse to {@code (8, 8)}.
     * A move on that strip returns no tab.
     * The method then sizes the strip to {@code 480} by {@code 240} and lays every child out.
     * A later layout hit on the first tab returns that tab.
     * {@link BasicTabbedPaneUI#tabForCoordinate} on the first tab bounds plus {@code 2} returns {@code 0}.
     * The window stayed closed.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aFreshPlatePainterMissesUntilTheRectanglesExist() throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method installs the plate painter, moves the mouse, and checks the miss and the later hit.
             * The method does not show a window.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                SshClientProperties properties = new SshClientProperties();
                SshClientTheme theme = new SshClientTheme(properties);
                JTabbedPane tabs = new JTabbedPane();
                tabs.addTab("SSH", new JPanel());
                tabs.addTab("Aetheris", new JPanel());
                theme.installPlateTabs(tabs);
                move(tabs, 8, 8);
                BasicTabbedPaneUI ui = (BasicTabbedPaneUI) tabs.getUI();
                assertEquals(-1, ui.tabForCoordinate(tabs, 8, 8));
                tabs.setSize(480, 240);
                layoutAll(tabs);
                Rectangle bounds = ui.getTabBounds(tabs, 0);
                int hit = ui.tabForCoordinate(tabs, bounds.x + 2, bounds.y + 2);
                assertEquals(0, hit);
            }
        });
    }

    /**
     * The method, on the event thread, builds a connection panel and a folding panel over SSH and Aetheris tabs.
     * The method applies {@link FoldingPanel.Beat#MARK}.
     * Folding the bar installs the hidden painter.
     * The UI class name ends with {@code HiddenTabs}.
     * The method moves the mouse to {@code (8, 8)}.
     * A move in that moment returns no tab.
     * The window stayed closed.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aFoldedPainterMissesUntilTheRectanglesExist() throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method folds the bar, moves the mouse, and checks that the hidden painter misses.
             * The method does not show a window.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                SshClientProperties properties = new SshClientProperties();
                SshClientTheme theme = new SshClientTheme(properties);
                JTabbedPane tabs = new JTabbedPane();
                tabs.addTab("SSH", new JPanel());
                tabs.addTab("Aetheris", new JPanel());
                SshConnectionPanel connection = new SshConnectionPanel(properties, theme, quiet());
                FoldingPanel panel = new FoldingPanel(connection, tabs, theme, quietPick());
                panel.apply(FoldingPanel.Beat.MARK);
                move(tabs, 8, 8);
                BasicTabbedPaneUI ui = (BasicTabbedPaneUI) tabs.getUI();
                assertTrue(ui.getClass().getName().endsWith("HiddenTabs"));
                assertEquals(-1, ui.tabForCoordinate(tabs, 8, 8));
            }
        });
    }

    /**
     * The method builds a mouse-moved event at {@code (x, y)} with no modifiers and one click count of {@code 0}.
     * The method dispatches that event on {@code tabs}.
     * The method does not change the tab selection itself.
     *
     * @param tabs The tabs are the strip that receives the move.
     * @param x The x value is the event column.
     * @param y The y value is the event row.
     * @return The method returns nothing.
     */
    private static void move(JTabbedPane tabs, int x, int y) {
        MouseEvent event = new MouseEvent(
            tabs,
            MouseEvent.MOUSE_MOVED,
            System.currentTimeMillis(),
            0,
            x,
            y,
            0,
            false);
        tabs.dispatchEvent(event);
    }

    /**
     * The method calls {@code doLayout} on {@code component}.
     * When the component is a container, the method lays out each child the same way.
     * The method does not show a window.
     *
     * @param component The component is the strip or one child.
     * @return The method returns nothing.
     */
    private static void layoutAll(Component component) {
        component.doLayout();
        if (component instanceof java.awt.Container container) {
            for (int i = 0; i < container.getComponentCount(); i++) {
                layoutAll(container.getComponent(i));
            }
        }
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
 * End of Class: PlateTabHitTest.java 122026
 ****************************************************************************************/

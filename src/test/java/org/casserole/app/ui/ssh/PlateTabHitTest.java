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
     * A painter installed on a strip that already has tabs has an empty rectangle list.
     * A move on that strip returns no tab.
     * A later layout hit on the first tab returns that tab.
     */
    // @aa-sdd L40 aetheris-plan-f-378.001.md FINESSE:f-378
    @Test
    void aFreshPlatePainterMissesUntilTheRectanglesExist() throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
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
     * Folding the bar installs the hidden painter.
     * A move in that moment returns no tab.
     */
    // @aa-sdd L40 aetheris-plan-f-378.001.md FINESSE:f-378
    @Test
    void aFoldedPainterMissesUntilTheRectanglesExist() throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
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

    private static void layoutAll(Component component) {
        component.doLayout();
        if (component instanceof java.awt.Container container) {
            for (int i = 0; i < container.getComponentCount(); i++) {
                layoutAll(container.getComponent(i));
            }
        }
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

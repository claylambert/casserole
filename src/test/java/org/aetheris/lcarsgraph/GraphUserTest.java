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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.FlowLayout;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

/**
 * A user pull-down switches the graph.
 * The pull-down sits under the intent label.
 * It shows only while the second bar is open.
 * The same name focuses that vault.
 * The window stayed closed.
 *
 * @author clayl (2026-12-02)
 */
class GraphUserTest {

    @AfterAll
    static void clearUsers() throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                GraphDesk.showUsers(List.of(), null);
            }
        });
    }

    // @aa-sdd L40 aetheris-plan-f-379.001.md FINESSE:f-379
    @Test
    void thePullDownSitsUnderTheIntentLabel() throws Exception {
        final GraphPane[] held = new GraphPane[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                GraphPane pane = new GraphPane(new GraphModel("user-seat"));
                pane.typeSize(20);
                pane.setSize(1800, 700);
                layoutAll(pane);
                held[0] = pane;
            }
        });
        GraphPane pane = held[0];
        JComboBox<String> combo = pane.userCombo();
        JPanel bb1 = (JPanel) named(pane, "graph-bb1");
        JPanel bb2 = (JPanel) named(pane, "graph-bb2");
        JPanel seat = (JPanel) named(pane, "graph-user-seat");
        JButton tools = (JButton) named(pane, "graph-bb2-fold");
        JButton parent = (JButton) named(pane, "graph-bb1-fold");
        assertEquals("graph-user", combo.getName());
        assertEquals(GraphPane.LABEL, pane.label());
        assertNull(named(pane, "graph-bb1-head"));
        assertNotSame(bb1, combo.getParent());
        assertSame(seat, combo.getParent());
        assertSame(bb1, tools.getParent());
        FlowLayout lead = (FlowLayout) bb1.getLayout();
        assertEquals(FlowLayout.LEFT, lead.getAlignment());
        assertEquals(4, lead.getHgap());
        assertEquals(4, lead.getVgap());
        assertTrue(indexOfText(bb1, "RADIAL") < indexOfName(bb1, "graph-bb2-fold"));
        assertEquals(160, combo.getPreferredSize().width);
        assertEquals(180, combo.getMaximumSize().width);
        JPanel north = (JPanel) pane.getComponent(0);
        JPanel markSeat = (JPanel) ((BorderLayout) north.getLayout()).getLayoutComponent(BorderLayout.EAST);
        Component mark = ((BorderLayout) markSeat.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        assertSame(seat, ((BorderLayout) markSeat.getLayout()).getLayoutComponent(BorderLayout.SOUTH));
        assertFalse(seat.isVisible());
        assertFalse(bb2.isVisible());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                tools.doClick();
                layoutAll(pane);
            }
        });
        assertTrue(seat.isVisible());
        assertTrue(bb2.isVisible());
        Point comboAt = SwingUtilities.convertPoint(combo, 0, 0, pane);
        Point markAt = SwingUtilities.convertPoint(mark, 0, 0, pane);
        int comboCenterX = comboAt.x + combo.getWidth() / 2;
        assertTrue(comboAt.y >= markAt.y + mark.getHeight() - 1, comboAt.y + " under " + markAt.y);
        assertTrue(comboCenterX >= markAt.x, comboCenterX + " inside " + markAt.x);
        assertTrue(comboCenterX <= markAt.x + mark.getWidth(), comboCenterX + " inside mark");
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                parent.doClick();
                layoutAll(pane);
            }
        });
        assertFalse(seat.isVisible());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                parent.doClick();
                layoutAll(pane);
            }
        });
        assertTrue(seat.isVisible());
        assertTrue(bb2.isVisible());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                tools.doClick();
                layoutAll(pane);
            }
        });
        assertFalse(seat.isVisible());
        assertFalse(bb2.isVisible());
    }

    @Test
    void aChoiceNamesThatUserOnce() throws Exception {
        final int[] picks = new int[1];
        final String[] chosen = new String[1];
        final GraphPane[] held = new GraphPane[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                GraphPane pane = new GraphPane(new GraphModel("user-pick"));
                pane.hearUser(new Consumer<String>() {
                    @Override
                    public void accept(String name) {
                        picks[0] = picks[0] + 1;
                        chosen[0] = name;
                    }
                });
                List<String> names = new ArrayList<String>();
                names.add("alice");
                names.add(null);
                names.add("");
                names.add("alice");
                names.add("joe");
                pane.showUsers(names, "alice");
                held[0] = pane;
            }
        });
        GraphPane pane = held[0];
        assertEquals("alice", pane.userCombo().getSelectedItem());
        assertEquals(2, pane.userCombo().getItemCount());
        assertEquals(0, picks[0]);
        assertNull(pane.cautionLine());
        assertTrue(pane.userCombo().getToolTipText().startsWith("Selected user: alice."));
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.userCombo().setSelectedItem("joe");
            }
        });
        assertEquals(1, picks[0]);
        assertEquals("joe", chosen[0]);
        assertNull(pane.cautionLine());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showUsers(List.of("alice"), null);
            }
        });
        assertEquals(-1, pane.userCombo().getSelectedIndex());
        assertEquals(1, picks[0]);
        assertEquals(
                "No user is selected. Choosing a name switches the graph to that connected user.",
                pane.userCombo().getToolTipText());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showUsers(List.of("alice"), "");
            }
        });
        assertEquals(-1, pane.userCombo().getSelectedIndex());
        assertEquals(1, picks[0]);
    }

    @Test
    void aLaterPaneKeepsTheConnectedUsers() throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                GraphDesk.showUsers(List.of("alice", "joe", "alice"), "joe");
            }
        });
        GraphPane later = GraphDesk.pane("f377-later", "f377-later");
        assertEquals(2, later.userCombo().getItemCount());
        assertEquals("alice", later.userCombo().getItemAt(0));
        assertEquals("joe", later.userCombo().getItemAt(1));
        assertEquals("joe", later.userCombo().getSelectedItem());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                GraphDesk.showUsers(List.of(), null);
            }
        });
    }

    private static void layoutAll(Component component) {
        if (!(component instanceof Container)) {
            return;
        }
        Container box = (Container) component;
        box.doLayout();
        int count = box.getComponentCount();
        for (int i = 0; i < count; i++) {
            layoutAll(box.getComponent(i));
        }
    }

    private static Component named(Component root, String name) {
        if (name.equals(root.getName())) {
            return root;
        }
        if (root instanceof Container) {
            Container box = (Container) root;
            int count = box.getComponentCount();
            for (int i = 0; i < count; i++) {
                Component found = named(box.getComponent(i), name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JButton buttonText(Container row, String text) {
        int count = row.getComponentCount();
        for (int i = 0; i < count; i++) {
            Component child = row.getComponent(i);
            if (child instanceof JButton && text.equals(((JButton) child).getText())) {
                return (JButton) child;
            }
        }
        return null;
    }

    private static int indexOfText(Container row, String text) {
        int count = row.getComponentCount();
        for (int i = 0; i < count; i++) {
            Component child = row.getComponent(i);
            if (child instanceof JButton && text.equals(((JButton) child).getText())) {
                return i;
            }
        }
        return -1;
    }

    private static int indexOfName(Container row, String name) {
        int count = row.getComponentCount();
        for (int i = 0; i < count; i++) {
            if (name.equals(row.getComponent(i).getName())) {
                return i;
            }
        }
        return -1;
    }
}

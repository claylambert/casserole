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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.casserole.app.ui.ssh.SshClientProperties;
import org.casserole.app.ui.ssh.SshClientTheme;
import org.casserole.app.ui.ssh.SshConnectionPanel;
import org.casserole.app.ui.ssh.SshSessionMode;
import org.junit.jupiter.api.Test;

/**
 * A graph button wears a round corner.
 * The text keeps four pixels above it and four pixels below it.
 * The row keeps four pixels around each button.
 * BB1 keeps four more pixels above the buttons.
 * BB2 keeps four more pixels below the buttons.
 * The bar ground is darkened once more.
 * The test does not open a window.
 *
 * @author clayl (2026-11-27)
 */
class GraphBarShapeTest {

    /**
     * A page-1 pane checks the bar ground, the two rows, and six round buttons.
     * One deepen of the blue ground is the middle blue, and the bar ground is that color deepened again.
     * BB1 and BB2 keep four pixels around each button.
     * BB1 keeps four more pixels above the buttons.
     * BB2 keeps four more pixels below the buttons.
     * WHOLE, reset layout, the two fold marks, and the zoom marks each keep at least three pixels above the text and below it.
     * Each of those buttons is not opaque, and the painted corner sits outside the fill.
     * The plate face leaves the round face in place.
     * The bar ground keeps its hue.
     * The ground is darkened once more.
     */
    @Test
    void aGraphButtonWearsARoundCorner() throws Exception {
        GraphPane pane = GraphDesk.pane("round", "conversation");
        pane.showPage(1);
        pane.strip().sync();
        JPanel ground = (JPanel) pane.getComponent(0);
        Color once = GraphStrip.deepen(new Color(0x3A78C2));
        assertEquals(new Color(0x446C9B), once);
        Color twice = GraphStrip.barGround();
        assertEquals(new Color(0x445E7C), twice);
        assertEquals(GraphStrip.deepen(once), twice);
        assertEquals(twice, ground.getBackground());
        JPanel bb1 = (JPanel) named(pane.strip(), "graph-bb1");
        JPanel bb2 = (JPanel) named(pane.strip(), "graph-bb2");
        assertEquals(4, bb1.getInsets().top);
        assertEquals(0, bb1.getInsets().bottom);
        assertEquals(0, bb2.getInsets().top);
        assertEquals(4, bb2.getInsets().bottom);
        FlowLayout lead = (FlowLayout) bb1.getLayout();
        FlowLayout rest = (FlowLayout) bb2.getLayout();
        assertTrue(lead.getHgap() >= 4);
        assertTrue(lead.getVgap() >= 4);
        assertTrue(rest.getHgap() >= 4);
        assertTrue(rest.getVgap() >= 4);
        JButton whole = buttonText(pane.strip(), "WHOLE");
        JButton reset = buttonText(pane.strip(), "RESET LAYOUT");
        JButton fold = (JButton) named(pane.strip(), "graph-bb1-fold");
        JButton tools = (JButton) named(pane.strip(), "graph-bb2-fold");
        JButton minus = (JButton) named(pane.strip(), "graph-zoom-minus");
        JButton plus = (JButton) named(pane.strip(), "graph-zoom-plus");
        JButton[] bars = {whole, reset, fold, tools, minus, plus};
        SshClientTheme theme = new SshClientTheme(new SshClientProperties());
        Method seat = SshClientTheme.class.getDeclaredMethod("seatPlateFace", AbstractButton.class);
        seat.setAccessible(true);
        for (int i = 0; i < bars.length; i++) {
            Insets insets = bars[i].getInsets();
            assertTrue(insets.top >= 3, bars[i].getText());
            assertTrue(insets.bottom >= 3, bars[i].getText());
            assertTrue(bars[i].getUI().getClass().getName().endsWith("RoundFace"));
            assertFalse(bars[i].isOpaque());
            int before = bars[i].getBackground().getRGB();
            seat.invoke(theme, bars[i]);
            assertEquals(before, bars[i].getBackground().getRGB());
            assertTrue(bars[i].getUI().getClass().getName().endsWith("RoundFace"));
            BufferedImage image = plate(bars[i]);
            int pad = image.getRGB(image.getWidth() / 2, 2);
            int corner = image.getRGB(0, 0);
            assertEquals(before, pad);
            assertNotEquals(before, corner);
        }
    }

    /**
     * The method sizes the button to its preferred size, and each side is at least one pixel.
     * It paints the button into an RGB image of that size and returns the image.
     * It does not change the button text.
     *
     * @param button The button is the control to paint.
     * @return The painted image.
     */
    private static BufferedImage plate(JButton button) {
        int width = button.getPreferredSize().width;
        int height = button.getPreferredSize().height;
        if (width < 1) {
            width = 1;
        }
        if (height < 1) {
            height = 1;
        }
        button.setSize(width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D graphics = image.createGraphics();
        try {
            button.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    /**
     * The Fast switch sits after STOP and before PALETTE.
     * LOAD stays immediately before STOP, and no button reads RELOAD.
     * The knob is 36 by 22 and starts off, so the word reads Deep.
     * Off reads Deep and paints the red knob on the left.
     * A click turns the pane fast, the word reads Fast, and the green knob sits on the right.
     * On reads Fast and paints the green knob on the right.
     * A disabled knob is grey.
     */
    @Test
    void aFastSwitchSitsAfterStop() {
        GraphPane pane = GraphDesk.pane("fast-switch", "conversation");
        JPanel bb1 = (JPanel) named(pane.strip(), "graph-bb1");
        JButton load = buttonText(pane.strip(), "LOAD");
        JButton stop = buttonText(pane.strip(), "STOP");
        JButton palette = buttonText(pane.strip(), "PALETTE");
        assertTrue(load.getToolTipText().startsWith("LOAD"));
        assertEquals(index(bb1, load) + 1, index(bb1, stop));
        assertEquals(null, buttonText(pane.strip(), "RELOAD"));
        Component seat = named(pane.strip(), "graph-fast");
        Component knob = named(pane.strip(), "graph-fast-switch");
        JLabel word = (JLabel) named(pane.strip(), "graph-fast-word");
        assertEquals(index(bb1, stop) + 1, index(bb1, seat));
        assertEquals(index(bb1, seat) + 1, index(bb1, palette));
        assertEquals(new Dimension(36, 22), knob.getPreferredSize());
        assertFalse(pane.fast());
        assertEquals("Deep", word.getText());
        BufferedImage off = plateKnob(knob);
        assertEquals(0xFFE53935, off.getRGB(10, 11));
        assertNotEquals(0xFF00FF66, off.getRGB(26, 11));
        knob.dispatchEvent(new MouseEvent(knob, MouseEvent.MOUSE_CLICKED,
                System.currentTimeMillis(), 0, 10, 10, 1, false));
        assertTrue(pane.fast());
        assertEquals("Fast", word.getText());
        BufferedImage on = plateKnob(knob);
        assertEquals(0xFF00FF66, on.getRGB(26, 11));
        knob.setEnabled(false);
        BufferedImage grey = plateKnob(knob);
        assertEquals(0xFF9E9E9E, grey.getRGB(26, 11));
    }

    /**
     * Enable Graph sits to the right of Remember password.
     * The switch defaults to off and paints the red knob on the left.
     * A click stores the flag in memory and paints the green knob on the right.
     * A fresh store with no key stays off.
     * The click does not write the client file.
     */
    @Test
    void enableGraphSitsAfterRememberPassword() {
        SshClientProperties properties = new SshClientProperties();
        assertFalse(properties.isGraphEnabled());
        final boolean[] heard = new boolean[1];
        final boolean[] value = new boolean[1];
        SshConnectionPanel panel = new SshConnectionPanel(properties, new SshClientTheme(properties),
                new SshConnectionPanel.Listener() {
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
                        heard[0] = true;
                        value[0] = on;
                    }
                });
        JCheckBox remember = checkText(panel, "Remember password");
        Component seat = named(panel, "graph-enable");
        JLabel word = (JLabel) named(panel, "graph-enable-word");
        Component knob = named(panel, "graph-enable-switch");
        assertEquals(index((Container) remember.getParent(), remember) + 1, index((Container) seat.getParent(), seat));
        assertEquals("Enable Graph", word.getText());
        assertEquals(new Dimension(36, 22), knob.getPreferredSize());
        BufferedImage off = plateKnob(knob);
        assertEquals(0xFFE53935, off.getRGB(10, 11));
        assertNotEquals(0xFF00FF66, off.getRGB(26, 11));
        knob.dispatchEvent(new MouseEvent(knob, MouseEvent.MOUSE_CLICKED,
                System.currentTimeMillis(), 0, 10, 10, 1, false));
        assertTrue(properties.isGraphEnabled());
        assertTrue(heard[0]);
        assertTrue(value[0]);
        BufferedImage on = plateKnob(knob);
        assertEquals(0xFF00FF66, on.getRGB(26, 11));
        assertFalse(new SshClientProperties().isGraphEnabled());
    }

    /**
     * Enable Graph stays inside the host row when that row wraps.
     * The seat keeps its preferred height.
     * The seat sits on a later line than the first host child.
     * The button row starts at least four pixels below Enable Graph.
     * The test does not open a window.
     */
    @Test
    void enableGraphStaysVisibleWhenTheControlRowWraps() {
        SshClientProperties properties = new SshClientProperties();
        SshConnectionPanel panel = new SshConnectionPanel(properties, new SshClientTheme(properties),
                new SshConnectionPanel.Listener() {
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
                });
        Component seat = named(panel, "graph-enable");
        Container host = seat.getParent();
        int oneLine = host.getPreferredSize().width;
        int narrow = oneLine - seat.getPreferredSize().width;
        if (narrow < 240) {
            narrow = 240;
        }
        panel.setSize(narrow, 640);
        panel.doLayout();
        panel.doLayout();
        host.doLayout();
        assertEquals(seat.getPreferredSize().height, seat.getHeight());
        assertTrue(seat.getY() + seat.getHeight() <= host.getHeight());
        assertTrue(seat.getY() > host.getComponent(0).getY());
        JButton connect = buttonText(panel, "Connect");
        Container buttons = connect.getParent();
        assertEquals(host.getParent(), buttons.getParent());
        int graphBottom = host.getY() + seat.getY() + seat.getHeight();
        assertTrue(buttons.getY() - graphBottom >= 4);
    }

    /**
     * The method returns the child index of the component, or -1 when the container does not hold it.
     * It does not add the child.
     *
     * @param box The box is the parent to search.
     * @param child The child is the component to find.
     * @return The index, or -1 when the child is absent.
     */
    private static int index(Container box, Component child) {
        for (int i = 0; i < box.getComponentCount(); i++) {
            if (box.getComponent(i) == child) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The method sizes the knob to 36 by 22 and paints it into an ARGB image of that size.
     * It does not change the enabled state.
     *
     * @param knob The knob is the switch to paint.
     * @return The painted image.
     */
    private static BufferedImage plateKnob(Component knob) {
        knob.setSize(36, 22);
        BufferedImage image = new BufferedImage(36, 22, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graphics = image.createGraphics();
        try {
            knob.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    /**
     * The method walks the component and its children and returns the first one whose name matches.
     * It returns null when no component has that name.
     * It does not change any name.
     *
     * @param root The root is the component to search.
     * @param name The name is the component name to match.
     * @return The matching component, or null when none matches.
     */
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

    /**
     * The method walks the component and its children and returns the first checkbox whose text matches.
     * It returns null when none matches.
     * It does not change the selection.
     *
     * @param root The root is the component to search.
     * @param text The text is the checkbox label to match.
     * @return The checkbox, or null when none matches.
     */
    private static JCheckBox checkText(Component root, String text) {
        if (root instanceof JCheckBox && text.equals(((JCheckBox) root).getText())) {
            return (JCheckBox) root;
        }
        if (root instanceof Container) {
            Container box = (Container) root;
            int count = box.getComponentCount();
            for (int i = 0; i < count; i++) {
                JCheckBox found = checkText(box.getComponent(i), text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The method walks the component and its children and returns the first button whose text matches.
     * It returns null when none matches.
     * It does not press the button.
     *
     * @param root The root is the component to search.
     * @param text The text is the button label to match.
     * @return The button, or null when none matches.
     */
    private static JButton buttonText(Component root, String text) {
        if (root instanceof JButton && text.equals(((JButton) root).getText())) {
            return (JButton) root;
        }
        if (root instanceof Container) {
            Container box = (Container) root;
            int count = box.getComponentCount();
            for (int i = 0; i < count; i++) {
                JButton found = buttonText(box.getComponent(i), text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
/*****************************************************************************************
 * End of Class: GraphBarShapeTest.java 122026
 ****************************************************************************************/

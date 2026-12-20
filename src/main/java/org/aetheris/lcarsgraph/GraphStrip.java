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

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicButtonUI;

/**
 * The control strip sits on the north of the pane.
 * BB1 holds the controls through RADIAL.
 * BB2 holds the rest and starts hidden.
 * A mark at the left folds both bars.
 * A mark at the end of BB1 shows BB2.
 * A pull-down sits in the open width after that mark.
 * The choices are not saved.
 * A bar button wears a round corner.
 * The corner arc is twelve pixels, the same arc the Aetheris bar uses.
 * The text keeps four pixels above it and four pixels below it.
 * The row keeps four pixels around each button.
 * BB1 keeps four more pixels above the buttons.
 * BB2 keeps four more pixels below the buttons.
 * A bar fill keeps its hue.
 * The saturation is four fifths of the source.
 * The brightness is four fifths of the source.
 * The bar ground is darkened once more.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1474 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphStrip extends JPanel { // @aa-sdd PK-1482 PK-1507 PK-1509 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md

    private static final int CORNER = 12;
    private static final int TEXT_PAD = 4;
    private static final int SIDE_PAD = 10;
    private static final int BUTTON_GAP = 4;
    private static final int OUTER_PAD = 4;

    private static final Color PURPLE_FILL = deepen(new Color(0x994499));
    private static final Color PURPLE_EDGE = new Color(0x7C2BFF);
    private static final Color RED_FILL = deepen(new Color(0x994444));
    private static final Color RED_DEEP = deepen(new Color(0x662E2E));
    private static final Color RED_EDGE = new Color(0xFF6600);
    private static final Color BUTTON_INK = new Color(0xFFFFFF);
    private static final Color SELECTED_FILL = deepen(new Color(0x4E8AD4));

    /**
     * The method darkens one bar fill from its own color.
     * The hue stays.
     * The saturation is four fifths of the source.
     * The brightness is four fifths of the source.
     *
     * @param color The color is the source background.
     * @return The method returns the darker fill.
     */
    static Color deepen(Color color) {
        float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        return new Color(Color.HSBtoRGB(hsb[0], hsb[1] * 0.80f, hsb[2] * 0.80f));
    }

    /**
     * The method returns the ground behind BB1 and BB2.
     * The hue stays.
     * Saturation and brightness are four fifths, then four fifths again.
     *
     * @return The method returns that ground.
     */
    static Color barGround() {
        return deepen(deepen(new Color(0x3A78C2)));
    }

    private static final String[] ACTS = {"PIN", "SPLIT", "MERGE", "REJECT", "PROMOTE", "DEMOTE"};
    private static final String[] LAYOUTS = {"LAYERED", "FORCE", "RADIAL"};

    private final GraphPane pane;
    private final Map<String, JButton> buttons = new LinkedHashMap<>();
    private final Map<String, Color> fills = new LinkedHashMap<>();
    private final JPanel openBody;
    private final JPanel bb1;
    private final JPanel bb2;
    private final JButton parentMark;
    private final JButton toolsMark;
    private final JPanel foldLine;
    private final JComponent bridge;
    private final ZoomDial zoom;
    private final FastSwitch fastSwitch;
    private final JLabel fastWord;
    private final JComboBox<String> userCombo;
    private final JPanel userSeat;
    private boolean barsOpen = true;
    private boolean toolsOpen = false;
    private boolean usersAdjusting;

    /**
     * The constructor builds the two bars on one pane.
     * The strip is a border layout and is not opaque. BB1 and BB2 are rows. BB2 starts hidden.
     * The parent mark folds both bars. The tools mark shows or hides BB2.
     * BB1 receives the filter, load, fast, palette, and layout controls, then the tools mark.
     * BB2 receives reset, the zoom dial, the bridge, and the act buttons.
     * The user pull-down is built, kept off the bars, and left hidden until both bars are open.
     * The folded line is built and hidden. The open body and that line are added, then both marks are seated.
     * Choices are not saved. The model is not edited.
     *
     * @param pane The pane receives the control presses, the user pick, and the fast switch.
     */
    public GraphStrip(GraphPane pane) {
        super(new BorderLayout());
        this.pane = pane;
        setOpaque(false);
        openBody = new JPanel(new BorderLayout());
        openBody.setName("graph-bars");
        openBody.setOpaque(false);
        bb1 = row("graph-bb1");
        bb2 = row("graph-bb2");
        bb1.setBorder(new EmptyBorder(OUTER_PAD, 0, 0, 0));
        bb2.setBorder(new EmptyBorder(0, 0, OUTER_PAD, 0));
        bb2.setVisible(false);
        parentMark = mark("graph-bb1-fold");
        toolsMark = mark("graph-bb2-fold");
        parentMark.addActionListener(new ActionListener() {
            /**
             * The method toggles both graph bars.
             * The open flag is flipped and the parent mark is seated again.
             * The tools flag is not changed. The choice is not saved.
             *
             * @param event The event is the parent mark press.
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                barsOpen = !barsOpen;
                seatParent();
            }
        });
        toolsMark.addActionListener(new ActionListener() {
            /**
             * The method toggles BB2.
             * The tools flag is flipped and the tools mark is seated again.
             * The parent fold is not changed. The choice is not saved.
             *
             * @param event The event is the tools mark press.
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                toolsOpen = !toolsOpen;
                seatTools();
            }
        });
        bb1.add(rail("graph-bb1-fold-rail"));
        button("WHOLE", "WHOLE. Show every intent.", bb1);
        button("REICHENBACH", "REICHENBACH. Show the intents the sink allows.", bb1);
        button("MODEL", "MODEL. Leave the filter as it is.", bb1);
        button("LOAD", "LOAD. Clear this graph and infer the conversation again.", bb1);
        button("STOP", "STOP. Stop this graph load.", bb1);
        fastSwitch = new FastSwitch();
        fastWord = new JLabel("Deep");
        fastWord.setName("graph-fast-word");
        fastWord.setOpaque(false);
        fastWord.setForeground(new Color(0xFFF8E8));
        fastWord.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        fastWord.setToolTipText("Fast sends the fast preamble. Deep sends the deep preamble.");
        JPanel fastSeat = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        fastSeat.setName("graph-fast");
        fastSeat.setOpaque(false);
        fastSeat.add(fastSwitch);
        fastSeat.add(fastWord);
        bb1.add(fastSeat);
        button("PALETTE", "PALETTE. Store a chosen ink.", bb1);
        button("EVERYTHING", "EVERYTHING. Leave the closer picture. Open the clustered wrap.", bb1);
        button("LAYERED", "LAYERED. Open the layered reference.", bb1);
        button("FORCE", "FORCE. Open the force reference.", bb1);
        button("RADIAL", "RADIAL. Open the radial reference.", bb1);
        bb1.add(rail("graph-bb1-tools-rail"));
        bb1.add(toolsMark);
        button("RESET LAYOUT", "RESET LAYOUT. Lay the selected layout out again.", bb2);
        zoom = new ZoomDial(pane);
        bb2.add(zoom);
        bridge = new JComponent() {
            /**
             * The method returns the bridge's preferred size.
             * The width is 8 and the height is 18. The parent is not measured.
             *
             * @return The return value is that size.
             */
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(8, 18);
            }

            /**
             * The method paints the bridge as a two-pixel vertical mark.
             * The mark is gray and starts at x 3. The buttons are not painted here.
             *
             * @param graphics The graphics Swing passed for the bridge.
             */
            @Override
            protected void paintComponent(Graphics graphics) {
                graphics.setColor(new Color(0x8A8A8A));
                graphics.fillRect(3, 0, 2, getHeight());
            }
        };
        bridge.setToolTipText("Divider. The mark separates the layout icons from the act buttons.");
        bb2.add(bridge);
        button("PIN", "PIN. Store or clear the pin on each selected intent.", bb2);
        button("SPLIT", "SPLIT. Split each selected meat word.", bb2);
        button("MERGE", "MERGE. Merge the selected meat words.", bb2);
        button("REJECT", "REJECT. Store or clear the reject on each selected intent.", bb2);
        button("PROMOTE", "PROMOTE. Promote each selected meat word.", bb2);
        button("DEMOTE", "DEMOTE. Turn each selected intent into a meat word of every intent it joins.", bb2);
        userCombo = new JComboBox<String>();
        userCombo.setName("graph-user");
        userCombo.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        userCombo.setToolTipText(userTip(""));
        seatUserSize();
        userCombo.addActionListener(new ActionListener() {
            /**
             * The method switches the graph to the chosen user.
             * A fill still in progress returns and does not pick.
             * A missing selected item returns. Any other item becomes text, the tooltip is set, and the pane picks that user.
             * The choice is not saved by this listener.
             *
             * @param event The event is the pull-down change.
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                if (usersAdjusting) {
                    return;
                }
                Object item = userCombo.getSelectedItem();
                if (item == null) {
                    return;
                }
                String name = String.valueOf(item);
                userCombo.setToolTipText(userTip(name));
                pane.pickUser(name);
            }
        });
        userSeat = new JPanel(new GridBagLayout());
        userSeat.setName("graph-user-seat");
        userSeat.setOpaque(false);
        userSeat.setVisible(false);
        GridBagConstraints userHold = new GridBagConstraints();
        userHold.anchor = GridBagConstraints.CENTER;
        userHold.weightx = 1;
        userHold.weighty = 1;
        userSeat.add(userCombo, userHold);
        JPanel stack = new JPanel(new BorderLayout());
        stack.setName("graph-bar-stack");
        stack.setOpaque(false);
        stack.add(bb1, BorderLayout.NORTH);
        stack.add(bb2, BorderLayout.SOUTH);
        openBody.add(stack, BorderLayout.CENTER);
        foldLine = new JPanel(new BorderLayout()) {
            /**
             * The method returns the folded line's preferred size.
             * The height starts at 1 and grows to the parent mark's preferred height when that height is larger.
             * The width is 120. The bars are not shown by this size.
             *
             * @return The return value is that size.
             */
            @Override
            public Dimension getPreferredSize() {
                int height = 1;
                Dimension markSize = parentMark.getPreferredSize();
                if (markSize != null && markSize.height > height) {
                    height = markSize.height;
                }
                return new Dimension(120, height);
            }

            /**
             * The method returns the folded line's minimum size.
             * It returns the preferred size. No second measurement is made.
             *
             * @return The return value is that size.
             */
            @Override
            public Dimension getMinimumSize() {
                return getPreferredSize();
            }

            /**
             * The method returns the folded line's maximum size.
             * The width is the largest int. The height is the preferred height.
             *
             * @return The return value is that size.
             */
            @Override
            public Dimension getMaximumSize() {
                Dimension preferred = getPreferredSize();
                return new Dimension(Integer.MAX_VALUE, preferred.height);
            }

            /**
             * The method paints the folded line beside the parent mark.
             * When the parent mark is not on this line, nothing is drawn.
             * Otherwise a gray horizontal line is drawn at mid-height, from just after the mark to 16 pixels before the right edge.
             * A right edge that is not past the left edge draws nothing. The bars are not painted.
             *
             * @param graphics The graphics Swing passed for the folded line.
             */
            @Override
            protected void paintComponent(Graphics graphics) {
                if (parentMark.getParent() != this) {
                    return;
                }
                graphics.setColor(new Color(0x8A8A8A));
                int y = getHeight() / 2;
                int leftX = parentMark.getWidth() + 6;
                int rightX = getWidth() - 16;
                if (rightX > leftX) {
                    graphics.drawLine(leftX, y, rightX, y);
                }
            }
        };
        foldLine.setName("graph-bb1-fold-line");
        foldLine.setOpaque(false);
        foldLine.setVisible(false);
        add(openBody, BorderLayout.CENTER);
        add(foldLine, BorderLayout.SOUTH);
        seatParent();
        seatTools();
    }

    /**
     * The method sends one control name to the pane.
     * The pane's control handler is called with that name. This strip does not branch on the name.
     * The model is not edited here.
     *
     * @param name The name is the button label.
     */
    public void press(String name) {
        pane.onControl(name);
    }

    /**
     * The method asks the pane to store one ink on a group.
     * The pane's store is called with the group and the ink. This strip does not write a file.
     *
     * @param group The group is the store key.
     * @param ink The ink is the color being stored.
     */
    public void store(String group, String ink) {
        pane.store(group, ink);
    }

    /**
     * The method returns the fill stored for one button.
     * A name with no stored fill returns the purple fill. Any other name returns the color last painted.
     * The button is not repainted.
     *
     * @param name The name is the button label.
     * @return The return value is that fill.
     */
    public Color fill(String name) {
        Color color = fills.get(name);
        if (color == null) {
            return PURPLE_FILL;
        }
        return color;
    }

    /**
     * The method returns the word color of one button.
     * A missing button returns the white button ink. Any other button returns its foreground.
     * The button is not repainted.
     *
     * @param name The name is the button label.
     * @return The return value is that color.
     */
    public Color ink(String name) {
        JButton button = buttons.get(name);
        if (button == null) {
            return BUTTON_INK;
        }
        return button.getForeground();
    }

    /**
     * The method returns the tooltip of one button.
     * A missing button returns null. Any other button returns its tooltip text.
     * The tooltip is not changed.
     *
     * @param name The name is the button label.
     * @return The return value is that text, or null when the button is absent.
     */
    public String tip(String name) {
        JButton button = buttons.get(name);
        if (button == null) {
            return null;
        }
        return button.getToolTipText();
    }

    /**
     * The method reports whether one button is on screen.
     * A missing button returns false. A button that is present returns its visible flag.
     * The flag is not changed.
     *
     * @param name The name is the button label.
     * @return The return value is true when that button is visible.
     */
    public boolean visible(String name) {
        JButton button = buttons.get(name);
        return button != null && button.isVisible();
    }

    /**
     * The method reports whether the bridge between the layout icons and the act buttons is visible.
     * The bridge's visible flag is returned. It is not changed.
     *
     * @return The return value is true when the bridge is visible.
     */
    public boolean bridgeVisible() {
        return bridge.isVisible();
    }

    /**
     * The method seats one point size on every strip button.
     * A plain sans serif font of that size is built. Each named button, both marks, the zoom dial, and the fast word take it.
     * The user pull-down takes that size, then its preferred width is seated again.
     * The strip revalidates and repaints. The model is not edited.
     *
     * @param size The size is the seated point size.
     */
    public void seatType(int size) {
        Font font = new Font(Font.SANS_SERIF, Font.PLAIN, size);
        for (JButton button : buttons.values()) {
            button.setFont(font);
        }
        parentMark.setFont(font);
        toolsMark.setFont(font);
        zoom.seatFont(font);
        fastWord.setFont(font);
        userCombo.setFont(font);
        seatUserSize();
        revalidate();
        repaint();
    }

    /**
     * The method fills the user pull-down.
     * The adjusting flag is set first, so the pull-down listener does not pick a user.
     * The items are cleared. A null name list adds nothing. A null name is skipped. An empty name is skipped.
     * A null selection clears the pull-down. An empty selection clears the pull-down.
     * Any other selection is selected, and a selection the list does not hold is cleared.
     * The tooltip follows the selection text. The adjusting flag is cleared before the method returns.
     * The fill does not choose a user.
     *
     * @param names The names are the connected users. A null list leaves the pull-down empty.
     * @param selected The selected name is the focused user. A null selection clears the pull-down.
     */
    void showUsers(List<String> names, String selected) {
        usersAdjusting = true;
        try {
            userCombo.removeAllItems();
            if (names != null) {
                for (int i = 0; i < names.size(); i++) {
                    String name = names.get(i);
                    if (name == null || name.isEmpty()) {
                        continue;
                    }
                    userCombo.addItem(name);
                }
            }
            if (selected == null || selected.isEmpty()) {
                userCombo.setSelectedIndex(-1);
                userCombo.setToolTipText(userTip(""));
            } else {
                userCombo.setSelectedItem(selected);
                if (userCombo.getSelectedIndex() < 0) {
                    userCombo.setSelectedIndex(-1);
                }
                userCombo.setToolTipText(userTip(selected));
            }
        } finally {
            usersAdjusting = false;
        }
    }

    /**
     * The method returns the user pull-down.
     * The combo is returned as held. Its items are not filled and its selection is not changed.
     *
     * @return The return value is that pull-down.
     */
    JComboBox<String> userCombo() {
        return userCombo;
    }

    /**
     * The method returns the seat under the intent label.
     * The seat holds the user pull-down. Visibility is not changed and the pull-down is not filled.
     *
     * @return The return value is that seat.
     */
    JPanel userSeat() {
        return userSeat;
    }

    /**
     * The method builds the hover text for the user pull-down.
     * An empty name says that no user is selected.
     * Any other name names that user.
     * Choosing a name switches the graph to that connected user.
     *
     * @param name The name is the focused user, or empty when none is focused.
     * @return The return value is that hover text.
     */
    private static String userTip(String name) {
        if (name == null || name.isEmpty()) {
            return "No user is selected. Choosing a name switches the graph to that connected user.";
        }
        return "Selected user: " + name + ". Choosing a name switches the graph to that connected user.";
    }

    /**
     * The method keeps the pull-down one hundred sixty pixels wide.
     * The preferred size and the maximum size are cleared, then the preferred size is measured.
     * A missing measurement or a height below 1 uses a height of 24. The height follows the seated font.
     * The preferred size becomes 160 by that height. The maximum size becomes 180 by that height.
     * The pull-down does not grow past one hundred eighty pixels. The items are not changed.
     */
    private void seatUserSize() {
        userCombo.setPreferredSize(null);
        userCombo.setMaximumSize(null);
        Dimension pref = userCombo.getPreferredSize();
        int height = pref == null || pref.height < 1 ? 24 : pref.height;
        userCombo.setPreferredSize(new Dimension(160, height));
        userCombo.setMaximumSize(new Dimension(180, height));
    }

    /**
     * The method applies the percent typed in the zoom field.
     * It calls the dial to stop the timer and apply the field at once.
     * A blank field restores the current percent.
     * A value that is not an integer restores the current percent.
     * The percent is not stored.
     */
    void applyZoomText() {
        zoom.finishTyped();
    }

    /**
     * The method reads the point size of one named button.
     * A missing name returns 0. A button with no font returns 0.
     * Any other button returns its font size. The font is not changed.
     *
     * @param name The name is the button label.
     * @return The return value is that point size, or 0 when the button or the font is absent.
     */
    public int buttonPoints(String name) {
        JButton button = buttons.get(name);
        if (button == null || button.getFont() == null) {
            return 0;
        }
        return button.getFont().getSize();
    }

    /**
     * The method shows the Fast switch.
     * On reads Fast and sits the knob on the right.
     * Off reads Deep and sits the knob on the left.
     *
     * @param on The flag is true when the light brief is sent.
     */
    void showFast(boolean on) {
        fastSwitch.setOn(on);
        fastWord.setText(on ? "Fast" : "Deep");
    }

    /**
     * The method matches the buttons to the pane's page.
     * Pages 10 through 13 show the layout buttons. Pages 1 through 8, and those layout pages, show the act buttons.
     * The bridge shows only when both of those sets are on. Other pages hide the layout buttons, and a page outside both ranges hides the acts.
     * WHOLE and REICHENBACH take the selected fill when the filter matches that name. MODEL, LOAD, STOP, PALETTE, and EVERYTHING stay idle.
     * LAYERED, FORCE, and RADIAL take the selected fill when the pane has marked that layout.
     * RESET LAYOUT is painted red. Each act is painted from the picked intents.
     * The zoom field shows the current percent. The strip then revalidates and repaints.
     * The model is not edited.
     */
    public void sync() {
        int page = pane.page();
        boolean layoutPages = page >= 10 && page <= 13;
        boolean closer = page >= 1 && page <= 8;
        for (String name : LAYOUTS) {
            JButton button = buttons.get(name);
            button.setVisible(layoutPages);
        }
        for (String name : ACTS) {
            JButton button = buttons.get(name);
            button.setVisible(closer || layoutPages);
        }
        bridge.setVisible(layoutPages && closer);
        String filter = pane.filter();
        paintIdle("WHOLE", "WHOLE".equals(filter));
        paintIdle("REICHENBACH", "REICHENBACH".equals(filter));
        paintIdle("MODEL", false);
        paintIdle("LOAD", false);
        paintIdle("STOP", false);
        paintIdle("PALETTE", false);
        paintIdle("EVERYTHING", false);
        paintIdle("LAYERED", pane.layoutMarked("LAYERED"));
        paintIdle("FORCE", pane.layoutMarked("FORCE"));
        paintIdle("RADIAL", pane.layoutMarked("RADIAL"));
        paint(buttons.get("RESET LAYOUT"), "RESET LAYOUT", RED_FILL, BUTTON_INK, RED_EDGE);
        for (String name : ACTS) {
            paintAct(name);
        }
        zoom.showPercent();
        revalidate();
        repaint();
    }

    /**
     * The method places the parent fold around both graph bars.
     * An open bar shows v, sets the fold tooltip, hides the folded line, shows the open body, and puts the mark at the left of BB1.
     * A folded bar shows ^, sets the show tooltip, hides the open body, shows the folded line, and puts the mark on the west of that line.
     * The mark is removed from its previous parent first. BB2 keeps the open or hidden state it already had.
     * The user pull-down stays with BB2. The strip then revalidates and repaints. The choice is not saved.
     */
    private void seatParent() {
        if (barsOpen) {
            parentMark.setText("v");
            parentMark.setToolTipText(
                    "Fold the graph bar. BB1 and BB2 leave the window."
                            + " The folded line keeps the unfold mark."
                            + " The choice is not saved.");
        } else {
            parentMark.setText("^");
            parentMark.setToolTipText(
                    "Show the graph bar. The fold mark sits at the left of BB1."
                            + " BB2 stays on its own mark."
                            + " The choice is not saved.");
        }
        Container parent = parentMark.getParent();
        if (parent != null) {
            parent.remove(parentMark);
        }
        if (barsOpen) {
            foldLine.setVisible(false);
            openBody.setVisible(true);
            bb1.add(parentMark, 0);
        } else {
            openBody.setVisible(false);
            foldLine.setVisible(true);
            foldLine.add(parentMark, BorderLayout.WEST);
        }
        seatUser();
        revalidate();
        repaint();
    }

    /**
     * The method shows or hides BB2 under BB1.
     * An open bar shows ^ and the hide tooltip. A closed bar shows v and the show tooltip.
     * BB2's visible flag becomes the tools flag. The parent fold is not changed.
     * The user pull-down shows while BB2 is on screen and the graph bar is open.
     * The strip then revalidates and repaints. The choice is not saved.
     */
    private void seatTools() {
        if (toolsOpen) {
            toolsMark.setText("^");
            toolsMark.setToolTipText(
                    "Hide the second graph bar."
                            + " RESET LAYOUT, Zoom, PIN, SPLIT, MERGE, REJECT,"
                            + " PROMOTE, and DEMOTE fold away."
                            + " The choice is not saved.");
        } else {
            toolsMark.setText("v");
            toolsMark.setToolTipText(
                    "Show the second graph bar."
                            + " RESET LAYOUT, Zoom, PIN, SPLIT, MERGE, REJECT,"
                            + " PROMOTE, and DEMOTE sit under this row."
                            + " The bar starts hidden. The choice is not saved.");
        }
        bb2.setVisible(toolsOpen);
        seatUser();
        revalidate();
        repaint();
    }

    /**
     * The method shows the user pull-down while BB2 is on screen.
     * A folded BB2 hides the pull-down.
     * A folded graph bar hides the pull-down.
     */
    private void seatUser() {
        userSeat.setVisible(barsOpen && toolsOpen);
    }

    /**
     * The method builds one left-to-right button row.
     * The layout gap is the button gap on both axes. The row is named, and it is not opaque.
     * No button is added here.
     *
     * @param name The name is the component name.
     * @return The return value is that row.
     */
    private JPanel row(String name) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, BUTTON_GAP, BUTTON_GAP));
        row.setName(name);
        row.setOpaque(false);
        return row;
    }

    /**
     * The method builds one vertical divider mark.
     * The preferred size is 8 by 18. The paint is a gray rectangle two pixels wide at x 3.
     * The component is named and its tooltip says the mark separates the graph controls.
     * No button is moved.
     *
     * @param name The name is the component name.
     * @return The return value is that mark.
     */
    private JComponent rail(String name) {
        JComponent rail = new JComponent() {
            /**
             * The method returns the rail's preferred size.
             * The width is 8 and the height is 18. The parent is not measured.
             *
             * @return The return value is that size.
             */
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(8, 18);
            }

            /**
             * The method paints the rail as a two-pixel vertical mark.
             * The mark is gray and starts at x 3. The buttons are not painted here.
             *
             * @param graphics The graphics Swing passed for the rail.
             */
            @Override
            protected void paintComponent(Graphics graphics) {
                graphics.setColor(new Color(0x8A8A8A));
                graphics.fillRect(3, 0, 2, getHeight());
            }
        };
        rail.setName(name);
        rail.setToolTipText("Divider. The mark separates the graph controls.");
        return rail;
    }

    /**
     * The method builds one fold mark.
     * The label starts as v. The button is named and receives the purple round face.
     * No listener is added here.
     *
     * @param name The name is the component name.
     * @return The return value is that mark.
     */
    private JButton mark(String name) {
        JButton button = new JButton("v");
        button.setName(name);
        seatFace(button, PURPLE_FILL, BUTTON_INK, PURPLE_EDGE);
        return button;
    }

    /**
     * The method paints one act button.
     * PIN and REJECT look at the picked intents that the model still holds.
     * When every such intent is already pinned, or already rejected, the button uses the deep red fill.
     * An empty pick, or a pick that is not all on, uses the ordinary red fill.
     * SPLIT, MERGE, PROMOTE, and DEMOTE use the ordinary red fill. The model is not edited.
     *
     * @param name The name is the act button.
     */
    private void paintAct(String name) {
        JButton button = buttons.get(name);
        boolean deep = false;
        if ("PIN".equals(name) || "REJECT".equals(name)) {
            boolean any = false;
            boolean all = true;
            for (String id : pane.pickedIds()) {
                if (!pane.model().hasIntent(id)) {
                    continue;
                }
                any = true;
                boolean on = "PIN".equals(name)
                        ? pane.model().pinned(id)
                        : pane.model().rejected(id);
                if (!on) {
                    all = false;
                }
            }
            deep = any && all;
        }
        if (deep) {
            paint(button, name, RED_DEEP, BUTTON_INK, RED_EDGE);
            return;
        }
        paint(button, name, RED_FILL, BUTTON_INK, RED_EDGE);
    }

    /**
     * The method paints one filter or layout button.
     * A selected button uses the selected fill and the red edge.
     * Any other button uses the purple fill and the purple edge.
     * The word color stays the button ink. The model is not edited.
     *
     * @param name The name is the button label.
     * @param selected The selected flag chooses the selected fill.
     */
    private void paintIdle(String name, boolean selected) {
        JButton button = buttons.get(name);
        if (selected) {
            paint(button, name, SELECTED_FILL, BUTTON_INK, RED_EDGE);
            return;
        }
        paint(button, name, PURPLE_FILL, BUTTON_INK, PURPLE_EDGE);
    }

    /**
     * The method stores one button's colors.
     * The fill is kept under the name. The background, the foreground, and the edge property are set.
     * The border is the text pad above and below and the side pad on each side.
     * The button is not rebuilt and the model is not edited.
     *
     * @param button The button receives the colors.
     * @param name The name is the fill key.
     * @param fill The fill is the button ground.
     * @param ink The ink is the word color.
     * @param edge The edge is the one-pixel stroke.
     */
    private void paint(JButton button, String name, Color fill, Color ink, Color edge) {
        fills.put(name, fill);
        button.setBackground(fill);
        button.setForeground(ink);
        button.putClientProperty("aetheris.graph.edge", edge);
        button.setBorder(new EmptyBorder(TEXT_PAD, SIDE_PAD, TEXT_PAD, SIDE_PAD));
    }

    /**
     * The method seats the round face on one graph button.
     * The client property {@code aetheris.graph} is set, so the plate face stays off this button.
     * The round face is installed. The button is not opaque, does not fill its content area, and does not paint a focus ring.
     * Rollover is on. The margin is zero. The font is plain sans serif at 20.
     * The background, the foreground, and the edge property are set.
     * The corner arc is {@link #CORNER}.
     * The empty border keeps {@link #TEXT_PAD} above the text and below the text, and the side pad on each side.
     * The model is not edited.
     *
     * @param button The button is the control that wears the face.
     * @param fill The fill is the button ground.
     * @param ink The ink is the word color.
     * @param edge The edge is the one-pixel stroke.
     */
    private static void seatFace(JButton button, Color fill, Color ink, Color edge) {
        button.putClientProperty("aetheris.graph", Boolean.TRUE);
        button.setUI(new RoundFace());
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        button.setBackground(fill);
        button.setForeground(ink);
        button.putClientProperty("aetheris.graph.edge", edge);
        button.setBorder(new EmptyBorder(TEXT_PAD, SIDE_PAD, TEXT_PAD, SIDE_PAD));
    }

    /**
     * The method adds one named button to a row.
     * A button on BB1 receives the purple face. A button on any other row receives the red face.
     * The fill is stored under the name. The tooltip is set.
     * A press sends that name through {@link #press(String)}. The button is mapped and added to the row.
     * The model is not edited.
     *
     * @param name The name is the button label.
     * @param tip The tip is the hover text.
     * @param row The row receives the button.
     */
    private void button(final String name, String tip, JPanel row) {
        JButton button = new JButton(name);
        if (row == bb1) {
            seatFace(button, PURPLE_FILL, BUTTON_INK, PURPLE_EDGE);
            fills.put(name, PURPLE_FILL);
        } else {
            seatFace(button, RED_FILL, BUTTON_INK, RED_EDGE);
            fills.put(name, RED_FILL);
        }
        button.setToolTipText(tip);
        button.addActionListener(new ActionListener() {
            /**
             * The method sends this button's name to the pane.
             * {@link #press(String)} is called with the name captured for this button.
             * The strip does not branch on the name.
             *
             * @param event The event is the button press.
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                press(name);
            }
        });
        buttons.put(name, button);
        row.add(button);
    }

    /**
     * The zoom unit sits on BB2.
     * Minus is on the left, the percent is in the middle, and plus is on the right.
     * Plus and minus step the scale by 25 at once.
     * A typed percent waits 800 milliseconds, and then the field shows the scale that was seated.
     * The scale stays 25 through 400.
     * The percent is not stored.
     */
    private static final class ZoomDial extends JPanel {

        private final GraphPane pane;
        private final JLabel label;
        private final JButton minusButton;
        private final JButton plusButton;
        private final JTextField field;
        private final Timer timer;
        private boolean suppress;

        /**
         * The constructor builds the zoom unit on one pane.
         * The label, the minus button, the field, and the plus button are created in that order.
         * The field starts as the picture's current percent. A one-shot timer of 800 milliseconds applies a typed percent.
         * Minus steps by -25. Plus steps by 25. An edit of the field schedules that timer.
         * The percent is not stored. The model is not edited.
         *
         * @param pane The pane owns the picture whose zoom changes.
         */
        private ZoomDial(GraphPane pane) {
            super(new FlowLayout(FlowLayout.LEFT, 4, 0));
            this.pane = pane;
            setName("graph-zoom");
            setOpaque(false);
            label = new JLabel("Zoom");
            label.setName("graph-zoom-label");
            label.setOpaque(false);
            label.setForeground(new Color(0xFFF8E8));
            label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
            label.setToolTipText("Zoom. The percent is not stored.");
            minusButton = stepButton("graph-zoom-minus", "-");
            minusButton.setToolTipText("Zoom out. Make the nodes smaller.");
            plusButton = stepButton("graph-zoom-plus", "+");
            plusButton.setToolTipText("Zoom in. Make the nodes larger.");
            field = new JTextField(Integer.toString(pane.picture().zoomPercent()), 4);
            field.setName("graph-zoom-field");
            field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
            field.setToolTipText("Zoom percent. Type a percent. The scale stays 25 through 400.");
            timer = new Timer(800, new ActionListener() {
                /**
                 * The method applies the typed percent when the timer fires.
                 * {@link #applyTyped()} runs. The timer does not repeat.
                 *
                 * @param event The event is the timer fire.
                 */
                @Override
                public void actionPerformed(ActionEvent event) {
                    applyTyped();
                }
            });
            timer.setRepeats(false);
            minusButton.addActionListener(new ActionListener() {
                /**
                 * The method zooms out by 25.
                 * {@link #step(int)} is called with -25. The percent is not stored.
                 *
                 * @param event The event is the minus press.
                 */
                @Override
                public void actionPerformed(ActionEvent event) {
                    step(-25);
                }
            });
            plusButton.addActionListener(new ActionListener() {
                /**
                 * The method zooms in by 25.
                 * {@link #step(int)} is called with 25. The percent is not stored.
                 *
                 * @param event The event is the plus press.
                 */
                @Override
                public void actionPerformed(ActionEvent event) {
                    step(25);
                }
            });
            field.getDocument().addDocumentListener(new DocumentListener() {
                /**
                 * The method schedules the typed percent after an insert.
                 * {@link #schedule()} restarts the timer unless a show is writing the field.
                 *
                 * @param event The event is the insert.
                 */
                @Override
                public void insertUpdate(DocumentEvent event) {
                    schedule();
                }

                /**
                 * The method schedules the typed percent after a delete.
                 * {@link #schedule()} restarts the timer unless a show is writing the field.
                 *
                 * @param event The event is the delete.
                 */
                @Override
                public void removeUpdate(DocumentEvent event) {
                    schedule();
                }

                /**
                 * The method schedules the typed percent after an attribute change.
                 * {@link #schedule()} restarts the timer unless a show is writing the field.
                 *
                 * @param event The event is the attribute change.
                 */
                @Override
                public void changedUpdate(DocumentEvent event) {
                    schedule();
                }
            });
            add(label);
            add(minusButton);
            add(field);
            add(plusButton);
        }

        /**
         * The method seats one font on the zoom label, both step buttons, and the field.
         * The percent is not changed and the timer is not touched.
         *
         * @param font The font is the seated face.
         */
        private void seatFont(Font font) {
            label.setFont(font);
            minusButton.setFont(font);
            field.setFont(font);
            plusButton.setFont(font);
        }

        /**
         * The method applies the field without waiting for the timer.
         * The timer is stopped, then the typed text is applied.
         * The percent is not stored.
         */
        private void finishTyped() {
            timer.stop();
            applyTyped();
        }

        /**
         * The method steps the zoom by one delta.
         * The timer is stopped. The picture seats the current percent plus the delta.
         * The strip syncs, which writes the field back. The percent is not stored.
         *
         * @param delta The delta is the percent step, negative to zoom out.
         */
        private void step(int delta) {
            timer.stop();
            pane.picture().seatZoom(pane.picture().zoomPercent() + delta);
            pane.strip().sync();
        }

        /**
         * The method restarts the type timer.
         * A show that is writing the field returns and does not restart the timer.
         * Any other edit restarts the 800 millisecond wait. The picture is not changed yet.
         */
        private void schedule() {
            if (suppress) {
                return;
            }
            timer.restart();
        }

        /**
         * The method seats a typed percent.
         * The timer is stopped. A null field is read as empty, then the text is trimmed.
         * An empty field restores the current percent and returns. The picture is not changed in that case.
         * A text that is not an integer restores the current percent and returns.
         * Any other text is parsed and seated on the picture, then the strip syncs.
         * The percent is not stored.
         */
        private void applyTyped() {
            timer.stop();
            String text = field.getText();
            if (text == null) {
                text = "";
            }
            text = text.trim();
            if (text.length() == 0) {
                showPercent();
                return;
            }
            try {
                pane.picture().seatZoom(Integer.parseInt(text));
            } catch (NumberFormatException ex) {
                showPercent();
                return;
            }
            pane.strip().sync();
        }

        /**
         * The method writes the picture's percent into the field.
         * When the field already shows that text, it returns and the suppress flag stays clear.
         * Otherwise the suppress flag blocks the document listener, the text is set, and the flag is cleared.
         * The picture is not changed.
         */
        private void showPercent() {
            String text = Integer.toString(pane.picture().zoomPercent());
            if (text.equals(field.getText())) {
                return;
            }
            suppress = true;
            field.setText(text);
            suppress = false;
        }

        /**
         * The method builds one zoom step button.
         * The button is named and receives the red round face. No listener is added here.
         *
         * @param name The name is the component name.
         * @param text The text is the button label.
         * @return The return value is that button.
         */
        private JButton stepButton(String name, String text) {
            JButton button = new JButton(text);
            button.setName(name);
            seatFace(button, RED_FILL, BUTTON_INK, RED_EDGE);
            return button;
        }
    }

    /**
     * The face paints a graph button with a round corner.
     * The corner arc is twelve pixels.
     * The fill is the button background.
     * The stroke is the stored edge color.
     * The word is painted after the fill.
     */
    private static final class RoundFace extends BasicButtonUI {

        /**
         * The method keeps the stock defaults and clears the pressed-text shift.
         *
         * @param b The button receiving the defaults.
         */
        @Override
        protected void installDefaults(AbstractButton b) {
            super.installDefaults(b);
            defaultTextShiftOffset = 0;
        }

        /**
         * The method paints the round fill and the edge, then the word.
         * Antialiasing is on.
         * A missing background skips the fill.
         * A missing edge skips the stroke.
         * The graphics copy is disposed before the word is painted.
         *
         * @param g The graphics Swing passed for this button.
         * @param c The button.
         */
        @Override
        public void update(Graphics g, JComponent c) {
            AbstractButton button = (AbstractButton) c;
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = c.getWidth();
                int h = c.getHeight();
                RoundRectangle2D box = new RoundRectangle2D.Double(
                        0.5, 0.5, Math.max(0, w - 1), Math.max(0, h - 1), CORNER, CORNER);
                if (button.getBackground() != null) {
                    g2.setColor(button.getBackground());
                    g2.fill(box);
                }
                Object edge = button.getClientProperty("aetheris.graph.edge");
                if (edge instanceof Color) {
                    g2.setColor((Color) edge);
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(box);
                }
            } finally {
                g2.dispose();
            }
            paint(g, c);
        }
    }

    /**
     * The switch chooses the light ask or the deep ask.
     * The track is 36 by 22.
     * On sits the green knob on the right. Off sits the red knob on the left.
     * A disabled knob is grey.
     */
    private final class FastSwitch extends JComponent {

        private boolean on;

        /**
         * The constructor builds the fast switch.
         * The name, the hand cursor, and the tooltip are set. The component is not opaque.
         * A click asks the pane to flip the fast flag when the switch is enabled.
         * The on flag starts false. The model is not edited.
         */
        private FastSwitch() {
            setName("graph-fast-switch");
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setOpaque(false);
            setToolTipText("Fast sends the fast preamble. Deep sends the deep preamble.");
            addMouseListener(new MouseAdapter() {
                /**
                 * The method flips the fast flag on a click.
                 * A disabled switch returns and the pane is not asked.
                 * An enabled switch asks the pane to seat the opposite of the current flag.
                 * This method does not paint the knob itself.
                 *
                 * @param event The event is the click.
                 */
                @Override
                public void mouseClicked(MouseEvent event) {
                    if (!isEnabled()) {
                        return;
                    }
                    pane.seatFast(!on);
                }
            });
        }

        /**
         * The method enables or disables the switch.
         * The superclass flag is set. An enabled switch uses the hand cursor. A disabled switch uses the default cursor.
         * The switch repaints. The on flag is not changed.
         *
         * @param enabled The enabled flag is true when a click may flip the switch.
         */
        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            int cursor = enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR;
            setCursor(Cursor.getPredefinedCursor(cursor));
            repaint();
        }

        /**
         * The method stores the on flag and repaints.
         * The pane is not asked. A true flag is the fast side. A false flag is the deep side.
         *
         * @param value The value is true when the knob sits on the right.
         */
        private void setOn(boolean value) {
            on = value;
            repaint();
        }

        /**
         * The method returns the switch size.
         * The width is 36 and the height is 22. The parent is not measured.
         *
         * @return The return value is that size.
         */
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(36, 22);
        }

        /**
         * The method returns the switch minimum size.
         * It returns the preferred size. No second measurement is made.
         *
         * @return The return value is that size.
         */
        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        /**
         * The method returns the switch maximum size.
         * It returns the preferred size, so the switch does not grow.
         *
         * @return The return value is that size.
         */
        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        /**
         * The method paints the track and the knob.
         * A copy of the graphics is taken and antialiasing is turned on.
         * A width or height below 4 returns before any fill, and the copy is still disposed.
         * A translucent white round track is filled, inset from the top and shortened by 4.
         * The knob diameter is the height minus 6. On sits it at the right. Off sits it at the left.
         * A disabled knob is grey. An enabled on knob is green. An enabled off knob is red.
         * The oval is filled and the graphics copy is disposed. The on flag is not changed.
         *
         * @param g The graphics Swing passed for this switch.
         */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                if (w < 4 || h < 4) {
                    return;
                }
                g2.setColor(new Color(255, 255, 255, 70));
                g2.fillRoundRect(0, 2, w - 1, h - 4, h, h);
                int d = h - 6;
                int x = on ? w - d - 2 : 2;
                Color knob;
                if (!isEnabled()) {
                    knob = new Color(0x9E, 0x9E, 0x9E);
                } else if (on) {
                    knob = new Color(0x00, 0xFF, 0x66);
                } else {
                    knob = new Color(0xE5, 0x39, 0x35);
                }
                g2.setColor(knob);
                g2.fillOval(x, 3, d, d);
            } finally {
                g2.dispose();
            }
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphStrip.java 122026
 ****************************************************************************************/

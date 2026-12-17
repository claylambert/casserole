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

package org.aetheris.swing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.aetheris.lcarsgraph.GraphPane;

/**
 * The palette chooser. Each worn slot is a bar. The chooser edits the selected bar.
 * A slot that no intent wears is absent.
 * Nodes that wear the old color take the new color.
 *
 * @author clayl (2026-12-13)
 */
// @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
public final class GraphPaletteDialog extends JDialog {

    private static final int BAR = 28;
    private final GraphPane pane;
    private final JColorChooser chooser;
    private final List<JPanel> bars = new ArrayList<JPanel>();
    private final List<JLabel> labels = new ArrayList<JLabel>();
    private final List<Integer> shown = new ArrayList<Integer>();
    private int selected;
    private boolean painting;

    /**
     * The method opens the modal and waits until it closes.
     *
     * @param owner The owner is the shell window. A null owner still opens the modal.
     * @param pane The pane is the graph whose slots change.
     */
    public static void open(Window owner, GraphPane pane) {
        if (pane == null) {
            return;
        }
        GraphPaletteDialog dialog = new GraphPaletteDialog(owner, pane);
        dialog.setVisible(true);
        dialog.dispose();
    }

    /**
     * The method builds the modal and leaves it hidden.
     * A test counts the worn bars. The test does not show the modal.
     *
     * @param owner The owner is the shell window.
     * @param pane The pane is the graph whose slots change.
     */
    public GraphPaletteDialog(Window owner, GraphPane pane) {
        super(owner, "Palette", ModalityType.APPLICATION_MODAL);
        this.pane = pane;
        setName("graph-palette");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        // @aa-sdd L40 aetheris-plan-f-452.001.md FINESSE:f-452
        // The list holds one bar for each slot an intent wears.
        List<Integer> worn = pane.wornPaletteSlots();
        int first = worn.isEmpty() ? 0 : worn.get(0).intValue();
        chooser = new JColorChooser(decode(pane.paletteInk(first)));
        chooser.setName("graph-palette-chooser");
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setBackground(new Color(0x121212));
        for (int i = 0; i < worn.size(); i++) {
            column.add(bar(worn.get(i).intValue()));
        }
        JScrollPane scroll = new JScrollPane(column);
        scroll.setName("graph-palette-bars");
        scroll.setPreferredSize(new Dimension(220, 440));
        scroll.getVerticalScrollBar().setUnitIncrement(BAR);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        chooser.getSelectionModel().addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent event) {
                applyChooser();
            }
        });
        JButton close = new JButton("Close");
        close.setName("graph-palette-close");
        close.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                setVisible(false);
            }
        });
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(close);
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(scroll, BorderLayout.WEST);
        root.add(chooser, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        pack();
        seatBeside(owner);
        if (!worn.isEmpty()) {
            selected = first;
            paintBar(first);
        }
    }

    /**
     * The method parks the palette on the right of the owner.
     * The center of the canvas stays in sight.
     * A missing owner uses the platform place.
     *
     * @param owner The owner is the shell window.
     */
    // @aa-sdd L40 aetheris-plan-f-449.001.md FINESSE:f-449
    private void seatBeside(Window owner) {
        if (owner == null) {
            setLocationRelativeTo(null);
            return;
        }
        Rectangle bounds = owner.getBounds();
        int x = bounds.x + bounds.width - getWidth() - 12;
        int y = bounds.y + 24;
        if (x < bounds.x + 12) {
            x = bounds.x + 12;
        }
        setLocation(x, y);
    }

    /**
     * The method reports how many bars the list holds.
     *
     * @return The return value is the palette span.
     */
    public int barCount() {
        return bars.size();
    }

    /**
     * The method returns one worn bar.
     * A slot that is absent returns null.
     *
     * @param index The index is the slot.
     * @return The return value is that bar, or null.
     */
    public JComponent barAt(int index) {
        int row = rowOf(index);
        if (row < 0) {
            return null;
        }
        return bars.get(row);
    }

    /**
     * The method returns the line painted on one worn bar.
     * A slot that is absent returns an empty line.
     *
     * @param index The index is the slot.
     * @return The return value is the index and the hex color.
     */
    public String barText(int index) {
        int row = rowOf(index);
        if (row < 0) {
            return "";
        }
        return labels.get(row).getText();
    }

    /**
     * The method returns the chooser.
     * A test writes a color through it. The modal stays hidden.
     *
     * @return The return value is that chooser.
     */
    public JColorChooser chooser() {
        return chooser;
    }

    /**
     * The method selects one worn bar and shows that color on the chooser.
     * The selection does not write the color again.
     * A slot that is absent leaves the selection and leaves the view.
     *
     * @param index The index is the slot.
     */
    public void select(int index) {
        if (rowOf(index) < 0) {
            return;
        }
        selected = index;
        painting = true;
        chooser.setColor(decode(pane.paletteInk(selected)));
        painting = false;
        for (int i = 0; i < shown.size(); i++) {
            paintBar(shown.get(i).intValue());
        }
        // @aa-sdd L40 aetheris-plan-f-445.001.md FINESSE:f-445
        // @aa-sdd L40 aetheris-plan-f-450.001.md FINESSE:f-450
        // @aa-sdd L40 aetheris-plan-f-451.001.md FINESSE:f-451
        // @aa-sdd L40 aetheris-plan-f-452.001.md FINESSE:f-452
        pane.focusPalette(selected, this);
    }

    private int rowOf(int slot) {
        for (int i = 0; i < shown.size(); i++) {
            if (shown.get(i).intValue() == slot) {
                return i;
            }
        }
        return -1;
    }

    private JPanel bar(final int index) {
        JPanel row = new JPanel(new BorderLayout());
        row.setName("graph-palette-bar-" + index);
        row.setPreferredSize(new Dimension(200, BAR));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, BAR));
        row.setMinimumSize(new Dimension(80, BAR));
        row.setOpaque(true);
        JLabel label = new JLabel();
        label.setName("graph-palette-label-" + index);
        label.setOpaque(false);
        label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        row.add(label, BorderLayout.CENTER);
        MouseAdapter press = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                select(index);
            }
        };
        // The label fills the bar. A press on the color must reach the row.
        // @aa-sdd L40 aetheris-plan-f-449.001.md FINESSE:f-449
        row.addMouseListener(press);
        label.addMouseListener(press);
        bars.add(row);
        labels.add(label);
        shown.add(Integer.valueOf(index));
        paintBar(index);
        return row;
    }

    private void applyChooser() {
        if (painting || bars.isEmpty()) {
            return;
        }
        String hex = hexOf(chooser.getColor());
        String held = pane.paletteInk(selected);
        if (hex.equalsIgnoreCase(held)) {
            return;
        }
        pane.recolorPalette(selected, hex);
        paintBar(selected);
    }

    private void paintBar(int index) {
        int rowAt = rowOf(index);
        if (rowAt < 0) {
            return;
        }
        String hex = pane.paletteInk(index);
        Color color = decode(hex);
        JPanel row = bars.get(rowAt);
        row.setBackground(color);
        JLabel label = labels.get(rowAt);
        label.setText(index + "  " + hex);
        int luma = (color.getRed() * 299 + color.getGreen() * 587 + color.getBlue() * 114) / 1000;
        label.setForeground(luma > 150 ? Color.BLACK : Color.WHITE);
        if (index == selected) {
            row.setBorder(BorderFactory.createLineBorder(new Color(0xFF6600), 2));
        } else {
            row.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        }
    }

    private static Color decode(String hex) {
        return new Color(Integer.parseInt(hex.substring(1), 16));
    }

    private static String hexOf(Color color) {
        return String.format(Locale.ROOT, "#%02X%02X%02X",
                Integer.valueOf(color.getRed()),
                Integer.valueOf(color.getGreen()),
                Integer.valueOf(color.getBlue()));
    }
}

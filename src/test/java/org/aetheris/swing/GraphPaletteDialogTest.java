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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JLabel;

import org.aetheris.lcarsgraph.GraphModel;
import org.aetheris.lcarsgraph.GraphPane;
import org.aetheris.lcarsgraph.GraphPicture;
import org.junit.jupiter.api.Test;

/**
 * The class checks {@link GraphPaletteDialog} bars, selection, and placement beside a shell.
 * The palette modal lists each worn slot as a bar and edits the selected bar.
 * The modal stays hidden. The window stayed closed.
 */
class GraphPaletteDialogTest {

    /**
     * The method builds a model with intents {@code house} and {@code bird}, paints {@code bird} as {@code #ABCDEF}, and inks {@code house} so it wears the first palette slot.
     * The method builds a {@link GraphPaletteDialog} on a null owner.
     * The dialog is not visible. The title is {@code Palette}. The bar count is {@code 1}. A missing bar index returns null.
     * The first bar and its parent prefer height {@code 28}. The bar text contains {@code #6B93FF}.
     * The method sets the chooser to red {@code 0x11}, green {@code 0x22}, and blue {@code 0x33}.
     * {@code house} and palette ink {@code 0} become {@code #112233}. {@code bird} stays {@code #ABCDEF}. The bar text contains {@code #112233}.
     * Selecting bar {@code 1} leaves the chooser on {@code #112233} and leaves both model colors and palette ink {@code 0} unchanged.
     * Palette ink {@code 1} is the picture hex for slot {@code 1}.
     * The method disposes the dialog.
     * The method does not show the dialog and does not open a frame.
     *
     * @return The method returns nothing.
     */
    @Test
    void thePaletteDialogListsEveryBar() {
        GraphModel model = new GraphModel("palette-dialog");
        model.addIntent("house");
        model.addIntent("bird");
        model.setColor("bird", "#ABCDEF");
        GraphPane pane = new GraphPane(model);
        pane.picture().ink("house");
        assertEquals(GraphPicture.paletteHex(0, pane.paletteSpan()), model.color("house"));
        GraphPaletteDialog dialog = new GraphPaletteDialog(null, pane);
        try {
            assertFalse(dialog.isVisible());
            assertEquals("Palette", dialog.getTitle());
            assertEquals(1, dialog.barCount());
            assertEquals(null, dialog.barAt(1));
            assertEquals(28, dialog.barAt(0).getPreferredSize().height);
            assertTrue(dialog.barText(0).contains("#6B93FF"));
            assertEquals(28, dialog.barAt(0).getParent().getPreferredSize().height);
            dialog.chooser().setColor(new Color(0x11, 0x22, 0x33));
            assertEquals("#112233", model.color("house"));
            assertEquals("#ABCDEF", model.color("bird"));
            assertEquals("#112233", pane.paletteInk(0));
            assertTrue(dialog.barText(0).contains("#112233"));
            dialog.select(1);
            Color shown = dialog.chooser().getColor();
            String hex = String.format("#%02X%02X%02X",
                    Integer.valueOf(shown.getRed()),
                    Integer.valueOf(shown.getGreen()),
                    Integer.valueOf(shown.getBlue()));
            assertEquals("#112233", hex);
            assertEquals("#112233", model.color("house"));
            assertEquals("#112233", pane.paletteInk(0));
            assertEquals(GraphPicture.paletteHex(1, pane.paletteSpan()), pane.paletteInk(1));
        } finally {
            dialog.dispose();
        }
    }

    /**
     * The method builds intents {@code kettle} and {@code harbor} in {@code #6B93FF} and {@code #6b93ff}, and {@code lamp} in {@code #ABCDEF}.
     * The method builds a hidden {@link GraphPaletteDialog}.
     * A color bar selects every intent that wears that color.
     * The bar count is {@code 1}. Bar index {@code 2} is absent.
     * Selecting bar {@code 0} picks {@code kettle} and {@code harbor}, leaves {@code lamp} unpicked, and selects {@code harbor}.
     * Selecting bar {@code 2} leaves that pick unchanged.
     * A slot that no intent wears is absent.
     * The method presses mouse button 1 on the bar face at {@code (8, 8)}.
     * The electric blue stroke is the node-click stroke.
     * The same two intents stay picked and {@code lamp} stays out.
     * The modal stays hidden.
     * The method disposes the dialog and does not show it.
     *
     * @return The method returns nothing.
     */
    @Test
    void aColorBarSelectsTheNodesThatWearIt() {
        GraphModel model = new GraphModel("palette-focus");
        model.addIntent("kettle");
        model.addIntent("harbor");
        model.addIntent("lamp");
        model.setColor("kettle", "#6B93FF");
        model.setColor("harbor", "#6b93ff");
        model.setColor("lamp", "#ABCDEF");
        GraphPane pane = new GraphPane(model);
        GraphPaletteDialog dialog = new GraphPaletteDialog(null, pane);
        try {
            assertFalse(dialog.isVisible());
            assertEquals(1, dialog.barCount());
            assertEquals(null, dialog.barAt(2));
            dialog.select(0);
            assertTrue(pane.picked("kettle"));
            assertTrue(pane.picked("harbor"));
            assertFalse(pane.picked("lamp"));
            assertEquals("harbor", pane.selected());
            assertEquals(List.of("kettle", "harbor"), pane.pickedIds());
            dialog.select(2);
            assertEquals("harbor", pane.selected());
            assertEquals(List.of("kettle", "harbor"), pane.pickedIds());
            assertFalse(pane.picked("lamp"));
            JLabel face = faceOf(dialog.barAt(0));
            face.dispatchEvent(new MouseEvent(face, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
                    0, 8, 8, 1, false, MouseEvent.BUTTON1));
            assertTrue(pane.picked("kettle"));
            assertTrue(pane.picked("harbor"));
            assertFalse(pane.picked("lamp"));
            assertEquals("harbor", pane.selected());
        } finally {
            dialog.dispose();
        }
    }

    /**
     * The method builds a pane for intent {@code house} and an owner frame at {@code (-2400, -2400)} sized {@code 2000} by {@code 1000}.
     * The method builds a {@link GraphPaletteDialog} on that owner.
     * The palette parks on the right of the shell.
     * The dialog x is the owner x plus the owner width, minus the dialog width, minus {@code 12}.
     * The dialog y is the owner y plus {@code 24}.
     * The center of the canvas stays in sight.
     * The dialog midpoint is to the right of the owner midpoint.
     * The modal stays hidden.
     * The owner stays hidden.
     * The method disposes the dialog and the owner.
     *
     * @return The method returns nothing.
     */
    @Test
    void thePaletteSitsBesideTheCanvas() {
        GraphModel model = new GraphModel("palette-side");
        model.addIntent("house");
        GraphPane pane = new GraphPane(model);
        JFrame owner = new JFrame("palette-side");
        owner.setBounds(-2400, -2400, 2000, 1000);
        GraphPaletteDialog dialog = new GraphPaletteDialog(owner, pane);
        try {
            assertFalse(dialog.isVisible());
            assertFalse(owner.isVisible());
            assertEquals(owner.getX() + owner.getWidth() - dialog.getWidth() - 12, dialog.getX());
            assertEquals(owner.getY() + 24, dialog.getY());
            int dialogMid = dialog.getX() + dialog.getWidth() / 2;
            int ownerMid = owner.getX() + owner.getWidth() / 2;
            assertTrue(dialogMid > ownerMid);
        } finally {
            dialog.dispose();
            owner.dispose();
        }
    }

    /**
     * The method returns the bar when the bar is already a label.
     * Otherwise the method walks the bar's children and returns the first label.
     * A bar with no label throws {@link AssertionError} with the text {@code bar face}.
     * The method does not change the bar.
     *
     * @param bar The bar is the color-bar component.
     * @return The method returns the label that receives the click.
     */
    private static JLabel faceOf(Component bar) {
        if (bar instanceof JLabel) {
            return (JLabel) bar;
        }
        if (bar instanceof java.awt.Container) {
            Component[] kids = ((java.awt.Container) bar).getComponents();
            for (int i = 0; i < kids.length; i++) {
                if (kids[i] instanceof JLabel) {
                    return (JLabel) kids[i];
                }
            }
        }
        throw new AssertionError("bar face");
    }
}
/*****************************************************************************************
 * End of Class: GraphPaletteDialogTest.java 122026
 ****************************************************************************************/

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
 * The palette modal lists each worn slot as a bar and edits the selected bar.
 * The modal stays hidden. The window stayed closed.
 */
class GraphPaletteDialogTest {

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
     * A color bar selects every intent that wears that color.
     * The electric blue stroke is the node-click stroke.
     * A slot that no intent wears is absent.
     * The modal stays hidden.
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
     * The palette parks on the right of the shell.
     * The center of the canvas stays in sight.
     * The modal stays hidden.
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

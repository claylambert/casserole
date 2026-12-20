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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;

import org.casserole.app.ui.ssh.AppleScrollBar;

import org.junit.jupiter.api.Test;

/**
 * A slot keeps its color. Nodes that wear the old color take the new color.
 * A seal of an empty intent reads the slot.
 * The window stayed closed.
 */
class GraphPaletteTest {

    /**
     * House wears slot zero and bird wears #ABCDEF. The palette holds one hundred slots.
     * Slot zero starts as #6B93FF. Slot six is the generated ink for that index.
     * Recoloring slot zero to 112233 paints the slot, house, and the owned map. Bird stays.
     * A short hex and a word that is not hex do not normalize.
     * The test does not open a window.
     */
    @Test
    void aPaletteBarRecolorsTheNodes() {
        GraphModel model = new GraphModel("palette");
        model.addIntent("house");
        model.addIntent("bird");
        model.setColor("house", "#6B93FF");
        model.setColor("bird", "#ABCDEF");
        GraphPalette palette = GraphPalette.open(100);
        assertEquals(100, palette.slotCount());
        assertEquals("#6B93FF", palette.ink(0));
        assertEquals(GraphPicture.paletteHex(6, 100), palette.ink(6));
        Map<String, String> owned = new HashMap<String, String>();
        owned.put("house", "#6B93FF");
        palette.recolor(model, 0, "112233", owned);
        assertEquals("#112233", palette.ink(0));
        assertEquals("#112233", model.color("house"));
        assertEquals("#ABCDEF", model.color("bird"));
        assertEquals("#112233", owned.get("house"));
        assertNull(GraphPalette.normalize("#12"));
        assertNull(GraphPalette.normalize("nothex"));
    }

    /**
     * An empty house reads slot zero. Recoloring that slot to 112233 and inking house stores the color.
     * Bird is then set to #ABCDEF. A second recolor to 445566 updates house and the slot. Bird stays.
     * The palette control runs the open listener once. The model control does not run it again.
     * The test does not open a window.
     */
    @Test
    void aSealReadsTheChangedSlot() {
        GraphModel model = new GraphModel("palette-seal");
        model.addIntent("house");
        model.addIntent("bird");
        GraphPane pane = new GraphPane(model);
        assertEquals(GraphPicture.paletteHex(0, pane.paletteSpan()), pane.paletteInk(0));
        pane.recolorPalette(0, "#112233");
        pane.picture().ink("house");
        assertEquals("#112233", model.color("house"));
        model.setColor("bird", "#ABCDEF");
        pane.recolorPalette(0, "#445566");
        assertEquals("#445566", model.color("house"));
        assertEquals("#ABCDEF", model.color("bird"));
        assertEquals("#445566", pane.paletteInk(0));
        int[] hits = new int[1];
        pane.hearPaletteOpen(new Runnable() {
            @Override
            public void run() {
                hits[0] = hits[0] + 1;
            }
        });
        pane.onControl("PALETTE");
        assertEquals(1, hits[0]);
        pane.onControl("MODEL");
        assertEquals(1, hits[0]);
    }

    /**
     * Ada's palette file is written under a temporary home when slot zero changes to 112233.
     * The file is version one and names that slot. House on the writer takes the color.
     * A second pane for ada reads the slot and leaves a house that still wears #6B93FF.
     * Slot six stays the generated ink.
     * Restoring the generated color for slot zero deletes ada's file. A new pane reads the generated slot.
     * Bob's change of slot six to #AABBCC writes bob's file and does not write ada's file or change ada's slot six.
     * The temporary home is deleted.
     * The test does not open a window.
     */
    @Test
    void aPaletteOverrideStaysWithTheUser() throws Exception {
        File home = Files.createTempDirectory("aetheris-palette-ada").toFile();
        try {
            GraphModel writerModel = new GraphModel("palette-writer");
            writerModel.addIntent("house");
            writerModel.setColor("house", "#6B93FF");
            GraphPane writer = new GraphPane(writerModel);
            writer.picture().paletteSpan(100);
            writer.bindPaletteUser(home, "ada");
            writer.recolorPalette(0, "#112233");
            assertEquals("#112233", writerModel.color("house"));
            assertEquals("#112233", writer.paletteInk(0));
            File ada = new File(home, "aetheris-palette-ada.yaml");
            String text = Files.readString(ada.toPath(), StandardCharsets.UTF_8);
            assertEquals("version: 1\nslots:\n  0: \"#112233\"\n", text);

            GraphModel readerModel = new GraphModel("palette-reader");
            readerModel.addIntent("house");
            readerModel.setColor("house", "#6B93FF");
            GraphPane reader = new GraphPane(readerModel);
            reader.picture().paletteSpan(100);
            reader.bindPaletteUser(home, "ada");
            assertEquals("#112233", reader.paletteInk(0));
            assertEquals(GraphPicture.paletteHex(6, 100), reader.paletteInk(6));
            assertEquals("#6B93FF", readerModel.color("house"));

            writer.recolorPalette(0, GraphPicture.paletteHex(0, 100));
            assertFalse(ada.isFile());
            GraphPane restored = new GraphPane(new GraphModel("palette-restored"));
            restored.picture().paletteSpan(100);
            restored.bindPaletteUser(home, "ada");
            assertEquals(GraphPicture.paletteHex(0, 100), restored.paletteInk(0));

            GraphPane bob = new GraphPane(new GraphModel("palette-bob"));
            bob.picture().paletteSpan(100);
            bob.bindPaletteUser(home, "bob");
            bob.recolorPalette(6, "#AABBCC");
            GraphPane adaAgain = new GraphPane(new GraphModel("palette-ada-again"));
            adaAgain.picture().paletteSpan(100);
            adaAgain.bindPaletteUser(home, "ada");
            assertEquals(GraphPicture.paletteHex(6, 100), adaAgain.paletteInk(6));
            assertEquals("#AABBCC", bob.paletteInk(6));
            assertTrue(new File(home, "aetheris-palette-bob.yaml").isFile());
            assertFalse(ada.isFile());
        } finally {
            deleteTree(home);
        }
    }

    /**
     * Ada's file is version two and names slot zero as 112233.
     * Binding ada leaves slot zero on the generated ink and leaves house on #6B93FF.
     * A recolor of slot one to #AABBCC is kept in memory.
     * The file still starts with version two.
     * The temporary home is deleted.
     * The test does not open a window.
     */
    @Test
    void aBlockedPaletteFileStaysUnread() throws Exception {
        File home = Files.createTempDirectory("aetheris-palette-block").toFile();
        try {
            File ada = new File(home, "aetheris-palette-ada.yaml");
            Files.writeString(ada.toPath(), "version: 2\nslots:\n  0: \"#112233\"\n", StandardCharsets.UTF_8);
            GraphModel model = new GraphModel("palette-blocked");
            model.addIntent("house");
            model.setColor("house", "#6B93FF");
            GraphPane pane = new GraphPane(model);
            pane.picture().paletteSpan(100);
            pane.bindPaletteUser(home, "ada");
            assertEquals(GraphPicture.paletteHex(0, 100), pane.paletteInk(0));
            assertEquals("#6B93FF", model.color("house"));
            pane.recolorPalette(1, "#AABBCC");
            assertEquals("#AABBCC", pane.paletteInk(1));
            String text = Files.readString(ada.toPath(), StandardCharsets.UTF_8);
            assertTrue(text.startsWith("version: 2\n"));
        } finally {
            deleteTree(home);
        }
    }

    /**
     * A color bar seats the last matching intent at the center of the view.
     * The picture sits off the screen. The Aetheris window stayed closed.
     */
    @Test
    void aColorBarCentersTheNode() throws Exception {
        GraphModel model = new GraphModel("palette-center");
        model.addIntent("kettle");
        model.addIntent("harbor");
        model.addIntent("lamp");
        model.setColor("kettle", "#6B93FF");
        model.setColor("harbor", "#6B93FF");
        model.setColor("lamp", "#ABCDEF");
        final GraphPane pane = new GraphPane(model);
        final JFrame[] held = new JFrame[1];
        final int[] mark = new int[2];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    JFrame frame = new JFrame("palette-center");
                    frame.setLocation(-2400, -2400);
                    frame.getContentPane().add(pane.canvasScroll());
                    frame.setSize(900, 700);
                    frame.setVisible(true);
                    frame.validate();
                    pane.showPage(12);
                    pane.forceLayout().seat("kettle", 40, 40);
                    pane.forceLayout().seat("harbor", 900, 700);
                    pane.forceLayout().seat("lamp", 20, 20);
                    frame.validate();
                    pane.focusPalette(0);
                    JViewport port = pane.canvasScroll().getViewport();
                    int zoom = pane.picture().zoomPercent();
                    int zx = pane.picture().spotX("harbor") * zoom / GraphPicture.ZOOM_BASIS;
                    int zy = pane.picture().spotY("harbor") * zoom / GraphPicture.ZOOM_BASIS;
                    Point view = port.getViewPosition();
                    mark[0] = (zx - view.x) - port.getWidth() / 2;
                    mark[1] = (zy - view.y) - port.getHeight() / 2;
                    held[0] = frame;
                }
            });
            assertEquals("harbor", pane.selected());
            assertTrue(pane.picked("kettle"));
            assertTrue(pane.picked("harbor"));
            assertFalse(pane.picked("lamp"));
            assertTrue(Math.abs(mark[0]) <= 16, "x " + mark[0]);
            assertTrue(Math.abs(mark[1]) <= 16, "y " + mark[1]);
        } finally {
            if (held[0] != null) {
                SwingUtilities.invokeAndWait(new Runnable() {
                    @Override
                    public void run() {
                        held[0].setVisible(false);
                        held[0].dispose();
                    }
                });
            }
        }
    }

    /**
     * A palette window that covers the right of the canvas still centers the node.
     * The window stays where it is.
     * The picture sits off the screen. The Aetheris window stayed closed.
     */
    @Test
    void aPaletteBarCentersAtTheViewportCenter() throws Exception {
        GraphModel model = new GraphModel("palette-open");
        model.addIntent("kettle");
        model.addIntent("harbor");
        model.addIntent("lamp");
        model.setColor("kettle", "#6B93FF");
        model.setColor("harbor", "#6B93FF");
        model.setColor("lamp", "#ABCDEF");
        final GraphPane pane = new GraphPane(model);
        final JFrame[] held = new JFrame[1];
        final JWindow[] cover = new JWindow[1];
        final int[] mark = new int[2];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    JFrame frame = new JFrame("palette-open");
                    frame.setLocation(-2400, -2400);
                    frame.getContentPane().add(pane.canvasScroll());
                    frame.setSize(900, 700);
                    frame.setVisible(true);
                    frame.validate();
                    pane.showPage(12);
                    pane.forceLayout().seat("kettle", 40, 40);
                    pane.forceLayout().seat("harbor", 900, 700);
                    pane.forceLayout().seat("lamp", 20, 20);
                    frame.validate();
                    JViewport port = pane.canvasScroll().getViewport();
                    Point origin = port.getLocationOnScreen();
                    JWindow shade = new JWindow(frame);
                    int coverX = origin.x + port.getWidth() / 2;
                    shade.setBounds(coverX, origin.y, port.getWidth() / 2 + 40, port.getHeight());
                    shade.setVisible(true);
                    pane.focusPalette(0, shade);
                    int zoom = pane.picture().zoomPercent();
                    int zx = pane.picture().spotX("harbor") * zoom / GraphPicture.ZOOM_BASIS;
                    int zy = pane.picture().spotY("harbor") * zoom / GraphPicture.ZOOM_BASIS;
                    Point view = port.getViewPosition();
                    mark[0] = (zx - view.x) - port.getWidth() / 2;
                    mark[1] = (zy - view.y) - port.getHeight() / 2;
                    held[0] = frame;
                    cover[0] = shade;
                }
            });
            assertEquals("harbor", pane.selected());
            assertTrue(Math.abs(mark[0]) <= 16, "x " + mark[0]);
            assertTrue(Math.abs(mark[1]) <= 16, "y " + mark[1]);
        } finally {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    if (cover[0] != null) {
                        cover[0].setVisible(false);
                        cover[0].dispose();
                    }
                    if (held[0] != null) {
                        held[0].setVisible(false);
                        held[0].dispose();
                    }
                }
            });
        }
    }

    /**
     * A bar that no intent wears leaves the selection and the view.
     * The picture sits off the screen. The Aetheris window stayed closed.
     */
    @Test
    void aForeignColorLeavesTheSelectionAndTheView() throws Exception {
        GraphModel model = new GraphModel("palette-miss");
        model.addIntent("kettle");
        model.addIntent("harbor");
        model.addIntent("lamp");
        model.setColor("kettle", "#6B93FF");
        model.setColor("harbor", "#6B93FF");
        model.setColor("lamp", "#ABCDEF");
        final GraphPane pane = new GraphPane(model);
        final JFrame[] held = new JFrame[1];
        final int[] mark = new int[4];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    JFrame frame = new JFrame("palette-miss");
                    frame.setLocation(-2400, -2400);
                    frame.getContentPane().add(pane.canvasScroll());
                    frame.setSize(900, 700);
                    frame.setVisible(true);
                    frame.validate();
                    pane.showPage(12);
                    pane.forceLayout().seat("kettle", 40, 40);
                    pane.forceLayout().seat("harbor", 900, 700);
                    pane.forceLayout().seat("lamp", 20, 20);
                    frame.validate();
                    pane.focusPalette(0);
                    JViewport port = pane.canvasScroll().getViewport();
                    Point seated = port.getViewPosition();
                    pane.focusPalette(2);
                    Point left = port.getViewPosition();
                    mark[0] = left.x - seated.x;
                    mark[1] = left.y - seated.y;
                    held[0] = frame;
                }
            });
            assertEquals("harbor", pane.selected());
            assertTrue(pane.picked("kettle"));
            assertTrue(pane.picked("harbor"));
            assertFalse(pane.picked("lamp"));
            assertEquals(0, mark[0], "x " + mark[0]);
            assertEquals(0, mark[1], "y " + mark[1]);
        } finally {
            if (held[0] != null) {
                SwingUtilities.invokeAndWait(new Runnable() {
                    @Override
                    public void run() {
                        held[0].setVisible(false);
                        held[0].dispose();
                    }
                });
            }
        }
    }

    /**
     * Harbor is the only intent. The selection stroke width is four.
     * The mark is painted on an ellipse over a black image, scaled by the zoom.
     * The bright run along the top of that ellipse is between two and five pixels.
     * That run includes a softer pixel, so the stroke is round.
     * The test does not open a window.
     */
    @Test
    void theSelectionRingIsTwoPixels() {
        GraphModel model = new GraphModel("palette-ring");
        model.addIntent("harbor");
        GraphPane pane = new GraphPane(model);
        GraphPicture picture = pane.picture();
        assertEquals(4f, picture.selectionRingWidth(), 0.01f);
        BufferedImage image = new BufferedImage(120, 80, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, 120, 80);
            double scale = picture.zoomPercent() / (double) GraphPicture.ZOOM_BASIS;
            g.scale(scale, scale);
            picture.markSelection(g, new java.awt.geom.Ellipse2D.Double(40, 30, 80, 60));
        } finally {
            g.dispose();
        }
        int y = 30;
        int run = 0;
        int best = 0;
        boolean soft = false;
        for (int x = 0; x < image.getWidth(); x++) {
            int rgb = image.getRGB(x, y) & 0xFFFFFF;
            int blue = rgb & 0xFF;
            int green = (rgb >> 8) & 0xFF;
            if (blue > 40 && green > 20) {
                run = run + 1;
                if (blue < 250 || green < 250) {
                    soft = true;
                }
            } else {
                if (run > best) {
                    best = run;
                }
                run = 0;
            }
        }
        if (run > best) {
            best = run;
        }
        assertTrue(best >= 2 && best <= 5, "span " + best);
        assertTrue(soft);
    }

    /**
     * A posted plate follows the color bar.
     * The node sits in the centered window. The picture sits off the screen.
     */
    @Test
    void aPaletteBarCentersThePostedPlate() throws Exception {
        GraphModel model = new GraphModel("palette-plate");
        model.addIntent("kettle");
        model.addIntent("harbor");
        model.addIntent("lamp");
        model.setColor("kettle", "#6B93FF");
        model.setColor("harbor", "#6B93FF");
        model.setColor("lamp", "#ABCDEF");
        final GraphPane pane = new GraphPane(model);
        final JScrollPane scroll = pane.canvasScroll();
        scroll.setSize(420, 300);
        scroll.doLayout();
        pane.showPage(12);
        pane.forceLayout().seat("kettle", 40, 40);
        pane.forceLayout().seat("harbor", 1600, 1200);
        pane.forceLayout().seat("lamp", 20, 20);
        pane.picture().measure(model);
        assertTrue(pane.picture().platePosted());
        int paints = pane.picture().platePaints();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.focusPalette(0);
            }
        });
        long deadline = System.currentTimeMillis() + 2000L;
        while (System.currentTimeMillis() < deadline && pane.picture().platePaints() <= paints) {
            Thread.sleep(20L);
        }
        JViewport port = scroll.getViewport();
        int zoom = pane.picture().zoomPercent();
        int zx = pane.picture().spotX("harbor") * zoom / GraphPicture.ZOOM_BASIS;
        int zy = pane.picture().spotY("harbor") * zoom / GraphPicture.ZOOM_BASIS;
        Point view = port.getViewPosition();
        int dx = (zx - view.x) - port.getWidth() / 2;
        int dy = (zy - view.y) - port.getHeight() / 2;
        assertEquals("harbor", pane.selected());
        assertTrue(Math.abs(dx) <= 16, "x " + dx + " view " + view.x);
        assertTrue(Math.abs(dy) <= 16, "y " + dy + " view " + view.y);
        assertTrue(pane.picture().plateOriginX() <= view.x, "plate x " + pane.picture().plateOriginX());
        assertTrue(pane.picture().plateOriginY() <= view.y, "plate y " + pane.picture().plateOriginY());
        assertTrue(pane.picture().plateOriginX() + pane.picture().plateSpanWide() >= view.x + port.getWidth());
        assertTrue(pane.picture().plateOriginY() + pane.picture().plateSpanHigh() >= view.y + port.getHeight());
    }

    /**
     * A color bar still centers the node after the scroll pane lays out again.
     * The live bars are the overlay bars. The picture sits off the screen.
     */
    @Test
    void aPaletteBarKeepsTheNodeCenteredAfterLayout() throws Exception {
        GraphModel model = new GraphModel("palette-layout");
        model.addIntent("kettle");
        model.addIntent("harbor");
        model.addIntent("lamp");
        model.setColor("kettle", "#6B93FF");
        model.setColor("harbor", "#6B93FF");
        model.setColor("lamp", "#ABCDEF");
        final GraphPane pane = new GraphPane(model);
        final JFrame[] held = new JFrame[1];
        final int[] mark = new int[4];
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    JFrame frame = new JFrame("palette-layout");
                    frame.setLocation(-2400, -2400);
                    JScrollPane scroll = pane.canvasScroll();
                    AppleScrollBar.install(scroll);
                    frame.getContentPane().add(scroll);
                    frame.setSize(900, 700);
                    frame.setVisible(true);
                    frame.validate();
                    pane.showPage(12);
                    pane.forceLayout().seat("kettle", 40, 40);
                    pane.forceLayout().seat("harbor", 900, 700);
                    pane.forceLayout().seat("lamp", 20, 20);
                    frame.validate();
                    pane.focusPalette(0);
                    frame.validate();
                    held[0] = frame;
                }
            });
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    held[0].validate();
                    JViewport port = pane.canvasScroll().getViewport();
                    int zoom = pane.picture().zoomPercent();
                    int zx = pane.picture().spotX("harbor") * zoom / GraphPicture.ZOOM_BASIS;
                    int zy = pane.picture().spotY("harbor") * zoom / GraphPicture.ZOOM_BASIS;
                    Point view = port.getViewPosition();
                    mark[0] = (zx - view.x) - port.getWidth() / 2;
                    mark[1] = (zy - view.y) - port.getHeight() / 2;
                    mark[2] = pane.canvasScroll().getHorizontalScrollBar().getValue();
                    mark[3] = pane.canvasScroll().getVerticalScrollBar().getValue();
                }
            });
            assertEquals("harbor", pane.selected());
            assertTrue(Math.abs(mark[0]) <= 16, "x " + mark[0] + " bar " + mark[2]);
            assertTrue(Math.abs(mark[1]) <= 16, "y " + mark[1] + " bar " + mark[3]);
        } finally {
            if (held[0] != null) {
                SwingUtilities.invokeAndWait(new Runnable() {
                    @Override
                    public void run() {
                        held[0].setVisible(false);
                        held[0].dispose();
                    }
                });
            }
        }
    }

    /**
     * The method deletes the children of a directory, then the directory.
     * A child directory is cleared the same way.
     *
     * @param dir The directory to remove.
     */
    private static void deleteTree(File dir) {
        File[] kids = dir.listFiles();
        if (kids != null) {
            for (int i = 0; i < kids.length; i++) {
                File kid = kids[i];
                if (kid.isDirectory()) {
                    deleteTree(kid);
                } else {
                    kid.delete();
                }
            }
        }
        dir.delete();
    }
}
/*****************************************************************************************
 * End of Class: GraphPaletteTest.java 122026
 ****************************************************************************************/

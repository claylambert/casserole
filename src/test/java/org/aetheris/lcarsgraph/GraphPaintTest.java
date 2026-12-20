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
import java.awt.Color;
import java.awt.Container;
import java.awt.FlowLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Point;
import java.awt.EventQueue;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.plaf.basic.BasicButtonUI;

import org.casserole.app.ui.ssh.AppleScrollBar;
import org.casserole.app.ui.ssh.SshClientProperties;
import org.casserole.app.ui.ssh.SshClientTheme;
import org.casserole.chat.ReasonSpinner;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * The class checks how a graph pane paints, how the strip is built, and how zoom and drag move the picture.
 * Each proof builds an in-memory pane and reads colors, pixels, or component state.
 * One proof opens a frame off the desktop and disposes that frame.
 * The class does not write a database and it does not edit the graph sources.
 *
 * @author clayl (2026-11-24)
 */
class GraphPaintTest {

    /**
     * The test builds the shared pane {@code pt1} and opens page 1.
     * The test checks that {@code home} is a chip, that its fill and stroke are both {@code 0xE4DED6}, and that the chip is 88 wide and 50 high.
     * The test does not open another page and it does not move a seat.
     *
     * @return The method returns nothing.
     */
    @Test
    void pt1ChipOnACloserView() {
        GraphPane pane = fixture("pt1");
        pane.showPage(1);
        GraphPicture picture = pane.picture();
        assertEquals("chip", picture.shape("home"));
        assertEquals(new Color(0xE4DED6), picture.fill("home"));
        assertEquals(picture.fill("home"), picture.stroke("home"));
        assertEquals(88, picture.width("home"));
        assertEquals(50, picture.height("home"));
    }

    /**
     * The test builds the shared pane {@code pt2}.
     * The test opens pages 10, 11, 12, and 13 in that order.
     * Each page is checked with {@code assertCircle}: {@code home} is a circle of diameter 32 whose fill is {@code 0xE4DED6}.
     * The test does not change that fill and it does not add an intent.
     *
     * @return The method returns nothing.
     */
    @Test
    void pt2PageTenUsesTheSmallerCircle() {
        GraphPane pane = fixture("pt2");
        GraphPicture picture = pane.picture();
        pane.showPage(10);
        assertCircle(picture);
        pane.showPage(11);
        assertCircle(picture);
        pane.showPage(12);
        assertCircle(picture);
        pane.showPage(13);
        assertCircle(picture);
    }

    /**
     * The test builds the shared pane {@code pt3} and presses EVERYTHING.
     * The test checks that the page is 10, that page 9 is not opened, and that the filter is WHOLE.
     * The test then clicks at 10, 20.
     * The test checks that the page is 1, that the force seat of {@code house} is 10, 20, and that LAYERED is not visible.
     * The test does not press FORCE and it does not change the pin.
     *
     * @return The method returns nothing.
     */
    @Test
    void pt3EverythingOpensPageTen() {
        GraphPane pane = fixture("pt3");
        pane.strip().press("EVERYTHING");
        assertEquals(10, pane.page());
        assertFalse(pane.opened(9));
        assertEquals("WHOLE", pane.filter());
        pane.click(10, 20);
        assertEquals(1, pane.page());
        assertEquals(10, pane.forceLayout().x("house"));
        assertEquals(20, pane.forceLayout().y("house"));
        assertFalse(pane.strip().visible("LAYERED"));
    }

    /**
     * The test builds the shared pane {@code pt4} and reads the diameters of {@code house} and {@code lane}.
     * The test checks that {@code house} is larger than 28, larger than 16, larger than the word dot, larger than the intent dot, and larger than {@code lane}.
     * The test checks that {@code lane} is larger than 28.
     * The test does not exclude an intent and it does not change a seat.
     *
     * @return The method returns nothing.
     */
    @Test
    void pt4IntentIsLargerWhenTheNeighborhoodIsLarger() {
        GraphPane pane = fixture("pt4");
        GraphPicture picture = pane.picture();
        int house = picture.diameter("house");
        int lane = picture.diameter("lane");
        assertTrue(house > 28);
        assertTrue(house > 16);
        assertTrue(house > picture.wordDot());
        assertTrue(house > picture.intentDot());
        assertTrue(house > lane);
        assertTrue(lane > 28);
    }

    /**
     * The test builds the shared pane {@code pt5}.
     * The test checks that the alpha of quiet {@code lane} is 0.28.
     * The test excludes {@code house} and checks that its fill is dark gray.
     * The test includes {@code house} and checks that its fill is {@code 0xE4DED6} again.
     * The test does not change the quiet flag on {@code lane}.
     *
     * @return The method returns nothing.
     */
    @Test
    void pt5QuietAndExcluded() {
        GraphPane pane = fixture("pt5");
        GraphPicture picture = pane.picture();
        assertEquals(0.28f, picture.alpha("lane"), 0.001f);
        pane.model().exclude("house");
        assertEquals(Color.DARK_GRAY, picture.fill("house"));
        pane.model().include("house");
        assertEquals(new Color(0xE4DED6), picture.fill("house"));
    }

    /**
     * The test builds the shared pane {@code pt6} and places the force layout at 10, 20.
     * The test records the force seat of {@code house}, sizes the picture to 640 by 480, and paints it into an image.
     * The test checks that both antialias hints are on.
     * The test checks that the force seat and the picture seat of {@code house} are still the recorded pair.
     * The test checks that the picture tip contains Drag.
     * The paint does not move the seat. The test does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void pt6HintsDoNotMoveTheLayout() throws Exception {
        GraphPane pane = fixture("pt6");
        ForceLayout force = pane.forceLayout();
        force.place(pane.model(), 10, 20);
        int x = force.x("house");
        int y = force.y("house");
        GraphPicture picture = pane.picture();
        picture.setSize(640, 480);
        BufferedImage image = new BufferedImage(640, 480, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        picture.paint(graphics);
        graphics.dispose();
        assertTrue(picture.antialias());
        assertTrue(picture.textAntialias());
        assertEquals(x, force.x("house"));
        assertEquals(y, force.y("house"));
        assertEquals(x, picture.x("house"));
        assertEquals(y, picture.y("house"));
        assertTrue(picture.getToolTipText().contains("Drag"));
    }

    /**
     * The test builds the shared pane {@code pt7}, clears the stored color of {@code house}, and stores badge {@code #FFFFFF}.
     * The test checks that the ink of {@code house} is {@code 0x6B93FF}, the ink of {@code bird} is {@code 0xE879F9}, and the ink of {@code lane} is {@code 0x00C853}.
     * The test checks that the stored badge is still {@code #FFFFFF}.
     * The test does not replace those three inks.
     *
     * @return The method returns nothing.
     */
    @Test
    void pt7ThemeRingStaysWhenPaletteStores() {
        GraphPane pane = fixture("pt7");
        pane.model().setColor("house", null);
        pane.strip().store("badge", "#FFFFFF");
        GraphPicture picture = pane.picture();
        assertEquals(new Color(0x6B93FF), picture.ink("house"));
        assertEquals(new Color(0xE879F9), picture.ink("bird"));
        assertEquals(new Color(0x00C853), picture.ink("lane"));
        assertEquals("#FFFFFF", pane.stored("badge"));
    }

    /**
     * The test builds the shared pane {@code pt8} and adds intents {@code n4}, {@code n5}, {@code n6}, and {@code n7}.
     * The test checks that the ink of {@code n7} is {@code 0x73AEFF} and that the relation ink of {@code supports} is {@code 0x00FF66}.
     * The test does not call {@code setColor}.
     *
     * @return The method returns nothing.
     */
    @Test
    void pt8LaterIntentAndRelationTakeTheWell() {
        GraphPane pane = fixture("pt8");
        pane.model().addIntent("n4");
        pane.model().addIntent("n5");
        pane.model().addIntent("n6");
        pane.model().addIntent("n7");
        GraphPicture picture = pane.picture();
        assertEquals(new Color(0x73AEFF), picture.ink("n7"));
        assertEquals(new Color(0x00FF66), picture.relationInk("supports"));
    }

    /**
     * The test builds the shared pane {@code pt9} and opens page 1.
     * The test checks that SPLIT, MERGE, REJECT, PROMOTE, and PIN share the fill {@code 0x7A4444}, and that PIN ink is white.
     * The test selects {@code house}.
     * The test checks that PIN fill is {@code 0x522E2E}, that PIN ink is still white, that the PIN and EVERYTHING tips contain those names, and that the bridge is not visible.
     * The test does not press SPLIT, MERGE, REJECT, or PROMOTE.
     *
     * @return The method returns nothing.
     */
    @Test
    void actButtonsWearTheDarkRed() {
        GraphPane pane = fixture("pt9");
        pane.showPage(1);
        GraphStrip strip = pane.strip();
        assertEquals(new Color(0x7A4444), strip.fill("SPLIT"));
        assertEquals(new Color(0x7A4444), strip.fill("MERGE"));
        assertEquals(new Color(0x7A4444), strip.fill("REJECT"));
        assertEquals(new Color(0x7A4444), strip.fill("PROMOTE"));
        assertEquals(new Color(0x7A4444), strip.fill("PIN"));
        assertEquals(new Color(0xFFFFFF), strip.ink("PIN"));
        pane.select("house");
        assertEquals(new Color(0x522E2E), strip.fill("PIN"));
        assertEquals(new Color(0xFFFFFF), strip.ink("PIN"));
        assertTrue(strip.tip("PIN").contains("PIN"));
        assertTrue(strip.tip("EVERYTHING").contains("EVERYTHING"));
        assertFalse(strip.bridgeVisible());
    }

    /**
     * The test builds the shared pane {@code ft-bars}, opens page 1, and syncs the strip.
     * The test checks WHOLE fill {@code 0x547AAA} and white ink, REICHENBACH fill {@code 0x7A447A} and white ink, and the fills of MODEL, PALETTE, and LAYERED at {@code 0x7A447A}, with LAYERED ink white.
     * The test opens page 12.
     * The test checks FORCE fill {@code 0x547AAA} and white ink, RADIAL fill {@code 0x7A447A}, and RESET LAYOUT and SPLIT fill {@code 0x7A4444}, with RESET LAYOUT ink white.
     * The test checks that the two fold buttons are {@code 0x7A447A} with white text, and that the zoom minus and plus buttons are {@code 0x7A4444} with white text.
     * The test selects {@code house} and checks that PIN fill is {@code 0x522E2E} and REJECT ink is white.
     * The test rejects {@code house}, syncs the strip, and checks that REJECT fill is {@code 0x522E2E} and REJECT ink is white.
     * The test does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void theGraphBarsWearPurpleAndRed() {
        GraphPane pane = fixture("ft-bars");
        pane.showPage(1);
        pane.strip().sync();
        GraphStrip strip = pane.strip();
        assertEquals(new Color(0x547AAA), strip.fill("WHOLE"));
        assertEquals(new Color(0xFFFFFF), strip.ink("WHOLE"));
        assertEquals(new Color(0x7A447A), strip.fill("REICHENBACH"));
        assertEquals(new Color(0xFFFFFF), strip.ink("REICHENBACH"));
        assertEquals(new Color(0x7A447A), strip.fill("MODEL"));
        assertEquals(new Color(0x7A447A), strip.fill("PALETTE"));
        assertEquals(new Color(0x7A447A), strip.fill("LAYERED"));
        assertEquals(new Color(0xFFFFFF), strip.ink("LAYERED"));
        pane.showPage(12);
        assertEquals(new Color(0x547AAA), strip.fill("FORCE"));
        assertEquals(new Color(0xFFFFFF), strip.ink("FORCE"));
        assertEquals(new Color(0x7A447A), strip.fill("RADIAL"));
        assertEquals(new Color(0x7A4444), strip.fill("RESET LAYOUT"));
        assertEquals(new Color(0xFFFFFF), strip.ink("RESET LAYOUT"));
        assertEquals(new Color(0x7A4444), strip.fill("SPLIT"));
        JButton fold = (JButton) named(strip, "graph-bb1-fold");
        JButton tools = (JButton) named(strip, "graph-bb2-fold");
        assertEquals(new Color(0x7A447A), fold.getBackground());
        assertEquals(new Color(0xFFFFFF), fold.getForeground());
        assertEquals(new Color(0x7A447A), tools.getBackground());
        assertEquals(new Color(0xFFFFFF), tools.getForeground());
        JButton minus = (JButton) named(strip, "graph-zoom-minus");
        JButton plus = (JButton) named(strip, "graph-zoom-plus");
        assertEquals(new Color(0x7A4444), minus.getBackground());
        assertEquals(new Color(0xFFFFFF), minus.getForeground());
        assertEquals(new Color(0x7A4444), plus.getBackground());
        assertEquals(new Color(0xFFFFFF), plus.getForeground());
        pane.select("house");
        assertEquals(new Color(0x522E2E), strip.fill("PIN"));
        assertEquals(new Color(0xFFFFFF), strip.ink("REJECT"));
        pane.model().reject("house");
        pane.strip().sync();
        assertEquals(new Color(0x522E2E), strip.fill("REJECT"));
        assertEquals(new Color(0xFFFFFF), strip.ink("REJECT"));
    }

    /**
     * The test builds the shared pane {@code ft-paint}, opens page 1, and syncs the strip.
     * The test takes {@code seatPlateFace} from {@link org.casserole.app.ui.ssh.SshClientTheme} and makes that method accessible.
     * The test finds WHOLE, REICHENBACH, RESET LAYOUT, PIN, both fold buttons, and both zoom buttons.
     * For each of those buttons the test checks the client property {@code aetheris.graph}, seats the plate face, and checks that the button is not opaque, that its UI is a {@link javax.swing.plaf.basic.BasicButtonUI}, and that its foreground is white.
     * The test checks the fill pixels: WHOLE {@code 0x547AAA}, REICHENBACH and both fold buttons {@code 0x7A447A}, and RESET LAYOUT and both zoom buttons {@code 0x7A4444}.
     * The test checks that REICHENBACH and RESET LAYOUT paint a white pixel, and that the zoom label foreground is {@code 0xFFF8E8}.
     * The test selects {@code house}, syncs, seats PIN, and checks PIN background and fill pixel {@code 0x522E2E} and a white pixel on PIN.
     * The test builds a separate opaque magenta button named Command, seats the plate face, and checks background {@code 0x323232} and a UI class whose name ends with PlateFaceUi.
     * The test does not edit {@code SshClientTheme} and it does not put the plain button on the strip.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the reflective call can throw that failure.
     */
    @Test
    void theGraphBarsPaintTheAskedColors() throws Exception {
        GraphPane pane = fixture("ft-paint");
        pane.showPage(1);
        pane.strip().sync();
        SshClientTheme theme = new SshClientTheme(new SshClientProperties());
        Method seat = SshClientTheme.class.getDeclaredMethod("seatPlateFace", AbstractButton.class);
        seat.setAccessible(true);
        JButton whole = buttonText(pane.strip(), "WHOLE");
        JButton reich = buttonText(pane.strip(), "REICHENBACH");
        JButton reset = buttonText(pane.strip(), "RESET LAYOUT");
        JButton pin = buttonText(pane.strip(), "PIN");
        JButton fold = (JButton) named(pane.strip(), "graph-bb1-fold");
        JButton tools = (JButton) named(pane.strip(), "graph-bb2-fold");
        JButton minus = (JButton) named(pane.strip(), "graph-zoom-minus");
        JButton plus = (JButton) named(pane.strip(), "graph-zoom-plus");
        JButton[] bars = {whole, reich, reset, pin, fold, tools, minus, plus};
        for (int i = 0; i < bars.length; i++) {
            assertTrue(Boolean.TRUE.equals(bars[i].getClientProperty("aetheris.graph")));
            seat.invoke(theme, bars[i]);
            assertFalse(bars[i].isOpaque());
            assertTrue(bars[i].getUI() instanceof BasicButtonUI);
            assertEquals(new Color(0xFFFFFF), bars[i].getForeground());
        }
        assertEquals(0x547AAA, fillPixel(whole));
        assertEquals(0x7A447A, fillPixel(reich));
        assertEquals(0x7A447A, fillPixel(fold));
        assertEquals(0x7A447A, fillPixel(tools));
        assertEquals(0x7A4444, fillPixel(reset));
        assertEquals(0x7A4444, fillPixel(minus));
        assertEquals(0x7A4444, fillPixel(plus));
        assertTrue(wearsWhite(reich));
        assertTrue(wearsWhite(reset));
        assertEquals(new Color(0xFFF8E8), ((JLabel) named(pane.strip(), "graph-zoom-label")).getForeground());
        pane.select("house");
        pane.strip().sync();
        seat.invoke(theme, pin);
        assertEquals(new Color(0x522E2E), pin.getBackground());
        assertEquals(0x522E2E, fillPixel(pin));
        assertTrue(wearsWhite(pin));
        JButton plain = new JButton("Command");
        plain.setOpaque(true);
        plain.setBackground(Color.MAGENTA);
        plain.setForeground(Color.MAGENTA);
        seat.invoke(theme, plain);
        assertEquals(new Color(0x323232), plain.getBackground());
        assertTrue(plain.getUI().getClass().getName().endsWith("PlateFaceUi"));
    }

    /**
     * The test builds the shared pane {@code pt10} and reads its divider.
     * The test checks breadth 11, preferred width 11, share 0.72, a null shell key, fill {@code 0x3A3A3A}, and edge {@code 0x8A8A8A}.
     * The test reads {@code GraphDivider.java} and checks that the text has no {@code ui.aetheris.inspector.divider} and no {@code new Timer}, and that it contains {@code 0x5C5C5C} and {@code 0xDCDCDC}.
     * The test records the per-mille, moves by 0 at 400, and checks that the per-mille is unchanged and that a picture edge of 1011 is 720.
     * The test moves by 16 at 400 and checks per-mille 400, share 0.4, picture edge 400 for 1011, and picture edge 472 for 1111.
     * The test presses the upper control and checks per-mille 0 and a hidden picture. A second upper press stays at 0.
     * The test presses the lower control and checks per-mille 429 with neither side hidden. The next lower press sets 1000 and hides the inspector. A further lower press stays at 1000.
     * The test presses the upper control and checks per-mille 429 and a null shell key.
     * The test does not write {@code GraphDivider.java}.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because reading the source can throw that failure.
     */
    @Test
    void pt10DividerKeepsItsShare() throws Exception {
        GraphPane pane = fixture("pt10");
        GraphDivider divider = pane.divider();
        assertEquals(11, divider.breadth());
        assertEquals(11, divider.getPreferredSize().width);
        assertEquals(0.72d, divider.share(), 0.0001d);
        assertNull(divider.shellKey());
        assertEquals(new Color(0x3A3A3A), divider.fillColor());
        assertEquals(new Color(0x8A8A8A), divider.edgeColor());
        String source = Files.readString(new File(
                "src/main/java/org/aetheris/lcarsgraph/GraphDivider.java").toPath(),
                StandardCharsets.UTF_8);
        assertFalse(source.contains("ui.aetheris.inspector.divider"));
        assertTrue(source.contains("0x5C5C5C"));
        assertTrue(source.contains("0xDCDCDC"));
        assertFalse(source.contains("new Timer"));
        int before = divider.perMille();
        divider.move(0, 400);
        assertEquals(before, divider.perMille());
        assertEquals(720, divider.pictureEdge(1011));
        divider.move(16, 400);
        assertEquals(400, divider.perMille());
        assertEquals(0.4d, divider.share(), 0.0001d);
        assertEquals(400, divider.pictureEdge(1011));
        assertEquals(472, divider.pictureEdge(1111));
        divider.pressUpper();
        assertEquals(0, divider.perMille());
        assertTrue(divider.pictureHidden());
        divider.pressUpper();
        assertEquals(0, divider.perMille());
        divider.pressLower();
        assertEquals(429, divider.perMille());
        assertFalse(divider.pictureHidden());
        assertFalse(divider.inspectorHidden());
        divider.pressLower();
        assertEquals(1000, divider.perMille());
        assertTrue(divider.inspectorHidden());
        divider.pressLower();
        assertEquals(1000, divider.perMille());
        divider.pressUpper();
        assertEquals(429, divider.perMille());
        assertNull(divider.shellKey());
    }

    /**
     * The test builds the shared pane {@code pt-split} and reads the inspector scroll.
     * The test checks both scroll-bar policies are as-needed, that the viewport view is the inspector, that the scroll is focusable and may request focus, and that the border is null.
     * The test sizes the pane to 1111 by 280, lays the tree out, and checks that the scroll width is greater than 0.
     * The test adds intents named {@code row-} plus a count until the inspector preferred height passes the scroll height, and it stops at 40 adds.
     * The test checks that the preferred height is greater, presses the lower divider control, lays the tree out, and checks width 0 and a hidden inspector.
     * The test presses the upper control, lays the tree out, and checks that the width is the open width and the inspector is not hidden.
     * The test moves the divider by 16 at 400, lays the tree out, and checks per-mille 400 and a width different from the open width.
     * The test does not change the scroll-bar policies.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aDividerDragSnapsAndScrolls() throws Exception {
        GraphPane pane = fixture("pt-split");
        JScrollPane scroll = pane.inspectorScroll();
        assertEquals(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED, scroll.getHorizontalScrollBarPolicy());
        assertEquals(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, scroll.getVerticalScrollBarPolicy());
        assertSame(pane.inspector(), scroll.getViewport().getView());
        assertTrue(scroll.isFocusable());
        assertTrue(scroll.isRequestFocusEnabled());
        assertNull(scroll.getBorder());
        pane.setSize(1111, 280);
        layoutTree(pane);
        int open = scroll.getWidth();
        assertTrue(open > 0);
        int added = 0;
        while (pane.inspector().getPreferredSize().height <= scroll.getHeight() && added < 40) {
            pane.model().addIntent("row-" + added);
            added = added + 1;
        }
        assertTrue(pane.inspector().getPreferredSize().height > scroll.getHeight());
        pane.divider().pressLower();
        layoutTree(pane);
        assertEquals(0, scroll.getWidth());
        assertTrue(pane.divider().inspectorHidden());
        pane.divider().pressUpper();
        layoutTree(pane);
        assertEquals(open, scroll.getWidth());
        assertFalse(pane.divider().inspectorHidden());
        pane.divider().move(16, 400);
        layoutTree(pane);
        assertEquals(400, pane.divider().perMille());
        assertTrue(scroll.getWidth() != open);
    }

    /**
     * The test builds the shared pane {@code pt11}.
     * The test checks that the page is 12, the layout name is force, and the label is INTENT SHAPE GRAPH.
     * The test checks that FORCE and PIN are visible.
     * The test does not press a strip button and it does not change the page.
     *
     * @return The method returns nothing.
     */
    @Test
    void pt11PaneOpensOnForce() {
        GraphPane pane = fixture("pt11");
        assertEquals(12, pane.page());
        assertEquals("force", pane.layoutName());
        assertEquals("INTENT SHAPE GRAPH", pane.label());
        assertTrue(pane.strip().visible("FORCE"));
        assertTrue(pane.strip().visible("PIN"));
    }

    /**
     * The test builds the shared pane {@code pt-acts} and checks that the page is 12.
     * The test checks that PIN, REJECT, SPLIT, MERGE, and PROMOTE are visible.
     * The test checks that calling pin on {@code house} returns false.
     * The test opens page 12, aims the picture at the {@code house} spot, and checks that the selection is {@code house}.
     * The test presses PIN and checks that {@code house} is pinned.
     * The test does not change the page away from 12.
     *
     * @return The method returns nothing.
     */
    @Test
    void actsSitOnTheForcePage() {
        GraphPane pane = fixture("pt-acts");
        assertEquals(12, pane.page());
        assertTrue(pane.strip().visible("PIN"));
        assertTrue(pane.strip().visible("REJECT"));
        assertTrue(pane.strip().visible("SPLIT"));
        assertTrue(pane.strip().visible("MERGE"));
        assertTrue(pane.strip().visible("PROMOTE"));
        assertFalse(pane.model().pin("house"));
        pane.showPage(12);
        pane.picture().aim(pane.picture().spotX("house"), pane.picture().spotY("house"));
        assertEquals("house", pane.selected());
        pane.strip().press("PIN");
        assertTrue(pane.model().pinned("house"));
    }

    /**
     * The test builds the shared pane {@code pt-reset}, opens page 12, and checks that RESET LAYOUT is visible and that the picture parent is a viewport.
     * The test records the force x of {@code house} and the force y of {@code bird}.
     * The test seats {@code house}, {@code bird}, {@code lane}, and {@code home} out at 4000 and beyond.
     * The test presses RESET LAYOUT and checks that those two recorded coordinates are back.
     * The test records the preferred width, sets the zoom to 200, checks the percent and that the preferred width grew, and sets the zoom to 100.
     * The test does not leave the page and it does not leave the zoom at 200.
     *
     * @return The method returns nothing.
     */
    @Test
    void resetLayoutLaysTheNodesAgain() {
        GraphPane pane = fixture("pt-reset");
        pane.showPage(12);
        assertTrue(pane.strip().visible("RESET LAYOUT"));
        assertTrue(pane.picture().getParent() instanceof JViewport);
        int house = pane.forceLayout().x("house");
        int bird = pane.forceLayout().y("bird");
        pane.forceLayout().seat("house", 4000, 4000);
        pane.forceLayout().seat("bird", 4200, 4000);
        pane.forceLayout().seat("lane", 4400, 4000);
        pane.forceLayout().seat("home", 4600, 4000);
        pane.strip().press("RESET LAYOUT");
        assertEquals(house, pane.forceLayout().x("house"));
        assertEquals(bird, pane.forceLayout().y("bird"));
        int wide = pane.picture().getPreferredSize().width;
        pane.picture().seatZoom(200);
        assertEquals(200, pane.picture().zoomPercent());
        assertTrue(pane.picture().getPreferredSize().width > wide);
        pane.picture().seatZoom(100);
    }

    /**
     * The test builds the shared pane {@code pt-zoom}, opens page 12, and reads the zoom field.
     * The test checks the label Zoom, the field text 100, and that ZOOM IN and ZOOM OUT are not visible.
     * The test reads the preferred size, records the {@code house} spot, and records the preferred width.
     * Zoom in checks percent 125, field 125, the same spot x, and a larger preferred width.
     * Zoom out checks percent 100, field 100, and the recorded width.
     * The test sets the zoom to 200 and releases the mouse on the screen seat of {@code house}. The selection is {@code house}.
     * The test sets the zoom to 400 and checks that zoom in stays at 400. It sets the zoom to 25 and checks that zoom out stays at 25. It sets the zoom back to 100.
     * The test does not show a ZOOM IN or ZOOM OUT button.
     *
     * @return The method returns nothing.
     */
    @Test
    void zoomButtonsScaleTheNodes() {
        GraphPane pane = fixture("pt-zoom");
        pane.showPage(12);
        JTextField field = zoomField(pane);
        assertEquals("Zoom", ((JLabel) named(pane.strip(), "graph-zoom-label")).getText());
        assertEquals("100", field.getText());
        assertFalse(pane.strip().visible("ZOOM IN"));
        assertFalse(pane.strip().visible("ZOOM OUT"));
        GraphPicture picture = pane.picture();
        picture.getPreferredSize();
        int spotX = picture.spotX("house");
        int spotY = picture.spotY("house");
        int wide = picture.getPreferredSize().width;
        zoomIn(pane);
        assertEquals(125, picture.zoomPercent());
        assertEquals("125", field.getText());
        assertEquals(spotX, picture.spotX("house"));
        assertTrue(picture.getPreferredSize().width > wide);
        zoomOut(pane);
        assertEquals(100, picture.zoomPercent());
        assertEquals("100", field.getText());
        assertEquals(wide, picture.getPreferredSize().width);
        picture.seatZoom(200);
        int hitX = picture.screen(spotX);
        int hitY = picture.screen(spotY);
        picture.dispatchEvent(new MouseEvent(
                picture,
                MouseEvent.MOUSE_RELEASED,
                System.currentTimeMillis(),
                0,
                hitX,
                hitY,
                1,
                false,
                MouseEvent.BUTTON1));
        assertEquals("house", pane.selected());
        picture.seatZoom(400);
        zoomIn(pane);
        assertEquals(400, picture.zoomPercent());
        assertEquals("400", field.getText());
        picture.seatZoom(25);
        zoomOut(pane);
        assertEquals(25, picture.zoomPercent());
        assertEquals("25", field.getText());
        picture.seatZoom(100);
    }

    /**
     * The test builds the shared pane {@code pt-zoom-type}, opens page 12, and checks the field text 100.
     * Zoom in checks 125. Zoom out checks 100. A second zoom out checks 75.
     * The test sets the zoom to 400, syncs, checks the field 400, zooms in, and checks that the percent stays 400.
     * The test sets the zoom to 25, syncs, checks the field 25, zooms out, and checks that the percent stays 25.
     * The test writes 150 in the field and checks that the percent is still 25 until {@code applyZoomText}, which sets 150.
     * The test applies 10 and checks the clamp 25. It applies 500 and checks the clamp 400.
     * The test applies {@code nope} and blank text and checks that the percent stays 400.
     * The test applies {@code 0150} and checks percent 150 and field 150.
     * The test does not change the page.
     *
     * @return The method returns nothing.
     */
    @Test
    void aTypedZoomShowsTheClampedPercent() {
        GraphPane pane = fixture("pt-zoom-type");
        pane.showPage(12);
        GraphPicture picture = pane.picture();
        JTextField field = zoomField(pane);
        assertEquals("100", field.getText());
        zoomIn(pane);
        assertEquals(125, picture.zoomPercent());
        assertEquals("125", field.getText());
        zoomOut(pane);
        assertEquals(100, picture.zoomPercent());
        assertEquals("100", field.getText());
        zoomOut(pane);
        assertEquals(75, picture.zoomPercent());
        assertEquals("75", field.getText());
        picture.seatZoom(400);
        pane.strip().sync();
        assertEquals("400", field.getText());
        zoomIn(pane);
        assertEquals(400, picture.zoomPercent());
        assertEquals("400", field.getText());
        picture.seatZoom(25);
        pane.strip().sync();
        assertEquals("25", field.getText());
        zoomOut(pane);
        assertEquals(25, picture.zoomPercent());
        assertEquals("25", field.getText());
        field.setText("150");
        assertEquals(25, picture.zoomPercent());
        pane.strip().applyZoomText();
        assertEquals(150, picture.zoomPercent());
        assertEquals("150", field.getText());
        field.setText("10");
        pane.strip().applyZoomText();
        assertEquals(25, picture.zoomPercent());
        assertEquals("25", field.getText());
        field.setText("500");
        pane.strip().applyZoomText();
        assertEquals(400, picture.zoomPercent());
        assertEquals("400", field.getText());
        field.setText("nope");
        pane.strip().applyZoomText();
        assertEquals(400, picture.zoomPercent());
        assertEquals("400", field.getText());
        field.setText("   ");
        pane.strip().applyZoomText();
        assertEquals(400, picture.zoomPercent());
        assertEquals("400", field.getText());
        field.setText("0150");
        pane.strip().applyZoomText();
        assertEquals(150, picture.zoomPercent());
        assertEquals("150", field.getText());
    }

    /**
     * The test builds the shared pane {@code pt-center}, opens page 12, reads the preferred size, and sizes the canvas scroll to 480 by 360.
     * The test records the {@code house} spot, the force seats of {@code house}, {@code bird}, {@code lane}, and {@code home}, and the quiet view position.
     * Zoom in checks percent 125 and field 125, leaves the {@code house} spot, and puts the view at the quiet center scaled by 125 and clamped at 0.
     * Zoom out checks percent 100. A mouse release on the {@code house} screen seat selects {@code house}.
     * Zoom in checks 125, the same force seats, the same spot gap from {@code house} to {@code bird}, and a centered {@code house}.
     * Another zoom in checks 150, the same {@code house} force x, the same spot gap, and a centered {@code house}.
     * Three zoom-out clicks check 75, the same force x for {@code house} and {@code lane}, the same spot gap, and a centered {@code house}.
     * The test opens page 11, records the layered x of {@code house} and {@code bird}, zooms in, and checks percent 100, layout name layered, those layered seats, the spot gap, and a centered {@code house}.
     * The test does not change the recorded layout seats.
     *
     * @return The method returns nothing.
     */
    @Test
    void aSelectedNodeStaysCenteredOnZoom() {
        GraphPane pane = fixture("pt-center");
        pane.showPage(12);
        GraphPicture picture = pane.picture();
        picture.getPreferredSize();
        JScrollPane scroll = pane.canvasScroll();
        scroll.setSize(480, 360);
        scroll.doLayout();
        JViewport port = scroll.getViewport();
        int spotX = picture.spotX("house");
        int spotY = picture.spotY("house");
        int layoutX = pane.forceLayout().x("house");
        int layoutY = pane.forceLayout().y("house");
        int birdX = pane.forceLayout().x("bird");
        int birdY = pane.forceLayout().y("bird");
        int laneX = pane.forceLayout().x("lane");
        int homeY = pane.forceLayout().y("home");
        Point quiet = port.getViewPosition();
        int halfW = port.getWidth() / 2;
        int halfH = port.getHeight() / 2;
        JTextField field = zoomField(pane);
        zoomIn(pane);
        assertEquals(125, picture.zoomPercent());
        assertEquals("125", field.getText());
        assertEquals(spotX, picture.spotX("house"));
        int placedX = (quiet.x + halfW) * 125 / 100 - halfW;
        int placedY = (quiet.y + halfH) * 125 / 100 - halfH;
        if (placedX < 0) {
            placedX = 0;
        }
        if (placedY < 0) {
            placedY = 0;
        }
        assertEquals(placedX, port.getViewPosition().x);
        assertEquals(placedY, port.getViewPosition().y);
        zoomOut(pane);
        assertEquals(100, picture.zoomPercent());
        assertEquals("100", field.getText());
        picture.dispatchEvent(new MouseEvent(
                picture,
                MouseEvent.MOUSE_RELEASED,
                System.currentTimeMillis(),
                0,
                picture.screen(spotX),
                picture.screen(spotY),
                1,
                false,
                MouseEvent.BUTTON1));
        assertEquals("house", pane.selected());
        zoomIn(pane);
        assertEquals(125, picture.zoomPercent());
        assertEquals("125", field.getText());
        assertEquals(layoutX, pane.forceLayout().x("house"));
        assertEquals(layoutY, pane.forceLayout().y("house"));
        assertEquals(birdX, pane.forceLayout().x("bird"));
        assertEquals(birdY, pane.forceLayout().y("bird"));
        assertEquals(laneX, pane.forceLayout().x("lane"));
        assertEquals(homeY, pane.forceLayout().y("home"));
        assertEquals(birdX - layoutX, picture.spotX("bird") - picture.spotX("house"));
        assertEquals(birdY - layoutY, picture.spotY("bird") - picture.spotY("house"));
        assertCentered(picture, port, "house");
        zoomIn(pane);
        assertEquals(150, picture.zoomPercent());
        assertEquals("150", field.getText());
        assertEquals(layoutX, pane.forceLayout().x("house"));
        assertEquals(birdX - layoutX, picture.spotX("bird") - picture.spotX("house"));
        assertCentered(picture, port, "house");
        zoomOut(pane);
        zoomOut(pane);
        zoomOut(pane);
        assertEquals(75, picture.zoomPercent());
        assertEquals("75", field.getText());
        assertEquals(layoutX, pane.forceLayout().x("house"));
        assertEquals(laneX, pane.forceLayout().x("lane"));
        assertEquals(birdX - layoutX, picture.spotX("bird") - picture.spotX("house"));
        assertCentered(picture, port, "house");
        pane.showPage(11);
        int layeredX = pane.layeredLayout().x("house");
        int layeredBird = pane.layeredLayout().x("bird");
        zoomIn(pane);
        assertEquals(100, picture.zoomPercent());
        assertEquals("100", field.getText());
        assertEquals("layered", pane.layoutName());
        assertEquals(layeredX, pane.layeredLayout().x("house"));
        assertEquals(layeredBird, pane.layeredLayout().x("bird"));
        assertEquals(layeredBird - layeredX, picture.spotX("bird") - picture.spotX("house"));
        assertCentered(picture, port, "house");
    }

    /**
     * The method checks that {@code id} is painted at the center of {@code port}.
     * The method reads the screen point of the spot and the view position.
     * The method checks that the screen x minus the view x is half the port width, and the same for y and the height.
     * The method does not move the view and it does not change the zoom.
     *
     * @param picture The picture is the graph being measured.
     * @param port The port is the viewport whose center is the target.
     * @param id The id is the intent that should sit on that center.
     * @return The method returns nothing.
     */
    private static void assertCentered(GraphPicture picture, JViewport port, String id) {
        int zx = picture.screen(picture.spotX(id));
        int zy = picture.screen(picture.spotY(id));
        Point view = port.getViewPosition();
        assertEquals(port.getWidth() / 2, zx - view.x);
        assertEquals(port.getHeight() / 2, zy - view.y);
    }

    /**
     * The test builds the shared pane {@code pt-field}, opens page 12, and checks that both canvas scroll bars are as-needed.
     * The test reads the preferred size and the screen seat of {@code house}, sizes the scroll to 180 by 120, and drags from that seat by 2400 and 1800.
     * The test checks that the preferred size grew, that the force x of {@code house} changed, and that the view x and y are both greater than 0.
     * The test records the force x of {@code house} and {@code lane} and drags from 2, 2 to 90, 50.
     * The test checks that those two force x values are unchanged.
     * The test does not change the scroll-bar policies.
     *
     * @return The method returns nothing.
     */
    @Test
    void theCanvasScrollsPastTheViewport() {
        GraphPane pane = fixture("pt-field");
        pane.showPage(12);
        JScrollPane scroll = pane.canvasScroll();
        assertEquals(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED, scroll.getHorizontalScrollBarPolicy());
        assertEquals(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, scroll.getVerticalScrollBarPolicy());
        GraphPicture picture = pane.picture();
        picture.getPreferredSize();
        int wide = picture.getPreferredSize().width;
        int high = picture.getPreferredSize().height;
        int seated = pane.forceLayout().x("house");
        int sx = picture.screen(picture.spotX("house"));
        int sy = picture.screen(picture.spotY("house"));
        scroll.setSize(180, 120);
        scroll.doLayout();
        drag(picture, sx, sy, sx + 2400, sy + 1800);
        assertTrue(picture.getPreferredSize().width > wide);
        assertTrue(picture.getPreferredSize().height > high);
        assertTrue(pane.forceLayout().x("house") != seated);
        Point view = scroll.getViewport().getViewPosition();
        assertTrue(view.x > 0);
        assertTrue(view.y > 0);
        int house = pane.forceLayout().x("house");
        int lane = pane.forceLayout().x("lane");
        drag(picture, 2, 2, 90, 50);
        assertEquals(house, pane.forceLayout().x("house"));
        assertEquals(lane, pane.forceLayout().x("lane"));
    }

    /**
     * The test builds the shared pane {@code pt-drag}, opens page 12, reads the preferred size, and sizes the scroll to 900 by 700.
     * The test records the {@code house} spot, the force seat of {@code house}, the force x of {@code home}, and the view position.
     * The test drags {@code house} by 36 and 18.
     * The test checks that the force seat and the {@code home} x move by that step times {@code GraphPicture.ZOOM_BASIS} divided by the zoom percent, that the spot moves by the same step, and that the view stays put.
     * The test reads the preferred size and checks that the force x and the spot x of {@code house} stay at the moved values.
     * The test drags back by the screen distance that lands 4 layout units left of the original spot.
     * The test checks force x and spot x at the original minus 4, reads the preferred size, and checks those two values again.
     * The test does not change the view position.
     *
     * @return The method returns nothing.
     */
    @Test
    void aDragKeepsTheNodeOnThePointer() {
        GraphPane pane = fixture("pt-drag");
        pane.showPage(12);
        GraphPicture picture = pane.picture();
        picture.getPreferredSize();
        JScrollPane scroll = pane.canvasScroll();
        scroll.setSize(900, 700);
        scroll.doLayout();
        int sx = picture.spotX("house");
        int sy = picture.spotY("house");
        int layoutX = pane.forceLayout().x("house");
        int layoutY = pane.forceLayout().y("house");
        int home = pane.forceLayout().x("home");
        Point view = scroll.getViewport().getViewPosition();
        int pressX = picture.screen(sx);
        int pressY = picture.screen(sy);
        int stepX = 36;
        int stepY = 18;
        drag(picture, pressX, pressY, pressX + stepX, pressY + stepY);
        int movedX = stepX * GraphPicture.ZOOM_BASIS / picture.zoomPercent();
        int movedY = stepY * GraphPicture.ZOOM_BASIS / picture.zoomPercent();
        assertEquals(layoutX + movedX, pane.forceLayout().x("house"));
        assertEquals(layoutY + movedY, pane.forceLayout().y("house"));
        assertEquals(home + movedX, pane.forceLayout().x("home"));
        assertEquals(sx + movedX, picture.spotX("house"));
        assertEquals(sy + movedY, picture.spotY("house"));
        assertEquals(view.x, scroll.getViewport().getViewPosition().x);
        assertEquals(view.y, scroll.getViewport().getViewPosition().y);
        picture.getPreferredSize();
        assertEquals(layoutX + movedX, pane.forceLayout().x("house"));
        assertEquals(sx + movedX, picture.spotX("house"));
        int backX = picture.screen(picture.spotX("house"));
        int backY = picture.screen(picture.spotY("house"));
        int wantX = sx - 4;
        int screenBack = (wantX - picture.spotX("house")) * picture.zoomPercent() / GraphPicture.ZOOM_BASIS;
        drag(picture, backX, backY, backX + screenBack, backY);
        assertEquals(layoutX - 4, pane.forceLayout().x("house"));
        assertEquals(sx - 4, picture.spotX("house"));
        picture.getPreferredSize();
        assertEquals(layoutX - 4, pane.forceLayout().x("house"));
        assertEquals(sx - 4, picture.spotX("house"));
    }

    /**
     * The test builds the shared pane {@code pt-side}, opens page 12, reads the preferred size, and sizes the scroll to 220 by 220.
     * The test places the view near the screen seat of {@code house} and records the view and the force x.
     * The test drags {@code house} to the right by 640.
     * The test checks that the force x grew by 640 times {@code GraphPicture.ZOOM_BASIS} divided by the zoom percent, that the view x grew, and that the view y stayed.
     * The test checks that the screen x of {@code house}, minus the view, sits inside the viewport width.
     * The test reads the preferred size and checks that the force x and the spot x stay at the moved values.
     * The test does not change the view y.
     *
     * @return The method returns nothing.
     */
    @Test
    void aDragOffTheSideScrollsThatAxis() {
        GraphPane pane = fixture("pt-side");
        pane.showPage(12);
        GraphPicture picture = pane.picture();
        picture.getPreferredSize();
        JScrollPane scroll = pane.canvasScroll();
        scroll.setSize(220, 220);
        scroll.doLayout();
        int sx = picture.spotX("house");
        int sy = picture.spotY("house");
        int screenX = picture.screen(sx);
        int screenY = picture.screen(sy);
        int layoutX = pane.forceLayout().x("house");
        scroll.getViewport().setViewPosition(new Point(Math.max(0, screenX - 100), Math.max(0, screenY - 100)));
        int viewY = scroll.getViewport().getViewPosition().y;
        int viewX = scroll.getViewport().getViewPosition().x;
        int pull = 640;
        drag(picture, screenX, screenY, screenX + pull, screenY);
        int moved = pull * GraphPicture.ZOOM_BASIS / picture.zoomPercent();
        assertTrue(pane.forceLayout().x("house") > layoutX);
        assertEquals(pane.forceLayout().x("house"), layoutX + moved);
        Point view = scroll.getViewport().getViewPosition();
        assertTrue(view.x > viewX);
        assertEquals(viewY, view.y);
        int screen = picture.screen(picture.spotX("house")) - view.x;
        assertTrue(screen >= 0);
        assertTrue(screen < scroll.getViewport().getWidth());
        int kept = pane.forceLayout().x("house");
        int keptSpot = picture.spotX("house");
        picture.getPreferredSize();
        assertEquals(kept, pane.forceLayout().x("house"));
        assertEquals(keptSpot, picture.spotX("house"));
    }

    /**
     * The test builds the shared pane {@code pt-grown} and opens page 12.
     * On the event thread the test opens a frame titled {@code pt-grown} at -2400, -2400, adds the canvas scroll, sizes the frame to 420 by 320, shows it, and installs the apple scroll bar.
     * The test places the view near {@code house} and records the force x, the preferred width, and the view.
     * The test dispatches a press, 24 drags that step the pointer by 48 and 32, and a release.
     * The test records the new force x, the new preferred width, the picture width, and the screen x of {@code house} relative to the view.
     * The test hides and disposes the frame before leaving the event thread.
     * The test checks that the force x moved by 24 times 48 times {@code GraphPicture.ZOOM_BASIS} divided by the zoom percent, that the preferred width grew, that the picture is at least that wide, and that the relative screen x sits in 0 through 419.
     * The test does not leave the frame visible and it does not change the zoom percent.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because waiting for the event thread can throw that failure.
     */
    @Test
    void aDropKeepsTheGrownCanvas() throws Exception {
        final GraphPane pane = fixture("pt-grown");
        pane.showPage(12);
        final GraphPicture picture = pane.picture();
        final JScrollPane scroll = pane.canvasScroll();
        final int steps = 24;
        final int stepX = 48;
        final int[] held = new int[6];
        onEdt(new Runnable() {
            @Override
            public void run() {
                JFrame frame = new JFrame("pt-grown");
                frame.setLocation(-2400, -2400);
                frame.getContentPane().add(scroll);
                frame.setSize(420, 320);
                frame.setVisible(true);
                try {
                    AppleScrollBar.install(scroll);
                    frame.validate();
                    int spotX = picture.spotX("house");
                    int spotY = picture.spotY("house");
                    int screenX = picture.screen(spotX);
                    int screenY = picture.screen(spotY);
                    JViewport port = scroll.getViewport();
                    port.setViewPosition(new Point(Math.max(0, screenX - 70), Math.max(0, screenY - 50)));
                    frame.validate();
                    int layoutX = pane.forceLayout().x("house");
                    int prefW = picture.getPreferredSize().width;
                    int viewX = port.getViewPosition().x;
                    int viewY = port.getViewPosition().y;
                    int pointerX = screenX - viewX;
                    int pointerY = screenY - viewY;
                    long when = System.currentTimeMillis();
                    MouseEvent[] burst = new MouseEvent[steps + 2];
                    burst[0] = pointerEvent(picture, MouseEvent.MOUSE_PRESSED, when,
                            pointerX + viewX, pointerY + viewY);
                    for (int i = 1; i <= steps; i++) {
                        pointerX = pointerX + stepX;
                        pointerY = pointerY + 32;
                        burst[i] = pointerEvent(picture, MouseEvent.MOUSE_DRAGGED, when,
                                pointerX + viewX, pointerY + viewY);
                    }
                    burst[steps + 1] = pointerEvent(picture, MouseEvent.MOUSE_RELEASED, when,
                            pointerX + viewX, pointerY + viewY);
                    for (int i = 0; i < burst.length; i++) {
                        picture.dispatchEvent(burst[i]);
                    }
                    frame.validate();
                    scroll.validate();
                    int screen = picture.screen(picture.spotX("house")) - port.getViewPosition().x;
                    held[0] = layoutX;
                    held[1] = pane.forceLayout().x("house");
                    held[2] = prefW;
                    held[3] = picture.getPreferredSize().width;
                    held[4] = picture.getWidth();
                    held[5] = screen;
                } finally {
                    frame.setVisible(false);
                    frame.dispose();
                }
            }
        });
        assertEquals(held[0] + steps * stepX * GraphPicture.ZOOM_BASIS / picture.zoomPercent(), held[1],
                "layout " + held[0] + " -> " + held[1] + " pref " + held[2] + " -> " + held[3]);
        assertTrue(held[3] > held[2], "pref " + held[2] + " -> " + held[3]);
        assertTrue(held[4] >= held[3], "wide " + held[4] + " pref " + held[3]);
        assertTrue(held[5] >= 0 && held[5] < 420, "screen " + held[5]);
    }

    /**
     * The method builds one button-1 mouse event.
     * The click count is 1, the modifiers are 0, and the popup flag is false.
     * The method does not dispatch the event and it does not change {@code source}.
     *
     * @param source The source is the component named on the event.
     * @param id The id is the mouse-event kind.
     * @param when The when is the event time in milliseconds.
     * @param x The x is the event x.
     * @param y The y is the event y.
     * @return The method returns that event.
     */
    private static MouseEvent pointerEvent(Component source, int id, long when, int x, int y) {
        return new MouseEvent(source, id, when, 0, x, y, 1, false, MouseEvent.BUTTON1);
    }

    /**
     * The test builds the shared pane {@code pt-east}, opens page 12, and checks that rendering is off.
     * The test checks that the north bar has no west component and that its east component is not a {@link org.casserole.chat.ReasonSpinner}.
     * The test checks that the rendering cluster has no parent.
     * On the event thread the test sets a 20-point sans font, turns rendering on, and checks that the words start with {@code rendering }, contain neither {@code <} nor a newline, and match the font height.
     * The test checks that the cluster preferred size covers that line, that the layout is a border layout and not a flow layout, and that a layout at the preferred size puts the glyph and the words on one y with the words to the right.
     * The test widens the cluster to 640 at that line height and checks that the height, the preferred height, and the maximum height stay on that line, and that the words are wider than their preferred width.
     * The test builds a separate thinking spinner, starts it at time 0, and checks the text {@code thinking 0:00}, the font height, a border layout, and a wide layout that keeps the glyph and the words on one y. The test then stops that spin.
     * On the event thread the test turns rendering off and checks that it is off.
     * The test does not leave rendering on and it does not add a west component.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because waiting for the event thread can throw that failure.
     */
    @Test
    void theRenderingSpinnerKeepsOneLine() throws Exception {
        final GraphPane pane = fixture("pt-east");
        pane.showPage(12);
        assertFalse(pane.renderingOn());
        JPanel bar = (JPanel) pane.getComponent(0);
        BorderLayout layout = (BorderLayout) bar.getLayout();
        assertNull(layout.getLayoutComponent(BorderLayout.WEST));
        Component east = layout.getLayoutComponent(BorderLayout.EAST);
        assertTrue(east != null);
        assertFalse(east instanceof ReasonSpinner);
        final ReasonSpinner spin = (ReasonSpinner) pane.renderingCluster();
        assertNull(spin.getParent());
        onEdt(new Runnable() {
            @Override
            public void run() {
                spin.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
                pane.rendering(true);
                assertTrue(pane.renderingOn());
                String text = spin.wordsLabel().getText();
                assertTrue(text.startsWith("rendering "));
                assertFalse(text.indexOf('<') >= 0);
                assertFalse(text.indexOf('\n') >= 0);
                FontMetrics metrics = spin.wordsLabel().getFontMetrics(spin.wordsLabel().getFont());
                assertEquals(metrics.getHeight(), spin.wordsLabel().getPreferredSize().height);
                assertTrue(spin.wordsLabel().getPreferredSize().width >= metrics.stringWidth(text));
                assertTrue(spin.getPreferredSize().height <= metrics.getHeight() + 2);
                assertTrue(spin.getPreferredSize().width >= metrics.stringWidth(text));
                assertTrue(spin.getLayout() instanceof BorderLayout);
                assertFalse(spin.getLayout() instanceof FlowLayout);
                Dimension preferred = spin.getPreferredSize();
                spin.setSize(preferred);
                spin.doLayout();
                assertEquals(spin.glyphLabel().getY(), spin.wordsLabel().getY());
                assertTrue(spin.wordsLabel().getX() > spin.glyphLabel().getX());
                int line = preferred.height;
                spin.setSize(640, line);
                spin.doLayout();
                assertEquals(line, spin.getHeight());
                assertEquals(line, spin.getPreferredSize().height);
                assertEquals(spin.glyphLabel().getY(), spin.wordsLabel().getY());
                assertTrue(spin.wordsLabel().getWidth() > spin.wordsLabel().getPreferredSize().width);
                assertEquals(line, spin.getMaximumSize().height);
                assertTrue(spin.getMaximumSize().width > spin.getPreferredSize().width);
                ReasonSpinner thinking = new ReasonSpinner("thinking");
                thinking.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
                thinking.startSpin(new ReasonSpinner.Start() {
                    @Override
                    public long startedAtMs() {
                        return 0L;
                    }
                });
                String think = thinking.wordsLabel().getText();
                assertEquals("thinking 0:00", think);
                FontMetrics thinkMetrics = thinking.wordsLabel().getFontMetrics(thinking.wordsLabel().getFont());
                assertEquals(thinkMetrics.getHeight(), thinking.getPreferredSize().height);
                assertTrue(thinking.getPreferredSize().width >= thinkMetrics.stringWidth(think));
                assertTrue(thinking.getLayout() instanceof BorderLayout);
                assertFalse(thinking.getLayout() instanceof FlowLayout);
                Dimension thinkPreferred = thinking.getPreferredSize();
                thinking.setSize(640, thinkPreferred.height);
                thinking.doLayout();
                assertEquals(thinkPreferred.height, thinking.getHeight());
                assertEquals(thinking.glyphLabel().getY(), thinking.wordsLabel().getY());
                assertTrue(thinking.wordsLabel().getWidth() > thinking.wordsLabel().getPreferredSize().width);
                thinking.stopSpin();
            }
        });
        onEdt(new Runnable() {
            @Override
            public void run() {
                pane.rendering(false);
                assertFalse(pane.renderingOn());
            }
        });
    }

    /**
     * The test builds the shared panes {@code pt-own-a} and {@code pt-own-b}.
     * The test checks that the two rendering clusters are not the same object.
     * On the event thread the test turns rendering on for the first pane and checks that the second pane stays off.
     * On the event thread the test turns the first pane off and checks that both panes are off.
     * The test does not turn the second cluster on.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because waiting for the event thread can throw that failure.
     */
    @Test
    void eachGraphKeepsItsOwnRenderingSpinner() throws Exception {
        final GraphPane one = fixture("pt-own-a");
        final GraphPane two = fixture("pt-own-b");
        assertNotSame(one.renderingCluster(), two.renderingCluster());
        onEdt(new Runnable() {
            @Override
            public void run() {
                one.rendering(true);
                assertTrue(one.renderingOn());
                assertFalse(two.renderingOn());
            }
        });
        onEdt(new Runnable() {
            @Override
            public void run() {
                one.rendering(false);
                assertFalse(one.renderingOn());
                assertFalse(two.renderingOn());
            }
        });
    }

    /**
     * The method dispatches a press at {@code x0}, {@code y0}, then a drag and a release at {@code x1}, {@code y1}.
     * All three events share one timestamp, use button 1, and carry no modifiers.
     * The method does not set the picture size.
     *
     * @param picture The picture receives the three events.
     * @param x0 The x0 is the press x.
     * @param y0 The y0 is the press y.
     * @param x1 The x1 is the drag and release x.
     * @param y1 The y1 is the drag and release y.
     * @return The method returns nothing.
     */
    private static void drag(GraphPicture picture, int x0, int y0, int x1, int y1) {
        long when = System.currentTimeMillis();
        picture.dispatchEvent(new MouseEvent(
                picture, MouseEvent.MOUSE_PRESSED, when, 0, x0, y0, 1, false, MouseEvent.BUTTON1));
        picture.dispatchEvent(new MouseEvent(
                picture, MouseEvent.MOUSE_DRAGGED, when, 0, x1, y1, 1, false, MouseEvent.BUTTON1));
        picture.dispatchEvent(new MouseEvent(
                picture, MouseEvent.MOUSE_RELEASED, when, 0, x1, y1, 1, false, MouseEvent.BUTTON1));
    }

    /**
     * The test asks the desk for panes {@code g1-ada} on {@code canvas-ada} and {@code g1-grace} on {@code canvas-grace}.
     * The test checks that the panes are different objects, that the models are different objects, and that each conversation name is the name passed for that login.
     * The test does not give the two logins one model.
     *
     * @return The method returns nothing.
     */
    @Test
    void g1EachLoginKeepsItsOwnGraph() {
        GraphPane ada = GraphDesk.pane("g1-ada", "canvas-ada");
        GraphPane grace = GraphDesk.pane("g1-grace", "canvas-grace");
        assertNotSame(ada, grace);
        assertNotSame(ada.model(), grace.model());
        assertEquals("canvas-ada", ada.model().conversation());
        assertEquals("canvas-grace", grace.model().conversation());
    }

    /**
     * The test asks the desk for {@code g2-user} on {@code canvas-one} and asks again on {@code canvas-two}.
     * The test checks that both calls return the same pane and the same model, and that the conversation is still {@code canvas-one}.
     * The test does not build a second pane for that login.
     *
     * @return The method returns nothing.
     */
    @Test
    void g2SameLoginReturnsTheSamePane() {
        GraphPane first = GraphDesk.pane("g2-user", "canvas-one");
        GraphPane second = GraphDesk.pane("g2-user", "canvas-two");
        assertSame(first, second);
        assertSame(first.model(), second.model());
        assertEquals("canvas-one", first.model().conversation());
    }

    /**
     * The test asks the desk for a null username, an empty username, and a null username again, each with conversation {@code canvas}.
     * The test checks that every call returns null.
     * The test does not ask for a named login and it does not build a pane.
     *
     * @return The method returns nothing.
     */
    @Test
    void g3EmptyUsernameReturnsNothing() {
        assertNull(GraphDesk.pane(null, "canvas"));
        assertNull(GraphDesk.pane("", "canvas"));
        assertNull(GraphDesk.pane(null, "canvas"));
    }

    /**
     * The test lists {@code src/main/java/org/aetheris/lcarsgraph} and checks that the list is not empty.
     * For each file whose name ends with {@code .java}, the test reads the text and checks every trimmed line that starts with {@code import }.
     * Those import lines must not contain {@code AetherisNotebookPanel}, {@code org.casserole.app.ui.ssh}, {@code org.aetheris.swing}, {@code org.aetheris.vault}, {@code CellRecord}, {@code CellCard}, or {@code CanvasRecord}.
     * A file that is not Java is skipped. A line that is not an import is not checked.
     * The test does not edit the files.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because reading a source file can throw that failure.
     */
    @Test
    void g4GraphPackageDoesNotImportTheShell() throws Exception {
        File folder = new File("src/main/java/org/aetheris/lcarsgraph");
        File[] files = folder.listFiles();
        assertTrue(files != null && files.length > 0);
        for (File file : files) {
            if (!file.getName().endsWith(".java")) {
                continue;
            }
            String source = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            String[] lines = source.split("\n");
            for (String line : lines) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("import ")) {
                    continue;
                }
                assertFalse(trimmed.contains("AetherisNotebookPanel"), file.getName());
                assertFalse(trimmed.contains("org.casserole.app.ui.ssh"), file.getName());
                assertFalse(trimmed.contains("org.aetheris.swing"), file.getName());
                assertFalse(trimmed.contains("org.aetheris.vault"), file.getName());
                assertFalse(trimmed.contains("CellRecord"), file.getName());
                assertFalse(trimmed.contains("CellCard"), file.getName());
                assertFalse(trimmed.contains("CanvasRecord"), file.getName());
            }
        }
    }

    /**
     * The test checks that every current window is not visible.
     * The test reads each {@code .java} file under {@code src/main/java/org/aetheris/lcarsgraph}.
     * The test checks that the text does not contain {@code JFrame}, {@code JDialog}, or {@code JColorChooser}.
     * A file that is not Java is skipped.
     * The test does not open a window and it does not edit the files.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because reading a source file can throw that failure.
     */
    @Test
    void g5WindowStaysClosed() throws Exception {
        Window[] windows = Window.getWindows();
        for (Window window : windows) {
            assertFalse(window.isVisible());
        }
        File folder = new File("src/main/java/org/aetheris/lcarsgraph");
        File[] files = folder.listFiles();
        for (File file : files) {
            if (!file.getName().endsWith(".java")) {
                continue;
            }
            String source = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            assertFalse(source.contains("JFrame"), file.getName());
            assertFalse(source.contains("JDialog"), file.getName());
            assertFalse(source.contains("JColorChooser"), file.getName());
        }
    }

    /**
     * The method checks the small circle used on the later pages.
     * The method checks that {@code home} is a circle of diameter 32 whose fill is {@code 0xE4DED6}.
     * The method does not change the picture and it does not open a page.
     *
     * @param picture The picture is the graph being measured.
     * @return The method returns nothing.
     */
    private static void assertCircle(GraphPicture picture) {
        assertEquals("circle", picture.shape("home"));
        assertEquals(32, picture.diameter("home"));
        assertEquals(new Color(0xE4DED6), picture.fill("home"));
    }

    /**
     * The test builds the shared pane {@code pt-type} and sets the type size to 28.
     * The test checks 28 on the pane, on MODEL and RELOAD, on the zoom field, on the zoom label, on the minus and plus buttons, on the picture, and on the inspector.
     * The test sets the type size to 4.
     * The test checks the clamp 8 on the pane, on WHOLE, on the zoom field, on the picture, and on the inspector.
     * The test does not leave the type size at 4.
     *
     * @return The method returns nothing.
     */
    @Test
    void typeSizeReachesTheGraph() {
        GraphPane pane = fixture("pt-type");
        pane.typeSize(28);
        assertEquals(28, pane.typePoints());
        assertEquals(28, pane.strip().buttonPoints("MODEL"));
        assertEquals(28, pane.strip().buttonPoints("RELOAD"));
        assertEquals(28, zoomField(pane).getFont().getSize());
        assertEquals(28, ((JLabel) named(pane.strip(), "graph-zoom-label")).getFont().getSize());
        assertEquals(28, ((JButton) named(pane.strip(), "graph-zoom-minus")).getFont().getSize());
        assertEquals(28, ((JButton) named(pane.strip(), "graph-zoom-plus")).getFont().getSize());
        assertEquals(28, pane.picture().typePoints());
        assertEquals(28, pane.inspector().typePoints());
        pane.typeSize(4);
        assertEquals(8, pane.typePoints());
        assertEquals(8, pane.strip().buttonPoints("WHOLE"));
        assertEquals(8, zoomField(pane).getFont().getSize());
        assertEquals(8, pane.picture().typePoints());
        assertEquals(8, pane.inspector().typePoints());
    }

    /**
     * The test builds the shared pane {@code pt-reload}.
     * The test checks that RELOAD and STOP are visible and that each tip starts with that name.
     * The test presses STOP, then hears reload, then presses RELOAD.
     * The test checks that the heard runnable ran once.
     * The test opens page 1 and checks that RELOAD and MODEL are visible.
     * The STOP press happens before the listener and does not add a hit. The test does not press RELOAD a second time.
     *
     * @return The method returns nothing.
     */
    @Test
    void reloadSitsOnTheBar() {
        GraphPane pane = fixture("pt-reload");
        GraphStrip strip = pane.strip();
        assertTrue(strip.visible("RELOAD"));
        assertTrue(strip.tip("RELOAD").startsWith("RELOAD"));
        assertTrue(strip.visible("STOP"));
        assertTrue(strip.tip("STOP").startsWith("STOP"));
        strip.press("STOP");
        final int[] hits = new int[1];
        pane.hearReload(new Runnable() {
            @Override
            public void run() {
                hits[0]++;
            }
        });
        strip.press("RELOAD");
        assertEquals(1, hits[0]);
        pane.showPage(1);
        assertTrue(strip.visible("RELOAD"));
        assertTrue(strip.visible("MODEL"));
    }

    /**
     * The test builds the shared pane {@code pt-render}.
     * On the event thread the test turns rendering on and checks that it is on and that the rendering width is at least 80.
     * On the event thread the test turns rendering off and checks that it is off. That second call is in a finally.
     * The test does not leave rendering on.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because waiting for the event thread can throw that failure.
     */
    @Test
    void renderingShowsOnTheBar() throws Exception {
        final GraphPane pane = fixture("pt-render");
        try {
            onEdt(new Runnable() {
                @Override
                public void run() {
                    pane.rendering(true);
                    assertTrue(pane.renderingOn());
                    assertTrue(pane.renderingWide() >= 80);
                }
            });
        } finally {
            onEdt(new Runnable() {
                @Override
                public void run() {
                    pane.rendering(false);
                    assertFalse(pane.renderingOn());
                }
            });
        }
    }

    /**
     * The test builds the shared pane {@code pt-foot} and a panel.
     * On the event thread the test seats that panel as the foot and checks that the foot band is the panel, that the pane is its parent, and that the south layout slot is the panel.
     * The test seats the same panel again and checks that the parent is still the pane.
     * The test clears the foot with null and checks that the foot band is null and that the panel has no parent.
     * The test does not leave the panel attached.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because waiting for the event thread can throw that failure.
     */
    @Test
    void aFootSitsOnTheSouth() throws Exception {
        final GraphPane pane = fixture("pt-foot");
        final JPanel band = new JPanel();
        onEdt(new Runnable() {
            @Override
            public void run() {
                pane.foot(band);
                assertSame(band, pane.footBand());
                assertSame(pane, band.getParent());
                assertSame(band, ((BorderLayout) pane.getLayout()).getLayoutComponent(BorderLayout.SOUTH));
                pane.foot(band);
                assertSame(pane, band.getParent());
                pane.foot(null);
                assertNull(pane.footBand());
                assertNull(band.getParent());
            }
        });
    }

    /**
     * The test builds the shared pane {@code pt-bars} and checks page 12 and filter WHOLE.
     * The test checks that the north component is a panel whose center is the strip, and that the strip uses a border layout.
     * The test checks that the east of that north bar is a non-opaque panel with a border layout, that its north child exists, and that sizing the seat to 200 by 90 puts that child at y 0 with a positive height shorter than the seat.
     * The test checks that the bars, both rows, both fold buttons, and the fold line exist.
     * The test checks that the bars are visible, that the second row and the fold line are not, that both fold buttons read {@code v}, and that both are parented by the first row.
     * The test checks that both rows use a left flow layout with horizontal and vertical gaps of 4.
     * The first row holds WHOLE, REICHENBACH, MODEL, RELOAD, STOP, PALETTE, EVERYTHING, LAYERED, FORCE, and RADIAL. The second row does not hold those names.
     * The second row holds RESET LAYOUT, PIN, SPLIT, MERGE, REJECT, and PROMOTE. The first row does not hold those names.
     * WHOLE sits before RADIAL, and RADIAL sits before the tools fold. RELOAD sits before STOP, and STOP sits before PALETTE.
     * On the second row, RESET LAYOUT sits before the zoom panel, the zoom panel sits before the divider tip, and that tip sits before PIN. ZOOM IN and ZOOM OUT are absent.
     * The zoom panel is a left flow with horizontal gap 4 and vertical gap 0. Its children are Zoom, {@code -}, {@code 100}, and {@code +}.
     * The tools tip contains Zoom and does not contain ZOOM IN or ZOOM OUT. The divider tip is absent from the first row. PIN and RADIAL are visible. The bridge is not.
     * The test clicks the tools fold and checks that the second row is visible, the tools text is {@code ^}, and the page and filter are unchanged.
     * The test sizes the strip to 1400 by 160, lays it out, and checks that the second row sits at or below the bottom of the first row.
     * The test clicks the parent fold and checks that the bars hide, the line shows, the parent text is {@code ^}, and the parent moves onto the line. Page 12, filter WHOLE, and zoom 100 stay.
     * The test clicks the parent fold again and checks that the bars show, the line hides, the text is {@code v}, and the parent returns to the first row. The second row stays visible with tools text {@code ^}.
     * The test clicks the tools fold and checks that the second row hides and the tools text is {@code v}.
     * The test sets the type size to 16 and checks that size on both fold buttons, on WHOLE, and on every zoom child.
     * The test does not leave page 12 and it does not change the filter.
     *
     * @return The method returns nothing.
     */
    @Test
    void theGraphBarFoldsInTwoRows() {
        GraphPane pane = fixture("pt-bars");
        assertEquals(12, pane.page());
        assertEquals("WHOLE", pane.filter());
        JPanel north = (JPanel) pane.getComponent(0);
        BorderLayout northLayout = (BorderLayout) north.getLayout();
        GraphStrip strip = pane.strip();
        assertSame(strip, northLayout.getLayoutComponent(BorderLayout.CENTER));
        assertTrue(strip.getLayout() instanceof BorderLayout);
        Component east = northLayout.getLayoutComponent(BorderLayout.EAST);
        assertTrue(east instanceof JPanel);
        JPanel markSeat = (JPanel) east;
        assertFalse(markSeat.isOpaque());
        assertTrue(markSeat.getLayout() instanceof BorderLayout);
        Component mark = ((BorderLayout) markSeat.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        assertTrue(mark != null);
        markSeat.setSize(200, 90);
        markSeat.doLayout();
        assertEquals(0, mark.getY());
        assertTrue(mark.getHeight() > 0);
        assertTrue(mark.getHeight() < markSeat.getHeight());
        JPanel bars = (JPanel) named(strip, "graph-bars");
        JPanel bb1 = (JPanel) named(strip, "graph-bb1");
        JPanel bb2 = (JPanel) named(strip, "graph-bb2");
        JButton parent = (JButton) named(strip, "graph-bb1-fold");
        JButton tools = (JButton) named(strip, "graph-bb2-fold");
        JPanel line = (JPanel) named(strip, "graph-bb1-fold-line");
        assertTrue(bars != null);
        assertTrue(bb1 != null);
        assertTrue(bb2 != null);
        assertTrue(parent != null);
        assertTrue(tools != null);
        assertTrue(line != null);
        assertTrue(bars.isVisible());
        assertFalse(bb2.isVisible());
        assertFalse(line.isVisible());
        assertEquals("v", parent.getText());
        assertEquals("v", tools.getText());
        assertSame(bb1, parent.getParent());
        assertSame(bb1, tools.getParent());
        FlowLayout lead = (FlowLayout) bb1.getLayout();
        FlowLayout rest = (FlowLayout) bb2.getLayout();
        assertEquals(FlowLayout.LEFT, lead.getAlignment());
        assertEquals(4, lead.getHgap());
        assertEquals(4, lead.getVgap());
        assertEquals(FlowLayout.LEFT, rest.getAlignment());
        assertEquals(4, rest.getHgap());
        assertEquals(4, rest.getVgap());
        String[] first = {
            "WHOLE", "REICHENBACH", "MODEL", "RELOAD", "STOP", "PALETTE",
            "EVERYTHING", "LAYERED", "FORCE", "RADIAL"
        };
        String[] second = {
            "RESET LAYOUT",
            "PIN", "SPLIT", "MERGE", "REJECT", "PROMOTE"
        };
        for (String name : first) {
            assertTrue(indexOfText(bb1, name) >= 0, name);
            assertEquals(-1, indexOfText(bb2, name), name);
        }
        for (String name : second) {
            assertTrue(indexOfText(bb2, name) >= 0, name);
            assertEquals(-1, indexOfText(bb1, name), name);
        }
        int whole = indexOfText(bb1, "WHOLE");
        int radial = indexOfText(bb1, "RADIAL");
        int toolsAt = indexOfName(bb1, "graph-bb2-fold");
        assertTrue(whole < radial);
        assertTrue(radial < toolsAt);
        assertTrue(indexOfText(bb1, "RELOAD") < indexOfText(bb1, "STOP"));
        assertTrue(indexOfText(bb1, "STOP") < indexOfText(bb1, "PALETTE"));
        int resetAt = indexOfText(bb2, "RESET LAYOUT");
        int zoomAt = indexOfName(bb2, "graph-zoom");
        int bridgeAt = indexOfTip(bb2, "Divider. The mark separates the layout icons from the act buttons.");
        assertTrue(resetAt < zoomAt);
        assertTrue(zoomAt < bridgeAt);
        assertTrue(bridgeAt < indexOfText(bb2, "PIN"));
        assertEquals(-1, indexOfText(bb2, "ZOOM IN"));
        assertEquals(-1, indexOfText(bb2, "ZOOM OUT"));
        JPanel zoom = (JPanel) named(bb2, "graph-zoom");
        FlowLayout zoomLead = (FlowLayout) zoom.getLayout();
        assertEquals(FlowLayout.LEFT, zoomLead.getAlignment());
        assertEquals(4, zoomLead.getHgap());
        assertEquals(0, zoomLead.getVgap());
        assertEquals("Zoom", ((JLabel) zoom.getComponent(0)).getText());
        assertEquals("-", ((JButton) zoom.getComponent(1)).getText());
        assertEquals("100", ((JTextField) zoom.getComponent(2)).getText());
        assertEquals("+", ((JButton) zoom.getComponent(3)).getText());
        assertTrue(tools.getToolTipText().contains("Zoom"));
        assertFalse(tools.getToolTipText().contains("ZOOM IN"));
        assertFalse(tools.getToolTipText().contains("ZOOM OUT"));
        assertEquals(-1, indexOfTip(bb1, "Divider. The mark separates the layout icons from the act buttons."));
        assertTrue(strip.visible("PIN"));
        assertTrue(strip.visible("RADIAL"));
        assertFalse(strip.bridgeVisible());
        tools.doClick();
        assertTrue(bb2.isVisible());
        assertEquals("^", tools.getText());
        assertEquals(12, pane.page());
        assertEquals("WHOLE", pane.filter());
        strip.setSize(1400, 160);
        layoutTree(strip);
        assertTrue(bb2.getY() >= bb1.getY() + bb1.getHeight() - 1);
        parent.doClick();
        assertFalse(bars.isVisible());
        assertTrue(line.isVisible());
        assertEquals("^", parent.getText());
        assertSame(line, parent.getParent());
        assertEquals(12, pane.page());
        assertEquals("WHOLE", pane.filter());
        assertEquals(100, pane.picture().zoomPercent());
        parent.doClick();
        assertTrue(bars.isVisible());
        assertFalse(line.isVisible());
        assertEquals("v", parent.getText());
        assertSame(bb1, parent.getParent());
        assertTrue(bb2.isVisible());
        assertEquals("^", tools.getText());
        tools.doClick();
        assertFalse(bb2.isVisible());
        assertEquals("v", tools.getText());
        pane.typeSize(16);
        assertEquals(16, parent.getFont().getSize());
        assertEquals(16, tools.getFont().getSize());
        assertEquals(16, strip.buttonPoints("WHOLE"));
        assertEquals(16, ((JTextField) zoom.getComponent(2)).getFont().getSize());
        assertEquals(16, ((JLabel) zoom.getComponent(0)).getFont().getSize());
        assertEquals(16, ((JButton) zoom.getComponent(1)).getFont().getSize());
        assertEquals(16, ((JButton) zoom.getComponent(3)).getFont().getSize());
    }

    /**
     * The test builds the shared pane {@code pt-focus}, opens page 12, and links the word {@code home} from {@code house} to {@code lane}.
     * The test records the layout x of {@code house}.
     * On the event thread the test presses and releases button 1 at the {@code house} screen seat with click count 2, and records the page and the zoom.
     * The test checks focus {@code house}, page 12, zoom 100, field 100, and that {@code house}, {@code home}, {@code bird}, and {@code lane} are shown.
     * The test checks that {@code home} is a chip, {@code house} is an intent, FORCE is visible, the inspector names contain {@code lane}, and the layout x of {@code house} is unchanged.
     * The test focuses {@code bird} and checks that {@code bird} and {@code house} are shown and that {@code home} and {@code lane} are not.
     * The test presses FORCE and checks focus {@code bird}, page 12, layout name force, zoom 100, and the same layout x.
     * The test presses EVERYTHING and checks a null focus, {@code lane} and {@code home} shown, page 12, layout name force, zoom 100, field 100, and the same layout x.
     * A second EVERYTHING checks page 10 and a null focus. FORCE then checks page 12, layout name force, a null focus, and zoom 100.
     * The test opens page 11, records the layout x, focuses {@code house}, presses FORCE, and checks focus {@code house}, page 12, layout name force, and zoom 100.
     * EVERYTHING then checks a null focus, page 11, layout name layered, the recorded layout x, and zoom 100.
     * The test sets the zoom to 150, focuses {@code house}, and checks focus {@code house}, zoom 150, field 150, and that {@code house}, {@code home}, and {@code lane} are shown.
     * EVERYTHING then checks a null focus, page 11, layout name layered, zoom 150, and field 150.
     * The double-click does not change the layout x of {@code house}. The later focus does not clear the zoom of 150.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because waiting for the event thread can throw that failure.
     */
    @Test
    void aDoubleClickFocusesTheIntentAndItsChildren() throws Exception {
        final GraphPane pane = fixture("pt-focus");
        pane.showPage(12);
        pane.model().linkWord("home", "house", "lane");
        final GraphPicture picture = pane.picture();
        final int seat = pane.layoutX("house");
        final int[] center = new int[2];
        onEdt(new Runnable() {
            @Override
            public void run() {
                int x = picture.screen(picture.spotX("house"));
                int y = picture.screen(picture.spotY("house"));
                long when = System.currentTimeMillis();
                picture.dispatchEvent(new MouseEvent(
                        picture, MouseEvent.MOUSE_PRESSED, when, 0, x, y, 2, false, MouseEvent.BUTTON1));
                picture.dispatchEvent(new MouseEvent(
                        picture, MouseEvent.MOUSE_RELEASED, when, 0, x, y, 2, false, MouseEvent.BUTTON1));
                center[0] = pane.page();
                center[1] = picture.zoomPercent();
            }
        });
        assertEquals("house", pane.focusId());
        assertEquals(12, center[0]);
        assertEquals(100, center[1]);
        assertEquals("100", zoomField(pane).getText());
        assertTrue(pane.shown("house"));
        assertTrue(pane.shown("home"));
        assertTrue(pane.shown("bird"));
        assertTrue(pane.shown("lane"));
        assertEquals("chip", picture.shape("home"));
        assertEquals("intent", picture.shape("house"));
        assertTrue(pane.strip().visible("FORCE"));
        assertTrue(pane.inspector().names().contains("lane"));
        assertEquals(seat, pane.layoutX("house"));
        pane.focusIntent("bird");
        assertEquals("bird", pane.focusId());
        assertTrue(pane.shown("bird"));
        assertTrue(pane.shown("house"));
        assertFalse(pane.shown("home"));
        assertFalse(pane.shown("lane"));
        pane.strip().press("FORCE");
        assertEquals("bird", pane.focusId());
        assertEquals(12, pane.page());
        assertEquals("force", pane.layoutName());
        assertEquals(100, picture.zoomPercent());
        assertEquals(seat, pane.layoutX("house"));
        pane.strip().press("EVERYTHING");
        assertNull(pane.focusId());
        assertTrue(pane.shown("lane"));
        assertTrue(pane.shown("home"));
        assertEquals(12, pane.page());
        assertEquals("force", pane.layoutName());
        assertEquals(seat, pane.layoutX("house"));
        assertEquals(100, picture.zoomPercent());
        assertEquals("100", zoomField(pane).getText());
        pane.strip().press("EVERYTHING");
        assertEquals(10, pane.page());
        assertNull(pane.focusId());
        pane.strip().press("FORCE");
        assertEquals(12, pane.page());
        assertEquals("force", pane.layoutName());
        assertNull(pane.focusId());
        assertEquals(100, picture.zoomPercent());
        pane.showPage(11);
        final int layered = pane.layoutX("house");
        pane.focusIntent("house");
        pane.strip().press("FORCE");
        assertEquals("house", pane.focusId());
        assertEquals(12, pane.page());
        assertEquals("force", pane.layoutName());
        assertEquals(100, picture.zoomPercent());
        pane.strip().press("EVERYTHING");
        assertNull(pane.focusId());
        assertEquals(11, pane.page());
        assertEquals("layered", pane.layoutName());
        assertEquals(layered, pane.layoutX("house"));
        assertEquals(100, picture.zoomPercent());
        pane.picture().seatZoom(150);
        pane.focusIntent("house");
        assertEquals("house", pane.focusId());
        assertEquals(150, picture.zoomPercent());
        assertEquals("150", zoomField(pane).getText());
        assertTrue(pane.shown("house"));
        assertTrue(pane.shown("home"));
        assertTrue(pane.shown("lane"));
        pane.strip().press("EVERYTHING");
        assertNull(pane.focusId());
        assertEquals(11, pane.page());
        assertEquals("layered", pane.layoutName());
        assertEquals(150, picture.zoomPercent());
        assertEquals("150", zoomField(pane).getText());
    }

    /**
     * The test builds a pane for {@code ft-ring} on conversation {@code conversation}, adds intent {@code mark}, and opens page 1.
     * The test checks that {@code mark} is an intent of diameter 48.
     * The test paints the picture and checks that the center pixel is near {@code 0x121212} or {@code 0x0C0C0C}, that the band inside the ring is closer to {@code 0x6B93FF} than to {@code 0x121212}, and that a pixel outside the ring is closer to {@code 0x121212} than to {@code 0x6B93FF}.
     * The test gives {@code mark} the word {@code home}, opens page 12, and opens page 1 again.
     * The test checks that {@code home} is a chip and that its painted center is closer to {@code 0x6B93FF} than to {@code 0x121212}.
     * The test does not pin {@code mark} and it does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void anIntentWearsAHollowRing() {
        GraphPane pane = GraphDesk.pane("ft-ring", "conversation");
        pane.model().addIntent("mark");
        pane.showPage(1);
        GraphPicture picture = pane.picture();
        assertEquals("intent", picture.shape("mark"));
        assertEquals(48, picture.diameter("mark"));
        BufferedImage image = paintOf(picture);
        int markX = picture.spotX("mark");
        int markY = picture.spotY("mark");
        int radius = picture.width("mark") / 2;
        int hole = image.getRGB(picture.screen(markX), picture.screen(markY));
        int band = image.getRGB(picture.screen(markX - (radius - 6)), picture.screen(markY));
        int outside = image.getRGB(picture.screen(markX - radius - 8), picture.screen(markY));
        assertTrue(near(hole, 0x121212) || near(hole, 0x0C0C0C), hex(hole));
        assertTrue(dist(band, 0x6B93FF) < dist(band, 0x121212), hex(band));
        assertTrue(dist(outside, 0x121212) < dist(outside, 0x6B93FF), hex(outside));
        pane.model().takeWords("mark", "home");
        pane.showPage(12);
        pane.showPage(1);
        assertEquals("chip", picture.shape("home"));
        BufferedImage chips = paintOf(picture);
        int chip = chips.getRGB(picture.screen(picture.spotX("home")), picture.screen(picture.spotY("home")));
        assertTrue(dist(chip, 0x6B93FF) < dist(chip, 0x121212), hex(chip));
    }

    /**
     * The test builds a pane for {@code ft-stone}, adds {@code mark}, gives it the words {@code home kiln}, and opens page 1.
     * The test checks that {@code home} and {@code kiln} are chips, that the fill and stroke of {@code home} are both {@code 0x6B93FF}, and that the chip is 88 by 50.
     * The test paints the chip and checks that the center is closer to {@code 0x6B93FF} than to {@code 0x121212}, and that a pixel up and left is brighter than a pixel down and right.
     * The test opens page 12 and checks that {@code home} is a circle of diameter 32.
     * The test paints again and checks the same center and brightness relation on the circle, that {@code mark} is still an intent, and that the center of {@code mark} is near {@code 0x121212} or {@code 0x0C0C0C}.
     * The test does not change the intent shape of {@code mark}.
     *
     * @return The method returns nothing.
     */
    @Test
    void aMeatWordWearsASolidStone() {
        GraphPane pane = GraphDesk.pane("ft-stone", "conversation");
        pane.model().addIntent("mark");
        pane.model().takeWords("mark", "home kiln");
        pane.showPage(1);
        GraphPicture picture = pane.picture();
        assertEquals("chip", picture.shape("home"));
        assertEquals("chip", picture.shape("kiln"));
        assertEquals(new Color(0x6B93FF), picture.fill("home"));
        assertEquals(picture.fill("home"), picture.stroke("home"));
        assertEquals(88, picture.width("home"));
        assertEquals(50, picture.height("home"));
        BufferedImage chips = paintOf(picture);
        int cx = picture.spotX("home");
        int cy = picture.spotY("home");
        int body = chips.getRGB(picture.screen(cx), picture.screen(cy));
        int lit = chips.getRGB(picture.screen(cx - 6), picture.screen(cy - 3));
        int shade = chips.getRGB(picture.screen(cx + 6), picture.screen(cy + 3));
        assertTrue(dist(body, 0x6B93FF) < dist(body, 0x121212), hex(body));
        assertTrue(lum(lit) > lum(shade), hex(lit) + " " + hex(shade));
        pane.showPage(12);
        assertEquals("circle", picture.shape("home"));
        assertEquals(32, picture.diameter("home"));
        BufferedImage beads = paintOf(picture);
        int bx = picture.spotX("home");
        int by = picture.spotY("home");
        int core = beads.getRGB(picture.screen(bx), picture.screen(by));
        int up = beads.getRGB(picture.screen(bx - 3), picture.screen(by - 3));
        int down = beads.getRGB(picture.screen(bx + 3), picture.screen(by + 3));
        assertTrue(dist(core, 0x6B93FF) < dist(core, 0x121212), hex(core));
        assertTrue(lum(up) > lum(down), hex(up) + " " + hex(down));
        assertEquals("intent", picture.shape("mark"));
        int hole = beads.getRGB(picture.screen(picture.spotX("mark")), picture.screen(picture.spotY("mark")));
        assertTrue(near(hole, 0x121212) || near(hole, 0x0C0C0C), hex(hole));
    }

    /**
     * The test builds a pane for {@code ft-join}, adds {@code mark} and {@code kiln}, gives them {@code home}, {@code clay}, and {@code shared}, and links {@code shared} between {@code mark} and {@code kiln}.
     * The test opens page 1 and checks fill {@code 0x6B93FF} on {@code home}, {@code 0xE879F9} on {@code clay}, and {@code 0xFFC14D} on {@code shared}, with the shared stroke equal to that fill and the chip 88 by 50.
     * The test opens page 12, opens page 1, and paints.
     * The test checks that the shared pixel is closer to {@code 0xFFC14D} than to {@code 0x6B93FF} or {@code 0x121212}, and that the home pixel is closer to {@code 0x6B93FF} than to {@code 0xFFC14D}.
     * The test does not give {@code home} the join fill.
     *
     * @return The method returns nothing.
     */
    @Test
    void aJoinedMeatWordWearsTheJoinColor() {
        GraphPane pane = GraphDesk.pane("ft-join", "conversation");
        pane.model().addIntent("mark");
        pane.model().addIntent("kiln");
        pane.model().takeWords("mark", "home");
        pane.model().takeWords("kiln", "clay");
        pane.model().takeWords("mark", "shared");
        pane.model().linkWord("shared", "mark", "kiln");
        pane.showPage(1);
        GraphPicture picture = pane.picture();
        assertEquals(new Color(0x6B93FF), picture.fill("home"));
        assertEquals(new Color(0xE879F9), picture.fill("clay"));
        assertEquals(new Color(0xFFC14D), picture.fill("shared"));
        assertEquals(picture.fill("shared"), picture.stroke("shared"));
        assertEquals(88, picture.width("shared"));
        assertEquals(50, picture.height("shared"));
        pane.showPage(12);
        pane.showPage(1);
        BufferedImage chips = paintOf(picture);
        int shared = chips.getRGB(picture.screen(picture.spotX("shared")), picture.screen(picture.spotY("shared")));
        int home = chips.getRGB(picture.screen(picture.spotX("home")), picture.screen(picture.spotY("home")));
        assertTrue(dist(shared, 0xFFC14D) < dist(shared, 0x6B93FF), hex(shared));
        assertTrue(dist(shared, 0xFFC14D) < dist(shared, 0x121212), hex(shared));
        assertTrue(dist(home, 0x6B93FF) < dist(home, 0xFFC14D), hex(home));
    }

    /**
     * The test builds the shared pane {@code ft-cluster}, opens page 12, and links {@code home} from {@code house} to {@code lane}.
     * The test nudges {@code bird} by 900, 0 and {@code lane} by 0, 900, and records the layout seats.
     * The test checks that the layout distance from {@code house} to {@code bird} and from {@code house} to {@code lane} is greater than 800 squared.
     * The test focuses {@code house} and checks that the layout x of {@code bird}, {@code lane}, and {@code house} is unchanged.
     * The test checks that the picture spots of {@code bird} and {@code lane} sit inside 400 of {@code house} and outside 70, and that {@code bird} and {@code lane} stay outside 70 of each other.
     * The test checks that the spot gap from {@code house} to {@code home} matches the layout gap.
     * The test paints and checks that a pixel 18 left of the {@code bird} spot is farther than 800 from {@code 0x121212}.
     * The test shifts the close seat of {@code bird} by 48, 0 and checks that every recorded layout x stays, that the {@code bird} spot moved by 48, and that the {@code lane} spot stayed.
     * The test focuses {@code lane} and checks that the shifted {@code bird} spot and the layout x values stay.
     * The test presses EVERYTHING and checks a null focus, the same layout x values, and picture gaps that match the layout gaps.
     * The focus does not write a new layout seat.
     *
     * @return The method returns nothing.
     */
    @Test
    void aFocusedDoorSitsNearTheIntent() {
        GraphPane pane = fixture("ft-cluster");
        pane.showPage(12);
        pane.model().linkWord("home", "house", "lane");
        pane.nudge("bird", 900, 0);
        pane.nudge("lane", 0, 900);
        int houseX = pane.layoutX("house");
        int houseY = pane.layoutY("house");
        int birdX = pane.layoutX("bird");
        int birdY = pane.layoutY("bird");
        int laneX = pane.layoutX("lane");
        int laneY = pane.layoutY("lane");
        int homeX = pane.layoutX("home");
        int homeY = pane.layoutY("home");
        int layoutBird = span(birdX - houseX, birdY - houseY);
        int layoutLane = span(laneX - houseX, laneY - houseY);
        assertTrue(layoutBird > 800 * 800);
        assertTrue(layoutLane > 800 * 800);
        pane.focusIntent("house");
        GraphPicture picture = pane.picture();
        assertEquals(birdX, pane.layoutX("bird"));
        assertEquals(laneX, pane.layoutX("lane"));
        assertEquals(houseX, pane.layoutX("house"));
        int hx = picture.spotX("house");
        int hy = picture.spotY("house");
        int bx = picture.spotX("bird");
        int by = picture.spotY("bird");
        int lx = picture.spotX("lane");
        int ly = picture.spotY("lane");
        int nearBird = span(bx - hx, by - hy);
        int nearLane = span(lx - hx, ly - hy);
        assertTrue(nearBird < 400 * 400);
        assertTrue(nearLane < 400 * 400);
        assertTrue(nearBird > 70 * 70);
        assertTrue(nearLane > 70 * 70);
        assertTrue(span(bx - lx, by - ly) > 70 * 70);
        assertEquals(homeX - houseX, picture.spotX("home") - hx);
        assertEquals(homeY - houseY, picture.spotY("home") - hy);
        BufferedImage image = paintOf(picture);
        int drawnX = picture.spotX("bird");
        int drawnY = picture.spotY("bird");
        int zy = picture.screen(drawnY);
        int bandX = picture.screen(drawnX - 18);
        assertTrue(bandX >= 0 && zy >= 0 && bandX < image.getWidth() && zy < image.getHeight(),
                bandX + "," + zy + " in " + image.getWidth() + "x" + image.getHeight());
        int band = image.getRGB(bandX, zy);
        assertTrue(dist(band, 0x121212) > 800, hex(band));
        int laneSpot = picture.spotX("lane");
        picture.shiftClose("bird", 48, 0);
        assertEquals(birdX, pane.layoutX("bird"));
        assertEquals(laneX, pane.layoutX("lane"));
        assertEquals(houseX, pane.layoutX("house"));
        assertEquals(homeX, pane.layoutX("home"));
        assertEquals(drawnX + 48, picture.spotX("bird"));
        assertEquals(laneSpot, picture.spotX("lane"));
        pane.focusIntent("lane");
        assertEquals(drawnX + 48, picture.spotX("bird"));
        assertEquals(birdX, pane.layoutX("bird"));
        assertEquals(laneX, pane.layoutX("lane"));
        pane.strip().press("EVERYTHING");
        assertNull(pane.focusId());
        assertEquals(birdX, pane.layoutX("bird"));
        assertEquals(laneX, pane.layoutX("lane"));
        assertEquals(pane.layoutX("bird") - pane.layoutX("house"), picture.spotX("bird") - picture.spotX("house"));
        assertEquals(pane.layoutY("lane") - pane.layoutY("house"), picture.spotY("lane") - picture.spotY("house"));
    }

    /**
     * The method squares the two distances and adds those squares.
     * The method does not change {@code dx} or {@code dy}.
     *
     * @param dx The dx is the horizontal distance.
     * @param dy The dy is the vertical distance.
     * @return The method returns the sum of the squares.
     */
    private static int span(int dx, int dy) {
        return dx * dx + dy * dy;
    }

    /**
     * The method reads the preferred size, sets the picture to that size, and paints into a new RGB image.
     * The method disposes the graphics.
     * The method does not change the preferred size.
     *
     * @param picture The picture is the component that is painted.
     * @return The method returns the painted image.
     */
    private static BufferedImage paintOf(GraphPicture picture) {
        Dimension size = picture.getPreferredSize();
        picture.setSize(size);
        BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            picture.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    /**
     * The method asks {@code dist} for the squared channel distance.
     * The method does not change {@code rgb} or {@code ink}.
     *
     * @param rgb The rgb is the pixel.
     * @param ink The ink is the color being compared.
     * @return The method returns true when that distance is below 48.
     */
    private static boolean near(int rgb, int ink) {
        return dist(rgb, ink) < 48;
    }

    /**
     * The method splits {@code rgb} into red, green, and blue.
     * The method does not change {@code rgb}.
     *
     * @param rgb The rgb is the pixel.
     * @return The method returns red times 3, plus green times 6, plus blue.
     */
    private static int lum(int rgb) {
        int red = (rgb >> 16) & 255;
        int green = (rgb >> 8) & 255;
        int blue = rgb & 255;
        return red * 3 + green * 6 + blue;
    }

    /**
     * The method subtracts each channel of {@code ink} from the same channel of {@code rgb}.
     * The method does not change either color.
     *
     * @param rgb The rgb is the first color.
     * @param ink The ink is the second color.
     * @return The method returns the sum of the squared channel differences.
     */
    private static int dist(int rgb, int ink) {
        int dr = ((rgb >> 16) & 255) - ((ink >> 16) & 255);
        int dg = ((rgb >> 8) & 255) - ((ink >> 8) & 255);
        int db = (rgb & 255) - (ink & 255);
        return dr * dr + dg * dg + db * db;
    }

    /**
     * The method masks {@code rgb} with {@code 0xFFFFFF} and formats that value as hex.
     * The method does not change {@code rgb}.
     *
     * @param rgb The rgb is the pixel.
     * @return The method returns that hex text.
     */
    private static String hex(int rgb) {
        return Integer.toHexString(rgb & 0xFFFFFF);
    }

    /**
     * The method starts from 8 by 8 and grows each side to the preferred size when that size is larger.
     * The method sets the button to that size, paints it into an RGB image, and disposes the graphics.
     * The method does not change the button text.
     *
     * @param button The button is the component that is painted.
     * @return The method returns the painted image.
     */
    private static BufferedImage plate(JButton button) {
        Dimension size = button.getPreferredSize();
        int width = 8;
        int height = 8;
        if (size != null) {
            if (size.width > width) {
                width = size.width;
            }
            if (size.height > height) {
                height = size.height;
            }
        }
        button.setSize(width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            button.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    /**
     * The method paints {@code button} through {@code plate}.
     * The method reads the pixel at half the image width and y 2, and masks it with {@code 0xFFFFFF}.
     * The size change is the one {@code plate} makes. The method does not change the button text.
     *
     * @param button The button is the component that is painted.
     * @return The method returns that pixel.
     */
    private static int fillPixel(JButton button) {
        BufferedImage image = plate(button);
        return image.getRGB(image.getWidth() / 2, 2) & 0xFFFFFF;
    }

    /**
     * The method paints {@code button} through {@code plate}.
     * The method scans pixels inset by 2 from each edge.
     * The method returns true at the first pixel whose red, green, and blue are all at least 250.
     * The method returns false when no such pixel is present. It does not change the button text.
     *
     * @param button The button is the component that is painted.
     * @return The method returns whether a white pixel was found.
     */
    private static boolean wearsWhite(JButton button) {
        BufferedImage image = plate(button);
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 2; y < height - 2; y++) {
            for (int x = 2; x < width - 2; x++) {
                int rgb = image.getRGB(x, y) & 0xFFFFFF;
                int red = (rgb >> 16) & 255;
                int green = (rgb >> 8) & 255;
                int blue = rgb & 255;
                if (red >= 250 && green >= 250 && blue >= 250) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The method returns {@code root} when {@code root} is a button whose text is {@code text}.
     * When {@code root} is a container, the method searches each child in order and returns the first match.
     * A component that is neither that button nor a container adds no children.
     * The method does not change the tree.
     *
     * @param root The root is the component where the search starts.
     * @param text The text is the button label.
     * @return The method returns the matching button, or null when none is found.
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

    /**
     * The method looks up {@code graph-zoom-field} under the strip of {@code pane}.
     * The method does not change the field text.
     *
     * @param pane The pane is the graph whose strip holds the field.
     * @return The method returns that field.
     */
    private static JTextField zoomField(GraphPane pane) {
        return (JTextField) named(pane.strip(), "graph-zoom-field");
    }

    /**
     * The method clicks the button named {@code graph-zoom-plus}.
     * The method does not type into the zoom field.
     *
     * @param pane The pane is the graph whose strip holds the button.
     * @return The method returns nothing.
     */
    private static void zoomIn(GraphPane pane) {
        ((JButton) named(pane.strip(), "graph-zoom-plus")).doClick();
    }

    /**
     * The method clicks the button named {@code graph-zoom-minus}.
     * The method does not type into the zoom field.
     *
     * @param pane The pane is the graph whose strip holds the button.
     * @return The method returns nothing.
     */
    private static void zoomOut(GraphPane pane) {
        ((JButton) named(pane.strip(), "graph-zoom-minus")).doClick();
    }

    /**
     * The method returns {@code root} when its name is {@code name}.
     * When {@code root} is a container, the method searches each child in order and returns the first match.
     * A component that is not a container adds no children.
     * The method does not change the tree.
     *
     * @param root The root is the component where the search starts.
     * @param name The name is the component name.
     * @return The method returns the matching component, or null when none is found.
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
     * The method walks the direct children of {@code row}.
     * The method returns the index of the first button whose text is {@code text}.
     * The method returns -1 when no such button is a direct child.
     * The method does not search nested components and it does not change {@code row}.
     *
     * @param row The row is the container whose direct children are scanned.
     * @param text The text is the button label.
     * @return The method returns that index, or -1.
     */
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

    /**
     * The method walks the direct children of {@code row}.
     * The method returns the index of the first child whose component name is {@code name}.
     * The method returns -1 when no direct child has that name.
     * The method does not search nested components and it does not change {@code row}.
     *
     * @param row The row is the container whose direct children are scanned.
     * @param name The name is the component name.
     * @return The method returns that index, or -1.
     */
    private static int indexOfName(Container row, String name) {
        int count = row.getComponentCount();
        for (int i = 0; i < count; i++) {
            if (name.equals(row.getComponent(i).getName())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The method walks the direct children of {@code row}.
     * The method returns the index of the first {@link javax.swing.JComponent} whose tip text is {@code tip}.
     * The method returns -1 when no direct child has that tip.
     * The method does not search nested components and it does not change {@code row}.
     *
     * @param row The row is the container whose direct children are scanned.
     * @param tip The tip is the tooltip text.
     * @return The method returns that index, or -1.
     */
    private static int indexOfTip(Container row, String tip) {
        int count = row.getComponentCount();
        for (int i = 0; i < count; i++) {
            Component child = row.getComponent(i);
            if (child instanceof JComponent && tip.equals(((JComponent) child).getToolTipText())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The method returns at once when {@code component} is not a container.
     * Otherwise the method calls {@code doLayout} and then lays out each direct child.
     * The method does not set a size.
     *
     * @param component The component is the root of the layout walk.
     * @return The method returns nothing.
     */
    private static void layoutTree(Component component) {
        if (!(component instanceof Container)) {
            return;
        }
        Container box = (Container) component;
        box.doLayout();
        int count = box.getComponentCount();
        for (int i = 0; i < count; i++) {
            layoutTree(box.getComponent(i));
        }
    }

    /**
     * When the caller is already on the dispatch thread, the method runs {@code work} and returns.
     * Otherwise the method waits until the event thread has run {@code work}.
     * The method does not replace {@code work}.
     *
     * @param work The work is the runnable to run on the event thread.
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because waiting for the event thread can throw that failure.
     */
    private static void onEdt(Runnable work) throws Exception {
        if (EventQueue.isDispatchThread()) {
            work.run();
            return;
        }
        SwingUtilities.invokeAndWait(work);
    }

    /**
     * The test builds the shared pane {@code ft-floor}, opens page 12, selects {@code house}, and nudges {@code bird} by 900, 0.
     * The test checks that {@code bird} and {@code lane} are intents, that {@code home} is a circle, that {@code house} is wider than {@code lane}, and that {@code bird} is wider than the intent dot.
     * The test reads the house seat, opens page 11, and checks that {@code bird} is an intent and {@code home} is a circle.
     * The test opens page 13 and checks that {@code lane} is an intent and {@code home} is a circle.
     * The test reads the house seat again, sets the zoom to 150, and checks that the seat is unchanged, that {@code house} is wider than {@code lane}, and that the scaled width of {@code lane} is at least 32.
     * The test sets the zoom to 25 and checks that the seat is unchanged, that the scaled widths of {@code bird} and {@code lane} are at least 32, and that the scaled {@code home} is 25 by 25.
     * The test sets the zoom to 100, opens page 1, sets the zoom to 25, and checks scaled {@code home} width 44 and height 25.
     * The test sets the zoom to 100 and checks that {@code home} is 88 by 50, that {@code house} is an intent, and that the scaled width of {@code house} is at least 32.
     * The zoom changes do not move the recorded house seat.
     *
     * @return The method returns nothing.
     */
    @Test
    void aLayoutKeepsALegibleNode() {
        GraphPane pane = fixture("ft-floor");
        pane.showPage(12);
        pane.select("house");
        pane.nudge("bird", 900, 0);
        GraphPicture picture = pane.picture();
        assertEquals("intent", picture.shape("bird"));
        assertEquals("intent", picture.shape("lane"));
        assertEquals("circle", picture.shape("home"));
        assertTrue(picture.diameter("house") > picture.diameter("lane"));
        assertTrue(picture.diameter("bird") > picture.intentDot());
        int houseX = pane.layoutX("house");
        int houseY = pane.layoutY("house");
        pane.showPage(11);
        assertEquals("intent", picture.shape("bird"));
        assertEquals("circle", picture.shape("home"));
        pane.showPage(13);
        assertEquals("intent", picture.shape("lane"));
        assertEquals("circle", picture.shape("home"));
        houseX = pane.layoutX("house");
        houseY = pane.layoutY("house");
        picture.seatZoom(150);
        assertEquals(houseX, pane.layoutX("house"));
        assertEquals(houseY, pane.layoutY("house"));
        assertTrue(picture.width("house") > picture.width("lane"));
        assertTrue(picture.width("lane") * picture.zoomPercent() / GraphPicture.ZOOM_BASIS >= 32);
        picture.seatZoom(25);
        assertEquals(houseX, pane.layoutX("house"));
        assertEquals(houseY, pane.layoutY("house"));
        assertTrue(picture.width("bird") * picture.zoomPercent() / GraphPicture.ZOOM_BASIS >= 32);
        assertTrue(picture.width("lane") * picture.zoomPercent() / GraphPicture.ZOOM_BASIS >= 32);
        assertEquals(25, picture.width("home") * picture.zoomPercent() / GraphPicture.ZOOM_BASIS);
        assertEquals(25, picture.height("home") * picture.zoomPercent() / GraphPicture.ZOOM_BASIS);
        picture.seatZoom(100);
        pane.showPage(1);
        picture.seatZoom(25);
        assertEquals(44, picture.width("home") * picture.zoomPercent() / GraphPicture.ZOOM_BASIS);
        assertEquals(25, picture.height("home") * picture.zoomPercent() / GraphPicture.ZOOM_BASIS);
        picture.seatZoom(100);
        assertEquals(88, picture.width("home"));
        assertEquals(50, picture.height("home"));
        assertEquals("intent", picture.shape("house"));
        assertTrue(picture.width("house") * picture.zoomPercent() / GraphPicture.ZOOM_BASIS >= 32);
    }

    /**
     * The test builds the shared pane {@code ft-meat} and opens page 1.
     * The test checks that {@code home} is a chip, that {@code house} is an intent, and that the chip is 88 by 50.
     * The test reads the width of {@code house} and checks that it is at least the diameter and at least 48.
     * The test opens page 12 and checks that {@code home} is a circle of diameter 32 whose width and height are 50, and that the width of {@code house} is still the recorded width.
     * The page change does not change the width of {@code house}.
     *
     * @return The method returns nothing.
     */
    @Test
    void aBareMeatNodeKeepsSeventyNinePercent() {
        GraphPane pane = fixture("ft-meat");
        pane.showPage(1);
        GraphPicture picture = pane.picture();
        assertEquals("chip", picture.shape("home"));
        assertEquals("intent", picture.shape("house"));
        assertEquals(88, picture.width("home"));
        assertEquals(50, picture.height("home"));
        int ring = picture.width("house");
        assertTrue(ring >= picture.diameter("house"));
        assertTrue(ring >= 48);
        pane.showPage(12);
        assertEquals("circle", picture.shape("home"));
        assertEquals(32, picture.diameter("home"));
        assertEquals(50, picture.width("home"));
        assertEquals(50, picture.height("home"));
        assertEquals(ring, picture.width("house"));
    }

    /**
     * The method asks the desk for {@code username} on the conversation {@code conversation}.
     * The method adds intents {@code house}, {@code bird}, and {@code lane}.
     * The method relates {@code supports} from {@code house} to {@code bird} and from {@code bird} to {@code house}.
     * The method gives {@code house} the word {@code home}, pins {@code house}, sets its color to {@code #E4DED6}, and sets {@code lane} quiet.
     * The method does not call {@code showPage} and it does not open a frame.
     *
     * @param username The username is the login the desk keeps for this pane.
     * @return The method returns that pane.
     */
    private static GraphPane fixture(String username) {
        GraphPane pane = GraphDesk.pane(username, "conversation");
        GraphModel model = pane.model();
        model.addIntent("house");
        model.addIntent("bird");
        model.addIntent("lane");
        model.relate("supports", "house", "bird");
        model.relate("supports", "bird", "house");
        model.takeWords("house", "home");
        model.pin("house");
        model.setColor("house", "#E4DED6");
        model.setQuiet("lane", true);
        return pane;
    }
}
/*****************************************************************************************
 * End of Class: GraphPaintTest.java 122026
 ****************************************************************************************/

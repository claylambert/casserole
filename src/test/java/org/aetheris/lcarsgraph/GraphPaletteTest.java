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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.Collections;
import java.util.HashSet;

import org.junit.jupiter.api.Test;

/**
 * A paint chooses each color once.
 * Forty uncolored intents still return.
 * The test does not open a window.
 *
 * @author clayl (2026-11-27)
 */
class GraphPaletteTest {

    /**
     * The first intent keeps the first ring color.
     * The seventh intent takes the first well color.
     * The fortieth intent returns on this call.
     */
    @Test
    void fortyIntentsChooseEachColorOnce() {
        GraphPane pane = GraphDesk.pane("palette", "conversation");
        GraphModel model = pane.model();
        for (int i = 0; i < 40; i++) {
            model.addIntent(String.format("n%02d", Integer.valueOf(i)));
        }
        GraphPicture picture = pane.picture();
        long started = System.nanoTime();
        Color first = picture.ink("n00");
        Color seventh = picture.ink("n06");
        Color last = picture.ink("n39");
        Color supports = picture.relationInk("supports");
        long elapsed = System.nanoTime() - started;
        assertEquals(100, picture.paletteSpan());
        assertEquals(new Color(0x6B93FF), first);
        assertEquals(decode(GraphPicture.paletteHex(6, picture.paletteSpan())), seventh);
        assertTrue(!seventh.equals(first));
        assertEquals(last, picture.ink("n39"));
        assertEquals(new Color(0xC0DEFF), supports);
        assertEquals(new Color(0xC0DEFF), picture.relationInk("supports"));
        assertTrue(elapsed < 1000000000L);
    }

    /**
     * A spent palette returns to the first node color.
     * The next node takes the second color.
     * A stored color stays that color.
     */
    @Test
    void aSpentPaletteReturnsToTheFirstColor() {
        GraphPane pane = GraphDesk.pane("cycle", "conversation");
        GraphModel model = pane.model();
        for (int i = 0; i < 60; i++) {
            model.addIntent(String.format("n%02d", Integer.valueOf(i)));
        }
        model.setColor("n04", "#112233");
        GraphPicture picture = pane.picture();
        picture.paletteSpan(24);
        Color first = picture.ink("n00");
        Color second = picture.ink("n01");
        assertEquals(new Color(0x6B93FF), first);
        assertEquals(new Color(0x112233), picture.ink("n04"));
        HashSet<Integer> seen = new HashSet<Integer>();
        int again = -1;
        for (int i = 0; i < 60; i++) {
            Color ink = picture.ink(String.format("n%02d", Integer.valueOf(i)));
            seen.add(Integer.valueOf(ink.getRGB()));
            if (i > 0 && again < 0 && ink.equals(first)) {
                again = i;
            }
        }
        assertTrue(seen.size() > 20);
        assertTrue(again > 12);
        assertTrue(again < 59);
        assertEquals(second, picture.ink(String.format("n%02d", Integer.valueOf(again + 1))));
        assertTrue(!picture.ink(String.format("n%02d", Integer.valueOf(again + 2))).equals(first));
    }

    /**
     * A later intent takes the next hue.
     * A mood aim does not take a color.
     * A stored index continues on the next picture.
     * One hundred slots stay distinct.
     */
    @Test
    void thePaletteRotatesAndStaysWithTheUser() {
        HashSet<String> inks = new HashSet<String>();
        for (int i = 0; i < 100; i++) {
            inks.add(GraphPicture.paletteHex(i, 100));
        }
        assertEquals(100, inks.size());
        assertEquals("#6B93FF", GraphPicture.paletteHex(0, 100));
        assertEquals("#6B93FF", GraphPicture.paletteHex(100, 100));
        GraphPane pane = GraphDesk.pane("rotate", "conversation");
        GraphModel model = pane.model();
        model.seatMood(Collections.singletonList("warm"), true, "warm");
        model.addIntent("house");
        model.addIntent("bird");
        GraphPicture picture = pane.picture();
        picture.paletteSpan(100);
        assertEquals(new Color(0xFFC14D), picture.fill("warm"));
        assertTrue(model.color("warm") == null);
        assertEquals(decode(GraphPicture.paletteHex(0, 100)), picture.ink("house"));
        assertEquals(decode(GraphPicture.paletteHex(1, 100)), picture.ink("bird"));
        assertEquals(1, picture.paletteAt());
        GraphPane next = GraphDesk.pane("rotate-next", "conversation");
        next.model().addIntent("lane");
        next.picture().paletteSpan(100);
        next.showPalette(picture.paletteAt());
        assertEquals(decode(GraphPicture.paletteHex(2, 100)), next.picture().ink("lane"));
        assertEquals(2, next.paletteAt());
    }

    private static Color decode(String hex) {
        return new Color(Integer.parseInt(hex.substring(1), 16));
    }
}

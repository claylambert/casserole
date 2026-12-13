/*
 * Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
 * All rights reserved.
 *
 * Author: Clay Lambert
 * Licensed under the MIT License.
 * If you use or modify this source, you must include this copyright notice
 * and the MIT License permission notice in all copies or substantial portions
 * of the software, including modifications.
 */

package org.aetheris.lcarsgraph;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The selected cell window decides which intents the Reichenbach view keeps.
 * A wide window keeps a small conversation.
 * A narrow window keeps the newer atom and drops the older atom.
 * A locked prefix that exceeds the window stays, and the tail drops.
 * The test opens no socket and no window.
 *
 * @author clayl (2026-12-12)
 */
// @aa-sdd L40 aetheris-plan-f-428.001.md FINESSE:f-428
class GraphSinkViewTest {

    @Test
    void aWideCellWindowKeepsASmallConversation() {
        GraphModel model = conversation();
        List<String> ids = GraphSinkView.ids(model, 256000, seats(false));
        assertTrue(ids.contains("older"));
        assertTrue(ids.contains("dust"));
        assertTrue(ids.contains("newer"));
        assertTrue(ids.contains("spark"));
        assertTrue(ids.contains("bare"));
    }

    @Test
    void aNarrowWindowKeepsTheNewerAtom() {
        GraphModel model = conversation();
        List<String> ids = GraphSinkView.ids(model, 8, seats(false));
        assertFalse(ids.contains("older"));
        assertFalse(ids.contains("dust"));
        assertTrue(ids.contains("newer"));
        assertTrue(ids.contains("spark"));
        assertTrue(ids.contains("bare"));
    }

    @Test
    void aClosedWindowKeepsEveryIntent() {
        GraphModel model = conversation();
        List<String> ids = GraphSinkView.ids(model, 0, seats(false));
        assertTrue(ids.contains("older"));
        assertTrue(ids.contains("newer"));
        assertTrue(ids.contains("bare"));
    }

    @Test
    void aLockedPrefixThatExceedsTheWindowKeepsThatCard() {
        GraphModel model = conversation();
        List<String> ids = GraphSinkView.ids(model, 4, seats(true));
        assertTrue(ids.contains("older"));
        assertTrue(ids.contains("dust"));
        assertFalse(ids.contains("newer"));
        assertFalse(ids.contains("spark"));
        assertTrue(ids.contains("bare"));
    }

    private static GraphModel conversation() {
        GraphModel model = new GraphModel("sink-view");
        model.addIntent("older");
        model.takeWords("older", "dust");
        model.evidence("older", "card-old", "dust");
        model.addIntent("newer");
        model.takeWords("newer", "spark");
        model.evidence("newer", "card-new", "spark");
        model.addIntent("bare");
        return model;
    }

    private static List<GraphSinkView.Seat> seats(boolean lockOlder) {
        ArrayList<GraphSinkView.Seat> seats = new ArrayList<GraphSinkView.Seat>();
        seats.add(new GraphSinkView.Seat("card-old", marks(40), marks(40), lockOlder));
        seats.add(new GraphSinkView.Seat("card-new", "hi", "yo", false));
        return seats;
    }

    private static String marks(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append('x');
        }
        return sb.toString();
    }
}

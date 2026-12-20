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
class GraphSinkViewTest {

    /**
     * A wide cell window keeps a small conversation.
     * The model holds older with dust, newer with spark, and bare.
     * The older card is not locked.
     * The window is 256000.
     * The ids include older, dust, newer, spark, and bare.
     * The test does not open a socket or a window.
     */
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

    /**
     * A narrow window keeps the newer atom and drops the older atom.
     * The model holds older with dust, newer with spark, and bare.
     * The older card is not locked. The window is 8.
     * Older and dust are absent. Newer, spark, and bare stay.
     * The test does not open a socket or a window.
     */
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

    /**
     * A window of zero keeps every intent.
     * The model holds older with dust, newer with spark, and bare.
     * The older card is not locked.
     * Older, newer, and bare are present.
     * The test does not assert the meat words.
     * The test does not open a socket or a window.
     */
    @Test
    void aClosedWindowKeepsEveryIntent() {
        GraphModel model = conversation();
        List<String> ids = GraphSinkView.ids(model, 0, seats(false));
        assertTrue(ids.contains("older"));
        assertTrue(ids.contains("newer"));
        assertTrue(ids.contains("bare"));
    }

    /**
     * A locked older card that exceeds the window stays, and the newer card drops.
     * The model holds older with dust, newer with spark, and bare.
     * The older card is locked. The window is 4.
     * Older and dust stay. Newer and spark are absent. Bare stays.
     * The newer card is not locked.
     * The test does not open a socket or a window.
     */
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

    /**
     * The method builds the small conversation the window tests share.
     * Older takes the word dust and evidence on card-old.
     * Newer takes the word spark and evidence on card-new.
     * Bare is added with no words.
     * The method does not ask the sink view.
     *
     * @return The model.
     */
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

    /**
     * The method builds the two canvas cards, older first.
     * The older card carries forty marks on each half and the lock flag.
     * The newer card carries the short halves and is not locked.
     *
     * @param lockOlder True when the older card is the locked prefix.
     * @return The seats.
     */
    private static List<GraphSinkView.Seat> seats(boolean lockOlder) {
        ArrayList<GraphSinkView.Seat> seats = new ArrayList<GraphSinkView.Seat>();
        seats.add(new GraphSinkView.Seat("card-old", marks(40), marks(40), lockOlder));
        seats.add(new GraphSinkView.Seat("card-new", "hi", "yo", false));
        return seats;
    }

    /**
     * The method builds a string of the requested count of the mark character.
     * It does not insert a separator.
     *
     * @param count The count is how many marks.
     * @return The marks.
     */
    private static String marks(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append('x');
        }
        return sb.toString();
    }
}
/*****************************************************************************************
 * End of Class: GraphSinkViewTest.java 122026
 ****************************************************************************************/

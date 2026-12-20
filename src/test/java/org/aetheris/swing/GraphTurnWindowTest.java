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

import java.util.ArrayList;

import org.aetheris.vault.CellRecord;
import org.aetheris.vault.CellState;
import org.junit.jupiter.api.Test;

/**
 * The class checks which card halves {@link AetherisNotebookPanel#graphTurnWords} keeps and which cards {@link AetherisNotebookPanel#graphCarried} marks.
 * The context-window proof stays off the wire.
 * The proof does not open a window and does not call a model.
 *
 * @author clayl (2026-11-30)
 */
class GraphTurnWindowTest {

    /**
     * The method builds excluded, input-only, output-only, included, and null context states over the words {@code prompt} and {@code reply}.
     * The method calls {@link AetherisNotebookPanel#graphTurnWords} once for each state.
     * An excluded state returns an empty string.
     * An input-only state returns {@code prompt}.
     * An output-only state returns {@code reply}.
     * An included state returns {@code promptreply}.
     * A null state returns {@code promptreply}.
     * The method does not open a window and does not call a model.
     *
     * @return The method returns nothing.
     */
    @Test
    void theContextStateChoosesTheHalves() {
        assertEquals("", AetherisNotebookPanel.graphTurnWords(CellState.EXCLUDED, "prompt", "reply"));
        assertEquals("prompt", AetherisNotebookPanel.graphTurnWords(CellState.INPUT_ONLY, "prompt", "reply"));
        assertEquals("reply", AetherisNotebookPanel.graphTurnWords(CellState.OUTPUT_ONLY, "prompt", "reply"));
        assertEquals("promptreply", AetherisNotebookPanel.graphTurnWords(CellState.INCLUDED, "prompt", "reply"));
        assertEquals("promptreply", AetherisNotebookPanel.graphTurnWords(null, "prompt", "reply"));
    }

    /**
     * The method builds two included cards, the second holding 400 prompt characters and 400 reply characters, and neither card is a packed head.
     * The method calls {@link AetherisNotebookPanel#graphCarried} with allowance {@code 0} and with allowance {@code 20}.
     * A closed gate carries every card.
     * A list with no packed head carries every card.
     * Both flags are true for both allowances.
     * The method does not open a window and does not call a model.
     *
     * @return The method returns nothing.
     */
    @Test
    void aClosedGateCarriesEveryCard() {
        ArrayList<CellRecord> cells = new ArrayList<CellRecord>();
        cells.add(card("one", "prompt", "reply", false));
        cells.add(card("two", words(400), words(400), false));

        boolean[] closed = AetherisNotebookPanel.graphCarried(0, cells);
        boolean[] open = AetherisNotebookPanel.graphCarried(20, cells);

        assertTrue(closed[0]);
        assertTrue(closed[1]);
        assertTrue(open[0]);
        assertTrue(open[1]);
    }

    /**
     * The method builds a packed head whose texts are {@code hi} and {@code yo}, then a later card of 400 prompt characters and 400 reply characters.
     * The method calls {@link AetherisNotebookPanel#graphCarried} with allowance {@code 20}.
     * A packed head and a tight allowance keep the head.
     * The later card that does not fit stays out.
     * The method does not open a window and does not call a model.
     * The method does not change the card texts.
     *
     * @return The method returns nothing.
     */
    @Test
    void aTightAllowanceLeavesTheLaterCardOut() {
        ArrayList<CellRecord> cells = new ArrayList<CellRecord>();
        cells.add(card("one", "hi", "yo", true));
        cells.add(card("two", words(400), words(400), false));

        boolean[] carried = AetherisNotebookPanel.graphCarried(20, cells);

        assertTrue(carried[0]);
        assertFalse(carried[1]);
    }

    /**
     * The method builds one included cell record.
     * The method stores the id, the user text, the assistant text, and the head-lock flag.
     * The method sets the state to included.
     * The method does not open a window.
     *
     * @param id The id is the cell id.
     * @param user The user text is the prompt half.
     * @param reply The reply is the assistant half.
     * @param head The head flag marks a packed head when true.
     * @return The method returns that cell record.
     */
    private static CellRecord card(String id, String user, String reply, boolean head) {
        CellRecord cell = new CellRecord();
        cell.id = id;
        cell.userText = user;
        cell.assistantText = reply;
        cell.headLock = head;
        cell.state = CellState.INCLUDED;
        return cell;
    }

    /**
     * The method builds a string of the letter {@code x} repeated {@code count} times.
     * A count of zero returns an empty string.
     * The method does not open a window.
     *
     * @param count The count is the number of characters.
     * @return The method returns that string.
     */
    private static String words(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append('x');
        }
        return sb.toString();
    }
}
/*****************************************************************************************
 * End of Class: GraphTurnWindowTest.java 122026
 ****************************************************************************************/

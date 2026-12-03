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
 * The context-window proof stays off the wire.
 * The proof does not open a window and does not call a model.
 *
 * @author clayl (2026-11-30)
 */
class GraphTurnWindowTest {

    /**
     * The context state chooses which half of a card the graph may read.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    @Test
    void theContextStateChoosesTheHalves() {
        assertEquals("", AetherisNotebookPanel.graphTurnWords(CellState.EXCLUDED, "prompt", "reply"));
        assertEquals("prompt", AetherisNotebookPanel.graphTurnWords(CellState.INPUT_ONLY, "prompt", "reply"));
        assertEquals("reply", AetherisNotebookPanel.graphTurnWords(CellState.OUTPUT_ONLY, "prompt", "reply"));
        assertEquals("promptreply", AetherisNotebookPanel.graphTurnWords(CellState.INCLUDED, "prompt", "reply"));
        assertEquals("promptreply", AetherisNotebookPanel.graphTurnWords(null, "prompt", "reply"));
    }

    /**
     * A closed gate carries every card.
     * A list with no packed head carries every card.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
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
     * A packed head and a tight allowance keep the head.
     * The later card that does not fit stays out.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    @Test
    void aTightAllowanceLeavesTheLaterCardOut() {
        ArrayList<CellRecord> cells = new ArrayList<CellRecord>();
        cells.add(card("one", "hi", "yo", true));
        cells.add(card("two", words(400), words(400), false));

        boolean[] carried = AetherisNotebookPanel.graphCarried(20, cells);

        assertTrue(carried[0]);
        assertFalse(carried[1]);
    }

    private static CellRecord card(String id, String user, String reply, boolean head) {
        CellRecord cell = new CellRecord();
        cell.id = id;
        cell.userText = user;
        cell.assistantText = reply;
        cell.headLock = head;
        cell.state = CellState.INCLUDED;
        return cell;
    }

    private static String words(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append('x');
        }
        return sb.toString();
    }
}

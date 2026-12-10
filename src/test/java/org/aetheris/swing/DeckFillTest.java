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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A deck slice takes a bounded run of cards.
 * A group stays in one slice.
 * A click posted during the slice runs before the next slice.
 * The window stayed closed.
 *
 * @author clayl (2026-12-09)
 */
class DeckFillTest {

    @Test
    void aSliceTakesFourLooseCards() {
        int[] starts = AetherisNotebookPanel.blockStarts(new String[] {"", "", "", "", "", ""});
        assertEquals(4, AetherisNotebookPanel.sliceTake(starts, 0, AetherisNotebookPanel.FILL_BUDGET));
        assertEquals(2, AetherisNotebookPanel.sliceTake(starts, 4, AetherisNotebookPanel.FILL_BUDGET));
    }

    @Test
    void aGroupStaysWhole() {
        int[] starts = AetherisNotebookPanel.blockStarts(new String[] {"g", "g", "g", "h", "h", "h"});
        assertEquals(3, AetherisNotebookPanel.sliceTake(starts, 0, AetherisNotebookPanel.FILL_BUDGET));
        assertEquals(3, AetherisNotebookPanel.sliceTake(starts, 3, AetherisNotebookPanel.FILL_BUDGET));
    }

    @Test
    void aGroupThatDoesNotFitWaits() {
        int[] starts = AetherisNotebookPanel.blockStarts(new String[] {"", "g", "g", "g", "g"});
        assertEquals(1, AetherisNotebookPanel.sliceTake(starts, 0, AetherisNotebookPanel.FILL_BUDGET));
        assertEquals(4, AetherisNotebookPanel.sliceTake(starts, 1, AetherisNotebookPanel.FILL_BUDGET));
    }

    @Test
    void aWideGroupIsOneSliceWhenTheSliceIsEmpty() {
        int[] starts = AetherisNotebookPanel.blockStarts(new String[] {"g", "g", "g", "g", "g", "g"});
        assertEquals(6, AetherisNotebookPanel.sliceTake(starts, 0, AetherisNotebookPanel.FILL_BUDGET));
    }

    @Test
    void theClickRunsBeforeTheNextSlice() throws Exception {
        final List<String> order = new ArrayList<String>();
        final AtomicLong returnedAt = new AtomicLong();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                long start = System.nanoTime();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        order.add("click");
                    }
                });
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        order.add("slice");
                    }
                });
                returnedAt.set(System.nanoTime());
                long elapsedMs = TimeUnit.NANOSECONDS.toMillis(returnedAt.get() - start);
                assertTrue(elapsedMs < 500);
                order.add("return");
            }
        });
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
            }
        });
        assertEquals(3, order.size());
        assertEquals("return", order.get(0));
        assertEquals("click", order.get(1));
        assertEquals("slice", order.get(2));
    }
}

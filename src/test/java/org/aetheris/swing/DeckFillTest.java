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

    /**
     * The method builds six loose cards, each with an empty group id.
     * The method calls {@link AetherisNotebookPanel#blockStarts} and then {@link AetherisNotebookPanel#sliceTake} at index {@code 0} and at index {@code 4}, both with {@link AetherisNotebookPanel#FILL_BUDGET}.
     * The first take is {@code 4}.
     * The second take is {@code 2}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void aSliceTakesFourLooseCards() {
        int[] starts = AetherisNotebookPanel.blockStarts(new String[] {"", "", "", "", "", ""});
        assertEquals(4, AetherisNotebookPanel.sliceTake(starts, 0, AetherisNotebookPanel.FILL_BUDGET));
        assertEquals(2, AetherisNotebookPanel.sliceTake(starts, 4, AetherisNotebookPanel.FILL_BUDGET));
    }

    /**
     * The method builds six cards whose group ids are three {@code g} cards and then three {@code h} cards.
     * The method calls {@link AetherisNotebookPanel#blockStarts} and then {@link AetherisNotebookPanel#sliceTake} at index {@code 0} and at index {@code 3}.
     * Each take is {@code 3}.
     * A group stays in one slice.
     * The method does not split {@code g} from {@code g} or {@code h} from {@code h}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void aGroupStaysWhole() {
        int[] starts = AetherisNotebookPanel.blockStarts(new String[] {"g", "g", "g", "h", "h", "h"});
        assertEquals(3, AetherisNotebookPanel.sliceTake(starts, 0, AetherisNotebookPanel.FILL_BUDGET));
        assertEquals(3, AetherisNotebookPanel.sliceTake(starts, 3, AetherisNotebookPanel.FILL_BUDGET));
    }

    /**
     * The method builds one loose card and then four cards that share the group id {@code g}.
     * The method calls {@link AetherisNotebookPanel#sliceTake} at index {@code 0} and at index {@code 1}.
     * The first take is {@code 1}.
     * The second take is {@code 4}.
     * The group that does not fit beside the loose card waits for the next slice.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void aGroupThatDoesNotFitWaits() {
        int[] starts = AetherisNotebookPanel.blockStarts(new String[] {"", "g", "g", "g", "g"});
        assertEquals(1, AetherisNotebookPanel.sliceTake(starts, 0, AetherisNotebookPanel.FILL_BUDGET));
        assertEquals(4, AetherisNotebookPanel.sliceTake(starts, 1, AetherisNotebookPanel.FILL_BUDGET));
    }

    /**
     * The method builds six cards that share the group id {@code g}.
     * The method calls {@link AetherisNotebookPanel#sliceTake} at index {@code 0}.
     * The take is {@code 6}.
     * A group wider than the fill budget is one slice when the slice is empty.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void aWideGroupIsOneSliceWhenTheSliceIsEmpty() {
        int[] starts = AetherisNotebookPanel.blockStarts(new String[] {"g", "g", "g", "g", "g", "g"});
        assertEquals(6, AetherisNotebookPanel.sliceTake(starts, 0, AetherisNotebookPanel.FILL_BUDGET));
    }

    /**
     * The method posts a click runnable and a slice runnable with {@link SwingUtilities#invokeLater} while already on the event thread.
     * The method records the elapsed time of that post and appends {@code return} before either later runnable runs.
     * The elapsed time is under {@code 500} milliseconds.
     * A following {@link SwingUtilities#invokeAndWait} with an empty body lets the queue drain.
     * The order is {@code return}, then {@code click}, then {@code slice}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void theClickRunsBeforeTheNextSlice() throws Exception {
        final List<String> order = new ArrayList<String>();
        final AtomicLong returnedAt = new AtomicLong();
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method posts the click and the slice, then records that the caller returned.
             * The method checks that the post itself stayed under {@code 500} milliseconds.
             * The method does not run the posted tasks.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                long start = System.nanoTime();
                SwingUtilities.invokeLater(new Runnable() {
                    /**
                     * The method appends {@code click} to the order list.
                     * The method does not append {@code slice}.
                     *
                     * @return The method returns nothing.
                     */
                    @Override
                    public void run() {
                        order.add("click");
                    }
                });
                SwingUtilities.invokeLater(new Runnable() {
                    /**
                     * The method appends {@code slice} to the order list.
                     * The method does not append {@code click}.
                     *
                     * @return The method returns nothing.
                     */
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
            /**
             * The method returns at once.
             * The wait lets the posted click and the posted slice run before the order is checked.
             * The method does not add an order entry.
             *
             * @return The method returns nothing.
             */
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
/*****************************************************************************************
 * End of Class: DeckFillTest.java 122026
 ****************************************************************************************/

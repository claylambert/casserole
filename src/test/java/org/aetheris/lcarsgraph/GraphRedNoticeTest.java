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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;

import org.casserole.llm.GrokLlmService;
import org.junit.jupiter.api.Test;

/**
 * The class checks the red notice for a graph walk.
 * The test does not open a socket and does not open a window.
 *
 * @author clayl (2026-12-26)
 */
class GraphRedNoticeTest {

    /**
     * The method checks a stop stays quiet and any other failure is red.
     * {@code stop}, {@link GrokLlmService.CallStopped}, and a cancellation are quiet.
     * {@code 404 Not Found} is the one red line. The seat is cleared afterward.
     */
    @Test
    void aStopStaysQuietAndAnyOtherFailureIsRed() {
        List<String> reds = new ArrayList<String>();
        GraphDesk.seatRed(new Consumer<String>() {
            /**
             * The method stores one red line.
             *
             * @param text The text is the failure line.
             */
            @Override
            public void accept(String text) {
                reds.add(text);
            }
        });
        try {
            assertTrue(GraphDesk.quietStop(new IllegalStateException("stop")));
            assertTrue(GraphDesk.quietStop(new GrokLlmService.CallStopped()));
            assertTrue(GraphDesk.quietStop(new CancellationException()));
            assertFalse(GraphDesk.quietStop(new Exception("404 Not Found")));
            GraphDesk.showRed(new IllegalStateException("stop"));
            GraphDesk.showRed(new GrokLlmService.CallStopped());
            GraphDesk.showRed(new Exception("404 Not Found"));
            assertEquals(1, reds.size());
            assertEquals("404 Not Found", reds.get(0));
            assertEquals("execute failed", GraphDesk.redText(new Exception("  ")));
        } finally {
            GraphDesk.seatRed(null);
        }
    }
}

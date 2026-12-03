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
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * A stored divider share returns on the pane.
 * A recall does not tell the saver.
 * A resize does not tell the saver.
 * An arrow tells the saver.
 * The window stayed closed.
 *
 * @author clayl (2026-12-01)
 */
// @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
class GraphDividerMemoryTest {

    @Test
    void aRecalledShareReturnsAndAnArrowTellsTheSaver() {
        GraphPane pane = new GraphPane(new GraphModel("divider-memory"));
        final int[] notes = new int[] {0};
        pane.hearDivider(new Runnable() {
            @Override
            public void run() {
                notes[0] = notes[0] + 1;
            }
        });
        assertEquals(720, pane.dividerPerMille());
        assertNull(pane.divider().shellKey());
        pane.showDivider(400);
        assertEquals(0, notes[0]);
        assertEquals(400, pane.dividerPerMille());
        assertEquals(0.4d, pane.divider().share(), 0.0001d);
        assertEquals(400, pane.divider().pictureEdge(1011));
        assertEquals(0, notes[0]);
        assertEquals(472, pane.divider().pictureEdge(1111));
        assertEquals(0, notes[0]);
        pane.divider().pressLower();
        assertEquals(1, notes[0]);
        assertEquals(1000, pane.dividerPerMille());
        pane.showDivider(400);
        assertEquals(1, notes[0]);
        assertEquals(400, pane.dividerPerMille());
    }
}

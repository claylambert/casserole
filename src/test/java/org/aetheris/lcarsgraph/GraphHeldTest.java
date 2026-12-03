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

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A login with no pane stays empty.
 * Seating one band leaves the other pane's band where it is.
 * The proof does not open a window.
 *
 * @author clayl (2026-11-29)
 */
class GraphHeldTest {

    /**
     * A missing login returns nothing and stores nothing.
     * The pane appears only after the desk builds it.
     */
    @Test
    void aMissingLoginKeepsNoPane() {
        assertNull(GraphDesk.held(null));
        assertNull(GraphDesk.held(""));
        assertNull(GraphDesk.held("f346-missing"));
        GraphPane ada = GraphDesk.pane("f346-ada", "vault-ada");
        assertSame(ada, GraphDesk.held("f346-ada"));
        assertNull(GraphDesk.held("f346-grace"));
    }

    /**
     * Each pane wears its own band.
     * A second seat of the same band leaves the other pane alone.
     */
    @Test
    void eachPaneKeepsItsOwnBand() throws Exception {
        final GraphPane ada = GraphDesk.pane("f346-band-ada", "vault-ada");
        final GraphPane grace = GraphDesk.pane("f346-band-grace", "vault-grace");
        final JPanel adaBand = new JPanel();
        final JPanel graceBand = new JPanel();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                ada.foot(adaBand);
                grace.foot(graceBand);
            }
        });
        assertSame(ada, adaBand.getParent());
        assertSame(grace, graceBand.getParent());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                grace.foot(graceBand);
            }
        });
        assertSame(ada, adaBand.getParent());
        assertSame(grace, graceBand.getParent());
    }
}

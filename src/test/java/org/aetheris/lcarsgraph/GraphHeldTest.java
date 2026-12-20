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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.EventQueue;
import java.util.function.Supplier;

import javax.swing.JComponent;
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

    /**
     * A load builds the thinking band on the event thread.
     * The graph-load thread posts the supplier and returns.
     * The south of the pane wears that band.
     */
    @Test
    void aLoadBuildsTheThinkingBandOnTheEventThread() throws Exception {
        final GraphPane pane = paneOnEventThread("f403-seat");
        final JPanel band = new JPanel();
        final boolean[] bornOnEvent = new boolean[1];
        final Thread[] caller = new Thread[1];
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                pane.seatFoot(new Supplier<JComponent>() {
                    @Override
                    public JComponent get() {
                        bornOnEvent[0] = EventQueue.isDispatchThread();
                        caller[0] = Thread.currentThread();
                        return band;
                    }
                });
            }
        }, "graph-load");
        worker.start();
        worker.join();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
            }
        });
        assertTrue(bornOnEvent[0]);
        assertTrue(caller[0] != worker);
        assertSame(pane, band.getParent());
        assertSame(band, pane.footBand());
    }

    /**
     * The method builds one graph pane on the event thread and waits for that build.
     * The model name is the conversation name.
     * The method does not open a window and does not seat the desk.
     *
     * @param name The name is the conversation.
     * @return The pane.
     * @throws Exception The event thread failed.
     */
    private static GraphPane paneOnEventThread(final String name) throws Exception {
        final GraphPane[] held = new GraphPane[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                held[0] = new GraphPane(new GraphModel(name));
            }
        });
        return held[0];
    }
}
/*****************************************************************************************
 * End of Class: GraphHeldTest.java 122026
 ****************************************************************************************/

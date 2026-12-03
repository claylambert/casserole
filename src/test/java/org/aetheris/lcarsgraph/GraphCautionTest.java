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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A blocked act shows a yellow reason.
 * A clear act hides that line.
 * The window stayed closed.
 *
 * @author clayl (2026-12-02)
 */
class GraphCautionTest {

    @Test
    void aLoneIntentNamesTheReason() throws Exception {
        GraphModel model = new GraphModel("caution-lone");
        model.addIntent("porch");

        assertEquals("Demote is not possible. porch is the only intent.", press(model, "DEMOTE", "porch"));
        assertTrue(model.hasIntent("porch"));
    }

    @Test
    void anUnjoinedIntentNamesTheReason() throws Exception {
        GraphModel model = new GraphModel("caution-unjoined");
        model.addIntent("shelter");
        model.addIntent("porch");

        assertEquals(
                "Demote is not possible. porch does not join another intent.",
                press(model, "DEMOTE", "porch"));
        assertTrue(model.hasIntent("porch"));
    }

    @Test
    void aPinnedIntentNamesTheReason() throws Exception {
        GraphModel model = new GraphModel("caution-pin");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.relate("contains", "shelter", "porch");
        model.pin("porch");

        assertEquals("Demote is not possible. porch is pinned.", press(model, "DEMOTE", "porch"));
        assertTrue(model.hasIntent("porch"));
        assertTrue(model.pinned("porch"));
    }

    @Test
    void aMoodAimNamesTheReason() throws Exception {
        GraphModel model = new GraphModel("caution-mood");
        model.addIntent("shelter");
        model.seatMood(List.of("calm"), true, "calm");
        model.relate("supports", "shelter", "calm");

        assertEquals("Demote is not possible. calm is a mood aim.", press(model, "DEMOTE", "calm"));
        assertTrue(model.hasIntent("calm"));
    }

    @Test
    void aPinnedHomeBlocksPromote() throws Exception {
        GraphModel model = new GraphModel("caution-home");
        model.addIntent("shelter");
        model.takeWords("shelter", "porch");
        model.pin("shelter");

        assertEquals("Promote is not possible. shelter is pinned.", press(model, "PROMOTE", "porch"));
        assertFalse(model.hasIntent("porch"));
        assertTrue(model.meatWords("shelter").contains("porch"));
    }

    @Test
    void aPinnedIntentBlocksPromote() throws Exception {
        GraphModel model = new GraphModel("caution-promote-pin");
        model.addIntent("porch");
        model.pin("porch");

        assertEquals("Promote is not possible. porch is pinned.", press(model, "PROMOTE", "porch"));
        assertTrue(model.hasIntent("porch"));
    }

    @Test
    void anIntentBlocksPromote() throws Exception {
        GraphModel model = new GraphModel("caution-promote-intent");
        model.addIntent("porch");

        assertEquals("Promote is not possible. porch is already an intent.", press(model, "PROMOTE", "porch"));
    }

    @Test
    void aMissingSelectionBlocksTheActs() throws Exception {
        GraphModel model = new GraphModel("caution-empty");
        model.addIntent("porch");

        assertEquals("Promote is not possible. Promote acts on a meat word.", press(model, "PROMOTE"));
        assertEquals("Demote is not possible. Demote acts on an intent.", press(model, "DEMOTE"));
        assertEquals("Pin is not possible. Pin acts on an intent.", press(model, "PIN"));
        assertEquals("Reject is not possible. Reject acts on an intent.", press(model, "REJECT"));
        assertEquals("Split is not possible. Split acts on a meat word.", press(model, "SPLIT"));
        assertEquals("Merge is not possible. Merge acts on two meat words.", press(model, "MERGE"));
    }

    @Test
    void aPlainMeatWordBlocksSplit() throws Exception {
        GraphModel model = new GraphModel("caution-split");
        model.addIntent("shelter");
        model.takeWords("shelter", "porch");

        assertEquals(
                "Split is not possible. porch is not a shared referent.",
                press(model, "SPLIT", "porch"));
        assertNull(model.referentOf("porch"));
    }

    @Test
    void oneMeatWordBlocksMerge() throws Exception {
        GraphModel model = new GraphModel("caution-merge");
        model.addIntent("shelter");
        model.takeWords("shelter", "porch");

        assertEquals(
                "Merge is not possible. Merge acts on two meat words.",
                press(model, "MERGE", "porch"));
    }

    @Test
    void aMeatWordBlocksPinAndReject() throws Exception {
        GraphModel model = new GraphModel("caution-meat-pin");
        model.addIntent("shelter");
        model.takeWords("shelter", "porch");

        assertEquals("Pin is not possible. Pin acts on an intent.", press(model, "PIN", "porch"));
        assertEquals("Reject is not possible. Reject acts on an intent.", press(model, "REJECT", "porch"));
        assertFalse(model.pinned("porch"));
        assertFalse(model.rejected("porch"));
    }

    @Test
    void aMixedDemoteNamesTheBlockedIntent() throws Exception {
        GraphModel model = new GraphModel("caution-mixed");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.addIntent("lone");
        model.relate("contains", "shelter", "porch");

        assertEquals(
                "Demote is not possible. lone does not join another intent.",
                press(model, "DEMOTE", "porch", "lone"));
        assertFalse(model.hasIntent("porch"));
        assertTrue(model.hasIntent("lone"));
        assertTrue(model.meatWords("shelter").contains("porch"));
    }

    @Test
    void aClearActHidesTheLine() throws Exception {
        GraphModel model = new GraphModel("caution-clear");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.relate("contains", "shelter", "porch");
        model.takeWords("shelter", "lane");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.pick("lone", false);
                pane.onControl("DEMOTE");
                assertEquals("Demote is not possible. Demote acts on an intent.", pane.cautionLine());
                pane.pick("lane", false);
                pane.onControl("PROMOTE");
                assertNull(pane.cautionLine());
                assertTrue(model.hasIntent("lane"));
            }
        });
    }

    @Test
    void aMissingPaletteBlocksColor() throws Exception {
        GraphModel model = new GraphModel("caution-color");
        model.addIntent("porch");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.pick("porch", false);
                pane.colorSelected();
                assertEquals("Color is not possible. Choose a palette color first.", pane.cautionLine());
                assertEquals(new Color(0xFFE14A), pane.cautionInk());
                assertNull(model.color("porch"));
                pane.store("intent", "#112233");
                pane.colorSelected();
                assertNull(pane.cautionLine());
                assertEquals("#112233", model.color("porch"));
            }
        });
    }

    @Test
    void aMissingIntentBlocksExclude() throws Exception {
        GraphModel model = new GraphModel("caution-exclude");
        model.addIntent("shelter");
        model.takeWords("shelter", "porch");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.pick("porch", false);
                pane.excludeSelected();
                assertEquals("Exclude is not possible. Exclude acts on an intent.", pane.cautionLine());
                assertEquals(new Color(0xFFE14A), pane.cautionInk());
            }
        });
    }

    private static String press(final GraphModel model, final String act, final String... ids) throws Exception {
        final GraphPane pane = pane(model);
        final String[] line = new String[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < ids.length; i++) {
                    pane.pick(ids[i], i > 0);
                }
                pane.onControl(act);
                line[0] = pane.cautionLine();
                if (line[0] != null) {
                    assertEquals(new Color(0xFFE14A), pane.cautionInk());
                    assertTrue(pane.cautionLine() != null);
                }
            }
        });
        return line[0];
    }

    private static GraphPane pane(final GraphModel model) throws Exception {
        final GraphPane[] held = new GraphPane[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                held[0] = new GraphPane(model);
            }
        });
        return held[0];
    }
}

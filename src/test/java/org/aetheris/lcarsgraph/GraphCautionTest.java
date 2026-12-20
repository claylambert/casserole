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

    /**
     * A model that holds only porch blocks demote.
     * The test selects porch and runs demote.
     * The line says porch is the only intent.
     * Porch stays an intent.
     */
    @Test
    void aLoneIntentNamesTheReason() throws Exception {
        GraphModel model = new GraphModel("caution-lone");
        model.addIntent("porch");

        assertEquals("Demote is not possible. porch is the only intent.", press(model, "DEMOTE", "porch"));
        assertTrue(model.hasIntent("porch"));
    }

    /**
     * Shelter and porch sit in one model with no relation between them.
     * The test selects porch and runs demote.
     * The line says porch does not join another intent.
     * Porch stays an intent.
     */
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

    /**
     * Shelter contains porch, and porch is pinned.
     * The test selects porch and runs demote.
     * The line says porch is pinned.
     * Porch stays an intent and stays pinned.
     */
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

    /**
     * Calm is seated as a live mood aim, and shelter supports it.
     * The test selects calm and runs demote.
     * The line says calm is a mood aim.
     * Calm stays an intent.
     */
    @Test
    void aMoodAimNamesTheReason() throws Exception {
        GraphModel model = new GraphModel("caution-mood");
        model.addIntent("shelter");
        model.seatMood(List.of("calm"), true, "calm");
        model.relate("supports", "shelter", "calm");

        assertEquals("Demote is not possible. calm is a mood aim.", press(model, "DEMOTE", "calm"));
        assertTrue(model.hasIntent("calm"));
    }

    /**
     * Shelter is pinned and carries the meat word porch.
     * The test selects porch and runs promote.
     * The line says shelter is pinned.
     * Porch stays off the intent list and stays a meat word of shelter.
     */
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

    /**
     * Porch is an intent and it is pinned.
     * The test selects porch and runs promote.
     * The line says porch is pinned.
     * Porch stays an intent.
     */
    @Test
    void aPinnedIntentBlocksPromote() throws Exception {
        GraphModel model = new GraphModel("caution-promote-pin");
        model.addIntent("porch");
        model.pin("porch");

        assertEquals("Promote is not possible. porch is pinned.", press(model, "PROMOTE", "porch"));
        assertTrue(model.hasIntent("porch"));
    }

    /**
     * Porch is already an intent, and it is not pinned.
     * The test selects porch and runs promote.
     * The line says porch is already an intent.
     * The test does not add a meat word and does not pin porch.
     */
    @Test
    void anIntentBlocksPromote() throws Exception {
        GraphModel model = new GraphModel("caution-promote-intent");
        model.addIntent("porch");

        assertEquals("Promote is not possible. porch is already an intent.", press(model, "PROMOTE", "porch"));
    }

    /**
     * The model holds porch, and the test runs each act with no selection.
     * Promote says it acts on a meat word, and demote says it acts on an intent.
     * Pin and reject say they act on an intent.
     * Split says it acts on a meat word, and merge says it acts on two meat words.
     * Porch is not picked.
     */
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

    /**
     * Shelter carries the meat word porch, and porch has no referent.
     * The test selects porch and runs split.
     * The line says porch is not a shared referent.
     * The referent of porch stays empty.
     */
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

    /**
     * Shelter carries only the meat word porch.
     * The test selects that one word and runs merge.
     * The line says merge acts on two meat words.
     * The test does not select a second word.
     */
    @Test
    void oneMeatWordBlocksMerge() throws Exception {
        GraphModel model = new GraphModel("caution-merge");
        model.addIntent("shelter");
        model.takeWords("shelter", "porch");

        assertEquals(
                "Merge is not possible. Merge acts on two meat words.",
                press(model, "MERGE", "porch"));
    }

    /**
     * Shelter carries the meat word porch.
     * The test selects porch and runs pin, then selects porch and runs reject.
     * Both lines say the act works on an intent.
     * Porch stays unpinned and unrejected.
     */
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

    /**
     * Shelter contains porch, and lone joins nothing.
     * The test selects porch, adds lone, and runs demote.
     * The line names lone as the intent that does not join another intent.
     * Porch becomes meat on shelter.
     * Lone stays an intent.
     */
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

    /**
     * Shelter contains porch and carries the meat word lane.
     * A demote with the missing name lone shows the line that demote acts on an intent.
     * A promote of lane then clears that line, and lane becomes an intent.
     * The caution line does not stay up after the promote.
     */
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

    /**
     * Porch is selected and no palette color is stored.
     * Color shows the line that a palette color must be chosen first, and the ink is the yellow caution.
     * The color of porch stays empty.
     * Storing the intent color #112233 and running color again clears the line and sets that color on porch.
     */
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

    /**
     * Shelter carries the meat word porch, and porch is selected.
     * Exclude shows the line that exclude acts on an intent, and the ink is the yellow caution.
     * The test does not select shelter.
     */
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

    /**
     * The method builds a pane, picks each id, and runs the act.
     * The first id replaces the selection and each later id adds to it.
     * When a caution line is present, the method checks that the ink is the yellow caution and that the line is still set.
     * The method returns that line, or null when the act left no line.
     * It does not clear a line that the act left up, and it does not open a window.
     *
     * @param model The model is the graph under the act.
     * @param act The act is the control name.
     * @param ids The ids are the nodes to pick, and none leaves the selection empty.
     * @return The caution line, or null when the act left no line.
     * @throws Exception The event thread failed.
     */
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

    /**
     * The method builds one graph pane on the event thread and waits for that build.
     * The method does not open a window and does not seat the desk.
     *
     * @param model The model is the graph the pane shows.
     * @return The pane.
     * @throws Exception The event thread failed.
     */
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
/*****************************************************************************************
 * End of Class: GraphCautionTest.java 122026
 ****************************************************************************************/

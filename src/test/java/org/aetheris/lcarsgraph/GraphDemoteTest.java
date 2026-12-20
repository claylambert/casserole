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

import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * DEMOTE turns a joined intent into a meat word.
 * An intent with no other intent stays an intent.
 * The window stayed closed.
 *
 * @author clayl (2026-12-02)
 */
class GraphDemoteTest {

    /**
     * A lone intent named porch, with the meat word red, refuses demote.
     * The call returns false.
     * Porch stays an intent, red stays its meat word, and the tether of red stays porch.
     */
    @Test
    void anUnjoinedIntentStaysAnIntent() {
        GraphModel model = new GraphModel("demote-lone");
        model.addIntent("porch");
        model.takeWords("porch", "red");

        assertFalse(model.demote("porch"));

        assertTrue(model.hasIntent("porch"));
        assertEquals(List.of("red"), model.meatWords("porch"));
        assertEquals("porch", model.tether("red"));
    }

    /**
     * Porch joins shelter by contains and yard by supports, and it carries the meat words red and lane.
     * Demote returns true and porch stops being an intent.
     * Shelter and yard both gain porch, red, and lane as meat.
     * The contains row still names porch and the supports row still names yard.
     * Porch keeps no meat of its own.
     * The tether of porch is shelter or yard, and red and lane still have a tether.
     */
    @Test
    void aJoinedIntentBecomesMeatOnEveryNeighbor() {
        GraphModel model = new GraphModel("demote-join");
        model.addIntent("shelter");
        model.addIntent("yard");
        model.addIntent("porch");
        model.relate("contains", "shelter", "porch");
        model.relate("supports", "porch", "yard");
        model.takeWords("porch", "red lane");

        assertTrue(model.demote("porch"));

        assertFalse(model.hasIntent("porch"));
        assertTrue(model.meatWords("shelter").contains("porch"));
        assertTrue(model.meatWords("yard").contains("porch"));
        assertTrue(model.meatWords("shelter").contains("red"));
        assertTrue(model.meatWords("yard").contains("red"));
        assertTrue(model.meatWords("shelter").contains("lane"));
        assertTrue(model.meatWords("yard").contains("lane"));
        assertEquals(List.of("porch"), model.targets("shelter", "contains"));
        assertEquals(List.of("yard"), model.targets("porch", "supports"));
        assertTrue(model.meatWords("porch").isEmpty());
        assertTrue("shelter".equals(model.tether("porch")) || "yard".equals(model.tether("porch")));
        assertTrue(model.tether("red") != null);
        assertTrue(model.tether("lane") != null);
    }

    /**
     * Shelter and porch share the referent place, with the surface words home and house.
     * Demote of porch returns true.
     * Porch stops being an intent, and shelter carries porch, house, and home as meat.
     */
    @Test
    void aReferentMateBecomesMeat() {
        GraphModel model = new GraphModel("demote-mate");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.referent("place", "shelter", "home");
        model.referent("place", "porch", "house");

        assertTrue(model.demote("porch"));

        assertFalse(model.hasIntent("porch"));
        assertTrue(model.meatWords("shelter").contains("porch"));
        assertTrue(model.meatWords("shelter").contains("house"));
        assertTrue(model.meatWords("shelter").contains("home"));
    }

    /**
     * The meat word lane on porch is linked across to shelter.
     * Demote of porch returns true.
     * Porch stops being an intent, shelter carries porch and lane, and the word edges of lane no longer name porch.
     */
    @Test
    void aSharedWordJoinsTheIntent() {
        GraphModel model = new GraphModel("demote-link");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.takeWords("porch", "lane");
        model.linkWord("lane", "porch", "shelter");

        assertTrue(model.demote("porch"));

        assertFalse(model.hasIntent("porch"));
        assertTrue(model.meatWords("shelter").contains("porch"));
        assertTrue(model.meatWords("shelter").contains("lane"));
        assertFalse(model.wordEdges("lane").contains("porch"));
    }

    /**
     * Porch is pinned and shelter contains it.
     * Demote returns false.
     * Porch stays an intent and stays pinned, the contains row still names porch, and shelter does not gain porch as meat.
     */
    @Test
    void aPinnedIntentStaysAnIntent() {
        GraphModel model = new GraphModel("demote-pin");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.relate("contains", "shelter", "porch");
        model.pin("porch");

        assertFalse(model.demote("porch"));

        assertTrue(model.hasIntent("porch"));
        assertTrue(model.pinned("porch"));
        assertEquals(List.of("porch"), model.targets("shelter", "contains"));
        assertFalse(model.meatWords("shelter").contains("porch"));
    }

    /**
     * Calm is seated as a mood aim and shelter supports it.
     * Demote of calm returns false.
     * Calm stays an intent and a mood aim, and the supports row still names calm.
     */
    @Test
    void aMoodIntentStaysAnIntent() {
        GraphModel model = new GraphModel("demote-mood");
        model.addIntent("shelter");
        model.seatMood(List.of("calm"), true, "calm");
        model.relate("supports", "shelter", "calm");

        assertFalse(model.demote("calm"));

        assertTrue(model.hasIntent("calm"));
        assertTrue(model.moodAim("calm"));
        assertEquals(List.of("calm"), model.targets("shelter", "supports"));
    }

    /**
     * Shelter contains porch, and lone carries the meat word red.
     * The demote control is visible.
     * The test picks porch, adds lone, and runs demote.
     * Porch becomes meat on shelter.
     * Lone stays an intent with the meat word red, stays picked, and stays the selection.
     */
    @Test
    void demoteUsesEachSelectedIntent() throws Exception {
        GraphModel model = new GraphModel("demote-pick");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.addIntent("lone");
        model.relate("contains", "shelter", "porch");
        model.takeWords("lone", "red");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                assertTrue(pane.strip().visible("DEMOTE"));
                pane.pick("porch", false);
                pane.pick("lone", true);
                pane.onControl("DEMOTE");
                assertFalse(model.hasIntent("porch"));
                assertTrue(model.hasIntent("lone"));
                assertEquals(List.of("red"), model.meatWords("lone"));
                assertTrue(model.meatWords("shelter").contains("porch"));
                assertFalse(pane.picked("porch"));
                assertTrue(pane.picked("lone"));
                assertEquals("lone", pane.selected());
            }
        });
    }

    /**
     * The closer picture is open on porch, and shelter contains porch.
     * Demote clears the focus id and the focused mark.
     * Porch stops being an intent and becomes meat on shelter.
     * The closer picture does not stay open.
     */
    @Test
    void aDemotedFocusLeavesTheCloserPicture() throws Exception {
        GraphModel model = new GraphModel("demote-focus");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.relate("contains", "shelter", "porch");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.focusIntent("porch");
                assertEquals("porch", pane.focusId());
                pane.onControl("DEMOTE");
                assertNull(pane.focusId());
                assertFalse(pane.focused());
                assertFalse(model.hasIntent("porch"));
                assertTrue(model.meatWords("shelter").contains("porch"));
            }
        });
    }

    /**
     * Porch carries contains from shelter, supports toward yard, refines toward shelter, and pulls against from yard.
     * Demote leaves those four target lists in place.
     * Promote returns true, porch is an intent again, and neither neighbor keeps porch as meat.
     * The four target lists match the rows from before the demote.
     * Yard does not gain a contains row.
     */
    @Test
    void aPromoteRestoresTheDemotedEdges() {
        GraphModel model = new GraphModel("demote-restore");
        model.addIntent("shelter");
        model.addIntent("yard");
        model.addIntent("porch");
        model.relate("contains", "shelter", "porch");
        model.relate("supports", "porch", "yard");
        model.relate("refines", "porch", "shelter");
        model.relate("pulls against", "yard", "porch");

        assertTrue(model.demote("porch"));
        assertEquals(List.of("porch"), model.targets("shelter", "contains"));
        assertEquals(List.of("yard"), model.targets("porch", "supports"));
        assertEquals(List.of("shelter"), model.targets("porch", "refines"));
        assertEquals(List.of("porch"), model.targets("yard", "pulls against"));

        assertTrue(model.promote("porch"));

        assertTrue(model.hasIntent("porch"));
        assertFalse(model.meatWords("shelter").contains("porch"));
        assertFalse(model.meatWords("yard").contains("porch"));
        assertEquals(List.of("porch"), model.targets("shelter", "contains"));
        assertEquals(List.of("yard"), model.targets("porch", "supports"));
        assertEquals(List.of("shelter"), model.targets("porch", "refines"));
        assertEquals(List.of("porch"), model.targets("yard", "pulls against"));
        assertTrue(model.targets("yard", "contains").isEmpty());
    }

    /**
     * Porch is demoted after shelter contains it and it supports yard.
     * A snap of that model is poured into a second model.
     * The second model has no porch intent, shelter still carries porch as meat, and both edge lists still name their targets.
     * The pour does not ask the first model to drop those rows.
     */
    @Test
    void aPouredDemotionKeepsEveryEdge() {
        GraphModel model = new GraphModel("demote-pour");
        model.addIntent("shelter");
        model.addIntent("yard");
        model.addIntent("porch");
        model.relate("contains", "shelter", "porch");
        model.relate("supports", "porch", "yard");
        assertTrue(model.demote("porch"));

        GraphModel again = new GraphModel("demote-poured");
        GraphStore.pour(again, GraphStore.snap(model));

        assertFalse(again.hasIntent("porch"));
        assertTrue(again.meatWords("shelter").contains("porch"));
        assertEquals(List.of("porch"), again.targets("shelter", "contains"));
        assertEquals(List.of("yard"), again.targets("porch", "supports"));
    }

    /**
     * Porch is demoted onto shelter, then a pass births porch and lane on the same turn.
     * The fault read is null and the pass is applied.
     * Porch stays off the intent list and stays meat on shelter.
     * Lane is born as an intent.
     * The later birth does not revive porch.
     */
    @Test
    void aLaterBirthKeepsTheMeatWord() {
        GraphModel model = new GraphModel("demote-birth");
        model.addIntent("shelter");
        model.addIntent("porch");
        model.relate("contains", "shelter", "porch");
        assertTrue(model.demote("porch"));
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("cell-9", "turn-1", "water"));
        String reply = "intent-pass: 1\n"
                + "act:\n- porch born\n- lane born\n"
                + "shift: none\n"
                + "cell:\n- turn-1 porch\n- turn-1 lane\n";

        assertNull(GraphDslDriver.fault(model, turns, turns, "turn", reply));
        GraphDslDriver.apply(model, turns, turns, reply, new ArrayList<String[]>());

        assertFalse(model.hasIntent("porch"));
        assertTrue(model.hasIntent("lane"));
        assertTrue(model.meatWords("shelter").contains("porch"));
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
 * End of Class: GraphDemoteTest.java 122026
 ****************************************************************************************/

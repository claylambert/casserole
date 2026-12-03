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

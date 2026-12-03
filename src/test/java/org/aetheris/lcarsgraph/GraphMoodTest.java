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
import java.util.ArrayList;
import java.util.List;

import org.casserole.mood.MoodDesk;
import org.junit.jupiter.api.Test;

/**
 * The mood proof runs in memory.
 * The door is a script. The proof does not call a model.
 *
 * @author clayl (2026-12-01)
 */
class GraphMoodTest {

    @Test
    void moodWordsKeepTheLineAndDropTheGlue() {
        List<String> words = GraphModel.moodWords("a Warm, hearth warm\nthe");
        assertEquals(List.of("Warm", "hearth"), words);
        StringBuilder longWord = new StringBuilder();
        for (int i = 0; i < 65; i++) {
            longWord.append('q');
        }
        assertTrue(GraphModel.moodWords("warm " + longWord).equals(List.of("warm")));
    }

    @Test
    void aLiveMoodEntersTheAskAndAQuietSwitchExcludesIt() {
        List<GraphTurn> turns = turns();
        GraphModel plain = new GraphModel("conversation-1");
        String untouched = GraphDslDriver.brief(plain, turns, turns, 1, 1, "fresh");

        GraphModel off = new GraphModel("conversation-1");
        off.seatMood(GraphModel.moodWords("a warm, hearth"), false, "a warm, hearth");
        String quiet = GraphDslDriver.brief(off, turns, turns, 1, 1, "fresh");

        GraphModel live = new GraphModel("conversation-1");
        live.seatMood(GraphModel.moodWords("a warm, hearth"), true, "a warm, hearth");
        String deep = GraphDslDriver.brief(live, turns, turns, 1, 1, "fresh");
        String fast = GraphDslDriver.briefFast(live, turns, turns, 1, 1, "fresh");

        assertFalse(untouched.contains("mood:\n"));
        assertEquals(untouched, GraphDslDriver.briefFast(plain, turns, turns, 1, 1, "fresh"));
        assertFalse(quiet.contains("mood:\n"));
        assertFalse(quiet.contains(MoodDesk.OPENER));
        assertTrue(quiet.contains("- exclude warm\n"));
        assertTrue(quiet.contains("- exclude hearth\n"));
        assertTrue(off.excluded("warm"));
        assertFalse(off.moodLive());
        assertEquals(deep, fast);
        assertTrue(deep.contains("mood:\n- warm\n- hearth\n"));
        assertTrue(deep.contains(MoodDesk.OPENER + "\n"));
        assertTrue(deep.contains("a warm, hearth\n"));
        assertTrue(deep.contains(MoodDesk.CLOSER + "\n"));
        assertTrue(deep.contains("These aims are already intents."));
        assertTrue(deep.contains("- warm stated\n"));
        assertTrue(deep.contains("- hearth stated\n"));
        assertFalse(deep.contains("- exclude warm\n"));
        assertTrue(live.moodAim("warm"));
        assertTrue(live.moodAim("hearth"));
        assertFalse(live.moodAim("a"));
    }

    @Test
    void aLiveMoodIntentCannotBeRetiredAndAPinSurvivesTheSwitch() {
        GraphModel model = new GraphModel("conversation-1");
        List<GraphTurn> turns = turns();
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        assertNull(GraphDslDriver.fault(model, turns, turns, "turn",
                "intent-pass: 1\nact:\n- none\nshift:\n- none\n"));
        model.pin("warm");
        String retired = "intent-pass: 1\n"
                + "act:\n- warm retired stated\n"
                + "shift:\n- warm dropped\n";
        assertEquals("mood held", GraphDslDriver.fault(model, turns, turns, "turn", retired));
        String repair = GraphDslDriver.repair("mood held", "intent-ask: 1\n");
        assertTrue(repair.contains("a mood intent stays"));

        model.seatMood(GraphModel.moodWords("warm hearth"), false, "warm hearth");
        assertTrue(model.pinned("warm"));
        assertTrue(model.excluded("warm"));
        assertFalse(model.moodLive());
        String offFault = GraphDslDriver.fault(model, turns, turns, "turn", retired);
        assertFalse("mood held".equals(offFault));

        model.seatMood(GraphModel.moodWords("quiet rain"), true, "quiet rain");
        assertTrue(model.pinned("warm"));
        assertTrue(model.excluded("warm"));
        assertTrue(model.moodSpent("warm"));
        assertTrue(model.moodAim("quiet"));
        assertFalse(model.excluded("quiet"));
        assertEquals(new Color(0xFFC14D), new GraphPane(model).picture().fill("quiet"));
        assertEquals(Color.DARK_GRAY, new GraphPane(model).picture().fill("warm"));
        model.seatDisabled("quiet", true);
        assertEquals(Color.DARK_GRAY, new GraphPane(model).picture().fill("quiet"));
        model.seatDisabled("quiet", false);
        assertEquals(new Color(0xFFC14D), new GraphPane(model).picture().fill("quiet"));
        model.addIntent("bird");
        assertFalse(new Color(0xFFC14D).equals(new GraphPane(model).picture().fill("bird")));
    }

    @Test
    void aMoodOnlyGraphStillWalksFresh() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        model.addIntent("bird");
        model.vacant();
        assertTrue(model.moodOnly());
        assertTrue(model.hasIntent("warm"));
        assertFalse(model.hasIntent("bird"));

        List<String> briefs = new ArrayList<String>();
        GraphDoor door = script(briefs);
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        turns.add(new GraphTurn("card-2", "turn-2", "lane"));
        int applied = GraphDslDriver.grow(model, turns, door, null, true);
        assertEquals(2, applied);
        assertTrue(briefs.get(0).contains("opening: fresh\n"));
        assertTrue(briefs.get(0).contains("mood:\n"));
        assertTrue(briefs.get(1).contains("opening: turn\n"));
        assertTrue(briefs.get(1).contains("mood:\n"));

        GraphModel held = new GraphModel("conversation-1");
        held.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        held.takeWords("warm", "fire");
        assertFalse(held.moodOnly());
        List<String> once = new ArrayList<String>();
        GraphDslDriver.grow(held, turns, script(once), null, false);
        assertEquals(1, once.size());
        assertTrue(once.get(0).contains("opening: turn\n"));
        assertTrue(once.get(0).contains("mood:\n"));

        GraphModel phrase = new GraphModel("conversation-1");
        phrase.addIntent("conversation-map");
        phrase.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        assertTrue(GraphDslDriver.phraseGraph(phrase));
        List<String> imported = new ArrayList<String>();
        int steps = GraphDslDriver.importEmpty(phrase, turns, script(imported), null, false);
        assertEquals(1, steps);
        assertFalse(phrase.hasIntent("conversation-map"));
        assertTrue(phrase.hasIntent("warm"));
        assertTrue(imported.get(0).contains("mood:\n"));
        assertTrue(imported.get(0).contains("opening: import\n"));
    }

    private static List<GraphTurn> turns() {
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        return turns;
    }

    private static GraphDoor script(List<String> briefs) {
        return new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                return "intent-pass: 1\nact:\n- none\nshift:\n- none\n";
            }
        };
    }
}

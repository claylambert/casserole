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

import javax.swing.SwingUtilities;

import org.casserole.mood.MoodDesk;
import org.junit.jupiter.api.Test;

/**
 * The mood proof runs in memory.
 * The door is a script. The proof does not call a model.
 *
 * @author clayl (2026-12-01)
 */
class GraphMoodTest {

    /**
     * The line a Warm, hearth warm, and a following the, keeps Warm and hearth.
     * A word of sixty-five letters beside warm is dropped. Warm stays.
     * The test does not seat a mood.
     */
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

    /**
     * A model with no mood, and a fast brief of that model, omit the mood block.
     * A quiet switch on warm and hearth omits the mood block and the opener, and writes an exclude for each word.
     * Those words are excluded and the mood is not live.
     * A live switch writes the same deep brief and fast brief.
     * The brief lists warm and hearth under mood, the opener, the original line, and the closer.
     * It says the aims are already intents and states each word. It does not exclude them.
     * Warm and hearth are mood aims. The glue word a is not.
     */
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
        assertEquals(untouched + GraphDslDriver.FAST_INVITE + "\n",
                GraphDslDriver.briefFast(plain, turns, turns, 1, 1, "fresh"));
        assertFalse(untouched.contains(GraphDslDriver.FAST_INVITE));
        assertFalse(quiet.contains("mood:\n"));
        assertFalse(quiet.contains(MoodDesk.OPENER));
        assertTrue(quiet.contains("- exclude warm\n"));
        assertTrue(quiet.contains("- exclude hearth\n"));
        assertTrue(off.excluded("warm"));
        assertFalse(off.moodLive());
        assertEquals(deep + GraphDslDriver.FAST_INVITE + "\n", fast);
        assertFalse(deep.contains(GraphDslDriver.FAST_INVITE));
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

    /**
     * A live mood of warm and hearth accepts an empty pass.
     * Warm is pinned. A retired line for warm faults as mood held, and the repair says a mood intent stays.
     * The same words with the switch off keep the pin, disable warm, and do not exclude it.
     * That retired line is no longer the mood-held fault.
     * A later live line of quiet and rain drops warm and hearth, marks them spent, and seats quiet as a mood aim that is not excluded.
     * Quiet paints 0xFFC14D, paints dark grey while disabled, and paints 0xFFC14D again when enabled.
     * Bird does not wear 0xFFC14D.
     */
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
        assertTrue(model.disabled("warm"));
        assertFalse(model.excluded("warm"));
        assertFalse(model.moodLive());
        String offFault = GraphDslDriver.fault(model, turns, turns, "turn", retired);
        assertFalse("mood held".equals(offFault));

        model.seatMood(GraphModel.moodWords("quiet rain"), true, "quiet rain");
        assertFalse(model.hasIntent("warm"));
        assertFalse(model.hasIntent("hearth"));
        assertTrue(model.moodSpent("warm"));
        assertTrue(model.moodAim("quiet"));
        assertFalse(model.excluded("quiet"));
        assertEquals(new Color(0xFFC14D), new GraphPane(model).picture().fill("quiet"));
        model.seatDisabled("quiet", true);
        assertEquals(Color.DARK_GRAY, new GraphPane(model).picture().fill("quiet"));
        model.seatDisabled("quiet", false);
        assertEquals(new Color(0xFFC14D), new GraphPane(model).picture().fill("quiet"));
        model.addIntent("bird");
        assertFalse(new Color(0xFFC14D).equals(new GraphPane(model).picture().fill("bird")));
    }

    /**
     * Warm and hearth are live. Vacant drops bird and leaves the graph mood-only.
     * A fast grow of two turns asks twice. The first brief opens fresh and carries the mood. The second opens turn and carries the mood.
     * A model that already holds the meat word fire is not mood-only. A deep grow asks once and opens turn.
     * A phrase graph named conversation-map imports once, drops that name, keeps warm, and opens import with the mood.
     * The door is a script.
     */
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

    /**
     * A map ask is false when the mood is off, when the words match ignoring case, or when the window flag is off.
     * A map ask is true when the live words change and the window flag is on.
     * The map window of one carried turn is that turn alone.
     * A supports line from warm to hearth passes on that window.
     * Map check asks once, does not call begin, and opens map with the mood and turn-1.
     * The brief is not a fresh opening, has no already-read block, and has no turn-0.
     * Lane and warm stay. Warm supports hearth.
     * A parked window that does not carry a changed token asks nothing.
     */
    @Test
    void aMoodTokenChangeMapsTheWindowOnce() throws Exception {
        assertFalse(GraphDslDriver.moodMapAsk(false, List.of(), List.of("warm"), true));
        assertFalse(GraphDslDriver.moodMapAsk(true, List.of("Warm"), List.of("warm"), true));
        assertTrue(GraphDslDriver.moodMapAsk(true, List.of("warm"), List.of("hearth"), true));
        assertFalse(GraphDslDriver.moodMapAsk(true, List.of("warm"), List.of("hearth"), false));

        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("lane");
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-0", "turn-0", "old", false));
        turns.add(new GraphTurn("card-1", "turn-1", "warm hearth", true));
        List<GraphTurn> window = GraphDslDriver.mapWindow(turns);
        assertEquals(1, window.size());
        assertEquals("turn-1", window.get(0).label());
        String reply = "intent-pass: 1\n"
                + "act:\n- none\n"
                + "shift:\n- none\n"
                + "relation:\n- warm supports hearth\n";
        assertNull(GraphDslDriver.fault(model, window, window, "map", reply));

        List<String> briefs = new ArrayList<String>();
        int[] begins = new int[] {0};
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                return reply;
            }

            @Override
            public void begin() {
                begins[0]++;
            }
        };
        int applied = GraphDslDriver.mapCheck(model, turns, door, null, false);
        assertEquals(1, applied);
        assertEquals(0, begins[0]);
        assertEquals(1, briefs.size());
        String brief = briefs.get(0);
        assertTrue(brief.contains("opening: map\n"));
        assertTrue(brief.contains("This is an intent mapping check."));
        assertTrue(brief.contains("mood:\n- warm\n- hearth\n"));
        assertTrue(brief.contains("- turn-1 warm hearth\n"));
        assertFalse(brief.contains("opening: fresh"));
        assertFalse(brief.contains("already-read:"));
        assertFalse(brief.contains("turn-0"));
        assertTrue(model.hasIntent("lane"));
        assertTrue(model.hasIntent("warm"));
        assertEquals(List.of("hearth"), model.targets("warm", "supports"));

        List<GraphTurn> parked = new ArrayList<GraphTurn>();
        parked.add(new GraphTurn("card-1", "turn-1", "warm"));
        List<String> none = new ArrayList<String>();
        assertEquals(0, GraphDslDriver.mapCheck(model, parked, script(none), null, false));
        assertTrue(none.isEmpty());
    }

    /**
     * Warm, hearth, and rain are live and the graph is mood-only. The edge list is empty.
     * Seating the same words again leaves the edge list empty. Vacant leaves the mood and the empty edge list.
     * Bird supporting warm ends the mood-only mark and stores that one edge. Warm does not support bird.
     * A later line that drops hearth marks hearth spent and leaves the bird edge.
     * One live word stays mood-only with no edges.
     * A quiet switch excludes warm, stores no edges, and stays mood-only.
     */
    @Test
    void aMoodAimStandsUntilTheTalkRelatesIt() {
        GraphModel model = new GraphModel("conversation-1");
        model.seatMood(GraphModel.moodWords("warm hearth rain"), true, "warm hearth rain");
        assertTrue(model.moodOnly());
        assertTrue(model.hasIntent("warm"));
        assertTrue(model.hasIntent("hearth"));
        assertTrue(model.hasIntent("rain"));
        assertTrue(model.heldEdges().isEmpty());
        model.seatMood(GraphModel.moodWords("warm hearth rain"), true, "warm hearth rain");
        assertTrue(model.heldEdges().isEmpty());
        model.vacant();
        assertTrue(model.moodOnly());
        assertTrue(model.hasIntent("warm"));
        assertTrue(model.heldEdges().isEmpty());
        model.addIntent("bird");
        model.relate("supports", "bird", "warm");
        assertFalse(model.moodOnly());
        assertTrue(model.targets("bird", "supports").contains("warm"));
        assertTrue(model.targets("warm", "supports").isEmpty());
        assertEquals(1, model.heldEdges().size());
        model.seatMood(GraphModel.moodWords("warm rain"), true, "warm rain");
        assertTrue(model.moodSpent("hearth"));
        assertTrue(model.targets("warm", "supports").isEmpty());
        assertTrue(model.targets("bird", "supports").contains("warm"));
        GraphModel one = new GraphModel("conversation-1");
        one.seatMood(GraphModel.moodWords("warm"), true, "warm");
        assertTrue(one.heldEdges().isEmpty());
        assertTrue(one.moodOnly());
        GraphModel quiet = new GraphModel("conversation-1");
        quiet.seatMood(GraphModel.moodWords("warm hearth"), false, "warm hearth");
        assertTrue(quiet.excluded("warm"));
        assertTrue(quiet.heldEdges().isEmpty());
        assertTrue(quiet.moodOnly());
    }

    /**
     * A quiet switch disables a mood intent that is already painted.
     * A mood word that is not painted yet stays excluded.
     * A later live switch clears that disabled mark.
     * A graph load drops the mood seat before the rows pour.
     */
    // @aa-sdd L40 aetheris-plan-f-399.001.md FINESSE:f-399
    @Test
    void aQuietSwitchDisablesAPaintedMoodIntent() {
        GraphModel model = new GraphModel("conversation-1");
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        assertFalse(model.disabled("warm"));
        model.seatMood(GraphModel.moodWords("warm hearth"), false, "warm hearth");
        assertTrue(model.disabled("warm"));
        assertTrue(model.disabled("hearth"));
        assertFalse(model.excluded("warm"));
        assertFalse(model.moodLive());
        assertEquals(Color.DARK_GRAY, new GraphPane(model).picture().fill("warm"));
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        assertFalse(model.disabled("warm"));
        assertEquals(new Color(0xFFC14D), new GraphPane(model).picture().fill("warm"));

        GraphModel fresh = new GraphModel("conversation-1");
        fresh.addIntent("house");
        fresh.addIntent("warm");
        fresh.seatMood(GraphModel.moodWords("warm"), false, "warm");
        assertTrue(fresh.disabled("warm"));
        assertFalse(fresh.excluded("warm"));
        assertFalse(fresh.disabled("house"));

        GraphModel seed = new GraphModel("conversation-1");
        seed.seatMood(GraphModel.moodWords("warm"), false, "warm");
        assertTrue(seed.excluded("warm"));
        assertFalse(seed.disabled("warm"));

        GraphModel loaded = new GraphModel("conversation-1");
        loaded.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        loaded.addIntent("bird");
        loaded.ignoreMood();
        loaded.vacant();
        assertFalse(loaded.hasIntent("warm"));
        assertFalse(loaded.hasIntent("bird"));
        assertFalse(loaded.moodLive());
        assertEquals("", loaded.moodLine());
    }

    /**
     * A quiet Load leaves the mood words off the graph.
     * Turning the mood on does not paint them.
     * The next turn inserts each new aim through the DSL.
     * That ask resolves each new aim against the turns up to that point.
     */
    // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
    @Test
    void theNextTurnBirthsANewMoodIntent() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("house");
        model.ignoreMood();
        model.armMoodTurn();
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        assertTrue(model.moodLive());
        assertTrue(model.moodNew());
        assertTrue(model.hasIntent("house"));
        assertFalse(model.hasIntent("warm"));
        assertFalse(model.hasIntent("hearth"));
        model.vacant();
        assertFalse(model.hasIntent("warm"));
        assertFalse(model.hasIntent("house"));
        model.addIntent("house");

        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird", false));
        turns.add(new GraphTurn("card-2", "turn-2", "lane", true));
        List<String> briefs = new ArrayList<String>();
        String reply = "intent-pass: 1\n"
                + "act:\n- warm born stated\n- hearth born stated\n"
                + "shift: none\n"
                + "cell:\n- turn-1 warm\n- turn-1 hearth\n";
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                return reply;
            }
        };
        int applied = GraphDslDriver.grow(model, turns, door, null, false);
        assertEquals(1, applied);
        assertEquals(1, briefs.size());
        String brief = briefs.get(0);
        assertTrue(brief.contains("opening: turn\n"));
        assertTrue(brief.contains("- turn-1 bird\n"));
        assertTrue(brief.contains("- turn-2 lane\n"));
        assertTrue(brief.contains("mood:\n- warm\n- hearth\n"));
        assertTrue(brief.contains("An aim that is not on the graph yet is a new intent node."));
        assertTrue(brief.contains("Insert each new aim through this ask."));
        assertTrue(brief.contains("Resolve each new aim against the turns up to this point."));
        assertFalse(brief.contains("These aims are already intents."));
        assertFalse(brief.contains("- warm stated\n"));
        assertTrue(model.hasIntent("warm"));
        assertTrue(model.hasIntent("hearth"));
        assertTrue(model.hasIntent("house"));
        assertFalse(model.moodNew());
        assertTrue(model.moodAim("warm"));

        String later = GraphDslDriver.brief(model, turns, turns, 1, 1, "turn");
        assertTrue(later.contains("These aims are already intents."));
        assertTrue(later.contains("- warm stated\n"));
        assertFalse(later.contains("An aim that is not on the graph yet is a new intent node."));
    }

    /**
     * A bare mood intent that the next turn has not finished stays on the graph.
     * An aim that is not an intent yet stays off the graph.
     * The house intent still leaves with the clear.
     */
    // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
    @Test
    void vacantKeepsAnUnprocessedMoodIntent() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("house");
        model.ignoreMood();
        model.armMoodTurn();
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        assertTrue(model.moodNew());
        model.addIntent("warm");
        model.vacant();
        assertTrue(model.hasIntent("warm"));
        assertFalse(model.hasIntent("hearth"));
        assertFalse(model.hasIntent("house"));
        assertTrue(model.moodNew());
    }

    /**
     * Mood was off. The graph already holds an aim. Turning mood on seats the words.
     * The next ask hears the earlier turn, including a turn that is not carried.
     * A birth that cites that turn lands. The mood intent stays.
     */
    // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
    @Test
    void aReactivatedMoodIntentHearsTheConversation() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("house");
        model.seatMood(GraphModel.moodWords("warm"), true, "warm");
        assertTrue(model.hasIntent("warm"));
        assertFalse(model.moodNew());
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird", false));
        turns.add(new GraphTurn("card-2", "turn-2", "lane", true));
        List<String> briefs = new ArrayList<String>();
        String reply = "intent-pass: 1\n"
                + "act:\n- porch born stated\n"
                + "shift: none\n"
                + "cell:\n- turn-1 porch\n";
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                return reply;
            }
        };
        int applied = GraphDslDriver.grow(model, turns, door, null, false);
        assertEquals(1, applied);
        assertEquals(1, briefs.size());
        String brief = briefs.get(0);
        assertTrue(brief.contains("opening: turn\n"));
        assertTrue(brief.contains("- turn-1 bird\n"));
        assertTrue(brief.contains("- turn-2 lane\n"));
        assertTrue(brief.contains("Resolve each mood aim against the turns up to this point."));
        assertTrue(brief.contains("Do not drop them."));
        assertFalse(brief.contains("An aim that is not on the graph yet is a new intent node."));
        assertTrue(model.hasIntent("porch"));
        assertTrue(model.hasIntent("warm"));
        assertTrue(model.hasIntent("house"));
    }

    /**
     * Reset Layout lays the graph again. The bare mood intent stays seated.
     */
    // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
    @Test
    void resetLayoutKeepsAnUnprocessedMoodIntent() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("house");
        model.seatMood(GraphModel.moodWords("warm"), true, "warm");
        assertTrue(model.hasIntent("warm"));
        assertFalse(model.moodNew());
        final GraphPane pane = new GraphPane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.showPage(11);
                pane.strip().press("RESET LAYOUT");
            }
        });
        long start = System.currentTimeMillis();
        while (!pane.layeredLayout().placed("warm") || !pane.layeredLayout().placed("house")) {
            if (System.currentTimeMillis() - start > 2000) {
                break;
            }
            Thread.sleep(15);
        }
        assertTrue(pane.layeredLayout().placed("warm"));
        assertTrue(pane.layeredLayout().placed("house"));
        assertTrue(model.hasIntent("warm"));
        assertTrue(model.hasIntent("house"));
    }

    /**
     * The method builds one turn named turn-1 on card-1 whose text is bird.
     *
     * @return The turn list.
     */
    private static List<GraphTurn> turns() {
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        return turns;
    }

    /**
     * The method builds a door that records each brief and answers with an empty pass.
     * The door does not call a model.
     *
     * @param briefs The list that receives each brief.
     * @return The script door.
     */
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
/*****************************************************************************************
 * End of Class: GraphMoodTest.java 122026
 ****************************************************************************************/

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

import org.junit.jupiter.api.Test;

/**
 * The hydrate proof runs in memory.
 * The door is a script. The proof does not call a model.
 *
 * @author clayl (2026-11-24)
 */
class GraphHydrateTest {

    /**
     * An empty model imports one turn whose text is the bird sees the house.
     * The script answers with a block that births shelter as inferred and attaches the meat word bird.
     * The import applies one step and asks the door once.
     * One feed names card-1 and shelter.
     * The import does not add a second intent.
     */
    @Test
    void anEmptyGraphTakesTheConversation() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "the bird sees the house"));
        Script door = new Script();
        door.add(block("turn-1", "shelter", "bird"));
        Kept kept = new Kept();

        int applied = GraphDslDriver.importEmpty(model, turns, door, kept);

        assertEquals(1, applied);
        assertEquals(1, door.asked);
        assertTrue(model.hasIntent("shelter"));
        assertEquals("inferred", model.mark("shelter"));
        assertEquals(List.of("bird"), model.meatWords("shelter"));
        assertEquals(1, kept.feeds.size());
        assertEquals("card-1", kept.feeds.get(0)[0]);
        assertEquals("shelter", kept.feeds.get(0)[1]);
    }

    /**
     * A model that already holds house is offered one turn and a shelter block.
     * The empty import applies nothing and does not ask the door.
     * House stays, and shelter is not added.
     * The held graph is not replaced.
     */
    @Test
    void aVaultGraphIsNotReplaced() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("house");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        Script door = new Script();
        door.add(block("turn-1", "shelter", "bird"));

        int applied = GraphDslDriver.importEmpty(model, turns, door, null);

        assertEquals(0, applied);
        assertEquals(0, door.asked);
        assertTrue(model.hasIntent("house"));
        assertFalse(model.hasIntent("shelter"));
    }

    /**
     * The first reply has no act and starts with the preface talk sits above.
     * The second reply is a shelter block.
     * The import applies one step and asks the door twice.
     * Shelter lands.
     * The stored repair starts with the missing-act fault and does not keep the preface.
     */
    @Test
    void oneRepairFollowsAMissingAct() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        Script door = new Script();
        door.add("talk sits above\nintent-pass: 1\nturn: turn-1\n");
        door.add(block("turn-1", "shelter", "bird"));
        Kept kept = new Kept();

        int applied = GraphDslDriver.importEmpty(model, turns, door, kept);

        assertEquals(1, applied);
        assertEquals(2, door.asked);
        assertTrue(model.hasIntent("shelter"));
        assertTrue(door.repairs.get(0).startsWith("intent-repair: 1\nfault: missing act\n"));
        assertFalse(door.repairs.get(0).contains("talk sits above"));
    }

    /**
     * The first reply has no act, and the second reply still has no act.
     * The import applies nothing, the intent count stays zero, and the door is asked twice.
     * The step does not land a node.
     */
    @Test
    void aSecondFaultLeavesTheStepOff() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        Script door = new Script();
        door.add("intent-pass: 1\nturn: turn-1\n");
        door.add("intent-pass: 1\nturn: turn-1\nshift:\n- none\n");

        int applied = GraphDslDriver.importEmpty(model, turns, door, null);

        assertEquals(0, applied);
        assertEquals(0, model.intentCount());
        assertEquals(2, door.asked);
    }

    /**
     * A shelter birth names the glue word the and the meat word bird, and a cell line names missing.
     * The apply keeps only bird as meat.
     * Missing is not born, and one feed is kept.
     * The glue word and the stray cell name do not become intents.
     */
    @Test
    void aGlueWordIsDroppedAndACellLineDoesNotBirth() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        String reply = "intent-pass: 1\n"
                + "act:\n- shelter born inferred\n"
                + "shift:\n- shelter added\n"
                + "meat:\n- the on shelter\n- bird on shelter\n"
                + "evidence:\n- shelter sees bird\n"
                + "cell:\n- turn-1 shelter\n- turn-1 missing\n";
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "the bird"));
        List<String[]> feeds = new ArrayList<String[]>();

        GraphDslDriver.apply(model, turns, turns, reply, feeds);

        assertEquals(List.of("bird"), model.meatWords("shelter"));
        assertFalse(model.hasIntent("missing"));
        assertEquals(1, feeds.size());
    }

    /**
     * Opening fresh drops a retired line and a dropped line.
     * The reply retires shelter and drops shelter, and the fault read is null.
     * A block that holds only those lines places nothing.
     * The block is not refused.
     * The test does not apply the reply.
     */
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    @Test
    void aFreshDropIsAFault() {
        GraphModel model = new GraphModel("conversation-1");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        String reply = "intent-pass: 1\n"
                + "act:\n- shelter retired\n"
                + "shift:\n- shelter dropped\n";

        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply));
    }

    /**
     * Opening fresh keeps a birth that sits beside a dropped line.
     * The reply births shelter and retires kettle, and the fault read is null.
     * Grow applies one step.
     * Shelter is present.
     * The dropped aim is not born and is not quieted.
     */
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    @Test
    void aFreshBirthStaysBesideADroppedLine() throws Exception {
        GraphModel model = new GraphModel("born");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        String reply = "intent-pass: 1\n"
                + "act:\n- shelter born stated\n- kettle retired stated\n"
                + "shift:\n- shelter added\n- kettle dropped\n";
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                return reply;
            }
        };

        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply));
        assertEquals(1, GraphDslDriver.grow(model, turns, door, null, true));
        assertTrue(model.hasIntent("shelter"));
        assertFalse(model.hasIntent("kettle"));
        assertFalse(model.quiet("kettle"));
    }

    /**
     * Shelter is pinned, and a pass with an empty act and an empty shift is offered.
     * The fault is missing echo.
     * The same text plus a kept pin of shelter has no fault.
     * The test does not apply the block and does not unpin shelter.
     */
    @Test
    void aStoredPinMustBeEchoed() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.pin("shelter");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        String missing = "intent-pass: 1\nact:\n- none\nshift:\n- none\n";
        String echoed = missing + "constraint-kept:\n- pin shelter\n";

        assertEquals("missing echo", GraphDslDriver.fault(model, turns, turns, "import", missing));
        assertEquals(null, GraphDslDriver.fault(model, turns, turns, "import", echoed));
    }

    /**
     * The model holds only the map phrase conversation-map, with the meat words github yeehaw.
     * An empty import of a shelter block applies one step and asks the door once.
     * Shelter lands, and conversation-map is gone.
     * The map phrase does not keep the old graph.
     */
    @Test
    void aMapPhraseIsNotAKeptGraph() throws Exception {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("conversation-map");
        model.takeWords("conversation-map", "github yeehaw");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "the bird sees the house"));
        Script door = new Script();
        door.add(block("turn-1", "shelter", "bird"));

        int applied = GraphDslDriver.importEmpty(model, turns, door, null);

        assertEquals(1, applied);
        assertEquals(1, door.asked);
        assertTrue(model.hasIntent("shelter"));
        assertFalse(model.hasIntent("conversation-map"));
    }

    /**
     * A block that births conversation-map faults as a name.
     * An empty model is not a phrase graph.
     * A model that holds only conversation-map is a phrase graph.
     * Adding shelter beside that name makes the phrase-graph read false again.
     * The test does not apply the reply.
     */
    @Test
    void aMapNameIsAFault() {
        GraphModel model = new GraphModel("conversation-1");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        String reply = block("turn-1", "conversation-map", "bird");

        assertEquals("name", GraphDslDriver.fault(model, turns, turns, "import", reply));
        assertTrue(GraphDslDriver.phraseGraph(model) == false);
        model.addIntent("conversation-map");
        assertTrue(GraphDslDriver.phraseGraph(model));
        model.addIntent("shelter");
        assertTrue(GraphDslDriver.phraseGraph(model) == false);
    }

    /**
     * A bracketed aim porch light is born inferred, with the meat word bulb.
     * The fault read is null, and the apply stores the aim without the brackets.
     * The meat is bulb, and the one feed names porch light.
     * The brackets are not stored on the aim.
     */
    @Test
    void aPhraseAimIsKept() {
        GraphModel model = new GraphModel("conversation-1");
        String reply = "intent-pass: 1\n"
                + "act:\n- [porch light] born inferred\n"
                + "shift:\n- [porch light] added\n"
                + "meat:\n- bulb on [porch light]\n"
                + "evidence:\n- [porch light] sees bulb\n"
                + "cell:\n- turn-1 [porch light]\n";
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "the porch light"));
        List<String[]> feeds = new ArrayList<String[]>();

        assertEquals(null, GraphDslDriver.fault(model, turns, turns, "fresh", reply));
        GraphDslDriver.apply(model, turns, turns, reply, feeds);

        assertTrue(model.hasIntent("porch light"));
        assertEquals(List.of("bulb"), model.meatWords("porch light"));
        assertEquals(1, feeds.size());
        assertEquals("porch light", feeds.get(0)[1]);
    }

    /**
     * The same aim porch light is written with no brackets, and the meat word is bulb.
     * The fault read is null, and the apply stores porch light with that meat.
     * Brackets are not required.
     */
    @Test
    void anUnbracketedPhraseIsTheSameAim() {
        GraphModel model = new GraphModel("conversation-1");
        String reply = "intent-pass: 1\n"
                + "act:\n- porch light born inferred\n"
                + "shift:\n- porch light added\n"
                + "meat:\n- bulb on porch light\n"
                + "cell:\n- turn-1 porch light\n";
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "the porch light"));

        assertEquals(null, GraphDslDriver.fault(model, turns, turns, "fresh", reply));
        GraphDslDriver.apply(model, turns, turns, reply, new ArrayList<String[]>());
        assertTrue(model.hasIntent("porch light"));
        assertEquals(List.of("bulb"), model.meatWords("porch light"));
    }

    /**
     * Four words land. The preferred count stays 3. The cap is 4.
     * A four-word birth has no fault and becomes an intent.
     * A fifth word on the next line is dropped. The birth beside it lands.
     * Kettle is born, and the five-word aim is not.
     */
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    @Test
    void fourWordsIsALineFault() {
        GraphModel model = new GraphModel("conversation-1");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        String reply = "intent-pass: 1\n"
                + "act:\n- one two three four born inferred\n"
                + "shift:\n- none\n";

        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply));
        GraphDslDriver.apply(model, turns, turns, reply, new ArrayList<String[]>());
        assertTrue(model.hasIntent("one two three four"));

        GraphModel beside = new GraphModel("conversation-1");
        String mixed = "intent-pass: 1\n"
                + "act:\n- kettle born stated\n- one two three four five born stated\n"
                + "shift:\n- none\n";
        assertNull(GraphDslDriver.fault(beside, turns, turns, "fresh", mixed));
        GraphDslDriver.apply(beside, turns, turns, mixed, new ArrayList<String[]>());
        assertTrue(beside.hasIntent("kettle"));
        assertFalse(beside.hasIntent("one two three four five"));
    }

    /**
     * A bad line drops. The birth beside it lands.
     * The reply mixes a kettle birth, two phrase births, a five-word birth, an unknown person key, two relations, and one evidence line.
     * An unknown key is skipped. Evidence keeps the proof and the card.
     * Kettle, harbor light, and bank of england land, and the five-word aim does not.
     * Kettle supports harbor light and sits bank of england.
     * Kettle keeps both known cards, and the two new aims keep the window card.
     * A birth with no cell carries the window card.
     * The aim counts come from the yaml keys.
     * A preferred count of 3 and a cap of 4 are read back, a pair above 8 is clamped to 8, and a text with no keys stays at 3 and 4.
     * The live counts stay 3 and 4.
     */
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    @Test
    void aPassingLineLandsBesideABadLine() {
        List<GraphTurn> known = new ArrayList<GraphTurn>();
        known.add(new GraphTurn("card-1", "turn-1", "bird"));
        known.add(new GraphTurn("card-2", "turn-2", "lane"));
        List<GraphTurn> window = new ArrayList<GraphTurn>();
        window.add(known.get(1));
        String reply = "intent-pass: 1\n"
                + "act:\n"
                + "- kettle born stated\n"
                + "- [harbor light] born stated\n"
                + "- [bank of england] born stated\n"
                + "- one two three four five born stated\n"
                + "person:\n"
                + "- kettle\n"
                + "shift: none\n"
                + "relation:\n"
                + "- relation kettle supports [harbor light]\n"
                + "- kettle sits bank of england\n"
                + "evidence:\n"
                + "- evidence kettle sees [bank england] turn-1\n"
                + "cell:\n"
                + "- turn-9 kettle\n";
        GraphModel model = new GraphModel("talk");
        assertNull(GraphDslDriver.fault(model, known, window, "fresh", reply, false));
        List<String[]> feeds = new ArrayList<String[]>();
        GraphDslDriver.apply(model, known, window, reply, feeds, false);
        assertTrue(model.hasIntent("kettle"));
        assertFalse(model.hasIntent("one two three four five"));
        assertEquals(List.of("harbor light"), model.targets("kettle", "supports"));
        assertEquals(List.of("bank of england"), model.targets("kettle", "sits"));
        assertEquals(List.of("card-1", "card-2"), model.referencedCards("kettle"));
        assertEquals(List.of("card-2"), model.referencedCards("harbor light"));
        assertEquals(List.of("card-2"), model.referencedCards("bank of england"));
        assertEquals(3, feeds.size());
        assertEquals("card-2", feeds.get(0)[0]);
        assertEquals("kettle", feeds.get(0)[1]);
        assertEquals("harbor light", feeds.get(1)[1]);
        assertEquals("bank of england", feeds.get(2)[1]);

        int[] pair = GraphDslDriver.aimLimits(
                "casserole:\n  graph:\n    aim-words: 3\n    aim-words-max: 4\n");
        assertEquals(3, pair[0]);
        assertEquals(4, pair[1]);
        int[] high = GraphDslDriver.aimLimits(
                "casserole:\n  graph:\n    aim-words: 9\n    aim-words-max: 20\n");
        assertEquals(8, high[0]);
        assertEquals(8, high[1]);
        int[] missing = GraphDslDriver.aimLimits("nope");
        assertEquals(3, missing[0]);
        assertEquals(4, missing[1]);
        assertEquals(3, GraphDslDriver.aimWords());
        assertEquals(4, GraphDslDriver.aimWordsMax());
    }

    /**
     * Shelter and lane are born together, shelter carries four meat words, and lane carries bird and stone.
     * Shelter supports lane.
     * The fault read is null, and the apply keeps both meat lists and that supports target.
     * The word edges of bird name both shelter and lane.
     * The extra meat words are not dropped.
     */
    @Test
    void manyMeatWordsAndARelationStay() {
        GraphModel model = new GraphModel("conversation-1");
        String reply = "intent-pass: 1\n"
                + "act:\n- shelter born inferred\n- lane born inferred\n"
                + "shift:\n- shelter added\n- lane added\n"
                + "meat:\n- bird on shelter\n- roof on shelter\n- nest on shelter\n- sky on shelter\n"
                + "- bird on lane\n- stone on lane\n"
                + "relation:\n- shelter supports lane\n"
                + "evidence:\n- shelter sees bird\n- lane sees stone\n"
                + "cell:\n- turn-1 shelter\n- turn-1 lane\n";
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird roof nest sky stone lane"));

        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply));
        GraphDslDriver.apply(model, turns, turns, reply, new ArrayList<String[]>());

        assertEquals(List.of("bird", "roof", "nest", "sky"), model.meatWords("shelter"));
        assertEquals(List.of("bird", "stone"), model.meatWords("lane"));
        assertEquals(List.of("lane"), model.targets("shelter", "supports"));
        assertTrue(model.wordEdges("bird").contains("shelter"));
        assertTrue(model.wordEdges("bird").contains("lane"));
    }

    /**
     * Three turns are planned, and the first two texts are 7000 characters each.
     * The step plan has two groups.
     * The first group holds one turn, and the second group holds the other two.
     * The method does not ask a door.
     */
    @Test
    void aLongConversationStaysInSteps() {
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", words(7000)));
        turns.add(new GraphTurn("card-2", "turn-2", words(7000)));
        turns.add(new GraphTurn("card-3", "turn-3", "lane"));

        List<List<GraphTurn>> plan = GraphDslDriver.steps(turns);

        assertEquals(2, plan.size());
        assertEquals(1, plan.get(0).size());
        assertEquals(2, plan.get(1).size());
    }

    /**
     * An empty model grows two turns, and the door answers shelter for the first brief and porch for the second.
     * Grow applies both steps.
     * The first brief opens fresh and carries no role line.
     * The second brief opens as turn and carries no role line, no already-read line, and no fallen line.
     * Both aims land.
     */
    @Test
    void aFreshGraphGrowsTurnByTurn() throws Exception {
        GraphModel model = new GraphModel("born");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        turns.add(new GraphTurn("card-2", "turn-2", "lane"));
        final List<String> briefs = new ArrayList<String>();
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                if (briefs.size() == 1) {
                    return block("turn-1", "shelter", "bird");
                }
                return block("turn-2", "porch", "lane");
            }
        };
        int applied = GraphDslDriver.grow(model, turns, door, null);
        assertEquals(2, applied);
        assertEquals(2, briefs.size());
        assertTrue(briefs.get(0).contains("opening: fresh\n"));
        assertFalse(briefs.get(0).contains("role:"));
        assertTrue(briefs.get(1).contains("opening: turn\n"));
        assertFalse(briefs.get(1).contains("role:"));
        assertFalse(briefs.get(1).contains("already-read:"));
        assertFalse(briefs.get(1).contains("fallen:"));
        assertTrue(model.hasIntent("shelter"));
        assertTrue(model.hasIntent("porch"));
    }

    /**
     * A model that already holds shelter is offered two turns, and the door answers only the newest porch block.
     * Grow applies one step, and the one brief opens as turn.
     * Shelter stays, and porch lands.
     * A later empty import applies nothing.
     * The held aim is not replaced.
     */
    @Test
    void aHeldGraphGrowsOnlyTheNewestTurn() throws Exception {
        GraphModel model = new GraphModel("held");
        model.addIntent("shelter");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        turns.add(new GraphTurn("card-2", "turn-2", "lane"));
        final List<String> briefs = new ArrayList<String>();
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                return block("turn-2", "porch", "lane");
            }
        };
        int applied = GraphDslDriver.grow(model, turns, door, null);
        assertEquals(1, applied);
        assertEquals(1, briefs.size());
        assertTrue(briefs.get(0).contains("opening: turn\n"));
        assertTrue(model.hasIntent("shelter"));
        assertTrue(model.hasIntent("porch"));
        assertEquals(0, GraphDslDriver.importEmpty(model, turns, door, null));
    }

    /**
     * The method checks a thought block lands the turn.
     * The first message is prose, and its thought is the shelter block.
     * The message is prose. The ask count stays one. The land runs once.
     * Two turns apply, the door is asked twice, and both lands run.
     * The first brief opens fresh, and the second brief opens as turn.
     * The next turn still opens as turn.
     * Shelter and porch both land.
     */
    @Test
    void aThoughtBlockLandsTheTurn() throws Exception {
        GraphModel model = new GraphModel("born");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        turns.add(new GraphTurn("card-2", "turn-2", "lane"));
        final List<String> briefs = new ArrayList<String>();
        final int[] lands = new int[1];
        Scripted door = new Scripted(briefs);
        door.add("The note names the aim in prose.", block("turn-1", "shelter", "bird"));
        door.add(block("turn-2", "porch", "lane"), "");
        int applied = GraphDslDriver.grow(model, turns, door, new GraphDslDriver.Land() {
            @Override
            public void land(List<String[]> feeds) {
                lands[0]++;
            }
        });
        assertEquals(2, applied);
        assertEquals(2, door.asks);
        assertEquals(2, lands[0]);
        assertTrue(briefs.get(0).contains("opening: fresh\n"));
        assertTrue(briefs.get(1).contains("opening: turn\n"));
        assertTrue(model.hasIntent("shelter"));
        assertTrue(model.hasIntent("porch"));
    }

    /**
     * The method checks a passing message keeps its own block.
     * The message births shelter, and the thought births porch.
     * Grow applies one step and asks once.
     * The thought holds a different aim. That aim stays off the model.
     * Shelter lands, and porch does not.
     */
    @Test
    void aPassingMessageIgnoresTheThought() throws Exception {
        GraphModel model = new GraphModel("born");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        Scripted door = new Scripted(new ArrayList<String>());
        door.add(block("turn-1", "shelter", "bird"), block("turn-1", "porch", "lane"));
        int applied = GraphDslDriver.grow(model, turns, door, null);
        assertEquals(1, applied);
        assertEquals(1, door.asks);
        assertTrue(model.hasIntent("shelter"));
        assertFalse(model.hasIntent("porch"));
    }

    /**
     * The method checks a miss on both texts asks once more.
     * The first pair is prose on both sides, and the repair message stays prose while its thought births shelter.
     * Grow applies one step, asks twice, and lands once.
     * A repair thought that passes lands. Two misses leave the model empty.
     * A second model whose two pairs are both prose applies nothing, asks twice, lands nothing, and stays empty.
     */
    @Test
    void aMissedPairHearsTheRepairThought() throws Exception {
        GraphModel model = new GraphModel("born");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        final int[] lands = new int[1];
        Scripted door = new Scripted(new ArrayList<String>());
        door.add("The note names the aim in prose.", "still prose");
        door.add("The repair stays prose.", block("turn-1", "shelter", "bird"));
        int applied = GraphDslDriver.grow(model, turns, door, new GraphDslDriver.Land() {
            @Override
            public void land(List<String[]> feeds) {
                lands[0]++;
            }
        });
        assertEquals(1, applied);
        assertEquals(2, door.asks);
        assertEquals(1, lands[0]);
        assertTrue(model.hasIntent("shelter"));

        GraphModel empty = new GraphModel("empty");
        Scripted missed = new Scripted(new ArrayList<String>());
        missed.add("prose", "prose");
        missed.add("prose", "prose");
        final int[] quiet = new int[1];
        int none = GraphDslDriver.grow(empty, turns, missed, new GraphDslDriver.Land() {
            @Override
            public void land(List<String[]> feeds) {
                quiet[0]++;
            }
        });
        assertEquals(0, none);
        assertEquals(2, missed.asks);
        assertEquals(0, quiet[0]);
        assertEquals(0, empty.intentCount());
    }

    /**
     * The method checks the light brief names the aim and leaves the meat off the wire.
     * Shelter already carries the meat word bird, and the fast walk is asked.
     * The first reply is prose, so the repair resends that short brief, and a light porch block then births the aim.
     * A short reply still births the aim. The repair resends that short brief.
     * The light brief names shelter as stated and does not carry bird, a role line, or carried meat.
     * Porch lands with no meat, and shelter keeps bird.
     * The deep walk is asked once with the fast flag off, and that brief also leaves bird and carried meat off the wire.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    @Test
    void aFastWalkLeavesMeatOffTheWire() throws Exception {
        GraphModel model = new GraphModel("fast");
        model.addIntent("shelter");
        model.takeWords("shelter", "bird");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "nest"));
        turns.add(new GraphTurn("card-2", "turn-2", "lane"));
        final List<String> briefs = new ArrayList<String>();
        final boolean[] flagged = new boolean[1];
        final boolean[] light = new boolean[1];
        final int[] asks = new int[1];
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                asks[0]++;
                if (asks[0] == 1) {
                    return "The note stays prose.";
                }
                return lightBlock("turn-2", "porch");
            }

            @Override
            public String thought() {
                return "";
            }

            @Override
            public void fast(boolean on) {
                flagged[0] = true;
                light[0] = on;
            }
        };
        int applied = GraphDslDriver.grow(model, turns, door, null, true);
        assertEquals(1, applied);
        assertEquals(2, asks[0]);
        assertTrue(flagged[0]);
        assertTrue(light[0]);
        assertTrue(briefs.get(0).contains("- shelter stated\n"));
        assertFalse(briefs.get(0).contains("role:"));
        assertFalse(briefs.get(0).contains("evidence: waits\n"));
        assertFalse(briefs.get(0).contains("carried meat"));
        assertFalse(briefs.get(0).contains("bird"));
        assertTrue(briefs.get(1).startsWith("intent-repair: 1\n"));
        assertFalse(briefs.get(1).contains("carried meat"));
        assertTrue(model.hasIntent("shelter"));
        assertTrue(model.hasIntent("porch"));
        assertEquals(List.of("bird"), model.meatWords("shelter"));
        assertTrue(model.meatWords("porch").isEmpty());

        GraphModel deep = new GraphModel("deep");
        deep.addIntent("shelter");
        deep.takeWords("shelter", "bird");
        final List<String> deepBriefs = new ArrayList<String>();
        final boolean[] deepFlag = new boolean[1];
        final boolean[] deepOn = new boolean[] {true};
        GraphDoor deepDoor = new GraphDoor() {
            @Override
            public String ask(String brief) {
                deepBriefs.add(brief);
                return block("turn-2", "porch", "lane");
            }

            @Override
            public void fast(boolean on) {
                deepFlag[0] = true;
                deepOn[0] = on;
            }
        };
        int deepApplied = GraphDslDriver.grow(deep, turns, deepDoor, null);
        assertEquals(1, deepApplied);
        assertTrue(deepFlag[0]);
        assertFalse(deepOn[0]);
        assertFalse(deepBriefs.get(0).contains("carried meat"));
        assertFalse(deepBriefs.get(0).contains("bird"));
        assertTrue(deepBriefs.get(0).contains("- shelter stated\n"));
        assertFalse(deepBriefs.get(0).contains("role:"));
    }

    /**
     * A light cell line carries the card. Evidence stays empty.
     * A fresh light block births kettle, the fault read is null, and the apply keeps one feed from cell-9 to kettle.
     * The held evidence stays empty, and the one carry names kettle and cell-9.
     * Exclude speaks that card.
     * The notice reads cell-9 excluded.
     */
    // @aa-sdd L40 aetheris-plan-f-345.001.md FINESSE:f-345
    @Test
    void aLightCellLineSpeaksTheCard() {
        GraphModel model = new GraphModel("conversation-1");
        String reply = lightBlock("turn-1", "kettle");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("cell-9", "turn-1", "water"));
        List<String[]> feeds = new ArrayList<String[]>();
        List<String> cards = new ArrayList<String>();

        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply));
        GraphDslDriver.apply(model, turns, turns, reply, feeds);
        model.hear(new GraphModelListener() {
            @Override
            public void notice(String card, String mark) {
                cards.add(card + " " + mark);
            }
        });
        model.exclude("kettle");

        assertTrue(model.heldEvidence().isEmpty());
        assertEquals(1, model.heldCarries().size());
        assertEquals("kettle", model.heldCarries().get(0)[0]);
        assertEquals("cell-9", model.heldCarries().get(0)[1]);
        assertEquals(1, feeds.size());
        assertEquals("cell-9", feeds.get(0)[0]);
        assertEquals("kettle", feeds.get(0)[1]);
        assertEquals(List.of("cell-9 excluded"), cards);
    }

    /**
     * A deep sees line still passes with no cell line.
     * The reply births shelter with the meat word bird and a sees line, and it has no cell line.
     * The fault read is null, and the apply keeps one evidence row for card-1.
     * Exclude speaks the window card. The light carry stays empty.
     * The walk of shelter still names card-1, and the notice reads card-1 excluded.
     * The role line stays off the ask.
     * The fresh brief still contains the intent-ask line.
     */
    // @aa-sdd L40 aetheris-plan-f-345.001.md FINESSE:f-345
    @Test
    void aDeepSeesLineSpeaksWithoutACarry() {
        GraphModel model = new GraphModel("conversation-1");
        String reply = "intent-pass: 1\n"
                + "act:\n- shelter born inferred\n"
                + "shift:\n- shelter added\n"
                + "meat:\n- bird on shelter\n"
                + "evidence:\n- shelter sees bird\n";
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird"));
        List<String> cards = new ArrayList<String>();
        String deepBrief = GraphDslDriver.brief(model, turns, turns, 1, 1, "fresh");

        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply));
        GraphDslDriver.apply(model, turns, turns, reply, new ArrayList<String[]>());
        model.hear(new GraphModelListener() {
            @Override
            public void notice(String card, String mark) {
                cards.add(card + " " + mark);
            }
        });
        model.exclude("shelter");

        assertFalse(deepBrief.contains("role:"));
        assertTrue(deepBrief.contains("intent-ask: 1\n"));
        assertTrue(model.heldCarries().isEmpty());
        assertEquals(1, model.heldEvidence().size());
        assertEquals("card-1", model.heldEvidence().get(0)[1]);
        assertTrue(model.walk("shelter").contains("card-1"));
        assertEquals(List.of("card-1 excluded"), cards);
    }

    /**
     * A later cell line carries a second card for an aim already on the graph.
     * A fresh light block births kettle from cell-1, and a later turn with an empty act adds the cell-2 line.
     * Both fault reads are null.
     * Evidence stays empty, and the two carries name cell-1 and cell-2.
     * Exclude speaks both cards.
     */
    // @aa-sdd L40 aetheris-plan-f-345.001.md FINESSE:f-345
    @Test
    void aLaterCellLineAddsASecondCard() {
        GraphModel model = new GraphModel("conversation-1");
        List<GraphTurn> known = new ArrayList<GraphTurn>();
        known.add(new GraphTurn("cell-1", "turn-1", "water"));
        known.add(new GraphTurn("cell-2", "turn-2", "steam"));
        List<GraphTurn> first = new ArrayList<GraphTurn>();
        first.add(known.get(0));
        List<GraphTurn> window = new ArrayList<GraphTurn>();
        window.add(known.get(1));
        String later = "intent-pass: 1\n"
                + "act: none\n"
                + "shift: none\n"
                + "cell:\n- turn-2 kettle\n";
        List<String> cards = new ArrayList<String>();

        assertNull(GraphDslDriver.fault(model, known, first, "fresh", lightBlock("turn-1", "kettle")));
        GraphDslDriver.apply(model, known, first, lightBlock("turn-1", "kettle"), new ArrayList<String[]>());
        assertNull(GraphDslDriver.fault(model, known, window, "turn", later));
        GraphDslDriver.apply(model, known, window, later, new ArrayList<String[]>());
        model.hear(new GraphModelListener() {
            @Override
            public void notice(String card, String mark) {
                cards.add(card);
            }
        });
        model.exclude("kettle");

        assertTrue(model.heldEvidence().isEmpty());
        assertEquals(2, model.heldCarries().size());
        assertEquals("cell-1", model.heldCarries().get(0)[1]);
        assertEquals("cell-2", model.heldCarries().get(1)[1]);
        assertEquals(List.of("cell-1", "cell-2"), cards);
    }

    /**
     * A birth stands on one born line and one cell line.
     * The fresh reply births kettle with an empty shift and one cell line, and the fault read is null.
     * The shift group is empty. The mark is inferred.
     * The apply keeps one feed from cell-9 to kettle.
     * An added line with no birth is not a fault.
     * A later turn omits already-read and fallen. The aim list leaves the meat words off.
     * The deep brief and the light brief both name kettle as inferred and omit already-read, fallen, reinforced, echo, cell-line, and carried meat.
     */
    // @aa-sdd L40 aetheris-plan-f-347.001.md FINESSE:f-347
    @Test
    void aBirthStandsOnOneVerb() {
        GraphModel model = new GraphModel("conversation-1");
        String reply = "intent-pass: 1\n"
                + "act:\n- kettle born\n"
                + "shift: none\n"
                + "cell:\n- turn-1 kettle\n";
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("cell-9", "turn-1", "water"));
        List<String[]> feeds = new ArrayList<String[]>();
        String stray = "intent-pass: 1\nact: none\nshift:\n- kettle added\n";

        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply));
        GraphDslDriver.apply(model, turns, turns, reply, feeds);
        // An added line with no birth is dropped. The turn is not refused.
        assertNull(GraphDslDriver.fault(model, turns, turns, "turn", stray));

        assertTrue(model.hasIntent("kettle"));
        assertEquals("inferred", model.mark("kettle"));
        assertEquals(1, feeds.size());
        assertEquals("cell-9", feeds.get(0)[0]);
        assertEquals("kettle", feeds.get(0)[1]);

        List<GraphTurn> known = new ArrayList<GraphTurn>();
        known.add(turns.get(0));
        known.add(new GraphTurn("cell-4", "turn-4", "steam"));
        List<GraphTurn> window = new ArrayList<GraphTurn>();
        window.add(known.get(1));
        String brief = GraphDslDriver.brief(model, known, window, 1, 1, "turn");
        String light = GraphDslDriver.briefFast(model, known, window, 1, 1, "turn");

        assertFalse(brief.contains("already-read:"));
        assertFalse(brief.contains("fallen:"));
        assertFalse(brief.contains("carried meat"));
        assertFalse(brief.contains("reinforced"));
        assertTrue(brief.contains("- kettle inferred\n"));
        assertFalse(brief.contains("cell-line:"));
        assertFalse(brief.contains("echo:"));
        assertFalse(light.contains("already-read:"));
        assertFalse(light.contains("fallen:"));
        assertFalse(light.contains("reinforced"));
        assertFalse(light.contains("echo:"));
        assertFalse(light.contains("cell-line:"));
        assertTrue(light.contains("- kettle inferred\n"));
    }

    /**
     * Opening turn keeps one ask.
     * Shelter is already on the model, turn-1 is carried, turn-2 is left out, and turn-3 is the sealed turn.
     * Grow applies one step, and the one brief opens as turn and names turn-3.
     * A carried earlier turn is in the window. A turn the context left out is absent.
     * The brief names the roof line and the steam line and does not name the old lane.
     * The sealed turn is last. Already-read and fallen stay off.
     * Fast and deep send that same window. Each ask ends with the invitation line.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    @Test
    void aHeldGraphReadsTheContextWindow() throws Exception {
        GraphModel model = new GraphModel("held");
        model.addIntent("shelter");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird on the roof", true));
        turns.add(new GraphTurn("card-2", "turn-2", "old lane", false));
        turns.add(new GraphTurn("card-3", "turn-3", "steam rises", false));
        final List<String> briefs = new ArrayList<String>();
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                return block("turn-3", "porch", "steam");
            }
        };

        int applied = GraphDslDriver.grow(model, turns, door, null);
        List<GraphTurn> window = GraphDslDriver.openingWindow(turns, turns.get(2));
        String deep = GraphDslDriver.brief(model, turns, window, 1, 1, "turn");
        String light = GraphDslDriver.briefFast(model, turns, window, 1, 1, "turn");

        assertEquals(1, applied);
        assertEquals(1, briefs.size());
        assertTrue(briefs.get(0).contains("opening: turn\n"));
        assertTrue(briefs.get(0).contains("turn: turn-3\n"));
        assertTrue(briefs.get(0).contains("- turn-1 bird on the roof\n"));
        assertTrue(briefs.get(0).contains("- turn-3 steam rises\n"));
        assertFalse(briefs.get(0).contains("old lane"));
        assertFalse(briefs.get(0).contains("already-read:"));
        assertFalse(briefs.get(0).contains("fallen:"));
        assertEquals(deep + GraphDslDriver.FAST_INVITE + "\n", light);
        assertFalse(deep.contains(GraphDslDriver.FAST_INVITE));
        assertEquals(light, GraphDslDriver.briefDeep(model, turns, window, 1, 1, "turn"));
        assertTrue(briefs.get(0).endsWith(GraphDslDriver.DEEP_INVITE + "\n"));
    }

    /**
     * A missing-block repair names the invitation on Fast and on Deep.
     * Any other fault keeps the paired-act rule.
     * The parser is not asked. The model is not written.
     */
    @Test
    void aMissingBlockRepairNamesTheInvitation() {
        String fast = GraphDslDriver.repair("missing block", "intent-ask: 1\n", true);
        String deep = GraphDslDriver.repair("missing block", "intent-ask: 1\n");
        String other = GraphDslDriver.repair("no such fault", "intent-ask: 1\n");

        assertTrue(fast.startsWith("intent-repair: 1\nfault: missing block\nrule: "
                + GraphDslDriver.FAST_INVITE + "\n"));
        assertTrue(deep.startsWith("intent-repair: 1\nfault: missing block\nrule: "
                + GraphDslDriver.DEEP_INVITE + "\n"));
        assertTrue(fast.endsWith("intent-ask: 1\n"));
        assertTrue(deep.endsWith("intent-ask: 1\n"));
        assertTrue(other.contains("rule: pair each act with its shift\n"));
        assertFalse(other.contains(GraphDslDriver.FAST_INVITE));
    }

    /**
     * A fresh canvas still births from the first cell alone.
     * Turn-1 and turn-3 are carried, and turn-2 is not.
     * Grow applies three steps.
     * The first brief opens fresh, names the roof line, and names neither the old lane nor the steam line.
     * A later turn reads a carried earlier turn and leaves an uncarried turn out.
     * The second brief opens as turn and names the roof line and the old lane, and it leaves the steam line out.
     * A turn after the sealed turn stays out of that ask.
     * The third brief names the roof line and the steam line, leaves the old lane out, and seals turn-3.
     * Already-read stays off the second brief.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    @Test
    void aLaterTurnReadsCarriedPriors() throws Exception {
        GraphModel model = new GraphModel("born");
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1", "bird on the roof", true));
        turns.add(new GraphTurn("card-2", "turn-2", "old lane", false));
        turns.add(new GraphTurn("card-3", "turn-3", "steam rises", true));
        final List<String> briefs = new ArrayList<String>();
        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                briefs.add(brief);
                if (briefs.size() == 1) {
                    return block("turn-1", "shelter", "bird");
                }
                if (briefs.size() == 2) {
                    return block("turn-2", "porch", "lane");
                }
                return block("turn-3", "kettle", "steam");
            }
        };

        int applied = GraphDslDriver.grow(model, turns, door, null);

        assertEquals(3, applied);
        assertTrue(briefs.get(0).contains("opening: fresh\n"));
        assertTrue(briefs.get(0).contains("- turn-1 bird on the roof\n"));
        assertFalse(briefs.get(0).contains("old lane"));
        assertFalse(briefs.get(0).contains("steam rises"));
        assertTrue(briefs.get(1).contains("opening: turn\n"));
        assertTrue(briefs.get(1).contains("- turn-1 bird on the roof\n"));
        assertTrue(briefs.get(1).contains("- turn-2 old lane\n"));
        assertFalse(briefs.get(1).contains("steam rises"));
        assertFalse(briefs.get(1).contains("already-read:"));
        assertTrue(briefs.get(2).contains("- turn-1 bird on the roof\n"));
        assertFalse(briefs.get(2).contains("old lane"));
        assertTrue(briefs.get(2).contains("- turn-3 steam rises\n"));
        assertTrue(briefs.get(2).contains("turn: turn-3\n"));
    }

    /**
     * The method builds one light intent-pass and does not apply it.
     * The act births the aim as inferred, the shift adds it, and one cell line names the card and the aim.
     * The block carries no meat and no evidence.
     *
     * @param card The card is the cell label.
     * @param intent The intent is the aim being born.
     * @return The block text.
     */
    private static String lightBlock(String card, String intent) {
        return "intent-pass: 1\n"
                + "act:\n- " + intent + " born inferred\n"
                + "shift:\n- " + intent + " added\n"
                + "cell:\n- " + card + " " + intent + "\n";
    }

    /**
     * The method returns a string of the given count of x characters.
     * It does not trim the result.
     *
     * @param count The count is the number of characters.
     * @return The text.
     */
    private static String words(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append('x');
        }
        return sb.toString();
    }

    /**
     * The method builds one intent-pass and does not apply it.
     * The turn is the card, the act births the aim as inferred, and the shift adds it.
     * The meat attaches the word, the evidence says the aim sees the word, and the cell names the card and the aim.
     *
     * @param card The card is the turn label.
     * @param intent The intent is the aim being born.
     * @param word The word is the meat attached to that aim.
     * @return The block text.
     */
    private static String block(String card, String intent, String word) {
        return "intent-pass: 1\n"
                + "turn: " + card + "\n"
                + "act:\n- " + intent + " born inferred\n"
                + "shift:\n- " + intent + " added\n"
                + "meat:\n- " + word + " on " + intent + "\n"
                + "evidence:\n- " + intent + " sees " + word + "\n"
                + "cell:\n- " + card + " " + intent + "\n";
    }

    /**
     * A scripted door answers from a message list and a thought list.
     * Each ask records the brief and returns the next message.
     * The thought read returns the thought stored by that ask.
     * The door does not parse the brief.
     */
    private static final class Scripted implements GraphDoor {
        private final List<String> briefs;
        private final List<String> messages = new ArrayList<String>();
        private final List<String> thoughts = new ArrayList<String>();
        private String heard = "";
        private int asks;

        /**
         * The constructor stores the brief list and starts with no messages.
         * The ask count starts at zero.
         * It does not copy the list.
         *
         * @param briefs The briefs list receives each ask.
         */
        private Scripted(List<String> briefs) {
            this.briefs = briefs;
        }

        /**
         * The method appends one message and one thought.
         * It does not ask.
         *
         * @param message The message is the next ask result.
         * @param thought The thought is the text stored for that ask.
         */
        private void add(String message, String thought) {
            messages.add(message);
            thoughts.add(thought);
        }

        /**
         * The method records the brief, stores the thought at the current index, and returns the matching message.
         * The ask count advances after the message is taken.
         * It does not change an earlier row.
         *
         * @param brief The brief is the text being asked.
         * @return The message for this ask.
         */
        @Override
        public String ask(String brief) {
            briefs.add(brief);
            heard = thoughts.get(asks);
            String message = messages.get(asks);
            asks++;
            return message;
        }

        /**
         * The method returns the thought stored by the last ask.
         * Before the first ask, that text is empty.
         * It does not advance the ask count.
         *
         * @return The last thought.
         */
        @Override
        public String thought() {
            return heard;
        }
    }

    /**
     * A scripted door returns queued replies in order.
     * An ask whose brief starts with the repair prefix keeps that brief.
     * The door does not repair the text itself.
     */
    private static final class Script implements GraphDoor {
        private final List<String> replies = new ArrayList<String>();
        private final List<String> repairs = new ArrayList<String>();
        private int asked;

        /**
         * The method appends one reply.
         * It does not ask.
         *
         * @param reply The reply is the next ask result.
         */
        private void add(String reply) {
            replies.add(reply);
        }

        /**
         * The method returns the next reply and advances the ask count.
         * A brief that starts with the repair prefix is kept.
         * A null brief is not kept.
         * The method does not change an earlier reply.
         *
         * @param brief The brief is the text being asked.
         * @return The reply for this ask.
         */
        @Override
        public String ask(String brief) {
            int at = asked;
            asked++;
            if (brief != null && brief.startsWith("intent-repair:")) {
                repairs.add(brief);
            }
            return replies.get(at);
        }
    }

    /**
     * A land keeps every feed row it is given.
     * A later land appends to the rows already kept.
     */
    private static final class Kept implements GraphDslDriver.Land {
        private final List<String[]> feeds = new ArrayList<String[]>();

        /**
         * The method appends the feed rows.
         * It does not clear the rows already kept.
         *
         * @param rows The rows are the feeds from one land.
         */
        @Override
        public void land(List<String[]> rows) {
            feeds.addAll(rows);
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphHydrateTest.java 122026
 ****************************************************************************************/

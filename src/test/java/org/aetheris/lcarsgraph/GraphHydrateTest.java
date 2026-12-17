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
     * A block that holds only those lines places nothing.
     * The block is not refused.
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
     * A fifth word on the next line is dropped. The birth beside it lands.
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
     * An unknown key is skipped. Evidence keeps the proof and the card.
     * A birth with no cell carries the window card.
     * The aim counts come from the yaml keys.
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
     * The message is prose. The ask count stays one. The land runs once.
     * The next turn still opens as turn.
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
     * The thought holds a different aim. That aim stays off the model.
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
     * A repair thought that passes lands. Two misses leave the model empty.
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
     * A short reply still births the aim. The repair resends that short brief.
     * The deep brief still carries the meat.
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
     * Exclude speaks that card.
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
     * Exclude speaks the window card. The light carry stays empty.
     * The role line stays off the ask.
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
     * The shift group is empty. The mark is inferred.
     * A later turn omits already-read and fallen. The aim list leaves the meat words off.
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
     * A carried earlier turn is in the window. A turn the context left out is absent.
     * The sealed turn is last. Already-read and fallen stay off.
     * Fast and deep send that same window.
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
        assertEquals(deep, light);
    }

    /**
     * A fresh canvas still births from the first cell alone.
     * A later turn reads a carried earlier turn and leaves an uncarried turn out.
     * A turn after the sealed turn stays out of that ask.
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

    private static String lightBlock(String card, String intent) {
        return "intent-pass: 1\n"
                + "act:\n- " + intent + " born inferred\n"
                + "shift:\n- " + intent + " added\n"
                + "cell:\n- " + card + " " + intent + "\n";
    }

    private static String words(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append('x');
        }
        return sb.toString();
    }

    private static String block(String card, String intent, String word) {
        return "intent-pass: 1\n"
                + "turn: " + card + "\n"
                + "act:\n- " + intent + " born inferred\n"
                + "shift:\n- " + intent + " added\n"
                + "meat:\n- " + word + " on " + intent + "\n"
                + "evidence:\n- " + intent + " sees " + word + "\n"
                + "cell:\n- " + card + " " + intent + "\n";
    }

    private static final class Scripted implements GraphDoor {
        private final List<String> briefs;
        private final List<String> messages = new ArrayList<String>();
        private final List<String> thoughts = new ArrayList<String>();
        private String heard = "";
        private int asks;

        private Scripted(List<String> briefs) {
            this.briefs = briefs;
        }

        private void add(String message, String thought) {
            messages.add(message);
            thoughts.add(thought);
        }

        @Override
        public String ask(String brief) {
            briefs.add(brief);
            heard = thoughts.get(asks);
            String message = messages.get(asks);
            asks++;
            return message;
        }

        @Override
        public String thought() {
            return heard;
        }
    }

    private static final class Script implements GraphDoor {
        private final List<String> replies = new ArrayList<String>();
        private final List<String> repairs = new ArrayList<String>();
        private int asked;

        private void add(String reply) {
            replies.add(reply);
        }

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

    private static final class Kept implements GraphDslDriver.Land {
        private final List<String[]> feeds = new ArrayList<String[]>();

        @Override
        public void land(List<String[]> rows) {
            feeds.addAll(rows);
        }
    }
}

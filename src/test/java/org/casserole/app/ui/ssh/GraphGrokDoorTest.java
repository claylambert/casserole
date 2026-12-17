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

package org.casserole.app.ui.ssh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.aetheris.lcarsgraph.GraphDesk;
import org.aetheris.lcarsgraph.GraphDoor;
import org.aetheris.swing.AetherisStage2;
import org.casserole.llm.GrokCallOptions;
import org.casserole.mood.MoodDesk;
import org.casserole.llm.GrokLlmService;
import org.casserole.llm.LlamaCppCallOptions;
import org.casserole.llm.LlamaCppLlmService;
import org.casserole.pool.PoolChat;
import org.roux.token.HeuristicTokenCounter;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * The class checks the graph door.
 * The test does not open a socket.
 *
 * @author clayl (2026-11-24)
 */
class GraphGrokDoorTest {

    /**
     * The method calls {@link GraphGrokDoor#callOptions} with thinking off.
     * {@code thinkStream} stays false.
     * {@code reasoningEffort} is high.
     * {@code sendReasoningEffort} stays true.
     * {@code maxCompletionTokens} stays the factory cap.
     */
    @Test
    void aQuietDoorLeavesTheStreamOff() {
        GrokCallOptions options = GraphGrokDoor.callOptions(false);
        assertFalse(options.thinkStream);
        assertEquals("high", options.reasoningEffort);
        assertTrue(options.sendReasoningEffort);
        assertEquals(GrokCallOptions.FACTORY_MAX_COMPLETION_TOKENS, options.maxCompletionTokens);
    }

    /**
     * The method calls {@link GraphGrokDoor#callOptions} with thinking on.
     * {@code thinkStream} is true.
     * {@code reasoningEffort} is high.
     * {@code sendReasoningEffort} stays true.
     * {@code maxCompletionTokens} stays the factory cap.
     */
    @Test
    void aThinkingDoorStreams() {
        GrokCallOptions options = GraphGrokDoor.callOptions(true);
        assertTrue(options.thinkStream);
        assertEquals("high", options.reasoningEffort);
        assertTrue(options.sendReasoningEffort);
        assertEquals(GrokCallOptions.FACTORY_MAX_COMPLETION_TOKENS, options.maxCompletionTokens);
    }

    /**
     * The method builds a door with no stored options.
     * The effort is high.
     * The completion cap is the factory cap.
     * A quiet door leaves the stream off.
     */
    @Test
    void anUnsavedSeatSendsHigh() {
        GraphGrokDoor door = new GraphGrokDoor("grok/grok-4.3-latest");
        GrokCallOptions options = door.seatedOptions();
        assertEquals("high", options.reasoningEffort);
        assertTrue(options.sendReasoningEffort);
        assertEquals(GrokCallOptions.FACTORY_MAX_COMPLETION_TOKENS, options.maxCompletionTokens);
        assertFalse(options.thinkStream);
        assertEquals("grok-4.3-latest", GraphGrokDoor.modelOf("grok/grok-4.3-latest"));
    }

    /**
     * The method keeps the stored model options on the door.
     * The effort, the cap, and the temperature stay.
     * A quiet stored stream stays off.
     */
    @Test
    void aSeatedDoorKeepsTheModelOptions() {
        GrokCallOptions options = new GrokCallOptions();
        options.sendReasoningEffort = true;
        options.reasoningEffort = "low";
        options.maxCompletionTokens = 2222;
        options.temperature = 0.25d;
        options.thinkStream = false;
        GraphGrokDoor door = new GraphGrokDoor("grok/grok-4.7", null, null, options);
        GrokCallOptions seated = door.seatedOptions();
        assertEquals("low", seated.reasoningEffort);
        assertTrue(seated.sendReasoningEffort);
        assertEquals(2222, seated.maxCompletionTokens);
        assertEquals(0.25d, seated.temperature, 0.0001d);
        assertFalse(seated.thinkStream);
        assertEquals("grok-4.7", GraphGrokDoor.modelOf("grok/grok-4.7"));
    }

    /**
     * The method checks the frontier rewrite stays inside the Grok door.
     * The word pool still reads as {@code grok-4.7} there.
     * A grok family id stays that id.
     */
    @Test
    void modelOfKeepsTheFrontierRewrite() {
        assertEquals(GraphGrokDoor.FRONTIER, GraphGrokDoor.modelOf("pool"));
        assertEquals("grok-4.7", GraphGrokDoor.modelOf("grok/grok-4.7"));
    }

    /**
     * The method checks the word pool opens the pool door.
     * A grok word and a llama word stay on the Grok door.
     * The method does not call ask on the Grok door.
     */
    @Test
    void poolWordOpensThePoolDoor() {
        Fake fake = new Fake();
        GraphDoor pool = GraphDoors.open(" pool ", "ada", false, null, null, fake);
        GraphDoor slashed = GraphDoors.open("pool/local", "ada", false, null, null, fake);
        GraphDoor grok = GraphDoors.open("grok/grok-4.7", "ada", false, null, null, fake);
        GraphDoor llama = GraphDoors.open("llama", "ada", false, null, null, fake);
        assertTrue(pool instanceof GraphPoolDoor);
        assertTrue(slashed instanceof GraphPoolDoor);
        assertTrue(grok instanceof GraphGrokDoor);
        assertTrue(llama instanceof GraphGrokDoor);
    }

    /**
     * The method checks one pool ask returns the done message.
     * The prompt starts with the preamble. The seat is the DSL seat. The boot is {@code dsl}.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    @Test
    void aPoolAskReturnsTheDoneMessage() throws Exception {
        Fake fake = new Fake();
        fake.message = "intent-pass: 1";
        GraphDoor door = GraphDoors.open("pool", "ada", false, null, null, fake);
        door.fast(true);
        String reply = door.ask("window lines");
        assertEquals("intent-pass: 1", reply);
        assertEquals("ada", fake.user);
        assertEquals(PoolChat.Seat.DSL, fake.seat);
        assertEquals("dsl", fake.boot);
        assertEquals("", fake.rules);
        assertFalse(fake.think);
        assertTrue(fake.text.startsWith("You build one graph from one cell at a time."));
        assertTrue(fake.text.endsWith("\nwindow lines"));
        assertEquals(1, times(fake.text, "You build one graph"));
    }

    /**
     * The method checks one session sends the preamble once.
     * A later ask continues that session. A new session starts again.
     * The shell seat is not used.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    @Test
    void aDslSessionSendsThePreambleOnce() throws Exception {
        Fake fake = new Fake();
        fake.message = "intent-pass: 1\nact: none\nshift: none\n";
        GraphDoor door = GraphDoors.open("pool", "ada", false, null, null, fake);
        door.fast(true);
        String firstBrief = "intent-ask: 1\nturn: turn-1\n";
        door.ask(firstBrief);
        String first = fake.text;
        assertEquals(GraphGrokDoor.preamble() + "\n" + firstBrief, first);
        assertEquals(PoolChat.Seat.DSL, fake.seat);
        assertEquals("dsl", fake.boot);
        assertEquals("", fake.rules);
        String secondBrief = "intent-ask: 1\nturn: turn-2\n";
        door.ask(secondBrief);
        String second = fake.text;
        assertTrue(second.startsWith(GraphGrokDoor.preamble() + "\n"));
        assertEquals(1, times(second, "You build one graph"));
        assertTrue(second.contains("assistant\n" + fake.message + "\n\n"));
        assertTrue(second.endsWith(secondBrief));
        assertTrue(second.contains(firstBrief));
        door.begin();
        String thirdBrief = "intent-ask: 1\nturn: turn-9\n";
        door.ask(thirdBrief);
        assertEquals(GraphGrokDoor.preamble() + "\n" + thirdBrief, fake.text);
        assertFalse(fake.text.contains("turn-2"));
    }

    /**
     * The method checks the preamble is the fence in the spec.
     * The Grok messages keep that grammar on the system message.
     * The current brief is the user message.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    @Test
    void thePreambleIsTheSpecFence() throws Exception {
        String page = Files.readString(Path.of(
                "docs/spec/ver.1.0/aetheris/finesses/aetheris-plan-f-355.001.md"));
        int section = page.indexOf("## 4. The preamble");
        int fence = page.indexOf("```\n", section);
        int close = page.indexOf("\n```", fence + 4);
        String body = page.substring(fence + 4, close).replace("\r\n", "\n");
        assertEquals(body, GraphGrokDoor.preamble());
        List<String[]> rounds = new ArrayList<String[]>();
        rounds.add(new String[] {"intent-ask: 1\n", "intent-pass: 1\n"});
        List<Message> messages = GraphGrokDoor.seatedMessages(GraphGrokDoor.preamble(), rounds,
                "intent-repair: 1\n");
        assertEquals(4, messages.size());
        assertTrue(messages.get(0) instanceof SystemMessage);
        assertEquals(GraphGrokDoor.preamble(), messages.get(0).getText());
        assertTrue(messages.get(1) instanceof UserMessage);
        assertEquals("intent-ask: 1\n", messages.get(1).getText());
        assertTrue(messages.get(2) instanceof AssistantMessage);
        assertEquals("intent-pass: 1\n", messages.get(2).getText());
        assertTrue(messages.get(3) instanceof UserMessage);
        assertEquals("intent-repair: 1\n", messages.get(3).getText());
    }

    /**
     * The method checks the deep preamble is the fence in the spec.
     * The Grok system message keeps that grammar. The current brief stays the user message.
     */
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    @Test
    void theDeepPreambleIsTheSpecFence() throws Exception {
        String page = Files.readString(Path.of(
                "docs/spec/ver.1.0/aetheris/finesses/aetheris-plan-f-355.001.md"));
        int section = page.indexOf("## 5. The deep preamble");
        int fence = page.indexOf("```\n", section);
        int close = page.indexOf("\n```", fence + 4);
        String body = page.substring(fence + 4, close).replace("\r\n", "\n");
        assertEquals(body, GraphGrokDoor.deepPreamble());
        List<String[]> rounds = new ArrayList<String[]>();
        rounds.add(new String[] {"intent-ask: 1\n", "intent-pass: 1\n"});
        List<Message> messages = GraphGrokDoor.seatedMessages(GraphGrokDoor.deepPreamble(), rounds,
                "intent-ask: 1\n");
        assertEquals(4, messages.size());
        assertTrue(messages.get(0) instanceof SystemMessage);
        assertEquals(GraphGrokDoor.deepPreamble(), messages.get(0).getText());
        assertTrue(messages.get(3) instanceof UserMessage);
        assertEquals("intent-ask: 1\n", messages.get(3).getText());
    }

    /**
     * The method checks a non-empty done reason throws.
     * The end runnable still runs.
     */
    @Test
    void aPoolFaultThrows() {
        Fake fake = new Fake();
        fake.reason = "pool down";
        fake.message = "no";
        Mark end = new Mark();
        GraphDoor door = GraphDoors.open("pool", "ada", false, null, end, fake);
        Exception thrown = assertThrows(Exception.class, new Executable() {
            @Override
            public void execute() throws Throwable {
                door.ask("window lines");
            }
        });
        assertEquals("pool down", thrown.getMessage());
        assertTrue(end.ran);
    }

    /**
     * The method checks a thought chunk is forwarded when thinking is on.
     * The kind is {@code t}.
     */
    @Test
    void aPoolThoughtIsForwarded() throws Exception {
        Fake fake = new Fake();
        fake.thought = "spark";
        fake.message = "intent-pass: 1";
        Heard heard = new Heard();
        GraphDoor door = GraphDoors.open("pool", "ada", true, heard, null, fake);
        assertEquals("intent-pass: 1", door.ask("window lines"));
        assertTrue(fake.think);
        assertEquals('t', heard.kind);
        assertEquals("spark", heard.text);
        assertEquals("spark", door.thought());
    }

    /**
     * The method checks the ask returns the message and keeps the thought.
     * A later ask with no thought clears the kept text.
     * The strip still hears the chunk when thinking is on.
     */
    @Test
    void aPoolAskKeepsTheThought() throws Exception {
        Fake fake = new Fake();
        fake.thought = "intent-pass: 1\n";
        fake.message = "prose";
        Heard heard = new Heard();
        GraphDoor door = GraphDoors.open("pool", "ada", true, heard, null, fake);
        assertEquals("prose", door.ask("window lines"));
        assertEquals("intent-pass: 1\n", door.thought());
        assertEquals("intent-pass: 1\n", heard.text);
        fake.thought = null;
        fake.message = "next";
        assertEquals("next", door.ask("again"));
        assertEquals("", door.thought());
    }

    /**
     * The method checks a waiting pool prompt returns when the door is halted.
     * The cancel names this user and the DSL seat.
     * The test does not open a socket.
     */
    // @aa-sdd L40 aetheris-plan-f-335.001.md FINESSE:f-335
    @Test
    void aPoolHaltCutsThePrompt() throws Exception {
        final Fake fake = new Fake();
        fake.block = true;
        final GraphDoor door = GraphDoors.open("pool", "ada", true, null, null, fake);
        final boolean[] failed = new boolean[1];
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    door.ask("window lines");
                } catch (Exception ex) {
                    failed[0] = true;
                }
            }
        });
        worker.setDaemon(true);
        worker.start();
        long end = System.currentTimeMillis() + 8000L;
        while (System.currentTimeMillis() < end && fake.user == null) {
            Thread.sleep(20L);
        }
        assertEquals("ada", fake.user);
        door.halt();
        worker.join(8000L);
        assertFalse(worker.isAlive());
        assertFalse(failed[0]);
        assertEquals("ada", fake.cancelUser);
        assertEquals(PoolChat.Seat.DSL, fake.cancelSeat);
    }

    /**
     * The method checks a fresh Grok door halt does not throw.
     * A published future is cancelled. The test does not open a socket.
     */
    // @aa-sdd L40 aetheris-plan-f-335.001.md FINESSE:f-335
    @Test
    void aFreshGrokHaltCancelsTheFuture() {
        GraphGrokDoor fresh = new GraphGrokDoor("grok/grok-4.7");
        fresh.halt();
        CompletableFuture<String> future = new CompletableFuture<String>();
        fresh.slot.future = future;
        fresh.halt();
        assertTrue(future.isCancelled());
    }

    /**
     * The method checks Fast on sends the fast preamble and Fast off sends the deep preamble.
     * A flag change is a new session. The older teaching strings stay on the class.
     * The test does not open a socket.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    @Test
    void aFastDoorUsesTheLightTeaching() {
        GraphGrokDoor door = new GraphGrokDoor("grok/grok-4.7");
        assertEquals(GraphGrokDoor.deepPreamble(), door.teaching());
        assertTrue(door.teaching().contains("steam dropped word on kettle"));
        assertTrue(door.teaching().contains("kettle sees steam"));
        assertTrue(door.teaching().contains("Do not write a referent group or a quiet group."));
        assertFalse(door.teaching().contains("You build one graph"));
        door.fast(true);
        assertEquals(GraphGrokDoor.preamble(), door.teaching());
        assertTrue(door.teaching().contains("harbor light"));
        assertTrue(GraphGrokDoor.systemText().contains("Shape two"));
        assertTrue(GraphGrokDoor.systemText().contains("Shape three"));
        assertTrue(GraphGrokDoor.systemText().contains("constraint-kept:"));
        assertFalse(GraphGrokDoor.systemText().contains("sees"));
        assertTrue(GraphGrokDoor.systemTextLight().contains("kettle"));
        assertFalse(GraphGrokDoor.systemTextLight().contains("harbor light"));
        GraphPoolDoor pool = new GraphPoolDoor(null, false, "ada", false, null, null, "");
        assertEquals(GraphGrokDoor.deepPreamble(), pool.teaching());
        pool.fast(true);
        assertEquals(GraphGrokDoor.preamble(), pool.teaching());
        assertEquals("dsl", GraphGrokDoor.bootFor(true));
        assertEquals("dsl-deep", GraphGrokDoor.bootFor(false));
        door.fast(false);
        assertEquals(GraphGrokDoor.deepPreamble(), door.teaching());
    }

    /**
     * The method checks a deep session keeps boot {@code dsl-deep}.
     * A later ask stays in that session. Fast opens the other session.
     * The test does not open a socket.
     */
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    @Test
    void aDeepSessionKeepsItsOwnBoot() throws Exception {
        Fake fake = new Fake();
        fake.message = "intent-pass: 1\nact: none\nshift: none\n";
        GraphDoor door = GraphDoors.open("pool", "ada", false, null, null, fake);
        String firstBrief = "intent-ask: 1\nturn: turn-1\n";
        door.ask(firstBrief);
        assertEquals("dsl-deep", fake.boot);
        assertEquals(PoolChat.Seat.DSL, fake.seat);
        assertEquals(GraphGrokDoor.deepPreamble() + "\n" + firstBrief, fake.text);
        assertEquals(1, times(fake.text, "You maintain one graph"));
        String secondBrief = "intent-ask: 1\nturn: turn-2\n";
        door.ask(secondBrief);
        assertEquals(1, times(fake.text, "You maintain one graph"));
        assertTrue(fake.text.contains("assistant\n" + fake.message + "\n\n"));
        assertTrue(fake.text.endsWith(secondBrief));
        door.fast(true);
        String thirdBrief = "intent-ask: 1\nturn: turn-9\n";
        door.ask(thirdBrief);
        assertEquals("dsl", fake.boot);
        assertEquals(GraphGrokDoor.preamble() + "\n" + thirdBrief, fake.text);
        assertFalse(fake.text.contains(secondBrief));
        door.fast(false);
        String fourthBrief = "intent-ask: 1\nturn: turn-4\n";
        door.ask(fourthBrief);
        assertEquals("dsl-deep", fake.boot);
        assertEquals(GraphGrokDoor.deepPreamble() + "\n" + fourthBrief, fake.text);
        assertFalse(fake.text.contains("turn-9"));
    }

    /**
     * The grammar asks how one aim sits with another.
     * The model does not decide which turns fit.
     * The fast preamble keeps the four theme relations.
     * The deep grammar names a person and an organization.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    // @aa-sdd L40 aetheris-plan-f-439.001.md FINESSE:f-439
    // @aa-sdd L40 aetheris-plan-f-440.001.md FINESSE:f-440
    @Test
    void theGrammarReadsAimToAim() {
        String fast = GraphGrokDoor.preamble();
        String deep = GraphGrokDoor.deepPreamble();

        assertTrue(fast.contains("how one aim sits with another aim across the window"));
        assertTrue(deep.contains("A meat word on one aim is not that relation."));
        assertTrue(fast.contains("You do not decide which turns fit."));
        assertTrue(deep.contains("You do not decide which turns fit."));
        assertFalse(fast.contains("A named person in the window is an aim."));
        assertTrue(deep.contains("A named person in the window is an aim."));
        assertTrue(deep.contains("A named organization in the window is an aim."));
        assertTrue(fast.contains("supports, refines, contains, and pulls against"));
        assertFalse(fast.contains("sits, heads, founded"));
        assertTrue(deep.contains(
                "supports, refines, contains, pulls against, sits, heads, founded, parent, and partner"));
        assertTrue(deep.contains("A person is not the same reading as the theme."));
        assertFalse(fast.contains("kettle sits"));
        assertTrue(deep.contains("kettle sits"));
        assertFalse(fast.contains("do not birth a second aim"));
        assertFalse(fast.contains("only when the cell states the link"));
        assertFalse(deep.contains("only when the cell states the link"));
    }

    /**
     * The method checks a null injected chat throws.
     * The ask does not build an engine.
     */
    @Test
    void aMissingChatDoesNotAskGrok() {
        GraphDoor door = GraphDoors.open("pool", "ada", false, null, null, null);
        Exception thrown = assertThrows(Exception.class, new Executable() {
            @Override
            public void execute() throws Throwable {
                door.ask("window lines");
            }
        });
        assertEquals("pool", thrown.getMessage());
    }

    /**
     * The method checks a later turn sends the window once.
     * An earlier round keeps the turn label.
     * The words on that line stay off the later round.
     * The graph line from that round stays.
     * The Grok messages keep those words on the current brief alone.
     */
    // @aa-sdd L40 aetheris-plan-f-382.001.md FINESSE:f-382
    @Test
    void aLaterTurnKeepsTheWindowOnce() {
        DslSession session = new DslSession();
        String meat = "porch-light-on-the-harbor";
        String first = "intent-ask: 1\nopening: fresh\nturn: turn-1\nwindow:\n- turn-1 " + meat
                + "\ngraph:\n- kettle stated\n";
        String sent = session.compose("GRAMMAR", first);
        session.land(sent, "intent-pass: 1\nact:\n- kettle born stated\n");
        String second = "intent-ask: 1\nopening: turn\nturn: turn-2\nwindow:\n- turn-1 " + meat
                + "\n- turn-2 steam\ngraph:\n- kettle stated\n";
        String next = session.compose("GRAMMAR", second);
        assertEquals(1, times(next, meat));
        assertTrue(next.contains("- turn-1\n"));
        assertTrue(next.contains("- turn-2 steam"));
        assertTrue(next.contains("- kettle stated"));
        assertEquals(1, session.rounds().size());
        assertFalse(session.rounds().get(0)[0].contains(meat));
        assertTrue(session.rounds().get(0)[0].contains("- turn-1\n"));
        List<Message> messages = GraphGrokDoor.seatedMessages("GRAMMAR", session.rounds(), second);
        int meatMessages = 0;
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).getText().contains(meat)) {
                meatMessages++;
            }
        }
        assertEquals(1, meatMessages);
        assertTrue(messages.get(messages.size() - 1).getText().contains(meat));
    }

    /**
     * The method checks forty turns keep one copy of the window.
     * The current ask still lists every turn.
     * An earlier round does not repeat those words.
     */
    // @aa-sdd L40 aetheris-plan-f-382.001.md FINESSE:f-382
    @Test
    void aLongWalkKeepsOneCopyOfEachWindow() {
        DslSession session = new DslSession();
        String meat = "m".repeat(2000);
        StringBuilder window = new StringBuilder();
        String ask = "";
        String sent = "";
        for (int n = 1; n <= 40; n++) {
            window.append("- turn-").append(n).append(' ').append(meat).append('\n');
            String opening = n == 1 ? "fresh" : "turn";
            ask = "intent-ask: 1\nopening: " + opening + "\nturn: turn-" + n + "\nwindow:\n" + window
                    + "graph:\n- none\n";
            sent = session.compose("G", ask);
            if (n < 40) {
                session.land(sent, "intent-pass: 1\n");
            }
        }
        assertEquals(40, times(sent, meat));
        assertTrue(sent.length() < 120000);
        assertEquals(39, session.rounds().size());
        for (int i = 0; i < session.rounds().size(); i++) {
            assertFalse(session.rounds().get(i)[0].contains(meat));
            assertTrue(session.rounds().get(i)[0].contains("- turn-" + (i + 1) + "\n"));
        }
        List<Message> messages = GraphGrokDoor.seatedMessages("G", session.rounds(), ask);
        int meatMessages = 0;
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).getText().contains(meat)) {
                meatMessages++;
            }
        }
        assertEquals(1, meatMessages);
    }

    /**
     * The method checks a llama-openapi seat opens the llama door.
     * The wire records {@code Falcon3-3B} and returns one block.
     * The body carries that model id.
     * A stored temperature and cap are on the body.
     * The call does not open a socket.
     */
    // @aa-sdd L40 aetheris-plan-f-383.001.md FINESSE:f-383
    @Test
    void aLlamaSeatAsksTheLlamaServer() throws Exception {
        Path dir = Files.createTempDirectory("f383-llama");
        DslTrafficLog.seat(dir.toFile());
        try {
            LlamaWire wire = new LlamaWire();
            LlamaCppCallOptions options = new LlamaCppCallOptions();
            options.temperature = Double.valueOf(0.4d);
            options.maxTokens = Integer.valueOf(512);
            GraphDoor door = GraphDoors.open("llama-openapi/Falcon3-3B", "ada", false, null, null, wire, options);
            GraphDoor upper = GraphDoors.open("LLAMA-OPENAPI/Falcon3-3B", "ada", false, null, null, wire, null);
            GraphDoor grok = GraphDoors.open("grok/grok-4.7", "ada", false, null, null, wire, options);
            assertTrue(door instanceof GraphLlamaDoor);
            assertTrue(upper instanceof GraphLlamaDoor);
            assertTrue(grok instanceof GraphGrokDoor);
            assertEquals(GraphGrokDoor.FRONTIER, GraphGrokDoor.modelOf("llama-openapi/Falcon3-3B"));
            assertEquals(GraphGrokDoor.FRONTIER, GraphGrokDoor.modelOf("pool"));
            assertEquals("", AetherisStage2.grokId("llama-openapi/Falcon3-3B"));
            assertEquals("grok-4.7", AetherisStage2.grokId("grok/grok-4.7"));
            assertEquals("intent-pass: 1", door.ask("window:\n- turn-1 kettle"));
            assertEquals(1, wire.calls);
            assertEquals("Falcon3-3B", wire.model);
            assertEquals(0.4d, wire.options.temperature.doubleValue(), 0.0001d);
            assertEquals(512, wire.options.maxTokens.intValue());
            String json = LlamaCppLlmService.requestBody(wire.model, wire.prompt.getInstructions(), wire.options, false);
            JsonNode root = new ObjectMapper().readTree(json);
            assertEquals("Falcon3-3B", root.get("model").asText());
            assertEquals(0.4d, root.get("temperature").asDouble(), 0.0001d);
            assertEquals(512, root.get("max_tokens").asInt());
            assertFalse(root.has("n_predict"));
            String log = Files.readString(dir.resolve("dsl.log"));
            assertTrue(log.contains("intent-pass: 1"));
            assertFalse(log.contains("Grok HTTP"));
            door.halt();
        } finally {
            DslTrafficLog.seat(null);
        }
    }

    /**
     * The method checks an empty llama tail throws before the wire runs.
     * The bare word llama stays on the Grok door.
     */
    // @aa-sdd L40 aetheris-plan-f-383.001.md FINESSE:f-383
    @Test
    void aLlamaWordWithoutAModelDoesNotPost() {
        LlamaWire wire = new LlamaWire();
        GraphDoor bare = GraphDoors.open("llama", "ada", false, null, null, wire, null);
        GraphDoor empty = GraphDoors.open("llama-openapi", "ada", false, null, null, wire, null);
        assertTrue(bare instanceof GraphGrokDoor);
        assertTrue(empty instanceof GraphLlamaDoor);
        assertThrows(GrokLlmService.NoModelException.class, new Executable() {
            @Override
            public void execute() throws Throwable {
                empty.ask("window:\n- turn-1 kettle");
            }
        });
        assertEquals(0, wire.calls);
    }

    /**
     * The method checks an ollama seat opens the ollama door.
     * The wire records the slash tail and the think level.
     * The body carries that model id.
     * A zero context omits options.
     * A set context writes options.num_ctx.
     * The call does not open a socket.
     */
    // @aa-sdd L40 aetheris-plan-f-384.001.md FINESSE:f-384
    @Test
    void aOllamaSeatAsksTheOllamaServer() throws Exception {
        Path dir = Files.createTempDirectory("f384-ollama");
        DslTrafficLog.seat(dir.toFile());
        try {
            OllamaWire wire = new OllamaWire();
            GraphDoor door = GraphDoors.open("ollama/deepseek-r1:7b", "ada", true, null, null, wire, "high");
            GraphDoor upper = GraphDoors.open("OLLAMA/DeepSeek", "ada", false, null, null, wire, "true");
            GraphDoor grok = GraphDoors.open("grok/grok-4.7", "ada", false, null, null, wire, "high");
            GraphDoor pool = GraphDoors.open("pool", "ada", false, null, null, wire, "high");
            GraphDoor llama = GraphDoors.open("llama-openapi/Falcon3-3B", "ada", false, null, null, wire, "high");
            assertTrue(door instanceof GraphOllamaDoor);
            assertTrue(upper instanceof GraphOllamaDoor);
            assertTrue(grok instanceof GraphGrokDoor);
            assertTrue(pool instanceof GraphPoolDoor);
            assertTrue(llama instanceof GraphLlamaDoor);
            assertEquals(GraphGrokDoor.FRONTIER, GraphGrokDoor.modelOf("ollama/deepseek-r1:7b"));
            assertEquals("", AetherisStage2.grokId("ollama/deepseek-r1:7b"));
            assertEquals("intent-pass: 1", door.ask("window:\n- turn-1 kettle"));
            assertEquals(1, wire.calls);
            assertEquals("deepseek-r1:7b", wire.model);
            assertEquals("high", wire.think);
            String json = GraphOllamaDoor.requestBody(wire.model, wire.prompt.getInstructions(), wire.think, 0);
            JsonNode root = new ObjectMapper().readTree(json);
            assertEquals("deepseek-r1:7b", root.get("model").asText());
            assertEquals("high", root.get("think").asText());
            assertFalse(root.has("options"));
            assertFalse(root.get("stream").asBoolean());
            String wide = GraphOllamaDoor.requestBody(wire.model, wire.prompt.getInstructions(), "true", 131072);
            JsonNode wideRoot = new ObjectMapper().readTree(wide);
            assertTrue(wideRoot.get("think").isBoolean());
            assertTrue(wideRoot.get("think").asBoolean());
            assertEquals(131072, wideRoot.get("options").get("num_ctx").asInt());
            String quiet = GraphOllamaDoor.requestBody(wire.model, wire.prompt.getInstructions(), "", 0);
            JsonNode quietRoot = new ObjectMapper().readTree(quiet);
            assertFalse(quietRoot.has("think"));
            String log = Files.readString(dir.resolve("dsl.log"));
            assertTrue(log.contains("intent-pass: 1"));
            assertFalse(log.contains("Grok HTTP"));
            door.halt();
        } finally {
            DslTrafficLog.seat(null);
        }
    }

    /**
     * The method checks an empty ollama tail throws before the wire runs.
     * The bare word ollama opens the ollama door and does not post.
     */
    // @aa-sdd L40 aetheris-plan-f-384.001.md FINESSE:f-384
    @Test
    void aOllamaWordWithoutAModelDoesNotPost() {
        OllamaWire wire = new OllamaWire();
        GraphDoor bare = GraphDoors.open("ollama", "ada", false, null, null, wire, "high");
        GraphDoor empty = GraphDoors.open("ollama/", "ada", true, null, null, wire, "true");
        assertTrue(bare instanceof GraphOllamaDoor);
        assertTrue(empty instanceof GraphOllamaDoor);
        assertThrows(GrokLlmService.NoModelException.class, new Executable() {
            @Override
            public void execute() throws Throwable {
                bare.ask("window:\n- turn-1 kettle");
            }
        });
        assertThrows(GrokLlmService.NoModelException.class, new Executable() {
            @Override
            public void execute() throws Throwable {
                empty.ask("window:\n- turn-1 kettle");
            }
        });
        assertEquals(0, wire.calls);
    }

    /**
     * The method checks the DSL window.
     * An ask in flight is the text that ask sent.
     * A finished ask is the hold. The window words stay off that hold.
     * A new session is empty. An empty window counts as one token.
     * A door with no session stays empty.
     * A login that has not walked stays empty. Another login stays empty.
     */
    @Test
    void theDslWindowIsTheAskInFlightAndTheHoldAfter() throws Exception {
        DslSession session = new DslSession();
        assertEquals("", session.context());
        String ask = "intent-ask: 1\nwindow:\n- turn-1 porch\n";
        String sent = session.compose("GRAMMAR", ask);
        assertEquals(sent, session.context());
        assertTrue(session.context().startsWith("GRAMMAR\n"));
        assertTrue(session.context().contains("porch"));
        session.land(sent, "intent-pass: 1\n");
        String held = session.context();
        assertTrue(held.startsWith("GRAMMAR\n"));
        assertTrue(held.contains("assistant\nintent-pass: 1\n\n"));
        assertTrue(held.contains("- turn-1\n"));
        assertFalse(held.contains("porch"));
        session.begin();
        assertEquals("", session.context());
        HeuristicTokenCounter counter = new HeuristicTokenCounter();
        assertEquals(1, counter.count(session.context()));
        assertEquals((held.length() + 3) / 4, counter.count(held));

        Fake fake = new Fake();
        fake.message = "intent-pass: 1\n";
        GraphDoor door = GraphDoors.open("pool", "ada", false, null, null, fake);
        assertEquals("", door.context());
        door.ask(ask);
        assertTrue(door.context().contains("assistant\n"));
        assertFalse(door.context().contains("porch"));
        door.begin();
        assertEquals("", door.context());
        GraphDoor quiet = new GraphDoor() {
            @Override
            public String ask(String brief) {
                return "";
            }
        };
        assertEquals("", quiet.context());
        assertEquals("", GraphDesk.dslContext(""));
        assertEquals("", GraphDesk.dslContext("ada"));
        assertEquals("", GraphDesk.dslContext("bob"));
    }

    /**
     * The method checks a quiet ask leaves the mood block off the conversation.
     * An ask that carries the block leaves it.
     * The assistant reply stays. The window label stays. The graph roster stays.
     * The test does not open a socket.
     */
    // @aa-sdd L40 aetheris-plan-f-414.001.md FINESSE:f-414
    @Test
    void aQuietMoodLeavesTheDslConversation() {
        String reply = "intent-pass: 1\nmood:\n- [harbor]\n" + MoodDesk.OPENER + "\necho rain\n" + MoodDesk.CLOSER
                + "\nDo not write a mood group in the reply.\n";
        DslSession session = new DslSession();
        String sent = session.compose("GRAMMAR", moodAsk("rain on the glass", true, false));
        assertTrue(sent.contains("rain on the glass"));
        assertTrue(sent.contains(MoodDesk.OPENER));
        session.land(sent, reply);
        String held = session.context();
        assertTrue(held.contains("rain on the glass"));
        assertTrue(held.contains("This is an intent mapping check."));
        assertTrue(held.contains("echo rain"));
        assertFalse(held.contains("porch"));
        assertTrue(held.contains("- turn-1\n"));
        String quiet = "intent-ask: 1\nopening: turn\nturn: turn-2\nwindow:\n- turn-2 lane\ngraph:\n"
                + "- harbor stated\nquiet:\n- harbor\nconstraint:\n- none\n";
        String next = session.compose("GRAMMAR", quiet);
        assertEquals(1, times(next, MoodDesk.OPENER));
        assertTrue(next.contains("echo rain"));
        assertFalse(next.contains("rain on the glass"));
        assertFalse(next.contains("Do not retire them"));
        assertFalse(next.contains("This is an intent mapping check."));
        assertTrue(next.contains("- harbor stated"));
        assertTrue(next.contains("quiet:\n- harbor\n"));
        assertTrue(next.contains("- turn-1\n"));
        assertFalse(next.contains("porch"));
        assertTrue(next.contains("- turn-2 lane"));
        assertTrue(next.endsWith(quiet));
        assertTrue(next.startsWith("GRAMMAR\n"));
        assertEquals(1, session.rounds().size());
        assertFalse(session.rounds().get(0)[0].contains("rain on the glass"));
        assertFalse(session.rounds().get(0)[0].contains(MoodDesk.OPENER));
        assertTrue(session.rounds().get(0)[1].contains("echo rain"));
        List<Message> messages = GraphGrokDoor.seatedMessages("GRAMMAR", session.rounds(), quiet);
        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);
            if (message instanceof UserMessage) {
                assertFalse(message.getText().contains("rain on the glass"));
                assertFalse(message.getText().contains(MoodDesk.OPENER));
                assertFalse(message.getText().contains("This is an intent mapping check."));
            }
            if (message instanceof AssistantMessage) {
                assertTrue(message.getText().contains("echo rain"));
                assertTrue(message.getText().contains(MoodDesk.OPENER));
            }
        }
        session.land(next, "intent-pass: 1\n");
        String after = session.context();
        assertFalse(after.contains("rain on the glass"));
        assertTrue(after.contains("echo rain"));
        assertFalse(after.contains("This is an intent mapping check."));

        DslSession live = new DslSession();
        String first = live.compose("GRAMMAR", moodAsk("rain on the glass", true, false));
        live.land(first, reply);
        String second = moodAsk("snow on the step", false, false);
        String again = live.compose("GRAMMAR", second);
        assertTrue(again.contains("rain on the glass"));
        assertTrue(again.contains("snow on the step"));
        assertTrue(again.contains("echo rain"));
        assertTrue(again.contains("This is an intent mapping check."));
        assertEquals(3, times(again, MoodDesk.OPENER));
        assertTrue(again.endsWith(second));
        assertTrue(live.rounds().get(0)[0].contains("rain on the glass"));

        DslSession born = new DslSession();
        String opened = born.compose("GRAMMAR", moodAsk("mist on the pane", true, true));
        born.land(opened, "intent-pass: 1\n");
        String left = born.compose("GRAMMAR", quiet);
        assertFalse(left.contains("An aim that is not on the graph yet"));
        assertFalse(left.contains("mist on the pane"));
        assertTrue(left.contains("- harbor stated"));
    }

    private static String moodAsk(String line, boolean map, boolean born) {
        StringBuilder ask = new StringBuilder();
        ask.append("intent-ask: 1\nopening: fresh\nturn: turn-1\nwindow:\n- turn-1 porch\ngraph:\n");
        ask.append("- harbor stated\nquiet:\n- harbor\nconstraint:\n- none\nmood:\n- [harbor]\n");
        ask.append(MoodDesk.OPENER).append('\n').append(line).append('\n').append(MoodDesk.CLOSER).append('\n');
        if (born) {
            ask.append("An aim that is not on the graph yet is a new intent node. ");
            ask.append("Insert each new aim through this ask. ");
            ask.append("Resolve each new aim against the turns up to this point. ");
        } else {
            ask.append("These aims are already intents. Do not retire them. Do not drop them. ");
            ask.append("Relate another aim when the cell sits with that mood. ");
        }
        ask.append("Do not write a mood group in the reply.\n");
        if (map) {
            ask.append("This is an intent mapping check. The graph stays. Do not reload it. ");
            ask.append("Re-read how the aims sit across this window against the mood. ");
            ask.append("A relation may change. Omit a birth you are not sure of.\n");
        }
        return ask.toString();
    }

    /**
     * A later door of the same login keeps the conversation.
     * The turn that is starting is that window before the ask returns.
     * Fast on the same grammar leaves the hold. Fast after Deep opens a new session.
     * The test does not open a socket.
     */
    @Test
    void aLaterDoorKeepsTheWindowWhenTheTurnStarts() throws Exception {
        DslSession session = new DslSession();
        Fake firstChat = new Fake();
        firstChat.message = "intent-pass: 1\nact:\n- shelter born stated\n";
        GraphPoolDoor first = new GraphPoolDoor(firstChat, false, "ada", false, null, null, "");
        first.seatSession(session);
        first.ask("intent-ask: 1\nwindow:\n- turn-1 porch\n");
        String held = first.context();
        assertTrue(held.contains("assistant\n"));
        assertFalse(held.contains("porch"));
        int quiet = new HeuristicTokenCounter().count(held);

        Fake secondChat = new Fake();
        secondChat.message = "intent-pass: 1\n";
        secondChat.block = true;
        secondChat.entered = new CountDownLatch(1);
        final GraphPoolDoor second = new GraphPoolDoor(secondChat, false, "ada", false, null, null, "");
        second.seatSession(session);
        final String next = "intent-ask: 1\nwindow:\n- turn-2 harbor\n";
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    second.ask(next);
                } catch (Exception ex) {
                    // halt releases the prompt
                }
            }
        });
        worker.setDaemon(true);
        worker.start();
        assertTrue(secondChat.entered.await(4L, TimeUnit.SECONDS));
        String live = second.context();
        assertTrue(live.contains("assistant\n"));
        assertTrue(live.contains("harbor"));
        assertFalse(live.contains("porch"));
        assertTrue(live.endsWith(next));
        assertTrue(new HeuristicTokenCounter().count(live) > quiet);
        second.fast(false);
        assertTrue(second.context().contains("harbor"));
        second.halt();
        worker.join(4000L);

        Fake fastChat = new Fake();
        fastChat.message = "intent-pass: 1\n";
        GraphPoolDoor flipped = new GraphPoolDoor(fastChat, false, "ada", false, null, null, "");
        flipped.seatSession(session);
        flipped.fast(true);
        assertEquals("", flipped.context());
        flipped.ask("intent-ask: 1\nwindow:\n- turn-3 kettle\n");
        assertTrue(flipped.context().contains("assistant\n"));
        assertTrue(flipped.context().contains("- turn-3"));
        assertFalse(flipped.context().contains("- turn-3 kettle"));
        GraphPoolDoor again = new GraphPoolDoor(new Fake(), false, "ada", false, null, null, "");
        again.seatSession(session);
        again.fast(true);
        assertTrue(again.context().contains("assistant\n"));
        assertFalse(again.context().contains("- turn-3 kettle"));
    }

    private static int times(String text, String needle) {
        int count = 0;
        int at = 0;
        if (text == null || needle == null || needle.length() == 0) {
            return 0;
        }
        while ((at = text.indexOf(needle, at)) >= 0) {
            count++;
            at += needle.length();
        }
        return count;
    }

    /**
     * The class records one llama completion and does not open a socket.
     */
    private static final class LlamaWire extends GraphLlamaDoor.Wire {

        private String model;
        private LlamaCppCallOptions options;
        private Prompt prompt;
        private int calls;
        private String text = "intent-pass: 1";

        @Override
        String complete(String model, Prompt prompt, LlamaCppCallOptions options,
                GrokLlmService.HttpSlot slot, GrokLlmService.DeltaSink sink) {
            this.model = model;
            this.prompt = prompt;
            this.options = options;
            this.calls = this.calls + 1;
            return text;
        }
    }

    /**
     * The class records one ollama completion and does not open a socket.
     */
    private static final class OllamaWire extends GraphOllamaDoor.Wire {

        private String model;
        private String think;
        private Prompt prompt;
        private int calls;
        private String text = "intent-pass: 1";

        @Override
        String complete(String model, Prompt prompt, String think,
                GrokLlmService.HttpSlot slot, GrokLlmService.DeltaSink sink) {
            this.model = model;
            this.prompt = prompt;
            this.think = think;
            this.calls = this.calls + 1;
            return text;
        }
    }

    /**
     * The class records one prompt and completes it.
     */
    private static final class Fake implements PoolChat {

        private String text;
        private String boot;
        private String rules;
        private String user;
        private PoolChat.Seat seat;
        private boolean think;
        private String thought;
        private String reason = "";
        private String message = "";
        private boolean block;
        private CountDownLatch entered;
        private String cancelUser;
        private PoolChat.Seat cancelSeat;
        private final Object lock = new Object();

        @Override
        public void start(String user, PoolChat.Seat seat) {
        }

        @Override
        public void prompt(String user, PoolChat.Seat seat, String text, String boot, boolean think, String rules,
                String effort, PoolChat.Sink sink) throws Exception {
            this.user = user;
            this.seat = seat;
            this.text = text;
            this.boot = boot;
            this.think = think;
            this.rules = rules;
            if (entered != null) {
                entered.countDown();
            }
            if (block) {
                synchronized (lock) {
                    while (cancelSeat == null) {
                        lock.wait();
                    }
                }
            }
            if (thought != null) {
                sink.thought(thought);
            }
            sink.done(reason, message);
        }

        @Override
        public void cancel(String user, PoolChat.Seat seat) {
            synchronized (lock) {
                this.cancelUser = user;
                this.cancelSeat = seat;
                lock.notifyAll();
            }
        }

        @Override
        public PoolChat.Health health(String user, PoolChat.Seat seat) {
            return PoolChat.Health.DOWN;
        }

        @Override
        public void shutdown() {
        }
    }

    /**
     * The class records one thought chunk.
     */
    private static final class Heard implements GrokLlmService.DeltaSink {

        private char kind;
        private String text;

        @Override
        public void delta(char kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    /**
     * The class records that the end runnable ran.
     */
    private static final class Mark implements Runnable {

        private boolean ran;

        @Override
        public void run() {
            ran = true;
        }
    }
}

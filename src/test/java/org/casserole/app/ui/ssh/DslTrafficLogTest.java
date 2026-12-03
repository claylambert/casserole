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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.casserole.pool.PoolChat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The class checks the DSL traffic log.
 * The test writes a temporary file.
 * The test does not open a socket.
 *
 * @author clayl (2026-11-30)
 */
class DslTrafficLogTest {

    @AfterEach
    void release() {
        DslTrafficLog.seat(null);
    }

    /**
     * The method writes a request and then a response for one user.
     * The request is on disk before the response is written.
     * A second user opens a later block.
     */
    // @aa-sdd L40 aetheris-plan-f-349.001.md FINESSE:f-349
    @Test
    void aRequestLandsBeforeTheResponse() throws Exception {
        File dir = Files.createTempDirectory("dsl-log").toFile();
        DslTrafficLog.seat(dir);
        DslTrafficLog.request("alice", "intent-ask: 1\nwindow:\n- turn-1 porch");
        String afterRequest = Files.readString(new File(dir, "dsl.log").toPath(), StandardCharsets.UTF_8);
        assertTrue(afterRequest.contains("--- alice request "));
        assertTrue(afterRequest.contains("intent-ask: 1\nwindow:\n- turn-1 porch\n"));
        int responseAt = afterRequest.indexOf("--- alice response ");
        assertEquals(-1, responseAt);
        DslTrafficLog.response("alice", "intent-pass: 1\nact: none\n");
        DslTrafficLog.request("clay", "intent-ask: 1\n");
        String full = Files.readString(new File(dir, "dsl.log").toPath(), StandardCharsets.UTF_8);
        int aliceRequest = full.indexOf("--- alice request ");
        int aliceResponse = full.indexOf("--- alice response ");
        int clayRequest = full.indexOf("--- clay request ");
        assertTrue(aliceRequest >= 0);
        assertTrue(aliceResponse > aliceRequest);
        assertTrue(clayRequest > aliceResponse);
        assertTrue(full.contains("intent-pass: 1\nact: none\n"));
    }

    /**
     * The method logs the text the pool door sends and the message it returns.
     * The fence names the user.
     */
    // @aa-sdd L40 aetheris-plan-f-349.001.md FINESSE:f-349
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    @Test
    void aPoolAskWritesTheUserBlock() throws Exception {
        File dir = Files.createTempDirectory("dsl-door").toFile();
        DslTrafficLog.seat(dir);
        final String[] sent = new String[1];
        final String[] bootHeld = new String[1];
        PoolChat chat = new PoolChat() {
            @Override
            public void start(String user, PoolChat.Seat seat) {
            }

            @Override
            public void prompt(String user, PoolChat.Seat seat, String text, String boot, boolean think,
                    String rules, String effort, PoolChat.Sink sink) throws Exception {
                sent[0] = text;
                bootHeld[0] = boot;
                sink.done("", "intent-pass: 1\nact:\n- porch born\nshift: none\n");
            }

            @Override
            public void cancel(String user, PoolChat.Seat seat) {
            }

            @Override
            public PoolChat.Health health(String user, PoolChat.Seat seat) {
                return PoolChat.Health.READY;
            }

            @Override
            public void shutdown() {
            }
        };
        GraphPoolDoor door = new GraphPoolDoor(chat, false, "alice", false, null, null, "");
        door.fast(true);
        String reply = door.ask("intent-ask: 1\nturn: turn-1\n");
        assertTrue(reply.startsWith("intent-pass: 1\n"));
        String full = Files.readString(new File(dir, "dsl.log").toPath(), StandardCharsets.UTF_8);
        int request = full.indexOf("--- alice request ");
        int response = full.indexOf("--- alice response ");
        assertTrue(request >= 0);
        assertTrue(response > request);
        assertTrue(sent[0] != null && sent[0].startsWith(GraphGrokDoor.preamble() + "\n"));
        assertEquals("dsl", bootHeld[0]);
        assertTrue(sent[0].contains("intent-ask: 1\nturn: turn-1\n"));
        assertTrue(full.contains(sent[0]));
        assertTrue(full.contains(reply));
        GraphPoolDoor deep = new GraphPoolDoor(chat, false, "alice", false, null, null, "");
        deep.ask("intent-ask: 1\nturn: turn-2\n");
        assertEquals("dsl-deep", bootHeld[0]);
        assertTrue(sent[0].startsWith(GraphGrokDoor.deepPreamble() + "\n"));
        String again = Files.readString(new File(dir, "dsl.log").toPath(), StandardCharsets.UTF_8);
        assertTrue(again.contains(sent[0]));
    }

    /**
     * The method writes the failure on the response fence when the ask throws.
     * The request is already on disk.
     */
    // @aa-sdd L40 aetheris-plan-f-349.001.md FINESSE:f-349
    @Test
    void aFailedAskClosesTheBlock() throws Exception {
        File dir = Files.createTempDirectory("dsl-fail").toFile();
        DslTrafficLog.seat(dir);
        PoolChat chat = new PoolChat() {
            @Override
            public void start(String user, PoolChat.Seat seat) {
            }

            @Override
            public void prompt(String user, PoolChat.Seat seat, String text, String boot, boolean think,
                    String rules, String effort, PoolChat.Sink sink) throws Exception {
                throw new Exception("down");
            }

            @Override
            public void cancel(String user, PoolChat.Seat seat) {
            }

            @Override
            public PoolChat.Health health(String user, PoolChat.Seat seat) {
                return PoolChat.Health.DOWN;
            }

            @Override
            public void shutdown() {
            }
        };
        GraphPoolDoor door = new GraphPoolDoor(chat, false, "alice", false, null, null, "");
        try {
            door.ask("intent-ask: 1\n");
            fail("the ask returned");
        } catch (Exception ex) {
            assertEquals("down", ex.getMessage());
        }
        String full = Files.readString(new File(dir, "dsl.log").toPath(), StandardCharsets.UTF_8);
        assertTrue(full.contains("--- alice request "));
        assertTrue(full.contains("--- alice response "));
        assertTrue(full.contains("down"));
    }
}

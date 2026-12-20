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

    /**
     * The method seats a null directory on {@link DslTrafficLog}.
     * The method does not delete the temporary file the test wrote.
     * The method does not open a socket.
     *
     * @return The method returns nothing.
     */
    @AfterEach
    void release() {
        DslTrafficLog.seat(null);
    }

    /**
     * The method writes a request and then a response for one user.
     * The method seats a temporary directory and writes Alice's request {@code intent-ask: 1} with the window line {@code turn-1 porch}.
     * The request is on disk before the response is written.
     * The file contains the Alice request fence and the request body, and it does not yet contain an Alice response fence.
     * The method then writes Alice's response {@code intent-pass: 1} and Clay's request {@code intent-ask: 1}.
     * A second user opens a later block.
     * The Alice request fence precedes the Alice response fence, and that response precedes the Clay request fence.
     * The file contains {@code intent-pass: 1} and {@code act: none}.
     * The method does not open a socket.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because creating the directory and reading the file can throw that failure.
     */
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
     * The method seats a temporary directory and a pool chat that records the sent text and the boot word, then completes with an intent pass.
     * The method builds a {@link GraphPoolDoor} for {@code alice}, turns fast on, and asks with {@code intent-ask: 1} and {@code turn: turn-1}.
     * The reply starts with {@code intent-pass: 1}.
     * The fence names the user.
     * The Alice request fence precedes the Alice response fence.
     * The sent text starts with the ordinary preamble and contains the ask. The boot word is {@code dsl}. The log contains the sent text and the reply.
     * A second ask without fast uses boot {@code dsl-deep} and starts with the deep preamble. The log contains that sent text.
     * The method does not open a socket.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the ask and the file read can throw that failure.
     */
    @Test
    void aPoolAskWritesTheUserBlock() throws Exception {
        File dir = Files.createTempDirectory("dsl-door").toFile();
        DslTrafficLog.seat(dir);
        final String[] sent = new String[1];
        final String[] bootHeld = new String[1];
        PoolChat chat = new PoolChat() {
            /**
             * The method ignores the user and the seat.
             * The method does not record text.
             *
             * @param user The user is unused.
             * @param seat The seat is unused.
             * @return The method returns nothing.
             */
            @Override
            public void start(String user, PoolChat.Seat seat) {
            }

            /**
             * The method stores the sent text and the boot word.
             * The method completes the sink with an empty reason and an intent pass that names porch born.
             * The method does not throw.
             *
             * @param user The user is unused.
             * @param seat The seat is unused.
             * @param text The text is the body the door sent.
             * @param boot The boot word is {@code dsl} or {@code dsl-deep}.
             * @param think The think flag is unused.
             * @param rules The rules text is unused.
             * @param effort The effort word is unused.
             * @param sink The sink receives the completed message.
             * @return The method returns nothing.
             * @throws Exception The method declares {@link Exception} because {@link PoolChat#prompt} declares that failure.
             */
            @Override
            public void prompt(String user, PoolChat.Seat seat, String text, String boot, boolean think,
                    String rules, String effort, PoolChat.Sink sink) throws Exception {
                sent[0] = text;
                bootHeld[0] = boot;
                sink.done("", "intent-pass: 1\nact:\n- porch born\nshift: none\n");
            }

            /**
             * The method ignores the user and the seat.
             * The method does not record a cancel.
             *
             * @param user The user is unused.
             * @param seat The seat is unused.
             * @return The method returns nothing.
             */
            @Override
            public void cancel(String user, PoolChat.Seat seat) {
            }

            /**
             * The method reports the pool as ready.
             * The method does not read the user or the seat.
             *
             * @param user The user is unused.
             * @param seat The seat is unused.
             * @return The method returns {@link PoolChat.Health#READY}.
             */
            @Override
            public PoolChat.Health health(String user, PoolChat.Seat seat) {
                return PoolChat.Health.READY;
            }

            /**
             * The method returns at once.
             * The method does not clear the recorded text.
             *
             * @return The method returns nothing.
             */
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
     * The method seats a temporary directory and a pool chat whose prompt throws {@link Exception} with the message {@code down}.
     * The method asks a {@link GraphPoolDoor} for {@code alice} with {@code intent-ask: 1}.
     * The ask throws, and the message is {@code down}.
     * The request is already on disk.
     * The log contains the Alice request fence, the Alice response fence, and the word {@code down}.
     * The method does not open a socket.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because creating the directory and reading the file can throw that failure.
     */
    @Test
    void aFailedAskClosesTheBlock() throws Exception {
        File dir = Files.createTempDirectory("dsl-fail").toFile();
        DslTrafficLog.seat(dir);
        PoolChat chat = new PoolChat() {
            /**
             * The method ignores the user and the seat.
             * The method does not throw.
             *
             * @param user The user is unused.
             * @param seat The seat is unused.
             * @return The method returns nothing.
             */
            @Override
            public void start(String user, PoolChat.Seat seat) {
            }

            /**
             * The method throws {@link Exception} with the message {@code down}.
             * The method does not call the sink.
             *
             * @param user The user is unused.
             * @param seat The seat is unused.
             * @param text The text is unused.
             * @param boot The boot word is unused.
             * @param think The think flag is unused.
             * @param rules The rules text is unused.
             * @param effort The effort word is unused.
             * @param sink The sink is unused.
             * @return The method returns nothing.
             * @throws Exception The method throws this exception with the message {@code down}.
             */
            @Override
            public void prompt(String user, PoolChat.Seat seat, String text, String boot, boolean think,
                    String rules, String effort, PoolChat.Sink sink) throws Exception {
                throw new Exception("down");
            }

            /**
             * The method ignores the user and the seat.
             * The method does not throw.
             *
             * @param user The user is unused.
             * @param seat The seat is unused.
             * @return The method returns nothing.
             */
            @Override
            public void cancel(String user, PoolChat.Seat seat) {
            }

            /**
             * The method reports the pool as down.
             * The method does not read the user or the seat.
             *
             * @param user The user is unused.
             * @param seat The seat is unused.
             * @return The method returns {@link PoolChat.Health#DOWN}.
             */
            @Override
            public PoolChat.Health health(String user, PoolChat.Seat seat) {
                return PoolChat.Health.DOWN;
            }

            /**
             * The method returns at once.
             * The method does not throw.
             *
             * @return The method returns nothing.
             */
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
/*****************************************************************************************
 * End of Class: DslTrafficLogTest.java 122026
 ****************************************************************************************/

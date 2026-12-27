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

package org.aetheris.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.aetheris.wire.AmwpCodec;
import org.aetheris.wire.AmwpConstants;
import org.aetheris.wire.AmwpFrame;
import org.aetheris.wire.AmwpToon;
import org.casserole.llm.GrokLlmService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * The class checks the graph Ollama execute wire.
 * The test does not open a socket and does not open a window.
 *
 * @author clayl (2026-12-26)
 */
class GraphOllamaChannelTest {

    /**
     * The method sends one execute frame and reads the assistant text.
     * The target is {@code ollama/gemma4:e4b}. The think word is {@code true}. The Grok stream flag stays off.
     * The seated system, user, and assistant turns are on the body. No address is written.
     * Kind {@code t} reaches the sink. The reply is the stream text.
     * The red list stays empty.
     *
     * @throws Exception The method declares {@link Exception} because the ask and the join declare a checked failure.
     */
    @Test
    void theGraphAskRidesTheExecuteFrame() throws Exception {
        List<String> reds = new ArrayList<String>();
        List<String> thoughts = new ArrayList<String>();
        Memo post = new Memo();
        GraphOllamaChannel channel = channel(reds);
        Prompt prompt = new Prompt(List.of(
                new SystemMessage("invitation"),
                new UserMessage("window:\n- turn-1 kettle"),
                new AssistantMessage("intent-pass: 1"),
                new UserMessage("next")));
        Holder holder = new Holder();
        Thread worker = new Thread(new Runnable() {
            /**
             * The method asks the channel and stores the reply or the failure.
             */
            @Override
            public void run() {
                try {
                    holder.text = channel.ask(post, "gemma4:e4b", prompt, "true", null, new GrokLlmService.DeltaSink() {
                        /**
                         * The method stores one thought chunk.
                         *
                         * @param kind The kind is the chunk kind.
                         * @param text The text is the chunk.
                         */
                        @Override
                        public void delta(char kind, String text) {
                            thoughts.add(kind + ":" + text);
                        }
                    });
                } catch (Exception ex) {
                    holder.failed = ex;
                }
            }
        });
        worker.start();
        waitFor(post, 1);
        assertEquals(AmwpConstants.CHANNEL_A, post.channel);
        assertEquals(AmwpConstants.TYPE_DATA, post.type);
        AmwpToon.ExecuteBody body = AmwpToon.decodeExecute(AmwpCodec.stripFragPrefix(post.payload));
        assertEquals("ollama/gemma4:e4b", body.executionTarget);
        assertEquals("true", body.think);
        assertFalse(body.thinkStream);
        String raw = new String(AmwpCodec.stripFragPrefix(post.payload), StandardCharsets.UTF_8);
        assertFalse(raw.contains("11434"));
        assertFalse(raw.contains("192.168"));
        assertFalse(raw.contains("think_stream"));
        assertEquals(4, body.workingSet.size());
        assertEquals("system", body.workingSet.get(0).role);
        assertEquals("invitation", body.workingSet.get(0).text);
        assertEquals("user", body.workingSet.get(1).role);
        assertTrue(body.workingSet.get(1).text.contains("turn-1 kettle"));
        byte[] id = AmwpCodec.cellIdOf(post.payload);
        byte[] thought = new byte[] { (byte) 't', 'h', 'm' };
        assertTrue(channel.accept(new AmwpFrame(AmwpConstants.CHANNEL_STREAM, AmwpConstants.TYPE_DELTA, 0,
                AmwpCodec.scopeAPayload(0, 1, id, thought))));
        assertTrue(channel.accept(new AmwpFrame(AmwpConstants.CHANNEL_STREAM, AmwpConstants.TYPE_DATA, 0,
                AmwpCodec.scopeAPayload(0, 1, id, "intent-pass: 1".getBytes(StandardCharsets.UTF_8)))));
        assertTrue(channel.accept(new AmwpFrame(AmwpConstants.CHANNEL_STREAM, AmwpConstants.TYPE_EOF, 0,
                AmwpCodec.scopeAPayload(0, 1, id, new byte[0]))));
        worker.join(3000);
        assertTrue(holder.failed == null, holder.failed == null ? "" : holder.failed.toString());
        assertEquals("intent-pass: 1", holder.text);
        assertEquals(List.of("t:hm"), thoughts);
        assertEquals(0, reds.size());
    }

    /**
     * The method checks an error frame paints red and throws that line.
     * The reason stays {@code engine-down}. The message is the failure line.
     * The ask throws that line. The red list holds that same line.
     *
     * @throws Exception The method declares {@link Exception} because the join declares a checked failure.
     */
    @Test
    void anUnhandledErrorIsRed() throws Exception {
        List<String> reds = new ArrayList<String>();
        Memo post = new Memo();
        GraphOllamaChannel channel = channel(reds);
        Holder holder = new Holder();
        Thread worker = new Thread(new Runnable() {
            /**
             * The method asks the channel and stores the failure.
             */
            @Override
            public void run() {
                try {
                    holder.text = channel.ask(post, "gemma4:e4b", new Prompt(List.of(new UserMessage("load"))),
                            "true", null, null);
                } catch (Exception ex) {
                    holder.failed = ex;
                }
            }
        });
        worker.start();
        waitFor(post, 1);
        byte[] id = AmwpCodec.cellIdOf(post.payload);
        byte[] error = AmwpToon.encodeError("engine-down", "404 Not Found from POST");
        assertTrue(channel.accept(new AmwpFrame(AmwpConstants.CHANNEL_A, AmwpConstants.TYPE_ERROR, 0,
                AmwpCodec.scopeAPayload(0, 1, id, error))));
        worker.join(3000);
        assertTrue(holder.failed != null);
        assertEquals("404 Not Found from POST", holder.failed.getMessage());
        assertEquals(List.of("404 Not Found from POST"), reds);
    }

    /**
     * The method checks a cancel stays quiet.
     * The slot cancel writes a cancel frame and the ask throws {@link GrokLlmService.CallStopped}.
     * The red list stays empty.
     *
     * @throws Exception The method declares {@link Exception} because the join declares a checked failure.
     */
    @Test
    void aStopStaysQuiet() throws Exception {
        List<String> reds = new ArrayList<String>();
        Memo post = new Memo();
        GraphOllamaChannel channel = channel(reds);
        GrokLlmService.HttpSlot slot = new GrokLlmService.HttpSlot();
        Holder holder = new Holder();
        Thread worker = new Thread(new Runnable() {
            /**
             * The method asks the channel and stores the failure.
             */
            @Override
            public void run() {
                try {
                    holder.text = channel.ask(post, "gemma4:e4b", new Prompt(List.of(new UserMessage("load"))),
                            "true", slot, null);
                } catch (Exception ex) {
                    holder.failed = ex;
                }
            }
        });
        worker.start();
        waitFor(post, 1);
        assertTrue(slot.future != null);
        slot.future.cancel(true);
        worker.join(3000);
        assertTrue(holder.failed instanceof GrokLlmService.CallStopped);
        assertEquals(0, reds.size());
        assertTrue(post.writes >= 2);
        assertEquals(AmwpConstants.TYPE_CANCEL, post.type);
    }

    /**
     * The method checks a closed session throws before a write.
     * The message is {@code Aetheris tab needs an AMWP session}. The red list stays empty.
     */
    @Test
    void aClosedSessionThrowsBeforeTheWrite() {
        List<String> reds = new ArrayList<String>();
        Memo post = new Memo();
        post.open = false;
        GraphOllamaChannel channel = channel(reds);
        Exception ex = assertThrows(Exception.class, new org.junit.jupiter.api.function.Executable() {
            /**
             * The method asks a closed session and lets the failure escape.
             *
             * @throws Throwable The ask declares a failure.
             */
            @Override
            public void execute() throws Throwable {
                channel.ask(post, "gemma4:e4b", new Prompt(List.of(new UserMessage("load"))), "true", null, null);
            }
        });
        assertEquals("Aetheris tab needs an AMWP session", ex.getMessage());
        assertEquals(0, post.writes);
        assertEquals(0, reds.size());
    }

    /**
     * The method builds a channel that records red lines.
     *
     * @param reds The list receives each red line.
     * @return The return value is that channel.
     */
    private static GraphOllamaChannel channel(List<String> reds) {
        return new GraphOllamaChannel(new GraphOllamaChannel.Notice() {
            /**
             * The method stores one red line.
             *
             * @param text The text is the failure line.
             */
            @Override
            public void red(String text) {
                reds.add(text);
            }
        });
    }

    /**
     * The method waits until the post has written the given count.
     *
     * @param post The post records the writes.
     * @param count The count is the write the caller needs.
     * @throws InterruptedException The method declares the sleep interrupt.
     */
    private static void waitFor(Memo post, int count) throws InterruptedException {
        long end = System.currentTimeMillis() + 3000L;
        while (post.writes < count && System.currentTimeMillis() < end) {
            Thread.sleep(10L);
        }
        assertTrue(post.writes >= count);
    }

    /**
     * The class records one write and can report the session closed.
     */
    private static final class Memo implements GraphOllamaChannel.Post {
        private volatile boolean open = true;
        private volatile int writes;
        private volatile int channel;
        private volatile int type;
        private volatile byte[] payload;

        /**
         * The method reports the stored open flag.
         *
         * @return The return value is that flag.
         */
        @Override
        public boolean open() {
            return open;
        }

        /**
         * The method records one write.
         *
         * @param channel The channel is the AMWP channel.
         * @param type The type is the AMWP frame type.
         * @param payload The payload is the frame body.
         */
        @Override
        public void write(int channel, int type, byte[] payload) {
            this.channel = channel;
            this.type = type;
            this.payload = payload;
            this.writes = this.writes + 1;
        }
    }

    /**
     * The class holds the reply or the failure from the ask thread.
     */
    private static final class Holder {
        private String text;
        private Exception failed;
    }
}

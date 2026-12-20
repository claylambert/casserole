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

import org.aetheris.lcarsgraph.GraphDoor;
import org.casserole.llm.GrokLlmService;
import org.casserole.pool.PoolChat;

/**
 * The door sends one intent brief through one pool chat.
 * The prompt is one session. The seat is the DSL seat. Fast and Deep keep different boots.
 * The shell chat and the canvas chat keep their own children.
 * The ask returns the message. The thought that arrived with that ask stays on the door.
 *
 * @author clayl (2026-11-24)
 */
final class GraphPoolDoor implements GraphDoor {

    private final PoolChat chat;
    private final boolean lazy;
    private final String user;
    private final boolean thinking;
    private final String effort;
    private final GrokLlmService.DeltaSink sink;
    private final Runnable end;
    private final Object liveLock = new Object();
    private DslSession session = new DslSession();
    private boolean fast;
    private PoolChat live;
    private String thought = "";

    /**
     * The constructor keeps the chat and the thought ear.
     * A null chat with {@code lazy} builds the chat on the first ask.
     * A null chat without {@code lazy} throws on ask and does not build a Grok door.
     *
     * @param chat The chat receives the prompt. The value may be null.
     * @param lazy The flag is true when a null chat is built on the first ask.
     * @param user The user is the open SSH name. The value may be empty.
     * @param thinking The flag is true when thought chunks are forwarded.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param effort The effort is the pool level. Empty becomes {@code high} on the ask.
     */
    GraphPoolDoor(PoolChat chat, boolean lazy, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end, String effort) {
        this.chat = chat;
        this.lazy = lazy;
        this.user = user == null ? "" : user;
        this.thinking = thinking;
        this.sink = sink;
        this.end = end;
        this.effort = effort == null ? "" : effort;
    }

    /**
     * The method keeps the session this login already holds.
     * A null session leaves the door's own session.
     * A later update of that login continues the hold. A fresh walk still calls {@link #begin}.
     *
     * @param held The session is that login's DSL window. The value may be null.
     */
    void seatSession(DslSession held) {
        if (held != null) {
            session = held;
        }
    }

    /**
     * The method sends the brief and returns the done message.
     * The thought kept from the last ask is cleared first.
     * A null chat with a lazy door builds the chat on the first ask.
     * A null chat without a lazy door throws with the message {@code pool} and does not keep the ask.
     * A cold session starts with the preamble for this flag. A later ask continues that session.
     * The heat of the composed text is published.
     * The live chat is stored before the prompt and cleared when the ask returns.
     * An empty pool level is sent as {@code high}.
     * The seat is the DSL seat. Fast uses boot {@code dsl}. Deep uses boot {@code dsl-deep}. The rules are empty.
     * The request is written before the prompt.
     * A non-empty done reason throws and does not keep the ask.
     * A null done message is stored as empty.
     * The session keeps the sent text and the done message.
     * The heat of the held window is published.
     * A call that was logged writes the done message, or the failure text, when the ask returns.
     * {@code end} runs when the ask returns, including when the call throws.
     * The chat field and the effort stay.
     *
     * @param brief The brief is the intent ask.
     * @return The return value is the done message.
     * @throws Exception The exception is a missing chat or a non-empty done reason.
     */
    @Override
    public String ask(String brief) throws Exception {
        thought = "";
        String message = "";
        Exception failed = null;
        boolean sent = false;
        try {
            PoolChat held = chat;
            if (held == null) {
                if (!lazy) {
                    throw new Exception("pool");
                }
                held = GraphDoors.supply();
            }
            Ear ear = new Ear();
            String text = session.compose(teaching(), brief);
            session.note(text);
            synchronized (liveLock) {
                live = held;
            }
            String level = org.casserole.pool.PoolChatServer.poolLevel(effort);
            if (level.length() == 0) {
                level = "high";
            }
            DslTrafficLog.request(user, text);
            sent = true;
            held.prompt(user, PoolChat.Seat.DSL, text, GraphGrokDoor.bootFor(fast), thinking, "", level, ear);
            thought = ear.thoughtText();
            if (ear.reason != null && ear.reason.length() > 0) {
                throw new Exception(ear.reason);
            }
            message = ear.message == null ? "" : ear.message;
            session.land(text, message);
            session.note(session.face());
            return message;
        } catch (Exception ex) {
            failed = ex;
            throw ex;
        } finally {
            if (sent) {
                DslTrafficLog.response(user, failed == null ? message : failed.toString());
            }
            synchronized (liveLock) {
                live = null;
            }
            if (end != null) {
                end.run();
            }
        }
    }

    /**
     * The method cancels the pool prompt this ask is inside.
     * The child stays up. A second call is safe.
     * The desk does not wait for the cancel.
     */
    @Override
    public void halt() {
        PoolChat held;
        synchronized (liveLock) {
            held = live;
        }
        if (held != null) {
            held.cancel(user, PoolChat.Seat.DSL);
        }
    }

    /**
     * The method opens a new DSL session.
     * The next ask sends the preamble.
     */
    @Override
    public void begin() {
        session.begin();
    }

    /**
     * The method returns the DSL window this door is holding.
     * An ask in flight returns the text that ask sent.
     * A quiet door returns the text the last ask left.
     *
     * @return The return value is that window. It may be empty.
     */
    @Override
    public String context() {
        return session.context();
    }

    /**
     * The method returns the published token count.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    @Override
    public int heat() {
        return session.heat();
    }

    /**
     * The method returns the published character count.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    @Override
    public int heatChars() {
        return session.heatChars();
    }

    /**
     * The method returns the published row count.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    @Override
    public int heatBlocks() {
        return session.heatBlocks();
    }

    /**
     * The method selects the preamble and the boot for this walk.
     * A change opens a new session so the other grammar is not appended.
     *
     * @param on The flag is true when the walk sends the fast preamble.
     */
    @Override
    public void fast(boolean on) {
        session.useGrammar(on);
        fast = on;
    }

    /**
     * The method returns the preamble this session sends.
     * Fast on returns the fast preamble. Fast off returns the deep preamble.
     *
     * @return The return value is that preamble.
     */
    String teaching() {
        return GraphGrokDoor.grammarFor(fast);
    }

    /**
     * The method returns the thought kept from the last ask.
     * A later ask clears that thought before the prompt runs.
     * An ask that has not returned a chunk returns an empty string.
     *
     * @return The return value is that thought. It may be empty.
     */
    @Override
    public String thought() {
        return thought;
    }

    /**
     * The class keeps the done pair and the thought.
     * A message chunk is not collected.
     * A thought chunk is kept for the driver. The strip still hears it when thinking is on.
     */
    private final class Ear implements PoolChat.Sink {

        private final StringBuilder heard = new StringBuilder();
        private String reason;
        private String message;

        /**
         * The method keeps the chunk and forwards kind {@code t} when thinking is on.
         * A null or empty chunk returns.
         * The chunk is appended to the thought already kept.
         * Thinking off returns after that append.
         * A null sink does not receive the chunk. The kept text stays.
         * The done pair stays.
         *
         * @param text The text is the thought chunk.
         * @throws Exception The method throws this exception when the ear rejects the chunk.
         */
        @Override
        public void thought(String text) throws Exception {
            if (text == null || text.length() == 0) {
                return;
            }
            synchronized (heard) {
                heard.append(text);
            }
            if (!thinking || sink == null) {
                return;
            }
            sink.delta('t', text);
        }

        /**
         * The method returns the thought kept for this ask.
         * The text is copied out under the thought lock.
         * The buffer stays.
         *
         * @return The return value is that thought. It may be empty.
         */
        private String thoughtText() {
            synchronized (heard) {
                return heard.toString();
            }
        }

        /**
         * The method drops a message chunk.
         * The body does not store the text.
         * The done message is the reply.
         * The thought buffer stays.
         *
         * @param text The text is the message chunk.
         */
        @Override
        public void message(String text) {
        }

        /**
         * The method stores the completion.
         * The reason and the message are stored as given.
         * The thought buffer stays.
         *
         * @param reason The reason is empty on success.
         * @param message The message is the assistant text.
         */
        @Override
        public void done(String reason, String message) {
            this.reason = reason;
            this.message = message;
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphPoolDoor.java 122026
 ****************************************************************************************/

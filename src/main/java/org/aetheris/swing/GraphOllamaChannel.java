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

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;

import org.aetheris.wire.AmwpCodec;
import org.aetheris.wire.AmwpConstants;
import org.aetheris.wire.AmwpFrame;
import org.aetheris.wire.AmwpToon;
import org.casserole.llm.GrokLlmService;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * The channel sends one graph Ollama ask on the execute frame the canvas already uses.
 * The body carries the model id, the think word, and the seated messages.
 * No address is written. Thinking chunks come back as kind {@code t}.
 * The assistant text is the stream data. An error notice is red. A stop stays quiet.
 *
 * @author clayl (2026-12-26)
 */
final class GraphOllamaChannel {

    /**
     * The interface writes one AMWP frame.
     * A closed session reports {@code open} false and is not written.
     */
    interface Post {

        /**
         * The method reports whether this session can carry an execute frame.
         *
         * @return The return value is true when the session is AMWP.
         */
        boolean open();

        /**
         * The method writes one frame.
         *
         * @param channel The channel is the AMWP channel.
         * @param type The type is the AMWP frame type.
         * @param payload The payload is the frame body.
         * @throws Exception The method throws this exception when the write fails.
         */
        void write(int channel, int type, byte[] payload) throws Exception;
    }

    /**
     * The interface paints one unhandled failure in red.
     * A stop does not call it.
     */
    interface Notice {

        /**
         * The method shows the red notice.
         *
         * @param text The text is the failure line.
         */
        void red(String text);
    }

    private final Notice notice;
    private final ConcurrentHashMap<String, Wait> waits = new ConcurrentHashMap<String, Wait>();

    /**
     * The constructor keeps the red notice.
     * A null notice still completes the wait and does not paint.
     *
     * @param notice The notice paints an unhandled failure. The value may be null.
     */
    GraphOllamaChannel(Notice notice) {
        this.notice = notice;
    }

    /**
     * The method sends one execute and waits for the assistant text.
     * A closed session throws {@code Aetheris tab needs an AMWP session} and does not write.
     * A blank model throws {@link GrokLlmService.NoModelException}.
     * A null prompt or a null instruction list throws {@code ollama empty prompt}.
     * The body uses {@code ollama/} plus the model id. The think word is stored. The Grok stream flag stays off.
     * A body that does not fit throws {@code too-large} and does not write.
     * The write is channel A data. Kind {@code t} is forwarded to the sink.
     * The stream data is the assistant text. End of file returns that text.
     * An error paints the red notice and throws that line.
     * Cancel on the slot writes a cancel frame and throws {@link GrokLlmService.CallStopped}.
     * An interrupt writes a cancel frame and throws {@link IllegalStateException} with the message {@code stop}.
     *
     * @param post The post writes the frame.
     * @param model The model is the id after the slash.
     * @param prompt The prompt is the seated messages.
     * @param think The think text is the level, the word true, or empty.
     * @param slot The slot receives the cancel future. The value may be null.
     * @param sink The sink hears kind {@code t}. The value may be null.
     * @return The return value is the assistant text.
     * @throws Exception The method throws this exception when the session is closed or the call fails.
     */
    String ask(Post post, String model, Prompt prompt, String think, GrokLlmService.HttpSlot slot, // @aa-sdd PK-1524 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
            GrokLlmService.DeltaSink sink) throws Exception {
        if (post == null || !post.open()) {
            throw new Exception("Aetheris tab needs an AMWP session");
        }
        if (model == null || model.trim().length() == 0) {
            throw new GrokLlmService.NoModelException();
        }
        if (prompt == null || prompt.getInstructions() == null) {
            throw new Exception("ollama empty prompt");
        }
        String id = UUID.randomUUID().toString();
        Wait wait = new Wait(sink);
        waits.put(id, wait);
        if (slot != null) {
            final String cell = id;
            slot.future = new CompletableFuture<Void>() {
                /**
                 * The method cancels the server call and ends the wait.
                 * The notice stays quiet. {@link GrokLlmService.CallStopped} is the failure.
                 *
                 * @param mayInterruptIfRunning The flag asks the cancel to interrupt. The write does not read it.
                 * @return The return value is true when this future becomes cancelled.
                 */
                @Override
                public boolean cancel(boolean mayInterruptIfRunning) {
                    boolean cancelled = super.cancel(mayInterruptIfRunning);
                    if (cancelled) {
                        GraphOllamaChannel.cancel(post, cell);
                        wait.done.completeExceptionally(new GrokLlmService.CallStopped());
                    }
                    return cancelled;
                }
            };
        }
        try {
            byte[] toon = AmwpToon.encodeExecute(body(id, model.trim(), prompt, think));
            if (!AmwpCodec.fits(toon)) {
                throw new Exception("too-large");
            }
            byte[] payload = AmwpCodec.scopeAPayload(0, 1, AetherisNotebookPanel.uuidBytes(id), toon);
            post.write(AmwpConstants.CHANNEL_A, AmwpConstants.TYPE_DATA, payload);
            try {
                return wait.done.get();
            } catch (ExecutionException ex) {
                Throwable cause = ex.getCause();
                if (cause instanceof Exception) {
                    throw (Exception) cause;
                }
                throw new Exception(cause == null ? "execute failed" : cause.toString());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                cancel(post, id);
                throw new IllegalStateException("stop");
            }
        } finally {
            waits.remove(id);
        }
    }

    /**
     * The method takes a frame that belongs to a graph ask.
     * A null frame returns false. A cell id that is not waiting returns false.
     * Kind {@code t} on a stream delta is forwarded. Any other kind is kept off the sink.
     * Stream data stores the assistant text. End of file completes the wait with that text.
     * An error paints the red notice and completes the wait with that line.
     * Any other frame for a waiting id is consumed and does not paint a canvas card.
     *
     * @param frame The frame is one inbound AMWP frame.
     * @return The return value is true when this channel owns the cell id.
     */
    boolean accept(AmwpFrame frame) {
        if (frame == null || frame.getPayload() == null) {
            return false;
        }
        String cellId = AetherisNotebookPanel.uuidFrom(AmwpCodec.cellIdOf(frame.getPayload()));
        Wait wait = waits.get(cellId);
        if (wait == null) {
            return false;
        }
        int type = frame.getType();
        if (type == AmwpConstants.TYPE_DELTA && frame.getChannel() == AmwpConstants.CHANNEL_STREAM) {
            byte[] raw = AmwpCodec.stripFragPrefix(frame.getPayload());
            if (raw != null && raw.length > 0) {
                char kind = (char) raw[0];
                String text = new String(raw, 1, raw.length - 1, StandardCharsets.UTF_8);
                if (kind == 't' && wait.sink != null && text.length() > 0) {
                    try {
                        wait.sink.delta(kind, text);
                    } catch (Exception ex) {
                        fail(wait, ex);
                    }
                }
            }
            return true;
        }
        if (type == AmwpConstants.TYPE_DATA && frame.getChannel() == AmwpConstants.CHANNEL_STREAM) {
            String text = new String(AmwpCodec.stripFragPrefix(frame.getPayload()), StandardCharsets.UTF_8);
            wait.reply = text == null ? "" : text;
            return true;
        }
        if (type == AmwpConstants.TYPE_EOF) {
            String reply = wait.reply == null ? "" : wait.reply;
            wait.done.complete(reply);
            return true;
        }
        if (type == AmwpConstants.TYPE_ERROR) {
            String text = new String(AmwpCodec.stripFragPrefix(frame.getPayload()), StandardCharsets.UTF_8);
            AmwpToon.ErrorBody error = AmwpToon.decodeError(text);
            String detail = error.structured ? error.message : text;
            if (detail == null || detail.trim().length() == 0) {
                if (error.structured && error.reason != null && error.reason.length() > 0) {
                    detail = error.reason;
                } else {
                    detail = "execute failed";
                }
            }
            detail = detail.trim();
            if (notice != null) {
                notice.red(detail);
            }
            wait.done.completeExceptionally(new Exception(detail));
            return true;
        }
        return true;
    }

    /**
     * The method ends one ask from a sink failure.
     * A stop stays quiet. Any other failure paints the red notice and throws that line.
     *
     * @param wait The wait is the ask that is in flight.
     * @param ex The exception is the sink failure.
     */
    private void fail(Wait wait, Exception ex) {
        if (ex instanceof GrokLlmService.CallStopped || "stop".equals(ex.getMessage())) {
            wait.done.completeExceptionally(ex instanceof GrokLlmService.CallStopped
                    ? ex : new IllegalStateException("stop"));
            return;
        }
        String detail = ex.getMessage();
        if (detail == null || detail.trim().length() == 0) {
            detail = "execute failed";
        } else {
            detail = detail.trim();
        }
        if (notice != null) {
            notice.red(detail);
        }
        wait.done.completeExceptionally(new Exception(detail));
    }

    /**
     * The method builds the execute body for one graph ask.
     * The target is {@code ollama/} plus the model id. The think word is copied. An empty think stays empty.
     * The Grok stream flag stays false. Each seated message becomes one turn.
     * System, user, and assistant are the accepted roles. Any other role throws {@code unknown role}.
     * A null message text is stored as empty.
     *
     * @param cellId The cell id correlates the reply.
     * @param model The model is the id after the slash.
     * @param prompt The prompt is the seated messages.
     * @param think The think text is the level, the word true, or empty.
     * @return The return value is the execute body.
     * @throws Exception The exception is {@code unknown role}.
     */
    private static AmwpToon.ExecuteBody body(String cellId, String model, Prompt prompt, String think)
            throws Exception {
        AmwpToon.ExecuteBody body = new AmwpToon.ExecuteBody();
        body.cellId = cellId;
        body.executionTarget = "ollama/" + model;
        body.think = think == null ? "" : think;
        body.thinkStream = false;
        List<Message> messages = prompt.getInstructions();
        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);
            if (message == null || message.getMessageType() == null) {
                throw new Exception("unknown role");
            }
            String role = message.getMessageType().getValue();
            if (role == null) {
                throw new Exception("unknown role");
            }
            role = role.trim().toLowerCase();
            if (!"system".equals(role) && !"user".equals(role) && !"assistant".equals(role)) {
                throw new Exception("unknown role");
            }
            AmwpToon.Turn turn = new AmwpToon.Turn();
            turn.role = role;
            String text = message.getText();
            turn.text = text == null ? "" : text;
            body.workingSet.add(turn);
        }
        return body;
    }

    /**
     * The method writes a cancel for one cell.
     * A write failure is ignored. The wait still ends.
     *
     * @param post The post writes the frame.
     * @param cellId The cell id is the graph ask.
     */
    private static void cancel(Post post, String cellId) {
        try {
            byte[] payload = AmwpCodec.scopeAPayload(0, 1, AetherisNotebookPanel.uuidBytes(cellId), new byte[0]);
            post.write(AmwpConstants.CHANNEL_A, AmwpConstants.TYPE_CANCEL, payload);
        } catch (Exception ignored) {
            // The ask still stops.
        }
    }

    /**
     * The class holds one ask until the reply, the error, or the stop.
     */
    private static final class Wait {
        private final GrokLlmService.DeltaSink sink;
        private final CompletableFuture<String> done = new CompletableFuture<String>();
        private volatile String reply = "";

        /**
         * The constructor keeps the thought sink.
         *
         * @param sink The sink hears kind {@code t}. The value may be null.
         */
        private Wait(GrokLlmService.DeltaSink sink) {
            this.sink = sink;
        }
    }
}

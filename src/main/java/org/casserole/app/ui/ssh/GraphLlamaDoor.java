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

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.aetheris.lcarsgraph.GraphDoor;
import org.casserole.llm.GrokLlmService;
import org.casserole.llm.LlamaCppCallOptions;
import org.casserole.llm.LlamaCppLlmService;
import org.casserole.llm.LlamaOpenApiProperties;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.yaml.snakeyaml.Yaml;

/**
 * The door sends one intent brief to the llama server.
 * The model id is the text after the slash.
 * The call uses {@link LlamaCppLlmService}.
 * The Grok key is not read.
 *
 * @author clayl (2026-12-02)
 */
// @aa-sdd L40 aetheris-plan-f-383.001.md FINESSE:f-383
final class GraphLlamaDoor implements GraphDoor {

    /**
     * The class sends one completion.
     * A test supplies a wire that does not open a socket.
     */
    static abstract class Wire {

        /**
         * The method returns the assistant text.
         * A null options value sends no extra fields.
         *
         * @param model The model is the id after the slash.
         * @param prompt The prompt is the preamble and the ask.
         * @param options The options are the stored llama fields. The value may be null.
         * @param slot The slot receives the HTTP future. The value may be null.
         * @param sink The sink hears a chunk. The value may be null.
         * @return The return value is the assistant text.
         * @throws Exception The method throws this exception when the call fails.
         */
        abstract String complete(String model, Prompt prompt, LlamaCppCallOptions options,
                GrokLlmService.HttpSlot slot, GrokLlmService.DeltaSink sink) throws Exception;
    }

    private final String model;
    private final GrokLlmService.DeltaSink sink;
    private final Runnable end;
    private final LlamaCppCallOptions seated;
    private final Wire wire;
    private DslSession session = new DslSession();
    private final GrokLlmService.HttpSlot slot = new GrokLlmService.HttpSlot();
    private boolean fast;
    private String user = "";

    /**
     * The constructor keeps the model id and the wire.
     * A null wire uses the llama server on the configured base URL.
     * An empty tail is stored empty and {@link #ask} throws before HTTP.
     *
     * @param engine The engine is the graph seat. The value may be empty.
     * @param name The name is the open SSH user. The value may be empty.
     * @param sink The sink hears a chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param seated The options are the stored llama fields. The value may be null.
     * @param wire The wire sends the completion. A null wire uses the llama server.
     */
    GraphLlamaDoor(String engine, String name, GrokLlmService.DeltaSink sink, Runnable end,
            LlamaCppCallOptions seated, Wire wire) {
        this.model = modelId(engine);
        this.user = name == null ? "" : name;
        this.sink = sink;
        this.end = end;
        this.seated = seated;
        this.wire = wire == null ? new ServiceWire() : wire;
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
     * The method reads the model id from an engine word.
     * The text after the slash is trimmed.
     * A missing tail returns an empty string.
     *
     * @param engine The engine is the graph seat. The value may be null.
     * @return The return value is the model id, or an empty string.
     */
    static String modelId(String engine) {
        if (engine == null) {
            return "";
        }
        String trimmed = engine.trim();
        int slash = trimmed.indexOf('/');
        if (slash < 0 || slash + 1 >= trimmed.length()) {
            return "";
        }
        return trimmed.substring(slash + 1).trim();
    }

    /**
     * The method sends the brief and returns the assistant text.
     * An empty model throws {@link GrokLlmService.NoModelException} before HTTP.
     * A thrown call does not keep the ask.
     * {@code end} runs when the ask returns, including when the call throws.
     *
     * @param brief The brief is the intent ask.
     * @return The return value is the assistant text.
     * @throws Exception The exception is a door that does not send.
     */
    // @aa-sdd L40 aetheris-plan-f-383.001.md FINESSE:f-383
    @Override
    public String ask(String brief) throws Exception { // @aa-sdd PK-1513 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (model.length() == 0) {
            throw new GrokLlmService.NoModelException();
        }
        String message = "";
        Exception failed = null;
        boolean sent = false;
        try {
            if (Thread.interrupted()) {
                throw new IllegalStateException("stop");
            }
            String ask = brief == null ? "" : brief;
            String grammar = GraphGrokDoor.grammarFor(fast);
            String text = session.compose(grammar, ask);
            // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
            session.note(text);
            List<Message> messages = GraphGrokDoor.seatedMessages(grammar, session.rounds(), ask);
            // @aa-sdd L40 aetheris-plan-f-349.001.md FINESSE:f-349
            DslTrafficLog.request(user, text);
            sent = true;
            String got = wire.complete(model, new Prompt(messages), seated, slot, sink);
            message = got == null ? "" : got;
            session.land(text, message);
            // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
            session.note(session.face());
            return message;
        } catch (Exception ex) {
            failed = ex;
            throw ex;
        } finally {
            if (sent) {
                DslTrafficLog.response(user, failed == null ? message : failed.toString());
            }
            if (end != null) {
                end.run();
            }
        }
    }

    /**
     * The method cancels the HTTP call this ask is inside.
     * A call that has not published its future returns.
     * The desk does not wait for the cancel.
     */
    // @aa-sdd L40 aetheris-plan-f-335.001.md FINESSE:f-335
    @Override
    public void halt() {
        CompletableFuture<?> future = slot.future;
        if (future != null) {
            future.cancel(true);
        }
    }

    /**
     * The method opens a new DSL session.
     * The next ask sends the preamble.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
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
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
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
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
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
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    @Override
    public int heatBlocks() {
        return session.heatBlocks();
    }

    /**
     * The method selects the preamble for this walk.
     * A change opens a new session so the other grammar is not appended.
     *
     * @param on The flag is true when the walk sends the fast preamble.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    @Override
    public void fast(boolean on) {
        session.useGrammar(on);
        fast = on;
    }

    /**
     * The class calls {@link LlamaCppLlmService}.
     * The base URL comes from the classpath yaml.
     * A missing block uses {@code http://127.0.0.1:3333} and a blank key.
     */
    private static final class ServiceWire extends Wire {

        @Override
        String complete(String model, Prompt prompt, LlamaCppCallOptions options,
                GrokLlmService.HttpSlot slot, GrokLlmService.DeltaSink sink) throws Exception {
            LlamaCppLlmService service = new LlamaCppLlmService(llamaProperties());
            ChatResponse response = service.completeFor(model, prompt, options, slot, sink);
            if (response == null || response.getResult() == null
                    || response.getResult().getOutput() == null) {
                return "";
            }
            String got = response.getResult().getOutput().getText();
            return got == null ? "" : got;
        }
    }

    /**
     * The method reads {@code spring.ai.llama-openapi}.
     * A missing resource returns null.
     * The key is not written to a log.
     *
     * @return The return value is the bound block, or null.
     */
    private static LlamaOpenApiProperties llamaProperties() {
        InputStream in = GraphLlamaDoor.class.getResourceAsStream("/application.yaml");
        if (in == null) {
            return null;
        }
        try {
            Object loaded = new Yaml().load(in);
            if (!(loaded instanceof Map<?, ?>)) {
                return null;
            }
            Object spring = ((Map<?, ?>) loaded).get("spring");
            if (!(spring instanceof Map<?, ?>)) {
                return null;
            }
            Object ai = ((Map<?, ?>) spring).get("ai");
            if (!(ai instanceof Map<?, ?>)) {
                return null;
            }
            Object block = ((Map<?, ?>) ai).get("llama-openapi");
            if (!(block instanceof Map<?, ?>)) {
                return null;
            }
            Map<?, ?> llama = (Map<?, ?>) block;
            LlamaOpenApiProperties properties = new LlamaOpenApiProperties();
            Object base = llama.get("base-url");
            if (base instanceof String) {
                properties.setBaseUrl((String) base);
            }
            Object key = llama.get("api-key");
            if (key instanceof String) {
                properties.setApiKey((String) key);
            }
            return properties;
        } catch (RuntimeException ex) {
            return null;
        } finally {
            try {
                in.close();
            } catch (IOException closed) {
                // The text already left the stream.
            }
        }
    }
}

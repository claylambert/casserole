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
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import org.aetheris.lcarsgraph.GraphDoor;
import org.casserole.llm.GrokLlmService;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.Prompt;
import org.yaml.snakeyaml.Yaml;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * The door sends one intent brief to the ollama server.
 * The model id is the text after the slash.
 * The call posts {@code /api/chat}.
 * The Grok key is not read.
 *
 * @author clayl (2026-12-03)
 */
final class GraphOllamaDoor implements GraphDoor {

    /** The mapper reads and writes the chat JSON. */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** The field is the chat path. */
    static final String CHAT_PATH = "/api/chat";

    /** The field is the default base URL. */
    static final String DEFAULT_BASE = "http://localhost:11434";

    /**
     * The class sends one completion.
     * A test supplies a wire that does not open a socket.
     */
    static abstract class Wire {

        /**
         * The method returns the assistant text.
         * An empty think string omits the think field.
         *
         * @param model The model is the id after the slash.
         * @param prompt The prompt is the preamble and the ask.
         * @param think The think text is the level, the word true, or empty.
         * @param slot The slot receives the HTTP future. The value may be null.
         * @param sink The sink hears a thought. The value may be null.
         * @return The return value is the assistant text.
         * @throws Exception The method throws this exception when the call fails.
         */
        abstract String complete(String model, Prompt prompt, String think,
                GrokLlmService.HttpSlot slot, GrokLlmService.DeltaSink sink) throws Exception;
    }

    private final String model;
    private final String think;
    private final GrokLlmService.DeltaSink sink;
    private final Runnable end;
    private final Wire wire;
    private DslSession session = new DslSession();
    private final GrokLlmService.HttpSlot slot = new GrokLlmService.HttpSlot();
    private boolean fast;
    private String user = "";

    /**
     * The constructor keeps the model id and the wire.
     * A null wire uses the ollama server on the configured base URL.
     * An empty tail is stored empty and {@link #ask} throws before HTTP.
     *
     * @param engine The engine is the graph seat. The value may be empty.
     * @param name The name is the open SSH user. The value may be empty.
     * @param sink The sink hears a thought. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param think The think text is the level, the word true, or empty.
     * @param wire The wire sends the completion. A null wire uses the ollama server.
     */
    GraphOllamaDoor(String engine, String name, GrokLlmService.DeltaSink sink, Runnable end,
            String think, Wire wire) {
        this.model = modelId(engine);
        this.user = name == null ? "" : name;
        this.sink = sink;
        this.end = end;
        this.think = think == null ? "" : think;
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
     * An interrupted thread clears the interrupt status and throws {@link IllegalStateException} with the message stop.
     * A null brief is sent as empty.
     * The session composes the preamble for the Fast flag and the brief.
     * The heat of that text is published.
     * The wire receives the seated messages, the stored think text, the HTTP slot, and the thought ear.
     * The request is written before the wire runs.
     * A null wire result is stored as empty.
     * The session keeps the sent text and the assistant text.
     * The heat of the held window is published.
     * A thrown call does not keep the ask.
     * A call that was logged writes the assistant text, or the failure text, when the ask returns.
     * {@code end} runs when the ask returns, including when the call throws.
     * The model id, the think text, and the wire stay.
     *
     * @param brief The brief is the intent ask.
     * @return The return value is the assistant text.
     * @throws Exception The exception is a door that does not send.
     */
    @Override
    public String ask(String brief) throws Exception { // @aa-sdd PK-1514 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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
            session.note(text);
            List<Message> messages = GraphGrokDoor.seatedMessages(grammar, session.rounds(), ask);
            DslTrafficLog.request(user, text);
            sent = true;
            String got = wire.complete(model, new Prompt(messages), think, slot, sink);
            message = got == null ? "" : got;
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
     * The method selects the preamble for this walk.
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
     * The method builds the chat JSON.
     * A null message list throws with the message {@code ollama empty prompt}.
     * {@code model} is always written. A null model is written as empty.
     * {@code stream} is false.
     * An empty think string omits the think field.
     * The word false also omits the think field.
     * The word true writes a boolean.
     * Any other think text writes that level.
     * A context above zero writes {@code options.num_ctx}.
     * A zero context omits options.
     * A null message, a null message type, or a role other than system, user, or assistant throws with the message {@code ollama unknown role}.
     * A null message text is written as empty.
     * A JSON write that fails throws with the message {@code ollama content shape}.
     * The message list stays.
     *
     * @param model The model is the model id.
     * @param messages The messages are the prompt instructions.
     * @param think The think text is the level, the word true, or empty.
     * @param numCtx The context is the yaml window. Zero omits the field.
     * @return The return value is the JSON body.
     * @throws Exception The method throws this exception for an empty prompt, an unknown role, or a content shape.
     */
    static String requestBody(String model, List<Message> messages, String think, int numCtx) throws Exception {
        if (messages == null) {
            throw new Exception("ollama empty prompt");
        }
        ObjectNode root = MAPPER.createObjectNode();
        root.put("model", model == null ? "" : model);
        ArrayNode wire = root.putArray("messages");
        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);
            if (message == null || message.getMessageType() == null) {
                throw new Exception("ollama unknown role");
            }
            String role = message.getMessageType().getValue();
            if (!"system".equals(role) && !"user".equals(role) && !"assistant".equals(role)) {
                throw new Exception("ollama unknown role");
            }
            String text = message.getText();
            if (text == null) {
                text = "";
            }
            ObjectNode one = wire.addObject();
            one.put("role", role);
            one.put("content", text);
        }
        root.put("stream", false);
        String level = think == null ? "" : think.trim();
        if ("true".equals(level)) {
            root.put("think", true);
        } else if (level.length() > 0 && !"false".equals(level)) {
            root.put("think", level);
        }
        if (numCtx > 0) {
            ObjectNode options = root.putObject("options");
            options.put("num_ctx", numCtx);
        }
        try {
            return MAPPER.writeValueAsString(root);
        } catch (Exception ex) {
            throw new Exception("ollama content shape");
        }
    }

    /**
     * The class posts one chat to the ollama server.
     * The base URL comes from the classpath yaml.
     * A missing block uses {@code http://localhost:11434}.
     * The call sends no Authorization header.
     */
    private static final class ServiceWire extends Wire {

        /**
         * The method posts one chat and returns the assistant text.
         * A null or blank model throws {@link GrokLlmService.NoModelException}.
         * A null prompt or a null instruction list throws with the message {@code ollama empty prompt}.
         * The seat supplies the base URL and the context window.
         * The body is the chat JSON for the trimmed model, the instructions, the think text, and that window.
         * The request is a POST of that JSON to the chat path.
         * The call timeout is 120 seconds and the connect timeout is 10 seconds.
         * No Authorization header is set.
         * A slot that is not null receives the HTTP future before the wait.
         * A status outside 200 through 299 throws {@link GrokLlmService.StatusException}.
         * The assistant text is read from the response body.
         * The prompt stays.
         *
         * @param model The model is the id after the slash.
         * @param prompt The prompt is the preamble and the ask.
         * @param think The think text is the level, the word true, or empty.
         * @param slot The slot receives the HTTP future. The value may be null.
         * @param sink The sink hears a thought. The value may be null.
         * @return The return value is the assistant text.
         * @throws Exception The method throws this exception when the call fails.
         */
        @Override
        String complete(String model, Prompt prompt, String think,
                GrokLlmService.HttpSlot slot, GrokLlmService.DeltaSink sink) throws Exception {
            if (model == null || model.trim().length() == 0) {
                throw new GrokLlmService.NoModelException();
            }
            if (prompt == null || prompt.getInstructions() == null) {
                throw new Exception("ollama empty prompt");
            }
            Seat seat = ollamaSeat();
            String json = requestBody(model.trim(), prompt.getInstructions(), think, seat.numCtx);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(java.net.URI.create(seat.base + CHAT_PATH))
                    .timeout(Duration.ofSeconds(120))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();
            HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            CompletableFuture<HttpResponse<String>> call = http.sendAsync(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (slot != null) {
                slot.future = call;
            }
            HttpResponse<String> response = waitString(call);
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new GrokLlmService.StatusException(response.statusCode(),
                        "Ollama HTTP " + response.statusCode());
            }
            return replyOf(response.body(), sink);
        }
    }

    /**
     * The method reads {@code message.content}.
     * A non-empty {@code message.thinking} is one thought when a sink is present.
     * Empty content throws.
     *
     * @param body The body is the response text.
     * @param sink The sink hears a thought. The value may be null.
     * @return The return value is the assistant content.
     * @throws Exception The method throws this exception when the body cannot be read.
     */
    private static String replyOf(String body, GrokLlmService.DeltaSink sink) throws Exception {
        if (body == null || body.trim().length() == 0) {
            throw new Exception("ollama empty content");
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(body);
        } catch (Exception ex) {
            throw new Exception("ollama content shape");
        }
        JsonNode message = root.get("message");
        if (message == null || !message.isObject()) {
            throw new Exception("ollama empty content");
        }
        JsonNode thinking = message.get("thinking");
        if (thinking != null && thinking.isTextual() && thinking.asText().length() > 0 && sink != null) {
            sink.delta('t', thinking.asText());
        }
        JsonNode content = message.get("content");
        if (content == null || content.isNull()) {
            throw new Exception("ollama empty content");
        }
        if (!content.isTextual()) {
            throw new Exception("ollama content shape");
        }
        if (content.asText().length() == 0) {
            throw new Exception("ollama empty content");
        }
        return content.asText();
    }

    /**
     * The method waits for the string response.
     * Cancel throws {@link GrokLlmService.CallStopped}.
     * Interrupt sets the thread interrupt flag and throws {@link GrokLlmService.CallStopped}.
     *
     * @param call The future is the HTTP call.
     * @return The return value is the HTTP response.
     * @throws Exception The method throws this exception when the wait is stopped or the send fails.
     */
    private static HttpResponse<String> waitString(CompletableFuture<HttpResponse<String>> call) throws Exception {
        try {
            return call.get();
        } catch (CancellationException ex) {
            throw new GrokLlmService.CallStopped();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new GrokLlmService.CallStopped();
        } catch (ExecutionException ex) {
            if (call.isCancelled()) {
                throw new GrokLlmService.CallStopped();
            }
            Throwable cause = ex.getCause();
            if (cause instanceof GrokLlmService.CallStopped) {
                throw (GrokLlmService.CallStopped) cause;
            }
            if (cause instanceof GrokLlmService.StatusException) {
                throw (GrokLlmService.StatusException) cause;
            }
            throw new Exception("ollama transport");
        }
    }

    /**
     * The class holds the base URL and the context window.
     * A missing context stays zero.
     */
    private static final class Seat {
        private String base = DEFAULT_BASE;
        private int numCtx;
    }

    /**
     * The method reads {@code spring.ai.ollama}.
     * A missing resource uses the default base and omits the context.
     * The Grok key is not read.
     *
     * @return The return value is the base URL and the context window.
     */
    private static Seat ollamaSeat() {
        Seat seat = new Seat();
        InputStream in = GraphOllamaDoor.class.getResourceAsStream("/application.yaml");
        if (in == null) {
            return seat;
        }
        try {
            Object loaded = new Yaml().load(in);
            if (!(loaded instanceof Map<?, ?>)) {
                return seat;
            }
            Object spring = ((Map<?, ?>) loaded).get("spring");
            if (!(spring instanceof Map<?, ?>)) {
                return seat;
            }
            Object ai = ((Map<?, ?>) spring).get("ai");
            if (!(ai instanceof Map<?, ?>)) {
                return seat;
            }
            Object block = ((Map<?, ?>) ai).get("ollama");
            if (!(block instanceof Map<?, ?>)) {
                return seat;
            }
            Map<?, ?> ollama = (Map<?, ?>) block;
            Object base = ollama.get("base-url");
            if (base instanceof String) {
                String text = ((String) base).trim();
                while (text.endsWith("/")) {
                    text = text.substring(0, text.length() - 1);
                }
                if (text.length() > 0) {
                    seat.base = text;
                }
            }
            seat.numCtx = numCtxOf(ollama);
            return seat;
        } catch (RuntimeException ex) {
            return seat;
        } finally {
            try {
                in.close();
            } catch (IOException closed) {
                // The text already left the stream.
            }
        }
    }

    /**
     * The method reads {@code chat.options.num-ctx}.
     * A missing field returns zero.
     * Zero omits {@code options.num_ctx}.
     *
     * @param ollama The map is the ollama block.
     * @return The return value is the context window, or zero.
     */
    private static int numCtxOf(Map<?, ?> ollama) {
        Object chat = ollama.get("chat");
        if (!(chat instanceof Map<?, ?>)) {
            return 0;
        }
        Object options = ((Map<?, ?>) chat).get("options");
        if (!(options instanceof Map<?, ?>)) {
            return 0;
        }
        Object value = ((Map<?, ?>) options).get("num-ctx");
        int read = 0;
        if (value instanceof Number) {
            read = ((Number) value).intValue();
        } else if (value instanceof String) {
            try {
                read = Integer.parseInt(((String) value).trim());
            } catch (NumberFormatException ex) {
                return 0;
            }
        }
        if (read < 0) {
            return 0;
        }
        return read;
    }
}
/*****************************************************************************************
 * End of Class: GraphOllamaDoor.java 122026
 ****************************************************************************************/

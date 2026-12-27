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
import java.util.Locale;
import java.util.Map;

import org.aetheris.lcarsgraph.GraphDoor;
import org.casserole.config.CasseroleProperties;
import org.casserole.lamina.LaminaEngine;
import org.casserole.llm.GrokCallOptions;
import org.casserole.llm.GrokLlmService;
import org.casserole.llm.LlamaCppCallOptions;
import org.casserole.pool.PoolChat;
import org.casserole.pool.PoolChatServer;
import org.yaml.snakeyaml.Yaml;

/**
 * The class chooses the door for the engine word.
 * The word pool opens the pool door.
 * The family llama-openapi opens the llama door.
 * The family ollama opens the ollama door.
 * Any other word opens the Grok door.
 *
 * @author clayl (2026-11-24)
 */
final class GraphDoors {

    private static LaminaEngine engine;
    private static PoolChat chat;

    /**
     * The constructor blocks instances.
     * The shared chat and the shared engine stay as they are.
     * No door is opened.
     */
    private GraphDoors() {
    }

    /**
     * The method reports whether the engine word is pool.
     * A null word returns false.
     * The compare is lowercase after trim.
     * The word pool returns true.
     * A word that starts with {@code pool/} is pool.
     * Any other word returns false.
     * The engine word stays.
     *
     * @param engineWord The engine is the card's execution target.
     * @return The return value is true when the word is pool.
     */
    static boolean poolWord(String engineWord) {
        if (engineWord == null) {
            return false;
        }
        String trimmed = engineWord.trim().toLowerCase(Locale.ROOT);
        if ("pool".equals(trimmed)) {
            return true;
        }
        return trimmed.startsWith("pool/");
    }

    /**
     * The method reports whether the engine word is llama-openapi.
     * A null word returns false.
     * An empty word after trim returns false.
     * The family is the text before the slash, or the whole word when there is no slash.
     * The compare is lowercase after trim.
     * The bare word llama is not this family.
     * The engine word stays.
     *
     * @param engineWord The engine is the card's execution target.
     * @return The return value is true when the family is llama-openapi.
     */
    static boolean llamaWord(String engineWord) {
        if (engineWord == null) {
            return false;
        }
        String trimmed = engineWord.trim();
        if (trimmed.length() == 0) {
            return false;
        }
        int slash = trimmed.indexOf('/');
        String family = slash < 0 ? trimmed : trimmed.substring(0, slash);
        return "llama-openapi".equals(family.toLowerCase(Locale.ROOT));
    }

    /**
     * The method reports whether the engine word is ollama.
     * A null word returns false.
     * An empty word after trim returns false.
     * The family is the text before the slash, or the whole word when there is no slash.
     * The compare is lowercase after trim.
     * The bare word ollama is this family.
     * The engine word stays.
     *
     * @param engineWord The engine is the card's execution target.
     * @return The return value is true when the family is ollama.
     */
    static boolean ollamaWord(String engineWord) {
        if (engineWord == null) {
            return false;
        }
        String trimmed = engineWord.trim();
        if (trimmed.length() == 0) {
            return false;
        }
        int slash = trimmed.indexOf('/');
        String family = slash < 0 ? trimmed : trimmed.substring(0, slash);
        return "ollama".equals(family.toLowerCase(Locale.ROOT));
    }

    /**
     * The method opens the door for the engine word.
     * The word pool returns a pool door that builds its chat on the first ask.
     * The family llama-openapi returns the llama door.
     * The family ollama returns the ollama door.
     * Any other word returns the Grok door.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @return The door for this walk.
     */
    static GraphDoor open(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end) {
        if (poolWord(engineWord)) {
            return new GraphPoolDoor(null, true, user, thinking, sink, end, "");
        }
        if (llamaWord(engineWord)) {
            return llama(engineWord, user, thinking, sink, end, null, null);
        }
        if (ollamaWord(engineWord)) {
            return ollama(engineWord, user, thinking, sink, end, null, "");
        }
        return grok(engineWord, user, thinking, sink, end);
    }

    /**
     * The method opens the door and uses an injected pool chat.
     * A null chat on the pool word throws on ask and does not build an engine.
     * A Grok word ignores the injected chat.
     * A llama-openapi word ignores the injected chat.
     * An ollama word ignores the injected chat.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param injected The chat the pool door uses. The value may be null.
     * @return The door for this walk.
     */
    static GraphDoor open(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end, PoolChat injected) {
        if (poolWord(engineWord)) {
            return new GraphPoolDoor(injected, false, user, thinking, sink, end, "");
        }
        if (llamaWord(engineWord)) {
            return llama(engineWord, user, thinking, sink, end, null, null);
        }
        if (ollamaWord(engineWord)) {
            return ollama(engineWord, user, thinking, sink, end, null, "");
        }
        return grok(engineWord, user, thinking, sink, end);
    }

    /**
     * The method opens the door and uses an injected llama wire.
     * A null wire on a llama-openapi word uses the llama server.
     * A pool word ignores the wire.
     * An ollama word ignores the wire and opens the ollama door.
     * Any other word ignores the wire and opens the Grok door.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param wire The wire sends the llama completion. The value may be null.
     * @param llamaOptions The options are the stored llama fields. The value may be null.
     * @return The door for this walk.
     */
    static GraphDoor open(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end, GraphLlamaDoor.Wire wire,
            LlamaCppCallOptions llamaOptions) {
        if (poolWord(engineWord)) {
            return new GraphPoolDoor(null, true, user, thinking, sink, end, "");
        }
        if (llamaWord(engineWord)) {
            return llama(engineWord, user, thinking, sink, end, wire, llamaOptions);
        }
        if (ollamaWord(engineWord)) {
            return ollama(engineWord, user, thinking, sink, end, null, "");
        }
        return grok(engineWord, user, thinking, sink, end);
    }

    /**
     * The method opens the door and uses an injected ollama wire.
     * A null wire on an ollama word throws when the ask runs.
     * A pool word ignores the wire.
     * A llama-openapi word ignores the wire.
     * Any other word ignores the wire and opens the Grok door.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param wire The wire sends the ollama completion. The value may be null.
     * @param think The think text is the level, the word true, or empty.
     * @return The door for this walk.
     */
    static GraphDoor open(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end, GraphOllamaDoor.Wire wire, String think) {
        if (poolWord(engineWord)) {
            return new GraphPoolDoor(null, true, user, thinking, sink, end, "");
        }
        if (llamaWord(engineWord)) {
            return llama(engineWord, user, thinking, sink, end, null, null);
        }
        if (ollamaWord(engineWord)) {
            return ollama(engineWord, user, thinking, sink, end, wire, think);
        }
        return grok(engineWord, user, thinking, sink, end);
    }

    /**
     * The method opens the door and keeps the stored model options.
     * A null options value leaves the Grok door on its own call options.
     * The word pool still opens the pool door.
     * The family llama-openapi opens the llama door.
     * The family ollama opens the ollama door. A null ollama wire throws when that ask runs.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param options The options are the stored model options. The value may be null.
     * @param llamaOptions The options are the stored llama fields. The value may be null.
     * @param ollamaThink The think text is the level, the word true, or empty.
     * @param ollamaWire The wire sends the ollama completion. The value may be null.
     * @return The door for this walk.
     */
    static GraphDoor openSeated(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end, GrokCallOptions options,
            LlamaCppCallOptions llamaOptions, String ollamaThink, GraphOllamaDoor.Wire ollamaWire) {
        if (poolWord(engineWord)) {
            String level = options == null ? "" : options.reasoningEffort;
            return new GraphPoolDoor(null, true, user, thinking, sink, end, level);
        }
        if (llamaWord(engineWord)) {
            return llama(engineWord, user, thinking, sink, end, null, llamaOptions);
        }
        if (ollamaWord(engineWord)) {
            return ollama(engineWord, user, thinking, sink, end, ollamaWire, ollamaThink);
        }
        GraphGrokDoor door = thinking
                ? new GraphGrokDoor(engineWord, sink, end, options)
                : new GraphGrokDoor(engineWord, null, null, options);
        door.seatUser(user);
        return door;
    }

    /**
     * The method opens the door on the session this login already holds.
     * A null session leaves the door on a new session.
     * A later update continues that session. A fresh walk still calls begin.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param options The options are the stored model options. The value may be null.
     * @param llamaOptions The options are the stored llama fields. The value may be null.
     * @param ollamaThink The think text is the level, the word true, or empty.
     * @param session The session is that login's DSL window. The value may be null.
     * @param ollamaWire The wire sends the ollama completion. The value may be null.
     * @return The door for this walk.
     */
    static GraphDoor openSeated(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end, GrokCallOptions options,
            LlamaCppCallOptions llamaOptions, String ollamaThink, DslSession session,
            GraphOllamaDoor.Wire ollamaWire) {
        GraphDoor door = openSeated(engineWord, user, thinking, sink, end, options, llamaOptions, ollamaThink,
                ollamaWire);
        seat(door, session);
        return door;
    }

    /**
     * The method seats one session on the door this walk will use.
     * A null session returns. A door that keeps no session returns.
     *
     * @param door The door sends the next ask.
     * @param session The session is that login's DSL window. The value may be null.
     */
    private static void seat(GraphDoor door, DslSession session) {
        if (session == null || door == null) {
            return;
        }
        if (door instanceof GraphPoolDoor) {
            ((GraphPoolDoor) door).seatSession(session);
            return;
        }
        if (door instanceof GraphLlamaDoor) {
            ((GraphLlamaDoor) door).seatSession(session);
            return;
        }
        if (door instanceof GraphOllamaDoor) {
            ((GraphOllamaDoor) door).seatSession(session);
            return;
        }
        if (door instanceof GraphGrokDoor) {
            ((GraphGrokDoor) door).seatSession(session);
        }
    }

    /**
     * The method builds the pool chat on the first ask.
     * The engine has metrics off. The chat is one {@link PoolChatServer}.
     * A later call returns the same chat.
     *
     * @return The chat for a pool ask.
     */
    static synchronized PoolChat supply() {
        if (chat != null) {
            return chat;
        }
        LaminaEngine built = new LaminaEngine(false);
        try {
            chat = new PoolChatServer(built, poolProperties());
            engine = built;
            return chat;
        } catch (RuntimeException ex) {
            built.shutdown();
            throw ex;
        }
    }

    /**
     * The method shuts a chat that {@link #supply} built.
     * A second call does nothing. The method does not throw.
     */
    static synchronized void release() {
        PoolChat held = chat;
        LaminaEngine lane = engine;
        chat = null;
        engine = null;
        try {
            if (held != null) {
                held.shutdown();
            }
        } finally {
            if (lane != null) {
                lane.shutdown();
            }
        }
    }

    /**
     * The method opens the llama door.
     * Thinking off leaves the call unstreamed.
     * A null wire uses the llama server.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param wire The wire sends the completion. The value may be null.
     * @param llamaOptions The options are the stored llama fields. The value may be null.
     * @return The llama door.
     */
    private static GraphDoor llama(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end, GraphLlamaDoor.Wire wire,
            LlamaCppCallOptions llamaOptions) {
        if (thinking) {
            return new GraphLlamaDoor(engineWord, user, sink, end, llamaOptions, wire);
        }
        return new GraphLlamaDoor(engineWord, user, null, null, llamaOptions, wire);
    }

    /**
     * The method opens the ollama door.
     * Thinking off leaves the call unstreamed and omits think.
     * A null wire throws when the ask runs.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param wire The wire sends the completion. The value may be null.
     * @param think The think text is the level, the word true, or empty.
     * @return The ollama door.
     */
    private static GraphDoor ollama(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end, GraphOllamaDoor.Wire wire, String think) {
        if (thinking) {
            String level = think == null ? "" : think;
            return new GraphOllamaDoor(engineWord, user, sink, end, level, wire);
        }
        return new GraphOllamaDoor(engineWord, user, null, null, "", wire);
    }

    /**
     * The method opens the Grok door.
     * Thinking off leaves the call unstreamed.
     *
     * @param engineWord The engine is the card's execution target.
     * @param user The user is the open SSH name.
     * @param thinking The flag is true when a thought ear is present.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @return The Grok door.
     */
    private static GraphDoor grok(String engineWord, String user, boolean thinking,
            GrokLlmService.DeltaSink sink, Runnable end) {
        GraphGrokDoor door = thinking
                ? new GraphGrokDoor(engineWord, sink, end)
                : new GraphGrokDoor(engineWord);
        door.seatUser(user);
        return door;
    }

    /**
     * The method reads {@code casserole.pool} from the classpath yaml.
     * A new properties object and a new pool block are built first.
     * A missing resource stores that pool and returns.
     * The yaml root is loaded from the stream.
     * A pool map copies a string host, a string secret, and a string cwd.
     * A present port key stores the integer, or 0 when the value is not a number.
     * A present cap key stores the integer, or 4 when the value is not a number.
     * A missing block keeps the local child.
     * A runtime failure while reading still returns the pool built so far.
     * The stream is closed. A close failure is ignored.
     * The serve token is not written to a log.
     *
     * @return The return value is the properties the pool chat reads.
     */
    private static CasseroleProperties poolProperties() {
        CasseroleProperties properties = new CasseroleProperties();
        CasseroleProperties.Pool pool = new CasseroleProperties.Pool();
        InputStream in = GraphDoors.class.getResourceAsStream("/application.yaml");
        if (in == null) {
            properties.setPool(pool);
            return properties;
        }
        try {
            Object loaded = new Yaml().load(in);
            Map<?, ?> block = poolBlock(loaded);
            if (block != null) {
                Object host = block.get("host");
                if (host instanceof String) {
                    pool.setHost((String) host);
                }
                if (block.containsKey("port")) {
                    pool.setPort(number(block.get("port"), 0));
                }
                Object secret = block.get("secret");
                if (secret instanceof String) {
                    pool.setSecret((String) secret);
                }
                Object cwd = block.get("cwd");
                if (cwd instanceof String) {
                    pool.setCwd((String) cwd);
                }
                if (block.containsKey("cap")) {
                    pool.setCap(number(block.get("cap"), 4));
                }
            }
        } catch (RuntimeException ex) {
            // The local child stays.
        } finally {
            try {
                in.close();
            } catch (IOException closed) {
                // The text already left the stream.
            }
        }
        properties.setPool(pool);
        return properties;
    }

    /**
     * The method reads the pool map.
     * A root that is not a map returns null.
     * A casserole value that is not a map returns null.
     * A pool value that is not a map returns null.
     * The pool map is returned.
     * The loaded value stays.
     *
     * @param loaded The loaded value is the yaml root.
     * @return The return value is the pool map, or null.
     */
    private static Map<?, ?> poolBlock(Object loaded) {
        if (!(loaded instanceof Map<?, ?>)) {
            return null;
        }
        Object casserole = ((Map<?, ?>) loaded).get("casserole");
        if (!(casserole instanceof Map<?, ?>)) {
            return null;
        }
        Object pool = ((Map<?, ?>) casserole).get("pool");
        if (!(pool instanceof Map<?, ?>)) {
            return null;
        }
        return (Map<?, ?>) pool;
    }

    /**
     * The method reads an integer.
     * A number returns its int value.
     * A string is trimmed and parsed.
     * A string that is not an integer returns the fallback.
     * A value that is not a number and not a string returns the fallback.
     * The value stays.
     *
     * @param value The value is the yaml field.
     * @param fallback The fallback is used when the field is not a number.
     * @return The return value is the integer.
     */
    private static int number(Object value, int fallback) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt(((String) value).trim());
            } catch (NumberFormatException ex) {
                return fallback;
            }
        }
        return fallback;
    }
}
/*****************************************************************************************
 * End of Class: GraphDoors.java 122026
 ****************************************************************************************/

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

import java.util.LinkedHashMap;
import java.util.Map;

import org.casserole.llm.GrokCallOptions;
import org.casserole.llm.LlamaCppCallOptions;
import org.casserole.pool.PoolChatServer;

/**
 * The seat is one user's graph model and the options chosen with it.
 * A word alone is the engine. A kept seat also holds the options.
 * The think file stores the seat under that user.
 *
 * @author clayl (2026-11-26)
 */
// @aa-sdd L40 aetheris-plan-f-324.001.md FINESSE:f-324
final class GraphModelSeat {

    private String engine = "";
    private boolean kept;
    private String effort = "high";
    private boolean sendEffort = true;
    private boolean stream;
    private boolean burner;
    private double temperature = 1.0d;
    private int maxTokens = 128000;
    private boolean grokOn;
    private boolean ollamaOn;
    private String ollamaLevel = "";
    private boolean poolOn;
    private boolean llamaTemperaturePresent;
    private double llamaTemperature;
    private boolean llamaMaxPresent;
    private int llamaMaxTokens;
    private boolean fast = true;
    private boolean fastHeld;
    private boolean paletteHeld;
    private int paletteAt = -1;
    private boolean dividerHeld;
    private int divider = -1;

    /**
     * The method reads one yaml value.
     * A string is the engine word and the options are not kept.
     * A map with an option key keeps the options.
     * A null value returns null.
     *
     * @param value The value is the stored yaml node.
     * @return The return value is the seat, or null.
     */
    static GraphModelSeat parse(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String) {
            GraphModelSeat seat = new GraphModelSeat();
            seat.engine = ((String) value).trim();
            return seat;
        }
        if (!(value instanceof Map)) {
            String word = String.valueOf(value).trim();
            if (word.length() == 0 || "null".equals(word)) {
                return null;
            }
            GraphModelSeat seat = new GraphModelSeat();
            seat.engine = word;
            return seat;
        }
        Map<?, ?> row = (Map<?, ?>) value;
        GraphModelSeat seat = new GraphModelSeat();
        seat.engine = text(row.get("engine"));
        if (hasOption(row)) {
            seat.kept = true;
            seat.effort = text(row.get("reasoning_effort"));
            if (seat.effort.length() == 0) {
                seat.effort = "high";
            }
            seat.sendEffort = !row.containsKey("send_reasoning_effort") || flag(row.get("send_reasoning_effort"));
            seat.stream = flag(row.get("stream"));
            seat.burner = flag(row.get("burner_cloud"));
            if (row.get("temperature") instanceof Number) {
                seat.temperature = ((Number) row.get("temperature")).doubleValue();
            }
            if (row.get("max_completion_tokens") instanceof Number) {
                seat.maxTokens = ((Number) row.get("max_completion_tokens")).intValue();
            }
            seat.grokOn = flag(row.get("grok_on"));
            seat.ollamaOn = flag(row.get("ollama_on"));
            seat.ollamaLevel = text(row.get("ollama_level"));
            seat.poolOn = flag(row.get("pool_on"));
            if (row.get("llama_temperature") instanceof Number) {
                seat.llamaTemperaturePresent = true;
                seat.llamaTemperature = ((Number) row.get("llama_temperature")).doubleValue();
            }
            if (row.get("llama_max_tokens") instanceof Number) {
                seat.llamaMaxPresent = true;
                seat.llamaMaxTokens = ((Number) row.get("llama_max_tokens")).intValue();
            }
        }
        if (row.containsKey("graph_fast") && row.get("graph_fast") != null) {
            seat.fastHeld = true;
            seat.fast = flag(row.get("graph_fast"));
        }
        if (row.get("graph_palette") instanceof Number) {
            int at = ((Number) row.get("graph_palette")).intValue();
            if (at >= 0 && at < 100) {
                seat.paletteHeld = true;
                seat.paletteAt = at;
            }
        }
        if (row.get("graph_divider") instanceof Number) {
            int share = ((Number) row.get("graph_divider")).intValue();
            if (share >= 0 && share <= 1000) {
                seat.dividerHeld = true;
                seat.divider = share;
            }
        }
        return seat;
    }

    /**
     * The method writes the seat for the think file.
     * A seat that has not kept options writes the engine word.
     * A kept seat writes the engine and the options.
     * An empty engine returns null.
     *
     * @return The return value is the yaml node, or null.
     */
    Object yamlValue() {
        if (engine == null || engine.trim().length() == 0) {
            return null;
        }
        if (!kept) {
            if (!fastHeld && !paletteHeld && !dividerHeld) {
                return engine.trim();
            }
            LinkedHashMap<String, Object> light = new LinkedHashMap<String, Object>();
            light.put("engine", engine.trim());
            if (fastHeld) {
                light.put("graph_fast", Boolean.valueOf(fast));
            }
            if (paletteHeld) {
                light.put("graph_palette", Integer.valueOf(paletteAt));
            }
            if (dividerHeld) {
                light.put("graph_divider", Integer.valueOf(divider));
            }
            return light;
        }
        LinkedHashMap<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("engine", engine.trim());
        row.put("reasoning_effort", effort == null ? "high" : effort);
        row.put("send_reasoning_effort", Boolean.valueOf(sendEffort));
        row.put("stream", Boolean.valueOf(stream));
        row.put("burner_cloud", Boolean.valueOf(burner));
        row.put("temperature", Double.valueOf(temperature));
        row.put("max_completion_tokens", Integer.valueOf(maxTokens));
        row.put("grok_on", Boolean.valueOf(grokOn));
        row.put("ollama_on", Boolean.valueOf(ollamaOn));
        row.put("ollama_level", ollamaLevel == null ? "" : ollamaLevel);
        row.put("pool_on", Boolean.valueOf(poolOn));
        if (llamaTemperaturePresent) {
            row.put("llama_temperature", Double.valueOf(llamaTemperature));
        }
        if (llamaMaxPresent) {
            row.put("llama_max_tokens", Integer.valueOf(llamaMaxTokens));
        }
        if (fastHeld) {
            row.put("graph_fast", Boolean.valueOf(fast));
        }
        if (paletteHeld) {
            row.put("graph_palette", Integer.valueOf(paletteAt));
        }
        if (dividerHeld) {
            row.put("graph_divider", Integer.valueOf(divider));
        }
        return row;
    }

    /**
     * The method reports whether the options were stored.
     *
     * @return The return value is true when the options are kept.
     */
    boolean kept() {
        return kept;
    }

    /**
     * The method returns the engine word.
     *
     * @return The return value is the trimmed word, or empty.
     */
    String engine() {
        return engine == null ? "" : engine.trim();
    }

    /**
     * The method stores the engine word.
     * The options stay as they are.
     *
     * @param word The word is the engine. A null word stores empty.
     */
    void engine(String word) {
        engine = word == null ? "" : word.trim();
    }

    /**
     * The method stores an engine word when the seat has none.
     * A seat that already has an engine keeps that word.
     * An empty word leaves the engine empty.
     * A kept seat with an empty engine is omitted from the think file.
     *
     * @param word The word is the engine. A null word leaves the engine empty.
     */
    // @aa-sdd L40 aetheris-plan-f-332.001.md FINESSE:f-332
    void arm(String word) {
        if (engine != null && engine.trim().length() > 0) {
            return;
        }
        if (word == null || word.trim().length() == 0) {
            return;
        }
        engine = word.trim();
    }

    /**
     * The method stores the thinking flags and marks the options kept.
     * The engine word stays as it is.
     * A later open reads these flags from the kept seat.
     *
     * @param pool The flag is the pool thinking checkbox.
     * @param ollama The flag is the Ollama thinking checkbox.
     * @param level The level is the Ollama effort text.
     * @param grok The flag is the Grok thinking checkbox.
     */
    // @aa-sdd L40 aetheris-plan-f-332.001.md FINESSE:f-332
    void absorbThink(boolean pool, boolean ollama, String level, boolean grok) {
        poolOn = pool;
        ollamaOn = ollama;
        ollamaLevel = level == null ? "" : level.trim();
        grokOn = grok;
        kept = true;
    }

    /**
     * The method stores the Grok options and marks them kept.
     *
     * @param modelId The model id normalizes the effort.
     * @param effortWord The effort is the level text.
     * @param send The flag sends the effort.
     * @param streamOn The flag streams the call.
     * @param burnerOn The flag allows a burner hop.
     * @param temp The value is the temperature.
     * @param max The value is the completion cap.
     * @param thinking The flag is the Grok thinking checkbox.
     */
    void keepGrok(String modelId, String effortWord, boolean send, boolean streamOn, boolean burnerOn,
            double temp, int max, boolean thinking) {
        effort = GrokSettingsDocument.normalizeEffort(modelId, effortWord);
        sendEffort = send;
        stream = streamOn;
        burner = burnerOn;
        temperature = temp;
        if (max >= 1) {
            maxTokens = max;
        }
        grokOn = thinking;
        kept = true;
    }

    /**
     * The method stores the Ollama thinking options and marks them kept.
     *
     * @param on The flag is the Ollama thinking checkbox.
     * @param level The level is the effort text.
     */
    void keepOllama(boolean on, String level) {
        ollamaOn = on;
        ollamaLevel = level == null ? "" : level.trim();
        kept = true;
    }

    /**
     * The method stores the pool thinking flag and marks the options kept.
     *
     * @param on The flag is the pool thinking checkbox.
     */
    void keepPool(boolean on) {
        keepPool(on, effort);
    }

    /**
     * The method stores the pool thinking flag and the pool effort.
     * A word outside the four levels is stored as {@code high}.
     *
     * @param on The flag is the pool thinking checkbox.
     * @param level The level is the effort word.
     */
    // @aa-sdd L40 aetheris-plan-f-340.001.md FINESSE:f-340
    void keepPool(boolean on, String level) {
        poolOn = on;
        String legal = PoolChatServer.poolLevel(level);
        effort = legal.length() == 0 ? "high" : legal;
        kept = true;
    }

    /**
     * The method stores the Fast flag.
     * The kept options stay as they are.
     * A word seat stays a word until this flag is stored.
     *
     * @param on The flag is true when the light brief is sent.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    void keepFast(boolean on) {
        fast = on;
        fastHeld = true;
    }

    /**
     * The method stores the last palette index.
     * An index outside 0 through 99 is left unstored.
     * The kept options stay as they are.
     *
     * @param at The index is the last color this user received.
     */
    void keepPalette(int at) {
        if (at < 0 || at > 99) {
            return;
        }
        paletteAt = at;
        paletteHeld = true;
    }

    /**
     * The method reports the last palette index.
     * A seat that has not stored the index returns -1.
     *
     * @return The return value is the index, or -1.
     */
    int paletteAt() {
        return paletteHeld ? paletteAt : -1;
    }

    /**
     * The method reports whether the palette index was stored.
     *
     * @return The return value is true when the index is kept.
     */
    boolean paletteHeld() {
        return paletteHeld;
    }

    /**
     * The method reports the Fast flag.
     * A seat that has not stored the flag is on.
     * A null value is not stored.
     * A stored flag wins.
     *
     * @return The return value is true when the light brief is sent.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-344.001.md FINESSE:f-344
    boolean fast() {
        return fast;
    }

    /**
     * The method reports whether the Fast flag was stored.
     *
     * @return The return value is true when the operator stored the flag.
     */
    boolean fastHeld() {
        return fastHeld;
    }

    /**
     * The method stores the inspector divider share.
     * The kept options stay as they are.
     * A word seat stays a word until this share is stored.
     * A share below 0 stores 0.
     * A share above 1000 stores 1000.
     *
     * @param perMille The share is per mille of the span beside the divider.
     */
    // @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
    void keepDivider(int perMille) {
        int stored = perMille;
        if (stored < 0) {
            stored = 0;
        }
        if (stored > 1000) {
            stored = 1000;
        }
        divider = stored;
        dividerHeld = true;
    }

    /**
     * The method returns the stored divider share.
     * A seat that has not stored a share returns -1.
     *
     * @return The return value is from 0 through 1000, or -1.
     */
    // @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
    int divider() {
        return dividerHeld ? divider : -1;
    }

    /**
     * The method reports whether the divider share was stored.
     *
     * @return The return value is true when the operator stored the share.
     */
    // @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
    boolean dividerHeld() {
        return dividerHeld;
    }

    /**
     * The method stores the llama temperature and cap and marks the options kept.
     *
     * @param tempPresent The flag is true when a temperature was stored.
     * @param temp The value is the temperature.
     * @param maxPresent The flag is true when a cap was stored.
     * @param max The value is the cap.
     */
    void keepLlama(boolean tempPresent, double temp, boolean maxPresent, int max) {
        llamaTemperaturePresent = tempPresent;
        llamaTemperature = temp;
        llamaMaxPresent = maxPresent;
        llamaMaxTokens = max;
        kept = true;
    }

    /**
     * The method builds the DSL call options for a kept engine.
     * A pool engine returns the effort word only.
     * A Grok engine returns the stored Grok options.
     * Any other engine returns null.
     * A seat that has not kept options returns null.
     * Thinking on forces the stream on for a Grok engine.
     * A stored stream also turns the stream on for a Grok engine.
     *
     * @param thinking The flag is true when the thinking ear is open.
     * @return The return value is the call options, or null.
     */
    // @aa-sdd L40 aetheris-plan-f-340.001.md FINESSE:f-340
    GrokCallOptions callOptions(boolean thinking) {
        if (!kept) {
            return null;
        }
        if ("pool".equals(AetherisStage2.providerId(engine))) {
            GrokCallOptions options = new GrokCallOptions();
            String level = PoolChatServer.poolLevel(effort);
            options.reasoningEffort = level.length() == 0 ? "high" : level;
            options.sendReasoningEffort = true;
            return options;
        }
        if (!"grok".equals(AetherisStage2.providerId(engine))) {
            return null;
        }
        GrokCallOptions options = new GrokCallOptions();
        options.reasoningEffort = effort == null ? "" : effort;
        options.sendReasoningEffort = sendEffort;
        options.temperature = temperature;
        options.maxCompletionTokens = maxTokens < 1 ? 4000 : maxTokens;
        options.thinkStream = thinking || stream;
        return options;
    }

    /**
     * The method builds the llama call options for a stored temperature or cap.
     * A seat with neither flag returns null.
     * A Grok cap is not copied.
     *
     * @return The return value is the llama options, or null.
     */
    // @aa-sdd L40 aetheris-plan-f-383.001.md FINESSE:f-383
    LlamaCppCallOptions llamaOptions() {
        if (!llamaTemperaturePresent && !llamaMaxPresent) {
            return null;
        }
        LlamaCppCallOptions options = new LlamaCppCallOptions();
        if (llamaTemperaturePresent) {
            options.temperature = Double.valueOf(llamaTemperature);
        }
        if (llamaMaxPresent) {
            options.maxTokens = Integer.valueOf(llamaMaxTokens);
        }
        return options;
    }

    String effort() {
        return effort == null ? "" : effort;
    }

    boolean sendEffort() {
        return sendEffort;
    }

    boolean stream() {
        return stream;
    }

    boolean burner() {
        return burner;
    }

    double temperature() {
        return temperature;
    }

    int maxTokens() {
        return maxTokens;
    }

    boolean grokOn() {
        return grokOn;
    }

    boolean ollamaOn() {
        return ollamaOn;
    }

    String ollamaLevel() {
        return ollamaLevel == null ? "" : ollamaLevel;
    }

    boolean poolOn() {
        return poolOn;
    }

    boolean llamaTemperaturePresent() {
        return llamaTemperaturePresent;
    }

    double llamaTemperature() {
        return llamaTemperature;
    }

    boolean llamaMaxPresent() {
        return llamaMaxPresent;
    }

    int llamaMaxTokens() {
        return llamaMaxTokens;
    }

    private static boolean hasOption(Map<?, ?> row) {
        return row.containsKey("reasoning_effort")
                || row.containsKey("send_reasoning_effort")
                || row.containsKey("stream")
                || row.containsKey("burner_cloud")
                || row.containsKey("temperature")
                || row.containsKey("max_completion_tokens")
                || row.containsKey("grok_on")
                || row.containsKey("ollama_on")
                || row.containsKey("ollama_level")
                || row.containsKey("pool_on")
                || row.containsKey("llama_temperature")
                || row.containsKey("llama_max_tokens");
    }

    private static String text(Object value) {
        if (value == null) {
            return "";
        }
        return String.valueOf(value).trim();
    }

    private static boolean flag(Object value) {
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        if (value == null) {
            return false;
        }
        String word = String.valueOf(value).trim();
        return "true".equalsIgnoreCase(word) || "yes".equalsIgnoreCase(word) || "1".equals(word);
    }
}

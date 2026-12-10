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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.casserole.llm.GrokCallOptions;
import org.casserole.llm.LlamaCppCallOptions;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * The seat proof stays off the home directory.
 * The test does not open a socket.
 *
 * @author clayl (2026-11-26)
 */
class GraphModelSeatTest {

    /**
     * The method reads a stored engine word.
     * The options are not kept.
     * The DSL call options stay absent.
     */
    @Test
    void aLegacyWordKeepsTheEngineOnly() {
        GraphModelSeat seat = GraphModelSeat.parse("grok/grok-4.7");
        assertEquals("grok/grok-4.7", seat.engine());
        assertFalse(seat.kept());
        assertNull(seat.callOptions(true));
        assertEquals("grok/grok-4.7", seat.yamlValue());
    }

    /**
     * The method stores the Grok options and reads them back from yaml.
     * The call uses the stored effort, the cap, and the temperature.
     * Thinking on forces the stream on.
     */
    @Test
    void aKeptGraphModelReturnsTheSameOptions() {
        GraphModelSeat seat = new GraphModelSeat();
        seat.engine("grok/grok-4.7");
        seat.keepGrok("grok-4.7", "low", true, false, true, 0.25d, 2222, true);
        seat.keepOllama(true, "medium");
        seat.keepPool(true);
        seat.keepLlama(true, 0.4d, true, 512);
        Object node = seat.yamlValue();
        Object loaded = new Yaml().load(new Yaml().dump(node));
        GraphModelSeat again = GraphModelSeat.parse(loaded);
        assertTrue(again.kept());
        assertEquals("grok/grok-4.7", again.engine());
        assertEquals("low", again.effort());
        assertTrue(again.sendEffort());
        assertFalse(again.stream());
        assertTrue(again.burner());
        assertEquals(0.25d, again.temperature(), 0.0001d);
        assertEquals(2222, again.maxTokens());
        assertTrue(again.grokOn());
        assertTrue(again.ollamaOn());
        assertEquals("medium", again.ollamaLevel());
        assertTrue(again.poolOn());
        assertTrue(again.llamaTemperaturePresent());
        assertEquals(0.4d, again.llamaTemperature(), 0.0001d);
        assertTrue(again.llamaMaxPresent());
        assertEquals(512, again.llamaMaxTokens());
        GrokCallOptions quiet = again.callOptions(false);
        assertEquals("low", quiet.reasoningEffort);
        assertTrue(quiet.sendReasoningEffort);
        assertEquals(2222, quiet.maxCompletionTokens);
        assertEquals(0.25d, quiet.temperature, 0.0001d);
        assertFalse(quiet.thinkStream);
        GrokCallOptions thinking = again.callOptions(true);
        assertTrue(thinking.thinkStream);
        assertEquals("high", poolSeat().callOptions(true).reasoningEffort);
    }

    /**
     * The method reads a map that names only the engine.
     * The options stay unkept.
     */
    @Test
    void anEngineMapWithoutOptionsStaysAWord() {
        Map<String, String> row = new java.util.LinkedHashMap<String, String>();
        row.put("engine", "pool");
        GraphModelSeat seat = GraphModelSeat.parse(row);
        assertEquals("pool", seat.engine());
        assertFalse(seat.kept());
        assertEquals("pool", seat.yamlValue());
    }

    /**
     * The method keeps a pool check and then asks for the file node.
     * A kept seat with an empty engine is omitted.
     * That omission is why a Thinking check failed to return.
     */
    @Test
    void anEmptyEngineOmitsTheKeptSeat() {
        GraphModelSeat seat = new GraphModelSeat();
        seat.keepPool(true);
        assertTrue(seat.kept());
        assertEquals("", seat.engine());
        assertNull(seat.yamlValue());
    }

    /**
     * The method arms the pool engine and stores every option.
     * The think file returns the same check, the same effort, and the same cap.
     * A second arm leaves the pool engine in place.
     */
    @Test
    void aPoolThinkFlagSurvivesWhenTheEngineIsArmed() {
        GraphModelSeat seat = new GraphModelSeat();
        seat.arm("pool");
        seat.keepPool(true);
        seat.keepOllama(true, "medium");
        seat.keepLlama(true, 0.4d, true, 512);
        seat.keepGrok("grok-4.7", "low", true, false, true, 0.5d, 1000, true);
        seat.arm("grok");
        assertEquals("pool", seat.engine());
        Object node = seat.yamlValue();
        Object loaded = new Yaml().load(new Yaml().dump(node));
        GraphModelSeat again = GraphModelSeat.parse(loaded);
        assertTrue(again.kept());
        assertEquals("pool", again.engine());
        assertTrue(again.poolOn());
        assertTrue(again.ollamaOn());
        assertEquals("medium", again.ollamaLevel());
        assertTrue(again.llamaTemperaturePresent());
        assertEquals(0.4d, again.llamaTemperature(), 0.0001d);
        assertTrue(again.llamaMaxPresent());
        assertEquals(512, again.llamaMaxTokens());
        assertEquals("low", again.effort());
        assertTrue(again.sendEffort());
        assertFalse(again.stream());
        assertTrue(again.burner());
        assertEquals(0.5d, again.temperature(), 0.0001d);
        assertEquals(1000, again.maxTokens());
        assertTrue(again.grokOn());
        // @aa-sdd L40 aetheris-plan-f-340.001.md FINESSE:f-340
        GrokCallOptions poolCall = again.callOptions(true);
        assertEquals("low", poolCall.reasoningEffort);
        assertFalse(poolCall.thinkStream);
    }

    /**
     * The method copies a legacy graph-cell check onto a pool seat.
     * The file returns the pool check and the Grok check.
     * The engine stays pool.
     */
    @Test
    void aLegacyThinkFlagBecomesAKeptSeat() {
        GraphModelSeat seat = new GraphModelSeat();
        seat.arm("pool");
        seat.absorbThink(true, false, "", true);
        Object loaded = new Yaml().load(new Yaml().dump(seat.yamlValue()));
        GraphModelSeat again = GraphModelSeat.parse(loaded);
        assertTrue(again.kept());
        assertEquals("pool", again.engine());
        assertTrue(again.poolOn());
        assertFalse(again.ollamaOn());
        assertEquals("", again.ollamaLevel());
        assertTrue(again.grokOn());
    }

    /**
     * The method stores Fast on a word seat without keeping the other options.
     * A kept seat gains the flag and keeps the pool check.
     * A legacy word that never stored the flag stays a word and reads Fast.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-344.001.md FINESSE:f-344
    @Test
    void aFastFlagStaysOffTheKeptOptions() {
        GraphModelSeat word = GraphModelSeat.parse("grok/grok-4.7");
        assertTrue(word.fast());
        assertFalse(word.fastHeld());
        assertEquals("grok/grok-4.7", word.yamlValue());
        word.keepFast(true);
        assertFalse(word.kept());
        Object node = word.yamlValue();
        assertTrue(node instanceof Map);
        Object loaded = new Yaml().load(new Yaml().dump(node));
        GraphModelSeat again = GraphModelSeat.parse(loaded);
        assertFalse(again.kept());
        assertEquals("grok/grok-4.7", again.engine());
        assertTrue(again.fast());
        assertTrue(again.fastHeld());
        assertNull(again.callOptions(true));
        GraphModelSeat kept = new GraphModelSeat();
        kept.engine("pool");
        kept.keepPool(true);
        kept.keepFast(false);
        Object keptNode = kept.yamlValue();
        GraphModelSeat back = GraphModelSeat.parse(new Yaml().load(new Yaml().dump(keptNode)));
        assertTrue(back.kept());
        assertTrue(back.poolOn());
        assertFalse(back.fast());
        assertTrue(back.fastHeld());
        // @aa-sdd L40 aetheris-plan-f-340.001.md FINESSE:f-340
        GrokCallOptions poolCall = back.callOptions(true);
        assertEquals("high", poolCall.reasoningEffort);
        assertFalse(poolCall.thinkStream);
    }

    /**
     * An absent Fast flag reads on.
     * A null Fast flag reads on and is not stored.
     * A stored false stays off.
     * The default is not written until the operator stores it.
     */
    // @aa-sdd L40 aetheris-plan-f-344.001.md FINESSE:f-344
    @Test
    void aNullFastFlagReadsOn() {
        GraphModelSeat word = GraphModelSeat.parse("grok/grok-4.7");
        assertTrue(word.fast());
        assertFalse(word.fastHeld());
        assertEquals("grok/grok-4.7", word.yamlValue());
        GraphModelSeat nulled = GraphModelSeat.parse(new Yaml().load("engine: grok/grok-4.7\ngraph_fast:\n"));
        assertTrue(nulled.fast());
        assertFalse(nulled.fastHeld());
        assertEquals("grok/grok-4.7", nulled.yamlValue());
        GraphModelSeat kept = poolSeat();
        assertTrue(kept.fast());
        assertFalse(kept.fastHeld());
        assertFalse(new Yaml().dump(kept.yamlValue()).contains("graph_fast"));
        kept.keepFast(false);
        GraphModelSeat back = GraphModelSeat.parse(new Yaml().load(new Yaml().dump(kept.yamlValue())));
        assertFalse(back.fast());
        assertTrue(back.fastHeld());
        assertTrue(back.poolOn());
    }

    /**
     * The last palette index stays with that user.
     * A null index is unstored.
     * Another user keeps a separate index.
     */
    @Test
    void thePaletteIndexStaysWithTheUser() {
        GraphModelSeat ada = GraphModelSeat.parse("grok/grok-4.7");
        assertEquals(-1, ada.paletteAt());
        assertFalse(ada.paletteHeld());
        assertEquals("grok/grok-4.7", ada.yamlValue());
        GraphModelSeat nulled = GraphModelSeat.parse(new Yaml().load(
                "engine: grok/grok-4.7\ngraph_palette:\n"));
        assertEquals(-1, nulled.paletteAt());
        assertFalse(nulled.paletteHeld());
        ada.keepPalette(7);
        Object node = ada.yamlValue();
        assertTrue(node instanceof Map);
        GraphModelSeat again = GraphModelSeat.parse(new Yaml().load(new Yaml().dump(node)));
        assertEquals(7, again.paletteAt());
        assertTrue(again.paletteHeld());
        assertEquals("grok/grok-4.7", again.engine());
        assertFalse(again.kept());
        GraphModelSeat bob = GraphModelSeat.parse("pool");
        assertEquals(-1, bob.paletteAt());
        bob.keepPalette(-1);
        assertFalse(bob.paletteHeld());
        bob.keepPalette(100);
        assertFalse(bob.paletteHeld());
    }

    /**
     * The method stores one user's divider share.
     * Another user's seat stays a word.
     * A missing share stays unset.
     * A share outside 0 through 1000 stays unset.
     */
    // @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
    @Test
    void aDividerShareStaysWithThatUser() {
        GraphModelSeat alice = GraphModelSeat.parse("pool");
        assertFalse(alice.dividerHeld());
        assertEquals(-1, alice.divider());
        alice.keepDivider(400);
        assertFalse(alice.kept());
        assertEquals(400, alice.divider());
        Object node = alice.yamlValue();
        assertTrue(node instanceof Map);
        Object loaded = new Yaml().load(new Yaml().dump(node));
        GraphModelSeat again = GraphModelSeat.parse(loaded);
        assertEquals("pool", again.engine());
        assertFalse(again.kept());
        assertTrue(again.dividerHeld());
        assertEquals(400, again.divider());
        GraphModelSeat joe = GraphModelSeat.parse("pool");
        assertFalse(joe.dividerHeld());
        assertEquals("pool", joe.yamlValue());
        GraphModelSeat blank = GraphModelSeat.parse(new Yaml().load("engine: pool\ngraph_divider:\n"));
        assertFalse(blank.dividerHeld());
        assertEquals(-1, blank.divider());
        GraphModelSeat wide = GraphModelSeat.parse(new Yaml().load("engine: pool\ngraph_divider: 1500\n"));
        assertFalse(wide.dividerHeld());
        GraphModelSeat kept = poolSeat();
        kept.keepDivider(250);
        GraphModelSeat back = GraphModelSeat.parse(new Yaml().load(new Yaml().dump(kept.yamlValue())));
        assertTrue(back.kept());
        assertTrue(back.poolOn());
        assertEquals(250, back.divider());
        kept.keepDivider(1400);
        assertEquals(1000, kept.divider());
        kept.keepDivider(-3);
        assertEquals(0, kept.divider());
    }

    /**
     * The method checks a Grok cap stays off the llama options.
     * A stored llama temperature and cap are the llama options.
     * A llama engine has an empty Grok id.
     * A grok engine keeps the slash tail.
     */
    // @aa-sdd L40 aetheris-plan-f-383.001.md FINESSE:f-383
    @Test
    void aLlamaSeatKeepsTheLlamaCapOffTheGrokNumbers() {
        GraphModelSeat seat = new GraphModelSeat();
        seat.engine("llama-openapi/Falcon3-3B");
        seat.keepGrok("Falcon3-3B", "high", true, false, false, 1.0d, 128000, true);
        assertNull(seat.llamaOptions());
        assertEquals("", AetherisStage2.grokId("llama-openapi/Falcon3-3B"));
        assertEquals("grok-4.7", AetherisStage2.grokId("grok/grok-4.7"));
        assertEquals("", AetherisStage2.grokId("grok"));
        seat.keepLlama(true, 0.4d, true, 512);
        LlamaCppCallOptions options = seat.llamaOptions();
        assertEquals(0.4d, options.temperature.doubleValue(), 0.0001d);
        assertEquals(512, options.maxTokens.intValue());
    }

    private static GraphModelSeat poolSeat() {
        GraphModelSeat seat = new GraphModelSeat();
        seat.engine("pool");
        seat.keepPool(true);
        return seat;
    }
}

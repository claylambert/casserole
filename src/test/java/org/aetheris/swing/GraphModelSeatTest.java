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
 * The class checks {@link GraphModelSeat} parse, keep, and yaml round trips for engine words and stored options.
 * The seat proof stays off the home directory.
 * The test does not open a socket.
 *
 * @author clayl (2026-11-26)
 */
class GraphModelSeatTest {

    /**
     * The method reads a stored engine word.
     * The method calls {@link GraphModelSeat#parse} with {@code grok/grok-4.7}.
     * The engine is {@code grok/grok-4.7}.
     * The options are not kept.
     * {@link GraphModelSeat#callOptions} with thinking on returns null.
     * The DSL call options stay absent.
     * {@link GraphModelSeat#yamlValue} is the same engine word.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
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
     * The method keeps Grok, Ollama, pool, and llama options on an engine word {@code grok/grok-4.7}.
     * The method dumps that seat to yaml and parses the loaded node.
     * The loaded seat is kept and the engine word is unchanged.
     * Effort is {@code low}, send-effort is on, the stored stream is off, burner is on, temperature is {@code 0.25}, and the cap is {@code 2222}.
     * Grok, Ollama, and pool stay on. The Ollama level is {@code medium}.
     * Llama temperature {@code 0.4} and cap {@code 512} are present.
     * The call uses the stored effort, the cap, and the temperature.
     * Thinking off leaves the think stream off.
     * Thinking on forces the stream on.
     * A pool seat's thinking call uses effort {@code high}.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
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
     * The map holds {@code engine} equal to {@code pool} and no option keys.
     * The method calls {@link GraphModelSeat#parse} on that map.
     * The engine is {@code pool}.
     * The options stay unkept.
     * {@link GraphModelSeat#yamlValue} is the word {@code pool}.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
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
     * The method calls {@link GraphModelSeat#keepPool} with true on a new seat and does not arm an engine.
     * The seat is kept and the engine word is empty.
     * A kept seat with an empty engine is omitted.
     * {@link GraphModelSeat#yamlValue} returns null.
     * That omission is why a Thinking check failed to return.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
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
     * The method arms {@code pool}, keeps pool, Ollama, llama, and Grok options, then arms {@code grok}.
     * A second arm leaves the pool engine in place.
     * The method dumps the seat and parses it back.
     * The think file returns the same check, the same effort, and the same cap.
     * The loaded seat is kept, the engine is {@code pool}, and pool and Ollama stay on with level {@code medium}.
     * Llama temperature {@code 0.4} and cap {@code 512} stay present.
     * Effort is {@code low}, send-effort is on, the stored stream is off, burner is on, temperature is {@code 0.5}, the cap is {@code 1000}, and Grok stays on.
     * A thinking call keeps effort {@code low} and leaves the think stream off.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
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
        GrokCallOptions poolCall = again.callOptions(true);
        assertEquals("low", poolCall.reasoningEffort);
        assertFalse(poolCall.thinkStream);
    }

    /**
     * The method copies a legacy graph-cell check onto a pool seat.
     * The method arms {@code pool} and calls {@link GraphModelSeat#absorbThink} with pool on, Ollama off, an empty Ollama level, and Grok on.
     * The method dumps the seat and parses it back.
     * The file returns the pool check and the Grok check.
     * The loaded seat is kept.
     * The engine stays pool.
     * Ollama stays off and the Ollama level stays empty.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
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
     * The method parses {@code grok/grok-4.7}, which reads Fast and does not hold the flag, and whose yaml value stays that word.
     * The method then calls {@link GraphModelSeat#keepFast} with true, dumps the node, and parses it back.
     * The loaded seat is not a kept-options seat. The engine stays {@code grok/grok-4.7}. Fast is on and held. Call options stay absent.
     * A kept seat gains the flag and keeps the pool check.
     * That seat is armed as {@code pool}, keeps pool on, and stores Fast off. The round trip stays kept, pool stays on, Fast is off, and Fast is held.
     * A legacy word that never stored the flag stays a word and reads Fast.
     * A thinking call on the kept pool seat uses effort {@code high} and leaves the think stream off.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
     */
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
        GrokCallOptions poolCall = back.callOptions(true);
        assertEquals("high", poolCall.reasoningEffort);
        assertFalse(poolCall.thinkStream);
    }

    /**
     * The method builds a word seat, a yaml seat whose {@code graph_fast} value is null, and a kept pool seat.
     * An absent Fast flag reads on.
     * A null Fast flag reads on and is not stored.
     * Both of those seats leave Fast unheld, and the null seat's yaml value is the engine word.
     * The kept pool seat reads Fast, does not hold it, and the dump does not contain {@code graph_fast}.
     * The method then stores Fast false and parses the dump.
     * A stored false stays off.
     * The default is not written until the operator stores it.
     * The loaded seat holds Fast, leaves it off, and keeps the pool check.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
     */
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
     * The method parses Ada's word {@code grok/grok-4.7} and Bob's word {@code pool}.
     * The last palette index stays with that user.
     * Ada starts at index {@code -1} with the index unheld, and the yaml value stays the engine word.
     * A null index is unstored.
     * A yaml {@code graph_palette} with no value stays at {@code -1} and unheld.
     * The method stores index {@code 7}, dumps the map, and parses it back.
     * The loaded index is {@code 7}, the index is held, the engine stays {@code grok/grok-4.7}, and the seat is not a kept-options seat.
     * Another user keeps a separate index.
     * Bob starts at {@code -1}. Storing {@code -1} or {@code 100} leaves Bob's index unheld.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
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
     * Alice starts from the word {@code pool}, with the share unheld and the divider at {@code -1}.
     * The method stores {@code 400}. The seat is not a kept-options seat. The divider is {@code 400}. The yaml node is a map.
     * The loaded seat keeps engine {@code pool}, stays unkept, holds the share, and reads {@code 400}.
     * Another user's seat stays a word.
     * Joe's fresh {@code pool} seat is unheld and its yaml value is the word {@code pool}.
     * A missing share stays unset.
     * A blank {@code graph_divider} stays unheld at {@code -1}.
     * A share outside 0 through 1000 stays unset.
     * A stored {@code 1500} stays unheld.
     * A kept pool seat that stores {@code 250} stays kept, stays pool-on, and reads {@code 250}.
     * Storing {@code 1400} clamps the divider to {@code 1000}.
     * Storing {@code -3} clamps the divider to {@code 0}.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
     */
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
     * The method seats engine {@code llama-openapi/Falcon3-3B} and keeps Grok options that name that model, effort {@code high}, and cap {@code 128000}.
     * {@link GraphModelSeat#llamaOptions} stays null.
     * A llama engine has an empty Grok id.
     * {@link AetherisStage2#grokId} of {@code llama-openapi/Falcon3-3B} is empty.
     * A grok engine keeps the slash tail.
     * {@code grok/grok-4.7} yields {@code grok-4.7}. A bare {@code grok} yields an empty id.
     * The method then keeps llama temperature {@code 0.4} and cap {@code 512}.
     * A stored llama temperature and cap are the llama options.
     * The method does not open a socket and does not read the home directory.
     *
     * @return The method returns nothing.
     */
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

    /**
     * The method builds a seat whose engine is {@code pool} and whose pool check is on.
     * The method does not store Fast, a divider, or a palette index.
     * The method does not open a socket.
     *
     * @return The method returns that kept pool seat.
     */
    private static GraphModelSeat poolSeat() {
        GraphModelSeat seat = new GraphModelSeat();
        seat.engine("pool");
        seat.keepPool(true);
        return seat;
    }
}
/*****************************************************************************************
 * End of Class: GraphModelSeatTest.java 122026
 ****************************************************************************************/

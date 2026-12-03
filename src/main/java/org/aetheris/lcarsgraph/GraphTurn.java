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

package org.aetheris.lcarsgraph;

/**
 * One turn is the card the vault already stores and the words that turn holds.
 * The label is the protocol name. The card is the vault id.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1477 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphTurn { // @aa-sdd PK-1485 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md

    private final String card;
    private final String label;
    private final String words;
    private final boolean carried;

    /**
     * The constructor keeps the card, the protocol label, and the words.
     * The turn is not marked carried.
     *
     * @param card The card is the vault id.
     * @param label The label is the protocol name, such as turn-1.
     * @param words The words are the turn text on one line.
     */
    public GraphTurn(String card, String label, String words) {
        this(card, label, words, false);
    }

    /**
     * The constructor keeps the card, the protocol label, the words, and the carried mark.
     * A carried turn still sits in the context window.
     * The desk sets that mark. The model does not.
     *
     * @param card The card is the vault id.
     * @param label The label is the protocol name, such as turn-1.
     * @param words The words are the turn text on one line.
     * @param carried The mark is true when this turn still sits in the context window.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    public GraphTurn(String card, String label, String words, boolean carried) {
        this.card = card == null ? "" : card;
        this.label = label == null ? "" : label;
        this.words = words == null ? "" : words;
        this.carried = carried;
    }

    /**
     * The method returns the vault id.
     *
     * @return The card.
     */
    public String card() {
        return card;
    }

    /**
     * The method returns the protocol name.
     *
     * @return The label.
     */
    public String label() {
        return label;
    }

    /**
     * The method returns the turn text.
     *
     * @return The words.
     */
    public String words() {
        return words;
    }

    /**
     * The method reports whether this turn still sits in the context window.
     * A true mark puts the words on an opening-turn ask.
     * A false mark leaves the words off that ask.
     *
     * @return The return value is true when the desk marked this turn carried.
     */
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    public boolean carried() {
        return carried;
    }
}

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
     * It calls the four-argument constructor with the carried mark off.
     * A null card, label, or words is stored as an empty string by that constructor.
     * The turn is not marked carried. The vault is not read.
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
     * A null card, a null label, or null words is stored as an empty string.
     * Any other string is stored as given, and it is not trimmed.
     * The carried mark is stored as passed. A carried turn still sits in the context window.
     * The desk sets that mark. The model does not. The vault is not read.
     *
     * @param card The card is the vault id. A null card is stored empty.
     * @param label The label is the protocol name, such as turn-1. A null label is stored empty.
     * @param words The words are the turn text on one line. Null words are stored empty.
     * @param carried The mark is true when this turn still sits in the context window.
     */
    public GraphTurn(String card, String label, String words, boolean carried) {
        this.card = card == null ? "" : card;
        this.label = label == null ? "" : label;
        this.words = words == null ? "" : words;
        this.carried = carried;
    }

    /**
     * The method returns the vault id stored on this turn.
     * The field is read and nothing on the turn is written.
     * The vault is not read again.
     *
     * @return The return value is that card. It may be empty.
     */
    public String card() {
        return card;
    }

    /**
     * The method returns the protocol name stored on this turn.
     * The field is read and nothing on the turn is written.
     *
     * @return The return value is that label. It may be empty.
     */
    public String label() {
        return label;
    }

    /**
     * The method returns the turn text stored on this turn.
     * The field is read and nothing on the turn is written.
     * The text is not split and it is not trimmed.
     *
     * @return The return value is those words. They may be empty.
     */
    public String words() {
        return words;
    }

    /**
     * The method reports whether this turn still sits in the context window.
     * It returns the stored mark and does not change it.
     * A true mark puts the words on an opening-turn ask.
     * A false mark leaves the words off that ask.
     * The vault is not read.
     *
     * @return The return value is true when the desk marked this turn carried.
     */
    public boolean carried() {
        return carried;
    }
}
/*****************************************************************************************
 * End of Class: GraphTurn.java 122026
 ****************************************************************************************/

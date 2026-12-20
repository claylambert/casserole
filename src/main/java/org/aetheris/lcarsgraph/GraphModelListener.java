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
 * The listener hears one graph mark change for one card.
 * The notice names that card and the mark, excluded or included.
 * The listener declaration does not read the model and does not change the mark.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1476 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public interface GraphModelListener {

    /**
     * The method is the one notice for one card whose graph mark changed.
     * The card and the mark are received and this declaration does not read them further.
     * The model is not edited here and the mark is not changed here.
     *
     * @param card The card is the vault id the evidence already stores.
     * @param mark The mark is the word excluded or the word included.
     */
    void notice(String card, String mark);
}
/*****************************************************************************************
 * End of Class: GraphModelListener.java 122026
 ****************************************************************************************/

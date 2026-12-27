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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * An exclude speaks once for each card that changes, and a second exclude speaks nothing.
 * A shared card is spoken by the first exclude and not again while another intent still names it.
 * Include releases a card only when no excluded intent still names it.
 * A carry speaks each card once and leaves the evidence empty.
 * A missing listener still stores the exclude. A later listener replaces the earlier one.
 * The proof runs in memory and does not open a window.
 *
 * @author clayl (2026-11-24)
 */
class GraphNoticeTest {

    /**
     * Shelter cites card-a twice and card-b once.
     * A listener is seated, then shelter is excluded.
     * The listener hears card-a and card-b, each marked excluded, and card-a is not repeated.
     * Shelter stays excluded.
     */
    @Test
    void n1AnExcludeSpeaksOnceForEachChangedCard() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.evidence("shelter", "card-a", "house");
        model.evidence("shelter", "card-b", "lane");
        model.evidence("shelter", "card-a", "house");
        Heard heard = new Heard();
        model.hear(heard);

        model.exclude("shelter");

        assertEquals(List.of("card-a", "card-b"), heard.cards);
        assertEquals(List.of("excluded", "excluded"), heard.marks);
        assertTrue(model.excluded("shelter"));
    }

    /**
     * Shelter takes the meat word house. Hearth cites that word on the card named cited.
     * Excluding shelter speaks cited as excluded.
     * Hearth stays included.
     */
    @Test
    void n1AMeatWordCitesACard() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.takeWords("shelter", "house");
        model.addIntent("hearth");
        model.evidence("hearth", "cited", "house");
        Heard heard = new Heard();
        model.hear(heard);

        model.exclude("shelter");

        assertEquals(List.of("cited"), heard.cards);
        assertEquals(List.of("excluded"), heard.marks);
        assertFalse(model.excluded("hearth"));
    }

    /**
     * Shelter and hearth share one card and each has a card of its own.
     * Excluding shelter speaks the shared card and only-shelter. Hearth stays included.
     * Excluding hearth then speaks only-hearth as excluded and does not speak the shared card again.
     */
    @Test
    void n2ASharedCardSeatsOnceAndTheOtherIntentStaysLit() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.addIntent("hearth");
        model.evidence("shelter", "shared", "house");
        model.evidence("shelter", "only-shelter", "lane");
        model.evidence("hearth", "shared", "fire");
        model.evidence("hearth", "only-hearth", "fire");
        Heard heard = new Heard();
        model.hear(heard);

        model.exclude("shelter");

        assertEquals(List.of("shared", "only-shelter"), heard.cards);
        assertFalse(model.excluded("hearth"));

        model.exclude("hearth");

        assertEquals(List.of("shared", "only-shelter", "only-hearth"), heard.cards);
        assertEquals("excluded", heard.marks.get(2));
    }

    /**
     * Shelter cites card-a and is excluded once.
     * A second exclude adds no card.
     * Shelter stays excluded.
     */
    @Test
    void n3ASecondExcludeSendsNothing() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.evidence("shelter", "card-a", "house");
        Heard heard = new Heard();
        model.hear(heard);
        model.exclude("shelter");

        model.exclude("shelter");

        assertEquals(1, heard.cards.size());
        assertTrue(model.excluded("shelter"));
    }

    /**
     * Shelter and hearth share one card and each has a card of its own. Both are excluded.
     * Including shelter speaks only-shelter as included. Hearth stays excluded.
     * Including hearth then speaks the shared card and only-hearth as included.
     * Hearth is no longer excluded.
     */
    @Test
    void n4IncludeReleasesOnlyTheCardsNoOtherExcludedIntentNames() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.addIntent("hearth");
        model.evidence("shelter", "shared", "house");
        model.evidence("shelter", "only-shelter", "lane");
        model.evidence("hearth", "shared", "fire");
        model.evidence("hearth", "only-hearth", "fire");
        Heard heard = new Heard();
        model.hear(heard);
        model.exclude("shelter");
        model.exclude("hearth");
        int before = heard.cards.size();

        model.include("shelter");

        assertEquals(before + 1, heard.cards.size());
        assertEquals("only-shelter", heard.cards.get(heard.cards.size() - 1));
        assertEquals("included", heard.marks.get(heard.marks.size() - 1));
        assertFalse(model.excluded("shelter"));
        assertTrue(model.excluded("hearth"));

        model.include("hearth");

        assertEquals(List.of("shared", "only-hearth"), heard.cards.subList(before + 1, heard.cards.size()));
        assertEquals(List.of("included", "included"), heard.marks.subList(before + 1, heard.marks.size()));
        assertFalse(model.excluded("hearth"));
    }

    /**
     * Shelter cites card-a. No listener is seated.
     * Exclude still marks shelter excluded.
     */
    @Test
    void n5AMissingListenerLeavesTheMark() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.evidence("shelter", "card-a", "house");

        model.exclude("shelter");

        assertTrue(model.excluded("shelter"));
    }

    /**
     * A light carry speaks each card. The same card is spoken once.
     * Evidence stays empty.
     */
    @Test
    void aCarrySpeaksEachCard() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.carry("shelter", "card-a");
        model.carry("shelter", "card-b");
        model.carry("shelter", "card-a");
        Heard heard = new Heard();
        model.hear(heard);

        model.exclude("shelter");

        assertEquals(List.of("card-a", "card-b"), heard.cards);
        assertEquals(List.of("excluded", "excluded"), heard.marks);
        assertTrue(model.heldEvidence().isEmpty());
        assertEquals(2, model.heldCarries().size());
    }

    /**
     * The first listener is replaced by a second listener before the exclude.
     * The exclude speaks card-a only to the second listener.
     * Include speaks to that same listener. A null listener is then seated.
     * A second exclude still marks shelter excluded and adds nothing for the second listener.
     * That listener holds excluded and included.
     */
    @Test
    void n6ALaterHearReplacesTheListener() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.evidence("shelter", "card-a", "house");
        Heard first = new Heard();
        Heard second = new Heard();
        model.hear(first);
        model.hear(second);

        model.exclude("shelter");

        assertEquals(0, first.cards.size());
        assertEquals(List.of("card-a"), second.cards);
        model.include("shelter");
        model.hear(null);
        model.exclude("shelter");
        assertTrue(model.excluded("shelter"));
        assertEquals(List.of("card-a", "card-a"), second.cards);
        assertEquals(List.of("excluded", "included"), second.marks);
    }

    /**
     * Shelter cites card-a. Hearth cites card-a and card-b. Nest cites card-b.
     * Excluding shelter speaks card-a. The layer excludes hearth and leaves nest.
     * A disabled lane that also cites card-a stays included.
     */
    @Test
    void n8OneLayerExcludesTheIntentsOnThoseTurns() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.addIntent("hearth");
        model.addIntent("nest");
        model.addIntent("lane");
        model.evidence("shelter", "card-a", "house");
        model.evidence("hearth", "card-a", "fire");
        model.evidence("hearth", "card-b", "fire");
        model.evidence("nest", "card-b", "twig");
        model.evidence("lane", "card-a", "path");
        model.seatDisabled("lane", true);
        Heard heard = new Heard();
        model.hear(heard);

        model.exclude("shelter");
        model.excludeLayer("shelter");

        assertEquals(List.of("card-a"), heard.cards);
        assertTrue(model.excluded("shelter"));
        assertTrue(model.excluded("hearth"));
        assertFalse(model.excluded("nest"));
        assertFalse(model.excluded("lane"));
    }

    /**
     * Shelter and hearth cite card-a. Nest cites card-b. Lane cites card-a and is disabled.
     * The card excludes shelter and hearth. Nest and lane stay included. The call speaks nothing.
     */
    @Test
    void n9ACardExcludesTheEnabledIntentsThatCiteIt() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.addIntent("hearth");
        model.addIntent("nest");
        model.addIntent("lane");
        model.evidence("shelter", "card-a", "house");
        model.evidence("hearth", "card-a", "fire");
        model.evidence("nest", "card-b", "twig");
        model.evidence("lane", "card-a", "path");
        model.seatDisabled("lane", true);
        Heard heard = new Heard();
        model.hear(heard);

        assertTrue(model.excludeForCard("card-a"));

        assertTrue(heard.cards.isEmpty());
        assertTrue(model.excluded("shelter"));
        assertTrue(model.excluded("hearth"));
        assertFalse(model.excluded("nest"));
        assertFalse(model.excluded("lane"));
    }

    private static final class Heard implements GraphModelListener {
        private final List<String> cards = new ArrayList<>();
        private final List<String> marks = new ArrayList<>();

        /**
         * The method appends the card and the mark.
         * It does not change the model.
         *
         * @param card The card named by the notice.
         * @param mark The mark named by the notice.
         */
        @Override
        public void notice(String card, String mark) {
            cards.add(card);
            marks.add(mark);
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphNoticeTest.java 122026
 ****************************************************************************************/

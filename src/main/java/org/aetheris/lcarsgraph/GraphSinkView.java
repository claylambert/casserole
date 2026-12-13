/*
 * Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
 * All rights reserved.
 *
 * Author: Clay Lambert
 * Licensed under the MIT License.
 * If you use or modify this source, you must include this copyright notice
 * and the MIT License permission notice in all copies or substantial portions
 * of the software, including modifications.
 */

package org.aetheris.lcarsgraph;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.casserole.mood.MoodDesk;
import org.roux.RouxEngine;
import org.roux.model.Role;
import org.roux.token.HeuristicTokenCounter;

/**
 * The view names the intents that fit the selected cell's model window.
 * The walk is the slot walk. A missing head still measures the window.
 * A window of zero keeps every intent. The view does not post.
 *
 * @author clayl (2026-12-12)
 */
// @aa-sdd L40 aetheris-plan-f-428.001.md FINESSE:f-428
public final class GraphSinkView {

    /**
     * One canvas card the view can measure.
     * The card is the vault id. The user text and the reply are the two halves.
     * The head flag is the packed-prefix lock on that card.
     */
    public static final class Seat {

        private final String card;
        private final String user;
        private final String reply;
        private final boolean head;

        /**
         * The constructor stores one card.
         *
         * @param card The card is the vault id.
         * @param user The user text is that half. Null is empty.
         * @param reply The reply is that half. Null is empty.
         * @param head The head flag is the packed-prefix lock.
         */
        public Seat(String card, String user, String reply, boolean head) {
            this.card = card == null ? "" : card;
            this.user = user == null ? "" : user;
            this.reply = reply == null ? "" : reply;
            this.head = head;
        }
    }

    private static final class Half {

        private final String card;
        private final String text;
        private final byte role;
        private final boolean head;
        private final boolean stay;

        private Half(String card, String text, byte role, boolean head, boolean stay) {
            this.card = card;
            this.text = text;
            this.role = role;
            this.head = head;
            this.stay = stay;
        }
    }

    private GraphSinkView() {
    }

    /**
     * The method returns the intent ids and the meat words the window keeps.
     * A null model returns an empty list.
     * A window of zero or less keeps every intent and every meat word.
     * An empty seat list keeps every intent and every meat word.
     * A refused cut keeps every intent and every meat word.
     * Any other cut keeps an intent that cites a kept card.
     * An intent that cites no card stays.
     * A kept intent adds its meat words.
     *
     * @param model The model is the graph. The value may be null.
     * @param window The window is the selected cell's model window.
     * @param seats The seats are the canvas cards, oldest first.
     * @return The ids the inspector lists and the picture leaves clear.
     */
    // @aa-sdd L40 aetheris-plan-f-428.001.md FINESSE:f-428
    public static List<String> ids(GraphModel model, int window, List<Seat> seats) {
        List<String> out = new ArrayList<String>();
        if (model == null) {
            return out;
        }
        Set<String> kept = kept(window, seats);
        List<String> intents = model.intentIds();
        for (int i = 0; i < intents.size(); i++) {
            String intent = intents.get(i);
            if (!keeps(model, intent, kept)) {
                continue;
            }
            add(out, intent);
            List<String> words = model.meatWords(intent);
            for (int w = 0; w < words.size(); w++) {
                add(out, words.get(w));
            }
        }
        return out;
    }

    /**
     * The method returns the cards the slot walk keeps.
     * A null return keeps every card.
     * A window of zero or less returns null.
     * A null or empty seat list returns null.
     * A refused cut returns null.
     * An empty cut returns an empty set.
     *
     * @param window The window is the token allowance.
     * @param seats The seats are the canvas cards, oldest first.
     * @return The kept card ids, or null when every card stays.
     */
    static Set<String> kept(int window, List<Seat> seats) {
        if (window <= 0 || seats == null || seats.isEmpty()) {
            return null;
        }
        ArrayList<Half> halves = halves(seats);
        if (halves.isEmpty()) {
            return null;
        }
        int count = halves.size();
        long[] seqs = new long[count];
        byte[] roles = new byte[count];
        int[] tokens = new int[count];
        boolean[] heads = new boolean[count];
        boolean[] stays = new boolean[count];
        boolean[] lives = new boolean[count];
        HeuristicTokenCounter counter = new HeuristicTokenCounter();
        int liveAt = -1;
        for (int i = 0; i < count; i++) {
            Half half = halves.get(i);
            seqs[i] = i + 1L;
            roles[i] = half.role;
            tokens[i] = counter.count(half.text);
            heads[i] = half.head;
            stays[i] = half.stay;
            if (half.role != Role.USER) {
                continue;
            }
            boolean assistantAfter = false;
            for (int j = i + 1; j < count; j++) {
                if (halves.get(j).role == Role.ASSISTANT) {
                    assistantAfter = true;
                    break;
                }
            }
            if (!assistantAfter) {
                liveAt = i;
            }
        }
        if (liveAt >= 0) {
            lives[liveAt] = true;
            seqs[liveAt] = 0L;
        }
        RouxEngine.SinkCut cut = RouxEngine.selectSlot(window, seqs, roles, tokens, heads, stays, lives);
        if (cut == null || cut.ordinals == null) {
            return null;
        }
        LinkedHashSet<String> cards = new LinkedHashSet<String>();
        for (int i = 0; i < cut.ordinals.length; i++) {
            int at = cut.ordinals[i];
            if (at < 0 || at >= count) {
                continue;
            }
            String card = halves.get(at).card;
            if (card.length() > 0) {
                cards.add(card);
            }
        }
        return cards;
    }

    private static boolean keeps(GraphModel model, String intent, Set<String> kept) {
        if (kept == null) {
            return true;
        }
        List<String> cards = model.referencedCards(intent);
        if (cards.isEmpty()) {
            return true;
        }
        for (int i = 0; i < cards.size(); i++) {
            if (kept.contains(cards.get(i))) {
                return true;
            }
        }
        return false;
    }

    private static ArrayList<Half> halves(List<Seat> seats) {
        ArrayList<Half> halves = new ArrayList<Half>();
        for (int i = 0; i < seats.size(); i++) {
            Seat seat = seats.get(i);
            if (seat == null) {
                continue;
            }
            if (seat.user.length() > 0) {
                boolean stay = MoodDesk.lineAtTurnHead(seat.user) != null;
                halves.add(new Half(seat.card, seat.user, Role.USER, seat.head, stay));
            }
            if (seat.reply.length() > 0) {
                halves.add(new Half(seat.card, seat.reply, Role.ASSISTANT, seat.head, false));
            }
        }
        return halves;
    }

    private static void add(List<String> ids, String id) {
        if (id == null || id.length() == 0 || ids.contains(id)) {
            return;
        }
        ids.add(id);
    }
}

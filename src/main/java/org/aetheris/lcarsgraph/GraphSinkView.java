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
public final class GraphSinkView {

    /**
     * One canvas card the view can measure.
     * The card is the vault id. The user text and the reply are the two halves.
     * The head flag is the packed-prefix lock on that card.
     * The seat does not measure the window and does not edit the model.
     */
    public static final class Seat {

        private final String card;
        private final String user;
        private final String reply;
        private final boolean head;

        /**
         * The constructor stores one card.
         * A null card, a null user text, or a null reply is stored as an empty string.
         * Any other string is stored as given. The head flag is stored as passed.
         * The window is not measured and the model is not read.
         *
         * @param card The card is the vault id. A null card is stored empty.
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

    /**
     * One half of a canvas card, either the user text or the reply.
     * The role, the head flag, and the stay flag travel with that text.
     * The half does not measure the window and does not edit the seat list.
     */
    private static final class Half {

        private final String card;
        private final String text;
        private final byte role;
        private final boolean head;
        private final boolean stay;

        /**
         * The constructor stores one half of a card.
         * The card, the text, the role, the head flag, and the stay flag are kept as given.
         * The window is not measured.
         *
         * @param card The card is the vault id.
         * @param text The text is the user half or the reply half.
         * @param role The role is the user role or the assistant role.
         * @param head The head flag is the packed-prefix lock.
         * @param stay The stay flag is true when the user text is a line at the turn head.
         */
        private Half(String card, String text, byte role, boolean head, boolean stay) {
            this.card = card;
            this.text = text;
            this.role = role;
            this.head = head;
            this.stay = stay;
        }
    }

    /**
     * The constructor blocks an instance.
     * The view methods are static. No card is measured and the model is not read.
     */
    private GraphSinkView() {
    }

    /**
     * The method returns the intent ids and the meat words the window keeps.
     * It starts an empty list. A null model returns that list.
     * The kept cards are read from the window and the seats, then each intent is tested.
     * A window of zero or less keeps every intent and every meat word.
     * An empty seat list keeps every intent and every meat word.
     * A refused cut keeps every intent and every meat word.
     * Any other cut keeps an intent that cites a kept card.
     * An intent that cites no card stays.
     * A kept intent is added, then each of its meat words is added.
     * A null id, an empty id, or an id already in the list is not added again.
     * The model is not edited and nothing is posted.
     *
     * @param model The model is the graph. The value may be null.
     * @param window The window is the selected cell's model window.
     * @param seats The seats are the canvas cards, oldest first.
     * @return The ids the inspector lists and the picture leaves clear.
     */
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
     * The seats are split into user and reply halves. No halves returns null.
     * Each half is numbered from 1, counted, and marked with its role, head flag, and stay flag.
     * A user half with no later assistant half is the live half. Its number becomes 0 and its live flag is set.
     * The slot cut is then asked for the ordinals that fit the window.
     * A refused cut returns null. A null ordinal array returns null.
     * Each ordinal inside the half list adds that half's card when the card is not empty.
     * An ordinal outside the list is skipped. An empty cut returns an empty set.
     * The seats are not edited and nothing is posted.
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

    /**
     * The method reports whether one intent stays in the view.
     * A null kept set returns true, so every intent stays.
     * An intent that cites no card returns true.
     * Any other intent stays when one cited card is in the kept set.
     * An intent whose cards all miss the set returns false.
     * The model is not edited.
     *
     * @param model The model supplies the cards the intent cites.
     * @param intent The intent is the id being tested.
     * @param kept The kept set is the card ids, or null when every card stays.
     * @return The return value is true when the intent stays.
     */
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

    /**
     * The method splits each seat into the halves that have text.
     * A null seat is skipped. An empty user half is skipped. An empty reply half is skipped.
     * A user half is stored first, with the seat's head flag.
     * Its stay flag is true when that user text is a line at the turn head.
     * A reply half is stored second, as the assistant role, with the same head flag and stay off.
     * The seat list is not edited.
     *
     * @param seats The seats are the canvas cards, oldest first.
     * @return The return value is those halves, in that order.
     */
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

    /**
     * The method appends one id when the list does not already hold it.
     * A null id returns. An empty id returns. An id already present returns.
     * Any other id is appended. The model is not read.
     *
     * @param ids The ids are the list being filled.
     * @param id The id is one intent or one meat word.
     */
    private static void add(List<String> ids, String id) {
        if (id == null || id.length() == 0 || ids.contains(id)) {
            return;
        }
        ids.add(id);
    }
}
/*****************************************************************************************
 * End of Class: GraphSinkView.java 122026
 ****************************************************************************************/

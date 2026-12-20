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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One conversation keeps one model.
 * A later update does not replace it.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1472 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphModel {

    private static final List<String> GLUE = List.of("and", "a", "the", "then");
    private static final List<String> MENTIONS = List.of("it", "that", "this");

    private final Object conversation;
    private final Map<String, Intent> intents = new LinkedHashMap<>();
    private final Map<String, Referent> referents = new LinkedHashMap<>();
    private final Map<String, String> wordIntent = new LinkedHashMap<>();
    private final Map<String, String> wordReferent = new LinkedHashMap<>();
    private final Map<String, List<String>> wordLinks = new LinkedHashMap<>();
    private final Map<String, String> bindings = new LinkedHashMap<>();
    private final List<Edge> edges = new ArrayList<>();
    private final List<Evidence> evidence = new ArrayList<>();
    private final List<String[]> carries = new ArrayList<>();
    private final List<String> quietWords = new ArrayList<>();
    private final LinkedHashSet<String> moodAims = new LinkedHashSet<>();
    private final LinkedHashSet<String> moodSpent = new LinkedHashSet<>();
    private boolean moodLive;
    private String moodLine = "";
    // A quiet Load armed the next live seat. The words wait for that turn.
    private boolean moodTurn;
    // The live words are not on the graph yet. The next turn births them.
    private boolean moodNew;
    private GraphModelListener listener;

    public GraphModel(Object conversation) {
        this.conversation = conversation;
    }

    public Object conversation() {
        return conversation;
    }

    public GraphModel model() {
        return this;
    }

    public void addIntent(String id) {
        if (id == null || intents.containsKey(id)) {
            return;
        }
        intents.put(id, new Intent(id));
    }

    public boolean hasIntent(String id) {
        return intents.containsKey(id);
    }

    public int intentCount() {
        return intents.size();
    }

    public List<String> intentIds() {
        return new ArrayList<>(intents.keySet());
    }

    /**
     * The method visits each intent in seat order.
     * A false result stops the walk.
     * The caller does not receive a copy of the key set.
     *
     * @param visit The visit reads one intent id. False stops the walk.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    void eachIntentUntil(java.util.function.Predicate<String> visit) {
        if (visit == null) {
            return;
        }
        for (String id : intents.keySet()) {
            if (!visit.test(id)) {
                return;
            }
        }
    }

    public void takeWords(String intentId, String phrase) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return;
        }
        readWords(intent, phrase, false);
    }

    public void update(String intentId, String phrase) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return;
        }
        readWords(intent, phrase, true);
    }

    public List<String> meatWords(String intentId) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return List.of();
        }
        return new ArrayList<>(intent.words);
    }

    public String binding(String mention) {
        if (mention == null) {
            return null;
        }
        return bindings.get(mention.toLowerCase(Locale.ROOT));
    }

    public boolean node(String name) {
        return intents.containsKey(name) || wordIntent.containsKey(name) || wordLinks.containsKey(name);
    }

    public void referent(String referentId, String intentId, String... surfaces) {
        if (referentId == null || !intents.containsKey(intentId) || surfaces == null) {
            return;
        }
        Referent referent = referents.get(referentId);
        if (referent == null) {
            referent = new Referent(referentId, intentId);
            referents.put(referentId, referent);
        }
        referent.intentId = intentId;
        Intent intent = intents.get(intentId);
        for (String surface : surfaces) {
            if (surface == null) {
                continue;
            }
            if (!referent.surfaces.contains(surface)) {
                referent.surfaces.add(surface);
            }
            wordReferent.put(surface, referentId);
            wordIntent.put(surface, intentId);
            if (!intent.words.contains(surface)) {
                intent.words.add(surface);
            }
        }
    }

    public String referentOf(String word) {
        return wordReferent.get(word);
    }

    public List<String> surfaces(String referentId) {
        Referent referent = referents.get(referentId);
        if (referent == null) {
            return List.of();
        }
        return new ArrayList<>(referent.surfaces);
    }

    /**
     * The method reports a meat word that shares its referent.
     * Two or more surfaces wear the referent glyph.
     *
     * @param word The word is one surface.
     * @return The return value is true when that referent keeps at least two surfaces.
     */
    // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
    public boolean sharedReferent(String word) {
        if (word == null) {
            return false;
        }
        String referentId = wordReferent.get(word);
        if (referentId == null) {
            return false;
        }
        Referent referent = referents.get(referentId);
        return referent != null && referent.surfaces.size() >= 2;
    }

    /**
     * The method names the other intents that share a referent with this intent.
     * One surface tethered here and one surface tethered there make the pair.
     *
     * @param intentId The intent is the focused aim.
     * @return The return value is those other intents, in referent order.
     */
    // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
    public List<String> referentMates(String intentId) {
        List<String> mates = new ArrayList<>();
        if (intentId == null || !intents.containsKey(intentId)) {
            return mates;
        }
        for (Referent referent : referents.values()) {
            if (referent.surfaces.size() < 2) {
                continue;
            }
            boolean here = false;
            List<String> others = new ArrayList<>();
            for (String surface : referent.surfaces) {
                String tether = wordIntent.get(surface);
                if (intentId.equals(tether)) {
                    here = true;
                } else if (tether != null && intents.containsKey(tether) && !others.contains(tether)) {
                    others.add(tether);
                }
            }
            if (!here) {
                continue;
            }
            for (String other : others) {
                if (!mates.contains(other)) {
                    mates.add(other);
                }
            }
        }
        return mates;
    }

    /**
     * The method reports a surface that rides into the focused picture.
     * The surface shares a referent with a word on the focused intent.
     * A word already on that intent stays with the meat list.
     *
     * @param focusId The focus is the isolated intent.
     * @param word The word is one surface.
     * @return The return value is true when the focused picture draws that surface.
     */
    // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
    public boolean referentSurface(String focusId, String word) {
        if (focusId == null || word == null) {
            return false;
        }
        String referentId = wordReferent.get(word);
        if (referentId == null) {
            return false;
        }
        Referent referent = referents.get(referentId);
        if (referent == null || referent.surfaces.size() < 2 || !referent.surfaces.contains(word)) {
            return false;
        }
        if (focusId.equals(wordIntent.get(word))) {
            return false;
        }
        for (String surface : referent.surfaces) {
            if (focusId.equals(wordIntent.get(surface))) {
                return true;
            }
        }
        return false;
    }

    public void relate(String relation, String from, String... to) {
        if (relation == null || !intents.containsKey(from) || to == null) {
            return;
        }
        for (String target : to) {
            if (!intents.containsKey(target)) {
                continue;
            }
            edges.add(new Edge(from, relation, target));
        }
    }

    public List<String> targets(String from, String relation) {
        List<String> found = new ArrayList<>();
        for (Edge edge : edges) {
            if (edge.from.equals(from) && edge.relation.equals(relation)) {
                found.add(edge.to);
            }
        }
        return found;
    }

    public void linkWord(String word, String first, String second) {
        if (word == null || first == null || second == null) {
            return;
        }
        List<String> links = wordLinks.get(word);
        if (links == null) {
            links = new ArrayList<>();
            wordLinks.put(word, links);
        }
        if (!links.contains(first)) {
            links.add(first);
        }
        if (!links.contains(second)) {
            links.add(second);
        }
    }

    public List<String> wordEdges(String word) {
        List<String> links = wordLinks.get(word);
        if (links == null) {
            return List.of();
        }
        return new ArrayList<>(links);
    }

    public void evidence(String intentId, String cardId, String word) {
        if (intentId == null || cardId == null || word == null) {
            return;
        }
        evidence.add(new Evidence(intentId, cardId, word));
    }

    /**
     * The method stores one light carry.
     * A carry is the aim and one card that holds it.
     * The same pair is stored once.
     * A missing aim is left off.
     *
     * @param intentId The aim.
     * @param cardId The canvas card.
     */
    // @aa-sdd L40 aetheris-plan-f-345.001.md FINESSE:f-345
    public void carry(String intentId, String cardId) {
        if (intentId == null || cardId == null || cardId.length() == 0 || !hasIntent(intentId)) {
            return;
        }
        for (int i = 0; i < carries.size(); i++) {
            String[] row = carries.get(i);
            if (intentId.equals(row[0]) && cardId.equals(row[1])) {
                return;
            }
        }
        carries.add(new String[] {intentId, cardId});
    }

    /**
     * The method returns the canvas cards this intent cites.
     * A card in the evidence is cited.
     * A card in the carries is cited.
     * The same card is returned once.
     * A name that is not an intent returns an empty list.
     *
     * @param id The intent name.
     * @return The card ids, evidence first.
     */
    public List<String> referencedCards(String id) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return List.of();
        }
        return cardsOf(intent);
    }

    public void setQuiet(String id, boolean quiet) {
        Intent intent = intents.get(id);
        if (intent != null) {
            intent.quiet = quiet;
            if (!quiet) {
                intent.quietByReject = false;
            }
            return;
        }
        if (quiet) {
            if (!quietWords.contains(id)) {
                quietWords.add(id);
            }
            return;
        }
        quietWords.remove(id);
    }

    public boolean quiet(String id) {
        Intent intent = intents.get(id);
        if (intent != null) {
            return intent.quiet;
        }
        return quietWords.contains(id);
    }

    public void setColor(String intentId, String color) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return;
        }
        intent.color = color;
    }

    public String color(String intentId) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return null;
        }
        return intent.color;
    }

    public String mark(String id) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return null;
        }
        return intent.mark;
    }

    public void setMark(String id, String mark) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return;
        }
        if (!"stated".equals(mark) && !"inferred".equals(mark)) {
            throw new IllegalArgumentException("mark");
        }
        intent.mark = mark;
    }

    public boolean pin(String id) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return false;
        }
        intent.pinned = !intent.pinned;
        return intent.pinned;
    }

    public boolean pinned(String id) {
        Intent intent = intents.get(id);
        return intent != null && intent.pinned;
    }

    // @aa-sdd L40 aetheris-plan-f-368.001.md FINESSE:f-368
    public boolean reject(String id) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return false;
        }
        intent.rejected = !intent.rejected;
        if (intent.rejected) {
            intent.quietByReject = !intent.quiet;
            intent.quiet = true;
        } else if (intent.quietByReject) {
            intent.quiet = false;
            intent.quietByReject = false;
        }
        return intent.rejected;
    }

    public boolean rejected(String id) {
        Intent intent = intents.get(id);
        return intent != null && intent.rejected;
    }

    public boolean drop(String id) {
        Intent intent = intents.get(id);
        if (intent == null || intent.pinned) {
            return false;
        }
        intents.remove(id);
        List<String> words = new ArrayList<>(intent.words);
        for (String word : words) {
            if (id.equals(wordIntent.get(word))) {
                wordIntent.remove(word);
                String referentId = wordReferent.remove(word);
                if (referentId != null) {
                    Referent referent = referents.get(referentId);
                    if (referent != null) {
                        referent.surfaces.remove(word);
                        if (referent.surfaces.isEmpty()) {
                            referents.remove(referentId);
                        }
                    }
                }
            }
        }
        List<Edge> keptEdges = new ArrayList<>();
        for (Edge edge : edges) {
            if (!edge.from.equals(id) && !edge.to.equals(id)) {
                keptEdges.add(edge);
            }
        }
        edges.clear();
        edges.addAll(keptEdges);
        List<Evidence> keptEvidence = new ArrayList<>();
        for (Evidence row : evidence) {
            if (!row.intent.equals(id)) {
                keptEvidence.add(row);
            }
        }
        evidence.clear();
        evidence.addAll(keptEvidence);
        return true;
    }

    /**
     * One model keeps one listener.
     * A later call replaces that listener.
     * A null argument clears it.
     *
     * @param listener the notebook body, or null
     */
    public void hear(GraphModelListener listener) {
        this.listener = listener;
    }

    public void exclude(String id) {
        Intent intent = intents.get(id);
        if (intent == null || intent.excluded) {
            return;
        }
        intent.excluded = true;
        speak(intent, "excluded");
    }

    public void include(String id) {
        Intent intent = intents.get(id);
        if (intent == null || !intent.excluded) {
            return;
        }
        intent.excluded = false;
        speak(intent, "included");
    }

    public boolean excluded(String id) {
        Intent intent = intents.get(id);
        return intent != null && intent.excluded;
    }

    /**
     * The method splits one mood line into intent names.
     * Glue words drop. Edge punctuation drops. A name longer than 64 characters drops.
     * The first spelling of a repeated word stays.
     *
     * @param line The saved mood line.
     * @return The return value is those names, in first-seen order.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public static List<String> moodWords(String line) {
        List<String> aims = new ArrayList<String>();
        if (line == null) {
            return aims;
        }
        String flat = line.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ').trim();
        if (flat.length() == 0) {
            return aims;
        }
        String[] tokens = flat.split("\\s+");
        for (int i = 0; i < tokens.length; i++) {
            String word = moodEdge(tokens[i]);
            if (word.length() == 0 || word.length() > 64) {
                continue;
            }
            if (word.indexOf('[') >= 0 || word.indexOf(']') >= 0 || word.indexOf(' ') >= 0) {
                continue;
            }
            String lower = word.toLowerCase(Locale.ROOT);
            if (GLUE.contains(lower)) {
                continue;
            }
            boolean seen = false;
            for (int p = 0; p < aims.size(); p++) {
                if (aims.get(p).equalsIgnoreCase(word)) {
                    seen = true;
                    break;
                }
            }
            if (!seen) {
                aims.add(word);
            }
        }
        return aims;
    }

    /**
     * The method seats the mood words on this graph.
     * A live switch keeps each word as an intent.
     * A quiet switch disables a mood intent that is already painted.
     * A mood word that is not painted yet stays excluded.
     * A word that leaves the line leaves the graph.
     * A pin does not keep a word that left the line.
     *
     * @param aims The aims are the mood words.
     * @param on The flag is true when the footer switch is on.
     * @param line The saved mood line.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public void seatMood(List<String> aims, boolean on, String line) { // @aa-sdd PK-1522 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md // @aa-sdd PK-1490 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        LinkedHashSet<String> next = new LinkedHashSet<String>();
        if (aims != null) {
            for (int i = 0; i < aims.size(); i++) {
                String aim = aims.get(i);
                if (aim != null && aim.length() > 0) {
                    next.add(aim);
                }
            }
        }
        for (String prior : new ArrayList<String>(moodAims)) {
            if (!next.contains(prior)) {
                moodSpent.add(prior);
                if (hasIntent(prior)) {
                    // @aa-sdd L40 aetheris-plan-f-463.001.md FINESSE:f-463
                    // A pin does not keep a word that left the line.
                    if (pinned(prior)) {
                        pin(prior);
                    }
                    drop(prior);
                }
                List<String[]> keptCarry = new ArrayList<String[]>();
                for (int c = 0; c < carries.size(); c++) {
                    String[] row = carries.get(c);
                    if (row.length == 0 || !prior.equals(row[0])) {
                        keptCarry.add(row);
                    }
                }
                carries.clear();
                carries.addAll(keptCarry);
            }
        }
        for (String aim : next) {
            moodSpent.remove(aim);
        }
        moodAims.clear();
        moodAims.addAll(next);
        moodLine = line == null ? "" : line.trim();
        boolean wasLive = moodLive;
        moodLive = on && !moodAims.isEmpty();
        // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
        if (moodTurn && !on) {
            moodAims.clear();
            moodLive = false;
            moodNew = false;
            return;
        }
        boolean fresh = false;
        for (String aim : moodAims) {
            boolean painted = hasIntent(aim);
            if (moodTurn && !painted) {
                if (moodLive) {
                    fresh = true;
                }
                continue;
            }
            addIntent(aim);
            if (moodLive) {
                if (excluded(aim)) {
                    include(aim);
                }
                if (disabled(aim)) {
                    seatDisabled(aim, false);
                }
            } else if (painted && (wasLive || disabled(aim) || !excluded(aim))) {
                // @aa-sdd L40 aetheris-plan-f-399.001.md FINESSE:f-399
                if (!disabled(aim)) {
                    seatDisabled(aim, true);
                }
            } else if (!excluded(aim)) {
                exclude(aim);
            }
        }
        if (moodTurn && moodLive && fresh) {
            moodNew = true;
        } else if (moodTurn && moodLive) {
            moodTurn = false;
            moodNew = false;
        } else if (!moodTurn) {
            moodNew = false;
        }
    }

    /**
     * The method arms the next live mood seat.
     * A quiet Load calls this after the mood seat is dropped.
     * The words stay off the graph until the next turn.
     */
    // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
    public void armMoodTurn() {
        moodTurn = true;
        moodNew = false;
    }

    /**
     * The method reports mood words that the next turn still has to birth.
     *
     * @return True when those words are live and not yet intents.
     */
    // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
    public boolean moodNew() {
        return moodNew;
    }

    /**
     * The method clears the new-mood mark once every live aim is an intent.
     * A birth that missed a word leaves the mark for the following turn.
     */
    // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
    public void settleMoodNew() {
        if (!moodNew) {
            return;
        }
        for (String aim : moodAims) {
            if (!hasIntent(aim)) {
                return;
            }
        }
        moodNew = false;
        moodTurn = false;
    }

    /**
     * The method drops the mood seat.
     * A graph load calls this before the stored rows pour.
     * The stored rows stay as they were saved.
     * The call does not speak.
     */
    // @aa-sdd L40 aetheris-plan-f-399.001.md FINESSE:f-399
    public void ignoreMood() {
        moodAims.clear();
        moodSpent.clear();
        moodLive = false;
        moodLine = "";
        moodNew = false;
        moodTurn = false;
    }

    /**
     * The method reports one live mood intent.
     *
     * @param id The intent name.
     * @return True when that name is a current mood word.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public boolean moodAim(String id) {
        return id != null && moodAims.contains(id);
    }

    /**
     * The method reports a mood word that has left the line.
     *
     * @param id The intent name.
     * @return True when that name left the mood line.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public boolean moodSpent(String id) {
        return id != null && moodSpent.contains(id);
    }

    /**
     * The method reports whether the mood directives are live.
     *
     * @return True when the switch is on and the line named at least one word.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public boolean moodLive() {
        return moodLive;
    }

    /**
     * The method returns the saved mood line.
     *
     * @return The return value is that line. It may be empty.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public String moodLine() {
        return moodLine;
    }

    /**
     * The method returns the current mood words.
     *
     * @return The return value is those names, in first-seen order.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public List<String> moodAimIds() {
        return new ArrayList<String>(moodAims);
    }

    /**
     * The method reports a graph that holds only mood seeds.
     * A bare mood word is a seed. A word that left the line is a seed.
     * Meat, an edge, evidence, a carry, or a referent is a walked graph.
     * An empty graph is not this case.
     *
     * @return True when every intent is a bare mood seed.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public boolean moodOnly() {
        if (intents.isEmpty()) {
            return false;
        }
        if (!edges.isEmpty() || !evidence.isEmpty() || !carries.isEmpty() || !referents.isEmpty()) {
            return false;
        }
        boolean seed = false;
        for (Intent intent : intents.values()) {
            if (!intent.words.isEmpty()) {
                return false;
            }
            if (moodAims.contains(intent.id) || moodSpent.contains(intent.id)) {
                seed = true;
                continue;
            }
            return false;
        }
        return seed;
    }

    private static String moodEdge(String token) {
        if (token == null) {
            return "";
        }
        int start = 0;
        int end = token.length();
        while (start < end && !Character.isLetterOrDigit(token.charAt(start))) {
            start++;
        }
        while (end > start && !Character.isLetterOrDigit(token.charAt(end - 1))) {
            end--;
        }
        return token.substring(start, end);
    }

    /**
     * The method marks one intent excluded.
     * The call does not speak.
     * A missing intent returns.
     *
     * @param id The intent name.
     * @param excluded The flag is the excluded mark.
     */
    // @aa-sdd L40 aetheris-plan-f-345.001.md FINESSE:f-345
    void seatExcluded(String id, boolean excluded) {
        Intent intent = intents.get(id);
        if (intent == null || intent.excluded == excluded) {
            return;
        }
        intent.excluded = excluded;
    }

    /**
     * The method marks one intent disabled.
     * The call does not speak.
     * A missing intent returns.
     * The excluded mark stays as it stands.
     *
     * @param id The intent name.
     * @param disabled The flag is the disabled mark.
     */
    // @aa-sdd L40 aetheris-plan-f-343.001.md FINESSE:f-343
    void seatDisabled(String id, boolean disabled) {
        Intent intent = intents.get(id);
        if (intent == null || intent.disabled == disabled) {
            return;
        }
        intent.disabled = disabled;
    }

    /**
     * The method reports the disabled mark.
     * The mark is not the excluded mark.
     *
     * @param id The intent name.
     * @return True when that intent is disabled.
     */
    public boolean disabled(String id) {
        Intent intent = intents.get(id);
        return intent != null && intent.disabled;
    }

    /**
     * The method names why one act cannot run.
     * A clear act returns null.
     * The sentence names the act and the reason.
     * Merge reads the other end.
     *
     * @param act The act is demote, promote, pin, reject, split, merge, color, or exclude.
     * @param name The name is the selected node.
     * @param other The other end is the second meat word. The other acts leave it unused.
     * @return The return value is the sentence, or null.
     */
    // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
    public String block(String act, String name, String other) {
        if ("demote".equals(act)) {
            return demoteBlock(name);
        }
        if ("promote".equals(act)) {
            return promoteBlock(name);
        }
        if ("pin".equals(act)) {
            return intentAct(name, "Pin");
        }
        if ("reject".equals(act)) {
            return intentAct(name, "Reject");
        }
        if ("split".equals(act)) {
            return splitBlock(name);
        }
        if ("merge".equals(act)) {
            return mergeBlock(name, other);
        }
        if ("color".equals(act)) {
            return intentAct(name, "Color");
        }
        if ("exclude".equals(act)) {
            return intentAct(name, "Exclude");
        }
        return null;
    }

    private String demoteBlock(String id) {
        if (id == null || !intents.containsKey(id)) {
            return refused("Demote", "Demote acts on an intent.");
        }
        if (pinned(id)) {
            return refused("Demote", id + " is pinned.");
        }
        if (moodAim(id)) {
            return refused("Demote", id + " is a mood aim.");
        }
        if (joined(id).isEmpty()) {
            if (intents.size() < 2) {
                return refused("Demote", id + " is the only intent.");
            }
            return refused("Demote", id + " does not join another intent.");
        }
        return null;
    }

    private String promoteBlock(String word) {
        if (word != null && (wordIntent.containsKey(word) || wordLinks.containsKey(word))) {
            String home = pinnedHolder(word);
            if (home != null) {
                return refused("Promote", home + " is pinned.");
            }
            return null;
        }
        if (word != null && pinned(word)) {
            return refused("Promote", word + " is pinned.");
        }
        if (word != null && intents.containsKey(word)) {
            return refused("Promote", word + " is already an intent.");
        }
        return refused("Promote", "Promote acts on a meat word.");
    }

    private String splitBlock(String word) {
        if (word == null || wordIntent.get(word) == null) {
            return refused("Split", "Split acts on a meat word.");
        }
        if (wordReferent.get(word) == null) {
            return refused("Split", word + " is not a shared referent.");
        }
        return null;
    }

    private String mergeBlock(String first, String second) {
        if (first == null || second == null || wordIntent.get(first) == null || !wordIntent.containsKey(second)) {
            return refused("Merge", "Merge acts on two meat words.");
        }
        return null;
    }

    private String intentAct(String id, String act) {
        if (id == null || !intents.containsKey(id)) {
            return refused(act, act + " acts on an intent.");
        }
        return null;
    }

    private String pinnedHolder(String word) {
        List<String> ids = intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            Intent intent = intents.get(id);
            if (intent != null && intent.pinned && intent.words.contains(word)) {
                return id;
            }
        }
        List<String> links = wordLinks.get(word);
        if (links != null) {
            for (int i = 0; i < links.size(); i++) {
                String end = links.get(i);
                if (pinned(end)) {
                    return end;
                }
            }
        }
        return null;
    }

    private static String refused(String act, String detail) {
        return act + " is not possible. " + detail;
    }

    public boolean split(String word) {
        // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
        if (block("split", word, null) != null) {
            return false;
        }
        String referentId = wordReferent.get(word);
        String intentId = wordIntent.get(word);
        Referent old = referents.get(referentId);
        old.surfaces.remove(word);
        if (old.surfaces.isEmpty()) {
            referents.remove(referentId);
        }
        String createdId = word + "-referent";
        Referent created = new Referent(createdId, intentId);
        created.surfaces.add(word);
        referents.put(createdId, created);
        wordReferent.put(word, createdId);
        return true;
    }

    public boolean merge(String first, String second) { // @aa-sdd PK-1491 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
        if (block("merge", first, second) != null) {
            return false;
        }
        String intentId = wordIntent.get(first);
        String referentId = wordReferent.get(first);
        Referent target = referentId == null ? null : referents.get(referentId);
        if (target == null) {
            referentId = first + "-referent";
            target = new Referent(referentId, intentId);
            target.surfaces.add(first);
            referents.put(referentId, target);
            wordReferent.put(first, referentId);
        }
        String otherId = wordReferent.get(second);
        if (otherId != null && !otherId.equals(referentId)) {
            Referent other = referents.get(otherId);
            if (other != null) {
                other.surfaces.remove(second);
                if (other.surfaces.isEmpty()) {
                    referents.remove(otherId);
                }
            }
        }
        if (!target.surfaces.contains(second)) {
            target.surfaces.add(second);
        }
        wordReferent.put(second, referentId);
        return true;
    }

    /**
     * The method turns one meat word into an intent.
     * The word leaves every intent that held it.
     * The new intent keeps the word's name.
     * Each intent that held the word contains the new intent.
     * A name that already has edges keeps those edges.
     * A word on a pinned intent stays meat.
     * The meat edge leaves.
     *
     * @param word The word is the meat word.
     * @return The return value is true when the intent is seated.
     */
    // @aa-sdd L40 aetheris-plan-f-366.001.md FINESSE:f-366
    public boolean promote(String word) { // @aa-sdd PK-1496 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
        if (block("promote", word, null) != null) {
            return false;
        }
        List<String> homes = new ArrayList<>();
        String tether = wordIntent.get(word);
        if (tether != null && !tether.equals(word)) {
            homes.add(tether);
        }
        List<String> links = wordLinks.get(word);
        if (links != null) {
            for (int i = 0; i < links.size(); i++) {
                String end = links.get(i);
                if (end != null && !end.equals(word) && intents.containsKey(end) && !homes.contains(end)) {
                    homes.add(end);
                }
            }
        }
        if (!intents.containsKey(word)) {
            intents.put(word, new Intent(word));
        }
        for (Intent intent : intents.values()) {
            if (intent.id.equals(word)) {
                continue;
            }
            intent.words.removeIf(word::equals);
        }
        wordIntent.remove(word);
        wordLinks.remove(word);
        // @aa-sdd L40 aetheris-plan-f-375.001.md FINESSE:f-375
        if (edgeTouches(word)) {
            return true;
        }
        for (int i = 0; i < homes.size(); i++) {
            String home = homes.get(i);
            if (!intents.containsKey(home)) {
                continue;
            }
            if (!targets(home, "contains").contains(word)) {
                relate("contains", home, word);
            }
        }
        return true;
    }

    /**
     * The method turns one intent into a meat word.
     * The intent must already join another intent.
     * A pin stays an intent.
     * A mood aim stays an intent.
     * The name becomes a meat word of every joined intent.
     * The meat already on this intent moves with that name.
     * Each edge that touched this intent stays.
     * An unjoined intent stays an intent.
     *
     * @param id The id is the intent.
     * @return The return value is true when the intent became meat.
     */
    // @aa-sdd L40 aetheris-plan-f-374.001.md FINESSE:f-374
    public boolean demote(String id) { // @aa-sdd PK-1504 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md // @aa-sdd PK-1505 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
        if (block("demote", id, null) != null) {
            return false;
        }
        List<String> homes = joined(id);
        List<String> carried = new ArrayList<String>(intents.get(id).words);
        List<String[]> kept = edgesTouching(id);
        if (!drop(id)) {
            return false;
        }
        scrubLinks(id);
        for (int i = 0; i < homes.size(); i++) {
            String home = homes.get(i);
            seatMeat(home, id);
            for (int w = 0; w < carried.size(); w++) {
                seatMeat(home, carried.get(w));
            }
        }
        // @aa-sdd L40 aetheris-plan-f-375.001.md FINESSE:f-375
        for (int i = 0; i < kept.size(); i++) {
            String[] edge = kept.get(i);
            seatEdge(edge[0], edge[1], edge[2]);
        }
        return true;
    }

    /**
     * The method names the other intents this intent joins.
     * A relation in either direction counts.
     * A shared referent counts.
     * A meat word linked to another intent counts.
     *
     * @param id The id is the intent.
     * @return The return value is those intents, in model order.
     */
    private List<String> joined(String id) {
        List<String> homes = new ArrayList<String>();
        String[] relations = new String[] {
            "supports", "refines", "contains", "pulls against", "sits", "heads", "founded", "parent", "partner"
        };
        List<String> mates = referentMates(id);
        List<String> ids = intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String other = ids.get(i);
            if (other.equals(id)) {
                continue;
            }
            boolean hit = mates.contains(other);
            if (!hit) {
                for (int r = 0; r < relations.length; r++) {
                    if (targets(id, relations[r]).contains(other)
                            || targets(other, relations[r]).contains(id)) {
                        hit = true;
                        break;
                    }
                }
            }
            if (!hit && linked(id, other)) {
                hit = true;
            }
            if (hit) {
                homes.add(other);
            }
        }
        return homes;
    }

    private boolean linked(String id, String other) {
        return linkedFrom(id, other) || linkedFrom(other, id);
    }

    private boolean linkedFrom(String id, String other) {
        List<String> words = meatWords(id);
        for (int w = 0; w < words.size(); w++) {
            if (wordEdges(words.get(w)).contains(other)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method seats one meat word on one intent.
     * The word stays one token.
     * A word that is still an intent stays an intent.
     *
     * @param intentId The intent receives the word.
     * @param word The word is the meat.
     */
    private void seatMeat(String intentId, String word) {
        Intent intent = intents.get(intentId);
        if (intent == null || word == null || word.isEmpty() || word.equals(intentId)) {
            return;
        }
        if (intents.containsKey(word)) {
            return;
        }
        if (!intent.words.contains(word)) {
            intent.words.add(word);
        }
        wordIntent.put(word, intentId);
    }

    /**
     * The method keeps one edge.
     * Either end may be meat.
     * The same edge is stored once.
     *
     * @param from The from end.
     * @param relation The relation name.
     * @param to The to end.
     */
    // @aa-sdd L40 aetheris-plan-f-375.001.md FINESSE:f-375
    void seatEdge(String from, String relation, String to) {
        if (from == null || relation == null || to == null || from.isEmpty() || to.isEmpty()) {
            return;
        }
        if (!node(from) || !node(to)) {
            return;
        }
        for (int i = 0; i < edges.size(); i++) {
            Edge edge = edges.get(i);
            if (edge.from.equals(from) && edge.relation.equals(relation) && edge.to.equals(to)) {
                return;
            }
        }
        edges.add(new Edge(from, relation, to));
    }

    private List<String[]> edgesTouching(String id) {
        List<String[]> rows = new ArrayList<String[]>();
        for (int i = 0; i < edges.size(); i++) {
            Edge edge = edges.get(i);
            if (edge.from.equals(id) || edge.to.equals(id)) {
                rows.add(new String[] {edge.from, edge.relation, edge.to});
            }
        }
        return rows;
    }

    private boolean edgeTouches(String id) {
        for (int i = 0; i < edges.size(); i++) {
            Edge edge = edges.get(i);
            if (edge.from.equals(id) || edge.to.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void scrubLinks(String id) {
        List<String> words = new ArrayList<String>(wordLinks.keySet());
        for (int i = 0; i < words.size(); i++) {
            List<String> links = wordLinks.get(words.get(i));
            if (links == null) {
                continue;
            }
            links.remove(id);
            if (links.size() < 2) {
                wordLinks.remove(words.get(i));
            }
        }
    }

    public boolean pressed(String id, String act) {
        if ("pin".equals(act)) {
            return pinned(id);
        }
        if ("reject".equals(act)) {
            return rejected(id);
        }
        return false;
    }

    public void retire(String id) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return;
        }
        intent.quiet = true;
    }

    public List<String> walk(String intentId) {
        List<String> steps = new ArrayList<>();
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return steps;
        }
        for (String word : intent.words) {
            steps.add(word);
            for (Evidence row : evidence) {
                if (row.intent.equals(intentId) && row.word.equals(word)) {
                    steps.add(row.card);
                }
            }
        }
        for (Edge edge : edges) {
            if (edge.from.equals(intentId)) {
                steps.add(edge.to);
            }
        }
        return steps;
    }

    public String tether(String word) {
        return wordIntent.get(word);
    }

    /**
     * The method reports a mood aim that is still a bare intent.
     * Meat, an edge, evidence, a carry, or a referent means the ask has already related it.
     *
     * @param id The intent name.
     * @return True when that aim is an intent and still bare.
     */
    // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
    boolean bareAim(String id) {
        if (!hasIntent(id) || !meatWords(id).isEmpty()) {
            return false;
        }
        for (String[] edge : heldEdges()) {
            if (id.equals(edge[0]) || id.equals(edge[2])) {
                return false;
            }
        }
        for (String[] row : heldEvidence()) {
            if (id.equals(row[0])) {
                return false;
            }
        }
        for (String[] row : heldCarries()) {
            if (id.equals(row[0])) {
                return false;
            }
        }
        for (Referent referent : referents.values()) {
            if (id.equals(referent.intentId)) {
                return false;
            }
        }
        return true;
    }

    void vacant() {
        // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
        List<String> seated = new ArrayList<String>();
        if (moodNew) {
            for (String aim : moodAims) {
                if (bareAim(aim)) {
                    seated.add(aim);
                }
            }
        }
        intents.clear();
        referents.clear();
        wordIntent.clear();
        wordReferent.clear();
        wordLinks.clear();
        bindings.clear();
        edges.clear();
        evidence.clear();
        carries.clear();
        quietWords.clear();
        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
        // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
        if (moodNew) {
            for (String aim : seated) {
                addIntent(aim);
                if (!moodLive) {
                    seatExcluded(aim, true);
                }
            }
            return;
        }
        for (String aim : moodAims) {
            addIntent(aim);
            if (!moodLive) {
                seatExcluded(aim, true);
            }
        }
    }

    void seatPinned(String id, boolean pinned) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return;
        }
        intent.pinned = pinned;
    }

    void seatRejected(String id, boolean rejected) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return;
        }
        intent.rejected = rejected;
        if (rejected && intent.quiet) {
            intent.quietByReject = true;
        }
    }

    List<String[]> heldEdges() {
        List<String[]> rows = new ArrayList<String[]>();
        for (Edge edge : edges) {
            rows.add(new String[] {edge.from, edge.relation, edge.to});
        }
        return rows;
    }

    List<String[]> heldEvidence() {
        List<String[]> rows = new ArrayList<String[]>();
        for (Evidence row : evidence) {
            rows.add(new String[] {row.intent, row.card, row.word});
        }
        return rows;
    }

    /**
     * The method returns the light carries.
     * Each row is the aim and the card.
     *
     * @return The return value is those pairs.
     */
    // @aa-sdd L40 aetheris-plan-f-345.001.md FINESSE:f-345
    List<String[]> heldCarries() {
        List<String[]> rows = new ArrayList<String[]>();
        for (int i = 0; i < carries.size(); i++) {
            String[] row = carries.get(i);
            rows.add(new String[] {row[0], row[1]});
        }
        return rows;
    }

    private void readWords(Intent intent, String phrase, boolean replace) {
        if (replace) {
            List<String> prior = new ArrayList<>(intent.words);
            intent.words.clear();
            for (String word : prior) {
                if (intent.id.equals(wordIntent.get(word))) {
                    wordIntent.remove(word);
                }
                quietWords.remove(word);
            }
        }
        if (phrase == null || phrase.isBlank()) {
            return;
        }
        String last = null;
        if (!intent.words.isEmpty()) {
            last = intent.words.get(intent.words.size() - 1);
        }
        String[] tokens = phrase.trim().split("\\s+");
        for (String token : tokens) {
            String lower = token.toLowerCase(Locale.ROOT);
            if (MENTIONS.contains(lower)) {
                if (last != null) {
                    bindings.put(lower, last);
                }
                continue;
            }
            if (GLUE.contains(lower)) {
                continue;
            }
            if (!intent.words.contains(token)) {
                intent.words.add(token);
            }
            wordIntent.put(token, intent.id);
            last = token;
        }
    }

    private void speak(Intent intent, String mark) {
        if (listener == null) {
            return;
        }
        List<String> cards = cardsOf(intent);
        for (int i = 0; i < cards.size(); i++) {
            String card = cards.get(i);
            if (heldByAnother(intent, card)) {
                continue;
            }
            listener.notice(card, mark);
        }
    }

    private List<String> cardsOf(Intent intent) {
        List<String> cards = new ArrayList<>();
        for (int i = 0; i < evidence.size(); i++) {
            Evidence row = evidence.get(i);
            if (!names(intent, row)) {
                continue;
            }
            if (row.card == null || cards.contains(row.card)) {
                continue;
            }
            cards.add(row.card);
        }
        for (int i = 0; i < carries.size(); i++) {
            String[] row = carries.get(i);
            if (!intent.id.equals(row[0]) || row[1] == null || cards.contains(row[1])) {
                continue;
            }
            cards.add(row[1]);
        }
        return cards;
    }

    private boolean names(Intent intent, Evidence row) {
        if (row.intent.equals(intent.id)) {
            return true;
        }
        for (int i = 0; i < intent.words.size(); i++) {
            if (intent.words.get(i).equals(row.word)) {
                return true;
            }
        }
        return false;
    }

    private boolean heldByAnother(Intent intent, String card) {
        for (Intent other : intents.values()) {
            if (other.id.equals(intent.id) || !other.excluded) {
                continue;
            }
            if (cardsOf(other).contains(card)) {
                return true;
            }
        }
        return false;
    }

    private static final class Intent {
        private final String id;
        private final List<String> words = new ArrayList<>();
        private String mark;
        private String color;
        private boolean quiet;
        private boolean excluded;
        private boolean disabled;
        private boolean pinned;
        private boolean rejected;
        private boolean quietByReject;

        private Intent(String id) {
            this.id = id;
            this.mark = "stated";
        }
    }

    private static final class Referent {
        private final String id;
        private String intentId;
        private final List<String> surfaces = new ArrayList<>();

        private Referent(String id, String intentId) {
            this.id = id;
            this.intentId = intentId;
        }
    }

    private static final class Edge {
        private final String from;
        private final String relation;
        private final String to;

        private Edge(String from, String relation, String to) {
            this.from = from;
            this.relation = relation;
            this.to = to;
        }
    }

    private static final class Evidence {
        private final String intent;
        private final String card;
        private final String word;

        private Evidence(String intent, String card, String word) {
            this.intent = intent;
            this.card = card;
            this.word = word;
        }
    }
}

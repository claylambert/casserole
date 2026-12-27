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

    /**
     * The constructor stores the conversation this model belongs to.
     * The conversation is kept as the caller passed it.
     * A null conversation is stored.
     * The intent map, the word maps, the edges, the evidence, the carries, and the mood seat are left empty.
     * The mood line is left empty.
     * The listener is left unset.
     *
     * @param conversation The conversation this model stays with. It may be null.
     */
    public GraphModel(Object conversation) {
        this.conversation = conversation;
    }

    /**
     * The method returns the conversation this model was constructed with.
     * The result is the same object the constructor stored.
     * The method does not copy it.
     * The graph stays.
     *
     * @return The conversation, or null when the constructor stored null.
     */
    public Object conversation() {
        return conversation;
    }

    /**
     * The method returns this model.
     * The result is this instance, not a copy.
     * A later update keeps the same model.
     * The graph stays.
     *
     * @return This model.
     */
    public GraphModel model() {
        return this;
    }

    /**
     * The method seats one intent.
     * A null id returns.
     * An id that is already seated returns.
     * Otherwise the id is stored with a new intent whose mark is stated.
     * The meat list starts empty.
     * The color stays unset.
     * The quiet, excluded, disabled, pinned, rejected, and quiet-by-reject flags start clear.
     * The other intents stay.
     *
     * @param id The intent name.
     */
    public void addIntent(String id) {
        if (id == null || intents.containsKey(id)) {
            return;
        }
        intents.put(id, new Intent(id));
    }

    /**
     * The method reports whether an intent is seated.
     * The check reads the intent map.
     * A null id is not seated.
     * The map stays.
     *
     * @param id The intent name.
     * @return The return value is true when that id is in the intent map.
     */
    public boolean hasIntent(String id) {
        return intents.containsKey(id);
    }

    /**
     * The method counts the seated intents.
     * The count is the size of the intent map.
     * The map stays.
     *
     * @return The return value is that size.
     */
    public int intentCount() {
        return intents.size();
    }

    /**
     * The method returns the seated intent names.
     * The names are copied from the intent map in seat order.
     * The map stays.
     *
     * @return The return value is that copy.
     */
    public List<String> intentIds() {
        return new ArrayList<>(intents.keySet());
    }

    /**
     * The method visits each intent in seat order.
     * A null visit returns before the walk.
     * A false result stops the walk.
     * The caller does not receive a copy of the key set.
     * The intent map stays.
     *
     * @param visit The visit reads one intent id. False stops the walk.
     */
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

    /**
     * The method reads one phrase onto an intent and keeps the meat already there.
     * The intent is read from the intent map.
     * A missing intent returns, and the phrase is left unread.
     * Otherwise the phrase is read with replace false.
     * A null or blank phrase adds nothing.
     * A mention binds to the previous meat word when one exists.
     * Glue drops.
     * Any other token is appended once, in its own spelling, and tethered to this intent.
     * The other intents stay.
     *
     * @param intentId The intent that receives the phrase.
     * @param phrase The phrase to read. It may be null.
     */
    public void takeWords(String intentId, String phrase) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return;
        }
        readWords(intent, phrase, false);
    }

    /**
     * The method replaces the meat of one intent with a phrase.
     * The intent is read from the intent map.
     * A missing intent returns, and the phrase is left unread.
     * Otherwise the phrase is read with replace true.
     * The meat list is cleared first.
     * A cleared word whose tether is this intent loses that tether.
     * Each cleared word is taken off the quiet-word list.
     * The referent map, the word-referent map, the word links, the bindings, the edges, the evidence, and the carries stay through that clear.
     * A null or blank phrase leaves the meat empty.
     * Otherwise the phrase is tokenized onto the cleared intent.
     * The other intents stay.
     *
     * @param intentId The intent whose meat is replaced.
     * @param phrase The phrase to read. It may be null.
     */
    public void update(String intentId, String phrase) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return;
        }
        readWords(intent, phrase, true);
    }

    /**
     * The method returns the meat words of one intent.
     * A missing intent returns an empty list.
     * Otherwise the words are copied in list order.
     * The intent list stays.
     *
     * @param intentId The intent name.
     * @return The return value is that copy, or an empty list when the intent is missing.
     */
    public List<String> meatWords(String intentId) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return List.of();
        }
        return new ArrayList<>(intent.words);
    }

    /**
     * The method returns the meat word bound to a mention.
     * A null mention returns null.
     * Any other mention is put in lower case and read from the binding map.
     * A mention that was never bound returns null.
     * The map stays.
     *
     * @param mention The mention text. It may be null.
     * @return The return value is the bound word, or null.
     */
    public String binding(String mention) {
        if (mention == null) {
            return null;
        }
        return bindings.get(mention.toLowerCase(Locale.ROOT));
    }

    /**
     * The method reports whether a name is on the graph.
     * An intent name counts.
     * A tethered meat word counts.
     * A word that has a link list counts.
     * A null name does not count.
     * The maps stay.
     *
     * @param name The name is an intent or a word.
     * @return The return value is true when any of those maps holds the name.
     */
    public boolean node(String name) {
        return intents.containsKey(name) || wordIntent.containsKey(name) || wordLinks.containsKey(name);
    }

    /**
     * The method tethers surfaces to one referent and one intent.
     * A null referent id returns.
     * An intent id that is not seated returns.
     * A null surface list returns.
     * Those three cases leave the maps as they stand.
     * A missing referent is created for this intent.
     * A referent that is already stored keeps its id, and its intent id becomes this intent.
     * A null surface is skipped.
     * Each other surface is added to the referent when the surface list does not already hold it.
     * The surface is tethered to the referent and to this intent.
     * The surface is added to the intent meat when that list does not already hold it.
     * Surfaces this call does not name stay on the referent, and their word tethers stay as they were.
     * The other referents stay.
     *
     * @param referentId The referent id.
     * @param intentId The intent the referent is tethered to.
     * @param surfaces The surfaces are the words that wear the referent.
     */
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

    /**
     * The method returns the referent id tethered to one word.
     * A word with no referent returns null.
     * A null word returns null.
     * The map stays.
     *
     * @param word The word is one surface.
     * @return The return value is the referent id, or null.
     */
    public String referentOf(String word) {
        return wordReferent.get(word);
    }

    /**
     * The method returns the surfaces of one referent.
     * A missing referent returns an empty list.
     * Otherwise the surfaces are copied in list order.
     * The referent list stays.
     *
     * @param referentId The referent id.
     * @return The return value is that copy, or an empty list when the referent is missing.
     */
    public List<String> surfaces(String referentId) {
        Referent referent = referents.get(referentId);
        if (referent == null) {
            return List.of();
        }
        return new ArrayList<>(referent.surfaces);
    }

    /**
     * The method reports a meat word that shares its referent.
     * A null word returns false.
     * A word with no referent returns false.
     * A referent that is not stored returns false.
     * Two or more surfaces wear the referent glyph.
     * The maps stay.
     *
     * @param word The word is one surface.
     * @return The return value is true when that referent keeps at least two surfaces.
     */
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
     * A null id returns an empty list.
     * An id that is not an intent returns an empty list.
     * The referents are walked in map order.
     * A referent with fewer than two surfaces is skipped.
     * One surface tethered here and one surface tethered there make the pair.
     * A surface whose tether is this intent marks the referent as present here.
     * A tether that is null, or that is not an intent, is not a mate.
     * The same mate is named once.
     * The mates follow referent order, then surface order.
     * The maps stay.
     *
     * @param intentId The intent is the focused aim.
     * @return The return value is those other intents, in referent order.
     */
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
     * A null focus or a null word returns false.
     * A word with no referent returns false.
     * A missing referent, a referent with fewer than two surfaces, or a word that is not one of those surfaces returns false.
     * The surface shares a referent with a word on the focused intent.
     * A word already on that intent stays with the meat list.
     * The method then looks for another surface of that referent whose tether is the focus.
     * The maps stay.
     *
     * @param focusId The focus is the isolated intent.
     * @param word The word is one surface.
     * @return The return value is true when the focused picture draws that surface.
     */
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

    /**
     * The method stores a relation from one intent to other intents.
     * A null relation returns.
     * A from id that is not an intent returns.
     * A null target list returns.
     * Those three cases add no edge.
     * Each target that is an intent becomes one edge, in the order given.
     * A target that is not an intent is skipped.
     * The same pair is appended again when it is already present.
     * The intent map stays.
     *
     * @param relation The relation name.
     * @param from The intent the edges leave.
     * @param to The intents the edges reach.
     */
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

    /**
     * The method returns the targets of one relation from one end.
     * Each edge is read in list order.
     * An edge whose from end and relation both match is included.
     * A repeated edge is included again.
     * A null from end or a null relation matches nothing.
     * The edge list stays.
     *
     * @param from The from end.
     * @param relation The relation name.
     * @return The return value is those targets.
     */
    public List<String> targets(String from, String relation) {
        List<String> found = new ArrayList<>();
        for (Edge edge : edges) {
            if (edge.from.equals(from) && edge.relation.equals(relation)) {
                found.add(edge.to);
            }
        }
        return found;
    }

    /**
     * The method links one word to two ends.
     * A null word, a null first end, or a null second end returns.
     * The word link list is created when it is missing.
     * The first end is added when the list does not already hold it.
     * The second end is added when the list does not already hold it.
     * The same end is stored once when both arguments name it.
     * The intent map and the word-intent map stay.
     *
     * @param word The word that carries the link.
     * @param first The first end.
     * @param second The second end.
     */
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

    /**
     * The method returns the ends linked from one word.
     * A word with no link list returns an empty list.
     * A null word has no link list.
     * Otherwise the ends are copied in list order.
     * The stored list stays.
     *
     * @param word The word that carries the link.
     * @return The return value is that copy, or an empty list.
     */
    public List<String> wordEdges(String word) {
        List<String> links = wordLinks.get(word);
        if (links == null) {
            return List.of();
        }
        return new ArrayList<>(links);
    }

    /**
     * The method stores one evidence row.
     * A null intent id, a null card id, or a null word returns.
     * Otherwise the intent, the card, and the word are appended.
     * The same triple is stored again when it is already present.
     * The intent does not have to be seated.
     * The other rows stay.
     *
     * @param intentId The intent the evidence names.
     * @param cardId The canvas card.
     * @param word The word on that card.
     */
    public void evidence(String intentId, String cardId, String word) {
        if (intentId == null || cardId == null || word == null) {
            return;
        }
        evidence.add(new Evidence(intentId, cardId, word));
    }

    /**
     * The method stores one light carry.
     * A carry is the aim and one card that holds it.
     * A null aim, a null card, or an empty card returns.
     * A missing aim is left off.
     * The same pair is stored once.
     * A new pair is appended after the carries already stored.
     * The evidence stays.
     *
     * @param intentId The aim.
     * @param cardId The canvas card.
     */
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
     * A name that is not an intent returns an empty list.
     * A card in the evidence is cited when the row intent is this intent, or when the row word equals one meat word of this intent.
     * A null card is skipped.
     * A card in the carries is cited when the carry names this intent.
     * The same card is returned once.
     * Evidence cards come before carry cards.
     * The evidence list and the carry list stay.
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

    /**
     * The method sets the quiet mark on an intent or on a loose word.
     * When the id is an intent, that intent's quiet flag becomes the argument.
     * Clearing quiet on an intent also clears the quiet-by-reject flag.
     * Setting quiet on an intent leaves the quiet-by-reject flag as it stands.
     * The quiet-word list is not used for an intent.
     * When the id is not an intent and quiet is true, the id is added to the quiet-word list once.
     * When the id is not an intent and quiet is false, the id is removed from that list.
     * The rejected flag stays.
     *
     * @param id The intent name or the loose word.
     * @param quiet The flag is the quiet mark.
     */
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

    /**
     * The method reports the quiet mark.
     * An intent returns its quiet flag.
     * A name that is not an intent is read from the quiet-word list.
     * The marks stay.
     *
     * @param id The intent name or the loose word.
     * @return The return value is true when that name is quiet.
     */
    public boolean quiet(String id) {
        Intent intent = intents.get(id);
        if (intent != null) {
            return intent.quiet;
        }
        return quietWords.contains(id);
    }

    /**
     * The method sets the color of one intent.
     * A missing intent returns.
     * Otherwise the color field becomes the argument, including null.
     * The other fields on that intent stay.
     *
     * @param intentId The intent name.
     * @param color The color text. It may be null.
     */
    public void setColor(String intentId, String color) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return;
        }
        intent.color = color;
    }

    /**
     * The method returns the color of one intent.
     * A missing intent returns null.
     * An intent whose color was never set returns null.
     * The color field stays.
     *
     * @param intentId The intent name.
     * @return The return value is the color text, or null.
     */
    public String color(String intentId) {
        Intent intent = intents.get(intentId);
        if (intent == null) {
            return null;
        }
        return intent.color;
    }

    /**
     * The method returns the mark of one intent.
     * A missing intent returns null.
     * A new intent is marked stated until a later call changes it.
     * The mark field stays.
     *
     * @param id The intent name.
     * @return The return value is stated or inferred, or null when the intent is missing.
     */
    public String mark(String id) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return null;
        }
        return intent.mark;
    }

    /**
     * The method sets the mark of one intent.
     * A missing intent returns, including when the mark text is not allowed.
     * A mark other than stated or inferred throws IllegalArgumentException.
     * A null mark throws that exception.
     * The exception message is the text mark.
     * Stated or inferred is stored.
     * The other fields on that intent stay.
     *
     * @param id The intent name.
     * @param mark The mark is stated or inferred.
     */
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

    /**
     * The method toggles the pin on one intent.
     * A missing intent returns false.
     * Otherwise the pinned flag flips.
     * The other flags stay.
     * The method does not speak.
     *
     * @param id The intent name.
     * @return The return value is the pinned flag after the flip, or false when the intent is missing.
     */
    public boolean pin(String id) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return false;
        }
        intent.pinned = !intent.pinned;
        return intent.pinned;
    }

    /**
     * The method reports the pin on one intent.
     * A missing intent returns false.
     * The flag stays.
     *
     * @param id The intent name.
     * @return The return value is true when that intent is pinned.
     */
    public boolean pinned(String id) {
        Intent intent = intents.get(id);
        return intent != null && intent.pinned;
    }

    /**
     * The method toggles reject on one intent.
     * A missing intent returns false.
     * The rejected flag flips.
     * When the intent becomes rejected, quiet is forced on.
     * The quiet-by-reject flag is set when the intent was not already quiet, and cleared when it was.
     * When the intent leaves reject and quiet-by-reject is set, quiet and quiet-by-reject both clear.
     * When the intent leaves reject and quiet-by-reject is clear, quiet stays.
     * The other flags stay.
     * The method does not speak.
     *
     * @param id The intent name.
     * @return The return value is the rejected flag after the flip, or false when the intent is missing.
     */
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

    /**
     * The method reports the reject mark on one intent.
     * A missing intent returns false.
     * The flag stays.
     *
     * @param id The intent name.
     * @return The return value is true when that intent is rejected.
     */
    public boolean rejected(String id) {
        Intent intent = intents.get(id);
        return intent != null && intent.rejected;
    }

    /**
     * The method removes one intent from the graph.
     * A missing intent returns false.
     * A pinned intent returns false and stays seated.
     * Otherwise the intent leaves the intent map.
     * Each meat word whose tether is this intent loses that tether and its referent id.
     * That word is taken off its referent, and a referent with no surfaces left is removed.
     * A meat word tethered to some other intent keeps that tether and that referent.
     * Edges whose from end or to end is this intent are removed.
     * The other edges stay, in their previous order.
     * Evidence whose intent is this intent is removed.
     * The other evidence stays, in its previous order.
     * Carries, word links, bindings, quiet words, and the mood seat stay.
     * The method does not speak.
     *
     * @param id The intent name.
     * @return The return value is true when the intent was removed.
     */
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
     * The intents, the edges, and the mood seat stay.
     * The method does not speak.
     *
     * @param listener the notebook body, or null
     */
    public void hear(GraphModelListener listener) {
        this.listener = listener;
    }

    /**
     * The method excludes one intent and speaks that change.
     * A missing intent returns.
     * An intent that is already excluded returns.
     * Otherwise the excluded flag becomes true.
     * Each cited card that no other excluded intent also cites is noticed with the mark excluded.
     * A missing listener notices nothing.
     * The other flags stay.
     *
     * @param id The intent name.
     */
    public void exclude(String id) {
        Intent intent = intents.get(id);
        if (intent == null || intent.excluded) {
            return;
        }
        intent.excluded = true;
        speak(intent, "excluded");
    }

    /**
     * The method includes one intent and speaks that change.
     * A missing intent returns.
     * An intent that is not excluded returns.
     * Otherwise the excluded flag becomes false.
     * Each cited card that no other excluded intent also cites is noticed with the mark included.
     * A missing listener notices nothing.
     * The other flags stay.
     *
     * @param id The intent name.
     */
    public void include(String id) {
        Intent intent = intents.get(id);
        if (intent == null || !intent.excluded) {
            return;
        }
        intent.excluded = false;
        speak(intent, "included");
    }

    /**
     * The method excludes the first layer of intents that cite a card this intent cites.
     * A missing intent returns.
     * An intent that is not excluded returns.
     * Each other intent that cites one of those cards is marked excluded.
     * A disabled intent stays as it stands.
     * An intent that is already excluded stays.
     * The call does not speak.
     * The other cards those intents cite stay.
     * An intent that cites only a further card stays.
     *
     * @param id The intent that was excluded.
     */
    public void excludeLayer(String id) { // @aa-sdd PK-1526 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        Intent intent = intents.get(id);
        if (intent == null || !intent.excluded) {
            return;
        }
        List<String> cards = cardsOf(intent);
        List<String> layer = new ArrayList<String>();
        for (Intent other : intents.values()) {
            if (other.id.equals(id) || other.excluded || other.disabled) {
                continue;
            }
            List<String> cited = cardsOf(other);
            for (int i = 0; i < cards.size(); i++) {
                if (cited.contains(cards.get(i))) {
                    layer.add(other.id);
                    break;
                }
            }
        }
        for (int i = 0; i < layer.size(); i++) {
            seatExcluded(layer.get(i), true);
        }
    }

    /**
     * The method excludes each enabled intent that cites one card.
     * A null card returns false.
     * An empty card returns false.
     * A disabled intent stays as it stands.
     * An intent that is already excluded stays.
     * The call does not speak.
     * An intent that does not cite the card stays.
     *
     * @param card The canvas card.
     * @return True when one intent was marked excluded.
     */
    public boolean excludeForCard(String card) { // @aa-sdd PK-1526 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (card == null || card.length() == 0) {
            return false;
        }
        List<String> layer = new ArrayList<String>();
        for (Intent other : intents.values()) {
            if (other.excluded || other.disabled) {
                continue;
            }
            if (cardsOf(other).contains(card)) {
                layer.add(other.id);
            }
        }
        for (int i = 0; i < layer.size(); i++) {
            seatExcluded(layer.get(i), true);
        }
        return !layer.isEmpty();
    }

    /**
     * The method reports the excluded mark.
     * A missing intent returns false.
     * The flag stays.
     *
     * @param id The intent name.
     * @return The return value is true when that intent is excluded.
     */
    public boolean excluded(String id) {
        Intent intent = intents.get(id);
        return intent != null && intent.excluded;
    }

    /**
     * The method splits one mood line into intent names.
     * A null line returns an empty list.
     * Newlines, returns, and tabs become spaces, and the line is trimmed.
     * A line that is empty after that trim returns an empty list.
     * The line is split on whitespace.
     * Glue words drop. Edge punctuation drops. A name longer than 64 characters drops.
     * A token that still holds a bracket or a space drops.
     * The glue words are and, a, the, then.
     * The first spelling of a repeated word stays.
     * The comparison for a repeat ignores case.
     * The stored spelling is the stripped token, not a lower-case copy.
     * The method is static, so no model is changed.
     *
     * @param line The saved mood line.
     * @return The return value is those names, in first-seen order.
     */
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
     * A null aim list counts as no words.
     * A null aim or an empty aim is skipped.
     * The rest are kept once, in first-seen order.
     * A word that leaves the line leaves the graph.
     * Each prior mood word that is absent from the new set is marked spent.
     * When that word is an intent, a pin is turned off and then the intent is dropped.
     * A pin does not keep a word that left the line.
     * That drop does not speak.
     * Carries whose aim is that word are removed.
     * Every other carry is kept.
     * Each word that remains is removed from the spent set.
     * The current mood words become the new set.
     * A null line is stored as empty.
     * Any other line is stored trimmed.
     * The live flag is true only when the switch is on and the new set is not empty.
     * When the next turn is armed and the switch is off, the current words, the live flag, and the new-mood mark are cleared, and the method returns.
     * The arm stays set on that return.
     * The spent set and the stored line stay as this call already wrote them.
     * That return does not add, include, exclude, or disable.
     * Otherwise each remaining word is visited.
     * When the next turn is armed and the word is not yet an intent, the word is not added.
     * A live word in that case is remembered as fresh.
     * Any other word is added as an intent.
     * The mark steps below apply only to a word that was not skipped.
     * When the seat is live, an excluded intent is included and a disabled intent is enabled.
     * When the seat is quiet and the word was already an intent, the intent is disabled if the previous seat was live, or the intent is already disabled, or the intent is not excluded.
     * An intent that is already disabled stays disabled and is not excluded.
     * A painted intent that was excluded, was not previously live, and is not disabled is left excluded.
     * When the seat is quiet and this call added the word, the word is excluded.
     * When the next turn is armed, the seat is live, and a word was fresh, the new-mood mark is set.
     * When the next turn is armed, the seat is live, and nothing was fresh, the arm and the new-mood mark both clear.
     * When the next turn is not armed, the new-mood mark clears.
     * When the next turn is armed and the seat is not live, the arm and the new-mood mark are left as they stand.
     * Include and exclude speak.
     * The disabled mark does not speak.
     *
     * @param aims The aims are the mood words.
     * @param on The flag is true when the footer switch is on.
     * @param line The saved mood line.
     */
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
     * The arm is set.
     * The new-mood mark is cleared.
     * The words stay off the graph until the next turn.
     * The mood words, the spent set, the live flag, and the stored line stay.
     */
    public void armMoodTurn() {
        moodTurn = true;
        moodNew = false;
    }

    /**
     * The method reports mood words that the next turn still has to birth.
     *
     * @return True when those words are live and not yet intents.
     */
    public boolean moodNew() {
        return moodNew;
    }

    /**
     * The method clears the new-mood mark once every current mood word is an intent.
     * A mark that is already clear returns.
     * A birth that missed a word leaves the mark for the following turn.
     * The arm stays set on that return.
     * When every current mood word is an intent, the mark and the arm both clear.
     * The method does not add an intent.
     */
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
    public void ignoreMood() {
        moodAims.clear();
        moodSpent.clear();
        moodLive = false;
        moodLine = "";
        moodNew = false;
        moodTurn = false;
    }

    /**
     * The method reports whether a name is a current mood word.
     * A null name returns false.
     * The method does not require the name to be an intent.
     * The method does not read the live flag.
     * The mood-word set stays.
     *
     * @param id The intent name.
     * @return True when that name is a current mood word.
     */
    public boolean moodAim(String id) {
        return id != null && moodAims.contains(id);
    }

    /**
     * The method reports a mood word that has left the line.
     *
     * @param id The intent name.
     * @return True when that name left the mood line.
     */
    public boolean moodSpent(String id) {
        return id != null && moodSpent.contains(id);
    }

    /**
     * The method reports whether the mood directives are live.
     *
     * @return True when the switch is on and the line named at least one word.
     */
    public boolean moodLive() {
        return moodLive;
    }

    /**
     * The method returns the saved mood line.
     *
     * @return The return value is that line. It may be empty.
     */
    public String moodLine() {
        return moodLine;
    }

    /**
     * The method returns the current mood words.
     * The names are copied in first-seen order.
     * The mood-word set stays.
     *
     * @return The return value is those names, in first-seen order.
     */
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

    /**
     * The method strips edge punctuation from one mood token.
     * A null token returns an empty string.
     * Leading characters that are not letters or digits drop.
     * Trailing characters that are not letters or digits drop.
     * Characters in the middle stay, including punctuation.
     * The token is not put in lower case.
     * The argument is not changed.
     *
     * @param token The token from the mood line.
     * @return The return value is the stripped token, or empty when nothing remains.
     */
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
     * A mark that already matches returns.
     * Otherwise the excluded flag becomes the argument.
     * The other flags stay.
     *
     * @param id The intent name.
     * @param excluded The flag is the excluded mark.
     */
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
     * A mark that already matches returns.
     * Otherwise the disabled flag becomes the argument.
     * The excluded mark stays as it stands.
     * The other flags stay.
     *
     * @param id The intent name.
     * @param disabled The flag is the disabled mark.
     */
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
     * Demote, promote, split, and merge each use their own check.
     * Pin, reject, color, and exclude each require a seated intent.
     * Merge reads the other end.
     * A clear act returns null.
     * The sentence names the act and the reason.
     * An act outside that list returns null.
     * The graph stays.
     *
     * @param act The act is demote, promote, pin, reject, split, merge, color, or exclude.
     * @param name The name is the selected node.
     * @param other The other end is the second meat word. The other acts leave it unused.
     * @return The return value is the sentence, or null.
     */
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

    /**
     * The method names why demote cannot run.
     * The checks run in order, and the first refusal is the result.
     * A null id, or an id that is not an intent, uses the detail Demote acts on an intent.
     * A pinned intent uses the detail that the id is pinned.
     * A current mood word uses the detail that the id is a mood aim.
     * An intent that joins nothing is refused.
     * When it is the only intent, the detail says that the id is the only intent.
     * When another intent exists, the detail says that the id does not join another intent.
     * A joined intent returns null.
     * The graph stays.
     *
     * @param id The intent name.
     * @return The return value is the sentence, or null when demote can run.
     */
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

    /**
     * The method names why promote cannot run.
     * The checks run in order, and the first refusal is the result.
     * A non-null word that is tethered, or that has a link list, is treated as meat.
     * A pinned holder of that word returns the detail that the holder is pinned.
     * The holder is the first pinned intent in seat order whose meat contains the word, or else the first pinned link end.
     * A meat word with no pinned holder returns null.
     * A word that is not meat, and that is itself pinned, returns the detail that the word is pinned.
     * A word that is not meat, and that is already an intent, returns the detail that the word is already an intent.
     * A null word, or a word that is none of those, returns the detail that promote acts on a meat word.
     * The graph stays.
     *
     * @param word The word to promote.
     * @return The return value is the sentence, or null when promote can run.
     */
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

    /**
     * The method names why split cannot run.
     * A null word, or a word that is not tethered, returns the detail that split acts on a meat word.
     * A tethered word with no referent returns the detail that the word is not a shared referent.
     * A tethered word that has a referent returns null.
     * The method does not count the surfaces.
     * The graph stays.
     *
     * @param word The meat word.
     * @return The return value is the sentence, or null when split can run.
     */
    private String splitBlock(String word) {
        if (word == null || wordIntent.get(word) == null) {
            return refused("Split", "Split acts on a meat word.");
        }
        if (wordReferent.get(word) == null) {
            return refused("Split", word + " is not a shared referent.");
        }
        return null;
    }

    /**
     * The method names why merge cannot run.
     * A null first word, a null second word, an untethered first word, or an untethered second word returns the detail that merge acts on two meat words.
     * Two tethered words return null.
     * The method does not compare the two words.
     * The method does not read their referents.
     * The graph stays.
     *
     * @param first The first meat word.
     * @param second The second meat word.
     * @return The return value is the sentence, or null when merge can run.
     */
    private String mergeBlock(String first, String second) {
        if (first == null || second == null || wordIntent.get(first) == null || !wordIntent.containsKey(second)) {
            return refused("Merge", "Merge acts on two meat words.");
        }
        return null;
    }

    /**
     * The method names why pin, reject, color, or exclude cannot run.
     * A null id, or an id that is not an intent, returns the detail that the act acts on an intent.
     * The act name is the text passed in.
     * An intent returns null.
     * The graph stays.
     *
     * @param id The intent name.
     * @param act The act name written into the sentence.
     * @return The return value is the sentence, or null when the act can run.
     */
    private String intentAct(String id, String act) {
        if (id == null || !intents.containsKey(id)) {
            return refused(act, act + " acts on an intent.");
        }
        return null;
    }

    /**
     * The method finds a pinned intent that holds one word.
     * The intents are walked in seat order.
     * The first pinned intent whose meat contains the word is returned.
     * Otherwise the word link ends are walked in list order.
     * The first end that is pinned is returned.
     * A word with no pinned holder returns null.
     * A word with no link list skips that walk.
     * The maps stay.
     *
     * @param word The meat word.
     * @return The return value is that intent id, or null.
     */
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

    /**
     * The method builds the refusal sentence for one act.
     * The sentence is the act, then " is not possible. ", then the detail.
     * The method does not check the act or the detail for null.
     * The method is static, so no model is changed.
     *
     * @param act The act name.
     * @param detail The reason.
     * @return The return value is that sentence.
     */
    private static String refused(String act, String detail) {
        return act + " is not possible. " + detail;
    }

    /**
     * The method gives one meat word its own referent.
     * When the split is refused, the method returns false and the maps stay.
     * Otherwise the word is removed from its current referent.
     * A referent that loses its last surface is removed.
     * A new referent is stored under the word plus the suffix -referent.
     * That referent is tethered to the word's intent, and its only surface is the word.
     * A referent already stored under that id is replaced.
     * When the new id differs from the old id, the other surfaces stay on the old referent.
     * The word's referent tether points at the new referent.
     * The word's intent tether stays.
     * The method does not speak.
     *
     * @param word The meat word.
     * @return The return value is true when the new referent is stored.
     */
    public boolean split(String word) {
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

    /**
     * The method puts two meat words on one referent.
     * When the merge is refused, the method returns false and the maps stay.
     * The first word's referent is the target.
     * When the first word has no stored referent, a referent is created under the first word plus the suffix -referent.
     * A referent already stored under that created id is replaced.
     * That referent is tethered to the first word's intent, and the first word is a surface.
     * When the second word has a different referent and that referent is stored, the second word is removed from it.
     * A referent that loses its last surface is removed.
     * The second word is added to the target when the target does not already hold it.
     * The second word's referent tether points at the target.
     * The intent tethers stay.
     * The method does not speak.
     *
     * @param first The first meat word. Its referent is the target.
     * @param second The second meat word. It joins the target.
     * @return The return value is true when the second word is on the target.
     */
    public boolean merge(String first, String second) { // @aa-sdd PK-1491 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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
     * When block refuses the promote, the method returns false and the graph stays.
     * A word on a pinned intent stays meat.
     * The homes are the tether, when it is present and is not the word itself, then each link end that names some other intent and is not already listed.
     * The word is seated when that name is not already an intent.
     * An intent that already wears the name keeps its mark, its color, and its flags.
     * The new intent keeps the word's name.
     * The word leaves every other intent that held it.
     * The tether and the link list for that word are removed.
     * The meat edge leaves.
     * A name that already has edges keeps those edges.
     * In that case no contains edge is added, and the method returns true.
     * Otherwise each home that is still an intent contains the new intent when that contains edge is missing.
     * The method does not speak.
     *
     * @param word The word is the meat word.
     * @return The return value is true when the intent is seated.
     */
    public boolean promote(String word) { // @aa-sdd PK-1496 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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
     * When block refuses the demote, the method returns false and the graph stays.
     * The intent must already join another intent.
     * A pin stays an intent.
     * A mood aim stays an intent.
     * An unjoined intent stays an intent.
     * The joined intents, the meat, and the edges that touch this intent are collected before the drop.
     * The intent is dropped.
     * If the drop does not remove it, the method returns false and no meat is seated.
     * The name is then removed from every word-link list.
     * A link list with fewer than two ends left is removed.
     * The name becomes a meat word of every joined intent.
     * The meat already on this intent moves with that name.
     * A carried word that is still an intent is not seated as meat.
     * A carried word that equals the home is not seated on that home.
     * Each home writes the tether, so the stored tether is the last joined intent.
     * Each saved edge is written back when both ends are still nodes.
     * Evidence for this intent leaves with the drop and is not written back.
     * Referent surfaces for words tethered here leave with the drop and are not written back.
     * Carries stay.
     * The method does not speak.
     *
     * @param id The id is the intent.
     * @return The return value is true when the intent became meat.
     */
    public boolean demote(String id) { // @aa-sdd PK-1504 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md // @aa-sdd PK-1505 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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
        for (int i = 0; i < kept.size(); i++) {
            String[] edge = kept.get(i);
            seatEdge(edge[0], edge[1], edge[2]);
        }
        return true;
    }

    /**
     * The method names the other intents this intent joins.
     * The intent itself is skipped.
     * A relation in either direction counts.
     * The relations are supports, refines, contains, pulls against, sits, heads, founded, parent, and partner.
     * A shared referent counts.
     * A meat word linked to another intent counts.
     * The other intents are walked in seat order.
     * The maps stay.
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

    /**
     * The method reports a meat link between two intents.
     * A link from the first intent meat to the second counts.
     * A link from the second intent meat to the first counts.
     * The maps stay.
     *
     * @param id The first intent.
     * @param other The second intent.
     * @return The return value is true when either direction is linked.
     */
    private boolean linked(String id, String other) {
        return linkedFrom(id, other) || linkedFrom(other, id);
    }

    /**
     * The method reports a meat link from one intent to another.
     * Each meat word of the first intent is read in list order.
     * A word whose link ends contain the other intent counts.
     * A first intent with no such word returns false.
     * The maps stay.
     *
     * @param id The intent whose meat is read.
     * @param other The other intent.
     * @return The return value is true when one of those words links to the other intent.
     */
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
     * A missing intent returns.
     * A null word, an empty word, or a word equal to the intent id returns.
     * A word that is still an intent stays an intent.
     * The word stays one token.
     * A word that is not already on the list is appended.
     * The word tether becomes this intent, including when the word was already on the list.
     * The word is not removed from any other intent.
     * Referents, links, and edges stay.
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
     * A null from end, a null relation, a null to end, an empty from end, or an empty to end returns.
     * An end that is not a node returns.
     * Either end may be meat.
     * The same edge is stored once.
     * A new edge is appended.
     * The method does not create an intent.
     *
     * @param from The from end.
     * @param relation The relation name.
     * @param to The to end.
     */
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

    /**
     * The method copies the edges that touch one id.
     * An edge whose from end or to end equals the id is copied.
     * Each copy is the from end, the relation, and the to end.
     * The copies follow the edge list.
     * A null id matches nothing.
     * The edge list stays.
     *
     * @param id The intent or the word.
     * @return The return value is those copies.
     */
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

    /**
     * The method reports whether any edge touches one id.
     * An edge whose from end or to end equals the id counts.
     * A null id matches nothing.
     * The edge list stays.
     *
     * @param id The intent or the word.
     * @return The return value is true when one edge touches that id.
     */
    private boolean edgeTouches(String id) {
        for (int i = 0; i < edges.size(); i++) {
            Edge edge = edges.get(i);
            if (edge.from.equals(id) || edge.to.equals(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method takes one id off the word-link lists.
     * The link keys are walked from a copy, so removing a key does not skip a word.
     * A missing list is skipped.
     * The first occurrence of the id is removed from each list.
     * A list that has fewer than two ends left is removed with its word.
     * A list that still has two or more ends stays, even when the id remains in it.
     * The word-intent map and the edge list stay.
     *
     * @param id The intent that left.
     */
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

    /**
     * The method reports whether a press is down.
     * Pin reads the pinned flag.
     * Reject reads the rejected flag.
     * Any other act, including a null act, returns false.
     * The flags stay.
     *
     * @param id The intent name.
     * @param act The act is pin or reject.
     * @return The return value is true when that press is down.
     */
    public boolean pressed(String id, String act) {
        if ("pin".equals(act)) {
            return pinned(id);
        }
        if ("reject".equals(act)) {
            return rejected(id);
        }
        return false;
    }

    /**
     * The method quiets one intent.
     * A missing intent returns.
     * Otherwise the quiet flag becomes true.
     * The quiet-by-reject flag stays.
     * The quiet-word list stays.
     * The method does not speak.
     *
     * @param id The intent name.
     */
    public void retire(String id) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return;
        }
        intent.quiet = true;
    }

    /**
     * The method walks one intent as words, cards, and targets.
     * A missing intent returns an empty list.
     * Each meat word is added in list order.
     * After a word, each evidence card whose intent is this intent and whose word is that meat word is added.
     * Those cards follow the evidence list.
     * A repeated card is added again.
     * After the meat, each edge that leaves this intent adds its target.
     * An edge that only arrives here is not added.
     * Carries are not added.
     * The graph stays.
     *
     * @param intentId The intent name.
     * @return The return value is those steps.
     */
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

    /**
     * The method returns the intent a word is tethered to.
     * A word with no tether returns null.
     * A null word returns null.
     * The map stays.
     *
     * @param word The meat word.
     * @return The return value is that intent id, or null.
     */
    public String tether(String word) {
        return wordIntent.get(word);
    }

    /**
     * The method reports an intent that is still bare.
     * A missing intent returns false.
     * An intent that has meat returns false.
     * An edge that touches the intent returns false.
     * Evidence whose intent is this id returns false.
     * A carry whose aim is this id returns false.
     * A referent whose intent id is this id returns false.
     * Meat, an edge, evidence, a carry, or a referent means the ask has already related it.
     * The method does not read the mood-word set.
     * The graph stays.
     *
     * @param id The intent name.
     * @return True when that aim is an intent and still bare.
     */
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

    /**
     * The method clears the graph and seats the mood words again.
     * When the new-mood mark is set, each current mood word that is still a bare intent is remembered first.
     * The intent map, the referents, the word maps, the bindings, the edges, the evidence, the carries, and the quiet words are then cleared.
     * The mood words, the spent set, the live flag, the stored line, the arm, the new-mood mark, and the listener stay.
     * When the new-mood mark is set, only the remembered bare aims are seated again.
     * A mood word that was not bare is not seated again on that path.
     * A remembered aim is excluded when the seat is not live.
     * When the new-mood mark is clear, every current mood word is seated again.
     * That word is excluded when the seat is not live.
     * A new intent is marked stated, and a prior pin, color, or mark is not restored.
     * The method does not speak.
     */
    void vacant() {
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

    /**
     * The method sets the pin on one intent.
     * A missing intent returns.
     * Otherwise the pinned flag becomes the argument.
     * The method does not toggle.
     * The other flags stay.
     * The method does not speak.
     *
     * @param id The intent name.
     * @param pinned The flag is the pin.
     */
    void seatPinned(String id, boolean pinned) {
        Intent intent = intents.get(id);
        if (intent == null) {
            return;
        }
        intent.pinned = pinned;
    }

    /**
     * The method sets the reject mark on one intent.
     * A missing intent returns.
     * The rejected flag becomes the argument.
     * When the intent is rejected and already quiet, the quiet-by-reject flag is set.
     * When the intent is rejected and not quiet, the quiet-by-reject flag stays.
     * Clearing reject does not change quiet or quiet-by-reject.
     * The method does not force quiet on.
     * The method does not speak.
     *
     * @param id The intent name.
     * @param rejected The flag is the reject mark.
     */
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

    /**
     * The method returns the edges this model holds.
     * Each row is the from end, the relation, and the to end.
     * The rows are copied in edge-list order.
     * The edge list stays.
     *
     * @return The return value is those copies.
     */
    List<String[]> heldEdges() {
        List<String[]> rows = new ArrayList<String[]>();
        for (Edge edge : edges) {
            rows.add(new String[] {edge.from, edge.relation, edge.to});
        }
        return rows;
    }

    /**
     * The method returns the evidence this model holds.
     * Each row is the intent, the card, and the word.
     * The rows are copied in evidence-list order.
     * The evidence list stays.
     *
     * @return The return value is those copies.
     */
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
     * Each stored row is copied.
     * The rows follow the carry list.
     * The stored carries stay.
     *
     * @return The return value is those pairs.
     */
    List<String[]> heldCarries() {
        List<String[]> rows = new ArrayList<String[]>();
        for (int i = 0; i < carries.size(); i++) {
            String[] row = carries.get(i);
            rows.add(new String[] {row[0], row[1]});
        }
        return rows;
    }

    /**
     * The method reads one phrase onto one intent.
     * When replace is true, the meat list is cleared first.
     * A cleared word whose tether is this intent loses that tether.
     * Each cleared word is taken off the quiet-word list.
     * Referents, word links, bindings, edges, evidence, and carries stay through that clear.
     * A null or blank phrase returns after that clear.
     * When replace is false, the meat already on the intent stays.
     * The last meat word, when the list is not empty, is the word a mention can bind to.
     * The phrase is trimmed and split on whitespace.
     * A mention is it, that, or this, compared in lower case.
     * A mention binds to that last word when a last word exists, and the binding key is the lower-case mention.
     * The mention is not added as meat, and it does not become the last word.
     * A mention with no last word is dropped.
     * Glue is and, a, the, or then, compared in lower case, and glue is dropped.
     * Any other token is appended when the list does not already hold that spelling.
     * The token keeps its own spelling.
     * The token is tethered to this intent, including when it was already on the list, and it becomes the last word.
     * The other intents stay.
     *
     * @param intent The intent that receives the tokens.
     * @param phrase The phrase to read. It may be null.
     * @param replace True clears the meat before the phrase is read.
     */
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

    /**
     * The method tells the listener which cards changed for one intent.
     * A missing listener returns.
     * The cards are the ones this intent cites.
     * A card that another excluded intent also cites is skipped.
     * Each remaining card is passed to the listener with the mark.
     * The intent flags stay.
     * The evidence and the carries stay.
     *
     * @param intent The intent whose cards are noticed.
     * @param mark The mark is the notice text.
     */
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

    /**
     * The method collects the cards one intent cites.
     * Evidence is walked first.
     * A row counts when its intent is this intent, or when its word equals one meat word of this intent.
     * A null card is skipped.
     * A card already in the result is skipped.
     * Carries are walked next.
     * A carry counts when its aim is this intent.
     * A null carry card is skipped, and a card already chosen is skipped.
     * The evidence list and the carry list stay.
     *
     * @param intent The intent whose cards are collected.
     * @return The return value is those cards, evidence first.
     */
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

    /**
     * The method reports whether one evidence row names an intent.
     * A row whose intent equals this intent counts.
     * A row whose word equals one meat word of this intent counts.
     * The meat is walked in list order.
     * The row and the meat stay.
     *
     * @param intent The intent being named.
     * @param row The evidence row.
     * @return The return value is true when the row names that intent.
     */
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

    /**
     * The method reports whether another excluded intent cites one card.
     * The intents are walked in seat order.
     * This intent is skipped.
     * An intent that is not excluded is skipped.
     * The first other excluded intent whose cited cards contain the card returns true.
     * When none do, the method returns false.
     * The excluded flags stay.
     *
     * @param intent The intent that is speaking.
     * @param card The canvas card.
     * @return The return value is true when another excluded intent cites that card.
     */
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

    /**
     * The Intent type is one aim seated on this model.
     * It keeps the id, the meat words, the mark, the color, and the quiet, excluded, disabled, pinned, rejected, and quiet-by-reject flags.
     * The outer model owns the maps.
     * The type does not write those maps.
     */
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

        /**
         * The constructor stores the id and marks the intent stated.
         * The meat list starts empty.
         * The color stays unset.
         * The flags start clear.
         * The constructor does not register the intent in the outer map.
         *
         * @param id The intent name.
         */
        private Intent(String id) {
            this.id = id;
            this.mark = "stated";
        }
    }

    /**
     * The Referent type is one shared name on this model.
     * It keeps the referent id, the intent it is tethered to, and the surfaces.
     * The outer model owns the word maps.
     * The type does not write those maps.
     */
    private static final class Referent {
        private final String id;
        private String intentId;
        private final List<String> surfaces = new ArrayList<>();

        /**
         * The constructor stores the referent id and the intent id.
         * The surface list starts empty.
         * The constructor does not register the referent in the outer map.
         *
         * @param id The referent id.
         * @param intentId The intent this referent is tethered to.
         */
        private Referent(String id, String intentId) {
            this.id = id;
            this.intentId = intentId;
        }
    }

    /**
     * The Edge type is one directed relation.
     * It keeps the from end, the relation, and the to end.
     * The type does not append itself to the edge list.
     */
    private static final class Edge {
        private final String from;
        private final String relation;
        private final String to;

        /**
         * The constructor stores the from end, the relation, and the to end.
         * The strings are kept as passed.
         * The constructor does not append an edge.
         *
         * @param from The from end.
         * @param relation The relation name.
         * @param to The to end.
         */
        private Edge(String from, String relation, String to) {
            this.from = from;
            this.relation = relation;
            this.to = to;
        }
    }

    /**
     * The Evidence type is one citation.
     * It keeps the intent, the card, and the word.
     * The type does not append itself to the evidence list.
     */
    private static final class Evidence {
        private final String intent;
        private final String card;
        private final String word;

        /**
         * The constructor stores the intent, the card, and the word.
         * The strings are kept as passed.
         * The constructor does not append a row.
         *
         * @param intent The intent the row names.
         * @param card The canvas card.
         * @param word The word on that card.
         */
        private Evidence(String intent, String card, String word) {
            this.intent = intent;
            this.card = card;
            this.word = word;
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphModel.java 122026
 ****************************************************************************************/

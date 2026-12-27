//! One conversation graph. `GraphModel` keeps the intents, meat words, directed edges, referents, evidence, carries, loose edges, act rows, notices, and mood aims of that conversation.
//! A mutation changes those rows on the same instance. `mood_words` reads a mood line into aim words. `is_glue` matches the glue list. `name_uuid` turns bytes into a version-3 id.
//! Positions stay on the layout and on `graph_seat`. This module does not paint.

use super::notice::NoticeMark;

/// Glue words leave the graph.
const GLUE: &[&str] = &["and", "a", "the", "then"];

/// Directed relations. Pulls against has no return edge.
pub const RELATIONS: &[&str] = &[
    "supports",
    "refines",
    "contains",
    "pulls against",
    "sits",
    "heads",
    "founded",
    "parent",
    "partner",
];

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct MeatWord {
    pub word: String,
    pub referent: String,
}

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct IntentNode {
    pub name: String,
    /// `stated` or `inferred`. A new aim starts stated.
    pub mark: String,
    pub quiet: bool,
    /// Quiet that reject owns. Clearing that reject restores the previous loud mark.
    pub quiet_by_reject: bool,
    pub excluded: bool,
    pub disabled: bool,
    pub rejected: bool,
    pub pinned: bool,
    pub color: Option<String>,
    pub words: Vec<MeatWord>,
    /// `(relation, target)` directed away from this intent.
    pub edges: Vec<(String, String)>,
    pub evidence: Vec<(String, String)>,
}

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct StoredAct {
    pub act: String,
    pub node: String,
    pub word: String,
    pub other: String,
}

/// One conversation. A later update does not replace the instance.
#[derive(Clone, Debug)]
pub struct GraphModel {
    conversation: String,
    intents: Vec<IntentNode>,
    acts: Vec<StoredAct>,
    mood_aims: Vec<String>,
    mood_spent: Vec<String>,
    mood_live: bool,
    mood_line: String,
    /// A quiet Load armed the next live seat. The words wait for that turn.
    mood_turn: bool,
    /// The live words are not on the graph yet. The next turn births them.
    mood_new: bool,
    /// Word to the intent that holds it.
    word_intent: Vec<(String, String)>,
    /// Word to each other intent that also holds it.
    word_links: Vec<(String, String)>,
    /// Referent id, owning intent, surfaces.
    referents: Vec<(String, String, Vec<String>)>,
    word_referent: Vec<(String, String)>,
    /// Intent, card, word.
    evidence: Vec<(String, String, String)>,
    /// Intent, card.
    carries: Vec<(String, String)>,
    /// Edges whose source is no longer an intent.
    loose_edges: Vec<(String, String, String)>,
    /// Card id and the mark exclude or include spoke. Load and vacant leave this empty.
    notices: Vec<(String, NoticeMark)>,
    /// Lower-case mention to the meat word it names.
    bindings: Vec<(String, String)>,
    /// One number for this picture. A mutation takes the next number. A clone keeps the number it copied.
    edited: u64,
}

impl GraphModel {
    /// The `new` function builds an empty [`GraphModel`] for one conversation.
    /// `conversation` is stored with `Into<String>`. The intent, act, mood-aim, mood-spent, word, referent, evidence, carry, loose-edge, and notice lists start empty. `mood_live`, `mood_turn`, and `mood_new` start false. `mood_line` starts empty. `edited` is the number from `next_edit`.
    /// No other model is read. The new model is returned.
    pub fn new(conversation: impl Into<String>) -> Self {
        Self {
            conversation: conversation.into(),
            intents: Vec::new(),
            acts: Vec::new(),
            mood_aims: Vec::new(),
            mood_spent: Vec::new(),
            mood_live: false,
            mood_line: String::new(),
            mood_turn: false,
            mood_new: false,
            word_intent: Vec::new(),
            word_links: Vec::new(),
            referents: Vec::new(),
            word_referent: Vec::new(),
            evidence: Vec::new(),
            carries: Vec::new(),
            loose_edges: Vec::new(),
            notices: Vec::new(),
            bindings: Vec::new(),
            edited: next_edit(),
        }
    }

    /// The `edited` method returns the picture generation stored on this model.
    /// The field stamp reads this and does not walk the nodes. It reads `edited` and returns that `u64`. `self` is not changed.
    pub fn edited(&self) -> u64 {
        self.edited
    }

    /// The `touch` method stores the next picture number on this model.
    /// It sets `edited` to the value from `next_edit`. Every other field stays.
    fn touch(&mut self) {
        self.edited = next_edit();
    }

    /// The `conversation` method returns the stored conversation name.
    /// It reads `conversation` and returns that string. `self` is not changed.
    pub fn conversation(&self) -> &str {
        &self.conversation
    }

    /// The `bind_conversation` method names an empty conversation.
    /// The first login names an empty conversation. A named conversation stays.
    /// When `conversation` is empty and `name` is not empty, `conversation` becomes `name`. Any other case leaves `conversation` as it stands. The intents, the mood, the edges, and `edited` stay.
    pub fn bind_conversation(&mut self, name: &str) {
        if self.conversation.is_empty() && !name.is_empty() {
            self.conversation = name.to_string();
        }
    }

    /// The `intent_ids` method returns the intent names in stored order.
    /// It clones each intent's `name` into a new vector. `self` is not changed. The vector is returned.
    pub fn intent_ids(&self) -> Vec<String> {
        self.intents.iter().map(|n| n.name.clone()).collect()
    }

    /// The `intent_count` method returns how many intents are stored.
    /// It reads the length of `intents`. `self` is not changed. That length is returned.
    pub fn intent_count(&self) -> usize {
        self.intents.len()
    }

    /// The `bare_aim` method reports whether `id` is still a bare intent.
    /// A mood aim that is still a bare intent.
    /// Meat, an edge, evidence, a carry, or a referent means the ask has already related it.
    /// A missing intent returns false. Words, edges, or evidence on that intent return false. A held edge whose source or target is `id` returns false. An evidence row or a carry row whose aim is `id` returns false. A referent row whose owning intent is `id` returns false. Any other stored intent returns true. `self` is not changed.
    pub fn bare_aim(&self, id: &str) -> bool {
        let Some(node) = self.intent(id) else {
            return false;
        };
        if !node.words.is_empty() || !node.edges.is_empty() || !node.evidence.is_empty() {
            return false;
        }
        if self
            .held_edges()
            .iter()
            .any(|(from, _, to)| from == id || to == id)
        {
            return false;
        }
        if self.evidence_rows().iter().any(|(aim, _, _)| aim == id) {
            return false;
        }
        if self.carry_rows().iter().any(|(aim, _)| aim == id) {
            return false;
        }
        if self.referent_rows().iter().any(|(_, intent, _)| intent == id) {
            return false;
        }
        true
    }

    /// The `vacant` method clears the picture and seats the mood aims again.
    /// LOAD clears the intents. Pins on those intents leave with them.
    /// The mood line stays. Its aims return as intents. No onset edge is seated.
    /// A new mood keeps each aim that was still a bare intent. An unborn aim stays off.
    /// It advances `edited`. It copies `mood_aims` and reads `mood_live`. When `mood_new` is set, each aim that `bare_aim` accepts is kept aside. It then clears intents, acts, word maps, referents, evidence, carries, and loose edges. Notices, the conversation, the mood line, the mood lists, and the mood flags stay. When `mood_new` is set, it adds each kept aim, excludes that aim when the mood is quiet, and returns. Otherwise it adds every copied aim and excludes each one when the mood is quiet.
    pub fn vacant(&mut self) {
        self.touch();
        let aims = self.mood_aims.clone();
        let live = self.mood_live;
        let mut seated = Vec::new();
        if self.mood_new {
            for aim in &aims {
                if self.bare_aim(aim) {
                    seated.push(aim.clone());
                }
            }
        }
        self.intents.clear();
        self.acts.clear();
        self.word_intent.clear();
        self.word_links.clear();
        self.referents.clear();
        self.word_referent.clear();
        self.evidence.clear();
        self.carries.clear();
        self.loose_edges.clear();
        self.bindings.clear();
        if self.mood_new {
            for aim in &seated {
                self.add_intent(aim);
                if !live {
                    self.set_excluded(aim, true);
                }
            }
            return;
        }
        for aim in &aims {
            self.add_intent(aim);
            if !live {
                self.set_excluded(aim, true);
            }
        }
    }

    /// The `set_quiet` method stores the quiet flag on the intent named `name`.
    /// It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves every flag. A stored intent stores the `quiet` argument. Clearing quiet also clears `quiet_by_reject`. Setting quiet leaves `quiet_by_reject` as it stands. The method returns true. The rejected flag and the other intents stay.
    pub fn set_quiet(&mut self, name: &str, quiet: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.quiet = quiet;
        if !quiet {
            node.quiet_by_reject = false;
        }
        true
    }

    /// The `has_intent` method reports whether an intent is named `name`.
    /// It returns true when some stored intent has that name. It returns false otherwise. `self` is not changed.
    pub fn has_intent(&self, name: &str) -> bool {
        self.intents.iter().any(|n| n.name == name)
    }

    /// The `intent` method returns the stored intent named `name`.
    /// It returns that node when the name matches. A missing name returns `None`. `self` is not changed.
    pub fn intent(&self, name: &str) -> Option<&IntentNode> {
        self.intents.iter().find(|n| n.name == name)
    }

    /// The `intent_mut` method returns the stored intent named `name` for change.
    /// It advances `edited` before the lookup, including when `name` is missing. It returns that node when the name matches. A missing name returns `None`. Every field other than `edited` stays until the caller writes the node.
    pub fn intent_mut(&mut self, name: &str) -> Option<&mut IntentNode> {
        self.touch();
        self.intents.iter_mut().find(|n| n.name == name)
    }

    /// The `add_intent` method adds an intent named `name`.
    /// Adds an intent. A second call with the same name keeps the first node.
    /// An empty `name`, or a name already stored, returns false and leaves the model. Any other name appends an intent whose mark is `stated`, whose flags are clear, whose color is absent, and whose word, edge, and evidence lists are empty. It then advances `edited` and returns true. The older intents stay.
    pub fn add_intent(&mut self, name: &str) -> bool {
        if name.is_empty() || self.has_intent(name) {
            return false;
        }
        self.intents.push(IntentNode {
            name: name.to_string(),
            mark: "stated".to_string(),
            quiet: false,
            quiet_by_reject: false,
            excluded: false,
            disabled: false,
            rejected: false,
            pinned: false,
            color: None,
            words: Vec::new(),
            edges: Vec::new(),
            evidence: Vec::new(),
        });
        self.touch();
        true
    }

    /// The `drop_intent` method removes the intent named `name` when it is not pinned.
    /// A pinned intent stays. The method returns false and leaves the graph.
    /// A missing name returns false and does not advance `edited`. A pinned intent returns false and does not advance `edited`. Any other name drops that intent, advances `edited`, and returns true. Edges on other intents, word maps, evidence, and carries stay.
    pub fn drop_intent(&mut self, name: &str) -> bool {
        let Some(node) = self.intent(name) else {
            return false;
        };
        if node.pinned {
            return false;
        }
        self.intents.retain(|n| n.name != name);
        self.touch();
        true
    }

    /// The `relate` method appends edges from `from` to each intent in `targets`.
    /// An empty `relation` returns and leaves the model. A `from` that is not an intent returns and leaves the model.
    /// A target that is not an intent is skipped. A target that is an intent is appended, including when that pair is already stored.
    /// The relation is not checked against [`RELATIONS`]. A return `pulls against` is appended when the caller names it.
    /// The lookup of the kept targets happens before `intent_mut`. `edited` advances when `from` is an intent.
    pub fn relate(&mut self, relation: &str, from: &str, targets: &[&str]) {
        if relation.is_empty() || !self.has_intent(from) {
            return;
        }
        let kept: Vec<String> = targets
            .iter()
            .filter(|target| self.has_intent(target))
            .map(|target| (*target).to_string())
            .collect();
        let Some(node) = self.intent_mut(from) else {
            return;
        };
        for target in kept {
            node.edges.push((relation.to_string(), target));
        }
    }

    /// The `add_edge` method stores one directed edge from `from` to `to`.
    /// `relation` must be one of [`RELATIONS`], and both `from` and `to` must be intents. Any other call returns false and leaves the model. A `pulls against` edge whose opposite is already stored does not return at that check. The lookup of `from` advances `edited`. The same relation and target already on `from` returns false and adds nothing. Any other pair appends `(relation, to)` on `from` and returns true. No reverse edge is added.
    pub fn add_edge(&mut self, from: &str, relation: &str, to: &str) -> bool {
        if !RELATIONS.contains(&relation) || !self.has_intent(from) || !self.has_intent(to) {
            return false;
        }
        if relation == "pulls against" && self.targets(to, relation).iter().any(|n| n == from) {
            // The model does not add a return edge. A pulls-against the other way is a second fact
            // only when the caller names it. This guard blocks the automatic return.
        }
        let node = self.intent_mut(from).unwrap();
        if node.edges.iter().any(|(r, t)| r == relation && t == to) {
            return false;
        }
        node.edges.push((relation.to_string(), to.to_string()));
        true
    }

    /// The `targets` method returns the targets of one relation on `from`.
    /// It clones each target whose stored relation equals `relation`. A missing `from` returns an empty vector. `self` is not changed.
    pub fn targets(&self, from: &str, relation: &str) -> Vec<String> {
        self.intent(from)
            .map(|n| {
                n.edges
                    .iter()
                    .filter(|(r, _)| r == relation)
                    .map(|(_, t)| t.clone())
                    .collect()
            })
            .unwrap_or_default()
    }

    /// The `take_words` method reads `phrase` onto `intent` and keeps the meat already there.
    /// A missing intent returns. A blank phrase adds nothing. Glue is dropped. A mention binds to the previous meat and is not stored.
    /// Any other token is appended once, in its own spelling, and tethered. A word that already has a referent keeps that referent.
    /// A new token stores `name_uuid` of the intent, a newline, and the word on the meat row. The referent map stays.
    pub fn take_words(&mut self, intent: &str, phrase: &str) {
        self.read_words(intent, phrase, false);
    }

    /// The `rewrite_meat` method replaces the meat of `intent` with `phrase`.
    /// A missing intent returns. The meat list is cleared first. A cleared word tethered to this intent loses that tether.
    /// Referents, word links, bindings, edges, evidence, and carries stay through that clear.
    /// A blank phrase leaves the meat empty. Any other phrase is read onto the cleared intent.
    /// A word that already had a meat referent keeps that referent. A new token stores `name_uuid` on the meat row.
    pub fn rewrite_meat(&mut self, intent: &str, phrase: &str) {
        self.read_words(intent, phrase, true);
    }

    /// The `meat_words` method returns the meat words of `intent` in stored order.
    /// A missing intent returns an empty vector. The intent stays.
    pub fn meat_words(&self, intent: &str) -> Vec<String> {
        self.intent(intent)
            .map(|node| node.words.iter().map(|meat| meat.word.clone()).collect())
            .unwrap_or_default()
    }

    /// The `binding` method returns the meat word bound to `mention`.
    /// The key is the lower-case mention. A mention that was never bound returns `None`. The map stays.
    pub fn binding(&self, mention: &str) -> Option<&str> {
        let key = mention.to_lowercase();
        self.bindings
            .iter()
            .find(|(held, _)| held == &key)
            .map(|(_, word)| word.as_str())
    }

    /// The `drop_card_carries` method removes carry rows whose card is `card`.
    /// A card that is not carried returns false and does not advance `edited`.
    /// A card that is carried is removed, `edited` advances, and the method returns true. Intents stay.
    pub fn drop_card_carries(&mut self, card: &str) -> bool {
        let before = self.carries.len();
        self.carries.retain(|(_, held)| held != card);
        if self.carries.len() == before {
            return false;
        }
        self.touch();
        true
    }

    /// The `read_words` method reads `phrase` onto `intent`.
    /// When `replace` is set, the meat list is cleared first and a tether to this intent is dropped for each cleared word.
    /// A blank phrase returns after that clear. The last meat word is the word a mention can bind to.
    /// A mention is `it`, `that`, or `this` in lower case. It binds to that last word when one exists, and it does not become the last word.
    /// Glue is `and`, `a`, `the`, or `then` in lower case, and glue does not become the last word.
    /// Any other token is appended when the list does not already hold that spelling. The token keeps its spelling.
    /// A token that already had a meat referent on this intent keeps it. A new token stores `name_uuid` on the meat row and does not write the referent map.
    /// The token is tethered, including when it was already on the list, and it becomes the last word.
    fn read_words(&mut self, intent: &str, phrase: &str, replace: bool) {
        if !self.has_intent(intent) {
            return;
        }
        let prior: Vec<(String, String)> = self
            .intent(intent)
            .map(|node| {
                node.words
                    .iter()
                    .map(|meat| (meat.word.clone(), meat.referent.clone()))
                    .collect()
            })
            .unwrap_or_default();
        if replace {
            let words: Vec<String> = prior.iter().map(|(word, _)| word.clone()).collect();
            if let Some(node) = self.intent_mut(intent) {
                node.words.clear();
            }
            for word in &words {
                self.word_intent
                    .retain(|(held, owner)| held != word || owner != intent);
            }
        }
        if phrase.trim().is_empty() {
            return;
        }
        let mut last = if replace {
            None
        } else {
            self.intent(intent)
                .and_then(|node| node.words.last().map(|meat| meat.word.clone()))
        };
        for token in phrase.trim().split_whitespace() {
            let lower = token.to_lowercase();
            if matches!(lower.as_str(), "it" | "that" | "this") {
                if let Some(bound) = last.clone() {
                    if let Some(pair) = self.bindings.iter_mut().find(|(key, _)| key == &lower) {
                        pair.1 = bound;
                    } else {
                        self.bindings.push((lower, bound));
                    }
                }
                continue;
            }
            if is_glue(&lower) {
                continue;
            }
            let already = self
                .intent(intent)
                .is_some_and(|node| node.words.iter().any(|meat| meat.word == token));
            if !already {
                let referent = prior
                    .iter()
                    .find(|(word, _)| word == token)
                    .map(|(_, id)| id.clone())
                    .unwrap_or_else(|| name_uuid(format!("{intent}\n{token}").as_bytes()));
                if let Some(node) = self.intent_mut(intent) {
                    node.words.push(MeatWord {
                        word: token.to_string(),
                        referent,
                    });
                }
            }
            self.tether_word(token, intent);
            last = Some(token.to_string());
        }
    }

    /// The `add_word` method stores `word` as meat on `intent`.
    /// Glue, or a missing intent, returns false and leaves the model. A word already on that intent is tethered to `intent` and the method returns false. Any other word builds a referent with `name_uuid` from `intent`, a newline, and `word`, appends that meat, tethers the word to `intent`, and returns true. Other meat on the intent stays.
    pub fn add_word(&mut self, intent: &str, word: &str) -> bool {
        if is_glue(word) || !self.has_intent(intent) {
            return false;
        }
        let already = self
            .intent(intent)
            .is_some_and(|node| node.words.iter().any(|meat| meat.word == word));
        if already {
            self.tether_word(word, intent);
            return false;
        }
        let referent = name_uuid(format!("{intent}\n{word}").as_bytes());
        self.intent_mut(intent).unwrap().words.push(MeatWord {
            word: word.to_string(),
            referent,
        });
        self.tether_word(word, intent);
        true
    }

    /// The `tether` method returns the intent that holds `word`.
    /// The intent that holds this meat word. It reads `word_intent` and returns that intent. A word with no row returns `None`. `self` is not changed.
    pub fn tether(&self, word: &str) -> Option<&str> {
        self.word_intent
            .iter()
            .find(|(held, _)| held == word)
            .map(|(_, intent)| intent.as_str())
    }

    /// The `link_word` method keeps a line from `word` to `first` and to `second`.
    /// Both intents keep a line to this word. It calls `push_link` for `first`, then for `second`. A pair that is already stored is not pushed again. The intent list is not changed.
    pub fn link_word(&mut self, word: &str, first: &str, second: &str) {
        self.push_link(word, first);
        self.push_link(word, second);
    }

    /// The `word_edges` method returns the intents linked from `word`.
    /// It clones each end in `word_links` whose word equals `word`, in stored order. A word with no links returns an empty vector. `self` is not changed.
    pub fn word_edges(&self, word: &str) -> Vec<String> {
        self.word_links
            .iter()
            .filter(|(held, _)| held == word)
            .map(|(_, end)| end.clone())
            .collect()
    }

    /// The `referent` method stores one referent and seats each surface on `intent_id`.
    /// One referent. The surfaces become meat on that intent.
    /// An empty `referent_id`, or a missing intent, returns and leaves the model. Otherwise it advances `edited`. An existing row for `referent_id` takes `intent_id` as its owner. A new row starts with that owner and no surfaces. Each empty entry in `surfaces` is skipped. Each other surface is added to the row when it is not already there, `word_referent` points that surface at `referent_id`, the surface is tethered to `intent_id`, and `add_word` is called. When that intent holds the surface, its meat referent becomes `referent_id`. Other referent rows stay.
    pub fn referent(&mut self, referent_id: &str, intent_id: &str, surfaces: &[&str]) {
        if referent_id.is_empty() || !self.has_intent(intent_id) {
            return;
        }
        self.touch();
        if let Some(row) = self.referents.iter_mut().find(|row| row.0 == referent_id) {
            row.1 = intent_id.to_string();
        } else {
            self.referents
                .push((referent_id.to_string(), intent_id.to_string(), Vec::new()));
        }
        for surface in surfaces {
            if surface.is_empty() {
                continue;
            }
            if let Some(row) = self.referents.iter_mut().find(|row| row.0 == referent_id) {
                if !row.2.iter().any(|kept| kept == surface) {
                    row.2.push((*surface).to_string());
                }
            }
            if let Some(pair) = self.word_referent.iter_mut().find(|(word, _)| word == surface) {
                pair.1 = referent_id.to_string();
            } else {
                self.word_referent
                    .push(((*surface).to_string(), referent_id.to_string()));
            }
            self.tether_word(surface, intent_id);
            let _ = self.add_word(intent_id, surface);
            if let Some(node) = self.intent_mut(intent_id) {
                if let Some(meat) = node.words.iter_mut().find(|meat| meat.word == *surface) {
                    meat.referent = referent_id.to_string();
                }
            }
        }
    }

    /// The `referent_of` method returns the referent id stored for `word`.
    /// It reads `word_referent` and returns that id. A word with no row returns `None`. `self` is not changed.
    pub fn referent_of(&self, word: &str) -> Option<&str> {
        self.word_referent
            .iter()
            .find(|(held, _)| held == word)
            .map(|(_, id)| id.as_str())
    }

    /// The `referent_mates` method returns other intents that share a multi-surface referent with `intent_id`.
    /// Other intents that share a referent of at least two surfaces.
    /// A missing intent returns an empty vector. Each referent with fewer than two surfaces is skipped. A surface tethered to `intent_id` marks the row as present. Each other tethered surface whose intent exists is kept once. Those other intents are appended when the row is present. `self` is not changed. The vector is returned.
    pub fn referent_mates(&self, intent_id: &str) -> Vec<String> {
        let mut mates = Vec::new();
        if !self.has_intent(intent_id) {
            return mates;
        }
        for (_, _, surfaces) in &self.referents {
            if surfaces.len() < 2 {
                continue;
            }
            let mut here = false;
            let mut others = Vec::new();
            for surface in surfaces {
                if self.tether(surface) == Some(intent_id) {
                    here = true;
                } else if let Some(other) = self.tether(surface) {
                    if self.has_intent(other) && !others.iter().any(|kept: &String| kept == other) {
                        others.push(other.to_string());
                    }
                }
            }
            if here {
                for other in others {
                    if !mates.iter().any(|kept| kept == &other) {
                        mates.push(other);
                    }
                }
            }
        }
        mates
    }

    /// The `referent_surface` method reports a surface that shares a referent with meat on `focus_id`.
    /// A surface that shares a referent with a word on the focused intent.
    /// A word already on that intent stays with the meat list.
    /// A `word` with no referent returns false. A missing referent row returns false. A row with fewer than two surfaces, or a row that does not list `word`, returns false. A word tethered to `focus_id` returns false. Any other row returns true when one of its surfaces is tethered to `focus_id`. `self` is not changed.
    pub fn referent_surface(&self, focus_id: &str, word: &str) -> bool {
        let Some(referent_id) = self.referent_of(word) else {
            return false;
        };
        let Some((_, _, surfaces)) = self.referents.iter().find(|row| row.0 == referent_id) else {
            return false;
        };
        if surfaces.len() < 2 || !surfaces.iter().any(|held| held == word) {
            return false;
        }
        if self.tether(word) == Some(focus_id) {
            return false;
        }
        surfaces.iter().any(|surface| self.tether(surface) == Some(focus_id))
    }

    /// The `shown` method reports whether the picture draws `id`.
    /// The closer picture draws this id. An open picture draws every id.
    /// A missing `focus` returns true. An `id` equal to `focus` returns true. An intent returns true when `door` joins it to `focus` or `referent_mates` of `focus` names it, and false otherwise. Meat of `focus` whose word is `id` returns true. Any other id returns the result of `referent_surface`. `self` is not changed.
    pub fn shown(&self, focus: Option<&str>, id: &str) -> bool {
        let Some(focus) = focus else {
            return true;
        };
        if id == focus {
            return true;
        }
        if self.has_intent(id) {
            return self.door(focus, id) || self.referent_mates(focus).iter().any(|mate| mate == id);
        }
        if self
            .intent(focus)
            .is_some_and(|node| node.words.iter().any(|meat| meat.word == id))
        {
            return true;
        }
        self.referent_surface(focus, id)
    }

    /// The `door` method reports whether `id` joins `focus`.
    /// An intent joined either way, or named by a meat word of the focus.
    /// Each relation in [`RELATIONS`] returns true when `focus` targets `id` or `id` targets `focus`. A missing `focus` then returns false. Meat on `focus` returns true when one word link names `id`. Any other pair returns false. `self` is not changed.
    fn door(&self, focus: &str, id: &str) -> bool {
        for relation in RELATIONS {
            if self.targets(focus, relation).iter().any(|end| end == id) {
                return true;
            }
            if self.targets(id, relation).iter().any(|end| end == focus) {
                return true;
            }
        }
        let Some(node) = self.intent(focus) else {
            return false;
        };
        node.words
            .iter()
            .any(|meat| self.word_edges(&meat.word).iter().any(|end| end == id))
    }

    /// The `evidence` method stores one evidence row for `intent_id`, `card_id`, and `word`.
    /// A missing intent, an empty `card_id`, or an empty `word` returns and leaves the model. A row that already holds that triple returns and leaves the model. Any other triple is appended. `edited` stays. The older rows stay.
    pub fn evidence(&mut self, intent_id: &str, card_id: &str, word: &str) {
        if !self.has_intent(intent_id) || card_id.is_empty() || word.is_empty() {
            return;
        }
        if self
            .evidence
            .iter()
            .any(|(intent, card, held)| intent == intent_id && card == card_id && held == word)
        {
            return;
        }
        self.evidence
            .push((intent_id.to_string(), card_id.to_string(), word.to_string()));
    }

    /// The `carry` method stores one carry row for `intent_id` and `card_id`.
    /// A missing intent, or an empty `card_id`, returns and leaves the model. A row that already holds that pair returns and leaves the model. Any other pair is appended. `edited` stays. The older rows stay.
    pub fn carry(&mut self, intent_id: &str, card_id: &str) {
        if !self.has_intent(intent_id) || card_id.is_empty() {
            return;
        }
        if self
            .carries
            .iter()
            .any(|(intent, card)| intent == intent_id && card == card_id)
        {
            return;
        }
        self.carries
            .push((intent_id.to_string(), card_id.to_string()));
    }

    /// The `referenced_cards` method returns the canvas cards `name` cites.
    /// The canvas cards this intent cites.
    /// A card in the evidence is cited when the row names this intent or one of its meat words.
    /// A card in the carries is cited when the row names this intent.
    /// The same card is returned once. Evidence comes first.
    /// A name that is not an intent returns an empty list.
    /// `self` is not changed.
    pub fn referenced_cards(&self, name: &str) -> Vec<String> {
        let Some(node) = self.intent(name) else {
            return Vec::new();
        };
        let mut cards = Vec::new();
        for (intent, card, word) in &self.evidence {
            let named = intent == name || node.words.iter().any(|meat| meat.word == *word);
            if !named || cards.iter().any(|held| held == card) {
                continue;
            }
            cards.push(card.clone());
        }
        for (intent, card) in &self.carries {
            if intent != name || cards.iter().any(|held| held == card) {
                continue;
            }
            cards.push(card.clone());
        }
        cards
    }

    /// The `held_edges` method returns every stored edge.
    /// Every stored edge. A loose edge is one whose source is meat.
    /// It clones `loose_edges` first. It then appends each intent edge as the intent name, the relation, and the target. `self` is not changed. That vector is returned.
    pub fn held_edges(&self) -> Vec<(String, String, String)> {
        let mut rows = self.loose_edges.clone();
        for node in &self.intents {
            for (relation, target) in &node.edges {
                rows.push((node.name.clone(), relation.clone(), target.clone()));
            }
        }
        rows
    }

    /// The `evidence_rows` method returns a clone of the evidence rows.
    /// Each row is the intent, the card, and the word. `self` is not changed. The clone is returned.
    pub fn evidence_rows(&self) -> Vec<(String, String, String)> {
        self.evidence.clone()
    }

    /// The `carry_rows` method returns a clone of the carry rows.
    /// Each row is the intent and the card. `self` is not changed. The clone is returned.
    pub fn carry_rows(&self) -> Vec<(String, String)> {
        self.carries.clone()
    }

    /// The `referent_rows` method returns a clone of the referent rows.
    /// Each row is the referent id, the owning intent, and the surfaces. `self` is not changed. The clone is returned.
    pub fn referent_rows(&self) -> Vec<(String, String, Vec<String>)> {
        self.referents.clone()
    }

    /// The `seat_edge` method stores an edge from `from` to `to` that may name meat.
    /// An edge whose source may be meat. Either end may be meat.
    /// Two intents use [`add_edge`]. A meat end is kept as a loose edge.
    /// An empty `from`, `to`, or `relation` returns and leaves the model. When both ends are intents, it calls `add_edge` and returns. When either end is not a node, it returns and leaves the model. An intent source that already targets `to` with `relation` returns. A loose triple that is already stored returns. Any other triple is appended to `loose_edges` and `edited` advances.
    pub fn seat_edge(&mut self, from: &str, relation: &str, to: &str) {
        if from.is_empty() || to.is_empty() || relation.is_empty() {
            return;
        }
        if self.has_intent(from) && self.has_intent(to) {
            let _ = self.add_edge(from, relation, to);
            return;
        }
        if !self.is_node(from) || !self.is_node(to) {
            return;
        }
        if self.has_intent(from) && self.targets(from, relation).iter().any(|end| end == to) {
            return;
        }
        if self
            .loose_edges
            .iter()
            .any(|(held, rel, target)| held == from && rel == relation && target == to)
        {
            return;
        }
        self.loose_edges
            .push((from.to_string(), relation.to_string(), to.to_string()));
        self.touch();
    }

    /// The `tether_word` method records that `intent` holds `word`.
    /// It advances `edited`. An existing `word_intent` row for `word` takes `intent`. A new row is appended otherwise. The other rows stay.
    fn tether_word(&mut self, word: &str, intent: &str) {
        self.touch();
        if let Some(pair) = self.word_intent.iter_mut().find(|(held, _)| held == word) {
            pair.1 = intent.to_string();
        } else {
            self.word_intent.push((word.to_string(), intent.to_string()));
        }
    }

    /// The `push_link` method records a link from `word` to `end`.
    /// A pair that is already stored returns and leaves the model. A new pair is appended and `edited` advances. The other links stay.
    fn push_link(&mut self, word: &str, end: &str) {
        if self
            .word_links
            .iter()
            .any(|(held, intent)| held == word && intent == end)
        {
            return;
        }
        self.word_links.push((word.to_string(), end.to_string()));
        self.touch();
    }

    /// The `merge_words` method gives `right` the referent already stored on `left`.
    /// Two surface words stay one referent on the same intent.
    /// It asks `intent_mut` for `intent`, which advances `edited` even when the name is missing. A missing intent returns false. A missing `left` word returns false. A missing `right` word returns false. Otherwise `right` stores the referent copied from `left`, and the method returns true. The referent rows and `left` stay.
    pub fn merge_words(&mut self, intent: &str, left: &str, right: &str) -> bool {
        let Some(node) = self.intent_mut(intent) else {
            return false;
        };
        let Some(referent) = node.words.iter().find(|w| w.word == left).map(|w| w.referent.clone()) else {
            return false;
        };
        let Some(other) = node.words.iter_mut().find(|w| w.word == right) else {
            return false;
        };
        other.referent = referent;
        true
    }

    /// The `block` method returns the sentence that blocks one act.
    /// The sentence that blocks one act. A clear act returns none.
    /// `demote` uses `demote_block` on `name`. `promote` uses `promote_block` on `name`. `pin`, `reject`, `color`, and `exclude` use `intent_act` on `name`. `split` uses `split_block` on `name`. `merge` uses `merge_block` on `name` and `other`. Any other `act` returns `None`. `self` is not changed.
    pub fn block(&self, act: &str, name: Option<&str>, other: Option<&str>) -> Option<String> {
        match act {
            "demote" => self.demote_block(name),
            "promote" => self.promote_block(name),
            "pin" => self.intent_act(name, "Pin"),
            "reject" => self.intent_act(name, "Reject"),
            "split" => self.split_block(name),
            "merge" => self.merge_block(name, other),
            "color" => self.intent_act(name, "Color"),
            "exclude" => self.intent_act(name, "Exclude"),
            _ => None,
        }
    }

    /// The `refused` function builds the sentence for a blocked act.
    /// It returns `act`, the words ` is not possible. `, and `detail`. No model is read.
    fn refused(act: &str, detail: &str) -> String {
        format!("{act} is not possible. {detail}")
    }

    /// The `intent_act` method returns a block sentence unless `id` is an intent.
    /// A `Some` id that `has_intent` accepts returns `None`. Any other `id` returns the sentence from `refused` for `act` saying that `act` acts on an intent. `self` is not changed.
    fn intent_act(&self, id: Option<&str>, act: &str) -> Option<String> {
        match id {
            Some(id) if self.has_intent(id) => None,
            _ => Some(Self::refused(act, &format!("{act} acts on an intent."))),
        }
    }

    /// The `demote_block` method returns the sentence that blocks demote of `id`.
    /// A missing intent returns the sentence that demote acts on an intent. A pinned intent returns the sentence that `id` is pinned. A mood aim returns the sentence that `id` is a mood aim. An intent that joins nothing returns the only-intent sentence when fewer than two intents are stored, and otherwise the sentence that `id` does not join another intent. A joined intent returns `None`. `self` is not changed.
    fn demote_block(&self, id: Option<&str>) -> Option<String> {
        let Some(id) = id.filter(|id| self.has_intent(id)) else {
            return Some(Self::refused("Demote", "Demote acts on an intent."));
        };
        if self.pinned(id) {
            return Some(Self::refused("Demote", &format!("{id} is pinned.")));
        }
        if self.mood_aim(id) {
            return Some(Self::refused("Demote", &format!("{id} is a mood aim.")));
        }
        if self.joined(id).is_empty() {
            if self.intent_count() < 2 {
                return Some(Self::refused("Demote", &format!("{id} is the only intent.")));
            }
            return Some(Self::refused(
                "Demote",
                &format!("{id} does not join another intent."),
            ));
        }
        None
    }

    /// The `promote_block` method returns the sentence that blocks promote of `word`.
    /// A missing `word` is read as empty. Meat whose pinned holder exists returns the sentence that the holder is pinned. Other meat returns `None`. A pinned `word` returns the sentence that it is pinned. An intent returns the sentence that it is already an intent. Any other word returns the sentence that promote acts on a meat word. `self` is not changed.
    fn promote_block(&self, word: Option<&str>) -> Option<String> {
        let word = word.unwrap_or("");
        if self.is_meat(word) {
            if let Some(home) = self.pinned_holder(word) {
                return Some(Self::refused("Promote", &format!("{home} is pinned.")));
            }
            return None;
        }
        if self.pinned(word) {
            return Some(Self::refused("Promote", &format!("{word} is pinned.")));
        }
        if self.has_intent(word) {
            return Some(Self::refused("Promote", &format!("{word} is already an intent.")));
        }
        Some(Self::refused("Promote", "Promote acts on a meat word."))
    }

    /// The `split_block` method returns the sentence that blocks split of `word`.
    /// A missing word, or a word that is not meat, returns the sentence that split acts on a meat word. Meat with no referent returns the sentence that `word` is not a shared referent. Other meat returns `None`. `self` is not changed.
    fn split_block(&self, word: Option<&str>) -> Option<String> {
        let Some(word) = word.filter(|word| self.is_meat(word)) else {
            return Some(Self::refused("Split", "Split acts on a meat word."));
        };
        if self.meat_referent(word).is_none() {
            return Some(Self::refused("Split", &format!("{word} is not a shared referent.")));
        }
        None
    }

    /// The `merge_block` method returns the sentence that blocks merge of `first` and `second`.
    /// Both values must be meat. That pair returns `None`. Any other pair returns the sentence that merge acts on two meat words. `self` is not changed.
    fn merge_block(&self, first: Option<&str>, second: Option<&str>) -> Option<String> {
        match (first, second) {
            (Some(first), Some(second)) if self.is_meat(first) && self.is_meat(second) => None,
            _ => Some(Self::refused("Merge", "Merge acts on two meat words.")),
        }
    }

    /// The `is_meat` method reports whether `word` is meat.
    /// An empty word returns false. Any other word returns true when `tether` holds it or `word_links` names it. `self` is not changed.
    fn is_meat(&self, word: &str) -> bool {
        !word.is_empty()
            && (self.tether(word).is_some() || self.word_links.iter().any(|(held, _)| held == word))
    }

    /// The `meat_referent` method returns the referent id stored for `word`.
    /// A non-empty id from `referent_of` is returned. Otherwise the first intent meat whose word is `word` and whose referent is not empty supplies that referent. No such meat returns `None`. `self` is not changed.
    fn meat_referent(&self, word: &str) -> Option<String> {
        if let Some(id) = self.referent_of(word) {
            if !id.is_empty() {
                return Some(id.to_string());
            }
        }
        self.intents.iter().find_map(|node| {
            node.words
                .iter()
                .find(|meat| meat.word == word && !meat.referent.is_empty())
                .map(|meat| meat.referent.clone())
        })
    }

    /// The `pinned_holder` method returns a pinned intent that holds `word`.
    /// It walks the intent ids. The first pinned intent whose meat includes `word` is returned. Otherwise the first pinned end of `word_edges` for `word` is returned. No such intent returns `None`. `self` is not changed.
    fn pinned_holder(&self, word: &str) -> Option<String> {
        for id in self.intent_ids() {
            if !self.pinned(&id) {
                continue;
            }
            let holds = self
                .intent(&id)
                .is_some_and(|node| node.words.iter().any(|meat| meat.word == word));
            if holds {
                return Some(id);
            }
        }
        self.word_edges(word).into_iter().find(|end| self.pinned(end))
    }

    /// The `joined` method returns the other intents that `id` joins.
    /// Other intents this intent joins. A relation either way, a shared referent, or a linked meat word.
    /// A missing intent returns an empty vector. It reads `referent_mates` for `id`. Each other intent is kept when it is a mate, when either intent targets the other on any relation, or when `linked` is true either way. `self` is not changed. The kept names are returned.
    fn joined(&self, id: &str) -> Vec<String> {
        let mut homes = Vec::new();
        if !self.has_intent(id) {
            return homes;
        }
        let mates = self.referent_mates(id);
        for other in self.intent_ids() {
            if other == id {
                continue;
            }
            let mut hit = mates.iter().any(|mate| mate == &other);
            if !hit {
                for relation in RELATIONS {
                    if self.targets(id, relation).iter().any(|end| end == &other)
                        || self.targets(&other, relation).iter().any(|end| end == id)
                    {
                        hit = true;
                        break;
                    }
                }
            }
            if !hit && (self.linked(id, &other) || self.linked(&other, id)) {
                hit = true;
            }
            if hit {
                homes.push(other);
            }
        }
        homes
    }

    /// The `linked` method reports whether meat on `id` links to `other`.
    /// A missing `id` returns false. Meat on `id` returns true when one word link names `other`. Any other pair returns false. `self` is not changed.
    fn linked(&self, id: &str, other: &str) -> bool {
        let Some(node) = self.intent(id) else {
            return false;
        };
        node.words
            .iter()
            .any(|meat| self.word_edges(&meat.word).iter().any(|end| end == other))
    }

    /// The `edge_touches` method reports whether any stored edge names `id`.
    /// It returns true when `edges_touching` yields a row. An id with no row returns false. `self` is not changed.
    fn edge_touches(&self, id: &str) -> bool {
        self.edges_touching(id).iter().next().is_some()
    }

    /// The `edges_touching` method returns every stored edge that names `id`.
    /// Intent edges whose source or target is `id` come first. Loose edges whose source or target is `id` follow. `self` is not changed. The rows are returned.
    fn edges_touching(&self, id: &str) -> Vec<(String, String, String)> {
        let mut rows = Vec::new();
        for node in &self.intents {
            for (relation, target) in &node.edges {
                if node.name == id || target == id {
                    rows.push((node.name.clone(), relation.clone(), target.clone()));
                }
            }
        }
        for (from, relation, target) in &self.loose_edges {
            if from == id || target == id {
                rows.push((from.clone(), relation.clone(), target.clone()));
            }
        }
        rows
    }

    /// The `scrub_links` method drops word links that name `id`, then drops words left with one link.
    /// It keeps a link only when the word and the end both differ from `id`. Each remaining word with fewer than two links is removed. Words that still have two or more links stay. `edited` and the intent list stay.
    fn scrub_links(&mut self, id: &str) {
        self.word_links.retain(|(word, end)| word != id && end != id);
        let words: Vec<String> = self.word_links.iter().map(|(word, _)| word.clone()).collect();
        let mut thin = Vec::new();
        for word in words {
            let count = self.word_links.iter().filter(|(held, _)| held == &word).count();
            if count < 2 && !thin.iter().any(|kept: &String| kept == &word) {
                thin.push(word);
            }
        }
        if !thin.is_empty() {
            self.word_links.retain(|(word, _)| !thin.iter().any(|held| held == word));
        }
    }

    /// The `pull_word` method removes `word` from every intent's meat and from the word maps.
    /// Each intent drops meat whose word is `word`. `word_intent` and `word_links` drop rows for `word`. Referent rows, `word_referent`, and `edited` stay.
    fn pull_word(&mut self, word: &str) {
        for node in &mut self.intents {
            node.words.retain(|meat| meat.word != word);
        }
        self.word_intent.retain(|(held, _)| held != word);
        self.word_links.retain(|(held, _)| held != word);
    }

    /// The `bind_referent` method points `word` at `referent_id` and records the surface.
    /// The owner is the tether of `word`, or empty when there is none. `word_referent` updates that word or appends it. Each intent meat whose word is `word` stores `referent_id`. An existing referent row takes that owner when the owner is not empty, and appends `word` when the surfaces omit it. A new row stores the id, the owner, and `word`. `edited` stays.
    fn bind_referent(&mut self, word: &str, referent_id: &str) {
        let owner = self.tether(word).unwrap_or("").to_string();
        if let Some(pair) = self.word_referent.iter_mut().find(|(held, _)| held == word) {
            pair.1 = referent_id.to_string();
        } else {
            self.word_referent.push((word.to_string(), referent_id.to_string()));
        }
        for node in &mut self.intents {
            if let Some(meat) = node.words.iter_mut().find(|meat| meat.word == word) {
                meat.referent = referent_id.to_string();
            }
        }
        if let Some(row) = self.referents.iter_mut().find(|row| row.0 == referent_id) {
            if !owner.is_empty() {
                row.1 = owner;
            }
            if !row.2.iter().any(|surface| surface == word) {
                row.2.push(word.to_string());
            }
        } else {
            self.referents
                .push((referent_id.to_string(), owner, vec![word.to_string()]));
        }
    }

    /// The `seat_meat` method adds `word` as meat on `intent_id` when that word can sit there.
    /// A missing intent, an empty `word`, a `word` equal to `intent_id`, or a `word` that is itself an intent returns and leaves the model. Any other word is passed to `add_word`. The result of `add_word` is ignored.
    fn seat_meat(&mut self, intent_id: &str, word: &str) {
        if !self.has_intent(intent_id) || word.is_empty() || word == intent_id || self.has_intent(word) {
            return;
        }
        let _ = self.add_word(intent_id, word);
    }

    /// The `split` method gives `word` its own referent.
    /// A meat word leaves its referent and keeps its own.
    /// A block from `block` for `split` returns false and leaves the model. The new id is `word`, a hyphen, and `referent`. When the old referent differs from that id, `word` is removed from the old row and an emptied row is dropped. `bind_referent` then stores the new id. The method returns true. Other surfaces on the old referent stay.
    pub fn split(&mut self, word: &str) -> bool {
        if self.block("split", Some(word), None).is_some() {
            return false;
        }
        let created = format!("{word}-referent");
        if let Some(old) = self.meat_referent(word) {
            if old != created {
                if let Some(row) = self.referents.iter_mut().find(|row| row.0 == old) {
                    row.2.retain(|surface| surface != word);
                }
                self.referents.retain(|row| row.0 != old || !row.2.is_empty());
            }
        }
        self.bind_referent(word, &created);
        true
    }

    /// The `merge` method gives `second` the referent of `first`.
    /// The second meat word takes the first word's referent.
    /// A block from `block` for `merge` returns false and leaves the model. The intent is the tether of `first`, or empty. The referent is the meat referent of `first`, or `first`, a hyphen, and `referent`. `bind_referent` stores that id on `first`. When `second` has a different referent, `second` is removed from that row and an emptied row is dropped. `bind_referent` stores the same id on `second`. The row then takes the tether of `first` when that tether is not empty. The method returns true.
    pub fn merge(&mut self, first: &str, second: &str) -> bool {
        if self.block("merge", Some(first), Some(second)).is_some() {
            return false;
        }
        let intent_id = self.tether(first).unwrap_or("").to_string();
        let referent_id = self
            .meat_referent(first)
            .unwrap_or_else(|| format!("{first}-referent"));
        self.bind_referent(first, &referent_id);
        if let Some(other) = self.meat_referent(second) {
            if other != referent_id {
                if let Some(row) = self.referents.iter_mut().find(|row| row.0 == other) {
                    row.2.retain(|surface| surface != second);
                }
                self.referents.retain(|row| row.0 != other || !row.2.is_empty());
            }
        }
        self.bind_referent(second, &referent_id);
        if let Some(row) = self.referents.iter_mut().find(|row| row.0 == referent_id) {
            if !intent_id.is_empty() {
                row.1 = intent_id;
            }
        }
        true
    }

    /// The `promote` method turns the meat word `word` into an intent.
    /// One meat word becomes an intent. A pinned holder stays meat.
    /// A block from `block` for `promote` returns false and leaves the model. The tether is kept when it differs from `word`. Each linked intent that differs from `word` and is not already kept is kept. A missing intent named `word` is added. `pull_word` then removes `word` from the meat lists. When an edge already names `word`, the method returns true and adds no `contains` edge. Otherwise each kept home that is still an intent gains a `contains` edge to `word`, and the method returns true.
    pub fn promote(&mut self, word: &str) -> bool {
        if self.block("promote", Some(word), None).is_some() {
            return false;
        }
        let mut homes = Vec::new();
        if let Some(tether) = self.tether(word) {
            if tether != word {
                homes.push(tether.to_string());
            }
        }
        for end in self.word_edges(word) {
            if end != word && self.has_intent(&end) && !homes.iter().any(|kept| kept == &end) {
                homes.push(end);
            }
        }
        if !self.has_intent(word) {
            self.add_intent(word);
        }
        self.pull_word(word);
        if self.edge_touches(word) {
            return true;
        }
        for home in homes {
            if self.has_intent(&home) {
                let _ = self.add_edge(&home, "contains", word);
            }
        }
        true
    }

    /// The `demote` method turns the joined intent `id` into meat on each intent it joins.
    /// One joined intent becomes meat on every intent it joins.
    /// A block from `block` for `demote` returns false and leaves the model. It reads the joined intents, the meat words on `id`, and the edges that name `id`. `drop_intent` then removes `id`. A false result from `drop_intent` returns false. `word_intent` drops rows whose word or owner is `id`. `scrub_links` runs for `id`. Each joined intent receives `id` and each carried word through `seat_meat`. Each kept edge whose source is `id`, or whose source is not an intent, is passed to `seat_edge`. Edges from a remaining intent toward `id` stay on that intent. The method returns true.
    pub fn demote(&mut self, id: &str) -> bool {
        if self.block("demote", Some(id), None).is_some() {
            return false;
        }
        let homes = self.joined(id);
        let carried = self
            .intent(id)
            .map(|node| node.words.iter().map(|meat| meat.word.clone()).collect::<Vec<_>>())
            .unwrap_or_default();
        let kept = self.edges_touching(id);
        if !self.drop_intent(id) {
            return false;
        }
        self.word_intent.retain(|(word, owner)| word != id && owner != id);
        self.scrub_links(id);
        for home in &homes {
            self.seat_meat(home, id);
            for word in &carried {
                self.seat_meat(home, word);
            }
        }
        for (from, relation, to) in kept {
            if from == id || !self.has_intent(&from) {
                self.seat_edge(&from, &relation, &to);
            }
        }
        true
    }

    /// The `pin` method toggles the pin on `name`.
    /// It calls `toggle_flag` with `name` and `pin` and returns that result. It does not write any other field itself.
    pub fn pin(&mut self, name: &str) -> bool {
        self.toggle_flag(name, "pin")
    }

    /// The `reject` method toggles the reject flag on `name`.
    /// It calls `toggle_flag` with `name` and `reject` and returns that result. It does not write any other field itself.
    pub fn reject(&mut self, name: &str) -> bool {
        self.toggle_flag(name, "reject")
    }

    /// The `toggle_flag` method flips `pin` or `reject` on `name` and records the act.
    /// It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false. `pin` flips `pinned` and keeps the new value. `reject` flips `rejected`. When reject turns on, `quiet_by_reject` records whether the intent was loud, and `quiet` is set. When reject turns off and `quiet_by_reject` is set, `quiet` and `quiet_by_reject` both clear. When reject turns off and `quiet_by_reject` is clear, `quiet` stays. Any other `act` returns false and leaves the flags. A flag that ends set appends a stored act whose word and other text are empty. A flag that ends clear drops stored acts with that `act` and `name`. The method returns true.
    fn toggle_flag(&mut self, name: &str, act: &str) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        let on = match act {
            "pin" => {
                node.pinned = !node.pinned;
                node.pinned
            }
            "reject" => {
                node.rejected = !node.rejected;
                if node.rejected {
                    node.quiet_by_reject = !node.quiet;
                    node.quiet = true;
                } else if node.quiet_by_reject {
                    node.quiet = false;
                    node.quiet_by_reject = false;
                }
                node.rejected
            }
            _ => return false,
        };
        if on {
            self.acts.push(StoredAct {
                act: act.to_string(),
                node: name.to_string(),
                word: String::new(),
                other: String::new(),
            });
        } else {
            self.acts.retain(|row| !(row.act == act && row.node == name));
        }
        true
    }

    /// The `pinned` method reports whether the intent named `name` is pinned.
    /// A missing intent returns false. A stored intent returns its `pinned` flag. `self` is not changed.
    pub fn pinned(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|n| n.pinned)
    }

    /// The `rejected` method reports whether the intent named `name` is rejected.
    /// A missing intent returns false. A stored intent returns its `rejected` flag. `self` is not changed.
    pub fn rejected(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|n| n.rejected)
    }

    /// The `disabled` method reports whether the intent named `name` is disabled.
    /// A missing intent returns false. A stored intent returns its `disabled` flag. `self` is not changed.
    pub fn disabled(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|node| node.disabled)
    }

    /// The `set_disabled` method stores `on` in the disabled flag of `name`.
    /// It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves the flags. A stored intent sets `disabled` to `on` and returns true. The other flags stay. No act row is written.
    pub fn set_disabled(&mut self, name: &str, on: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.disabled = on;
        true
    }

    /// The `set_rejected` method stores `on` in the rejected flag of `name`.
    /// It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves the flags. A stored intent sets `rejected` to `on`. When `on` is set and the intent is already quiet, `quiet_by_reject` is set. When `on` is set and the intent is not quiet, `quiet_by_reject` stays. Clearing reject does not change `quiet` or `quiet_by_reject`. The method does not force quiet on. It returns true. No act row is written.
    pub fn set_rejected(&mut self, name: &str, on: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.rejected = on;
        if on && node.quiet {
            node.quiet_by_reject = true;
        }
        true
    }

    /// The `set_pinned` method stores `on` in the pinned flag of `name`.
    /// It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves the flags. A stored intent sets `pinned` to `on` and returns true. The other flags stay. No act row is written.
    pub fn set_pinned(&mut self, name: &str, on: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.pinned = on;
        true
    }

    /// The `excluded` method reports whether the intent named `name` is excluded.
    /// A missing intent returns false. A stored intent returns its `excluded` flag. `self` is not changed.
    pub fn excluded(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|n| n.excluded)
    }

    /// The `quiet` method reports whether the intent named `name` is quiet.
    /// A missing intent returns false. A stored intent returns its `quiet` flag. `self` is not changed.
    pub fn quiet(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|n| n.quiet)
    }

    /// The `mark` method returns the stored mark of `name`.
    /// The stored mark. A missing aim is an empty string. A new aim is `stated`.
    /// It reads the `mark` field. A missing intent returns `""`. `self` is not changed.
    pub fn mark(&self, name: &str) -> &str {
        self.intent(name).map(|node| node.mark.as_str()).unwrap_or("")
    }

    /// The `set_mark` method stores `stated` or `inferred` on `name`.
    /// Stores `stated` or `inferred`. Any other word leaves the aim as it stands.
    /// A `mark` other than those two words returns and does not advance `edited`. It then asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A stored intent replaces its mark. A missing intent leaves the intents as they stand.
    pub fn set_mark(&mut self, name: &str, mark: &str) {
        if mark != "stated" && mark != "inferred" {
            return;
        }
        if let Some(node) = self.intent_mut(name) {
            node.mark = mark.to_string();
        }
    }

    /// The `color` method returns the stored color of `name`.
    /// A missing intent, or an intent with no color, returns `None`. A stored color returns that text. `self` is not changed.
    pub fn color(&self, name: &str) -> Option<&str> {
        self.intent(name).and_then(|n| n.color.as_deref())
    }

    /// The `set_color` method stores `color` on the intent named `name`.
    /// It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves the colors. A stored intent replaces `color`, including with `None`, and returns true. The other flags stay.
    pub fn set_color(&mut self, name: &str, color: Option<String>) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.color = color;
        true
    }

    /// The `set_excluded` method stores `excluded` on `name` and does not speak.
    /// Stores the flag. The stored color stays.
    /// Load and vacant use this path. [`Self::exclude`] and [`Self::include`] speak.
    /// It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false. The same flag already stored returns false. A different flag is stored and the method returns true. Notices stay.
    pub fn set_excluded(&mut self, name: &str, excluded: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        if node.excluded == excluded {
            return false;
        }
        node.excluded = excluded;
        true
    }

    /// The `exclude` method sets the excluded flag on `name` and speaks for the cards it cites.
    /// Sets the flag and speaks `excluded` for each cited card.
    /// A card another excluded intent already holds stays off this speak.
    /// A missing intent returns. An intent that already carries the flag returns.
    /// A missing intent, or an intent that is already excluded, returns and leaves the model. Otherwise `intent_mut` sets the flag and `speak` is called with [`NoticeMark::Excluded`].
    pub fn exclude(&mut self, name: &str) {
        if !self.has_intent(name) || self.excluded(name) {
            return;
        }
        self.intent_mut(name).unwrap().excluded = true;
        self.speak(name, NoticeMark::Excluded);
    }

    /// The `include` method clears the excluded flag on `name` and speaks for the cards it cited.
    /// Clears the flag and speaks `included` for each cited card.
    /// A card another excluded intent still holds stays off this speak.
    /// A missing intent returns. An intent that is already clear returns.
    /// A missing intent, or an intent that is not excluded, returns and leaves the model. Otherwise `intent_mut` clears the flag and `speak` is called with [`NoticeMark::Included`].
    pub fn include(&mut self, name: &str) {
        if !self.has_intent(name) || !self.excluded(name) {
            return;
        }
        self.intent_mut(name).unwrap().excluded = false;
        self.speak(name, NoticeMark::Included);
    }

    /// The `exclude_layer` method excludes the first layer of intents that cite a card `name` cites.
    /// A missing intent returns. An intent that is not excluded returns.
    /// Each other intent that cites one of those cards is marked excluded. A disabled intent stays. An intent that is already excluded stays.
    /// The call does not speak. The other cards those intents cite stay. An intent that cites only a further card stays.
    pub fn exclude_layer(&mut self, name: &str) { // @aa-sdd PK-1526 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if !self.excluded(name) {
            return;
        }
        let cards = self.referenced_cards(name);
        let names: Vec<String> = self.intents.iter().map(|node| node.name.clone()).collect();
        for other in names {
            if other == name || self.excluded(&other) || self.disabled(&other) {
                continue;
            }
            let cited = self.referenced_cards(&other);
            if cards.iter().any(|card| cited.iter().any(|held| held == card)) {
                let _ = self.set_excluded(&other, true);
            }
        }
    }

    /// The `exclude_for_card` method excludes each enabled intent that cites `card`.
    /// An empty card returns false. A disabled intent stays. An intent that is already excluded stays.
    /// The call does not speak. An intent that does not cite the card stays.
    /// It returns true when one intent was marked excluded.
    pub fn exclude_for_card(&mut self, card: &str) -> bool { // @aa-sdd PK-1526 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if card.is_empty() {
            return false;
        }
        let names: Vec<String> = self.intents.iter().map(|node| node.name.clone()).collect();
        let mut changed = false;
        for name in names {
            if self.excluded(&name) || self.disabled(&name) {
                continue;
            }
            if self.referenced_cards(&name).iter().any(|held| held == card) {
                changed |= self.set_excluded(&name, true);
            }
        }
        changed
    }

    /// The `take_notices` method returns the speaks waiting for the canvas and clears that queue.
    /// The speaks waiting for the canvas. The queue is empty after this call.
    /// It takes `notices` and returns those pairs. The other fields stay.
    pub fn take_notices(&mut self) -> Vec<(String, NoticeMark)> {
        std::mem::take(&mut self.notices)
    }

    /// The `speak` method appends a notice for each card `name` cites, except a card another excluded intent holds.
    /// It reads `referenced_cards` for `name`. A card that `held_by_another` accepts is skipped. Each other card is appended with `mark`. The excluded flags and `edited` stay.
    fn speak(&mut self, name: &str, mark: NoticeMark) {
        let cards = self.referenced_cards(name);
        for card in cards {
            if self.held_by_another(name, &card) {
                continue;
            }
            self.notices.push((card, mark));
        }
    }

    /// The `held_by_another` method reports whether another excluded intent cites `card`.
    /// It collects intents other than `name` whose excluded flag is set. It returns true when one of those intents cites `card`. No such card returns false. `self` is not changed.
    fn held_by_another(&self, name: &str, card: &str) -> bool {
        let others: Vec<String> = self
            .intents
            .iter()
            .filter(|other| other.name != name && other.excluded)
            .map(|other| other.name.clone())
            .collect();
        others.iter().any(|other| {
            self.referenced_cards(other)
                .iter()
                .any(|held| held == card)
        })
    }

    /// The `acts` method returns the stored act rows.
    /// It returns `acts` as a slice. `self` is not changed.
    pub fn acts(&self) -> &[StoredAct] {
        &self.acts
    }

    /// The `update_words` method replaces the meat on `intent` with the words in `text`.
    /// Words split on spaces. Glue leaves. A stored color and a stored pin stay.
    /// A missing intent returns and leaves the model. `text` is split on whitespace. Glue words are dropped. The lookup advances `edited`. The pin and the color are held aside, the meat list is cleared, and each kept word is stored with the referent `ref-` plus `intent`. The pin and the color are written back. Word maps, edges, and evidence stay.
    pub fn update_words(&mut self, intent: &str, text: &str) {
        if !self.has_intent(intent) {
            return;
        }
        let kept: Vec<String> = text
            .split_whitespace()
            .filter(|w| !is_glue(w))
            .map(str::to_string)
            .collect();
        let node = self.intent_mut(intent).unwrap();
        let pinned = node.pinned;
        let color = node.color.clone();
        node.words.clear();
        let referent = format!("ref-{intent}");
        for word in kept {
            node.words.push(MeatWord {
                word,
                referent: referent.clone(),
            });
        }
        node.pinned = pinned;
        node.color = color;
    }

    /// The `mood_live` method reports whether the mood is live.
    /// It returns `mood_live`. `self` is not changed.
    pub fn mood_live(&self) -> bool {
        self.mood_live
    }

    /// The `mood_aim` method reports whether `name` is a current mood aim.
    /// The compare ignores ASCII case. A match returns true. No match returns false. `self` is not changed.
    pub fn mood_aim(&self, name: &str) -> bool {
        self.mood_aims.iter().any(|aim| aim.eq_ignore_ascii_case(name))
    }

    /// The `mood_spent` method reports whether `name` is a spent mood aim.
    /// The compare ignores ASCII case. A match returns true. No match returns false. `self` is not changed.
    pub fn mood_spent(&self, name: &str) -> bool {
        self.mood_spent.iter().any(|spent| spent.eq_ignore_ascii_case(name))
    }

    /// The `mood_line` method returns the stored mood line.
    /// It returns `mood_line`. `self` is not changed.
    pub fn mood_line(&self) -> &str {
        &self.mood_line
    }

    /// The `mood_aims` method returns the current mood aims.
    /// It returns `mood_aims` as a slice, in stored order. `self` is not changed.
    pub fn mood_aims(&self) -> &[String] {
        &self.mood_aims
    }

    /// The `mood_only` method reports a graph that holds only bare mood seeds.
    /// A graph that holds only bare mood seeds. An empty graph is not this case.
    /// Meat, an edge, evidence, a carry, or a referent is a walked graph.
    /// An empty intent list returns false. Stored evidence, carries, referents, or loose edges return false. An intent with meat or an edge returns false. An intent that is neither a mood aim nor spent returns false. A list that still holds one mood seed returns true. `self` is not changed.
    pub fn mood_only(&self) -> bool {
        if self.intents.is_empty() {
            return false;
        }
        if !self.evidence.is_empty()
            || !self.carries.is_empty()
            || !self.referents.is_empty()
            || !self.loose_edges.is_empty()
        {
            return false;
        }
        let mut seed = false;
        for node in &self.intents {
            if !node.words.is_empty() || !node.edges.is_empty() {
                return false;
            }
            if self.mood_aim(&node.name) || self.mood_spent(&node.name) {
                seed = true;
                continue;
            }
            return false;
        }
        seed
    }

    /// The `is_node` method reports whether `name` is an intent or meat already on the graph.
    /// An intent, or a meat word already tethered. A birth of that name stays meat.
    /// It returns true when `name` is an intent, when `tether` holds it, or when `word_links` names it. Any other name returns false. It does not add an intent. `self` is not changed.
    pub fn is_node(&self, name: &str) -> bool {
        self.has_intent(name)
            || self.tether(name).is_some()
            || self.word_links.iter().any(|(word, _)| word == name)
    }

    /// The `drop_meat` method removes one meat word from `intent`.
    /// One meat word leaves the aim. The other words stay.
    /// It asks `intent_mut` for `intent`, which advances `edited` even when the name is missing. A missing intent returns. Otherwise meat whose word is `word` is dropped from that intent. `word_intent` drops the row only when the word and the owner are this pair. When `word_referent` holds `word`, that surface is removed from its referent row, and the `word_referent` row is dropped. Other meat, other intents, and `word_links` stay. An emptied referent row stays.
    pub fn drop_meat(&mut self, intent: &str, word: &str) {
        let Some(node) = self.intent_mut(intent) else {
            return;
        };
        node.words.retain(|meat| meat.word != word);
        self.word_intent.retain(|(held, owner)| held != word || owner != intent);
        let id = self
            .word_referent
            .iter()
            .find(|(held, _)| held == word)
            .map(|(_, id)| id.clone());
        if let Some(id) = id {
            if let Some(row) = self.referents.iter_mut().find(|row| row.0 == id) {
                row.2.retain(|surface| surface != word);
            }
        }
        self.word_referent.retain(|(held, _)| held != word);
    }

    /// The `seat_mood` method replaces the mood aims and seats them on the graph.
    /// Seats the mood words. A live switch keeps each word as an intent.
    /// A quiet switch disables a mood intent that is already painted.
    /// A mood word that is not painted yet stays excluded.
    /// `aims` is read in order. An empty aim is skipped. A later aim that matches an earlier one, ignoring ASCII case, is skipped. `edited` advances at the start. Each prior aim absent from that list is appended to `mood_spent` when it is not already spent, and `forget_intent` removes it when it is an intent. Spent names that the new list holds are then dropped. `mood_aims` becomes the new list. `mood_line` becomes `line` trimmed. `mood_live` becomes true only when `on` is set and the new list is not empty.
    /// When `mood_turn` is set and `on` is clear, the aims are cleared, `mood_live` and `mood_new` are cleared, and the method returns. `mood_turn` stays set. Intents that are still in the new list are not removed, and they are not seated again.
    /// Otherwise each aim that `mood_turn` holds back because it is not yet an intent is skipped, and a live mood marks the birth as fresh. Each other aim is added. A live mood passes it to `include` and clears `disabled` when that flag is set. A quiet mood sets `disabled` on a painted aim when the previous mood was live, the aim is already disabled, or the aim is not excluded. An aim that is already disabled is left disabled. Any other aim is passed to `exclude`.
    /// After those aims, a live armed turn with a fresh aim sets `mood_new`. A live armed turn with no fresh aim clears `mood_turn` and `mood_new`. A turn that is not armed clears `mood_new`.
    pub fn seat_mood(&mut self, aims: &[String], on: bool, line: &str) {
        self.touch();
        let mut next = Vec::new();
        for aim in aims {
            if aim.is_empty() {
                continue;
            }
            if !next.iter().any(|kept: &String| kept.eq_ignore_ascii_case(aim)) {
                next.push(aim.clone());
            }
        }
        let prior = self.mood_aims.clone();
        for old in &prior {
            if !next.iter().any(|aim| aim.eq_ignore_ascii_case(old)) {
                if !self.mood_spent.iter().any(|spent| spent.eq_ignore_ascii_case(old)) {
                    self.mood_spent.push(old.clone());
                }
                if self.has_intent(old) {
                    // A pin does not keep a word that left the line.
                    self.forget_intent(old);
                }
            }
        }
        self.mood_spent.retain(|spent| !next.iter().any(|aim| aim.eq_ignore_ascii_case(spent)));
        self.mood_aims = next;
        self.mood_line = line.trim().to_string();
        let was_live = self.mood_live;
        self.mood_live = on && !self.mood_aims.is_empty();
        if self.mood_turn && !on {
            self.mood_aims.clear();
            self.mood_live = false;
            self.mood_new = false;
            return;
        }
        let aims = self.mood_aims.clone();
        let mut fresh = false;
        for aim in aims {
            let painted = self.has_intent(&aim);
            if self.mood_turn && !painted {
                if self.mood_live {
                    fresh = true;
                }
                continue;
            }
            self.add_intent(&aim);
            if self.mood_live {
                self.include(&aim);
                if self.disabled(&aim) {
                    let _ = self.set_disabled(&aim, false);
                }
            } else if painted && (was_live || self.disabled(&aim) || !self.excluded(&aim)) {
                if !self.disabled(&aim) {
                    let _ = self.set_disabled(&aim, true);
                }
            } else {
                self.exclude(&aim);
            }
        }
        if self.mood_turn && self.mood_live && fresh {
            self.mood_new = true;
        } else if self.mood_turn && self.mood_live {
            self.mood_turn = false;
            self.mood_new = false;
        } else if !self.mood_turn {
            self.mood_new = false;
        }
    }

    /// The `forget_intent` method removes the intent named `name`, including a pin, and the rows that belong to it.
    /// Removes one intent, including a pin, and every edge that names it.
    /// It clears `pinned` on that intent when the intent exists. The lookup advances `edited` even when `name` is missing. The intent is then dropped. Edges on other intents whose target is `name` are dropped. Loose edges whose source or target is `name` are dropped. Evidence and carries whose aim is `name` are dropped. `word_intent` drops rows whose owner is `name`. `word_links` drops rows whose end is `name`. Referent rows whose owner is `name` are dropped, and `word_referent` drops ids that no longer have a row. A `word_intent` row whose word is `name` and whose owner is another intent stays. A word link whose word is `name` and whose end is another intent stays. Mood aims, acts, and notices stay.
    fn forget_intent(&mut self, name: &str) {
        if let Some(node) = self.intent_mut(name) {
            node.pinned = false;
        }
        self.intents.retain(|node| node.name != name);
        for node in &mut self.intents {
            node.edges.retain(|(_, to)| to != name);
        }
        self.loose_edges
            .retain(|(from, _, to)| from != name && to != name);
        self.evidence.retain(|(aim, _, _)| aim != name);
        self.carries.retain(|(aim, _)| aim != name);
        self.word_intent.retain(|(_, owner)| owner != name);
        self.word_links.retain(|(_, owner)| owner != name);
        self.referents.retain(|(_, owner, _)| owner != name);
        let kept: Vec<String> = self.referents.iter().map(|row| row.0.clone()).collect();
        self.word_referent
            .retain(|(_, id)| kept.iter().any(|held| held == id));
    }

    /// The `arm_mood_turn` method arms the next live mood seat.
    /// A quiet Load arms the next live seat. The words stay off the graph until that turn.
    /// It advances `edited`, sets `mood_turn`, and clears `mood_new`. The aims, the line, and the intents stay.
    pub fn arm_mood_turn(&mut self) {
        self.touch();
        self.mood_turn = true;
        self.mood_new = false;
    }

    /// The `mood_new` method reports whether the live mood words are still waiting to be born.
    /// True when the live mood words are still waiting for the next turn to birth them.
    /// It returns `mood_new`. `self` is not changed.
    pub fn mood_new(&self) -> bool {
        self.mood_new
    }

    /// The `settle_mood_new` method clears the new-mood mark once every live aim is an intent.
    /// Clears the new-mood mark once every live aim is an intent.
    /// A birth that missed a word leaves the mark for the following turn.
    /// A clear `mood_new` returns and leaves the flags. When every `mood_aims` entry is an intent, `mood_new` and `mood_turn` are cleared. A missing intent among those aims leaves both flags. No intent is added. `edited` stays.
    pub fn settle_mood_new(&mut self) {
        if !self.mood_new {
            return;
        }
        if self.mood_aims.iter().all(|aim| self.has_intent(aim)) {
            self.mood_new = false;
            self.mood_turn = false;
        }
    }

    /// The `ignore_mood` method drops the mood seat and leaves the stored graph rows.
    /// Drops the mood seat. A graph load calls this before the stored rows pour.
    /// The stored rows stay as they were saved. The call does not speak.
    /// It advances `edited`. It clears `mood_aims`, `mood_spent`, and `mood_line`. It clears `mood_live`, `mood_new`, and `mood_turn`. Intents, edges, evidence, carries, and notices stay.
    pub fn ignore_mood(&mut self) {
        self.touch();
        self.mood_aims.clear();
        self.mood_spent.clear();
        self.mood_live = false;
        self.mood_line.clear();
        self.mood_new = false;
        self.mood_turn = false;
    }
}

/// The `next_edit` function returns the next picture number for this process.
/// A process counter starts at 1. Each call returns the current value and then adds one, with relaxed ordering. No model is read.
fn next_edit() -> u64 {
    use std::sync::atomic::{AtomicU64, Ordering};
    static NEXT: AtomicU64 = AtomicU64::new(1);
    NEXT.fetch_add(1, Ordering::Relaxed)
}

/// The `mood_words` function returns the aim words in `line`.
/// Newlines, carriage returns, and tabs become spaces. Each whitespace token is passed to `mood_edge`. An empty word, a word whose byte length is above 64, a word that still holds `[` or `]`, a glue word after ASCII lowercasing, or a word already kept ignoring ASCII case is skipped. Each other word is appended in order. No model is read. The words are returned.
pub fn mood_words(line: &str) -> Vec<String> {
    let mut aims = Vec::new();
    let flat = line.replace(['\n', '\r', '\t'], " ");
    for token in flat.split_whitespace() {
        let word = mood_edge(token);
        if word.is_empty() || word.len() > 64 {
            continue;
        }
        if word.contains('[') || word.contains(']') {
            continue;
        }
        if is_glue(&word.to_ascii_lowercase()) {
            continue;
        }
        if aims.iter().any(|kept: &String| kept.eq_ignore_ascii_case(&word)) {
            continue;
        }
        aims.push(word);
    }
    aims
}

/// The `mood_edge` function trims non-alphanumeric characters from the ends of `token`.
/// Leading characters that are not alphanumeric are dropped. Trailing characters that are not alphanumeric are dropped. The characters between those ends are returned as a string. An all-trimmed token returns an empty string. Interior characters stay. `token` is not changed.
fn mood_edge(token: &str) -> String {
    let chars: Vec<char> = token.chars().collect();
    let mut start = 0;
    let mut end = chars.len();
    while start < end && !chars[start].is_alphanumeric() {
        start += 1;
    }
    while end > start && !chars[end - 1].is_alphanumeric() {
        end -= 1;
    }
    chars[start..end].iter().collect()
}

/// The `is_glue` function reports whether `word` is in the glue list.
/// The list is `and`, `a`, `the`, and `then`. The match is exact. A listed word returns true. Any other word, including a different case, returns false.
pub fn is_glue(word: &str) -> bool {
    GLUE.contains(&word)
}

/// The `name_uuid` function returns the version-3 id for `data`.
/// Java `UUID.nameUUIDFromBytes`. The bytes are UTF-8. The text is the version-3 form.
/// It hashes `data` with `md5`. It sets the high nibble of byte 6 to `0x3` and the high bits of byte 8 to the variant `0x80`. It returns the 8-4-4-4-12 lowercase hex text. No model is read.
pub fn name_uuid(data: &[u8]) -> String {
    let mut md = md5(data);
    md[6] = (md[6] & 0x0f) | 0x30;
    md[8] = (md[8] & 0x3f) | 0x80;
    format!(
        "{:02x}{:02x}{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}{:02x}{:02x}{:02x}{:02x}",
        md[0], md[1], md[2], md[3], md[4], md[5], md[6], md[7], md[8], md[9], md[10], md[11], md[12], md[13], md[14], md[15]
    )
}

/// The `md5` function returns the 16-byte MD5 digest of `data`.
/// It copies `data`, appends `0x80`, pads with zero bytes until the length modulo 64 is 56, and appends the original bit length as a little-endian `u64`. The four state words start at `0x67452301`, `0xefcdab89`, `0x98badcfe`, and `0x10325476`. Each 64-byte chunk becomes sixteen little-endian words. Rounds 0 through 15 mix `(b and c) or (not b and d)` with word `i`. Rounds 16 through 31 mix `(d and b) or (not d and c)` with word `(5 * i + 1) % 16`. Rounds 32 through 47 mix `b xor c xor d` with word `(3 * i + 5) % 16`. Rounds 48 through 63 mix `c xor (b or not d)` with word `(7 * i) % 16`. Each mix adds `a`, the round constant, and the word, rotates by the shift table, and adds that to `b`, then the four words rotate. The four words are added back into the state. The state is returned as sixteen little-endian bytes. `data` is not changed.
fn md5(data: &[u8]) -> [u8; 16] {
    const S: [u32; 64] = [
        7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21,
    ];
    const K: [u32; 64] = [
        0xd76aa478, 0xe8c7b756, 0x242070db, 0xc1bdceee, 0xf57c0faf, 0x4787c62a, 0xa8304613, 0xfd469501, 0x698098d8, 0x8b44f7af, 0xffff5bb1, 0x895cd7be, 0x6b901122, 0xfd987193, 0xa679438e, 0x49b40821, 0xf61e2562, 0xc040b340, 0x265e5a51, 0xe9b6c7aa, 0xd62f105d, 0x02441453, 0xd8a1e681, 0xe7d3fbc8, 0x21e1cde6, 0xc33707d6, 0xf4d50d87, 0x455a14ed, 0xa9e3e905, 0xfcefa3f8, 0x676f02d9, 0x8d2a4c8a, 0xfffa3942, 0x8771f681, 0x6d9d6122, 0xfde5380c, 0xa4beea44, 0x4bdecfa9, 0xf6bb4b60, 0xbebfbc70, 0x289b7ec6, 0xeaa127fa, 0xd4ef3085, 0x04881d05, 0xd9d4d039, 0xe6db99e5, 0x1fa27cf8, 0xc4ac5665, 0xf4292244, 0x432aff97, 0xab9423a7, 0xfc93a039, 0x655b59c3, 0x8f0ccc92, 0xffeff47d, 0x85845dd1, 0x6fa87e4f, 0xfe2ce6e0, 0xa3014314, 0x4e0811a1, 0xf7537e82, 0xbd3af235, 0x2ad7d2bb, 0xeb86d391,
    ];
    let mut msg = data.to_vec();
    let bit_len = (data.len() as u64).wrapping_mul(8);
    msg.push(0x80);
    while (msg.len() % 64) != 56 {
        msg.push(0);
    }
    msg.extend_from_slice(&bit_len.to_le_bytes());
    let mut a0 = 0x67452301u32;
    let mut b0 = 0xefcdab89u32;
    let mut c0 = 0x98badcfeu32;
    let mut d0 = 0x10325476u32;
    for chunk in msg.chunks(64) {
        let mut m = [0u32; 16];
        for (i, word) in m.iter_mut().enumerate() {
            *word = u32::from_le_bytes(chunk[i * 4..i * 4 + 4].try_into().unwrap());
        }
        let (mut a, mut b, mut c, mut d) = (a0, b0, c0, d0);
        for i in 0..64 {
            let (f, g) = if i < 16 {
                ((b & c) | (!b & d), i)
            } else if i < 32 {
                ((d & b) | (!d & c), (5 * i + 1) % 16)
            } else if i < 48 {
                (b ^ c ^ d, (3 * i + 5) % 16)
            } else {
                (c ^ (b | !d), (7 * i) % 16)
            };
            let f = f.wrapping_add(a).wrapping_add(K[i]).wrapping_add(m[g]);
            a = d;
            d = c;
            c = b;
            b = b.wrapping_add(f.rotate_left(S[i]));
        }
        a0 = a0.wrapping_add(a);
        b0 = b0.wrapping_add(b);
        c0 = c0.wrapping_add(c);
        d0 = d0.wrapping_add(d);
    }
    let mut out = [0u8; 16];
    out[0..4].copy_from_slice(&a0.to_le_bytes());
    out[4..8].copy_from_slice(&b0.to_le_bytes());
    out[8..12].copy_from_slice(&c0.to_le_bytes());
    out[12..16].copy_from_slice(&d0.to_le_bytes());
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The `m1_one_instance_holds_one_conversation` test builds one model for `talk`.
    /// `new` stores that conversation. The intent count is 0. No intent is added. The test takes no parameters and returns nothing.
    #[test]
    fn m1_one_instance_holds_one_conversation() {
        let model = GraphModel::new("talk");
        assert_eq!(model.conversation(), "talk");
        assert_eq!(model.intent_count(), 0);
    }

    /// The `m2_holds_the_graph_and_not_a_position` test stores a graph and does not store a position.
    /// It builds a model for `talk`, adds `house`, adds the meat `lane`, adds `bird`, adds `supports` from `house` to `bird`, stores the color `#6B93FF`, and pins `house`. It checks that `house` is an intent, that `supports` targets `bird`, and that `house` is pinned. No position is written. The test takes no parameters and returns nothing.
    #[test]
    fn m2_holds_the_graph_and_not_a_position() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.add_word("house", "lane");
        model.add_intent("bird");
        model.add_edge("house", "supports", "bird");
        model.set_color("house", Some("#6B93FF".into()));
        model.pin("house");
        assert!(model.has_intent("house"));
        assert_eq!(model.targets("house", "supports"), vec!["bird".to_string()]);
        assert!(model.pinned("house"));
    }

    /// The `reject_restores_a_loud_intent_and_keeps_a_quiet_one` test checks reject quiet.
    /// Reject on a loud intent sets quiet and `quiet_by_reject`. A second reject clears both. Reject on an intent that was already quiet leaves quiet set after the reject is cleared. `set_quiet` false clears `quiet_by_reject`. `set_rejected` on a quiet intent sets `quiet_by_reject` and does not force a loud intent quiet.
    /// It does not paint. It returns nothing.
    #[test]
    fn reject_restores_a_loud_intent_and_keeps_a_quiet_one() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        assert!(!model.intent("house").unwrap().quiet_by_reject);
        model.reject("house");
        assert!(model.rejected("house"));
        assert!(model.quiet("house"));
        assert!(model.intent("house").unwrap().quiet_by_reject);
        model.reject("house");
        assert!(!model.rejected("house"));
        assert!(!model.quiet("house"));
        assert!(!model.intent("house").unwrap().quiet_by_reject);
        model.set_quiet("house", true);
        model.reject("house");
        assert!(model.quiet("house"));
        assert!(!model.intent("house").unwrap().quiet_by_reject);
        model.reject("house");
        assert!(!model.rejected("house"));
        assert!(model.quiet("house"));
        model.reject("house");
        model.set_quiet("house", false);
        assert!(!model.quiet("house"));
        assert!(!model.intent("house").unwrap().quiet_by_reject);
        assert!(model.rejected("house"));
        model.add_intent("bird");
        model.set_quiet("bird", true);
        model.set_rejected("bird", true);
        assert!(model.quiet("bird"));
        assert!(model.intent("bird").unwrap().quiet_by_reject);
        model.set_rejected("bird", false);
        assert!(model.quiet("bird"));
        assert!(model.intent("bird").unwrap().quiet_by_reject);
        model.add_intent("path");
        model.set_rejected("path", true);
        assert!(!model.quiet("path"));
        assert!(!model.intent("path").unwrap().quiet_by_reject);
    }

    /// The `m3_a_pinned_intent_stays` test keeps a pinned intent.
    /// It builds a model for `talk`, adds `house`, and pins it. `drop_intent` of `house` returns false. `house` is still an intent. The test takes no parameters and returns nothing.
    #[test]
    fn m3_a_pinned_intent_stays() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.pin("house");
        assert!(!model.drop_intent("house"));
        assert!(model.has_intent("house"));
    }

    /// The `m4_pulls_against_is_one_directed_edge` test stores one directed edge.
    /// It builds a model for `talk` and adds `a` and `b`. `add_edge` from `a` to `b` with `pulls against` returns true. The `pulls against` targets of `b` are empty. No reverse edge is added. The test takes no parameters and returns nothing.
    #[test]
    fn m4_pulls_against_is_one_directed_edge() {
        let mut model = GraphModel::new("talk");
        model.add_intent("a");
        model.add_intent("b");
        assert!(model.add_edge("a", "pulls against", "b"));
        assert!(model.targets("b", "pulls against").is_empty());
    }

    /// The `m5_an_update_keeps_color_and_pin` test keeps color and pin across a word update.
    /// It builds a model for `talk`, adds `house`, stores `#6B93FF`, and pins `house`. `update_words` is called with `red lane`. The color is still `#6B93FF`, the pin is still set, and `lane` is meat. The test takes no parameters and returns nothing.
    #[test]
    fn m5_an_update_keeps_color_and_pin() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.set_color("house", Some("#6B93FF".into()));
        model.pin("house");
        model.update_words("house", "red lane");
        assert_eq!(model.color("house"), Some("#6B93FF"));
        assert!(model.pinned("house"));
        assert!(model.intent("house").unwrap().words.iter().any(|w| w.word == "lane"));
    }

    /// The `m6_glue_leaves` test drops glue words.
    /// It builds a model for `talk` and adds `house`. `add_word` of `the` returns false. `update_words` of `the bird and a lane` leaves the meat `bird` and `lane`. The test takes no parameters and returns nothing.
    #[test]
    fn m6_glue_leaves() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        assert!(!model.add_word("house", "the"));
        model.update_words("house", "the bird and a lane");
        let words: Vec<_> = model.intent("house").unwrap().words.iter().map(|w| w.word.as_str()).collect();
        assert_eq!(words, vec!["bird", "lane"]);
    }

    /// The `m7_one_referent_keeps_many_words` test puts two words on one referent.
    /// It builds a model for `talk`, adds `house`, and adds `home` and `place`. `merge_words` gives `place` the referent of `home`. The two referents are equal. The intent count stays 1. The test takes no parameters and returns nothing.
    #[test]
    fn m7_one_referent_keeps_many_words() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.add_word("house", "home");
        model.add_word("house", "place");
        model.merge_words("house", "home", "place");
        let node = model.intent("house").unwrap();
        assert_eq!(node.words[0].referent, node.words[1].referent);
        assert_eq!(model.intent_count(), 1);
    }

    /// The `m8_a_relation_keeps_the_named_intents` test keeps two contains targets.
    /// It builds a model for `talk` and adds `a`, `b`, and `c`. It adds `contains` from `a` to `b` and from `a` to `c`. `contains` has two targets. `supports` has none. The three intents stay. The test takes no parameters and returns nothing.
    #[test]
    fn m8_a_relation_keeps_the_named_intents() {
        let mut model = GraphModel::new("talk");
        model.add_intent("a");
        model.add_intent("b");
        model.add_intent("c");
        model.add_edge("a", "contains", "b");
        model.add_edge("a", "contains", "c");
        assert_eq!(model.targets("a", "contains").len(), 2);
        assert!(model.targets("a", "supports").is_empty());
    }

    /// The `m9_a_word_can_be_named_on_two_intents` test adds the same meat word on two intents.
    /// It builds a model for `talk` and adds `a` and `b`. `add_word` of `lane` on `a` returns true. `add_word` of `lane` on `b` returns true. The test takes no parameters and returns nothing.
    #[test]
    fn m9_a_word_can_be_named_on_two_intents() {
        let mut model = GraphModel::new("talk");
        model.add_intent("a");
        model.add_intent("b");
        assert!(model.add_word("a", "lane"));
        assert!(model.add_word("b", "lane"));
    }

    /// The `m10_pin_stays_pressed_and_merge_does_the_work` test toggles a pin and merges two words.
    /// It builds a model for `talk`, adds `house`, and pins it. The first pin check is true. The second `pin` clears it. It adds `home` and `place`. `merge_words` of those words returns true. The test takes no parameters and returns nothing.
    #[test]
    fn m10_pin_stays_pressed_and_merge_does_the_work() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.pin("house");
        assert!(model.pinned("house"));
        model.pin("house");
        assert!(!model.pinned("house"));
        model.add_word("house", "home");
        model.add_word("house", "place");
        assert!(model.merge_words("house", "home", "place"));
    }

    /// The `a_mood_line_seats_its_words` test seats a mood line and then quiets it.
    /// `mood_words` of `calm, and shelter.` returns `calm` and `shelter`. A live `seat_mood` on a model for `talk` is live, holds both intents, and does not exclude `calm`. A quiet `seat_mood` of the same words is not live, disables `calm`, does not exclude `calm`, holds no edges, and is mood-only. The test takes no parameters and returns nothing.
    #[test]
    #[test]
    fn a_mood_line_seats_its_words() {
        let words = mood_words("calm, and shelter.");
        assert_eq!(words, vec!["calm".to_string(), "shelter".to_string()]);
        let mut model = GraphModel::new("talk");
        model.seat_mood(&words, true, "calm, and shelter.");
        assert!(model.mood_live());
        assert!(model.has_intent("calm"));
        assert!(model.has_intent("shelter"));
        assert!(!model.excluded("calm"));
        model.seat_mood(&words, false, "calm, and shelter.");
        assert!(!model.mood_live());
        assert!(model.disabled("calm"));
        assert!(!model.excluded("calm"));
        assert!(model.held_edges().is_empty());
        assert!(model.mood_only());
    }

    /// The `a_mood_aim_stands_until_the_talk_relates_it` test keeps bare mood aims until a relation is stored.
    /// A live seat of `warm hearth rain` on `talk` is mood-only, holds those three intents, and holds no edges. The same seat again still holds no edges. `vacant` leaves the model mood-only, still holding `warm`, with no edges. Adding `bird` and `supports` from `bird` to `warm` leaves the model not mood-only, with that one edge and no reverse. A later live seat of `warm rain` marks `hearth` spent, drops the `hearth` intent, and keeps the `supports` edge. A separate live seat of `warm` holds no edges and is mood-only. A quiet seat of `warm hearth` excludes `warm`, holds no edges, and is mood-only. The test takes no parameters and returns nothing.
    #[test]
    fn a_mood_aim_stands_until_the_talk_relates_it() {
        let mut model = GraphModel::new("talk");
        let words = mood_words("warm hearth rain");
        model.seat_mood(&words, true, "warm hearth rain");
        assert!(model.mood_only());
        assert!(model.has_intent("warm"));
        assert!(model.has_intent("hearth"));
        assert!(model.has_intent("rain"));
        assert!(model.held_edges().is_empty());
        model.seat_mood(&words, true, "warm hearth rain");
        assert!(model.held_edges().is_empty());
        model.vacant();
        assert!(model.mood_only());
        assert!(model.has_intent("warm"));
        assert!(model.held_edges().is_empty());
        model.add_intent("bird");
        assert!(model.add_edge("bird", "supports", "warm"));
        assert!(!model.mood_only());
        assert!(model.targets("bird", "supports").iter().any(|to| to == "warm"));
        assert!(model.targets("warm", "supports").is_empty());
        assert_eq!(model.held_edges().len(), 1);
        let shorter = mood_words("warm rain");
        model.seat_mood(&shorter, true, "warm rain");
        assert!(model.mood_spent("hearth"));
        assert!(!model.has_intent("hearth"));
        assert!(model.targets("warm", "supports").is_empty());
        assert!(model.targets("bird", "supports").iter().any(|to| to == "warm"));
        let mut one = GraphModel::new("talk");
        one.seat_mood(&mood_words("warm"), true, "warm");
        assert!(one.held_edges().is_empty());
        assert!(one.mood_only());
        let mut quiet = GraphModel::new("talk");
        quiet.seat_mood(&mood_words("warm hearth"), false, "warm hearth");
        assert!(quiet.excluded("warm"));
        assert!(quiet.held_edges().is_empty());
        assert!(quiet.mood_only());
    }

    /// The `a_departed_mood_word_leaves_the_graph` test drops a mood word that leaves the line.
    /// A word that leaves the line leaves the graph. A pin does not keep it.
    /// The same words on a quiet switch stay, and the pin stays.
    /// An empty line leaves no mood intent. A remaining house intent is not mood-only.
    /// A live seat of `warm hearth` pins `warm`, adds `bird`, adds `supports` from `bird` to `warm`, and carries `card-1` on `warm`. A live seat of `quiet` drops `warm` and `hearth`, marks `warm` spent, keeps `quiet` and `bird`, stays above zero intents, is not mood-only, and drops the `supports` edge and the carry. A second model that moves from `warm` to `quiet rain` drops `warm`, keeps both new intents, and is mood-only. A third model that pins `warm` and then seats an empty quiet line drops `warm` and holds no intents. A fourth model that pins `warm` and then quiets the same word keeps `warm`, keeps the pin, disables `warm`, and does not exclude it. The test takes no parameters and returns nothing.
    #[test]
    fn a_departed_mood_word_leaves_the_graph() {
        let mut model = GraphModel::new("talk");
        model.seat_mood(&mood_words("warm hearth"), true, "warm hearth");
        model.pin("warm");
        assert!(model.pinned("warm"));
        model.add_intent("bird");
        assert!(model.add_edge("bird", "supports", "warm"));
        model.carry("warm", "card-1");
        model.seat_mood(&mood_words("quiet"), true, "quiet");
        assert!(!model.has_intent("warm"));
        assert!(!model.has_intent("hearth"));
        assert!(model.mood_spent("warm"));
        assert!(model.has_intent("quiet"));
        assert!(model.has_intent("bird"));
        assert!(!model.mood_only());
        assert!(model.intent_count() > 0);
        assert!(model.targets("bird", "supports").is_empty());
        assert!(model.carry_rows().iter().all(|(aim, _)| aim != "warm"));
        let mut only = GraphModel::new("talk");
        only.seat_mood(&mood_words("warm"), true, "warm");
        only.seat_mood(&mood_words("quiet rain"), true, "quiet rain");
        assert!(!only.has_intent("warm"));
        assert!(only.has_intent("quiet"));
        assert!(only.has_intent("rain"));
        assert!(only.mood_only());
        let mut cleared = GraphModel::new("talk");
        cleared.seat_mood(&mood_words("warm"), true, "warm");
        cleared.pin("warm");
        cleared.seat_mood(&[], false, "");
        assert!(!cleared.has_intent("warm"));
        assert_eq!(cleared.intent_count(), 0);
        let mut same = GraphModel::new("talk");
        same.seat_mood(&mood_words("warm"), true, "warm");
        same.pin("warm");
        same.seat_mood(&mood_words("warm"), false, "warm");
        assert!(same.has_intent("warm"));
        assert!(same.pinned("warm"));
        assert!(same.disabled("warm"));
        assert!(!same.excluded("warm"));
    }
    /// The `an_act_names_the_block_and_then_changes_the_graph` test reads a block and then changes the graph.
    /// It builds `talk`, adds `house`, and adds meat `lane` and `path`. `block` of `pin` with no name says pin acts on an intent. `block` of `split` on `house` says split acts on a meat word. `split` of `lane` returns true and its referent is `lane-referent`. `merge` of `lane` and `path` returns true and `path` uses that referent. `promote` of `lane` returns true, `lane` is an intent, `house` contains `lane`, and `lane` is no longer meat on `house`. `supports` from `house` to `lane` is added. `block` of `demote` on `lane` is `None`. `demote` returns true, `lane` is not an intent, and `lane` is meat on `house` again. `house` is pinned, `porch` is added, and `block` of `promote` on `porch` says `house` is pinned. The test takes no parameters and returns nothing.
    #[test]
    fn an_act_names_the_block_and_then_changes_the_graph() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.add_word("house", "lane");
        model.add_word("house", "path");
        assert_eq!(
            model.block("pin", None, None).as_deref(),
            Some("Pin is not possible. Pin acts on an intent.")
        );
        assert_eq!(
            model.block("split", Some("house"), None).as_deref(),
            Some("Split is not possible. Split acts on a meat word.")
        );
        assert!(model.split("lane"));
        assert_eq!(model.referent_of("lane"), Some("lane-referent"));
        assert!(model.merge("lane", "path"));
        assert_eq!(model.referent_of("path"), Some("lane-referent"));
        assert!(model.promote("lane"));
        assert!(model.has_intent("lane"));
        assert!(model.targets("house", "contains").iter().any(|end| end == "lane"));
        assert!(!model.intent("house").unwrap().words.iter().any(|meat| meat.word == "lane"));
        model.add_edge("house", "supports", "lane");
        assert_eq!(
            model.block("demote", Some("lane"), None),
            None
        );
        assert!(model.demote("lane"));
        assert!(!model.has_intent("lane"));
        assert!(model.intent("house").unwrap().words.iter().any(|meat| meat.word == "lane"));
        model.pin("house");
        model.add_word("house", "porch");
        assert_eq!(
            model.block("promote", Some("porch"), None).as_deref(),
            Some("Promote is not possible. house is pinned.")
        );
    }

    /// The `m11_exclude_is_not_reject` function checks that reject and exclude are different flags.
    /// It builds `talk`, adds `house`, and rejects it. `house` is rejected and quiet and not excluded. `set_excluded` with true returns true, and `house` is excluded. The function takes no parameters and returns nothing.
    fn m11_exclude_is_not_reject() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.reject("house");
        assert!(model.rejected("house"));
        assert!(model.quiet("house"));
        assert!(!model.excluded("house"));
        model.set_excluded("house", true);
        assert!(model.excluded("house"));
    }

    /// The `spoke` function splits notice rows into card ids and mark words.
    /// `rows` is walked in order. The first vector is each card. The second vector is `word` of each mark. The pair is returned. No model is read.
    fn spoke(rows: Vec<(String, NoticeMark)>) -> (Vec<String>, Vec<String>) {
        let cards = rows.iter().map(|(card, _)| card.clone()).collect();
        let marks = rows.iter().map(|(_, mark)| mark.word().to_string()).collect();
        (cards, marks)
    }

    /// The `an_intent_exclude_speaks_each_cited_card` test speaks once for each distinct card.
    /// It builds `conversation-1`, adds `shelter`, and stores evidence for `card-a` with `house`, `card-b` with `lane`, and `card-a` with `house` again. `exclude` speaks `card-a` and `card-b`, both marked `excluded`. `shelter` is excluded. The duplicate evidence row does not add a second speak. The test takes no parameters and returns nothing.
    #[test]
    fn an_intent_exclude_speaks_each_cited_card() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        model.evidence("shelter", "card-a", "house");
        model.evidence("shelter", "card-b", "lane");
        model.evidence("shelter", "card-a", "house");
        model.exclude("shelter");
        let (cards, marks) = spoke(model.take_notices());
        assert_eq!(cards, vec!["card-a", "card-b"]);
        assert_eq!(marks, vec!["excluded", "excluded"]);
        assert!(model.excluded("shelter"));
    }

    /// The `an_intent_exclude_speaks_a_meat_word_card` test speaks a card cited through a meat word.
    /// It builds `conversation-1`, adds `shelter`, adds the meat `house`, adds `hearth`, and stores evidence on `hearth` for `cited` and `house`. `exclude` of `shelter` speaks `cited` marked `excluded`. `hearth` stays not excluded. The test takes no parameters and returns nothing.
    #[test]
    fn an_intent_exclude_speaks_a_meat_word_card() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        assert!(model.add_word("shelter", "house"));
        model.add_intent("hearth");
        model.evidence("hearth", "cited", "house");
        model.exclude("shelter");
        let (cards, marks) = spoke(model.take_notices());
        assert_eq!(cards, vec!["cited"]);
        assert_eq!(marks, vec!["excluded"]);
        assert!(!model.excluded("hearth"));
    }

    /// The `an_intent_exclude_speaks_a_shared_card_once` test speaks a shared card once, from the first exclude.
    /// It builds `conversation-1` and adds `shelter` and `hearth`. `shelter` cites `shared` and `only-shelter`. `hearth` cites `shared` and `only-hearth`. Excluding `shelter` speaks `shared` and `only-shelter`. `hearth` stays not excluded. Excluding `hearth` speaks only `only-hearth`, marked `excluded`. The test takes no parameters and returns nothing.
    #[test]
    fn an_intent_exclude_speaks_a_shared_card_once() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        model.add_intent("hearth");
        model.evidence("shelter", "shared", "house");
        model.evidence("shelter", "only-shelter", "lane");
        model.evidence("hearth", "shared", "fire");
        model.evidence("hearth", "only-hearth", "fire");
        model.exclude("shelter");
        let (cards, _) = spoke(model.take_notices());
        assert_eq!(cards, vec!["shared", "only-shelter"]);
        assert!(!model.excluded("hearth"));
        model.exclude("hearth");
        let (cards, marks) = spoke(model.take_notices());
        assert_eq!(cards, vec!["only-hearth"]);
        assert_eq!(marks, vec!["excluded"]);
    }

    /// The `one_layer_excludes_the_intents_on_those_turns` test excludes the first co-citing intent and stops.
    /// Shelter cites `card-a`. Hearth cites `card-a` and `card-b`. Nest cites `card-b`. Lane cites `card-a` and is disabled.
    /// `exclude` of shelter speaks `card-a`. `exclude_layer` excludes hearth and leaves nest and lane. The test takes no parameters and returns nothing.
    #[test]
    fn one_layer_excludes_the_intents_on_those_turns() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        model.add_intent("hearth");
        model.add_intent("nest");
        model.add_intent("lane");
        model.evidence("shelter", "card-a", "house");
        model.evidence("hearth", "card-a", "fire");
        model.evidence("hearth", "card-b", "fire");
        model.evidence("nest", "card-b", "twig");
        model.evidence("lane", "card-a", "path");
        assert!(model.set_disabled("lane", true));
        model.exclude("shelter");
        let (cards, _) = spoke(model.take_notices());
        assert_eq!(cards, vec!["card-a"]);
        model.exclude_layer("shelter");
        assert!(model.excluded("shelter"));
        assert!(model.excluded("hearth"));
        assert!(!model.excluded("nest"));
        assert!(!model.excluded("lane"));
    }

    /// The `a_card_excludes_the_enabled_intents_that_cite_it` test excludes enabled citers of one card.
    /// Shelter and hearth cite `card-a`. Nest cites `card-b`. Lane cites `card-a` and is disabled.
    /// `exclude_for_card` returns true, excludes shelter and hearth, and leaves nest and lane. The notice queue stays empty. The test takes no parameters and returns nothing.
    #[test]
    fn a_card_excludes_the_enabled_intents_that_cite_it() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        model.add_intent("hearth");
        model.add_intent("nest");
        model.add_intent("lane");
        model.evidence("shelter", "card-a", "house");
        model.evidence("hearth", "card-a", "fire");
        model.evidence("nest", "card-b", "twig");
        model.evidence("lane", "card-a", "path");
        assert!(model.set_disabled("lane", true));
        assert!(model.exclude_for_card("card-a"));
        assert!(model.take_notices().is_empty());
        assert!(model.excluded("shelter"));
        assert!(model.excluded("hearth"));
        assert!(!model.excluded("nest"));
        assert!(!model.excluded("lane"));
    }

    /// The `an_intent_exclude_speaks_nothing_the_second_time` test speaks on the first exclude only.
    /// It builds `conversation-1`, adds `shelter`, and cites `card-a`. The first `exclude` leaves one notice. The second `exclude` leaves none. `shelter` stays excluded. The test takes no parameters and returns nothing.
    #[test]
    fn an_intent_exclude_speaks_nothing_the_second_time() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        model.evidence("shelter", "card-a", "house");
        model.exclude("shelter");
        assert_eq!(model.take_notices().len(), 1);
        model.exclude("shelter");
        assert!(model.take_notices().is_empty());
        assert!(model.excluded("shelter"));
    }

    /// The `an_intent_exclude_speaks_include_for_the_cards_it_alone_holds` test speaks include only for cards the cleared intent alone holds.
    /// It builds `conversation-1` and adds `shelter` and `hearth`. `shelter` cites `shared` and `only-shelter`. `hearth` cites `shared` and `only-hearth`. Both are excluded and those notices are taken. `include` of `shelter` speaks `only-shelter` marked `included`, clears `shelter`, and leaves `hearth` excluded. `include` of `hearth` speaks `shared` and `only-hearth`, both marked `included`, and clears `hearth`. The test takes no parameters and returns nothing.
    #[test]
    fn an_intent_exclude_speaks_include_for_the_cards_it_alone_holds() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        model.add_intent("hearth");
        model.evidence("shelter", "shared", "house");
        model.evidence("shelter", "only-shelter", "lane");
        model.evidence("hearth", "shared", "fire");
        model.evidence("hearth", "only-hearth", "fire");
        model.exclude("shelter");
        model.exclude("hearth");
        let _ = model.take_notices();
        model.include("shelter");
        let (cards, marks) = spoke(model.take_notices());
        assert_eq!(cards, vec!["only-shelter"]);
        assert_eq!(marks, vec!["included"]);
        assert!(!model.excluded("shelter"));
        assert!(model.excluded("hearth"));
        model.include("hearth");
        let (cards, marks) = spoke(model.take_notices());
        assert_eq!(cards, vec!["shared", "only-hearth"]);
        assert_eq!(marks, vec!["included", "included"]);
        assert!(!model.excluded("hearth"));
    }

    /// The `an_intent_exclude_keeps_the_flag_until_the_canvas_drains` test keeps the excluded flag while the notice is still queued.
    /// It builds `conversation-1`, adds `shelter`, cites `card-a`, and excludes `shelter`. The flag is set before the take. The taken notice is `card-a` marked `excluded`. The test takes no parameters and returns nothing.
    #[test]
    fn an_intent_exclude_keeps_the_flag_until_the_canvas_drains() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        model.evidence("shelter", "card-a", "house");
        model.exclude("shelter");
        assert!(model.excluded("shelter"));
        let (cards, marks) = spoke(model.take_notices());
        assert_eq!(cards, vec!["card-a"]);
        assert_eq!(marks, vec!["excluded"]);
    }

    /// The `an_intent_exclude_speaks_each_carried_card` test speaks each carried card.
    /// It builds `conversation-1`, adds `shelter`, and carries `card-a`, `card-b`, and `card-a` again. `exclude` speaks `card-a` and `card-b`, both marked `excluded`. The evidence rows stay empty. Two carry rows stay. The test takes no parameters and returns nothing.
    #[test]
    fn an_intent_exclude_speaks_each_carried_card() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("shelter");
        model.carry("shelter", "card-a");
        model.carry("shelter", "card-b");
        model.carry("shelter", "card-a");
        model.exclude("shelter");
        let (cards, marks) = spoke(model.take_notices());
        assert_eq!(cards, vec!["card-a", "card-b"]);
        assert_eq!(marks, vec!["excluded", "excluded"]);
        assert!(model.evidence_rows().is_empty());
        assert_eq!(model.carry_rows().len(), 2);
    }

    /// The `an_intent_exclude_speaks_on_a_quiet_mood_and_vacant_stays_silent` test speaks on a live mood and stays quiet on vacant.
    /// It builds `conversation-1`, adds `warm`, and stores evidence for `card-a`. `set_excluded` returns true and leaves no notice. A live `seat_mood` of `warm` speaks `card-a` marked `included`. A quiet `seat_mood` of `warm` leaves no notice, disables `warm`, and does not exclude it. `include` is drained. `vacant` excludes `warm` and leaves no notice. The test takes no parameters and returns nothing.
    #[test]
    fn an_intent_exclude_speaks_on_a_quiet_mood_and_vacant_stays_silent() {
        let mut model = GraphModel::new("conversation-1");
        model.add_intent("warm");
        model.evidence("warm", "card-a", "hearth");
        assert!(model.set_excluded("warm", true));
        assert!(model.take_notices().is_empty());
        model.seat_mood(&["warm".to_string()], true, "warm");
        let (cards, marks) = spoke(model.take_notices());
        assert_eq!(cards, vec!["card-a"]);
        assert_eq!(marks, vec!["included"]);
        model.seat_mood(&["warm".to_string()], false, "warm");
        assert!(model.take_notices().is_empty());
        assert!(model.disabled("warm"));
        assert!(!model.excluded("warm"));
        model.include("warm");
        let _ = model.take_notices();
        model.vacant();
        assert!(model.excluded("warm"));
        assert!(model.take_notices().is_empty());
    }

    /// The `vacant_keeps_a_bare_mood_intent` test keeps a bare mood intent and leaves an unborn aim off.
    /// A new mood keeps a bare aim that is already an intent. An unborn aim stays off.
    /// It builds `talk`, adds `house` and `warm`, and arms a mood turn. A live seat of `warm` and `hearth` sets `mood_new`, `warm` is bare, and `hearth` is not an intent. `vacant` keeps `warm`, leaves `hearth` off, drops `house`, and leaves the mood live. The test takes no parameters and returns nothing.
    #[test]
    fn vacant_keeps_a_bare_mood_intent() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.add_intent("warm");
        model.arm_mood_turn();
        model.seat_mood(
            &["warm".to_string(), "hearth".to_string()],
            true,
            "warm hearth",
        );
        assert!(model.mood_new());
        assert!(model.bare_aim("warm"));
        assert!(!model.has_intent("hearth"));
        model.vacant();
        assert!(model.has_intent("warm"));
        assert!(!model.has_intent("hearth"));
        assert!(!model.has_intent("house"));
        assert!(model.mood_live());
    }

    /// The `a_mention_binds_it_and_does_not_seat_the_stone` test binds `it` to the previous meat.
    /// Harbor already holds roof. `take_words` of `roof it` binds `it` to roof and does not add `it`.
    /// Glue is dropped. A second `add_edge` of the same pair returns false. `vacant` clears the binding.
    #[test]
    fn a_mention_binds_it_and_does_not_seat_the_stone() {
        let mut model = GraphModel::new("talk");
        model.add_intent("harbor");
        assert!(model.add_word("harbor", "roof"));
        let referent = model.intent("harbor").unwrap().words[0].referent.clone();
        model.take_words("harbor", "The roof and it");
        assert_eq!(model.binding("it"), Some("roof"));
        assert_eq!(model.binding("IT"), Some("roof"));
        let words = model.meat_words("harbor");
        assert_eq!(words, vec!["roof".to_string()]);
        assert_eq!(model.intent("harbor").unwrap().words[0].referent, referent);
        model.add_intent("lane");
        assert!(model.add_edge("harbor", "supports", "lane"));
        assert!(!model.add_edge("harbor", "supports", "lane"));
        assert_eq!(model.targets("harbor", "supports"), vec!["lane".to_string()]);
        model.vacant();
        assert!(model.binding("it").is_none());
    }

    /// The `a_rewrite_keeps_the_referent_on_the_word_that_stays` test drops one meat word and keeps the other referent.
    /// Roof and lane are seated. `rewrite_meat` of roof leaves roof and its referent. Lane is gone. The tether of lane is gone.
    #[test]
    fn a_rewrite_keeps_the_referent_on_the_word_that_stays() {
        let mut model = GraphModel::new("talk");
        model.add_intent("harbor");
        model.add_word("harbor", "roof");
        model.add_word("harbor", "lane");
        let referent = model.intent("harbor").unwrap().words[0].referent.clone();
        model.rewrite_meat("harbor", "roof");
        assert_eq!(model.meat_words("harbor"), vec!["roof".to_string()]);
        assert_eq!(model.intent("harbor").unwrap().words[0].referent, referent);
        assert!(model.tether("lane").is_none());
        assert_eq!(model.tether("roof"), Some("harbor"));
    }
}
/*****************************************************************************************
 * End of Class: model.rs 122026
 ****************************************************************************************/

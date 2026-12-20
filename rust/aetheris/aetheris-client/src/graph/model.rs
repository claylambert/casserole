//! The conversation graph. Positions stay on the layout and on `graph_seat`.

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
    /// One number for this picture. A mutation takes the next number. A clone keeps the number it copied.
    edited: u64,
}

impl GraphModel {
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
            edited: next_edit(),
        }
    }

    /// The picture generation. The field stamp reads this and does not walk the nodes.
    pub fn edited(&self) -> u64 {
        self.edited
    }

    fn touch(&mut self) {
        self.edited = next_edit();
    }

    pub fn conversation(&self) -> &str {
        &self.conversation
    }

    /// The first login names an empty conversation. A named conversation stays.
    pub fn bind_conversation(&mut self, name: &str) {
        if self.conversation.is_empty() && !name.is_empty() {
            self.conversation = name.to_string();
        }
    }

    pub fn intent_ids(&self) -> Vec<String> {
        self.intents.iter().map(|n| n.name.clone()).collect()
    }

    pub fn intent_count(&self) -> usize {
        self.intents.len()
    }

    /// A mood aim that is still a bare intent.
    /// Meat, an edge, evidence, a carry, or a referent means the ask has already related it.
    // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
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

    /// LOAD clears the intents. Pins on those intents leave with them.
    /// The mood line stays. Its aims return as intents. No onset edge is seated.
    /// A new mood keeps each aim that was still a bare intent. An unborn aim stays off.
    pub fn vacant(&mut self) {
        // @aa-sdd L40 aetheris-plan-f-424.001.md FINESSE:f-424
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
        // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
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

    pub fn set_quiet(&mut self, name: &str, quiet: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.quiet = quiet;
        true
    }

    pub fn has_intent(&self, name: &str) -> bool {
        self.intents.iter().any(|n| n.name == name)
    }

    pub fn intent(&self, name: &str) -> Option<&IntentNode> {
        self.intents.iter().find(|n| n.name == name)
    }

    pub fn intent_mut(&mut self, name: &str) -> Option<&mut IntentNode> {
        self.touch();
        self.intents.iter_mut().find(|n| n.name == name)
    }

    /// Adds an intent. A second call with the same name keeps the first node.
    pub fn add_intent(&mut self, name: &str) -> bool {
        if name.is_empty() || self.has_intent(name) {
            return false;
        }
        self.intents.push(IntentNode {
            name: name.to_string(),
            mark: "stated".to_string(),
            quiet: false,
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

    /// A pinned intent stays. The method returns false and leaves the graph.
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

    /// The intent that holds this meat word.
    pub fn tether(&self, word: &str) -> Option<&str> {
        self.word_intent
            .iter()
            .find(|(held, _)| held == word)
            .map(|(_, intent)| intent.as_str())
    }

    /// Both intents keep a line to this word.
    pub fn link_word(&mut self, word: &str, first: &str, second: &str) {
        self.push_link(word, first);
        self.push_link(word, second);
    }

    pub fn word_edges(&self, word: &str) -> Vec<String> {
        self.word_links
            .iter()
            .filter(|(held, _)| held == word)
            .map(|(_, end)| end.clone())
            .collect()
    }

    /// One referent. The surfaces become meat on that intent.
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

    pub fn referent_of(&self, word: &str) -> Option<&str> {
        self.word_referent
            .iter()
            .find(|(held, _)| held == word)
            .map(|(_, id)| id.as_str())
    }

    /// Other intents that share a referent of at least two surfaces.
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

    /// A surface that shares a referent with a word on the focused intent.
    /// A word already on that intent stays with the meat list.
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

    /// The closer picture draws this id. An open picture draws every id.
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

    /// An intent joined either way, or named by a meat word of the focus.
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

    /// The canvas cards this intent cites.
    /// A card in the evidence is cited when the row names this intent or one of its meat words.
    /// A card in the carries is cited when the row names this intent.
    /// The same card is returned once. Evidence comes first.
    /// A name that is not an intent returns an empty list.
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

    /// Every stored edge. A loose edge is one whose source is meat.
    pub fn held_edges(&self) -> Vec<(String, String, String)> {
        let mut rows = self.loose_edges.clone();
        for node in &self.intents {
            for (relation, target) in &node.edges {
                rows.push((node.name.clone(), relation.clone(), target.clone()));
            }
        }
        rows
    }

    pub fn evidence_rows(&self) -> Vec<(String, String, String)> {
        self.evidence.clone()
    }

    pub fn carry_rows(&self) -> Vec<(String, String)> {
        self.carries.clone()
    }

    pub fn referent_rows(&self) -> Vec<(String, String, Vec<String>)> {
        self.referents.clone()
    }

    /// An edge whose source may be meat. Either end may be meat.
    /// Two intents use [`add_edge`]. A meat end is kept as a loose edge.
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

    fn tether_word(&mut self, word: &str, intent: &str) {
        self.touch();
        if let Some(pair) = self.word_intent.iter_mut().find(|(held, _)| held == word) {
            pair.1 = intent.to_string();
        } else {
            self.word_intent.push((word.to_string(), intent.to_string()));
        }
    }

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

    /// Two surface words stay one referent on the same intent.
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

    /// The sentence that blocks one act. A clear act returns none.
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

    fn refused(act: &str, detail: &str) -> String {
        format!("{act} is not possible. {detail}")
    }

    fn intent_act(&self, id: Option<&str>, act: &str) -> Option<String> {
        match id {
            Some(id) if self.has_intent(id) => None,
            _ => Some(Self::refused(act, &format!("{act} acts on an intent."))),
        }
    }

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

    fn split_block(&self, word: Option<&str>) -> Option<String> {
        let Some(word) = word.filter(|word| self.is_meat(word)) else {
            return Some(Self::refused("Split", "Split acts on a meat word."));
        };
        if self.meat_referent(word).is_none() {
            return Some(Self::refused("Split", &format!("{word} is not a shared referent.")));
        }
        None
    }

    fn merge_block(&self, first: Option<&str>, second: Option<&str>) -> Option<String> {
        match (first, second) {
            (Some(first), Some(second)) if self.is_meat(first) && self.is_meat(second) => None,
            _ => Some(Self::refused("Merge", "Merge acts on two meat words.")),
        }
    }

    fn is_meat(&self, word: &str) -> bool {
        !word.is_empty()
            && (self.tether(word).is_some() || self.word_links.iter().any(|(held, _)| held == word))
    }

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

    /// Other intents this intent joins. A relation either way, a shared referent, or a linked meat word.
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

    fn linked(&self, id: &str, other: &str) -> bool {
        let Some(node) = self.intent(id) else {
            return false;
        };
        node.words
            .iter()
            .any(|meat| self.word_edges(&meat.word).iter().any(|end| end == other))
    }

    fn edge_touches(&self, id: &str) -> bool {
        self.edges_touching(id).iter().next().is_some()
    }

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

    fn pull_word(&mut self, word: &str) {
        for node in &mut self.intents {
            node.words.retain(|meat| meat.word != word);
        }
        self.word_intent.retain(|(held, _)| held != word);
        self.word_links.retain(|(held, _)| held != word);
    }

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

    fn seat_meat(&mut self, intent_id: &str, word: &str) {
        if !self.has_intent(intent_id) || word.is_empty() || word == intent_id || self.has_intent(word) {
            return;
        }
        let _ = self.add_word(intent_id, word);
    }

    /// A meat word leaves its referent and keeps its own.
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

    /// The second meat word takes the first word's referent.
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

    /// One meat word becomes an intent. A pinned holder stays meat.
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

    /// One joined intent becomes meat on every intent it joins.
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

    pub fn pin(&mut self, name: &str) -> bool {
        self.toggle_flag(name, "pin")
    }

    pub fn reject(&mut self, name: &str) -> bool {
        self.toggle_flag(name, "reject")
    }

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
                    node.quiet = true;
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

    pub fn pinned(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|n| n.pinned)
    }

    pub fn rejected(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|n| n.rejected)
    }

    pub fn disabled(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|node| node.disabled)
    }

    pub fn set_disabled(&mut self, name: &str, on: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.disabled = on;
        true
    }

    pub fn set_rejected(&mut self, name: &str, on: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.rejected = on;
        true
    }

    pub fn set_pinned(&mut self, name: &str, on: bool) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.pinned = on;
        true
    }

    pub fn excluded(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|n| n.excluded)
    }

    pub fn quiet(&self, name: &str) -> bool {
        self.intent(name).is_some_and(|n| n.quiet)
    }

    /// The stored mark. A missing aim is an empty string. A new aim is `stated`.
    pub fn mark(&self, name: &str) -> &str {
        self.intent(name).map(|node| node.mark.as_str()).unwrap_or("")
    }

    /// Stores `stated` or `inferred`. Any other word leaves the aim as it stands.
    pub fn set_mark(&mut self, name: &str, mark: &str) {
        if mark != "stated" && mark != "inferred" {
            return;
        }
        if let Some(node) = self.intent_mut(name) {
            node.mark = mark.to_string();
        }
    }

    pub fn color(&self, name: &str) -> Option<&str> {
        self.intent(name).and_then(|n| n.color.as_deref())
    }

    pub fn set_color(&mut self, name: &str, color: Option<String>) -> bool {
        let Some(node) = self.intent_mut(name) else {
            return false;
        };
        node.color = color;
        true
    }

    /// Stores the flag. The stored color stays.
    /// Load and vacant use this path. [`Self::exclude`] and [`Self::include`] speak.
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

    /// Sets the flag and speaks `excluded` for each cited card.
    /// A card another excluded intent already holds stays off this speak.
    /// A missing intent returns. An intent that already carries the flag returns.
    pub fn exclude(&mut self, name: &str) {
        if !self.has_intent(name) || self.excluded(name) {
            return;
        }
        self.intent_mut(name).unwrap().excluded = true;
        self.speak(name, NoticeMark::Excluded);
    }

    /// Clears the flag and speaks `included` for each cited card.
    /// A card another excluded intent still holds stays off this speak.
    /// A missing intent returns. An intent that is already clear returns.
    pub fn include(&mut self, name: &str) {
        if !self.has_intent(name) || !self.excluded(name) {
            return;
        }
        self.intent_mut(name).unwrap().excluded = false;
        self.speak(name, NoticeMark::Included);
    }

    /// The speaks waiting for the canvas. The queue is empty after this call.
    pub fn take_notices(&mut self) -> Vec<(String, NoticeMark)> {
        std::mem::take(&mut self.notices)
    }

    fn speak(&mut self, name: &str, mark: NoticeMark) {
        let cards = self.referenced_cards(name);
        for card in cards {
            if self.held_by_another(name, &card) {
                continue;
            }
            self.notices.push((card, mark));
        }
    }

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

    pub fn acts(&self) -> &[StoredAct] {
        &self.acts
    }

    /// Words split on spaces. Glue leaves. A stored color and a stored pin stay.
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

    pub fn mood_live(&self) -> bool {
        self.mood_live
    }

    pub fn mood_aim(&self, name: &str) -> bool {
        self.mood_aims.iter().any(|aim| aim.eq_ignore_ascii_case(name))
    }

    pub fn mood_spent(&self, name: &str) -> bool {
        self.mood_spent.iter().any(|spent| spent.eq_ignore_ascii_case(name))
    }

    pub fn mood_line(&self) -> &str {
        &self.mood_line
    }

    pub fn mood_aims(&self) -> &[String] {
        &self.mood_aims
    }

    /// A graph that holds only bare mood seeds. An empty graph is not this case.
    /// Meat, an edge, evidence, a carry, or a referent is a walked graph.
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

    /// An intent, or a meat word already tethered. A birth of that name stays meat.
    pub fn is_node(&self, name: &str) -> bool {
        self.has_intent(name)
            || self.tether(name).is_some()
            || self.word_links.iter().any(|(word, _)| word == name)
    }

    /// One meat word leaves the aim. The other words stay.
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

    /// Seats the mood words. A live switch keeps each word as an intent.
    /// A quiet switch disables a mood intent that is already painted.
    /// A mood word that is not painted yet stays excluded.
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
                    // @aa-sdd L40 aetheris-plan-f-463.001.md FINESSE:f-463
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
        // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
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
                // @aa-sdd L40 aetheris-plan-f-399.001.md FINESSE:f-399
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

    /// Removes one intent, including a pin, and every edge that names it.
    // @aa-sdd L40 aetheris-plan-f-463.001.md FINESSE:f-463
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

    /// A quiet Load arms the next live seat. The words stay off the graph until that turn.
    pub fn arm_mood_turn(&mut self) {
        self.touch();
        self.mood_turn = true;
        self.mood_new = false;
    }

    /// True when the live mood words are still waiting for the next turn to birth them.
    pub fn mood_new(&self) -> bool {
        self.mood_new
    }

    /// Clears the new-mood mark once every live aim is an intent.
    /// A birth that missed a word leaves the mark for the following turn.
    pub fn settle_mood_new(&mut self) {
        if !self.mood_new {
            return;
        }
        if self.mood_aims.iter().all(|aim| self.has_intent(aim)) {
            self.mood_new = false;
            self.mood_turn = false;
        }
    }

    /// Drops the mood seat. A graph load calls this before the stored rows pour.
    /// The stored rows stay as they were saved. The call does not speak.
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

fn next_edit() -> u64 {
    use std::sync::atomic::{AtomicU64, Ordering};
    static NEXT: AtomicU64 = AtomicU64::new(1);
    NEXT.fetch_add(1, Ordering::Relaxed)
}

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

pub fn is_glue(word: &str) -> bool {
    GLUE.contains(&word)
}

/// Java `UUID.nameUUIDFromBytes`. The bytes are UTF-8. The text is the version-3 form.
pub fn name_uuid(data: &[u8]) -> String {
    let mut md = md5(data);
    md[6] = (md[6] & 0x0f) | 0x30;
    md[8] = (md[8] & 0x3f) | 0x80;
    format!(
        "{:02x}{:02x}{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}{:02x}{:02x}{:02x}{:02x}",
        md[0], md[1], md[2], md[3], md[4], md[5], md[6], md[7], md[8], md[9], md[10], md[11], md[12], md[13], md[14], md[15]
    )
}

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

    #[test]
    fn m1_one_instance_holds_one_conversation() {
        let model = GraphModel::new("talk");
        assert_eq!(model.conversation(), "talk");
        assert_eq!(model.intent_count(), 0);
    }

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

    #[test]
    fn m3_a_pinned_intent_stays() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.pin("house");
        assert!(!model.drop_intent("house"));
        assert!(model.has_intent("house"));
    }

    #[test]
    fn m4_pulls_against_is_one_directed_edge() {
        let mut model = GraphModel::new("talk");
        model.add_intent("a");
        model.add_intent("b");
        assert!(model.add_edge("a", "pulls against", "b"));
        assert!(model.targets("b", "pulls against").is_empty());
    }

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

    #[test]
    fn m6_glue_leaves() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        assert!(!model.add_word("house", "the"));
        model.update_words("house", "the bird and a lane");
        let words: Vec<_> = model.intent("house").unwrap().words.iter().map(|w| w.word.as_str()).collect();
        assert_eq!(words, vec!["bird", "lane"]);
    }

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

    #[test]
    fn m9_a_word_can_be_named_on_two_intents() {
        let mut model = GraphModel::new("talk");
        model.add_intent("a");
        model.add_intent("b");
        assert!(model.add_word("a", "lane"));
        assert!(model.add_word("b", "lane"));
    }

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

    /// A word that leaves the line leaves the graph. A pin does not keep it.
    /// The same words on a quiet switch stay, and the pin stays.
    /// An empty line leaves no mood intent. A remaining house intent is not mood-only.
    // @aa-sdd L40 aetheris-plan-f-463.001.md FINESSE:f-463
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

    fn spoke(rows: Vec<(String, NoticeMark)>) -> (Vec<String>, Vec<String>) {
        let cards = rows.iter().map(|(card, _)| card.clone()).collect();
        let marks = rows.iter().map(|(_, mark)| mark.word().to_string()).collect();
        (cards, marks)
    }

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

    /// A new mood keeps a bare aim that is already an intent. An unborn aim stays off.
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
}

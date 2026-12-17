//! One graph load. The brief is the Java intent ask. A cold load sends the deep grammar ahead of that ask. A passing reply fills the model.

use std::sync::OnceLock;

use crate::graph::model::GraphModel;

const ACTS: &[&str] = &["born", "reinforced", "revised", "retired"];
const SHIFTS: &[&str] = &["added", "dropped", "changed"];
const MOOD_OPENER: &str = "I'm opening a window with this atmosphere\u{2026} would you like to step in with me?";
const MOOD_CLOSER: &str = "Shape your replies around this mood \u{2014} let it breathe through the words.";
const MOOD_GROUP: &str = "Do not write a mood group in the reply.";
const MAP_CHECK: &str = "This is an intent mapping check.";

/// Java `GraphGrokDoor.deepPreamble`. One trailing newline is already gone.
const DEEP_PREAMBLE: &str = include_str!("deep_preamble.txt");

/// Java `GraphGrokDoor.preamble`. One trailing newline is already gone.
const FAST_PREAMBLE: &str = include_str!("fast_preamble.txt");

/// The deep grammar. Fast sends [`fast_preamble`].
pub fn deep_preamble() -> &'static str {
    static RENDERED: OnceLock<String> = OnceLock::new();
    RENDERED.get_or_init(|| render_grammar(DEEP_PREAMBLE)).as_str()
}

/// The fast grammar. The whole grammar. Deep sends [`deep_preamble`].
pub fn fast_preamble() -> &'static str {
    static RENDERED: OnceLock<String> = OnceLock::new();
    RENDERED.get_or_init(|| render_grammar(FAST_PREAMBLE)).as_str()
}

/// The preamble for the walk flag. True is the fast preamble. False is the deep preamble.
pub fn grammar_for(fast: bool) -> &'static str {
    if fast {
        fast_preamble()
    } else {
        deep_preamble()
    }
}

/// The preferred count is `casserole.graph.aim-words`. The cap is `casserole.graph.aim-words-max`.
fn render_grammar(template: &str) -> String {
    let (preferred, max) = aim_limits();
    template
        .replace("{{aim-words-max}}", &max.to_string())
        .replace("{{aim-words}}", &preferred.to_string())
}

/// A missing preferred count reads 3. A missing cap reads 4. A cap below 1 reads 1. A cap above 8 reads 8.
pub fn aim_limits_of(text: &str) -> (i32, i32) {
    let mut preferred = 3i32;
    let mut max = 4i32;
    if let Ok(value) = serde_yaml::from_str::<serde_yaml::Value>(text) {
        if let Some(held) = value
            .get("casserole")
            .and_then(|node| node.get("graph"))
            .and_then(|node| node.get("aim-words"))
            .and_then(serde_yaml::Value::as_i64)
        {
            preferred = held as i32;
        }
        if let Some(cap) = value
            .get("casserole")
            .and_then(|node| node.get("graph"))
            .and_then(|node| node.get("aim-words-max"))
            .and_then(serde_yaml::Value::as_i64)
        {
            max = cap as i32;
        }
    }
    if max < 1 {
        max = 1;
    }
    if max > 8 {
        max = 8;
    }
    if preferred < 1 {
        preferred = 1;
    }
    if preferred > max {
        preferred = max;
    }
    (preferred, max)
}

fn aim_limits() -> (i32, i32) {
    static HELD: OnceLock<(i32, i32)> = OnceLock::new();
    *HELD.get_or_init(|| {
        let path = std::path::Path::new(env!("CARGO_MANIFEST_DIR"))
            .join("../../../src/main/resources/application.yaml");
        match std::fs::read_to_string(path) {
            Ok(text) => aim_limits_of(&text),
            Err(_) => (3, 4),
        }
    })
}

fn aim_words_max() -> usize {
    aim_limits().1 as usize
}

/// The pool boot for the walk flag. True keeps `dsl`. False keeps `dsl-deep`.
pub fn boot_for(fast: bool) -> &'static str {
    if fast {
        "dsl"
    } else {
        "dsl-deep"
    }
}

/// One DSL session. A cold ask sends the preamble once. A warm ask continues the hold.
/// An ask in flight keeps the text that ask sent. A quiet session keeps the hold.
/// A quiet ask leaves a stored mood block off the hold. An ask that carries the block leaves it.
pub struct DslSession {
    held: String,
    pending: String,
    warm: bool,
    sent: String,
    flying: bool,
    /// Deep is the grammar until a walk selects Fast. A later ask of this session keeps that choice.
    grammar_set: bool,
    fast_grammar: bool,
}

impl Default for DslSession {
    fn default() -> Self {
        Self {
            held: String::new(),
            pending: String::new(),
            warm: false,
            sent: String::new(),
            flying: false,
            grammar_set: true,
            fast_grammar: false,
        }
    }
}

impl DslSession {
    /// The next ask sends the preamble. The window this session holds is cleared.
    pub fn begin(&mut self) {
        self.held.clear();
        self.pending.clear();
        self.warm = false;
        self.sent.clear();
        self.flying = false;
    }

    /// The grammar this session already chose.
    /// The first Fast after Deep opens a new session. Deep after Fast does the same.
    /// The same grammar leaves the hold.
    pub fn use_grammar(&mut self, fast: bool) {
        if self.grammar_set && self.fast_grammar != fast {
            self.begin();
        }
        self.fast_grammar = fast;
        self.grammar_set = true;
    }

    /// A cold session is the preamble, a newline, and the ask.
    /// A warm session is the held text and the ask.
    /// That text is the window while the ask is in flight.
    /// A quiet ask leaves a stored mood block off that text.
    pub fn compose(&mut self, preamble: &str, ask: &str) -> String {
        self.pending = ask.to_string();
        if self.warm && !ask_carries_mood(ask) {
            // @aa-sdd L40 aetheris-plan-f-414.001.md FINESSE:f-414
            self.held = drop_quiet_mood(&self.held);
        }
        let sent = if !self.warm {
            let mut sent = String::with_capacity(preamble.len() + 1 + ask.len());
            sent.push_str(preamble);
            sent.push('\n');
            sent.push_str(ask);
            sent
        } else {
            let mut sent = String::with_capacity(self.held.len() + ask.len());
            sent.push_str(&self.held);
            sent.push_str(ask);
            sent
        };
        self.sent = sent.clone();
        self.flying = true;
        sent
    }

    /// The DSL window. An ask in flight is the text that ask sent.
    /// A quiet session is the hold. A new session is empty.
    pub fn context(&self) -> String {
        if self.flying {
            self.sent.clone()
        } else {
            self.held.clone()
        }
    }

    /// A finished ask stays. The window labels stay. The words on those lines leave.
    /// A thrown ask does not call this method.
    /// A quiet ask leaves a stored mood block off the hold.
    pub fn land(&mut self, sent: &str, reply: &str) {
        let block = if reply.is_empty() {
            String::new()
        } else {
            format!("assistant\n{reply}\n\n")
        };
        let ask = self.pending.clone();
        let mut kept = held_ask(&ask);
        let mut prefix = if !ask.is_empty() && sent.ends_with(ask.as_str()) {
            sent[..sent.len() - ask.len()].to_string()
        } else {
            sent.to_string()
        };
        if !ask_carries_mood(&ask) {
            // @aa-sdd L40 aetheris-plan-f-414.001.md FINESSE:f-414
            prefix = drop_quiet_mood(&prefix);
            kept = drop_quiet_mood(&kept);
        }
        self.held = prefix + &kept + &block;
        self.warm = true;
        self.flying = false;
        self.sent.clear();
    }
}

struct ReadLine<'a> {
    text: &'a str,
    next: usize,
}

fn read_line(text: &str, at: usize) -> Option<ReadLine<'_>> {
    if at >= text.len() {
        return None;
    }
    let rest = &text[at..];
    let end = rest.find('\n').map(|cut| at + cut).unwrap_or(text.len());
    let mut line = &text[at..end];
    if line.ends_with('\r') {
        line = &line[..line.len() - 1];
    }
    let next = if end < text.len() { end + 1 } else { end };
    Some(ReadLine { text: line, next })
}

/// A line that is exactly `mood:` is the block this walk writes while the mood is live.
fn ask_carries_mood(ask: &str) -> bool {
    let mut at = 0;
    while let Some(line) = read_line(ask, at) {
        if line.text == "mood:" {
            return true;
        }
        if line.next <= at {
            break;
        }
        at = line.next;
    }
    false
}

/// The index just after the mood block. The shape is the block `step_ask` writes.
/// A line that is not that shape returns none, and the caller keeps the line.
fn mood_block_end(text: &str, mut at: usize) -> Option<usize> {
    loop {
        let line = read_line(text, at)?;
        if line.text.starts_with("- ") {
            if line.next <= at {
                return None;
            }
            at = line.next;
            continue;
        }
        if line.text != MOOD_OPENER {
            return None;
        }
        at = line.next;
        break;
    }
    let mood_line = read_line(text, at)?;
    at = mood_line.next;
    let closer = read_line(text, at)?;
    if closer.text != MOOD_CLOSER {
        return None;
    }
    at = closer.next;
    if let Some(tail) = read_line(text, at) {
        if tail.text.contains(MOOD_GROUP) {
            at = tail.next;
        }
    }
    Some(at)
}

fn push_line(out: &mut String, text: &str, at: usize, end: usize, nl: bool) {
    out.push_str(&text[at..end]);
    if nl {
        out.push('\n');
    }
}

/// A quiet ask drops the mood block and a stored mapping check.
/// The assistant reply stays. A line outside that block stays.
fn drop_quiet_mood(text: &str) -> String {
    if !text.contains("mood:") && !text.contains(MAP_CHECK) {
        return text.to_string();
    }
    let mut out = String::with_capacity(text.len());
    let mut changed = false;
    let mut assistant = false;
    let mut at = 0;
    while at < text.len() {
        let rest = &text[at..];
        let rel = rest.find('\n');
        let end = rel.map(|cut| at + cut).unwrap_or(text.len());
        let nl = rel.is_some();
        let mut line = &text[at..end];
        if line.ends_with('\r') {
            line = &line[..line.len() - 1];
        }
        let next = if nl { end + 1 } else { end };
        if assistant {
            if line == "intent-ask: 1" {
                assistant = false;
            } else {
                push_line(&mut out, text, at, end, nl);
                at = next;
                continue;
            }
        }
        if line == "assistant" {
            assistant = true;
            push_line(&mut out, text, at, end, nl);
            at = next;
            continue;
        }
        if line == "mood:" {
            if let Some(skip) = mood_block_end(text, next) {
                changed = true;
                at = skip;
                continue;
            }
        }
        if line.starts_with(MAP_CHECK) {
            changed = true;
            at = next;
            continue;
        }
        push_line(&mut out, text, at, end, nl);
        if next <= at {
            break;
        }
        at = next;
    }
    if changed {
        out
    } else {
        text.to_string()
    }
}

/// A later round keeps the turn label and drops the words after it.
pub fn held_ask(ask: &str) -> String {
    if ask.is_empty() {
        return String::new();
    }
    let mut out = String::with_capacity(ask.len());
    let mut at = 0;
    let mut window = false;
    while at < ask.len() {
        let rest = &ask[at..];
        let end = rest.find('\n').map(|cut| at + cut).unwrap_or(ask.len());
        let mut line = &ask[at..end];
        if line.ends_with('\r') {
            line = &line[..line.len() - 1];
        }
        let nl = end < ask.len();
        if line == "window:" {
            window = true;
            out.push_str(line);
        } else if window && line.starts_with("- ") {
            let cut = line[2..].find(' ').map(|index| index + 2);
            out.push_str(cut.map(|index| &line[..index]).unwrap_or(line));
        } else {
            window = false;
            out.push_str(line);
        }
        if nl {
            out.push('\n');
        }
        if end == ask.len() {
            break;
        }
        at = end + 1;
    }
    out
}

/// The words of one conversation turn, oldest first.
#[derive(Clone)]
pub struct GraphTurn {
    pub label: String,
    pub words: String,
    /// The vault cell id. Empty when the turn has no card.
    pub card: String,
    /// True when this turn still sits in the context window.
    pub carried: bool,
}

/// The walk one sealed canvas chooses.
/// An empty list does not ask. A phrase graph does not ask.
/// An empty graph, or a graph that holds only mood seeds, walks fresh from the first turn.
/// A graph that already holds an aim asks once for the newest turn.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum SealAsk {
    Quiet,
    Fresh,
    Newest,
}

/// Choose the seal. The caller still gates Enable Graph, the vault user, and a walk already in flight.
pub fn seal_ask(model: &GraphModel, turns: &[GraphTurn]) -> SealAsk {
    if turns.is_empty() || phrase_graph(model) {
        return SealAsk::Quiet;
    }
    if model.intent_count() == 0 || model.mood_only() {
        SealAsk::Fresh
    } else {
        SealAsk::Newest
    }
}

/// The window for an opening of `turn`. Carried earlier turns, then the sealed turn.
pub fn opening_window(turns: &[GraphTurn], newest: usize) -> Vec<GraphTurn> {
    let mut window = Vec::new();
    for (index, turn) in turns.iter().enumerate() {
        if index == newest {
            break;
        }
        if turn.carried {
            window.push(turn.clone());
        }
    }
    if let Some(turn) = turns.get(newest) {
        window.push(turn.clone());
    }
    window
}

/// The window for one ask. A new mood intent hears every turn through this one.
/// A carried mark does not drop an earlier turn in that case.
/// Opening fresh with no new mood hears only the turn at index zero.
pub fn step_window(mood_new: bool, turns: &[GraphTurn], at: usize) -> Vec<GraphTurn> {
    if at >= turns.len() {
        return Vec::new();
    }
    if mood_new {
        return turns_through(turns, at);
    }
    if at == 0 {
        vec![turns[0].clone()]
    } else {
        opening_window(turns, at)
    }
}

/// Every turn from the start through `newest`, including a turn that is not carried.
pub fn turns_through(turns: &[GraphTurn], newest: usize) -> Vec<GraphTurn> {
    let end = (newest + 1).min(turns.len());
    turns[..end].to_vec()
}

/// A mood aim that is still a bare intent.
/// Meat, an edge, evidence, a carry, or a referent means the ask has already related it.
fn bare_aim(model: &GraphModel, id: &str) -> bool {
    model.bare_aim(id)
}

/// An unborn aim is open. A bare mood intent on a graph that already holds another aim is open.
/// A quiet switch is closed. A mood aim that already carries meat, an edge, evidence, a carry, or a referent is closed.
pub fn mood_open(model: &GraphModel) -> bool {
    if model.mood_new() {
        return true;
    }
    if !model.mood_live() {
        return false;
    }
    let mut bare = false;
    let mut other = false;
    for id in model.intent_ids() {
        if model.mood_aim(&id) {
            if bare_aim(model, &id) {
                bare = true;
            }
        } else if !model.mood_spent(&id) {
            other = true;
        }
    }
    bare && other
}

/// Bare mood intents already on the graph. An unborn aim stays off this list.
/// A quiet switch returns an empty list.
// @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
pub fn seated_bare_mood(model: &GraphModel) -> Vec<String> {
    if !model.mood_live() && !model.mood_new() {
        return Vec::new();
    }
    model
        .mood_aims()
        .iter()
        .filter(|aim| model.has_intent(aim) && bare_aim(model, aim))
        .cloned()
        .collect()
}

/// The turns this ask hears. A reactivated mood aim hears every turn through the one being asked.
/// A mapping check keeps the window the caller built.
fn mood_span(model: &GraphModel, all: &[GraphTurn], window: &[GraphTurn], opening: &str) -> Vec<GraphTurn> {
    if opening == "map" || !mood_open(model) || all.is_empty() || window.is_empty() {
        return window.to_vec();
    }
    let newest = window.last().expect("window");
    let index = all
        .iter()
        .rposition(|turn| turn.label == newest.label && turn.card == newest.card)
        .or_else(|| all.iter().rposition(|turn| turn.label == newest.label));
    let Some(index) = index else {
        return window.to_vec();
    };
    let span = turns_through(all, index);
    if span.is_empty() {
        window.to_vec()
    } else {
        span
    }
}

/// Turns still sitting after the ask at `index`. The last ask hears zero.
pub fn turns_left(count: usize, index: usize) -> i32 {
    if index >= count {
        0
    } else {
        (count - index - 1) as i32
    }
}

/// One id for each turn. A card id wins. An empty card uses the label.
/// A blank id is left out. A repeated id is left out.
pub fn turn_ids(turns: &[GraphTurn]) -> Vec<String> {
    let mut ids = Vec::new();
    for turn in turns {
        let mut id = turn.card.clone();
        if id.is_empty() {
            id = turn.label.clone();
        }
        if id.is_empty() || ids.iter().any(|held| held == &id) {
            continue;
        }
        ids.push(id);
    }
    ids
}

/// Armed turns that are not in the live walk.
pub fn pending_count(armed: &[String], walking: &[String]) -> i32 {
    armed
        .iter()
        .filter(|id| !walking.iter().any(|held| held == *id))
        .count() as i32
}

/// The foot count. A positive load count wins. A zero load count shows the waiting cards.
pub fn shown_pending(load_left: i32, waiting: i32) -> i32 {
    if load_left > 0 {
        load_left
    } else {
        waiting
    }
}

/// The ask Java sends for one window. An empty list is an empty string.
pub fn brief(turns: &[GraphTurn]) -> String {
    if turns.is_empty() {
        return String::new();
    }
    let opening = if turns.len() == 1 { "fresh" } else { "import" };
    let mut body = String::from("intent-ask: 1\n");
    body.push_str("opening: ");
    body.push_str(opening);
    body.push('\n');
    if opening == "import" {
        body.push_str("step: 1 of 1\n");
    }
    let newest = turns.last().expect("turn");
    body.push_str("turn: ");
    body.push_str(&newest.label);
    body.push('\n');
    body.push_str("window:\n");
    for turn in turns {
        body.push_str("- ");
        body.push_str(&turn.label);
        body.push(' ');
        body.push_str(&one_line(&turn.words));
        body.push('\n');
    }
    body.push_str("already-read:\n- none\n");
    body.push_str("graph:\n- none\n");
    body.push_str("quiet:\n- none\n");
    body.push_str("constraint:\n- none\n");
    body
}

/// One step of a load. The first window uses `fresh`. A later window uses `turn`.
/// Opening `turn` omits already-read. An empty already-read group is omitted.
/// The graph list is the aims already accepted. The second word is the stored mark.
pub fn step_ask(model: &GraphModel, all: &[GraphTurn], window: &[GraphTurn], opening: &str) -> String {
    if window.is_empty() {
        return String::new();
    }
    // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
    let span = mood_span(model, all, window, opening);
    let mut body = String::from("intent-ask: 1\n");
    body.push_str("opening: ");
    body.push_str(opening);
    body.push('\n');
    let newest = span.last().expect("window");
    body.push_str("turn: ");
    body.push_str(&newest.label);
    body.push('\n');
    body.push_str("window:\n");
    for turn in &span {
        body.push_str("- ");
        body.push_str(&turn.label);
        body.push(' ');
        body.push_str(&one_line(&turn.words));
        body.push('\n');
    }
    if opening != "turn" && opening != "map" {
        let mut earlier = String::new();
        if let Some(first) = span.first() {
            for turn in all {
                if turn.label == first.label {
                    break;
                }
                if span.iter().any(|row| row.label == turn.label) {
                    continue;
                }
                earlier.push_str("- ");
                earlier.push_str(&turn.label);
                earlier.push('\n');
            }
        }
        if !earlier.is_empty() {
            body.push_str("already-read:\n");
            body.push_str(&earlier);
        }
    }
    body.push_str("graph:\n");
    let mut named = false;
    for id in model.intent_ids() {
        if model.quiet(&id) {
            continue;
        }
        let mark = if model.mark(&id) == "inferred" {
            "inferred"
        } else {
            "stated"
        };
        body.push_str("- ");
        body.push_str(&bracket(&id));
        body.push(' ');
        body.push_str(mark);
        body.push('\n');
        named = true;
    }
    if !named {
        body.push_str("- none\n");
    }
    body.push_str("quiet:\n");
    let mut quiet = false;
    for id in model.intent_ids() {
        if model.quiet(&id) {
            body.push_str("- ");
            body.push_str(&id);
            body.push('\n');
            quiet = true;
        }
    }
    if !quiet {
        body.push_str("- none\n");
    }
    body.push_str("constraint:\n");
    let mut held = false;
    for id in model.intent_ids() {
        if model.pinned(&id) {
            body.push_str("- pin ");
            body.push_str(&id);
            body.push('\n');
            held = true;
        }
        if model.excluded(&id) {
            body.push_str("- exclude ");
            body.push_str(&id);
            body.push('\n');
            held = true;
        }
        if model.rejected(&id) {
            body.push_str("- reject ");
            body.push_str(&id);
            body.push('\n');
            held = true;
        }
    }
    if !held {
        body.push_str("- none\n");
    }
    if model.mood_live() {
        body.push_str("mood:\n");
        for aim in model.mood_aims() {
            body.push_str("- ");
            body.push_str(&bracket(aim));
            body.push('\n');
        }
        body.push_str(MOOD_OPENER);
        body.push('\n');
        body.push_str(&one_line(model.mood_line()));
        body.push('\n');
        body.push_str(MOOD_CLOSER);
        body.push('\n');
        // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
        if model.mood_new() {
            body.push_str("An aim that is not on the graph yet is a new intent node. ");
            body.push_str("Insert each new aim through this ask. ");
            body.push_str("Resolve each new aim against the turns up to this point. ");
            body.push_str("Do not write a mood group in the reply.\n");
        } else if mood_open(model) {
            // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
            body.push_str("Resolve each mood aim against the turns up to this point. ");
            body.push_str("Do not retire them. Do not drop them. ");
            body.push_str("Do not write a mood group in the reply.\n");
        } else {
            body.push_str("These aims are already intents. Do not retire them. Do not drop them. ");
            body.push_str("Relate another aim when the cell sits with that mood. ");
            body.push_str("Do not write a mood group in the reply.\n");
        }
    }
    if opening == "map" {
        body.push_str("This is an intent mapping check. The graph stays. Do not reload it. ");
        body.push_str("Re-read how the aims sit across this window against the mood. ");
        body.push_str("A relation may change. Omit a birth you are not sure of.\n");
    }
    body
}

/// The first seat records the words and does not ask. A later change asks only while the mood is live.
pub struct MoodToken {
    pub seen: bool,
    pub ask: bool,
}

/// A quiet switch does not ask. The same words do not ask.
pub fn mood_token_check(seen: bool, prior: &[String], next: &[String], live: bool) -> MoodToken {
    if !seen {
        return MoodToken { seen: true, ask: false };
    }
    let changed = prior.len() != next.len()
        || prior
            .iter()
            .zip(next.iter())
            .any(|(one, two)| !one.eq_ignore_ascii_case(two));
    MoodToken {
        seen: true,
        ask: live && changed,
    }
}

/// The turns that still sit in the context window. A turn that is not carried stays out.
pub fn map_window(turns: &[GraphTurn]) -> Vec<GraphTurn> {
    turns
        .iter()
        .filter(|turn| turn.carried)
        .cloned()
        .collect()
}

fn bracket(name: &str) -> String {
    if name.split_whitespace().count() > 1 {
        format!("[{name}]")
    } else {
        name.to_string()
    }
}

/// What one reply does to the step. A repair is the next ask. A miss leaves the model.
pub enum Settle {
    Apply(String),
    Repair(String),
    Miss,
}

/// The reply, or the thought, or one repair. A second miss leaves the step.
/// The wire reply is landed by the caller either way. This function does not land it.
/// The fast grammar is the grammar this function reads.
pub fn settle(
    model: &GraphModel,
    known: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    reply: &str,
    thought: &str,
    ask: &str,
    repaired: bool,
) -> Settle {
    settle_grammar(
        model, known, window, opening, reply, thought, ask, repaired, true,
    )
}

/// The reply, or the thought, or one repair, on the grammar the walk sent.
/// Fast reads supports, refines, contains, and pulls against.
/// Deep also reads sits, heads, founded, parent, and partner.
// @aa-sdd L40 aetheris-plan-f-444.001.md FINESSE:f-444
pub fn settle_grammar(
    model: &GraphModel,
    known: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    reply: &str,
    thought: &str,
    ask: &str,
    repaired: bool,
    fast: bool,
) -> Settle {
    if fault_grammar(model, known, window, opening, reply, fast).is_none() {
        return Settle::Apply(reply.to_string());
    }
    if !thought.is_empty() && fault_grammar(model, known, window, opening, thought, fast).is_none()
    {
        return Settle::Apply(thought.to_string());
    }
    if repaired {
        return Settle::Miss;
    }
    let problem = fault_grammar(model, known, window, opening, reply, fast).unwrap_or("missing block");
    Settle::Repair(repair(problem, ask))
}

/// The one repair. The original ask follows the rule. The first reply's talk stays out.
pub fn repair(problem: &str, ask: &str) -> String {
    format!("intent-repair: 1\nfault: {problem}\nrule: {}\n{ask}", rule_for(problem))
}

/// A null return is a passing block. The fast grammar is the grammar this function reads.
pub fn fault(
    model: &GraphModel,
    known: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    reply: &str,
) -> Option<&'static str> {
    fault_grammar(model, known, window, opening, reply, true)
}

/// A null return is a passing block on the grammar the walk sent.
/// Fast reads supports, refines, contains, and pulls against.
/// Deep also reads sits, heads, founded, parent, and partner.
// @aa-sdd L40 aetheris-plan-f-444.001.md FINESSE:f-444
pub fn fault_grammar(
    model: &GraphModel,
    known: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    reply: &str,
    fast: bool,
) -> Option<&'static str> {
    let Some(mut pass) = read(reply, fast) else {
        return Some("missing block");
    };
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    let held = mood_held(model, &pass);
    let pinned = pinned_drop(model, &pass);
    let name_only = forbidden_aim(&pass) && !legal_write(&pass);
    prepare(model, known, opening, &mut pass);
    fault_ready(model, &pass, held, pinned, name_only)
}

/// A parsed block writes the model. Births run before relations. A missing block writes nothing.
/// The caller runs [`fault`] first. This function still applies a block that would have faulted.
/// The fast grammar is the grammar this function reads.
pub fn apply_pass(model: &mut GraphModel, reply: &str, known: &[GraphTurn], window: &[GraphTurn]) {
    apply_grammar(model, reply, known, window, true);
}

/// A parsed block writes the model on the grammar the walk sent.
/// Fast reads supports, refines, contains, and pulls against.
/// Deep also reads sits, heads, founded, parent, and partner.
// @aa-sdd L40 aetheris-plan-f-444.001.md FINESSE:f-444
pub fn apply_grammar(
    model: &mut GraphModel,
    reply: &str,
    known: &[GraphTurn],
    window: &[GraphTurn],
    fast: bool,
) {
    apply_opened(model, reply, known, window, fast, "turn");
}

/// A parsed block writes the passing lines. Opening fresh keeps a birth.
// @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
pub fn apply_opened(
    model: &mut GraphModel,
    reply: &str,
    known: &[GraphTurn],
    window: &[GraphTurn],
    fast: bool,
    opening: &str,
) {
    let Some(mut pass) = read(reply, fast) else {
        return;
    };
    prepare(model, known, opening, &mut pass);
    apply_parsed(model, known, window, &pass);
}

struct Pass {
    saw_act: bool,
    saw_shift: bool,
    bad_shift: bool,
    bad_line: bool,
    color: bool,
    acts: Vec<(String, String, String)>,
    shifts: Vec<(String, String, String)>,
    meats: Vec<(String, String)>,
    relations: Vec<(String, String, Vec<String>)>,
    evidence: Vec<(String, String, Option<String>)>,
    cells: Vec<(String, String)>,
    kept: Vec<(String, String)>,
    referents: Vec<(String, String)>,
    mentions: Vec<(String, String)>,
    word_drops: Vec<(String, String)>,
    quiet: Vec<String>,
}

fn read(reply: &str, fast: bool) -> Option<Pass> {
    let mut pass = Pass {
        saw_act: false,
        saw_shift: false,
        bad_shift: false,
        bad_line: false,
        color: false,
        acts: Vec::new(),
        shifts: Vec::new(),
        meats: Vec::new(),
        relations: Vec::new(),
        evidence: Vec::new(),
        cells: Vec::new(),
        kept: Vec::new(),
        referents: Vec::new(),
        mentions: Vec::new(),
        word_drops: Vec::new(),
        quiet: Vec::new(),
    };
    let mut saw_pass = false;
    let mut group = String::new();
    let mut started = false;
    for line in reply.lines() {
        let trimmed = line.trim();
        if !started {
            if trimmed.starts_with("intent-pass:") {
                started = true;
            } else {
                continue;
            }
        }
        if trimmed.starts_with("```") {
            continue;
        }
        if trimmed.is_empty() {
            break;
        }
        if let Some(item) = trimmed.strip_prefix("- ") {
            // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
            take_bullet(&mut pass, &group, item.trim(), fast);
            continue;
        }
        let Some((key, value)) = trimmed.split_once(':') else {
            continue;
        };
        let key = key.trim().to_ascii_lowercase();
        let value = value.trim();
        if !known_key(&key) {
            continue;
        }
        if key == "color" {
            continue;
        }
        if key == "intent-pass" {
            if value != "1" {
                return None;
            }
            saw_pass = true;
            group.clear();
            continue;
        }
        if value.eq_ignore_ascii_case("none") {
            if key == "act" {
                pass.saw_act = true;
            }
            if key == "shift" {
                pass.saw_shift = true;
            }
            group.clear();
            continue;
        }
        if key == "act" {
            pass.saw_act = true;
        }
        if key == "shift" {
            pass.saw_shift = true;
        }
        group = key;
    }
    if !saw_pass {
        return None;
    }
    Some(pass)
}

fn known_key(key: &str) -> bool {
    matches!(
        key,
        "intent-pass"
            | "turn"
            | "mention"
            | "referent"
            | "meat"
            | "relation"
            | "evidence"
            | "constraint-kept"
            | "quiet"
            | "cell"
            | "act"
            | "shift"
            | "color"
    )
}

fn take_bullet(pass: &mut Pass, group: &str, line: &str, fast: bool) {
    let parts = split_line(line);
    if let Some(head) = parts.first() {
        if group_word(head) {
            if take_list(pass, &head.to_ascii_lowercase(), strip_first(line).trim(), fast) {
                return;
            }
        }
    }
    if take_list(pass, group, line, fast) {
        return;
    }
    if group != "relation" {
        take_list(pass, "relation", line, fast);
    }
}

fn group_word(token: &str) -> bool {
    matches!(
        token.to_ascii_lowercase().as_str(),
        "act" | "shift"
            | "meat"
            | "relation"
            | "evidence"
            | "cell"
            | "referent"
            | "mention"
            | "constraint-kept"
            | "quiet"
    )
}

fn strip_first(line: &str) -> String {
    let chars: Vec<char> = line.chars().collect();
    let mut index = 0;
    while index < chars.len() && (chars[index] == ' ' || chars[index] == '\t') {
        index += 1;
    }
    if index < chars.len() && chars[index] == '[' {
        if let Some(close) = chars[index + 1..].iter().position(|ch| *ch == ']') {
            index = index + 1 + close + 1;
        } else {
            index = chars.len();
        }
    } else {
        while index < chars.len() && chars[index] != ' ' && chars[index] != '\t' {
            index += 1;
        }
    }
    while index < chars.len() && (chars[index] == ' ' || chars[index] == '\t') {
        index += 1;
    }
    chars[index..].iter().collect()
}

fn proof_and_turn(rest: &[String]) -> (String, Option<String>) {
    if rest.len() >= 2 && turn_label(rest.last().unwrap()) {
        let proof = rest[..rest.len() - 1].join(" ");
        return (proof, Some(rest.last().unwrap().clone()));
    }
    (rest.join(" "), None)
}

fn turn_label(token: &str) -> bool {
    let lower = token.to_ascii_lowercase();
    let Some(rest) = lower.strip_prefix("turn-") else {
        return false;
    };
    !rest.is_empty() && rest.chars().all(|ch| ch.is_ascii_digit())
}

fn has_write(pass: &Pass) -> bool {
    !pass.acts.is_empty()
        || !pass.relations.is_empty()
        || !pass.meats.is_empty()
        || !pass.cells.is_empty()
        || !pass.evidence.is_empty()
        || !pass.referents.is_empty()
        || !pass.mentions.is_empty()
        || !pass.word_drops.is_empty()
        || !pass.quiet.is_empty()
}

/// A line whose aim is not a forbidden name. A block of only forbidden names is not a write.
// @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
fn legal_write(pass: &Pass) -> bool {
    pass.acts.iter().any(|(aim, _, _)| !forbidden(aim))
        || pass.shifts.iter().any(|(_, aim, _)| !forbidden(aim))
        || pass.meats.iter().any(|(_, aim)| !forbidden(aim))
        || pass
            .relations
            .iter()
            .any(|(from, _, targets)| !forbidden(from) && targets.iter().all(|aim| !forbidden(aim)))
        || pass.cells.iter().any(|(_, aim)| !forbidden(aim))
        || pass.evidence.iter().any(|(aim, _, _)| !forbidden(aim))
        || pass
            .referents
            .iter()
            .any(|(left, right)| !forbidden(left) && !forbidden(right))
        || pass.mentions.iter().any(|(mention, _)| !forbidden(mention))
        || pass.word_drops.iter().any(|(_, aim)| !forbidden(aim))
        || pass.quiet.iter().any(|aim| !forbidden(aim))
}

fn pinned_drop(model: &GraphModel, pass: &Pass) -> bool {
    pass.shifts
        .iter()
        .any(|(kind, aim, verb)| kind == "intent" && verb == "dropped" && model.pinned(aim))
}

fn prepare(model: &GraphModel, known: &[GraphTurn], opening: &str, pass: &mut Pass) {
    if opening == "fresh" {
        pass.acts.retain(|(_, act, _)| act == "born");
        pass.shifts.retain(|(_, _, verb)| verb != "dropped" && verb != "changed");
        pass.word_drops.clear();
    }
    pass.cells.retain(|(label, _)| card_of(known, label).is_some());
    pass.evidence.retain(|(_, _, turn)| match turn {
        Some(label) => card_of(known, label).is_some(),
        None => true,
    });
    pass.acts.retain(|(aim, act, _)| !(act == "retired" && held_back(model, aim)));
    pass.shifts.retain(|(kind, aim, verb)| {
        !(kind == "intent" && verb == "dropped" && held_back(model, aim))
    });
    let acts = pass.acts.clone();
    pass.shifts.retain(|(kind, aim, verb)| {
        if kind != "intent" {
            return true;
        }
        if aim.len() > 64 {
            return false;
        }
        if verb == "added" && !acts.iter().any(|(held, act, _)| held == aim && act == "born") {
            return false;
        }
        if verb == "changed" && !acts.iter().any(|(held, act, _)| held == aim && act == "revised") {
            return false;
        }
        if verb == "dropped" && !acts.iter().any(|(held, act, _)| held == aim && act == "retired") {
            return false;
        }
        if verb == "dropped"
            && !model.has_intent(aim)
            && !acts.iter().any(|(held, act, _)| held == aim && act == "born")
        {
            return false;
        }
        true
    });
    pass.acts.retain(|(aim, act, _)| {
        if aim.len() > 64 {
            return false;
        }
        if act == "reinforced" && !model.has_intent(aim) {
            return false;
        }
        if act == "reinforced"
            && pass.shifts.iter().any(|(kind, held, verb)| {
                kind == "intent" && held == aim && (verb == "added" || verb == "dropped" || verb == "changed")
            })
        {
            return false;
        }
        true
    });
    if has_write(pass) {
        pass.acts.retain(|(aim, _, _)| !forbidden(aim));
        pass.shifts.retain(|(_, aim, _)| !forbidden(aim));
        pass.meats.retain(|(_, aim)| !forbidden(aim));
        pass.cells.retain(|(_, aim)| !forbidden(aim));
        pass.evidence.retain(|(aim, _, _)| !forbidden(aim));
    }
}

fn held_back(model: &GraphModel, aim: &str) -> bool {
    model.pinned(aim) || (model.mood_live() && model.mood_aim(aim))
}

fn take_list(pass: &mut Pass, group: &str, line: &str, fast: bool) -> bool {
    if line.eq_ignore_ascii_case("none") {
        return true;
    }
    let parts = split_line(line);
    if group == "act" {
        let Some(verb) = verb_at(&parts, ACTS) else {
            return false;
        };
        if verb == 0 || verb + 1 < parts.len().saturating_sub(1) {
            return false;
        }
        let aim = parts[..verb].join(" ");
        if !aim_ok(&aim) {
            return false;
        }
        let mark = if verb + 1 < parts.len() {
            parts[verb + 1].to_ascii_lowercase()
        } else {
            String::new()
        };
        pass.acts.push((aim, parts[verb].to_ascii_lowercase(), mark));
        return true;
    }
    if group == "shift" {
        if let Some(drop) = verb_at(&parts, &["dropped"]) {
            if drop > 0
                && drop + 3 < parts.len()
                && parts[drop + 1].eq_ignore_ascii_case("word")
                && parts[drop + 2].eq_ignore_ascii_case("on")
            {
                let from = parts[..drop].join(" ");
                let on = parts[drop + 3..].join(" ");
                if !aim_ok(&from) || !aim_ok(&on) {
                    return false;
                }
                pass.word_drops.push((from, on));
                pass.saw_shift = true;
                return true;
            }
        }
        let Some(verb) = verb_at(&parts, SHIFTS) else {
            return false;
        };
        if verb == 0 || verb != parts.len() - 1 {
            return false;
        }
        let aim = parts[..verb].join(" ");
        if !aim_ok(&aim) {
            return false;
        }
        pass.shifts.push(("intent".to_string(), aim, parts[verb].to_ascii_lowercase()));
        return true;
    }
    if group == "meat" && parts.len() >= 3 && parts[1].eq_ignore_ascii_case("on") {
        if parts[0].contains(' ') {
            return false;
        }
        let aim = parts[2..].join(" ");
        if !aim_ok(&aim) {
            return false;
        }
        pass.meats.push((parts[0].clone(), aim));
        return true;
    }
    if group == "cell" && parts.len() >= 2 {
        let aim = parts[1..].join(" ");
        if !aim_ok(&aim) {
            return false;
        }
        pass.cells.push((parts[0].clone(), aim));
        return true;
    }
    if group == "evidence" {
        if let Some(sees) = verb_at(&parts, &["sees"]) {
            if sees > 0 && sees + 1 < parts.len() {
                let aim = parts[..sees].join(" ");
                if !aim_ok(&aim) {
                    return false;
                }
                let rest = &parts[sees + 1..];
                let (proof, turn) = proof_and_turn(rest);
                if !aim_ok(&proof) {
                    return false;
                }
                pass.evidence.push((aim, proof, turn));
                return true;
            }
        }
        if parts.len() == 2 {
            if !aim_ok(&parts[0]) {
                return false;
            }
            pass.evidence.push((parts[0].clone(), parts[1].clone(), None));
            return true;
        }
        return false;
    }
    if group == "relation" {
        let Some((from, name, targets)) = relation(&parts, fast) else {
            return false;
        };
        pass.relations.push((from, name, targets));
        return true;
    }
    if group == "referent" {
        let Some(same) = verb_at(&parts, &["same"]) else {
            return false;
        };
        if same == 0 || same + 1 >= parts.len() {
            return false;
        }
        let left = parts[..same].join(" ");
        let right = parts[same + 1..].join(" ");
        if !aim_ok(&left) || !aim_ok(&right) {
            return false;
        }
        pass.referents.push((left, right));
        return true;
    }
    if group == "mention" && parts.len() == 3 && parts[1].eq_ignore_ascii_case("sees") {
        pass.mentions.push((parts[0].clone(), parts[2].clone()));
        return true;
    }
    if group == "constraint-kept" && parts.len() >= 2 {
        let aim = parts[1..].join(" ");
        if !aim_ok(&aim) {
            return false;
        }
        pass.kept.push((parts[0].to_ascii_lowercase(), aim));
        return true;
    }
    if group == "quiet" && !parts.is_empty() {
        let aim = parts.join(" ");
        if !aim_ok(&aim) {
            return false;
        }
        pass.quiet.push(aim);
        return true;
    }
    false
}

fn one_word_relation(word: &str, fast: bool) -> bool {
    match word.to_ascii_lowercase().as_str() {
        "supports" | "refines" | "contains" => true,
        "sits" | "heads" | "founded" | "parent" | "partner" => !fast,
        _ => false,
    }
}

fn relation(parts: &[String], fast: bool) -> Option<(String, String, Vec<String>)> {
    if parts.len() < 3 {
        return None;
    }
    let mut at = None;
    let mut width = 1usize;
    let mut name = String::new();
    for index in 1..parts.len() - 1 {
        if parts[index].eq_ignore_ascii_case("pulls")
            && index + 1 < parts.len() - 1
            && parts[index + 1].eq_ignore_ascii_case("against")
        {
            at = Some(index);
            width = 2;
            name = "pulls against".to_string();
            break;
        }
        if one_word_relation(&parts[index], fast) {
            at = Some(index);
            name = parts[index].to_ascii_lowercase();
            break;
        }
    }
    let at = at?;
    if at == 0 || at + width >= parts.len() {
        return None;
    }
    let from = parts[..at].join(" ");
    if !aim_ok(&from) {
        return None;
    }
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    let target = parts[at + width..].join(" ");
    if !aim_ok(&target) {
        return None;
    }
    Some((from, name, vec![target]))
}

fn fault_ready(
    model: &GraphModel,
    pass: &Pass,
    held: bool,
    pinned: bool,
    name_only: bool,
) -> Option<&'static str> {
    if has_write(pass) {
        return None;
    }
    if name_only || forbidden_aim(pass) {
        return Some("name");
    }
    if held {
        return Some("mood held");
    }
    if !pass.saw_act {
        return Some("missing act");
    }
    if !pass.saw_shift {
        return Some("missing shift");
    }
    if let Some(problem) = echo(model, pass) {
        return Some(problem);
    }
    if pinned {
        return Some("pinned drop");
    }
    None
}

fn apply_parsed(model: &mut GraphModel, known: &[GraphTurn], window: &[GraphTurn], pass: &Pass) {
    for (aim, act, mark) in &pass.acts {
        if act != "born" {
            continue;
        }
        if aim.len() > 64 || model.has_intent(aim) || forbidden(aim) {
            continue;
        }
        if already_held(model, pass, aim) || model.is_node(aim) {
            continue;
        }
        model.add_intent(aim);
        if mark != "stated" {
            model.set_mark(aim, "inferred");
        }
    }
    for (aim, act, mark) in &pass.acts {
        if !model.has_intent(aim) {
            continue;
        }
        if act == "revised" && (mark == "stated" || mark == "inferred") {
            model.set_mark(aim, mark);
        }
        if act == "retired" {
            model.set_quiet(aim, true);
        }
    }
    for (left, right) in &pass.referents {
        let Some(intent) = model.tether(right).map(str::to_string) else {
            continue;
        };
        let id = model
            .referent_of(right)
            .map(str::to_string)
            .unwrap_or_else(|| crate::graph::model::name_uuid(format!("{intent}\n{right}").as_bytes()));
        model.referent(&id, &intent, &[right.as_str()]);
        model.referent(&id, &intent, &[left.as_str()]);
    }
    for (word, aim) in &pass.meats {
        if is_glue(&word.to_ascii_lowercase()) || aim.len() > 64 || !model.has_intent(aim) {
            continue;
        }
        if let Some(prior) = model.tether(word).map(str::to_string) {
            if prior != *aim {
                model.link_word(word, &prior, aim);
            }
        }
        let id = model.referent_of(word).map(str::to_string).unwrap_or_else(|| {
            crate::graph::model::name_uuid(format!("{aim}\n{word}").as_bytes())
        });
        model.referent(&id, aim, &[word.as_str()]);
    }
    for (mention, meat) in &pass.mentions {
        if matches!(mention.to_ascii_lowercase().as_str(), "it" | "that" | "this") {
            continue;
        }
        if let Some(intent) = model.tether(meat).map(str::to_string) {
            let _ = model.add_word(&intent, mention);
        }
    }
    for (from, relation, targets) in &pass.relations {
        for target in targets {
            let _ = model.add_edge(from, relation, target);
        }
    }
    let card = window.last().map(|turn| turn.card.clone()).unwrap_or_default();
    for (aim, word, turn) in &pass.evidence {
        let cited = turn
            .as_deref()
            .and_then(|label| card_of(known, label))
            .filter(|id| !id.is_empty())
            .unwrap_or_else(|| card.clone());
        if model.has_intent(aim) {
            model.evidence(aim, &cited, word);
        }
    }
    for aim in &pass.quiet {
        model.set_quiet(aim, true);
    }
    for (word, aim) in &pass.word_drops {
        model.drop_meat(aim, word);
    }
    for (label, aim) in &pass.cells {
        let Some(id) = card_of(known, label) else {
            continue;
        };
        if model.has_intent(aim) {
            model.carry(aim, &id);
        }
    }
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    if !card.is_empty() {
        for (aim, act, _) in &pass.acts {
            if act == "born" && model.has_intent(aim) && !cites_window(pass, aim, window) {
                model.carry(aim, &card);
            }
        }
    }
    model.settle_mood_new();
}

fn already_held(model: &GraphModel, pass: &Pass, intent: &str) -> bool {
    let mut any = false;
    for (word, aim) in &pass.meats {
        if aim != intent || is_glue(&word.to_ascii_lowercase()) {
            continue;
        }
        any = true;
        if model.referent_of(word).is_none() {
            return false;
        }
    }
    any
}

fn mood_held(model: &GraphModel, pass: &Pass) -> bool {
    if !model.mood_live() {
        return false;
    }
    for (aim, act, _) in &pass.acts {
        if act == "retired" && model.mood_aim(aim) {
            return true;
        }
    }
    for (kind, aim, verb) in &pass.shifts {
        if kind == "intent" && verb == "dropped" && model.mood_aim(aim) {
            return true;
        }
    }
    false
}

fn pairs(model: &GraphModel, pass: &Pass) -> Option<&'static str> {
    for (aim, act, _) in &pass.acts {
        if aim.len() > 64 {
            return Some("length");
        }
        if act == "reinforced" && !model.has_intent(aim) {
            return Some("reinforced");
        }
        if act == "reinforced" && has_intent_shift(pass, aim, "added") {
            return Some("reinforced");
        }
        if act == "reinforced" && has_intent_shift(pass, aim, "dropped") {
            return Some("reinforced");
        }
        if act == "reinforced" && has_intent_shift(pass, aim, "changed") {
            return Some("reinforced");
        }
    }
    for (kind, aim, verb) in &pass.shifts {
        if kind != "intent" {
            continue;
        }
        if aim.len() > 64 {
            return Some("length");
        }
        if verb == "added" && !has_act(pass, aim, "born") {
            return Some("added");
        }
        if verb == "changed" && !has_act(pass, aim, "revised") {
            return Some("changed");
        }
        if verb == "dropped" && !has_act(pass, aim, "retired") {
            return Some("dropped");
        }
        if verb == "dropped" && !model.has_intent(aim) && !has_act(pass, aim, "born") {
            return Some("dropped unknown");
        }
        if verb == "dropped" && !model.has_intent(aim) {
            return Some("dropped unknown");
        }
    }
    None
}

fn cites(pass: &Pass, known: &[GraphTurn], window: &[GraphTurn]) -> Option<&'static str> {
    for (label, _) in &pass.cells {
        if card_of(known, label).is_none() {
            return Some("unknown card");
        }
    }
    for (_, _, turn) in &pass.evidence {
        if let Some(label) = turn {
            if card_of(known, label).is_none() {
                return Some("unknown card");
            }
        }
    }
    for (aim, act, _) in &pass.acts {
        if act == "born" && !cites_window(pass, aim, window) {
            return Some("birth card");
        }
    }
    None
}

fn cites_window(pass: &Pass, intent: &str, window: &[GraphTurn]) -> bool {
    if window.is_empty() {
        return false;
    }
    for (label, aim) in &pass.cells {
        if aim == intent && in_labels(window, label) {
            return true;
        }
    }
    for (aim, _, turn) in &pass.evidence {
        if aim != intent {
            continue;
        }
        if turn.as_ref().is_none_or(|label| in_labels(window, label)) {
            return true;
        }
    }
    false
}

fn echo(model: &GraphModel, pass: &Pass) -> Option<&'static str> {
    for id in model.intent_ids() {
        if model.pinned(&id) && !kept(pass, "pin", &id) {
            return Some("missing echo");
        }
        if model.excluded(&id) && !kept(pass, "exclude", &id) {
            if !model.mood_aim(&id) && !model.mood_spent(&id) {
                return Some("missing echo");
            }
        }
        if model.rejected(&id) && !kept(pass, "reject", &id) {
            return Some("missing echo");
        }
        if model.pinned(&id) && has_intent_shift(pass, &id, "dropped") {
            return Some("pinned drop");
        }
    }
    None
}

fn kept(pass: &Pass, act: &str, id: &str) -> bool {
    pass.kept.iter().any(|(held, aim)| held == act && aim == id)
}

fn has_act(pass: &Pass, intent: &str, act: &str) -> bool {
    pass.acts.iter().any(|(aim, verb, _)| aim == intent && verb == act)
}

fn has_intent_shift(pass: &Pass, intent: &str, kind: &str) -> bool {
    pass.shifts.iter().any(|(row, aim, verb)| row == "intent" && aim == intent && verb == kind)
}

fn has_shift(pass: &Pass, kind: &str) -> bool {
    pass.shifts.iter().any(|(row, _, verb)| row == "intent" && verb == kind)
}

fn forbidden_aim(pass: &Pass) -> bool {
    pass.acts.iter().any(|(aim, _, _)| forbidden(aim))
        || pass.shifts.iter().any(|(_, aim, _)| forbidden(aim))
        || pass.meats.iter().any(|(_, aim)| forbidden(aim))
        || pass.cells.iter().any(|(_, aim)| forbidden(aim))
        || pass.evidence.iter().any(|(aim, _, _)| forbidden(aim))
}

/// Every real aim is a forbidden name. Mood seeds do not count. An empty graph is not this case.
fn phrase_graph(model: &GraphModel) -> bool {
    if model.intent_count() == 0 {
        return false;
    }
    let mut phrase = false;
    for id in model.intent_ids() {
        if model.mood_aim(&id) || model.mood_spent(&id) {
            continue;
        }
        if !forbidden(&id) {
            return false;
        }
        phrase = true;
    }
    phrase
}

fn forbidden(id: &str) -> bool {
    matches!(
        flat_name(id).as_str(),
        "conversation map" | "intent pass" | "intent ask" | "intent repair"
    )
}

fn flat_name(id: &str) -> String {
    let mut out = String::new();
    let mut gap = false;
    for ch in id.to_ascii_lowercase().chars() {
        if ch == '-' || ch == ' ' {
            gap = !out.is_empty();
            continue;
        }
        if gap {
            out.push(' ');
            gap = false;
        }
        out.push(ch);
    }
    out
}

fn rule_for(problem: &str) -> &'static str {
    match problem {
        "missing act" => "name one act line or the line act none",
        "missing shift" => "name one shift line or the line shift none",
        "color" => "a color line is a fault",
        "dropped on fresh" => "a fresh canvas has no dropped line",
        "changed on fresh" => "a fresh canvas has no changed line",
        "pinned drop" => "a pinned intent stays on the graph",
        "unknown card" => "name a card the conversation already holds",
        "birth card" => "a birth cites a card inside the window",
        "missing echo" => "echo every stored user act",
        "length" => "a name stays within 64 characters",
        "line" => "a meat line is one word, the word on, and one aim. An aim may expand to the configured cap. Two or more words sit in brackets",
        "reinforced" => "a new intent is born and added. Reinforced names an intent the graph already holds",
        "name" => "an aim stays within the configured cap. conversation-map is not an aim. name each distinct aim",
        "dropped unknown" => "a node the walk has not accepted cannot be dropped",
        "mood held" => "a mood intent stays. do not retire it. do not drop it. relate another aim when the cell sits with that mood",
        _ => "pair each act with its shift",
    }
}

fn verb_at(parts: &[String], verbs: &[&str]) -> Option<usize> {
    parts.iter().position(|part| verbs.iter().any(|verb| part.eq_ignore_ascii_case(verb)))
}

fn card_of(known: &[GraphTurn], label: &str) -> Option<String> {
    known.iter().find(|turn| turn.label == label || turn.card == label).map(|turn| turn.card.clone())
}

fn in_labels(window: &[GraphTurn], token: &str) -> bool {
    window.iter().any(|turn| turn.label == token || turn.card == token)
}

fn aim_ok(aim: &str) -> bool {
    let text = aim.trim();
    !text.is_empty()
        && !text.contains('[')
        && !text.contains(']')
        && text.split_whitespace().count() <= aim_words_max()
}

fn is_glue(word: &str) -> bool {
    matches!(word, "and" | "a" | "the" | "then")
}

fn split_line(line: &str) -> Vec<String> {
    let mut out = Vec::new();
    let chars: Vec<char> = line.chars().collect();
    let mut index = 0;
    while index < chars.len() {
        if chars[index] == ' ' || chars[index] == '\t' {
            index += 1;
            continue;
        }
        if chars[index] == '[' {
            if let Some(close) = chars[index + 1..].iter().position(|ch| *ch == ']') {
                let body: String = chars[index + 1..index + 1 + close].iter().collect();
                out.push(collapse_gap(&body));
                index = index + 1 + close + 1;
                continue;
            }
            out.push(chars[index..].iter().collect::<String>().trim().to_string());
            break;
        }
        let start = index;
        while index < chars.len() && chars[index] != ' ' && chars[index] != '\t' {
            index += 1;
        }
        out.push(chars[start..index].iter().collect());
    }
    out
}

fn collapse_gap(text: &str) -> String {
    text.split_whitespace().collect::<Vec<_>>().join(" ")
}

fn one_line(text: &str) -> String {
    text.replace(['\n', '\r'], " ").split_whitespace().collect::<Vec<_>>().join(" ")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_dsl_context_is_the_window_in_flight() {
        let mut session = DslSession::default();
        assert_eq!(session.context(), "");
        let ask = "intent-ask: 1\nwindow:\n- turn-1 porch\n";
        let sent = session.compose("GRAMMAR", ask);
        assert_eq!(session.context(), sent);
        assert!(session.context().contains("porch"));
        session.land(&sent, "intent-pass: 1\n");
        let held = session.context();
        assert!(held.starts_with("GRAMMAR\n"));
        assert!(held.contains("assistant\nintent-pass: 1\n\n"));
        assert!(held.contains("- turn-1\n"));
        assert!(!held.contains("porch"));
        session.begin();
        assert_eq!(session.context(), "");
    }

    /// A quiet ask leaves the mood block off the hold. An ask that carries the block leaves it.
    /// The assistant reply stays. The window label stays. The graph roster stays.
    #[test]
    fn a_quiet_mood_leaves_the_dsl_conversation() {
        let reply = format!(
            "intent-pass: 1\nmood:\n- [harbor]\n{MOOD_OPENER}\necho rain\n{MOOD_CLOSER}\n{MOOD_GROUP}\n"
        );
        let mut session = DslSession::default();
        let sent = session.compose("GRAMMAR", &mood_ask("rain on the glass", true, false));
        assert!(sent.contains("rain on the glass"));
        assert!(sent.contains(MOOD_OPENER));
        session.land(&sent, &reply);
        let held = session.context();
        assert!(held.contains("rain on the glass"));
        assert!(held.contains("This is an intent mapping check."));
        assert!(held.contains("echo rain"));
        assert!(!held.contains("porch"));
        assert!(held.contains("- turn-1\n"));
        let quiet = "intent-ask: 1\nopening: turn\nturn: turn-2\nwindow:\n- turn-2 lane\ngraph:\n- harbor stated\nquiet:\n- harbor\nconstraint:\n- none\n";
        let next = session.compose("GRAMMAR", quiet);
        assert_eq!(next.matches(MOOD_OPENER).count(), 1);
        assert!(next.contains("echo rain"));
        assert!(!next.contains("rain on the glass"));
        assert!(!next.contains("Do not retire them"));
        assert!(!next.contains("This is an intent mapping check."));
        assert!(next.contains("- harbor stated"));
        assert!(next.contains("quiet:\n- harbor\n"));
        assert!(next.contains("- turn-1\n"));
        assert!(!next.contains("porch"));
        assert!(next.contains("- turn-2 lane"));
        assert!(next.ends_with(quiet));
        assert!(next.starts_with("GRAMMAR\n"));
        session.land(&next, "intent-pass: 1\n");
        let after = session.context();
        assert!(!after.contains("rain on the glass"));
        assert!(after.contains("echo rain"));
        assert!(!after.contains("This is an intent mapping check."));

        let mut live = DslSession::default();
        let first = live.compose("GRAMMAR", &mood_ask("rain on the glass", true, false));
        live.land(&first, &reply);
        let second = mood_ask("snow on the step", false, false);
        let again = live.compose("GRAMMAR", &second);
        assert!(again.contains("rain on the glass"));
        assert!(again.contains("snow on the step"));
        assert!(again.contains("echo rain"));
        assert!(again.contains("This is an intent mapping check."));
        assert_eq!(again.matches(MOOD_OPENER).count(), 3);
        assert!(again.ends_with(&second));

        let mut born = DslSession::default();
        let opened = born.compose("GRAMMAR", &mood_ask("mist on the pane", true, true));
        born.land(&opened, "intent-pass: 1\n");
        let left = born.compose("GRAMMAR", quiet);
        assert!(!left.contains("An aim that is not on the graph yet"));
        assert!(!left.contains("mist on the pane"));
        assert!(left.contains("- harbor stated"));
    }

    fn mood_ask(line: &str, map: bool, born: bool) -> String {
        let mut ask = String::from(
            "intent-ask: 1\nopening: fresh\nturn: turn-1\nwindow:\n- turn-1 porch\ngraph:\n- harbor stated\nquiet:\n- harbor\nconstraint:\n- none\nmood:\n- [harbor]\n",
        );
        ask.push_str(MOOD_OPENER);
        ask.push('\n');
        ask.push_str(line);
        ask.push('\n');
        ask.push_str(MOOD_CLOSER);
        ask.push('\n');
        if born {
            ask.push_str("An aim that is not on the graph yet is a new intent node. ");
            ask.push_str("Insert each new aim through this ask. ");
            ask.push_str("Resolve each new aim against the turns up to this point. ");
        } else {
            ask.push_str("These aims are already intents. Do not retire them. Do not drop them. ");
            ask.push_str("Relate another aim when the cell sits with that mood. ");
        }
        ask.push_str(MOOD_GROUP);
        ask.push('\n');
        if map {
            ask.push_str("This is an intent mapping check. The graph stays. Do not reload it. ");
            ask.push_str("Re-read how the aims sit across this window against the mood. ");
            ask.push_str("A relation may change. Omit a birth you are not sure of.\n");
        }
        ask
    }

    #[test]
    fn a_fresh_turn_asks_and_a_pass_seats_the_intent() {
        let turns = vec![GraphTurn {
            label: "turn-1".to_string(),
            words: "the house".to_string(),
            card: String::new(),
            carried: true,
        }];
        let ask = brief(&turns);
        assert!(ask.starts_with("intent-ask: 1\n"));
        assert!(ask.contains("opening: fresh\n"));
        assert!(ask.contains("turn: turn-1\n"));
        assert!(ask.contains("- turn-1 the house\n"));
        let mut session = DslSession::default();
        session.begin();
        let sent = session.compose(deep_preamble(), &ask);
        assert!(sent.starts_with("You maintain one graph"));
        assert!(sent.contains("This message is the deep grammar."));
        assert!(sent.contains("\nintent-ask: 1\n"));
        assert!(sent.ends_with(&ask));
        assert!(sent.starts_with(deep_preamble()));
        let mut model = GraphModel::new("talk");
        apply_pass(
            &mut model,
            "talk\nintent-pass: 1\nact:\n- house born stated\n- bird born inferred\nmeat:\n- roof on house\nrelation:\n- house supports bird\n",
            &[],
            &[],
        );
        assert!(model.has_intent("house"));
        assert_eq!(model.mark("house"), "stated");
        assert_eq!(model.intent("house").unwrap().words[0].word, "roof");
        assert_eq!(model.targets("house", "supports"), vec!["bird".to_string()]);
        session.land(&sent, "intent-pass: 1\nact:\n- house born stated\n");
        let second = GraphTurn {
            label: "turn-2".to_string(),
            words: "the roof".to_string(),
            card: String::new(),
            carried: false,
        };
        let mut first = turns[0].clone();
        first.carried = false;
        let all = vec![first.clone(), second.clone()];
        let window = opening_window(&all, 1);
        assert_eq!(window.len(), 1);
        assert_eq!(window[0].label, "turn-2");
        let later = step_ask(&model, &all, &window, "turn");
        assert!(later.contains("opening: turn\n"));
        assert!(!later.contains("already-read:"));
        assert!(later.contains("- house stated\n"));
        let again = session.compose(deep_preamble(), &later);
        assert!(again.starts_with(deep_preamble()));
        assert_eq!(again.matches("You maintain one graph").count(), 1);
        assert!(again.ends_with(&later));
        assert!(again.contains("- turn-1\n"));
        assert!(!again.contains("- turn-1 the house\n"));
        assert_eq!(turns_left(3, 0), 2);
        assert_eq!(turns_left(3, 2), 0);
        assert_eq!(turns_left(1, 0), 0);
    }

    /// Fast is the Java whole grammar. Deep stays the deep grammar.
    /// A change of the flag opens a new session. The same flag keeps the hold.
    #[test]
    fn fast_grammar_matches_the_java_whole_grammar() {
        let fast = fast_preamble();
        assert!(!fast.ends_with('\n'));
        assert!(!fast.contains('\r'));
        assert!(!fast.contains("{{"));
        assert!(fast.contains("Prefer 3 words."));
        assert!(fast.contains("An aim may expand to 4 words"));
        assert!(fast.contains("One illegal line is dropped."));
        assert!(fast.contains("supports, refines, contains, and pulls against"));
        assert!(!fast.contains("A named person in the window is an aim."));
        assert!(fast.starts_with(
            "You build one graph from one cell at a time. This message is the whole grammar."
        ));
        assert!(fast.contains(
            "Do not write an evidence group, a referent group, a quiet group, or a dropped-word line."
        ));
        assert!(fast.contains("Opening turn and opening import may revise and retire."));
        assert!(!fast.contains("dropped word on"));
        assert!(!fast.contains("This message is the deep grammar."));
        assert!(!fast.contains("do not birth a second aim"));
        let deep = deep_preamble();
        assert!(!deep.contains("{{"));
        assert!(deep.contains("Prefer 3 words."));
        assert!(deep.contains("A named person in the window is an aim."));
        assert!(deep.contains("sits, heads, founded, parent, and partner"));
        assert!(deep.starts_with(
            "You maintain one graph from one cell at a time. This message is the deep grammar."
        ));
        assert_eq!(grammar_for(true), fast);
        assert_eq!(grammar_for(false), deep);
        assert_eq!(boot_for(true), "dsl");
        assert_eq!(boot_for(false), "dsl-deep");
        let mut session = DslSession::default();
        let ask = "intent-ask: 1\nwindow:\n- turn-1 porch\n";
        session.use_grammar(true);
        let sent = session.compose(grammar_for(true), ask);
        assert!(sent.starts_with(fast));
        assert!(sent.contains("This message is the whole grammar."));
        session.land(&sent, "intent-pass: 1\n");
        session.use_grammar(true);
        let again = session.compose(grammar_for(true), "intent-ask: 1\nwindow:\n- turn-2 lane\n");
        assert!(again.starts_with(fast));
        assert_eq!(again.matches("This message is the whole grammar.").count(), 1);
        assert!(again.contains("assistant\n"));
        session.use_grammar(false);
        let switched = session.compose(grammar_for(false), "intent-ask: 1\nwindow:\n- turn-3 kettle\n");
        assert!(switched.starts_with(deep));
        assert!(!switched.contains("whole grammar"));
        assert!(!switched.contains("assistant\n"));
        assert!(switched.contains("turn-3 kettle"));
    }

    /// A load shows the turns still after the ask in flight.
    /// The last turn hides that row. A card id wins. An empty card uses the label.
    /// A waiting card shows only when the load count is zero.
    #[test]
    fn the_foot_counts_the_turns_still_ahead() {
        let turns = vec![
            turn("turn-1", "bird", "card-1"),
            turn("turn-2", "lane", "card-2"),
            turn("turn-3", "steam", ""),
        ];
        assert_eq!(
            turn_ids(&turns),
            vec!["card-1".to_string(), "card-2".to_string(), "turn-3".to_string()]
        );
        let doubled = vec![turns[0].clone(), turns[0].clone(), turns[1].clone()];
        assert_eq!(
            turn_ids(&doubled),
            vec!["card-1".to_string(), "card-2".to_string()]
        );
        let blank = GraphTurn {
            label: String::new(),
            words: String::new(),
            card: String::new(),
            carried: true,
        };
        assert!(turn_ids(&[blank]).is_empty());
        assert_eq!(shown_pending(turns_left(3, 0), 9), 2);
        assert_eq!(shown_pending(turns_left(3, 1), 9), 1);
        assert_eq!(shown_pending(turns_left(3, 2), 0), 0);
        assert_eq!(shown_pending(turns_left(1, 0), 4), 4);
        let walking = turn_ids(&turns[..1]);
        let armed = turn_ids(&turns[..2]);
        assert_eq!(pending_count(&armed, &walking), 1);
        assert_eq!(pending_count(&walking, &walking), 0);
        assert_eq!(shown_pending(0, pending_count(&armed, &walking)), 1);
    }

    fn turn(label: &str, words: &str, card: &str) -> GraphTurn {
        GraphTurn {
            label: label.to_string(),
            words: words.to_string(),
            card: card.to_string(),
            carried: true,
        }
    }

    #[test]
    fn a_turn_line_still_seats_the_edge() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let reply = "intent-pass: 1\n\
turn: turn-1\n\
act:\n\
- shelter born stated\n\
- lane born stated\n\
shift: none\n\
relation:\n\
- shelter supports lane\n\
cell:\n\
- turn-1 shelter\n\
- turn-1 lane\n";
        let model = GraphModel::new("talk");
        assert!(fault(&model, &turns, &turns, "fresh", reply).is_none());
        let mut seated = GraphModel::new("talk");
        apply_pass(&mut seated, reply, &turns, &turns);
        assert_eq!(seated.targets("shelter", "supports"), vec!["lane".to_string()]);
    }

    #[test]
    fn a_person_sits_an_organization() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let reply = "intent-pass: 1\n\
act:\n\
- [nathan rothschild] born stated\n\
- [mayer rothschild] born stated\n\
- [bank england] born stated\n\
shift: none\n\
relation:\n\
- [nathan rothschild] sits [bank england]\n\
- [mayer rothschild] parent [nathan rothschild]\n\
cell:\n\
- turn-1 [nathan rothschild]\n\
- turn-1 [mayer rothschild]\n\
- turn-1 [bank england]\n";
        let model = GraphModel::new("talk");
        assert!(fault_grammar(&model, &turns, &turns, "fresh", reply, false).is_none());
        let mut seated = GraphModel::new("talk");
        apply_grammar(&mut seated, reply, &turns, &turns, false);
        assert_eq!(seated.targets("nathan rothschild", "sits"), vec!["bank england".to_string()]);
        assert_eq!(
            seated.targets("mayer rothschild", "parent"),
            vec!["nathan rothschild".to_string()]
        );
    }

    /// Fast reads supports, refines, contains, and pulls against.
    /// A sits line is a line fault on that grammar.
    /// The word parent stays in the aim when supports is the relation.
    /// Deep still reads sits and parent.
    #[test]
    fn a_fast_path_keeps_the_four_relations() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let person = "intent-pass: 1\n\
act:\n\
- [nathan rothschild] born stated\n\
- [mayer rothschild] born stated\n\
- [bank england] born stated\n\
shift: none\n\
relation:\n\
- [nathan rothschild] sits [bank england]\n\
- [mayer rothschild] parent [nathan rothschild]\n\
cell:\n\
- turn-1 [nathan rothschild]\n\
- turn-1 [mayer rothschild]\n\
- turn-1 [bank england]\n";
        let model = GraphModel::new("talk");
        assert!(fault(&model, &turns, &turns, "fresh", person).is_none());
        assert!(fault_grammar(&model, &turns, &turns, "fresh", person, true).is_none());
        let mut fast_model = GraphModel::new("talk");
        apply_opened(&mut fast_model, person, &turns, &turns, true, "fresh");
        assert!(fast_model.has_intent("nathan rothschild"));
        assert!(fast_model.targets("nathan rothschild", "sits").is_empty());
        assert!(fault_grammar(&model, &turns, &turns, "fresh", person, false).is_none());
        let fast_settle = settle_grammar(
            &model,
            &turns,
            &turns,
            "fresh",
            person,
            "",
            "ask\n",
            false,
            true,
        );
        let Settle::Apply(text) = fast_settle else {
            panic!("fast settle should apply the births");
        };
        assert!(text.contains("born"));
        let deep_settle = settle_grammar(
            &model,
            &turns,
            &turns,
            "fresh",
            person,
            "",
            "ask\n",
            false,
            false,
        );
        let Settle::Apply(text) = deep_settle else {
            panic!("deep settle should apply");
        };
        assert!(text.contains("sits"));

        let theme = "intent-pass: 1\n\
act:\n\
- [the parent] born stated\n\
- child born stated\n\
shift: none\n\
relation:\n\
- the parent supports child\n\
cell:\n\
- turn-1 [the parent]\n\
- turn-1 child\n";
        assert!(fault_grammar(&model, &turns, &turns, "fresh", theme, true).is_none());
        let mut seated = GraphModel::new("talk");
        apply_grammar(&mut seated, theme, &turns, &turns, true);
        assert_eq!(seated.targets("the parent", "supports"), vec!["child".to_string()]);
        assert!(seated.targets("the", "parent").is_empty());
    }

    #[test]
    fn a_relation_written_above_its_birth_still_seats() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let reply = "intent-pass: 1\n\
relation:\n\
- shelter supports lane\n\
act:\n\
- shelter born stated\n\
- lane born stated\n\
shift: none\n\
cell:\n\
- turn-1 shelter\n\
- turn-1 lane\n";
        let mut model = GraphModel::new("talk");
        assert!(fault(&model, &turns, &turns, "fresh", reply).is_none());
        apply_pass(&mut model, reply, &turns, &turns);
        assert_eq!(model.targets("shelter", "supports"), vec!["lane".to_string()]);
    }

    #[test]
    fn mention_and_constraint_kept_do_not_end_the_block() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let reply = "intent-pass: 1\n\
act:\n\
- shelter born stated\n\
- lane born stated\n\
shift: none\n\
relation:\n\
- shelter supports lane\n\
mention:\n\
- it sees roof\n\
constraint-kept:\n\
- pin shelter\n\
cell:\n\
- turn-1 shelter\n\
- turn-1 lane\n";
        let mut model = GraphModel::new("talk");
        assert!(fault(&model, &turns, &turns, "fresh", reply).is_none());
        apply_pass(&mut model, reply, &turns, &turns);
        assert_eq!(model.targets("shelter", "supports"), vec!["lane".to_string()]);
    }

    #[test]
    fn a_relation_bullet_under_meat_still_seats() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let reply = "intent-pass: 1\n\
act:\n\
- shelter born stated\n\
- lane born stated\n\
shift: none\n\
meat:\n\
- shelter supports lane\n\
cell:\n\
- turn-1 shelter\n\
- turn-1 lane\n";
        let mut model = GraphModel::new("talk");
        assert!(fault(&model, &turns, &turns, "fresh", reply).is_none());
        apply_opened(&mut model, reply, &turns, &turns, true, "fresh");
        assert_eq!(model.targets("shelter", "supports"), vec!["lane".to_string()]);
    }

    /// A bad line drops. The birth beside it lands. A later turn may firm the dropped line.
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    #[test]
    fn a_passing_line_lands_beside_a_bad_line() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let reply = "intent-pass: 1\n\
act:\n\
- kettle born stated\n\
- [harbor light] born stated\n\
- [bank of england] born stated\n\
- one two three four five born stated\n\
person:\n\
- kettle\n\
shift: none\n\
relation:\n\
- relation kettle supports [harbor light]\n\
- kettle sits bank of england\n\
evidence:\n\
- evidence kettle sees steam turn-1\n\
cell:\n\
- turn-9 kettle\n";
        let mut model = GraphModel::new("talk");
        assert!(fault_grammar(&model, &turns, &turns, "fresh", reply, false).is_none());
        apply_opened(&mut model, reply, &turns, &turns, false, "fresh");
        assert!(model.has_intent("kettle"));
        assert!(!model.has_intent("one two three four five"));
        assert_eq!(model.targets("kettle", "supports"), vec!["harbor light".to_string()]);
        assert_eq!(model.targets("kettle", "sits"), vec!["bank of england".to_string()]);
        let (preferred, max) = aim_limits_of("casserole:\n  graph:\n    aim-words: 3\n    aim-words-max: 4\n");
        assert_eq!(preferred, 3);
        assert_eq!(max, 4);
        assert_eq!(aim_limits_of("casserole:\n  graph:\n    aim-words: 9\n    aim-words-max: 20\n"), (8, 8));
        assert_eq!(aim_limits_of("nope"), (3, 4));
    }

    #[test]
    fn one_repair_follows_a_missing_act_and_a_second_miss_stays() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let model = GraphModel::new("talk");
        let ask = "intent-ask: 1\nopening: fresh\n";
        let reply = "talk sits above\nintent-pass: 1\nturn: turn-1\n";
        match settle(&model, &turns, &turns, "fresh", reply, "", ask, false) {
            Settle::Repair(brief) => {
                assert!(brief.starts_with("intent-repair: 1\nfault: missing act\n"));
                assert!(!brief.contains("talk sits above"));
                assert!(brief.ends_with(ask));
            }
            _ => panic!("repair"),
        }
        let again = "intent-pass: 1\nturn: turn-1\nshift:\n- none\n";
        assert!(matches!(
            settle(&model, &turns, &turns, "fresh", again, "", ask, true),
            Settle::Miss
        ));
    }

    #[test]
    fn a_passing_thought_applies_when_the_reply_misses() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let model = GraphModel::new("talk");
        let reply = "intent-pass: 1\nturn: turn-1\n";
        let thought = "intent-pass: 1\n\
act:\n\
- shelter born stated\n\
shift: none\n\
cell:\n\
- turn-1 shelter\n";
        match settle(&model, &turns, &turns, "fresh", reply, thought, "ask\n", false) {
            Settle::Apply(text) => assert!(text.contains("shelter born stated")),
            _ => panic!("thought"),
        }
    }

    #[test]
    fn a_live_mood_names_itself_and_stays() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let mut model = GraphModel::new("talk");
        model.seat_mood(&["jazzy".to_string()], true, "jazzy night");
        let ask = step_ask(&model, &turns, &turns, "fresh");
        assert!(ask.contains("mood:\n- jazzy\n"));
        assert!(ask.contains(MOOD_OPENER));
        assert!(ask.contains("jazzy night\n"));
        assert!(ask.contains(MOOD_CLOSER));
        assert!(ask.contains("Relate another aim when the cell sits with that mood."));
        let reply = "intent-pass: 1\nact:\n- jazzy retired\nshift:\n- jazzy dropped\n";
        assert_eq!(fault(&model, &turns, &turns, "turn", reply), Some("mood held"));
    }

    #[test]
    fn the_next_turn_births_a_new_mood_intent() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.ignore_mood();
        model.arm_mood_turn();
        model.seat_mood(
            &["warm".to_string(), "hearth".to_string()],
            true,
            "warm hearth",
        );
        assert!(model.mood_live());
        assert!(model.mood_new());
        assert!(!model.has_intent("warm"));
        assert!(!model.has_intent("hearth"));
        model.vacant();
        assert!(!model.has_intent("warm"));
        assert!(!model.has_intent("house"));
        model.add_intent("house");

        let mut earlier = turn("turn-1", "bird", "card-1");
        earlier.carried = false;
        let turns = vec![earlier, turn("turn-2", "lane", "card-2")];
        let at = turns.len() - 1;
        let narrow = opening_window(&turns, at);
        assert!(!narrow.iter().any(|row| row.label == "turn-1"));
        let window = step_window(model.mood_new(), &turns, at);
        assert!(window.iter().any(|row| row.label == "turn-1"));
        assert!(window.iter().any(|row| row.label == "turn-2"));
        let ask = step_ask(&model, &turns, &window, "turn");
        assert!(ask.contains("opening: turn\n"));
        assert!(ask.contains("- turn-1 bird\n"));
        assert!(ask.contains("- turn-2 lane\n"));
        assert!(ask.contains("mood:\n- warm\n- hearth\n"));
        assert!(ask.contains("An aim that is not on the graph yet is a new intent node."));
        assert!(ask.contains("Insert each new aim through this ask."));
        assert!(ask.contains("Resolve each new aim against the turns up to this point."));
        assert!(!ask.contains("These aims are already intents."));
        assert!(!ask.contains("- warm stated\n"));

        let reply = "intent-pass: 1\n\
act:\n\
- warm born stated\n\
- hearth born stated\n\
shift: none\n\
cell:\n\
- turn-1 warm\n\
- turn-1 hearth\n";
        assert!(fault(&model, &turns, &window, "turn", reply).is_none());
        apply_pass(&mut model, reply, &turns, &window);
        assert!(model.has_intent("warm"));
        assert!(model.has_intent("hearth"));
        assert!(model.has_intent("house"));
        assert!(!model.mood_new());
        assert!(model.mood_aim("warm"));
        let later = step_ask(&model, &turns, &window, "turn");
        assert!(later.contains("These aims are already intents."));
        assert!(later.contains("- warm stated\n"));
        assert!(!later.contains("An aim that is not on the graph yet is a new intent node."));
    }

    /// Mood was off. The graph already holds an aim. Turning mood on seats the word.
    /// The ask the caller built is the carried window. The brief still hears the earlier turn.
    /// A birth that cites that turn passes. The mood intent stays.
    #[test]
    fn a_reactivated_mood_intent_hears_the_conversation() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        model.seat_mood(&["warm".to_string()], true, "warm");
        assert!(model.has_intent("warm"));
        assert!(!model.mood_new());
        assert!(mood_open(&model));
        let mut earlier = turn("turn-1", "bird", "card-1");
        earlier.carried = false;
        let later = turn("turn-2", "lane", "card-2");
        let turns = vec![earlier, later];
        let at = turns.len() - 1;
        let narrow = opening_window(&turns, at);
        assert!(!narrow.iter().any(|row| row.label == "turn-1"));
        let ask = step_ask(&model, &turns, &narrow, "turn");
        assert!(ask.contains("opening: turn\n"));
        assert!(ask.contains("- turn-1 bird\n"));
        assert!(ask.contains("- turn-2 lane\n"));
        assert!(ask.contains("Resolve each mood aim against the turns up to this point."));
        assert!(ask.contains("Do not drop them."));
        assert!(!ask.contains("An aim that is not on the graph yet is a new intent node."));
        let reply = "intent-pass: 1\n\
act:\n\
- porch born stated\n\
shift: none\n\
cell:\n\
- turn-1 porch\n";
        assert!(fault(&model, &turns, &narrow, "turn", reply).is_none());
        apply_pass(&mut model, reply, &turns, &narrow);
        assert!(model.has_intent("porch"));
        assert!(model.has_intent("warm"));
        assert!(model.has_intent("house"));
    }

    #[test]
    fn a_sealed_turn_asks_once_when_the_graph_holds_an_aim() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        let turns = vec![
            turn("turn-1", "bird", "card-1"),
            turn("turn-2", "lane", "card-2"),
        ];
        assert_eq!(seal_ask(&model, &turns), SealAsk::Newest);
        let at = turns.len() - 1;
        let window = opening_window(&turns, at);
        let ask = step_ask(&model, &turns, &window, "turn");
        assert!(ask.contains("opening: turn\n"));
        assert!(ask.contains("\nturn: turn-2\n"));
        assert!(ask.contains("- turn-1 bird\n"));
        assert!(!ask.contains("already-read:"));
        assert!(ask.contains("- house stated\n"));
    }

    #[test]
    fn an_empty_seal_walks_fresh_from_the_first_turn() {
        let model = GraphModel::new("talk");
        let turns = vec![
            turn("turn-1", "bird", "card-1"),
            turn("turn-2", "lane", "card-2"),
        ];
        assert_eq!(seal_ask(&model, &turns), SealAsk::Fresh);
        assert_eq!(seal_ask(&model, &[]), SealAsk::Quiet);
        let window = vec![turns[0].clone()];
        let ask = step_ask(&model, &turns, &window, "fresh");
        assert!(ask.contains("opening: fresh\n"));
        assert!(ask.contains("\nturn: turn-1\n"));
        let mut mood = GraphModel::new("talk");
        mood.seat_mood(&["jazzy".to_string()], true, "jazzy night");
        assert!(mood.mood_only());
        assert_eq!(seal_ask(&mood, &turns), SealAsk::Fresh);
    }

    #[test]
    fn a_phrase_graph_does_not_ask() {
        let mut model = GraphModel::new("talk");
        model.add_intent("conversation-map");
        let turns = vec![turn("turn-1", "bird", "card-1")];
        assert_eq!(seal_ask(&model, &turns), SealAsk::Quiet);
        model.add_intent("house");
        assert_eq!(seal_ask(&model, &turns), SealAsk::Newest);
    }

    #[test]
    fn a_mood_map_token_change_asks_once() {
        let first = mood_token_check(false, &[], &["warm".to_string()], true);
        assert!(first.seen);
        assert!(!first.ask);
        let same = mood_token_check(true, &["Warm".to_string()], &["warm".to_string()], true);
        assert!(!same.ask);
        let changed = mood_token_check(true, &["warm".to_string()], &["hearth".to_string()], true);
        assert!(changed.ask);
        let quiet = mood_token_check(true, &["warm".to_string()], &["hearth".to_string()], false);
        assert!(!quiet.ask);
    }

    #[test]
    fn a_mood_map_ask_reads_the_carried_window() {
        let mut parked = turn("turn-0", "old", "card-0");
        parked.carried = false;
        let turns = vec![parked, turn("turn-1", "warm hearth", "card-1")];
        let window = map_window(&turns);
        assert_eq!(window.len(), 1);
        assert_eq!(window[0].label, "turn-1");
        let mut model = GraphModel::new("talk");
        model.add_intent("lane");
        model.seat_mood(&["warm".to_string(), "hearth".to_string()], true, "warm hearth");
        let ask = step_ask(&model, &window, &window, "map");
        assert!(ask.contains("opening: map\n"));
        assert!(ask.contains("This is an intent mapping check."));
        assert!(ask.contains("mood:\n- warm\n- hearth\n"));
        assert!(ask.contains("- turn-1 warm hearth\n"));
        assert!(!ask.contains("opening: fresh"));
        assert!(!ask.contains("already-read:"));
        assert!(!ask.contains("turn-0"));
        let reply = "intent-pass: 1\nact:\n- none\nshift:\n- none\nrelation:\n- warm supports hearth\n";
        assert!(fault(&model, &window, &window, "map", reply).is_none());
        apply_pass(&mut model, reply, &window, &window);
        assert!(model.has_intent("lane"));
        assert_eq!(model.targets("warm", "supports"), vec!["hearth".to_string()]);
    }
}

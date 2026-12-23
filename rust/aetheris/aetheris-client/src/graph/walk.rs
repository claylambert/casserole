//! One graph load. The brief is the Java intent ask. A cold load sends the deep grammar ahead of that ask. A passing reply fills the model.
//! The walk builds that ask, holds the DSL window, and reads a reply into the model. It does not paint the canvas, open the pool, or write the grammar files.

use std::sync::OnceLock;

use crate::graph::model::GraphModel;

const ACTS: &[&str] = &["born", "reinforced", "revised", "retired"];
const SHIFTS: &[&str] = &["added", "dropped", "changed"];
const MOOD_OPENER: &str = "I'm opening a window with this atmosphere\u{2026} would you like to step in with me?";
const MOOD_CLOSER: &str = "Shape your replies around this mood \u{2014} let it breathe through the words.";
const MOOD_GROUP: &str = "Do not write a mood group in the reply.";
const MAP_CHECK: &str = "This is an intent mapping check.";

/// The invitation on a Fast ask, a Deep ask, and a missing-block repair.
/// The line names the block. It does not name an aim.
// @aa-sdd L40 aetheris-plan-f-477.001.md FINESSE:f-477
pub const FAST_INVITE: &str = "The reply is one block. The first line is intent-pass: 1. act and shift are present. There is no blank line and no prose.";

/// The shape a Fast preamble shows at the open and at the close.
/// The six lines of the block have no blank line between them.
/// `<aim>` and `<turn-label>` are placeholders. They are not aims.
// @aa-sdd L40 aetheris-plan-f-477.001.md FINESSE:f-477
pub const FAST_SHAPE: &str = concat!(
    "The reply is one block. The first line is intent-pass: 1. act and shift are present. There is no blank line and no prose.",
    "\nintent-pass: 1\nact:\n- <aim> born inferred\nshift: none\ncell:\n- <turn-label> <aim>",
);

/// The invitation on a Deep ask and on a Deep repair for a missing block.
/// The sentence is [`FAST_INVITE`].
pub const DEEP_INVITE: &str = FAST_INVITE;

/// The shape a Deep preamble shows at the open and at the close.
/// The shape is [`FAST_SHAPE`]. The deep grammar between the two copies stays the deep grammar.
pub const DEEP_SHAPE: &str = FAST_SHAPE;

/// Java `GraphGrokDoor.deepPreamble`. The invitation shape opens the grammar and closes it. One trailing newline is already gone.
const DEEP_PREAMBLE: &str = include_str!("deep_preamble.txt");

/// Java `GraphGrokDoor.preamble`. The invitation shape opens the grammar and closes it. One trailing newline is already gone.
const FAST_PREAMBLE: &str = include_str!("fast_preamble.txt");

/// The `deep_preamble` function returns the deep grammar with the aim counts filled in.
/// The first call renders the deep template through `render_grammar` and stores that string.
/// A later call returns the stored string. The template and the fast grammar stay as they are.
/// Fast sends [`fast_preamble`].
pub fn deep_preamble() -> &'static str {
    static RENDERED: OnceLock<String> = OnceLock::new();
    RENDERED.get_or_init(|| render_grammar(DEEP_PREAMBLE)).as_str()
}

/// The `fast_preamble` function returns the fast grammar with the aim counts filled in.
/// The first call renders the fast template through `render_grammar` and stores that string.
/// A later call returns the stored string. The template and the deep grammar stay as they are.
/// Deep sends [`deep_preamble`]. The return is the whole grammar.
pub fn fast_preamble() -> &'static str {
    static RENDERED: OnceLock<String> = OnceLock::new();
    RENDERED.get_or_init(|| render_grammar(FAST_PREAMBLE)).as_str()
}

/// The `grammar_for` function returns the preamble for `fast`.
/// True calls [`fast_preamble`]. False calls [`deep_preamble`].
/// The session, the model, and both templates stay as they are. The return is that preamble.
pub fn grammar_for(fast: bool) -> &'static str {
    if fast {
        fast_preamble()
    } else {
        deep_preamble()
    }
}

/// The `render_grammar` function fills the aim-count tokens in `template`.
/// It reads the preferred count and the cap from `aim_limits`.
/// It replaces `{{aim-words-max}}` with the cap, then `{{aim-words}}` with the preferred count.
/// The preferred count is `casserole.graph.aim-words`. The cap is `casserole.graph.aim-words-max`.
/// `template` stays as it is. The return is the filled copy.
fn render_grammar(template: &str) -> String {
    let (preferred, max) = aim_limits();
    template
        .replace("{{aim-words-max}}", &max.to_string())
        .replace("{{aim-words}}", &preferred.to_string())
}

/// The `aim_limits_of` function reads the aim counts from `text`.
/// The preferred count starts at 3 and the cap starts at 4.
/// An integer at `casserole.graph.aim-words` replaces the preferred count.
/// An integer at `casserole.graph.aim-words-max` replaces the cap.
/// A missing key, a value that is not an integer, or text that is not YAML leaves that start.
/// A cap below 1 becomes 1. A cap above 8 becomes 8.
/// A preferred count below 1 becomes 1. A preferred count above the cap becomes the cap.
/// `text` stays as it is. The return is the preferred count, then the cap.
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

/// The `aim_limits` function returns the aim counts from the application file.
/// The first call joins the crate directory with `../../../src/main/resources/application.yaml` and reads that file.
/// A read that succeeds passes the text to `aim_limits_of`. A read that fails uses 3 and 4.
/// The pair is stored, and a later call returns the stored pair. The file stays as it is.
/// The return is the preferred count, then the cap.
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

/// The `aim_words_max` function returns the aim-word cap as a length.
/// It takes the second number from `aim_limits` and casts that number to `usize`.
/// The preferred count stays as it is. The return is that cap.
fn aim_words_max() -> usize {
    aim_limits().1 as usize
}

/// The `boot_for` function returns the pool boot name for `fast`.
/// True returns `dsl`. False returns `dsl-deep`.
/// The function does not open a pool and does not change a session.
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
    /// Finished asks and replies. The ask still in flight is not here.
    rounds: Vec<(String, String)>,
}

impl Default for DslSession {
    /// The `default` method returns a cold [`DslSession`].
    /// The hold, the pending ask, and the sent text are empty.
    /// The session is not warm and no ask is in flight.
    /// The grammar is already chosen, and that choice is the deep grammar.
    /// Nothing is read and nothing is sent.
    fn default() -> Self {
        Self {
            held: String::new(),
            pending: String::new(),
            warm: false,
            sent: String::new(),
            flying: false,
            grammar_set: true,
            fast_grammar: false,
            rounds: Vec::new(),
        }
    }
}

impl DslSession {
    /// The `begin` method clears the window this session holds.
    /// It clears the hold, the pending ask, and the sent text.
    /// It marks the session cold and marks no ask in flight.
    /// The grammar choice stays. The next ask sends the preamble. The method does not send that ask.
    pub fn begin(&mut self) {
        self.held.clear();
        self.pending.clear();
        self.warm = false;
        self.sent.clear();
        self.flying = false;
        // @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
        self.rounds.clear();
    }

    /// The `use_grammar` method stores `fast` as the grammar this session uses.
    /// When a grammar is already chosen and `fast` differs from that choice, it calls `begin` first.
    /// The first Fast after Deep opens a new session. Deep after Fast does the same.
    /// The same grammar leaves the hold.
    /// It then stores `fast` and marks the grammar chosen. It does not compose an ask.
    pub fn use_grammar(&mut self, fast: bool) {
        if self.grammar_set && self.fast_grammar != fast {
            self.begin();
        }
        self.fast_grammar = fast;
        self.grammar_set = true;
    }

    /// The `compose` method builds the text for one ask and marks that ask in flight.
    /// It stores `ask` as the pending ask.
    /// When the session is warm and `ask` does not carry a mood block, it replaces the hold with that hold after `drop_quiet_mood`.
    /// A quiet ask leaves a stored mood block off that text.
    /// A cold session is `preamble`, a newline, and `ask`. A warm session is the held text and `ask`.
    /// That text is stored as the sent window, and it is the window while the ask is in flight.
    /// The grammar choice and the warm mark stay. The model stays. The return is the sent text.
    pub fn compose(&mut self, preamble: &str, ask: &str) -> String {
        self.pending = ask.to_string();
        if self.warm && !ask_carries_mood(ask) {
            // @aa-sdd L40 aetheris-plan-f-414.001.md FINESSE:f-414
            self.held = drop_quiet_mood(&self.held);
            // @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
            self.quiet_rounds();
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

    /// The `context` method returns the DSL window.
    /// An ask in flight returns a copy of the text that ask sent.
    /// A quiet session returns a copy of the hold. A new session returns an empty string.
    /// The session fields stay as they are.
    pub fn context(&self) -> String {
        if self.flying {
            self.sent.clone()
        } else {
            self.held.clone()
        }
    }

    /// The `land` method keeps a finished ask in the hold.
    /// An empty `reply` adds no assistant block. Any other `reply` adds `assistant`, that reply, and a blank line.
    /// The pending ask is copied. `held_ask` keeps the labels of that ask, and the words on those window lines leave.
    /// When `sent` ends with the ask and the ask is not empty, the prefix is `sent` without that suffix.
    /// Otherwise the prefix is a copy of `sent`.
    /// When the ask does not carry a mood block, `drop_quiet_mood` runs on the prefix and on the kept ask.
    /// A quiet ask leaves a stored mood block off the hold.
    /// The hold becomes the prefix, the kept ask, and the assistant block.
    /// The session becomes warm, the in-flight mark clears, and the sent text clears.
    /// The pending ask and the grammar choice stay. The model stays. A thrown ask does not call this method.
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
        // @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
        self.rounds.push((kept, reply.to_string()));
        self.warm = true;
        self.flying = false;
        self.sent.clear();
    }

    /// The `fast` method reports the grammar this session has chosen.
    /// True is the fast preamble. False is the deep preamble.
    /// A new session is deep. The hold stays. The return is that flag.
    pub fn fast(&self) -> bool {
        self.fast_grammar
    }

    /// The `rounds` method returns the finished asks and replies.
    /// Each pair is the kept ask, then the reply. The ask in flight is not included.
    /// The session stays. The return is a copy of those pairs.
    pub fn rounds(&self) -> Vec<(String, String)> {
        self.rounds.clone()
    }

    /// The `quiet_rounds` method leaves a stored mood block off each finished ask.
    /// The reply on that round stays. A round whose ask has no mood block is copied back the same.
    fn quiet_rounds(&mut self) {
        for round in &mut self.rounds {
            round.0 = drop_quiet_mood(&round.0);
        }
    }
}

struct ReadLine<'a> {
    text: &'a str,
    next: usize,
}

/// The `read_line` function returns one line of `text` starting at `at`.
/// An `at` at or past the end returns `None`.
/// The line runs to the next newline, or to the end when no newline remains.
/// A carriage return at the end of that line is left off the text.
/// The next index is one past the newline, or the end when the line had no newline.
/// `text` stays as it is. The return is that line and the next index.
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

/// The `ask_carries_mood` function reports whether `ask` holds a mood block.
/// It reads lines from the start. A line whose text is exactly `mood:` returns true.
/// A line that is exactly `mood:` is the block this walk writes while the mood is live.
/// A line whose next index does not advance stops the walk. Any other line continues.
/// No such line returns false. `ask` stays as it is.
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

/// The `mood_block_end` function returns the index just after the mood block that starts at `at`.
/// It reads lines while they start with `- `. A dash line whose next index does not advance returns `None`.
/// The next line must be the mood opener. A different line returns `None`.
/// It then skips the mood line and requires the closer. A missing line or a different closer returns `None`.
/// A following line that contains the mood-group sentence is skipped too.
/// The shape is the block `step_ask` writes.
/// A line that is not that shape returns `None`, and the caller keeps the line.
/// `text` stays as it is. The return is the index after the block.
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

/// The `push_line` function copies one slice of `text` onto `out`.
/// It appends `text` from `at` up to `end`. When `nl` is true it appends a newline.
/// `text` stays as it is. The function returns nothing.
fn push_line(out: &mut String, text: &str, at: usize, end: usize, nl: bool) {
    out.push_str(&text[at..end]);
    if nl {
        out.push('\n');
    }
}

/// The `drop_quiet_mood` function returns `text` without a quiet mood block or a stored mapping check.
/// A `text` that contains neither `mood:` nor the mapping-check sentence returns a copy, and the walk does not run.
/// Otherwise it reads each line. Inside an assistant reply it copies every line until `intent-ask: 1`, and that label ends the reply.
/// A line that is exactly `assistant` starts that reply and is copied.
/// A line that is exactly `mood:` is dropped when `mood_block_end` recognizes the block, and the walk continues after that block.
/// A line that starts with the mapping-check sentence is dropped. Every other line is copied.
/// A line whose next index does not advance stops the walk.
/// A walk that dropped nothing returns a fresh copy of `text`. A walk that dropped a block returns the copy it built.
/// The assistant reply stays. A line outside that block stays. `text` stays as it is.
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

/// The `held_ask` function returns `ask` with the window words removed.
/// An empty `ask` returns an empty string. It reads each line.
/// A line that is exactly `window:` starts the window and is copied whole.
/// A later line that starts with `- ` keeps the label and drops the words after the first space.
/// A dash line with no space is copied whole. Any other line ends the window and is copied whole.
/// A newline on the source line is copied. The last line stops the walk.
/// A later round keeps the turn label and drops the words after it. `ask` stays as it is.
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

/// One seated message. `role` is `system`, `user`, or `assistant`. `text` is that message.
pub struct SeatedLine {
    pub role: &'static str,
    pub text: String,
}

/// The `seated_lines` function builds the messages one non-pool ask sends.
/// The first line is `grammar` as `system`. Each finished round is a user line and then an assistant line.
/// The last line is `ask` as `user`. A null grammar in Java is empty. An empty `grammar` is sent as empty.
/// `rounds` and `ask` stay as they are. The return is those lines.
// @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
pub fn seated_lines(grammar: &str, rounds: &[(String, String)], ask: &str) -> Vec<SeatedLine> {
    let mut lines = Vec::with_capacity(1 + rounds.len() * 2 + 1);
    lines.push(SeatedLine {
        role: "system",
        text: grammar.to_string(),
    });
    for (sent, reply) in rounds {
        lines.push(SeatedLine {
            role: "user",
            text: sent.clone(),
        });
        lines.push(SeatedLine {
            role: "assistant",
            text: reply.clone(),
        });
    }
    lines.push(SeatedLine {
        role: "user",
        text: ask.to_string(),
    });
    lines
}

/// The fields one graph ask reads from the stored seat and the session.
/// `family` is the provider word. `llama-openapi` is the llama family. Any other unknown word is grok.
/// `fast` is the session grammar after the walk has adopted it. `thinking` is the ear for this family.
pub struct GraphCallIn<'a> {
    pub family: &'a str,
    pub kept: bool,
    pub thinking: bool,
    pub fast: bool,
    pub effort: &'a str,
    pub send_effort: bool,
    pub stream: bool,
    pub temperature: f64,
    pub max_tokens: i32,
    pub ollama_level: &'a str,
    pub llama_temperature: Option<f64>,
    pub llama_max_tokens: Option<i32>,
}

/// The tune one graph ask sends. `seated` is false only for pool, which sends one composed user line.
#[derive(Clone, Debug, PartialEq)]
pub struct GraphCall {
    pub think_stream: bool,
    pub send_reasoning_effort: bool,
    pub reasoning_effort: String,
    pub think: String,
    pub temperature: Option<f64>,
    pub max_completion_tokens: Option<i32>,
    pub pool_boot: String,
    pub seated: bool,
}

/// The `graph_call` function builds the tune for `input`.
/// Pool sends no stream, keeps send effort on, and uses `pool_level` for the effort. A blank pool effort becomes `high`.
/// Pool sets `think` to `true` only when `thinking` is on. The boot is `dsl` when `fast` is on and `dsl-deep` when it is off.
/// Pool temperature and cap stay absent. Pool is not seated.
/// A kept Grok seat sends the stored effort, the stored send flag, the stored temperature, and the stored cap.
/// A stored cap under 1 goes out as 4000. The stream is on when `thinking` is on or the stored stream flag is on.
/// An unkept Grok seat sends effort `high`, leaves send on, and turns the stream on only when `thinking` is on.
/// An unkept Grok seat leaves temperature and cap absent. Grok leaves `think` empty and sends no pool boot. Grok is seated.
/// Ollama leaves the stream off and sends no Grok effort. Thinking off leaves `think` empty. Thinking on sends the stored level, or the word `true` when that level is empty.
/// Llama leaves the stream off, the effort empty, and `think` empty. A stored llama temperature is sent. A stored llama cap is sent. Absent fields stay absent.
/// Any other family uses the Grok rule. The input stays. The return is that tune.
// @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
pub fn graph_call(input: &GraphCallIn<'_>) -> GraphCall {
    match input.family {
        "pool" => GraphCall {
            think_stream: false,
            send_reasoning_effort: true,
            reasoning_effort: crate::model::pool_level(input.effort),
            think: if input.thinking {
                "true".to_string()
            } else {
                String::new()
            },
            temperature: None,
            max_completion_tokens: None,
            pool_boot: boot_for(input.fast).to_string(),
            seated: false,
        },
        "ollama" => GraphCall {
            think_stream: false,
            send_reasoning_effort: true,
            reasoning_effort: String::new(),
            think: if input.thinking {
                if input.ollama_level.is_empty() {
                    "true".to_string()
                } else {
                    input.ollama_level.to_string()
                }
            } else {
                String::new()
            },
            temperature: None,
            max_completion_tokens: None,
            pool_boot: String::new(),
            seated: true,
        },
        "llama-openapi" => GraphCall {
            think_stream: false,
            send_reasoning_effort: true,
            reasoning_effort: String::new(),
            think: String::new(),
            temperature: input.llama_temperature,
            max_completion_tokens: input.llama_max_tokens,
            pool_boot: String::new(),
            seated: true,
        },
        _ => {
            if input.kept {
                GraphCall {
                    think_stream: input.thinking || input.stream,
                    send_reasoning_effort: input.send_effort,
                    reasoning_effort: input.effort.to_string(),
                    think: String::new(),
                    temperature: Some(input.temperature),
                    max_completion_tokens: Some(if input.max_tokens < 1 {
                        4000
                    } else {
                        input.max_tokens
                    }),
                    pool_boot: String::new(),
                    seated: true,
                }
            } else {
                GraphCall {
                    think_stream: input.thinking,
                    send_reasoning_effort: true,
                    reasoning_effort: "high".to_string(),
                    think: String::new(),
                    temperature: None,
                    max_completion_tokens: None,
                    pool_boot: String::new(),
                    seated: true,
                }
            }
        }
    }
}

/// The `applied_thought` function returns the thought `settle_grammar` may apply.
/// Pool returns `thought`. Grok, Ollama, Llama, and any other family return an empty string.
/// A non-empty thought can still pass when the caller passes it in. This function chooses that text.
/// `thought` stays as it is.
// @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
pub fn applied_thought(family: &str, thought: &str) -> String {
    if family == "pool" {
        thought.to_string()
    } else {
        String::new()
    }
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

/// The `seal_ask` function chooses the seal for `model` and `turns`.
/// An empty `turns` list returns [`SealAsk::Quiet`]. A phrase graph returns [`SealAsk::Quiet`].
/// An empty graph, or a graph that holds only mood seeds, returns [`SealAsk::Fresh`].
/// A graph that already holds an aim returns [`SealAsk::Newest`].
/// The caller still gates Enable Graph, the vault user, and a walk already in flight.
/// `model` and `turns` stay as they are.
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

/// The `opening_window` function returns the window for an opening of `turn` at `newest`.
/// It copies each earlier turn in `turns` whose carried mark is set, and it stops before `newest`.
/// It then copies the turn at `newest` when that index exists, whether or not that turn is carried.
/// Turns after `newest` stay out. An index past the end adds no sealed turn.
/// `turns` stays as it is. The return is that window.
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

/// The `step_window` function returns the window for one ask.
/// An `at` past the end of `turns` returns an empty list.
/// When `mood_new` is true it returns every turn from the start through `at`.
/// A new mood intent hears every turn through this one. A carried mark does not drop an earlier turn in that case.
/// When `at` is zero and the mood is not new, opening fresh hears only the turn at index zero.
/// Any other index returns `opening_window` of `turns` and `at`. `turns` stays as it is.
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

/// The `turns_through` function returns every turn from the start through `newest`.
/// The end is one past `newest`, or the length of `turns` when `newest` is past the end.
/// The copy includes a turn that is not carried. Turns after that end stay out. `turns` stays as it is.
pub fn turns_through(turns: &[GraphTurn], newest: usize) -> Vec<GraphTurn> {
    let end = (newest + 1).min(turns.len());
    turns[..end].to_vec()
}

/// The `bare_aim` function reports whether `id` is still a bare mood intent on `model`.
/// It returns `model.bare_aim` for `id`.
/// Meat, an edge, evidence, a carry, or a referent means the ask has already related it, and that aim returns false.
/// A missing intent returns false. `model` stays as it is.
fn bare_aim(model: &GraphModel, id: &str) -> bool {
    model.bare_aim(id)
}

/// The `mood_open` function reports whether `model` still has an open mood aim.
/// An unborn aim is open, and a model whose mood is new returns true.
/// A quiet switch is closed, and a model whose mood is not live returns false.
/// Otherwise it walks the intent ids. A bare mood aim sets the bare mark.
/// An aim that is not a mood aim and is not a spent mood aim sets the other mark.
/// A bare mood intent on a graph that already holds another aim is open.
/// A mood aim that already carries meat, an edge, evidence, a carry, or a referent does not set the bare mark.
/// The return is true only when both marks are set. `model` stays as it is.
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

/// The `seated_bare_mood` function returns the bare mood intents already on `model`.
/// A model that is neither live nor new returns an empty list. A quiet switch returns an empty list.
/// Otherwise it keeps each mood aim that the model already holds and that `bare_aim` accepts, in mood-aim order.
/// An unborn aim stays off this list. `model` stays as it is.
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

/// The `mood_span` function returns the turns this ask hears.
/// A mapping check, a closed mood, an empty `all`, or an empty `window` returns a copy of `window`.
/// A mapping check keeps the window the caller built.
/// Otherwise it finds the last turn in `all` whose label and card match the last turn of `window`.
/// A miss on that pair tries the last turn whose label matches. A miss on both returns a copy of `window`.
/// A hit returns every turn through that index, or a copy of `window` when that span is empty.
/// A reactivated mood aim hears every turn through the one being asked.
/// `model`, `all`, `window`, and `opening` stay as they are.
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

/// The `turns_left` function returns how many turns sit after `index` in a list of `count` turns.
/// An `index` at or past `count` returns zero. The last ask hears zero.
/// Any earlier index returns `count` minus `index` minus one. The arguments stay as they are.
pub fn turns_left(count: usize, index: usize) -> i32 {
    if index >= count {
        0
    } else {
        (count - index - 1) as i32
    }
}

/// The `turn_ids` function returns one id for each turn in `turns`.
/// A card id wins. An empty card uses the label.
/// A blank id is left out. A repeated id is left out. The first copy stays, in walk order.
/// `turns` stays as it is.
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

/// The `pending_count` function counts armed turns that are not in the live walk.
/// It counts each id in `armed` that `walking` does not hold.
/// `armed` and `walking` stay as they are. The return is that count.
pub fn pending_count(armed: &[String], walking: &[String]) -> i32 {
    armed
        .iter()
        .filter(|id| !walking.iter().any(|held| held == *id))
        .count() as i32
}

/// The `shown_pending` function returns the foot count for `load_left` and `waiting`.
/// A `load_left` above zero returns `load_left`. A positive load count wins.
/// A zero or negative `load_left` returns `waiting`. A zero load count shows the waiting cards.
/// The arguments stay as they are.
pub fn shown_pending(load_left: i32, waiting: i32) -> i32 {
    if load_left > 0 {
        load_left
    } else {
        waiting
    }
}

/// The `brief` function returns the ask Java sends for `turns`.
/// An empty list returns an empty string. One turn uses opening `fresh`.
/// More than one turn uses opening `import` and adds `step: 1 of 1`.
/// The body is `intent-ask: 1`, that opening, the last turn's label, and a window line for every turn.
/// Each window line is the label and `one_line` of the words.
/// The body then names already-read, graph, quiet, and constraint as `none`.
/// It does not read a model and it does not write a mood block. `turns` stays as it is.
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

/// The `step_ask` function returns one step of a load for `model`, `all`, `window`, and `opening`.
/// An empty `window` returns an empty string. The caller passes `opening`. The first window uses `fresh`. A later window uses `turn`.
/// It takes the span from `mood_span`. The body starts with `intent-ask: 1` and that opening.
/// The turn label is the last span turn. Each window line is a span label and `one_line` of the words.
/// Opening `turn` omits already-read. Opening `map` omits already-read.
/// Any other opening lists turns in `all` that sit before the first span label and whose label is not already in the span.
/// An empty already-read group is omitted.
/// The graph list is each intent that is not quiet. The second word is `inferred` when that is the stored mark, and `stated` otherwise.
/// The aim is passed through `bracket`. No such aim writes `- none`.
/// The quiet list is each quiet intent id, unbracketed, or `- none`.
/// The constraint list writes `pin`, `exclude`, and `reject` for each intent that holds that mark, or `- none`.
/// A live mood writes `mood:`, each mood aim through `bracket`, the opener, `one_line` of the mood line, and the closer.
/// A new mood then says each new aim is inserted and resolved through this ask.
/// An open mood that is not new says to resolve each mood aim and not to retire or drop it.
/// Any other live mood says the aims are already intents, not to retire or drop them, and to relate another aim when the cell sits with that mood.
/// Each of those three lines ends with the mood-group sentence.
/// Opening `map` then says this is an intent mapping check, the graph stays, relations may change, and an unsure birth is omitted.
/// `model`, `all`, and `window` stay as they are. The return is that ask.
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

/// The `step_ask_sent` function returns the production ask.
/// It builds the situation with [`step_ask`], then the invitation and a newline.
/// Fast uses [`FAST_INVITE`]. Deep uses [`DEEP_INVITE`]. An empty situation stays empty.
/// `model`, `all`, and `window` stay as they are. The return is that ask.
// @aa-sdd L40 aetheris-plan-f-477.001.md FINESSE:f-477
pub fn step_ask_sent(
    model: &GraphModel,
    all: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    fast: bool,
) -> String {
    let ask = step_ask(model, all, window, opening);
    if ask.is_empty() {
        return ask;
    }
    let invite = if fast { FAST_INVITE } else { DEEP_INVITE };
    format!("{ask}{invite}\n")
}

/// The first seat records the words and does not ask. A later change asks only while the mood is live.
pub struct MoodToken {
    pub seen: bool,
    pub ask: bool,
}

/// The `mood_token_check` function returns the next mood token for `seen`, `prior`, `next`, and `live`.
/// A false `seen` returns a token that is seen and does not ask. The first seat records the words and does not ask.
/// Otherwise a length mismatch, or a pair that differs under ASCII case, is a change.
/// The return is seen, and it asks only when `live` is true and the words changed.
/// A quiet switch does not ask. The same words do not ask. `prior` and `next` stay as they are.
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

/// The `map_window` function returns the turns in `turns` that still sit in the context window.
/// It copies each turn whose carried mark is set, in the same order.
/// A turn that is not carried stays out. `turns` stays as it is.
pub fn map_window(turns: &[GraphTurn]) -> Vec<GraphTurn> {
    turns
        .iter()
        .filter(|turn| turn.carried)
        .cloned()
        .collect()
}

/// The `bracket` function returns `name` wrapped when the name has more than one word.
/// More than one whitespace word returns the name inside brackets.
/// One word, or none, returns a copy of `name`. `name` stays as it is.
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

/// The `settle` function returns what one reply does to the step on the fast grammar.
/// It calls `settle_grammar` with `model`, `known`, `window`, `opening`, `reply`, `thought`, `ask`, `repaired`, and true.
/// The reply, or the thought, or one repair, is the return. A repair is the next ask. A miss leaves the model.
/// A second miss leaves the step. The wire reply is landed by the caller either way. This function does not land it.
/// The fast grammar is the grammar this function reads. The model stays as it is.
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

/// The `settle_grammar` function returns what one reply does to the step on the grammar `fast` selects.
/// A `reply` that `fault_grammar` accepts returns [`Settle::Apply`] of that reply.
/// Otherwise a non-empty `thought` that `fault_grammar` accepts returns [`Settle::Apply`] of that thought.
/// A `repaired` ask then returns [`Settle::Miss`]. A second miss leaves the step.
/// Any other reply returns [`Settle::Repair`] of `repair` for the fault, or for `missing block` when that call returns none.
/// The reply, or the thought, or one repair, is the return. Fast reads supports, refines, contains, and pulls against.
/// Deep also reads sits, heads, founded, parent, and partner.
/// The model stays as it is. The wire reply is not landed here.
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
    Settle::Repair(repair_sent(problem, ask, fast))
}

/// The `repair` function returns the one repair for `problem` and `ask` on the deep grammar.
/// It calls [`repair_sent`] with `fast` false.
/// A missing block names the invitation. The original ask follows the rule.
/// `problem` and `ask` stay as they are.
pub fn repair(problem: &str, ask: &str) -> String {
    repair_sent(problem, ask, false)
}

/// The `repair_sent` function returns the one repair for the grammar `fast` selects.
/// The text is `intent-repair: 1`, the fault, the rule from `rule_for`, and then `ask`.
/// A missing block names the invitation on Fast and on Deep.
/// The original ask follows the rule. The first reply's talk stays out.
/// `problem` and `ask` stay as they are.
// @aa-sdd L40 aetheris-plan-f-477.001.md FINESSE:f-477
pub fn repair_sent(problem: &str, ask: &str, fast: bool) -> String {
    format!("intent-repair: 1\nfault: {problem}\nrule: {}\n{ask}", rule_for(problem, fast))
}

/// The `fault` function returns the fault in `reply` on the fast grammar.
/// It calls `fault_grammar` with `model`, `known`, `window`, `opening`, `reply`, and true.
/// A `None` return is a passing block. The fast grammar is the grammar this function reads.
/// The model stays as it is.
pub fn fault(
    model: &GraphModel,
    known: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    reply: &str,
) -> Option<&'static str> {
    fault_grammar(model, known, window, opening, reply, true)
}

/// The `fault_grammar` function returns the fault in `reply` on the grammar `fast` selects.
/// `read` parses `reply`. A missing block returns `missing block`.
/// It records a mood hold, a pinned drop, and a forbidden aim that `legal_write` does not accept.
/// `prepare` then edits that parsed block with `model`, `known`, and `opening`. `window` is not read.
/// `fault_ready` returns the fault, or `None` when the block passes.
/// A `None` return is a passing block on the grammar the walk sent.
/// Fast reads supports, refines, contains, and pulls against.
/// Deep also reads sits, heads, founded, parent, and partner.
/// The model stays as it is.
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

/// The `apply_pass` function writes a parsed `reply` onto `model` with the fast grammar.
/// It calls `apply_grammar` with `model`, `reply`, `known`, `window`, and true.
/// A parsed block writes the model. Births run before relations. A missing block writes nothing.
/// The caller runs [`fault`] first. This function still applies a block that would have faulted.
/// The fast grammar is the grammar this function reads.
/// `reply`, `known`, and `window` stay as they are.
pub fn apply_pass(model: &mut GraphModel, reply: &str, known: &[GraphTurn], window: &[GraphTurn]) {
    apply_grammar(model, reply, known, window, true);
}

/// The `apply_grammar` function writes a parsed `reply` onto `model` on the grammar `fast` selects.
/// It calls `apply_opened` with `model`, `reply`, `known`, `window`, `fast`, and opening `turn`.
/// A parsed block writes the model. A missing block writes nothing.
/// Fast reads supports, refines, contains, and pulls against.
/// Deep also reads sits, heads, founded, parent, and partner.
/// `reply`, `known`, and `window` stay as they are.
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

/// The `apply_opened` function writes the passing lines of `reply` onto `model`.
/// `read` parses `reply` with `fast`. A missing block returns and leaves `model` as it is.
/// `prepare` then edits that block for `model`, `known`, and `opening`. Opening fresh keeps a birth.
/// `apply_parsed` writes the block using `known` and `window`. The function does not stop for a fault.
/// `reply`, `known`, and `window` stay as they are.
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

/// The `read` function parses `reply` into a pass on the grammar `fast` selects.
/// Lines before the first `intent-pass:` line are skipped. A fence line is skipped. A blank line ends the block.
/// A bullet is given to `take_bullet` under the current group. A line with no colon is skipped.
/// An unknown key is skipped. A `color` key is skipped, and the color flag stays false.
/// An `intent-pass` value other than `1` returns `None`. The value `1` marks the block seen and clears the group.
/// A value of `none` marks an act or a shift as seen and clears the group.
/// Any other known key marks an act or a shift as seen and stores that key as the group.
/// The bad-shift flag and the bad-line flag stay false. No `intent-pass` line returns `None`.
/// `reply` stays as it is. The return is the pass.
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

/// The `known_key` function reports whether `key` is a pass label.
/// The labels are intent-pass, turn, mention, referent, meat, relation, evidence, constraint-kept, quiet, cell, act, shift, and color.
/// Any other key returns false. `key` stays as it is.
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

/// The `take_bullet` function stores one bullet of `line` on `pass`.
/// It splits `line`. When the first word is a group word, it tries `take_list` under that word and the rest from `strip_first`.
/// A hit returns. It then tries `take_list` under `group` and the whole `line`. A hit returns.
/// When `group` is not `relation`, it tries the line once more as a relation.
/// `fast` is the grammar those tries read. A miss leaves `pass` as it is. The function returns nothing.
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

/// The `group_word` function reports whether `token` names a bullet group.
/// The match is ASCII case-insensitive.
/// The names are act, shift, meat, relation, evidence, cell, referent, mention, constraint-kept, and quiet.
/// Any other token returns false. `token` stays as it is.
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

/// The `strip_first` function returns `line` after its first token.
/// Leading spaces and tabs are skipped.
/// A bracketed token runs through its closing bracket, and a missing closer drops the rest of the line.
/// Any other token runs to the next space or tab. Spaces and tabs after that token are skipped.
/// The return is the remainder. `line` stays as it is.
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

/// The `proof_and_turn` function splits a turn label off the end of `rest`.
/// Two or more parts whose last part is a turn label return the earlier parts joined by spaces, and that label.
/// Any other `rest` returns every part joined by spaces and no label. `rest` stays as it is.
fn proof_and_turn(rest: &[String]) -> (String, Option<String>) {
    if rest.len() >= 2 && turn_label(rest.last().unwrap()) {
        let proof = rest[..rest.len() - 1].join(" ");
        return (proof, Some(rest.last().unwrap().clone()));
    }
    (rest.join(" "), None)
}

/// The `turn_label` function reports whether `token` is a turn id.
/// The match is ASCII case-insensitive.
/// The token must start with `turn-` and the rest must be one or more ASCII digits.
/// Any other token returns false. `token` stays as it is.
fn turn_label(token: &str) -> bool {
    let lower = token.to_ascii_lowercase();
    let Some(rest) = lower.strip_prefix("turn-") else {
        return false;
    };
    !rest.is_empty() && rest.chars().all(|ch| ch.is_ascii_digit())
}

/// The `has_write` function reports whether `pass` holds a graph write.
/// An act, a relation, a meat line, a cell, evidence, a referent, a mention, a dropped word, or a quiet aim counts.
/// A shift and a constraint-kept row do not count. An empty pass returns false. `pass` stays as it is.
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

/// The `legal_write` function reports whether `pass` holds a line whose aim is not a forbidden name.
/// An act, a shift, a meat line, a cell, evidence, a mention, a dropped word, or a quiet aim counts when its aim is not forbidden.
/// A relation counts when the source and every target are not forbidden.
/// A referent counts when both names are not forbidden.
/// A block of only forbidden names is not a write. `pass` stays as it is.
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

/// The `pinned_drop` function reports whether `pass` drops a pinned intent on `model`.
/// A shift whose kind is `intent`, whose verb is `dropped`, and whose aim `model` has pinned returns true.
/// Any other pass returns false. `model` and `pass` stay as they are.
fn pinned_drop(model: &GraphModel, pass: &Pass) -> bool {
    pass.shifts
        .iter()
        .any(|(kind, aim, verb)| kind == "intent" && verb == "dropped" && model.pinned(aim))
}

/// The `prepare` function drops pass rows that `opening` will not apply.
/// Opening `fresh` keeps only acts whose verb is `born`, drops shift verbs `dropped` and `changed`, and clears dropped words.
/// Other openings leave those rows.
/// Cell rows whose label `card_of` cannot find in `known` are dropped.
/// Evidence whose turn label `card_of` cannot find is dropped, and evidence with no turn stays.
/// A retired act whose aim `held_back` accepts is dropped.
/// An intent shift that drops an aim `held_back` accepts is dropped.
/// An intent shift whose aim is longer than 64 characters is dropped. A shift whose kind is not `intent` stays.
/// An added intent shift with no born act for that aim is dropped.
/// A changed intent shift with no revised act is dropped.
/// A dropped intent shift with no retired act is dropped.
/// A dropped intent shift whose aim is not on `model` and has no born act is dropped.
/// An act whose aim is longer than 64 characters is dropped.
/// A reinforced act whose aim is not on `model` is dropped.
/// A reinforced act that also has an added, dropped, or changed intent shift is dropped.
/// When `has_write` is true, forbidden aims are removed from acts, shifts, meats, cells, and evidence.
/// Relations, referents, mentions, dropped words, and quiet rows are not stripped there.
/// `model` and `known` stay as they are. `pass` is the block that changes.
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

/// The `held_back` function reports whether `aim` cannot leave `model`.
/// A pinned aim returns true. A live mood aim returns true.
/// Any other aim returns false. `model` stays as it is.
fn held_back(model: &GraphModel, aim: &str) -> bool {
    model.pinned(aim) || (model.mood_live() && model.mood_aim(aim))
}

/// The `take_list` function stores one `line` of `group` on `pass` and returns whether the line was taken.
/// A line that is `none`, ignoring ASCII case, returns true and stores nothing. The line is split.
/// An `act` line needs an act verb that is not the first word and that leaves at most one word after it.
/// The aim is the words before the verb. A bad aim returns false.
/// The mark is the lowercased word after the verb, or empty when the verb is last. The row stores the aim, the lowercased verb, and the mark.
/// A `shift` line that drops a word on an aim stores that pair, marks a shift seen, and returns true.
/// Any other shift needs a shift verb as the last word and not the first. The row is an intent shift of that aim and the lowercased verb.
/// A `meat` line needs `on` as the second word and a first word with no space. The row is that word and the aim after `on`.
/// A `cell` line needs at least two words. The row is the first word and the aim after it.
/// An `evidence` line with `sees` stores the aim, the proof, and a turn label when the last proof word is one.
/// Two words with no `sees` store the aim, the second word, and no turn. Any other evidence line returns false.
/// A `relation` line stores the row `relation` parses with `fast`, or returns false.
/// A `referent` line needs `same` with an aim on each side.
/// A `mention` line of three words whose middle word is `sees` stores the first and third words.
/// A `constraint-kept` line stores the first word in lowercase and the aim after it.
/// A `quiet` line stores the joined aim. An aim that `aim_ok` rejects returns false, except a mention line, which is not checked.
/// Any other group returns false. A false return leaves `pass` as it is. `line`, `group`, and `fast` stay as they are.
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

/// The `one_word_relation` function reports whether `word` is a one-word relation for `fast`.
/// The match is ASCII case-insensitive. Supports, refines, and contains return true.
/// Sits, heads, founded, parent, and partner return true only when `fast` is false.
/// Any other word returns false. `word` stays as it is.
fn one_word_relation(word: &str, fast: bool) -> bool {
    match word.to_ascii_lowercase().as_str() {
        "supports" | "refines" | "contains" => true,
        "sits" | "heads" | "founded" | "parent" | "partner" => !fast,
        _ => false,
    }
}

/// The `relation` function parses one relation from `parts` on the grammar `fast` selects.
/// Fewer than three words returns `None`.
/// It scans from the second word through the word before the last.
/// The first `pulls against` pair wins, and the name is `pulls against`.
/// Otherwise the first one-word relation from `one_word_relation` wins, and the name is that word in lowercase.
/// No verb returns `None`. The source is the words before the verb. The target is the words after it.
/// A source or a target that `aim_ok` rejects returns `None`.
/// The return is the source, the name, and that one target. `parts` stays as it is.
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

/// The `fault_ready` function returns the fault for a pass that `prepare` has already edited.
/// A pass that `has_write` accepts returns `None`.
/// A `name_only` pass, or a pass that `forbidden_aim` accepts, returns `name`.
/// A `held` pass returns `mood held`. A pass that never saw an act returns `missing act`.
/// A pass that never saw a shift returns `missing shift`.
/// `echo` of `model` and `pass` may return `missing echo` or `pinned drop`.
/// A `pinned` pass then returns `pinned drop`. Any other pass returns `None`.
/// `model` and `pass` stay as they are.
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

/// The `apply_parsed` function writes `pass` onto `model`.
/// A born act is skipped when the aim is longer than 64 characters, the model already holds it, the name is forbidden, `already_held` accepts it, or the model already has that node.
/// Any other born act is added. A mark other than `stated` is stored as `inferred`.
/// A revised act on an aim the model holds stores `stated` or `inferred` when that is the mark.
/// A retired act on an aim the model holds marks that aim quiet.
/// A referent whose right name is not tethered is skipped. The referent id is the one already stored for the right name, or a new id from the intent and that name.
/// The right name is written, then the left name, on that intent.
/// A meat word that is glue, an aim longer than 64 characters, or an aim the model does not hold is skipped.
/// A meat word already tethered to a different aim is linked from that aim to the new one, and the word is written as a referent.
/// A mention is read with `take_words` on the intent that holds the meat. The phrase is the meat, a space, and the mention.
/// A mention of `it`, `that`, or `this` binds to the previous meat and is not stored as a stone. A missing tether is skipped.
/// Each relation is appended with `relate`, including a repeat. A target that is not an intent is skipped.
/// Evidence uses the card `card_of` finds for its turn when that card is not empty, and otherwise uses the card of the last turn in `window`.
/// An aim the model holds receives that evidence. Each quiet aim is marked quiet.
/// Each dropped word is removed by writing the remaining meat back. A word that is not on the aim still writes that same text. The referent on a word that stays is kept.
/// A cell whose label `card_of` cannot find in `known` is skipped. An aim the model holds carries the card that was found.
/// When the last window card is not empty, a born aim the model holds and that `cites_window` does not cite carries that card.
/// `settle_mood_new` then clears a new mood whose aims are all intents.
/// Shift rows and constraint-kept rows are not written. `known`, `window`, and `pass` stay as they are.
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
        // @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
        if let Some(intent) = model.tether(meat).map(str::to_string) {
            model.take_words(&intent, &format!("{meat} {mention}"));
        }
    }
    for (from, relation, targets) in &pass.relations {
        // @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
        let ends: Vec<&str> = targets.iter().map(String::as_str).collect();
        model.relate(relation, from, &ends);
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
        // @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
        if !model.has_intent(aim) {
            continue;
        }
        let remaining = model
            .meat_words(aim)
            .into_iter()
            .filter(|held| held != word)
            .collect::<Vec<_>>()
            .join(" ");
        model.rewrite_meat(aim, &remaining);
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

/// The `already_held` function reports whether every meat word of `intent` in `pass` is already a referent on `model`.
/// Glue words are skipped. A meat word for a different aim is skipped.
/// No remaining meat word returns false. A remaining word with no referent returns false.
/// Every remaining word having a referent returns true. `model` and `pass` stay as they are.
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

/// The `mood_held` function reports whether `pass` retires or drops a live mood aim on `model`.
/// A model whose mood is not live returns false.
/// A retired act whose aim is a mood aim returns true.
/// An intent shift that drops a mood aim returns true.
/// Any other pass returns false. `model` and `pass` stay as they are.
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

/// The `pairs` function returns the first act and shift mismatch in `pass` against `model`.
/// An act whose aim is longer than 64 characters returns `length`.
/// A reinforced act whose aim is not on `model` returns `reinforced`.
/// A reinforced act that also has an added, dropped, or changed intent shift returns `reinforced`.
/// An intent shift whose aim is longer than 64 characters returns `length`. A shift whose kind is not `intent` is skipped.
/// An added shift with no born act returns `added`. A changed shift with no revised act returns `changed`.
/// A dropped shift with no retired act returns `dropped`.
/// A dropped shift whose aim is not on `model` returns `dropped unknown`.
/// No mismatch returns `None`. `model` and `pass` stay as they are.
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

/// The `cites` function returns the first card fault in `pass`.
/// A cell whose label `card_of` cannot find in `known` returns `unknown card`.
/// Evidence whose turn label `card_of` cannot find returns `unknown card`. Evidence with no turn is not that fault.
/// A born act that `cites_window` does not place in `window` returns `birth card`.
/// No such row returns `None`. `pass`, `known`, and `window` stay as they are.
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

/// The `cites_window` function reports whether `intent` cites a card inside `window`.
/// An empty `window` returns false.
/// A cell of `pass` whose aim is `intent` and whose label is in `window` returns true.
/// Evidence for `intent` with no turn returns true. Evidence for `intent` whose turn is in `window` returns true.
/// Any other pass returns false. `pass` and `window` stay as they are.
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

/// The `echo` function returns the first missing user-act echo in `pass` for `model`.
/// A pinned intent with no `pin` row in the kept list returns `missing echo`.
/// An excluded intent with no `exclude` row returns `missing echo`, unless the aim is a mood aim or a spent mood aim.
/// A rejected intent with no `reject` row returns `missing echo`.
/// A pinned intent with a dropped intent shift returns `pinned drop`.
/// No such intent returns `None`. `model` and `pass` stay as they are.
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

/// The `kept` function reports whether `pass` echoes `act` for `id`.
/// A kept row whose act is `act` and whose aim is `id` returns true.
/// Any other pass returns false. `pass` stays as it is.
fn kept(pass: &Pass, act: &str, id: &str) -> bool {
    pass.kept.iter().any(|(held, aim)| held == act && aim == id)
}

/// The `has_act` function reports whether `pass` has `act` for `intent`.
/// An act row whose aim is `intent` and whose verb is `act` returns true.
/// Any other pass returns false. `pass` stays as it is.
fn has_act(pass: &Pass, intent: &str, act: &str) -> bool {
    pass.acts.iter().any(|(aim, verb, _)| aim == intent && verb == act)
}

/// The `has_intent_shift` function reports whether `pass` has an intent shift of `kind` for `intent`.
/// A shift whose kind is `intent`, whose aim is `intent`, and whose verb is `kind` returns true.
/// Any other pass returns false. `pass` stays as it is.
fn has_intent_shift(pass: &Pass, intent: &str, kind: &str) -> bool {
    pass.shifts.iter().any(|(row, aim, verb)| row == "intent" && aim == intent && verb == kind)
}

/// The `has_shift` function reports whether `pass` has an intent shift of `kind`.
/// A shift whose kind is `intent` and whose verb is `kind` returns true. The aim is not compared.
/// Any other pass returns false. `pass` stays as it is.
fn has_shift(pass: &Pass, kind: &str) -> bool {
    pass.shifts.iter().any(|(row, _, verb)| row == "intent" && verb == kind)
}

/// The `forbidden_aim` function reports whether `pass` names a forbidden aim.
/// An act, a shift, a meat line, a cell, or evidence whose aim is forbidden returns true.
/// Relations, referents, mentions, dropped words, and quiet rows are not checked.
/// Any other pass returns false. `pass` stays as it is.
fn forbidden_aim(pass: &Pass) -> bool {
    pass.acts.iter().any(|(aim, _, _)| forbidden(aim))
        || pass.shifts.iter().any(|(_, aim, _)| forbidden(aim))
        || pass.meats.iter().any(|(_, aim)| forbidden(aim))
        || pass.cells.iter().any(|(_, aim)| forbidden(aim))
        || pass.evidence.iter().any(|(aim, _, _)| forbidden(aim))
}

/// The `phrase_graph` function reports whether every real aim on `model` is a forbidden name.
/// An empty graph returns false. An empty graph is not this case.
/// Mood aims and spent mood aims do not count. Mood seeds do not count.
/// A remaining aim that is not forbidden returns false.
/// At least one forbidden aim that is not a mood aim returns true. `model` stays as it is.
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

/// The `forbidden` function reports whether `id` is a reserved aim name.
/// `flat_name` of `id` must be `conversation map`, `intent pass`, `intent ask`, or `intent repair`.
/// Any other name returns false. `id` stays as it is.
fn forbidden(id: &str) -> bool {
    matches!(
        flat_name(id).as_str(),
        "conversation map" | "intent pass" | "intent ask" | "intent repair"
    )
}

/// The `flat_name` function returns `id` in lowercase with separators folded to single spaces.
/// A hyphen or a space becomes one space, and a separator at the start or after another separator adds no extra space.
/// A trailing separator adds no space. Every other character is copied in lowercase. `id` stays as it is.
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

/// The `rule_for` function returns the repair sentence for `problem`.
/// `missing block` returns the invitation. Fast and Deep each name their own invitation.
/// `missing act` returns `name one act line or the line act none`.
/// `missing shift` returns `name one shift line or the line shift none`.
/// `color` returns `a color line is a fault`.
/// `dropped on fresh` returns `a fresh canvas has no dropped line`.
/// `changed on fresh` returns `a fresh canvas has no changed line`.
/// `pinned drop` returns `a pinned intent stays on the graph`.
/// `unknown card` returns `name a card the conversation already holds`.
/// `birth card` returns `a birth cites a card inside the window`.
/// `missing echo` returns `echo every stored user act`.
/// `length` returns `a name stays within 64 characters`.
/// `line` returns the meat-line rule: one word, the word `on`, and one aim, with the configured cap and brackets for two or more words.
/// `reinforced` returns that a new intent is born and added, and that reinforced names an intent the graph already holds.
/// `name` returns the cap rule, and that conversation-map is not an aim.
/// `dropped unknown` returns `a node the walk has not accepted cannot be dropped`.
/// `mood held` returns that a mood intent stays, that it is not retired or dropped, and that another aim is related when the cell sits with that mood.
/// Any other `problem` returns `pair each act with its shift`. `problem` stays as it is.
fn rule_for(problem: &str, fast: bool) -> &'static str {
    match problem {
        "missing block" => {
            if fast {
                FAST_INVITE
            } else {
                DEEP_INVITE
            }
        }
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

/// The `verb_at` function returns the first index in `parts` whose word is in `verbs`.
/// The match is ASCII case-insensitive. No match returns `None`. `parts` and `verbs` stay as they are.
fn verb_at(parts: &[String], verbs: &[&str]) -> Option<usize> {
    parts.iter().position(|part| verbs.iter().any(|verb| part.eq_ignore_ascii_case(verb)))
}

/// The `card_of` function returns the card id of `label` in `known`.
/// The first turn whose label or card equals `label` supplies the card.
/// A match whose card is empty still returns that empty card. No match returns `None`. `known` stays as it is.
fn card_of(known: &[GraphTurn], label: &str) -> Option<String> {
    known.iter().find(|turn| turn.label == label || turn.card == label).map(|turn| turn.card.clone())
}

/// The `in_labels` function reports whether `token` is a label or a card in `window`.
/// A turn whose label or card equals `token` returns true.
/// Any other window returns false. `window` stays as it is.
fn in_labels(window: &[GraphTurn], token: &str) -> bool {
    window.iter().any(|turn| turn.label == token || turn.card == token)
}

/// The `aim_ok` function reports whether `aim` can be stored.
/// The check trims `aim`. An empty trim returns false. A bracket character returns false.
/// More words than `aim_words_max` returns false. Any other aim returns true. `aim` stays as it is.
fn aim_ok(aim: &str) -> bool {
    let text = aim.trim();
    !text.is_empty()
        && !text.contains('[')
        && !text.contains(']')
        && text.split_whitespace().count() <= aim_words_max()
}

/// The `is_glue` function reports whether `word` is a glue word.
/// The words are `and`, `a`, `the`, and `then`, matched exactly.
/// Any other word returns false. `word` stays as it is.
fn is_glue(word: &str) -> bool {
    matches!(word, "and" | "a" | "the" | "then")
}

/// The `split_line` function splits `line` into words.
/// Spaces and tabs are skipped.
/// A bracketed word runs to the closing bracket, and `collapse_gap` stores the inside without the brackets.
/// A missing closer stores the remainder trimmed and stops.
/// Any other word runs to the next space or tab. `line` stays as it is. The return is those words.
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

/// The `collapse_gap` function returns `text` with the gaps folded to single spaces.
/// Whitespace runs split the text, and the pieces are joined by one space.
/// A text with no words returns an empty string. `text` stays as it is.
fn collapse_gap(text: &str) -> String {
    text.split_whitespace().collect::<Vec<_>>().join(" ")
}

/// The `one_line` function returns `text` as one line.
/// Newlines and carriage returns become spaces. Whitespace runs then fold to single spaces.
/// A text with no words returns an empty string. `text` stays as it is.
fn one_line(text: &str) -> String {
    text.replace(['\n', '\r'], " ").split_whitespace().collect::<Vec<_>>().join(" ")
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The `a_dsl_context_is_the_window_in_flight` test checks the DSL window while an ask is in flight.
    /// A new session context is empty. `compose` of a preamble and an ask returns that text from `context`, including the porch word.
    /// `land` of a short pass keeps the preamble, the assistant block, and the turn label, and drops the porch word.
    /// `begin` clears the context. The grammar files and the pool stay closed.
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

    /// The `a_quiet_mood_leaves_the_dsl_conversation` test checks a quiet ask against a stored mood block.
    /// A cold compose of a mood ask that maps and is not a new birth keeps the mood line and the opener.
    /// `land` of a pass that echoes the mood keeps the mood line, the mapping check, the echo, and the turn label, and drops the porch word.
    /// A later quiet ask keeps one opener, the echo, the graph roster, the quiet row, and the turn label.
    /// It drops the mood line, the retire sentence, and the mapping check. It ends with the quiet ask and still starts with the preamble.
    /// Landing that quiet ask keeps the echo and drops the mood line and the mapping check.
    /// A second session that lands the same mood and then composes an ask that carries the block keeps both mood lines, the echo, and the mapping check.
    /// The opener appears three times, and the ask ends with the second mood ask.
    /// A third session that lands a new-birth mood ask and then composes the quiet ask drops the new-aim sentence and the mood line, and keeps the harbor roster.
    /// A quiet ask leaves the mood block off the hold. An ask that carries the block leaves it.
    /// The assistant reply stays. The window label stays. The graph roster stays. The grammar files and the pool stay closed.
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

    /// The `mood_ask` function returns one mood ask for `line`, `map`, and `born`.
    /// The body is a fresh intent ask, a porch window, a harbor graph, a quiet harbor, no constraint, and a harbor mood aim.
    /// It then writes the opener, `line`, the closer, and the mood-group sentence.
    /// When `born` is true the new-aim sentences are used. Otherwise the already-intent sentences are used.
    /// When `map` is true it appends the mapping-check sentences. The grammar files stay as they are. The return is that ask.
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

    /// The `a_fresh_turn_asks_and_a_pass_seats_the_intent` test checks a fresh ask, a pass, and a later turn.
    /// `brief` of one turn starts with `intent-ask: 1`, uses opening fresh, and names the house words.
    /// A cold `compose` with `deep_preamble` starts with that preamble and ends with the ask.
    /// `apply_pass` seats house as stated, roof as meat, and a supports edge to bird.
    /// `land` keeps the turn label and drops the house words.
    /// `opening_window` of a later uncarried turn keeps only that later turn.
    /// `step_ask` with opening turn omits already-read and names house as stated.
    /// A second compose still contains the deep preamble once and ends with the later ask.
    /// `turns_left` is 2, then 0, then 0 for the three calls. The grammar files and the pool stay closed.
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
        assert!(sent.starts_with(DEEP_SHAPE));
        assert!(sent.contains("This message is the deep grammar."));
        assert_eq!(sent.matches("You maintain one graph").count(), 1);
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

    /// The `fast_grammar_matches_the_java_whole_grammar` test checks the fast preamble, the deep preamble, and a grammar change.
    /// Fast is the Java whole grammar. It does not end with a newline or a carriage return, and the aim tokens are filled.
    /// The preferred count and the cap appear as 3 and 4. It names the four relations and refuses the deep-only lines.
    /// Deep stays the deep grammar. It names a person as an aim and names sits, heads, founded, parent, and partner.
    /// `grammar_for` and `boot_for` follow the flag.
    /// A fast session that lands and asks again keeps one whole-grammar line and the assistant block. The same flag keeps the hold.
    /// A change of the flag opens a new session. Switching to deep starts on the deep preamble and drops the assistant block.
    /// The pool stays closed.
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
        assert!(fast.starts_with(FAST_SHAPE));
        assert!(fast.ends_with(FAST_SHAPE));
        assert_eq!(
            fast.matches("You build one graph from one cell at a time. This message is the whole grammar.").count(),
            1
        );
        assert_eq!(fast.matches(FAST_INVITE).count(), 2);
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
        assert!(deep.starts_with(DEEP_SHAPE));
        assert!(deep.ends_with(DEEP_SHAPE));
        assert!(!deep.ends_with('\n'));
        assert_eq!(
            deep.matches("You maintain one graph from one cell at a time. This message is the deep grammar.").count(),
            1
        );
        assert_eq!(deep.matches(DEEP_INVITE).count(), 2);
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

    /// The `the_foot_counts_the_turns_still_ahead` test checks the foot counts.
    /// `turn_ids` prefers a card id, uses the label when the card is empty, drops a repeated id, and drops a blank id.
    /// A card id wins. An empty card uses the label.
    /// `shown_pending` shows the turns still after the ask. A load shows the turns still after the ask in flight.
    /// The last turn hides that row. A zero load count shows the waiting cards. A waiting card shows only when the load count is zero.
    /// `pending_count` counts an armed id that the walk does not hold, and a zero load count then shows that count.
    /// The model stays empty. The grammar files stay as they are.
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

    /// The `turn` function returns one carried [`GraphTurn`] for `label`, `words`, and `card`.
    /// Those three strings are copied onto the turn. The carried mark is set. The return is that turn.
    fn turn(label: &str, words: &str, card: &str) -> GraphTurn {
        GraphTurn {
            label: label.to_string(),
            words: words.to_string(),
            card: card.to_string(),
            carried: true,
        }
    }

    /// The `a_turn_line_still_seats_the_edge` test checks a fresh pass that cites the turn.
    /// `fault` of the shelter and lane reply returns none.
    /// `apply_pass` seats a supports edge from shelter to lane. The grammar files stay as they are.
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

    /// The `a_person_sits_an_organization` test checks deep relations.
    /// `fault_grammar` with `fast` false accepts the reply.
    /// `apply_grammar` with `fast` false seats sits from nathan rothschild to bank england and parent from mayer rothschild to nathan rothschild.
    /// The fast grammar is not applied. The grammar files stay as they are.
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

    /// The `a_fast_path_keeps_the_four_relations` test checks which relations each grammar reads.
    /// Fast reads supports, refines, contains, and pulls against.
    /// `fault` and `fault_grammar` with fast true accept the person reply. A sits line is not seated on that grammar.
    /// `apply_opened` with fast true and opening fresh seats the births and leaves the sits targets empty.
    /// Deep still reads sits and parent, and `fault_grammar` with fast false accepts the same reply.
    /// `settle_grammar` with fast true applies the reply and the text contains born.
    /// `settle_grammar` with fast false applies the reply and the text contains sits.
    /// The word parent stays in the aim when supports is the relation.
    /// That supports line seats supports from the parent to child and does not seat a parent edge from the.
    /// The grammar files stay as they are.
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

    /// The `a_relation_written_above_its_birth_still_seats` test checks a relation that is written before its births.
    /// `fault` accepts the reply. `apply_pass` seats supports from shelter to lane.
    /// The grammar files stay as they are.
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

    /// The `mention_and_constraint_kept_do_not_end_the_block` test checks that mention and constraint-kept do not end the pass.
    /// `fault` accepts a reply that holds those groups and a supports edge.
    /// `apply_pass` seats supports from shelter to lane. The grammar files stay as they are.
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

    /// The `a_relation_bullet_under_meat_still_seats` test checks a relation bullet written under meat.
    /// `fault` accepts the reply.
    /// `apply_opened` with fast true and opening fresh seats supports from shelter to lane.
    /// The grammar files stay as they are.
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

    /// The `a_passing_line_lands_beside_a_bad_line` test checks that a bad line drops and the birth beside it lands.
    /// `fault_grammar` with fast false accepts the reply.
    /// `apply_opened` with fast false and opening fresh seats kettle, leaves the five-word aim off the model, and seats supports and sits from kettle.
    /// `aim_limits_of` reads 3 and 4 from a cap of 4, clamps 9 and 20 to 8 and 8, and reads 3 and 4 from text that is not the graph block.
    /// The grammar files stay as they are.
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

    /// The `one_repair_follows_a_missing_act_and_a_second_miss_stays` test checks one repair and a second miss.
    /// `settle` of a reply with no act returns a repair that starts with the missing-act fault, omits the talk before the pass, and ends with the ask.
    /// `settle` of a second miss, with `repaired` true, returns [`Settle::Miss`].
    /// The model stays as it is. The grammar files stay as they are.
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

    /// The `a_missing_block_repair_names_the_invitation` test checks the production ask and a missing-block repair.
    /// `step_ask` stays the situation. `step_ask_sent` ends with the invitation and a newline, on Fast and on Deep.
    /// A reply with no block repairs once, and the rule line is the invitation.
    /// The model stays as it is. The grammar files stay as they are.
    // @aa-sdd L40 aetheris-plan-f-477.001.md FINESSE:f-477
    #[test]
    fn a_missing_block_repair_names_the_invitation() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let model = GraphModel::new("talk");
        let situation = step_ask(&model, &turns, &turns, "fresh");
        assert!(!situation.contains(FAST_INVITE));
        let fast_ask = step_ask_sent(&model, &turns, &turns, "fresh", true);
        let deep_ask = step_ask_sent(&model, &turns, &turns, "fresh", false);
        assert!(fast_ask.ends_with(&format!("{FAST_INVITE}\n")));
        assert!(deep_ask.ends_with(&format!("{DEEP_INVITE}\n")));
        assert!(fast_ask.starts_with(&situation));
        let deep_repair = repair("missing block", &deep_ask);
        assert!(deep_repair.starts_with("intent-repair: 1\nfault: missing block\n"));
        assert!(deep_repair.contains(&format!("rule: {DEEP_INVITE}\n")));
        assert!(deep_repair.ends_with(&deep_ask));
        assert_eq!(FAST_INVITE, DEEP_INVITE);
        assert_eq!(FAST_SHAPE, DEEP_SHAPE);
        assert!(FAST_SHAPE.starts_with(FAST_INVITE));
        assert!(FAST_SHAPE.contains("- <aim> born inferred\n"));
        let reply = "talk sits above\n";
        match settle_grammar(&model, &turns, &turns, "fresh", reply, "", &fast_ask, false, true) {
            Settle::Repair(brief) => {
                assert!(brief.starts_with("intent-repair: 1\nfault: missing block\n"));
                assert!(brief.contains(&format!("rule: {FAST_INVITE}\n")));
                assert!(brief.ends_with(&fast_ask));
                assert!(!brief.contains("talk sits above"));
            }
            _ => panic!("repair"),
        }
        match settle_grammar(&model, &turns, &turns, "fresh", reply, "", &deep_ask, false, false) {
            Settle::Repair(brief) => {
                assert!(brief.contains(&format!("rule: {DEEP_INVITE}\n")));
                assert!(brief.ends_with(&deep_ask));
            }
            _ => panic!("repair"),
        }
    }

    /// The `a_passing_thought_applies_when_the_reply_misses` test checks a thought that passes when the reply does not.
    /// `settle` of an empty act reply and a thought that births shelter returns [`Settle::Apply`] of that thought.
    /// The model stays as it is. The grammar files stay as they are.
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

    /// The `a_live_mood_names_itself_and_stays` test checks a live mood that is already an intent.
    /// `step_ask` names jazzy, the opener, the mood line, the closer, and the already-intent sentence.
    /// `fault` of a reply that retires jazzy returns `mood held`. The reply is not applied, so the seated mood stays.
    /// The grammar files stay as they are.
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

    /// The `the_next_turn_births_a_new_mood_intent` test checks a new mood aim on the next turn.
    /// House is added, the mood turn is armed, and warm and hearth are seated as a new mood.
    /// Clearing the graph leaves warm and house off it, and house is added again. Warm and hearth are still not intents.
    /// `opening_window` drops the uncarried earlier turn. `step_window` with the new mood keeps both turns.
    /// `step_ask` uses opening turn, names both turns and both mood aims, and uses the new-aim sentences. It does not name warm as stated.
    /// `fault` accepts the births. `apply_pass` seats warm, hearth, and house, and the new-mood mark clears.
    /// A later `step_ask` uses the already-intent sentence and names warm as stated. The grammar files stay as they are.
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

    /// The `a_reactivated_mood_intent_hears_the_conversation` test checks a mood aim that is already seated.
    /// The model starts with the mood off. The graph already holds house. Turning mood on seats warm.
    /// The ask the caller built is the carried window from `opening_window`, which drops the uncarried earlier turn.
    /// `step_ask` still hears that earlier turn, uses the resolve sentence, and does not use the new-aim sentence.
    /// A birth that cites that turn passes. `apply_pass` seats porch and keeps warm and house. The mood intent stays.
    /// The grammar files stay as they are.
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

    /// The `a_sealed_turn_asks_once_when_the_graph_holds_an_aim` test checks one ask for the newest turn.
    /// `seal_ask` returns [`SealAsk::Newest`]. `opening_window` is passed to `step_ask` with opening turn.
    /// The ask names turn-2, includes the earlier turn's words, omits already-read, and names house as stated.
    /// The grammar files stay as they are.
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

    /// The `an_empty_seal_walks_fresh_from_the_first_turn` test checks an empty graph and a mood-only graph.
    /// `seal_ask` of two turns returns [`SealAsk::Fresh`]. An empty turn list returns [`SealAsk::Quiet`].
    /// `step_ask` of the first turn uses opening fresh and names turn-1.
    /// A model that holds only the jazzy mood seed is mood-only and also returns [`SealAsk::Fresh`].
    /// The grammar files stay as they are.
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

    /// The `a_phrase_graph_does_not_ask` test checks a graph whose only aim is a forbidden name.
    /// `seal_ask` of conversation-map returns [`SealAsk::Quiet`]. Adding house returns [`SealAsk::Newest`].
    /// The grammar files stay as they are.
    #[test]
    fn a_phrase_graph_does_not_ask() {
        let mut model = GraphModel::new("talk");
        model.add_intent("conversation-map");
        let turns = vec![turn("turn-1", "bird", "card-1")];
        assert_eq!(seal_ask(&model, &turns), SealAsk::Quiet);
        model.add_intent("house");
        assert_eq!(seal_ask(&model, &turns), SealAsk::Newest);
    }

    /// The `a_mood_map_token_change_asks_once` test checks `mood_token_check`.
    /// The first seat is seen and does not ask. The same word in a different ASCII case does not ask.
    /// A changed word asks while the mood is live. The same change with the mood off does not ask.
    /// No model is written.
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

    /// The `a_mood_map_ask_reads_the_carried_window` test checks a mapping ask.
    /// `map_window` drops the uncarried turn and keeps turn-1.
    /// `step_ask` with opening map names the mapping check, both mood aims, and the carried words.
    /// It omits fresh, already-read, and the parked turn.
    /// `fault` accepts a supports edge. `apply_pass` keeps lane and seats supports from warm to hearth.
    /// The grammar files stay as they are.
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

    /// The `call_in` function builds one [`GraphCallIn`] with the fields a quiet seat holds.
    /// `family` is the provider word. The seat is not kept. Thinking is off. The grammar is deep.
    /// Effort is high. Send effort is on. Stream is off. Temperature is 1. The cap is 128000.
    /// The Ollama level is empty. Llama temperature and cap are absent.
    fn call_in<'a>(family: &'a str) -> GraphCallIn<'a> {
        GraphCallIn {
            family,
            kept: false,
            thinking: false,
            fast: false,
            effort: "high",
            send_effort: true,
            stream: false,
            temperature: 1.0,
            max_tokens: 128000,
            ollama_level: "",
            llama_temperature: None,
            llama_max_tokens: None,
        }
    }

    /// The `a_finished_round_seats_the_next_ask` test keeps one round and seats the next ask.
    /// A cold compose of a porch ask lands a pass. The round drops porch and keeps the reply.
    /// `seated_lines` puts the grammar first, then that round, then the next ask. `begin` clears the rounds.
    #[test]
    fn a_finished_round_seats_the_next_ask() {
        let mut session = DslSession::default();
        let ask = "intent-ask: 1\nwindow:\n- turn-1 porch\n";
        let sent = session.compose("GRAMMAR", ask);
        session.land(&sent, "intent-pass: 1\n");
        let rounds = session.rounds();
        assert_eq!(rounds.len(), 1);
        assert!(!rounds[0].0.contains("porch"));
        assert!(rounds[0].0.contains("- turn-1"));
        assert_eq!(rounds[0].1, "intent-pass: 1\n");
        let lines = seated_lines("GRAMMAR", &rounds, "intent-ask: 1\nwindow:\n- turn-2 lane\n");
        assert_eq!(lines[0].role, "system");
        assert_eq!(lines[0].text, "GRAMMAR");
        assert_eq!(lines[1].role, "user");
        assert_eq!(lines[1].text, rounds[0].0);
        assert_eq!(lines[2].role, "assistant");
        assert_eq!(lines[3].role, "user");
        assert!(lines[3].text.contains("lane"));
        session.begin();
        assert!(session.rounds().is_empty());
    }

    /// The `a_warm_map_keeps_the_hold_when_the_preamble_changes` test leaves a warm session warm.
    /// The session lands one deep ask. A later compose passes the fast preamble and does not call `use_grammar`.
    /// The sent text still holds the assistant line and does not start with the fast preamble. The grammar stays deep.
    #[test]
    fn a_warm_map_keeps_the_hold_when_the_preamble_changes() {
        let mut session = DslSession::default();
        assert!(!session.fast());
        let ask = "intent-ask: 1\nwindow:\n- turn-1 porch\n";
        let sent = session.compose(grammar_for(false), ask);
        session.land(&sent, "intent-pass: 1\n");
        let map = session.compose(grammar_for(true), "intent-ask: 1\nopening: map\n");
        assert!(!session.fast());
        assert!(map.contains("assistant\n"));
        assert!(!map.starts_with(fast_preamble()));
        session.use_grammar(true);
        assert!(session.fast());
        assert_eq!(session.context(), "");
        assert!(session.rounds().is_empty());
    }

    /// The `a_graph_call_seats_each_family` test checks the tune for each family.
    /// Pool stays one composed line, boots `dsl-deep`, and lifts a blank effort to high. Thinking on sets `think` to `true`.
    /// An unkept Grok seat sends effort high and leaves the cap off. Thinking on sets the stream.
    /// A kept Grok seat sends the stored temperature, a cap under 1 as 4000, and the stream when the stored stream flag is on.
    /// Ollama thinking on with an empty level sends the word `true`. Llama sends a stored temperature and cap, and sends neither when they are absent.
    /// Llama thinking stays off. A pool thought is kept. A Grok thought is dropped.
    #[test]
    fn a_graph_call_seats_each_family() {
        let pool = graph_call(&call_in("pool"));
        assert!(!pool.seated);
        assert_eq!(pool.pool_boot, "dsl-deep");
        assert_eq!(pool.reasoning_effort, "high");
        assert!(pool.think.is_empty());
        assert!(pool.temperature.is_none());
        assert!(pool.max_completion_tokens.is_none());
        let mut thinking = call_in("pool");
        thinking.thinking = true;
        thinking.effort = " ";
        thinking.fast = true;
        let live = graph_call(&thinking);
        assert_eq!(live.think, "true");
        assert_eq!(live.reasoning_effort, "high");
        assert_eq!(live.pool_boot, "dsl");

        let grok = graph_call(&call_in("grok"));
        assert!(grok.seated);
        assert_eq!(grok.reasoning_effort, "high");
        assert!(!grok.think_stream);
        assert!(grok.temperature.is_none());
        assert!(grok.max_completion_tokens.is_none());
        let mut ear = call_in("grok");
        ear.thinking = true;
        assert!(graph_call(&ear).think_stream);

        let mut kept = call_in("grok");
        kept.kept = true;
        kept.effort = "low";
        kept.send_effort = false;
        kept.stream = true;
        kept.temperature = 0.2;
        kept.max_tokens = 0;
        let stored = graph_call(&kept);
        assert!(stored.think_stream);
        assert!(!stored.send_reasoning_effort);
        assert_eq!(stored.reasoning_effort, "low");
        assert_eq!(stored.temperature, Some(0.2));
        assert_eq!(stored.max_completion_tokens, Some(4000));
        assert!(stored.think.is_empty());

        let mut ollama = call_in("ollama");
        ollama.thinking = true;
        assert_eq!(graph_call(&ollama).think, "true");
        ollama.ollama_level = "high";
        assert_eq!(graph_call(&ollama).think, "high");
        ollama.thinking = false;
        assert!(graph_call(&ollama).think.is_empty());

        let mut llama = call_in("llama-openapi");
        llama.thinking = true;
        let quiet = graph_call(&llama);
        assert!(quiet.seated);
        assert!(quiet.think.is_empty());
        assert!(!quiet.think_stream);
        assert!(quiet.temperature.is_none());
        assert!(quiet.max_completion_tokens.is_none());
        llama.llama_temperature = Some(0.4);
        llama.llama_max_tokens = Some(64);
        let filled = graph_call(&llama);
        assert_eq!(filled.temperature, Some(0.4));
        assert_eq!(filled.max_completion_tokens, Some(64));
        assert!(filled.think.is_empty());

        assert_eq!(applied_thought("pool", "intent-pass: 1\n"), "intent-pass: 1\n");
        assert_eq!(applied_thought("grok", "intent-pass: 1\n"), "");
        assert_eq!(applied_thought("ollama", "intent-pass: 1\n"), "");
        assert_eq!(applied_thought("llama-openapi", "intent-pass: 1\n"), "");
    }

    /// The `it_sees_harbor_binds_the_previous_meat` test binds `it` and appends a repeated verb.
    /// Harbor is born with the meat word roof. `it sees roof` binds `it` to roof and does not add `it`.
    /// Two supports lines from harbor to lane both stay. Dropping lane writes roof back and keeps its referent.
    #[test]
    fn it_sees_harbor_binds_the_previous_meat() {
        let turns = vec![turn("turn-1", "bird", "card-1")];
        let reply = "intent-pass: 1\n\
act:\n\
- harbor born stated\n\
- lane born stated\n\
shift: none\n\
meat:\n\
- roof on harbor\n\
mention:\n\
- it sees roof\n\
relation:\n\
- harbor supports lane\n\
- harbor supports lane\n";
        let mut model = GraphModel::new("talk");
        assert!(fault(&model, &turns, &turns, "fresh", reply).is_none());
        apply_pass(&mut model, reply, &turns, &turns);
        assert_eq!(model.binding("it"), Some("roof"));
        assert!(!model.meat_words("harbor").iter().any(|word| word == "it"));
        assert!(model.meat_words("harbor").iter().any(|word| word == "roof"));
        assert_eq!(
            model.targets("harbor", "supports"),
            vec!["lane".to_string(), "lane".to_string()]
        );
        let referent = model
            .intent("harbor")
            .unwrap()
            .words
            .iter()
            .find(|meat| meat.word == "roof")
            .unwrap()
            .referent
            .clone();
        let drop = "intent-pass: 1\n\
act:\n\
- none\n\
shift:\n\
- lane dropped word on harbor\n";
        apply_pass(&mut model, drop, &turns, &turns);
        assert_eq!(model.meat_words("harbor"), vec!["roof".to_string()]);
        assert_eq!(
            model
                .intent("harbor")
                .unwrap()
                .words
                .iter()
                .find(|meat| meat.word == "roof")
                .unwrap()
                .referent,
            referent
        );
    }
}
/*****************************************************************************************
 * End of Class: walk.rs 122026
 ****************************************************************************************/

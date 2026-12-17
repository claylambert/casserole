# Module graph::walk

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/walk.rs`

One graph load. The brief is the Java intent ask. A cold load sends the deep grammar ahead of that ask. A passing reply fills the model.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`DslSession`](walk/struct.DslSession.md) | One DSL session. A cold ask sends the preamble once. A warm ask continues the hold. |
| struct | [`ReadLine`](walk/struct.ReadLine.md) |  |
| struct | [`GraphTurn`](walk/struct.GraphTurn.md) | The words of one conversation turn, oldest first. |
| enum | [`SealAsk`](walk/enum.SealAsk.md) | The walk one sealed canvas chooses. |
| struct | [`MoodToken`](walk/struct.MoodToken.md) | The first seat records the words and does not ask. A later change asks only while the mood is live. |
| enum | [`Settle`](walk/enum.Settle.md) | What one reply does to the step. A repair is the next ask. A miss leaves the model. |
| struct | [`Pass`](walk/struct.Pass.md) |  |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`ACTS`](#constant-acts) |  |
| const | [`SHIFTS`](#constant-shifts) |  |
| const | [`MOOD_OPENER`](#constant-mood_opener) |  |
| const | [`MOOD_CLOSER`](#constant-mood_closer) |  |
| const | [`MOOD_GROUP`](#constant-mood_group) |  |
| const | [`MAP_CHECK`](#constant-map_check) |  |
| const | [`DEEP_PREAMBLE`](#constant-deep_preamble) | Java `GraphGrokDoor.deepPreamble`. One trailing newline is already gone. |
| const | [`FAST_PREAMBLE`](#constant-fast_preamble) | Java `GraphGrokDoor.preamble`. One trailing newline is already gone. |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`deep_preamble`](#function-deep_preamble) | The deep grammar. Fast sends [`fast_preamble`]. |
| fn | [`fast_preamble`](#function-fast_preamble) | The fast grammar. The whole grammar. Deep sends [`deep_preamble`]. |
| fn | [`grammar_for`](#function-grammar_for) | The preamble for the walk flag. True is the fast preamble. False is the deep preamble. |
| fn | [`render_grammar`](#function-render_grammar) | The preferred count is `casserole.graph.aim-words`. The cap is `casserole.graph.aim-words-max`. |
| fn | [`aim_limits_of`](#function-aim_limits_of) | A missing preferred count reads 3. A missing cap reads 4. A cap below 1 reads 1. A cap above 8 reads 8. |
| fn | [`aim_limits`](#function-aim_limits) |  |
| fn | [`aim_words_max`](#function-aim_words_max) |  |
| fn | [`boot_for`](#function-boot_for) | The pool boot for the walk flag. True keeps `dsl`. False keeps `dsl-deep`. |
| fn | [`read_line`](#function-read_line) |  |
| fn | [`ask_carries_mood`](#function-ask_carries_mood) | A line that is exactly `mood:` is the block this walk writes while the mood is live. |
| fn | [`mood_block_end`](#function-mood_block_end) | The index just after the mood block. The shape is the block `step_ask` writes. |
| fn | [`push_line`](#function-push_line) |  |
| fn | [`drop_quiet_mood`](#function-drop_quiet_mood) | A quiet ask drops the mood block and a stored mapping check. |
| fn | [`held_ask`](#function-held_ask) | A later round keeps the turn label and drops the words after it. |
| fn | [`seal_ask`](#function-seal_ask) | Choose the seal. The caller still gates Enable Graph, the vault user, and a walk already in flight. |
| fn | [`opening_window`](#function-opening_window) | The window for an opening of `turn`. Carried earlier turns, then the sealed turn. |
| fn | [`step_window`](#function-step_window) | The window for one ask. A new mood intent hears every turn through this one. |
| fn | [`turns_through`](#function-turns_through) | Every turn from the start through `newest`, including a turn that is not carried. |
| fn | [`bare_aim`](#function-bare_aim) | A mood aim that is still a bare intent. |
| fn | [`mood_open`](#function-mood_open) | An unborn aim is open. A bare mood intent on a graph that already holds another aim is open. |
| fn | [`seated_bare_mood`](#function-seated_bare_mood) | Bare mood intents already on the graph. An unborn aim stays off this list. |
| fn | [`mood_span`](#function-mood_span) | The turns this ask hears. A reactivated mood aim hears every turn through the one being asked. |
| fn | [`turns_left`](#function-turns_left) | Turns still sitting after the ask at `index`. The last ask hears zero. |
| fn | [`turn_ids`](#function-turn_ids) | One id for each turn. A card id wins. An empty card uses the label. |
| fn | [`pending_count`](#function-pending_count) | Armed turns that are not in the live walk. |
| fn | [`shown_pending`](#function-shown_pending) | The foot count. A positive load count wins. A zero load count shows the waiting cards. |
| fn | [`brief`](#function-brief) | The ask Java sends for one window. An empty list is an empty string. |
| fn | [`step_ask`](#function-step_ask) | One step of a load. The first window uses `fresh`. A later window uses `turn`. |
| fn | [`mood_token_check`](#function-mood_token_check) | A quiet switch does not ask. The same words do not ask. |
| fn | [`map_window`](#function-map_window) | The turns that still sit in the context window. A turn that is not carried stays out. |
| fn | [`bracket`](#function-bracket) |  |
| fn | [`settle`](#function-settle) | The reply, or the thought, or one repair. A second miss leaves the step. |
| fn | [`settle_grammar`](#function-settle_grammar) | The reply, or the thought, or one repair, on the grammar the walk sent. |
| fn | [`repair`](#function-repair) | The one repair. The original ask follows the rule. The first reply's talk stays out. |
| fn | [`fault`](#function-fault) | A null return is a passing block. The fast grammar is the grammar this function reads. |
| fn | [`fault_grammar`](#function-fault_grammar) | A null return is a passing block on the grammar the walk sent. |
| fn | [`apply_pass`](#function-apply_pass) | A parsed block writes the model. Births run before relations. A missing block writes nothing. |
| fn | [`apply_grammar`](#function-apply_grammar) | A parsed block writes the model on the grammar the walk sent. |
| fn | [`apply_opened`](#function-apply_opened) | A parsed block writes the passing lines. Opening fresh keeps a birth. |
| fn | [`read`](#function-read) |  |
| fn | [`known_key`](#function-known_key) |  |
| fn | [`take_bullet`](#function-take_bullet) |  |
| fn | [`group_word`](#function-group_word) |  |
| fn | [`strip_first`](#function-strip_first) |  |
| fn | [`proof_and_turn`](#function-proof_and_turn) |  |
| fn | [`turn_label`](#function-turn_label) |  |
| fn | [`has_write`](#function-has_write) |  |
| fn | [`legal_write`](#function-legal_write) | A line whose aim is not a forbidden name. A block of only forbidden names is not a write. |
| fn | [`pinned_drop`](#function-pinned_drop) |  |
| fn | [`prepare`](#function-prepare) |  |
| fn | [`held_back`](#function-held_back) |  |
| fn | [`take_list`](#function-take_list) |  |
| fn | [`one_word_relation`](#function-one_word_relation) |  |
| fn | [`relation`](#function-relation) |  |
| fn | [`fault_ready`](#function-fault_ready) |  |
| fn | [`apply_parsed`](#function-apply_parsed) |  |
| fn | [`already_held`](#function-already_held) |  |
| fn | [`mood_held`](#function-mood_held) |  |
| fn | [`pairs`](#function-pairs) |  |
| fn | [`cites`](#function-cites) |  |
| fn | [`cites_window`](#function-cites_window) |  |
| fn | [`echo`](#function-echo) |  |
| fn | [`kept`](#function-kept) |  |
| fn | [`has_act`](#function-has_act) |  |
| fn | [`has_intent_shift`](#function-has_intent_shift) |  |
| fn | [`has_shift`](#function-has_shift) |  |
| fn | [`forbidden_aim`](#function-forbidden_aim) |  |
| fn | [`phrase_graph`](#function-phrase_graph) | Every real aim is a forbidden name. Mood seeds do not count. An empty graph is not this case. |
| fn | [`forbidden`](#function-forbidden) |  |
| fn | [`flat_name`](#function-flat_name) |  |
| fn | [`rule_for`](#function-rule_for) |  |
| fn | [`verb_at`](#function-verb_at) |  |
| fn | [`card_of`](#function-card_of) |  |
| fn | [`in_labels`](#function-in_labels) |  |
| fn | [`aim_ok`](#function-aim_ok) |  |
| fn | [`is_glue`](#function-is_glue) |  |
| fn | [`split_line`](#function-split_line) |  |
| fn | [`collapse_gap`](#function-collapse_gap) |  |
| fn | [`one_line`](#function-one_line) |  |

## Constant Detail

### ACTS

<a id="constant-acts"></a>

```rust
const ACTS: &[&str] = &["born", "reinforced", "revised", "retired"];
```

### SHIFTS

<a id="constant-shifts"></a>

```rust
const SHIFTS: &[&str] = &["added", "dropped", "changed"];
```

### MOOD_OPENER

<a id="constant-mood_opener"></a>

```rust
const MOOD_OPENER: &str = "I'm opening a window with this atmosphere\u{2026} would you like to step in with me?";
```

### MOOD_CLOSER

<a id="constant-mood_closer"></a>

```rust
const MOOD_CLOSER: &str = "Shape your replies around this mood \u{2014} let it breathe through the words.";
```

### MOOD_GROUP

<a id="constant-mood_group"></a>

```rust
const MOOD_GROUP: &str = "Do not write a mood group in the reply.";
```

### MAP_CHECK

<a id="constant-map_check"></a>

```rust
const MAP_CHECK: &str = "This is an intent mapping check.";
```

### DEEP_PREAMBLE

<a id="constant-deep_preamble"></a>

```rust
const DEEP_PREAMBLE: &str = include_str!("deep_preamble.txt");
```

Java `GraphGrokDoor.deepPreamble`. One trailing newline is already gone.

### FAST_PREAMBLE

<a id="constant-fast_preamble"></a>

```rust
const FAST_PREAMBLE: &str = include_str!("fast_preamble.txt");
```

Java `GraphGrokDoor.preamble`. One trailing newline is already gone.

## Function Detail

### deep_preamble

<a id="function-deep_preamble"></a>

```rust
pub fn deep_preamble() -> &'static str
```

The deep grammar. Fast sends [`fast_preamble`](#function-fast_preamble).

### fast_preamble

<a id="function-fast_preamble"></a>

```rust
pub fn fast_preamble() -> &'static str
```

The fast grammar. The whole grammar. Deep sends [`deep_preamble`](#function-deep_preamble).

### grammar_for

<a id="function-grammar_for"></a>

```rust
pub fn grammar_for(fast: bool) -> &'static str
```

The preamble for the walk flag. True is the fast preamble. False is the deep preamble.

### render_grammar

<a id="function-render_grammar"></a>

```rust
fn render_grammar(template: &str) -> String
```

The preferred count is `casserole.graph.aim-words`. The cap is `casserole.graph.aim-words-max`.

### aim_limits_of

<a id="function-aim_limits_of"></a>

```rust
pub fn aim_limits_of(text: &str) -> (i32, i32)
```

A missing preferred count reads 3. A missing cap reads 4. A cap below 1 reads 1. A cap above 8 reads 8.

### aim_limits

<a id="function-aim_limits"></a>

```rust
fn aim_limits() -> (i32, i32)
```

### aim_words_max

<a id="function-aim_words_max"></a>

```rust
fn aim_words_max() -> usize
```

### boot_for

<a id="function-boot_for"></a>

```rust
pub fn boot_for(fast: bool) -> &'static str
```

The pool boot for the walk flag. True keeps `dsl`. False keeps `dsl-deep`.

### read_line

<a id="function-read_line"></a>

```rust
fn read_line(text: &str, at: usize) -> Option<ReadLine<'_>>
```

### ask_carries_mood

<a id="function-ask_carries_mood"></a>

```rust
fn ask_carries_mood(ask: &str) -> bool
```

A line that is exactly `mood:` is the block this walk writes while the mood is live.

### mood_block_end

<a id="function-mood_block_end"></a>

```rust
fn mood_block_end(text: &str, mut at: usize) -> Option<usize>
```

The index just after the mood block. The shape is the block `step_ask` writes.
A line that is not that shape returns none, and the caller keeps the line.

### push_line

<a id="function-push_line"></a>

```rust
fn push_line(out: &mut String, text: &str, at: usize, end: usize, nl: bool)
```

### drop_quiet_mood

<a id="function-drop_quiet_mood"></a>

```rust
fn drop_quiet_mood(text: &str) -> String
```

A quiet ask drops the mood block and a stored mapping check.
The assistant reply stays. A line outside that block stays.

### held_ask

<a id="function-held_ask"></a>

```rust
pub fn held_ask(ask: &str) -> String
```

A later round keeps the turn label and drops the words after it.

### seal_ask

<a id="function-seal_ask"></a>

```rust
pub fn seal_ask(model: &GraphModel, turns: &[GraphTurn]) -> SealAsk
```

Choose the seal. The caller still gates Enable Graph, the vault user, and a walk already in flight.

### opening_window

<a id="function-opening_window"></a>

```rust
pub fn opening_window(turns: &[GraphTurn], newest: usize) -> Vec<GraphTurn>
```

The window for an opening of `turn`. Carried earlier turns, then the sealed turn.

### step_window

<a id="function-step_window"></a>

```rust
pub fn step_window(mood_new: bool, turns: &[GraphTurn], at: usize) -> Vec<GraphTurn>
```

The window for one ask. A new mood intent hears every turn through this one.
A carried mark does not drop an earlier turn in that case.
Opening fresh with no new mood hears only the turn at index zero.

### turns_through

<a id="function-turns_through"></a>

```rust
pub fn turns_through(turns: &[GraphTurn], newest: usize) -> Vec<GraphTurn>
```

Every turn from the start through `newest`, including a turn that is not carried.

### bare_aim

<a id="function-bare_aim"></a>

```rust
fn bare_aim(model: &GraphModel, id: &str) -> bool
```

A mood aim that is still a bare intent.
Meat, an edge, evidence, a carry, or a referent means the ask has already related it.

### mood_open

<a id="function-mood_open"></a>

```rust
pub fn mood_open(model: &GraphModel) -> bool
```

An unborn aim is open. A bare mood intent on a graph that already holds another aim is open.
A quiet switch is closed. A mood aim that already carries meat, an edge, evidence, a carry, or a referent is closed.

### seated_bare_mood

<a id="function-seated_bare_mood"></a>

```rust
pub fn seated_bare_mood(model: &GraphModel) -> Vec<String>
```

Bare mood intents already on the graph. An unborn aim stays off this list.
A quiet switch returns an empty list.

### mood_span

<a id="function-mood_span"></a>

```rust
fn mood_span(model: &GraphModel, all: &[GraphTurn], window: &[GraphTurn], opening: &str) -> Vec<GraphTurn>
```

The turns this ask hears. A reactivated mood aim hears every turn through the one being asked.
A mapping check keeps the window the caller built.

### turns_left

<a id="function-turns_left"></a>

```rust
pub fn turns_left(count: usize, index: usize) -> i32
```

Turns still sitting after the ask at `index`. The last ask hears zero.

### turn_ids

<a id="function-turn_ids"></a>

```rust
pub fn turn_ids(turns: &[GraphTurn]) -> Vec<String>
```

One id for each turn. A card id wins. An empty card uses the label.
A blank id is left out. A repeated id is left out.

### pending_count

<a id="function-pending_count"></a>

```rust
pub fn pending_count(armed: &[String], walking: &[String]) -> i32
```

Armed turns that are not in the live walk.

### shown_pending

<a id="function-shown_pending"></a>

```rust
pub fn shown_pending(load_left: i32, waiting: i32) -> i32
```

The foot count. A positive load count wins. A zero load count shows the waiting cards.

### brief

<a id="function-brief"></a>

```rust
pub fn brief(turns: &[GraphTurn]) -> String
```

The ask Java sends for one window. An empty list is an empty string.

### step_ask

<a id="function-step_ask"></a>

```rust
pub fn step_ask(model: &GraphModel, all: &[GraphTurn], window: &[GraphTurn], opening: &str) -> String
```

One step of a load. The first window uses `fresh`. A later window uses `turn`.
Opening `turn` omits already-read. An empty already-read group is omitted.
The graph list is the aims already accepted. The second word is the stored mark.

### mood_token_check

<a id="function-mood_token_check"></a>

```rust
pub fn mood_token_check(seen: bool, prior: &[String], next: &[String], live: bool) -> MoodToken
```

A quiet switch does not ask. The same words do not ask.

### map_window

<a id="function-map_window"></a>

```rust
pub fn map_window(turns: &[GraphTurn]) -> Vec<GraphTurn>
```

The turns that still sit in the context window. A turn that is not carried stays out.

### bracket

<a id="function-bracket"></a>

```rust
fn bracket(name: &str) -> String
```

### settle

<a id="function-settle"></a>

```rust
pub fn settle(
    model: &GraphModel,
    known: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    reply: &str,
    thought: &str,
    ask: &str,
    repaired: bool,
) -> Settle
```

The reply, or the thought, or one repair. A second miss leaves the step.
The wire reply is landed by the caller either way. This function does not land it.
The fast grammar is the grammar this function reads.

### settle_grammar

<a id="function-settle_grammar"></a>

```rust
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
) -> Settle
```

The reply, or the thought, or one repair, on the grammar the walk sent.
Fast reads supports, refines, contains, and pulls against.
Deep also reads sits, heads, founded, parent, and partner.

### repair

<a id="function-repair"></a>

```rust
pub fn repair(problem: &str, ask: &str) -> String
```

The one repair. The original ask follows the rule. The first reply's talk stays out.

### fault

<a id="function-fault"></a>

```rust
pub fn fault(
    model: &GraphModel,
    known: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    reply: &str,
) -> Option<&'static str>
```

A null return is a passing block. The fast grammar is the grammar this function reads.

### fault_grammar

<a id="function-fault_grammar"></a>

```rust
pub fn fault_grammar(
    model: &GraphModel,
    known: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    reply: &str,
    fast: bool,
) -> Option<&'static str>
```

A null return is a passing block on the grammar the walk sent.
Fast reads supports, refines, contains, and pulls against.
Deep also reads sits, heads, founded, parent, and partner.

### apply_pass

<a id="function-apply_pass"></a>

```rust
pub fn apply_pass(model: &mut GraphModel, reply: &str, known: &[GraphTurn], window: &[GraphTurn])
```

A parsed block writes the model. Births run before relations. A missing block writes nothing.
The caller runs [`fault`](#function-fault) first. This function still applies a block that would have faulted.
The fast grammar is the grammar this function reads.

### apply_grammar

<a id="function-apply_grammar"></a>

```rust
pub fn apply_grammar(
    model: &mut GraphModel,
    reply: &str,
    known: &[GraphTurn],
    window: &[GraphTurn],
    fast: bool,
)
```

A parsed block writes the model on the grammar the walk sent.
Fast reads supports, refines, contains, and pulls against.
Deep also reads sits, heads, founded, parent, and partner.

### apply_opened

<a id="function-apply_opened"></a>

```rust
pub fn apply_opened(
    model: &mut GraphModel,
    reply: &str,
    known: &[GraphTurn],
    window: &[GraphTurn],
    fast: bool,
    opening: &str,
)
```

A parsed block writes the passing lines. Opening fresh keeps a birth.

### read

<a id="function-read"></a>

```rust
fn read(reply: &str, fast: bool) -> Option<Pass>
```

### known_key

<a id="function-known_key"></a>

```rust
fn known_key(key: &str) -> bool
```

### take_bullet

<a id="function-take_bullet"></a>

```rust
fn take_bullet(pass: &mut Pass, group: &str, line: &str, fast: bool)
```

### group_word

<a id="function-group_word"></a>

```rust
fn group_word(token: &str) -> bool
```

### strip_first

<a id="function-strip_first"></a>

```rust
fn strip_first(line: &str) -> String
```

### proof_and_turn

<a id="function-proof_and_turn"></a>

```rust
fn proof_and_turn(rest: &[String]) -> (String, Option<String>)
```

### turn_label

<a id="function-turn_label"></a>

```rust
fn turn_label(token: &str) -> bool
```

### has_write

<a id="function-has_write"></a>

```rust
fn has_write(pass: &Pass) -> bool
```

### legal_write

<a id="function-legal_write"></a>

```rust
fn legal_write(pass: &Pass) -> bool
```

A line whose aim is not a forbidden name. A block of only forbidden names is not a write.

### pinned_drop

<a id="function-pinned_drop"></a>

```rust
fn pinned_drop(model: &GraphModel, pass: &Pass) -> bool
```

### prepare

<a id="function-prepare"></a>

```rust
fn prepare(model: &GraphModel, known: &[GraphTurn], opening: &str, pass: &mut Pass)
```

### held_back

<a id="function-held_back"></a>

```rust
fn held_back(model: &GraphModel, aim: &str) -> bool
```

### take_list

<a id="function-take_list"></a>

```rust
fn take_list(pass: &mut Pass, group: &str, line: &str, fast: bool) -> bool
```

### one_word_relation

<a id="function-one_word_relation"></a>

```rust
fn one_word_relation(word: &str, fast: bool) -> bool
```

### relation

<a id="function-relation"></a>

```rust
fn relation(parts: &[String], fast: bool) -> Option<(String, String, Vec<String>)>
```

### fault_ready

<a id="function-fault_ready"></a>

```rust
fn fault_ready(
    model: &GraphModel,
    pass: &Pass,
    held: bool,
    pinned: bool,
    name_only: bool,
) -> Option<&'static str>
```

### apply_parsed

<a id="function-apply_parsed"></a>

```rust
fn apply_parsed(model: &mut GraphModel, known: &[GraphTurn], window: &[GraphTurn], pass: &Pass)
```

### already_held

<a id="function-already_held"></a>

```rust
fn already_held(model: &GraphModel, pass: &Pass, intent: &str) -> bool
```

### mood_held

<a id="function-mood_held"></a>

```rust
fn mood_held(model: &GraphModel, pass: &Pass) -> bool
```

### pairs

<a id="function-pairs"></a>

```rust
fn pairs(model: &GraphModel, pass: &Pass) -> Option<&'static str>
```

### cites

<a id="function-cites"></a>

```rust
fn cites(pass: &Pass, known: &[GraphTurn], window: &[GraphTurn]) -> Option<&'static str>
```

### cites_window

<a id="function-cites_window"></a>

```rust
fn cites_window(pass: &Pass, intent: &str, window: &[GraphTurn]) -> bool
```

### echo

<a id="function-echo"></a>

```rust
fn echo(model: &GraphModel, pass: &Pass) -> Option<&'static str>
```

### kept

<a id="function-kept"></a>

```rust
fn kept(pass: &Pass, act: &str, id: &str) -> bool
```

### has_act

<a id="function-has_act"></a>

```rust
fn has_act(pass: &Pass, intent: &str, act: &str) -> bool
```

### has_intent_shift

<a id="function-has_intent_shift"></a>

```rust
fn has_intent_shift(pass: &Pass, intent: &str, kind: &str) -> bool
```

### has_shift

<a id="function-has_shift"></a>

```rust
fn has_shift(pass: &Pass, kind: &str) -> bool
```

### forbidden_aim

<a id="function-forbidden_aim"></a>

```rust
fn forbidden_aim(pass: &Pass) -> bool
```

### phrase_graph

<a id="function-phrase_graph"></a>

```rust
fn phrase_graph(model: &GraphModel) -> bool
```

Every real aim is a forbidden name. Mood seeds do not count. An empty graph is not this case.

### forbidden

<a id="function-forbidden"></a>

```rust
fn forbidden(id: &str) -> bool
```

### flat_name

<a id="function-flat_name"></a>

```rust
fn flat_name(id: &str) -> String
```

### rule_for

<a id="function-rule_for"></a>

```rust
fn rule_for(problem: &str) -> &'static str
```

### verb_at

<a id="function-verb_at"></a>

```rust
fn verb_at(parts: &[String], verbs: &[&str]) -> Option<usize>
```

### card_of

<a id="function-card_of"></a>

```rust
fn card_of(known: &[GraphTurn], label: &str) -> Option<String>
```

### in_labels

<a id="function-in_labels"></a>

```rust
fn in_labels(window: &[GraphTurn], token: &str) -> bool
```

### aim_ok

<a id="function-aim_ok"></a>

```rust
fn aim_ok(aim: &str) -> bool
```

### is_glue

<a id="function-is_glue"></a>

```rust
fn is_glue(word: &str) -> bool
```

### split_line

<a id="function-split_line"></a>

```rust
fn split_line(line: &str) -> Vec<String>
```

### collapse_gap

<a id="function-collapse_gap"></a>

```rust
fn collapse_gap(text: &str) -> String
```

### one_line

<a id="function-one_line"></a>

```rust
fn one_line(text: &str) -> String
```

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

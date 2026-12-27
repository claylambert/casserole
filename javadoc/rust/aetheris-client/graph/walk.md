# Module graph::walk

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/walk.rs`

One graph load. The brief is the Java intent ask. A cold load sends the deep grammar ahead of that ask. A passing reply fills the model.
The walk builds that ask, holds the DSL window, and reads a reply into the model. It does not paint the canvas, open the pool, or write the grammar files.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`DslSession`](walk/struct.DslSession.md) | One DSL session. A cold ask sends the preamble once. A warm ask continues the hold. |
| struct | [`ReadLine`](walk/struct.ReadLine.md) |  |
| struct | [`SeatedLine`](walk/struct.SeatedLine.md) | One seated message. `role` is `system`, `user`, or `assistant`. `text` is that message. |
| struct | [`GraphCallIn`](walk/struct.GraphCallIn.md) | The fields one graph ask reads from the stored seat and the session. |
| struct | [`GraphCall`](walk/struct.GraphCall.md) | The tune one graph ask sends. `seated` is false only for pool, which sends one composed user line. |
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
| const | [`FAST_INVITE`](#constant-fast_invite) | The invitation on a Fast ask, a Deep ask, and a missing-block repair. |
| const | [`FAST_SHAPE`](#constant-fast_shape) | The shape a Fast preamble shows at the open and at the close. |
| const | [`DEEP_INVITE`](#constant-deep_invite) | The invitation on a Deep ask and on a Deep repair for a missing block. |
| const | [`DEEP_SHAPE`](#constant-deep_shape) | The shape a Deep preamble shows at the open and at the close. |
| const | [`DEEP_PREAMBLE`](#constant-deep_preamble) | Java `GraphGrokDoor.deepPreamble`. The invitation shape opens the grammar and closes it. One trailing newline is already gone. |
| const | [`FAST_PREAMBLE`](#constant-fast_preamble) | Java `GraphGrokDoor.preamble`. The invitation shape opens the grammar and closes it. One trailing newline is already gone. |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`deep_preamble`](#function-deep_preamble) | The `deep_preamble` function returns the deep grammar with the aim counts filled in. |
| fn | [`fast_preamble`](#function-fast_preamble) | The `fast_preamble` function returns the fast grammar with the aim counts filled in. |
| fn | [`grammar_for`](#function-grammar_for) | The `grammar_for` function returns the preamble for `fast`. |
| fn | [`render_grammar`](#function-render_grammar) | The `render_grammar` function fills the aim-count tokens in `template`. |
| fn | [`aim_limits_of`](#function-aim_limits_of) | The `aim_limits_of` function reads the aim counts from `text`. |
| fn | [`aim_limits`](#function-aim_limits) | The `aim_limits` function returns the aim counts from the application file. |
| fn | [`aim_words_max`](#function-aim_words_max) | The `aim_words_max` function returns the aim-word cap as a length. |
| fn | [`boot_for`](#function-boot_for) | The `boot_for` function returns the pool boot name for `fast`. |
| fn | [`read_line`](#function-read_line) | The `read_line` function returns one line of `text` starting at `at`. |
| fn | [`ask_carries_mood`](#function-ask_carries_mood) | The `ask_carries_mood` function reports whether `ask` holds a mood block. |
| fn | [`mood_block_end`](#function-mood_block_end) | The `mood_block_end` function returns the index just after the mood block that starts at `at`. |
| fn | [`push_line`](#function-push_line) | The `push_line` function copies one slice of `text` onto `out`. |
| fn | [`drop_quiet_mood`](#function-drop_quiet_mood) | The `drop_quiet_mood` function returns `text` without a quiet mood block or a stored mapping check. |
| fn | [`held_ask`](#function-held_ask) | The `held_ask` function returns `ask` with the window words removed. |
| fn | [`seated_lines`](#function-seated_lines) | The `seated_lines` function builds the messages one non-pool ask sends. |
| fn | [`graph_call`](#function-graph_call) | The `graph_call` function builds the tune for `input`. |
| fn | [`applied_thought`](#function-applied_thought) | The `applied_thought` function returns the thought `settle_grammar` may apply. |
| fn | [`seal_ask`](#function-seal_ask) | The `seal_ask` function chooses the seal for `model` and `turns`. |
| fn | [`opening_window`](#function-opening_window) | The `opening_window` function returns the window for an opening of `turn` at `newest`. |
| fn | [`step_window`](#function-step_window) | The `step_window` function returns the window for one ask. |
| fn | [`turns_through`](#function-turns_through) | The `turns_through` function returns every turn from the start through `newest`. |
| fn | [`bare_aim`](#function-bare_aim) | The `bare_aim` function reports whether `id` is still a bare mood intent on `model`. |
| fn | [`mood_open`](#function-mood_open) | The `mood_open` function reports whether `model` still has an open mood aim. |
| fn | [`seated_bare_mood`](#function-seated_bare_mood) | The `seated_bare_mood` function returns the bare mood intents already on `model`. |
| fn | [`mood_span`](#function-mood_span) | The `mood_span` function returns the turns this ask hears. |
| fn | [`turns_left`](#function-turns_left) | The `turns_left` function returns how many turns sit after `index` in a list of `count` turns. |
| fn | [`turn_ids`](#function-turn_ids) | The `turn_ids` function returns one id for each turn in `turns`. |
| fn | [`pending_count`](#function-pending_count) | The `pending_count` function counts armed turns that are not in the live walk. |
| fn | [`shown_pending`](#function-shown_pending) | The `shown_pending` function returns the foot count for `load_left` and `waiting`. |
| fn | [`brief`](#function-brief) | The `brief` function returns the ask Java sends for `turns`. |
| fn | [`step_ask`](#function-step_ask) | The `step_ask` function returns one step of a load for `model`, `all`, `window`, and `opening`. |
| fn | [`step_ask_sent`](#function-step_ask_sent) | The `step_ask_sent` function returns the production ask. |
| fn | [`mood_token_check`](#function-mood_token_check) | The `mood_token_check` function returns the next mood token for `seen`, `prior`, `next`, and `live`. |
| fn | [`map_window`](#function-map_window) | The `map_window` function returns the turns in `turns` that still sit in the context window. |
| fn | [`bracket`](#function-bracket) | The `bracket` function returns `name` wrapped when the name has more than one word. |
| fn | [`settle`](#function-settle) | The `settle` function returns what one reply does to the step on the fast grammar. |
| fn | [`settle_grammar`](#function-settle_grammar) | The `settle_grammar` function returns what one reply does to the step on the grammar `fast` selects. |
| fn | [`repair`](#function-repair) | The `repair` function returns the one repair for `problem` and `ask` on the deep grammar. |
| fn | [`repair_sent`](#function-repair_sent) | The `repair_sent` function returns the one repair for the grammar `fast` selects. |
| fn | [`fault`](#function-fault) | The `fault` function returns the fault in `reply` on the fast grammar. |
| fn | [`fault_grammar`](#function-fault_grammar) | The `fault_grammar` function returns the fault in `reply` on the grammar `fast` selects. |
| fn | [`apply_pass`](#function-apply_pass) | The `apply_pass` function writes a parsed `reply` onto `model` with the fast grammar. |
| fn | [`apply_grammar`](#function-apply_grammar) | The `apply_grammar` function writes a parsed `reply` onto `model` on the grammar `fast` selects. |
| fn | [`apply_opened`](#function-apply_opened) | The `apply_opened` function writes the passing lines of `reply` onto `model`. |
| fn | [`read`](#function-read) | The `read` function parses `reply` into a pass on the grammar `fast` selects. |
| fn | [`known_key`](#function-known_key) | The `known_key` function reports whether `key` is a pass label. |
| fn | [`take_bullet`](#function-take_bullet) | The `take_bullet` function stores one bullet of `line` on `pass`. |
| fn | [`group_word`](#function-group_word) | The `group_word` function reports whether `token` names a bullet group. |
| fn | [`strip_first`](#function-strip_first) | The `strip_first` function returns `line` after its first token. |
| fn | [`proof_and_turn`](#function-proof_and_turn) | The `proof_and_turn` function splits a turn label off the end of `rest`. |
| fn | [`turn_label`](#function-turn_label) | The `turn_label` function reports whether `token` is a turn id. |
| fn | [`has_write`](#function-has_write) | The `has_write` function reports whether `pass` holds a graph write. |
| fn | [`legal_write`](#function-legal_write) | The `legal_write` function reports whether `pass` holds a line whose aim is not a forbidden name. |
| fn | [`pinned_drop`](#function-pinned_drop) | The `pinned_drop` function reports whether `pass` drops a pinned intent on `model`. |
| fn | [`prepare`](#function-prepare) | The `prepare` function drops pass rows that `opening` will not apply. |
| fn | [`held_back`](#function-held_back) | The `held_back` function reports whether `aim` cannot leave `model`. |
| fn | [`take_list`](#function-take_list) | The `take_list` function stores one `line` of `group` on `pass` and returns whether the line was taken. |
| fn | [`one_word_relation`](#function-one_word_relation) | The `one_word_relation` function reports whether `word` is a one-word relation for `fast`. |
| fn | [`relation`](#function-relation) | The `relation` function parses one relation from `parts` on the grammar `fast` selects. |
| fn | [`fault_ready`](#function-fault_ready) | The `fault_ready` function returns the fault for a pass that `prepare` has already edited. |
| fn | [`apply_parsed`](#function-apply_parsed) | The `apply_parsed` function writes `pass` onto `model`. |
| fn | [`already_held`](#function-already_held) | The `already_held` function reports whether every meat word of `intent` in `pass` is already a referent on `model`. |
| fn | [`mood_held`](#function-mood_held) | The `mood_held` function reports whether `pass` retires or drops a live mood aim on `model`. |
| fn | [`pairs`](#function-pairs) | The `pairs` function returns the first act and shift mismatch in `pass` against `model`. |
| fn | [`cites`](#function-cites) | The `cites` function returns the first card fault in `pass`. |
| fn | [`cites_window`](#function-cites_window) | The `cites_window` function reports whether `intent` cites a card inside `window`. |
| fn | [`echo`](#function-echo) | The `echo` function returns the first missing user-act echo in `pass` for `model`. |
| fn | [`kept`](#function-kept) | The `kept` function reports whether `pass` echoes `act` for `id`. |
| fn | [`has_act`](#function-has_act) | The `has_act` function reports whether `pass` has `act` for `intent`. |
| fn | [`has_intent_shift`](#function-has_intent_shift) | The `has_intent_shift` function reports whether `pass` has an intent shift of `kind` for `intent`. |
| fn | [`has_shift`](#function-has_shift) | The `has_shift` function reports whether `pass` has an intent shift of `kind`. |
| fn | [`forbidden_aim`](#function-forbidden_aim) | The `forbidden_aim` function reports whether `pass` names a forbidden aim. |
| fn | [`phrase_graph`](#function-phrase_graph) | The `phrase_graph` function reports whether every real aim on `model` is a forbidden name. |
| fn | [`forbidden`](#function-forbidden) | The `forbidden` function reports whether `id` is a reserved aim name. |
| fn | [`flat_name`](#function-flat_name) | The `flat_name` function returns `id` in lowercase with separators folded to single spaces. |
| fn | [`rule_for`](#function-rule_for) | The `rule_for` function returns the repair sentence for `problem`. |
| fn | [`verb_at`](#function-verb_at) | The `verb_at` function returns the first index in `parts` whose word is in `verbs`. |
| fn | [`card_of`](#function-card_of) | The `card_of` function returns the card id of `label` in `known`. |
| fn | [`in_labels`](#function-in_labels) | The `in_labels` function reports whether `token` is a label or a card in `window`. |
| fn | [`aim_ok`](#function-aim_ok) | The `aim_ok` function reports whether `aim` can be stored. |
| fn | [`is_glue`](#function-is_glue) | The `is_glue` function reports whether `word` is a glue word. |
| fn | [`split_line`](#function-split_line) | The `split_line` function splits `line` into words. |
| fn | [`collapse_gap`](#function-collapse_gap) | The `collapse_gap` function returns `text` with the gaps folded to single spaces. |
| fn | [`one_line`](#function-one_line) | The `one_line` function returns `text` as one line. |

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

### FAST_INVITE

<a id="constant-fast_invite"></a>

```rust
pub const FAST_INVITE: &str = "The reply is one block. The first line is intent-pass: 1. act and shift are present. There is no blank line and no prose.";
```

The invitation on a Fast ask, a Deep ask, and a missing-block repair.
The line names the block. It does not name an aim.

### FAST_SHAPE

<a id="constant-fast_shape"></a>

```rust
pub const FAST_SHAPE: &str = concat!(
    "The reply is one block. The first line is intent-pass: 1. act and shift are present. There is no blank line and no prose.",
    "\nintent-pass: 1\nact:\n- <aim> born inferred\nshift: none\ncell:\n- <turn-label> <aim>",
);
```

The shape a Fast preamble shows at the open and at the close.
The six lines of the block have no blank line between them.
`<aim>` and `<turn-label>` are placeholders. They are not aims.

### DEEP_INVITE

<a id="constant-deep_invite"></a>

```rust
pub const DEEP_INVITE: &str = FAST_INVITE;
```

The invitation on a Deep ask and on a Deep repair for a missing block.
The sentence is [`FAST_INVITE`](#constant-fast_invite).

### DEEP_SHAPE

<a id="constant-deep_shape"></a>

```rust
pub const DEEP_SHAPE: &str = FAST_SHAPE;
```

The shape a Deep preamble shows at the open and at the close.
The shape is [`FAST_SHAPE`](#constant-fast_shape). The deep grammar between the two copies stays the deep grammar.

### DEEP_PREAMBLE

<a id="constant-deep_preamble"></a>

```rust
const DEEP_PREAMBLE: &str = include_str!("deep_preamble.txt");
```

Java `GraphGrokDoor.deepPreamble`. The invitation shape opens the grammar and closes it. One trailing newline is already gone.

### FAST_PREAMBLE

<a id="constant-fast_preamble"></a>

```rust
const FAST_PREAMBLE: &str = include_str!("fast_preamble.txt");
```

Java `GraphGrokDoor.preamble`. The invitation shape opens the grammar and closes it. One trailing newline is already gone.

## Function Detail

### deep_preamble

<a id="function-deep_preamble"></a>

```rust
pub fn deep_preamble() -> &'static str
```

The `deep_preamble` function returns the deep grammar with the aim counts filled in.
The first call renders the deep template through `render_grammar` and stores that string.
A later call returns the stored string. The template and the fast grammar stay as they are.
Fast sends [`fast_preamble`](#function-fast_preamble).

### fast_preamble

<a id="function-fast_preamble"></a>

```rust
pub fn fast_preamble() -> &'static str
```

The `fast_preamble` function returns the fast grammar with the aim counts filled in.
The first call renders the fast template through `render_grammar` and stores that string.
A later call returns the stored string. The template and the deep grammar stay as they are.
Deep sends [`deep_preamble`](#function-deep_preamble). The return is the whole grammar.

### grammar_for

<a id="function-grammar_for"></a>

```rust
pub fn grammar_for(fast: bool) -> &'static str
```

The `grammar_for` function returns the preamble for `fast`.
True calls [`fast_preamble`](#function-fast_preamble). False calls [`deep_preamble`](#function-deep_preamble).
The session, the model, and both templates stay as they are. The return is that preamble.

### render_grammar

<a id="function-render_grammar"></a>

```rust
fn render_grammar(template: &str) -> String
```

The `render_grammar` function fills the aim-count tokens in `template`.
It reads the preferred count and the cap from `aim_limits`.
It replaces `{{aim-words-max}}` with the cap, then `{{aim-words}}` with the preferred count.
The preferred count is `casserole.graph.aim-words`. The cap is `casserole.graph.aim-words-max`.
`template` stays as it is. The return is the filled copy.

### aim_limits_of

<a id="function-aim_limits_of"></a>

```rust
pub fn aim_limits_of(text: &str) -> (i32, i32)
```

The `aim_limits_of` function reads the aim counts from `text`.
The preferred count starts at 3 and the cap starts at 4.
An integer at `casserole.graph.aim-words` replaces the preferred count.
An integer at `casserole.graph.aim-words-max` replaces the cap.
A missing key, a value that is not an integer, or text that is not YAML leaves that start.
A cap below 1 becomes 1. A cap above 8 becomes 8.
A preferred count below 1 becomes 1. A preferred count above the cap becomes the cap.
`text` stays as it is. The return is the preferred count, then the cap.

### aim_limits

<a id="function-aim_limits"></a>

```rust
fn aim_limits() -> (i32, i32)
```

The `aim_limits` function returns the aim counts from the application file.
The first call joins the crate directory with `../../../src/main/resources/application.yaml` and reads that file.
A read that succeeds passes the text to `aim_limits_of`. A read that fails uses 3 and 4.
The pair is stored, and a later call returns the stored pair. The file stays as it is.
The return is the preferred count, then the cap.

### aim_words_max

<a id="function-aim_words_max"></a>

```rust
fn aim_words_max() -> usize
```

The `aim_words_max` function returns the aim-word cap as a length.
It takes the second number from `aim_limits` and casts that number to `usize`.
The preferred count stays as it is. The return is that cap.

### boot_for

<a id="function-boot_for"></a>

```rust
pub fn boot_for(fast: bool) -> &'static str
```

The `boot_for` function returns the pool boot name for `fast`.
True returns `dsl`. False returns `dsl-deep`.
The function does not open a pool and does not change a session.

### read_line

<a id="function-read_line"></a>

```rust
fn read_line(text: &str, at: usize) -> Option<ReadLine<'_>>
```

The `read_line` function returns one line of `text` starting at `at`.
An `at` at or past the end returns `None`.
The line runs to the next newline, or to the end when no newline remains.
A carriage return at the end of that line is left off the text.
The next index is one past the newline, or the end when the line had no newline.
`text` stays as it is. The return is that line and the next index.

### ask_carries_mood

<a id="function-ask_carries_mood"></a>

```rust
fn ask_carries_mood(ask: &str) -> bool
```

The `ask_carries_mood` function reports whether `ask` holds a mood block.
It reads lines from the start. A line whose text is exactly `mood:` returns true.
A line that is exactly `mood:` is the block this walk writes while the mood is live.
A line whose next index does not advance stops the walk. Any other line continues.
No such line returns false. `ask` stays as it is.

### mood_block_end

<a id="function-mood_block_end"></a>

```rust
fn mood_block_end(text: &str, mut at: usize) -> Option<usize>
```

The `mood_block_end` function returns the index just after the mood block that starts at `at`.
It reads lines while they start with `- `. A dash line whose next index does not advance returns `None`.
The next line must be the mood opener. A different line returns `None`.
It then skips the mood line and requires the closer. A missing line or a different closer returns `None`.
A following line that contains the mood-group sentence is skipped too.
The shape is the block `step_ask` writes.
A line that is not that shape returns `None`, and the caller keeps the line.
`text` stays as it is. The return is the index after the block.

### push_line

<a id="function-push_line"></a>

```rust
fn push_line(out: &mut String, text: &str, at: usize, end: usize, nl: bool)
```

The `push_line` function copies one slice of `text` onto `out`.
It appends `text` from `at` up to `end`. When `nl` is true it appends a newline.
`text` stays as it is. The function returns nothing.

### drop_quiet_mood

<a id="function-drop_quiet_mood"></a>

```rust
fn drop_quiet_mood(text: &str) -> String
```

The `drop_quiet_mood` function returns `text` without a quiet mood block or a stored mapping check.
A `text` that contains neither `mood:` nor the mapping-check sentence returns a copy, and the walk does not run.
Otherwise it reads each line. Inside an assistant reply it copies every line until `intent-ask: 1`, and that label ends the reply.
A line that is exactly `assistant` starts that reply and is copied.
A line that is exactly `mood:` is dropped when `mood_block_end` recognizes the block, and the walk continues after that block.
A line that starts with the mapping-check sentence is dropped. Every other line is copied.
A line whose next index does not advance stops the walk.
A walk that dropped nothing returns a fresh copy of `text`. A walk that dropped a block returns the copy it built.
The assistant reply stays. A line outside that block stays. `text` stays as it is.

### held_ask

<a id="function-held_ask"></a>

```rust
pub fn held_ask(ask: &str) -> String
```

The `held_ask` function returns `ask` with the window words removed.
An empty `ask` returns an empty string. It reads each line.
A line that is exactly `window:` starts the window and is copied whole.
A later line that starts with `- ` keeps the label and drops the words after the first space.
A dash line with no space is copied whole. Any other line ends the window and is copied whole.
A newline on the source line is copied. The last line stops the walk.
A later round keeps the turn label and drops the words after it. `ask` stays as it is.

### seated_lines

<a id="function-seated_lines"></a>

```rust
pub fn seated_lines(grammar: &str, rounds: &[(String, String)], ask: &str) -> Vec<SeatedLine>
```

The `seated_lines` function builds the messages one non-pool ask sends.
The first line is `grammar` as `system`. Each finished round is a user line and then an assistant line.
The last line is `ask` as `user`. A null grammar in Java is empty. An empty `grammar` is sent as empty.
`rounds` and `ask` stay as they are. The return is those lines.

### graph_call

<a id="function-graph_call"></a>

```rust
pub fn graph_call(input: &GraphCallIn<'_>) -> GraphCall
```

The `graph_call` function builds the tune for `input`.
Pool sends no stream, keeps send effort on, and uses `pool_level` for the effort. A blank pool effort becomes `high`.
Pool sets `think` to `true` only when `thinking` is on. The boot is `dsl` when `fast` is on and `dsl-deep` when it is off.
Pool temperature and cap stay absent. Pool is not seated.
A kept Grok seat sends the stored effort, the stored send flag, the stored temperature, and the stored cap.
A stored cap under 1 goes out as 4000. The stream is on when `thinking` is on or the stored stream flag is on.
An unkept Grok seat sends effort `high`, leaves send on, and turns the stream on only when `thinking` is on.
An unkept Grok seat leaves temperature and cap absent. Grok leaves `think` empty and sends no pool boot. Grok is seated.
Ollama leaves the Grok stream flag off and sends no Grok effort. Thinking off leaves `think` empty. Thinking on sends the stored level, or the word `true` when that level is empty. That word is the think string the shared Ollama service already reads. This client does not post its own chat.
Llama leaves the stream off, the effort empty, and `think` empty. A stored llama temperature is sent. A stored llama cap is sent. Absent fields stay absent.
Any other family uses the Grok rule. The input stays. The return is that tune.

### applied_thought

<a id="function-applied_thought"></a>

```rust
pub fn applied_thought(family: &str, thought: &str) -> String
```

The `applied_thought` function returns the thought `settle_grammar` may apply.
Pool returns `thought`. Grok, Ollama, Llama, and any other family return an empty string.
A non-empty thought can still pass when the caller passes it in. This function chooses that text.
`thought` stays as it is.

### seal_ask

<a id="function-seal_ask"></a>

```rust
pub fn seal_ask(model: &GraphModel, turns: &[GraphTurn]) -> SealAsk
```

The `seal_ask` function chooses the seal for `model` and `turns`.
An empty `turns` list returns [`SealAsk::Quiet`](walk/enum.SealAsk.md#member-quiet). A phrase graph returns [`SealAsk::Quiet`](walk/enum.SealAsk.md#member-quiet).
An empty graph, or a graph that holds only mood seeds, returns [`SealAsk::Fresh`](walk/enum.SealAsk.md#member-fresh).
A graph that already holds an aim returns [`SealAsk::Newest`](walk/enum.SealAsk.md#member-newest).
The caller still gates Enable Graph, the vault user, and a walk already in flight.
`model` and `turns` stay as they are.

### opening_window

<a id="function-opening_window"></a>

```rust
pub fn opening_window(turns: &[GraphTurn], newest: usize) -> Vec<GraphTurn>
```

The `opening_window` function returns the window for an opening of `turn` at `newest`.
It copies each earlier turn in `turns` whose carried mark is set, and it stops before `newest`.
It then copies the turn at `newest` when that index exists, whether or not that turn is carried.
Turns after `newest` stay out. An index past the end adds no sealed turn.
`turns` stays as it is. The return is that window.

### step_window

<a id="function-step_window"></a>

```rust
pub fn step_window(mood_new: bool, turns: &[GraphTurn], at: usize) -> Vec<GraphTurn>
```

The `step_window` function returns the window for one ask.
An `at` past the end of `turns` returns an empty list.
When `mood_new` is true it returns every turn from the start through `at`.
A new mood intent hears every turn through this one. A carried mark does not drop an earlier turn in that case.
When `at` is zero and the mood is not new, opening fresh hears only the turn at index zero.
Any other index returns `opening_window` of `turns` and `at`. `turns` stays as it is.

### turns_through

<a id="function-turns_through"></a>

```rust
pub fn turns_through(turns: &[GraphTurn], newest: usize) -> Vec<GraphTurn>
```

The `turns_through` function returns every turn from the start through `newest`.
The end is one past `newest`, or the length of `turns` when `newest` is past the end.
The copy includes a turn that is not carried. Turns after that end stay out. `turns` stays as it is.

### bare_aim

<a id="function-bare_aim"></a>

```rust
fn bare_aim(model: &GraphModel, id: &str) -> bool
```

The `bare_aim` function reports whether `id` is still a bare mood intent on `model`.
It returns `model.bare_aim` for `id`.
Meat, an edge, evidence, a carry, or a referent means the ask has already related it, and that aim returns false.
A missing intent returns false. `model` stays as it is.

### mood_open

<a id="function-mood_open"></a>

```rust
pub fn mood_open(model: &GraphModel) -> bool
```

The `mood_open` function reports whether `model` still has an open mood aim.
An unborn aim is open, and a model whose mood is new returns true.
A quiet switch is closed, and a model whose mood is not live returns false.
Otherwise it walks the intent ids. A bare mood aim sets the bare mark.
An aim that is not a mood aim and is not a spent mood aim sets the other mark.
A bare mood intent on a graph that already holds another aim is open.
A mood aim that already carries meat, an edge, evidence, a carry, or a referent does not set the bare mark.
The return is true only when both marks are set. `model` stays as it is.

### seated_bare_mood

<a id="function-seated_bare_mood"></a>

```rust
pub fn seated_bare_mood(model: &GraphModel) -> Vec<String>
```

The `seated_bare_mood` function returns the bare mood intents already on `model`.
A model that is neither live nor new returns an empty list. A quiet switch returns an empty list.
Otherwise it keeps each mood aim that the model already holds and that `bare_aim` accepts, in mood-aim order.
An unborn aim stays off this list. `model` stays as it is.

### mood_span

<a id="function-mood_span"></a>

```rust
fn mood_span(model: &GraphModel, all: &[GraphTurn], window: &[GraphTurn], opening: &str) -> Vec<GraphTurn>
```

The `mood_span` function returns the turns this ask hears.
A mapping check, a closed mood, an empty `all`, or an empty `window` returns a copy of `window`.
A mapping check keeps the window the caller built.
Otherwise it finds the last turn in `all` whose label and card match the last turn of `window`.
A miss on that pair tries the last turn whose label matches. A miss on both returns a copy of `window`.
A hit returns every turn through that index, or a copy of `window` when that span is empty.
A reactivated mood aim hears every turn through the one being asked.
`model`, `all`, `window`, and `opening` stay as they are.

### turns_left

<a id="function-turns_left"></a>

```rust
pub fn turns_left(count: usize, index: usize) -> i32
```

The `turns_left` function returns how many turns sit after `index` in a list of `count` turns.
An `index` at or past `count` returns zero. The last ask hears zero.
Any earlier index returns `count` minus `index` minus one. The arguments stay as they are.

### turn_ids

<a id="function-turn_ids"></a>

```rust
pub fn turn_ids(turns: &[GraphTurn]) -> Vec<String>
```

The `turn_ids` function returns one id for each turn in `turns`.
A card id wins. An empty card uses the label.
A blank id is left out. A repeated id is left out. The first copy stays, in walk order.
`turns` stays as it is.

### pending_count

<a id="function-pending_count"></a>

```rust
pub fn pending_count(armed: &[String], walking: &[String]) -> i32
```

The `pending_count` function counts armed turns that are not in the live walk.
It counts each id in `armed` that `walking` does not hold.
`armed` and `walking` stay as they are. The return is that count.

### shown_pending

<a id="function-shown_pending"></a>

```rust
pub fn shown_pending(load_left: i32, waiting: i32) -> i32
```

The `shown_pending` function returns the foot count for `load_left` and `waiting`.
A `load_left` above zero returns `load_left`. A positive load count wins.
A zero or negative `load_left` returns `waiting`. A zero load count shows the waiting cards.
The arguments stay as they are.

### brief

<a id="function-brief"></a>

```rust
pub fn brief(turns: &[GraphTurn]) -> String
```

The `brief` function returns the ask Java sends for `turns`.
An empty list returns an empty string. One turn uses opening `fresh`.
More than one turn uses opening `import` and adds `step: 1 of 1`.
The body is `intent-ask: 1`, that opening, the last turn's label, and a window line for every turn.
Each window line is the label and `one_line` of the words.
The body then names already-read, graph, quiet, and constraint as `none`.
It does not read a model and it does not write a mood block. `turns` stays as it is.

### step_ask

<a id="function-step_ask"></a>

```rust
pub fn step_ask(model: &GraphModel, all: &[GraphTurn], window: &[GraphTurn], opening: &str) -> String
```

The `step_ask` function returns one step of a load for `model`, `all`, `window`, and `opening`.
An empty `window` returns an empty string. The caller passes `opening`. The first window uses `fresh`. A later window uses `turn`.
It takes the span from `mood_span`. The body starts with `intent-ask: 1` and that opening.
The turn label is the last span turn. Each window line is a span label and `one_line` of the words.
Opening `turn` omits already-read. Opening `map` omits already-read.
Any other opening lists turns in `all` that sit before the first span label and whose label is not already in the span.
An empty already-read group is omitted.
The graph list is each intent that is not quiet. The second word is `inferred` when that is the stored mark, and `stated` otherwise.
The aim is passed through `bracket`. No such aim writes `- none`.
The quiet list is each quiet intent id, unbracketed, or `- none`.
The constraint list writes `pin`, `exclude`, and `reject` for each intent that holds that mark, or `- none`.
A live mood writes `mood:`, each mood aim through `bracket`, the opener, `one_line` of the mood line, and the closer.
A new mood then says each new aim is inserted and resolved through this ask.
An open mood that is not new says to resolve each mood aim and not to retire or drop it.
Any other live mood says the aims are already intents, not to retire or drop them, and to relate another aim when the cell sits with that mood.
Each of those three lines ends with the mood-group sentence.
Opening `map` then says this is an intent mapping check, the graph stays, relations may change, and an unsure birth is omitted.
`model`, `all`, and `window` stay as they are. The return is that ask.

### step_ask_sent

<a id="function-step_ask_sent"></a>

```rust
pub fn step_ask_sent(
    model: &GraphModel,
    all: &[GraphTurn],
    window: &[GraphTurn],
    opening: &str,
    fast: bool,
) -> String
```

The `step_ask_sent` function returns the production ask.
It builds the situation with [`step_ask`](#function-step_ask), then the invitation and a newline.
Fast uses [`FAST_INVITE`](#constant-fast_invite). Deep uses [`DEEP_INVITE`](#constant-deep_invite). An empty situation stays empty.
`model`, `all`, and `window` stay as they are. The return is that ask.

### mood_token_check

<a id="function-mood_token_check"></a>

```rust
pub fn mood_token_check(seen: bool, prior: &[String], next: &[String], live: bool) -> MoodToken
```

The `mood_token_check` function returns the next mood token for `seen`, `prior`, `next`, and `live`.
A false `seen` returns a token that is seen and does not ask. The first seat records the words and does not ask.
Otherwise a length mismatch, or a pair that differs under ASCII case, is a change.
The return is seen, and it asks only when `live` is true and the words changed.
A quiet switch does not ask. The same words do not ask. `prior` and `next` stay as they are.

### map_window

<a id="function-map_window"></a>

```rust
pub fn map_window(turns: &[GraphTurn]) -> Vec<GraphTurn>
```

The `map_window` function returns the turns in `turns` that still sit in the context window.
It copies each turn whose carried mark is set, in the same order.
A turn that is not carried stays out. `turns` stays as it is.

### bracket

<a id="function-bracket"></a>

```rust
fn bracket(name: &str) -> String
```

The `bracket` function returns `name` wrapped when the name has more than one word.
More than one whitespace word returns the name inside brackets.
One word, or none, returns a copy of `name`. `name` stays as it is.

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

The `settle` function returns what one reply does to the step on the fast grammar.
It calls `settle_grammar` with `model`, `known`, `window`, `opening`, `reply`, `thought`, `ask`, `repaired`, and true.
The reply, or the thought, or one repair, is the return. A repair is the next ask. A miss leaves the model.
A second miss leaves the step. The wire reply is landed by the caller either way. This function does not land it.
The fast grammar is the grammar this function reads. The model stays as it is.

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

The `settle_grammar` function returns what one reply does to the step on the grammar `fast` selects.
A `reply` that `fault_grammar` accepts returns [`Settle::Apply`](walk/enum.Settle.md#member-apply) of that reply.
Otherwise a non-empty `thought` that `fault_grammar` accepts returns [`Settle::Apply`](walk/enum.Settle.md#member-apply) of that thought.
A `repaired` ask then returns [`Settle::Miss`](walk/enum.Settle.md#member-miss). A second miss leaves the step.
Any other reply returns [`Settle::Repair`](walk/enum.Settle.md#member-repair) of `repair` for the fault, or for `missing block` when that call returns none.
The reply, or the thought, or one repair, is the return. Fast reads supports, refines, contains, and pulls against.
Deep also reads sits, heads, founded, parent, and partner.
The model stays as it is. The wire reply is not landed here.

### repair

<a id="function-repair"></a>

```rust
pub fn repair(problem: &str, ask: &str) -> String
```

The `repair` function returns the one repair for `problem` and `ask` on the deep grammar.
It calls [`repair_sent`](#function-repair_sent) with `fast` false.
A missing block names the invitation. The original ask follows the rule.
`problem` and `ask` stay as they are.

### repair_sent

<a id="function-repair_sent"></a>

```rust
pub fn repair_sent(problem: &str, ask: &str, fast: bool) -> String
```

The `repair_sent` function returns the one repair for the grammar `fast` selects.
The text is `intent-repair: 1`, the fault, the rule from `rule_for`, and then `ask`.
A missing block names the invitation on Fast and on Deep.
The original ask follows the rule. The first reply's talk stays out.
`problem` and `ask` stay as they are.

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

The `fault` function returns the fault in `reply` on the fast grammar.
It calls `fault_grammar` with `model`, `known`, `window`, `opening`, `reply`, and true.
A `None` return is a passing block. The fast grammar is the grammar this function reads.
The model stays as it is.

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

The `fault_grammar` function returns the fault in `reply` on the grammar `fast` selects.
`read` parses `reply`. A missing block returns `missing block`.
It records a mood hold, a pinned drop, and a forbidden aim that `legal_write` does not accept.
`prepare` then edits that parsed block with `model`, `known`, and `opening`. `window` is not read.
`fault_ready` returns the fault, or `None` when the block passes.
A `None` return is a passing block on the grammar the walk sent.
Fast reads supports, refines, contains, and pulls against.
Deep also reads sits, heads, founded, parent, and partner.
The model stays as it is.

### apply_pass

<a id="function-apply_pass"></a>

```rust
pub fn apply_pass(model: &mut GraphModel, reply: &str, known: &[GraphTurn], window: &[GraphTurn])
```

The `apply_pass` function writes a parsed `reply` onto `model` with the fast grammar.
It calls `apply_grammar` with `model`, `reply`, `known`, `window`, and true.
A parsed block writes the model. Births run before relations. A missing block writes nothing.
The caller runs [`fault`](#function-fault) first. This function still applies a block that would have faulted.
The fast grammar is the grammar this function reads.
`reply`, `known`, and `window` stay as they are.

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

The `apply_grammar` function writes a parsed `reply` onto `model` on the grammar `fast` selects.
It calls `apply_opened` with `model`, `reply`, `known`, `window`, `fast`, and opening `turn`.
A parsed block writes the model. A missing block writes nothing.
Fast reads supports, refines, contains, and pulls against.
Deep also reads sits, heads, founded, parent, and partner.
`reply`, `known`, and `window` stay as they are.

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

The `apply_opened` function writes the passing lines of `reply` onto `model`.
`read` parses `reply` with `fast`. A missing block returns and leaves `model` as it is.
`prepare` then edits that block for `model`, `known`, and `opening`. Opening fresh keeps a birth.
`apply_parsed` writes the block using `known` and `window`. The function does not stop for a fault.
`reply`, `known`, and `window` stay as they are.

### read

<a id="function-read"></a>

```rust
fn read(reply: &str, fast: bool) -> Option<Pass>
```

The `read` function parses `reply` into a pass on the grammar `fast` selects.
Lines before the first `intent-pass:` line are skipped. A fence line is skipped. A blank line ends the block.
A bullet is given to `take_bullet` under the current group. A line with no colon is skipped.
An unknown key is skipped. A `color` key is skipped, and the color flag stays false.
An `intent-pass` value other than `1` returns `None`. The value `1` marks the block seen and clears the group.
A value of `none` marks an act or a shift as seen and clears the group.
Any other known key marks an act or a shift as seen and stores that key as the group.
The bad-shift flag and the bad-line flag stay false. No `intent-pass` line returns `None`.
`reply` stays as it is. The return is the pass.

### known_key

<a id="function-known_key"></a>

```rust
fn known_key(key: &str) -> bool
```

The `known_key` function reports whether `key` is a pass label.
The labels are intent-pass, turn, mention, referent, meat, relation, evidence, constraint-kept, quiet, cell, act, shift, and color.
Any other key returns false. `key` stays as it is.

### take_bullet

<a id="function-take_bullet"></a>

```rust
fn take_bullet(pass: &mut Pass, group: &str, line: &str, fast: bool)
```

The `take_bullet` function stores one bullet of `line` on `pass`.
It splits `line`. When the first word is a group word, it tries `take_list` under that word and the rest from `strip_first`.
A hit returns. It then tries `take_list` under `group` and the whole `line`. A hit returns.
When `group` is not `relation`, it tries the line once more as a relation.
`fast` is the grammar those tries read. A miss leaves `pass` as it is. The function returns nothing.

### group_word

<a id="function-group_word"></a>

```rust
fn group_word(token: &str) -> bool
```

The `group_word` function reports whether `token` names a bullet group.
The match is ASCII case-insensitive.
The names are act, shift, meat, relation, evidence, cell, referent, mention, constraint-kept, and quiet.
Any other token returns false. `token` stays as it is.

### strip_first

<a id="function-strip_first"></a>

```rust
fn strip_first(line: &str) -> String
```

The `strip_first` function returns `line` after its first token.
Leading spaces and tabs are skipped.
A bracketed token runs through its closing bracket, and a missing closer drops the rest of the line.
Any other token runs to the next space or tab. Spaces and tabs after that token are skipped.
The return is the remainder. `line` stays as it is.

### proof_and_turn

<a id="function-proof_and_turn"></a>

```rust
fn proof_and_turn(rest: &[String]) -> (String, Option<String>)
```

The `proof_and_turn` function splits a turn label off the end of `rest`.
Two or more parts whose last part is a turn label return the earlier parts joined by spaces, and that label.
Any other `rest` returns every part joined by spaces and no label. `rest` stays as it is.

### turn_label

<a id="function-turn_label"></a>

```rust
fn turn_label(token: &str) -> bool
```

The `turn_label` function reports whether `token` is a turn id.
The match is ASCII case-insensitive.
The token must start with `turn-` and the rest must be one or more ASCII digits.
Any other token returns false. `token` stays as it is.

### has_write

<a id="function-has_write"></a>

```rust
fn has_write(pass: &Pass) -> bool
```

The `has_write` function reports whether `pass` holds a graph write.
An act, a relation, a meat line, a cell, evidence, a referent, a mention, a dropped word, or a quiet aim counts.
A shift and a constraint-kept row do not count. An empty pass returns false. `pass` stays as it is.

### legal_write

<a id="function-legal_write"></a>

```rust
fn legal_write(pass: &Pass) -> bool
```

The `legal_write` function reports whether `pass` holds a line whose aim is not a forbidden name.
An act, a shift, a meat line, a cell, evidence, a mention, a dropped word, or a quiet aim counts when its aim is not forbidden.
A relation counts when the source and every target are not forbidden.
A referent counts when both names are not forbidden.
A block of only forbidden names is not a write. `pass` stays as it is.

### pinned_drop

<a id="function-pinned_drop"></a>

```rust
fn pinned_drop(model: &GraphModel, pass: &Pass) -> bool
```

The `pinned_drop` function reports whether `pass` drops a pinned intent on `model`.
A shift whose kind is `intent`, whose verb is `dropped`, and whose aim `model` has pinned returns true.
Any other pass returns false. `model` and `pass` stay as they are.

### prepare

<a id="function-prepare"></a>

```rust
fn prepare(model: &GraphModel, known: &[GraphTurn], opening: &str, pass: &mut Pass)
```

The `prepare` function drops pass rows that `opening` will not apply.
Opening `fresh` keeps only acts whose verb is `born`, drops shift verbs `dropped` and `changed`, and clears dropped words.
Other openings leave those rows.
Cell rows whose label `card_of` cannot find in `known` are dropped.
Evidence whose turn label `card_of` cannot find is dropped, and evidence with no turn stays.
A retired act whose aim `held_back` accepts is dropped.
An intent shift that drops an aim `held_back` accepts is dropped.
An intent shift whose aim is longer than 64 characters is dropped. A shift whose kind is not `intent` stays.
An added intent shift with no born act for that aim is dropped.
A changed intent shift with no revised act is dropped.
A dropped intent shift with no retired act is dropped.
A dropped intent shift whose aim is not on `model` and has no born act is dropped.
An act whose aim is longer than 64 characters is dropped.
A reinforced act whose aim is not on `model` is dropped.
A reinforced act that also has an added, dropped, or changed intent shift is dropped.
When `has_write` is true, forbidden aims are removed from acts, shifts, meats, cells, and evidence.
Relations, referents, mentions, dropped words, and quiet rows are not stripped there.
`model` and `known` stay as they are. `pass` is the block that changes.

### held_back

<a id="function-held_back"></a>

```rust
fn held_back(model: &GraphModel, aim: &str) -> bool
```

The `held_back` function reports whether `aim` cannot leave `model`.
A pinned aim returns true. A live mood aim returns true.
Any other aim returns false. `model` stays as it is.

### take_list

<a id="function-take_list"></a>

```rust
fn take_list(pass: &mut Pass, group: &str, line: &str, fast: bool) -> bool
```

The `take_list` function stores one `line` of `group` on `pass` and returns whether the line was taken.
A line that is `none`, ignoring ASCII case, returns true and stores nothing. The line is split.
An `act` line needs an act verb that is not the first word and that leaves at most one word after it.
The aim is the words before the verb. A bad aim returns false.
The mark is the lowercased word after the verb, or empty when the verb is last. The row stores the aim, the lowercased verb, and the mark.
A `shift` line that drops a word on an aim stores that pair, marks a shift seen, and returns true.
Any other shift needs a shift verb as the last word and not the first. The row is an intent shift of that aim and the lowercased verb.
A `meat` line needs `on` as the second word and a first word with no space. The row is that word and the aim after `on`.
A `cell` line needs at least two words. The row is the first word and the aim after it.
An `evidence` line with `sees` stores the aim, the proof, and a turn label when the last proof word is one.
Two words with no `sees` store the aim, the second word, and no turn. Any other evidence line returns false.
A `relation` line stores the row `relation` parses with `fast`, or returns false.
A `referent` line needs `same` with an aim on each side.
A `mention` line of three words whose middle word is `sees` stores the first and third words.
A `constraint-kept` line stores the first word in lowercase and the aim after it.
A `quiet` line stores the joined aim. An aim that `aim_ok` rejects returns false, except a mention line, which is not checked.
Any other group returns false. A false return leaves `pass` as it is. `line`, `group`, and `fast` stay as they are.

### one_word_relation

<a id="function-one_word_relation"></a>

```rust
fn one_word_relation(word: &str, fast: bool) -> bool
```

The `one_word_relation` function reports whether `word` is a one-word relation for `fast`.
The match is ASCII case-insensitive. Supports, refines, and contains return true.
Sits, heads, founded, parent, and partner return true only when `fast` is false.
Any other word returns false. `word` stays as it is.

### relation

<a id="function-relation"></a>

```rust
fn relation(parts: &[String], fast: bool) -> Option<(String, String, Vec<String>)>
```

The `relation` function parses one relation from `parts` on the grammar `fast` selects.
Fewer than three words returns `None`.
It scans from the second word through the word before the last.
The first `pulls against` pair wins, and the name is `pulls against`.
Otherwise the first one-word relation from `one_word_relation` wins, and the name is that word in lowercase.
No verb returns `None`. The source is the words before the verb. The target is the words after it.
A source or a target that `aim_ok` rejects returns `None`.
The return is the source, the name, and that one target. `parts` stays as it is.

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

The `fault_ready` function returns the fault for a pass that `prepare` has already edited.
A pass that `has_write` accepts returns `None`.
A `name_only` pass, or a pass that `forbidden_aim` accepts, returns `name`.
A `held` pass returns `mood held`. A pass that never saw an act returns `missing act`.
A pass that never saw a shift returns `missing shift`.
`echo` of `model` and `pass` may return `missing echo` or `pinned drop`.
A `pinned` pass then returns `pinned drop`. Any other pass returns `None`.
`model` and `pass` stay as they are.

### apply_parsed

<a id="function-apply_parsed"></a>

```rust
fn apply_parsed(model: &mut GraphModel, known: &[GraphTurn], window: &[GraphTurn], pass: &Pass)
```

The `apply_parsed` function writes `pass` onto `model`.
A born act is skipped when the aim is longer than 64 characters, the model already holds it, the name is forbidden, `already_held` accepts it, or the model already has that node.
Any other born act is added. A mark other than `stated` is stored as `inferred`.
A revised act on an aim the model holds stores `stated` or `inferred` when that is the mark.
A retired act on an aim the model holds marks that aim quiet.
A referent whose right name is not tethered is skipped. The referent id is the one already stored for the right name, or a new id from the intent and that name.
The right name is written, then the left name, on that intent.
A meat word that is glue, an aim longer than 64 characters, or an aim the model does not hold is skipped.
A meat word already tethered to a different aim is linked from that aim to the new one, and the word is written as a referent.
A mention is read with `take_words` on the intent that holds the meat. The phrase is the meat, a space, and the mention.
A mention of `it`, `that`, or `this` binds to the previous meat and is not stored as a stone. A missing tether is skipped.
Each relation is appended with `relate`, including a repeat. A target that is not an intent is skipped.
Evidence uses the card `card_of` finds for its turn when that card is not empty, and otherwise uses the card of the last turn in `window`.
An aim the model holds receives that evidence. Each quiet aim is marked quiet.
Each dropped word is removed by writing the remaining meat back. A word that is not on the aim still writes that same text. The referent on a word that stays is kept.
A cell whose label `card_of` cannot find in `known` is skipped. An aim the model holds carries the card that was found.
When the last window card is not empty, a born aim the model holds and that `cites_window` does not cite carries that card.
`settle_mood_new` then clears a new mood whose aims are all intents.
Shift rows and constraint-kept rows are not written. `known`, `window`, and `pass` stay as they are.

### already_held

<a id="function-already_held"></a>

```rust
fn already_held(model: &GraphModel, pass: &Pass, intent: &str) -> bool
```

The `already_held` function reports whether every meat word of `intent` in `pass` is already a referent on `model`.
Glue words are skipped. A meat word for a different aim is skipped.
No remaining meat word returns false. A remaining word with no referent returns false.
Every remaining word having a referent returns true. `model` and `pass` stay as they are.

### mood_held

<a id="function-mood_held"></a>

```rust
fn mood_held(model: &GraphModel, pass: &Pass) -> bool
```

The `mood_held` function reports whether `pass` retires or drops a live mood aim on `model`.
A model whose mood is not live returns false.
A retired act whose aim is a mood aim returns true.
An intent shift that drops a mood aim returns true.
Any other pass returns false. `model` and `pass` stay as they are.

### pairs

<a id="function-pairs"></a>

```rust
fn pairs(model: &GraphModel, pass: &Pass) -> Option<&'static str>
```

The `pairs` function returns the first act and shift mismatch in `pass` against `model`.
An act whose aim is longer than 64 characters returns `length`.
A reinforced act whose aim is not on `model` returns `reinforced`.
A reinforced act that also has an added, dropped, or changed intent shift returns `reinforced`.
An intent shift whose aim is longer than 64 characters returns `length`. A shift whose kind is not `intent` is skipped.
An added shift with no born act returns `added`. A changed shift with no revised act returns `changed`.
A dropped shift with no retired act returns `dropped`.
A dropped shift whose aim is not on `model` returns `dropped unknown`.
No mismatch returns `None`. `model` and `pass` stay as they are.

### cites

<a id="function-cites"></a>

```rust
fn cites(pass: &Pass, known: &[GraphTurn], window: &[GraphTurn]) -> Option<&'static str>
```

The `cites` function returns the first card fault in `pass`.
A cell whose label `card_of` cannot find in `known` returns `unknown card`.
Evidence whose turn label `card_of` cannot find returns `unknown card`. Evidence with no turn is not that fault.
A born act that `cites_window` does not place in `window` returns `birth card`.
No such row returns `None`. `pass`, `known`, and `window` stay as they are.

### cites_window

<a id="function-cites_window"></a>

```rust
fn cites_window(pass: &Pass, intent: &str, window: &[GraphTurn]) -> bool
```

The `cites_window` function reports whether `intent` cites a card inside `window`.
An empty `window` returns false.
A cell of `pass` whose aim is `intent` and whose label is in `window` returns true.
Evidence for `intent` with no turn returns true. Evidence for `intent` whose turn is in `window` returns true.
Any other pass returns false. `pass` and `window` stay as they are.

### echo

<a id="function-echo"></a>

```rust
fn echo(model: &GraphModel, pass: &Pass) -> Option<&'static str>
```

The `echo` function returns the first missing user-act echo in `pass` for `model`.
A pinned intent with no `pin` row in the kept list returns `missing echo`.
An excluded intent with no `exclude` row returns `missing echo`, unless the aim is a mood aim or a spent mood aim.
A rejected intent with no `reject` row returns `missing echo`.
A pinned intent with a dropped intent shift returns `pinned drop`.
No such intent returns `None`. `model` and `pass` stay as they are.

### kept

<a id="function-kept"></a>

```rust
fn kept(pass: &Pass, act: &str, id: &str) -> bool
```

The `kept` function reports whether `pass` echoes `act` for `id`.
A kept row whose act is `act` and whose aim is `id` returns true.
Any other pass returns false. `pass` stays as it is.

### has_act

<a id="function-has_act"></a>

```rust
fn has_act(pass: &Pass, intent: &str, act: &str) -> bool
```

The `has_act` function reports whether `pass` has `act` for `intent`.
An act row whose aim is `intent` and whose verb is `act` returns true.
Any other pass returns false. `pass` stays as it is.

### has_intent_shift

<a id="function-has_intent_shift"></a>

```rust
fn has_intent_shift(pass: &Pass, intent: &str, kind: &str) -> bool
```

The `has_intent_shift` function reports whether `pass` has an intent shift of `kind` for `intent`.
A shift whose kind is `intent`, whose aim is `intent`, and whose verb is `kind` returns true.
Any other pass returns false. `pass` stays as it is.

### has_shift

<a id="function-has_shift"></a>

```rust
fn has_shift(pass: &Pass, kind: &str) -> bool
```

The `has_shift` function reports whether `pass` has an intent shift of `kind`.
A shift whose kind is `intent` and whose verb is `kind` returns true. The aim is not compared.
Any other pass returns false. `pass` stays as it is.

### forbidden_aim

<a id="function-forbidden_aim"></a>

```rust
fn forbidden_aim(pass: &Pass) -> bool
```

The `forbidden_aim` function reports whether `pass` names a forbidden aim.
An act, a shift, a meat line, a cell, or evidence whose aim is forbidden returns true.
Relations, referents, mentions, dropped words, and quiet rows are not checked.
Any other pass returns false. `pass` stays as it is.

### phrase_graph

<a id="function-phrase_graph"></a>

```rust
fn phrase_graph(model: &GraphModel) -> bool
```

The `phrase_graph` function reports whether every real aim on `model` is a forbidden name.
An empty graph returns false. An empty graph is not this case.
Mood aims and spent mood aims do not count. Mood seeds do not count.
A remaining aim that is not forbidden returns false.
At least one forbidden aim that is not a mood aim returns true. `model` stays as it is.

### forbidden

<a id="function-forbidden"></a>

```rust
fn forbidden(id: &str) -> bool
```

The `forbidden` function reports whether `id` is a reserved aim name.
`flat_name` of `id` must be `conversation map`, `intent pass`, `intent ask`, or `intent repair`.
Any other name returns false. `id` stays as it is.

### flat_name

<a id="function-flat_name"></a>

```rust
fn flat_name(id: &str) -> String
```

The `flat_name` function returns `id` in lowercase with separators folded to single spaces.
A hyphen or a space becomes one space, and a separator at the start or after another separator adds no extra space.
A trailing separator adds no space. Every other character is copied in lowercase. `id` stays as it is.

### rule_for

<a id="function-rule_for"></a>

```rust
fn rule_for(problem: &str, fast: bool) -> &'static str
```

The `rule_for` function returns the repair sentence for `problem`.
`missing block` returns the invitation. Fast and Deep each name their own invitation.
`missing act` returns `name one act line or the line act none`.
`missing shift` returns `name one shift line or the line shift none`.
`color` returns `a color line is a fault`.
`dropped on fresh` returns `a fresh canvas has no dropped line`.
`changed on fresh` returns `a fresh canvas has no changed line`.
`pinned drop` returns `a pinned intent stays on the graph`.
`unknown card` returns `name a card the conversation already holds`.
`birth card` returns `a birth cites a card inside the window`.
`missing echo` returns `echo every stored user act`.
`length` returns `a name stays within 64 characters`.
`line` returns the meat-line rule: one word, the word `on`, and one aim, with the configured cap and brackets for two or more words.
`reinforced` returns that a new intent is born and added, and that reinforced names an intent the graph already holds.
`name` returns the cap rule, and that conversation-map is not an aim.
`dropped unknown` returns `a node the walk has not accepted cannot be dropped`.
`mood held` returns that a mood intent stays, that it is not retired or dropped, and that another aim is related when the cell sits with that mood.
Any other `problem` returns `pair each act with its shift`. `problem` stays as it is.

### verb_at

<a id="function-verb_at"></a>

```rust
fn verb_at(parts: &[String], verbs: &[&str]) -> Option<usize>
```

The `verb_at` function returns the first index in `parts` whose word is in `verbs`.
The match is ASCII case-insensitive. No match returns `None`. `parts` and `verbs` stay as they are.

### card_of

<a id="function-card_of"></a>

```rust
fn card_of(known: &[GraphTurn], label: &str) -> Option<String>
```

The `card_of` function returns the card id of `label` in `known`.
The first turn whose label or card equals `label` supplies the card.
A match whose card is empty still returns that empty card. No match returns `None`. `known` stays as it is.

### in_labels

<a id="function-in_labels"></a>

```rust
fn in_labels(window: &[GraphTurn], token: &str) -> bool
```

The `in_labels` function reports whether `token` is a label or a card in `window`.
A turn whose label or card equals `token` returns true.
Any other window returns false. `window` stays as it is.

### aim_ok

<a id="function-aim_ok"></a>

```rust
fn aim_ok(aim: &str) -> bool
```

The `aim_ok` function reports whether `aim` can be stored.
The check trims `aim`. An empty trim returns false. A bracket character returns false.
More words than `aim_words_max` returns false. Any other aim returns true. `aim` stays as it is.

### is_glue

<a id="function-is_glue"></a>

```rust
fn is_glue(word: &str) -> bool
```

The `is_glue` function reports whether `word` is a glue word.
The words are `and`, `a`, `the`, and `then`, matched exactly.
Any other word returns false. `word` stays as it is.

### split_line

<a id="function-split_line"></a>

```rust
fn split_line(line: &str) -> Vec<String>
```

The `split_line` function splits `line` into words.
Spaces and tabs are skipped.
A bracketed word runs to the closing bracket, and `collapse_gap` stores the inside without the brackets.
A missing closer stores the remainder trimmed and stops.
Any other word runs to the next space or tab. `line` stays as it is. The return is those words.

### collapse_gap

<a id="function-collapse_gap"></a>

```rust
fn collapse_gap(text: &str) -> String
```

The `collapse_gap` function returns `text` with the gaps folded to single spaces.
Whitespace runs split the text, and the pieces are joined by one space.
A text with no words returns an empty string. `text` stays as it is.

### one_line

<a id="function-one_line"></a>

```rust
fn one_line(text: &str) -> String
```

The `one_line` function returns `text` as one line.
Newlines and carriage returns become spaces. Whitespace runs then fold to single spaces.
A text with no words returns an empty string. `text` stays as it is.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

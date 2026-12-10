# struct GraphWalk

[Rust tree](../../index.md) · [aetheris-client](../index.md) · **chrome**

**Source** `rust/aetheris/aetheris-client/src/chrome.rs`

```rust
struct GraphWalk
```

The `App` struct is the state of the client window.
It holds the SSH client settings store, the connection fields, the focused terminal, the canvas deck, and every pane that is not in front.

`door` is the [`Door`](../door/struct.Door.md) SSH client settings store. `host`, `port`, `user`, and `password` are the texts on the connection bar. `remember` is true when that password is kept for the user. `status` is the connection line or the latest canvas word. `door_note` is an optional static note stored when the settings file cannot be read or written. `save_pending` is true when those connection fields changed and a later pass should write the store.

`slide` is the open error notice. Close drops it. A later miss replaces the body. `view` is the open reply window. `view_generation` increases by one each time that window opens, and it stops at the maximum instead of wrapping. `session` is the focused SSH session. `connect_clicked` and `disconnect_clicked` are set by those buttons and consumed on a later pass. `connect_busy` stays true until that connect posts its note. `connect_epoch` drops a note from an older click. `connect_lane` is the worker that writes the door and starts the session.

`vault_rt` is the runtime that blocks on the vault file. `vault` is the open `aetheris.db`, or `None` while the deck stays in memory. `vault_canvas` is the first canvas id on that file. `vault_hold` is the cell ids on that canvas that this deck does not show.

`grid` is the focused terminal. `at_tail` is true when its view sits on the tail. `jump_tail` asks the next paint to sit on the tail. `console_scroll_lines` is a menu page or line motion for the focused console. A positive count moves toward the tail. `console_scroll_base` is the offset that motion starts from. `None` reads the focused scroll. `anchor` and `current` are the selection ends. `grid_focus` is true when the terminal grid holds the keyboard.

`plate` is [`Plate::Ssh`](enum.Plate.md#member-ssh) or [`Plate::Aetheris`](enum.Plate.md#member-aetheris) or [`Plate::Graph`](enum.Plate.md#member-graph). `restore_aetheris` is armed when the stored tab word is `aetheris` and Connect has not landed yet. `restore_graph` is armed when the stored tab word is `graph` and Connect has not landed yet. `facts` is the seated canvas facts. `scope_text` is the gathered scope text.

`think_panes` is the one store of thinking panes. One canvas has one seat. One SSH pane has one seat. `ssh_think_key` is the focused pane's key in that store. `think_yaml` is the shared `aetheris-think.yaml`. A version other than 1 stays unread.

`vt_think_on` is true when the focused session's thinking is on. `vt_chrome` is the file seed for a new terminal pane. `vt_yaml` is `aetheris-vt100-think.yaml`. A version other than 1 stays unread.

`roux_used` is the Roux count for the focused pane. `None` means the reply has not been held. `roux_chars` is the character count. `roux_blocks` is the stored message count. `tokens_asked` is true after the `session_tokens` ask for the focused pane. `live_line` is the text typed on the focused pane and not yet submitted.

`mood` is the showing user's mood. A version other than 1 stays unread. `mood_owner` is the sanitized user whose record is `mood`. Empty means no user is seated yet. `mood_bank` holds other users already read. `ssh_mood` is the mood footer box for the canvas user now showing. `ssh_users` pairs each user with whether that user's SSH mood is armed. `ssh_mood_blocked` is true when an SSH mood file is not version 1. `expanded` is the per-cell Expanded View file. A settings store with no file does not read or write that home file. `mood_desk` is the mood glass. `mood_seq` counts mood wire ids and is not the card sequence.

`cards` is the canvas deck. `focus` is the focused card index. `scroll_seat` is the text pane that receives the wheel, or `None` for the canvas. `cell_seq` is the next card sequence. `edits` is the in-memory undo desk for canvas prompts. `prompt_focus` is the prompt that held focus on the previous canvas paint. `group_live` is the group id that is running. `group_rest` holds the remaining group frames. `run_pane` is the pane that carries the showing deck's run. `None` uses the focused pane. `pipe_live` is true while a pipe chain is running. `pipe_rest` is the card indexes still waiting. `scope_stash` holds scope waiting for the canvas. `paint_stash` holds terminal paint bytes waiting for the focused grid. `join_from` is the card index armed for Join, or `None`. `focus_prompt` asks the next paint to put the keyboard in the prompt. `seat_focus` is a one-shot that puts focus on the selected cell after Hide Collapsed or Show Collapsed. `land_newest` is a one-shot that scrolls to the newest card.

`canvas_weight` is this window's canvas share. `parked_share` is a share put aside by an arrow. `divider_span` is the last bar span. The settings write waits until that span is at least 32. `divider_armed` is when the share last moved. The settings write waits 400 ms. `inspector_soft_wrap` is the soft-wrap flag. It starts on and is not saved.

`wrap_columns` is the shell column count. A missing key is 80. `wrap_field` is the typed column text. `wrap_armed` is when that field last changed. A typed number waits 800 ms. `line_chars` is the inspector line length. A missing key is 80. `line_field` and `line_armed` are that field and its last change. `view_rows` is the open-cell row count. A missing key is 4. `view_field` and `view_armed` are that field and its last change.

`tools_open` is the tool bar. It starts closed and is not saved. `bars_open` is the group-tool row. It starts open and is not saved. `hide_collapsed` keeps folded cards off the deck. `concealed` is the cell ids Hide Collapsed took off the deck. `conceal_armed` is true after this deck has seeded that set. `hide_blocked` is true when a bad hide file stays unread. `hide_extras` is the other keys written back with the flag.

`control_open` is the connection bar. It starts open and is not saved. `link_up` is true after Connected until the session drops. `control_span` is the last frame size. The first sight is not a resize. `tool_needle` is the search field. `find_needle` is the committed find filter. An empty filter shows every card the conceal set still allows. `pin_on` is the pin filter. `pin_needle` is the pin words. `pin_bar_open` is the pin bar. A missing stored key starts it folded. `pin_enter_seen` is true after the pin field already reported this focus loss.

`new_clicked`, `clear_clicked`, `delete_clicked`, `run_clicked`, `pipe_clicked`, and `stop_clicked` are the canvas buttons waiting for a later pass. `console_focus` tracks which console holds the keys. `exit_after_paint` asks the loop to leave after this frame.

`grok` is the shared `aetheris-grok.yaml`. A version other than 1 stays unread. `token_open` is the token window. `ring_used` is the integer the token paint shows. `heat_chars`, `heat_blocks`, and `heat_body` are the last seated canvas beat. `canvas_heat_sig` is the last value that decides whether the canvas heatbar posts a new beat. `canvas_sig_set` is true after that value has been stored. `vt_used`, `vt_chars`, and `vt_blocks` are the terminal heat counts. `vt_heat_sig` is the last value that decides whether the terminal heatbar posts a new beat. `vt_sig_set` is true after that value has been stored. `vt_memory` is the cached terminal text. `vt_memory_gen` is the `grid_gen` that cache was built from. `grid_gen` increases when the grid is fed, cleared, resized, or swapped. `heat_seq` is the heat sequence. `heat_kind` is 0 for none, 1 for the canvas, and 2 for the terminal. `heat` is the newest-only heatbar queue. `token_pick` is the combo label while the token window is open. Empty selects the focused turn.

`model` is the one Model Config modal. `engine_label` is the focused pane's model word. `engine_asked` is true after this connection has been asked for that model. `list_slide_gen` is the model-list notice last copied onto the error slide. `shell_open` is true when the next shell answer should open the modal. `console_model_pane` is the pane that opened the console Model Config. `console_return` is the pane to focus after that modal closes. `osc_hold` holds the tail of a split `select-model` sequence. `canvas_pool_boot` is the canvas pool boot. `ssh_pool_boot` is the SSH pool boot. A canvas frame sends the canvas id.

`pane_id` is the focused pane. `next_pane` is the next id to assign. `panes` holds every [`ParkedPane`](struct.ParkedPane.md). `decks` holds canvas decks that are not on the glass. `canvas_user` exists only in tests and is the glass user when a test has no vault file. `tree` is the [`PaneNode`](enum.PaneNode.md) layout. `term_font` is the live font size. `last_connect` is the last connect fields for the focused pane.

`paste` is the open paste editor. `paste_in` is clipboard text waiting to open that editor. `shell_notice` is the open terminal notice. `help_open`, `about_open`, and `settings_open` are those modals. `painted_borders` is the optional cell frame. It starts off. `debug_mood` paints the invitation in the inspector when on. `tooltips_on` is the hover-tip switch. `scroll_width` is the scrollbar thickness. A missing key stays at [`SCROLL_WIDTH`](../chrome.md#constant-scroll_width). `scroll_width_set` is true after that width is chosen. `settings_blocked` is true when a bad settings file stays unread. `settings_extras` is the other keys written back with the switches. `about_app` is the About mark, loaded on the first open.

`exit_ask` is the confirm-exit box. `exit_confirmed` is true after Yes. `new_term_ask` is the split box. `reconnect_clicked`, `clear_term_clicked`, `send_file_clicked`, `close_pane_clicked`, and `import_clicked` are those commands waiting for a later pass. `export_pane` is the pane whose Roux export was asked. `export_file` is the TOON text waiting for the save dialog. `transfer_pane` is the pane whose Roux table is copied onto the canvas. `transfer_roux` is true while the canvas copy into Roux is waiting for the reply. `pane_model_clicked` asks the focused pane to open Model Config. `focus_pane_request` is a pane id to bring forward. `saved_frame` is the restored rectangle. A maximized frame does not replace it. `open_maximized` is the open flag. A missing key keeps the maximized open.

`ctx` is the egui context. `state` is the winit integration. `painter` is the wgpu painter. `window` is the open window. Each of those three stays `None` until `open_window` succeeds.
The graph walk that belongs to one login while another login is on the glass.
A reply for the showing login does not land on a parked graph.

| | |
| --- | --- |
| **Specification** | PK-1156 docs/specs/common/formal-plan.spec.md FINESSE:f-100 |
| **Specification** | PK-1155 docs/specs/common/formal-plan.spec.md FINESSE:f-101 |
| **Specification** | PK-1151 docs/specs/common/formal-plan.spec.md FINESSE:f-105 |
| **Specification** | PK-1148 docs/specs/common/formal-plan.spec.md FINESSE:f-109 |
| **Specification** | PK-1144 docs/specs/common/formal-plan.spec.md FINESSE:f-113 |
| **Specification** | PK-1141 docs/specs/common/formal-plan.spec.md FINESSE:f-116 |
| **Specification** | PK-1140 docs/specs/common/formal-plan.spec.md FINESSE:f-117 |
| **Specification** | PK-1139 docs/specs/common/formal-plan.spec.md FINESSE:f-118 |
| **Specification** | PK-1138 docs/specs/common/formal-plan.spec.md FINESSE:f-119 |
| **Specification** | PK-1134 docs/specs/common/formal-plan.spec.md FINESSE:f-125 |
| **Specification** | PK-1132 docs/specs/common/formal-plan.spec.md FINESSE:f-129 |
| **Specification** | PK-1127 docs/specs/common/formal-plan.spec.md FINESSE:f-140 |
| **Specification** | PK-1126 docs/specs/common/formal-plan.spec.md FINESSE:f-141 |
| **Specification** | PK-1124 docs/specs/common/formal-plan.spec.md FINESSE:f-143 |
| **Specification** | PK-1123 docs/specs/common/formal-plan.spec.md FINESSE:f-144 |
| **Specification** | PK-1118 docs/specs/common/formal-plan.spec.md FINESSE:f-149 |
| **Specification** | PK-1160 docs/specs/common/stages.spec.md FINESSE:f-152 |
| **Specification** | PK-1115 docs/specs/common/formal-plan.spec.md FINESSE:f-154 |
| **Specification** | PK-1159 docs/specs/common/stages.spec.md FINESSE:f-157 |
| **Specification** | PK-1106 docs/specs/common/formal-plan.spec.md FINESSE:f-173 |
| **Specification** | PK-1104 docs/specs/common/formal-plan.spec.md FINESSE:f-175 |
| **Specification** | PK-1100 docs/specs/common/formal-plan.spec.md FINESSE:f-179 |
| **Specification** | PK-1167 docs/specs/java/org/aetheris/swing/swing.spec.md FINESSE:f-211 |
| **Specification** | PK-1070 docs/specs/common/formal-plan.spec.md FINESSE:f-221 |
| **Specification** | PK-1018 docs/specs/common/formal-plan.spec.md FINESSE:f-77 |
| **Specification** | PK-1016 docs/specs/common/formal-plan.spec.md FINESSE:f-79 |
| **Specification** | PK-1015 docs/specs/common/formal-plan.spec.md FINESSE:f-80 |
| **Specification** | PK-1014 docs/specs/common/formal-plan.spec.md FINESSE:f-81 |
| **Specification** | PK-999 docs/specs/common/formal-plan.spec.md FINESSE:f-96 |
| **Specification** | PK-997 docs/specs/common/formal-plan.spec.md FINESSE:f-98 |
| **Specification** | PK-1180 docs/specs/rust/aetheris/aetheris-client/src/chrome.spec.md |

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| Option<Instant> | [`walk`](#member-walk) |  |
| Vec<crate::graph::walk::GraphTurn> | [`steps`](#member-steps) |  |
| usize | [`at`](#member-at) |  |
| String | [`sent`](#member-sent) |  |
| String | [`ask`](#member-ask) |  |
| String | [`thought`](#member-thought) |  |
| bool | [`repairing`](#member-repairing) |  |
| bool | [`turn_open`](#member-turn_open) |  |
| Option<Vec<crate::graph::walk::GraphTurn>> | [`armed`](#member-armed) |  |
| String | [`reply`](#member-reply) |  |
| i32 | [`load_left`](#member-load_left) |  |
| Vec<String> | [`armed_cards`](#member-armed_cards) |  |
| bool | [`mapping`](#member-mapping) | True while the ask in flight is the intent mapping check. |
| bool | [`map_due`](#member-map_due) | A mood token change arrived while a walk was in flight. |

## Field Detail

### walk

<a id="member-walk"></a>

```rust
walk: Option<Instant>
```

### steps

<a id="member-steps"></a>

```rust
steps: Vec<crate::graph::walk::GraphTurn>
```

### at

<a id="member-at"></a>

```rust
at: usize
```

### sent

<a id="member-sent"></a>

```rust
sent: String
```

### ask

<a id="member-ask"></a>

```rust
ask: String
```

### thought

<a id="member-thought"></a>

```rust
thought: String
```

### repairing

<a id="member-repairing"></a>

```rust
repairing: bool
```

### turn_open

<a id="member-turn_open"></a>

```rust
turn_open: bool
```

### armed

<a id="member-armed"></a>

```rust
armed: Option<Vec<crate::graph::walk::GraphTurn>>
```

### reply

<a id="member-reply"></a>

```rust
reply: String
```

### load_left

<a id="member-load_left"></a>

```rust
load_left: i32
```

### armed_cards

<a id="member-armed_cards"></a>

```rust
armed_cards: Vec<String>
```

### mapping

<a id="member-mapping"></a>

```rust
mapping: bool
```

True while the ask in flight is the intent mapping check.

### map_due

<a id="member-map_due"></a>

```rust
map_due: bool
```

A mood token change arrived while a walk was in flight.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

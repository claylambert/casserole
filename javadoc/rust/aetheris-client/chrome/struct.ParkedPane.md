# struct ParkedPane

[Rust tree](../../index.md) · [aetheris-client](../index.md) · **chrome**

**Source** `rust/aetheris/aetheris-client/src/chrome.rs`

```rust
struct ParkedPane
```

The `ParkedPane` struct is one terminal that is not the pane in front.
The focused pane keeps its grid and session on [`App`](struct.App.md). This struct keeps the same kind of state for every other pane.

`id` is the pane id. `grid` is that pane's [`Grid`](../../aetheris-term/grid/struct.Grid.md). `session` is the SSH session, or `None` when the pane is down. `link` is the [`PaneLink`](enum.PaneLink.md). `at_tail` is true when the view sits on the tail. `anchor` is the selection start. `current` is the selection end. Either end is `None` when that end is absent.

`scroll_lines` is a menu page or line motion that is still waiting. A positive count moves toward the tail. `scroll_base` is the offset that motion starts from. `None` uses the focused scroll area. `menu_jump` is true when Clear Buffer asked the next paint to sit on the tail.

`scope_stash` holds scope pieces waiting for the canvas. The bool is true once this pane offered the console thought. `paint_stash` holds paint bytes waiting for the grid. `osc_hold` holds the tail of a split model sequence. `last` is the [`ConnectSnap`](struct.ConnectSnap.md) from the last connect on this pane.

`ssh_think_key` is this session's key in the thinking-pane manager. Empty means this pane has not taken a seat. The log and the chrome stay in the manager. `vt_think_on` is true when this session's thinking is on.

`roux_used` is the Roux session count. `None` means the reply has not been held. `roux_chars` is the character count in those messages. `roux_blocks` is the stored message count. `tokens_asked` is true after the `session_tokens` ask has been sent. `live_line` is the text typed on this pane and not yet submitted.
`engine_label` is the model this pane last reported. Empty prints as ollama. A canvas cell is not this word. `engine_asked` is true after this connection has been asked for that model. A disconnect clears the ask and leaves the word.

| | |
| --- | --- |
| **Specification** | PK-1104 docs/specs/common/formal-plan.spec.md FINESSE:f-175 |
| **Specification** | PK-1103 docs/specs/common/formal-plan.spec.md FINESSE:f-176 |
| **Specification** | PK-1102 docs/specs/common/formal-plan.spec.md FINESSE:f-177 |

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| u64 | [`id`](#member-id) |  |
| Grid | [`grid`](#member-grid) |  |
| Option<Session> | [`session`](#member-session) |  |
| PaneLink | [`link`](#member-link) |  |
| bool | [`at_tail`](#member-at_tail) |  |
| Option<(usize, usize)> | [`anchor`](#member-anchor) |  |
| Option<(usize, usize)> | [`current`](#member-current) |  |
| i32 | [`scroll_lines`](#member-scroll_lines) | Menu Page or Line motion waiting for this pane. Positive moves toward the tail. |
| Option<f32> | [`scroll_base`](#member-scroll_base) | Offset that motion starts from. None uses the focused scroll area. |
| bool | [`menu_jump`](#member-menu_jump) | Clear Buffer asked the next paint to sit on the tail. |
| VecDeque<(ScopePiece, bool)> | [`scope_stash`](#member-scope_stash) | Scope waiting for the canvas. The bool is true once this pane offered the console thought. |
| VecDeque<Vec<u8>> | [`paint_stash`](#member-paint_stash) |  |
| crate::model::OscHold | [`osc_hold`](#member-osc_hold) |  |
| Option<ConnectSnap> | [`last`](#member-last) |  |
| String | [`ssh_think_key`](#member-ssh_think_key) | Key of this pane's seat. Empty until the pane receives a thought. The log stays in the manager. |
| bool | [`vt_think_on`](#member-vt_think_on) | This session's thinking is on. Another session's shell result does not clear it. |
| Option<Instant> | [`vt_spin`](#member-vt_spin) | This pane's thinking spinner. None is quiet. Another pane keeps its own clock. |
| String | [`vt_think_tag`](#member-vt_think_tag) | The name on this session's thought strip. Empty reads as ollama. Another session's result does not replace it. |
| Option<i32> | [`roux_used`](#member-roux_used) | Roux session count for this pane. None until the reply is held. |
| i32 | [`roux_chars`](#member-roux_chars) | Characters in the held Roux messages. |
| i32 | [`roux_blocks`](#member-roux_blocks) | Stored Roux messages in the held count. |
| bool | [`tokens_asked`](#member-tokens_asked) | The session_tokens ask has been sent for this pane. |
| String | [`live_line`](#member-live_line) | Characters typed on this pane and not yet submitted. |
| String | [`shell_line`](#member-shell_line) | The line this pane last submitted. An empty host reply sends it once. |
| bool | [`shell_replayed`](#member-shell_replayed) | True after that line was sent again for one empty host reply. |
| String | [`shell_window`](#member-shell_window) | Recent host bytes, kept so a split empty-reply sentence still matches. |
| String | [`engine_label`](#member-engine_label) | This pane's selected model. Empty prints as ollama. A canvas cell is not this word. |
| bool | [`engine_asked`](#member-engine_asked) | This connection has been asked for the saved model. A disconnect clears it. |
| String | [`llama_payload`](#member-llama_payload) | Last llama tokenize payload on this pane. Empty until a post lands. |
| Option<i32> | [`llama_count`](#member-llama_count) | Last painted llama tokenize count. None means no tokenize count has landed. |

## Field Detail

### id

<a id="member-id"></a>

```rust
id: u64
```

### grid

<a id="member-grid"></a>

```rust
grid: Grid
```

### session

<a id="member-session"></a>

```rust
session: Option<Session>
```

### link

<a id="member-link"></a>

```rust
link: PaneLink
```

### at_tail

<a id="member-at_tail"></a>

```rust
at_tail: bool
```

### anchor

<a id="member-anchor"></a>

```rust
anchor: Option<(usize, usize)>
```

### current

<a id="member-current"></a>

```rust
current: Option<(usize, usize)>
```

### scroll_lines

<a id="member-scroll_lines"></a>

```rust
scroll_lines: i32
```

Menu Page or Line motion waiting for this pane. Positive moves toward the tail.

### scroll_base

<a id="member-scroll_base"></a>

```rust
scroll_base: Option<f32>
```

Offset that motion starts from. None uses the focused scroll area.

### menu_jump

<a id="member-menu_jump"></a>

```rust
menu_jump: bool
```

Clear Buffer asked the next paint to sit on the tail.

### scope_stash

<a id="member-scope_stash"></a>

```rust
scope_stash: VecDeque<(ScopePiece, bool)>
```

Scope waiting for the canvas. The bool is true once this pane offered the console thought.

### paint_stash

<a id="member-paint_stash"></a>

```rust
paint_stash: VecDeque<Vec<u8>>
```

### osc_hold

<a id="member-osc_hold"></a>

```rust
osc_hold: crate::model::OscHold
```

### last

<a id="member-last"></a>

```rust
last: Option<ConnectSnap>
```

### ssh_think_key

<a id="member-ssh_think_key"></a>

```rust
ssh_think_key: String
```

Key of this pane's seat. Empty until the pane receives a thought. The log stays in the manager.

### vt_think_on

<a id="member-vt_think_on"></a>

```rust
vt_think_on: bool
```

This session's thinking is on. Another session's shell result does not clear it.

### vt_spin

<a id="member-vt_spin"></a>

```rust
vt_spin: Option<Instant>
```

This pane's thinking spinner. None is quiet. Another pane keeps its own clock.

### vt_think_tag

<a id="member-vt_think_tag"></a>

```rust
vt_think_tag: String
```

The name on this session's thought strip. Empty reads as ollama. Another session's result does not replace it.

### roux_used

<a id="member-roux_used"></a>

```rust
roux_used: Option<i32>
```

Roux session count for this pane. None until the reply is held.

| | |
| --- | --- |
| **Specification** | L40 aa-sdd-source-prose.md FINESSE:f-163 |

### roux_chars

<a id="member-roux_chars"></a>

```rust
roux_chars: i32
```

Characters in the held Roux messages.

### roux_blocks

<a id="member-roux_blocks"></a>

```rust
roux_blocks: i32
```

Stored Roux messages in the held count.

### tokens_asked

<a id="member-tokens_asked"></a>

```rust
tokens_asked: bool
```

The session_tokens ask has been sent for this pane.

### live_line

<a id="member-live_line"></a>

```rust
live_line: String
```

Characters typed on this pane and not yet submitted.

### shell_line

<a id="member-shell_line"></a>

```rust
shell_line: String
```

The line this pane last submitted. An empty host reply sends it once.

### shell_replayed

<a id="member-shell_replayed"></a>

```rust
shell_replayed: bool
```

True after that line was sent again for one empty host reply.

### shell_window

<a id="member-shell_window"></a>

```rust
shell_window: String
```

Recent host bytes, kept so a split empty-reply sentence still matches.

### engine_label

<a id="member-engine_label"></a>

```rust
engine_label: String
```

This pane's selected model. Empty prints as ollama. A canvas cell is not this word.

### engine_asked

<a id="member-engine_asked"></a>

```rust
engine_asked: bool
```

This connection has been asked for the saved model. A disconnect clears it.

### llama_payload

<a id="member-llama_payload"></a>

```rust
llama_payload: String
```

Last llama tokenize payload on this pane. Empty until a post lands.

### llama_count

<a id="member-llama_count"></a>

```rust
llama_count: Option<i32>
```

Last painted llama tokenize count. None means no tokenize count has landed.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

# Module graph::sink

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/sink.rs`

The Reichenbach view for one selected cell.
The window is that cell's model window. The walk is the slot walk.
A missing head still measures the window. The view does not post.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`Seat`](sink/struct.Seat.md) | One canvas card the view can measure. |
| struct | [`Half`](sink/struct.Half.md) |  |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`ROLE_SYSTEM`](#constant-role_system) |  |
| const | [`ROLE_USER`](#constant-role_user) |  |
| const | [`ROLE_ASSISTANT`](#constant-role_assistant) |  |
| const | [`ROLE_TOOL`](#constant-role_tool) |  |
| const | [`ROLE_TOOL_CALL`](#constant-role_tool_call) |  |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`allowed_ids`](#function-allowed_ids) | The `allowed_ids` function returns the intent ids and the meat words the window keeps. |
| fn | [`keeps`](#function-keeps) | The `keeps` function reports whether `intent` stays in the cut. |
| fn | [`kept_cards`](#function-kept_cards) | The `kept_cards` function returns the cards the slot walk kept. |
| fn | [`halves_of`](#function-halves_of) | The `halves_of` function splits each seat into a user half and a reply half. |
| fn | [`push_half`](#function-push_half) | The `push_half` function appends one half. |
| fn | [`count_tokens`](#function-count_tokens) | The `count_tokens` function estimates the tokens in `text`. |
| fn | [`select_slot`](#function-select_slot) | The `select_slot` function is the slot walk. A missing head still selects. The result is the original ordinals. |
| fn | [`push_id`](#function-push_id) | The `push_id` function appends `id` when it is new. |

## Constant Detail

### ROLE_SYSTEM

<a id="constant-role_system"></a>

```rust
const ROLE_SYSTEM: u8 = 1;
```

### ROLE_USER

<a id="constant-role_user"></a>

```rust
const ROLE_USER: u8 = 2;
```

### ROLE_ASSISTANT

<a id="constant-role_assistant"></a>

```rust
const ROLE_ASSISTANT: u8 = 3;
```

### ROLE_TOOL

<a id="constant-role_tool"></a>

```rust
const ROLE_TOOL: u8 = 4;
```

### ROLE_TOOL_CALL

<a id="constant-role_tool_call"></a>

```rust
const ROLE_TOOL_CALL: u8 = 5;
```

## Function Detail

### allowed_ids

<a id="function-allowed_ids"></a>

```rust
pub fn allowed_ids(model: &GraphModel, window: i32, seats: &[Seat]) -> Vec<String>
```

The `allowed_ids` function returns the intent ids and the meat words the window keeps.
`kept_cards` reads `window` and `seats`. Each intent id from `model` is kept or dropped by `keeps`. A kept intent is appended, then each meat word on that intent is appended. An empty id is not appended. An id already in the list is not appended again.
A window of zero or less keeps every intent and every meat word. An empty seat list keeps every intent and every meat word. A refused cut keeps every intent and every meat word. Any other cut keeps an intent that cites a kept card. An intent that cites no card stays. A kept intent adds its meat words.
It does not change `model` or `seats`. It returns those ids.

### keeps

<a id="function-keeps"></a>

```rust
fn keeps(model: &GraphModel, intent: &str, kept: Option<&HashSet<String>>) -> bool
```

The `keeps` function reports whether `intent` stays in the cut.
`kept` of `None` returns true. An intent that cites no card returns true. Any other intent returns true when one cited card is in `kept`.
It does not change `model` or `kept`. It returns that flag.

### kept_cards

<a id="function-kept_cards"></a>

```rust
fn kept_cards(window: i32, seats: &[Seat]) -> Option<HashSet<String>>
```

The `kept_cards` function returns the cards the slot walk kept.
`None` keeps every card. A `window` of zero or less returns `None`. An empty `seats` returns `None`. Seats with no user text and no reply text return `None`. Otherwise `halves_of` builds the halves, `select_slot` picks ordinals, and each non-empty card at those ordinals is inserted. `Some` is that set.
It does not change `seats`. It returns `None` or that set.

### halves_of

<a id="function-halves_of"></a>

```rust
fn halves_of(seats: &[Seat]) -> Vec<Half>
```

The `halves_of` function splits each seat into a user half and a reply half.
An empty `user` is skipped. A non-empty `user` is pushed as the user role, with `head` from the seat and `stay` true when `line_at_turn_head` of that text is present. An empty `reply` is skipped. A non-empty `reply` is pushed as the assistant role, with the seat's `head` and `stay` false. Each half then receives a sequence of its index plus one. The last user half that has no assistant half after it is marked live and its sequence becomes 0.
It does not change `seats`. It returns those halves.

### push_half

<a id="function-push_half"></a>

```rust
fn push_half(halves: &mut Vec<Half>, card: &str, text: &str, role: u8, head: bool, stay: bool)
```

The `push_half` function appends one half.
The ordinal is the current length of `halves`. The half stores `card`, `role`, `count_tokens` of `text`, `head`, and `stay`. It is not live and its sequence is 0.
It does not change `text`. It returns nothing.

### count_tokens

<a id="function-count_tokens"></a>

```rust
fn count_tokens(text: &str) -> i32
```

The `count_tokens` function estimates the tokens in `text`.
Empty `text` returns 1. Any other text returns its UTF-16 length plus 3, divided by 4. A count that does not fit in `i32` returns `i32::MAX`.
It does not change `text`. It returns that count.

### select_slot

<a id="function-select_slot"></a>

```rust
fn select_slot(window: i32, halves: &[Half]) -> Vec<usize>
```

The `select_slot` function is the slot walk. A missing head still selects. The result is the original ordinals.
A `window` of zero or less, or an empty `halves`, returns an empty list. The live half is set aside. The other halves are sorted by sequence and then by ordinal. Leading system halves are pinned. When none lead, the last system half is pinned. Each `stay` half not already pinned is pinned, and the pins are sorted by sequence and ordinal. Each `head` half not already pinned is collected. When the pin tokens plus the head tokens exceed `window`, no tail is taken. Otherwise the walk starts at the end and skips pinned or headed halves. An assistant half joins the previous half when that previous half is free, the sequences are adjacent, and the previous role is user, tool, or tool call. An atom that would charge past `window` stops the walk. A fitting atom is taken from its last half back to its first, and the charge grows by that atom. The returned ordinals are the pins, then the heads, then the tail. The live half's ordinal is appended when a live half was set aside.
It does not change `halves`. It returns those ordinals.

### push_id

<a id="function-push_id"></a>

```rust
fn push_id(ids: &mut Vec<String>, id: &str)
```

The `push_id` function appends `id` when it is new.
An empty `id` is left out. An `id` already in `ids` is left out. Any other `id` is cloned onto `ids`.
It does not change `id`. It returns nothing.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

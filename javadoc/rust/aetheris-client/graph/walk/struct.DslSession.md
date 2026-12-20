# struct DslSession

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::walk**

**Source** `rust/aetheris/aetheris-client/src/graph/walk.rs`

```rust
pub struct DslSession
```

One DSL session. A cold ask sends the preamble once. A warm ask continues the hold.
An ask in flight keeps the text that ask sent. A quiet session keeps the hold.
A quiet ask leaves a stored mood block off the hold. An ask that carries the block leaves it.

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| String | [`held`](#member-held) |  |
| String | [`pending`](#member-pending) |  |
| bool | [`warm`](#member-warm) |  |
| String | [`sent`](#member-sent) |  |
| bool | [`flying`](#member-flying) |  |
| bool | [`grammar_set`](#member-grammar_set) | Deep is the grammar until a walk selects Fast. A later ask of this session keeps that choice. |
| bool | [`fast_grammar`](#member-fast_grammar) |  |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`begin`](#method-begin) | The `begin` method clears the window this session holds. |
| fn | [`use_grammar`](#method-use_grammar) | The `use_grammar` method stores `fast` as the grammar this session uses. |
| fn | [`compose`](#method-compose) | The `compose` method builds the text for one ask and marks that ask in flight. |
| fn | [`context`](#method-context) | The `context` method returns the DSL window. |
| fn | [`land`](#method-land) | The `land` method keeps a finished ask in the hold. |

## Field Detail

### held

<a id="member-held"></a>

```rust
held: String
```

### pending

<a id="member-pending"></a>

```rust
pending: String
```

### warm

<a id="member-warm"></a>

```rust
warm: bool
```

### sent

<a id="member-sent"></a>

```rust
sent: String
```

### flying

<a id="member-flying"></a>

```rust
flying: bool
```

### grammar_set

<a id="member-grammar_set"></a>

```rust
grammar_set: bool
```

Deep is the grammar until a walk selects Fast. A later ask of this session keeps that choice.

### fast_grammar

<a id="member-fast_grammar"></a>

```rust
fast_grammar: bool
```

## Method Detail

### begin

<a id="method-begin"></a>

```rust
pub fn begin(&mut self)
```

The `begin` method clears the window this session holds.
It clears the hold, the pending ask, and the sent text.
It marks the session cold and marks no ask in flight.
The grammar choice stays. The next ask sends the preamble. The method does not send that ask.

### use_grammar

<a id="method-use_grammar"></a>

```rust
pub fn use_grammar(&mut self, fast: bool)
```

The `use_grammar` method stores `fast` as the grammar this session uses.
When a grammar is already chosen and `fast` differs from that choice, it calls `begin` first.
The first Fast after Deep opens a new session. Deep after Fast does the same.
The same grammar leaves the hold.
It then stores `fast` and marks the grammar chosen. It does not compose an ask.

### compose

<a id="method-compose"></a>

```rust
pub fn compose(&mut self, preamble: &str, ask: &str) -> String
```

The `compose` method builds the text for one ask and marks that ask in flight.
It stores `ask` as the pending ask.
When the session is warm and `ask` does not carry a mood block, it replaces the hold with that hold after `drop_quiet_mood`.
A quiet ask leaves a stored mood block off that text.
A cold session is `preamble`, a newline, and `ask`. A warm session is the held text and `ask`.
That text is stored as the sent window, and it is the window while the ask is in flight.
The grammar choice and the warm mark stay. The model stays. The return is the sent text.

### context

<a id="method-context"></a>

```rust
pub fn context(&self) -> String
```

The `context` method returns the DSL window.
An ask in flight returns a copy of the text that ask sent.
A quiet session returns a copy of the hold. A new session returns an empty string.
The session fields stay as they are.

### land

<a id="method-land"></a>

```rust
pub fn land(&mut self, sent: &str, reply: &str)
```

The `land` method keeps a finished ask in the hold.
An empty `reply` adds no assistant block. Any other `reply` adds `assistant`, that reply, and a blank line.
The pending ask is copied. `held_ask` keeps the labels of that ask, and the words on those window lines leave.
When `sent` ends with the ask and the ask is not empty, the prefix is `sent` without that suffix.
Otherwise the prefix is a copy of `sent`.
When the ask does not carry a mood block, `drop_quiet_mood` runs on the prefix and on the kept ask.
A quiet ask leaves a stored mood block off the hold.
The hold becomes the prefix, the kept ask, and the assistant block.
The session becomes warm, the in-flight mark clears, and the sent text clears.
The pending ask and the grammar choice stay. The model stays. A thrown ask does not call this method.

## impl Default for DslSession

```rust
impl Default for DslSession
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

The `default` method returns a cold [`DslSession`](struct.DslSession.md).
The hold, the pending ask, and the sent text are empty.
The session is not warm and no ask is in flight.
The grammar is already chosen, and that choice is the deep grammar.
Nothing is read and nothing is sent.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

# struct GraphSeat

[Rust tree](../../index.md) · [aetheris-client](../index.md) · **model**

**Source** `rust/aetheris/aetheris-client/src/model.rs`

```rust
pub struct GraphSeat
```

The [`GraphSeat`](struct.GraphSeat.md) struct is the graph model and the options chosen with it.
Java stores this on the think file for the open user. This client stores one seat on the door.
An empty engine reads as `pool`. A kept seat also holds the family options.

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| String | [`engine`](#member-engine) |  |
| bool | [`kept`](#member-kept) |  |
| String | [`effort`](#member-effort) |  |
| bool | [`send_effort`](#member-send_effort) |  |
| bool | [`stream`](#member-stream) |  |
| bool | [`burner`](#member-burner) |  |
| f64 | [`temperature`](#member-temperature) |  |
| i32 | [`max_tokens`](#member-max_tokens) |  |
| bool | [`grok_on`](#member-grok_on) |  |
| bool | [`ollama_on`](#member-ollama_on) |  |
| String | [`ollama_level`](#member-ollama_level) |  |
| bool | [`pool_on`](#member-pool_on) |  |
| bool | [`llama_temp_present`](#member-llama_temp_present) |  |
| f64 | [`llama_temperature`](#member-llama_temperature) |  |
| bool | [`llama_max_present`](#member-llama_max_present) |  |
| i32 | [`llama_max_tokens`](#member-llama_max_tokens) |  |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`engine`](#method-engine) | The `engine` method returns the stored engine word. |
| fn | [`engine_word`](#method-engine_word) | The `engine_word` method returns the engine the dialog shows. |
| fn | [`kept`](#method-kept) | The `kept` method reports whether this seat has stored options. |
| fn | [`effort`](#method-effort) | The `effort` method returns the stored effort word. |
| fn | [`stream`](#method-stream) | The `stream` method reports the stored stream flag. |
| fn | [`grok_on`](#method-grok_on) | The `grok_on` method reports the stored Grok think flag. |
| fn | [`ollama_on`](#method-ollama_on) | The `ollama_on` method reports the stored Ollama think flag. |
| fn | [`pool_on`](#method-pool_on) | The `pool_on` method reports the stored pool think flag. |
| fn | [`llama_temperature`](#method-llama_temperature) | The `llama_temperature` method returns the stored llama temperature. |
| fn | [`llama_max_tokens`](#method-llama_max_tokens) | The `llama_max_tokens` method returns the stored llama cap. |
| fn | [`send_effort`](#method-send_effort) | The `send_effort` method reports the stored send-effort flag. |
| fn | [`temperature`](#method-temperature) | The `temperature` method returns the stored Grok temperature. |
| fn | [`max_tokens`](#method-max_tokens) | The `max_tokens` method returns the stored Grok cap. |
| fn | [`ollama_level`](#method-ollama_level) | The `ollama_level` method returns the stored Ollama think level. |
| fn | [`arm`](#method-arm) | The `arm` method stores `word` only when the engine is still empty. |
| fn | [`keep_model`](#method-keep_model) | The `keep_model` method stores `word` as the engine. |
| fn | [`keep_grok`](#method-keep_grok) | The `keep_grok` method stores the Grok controls on this seat. |
| fn | [`keep_ollama`](#method-keep_ollama) | The `keep_ollama` method stores the Ollama think controls. |
| fn | [`keep_pool`](#method-keep_pool) | The `keep_pool` method stores the pool think controls. |
| fn | [`keep_llama`](#method-keep_llama) | The `keep_llama` method stores the llama temperature and cap. |
| fn | [`grok_entry`](#method-grok_entry) | The `grok_entry` method builds the Grok row the graph modal shows. |
| fn | [`wire`](#method-wire) | The `wire` method writes one door string. |
| fn | [`parse`](#method-parse) | The `parse` method reads one door string into a seat. |

## Field Detail

### engine

<a id="member-engine"></a>

```rust
engine: String
```

### kept

<a id="member-kept"></a>

```rust
kept: bool
```

### effort

<a id="member-effort"></a>

```rust
effort: String
```

### send_effort

<a id="member-send_effort"></a>

```rust
send_effort: bool
```

### stream

<a id="member-stream"></a>

```rust
stream: bool
```

### burner

<a id="member-burner"></a>

```rust
burner: bool
```

### temperature

<a id="member-temperature"></a>

```rust
temperature: f64
```

### max_tokens

<a id="member-max_tokens"></a>

```rust
max_tokens: i32
```

### grok_on

<a id="member-grok_on"></a>

```rust
grok_on: bool
```

### ollama_on

<a id="member-ollama_on"></a>

```rust
ollama_on: bool
```

### ollama_level

<a id="member-ollama_level"></a>

```rust
ollama_level: String
```

### pool_on

<a id="member-pool_on"></a>

```rust
pool_on: bool
```

### llama_temp_present

<a id="member-llama_temp_present"></a>

```rust
llama_temp_present: bool
```

### llama_temperature

<a id="member-llama_temperature"></a>

```rust
llama_temperature: f64
```

### llama_max_present

<a id="member-llama_max_present"></a>

```rust
llama_max_present: bool
```

### llama_max_tokens

<a id="member-llama_max_tokens"></a>

```rust
llama_max_tokens: i32
```

## Method Detail

### engine

<a id="method-engine"></a>

```rust
pub fn engine(&self) -> &str
```

The `engine` method returns the stored engine word.
It trims `self.engine` and returns that borrow. Empty means the operator has not chosen one.
The seat is not changed.

### engine_word

<a id="method-engine_word"></a>

```rust
pub fn engine_word(&self) -> String
```

The `engine_word` method returns the engine the dialog shows.
It trims `self.engine`. An empty word is `pool`.
Any other word is copied as that trimmed text. The seat is not changed. The return is that string.

### kept

<a id="method-kept"></a>

```rust
pub fn kept(&self) -> bool
```

The `kept` method reports whether this seat has stored options.
It reads `self.kept`. The seat is not changed. The return is that flag.

### effort

<a id="method-effort"></a>

```rust
pub fn effort(&self) -> &str
```

The `effort` method returns the stored effort word.
It borrows `self.effort`. The seat is not changed. The return is that word.

### stream

<a id="method-stream"></a>

```rust
pub fn stream(&self) -> bool
```

The `stream` method reports the stored stream flag.
It reads `self.stream`. The seat is not changed. The return is that flag.

### grok_on

<a id="method-grok_on"></a>

```rust
pub fn grok_on(&self) -> bool
```

The `grok_on` method reports the stored Grok think flag.
It reads `self.grok_on`. The seat is not changed. The return is that flag.

### ollama_on

<a id="method-ollama_on"></a>

```rust
pub fn ollama_on(&self) -> bool
```

The `ollama_on` method reports the stored Ollama think flag.
It reads `self.ollama_on`. The seat is not changed. The return is that flag.

### pool_on

<a id="method-pool_on"></a>

```rust
pub fn pool_on(&self) -> bool
```

The `pool_on` method reports the stored pool think flag.
It reads `self.pool_on`. The seat is not changed. The return is that flag.

### llama_temperature

<a id="method-llama_temperature"></a>

```rust
pub fn llama_temperature(&self) -> Option<f64>
```

The `llama_temperature` method returns the stored llama temperature.
When `llama_temp_present` is set, the return is `Some` of `llama_temperature`.
When that flag is clear, the return is `None`. The seat is not changed.

### llama_max_tokens

<a id="method-llama_max_tokens"></a>

```rust
pub fn llama_max_tokens(&self) -> Option<i32>
```

The `llama_max_tokens` method returns the stored llama cap.
When `llama_max_present` is set, the return is `Some` of `llama_max_tokens`.
When that flag is clear, the return is `None`. The seat is not changed.

### send_effort

<a id="method-send_effort"></a>

```rust
pub fn send_effort(&self) -> bool
```

The `send_effort` method reports the stored send-effort flag.
It reads `self.send_effort`. The seat is not changed. The return is that flag.

### temperature

<a id="method-temperature"></a>

```rust
pub fn temperature(&self) -> f64
```

The `temperature` method returns the stored Grok temperature.
It reads `self.temperature`. The seat is not changed. The return is that number.

### max_tokens

<a id="method-max_tokens"></a>

```rust
pub fn max_tokens(&self) -> i32
```

The `max_tokens` method returns the stored Grok cap.
It reads `self.max_tokens`. The seat is not changed. The return is that cap.

### ollama_level

<a id="method-ollama_level"></a>

```rust
pub fn ollama_level(&self) -> &str
```

The `ollama_level` method returns the stored Ollama think level.
It borrows `self.ollama_level`. An empty level is empty. The seat is not changed.

### arm

<a id="method-arm"></a>

```rust
fn arm(&mut self, word: &str)
```

The `arm` method stores `word` only when the engine is still empty.
A trimmed engine that is not empty returns and leaves the seat.
`word` is then trimmed. An empty word returns and leaves the seat.
Otherwise the engine becomes that trimmed text. The other fields stay. It returns nothing.

### keep_model

<a id="method-keep_model"></a>

```rust
fn keep_model(&mut self, word: &str) -> bool
```

The `keep_model` method stores `word` as the engine.
`word` is trimmed. An empty word is not a definition.
An empty word returns false and leaves the engine. Any other word replaces the engine and returns true.
The other fields stay.

### keep_grok

<a id="method-keep_grok"></a>

```rust
fn keep_grok(
    &mut self,
    model_id: &str,
    effort_word: &str,
    send: bool,
    stream_on: bool,
    burner_on: bool,
    temp: f64,
    max: i32,
    thinking: bool,
)
```

The `keep_grok` method stores the Grok controls on this seat.
`effort` becomes `normalize_effort` of `model_id` and `effort_word`.
`send` is stored as send effort. `stream_on` is stored as stream. `burner_on` is stored as burner.
`temp` is stored as temperature. `max` replaces the cap only when it is at least 1. A smaller `max` leaves the cap.
`thinking` is stored as `grok_on`. `kept` becomes true.
The engine, the Ollama fields, the pool flag, and the llama fields stay. It returns nothing.

### keep_ollama

<a id="method-keep_ollama"></a>

```rust
fn keep_ollama(&mut self, on: bool, level: &str)
```

The `keep_ollama` method stores the Ollama think controls.
`on` is stored as `ollama_on`. `level` is trimmed and stored as the Ollama level.
`kept` becomes true. The engine and the other family fields stay. It returns nothing.

### keep_pool

<a id="method-keep_pool"></a>

```rust
fn keep_pool(&mut self, on: bool, level: &str)
```

The `keep_pool` method stores the pool think controls.
`on` is stored as `pool_on`. `level` is stored through `pool_level` as the effort word.
`kept` becomes true. The engine and the other family fields stay. It returns nothing.

### keep_llama

<a id="method-keep_llama"></a>

```rust
fn keep_llama(&mut self, temp_present: bool, temp: f64, max_present: bool, max: i32)
```

The `keep_llama` method stores the llama temperature and cap.
`temp_present` and `temp` are stored. `max_present` and `max` are stored.
`kept` becomes true. The engine and the other family fields stay. It returns nothing.

### grok_entry

<a id="method-grok_entry"></a>

```rust
fn grok_entry(&self) -> Option<GrokEntry>
```

The `grok_entry` method builds the Grok row the graph modal shows.
A seat that has not kept options returns none.
The model id is the slash tail when the engine family is grok. Any other family uses an empty id.
A blank entry for that id copies effort, send effort, stream, burner, temperature, and the cap from the seat.
The seat is not changed. The return is `Some` of that entry.

### wire

<a id="method-wire"></a>

```rust
pub fn wire(&self) -> String
```

The `wire` method writes one door string.
The reader is [`GraphSeat::parse`](#method-parse).
It appends `e`, `k`, `ef`, `send`, `st`, `b`, `t`, `m`, `g`, `o`, `ol`, and `p` through `push_seat`.
Engine, effort, and the Ollama level are escaped. Flags are `1` or `0`. Temperature and the cap are printed as numbers.
A present llama temperature appends `lt` as that number. An absent one appends `lt` as `-`.
A present llama cap appends `lm` as that number. An absent one appends `lm` as `-`.
The seat is not changed. The return is that string.

### parse

<a id="method-parse"></a>

```rust
pub fn parse(text: &str) -> Option<Self>
```

The `parse` method reads one door string into a seat.
`text` is trimmed. An empty string returns none.
It starts from `default`. Each non-empty line is split on the first `=`. A line with no `=` is skipped.
A line that splits is counted, and the value is passed through `unesc_seat`.
`e` stores the engine. `k` is kept for `1` or `true`, and any other value clears it.
`ef` stores effort only when the value is not empty. An empty `ef` leaves the effort from `default`.
`send` is off only for `0` or `false`. `st`, `b`, `g`, `o`, and `p` are on for `1` or `true`.
`t` stores a finite float. `m` stores an integer of at least 1. A bad number leaves that field.
`ol` stores the Ollama level. `lt` of `-` or empty clears the temperature flag. A finite `lt` stores it.
`lm` of `-` or empty clears the cap flag. Any other integer stores the cap, including a value below 1.
An unknown key is skipped. A bad `lt` or `lm` leaves that flag as it stands.
No counted line returns `None`. Otherwise the return is `Some` of that seat. `text` is not rewritten.

## impl Default for GraphSeat

```rust
impl Default for GraphSeat
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

The `default` method builds an empty graph seat.
The engine is empty. `kept` is false. Effort is `high`. Send effort is on.
Stream, burner, Grok think, Ollama think, and pool think are off. The Ollama level is empty.
Temperature is 1. The cap is 128000.
The llama temperature and cap are absent, and both stored numbers are 0.
It takes no argument. It does not read a file. The return is that seat.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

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
| fn | [`engine`](#method-engine) | The stored engine word. Empty means the operator has not chosen one. |
| fn | [`engine_word`](#method-engine_word) | The engine the dialog shows. An empty word is `pool`. |
| fn | [`kept`](#method-kept) |  |
| fn | [`effort`](#method-effort) |  |
| fn | [`stream`](#method-stream) |  |
| fn | [`grok_on`](#method-grok_on) |  |
| fn | [`ollama_on`](#method-ollama_on) |  |
| fn | [`pool_on`](#method-pool_on) |  |
| fn | [`llama_temperature`](#method-llama_temperature) |  |
| fn | [`llama_max_tokens`](#method-llama_max_tokens) |  |
| fn | [`arm`](#method-arm) | Stores `word` only when the engine is still empty. |
| fn | [`keep_model`](#method-keep_model) | Stores `word`. An empty word is not a definition. |
| fn | [`keep_grok`](#method-keep_grok) |  |
| fn | [`keep_ollama`](#method-keep_ollama) |  |
| fn | [`keep_pool`](#method-keep_pool) |  |
| fn | [`keep_llama`](#method-keep_llama) |  |
| fn | [`grok_entry`](#method-grok_entry) | The Grok row the graph modal shows. A seat that has not kept options returns none. |
| fn | [`wire`](#method-wire) | One door string. The reader is [`GraphSeat::parse`]. |
| fn | [`parse`](#method-parse) | Reads one door string. An empty string returns none. |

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

The stored engine word. Empty means the operator has not chosen one.

### engine_word

<a id="method-engine_word"></a>

```rust
pub fn engine_word(&self) -> String
```

The engine the dialog shows. An empty word is `pool`.

### kept

<a id="method-kept"></a>

```rust
pub fn kept(&self) -> bool
```

### effort

<a id="method-effort"></a>

```rust
pub fn effort(&self) -> &str
```

### stream

<a id="method-stream"></a>

```rust
pub fn stream(&self) -> bool
```

### grok_on

<a id="method-grok_on"></a>

```rust
pub fn grok_on(&self) -> bool
```

### ollama_on

<a id="method-ollama_on"></a>

```rust
pub fn ollama_on(&self) -> bool
```

### pool_on

<a id="method-pool_on"></a>

```rust
pub fn pool_on(&self) -> bool
```

### llama_temperature

<a id="method-llama_temperature"></a>

```rust
pub fn llama_temperature(&self) -> Option<f64>
```

### llama_max_tokens

<a id="method-llama_max_tokens"></a>

```rust
pub fn llama_max_tokens(&self) -> Option<i32>
```

### arm

<a id="method-arm"></a>

```rust
fn arm(&mut self, word: &str)
```

Stores `word` only when the engine is still empty.

### keep_model

<a id="method-keep_model"></a>

```rust
fn keep_model(&mut self, word: &str) -> bool
```

Stores `word`. An empty word is not a definition.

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

### keep_ollama

<a id="method-keep_ollama"></a>

```rust
fn keep_ollama(&mut self, on: bool, level: &str)
```

### keep_pool

<a id="method-keep_pool"></a>

```rust
fn keep_pool(&mut self, on: bool, level: &str)
```

### keep_llama

<a id="method-keep_llama"></a>

```rust
fn keep_llama(&mut self, temp_present: bool, temp: f64, max_present: bool, max: i32)
```

### grok_entry

<a id="method-grok_entry"></a>

```rust
fn grok_entry(&self) -> Option<GrokEntry>
```

The Grok row the graph modal shows. A seat that has not kept options returns none.

### wire

<a id="method-wire"></a>

```rust
pub fn wire(&self) -> String
```

One door string. The reader is [`GraphSeat::parse`](#method-parse).

### parse

<a id="method-parse"></a>

```rust
pub fn parse(text: &str) -> Option<Self>
```

Reads one door string. An empty string returns none.

## impl Default for GraphSeat

```rust
impl Default for GraphSeat
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

# Module graph::model

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/model.rs`

One conversation graph. `GraphModel` keeps the intents, meat words, directed edges, referents, evidence, carries, loose edges, act rows, notices, and mood aims of that conversation.
A mutation changes those rows on the same instance. `mood_words` reads a mood line into aim words. `is_glue` matches the glue list. `name_uuid` turns bytes into a version-3 id.
Positions stay on the layout and on `graph_seat`. This module does not paint.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`MeatWord`](model/struct.MeatWord.md) |  |
| struct | [`IntentNode`](model/struct.IntentNode.md) |  |
| struct | [`StoredAct`](model/struct.StoredAct.md) |  |
| struct | [`GraphModel`](model/struct.GraphModel.md) | One conversation. A later update does not replace the instance. |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`GLUE`](#constant-glue) | Glue words leave the graph. |
| const | [`RELATIONS`](#constant-relations) | Directed relations. Pulls against has no return edge. |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`next_edit`](#function-next_edit) | The `next_edit` function returns the next picture number for this process. |
| fn | [`mood_words`](#function-mood_words) | The `mood_words` function returns the aim words in `line`. |
| fn | [`mood_edge`](#function-mood_edge) | The `mood_edge` function trims non-alphanumeric characters from the ends of `token`. |
| fn | [`is_glue`](#function-is_glue) | The `is_glue` function reports whether `word` is in the glue list. |
| fn | [`name_uuid`](#function-name_uuid) | The `name_uuid` function returns the version-3 id for `data`. |
| fn | [`md5`](#function-md5) | The `md5` function returns the 16-byte MD5 digest of `data`. |

## Constant Detail

### GLUE

<a id="constant-glue"></a>

```rust
const GLUE: &[&str] = &["and", "a", "the", "then"];
```

Glue words leave the graph.

### RELATIONS

<a id="constant-relations"></a>

```rust
pub const RELATIONS: &[&str] = &[
    "supports",
    "refines",
    "contains",
    "pulls against",
    "sits",
    "heads",
    "founded",
    "parent",
    "partner",
];
```

Directed relations. Pulls against has no return edge.

## Function Detail

### next_edit

<a id="function-next_edit"></a>

```rust
fn next_edit() -> u64
```

The `next_edit` function returns the next picture number for this process.
A process counter starts at 1. Each call returns the current value and then adds one, with relaxed ordering. No model is read.

### mood_words

<a id="function-mood_words"></a>

```rust
pub fn mood_words(line: &str) -> Vec<String>
```

The `mood_words` function returns the aim words in `line`.
Newlines, carriage returns, and tabs become spaces. Each whitespace token is passed to `mood_edge`. An empty word, a word whose byte length is above 64, a word that still holds ``or``, a glue word after ASCII lowercasing, or a word already kept ignoring ASCII case is skipped. Each other word is appended in order. No model is read. The words are returned.

### mood_edge

<a id="function-mood_edge"></a>

```rust
fn mood_edge(token: &str) -> String
```

The `mood_edge` function trims non-alphanumeric characters from the ends of `token`.
Leading characters that are not alphanumeric are dropped. Trailing characters that are not alphanumeric are dropped. The characters between those ends are returned as a string. An all-trimmed token returns an empty string. Interior characters stay. `token` is not changed.

### is_glue

<a id="function-is_glue"></a>

```rust
pub fn is_glue(word: &str) -> bool
```

The `is_glue` function reports whether `word` is in the glue list.
The list is `and`, `a`, `the`, and `then`. The match is exact. A listed word returns true. Any other word, including a different case, returns false.

### name_uuid

<a id="function-name_uuid"></a>

```rust
pub fn name_uuid(data: &[u8]) -> String
```

The `name_uuid` function returns the version-3 id for `data`.
Java `UUID.nameUUIDFromBytes`. The bytes are UTF-8. The text is the version-3 form.
It hashes `data` with `md5`. It sets the high nibble of byte 6 to `0x3` and the high bits of byte 8 to the variant `0x80`. It returns the 8-4-4-4-12 lowercase hex text. No model is read.

### md5

<a id="function-md5"></a>

```rust
fn md5(data: &[u8]) -> [u8; 16]
```

The `md5` function returns the 16-byte MD5 digest of `data`.
It copies `data`, appends `0x80`, pads with zero bytes until the length modulo 64 is 56, and appends the original bit length as a little-endian `u64`. The four state words start at `0x67452301`, `0xefcdab89`, `0x98badcfe`, and `0x10325476`. Each 64-byte chunk becomes sixteen little-endian words. Rounds 0 through 15 mix `(b and c) or (not b and d)` with word `i`. Rounds 16 through 31 mix `(d and b) or (not d and c)` with word `(5 * i + 1) % 16`. Rounds 32 through 47 mix `b xor c xor d` with word `(3 * i + 5) % 16`. Rounds 48 through 63 mix `c xor (b or not d)` with word `(7 * i) % 16`. Each mix adds `a`, the round constant, and the word, rotates by the shift table, and adds that to `b`, then the four words rotate. The four words are added back into the state. The state is returned as sixteen little-endian bytes. `data` is not changed.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

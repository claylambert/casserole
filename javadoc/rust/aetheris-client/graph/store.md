# Module graph::store

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/store.rs`

The graph table statements for the vault connection the shell already opens.
`ddl` returns those statements in create order. `apply_schema` raises a version below 4 to stamp 4 and leaves a later version as it stands. `name_ok` rejects an empty name and a name longer than 64 bytes.
This module does not own `schema_version` and it does not execute the statements.

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`DDL_NODE`](#constant-ddl_node) |  |
| const | [`DDL_REFERENT`](#constant-ddl_referent) |  |
| const | [`DDL_WORD`](#constant-ddl_word) |  |
| const | [`DDL_RELATION`](#constant-ddl_relation) |  |
| const | [`DDL_RELATION_END`](#constant-ddl_relation_end) |  |
| const | [`DDL_EVIDENCE`](#constant-ddl_evidence) |  |
| const | [`DDL_CELL_FEED`](#constant-ddl_cell_feed) |  |
| const | [`DDL_CELL_FEED_INDEX`](#constant-ddl_cell_feed_index) |  |
| const | [`DDL_ACT`](#constant-ddl_act) |  |
| const | [`DDL_SEAT`](#constant-ddl_seat) |  |
| const | [`NAME_LIMIT`](#constant-name_limit) |  |
| const | [`INK_LIMIT`](#constant-ink_limit) |  |
| const | [`ID_LIMIT`](#constant-id_limit) |  |
| const | [`SCHEMA_STAMP`](#constant-schema_stamp) | The stamp the file keeps after the tables exist. |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`name_ok`](#function-name_ok) | The `name_ok` function reports whether `name` can be stored. |
| fn | [`ddl`](#function-ddl) | The `ddl` function returns the statements that create the graph tables. |
| fn | [`apply_schema`](#function-apply_schema) | The `apply_schema` function returns the stamp the file keeps after the tables exist. |

## Constant Detail

### DDL_NODE

<a id="constant-ddl_node"></a>

```rust
pub const DDL_NODE: &str = "CREATE TABLE IF NOT EXISTS graph_node (\
canvas_id VARCHAR(36) NOT NULL,\
name VARCHAR(64) NOT NULL,\
mark VARCHAR(16) NOT NULL,\
quiet BOOLEAN NOT NULL DEFAULT FALSE,\
excluded BOOLEAN NOT NULL DEFAULT FALSE,\
color VARCHAR(16),\
PRIMARY KEY (canvas_id, name))";
```

### DDL_REFERENT

<a id="constant-ddl_referent"></a>

```rust
pub const DDL_REFERENT: &str = "CREATE TABLE IF NOT EXISTS graph_referent (\
canvas_id VARCHAR(36) NOT NULL,\
referent_id VARCHAR(36) NOT NULL,\
node_name VARCHAR(64) NOT NULL,\
PRIMARY KEY (canvas_id, referent_id),\
FOREIGN KEY (canvas_id, node_name) REFERENCES graph_node (canvas_id, name))";
```

### DDL_WORD

<a id="constant-ddl_word"></a>

```rust
pub const DDL_WORD: &str = "CREATE TABLE IF NOT EXISTS graph_word (\
canvas_id VARCHAR(36) NOT NULL,\
referent_id VARCHAR(36) NOT NULL,\
word VARCHAR(64) NOT NULL,\
PRIMARY KEY (canvas_id, referent_id, word),\
FOREIGN KEY (canvas_id, referent_id) REFERENCES graph_referent (canvas_id, referent_id))";
```

### DDL_RELATION

<a id="constant-ddl_relation"></a>

```rust
pub const DDL_RELATION: &str = "CREATE TABLE IF NOT EXISTS graph_relation (\
canvas_id VARCHAR(36) NOT NULL,\
from_name VARCHAR(64) NOT NULL,\
relation VARCHAR(16) NOT NULL,\
set_ink VARCHAR(16),\
PRIMARY KEY (canvas_id, from_name, relation),\
FOREIGN KEY (canvas_id, from_name) REFERENCES graph_node (canvas_id, name))";
```

### DDL_RELATION_END

<a id="constant-ddl_relation_end"></a>

```rust
pub const DDL_RELATION_END: &str = "CREATE TABLE IF NOT EXISTS graph_relation_end (\
canvas_id VARCHAR(36) NOT NULL,\
from_name VARCHAR(64) NOT NULL,\
relation VARCHAR(16) NOT NULL,\
to_name VARCHAR(64) NOT NULL,\
PRIMARY KEY (canvas_id, from_name, relation, to_name),\
FOREIGN KEY (canvas_id, from_name, relation) REFERENCES graph_relation (canvas_id, from_name, relation),\
FOREIGN KEY (canvas_id, to_name) REFERENCES graph_node (canvas_id, name))";
```

### DDL_EVIDENCE

<a id="constant-ddl_evidence"></a>

```rust
pub const DDL_EVIDENCE: &str = "CREATE TABLE IF NOT EXISTS graph_evidence (\
canvas_id VARCHAR(36) NOT NULL,\
node_name VARCHAR(64) NOT NULL,\
cell_id VARCHAR(36) NOT NULL,\
word VARCHAR(64) NOT NULL,\
PRIMARY KEY (canvas_id, node_name, cell_id, word),\
FOREIGN KEY (canvas_id, node_name) REFERENCES graph_node (canvas_id, name))";
```

### DDL_CELL_FEED

<a id="constant-ddl_cell_feed"></a>

```rust
pub const DDL_CELL_FEED: &str = "CREATE TABLE IF NOT EXISTS graph_cell_feed (\
cell_id VARCHAR(36) NOT NULL,\
node_name VARCHAR(64) NOT NULL,\
canvas_id VARCHAR(36) NOT NULL,\
PRIMARY KEY (cell_id, node_name))";
```

### DDL_CELL_FEED_INDEX

<a id="constant-ddl_cell_feed_index"></a>

```rust
pub const DDL_CELL_FEED_INDEX: &str =
"CREATE INDEX IF NOT EXISTS graph_cell_feed_canvas ON graph_cell_feed (canvas_id)";
```

### DDL_ACT

<a id="constant-ddl_act"></a>

```rust
pub const DDL_ACT: &str = "CREATE TABLE IF NOT EXISTS graph_act (\
canvas_id VARCHAR(36) NOT NULL,\
act VARCHAR(16) NOT NULL,\
node_name VARCHAR(64) NOT NULL DEFAULT '',\
word VARCHAR(64) NOT NULL DEFAULT '',\
other_word VARCHAR(64) NOT NULL DEFAULT '',\
PRIMARY KEY (canvas_id, act, node_name, word, other_word))";
```

### DDL_SEAT

<a id="constant-ddl_seat"></a>

```rust
pub const DDL_SEAT: &str = "CREATE TABLE IF NOT EXISTS graph_seat (\
canvas_id VARCHAR(36) NOT NULL,\
layout VARCHAR(16) NOT NULL,\
node_name VARCHAR(64) NOT NULL,\
x BIGINT NOT NULL,\
y BIGINT NOT NULL,\
PRIMARY KEY (canvas_id, layout, node_name))";
```

### NAME_LIMIT

<a id="constant-name_limit"></a>

```rust
pub const NAME_LIMIT: usize = 64;
```

### INK_LIMIT

<a id="constant-ink_limit"></a>

```rust
pub const INK_LIMIT: usize = 16;
```

### ID_LIMIT

<a id="constant-id_limit"></a>

```rust
pub const ID_LIMIT: usize = 36;
```

### SCHEMA_STAMP

<a id="constant-schema_stamp"></a>

```rust
pub const SCHEMA_STAMP: i64 = 4;
```

The stamp the file keeps after the tables exist.

## Function Detail

### name_ok

<a id="function-name_ok"></a>

```rust
pub fn name_ok(name: &str) -> bool
```

The `name_ok` function reports whether `name` can be stored.
An empty `name` is rejected. A `name` whose byte length is above `NAME_LIMIT` is rejected. Any other `name` is accepted. A name past 64 bytes is a fault before the insert.
It does not write a row. It returns that flag.

### ddl

<a id="function-ddl"></a>

```rust
pub fn ddl() -> &'static [&'static str]
```

The `ddl` function returns the statements that create the graph tables.
The slice is `DDL_NODE`, `DDL_REFERENT`, `DDL_WORD`, `DDL_RELATION`, `DDL_RELATION_END`, `DDL_EVIDENCE`, `DDL_CELL_FEED`, `DDL_CELL_FEED_INDEX`, `DDL_ACT`, and `DDL_SEAT`, in that order.
It does not execute the statements. The caller writes stamp 4. It returns that slice.

### apply_schema

<a id="function-apply_schema"></a>

```rust
pub fn apply_schema(version: i64) -> i64
```

The `apply_schema` function returns the stamp the file keeps after the tables exist.
A `version` below `SCHEMA_STAMP` returns `SCHEMA_STAMP`. A `version` at or above that stamp returns `version`.
It does not write the file. It returns that stamp.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

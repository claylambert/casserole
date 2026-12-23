# struct Vault

[Rust tree](../../index.md) · [aetheris-client](../index.md) · **vault**

**Source** `rust/aetheris/aetheris-client/src/vault.rs`

```rust
pub(crate) struct Vault
```

The [`Vault`](struct.Vault.md) struct is the open file for one sanitized SSH user.
The connection stays until this value drops. `_db` is held so the file stays open until that drop.

| | |
| --- | --- |
| **Specification** | PK-1182 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md |

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| turso::Connection | [`conn`](#member-conn) |  |
| turso::Database | [`_db`](#member-_db) | The `_db` field is held so the file stays open until this vault drops. |
| String | [`username`](#member-username) |  |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`open`](#method-open) | The `open` method opens one local file and applies the translated DDL. |
| fn | [`username`](#method-username) | The `username` method returns the sanitized user name. |
| fn | [`load_or_create`](#method-load_or_create) | The `load_or_create` method loads the canvases for this user. |
| fn | [`load`](#method-load) | The `load` method reads the first workspace for this user, then its canvases, oldest first. |
| fn | [`save_cell`](#method-save_cell) | The `save_cell` method updates the row. |
| fn | [`sync_deck`](#method-sync_deck) | The `sync_deck` method writes the cells of one canvas. |
| fn | [`sync_deck_locked`](#method-sync_deck_locked) | The `sync_deck_locked` method writes one deck inside the caller's transaction. |
| fn | [`feed_names`](#method-feed_names) | The `feed_names` method returns the distinct intent names anchored to `cell_id`. |
| fn | [`mark_disabled`](#method-mark_disabled) | The `mark_disabled` method stores the disabled act for `name` when that node exists. |
| fn | [`save_order`](#method-save_order) | The `save_order` method stores the cell order as comma-joined ids. |
| fn | [`search`](#method-search) | The `search` method returns cell ids whose prompt or reply contains `needle`. |
| fn | [`migrate`](#method-migrate) | The `migrate` method creates the tables and applies the later columns. |
| fn | [`ensure_collapsed`](#method-ensure_collapsed) | The `ensure_collapsed` method adds `collapsed` when that column is missing. |
| fn | [`ensure_head_lock`](#method-ensure_head_lock) | The `ensure_head_lock` method adds `head_lock` when that column is missing. |
| fn | [`ensure_schema_version`](#method-ensure_schema_version) | The `ensure_schema_version` method moves the file to schema version 2. |
| fn | [`schema_version`](#method-schema_version) | The `schema_version` method reads the stored version. |
| fn | [`v2_columns_present`](#method-v2_columns_present) | The `v2_columns_present` method reports whether `group_id` and `execution_status` can be selected. |
| fn | [`add_column_quiet`](#method-add_column_quiet) | The `add_column_quiet` method runs `sql` and ignores the result. |
| fn | [`load_cells`](#method-load_cells) | The `load_cells` method reads the cells of one canvas. |
| fn | [`insert_cell`](#method-insert_cell) | The `insert_cell` method inserts one cell row. |
| fn | [`save_graph`](#method-save_graph) | The `save_graph` method writes the graph for one canvas. |
| fn | [`keep_seats`](#method-keep_seats) | The `keep_seats` method replaces the seats of one layout. |
| fn | [`write_kept_seats`](#method-write_kept_seats) | The `write_kept_seats` method writes one layout's seats. |
| fn | [`insert_graph`](#method-insert_graph) | The `insert_graph` method inserts one canvas graph. |
| fn | [`same_stored_picture`](#method-same_stored_picture) | The `same_stored_picture` method reports whether the stored nodes still match `model`. |
| fn | [`load_graph`](#method-load_graph) | The `load_graph` method reads the graph for one canvas. |
| fn | [`clear_graph`](#method-clear_graph) | The `clear_graph` method deletes one canvas graph. |
| fn | [`insert_act`](#method-insert_act) | The `insert_act` method stores one graph act. |
| fn | [`graph_rows`](#method-graph_rows) | The `graph_rows` method runs `sql` for one canvas and reads `width` columns. |
| fn | [`layout_seats`](#method-layout_seats) | The `layout_seats` method reads every seat for `canvas_id`. |
| fn | [`exec`](#method-exec) | The `exec` method runs one statement. |

## Field Detail

### conn

<a id="member-conn"></a>

```rust
conn: turso::Connection
```

### _db

<a id="member-_db"></a>

```rust
_db: turso::Database
```

The `_db` field is held so the file stays open until this vault drops.
The connection used for queries is `conn`.

### username

<a id="member-username"></a>

```rust
username: String
```

## Method Detail

### open

<a id="method-open"></a>

```rust
pub(crate) async fn open(path: &Path, username: &str) -> Result<Self, String>
```

The `open` method opens one local file and applies the translated DDL.
Sync stays off. A parent directory is created when the path is not `:memory:`. A path that is not UTF-8 returns an error. The stored user name is sanitized.

| | |
| --- | --- |
| **Specification** | PK-1294 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md |

### username

<a id="method-username"></a>

```rust
pub(crate) fn username(&self) -> &str
```

The `username` method returns the sanitized user name.
That is the name stored when the vault was opened.

### load_or_create

<a id="method-load_or_create"></a>

```rust
pub(crate) async fn load_or_create(&self) -> Result<Vec<CanvasRow>, String>
```

The `load_or_create` method loads the canvases for this user.
An empty file gains one workspace named `default` and one canvas named `Canvas 1`. That canvas starts with one included cell. The cell id is the canvas order.

### load

<a id="method-load"></a>

```rust
pub(crate) async fn load(&self) -> Result<Vec<CanvasRow>, String>
```

The `load` method reads the first workspace for this user, then its canvases, oldest first.
No workspace returns an empty list. A stored `RUNNING` status is written back as `INTERRUPTED`.

### save_cell

<a id="method-save_cell"></a>

```rust
pub(crate) async fn save_cell(&self, cell: &CellRow) -> Result<(), String>
```

The `save_cell` method updates the row.
A missing id is inserted. An ephemeral cell writes both payloads as null. Empty parent, target, group, and status texts are stored as null.

### sync_deck

<a id="method-sync_deck"></a>

```rust
pub(crate) async fn sync_deck(
    &self,
    canvas_id: &str,
    cells: &[CellRow],
    hold: &[String],
) -> Result<DeckSync, String>
```

The `sync_deck` method writes the cells of one canvas.
A cell that left is removed, and its traces go with it. The intents that cell fed are marked disabled, and those feed rows go.
A missing intent writes no act. A second cell that still feeds the same intent does not keep it enabled.
Turn indexes start at 1 in this order. Parent pointers stay as given. An id in `hold` stays. Another canvas stays.
The reads and the writes share one transaction. A failure rolls that transaction back.

### sync_deck_locked

<a id="method-sync_deck_locked"></a>

```rust
async fn sync_deck_locked(
    &self,
    canvas_id: &str,
    cells: &[CellRow],
    hold: &[String],
) -> Result<DeckSync, String>
```

The `sync_deck_locked` method writes one deck inside the caller's transaction.
A cell that left yields its feed names. Each new name is marked disabled when the node exists and the act is not already stored.
The feed rows for that cell are deleted, then the traces, then the cell. Remaining cells are saved in order. The order row is saved.

### feed_names

<a id="method-feed_names"></a>

```rust
async fn feed_names(&self, cell_id: &str) -> Result<Vec<String>, String>
```

The `feed_names` method returns the distinct intent names anchored to `cell_id`.
An empty id returns an empty list. An empty name is skipped. A repeated name is kept once.

### mark_disabled

<a id="method-mark_disabled"></a>

```rust
async fn mark_disabled(&self, canvas_id: &str, name: &str) -> Result<bool, String>
```

The `mark_disabled` method stores the disabled act for `name` when that node exists.
An empty name returns false. A missing node returns false and writes nothing.
An act that is already stored stays one row. The method returns true when the node exists.

### save_order

<a id="method-save_order"></a>

```rust
pub(crate) async fn save_order(&self, canvas_id: &str, order: &[String]) -> Result<(), String>
```

The `save_order` method stores the cell order as comma-joined ids.
An empty list stores an empty order.

### search

<a id="method-search"></a>

```rust
pub(crate) async fn search(&self, canvas_id: &str, needle: &str) -> Result<Vec<String>, String>
```

The `search` method returns cell ids whose prompt or reply contains `needle`.
The match is limited to one canvas. An empty canvas id returns no rows. An empty needle returns no rows. Typed `%` and `_` stay literals.

### migrate

<a id="method-migrate"></a>

```rust
async fn migrate(&self) -> Result<(), String>
```

The `migrate` method creates the tables and applies the later columns.
The workspace, canvas, cell, and trace tables are created if missing. The collapsed column, the head-lock column, and schema version 2 follow.

### ensure_collapsed

<a id="method-ensure_collapsed"></a>

```rust
async fn ensure_collapsed(&self) -> Result<(), String>
```

The `ensure_collapsed` method adds `collapsed` when that column is missing.
A column that is already present is left alone. The added column is an integer with default 0.

### ensure_head_lock

<a id="method-ensure_head_lock"></a>

```rust
async fn ensure_head_lock(&self) -> Result<(), String>
```

The `ensure_head_lock` method adds `head_lock` when that column is missing.
A column that is already present is left alone. The added column is an integer with default 0.

### ensure_schema_version

<a id="method-ensure_schema_version"></a>

```rust
async fn ensure_schema_version(&self) -> Result<(), String>
```

The `ensure_schema_version` method moves the file to schema version 2.
A version under 2, or missing version-2 columns, adds `group_id` and `execution_status`. Those adds ignore an error from a column that already exists. Columns still missing after that return an error. Success stores version 2.

### schema_version

<a id="method-schema_version"></a>

```rust
async fn schema_version(&self) -> Result<i64, String>
```

The `schema_version` method reads the stored version.
No row returns 0.

### v2_columns_present

<a id="method-v2_columns_present"></a>

```rust
async fn v2_columns_present(&self) -> bool
```

The `v2_columns_present` method reports whether `group_id` and `execution_status` can be selected.
A failed probe returns false.

### add_column_quiet

<a id="method-add_column_quiet"></a>

```rust
async fn add_column_quiet(&self, sql: &str)
```

The `add_column_quiet` method runs `sql` and ignores the result.
A duplicate column is not reported to the caller.

### load_cells

<a id="method-load_cells"></a>

```rust
async fn load_cells(&self, canvas_id: &str) -> Result<Vec<CellRow>, String>
```

The `load_cells` method reads the cells of one canvas.
The order is `turn_index`. Each row is parsed by `cell_from_row`.

### insert_cell

<a id="method-insert_cell"></a>

```rust
async fn insert_cell(&self, cell: &CellRow) -> Result<(), String>
```

The `insert_cell` method inserts one cell row.
An ephemeral cell writes both payloads as null. Empty optional texts are stored as null.

### save_graph

<a id="method-save_graph"></a>

```rust
pub(crate) async fn save_graph(
    &self,
    canvas_id: &str,
    model: &crate::graph::model::GraphModel,
    layout: &str,
    seats: &[(String, i32, i32)],
) -> Result<(), String>
```

The `save_graph` method writes the graph for one canvas.
`canvas_id` names the canvas. `model` is the picture. `layout` names the seat rows. `seats` are name, x, and y.
A length fault or a mark fault returns before any delete and before a seat write. The file stays.
It calls `same_stored_picture` after that check. A picture that still matches the stored nodes writes seats only.
A painted color still matches. Word order and edge order still match.
That path calls `keep_seats` and discards its result, then returns `Ok`.
That seat write is what a later open reads.
That fault leaves the picture. Cell rows stay on this path.
A picture that does not match runs `BEGIN IMMEDIATE` and then `insert_graph`.
Children are deleted before the nodes.
A successful insert commits and returns `Ok`. A commit error rolls the transaction back and returns that error.
A structural save rolls the transaction back. An insert error does that and returns the insert error.

### keep_seats

<a id="method-keep_seats"></a>

```rust
pub(crate) async fn keep_seats(
    &self,
    canvas_id: &str,
    layout: &str,
    seats: &[(String, i32, i32)],
) -> Result<(), String>
```

The `keep_seats` method replaces the seats of one layout.
`canvas_id` is the canvas. `layout` is the layout name. `seats` are name, x, and y.
Replace the seats of one layout. A length fault returns before the delete.
An empty `canvas_id`, a `canvas_id` longer than 36, an empty `layout`, or a `layout` longer than 16 returns `length`.
A name in `seats` longer than 64 returns `length`. Those returns do not start a transaction and do not delete.
Otherwise it runs `BEGIN IMMEDIATE` and calls `write_kept_seats`.
A success commits and returns `Ok`. A failure rolls the transaction back. The caller leaves the picture.
This method does not write nodes. A commit error returns that error after the rollback.

### write_kept_seats

<a id="method-write_kept_seats"></a>

```rust
async fn write_kept_seats(
    &self,
    canvas_id: &str,
    layout: &str,
    seats: &[(String, i32, i32)],
) -> Result<(), String>
```

The `write_kept_seats` method writes one layout's seats.
One layout's seats. The same layout under another case is the same layout.
`canvas_id` and `layout` select the rows. `seats` are the replacements. The caller owns the transaction.
It deletes `graph_seat` rows for that canvas whose layout matches `layout` without ASCII case.
An empty name is skipped. A repeated name replaces x and y on the row already folded. A new name is appended.
Each folded row is inserted with the canvas, `layout` as given, the name, x, and y.
Other layouts stay. Node rows stay. `Ok` is every insert. A driver error returns that string.

### insert_graph

<a id="method-insert_graph"></a>

```rust
async fn insert_graph(
    &self,
    canvas_id: &str,
    model: &crate::graph::model::GraphModel,
    layout: &str,
    seats: &[(String, i32, i32)],
) -> Result<(), String>
```

The `insert_graph` method inserts one canvas graph.
Insert one canvas graph. The caller owns the transaction.
`canvas_id` names the canvas. `model` is the picture. `layout` is the layout being written. `seats` are name, x, and y.
Seats for the layout being written come from `seats`. The other layouts stay.
It reads `layout_seats` first, then calls `clear_graph`.
Each intent id is inserted into `graph_node` with its mark, quiet flag, excluded flag, and color. An empty color is stored as null.
A pin, a reject, or a disabled intent also calls `insert_act` with that act name.
Each referent row is inserted, then each of its surface words.
Each held edge whose ends are both intents is written. The first pair of from-name and relation inserts `graph_relation` with a null ink.
A repeated from-name and relation does not insert that row again. Every end inserts `graph_relation_end`. An edge with a missing end is skipped.
Evidence rows and carry rows are inserted. Cell rows are not deleted by this method.
Each seat with a non-empty name is inserted for `layout`. An empty name is skipped.
A prior seat is inserted again when its layout name differs from `layout` without ASCII case and `seat_still_shown` is true.
A prior seat of this layout, or a name no longer shown, is not put back. `Ok` means those inserts finished.

### same_stored_picture

<a id="method-same_stored_picture"></a>

```rust
async fn same_stored_picture(
    &self,
    canvas_id: &str,
    model: &crate::graph::model::GraphModel,
) -> bool
```

The `same_stored_picture` method reports whether the stored nodes still match `model`.
`canvas_id` selects the stored graph. The stored nodes still match. A drag has not changed the picture.
It calls `load_graph`. A load error returns false and does not compare.
A loaded model is passed to `same_picture` with `model`. The file is not written. The return is that flag.

### load_graph

<a id="method-load_graph"></a>

```rust
pub(crate) async fn load_graph(
    &self,
    canvas_id: &str,
) -> Result<(crate::graph::model::GraphModel, Vec<(String, String, i32, i32)>), String>
```

The `load_graph` method reads the graph for one canvas.
`canvas_id` selects every query. Read the graph for one canvas. An empty canvas returns an empty model.
The model starts as `GraphModel::new` with the word `vault`.
Node rows are read by name. Each name is added. A mark of `inferred` or `stated` is stored. Any other mark text does not call `set_mark`.
`set_quiet` is called with true for `1` or `true`, and false for every other text. Excluded is set only from `1` or `true`. A non-empty color is stored.
Words and referents are read. Each referent is seated with the words that share its id, in the order that word query returns.
Relation ends are read by `to_name` and seated. Evidence rows and carry rows are seated.
An act of `pin`, `reject`, or `disabled` sets that flag. Any other act word is skipped.
`layout_seats` supplies the seat vector. The tables are not written.
The return is the model and those seats. A driver error returns that string.

### clear_graph

<a id="method-clear_graph"></a>

```rust
pub(crate) async fn clear_graph(&self, canvas_id: &str) -> Result<(), String>
```

The `clear_graph` method deletes one canvas graph.
`canvas_id` is the only bound parameter. Delete one canvas graph. The cell rows stay.
It deletes words, referents, relation ends, relations, evidence, acts, cell feeds, seats, and then nodes.
A driver error returns that string and does not run the later deletes. `Ok` means every delete ran.

### insert_act

<a id="method-insert_act"></a>

```rust
async fn insert_act(&self, canvas_id: &str, act: &str, name: &str) -> Result<(), String>
```

The `insert_act` method stores one graph act.
It inserts `canvas_id`, `act`, and `name` into `graph_act`. The word and the other word are empty strings.
Other tables stay. `Ok` is the insert. A driver error returns that string.

### graph_rows

<a id="method-graph_rows"></a>

```rust
async fn graph_rows(&self, sql: &str, canvas_id: &str, width: usize) -> Result<Vec<Vec<String>>, String>
```

The `graph_rows` method runs `sql` for one canvas and reads `width` columns.
`canvas_id` is the only bound parameter. Each row becomes a vector of that width.
A column that does not read as text becomes an empty string. The tables are not written.
A query error or a row-step error returns that string. The return is the rows.

### layout_seats

<a id="method-layout_seats"></a>

```rust
async fn layout_seats(&self, canvas_id: &str) -> Result<Vec<(String, String, i32, i32)>, String>
```

The `layout_seats` method reads every seat for `canvas_id`.
Each row is layout, node name, x, and y. A missing text is empty. A missing number is 0, then cast to `i32`.
The tables are not written. A query error or a row-step error returns that string. The return is those seats.

### exec

<a id="method-exec"></a>

```rust
async fn exec(&self, sql: &str, params: impl turso::params::IntoParams) -> Result<u64, String>
```

The `exec` method runs one statement.
The returned number is the count from the driver. A driver error becomes the error string.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

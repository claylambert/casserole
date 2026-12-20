# struct GraphShelf

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::desk**

**Source** `rust/aetheris/aetheris-client/src/graph/desk.rs`

```rust
pub struct GraphShelf
```

The shelf of graphs. The key is the username.
The same username returns the same desk. An empty username stores nothing.

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| std::collections::HashMap<String | [`panes`](#member-panes) |  |
| > | [`GraphDesk`](#member-graphdesk) |  |
| Vec<String> | [`known`](#member-known) |  |
| String | [`selected`](#member-selected) |  |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`known`](#method-known) | The names stored for every held desk. |
| fn | [`selected`](#method-selected) | The focused name last written by a fill. |
| fn | [`holds`](#method-holds) | Whether the shelf has a desk for one username. |
| fn | [`len`](#method-len) | How many desks the shelf holds. |
| fn | [`show_users`](#method-show_users) | The fill of every held desk. |
| fn | [`pane`](#method-pane) | The desk for one username. |
| fn | [`lift`](#method-lift) | The desk taken off the shelf. |
| fn | [`store`](#method-store) | A desk parked under its username. |
| fn | [`fresh`](#method-fresh) | A new desk for a conversation, wearing the shelf's known users. |

## Field Detail

### panes

<a id="member-panes"></a>

```rust
panes: std::collections::HashMap<String
```

### GraphDesk

<a id="member-graphdesk"></a>

```rust
GraphDesk>
```

### known

<a id="member-known"></a>

```rust
known: Vec<String>
```

### selected

<a id="member-selected"></a>

```rust
selected: String
```

## Method Detail

### known

<a id="method-known"></a>

```rust
pub fn known(&self) -> &[String]
```

The names stored for every held desk.
It reads the known list and does not change the shelf.
known is not a parameter.
It returns that slice.

### selected

<a id="method-selected"></a>

```rust
pub fn selected(&self) -> &str
```

The focused name last written by a fill.
It reads the shelf selection and does not change the shelf.
selected is not a parameter.
It returns that name, and an empty name means the pull-downs were cleared.

### holds

<a id="method-holds"></a>

```rust
pub fn holds(&self, username: &str) -> bool
```

Whether the shelf has a desk for one username.
It checks the pane map and does not change the shelf.
username is the login to test.
It returns that presence.

### len

<a id="method-len"></a>

```rust
pub fn len(&self) -> usize
```

How many desks the shelf holds.
It reads the pane-map length and does not change the shelf.
len is not a parameter.
It returns that count.

### show_users

<a id="method-show_users"></a>

```rust
pub fn show_users(&mut self, names: &[String], selected: &str)
```

The fill of every held desk.
It stores the distinct names as the known list.
An empty selected clears the shelf selection.
Any other selected is stored as written, even when it is not in the list.
It then fills each held desk with that known list and that selection.
It does not add or remove a desk.
names is the connected names.
selected is the name to show, or empty to clear every pull-down.
It returns nothing.

### pane

<a id="method-pane"></a>

```rust
pub fn pane(&mut self, username: &str, conversation: &str) -> Option<&mut GraphDesk>
```

The desk for one username.
An empty username returns nothing and stores nothing.
The first call for a username inserts a fresh desk that keeps conversation.
A later call returns the same desk and does not replace the conversation.
username is the login.
conversation is the conversation used only when the desk is created.
It returns that desk, or nothing for an empty username.

### lift

<a id="method-lift"></a>

```rust
pub fn lift(&mut self, username: &str, conversation: &str) -> GraphDesk
```

The desk taken off the shelf.
An empty username returns a default desk and stores nothing.
A stored username is removed and returned.
A missing username returns a fresh desk and does not insert it.
username is the login.
conversation is the conversation used only when a desk is minted.
It returns that desk.

### store

<a id="method-store"></a>

```rust
pub fn store(&mut self, username: &str, desk: GraphDesk)
```

A desk parked under its username.
An empty username returns and stores nothing.
Otherwise it inserts desk under that username, replacing a desk that was already there.
username is the login.
desk is the graph to park.
It returns nothing.

### fresh

<a id="method-fresh"></a>

```rust
fn fresh(&self, conversation: &str) -> GraphDesk
```

A new desk for a conversation, wearing the shelf's known users.
It builds a default desk, replaces the model with a new model for conversation, and fills the pull-down from the shelf's known names and selection.
It does not insert the desk into the shelf.
conversation is the conversation name.
It returns that desk.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

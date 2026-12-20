# struct GraphDivider

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::divider**

**Source** `rust/aetheris/aetheris-client/src/graph/divider.rs`

```rust
pub struct GraphDivider
```

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| f32 | [`pub`](#member-pub) |  |
| Option<f32> | [`parked`](#member-parked) |  |
| Option<u16> | [`pending`](#member-pending) |  |
| Option<egui::Rect> | [`pub`](#member-pub) | The bar painted this frame. A closed inspector keeps it on the right edge. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`drag_by`](#method-drag_by) | The `drag_by` method moves the share by one drag on the body. |
| fn | [`press_arrow`](#method-press_arrow) | The `press_arrow` method applies one arrow. The upper arrow hides the picture. The lower arrow hides the inspector. |
| fn | [`recall`](#method-recall) | The `recall` method installs a stored per-mille. The saver is not armed. |
| fn | [`take_save`](#method-take_save) | The `take_save` method returns the share the operator just set, once. |
| fn | [`note_save`](#method-note_save) | The `note_save` method arms one save of the current share. |
| fn | [`picture_width`](#method-picture_width) | The `picture_width` method returns the picture width inside `span`. |
| fn | [`inspector_width`](#method-inspector_width) | The `inspector_width` method returns the inspector width inside `span`. |
| fn | [`qualifying`](#method-qualifying) | The `qualifying` method reports whether both panes still have room. |
| fn | [`ui`](#method-ui) | The `ui` method paints the bar and applies a drag or an arrow click. |

## Field Detail

### pub

<a id="member-pub"></a>

```rust
pub share: f32
```

### parked

<a id="member-parked"></a>

```rust
parked: Option<f32>
```

### pending

<a id="member-pending"></a>

```rust
pending: Option<u16>
```

### pub

<a id="member-pub"></a>

```rust
pub placed: Option<egui::Rect>
```

The bar painted this frame. A closed inspector keeps it on the right edge.

## Method Detail

### drag_by

<a id="method-drag_by"></a>

```rust
pub fn drag_by(&mut self, dx: f32, span: f32)
```

The `drag_by` method moves the share by one drag on the body.
It clamps the current share to 0 through 1. The room is `span` minus `BREADTH`. A room of zero or less returns without a change. Otherwise the share becomes the clamped share plus `dx` divided by that room, clamped again to 0 through 1.
It does not arm a save and it does not change `parked` or `placed`. It returns nothing.

### press_arrow

<a id="method-press_arrow"></a>

```rust
pub fn press_arrow(&mut self, hide_picture: bool)
```

The `press_arrow` method applies one arrow. The upper arrow hides the picture. The lower arrow hides the inspector.
`hide_picture` true asks `arrow_share` to hide the picture. False asks it to hide the inspector. A press on a pane that is already hidden brings the parked share back. The returned share and parked value replace `share` and `parked`. `note_save` then arms the save.
It does not change `placed`. It returns nothing.

### recall

<a id="method-recall"></a>

```rust
pub fn recall(&mut self, per_mille: u16)
```

The `recall` method installs a stored per-mille. The saver is not armed.
`per_mille` above 1000 is read as 1000. `share` becomes that value divided by 1000. `pending` is cleared.
It does not change `parked` or `placed`. It returns nothing.

### take_save

<a id="method-take_save"></a>

```rust
pub fn take_save(&mut self) -> Option<u16>
```

The `take_save` method returns the share the operator just set, once.
It takes `pending` and leaves that slot empty. A second call finds nothing until another save is armed.
It does not change `share`. It returns the armed per-mille, or nothing when none is armed.

### note_save

<a id="method-note_save"></a>

```rust
fn note_save(&mut self)
```

The `note_save` method arms one save of the current share.
It stores `per_mille` of `share` in `pending`. A later arm replaces that value.
It does not change `share`, `parked`, or `placed`. It returns nothing.

### picture_width

<a id="method-picture_width"></a>

```rust
pub fn picture_width(&self, span: f32) -> f32
```

The `picture_width` method returns the picture width inside `span`.
The room is `span` minus `BREADTH`. A room of zero or less returns 0. Otherwise the width is that room times `share` clamped to 0 through 1.
It does not change `self`. It returns that width.

### inspector_width

<a id="method-inspector_width"></a>

```rust
pub fn inspector_width(&self, span: f32) -> f32
```

The `inspector_width` method returns the inspector width inside `span`.
A `share` of 1 or more returns 0. The room is `span` minus `BREADTH`. A room of zero or less returns 0. Otherwise the width is that room times one minus `share` clamped to 0 through 1.
It does not change `self`. It returns that width.

### qualifying

<a id="method-qualifying"></a>

```rust
pub fn qualifying(&self, span: f32) -> bool
```

The `qualifying` method reports whether both panes still have room.
It is true when `span` is at least 32 and `share` is above 0 and below 1.
It does not change `self`. It returns that flag.

### ui

<a id="method-ui"></a>

```rust
pub fn ui(&mut self, ui: &mut egui::Ui, span: f32)
```

The `ui` method paints the bar and applies a drag or an arrow click.
It allocates a bar `BREADTH` wide and at least 32 tall, with click-and-drag sense, and stores that rectangle in `placed`. The upper zone is the picture arrow and the lower zone is the inspector arrow. A drag, or a hover that is not on an arrow, sets the resize cursor. A hover on an arrow while the bar is not dragging sets the hand cursor. A picture-arrow click calls `press_arrow` with true. An inspector-arrow click calls `press_arrow` with false. A drag that is not an arrow click calls `drag_by` with the horizontal drag delta and `span`. A stopped drag calls `note_save`. Any of those changes asks `ui` to repaint. Each arrow receives `hover_line` with its hide sentence. The bar is filled and stroked, and both arrows are painted.
It does not paint the picture or the inspector. It returns nothing.

## impl Default for GraphDivider

```rust
impl Default for GraphDivider
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

The `default` method returns a divider at the open share.
`share` is `DEFAULT_SHARE`. `parked`, `pending`, and `placed` are empty.
It does not read a stored per-mille. It returns that divider.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

# struct GraphInspector

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::inspector**

**Source** `rust/aetheris/aetheris-client/src/graph/inspector.rs`

```rust
pub struct GraphInspector
```

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| i32 | [`pub`](#member-pub) |  |
| i32 | [`pub`](#member-pub) | The control-bar size. The pending strip uses it. |
| Option<egui::Rect> | [`pub`](#member-pub) | The south row. None while the count is zero. |
| Option<egui::Rect> | [`pub`](#member-pub) | The scroll viewport. The apple bar's right edge is this rectangle's right. |
| Vec<(String, egui::Rect)> | [`pub`](#member-pub) | Each intent row, in list order. The click test aims at the row. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`pending_line`](#method-pending_line) | The `pending_line` method returns the waiting line. A zero count hides it. |
| fn | [`ui`](#method-ui) | The `ui` method paints the intent list and the pending strip, and returns a clicked name. |
| fn | [`strip_font`](#method-strip_font) | The `strip_font` method returns the pending-strip font. Sans serif at the control-bar size. A size below 8 seats as 8. |
| fn | [`seated_points`](#method-seated_points) | The `seated_points` method returns the control-bar size used for the strip. |
| fn | [`strip_height`](#method-strip_height) | The `strip_height` method returns the pending band height. |

## Field Detail

### pub

<a id="member-pub"></a>

```rust
pub pending: i32
```

### pub

<a id="member-pub"></a>

```rust
pub type_points: i32
```

The control-bar size. The pending strip uses it.

### pub

<a id="member-pub"></a>

```rust
pub foot: Option<egui::Rect>
```

The south row. None while the count is zero.

### pub

<a id="member-pub"></a>

```rust
pub scroll: Option<egui::Rect>
```

The scroll viewport. The apple bar's right edge is this rectangle's right.

### pub

<a id="member-pub"></a>

```rust
pub rows: Vec<(String, egui::Rect)>
```

Each intent row, in list order. The click test aims at the row.

## Method Detail

### pending_line

<a id="method-pending_line"></a>

```rust
pub fn pending_line(&self) -> Option<String>
```

The `pending_line` method returns the waiting line. A zero count hides it.
`pending` above zero returns `pending updates:` plus that count. Zero or less returns nothing.
It does not change `self`. It returns that line or nothing.

### ui

<a id="method-ui"></a>

```rust
pub fn ui(
    &mut self,
    ui: &mut egui::Ui,
    names: &[String],
    picked: &[String],
    moods: &[String],
    disabled: &[String],
) -> Option<(String, bool)>
```

The `ui` method paints the intent list and the pending strip, and returns a clicked name.
The list keeps the host above the pending strip. A pending count of zero leaves no strip. A test build clears `scroll` and `rows` first. A list at least one pixel wide and tall is filled with the pane color, clipped, and scrolled in both directions. Only rows inside the clip are painted. A name in `disabled` is dark gray, and that ink wins over a mood. Any other name in `moods` is sapphire. Any other name is `INK`. A picked name keeps that ink and wears a round outline in `0x00D7FF`. The rows start 4 pixels down and step by the seated size plus 6. A click returns that name and whether control is down. The pending line, when present, stores `foot`, paints a one-pixel rule, paints the badge gradient under that rule, and draws the line. A missing line clears `foot`. The host is then allocated for hover.
It does not change `names`, `picked`, `moods`, `disabled`, or `pending`. It returns the click, or nothing when no row was clicked.

### strip_font

<a id="method-strip_font"></a>

```rust
fn strip_font(&self) -> egui::FontId
```

The `strip_font` method returns the pending-strip font. Sans serif at the control-bar size. A size below 8 seats as 8.
It asks `seated_points` for the size and builds a proportional font at that size.
It does not change `self`. It returns that font.

### seated_points

<a id="method-seated_points"></a>

```rust
fn seated_points(&self) -> i32
```

The `seated_points` method returns the control-bar size used for the strip.
`type_points` below `TYPE_FLOOR` returns `TYPE_FLOOR`. Any other `type_points` is returned as it stands.
It does not change `self`. It returns that size.

### strip_height

<a id="method-strip_height"></a>

```rust
fn strip_height(&self, ui: &egui::Ui) -> f32
```

The `strip_height` method returns the pending band height.
The band is the face height plus the inset of 4 above and 4 below, plus `RULE_PX`. The face height is the row height of `strip_font` from `ui`.
It does not change `self`. It returns that height.

## impl Default for GraphInspector

```rust
impl Default for GraphInspector
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

The `default` method returns an inspector with no pending count.
`pending` is 0. `type_points` is `TYPE_OPEN`. `foot` is empty. A test build also leaves `scroll` empty and `rows` empty.
It does not paint. It returns that inspector.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

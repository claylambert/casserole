# struct FieldLens

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::picture**

**Source** `rust/aetheris/aetheris-client/src/graph/picture.rs`

```rust
pub(crate) struct FieldLens
```

The view the field lane walks. The UI thread copies it. The lane does not borrow the picture.

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| i32 | [`zoom`](#member-zoom) |  |
| i32 | [`type_points`](#member-type_points) | The seated type size copied with the lens. Letters use the letter face of this size. |
| i32 | [`page`](#member-page) | The strip page copied with the lens. Pages 10 through 13 paint a wide-view meat word as a disc. |
| i32 | [`pan_x`](#member-pan_x) |  |
| i32 | [`pan_y`](#member-pan_y) |  |
| i32 | [`shift_x`](#member-shift_x) |  |
| i32 | [`shift_y`](#member-shift_y) |  |
| std::collections::HashMap<String | [`reach`](#member-reach) |  |
| > | [`i32`](#member-i32) |  |
| Option<String> | [`close_for`](#member-close_for) |  |
| Vec<CloseNode> | [`close`](#member-close) |  |
| bool | [`as_ui`](#member-as_ui) | True when the copy was taken on the UI thread. A missing reach stays at diameter zero. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`glyph_span`](#method-glyph_span) | The diameter one lens uses for an id. A meat word stays 28. |
| fn | [`draw_at`](#method-draw_at) | The place a lens draws one id. The copied close ring wins. |
| fn | [`map`](#method-map) | A layout place mapped through this lens. |
| fn | [`intent_mark`](#method-intent_mark) | The intent ring and its name, measured through this lens. |
| fn | [`meat_mark`](#method-meat_mark) | The meat stone and its letters, measured through this lens. |
| fn | [`segment_mark`](#method-segment_mark) | The segment box, measured through this lens. |

## Field Detail

### zoom

<a id="member-zoom"></a>

```rust
zoom: i32
```

### type_points

<a id="member-type_points"></a>

```rust
type_points: i32
```

The seated type size copied with the lens. Letters use the letter face of this size.

### page

<a id="member-page"></a>

```rust
page: i32
```

The strip page copied with the lens. Pages 10 through 13 paint a wide-view meat word as a disc.

### pan_x

<a id="member-pan_x"></a>

```rust
pan_x: i32
```

### pan_y

<a id="member-pan_y"></a>

```rust
pan_y: i32
```

### shift_x

<a id="member-shift_x"></a>

```rust
shift_x: i32
```

### shift_y

<a id="member-shift_y"></a>

```rust
shift_y: i32
```

### reach

<a id="member-reach"></a>

```rust
reach: std::collections::HashMap<String
```

### i32

<a id="member-i32"></a>

```rust
i32>
```

### close_for

<a id="member-close_for"></a>

```rust
close_for: Option<String>
```

### close

<a id="member-close"></a>

```rust
close: Vec<CloseNode>
```

### as_ui

<a id="member-as_ui"></a>

```rust
as_ui: bool
```

True when the copy was taken on the UI thread. A missing reach stays at diameter zero.

## Method Detail

### glyph_span

<a id="method-glyph_span"></a>

```rust
fn glyph_span(&self, model: &GraphModel, id: &str) -> i32
```

The diameter one lens uses for an id. A meat word stays 28.
When `model` has no intent named `id`, the result is 28.
When the lens reach map holds `id`, the result is the intent diameter of that count.
A lens copied on the UI thread does not gather. A missing reach there is the intent diameter of 0.
A lens copied off the UI thread gathers the count from `model` and `id`.
The lens is not changed.
Returns that diameter.

### draw_at

<a id="method-draw_at"></a>

```rust
fn draw_at(&self, model: &GraphModel, seats: &[Seat], id: &str) -> Option<(f32, f32)>
```

The place a lens draws one id. The copied close ring wins.
When `model` does not show `id` under the lens focus, the result is none.
When the copied close ring has `id`, that row's x and y are returned.
Otherwise the first matching seat in `seats` is returned.
The lens, `model`, and `seats` are not changed.
Returns that place, or none.

### map

<a id="method-map"></a>

```rust
fn map(&self, rect: egui::Rect, x: f32, y: f32) -> egui::Pos2
```

A layout place mapped through this lens.
The lens geometry scale multiplies the origin plus the lens pan plus the lens shift plus `x` and `y`. That vector is added to `rect`'s minimum.
The lens is not changed.
Returns that screen point.

### intent_mark

<a id="method-intent_mark"></a>

```rust
fn intent_mark(&self, rect: egui::Rect, x: f32, y: f32, span: f32, label: &str) -> egui::Rect
```

The intent ring and its name, measured through this lens.
The center is `x` and `y` mapped through `rect`. The disk is `span` times the lens geometry scale.
The name sits at `x` plus 8 and `y` minus 8. Its width is the character count of `label` times the intent letter times the lens letter scale, and at least 1. Its height is that letter size, and at least 1.
Nothing is painted. The lens is not changed.
Returns the disk union the name box.

### meat_mark

<a id="method-meat_mark"></a>

```rust
fn meat_mark(&self, rect: egui::Rect, x: f32, y: f32, label: &str, wide: i32, high: i32) -> egui::Rect
```

The meat stone and its letters, measured through this lens.
`wide` and `high` are the painted layout span. The stone is that span times the lens geometry scale, centered on `x` and `y` mapped through `rect`.
The letters sit at `x` plus half of `wide` plus 4, and `y` plus 4. Their width is the character count of `label` times the meat letter times the lens letter scale, and at least 1. Their height is that letter size, and at least 1.
Nothing is painted. The lens is not changed.
Returns the stone union the letter box.

### segment_mark

<a id="method-segment_mark"></a>

```rust
fn segment_mark(&self, rect: egui::Rect, from: (f32, f32), to: (f32, f32)) -> egui::Rect
```

The segment box, measured through this lens.
`from` and `to` are mapped through `rect`. The rectangle of those two screen points is expanded by 4.
Nothing is painted. The lens is not changed.
Returns that box.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

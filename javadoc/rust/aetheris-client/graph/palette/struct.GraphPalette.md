# struct GraphPalette

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::palette**

**Source** `rust/aetheris/aetheris-client/src/graph/palette.rs`

```rust
pub struct GraphPalette
```

The slot colors a seal hands to nodes.
Slot 0 starts as the first ring color. A later slot starts as the generated color.

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| Vec<String> | [`inks`](#member-inks) |  |
| Vec<i32> | [`shown`](#member-shown) | The slot indexes taken when the chooser opened. The paint does not rebuild this list. |
| bool | [`open`](#member-open) |  |
| bool | [`seat`](#member-seat) | The next paint seats the window on the right. A title drag keeps the place after that. |
| i32 | [`selected`](#member-selected) |  |
| String | [`hex_buf`](#member-hex_buf) |  |
| i32 | [`hex_for`](#member-hex_for) |  |
| String | [`owner`](#member-owner) | The login whose override file this table wears. Empty means the table is not seated. |
| Option<std::path::PathBuf> | [`home`](#member-home) | The `.casserole` directory for that login. None means the table does not write. |
| bool | [`blocked`](#member-blocked) | A file whose version is not 1 stays unread and unwritten. |
| Option<egui::Pos2> | [`pub`](#member-pub) | The swatch a test clicks. The paint writes it. |
| Option<egui::Pos2> | [`pub`](#member-pub) | The first worn bar a test clicks. The paint writes it. |
| Option<egui::Rect> | [`pub`](#member-pub) | The palette window a test drags. The paint writes it. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`new`](#method-new) | One slot for each index in the span. A span below 1 becomes 1. A span above 100 becomes 100. |
| fn | [`fit`](#method-fit) | Grows or shrinks the table. A slot that already holds a color keeps that color. |
| fn | [`inks`](#method-inks) |  |
| fn | [`ink`](#method-ink) | The color on one slot. An index past the span wraps. |
| fn | [`open`](#method-open) | The chooser opens on the colors an intent wears. |
| fn | [`worn_slots`](#method-worn_slots) | The slots whose ink an intent wears, in slot order. |
| fn | [`chooser_live`](#method-chooser_live) | The chooser writes only while a shown slot is selected. |
| fn | [`is_open`](#method-is_open) |  |
| fn | [`recolor`](#method-recolor) | Stores a color on one slot. Each intent that wears the old color takes the new color. |
| fn | [`wear_defaults`](#method-wear_defaults) | Puts every slot back on the generated color. The model is left unread. |
| fn | [`lay`](#method-lay) | Stores one slot color. The model is left unread. |
| fn | [`overrides`](#method-overrides) | The slots whose color differs from the generated color. |
| fn | [`bind_user`](#method-bind_user) | The showing login wears that user's palette overrides. |
| fn | [`bind_user_at`](#method-bind_user_at) | Seats the overrides from one `.casserole` directory. Tests pass a temporary directory. |
| fn | [`seat_user`](#method-seat_user) |  |
| fn | [`wear_saved`](#method-wear_saved) |  |
| fn | [`store_overrides`](#method-store_overrides) |  |
| fn | [`names_for`](#method-names_for) | The intents whose stored color matches one slot. |
| fn | [`ui`](#method-ui) | The chooser. A closed palette paints nothing. |
| fn | [`paint`](#method-paint) |  |
| fn | [`sliders`](#method-sliders) |  |
| fn | [`write_rgb`](#method-write_rgb) |  |
| fn | [`hex_field`](#method-hex_field) |  |
| fn | [`swatches`](#method-swatches) |  |

## Field Detail

### inks

<a id="member-inks"></a>

```rust
inks: Vec<String>
```

### shown

<a id="member-shown"></a>

```rust
shown: Vec<i32>
```

The slot indexes taken when the chooser opened. The paint does not rebuild this list.

### open

<a id="member-open"></a>

```rust
open: bool
```

### seat

<a id="member-seat"></a>

```rust
seat: bool
```

The next paint seats the window on the right. A title drag keeps the place after that.

### selected

<a id="member-selected"></a>

```rust
selected: i32
```

### hex_buf

<a id="member-hex_buf"></a>

```rust
hex_buf: String
```

### hex_for

<a id="member-hex_for"></a>

```rust
hex_for: i32
```

### owner

<a id="member-owner"></a>

```rust
owner: String
```

The login whose override file this table wears. Empty means the table is not seated.

### home

<a id="member-home"></a>

```rust
home: Option<std::path::PathBuf>
```

The `.casserole` directory for that login. None means the table does not write.

### blocked

<a id="member-blocked"></a>

```rust
blocked: bool
```

A file whose version is not 1 stays unread and unwritten.

### pub

<a id="member-pub"></a>

```rust
pub(crate) sample_at: Option<egui::Pos2>
```

The swatch a test clicks. The paint writes it.

### pub

<a id="member-pub"></a>

```rust
pub(crate) bar_at: Option<egui::Pos2>
```

The first worn bar a test clicks. The paint writes it.

### pub

<a id="member-pub"></a>

```rust
pub(crate) frame: Option<egui::Rect>
```

The palette window a test drags. The paint writes it.

## Method Detail

### new

<a id="method-new"></a>

```rust
pub fn new(span: i32) -> Self
```

One slot for each index in the span. A span below 1 becomes 1. A span above 100 becomes 100.

### fit

<a id="method-fit"></a>

```rust
pub fn fit(&mut self, span: i32)
```

Grows or shrinks the table. A slot that already holds a color keeps that color.

### inks

<a id="method-inks"></a>

```rust
pub fn inks(&self) -> &[String]
```

### ink

<a id="method-ink"></a>

```rust
pub fn ink(&self, index: i32) -> String
```

The color on one slot. An index past the span wraps.

### open

<a id="method-open"></a>

```rust
pub fn open(&mut self, model: &GraphModel)
```

The chooser opens on the colors an intent wears.
The list is taken once. A later recolor leaves that list until the next open.
The first worn slot is the chooser. No worn slot writes nothing.

### worn_slots

<a id="method-worn_slots"></a>

```rust
fn worn_slots(&self, model: &GraphModel) -> Vec<i32>
```

The slots whose ink an intent wears, in slot order.
A slot that no intent wears is absent. A color that no slot holds is absent.

### chooser_live

<a id="method-chooser_live"></a>

```rust
fn chooser_live(&self) -> bool
```

The chooser writes only while a shown slot is selected.

### is_open

<a id="method-is_open"></a>

```rust
pub fn is_open(&self) -> bool
```

### recolor

<a id="method-recolor"></a>

```rust
pub fn recolor(&mut self, model: &mut GraphModel, index: i32, hex: &str)
```

Stores a color on one slot. Each intent that wears the old color takes the new color.

### wear_defaults

<a id="method-wear_defaults"></a>

```rust
fn wear_defaults(&mut self)
```

Puts every slot back on the generated color. The model is left unread.

### lay

<a id="method-lay"></a>

```rust
pub(crate) fn lay(&mut self, index: i32, hex: &str)
```

Stores one slot color. The model is left unread.
A color that is not six digits is left unused. An index outside the span is left unused.

### overrides

<a id="method-overrides"></a>

```rust
fn overrides(&self) -> Vec<(i32, String)>
```

The slots whose color differs from the generated color.

### bind_user

<a id="method-bind_user"></a>

```rust
pub(crate) fn bind_user(&mut self, user: &str)
```

The showing login wears that user's palette overrides.
An empty login leaves the slots. A missing file leaves the generated colors.

### bind_user_at

<a id="method-bind_user_at"></a>

```rust
pub(crate) fn bind_user_at(&mut self, home: &std::path::Path, user: &str)
```

Seats the overrides from one `.casserole` directory. Tests pass a temporary directory.

### seat_user

<a id="method-seat_user"></a>

```rust
fn seat_user(&mut self, user: &str, home: Option<std::path::PathBuf>)
```

### wear_saved

<a id="method-wear_saved"></a>

```rust
fn wear_saved(&mut self)
```

### store_overrides

<a id="method-store_overrides"></a>

```rust
fn store_overrides(&self)
```

### names_for

<a id="method-names_for"></a>

```rust
pub fn names_for(&self, model: &GraphModel, index: i32) -> Vec<String>
```

The intents whose stored color matches one slot.

### ui

<a id="method-ui"></a>

```rust
pub fn ui(&mut self, ctx: &egui::Context, model: &mut GraphModel) -> Option<i32>
```

The chooser. A closed palette paints nothing.
A clicked color bar returns that slot.

### paint

<a id="method-paint"></a>

```rust
fn paint(&mut self, ui: &mut egui::Ui, model: &mut GraphModel, shut: &mut bool) -> Option<i32>
```

### sliders

<a id="method-sliders"></a>

```rust
fn sliders(&mut self, ui: &mut egui::Ui, model: &mut GraphModel)
```

### write_rgb

<a id="method-write_rgb"></a>

```rust
fn write_rgb(&mut self, model: &mut GraphModel, red: i32, green: i32, blue: i32)
```

### hex_field

<a id="method-hex_field"></a>

```rust
fn hex_field(&mut self, ui: &mut egui::Ui, model: &mut GraphModel)
```

### swatches

<a id="method-swatches"></a>

```rust
fn swatches(&mut self, ui: &mut egui::Ui, model: &mut GraphModel)
```

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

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
| fn | [`new`](#method-new) | The `new` method returns a palette with one slot for each index in `span`. |
| fn | [`fit`](#method-fit) | The `fit` method grows or shrinks the table. A slot that already holds a color keeps that color. |
| fn | [`inks`](#method-inks) | The `inks` method returns the slot colors. |
| fn | [`ink`](#method-ink) | The `ink` method returns the color on one slot. An index past the span wraps. |
| fn | [`open`](#method-open) | The `open` method opens the chooser on the colors an intent in `model` wears. |
| fn | [`worn_slots`](#method-worn_slots) | The `worn_slots` method returns the slots whose ink an intent wears, in slot order. |
| fn | [`chooser_live`](#method-chooser_live) | The `chooser_live` method reports whether the chooser writes. |
| fn | [`is_open`](#method-is_open) | The `is_open` method reports whether the chooser is open. |
| fn | [`recolor`](#method-recolor) | The `recolor` method stores a color on one slot. Each intent that wears the old color takes the new color. |
| fn | [`wear_defaults`](#method-wear_defaults) | The `wear_defaults` method puts every slot back on the generated color. The model is left unread. |
| fn | [`lay`](#method-lay) | The `lay` method stores one slot color. The model is left unread. |
| fn | [`overrides`](#method-overrides) | The `overrides` method returns the slots whose color differs from the generated color. |
| fn | [`bind_user`](#method-bind_user) | The `bind_user` method seats the showing login on that user's palette overrides. |
| fn | [`bind_user_at`](#method-bind_user_at) | The `bind_user_at` method seats the overrides from one `.casserole` directory. Tests pass a temporary directory. |
| fn | [`seat_user`](#method-seat_user) | The `seat_user` method stores the login and loads that user's file. |
| fn | [`wear_saved`](#method-wear_saved) | The `wear_saved` method loads the owner's file onto the generated colors. |
| fn | [`store_overrides`](#method-store_overrides) | The `store_overrides` method writes the slots that differ from the generated colors. |
| fn | [`names_for`](#method-names_for) | The `names_for` method returns the intents whose stored color matches one slot. |
| fn | [`ui`](#method-ui) | The `ui` method paints the chooser. A closed palette paints nothing. A clicked color bar returns that slot. |
| fn | [`paint`](#method-paint) | The `paint` method paints the slot bars and the color controls. |
| fn | [`sliders`](#method-sliders) | The `sliders` method paints the red, green, blue, hue, saturation, and brightness sliders. |
| fn | [`write_rgb`](#method-write_rgb) | The `write_rgb` method stores `red`, `green`, and `blue` on the selected slot. |
| fn | [`hex_field`](#method-hex_field) | The `hex_field` method paints the hex box for the selected slot. |
| fn | [`swatches`](#method-swatches) | The `swatches` method paints the eight sample colors and applies a clicked sample. |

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

The `new` method returns a palette with one slot for each index in `span`.
The chooser starts closed and unseated. `selected` is 0, the hex buffer is empty, `hex_for` is -1, the owner is empty, `home` is empty, and the file is not blocked. It then calls `fit` with `span`. A span below 1 becomes 1. A span above 100 becomes 100.
It does not read a file. It returns that palette.

### fit

<a id="method-fit"></a>

```rust
pub fn fit(&mut self, span: i32)
```

The `fit` method grows or shrinks the table. A slot that already holds a color keeps that color.
`span` is clamped to 1 through 100. A longer table is truncated to that count. Each missing index is filled with `palette_hex` of that index and the clamped size. A `selected` index at or past the new size becomes 0, and `hex_for` becomes -1.
It does not change `shown`, `open`, or a model. It returns nothing.

### inks

<a id="method-inks"></a>

```rust
pub fn inks(&self) -> &[String]
```

The `inks` method returns the slot colors.
The slice is the table in slot order.
It does not clone the table and it does not change `self`. It returns that slice.

### ink

<a id="method-ink"></a>

```rust
pub fn ink(&self, index: i32) -> String
```

The `ink` method returns the color on one slot. An index past the span wraps.
An empty table returns `palette_hex` of `index` and span 1. Any other table wraps `index` into the table length and clones that color.
It does not change `self`. It returns that color.

### open

<a id="method-open"></a>

```rust
pub fn open(&mut self, model: &GraphModel)
```

The `open` method opens the chooser on the colors an intent in `model` wears.
`shown` becomes `worn_slots` of `model`. `open` becomes true. `seat` becomes true. The list is taken once. A later recolor leaves that list until the next open. The first worn slot becomes `selected`, and `hex_for` becomes -1. The first worn slot is the chooser. No worn slot writes nothing: `selected` and `hex_for` stay as they are.
It does not change the slot colors or `model`. It returns nothing.

### worn_slots

<a id="method-worn_slots"></a>

```rust
fn worn_slots(&self, model: &GraphModel) -> Vec<i32>
```

The `worn_slots` method returns the slots whose ink an intent wears, in slot order.
It walks every slot index. A slot is kept when `names_for` of `model` and that index is not empty. A slot that no intent wears is absent. A color that no slot holds is absent.
It does not change `self` or `model`. It returns those indexes.

### chooser_live

<a id="method-chooser_live"></a>

```rust
fn chooser_live(&self) -> bool
```

The `chooser_live` method reports whether the chooser writes.
The chooser writes only while a shown slot is selected. It is true when `shown` contains `selected`.
It does not change `self`. It returns that flag.

### is_open

<a id="method-is_open"></a>

```rust
pub fn is_open(&self) -> bool
```

The `is_open` method reports whether the chooser is open.
It reads `open`.
It does not change `self`. It returns that flag.

### recolor

<a id="method-recolor"></a>

```rust
pub fn recolor(&mut self, model: &mut GraphModel, index: i32, hex: &str)
```

The `recolor` method stores a color on one slot. Each intent that wears the old color takes the new color.
`normalize` of `hex` that fails returns without a write. An empty table returns without a write. `index` wraps into the table. The slot stores the new color. A new color that matches the old color, ignoring ASCII case, returns without walking `model` and without writing the file. Otherwise each intent whose stored color wears the old color takes the new color, and `store_overrides` writes the file.
It does not change `shown`. It returns nothing.

### wear_defaults

<a id="method-wear_defaults"></a>

```rust
fn wear_defaults(&mut self)
```

The `wear_defaults` method puts every slot back on the generated color. The model is left unread.
Each index is set to `palette_hex` of that index and the current table length. The length does not change.
It does not write the file. It returns nothing.

### lay

<a id="method-lay"></a>

```rust
pub(crate) fn lay(&mut self, index: i32, hex: &str)
```

The `lay` method stores one slot color. The model is left unread.
`normalize` of `hex` that fails returns without a write. A color that is not six digits is left unused. An `index` below 0 or at or past the table length is left unused. Any other index stores the normalized color.
It does not write the file and it does not walk a model. It returns nothing.

### overrides

<a id="method-overrides"></a>

```rust
fn overrides(&self) -> Vec<(i32, String)>
```

The `overrides` method returns the slots whose color differs from the generated color.
Each index is compared with `palette_hex` of that index and the table length, ignoring ASCII case. A differing slot is returned as the index and its color.
It does not change `self`. It returns those pairs.

### bind_user

<a id="method-bind_user"></a>

```rust
pub(crate) fn bind_user(&mut self, user: &str)
```

The `bind_user` method seats the showing login on that user's palette overrides.
It calls `seat_user` with `user` and `palette_home`. An empty login leaves the slots. A missing file leaves the generated colors.
It does not take a model. It returns nothing.

### bind_user_at

<a id="method-bind_user_at"></a>

```rust
pub(crate) fn bind_user_at(&mut self, home: &std::path::Path, user: &str)
```

The `bind_user_at` method seats the overrides from one `.casserole` directory. Tests pass a temporary directory.
It calls `seat_user` with `user` and `home` owned as the directory.
It does not choose the process home. It returns nothing.

### seat_user

<a id="method-seat_user"></a>

```rust
fn seat_user(&mut self, user: &str, home: Option<std::path::PathBuf>)
```

The `seat_user` method stores the login and loads that user's file.
An empty `user` clears `owner`, clears `home`, clears `blocked`, and returns. The slots stay as they are. Any other `user` stores `sanitize_user` of that name, stores `home`, and calls `wear_saved`.
It does not walk a model. It returns nothing.

### wear_saved

<a id="method-wear_saved"></a>

```rust
fn wear_saved(&mut self)
```

The `wear_saved` method loads the owner's file onto the generated colors.
It calls `wear_defaults` and clears `blocked`. A missing `home` returns with those defaults. A missing file leaves the defaults. A blocked file sets `blocked` and leaves the defaults. A ready file calls `lay` for each stored slot.
It does not walk a model. It returns nothing.

### store_overrides

<a id="method-store_overrides"></a>

```rust
fn store_overrides(&self)
```

The `store_overrides` method writes the slots that differ from the generated colors.
A blocked table returns without writing. An empty `owner` returns without writing. A missing `home` returns without writing. Otherwise it writes `overrides` to the owner's palette path and ignores the write result.
It does not change the slot colors. It returns nothing.

### names_for

<a id="method-names_for"></a>

```rust
pub fn names_for(&self, model: &GraphModel, index: i32) -> Vec<String>
```

The `names_for` method returns the intents whose stored color matches one slot.
It reads `ink` of `index`. Each intent id from `model` is kept when its stored color wears that ink. An intent with no stored color is left out.
It does not change `self` or `model`. It returns those names.

### ui

<a id="method-ui"></a>

```rust
pub fn ui(&mut self, ctx: &egui::Context, model: &mut GraphModel) -> Option<i32>
```

The `ui` method paints the chooser. A closed palette paints nothing. A clicked color bar returns that slot.
A test build clears the sample point and the bar point. The window is named Palette, movable, resizable, and not collapsible. Its pivot is the right top. The default place is 16 pixels in from the right and 24 pixels down from the top of the content rect, at 720 by 560, with a minimum width of 640. `seat` true places the window there for this paint and then clears `seat`. `paint` runs inside the window. A test build stores the window rectangle. `open` stays true only when the window stays open and Close was not pressed.
It returns the slot `paint` clicked, or nothing.

### paint

<a id="method-paint"></a>

```rust
fn paint(&mut self, ui: &mut egui::Ui, model: &mut GraphModel, shut: &mut bool) -> Option<i32>
```

The `paint` method paints the slot bars and the color controls.
The minimum width is 640. The left column is 200 wide and scrolls the `shown` slots, each a 190 by 28 bar labeled with the index and the hex. The selected bar is stroked. A click selects that slot, clears `hex_for`, and becomes the returned slot. A test build records the first bar's center. The right column is 400 wide. It paints a 160 by 36 preview of `selected`, then `sliders`, `hex_field`, and `swatches`. Close sets `shut`.
It returns the clicked slot, or nothing when no bar was clicked.

### sliders

<a id="method-sliders"></a>

```rust
fn sliders(&mut self, ui: &mut egui::Ui, model: &mut GraphModel)
```

The `sliders` method paints the red, green, blue, hue, saturation, and brightness sliders.
The red, green, and blue sliders run from 0 through 255 and start from `ink` of `selected`. A change calls `write_rgb` with those three channels. The hue slider runs from 0 through 359. Saturation and brightness run from 0 through 100. They start from `hsb_of` of the ink after any red, green, or blue write. A change to hue, saturation, or brightness calls `write_rgb` only when the red, green, and blue sliders did not change in this call.
It returns nothing.

### write_rgb

<a id="method-write_rgb"></a>

```rust
fn write_rgb(&mut self, model: &mut GraphModel, red: i32, green: i32, blue: i32)
```

The `write_rgb` method stores `red`, `green`, and `blue` on the selected slot.
`chooser_live` false returns without a write. Otherwise each channel is clamped to 0 through 255 and formatted as `#RRGGBB`. `recolor` stores that color on `selected` in `model`. `hex_buf` becomes `ink` of `selected`, and `hex_for` becomes `selected`.
It returns nothing.

### hex_field

<a id="method-hex_field"></a>

```rust
fn hex_field(&mut self, ui: &mut egui::Ui, model: &mut GraphModel)
```

The `hex_field` method paints the hex box for the selected slot.
When `hex_for` is not `selected`, the buffer is replaced with `ink` of `selected` and `hex_for` becomes `selected`. The label is `Hex`. A change while `chooser_live` is true and `normalize` accepts the buffer calls `recolor` and stores the normalized text back in the buffer. A buffer that does not normalize leaves the slot.
It returns nothing.

### swatches

<a id="method-swatches"></a>

```rust
fn swatches(&mut self, ui: &mut egui::Ui, model: &mut GraphModel)
```

The `swatches` method paints the eight sample colors and applies a clicked sample.
The label is `Swatches`. Each sample in `SAMPLES` is a 28 by 28 click target. A test build records the center of `#112233`. A click while `chooser_live` is true calls `recolor` with that sample, then stores `ink` of `selected` in the hex buffer and sets `hex_for` to `selected`. A click while the chooser is not live does not recolor.
It returns nothing.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

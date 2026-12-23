# struct GraphStrip

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::strip**

**Source** `rust/aetheris/aetheris-client/src/graph/strip.rs`

```rust
pub struct GraphStrip
```

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| i32 | [`pub`](#member-pub) |  |
| Option<bool> | [`pub`](#member-pub) |  |
| i32 | [`pub`](#member-pub) |  |
| bool | [`pub`](#member-pub) | The parent fold. Open shows BB1. Folded leaves only the unfold line. |
| bool | [`pub`](#member-pub) | BB2 starts hidden. The mark at the end of BB1 shows it under BB1. |
| Option<egui::Rect> | [`pub`](#member-pub) |  |
| Option<egui::Rect> | [`pub`](#member-pub) |  |
| Option<egui::Rect> | [`pub`](#member-pub) | The parent fold. BB1's first mark, or the unfold mark while the bar is folded. |
| Option<egui::Rect> | [`pub`](#member-pub) | The BB2 fold at the end of BB1. None while the parent bar is folded. |
| Option<String> | [`pub`](#member-pub) |  |
| bool | [`pub`](#member-pub) | The opening ring marks none of the three layout buttons. |
| String | [`pub`](#member-pub) | Digits in the zoom field. A pending edit keeps this text. |
| Option<std::time::Instant> | [`zoom_due`](#member-zoom_due) | When a typed percent is applied. Empty means the field shows the current percent. |
| bool | [`zoom_write`](#member-zoom_write) | A show is writing the field, so that write does not start another wait. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`ui`](#method-ui) | The `ui` method paints the north bar. The north panel keeps the full width. BB1 is the first row. BB2 is the row under it. |
| fn | [`paint_bb1`](#method-paint_bb1) | The `paint_bb1` method paints the first row. |
| fn | [`paint_bb2`](#method-paint_bb2) | The `paint_bb2` method paints the second row. |
| fn | [`sync_zoom_field`](#method-sync_zoom_field) | The `sync_zoom_field` method applies a typed percent whose wait has elapsed, then shows the current digits when no edit is waiting. |
| fn | [`step_zoom`](#method-step_zoom) | The `step_zoom` method steps the percent and writes the digits. |
| fn | [`apply_typed_zoom`](#method-apply_typed_zoom) | The `apply_typed_zoom` method seats the text in the zoom field. |
| fn | [`paint_fast`](#method-paint_fast) | The `paint_fast` method paints the Fast control and the Fast or Deep word. |
| fn | [`paint_fold_line`](#method-paint_fold_line) | The `paint_fold_line` method paints the folded unfold mark and the line beside it. |

## Field Detail

### pub

<a id="member-pub"></a>

```rust
pub page: i32
```

### pub

<a id="member-pub"></a>

```rust
pub fast: Option<bool>
```

### pub

<a id="member-pub"></a>

```rust
pub zoom: i32
```

### pub

<a id="member-pub"></a>

```rust
pub bars_open: bool
```

The parent fold. Open shows BB1. Folded leaves only the unfold line.

### pub

<a id="member-pub"></a>

```rust
pub tools_open: bool
```

BB2 starts hidden. The mark at the end of BB1 shows it under BB1.

### pub

<a id="member-pub"></a>

```rust
pub bb1_rect: Option<egui::Rect>
```

### pub

<a id="member-pub"></a>

```rust
pub bb2_rect: Option<egui::Rect>
```

### pub

<a id="member-pub"></a>

```rust
pub parent_rect: Option<egui::Rect>
```

The parent fold. BB1's first mark, or the unfold mark while the bar is folded.

### pub

<a id="member-pub"></a>

```rust
pub tools_rect: Option<egui::Rect>
```

The BB2 fold at the end of BB1. None while the parent bar is folded.

### pub

<a id="member-pub"></a>

```rust
pub pressed: Option<String>
```

### pub

<a id="member-pub"></a>

```rust
pub layout_quiet: bool
```

The opening ring marks none of the three layout buttons.

### pub

<a id="member-pub"></a>

```rust
pub zoom_text: String
```

Digits in the zoom field. A pending edit keeps this text.

### zoom_due

<a id="member-zoom_due"></a>

```rust
zoom_due: Option<std::time::Instant>
```

When a typed percent is applied. Empty means the field shows the current percent.

### zoom_write

<a id="member-zoom_write"></a>

```rust
zoom_write: bool
```

A show is writing the field, so that write does not start another wait.

## Method Detail

### ui

<a id="method-ui"></a>

```rust
pub fn ui(
    &mut self,
    ui: &mut egui::Ui,
    filter: &str,
    marked: Option<&str>,
    pin_deep: bool,
    reject_deep: bool,
    points: i32,
)
```

The `ui` method paints the north bar. The north panel keeps the full width. BB1 is the first row. BB2 is the row under it.
While the bars are folded, a primary click inside `parent_rect` opens the bars for this pass and remembers that the open came from that click. The four rectangles and `pressed` are then cleared. The frame uses the full available width, no inner margin, item spacing of 4, and button padding of 10 by 4. Open bars paint BB1 through `paint_bb1` with `filter` and `marked`, and paint BB2 when `tools_open` is set. `pin_deep` and `reject_deep` choose the deep red fill. Folded bars paint the unfold line.
`filter` is the filter name. `marked` is `LAYERED`, `FORCE`, or `RADIAL` when that layout button is marked, or nothing. `pin_deep` is true when every still-held selected intent is pinned. `reject_deep` is true when every still-held selected intent is rejected. `points` is the seated size. A size below 8 seats as 8 on this row only.
It does not place the picture. It returns nothing.

### paint_bb1

<a id="method-paint_bb1"></a>

```rust
fn paint_bb1(&mut self, ui: &mut egui::Ui, opened_now: bool, filter: &str, marked: Option<&str>)
```

The `paint_bb1` method paints the first row.
The leading `v` is stored as `parent_rect` and carries the fold sentence. A click on it folds the bars unless `opened_now` is true. A rail follows. Each name in `ROW_A` is visited in order. `PALETTE` paints the Fast control first. `LAYERED`, `FORCE`, and `RADIAL` are skipped when `layout_visible` of `page` is false. A layout name is selected when `marked` is that name. `WHOLE` is selected when `filter` is `WHOLE`. `REICHENBACH` is selected when `filter` is `REICHENBACH`. Each name carries its hover sentence. A click stores the name in `pressed`. A rail follows the names. The trailing mark is `^` when the tools are open and `v` when they are not. A click on that mark toggles `tools_open`, and its rectangle is stored.
`opened_now` keeps a fold click from closing the bars in the same pass. `filter` selects WHOLE or REICHENBACH. `marked` selects one layout button.
It does not change `page` or `filter`. It returns nothing.

### paint_bb2

<a id="method-paint_bb2"></a>

```rust
fn paint_bb2(&mut self, ui: &mut egui::Ui, pin_deep: bool, reject_deep: bool)
```

The `paint_bb2` method paints the second row.
A click on `RESET LAYOUT` stores that name in `pressed`. The zoom unit is the word Zoom, a minus mark, a digit field, and a plus mark. The word and the digits use the same face as the other bar controls. Minus and plus step `zoom` by 25 and write the digits. A typed field waits 800 milliseconds. The bridge is not painted. Each later name in `ROW_B` is painted only while `act_visible` of `page` is true. `PIN` uses the deep fill when `pin_deep` is set. `REJECT` uses the deep fill when `reject_deep` is set. A click stores that name in `pressed`.
`pin_deep` is the deep fill for PIN. `reject_deep` is the deep fill for REJECT.
It does not change `page`. It returns nothing.

### sync_zoom_field

<a id="method-sync_zoom_field"></a>

```rust
fn sync_zoom_field(&mut self, ui: &mut egui::Ui)
```

The `sync_zoom_field` method applies a typed percent whose wait has elapsed, then shows the current digits when no edit is waiting.
A due instant that has passed calls `apply_typed_zoom`. While an edit is still waiting, the field text stays and the pass asks to paint again at that instant. While no edit is waiting, `zoom_text` becomes the digits of `zoom` when those digits differ.
It does not change `page`. It returns nothing.

### step_zoom

<a id="method-step_zoom"></a>

```rust
fn step_zoom(&mut self, delta: i32)
```

The `step_zoom` method steps the percent and writes the digits.
The typed wait is cleared. `zoom` becomes `zoom_step` of the current percent and `delta`. `zoom_text` becomes those digits. The next field write does not start another wait.
`delta` is the percent step, negative to zoom out.
It does not store the percent. It returns nothing.

### apply_typed_zoom

<a id="method-apply_typed_zoom"></a>

```rust
fn apply_typed_zoom(&mut self)
```

The `apply_typed_zoom` method seats the text in the zoom field.
The wait is cleared. Empty text, or text that is not an integer, restores the current digits and leaves `zoom`. Any other text is clamped from 25 through 400, stored in `zoom`, and written back as digits.
It does not change `page`. It returns nothing.

### paint_fast

<a id="method-paint_fast"></a>

```rust
fn paint_fast(&mut self, ui: &mut egui::Ui)
```

The `paint_fast` method paints the Fast control and the Fast or Deep word.
It reads `fast` through `fast_reads_on` and allocates a 36 by 22 click target. When that rectangle is visible it fills a track and a knob. The knob sits on the right in green when the flag is on, and on the left in red when it is off. A click stores the opposite flag. The label then reads `fast` again, so it shows `Fast` or `Deep` after that click.
It does not change `page`. It returns nothing.

### paint_fold_line

<a id="method-paint_fold_line"></a>

```rust
fn paint_fold_line(&mut self, ui: &mut egui::Ui, width: f32)
```

The `paint_fold_line` method paints the folded unfold mark and the line beside it.
The `^` face is stored as `parent_rect`. A click on it sets `bars_open`. The line is `width` minus 48, and at least 8, long. It is drawn through the vertical center in gray.
It does not paint BB1 or BB2. It returns nothing.

## impl Default for GraphStrip

```rust
impl Default for GraphStrip
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

The `default` method returns a strip on the force page with the bars open.
`page` is 12. `fast` is unset. `zoom` is 100. `bars_open` is true. `tools_open` is false. The four rectangles are empty. `pressed` is empty. `layout_quiet` is false. `zoom_text` is `100`. No typed percent is waiting.
It does not paint. It returns that strip.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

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

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`ui`](#method-ui) | The `ui` method paints the north bar. The north panel keeps the full width. BB1 is the first row. BB2 is the row under it. |
| fn | [`paint_bb1`](#method-paint_bb1) | The `paint_bb1` method paints the first row. |
| fn | [`paint_bb2`](#method-paint_bb2) | The `paint_bb2` method paints the second row. |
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

## Method Detail

### ui

<a id="method-ui"></a>

```rust
pub fn ui(&mut self, ui: &mut egui::Ui, filter: &str)
```

The `ui` method paints the north bar. The north panel keeps the full width. BB1 is the first row. BB2 is the row under it.
While the bars are folded, a primary click inside `parent_rect` opens the bars for this pass and remembers that the open came from that click. The four rectangles and `pressed` are then cleared. The frame uses the full available width, no inner margin, item spacing of 4, and button padding of 10 by 4. Open bars paint BB1 through `paint_bb1` with `filter`, and paint BB2 when `tools_open` is set. Folded bars paint the unfold line.
It does not place the picture. It returns nothing.

### paint_bb1

<a id="method-paint_bb1"></a>

```rust
fn paint_bb1(&mut self, ui: &mut egui::Ui, opened_now: bool, filter: &str)
```

The `paint_bb1` method paints the first row.
The leading `v` is stored as `parent_rect`. A click on it folds the bars unless `opened_now` is true. A rail follows. Each name in `ROW_A` is visited in order. `PALETTE` paints the Fast control first. `LAYERED`, `FORCE`, and `RADIAL` are skipped when `layout_visible` of `page` is false. A layout name is selected when `layout_quiet` is false and the name matches the page: `FORCE` on 12, `LAYERED` on 11, `RADIAL` on 13. `WHOLE` is selected when `filter` is `WHOLE`. `REICHENBACH` is selected when `filter` is `REICHENBACH`. Those two names also receive their hover sentences. A click stores the name in `pressed`. A rail follows the names. The trailing mark is `^` when the tools are open and `v` when they are not. A click on that mark toggles `tools_open`, and its rectangle is stored.
It does not change `page` or `filter`. It returns nothing.

### paint_bb2

<a id="method-paint_bb2"></a>

```rust
fn paint_bb2(&mut self, ui: &mut egui::Ui)
```

The `paint_bb2` method paints the second row.
A click on `RESET LAYOUT` stores that name in `pressed`. A click on the minus mark steps `zoom` by -25. The percent is labeled in white. A click on the plus mark steps `zoom` by 25. A rail follows. Each later name in `ROW_B` is painted only while `act_visible` of `page` is true, and a click stores that name in `pressed`.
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
`page` is 12. `fast` is unset. `zoom` is 100. `bars_open` is true. `tools_open` is false. The four rectangles are empty. `pressed` is empty. `layout_quiet` is false.
It does not paint. It returns that strip.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

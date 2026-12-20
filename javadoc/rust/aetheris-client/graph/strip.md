# Module graph::strip

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/strip.rs`

The two-row graph bar. The faces are painted here.
Row A carries the filter, the load, the palette, and the layout names. Row B carries the reset, the zoom marks, and the six acts. A folded parent leaves only the unfold line. ZOOM IN and ZOOM OUT are not on the bar.
This module does not place the picture.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`GraphStrip`](strip/struct.GraphStrip.md) |  |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`BB1_REST`](#constant-bb1_rest) |  |
| const | [`BB2_REST`](#constant-bb2_rest) |  |
| const | [`PRESSED`](#constant-pressed) |  |
| const | [`SELECTED`](#constant-selected) |  |
| const | [`GROUND`](#constant-ground) |  |
| const | [`EDGE_BB1`](#constant-edge_bb1) |  |
| const | [`EDGE_BB2`](#constant-edge_bb2) |  |
| const | [`CORNER`](#constant-corner) | Corner radius of a bar button. |
| const | [`ROW_A`](#constant-row_a) |  |
| const | [`ROW_B`](#constant-row_b) |  |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`layout_visible`](#function-layout_visible) | The `layout_visible` function reports whether `page` shows the layout buttons. |
| fn | [`act_visible`](#function-act_visible) | The `act_visible` function reports whether `page` shows the six acts. |
| fn | [`bridge_visible`](#function-bridge_visible) | The `bridge_visible` function reports whether `page` would show the bridge. |
| fn | [`fast_reads_on`](#function-fast_reads_on) | The `fast_reads_on` function reads the Fast flag. |
| fn | [`zoom_step`](#function-zoom_step) | The `zoom_step` function adds `delta` to `percent` and clamps the result. |
| fn | [`full_row`](#function-full_row) | The `full_row` function paints one horizontal row at `width` and returns its rectangle. |
| fn | [`rail`](#function-rail) | The `rail` function paints one vertical separator. |
| fn | [`face`](#function-face) | The `face` function paints one bar button and returns its response. |

## Constant Detail

### BB1_REST

<a id="constant-bb1_rest"></a>

```rust
pub const BB1_REST: [u8; 3] = [0x7A, 0x44, 0x7A];
```

### BB2_REST

<a id="constant-bb2_rest"></a>

```rust
pub const BB2_REST: [u8; 3] = [0x7A, 0x44, 0x44];
```

### PRESSED

<a id="constant-pressed"></a>

```rust
pub const PRESSED: [u8; 3] = [0x52, 0x2E, 0x2E];
```

### SELECTED

<a id="constant-selected"></a>

```rust
pub const SELECTED: [u8; 3] = [0x54, 0x7A, 0xAA];
```

### GROUND

<a id="constant-ground"></a>

```rust
pub const GROUND: [u8; 3] = [0x44, 0x5E, 0x7C];
```

### EDGE_BB1

<a id="constant-edge_bb1"></a>

```rust
pub const EDGE_BB1: [u8; 3] = [0x7C, 0x2B, 0xFF];
```

### EDGE_BB2

<a id="constant-edge_bb2"></a>

```rust
pub const EDGE_BB2: [u8; 3] = [0xFF, 0x66, 0x00];
```

### CORNER

<a id="constant-corner"></a>

```rust
pub const CORNER: u8 = 6;
```

Corner radius of a bar button.
Swing's corner arc of twelve is the diameter, so this radius is six.
The canvas button uses the same radius. The pad stays ten by four.

### ROW_A

<a id="constant-row_a"></a>

```rust
pub const ROW_A: &[&str] = &[
    "WHOLE",
    "REICHENBACH",
    "MODEL",
    "LOAD",
    "STOP",
    "PALETTE",
    "EVERYTHING",
    "LAYERED",
    "FORCE",
    "RADIAL",
];
```

### ROW_B

<a id="constant-row_b"></a>

```rust
pub const ROW_B: &[&str] = &[
    "RESET LAYOUT",
    "PIN",
    "SPLIT",
    "MERGE",
    "REJECT",
    "PROMOTE",
    "DEMOTE",
];
```

## Function Detail

### layout_visible

<a id="function-layout_visible"></a>

```rust
pub fn layout_visible(page: i32) -> bool
```

The `layout_visible` function reports whether `page` shows the layout buttons.
Pages 10 through 13 return true. Any other `page` returns false.
It does not paint. It returns that flag.

### act_visible

<a id="function-act_visible"></a>

```rust
pub fn act_visible(page: i32) -> bool
```

The `act_visible` function reports whether `page` shows the six acts.
The six acts show on pages 1 through 8 and on pages 10 through 13. Any other `page` returns false.
It does not paint. It returns that flag.

### bridge_visible

<a id="function-bridge_visible"></a>

```rust
pub fn bridge_visible(page: i32) -> bool
```

The `bridge_visible` function reports whether `page` would show the bridge.
It is true only when `page` is a layout page and also a page from 1 through 8. The bridge stays hidden. A page is never both a closer page and a layout page, so the result is false.
It does not paint. It returns that flag.

### fast_reads_on

<a id="function-fast_reads_on"></a>

```rust
pub fn fast_reads_on(stored: Option<bool>) -> bool
```

The `fast_reads_on` function reads the Fast flag.
An unstored Fast flag reads on. `stored` of `None` returns true. `Some` returns the stored bool.
It does not write the flag. It returns that flag.

### zoom_step

<a id="function-zoom_step"></a>

```rust
pub fn zoom_step(percent: i32, delta: i32) -> i32
```

The `zoom_step` function adds `delta` to `percent` and clamps the result.
The sum is clamped to 25 through 400. A sum below 25 becomes 25. A sum above 400 becomes 400.
It does not change `percent`. It returns the clamped percent.

### full_row

<a id="function-full_row"></a>

```rust
fn full_row(ui: &mut egui::Ui, width: f32, add: impl FnOnce(&mut egui::Ui)) -> egui::Rect
```

The `full_row` function paints one horizontal row at `width` and returns its rectangle.
It sets the minimum width, opens a horizontal layout, sets that width again, and calls `add`.
It does not choose the faces. It returns the layout rectangle.

### rail

<a id="function-rail"></a>

```rust
fn rail(ui: &mut egui::Ui)
```

The `rail` function paints one vertical separator.
It allocates an 8 by 18 hover rectangle and draws a 2-pixel gray line through its horizontal center.
It does not take a click. It returns nothing.

### face

<a id="function-face"></a>

```rust
fn face(ui: &mut egui::Ui, label: &str, bb1: bool, selected: bool) -> egui::Response
```

The `face` function paints one bar button and returns its response.
`selected` true fills with `SELECTED`. Otherwise `bb1` true fills with `BB1_REST` and false fills with `BB2_REST`. The edge is `EDGE_BB2` when the button is selected and `label` is `WHOLE` or `REICHENBACH`. Otherwise `bb1` true uses `EDGE_BB1` and false uses `EDGE_BB2`. The button text is white, the corner is `CORNER`, and the stroke is painted inside the laid-out rectangle when that rectangle is visible.
It does not store `pressed`. It returns the button response.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

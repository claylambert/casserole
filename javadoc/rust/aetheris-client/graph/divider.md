# Module graph::divider

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/divider.rs`

The divider between the picture and the inspector.
The bar is eleven pixels wide. Two arrow buttons sit on the body, and a drag on the body moves the share. The upper arrow hides the picture. The lower arrow hides the inspector.
It does not paint the picture and it does not paint the inspector list.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`GraphDivider`](divider/struct.GraphDivider.md) |  |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`BREADTH`](#constant-breadth) |  |
| const | [`DEFAULT_SHARE`](#constant-default_share) |  |
| const | [`ARROW_H`](#constant-arrow_h) |  |
| const | [`ARROW_GAP`](#constant-arrow_gap) |  |
| const | [`ARROW_ROUND`](#constant-arrow_round) |  |
| const | [`ARROW_INSET`](#constant-arrow_inset) |  |
| const | [`FILL`](#constant-fill) |  |
| const | [`EDGE`](#constant-edge) |  |
| const | [`ARROW_FILL`](#constant-arrow_fill) |  |
| const | [`ARROW_HOT`](#constant-arrow_hot) |  |
| const | [`ARROW_EDGE`](#constant-arrow_edge) |  |
| const | [`ARROW_ICON`](#constant-arrow_icon) |  |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`arrow_share`](#function-arrow_share) | The `arrow_share` function returns the next share and the parked share for one arrow. |
| fn | [`per_mille`](#function-per_mille) | The `per_mille` function returns `share` as parts per thousand. |
| fn | [`restore_share`](#function-restore_share) | The `restore_share` function returns the share to bring back from `parked`. |
| fn | [`arrow_zones`](#function-arrow_zones) | The `arrow_zones` function returns the picture arrow and the inspector arrow on `bar`. |
| fn | [`paint_arrow`](#function-paint_arrow) | The `paint_arrow` function paints one arrow button. |

## Constant Detail

### BREADTH

<a id="constant-breadth"></a>

```rust
pub const BREADTH: f32 = 11.0;
```

### DEFAULT_SHARE

<a id="constant-default_share"></a>

```rust
pub const DEFAULT_SHARE: f32 = 0.72;
```

### ARROW_H

<a id="constant-arrow_h"></a>

```rust
const ARROW_H: f32 = 14.0;
```

### ARROW_GAP

<a id="constant-arrow_gap"></a>

```rust
const ARROW_GAP: f32 = 4.0;
```

### ARROW_ROUND

<a id="constant-arrow_round"></a>

```rust
const ARROW_ROUND: f32 = 2.0;
```

### ARROW_INSET

<a id="constant-arrow_inset"></a>

```rust
const ARROW_INSET: f32 = 2.0;
```

### FILL

<a id="constant-fill"></a>

```rust
const FILL: egui::Color32 = egui::Color32::from_rgb(0x3A, 0x3A, 0x3A);
```

### EDGE

<a id="constant-edge"></a>

```rust
const EDGE: egui::Color32 = egui::Color32::from_rgb(0x8A, 0x8A, 0x8A);
```

### ARROW_FILL

<a id="constant-arrow_fill"></a>

```rust
const ARROW_FILL: egui::Color32 = egui::Color32::from_rgb(0x5C, 0x5C, 0x5C);
```

### ARROW_HOT

<a id="constant-arrow_hot"></a>

```rust
const ARROW_HOT: egui::Color32 = egui::Color32::from_rgb(0x6E, 0x6E, 0x6E);
```

### ARROW_EDGE

<a id="constant-arrow_edge"></a>

```rust
const ARROW_EDGE: egui::Color32 = egui::Color32::from_rgb(0x9A, 0x9A, 0x9A);
```

### ARROW_ICON

<a id="constant-arrow_icon"></a>

```rust
const ARROW_ICON: egui::Color32 = egui::Color32::from_rgb(0xDC, 0xDC, 0xDC);
```

## Function Detail

### arrow_share

<a id="function-arrow_share"></a>

```rust
fn arrow_share(share: f32, parked: Option<f32>, hide_picture: bool) -> (f32, Option<f32>)
```

The `arrow_share` function returns the next share and the parked share for one arrow.
`share` is clamped to 0 through 1. `hide_picture` true hides the picture: a share already at 1 restores `parked` and clears it, a share already at 0 stays 0 and keeps `parked`, and any other share becomes 0 and parks the current share. False hides the inspector: a share already at 0 restores `parked` and clears it, a share already at 1 stays 1 and keeps `parked`, and any other share becomes 1 and parks the current share.
It does not change the inputs. It returns that pair.

### per_mille

<a id="function-per_mille"></a>

```rust
pub fn per_mille(share: f32) -> u16
```

The `per_mille` function returns `share` as parts per thousand.
`share` is clamped to 0 through 1, multiplied by 1000, rounded, and clamped to 0 through 1000.
It does not change `share`. It returns that whole number.

### restore_share

<a id="function-restore_share"></a>

```rust
fn restore_share(parked: Option<f32>) -> f32
```

The `restore_share` function returns the share to bring back from `parked`.
A parked value above 0 and below 1 is returned. Any other `parked`, including none, returns `DEFAULT_SHARE`.
It does not change `parked`. It returns that share.

### arrow_zones

<a id="function-arrow_zones"></a>

```rust
fn arrow_zones(bar: egui::Rect) -> (egui::Rect, egui::Rect)
```

The `arrow_zones` function returns the picture arrow and the inspector arrow on `bar`.
Both arrows are `ARROW_H` tall and as wide as `BREADTH` or the bar, whichever is smaller. They are centered on the bar. The picture arrow's center sits above the bar center by half the sum of `ARROW_H` and `ARROW_GAP`. The inspector arrow's center sits the same distance below.
It does not paint. It returns the picture rectangle and then the inspector rectangle.

### paint_arrow

<a id="function-paint_arrow"></a>

```rust
fn paint_arrow(painter: &egui::Painter, rect: egui::Rect, points_left: bool, hot: bool)
```

The `paint_arrow` function paints one arrow button.
`hot` true fills `rect` with the hot color. False fills it with the rest color. The fill is rounded by `ARROW_ROUND` and stroked inside. The triangle is inset by `ARROW_INSET`. `points_left` true points the triangle left. False points it right.
It does not change `rect`. It returns nothing.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

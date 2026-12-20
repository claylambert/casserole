# Module graph::palette

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/palette.rs`

The palette chooser. The list holds one bar for each slot an intent wears.
The list is taken when the chooser opens. A later recolor leaves that list.
A selected bar edits that color.
Nodes that wear the old color take the new color.
A per-user file keeps a slot that differs from the generated color.
Loading that file sets the slot ink. It does not walk the model.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`GraphPalette`](palette/struct.GraphPalette.md) | The slot colors a seal hands to nodes. |
| enum | [`PaletteFile`](palette/enum.PaletteFile.md) |  |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`SAMPLES`](#constant-samples) |  |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`wears`](#function-wears) | The `wears` function reports whether `stored` is the same color as `slot`. |
| fn | [`palette_home`](#function-palette_home) | The `palette_home` function returns the `.casserole` directory for this process. |
| fn | [`palette_path`](#function-palette_path) | The `palette_path` function returns the palette file for `user` under `home`. |
| fn | [`read_palette_file`](#function-read_palette_file) | The `read_palette_file` function reads one palette file. |
| fn | [`parse_slot`](#function-parse_slot) | The `parse_slot` function reads one slot line. |
| fn | [`write_palette_file`](#function-write_palette_file) | The `write_palette_file` function writes `slots` to `path`. |
| fn | [`normalize`](#function-normalize) | The `normalize` function returns `hex` as `#` plus six upper-case hex digits. |
| fn | [`color_of`](#function-color_of) | The `color_of` function returns the paint color of `hex`. |
| fn | [`rgb_of`](#function-rgb_of) | The `rgb_of` function returns the red, green, and blue bytes of `hex`. |
| fn | [`letter_on`](#function-letter_on) | The `letter_on` function returns the letter color that sits on `color`. |
| fn | [`hsb_of`](#function-hsb_of) | The `hsb_of` function returns hue, saturation, and brightness for `hex`. |
| fn | [`hsb_to_rgb`](#function-hsb_to_rgb) | The `hsb_to_rgb` function returns red, green, and blue for `hue`, `sat`, and `bri`. |

## Constant Detail

### SAMPLES

<a id="constant-samples"></a>

```rust
const SAMPLES: [&str; 8] = [
    "#6B93FF", "#E879F9", "#00C853", "#D9F26A", "#A07BFF", "#67E8F9", "#112233", "#ABCDEF",
];
```

## Function Detail

### wears

<a id="function-wears"></a>

```rust
fn wears(stored: &str, slot: &str) -> bool
```

The `wears` function reports whether `stored` is the same color as `slot`.
Equal text, ignoring ASCII case, returns true. Otherwise both strings are normalized, and equal normalized colors return true. A string that does not normalize makes that path false.
It does not change the inputs. It returns that flag.

### palette_home

<a id="function-palette_home"></a>

```rust
fn palette_home() -> Option<std::path::PathBuf>
```

The `palette_home` function returns the `.casserole` directory for this process.
It reads `USERPROFILE`. When that is missing it reads `HOME`. The directory is that path plus `.casserole`. Both missing returns nothing.
It does not create the directory. It returns that path or nothing.

### palette_path

<a id="function-palette_path"></a>

```rust
fn palette_path(home: &std::path::Path, user: &str) -> std::path::PathBuf
```

The `palette_path` function returns the palette file for `user` under `home`.
The file name is `aetheris-palette-` plus `user` plus `.yaml`.
It does not read the file. It returns that path.

### read_palette_file

<a id="function-read_palette_file"></a>

```rust
fn read_palette_file(path: &std::path::Path) -> PaletteFile
```

The `read_palette_file` function reads one palette file.
A path that is not a file returns missing. A file that cannot be read returns blocked. Empty lines and lines that start with `#` are skipped. The first kept line must be `version:` with the rest equal to `1`. Any other version, a second version line, or a slot line before the version returns blocked. `slots:` is skipped. A line `parse_slot` accepts is kept. A line it rejects is skipped. A file that saw version 1 returns ready with those slots. A file that never saw a version returns blocked.
It does not write `path`. It returns that file state.

### parse_slot

<a id="function-parse_slot"></a>

```rust
fn parse_slot(line: &str) -> Option<(i32, String)>
```

The `parse_slot` function reads one slot line.
It splits `line` on the first colon. The left side must be an integer from 0 through 99. The right side is trimmed, and one pair of surrounding quotes is removed. `normalize` must accept the rest.
It does not change `line`. It returns the index and the color, or nothing.

### write_palette_file

<a id="function-write_palette_file"></a>

```rust
fn write_palette_file(path: &std::path::Path, slots: &[(i32, String)]) -> bool
```

The `write_palette_file` function writes `slots` to `path`.
An empty `slots` deletes `path` when it is a file and returns whether the delete worked. An empty `slots` with no file returns true. Otherwise the parent directory is created. A failed create returns false. The body is `version: 1`, then `slots:`, then one `index: "hex"` line for each pair.
It does not change `slots`. It returns whether the write worked.

### normalize

<a id="function-normalize"></a>

```rust
pub fn normalize(hex: &str) -> Option<String>
```

The `normalize` function returns `hex` as `#` plus six upper-case hex digits.
`hex` is trimmed and leading `#` marks are removed. Six ASCII hex digits become `#` plus those digits in upper case. Any other text returns nothing.
It does not change `hex`. It returns that color or nothing.

### color_of

<a id="function-color_of"></a>

```rust
fn color_of(hex: &str) -> egui::Color32
```

The `color_of` function returns the paint color of `hex`.
It reads red, green, and blue from `rgb_of` and builds that color.
It does not change `hex`. It returns that color.

### rgb_of

<a id="function-rgb_of"></a>

```rust
fn rgb_of(hex: &str) -> (u8, u8, u8)
```

The `rgb_of` function returns the red, green, and blue bytes of `hex`.
`normalize` of `hex` that fails returns `0x6B`, `0x93`, `0xFF`. Otherwise the pairs after `#` are read as hex bytes.
It does not change `hex`. It returns those three bytes.

### letter_on

<a id="function-letter_on"></a>

```rust
fn letter_on(color: egui::Color32) -> egui::Color32
```

The `letter_on` function returns the letter color that sits on `color`.
The luma is red times 299, plus green times 587, plus blue times 114. A luma above 150000 returns black. Any other luma returns white.
It does not change `color`. It returns that letter color.

### hsb_of

<a id="function-hsb_of"></a>

```rust
fn hsb_of(hex: &str) -> (f32, f32, f32)
```

The `hsb_of` function returns hue, saturation, and brightness for `hex`.
It reads `rgb_of` and scales each channel by 255. A zero spread has hue 0. Otherwise the hue is the 60-degree sector of the strongest channel, wrapped into 0 through 360. Saturation is 0 when the strongest channel is 0. Otherwise saturation is the spread divided by the strongest channel, then multiplied by 100. Brightness is the strongest channel times 100.
It does not change `hex`. It returns those three numbers.

### hsb_to_rgb

<a id="function-hsb_to_rgb"></a>

```rust
fn hsb_to_rgb(hue: f32, sat: f32, bri: f32) -> [u8; 3]
```

The `hsb_to_rgb` function returns red, green, and blue for `hue`, `sat`, and `bri`.
Saturation and brightness are divided by 100 and clamped to 0 through 1. Hue is wrapped into 0 through 360. The sector picks the chroma pair, the match is added, and each channel is rounded to a byte.
It does not change the inputs. It returns those three bytes.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

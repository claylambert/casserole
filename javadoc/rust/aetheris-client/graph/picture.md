# Module graph::picture

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/picture.rs`

The picture. The field stays in screen pixels. Stones, rings, and seats scale by `geom_of`.
Letters scale by `scale_of`. The orange frame is the portal. The desk paints that border on the view.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`CloseNode`](picture/struct.CloseNode.md) |  |
| struct | [`GraphPicture`](picture/struct.GraphPicture.md) |  |
| struct | [`TurnSeat`](picture/struct.TurnSeat.md) | One canvas turn the tip can name. |
| enum | [`GroundTip`](picture/enum.GroundTip.md) | The empty-ground hint. Idle is the wait. Open is the short show. Spent stays quiet for this rest. |
| struct | [`Stroke`](picture/struct.Stroke.md) | What one frame of the picture pointer did. |
| struct | [`HitMark`](picture/struct.HitMark.md) | One glyph the picture lane posted. The UI thread tests the pointer against this list. |
| struct | [`HitEdge`](picture/struct.HitEdge.md) | One edge the picture lane posted. The ends are layout places. |
| struct | [`FieldLens`](picture/struct.FieldLens.md) | The view the field lane walks. The UI thread copies it. The lane does not borrow the picture. |
| struct | [`CloseSnap`](picture/struct.CloseSnap.md) | A closer-picture place the lane gathered. The drag shifts from this place. |
| enum | [`FieldDraw`](picture/enum.FieldDraw.md) | One painted mark. The lane builds these. The UI thread emits them. |
| struct | [`FieldPlate`](picture/struct.FieldPlate.md) | Marks gathered for one content stamp, at one screen origin. |
| struct | [`FieldAsk`](picture/struct.FieldAsk.md) | One field the picture lane should walk. |
| struct | [`PictureJob`](picture/struct.PictureJob.md) | One measure the picture lane runs. The stamp drops a stale map. |
| struct | [`PictureNote`](picture/struct.PictureNote.md) |  |
| struct | [`PictureLane`](picture/struct.PictureLane.md) |  |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`ORIGIN_X`](#constant-origin_x) |  |
| const | [`ORIGIN_Y`](#constant-origin_y) |  |
| const | [`GROUND`](#constant-ground) |  |
| const | [`FIELD`](#constant-field) |  |
| const | [`FRAME`](#constant-frame) |  |
| const | [`FRAME_RADIUS`](#constant-frame_radius) | Swing arc 16 is the diameter. egui stores the radius. |
| const | [`ZOOM_BASIS`](#constant-zoom_basis) | Displayed 100 paints letters at the size the dial used to call 50. The dial still reads 100. |
| const | [`GEOM_NUM`](#constant-geom_num) | Displayed 100 paints stones, rings, and seats at the size the dial used to call 75. |
| const | [`GEOM_DEN`](#constant-geom_den) |  |
| const | [`LETTER`](#constant-letter) |  |
| const | [`INTENT_LETTER`](#constant-intent_letter) | Intent name, in layout units. Screen points are this times the zoom scale. |
| const | [`MEAT_LETTER`](#constant-meat_letter) | Meat word, in layout units. The stone stays twenty-eight. |
| const | [`SELECT`](#constant-select) |  |
| const | [`JOIN`](#constant-join) |  |
| const | [`RING`](#constant-ring) |  |
| const | [`PALETTE_CAP`](#constant-palette_cap) |  |
| const | [`REFERENT`](#constant-referent) |  |
| const | [`COAST_GAP`](#constant-coast_gap) | Java's coast timer is 32ms. One step is 16 viewport pixels. |
| const | [`COAST_PX`](#constant-coast_px) |  |
| const | [`GROUND_TIP`](#constant-ground_tip) | Empty ground names this move. The words are the hint. |
| const | [`GROUND_TIP_HOLD`](#constant-ground_tip_hold) | The hint stays up this long after the control hover delay, then it closes. |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`scale_of`](#function-scale_of) | Displayed percent over the basis. The letter constants carry the hundred face. |
| fn | [`geom_of`](#function-geom_of) | Stones, rings, and seats. Displayed 100 paints at three quarters of [`scale_of`]. |
| fn | [`screen_of`](#function-screen_of) | Layout units become screen pixels on the geometry scale. |
| fn | [`face_layout`](#function-face_layout) | A letter face in layout units. The painted face stays on [`scale_of`]. |
| fn | [`laid`](#function-laid) | Integer division. A component pixel becomes a layout coordinate on the geometry scale. |
| fn | [`uncomp`](#function-uncomp) | Viewport pixels become layout units, rounded, on the geometry scale. |
| fn | [`slash_pad`](#function-slash_pad) |  |
| fn | [`slash_thick`](#function-slash_thick) |  |
| fn | [`darker`](#function-darker) | Each channel divided by 3. The edge stays. |
| fn | [`edge_wears_an_arrow`](#function-edge_wears_an_arrow) | A graph edge is a plain stroke. The relation ink and the node kind show the direction. |
| fn | [`ring_share`](#function-ring_share) | Band and hole for one intent ring. `diameter` and the floors share one scale. |
| fn | [`stone_corner`](#function-stone_corner) | A meat stone corner. The floor of eight shrinks with the zoom. |
| fn | [`rim_ellipse`](#function-rim_ellipse) | Ellipse rim along the unit vector. |
| fn | [`is_drag`](#function-is_drag) | A drag past Manhattan 3 is a drag. |
| fn | [`chip_size`](#function-chip_size) |  |
| fn | [`intent_diameter`](#function-intent_diameter) |  |
| fn | [`model_stamp`](#function-model_stamp) | A content stamp for one model. A later model drops an older measure. |
| fn | [`arc_point`](#function-arc_point) | Java arcs start at 3 o'clock and run counter-clockwise. |
| fn | [`drag_units`](#function-drag_units) | A screen pixel becomes layout units, rounded. |
| fn | [`place_in_picture`](#function-place_in_picture) | The pointer on this field, in picture space. |
| fn | [`line_tip`](#function-line_tip) | One row of a graph tip. The words do not wrap. |
| fn | [`hover_line`](#function-hover_line) | The hover tip is that same line. |
| fn | [`turn_words`](#function-turn_words) | The turn labels for one intent. |
| fn | [`segment_near`](#function-segment_near) | Distance from a point to a segment, when that distance is inside `limit`. |
| fn | [`seat_of`](#function-seat_of) |  |
| fn | [`layout_xy`](#function-layout_xy) |  |
| fn | [`mix`](#function-mix) |  |
| fn | [`mix_str`](#function-mix_str) |  |
| fn | [`mix_i`](#function-mix_i) |  |
| fn | [`mix_f`](#function-mix_f) |  |
| fn | [`mix_span`](#function-mix_span) |  |
| fn | [`within_margin`](#function-within_margin) | One viewport on each side. A zero clip keeps a zero margin. |
| fn | [`expand_clip`](#function-expand_clip) |  |
| fn | [`portal_holds`](#function-portal_holds) | A glyph or a stroke that meets the portal is in the walk. |
| fn | [`paint_len`](#function-paint_len) |  |
| fn | [`harvest_shapes`](#function-harvest_shapes) |  |
| fn | [`relation_ink`](#function-relation_ink) |  |
| fn | [`palette_span_of`](#function-palette_span_of) | The palette size from `casserole.graph.palette-size`. |
| fn | [`palette_span`](#function-palette_span) | The bundled palette size. The first read wins for this process. |
| fn | [`clamp_span`](#function-clamp_span) |  |
| fn | [`palette_hex`](#function-palette_hex) | One palette color. The first six slots are the ring colors. A later slot rotates by hue. |
| fn | [`hsv_hex`](#function-hsv_hex) |  |
| fn | [`seal_palette`](#function-seal_palette) | Stores the next palette color on each non-mood intent that has none. |
| fn | [`seal_palette_with`](#function-seal_palette_with) | Stores the next palette color. A slot table supplies the color when it holds that index. |
| fn | [`ink_of`](#function-ink_of) |  |
| fn | [`parse_hex`](#function-parse_hex) |  |
| fn | [`lift`](#function-lift) |  |
| fn | [`shade`](#function-shade) |  |
| fn | [`paint_ring`](#function-paint_ring) |  |
| fn | [`paint_stone`](#function-paint_stone) |  |
| fn | [`paint_arc`](#function-paint_arc) |  |
| fn | [`paint_slash`](#function-paint_slash) |  |
| fn | [`with_alpha`](#function-with_alpha) |  |
| fn | [`rgb`](#function-rgb) |  |
| fn | [`push_edge`](#function-push_edge) |  |
| fn | [`gather_hits`](#function-gather_hits) | The hit list for one field. The picture lane builds it. The UI thread reads it. |
| fn | [`gather_field`](#function-gather_field) |  |
| fn | [`push_link`](#function-push_link) |  |
| fn | [`split_view`](#function-split_view) |  |
| fn | [`held_place`](#function-held_place) |  |
| fn | [`along`](#function-along) | The origin shift plus the seat shift. `t` is 0 on `from` and 1 on `to`. |
| fn | [`draw_bounds`](#function-draw_bounds) |  |
| fn | [`emit_field`](#function-emit_field) |  |
| fn | [`emit_moved`](#function-emit_moved) |  |
| fn | [`spawn_picture`](#function-spawn_picture) | The picture thread gathers. The egui thread reads the posted map. |
| fn | [`picture_worker`](#function-picture_worker) |  |

## Constant Detail

### ORIGIN_X

<a id="constant-origin_x"></a>

```rust
pub const ORIGIN_X: f32 = 220.0;
```

### ORIGIN_Y

<a id="constant-origin_y"></a>

```rust
pub const ORIGIN_Y: f32 = 160.0;
```

### GROUND

<a id="constant-ground"></a>

```rust
pub const GROUND: [u8; 3] = [0x0C, 0x0C, 0x0C];
```

### FIELD

<a id="constant-field"></a>

```rust
pub const FIELD: [u8; 3] = [0x12, 0x12, 0x12];
```

### FRAME

<a id="constant-frame"></a>

```rust
pub const FRAME: [u8; 3] = [0xFF, 0x66, 0x00];
```

### FRAME_RADIUS

<a id="constant-frame_radius"></a>

```rust
pub const FRAME_RADIUS: u8 = 8;
```

Swing arc 16 is the diameter. egui stores the radius.

### ZOOM_BASIS

<a id="constant-zoom_basis"></a>

```rust
pub const ZOOM_BASIS: i32 = 200;
```

Displayed 100 paints letters at the size the dial used to call 50. The dial still reads 100.

### GEOM_NUM

<a id="constant-geom_num"></a>

```rust
pub const GEOM_NUM: i32 = 3;
```

Displayed 100 paints stones, rings, and seats at the size the dial used to call 75.
Three over four. Letters stay on [`scale_of`](#function-scale_of).

### GEOM_DEN

<a id="constant-geom_den"></a>

```rust
pub const GEOM_DEN: i32 = 4;
```

### LETTER

<a id="constant-letter"></a>

```rust
pub const LETTER: [u8; 3] = [0xE0, 0xF4, 0xFF];
```

### INTENT_LETTER

<a id="constant-intent_letter"></a>

```rust
const INTENT_LETTER: f32 = 20.0;
```

Intent name, in layout units. Screen points are this times the zoom scale.
The hundred view paints ten points.

### MEAT_LETTER

<a id="constant-meat_letter"></a>

```rust
const MEAT_LETTER: f32 = 16.0;
```

Meat word, in layout units. The stone stays twenty-eight.
The hundred view paints eight points.

### SELECT

<a id="constant-select"></a>

```rust
pub const SELECT: [u8; 3] = [0x00, 0xD7, 0xFF];
```

### JOIN

<a id="constant-join"></a>

```rust
pub const JOIN: [u8; 3] = [0xFF, 0xC1, 0x4D];
```

### RING

<a id="constant-ring"></a>

```rust
const RING: [&str; 6] = [
    "#6B93FF", "#E879F9", "#00C853", "#D9F26A", "#A07BFF", "#67E8F9",
];
```

### PALETTE_CAP

<a id="constant-palette_cap"></a>

```rust
const PALETTE_CAP: i32 = 100;
```

### REFERENT

<a id="constant-referent"></a>

```rust
pub const REFERENT: [u8; 3] = [0xE7, 0xE1, 0xFF];
```

### COAST_GAP

<a id="constant-coast_gap"></a>

```rust
const COAST_GAP: f64 = 0.032;
```

Java's coast timer is 32ms. One step is 16 viewport pixels.

### COAST_PX

<a id="constant-coast_px"></a>

```rust
const COAST_PX: f32 = 16.0;
```

### GROUND_TIP

<a id="constant-ground_tip"></a>

```rust
const GROUND_TIP: &str = "ctrl-drag to move canvas";
```

Empty ground names this move. The words are the hint.

### GROUND_TIP_HOLD

<a id="constant-ground_tip_hold"></a>

```rust
const GROUND_TIP_HOLD: f64 = 1.5;
```

The hint stays up this long after the control hover delay, then it closes.

## Function Detail

### scale_of

<a id="function-scale_of"></a>

```rust
pub fn scale_of(zoom: i32) -> f32
```

Displayed percent over the basis. The letter constants carry the hundred face.

### geom_of

<a id="function-geom_of"></a>

```rust
pub fn geom_of(zoom: i32) -> f32
```

Stones, rings, and seats. Displayed 100 paints at three quarters of [`scale_of`](#function-scale_of).

### screen_of

<a id="function-screen_of"></a>

```rust
pub fn screen_of(layout: i32, zoom: i32) -> i32
```

Layout units become screen pixels on the geometry scale.

### face_layout

<a id="function-face_layout"></a>

```rust
fn face_layout(face: f32) -> f32
```

A letter face in layout units. The painted face stays on [`scale_of`](#function-scale_of).

### laid

<a id="function-laid"></a>

```rust
pub fn laid(pixel: i32, zoom: i32) -> i32
```

Integer division. A component pixel becomes a layout coordinate on the geometry scale.

### uncomp

<a id="function-uncomp"></a>

```rust
pub fn uncomp(pixel: i32, zoom: i32) -> i32
```

Viewport pixels become layout units, rounded, on the geometry scale.

### slash_pad

<a id="function-slash_pad"></a>

```rust
pub fn slash_pad(span: i32) -> i32
```

### slash_thick

<a id="function-slash_thick"></a>

```rust
pub fn slash_thick(span: i32) -> i32
```

### darker

<a id="function-darker"></a>

```rust
pub fn darker(rgb: [u8; 3]) -> [u8; 3]
```

Each channel divided by 3. The edge stays.

### edge_wears_an_arrow

<a id="function-edge_wears_an_arrow"></a>

```rust
pub fn edge_wears_an_arrow() -> bool
```

A graph edge is a plain stroke. The relation ink and the node kind show the direction.

### ring_share

<a id="function-ring_share"></a>

```rust
pub fn ring_share(diameter: f32, pinned: bool, scale: f32) -> (f32, f32)
```

Band and hole for one intent ring. `diameter` and the floors share one scale.
At half zoom the ring keeps the same share of the glyph it has at full size.

### stone_corner

<a id="function-stone_corner"></a>

```rust
pub fn stone_corner(span: f32, scale: f32) -> f32
```

A meat stone corner. The floor of eight shrinks with the zoom.

### rim_ellipse

<a id="function-rim_ellipse"></a>

```rust
pub fn rim_ellipse(rx: f32, ry: f32, ux: f32, uy: f32) -> f32
```

Ellipse rim along the unit vector.

### is_drag

<a id="function-is_drag"></a>

```rust
pub fn is_drag(dx: i32, dy: i32) -> bool
```

A drag past Manhattan 3 is a drag.

### chip_size

<a id="function-chip_size"></a>

```rust
pub fn chip_size() -> (i32, i32)
```

### intent_diameter

<a id="function-intent_diameter"></a>

```rust
pub fn intent_diameter(reach: i32) -> i32
```

### model_stamp

<a id="function-model_stamp"></a>

```rust
pub fn model_stamp(model: &GraphModel) -> u64
```

A content stamp for one model. A later model drops an older measure.

### arc_point

<a id="function-arc_point"></a>

```rust
pub fn arc_point(cx: f32, cy: f32, radius: f32, degrees: f32) -> (f32, f32)
```

Java arcs start at 3 o'clock and run counter-clockwise.
A positive angle moves up the screen, toward smaller y.

### drag_units

<a id="function-drag_units"></a>

```rust
pub fn drag_units(pixel: f32, zoom: i32) -> i32
```

A screen pixel becomes layout units, rounded.

### place_in_picture

<a id="function-place_in_picture"></a>

```rust
fn place_in_picture(ui: &egui::Ui, rect: egui::Rect) -> Option<egui::Pos2>
```

The pointer on this field, in picture space.
A higher layer keeps the press. The bars sit outside the clip.

### line_tip

<a id="function-line_tip"></a>

```rust
pub fn line_tip(ui: &mut egui::Ui, text: &str)
```

One row of a graph tip. The words do not wrap.

### hover_line

<a id="function-hover_line"></a>

```rust
pub fn hover_line(response: egui::Response, text: &str) -> egui::Response
```

The hover tip is that same line.

### turn_words

<a id="function-turn_words"></a>

```rust
fn turn_words(model: &GraphModel, intent: &str, rows: &[TurnSeat]) -> String
```

The turn labels for one intent.
An excluded intent uses the rows marked excluded.
Any other intent uses the rows whose card it cites.
Canvas order is kept. A label is kept once.

### segment_near

<a id="function-segment_near"></a>

```rust
fn segment_near(point: egui::Pos2, start: egui::Pos2, end: egui::Pos2, limit: f32) -> Option<f32>
```

Distance from a point to a segment, when that distance is inside `limit`.

### seat_of

<a id="function-seat_of"></a>

```rust
fn seat_of(seats: &[Seat], id: &str) -> Option<(f32, f32)>
```

### layout_xy

<a id="function-layout_xy"></a>

```rust
fn layout_xy(seats: &[Seat], id: &str) -> (i32, i32)
```

### mix

<a id="function-mix"></a>

```rust
fn mix(hash: u64, value: u64) -> u64
```

### mix_str

<a id="function-mix_str"></a>

```rust
fn mix_str(hash: u64, text: &str) -> u64
```

### mix_i

<a id="function-mix_i"></a>

```rust
fn mix_i(hash: u64, value: i32) -> u64
```

### mix_f

<a id="function-mix_f"></a>

```rust
fn mix_f(hash: u64, value: f32) -> u64
```

### mix_span

<a id="function-mix_span"></a>

```rust
fn mix_span(mut hash: u64, rect: egui::Rect) -> u64
```

### within_margin

<a id="function-within_margin"></a>

```rust
fn within_margin(origin: egui::Rect, clip: egui::Rect, rect: egui::Rect) -> bool
```

One viewport on each side. A zero clip keeps a zero margin.

### expand_clip

<a id="function-expand_clip"></a>

```rust
fn expand_clip(clip: egui::Rect) -> egui::Rect
```

### portal_holds

<a id="function-portal_holds"></a>

```rust
fn portal_holds(clip: egui::Rect, mark: egui::Rect) -> bool
```

A glyph or a stroke that meets the portal is in the walk.

### paint_len

<a id="function-paint_len"></a>

```rust
fn paint_len(painter: &egui::Painter) -> usize
```

### harvest_shapes

<a id="function-harvest_shapes"></a>

```rust
fn harvest_shapes(painter: &egui::Painter, from: usize) -> Vec<egui::Shape>
```

### relation_ink

<a id="function-relation_ink"></a>

```rust
fn relation_ink(relation: &str) -> [u8; 3]
```

### palette_span_of

<a id="function-palette_span_of"></a>

```rust
pub fn palette_span_of(text: &str) -> i32
```

The palette size from `casserole.graph.palette-size`.
A missing size reads 100. A size below 1 reads 1. A size above 100 reads 100.

### palette_span

<a id="function-palette_span"></a>

```rust
pub fn palette_span() -> i32
```

The bundled palette size. The first read wins for this process.

### clamp_span

<a id="function-clamp_span"></a>

```rust
fn clamp_span(size: i64) -> i32
```

### palette_hex

<a id="function-palette_hex"></a>

```rust
pub fn palette_hex(index: i32, span: i32) -> String
```

One palette color. The first six slots are the ring colors. A later slot rotates by hue.

### hsv_hex

<a id="function-hsv_hex"></a>

```rust
fn hsv_hex(at: i32) -> String
```

### seal_palette

<a id="function-seal_palette"></a>

```rust
pub fn seal_palette(model: &mut GraphModel, last: i32, span: i32) -> i32
```

Stores the next palette color on each non-mood intent that has none.
A mood aim stays uncolored. A stored color stays that color.
`last` is the previous index, or -1 when none has been handed out.
The return value is the last index after this pass.

### seal_palette_with

<a id="function-seal_palette_with"></a>

```rust
pub fn seal_palette_with(model: &mut GraphModel, last: i32, span: i32, inks: &[String]) -> i32
```

Stores the next palette color. A slot table supplies the color when it holds that index.
An empty table uses the generated color. A changed slot keeps the color the chooser stored.

### ink_of

<a id="function-ink_of"></a>

```rust
fn ink_of(model: &GraphModel, id: &str) -> [u8; 3]
```

### parse_hex

<a id="function-parse_hex"></a>

```rust
fn parse_hex(text: &str) -> Option<[u8; 3]>
```

### lift

<a id="function-lift"></a>

```rust
fn lift(ink: [u8; 3], amount: f32) -> [u8; 3]
```

### shade

<a id="function-shade"></a>

```rust
fn shade(ink: [u8; 3], keep: f32) -> [u8; 3]
```

### paint_ring

<a id="function-paint_ring"></a>

```rust
fn paint_ring(
    painter: &egui::Painter,
    left: f32,
    top: f32,
    d: f32,
    scale: f32,
    ink: [u8; 3],
    chosen: bool,
    pinned: bool,
    alpha: f32,
)
```

### paint_stone

<a id="function-paint_stone"></a>

```rust
fn paint_stone(painter: &egui::Painter, rect: egui::Rect, ink: [u8; 3], chosen: bool, scale: f32)
```

### paint_arc

<a id="function-paint_arc"></a>

```rust
fn paint_arc(
    painter: &egui::Painter,
    center: egui::Pos2,
    radius: f32,
    start: f32,
    sweep: f32,
    color: egui::Color32,
    width: f32,
)
```

### paint_slash

<a id="function-paint_slash"></a>

```rust
fn paint_slash(painter: &egui::Painter, center: egui::Pos2, w: f32, h: f32, scale: f32)
```

### with_alpha

<a id="function-with_alpha"></a>

```rust
fn with_alpha(color: egui::Color32, alpha: f32) -> egui::Color32
```

### rgb

<a id="function-rgb"></a>

```rust
pub fn rgb(c: [u8; 3]) -> egui::Color32
```

### push_edge

<a id="function-push_edge"></a>

```rust
fn push_edge(edges: &mut Vec<HitEdge>, from: &str, to: &str, a: (f32, f32), b: (f32, f32))
```

### gather_hits

<a id="function-gather_hits"></a>

```rust
fn gather_hits(
    lens: &FieldLens,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
) -> (Vec<HitMark>, Vec<HitEdge>)
```

The hit list for one field. The picture lane builds it. The UI thread reads it.

### gather_field

<a id="function-gather_field"></a>

```rust
fn gather_field(
    lens: &FieldLens,
    rect: egui::Rect,
    clip: egui::Rect,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
) -> Vec<FieldDraw>
```

### push_link

<a id="function-push_link"></a>

```rust
fn push_link(
    draws: &mut Vec<FieldDraw>,
    lens: &FieldLens,
    rect: egui::Rect,
    model: &GraphModel,
    from_id: &str,
    to_id: &str,
    from: (f32, f32),
    to: (f32, f32),
    ink: [u8; 3],
    dotted: bool,
)
```

### split_view

<a id="function-split_view"></a>

```rust
fn split_view(
    draws: Vec<FieldDraw>,
    fallback_rect: egui::Rect,
    fallback_clip: egui::Rect,
) -> (egui::Rect, egui::Rect, Vec<FieldDraw>, bool, Vec<Seat>, Vec<CloseSnap>)
```

### held_place

<a id="function-held_place"></a>

```rust
fn held_place(id: &str, seats: &[Seat], close: &[CloseSnap]) -> Option<(i32, i32)>
```

### along

<a id="function-along"></a>

```rust
fn along<F: Fn(&str) -> egui::Vec2>(origin: egui::Vec2, from: &str, to: &str, t: f32, seat_at: &F) -> egui::Vec2
```

The origin shift plus the seat shift. `t` is 0 on `from` and 1 on `to`.

### draw_bounds

<a id="function-draw_bounds"></a>

```rust
fn draw_bounds<F: Fn(&str) -> egui::Vec2>(draw: &FieldDraw, origin: egui::Vec2, seat_at: &F) -> Option<egui::Rect>
```

### emit_field

<a id="function-emit_field"></a>

```rust
fn emit_field(painter: &egui::Painter, draws: &[FieldDraw])
```

### emit_moved

<a id="function-emit_moved"></a>

```rust
fn emit_moved<F: Fn(&str) -> egui::Vec2>(
    painter: &egui::Painter,
    draws: &[FieldDraw],
    origin: egui::Vec2,
    clip: egui::Rect,
    filter: bool,
    seat_at: &F,
)
```

### spawn_picture

<a id="function-spawn_picture"></a>

```rust
pub(crate) fn spawn_picture() -> PictureLane
```

The picture thread gathers. The egui thread reads the posted map.

### picture_worker

<a id="function-picture_worker"></a>

```rust
fn picture_worker(
    jobs: std::sync::mpsc::Receiver<PictureJob>,
    notes: std::sync::mpsc::Sender<PictureNote>,
)
```

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

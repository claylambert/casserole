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
| enum | [`StoneFace`](picture/enum.StoneFace.md) | The glyph a meat word paints. |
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
| fn | [`scale_of`](#function-scale_of) | The letter scale for one displayed zoom. |
| fn | [`geom_of`](#function-geom_of) | The geometry scale for stones, rings, and seats. |
| fn | [`screen_of`](#function-screen_of) | Layout units become screen pixels on the geometry scale. |
| fn | [`face_layout`](#function-face_layout) | A letter face in layout units, for a hit box. The painted face stays on [`scale_of`]. |
| fn | [`letter_units`](#function-letter_units) | The letter face in layout units for a seated size. |
| fn | [`laid`](#function-laid) | Integer division from a component pixel back to a layout coordinate on the geometry scale. |
| fn | [`uncomp`](#function-uncomp) | Viewport pixels become layout units, rounded, on the geometry scale. |
| fn | [`slash_pad`](#function-slash_pad) | The inset of a rejection slash, in the same units as `span`. |
| fn | [`slash_thick`](#function-slash_thick) | The stroke width of a rejection slash, in the same units as `span`. |
| fn | [`darker`](#function-darker) | A darker copy of one ink. Each channel of `rgb` is divided by 3 with integer division. |
| fn | [`edge_wears_an_arrow`](#function-edge_wears_an_arrow) | Whether a graph edge draws an arrowhead. It takes no parameters. |
| fn | [`ring_share`](#function-ring_share) | Band and hole for one intent ring. `diameter` and the floors share one scale. |
| fn | [`stone_corner`](#function-stone_corner) | A meat-stone corner radius. The floor of eight shrinks with the zoom. |
| fn | [`rim_ellipse`](#function-rim_ellipse) | The ellipse rim along the unit vector. |
| fn | [`is_drag`](#function-is_drag) | Whether a pointer move counts as a drag. |
| fn | [`chip_size`](#function-chip_size) | The fixed chip size. It takes no parameters. |
| fn | [`legible_floor`](#function-legible_floor) | The layout span that paints as 32 screen pixels on the Java picture scale. |
| fn | [`kept_span`](#function-kept_span) | Seventy-nine percent of a lifted span, in integer arithmetic. |
| fn | [`meat_span`](#function-meat_span) | The painted meat span for a tethered word, in layout units. |
| fn | [`intent_diameter`](#function-intent_diameter) | The intent-ring diameter for one reach count. |
| fn | [`model_stamp`](#function-model_stamp) | A content stamp for one model. A later model drops an older measure. |
| fn | [`arc_point`](#function-arc_point) | One point on a Java arc. Java arcs start at 3 o'clock and run counter-clockwise. |
| fn | [`drag_units`](#function-drag_units) | A screen pixel becomes layout units, rounded, on the geometry scale. |
| fn | [`place_in_picture`](#function-place_in_picture) | The pointer on this field, in picture space. |
| fn | [`line_tip`](#function-line_tip) | One row of a graph tip. The words do not wrap. |
| fn | [`hover_line`](#function-hover_line) | The hover tip is that same line. |
| fn | [`turn_words`](#function-turn_words) | The turn labels for one intent. |
| fn | [`segment_near`](#function-segment_near) | Distance from a point to a segment, when that distance is inside `limit`. |
| fn | [`seat_of`](#function-seat_of) | The first layout seat for one id, as floats. |
| fn | [`layout_xy`](#function-layout_xy) | The first layout seat for one id. A missing id is the origin. |
| fn | [`mix`](#function-mix) | One step of a stamp hash. |
| fn | [`mix_str`](#function-mix_str) | A string mixed into a stamp hash. |
| fn | [`mix_i`](#function-mix_i) | An integer mixed into a stamp hash. |
| fn | [`mix_f`](#function-mix_f) | A float mixed into a stamp hash by its bits. |
| fn | [`mix_span`](#function-mix_span) | The width and height of a rectangle mixed into a stamp. The origin is not mixed. |
| fn | [`within_margin`](#function-within_margin) | Whether `rect` starts within one viewport of `origin`. A zero clip keeps a zero margin. |
| fn | [`expand_clip`](#function-expand_clip) | The clip plus one viewport on every side. |
| fn | [`portal_holds`](#function-portal_holds) | A glyph or a stroke that meets the portal is in the walk. |
| fn | [`paint_len`](#function-paint_len) | How many shapes are already on the painter's layer. |
| fn | [`harvest_shapes`](#function-harvest_shapes) | The shapes painted since a count. |
| fn | [`relation_ink`](#function-relation_ink) | The stroke color of one relation name. |
| fn | [`palette_span_of`](#function-palette_span_of) | The palette size from `casserole.graph.palette-size`. |
| fn | [`palette_span`](#function-palette_span) | The bundled palette size. The first read wins for this process. |
| fn | [`clamp_span`](#function-clamp_span) | A palette size forced into 1 through 100. |
| fn | [`palette_hex`](#function-palette_hex) | One palette color. The first six slots are the ring colors. A later slot rotates by hue. |
| fn | [`hsv_hex`](#function-hsv_hex) | One generated palette color from a slot index. |
| fn | [`seal_palette`](#function-seal_palette) | Stores the next palette color on each non-mood intent that has none. |
| fn | [`seal_palette_with`](#function-seal_palette_with) | Stores the next palette color. A slot table supplies the color when it holds that index. |
| fn | [`ink_of`](#function-ink_of) | The ink one node paints with. |
| fn | [`parse_hex`](#function-parse_hex) | A `#RRGGBB` string as three bytes. |
| fn | [`lift`](#function-lift) | A lighter copy of one ink. |
| fn | [`shade`](#function-shade) | A darker copy of one ink, scaled by a keep factor. |
| fn | [`paint_ring`](#function-paint_ring) | One intent ring, with its shadow, its body, its lip, its hole, and its shine. |
| fn | [`shared_surface`](#function-shared_surface) | Whether `word` shares a referent that has two or more surfaces. |
| fn | [`stone_of`](#function-stone_of) | The layout span and the face one meat word paints. |
| fn | [`meat_covers`](#function-meat_covers) | Whether a layout point sits in the painted meat box. |
| fn | [`gradient_at`](#function-gradient_at) | One color on the Java diagonal gradient. |
| fn | [`fill_disc`](#function-fill_disc) | A filled disc whose color follows the diagonal. |
| fn | [`fill_round`](#function-fill_round) | A filled round rectangle whose color follows the diagonal. |
| fn | [`fill_gloss`](#function-fill_gloss) | One gloss ellipse kept inside the round rectangle. |
| fn | [`stone_drop`](#function-stone_drop) | The shadow offset, in screen pixels. |
| fn | [`stone_arc`](#function-stone_arc) | The corner arc of a round stone, in screen pixels. |
| fn | [`paint_plain_oval`](#function-paint_plain_oval) | A plain meat oval. The fill and the stroke use `ink`. |
| fn | [`paint_diamond`](#function-paint_diamond) | The diamond a shared referent wears. |
| fn | [`paint_faceted`](#function-paint_faceted) | The faceted meat stone. `disc` selects the lip. A wide stone selects the gloss. |
| fn | [`painter_arc`](#function-painter_arc) | A circular arc. This name reaches the faceted stone. [`paint_arc`] is the same stroke. |
| fn | [`paint_stone`](#function-paint_stone) | One meat stone. |
| fn | [`paint_arc`](#function-paint_arc) | A circular arc as a polyline. |
| fn | [`paint_slash`](#function-paint_slash) | The rejection slash across one glyph, and the shadow under it. |
| fn | [`with_alpha`](#function-with_alpha) | The same red, green, and blue with a new alpha. |
| fn | [`rgb`](#function-rgb) | Three bytes as an opaque color. |
| fn | [`push_edge`](#function-push_edge) | One posted edge appended to a hit list. |
| fn | [`gather_hits`](#function-gather_hits) | The hit list for one field. The picture lane builds it. The UI thread reads it. |
| fn | [`gather_field`](#function-gather_field) | The paint marks for one field. A glyph outside the portal stays out. |
| fn | [`glyph_rim`](#function-glyph_rim) | How far an edge stands off one node, in screen pixels. |
| fn | [`push_link`](#function-push_link) | One edge trimmed to the glyph rims, appended as one or more line marks. |
| fn | [`split_view`](#function-split_view) | A lane plate split into its view, its held seats, and the marks to paint. |
| fn | [`held_place`](#function-held_place) | The gathered place of one id. The close row wins. |
| fn | [`along`](#function-along) | The origin shift plus the seat shift. `t` is 0 on `from` and 1 on `to`. |
| fn | [`draw_bounds`](#function-draw_bounds) | The screen box of one mark after the origin shift and the seat shift. |
| fn | [`emit_field`](#function-emit_field) | The field marks painted where they were gathered. |
| fn | [`emit_moved`](#function-emit_moved) | The field marks painted with an origin shift and a per-seat shift. |
| fn | [`spawn_picture`](#function-spawn_picture) | The picture thread gathers. The egui thread reads the posted map. |
| fn | [`picture_worker`](#function-picture_worker) | The picture thread. It gathers reach, field marks, and hit lists, then posts one note. |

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

The letter scale for one displayed zoom.
`zoom` below 1 is read as 1. That value is divided by [`ZOOM_BASIS`](#constant-zoom_basis) as a float.
The letter face stays in layout units, and `zoom` is not stored.
Returns the scale that paints letters.

### geom_of

<a id="function-geom_of"></a>

```rust
pub fn geom_of(zoom: i32) -> f32
```

The geometry scale for stones, rings, and seats.
`zoom` is passed to [`scale_of`](#function-scale_of), then multiplied by [`GEOM_NUM`](#constant-geom_num) over [`GEOM_DEN`](#constant-geom_den).
Displayed 100 paints at three quarters of [`scale_of`](#function-scale_of). Letters stay on [`scale_of`](#function-scale_of).
`zoom` is not stored.
Returns that geometry scale.

### screen_of

<a id="function-screen_of"></a>

```rust
pub fn screen_of(layout: i32, zoom: i32) -> i32
```

Layout units become screen pixels on the geometry scale.
`zoom` below 1 is read as 1. `layout` is multiplied by that zoom and by [`GEOM_NUM`](#constant-geom_num), then divided by [`ZOOM_BASIS`](#constant-zoom_basis) times [`GEOM_DEN`](#constant-geom_den), all in integers.
The constants stay, and neither argument is stored.
Returns the truncated screen-pixel count.

### face_layout

<a id="function-face_layout"></a>

```rust
fn face_layout(face: f32) -> f32
```

A letter face in layout units, for a hit box. The painted face stays on [`scale_of`](#function-scale_of).
`face` is multiplied by [`GEOM_DEN`](#constant-geom_den) over [`GEOM_NUM`](#constant-geom_num).
Zoom is not read, and nothing is painted.
Returns that layout face.

### letter_units

<a id="function-letter_units"></a>

```rust
fn letter_units(points: i32) -> f32
```

The letter face in layout units for a seated size.
`points` is passed to `crate::graph::layout::letter_face`. Intent names and meat words share it.
No font is read, and nothing is painted.
Returns that face.

### laid

<a id="function-laid"></a>

```rust
pub fn laid(pixel: i32, zoom: i32) -> i32
```

Integer division from a component pixel back to a layout coordinate on the geometry scale.
`zoom` below 1 is read as 1. `pixel` is multiplied by [`ZOOM_BASIS`](#constant-zoom_basis) times [`GEOM_DEN`](#constant-geom_den), then divided by that zoom times [`GEOM_NUM`](#constant-geom_num).
The constants stay, and neither argument is stored. The remainder is dropped.
Returns the truncated layout coordinate.

### uncomp

<a id="function-uncomp"></a>

```rust
pub fn uncomp(pixel: i32, zoom: i32) -> i32
```

Viewport pixels become layout units, rounded, on the geometry scale.
`zoom` below 1 is read as 1. `pixel` is multiplied by [`ZOOM_BASIS`](#constant-zoom_basis) times [`GEOM_DEN`](#constant-geom_den), divided by that zoom times [`GEOM_NUM`](#constant-geom_num), and rounded.
The constants stay, and neither argument is stored.
Returns the rounded layout coordinate.

### slash_pad

<a id="function-slash_pad"></a>

```rust
pub fn slash_pad(span: i32) -> i32
```

The inset of a rejection slash, in the same units as `span`.
`span` is divided by 6. The result is at least 6.
`span` is not stored.
Returns that pad.

### slash_thick

<a id="function-slash_thick"></a>

```rust
pub fn slash_thick(span: i32) -> i32
```

The stroke width of a rejection slash, in the same units as `span`.
`span` is divided by 8. The result is at least 6.
`span` is not stored.
Returns that thickness.

### darker

<a id="function-darker"></a>

```rust
pub fn darker(rgb: [u8; 3]) -> [u8; 3]
```

A darker copy of one ink. Each channel of `rgb` is divided by 3 with integer division.
The edge width stays. `rgb` itself is not written.
Returns the new red, green, and blue.

### edge_wears_an_arrow

<a id="function-edge_wears_an_arrow"></a>

```rust
pub fn edge_wears_an_arrow() -> bool
```

Whether a graph edge draws an arrowhead. It takes no parameters.
The body returns false, so a graph edge is a plain stroke.
The relation ink and the node kind show the direction. Nothing is painted and no edge is stored.
Returns false.

### ring_share

<a id="function-ring_share"></a>

```rust
pub fn ring_share(diameter: f32, pinned: bool, scale: f32) -> (f32, f32)
```

Band and hole for one intent ring. `diameter` and the floors share one scale.
`scale` below 0.01 is read as 0.01.
A pinned ring sets the band to `diameter` over 12, and at least 3 times `scale`. An unpinned ring sets the band to `diameter` over 3, then raises it to 10 times `scale` when it is thinner than that.
The room for the band is `diameter` over 2 minus 8 times `scale`, and at least 4 times `scale`. A band wider than that room is cut down to the room.
The oval is `diameter` minus the band. The hole is the oval minus the band, and at least 4 times `scale`.
At half zoom the ring keeps the same share of the glyph it has at full size. `diameter`, `pinned`, and `scale` are not stored.
Returns the band and the hole.

### stone_corner

<a id="function-stone_corner"></a>

```rust
pub fn stone_corner(span: f32, scale: f32) -> f32
```

A meat-stone corner radius. The floor of eight shrinks with the zoom.
`scale` below 0.01 is read as 0.01. The corner is `span` over 2, and at least 8 times `scale`.
`span` and `scale` are not stored.
Returns that radius.

### rim_ellipse

<a id="function-rim_ellipse"></a>

```rust
pub fn rim_ellipse(rx: f32, ry: f32, ux: f32, uy: f32) -> f32
```

The ellipse rim along the unit vector.
The denominator is the hypotenuse of `ry` times `ux` and `rx` times `uy`.
When that denominator is below 0.001 the rim is 0. Otherwise the rim is `rx` times `ry` divided by the denominator.
The four arguments are not stored, and nothing is painted.
Returns that rim, or 0 when the direction is too small.

### is_drag

<a id="function-is_drag"></a>

```rust
pub fn is_drag(dx: i32, dy: i32) -> bool
```

Whether a pointer move counts as a drag.
The absolute values of `dx` and `dy` are added. A sum above 3 is a drag.
Neither delta is stored.
Returns true when the Manhattan move is past 3, and false otherwise.

### chip_size

<a id="function-chip_size"></a>

```rust
pub fn chip_size() -> (i32, i32)
```

The fixed chip size. It takes no parameters.
The body does not read the picture and does not store a size.
Returns width 56 and height 32.

### legible_floor

<a id="function-legible_floor"></a>

```rust
pub fn legible_floor(zoom: i32) -> i32
```

The layout span that paints as 32 screen pixels on the Java picture scale.
`zoom` below 1 is read as 1. The span is 32 times [`ZOOM_BASIS`](#constant-zoom_basis), rounded up by `zoom`.
`zoom` is not stored.
Returns that span.

### kept_span

<a id="function-kept_span"></a>

```rust
pub fn kept_span(span: i32) -> i32
```

Seventy-nine percent of a lifted span, in integer arithmetic.
`span` below 1 stays. A positive span stays at least 1.
`span` is not stored.
Returns that span.

### meat_span

<a id="function-meat_span"></a>

```rust
pub fn meat_span(zoom: i32, focused: bool, page: i32) -> (i32, i32)
```

The painted meat span for a tethered word, in layout units.
A closer picture, and any page outside 10 through 13, starts from the chip, 56 by 32.
Pages 10 through 13 on the wide picture start from the circle, 32 by 32.
The smaller side is lifted to [`legible_floor`](#function-legible_floor) when it is below that floor.
Each side then keeps seventy-nine percent.
A square span paints as a disc. Any other span paints as a round rectangle.
`zoom`, `focused`, and `page` are not stored.
Returns the width and the height.

### intent_diameter

<a id="function-intent_diameter"></a>

```rust
pub fn intent_diameter(reach: i32) -> i32
```

The intent-ring diameter for one reach count.
A count below 0 is read as 0. The integer square root of that count is taken.
The diameter is 48 plus 12 times that root. A count of 0 is 48.
`reach` is not stored.
Returns that diameter.

### model_stamp

<a id="function-model_stamp"></a>

```rust
pub fn model_stamp(model: &GraphModel) -> u64
```

A content stamp for one model. A later model drops an older measure.
The hash starts as the intent count of `model`. Each intent id mixes its length and then each byte, by 31. Each held edge then mixes the lengths of its from id, its relation, and its to id.
`model` is not changed.
Returns that hash.

### arc_point

<a id="function-arc_point"></a>

```rust
pub fn arc_point(cx: f32, cy: f32, radius: f32, degrees: f32) -> (f32, f32)
```

One point on a Java arc. Java arcs start at 3 o'clock and run counter-clockwise.
`degrees` is converted to radians. The x coordinate is `cx` plus `radius` times the cosine. The y coordinate is `cy` minus `radius` times the sine, so a positive angle moves up the screen, toward smaller y.
The arguments are not stored, and nothing is painted.
Returns that x and y.

### drag_units

<a id="function-drag_units"></a>

```rust
pub fn drag_units(pixel: f32, zoom: i32) -> i32
```

A screen pixel becomes layout units, rounded, on the geometry scale.
`zoom` below 1 is read as 1. `pixel` is multiplied by [`ZOOM_BASIS`](#constant-zoom_basis) times [`GEOM_DEN`](#constant-geom_den), divided by that zoom times [`GEOM_NUM`](#constant-geom_num), and rounded.
The constants stay, and neither argument is stored.
Returns the rounded layout count.

### place_in_picture

<a id="function-place_in_picture"></a>

```rust
fn place_in_picture(ui: &egui::Ui, rect: egui::Rect) -> Option<egui::Pos2>
```

The pointer on this field, in picture space.
`ui` supplies the latest pointer position. A missing position returns none.
When another layer owns that global point, the function returns none. A higher layer keeps the press.
Otherwise the point is moved through the layer transform when this layer has one.
`rect` is intersected with the clip. The bars sit outside the clip. A point inside that intersection is kept. A point outside is dropped.
The picture is not changed.
Returns the picture-space point, or none.

### line_tip

<a id="function-line_tip"></a>

```rust
pub fn line_tip(ui: &mut egui::Ui, text: &str)
```

One row of a graph tip. The words do not wrap.
`ui` has its wrap mode set to extend. A label of `text` is added with that same extend wrap.
The picture is not changed. There is no returned value.

### hover_line

<a id="function-hover_line"></a>

```rust
pub fn hover_line(response: egui::Response, text: &str) -> egui::Response
```

The hover tip is that same line.
`text` is copied. `response` gains an hover UI that paints the copy through [`line_tip`](#function-line_tip).
The picture is not changed.
Returns that response.

### turn_words

<a id="function-turn_words"></a>

```rust
fn turn_words(model: &GraphModel, intent: &str, rows: &[TurnSeat]) -> String
```

The turn labels for one intent.
When `model` has no `intent`, the result is empty and `rows` are not read.
An excluded intent uses the rows marked excluded. Any other intent uses the rows whose card it cites.
Canvas order is kept. A label is kept once. The kept labels are joined with a comma and a space.
`model` and `rows` are not changed.
Returns that joined list, or an empty string.

### segment_near

<a id="function-segment_near"></a>

```rust
fn segment_near(point: egui::Pos2, start: egui::Pos2, end: egui::Pos2, limit: f32) -> Option<f32>
```

Distance from a point to a segment, when that distance is inside `limit`.
The span from `start` to `end` is measured. A length squared below 1 returns none.
The closest point clamps the projection of `point` onto that span. The distance from `point` to that closest point is kept only when it is within `limit`.
The points are not changed.
Returns that distance, or none.

### seat_of

<a id="function-seat_of"></a>

```rust
fn seat_of(seats: &[Seat], id: &str) -> Option<(f32, f32)>
```

The first layout seat for one id, as floats.
`seats` is searched for `id`. The first match keeps its x and y.
`seats` is not changed. A later row with the same id is left unread.
Returns that place, or none when `id` is missing.

### layout_xy

<a id="function-layout_xy"></a>

```rust
fn layout_xy(seats: &[Seat], id: &str) -> (i32, i32)
```

The first layout seat for one id. A missing id is the origin.
`seats` is searched for `id`. The first match keeps its x and y. No match returns 0 and 0.
`seats` is not changed.
Returns that x and y.

### mix

<a id="function-mix"></a>

```rust
fn mix(hash: u64, value: u64) -> u64
```

One step of a stamp hash.
`hash` is multiplied by 31, wrapping, and `value` is added, wrapping.
Neither argument is stored beyond the result.
Returns the new hash.

### mix_str

<a id="function-mix_str"></a>

```rust
fn mix_str(hash: u64, text: &str) -> u64
```

A string mixed into a stamp hash.
The length of `text` is mixed first. Each byte of `text` is then mixed in order.
`text` is not changed.
Returns the new hash.

### mix_i

<a id="function-mix_i"></a>

```rust
fn mix_i(hash: u64, value: i32) -> u64
```

An integer mixed into a stamp hash.
`value` is read as its unsigned 32-bit pattern and widened, then mixed into `hash`.
`value` is not stored.
Returns the new hash.

### mix_f

<a id="function-mix_f"></a>

```rust
fn mix_f(hash: u64, value: f32) -> u64
```

A float mixed into a stamp hash by its bits.
`value` is converted to its bit pattern and mixed into `hash`.
`value` is not stored.
Returns the new hash.

### mix_span

<a id="function-mix_span"></a>

```rust
fn mix_span(mut hash: u64, rect: egui::Rect) -> u64
```

The width and height of a rectangle mixed into a stamp. The origin is not mixed.
The bit pattern of `rect`'s width is mixed into `hash`, then the bit pattern of its height.
`rect` is not changed.
Returns the new hash.

### within_margin

<a id="function-within_margin"></a>

```rust
fn within_margin(origin: egui::Rect, clip: egui::Rect, rect: egui::Rect) -> bool
```

Whether `rect` starts within one viewport of `origin`. A zero clip keeps a zero margin.
The absolute distance from `origin`'s minimum to `rect`'s minimum is compared with `clip`'s width and height.
None of the rectangles is changed.
Returns true when both axes are inside.

### expand_clip

<a id="function-expand_clip"></a>

```rust
fn expand_clip(clip: egui::Rect) -> egui::Rect
```

The clip plus one viewport on every side.
`clip` is expanded by its own width and its own height, so each edge moves out by one viewport.
`clip` is not changed.
Returns that larger rectangle.

### portal_holds

<a id="function-portal_holds"></a>

```rust
fn portal_holds(clip: egui::Rect, mark: egui::Rect) -> bool
```

A glyph or a stroke that meets the portal is in the walk.
`clip` is tested for an intersection with `mark`. Neither rectangle is changed.
Returns true when they meet.

### paint_len

<a id="function-paint_len"></a>

```rust
fn paint_len(painter: &egui::Painter) -> usize
```

How many shapes are already on the painter's layer.
`painter` is asked for its layer. A missing layer counts as 0. The entries are not removed.
Returns that count.

### harvest_shapes

<a id="function-harvest_shapes"></a>

```rust
fn harvest_shapes(painter: &egui::Painter, from: usize) -> Vec<egui::Shape>
```

The shapes painted since a count.
`painter`'s layer is read. Entries before `from` are skipped. Each later shape is cloned.
A missing layer returns an empty list. The layer is not cleared.
Returns those shapes.

### relation_ink

<a id="function-relation_ink"></a>

```rust
fn relation_ink(relation: &str) -> [u8; 3]
```

The stroke color of one relation name.
`relation` is matched in order. `supports` returns `3D DC 97`. `refines` returns `7A A2 FF`. `contains` returns `F0 A2 02`. `pulls against` returns `FF 5A 7A`. `sits` returns `5C E1 E6`. `heads` returns `C9 8A FF`. `founded` returns `E6 D3 5C`. `parent` returns `FF 8C 42`. `partner` returns `E6 7A C8`.
Any other name, including an empty name, returns `6B 93 FF`.
`relation` is not changed, and nothing is painted.
Returns that red, green, and blue.

### palette_span_of

<a id="function-palette_span_of"></a>

```rust
pub fn palette_span_of(text: &str) -> i32
```

The palette size from `casserole.graph.palette-size`.
`text` is parsed as YAML. A document that does not parse returns 100.
The size is read from casserole, then graph, then palette-size, as an integer. A missing size reads 100.
A size below 1 reads 1. A size above 100 reads 100. The value in between is kept.
`text` is not changed, and no file is written.
Returns that span.

### palette_span

<a id="function-palette_span"></a>

```rust
pub fn palette_span() -> i32
```

The bundled palette size. The first read wins for this process.
It takes no parameters. The first call reads `application.yaml` beside the manifest, under the main resources directory.
A file that reads is parsed as a palette span. A file that does not read returns 100.
Later calls return the stored integer and do not read the file again.
Returns that span.

### clamp_span

<a id="function-clamp_span"></a>

```rust
fn clamp_span(size: i64) -> i32
```

A palette size forced into 1 through 100.
`size` below 1 becomes 1. `size` above the palette cap becomes 100. Any other `size` is kept as a 32-bit integer.
The cap stays. `size` is not stored.
Returns that span.

### palette_hex

<a id="function-palette_hex"></a>

```rust
pub fn palette_hex(index: i32, span: i32) -> String
```

One palette color. The first six slots are the ring colors. A later slot rotates by hue.
`span` is clamped into 1 through 100. `index` is wrapped into that size with a Euclidean remainder, so a negative index stays inside the palette.
An index in the first six slots returns that ring color. A later index returns the generated hue for that slot.
The ring table is not changed.
Returns the hex string, with a leading hash.

### hsv_hex

<a id="function-hsv_hex"></a>

```rust
fn hsv_hex(at: i32) -> String
```

One generated palette color from a slot index.
`at` times 137 is wrapped into 360 degrees. Saturation is 72 and value is 96.
Chroma, the matching secondary, and the sector offset are computed in integers. The sector picks which channel holds chroma and which holds the secondary.
Red, green, and blue are scaled into 0 through 255 and written as two hex digits.
`at` is not stored.
Returns the hex string, with a leading hash.

### seal_palette

<a id="function-seal_palette"></a>

```rust
pub fn seal_palette(model: &mut GraphModel, last: i32, span: i32) -> i32
```

Stores the next palette color on each non-mood intent that has none.
`model`, `last`, and `span` are passed on with an empty ink table, so every new color is generated.
A mood aim stays uncolored. A stored color stays that color.
`last` is the previous index, or -1 when none has been handed out.
Returns the last index after this pass.

### seal_palette_with

<a id="function-seal_palette_with"></a>

```rust
pub fn seal_palette_with(model: &mut GraphModel, last: i32, span: i32, inks: &[String]) -> i32
```

Stores the next palette color. A slot table supplies the color when it holds that index.
`span` is clamped into 1 through 100. The cursor starts at `last`.
Each intent id in `model` is visited in model order. A mood aim is skipped and stays uncolored. An intent that already stores a non-empty color is skipped, and that color stays.
The next index is the cursor plus 1, wrapped into the span. When `inks` holds a non-empty string at that slot, that string is stored. An empty table uses the generated color. A hole in the table uses the generated color as well.
The cursor becomes the wrapped slot. `inks` is not changed.
A changed slot keeps the color the chooser stored, because a later pass skips a non-empty color.
Returns the cursor after the last intent that received a color, or `last` when none did.

### ink_of

<a id="function-ink_of"></a>

```rust
fn ink_of(model: &GraphModel, id: &str) -> [u8; 3]
```

The ink one node paints with.
When `model` excludes `id` or disables `id`, the result is dark gray.
When a mood is live and `id` is a mood aim, the result is the join color.
Otherwise the stored color of `id` is parsed as hex. A missing or unreadable color is the default blue.
`model` is not changed.
Returns that red, green, and blue.

### parse_hex

<a id="function-parse_hex"></a>

```rust
fn parse_hex(text: &str) -> Option<[u8; 3]>
```

A `#RRGGBB` string as three bytes.
`text` is trimmed. One leading hash is removed. A remainder that is not six characters returns none.
The first pair is red, the next pair is green, and the last pair is blue, all in base 16. A pair that is not hex returns none.
`text` is not stored.
Returns those three bytes, or none.

### lift

<a id="function-lift"></a>

```rust
fn lift(ink: [u8; 3], amount: f32) -> [u8; 3]
```

A lighter copy of one ink.
Each channel of `ink` moves toward 255 by `amount`. The sum is rounded and clamped into 0 through 255.
`ink` is not written.
Returns the new red, green, and blue.

### shade

<a id="function-shade"></a>

```rust
fn shade(ink: [u8; 3], keep: f32) -> [u8; 3]
```

A darker copy of one ink, scaled by a keep factor.
Each channel of `ink` is multiplied by `keep`, rounded, and clamped into 0 through 255.
`ink` is not written.
Returns the new red, green, and blue.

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

One intent ring, with its shadow, its body, its lip, its hole, and its shine.
`scale` below 0.01 is read as 0.01. The band and the hole come from the ring share of `d`, `pinned`, and `scale`.
The oval is `d` minus the band, inset inside `left` and `top`. A shadow circle is stroked down and right by 3 and 4 times `scale`, in black. A chosen ring uses a stronger shadow.
The body is 48 arcs. Chosen ink is lifted more and shaded less than an unchosen ink. Each arc blends from the light end toward the dark end by its place on the diagonal, then is stroked at `alpha`.
A dark lip is stroked from 230 degrees for 120 degrees. A gloss lip is stroked from 70 degrees for 120 degrees. The hole is stroked from 70 degrees in black and from 230 degrees in white, each for 120 degrees and two times `scale` wide. A white shine is stroked from 112 degrees for 58 degrees.
When `pinned` is set, a disk of the light ink is filled in the center.
`painter` receives every stroke. The model is not changed. There is no returned value.

### shared_surface

<a id="function-shared_surface"></a>

```rust
fn shared_surface(model: &GraphModel, word: &str) -> bool
```

Whether `word` shares a referent that has two or more surfaces.
A word with no referent returns false. A stored referent with fewer than two surfaces returns false.
`model` is not changed.
Returns true when that referent keeps at least two surfaces.

### stone_of

<a id="function-stone_of"></a>

```rust
fn stone_of(model: &GraphModel, id: &str, zoom: i32, focused: bool, page: i32) -> (i32, i32, StoneFace)
```

The layout span and the face one meat word paints.
A closer picture uses the chip, and a shared referent uses the diamond.
A wide picture uses the circle on pages 10 through 13 and the chip on any other page.
A word with no tether and no word edge uses the plain oval of 16, then the same lift and the same keep.
A square chip or circle paints as a disc. `model` is not changed.
Returns the width, the height, and the face.

### meat_covers

<a id="function-meat_covers"></a>

```rust
fn meat_covers(sx: f32, sy: f32, wide: i32, high: i32, x: f32, y: f32) -> bool
```

Whether a layout point sits in the painted meat box.
The box is centered on `sx` and `sy`. Half of `wide` and half of `high` use integer division.
The right edge and the bottom edge are outside the box.
Returns true when the point is inside.

### gradient_at

<a id="function-gradient_at"></a>

```rust
fn gradient_at(left: f32, top: f32, w: f32, h: f32, x: f32, y: f32, from: [u8; 3], to: [u8; 3], alpha: u8) -> egui::Color32
```

One color on the Java diagonal gradient.
The line runs from the top-left of the box to the bottom-right.
`from` is the light end. `to` is the dark end. `alpha` is the byte.
The mesh color is premultiplied. The arguments are not stored.
Returns that color.

### fill_disc

<a id="function-fill_disc"></a>

```rust
fn fill_disc(painter: &egui::Painter, center: egui::Pos2, radius: f32, left: f32, top: f32, w: f32, h: f32, from: [u8; 3], to: [u8; 3])
```

A filled disc whose color follows the diagonal.
Forty-eight slices meet at `center`. Each rim point takes the gradient at that point.
`painter` receives the mesh. There is no returned value.

### fill_round

<a id="function-fill_round"></a>

```rust
fn fill_round(painter: &egui::Painter, rect: egui::Rect, arc: f32, from: [u8; 3], to: [u8; 3])
```

A filled round rectangle whose color follows the diagonal.
The corner radius is `arc`. The straight core is one quad. Each corner is an eight-step fan.
A side whose straight run is empty is left out. `painter` receives the mesh. There is no returned value.

### fill_gloss

<a id="function-fill_gloss"></a>

```rust
fn fill_gloss(painter: &egui::Painter, ell: egui::Rect, color: egui::Color32, stone: egui::Rect, arc: f32)
```

One gloss ellipse kept inside the round rectangle.
Each one-pixel cell whose center is inside the ellipse and inside the stone adds a quad.
`painter` receives that mesh. An empty overlap adds nothing. There is no returned value.

### stone_drop

<a id="function-stone_drop"></a>

```rust
fn stone_drop(wide: i32, high: i32, scale: f32) -> (f32, f32)
```

The shadow offset, in screen pixels.
A layout side below 12 drops by 1. A wider side drops by 2. A taller side drops by 3.
`scale` turns the layout drop into pixels.
Returns the horizontal drop and the vertical drop.

### stone_arc

<a id="function-stone_arc"></a>

```rust
fn stone_arc(wide: i32, high: i32, scale: f32) -> f32
```

The corner arc of a round stone, in screen pixels.
The layout arc is half the shorter side, and at least 8. It is also capped at that shorter side.
`scale` turns the arc into pixels.
Returns that radius.

### paint_plain_oval

<a id="function-paint_plain_oval"></a>

```rust
fn paint_plain_oval(painter: &egui::Painter, rect: egui::Rect, ink: [u8; 3])
```

A plain meat oval. The fill and the stroke use `ink`.
`painter` receives the ellipse. `rect` is not written. There is no returned value.

### paint_diamond

<a id="function-paint_diamond"></a>

```rust
fn paint_diamond(
    painter: &egui::Painter,
    rect: egui::Rect,
    ink: [u8; 3],
    chosen: bool,
    scale: f32,
    wide: i32,
    high: i32,
)
```

The diamond a shared referent wears.
A shadow sits down and to the right. The body follows the diagonal. The lip is at least two layout units.
`painter` receives the shadow, the body, and the lip. There is no returned value.

### paint_faceted

<a id="function-paint_faceted"></a>

```rust
fn paint_faceted(
    painter: &egui::Painter,
    rect: egui::Rect,
    ink: [u8; 3],
    chosen: bool,
    scale: f32,
    wide: i32,
    high: i32,
    disc: bool,
)
```

The faceted meat stone. `disc` selects the lip. A wide stone selects the gloss.
The shadow is filled first. The body follows the diagonal. The facet is painted on the body.
`painter` receives each mark. There is no returned value.

### painter_arc

<a id="function-painter_arc"></a>

```rust
fn painter_arc(
    painter: &egui::Painter,
    center: egui::Pos2,
    radius: f32,
    start: f32,
    sweep: f32,
    color: egui::Color32,
    width: f32,
)
```

A circular arc. This name reaches the faceted stone. [`paint_arc`](#function-paint_arc) is the same stroke.

### paint_stone

<a id="function-paint_stone"></a>

```rust
fn paint_stone(
    painter: &egui::Painter,
    rect: egui::Rect,
    ink: [u8; 3],
    chosen: bool,
    scale: f32,
    wide: i32,
    high: i32,
    face: StoneFace,
)
```

One meat stone.
A disc and a round rectangle take the Java shadow, the diagonal gradient, and the facet.
A diamond takes the referent mark. An oval takes the plain fill and the plain stroke.
`wide` and `high` are the layout span. `scale` turns a layout unit into screen pixels.
`rect` is that span in screen pixels. `ink` and `rect` are not written. There is no returned value.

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

A circular arc as a polyline.
The step count is the absolute value of `sweep` divided by 4, rounded up, and at least 2.
Points are taken from `start` across `sweep` around `center` at `radius`, including both ends.
`painter` adds one line of those points, stroked in `color` at `width`. The arc is not filled.
The arguments are not stored. There is no returned value.

### paint_slash

<a id="function-paint_slash"></a>

```rust
fn paint_slash(painter: &egui::Painter, center: egui::Pos2, w: f32, h: f32, scale: f32)
```

The rejection slash across one glyph, and the shadow under it.
`scale` below 0.01 is read as 0.01. The span is the smaller of `w` and `h`, divided by `scale` and rounded.
The pad and the thickness come from that span, then return to screen pixels by `scale`.
The slash runs from the inset top-left of the box around `center` to the inset bottom-right.
A black shadow is drawn one `scale` down and right. The slash itself is drawn in the frame color at the same thickness.
`center` is not changed. There is no returned value.

### with_alpha

<a id="function-with_alpha"></a>

```rust
fn with_alpha(color: egui::Color32, alpha: f32) -> egui::Color32
```

The same red, green, and blue with a new alpha.
`alpha` is clamped into 0 through 1 and scaled to a byte. `color` keeps its three channels. The result is unmultiplied.
`color` is not written.
Returns that color.

### rgb

<a id="function-rgb"></a>

```rust
pub fn rgb(c: [u8; 3]) -> egui::Color32
```

Three bytes as an opaque color.
`c` supplies red, green, and blue, in that order. Alpha is left opaque.
`c` is not written.
Returns that color.

### push_edge

<a id="function-push_edge"></a>

```rust
fn push_edge(edges: &mut Vec<HitEdge>, from: &str, to: &str, a: (f32, f32), b: (f32, f32))
```

One posted edge appended to a hit list.
`from` and `to` are copied. `a` is the from place and `b` is the to place, both in layout units.
`edges` gains that row. `a` and `b` are not written. There is no returned value.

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
`lens` places each intent id in `model`. A hidden id is skipped. An intent mark stores the id, the place, a reach of half the diameter plus 5, and meat set false.
Each meat word of each intent is placed the same way. A meat mark stores the word, the place, a reach of 16, and meat set true.
Held edges whose from id is not an intent are posted when both ends place. Each relation target is posted the same way. Each meat word posts its tether and its word edges, once each. A node in `picked` posts an edge to each referent mate.
`model`, `lens`, and `seats` are not changed. Nothing is painted.
Returns the glyph list and the edge list.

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

The paint marks for one field. A glyph outside the portal stays out.
Held edges whose from id is not an intent are kept when both ends place and the segment box meets `clip`. An excluded or disabled end darkens the relation ink. The link is solid.
Each intent then posts its relation targets the same way. Each meat word posts its tether and its word edges, darkened when the far end is excluded or disabled. A node in `picked` posts a dotted referent link in the referent ink.
Each intent whose ring and name meet `clip` adds a ring, a selection oval when `picked` contains it, a slash when the model rejects it, and a label. Excluded ink stays opaque. Quiet ink uses alpha 0.28. Any other ink stays opaque.
Each meat word whose stone and letters meet `clip` adds a stone and a label, in the parent intent's ink. The stone uses the Java span and the Java face. A meat word in `picked` adds a selection oval two screen pixels wide.
No view mark and no held-seat mark are added. `model`, `lens`, and `seats` are not changed. Nothing is painted.
Returns those marks, in that order.

### glyph_rim

<a id="function-glyph_rim"></a>

```rust
fn glyph_rim(lens: &FieldLens, model: &GraphModel, id: &str, ux: f32, uy: f32) -> f32
```

How far an edge stands off one node, in screen pixels.
An intent uses half its diameter, and at least 8, times the geometry scale.
A plain oval stands off nothing. A diamond uses the diamond radius. Any other meat stone uses the ellipse radius.
`ux` and `uy` are the unit direction in layout space. The lens is not changed.
Returns that distance.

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

One edge trimmed to the glyph rims, appended as one or more line marks.
`from` and `to` are mapped through `lens` and `rect`. A span shorter than 1 pixel appends nothing and returns.
The line starts outside the from glyph and stops outside the to glyph. Each rim is half of that id's diameter, and at least 8, times the geometry scale.
When `dotted` is set, the trimmed span is split into steps of about 14 pixels, and at least one step. Odd steps are left out. Each even step stores its own fraction along the span.
When `dotted` is clear, one line is stored from the near rim to the far rim, with fractions 0 and 1.
`ink` is copied. `from_id` and `to_id` are copied. `model` is only read for the diameters. Nothing is painted.
There is no returned value.

### split_view

<a id="function-split_view"></a>

```rust
fn split_view(
    draws: Vec<FieldDraw>,
    fallback_rect: egui::Rect,
    fallback_clip: egui::Rect,
) -> (egui::Rect, egui::Rect, Vec<FieldDraw>, bool, Vec<Seat>, Vec<CloseSnap>)
```

A lane plate split into its view, its held seats, and the marks to paint.
`draws` is walked in order. A view mark replaces the rectangle and the clip and marks the plate as gathered. A held mark replaces the seat list and the close list. Every other mark is kept.
When no view mark is present, `fallback_rect` and `fallback_clip` stay, and the gathered flag stays false. When no held mark is present, the seat list and the close list stay empty.
The fallback rectangles are not written.
Returns the rectangle, the clip, the paint marks, the gathered flag, the seats, and the close rows.

### held_place

<a id="function-held_place"></a>

```rust
fn held_place(id: &str, seats: &[Seat], close: &[CloseSnap]) -> Option<(i32, i32)>
```

The gathered place of one id. The close row wins.
`close` is searched for `id`. A match returns that x and y.
Otherwise `seats` is searched, and the first match is returned.
Neither list is changed.
Returns that place, or none when `id` is in neither list.

### along

<a id="function-along"></a>

```rust
fn along<F: Fn(&str) -> egui::Vec2>(origin: egui::Vec2, from: &str, to: &str, t: f32, seat_at: &F) -> egui::Vec2
```

The origin shift plus the seat shift. `t` is 0 on `from` and 1 on `to`.
`seat_at` is called for `from`. It is called for `to` unless `to` is empty, in which case the far shift is zero.
The result is `origin`, plus the from shift times 1 minus `t`, plus the to shift times `t`.
`origin` is not written. Nothing is painted.
Returns that screen shift.

### draw_bounds

<a id="function-draw_bounds"></a>

```rust
fn draw_bounds<F: Fn(&str) -> egui::Vec2>(draw: &FieldDraw, origin: egui::Vec2, seat_at: &F) -> Option<egui::Rect>
```

The screen box of one mark after the origin shift and the seat shift.
A view mark and a held-seat mark return none.
A line shifts each end by the fraction stored on that end, using `seat_at` for the from id and the to id, then expands the box by 2.
A ring, a selection oval, a slash, a stone, and a label shift by the seat alone. An empty far id keeps the far shift at zero. The label width is its character count, and at least 1, times its size.
`draw` is not changed. Nothing is painted.
Returns that box, or none for a view or a held mark.

### emit_field

<a id="function-emit_field"></a>

```rust
fn emit_field(painter: &egui::Painter, draws: &[FieldDraw])
```

The field marks painted where they were gathered.
`draws` is emitted with a zero origin, an empty clip, no portal filter, and a zero seat shift. Every mark is visited.
`draws` is not changed. There is no returned value.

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

The field marks painted with an origin shift and a per-seat shift.
Each mark in `draws` is visited in order. When `filter` is set, a mark whose shifted box misses `clip` is left out. A view mark and a held mark have no box, so a filter skips them.
A view mark and a held mark paint nothing. A line is stroked two pixels wide, with each end shifted by its fraction. A ring, a selection oval, a slash, a stone, and a label are painted at the seat shift. `seat_at` supplies that shift. An empty far id keeps the far shift at zero.
`origin` is added to every shift. `painter` receives the shapes. `draws` is not changed.
There is no returned value.

### spawn_picture

<a id="function-spawn_picture"></a>

```rust
pub(crate) fn spawn_picture() -> PictureLane
```

The picture thread gathers. The egui thread reads the posted map.
A job channel and a note channel are created. A thread named aetheris-picture is started on the job receiver and the note sender. The join handle is dropped.
Nothing is painted on this thread.
Returns the job sender and the note receiver.

### picture_worker

<a id="function-picture_worker"></a>

```rust
fn picture_worker(
    jobs: std::sync::mpsc::Receiver<PictureJob>,
    notes: std::sync::mpsc::Sender<PictureNote>,
)
```

The picture thread. It gathers reach, field marks, and hit lists, then posts one note.
`jobs` blocks for the next job. Every job already waiting is then drained, and only the newest is kept. An older job is not gathered.
The reach map stores a gathered count for each intent id on that job's model.
When the job carries a field ask, the field is gathered through the ask's lens, on the clip expanded by one viewport. The ask's seats and close rows are inserted as a held mark, and the ask's rectangle and clip are inserted as a view mark, both at the front. The pair keeps the ask's stamp.
When the job carries a field ask, the hit list is gathered and marked ready. A job with no field ask posts empty hit lists and leaves the hit post clear.
The note copies the job epoch and stamp, the reach map, the field pair, and the hit lists. A failed send is ignored. The loop waits for the next job.
A closed job channel ends the thread. The UI is not touched. There is no returned value.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

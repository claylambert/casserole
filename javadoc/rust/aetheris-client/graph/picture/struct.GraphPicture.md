# struct GraphPicture

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::picture**

**Source** `rust/aetheris/aetheris-client/src/graph/picture.rs`

```rust
pub struct GraphPicture
```

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| i32 | [`pub`](#member-pub) |  |
| i32 | [`pub`](#member-pub) |  |
| i32 | [`pub`](#member-pub) |  |
| i32 | [`pub`](#member-pub) | Pulls a node that crossed the top or the left back into the virtual space. |
| i32 | [`pub`](#member-pub) |  |
| i32 | [`pub`](#member-pub) |  |
| i32 | [`pub`](#member-pub) |  |
| i32 | [`pub`](#member-pub) | The canvas may grow. It does not shrink below this pair. |
| i32 | [`pub`](#member-pub) |  |
| Option<String> | [`drag_id`](#member-drag_id) |  |
| bool | [`press_seen`](#member-press_seen) | The press latched the canvas key. An empty glyph stays open until the drag arms. |
| bool | [`canvas_hold`](#member-canvas_hold) | Ctrl or command was down on the press. That hold scrolls the picture. |
| f32 | [`travel`](#member-travel) |  |
| bool | [`armed`](#member-armed) |  |
| Option<String> | [`coast_id`](#member-coast_id) |  |
| i32 | [`coast_left`](#member-coast_left) |  |
| i32 | [`coast_dx`](#member-coast_dx) |  |
| i32 | [`coast_dy`](#member-coast_dy) |  |
| Option<String> | [`close_for`](#member-close_for) | The intent the closer picture is seated on. |
| Vec<CloseNode> | [`close`](#member-close) |  |
| bool | [`frame_held`](#member-frame_held) |  |
| i32 | [`held_pan_x`](#member-held_pan_x) |  |
| i32 | [`held_pan_y`](#member-held_pan_y) |  |
| i32 | [`held_shift_x`](#member-held_shift_x) |  |
| i32 | [`held_shift_y`](#member-held_shift_y) |  |
| i32 | [`held_grown_wide`](#member-held_grown_wide) |  |
| i32 | [`held_grown_high`](#member-held_grown_high) |  |
| egui::Vec2 | [`held_offset`](#member-held_offset) |  |
| bool | [`held_offset_set`](#member-held_offset_set) |  |
| Vec<TurnSeat> | [`turns`](#member-turns) | Canvas turns for the intent tip. The shell seats them before each paint. |
| std::collections::HashMap<String | [`reach`](#member-reach) | Diameters the picture lane posted. Empty until that post. |
| > | [`i32`](#member-i32) |  |
| u64 | [`reach_stamp`](#member-reach_stamp) |  |
| u64 | [`keep_stamp`](#member-keep_stamp) | Shapes from the last walk. A quiet show paints these. |
| Option<Vec<egui::Shape>> | [`keep_shapes`](#member-keep_shapes) |  |
| u64 | [`paint_walks`](#member-paint_walks) | Walks that called `paint_nodes`. A quiet show leaves this still. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`glyph_span`](#method-glyph_span) | The posted diameter. A meat word stays 28. The paint thread does not gather. |
| fn | [`diameter_of`](#method-diameter_of) | The diameter the picture uses for one id. |
| fn | [`reach_stamp`](#method-reach_stamp) | The stamp of the posted reach. Zero is the empty picture. |
| fn | [`store_reach`](#method-store_reach) | The picture lane stores one generation. |
| fn | [`seat_turns`](#method-seat_turns) | The shell seats the canvas turns before the picture paints. |
| fn | [`node_settling`](#method-node_settling) | A node drag or its coast is still moving. The seat write waits until this is false. |
| fn | [`stop_coast`](#method-stop_coast) |  |
| fn | [`hold_frame`](#method-hold_frame) | The first double-click remembers the zoomed-out frame. A later one keeps it. |
| fn | [`restore_frame`](#method-restore_frame) | The frame from before the double-click. The zoom stays. |
| fn | [`drop_frame`](#method-drop_frame) | A reset forgets the held frame and the close ring. |
| fn | [`drop_cluster`](#method-drop_cluster) |  |
| fn | [`close_xy`](#method-close_xy) | The seat the closer picture draws. Empty when the wide picture is open. |
| fn | [`place_close`](#method-place_close) | The opening ring. The same focus keeps the seats already written. |
| fn | [`shift_close`](#method-shift_close) | A drag in the closer picture. The stored layout seat stays. |
| fn | [`seat_focus`](#method-seat_focus) | A layout choice on the closer picture. The focused intent stays at the anchor. |
| fn | [`put_close`](#method-put_close) |  |
| fn | [`draw_at`](#method-draw_at) | A shown node. The close ring wins. The stored seat is the wide picture. |
| fn | [`intent_at`](#method-intent_at) | The intent under the pointer. The disk and the painted name. A meat word is not an intent. |
| fn | [`spot`](#method-spot) |  |
| fn | [`screen_spot`](#method-screen_spot) | The node center in component pixels. The zoom basis divides the layout spot. |
| fn | [`fit_canvas`](#method-fit_canvas) | The canvas is at least the viewport and at least the seats. It does not shrink below the grown size. |
| fn | [`reveal`](#method-reveal) | Keeps the dragged node inside the viewport. |
| fn | [`ui`](#method-ui) | Draws the field in screen pixels, then the node layer at `zoom / ZOOM_BASIS`. |
| fn | [`canvas_at`](#method-canvas_at) | The pointer, as a layout place on this canvas. The origin and the pan leave the seat. |
| fn | [`sample_glyph`](#method-sample_glyph) | The press point, then the interaction point. The press point is where the button went down. |
| fn | [`hot_square`](#method-hot_square) |  |
| fn | [`claim_glyph`](#method-claim_glyph) | Each painted disk and meat stone is its own drag target. |
| fn | [`hit`](#method-hit) |  |
| fn | [`node_tip`](#method-node_tip) | The intent or the meat word under the pointer. A painted edge is not this tip. |
| fn | [`tip_node`](#method-tip_node) | A hover names the node. Empty ground shows the drop sentence. A drag leaves the tip down. |
| fn | [`hover_label`](#method-hover_label) | The words under the pointer. |
| fn | [`edge_hit`](#method-edge_hit) | A painted edge is a drawn pixel. The nearer node takes that press. |
| fn | [`intent_name_hits`](#method-intent_name_hits) | The letters are drawn left-top at the seat, eight units right and eight up. |
| fn | [`meat_letter_hits`](#method-meat_letter_hits) | The meat letters sit eighteen units right and four down from the stone. |
| fn | [`field_stamp`](#method-field_stamp) | The stamp of one painted field. A later show with the same stamp paints the keep. |
| fn | [`paint_nodes`](#method-paint_nodes) |  |
| fn | [`intent_mark`](#method-intent_mark) | The intent ring and its name. A miss on both leaves the glyph out of the walk. |
| fn | [`meat_mark`](#method-meat_mark) | The meat stone and its letters. |
| fn | [`segment_mark`](#method-segment_mark) | The segment box. A stroke that misses the portal stays out of the walk. |
| fn | [`map`](#method-map) |  |
| fn | [`paint_link`](#method-paint_link) |  |

## Field Detail

### pub

<a id="member-pub"></a>

```rust
pub zoom: i32
```

### pub

<a id="member-pub"></a>

```rust
pub pan_x: i32
```

### pub

<a id="member-pub"></a>

```rust
pub pan_y: i32
```

### pub

<a id="member-pub"></a>

```rust
pub shift_x: i32
```

Pulls a node that crossed the top or the left back into the virtual space.

### pub

<a id="member-pub"></a>

```rust
pub shift_y: i32
```

### pub

<a id="member-pub"></a>

```rust
pub canvas_wide: i32
```

### pub

<a id="member-pub"></a>

```rust
pub canvas_high: i32
```

### pub

<a id="member-pub"></a>

```rust
pub grown_wide: i32
```

The canvas may grow. It does not shrink below this pair.

### pub

<a id="member-pub"></a>

```rust
pub grown_high: i32
```

### drag_id

<a id="member-drag_id"></a>

```rust
drag_id: Option<String>
```

### press_seen

<a id="member-press_seen"></a>

```rust
press_seen: bool
```

The press latched the canvas key. An empty glyph stays open until the drag arms.

### canvas_hold

<a id="member-canvas_hold"></a>

```rust
canvas_hold: bool
```

Ctrl or command was down on the press. That hold scrolls the picture.

### travel

<a id="member-travel"></a>

```rust
travel: f32
```

### armed

<a id="member-armed"></a>

```rust
armed: bool
```

### coast_id

<a id="member-coast_id"></a>

```rust
coast_id: Option<String>
```

### coast_left

<a id="member-coast_left"></a>

```rust
coast_left: i32
```

### coast_dx

<a id="member-coast_dx"></a>

```rust
coast_dx: i32
```

### coast_dy

<a id="member-coast_dy"></a>

```rust
coast_dy: i32
```

### close_for

<a id="member-close_for"></a>

```rust
close_for: Option<String>
```

The intent the closer picture is seated on.

### close

<a id="member-close"></a>

```rust
close: Vec<CloseNode>
```

### frame_held

<a id="member-frame_held"></a>

```rust
frame_held: bool
```

### held_pan_x

<a id="member-held_pan_x"></a>

```rust
held_pan_x: i32
```

### held_pan_y

<a id="member-held_pan_y"></a>

```rust
held_pan_y: i32
```

### held_shift_x

<a id="member-held_shift_x"></a>

```rust
held_shift_x: i32
```

### held_shift_y

<a id="member-held_shift_y"></a>

```rust
held_shift_y: i32
```

### held_grown_wide

<a id="member-held_grown_wide"></a>

```rust
held_grown_wide: i32
```

### held_grown_high

<a id="member-held_grown_high"></a>

```rust
held_grown_high: i32
```

### held_offset

<a id="member-held_offset"></a>

```rust
held_offset: egui::Vec2
```

### held_offset_set

<a id="member-held_offset_set"></a>

```rust
held_offset_set: bool
```

### turns

<a id="member-turns"></a>

```rust
turns: Vec<TurnSeat>
```

Canvas turns for the intent tip. The shell seats them before each paint.

### reach

<a id="member-reach"></a>

```rust
reach: std::collections::HashMap<String
```

Diameters the picture lane posted. Empty until that post.

### i32

<a id="member-i32"></a>

```rust
i32>
```

### reach_stamp

<a id="member-reach_stamp"></a>

```rust
reach_stamp: u64
```

### keep_stamp

<a id="member-keep_stamp"></a>

```rust
keep_stamp: u64
```

Shapes from the last walk. A quiet show paints these.

### keep_shapes

<a id="member-keep_shapes"></a>

```rust
keep_shapes: Option<Vec<egui::Shape>>
```

### paint_walks

<a id="member-paint_walks"></a>

```rust
paint_walks: u64
```

Walks that called `paint_nodes`. A quiet show leaves this still.

## Method Detail

### glyph_span

<a id="method-glyph_span"></a>

```rust
fn glyph_span(&self, model: &GraphModel, id: &str) -> i32
```

The posted diameter. A meat word stays 28. The paint thread does not gather.

### diameter_of

<a id="method-diameter_of"></a>

```rust
pub(crate) fn diameter_of(&self, model: &GraphModel, id: &str) -> i32
```

The diameter the picture uses for one id.

### reach_stamp

<a id="method-reach_stamp"></a>

```rust
pub(crate) fn reach_stamp(&self) -> u64
```

The stamp of the posted reach. Zero is the empty picture.

### store_reach

<a id="method-store_reach"></a>

```rust
pub(crate) fn store_reach(&mut self, reach: std::collections::HashMap<String, i32>, stamp: u64)
```

The picture lane stores one generation.

### seat_turns

<a id="method-seat_turns"></a>

```rust
pub fn seat_turns(&mut self, rows: &[TurnSeat])
```

The shell seats the canvas turns before the picture paints.
An empty roster still leaves the turns key on an intent tip.

### node_settling

<a id="method-node_settling"></a>

```rust
pub fn node_settling(&self) -> bool
```

A node drag or its coast is still moving. The seat write waits until this is false.

### stop_coast

<a id="method-stop_coast"></a>

```rust
pub fn stop_coast(&mut self)
```

### hold_frame

<a id="method-hold_frame"></a>

```rust
pub fn hold_frame(&mut self, offset: egui::Vec2)
```

The first double-click remembers the zoomed-out frame. A later one keeps it.

### restore_frame

<a id="method-restore_frame"></a>

```rust
pub fn restore_frame(&mut self) -> Option<egui::Vec2>
```

The frame from before the double-click. The zoom stays.

### drop_frame

<a id="method-drop_frame"></a>

```rust
pub fn drop_frame(&mut self)
```

A reset forgets the held frame and the close ring.

### drop_cluster

<a id="method-drop_cluster"></a>

```rust
pub fn drop_cluster(&mut self)
```

### close_xy

<a id="method-close_xy"></a>

```rust
pub fn close_xy(&self, id: &str) -> Option<(i32, i32)>
```

The seat the closer picture draws. Empty when the wide picture is open.

### place_close

<a id="method-place_close"></a>

```rust
pub fn place_close(&mut self, model: &GraphModel, seats: &[Seat], focus: &str)
```

The opening ring. The same focus keeps the seats already written.

### shift_close

<a id="method-shift_close"></a>

```rust
pub fn shift_close(&mut self, seats: &[Seat], id: &str, dx: i32, dy: i32)
```

A drag in the closer picture. The stored layout seat stays.

### seat_focus

<a id="method-seat_focus"></a>

```rust
pub fn seat_focus(&mut self, placed: &[Seat], dx: i32, dy: i32)
```

A layout choice on the closer picture. The focused intent stays at the anchor.

### put_close

<a id="method-put_close"></a>

```rust
fn put_close(&mut self, id: &str, x: i32, y: i32, held: bool)
```

### draw_at

<a id="method-draw_at"></a>

```rust
fn draw_at(&self, model: &GraphModel, seats: &[Seat], id: &str) -> Option<(f32, f32)>
```

A shown node. The close ring wins. The stored seat is the wide picture.

### intent_at

<a id="method-intent_at"></a>

```rust
fn intent_at(
    &self,
    rect: egui::Rect,
    pos: egui::Pos2,
    model: &GraphModel,
    seats: &[Seat],
) -> Option<String>
```

The intent under the pointer. The disk and the painted name. A meat word is not an intent.

### spot

<a id="method-spot"></a>

```rust
pub fn spot(&self, seat_x: i32, seat_y: i32) -> (f32, f32)
```

### screen_spot

<a id="method-screen_spot"></a>

```rust
pub fn screen_spot(&self, seat_x: i32, seat_y: i32) -> (f32, f32)
```

The node center in component pixels. The zoom basis divides the layout spot.

### fit_canvas

<a id="method-fit_canvas"></a>

```rust
pub fn fit_canvas(&mut self, model: &GraphModel, seats: &[Seat], view: egui::Vec2)
```

The canvas is at least the viewport and at least the seats. It does not shrink below the grown size.
A seat above or left of the margin grows the shift, so the virtual space includes that drag.

### reveal

<a id="method-reveal"></a>

```rust
pub fn reveal(
    &mut self,
    before: (f32, f32),
    after: (f32, f32),
    offset: egui::Vec2,
    view: egui::Vec2,
) -> egui::Vec2
```

Keeps the dragged node inside the viewport.
A move that crosses the edge scrolls that axis.
A margin that grows keeps the same screen seat.
`before` is the screen spot after the nudge and before this fit. `after` is the screen spot after the fit.

### ui

<a id="method-ui"></a>

```rust
pub fn ui(&mut self, ui: &mut egui::Ui, model: &GraphModel, seats: &[Seat], picked: &[String]) -> Stroke
```

Draws the field in screen pixels, then the node layer at `zoom / ZOOM_BASIS`.
The orange frame is not this canvas. The desk paints it on the view.

### canvas_at

<a id="method-canvas_at"></a>

```rust
fn canvas_at(&self, rect: egui::Rect, pos: egui::Pos2) -> (i32, i32)
```

The pointer, as a layout place on this canvas. The origin and the pan leave the seat.

### sample_glyph

<a id="method-sample_glyph"></a>

```rust
fn sample_glyph(
    &self,
    ui: &egui::Ui,
    response: &egui::Response,
    rect: egui::Rect,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
) -> Option<String>
```

The press point, then the interaction point. The press point is where the button went down.

### hot_square

<a id="method-hot_square"></a>

```rust
fn hot_square(&self, rect: egui::Rect, x: f32, y: f32, half_layout: f32) -> egui::Rect
```

### claim_glyph

<a id="method-claim_glyph"></a>

```rust
fn claim_glyph(
    &self,
    ui: &egui::Ui,
    rect: egui::Rect,
    model: &GraphModel,
    seats: &[Seat],
) -> Option<(String, egui::Response)>
```

Each painted disk and meat stone is its own drag target.
A larger disk is registered first, so a smaller one on top keeps the pointer.

### hit

<a id="method-hit"></a>

```rust
fn hit(
    &self,
    rect: egui::Rect,
    pos: egui::Pos2,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
) -> Option<String>
```

### node_tip

<a id="method-node_tip"></a>

```rust
fn node_tip(&self, rect: egui::Rect, pos: egui::Pos2, model: &GraphModel, seats: &[Seat]) -> Option<String>
```

The intent or the meat word under the pointer. A painted edge is not this tip.

### tip_node

<a id="method-tip_node"></a>

```rust
fn tip_node(&self, ui: &mut egui::Ui, rect: egui::Rect, model: &GraphModel, seats: &[Seat])
```

A hover names the node. Empty ground shows the drop sentence. A drag leaves the tip down.
An intent adds the row turns:. Each row stays on one line. The words do not wrap.

### hover_label

<a id="method-hover_label"></a>

```rust
fn hover_label(&self, rect: egui::Rect, pos: egui::Pos2, model: &GraphModel, seats: &[Seat]) -> String
```

The words under the pointer.
An intent names itself, then the row turns:.
A meat word names itself. Empty ground names the drop.

### edge_hit

<a id="method-edge_hit"></a>

```rust
fn edge_hit(
    &self,
    rect: egui::Rect,
    pos: egui::Pos2,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
) -> Option<String>
```

A painted edge is a drawn pixel. The nearer node takes that press.
A pixel with no graph mark stays empty, and the picture pans.

### intent_name_hits

<a id="method-intent_name_hits"></a>

```rust
fn intent_name_hits(sx: f32, sy: f32, id: &str, x: f32, y: f32) -> bool
```

The letters are drawn left-top at the seat, eight units right and eight up.
The face is forty layout units. The box is the painted name.
A press there belongs to the intent.

### meat_letter_hits

<a id="method-meat_letter_hits"></a>

```rust
fn meat_letter_hits(wx: f32, wy: f32, word: &str, x: f32, y: f32) -> bool
```

The meat letters sit eighteen units right and four down from the stone.
The face is thirty-two layout units. The box covers those letters, including one extra em.

### field_stamp

<a id="method-field_stamp"></a>

```rust
fn field_stamp(
    &self,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
    rect: egui::Rect,
    clip: egui::Rect,
) -> u64
```

The stamp of one painted field. A later show with the same stamp paints the keep.

### paint_nodes

<a id="method-paint_nodes"></a>

```rust
fn paint_nodes(&self, painter: &egui::Painter, rect: egui::Rect, model: &GraphModel, seats: &[Seat], picked: &[String])
```

### intent_mark

<a id="method-intent_mark"></a>

```rust
fn intent_mark(&self, rect: egui::Rect, x: f32, y: f32, span: f32, label: &str) -> egui::Rect
```

The intent ring and its name. A miss on both leaves the glyph out of the walk.

### meat_mark

<a id="method-meat_mark"></a>

```rust
fn meat_mark(&self, rect: egui::Rect, x: f32, y: f32, label: &str) -> egui::Rect
```

The meat stone and its letters.

### segment_mark

<a id="method-segment_mark"></a>

```rust
fn segment_mark(&self, rect: egui::Rect, from: (f32, f32), to: (f32, f32)) -> egui::Rect
```

The segment box. A stroke that misses the portal stays out of the walk.

### map

<a id="method-map"></a>

```rust
fn map(&self, rect: egui::Rect, x: f32, y: f32) -> egui::Pos2
```

### paint_link

<a id="method-paint_link"></a>

```rust
fn paint_link(
    &self,
    painter: &egui::Painter,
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

## impl Default for GraphPicture

```rust
impl Default for GraphPicture
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

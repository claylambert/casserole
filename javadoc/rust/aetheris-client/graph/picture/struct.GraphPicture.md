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
| f64 | [`coast_at`](#member-coast_at) | The last coast step, in seconds. Zero means the timer is not running. |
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
| egui::Pos2 | [`keep_at`](#member-keep_at) | Screen origin those shapes were painted at. A moved origin is not quiet. |
| Option<Vec<egui::Shape>> | [`keep_shapes`](#member-keep_shapes) |  |
| u64 | [`paint_walks`](#member-paint_walks) | Walks that called `paint_nodes`. A quiet show leaves this still. |
| bool | [`defer_field`](#member-defer_field) | The UI thread replays the last plate until the field lane posts. |
| u64 | [`field_asked`](#member-field_asked) |  |
| bool | [`content_ask`](#member-content_ask) | The outstanding ask is a field change. A view move leaves this clear. |
| bool | [`view_open`](#member-view_open) | A view ask is in flight. The next pixel inside its margin does not ask again. |
| egui::Rect | [`asked_rect`](#member-asked_rect) |  |
| egui::Rect | [`asked_clip`](#member-asked_clip) |  |
| Option<FieldAsk> | [`field_ask`](#member-field_ask) |  |
| Option<FieldPlate> | [`field_plate`](#member-field_plate) |  |
| GroundTip | [`ground_tip`](#member-ground_tip) | The empty-ground hint for this rest of the pointer. |
| bool | [`reichenbach`](#member-reichenbach) | REICHENBACH is the lens. The picture draws the lost ring. The model stays. |
| Vec<String> | [`allowed`](#member-allowed) | Ids the host allowed. A missing id wears the lost ring on that lens. |
| Option<u64> | [`fit_key`](#member-fit_key) | The last fit inputs. The same picture skips the seat walk. |
| Vec<HitMark> | [`hits`](#member-hits) | Glyphs the picture lane posted. The UI thread reads this list. |
| Vec<HitEdge> | [`hit_edges`](#member-hit_edges) | Edges the picture lane posted. The UI thread reads this list. |
| bool | [`hit_ready`](#member-hit_ready) | True after a hit list has landed. An empty list is a real post. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`glyph_span`](#method-glyph_span) | The posted diameter. A meat word stays 28. The paint thread does not gather. |
| fn | [`diameter_of`](#method-diameter_of) | The diameter the picture uses for one id. |
| fn | [`reach_stamp`](#method-reach_stamp) | The stamp of the posted reach. Zero is the empty picture. |
| fn | [`store_reach`](#method-store_reach) | The picture lane stores one generation. |
| fn | [`seat_turns`](#method-seat_turns) | The shell seats the canvas turns before the picture paints. |
| fn | [`node_settling`](#method-node_settling) | A node drag or its coast is still moving. The seat write waits until this is false. |
| fn | [`stop_coast`](#method-stop_coast) | Java `stopCoast` zeros the coast and stops the timer. The drag identity stays. |
| fn | [`end_drag`](#method-end_drag) | The gesture is over. Reset Layout uses this. A release clears the same fields after the keep. |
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
| fn | [`fit_wide`](#method-fit_wide) | The wide picture draws every seat at its own coordinates. The first row wins a repeated id. |
| fn | [`fit_close`](#method-fit_close) |  |
| fn | [`grow_bounds`](#method-grow_bounds) |  |
| fn | [`span_known`](#method-span_known) | A meat word stays 28. An intent uses the posted reach. The wide picture does not scan the model per seat. |
| fn | [`fit_stamp`](#method-fit_stamp) |  |
| fn | [`reveal`](#method-reveal) | Keeps the dragged node inside the viewport. |
| fn | [`ui`](#method-ui) | Draws the field in screen pixels, then the node layer at [`geom_of`]. Letters stay on [`scale_of`]. |
| fn | [`coast_step`](#method-coast_step) | Java arms the coast when the pointer leaves the viewport, then steps 16 pixels. |
| fn | [`canvas_at`](#method-canvas_at) | The pointer, as a layout place on this canvas. The origin and the pan leave the seat. |
| fn | [`hit`](#method-hit) |  |
| fn | [`node_tip`](#method-node_tip) | The intent or the meat word under the pointer. A painted edge is not this tip. |
| fn | [`tip_node`](#method-tip_node) | A hover names the node. Empty ground shows the canvas hint, then the hint leaves. |
| fn | [`ground_hint`](#method-ground_hint) | Empty ground waits the same hover delay as a control, shows the hint, then closes. |
| fn | [`paint_tip`](#method-paint_tip) | One graph tip at the pointer. The words do not wrap. |
| fn | [`hover_label`](#method-hover_label) | The words under the pointer. |
| fn | [`edge_hit`](#method-edge_hit) | A painted edge is a drawn pixel. The nearer node takes that press. |
| fn | [`intent_name_hits`](#method-intent_name_hits) | The letters are drawn left-top at the seat, eight units right and eight up. |
| fn | [`meat_letter_hits`](#method-meat_letter_hits) | The meat letters sit eighteen units right and four down from the stone. |
| fn | [`seat_filter`](#method-seat_filter) | The stamp of one painted field. A later show with the same stamp paints the keep. |
| fn | [`paint_lost`](#method-paint_lost) | An orange oval three layout units outside a node the sink will not carry. |
| fn | [`stroke_lost`](#method-stroke_lost) |  |
| fn | [`field_stamp`](#method-field_stamp) |  |
| fn | [`field_stamp_at`](#method-field_stamp_at) | The field stamp. `omit` leaves out the coordinates of the dragged group. |
| fn | [`close_snaps`](#method-close_snaps) |  |
| fn | [`drags`](#method-drags) | The dragged id, and its meat words when that id is an intent. |
| fn | [`drag_plate`](#method-drag_plate) | The plate and the live field differ only by the dragged coordinates. |
| fn | [`live_place`](#method-live_place) |  |
| fn | [`seat_delta`](#method-seat_delta) | Screen pixels from the gathered seat to the live seat. An unknown id stays put. |
| fn | [`moving_inside`](#method-moving_inside) | The dragged group is still inside the gathered clip plus one viewport. |
| fn | [`arm_field`](#method-arm_field) | The UI thread replays until this is set. A test leaves it off and walks here. |
| fn | [`take_field_ask`](#method-take_field_ask) |  |
| fn | [`store_hits`](#method-store_hits) | The picture lane posted this list. The UI thread reads it and does not walk the model. |
| fn | [`posted_reads`](#method-posted_reads) |  |
| fn | [`posted_node`](#method-posted_node) |  |
| fn | [`posted_edge`](#method-posted_edge) |  |
| fn | [`store_field`](#method-store_field) |  |
| fn | [`field_waiting`](#method-field_waiting) | The field lane still owes this stamp. A view move does not spin the shell. |
| fn | [`paint_plate`](#method-paint_plate) | The kept plate moves with the screen origin. A dragged seat moves its own marks. |
| fn | [`within_plate_margin`](#method-within_plate_margin) |  |
| fn | [`view_ask_covers`](#method-view_ask_covers) |  |
| fn | [`post_field_ask`](#method-post_field_ask) |  |
| fn | [`field_lens`](#method-field_lens) |  |
| fn | [`paint_nodes`](#method-paint_nodes) |  |
| fn | [`intent_mark`](#method-intent_mark) | The intent ring and its name. A miss on both leaves the glyph out of the walk. |
| fn | [`meat_mark`](#method-meat_mark) | The meat stone and its letters. |
| fn | [`segment_mark`](#method-segment_mark) | The segment box. A stroke that misses the portal stays out of the walk. |
| fn | [`map`](#method-map) |  |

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

### coast_at

<a id="member-coast_at"></a>

```rust
coast_at: f64
```

The last coast step, in seconds. Zero means the timer is not running.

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

### keep_at

<a id="member-keep_at"></a>

```rust
keep_at: egui::Pos2
```

Screen origin those shapes were painted at. A moved origin is not quiet.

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

### defer_field

<a id="member-defer_field"></a>

```rust
defer_field: bool
```

The UI thread replays the last plate until the field lane posts.

### field_asked

<a id="member-field_asked"></a>

```rust
field_asked: u64
```

### content_ask

<a id="member-content_ask"></a>

```rust
content_ask: bool
```

The outstanding ask is a field change. A view move leaves this clear.

### view_open

<a id="member-view_open"></a>

```rust
view_open: bool
```

A view ask is in flight. The next pixel inside its margin does not ask again.

### asked_rect

<a id="member-asked_rect"></a>

```rust
asked_rect: egui::Rect
```

### asked_clip

<a id="member-asked_clip"></a>

```rust
asked_clip: egui::Rect
```

### field_ask

<a id="member-field_ask"></a>

```rust
field_ask: Option<FieldAsk>
```

### field_plate

<a id="member-field_plate"></a>

```rust
field_plate: Option<FieldPlate>
```

### ground_tip

<a id="member-ground_tip"></a>

```rust
ground_tip: GroundTip
```

The empty-ground hint for this rest of the pointer.

### reichenbach

<a id="member-reichenbach"></a>

```rust
reichenbach: bool
```

REICHENBACH is the lens. The picture draws the lost ring. The model stays.

### allowed

<a id="member-allowed"></a>

```rust
allowed: Vec<String>
```

Ids the host allowed. A missing id wears the lost ring on that lens.

### fit_key

<a id="member-fit_key"></a>

```rust
fit_key: Option<u64>
```

The last fit inputs. The same picture skips the seat walk.

### hits

<a id="member-hits"></a>

```rust
hits: Vec<HitMark>
```

Glyphs the picture lane posted. The UI thread reads this list.

### hit_edges

<a id="member-hit_edges"></a>

```rust
hit_edges: Vec<HitEdge>
```

Edges the picture lane posted. The UI thread reads this list.

### hit_ready

<a id="member-hit_ready"></a>

```rust
hit_ready: bool
```

True after a hit list has landed. An empty list is a real post.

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

Java `stopCoast` zeros the coast and stops the timer. The drag identity stays.

### end_drag

<a id="method-end_drag"></a>

```rust
pub fn end_drag(&mut self)
```

The gesture is over. Reset Layout uses this. A release clears the same fields after the keep.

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
A wide picture reads each seat once. The same inputs keep the canvas already fitted.

### fit_wide

<a id="method-fit_wide"></a>

```rust
fn fit_wide(&self, model: &GraphModel, seats: &[Seat]) -> (i32, i32, i32, i32)
```

The wide picture draws every seat at its own coordinates. The first row wins a repeated id.

### fit_close

<a id="method-fit_close"></a>

```rust
fn fit_close(&self, model: &GraphModel, seats: &[Seat]) -> (i32, i32, i32, i32)
```

### grow_bounds

<a id="method-grow_bounds"></a>

```rust
fn grow_bounds(
    &self,
    name: i32,
    x: i32,
    y: i32,
    d: i32,
    min_left: &mut i32,
    min_top: &mut i32,
    max_right: &mut i32,
    max_bottom: &mut i32,
)
```

### span_known

<a id="method-span_known"></a>

```rust
fn span_known(&self, model: &GraphModel, intents: &std::collections::HashSet<String>, id: &str) -> i32
```

A meat word stays 28. An intent uses the posted reach. The wide picture does not scan the model per seat.

### fit_stamp

<a id="method-fit_stamp"></a>

```rust
fn fit_stamp(&self, model: &GraphModel, seats: &[Seat], view: egui::Vec2) -> u64
```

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

Draws the field in screen pixels, then the node layer at [`geom_of`](../picture.md#function-geom_of). Letters stay on [`scale_of`](../picture.md#function-scale_of).
The orange frame is not this canvas. The desk paints it on the view.

### coast_step

<a id="method-coast_step"></a>

```rust
fn coast_step(&mut self, ui: &egui::Ui) -> (i32, i32)
```

Java arms the coast when the pointer leaves the viewport, then steps 16 pixels.
The first step waits one timer. A pointer inside the viewport stops the timer.

### canvas_at

<a id="method-canvas_at"></a>

```rust
fn canvas_at(&self, rect: egui::Rect, pos: egui::Pos2) -> (i32, i32)
```

The pointer, as a layout place on this canvas. The origin and the pan leave the seat.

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
fn tip_node(&mut self, ui: &mut egui::Ui, rect: egui::Rect, model: &GraphModel, seats: &[Seat])
```

A hover names the node. Empty ground shows the canvas hint, then the hint leaves.
A drag leaves the tip down.
An intent adds the row turns:. Each row stays on one line. The words do not wrap.

### ground_hint

<a id="method-ground_hint"></a>

```rust
fn ground_hint(&mut self, ui: &mut egui::Ui, pos: egui::Pos2)
```

Empty ground waits the same hover delay as a control, shows the hint, then closes.
The hint stays down until the pointer leaves the empty ground.

| | |
| --- | --- |
| **Specification** | L40 aetheris-plan-f-421.001.md FINESSE:f-421 |

### paint_tip

<a id="method-paint_tip"></a>

```rust
fn paint_tip(&self, ui: &egui::Ui, pos: egui::Pos2, id: egui::Id, text: &str)
```

One graph tip at the pointer. The words do not wrap.

### hover_label

<a id="method-hover_label"></a>

```rust
fn hover_label(&self, rect: egui::Rect, pos: egui::Pos2, model: &GraphModel, seats: &[Seat]) -> String
```

The words under the pointer.
An intent names itself, then the row turns:.
A meat word names itself. Empty ground names the canvas move.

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
The face is twenty layout units. The box is the painted name.
A press there belongs to the intent.

### meat_letter_hits

<a id="method-meat_letter_hits"></a>

```rust
fn meat_letter_hits(wx: f32, wy: f32, word: &str, x: f32, y: f32) -> bool
```

The meat letters sit eighteen units right and four down from the stone.
The face is sixteen layout units. The box covers those letters, including one extra em.

### seat_filter

<a id="method-seat_filter"></a>

```rust
pub(crate) fn seat_filter(&mut self, reichenbach: bool, allowed: Vec<String>)
```

The stamp of one painted field. A later show with the same stamp paints the keep.
The host allow-list for this frame. REICHENBACH reads it. WHOLE clears the lens.

### paint_lost

<a id="method-paint_lost"></a>

```rust
fn paint_lost(
    &self,
    painter: &egui::Painter,
    rect: egui::Rect,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
)
```

An orange oval three layout units outside a node the sink will not carry.
A selected node draws the electric blue stroke on that same oval.
The stroke stays one screen pixel. The model stays.

### stroke_lost

<a id="method-stroke_lost"></a>

```rust
fn stroke_lost(
    &self,
    painter: &egui::Painter,
    lens: &FieldLens,
    rect: egui::Rect,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
    id: &str,
    scale: f32,
)
```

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

### field_stamp_at

<a id="method-field_stamp_at"></a>

```rust
fn field_stamp_at(
    &self,
    model: &GraphModel,
    seats: &[Seat],
    close: &[CloseSnap],
    picked: &[String],
    rect: egui::Rect,
    clip: egui::Rect,
    omit: bool,
) -> u64
```

The field stamp. `omit` leaves out the coordinates of the dragged group.

### close_snaps

<a id="method-close_snaps"></a>

```rust
fn close_snaps(&self) -> Vec<CloseSnap>
```

### drags

<a id="method-drags"></a>

```rust
fn drags(&self, model: &GraphModel, id: &str) -> bool
```

The dragged id, and its meat words when that id is an intent.

### drag_plate

<a id="method-drag_plate"></a>

```rust
fn drag_plate(
    &self,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
    rect: egui::Rect,
    clip: egui::Rect,
) -> bool
```

The plate and the live field differ only by the dragged coordinates.

### live_place

<a id="method-live_place"></a>

```rust
fn live_place(&self, id: &str, seats: &[Seat]) -> Option<(i32, i32)>
```

### seat_delta

<a id="method-seat_delta"></a>

```rust
fn seat_delta(&self, id: &str, seats: &[Seat]) -> egui::Vec2
```

Screen pixels from the gathered seat to the live seat. An unknown id stays put.

### moving_inside

<a id="method-moving_inside"></a>

```rust
fn moving_inside(&self, model: &GraphModel, seats: &[Seat]) -> bool
```

The dragged group is still inside the gathered clip plus one viewport.

### arm_field

<a id="method-arm_field"></a>

```rust
pub(crate) fn arm_field(&mut self, on: bool)
```

The UI thread replays until this is set. A test leaves it off and walks here.

### take_field_ask

<a id="method-take_field_ask"></a>

```rust
pub(crate) fn take_field_ask(&mut self) -> Option<FieldAsk>
```

### store_hits

<a id="method-store_hits"></a>

```rust
pub(crate) fn store_hits(&mut self, hits: Vec<HitMark>, edges: Vec<HitEdge>)
```

The picture lane posted this list. The UI thread reads it and does not walk the model.

### posted_reads

<a id="method-posted_reads"></a>

```rust
fn posted_reads(&self) -> bool
```

### posted_node

<a id="method-posted_node"></a>

```rust
fn posted_node(&self, x: f32, y: f32, intents_only: bool) -> Option<String>
```

### posted_edge

<a id="method-posted_edge"></a>

```rust
fn posted_edge(&self, rect: egui::Rect, pos: egui::Pos2) -> Option<String>
```

### store_field

<a id="method-store_field"></a>

```rust
pub(crate) fn store_field(&mut self, stamp: u64, draws: Vec<FieldDraw>)
```

### field_waiting

<a id="method-field_waiting"></a>

```rust
pub(crate) fn field_waiting(&self) -> bool
```

The field lane still owes this stamp. A view move does not spin the shell.

### paint_plate

<a id="method-paint_plate"></a>

```rust
fn paint_plate(
    &mut self,
    painter: &egui::Painter,
    stamp: u64,
    rect: egui::Rect,
    clip: egui::Rect,
    seats: &[Seat],
    dragged: bool,
)
```

The kept plate moves with the screen origin. A dragged seat moves its own marks.

### within_plate_margin

<a id="method-within_plate_margin"></a>

```rust
fn within_plate_margin(&self, rect: egui::Rect) -> bool
```

### view_ask_covers

<a id="method-view_ask_covers"></a>

```rust
fn view_ask_covers(&self, rect: egui::Rect) -> bool
```

### post_field_ask

<a id="method-post_field_ask"></a>

```rust
fn post_field_ask(
    &mut self,
    stamp: u64,
    rect: egui::Rect,
    clip: egui::Rect,
    seats: &[Seat],
    picked: &[String],
    content: bool,
)
```

### field_lens

<a id="method-field_lens"></a>

```rust
fn field_lens(&self) -> FieldLens
```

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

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
| i32 | [`pub`](#member-pub) | The seated type size. An unseated picture is 20. Intent names and meat words share its letter face. |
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
| i32 | [`page`](#member-page) | The strip page. Pages 10 through 13 paint a wide-view meat word as a disc. |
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
| fn | [`glyph_span`](#method-glyph_span) | The posted diameter for one id. A meat word stays 28. The paint thread does not gather. |
| fn | [`diameter_of`](#method-diameter_of) | The diameter the picture uses for one id. |
| fn | [`reach_stamp`](#method-reach_stamp) | The stamp of the posted reach. Zero is the empty picture. |
| fn | [`store_reach`](#method-store_reach) | The picture lane stores one generation. |
| fn | [`seat_turns`](#method-seat_turns) | The shell seats the canvas turns before the picture paints. |
| fn | [`node_settling`](#method-node_settling) | Whether a node drag or its coast is still moving. The seat write waits until this is false. |
| fn | [`stop_coast`](#method-stop_coast) | Java `stopCoast` zeros the coast and stops the timer. The drag identity stays. |
| fn | [`end_drag`](#method-end_drag) | The gesture is over. Reset Layout uses this. A release clears the same fields after the keep. |
| fn | [`hold_frame`](#method-hold_frame) | The first double-click remembers the zoomed-out frame. A later one keeps it. |
| fn | [`restore_frame`](#method-restore_frame) | The frame from before the double-click. The zoom stays. |
| fn | [`drop_frame`](#method-drop_frame) | A reset forgets the held frame and the close ring. |
| fn | [`drop_cluster`](#method-drop_cluster) | The close ring is forgotten. |
| fn | [`close_xy`](#method-close_xy) | The seat the closer picture draws. Empty when the wide picture is open. |
| fn | [`place_close`](#method-place_close) | The opening ring. The same focus keeps the seats already written. |
| fn | [`shift_close`](#method-shift_close) | A drag in the closer picture. The stored layout seat stays. |
| fn | [`seat_focus`](#method-seat_focus) | A layout choice on the closer picture. |
| fn | [`put_close`](#method-put_close) | One row appended to the close ring. |
| fn | [`draw_at`](#method-draw_at) | The place a shown node is drawn. The close ring wins. The stored seat is the wide picture. |
| fn | [`intent_at`](#method-intent_at) | The intent under the pointer. The disk and the painted name count. A meat word is not an intent. |
| fn | [`spot`](#method-spot) | A layout seat in picture space, before the zoom. |
| fn | [`screen_spot`](#method-screen_spot) | The node center in component pixels. The zoom basis divides the layout spot through the geometry scale. |
| fn | [`fit_canvas`](#method-fit_canvas) | The canvas is at least the viewport and at least the seats. It does not shrink below the grown size. |
| fn | [`fit_wide`](#method-fit_wide) | The wide picture draws every seat at its own coordinates. The first row wins a repeated id. |
| fn | [`fit_close`](#method-fit_close) | The closer picture's bounds. A node the picture does not draw is left out. |
| fn | [`grow_bounds`](#method-grow_bounds) | One seat grows the four fit bounds. |
| fn | [`span_known`](#method-span_known) | A meat word stays 28. An intent uses the posted reach. The wide picture does not scan the model per seat. |
| fn | [`fit_stamp`](#method-fit_stamp) | The inputs that decide whether the canvas is already fitted. |
| fn | [`reveal`](#method-reveal) | Keeps the dragged node inside the viewport. |
| fn | [`ui`](#method-ui) | Draws the field in screen pixels, then the node layer at the geometry scale. Letters stay on the letter scale. |
| fn | [`coast_step`](#method-coast_step) | Java arms the coast when the pointer leaves the viewport, then steps 16 pixels. |
| fn | [`canvas_at`](#method-canvas_at) | The pointer, as a layout place on this canvas. The origin and the pan leave the seat. |
| fn | [`hit`](#method-hit) | The id a press lands on. |
| fn | [`node_tip`](#method-node_tip) | The intent or the meat word under the pointer. A painted edge is not this tip. |
| fn | [`tip_node`](#method-tip_node) | A hover names the node. Empty ground shows the canvas hint, then the hint leaves. |
| fn | [`ground_hint`](#method-ground_hint) | Empty ground waits the same hover delay as a control, shows the hint, then closes. |
| fn | [`paint_tip`](#method-paint_tip) | One graph tip at the pointer. The words do not wrap. |
| fn | [`hover_label`](#method-hover_label) | The words under the pointer. |
| fn | [`edge_hit`](#method-edge_hit) | The node a painted edge selects. The nearer end takes that press. |
| fn | [`intent_name_hits`](#method-intent_name_hits) | Whether a layout point lands on the painted intent name. |
| fn | [`meat_letter_hits`](#method-meat_letter_hits) | Whether a layout point lands on the meat letters. |
| fn | [`seat_filter`](#method-seat_filter) | The host allow-list for this frame. REICHENBACH reads it. WHOLE clears the lens. |
| fn | [`seat_page`](#method-seat_page) | The strip page the meat stone reads. |
| fn | [`seat_type`](#method-seat_type) | The seated type size the field lane measures. |
| fn | [`paint_lost`](#method-paint_lost) | An orange oval three layout units outside a node the sink will not carry. |
| fn | [`stroke_lost`](#method-stroke_lost) | The lost ring for one id. |
| fn | [`field_stamp`](#method-field_stamp) | The stamp of one painted field. A later show with the same stamp paints the keep. |
| fn | [`field_stamp_at`](#method-field_stamp_at) | The field stamp. `omit` leaves out the coordinates of the dragged group. |
| fn | [`close_snaps`](#method-close_snaps) | A copy of the close ring for a stamp or a plate. |
| fn | [`drags`](#method-drags) | Whether `id` moves with the current drag. The dragged id, and its meat words when that id is an intent, count. |
| fn | [`drag_plate`](#method-drag_plate) | Whether the plate and the live field differ only by the dragged coordinates. |
| fn | [`live_place`](#method-live_place) | The place `id` has right now. |
| fn | [`seat_delta`](#method-seat_delta) | Screen pixels from the gathered seat to the live seat. An unknown id stays put. |
| fn | [`moving_inside`](#method-moving_inside) | Whether the dragged group is still inside the gathered clip plus one viewport. |
| fn | [`arm_field`](#method-arm_field) | The UI thread replays until this is set. A test leaves it off and walks here. |
| fn | [`take_field_ask`](#method-take_field_ask) | The outstanding field ask, removed from the picture. |
| fn | [`store_hits`](#method-store_hits) | The picture lane posted this list. The UI thread reads it and does not walk the model. |
| fn | [`posted_reads`](#method-posted_reads) | Whether this thread should read the posted hit list instead of walking the model. |
| fn | [`posted_node`](#method-posted_node) | The posted glyph under one layout point. |
| fn | [`posted_edge`](#method-posted_edge) | The posted edge under the pointer. The nearer end is the id. |
| fn | [`store_field`](#method-store_field) | The lane's plate for one stamp. |
| fn | [`field_waiting`](#method-field_waiting) | The field lane still owes this stamp. A view move does not spin the shell. |
| fn | [`paint_plate`](#method-paint_plate) | The kept plate moves with the screen origin. A dragged seat moves its own marks. |
| fn | [`within_plate_margin`](#method-within_plate_margin) | Whether `rect` still starts inside one viewport of the plate. |
| fn | [`view_ask_covers`](#method-view_ask_covers) | Whether an open view ask already covers `rect`. |
| fn | [`post_field_ask`](#method-post_field_ask) | One ask for the picture lane. |
| fn | [`field_lens`](#method-field_lens) | The view the field lane walks, copied off the picture. |
| fn | [`paint_nodes`](#method-paint_nodes) | One full walk of the node layer, emitted at once. |
| fn | [`intent_mark`](#method-intent_mark) | The intent ring and its name, in screen pixels. A miss on both leaves the glyph out of the walk. This function only measures the union. |
| fn | [`meat_mark`](#method-meat_mark) | The meat stone and its letters, in screen pixels. |
| fn | [`segment_mark`](#method-segment_mark) | The segment box. A stroke that misses the portal stays out of the walk. This function only measures the box. |
| fn | [`map`](#method-map) | A layout place mapped into the canvas. |

## Field Detail

### pub

<a id="member-pub"></a>

```rust
pub zoom: i32
```

### pub

<a id="member-pub"></a>

```rust
pub type_points: i32
```

The seated type size. An unseated picture is 20. Intent names and meat words share its letter face.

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

### page

<a id="member-page"></a>

```rust
page: i32
```

The strip page. Pages 10 through 13 paint a wide-view meat word as a disc.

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

The posted diameter for one id. A meat word stays 28. The paint thread does not gather.
When `model` has no intent named `id`, the result is 28.
When the picture's reach map holds `id`, the result is [`intent_diameter`](../picture.md#function-intent_diameter) of that count.
On the UI thread a missing reach stays at diameter zero, so the result is [`intent_diameter`](../picture.md#function-intent_diameter) of 0 and the model is not gathered.
Off the UI thread a missing reach gathers the count from `model` and `id`, then uses [`intent_diameter`](../picture.md#function-intent_diameter).
The picture is not changed.
Returns that diameter.

### diameter_of

<a id="method-diameter_of"></a>

```rust
pub(crate) fn diameter_of(&self, model: &GraphModel, id: &str) -> i32
```

The diameter the picture uses for one id.
`model` and `id` are passed to the posted-diameter read. The picture is not changed.
Returns that diameter.

### reach_stamp

<a id="method-reach_stamp"></a>

```rust
pub(crate) fn reach_stamp(&self) -> u64
```

The stamp of the posted reach. Zero is the empty picture.
The picture's reach stamp is read. The picture is not changed.
Returns that stamp.

### store_reach

<a id="method-store_reach"></a>

```rust
pub(crate) fn store_reach(&mut self, reach: std::collections::HashMap<String, i32>, stamp: u64)
```

The picture lane stores one generation.
`reach` replaces the posted diameter map. `stamp` replaces the reach stamp.
Zoom, seats, and the model are left alone. There is no returned value.

### seat_turns

<a id="method-seat_turns"></a>

```rust
pub fn seat_turns(&mut self, rows: &[TurnSeat])
```

The shell seats the canvas turns before the picture paints.
`rows` is copied onto the picture. An empty roster still replaces the turns, so the turns key stays on an intent tip.
`rows` itself is not changed. Zoom and seats are left alone. There is no returned value.

### node_settling

<a id="method-node_settling"></a>

```rust
pub fn node_settling(&self) -> bool
```

Whether a node drag or its coast is still moving. The seat write waits until this is false.
The picture is read for an armed drag, a drag id, or a coast count above 0. The picture is not changed.
Returns true when any of those is set.

### stop_coast

<a id="method-stop_coast"></a>

```rust
pub fn stop_coast(&mut self)
```

Java `stopCoast` zeros the coast and stops the timer. The drag identity stays.
The coast id is cleared. The coast count, both coast steps, and the coast time are set to 0.
The drag id, the armed flag, the press, and the canvas hold stay. There is no returned value.

### end_drag

<a id="method-end_drag"></a>

```rust
pub fn end_drag(&mut self)
```

The gesture is over. Reset Layout uses this. A release clears the same fields after the keep.
The coast is stopped, then the drag id, the press, the canvas hold, the armed flag, and the travel are cleared.
Pan, shift, seats, and zoom stay. There is no returned value.

### hold_frame

<a id="method-hold_frame"></a>

```rust
pub fn hold_frame(&mut self, offset: egui::Vec2)
```

The first double-click remembers the zoomed-out frame. A later one keeps it.
When the frame is already held, the function returns and the stored frame stays.
Otherwise the held flag is set, and the current pan, shift, and grown size are copied. `offset` is stored and marked set.
Zoom and the live pan stay where they are. There is no returned value.

### restore_frame

<a id="method-restore_frame"></a>

```rust
pub fn restore_frame(&mut self) -> Option<egui::Vec2>
```

The frame from before the double-click. The zoom stays.
The close ring is dropped first.
When no frame is held, the pan and the shift stay and the result is none.
Otherwise the held pan, shift, and grown size are copied back, and the held flag is cleared. The held copies themselves are not wiped.
Returns the held offset when it was set, and none when it was not.

### drop_frame

<a id="method-drop_frame"></a>

```rust
pub fn drop_frame(&mut self)
```

A reset forgets the held frame and the close ring.
The held flag is cleared. The close focus and the close seats are cleared. The live pan, shift, and zoom are not restored and not changed.
There is no returned value.

### drop_cluster

<a id="method-drop_cluster"></a>

```rust
pub fn drop_cluster(&mut self)
```

The close ring is forgotten.
The close focus is cleared and the close seats are emptied.
The wide-picture seats, the pan, the shift, and the zoom stay. There is no returned value.

### close_xy

<a id="method-close_xy"></a>

```rust
pub fn close_xy(&self, id: &str) -> Option<(i32, i32)>
```

The seat the closer picture draws. Empty when the wide picture is open.
When no close focus is set, the result is none and `id` is not looked up.
Otherwise the close list is searched for `id`.
The picture is not changed. The stored layout seats stay.
Returns that close x and y, or none when `id` is not on the ring.

### place_close

<a id="method-place_close"></a>

```rust
pub fn place_close(&mut self, model: &GraphModel, seats: &[Seat], focus: &str)
```

The opening ring. The same focus keeps the seats already written.
When the close focus is already `focus`, the close list stays and the function returns.
Otherwise the current close list is copied, then cleared, and `focus` becomes the close focus.
The layout place of `focus` in `seats` is the anchor. A prior close row for `focus` keeps its own x, y, and held flag. That focus row is written first.
Each meat word of the focus intent in `model` keeps a prior held place. A word that was not held is placed only when `model` shows it under `focus`, at the focus seat plus the word's layout offset from the anchor.
Other intents that `model` shows under `focus` are the doors. The radius starts at 96. Each shown meat word can raise it to the word's distance from the anchor plus 64. When more than one door is present, the chord that keeps 36 units between doors can raise it further.
Each door keeps a prior held place. A door that was not held is placed on that circle, starting at the top and stepping a full turn across the door count.
A prior held row whose id was not written again is put back, still held.
The layout `seats` and `model` are not changed. Zoom and pan stay. There is no returned value.

### shift_close

<a id="method-shift_close"></a>

```rust
pub fn shift_close(&mut self, seats: &[Seat], id: &str, dx: i32, dy: i32)
```

A drag in the closer picture. The stored layout seat stays.
When no close focus is set, the close list stays and the function returns.
When `id` is already on the ring, its x and y gain `dx` and `dy`, and the row is marked held.
Otherwise the layout place of `id` in `seats` is read, and a held row is added at that place plus `dx` and `dy`.
`seats` are not written. There is no returned value.

### seat_focus

<a id="method-seat_focus"></a>

```rust
pub fn seat_focus(&mut self, placed: &[Seat], dx: i32, dy: i32)
```

A layout choice on the closer picture.
When no close focus is set, the close list stays and the function returns.
Each seat in `placed` is written at that seat's x plus `dx` and y plus `dy`, and held is cleared. An id already on the ring is updated. A new id is appended.
A close row whose id is not in `placed` stays, so a focused intent the caller left out stays where it is.
The stored layout seats stay. The close focus stays. There is no returned value.

### put_close

<a id="method-put_close"></a>

```rust
fn put_close(&mut self, id: &str, x: i32, y: i32, held: bool)
```

One row appended to the close ring.
`id` is copied. `x`, `y`, and `held` are stored on the new row.
An older row with the same id is not removed. The close focus is not changed. There is no returned value.

### draw_at

<a id="method-draw_at"></a>

```rust
fn draw_at(&self, model: &GraphModel, seats: &[Seat], id: &str) -> Option<(f32, f32)>
```

The place a shown node is drawn. The close ring wins. The stored seat is the wide picture.
When `model` does not show `id` under the close focus, the result is none.
When the close ring has `id`, that row's x and y are returned.
Otherwise the first matching seat in `seats` is returned.
The picture, `model`, and `seats` are not changed.
Returns that place, or none.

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

The intent under the pointer. The disk and the painted name count. A meat word is not an intent.
`pos` is converted from `rect` into layout units with the geometry scale, the origin, the pan, and the shift.
When the posted hit list is the read for this thread, that list is searched for an intent only.
Otherwise each intent id in `model` that is shown is tested. A missing draw place is skipped. The glyph reach is half the posted diameter plus 5. The painted name is tested as well. The smallest glyph area that contains the point is kept.
`model` and `seats` are not changed. The picture is not changed.
Returns that intent id, or none.

### spot

<a id="method-spot"></a>

```rust
pub fn spot(&self, seat_x: i32, seat_y: i32) -> (f32, f32)
```

A layout seat in picture space, before the zoom.
`seat_x` and `seat_y` are added to the origin, the pan, and the shift. Zoom is not read.
The picture is not changed.
Returns that x and y.

### screen_spot

<a id="method-screen_spot"></a>

```rust
pub fn screen_spot(&self, seat_x: i32, seat_y: i32) -> (f32, f32)
```

The node center in component pixels. The zoom basis divides the layout spot through the geometry scale.
`seat_x` and `seat_y` become a picture-space spot, then both axes are multiplied by the geometry scale of the current zoom.
The picture is not changed.
Returns those screen pixels, measured from the canvas origin.

### fit_canvas

<a id="method-fit_canvas"></a>

```rust
pub fn fit_canvas(&mut self, model: &GraphModel, seats: &[Seat], view: egui::Vec2)
```

The canvas is at least the viewport and at least the seats. It does not shrink below the grown size.
A stamp of `model`, `seats`, `view`, and the current pan, shift, zoom, and close ring is compared with the last fit. The same inputs keep the canvas already fitted, and the function returns.
When the close focus is unset and the close list is empty, the wide picture is read. Each seat is read once there, and the first row wins a repeated id. Any other close state reads the places the picture would draw.
A seat above or left of the 32-unit margin grows the shift, so the virtual space includes that drag. The shift is not reduced.
The needed width and height pass through the screen scale, with a floor of 1. The grown size advances only when the new size is larger. `view` that is not finite counts as 1. The canvas is the grown size or the view, whichever is larger.
`model` and `seats` are not changed. Zoom stays. The fit key is stored after the shift update. There is no returned value.

### fit_wide

<a id="method-fit_wide"></a>

```rust
fn fit_wide(&self, model: &GraphModel, seats: &[Seat]) -> (i32, i32, i32, i32)
```

The wide picture draws every seat at its own coordinates. The first row wins a repeated id.
Intent ids in `model` are collected. The first x and the first y of each id in `seats` are kept.
Each seat then grows the bounds from that first place and from the known span of its id.
The picture, `model`, and `seats` are not changed. The bounds start at 0.
Returns the minimum left, the minimum top, the maximum right, and the maximum bottom.

### fit_close

<a id="method-fit_close"></a>

```rust
fn fit_close(&self, model: &GraphModel, seats: &[Seat]) -> (i32, i32, i32, i32)
```

The closer picture's bounds. A node the picture does not draw is left out.
Intent ids in `model` are collected. Each seat in `seats` is drawn at the close place or the layout place. A missing place is skipped. The known span grows the bounds.
The picture, `model`, and `seats` are not changed. The bounds start at 0.
Returns the minimum left, the minimum top, the maximum right, and the maximum bottom.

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

One seat grows the four fit bounds.
`name` is a character count. The name width is `name` times 12. The center is the origin plus the pan plus `x` and `y`.
The left sits half of `d` before that center. The top sits half of `d`, plus 8, plus the letter face in layout units, above that center. The right adds half of `d`, plus 8, plus the name width. The bottom adds half of `d`, plus 24.
`min_left`, `min_top`, `max_right`, and `max_bottom` move only when this seat is farther out.
The picture's pan and the seated size are read and not written. There is no returned value.

### span_known

<a id="method-span_known"></a>

```rust
fn span_known(&self, model: &GraphModel, intents: &std::collections::HashSet<String>, id: &str) -> i32
```

A meat word stays 28. An intent uses the posted reach. The wide picture does not scan the model per seat.
When `id` is not in `intents`, the result is 28.
When the reach map holds `id`, the result is [`intent_diameter`](../picture.md#function-intent_diameter) of that count.
On the UI thread a missing reach is [`intent_diameter`](../picture.md#function-intent_diameter) of 0. Off the UI thread the count is gathered from `model` and `id`.
The picture is not changed.
Returns that diameter.

### fit_stamp

<a id="method-fit_stamp"></a>

```rust
fn fit_stamp(&self, model: &GraphModel, seats: &[Seat], view: egui::Vec2) -> u64
```

The inputs that decide whether the canvas is already fitted.
The hash mixes the edit stamp of `model` with the reach stamp, then the zoom, the seated size, both pans, both shifts, the bits of `view` x and y, and the close focus.
Each close row mixes its id, x, and y. The held flag is not mixed. Each seat in `seats` mixes its id, x, and y.
The picture, `model`, and `seats` are not changed.
Returns that hash.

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
`before` is the screen spot after the nudge and before this fit. `after` is the screen spot after the fit.
The scroll starts at `offset` plus the difference from `before` to `after`.
When `view` is under 1 on either axis, `offset` is returned and the canvas stays.
A 4-pixel edge is kept. The top edge also keeps the letter face, so the name stays inside that edge. On an axis whose viewport is wider than twice the 4-pixel edge, the scroll moves so the `after` spot stays inside its edge.
The canvas then grows to cover the scroll plus `view`, and a negative scroll is cleared.
The grown size advances to the ceiled width and height when those are larger. The canvas becomes the larger of itself and the grown size. It does not shrink.
The scroll is then clamped to the canvas minus `view`.
Zoom, pan, shift, and the seats stay.
Returns the scroll.

### ui

<a id="method-ui"></a>

```rust
pub fn ui(&mut self, ui: &mut egui::Ui, model: &GraphModel, seats: &[Seat], picked: &[String]) -> Stroke
```

Draws the field in screen pixels, then the node layer at the geometry scale. Letters stay on the letter scale.
The orange frame is not this canvas. The desk paints it on the view.
`ui` allocates the canvas at the stored width and height, with click and drag. The ground fills that rectangle. The field fills it inset by 8, with the frame radius.
The field stamp is taken from `model`, `seats`, `picked`, the canvas rectangle, and the painter clip.
A quiet show has no drag id, has kept shapes, has the same stamp, and has the same canvas origin. It paints those kept shapes and does not walk the nodes.
When the field is deferred and this is the UI thread, a plate whose stamp matches, or a plate that differs only by the drag, is painted and shifted. A drag that leaves the gathered margin posts one view ask. A view move past the plate margin posts one view ask. A stamp miss paints the last keep and posts one content ask.
Any other show walks the nodes, counts that walk, and stores the new keep. The lost ring is painted after the keep is stored, so it stays off the plate.
A primary press inside the picture stops the coast and marks the press. Ctrl or command holds the canvas and clears the drag id. Any other press stores the hit under the pointer.
Travel after the press frame arms the drag once the pointer has moved more than 3 pixels. An armed canvas hold reports a pan of the pointer delta. An armed node reports a nudge of that delta in layout units, plus a coast step.
A release stops the coast. Keep is set when the drag was armed on a node and the canvas was not held. The drag id, the press, the hold, the travel, and the armed flag are then cleared.
A double or triple click on an intent focuses that intent, drops the nudge, the pan, and the keep, and stops the coast.
A secondary click on an intent opens the menu at the pointer. A meat word and empty ground do not open that menu.
A primary click that was not a drag and not a menu selects the hit. A focus click selects the focused intent instead.
A plain primary click also reports the layout place. A double-click, a drag, and a menu leave that place empty.
While the button is up, the hover tip is shown. A press returns the ground tip to idle unless it is already spent.
`model` and `seats` are not written.
Returns the stroke of select, modifier, focus, menu, nudge, pan, place, and keep.

### coast_step

<a id="method-coast_step"></a>

```rust
fn coast_step(&mut self, ui: &egui::Ui) -> (i32, i32)
```

Java arms the coast when the pointer leaves the viewport, then steps 16 pixels.
`ui` supplies the pointer and the clip. A missing pointer stops the coast and returns 0 and 0.
A pointer left of the clip sets a negative x step. A pointer at or past the right sets a positive x step. The y step uses the top and the bottom the same way. A clip axis of no size stays at 0.
A pointer inside the viewport stops the timer and returns 0 and 0.
Otherwise the coast direction, the coast count, and the drag id are stored, and a repaint is requested after 32 milliseconds.
The first step waits one timer. A coast time of 0 stores the current time and returns 0 and 0. A gap under 32 milliseconds also returns 0 and 0.
When the gap has elapsed, the coast time advances and the 16-pixel step is converted to layout units at the current zoom.
Seats are not written.
Returns that layout step, or 0 and 0 while the timer waits.

### canvas_at

<a id="method-canvas_at"></a>

```rust
fn canvas_at(&self, rect: egui::Rect, pos: egui::Pos2) -> (i32, i32)
```

The pointer, as a layout place on this canvas. The origin and the pan leave the seat.
`pos` is measured from `rect`. The geometry scale, and at least 0.01, divides that offset. The origin, the pan, and the shift are then subtracted. Both axes are rounded.
The picture is not changed.
Returns that layout x and y.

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

The id a press lands on.
`rect`, `pos`, `model`, and `seats` are asked for a node tip first. A node that is found is returned.
Otherwise the same pointer is asked for the nearest painted edge, using `picked` for referent mates.
The picture, `model`, and `seats` are not changed.
Returns that id, or none when neither a node nor an edge is under the pointer.

### node_tip

<a id="method-node_tip"></a>

```rust
fn node_tip(&self, rect: egui::Rect, pos: egui::Pos2, model: &GraphModel, seats: &[Seat]) -> Option<String>
```

The intent or the meat word under the pointer. A painted edge is not this tip.
`pos` is converted from `rect` into layout units with the geometry scale, the origin, the pan, and the shift.
When the posted hit list is the read for this thread, that list is searched for an intent and then a meat word.
Otherwise each shown intent is tested. The glyph reach is half the diameter plus 5. The painted name is tested as well. The smallest glyph area wins.
When no intent contains the point, each meat word is tested. The stone box is the painted width and height around its seat, and the letters have their own box. The first hit is kept.
The picture, `model`, and `seats` are not changed.
Returns that id, or none.

### tip_node

<a id="method-tip_node"></a>

```rust
fn tip_node(&mut self, ui: &mut egui::Ui, rect: egui::Rect, model: &GraphModel, seats: &[Seat])
```

A hover names the node. Empty ground shows the canvas hint, then the hint leaves.
`ui` supplies the hover point. A missing point sets the ground tip back to idle and returns. The point is moved through the layer transform when this layer has one.
A point outside `rect`, or a point on a node, sets the ground tip back to idle. A point outside `rect` then returns. This function does not read the drag. A drag leaves the tip down because the canvas does not call this while the button is held.
Inside `rect`, a point with no node shows the empty-ground hint and returns.
A point on a node paints the hover label at the pointer. An intent adds the row turns:. Each row stays on one line. The words do not wrap.
`model` and `seats` are not changed. There is no returned value.

### ground_hint

<a id="method-ground_hint"></a>

```rust
fn ground_hint(&mut self, ui: &mut egui::Ui, pos: egui::Pos2)
```

Empty ground waits the same hover delay as a control, shows the hint, then closes.
The hint stays down until the pointer leaves the empty ground.
`ui` supplies the tooltip delay, the clock, and the time since the last move, scroll, and click. A delay that is not finite, or a delay of 30 seconds or more, sets the tip back to idle and returns.
The quiet time is the smallest of those three gaps.
A spent tip stays spent and paints nothing.
An open tip that has been up for the hold time becomes spent. A younger open tip asks for a repaint at the remaining hold and paints the canvas hint at `pos`.
An idle tip that is not yet quiet asks for a repaint at the remaining delay. A quiet idle tip opens at the current time, asks for a repaint after the hold, and paints the hint.
The model and the seats stay. There is no returned value.

| | |
| --- | --- |
| **Specification** | L40 aetheris-plan-f-421.001.md FINESSE:f-421 |

### paint_tip

<a id="method-paint_tip"></a>

```rust
fn paint_tip(&self, ui: &egui::Ui, pos: egui::Pos2, id: egui::Id, text: &str)
```

One graph tip at the pointer. The words do not wrap.
`ui` opens an always-open tooltip on its layer, anchored at `pos`, with a gap of 12. `id` names that tooltip. The row spacing is 2. Each line of `text` is painted as one extend row.
The picture is not changed. There is no returned value.

### hover_label

<a id="method-hover_label"></a>

```rust
fn hover_label(&self, rect: egui::Rect, pos: egui::Pos2, model: &GraphModel, seats: &[Seat]) -> String
```

The words under the pointer.
The node at `rect` and `pos` is read from `model` and `seats`.
An intent names itself, then the row turns:. The turn list is appended when it is not empty.
A meat word names itself. Empty ground names the canvas move.
The picture, `model`, and `seats` are not changed.
Returns that text.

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

The node a painted edge selects. The nearer end takes that press.
When the posted edge list is the read for this thread, that list is searched and the model is not walked.
Otherwise held edges whose from id is not an intent are measured, then each relation target, then each meat word's tether and word edges, then the referent mates of a node in `picked`.
A segment farther than 2 screen pixels is skipped. The closest segment keeps the end nearer to `pos`.
A pixel with no graph mark stays empty. This function does not pan. The picture, `model`, and `seats` are not changed.
Returns that end's id, or none.

### intent_name_hits

<a id="method-intent_name_hits"></a>

```rust
fn intent_name_hits(sx: f32, sy: f32, id: &str, x: f32, y: f32, units: f32) -> bool
```

Whether a layout point lands on the painted intent name.
The letters sit eight right and eight up from the seat, and the face sits above that baseline. `units` is the letter face. The hit face widens it by the geometry ratio so one em matches the painted height.
`id` contributes its character count, and at least 1. The left is `sx` plus 8. The top is `sy` minus 8 minus the hit face. The width is the hit face times the count. The height is the hit face plus 8, down to the seat.
`x` must sit in that width and `y` in that height. The right and bottom edges are outside the box.
Nothing is stored. A press there belongs to the intent.
Returns true when the point is inside.

### meat_letter_hits

<a id="method-meat_letter_hits"></a>

```rust
fn meat_letter_hits(wx: f32, wy: f32, word: &str, x: f32, y: f32, wide: i32, units: f32) -> bool
```

Whether a layout point lands on the meat letters.
The baseline is half of `wide` plus four units to the right of the stone, and four down. `units` is the letter face. The hit face widens it by the geometry ratio. The box covers the glyphs above that baseline and eight units below it.
`word` contributes its character count, and at least 1. The left is `wx` plus half of `wide` plus 4. The top is the baseline minus the hit face. The width is the hit face times the count. The height is the hit face plus 8.
`x` must sit in that width and `y` in that height. The right and bottom edges are outside the box.
Nothing is stored.
Returns true when the point is inside.

### seat_filter

<a id="method-seat_filter"></a>

```rust
pub(crate) fn seat_filter(&mut self, reichenbach: bool, allowed: Vec<String>)
```

The host allow-list for this frame. REICHENBACH reads it. WHOLE clears the lens.
`reichenbach` is stored on the picture. `allowed` replaces the id list.
The model, the seats, and the zoom stay. There is no returned value.

### seat_page

<a id="method-seat_page"></a>

```rust
pub(crate) fn seat_page(&mut self, page: i32)
```

The strip page the meat stone reads.
`page` is stored. Zoom, seats, and the close ring stay.
There is no returned value.

### seat_type

<a id="method-seat_type"></a>

```rust
pub(crate) fn seat_type(&mut self, points: i32)
```

The seated type size the field lane measures.
`points` is stored. The desk already floors a size below 8. Zoom and the seats stay.
There is no returned value.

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
When the Reichenbach lens is off, nothing is painted and the function returns.
Each intent id in `model` is stroked, then each of that intent's meat words.
A selected node draws the electric blue stroke on that same oval. The stroke stays one screen pixel. The model stays.
`painter` receives the strokes. `rect` and `seats` place them. `picked` names the selected ids.
The picture is not changed. There is no returned value.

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

The lost ring for one id.
When `id` is in the allow-list, nothing is painted.
When `lens` has no draw place for `id` in `model` and `seats`, nothing is painted.
An intent uses the lens diameter. Any other id uses the painted meat span. `scale` turns that into pixels.
The center comes from `lens` and `rect`. Excluded and disabled nodes stay fully opaque. A quiet node uses alpha 0.28. Any other node stays fully opaque.
An orange circle is stroked at half the pixel diameter plus 3 times `scale`, one pixel wide.
When `picked` contains `id`, the same oval is stroked again in the selection color, two pixels wide.
The model and the allow-list stay. There is no returned value.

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
The close ring is copied. `model`, `seats`, `picked`, `rect`, and `clip` are mixed with the dragged coordinates left out.
The picture is not changed.
Returns that hash.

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
The hash starts at the reach stamp, then mixes the edit stamp of `model`.
Each seat in `seats` mixes its id. Its x and y are mixed unless `omit` is set and that id is in the dragged group.
Zoom, pan, shift, and the close focus are mixed. Each row in `close` mixes its id, its x and y unless omitted the same way, and its held flag.
Each id in `picked` is mixed. The width and height of `rect` are mixed, then the width and height of `clip`. The screen origin is the scroll. The width and the height stay in the stamp.
The picture, `model`, and `seats` are not changed.
Returns that hash.

### close_snaps

<a id="method-close_snaps"></a>

```rust
fn close_snaps(&self) -> Vec<CloseSnap>
```

A copy of the close ring for a stamp or a plate.
Each close row is copied as an id, an x, a y, and a held flag.
The picture is not changed.
Returns that list, empty when the ring is empty.

### drags

<a id="method-drags"></a>

```rust
fn drags(&self, model: &GraphModel, id: &str) -> bool
```

Whether `id` moves with the current drag. The dragged id, and its meat words when that id is an intent, count.
A picture with no drag id returns false.
`id` equal to the drag id returns true.
Otherwise `model` is asked whether the drag id is an intent whose meat words include `id`.
The picture and `model` are not changed.
Returns true when `id` is in that dragged group.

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

Whether the plate and the live field differ only by the dragged coordinates.
A picture with no drag id returns false. A picture with no plate returns false. A plate with no seats and no close rows returns false.
The full stamp of the plate's seats and close rows, including the dragged coordinates, is compared with the plate stamp. The same inputs with those coordinates omitted are compared as well.
The live seats and the live close ring are stamped with the dragged coordinates omitted. That stamp must match the omitted plate stamp.
The picture, `model`, and `seats` are not changed. `picked`, `rect`, and `clip` are only mixed into the stamps.
Returns true when the plate stamp is the full stamp or the omitted stamp, and the omitted stamp matches the live field.

### live_place

<a id="method-live_place"></a>

```rust
fn live_place(&self, id: &str, seats: &[Seat]) -> Option<(i32, i32)>
```

The place `id` has right now.
A close row with `id` wins, and its x and y are returned.
Otherwise the first seat in `seats` with that id is returned.
The picture and `seats` are not changed.
Returns that place, or none when neither list has `id`.

### seat_delta

<a id="method-seat_delta"></a>

```rust
fn seat_delta(&self, id: &str, seats: &[Seat]) -> egui::Vec2
```

Screen pixels from the gathered seat to the live seat. An unknown id stays put.
An empty `id` returns a zero vector. A picture with no plate returns a zero vector.
The gathered place is read from the plate. The live place is read from the close ring or from `seats`. A missing place returns a zero vector.
The difference is multiplied by the geometry scale of the current zoom.
The picture and `seats` are not changed.
Returns that screen delta.

### moving_inside

<a id="method-moving_inside"></a>

```rust
fn moving_inside(&self, model: &GraphModel, seats: &[Seat]) -> bool
```

Whether the dragged group is still inside the gathered clip plus one viewport.
A picture with no plate returns true. A picture with no drag id returns true.
The plate clip is expanded by its own width and height. The drag id is tested, and so is each meat word when `model` has that intent.
A live place is mapped through the plate rectangle into a 4-pixel mark. A mark that misses the margin returns false. An id with no live place is skipped.
The picture, `model`, and `seats` are not changed.
Returns true when every placed mark still meets the margin.

### arm_field

<a id="method-arm_field"></a>

```rust
pub(crate) fn arm_field(&mut self, on: bool)
```

The UI thread replays until this is set. A test leaves it off and walks here.
`on` is stored as the field-deferral flag. The plate, the ask, and the seats stay. Nothing is walked.
There is no returned value.

### take_field_ask

<a id="method-take_field_ask"></a>

```rust
pub(crate) fn take_field_ask(&mut self) -> Option<FieldAsk>
```

The outstanding field ask, removed from the picture.
The stored ask is taken, so the picture no longer holds it. The plate and the seats stay.
Returns that ask, or none when no ask was waiting.

### store_hits

<a id="method-store_hits"></a>

```rust
pub(crate) fn store_hits(&mut self, hits: Vec<HitMark>, edges: Vec<HitEdge>)
```

The picture lane posted this list. The UI thread reads it and does not walk the model.
`hits` replaces the glyph list. `edges` replaces the edge list. The hit post is marked ready, including when both lists are empty.
Seats and the model stay. There is no returned value.

### posted_reads

<a id="method-posted_reads"></a>

```rust
fn posted_reads(&self) -> bool
```

Whether this thread should read the posted hit list instead of walking the model.
The picture is read for field deferral and a landed hit post, and the call must be on the UI thread.
The picture is not changed.
Returns true only when all three are set.

### posted_node

<a id="method-posted_node"></a>

```rust
fn posted_node(&self, x: f32, y: f32, intents_only: bool) -> Option<String>
```

The posted glyph under one layout point.
Intent marks are tested first. A meat mark is skipped in that pass. The glyph contains the point when `x` and `y` are within the mark's reach of its seat, and the painted name is tested as well. The smallest reach area wins.
When an intent wins, that id is returned.
When `intents_only` is set, meat marks are not tested and the result is none.
Otherwise the first meat mark whose painted box contains the point, or whose letters contain the point, is returned.
The picture is not changed.
Returns that id, or none.

### posted_edge

<a id="method-posted_edge"></a>

```rust
fn posted_edge(&self, rect: egui::Rect, pos: egui::Pos2) -> Option<String>
```

The posted edge under the pointer. The nearer end is the id.
Each posted edge is mapped through `rect` into screen points. A segment farther than 2 pixels from `pos` is skipped.
The closest segment keeps the end nearer to `pos`.
The picture is not changed.
Returns that end's id, or none.

### store_field

<a id="method-store_field"></a>

```rust
pub(crate) fn store_field(&mut self, stamp: u64, draws: Vec<FieldDraw>)
```

The lane's plate for one stamp.
`draws` is split. A view mark replaces the asked rectangle and clip and marks the plate as gathered. A held mark stores the seats and the close rows. Every other mark is kept in order. The asked rectangle and clip stay when `draws` has no view mark.
When a view ask is open and the new rectangle starts on the asked origin, within a hundredth of a pixel, the view ask is closed.
The plate then stores `stamp`, that rectangle, that clip, the paint marks, the gathered flag, and the held seats.
The model and the outstanding ask stay. There is no returned value.

### field_waiting

<a id="method-field_waiting"></a>

```rust
pub(crate) fn field_waiting(&self) -> bool
```

The field lane still owes this stamp. A view move does not spin the shell.
Field deferral must be on, a content ask must be open, and the asked stamp must not be 0.
The keep stamp must differ from that ask, and the plate stamp must differ from it as well.
The picture is not changed. A view ask leaves the content flag clear, so a view move does not make this true.
Returns true when the content stamp is still owed.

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
When the plate is missing, or its stamp is not `stamp` and `dragged` is false, nothing is painted and the keep stays.
The origin shift is `rect` minus the plate rectangle. The plate's marks are emitted with that shift, clipped to `clip` only when the plate was gathered, and each seat id is moved by the live delta from `seats`.
When no drag is in progress, the origin shift is zero, and the keep stamp was not already `stamp`, the paint-walk count advances by one.
The keep stamp, the keep origin, and the shapes just painted are stored.
The model is not changed. No ask is posted. There is no returned value.

### within_plate_margin

<a id="method-within_plate_margin"></a>

```rust
fn within_plate_margin(&self, rect: egui::Rect) -> bool
```

Whether `rect` still starts inside one viewport of the plate.
A picture with no plate returns false.
The absolute shift from the plate origin to `rect` is compared with the plate clip's width and height.
The picture is not changed.
Returns true when both axes are inside that clip size.

### view_ask_covers

<a id="method-view_ask_covers"></a>

```rust
fn view_ask_covers(&self, rect: egui::Rect) -> bool
```

Whether an open view ask already covers `rect`.
The view ask must be open. The shift from the asked origin to `rect` must sit inside the asked clip's width and height.
The picture is not changed.
Returns true when both are set.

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

One ask for the picture lane.
A field ask is stored with `stamp`, a copy of the lens, `rect`, `clip`, a copy of `seats`, and a copy of `picked`.
The asked rectangle and clip are stored.
When `content` is set, the asked stamp and the content flag are stored, and the view ask is closed.
When `content` is clear, the view ask is opened. The content flag and the asked stamp are left as they were.
The model is not changed, and nothing is painted. There is no returned value.

### field_lens

<a id="method-field_lens"></a>

```rust
fn field_lens(&self) -> FieldLens
```

The view the field lane walks, copied off the picture.
Zoom, pan, shift, the reach map, the close focus, and the close rows are copied. The copy records whether this call is on the UI thread.
The picture is not changed.
Returns that lens.

### paint_nodes

<a id="method-paint_nodes"></a>

```rust
fn paint_nodes(&self, painter: &egui::Painter, rect: egui::Rect, model: &GraphModel, seats: &[Seat], picked: &[String])
```

One full walk of the node layer, emitted at once.
The lens, `rect`, the painter clip, `model`, `seats`, and `picked` are gathered into marks. Those marks are painted with no origin shift and no portal filter.
The picture, `model`, and `seats` are not changed. The keep is not stored here. There is no returned value.

### intent_mark

<a id="method-intent_mark"></a>

```rust
fn intent_mark(&self, rect: egui::Rect, x: f32, y: f32, span: f32, label: &str) -> egui::Rect
```

The intent ring and its name, in screen pixels. A miss on both leaves the glyph out of the walk. This function only measures the union.
The center is `x` and `y` mapped through `rect`. The disk is `span` times the geometry scale, centered there.
The name sits at `x` plus 8 and `y` minus 8. Its width is the character count of `label` times the intent letter times the letter scale, and at least 1. Its height is that letter size, and at least 1.
Nothing is painted. The picture is not changed.
Returns the disk union the name box.

### meat_mark

<a id="method-meat_mark"></a>

```rust
fn meat_mark(&self, rect: egui::Rect, x: f32, y: f32, label: &str) -> egui::Rect
```

The meat stone and its letters, in screen pixels.
The stone is the tethered span for this zoom, this focus, and this page, centered on `x` and `y` mapped through `rect`.
The letters sit at `x` plus half that width plus 4, and `y` plus 4. Their width is the character count of `label` times the meat letter times the letter scale, and at least 1. Their height is that letter size, and at least 1.
Nothing is painted. The picture is not changed.
Returns the stone union the letter box.

### segment_mark

<a id="method-segment_mark"></a>

```rust
fn segment_mark(&self, rect: egui::Rect, from: (f32, f32), to: (f32, f32)) -> egui::Rect
```

The segment box. A stroke that misses the portal stays out of the walk. This function only measures the box.
`from` and `to` are mapped through `rect`. The rectangle of those two screen points is expanded by 4.
Nothing is painted. The picture is not changed.
Returns that box.

### map

<a id="method-map"></a>

```rust
fn map(&self, rect: egui::Rect, x: f32, y: f32) -> egui::Pos2
```

A layout place mapped into the canvas.
The geometry scale multiplies the origin plus the pan plus the shift plus `x` and `y`. That vector is added to `rect`'s minimum.
The picture is not changed.
Returns that screen point.

## impl Default for GraphPicture

```rust
impl Default for GraphPicture
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

The picture a new graph starts from. It takes no parameters.
Zoom is 100. Pan and shift are 0. The canvas is 640 by 480, and the grown size is 0.
The drag id is clear, the press is unseen, the canvas hold is up, travel is 0, and the drag is not armed.
The coast id is clear, the coast count, steps, and timer are 0. The close ring is empty.
The frame is not held, the held pan, shift, and grown size are 0, and the held offset is zero and unset.
Turns and reach are empty, and the reach stamp is 0. The kept shapes are empty, the keep stamp is 0, and the paint walk count is 0.
Field deferral is off, no stamp has been asked, and no plate is stored. The ground tip is idle.
The Reichenbach lens is off and the allow-list is empty. No fit key is stored. The hit lists are empty and no hit post has landed.
No model is read.
Returns that picture.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

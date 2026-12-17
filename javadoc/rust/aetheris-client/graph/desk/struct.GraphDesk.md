# struct GraphDesk

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::desk**

**Source** `rust/aetheris/aetheris-client/src/graph/desk.rs`

```rust
pub struct GraphDesk
```

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| GraphModel | [`pub`](#member-pub) |  |
| GraphPicture | [`pub`](#member-pub) |  |
| GraphStrip | [`pub`](#member-pub) |  |
| GraphInspector | [`pub`](#member-pub) |  |
| GraphDivider | [`pub`](#member-pub) |  |
| Vec<Seat> | [`pub`](#member-pub) |  |
| f32 | [`pub`](#member-pub) |  |
| Option<egui::Rect> | [`pub`](#member-pub) |  |
| Option<egui::Rect> | [`pub`](#member-pub) |  |
| Vec<String> | [`pub`](#member-pub) | Connected names in the pull-down. Empty names are already dropped. |
| String | [`pub`](#member-pub) | The name the combo shows. Empty means the index is clear. |
| String | [`pub`](#member-pub) | The hover sentence. A fill writes it. A choice writes it. |
| Option<egui::Rect> | [`pub`](#member-pub) | The painted combo. None while BB2 or the parent bar is folded. |
| bool | [`pub`](#member-pub) | True after the shell seats `focusConnectedUser`. A quiet desk records no pick. |
| u32 | [`pub`](#member-pub) | How many times a real choice called the pick. A fill does not increment this. |
| String | [`pub`](#member-pub) | The last name a real choice picked. |
| Option<String> | [`user_pick`](#member-user_pick) |  |
| bool | [`users_adjusting`](#member-users_adjusting) |  |
| String | [`pub`](#member-pub) | The canvas whose rows this desk has poured. It travels with the login. |
| bool | [`mood_held`](#member-mood_held) | A poured graph ignores the footer mood until the switch changes. |
| u64 | [`generation`](#member-generation) | The graph generation. A vault note from an older generation does not land. |
| Vec<String> | [`pub`](#member-pub) |  |
| String | [`pub`](#member-pub) |  |
| String | [`filter`](#member-filter) | WHOLE lists every intent. REICHENBACH lists the ids the host allowed. |
| Vec<String> | [`allowed`](#member-allowed) |  |
| i32 | [`sink_window`](#member-sink_window) | The selected cell's model window. Zero means the host has not seated one. |
| Vec<crate::graph::sink::Seat> | [`sink_seats`](#member-sink_seats) | The canvas cards the slot walk measures. Oldest is first. |
| bool | [`sink_seated`](#member-sink_seated) | True after the host seats the cell window. A quiet desk leaves the allow list alone. |
| Vec<(String, String)> | [`palette`](#member-palette) |  |
| i32 | [`palette_at`](#member-palette_at) | The last palette index handed to a non-mood intent. -1 means none yet. |
| crate::graph::palette::GraphPalette | [`slots`](#member-slots) | Slot colors. A seal reads the slot. PALETTE opens the chooser. |
| Option<String> | [`selected`](#member-selected) |  |
| Vec<String> | [`words`](#member-words) |  |
| String | [`caution`](#member-caution) |  |
| bool | [`save_ask`](#member-save_ask) |  |
| bool | [`keep_ask`](#member-keep_ask) | A node drag ended. The window writes this layout's seats and leaves the picture if that write misses. |
| Option<(i32, i32, std::time::Instant)> | [`pending_place`](#member-pending_place) | A page-10 click on an intent waits, so a double-click can open the closer picture. |
| bool | [`seat_hold`](#member-seat_hold) | The next frame keeps seats an act just wrote. |
| Vec<(String, Vec<Seat>)> | [`held_seats`](#member-held_seats) | Seats kept for each layout. The picture draws `seats` for the open layout. |
| bool | [`seat_dirty`](#member-seat_dirty) | A wide-picture drag has not been written yet. |
| bool | [`relay`](#member-relay) | LOAD is in flight. A frame keeps the seats the last landed turn wrote. |
| Option<Vec<Seat>> | [`walk_seats`](#member-walk_seats) | Canonical places from the last landed turn. |
| Option<(String, egui::Pos2)> | [`menu`](#member-menu) |  |
| egui::Vec2 | [`view`](#member-view) |  |
| layout::LayoutKind | [`layout_kind`](#member-layout_kind) |  |
| bool | [`home_scroll`](#member-home_scroll) |  |
| Option<egui::Vec2> | [`follow_scroll`](#member-follow_scroll) | The next frame seats this offset so a drag that resized the virtual space stays in view. |
| Option<egui::Id> | [`picture_scroll_id`](#member-picture_scroll_id) |  |
| egui::Vec2 | [`picture_offset`](#member-picture_offset) |  |
| Option<egui::Rect> | [`picture_rect`](#member-picture_rect) |  |
| bool | [`model_ask`](#member-model_ask) |  |
| bool | [`load_ask`](#member-load_ask) |  |
| bool | [`stop_ask`](#member-stop_ask) |  |
| Option<String> | [`focus_id`](#member-focus_id) |  |
| layout::LayoutKind | [`held_layout`](#member-held_layout) |  |
| i32 | [`held_page`](#member-held_page) |  |
| i32 | [`focus_wave`](#member-focus_wave) |  |
| Option<String> | [`focus_layout`](#member-focus_layout) |  |
| Option<u64> | [`seated_edit`](#member-seated_edit) | The model edition whose seats already cover the painted ids. |
| Option<u64> | [`seat_posted`](#member-seat_posted) | The edition already posted. A later Graph frame does not post it again. |
| u64 | [`seat_wave`](#member-seat_wave) | A load or a pour throws away an in-flight place. |
| Option<u64> | [`sink_posted`](#member-sink_posted) | The sink stamp already posted. WHOLE does not post. |
| bool | [`await_seat`](#member-await_seat) |  |
| bool | [`await_sink`](#member-await_sink) |  |
| Option<SeatLane> | [`lane`](#member-lane) |  |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`show_palette`](#method-show_palette) | A stored palette index. An index outside 0 through 99 is left as it stands. |
| fn | [`palette_at`](#method-palette_at) | The last palette index. -1 means none yet. |
| fn | [`bind_palette_user`](#method-bind_palette_user) | The showing login wears that user's palette overrides. |
| fn | [`recall_divider`](#method-recall_divider) | A stored per-mille. The saver is not armed. |
| fn | [`layout_word`](#method-layout_word) |  |
| fn | [`adopt_kind`](#method-adopt_kind) | The open layout, before any nodes are placed. An unknown word stays on the layout already open. |
| fn | [`absorb_seats`](#method-absorb_seats) | Seats read from the vault. Each row is the layout word, the painted id, the x, and the y. |
| fn | [`seat_rows`](#method-seat_rows) |  |
| fn | [`begin_load`](#method-begin_load) | LOAD clears the picture and remembers an empty generation. |
| fn | [`finish_load`](#method-finish_load) | The load walk ended. The seats already landed stay. The window stores them. |
| fn | [`take_divider_save`](#method-take_divider_save) | The share the operator just set, once. |
| fn | [`seat_type`](#method-seat_type) | The control bar seats this size. The pending strip uses it. A size below 8 seats as 8. |
| fn | [`show_users`](#method-show_users) | Fill the user pull-down. |
| fn | [`choose_user`](#method-choose_user) | The combo listener. A fill does not call this. |
| fn | [`take_user_pick`](#method-take_user_pick) | The name chosen this frame, once. The shell focuses that connected user. |
| fn | [`take_model_ask`](#method-take_model_ask) | MODEL was pressed, once. The dialog opens from this ask. |
| fn | [`take_load_ask`](#method-take_load_ask) | LOAD was pressed, once. The walk starts from this ask. |
| fn | [`take_stop_ask`](#method-take_stop_ask) | STOP was pressed, once. The walk stops from this ask. |
| fn | [`take_save_ask`](#method-take_save_ask) | A completed act wrote the graph, once. The window saves that snap. |
| fn | [`take_keep_ask`](#method-take_keep_ask) | A node drag ended, once. The window writes that layout's seats. |
| fn | [`filter`](#method-filter) | The inspector filter. WHOLE is the opening filter. |
| fn | [`seat_sink`](#method-seat_sink) | The selected cell window and the canvas cards the slot walk reads. |
| fn | [`allow`](#method-allow) | The host allow-list. REICHENBACH lists these ids and no others. |
| fn | [`allowed`](#method-allowed) |  |
| fn | [`fill_reichenbach`](#method-fill_reichenbach) | The lens lists the intents the selected cell window keeps. |
| fn | [`store`](#method-store) | Stores one palette ink. Color reads the intent group. PALETTE does not call this. |
| fn | [`stored`](#method-stored) |  |
| fn | [`caution_line`](#method-caution_line) | The yellow reason under the actions. An empty line is hidden. |
| fn | [`listed_intents`](#method-listed_intents) |  |
| fn | [`paint_user_combo`](#method-paint_user_combo) | The user pull-down under the intent label. |
| fn | [`generation`](#method-generation) | The graph generation a pour, a save, a clear, and a recall must match. |
| fn | [`advance_generation`](#method-advance_generation) | Load, a canvas read, Clear Turns, and a halt each take the next generation. |
| fn | [`land_poured`](#method-land_poured) | A stored pour lands only for this generation. |
| fn | [`recall_is_current`](#method-recall_is_current) | A failed save of this generation leaves the memory model. |
| fn | [`hold_mood`](#method-hold_mood) | A poured graph keeps the stored rows. The footer mood stays off that graph. |
| fn | [`release_mood`](#method-release_mood) | The footer switch changed. Later frames seat the mood again. |
| fn | [`seat_footer_mood`](#method-seat_footer_mood) | The footer mood seats when this graph was not poured. |
| fn | [`begin_quiet_load`](#method-begin_quiet_load) | A quiet Load drops the mood aims before the clear. |
| fn | [`ui`](#method-ui) | An empty model still draws the page. LOAD has not been pressed. |
| fn | [`focus_palette`](#method-focus_palette) | A color bar selects every intent that wears that color. |
| fn | [`take_stroke`](#method-take_stroke) |  |
| fn | [`view_offset`](#method-view_offset) | The picture viewport. The pair is the scroll offset. Zoom is not this pair. |
| fn | [`scroll_pending`](#method-scroll_pending) | True when this frame already owns the scroll. A restore does not overwrite that owner. |
| fn | [`view_room`](#method-view_room) | The farthest scroll the canvas can hold right now. |
| fn | [`place_view`](#method-place_view) | The next frame seats this offset. A negative part becomes zero. Zoom stays on the picture. |
| fn | [`pan_picture`](#method-pan_picture) | An unpainted press scrolls the picture. The delta is in screen pixels. |
| fn | [`seat_screen`](#method-seat_screen) |  |
| fn | [`drawn_xy`](#method-drawn_xy) | The seat the picture draws. The close ring wins while that picture is open. |
| fn | [`keep_zoom_place`](#method-keep_zoom_place) | The percent changed. The point at the center of the pane stays on that same point of the picture. |
| fn | [`relative_offset`](#method-relative_offset) | Component pixels. The layout point under the viewport center stays under that center. |
| fn | [`cover_view`](#method-cover_view) | The canvas covers this offset plus the viewport. A negative part becomes zero. |
| fn | [`place_scroll`](#method-place_scroll) |  |
| fn | [`nodes_in_view`](#method-nodes_in_view) |  |
| fn | [`left_the_pane`](#method-left_the_pane) |  |
| fn | [`in_view`](#method-in_view) | Two pixels of slack keep a rounding step from counting as a leave. |
| fn | [`scroll_node_to_center`](#method-scroll_node_to_center) |  |
| fn | [`center_graph`](#method-center_graph) |  |
| fn | [`open_off_view`](#method-open_off_view) | A node outside the viewport grows the canvas until a drag can put that node inside. |
| fn | [`off_view_spots`](#method-off_view_spots) | Screen spots of the seats the picture draws. |
| fn | [`cluster_spot`](#method-cluster_spot) |  |
| fn | [`choose`](#method-choose) |  |
| fn | [`last_intent`](#method-last_intent) |  |
| fn | [`sync_words`](#method-sync_words) |  |
| fn | [`center`](#method-center) | An inspector click seats this intent at the center of the view. |
| fn | [`focus`](#method-focus) | The closer picture. The intent, its meat words, and each door intent. |
| fn | [`zero_showing`](#method-zero_showing) | Clear Turns vacates this desk. Mood aims stay. Old seats go. |
| fn | [`release_focus`](#method-release_focus) | The layout that was open before the first double-click. The zoom stays. |
| fn | [`sync_layout_mark`](#method-sync_layout_mark) |  |
| fn | [`show_focus_layout`](#method-show_focus_layout) |  |
| fn | [`shown_copy`](#method-shown_copy) |  |
| fn | [`paint_menu`](#method-paint_menu) |  |
| fn | [`exclude_selected`](#method-exclude_selected) |  |
| fn | [`color_selected`](#method-color_selected) |  |
| fn | [`split_picked`](#method-split_picked) |  |
| fn | [`merge_picked`](#method-merge_picked) |  |
| fn | [`promote_picked`](#method-promote_picked) |  |
| fn | [`demote_picked`](#method-demote_picked) |  |
| fn | [`mark_intents`](#method-mark_intents) |  |
| fn | [`seat_apart`](#method-seat_apart) | The new intent sits outside the intent that held the word. The other seats stay. |
| fn | [`paint_caution`](#method-paint_caution) |  |
| fn | [`poll_place`](#method-poll_place) |  |
| fn | [`finish_place`](#method-finish_place) |  |
| fn | [`click_canvas`](#method-click_canvas) | Page 10 only. Force anchors at this canvas place, then the closer view shows page 1. |
| fn | [`layout_focus`](#method-layout_focus) |  |
| fn | [`show_page`](#method-show_page) | Pages 1 through 13, except 9. Layout pages 11, 12, and 13 place the graph. |
| fn | [`seat_layout`](#method-seat_layout) |  |
| fn | [`reset_layout`](#method-reset_layout) |  |
| fn | [`keep_open_mood`](#method-keep_open_mood) | A bare mood intent stays in the model and keeps a seat after Reset Layout. |
| fn | [`land_walk`](#method-land_walk) | Places one landed turn. |
| fn | [`separate_overlaps`](#method-separate_overlaps) | A family that still sits on its prior coordinate and now overlaps takes the fresh place. |
| fn | [`seat_family`](#method-seat_family) |  |
| fn | [`seat_on`](#method-seat_on) |  |
| fn | [`overlaps_another`](#method-overlaps_another) |  |
| fn | [`span_of`](#method-span_of) |  |
| fn | [`reseat`](#method-reseat) | A known seat stays. A new id takes the fresh place. |
| fn | [`seated_matches`](#method-seated_matches) |  |
| fn | [`note_seated`](#method-note_seated) |  |
| fn | [`drop_seat_post`](#method-drop_seat_post) |  |
| fn | [`place_uncovered`](#method-place_uncovered) |  |
| fn | [`post_seat`](#method-post_seat) |  |
| fn | [`post_sink`](#method-post_sink) |  |
| fn | [`sink_stamp`](#method-sink_stamp) |  |
| fn | [`post_job`](#method-post_job) |  |
| fn | [`poll_lane`](#method-poll_lane) |  |
| fn | [`apply_note`](#method-apply_note) |  |
| fn | [`settle_drag`](#method-settle_drag) |  |
| fn | [`remember_active`](#method-remember_active) |  |
| fn | [`forget_word`](#method-forget_word) |  |
| fn | [`copy_held`](#method-copy_held) |  |
| fn | [`press`](#method-press) |  |

## Field Detail

### pub

<a id="member-pub"></a>

```rust
pub model: GraphModel
```

### pub

<a id="member-pub"></a>

```rust
pub picture: GraphPicture
```

### pub

<a id="member-pub"></a>

```rust
pub strip: GraphStrip
```

### pub

<a id="member-pub"></a>

```rust
pub inspector: GraphInspector
```

### pub

<a id="member-pub"></a>

```rust
pub divider: GraphDivider
```

### pub

<a id="member-pub"></a>

```rust
pub seats: Vec<Seat>
```

### pub

<a id="member-pub"></a>

```rust
pub share_high: f32
```

### pub

<a id="member-pub"></a>

```rust
pub mark_rect: Option<egui::Rect>
```

### pub

<a id="member-pub"></a>

```rust
pub bar_rect: Option<egui::Rect>
```

### pub

<a id="member-pub"></a>

```rust
pub user_names: Vec<String>
```

Connected names in the pull-down. Empty names are already dropped.

### pub

<a id="member-pub"></a>

```rust
pub user_selected: String
```

The name the combo shows. Empty means the index is clear.

### pub

<a id="member-pub"></a>

```rust
pub user_tip: String
```

The hover sentence. A fill writes it. A choice writes it.

### pub

<a id="member-pub"></a>

```rust
pub user_rect: Option<egui::Rect>
```

The painted combo. None while BB2 or the parent bar is folded.

### pub

<a id="member-pub"></a>

```rust
pub user_heard: bool
```

True after the shell seats `focusConnectedUser`. A quiet desk records no pick.

### pub

<a id="member-pub"></a>

```rust
pub user_picks: u32
```

How many times a real choice called the pick. A fill does not increment this.

### pub

<a id="member-pub"></a>

```rust
pub user_chosen: String
```

The last name a real choice picked.

### user_pick

<a id="member-user_pick"></a>

```rust
user_pick: Option<String>
```

### users_adjusting

<a id="member-users_adjusting"></a>

```rust
users_adjusting: bool
```

### pub

<a id="member-pub"></a>

```rust
pub poured: String
```

The canvas whose rows this desk has poured. It travels with the login.

### mood_held

<a id="member-mood_held"></a>

```rust
mood_held: bool
```

A poured graph ignores the footer mood until the switch changes.

### generation

<a id="member-generation"></a>

```rust
generation: u64
```

The graph generation. A vault note from an older generation does not land.

### pub

<a id="member-pub"></a>

```rust
pub picked: Vec<String>
```

### pub

<a id="member-pub"></a>

```rust
pub note: String
```

### filter

<a id="member-filter"></a>

```rust
filter: String
```

WHOLE lists every intent. REICHENBACH lists the ids the host allowed.

### allowed

<a id="member-allowed"></a>

```rust
allowed: Vec<String>
```

### sink_window

<a id="member-sink_window"></a>

```rust
sink_window: i32
```

The selected cell's model window. Zero means the host has not seated one.

### sink_seats

<a id="member-sink_seats"></a>

```rust
sink_seats: Vec<crate::graph::sink::Seat>
```

The canvas cards the slot walk measures. Oldest is first.

### sink_seated

<a id="member-sink_seated"></a>

```rust
sink_seated: bool
```

True after the host seats the cell window. A quiet desk leaves the allow list alone.

### palette

<a id="member-palette"></a>

```rust
palette: Vec<(String, String)>
```

### palette_at

<a id="member-palette_at"></a>

```rust
palette_at: i32
```

The last palette index handed to a non-mood intent. -1 means none yet.

### slots

<a id="member-slots"></a>

```rust
slots: crate::graph::palette::GraphPalette
```

Slot colors. A seal reads the slot. PALETTE opens the chooser.

### selected

<a id="member-selected"></a>

```rust
selected: Option<String>
```

### words

<a id="member-words"></a>

```rust
words: Vec<String>
```

### caution

<a id="member-caution"></a>

```rust
caution: String
```

### save_ask

<a id="member-save_ask"></a>

```rust
save_ask: bool
```

### keep_ask

<a id="member-keep_ask"></a>

```rust
keep_ask: bool
```

A node drag ended. The window writes this layout's seats and leaves the picture if that write misses.

### pending_place

<a id="member-pending_place"></a>

```rust
pending_place: Option<(i32, i32, std::time::Instant)>
```

A page-10 click on an intent waits, so a double-click can open the closer picture.

### seat_hold

<a id="member-seat_hold"></a>

```rust
seat_hold: bool
```

The next frame keeps seats an act just wrote.

### held_seats

<a id="member-held_seats"></a>

```rust
held_seats: Vec<(String, Vec<Seat>)>
```

Seats kept for each layout. The picture draws `seats` for the open layout.

### seat_dirty

<a id="member-seat_dirty"></a>

```rust
seat_dirty: bool
```

A wide-picture drag has not been written yet.

### relay

<a id="member-relay"></a>

```rust
relay: bool
```

LOAD is in flight. A frame keeps the seats the last landed turn wrote.

### walk_seats

<a id="member-walk_seats"></a>

```rust
walk_seats: Option<Vec<Seat>>
```

Canonical places from the last landed turn.
Absent means the next landed turn keeps the seats already held.

### menu

<a id="member-menu"></a>

```rust
menu: Option<(String, egui::Pos2)>
```

### view

<a id="member-view"></a>

```rust
view: egui::Vec2
```

### layout_kind

<a id="member-layout_kind"></a>

```rust
layout_kind: layout::LayoutKind
```

### home_scroll

<a id="member-home_scroll"></a>

```rust
home_scroll: bool
```

### follow_scroll

<a id="member-follow_scroll"></a>

```rust
follow_scroll: Option<egui::Vec2>
```

The next frame seats this offset so a drag that resized the virtual space stays in view.

### picture_scroll_id

<a id="member-picture_scroll_id"></a>

```rust
picture_scroll_id: Option<egui::Id>
```

### picture_offset

<a id="member-picture_offset"></a>

```rust
picture_offset: egui::Vec2
```

### picture_rect

<a id="member-picture_rect"></a>

```rust
picture_rect: Option<egui::Rect>
```

### model_ask

<a id="member-model_ask"></a>

```rust
model_ask: bool
```

### load_ask

<a id="member-load_ask"></a>

```rust
load_ask: bool
```

### stop_ask

<a id="member-stop_ask"></a>

```rust
stop_ask: bool
```

### focus_id

<a id="member-focus_id"></a>

```rust
focus_id: Option<String>
```

### held_layout

<a id="member-held_layout"></a>

```rust
held_layout: layout::LayoutKind
```

### held_page

<a id="member-held_page"></a>

```rust
held_page: i32
```

### focus_wave

<a id="member-focus_wave"></a>

```rust
focus_wave: i32
```

### focus_layout

<a id="member-focus_layout"></a>

```rust
focus_layout: Option<String>
```

### seated_edit

<a id="member-seated_edit"></a>

```rust
seated_edit: Option<u64>
```

The model edition whose seats already cover the painted ids.

### seat_posted

<a id="member-seat_posted"></a>

```rust
seat_posted: Option<u64>
```

The edition already posted. A later Graph frame does not post it again.

### seat_wave

<a id="member-seat_wave"></a>

```rust
seat_wave: u64
```

A load or a pour throws away an in-flight place.

### sink_posted

<a id="member-sink_posted"></a>

```rust
sink_posted: Option<u64>
```

The sink stamp already posted. WHOLE does not post.

### await_seat

<a id="member-await_seat"></a>

```rust
await_seat: bool
```

### await_sink

<a id="member-await_sink"></a>

```rust
await_sink: bool
```

### lane

<a id="member-lane"></a>

```rust
lane: Option<SeatLane>
```

## Method Detail

### show_palette

<a id="method-show_palette"></a>

```rust
pub fn show_palette(&mut self, at: i32)
```

A stored palette index. An index outside 0 through 99 is left as it stands.

### palette_at

<a id="method-palette_at"></a>

```rust
pub fn palette_at(&self) -> i32
```

The last palette index. -1 means none yet.

### bind_palette_user

<a id="method-bind_palette_user"></a>

```rust
pub fn bind_palette_user(&mut self, user: &str)
```

The showing login wears that user's palette overrides.
An empty login leaves the slots. A missing file leaves the generated colors.
Loading sets slot ink. It does not walk the model.

### recall_divider

<a id="method-recall_divider"></a>

```rust
pub fn recall_divider(&mut self, per_mille: u16)
```

A stored per-mille. The saver is not armed.

### layout_word

<a id="method-layout_word"></a>

```rust
pub fn layout_word(&self) -> &'static str
```

### adopt_kind

<a id="method-adopt_kind"></a>

```rust
pub fn adopt_kind(&mut self, word: &str)
```

The open layout, before any nodes are placed. An unknown word stays on the layout already open.

### absorb_seats

<a id="method-absorb_seats"></a>

```rust
pub fn absorb_seats(&mut self, rows: &[(String, String, i32, i32)])
```

Seats read from the vault. Each row is the layout word, the painted id, the x, and the y.
The open layout's rows become the picture. The other layouts wait.

### seat_rows

<a id="method-seat_rows"></a>

```rust
pub fn seat_rows(&self) -> Vec<(String, i32, i32)>
```

### begin_load

<a id="method-begin_load"></a>

```rust
pub(crate) fn begin_load(&mut self)
```

LOAD clears the picture and remembers an empty generation.
Each landed turn then places what changed.

### finish_load

<a id="method-finish_load"></a>

```rust
pub(crate) fn finish_load(&mut self)
```

The load walk ended. The seats already landed stay. The window stores them.

### take_divider_save

<a id="method-take_divider_save"></a>

```rust
pub fn take_divider_save(&mut self) -> Option<u16>
```

The share the operator just set, once.

### seat_type

<a id="method-seat_type"></a>

```rust
pub fn seat_type(&mut self, points: i32)
```

The control bar seats this size. The pending strip uses it. A size below 8 seats as 8.
The user pull-down takes that same size.

### show_users

<a id="method-show_users"></a>

```rust
pub fn show_users(&mut self, names: &[String], selected: &str)
```

Fill the user pull-down.
An empty name is skipped. A repeated name is kept once.
An empty selection clears the index. The fill does not choose a user.

### choose_user

<a id="method-choose_user"></a>

```rust
pub fn choose_user(&mut self, name: &str)
```

The combo listener. A fill does not call this.
The same name does not pick again. A quiet desk changes the shown name and returns.

### take_user_pick

<a id="method-take_user_pick"></a>

```rust
pub fn take_user_pick(&mut self) -> Option<String>
```

The name chosen this frame, once. The shell focuses that connected user.

### take_model_ask

<a id="method-take_model_ask"></a>

```rust
pub fn take_model_ask(&mut self) -> bool
```

MODEL was pressed, once. The dialog opens from this ask.

### take_load_ask

<a id="method-take_load_ask"></a>

```rust
pub fn take_load_ask(&mut self) -> bool
```

LOAD was pressed, once. The walk starts from this ask.

### take_stop_ask

<a id="method-take_stop_ask"></a>

```rust
pub fn take_stop_ask(&mut self) -> bool
```

STOP was pressed, once. The walk stops from this ask.

### take_save_ask

<a id="method-take_save_ask"></a>

```rust
pub fn take_save_ask(&mut self) -> bool
```

A completed act wrote the graph, once. The window saves that snap.

### take_keep_ask

<a id="method-take_keep_ask"></a>

```rust
pub fn take_keep_ask(&mut self) -> bool
```

A node drag ended, once. The window writes that layout's seats.

### filter

<a id="method-filter"></a>

```rust
pub fn filter(&self) -> &str
```

The inspector filter. WHOLE is the opening filter.

### seat_sink

<a id="method-seat_sink"></a>

```rust
pub fn seat_sink(&mut self, window: i32, seats: Vec<crate::graph::sink::Seat>)
```

The selected cell window and the canvas cards the slot walk reads.
REICHENBACH fills the allow list from that window. WHOLE leaves the list.
A later seat while the lens is on fills the list again.
On the egui thread the last list stays. The seat lane posts the next one.

### allow

<a id="method-allow"></a>

```rust
pub fn allow(&mut self, ids: &[String])
```

The host allow-list. REICHENBACH lists these ids and no others.

### allowed

<a id="method-allowed"></a>

```rust
pub fn allowed(&self, id: &str) -> bool
```

### fill_reichenbach

<a id="method-fill_reichenbach"></a>

```rust
fn fill_reichenbach(&mut self)
```

The lens lists the intents the selected cell window keeps.
A desk the host has not seated leaves the allow list alone.
On the egui thread the last list stays until the seat lane posts the next one.

### store

<a id="method-store"></a>

```rust
pub fn store(&mut self, group: &str, ink: &str)
```

Stores one palette ink. Color reads the intent group. PALETTE does not call this.

### stored

<a id="method-stored"></a>

```rust
pub fn stored(&self, group: &str) -> Option<&str>
```

### caution_line

<a id="method-caution_line"></a>

```rust
pub fn caution_line(&self) -> Option<&str>
```

The yellow reason under the actions. An empty line is hidden.

### listed_intents

<a id="method-listed_intents"></a>

```rust
fn listed_intents(&self) -> Vec<String>
```

### paint_user_combo

<a id="method-paint_user_combo"></a>

```rust
fn paint_user_combo(&mut self, ui: &mut egui::Ui)
```

The user pull-down under the intent label.
It is allocated only while the parent bar and BB2 are both open.

### generation

<a id="method-generation"></a>

```rust
pub(crate) fn generation(&self) -> u64
```

The graph generation a pour, a save, a clear, and a recall must match.

### advance_generation

<a id="method-advance_generation"></a>

```rust
pub(crate) fn advance_generation(&mut self) -> u64
```

Load, a canvas read, Clear Turns, and a halt each take the next generation.

### land_poured

<a id="method-land_poured"></a>

```rust
pub(crate) fn land_poured(
    &mut self,
    generation: u64,
    model: GraphModel,
    seats: &[(String, String, i32, i32)],
) -> bool
```

A stored pour lands only for this generation.
A miss returns before the model replace, before ignore_mood, and before the footer hold.

### recall_is_current

<a id="method-recall_is_current"></a>

```rust
pub(crate) fn recall_is_current(&self, generation: u64) -> bool
```

A failed save of this generation leaves the memory model.
An older generation is not this save.

### hold_mood

<a id="method-hold_mood"></a>

```rust
pub fn hold_mood(&mut self)
```

A poured graph keeps the stored rows. The footer mood stays off that graph.

### release_mood

<a id="method-release_mood"></a>

```rust
pub fn release_mood(&mut self)
```

The footer switch changed. Later frames seat the mood again.

### seat_footer_mood

<a id="method-seat_footer_mood"></a>

```rust
pub fn seat_footer_mood(&mut self, mood_on: bool, mood_line: &str)
```

The footer mood seats when this graph was not poured.
A poured graph ignores that mood until the switch changes.

### begin_quiet_load

<a id="method-begin_quiet_load"></a>

```rust
pub(crate) fn begin_quiet_load(&mut self, mood_on: bool)
```

A quiet Load drops the mood aims before the clear.
The next frame does not seat them again.
A live Load keeps the mood seat.

### ui

<a id="method-ui"></a>

```rust
pub fn ui(&mut self, ui: &mut egui::Ui, mood_on: bool, mood_line: &str)
```

An empty model still draws the page. LOAD has not been pressed.

### focus_palette

<a id="method-focus_palette"></a>

```rust
fn focus_palette(&mut self, index: i32)
```

A color bar selects every intent that wears that color.
The electric blue stroke follows that set.
The move lands the last wearer at the center of the viewport.
The selection follows that move.
A color with no intent leaves the selection and leaves the view.

### take_stroke

<a id="method-take_stroke"></a>

```rust
fn take_stroke(&mut self, stroke: crate::graph::picture::Stroke)
```

### view_offset

<a id="method-view_offset"></a>

```rust
pub fn view_offset(&self) -> egui::Vec2
```

The picture viewport. The pair is the scroll offset. Zoom is not this pair.

### scroll_pending

<a id="method-scroll_pending"></a>

```rust
pub fn scroll_pending(&self) -> bool
```

True when this frame already owns the scroll. A restore does not overwrite that owner.

### view_room

<a id="method-view_room"></a>

```rust
pub fn view_room(&self) -> egui::Vec2
```

The farthest scroll the canvas can hold right now.

### place_view

<a id="method-place_view"></a>

```rust
pub fn place_view(&mut self, offset: egui::Vec2)
```

The next frame seats this offset. A negative part becomes zero. Zoom stays on the picture.

### pan_picture

<a id="method-pan_picture"></a>

```rust
fn pan_picture(&mut self, dx: f32, dy: f32)
```

An unpainted press scrolls the picture. The delta is in screen pixels.

### seat_screen

<a id="method-seat_screen"></a>

```rust
fn seat_screen(&self, id: &str) -> (f32, f32)
```

### drawn_xy

<a id="method-drawn_xy"></a>

```rust
fn drawn_xy(&self, id: &str) -> Option<(i32, i32)>
```

The seat the picture draws. The close ring wins while that picture is open.

### keep_zoom_place

<a id="method-keep_zoom_place"></a>

```rust
fn keep_zoom_place(&mut self, prior: i32, held: &[String])
```

The percent changed. The point at the center of the pane stays on that same point of the picture.
A selected intent stays at that center when the nodes that were inside stay inside.
A node that was inside and would sit outside centers the graph. The seats stay.

### relative_offset

<a id="method-relative_offset"></a>

```rust
fn relative_offset(&self, prior: i32) -> (f32, f32)
```

Component pixels. The layout point under the viewport center stays under that center.

### cover_view

<a id="method-cover_view"></a>

```rust
fn cover_view(&mut self, mut nx: f32, mut ny: f32) -> egui::Vec2
```

The canvas covers this offset plus the viewport. A negative part becomes zero.
The grown size keeps the next fit from uncovering the portal.

### place_scroll

<a id="method-place_scroll"></a>

```rust
fn place_scroll(&mut self, nx: f32, ny: f32)
```

### nodes_in_view

<a id="method-nodes_in_view"></a>

```rust
fn nodes_in_view(&self) -> Vec<String>
```

### left_the_pane

<a id="method-left_the_pane"></a>

```rust
fn left_the_pane(&self, held: &[String]) -> bool
```

### in_view

<a id="method-in_view"></a>

```rust
fn in_view(&self, id: &str) -> bool
```

Two pixels of slack keep a rounding step from counting as a leave.

### scroll_node_to_center

<a id="method-scroll_node_to_center"></a>

```rust
fn scroll_node_to_center(&mut self, id: &str)
```

### center_graph

<a id="method-center_graph"></a>

```rust
fn center_graph(&mut self)
```

### open_off_view

<a id="method-open_off_view"></a>

```rust
fn open_off_view(&mut self)
```

A node outside the viewport grows the canvas until a drag can put that node inside.
A node already inside does not grow the canvas. The grown canvas does not shrink.

### off_view_spots

<a id="method-off_view_spots"></a>

```rust
fn off_view_spots(&self) -> Vec<(f32, f32)>
```

Screen spots of the seats the picture draws.

### cluster_spot

<a id="method-cluster_spot"></a>

```rust
fn cluster_spot(&self) -> Option<(i32, i32)>
```

### choose

<a id="method-choose"></a>

```rust
fn choose(&mut self, id: &str, more: bool)
```

### last_intent

<a id="method-last_intent"></a>

```rust
fn last_intent(&self) -> Option<String>
```

### sync_words

<a id="method-sync_words"></a>

```rust
fn sync_words(&mut self)
```

### center

<a id="method-center"></a>

```rust
fn center(&mut self, id: &str)
```

An inspector click seats this intent at the center of the view.
The zoom stays. The seats stay.
The scroll moves. Pan grows only when the node sits left of or above that center.

### focus

<a id="method-focus"></a>

```rust
fn focus(&mut self, id: &str)
```

The closer picture. The intent, its meat words, and each door intent.
The opening picture uses the layout the wide picture already holds.
A later button lays out this neighborhood only. The zoom stays. The stored seats stay.
The bar shows that layout's page.

### zero_showing

<a id="method-zero_showing"></a>

```rust
pub(crate) fn zero_showing(&mut self)
```

Clear Turns vacates this desk. Mood aims stay. Old seats go.
The closer picture leaves. The zoom stays.
A bare mood intent that was already seated stays. An unborn aim stays off the graph.

### release_focus

<a id="method-release_focus"></a>

```rust
fn release_focus(&mut self)
```

The layout that was open before the first double-click. The zoom stays.

### sync_layout_mark

<a id="method-sync_layout_mark"></a>

```rust
fn sync_layout_mark(&mut self)
```

### show_focus_layout

<a id="method-show_focus_layout"></a>

```rust
fn show_focus_layout(&mut self, kind: layout::LayoutKind)
```

### shown_copy

<a id="method-shown_copy"></a>

```rust
fn shown_copy(&self) -> GraphModel
```

### paint_menu

<a id="method-paint_menu"></a>

```rust
fn paint_menu(&mut self, ui: &mut egui::Ui)
```

### exclude_selected

<a id="method-exclude_selected"></a>

```rust
fn exclude_selected(&mut self)
```

### color_selected

<a id="method-color_selected"></a>

```rust
fn color_selected(&mut self)
```

### split_picked

<a id="method-split_picked"></a>

```rust
fn split_picked(&mut self) -> bool
```

### merge_picked

<a id="method-merge_picked"></a>

```rust
fn merge_picked(&mut self) -> bool
```

### promote_picked

<a id="method-promote_picked"></a>

```rust
fn promote_picked(&mut self) -> bool
```

### demote_picked

<a id="method-demote_picked"></a>

```rust
fn demote_picked(&mut self) -> bool
```

### mark_intents

<a id="method-mark_intents"></a>

```rust
fn mark_intents(&mut self, pin: bool) -> bool
```

### seat_apart

<a id="method-seat_apart"></a>

```rust
fn seat_apart(&mut self, id: &str, home: Option<&str>)
```

The new intent sits outside the intent that held the word. The other seats stay.

### paint_caution

<a id="method-paint_caution"></a>

```rust
fn paint_caution(&self, ui: &mut egui::Ui)
```

### poll_place

<a id="method-poll_place"></a>

```rust
fn poll_place(&mut self)
```

### finish_place

<a id="method-finish_place"></a>

```rust
fn finish_place(&mut self)
```

### click_canvas

<a id="method-click_canvas"></a>

```rust
fn click_canvas(&mut self, x: i32, y: i32)
```

Page 10 only. Force anchors at this canvas place, then the closer view shows page 1.

### layout_focus

<a id="method-layout_focus"></a>

```rust
fn layout_focus(&self, kind: layout::LayoutKind) -> Option<String>
```

### show_page

<a id="method-show_page"></a>

```rust
fn show_page(&mut self, next: i32)
```

Pages 1 through 13, except 9. Layout pages 11, 12, and 13 place the graph.

### seat_layout

<a id="method-seat_layout"></a>

```rust
fn seat_layout(&mut self, kind: layout::LayoutKind, page: i32)
```

### reset_layout

<a id="method-reset_layout"></a>

```rust
fn reset_layout(&mut self)
```

### keep_open_mood

<a id="method-keep_open_mood"></a>

```rust
fn keep_open_mood(&mut self)
```

A bare mood intent stays in the model and keeps a seat after Reset Layout.

### land_walk

<a id="method-land_walk"></a>

```rust
pub(crate) fn land_walk(&mut self)
```

Places one landed turn.
A new id takes a fresh place.
A node moves when the correct place changed.
A node that still fits stays, including a seat the operator moved.
An empty generation clears the active seats.

### separate_overlaps

<a id="method-separate_overlaps"></a>

```rust
fn separate_overlaps(&mut self, prior: &[Seat], fresh: &[Seat])
```

A family that still sits on its prior coordinate and now overlaps takes the fresh place.

### seat_family

<a id="method-seat_family"></a>

```rust
fn seat_family(&mut self, id: &str, fresh: &[Seat])
```

### seat_on

<a id="method-seat_on"></a>

```rust
fn seat_on(&mut self, id: &str, x: i32, y: i32)
```

### overlaps_another

<a id="method-overlaps_another"></a>

```rust
fn overlaps_another(&self, id: &str) -> bool
```

### span_of

<a id="method-span_of"></a>

```rust
fn span_of(&self, id: &str) -> Option<[i32; 4]>
```

### reseat

<a id="method-reseat"></a>

```rust
fn reseat(&mut self)
```

A known seat stays. A new id takes the fresh place.
While a load is in flight, a generation that is already seated stays.
Reset Layout does not use this path.
On the egui thread the last seats stay. The seat lane places the miss.

### seated_matches

<a id="method-seated_matches"></a>

```rust
fn seated_matches(&self) -> bool
```

### note_seated

<a id="method-note_seated"></a>

```rust
fn note_seated(&mut self)
```

### drop_seat_post

<a id="method-drop_seat_post"></a>

```rust
fn drop_seat_post(&mut self)
```

### place_uncovered

<a id="method-place_uncovered"></a>

```rust
fn place_uncovered(&mut self)
```

### post_seat

<a id="method-post_seat"></a>

```rust
fn post_seat(&mut self)
```

### post_sink

<a id="method-post_sink"></a>

```rust
fn post_sink(&mut self)
```

### sink_stamp

<a id="method-sink_stamp"></a>

```rust
fn sink_stamp(&self) -> u64
```

### post_job

<a id="method-post_job"></a>

```rust
fn post_job(&mut self, job: DeskJob)
```

### poll_lane

<a id="method-poll_lane"></a>

```rust
fn poll_lane(&mut self)
```

### apply_note

<a id="method-apply_note"></a>

```rust
fn apply_note(&mut self, note: DeskNote)
```

### settle_drag

<a id="method-settle_drag"></a>

```rust
fn settle_drag(&mut self)
```

### remember_active

<a id="method-remember_active"></a>

```rust
fn remember_active(&mut self)
```

### forget_word

<a id="method-forget_word"></a>

```rust
fn forget_word(&mut self, word: &str)
```

### copy_held

<a id="method-copy_held"></a>

```rust
fn copy_held(&self, word: &str) -> Option<Vec<Seat>>
```

### press

<a id="method-press"></a>

```rust
fn press(&mut self, name: &str)
```

## impl Default for GraphDesk

```rust
impl Default for GraphDesk
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

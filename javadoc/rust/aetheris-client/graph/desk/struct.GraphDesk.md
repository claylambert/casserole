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
| bool | [`menu_born`](#member-menu_born) | The menu was stored on this frame. That click does not close it. |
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
| fn | [`show_palette`](#method-show_palette) | The stored palette index. |
| fn | [`palette_at`](#method-palette_at) | The last palette index stored on this desk. |
| fn | [`bind_palette_user`](#method-bind_palette_user) | The call that binds the palette slots to one login. |
| fn | [`recall_divider`](#method-recall_divider) | The stored divider share. |
| fn | [`layout_word`](#method-layout_word) | The word of the open layout. |
| fn | [`adopt_kind`](#method-adopt_kind) | The open layout, set from a word before any nodes are placed. |
| fn | [`absorb_seats`](#method-absorb_seats) | The seats read from stored rows. |
| fn | [`seat_rows`](#method-seat_rows) | The open seats as id, x, and y. |
| fn | [`begin_load`](#method-begin_load) | The start of a load. |
| fn | [`finish_load`](#method-finish_load) | The end of a load. |
| fn | [`take_divider_save`](#method-take_divider_save) | The divider share the operator just set, taken once. |
| fn | [`seat_type`](#method-seat_type) | The type size the control bar seats. |
| fn | [`show_users`](#method-show_users) | The fill of this desk's user pull-down. |
| fn | [`choose_user`](#method-choose_user) | The combo listener. |
| fn | [`take_user_pick`](#method-take_user_pick) | The name chosen this frame, taken once. |
| fn | [`take_model_ask`](#method-take_model_ask) | The model ask, taken once. |
| fn | [`take_load_ask`](#method-take_load_ask) | The load ask, taken once. |
| fn | [`take_stop_ask`](#method-take_stop_ask) | The stop ask, taken once. |
| fn | [`ask_save`](#method-ask_save) | The method `ask_save` asks the window to store the graph. |
| fn | [`take_save_ask`](#method-take_save_ask) | The save ask, taken once. |
| fn | [`take_keep_ask`](#method-take_keep_ask) | The keep ask, taken once. |
| fn | [`filter`](#method-filter) | The inspector filter word. |
| fn | [`seat_sink`](#method-seat_sink) | The selected cell window and the canvas cards. |
| fn | [`allow`](#method-allow) | The host allow list. |
| fn | [`allowed`](#method-allowed) | Whether one id is on the allow list. |
| fn | [`fill_reichenbach`](#method-fill_reichenbach) | The allow list for the REICHENBACH lens. |
| fn | [`store`](#method-store) | One palette ink for a group. |
| fn | [`stored`](#method-stored) | The ink stored for one group. |
| fn | [`caution_line`](#method-caution_line) | The yellow reason under the actions. |
| fn | [`listed_intents`](#method-listed_intents) | The intent ids the inspector lists. |
| fn | [`paint_user_combo`](#method-paint_user_combo) | The user pull-down under the intent label. |
| fn | [`generation`](#method-generation) | The graph generation a pour, a save, a clear, and a recall must match. |
| fn | [`advance_generation`](#method-advance_generation) | The next graph generation. |
| fn | [`land_poured`](#method-land_poured) | A stored pour for this generation. |
| fn | [`recall_is_current`](#method-recall_is_current) | Whether a generation is the one this desk is on. |
| fn | [`hold_mood`](#method-hold_mood) | The hold that keeps a poured graph off the footer mood. |
| fn | [`release_mood`](#method-release_mood) | The release after the footer switch changes. |
| fn | [`seat_footer_mood`](#method-seat_footer_mood) | The footer mood, seated only when this graph was not poured. |
| fn | [`begin_quiet_load`](#method-begin_quiet_load) | A quiet load. |
| fn | [`ui`](#method-ui) | The graph page. |
| fn | [`focus_palette`](#method-focus_palette) | A color bar's selection. |
| fn | [`take_stroke`](#method-take_stroke) | One picture stroke applied to the desk. |
| fn | [`view_offset`](#method-view_offset) | The picture's scroll offset. |
| fn | [`scroll_pending`](#method-scroll_pending) | Whether this frame already owns the scroll. |
| fn | [`view_room`](#method-view_room) | The farthest scroll the canvas can hold. |
| fn | [`place_view`](#method-place_view) | The offset the next frame seats. |
| fn | [`pan_picture`](#method-pan_picture) | A scroll from an unpainted press. |
| fn | [`seat_screen`](#method-seat_screen) | The screen point of one seat. |
| fn | [`drawn_xy`](#method-drawn_xy) | The place the picture draws for one id. |
| fn | [`keep_zoom_place`](#method-keep_zoom_place) | The scroll after a zoom change. |
| fn | [`relative_offset`](#method-relative_offset) | The scroll that keeps the same picture point under the viewport center. |
| fn | [`cover_view`](#method-cover_view) | The offset after the canvas grows to cover the view. |
| fn | [`place_scroll`](#method-place_scroll) | The scroll stored for the next frame and for the current offset. |
| fn | [`nodes_in_view`](#method-nodes_in_view) | The seat ids inside the viewport. |
| fn | [`left_the_pane`](#method-left_the_pane) | Whether a node that was inside has left. |
| fn | [`in_view`](#method-in_view) | Whether a drawn seat sits in the viewport, with two pixels of slack. |
| fn | [`scroll_node_to_center`](#method-scroll_node_to_center) | The scroll that puts one node at the center of the view. |
| fn | [`center_graph`](#method-center_graph) | The scroll that puts the cluster midpoint at the center of the view. |
| fn | [`open_off_view`](#method-open_off_view) | The canvas growth for a node outside the viewport. |
| fn | [`off_view_spots`](#method-off_view_spots) | The screen spots of the seats the picture draws. |
| fn | [`cluster_spot`](#method-cluster_spot) | The midpoint of the drawn seats. |
| fn | [`choose`](#method-choose) | The selection change for one id. |
| fn | [`last_intent`](#method-last_intent) | The last picked id that is an intent. |
| fn | [`sync_words`](#method-sync_words) | The meat words in the selection. |
| fn | [`center`](#method-center) | An inspector click brought to the middle of the view. |
| fn | [`focus`](#method-focus) | The closer picture for one intent. |
| fn | [`zero_showing`](#method-zero_showing) | Clear Turns on this desk. |
| fn | [`release_focus`](#method-release_focus) | The return from the closer picture. |
| fn | [`marked_layout_word`](#method-marked_layout_word) | The layout button the bar marks. |
| fn | [`act_deep`](#method-act_deep) | Whether PIN or REJECT should wear the deep red fill. |
| fn | [`sync_layout_mark`](#method-sync_layout_mark) | The strip page that matches the closer picture. |
| fn | [`show_focus_layout`](#method-show_focus_layout) | The neighborhood laid out for the closer picture. |
| fn | [`shown_copy`](#method-shown_copy) | A model of the open neighborhood. |
| fn | [`paint_menu`](#method-paint_menu) | The act menu at the stored point. |
| fn | [`exclude_selected`](#method-exclude_selected) | Include or exclude for the selected intent. |
| fn | [`color_selected`](#method-color_selected) | The stored intent color applied to the selection. |
| fn | [`split_picked`](#method-split_picked) | Split on the picked meat words. |
| fn | [`merge_picked`](#method-merge_picked) | Merge on the picked meat words. |
| fn | [`promote_picked`](#method-promote_picked) | Promote on the picked meat words. |
| fn | [`reseat_close`](#method-reseat_close) | The closer picture after a promote. |
| fn | [`demote_picked`](#method-demote_picked) | Demote on the picked intents. |
| fn | [`mark_intents`](#method-mark_intents) | Pin or reject on the picked intents. |
| fn | [`seat_apart`](#method-seat_apart) | The new intent placed beside the intent that held the word. |
| fn | [`rewrite_held`](#method-rewrite_held) | One id replaced in the held rows for a layout word. |
| fn | [`paint_caution`](#method-paint_caution) | The yellow caution under the strip. |
| fn | [`poll_place`](#method-poll_place) | The waiting page-10 click. |
| fn | [`finish_place`](#method-finish_place) | The page-10 click after the wait. |
| fn | [`click_canvas`](#method-click_canvas) | A page-10 click turned into a force layout. |
| fn | [`layout_focus`](#method-layout_focus) | The focus id for a layout place. |
| fn | [`show_page`](#method-show_page) | A numbered page. |
| fn | [`seat_layout`](#method-seat_layout) | One layout applied to the wide picture. |
| fn | [`reset_layout`](#method-reset_layout) | The open layout placed again. |
| fn | [`reset_neighborhood`](#method-reset_neighborhood) | The closer picture laid out again. |
| fn | [`keep_open_mood`](#method-keep_open_mood) | A bare mood intent kept after the layout is reset. |
| fn | [`land_walk`](#method-land_walk) | One landed turn placed on the seats. |
| fn | [`separate_overlaps`](#method-separate_overlaps) | A family that stayed on its prior point and now overlaps, moved to the fresh place. |
| fn | [`seat_family`](#method-seat_family) | One id and its meat words moved to the fresh places. |
| fn | [`seat_on`](#method-seat_on) | One existing seat moved to a point. |
| fn | [`overlaps_another`](#method-overlaps_another) | Whether one node's box hits a node outside its family. |
| fn | [`span_of`](#method-span_of) | The box of one seat. |
| fn | [`reseat`](#method-reseat) | The seats brought up to the painted ids. |
| fn | [`seated_matches`](#method-seated_matches) | Whether the noted edition is the model's current edition. |
| fn | [`note_seated`](#method-note_seated) | The edition whose seats already cover the painted ids. |
| fn | [`drop_seat_post`](#method-drop_seat_post) | A load or a pour throwing away an in-flight place. |
| fn | [`place_uncovered`](#method-place_uncovered) | The seats placed when the picture does not cover the painted ids. |
| fn | [`post_seat`](#method-post_seat) | A seat job posted once for this edition. |
| fn | [`post_sink`](#method-post_sink) | A sink job posted once for this stamp. |
| fn | [`sink_stamp`](#method-sink_stamp) | The stamp of the model edition, the sink window, and the sink cards. |
| fn | [`post_job`](#method-post_job) | One job sent on the seat lane. |
| fn | [`poll_lane`](#method-poll_lane) | The notes waiting on the seat lane. |
| fn | [`apply_note`](#method-apply_note) | One note from the seat lane. |
| fn | [`settle_drag`](#method-settle_drag) | A finished node drag recorded once. |
| fn | [`remember_active`](#method-remember_active) | The open layout's seats stored under that layout word. |
| fn | [`forget_word`](#method-forget_word) | The held seats for one layout word, dropped. |
| fn | [`copy_held`](#method-copy_held) | A copy of the seats held for one layout word. |
| fn | [`press`](#method-press) | One control-strip name. |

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

### menu_born

<a id="member-menu_born"></a>

```rust
menu_born: bool
```

The menu was stored on this frame. That click does not close it.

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

The stored palette index.
When at is from 0 through 99 it stores at on the desk.
Any other index leaves the stored index as it stands.
It does not change the model, the slots, or the picture.
at is the index to store.
It returns nothing.

### palette_at

<a id="method-palette_at"></a>

```rust
pub fn palette_at(&self) -> i32
```

The last palette index stored on this desk.
It reads that index and does not change the desk, the model, or the slots.
palette_at is not a parameter.
It returns that index, and -1 means none yet.

### bind_palette_user

<a id="method-bind_palette_user"></a>

```rust
pub fn bind_palette_user(&mut self, user: &str)
```

The call that binds the palette slots to one login.
It passes user to the slots' bind_user.
It does not change the model, the seats, or the picture in this function.
user is the login passed to the slots.
It returns nothing.

### recall_divider

<a id="method-recall_divider"></a>

```rust
pub fn recall_divider(&mut self, per_mille: u16)
```

The stored divider share.
It passes per_mille to the divider's recall.
It does not arm a save and does not change the picture or the seats.
per_mille is the stored share passed to the divider.
It returns nothing.

### layout_word

<a id="method-layout_word"></a>

```rust
pub fn layout_word(&self) -> &'static str
```

The word of the open layout.
It reads the layout kind's word and does not change the desk, the layout, or the seats.
layout_word is not a parameter.
It returns that word.

### adopt_kind

<a id="method-adopt_kind"></a>

```rust
pub fn adopt_kind(&mut self, word: &str)
```

The open layout, set from a word before any nodes are placed.
An unknown word returns and leaves the open layout, the page, and the seats.
A known word stores that kind, sets the strip page to 11 for layered, 13 for radial, or 12 for force, and stores the same kind and page as the held layout.
It does not place seats and does not change the model.
word is the layout name.
It returns nothing.

### absorb_seats

<a id="method-absorb_seats"></a>

```rust
pub fn absorb_seats(&mut self, rows: &[(String, String, i32, i32)])
```

The seats read from stored rows.
It clears the held seats.
It skips an unknown layout word and skips an empty name.
It groups the remaining seats by the layout word, and a repeated id in the same layout replaces that seat's x and y.
It copies the open layout's held rows onto the showing seats and sets the seat hold when that copy exists.
It clears the walk seats and drops the seat post.
It does not change rows.
rows is the list of layout word, painted id, x, and y.
It returns nothing.

### seat_rows

<a id="method-seat_rows"></a>

```rust
pub fn seat_rows(&self) -> Vec<(String, i32, i32)>
```

The open seats as id, x, and y.
It maps each showing seat to that triple and does not change the desk or the seats.
seat_rows is not a parameter.
It returns the triples.

### begin_load

<a id="method-begin_load"></a>

```rust
pub(crate) fn begin_load(&mut self)
```

The start of a load.
It sets the relay flag, clears the dirty flag, clears the showing seats and the held seats, stores an empty walk list, and drops the seat post.
It does not change the model or the zoom.
It has no parameters.
It returns nothing.

### finish_load

<a id="method-finish_load"></a>

```rust
pub(crate) fn finish_load(&mut self)
```

The end of a load.
When the relay flag is clear it returns and leaves the desk.
Otherwise it clears that flag and asks for a save.
It does not move the seats.
It has no parameters.
It returns nothing.

### take_divider_save

<a id="method-take_divider_save"></a>

```rust
pub fn take_divider_save(&mut self) -> Option<u16>
```

The divider share the operator just set, taken once.
It returns whatever the divider's take_save returns.
It does not change the seats or the picture.
It has no parameters.
It returns that share, or nothing when no save is waiting.

### seat_type

<a id="method-seat_type"></a>

```rust
pub fn seat_type(&mut self, points: i32)
```

The type size the control bar seats.
It stores points on the inspector and on the picture, and a value below 8 is stored as 8.
It does not move the seats or change the pull-down names.
points is the size the bar asked for.
It returns nothing.

### show_users

<a id="method-show_users"></a>

```rust
pub fn show_users(&mut self, names: &[String], selected: &str)
```

The fill of this desk's user pull-down.
It marks the fill in progress, stores the distinct names, and keeps selected only when that name is listed and is not empty.
Otherwise it clears the shown name.
It writes the hover tip from selected even when that name is not listed, then clears the fill mark.
It does not increment the pick count and does not set a pick.
names is the connected names.
selected is the name to show, or empty to clear the index.
It returns nothing.

### choose_user

<a id="method-choose_user"></a>

```rust
pub fn choose_user(&mut self, name: &str)
```

The combo listener.
A fill in progress, or an empty name, returns and leaves the pick.
Otherwise it stores name as the shown name and writes the hover tip.
When the shown name was already name, or the desk has not heard a shell focus, it returns without a pick.
Otherwise it increments the pick count, stores name as the chosen name, and sets the pick.
It does not change the model or the seats.
name is the name the combo reported.
It returns nothing.

### take_user_pick

<a id="method-take_user_pick"></a>

```rust
pub fn take_user_pick(&mut self) -> Option<String>
```

The name chosen this frame, taken once.
It takes the waiting pick and leaves the shown name, the tip, and the pick count.
It has no parameters.
It returns that name, or nothing when this frame did not choose.

### take_model_ask

<a id="method-take_model_ask"></a>

```rust
pub fn take_model_ask(&mut self) -> bool
```

The model ask, taken once.
It reads the model ask, clears it, and does not change the model or the note.
It has no parameters.
It returns whether MODEL was waiting.

### take_load_ask

<a id="method-take_load_ask"></a>

```rust
pub fn take_load_ask(&mut self) -> bool
```

The load ask, taken once.
It reads the load ask, clears it, and does not change the model or the seats.
It has no parameters.
It returns whether LOAD was waiting.

### take_stop_ask

<a id="method-take_stop_ask"></a>

```rust
pub fn take_stop_ask(&mut self) -> bool
```

The stop ask, taken once.
It reads the stop ask, clears it, and does not change the model or the seats.
It has no parameters.
It returns whether STOP was waiting.

### ask_save

<a id="method-ask_save"></a>

```rust
pub fn ask_save(&mut self)
```

The method `ask_save` asks the window to store the graph.
It sets the save ask. The model stays. The call returns nothing.

### take_save_ask

<a id="method-take_save_ask"></a>

```rust
pub fn take_save_ask(&mut self) -> bool
```

The save ask, taken once.
It reads the save ask, clears it, and does not change the model or the seats.
It has no parameters.
It returns whether a completed act asked for a save.

### take_keep_ask

<a id="method-take_keep_ask"></a>

```rust
pub fn take_keep_ask(&mut self) -> bool
```

The keep ask, taken once.
It reads the keep ask, clears it, and does not change the seats.
It has no parameters.
It returns whether a node drag asked to keep the seats.

### filter

<a id="method-filter"></a>

```rust
pub fn filter(&self) -> &str
```

The inspector filter word.
It reads the filter and does not change the desk, the model, or the allow list.
filter is not a parameter.
It returns that word.

### seat_sink

<a id="method-seat_sink"></a>

```rust
pub fn seat_sink(&mut self, window: i32, seats: Vec<crate::graph::sink::Seat>)
```

The selected cell window and the canvas cards.
It stores window and seats, marks the sink seated, and fills the allow list when the filter is REICHENBACH.
It does not change the picture seats or the page.
window is the cell's model window.
seats are the canvas cards the slot walk measures.
It returns nothing.

### allow

<a id="method-allow"></a>

```rust
pub fn allow(&mut self, ids: &[String])
```

The host allow list.
It clears the list, then pushes each id that is not empty and not already kept.
It does not change ids, the model, or the filter.
ids is the list the host allowed.
It returns nothing.

### allowed

<a id="method-allowed"></a>

```rust
pub fn allowed(&self, id: &str) -> bool
```

Whether one id is on the allow list.
It is true when id equals a kept id.
It does not change the list or the desk.
id is the id to test.
It returns that match.

### fill_reichenbach

<a id="method-fill_reichenbach"></a>

```rust
fn fill_reichenbach(&mut self)
```

The allow list for the REICHENBACH lens.
When the host has not seated a cell window it returns and leaves the list.
On the egui thread it posts a sink job and leaves the last list.
Otherwise it computes the allowed ids from the model, the window, and the sink seats, then stores that list.
It does not change the filter or the picture seats.
It has no parameters.
It returns nothing.

### store

<a id="method-store"></a>

```rust
pub fn store(&mut self, group: &str, ink: &str)
```

One palette ink for a group.
An empty group or an empty ink returns and leaves the palette.
A group already stored replaces that ink.
Any other pair is appended.
It does not change the model colors or the slots.
group is the palette group.
ink is the color text.
It returns nothing.

### stored

<a id="method-stored"></a>

```rust
pub fn stored(&self, group: &str) -> Option<&str>
```

The ink stored for one group.
It finds the pair whose group equals group and does not change the palette.
group is the group to read.
It returns that ink, or nothing when the group is absent.

### caution_line

<a id="method-caution_line"></a>

```rust
pub fn caution_line(&self) -> Option<&str>
```

The yellow reason under the actions.
It reads the caution and does not change the desk.
caution_line is not a parameter.
It returns that line, or nothing when the line is empty.

### listed_intents

<a id="method-listed_intents"></a>

```rust
fn listed_intents(&self) -> Vec<String>
```

The intent ids the inspector lists.
When the filter is REICHENBACH it keeps only ids that are in the allow list.
Otherwise it keeps every intent id.
It does not change the model, the filter, or the allow list.
It has no parameters.
It returns those ids.

### paint_user_combo

<a id="method-paint_user_combo"></a>

```rust
fn paint_user_combo(&mut self, ui: &mut egui::Ui)
```

The user pull-down under the intent label.
It clears the painted combo rect.
When the parent bar or BB2 is closed it returns.
It takes the closed combo width from the available column and returns when that width is below 1.
It sets the font from the inspector type size, with a floor of 8, and centers the combo in the column.
The combo lists the user names, a click on a name that is not already selected is passed to the combo listener, and the painted rect is stored.
It does not change the model or the seats.
ui is the column under the badge.
It returns nothing.

### generation

<a id="method-generation"></a>

```rust
pub(crate) fn generation(&self) -> u64
```

The graph generation a pour, a save, a clear, and a recall must match.
It reads the generation and does not change the desk.
generation is not a parameter.
It returns that generation.

### advance_generation

<a id="method-advance_generation"></a>

```rust
pub(crate) fn advance_generation(&mut self) -> u64
```

The next graph generation.
It adds one to the generation with wrapping and does not change the model, the seats, or the mood hold.
It has no parameters.
It returns the generation it stored.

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

A stored pour for this generation.
A generation other than this desk's generation returns false before the model replace, before ignore_mood, and before the footer hold.
When the stored model has at least one intent it replaces the desk model and absorbs seats.
After that check, whether or not the model was replaced, it tells the model to ignore mood, holds the footer mood, and returns true.
It does not change an older generation's desk.
generation is the pour's generation.
model is the stored graph.
seats are the stored seat rows.
It returns whether this pour landed.

### recall_is_current

<a id="method-recall_is_current"></a>

```rust
pub(crate) fn recall_is_current(&self, generation: u64) -> bool
```

Whether a generation is the one this desk is on.
It compares generation with the desk generation and does not change the desk or the model.
generation is the generation to test.
It returns that match.

### hold_mood

<a id="method-hold_mood"></a>

```rust
pub fn hold_mood(&mut self)
```

The hold that keeps a poured graph off the footer mood.
It sets the mood hold and does not change the model or the seats.
It has no parameters.
It returns nothing.

### release_mood

<a id="method-release_mood"></a>

```rust
pub fn release_mood(&mut self)
```

The release after the footer switch changes.
It clears the mood hold and does not change the model.
It has no parameters.
It returns nothing.

### seat_footer_mood

<a id="method-seat_footer_mood"></a>

```rust
pub fn seat_footer_mood(&mut self, mood_on: bool, mood_line: &str)
```

The footer mood, seated only when this graph was not poured.
When the mood hold is set it returns and leaves the model.
Otherwise it splits mood_line into mood words and seats that mood on the model.
It does not change the seats or the filter.
mood_on is the footer switch.
mood_line is the footer text.
It returns nothing.

### begin_quiet_load

<a id="method-begin_quiet_load"></a>

```rust
pub(crate) fn begin_quiet_load(&mut self, mood_on: bool)
```

A quiet load.
When mood_on is false it tells the model to ignore mood, arms a mood turn, and holds the footer.
A true mood_on skips those three steps.
It then vacates the model and begins the load.
It does not change the zoom.
mood_on is whether the footer mood is live.
It returns nothing.

### ui

<a id="method-ui"></a>

```rust
pub fn ui(&mut self, ui: &mut egui::Ui, mood_on: bool, mood_line: &str)
```

The graph page.
It polls a waiting page-10 place and the seat lane, seats the footer mood, fits the palette span, and seals palette ink onto the model.
It syncs the layout mark and reseats.
When a seat job or a sink job is waiting it asks egui to repaint.
It paints the north bar with the strip for the current filter, runs a reported press, paints the caution, the intent badge, and the user pull-down, and records the bar rect.
It opens a gap when the share row starts below the cursor.
It uses the visible clip when that clip is at least one pixel in each direction, and otherwise the full row.
It stores the share height, asks the divider for the picture width, and keeps eleven pixels for the bar.
When the strip zoom changed it remembers the nodes in view, stores the zoom, fits the canvas, and keeps the zoom place.
It fills the picture ground.
On a home scroll it centers the graph, grows the canvas for off-view nodes, and queues a zero follow when none is set.
A follow offset grows the canvas to cover the view, clears the stored scroll state, and scrolls to that offset.
The picture paints with the REICHENBACH filter and the allow list, and this function takes the stroke.
It records the scroll offset, the picture rect, and the scroll id, and paints the orange frame inset inside the portal.
It paints the divider when the bar is at least one pixel, and the inspector when its width is at least one pixel.
An inspector choice clears the note, chooses that id, and centers it.
It paints the act menu and, when the note is not empty, the note label.
When the palette chooser is open it paints that chooser and focuses a returned color index.
It does not write a file.
ui is the egui surface.
mood_on is the footer switch.
mood_line is the footer text.
It returns nothing.

### focus_palette

<a id="method-focus_palette"></a>

```rust
fn focus_palette(&mut self, index: i32)
```

A color bar's selection.
It asks the slots for the names that wear index.
An empty name list returns and leaves the selection and the view.
Otherwise it scrolls the last name to the center, then chooses each name, with the add flag set after the first.
It does not change the slot inks.
index is the color bar index.
It returns nothing.

### take_stroke

<a id="method-take_stroke"></a>

```rust
fn take_stroke(&mut self, stroke: crate::graph::picture::Stroke)
```

One picture stroke applied to the desk.
A nudge while the closer picture is open shifts that close seat.
A nudge on the wide picture moves the seat group, marks the seats dirty, fits the canvas, queues a scroll that reveals the move, clears the note, and chooses the id.
A pan moves the viewport and leaves the seats.
A menu on an intent stores the menu point, marks that menu as born this frame, and chooses that id.
On page 10, when the stroke is not an add-click and not a focus, a place on an intent waits half a second and a place elsewhere clicks the canvas, and this function then returns.
A select clears the note.
A focus clears the pending place and opens the closer picture.
Any other select chooses the id, and a plain click on an already picked pinned intent toggles the pin and asks to save.
A keep while the closer picture is closed marks the seats dirty.
It then settles a finished drag.
It does not write a file.
stroke is the picture's report for this frame.
It returns nothing.

### view_offset

<a id="method-view_offset"></a>

```rust
pub fn view_offset(&self) -> egui::Vec2
```

The picture's scroll offset.
It reads the picture offset and does not change the desk or the zoom.
view_offset is not a parameter.
It returns that offset.

### scroll_pending

<a id="method-scroll_pending"></a>

```rust
pub fn scroll_pending(&self) -> bool
```

Whether this frame already owns the scroll.
It is true when a home scroll is waiting or a follow offset is waiting.
It does not change the desk.
scroll_pending is not a parameter.
It returns that flag.

### view_room

<a id="method-view_room"></a>

```rust
pub fn view_room(&self) -> egui::Vec2
```

The farthest scroll the canvas can hold.
It subtracts the view size from the canvas size and floors each part at zero.
It does not change the canvas or the view.
view_room is not a parameter.
It returns that room.

### place_view

<a id="method-place_view"></a>

```rust
pub fn place_view(&mut self, offset: egui::Vec2)
```

The offset the next frame seats.
It stores offset with each negative part replaced by zero.
It does not change the zoom or the seats.
offset is the scroll to seat.
It returns nothing.

### pan_picture

<a id="method-pan_picture"></a>

```rust
fn pan_picture(&mut self, dx: f32, dy: f32)
```

A scroll from an unpainted press.
It subtracts dx from the horizontal offset and dy from the vertical offset, floors each part at zero, and caps each part at the canvas room.
It stores that offset as the next scroll.
It does not change the seats.
dx is the horizontal pointer move in screen pixels.
dy is the vertical pointer move in screen pixels.
It returns nothing.

### seat_screen

<a id="method-seat_screen"></a>

```rust
fn seat_screen(&self, id: &str) -> (f32, f32)
```

The screen point of one seat.
It reads the drawn place and returns zero and zero when that place is missing.
Otherwise it returns the picture's screen spot for that place.
It does not change the desk.
id is the seat to read.
It returns the screen x and y.

### drawn_xy

<a id="method-drawn_xy"></a>

```rust
fn drawn_xy(&self, id: &str) -> Option<(i32, i32)>
```

The place the picture draws for one id.
A close-ring place wins and is returned.
While a closer picture is open, an id that picture does not show returns nothing.
Otherwise it returns the x and y of the matching seat, or nothing when the id is not seated.
It does not change the seats.
id is the node to read.
It returns that place.

### keep_zoom_place

<a id="method-keep_zoom_place"></a>

```rust
fn keep_zoom_place(&mut self, prior: i32, held: &[String])
```

The scroll after a zoom change.
When prior is below 1, or the view is below one pixel in either direction, it returns.
When a picked intent exists it scrolls that intent to the center.
Otherwise it scrolls by the relative offset of prior.
When an id in held has left the pane it centers the graph.
It does not change the seats.
prior is the zoom before the change.
held is the ids that were inside the view.
It returns nothing.

### relative_offset

<a id="method-relative_offset"></a>

```rust
fn relative_offset(&self, prior: i32) -> (f32, f32)
```

The scroll that keeps the same picture point under the viewport center.
It scales the old center by the new zoom over prior, then subtracts half the view.
It does not change the offset or the zoom.
prior is the zoom before the change.
It returns the next horizontal and vertical offsets.

### cover_view

<a id="method-cover_view"></a>

```rust
fn cover_view(&mut self, mut nx: f32, mut ny: f32) -> egui::Vec2
```

The offset after the canvas grows to cover the view.
It floors nx and ny at zero.
When the offset plus the view is wider or taller than the canvas it grows the canvas, and it grows the remembered size when the new size is larger.
It then caps the offset at the canvas room.
It does not shrink the canvas and does not change the seats.
nx is the horizontal offset.
ny is the vertical offset.
It returns the capped offset.

### place_scroll

<a id="method-place_scroll"></a>

```rust
fn place_scroll(&mut self, nx: f32, ny: f32)
```

The scroll stored for the next frame and for the current offset.
It covers nx and ny, stores that vector as the follow scroll, and copies it onto the picture offset.
It does not change the seats.
nx is the horizontal offset.
ny is the vertical offset.
It returns nothing.

### nodes_in_view

<a id="method-nodes_in_view"></a>

```rust
fn nodes_in_view(&self) -> Vec<String>
```

The seat ids inside the viewport.
When the view is below one pixel in either direction it returns an empty list.
Otherwise it keeps each seat id that sits in the view.
It does not change the seats or the offset.
It has no parameters.
It returns those ids.

### left_the_pane

<a id="method-left_the_pane"></a>

```rust
fn left_the_pane(&self, held: &[String]) -> bool
```

Whether a node that was inside has left.
It is true when some id in held is still seated and is not in the view.
It does not change the desk.
held is the ids that were inside.
It returns that test.

### in_view

<a id="method-in_view"></a>

```rust
fn in_view(&self, id: &str) -> bool
```

Whether a drawn seat sits in the viewport, with two pixels of slack.
A missing drawn place returns false.
Otherwise it subtracts the scroll offset from the screen spot and tests that point against the view, expanded by two pixels on each side.
It does not change the desk.
id is the seat to test.
It returns that test.

### scroll_node_to_center

<a id="method-scroll_node_to_center"></a>

```rust
fn scroll_node_to_center(&mut self, id: &str)
```

The scroll that puts one node at the center of the view.
When the view is below one pixel in either direction it returns.
Up to three times it reads the drawn place, and when that place is left of or above the center it grows the picture pan and fits the canvas.
It then scrolls so the screen spot sits at the center.
It does not change the seats.
id is the node to center.
It returns nothing.

### center_graph

<a id="method-center_graph"></a>

```rust
fn center_graph(&mut self)
```

The scroll that puts the cluster midpoint at the center of the view.
When the view is below one pixel, or the cluster spot is missing, it returns.
Up to three times it grows the picture pan when the spot is left of or above the center, and fits the canvas.
It then scrolls so that spot sits at the center.
It does not change the seats.
It has no parameters.
It returns nothing.

### open_off_view

<a id="method-open_off_view"></a>

```rust
fn open_off_view(&mut self)
```

The canvas growth for a node outside the viewport.
When the view is below one pixel it returns.
It fits the canvas, then for each drawn screen spot that is outside the view it extends the far edge by a 32 pixel margin.
It raises the canvas width and height when the far edge is larger, and raises the remembered grown size to match.
It does not shrink the canvas and does not move the seats.
It has no parameters.
It returns nothing.

### off_view_spots

<a id="method-off_view_spots"></a>

```rust
fn off_view_spots(&self) -> Vec<(f32, f32)>
```

The screen spots of the seats the picture draws.
It skips a seat with no drawn place and pushes the screen spot of each other seat.
It does not change the seats.
It has no parameters.
It returns those spots.

### cluster_spot

<a id="method-cluster_spot"></a>

```rust
fn cluster_spot(&self) -> Option<(i32, i32)>
```

The midpoint of the drawn seats.
It tracks the minimum and maximum layout spots of seats that have a drawn place.
When none do, it returns nothing.
Otherwise it returns the average of the minimum and maximum on each axis.
It does not change the seats.
It has no parameters.
It returns that midpoint.

### choose

<a id="method-choose"></a>

```rust
fn choose(&mut self, id: &str, more: bool)
```

The selection change for one id.
When more is false it replaces the pick with id and selects id when id is an intent.
When more is true and id is already picked it removes that id and, if it was selected, selects the last remaining intent.
When more is true and id is new it appends id and selects it when it is an intent.
It then rebuilds the meat-word list from the pick.
It does not move the seats.
id is the id to choose.
more is true when the click adds to the selection.
It returns nothing.

### last_intent

<a id="method-last_intent"></a>

```rust
fn last_intent(&self) -> Option<String>
```

The last picked id that is an intent.
It walks the pick from the end and does not change the selection.
It has no parameters.
It returns that id, or nothing when no picked id is an intent.

### sync_words

<a id="method-sync_words"></a>

```rust
fn sync_words(&mut self)
```

The meat words in the selection.
It keeps each picked id that is not an intent and is a node, and replaces the word list with that result.
It does not change the pick or the model.
It has no parameters.
It returns nothing.

### center

<a id="method-center"></a>

```rust
fn center(&mut self, id: &str)
```

An inspector click brought to the middle of the view.
When id is not an intent, or is not picked, it returns and leaves the scroll.
Otherwise it scrolls that node to the center.
It does not change the zoom or the seats.
id is the intent to center.
It returns nothing.

### focus

<a id="method-focus"></a>

```rust
fn focus(&mut self, id: &str)
```

The closer picture for one intent.
When id is not an intent it returns.
It keeps the zoom.
On the first open it stores the current layout and the page for that layout, and holds the picture frame.
When id is a new focus it advances the focus wave and clears the focus layout name.
It stores the focus, chooses id, shows the held page, and places the close ring.
On an opening it lays out that neighborhood with the open layout.
On the same intent it only syncs the layout mark.
It then centers id.
It does not change the stored wide-picture seats.
id is the intent to open.
It returns nothing.

### zero_showing

<a id="method-zero_showing"></a>

```rust
pub(crate) fn zero_showing(&mut self)
```

Clear Turns on this desk.
It remembers seated bare mood intents and whether mood is live, vacates the model, and adds back each bare mood intent the vacant model dropped.
A bare mood intent added back while mood is not live is excluded.
It clears the showing seats and the held seats, clears the dirty and relay flags, stores an empty walk list, zeros the inspector pending count, and releases the closer picture.
When the mood is not new it seats the mood line again.
It does not change the zoom, the filter, or the user pull-down.
It has no parameters.
It returns nothing.

### release_focus

<a id="method-release_focus"></a>

```rust
fn release_focus(&mut self)
```

The return from the closer picture.
When no focus is open it returns.
It restores the held page and the held layout, advances the focus wave, and clears the focus layout name and the focus id.
A held frame offset is restored onto the scroll.
It clears the quiet layout mark.
It does not change the zoom or the stored seats.
It has no parameters.
It returns nothing.

### marked_layout_word

<a id="method-marked_layout_word"></a>

```rust
fn marked_layout_word(&self) -> Option<&'static str>
```

The layout button the bar marks.
A page outside 10 through 13 marks none. The opening ring marks none.
A closer choice marks that layout. An open picture marks the layout that stores the seats.
It does not paint and it does not change the page.
It returns `LAYERED`, `FORCE`, `RADIAL`, or nothing.

### act_deep

<a id="method-act_deep"></a>

```rust
fn act_deep(&self, pin: bool) -> bool
```

Whether PIN or REJECT should wear the deep red fill.
It skips a picked id the model does not still hold. An empty remaining pick is not deep.
Deep is true when at least one intent remains and every remaining intent is already pinned, or already rejected.
`pin` true reads the pin mark. False reads the reject mark.
It does not change the model. It returns that flag.

### sync_layout_mark

<a id="method-sync_layout_mark"></a>

```rust
fn sync_layout_mark(&mut self)
```

The strip page that matches the closer picture.
When a focus layout name is set it shows page 11 for layered, 13 for radial, and 12 otherwise, and clears the quiet mark.
When a focus is open and no layout name is set it shows the held page and marks the layout quiet.
Otherwise it clears the quiet mark.
It does not change the seats or the wide layout kind.
It has no parameters.
It returns nothing.

### show_focus_layout

<a id="method-show_focus_layout"></a>

```rust
fn show_focus_layout(&mut self, kind: layout::LayoutKind)
```

The neighborhood laid out for the closer picture.
When no focus is open it returns.
It places the close ring, reads the focus anchor, advances the focus wave, and stores the layout name.
It places kind on a copy of the shown neighborhood and seats the close picture so the focus stays on the anchor.
It syncs the layout mark and centers the graph.
It does not replace the wide-picture seats.
kind is the layout to apply to the neighborhood.
It returns nothing.

### shown_copy

<a id="method-shown_copy"></a>

```rust
fn shown_copy(&self) -> GraphModel
```

A model of the open neighborhood.
When no focus is open it returns a new empty model for the same conversation.
Otherwise it copies the focus, each other intent the focus shows, the meat words those intents show, and any shown meat word that no copied intent already holds.
It then copies edges whose both ends are in that set.
It does not change the desk model.
It has no parameters.
It returns that copy.

### paint_menu

<a id="method-paint_menu"></a>

```rust
fn paint_menu(&mut self, ui: &mut egui::Ui)
```

The act menu at the stored point.
When no menu is open it returns.
It paints Include or Exclude from the selected id's excluded flag, and Color.
A click on Include or Exclude runs that act and closes the menu.
A click on Color colors the selection and closes the menu.
A click outside the menu closes it. The click that opened the menu does not close it.
Escape closes the menu.
ui is the egui surface.
It returns nothing.

### exclude_selected

<a id="method-exclude_selected"></a>

```rust
fn exclude_selected(&mut self)
```

Include or exclude for the selected intent.
When nothing is selected it stores the model's exclude block, or the sentence that exclude acts on an intent, and returns.
A block from the model is stored and it returns.
Otherwise it includes an excluded id or excludes the id, clears the caution, and asks to save.
It does not change the seats.
It has no parameters.
It returns nothing.

### color_selected

<a id="method-color_selected"></a>

```rust
fn color_selected(&mut self)
```

The stored intent color applied to the selection.
When the selection is missing or is not an intent it stores the model's color block, or the sentence that color acts on an intent, and returns.
When no intent ink is stored it stores the sentence that asks for a palette color and returns.
Otherwise it sets that ink on the intent and clears the caution.
It does not ask to save.
It has no parameters.
It returns nothing.

### split_picked

<a id="method-split_picked"></a>

```rust
fn split_picked(&mut self) -> bool
```

Split on the picked meat words.
It rebuilds the meat-word list.
When no meat word is picked it stores the model's split block, or the sentence that split acts on a meat word, and returns false.
Otherwise it splits each word the model allows, keeps the first block as the caution, and clears the caution when none blocked.
It does not move the seats.
It has no parameters.
It returns whether any split ran.

### merge_picked

<a id="method-merge_picked"></a>

```rust
fn merge_picked(&mut self) -> bool
```

Merge on the picked meat words.
It rebuilds the meat-word list.
When fewer than two meat words are picked it stores the model's merge block, or the sentence that merge acts on two meat words, and returns false.
Otherwise it merges each later word into the first when the model allows it, keeps the first block as the caution, and clears the caution when none blocked.
It does not move the seats.
It has no parameters.
It returns whether any merge ran.

### promote_picked

<a id="method-promote_picked"></a>

```rust
fn promote_picked(&mut self) -> bool
```

Promote on the picked meat words.
It rebuilds the meat-word list.
When no meat word is picked it stores the first block from the picked intents, or a block with no id when no intent was picked, and returns false.
Otherwise it promotes each word the model allows, seats that new intent apart from its old home, keeps the first block as the caution, and clears the caution when none blocked.
When a promote runs while the closer picture is open, it lays that neighborhood out again so the new intent leaves the meat seat.
It has no parameters.
It returns whether any promote ran.

### reseat_close

<a id="method-reseat_close"></a>

```rust
fn reseat_close(&mut self)
```

The closer picture after a promote.
When no focus is open it returns and leaves the close ring.
Otherwise it drops that ring and lays the neighborhood out again.
The layout is the stored focus layout, or the wide layout when none is stored.
The new intent leaves the meat seat, so the next meat word stays outside that ring.
The wide seats stay. The focus stays.
It has no parameters.
It returns nothing.

### demote_picked

<a id="method-demote_picked"></a>

```rust
fn demote_picked(&mut self) -> bool
```

Demote on the picked intents.
It skips an id that is not an intent.
A block is kept as the first caution and that id is skipped.
A demote that runs drops the id from the pick, repairs the selection, and notes a release when that id is the focus.
It rebuilds the meat-word list, releases the closer picture when needed, and stores a block when no intent was seen.
It clears the caution when none blocked.
It does not place seats.
It has no parameters.
It returns whether any demote ran.

### mark_intents

<a id="method-mark_intents"></a>

```rust
fn mark_intents(&mut self, pin: bool) -> bool
```

Pin or reject on the picked intents.
A true pin uses the pin act and the Pin title.
A false pin uses the reject act and the Reject title.
It skips an id that is not an intent.
A block is kept as the first caution.
Otherwise it pins or rejects the id.
When no intent was seen it stores the model's block, or a sentence that the act needs an intent.
It clears the caution when none blocked.
It does not move the seats and does not ask to save.
pin is true to pin and false to reject.
It returns whether any mark ran.

### seat_apart

<a id="method-seat_apart"></a>

```rust
fn seat_apart(&mut self, id: &str, home: Option<&str>)
```

The new intent placed beside the intent that held the word.
When home is absent, or when home equals id, it returns and leaves the seats.
Otherwise the gap is the two diameters plus 48, and at least 96. The same gap is used on every layout.
For force, layered, and radial, a layout that has no seat for home is skipped.
The open layout moves id to the home's y and to the home's x plus that gap, or appends that seat, and sets the seat hold.
A held copy of a layout drops the old row for id and appends the apart seat. A layout with no held copy is left alone.
id is the new intent.
home is the intent that held the word.
It returns nothing.

### rewrite_held

<a id="method-rewrite_held"></a>

```rust
fn rewrite_held(&mut self, word: &str, id: &str, px: i32, py: i32)
```

One id replaced in the held rows for a layout word.
A word with no held rows returns. The other rows stay in order. The id is dropped and appended at the new x and y.
The showing seats are not written here.
word is the layout word. id is the row to replace. px is the horizontal seat. py is the vertical seat.
It returns nothing.

### paint_caution

<a id="method-paint_caution"></a>

```rust
fn paint_caution(&self, ui: &mut egui::Ui)
```

The yellow caution under the strip.
When the caution is empty it returns and paints nothing.
Otherwise it paints a brown frame and the caution text at the inspector type size, and a size below 8 is painted at 8.
It does not change the caution text.
ui is the column under the strip.
It returns nothing.

### poll_place

<a id="method-poll_place"></a>

```rust
fn poll_place(&mut self)
```

The waiting page-10 click.
When the pending time has been reached it finishes the place.
Otherwise it leaves the pending click.
It has no parameters.
It returns nothing.

### finish_place

<a id="method-finish_place"></a>

```rust
fn finish_place(&mut self)
```

The page-10 click after the wait.
It takes the pending point and, when one was stored, clicks the canvas at that x and y.
It leaves the page when nothing is pending.
It has no parameters.
It returns nothing.

### click_canvas

<a id="method-click_canvas"></a>

```rust
fn click_canvas(&mut self, x: i32, y: i32)
```

A page-10 click turned into a force layout.
When the page is not 10 it returns.
It sets the layout to force, sets the page to 1, places force seats at x and y, remembers those seats, asks to save, holds the seats, and clears the pending place.
It does not change the zoom.
x is the canvas x.
y is the canvas y.
It returns nothing.

### layout_focus

<a id="method-layout_focus"></a>

```rust
fn layout_focus(&self, kind: layout::LayoutKind) -> Option<String>
```

The focus id for a layout place.
It uses the first picked intent.
A radial layout uses that id, or the first intent when none is picked.
Any other layout uses only the picked intent.
It does not change the selection.
kind is the layout.
It returns that id, or nothing when a non-radial layout has no picked intent.

### show_page

<a id="method-show_page"></a>

```rust
fn show_page(&mut self, next: i32)
```

A numbered page.
Page 9, and any page outside 1 through 13, returns and leaves the page.
Otherwise it advances the focus wave, clears the focus layout name, and stores next.
Pages 11, 12, and 13 seat layered, force, and radial.
Any other accepted page only changes the strip page.
next is the page number.
It returns nothing.

### seat_layout

<a id="method-seat_layout"></a>

```rust
fn seat_layout(&mut self, kind: layout::LayoutKind, page: i32)
```

One layout applied to the wide picture.
When the open layout differs from kind it remembers the active seats first.
It stores kind and page, places that layout, and when held seats for that word exist and are not empty it lays them over the fresh seats and clears the note.
Otherwise it stores the fresh seats, remembers them, asks to save, and clears the note.
kind is the layout.
page is the strip page for that layout.
It returns nothing.

### reset_layout

<a id="method-reset_layout"></a>

```rust
fn reset_layout(&mut self)
```

The open layout placed again.
When a closer picture is open it lays that picture out again and returns.
The wide picture forgets the held seats for this layout word, places the layout, and remembers the seats.
It asks to save, zeros the picture pan and shift, ends a drag, clears the dirty flag, asks for a home scroll, clears a follow offset and the note, and keeps a bare mood intent.
It does not change the page and it does not change the zoom.
It has no parameters.
It returns nothing.

### reset_neighborhood

<a id="method-reset_neighborhood"></a>

```rust
fn reset_neighborhood(&mut self)
```

The closer picture laid out again.
When no focus is open it returns.
A chosen layout lays that layout on the neighborhood and keeps the focus anchor.
The opening ring drops a drag and places the ring from the stored wide seats.
The zoom is put back. The wide seats stay. The focus stays. The page stays.
It does not ask for a home scroll and it does not forget the wide seats.
It has no parameters.
It returns nothing.

### keep_open_mood

<a id="method-keep_open_mood"></a>

```rust
fn keep_open_mood(&mut self)
```

A bare mood intent kept after the layout is reset.
When none is seated it returns.
It adds each missing mood intent.
When nothing was added and every kept id already has a seat it returns.
Otherwise it places the open layout again and remembers those seats.
It does not change the page.
It has no parameters.
It returns nothing.

### land_walk

<a id="method-land_walk"></a>

```rust
pub(crate) fn land_walk(&mut self)
```

One landed turn placed on the seats.
An empty painted-id list clears the seats, stores an empty walk list, remembers that, and returns.
Otherwise it places the open layout.
An id missing from the prior seats is marked to move.
When a walk baseline exists, an id whose canonical place differs from the fresh place, or that has no canonical place, is also marked to move.
Each meat word of a moved intent is marked to move as well.
A moved id keeps the meat seat from that move.
An unmoved id keeps its prior x and y.
Any other fresh row is copied.
It separates overlaps, stores the fresh places as the walk seats, and remembers the active seats.
It does not change the model.
It has no parameters.
It returns nothing.

### separate_overlaps

<a id="method-separate_overlaps"></a>

```rust
fn separate_overlaps(&mut self, prior: &[Seat], fresh: &[Seat])
```

A family that stayed on its prior point and now overlaps, moved to the fresh place.
It passes at most once per fresh seat.
For each fresh row that still has a prior seat, still sits on that prior point, and overlaps another node, it seats that family from fresh.
It stops when a pass moves nothing.
It does not change prior or fresh.
prior is the seats before this place.
fresh is the layout just computed.
It returns nothing.

### seat_family

<a id="method-seat_family"></a>

```rust
fn seat_family(&mut self, id: &str, fresh: &[Seat])
```

One id and its meat words moved to the fresh places.
It seats id when fresh has that id.
When id is not an intent it returns.
Otherwise it seats each meat word of that intent at the fresh place.
It does not add a seat the seat update cannot find.
id is the intent or word to move.
fresh is the layout just computed.
It returns nothing.

### seat_on

<a id="method-seat_on"></a>

```rust
fn seat_on(&mut self, id: &str, x: i32, y: i32)
```

One existing seat moved to a point.
When id is seated it sets that seat's x and y.
When id is missing it leaves the seats.
It does not add a seat.
id is the seat to move.
x is the new x.
y is the new y.
It returns nothing.

### overlaps_another

<a id="method-overlaps_another"></a>

```rust
fn overlaps_another(&self, id: &str) -> bool
```

Whether one node's box hits a node outside its family.
A missing span returns false.
An intent's family is itself.
A meat word's family is its tether.
It skips that family intent, tests every other intent box, and tests every meat word except id.
The first hit returns true.
It does not move the seats.
id is the node to test.
It returns that hit.

### span_of

<a id="method-span_of"></a>

```rust
fn span_of(&self, id: &str) -> Option<[i32; 4]>
```

The box of one seat.
A missing seat returns nothing.
An intent box uses the gathered reach.
A meat word uses reach zero.
It builds left, top, right, and bottom around the seat from that box.
It does not change the seat.
id is the node to measure.
It returns that box.

### reseat

<a id="method-reseat"></a>

```rust
fn reseat(&mut self)
```

The seats brought up to the painted ids.
An empty model clears a non-empty seat list, remembers that, notes the edition, and returns.
During a load, a matching edition returns.
When the seats do not cover the painted ids it places the landed turn.
It then notes the edition and returns.
A seat hold clears that flag and returns without noting the edition.
A matching edition returns.
On the egui thread it posts a seat job and leaves the last seats.
Otherwise it places the uncovered seats.
It does not use the reset-layout path.
It has no parameters.
It returns nothing.

### seated_matches

<a id="method-seated_matches"></a>

```rust
fn seated_matches(&self) -> bool
```

Whether the noted edition is the model's current edition.
It compares the noted edition with the model's edition and does not change the desk.
It has no parameters.
It returns that match.

### note_seated

<a id="method-note_seated"></a>

```rust
fn note_seated(&mut self)
```

The edition whose seats already cover the painted ids.
It stores the model's edition and clears the seat wait.
It does not move the seats.
It has no parameters.
It returns nothing.

### drop_seat_post

<a id="method-drop_seat_post"></a>

```rust
fn drop_seat_post(&mut self)
```

A load or a pour throwing away an in-flight place.
It clears the noted edition and the posted edition, advances the seat wave, and clears the seat wait.
It does not move the seats.
It has no parameters.
It returns nothing.

### place_uncovered

<a id="method-place_uncovered"></a>

```rust
fn place_uncovered(&mut self)
```

The seats placed when the picture does not cover the painted ids.
It reads the held seats for the open layout and asks which seats to post.
When the seats stay it notes the edition.
When the new seats differ it stores them and remembers the layout, then notes the edition.
It does not post a lane job.
It has no parameters.
It returns nothing.

### post_seat

<a id="method-post_seat"></a>

```rust
fn post_seat(&mut self)
```

A seat job posted once for this edition.
When this edition was already posted it returns.
Otherwise it sends a seat job with the edition, the wave, the model, the seats, the held seats, the layout, and the pick.
It stores the posted edition, marks the desk as waiting, and sends the job.
It does not change the seats in this function.
It has no parameters.
It returns nothing.

### post_sink

<a id="method-post_sink"></a>

```rust
fn post_sink(&mut self)
```

A sink job posted once for this stamp.
When this stamp was already posted it returns.
Otherwise it sends a sink job with the edition, the window, the model, and the sink seats.
It stores the stamp, marks the desk as waiting, and sends the job.
It does not change the allow list in this function.
It has no parameters.
It returns nothing.

### sink_stamp

<a id="method-sink_stamp"></a>

```rust
fn sink_stamp(&self) -> u64
```

The stamp of the model edition, the sink window, and the sink cards.
It starts from the model edition, mixes in the window and the seat count, then mixes each card's user length, reply length, card length, and a one when the card is a head.
It does not change the sink seats.
It has no parameters.
It returns that stamp.

### post_job

<a id="method-post_job"></a>

```rust
fn post_job(&mut self, job: DeskJob)
```

One job sent on the seat lane.
When the lane is missing it opens one.
If the send fails it opens a fresh lane and sends the job that came back.
It does not apply the job on this thread.
job is the seat job or the sink job.
It returns nothing.

### poll_lane

<a id="method-poll_lane"></a>

```rust
fn poll_lane(&mut self)
```

The notes waiting on the seat lane.
When no lane is open it returns.
It drains every note.
A disconnected channel clears the lane, the posted stamps, and both wait flags.
It applies each note that arrived.
It does not send a new job.
It has no parameters.
It returns nothing.

### apply_note

<a id="method-apply_note"></a>

```rust
fn apply_note(&mut self, note: DeskNote)
```

One note from the seat lane.
A held note notes the edition when the wave and the edition still match.
A placed note returns when the wave or the edition differs.
Otherwise it stores the seats when they differ, remembers them, and notes the edition.
An allowed note returns when the edition differs.
Otherwise it stores those ids and clears the sink wait.
It does not apply a note from an older wave or an older edition.
note is the lane's reply.
It returns nothing.

### settle_drag

<a id="method-settle_drag"></a>

```rust
fn settle_drag(&mut self)
```

A finished node drag recorded once.
When the seats are not dirty, or the picture is still settling, it returns.
Otherwise it clears the dirty flag, remembers the seats, and asks to keep them and to save.
It does not move the seats.
It has no parameters.
It returns nothing.

### remember_active

<a id="method-remember_active"></a>

```rust
fn remember_active(&mut self)
```

The open layout's seats stored under that layout word.
It replaces the held rows for the open word, or appends them when that word is new.
It does not change the showing seats.
It has no parameters.
It returns nothing.

### forget_word

<a id="method-forget_word"></a>

```rust
fn forget_word(&mut self, word: &str)
```

The held seats for one layout word, dropped.
It keeps every other layout's rows.
word is the layout word to drop.
It returns nothing.

### copy_held

<a id="method-copy_held"></a>

```rust
fn copy_held(&self, word: &str) -> Option<Vec<Seat>>
```

A copy of the seats held for one layout word.
It finds that word and clones the rows.
It does not change the held seats.
word is the layout word.
It returns those seats, or nothing when the word is absent.

### press

<a id="method-press"></a>

```rust
fn press(&mut self, name: &str)
```

One control-strip name.
LAYERED, FORCE, and RADIAL show that layout on the closer picture when a focus is open, and otherwise seat that layout on the wide picture.
EVERYTHING releases a focus, or shows page 10 when no focus is open.
WHOLE sets the filter to WHOLE.
REICHENBACH sets that filter and fills the allow list.
PIN and REJECT mark the intents and ask to save when a mark ran.
RESET LAYOUT lays the closer picture out again when a focus is open, and otherwise places the selected layout on the wide picture.
SPLIT, MERGE, PROMOTE, and DEMOTE run that act and ask to save when it ran.
MODEL, LOAD, and STOP set that ask and clear the note.
PALETTE opens the slot chooser.
Any other name does nothing.
name is the button word.
It returns nothing.

## impl Default for GraphDesk

```rust
impl Default for GraphDesk
```

### default

<a id="method-default"></a>

```rust
fn default() -> Self
```

A new desk with nothing loaded.
It stores an empty model, a default picture, strip, inspector, and divider, and empty seats, picks, names, and held seats.
The layout is force, the held page is 12, the filter is WHOLE, the palette index is -1, and the user tip is the empty-name sentence.
It does not read a file and does not open the seat lane.
default is not a parameter.
It returns that desk.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

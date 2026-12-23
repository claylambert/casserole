# Module graph::desk

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/desk.rs`

The graph desk.
It paints the north bar and the share row, keeps the seats for the open layout, and holds one graph for each login.
The north bar carries the control strip, the intent badge, and the user pull-down.
The share row carries the picture, the divider, and the inspector.
A press records an ask. This module does not open a file and does not send a host request.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| struct | [`SeatJob`](desk/struct.SeatJob.md) |  |
| struct | [`SinkJob`](desk/struct.SinkJob.md) |  |
| enum | [`DeskJob`](desk/enum.DeskJob.md) |  |
| enum | [`DeskNote`](desk/enum.DeskNote.md) |  |
| struct | [`SeatLane`](desk/struct.SeatLane.md) |  |
| struct | [`GraphDesk`](desk/struct.GraphDesk.md) |  |
| struct | [`GraphShelf`](desk/struct.GraphShelf.md) | The shelf of graphs. The key is the username. |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`USER_PREF`](#constant-user_pref) | Preferred width of the user pull-down. Java seats 160. |
| const | [`USER_MAX`](#constant-user_max) | The pull-down does not grow past this width. Java seats 180. |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`user_combo_span`](#function-user_combo_span) | The closed width of the user pull-down. |
| fn | [`graph_user_tip`](#function-graph_user_tip) | The hover sentence for the user pull-down. |
| fn | [`distinct_users`](#function-distinct_users) | The user names with blanks and repeats removed. |
| fn | [`seats_cover`](#function-seats_cover) | Whether the seats already hold every painted id. |
| fn | [`hits`](#function-hits) | Whether two boxes overlap. |
| fn | [`kept_meat`](#function-kept_meat) | The seat a meat word keeps when an intent moves. |
| fn | [`overlay_seats`](#function-overlay_seats) | The fresh seats with stored places written over matching ids. |
| fn | [`painted_ids`](#function-painted_ids) | The ids the picture paints. |
| fn | [`covered_seats`](#function-covered_seats) | The seats to post when the picture no longer covers the painted ids. |
| fn | [`focus_for`](#function-focus_for) | The focus id a layout place uses. |
| fn | [`open_seat_lane`](#function-open_seat_lane) | The background lane that places seats and allow lists. |
| fn | [`seat_worker`](#function-seat_worker) | The thread that turns a desk job into a note. |
| fn | [`place_gap`](#function-place_gap) | The page-10 wait for one double-click interval. |
| fn | [`page_wait_ms`](#function-page_wait_ms) | The stored page-10 wait. |
| fn | [`system_click_ms`](#function-system_click_ms) | The system double-click interval, in milliseconds. |
| fn | [`click_registry`](#function-click_registry) | The Control Panel double-click speed, in milliseconds. |

## Constant Detail

### USER_PREF

<a id="constant-user_pref"></a>

```rust
pub const USER_PREF: f32 = 160.0;
```

Preferred width of the user pull-down. Java seats 160.

### USER_MAX

<a id="constant-user_max"></a>

```rust
pub const USER_MAX: f32 = 180.0;
```

The pull-down does not grow past this width. Java seats 180.

## Function Detail

### user_combo_span

<a id="function-user_combo_span"></a>

```rust
pub fn user_combo_span(column: f32) -> f32
```

The closed width of the user pull-down.
It raises a negative column to zero, then keeps the smaller of that width, USER_PREF, and USER_MAX.
It does not change column, USER_PREF, or USER_MAX.
column is the width available for the pull-down.
It returns that clamped width.

### graph_user_tip

<a id="function-graph_user_tip"></a>

```rust
pub fn graph_user_tip(name: &str) -> String
```

The hover sentence for the user pull-down.
An empty name returns the sentence that no user is selected.
Any other name returns a sentence that names that user.
Both sentences say that choosing a name switches the graph to that connected user.
It does not change name.
name is the selected user, or an empty string when none is selected.
It returns the sentence.

### distinct_users

<a id="function-distinct_users"></a>

```rust
fn distinct_users(names: &[String]) -> Vec<String>
```

The user names with blanks and repeats removed.
It walks names in order, skips an empty name, skips a name already kept, and pushes each other name.
It does not change names.
names is the list to thin.
It returns the kept names.

### seats_cover

<a id="function-seats_cover"></a>

```rust
fn seats_cover(seats: &[Seat], ids: &[String]) -> bool
```

Whether the seats already hold every painted id.
It is true when seats and ids have the same length and every id is the id of some seat.
It does not change seats or ids.
seats is the seats already held.
ids is the painted ids.
It returns that match.

### hits

<a id="function-hits"></a>

```rust
fn hits(one: [i32; 4], two: [i32; 4]) -> bool
```

Whether two boxes overlap.
It is true when each box starts before the other box ends, on both axes.
A shared edge does not count.
It does not change one or two.
one is the first box as left, top, right, and bottom.
two is the second box in that same order.
It returns that overlap.

### kept_meat

<a id="function-kept_meat"></a>

```rust
fn kept_meat(
    model: &GraphModel,
    prior: &[Seat],
    fresh: &[Seat],
    move_ids: &[String],
    row: &Seat,
) -> Seat
```

The seat a meat word keeps when an intent moves.
An intent id, a word with no home, a home listed in move_ids, or a home missing from fresh or prior returns a clone of row.
A home whose fresh place still matches its prior place also returns a clone of row.
Otherwise it returns the same id shifted by the home's kept x and y delta.
It does not change model, prior, fresh, move_ids, or row.
model is the graph.
prior is the seats already held.
fresh is the newly placed seats.
move_ids is the ids that take a new place.
row is the meat word's fresh seat.
It returns the seat to keep.

### overlay_seats

<a id="function-overlay_seats"></a>

```rust
fn overlay_seats(mut fresh: Vec<Seat>, stored: &[Seat]) -> Vec<Seat>
```

The fresh seats with stored places written over matching ids.
It walks fresh, and when stored has the same id it copies that stored x and y.
An id missing from stored keeps the fresh place.
It does not change stored.
fresh is the newly placed seats, and this function updates those copies.
stored is the places already held.
It returns the updated seats.

### painted_ids

<a id="function-painted_ids"></a>

```rust
fn painted_ids(model: &GraphModel) -> Vec<String>
```

The ids the picture paints.
It starts with the model's intent ids, then appends each meat word that is not already listed.
An intent the model no longer holds is skipped.
It does not change model.
model is the graph.
It returns those ids, intents first.

### covered_seats

<a id="function-covered_seats"></a>

```rust
fn covered_seats(
    model: &GraphModel,
    kind: layout::LayoutKind,
    focus: Option<&str>,
    seats: &[Seat],
    stored: &[Seat],
    points: i32,
) -> Option<Vec<Seat>>
```

The seats to post when the picture no longer covers the painted ids.
An empty id list returns None when seats is empty, and an empty vector otherwise.
When seats already cover the ids it returns None.
Otherwise it places a fresh layout, copies seats, appends each stored row whose id is missing, and lays the stored places over the fresh seats.
It does not change model, seats, or stored.
model is the graph.
kind is the layout to place.
focus is the optional focus id for that place.
seats is the seats already showing.
stored is the seats kept for this layout.
It returns None when the current seats stay, or the seats to show.

### focus_for

<a id="function-focus_for"></a>

```rust
fn focus_for(model: &GraphModel, picked: &[String], kind: layout::LayoutKind) -> Option<String>
```

The focus id a layout place uses.
It takes the first id in picked that is an intent.
A radial layout uses that id, or the first intent id when none of the picked ids is an intent.
Any other layout uses only the picked intent.
It does not change model, picked, or kind.
model is the graph.
picked is the current selection.
kind is the layout.
It returns that id, or nothing when a non-radial layout has no picked intent.

### open_seat_lane

<a id="function-open_seat_lane"></a>

```rust
fn open_seat_lane() -> SeatLane
```

The background lane that places seats and allow lists.
It opens a job channel and a note channel, then spawns a thread named aetheris-seat that runs the seat worker.
A spawn error is ignored, and the lane is still returned.
It does not place a seat itself.
It has no parameters.
It returns the sending end of the jobs and the receiving end of the notes.

### seat_worker

<a id="function-seat_worker"></a>

```rust
fn seat_worker(rx: std::sync::mpsc::Receiver<DeskJob>, tx: std::sync::mpsc::Sender<DeskNote>)
```

The thread that turns a desk job into a note.
It reads jobs until the channel closes.
A seat job asks for the focus and the covered seats, then sends Held when the seats stay or Placed with the new seats.
A sink job asks for the allowed ids and sends Allowed.
If sending the note fails, it returns.
It does not change the desk.
rx is the job channel.
tx is the note channel.
It returns nothing.

### place_gap

<a id="function-place_gap"></a>

```rust
fn place_gap(click_ms: u64) -> u64
```

The page-10 wait for one double-click interval.
`click_ms` is that interval. Eighty is added.
The clock is not read. The sum is returned.

### page_wait_ms

<a id="function-page_wait_ms"></a>

```rust
fn page_wait_ms() -> u64
```

The stored page-10 wait.
The system double-click interval is read once. A read of 0 uses 500. Eighty is added, and that sum is kept.
Later calls return the kept sum. The seats are not moved.
It returns that wait, in milliseconds.

### system_click_ms

<a id="function-system_click_ms"></a>

```rust
fn system_click_ms() -> u64
```

The system double-click interval, in milliseconds.
On Windows it reads the Control Panel double-click speed, which is the setting GetDoubleClickTime reports. The client forbids unsafe code, so the read is the registry value. A failed read is 500. Anywhere else it is 500.
It does not add the eighty. It returns that interval.

### click_registry

<a id="function-click_registry"></a>

```rust
fn click_registry() -> u64
```

The Control Panel double-click speed, in milliseconds.
It asks `reg` for `HKCU\Control Panel\Mouse\DoubleClickSpeed` once per call. The last number in the reply is the interval. A missing reply, a failed command, or a value of 0 is 500.
It does not add the eighty. It returns that interval.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

# Module graph::layout

[Rust tree](../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/layout/mod.rs`

Layouts write positions. They do not write meaning. They do not import egui.
The formulas are the Java packs. Seats are zero-based. The picture adds the origin.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| module | [`span`](span.md) |  |
| enum | [`LayoutKind`](layout/enum.LayoutKind.md) |  |
| struct | [`Seat`](layout/struct.Seat.md) |  |
| struct | [`Cluster`](layout/struct.Cluster.md) |  |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`kind_of`](#function-kind_of) | The `kind_of` function reads the stored layout word. |
| fn | [`place`](#function-place) | The `place` function places every painted id. |
| fn | [`place_layered`](#function-place_layered) | The `place_layered` function seats every intent in rank rows and seats each intent's meat words with it. |
| fn | [`place_force`](#function-place_force) | The `place_force` function seats every intent outward from `at_x` and `at_y`. |
| fn | [`place_radial`](#function-place_radial) | The `place_radial` function seats rings around `selected`. A missing selection writes nothing. |
| fn | [`cluster`](#function-cluster) | The `cluster` function measures one intent and the meat words under it. |
| fn | [`push_cluster`](#function-push_cluster) | The `push_cluster` function writes one intent and the meat words that are not already seated. |
| fn | [`rank_of`](#function-rank_of) | The `rank_of` function returns the rank stored for `id`. |
| fn | [`collect`](#function-collect) | The `collect` function records the forward links reachable from `id`. |
| fn | [`topo`](#function-topo) | The `topo` function returns `ids` in an order where a forward link comes before its target. |
| fn | [`outgoing`](#function-outgoing) | The `outgoing` function returns the targets linked from `from`. |
| fn | [`seat_ring`](#function-seat_ring) | The `seat_ring` function seats `ring` on a circle that clears `occupied`, then seats each intent's meat words. |
| fn | [`seat_words`](#function-seat_words) | The `seat_words` function seats the meat words of `id` around `cx` and `cy`. |
| fn | [`ring_angle`](#function-ring_angle) | The `ring_angle` function returns the angle for `index` on a ring of `count`. |
| fn | [`fan_angle`](#function-fan_angle) | The `fan_angle` function returns the angle for `index` in a fan of `count` about `facing`. |
| fn | [`ring_clears`](#function-ring_clears) | The `ring_clears` function reports whether `boxes` can sit on `radius` without a hit. |
| fn | [`clear_of`](#function-clear_of) | The `clear_of` function returns the distance from `ox` and `oy` along `angle` where `box_at` misses `occupied`. |
| fn | [`hits`](#function-hits) | The `hits` function reports whether the box at `cx` and `cy` meets any occupied box. |
| fn | [`occupy`](#function-occupy) | The `occupy` function records the box at `cx` and `cy`. |
| fn | [`edges`](#function-edges) | The `edges` function returns the left, right, top, and bottom of the box at `cx` and `cy`. |
| fn | [`farther`](#function-farther) | The `farther` function returns the larger of `reach` and the four extents in `box_at`. |
| fn | [`outer`](#function-outer) | The `outer` function returns the farthest absolute edge in `occupied`. |
| fn | [`touches`](#function-touches) | The `touches` function reports whether `id` shares an edge with any id in `frontier`. |
| fn | [`shares`](#function-shares) | The `shares` function reports whether `left` and `right` are linked in either direction. |
| fn | [`java_round`](#function-java_round) | The `java_round` function returns `value` rounded by adding one half and taking the floor. |
| fn | [`nudge`](#function-nudge) | The `nudge` function moves one id. A missing id is seated at the delta. A pan does not call this. |
| fn | [`nudge_group`](#function-nudge_group) | The `nudge_group` function moves `id` and, when `id` is an intent, its meat words. A meat word moves alone. The gaps stay. |

## Re-export Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| use | `span` | pub use span::{box_of, gather, letter_face, stone, TYPE_POINTS}; |

## Function Detail

### kind_of

<a id="function-kind_of"></a>

```rust
pub fn kind_of(word: &str) -> Option<LayoutKind>
```

The `kind_of` function reads the stored layout word.
`word` is trimmed and made upper case. `LAYERED`, `RADIAL`, and `FORCE` return those kinds. `force`, `FORCE`, and the other two names are accepted. Anything else is absent.
It does not change `word`. It returns the kind, or nothing.

### place

<a id="function-place"></a>

```rust
pub fn place(kind: LayoutKind, model: &GraphModel, focus: Option<&str>, points: i32) -> Vec<Seat>
```

The `place` function places every painted id.
`kind` of layered calls `place_layered` with `model` and `points`. Force calls `place_force` with `model`, an anchor of 0 and 0, and `points`. Radial calls `place_radial` with `model`, `focus`, and `points`. Force anchors at the origin. Radial with no selected intent keeps no new seats.
It does not change `model`. It returns the seats from the chosen placer.

### place_layered

<a id="function-place_layered"></a>

```rust
pub fn place_layered(model: &GraphModel, points: i32) -> Vec<Seat>
```

The `place_layered` function seats every intent in rank rows and seats each intent's meat words with it.
It reads the intent ids from `model` and builds an empty forward list for each. `collect` fills those lists, skipping an id already seen. Every rank starts at 0. `topo` orders the ids. Each ordered id raises a successor's rank to one more than its own when that is higher. `points` below 1 is read as 1. Rank 0's first cluster is centered at 0, 0. A later rank's first cluster sits with its left at 0 and its top at the shelf. Further clusters on a rank sit to the right, sharing that rank's align. `push_cluster` writes the intent and its meat words. The next shelf starts one `PAD` under the rank.
It does not change `model`. It returns those seats.

### place_force

<a id="function-place_force"></a>

```rust
pub fn place_force(model: &GraphModel, at_x: i32, at_y: i32, points: i32) -> Vec<Seat>
```

The `place_force` function seats every intent outward from `at_x` and `at_y`.
`points` below 1 is read as 1. The first intent's cluster is centered at `at_x` and `at_y`. Each later intent asks `ray` for a center, using direction `(index - 1)` wrapped through the four directions, that cluster's bounds, and the clusters already placed. `push_cluster` writes the intent and its meat words, and the placed row records the center and the bounds.
It does not change `model`. It returns those seats.

### place_radial

<a id="function-place_radial"></a>

```rust
pub fn place_radial(model: &GraphModel, selected: Option<&str>, points: i32) -> Vec<Seat>
```

The `place_radial` function seats rings around `selected`. A missing selection writes nothing.
`selected` of `None` returns an empty list. A `selected` that is not an intent returns an empty list. Otherwise `points` below 1 is read as 1. The selected intent is seated at 0, 0, its box is occupied, and its meat words are seated all the way around it. Each later ring is the unseen intents that share an edge with the frontier. An empty ring takes the next unseen intent instead. `seat_ring` places that ring. The ring becomes the next frontier. The walk stops when every intent is seen or a ring cannot be built. The selected intent stays at 0, 0. This function does not add a picture origin.
It does not change `model`. It returns those seats.

### cluster

<a id="function-cluster"></a>

```rust
fn cluster(model: &GraphModel, id: &str, points: i32) -> Cluster
```

The `cluster` function measures one intent and the meat words under it.
The intent box uses `box_of` with the reach from `gather` and `points`. The words come from `meat_words`. Their boxes, seats, and bounds are measured from that intent box.
It does not write a seat. It returns the words, the halo seats, and the bounds.

### push_cluster

<a id="function-push_cluster"></a>

```rust
fn push_cluster(seats: &mut Vec<Seat>, id: &str, cx: i32, cy: i32, cluster: &Cluster)
```

The `push_cluster` function writes one intent and the meat words that are not already seated.
The intent is appended at `cx` and `cy`. Each word whose id is already in `seats` is skipped. Each other word is appended at `cx` plus its halo dx and `cy` plus its halo dy.
It does not change `cluster`. It returns nothing.

### rank_of

<a id="function-rank_of"></a>

```rust
fn rank_of(rank: &[(String, i32)], id: &str) -> i32
```

The `rank_of` function returns the rank stored for `id`.
A matching row returns its depth. A missing `id` returns 0.
It does not change `rank`. It returns that depth.

### collect

<a id="function-collect"></a>

```rust
fn collect(
    model: &GraphModel,
    id: &str,
    stack: &mut Vec<String>,
    seen: &mut Vec<String>,
    forward: &mut [(String, Vec<String>)],
)
```

The `collect` function records the forward links reachable from `id`.
It remembers `id` in `seen` and pushes `id` on `stack`. Each outgoing target already on `stack` is skipped. Any other target is added to `forward` for `id` when that link is new. A target not yet in `seen` is collected next. `id` is then popped from `stack`.
It does not change `model` and it does not forget a seen id. It returns nothing.

### topo

<a id="function-topo"></a>

```rust
fn topo(ids: &[String], forward: &[(String, Vec<String>)]) -> Vec<String>
```

The `topo` function returns `ids` in an order where a forward link comes before its target.
Each id starts with indegree 0. Each forward target that is in the list gains one. Ids with indegree 0 become ready, in list order. Each ready id is appended, and each of its targets loses one. A target that reaches 0 becomes ready. An id that never became ready is appended after the ready ids, in `ids` order.
It does not change `forward`. It returns that order.

### outgoing

<a id="function-outgoing"></a>

```rust
fn outgoing(model: &GraphModel, from: &str) -> Vec<String>
```

The `outgoing` function returns the targets linked from `from`.
It walks `RELATIONS` in order and appends each target that is not already in the list.
It does not change `model`. It returns those targets.

### seat_ring

<a id="function-seat_ring"></a>

```rust
fn seat_ring(
    model: &GraphModel,
    ring: &[String],
    size: i32,
    seats: &mut Vec<Seat>,
    occupied: &mut Vec<[i32; 4]>,
)
```

The `seat_ring` function seats `ring` on a circle that clears `occupied`, then seats each intent's meat words.
Each intent box is measured at `size`, and the reach is the largest box edge, starting from 1. The radius starts at the farthest occupied edge plus that reach plus `PAD`. More than one intent also tries the chord that separates the boxes, and the larger radius is kept. Up to 48 times, a ring that does not clear grows by `PAD`. Each intent is then seated at `ring_angle` on that radius, occupied, and remembered. `seat_words` fans the meat words outward from each center.
It does not change `model` or `ring`. It returns nothing.

### seat_words

<a id="function-seat_words"></a>

```rust
fn seat_words(
    model: &GraphModel,
    id: &str,
    cx: i32,
    cy: i32,
    facing: f64,
    around: bool,
    size: i32,
    seats: &mut Vec<Seat>,
    occupied: &mut Vec<[i32; 4]>,
)
```

The `seat_words` function seats the meat words of `id` around `cx` and `cy`.
`around` true uses a full turn. False uses a fan of one sixth of a turn about `facing`. A word already in `seats` is skipped. Each other word takes `ring_angle` or `fan_angle`, measures a word box at `size`, and steps out with `clear_of` until the box misses `occupied`. The word is appended and occupied.
It does not change `model`. It returns nothing.

### ring_angle

<a id="function-ring_angle"></a>

```rust
fn ring_angle(index: usize, count: usize) -> f64
```

The `ring_angle` function returns the angle for `index` on a ring of `count`.
A `count` of 1 or less returns the upward angle. Any larger count starts at that upward angle and steps by a full turn divided by `count`.
It does not read the model. It returns that angle.

### fan_angle

<a id="function-fan_angle"></a>

```rust
fn fan_angle(facing: f64, span_angle: f64, index: usize, count: usize) -> f64
```

The `fan_angle` function returns the angle for `index` in a fan of `count` about `facing`.
A `count` of 1 or less returns `facing`. Any larger count starts at `facing` minus half of `span_angle` and steps by `span_angle` divided by `count` minus 1.
It does not read the model. It returns that angle.

### ring_clears

<a id="function-ring_clears"></a>

```rust
fn ring_clears(boxes: &[[i32; 4]], radius: i32, occupied: &[[i32; 4]]) -> bool
```

The `ring_clears` function reports whether `boxes` can sit on `radius` without a hit.
Each box is placed at `ring_angle` for its index. A hit against `occupied` or against a box already tried returns false. A clear box is added to the trial. Every box clearing returns true.
It does not change `occupied`. It returns that flag.

### clear_of

<a id="function-clear_of"></a>

```rust
fn clear_of(ox: i32, oy: i32, angle: f64, box_at: [i32; 4], occupied: &[[i32; 4]]) -> i32
```

The `clear_of` function returns the distance from `ox` and `oy` along `angle` where `box_at` misses `occupied`.
Distance starts at 0 and grows by 1. The first distance whose placed box does not hit is returned. The walk stops at 8000 and returns 8000 when every nearer distance hits.
It does not change `occupied`. It returns that distance.

### hits

<a id="function-hits"></a>

```rust
fn hits(cx: i32, cy: i32, box_at: [i32; 4], occupied: &[[i32; 4]]) -> bool
```

The `hits` function reports whether the box at `cx` and `cy` meets any occupied box.
The box extends left, right, up, and down by `box_at`. Each occupied row is left, right, top, and bottom. A gap of less than `PAD` on both axes is a hit. No such row returns false.
It does not change `occupied`. It returns that flag.

### occupy

<a id="function-occupy"></a>

```rust
fn occupy(occupied: &mut Vec<[i32; 4]>, cx: i32, cy: i32, box_at: [i32; 4])
```

The `occupy` function records the box at `cx` and `cy`.
It appends `edges` of that center and `box_at` onto `occupied`.
It does not change `box_at`. It returns nothing.

### edges

<a id="function-edges"></a>

```rust
fn edges(cx: i32, cy: i32, box_at: [i32; 4]) -> [i32; 4]
```

The `edges` function returns the left, right, top, and bottom of the box at `cx` and `cy`.
Left is `cx` minus the left extent. Right is `cx` plus the right extent. Top is `cy` minus the up extent. Bottom is `cy` plus the down extent.
It does not change `box_at`. It returns those four edges.

### farther

<a id="function-farther"></a>

```rust
fn farther(reach: i32, box_at: [i32; 4]) -> i32
```

The `farther` function returns the larger of `reach` and the four extents in `box_at`.
Each extent replaces `reach` when it is greater.
It does not change `box_at`. It returns that reach.

### outer

<a id="function-outer"></a>

```rust
fn outer(occupied: &[[i32; 4]]) -> i32
```

The `outer` function returns the farthest absolute edge in `occupied`.
Every component of every row is measured by its absolute value. The largest is kept. An empty list returns 0.
It does not change `occupied`. It returns that distance.

### touches

<a id="function-touches"></a>

```rust
fn touches(model: &GraphModel, id: &str, frontier: &[String]) -> bool
```

The `touches` function reports whether `id` shares an edge with any id in `frontier`.
It asks `shares` for each frontier id and returns true at the first shared edge.
It does not change `model`. It returns that flag.

### shares

<a id="function-shares"></a>

```rust
fn shares(model: &GraphModel, left: &str, right: &str) -> bool
```

The `shares` function reports whether `left` and `right` are linked in either direction.
It is true when `outgoing` of `left` contains `right`, or `outgoing` of `right` contains `left`.
It does not change `model`. It returns that flag.

### java_round

<a id="function-java_round"></a>

```rust
fn java_round(value: f64) -> i32
```

The `java_round` function returns `value` rounded by adding one half and taking the floor.
It adds 0.5 to `value` and converts that floor to `i32`.
It does not change `value`. It returns that integer.

### nudge

<a id="function-nudge"></a>

```rust
pub fn nudge(seats: &mut Vec<Seat>, id: &str, dx: i32, dy: i32) -> bool
```

The `nudge` function moves one id. A missing id is seated at the delta. A pan does not call this.
An empty `id` returns false and leaves `seats` unchanged. A seat whose id equals `id` adds `dx` to its x and `dy` to its y, and returns true. Other seats stay. A missing id is appended at x `dx` and y `dy`, and returns true. An intent drag uses [`nudge_group`](#function-nudge_group).
It does not read the model. It returns whether a seat was moved or added.

### nudge_group

<a id="function-nudge_group"></a>

```rust
pub fn nudge_group(seats: &mut Vec<Seat>, model: &GraphModel, id: &str, dx: i32, dy: i32) -> bool
```

The `nudge_group` function moves `id` and, when `id` is an intent, its meat words. A meat word moves alone. The gaps stay.
It calls `nudge` for `id` with `dx` and `dy`. An id that is not an intent returns that result and does not walk words. An intent then calls `nudge` for each meat word with the same `dx` and `dy`, and returns the result of the first nudge.
It does not change `model`. It returns whether `id` itself was moved or added.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

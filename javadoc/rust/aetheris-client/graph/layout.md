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
| fn | [`kind_of`](#function-kind_of) | The stored layout word. `force`, `FORCE`, and the other two names are accepted. Anything else is absent. |
| fn | [`place`](#function-place) | Places every painted id. Force anchors at the origin. Points are 20. |
| fn | [`place_layered`](#function-place_layered) |  |
| fn | [`place_force`](#function-place_force) |  |
| fn | [`place_radial`](#function-place_radial) | A missing selection writes nothing. The caller passes the center the pane would use. |
| fn | [`cluster`](#function-cluster) |  |
| fn | [`push_cluster`](#function-push_cluster) |  |
| fn | [`rank_of`](#function-rank_of) |  |
| fn | [`collect`](#function-collect) |  |
| fn | [`topo`](#function-topo) |  |
| fn | [`outgoing`](#function-outgoing) |  |
| fn | [`seat_ring`](#function-seat_ring) |  |
| fn | [`seat_words`](#function-seat_words) |  |
| fn | [`ring_angle`](#function-ring_angle) |  |
| fn | [`fan_angle`](#function-fan_angle) |  |
| fn | [`ring_clears`](#function-ring_clears) |  |
| fn | [`clear_of`](#function-clear_of) |  |
| fn | [`hits`](#function-hits) |  |
| fn | [`occupy`](#function-occupy) |  |
| fn | [`edges`](#function-edges) |  |
| fn | [`farther`](#function-farther) |  |
| fn | [`outer`](#function-outer) |  |
| fn | [`touches`](#function-touches) |  |
| fn | [`shares`](#function-shares) |  |
| fn | [`java_round`](#function-java_round) |  |
| fn | [`nudge`](#function-nudge) | Moves one id. A missing id is seated at the delta. A pan does not call this. |
| fn | [`nudge_group`](#function-nudge_group) | An intent takes its meat words. A meat word moves alone. The gaps stay. |

## Re-export Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| use | `span` | pub use span::{box_of, gather, TYPE_POINTS}; |

## Function Detail

### kind_of

<a id="function-kind_of"></a>

```rust
pub fn kind_of(word: &str) -> Option<LayoutKind>
```

The stored layout word. `force`, `FORCE`, and the other two names are accepted. Anything else is absent.

### place

<a id="function-place"></a>

```rust
pub fn place(kind: LayoutKind, model: &GraphModel, focus: Option<&str>) -> Vec<Seat>
```

Places every painted id. Force anchors at the origin. Points are 20.
Radial with no selected intent keeps no new seats.

### place_layered

<a id="function-place_layered"></a>

```rust
pub fn place_layered(model: &GraphModel, points: i32) -> Vec<Seat>
```

### place_force

<a id="function-place_force"></a>

```rust
pub fn place_force(model: &GraphModel, at_x: i32, at_y: i32, points: i32) -> Vec<Seat>
```

### place_radial

<a id="function-place_radial"></a>

```rust
pub fn place_radial(model: &GraphModel, selected: Option<&str>, points: i32) -> Vec<Seat>
```

A missing selection writes nothing. The caller passes the center the pane would use.

### cluster

<a id="function-cluster"></a>

```rust
fn cluster(model: &GraphModel, id: &str, points: i32) -> Cluster
```

### push_cluster

<a id="function-push_cluster"></a>

```rust
fn push_cluster(seats: &mut Vec<Seat>, id: &str, cx: i32, cy: i32, cluster: &Cluster)
```

### rank_of

<a id="function-rank_of"></a>

```rust
fn rank_of(rank: &[(String, i32)], id: &str) -> i32
```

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

### topo

<a id="function-topo"></a>

```rust
fn topo(ids: &[String], forward: &[(String, Vec<String>)]) -> Vec<String>
```

### outgoing

<a id="function-outgoing"></a>

```rust
fn outgoing(model: &GraphModel, from: &str) -> Vec<String>
```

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

### ring_angle

<a id="function-ring_angle"></a>

```rust
fn ring_angle(index: usize, count: usize) -> f64
```

### fan_angle

<a id="function-fan_angle"></a>

```rust
fn fan_angle(facing: f64, span_angle: f64, index: usize, count: usize) -> f64
```

### ring_clears

<a id="function-ring_clears"></a>

```rust
fn ring_clears(boxes: &[[i32; 4]], radius: i32, occupied: &[[i32; 4]]) -> bool
```

### clear_of

<a id="function-clear_of"></a>

```rust
fn clear_of(ox: i32, oy: i32, angle: f64, box_at: [i32; 4], occupied: &[[i32; 4]]) -> i32
```

### hits

<a id="function-hits"></a>

```rust
fn hits(cx: i32, cy: i32, box_at: [i32; 4], occupied: &[[i32; 4]]) -> bool
```

### occupy

<a id="function-occupy"></a>

```rust
fn occupy(occupied: &mut Vec<[i32; 4]>, cx: i32, cy: i32, box_at: [i32; 4])
```

### edges

<a id="function-edges"></a>

```rust
fn edges(cx: i32, cy: i32, box_at: [i32; 4]) -> [i32; 4]
```

### farther

<a id="function-farther"></a>

```rust
fn farther(reach: i32, box_at: [i32; 4]) -> i32
```

### outer

<a id="function-outer"></a>

```rust
fn outer(occupied: &[[i32; 4]]) -> i32
```

### touches

<a id="function-touches"></a>

```rust
fn touches(model: &GraphModel, id: &str, frontier: &[String]) -> bool
```

### shares

<a id="function-shares"></a>

```rust
fn shares(model: &GraphModel, left: &str, right: &str) -> bool
```

### java_round

<a id="function-java_round"></a>

```rust
fn java_round(value: f64) -> i32
```

### nudge

<a id="function-nudge"></a>

```rust
pub fn nudge(seats: &mut Vec<Seat>, id: &str, dx: i32, dy: i32) -> bool
```

Moves one id. A missing id is seated at the delta. A pan does not call this.
An intent drag uses [`nudge_group`](#function-nudge_group).

### nudge_group

<a id="function-nudge_group"></a>

```rust
pub fn nudge_group(seats: &mut Vec<Seat>, model: &GraphModel, id: &str, dx: i32, dy: i32) -> bool
```

An intent takes its meat words. A meat word moves alone. The gaps stay.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

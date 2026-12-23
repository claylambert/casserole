//! Layouts write positions. They do not write meaning. They do not import egui.
//! The formulas are the Java packs. Seats are zero-based. The picture adds the origin.

mod span;

use crate::graph::model::{GraphModel, RELATIONS};

pub use span::{box_of, gather, letter_face, stone, TYPE_POINTS};

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum LayoutKind {
    Layered,
    Force,
    Radial,
}

impl LayoutKind {
    /// The `word` method returns the stored name of this layout.
    /// `Layered` returns `LAYERED`. `Force` returns `FORCE`. `Radial` returns `RADIAL`.
    /// It does not change `self`. It returns that word.
    pub fn word(self) -> &'static str {
        match self {
            Self::Layered => "LAYERED",
            Self::Force => "FORCE",
            Self::Radial => "RADIAL",
        }
    }
}

/// The `kind_of` function reads the stored layout word.
/// `word` is trimmed and made upper case. `LAYERED`, `RADIAL`, and `FORCE` return those kinds. `force`, `FORCE`, and the other two names are accepted. Anything else is absent.
/// It does not change `word`. It returns the kind, or nothing.
pub fn kind_of(word: &str) -> Option<LayoutKind> {
    let upper = word.trim().to_ascii_uppercase();
    match upper.as_str() {
        "LAYERED" => Some(LayoutKind::Layered),
        "RADIAL" => Some(LayoutKind::Radial),
        "FORCE" => Some(LayoutKind::Force),
        _ => None,
    }
}

#[derive(Clone, Debug, PartialEq)]
pub struct Seat {
    pub id: String,
    pub x: i32,
    pub y: i32,
}

/// The `place` function places every painted id.
/// `kind` of layered calls `place_layered` with `model` and `points`. Force calls `place_force` with `model`, an anchor of 0 and 0, and `points`. Radial calls `place_radial` with `model`, `focus`, and `points`. Force anchors at the origin. Radial with no selected intent keeps no new seats.
/// It does not change `model`. It returns the seats from the chosen placer.
pub fn place(kind: LayoutKind, model: &GraphModel, focus: Option<&str>, points: i32) -> Vec<Seat> {
    match kind {
        LayoutKind::Layered => place_layered(model, points),
        LayoutKind::Force => place_force(model, 0, 0, points),
        LayoutKind::Radial => place_radial(model, focus, points),
    }
}

/// The `place_layered` function seats every intent in rank rows and seats each intent's meat words with it.
/// It reads the intent ids from `model` and builds an empty forward list for each. `collect` fills those lists, skipping an id already seen. Every rank starts at 0. `topo` orders the ids. Each ordered id raises a successor's rank to one more than its own when that is higher. `points` below 1 is read as 1. Rank 0's first cluster is centered at 0, 0. A later rank's first cluster sits with its left at 0 and its top at the shelf. Further clusters on a rank sit to the right, sharing that rank's align. `push_cluster` writes the intent and its meat words. The next shelf starts one `PAD` under the rank.
/// It does not change `model`. It returns those seats.
pub fn place_layered(model: &GraphModel, points: i32) -> Vec<Seat> {
    let ids = model.intent_ids();
    let mut forward: Vec<(String, Vec<String>)> = ids.iter().map(|id| (id.clone(), Vec::new())).collect();
    let mut seen = Vec::new();
    for id in &ids {
        if !seen.iter().any(|kept: &String| kept == id) {
            collect(model, id, &mut Vec::new(), &mut seen, &mut forward);
        }
    }
    let mut rank: Vec<(String, i32)> = ids.iter().map(|id| (id.clone(), 0)).collect();
    let order = topo(&ids, &forward);
    for id in &order {
        let base = rank_of(&rank, id);
        let Some((_, links)) = forward.iter().find(|(name, _)| name == id) else {
            continue;
        };
        for next in links {
            let candidate = base + 1;
            if candidate > rank_of(&rank, next) {
                if let Some(row) = rank.iter_mut().find(|(name, _)| name == next) {
                    row.1 = candidate;
                }
            }
        }
    }
    let max = rank.iter().map(|(_, depth)| *depth).max().unwrap_or(0);
    let size = points.max(1);
    let mut seats = Vec::new();
    let mut shelf_top = 0;
    for rung in 0..=max {
        let mut edge = 0;
        let mut floor = shelf_top;
        let mut align = shelf_top;
        let mut open = false;
        for id in &ids {
            if rank_of(&rank, id) != rung {
                continue;
            }
            let cluster = cluster(model, id, size);
            let (cx, cy, next_edge, next_floor, next_align) = if !open {
                if rung == 0 {
                    let cx = 0;
                    let cy = 0;
                    (
                        cx,
                        cy,
                        cluster.bounds[1] + span::PAD,
                        cluster.bounds[3],
                        cluster.bounds[2],
                    )
                } else {
                    let cx = -cluster.bounds[0];
                    let cy = shelf_top - cluster.bounds[2];
                    (
                        cx,
                        cy,
                        cx + cluster.bounds[1] + span::PAD,
                        cy + cluster.bounds[3],
                        shelf_top,
                    )
                }
            } else {
                let cx = edge - cluster.bounds[0];
                let cy = align - cluster.bounds[2];
                let bot = cy + cluster.bounds[3];
                (
                    cx,
                    cy,
                    cx + cluster.bounds[1] + span::PAD,
                    floor.max(bot),
                    align,
                )
            };
            edge = next_edge;
            floor = next_floor;
            align = next_align;
            open = true;
            push_cluster(&mut seats, id, cx, cy, &cluster);
        }
        shelf_top = floor + span::PAD;
    }
    seats
}

/// The `place_force` function seats every intent outward from `at_x` and `at_y`.
/// `points` below 1 is read as 1. The first intent's cluster is centered at `at_x` and `at_y`. Each later intent asks `ray` for a center, using direction `(index - 1)` wrapped through the four directions, that cluster's bounds, and the clusters already placed. `push_cluster` writes the intent and its meat words, and the placed row records the center and the bounds.
/// It does not change `model`. It returns those seats.
pub fn place_force(model: &GraphModel, at_x: i32, at_y: i32, points: i32) -> Vec<Seat> {
    let ids = model.intent_ids();
    let size = points.max(1);
    let mut seats = Vec::new();
    let mut placed: Vec<[i32; 6]> = Vec::new();
    for (i, id) in ids.iter().enumerate() {
        let cluster = cluster(model, id, size);
        let (cx, cy) = if i == 0 {
            (at_x, at_y)
        } else {
            let spot = span::ray(at_x, at_y, (i as i32 - 1) % 4, cluster.bounds, &placed);
            (spot[0], spot[1])
        };
        push_cluster(&mut seats, id, cx, cy, &cluster);
        placed.push([
            cx,
            cy,
            cluster.bounds[0],
            cluster.bounds[1],
            cluster.bounds[2],
            cluster.bounds[3],
        ]);
    }
    seats
}

/// The `place_radial` function seats rings around `selected`. A missing selection writes nothing.
/// `selected` of `None` returns an empty list. A `selected` that is not an intent returns an empty list. Otherwise `points` below 1 is read as 1. The selected intent is seated at 0, 0, its box is occupied, and its meat words are seated all the way around it. Each later ring is the unseen intents that share an edge with the frontier. An empty ring takes the next unseen intent instead. `seat_ring` places that ring. The ring becomes the next frontier. The walk stops when every intent is seen or a ring cannot be built. The selected intent stays at 0, 0. This function does not add a picture origin.
/// It does not change `model`. It returns those seats.
pub fn place_radial(model: &GraphModel, selected: Option<&str>, points: i32) -> Vec<Seat> {
    let Some(selected) = selected else {
        return Vec::new();
    };
    if !model.has_intent(selected) {
        return Vec::new();
    }
    let size = points.max(1);
    let mut seats = Vec::new();
    let mut occupied: Vec<[i32; 4]> = Vec::new();
    let hub = span::box_of(selected, true, span::gather(model, selected), size);
    seats.push(Seat {
        id: selected.to_string(),
        x: 0,
        y: 0,
    });
    occupy(&mut occupied, 0, 0, hub);
    seat_words(model, selected, 0, 0, -std::f64::consts::FRAC_PI_2, true, size, &mut seats, &mut occupied);
    let ids = model.intent_ids();
    let mut seen = vec![selected.to_string()];
    let mut frontier = vec![selected.to_string()];
    while seen.len() < ids.len() {
        let mut ring = Vec::new();
        for id in &ids {
            if seen.iter().any(|kept| kept == id) {
                continue;
            }
            if touches(model, id, &frontier) {
                ring.push(id.clone());
            }
        }
        if ring.is_empty() {
            if let Some(id) = ids.iter().find(|id| !seen.iter().any(|kept| kept == *id)) {
                ring.push(id.clone());
            }
        }
        if ring.is_empty() {
            break;
        }
        seat_ring(model, &ring, size, &mut seats, &mut occupied);
        frontier = ring.clone();
        for id in ring {
            seen.push(id);
        }
    }
    seats
}

struct Cluster {
    words: Vec<String>,
    halo: Vec<[i32; 2]>,
    bounds: [i32; 4],
}

/// The `cluster` function measures one intent and the meat words under it.
/// The intent box uses `box_of` with the reach from `gather` and `points`. The words come from `meat_words`. Their boxes, seats, and bounds are measured from that intent box.
/// It does not write a seat. It returns the words, the halo seats, and the bounds.
fn cluster(model: &GraphModel, id: &str, points: i32) -> Cluster {
    let intent_box = span::box_of(id, true, span::gather(model, id), points);
    let words = span::meat_words(model, id);
    let boxes = span::word_boxes(&words, points);
    let halo = span::word_seats(intent_box, &boxes);
    let bounds = span::bounds(intent_box, &boxes, &halo);
    Cluster { words, halo, bounds }
}

/// The `push_cluster` function writes one intent and the meat words that are not already seated.
/// The intent is appended at `cx` and `cy`. Each word whose id is already in `seats` is skipped. Each other word is appended at `cx` plus its halo dx and `cy` plus its halo dy.
/// It does not change `cluster`. It returns nothing.
fn push_cluster(seats: &mut Vec<Seat>, id: &str, cx: i32, cy: i32, cluster: &Cluster) {
    seats.push(Seat {
        id: id.to_string(),
        x: cx,
        y: cy,
    });
    for (index, word) in cluster.words.iter().enumerate() {
        if seats.iter().any(|seat| seat.id == *word) {
            continue;
        }
        seats.push(Seat {
            id: word.clone(),
            x: cx + cluster.halo[index][0],
            y: cy + cluster.halo[index][1],
        });
    }
}

/// The `rank_of` function returns the rank stored for `id`.
/// A matching row returns its depth. A missing `id` returns 0.
/// It does not change `rank`. It returns that depth.
fn rank_of(rank: &[(String, i32)], id: &str) -> i32 {
    rank.iter().find(|(name, _)| name == id).map(|(_, depth)| *depth).unwrap_or(0)
}

/// The `collect` function records the forward links reachable from `id`.
/// It remembers `id` in `seen` and pushes `id` on `stack`. Each outgoing target already on `stack` is skipped. Any other target is added to `forward` for `id` when that link is new. A target not yet in `seen` is collected next. `id` is then popped from `stack`.
/// It does not change `model` and it does not forget a seen id. It returns nothing.
fn collect(
    model: &GraphModel,
    id: &str,
    stack: &mut Vec<String>,
    seen: &mut Vec<String>,
    forward: &mut [(String, Vec<String>)],
) {
    seen.push(id.to_string());
    stack.push(id.to_string());
    for next in outgoing(model, id) {
        if stack.iter().any(|kept| kept == &next) {
            continue;
        }
        if let Some((_, links)) = forward.iter_mut().find(|(name, _)| name == id) {
            if !links.iter().any(|kept| kept == &next) {
                links.push(next.clone());
            }
        }
        if !seen.iter().any(|kept| kept == &next) {
            collect(model, &next, stack, seen, forward);
        }
    }
    stack.pop();
}

/// The `topo` function returns `ids` in an order where a forward link comes before its target.
/// Each id starts with indegree 0. Each forward target that is in the list gains one. Ids with indegree 0 become ready, in list order. Each ready id is appended, and each of its targets loses one. A target that reaches 0 becomes ready. An id that never became ready is appended after the ready ids, in `ids` order.
/// It does not change `forward`. It returns that order.
fn topo(ids: &[String], forward: &[(String, Vec<String>)]) -> Vec<String> {
    let mut indegree: Vec<(String, i32)> = ids.iter().map(|id| (id.clone(), 0)).collect();
    for id in ids {
        let Some((_, links)) = forward.iter().find(|(name, _)| name == id) else {
            continue;
        };
        for next in links {
            if let Some(row) = indegree.iter_mut().find(|(name, _)| name == next) {
                row.1 += 1;
            }
        }
    }
    let mut ready = Vec::new();
    for (id, degree) in &indegree {
        if *degree == 0 {
            ready.push(id.clone());
        }
    }
    let mut order = Vec::new();
    let mut cursor = 0;
    while cursor < ready.len() {
        let id = ready[cursor].clone();
        cursor += 1;
        order.push(id.clone());
        let Some((_, links)) = forward.iter().find(|(name, _)| name == &id) else {
            continue;
        };
        for next in links {
            if let Some(row) = indegree.iter_mut().find(|(name, _)| name == next) {
                row.1 -= 1;
                if row.1 == 0 {
                    ready.push(next.clone());
                }
            }
        }
    }
    for id in ids {
        if !order.iter().any(|kept| kept == id) {
            order.push(id.clone());
        }
    }
    order
}

/// The `outgoing` function returns the targets linked from `from`.
/// It walks `RELATIONS` in order and appends each target that is not already in the list.
/// It does not change `model`. It returns those targets.
fn outgoing(model: &GraphModel, from: &str) -> Vec<String> {
    let mut found = Vec::new();
    for relation in RELATIONS {
        for target in model.targets(from, relation) {
            if !found.iter().any(|kept| kept == &target) {
                found.push(target);
            }
        }
    }
    found
}

/// The `seat_ring` function seats `ring` on a circle that clears `occupied`, then seats each intent's meat words.
/// Each intent box is measured at `size`, and the reach is the largest box edge, starting from 1. The radius starts at the farthest occupied edge plus that reach plus `PAD`. More than one intent also tries the chord that separates the boxes, and the larger radius is kept. Up to 48 times, a ring that does not clear grows by `PAD`. Each intent is then seated at `ring_angle` on that radius, occupied, and remembered. `seat_words` fans the meat words outward from each center.
/// It does not change `model` or `ring`. It returns nothing.
fn seat_ring(
    model: &GraphModel,
    ring: &[String],
    size: i32,
    seats: &mut Vec<Seat>,
    occupied: &mut Vec<[i32; 4]>,
) {
    let count = ring.len();
    let mut boxes = Vec::with_capacity(count);
    let mut reach = 1;
    for id in ring {
        let box_at = span::box_of(id, true, span::gather(model, id), size);
        reach = farther(reach, box_at);
        boxes.push(box_at);
    }
    let mut radius = outer(occupied) + reach + span::PAD;
    if count > 1 {
        let sin = (std::f64::consts::PI / count as f64).sin();
        if sin > 0.0 {
            let chord = ((reach as f64 + (span::PAD as f64 / 2.0)) / sin).ceil() as i32;
            if chord > radius {
                radius = chord;
            }
        }
    }
    for _ in 0..48 {
        if ring_clears(&boxes, radius, occupied) {
            break;
        }
        radius += span::PAD;
    }
    let mut centers = Vec::with_capacity(count);
    for (i, id) in ring.iter().enumerate() {
        let angle = ring_angle(i, count);
        let cx = java_round(angle.cos() * radius as f64);
        let cy = java_round(angle.sin() * radius as f64);
        seats.push(Seat {
            id: id.clone(),
            x: cx,
            y: cy,
        });
        occupy(occupied, cx, cy, boxes[i]);
        centers.push((cx, cy, angle));
    }
    for (i, id) in ring.iter().enumerate() {
        seat_words(
            model,
            id,
            centers[i].0,
            centers[i].1,
            centers[i].2,
            false,
            size,
            seats,
            occupied,
        );
    }
}

/// The `seat_words` function seats the meat words of `id` around `cx` and `cy`.
/// `around` true uses a full turn. False uses a fan of one sixth of a turn about `facing`. A word already in `seats` is skipped. Each other word takes `ring_angle` or `fan_angle`, measures a word box at `size`, and steps out with `clear_of` until the box misses `occupied`. The word is appended and occupied.
/// It does not change `model`. It returns nothing.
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
) {
    let words = span::meat_words(model, id);
    let count = words.len();
    let span_angle = if around {
        2.0 * std::f64::consts::PI
    } else {
        std::f64::consts::PI / 3.0
    };
    for (i, word) in words.iter().enumerate() {
        if seats.iter().any(|seat| seat.id == *word) {
            continue;
        }
        let angle = if around {
            ring_angle(i, count)
        } else {
            fan_angle(facing, span_angle, i, count)
        };
        let box_at = span::box_of(word, false, 0, size);
        let distance = clear_of(cx, cy, angle, box_at, occupied);
        let wx = cx + java_round(angle.cos() * distance as f64);
        let wy = cy + java_round(angle.sin() * distance as f64);
        seats.push(Seat {
            id: word.clone(),
            x: wx,
            y: wy,
        });
        occupy(occupied, wx, wy, box_at);
    }
}

/// The `ring_angle` function returns the angle for `index` on a ring of `count`.
/// A `count` of 1 or less returns the upward angle. Any larger count starts at that upward angle and steps by a full turn divided by `count`.
/// It does not read the model. It returns that angle.
fn ring_angle(index: usize, count: usize) -> f64 {
    if count <= 1 {
        return -std::f64::consts::FRAC_PI_2;
    }
    -std::f64::consts::FRAC_PI_2 + ((2.0 * std::f64::consts::PI * index as f64) / count as f64)
}

/// The `fan_angle` function returns the angle for `index` in a fan of `count` about `facing`.
/// A `count` of 1 or less returns `facing`. Any larger count starts at `facing` minus half of `span_angle` and steps by `span_angle` divided by `count` minus 1.
/// It does not read the model. It returns that angle.
fn fan_angle(facing: f64, span_angle: f64, index: usize, count: usize) -> f64 {
    if count <= 1 {
        return facing;
    }
    facing - (span_angle / 2.0) + ((span_angle * index as f64) / (count as f64 - 1.0))
}

/// The `ring_clears` function reports whether `boxes` can sit on `radius` without a hit.
/// Each box is placed at `ring_angle` for its index. A hit against `occupied` or against a box already tried returns false. A clear box is added to the trial. Every box clearing returns true.
/// It does not change `occupied`. It returns that flag.
fn ring_clears(boxes: &[[i32; 4]], radius: i32, occupied: &[[i32; 4]]) -> bool {
    let count = boxes.len();
    let mut trial = Vec::new();
    for (i, box_at) in boxes.iter().enumerate() {
        let angle = ring_angle(i, count);
        let cx = java_round(angle.cos() * radius as f64);
        let cy = java_round(angle.sin() * radius as f64);
        if hits(cx, cy, *box_at, occupied) || hits(cx, cy, *box_at, &trial) {
            return false;
        }
        trial.push(edges(cx, cy, *box_at));
    }
    true
}

/// The `clear_of` function returns the distance from `ox` and `oy` along `angle` where `box_at` misses `occupied`.
/// Distance starts at 0 and grows by 1. The first distance whose placed box does not hit is returned. The walk stops at 8000 and returns 8000 when every nearer distance hits.
/// It does not change `occupied`. It returns that distance.
fn clear_of(ox: i32, oy: i32, angle: f64, box_at: [i32; 4], occupied: &[[i32; 4]]) -> i32 {
    let mut distance = 0;
    while distance < 8000 {
        let x = ox + java_round(angle.cos() * distance as f64);
        let y = oy + java_round(angle.sin() * distance as f64);
        if !hits(x, y, box_at, occupied) {
            return distance;
        }
        distance += 1;
    }
    distance
}

/// The `hits` function reports whether the box at `cx` and `cy` meets any occupied box.
/// The box extends left, right, up, and down by `box_at`. Each occupied row is left, right, top, and bottom. A gap of less than `PAD` on both axes is a hit. No such row returns false.
/// It does not change `occupied`. It returns that flag.
fn hits(cx: i32, cy: i32, box_at: [i32; 4], occupied: &[[i32; 4]]) -> bool {
    let left = cx - box_at[0];
    let right = cx + box_at[1];
    let top = cy - box_at[2];
    let bottom = cy + box_at[3];
    for other in occupied {
        if left < other[1] + span::PAD
            && other[0] < right + span::PAD
            && top < other[3] + span::PAD
            && other[2] < bottom + span::PAD
        {
            return true;
        }
    }
    false
}

/// The `occupy` function records the box at `cx` and `cy`.
/// It appends `edges` of that center and `box_at` onto `occupied`.
/// It does not change `box_at`. It returns nothing.
fn occupy(occupied: &mut Vec<[i32; 4]>, cx: i32, cy: i32, box_at: [i32; 4]) {
    occupied.push(edges(cx, cy, box_at));
}

/// The `edges` function returns the left, right, top, and bottom of the box at `cx` and `cy`.
/// Left is `cx` minus the left extent. Right is `cx` plus the right extent. Top is `cy` minus the up extent. Bottom is `cy` plus the down extent.
/// It does not change `box_at`. It returns those four edges.
fn edges(cx: i32, cy: i32, box_at: [i32; 4]) -> [i32; 4] {
    [cx - box_at[0], cx + box_at[1], cy - box_at[2], cy + box_at[3]]
}

/// The `farther` function returns the larger of `reach` and the four extents in `box_at`.
/// Each extent replaces `reach` when it is greater.
/// It does not change `box_at`. It returns that reach.
fn farther(reach: i32, box_at: [i32; 4]) -> i32 {
    box_at.into_iter().fold(reach, i32::max)
}

/// The `outer` function returns the farthest absolute edge in `occupied`.
/// Every component of every row is measured by its absolute value. The largest is kept. An empty list returns 0.
/// It does not change `occupied`. It returns that distance.
fn outer(occupied: &[[i32; 4]]) -> i32 {
    let mut far = 0;
    for edge in occupied {
        for value in edge {
            let abs = value.abs();
            if abs > far {
                far = abs;
            }
        }
    }
    far
}

/// The `touches` function reports whether `id` shares an edge with any id in `frontier`.
/// It asks `shares` for each frontier id and returns true at the first shared edge.
/// It does not change `model`. It returns that flag.
fn touches(model: &GraphModel, id: &str, frontier: &[String]) -> bool {
    frontier.iter().any(|other| shares(model, id, other))
}

/// The `shares` function reports whether `left` and `right` are linked in either direction.
/// It is true when `outgoing` of `left` contains `right`, or `outgoing` of `right` contains `left`.
/// It does not change `model`. It returns that flag.
fn shares(model: &GraphModel, left: &str, right: &str) -> bool {
    outgoing(model, left).iter().any(|next| next == right)
        || outgoing(model, right).iter().any(|next| next == left)
}

/// The `java_round` function returns `value` rounded by adding one half and taking the floor.
/// It adds 0.5 to `value` and converts that floor to `i32`.
/// It does not change `value`. It returns that integer.
fn java_round(value: f64) -> i32 {
    (value + 0.5).floor() as i32
}

/// The `nudge` function moves one id. A missing id is seated at the delta. A pan does not call this.
/// An empty `id` returns false and leaves `seats` unchanged. A seat whose id equals `id` adds `dx` to its x and `dy` to its y, and returns true. Other seats stay. A missing id is appended at x `dx` and y `dy`, and returns true. An intent drag uses [`nudge_group`].
/// It does not read the model. It returns whether a seat was moved or added.
pub fn nudge(seats: &mut Vec<Seat>, id: &str, dx: i32, dy: i32) -> bool {
    if id.is_empty() {
        return false;
    }
    if let Some(seat) = seats.iter_mut().find(|seat| seat.id == id) {
        seat.x += dx;
        seat.y += dy;
        return true;
    }
    seats.push(Seat {
        id: id.to_string(),
        x: dx,
        y: dy,
    });
    true
}

/// The `nudge_group` function moves `id` and, when `id` is an intent, its meat words. A meat word moves alone. The gaps stay.
/// It calls `nudge` for `id` with `dx` and `dy`. An id that is not an intent returns that result and does not walk words. An intent then calls `nudge` for each meat word with the same `dx` and `dy`, and returns the result of the first nudge.
/// It does not change `model`. It returns whether `id` itself was moved or added.
pub fn nudge_group(seats: &mut Vec<Seat>, model: &GraphModel, id: &str, dx: i32, dy: i32) -> bool {
    let moved = nudge(seats, id, dx, dy);
    if !model.has_intent(id) {
        return moved;
    }
    for word in span::meat_words(model, id) {
        nudge(seats, &word, dx, dy);
    }
    moved
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The `fixture` function builds the house, bird, and lane model the layout tests place.
    /// The model is named `conversation`. It adds those three intents, a `supports` edge each way between house and bird, and the word `home` on house.
    /// It does not place seats. It returns that model.
    fn fixture() -> GraphModel {
        let mut model = GraphModel::new("conversation");
        model.add_intent("house");
        model.add_intent("bird");
        model.add_intent("lane");
        model.add_edge("house", "supports", "bird");
        model.add_edge("bird", "supports", "house");
        model.add_word("house", "home");
        model
    }

    /// The `picture` function joins the seats named by `ids`.
    /// Each id is found in `seats`. The piece is the id, a space, the x, a comma, and the y. The pieces are joined with spaces.
    /// It does not change `seats`. It returns that line. A missing id stops the test.
    fn picture(seats: &[Seat], ids: &[&str]) -> String {
        ids.iter()
            .map(|id| {
                let seat = seats.iter().find(|seat| seat.id == *id).expect(id);
                format!("{id} {},{}", seat.x, seat.y)
            })
            .collect::<Vec<_>>()
            .join(" ")
    }

    /// The `a_heavy_intent_box_uses_the_root_stone` test sizes the layout box from the same stone the picture paints.
    /// A lone house has radius 24. A house of reach 16 has the radius of that stone. A meat word stays radius 14.
    /// It does not place a layout. It returns nothing.
    #[test]
    fn a_heavy_intent_box_uses_the_root_stone() {
        assert_eq!(box_of("house", true, 0, 20)[0], stone(0) / 2);
        assert_eq!(box_of("house", true, 16, 20)[0], 48);
        assert_eq!(stone(16), 96);
        assert_eq!(box_of("bird", false, 16, 20)[0], 14);
    }

    /// The `letter_face_is_half_again` test checks the letter size a fresh layout measures.
    /// A size of 20 is 30. A size of 0 is 1. A size of 1 is 1.
    /// A house box at 20 points keeps the stone radius on the left and grows the right and the up by the face. The down stays the radius.
    /// It does not place a layout. It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
    #[test]
    fn letter_face_is_half_again() {
        assert_eq!(letter_face(20), 30);
        assert_eq!(letter_face(0), 1);
        assert_eq!(letter_face(1), 1);
        let house = box_of("house", true, 0, 20);
        assert_eq!(house[0], stone(0) / 2);
        assert_eq!(house[1], house[0] + 8 + 30 * 5);
        assert_eq!(house[2], house[0] + 8 + 30);
        assert_eq!(house[3], house[0]);
        let reach = box_of("house", true, 16, 20);
        assert_eq!(reach[0], 48);
        assert_eq!(reach[2], 48 + 8 + 30);
    }

    /// The `l1_three_position_sets_keep_the_nodes` test places the fixture three ways and checks that the intents remain.
    /// Layered seats are `house 0,0 bird 30,196 lane 228,-6 home -64,98`. Force from 10, 20 seats are `house 10,20 bird 244,20 lane 10,210 home -54,118`. Radial around `bird` seats are `house 0,-362 bird 0,0 lane 0,-680 home 0,-460`. The model still has 3 intents.
    /// It does not add an intent. It returns nothing.
    #[test]
    fn l1_three_position_sets_keep_the_nodes() {
        let model = fixture();
        let layered = place(LayoutKind::Layered, &model, None, TYPE_POINTS);
        let force = place_force(&model, 10, 20, TYPE_POINTS);
        let radial = place(LayoutKind::Radial, &model, Some("bird"), TYPE_POINTS);
        assert_eq!(
            picture(&layered, &["house", "bird", "lane", "home"]),
            "house 0,0 bird 30,196 lane 228,-6 home -64,98"
        );
        assert_eq!(
            picture(&force, &["house", "bird", "lane", "home"]),
            "house 10,20 bird 244,20 lane 10,210 home -54,118"
        );
        assert_eq!(
            picture(&radial, &["house", "bird", "lane", "home"]),
            "house 0,-362 bird 0,0 lane 0,-680 home 0,-460"
        );
        assert_eq!(model.intent_count(), 3);
    }

    /// The `l5_radial_without_a_selection_keeps_a_center` test checks a radial place with and without a selection.
    /// Radial with no focus returns an empty list. Radial focused on `bird` seats `bird` at 0, 0.
    /// It does not change the fixture's intents. It returns nothing.
    #[test]
    fn l5_radial_without_a_selection_keeps_a_center() {
        let model = fixture();
        assert!(place(LayoutKind::Radial, &model, None, TYPE_POINTS).is_empty());
        let seats = place(LayoutKind::Radial, &model, Some("bird"), TYPE_POINTS);
        let bird = seats.iter().find(|seat| seat.id == "bird").unwrap();
        assert_eq!((bird.x, bird.y), (0, 0));
    }

    /// The `the_open_force_anchors_at_the_origin` test checks the force anchor used by `place`.
    /// `place` of force on the fixture seats `house` at 0, 0.
    /// It does not pass a focus. It returns nothing.
    #[test]
    fn the_open_force_anchors_at_the_origin() {
        let model = fixture();
        let seats = place(LayoutKind::Force, &model, None, TYPE_POINTS);
        let house = seats.iter().find(|seat| seat.id == "house").unwrap();
        assert_eq!((house.x, house.y), (0, 0));
    }

    /// The `nudge_moves_one_seat` test moves one seated id and adds a missing id.
    /// Force seats are placed. `nudge` of the first id by 4 and 0 adds 4 to its x. `nudge` of `missing` by 3 and -2 seats that id at 3, -2.
    /// It does not change the model. It returns nothing.
    #[test]
    fn nudge_moves_one_seat() {
        let model = fixture();
        let mut seats = place(LayoutKind::Force, &model, None, TYPE_POINTS);
        let id = seats[0].id.clone();
        let before = seats[0].x;
        assert!(nudge(&mut seats, &id, 4, 0));
        assert_eq!(seats[0].x, before + 4);
        assert!(nudge(&mut seats, "missing", 3, -2));
        assert_eq!(at(&seats, "missing"), (3, -2));
    }

    /// The `at` function returns the x and y of `id` in `seats`.
    /// It finds the seat with that id and returns its coordinates.
    /// It does not change `seats`. It returns that pair. A missing id stops the test.
    fn at(seats: &[Seat], id: &str) -> (i32, i32) {
        let seat = seats.iter().find(|seat| seat.id == id).expect(id);
        (seat.x, seat.y)
    }

    /// The `an_intent_drag_keeps_its_meat_words` test drags an intent and then drags one shared word.
    /// House owns `home` and `porch`. Bird owns `home` and `wing`. `nudge_group` of house by 7 and -3 moves house, home, and porch, and leaves bird and wing. `nudge_group` of home by 2 and 2 moves only home.
    /// It does not place a layout. It returns nothing.
    #[test]
    fn an_intent_drag_keeps_its_meat_words() {
        let mut model = GraphModel::new("conversation");
        model.add_intent("house");
        model.add_word("house", "home");
        model.add_word("house", "porch");
        model.add_intent("bird");
        model.add_word("bird", "home");
        model.add_word("bird", "wing");
        let mut seats = vec![
            Seat { id: "house".into(), x: 10, y: 20 },
            Seat { id: "home".into(), x: 14, y: 40 },
            Seat { id: "porch".into(), x: -6, y: 8 },
            Seat { id: "bird".into(), x: 80, y: 20 },
            Seat { id: "wing".into(), x: 90, y: 30 },
        ];
        assert!(nudge_group(&mut seats, &model, "house", 7, -3));
        assert_eq!(at(&seats, "house"), (17, 17));
        assert_eq!(at(&seats, "home"), (21, 37));
        assert_eq!(at(&seats, "porch"), (1, 5));
        assert_eq!(at(&seats, "bird"), (80, 20));
        assert_eq!(at(&seats, "wing"), (90, 30));
        assert!(nudge_group(&mut seats, &model, "home", 2, 2));
        assert_eq!(at(&seats, "home"), (23, 39));
        assert_eq!(at(&seats, "house"), (17, 17));
        assert_eq!(at(&seats, "porch"), (1, 5));
        assert_eq!(at(&seats, "bird"), (80, 20));
        assert_eq!(at(&seats, "wing"), (90, 30));
    }
}
/*****************************************************************************************
 * End of Class: mod.rs 122026
 ****************************************************************************************/

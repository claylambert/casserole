//! Layouts write positions. They do not write meaning. They do not import egui.
//! The formulas are the Java packs. Seats are zero-based. The picture adds the origin.

mod span;

use crate::graph::model::{GraphModel, RELATIONS};

pub use span::{box_of, gather, TYPE_POINTS};

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum LayoutKind {
    Layered,
    Force,
    Radial,
}

impl LayoutKind {
    pub fn word(self) -> &'static str {
        match self {
            Self::Layered => "LAYERED",
            Self::Force => "FORCE",
            Self::Radial => "RADIAL",
        }
    }
}

/// The stored layout word. `force`, `FORCE`, and the other two names are accepted. Anything else is absent.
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

/// Places every painted id. Force anchors at the origin. Points are 20.
/// Radial with no selected intent keeps no new seats.
pub fn place(kind: LayoutKind, model: &GraphModel, focus: Option<&str>) -> Vec<Seat> {
    match kind {
        LayoutKind::Layered => place_layered(model, TYPE_POINTS),
        LayoutKind::Force => place_force(model, 0, 0, TYPE_POINTS),
        LayoutKind::Radial => place_radial(model, focus, TYPE_POINTS),
    }
}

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

/// A missing selection writes nothing. The caller passes the center the pane would use.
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

fn cluster(model: &GraphModel, id: &str, points: i32) -> Cluster {
    let intent_box = span::box_of(id, true, span::gather(model, id), points);
    let words = span::meat_words(model, id);
    let boxes = span::word_boxes(&words, points);
    let halo = span::word_seats(intent_box, &boxes);
    let bounds = span::bounds(intent_box, &boxes, &halo);
    Cluster { words, halo, bounds }
}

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

fn rank_of(rank: &[(String, i32)], id: &str) -> i32 {
    rank.iter().find(|(name, _)| name == id).map(|(_, depth)| *depth).unwrap_or(0)
}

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

fn ring_angle(index: usize, count: usize) -> f64 {
    if count <= 1 {
        return -std::f64::consts::FRAC_PI_2;
    }
    -std::f64::consts::FRAC_PI_2 + ((2.0 * std::f64::consts::PI * index as f64) / count as f64)
}

fn fan_angle(facing: f64, span_angle: f64, index: usize, count: usize) -> f64 {
    if count <= 1 {
        return facing;
    }
    facing - (span_angle / 2.0) + ((span_angle * index as f64) / (count as f64 - 1.0))
}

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

fn occupy(occupied: &mut Vec<[i32; 4]>, cx: i32, cy: i32, box_at: [i32; 4]) {
    occupied.push(edges(cx, cy, box_at));
}

fn edges(cx: i32, cy: i32, box_at: [i32; 4]) -> [i32; 4] {
    [cx - box_at[0], cx + box_at[1], cy - box_at[2], cy + box_at[3]]
}

fn farther(reach: i32, box_at: [i32; 4]) -> i32 {
    box_at.into_iter().fold(reach, i32::max)
}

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

fn touches(model: &GraphModel, id: &str, frontier: &[String]) -> bool {
    frontier.iter().any(|other| shares(model, id, other))
}

fn shares(model: &GraphModel, left: &str, right: &str) -> bool {
    outgoing(model, left).iter().any(|next| next == right)
        || outgoing(model, right).iter().any(|next| next == left)
}

fn java_round(value: f64) -> i32 {
    (value + 0.5).floor() as i32
}

/// Moves one id. A missing id is seated at the delta. A pan does not call this.
/// An intent drag uses [`nudge_group`].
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

/// An intent takes its meat words. A meat word moves alone. The gaps stay.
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

    fn picture(seats: &[Seat], ids: &[&str]) -> String {
        ids.iter()
            .map(|id| {
                let seat = seats.iter().find(|seat| seat.id == *id).expect(id);
                format!("{id} {},{}", seat.x, seat.y)
            })
            .collect::<Vec<_>>()
            .join(" ")
    }

    #[test]
    fn l1_three_position_sets_keep_the_nodes() {
        let model = fixture();
        let layered = place(LayoutKind::Layered, &model, None);
        let force = place_force(&model, 10, 20, TYPE_POINTS);
        let radial = place(LayoutKind::Radial, &model, Some("bird"));
        assert_eq!(
            picture(&layered, &["house", "bird", "lane", "home"]),
            "house 0,0 bird 28,172 lane 176,-4 home -44,86"
        );
        assert_eq!(
            picture(&force, &["house", "bird", "lane", "home"]),
            "house 10,20 bird 190,20 lane 10,188 home -34,106"
        );
        assert_eq!(
            picture(&radial, &["house", "bird", "lane", "home"]),
            "house 0,-268 bird 0,0 lane 0,-524 home 0,-354"
        );
        assert_eq!(model.intent_count(), 3);
    }

    #[test]
    fn l5_radial_without_a_selection_keeps_a_center() {
        let model = fixture();
        assert!(place(LayoutKind::Radial, &model, None).is_empty());
        let seats = place(LayoutKind::Radial, &model, Some("bird"));
        let bird = seats.iter().find(|seat| seat.id == "bird").unwrap();
        assert_eq!((bird.x, bird.y), (0, 0));
    }

    #[test]
    fn the_open_force_anchors_at_the_origin() {
        let model = fixture();
        let seats = place(LayoutKind::Force, &model, None);
        let house = seats.iter().find(|seat| seat.id == "house").unwrap();
        assert_eq!((house.x, house.y), (0, 0));
    }

    #[test]
    fn nudge_moves_one_seat() {
        let model = fixture();
        let mut seats = place(LayoutKind::Force, &model, None);
        let id = seats[0].id.clone();
        let before = seats[0].x;
        assert!(nudge(&mut seats, &id, 4, 0));
        assert_eq!(seats[0].x, before + 4);
        assert!(nudge(&mut seats, "missing", 3, -2));
        assert_eq!(at(&seats, "missing"), (3, -2));
    }

    fn at(seats: &[Seat], id: &str) -> (i32, i32) {
        let seat = seats.iter().find(|seat| seat.id == id).expect(id);
        (seat.x, seat.y)
    }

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

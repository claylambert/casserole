//! The gap a fresh layout leaves. The box covers the glyph and the letters.

use crate::graph::model::{GraphModel, RELATIONS};

pub const PAD: i32 = 16;
pub const TYPE_POINTS: i32 = 20;

/// Left, right, up, down around one center.
pub fn box_of(id: &str, intent: bool, reached: i32, points: i32) -> [i32; 4] {
    let size = points.max(1);
    let letters = size * id.chars().count() as i32;
    let glyph = if intent { 48 + 8 * reached } else { 28 };
    let radius = glyph / 2;
    [radius, radius + 8 + letters, radius + 8 + size, radius]
}

/// Intents reached from one start. The start itself is not counted.
pub fn gather(model: &GraphModel, start: &str) -> i32 {
    if !model.has_intent(start) {
        return 0;
    }
    let mut seen = vec![start.to_string()];
    let mut queue = vec![start.to_string()];
    let mut count = 0;
    while let Some(id) = queue.first().cloned() {
        queue.remove(0);
        for relation in RELATIONS {
            for next in model.targets(&id, relation) {
                if seen.iter().any(|kept| kept == &next) {
                    continue;
                }
                seen.push(next.clone());
                queue.push(next);
                count += 1;
            }
        }
    }
    count
}

pub fn word_boxes(words: &[String], points: i32) -> Vec<[i32; 4]> {
    words
        .iter()
        .map(|word| box_of(word, false, 0, points))
        .collect()
}

/// Meat words in one centered row under the intent. Each row is dx, dy.
pub fn word_seats(intent_box: [i32; 4], word_boxes: &[[i32; 4]]) -> Vec<[i32; 2]> {
    let count = word_boxes.len();
    let mut seats = vec![[0, 0]; count];
    if count == 0 {
        return seats;
    }
    let mut total = 0;
    let mut drop = 0;
    for (i, word) in word_boxes.iter().enumerate() {
        total += word[0] + word[1];
        if i > 0 {
            total += PAD;
        }
        let gap = intent_box[3] + word[2] + PAD;
        if gap > drop {
            drop = gap;
        }
    }
    let mut cursor = -(total / 2);
    for (i, word) in word_boxes.iter().enumerate() {
        let dx = cursor + word[0];
        seats[i] = [dx, drop];
        cursor = dx + word[1] + PAD;
    }
    seats
}

/// Cluster around one intent center. Minimum x, maximum x, minimum y, maximum y.
pub fn bounds(intent_box: [i32; 4], word_boxes: &[[i32; 4]], seats: &[[i32; 2]]) -> [i32; 4] {
    let mut min_x = -intent_box[0];
    let mut max_x = intent_box[1];
    let mut min_y = -intent_box[2];
    let mut max_y = intent_box[3];
    for (i, word) in word_boxes.iter().enumerate() {
        let left = seats[i][0] - word[0];
        let right = seats[i][0] + word[1];
        let up = seats[i][1] - word[2];
        let down = seats[i][1] + word[3];
        if left < min_x {
            min_x = left;
        }
        if right > max_x {
            max_x = right;
        }
        if up < min_y {
            min_y = up;
        }
        if down > max_y {
            max_y = down;
        }
    }
    [min_x, max_x, min_y, max_y]
}

/// East, south, west, north are directions 0 through 3.
/// `placed` rows are center x, center y, then the cluster bounds.
pub fn ray(ox: i32, oy: i32, dir: i32, bounds: [i32; 4], placed: &[[i32; 6]]) -> [i32; 2] {
    let (sx, sy) = match dir {
        0 => (1, 0),
        1 => (0, 1),
        2 => (-1, 0),
        _ => (0, -1),
    };
    let mut cx = ox;
    let mut cy = oy;
    for _ in 0..64 {
        let mut push = 0;
        for other in placed {
            let pen = penetration(cx, cy, bounds, other, sx, sy);
            if pen > push {
                push = pen;
            }
        }
        if push == 0 {
            return [cx, cy];
        }
        cx += sx * push;
        cy += sy * push;
    }
    [cx, cy]
}

fn penetration(cx: i32, cy: i32, bounds: [i32; 4], other: &[i32; 6], sx: i32, sy: i32) -> i32 {
    let this_left = cx + bounds[0];
    let this_right = cx + bounds[1];
    let this_top = cy + bounds[2];
    let this_bot = cy + bounds[3];
    let other_left = other[0] + other[2];
    let other_right = other[0] + other[3];
    let other_top = other[1] + other[4];
    let other_bot = other[1] + other[5];
    let across = this_left < other_right + PAD && other_left < this_right + PAD;
    let down = this_top < other_bot + PAD && other_top < this_bot + PAD;
    if !across || !down {
        return 0;
    }
    if sx > 0 {
        return (other_right + PAD) - this_left;
    }
    if sx < 0 {
        return this_right - (other_left - PAD);
    }
    if sy > 0 {
        return (other_bot + PAD) - this_top;
    }
    this_bot - (other_top - PAD)
}

pub fn meat_words(model: &GraphModel, intent: &str) -> Vec<String> {
    model
        .intent(intent)
        .map(|node| node.words.iter().map(|word| word.word.clone()).collect())
        .unwrap_or_default()
}

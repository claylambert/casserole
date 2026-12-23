//! The boxes a fresh layout measures before it writes a seat.
//! `box_of` sizes one id. `word_boxes`, `word_seats`, and `bounds` place meat words under an intent. `ray` walks a cluster off an occupied neighbor. `gather` counts reached intents. `meat_words` copies the words on one intent.
//! This module does not write seats and it does not import egui. The box covers the glyph and the letters.

use crate::graph::model::{GraphModel, RELATIONS};

pub const PAD: i32 = 16;
pub const TYPE_POINTS: i32 = 20;

/// The `letter_face` function returns the letter size a fresh layout measures.
/// `points` below 1 is read as 1. The face is that size times 3, divided by 2.
/// It does not read a font. It returns that face.
// @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
pub fn letter_face(points: i32) -> i32 {
    let size = points.max(1);
    size * 3 / 2
}

/// The `box_of` function returns the left, right, up, and down extents around one center.
/// The letter face is [`letter_face`] of `points`. The letter run is that face times the character count of `id`. An `intent` uses [`stone`] of `reached`. Any other id uses a glyph of 28. The radius is that glyph divided by 2. The return is radius, radius plus 8 plus the letter run, radius plus 8 plus the face, and radius. The left and the down stay the radius.
/// It does not read the model. It returns those four extents.
pub fn box_of(id: &str, intent: bool, reached: i32, points: i32) -> [i32; 4] {
    let face = letter_face(points);
    let letters = face * id.chars().count() as i32;
    let glyph = if intent { stone(reached) } else { 28 };
    let radius = glyph / 2;
    [radius, radius + 8 + letters, radius + 8 + face, radius]
}

/// The `stone` function returns the intent diameter for a reached count.
/// A count below 0 is read as 0. The integer square root of that count is taken.
/// The diameter is 48 plus 12 times that root. A count of 0 is 48.
/// It does not build a box. It returns that diameter.
// @aa-sdd L40 aetheris-plan-f-471.001.md FINESSE:f-471
pub fn stone(reached: i32) -> i32 {
    let count = if reached < 0 { 0 } else { reached };
    48 + 12 * root(count)
}

/// The `root` function returns the integer square root.
/// A value below 1 returns 0. The guess starts at 0 and steps by 1 while the guess is below 46340.
/// The next guess is tried as a wider integer. When its square is greater than the value, the current guess returns.
/// A guess that reaches 46340 returns 46340. No table is stored.
/// It returns the greatest integer whose square fits in the value.
fn root(value: i32) -> i32 {
    if value < 1 {
        return 0;
    }
    let mut guess = 0;
    while guess < 46340 {
        let next = guess as i64 + 1;
        if next * next > value as i64 {
            return guess;
        }
        guess += 1;
    }
    guess
}

/// The `gather` function counts intents reached from `start`. The start itself is not counted.
/// A `start` that is not an intent returns 0. Otherwise it walks a queue from `start`. Each relation in `RELATIONS` contributes the targets of the current id. An id already seen is skipped. A new id is counted, remembered, and queued.
/// It does not change `model`. It returns that count.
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

/// The `word_boxes` function sizes each meat word.
/// Each entry of `words` is passed to `box_of` with intent false, reached 0, and `points`. The boxes stay in `words` order.
/// It does not change `words`. It returns those boxes.
pub fn word_boxes(words: &[String], points: i32) -> Vec<[i32; 4]> {
    words
        .iter()
        .map(|word| box_of(word, false, 0, points))
        .collect()
}

/// The `word_seats` function places meat words in one centered row under the intent. Each row is dx, dy.
/// An empty `word_boxes` returns an empty list. Otherwise the row width is each box's left plus right, plus `PAD` between boxes. The drop is the largest of `intent_box` down plus the word's up plus `PAD`. The cursor starts at minus half that width. Each seat is the cursor plus the word's left, and the drop. The cursor then steps by the word's right plus `PAD`.
/// It does not change `intent_box` or `word_boxes`. It returns those seats.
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

/// The `bounds` function returns the cluster around one intent center. The four values are minimum x, maximum x, minimum y, and maximum y.
/// The cluster starts as the left, right, up, and down of `intent_box`. Each word box is placed by the seat at the same index. A word edge past the cluster replaces that edge.
/// It does not change the three inputs. It returns those four edges.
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

/// The `ray` function walks one cluster from `ox` and `oy` until it clears `placed`.
/// East, south, west, and north are directions 0 through 3. Any other `dir` is north. `placed` rows are center x, center y, then the cluster bounds. Up to 64 steps, the largest `penetration` against `placed` is the push. A push of zero returns the current center. Any other push adds that distance along the direction. After 64 pushes the last center is returned.
/// It does not change `bounds` or `placed`. It returns that center.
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

/// The `penetration` function returns how far one cluster must move to clear `other`.
/// The cluster at `cx` and `cy` uses `bounds`. `other` is center x, center y, then left, right, up, and down. Both boxes are padded by `PAD`. No overlap returns 0. A positive `sx` returns the gap to clear on the right. A negative `sx` returns the gap to clear on the left. A positive `sy` returns the gap to clear downward. Any other pair returns the gap to clear upward.
/// It does not change the inputs. It returns that distance.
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

/// The `meat_words` function copies the meat words on `intent`.
/// A missing intent returns an empty list. A stored intent returns each word text in stored order.
/// It does not change `model`. It returns those words.
pub fn meat_words(model: &GraphModel, intent: &str) -> Vec<String> {
    model
        .intent(intent)
        .map(|node| node.words.iter().map(|word| word.word.clone()).collect())
        .unwrap_or_default()
}
/*****************************************************************************************
 * End of Class: span.rs 122026
 ****************************************************************************************/

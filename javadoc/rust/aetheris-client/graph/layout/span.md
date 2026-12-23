# Module graph::layout::span

[Rust tree](../../../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/graph/layout/span.rs`

The boxes a fresh layout measures before it writes a seat.
`box_of` sizes one id. `word_boxes`, `word_seats`, and `bounds` place meat words under an intent. `ray` walks a cluster off an occupied neighbor. `gather` counts reached intents. `meat_words` copies the words on one intent.
This module does not write seats and it does not import egui. The box covers the glyph and the letters.

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`PAD`](#constant-pad) |  |
| const | [`TYPE_POINTS`](#constant-type_points) |  |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`letter_face`](#function-letter_face) | The `letter_face` function returns the letter size a fresh layout measures. |
| fn | [`box_of`](#function-box_of) | The `box_of` function returns the left, right, up, and down extents around one center. |
| fn | [`stone`](#function-stone) | The `stone` function returns the intent diameter for a reached count. |
| fn | [`root`](#function-root) | The `root` function returns the integer square root. |
| fn | [`gather`](#function-gather) | The `gather` function counts intents reached from `start`. The start itself is not counted. |
| fn | [`word_boxes`](#function-word_boxes) | The `word_boxes` function sizes each meat word. |
| fn | [`word_seats`](#function-word_seats) | The `word_seats` function places meat words in one centered row under the intent. Each row is dx, dy. |
| fn | [`bounds`](#function-bounds) | The `bounds` function returns the cluster around one intent center. The four values are minimum x, maximum x, minimum y, and maximum y. |
| fn | [`ray`](#function-ray) | The `ray` function walks one cluster from `ox` and `oy` until it clears `placed`. |
| fn | [`penetration`](#function-penetration) | The `penetration` function returns how far one cluster must move to clear `other`. |
| fn | [`meat_words`](#function-meat_words) | The `meat_words` function copies the meat words on `intent`. |

## Constant Detail

### PAD

<a id="constant-pad"></a>

```rust
pub const PAD: i32 = 16;
```

### TYPE_POINTS

<a id="constant-type_points"></a>

```rust
pub const TYPE_POINTS: i32 = 20;
```

## Function Detail

### letter_face

<a id="function-letter_face"></a>

```rust
pub fn letter_face(points: i32) -> i32
```

The `letter_face` function returns the letter size a fresh layout measures.
`points` below 1 is read as 1. The face is that size times 3, divided by 2.
It does not read a font. It returns that face.

### box_of

<a id="function-box_of"></a>

```rust
pub fn box_of(id: &str, intent: bool, reached: i32, points: i32) -> [i32; 4]
```

The `box_of` function returns the left, right, up, and down extents around one center.
The letter face is [`letter_face`](#function-letter_face) of `points`. The letter run is that face times the character count of `id`. An `intent` uses [`stone`](#function-stone) of `reached`. Any other id uses a glyph of 28. The radius is that glyph divided by 2. The return is radius, radius plus 8 plus the letter run, radius plus 8 plus the face, and radius. The left and the down stay the radius.
It does not read the model. It returns those four extents.

### stone

<a id="function-stone"></a>

```rust
pub fn stone(reached: i32) -> i32
```

The `stone` function returns the intent diameter for a reached count.
A count below 0 is read as 0. The integer square root of that count is taken.
The diameter is 48 plus 12 times that root. A count of 0 is 48.
It does not build a box. It returns that diameter.

### root

<a id="function-root"></a>

```rust
fn root(value: i32) -> i32
```

The `root` function returns the integer square root.
A value below 1 returns 0. The guess starts at 0 and steps by 1 while the guess is below 46340.
The next guess is tried as a wider integer. When its square is greater than the value, the current guess returns.
A guess that reaches 46340 returns 46340. No table is stored.
It returns the greatest integer whose square fits in the value.

### gather

<a id="function-gather"></a>

```rust
pub fn gather(model: &GraphModel, start: &str) -> i32
```

The `gather` function counts intents reached from `start`. The start itself is not counted.
A `start` that is not an intent returns 0. Otherwise it walks a queue from `start`. Each relation in `RELATIONS` contributes the targets of the current id. An id already seen is skipped. A new id is counted, remembered, and queued.
It does not change `model`. It returns that count.

### word_boxes

<a id="function-word_boxes"></a>

```rust
pub fn word_boxes(words: &[String], points: i32) -> Vec<[i32; 4]>
```

The `word_boxes` function sizes each meat word.
Each entry of `words` is passed to `box_of` with intent false, reached 0, and `points`. The boxes stay in `words` order.
It does not change `words`. It returns those boxes.

### word_seats

<a id="function-word_seats"></a>

```rust
pub fn word_seats(intent_box: [i32; 4], word_boxes: &[[i32; 4]]) -> Vec<[i32; 2]>
```

The `word_seats` function places meat words in one centered row under the intent. Each row is dx, dy.
An empty `word_boxes` returns an empty list. Otherwise the row width is each box's left plus right, plus `PAD` between boxes. The drop is the largest of `intent_box` down plus the word's up plus `PAD`. The cursor starts at minus half that width. Each seat is the cursor plus the word's left, and the drop. The cursor then steps by the word's right plus `PAD`.
It does not change `intent_box` or `word_boxes`. It returns those seats.

### bounds

<a id="function-bounds"></a>

```rust
pub fn bounds(intent_box: [i32; 4], word_boxes: &[[i32; 4]], seats: &[[i32; 2]]) -> [i32; 4]
```

The `bounds` function returns the cluster around one intent center. The four values are minimum x, maximum x, minimum y, and maximum y.
The cluster starts as the left, right, up, and down of `intent_box`. Each word box is placed by the seat at the same index. A word edge past the cluster replaces that edge.
It does not change the three inputs. It returns those four edges.

### ray

<a id="function-ray"></a>

```rust
pub fn ray(ox: i32, oy: i32, dir: i32, bounds: [i32; 4], placed: &[[i32; 6]]) -> [i32; 2]
```

The `ray` function walks one cluster from `ox` and `oy` until it clears `placed`.
East, south, west, and north are directions 0 through 3. Any other `dir` is north. `placed` rows are center x, center y, then the cluster bounds. Up to 64 steps, the largest `penetration` against `placed` is the push. A push of zero returns the current center. Any other push adds that distance along the direction. After 64 pushes the last center is returned.
It does not change `bounds` or `placed`. It returns that center.

### penetration

<a id="function-penetration"></a>

```rust
fn penetration(cx: i32, cy: i32, bounds: [i32; 4], other: &[i32; 6], sx: i32, sy: i32) -> i32
```

The `penetration` function returns how far one cluster must move to clear `other`.
The cluster at `cx` and `cy` uses `bounds`. `other` is center x, center y, then left, right, up, and down. Both boxes are padded by `PAD`. No overlap returns 0. A positive `sx` returns the gap to clear on the right. A negative `sx` returns the gap to clear on the left. A positive `sy` returns the gap to clear downward. Any other pair returns the gap to clear upward.
It does not change the inputs. It returns that distance.

### meat_words

<a id="function-meat_words"></a>

```rust
pub fn meat_words(model: &GraphModel, intent: &str) -> Vec<String>
```

The `meat_words` function copies the meat words on `intent`.
A missing intent returns an empty list. A stored intent returns each word text in stored order.
It does not change `model`. It returns those words.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

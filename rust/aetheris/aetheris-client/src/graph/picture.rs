//! The picture. The field stays in screen pixels. Stones, rings, and seats scale by `geom_of`.
//! Letters scale by `scale_of`. The orange frame is the portal. The desk paints that border on the view.

use crate::graph::layout::Seat;
use crate::graph::model::GraphModel;

pub const ORIGIN_X: f32 = 220.0;
pub const ORIGIN_Y: f32 = 160.0;
pub const GROUND: [u8; 3] = [0x0C, 0x0C, 0x0C];
pub const FIELD: [u8; 3] = [0x12, 0x12, 0x12];
pub const FRAME: [u8; 3] = [0xFF, 0x66, 0x00];
/// Swing arc 16 is the diameter. egui stores the radius.
pub const FRAME_RADIUS: u8 = 8;
/// Displayed 100 paints letters at the size the dial used to call 50. The dial still reads 100.
pub const ZOOM_BASIS: i32 = 200;
/// Displayed 100 paints stones, rings, and seats at the size the dial used to call 75.
/// Three over four. Letters stay on [`scale_of`].
pub const GEOM_NUM: i32 = 3;
pub const GEOM_DEN: i32 = 4;

pub const LETTER: [u8; 3] = [0xE0, 0xF4, 0xFF];
pub const SELECT: [u8; 3] = [0x00, 0xD7, 0xFF];
pub const JOIN: [u8; 3] = [0xFF, 0xC1, 0x4D];
const RING: [&str; 6] = [
    "#6B93FF", "#E879F9", "#00C853", "#D9F26A", "#A07BFF", "#67E8F9",
];
const PALETTE_CAP: i32 = 100;
pub const REFERENT: [u8; 3] = [0xE7, 0xE1, 0xFF];

/// The letter scale for one displayed zoom.
/// `zoom` below 1 is read as 1. That value is divided by [`ZOOM_BASIS`] as a float.
/// The letter face stays in layout units, and `zoom` is not stored.
/// Returns the scale that paints letters.
pub fn scale_of(zoom: i32) -> f32 {
    zoom.max(1) as f32 / ZOOM_BASIS as f32
}

/// The geometry scale for stones, rings, and seats.
/// `zoom` is passed to [`scale_of`], then multiplied by [`GEOM_NUM`] over [`GEOM_DEN`].
/// Displayed 100 paints at three quarters of [`scale_of`]. Letters stay on [`scale_of`].
/// `zoom` is not stored.
/// Returns that geometry scale.
pub fn geom_of(zoom: i32) -> f32 { // @aa-sdd PK-1517 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
    scale_of(zoom) * (GEOM_NUM as f32 / GEOM_DEN as f32)
}

/// Layout units become screen pixels on the geometry scale.
/// `zoom` below 1 is read as 1. `layout` is multiplied by that zoom and by [`GEOM_NUM`], then divided by [`ZOOM_BASIS`] times [`GEOM_DEN`], all in integers.
/// The constants stay, and neither argument is stored.
/// Returns the truncated screen-pixel count.
pub fn screen_of(layout: i32, zoom: i32) -> i32 {
    let zoom = zoom.max(1);
    layout * zoom * GEOM_NUM / (ZOOM_BASIS * GEOM_DEN)
}

/// A letter face in layout units, for a hit box. The painted face stays on [`scale_of`].
/// `face` is multiplied by [`GEOM_DEN`] over [`GEOM_NUM`].
/// Zoom is not read, and nothing is painted.
/// Returns that layout face.
fn face_layout(face: f32) -> f32 {
    face * (GEOM_DEN as f32) / (GEOM_NUM as f32)
}

/// The letter face in layout units for a seated size.
/// `points` is passed to [`crate::graph::layout::letter_face`]. Intent names and meat words share it.
/// No font is read, and nothing is painted.
/// Returns that face.
// @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
fn letter_units(points: i32) -> f32 {
    crate::graph::layout::letter_face(points) as f32
}

/// Integer division from a component pixel back to a layout coordinate on the geometry scale.
/// `zoom` below 1 is read as 1. `pixel` is multiplied by [`ZOOM_BASIS`] times [`GEOM_DEN`], then divided by that zoom times [`GEOM_NUM`].
/// The constants stay, and neither argument is stored. The remainder is dropped.
/// Returns the truncated layout coordinate.
pub fn laid(pixel: i32, zoom: i32) -> i32 {
    let zoom = zoom.max(1);
    pixel * ZOOM_BASIS * GEOM_DEN / (zoom * GEOM_NUM)
}

/// Viewport pixels become layout units, rounded, on the geometry scale.
/// `zoom` below 1 is read as 1. `pixel` is multiplied by [`ZOOM_BASIS`] times [`GEOM_DEN`], divided by that zoom times [`GEOM_NUM`], and rounded.
/// The constants stay, and neither argument is stored.
/// Returns the rounded layout coordinate.
pub fn uncomp(pixel: i32, zoom: i32) -> i32 {
    let zoom = zoom.max(1) as f32;
    ((pixel as f32) * (ZOOM_BASIS as f32 * GEOM_DEN as f32) / (zoom * GEOM_NUM as f32)).round() as i32
}

/// The inset of a rejection slash, in the same units as `span`.
/// `span` is divided by 6. The result is at least 6.
/// `span` is not stored.
/// Returns that pad.
pub fn slash_pad(span: i32) -> i32 {
    6.max(span / 6)
}

/// The stroke width of a rejection slash, in the same units as `span`.
/// `span` is divided by 8. The result is at least 6.
/// `span` is not stored.
/// Returns that thickness.
pub fn slash_thick(span: i32) -> i32 {
    6.max(span / 8)
}

/// A darker copy of one ink. Each channel of `rgb` is divided by 3 with integer division.
/// The edge width stays. `rgb` itself is not written.
/// Returns the new red, green, and blue.
pub fn darker(rgb: [u8; 3]) -> [u8; 3] {
    [rgb[0] / 3, rgb[1] / 3, rgb[2] / 3]
}

/// Whether a graph edge draws an arrowhead. It takes no parameters.
/// The body returns false, so a graph edge is a plain stroke.
/// The relation ink and the node kind show the direction. Nothing is painted and no edge is stored.
/// Returns false.
pub fn edge_wears_an_arrow() -> bool {
    false
}

/// Band and hole for one intent ring. `diameter` and the floors share one scale.
/// `scale` below 0.01 is read as 0.01.
/// A pinned ring sets the band to `diameter` over 12, and at least 3 times `scale`. An unpinned ring sets the band to `diameter` over 3, then raises it to 10 times `scale` when it is thinner than that.
/// The room for the band is `diameter` over 2 minus 8 times `scale`, and at least 4 times `scale`. A band wider than that room is cut down to the room.
/// The oval is `diameter` minus the band. The hole is the oval minus the band, and at least 4 times `scale`.
/// At half zoom the ring keeps the same share of the glyph it has at full size. `diameter`, `pinned`, and `scale` are not stored.
/// Returns the band and the hole.
pub fn ring_share(diameter: f32, pinned: bool, scale: f32) -> (f32, f32) {
    let scale = scale.max(0.01);
    let mut band = if pinned {
        (diameter / 12.0).max(3.0 * scale)
    } else {
        diameter / 3.0
    };
    if !pinned && band < 10.0 * scale {
        band = 10.0 * scale;
    }
    let mut room = diameter / 2.0 - 8.0 * scale;
    if room < 4.0 * scale {
        room = 4.0 * scale;
    }
    if band > room {
        band = room;
    }
    let oval = diameter - band;
    let mut hole = oval - band;
    if hole < 4.0 * scale {
        hole = 4.0 * scale;
    }
    (band, hole)
}

/// A meat-stone corner radius. The floor of eight shrinks with the zoom.
/// `scale` below 0.01 is read as 0.01. The corner is `span` over 2, and at least 8 times `scale`.
/// `span` and `scale` are not stored.
/// Returns that radius.
pub fn stone_corner(span: f32, scale: f32) -> f32 {
    let scale = scale.max(0.01);
    (span / 2.0).max(8.0 * scale)
}

/// The ellipse rim along the unit vector.
/// The denominator is the hypotenuse of `ry` times `ux` and `rx` times `uy`.
/// When that denominator is below 0.001 the rim is 0. Otherwise the rim is `rx` times `ry` divided by the denominator.
/// The four arguments are not stored, and nothing is painted.
/// Returns that rim, or 0 when the direction is too small.
pub fn rim_ellipse(rx: f32, ry: f32, ux: f32, uy: f32) -> f32 {
    let den = (ry * ux).hypot(rx * uy);
    if den < 0.001 {
        return 0.0;
    }
    (rx * ry) / den
}

/// Whether a pointer move counts as a drag.
/// The absolute values of `dx` and `dy` are added. A sum above 3 is a drag.
/// Neither delta is stored.
/// Returns true when the Manhattan move is past 3, and false otherwise.
pub fn is_drag(dx: i32, dy: i32) -> bool {
    dx.abs() + dy.abs() > 3
}

/// The fixed chip size. It takes no parameters.
/// The body does not read the picture and does not store a size.
/// Returns width 56 and height 32.
pub fn chip_size() -> (i32, i32) {
    (56, 32)
}

/// The layout span that paints as 32 screen pixels on the Java picture scale.
/// `zoom` below 1 is read as 1. The span is 32 times [`ZOOM_BASIS`], rounded up by `zoom`.
/// `zoom` is not stored.
/// Returns that span.
pub fn legible_floor(zoom: i32) -> i32 {
    let zoom = zoom.max(1);
    (32 * ZOOM_BASIS + zoom - 1) / zoom
}

/// Seventy-nine percent of a lifted span, in integer arithmetic.
/// `span` below 1 stays. A positive span stays at least 1.
/// `span` is not stored.
/// Returns that span.
pub fn kept_span(span: i32) -> i32 {
    if span < 1 {
        return span;
    }
    let next = span * 79 / 100;
    if next < 1 { 1 } else { next }
}

/// The painted meat span for a tethered word, in layout units.
/// A closer picture, and any page outside 10 through 13, starts from the chip, 56 by 32.
/// Pages 10 through 13 on the wide picture start from the circle, 32 by 32.
/// The smaller side is lifted to [`legible_floor`] when it is below that floor.
/// Each side then keeps seventy-nine percent.
/// A square span paints as a disc. Any other span paints as a round rectangle.
/// `zoom`, `focused`, and `page` are not stored.
/// Returns the width and the height.
// @aa-sdd L40 aetheris-plan-f-469.001.md FINESSE:f-469
pub fn meat_span(zoom: i32, focused: bool, page: i32) -> (i32, i32) {
    let (raw_w, raw_h) = if focused || !(10..=13).contains(&page) {
        chip_size()
    } else {
        (32, 32)
    };
    let floor = legible_floor(zoom);
    let small = raw_w.min(raw_h);
    let (wide, high) = if small >= floor || small < 1 {
        (raw_w, raw_h)
    } else {
        let mut wide = raw_w * floor / small;
        let mut high = raw_h * floor / small;
        if wide < 1 {
            wide = 1;
        }
        if high < 1 {
            high = 1;
        }
        (wide, high)
    };
    (kept_span(wide), kept_span(high))
}

/// The intent-ring diameter for one reach count.
/// A count below 0 is read as 0. The integer square root of that count is taken.
/// The diameter is 48 plus 12 times that root. A count of 0 is 48.
/// `reach` is not stored.
/// Returns that diameter.
// @aa-sdd L40 aetheris-plan-f-471.001.md FINESSE:f-471
pub fn intent_diameter(reach: i32) -> i32 {
    crate::graph::layout::stone(reach)
}

/// A content stamp for one model. A later model drops an older measure.
/// The hash starts as the intent count of `model`. Each intent id mixes its length and then each byte, by 31. Each held edge then mixes the lengths of its from id, its relation, and its to id.
/// `model` is not changed.
/// Returns that hash.
pub fn model_stamp(model: &GraphModel) -> u64 {
    let mut hash = model.intent_count() as u64;
    for id in model.intent_ids() {
        hash = hash.wrapping_mul(31).wrapping_add(id.len() as u64);
        for byte in id.bytes() {
            hash = hash.wrapping_mul(31).wrapping_add(byte as u64);
        }
    }
    for (from, relation, to) in model.held_edges() {
        hash = hash.wrapping_mul(31).wrapping_add(from.len() as u64);
        hash = hash.wrapping_mul(31).wrapping_add(relation.len() as u64);
        hash = hash.wrapping_mul(31).wrapping_add(to.len() as u64);
    }
    hash
}

/// One point on a Java arc. Java arcs start at 3 o'clock and run counter-clockwise.
/// `degrees` is converted to radians. The x coordinate is `cx` plus `radius` times the cosine. The y coordinate is `cy` minus `radius` times the sine, so a positive angle moves up the screen, toward smaller y.
/// The arguments are not stored, and nothing is painted.
/// Returns that x and y.
pub fn arc_point(cx: f32, cy: f32, radius: f32, degrees: f32) -> (f32, f32) {
    let rad = degrees.to_radians();
    (cx + radius * rad.cos(), cy - radius * rad.sin())
}

#[derive(Clone, Debug)]
struct CloseNode {
    id: String,
    x: i32,
    y: i32,
    held: bool,
}

pub struct GraphPicture {
    pub zoom: i32,
    /// The seated type size. An unseated picture is 20. Intent names and meat words share its letter face.
    pub type_points: i32,
    pub pan_x: i32,
    pub pan_y: i32,
    /// Pulls a node that crossed the top or the left back into the virtual space.
    pub shift_x: i32,
    pub shift_y: i32,
    pub canvas_wide: i32,
    pub canvas_high: i32,
    /// The canvas may grow. It does not shrink below this pair.
    pub grown_wide: i32,
    pub grown_high: i32,
    drag_id: Option<String>,
    /// The press latched the canvas key. An empty glyph stays open until the drag arms.
    press_seen: bool,
    /// Ctrl or command was down on the press. That hold scrolls the picture.
    canvas_hold: bool,
    travel: f32,
    armed: bool,
    coast_id: Option<String>,
    coast_left: i32,
    coast_dx: i32,
    coast_dy: i32,
    /// The last coast step, in seconds. Zero means the timer is not running.
    coast_at: f64,
    /// The intent the closer picture is seated on.
    close_for: Option<String>,
    /// The strip page. Pages 10 through 13 paint a wide-view meat word as a disc.
    page: i32,
    close: Vec<CloseNode>,
    frame_held: bool,
    held_pan_x: i32,
    held_pan_y: i32,
    held_shift_x: i32,
    held_shift_y: i32,
    held_grown_wide: i32,
    held_grown_high: i32,
    held_offset: egui::Vec2,
    held_offset_set: bool,
    /// Canvas turns for the intent tip. The shell seats them before each paint.
    turns: Vec<TurnSeat>,
    /// Diameters the picture lane posted. Empty until that post.
    reach: std::collections::HashMap<String, i32>,
    reach_stamp: u64,
    /// Shapes from the last walk. A quiet show paints these.
    keep_stamp: u64,
    /// Screen origin those shapes were painted at. A moved origin is not quiet.
    keep_at: egui::Pos2,
    keep_shapes: Option<Vec<egui::Shape>>,
    /// Walks that called `paint_nodes`. A quiet show leaves this still.
    paint_walks: u64,
    /// The UI thread replays the last plate until the field lane posts.
    defer_field: bool,
    field_asked: u64,
    /// The outstanding ask is a field change. A view move leaves this clear.
    content_ask: bool,
    /// A view ask is in flight. The next pixel inside its margin does not ask again.
    view_open: bool,
    asked_rect: egui::Rect,
    asked_clip: egui::Rect,
    field_ask: Option<FieldAsk>,
    field_plate: Option<FieldPlate>,
    /// The empty-ground hint for this rest of the pointer.
    ground_tip: GroundTip,
    /// REICHENBACH is the lens. The picture draws the lost ring. The model stays.
    reichenbach: bool,
    /// Ids the host allowed. A missing id wears the lost ring on that lens.
    allowed: Vec<String>,
    /// The last fit inputs. The same picture skips the seat walk.
    fit_key: Option<u64>,
    /// Glyphs the picture lane posted. The UI thread reads this list.
    hits: Vec<HitMark>,
    /// Edges the picture lane posted. The UI thread reads this list.
    hit_edges: Vec<HitEdge>,
    /// True after a hit list has landed. An empty list is a real post.
    hit_ready: bool,
}

impl Default for GraphPicture {
    /// The picture a new graph starts from. It takes no parameters.
    /// Zoom is 100. Pan and shift are 0. The canvas is 640 by 480, and the grown size is 0.
    /// The drag id is clear, the press is unseen, the canvas hold is up, travel is 0, and the drag is not armed.
    /// The coast id is clear, the coast count, steps, and timer are 0. The close ring is empty.
    /// The frame is not held, the held pan, shift, and grown size are 0, and the held offset is zero and unset.
    /// Turns and reach are empty, and the reach stamp is 0. The kept shapes are empty, the keep stamp is 0, and the paint walk count is 0.
    /// Field deferral is off, no stamp has been asked, and no plate is stored. The ground tip is idle.
    /// The Reichenbach lens is off and the allow-list is empty. No fit key is stored. The hit lists are empty and no hit post has landed.
    /// No model is read.
    /// Returns that picture.
    fn default() -> Self {
        Self {
            zoom: 100,
            type_points: 20,
            pan_x: 0,
            pan_y: 0,
            shift_x: 0,
            shift_y: 0,
            canvas_wide: 640,
            canvas_high: 480,
            grown_wide: 0,
            grown_high: 0,
            drag_id: None,
            press_seen: false,
            canvas_hold: false,
            travel: 0.0,
            armed: false,
            coast_id: None,
            coast_left: 0,
            coast_dx: 0,
            coast_dy: 0,
            coast_at: 0.0,
            close_for: None,
            page: 12,
            close: Vec::new(),
            frame_held: false,
            held_pan_x: 0,
            held_pan_y: 0,
            held_shift_x: 0,
            held_shift_y: 0,
            held_grown_wide: 0,
            held_grown_high: 0,
            held_offset: egui::Vec2::ZERO,
            held_offset_set: false,
            turns: Vec::new(),
            reach: std::collections::HashMap::new(),
            reach_stamp: 0,
            keep_stamp: 0,
            keep_at: egui::Pos2::ZERO,
            keep_shapes: None,
            paint_walks: 0,
            defer_field: false,
            field_asked: 0,
            content_ask: false,
            view_open: false,
            asked_rect: egui::Rect::ZERO,
            asked_clip: egui::Rect::ZERO,
            field_ask: None,
            field_plate: None,
            ground_tip: GroundTip::Idle,
            reichenbach: false,
            allowed: Vec::new(),
            fit_key: None,
            hits: Vec::new(),
            hit_edges: Vec::new(),
            hit_ready: false,
        }
    }
}

/// One canvas turn the tip can name.
/// The card is the vault id. The label is the heading on that card.
#[derive(Clone, Debug, PartialEq, Eq)]
pub struct TurnSeat {
    pub card: String,
    pub label: String,
    pub excluded: bool,
}

/// Java's coast timer is 32ms. One step is 16 viewport pixels.
const COAST_GAP: f64 = 0.032;
const COAST_PX: f32 = 16.0;
/// Empty ground names this move. The words are the hint.
const GROUND_TIP: &str = "ctrl-drag to move canvas";
/// The hint stays up this long after the control hover delay, then it closes.
const GROUND_TIP_HOLD: f64 = 1.5;

/// The empty-ground hint. Idle is the wait. Open is the short show. Spent stays quiet for this rest.
#[derive(Clone, Copy, Debug, PartialEq)]
enum GroundTip {
    Idle,
    Open { at: f64 },
    Spent,
}

/// A screen pixel becomes layout units, rounded, on the geometry scale.
/// `zoom` below 1 is read as 1. `pixel` is multiplied by [`ZOOM_BASIS`] times [`GEOM_DEN`], divided by that zoom times [`GEOM_NUM`], and rounded.
/// The constants stay, and neither argument is stored.
/// Returns the rounded layout count.
pub fn drag_units(pixel: f32, zoom: i32) -> i32 {
    let zoom = zoom.max(1) as f32;
    (pixel * ZOOM_BASIS as f32 * GEOM_DEN as f32 / (zoom * GEOM_NUM as f32)).round() as i32
}

/// The pointer on this field, in picture space.
/// `ui` supplies the latest pointer position. A missing position returns none.
/// When another layer owns that global point, the function returns none. A higher layer keeps the press.
/// Otherwise the point is moved through the layer transform when this layer has one.
/// `rect` is intersected with the clip. The bars sit outside the clip. A point inside that intersection is kept. A point outside is dropped.
/// The picture is not changed.
/// Returns the picture-space point, or none.
fn place_in_picture(ui: &egui::Ui, rect: egui::Rect) -> Option<egui::Pos2> {
    let global = ui.input(|input| input.pointer.latest_pos())?;
    match ui.ctx().layer_id_at(global) {
        Some(layer) if layer != ui.layer_id() => return None,
        _ => {}
    }
    let mut pos = global;
    if let Some(from_global) = ui.ctx().layer_transform_from_global(ui.layer_id()) {
        pos = from_global * pos;
    }
    let visible = rect.intersect(ui.clip_rect());
    if visible.contains(pos) { Some(pos) } else { None }
}

/// What one frame of the picture pointer did.
pub struct Stroke {
    pub select: Option<String>,
    pub more: bool,
    pub focus: bool,
    pub menu: Option<(String, egui::Pos2)>,
    pub nudge: Option<(String, i32, i32)>,
    /// Screen pixels. Java `panView` scrolls the viewport by this delta.
    pub pan: Option<(f32, f32)>,
    /// Layout place under the pointer, on this canvas. A plain primary click reports it.
    pub place: Option<(i32, i32)>,
    /// A node drag ended on the wide picture. The desk writes that layout.
    pub keep: bool,
}

/// One row of a graph tip. The words do not wrap.
/// `ui` has its wrap mode set to extend. A label of `text` is added with that same extend wrap.
/// The picture is not changed. There is no returned value.
pub fn line_tip(ui: &mut egui::Ui, text: &str) {
    ui.style_mut().wrap_mode = Some(egui::TextWrapMode::Extend);
    ui.add(egui::Label::new(text).wrap_mode(egui::TextWrapMode::Extend));
}

/// The hover tip is that same line.
/// `text` is copied. `response` gains an hover UI that paints the copy through [`line_tip`].
/// The picture is not changed.
/// Returns that response.
pub fn hover_line(response: egui::Response, text: &str) -> egui::Response {
    let owned = text.to_string();
    response.on_hover_ui(move |ui| line_tip(ui, &owned))
}

/// The turn labels for one intent.
/// When `model` has no `intent`, the result is empty and `rows` are not read.
/// An excluded intent uses the rows marked excluded. Any other intent uses the rows whose card it cites.
/// Canvas order is kept. A label is kept once. The kept labels are joined with a comma and a space.
/// `model` and `rows` are not changed.
/// Returns that joined list, or an empty string.
fn turn_words(model: &GraphModel, intent: &str, rows: &[TurnSeat]) -> String {
    if !model.has_intent(intent) {
        return String::new();
    }
    let mut labels = Vec::new();
    if model.excluded(intent) {
        for row in rows {
            if !row.excluded || labels.iter().any(|held: &String| held == &row.label) {
                continue;
            }
            labels.push(row.label.clone());
        }
    } else {
        let cards = model.referenced_cards(intent);
        for row in rows {
            if !cards.iter().any(|card| card == &row.card) {
                continue;
            }
            if labels.iter().any(|held: &String| held == &row.label) {
                continue;
            }
            labels.push(row.label.clone());
        }
    }
    labels.join(", ")
}

impl GraphPicture {
    /// The posted diameter for one id. A meat word stays 28. The paint thread does not gather.
    /// When `model` has no intent named `id`, the result is 28.
    /// When the picture's reach map holds `id`, the result is [`intent_diameter`] of that count.
    /// On the UI thread a missing reach stays at diameter zero, so the result is [`intent_diameter`] of 0 and the model is not gathered.
    /// Off the UI thread a missing reach gathers the count from `model` and `id`, then uses [`intent_diameter`].
    /// The picture is not changed.
    /// Returns that diameter.
    fn glyph_span(&self, model: &GraphModel, id: &str) -> i32 {
        if !model.has_intent(id) {
            return 28;
        }
        if let Some(count) = self.reach.get(id) {
            return intent_diameter(*count);
        }
        if crate::lane::on_ui() {
            return intent_diameter(0);
        }
        intent_diameter(crate::graph::layout::gather(model, id))
    }

    /// The diameter the picture uses for one id.
    /// `model` and `id` are passed to the posted-diameter read. The picture is not changed.
    /// Returns that diameter.
    pub(crate) fn diameter_of(&self, model: &GraphModel, id: &str) -> i32 {
        self.glyph_span(model, id)
    }

    /// The stamp of the posted reach. Zero is the empty picture.
    /// The picture's reach stamp is read. The picture is not changed.
    /// Returns that stamp.
    pub(crate) fn reach_stamp(&self) -> u64 {
        self.reach_stamp
    }

    /// The picture lane stores one generation.
    /// `reach` replaces the posted diameter map. `stamp` replaces the reach stamp.
    /// Zoom, seats, and the model are left alone. There is no returned value.
    pub(crate) fn store_reach(&mut self, reach: std::collections::HashMap<String, i32>, stamp: u64) {
        self.reach = reach;
        self.reach_stamp = stamp;
    }

    /// The shell seats the canvas turns before the picture paints.
    /// `rows` is copied onto the picture. An empty roster still replaces the turns, so the turns key stays on an intent tip.
    /// `rows` itself is not changed. Zoom and seats are left alone. There is no returned value.
    pub fn seat_turns(&mut self, rows: &[TurnSeat]) {
        self.turns = rows.to_vec();
    }

    /// Whether a node drag or its coast is still moving. The seat write waits until this is false.
    /// The picture is read for an armed drag, a drag id, or a coast count above 0. The picture is not changed.
    /// Returns true when any of those is set.
    pub fn node_settling(&self) -> bool {
        self.armed || self.drag_id.is_some() || self.coast_left > 0
    }

    /// Java `stopCoast` zeros the coast and stops the timer. The drag identity stays.
    /// The coast id is cleared. The coast count, both coast steps, and the coast time are set to 0.
    /// The drag id, the armed flag, the press, and the canvas hold stay. There is no returned value.
    pub fn stop_coast(&mut self) {
        self.coast_id = None;
        self.coast_left = 0;
        self.coast_dx = 0;
        self.coast_dy = 0;
        self.coast_at = 0.0;
    }

    /// The gesture is over. Reset Layout uses this. A release clears the same fields after the keep.
    /// The coast is stopped, then the drag id, the press, the canvas hold, the armed flag, and the travel are cleared.
    /// Pan, shift, seats, and zoom stay. There is no returned value.
    pub fn end_drag(&mut self) {
        self.stop_coast();
        self.drag_id = None;
        self.press_seen = false;
        self.canvas_hold = false;
        self.armed = false;
        self.travel = 0.0;
    }

    /// The first double-click remembers the zoomed-out frame. A later one keeps it.
    /// When the frame is already held, the function returns and the stored frame stays.
    /// Otherwise the held flag is set, and the current pan, shift, and grown size are copied. `offset` is stored and marked set.
    /// Zoom and the live pan stay where they are. There is no returned value.
    pub fn hold_frame(&mut self, offset: egui::Vec2) {
        if self.frame_held {
            return;
        }
        self.frame_held = true;
        self.held_pan_x = self.pan_x;
        self.held_pan_y = self.pan_y;
        self.held_shift_x = self.shift_x;
        self.held_shift_y = self.shift_y;
        self.held_grown_wide = self.grown_wide;
        self.held_grown_high = self.grown_high;
        self.held_offset = offset;
        self.held_offset_set = true;
    }

    /// The frame from before the double-click. The zoom stays.
    /// The close ring is dropped first.
    /// When no frame is held, the pan and the shift stay and the result is none.
    /// Otherwise the held pan, shift, and grown size are copied back, and the held flag is cleared. The held copies themselves are not wiped.
    /// Returns the held offset when it was set, and none when it was not.
    pub fn restore_frame(&mut self) -> Option<egui::Vec2> {
        self.drop_cluster();
        if !self.frame_held {
            return None;
        }
        self.pan_x = self.held_pan_x;
        self.pan_y = self.held_pan_y;
        self.shift_x = self.held_shift_x;
        self.shift_y = self.held_shift_y;
        self.grown_wide = self.held_grown_wide;
        self.grown_high = self.held_grown_high;
        self.frame_held = false;
        self.held_offset_set.then_some(self.held_offset)
    }

    /// A reset forgets the held frame and the close ring.
    /// The held flag is cleared. The close focus and the close seats are cleared. The live pan, shift, and zoom are not restored and not changed.
    /// There is no returned value.
    pub fn drop_frame(&mut self) {
        self.frame_held = false;
        self.drop_cluster();
    }

    /// The close ring is forgotten.
    /// The close focus is cleared and the close seats are emptied.
    /// The wide-picture seats, the pan, the shift, and the zoom stay. There is no returned value.
    pub fn drop_cluster(&mut self) {
        self.close_for = None;
        self.close.clear();
    }

    /// The seat the closer picture draws. Empty when the wide picture is open.
    /// When no close focus is set, the result is none and `id` is not looked up.
    /// Otherwise the close list is searched for `id`.
    /// The picture is not changed. The stored layout seats stay.
    /// Returns that close x and y, or none when `id` is not on the ring.
    pub fn close_xy(&self, id: &str) -> Option<(i32, i32)> {
        if self.close_for.is_none() {
            return None;
        }
        self.close.iter().find(|row| row.id == id).map(|row| (row.x, row.y))
    }

    /// The opening ring. The same focus keeps the seats already written.
    /// When the close focus is already `focus`, the close list stays and the function returns.
    /// Otherwise the current close list is copied, then cleared, and `focus` becomes the close focus.
    /// The layout place of `focus` in `seats` is the anchor. A prior close row for `focus` keeps its own x, y, and held flag. That focus row is written first.
    /// Each meat word of the focus intent in `model` keeps a prior held place. A word that was not held is placed only when `model` shows it under `focus`, at the focus seat plus the word's layout offset from the anchor.
    /// Other intents that `model` shows under `focus` are the doors. The radius starts at 96. Each shown meat word can raise it to the word's distance from the anchor plus 64. When more than one door is present, the chord that keeps 36 units between doors can raise it further.
    /// Each door keeps a prior held place. A door that was not held is placed on that circle, starting at the top and stepping a full turn across the door count.
    /// A prior held row whose id was not written again is put back, still held.
    /// The layout `seats` and `model` are not changed. Zoom and pan stay. There is no returned value.
    pub fn place_close(&mut self, model: &GraphModel, seats: &[Seat], focus: &str) {
        if self.close_for.as_deref() == Some(focus) {
            return;
        }
        let prior = self.close.clone();
        self.close.clear();
        self.close_for = Some(focus.to_string());
        let (layout_x, layout_y) = layout_xy(seats, focus);
        let mut focus_x = layout_x;
        let mut focus_y = layout_y;
        let mut focus_held = false;
        if let Some(kept) = prior.iter().find(|row| row.id == focus) {
            focus_x = kept.x;
            focus_y = kept.y;
            focus_held = kept.held;
        }
        self.put_close(focus, focus_x, focus_y, focus_held);
        let words: Vec<String> = model
            .intent(focus)
            .map(|node| node.words.iter().map(|meat| meat.word.clone()).collect())
            .unwrap_or_default();
        for word in &words {
            if let Some(kept) = prior.iter().find(|row| row.id == *word && row.held) {
                self.put_close(&kept.id, kept.x, kept.y, true);
                continue;
            }
            if !model.shown(Some(focus), word) {
                continue;
            }
            let (wx, wy) = layout_xy(seats, word);
            self.put_close(word, focus_x + wx - layout_x, focus_y + wy - layout_y, false);
        }
        let doors: Vec<String> = model
            .intent_ids()
            .into_iter()
            .filter(|id| id != focus && model.shown(Some(focus), id))
            .collect();
        let mut radius = 96;
        for word in &words {
            let (wx, wy) = layout_xy(seats, word);
            let need = ((wx - layout_x) as f64).hypot((wy - layout_y) as f64).round() as i32 + 64;
            if need > radius {
                radius = need;
            }
        }
        let count = doors.len();
        if count > 1 {
            let sin = (std::f64::consts::PI / count as f64).sin();
            if sin > 0.0 {
                let chord = (36.0 / sin).ceil() as i32;
                if chord > radius {
                    radius = chord;
                }
            }
        }
        for (index, door) in doors.iter().enumerate() {
            if let Some(kept) = prior.iter().find(|row| row.id == *door && row.held) {
                self.put_close(&kept.id, kept.x, kept.y, true);
                continue;
            }
            let angle = (-std::f64::consts::PI / 2.0) + ((2.0 * std::f64::consts::PI * index as f64) / count as f64);
            let ring_x = (angle.cos() * radius as f64).round() as i32;
            let ring_y = (angle.sin() * radius as f64).round() as i32;
            self.put_close(door, focus_x + ring_x, focus_y + ring_y, false);
        }
        for kept in &prior {
            if !kept.held || self.close.iter().any(|row| row.id == kept.id) {
                continue;
            }
            self.put_close(&kept.id, kept.x, kept.y, true);
        }
    }

    /// A drag in the closer picture. The stored layout seat stays.
    /// When no close focus is set, the close list stays and the function returns.
    /// When `id` is already on the ring, its x and y gain `dx` and `dy`, and the row is marked held.
    /// Otherwise the layout place of `id` in `seats` is read, and a held row is added at that place plus `dx` and `dy`.
    /// `seats` are not written. There is no returned value.
    pub fn shift_close(&mut self, seats: &[Seat], id: &str, dx: i32, dy: i32) {
        if self.close_for.is_none() {
            return;
        }
        if let Some(row) = self.close.iter_mut().find(|row| row.id == id) {
            row.x += dx;
            row.y += dy;
            row.held = true;
            return;
        }
        let (x, y) = layout_xy(seats, id);
        self.put_close(id, x + dx, y + dy, true);
    }

    /// A layout choice on the closer picture.
    /// When no close focus is set, the close list stays and the function returns.
    /// Each seat in `placed` is written at that seat's x plus `dx` and y plus `dy`, and held is cleared. An id already on the ring is updated. A new id is appended.
    /// A close row whose id is not in `placed` stays, so a focused intent the caller left out stays where it is.
    /// The stored layout seats stay. The close focus stays. There is no returned value.
    pub fn seat_focus(&mut self, placed: &[Seat], dx: i32, dy: i32) {
        if self.close_for.is_none() {
            return;
        }
        for seat in placed {
            let x = seat.x + dx;
            let y = seat.y + dy;
            if let Some(index) = self.close.iter().position(|row| row.id == seat.id) {
                let row = &mut self.close[index];
                row.x = x;
                row.y = y;
                row.held = false;
            } else {
                self.close.push(CloseNode {
                    id: seat.id.clone(),
                    x,
                    y,
                    held: false,
                });
            }
        }
    }

    /// One row appended to the close ring.
    /// `id` is copied. `x`, `y`, and `held` are stored on the new row.
    /// An older row with the same id is not removed. The close focus is not changed. There is no returned value.
    fn put_close(&mut self, id: &str, x: i32, y: i32, held: bool) {
        self.close.push(CloseNode {
            id: id.to_string(),
            x,
            y,
            held,
        });
    }

    /// The place a shown node is drawn. The close ring wins. The stored seat is the wide picture.
    /// When `model` does not show `id` under the close focus, the result is none.
    /// When the close ring has `id`, that row's x and y are returned.
    /// Otherwise the first matching seat in `seats` is returned.
    /// The picture, `model`, and `seats` are not changed.
    /// Returns that place, or none.
    fn draw_at(&self, model: &GraphModel, seats: &[Seat], id: &str) -> Option<(f32, f32)> {
        if !model.shown(self.close_for.as_deref(), id) {
            return None;
        }
        if let Some(row) = self.close.iter().find(|row| row.id == id) {
            return Some((row.x as f32, row.y as f32));
        }
        seat_of(seats, id)
    }

    /// The intent under the pointer. The disk and the painted name count. A meat word is not an intent.
    /// `pos` is converted from `rect` into layout units with the geometry scale, the origin, the pan, and the shift.
    /// When the posted hit list is the read for this thread, that list is searched for an intent only.
    /// Otherwise each intent id in `model` that is shown is tested. A missing draw place is skipped. The glyph reach is half the posted diameter plus 5. The painted name is tested as well. The smallest glyph area that contains the point is kept.
    /// `model` and `seats` are not changed. The picture is not changed.
    /// Returns that intent id, or none.
    fn intent_at(
        &self,
        rect: egui::Rect,
        pos: egui::Pos2,
        model: &GraphModel,
        seats: &[Seat],
    ) -> Option<String> {
        let scale = geom_of(self.zoom);
        let x = (pos.x - rect.min.x) / scale - ORIGIN_X - self.pan_x as f32 - self.shift_x as f32;
        let y = (pos.y - rect.min.y) / scale - ORIGIN_Y - self.pan_y as f32 - self.shift_y as f32;
        // @aa-sdd L40 aetheris-plan-f-437.001.md FINESSE:f-437
        // The posted list names the intent. This thread does not walk the model.
        if self.posted_reads() {
            return self.posted_node(x, y, true);
        }
        let mut found: Option<(String, i32)> = None;
        for node in model.intent_ids() {
            if !model.shown(self.close_for.as_deref(), &node) {
                continue;
            }
            let Some((sx, sy)) = self.draw_at(model, seats, &node) else {
                continue;
            };
            let d = self.glyph_span(model, &node);
            let reach = d as f32 / 2.0 + 5.0;
            let on_glyph = (x - sx).abs() <= reach && (y - sy).abs() <= reach;
            let on_name = Self::intent_name_hits(sx, sy, &node, x, y, letter_units(self.type_points));
            if on_glyph || on_name {
                let area = d * d;
                if found.as_ref().is_none_or(|(_, prior)| area < *prior) {
                    found = Some((node, area));
                }
            }
        }
        found.map(|(id, _)| id)
    }

    /// A layout seat in picture space, before the zoom.
    /// `seat_x` and `seat_y` are added to the origin, the pan, and the shift. Zoom is not read.
    /// The picture is not changed.
    /// Returns that x and y.
    pub fn spot(&self, seat_x: i32, seat_y: i32) -> (f32, f32) {
        (
            ORIGIN_X + self.pan_x as f32 + self.shift_x as f32 + seat_x as f32,
            ORIGIN_Y + self.pan_y as f32 + self.shift_y as f32 + seat_y as f32,
        )
    }

    /// The node center in component pixels. The zoom basis divides the layout spot through the geometry scale.
    /// `seat_x` and `seat_y` become a picture-space spot, then both axes are multiplied by the geometry scale of the current zoom.
    /// The picture is not changed.
    /// Returns those screen pixels, measured from the canvas origin.
    pub fn screen_spot(&self, seat_x: i32, seat_y: i32) -> (f32, f32) {
        let scale = geom_of(self.zoom);
        let (x, y) = self.spot(seat_x, seat_y);
        (x * scale, y * scale)
    }

    // @aa-sdd L40 aetheris-plan-f-434.001.md FINESSE:f-434
    /// The canvas is at least the viewport and at least the seats. It does not shrink below the grown size.
    /// A stamp of `model`, `seats`, `view`, and the current pan, shift, zoom, and close ring is compared with the last fit. The same inputs keep the canvas already fitted, and the function returns.
    /// When the close focus is unset and the close list is empty, the wide picture is read. Each seat is read once there, and the first row wins a repeated id. Any other close state reads the places the picture would draw.
    /// A seat above or left of the 32-unit margin grows the shift, so the virtual space includes that drag. The shift is not reduced.
    /// The needed width and height pass through the screen scale, with a floor of 1. The grown size advances only when the new size is larger. `view` that is not finite counts as 1. The canvas is the grown size or the view, whichever is larger.
    /// `model` and `seats` are not changed. Zoom stays. The fit key is stored after the shift update. There is no returned value.
    pub fn fit_canvas(&mut self, model: &GraphModel, seats: &[Seat], view: egui::Vec2) {
        let key = self.fit_stamp(model, seats, view);
        if self.fit_key == Some(key) {
            return;
        }
        let (min_left, min_top, max_right, max_bottom) = if self.close_for.is_none() && self.close.is_empty() {
            self.fit_wide(model, seats)
        } else {
            self.fit_close(model, seats)
        };
        let need_x = if min_left < 32 { 32 - min_left } else { 0 };
        let need_y = if min_top < 32 { 32 - min_top } else { 0 };
        if need_x > self.shift_x {
            self.shift_x = need_x;
        }
        if need_y > self.shift_y {
            self.shift_y = need_y;
        }
        let zoom = self.zoom.max(1);
        let mut wide = screen_of((max_right + self.shift_x + 48).max(640), zoom);
        let mut high = screen_of((max_bottom + self.shift_y + 48).max(480), zoom);
        if wide < 1 {
            wide = 1;
        }
        if high < 1 {
            high = 1;
        }
        if wide > self.grown_wide {
            self.grown_wide = wide;
        }
        if high > self.grown_high {
            self.grown_high = high;
        }
        let view_w = if view.x.is_finite() { view.x.max(1.0) as i32 } else { 1 };
        let view_h = if view.y.is_finite() { view.y.max(1.0) as i32 } else { 1 };
        self.canvas_wide = self.grown_wide.max(view_w);
        self.canvas_high = self.grown_high.max(view_h);
        self.fit_key = Some(self.fit_stamp(model, seats, view));
    }

    /// The wide picture draws every seat at its own coordinates. The first row wins a repeated id.
    /// Intent ids in `model` are collected. The first x and the first y of each id in `seats` are kept.
    /// Each seat then grows the bounds from that first place and from the known span of its id.
    /// The picture, `model`, and `seats` are not changed. The bounds start at 0.
    /// Returns the minimum left, the minimum top, the maximum right, and the maximum bottom.
    fn fit_wide(&self, model: &GraphModel, seats: &[Seat]) -> (i32, i32, i32, i32) {
        let intents: std::collections::HashSet<String> = model.intent_ids().into_iter().collect();
        let mut at: std::collections::HashMap<&str, i32> = std::collections::HashMap::with_capacity(seats.len());
        let mut ay: std::collections::HashMap<&str, i32> = std::collections::HashMap::with_capacity(seats.len());
        for seat in seats {
            at.entry(seat.id.as_str()).or_insert(seat.x);
            ay.entry(seat.id.as_str()).or_insert(seat.y);
        }
        let mut min_left = 0;
        let mut min_top = 0;
        let mut max_right = 0;
        let mut max_bottom = 0;
        for seat in seats {
            let Some(&x) = at.get(seat.id.as_str()) else {
                continue;
            };
            let Some(&y) = ay.get(seat.id.as_str()) else {
                continue;
            };
            let d = self.span_known(model, &intents, &seat.id);
            self.grow_bounds(seat.id.len() as i32, x, y, d, &mut min_left, &mut min_top, &mut max_right, &mut max_bottom);
        }
        (min_left, min_top, max_right, max_bottom)
    }

    /// The closer picture's bounds. A node the picture does not draw is left out.
    /// Intent ids in `model` are collected. Each seat in `seats` is drawn at the close place or the layout place. A missing place is skipped. The known span grows the bounds.
    /// The picture, `model`, and `seats` are not changed. The bounds start at 0.
    /// Returns the minimum left, the minimum top, the maximum right, and the maximum bottom.
    fn fit_close(&self, model: &GraphModel, seats: &[Seat]) -> (i32, i32, i32, i32) {
        let intents: std::collections::HashSet<String> = model.intent_ids().into_iter().collect();
        let mut min_left = 0;
        let mut min_top = 0;
        let mut max_right = 0;
        let mut max_bottom = 0;
        for seat in seats {
            let Some((x, y)) = self.draw_at(model, seats, &seat.id) else {
                continue;
            };
            let d = self.span_known(model, &intents, &seat.id);
            self.grow_bounds(
                seat.id.len() as i32,
                x as i32,
                y as i32,
                d,
                &mut min_left,
                &mut min_top,
                &mut max_right,
                &mut max_bottom,
            );
        }
        (min_left, min_top, max_right, max_bottom)
    }

    /// One seat grows the four fit bounds.
    /// `name` is a character count. The name width is `name` times 12. The center is the origin plus the pan plus `x` and `y`.
    /// The left sits half of `d` before that center. The top sits half of `d`, plus 8, plus the letter face in layout units, above that center. The right adds half of `d`, plus 8, plus the name width. The bottom adds half of `d`, plus 24.
    /// `min_left`, `min_top`, `max_right`, and `max_bottom` move only when this seat is farther out.
    /// The picture's pan and the seated size are read and not written. There is no returned value.
    // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
    fn grow_bounds(
        &self,
        name: i32,
        x: i32,
        y: i32,
        d: i32,
        min_left: &mut i32,
        min_top: &mut i32,
        max_right: &mut i32,
        max_bottom: &mut i32,
    ) {
        let units = letter_units(self.type_points);
        let up = (d / 2) as f32 + 8.0 + face_layout(units);
        let wide = name * 12;
        let sx = ORIGIN_X as i32 + self.pan_x + x;
        let sy = ORIGIN_Y as i32 + self.pan_y + y;
        let left = sx - d / 2;
        let top = (sy as f32 - up).floor() as i32;
        let right = sx + d / 2 + 8 + wide;
        let bottom = sy + d / 2 + 24;
        if left < *min_left {
            *min_left = left;
        }
        if top < *min_top {
            *min_top = top;
        }
        if right > *max_right {
            *max_right = right;
        }
        if bottom > *max_bottom {
            *max_bottom = bottom;
        }
    }

    /// A meat word stays 28. An intent uses the posted reach. The wide picture does not scan the model per seat.
    /// When `id` is not in `intents`, the result is 28.
    /// When the reach map holds `id`, the result is [`intent_diameter`] of that count.
    /// On the UI thread a missing reach is [`intent_diameter`] of 0. Off the UI thread the count is gathered from `model` and `id`.
    /// The picture is not changed.
    /// Returns that diameter.
    fn span_known(&self, model: &GraphModel, intents: &std::collections::HashSet<String>, id: &str) -> i32 {
        if !intents.contains(id) {
            return 28;
        }
        if let Some(count) = self.reach.get(id) {
            return intent_diameter(*count);
        }
        if crate::lane::on_ui() {
            return intent_diameter(0);
        }
        intent_diameter(crate::graph::layout::gather(model, id))
    }

    /// The inputs that decide whether the canvas is already fitted.
    /// The hash mixes the edit stamp of `model` with the reach stamp, then the zoom, the seated size, both pans, both shifts, the bits of `view` x and y, and the close focus.
    /// Each close row mixes its id, x, and y. The held flag is not mixed. Each seat in `seats` mixes its id, x, and y.
    /// The picture, `model`, and `seats` are not changed.
    /// Returns that hash.
    fn fit_stamp(&self, model: &GraphModel, seats: &[Seat], view: egui::Vec2) -> u64 {
        let mut hash = mix(model.edited(), self.reach_stamp);
        hash = mix_i(hash, self.zoom);
        hash = mix_i(hash, self.type_points);
        hash = mix_i(hash, self.pan_x);
        hash = mix_i(hash, self.pan_y);
        hash = mix_i(hash, self.shift_x);
        hash = mix_i(hash, self.shift_y);
        hash = mix_f(hash, view.x);
        hash = mix_f(hash, view.y);
        hash = mix_str(hash, self.close_for.as_deref().unwrap_or(""));
        for row in &self.close {
            hash = mix_str(hash, &row.id);
            hash = mix_i(hash, row.x);
            hash = mix_i(hash, row.y);
        }
        for seat in seats {
            hash = mix_str(hash, &seat.id);
            hash = mix_i(hash, seat.x);
            hash = mix_i(hash, seat.y);
        }
        hash
    }

    /// Keeps the dragged node inside the viewport.
    /// `before` is the screen spot after the nudge and before this fit. `after` is the screen spot after the fit.
    /// The scroll starts at `offset` plus the difference from `before` to `after`.
    /// When `view` is under 1 on either axis, `offset` is returned and the canvas stays.
    /// A 4-pixel edge is kept. The top edge also keeps the letter face, so the name stays inside that edge. On an axis whose viewport is wider than twice the 4-pixel edge, the scroll moves so the `after` spot stays inside its edge.
    /// The canvas then grows to cover the scroll plus `view`, and a negative scroll is cleared.
    /// The grown size advances to the ceiled width and height when those are larger. The canvas becomes the larger of itself and the grown size. It does not shrink.
    /// The scroll is then clamped to the canvas minus `view`.
    /// Zoom, pan, shift, and the seats stay.
    /// Returns the scroll.
    pub fn reveal(
        &mut self,
        before: (f32, f32),
        after: (f32, f32),
        offset: egui::Vec2,
        view: egui::Vec2,
    ) -> egui::Vec2 {
        let mut vx = offset.x + (after.0 - before.0);
        let mut vy = offset.y + (after.1 - before.1);
        let vpw = view.x;
        let vph = view.y;
        if vpw < 1.0 || vph < 1.0 {
            return offset;
        }
        let edge = 4.0;
        // The name sits above the stone. The top edge keeps that face inside the viewport.
        // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
        let units = letter_units(self.type_points);
        let above = (8.0 + face_layout(units)) * geom_of(self.zoom);
        let top_edge = edge + above;
        let screen_x = after.0 - vx;
        let screen_y = after.1 - vy;
        if vpw > edge * 2.0 {
            if screen_x < edge {
                vx = after.0 - edge;
            } else if screen_x > vpw - edge {
                vx = after.0 - (vpw - edge);
            }
        }
        if vph > edge * 2.0 {
            if screen_y < top_edge {
                vy = after.1 - top_edge;
            } else if screen_y > vph - edge {
                vy = after.1 - (vph - edge);
            }
        }
        let mut wide = self.canvas_wide.max(1) as f32;
        let mut high = self.canvas_high.max(1) as f32;
        if vx + vpw > wide {
            wide = vx + vpw;
        }
        if vy + vph > high {
            high = vy + vph;
        }
        if vx < 0.0 {
            vx = 0.0;
        }
        if vy < 0.0 {
            vy = 0.0;
        }
        let wide_i = wide.ceil() as i32;
        let high_i = high.ceil() as i32;
        if wide_i > self.grown_wide {
            self.grown_wide = wide_i;
        }
        if high_i > self.grown_high {
            self.grown_high = high_i;
        }
        self.canvas_wide = self.canvas_wide.max(self.grown_wide);
        self.canvas_high = self.canvas_high.max(self.grown_high);
        let max_x = (self.canvas_wide as f32 - vpw).max(0.0);
        let max_y = (self.canvas_high as f32 - vph).max(0.0);
        if vx > max_x {
            vx = max_x;
        }
        if vy > max_y {
            vy = max_y;
        }
        egui::vec2(vx, vy)
    }

    /// Draws the field in screen pixels, then the node layer at the geometry scale. Letters stay on the letter scale.
    /// The orange frame is not this canvas. The desk paints it on the view.
    /// `ui` allocates the canvas at the stored width and height, with click and drag. The ground fills that rectangle. The field fills it inset by 8, with the frame radius.
    /// The field stamp is taken from `model`, `seats`, `picked`, the canvas rectangle, and the painter clip.
    /// A quiet show has no drag id, has kept shapes, has the same stamp, and has the same canvas origin. It paints those kept shapes and does not walk the nodes.
    /// When the field is deferred and this is the UI thread, a plate whose stamp matches, or a plate that differs only by the drag, is painted and shifted. A drag that leaves the gathered margin posts one view ask. A view move past the plate margin posts one view ask. A stamp miss paints the last keep and posts one content ask.
    /// Any other show walks the nodes, counts that walk, and stores the new keep. The lost ring is painted after the keep is stored, so it stays off the plate.
    /// A primary press inside the picture stops the coast and marks the press. Ctrl or command holds the canvas and clears the drag id. Any other press stores the hit under the pointer.
    /// Travel after the press frame arms the drag once the pointer has moved more than 3 pixels. An armed canvas hold reports a pan of the pointer delta. An armed node reports a nudge of that delta in layout units, plus a coast step.
    /// A release stops the coast. Keep is set when the drag was armed on a node and the canvas was not held. The drag id, the press, the hold, the travel, and the armed flag are then cleared.
    /// A double or triple click on an intent focuses that intent, drops the nudge, the pan, and the keep, and stops the coast.
    /// A secondary click on an intent opens the menu at the pointer. A meat word and empty ground do not open that menu.
    /// A primary click that was not a drag and not a menu selects the hit. A focus click selects the focused intent instead.
    /// A plain primary click also reports the layout place. A double-click, a drag, and a menu leave that place empty.
    /// While the button is up, the hover tip is shown. A press returns the ground tip to idle unless it is already spent.
    /// `model` and `seats` are not written.
    /// Returns the stroke of select, modifier, focus, menu, nudge, pan, place, and keep.
    pub fn ui(&mut self, ui: &mut egui::Ui, model: &GraphModel, seats: &[Seat], picked: &[String]) -> Stroke {
        let wide = self.canvas_wide.max(1) as f32;
        let high = self.canvas_high.max(1) as f32;
        let (rect, response) = ui.allocate_exact_size(egui::vec2(wide, high), egui::Sense::click_and_drag());
        // @aa-sdd L40 aetheris-plan-f-394.001.md FINESSE:f-394
        // The egui thread paints the field. A plate image is not the field.
        let painter = ui.painter_at(rect);
        painter.rect_filled(rect, 0.0, rgb(GROUND));
        painter.rect_filled(rect.shrink(8.0), FRAME_RADIUS, rgb(FIELD));
        // @aa-sdd L40 aetheris-plan-f-395.001.md FINESSE:f-395
        // The quiet show paints the keep. A new stamp walks the field once.
        let clip = painter.clip_rect();
        let stamp = self.field_stamp(model, seats, picked, rect, clip);
        // A drag frame is not quiet. The kept shapes would sit on the old seats.
        let quiet = self.drag_id.is_none()
            && self.keep_shapes.is_some()
            && self.keep_stamp == stamp
            && self.keep_at == rect.min;
        if quiet {
            if let Some(shapes) = &self.keep_shapes {
                for shape in shapes {
                    painter.add(shape.clone());
                }
            }
        } else if self.defer_field && crate::lane::on_ui() {
            // @aa-sdd L40 aetheris-plan-f-425.001.md FINESSE:f-425
            // A stamp miss paints the last plate. The field lane walks. This thread emits.
            // @aa-sdd L40 aetheris-plan-f-429.001.md FINESSE:f-429
            // A view move shifts that plate. The lane walks when the field changes.
            // @aa-sdd L40 aetheris-plan-f-430.001.md FINESSE:f-430
            // A node drag shifts the marks it owns. The lane walks when the drag ends.
            let same = self.field_plate.as_ref().is_some_and(|plate| plate.stamp == stamp);
            let dragged = self.drag_plate(model, seats, picked, rect, clip);
            if same || dragged {
                self.paint_plate(&painter, stamp, rect, clip, seats, dragged);
                if dragged {
                    if !self.moving_inside(model, seats) && !self.view_ask_covers(rect) {
                        self.post_field_ask(stamp, rect, clip, seats, picked, false);
                    }
                } else if !self.within_plate_margin(rect) && !self.view_ask_covers(rect) {
                    self.post_field_ask(stamp, rect, clip, seats, picked, false);
                }
            } else {
                if let Some(shapes) = &self.keep_shapes {
                    for shape in shapes {
                        painter.add(shape.clone());
                    }
                }
                if self.field_asked != stamp {
                    self.post_field_ask(stamp, rect, clip, seats, picked, true);
                }
            }
        } else {
            let before = paint_len(&painter);
            self.paint_nodes(&painter, rect, model, seats, picked);
            self.paint_walks = self.paint_walks.saturating_add(1);
            self.keep_stamp = stamp;
            self.keep_at = rect.min;
            self.keep_shapes = Some(harvest_shapes(&painter, before));
        }
        // @aa-sdd L40 aetheris-plan-f-427.001.md FINESSE:f-427
        // The lost ring is read when the picture paints. It stays off the kept plate.
        self.paint_lost(&painter, rect, model, seats, picked);
        let mut nudge = None;
        let mut pan = None;
        let mut dragged = false;
        let mut keep = false;
        // @aa-sdd L40 aetheris-plan-f-413.001.md FINESSE:f-413
        // Java keeps one listener on the picture. The canvas is that sensor.
        // A glyph is a painted disk. It is not its own drag widget.
        let active = response;
        let primary_down = ui.input(|input| input.pointer.button_down(egui::PointerButton::Primary));
        let primary_pressed = ui.input(|input| input.pointer.primary_pressed());
        // A discarded pass consumes the press event. The pointer is still on that point.
        let still_on_press = ui.input(|input| {
            match (input.pointer.press_origin(), input.pointer.latest_pos()) {
                (Some(origin), Some(latest)) => origin.distance(latest) <= 0.5,
                _ => false,
            }
        });
        // @aa-sdd L40 aetheris-plan-f-412.001.md FINESSE:f-412
        // Java records the press hit and follows that node.
        // A widget that takes the drag is not that hit, so the picture reads the pointer.
        if !self.armed && primary_down && (primary_pressed || still_on_press) {
            if let Some(pos) = place_in_picture(ui, rect) {
                if !self.press_seen {
                    self.stop_coast();
                    self.press_seen = true;
                }
                // Ctrl and command are the same key the pick already uses.
                // That press scrolls the picture for the whole hold, glyph or empty ground.
                let canvas = ui.input(|input| input.modifiers.ctrl || input.modifiers.command);
                self.canvas_hold = canvas;
                if canvas {
                    self.drag_id = None;
                } else {
                    self.drag_id = self.hit(rect, pos, model, seats, picked);
                }
            }
        }
        // The press frame is the origin. Travel starts on the later moves.
        if primary_down && self.press_seen && !primary_pressed {
            let delta = ui.input(|input| input.pointer.delta());
            self.travel += delta.x.abs() + delta.y.abs();
            if self.travel > 3.0 {
                self.armed = true;
            }
            if self.armed {
                if self.canvas_hold {
                    self.stop_coast();
                    if delta.x != 0.0 || delta.y != 0.0 {
                        pan = Some((delta.x, delta.y));
                    }
                } else if let Some(id) = self.drag_id.clone() {
                    let (cx, cy) = self.coast_step(ui);
                    let dx = drag_units(delta.x, self.zoom) + cx;
                    let dy = drag_units(delta.y, self.zoom) + cy;
                    if dx != 0 || dy != 0 {
                        nudge = Some((id, dx, dy));
                    }
                }
            }
        }
        if !primary_down {
            // Java mouseReleased calls stopCoast before the seat write.
            // The release does not slide the node.
            let node = self.drag_id.is_some();
            let canvas = self.canvas_hold;
            dragged = self.armed;
            self.stop_coast();
            // @aa-sdd L40 aetheris-plan-f-416.001.md FINESSE:f-416
            keep = dragged && node && !canvas;
            self.drag_id = None;
            self.press_seen = false;
            self.canvas_hold = false;
            self.travel = 0.0;
            self.armed = false;
        }
        // Java add-or-remove is Control. A command click replaces the selection.
        // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
        let more = ui.input(|input| input.modifiers.ctrl);
        let pointer = active.interact_pointer_pos();
        // Java mousePressed focuses when clickCount is 2 or more. egui splits that into double and triple.
        let focus_name = if active.double_clicked() || active.triple_clicked() {
            pointer.and_then(|pos| self.intent_at(rect, pos, model, seats))
        } else {
            None
        };
        if focus_name.is_some() {
            nudge = None;
            pan = None;
            keep = false;
            self.stop_coast();
            self.drag_id = None;
            self.armed = false;
            self.travel = 0.0;
        }
        // Exclude and Color belong to an intent. A meat word and empty ground do not open that menu.
        let menu = if active.secondary_clicked() {
            pointer.and_then(|pos| self.intent_at(rect, pos, model, seats).map(|id| (id, pos)))
        } else {
            None
        };
        let named = pointer.and_then(|pos| self.hit(rect, pos, model, seats, picked));
        let select = if focus_name.is_some() {
            focus_name.clone()
        } else if active.clicked() && !dragged && menu.is_none() {
            named.clone()
        } else {
            None
        };
        // A plain click reports the place on this canvas. A double-click leaves that place empty.
        // A drag is not that click. Java reads `dragging` before it clears the gesture.
        let place = if active.clicked() && !dragged && focus_name.is_none() && menu.is_none() {
            pointer.map(|pos| self.canvas_at(rect, pos))
        } else {
            None
        };
        if !primary_down {
            self.tip_node(ui, rect, model, seats);
        } else if self.ground_tip != GroundTip::Spent {
            // A press hides the hint. The wait starts again after the release.
            self.ground_tip = GroundTip::Idle;
        }
        Stroke {
            select,
            more,
            focus: focus_name.is_some(),
            menu,
            nudge,
            pan,
            place,
            keep,
        }
    }

    /// Java arms the coast when the pointer leaves the viewport, then steps 16 pixels.
    /// `ui` supplies the pointer and the clip. A missing pointer stops the coast and returns 0 and 0.
    /// A pointer left of the clip sets a negative x step. A pointer at or past the right sets a positive x step. The y step uses the top and the bottom the same way. A clip axis of no size stays at 0.
    /// A pointer inside the viewport stops the timer and returns 0 and 0.
    /// Otherwise the coast direction, the coast count, and the drag id are stored, and a repaint is requested after 32 milliseconds.
    /// The first step waits one timer. A coast time of 0 stores the current time and returns 0 and 0. A gap under 32 milliseconds also returns 0 and 0.
    /// When the gap has elapsed, the coast time advances and the 16-pixel step is converted to layout units at the current zoom.
    /// Seats are not written.
    /// Returns that layout step, or 0 and 0 while the timer waits.
    fn coast_step(&mut self, ui: &egui::Ui) -> (i32, i32) {
        let Some(pos) = ui.input(|input| input.pointer.latest_pos()) else {
            self.stop_coast();
            return (0, 0);
        };
        let clip = ui.clip_rect();
        let mut sx = 0;
        let mut sy = 0;
        if clip.width() > 0.0 {
            if pos.x < clip.min.x {
                sx = -1;
            } else if pos.x >= clip.max.x {
                sx = 1;
            }
        }
        if clip.height() > 0.0 {
            if pos.y < clip.min.y {
                sy = -1;
            } else if pos.y >= clip.max.y {
                sy = 1;
            }
        }
        if sx == 0 && sy == 0 {
            self.stop_coast();
            return (0, 0);
        }
        self.coast_dx = sx;
        self.coast_dy = sy;
        self.coast_left = 1;
        self.coast_id = self.drag_id.clone();
        ui.ctx().request_repaint_after(std::time::Duration::from_millis(32));
        let now = ui.input(|input| input.time);
        if self.coast_at == 0.0 {
            self.coast_at = now;
            return (0, 0);
        }
        if now - self.coast_at < COAST_GAP {
            return (0, 0);
        }
        self.coast_at = now;
        (
            drag_units(COAST_PX * sx as f32, self.zoom),
            drag_units(COAST_PX * sy as f32, self.zoom),
        )
    }

    /// The pointer, as a layout place on this canvas. The origin and the pan leave the seat.
    /// `pos` is measured from `rect`. The geometry scale, and at least 0.01, divides that offset. The origin, the pan, and the shift are then subtracted. Both axes are rounded.
    /// The picture is not changed.
    /// Returns that layout x and y.
    fn canvas_at(&self, rect: egui::Rect, pos: egui::Pos2) -> (i32, i32) {
        let scale = geom_of(self.zoom).max(0.01);
        let x = (pos.x - rect.min.x) / scale - ORIGIN_X - self.pan_x as f32 - self.shift_x as f32;
        let y = (pos.y - rect.min.y) / scale - ORIGIN_Y - self.pan_y as f32 - self.shift_y as f32;
        (x.round() as i32, y.round() as i32)
    }

    /// The id a press lands on.
    /// `rect`, `pos`, `model`, and `seats` are asked for a node tip first. A node that is found is returned.
    /// Otherwise the same pointer is asked for the nearest painted edge, using `picked` for referent mates.
    /// The picture, `model`, and `seats` are not changed.
    /// Returns that id, or none when neither a node nor an edge is under the pointer.
    fn hit(
        &self,
        rect: egui::Rect,
        pos: egui::Pos2,
        model: &GraphModel,
        seats: &[Seat],
        picked: &[String],
    ) -> Option<String> {
        if let Some(id) = self.node_tip(rect, pos, model, seats) {
            return Some(id);
        }
        self.edge_hit(rect, pos, model, seats, picked)
    }

    /// The intent or the meat word under the pointer. A painted edge is not this tip.
    /// `pos` is converted from `rect` into layout units with the geometry scale, the origin, the pan, and the shift.
    /// When the posted hit list is the read for this thread, that list is searched for an intent and then a meat word.
    /// Otherwise each shown intent is tested. The glyph reach is half the diameter plus 5. The painted name is tested as well. The smallest glyph area wins.
    /// When no intent contains the point, each meat word is tested. The stone box is the painted width and height around its seat, and the letters have their own box. The first hit is kept.
    /// The picture, `model`, and `seats` are not changed.
    /// Returns that id, or none.
    fn node_tip(&self, rect: egui::Rect, pos: egui::Pos2, model: &GraphModel, seats: &[Seat]) -> Option<String> {
        let scale = geom_of(self.zoom);
        let x = (pos.x - rect.min.x) / scale - ORIGIN_X - self.pan_x as f32 - self.shift_x as f32;
        let y = (pos.y - rect.min.y) / scale - ORIGIN_Y - self.pan_y as f32 - self.shift_y as f32;
        // @aa-sdd L40 aetheris-plan-f-437.001.md FINESSE:f-437
        // The posted list names the glyph. This thread does not walk the model.
        if self.posted_reads() {
            return self.posted_node(x, y, false);
        }
        let mut found: Option<(String, i32)> = None;
        for node in model.intent_ids() {
            let Some((sx, sy)) = self.draw_at(model, seats, &node) else {
                continue;
            };
            let d = self.glyph_span(model, &node);
            // The shadow sits four layout units outside the ring, toward the lower right.
            let reach = d as f32 / 2.0 + 5.0;
            let on_glyph = (x - sx).abs() <= reach && (y - sy).abs() <= reach;
            let on_name = Self::intent_name_hits(sx, sy, &node, x, y, letter_units(self.type_points));
            if on_glyph || on_name {
                let area = d * d;
                if found.as_ref().is_none_or(|(_, prior)| area < *prior) {
                    found = Some((node, area));
                }
            }
        }
        if let Some((id, _)) = found {
            return Some(id);
        }
        for node in model.intent_ids() {
            let Some(intent) = model.intent(&node) else {
                continue;
            };
            for word in &intent.words {
                let Some((wx, wy)) = self.draw_at(model, seats, &word.word) else {
                    continue;
                };
                let (wide, high, _) = stone_of(model, &word.word, self.zoom, self.close_for.is_some(), self.page);
                let on_stone = meat_covers(wx, wy, wide, high, x, y);
                let on_letters = Self::meat_letter_hits(wx, wy, &word.word, x, y, wide, letter_units(self.type_points));
                if on_stone || on_letters {
                    return Some(word.word.clone());
                }
            }
        }
        None
    }

    /// A hover names the node. Empty ground shows the canvas hint, then the hint leaves.
    /// `ui` supplies the hover point. A missing point sets the ground tip back to idle and returns. The point is moved through the layer transform when this layer has one.
    /// A point outside `rect`, or a point on a node, sets the ground tip back to idle. A point outside `rect` then returns. This function does not read the drag. A drag leaves the tip down because the canvas does not call this while the button is held.
    /// Inside `rect`, a point with no node shows the empty-ground hint and returns.
    /// A point on a node paints the hover label at the pointer. An intent adds the row turns:. Each row stays on one line. The words do not wrap.
    /// `model` and `seats` are not changed. There is no returned value.
    fn tip_node(&mut self, ui: &mut egui::Ui, rect: egui::Rect, model: &GraphModel, seats: &[Seat]) {
        let Some(mut pos) = ui.input(|input| input.pointer.hover_pos()) else {
            self.ground_tip = GroundTip::Idle;
            return;
        };
        if let Some(from_global) = ui.ctx().layer_transform_from_global(ui.layer_id()) {
            pos = from_global * pos;
        }
        if !rect.contains(pos) || self.node_tip(rect, pos, model, seats).is_some() {
            self.ground_tip = GroundTip::Idle;
        }
        if !rect.contains(pos) {
            return;
        }
        let name = self.hover_label(rect, pos, model, seats);
        if self.node_tip(rect, pos, model, seats).is_none() {
            self.ground_hint(ui, pos);
            return;
        }
        self.paint_tip(ui, pos, ui.scope_id().with("node-tip"), &name);
    }

    /// Empty ground waits the same hover delay as a control, shows the hint, then closes.
    /// The hint stays down until the pointer leaves the empty ground.
    /// `ui` supplies the tooltip delay, the clock, and the time since the last move, scroll, and click. A delay that is not finite, or a delay of 30 seconds or more, sets the tip back to idle and returns.
    /// The quiet time is the smallest of those three gaps.
    /// A spent tip stays spent and paints nothing.
    /// An open tip that has been up for the hold time becomes spent. A younger open tip asks for a repaint at the remaining hold and paints the canvas hint at `pos`.
    /// An idle tip that is not yet quiet asks for a repaint at the remaining delay. A quiet idle tip opens at the current time, asks for a repaint after the hold, and paints the hint.
    /// The model and the seats stay. There is no returned value.
    /// @aa-sdd L40 aetheris-plan-f-421.001.md FINESSE:f-421
    fn ground_hint(&mut self, ui: &mut egui::Ui, pos: egui::Pos2) {
        let delay = ui.style().interaction.tooltip_delay;
        if !(delay.is_finite() && delay < 30.0) {
            self.ground_tip = GroundTip::Idle;
            return;
        }
        let now = ui.input(|input| input.time);
        let still = ui.input(|input| input.pointer.time_since_last_movement()) as f64;
        let since_scroll = ui.input(|input| input.time_since_last_scroll()) as f64;
        let since_click = ui.input(|input| input.pointer.time_since_last_click()) as f64;
        let quiet = still.min(since_scroll).min(since_click);
        let delay = delay as f64;
        match self.ground_tip {
            GroundTip::Spent => {}
            GroundTip::Open { at } => {
                let held = now - at;
                if held >= GROUND_TIP_HOLD {
                    self.ground_tip = GroundTip::Spent;
                } else {
                    ui.ctx().request_repaint_after_secs((GROUND_TIP_HOLD - held) as f32);
                    self.paint_tip(ui, pos, ui.scope_id().with("ground-tip"), GROUND_TIP);
                }
            }
            GroundTip::Idle => {
                if quiet < delay {
                    ui.ctx().request_repaint_after_secs((delay - quiet) as f32);
                } else {
                    self.ground_tip = GroundTip::Open { at: now };
                    ui.ctx().request_repaint_after_secs(GROUND_TIP_HOLD as f32);
                    self.paint_tip(ui, pos, ui.scope_id().with("ground-tip"), GROUND_TIP);
                }
            }
        }
    }

    /// One graph tip at the pointer. The words do not wrap.
    /// `ui` opens an always-open tooltip on its layer, anchored at `pos`, with a gap of 12. `id` names that tooltip. The row spacing is 2. Each line of `text` is painted as one extend row.
    /// The picture is not changed. There is no returned value.
    fn paint_tip(&self, ui: &egui::Ui, pos: egui::Pos2, id: egui::Id, text: &str) {
        egui::Tooltip::always_open(ui.ctx().clone(), ui.layer_id(), id, pos)
            .at_pointer()
            .gap(12.0)
            .show(|tip| {
                tip.spacing_mut().item_spacing.y = 2.0;
                for row in text.split('\n') {
                    line_tip(tip, row);
                }
            });
    }

    /// The words under the pointer.
    /// The node at `rect` and `pos` is read from `model` and `seats`.
    /// An intent names itself, then the row turns:. The turn list is appended when it is not empty.
    /// A meat word names itself. Empty ground names the canvas move.
    /// The picture, `model`, and `seats` are not changed.
    /// Returns that text.
    fn hover_label(&self, rect: egui::Rect, pos: egui::Pos2, model: &GraphModel, seats: &[Seat]) -> String {
        match self.node_tip(rect, pos, model, seats) {
            Some(name) if model.has_intent(&name) => {
                let list = turn_words(model, &name, &self.turns);
                if list.is_empty() {
                    format!("{name}\nturns:")
                } else {
                    format!("{name}\nturns: {list}")
                }
            }
            Some(name) => name,
            None => GROUND_TIP.to_string(),
        }
    }

    /// The node a painted edge selects. The nearer end takes that press.
    /// When the posted edge list is the read for this thread, that list is searched and the model is not walked.
    /// Otherwise held edges whose from id is not an intent are measured, then each relation target, then each meat word's tether and word edges, then the referent mates of a node in `picked`.
    /// A segment farther than 2 screen pixels is skipped. The closest segment keeps the end nearer to `pos`.
    /// A pixel with no graph mark stays empty. This function does not pan. The picture, `model`, and `seats` are not changed.
    /// Returns that end's id, or none.
    fn edge_hit(
        &self,
        rect: egui::Rect,
        pos: egui::Pos2,
        model: &GraphModel,
        seats: &[Seat],
        picked: &[String],
    ) -> Option<String> {
        // @aa-sdd L40 aetheris-plan-f-437.001.md FINESSE:f-437
        // The posted edges name the press. This thread does not walk the model.
        if self.posted_reads() {
            return self.posted_edge(rect, pos);
        }
        let mut best: Option<(String, f32)> = None;
        let mut consider = |from_id: &str, to_id: &str, from: (f32, f32), to: (f32, f32)| {
            let start = self.map(rect, from.0, from.1);
            let end = self.map(rect, to.0, to.1);
            let Some(dist) = segment_near(pos, start, end, 2.0) else {
                return;
            };
            let id = if pos.distance(start) <= pos.distance(end) {
                from_id
            } else {
                to_id
            };
            if best.as_ref().is_none_or(|(_, prior)| dist < *prior) {
                best = Some((id.to_string(), dist));
            }
        };
        for (from_name, _relation, to_name) in model.held_edges() {
            if model.has_intent(&from_name) {
                continue;
            }
            let Some(from) = self.draw_at(model, seats, &from_name) else {
                continue;
            };
            let Some(to) = self.draw_at(model, seats, &to_name) else {
                continue;
            };
            consider(&from_name, &to_name, from, to);
        }
        for node in model.intent_ids() {
            let Some(from) = self.draw_at(model, seats, &node) else {
                continue;
            };
            for relation in crate::graph::model::RELATIONS {
                for target in model.targets(&node, relation) {
                    let Some(to) = self.draw_at(model, seats, &target) else {
                        continue;
                    };
                    consider(&node, &target, from, to);
                }
            }
            if let Some(intent) = model.intent(&node) {
                for word in &intent.words {
                    let mut ends = Vec::new();
                    if let Some(tether) = model.tether(&word.word) {
                        ends.push(tether.to_string());
                    }
                    for end in model.word_edges(&word.word) {
                        if !ends.iter().any(|kept| kept == &end) {
                            ends.push(end);
                        }
                    }
                    let Some(from_word) = self.draw_at(model, seats, &word.word) else {
                        continue;
                    };
                    for end in ends {
                        let Some(to) = self.draw_at(model, seats, &end) else {
                            continue;
                        };
                        consider(&word.word, &end, from_word, to);
                    }
                }
            }
            if picked.iter().any(|id| id == &node) {
                for mate in model.referent_mates(&node) {
                    let Some(to) = self.draw_at(model, seats, &mate) else {
                        continue;
                    };
                    consider(&node, &mate, from, to);
                }
            }
        }
        best.map(|(id, _)| id)
    }

    /// Whether a layout point lands on the painted intent name.
    /// The letters sit eight right and eight up from the seat, and the face sits above that baseline. `units` is the letter face. The hit face widens it by the geometry ratio so one em matches the painted height.
    /// `id` contributes its character count, and at least 1. The left is `sx` plus 8. The top is `sy` minus 8 minus the hit face. The width is the hit face times the count. The height is the hit face plus 8, down to the seat.
    /// `x` must sit in that width and `y` in that height. The right and bottom edges are outside the box.
    /// Nothing is stored. A press there belongs to the intent.
    /// Returns true when the point is inside.
    fn intent_name_hits(sx: f32, sy: f32, id: &str, x: f32, y: f32, units: f32) -> bool {
        let size = face_layout(units.max(1.0));
        let letters = id.chars().count().max(1) as f32;
        let left = sx + 8.0;
        let top = sy - 8.0 - size;
        let wide = size * letters;
        let high = size + 8.0;
        x >= left && x < left + wide && y >= top && y < top + high
    }

    /// Whether a layout point lands on the meat letters.
    /// The baseline is half of `wide` plus four units to the right of the stone, and four down. `units` is the letter face. The hit face widens it by the geometry ratio. The box covers the glyphs above that baseline and eight units below it.
    /// `word` contributes its character count, and at least 1. The left is `wx` plus half of `wide` plus 4. The top is the baseline minus the hit face. The width is the hit face times the count. The height is the hit face plus 8.
    /// `x` must sit in that width and `y` in that height. The right and bottom edges are outside the box.
    /// Nothing is stored.
    /// Returns true when the point is inside.
    fn meat_letter_hits(wx: f32, wy: f32, word: &str, x: f32, y: f32, wide: i32, units: f32) -> bool {
        let size = face_layout(units.max(1.0));
        let letters = word.chars().count().max(1) as f32;
        let left = wx + (wide / 2) as f32 + 4.0;
        let top = wy + 4.0 - size;
        let span = size * letters;
        let high = size + 8.0;
        x >= left && x < left + span && y >= top && y < top + high
    }

    /// The host allow-list for this frame. REICHENBACH reads it. WHOLE clears the lens.
    /// `reichenbach` is stored on the picture. `allowed` replaces the id list.
    /// The model, the seats, and the zoom stay. There is no returned value.
    pub(crate) fn seat_filter(&mut self, reichenbach: bool, allowed: Vec<String>) {
        self.reichenbach = reichenbach;
        self.allowed = allowed;
    }

    /// The strip page the meat stone reads.
    /// `page` is stored. Zoom, seats, and the close ring stay.
    /// There is no returned value.
    pub(crate) fn seat_page(&mut self, page: i32) {
        self.page = page;
    }

    /// The seated type size the field lane measures.
    /// `points` is stored. The desk already floors a size below 8. Zoom and the seats stay.
    /// There is no returned value.
    // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
    pub(crate) fn seat_type(&mut self, points: i32) {
        self.type_points = points;
    }

    // @aa-sdd L40 aetheris-plan-f-427.001.md FINESSE:f-427
    /// An orange oval three layout units outside a node the sink will not carry.
    /// When the Reichenbach lens is off, nothing is painted and the function returns.
    /// Each intent id in `model` is stroked, then each of that intent's meat words.
    /// A selected node draws the electric blue stroke on that same oval. The stroke stays one screen pixel. The model stays.
    /// `painter` receives the strokes. `rect` and `seats` place them. `picked` names the selected ids.
    /// The picture is not changed. There is no returned value.
    fn paint_lost(
        &self,
        painter: &egui::Painter,
        rect: egui::Rect,
        model: &GraphModel,
        seats: &[Seat],
        picked: &[String],
    ) {
        if !self.reichenbach {
            return;
        }
        let lens = self.field_lens();
        let scale = geom_of(lens.zoom);
        for node in model.intent_ids() {
            self.stroke_lost(painter, &lens, rect, model, seats, picked, &node, scale);
            if let Some(intent) = model.intent(&node) {
                for word in &intent.words {
                    self.stroke_lost(painter, &lens, rect, model, seats, picked, &word.word, scale);
                }
            }
        }
    }

    /// The lost ring for one id.
    /// When `id` is in the allow-list, nothing is painted.
    /// When `lens` has no draw place for `id` in `model` and `seats`, nothing is painted.
    /// An intent uses the lens diameter. Any other id uses the painted meat span. `scale` turns that into pixels.
    /// The center comes from `lens` and `rect`. Excluded and disabled nodes stay fully opaque. A quiet node uses alpha 0.28. Any other node stays fully opaque.
    /// An orange circle is stroked at half the pixel diameter plus 3 times `scale`, one pixel wide.
    /// When `picked` contains `id`, the same oval is stroked again in the selection color, two pixels wide.
    /// The model and the allow-list stay. There is no returned value.
    fn stroke_lost(
        &self,
        painter: &egui::Painter,
        lens: &FieldLens,
        rect: egui::Rect,
        model: &GraphModel,
        seats: &[Seat],
        picked: &[String],
        id: &str,
        scale: f32,
    ) {
        if self.allowed.iter().any(|kept| kept == id) {
            return;
        }
        let Some((sx, sy)) = lens.draw_at(model, seats, id) else {
            return;
        };
        let center = lens.map(rect, sx, sy);
        let alpha = if model.excluded(id) || model.disabled(id) {
            1.0
        } else if model.quiet(id) {
            0.28
        } else {
            1.0
        };
        let (rx, ry) = if model.has_intent(id) {
            let radius = lens.glyph_span(model, id) as f32 * scale / 2.0 + 3.0 * scale;
            (radius, radius)
        } else {
            let (wide, high, _) = stone_of(model, id, lens.zoom, self.close_for.is_some(), self.page);
            (
                wide as f32 * scale / 2.0 + 3.0 * scale,
                high as f32 * scale / 2.0 + 3.0 * scale,
            )
        };
        let ring = egui::epaint::EllipseShape::stroke(
            center,
            egui::vec2(rx, ry),
            egui::Stroke::new(1.0, with_alpha(rgb(FRAME), alpha)),
        );
        painter.add(ring);
        if picked.iter().any(|held| held == id) {
            painter.add(egui::epaint::EllipseShape::stroke(
                center,
                egui::vec2(rx, ry),
                // The ring stays two screen pixels. The circle is already smooth.
                // @aa-sdd L40 aetheris-plan-f-450.001.md FINESSE:f-450
                // @aa-sdd L40 aetheris-plan-f-453.001.md FINESSE:f-453
                egui::Stroke::new(2.0, with_alpha(rgb(SELECT), alpha)),
            ));
        }
    }

    /// The stamp of one painted field. A later show with the same stamp paints the keep.
    /// The close ring is copied. `model`, `seats`, `picked`, `rect`, and `clip` are mixed with the dragged coordinates left out.
    /// The picture is not changed.
    /// Returns that hash.
    fn field_stamp(
        &self,
        model: &GraphModel,
        seats: &[Seat],
        picked: &[String],
        rect: egui::Rect,
        clip: egui::Rect,
    ) -> u64 {
        let close = self.close_snaps();
        self.field_stamp_at(model, seats, &close, picked, rect, clip, true)
    }

    /// The field stamp. `omit` leaves out the coordinates of the dragged group.
    /// The hash starts at the reach stamp, then mixes the edit stamp of `model`.
    /// Each seat in `seats` mixes its id. Its x and y are mixed unless `omit` is set and that id is in the dragged group.
    /// Zoom, pan, shift, and the close focus are mixed. Each row in `close` mixes its id, its x and y unless omitted the same way, and its held flag.
    /// Each id in `picked` is mixed. The width and height of `rect` are mixed, then the width and height of `clip`. The screen origin is the scroll. The width and the height stay in the stamp.
    /// The picture, `model`, and `seats` are not changed.
    /// Returns that hash.
    fn field_stamp_at(
        &self,
        model: &GraphModel,
        seats: &[Seat],
        close: &[CloseSnap],
        picked: &[String],
        rect: egui::Rect,
        clip: egui::Rect,
        omit: bool,
    ) -> u64 {
        // @aa-sdd L40 aetheris-plan-f-395.001.md FINESSE:f-395
        // @aa-sdd L40 aetheris-plan-f-413.001.md FINESSE:f-413
        // One pass reads the node. The quiet show does not walk mates per intent.
        // @aa-sdd L40 aetheris-plan-f-425.001.md FINESSE:f-425
        // The model portion is the generation. A quiet frame does not walk the nodes.
        // @aa-sdd L40 aetheris-plan-f-430.001.md FINESSE:f-430
        // A node drag leaves the moving coordinates out of the stamp.
        let mut hash = self.reach_stamp;
        hash = mix(hash, model.edited());
        for seat in seats {
            hash = mix_str(hash, &seat.id);
            if !(omit && self.drags(model, &seat.id)) {
                hash = mix_i(hash, seat.x);
                hash = mix_i(hash, seat.y);
            }
        }
        hash = mix_i(hash, self.zoom);
        hash = mix_i(hash, self.type_points);
        hash = mix_i(hash, self.pan_x);
        hash = mix_i(hash, self.pan_y);
        hash = mix_i(hash, self.shift_x);
        hash = mix_i(hash, self.shift_y);
        hash = mix_str(hash, self.close_for.as_deref().unwrap_or(""));
        for node in close {
            hash = mix_str(hash, &node.id);
            if !(omit && self.drags(model, &node.id)) {
                hash = mix_i(hash, node.x);
                hash = mix_i(hash, node.y);
            }
            hash = mix(hash, if node.held { 1 } else { 0 });
        }
        for id in picked {
            hash = mix_str(hash, id);
        }
        // The screen origin is the scroll. The width and the height stay in the stamp.
        hash = mix_span(hash, rect);
        mix_span(hash, clip)
    }

    /// A copy of the close ring for a stamp or a plate.
    /// Each close row is copied as an id, an x, a y, and a held flag.
    /// The picture is not changed.
    /// Returns that list, empty when the ring is empty.
    fn close_snaps(&self) -> Vec<CloseSnap> {
        self.close
            .iter()
            .map(|node| CloseSnap {
                id: node.id.clone(),
                x: node.x,
                y: node.y,
                held: node.held,
            })
            .collect()
    }

    /// Whether `id` moves with the current drag. The dragged id, and its meat words when that id is an intent, count.
    /// A picture with no drag id returns false.
    /// `id` equal to the drag id returns true.
    /// Otherwise `model` is asked whether the drag id is an intent whose meat words include `id`.
    /// The picture and `model` are not changed.
    /// Returns true when `id` is in that dragged group.
    fn drags(&self, model: &GraphModel, id: &str) -> bool {
        let Some(drag) = &self.drag_id else {
            return false;
        };
        if drag == id {
            return true;
        }
        model
            .intent(drag)
            .is_some_and(|node| node.words.iter().any(|word| word.word == id))
    }

    /// Whether the plate and the live field differ only by the dragged coordinates.
    /// A picture with no drag id returns false. A picture with no plate returns false. A plate with no seats and no close rows returns false.
    /// The full stamp of the plate's seats and close rows, including the dragged coordinates, is compared with the plate stamp. The same inputs with those coordinates omitted are compared as well.
    /// The live seats and the live close ring are stamped with the dragged coordinates omitted. That stamp must match the omitted plate stamp.
    /// The picture, `model`, and `seats` are not changed. `picked`, `rect`, and `clip` are only mixed into the stamps.
    /// Returns true when the plate stamp is the full stamp or the omitted stamp, and the omitted stamp matches the live field.
    fn drag_plate(
        &self,
        model: &GraphModel,
        seats: &[Seat],
        picked: &[String],
        rect: egui::Rect,
        clip: egui::Rect,
    ) -> bool {
        if self.drag_id.is_none() {
            return false;
        }
        let Some(plate) = &self.field_plate else {
            return false;
        };
        if plate.seats.is_empty() && plate.close.is_empty() {
            return false;
        }
        let live_close = self.close_snaps();
        let full = self.field_stamp_at(model, &plate.seats, &plate.close, picked, rect, clip, false);
        let held = self.field_stamp_at(model, &plate.seats, &plate.close, picked, rect, clip, true);
        let live = self.field_stamp_at(model, seats, &live_close, picked, rect, clip, true);
        (plate.stamp == full || plate.stamp == held) && held == live
    }

    /// The place `id` has right now.
    /// A close row with `id` wins, and its x and y are returned.
    /// Otherwise the first seat in `seats` with that id is returned.
    /// The picture and `seats` are not changed.
    /// Returns that place, or none when neither list has `id`.
    fn live_place(&self, id: &str, seats: &[Seat]) -> Option<(i32, i32)> {
        if let Some(node) = self.close.iter().find(|node| node.id == id) {
            return Some((node.x, node.y));
        }
        seats.iter().find(|seat| seat.id == id).map(|seat| (seat.x, seat.y))
    }

    /// Screen pixels from the gathered seat to the live seat. An unknown id stays put.
    /// An empty `id` returns a zero vector. A picture with no plate returns a zero vector.
    /// The gathered place is read from the plate. The live place is read from the close ring or from `seats`. A missing place returns a zero vector.
    /// The difference is multiplied by the geometry scale of the current zoom.
    /// The picture and `seats` are not changed.
    /// Returns that screen delta.
    fn seat_delta(&self, id: &str, seats: &[Seat]) -> egui::Vec2 {
        if id.is_empty() {
            return egui::Vec2::ZERO;
        }
        let Some(plate) = &self.field_plate else {
            return egui::Vec2::ZERO;
        };
        let Some(gathered) = held_place(id, &plate.seats, &plate.close) else {
            return egui::Vec2::ZERO;
        };
        let Some(live) = self.live_place(id, seats) else {
            return egui::Vec2::ZERO;
        };
        let scale = geom_of(self.zoom);
        egui::vec2((live.0 - gathered.0) as f32 * scale, (live.1 - gathered.1) as f32 * scale)
    }

    /// Whether the dragged group is still inside the gathered clip plus one viewport.
    /// A picture with no plate returns true. A picture with no drag id returns true.
    /// The plate clip is expanded by its own width and height. The drag id is tested, and so is each meat word when `model` has that intent.
    /// A live place is mapped through the plate rectangle into a 4-pixel mark. A mark that misses the margin returns false. An id with no live place is skipped.
    /// The picture, `model`, and `seats` are not changed.
    /// Returns true when every placed mark still meets the margin.
    fn moving_inside(&self, model: &GraphModel, seats: &[Seat]) -> bool {
        let Some(plate) = &self.field_plate else {
            return true;
        };
        let Some(id) = &self.drag_id else {
            return true;
        };
        let margin = expand_clip(plate.clip);
        let mut ids = vec![id.clone()];
        if let Some(node) = model.intent(id) {
            for word in &node.words {
                ids.push(word.word.clone());
            }
        }
        for id in ids {
            let Some((x, y)) = self.live_place(&id, seats) else {
                continue;
            };
            let at = self.map(plate.rect, x as f32, y as f32);
            let mark = egui::Rect::from_center_size(at, egui::vec2(4.0, 4.0));
            if !margin.intersects(mark) {
                return false;
            }
        }
        true
    }

    /// The UI thread replays until this is set. A test leaves it off and walks here.
    /// `on` is stored as the field-deferral flag. The plate, the ask, and the seats stay. Nothing is walked.
    /// There is no returned value.
    pub(crate) fn arm_field(&mut self, on: bool) {
        self.defer_field = on;
    }

    /// The outstanding field ask, removed from the picture.
    /// The stored ask is taken, so the picture no longer holds it. The plate and the seats stay.
    /// Returns that ask, or none when no ask was waiting.
    pub(crate) fn take_field_ask(&mut self) -> Option<FieldAsk> {
        self.field_ask.take()
    }

    // @aa-sdd L40 aetheris-plan-f-437.001.md FINESSE:f-437
    /// The picture lane posted this list. The UI thread reads it and does not walk the model.
    /// `hits` replaces the glyph list. `edges` replaces the edge list. The hit post is marked ready, including when both lists are empty.
    /// Seats and the model stay. There is no returned value.
    pub(crate) fn store_hits(&mut self, hits: Vec<HitMark>, edges: Vec<HitEdge>) {
        self.hits = hits;
        self.hit_edges = edges;
        self.hit_ready = true;
    }

    /// Whether this thread should read the posted hit list instead of walking the model.
    /// The picture is read for field deferral and a landed hit post, and the call must be on the UI thread.
    /// The picture is not changed.
    /// Returns true only when all three are set.
    fn posted_reads(&self) -> bool {
        self.defer_field && self.hit_ready && crate::lane::on_ui()
    }

    /// The posted glyph under one layout point.
    /// Intent marks are tested first. A meat mark is skipped in that pass. The glyph contains the point when `x` and `y` are within the mark's reach of its seat, and the painted name is tested as well. The smallest reach area wins.
    /// When an intent wins, that id is returned.
    /// When `intents_only` is set, meat marks are not tested and the result is none.
    /// Otherwise the first meat mark whose painted box contains the point, or whose letters contain the point, is returned.
    /// The picture is not changed.
    /// Returns that id, or none.
    fn posted_node(&self, x: f32, y: f32, intents_only: bool) -> Option<String> {
        let mut found: Option<(String, i32)> = None;
        for mark in &self.hits {
            if mark.meat {
                continue;
            }
            let on_glyph = (x - mark.x).abs() <= mark.reach && (y - mark.y).abs() <= mark.reach;
            let on_name = Self::intent_name_hits(mark.x, mark.y, &mark.id, x, y, letter_units(self.type_points));
            if on_glyph || on_name {
                let area = (mark.reach as i32).saturating_mul(mark.reach as i32);
                if found.as_ref().is_none_or(|(_, prior)| area < *prior) {
                    found = Some((mark.id.clone(), area));
                }
            }
        }
        if let Some((id, _)) = found {
            return Some(id);
        }
        if intents_only {
            return None;
        }
        for mark in &self.hits {
            if !mark.meat {
                continue;
            }
            let on_stone = meat_covers(mark.x, mark.y, mark.wide, mark.high, x, y);
            let on_letters = Self::meat_letter_hits(mark.x, mark.y, &mark.id, x, y, mark.wide, letter_units(self.type_points));
            if on_stone || on_letters {
                return Some(mark.id.clone());
            }
        }
        None
    }

    /// The posted edge under the pointer. The nearer end is the id.
    /// Each posted edge is mapped through `rect` into screen points. A segment farther than 2 pixels from `pos` is skipped.
    /// The closest segment keeps the end nearer to `pos`.
    /// The picture is not changed.
    /// Returns that end's id, or none.
    fn posted_edge(&self, rect: egui::Rect, pos: egui::Pos2) -> Option<String> {
        let mut best: Option<(String, f32)> = None;
        for edge in &self.hit_edges {
            let start = self.map(rect, edge.ax, edge.ay);
            let end = self.map(rect, edge.bx, edge.by);
            let Some(dist) = segment_near(pos, start, end, 2.0) else {
                continue;
            };
            let id = if pos.distance(start) <= pos.distance(end) {
                edge.from.clone()
            } else {
                edge.to.clone()
            };
            if best.as_ref().is_none_or(|(_, prior)| dist < *prior) {
                best = Some((id, dist));
            }
        }
        best.map(|(id, _)| id)
    }

    /// The lane's plate for one stamp.
    /// `draws` is split. A view mark replaces the asked rectangle and clip and marks the plate as gathered. A held mark stores the seats and the close rows. Every other mark is kept in order. The asked rectangle and clip stay when `draws` has no view mark.
    /// When a view ask is open and the new rectangle starts on the asked origin, within a hundredth of a pixel, the view ask is closed.
    /// The plate then stores `stamp`, that rectangle, that clip, the paint marks, the gathered flag, and the held seats.
    /// The model and the outstanding ask stay. There is no returned value.
    pub(crate) fn store_field(&mut self, stamp: u64, draws: Vec<FieldDraw>) {
        let (rect, clip, draws, gathered, seats, close) = split_view(draws, self.asked_rect, self.asked_clip);
        if self.view_open && (rect.min - self.asked_rect.min).length_sq() < 0.01 {
            self.view_open = false;
        }
        self.field_plate = Some(FieldPlate {
            stamp,
            rect,
            clip,
            draws,
            gathered,
            seats,
            close,
        });
    }

    /// The field lane still owes this stamp. A view move does not spin the shell.
    /// Field deferral must be on, a content ask must be open, and the asked stamp must not be 0.
    /// The keep stamp must differ from that ask, and the plate stamp must differ from it as well.
    /// The picture is not changed. A view ask leaves the content flag clear, so a view move does not make this true.
    /// Returns true when the content stamp is still owed.
    pub(crate) fn field_waiting(&self) -> bool {
        self.defer_field
            && self.content_ask
            && self.field_asked != 0
            && self.keep_stamp != self.field_asked
            && self.field_plate.as_ref().map(|plate| plate.stamp) != Some(self.field_asked)
    }

    /// The kept plate moves with the screen origin. A dragged seat moves its own marks.
    /// When the plate is missing, or its stamp is not `stamp` and `dragged` is false, nothing is painted and the keep stays.
    /// The origin shift is `rect` minus the plate rectangle. The plate's marks are emitted with that shift, clipped to `clip` only when the plate was gathered, and each seat id is moved by the live delta from `seats`.
    /// When no drag is in progress, the origin shift is zero, and the keep stamp was not already `stamp`, the paint-walk count advances by one.
    /// The keep stamp, the keep origin, and the shapes just painted are stored.
    /// The model is not changed. No ask is posted. There is no returned value.
    fn paint_plate(
        &mut self,
        painter: &egui::Painter,
        stamp: u64,
        rect: egui::Rect,
        clip: egui::Rect,
        seats: &[Seat],
        dragged: bool,
    ) {
        let Some((origin, gathered, draws)) = self.field_plate.as_ref().and_then(|plate| {
            if plate.stamp != stamp && !dragged {
                return None;
            }
            Some((rect.min - plate.rect.min, plate.gathered, plate.draws.clone()))
        }) else {
            return;
        };
        let fresh = self.drag_id.is_none() && origin == egui::Vec2::ZERO && self.keep_stamp != stamp;
        let before = paint_len(painter);
        emit_moved(painter, &draws, origin, clip, gathered, &|id| self.seat_delta(id, seats));
        if fresh {
            self.paint_walks = self.paint_walks.saturating_add(1);
        }
        self.keep_stamp = stamp;
        self.keep_at = rect.min;
        self.keep_shapes = Some(harvest_shapes(painter, before));
    }

    /// Whether `rect` still starts inside one viewport of the plate.
    /// A picture with no plate returns false.
    /// The absolute shift from the plate origin to `rect` is compared with the plate clip's width and height.
    /// The picture is not changed.
    /// Returns true when both axes are inside that clip size.
    fn within_plate_margin(&self, rect: egui::Rect) -> bool {
        let Some(plate) = &self.field_plate else {
            return false;
        };
        within_margin(plate.rect, plate.clip, rect)
    }

    /// Whether an open view ask already covers `rect`.
    /// The view ask must be open. The shift from the asked origin to `rect` must sit inside the asked clip's width and height.
    /// The picture is not changed.
    /// Returns true when both are set.
    fn view_ask_covers(&self, rect: egui::Rect) -> bool {
        self.view_open && within_margin(self.asked_rect, self.asked_clip, rect)
    }

    /// One ask for the picture lane.
    /// A field ask is stored with `stamp`, a copy of the lens, `rect`, `clip`, a copy of `seats`, and a copy of `picked`.
    /// The asked rectangle and clip are stored.
    /// When `content` is set, the asked stamp and the content flag are stored, and the view ask is closed.
    /// When `content` is clear, the view ask is opened. The content flag and the asked stamp are left as they were.
    /// The model is not changed, and nothing is painted. There is no returned value.
    fn post_field_ask(
        &mut self,
        stamp: u64,
        rect: egui::Rect,
        clip: egui::Rect,
        seats: &[Seat],
        picked: &[String],
        content: bool,
    ) {
        self.field_ask = Some(FieldAsk {
            stamp,
            lens: self.field_lens(),
            rect,
            clip,
            seats: seats.to_vec(),
            picked: picked.to_vec(),
        });
        self.asked_rect = rect;
        self.asked_clip = clip;
        if content {
            self.field_asked = stamp;
            self.content_ask = true;
            self.view_open = false;
        } else {
            self.view_open = true;
        }
    }

    /// The view the field lane walks, copied off the picture.
    /// Zoom, pan, shift, the reach map, the close focus, and the close rows are copied. The copy records whether this call is on the UI thread.
    /// The picture is not changed.
    /// Returns that lens.
    fn field_lens(&self) -> FieldLens {
        FieldLens {
            zoom: self.zoom,
            type_points: self.type_points,
            pan_x: self.pan_x,
            pan_y: self.pan_y,
            shift_x: self.shift_x,
            shift_y: self.shift_y,
            reach: self.reach.clone(),
            close_for: self.close_for.clone(),
            page: self.page,
            close: self.close.clone(),
            as_ui: crate::lane::on_ui(),
        }
    }

    /// One full walk of the node layer, emitted at once.
    /// The lens, `rect`, the painter clip, `model`, `seats`, and `picked` are gathered into marks. Those marks are painted with no origin shift and no portal filter.
    /// The picture, `model`, and `seats` are not changed. The keep is not stored here. There is no returned value.
    fn paint_nodes(&self, painter: &egui::Painter, rect: egui::Rect, model: &GraphModel, seats: &[Seat], picked: &[String]) {
        let draws = gather_field(&self.field_lens(), rect, painter.clip_rect(), model, seats, picked);
        emit_field(painter, &draws);
    }

    /// The intent ring and its name, in screen pixels. A miss on both leaves the glyph out of the walk. This function only measures the union.
    /// The center is `x` and `y` mapped through `rect`. The disk is `span` times the geometry scale, centered there.
    /// The name sits at `x` plus 8 and `y` minus 8. Its width is the character count of `label` times the intent letter times the letter scale, and at least 1. Its height is that letter size, and at least 1.
    /// Nothing is painted. The picture is not changed.
    /// Returns the disk union the name box.
    fn intent_mark(&self, rect: egui::Rect, x: f32, y: f32, span: f32, label: &str) -> egui::Rect {
        let geom = geom_of(self.zoom);
        let units = letter_units(self.type_points);
        let screen = units * scale_of(self.zoom);
        let center = self.map(rect, x, y);
        let px = span * geom;
        let disk = egui::Rect::from_center_size(center, egui::vec2(px, px));
        let name_at = self.map(rect, x + 8.0, y - 8.0 - face_layout(units));
        let letters = label.chars().count().max(1) as f32;
        let name = egui::Rect::from_min_size(name_at, egui::vec2((screen * letters).max(1.0), screen.max(1.0)));
        disk.union(name)
    }

    /// The meat stone and its letters, in screen pixels.
    /// The stone is the tethered span for this zoom, this focus, and this page, centered on `x` and `y` mapped through `rect`.
    /// The letters sit at `x` plus half that width plus 4, and `y` plus 4. Their width is the character count of `label` times the meat letter times the letter scale, and at least 1. Their height is that letter size, and at least 1.
    /// Nothing is painted. The picture is not changed.
    /// Returns the stone union the letter box.
    fn meat_mark(&self, rect: egui::Rect, x: f32, y: f32, label: &str) -> egui::Rect {
        let geom = geom_of(self.zoom);
        let units = letter_units(self.type_points);
        let screen = units * scale_of(self.zoom);
        let at = self.map(rect, x, y);
        let (wide, high) = meat_span(self.zoom, self.close_for.is_some(), self.page);
        let stone = egui::Rect::from_center_size(at, egui::vec2(wide as f32 * geom, high as f32 * geom));
        let text_at = self.map(rect, x + (wide / 2) as f32 + 4.0, y + 4.0 - face_layout(units));
        let letters = label.chars().count().max(1) as f32;
        let text = egui::Rect::from_min_size(text_at, egui::vec2((screen * letters).max(1.0), screen.max(1.0)));
        stone.union(text)
    }

    /// The segment box. A stroke that misses the portal stays out of the walk. This function only measures the box.
    /// `from` and `to` are mapped through `rect`. The rectangle of those two screen points is expanded by 4.
    /// Nothing is painted. The picture is not changed.
    /// Returns that box.
    fn segment_mark(&self, rect: egui::Rect, from: (f32, f32), to: (f32, f32)) -> egui::Rect {
        let start = self.map(rect, from.0, from.1);
        let end = self.map(rect, to.0, to.1);
        egui::Rect::from_two_pos(start, end).expand(4.0)
    }

    /// A layout place mapped into the canvas.
    /// The geometry scale multiplies the origin plus the pan plus the shift plus `x` and `y`. That vector is added to `rect`'s minimum.
    /// The picture is not changed.
    /// Returns that screen point.
    fn map(&self, rect: egui::Rect, x: f32, y: f32) -> egui::Pos2 {
        let scale = geom_of(self.zoom);
        rect.min
            + egui::vec2(
                (ORIGIN_X + self.pan_x as f32 + self.shift_x as f32 + x) * scale,
                (ORIGIN_Y + self.pan_y as f32 + self.shift_y as f32 + y) * scale,
            )
    }

}

/// Distance from a point to a segment, when that distance is inside `limit`.
/// The span from `start` to `end` is measured. A length squared below 1 returns none.
/// The closest point clamps the projection of `point` onto that span. The distance from `point` to that closest point is kept only when it is within `limit`.
/// The points are not changed.
/// Returns that distance, or none.
fn segment_near(point: egui::Pos2, start: egui::Pos2, end: egui::Pos2, limit: f32) -> Option<f32> {
    let span = end - start;
    let len2 = span.length_sq();
    if len2 < 1.0 {
        return None;
    }
    let t = ((point - start).dot(span) / len2).clamp(0.0, 1.0);
    let closest = start + span * t;
    let dist = closest.distance(point);
    if dist <= limit {
        Some(dist)
    } else {
        None
    }
}

/// The first layout seat for one id, as floats.
/// `seats` is searched for `id`. The first match keeps its x and y.
/// `seats` is not changed. A later row with the same id is left unread.
/// Returns that place, or none when `id` is missing.
fn seat_of(seats: &[Seat], id: &str) -> Option<(f32, f32)> {
    seats
        .iter()
        .find(|seat| seat.id == id)
        .map(|seat| (seat.x as f32, seat.y as f32))
}

/// The first layout seat for one id. A missing id is the origin.
/// `seats` is searched for `id`. The first match keeps its x and y. No match returns 0 and 0.
/// `seats` is not changed.
/// Returns that x and y.
fn layout_xy(seats: &[Seat], id: &str) -> (i32, i32) {
    seats
        .iter()
        .find(|seat| seat.id == id)
        .map(|seat| (seat.x, seat.y))
        .unwrap_or((0, 0))
}

/// One step of a stamp hash.
/// `hash` is multiplied by 31, wrapping, and `value` is added, wrapping.
/// Neither argument is stored beyond the result.
/// Returns the new hash.
fn mix(hash: u64, value: u64) -> u64 {
    hash.wrapping_mul(31).wrapping_add(value)
}

/// A string mixed into a stamp hash.
/// The length of `text` is mixed first. Each byte of `text` is then mixed in order.
/// `text` is not changed.
/// Returns the new hash.
fn mix_str(hash: u64, text: &str) -> u64 {
    let mut hash = mix(hash, text.len() as u64);
    for byte in text.bytes() {
        hash = mix(hash, byte as u64);
    }
    hash
}

/// An integer mixed into a stamp hash.
/// `value` is read as its unsigned 32-bit pattern and widened, then mixed into `hash`.
/// `value` is not stored.
/// Returns the new hash.
fn mix_i(hash: u64, value: i32) -> u64 {
    mix(hash, value as u32 as u64)
}

/// A float mixed into a stamp hash by its bits.
/// `value` is converted to its bit pattern and mixed into `hash`.
/// `value` is not stored.
/// Returns the new hash.
fn mix_f(hash: u64, value: f32) -> u64 {
    mix(hash, value.to_bits() as u64)
}

/// The width and height of a rectangle mixed into a stamp. The origin is not mixed.
/// The bit pattern of `rect`'s width is mixed into `hash`, then the bit pattern of its height.
/// `rect` is not changed.
/// Returns the new hash.
fn mix_span(mut hash: u64, rect: egui::Rect) -> u64 {
    hash = mix_f(hash, rect.width());
    mix_f(hash, rect.height())
}

/// Whether `rect` starts within one viewport of `origin`. A zero clip keeps a zero margin.
/// The absolute distance from `origin`'s minimum to `rect`'s minimum is compared with `clip`'s width and height.
/// None of the rectangles is changed.
/// Returns true when both axes are inside.
fn within_margin(origin: egui::Rect, clip: egui::Rect, rect: egui::Rect) -> bool {
    let dx = (rect.min.x - origin.min.x).abs();
    let dy = (rect.min.y - origin.min.y).abs();
    dx <= clip.width() && dy <= clip.height()
}

/// The clip plus one viewport on every side.
/// `clip` is expanded by its own width and its own height, so each edge moves out by one viewport.
/// `clip` is not changed.
/// Returns that larger rectangle.
fn expand_clip(clip: egui::Rect) -> egui::Rect {
    clip.expand2(egui::vec2(clip.width(), clip.height()))
}

/// A glyph or a stroke that meets the portal is in the walk.
/// `clip` is tested for an intersection with `mark`. Neither rectangle is changed.
/// Returns true when they meet.
fn portal_holds(clip: egui::Rect, mark: egui::Rect) -> bool {
    clip.intersects(mark)
}

/// How many shapes are already on the painter's layer.
/// `painter` is asked for its layer. A missing layer counts as 0. The entries are not removed.
/// Returns that count.
fn paint_len(painter: &egui::Painter) -> usize {
    painter.ctx().graphics(|layers| {
        layers
            .get(painter.layer_id())
            .map(|list| list.all_entries().len())
            .unwrap_or(0)
    })
}

/// The shapes painted since a count.
/// `painter`'s layer is read. Entries before `from` are skipped. Each later shape is cloned.
/// A missing layer returns an empty list. The layer is not cleared.
/// Returns those shapes.
fn harvest_shapes(painter: &egui::Painter, from: usize) -> Vec<egui::Shape> {
    painter.ctx().graphics(|layers| {
        layers
            .get(painter.layer_id())
            .map(|list| list.all_entries().skip(from).map(|clipped| clipped.shape.clone()).collect())
            .unwrap_or_default()
    })
}

/// The stroke color of one relation name.
/// `relation` is matched in order. `supports` returns `3D DC 97`. `refines` returns `7A A2 FF`. `contains` returns `F0 A2 02`. `pulls against` returns `FF 5A 7A`. `sits` returns `5C E1 E6`. `heads` returns `C9 8A FF`. `founded` returns `E6 D3 5C`. `parent` returns `FF 8C 42`. `partner` returns `E6 7A C8`.
/// Any other name, including an empty name, returns `6B 93 FF`.
/// `relation` is not changed, and nothing is painted.
/// Returns that red, green, and blue.
fn relation_ink(relation: &str) -> [u8; 3] {
    match relation {
        "supports" => [0x3D, 0xDC, 0x97],
        "refines" => [0x7A, 0xA2, 0xFF],
        "contains" => [0xF0, 0xA2, 0x02],
        "pulls against" => [0xFF, 0x5A, 0x7A],
        "sits" => [0x5C, 0xE1, 0xE6],
        "heads" => [0xC9, 0x8A, 0xFF],
        "founded" => [0xE6, 0xD3, 0x5C],
        "parent" => [0xFF, 0x8C, 0x42],
        "partner" => [0xE6, 0x7A, 0xC8],
        _ => [0x6B, 0x93, 0xFF],
    }
}

/// The palette size from `casserole.graph.palette-size`.
/// `text` is parsed as YAML. A document that does not parse returns 100.
/// The size is read from casserole, then graph, then palette-size, as an integer. A missing size reads 100.
/// A size below 1 reads 1. A size above 100 reads 100. The value in between is kept.
/// `text` is not changed, and no file is written.
/// Returns that span.
pub fn palette_span_of(text: &str) -> i32 {
    let Ok(value) = serde_yaml::from_str::<serde_yaml::Value>(text) else {
        return PALETTE_CAP;
    };
    let Some(size) = value
        .get("casserole")
        .and_then(|node| node.get("graph"))
        .and_then(|node| node.get("palette-size"))
        .and_then(serde_yaml::Value::as_i64)
    else {
        return PALETTE_CAP;
    };
    clamp_span(size)
}

/// The bundled palette size. The first read wins for this process.
/// It takes no parameters. The first call reads `application.yaml` beside the manifest, under the main resources directory.
/// A file that reads is parsed as a palette span. A file that does not read returns 100.
/// Later calls return the stored integer and do not read the file again.
/// Returns that span.
pub fn palette_span() -> i32 {
    static SPAN: std::sync::OnceLock<i32> = std::sync::OnceLock::new();
    *SPAN.get_or_init(|| {
        let path = std::path::Path::new(env!("CARGO_MANIFEST_DIR"))
            .join("../../../src/main/resources/application.yaml");
        match std::fs::read_to_string(path) {
            Ok(text) => palette_span_of(&text),
            Err(_) => PALETTE_CAP,
        }
    })
}

/// A palette size forced into 1 through 100.
/// `size` below 1 becomes 1. `size` above the palette cap becomes 100. Any other `size` is kept as a 32-bit integer.
/// The cap stays. `size` is not stored.
/// Returns that span.
fn clamp_span(size: i64) -> i32 {
    if size < 1 {
        1
    } else if size > i64::from(PALETTE_CAP) {
        PALETTE_CAP
    } else {
        size as i32
    }
}

/// One palette color. The first six slots are the ring colors. A later slot rotates by hue.
/// `span` is clamped into 1 through 100. `index` is wrapped into that size with a Euclidean remainder, so a negative index stays inside the palette.
/// An index in the first six slots returns that ring color. A later index returns the generated hue for that slot.
/// The ring table is not changed.
/// Returns the hex string, with a leading hash.
pub fn palette_hex(index: i32, span: i32) -> String {
    let size = clamp_span(i64::from(span));
    let at = index.rem_euclid(size);
    if at < RING.len() as i32 {
        return RING[at as usize].to_string();
    }
    hsv_hex(at)
}

/// One generated palette color from a slot index.
/// `at` times 137 is wrapped into 360 degrees. Saturation is 72 and value is 96.
/// Chroma, the matching secondary, and the sector offset are computed in integers. The sector picks which channel holds chroma and which holds the secondary.
/// Red, green, and blue are scaled into 0 through 255 and written as two hex digits.
/// `at` is not stored.
/// Returns the hex string, with a leading hash.
fn hsv_hex(at: i32) -> String {
    let hue = (at * 137).rem_euclid(360);
    let sat = 72;
    let val = 96;
    let c = val * sat / 100;
    let hp = hue * 100 / 60;
    let modulo = hp.rem_euclid(200);
    let dist = if modulo >= 100 { modulo - 100 } else { 100 - modulo };
    let x = c * dist / 100;
    let m = val - c;
    let sector = hue / 60;
    let (r1, g1, b1) = match sector {
        0 => (c, x, 0),
        1 => (x, c, 0),
        2 => (0, c, x),
        3 => (0, x, c),
        4 => (x, 0, c),
        _ => (c, 0, x),
    };
    let red = (r1 + m) * 255 / 100;
    let green = (g1 + m) * 255 / 100;
    let blue = (b1 + m) * 255 / 100;
    format!("#{red:02X}{green:02X}{blue:02X}")
}

/// Stores the next palette color on each non-mood intent that has none.
/// `model`, `last`, and `span` are passed on with an empty ink table, so every new color is generated.
/// A mood aim stays uncolored. A stored color stays that color.
/// `last` is the previous index, or -1 when none has been handed out.
/// Returns the last index after this pass.
pub fn seal_palette(model: &mut GraphModel, last: i32, span: i32) -> i32 {
    seal_palette_with(model, last, span, &[])
}

// @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
/// Stores the next palette color. A slot table supplies the color when it holds that index.
/// `span` is clamped into 1 through 100. The cursor starts at `last`.
/// Each intent id in `model` is visited in model order. A mood aim is skipped and stays uncolored. An intent that already stores a non-empty color is skipped, and that color stays.
/// The next index is the cursor plus 1, wrapped into the span. When `inks` holds a non-empty string at that slot, that string is stored. An empty table uses the generated color. A hole in the table uses the generated color as well.
/// The cursor becomes the wrapped slot. `inks` is not changed.
/// A changed slot keeps the color the chooser stored, because a later pass skips a non-empty color.
/// Returns the cursor after the last intent that received a color, or `last` when none did.
pub fn seal_palette_with(model: &mut GraphModel, last: i32, span: i32, inks: &[String]) -> i32 {
    let size = clamp_span(i64::from(span));
    let mut cursor = last;
    for name in model.intent_ids() {
        if model.mood_aim(&name) {
            continue;
        }
        if let Some(stored) = model.color(&name) {
            if !stored.is_empty() {
                continue;
            }
        }
        let next = cursor + 1;
        let at = next.rem_euclid(size);
        let ink = inks
            .get(at as usize)
            .filter(|hex| !hex.is_empty())
            .cloned()
            .unwrap_or_else(|| palette_hex(next, size));
        model.set_color(&name, Some(ink));
        cursor = at;
    }
    cursor
}

/// The ink one node paints with.
/// When `model` excludes `id` or disables `id`, the result is dark gray.
/// When a mood is live and `id` is a mood aim, the result is the join color.
/// Otherwise the stored color of `id` is parsed as hex. A missing or unreadable color is the default blue.
/// `model` is not changed.
/// Returns that red, green, and blue.
fn ink_of(model: &GraphModel, id: &str) -> [u8; 3] {
    // @aa-sdd L40 aetheris-plan-f-399.001.md FINESSE:f-399
    if model.excluded(id) || model.disabled(id) {
        return [0x55, 0x55, 0x55];
    }
    if model.mood_live() && model.mood_aim(id) {
        return JOIN;
    }
    model.color(id).and_then(parse_hex).unwrap_or([0x6B, 0x93, 0xFF])
}

/// A `#RRGGBB` string as three bytes.
/// `text` is trimmed. One leading hash is removed. A remainder that is not six characters returns none.
/// The first pair is red, the next pair is green, and the last pair is blue, all in base 16. A pair that is not hex returns none.
/// `text` is not stored.
/// Returns those three bytes, or none.
fn parse_hex(text: &str) -> Option<[u8; 3]> {
    let text = text.trim().trim_start_matches('#');
    if text.len() != 6 {
        return None;
    }
    let red = u8::from_str_radix(&text[0..2], 16).ok()?;
    let green = u8::from_str_radix(&text[2..4], 16).ok()?;
    let blue = u8::from_str_radix(&text[4..6], 16).ok()?;
    Some([red, green, blue])
}

/// A lighter copy of one ink.
/// Each channel of `ink` moves toward 255 by `amount`. The sum is rounded and clamped into 0 through 255.
/// `ink` is not written.
/// Returns the new red, green, and blue.
fn lift(ink: [u8; 3], amount: f32) -> [u8; 3] {
    ink.map(|channel| {
        (channel as f32 + (255.0 - channel as f32) * amount)
            .round()
            .clamp(0.0, 255.0) as u8
    })
}

/// A darker copy of one ink, scaled by a keep factor.
/// Each channel of `ink` is multiplied by `keep`, rounded, and clamped into 0 through 255.
/// `ink` is not written.
/// Returns the new red, green, and blue.
fn shade(ink: [u8; 3], keep: f32) -> [u8; 3] {
    ink.map(|channel| (channel as f32 * keep).round().clamp(0.0, 255.0) as u8)
}

/// One intent ring, with its shadow, its body, its lip, its hole, and its shine.
/// `scale` below 0.01 is read as 0.01. The band and the hole come from the ring share of `d`, `pinned`, and `scale`.
/// The oval is `d` minus the band, inset inside `left` and `top`. A shadow circle is stroked down and right by 3 and 4 times `scale`, in black. A chosen ring uses a stronger shadow.
/// The body is 48 arcs. Chosen ink is lifted more and shaded less than an unchosen ink. Each arc blends from the light end toward the dark end by its place on the diagonal, then is stroked at `alpha`.
/// A dark lip is stroked from 230 degrees for 120 degrees. A gloss lip is stroked from 70 degrees for 120 degrees. The hole is stroked from 70 degrees in black and from 230 degrees in white, each for 120 degrees and two times `scale` wide. A white shine is stroked from 112 degrees for 58 degrees.
/// When `pinned` is set, a disk of the light ink is filled in the center.
/// `painter` receives every stroke. The model is not changed. There is no returned value.
fn paint_ring(
    painter: &egui::Painter,
    left: f32,
    top: f32,
    d: f32,
    scale: f32,
    ink: [u8; 3],
    chosen: bool,
    pinned: bool,
    alpha: f32,
) {
    let scale = scale.max(0.01);
    let (band, hole) = ring_share(d, pinned, scale);
    let oval = d - band;
    let x = left + (d - oval) / 2.0;
    let y = top + (d - oval) / 2.0;
    let radius = oval / 2.0;
    let center = egui::pos2(x + radius, y + radius);
    painter.circle_stroke(
        center + egui::vec2(3.0 * scale, 4.0 * scale),
        radius,
        egui::Stroke::new(band, egui::Color32::from_black_alpha(if chosen { 150 } else { 100 })),
    );
    let lit = if chosen { 0.58 } else { 0.40 };
    let kept = if chosen { 0.50 } else { 0.36 };
    let from = lift(ink, lit);
    let to = shade(ink, kept);
    let steps = 48;
    for step in 0..steps {
        let a0 = step as f32 * 360.0 / steps as f32;
        let a1 = (step + 1) as f32 * 360.0 / steps as f32;
        let mid = (a0 + a1) * 0.5;
        let (px, py) = arc_point(center.x, center.y, radius, mid);
        let t = (((px - left) + (py - top)) / (d * 2.0)).clamp(0.0, 1.0);
        let color = [
            (from[0] as f32 + (to[0] as f32 - from[0] as f32) * t) as u8,
            (from[1] as f32 + (to[1] as f32 - from[1] as f32) * t) as u8,
            (from[2] as f32 + (to[2] as f32 - from[2] as f32) * t) as u8,
        ];
        paint_arc(painter, center, radius, a0, a1 - a0, with_alpha(rgb(color), alpha), band);
    }
    let lip = (band / 5.0).max(2.0 * scale);
    let outer = egui::pos2(left + d / 2.0, top + d / 2.0);
    let outer_r = (d - lip) / 2.0;
    paint_arc(painter, outer, outer_r, 230.0, 120.0, with_alpha(rgb(shade(ink, 0.22)), alpha), lip);
    let gloss = lift(ink, if chosen { 0.94 } else { 0.86 });
    let gloss_alpha = if chosen { 235.0 / 255.0 } else { 190.0 / 255.0 };
    paint_arc(painter, outer, outer_r, 70.0, 120.0, with_alpha(rgb(gloss), gloss_alpha * alpha), lip);
    let hole_c = egui::pos2(left + d / 2.0, top + d / 2.0);
    let hole_r = hole / 2.0;
    paint_arc(
        painter,
        hole_c,
        hole_r,
        70.0,
        120.0,
        egui::Color32::from_black_alpha(if chosen { 170 } else { 130 }),
        2.0 * scale,
    );
    paint_arc(
        painter,
        hole_c,
        hole_r,
        230.0,
        120.0,
        egui::Color32::from_white_alpha(if chosen { 170 } else { 115 }),
        2.0 * scale,
    );
    let shine = (band / 3.0).max(3.0 * scale);
    paint_arc(
        painter,
        center,
        radius,
        112.0,
        58.0,
        egui::Color32::from_white_alpha(if chosen { 210 } else { 145 }),
        shine,
    );
    if pinned {
        let disk = (8.0 * scale).max((oval - band) / 2.0);
        painter.circle_filled(center, disk / 2.0, with_alpha(rgb(from), alpha));
    }
}

/// The glyph a meat word paints.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub(crate) enum StoneFace {
    /// A square span. The facet is the lip and the shine.
    Disc,
    /// A wide span. The facet is the clipped gloss.
    Round,
    /// A shared referent. The mark is a diamond.
    Diamond,
    /// A word with no tether and no word edge. The mark is a plain oval.
    Oval,
}

/// Whether `word` shares a referent that has two or more surfaces.
/// A word with no referent returns false. A stored referent with fewer than two surfaces returns false.
/// `model` is not changed.
/// Returns true when that referent keeps at least two surfaces.
fn shared_surface(model: &GraphModel, word: &str) -> bool {
    let Some(referent) = model.referent_of(word) else {
        return false;
    };
    model
        .referent_rows()
        .into_iter()
        .any(|(id, _, surfaces)| id == referent && surfaces.len() >= 2)
}

/// The layout span and the face one meat word paints.
/// A closer picture uses the chip, and a shared referent uses the diamond.
/// A wide picture uses the circle on pages 10 through 13 and the chip on any other page.
/// A word with no tether and no word edge uses the plain oval of 16, then the same lift and the same keep.
/// A square chip or circle paints as a disc. `model` is not changed.
/// Returns the width, the height, and the face.
fn stone_of(model: &GraphModel, id: &str, zoom: i32, focused: bool, page: i32) -> (i32, i32, StoneFace) {
    let loose = !focused && model.tether(id).is_none() && model.word_edges(id).is_empty();
    let shared = shared_surface(model, id);
    let (raw_w, raw_h) = if loose {
        (16, 16)
    } else if focused {
        chip_size()
    } else {
        let (wide, high) = meat_span(zoom, false, page);
        return (wide, high, if shared {
            StoneFace::Diamond
        } else if wide == high {
            StoneFace::Disc
        } else {
            StoneFace::Round
        });
    };
    let floor = legible_floor(zoom);
    let small = raw_w.min(raw_h);
    let (wide, high) = if small >= floor || small < 1 {
        (raw_w, raw_h)
    } else {
        let mut wide = raw_w * floor / small;
        let mut high = raw_h * floor / small;
        if wide < 1 {
            wide = 1;
        }
        if high < 1 {
            high = 1;
        }
        (wide, high)
    };
    let wide = kept_span(wide);
    let high = kept_span(high);
    let face = if loose {
        StoneFace::Oval
    } else if shared {
        StoneFace::Diamond
    } else if wide == high {
        StoneFace::Disc
    } else {
        StoneFace::Round
    };
    (wide, high, face)
}

/// Whether a layout point sits in the painted meat box.
/// The box is centered on `sx` and `sy`. Half of `wide` and half of `high` use integer division.
/// The right edge and the bottom edge are outside the box.
/// Returns true when the point is inside.
fn meat_covers(sx: f32, sy: f32, wide: i32, high: i32, x: f32, y: f32) -> bool {
    let left = sx - (wide / 2) as f32;
    let top = sy - (high / 2) as f32;
    x >= left && x < left + wide as f32 && y >= top && y < top + high as f32
}

/// One color on the Java diagonal gradient.
/// The line runs from the top-left of the box to the bottom-right.
/// `from` is the light end. `to` is the dark end. `alpha` is the byte.
/// The mesh color is premultiplied. The arguments are not stored.
/// Returns that color.
fn gradient_at(left: f32, top: f32, w: f32, h: f32, x: f32, y: f32, from: [u8; 3], to: [u8; 3], alpha: u8) -> egui::Color32 {
    let den = w * w + h * h;
    let t = if den < 1.0 {
        0.0
    } else {
        (((x - left) * w + (y - top) * h) / den).clamp(0.0, 1.0)
    };
    let mix = |a: u8, b: u8| (a as f32 + (b as f32 - a as f32) * t).round().clamp(0.0, 255.0) as u8;
    let straight = egui::Color32::from_rgba_unmultiplied(mix(from[0], to[0]), mix(from[1], to[1]), mix(from[2], to[2]), alpha);
    let scale = alpha as f32 / 255.0;
    egui::Color32::from_rgba_premultiplied(
        (straight.r() as f32 * scale) as u8,
        (straight.g() as f32 * scale) as u8,
        (straight.b() as f32 * scale) as u8,
        alpha,
    )
}

/// A filled disc whose color follows the diagonal.
/// Forty-eight slices meet at `center`. Each rim point takes the gradient at that point.
/// `painter` receives the mesh. There is no returned value.
fn fill_disc(painter: &egui::Painter, center: egui::Pos2, radius: f32, left: f32, top: f32, w: f32, h: f32, from: [u8; 3], to: [u8; 3]) {
    let steps = 48;
    let mut mesh = egui::Mesh::default();
    mesh.vertices.push(egui::epaint::Vertex::untextured(
        center,
        gradient_at(left, top, w, h, center.x, center.y, from, to, 255),
    ));
    for step in 0..=steps {
        let degrees = step as f32 * 360.0 / steps as f32;
        let (x, y) = arc_point(center.x, center.y, radius, degrees);
        mesh.vertices.push(egui::epaint::Vertex::untextured(
            egui::pos2(x, y),
            gradient_at(left, top, w, h, x, y, from, to, 255),
        ));
    }
    for step in 0..steps {
        mesh.add_triangle(0, 1 + step, 2 + step);
    }
    painter.add(mesh);
}

/// A filled round rectangle whose color follows the diagonal.
/// The corner radius is `arc`. The straight core is one quad. Each corner is an eight-step fan.
/// A side whose straight run is empty is left out. `painter` receives the mesh. There is no returned value.
fn fill_round(painter: &egui::Painter, rect: egui::Rect, arc: f32, from: [u8; 3], to: [u8; 3]) {
    let left = rect.left();
    let top = rect.top();
    let right = rect.right();
    let bottom = rect.bottom();
    let w = rect.width().max(1.0);
    let h = rect.height().max(1.0);
    let r = arc.min(w * 0.5).min(h * 0.5).max(0.0);
    let mut mesh = egui::Mesh::default();
    let put = |mesh: &mut egui::Mesh, p: egui::Pos2| -> u32 {
        let index = mesh.vertices.len() as u32;
        mesh.vertices.push(egui::epaint::Vertex::untextured(
            p,
            gradient_at(left, top, w, h, p.x, p.y, from, to, 255),
        ));
        index
    };
    let quad = |mesh: &mut egui::Mesh, a: egui::Pos2, b: egui::Pos2, c: egui::Pos2, d: egui::Pos2| {
        let ia = put(mesh, a);
        let ib = put(mesh, b);
        let ic = put(mesh, c);
        let id = put(mesh, d);
        mesh.add_triangle(ia, ib, ic);
        mesh.add_triangle(ia, ic, id);
    };
    let il = left + r;
    let ir = right - r;
    let it = top + r;
    let ib = bottom - r;
    if ir - il > 0.5 && ib - it > 0.5 {
        quad(&mut mesh, egui::pos2(il, it), egui::pos2(ir, it), egui::pos2(ir, ib), egui::pos2(il, ib));
    }
    if ir - il > 0.5 && r > 0.5 {
        quad(&mut mesh, egui::pos2(il, top), egui::pos2(ir, top), egui::pos2(ir, it), egui::pos2(il, it));
        quad(&mut mesh, egui::pos2(il, ib), egui::pos2(ir, ib), egui::pos2(ir, bottom), egui::pos2(il, bottom));
    }
    if ib - it > 0.5 && r > 0.5 {
        quad(&mut mesh, egui::pos2(left, it), egui::pos2(il, it), egui::pos2(il, ib), egui::pos2(left, ib));
        quad(&mut mesh, egui::pos2(ir, it), egui::pos2(right, it), egui::pos2(right, ib), egui::pos2(ir, ib));
    }
    let fans = [
        (egui::pos2(il, it), std::f32::consts::PI, std::f32::consts::PI * 1.5),
        (egui::pos2(ir, it), std::f32::consts::PI * 1.5, std::f32::consts::PI * 2.0),
        (egui::pos2(ir, ib), 0.0, std::f32::consts::PI * 0.5),
        (egui::pos2(il, ib), std::f32::consts::PI * 0.5, std::f32::consts::PI),
    ];
    let steps = 8;
    for (center, start, end) in fans {
        if r < 0.5 {
            break;
        }
        let hub = put(&mut mesh, center);
        let mut prior = 0;
        for step in 0..=steps {
            let t = step as f32 / steps as f32;
            let angle = start + (end - start) * t;
            let p = egui::pos2(center.x + r * angle.cos(), center.y + r * angle.sin());
            let index = put(&mut mesh, p);
            if step > 0 {
                mesh.add_triangle(hub, prior, index);
            }
            prior = index;
        }
    }
    if !mesh.vertices.is_empty() {
        painter.add(mesh);
    }
}

/// One gloss ellipse kept inside the round rectangle.
/// Each one-pixel cell whose center is inside the ellipse and inside the stone adds a quad.
/// `painter` receives that mesh. An empty overlap adds nothing. There is no returned value.
fn fill_gloss(painter: &egui::Painter, ell: egui::Rect, color: egui::Color32, stone: egui::Rect, arc: f32) {
    let mut mesh = egui::Mesh::default();
    let rx = (ell.width() * 0.5).max(0.5);
    let ry = (ell.height() * 0.5).max(0.5);
    let cx = ell.center().x;
    let cy = ell.center().y;
    let step = 1.0;
    let mut y = ell.top();
    while y < ell.bottom() {
        let mut x = ell.left();
        while x < ell.right() {
            let px = x + step * 0.5;
            let py = y + step * 0.5;
            let nx = (px - cx) / rx;
            let ny = (py - cy) / ry;
            let qx = px.clamp(stone.left() + arc, stone.right() - arc);
            let qy = py.clamp(stone.top() + arc, stone.bottom() - arc);
            let inside_stone = (px - qx) * (px - qx) + (py - qy) * (py - qy) <= arc * arc + 0.01;
            if nx * nx + ny * ny <= 1.0 && inside_stone {
                let a = mesh.vertices.len() as u32;
                let tint = {
                    let scale = color.a() as f32 / 255.0;
                    egui::Color32::from_rgba_premultiplied(
                        (color.r() as f32 * scale) as u8,
                        (color.g() as f32 * scale) as u8,
                        (color.b() as f32 * scale) as u8,
                        color.a(),
                    )
                };
                for corner in [
                    egui::pos2(x, y),
                    egui::pos2(x + step, y),
                    egui::pos2(x + step, y + step),
                    egui::pos2(x, y + step),
                ] {
                    mesh.vertices.push(egui::epaint::Vertex::untextured(corner, tint));
                }
                mesh.add_triangle(a, a + 1, a + 2);
                mesh.add_triangle(a, a + 2, a + 3);
            }
            x += step;
        }
        y += step;
    }
    if !mesh.vertices.is_empty() {
        painter.add(mesh);
    }
}

/// The shadow offset, in screen pixels.
/// A layout side below 12 drops by 1. A wider side drops by 2. A taller side drops by 3.
/// `scale` turns the layout drop into pixels.
/// Returns the horizontal drop and the vertical drop.
fn stone_drop(wide: i32, high: i32, scale: f32) -> (f32, f32) {
    let dx = if wide < 12 { 1.0 } else { 2.0 };
    let dy = if high < 12 { 1.0 } else { 3.0 };
    (dx * scale, dy * scale)
}

/// The corner arc of a round stone, in screen pixels.
/// The layout arc is half the shorter side, and at least 8. It is also capped at that shorter side.
/// `scale` turns the arc into pixels.
/// Returns that radius.
fn stone_arc(wide: i32, high: i32, scale: f32) -> f32 {
    let mut arc = wide.min(high) / 2;
    if arc < 8 {
        arc = 8;
    }
    if arc > wide.min(high) {
        arc = wide.min(high);
    }
    arc as f32 * scale
}

/// A plain meat oval. The fill and the stroke use `ink`.
/// `painter` receives the ellipse. `rect` is not written. There is no returned value.
fn paint_plain_oval(painter: &egui::Painter, rect: egui::Rect, ink: [u8; 3]) {
    let radius = egui::vec2(rect.width() * 0.5, rect.height() * 0.5);
    painter.add(egui::epaint::EllipseShape::filled(rect.center(), radius, rgb(ink)));
    painter.add(egui::epaint::EllipseShape::stroke(
        rect.center(),
        radius,
        egui::Stroke::new(1.0, rgb(ink)),
    ));
}

/// The diamond a shared referent wears.
/// A shadow sits down and to the right. The body follows the diagonal. The lip is at least two layout units.
/// `painter` receives the shadow, the body, and the lip. There is no returned value.
fn paint_diamond(
    painter: &egui::Painter,
    rect: egui::Rect,
    ink: [u8; 3],
    chosen: bool,
    scale: f32,
    wide: i32,
    high: i32,
) {
    let (drop_x, drop_y) = stone_drop(wide, high, scale);
    let hw = (rect.width() * 0.5).max(1.0);
    let hh = (rect.height() * 0.5).max(1.0);
    let center = rect.center();
    let points = |cx: f32, cy: f32| -> Vec<egui::Pos2> {
        vec![
            egui::pos2(cx, cy - hh),
            egui::pos2(cx + hw, cy),
            egui::pos2(cx, cy + hh),
            egui::pos2(cx - hw, cy),
        ]
    };
    painter.add(egui::epaint::PathShape::convex_polygon(
        points(center.x + drop_x, center.y + drop_y),
        egui::Color32::from_black_alpha(if chosen { 145 } else { 100 }),
        egui::Stroke::NONE,
    ));
    let lit = if chosen { 0.40 } else { 0.22 };
    let kept = if chosen { 0.58 } else { 0.72 };
    let from = lift(ink, lit);
    let to = shade(ink, kept);
    let mark = points(center.x, center.y);
    let mut mesh = egui::Mesh::default();
    let hub = egui::epaint::Vertex::untextured(
        center,
        gradient_at(rect.left(), rect.top(), rect.width(), rect.height(), center.x, center.y, from, to, 255),
    );
    mesh.vertices.push(hub);
    for point in &mark {
        mesh.vertices.push(egui::epaint::Vertex::untextured(
            *point,
            gradient_at(rect.left(), rect.top(), rect.width(), rect.height(), point.x, point.y, from, to, 255),
        ));
    }
    mesh.add_triangle(0, 1, 2);
    mesh.add_triangle(0, 2, 3);
    mesh.add_triangle(0, 3, 4);
    mesh.add_triangle(0, 4, 1);
    painter.add(mesh);
    let lip = (2.max(wide.min(high) / 8) as f32) * scale;
    painter.add(egui::epaint::PathShape::closed_line(
        mark,
        egui::Stroke::new(lip, rgb(lift(ink, if chosen { 0.94 } else { 0.82 }))),
    ));
}

/// The faceted meat stone. `disc` selects the lip. A wide stone selects the gloss.
/// The shadow is filled first. The body follows the diagonal. The facet is painted on the body.
/// `painter` receives each mark. There is no returned value.
// @aa-sdd L40 aetheris-plan-f-469.001.md FINESSE:f-469
fn paint_faceted(
    painter: &egui::Painter,
    rect: egui::Rect,
    ink: [u8; 3],
    chosen: bool,
    scale: f32,
    wide: i32,
    high: i32,
    disc: bool,
) {
    let scale = scale.max(0.01);
    let (drop_x, drop_y) = stone_drop(wide, high, scale);
    let shadow = rect.translate(egui::vec2(drop_x, drop_y));
    let alpha = if chosen { 145 } else { 100 };
    let arc = stone_arc(wide, high, scale);
    if disc {
        painter.circle_filled(shadow.center(), rect.width().min(rect.height()) * 0.5, egui::Color32::from_black_alpha(alpha));
    } else {
        painter.rect_filled(shadow, arc, egui::Color32::from_black_alpha(alpha));
    }
    let lit = if chosen { 0.40 } else { 0.22 };
    let kept = if chosen { 0.58 } else { 0.72 };
    let from = lift(ink, lit);
    let to = shade(ink, kept);
    if disc {
        let radius = rect.width().min(rect.height()) * 0.5;
        fill_disc(painter, rect.center(), radius, rect.left(), rect.top(), rect.width(), rect.height(), from, to);
        let lip = (1.max(wide.min(high) / 8) as f32) * scale;
        let inset = lip * 0.5;
        let iw = (rect.width() - lip).max(2.0 * scale);
        let ih = (rect.height() - lip).max(2.0 * scale);
        let inner = egui::pos2(rect.left() + inset + iw * 0.5, rect.top() + inset + ih * 0.5);
        let inner_r = iw.min(ih) * 0.5;
        painter_arc(painter, inner, inner_r, 215.0, 150.0, rgb(shade(ink, 0.30)), lip);
        let gloss = lift(ink, if chosen { 0.94 } else { 0.82 });
        let gloss_alpha = if chosen { 230 } else { 188 };
        painter_arc(painter, inner, inner_r, 45.0, 140.0, with_alpha(rgb(gloss), gloss_alpha as f32 / 255.0), lip);
        if wide.min(high) >= 12 {
            let shine = (2.max(wide.min(high) / 6) as f32) * scale;
            let pad = (2.max(wide.min(high) / 5) as f32) * scale;
            let sw = rect.width() - pad * 2.0;
            let sh = rect.height() - pad * 2.0;
            if sw >= 4.0 * scale && sh >= 4.0 * scale {
                let shine_c = egui::pos2(rect.left() + pad + sw * 0.5, rect.top() + pad + sh * 0.5);
                painter_arc(
                    painter,
                    shine_c,
                    sw.min(sh) * 0.5,
                    108.0,
                    46.0,
                    egui::Color32::from_white_alpha(if chosen { 200 } else { 145 }),
                    shine,
                );
            }
        }
    } else {
        fill_round(painter, rect, arc, from, to);
        let gloss = lift(ink, if chosen { 0.94 } else { 0.86 });
        let gloss_color = with_alpha(rgb(gloss), if chosen { 170.0 / 255.0 } else { 125.0 / 255.0 });
        let ow = (4.max(wide / 2) as f32) * scale;
        let oh = (4.max(high / 2) as f32) * scale;
        fill_gloss(
            painter,
            egui::Rect::from_min_size(rect.min + egui::vec2(2.0 * scale, 1.0 * scale), egui::vec2(ow, oh)),
            gloss_color,
            rect,
            arc,
        );
        let white = egui::Color32::from_white_alpha(if chosen { 180 } else { 130 });
        let ww = (3.max(high / 3) as f32) * scale;
        let wh = (3.max(high / 4) as f32) * scale;
        fill_gloss(
            painter,
            egui::Rect::from_min_size(rect.min + egui::vec2(4.0 * scale, 2.0 * scale), egui::vec2(ww, wh)),
            white,
            rect,
            arc,
        );
        let deep = shade(ink, 0.28);
        let deep_color = with_alpha(rgb(deep), if chosen { 120.0 / 255.0 } else { 90.0 / 255.0 });
        let dw = ((wide - 2).max(1) as f32) * scale;
        let dh = (4.max(high / 2) as f32) * scale;
        fill_gloss(
            painter,
            egui::Rect::from_min_size(rect.min + egui::vec2(1.0 * scale, (high * 2 / 3) as f32 * scale), egui::vec2(dw, dh)),
            deep_color,
            rect,
            arc,
        );
    }
}

/// A circular arc. This name reaches the faceted stone. [`paint_arc`] is the same stroke.
fn painter_arc(
    painter: &egui::Painter,
    center: egui::Pos2,
    radius: f32,
    start: f32,
    sweep: f32,
    color: egui::Color32,
    width: f32,
) {
    paint_arc(painter, center, radius, start, sweep, color, width);
}

/// One meat stone.
/// A disc and a round rectangle take the Java shadow, the diagonal gradient, and the facet.
/// A diamond takes the referent mark. An oval takes the plain fill and the plain stroke.
/// `wide` and `high` are the layout span. `scale` turns a layout unit into screen pixels.
/// `rect` is that span in screen pixels. `ink` and `rect` are not written. There is no returned value.
fn paint_stone(
    painter: &egui::Painter,
    rect: egui::Rect,
    ink: [u8; 3],
    chosen: bool,
    scale: f32,
    wide: i32,
    high: i32,
    face: StoneFace,
) {
    match face {
        StoneFace::Oval => paint_plain_oval(painter, rect, ink),
        StoneFace::Diamond => paint_diamond(painter, rect, ink, chosen, scale, wide, high),
        StoneFace::Disc => paint_faceted(painter, rect, ink, chosen, scale, wide, high, true),
        StoneFace::Round => paint_faceted(painter, rect, ink, chosen, scale, wide, high, false),
    }
}

/// A circular arc as a polyline.
/// The step count is the absolute value of `sweep` divided by 4, rounded up, and at least 2.
/// Points are taken from `start` across `sweep` around `center` at `radius`, including both ends.
/// `painter` adds one line of those points, stroked in `color` at `width`. The arc is not filled.
/// The arguments are not stored. There is no returned value.
fn paint_arc(
    painter: &egui::Painter,
    center: egui::Pos2,
    radius: f32,
    start: f32,
    sweep: f32,
    color: egui::Color32,
    width: f32,
) {
    let steps = (sweep.abs() / 4.0).ceil().max(2.0) as i32;
    let mut points = Vec::with_capacity(steps as usize + 1);
    for step in 0..=steps {
        let degrees = start + sweep * (step as f32) / (steps as f32);
        let (x, y) = arc_point(center.x, center.y, radius, degrees);
        points.push(egui::pos2(x, y));
    }
    painter.add(egui::Shape::line(points, egui::Stroke::new(width, color)));
}

/// The rejection slash across one glyph, and the shadow under it.
/// `scale` below 0.01 is read as 0.01. The span is the smaller of `w` and `h`, divided by `scale` and rounded.
/// The pad and the thickness come from that span, then return to screen pixels by `scale`.
/// The slash runs from the inset top-left of the box around `center` to the inset bottom-right.
/// A black shadow is drawn one `scale` down and right. The slash itself is drawn in the frame color at the same thickness.
/// `center` is not changed. There is no returned value.
fn paint_slash(painter: &egui::Painter, center: egui::Pos2, w: f32, h: f32, scale: f32) {
    let scale = scale.max(0.01);
    let span = (w.min(h) / scale).round() as i32;
    let pad = slash_pad(span) as f32 * scale;
    let thick = slash_thick(span) as f32 * scale;
    let left = center.x - w / 2.0;
    let top = center.y - h / 2.0;
    let a = egui::pos2(left + pad, top + pad);
    let b = egui::pos2(left + w - pad, top + h - pad);
    let nudge = 1.0 * scale;
    painter.line_segment(
        [a + egui::vec2(nudge, nudge), b + egui::vec2(nudge, nudge)],
        egui::Stroke::new(thick, egui::Color32::from_black_alpha(220)),
    );
    painter.line_segment([a, b], egui::Stroke::new(thick, rgb(FRAME)));
}

/// The same red, green, and blue with a new alpha.
/// `alpha` is clamped into 0 through 1 and scaled to a byte. `color` keeps its three channels. The result is unmultiplied.
/// `color` is not written.
/// Returns that color.
fn with_alpha(color: egui::Color32, alpha: f32) -> egui::Color32 {
    let byte = (alpha.clamp(0.0, 1.0) * 255.0) as u8;
    egui::Color32::from_rgba_unmultiplied(color.r(), color.g(), color.b(), byte)
}

/// Three bytes as an opaque color.
/// `c` supplies red, green, and blue, in that order. Alpha is left opaque.
/// `c` is not written.
/// Returns that color.
pub fn rgb(c: [u8; 3]) -> egui::Color32 {
    egui::Color32::from_rgb(c[0], c[1], c[2])
}

/// One glyph the picture lane posted. The UI thread tests the pointer against this list.
// @aa-sdd L40 aetheris-plan-f-437.001.md FINESSE:f-437
#[derive(Clone)]
pub(crate) struct HitMark {
    pub id: String,
    pub x: f32,
    pub y: f32,
    pub reach: f32,
    pub meat: bool,
    /// The painted meat width, in layout units. An intent stores 0.
    pub wide: i32,
    /// The painted meat height, in layout units. An intent stores 0.
    pub high: i32,
}

/// One edge the picture lane posted. The ends are layout places.
#[derive(Clone)]
pub(crate) struct HitEdge {
    pub from: String,
    pub to: String,
    pub ax: f32,
    pub ay: f32,
    pub bx: f32,
    pub by: f32,
}

/// The view the field lane walks. The UI thread copies it. The lane does not borrow the picture.
#[derive(Clone)]
pub(crate) struct FieldLens {
    zoom: i32,
    /// The seated type size copied with the lens. Letters use the letter face of this size.
    type_points: i32,
    /// The strip page copied with the lens. Pages 10 through 13 paint a wide-view meat word as a disc.
    page: i32,
    pan_x: i32,
    pan_y: i32,
    shift_x: i32,
    shift_y: i32,
    reach: std::collections::HashMap<String, i32>,
    close_for: Option<String>,
    close: Vec<CloseNode>,
    /// True when the copy was taken on the UI thread. A missing reach stays at diameter zero.
    as_ui: bool,
}

/// A closer-picture place the lane gathered. The drag shifts from this place.
#[derive(Clone)]
pub(crate) struct CloseSnap {
    id: String,
    x: i32,
    y: i32,
    held: bool,
}

/// One painted mark. The lane builds these. The UI thread emits them.
#[derive(Clone)]
pub(crate) enum FieldDraw {
    /// The gather place. The UI shifts the other marks by the live origin.
    View { rect: egui::Rect, clip: egui::Rect },
    /// The seats the lane gathered. A drag shifts a mark by the live seat.
    Held { seats: Vec<Seat>, close: Vec<CloseSnap> },
    Line {
        a: egui::Pos2,
        b: egui::Pos2,
        ink: [u8; 3],
        from_id: String,
        to_id: String,
        /// 0 sits on `from_id`. 1 sits on `to_id`. A dash keeps its place along that span.
        t_a: f32,
        t_b: f32,
    },
    Ring {
        left: f32,
        top: f32,
        d: f32,
        scale: f32,
        ink: [u8; 3],
        chosen: bool,
        pinned: bool,
        alpha: f32,
        seat: String,
    },
    Select { center: egui::Pos2, rx: f32, ry: f32, width: f32, color: egui::Color32, seat: String },
    Slash { center: egui::Pos2, w: f32, h: f32, scale: f32, seat: String },
    Stone {
        rect: egui::Rect,
        ink: [u8; 3],
        chosen: bool,
        scale: f32,
        wide: i32,
        high: i32,
        face: StoneFace,
        seat: String,
    },
    Label { at: egui::Pos2, text: String, size: f32, seat: String },
}

/// Marks gathered for one content stamp, at one screen origin.
struct FieldPlate {
    stamp: u64,
    rect: egui::Rect,
    clip: egui::Rect,
    draws: Vec<FieldDraw>,
    /// The lane gathered these. A stored test plate blits every mark.
    gathered: bool,
    /// The seats the marks were gathered from. Empty means a seat delta of zero.
    seats: Vec<Seat>,
    close: Vec<CloseSnap>,
}

/// One field the picture lane should walk.
pub(crate) struct FieldAsk {
    pub stamp: u64,
    pub lens: FieldLens,
    pub rect: egui::Rect,
    pub clip: egui::Rect,
    pub seats: Vec<Seat>,
    pub picked: Vec<String>,
}

impl FieldLens {
    /// The diameter one lens uses for an id. A meat word stays 28.
    /// When `model` has no intent named `id`, the result is 28.
    /// When the lens reach map holds `id`, the result is the intent diameter of that count.
    /// A lens copied on the UI thread does not gather. A missing reach there is the intent diameter of 0.
    /// A lens copied off the UI thread gathers the count from `model` and `id`.
    /// The lens is not changed.
    /// Returns that diameter.
    fn glyph_span(&self, model: &GraphModel, id: &str) -> i32 {
        if !model.has_intent(id) {
            return 28;
        }
        if let Some(count) = self.reach.get(id) {
            return intent_diameter(*count);
        }
        if self.as_ui {
            return intent_diameter(0);
        }
        intent_diameter(crate::graph::layout::gather(model, id))
    }

    /// The place a lens draws one id. The copied close ring wins.
    /// When `model` does not show `id` under the lens focus, the result is none.
    /// When the copied close ring has `id`, that row's x and y are returned.
    /// Otherwise the first matching seat in `seats` is returned.
    /// The lens, `model`, and `seats` are not changed.
    /// Returns that place, or none.
    fn draw_at(&self, model: &GraphModel, seats: &[Seat], id: &str) -> Option<(f32, f32)> {
        if !model.shown(self.close_for.as_deref(), id) {
            return None;
        }
        if let Some(row) = self.close.iter().find(|row| row.id == id) {
            return Some((row.x as f32, row.y as f32));
        }
        seat_of(seats, id)
    }

    /// A layout place mapped through this lens.
    /// The lens geometry scale multiplies the origin plus the lens pan plus the lens shift plus `x` and `y`. That vector is added to `rect`'s minimum.
    /// The lens is not changed.
    /// Returns that screen point.
    fn map(&self, rect: egui::Rect, x: f32, y: f32) -> egui::Pos2 {
        let scale = geom_of(self.zoom);
        rect.min
            + egui::vec2(
                (ORIGIN_X + self.pan_x as f32 + self.shift_x as f32 + x) * scale,
                (ORIGIN_Y + self.pan_y as f32 + self.shift_y as f32 + y) * scale,
            )
    }

    /// The intent ring and its name, measured through this lens.
    /// The center is `x` and `y` mapped through `rect`. The disk is `span` times the lens geometry scale.
    /// The name sits at `x` plus 8 and `y` minus 8. Its width is the character count of `label` times the intent letter times the lens letter scale, and at least 1. Its height is that letter size, and at least 1.
    /// Nothing is painted. The lens is not changed.
    /// Returns the disk union the name box.
    fn intent_mark(&self, rect: egui::Rect, x: f32, y: f32, span: f32, label: &str) -> egui::Rect {
        let geom = geom_of(self.zoom);
        let units = letter_units(self.type_points);
        let screen = units * scale_of(self.zoom);
        let center = self.map(rect, x, y);
        let px = span * geom;
        let disk = egui::Rect::from_center_size(center, egui::vec2(px, px));
        let name_at = self.map(rect, x + 8.0, y - 8.0 - face_layout(units));
        let letters = label.chars().count().max(1) as f32;
        let name = egui::Rect::from_min_size(name_at, egui::vec2((screen * letters).max(1.0), screen.max(1.0)));
        disk.union(name)
    }

    /// The meat stone and its letters, measured through this lens.
    /// `wide` and `high` are the painted layout span. The stone is that span times the lens geometry scale, centered on `x` and `y` mapped through `rect`.
    /// The letters sit at `x` plus half of `wide` plus 4, and `y` plus 4. Their width is the character count of `label` times the meat letter times the lens letter scale, and at least 1. Their height is that letter size, and at least 1.
    /// Nothing is painted. The lens is not changed.
    /// Returns the stone union the letter box.
    fn meat_mark(&self, rect: egui::Rect, x: f32, y: f32, label: &str, wide: i32, high: i32) -> egui::Rect {
        let geom = geom_of(self.zoom);
        let units = letter_units(self.type_points);
        let screen = units * scale_of(self.zoom);
        let at = self.map(rect, x, y);
        let stone = egui::Rect::from_center_size(at, egui::vec2(wide as f32 * geom, high as f32 * geom));
        let text_at = self.map(rect, x + (wide / 2) as f32 + 4.0, y + 4.0 - face_layout(units));
        let letters = label.chars().count().max(1) as f32;
        let text = egui::Rect::from_min_size(text_at, egui::vec2((screen * letters).max(1.0), screen.max(1.0)));
        stone.union(text)
    }

    /// The segment box, measured through this lens.
    /// `from` and `to` are mapped through `rect`. The rectangle of those two screen points is expanded by 4.
    /// Nothing is painted. The lens is not changed.
    /// Returns that box.
    fn segment_mark(&self, rect: egui::Rect, from: (f32, f32), to: (f32, f32)) -> egui::Rect {
        let start = self.map(rect, from.0, from.1);
        let end = self.map(rect, to.0, to.1);
        egui::Rect::from_two_pos(start, end).expand(4.0)
    }
}

/// One posted edge appended to a hit list.
/// `from` and `to` are copied. `a` is the from place and `b` is the to place, both in layout units.
/// `edges` gains that row. `a` and `b` are not written. There is no returned value.
fn push_edge(edges: &mut Vec<HitEdge>, from: &str, to: &str, a: (f32, f32), b: (f32, f32)) {
    edges.push(HitEdge {
        from: from.to_string(),
        to: to.to_string(),
        ax: a.0,
        ay: a.1,
        bx: b.0,
        by: b.1,
    });
}

// @aa-sdd L40 aetheris-plan-f-437.001.md FINESSE:f-437
/// The hit list for one field. The picture lane builds it. The UI thread reads it.
/// `lens` places each intent id in `model`. A hidden id is skipped. An intent mark stores the id, the place, a reach of half the diameter plus 5, and meat set false.
/// Each meat word of each intent is placed the same way. A meat mark stores the word, the place, a reach of 16, and meat set true.
/// Held edges whose from id is not an intent are posted when both ends place. Each relation target is posted the same way. Each meat word posts its tether and its word edges, once each. A node in `picked` posts an edge to each referent mate.
/// `model`, `lens`, and `seats` are not changed. Nothing is painted.
/// Returns the glyph list and the edge list.
fn gather_hits(
    lens: &FieldLens,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
) -> (Vec<HitMark>, Vec<HitEdge>) {
    let mut hits = Vec::new();
    let mut edges = Vec::new();
    for id in model.intent_ids() {
        let Some((x, y)) = lens.draw_at(model, seats, &id) else {
            continue;
        };
        let d = lens.glyph_span(model, &id);
        hits.push(HitMark {
            id: id.clone(),
            x,
            y,
            reach: d as f32 / 2.0 + 5.0,
            meat: false,
            wide: 0,
            high: 0,
        });
    }
    for id in model.intent_ids() {
        let Some(intent) = model.intent(&id) else {
            continue;
        };
        for word in &intent.words {
            let Some((x, y)) = lens.draw_at(model, seats, &word.word) else {
                continue;
            };
            let (wide, high, _) = stone_of(model, &word.word, lens.zoom, lens.close_for.is_some(), lens.page);
            hits.push(HitMark {
                id: word.word.clone(),
                x,
                y,
                reach: wide.max(high) as f32 / 2.0,
                meat: true,
                wide,
                high,
            });
        }
    }
    for (from_name, _relation, to_name) in model.held_edges() {
        if model.has_intent(&from_name) {
            continue;
        }
        let Some(from) = lens.draw_at(model, seats, &from_name) else {
            continue;
        };
        let Some(to) = lens.draw_at(model, seats, &to_name) else {
            continue;
        };
        push_edge(&mut edges, &from_name, &to_name, from, to);
    }
    for node in model.intent_ids() {
        let Some(from) = lens.draw_at(model, seats, &node) else {
            continue;
        };
        for relation in crate::graph::model::RELATIONS {
            for target in model.targets(&node, relation) {
                let Some(to) = lens.draw_at(model, seats, &target) else {
                    continue;
                };
                push_edge(&mut edges, &node, &target, from, to);
            }
        }
        if let Some(intent) = model.intent(&node) {
            for word in &intent.words {
                let mut ends = Vec::new();
                if let Some(tether) = model.tether(&word.word) {
                    ends.push(tether.to_string());
                }
                for end in model.word_edges(&word.word) {
                    if !ends.iter().any(|kept| kept == &end) {
                        ends.push(end);
                    }
                }
                let Some(from_word) = lens.draw_at(model, seats, &word.word) else {
                    continue;
                };
                for end in ends {
                    let Some(to) = lens.draw_at(model, seats, &end) else {
                        continue;
                    };
                    push_edge(&mut edges, &word.word, &end, from_word, to);
                }
            }
        }
        if picked.iter().any(|id| id == &node) {
            for mate in model.referent_mates(&node) {
                let Some(to) = lens.draw_at(model, seats, &mate) else {
                    continue;
                };
                push_edge(&mut edges, &node, &mate, from, to);
            }
        }
    }
    (hits, edges)
}

/// The paint marks for one field. A glyph outside the portal stays out.
/// Held edges whose from id is not an intent are kept when both ends place and the segment box meets `clip`. An excluded or disabled end darkens the relation ink. The link is solid.
/// Each intent then posts its relation targets the same way. Each meat word posts its tether and its word edges, darkened when the far end is excluded or disabled. A node in `picked` posts a dotted referent link in the referent ink.
/// Each intent whose ring and name meet `clip` adds a ring, a selection oval when `picked` contains it, a slash when the model rejects it, and a label. Excluded ink stays opaque. Quiet ink uses alpha 0.28. Any other ink stays opaque.
/// Each meat word whose stone and letters meet `clip` adds a stone and a label, in the parent intent's ink. The stone uses the Java span and the Java face. A meat word in `picked` adds a selection oval two screen pixels wide.
/// No view mark and no held-seat mark are added. `model`, `lens`, and `seats` are not changed. Nothing is painted.
/// Returns those marks, in that order.
fn gather_field(
    lens: &FieldLens,
    rect: egui::Rect,
    clip: egui::Rect,
    model: &GraphModel,
    seats: &[Seat],
    picked: &[String],
) -> Vec<FieldDraw> {
    let mut draws = Vec::new();
    for (from_name, relation, to_name) in model.held_edges() {
        if model.has_intent(&from_name) {
            continue;
        }
        let Some(from) = lens.draw_at(model, seats, &from_name) else {
            continue;
        };
        let Some(to) = lens.draw_at(model, seats, &to_name) else {
            continue;
        };
        if !portal_holds(clip, lens.segment_mark(rect, from, to)) {
            continue;
        }
        let mut ink = relation_ink(&relation);
        if model.excluded(&from_name) || model.disabled(&from_name) || model.excluded(&to_name) || model.disabled(&to_name)
        {
            ink = darker(ink);
        }
        push_link(&mut draws, lens, rect, model, &from_name, &to_name, from, to, ink, false);
    }
    for node in model.intent_ids() {
        let Some(from) = lens.draw_at(model, seats, &node) else {
            continue;
        };
        for relation in crate::graph::model::RELATIONS {
            for target in model.targets(&node, relation) {
                let Some(to) = lens.draw_at(model, seats, &target) else {
                    continue;
                };
                if !portal_holds(clip, lens.segment_mark(rect, from, to)) {
                    continue;
                }
                let mut ink = relation_ink(relation);
                if model.excluded(&node) || model.disabled(&node) || model.excluded(&target) || model.disabled(&target)
                {
                    ink = darker(ink);
                }
                push_link(&mut draws, lens, rect, model, &node, &target, from, to, ink, false);
            }
        }
        if let Some(intent) = model.intent(&node) {
            for word in &intent.words {
                let mut ends = Vec::new();
                if let Some(tether) = model.tether(&word.word) {
                    ends.push(tether.to_string());
                }
                for end in model.word_edges(&word.word) {
                    if !ends.iter().any(|kept| kept == &end) {
                        ends.push(end);
                    }
                }
                let Some(from_word) = lens.draw_at(model, seats, &word.word) else {
                    continue;
                };
                for end in ends {
                    let Some(to) = lens.draw_at(model, seats, &end) else {
                        continue;
                    };
                    if !portal_holds(clip, lens.segment_mark(rect, from_word, to)) {
                        continue;
                    }
                    let mut ink = ink_of(model, &end);
                    if model.excluded(&end) || model.disabled(&end) {
                        ink = darker(ink);
                    }
                    push_link(&mut draws, lens, rect, model, &word.word, &end, from_word, to, ink, false);
                }
            }
        }
        if picked.iter().any(|id| id == &node) {
            for mate in model.referent_mates(&node) {
                let Some(to) = lens.draw_at(model, seats, &mate) else {
                    continue;
                };
                if !portal_holds(clip, lens.segment_mark(rect, from, to)) {
                    continue;
                }
                push_link(&mut draws, lens, rect, model, &node, &mate, from, to, REFERENT, true);
            }
        }
    }
    for node in model.intent_ids() {
        let Some((sx, sy)) = lens.draw_at(model, seats, &node) else {
            continue;
        };
        let d = lens.glyph_span(model, &node) as f32;
        let scale = geom_of(lens.zoom);
        let units = letter_units(lens.type_points);
        let screen = units * scale_of(lens.zoom);
        let center = lens.map(rect, sx, sy);
        let d_px = d * scale;
        let ink = ink_of(model, &node);
        let chosen = picked.iter().any(|id| id == &node);
        let alpha = if model.excluded(&node) {
            1.0
        } else if model.quiet(&node) {
            0.28
        } else {
            1.0
        };
        if portal_holds(clip, lens.intent_mark(rect, sx, sy, d, &node)) {
            let left = center.x - d_px / 2.0;
            let top = center.y - d_px / 2.0;
            draws.push(FieldDraw::Ring {
                left,
                top,
                d: d_px,
                scale,
                ink,
                chosen,
                pinned: model.pinned(&node),
                alpha,
                seat: node.clone(),
            });
            if chosen {
                let radius = d_px / 2.0 + 3.0 * scale;
                draws.push(FieldDraw::Select {
                    center,
                    rx: radius,
                    ry: radius,
                    // The ring stays two screen pixels. The circle is already smooth.
                    // @aa-sdd L40 aetheris-plan-f-450.001.md FINESSE:f-450
                    // @aa-sdd L40 aetheris-plan-f-453.001.md FINESSE:f-453
                    width: 2.0,
                    color: with_alpha(rgb(SELECT), alpha),
                    seat: node.clone(),
                });
            }
            if model.rejected(&node) {
                draws.push(FieldDraw::Slash {
                    center,
                    w: d_px,
                    h: d_px,
                    scale,
                    seat: node.clone(),
                });
            }
            draws.push(FieldDraw::Label {
                at: lens.map(rect, sx + 8.0, sy - 8.0 - face_layout(units)),
                text: node.clone(),
                size: screen,
                seat: node.clone(),
            });
        }
        if let Some(intent) = model.intent(&node) {
            for word in &intent.words {
                let Some((wx, wy)) = lens.draw_at(model, seats, &word.word) else {
                    continue;
                };
                let (wide, high, stone_face) = stone_of(model, &word.word, lens.zoom, lens.close_for.is_some(), lens.page);
                if !portal_holds(clip, lens.meat_mark(rect, wx, wy, &word.word, wide, high)) {
                    continue;
                }
                let at = lens.map(rect, wx, wy);
                let stone_px = egui::vec2(wide as f32 * scale, high as f32 * scale);
                let word_chosen = picked.iter().any(|id| id == &word.word);
                let word_alpha = if model.excluded(&word.word) || model.disabled(&word.word) {
                    1.0
                } else if model.quiet(&word.word) {
                    0.28
                } else {
                    1.0
                };
                draws.push(FieldDraw::Stone {
                    rect: egui::Rect::from_center_size(at, stone_px),
                    ink,
                    chosen: word_chosen,
                    scale,
                    wide,
                    high,
                    face: stone_face,
                    // @aa-sdd L40 aetheris-plan-f-469.001.md FINESSE:f-469
                    seat: word.word.clone(),
                });
                if word_chosen {
                    draws.push(FieldDraw::Select {
                        center: at,
                        rx: stone_px.x / 2.0 + 3.0 * scale,
                        ry: stone_px.y / 2.0 + 3.0 * scale,
                        // The ring stays two screen pixels. The oval follows the stone.
                        // @aa-sdd L40 aetheris-plan-f-468.001.md FINESSE:f-468
                        width: 2.0,
                        color: with_alpha(rgb(SELECT), word_alpha),
                        seat: word.word.clone(),
                    });
                }
                draws.push(FieldDraw::Label {
                    at: lens.map(rect, wx + (wide / 2) as f32 + 4.0, wy + 4.0 - face_layout(units)),
                    text: word.word.clone(),
                    size: screen,
                    seat: word.word.clone(),
                });
            }
        }
    }
    draws
}

/// How far an edge stands off one node, in screen pixels.
/// An intent uses half its diameter, and at least 8, times the geometry scale.
/// A plain oval stands off nothing. A diamond uses the diamond radius. Any other meat stone uses the ellipse radius.
/// `ux` and `uy` are the unit direction in layout space. The lens is not changed.
/// Returns that distance.
fn glyph_rim(lens: &FieldLens, model: &GraphModel, id: &str, ux: f32, uy: f32) -> f32 {
    let scale = geom_of(lens.zoom);
    if model.has_intent(id) {
        return lens.glyph_span(model, id).max(16) as f32 * 0.5 * scale;
    }
    let (wide, high, face) = stone_of(model, id, lens.zoom, lens.close_for.is_some(), lens.page);
    if face == StoneFace::Oval {
        return 0.0;
    }
    let rx = wide as f32 / 2.0;
    let ry = high as f32 / 2.0;
    let layout = if face == StoneFace::Diamond {
        if rx < 0.5 || ry < 0.5 {
            0.0
        } else {
            let span = ux.abs() / rx + uy.abs() / ry;
            if span < 0.001 { 0.0 } else { 1.0 / span }
        }
    } else {
        rim_ellipse(rx, ry, ux, uy)
    };
    layout * scale
}

/// One edge trimmed to the glyph rims, appended as one or more line marks.
/// `from` and `to` are mapped through `lens` and `rect`. A span shorter than 1 pixel appends nothing and returns.
/// The line starts outside the from glyph and stops outside the to glyph. Each rim is half of that id's diameter, and at least 8, times the geometry scale.
/// When `dotted` is set, the trimmed span is split into steps of about 14 pixels, and at least one step. Odd steps are left out. Each even step stores its own fraction along the span.
/// When `dotted` is clear, one line is stored from the near rim to the far rim, with fractions 0 and 1.
/// `ink` is copied. `from_id` and `to_id` are copied. `model` is only read for the diameters. Nothing is painted.
/// There is no returned value.
fn push_link(
    draws: &mut Vec<FieldDraw>,
    lens: &FieldLens,
    rect: egui::Rect,
    model: &GraphModel,
    from_id: &str,
    to_id: &str,
    from: (f32, f32),
    to: (f32, f32),
    ink: [u8; 3],
    dotted: bool,
) {
    let start = lens.map(rect, from.0, from.1);
    let end = lens.map(rect, to.0, to.1);
    let delta = end - start;
    let len = delta.length();
    if len < 1.0 {
        return;
    }
    let ux = delta.x / len;
    let uy = delta.y / len;
    let start_rim = glyph_rim(lens, model, from_id, ux, uy);
    let stop_rim = glyph_rim(lens, model, to_id, ux, uy);
    let near = egui::pos2(start.x + ux * start_rim, start.y + uy * start_rim);
    let far = egui::pos2(end.x - ux * stop_rim, end.y - uy * stop_rim);
    if dotted {
        let span = far - near;
        let steps = (span.length() / 14.0).max(1.0) as i32;
        for step in 0..steps {
            if step % 2 == 1 {
                continue;
            }
            let t0 = step as f32 / steps as f32;
            let t1 = ((step + 1) as f32 / steps as f32).min(1.0);
            draws.push(FieldDraw::Line {
                a: egui::pos2(near.x + span.x * t0, near.y + span.y * t0),
                b: egui::pos2(near.x + span.x * t1, near.y + span.y * t1),
                ink,
                from_id: from_id.to_string(),
                to_id: to_id.to_string(),
                t_a: t0,
                t_b: t1,
            });
        }
        return;
    }
    draws.push(FieldDraw::Line {
        a: near,
        b: far,
        ink,
        from_id: from_id.to_string(),
        to_id: to_id.to_string(),
        t_a: 0.0,
        t_b: 1.0,
    });
}

/// A lane plate split into its view, its held seats, and the marks to paint.
/// `draws` is walked in order. A view mark replaces the rectangle and the clip and marks the plate as gathered. A held mark replaces the seat list and the close list. Every other mark is kept.
/// When no view mark is present, `fallback_rect` and `fallback_clip` stay, and the gathered flag stays false. When no held mark is present, the seat list and the close list stay empty.
/// The fallback rectangles are not written.
/// Returns the rectangle, the clip, the paint marks, the gathered flag, the seats, and the close rows.
fn split_view(
    draws: Vec<FieldDraw>,
    fallback_rect: egui::Rect,
    fallback_clip: egui::Rect,
) -> (egui::Rect, egui::Rect, Vec<FieldDraw>, bool, Vec<Seat>, Vec<CloseSnap>) {
    let mut rect = fallback_rect;
    let mut clip = fallback_clip;
    let mut gathered = false;
    let mut seats = Vec::new();
    let mut close = Vec::new();
    let mut out = Vec::new();
    for draw in draws {
        match draw {
            FieldDraw::View { rect: next, clip: next_clip } => {
                rect = next;
                clip = next_clip;
                gathered = true;
            }
            FieldDraw::Held { seats: next, close: next_close } => {
                seats = next;
                close = next_close;
            }
            other => out.push(other),
        }
    }
    (rect, clip, out, gathered, seats, close)
}

/// The gathered place of one id. The close row wins.
/// `close` is searched for `id`. A match returns that x and y.
/// Otherwise `seats` is searched, and the first match is returned.
/// Neither list is changed.
/// Returns that place, or none when `id` is in neither list.
fn held_place(id: &str, seats: &[Seat], close: &[CloseSnap]) -> Option<(i32, i32)> {
    if let Some(node) = close.iter().find(|node| node.id == id) {
        return Some((node.x, node.y));
    }
    seats.iter().find(|seat| seat.id == id).map(|seat| (seat.x, seat.y))
}

/// The origin shift plus the seat shift. `t` is 0 on `from` and 1 on `to`.
/// `seat_at` is called for `from`. It is called for `to` unless `to` is empty, in which case the far shift is zero.
/// The result is `origin`, plus the from shift times 1 minus `t`, plus the to shift times `t`.
/// `origin` is not written. Nothing is painted.
/// Returns that screen shift.
fn along<F: Fn(&str) -> egui::Vec2>(origin: egui::Vec2, from: &str, to: &str, t: f32, seat_at: &F) -> egui::Vec2 {
    let start = seat_at(from);
    let end = if to.is_empty() { egui::Vec2::ZERO } else { seat_at(to) };
    origin + start * (1.0 - t) + end * t
}

/// The screen box of one mark after the origin shift and the seat shift.
/// A view mark and a held-seat mark return none.
/// A line shifts each end by the fraction stored on that end, using `seat_at` for the from id and the to id, then expands the box by 2.
/// A ring, a selection oval, a slash, a stone, and a label shift by the seat alone. An empty far id keeps the far shift at zero. The label width is its character count, and at least 1, times its size.
/// `draw` is not changed. Nothing is painted.
/// Returns that box, or none for a view or a held mark.
fn draw_bounds<F: Fn(&str) -> egui::Vec2>(draw: &FieldDraw, origin: egui::Vec2, seat_at: &F) -> Option<egui::Rect> {
    match draw {
        FieldDraw::View { .. } | FieldDraw::Held { .. } => None,
        FieldDraw::Line { a, b, from_id, to_id, t_a, t_b, .. } => {
            let left = along(origin, from_id, to_id, *t_a, seat_at);
            let right = along(origin, from_id, to_id, *t_b, seat_at);
            Some(egui::Rect::from_two_pos(*a + left, *b + right).expand(2.0))
        }
        FieldDraw::Ring { left, top, d, seat, .. } => {
            let delta = along(origin, seat, "", 0.0, seat_at);
            Some(egui::Rect::from_min_size(egui::pos2(*left, *top) + delta, egui::vec2(*d, *d)))
        }
        FieldDraw::Select { center, rx, ry, seat, .. } => {
            let delta = along(origin, seat, "", 0.0, seat_at);
            Some(egui::Rect::from_center_size(*center + delta, egui::vec2(*rx * 2.0, *ry * 2.0)))
        }
        FieldDraw::Slash { center, w, h, seat, .. } => {
            let delta = along(origin, seat, "", 0.0, seat_at);
            Some(egui::Rect::from_center_size(*center + delta, egui::vec2(*w, *h)))
        }
        FieldDraw::Stone { rect, seat, .. } => {
            let delta = along(origin, seat, "", 0.0, seat_at);
            Some(egui::Rect::from_min_max(rect.min + delta, rect.max + delta))
        }
        FieldDraw::Label { at, text, size, seat } => {
            let delta = along(origin, seat, "", 0.0, seat_at);
            let wide = text.chars().count().max(1) as f32 * *size;
            Some(egui::Rect::from_min_size(*at + delta, egui::vec2(wide, *size)))
        }
    }
}

/// The field marks painted where they were gathered.
/// `draws` is emitted with a zero origin, an empty clip, no portal filter, and a zero seat shift. Every mark is visited.
/// `draws` is not changed. There is no returned value.
fn emit_field(painter: &egui::Painter, draws: &[FieldDraw]) {
    emit_moved(painter, draws, egui::Vec2::ZERO, egui::Rect::ZERO, false, &|_| egui::Vec2::ZERO);
}

/// The field marks painted with an origin shift and a per-seat shift.
/// Each mark in `draws` is visited in order. When `filter` is set, a mark whose shifted box misses `clip` is left out. A view mark and a held mark have no box, so a filter skips them.
/// A view mark and a held mark paint nothing. A line is stroked two pixels wide, with each end shifted by its fraction. A ring, a selection oval, a slash, a stone, and a label are painted at the seat shift. `seat_at` supplies that shift. An empty far id keeps the far shift at zero.
/// `origin` is added to every shift. `painter` receives the shapes. `draws` is not changed.
/// There is no returned value.
fn emit_moved<F: Fn(&str) -> egui::Vec2>(
    painter: &egui::Painter,
    draws: &[FieldDraw],
    origin: egui::Vec2,
    clip: egui::Rect,
    filter: bool,
    seat_at: &F,
) {
    for draw in draws {
        if filter {
            let Some(bounds) = draw_bounds(draw, origin, seat_at) else {
                continue;
            };
            if !portal_holds(clip, bounds) {
                continue;
            }
        }
        match draw {
            FieldDraw::View { .. } | FieldDraw::Held { .. } => {}
            FieldDraw::Line { a, b, ink, from_id, to_id, t_a, t_b } => {
                let left = along(origin, from_id, to_id, *t_a, seat_at);
                let right = along(origin, from_id, to_id, *t_b, seat_at);
                painter.line_segment([*a + left, *b + right], egui::Stroke::new(2.0, rgb(*ink)));
            }
            FieldDraw::Ring { left, top, d, scale, ink, chosen, pinned, alpha, seat } => {
                let at = egui::pos2(*left, *top) + along(origin, seat, "", 0.0, seat_at);
                paint_ring(painter, at.x, at.y, *d, *scale, *ink, *chosen, *pinned, *alpha);
            }
            FieldDraw::Select { center, rx, ry, width, color, seat } => {
                painter.add(egui::epaint::EllipseShape::stroke(
                    *center + along(origin, seat, "", 0.0, seat_at),
                    egui::vec2(*rx, *ry),
                    egui::Stroke::new(*width, *color),
                ));
            }
            FieldDraw::Slash { center, w, h, scale, seat } => {
                paint_slash(painter, *center + along(origin, seat, "", 0.0, seat_at), *w, *h, *scale);
            }
            FieldDraw::Stone { rect, ink, chosen, scale, wide, high, face, seat } => {
                let delta = along(origin, seat, "", 0.0, seat_at);
                let moved = egui::Rect::from_min_max(rect.min + delta, rect.max + delta);
                paint_stone(painter, moved, *ink, *chosen, *scale, *wide, *high, *face);
            }
            FieldDraw::Label { at, text, size, seat } => {
                painter.text(
                    *at + along(origin, seat, "", 0.0, seat_at),
                    egui::Align2::LEFT_TOP,
                    text,
                    egui::FontId::proportional(*size),
                    rgb(LETTER),
                );
            }
        }
    }
}

/// One measure the picture lane runs. The stamp drops a stale map.
pub(crate) struct PictureJob {
    pub epoch: u64,
    pub stamp: u64,
    pub model: std::sync::Arc<GraphModel>,
    pub field: Option<FieldAsk>,
}

pub(crate) struct PictureNote {
    pub epoch: u64,
    pub stamp: u64,
    pub reach: std::collections::HashMap<String, i32>,
    pub field: Option<(u64, Vec<FieldDraw>)>,
    pub hits: Vec<HitMark>,
    pub hit_edges: Vec<HitEdge>,
    pub hit_ready: bool,
}

pub(crate) struct PictureLane {
    pub jobs: std::sync::mpsc::Sender<PictureJob>,
    pub notes: std::sync::mpsc::Receiver<PictureNote>,
}

/// The picture thread gathers. The egui thread reads the posted map.
/// A job channel and a note channel are created. A thread named aetheris-picture is started on the job receiver and the note sender. The join handle is dropped.
/// Nothing is painted on this thread.
/// Returns the job sender and the note receiver.
pub(crate) fn spawn_picture() -> PictureLane {
    let (jobs_tx, jobs_rx) = std::sync::mpsc::channel();
    let (notes_tx, notes_rx) = std::sync::mpsc::channel();
    let _ = std::thread::Builder::new()
        .name("aetheris-picture".to_string())
        .spawn(move || picture_worker(jobs_rx, notes_tx));
    PictureLane {
        jobs: jobs_tx,
        notes: notes_rx,
    }
}

/// The picture thread. It gathers reach, field marks, and hit lists, then posts one note.
/// `jobs` blocks for the next job. Every job already waiting is then drained, and only the newest is kept. An older job is not gathered.
/// The reach map stores a gathered count for each intent id on that job's model.
/// When the job carries a field ask, the field is gathered through the ask's lens, on the clip expanded by one viewport. The ask's seats and close rows are inserted as a held mark, and the ask's rectangle and clip are inserted as a view mark, both at the front. The pair keeps the ask's stamp.
/// When the job carries a field ask, the hit list is gathered and marked ready. A job with no field ask posts empty hit lists and leaves the hit post clear.
/// The note copies the job epoch and stamp, the reach map, the field pair, and the hit lists. A failed send is ignored. The loop waits for the next job.
/// A closed job channel ends the thread. The UI is not touched. There is no returned value.
fn picture_worker(
    jobs: std::sync::mpsc::Receiver<PictureJob>,
    notes: std::sync::mpsc::Sender<PictureNote>,
) {
    while let Ok(mut job) = jobs.recv() {
        loop {
            match jobs.try_recv() {
                Ok(newer) => job = newer,
                Err(_) => break,
            }
        }
        let mut reach = std::collections::HashMap::new();
        for id in job.model.intent_ids() {
            reach.insert(id.clone(), crate::graph::layout::gather(&job.model, &id));
        }
        let field = job.field.as_ref().map(|ask| {
            let mut draws = gather_field(
                &ask.lens,
                ask.rect,
                expand_clip(ask.clip),
                &job.model,
                &ask.seats,
                &ask.picked,
            );
            let close = ask
                .lens
                .close
                .iter()
                .map(|node| CloseSnap {
                    id: node.id.clone(),
                    x: node.x,
                    y: node.y,
                    held: node.held,
                })
                .collect();
            draws.insert(
                0,
                FieldDraw::Held {
                    seats: ask.seats.clone(),
                    close,
                },
            );
            draws.insert(0, FieldDraw::View { rect: ask.rect, clip: ask.clip });
            (ask.stamp, draws)
        });
        let (hits, hit_edges, hit_ready) = match job.field.as_ref() {
            Some(ask) => {
                let (hits, edges) = gather_hits(&ask.lens, &job.model, &ask.seats, &ask.picked);
                (hits, edges, true)
            }
            None => (Vec::new(), Vec::new(), false),
        };
        let _ = notes.send(PictureNote {
            epoch: job.epoch,
            stamp: job.stamp,
            reach,
            field,
            hits,
            hit_edges,
            hit_ready,
        });
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The UI lane reads a posted diameter and does not gather. Off the UI lane, a missing reach gathers.
    /// A guard is armed so a drop clears the UI flag. The UI flag is set. A model named span gains house and bird, and a support edge each way.
    /// Before any reach is stored, the diameter of house is the intent diameter of 0.
    /// A reach of 1 for house is stored with stamp 7. House then uses the intent diameter of 1. Bird, still missing from the map, stays at the intent diameter of 0. The reach stamp reads 7.
    /// The UI flag is cleared. Bird's diameter is then the intent diameter of 1, which is the gather path.
    /// The picture's zoom and seats are not the subject. The UI flag is left clear.
    /// It takes no parameters. There is no returned value.
    #[test]
    fn the_ui_lane_reads_the_posted_span() {
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let mut picture = GraphPicture::default();
        let mut model = GraphModel::new("span");
        model.add_intent("house");
        model.add_intent("bird");
        model.add_edge("house", "supports", "bird");
        model.add_edge("bird", "supports", "house");
        assert_eq!(picture.diameter_of(&model, "house"), intent_diameter(0));
        let mut reach = std::collections::HashMap::new();
        reach.insert("house".to_string(), 1);
        picture.store_reach(reach, 7);
        assert_eq!(picture.diameter_of(&model, "house"), intent_diameter(1));
        assert_eq!(picture.diameter_of(&model, "bird"), intent_diameter(0));
        assert_eq!(picture.reach_stamp(), 7);
        crate::lane::set_ui(false);
        assert_eq!(picture.diameter_of(&model, "bird"), intent_diameter(1));
    }

    /// A hit reads the posted list. An empty post does not fall through to a walk while the UI lane is on.
    /// A guard clears the UI flag on the way out. The UI flag is set. Field deferral is armed.
    /// One intent mark named house is posted at 0, 0 with reach 20, and the edge list is empty. The model has no intents.
    /// The pointer at 97.5, 52.5 on a canvas from the origin names house. At 20 points that point is layout 40, -20, on the posted name and outside the glyph reach.
    /// An empty hit list is then posted. A model that does contain house, seated at 0, 0, is asked at the same pointer. The tip is none, so the empty post is a real post and the model is not walked.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_hit_reads_the_posted_list() {
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let mut picture = GraphPicture::default();
        picture.arm_field(true);
        picture.store_hits(
            vec![HitMark {
                id: "house".to_string(),
                x: 0.0,
                y: 0.0,
                reach: 20.0,
                meat: false,
                wide: 0,
                high: 0,
            }],
            Vec::new(),
        );
        let model = GraphModel::new("hit");
        assert_eq!(model.intent_count(), 0);
        let rect = egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(800.0, 600.0));
        let pos = egui::pos2(97.5, 52.5);
        assert_eq!(picture.node_tip(rect, pos, &model, &[]).as_deref(), Some("house"));
        picture.store_hits(Vec::new(), Vec::new());
        let mut housed = GraphModel::new("hit");
        housed.add_intent("house");
        let seats = vec![Seat {
            id: "house".to_string(),
            x: 0,
            y: 0,
        }];
        assert!(picture.node_tip(rect, pos, &housed, &seats).is_none());
    }

    /// The selection ring stays two screen pixels when the zoom grows.
    /// A model gains the intent house, seated at 0, 0, and picked. A lens at zoom 400, with no pan, no shift, and no close ring, gathers the field on a wide rectangle.
    /// The selection mark's width is 2. The letter scale at 400 is above 1, so the width did not grow with the zoom.
    /// The model is not changed. It takes no parameters. There is no returned value.
    #[test]
    fn the_selection_ring_stays_two_screen_pixels() {
        let mut model = GraphModel::new("ring");
        model.add_intent("house");
        let seats = vec![Seat {
            id: "house".to_string(),
            x: 0,
            y: 0,
        }];
        let picked = vec!["house".to_string()];
        let rect = egui::Rect::from_min_max(egui::pos2(-8000.0, -8000.0), egui::pos2(8000.0, 8000.0));
        let lens = FieldLens {
            zoom: 400,
            type_points: 20,
            pan_x: 0,
            pan_y: 0,
            shift_x: 0,
            shift_y: 0,
            reach: std::collections::HashMap::new(),
            close_for: None,
            page: 12,
            close: Vec::new(),
            as_ui: false,
        };
        let draws = gather_field(&lens, rect, rect, &model, &seats, &picked);
        let width = draws.iter().find_map(|draw| match draw {
            FieldDraw::Select { width, .. } => Some(*width),
            _ => None,
        });
        assert_eq!(width, Some(2.0));
        assert!(scale_of(400) > 1.0);
    }

    /// A picked meat word wears a selection ring two screen pixels wide.
    /// House holds the meat word bird. Bird is picked. A lens at zoom 400 gathers the field on a wide rectangle.
    /// The selection mark for bird has width 2, and the stone is chosen. House has no selection mark.
    /// An empty pick adds no selection mark for bird, and the stone is not chosen.
    /// The same mark at zoom 100 still has width 2.
    /// The model is not changed. It takes no parameters. There is no returned value.
    #[test]
    fn a_picked_meat_word_wears_a_selection_ring() {
        let mut model = GraphModel::new("ring");
        model.add_intent("house");
        model.add_word("house", "bird");
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "bird".to_string(),
                x: 80,
                y: 40,
            },
        ];
        let rect = egui::Rect::from_min_max(egui::pos2(-8000.0, -8000.0), egui::pos2(8000.0, 8000.0));
        let lens = |zoom| FieldLens {
            zoom,
            type_points: 20,
            pan_x: 0,
            pan_y: 0,
            shift_x: 0,
            shift_y: 0,
            reach: std::collections::HashMap::new(),
            close_for: None,
            page: 12,
            close: Vec::new(),
            as_ui: false,
        };
        let picked = vec!["bird".to_string()];
        let draws = gather_field(&lens(400), rect, rect, &model, &seats, &picked);
        let width = draws.iter().find_map(|draw| match draw {
            FieldDraw::Select { width, seat, .. } if seat == "bird" => Some(*width),
            _ => None,
        });
        let house = draws.iter().any(|draw| matches!(draw, FieldDraw::Select { seat, .. } if seat == "house"));
        let chosen = draws.iter().any(|draw| {
            matches!(draw, FieldDraw::Stone { chosen: true, seat, .. } if seat == "bird")
        });
        assert_eq!(width, Some(2.0));
        assert!(!house, "the parent intent wore the meat ring");
        assert!(chosen, "the picked stone stayed plain");
        assert!(scale_of(400) > 1.0);
        let quiet = gather_field(&lens(400), rect, rect, &model, &seats, &[]);
        let bare = quiet.iter().any(|draw| matches!(draw, FieldDraw::Select { seat, .. } if seat == "bird"));
        let plain = quiet.iter().any(|draw| {
            matches!(draw, FieldDraw::Stone { chosen: false, seat, .. } if seat == "bird")
        });
        assert!(!bare, "an unpicked meat word wore a ring");
        assert!(plain, "an unpicked stone looked chosen");
        let near = gather_field(&lens(100), rect, rect, &model, &seats, &picked);
        let near_width = near.iter().find_map(|draw| match draw {
            FieldDraw::Select { width, seat, .. } if seat == "bird" => Some(*width),
            _ => None,
        });
        assert_eq!(near_width, Some(2.0));
    }

    /// The palette size is read from the graph key, clamped, and then colors wrap.
    /// A palette size of 40 is read as 40. A document with no palette size is read as 100. A size of 0 is read as 1. A size of 250 is read as 100. A document that does not parse is read as 100.
    /// One hundred generated colors at span 100 are all distinct. Index 0 and index 100 are `#6B93FF`. Index 6 is not `#6B93FF` and is not `#73AEFF`.
    /// Forty intents are colored from index -1 at span 100. The first is the first ring color. The seventh is the generated sixth slot. The mood aim warm stays uncolored. The cursor ends at 39.
    /// A later model with one intent continues at that cursor and stores the color of slot 40. The cursor ends at 40.
    /// A wrap from 99 colors the first intent with the first ring color and the second with the second slot. The cursor ends at 1.
    /// The bundled file is not written. It takes no parameters. There is no returned value.
    #[test]
    fn the_palette_rotates_past_a_handful() {
        assert_eq!(palette_span_of("casserole:\n  graph:\n    palette-size: 40\n"), 40);
        assert_eq!(palette_span_of("casserole:\n  pool:\n    cap: 4\n"), 100);
        assert_eq!(palette_span_of("casserole:\n  graph:\n    palette-size: 0\n"), 1);
        assert_eq!(palette_span_of("casserole:\n  graph:\n    palette-size: 250\n"), 100);
        assert_eq!(palette_span_of("nope"), 100);
        let mut seen = std::collections::HashSet::new();
        for index in 0..100 {
            seen.insert(palette_hex(index, 100));
        }
        assert_eq!(seen.len(), 100);
        assert_eq!(palette_hex(0, 100), "#6B93FF");
        assert_eq!(palette_hex(100, 100), "#6B93FF");
        assert_ne!(palette_hex(6, 100), "#6B93FF");
        assert_ne!(palette_hex(6, 100), "#73AEFF");
        let mut model = GraphModel::new("");
        for index in 0..40 {
            model.add_intent(&format!("n{index:02}"));
        }
        model.seat_mood(&["warm".to_string()], true, "warm");
        let last = seal_palette(&mut model, -1, 100);
        let sixth = palette_hex(6, 100);
        let lane_ink = palette_hex(40, 100);
        let bird_ink = palette_hex(1, 100);
        assert_eq!(model.color("n00"), Some("#6B93FF"));
        assert_eq!(model.color("n06"), Some(sixth.as_str()));
        assert_eq!(model.color("warm"), None);
        assert_eq!(last, 39);
        let mut later = GraphModel::new("");
        later.add_intent("lane");
        let continued = seal_palette(&mut later, last, 100);
        assert_eq!(later.color("lane"), Some(lane_ink.as_str()));
        assert_eq!(continued, 40);
        let mut wrap = GraphModel::new("");
        wrap.add_intent("house");
        wrap.add_intent("bird");
        let end = seal_palette(&mut wrap, 99, 100);
        assert_eq!(wrap.color("house"), Some("#6B93FF"));
        assert_eq!(wrap.color("bird"), Some(bird_ink.as_str()));
        assert_eq!(end, 1);
    }

    /// Integer layout conversion drops the remainder.
    /// A pixel of 150 at zoom 100 lays to 400. A pixel of 50 at zoom 200 lays to 66. A pixel of 3 at zoom 400 lays to 2.
    /// No picture is stored. It takes no parameters. There is no returned value.
    #[test]
    fn pt16_laid_truncates() {
        assert_eq!(laid(150, 100), 400);
        assert_eq!(laid(50, 200), 66);
        assert_eq!(laid(3, 400), 2);
    }

    /// Displayed 100 is the old letter fifty. The basis is 200.
    /// The letter scale at 100 is a half. At 200 it is 1. At 50 it is a quarter.
    /// No picture is stored. It takes no parameters. There is no returned value.
    #[test]
    fn displayed_hundred_is_the_old_fifty() {
        assert!((scale_of(100) - 0.5).abs() < 0.001);
        assert!((scale_of(200) - 1.0).abs() < 0.001);
        assert!((scale_of(50) - 0.25).abs() < 0.001);
    }

    /// Stones, rings, and seats at displayed 100 match the size the dial used to call 75.
    /// Letters paint at half the prior hundred face.
    /// The geometry scale at 100 matches the letter scale at 75, and it is 0.375. Doubling the zoom doubles the geometry scale.
    /// A model with house and the meat word bird is gathered at zoom 100 on a wide rectangle. Page 12 paints the stone as the Java circle, 50 layout units, times that geometry scale. The ring diameter is the intent diameter of 0 times that scale. House and bird both paint at 15 points.
    /// The model is not recolored. It takes no parameters. There is no returned value.
    #[test]
    fn the_hundred_view_paints_geometry_at_the_old_seventy_five() {
        assert!((geom_of(100) - scale_of(75)).abs() < 0.001);
        assert!((geom_of(100) - 0.375).abs() < 0.001);
        assert!((geom_of(200) / geom_of(100) - 2.0).abs() < 0.001);
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_word("house", "bird"));
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "bird".to_string(),
                x: 80,
                y: 40,
            },
        ];
        let rect = egui::Rect::from_min_max(egui::pos2(-8000.0, -8000.0), egui::pos2(8000.0, 8000.0));
        let lens = FieldLens {
            zoom: 100,
            type_points: 20,
            pan_x: 0,
            pan_y: 0,
            shift_x: 0,
            shift_y: 0,
            reach: std::collections::HashMap::new(),
            close_for: None,
            page: 12,
            close: Vec::new(),
            as_ui: false,
        };
        let draws = gather_field(&lens, rect, rect, &model, &seats, &[]);
        let stone = draws.iter().find_map(|draw| match draw {
            FieldDraw::Stone { rect, .. } => Some(rect.width()),
            _ => None,
        });
        let ring = draws.iter().find_map(|draw| match draw {
            FieldDraw::Ring { d, .. } => Some(*d),
            _ => None,
        });
        let intent = draws.iter().find_map(|draw| match draw {
            FieldDraw::Label { text, size, .. } if text == "house" => Some(*size),
            _ => None,
        });
        let meat = draws.iter().find_map(|draw| match draw {
            FieldDraw::Label { text, size, .. } if text == "bird" => Some(*size),
            _ => None,
        });
        let (span, _) = meat_span(100, false, 12);
        assert_eq!(span, 50);
        assert!((stone.expect("stone") - span as f32 * geom_of(100)).abs() < 0.01);
        assert!((ring.expect("ring") - intent_diameter(0) as f32 * geom_of(100)).abs() < 0.01);
        assert!((intent.expect("intent") - 15.0).abs() < 0.01);
        assert!((meat.expect("meat") - 15.0).abs() < 0.01);
    }

    /// The closer picture paints a meat word as a round rectangle. The wide picture on page 12 paints a disc.
    /// At zoom 100 the closer span is 88 by 50. The wide span on page 12 is 50 by 50. Page 1 is the chip, 88 by 50. Zoom 200 keeps the chip at 44 by 25.
    /// A closer gather is wider than it is tall. A wide gather on page 12 is square, and the width is 50 times the geometry scale.
    /// Painting the round stone and the disc each emits a gradient mesh. The disc also emits a lip arc.
    /// The model is not changed. It takes no parameters. There is no returned value.
    #[test]
    fn a_closer_meat_word_wears_the_round_stone() {
        assert_eq!(legible_floor(100), 64);
        assert_eq!(meat_span(100, true, 12), (88, 50));
        assert_eq!(meat_span(100, false, 12), (50, 50));
        assert_eq!(meat_span(100, false, 1), (88, 50));
        assert_eq!(meat_span(200, true, 12), (44, 25));
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_word("house", "bird"));
        let seats = vec![
            Seat { id: "house".to_string(), x: 0, y: 0 },
            Seat { id: "bird".to_string(), x: 80, y: 40 },
        ];
        let rect = egui::Rect::from_min_max(egui::pos2(-8000.0, -8000.0), egui::pos2(8000.0, 8000.0));
        let lens = |focused: bool| FieldLens {
            zoom: 100,
            type_points: 20,
            page: 12,
            pan_x: 0,
            pan_y: 0,
            shift_x: 0,
            shift_y: 0,
            reach: std::collections::HashMap::new(),
            close_for: if focused { Some("house".to_string()) } else { None },
            close: Vec::new(),
            as_ui: false,
        };
        let stone_of_draw = |draws: &[FieldDraw]| {
            draws.iter().find_map(|draw| match draw {
                FieldDraw::Stone { rect, face, .. } => Some((rect.width(), rect.height(), *face)),
                _ => None,
            })
        };
        let (wide, high, face) = stone_of_draw(&gather_field(&lens(true), rect, rect, &model, &seats, &[])).expect("round");
        assert!(wide > high, "closer stone {wide} by {high}");
        assert_eq!(face, StoneFace::Round);
        assert!((wide - 88.0 * geom_of(100)).abs() < 0.01);
        assert!((high - 50.0 * geom_of(100)).abs() < 0.01);
        let (disc_w, disc_h, disc_face) = stone_of_draw(&gather_field(&lens(false), rect, rect, &model, &seats, &[])).expect("disc");
        assert!((disc_w - disc_h).abs() < 0.01);
        assert_eq!(disc_face, StoneFace::Disc);
        assert!((disc_w - 50.0 * geom_of(100)).abs() < 0.01);
        let round_shapes = paint_one_stone(88, 50, StoneFace::Round);
        let disc_shapes = paint_one_stone(50, 50, StoneFace::Disc);
        assert!(shape_count(&round_shapes, true) > 0, "the round stone had no gradient");
        assert!(shape_count(&disc_shapes, true) > 0, "the disc had no gradient");
        assert!(shape_count(&disc_shapes, false) > 0, "the disc had no lip");
    }

    /// One stone painted on an empty panel.
    /// `wide` and `high` are the layout span at zoom 100. `face` selects the glyph.
    /// The screen rectangle is that span times the geometry scale. The ink is the first ring color.
    /// Returns the painted shapes.
    fn paint_one_stone(wide: i32, high: i32, face: StoneFace) -> Vec<egui::epaint::ClippedShape> {
        let ctx = egui::Context::default();
        let geom = geom_of(100);
        let rect = egui::Rect::from_center_size(
            egui::pos2(200.0, 200.0),
            egui::vec2(wide as f32 * geom, high as f32 * geom),
        );
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_max(egui::pos2(0.0, 0.0), egui::pos2(800.0, 600.0))),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    paint_stone(ui.painter(), rect, [0x6B, 0x93, 0xFF], false, geom, wide, high, face);
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
    }

    /// A count of meshes when `mesh` is set, and of stroked paths otherwise.
    /// A vector shape walks each child. `shapes` is not changed.
    /// Returns that count.
    fn shape_count(shapes: &[egui::epaint::ClippedShape], mesh: bool) -> i32 {
        let mut found = 0;
        for clipped in shapes {
            tally_shape(&clipped.shape, mesh, &mut found);
        }
        found
    }

    /// One shape added into `found`.
    /// A mesh counts when `mesh` is set. A path counts when `mesh` is clear. A vector shape walks each child.
    /// There is no returned value.
    fn tally_shape(shape: &egui::Shape, mesh: bool, found: &mut i32) {
        match shape {
            egui::Shape::Mesh(_) if mesh => *found += 1,
            egui::Shape::Path(_) if !mesh => *found += 1,
            egui::Shape::Vec(list) => {
                for child in list {
                    tally_shape(child, mesh, found);
                }
            }
            _ => {}
        }
    }

    /// The slash pad and the slash thickness stay on their floors, then grow with the span.
    /// A span of 12 pads to 6. A span of 60 pads to 10 and thickens to 7.
    /// No glyph is painted. It takes no parameters. There is no returned value.
    #[test]
    fn pt15_slash_pad_and_shadow_rule() {
        assert_eq!(slash_pad(12), 6);
        assert_eq!(slash_pad(60), 10);
        assert_eq!(slash_thick(60), 7);
    }

    /// A count of line segments in one shape that wear `ink`.
    /// A line segment whose stroke color is `ink` adds one to `found`. A vector shape walks each child. Any other shape is left uncounted.
    /// `shape` is not changed.
    /// There is no returned value. `found` holds the count.
    fn count_lines(shape: &egui::Shape, ink: egui::Color32, found: &mut i32) {
        match shape {
            egui::Shape::LineSegment { stroke, .. } if stroke.color == ink => *found += 1,
            egui::Shape::Vec(list) => {
                for child in list {
                    count_lines(child, ink, found);
                }
            }
            _ => {}
        }
    }

    /// A graph edge is one plain stroke. It does not grow a head.
    /// The arrow query is false. A model with house and lane, and a supports edge, is fitted and shown once.
    /// The support green is counted in the painted shapes. The count is 1.
    /// The model is not recolored. It takes no parameters. There is no returned value.
    #[test]
    fn an_edge_is_a_plain_stroke() {
        assert!(!edge_wears_an_arrow());
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_intent("lane"));
        assert!(model.add_edge("house", "supports", "lane"));
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "lane".to_string(),
                x: 220,
                y: 0,
            },
        ];
        let ctx = egui::Context::default();
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(900.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    let _ = picture.ui(ui, &model, &seats, &[]);
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        let ink = rgb([0x3D, 0xDC, 0x97]);
        let mut lines = 0;
        for clipped in &shapes {
            count_lines(&clipped.shape, ink, &mut lines);
        }
        assert_eq!(lines, 1, "the support edge grew a head");
    }

    /// The egui thread paints the field. A plate image is not the field.
    /// The test opens no socket and calls no model.
    /// A guard clears the UI flag on the way out. The UI flag is set and checked.
    /// A model with house, lane, and a supports edge is fitted and shown on the UI thread. The thread is still the UI thread during the show.
    /// The support green is counted once in the painted shapes.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn the_egui_thread_paints_the_field() {
        // @aa-sdd L40 aetheris-plan-f-394.001.md FINESSE:f-394
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        assert!(crate::lane::on_ui());
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_intent("lane"));
        assert!(model.add_edge("house", "supports", "lane"));
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "lane".to_string(),
                x: 220,
                y: 0,
            },
        ];
        let ctx = egui::Context::default();
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(900.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    assert!(crate::lane::on_ui());
                    let _ = picture.ui(ui, &model, &seats, &[]);
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        let ink = rgb([0x3D, 0xDC, 0x97]);
        let mut lines = 0;
        for clipped in &shapes {
            count_lines(&clipped.shape, ink, &mut lines);
        }
        assert_eq!(lines, 1);
        crate::lane::set_ui(false);
    }

    /// The quiet show paints the keep. A changed seat walks once more.
    /// The test opens no socket and calls no model.
    /// A guard clears the UI flag on the way out. The UI flag is set.
    /// A model with house, lane, and a supports edge is fitted. The first show walks once and paints one support stroke. The second show, with the same seats, does not walk again and still paints that stroke.
    /// Lane's x moves to 260 and the canvas is fitted again. The third show walks once more. The fourth show keeps that walk count.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn the_quiet_show_paints_the_keep() {
        // @aa-sdd L40 aetheris-plan-f-395.001.md FINESSE:f-395
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_intent("lane"));
        assert!(model.add_edge("house", "supports", "lane"));
        let mut seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "lane".to_string(),
                x: 220,
                y: 0,
            },
        ];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let ink = rgb([0x3D, 0xDC, 0x97]);
        let first = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 1);
        assert_eq!(count_ink(&first, ink), 1);
        let second = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 1);
        assert_eq!(count_ink(&second, ink), 1);
        seats[1].x = 260;
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let third = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 2);
        assert_eq!(count_ink(&third, ink), 1);
        let fourth = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 2);
        assert_eq!(count_ink(&fourth, ink), 1);
        crate::lane::set_ui(false);
    }

    /// A stamp miss paints the last plate. The walk waits until a plate is stored.
    /// The test opens no socket and no window.
    /// A guard clears the UI flag on the way out. The UI flag is set.
    /// A model with house, lane, and a supports edge is shown once, and the walk count is 1. Field deferral is then armed. Lane moves to x 400 and the canvas is fitted.
    /// The next show still has walk count 1 and still paints the old support stroke. The asked stamp is stored as one support-colored line. The show after that walks once more and paints one stroke of that ink.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_stamp_miss_paints_the_last_plate() {
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_intent("lane"));
        assert!(model.add_edge("house", "supports", "lane"));
        let mut seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "lane".to_string(),
                x: 220,
                y: 0,
            },
        ];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let ink = rgb([0x3D, 0xDC, 0x97]);
        let first = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 1);
        assert_eq!(count_ink(&first, ink), 1);
        picture.arm_field(true);
        seats[1].x = 400;
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let second = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 1);
        assert_eq!(count_ink(&second, ink), 1);
        let stamp = picture.field_asked;
        picture.store_field(
            stamp,
            vec![FieldDraw::Line {
                a: egui::pos2(1.0, 1.0),
                b: egui::pos2(40.0, 1.0),
                ink: [0x3D, 0xDC, 0x97],
                from_id: String::new(),
                to_id: String::new(),
                t_a: 0.0,
                t_b: 1.0,
            }],
        );
        let third = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 2);
        assert_eq!(count_ink(&third, ink), 1);
        crate::lane::set_ui(false);
    }

    /// A rect shift with the same field sets no field ask.
    /// Crossing the margin asks once. The next pixel inside that ask does not ask again.
    /// The test opens no socket and no window.
    /// A guard clears the UI flag on the way out. The UI flag is set. A scrolled field is armed for deferral.
    /// The first show asks. That ask is gathered, stored with its view, and the next show settles with no new ask. The walk count and the keep origin are remembered.
    /// A 40-pixel scroll moves the keep origin up and posts no ask. The field is not waiting. The walk count stays.
    /// A scroll past the clip height plus 80 posts one ask. Twelve pixels farther, still inside that ask, posts none. The field is not waiting.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_rect_shift_sets_no_field_ask() {
        // @aa-sdd L40 aetheris-plan-f-429.001.md FINESSE:f-429
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let (mut picture, model, seats) = scrolled_field();
        picture.arm_field(true);
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let ask = picture.take_field_ask().expect("the first show asks");
        let mut draws = gather_field(&ask.lens, ask.rect, expand_clip(ask.clip), &model, &seats, &[]);
        draws.insert(0, FieldDraw::View { rect: ask.rect, clip: ask.clip });
        picture.store_field(ask.stamp, draws);
        let settled = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let walks = picture.paint_walks;
        let origin = picture.keep_at;
        assert!(!settled.is_empty());
        let _ = show_scrolled(&mut picture, &model, &seats, egui::vec2(0.0, 40.0));
        assert!(picture.keep_at.y < origin.y);
        assert!(picture.take_field_ask().is_none());
        assert!(!picture.field_waiting());
        assert_eq!(picture.paint_walks, walks);
        let far = ask.clip.height() + 80.0;
        let _ = show_scrolled(&mut picture, &model, &seats, egui::vec2(0.0, far));
        assert!(picture.take_field_ask().is_some());
        let _ = show_scrolled(&mut picture, &model, &seats, egui::vec2(0.0, far + 12.0));
        assert!(picture.take_field_ask().is_none());
        assert!(!picture.field_waiting());
        crate::lane::set_ui(false);
    }

    /// A seat change still sets a field ask.
    /// The test opens no socket and no window.
    /// A guard clears the UI flag on the way out. The UI flag is set. A scrolled field is armed, shown, stored from its ask, and shown again with no ask waiting.
    /// Lane's x moves to 480 and the canvas is fitted. The next show posts an ask, and the field is waiting.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_seat_change_still_asks() {
        // @aa-sdd L40 aetheris-plan-f-429.001.md FINESSE:f-429
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let (mut picture, model, mut seats) = scrolled_field();
        picture.arm_field(true);
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let ask = picture.take_field_ask().expect("the first show asks");
        let mut draws = gather_field(&ask.lens, ask.rect, expand_clip(ask.clip), &model, &seats, &[]);
        draws.insert(0, FieldDraw::View { rect: ask.rect, clip: ask.clip });
        picture.store_field(ask.stamp, draws);
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        assert!(picture.take_field_ask().is_none());
        seats[1].x = 480;
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        assert!(picture.take_field_ask().is_some());
        assert!(picture.field_waiting());
        crate::lane::set_ui(false);
    }

    /// A glyph that sits in the margin is on the picture after the shift brings it into the portal.
    /// The shift does not ask the lane.
    /// The test opens no socket and no window.
    /// A guard clears the UI flag on the way out. The UI flag is set. A scrolled field is armed and its first ask is taken.
    /// A label barn is stored just below the asked clip. The unshifted show paints barn zero times and posts no ask.
    /// A 48-pixel scroll paints barn once, posts no ask, and the field is not waiting.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_margin_glyph_enters_on_the_shift() {
        // @aa-sdd L40 aetheris-plan-f-429.001.md FINESSE:f-429
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let (mut picture, model, seats) = scrolled_field();
        picture.arm_field(true);
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let ask = picture.take_field_ask().expect("the first show asks");
        let at = egui::pos2(ask.clip.min.x + 36.0, ask.clip.max.y + 12.0);
        picture.store_field(
            ask.stamp,
            vec![
                FieldDraw::View { rect: ask.rect, clip: ask.clip },
                FieldDraw::Label {
                    at,
                    text: "barn".to_string(),
                    size: 16.0,
                    seat: String::new(),
                },
            ],
        );
        let hidden = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        assert_eq!(count_word(&hidden, "barn"), 0);
        assert!(picture.take_field_ask().is_none());
        let shown = show_scrolled(&mut picture, &model, &seats, egui::vec2(0.0, 48.0));
        assert_eq!(count_word(&shown, "barn"), 1);
        assert!(picture.take_field_ask().is_none());
        assert!(!picture.field_waiting());
        crate::lane::set_ui(false);
    }

    /// A fitted picture whose third seat sits far below the viewport.
    /// The model gains house, lane, and south. House and lane sit on the first row. South sits at y 4000.
    /// The picture is fitted to a view of 800 by 600.
    /// The model is not recolored.
    /// Returns that picture, that model, and those seats.
    fn scrolled_field() -> (GraphPicture, GraphModel, Vec<Seat>) {
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_intent("lane"));
        assert!(model.add_intent("south"));
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "lane".to_string(),
                x: 220,
                y: 0,
            },
            Seat {
                id: "south".to_string(),
                x: 0,
                y: 4000,
            },
        ];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        (picture, model, seats)
    }

    /// One show of a picture inside a scroll area.
    /// `picture`, `model`, and `seats` are shown in a central panel. The scroll area uses `offset`, does not auto-shrink, and scrolls both axes. The screen is 900 by 700.
    /// The texture delta is cleared. `picture` may change, because the show runs the canvas.
    /// Returns the painted shapes.
    fn show_scrolled(
        picture: &mut GraphPicture,
        model: &GraphModel,
        seats: &[Seat],
        offset: egui::Vec2,
    ) -> Vec<egui::epaint::ClippedShape> {
        let ctx = egui::Context::default();
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(900.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    egui::ScrollArea::both()
                        .scroll_offset(offset)
                        .auto_shrink([false, false])
                        .show(ui, |ui| {
                            let _ = picture.ui(ui, model, seats, &[]);
                        });
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
    }

    /// A node drag shifts the mark it owns. The lane is not asked.
    /// The release asks once. The shifted mark stays until that plate lands.
    /// The test opens no socket and no window.
    /// A guard clears the UI flag on the way out. The UI flag is set. A meat field is armed, shown, and stored with labels for lane and barn on the gathered seats.
    /// The settled show posts no ask. The drag id is set to lane. Lane and barn both move 40 layout units left. Both labels move by 40 times the geometry scale, and no ask is posted. The field is not waiting and no view ask is open.
    /// The drag id is cleared. The shifted lane label stays. One ask is posted, the field is waiting, and the view ask stays closed.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_drag_shifts_the_mark_it_owns() {
        // @aa-sdd L40 aetheris-plan-f-430.001.md FINESSE:f-430
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let (mut picture, model, mut seats) = meat_field();
        picture.arm_field(true);
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let ask = picture.take_field_ask().expect("the first show asks");
        let lane_at = egui::pos2(ask.clip.min.x + 80.0, ask.clip.min.y + 48.0);
        let barn_at = egui::pos2(ask.clip.min.x + 120.0, ask.clip.min.y + 80.0);
        picture.store_field(
            ask.stamp,
            vec![
                FieldDraw::View { rect: ask.rect, clip: ask.clip },
                FieldDraw::Held {
                    seats: seats.clone(),
                    close: Vec::new(),
                },
                FieldDraw::Label {
                    at: lane_at,
                    text: "lane".to_string(),
                    size: 16.0,
                    seat: "lane".to_string(),
                },
                FieldDraw::Label {
                    at: barn_at,
                    text: "barn".to_string(),
                    size: 16.0,
                    seat: "barn".to_string(),
                },
            ],
        );
        let settled = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let lane_before = word_at(&settled, "lane").expect("lane");
        let barn_before = word_at(&settled, "barn").expect("barn");
        assert!(picture.take_field_ask().is_none());
        picture.drag_id = Some("lane".to_string());
        seat_by(&mut seats, "lane").x -= 40;
        seat_by(&mut seats, "barn").x -= 40;
        let moved = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let expect = -40.0 * geom_of(picture.zoom);
        let lane_delta = word_at(&moved, "lane").expect("lane") - lane_before;
        let barn_delta = word_at(&moved, "barn").expect("barn") - barn_before;
        assert!((lane_delta.x - expect).abs() < 0.6);
        assert!(lane_delta.y.abs() < 0.6);
        assert!((barn_delta.x - expect).abs() < 0.6);
        assert!(barn_delta.y.abs() < 0.6);
        assert!(picture.take_field_ask().is_none());
        assert!(!picture.field_waiting());
        assert!(!picture.view_open);
        picture.drag_id = None;
        let held = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let stayed = word_at(&held, "lane").expect("lane") - lane_before;
        assert!((stayed.x - expect).abs() < 0.6);
        assert!(picture.take_field_ask().is_some());
        assert!(picture.field_waiting());
        assert!(!picture.view_open);
        crate::lane::set_ui(false);
    }

    /// One end of an edge follows the drag. The other end stays.
    /// The test opens no socket and no window.
    /// A guard clears the UI flag on the way out. The UI flag is set. A scrolled field is armed and stored with one line from lane to house.
    /// The drag id is set to lane, and lane moves 40 layout units left. The from end moves by 40 times the geometry scale. The to end stays within the tolerance. No ask is posted, and the field is not waiting.
    /// The model is not recolored. The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_drag_shifts_one_end() {
        // @aa-sdd L40 aetheris-plan-f-430.001.md FINESSE:f-430
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let (mut picture, model, mut seats) = scrolled_field();
        picture.arm_field(true);
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let ask = picture.take_field_ask().expect("the first show asks");
        let ink = [0x11, 0x22, 0x33];
        let from = egui::pos2(ask.clip.min.x + 80.0, ask.clip.min.y + 40.0);
        let to = egui::pos2(ask.clip.min.x + 24.0, ask.clip.min.y + 40.0);
        picture.store_field(
            ask.stamp,
            vec![
                FieldDraw::View { rect: ask.rect, clip: ask.clip },
                FieldDraw::Held {
                    seats: seats.clone(),
                    close: Vec::new(),
                },
                FieldDraw::Line {
                    a: from,
                    b: to,
                    ink,
                    from_id: "lane".to_string(),
                    to_id: "house".to_string(),
                    t_a: 0.0,
                    t_b: 1.0,
                },
            ],
        );
        let settled = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let before = ink_line(&settled, rgb(ink)).expect("edge");
        picture.drag_id = Some("lane".to_string());
        seat_by(&mut seats, "lane").x -= 40;
        let moved = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let after = ink_line(&moved, rgb(ink)).expect("edge");
        let expect = -40.0 * geom_of(picture.zoom);
        assert!((after[0].x - before[0].x - expect).abs() < 0.6);
        assert!((after[0].y - before[0].y).abs() < 0.6);
        assert!((after[1] - before[1]).length() < 0.6);
        assert!(picture.take_field_ask().is_none());
        assert!(!picture.field_waiting());
        crate::lane::set_ui(false);
    }

    /// A drag that leaves the gathered margin asks once. The next pixel does not ask again.
    /// The test opens no socket and no window.
    /// A guard clears the UI flag on the way out. The UI flag is set. A scrolled field is armed, stored with its view and its held seats, and shown with no ask waiting.
    /// The drag id is lane. Lane jumps 20000 layout units to the right. One ask is posted. The field is not waiting, and the view ask is open.
    /// The drag id stays lane. Twelve more units post no ask, and the field is still not waiting.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_drag_past_the_margin_asks_once() {
        // @aa-sdd L40 aetheris-plan-f-430.001.md FINESSE:f-430
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let (mut picture, model, mut seats) = scrolled_field();
        picture.arm_field(true);
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        let ask = picture.take_field_ask().expect("the first show asks");
        picture.store_field(
            ask.stamp,
            vec![
                FieldDraw::View { rect: ask.rect, clip: ask.clip },
                FieldDraw::Held {
                    seats: seats.clone(),
                    close: Vec::new(),
                },
            ],
        );
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        assert!(picture.take_field_ask().is_none());
        picture.drag_id = Some("lane".to_string());
        seat_by(&mut seats, "lane").x += 20_000;
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        assert!(picture.take_field_ask().is_some());
        assert!(!picture.field_waiting());
        assert!(picture.view_open);
        picture.drag_id = Some("lane".to_string());
        seat_by(&mut seats, "lane").x += 12;
        let _ = show_scrolled(&mut picture, &model, &seats, egui::Vec2::ZERO);
        assert!(picture.take_field_ask().is_none());
        assert!(!picture.field_waiting());
        crate::lane::set_ui(false);
    }

    /// A fitted picture with one meat word on lane.
    /// The model gains house and lane, and lane gains the word barn. Barn sits near lane.
    /// The picture is fitted to a view of 800 by 600.
    /// The model is not recolored.
    /// Returns that picture, that model, and those seats.
    fn meat_field() -> (GraphPicture, GraphModel, Vec<Seat>) {
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_intent("lane"));
        assert!(model.add_word("lane", "barn"));
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "lane".to_string(),
                x: 220,
                y: 0,
            },
            Seat {
                id: "barn".to_string(),
                x: 200,
                y: 36,
            },
        ];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        (picture, model, seats)
    }

    /// The mutable seat named `id`.
    /// `seats` is searched for `id`. The first match is returned. A missing id fails the test with that name.
    /// No other seat is written.
    /// Returns that seat.
    fn seat_by<'a>(seats: &'a mut [Seat], id: &str) -> &'a mut Seat {
        seats.iter_mut().find(|seat| seat.id == id).expect(id)
    }

    /// The screen position of the first painted `word`.
    /// Each clipped shape is walked. The first text whose galley equals `word` keeps its position.
    /// `shapes` is not changed.
    /// Returns that position, or none.
    fn word_at(shapes: &[egui::epaint::ClippedShape], word: &str) -> Option<egui::Pos2> {
        /// The first text in `shape` whose galley equals `word`.
        /// A matching text returns its position. A vector shape walks its children and returns the first hit. Any other shape returns none.
        /// `shape` is not changed.
        /// Returns that position, or none.
        fn walk(shape: &egui::Shape, word: &str) -> Option<egui::Pos2> {
            match shape {
                egui::Shape::Text(painted) if painted.galley.text() == word => Some(painted.pos),
                egui::Shape::Vec(list) => {
                    for child in list {
                        if let Some(pos) = walk(child, word) {
                            return Some(pos);
                        }
                    }
                    None
                }
                _ => None,
            }
        }
        shapes.iter().find_map(|clipped| walk(&clipped.shape, word))
    }

    /// The first painted segment of `ink`.
    /// Each clipped shape is walked. The first line segment whose stroke color is `ink` keeps its two points.
    /// `shapes` is not changed.
    /// Returns those points, or none.
    fn ink_line(shapes: &[egui::epaint::ClippedShape], ink: egui::Color32) -> Option<[egui::Pos2; 2]> {
        /// The first line segment in `shape` whose stroke color is `ink`.
        /// A matching segment returns its two points. A vector shape walks its children and returns the first hit. Any other shape returns none.
        /// `shape` is not changed.
        /// Returns those points, or none.
        fn walk(shape: &egui::Shape, ink: egui::Color32) -> Option<[egui::Pos2; 2]> {
            match shape {
                egui::Shape::LineSegment { points, stroke } if stroke.color == ink => Some(*points),
                egui::Shape::Vec(list) => {
                    for child in list {
                        if let Some(points) = walk(child, ink) {
                            return Some(points);
                        }
                    }
                    None
                }
                _ => None,
            }
        }
        shapes.iter().find_map(|clipped| walk(&clipped.shape, ink))
    }

    /// A quiet picture keeps one sensor. A glyph is not its own drag widget.
    /// The test opens no socket and calls no model.
    /// Thirty-six intents are added, each with one meat word, on a six-column grid. The picture is fitted to 900 by 700 and shown once.
    /// The last pass has one interactive rectangle.
    /// The model is not recolored. It takes no parameters. There is no returned value.
    #[test]
    fn a_large_picture_keeps_one_sensor() {
        let mut model = GraphModel::new("talk");
        let mut seats = Vec::new();
        for index in 0..36 {
            let name = format!("intent-{index}");
            let word = format!("meat-{index}");
            assert!(model.add_intent(&name));
            assert!(model.add_word(&name, &word));
            let col = (index % 6) as i32;
            let row = (index / 6) as i32;
            seats.push(Seat {
                id: name,
                x: col * 48,
                y: row * 48,
            });
            seats.push(Seat {
                id: word,
                x: col * 48 + 24,
                y: row * 48 + 16,
            });
        }
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(900.0, 700.0));
        let ctx = egui::Context::default();
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(900.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    let _ = picture.ui(ui, &model, &seats, &[]);
                });
            },
        );
        output.textures_delta.clear();
        let sensors = ctx.interactive_rects_last_pass().len();
        assert_eq!(
            sensors, 1,
            "a quiet picture registered {sensors} sensors for 36 intents and 36 meat words"
        );
    }

    /// A stored color misses the keep. The next quiet show paints that keep.
    /// The test opens no socket and calls no model.
    /// House is fitted and shown twice. The walk count stays 1.
    /// House is then colored `#112233`. The next show walks once more. The show after that keeps the new walk count.
    /// The seat is not moved. It takes no parameters. There is no returned value.
    #[test]
    fn a_color_change_walks_the_field_again() {
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        let seats = vec![Seat {
            id: "house".to_string(),
            x: 0,
            y: 0,
        }];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let _ = show_field(&mut picture, &model, &seats);
        let _ = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 1);
        model.set_color("house", Some("#112233".to_string()));
        let _ = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 2);
        let _ = show_field(&mut picture, &model, &seats);
        assert_eq!(picture.paint_walks, 2);
    }

    /// A glyph outside the portal stays out of the walk.
    /// The test opens no socket and calls no model.
    /// A guard clears the UI flag on the way out. The UI flag is set.
    /// House and its word door sit near the origin. Barn and its word loft sit at x 8000. The picture is fitted to 800 by 600 and shown once.
    /// House and door are painted once each. Barn and loft are painted zero times.
    /// The UI flag is left clear. It takes no parameters. There is no returned value.
    #[test]
    fn a_glyph_outside_the_portal_stays_out() {
        // @aa-sdd L40 aetheris-plan-f-395.001.md FINESSE:f-395
        struct Guard;
        impl Drop for Guard {
            /// The UI-lane guard on the way out.
            /// `self` is the guard. The UI flag is set false.
            /// No picture, model, or seat is touched. There is no returned value.
            fn drop(&mut self) {
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        crate::lane::set_ui(true);
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_intent("barn"));
        assert!(model.add_word("house", "door"));
        assert!(model.add_word("barn", "loft"));
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "door".to_string(),
                x: 40,
                y: 40,
            },
            Seat {
                id: "barn".to_string(),
                x: 8000,
                y: 0,
            },
            Seat {
                id: "loft".to_string(),
                x: 8040,
                y: 40,
            },
        ];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let shapes = show_field(&mut picture, &model, &seats);
        assert_eq!(count_word(&shapes, "house"), 1);
        assert_eq!(count_word(&shapes, "door"), 1);
        assert_eq!(count_word(&shapes, "barn"), 0);
        assert_eq!(count_word(&shapes, "loft"), 0);
        crate::lane::set_ui(false);
    }

    /// One show of a picture in a central panel, with no scroll.
    /// `picture`, `model`, and `seats` are shown on a screen of 900 by 700. The texture delta is cleared.
    /// `picture` may change, because the show runs the canvas. `model` and `seats` are not written by this helper.
    /// Returns the painted shapes.
    fn show_field(picture: &mut GraphPicture, model: &GraphModel, seats: &[Seat]) -> Vec<egui::epaint::ClippedShape> {
        let ctx = egui::Context::default();
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(900.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    let _ = picture.ui(ui, model, seats, &[]);
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
    }

    /// How many line segments in `shapes` wear `ink`.
    /// Each clipped shape is counted. `shapes` is not changed.
    /// Returns that count.
    fn count_ink(shapes: &[egui::epaint::ClippedShape], ink: egui::Color32) -> i32 {
        let mut lines = 0;
        for clipped in shapes {
            count_lines(&clipped.shape, ink, &mut lines);
        }
        lines
    }

    /// How many times `word` is painted in `shapes`.
    /// Each clipped shape is counted. `shapes` is not changed.
    /// Returns that count.
    fn count_word(shapes: &[egui::epaint::ClippedShape], word: &str) -> i32 {
        let mut found = 0;
        for clipped in shapes {
            count_named(&clipped.shape, word, &mut found);
        }
        found
    }

    /// A count of text in one shape whose galley equals `word`.
    /// A matching text adds one to `found`. A vector shape walks each child. Any other shape is left uncounted.
    /// `shape` is not changed.
    /// There is no returned value. `found` holds the count.
    fn count_named(shape: &egui::Shape, word: &str, found: &mut i32) {
        match shape {
            egui::Shape::Text(painted) if painted.galley.text() == word => *found += 1,
            egui::Shape::Vec(list) => {
                for child in list {
                    count_named(child, word, found);
                }
            }
            _ => {}
        }
    }

    /// A ring keeps its share of the glyph when the zoom is halved. A stone corner halves with the span. A slash pad scales with the zoom.
    /// An unpinned ring of diameter 48 at scale 1 and a ring of diameter 24 at scale 0.5 keep the same band share and the same hole share. The same is true of 96 and 48.
    /// A stone corner of span 28 at scale 1 is not the corner of span 14 at scale 0.5, and it is twice that smaller corner.
    /// A span of 48 pads to 8 and thickens to 6. Half of that pad is 4, and half of that thickness is 3.
    /// Nothing is painted. It takes no parameters. There is no returned value.
    #[test]
    fn a_node_glyph_keeps_its_share() {
        let (band, hole) = ring_share(48.0, false, 1.0);
        let (half_band, half_hole) = ring_share(24.0, false, 0.5);
        assert!((band / 48.0 - half_band / 24.0).abs() < 0.001);
        assert!((hole / 48.0 - half_hole / 24.0).abs() < 0.001);
        let (wide, wide_hole) = ring_share(96.0, false, 1.0);
        let (wide_half, wide_half_hole) = ring_share(48.0, false, 0.5);
        assert!((wide / 96.0 - wide_half / 48.0).abs() < 0.001);
        assert!((wide_hole / 96.0 - wide_half_hole / 48.0).abs() < 0.001);
        assert!((stone_corner(28.0, 1.0) - stone_corner(14.0, 0.5)).abs() > 0.001);
        assert!((stone_corner(28.0, 1.0) / 2.0 - stone_corner(14.0, 0.5)).abs() < 0.001);
        assert_eq!(slash_pad(48), 8);
        assert_eq!(slash_thick(48), 6);
        let pad = slash_pad(48) as f32 * 0.5;
        let thick = slash_thick(48) as f32 * 0.5;
        assert!((pad - 4.0).abs() < 0.001);
        assert!((thick - 3.0).abs() < 0.001);
    }

    /// A drag past Manhattan 3 is a drag.
    /// A move of 1 and 2 is not a drag. A move of 2 and 2 is a drag.
    /// Nothing is stored. It takes no parameters. There is no returned value.
    #[test]
    fn pt17_drag_threshold_is_3() {
        assert!(!is_drag(1, 2));
        assert!(is_drag(2, 2));
    }

    /// Each channel divided by 3.
    /// The ink 9, 6, 3 becomes 3, 2, 1. The input triple is not written.
    /// It takes no parameters. There is no returned value.
    #[test]
    fn darker_divides_each_channel_by_3() {
        assert_eq!(darker([9, 6, 3]), [3, 2, 1]);
    }

    /// The chip is 56 by 32. A lone intent is 48. The growth follows the square root of the reach.
    /// A reach of 0 or below is 48. A reach of 2 is 60. A reach of 4 is 72. A reach of 16 is 96.
    /// Sixteen stays under 48 plus 8 times 16. The stone does not shrink as the count rises through 24.
    /// Nothing is stored. It takes no parameters. There is no returned value.
    #[test]
    fn chip_and_intent_sizes() {
        assert_eq!(chip_size(), (56, 32));
        assert_eq!(intent_diameter(0), 48);
        assert_eq!(intent_diameter(-1), 48);
        assert_eq!(intent_diameter(1), 60);
        assert_eq!(intent_diameter(2), 60);
        assert_eq!(intent_diameter(4), 72);
        assert_eq!(intent_diameter(9), 84);
        assert_eq!(intent_diameter(16), 96);
        assert_eq!(intent_diameter(100), 168);
        assert!(intent_diameter(6) > 48);
        assert!(intent_diameter(6) < 48 + 8 * 6);
        assert!(intent_diameter(16) > intent_diameter(6));
        assert!(intent_diameter(16) < 48 + 8 * 16);
        let mut prior = 0;
        for count in 0..=24 {
            let next = intent_diameter(count);
            assert!(next >= prior);
            prior = next;
        }
    }

    /// The painted name belongs to the intent, above the baseline and past the disk.
    /// At 20 points the face is 30. The name box of house at the origin contains 32, -20, and that point is outside a 24-unit radius. It also contains 100, -10 and 200, -10. It does not contain -40, 40, the seat line, or 220, -10.
    /// Nothing is painted. It takes no parameters. There is no returned value.
    #[test]
    fn the_painted_name_is_part_of_the_intent() {
        let units = letter_units(20);
        assert!(GraphPicture::intent_name_hits(0.0, 0.0, "house", 32.0, -20.0, units));
        assert!(32.0_f32.hypot(20.0) > 24.0);
        assert!(GraphPicture::intent_name_hits(0.0, 0.0, "house", 100.0, -10.0, units));
        assert!(!GraphPicture::intent_name_hits(0.0, 0.0, "house", -40.0, 40.0, units));
        assert!(GraphPicture::intent_name_hits(0.0, 0.0, "house", 200.0, -10.0, units));
        assert!(!GraphPicture::intent_name_hits(0.0, 0.0, "house", 220.0, -10.0, units));
        assert!(!GraphPicture::intent_name_hits(0.0, 0.0, "house", 32.0, 0.0, units));
    }

    /// The meat-letter box covers the painted glyphs.
    /// At 20 points the face is 30. The letters of bird at the origin contain a point above the baseline and a point eight below it. The width is the face times the character count. A point past that width misses.
    /// Nothing is painted. It takes no parameters. There is no returned value.
    #[test]
    fn the_meat_letters_cover_the_painted_word() {
        let units = letter_units(20);
        assert!(GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 80.0, -10.0, 50, units));
        assert!(GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 80.0, 10.0, 50, units));
        assert!(GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 180.0, -10.0, 50, units));
        assert!(!GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 200.0, -10.0, 50, units));
    }

    /// Control adds to the selection. Command replaces it.
    /// A frame with control down reports more. A frame with only command down does not. A frame with neither does not.
    /// The canvas hold is not this flag. Nothing is selected. It takes no parameters. There is no returned value.
    // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
    #[test]
    fn control_adds_and_command_replaces() {
        /// The more flag one frame reports for `modifiers`.
        /// A picture and an empty model are shown with one pointer event that carries `modifiers`.
        /// The picture may record the press. The model is not written.
        /// Returns that flag.
        fn more_flag(modifiers: egui::Modifiers) -> bool {
            let ctx = egui::Context::default();
            let mut picture = GraphPicture::default();
            let model = GraphModel::new("talk");
            let mut more = false;
            let mut output = ctx.run_ui(
                egui::RawInput {
                    screen_rect: Some(egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(900.0, 700.0))),
                    events: vec![
                        egui::Event::ModifiersChanged(modifiers),
                        egui::Event::PointerButton {
                            pos: egui::Pos2::ZERO,
                            button: egui::PointerButton::Primary,
                            pressed: false,
                            modifiers,
                        },
                    ],
                    ..Default::default()
                },
                |ctx| {
                    egui::CentralPanel::default().show(ctx, |ui| {
                        more = picture.ui(ui, &model, &[], &[]).more;
                    });
                },
            );
            output.textures_delta.clear();
            more
        }
        assert!(more_flag(egui::Modifiers { ctrl: true, ..Default::default() }));
        assert!(!more_flag(egui::Modifiers { command: true, ..Default::default() }));
        assert!(!more_flag(egui::Modifiers::default()));
    }

    /// The screen point of a seat, placed on `rect`.
    /// `picture` maps `seat_x` and `seat_y` to component pixels. Those pixels are added to `rect`'s minimum.
    /// `picture` is not changed.
    /// Returns that screen point.
    fn tip_at(picture: &GraphPicture, rect: egui::Rect, seat_x: i32, seat_y: i32) -> egui::Pos2 {
        let (x, y) = picture.screen_spot(seat_x, seat_y);
        egui::pos2(rect.min.x + x, rect.min.y + y)
    }

    /// A hover names the intent, including its painted name, and names the meat word. Empty ground names the canvas move. An edge is a hit and not a node tip.
    /// House and the meat word bird are fitted. At zoom 100 the house seat and a point on the house name both tip house, and the label is house plus an empty turns row.
    /// The bird seat tips bird. The midpoint is not a node tip, and it is still an edge hit. Its label is the canvas hint. A far point is not a node tip and uses the same hint.
    /// At zoom 25 the house seat and the bird seat still tip those names, and a far point still uses the canvas hint.
    /// The model is not recolored. It takes no parameters. There is no returned value.
    #[test]
    fn a_hover_names_the_intent_and_the_meat_word() {
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_word("house", "bird"));
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "bird".to_string(),
                x: 400,
                y: 200,
            },
        ];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let rect = egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(900.0, 700.0));
        assert_eq!(
            picture.node_tip(rect, tip_at(&picture, rect, 0, 0), &model, &seats).as_deref(),
            Some("house")
        );
        assert_eq!(
            picture.hover_label(rect, tip_at(&picture, rect, 0, 0), &model, &seats),
            "house\nturns:"
        );
        assert_eq!(
            picture.node_tip(rect, tip_at(&picture, rect, 32, -4), &model, &seats).as_deref(),
            Some("house")
        );
        assert_eq!(
            picture.node_tip(rect, tip_at(&picture, rect, 400, 200), &model, &seats).as_deref(),
            Some("bird")
        );
        let along = tip_at(&picture, rect, 200, 100);
        assert_eq!(picture.node_tip(rect, along, &model, &seats), None);
        assert!(picture.hit(rect, along, &model, &seats, &[]).is_some());
        assert_eq!(
            picture.hover_label(rect, along, &model, &seats),
            GROUND_TIP
        );
        let far = tip_at(&picture, rect, 900, 900);
        assert_eq!(picture.node_tip(rect, far, &model, &seats), None);
        assert_eq!(picture.hover_label(rect, far, &model, &seats), GROUND_TIP);
        picture.zoom = 25;
        assert_eq!(
            picture.node_tip(rect, tip_at(&picture, rect, 0, 0), &model, &seats).as_deref(),
            Some("house")
        );
        assert_eq!(
            picture.hover_label(rect, tip_at(&picture, rect, 0, 0), &model, &seats),
            "house\nturns:"
        );
        assert_eq!(
            picture.node_tip(rect, tip_at(&picture, rect, 400, 200), &model, &seats).as_deref(),
            Some("bird")
        );
        let far_small = tip_at(&picture, rect, 900, 900);
        assert_eq!(picture.node_tip(rect, far_small, &model, &seats), None);
        assert_eq!(
            picture.hover_label(rect, far_small, &model, &seats),
            GROUND_TIP
        );
    }

    /// One pass of the empty-ground hint at a chosen time.
    /// `events` starts empty. When `moved` is set, a pointer-move to `at` is added. `time` is the input clock.
    /// `picture` shows its tip on `rect` over an empty model. The tooltip delay is 0.55. The screen extends past the origin so a point outside the field can be used.
    /// The texture delta is cleared. `picture` may change its ground tip.
    /// Returns the painted shapes.
    fn paint_ground(
        picture: &mut GraphPicture,
        ctx: &egui::Context,
        rect: egui::Rect,
        at: egui::Pos2,
        time: f64,
        moved: bool,
    ) -> Vec<egui::epaint::ClippedShape> {
        let mut events = Vec::new();
        if moved {
            events.push(egui::Event::PointerMoved(at));
        }
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_max(egui::pos2(-40.0, -40.0), egui::pos2(900.0, 700.0))),
                time: Some(time),
                events,
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    ui.style_mut().interaction.tooltip_delay = 0.55;
                    let model = GraphModel::new("ground");
                    picture.tip_node(ui, rect, &model, &[]);
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
    }

    /// The empty canvas tip waits out the hover delay, stays up for the hold, then leaves. A later hover can open it again.
    /// The context delay is 0.55. The picture and a field rectangle start idle. The pointer sits in the field.
    /// A move at time 0 does not show the hint. Time 0.40 and time 0.55 do not show it either. At 0.55 the tip is open. Time 0.70 and time 2.00 show it. Time 2.10 does not, and the tip is spent. Time 3.00 stays quiet.
    /// A move outside the field at 3.10 returns the tip to idle. A move back at 3.20 does not show it. Time 3.75 opens it again. Time 3.90 shows it.
    /// It takes no parameters. There is no returned value.
    #[test]
    fn the_empty_canvas_tip_shows_and_leaves() {
        let ctx = egui::Context::default();
        ctx.all_styles_mut(|style| {
            style.interaction.tooltip_delay = 0.55;
        });
        let mut picture = GraphPicture::default();
        let rect = egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(800.0, 600.0));
        let at = egui::pos2(400.0, 300.0);
        let shows = |shapes: &[egui::epaint::ClippedShape]| tip_rows(shapes, GROUND_TIP).is_some();
        assert!(!shows(&paint_ground(&mut picture, &ctx, rect, at, 0.0, true)));
        assert!(!shows(&paint_ground(&mut picture, &ctx, rect, at, 0.40, false)));
        assert!(!shows(&paint_ground(&mut picture, &ctx, rect, at, 0.55, false)));
        assert_eq!(picture.ground_tip, GroundTip::Open { at: 0.55 });
        assert!(shows(&paint_ground(&mut picture, &ctx, rect, at, 0.70, false)));
        assert!(shows(&paint_ground(&mut picture, &ctx, rect, at, 2.00, false)));
        assert!(!shows(&paint_ground(&mut picture, &ctx, rect, at, 2.10, false)));
        assert_eq!(picture.ground_tip, GroundTip::Spent);
        assert!(!shows(&paint_ground(&mut picture, &ctx, rect, at, 3.00, false)));
        let _ = paint_ground(&mut picture, &ctx, rect, egui::pos2(-10.0, -10.0), 3.10, true);
        assert_eq!(picture.ground_tip, GroundTip::Idle);
        assert!(!shows(&paint_ground(&mut picture, &ctx, rect, at, 3.20, true)));
        assert!(!shows(&paint_ground(&mut picture, &ctx, rect, at, 3.75, false)));
        assert_eq!(picture.ground_tip, GroundTip::Open { at: 3.75 });
        assert!(shows(&paint_ground(&mut picture, &ctx, rect, at, 3.90, false)));
    }

    /// The row count, the width, and the elided flag of the first painted `text`.
    /// Each clipped shape is walked. A match keeps the galley row count, the galley width, and whether the galley is elided.
    /// `shapes` is not changed. A later copy of the same text does not replace the first.
    /// Returns that triple, or none.
    fn tip_rows(shapes: &[egui::epaint::ClippedShape], text: &str) -> Option<(usize, f32, bool)> {
        /// The first text in `shape` whose galley equals `text`, written into `found`.
        /// A matching text stores the row count, the galley width, and the elided flag. A vector shape walks each child. Any other shape is skipped.
        /// `shape` is not changed. There is no returned value.
        fn walk(shape: &egui::Shape, text: &str, found: &mut Option<(usize, f32, bool)>) {
            match shape {
                egui::Shape::Text(painted) if painted.galley.text() == text => {
                    *found = Some((
                        painted.galley.rows.len(),
                        painted.galley.rect.width(),
                        painted.galley.elided,
                    ));
                }
                egui::Shape::Vec(list) => {
                    for child in list {
                        walk(child, text, found);
                    }
                }
                _ => {}
            }
        }
        let mut found = None;
        for clipped in shapes {
            walk(&clipped.shape, text, &mut found);
        }
        found
    }

    /// A long graph tip stays one line. The words do not wrap and are not elided.
    /// An intent whose name repeats a sentence twenty times is fitted. The hover label is that name plus an empty turns row.
    /// Two shows move the pointer onto the seat and advance the clock by 0.05. The name paints as one row, wider than 500, and not elided. The turns row paints as one row, wider than 20, and not elided.
    /// The model is not recolored. It takes no parameters. There is no returned value.
    #[test]
    fn the_graph_tip_stays_one_line() {
        let name = "The drop keeps the position. ".repeat(20);
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent(&name));
        let seats = vec![Seat {
            id: name.clone(),
            x: 0,
            y: 0,
        }];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let rect = egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(2400.0, 800.0));
        let at = tip_at(&picture, rect, 0, 0);
        assert_eq!(picture.hover_label(rect, at, &model, &seats), format!("{name}\nturns:"));
        let ctx = egui::Context::default();
        let mut input = egui::RawInput {
            screen_rect: Some(rect),
            events: vec![egui::Event::PointerMoved(at)],
            ..Default::default()
        };
        let mut shapes = Vec::new();
        for _ in 0..2 {
            let mut output = ctx.run_ui(input.clone(), |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    picture.tip_node(ui, rect, &model, &seats);
                });
            });
            shapes = std::mem::take(&mut output.shapes);
            output.textures_delta.clear();
            input.time = Some(input.time.unwrap_or(0.0) + 0.05);
        }
        let (rows, wide, elided) = tip_rows(&shapes, &name).expect("tip");
        assert_eq!(rows, 1);
        assert!(wide > 500.0);
        assert!(!elided);
        let (turn_rows, turn_wide, turn_elided) = tip_rows(&shapes, "turns:").expect("turns");
        assert_eq!(turn_rows, 1);
        assert!(turn_wide > 20.0);
        assert!(!turn_elided);
    }

    /// The turns row names the canvas cards an intent cites, in canvas order, once each. An excluded intent uses the excluded rows.
    /// House cites card 1, carries card 2, and cites card 3. Four turns are seated, two of them excluded. Bird is a meat word.
    /// The house hover names Turn 1, Turn 2, and Turn 3. The bird hover names bird alone.
    /// House is then excluded. The house hover names Turn 2 and Turn 4. The bird hover still names bird.
    /// The seats are not moved. It takes no parameters. There is no returned value.
    #[test]
    fn the_turns_row_names_the_canvas() {
        let mut model = GraphModel::new("turns");
        assert!(model.add_intent("house"));
        assert!(model.add_word("house", "bird"));
        model.evidence("house", "card-1", "roof");
        model.evidence("house", "card-3", "door");
        model.carry("house", "card-2");
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "bird".to_string(),
                x: 400,
                y: 200,
            },
        ];
        let mut picture = GraphPicture::default();
        picture.seat_turns(&[
            TurnSeat {
                card: "card-1".to_string(),
                label: "Turn 1".to_string(),
                excluded: false,
            },
            TurnSeat {
                card: "card-2".to_string(),
                label: "Turn 2".to_string(),
                excluded: true,
            },
            TurnSeat {
                card: "card-3".to_string(),
                label: "Turn 3".to_string(),
                excluded: false,
            },
            TurnSeat {
                card: "card-4".to_string(),
                label: "Turn 4".to_string(),
                excluded: true,
            },
        ]);
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let rect = egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(900.0, 700.0));
        assert_eq!(
            picture.hover_label(rect, tip_at(&picture, rect, 0, 0), &model, &seats),
            "house\nturns: Turn 1, Turn 2, Turn 3"
        );
        assert_eq!(
            picture.hover_label(rect, tip_at(&picture, rect, 400, 200), &model, &seats),
            "bird"
        );
        assert!(model.set_excluded("house", true));
        assert_eq!(
            picture.hover_label(rect, tip_at(&picture, rect, 0, 0), &model, &seats),
            "house\nturns: Turn 2, Turn 4"
        );
        assert_eq!(
            picture.hover_label(rect, tip_at(&picture, rect, 400, 200), &model, &seats),
            "bird"
        );
    }

    /// The painted font size of `word`.
    /// Each clipped shape is walked. The first text whose galley equals `word` keeps the font size of its first section.
    /// `shapes` is not changed. A missing word fails the test with that word.
    /// Returns that size.
    fn letter_face(shapes: &[egui::epaint::ClippedShape], word: &str) -> f32 {
        /// The font size of the first text in `shape` whose galley equals `word`.
        /// A matching text stores the font size of its first section. A vector shape walks each child. Any other shape is skipped.
        /// `shape` is not changed. There is no returned value. `found` holds the size.
        fn walk(shape: &egui::Shape, word: &str, found: &mut Option<f32>) {
            match shape {
                egui::Shape::Text(text) if text.galley.text() == word => {
                    let section = text.galley.job.sections.first().expect("section");
                    *found = Some(section.format.font_id.size);
                }
                egui::Shape::Vec(list) => {
                    for child in list {
                        walk(child, word, found);
                    }
                }
                _ => {}
            }
        }
        let mut found = None;
        for clipped in shapes {
            walk(&clipped.shape, word, &mut found);
        }
        found.expect(word)
    }

    /// One show used to read letter sizes.
    /// `picture`, `model`, and `seats` are shown on a screen of 900 by 700. The texture delta is cleared.
    /// `picture` may change, because the show runs the canvas. `model` and `seats` are not written by this helper.
    /// Returns the painted shapes.
    fn paint_letters(picture: &mut GraphPicture, model: &GraphModel, seats: &[Seat]) -> Vec<egui::epaint::ClippedShape> {
        let ctx = egui::Context::default();
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(900.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    let _ = picture.ui(ui, model, seats, &[]);
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
    }

    /// Intent letters and meat letters at zoom 200 are twice the hundred view.
    /// House and the meat word bird are fitted. The zoom is 100. Both paint at 15 points, the letter face of 20 times the hundred scale.
    /// The zoom is set to 200 and the canvas is fitted again. House and bird each paint at twice the hundred-view size.
    /// The seats are not moved. It takes no parameters. There is no returned value.
    #[test]
    fn intent_and_meat_letters_are_twice_the_hundred_view() {
        let mut model = GraphModel::new("talk");
        assert!(model.add_intent("house"));
        assert!(model.add_word("house", "bird"));
        let seats = vec![
            Seat {
                id: "house".to_string(),
                x: 0,
                y: 0,
            },
            Seat {
                id: "bird".to_string(),
                x: 80,
                y: 40,
            },
        ];
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        assert_eq!(picture.zoom, 100);
        let shapes = paint_letters(&mut picture, &model, &seats);
        let intent = letter_face(&shapes, "house");
        let meat = letter_face(&shapes, "bird");
        assert!((intent - 15.0).abs() < 0.1, "hundred view intent {intent}");
        assert!((meat - 15.0).abs() < 0.1, "hundred view meat {meat}");
        picture.zoom = 200;
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let grown = paint_letters(&mut picture, &model, &seats);
        let intent_wide = letter_face(&grown, "house");
        let meat_wide = letter_face(&grown, "bird");
        assert!((intent_wide - intent * 2.0).abs() < 0.1, "zoom intent {intent_wide}");
        assert!((meat_wide - meat * 2.0).abs() < 0.1, "zoom meat {meat_wide}");
    }

    /// A drag above the frame grows the shift, and the canvas does not shrink.
    /// House starts at 0, 0. The picture is fitted to 320 by 240, and the canvas height is remembered.
    /// Sixteen steps move the seat up by 80 each time. The screen spot is taken before the fit and after the fit. Reveal keeps the screen spot inside the view and inside the canvas.
    /// After the last step the shift is above 0, and the canvas is at least as tall as the remembered height.
    /// The zoom stays. It takes no parameters. There is no returned value.
    #[test]
    fn a_drag_above_the_frame_grows_the_virtual_space() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        let mut picture = GraphPicture::default();
        let mut seats = vec![Seat {
            id: "house".into(),
            x: 0,
            y: 0,
        }];
        let view = egui::vec2(320.0, 240.0);
        picture.fit_canvas(&model, &seats, view);
        let floor = picture.canvas_high;
        let mut offset = egui::Vec2::ZERO;
        for step in 0..16 {
            seats[0].y -= 80;
            let before = picture.screen_spot(seats[0].x, seats[0].y);
            picture.fit_canvas(&model, &seats, view);
            let after = picture.screen_spot(seats[0].x, seats[0].y);
            offset = picture.reveal(before, after, offset, view);
            let screen = after.1 - offset.y;
            assert!(
                screen >= 0.0 && screen < view.y,
                "step {step} screen {screen} offset {offset:?} high {}",
                picture.canvas_high
            );
            assert!(
                after.1 >= 0.0 && after.1 < picture.canvas_high as f32,
                "left the virtual space {} high {}",
                after.1,
                picture.canvas_high
            );
        }
        assert!(picture.shift_y > 0, "shift {}", picture.shift_y);
        assert!(picture.canvas_high >= floor);
    }

    /// Four screen pixels at displayed 100 are eleven layout units. The drag threshold stays at Manhattan 3.
    /// A pixel delta of 4 at zoom 100 converts to 11. A delta of 1.2 converts to 3.
    /// A move of 1 and 2 is not a drag. A move of 2 and 2 is a drag.
    /// Nothing is stored. It takes no parameters. There is no returned value.
    #[test]
    fn a_drag_past_three_pixels_is_eleven_layout_units() {
        assert_eq!(drag_units(4.0, 100), 11);
        assert_eq!(drag_units(1.2, 100), 3);
        assert!(!super::is_drag(1, 2));
        assert!(super::is_drag(2, 2));
    }

    /// An arc at 90 degrees moves up the screen.
    /// The point at the origin, radius 10, and 90 degrees has an x near 0 and a y near -10.
    /// Nothing is painted. It takes no parameters. There is no returned value.
    #[test]
    fn the_arc_at_90_degrees_moves_up() {
        let (x, y) = arc_point(0.0, 0.0, 10.0, 90.0);
        assert!(x.abs() < 0.01);
        assert!((y + 10.0).abs() < 0.01);
    }

    /// A mood aim that is seated on, then seated off, paints disabled rather than excluded.
    /// A model gains house. The aim list is warm. Seating the mood on, then off, for the word warm disables warm and does not exclude it. The ink is dark gray.
    /// Seating the mood on again clears the disable, and the ink is the join color.
    /// The picture is not used. It takes no parameters. There is no returned value.
    #[test]
    fn a_quiet_switch_disables_a_painted_mood_intent() {
        let mut model = GraphModel::new("talk");
        let aims = vec!["warm".to_string()];
        model.seat_mood(&aims, true, "warm");
        model.seat_mood(&aims, false, "warm");
        assert!(model.disabled("warm"));
        assert!(!model.excluded("warm"));
        assert_eq!(ink_of(&model, "warm"), [0x55, 0x55, 0x55]);
        model.seat_mood(&aims, true, "warm");
        assert!(!model.disabled("warm"));
        assert_eq!(ink_of(&model, "warm"), JOIN);
    }

    /// A quiet mood map excludes the aim and paints it dark gray. Seating the mood on clears that.
    /// A model gains house. The aims are warm and hearth. Seating the mood off for the words warm hearth excludes warm, and the ink is dark gray.
    /// Seating the mood on clears the exclusion, and the ink is the join color.
    /// The picture is not used. It takes no parameters. There is no returned value.
    #[test]
    fn a_quiet_mood_map_aim_paints_dark_gray() {
        let mut model = GraphModel::new("talk");
        let aims = vec!["warm".to_string(), "hearth".to_string()];
        model.seat_mood(&aims, false, "warm hearth");
        assert!(model.excluded("warm"));
        assert_eq!(ink_of(&model, "warm"), [0x55, 0x55, 0x55]);
        model.seat_mood(&aims, true, "warm hearth");
        assert!(!model.excluded("warm"));
        assert_eq!(ink_of(&model, "warm"), JOIN);
    }
}
/*****************************************************************************************
 * End of Class: picture.rs 122026
 ****************************************************************************************/

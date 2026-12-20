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
/// Intent name, in layout units. Screen points are this times the zoom scale.
/// The hundred view paints ten points.
const INTENT_LETTER: f32 = 20.0;
/// Meat word, in layout units. The stone stays twenty-eight.
/// The hundred view paints eight points.
const MEAT_LETTER: f32 = 16.0;
pub const SELECT: [u8; 3] = [0x00, 0xD7, 0xFF];
pub const JOIN: [u8; 3] = [0xFF, 0xC1, 0x4D];
const RING: [&str; 6] = [
    "#6B93FF", "#E879F9", "#00C853", "#D9F26A", "#A07BFF", "#67E8F9",
];
const PALETTE_CAP: i32 = 100;
pub const REFERENT: [u8; 3] = [0xE7, 0xE1, 0xFF];

/// Displayed percent over the basis. The letter constants carry the hundred face.
pub fn scale_of(zoom: i32) -> f32 {
    zoom.max(1) as f32 / ZOOM_BASIS as f32
}

/// Stones, rings, and seats. Displayed 100 paints at three quarters of [`scale_of`].
pub fn geom_of(zoom: i32) -> f32 { // @aa-sdd PK-1517 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
    scale_of(zoom) * (GEOM_NUM as f32 / GEOM_DEN as f32)
}

/// Layout units become screen pixels on the geometry scale.
pub fn screen_of(layout: i32, zoom: i32) -> i32 {
    let zoom = zoom.max(1);
    layout * zoom * GEOM_NUM / (ZOOM_BASIS * GEOM_DEN)
}

/// A letter face in layout units. The painted face stays on [`scale_of`].
fn face_layout(face: f32) -> f32 {
    face * (GEOM_DEN as f32) / (GEOM_NUM as f32)
}

/// Integer division. A component pixel becomes a layout coordinate on the geometry scale.
pub fn laid(pixel: i32, zoom: i32) -> i32 {
    let zoom = zoom.max(1);
    pixel * ZOOM_BASIS * GEOM_DEN / (zoom * GEOM_NUM)
}

/// Viewport pixels become layout units, rounded, on the geometry scale.
pub fn uncomp(pixel: i32, zoom: i32) -> i32 {
    let zoom = zoom.max(1) as f32;
    ((pixel as f32) * (ZOOM_BASIS as f32 * GEOM_DEN as f32) / (zoom * GEOM_NUM as f32)).round() as i32
}

pub fn slash_pad(span: i32) -> i32 {
    6.max(span / 6)
}

pub fn slash_thick(span: i32) -> i32 {
    6.max(span / 8)
}

/// Each channel divided by 3. The edge stays.
pub fn darker(rgb: [u8; 3]) -> [u8; 3] {
    [rgb[0] / 3, rgb[1] / 3, rgb[2] / 3]
}

/// A graph edge is a plain stroke. The relation ink and the node kind show the direction.
pub fn edge_wears_an_arrow() -> bool {
    false
}

/// Band and hole for one intent ring. `diameter` and the floors share one scale.
/// At half zoom the ring keeps the same share of the glyph it has at full size.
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

/// A meat stone corner. The floor of eight shrinks with the zoom.
pub fn stone_corner(span: f32, scale: f32) -> f32 {
    let scale = scale.max(0.01);
    (span / 2.0).max(8.0 * scale)
}

/// Ellipse rim along the unit vector.
pub fn rim_ellipse(rx: f32, ry: f32, ux: f32, uy: f32) -> f32 {
    let den = (ry * ux).hypot(rx * uy);
    if den < 0.001 {
        return 0.0;
    }
    (rx * ry) / den
}

/// A drag past Manhattan 3 is a drag.
pub fn is_drag(dx: i32, dy: i32) -> bool {
    dx.abs() + dy.abs() > 3
}

pub fn chip_size() -> (i32, i32) {
    (56, 32)
}

pub fn intent_diameter(reach: i32) -> i32 {
    48 + 8 * reach
}

/// A content stamp for one model. A later model drops an older measure.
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

/// Java arcs start at 3 o'clock and run counter-clockwise.
/// A positive angle moves up the screen, toward smaller y.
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
    fn default() -> Self {
        Self {
            zoom: 100,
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

/// A screen pixel becomes layout units, rounded.
pub fn drag_units(pixel: f32, zoom: i32) -> i32 {
    let zoom = zoom.max(1) as f32;
    (pixel * ZOOM_BASIS as f32 * GEOM_DEN as f32 / (zoom * GEOM_NUM as f32)).round() as i32
}

/// The pointer on this field, in picture space.
/// A higher layer keeps the press. The bars sit outside the clip.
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
pub fn line_tip(ui: &mut egui::Ui, text: &str) {
    ui.style_mut().wrap_mode = Some(egui::TextWrapMode::Extend);
    ui.add(egui::Label::new(text).wrap_mode(egui::TextWrapMode::Extend));
}

/// The hover tip is that same line.
pub fn hover_line(response: egui::Response, text: &str) -> egui::Response {
    let owned = text.to_string();
    response.on_hover_ui(move |ui| line_tip(ui, &owned))
}

/// The turn labels for one intent.
/// An excluded intent uses the rows marked excluded.
/// Any other intent uses the rows whose card it cites.
/// Canvas order is kept. A label is kept once.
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
    /// The posted diameter. A meat word stays 28. The paint thread does not gather.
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
    pub(crate) fn diameter_of(&self, model: &GraphModel, id: &str) -> i32 {
        self.glyph_span(model, id)
    }

    /// The stamp of the posted reach. Zero is the empty picture.
    pub(crate) fn reach_stamp(&self) -> u64 {
        self.reach_stamp
    }

    /// The picture lane stores one generation.
    pub(crate) fn store_reach(&mut self, reach: std::collections::HashMap<String, i32>, stamp: u64) {
        self.reach = reach;
        self.reach_stamp = stamp;
    }

    /// The shell seats the canvas turns before the picture paints.
    /// An empty roster still leaves the turns key on an intent tip.
    pub fn seat_turns(&mut self, rows: &[TurnSeat]) {
        self.turns = rows.to_vec();
    }

    /// A node drag or its coast is still moving. The seat write waits until this is false.
    pub fn node_settling(&self) -> bool {
        self.armed || self.drag_id.is_some() || self.coast_left > 0
    }

    /// Java `stopCoast` zeros the coast and stops the timer. The drag identity stays.
    pub fn stop_coast(&mut self) {
        self.coast_id = None;
        self.coast_left = 0;
        self.coast_dx = 0;
        self.coast_dy = 0;
        self.coast_at = 0.0;
    }

    /// The gesture is over. Reset Layout uses this. A release clears the same fields after the keep.
    pub fn end_drag(&mut self) {
        self.stop_coast();
        self.drag_id = None;
        self.press_seen = false;
        self.canvas_hold = false;
        self.armed = false;
        self.travel = 0.0;
    }

    /// The first double-click remembers the zoomed-out frame. A later one keeps it.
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
    pub fn drop_frame(&mut self) {
        self.frame_held = false;
        self.drop_cluster();
    }

    pub fn drop_cluster(&mut self) {
        self.close_for = None;
        self.close.clear();
    }

    /// The seat the closer picture draws. Empty when the wide picture is open.
    pub fn close_xy(&self, id: &str) -> Option<(i32, i32)> {
        if self.close_for.is_none() {
            return None;
        }
        self.close.iter().find(|row| row.id == id).map(|row| (row.x, row.y))
    }

    /// The opening ring. The same focus keeps the seats already written.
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

    /// A layout choice on the closer picture. The focused intent stays at the anchor.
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

    fn put_close(&mut self, id: &str, x: i32, y: i32, held: bool) {
        self.close.push(CloseNode {
            id: id.to_string(),
            x,
            y,
            held,
        });
    }

    /// A shown node. The close ring wins. The stored seat is the wide picture.
    fn draw_at(&self, model: &GraphModel, seats: &[Seat], id: &str) -> Option<(f32, f32)> {
        if !model.shown(self.close_for.as_deref(), id) {
            return None;
        }
        if let Some(row) = self.close.iter().find(|row| row.id == id) {
            return Some((row.x as f32, row.y as f32));
        }
        seat_of(seats, id)
    }

    /// The intent under the pointer. The disk and the painted name. A meat word is not an intent.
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
            let on_name = Self::intent_name_hits(sx, sy, &node, x, y);
            if on_glyph || on_name {
                let area = d * d;
                if found.as_ref().is_none_or(|(_, prior)| area < *prior) {
                    found = Some((node, area));
                }
            }
        }
        found.map(|(id, _)| id)
    }

    pub fn spot(&self, seat_x: i32, seat_y: i32) -> (f32, f32) {
        (
            ORIGIN_X + self.pan_x as f32 + self.shift_x as f32 + seat_x as f32,
            ORIGIN_Y + self.pan_y as f32 + self.shift_y as f32 + seat_y as f32,
        )
    }

    /// The node center in component pixels. The zoom basis divides the layout spot.
    pub fn screen_spot(&self, seat_x: i32, seat_y: i32) -> (f32, f32) {
        let scale = geom_of(self.zoom);
        let (x, y) = self.spot(seat_x, seat_y);
        (x * scale, y * scale)
    }

    /// The canvas is at least the viewport and at least the seats. It does not shrink below the grown size.
    /// A seat above or left of the margin grows the shift, so the virtual space includes that drag.
    /// A wide picture reads each seat once. The same inputs keep the canvas already fitted.
    // @aa-sdd L40 aetheris-plan-f-434.001.md FINESSE:f-434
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
        let wide = name * 12;
        let sx = ORIGIN_X as i32 + self.pan_x + x;
        let sy = ORIGIN_Y as i32 + self.pan_y + y;
        let left = sx - d / 2;
        let top = sy - d / 2;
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

    fn fit_stamp(&self, model: &GraphModel, seats: &[Seat], view: egui::Vec2) -> u64 {
        let mut hash = mix(model.edited(), self.reach_stamp);
        hash = mix_i(hash, self.zoom);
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
    /// A move that crosses the edge scrolls that axis.
    /// A margin that grows keeps the same screen seat.
    /// `before` is the screen spot after the nudge and before this fit. `after` is the screen spot after the fit.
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
            if screen_y < edge {
                vy = after.1 - edge;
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

    /// Draws the field in screen pixels, then the node layer at [`geom_of`]. Letters stay on [`scale_of`].
    /// The orange frame is not this canvas. The desk paints it on the view.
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
        let more = ui.input(|input| input.modifiers.ctrl || input.modifiers.command);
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
    /// The first step waits one timer. A pointer inside the viewport stops the timer.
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
    fn canvas_at(&self, rect: egui::Rect, pos: egui::Pos2) -> (i32, i32) {
        let scale = geom_of(self.zoom).max(0.01);
        let x = (pos.x - rect.min.x) / scale - ORIGIN_X - self.pan_x as f32 - self.shift_x as f32;
        let y = (pos.y - rect.min.y) / scale - ORIGIN_Y - self.pan_y as f32 - self.shift_y as f32;
        (x.round() as i32, y.round() as i32)
    }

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
            let on_name = Self::intent_name_hits(sx, sy, &node, x, y);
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
                let on_stone = (x - wx).abs() <= 24.0 && (y - wy).abs() <= 16.0;
                let on_letters = Self::meat_letter_hits(wx, wy, &word.word, x, y);
                if on_stone || on_letters {
                    return Some(word.word.clone());
                }
            }
        }
        None
    }

    /// A hover names the node. Empty ground shows the canvas hint, then the hint leaves.
    /// A drag leaves the tip down.
    /// An intent adds the row turns:. Each row stays on one line. The words do not wrap.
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
    /// An intent names itself, then the row turns:.
    /// A meat word names itself. Empty ground names the canvas move.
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

    /// A painted edge is a drawn pixel. The nearer node takes that press.
    /// A pixel with no graph mark stays empty, and the picture pans.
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

    /// The letters are drawn left-top at the seat, eight units right and eight up.
    /// The face is twenty layout units. The box is the painted name.
    /// A press there belongs to the intent.
    fn intent_name_hits(sx: f32, sy: f32, id: &str, x: f32, y: f32) -> bool {
        let size = face_layout(INTENT_LETTER);
        let letters = id.chars().count().max(1) as f32;
        let left = sx + 8.0;
        let top = sy - 8.0;
        let wide = size * letters;
        let high = size + 8.0;
        x >= left && x < left + wide && y >= top && y < top + high
    }

    /// The meat letters sit eighteen units right and four down from the stone.
    /// The face is sixteen layout units. The box covers those letters, including one extra em.
    fn meat_letter_hits(wx: f32, wy: f32, word: &str, x: f32, y: f32) -> bool {
        let size = face_layout(MEAT_LETTER);
        let letters = word.chars().count().max(1) as f32;
        let left = wx + 18.0;
        let top = wy + 4.0;
        let wide = size * letters + size;
        let high = size + 8.0;
        x >= left && x < left + wide && y >= top && y < top + high
    }

    /// The stamp of one painted field. A later show with the same stamp paints the keep.
    /// The host allow-list for this frame. REICHENBACH reads it. WHOLE clears the lens.
    pub(crate) fn seat_filter(&mut self, reichenbach: bool, allowed: Vec<String>) {
        self.reichenbach = reichenbach;
        self.allowed = allowed;
    }

    /// An orange oval three layout units outside a node the sink will not carry.
    /// A selected node draws the electric blue stroke on that same oval.
    /// The stroke stays one screen pixel. The model stays.
    // @aa-sdd L40 aetheris-plan-f-427.001.md FINESSE:f-427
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
        let d = if model.has_intent(id) {
            lens.glyph_span(model, id) as f32
        } else {
            28.0
        };
        let d_px = d * scale;
        let center = lens.map(rect, sx, sy);
        let alpha = if model.excluded(id) || model.disabled(id) {
            1.0
        } else if model.quiet(id) {
            0.28
        } else {
            1.0
        };
        let radius = d_px / 2.0 + 3.0 * scale;
        painter.circle_stroke(
            center,
            radius,
            egui::Stroke::new(1.0, with_alpha(rgb(FRAME), alpha)),
        );
        if picked.iter().any(|held| held == id) {
            painter.circle_stroke(
                center,
                radius,
                // The ring stays two screen pixels. The circle is already smooth.
                // @aa-sdd L40 aetheris-plan-f-450.001.md FINESSE:f-450
                // @aa-sdd L40 aetheris-plan-f-453.001.md FINESSE:f-453
                egui::Stroke::new(2.0, with_alpha(rgb(SELECT), alpha)),
            );
        }
    }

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

    /// The dragged id, and its meat words when that id is an intent.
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

    /// The plate and the live field differ only by the dragged coordinates.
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

    fn live_place(&self, id: &str, seats: &[Seat]) -> Option<(i32, i32)> {
        if let Some(node) = self.close.iter().find(|node| node.id == id) {
            return Some((node.x, node.y));
        }
        seats.iter().find(|seat| seat.id == id).map(|seat| (seat.x, seat.y))
    }

    /// Screen pixels from the gathered seat to the live seat. An unknown id stays put.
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

    /// The dragged group is still inside the gathered clip plus one viewport.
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
    pub(crate) fn arm_field(&mut self, on: bool) {
        self.defer_field = on;
    }

    pub(crate) fn take_field_ask(&mut self) -> Option<FieldAsk> {
        self.field_ask.take()
    }

    /// The picture lane posted this list. The UI thread reads it and does not walk the model.
    // @aa-sdd L40 aetheris-plan-f-437.001.md FINESSE:f-437
    pub(crate) fn store_hits(&mut self, hits: Vec<HitMark>, edges: Vec<HitEdge>) {
        self.hits = hits;
        self.hit_edges = edges;
        self.hit_ready = true;
    }

    fn posted_reads(&self) -> bool {
        self.defer_field && self.hit_ready && crate::lane::on_ui()
    }

    fn posted_node(&self, x: f32, y: f32, intents_only: bool) -> Option<String> {
        let mut found: Option<(String, i32)> = None;
        for mark in &self.hits {
            if mark.meat {
                continue;
            }
            let on_glyph = (x - mark.x).abs() <= mark.reach && (y - mark.y).abs() <= mark.reach;
            let on_name = Self::intent_name_hits(mark.x, mark.y, &mark.id, x, y);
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
            let on_stone = (x - mark.x).abs() <= 24.0 && (y - mark.y).abs() <= 16.0;
            let on_letters = Self::meat_letter_hits(mark.x, mark.y, &mark.id, x, y);
            if on_stone || on_letters {
                return Some(mark.id.clone());
            }
        }
        None
    }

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
    pub(crate) fn field_waiting(&self) -> bool {
        self.defer_field
            && self.content_ask
            && self.field_asked != 0
            && self.keep_stamp != self.field_asked
            && self.field_plate.as_ref().map(|plate| plate.stamp) != Some(self.field_asked)
    }

    /// The kept plate moves with the screen origin. A dragged seat moves its own marks.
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

    fn within_plate_margin(&self, rect: egui::Rect) -> bool {
        let Some(plate) = &self.field_plate else {
            return false;
        };
        within_margin(plate.rect, plate.clip, rect)
    }

    fn view_ask_covers(&self, rect: egui::Rect) -> bool {
        self.view_open && within_margin(self.asked_rect, self.asked_clip, rect)
    }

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

    fn field_lens(&self) -> FieldLens {
        FieldLens {
            zoom: self.zoom,
            pan_x: self.pan_x,
            pan_y: self.pan_y,
            shift_x: self.shift_x,
            shift_y: self.shift_y,
            reach: self.reach.clone(),
            close_for: self.close_for.clone(),
            close: self.close.clone(),
            as_ui: crate::lane::on_ui(),
        }
    }

    fn paint_nodes(&self, painter: &egui::Painter, rect: egui::Rect, model: &GraphModel, seats: &[Seat], picked: &[String]) {
        let draws = gather_field(&self.field_lens(), rect, painter.clip_rect(), model, seats, picked);
        emit_field(painter, &draws);
    }

    /// The intent ring and its name. A miss on both leaves the glyph out of the walk.
    fn intent_mark(&self, rect: egui::Rect, x: f32, y: f32, span: f32, label: &str) -> egui::Rect {
        let geom = geom_of(self.zoom);
        let face = scale_of(self.zoom);
        let center = self.map(rect, x, y);
        let px = span * geom;
        let disk = egui::Rect::from_center_size(center, egui::vec2(px, px));
        let name_at = self.map(rect, x + 8.0, y - 8.0);
        let wide = label.chars().count() as f32 * INTENT_LETTER * face;
        let name = egui::Rect::from_min_size(name_at, egui::vec2(wide.max(1.0), (INTENT_LETTER * face).max(1.0)));
        disk.union(name)
    }

    /// The meat stone and its letters.
    fn meat_mark(&self, rect: egui::Rect, x: f32, y: f32, label: &str) -> egui::Rect {
        let geom = geom_of(self.zoom);
        let face = scale_of(self.zoom);
        let at = self.map(rect, x, y);
        let word_px = 28.0 * geom;
        let stone = egui::Rect::from_center_size(at, egui::vec2(word_px, word_px));
        let text_at = self.map(rect, x + 18.0, y + 4.0);
        let wide = label.chars().count() as f32 * MEAT_LETTER * face;
        let text = egui::Rect::from_min_size(text_at, egui::vec2(wide.max(1.0), (MEAT_LETTER * face).max(1.0)));
        stone.union(text)
    }

    /// The segment box. A stroke that misses the portal stays out of the walk.
    fn segment_mark(&self, rect: egui::Rect, from: (f32, f32), to: (f32, f32)) -> egui::Rect {
        let start = self.map(rect, from.0, from.1);
        let end = self.map(rect, to.0, to.1);
        egui::Rect::from_two_pos(start, end).expand(4.0)
    }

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

fn seat_of(seats: &[Seat], id: &str) -> Option<(f32, f32)> {
    seats
        .iter()
        .find(|seat| seat.id == id)
        .map(|seat| (seat.x as f32, seat.y as f32))
}

fn layout_xy(seats: &[Seat], id: &str) -> (i32, i32) {
    seats
        .iter()
        .find(|seat| seat.id == id)
        .map(|seat| (seat.x, seat.y))
        .unwrap_or((0, 0))
}

fn mix(hash: u64, value: u64) -> u64 {
    hash.wrapping_mul(31).wrapping_add(value)
}

fn mix_str(hash: u64, text: &str) -> u64 {
    let mut hash = mix(hash, text.len() as u64);
    for byte in text.bytes() {
        hash = mix(hash, byte as u64);
    }
    hash
}

fn mix_i(hash: u64, value: i32) -> u64 {
    mix(hash, value as u32 as u64)
}

fn mix_f(hash: u64, value: f32) -> u64 {
    mix(hash, value.to_bits() as u64)
}

fn mix_span(mut hash: u64, rect: egui::Rect) -> u64 {
    hash = mix_f(hash, rect.width());
    mix_f(hash, rect.height())
}

/// One viewport on each side. A zero clip keeps a zero margin.
fn within_margin(origin: egui::Rect, clip: egui::Rect, rect: egui::Rect) -> bool {
    let dx = (rect.min.x - origin.min.x).abs();
    let dy = (rect.min.y - origin.min.y).abs();
    dx <= clip.width() && dy <= clip.height()
}

fn expand_clip(clip: egui::Rect) -> egui::Rect {
    clip.expand2(egui::vec2(clip.width(), clip.height()))
}

/// A glyph or a stroke that meets the portal is in the walk.
fn portal_holds(clip: egui::Rect, mark: egui::Rect) -> bool {
    clip.intersects(mark)
}

fn paint_len(painter: &egui::Painter) -> usize {
    painter.ctx().graphics(|layers| {
        layers
            .get(painter.layer_id())
            .map(|list| list.all_entries().len())
            .unwrap_or(0)
    })
}

fn harvest_shapes(painter: &egui::Painter, from: usize) -> Vec<egui::Shape> {
    painter.ctx().graphics(|layers| {
        layers
            .get(painter.layer_id())
            .map(|list| list.all_entries().skip(from).map(|clipped| clipped.shape.clone()).collect())
            .unwrap_or_default()
    })
}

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
/// A missing size reads 100. A size below 1 reads 1. A size above 100 reads 100.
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
pub fn palette_hex(index: i32, span: i32) -> String {
    let size = clamp_span(i64::from(span));
    let at = index.rem_euclid(size);
    if at < RING.len() as i32 {
        return RING[at as usize].to_string();
    }
    hsv_hex(at)
}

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
/// A mood aim stays uncolored. A stored color stays that color.
/// `last` is the previous index, or -1 when none has been handed out.
/// The return value is the last index after this pass.
pub fn seal_palette(model: &mut GraphModel, last: i32, span: i32) -> i32 {
    seal_palette_with(model, last, span, &[])
}

/// Stores the next palette color. A slot table supplies the color when it holds that index.
/// An empty table uses the generated color. A changed slot keeps the color the chooser stored.
// @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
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

fn lift(ink: [u8; 3], amount: f32) -> [u8; 3] {
    ink.map(|channel| {
        (channel as f32 + (255.0 - channel as f32) * amount)
            .round()
            .clamp(0.0, 255.0) as u8
    })
}

fn shade(ink: [u8; 3], keep: f32) -> [u8; 3] {
    ink.map(|channel| (channel as f32 * keep).round().clamp(0.0, 255.0) as u8)
}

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

fn paint_stone(painter: &egui::Painter, rect: egui::Rect, ink: [u8; 3], chosen: bool, scale: f32) {
    let kept = if chosen { 0.58 } else { 0.72 };
    let corner = stone_corner(rect.width().min(rect.height()), scale);
    painter.rect_filled(rect, corner, rgb(shade(ink, kept)));
    painter.rect_filled(
        egui::Rect::from_min_size(rect.min, egui::vec2(rect.width() * 0.5, rect.height() * 0.5)),
        corner,
        with_alpha(rgb(lift(ink, if chosen { 0.94 } else { 0.86 })), if chosen { 0.67 } else { 0.49 }),
    );
}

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

fn with_alpha(color: egui::Color32, alpha: f32) -> egui::Color32 {
    let byte = (alpha.clamp(0.0, 1.0) * 255.0) as u8;
    egui::Color32::from_rgba_unmultiplied(color.r(), color.g(), color.b(), byte)
}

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
    Select { center: egui::Pos2, radius: f32, width: f32, color: egui::Color32, seat: String },
    Slash { center: egui::Pos2, w: f32, h: f32, scale: f32, seat: String },
    Stone { rect: egui::Rect, ink: [u8; 3], chosen: bool, scale: f32, seat: String },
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

    fn draw_at(&self, model: &GraphModel, seats: &[Seat], id: &str) -> Option<(f32, f32)> {
        if !model.shown(self.close_for.as_deref(), id) {
            return None;
        }
        if let Some(row) = self.close.iter().find(|row| row.id == id) {
            return Some((row.x as f32, row.y as f32));
        }
        seat_of(seats, id)
    }

    fn map(&self, rect: egui::Rect, x: f32, y: f32) -> egui::Pos2 {
        let scale = geom_of(self.zoom);
        rect.min
            + egui::vec2(
                (ORIGIN_X + self.pan_x as f32 + self.shift_x as f32 + x) * scale,
                (ORIGIN_Y + self.pan_y as f32 + self.shift_y as f32 + y) * scale,
            )
    }

    fn intent_mark(&self, rect: egui::Rect, x: f32, y: f32, span: f32, label: &str) -> egui::Rect {
        let geom = geom_of(self.zoom);
        let face = scale_of(self.zoom);
        let center = self.map(rect, x, y);
        let px = span * geom;
        let disk = egui::Rect::from_center_size(center, egui::vec2(px, px));
        let name_at = self.map(rect, x + 8.0, y - 8.0);
        let wide = label.chars().count() as f32 * INTENT_LETTER * face;
        let name = egui::Rect::from_min_size(name_at, egui::vec2(wide.max(1.0), (INTENT_LETTER * face).max(1.0)));
        disk.union(name)
    }

    fn meat_mark(&self, rect: egui::Rect, x: f32, y: f32, label: &str) -> egui::Rect {
        let geom = geom_of(self.zoom);
        let face = scale_of(self.zoom);
        let at = self.map(rect, x, y);
        let word_px = 28.0 * geom;
        let stone = egui::Rect::from_center_size(at, egui::vec2(word_px, word_px));
        let text_at = self.map(rect, x + 18.0, y + 4.0);
        let wide = label.chars().count() as f32 * MEAT_LETTER * face;
        let text = egui::Rect::from_min_size(text_at, egui::vec2(wide.max(1.0), (MEAT_LETTER * face).max(1.0)));
        stone.union(text)
    }

    fn segment_mark(&self, rect: egui::Rect, from: (f32, f32), to: (f32, f32)) -> egui::Rect {
        let start = self.map(rect, from.0, from.1);
        let end = self.map(rect, to.0, to.1);
        egui::Rect::from_two_pos(start, end).expand(4.0)
    }
}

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

/// The hit list for one field. The picture lane builds it. The UI thread reads it.
// @aa-sdd L40 aetheris-plan-f-437.001.md FINESSE:f-437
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
            hits.push(HitMark {
                id: word.word.clone(),
                x,
                y,
                reach: 16.0,
                meat: true,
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
        let face = scale_of(lens.zoom);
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
                draws.push(FieldDraw::Select {
                    center,
                    radius: d_px / 2.0 + 3.0 * scale,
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
                at: lens.map(rect, sx + 8.0, sy - 8.0),
                text: node.clone(),
                size: INTENT_LETTER * face,
                seat: node.clone(),
            });
        }
        if let Some(intent) = model.intent(&node) {
            for word in &intent.words {
                let Some((wx, wy)) = lens.draw_at(model, seats, &word.word) else {
                    continue;
                };
                if !portal_holds(clip, lens.meat_mark(rect, wx, wy, &word.word)) {
                    continue;
                }
                let at = lens.map(rect, wx, wy);
                let word_px = 28.0 * scale;
                draws.push(FieldDraw::Stone {
                    rect: egui::Rect::from_center_size(at, egui::vec2(word_px, word_px)),
                    ink,
                    chosen,
                    scale,
                    seat: word.word.clone(),
                });
                draws.push(FieldDraw::Label {
                    at: lens.map(rect, wx + 18.0, wy + 4.0),
                    text: word.word.clone(),
                    size: MEAT_LETTER * face,
                    seat: word.word.clone(),
                });
            }
        }
    }
    draws
}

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
    let scale = geom_of(lens.zoom);
    let start_rim = lens.glyph_span(model, from_id).max(16) as f32 * 0.5 * scale;
    let stop_rim = lens.glyph_span(model, to_id).max(16) as f32 * 0.5 * scale;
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

fn held_place(id: &str, seats: &[Seat], close: &[CloseSnap]) -> Option<(i32, i32)> {
    if let Some(node) = close.iter().find(|node| node.id == id) {
        return Some((node.x, node.y));
    }
    seats.iter().find(|seat| seat.id == id).map(|seat| (seat.x, seat.y))
}

/// The origin shift plus the seat shift. `t` is 0 on `from` and 1 on `to`.
fn along<F: Fn(&str) -> egui::Vec2>(origin: egui::Vec2, from: &str, to: &str, t: f32, seat_at: &F) -> egui::Vec2 {
    let start = seat_at(from);
    let end = if to.is_empty() { egui::Vec2::ZERO } else { seat_at(to) };
    origin + start * (1.0 - t) + end * t
}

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
        FieldDraw::Select { center, radius, seat, .. } => {
            let delta = along(origin, seat, "", 0.0, seat_at);
            Some(egui::Rect::from_center_size(*center + delta, egui::vec2(*radius * 2.0, *radius * 2.0)))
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

fn emit_field(painter: &egui::Painter, draws: &[FieldDraw]) {
    emit_moved(painter, draws, egui::Vec2::ZERO, egui::Rect::ZERO, false, &|_| egui::Vec2::ZERO);
}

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
            FieldDraw::Select { center, radius, width, color, seat } => {
                painter.circle_stroke(
                    *center + along(origin, seat, "", 0.0, seat_at),
                    *radius,
                    egui::Stroke::new(*width, *color),
                );
            }
            FieldDraw::Slash { center, w, h, scale, seat } => {
                paint_slash(painter, *center + along(origin, seat, "", 0.0, seat_at), *w, *h, *scale);
            }
            FieldDraw::Stone { rect, ink, chosen, scale, seat } => {
                let delta = along(origin, seat, "", 0.0, seat_at);
                let moved = egui::Rect::from_min_max(rect.min + delta, rect.max + delta);
                paint_stone(painter, moved, *ink, *chosen, *scale);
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

    #[test]
    fn the_ui_lane_reads_the_posted_span() {
        struct Guard;
        impl Drop for Guard {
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

    #[test]
    fn a_hit_reads_the_posted_list() {
        struct Guard;
        impl Drop for Guard {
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
            }],
            Vec::new(),
        );
        let model = GraphModel::new("hit");
        assert_eq!(model.intent_count(), 0);
        let rect = egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(800.0, 600.0));
        let pos = egui::pos2(97.5, 60.0);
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
            pan_x: 0,
            pan_y: 0,
            shift_x: 0,
            shift_y: 0,
            reach: std::collections::HashMap::new(),
            close_for: None,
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

    #[test]
    fn pt16_laid_truncates() {
        assert_eq!(laid(150, 100), 400);
        assert_eq!(laid(50, 200), 66);
        assert_eq!(laid(3, 400), 2);
    }

    #[test]
    fn displayed_hundred_is_the_old_fifty() {
        assert!((scale_of(100) - 0.5).abs() < 0.001);
        assert!((scale_of(200) - 1.0).abs() < 0.001);
        assert!((scale_of(50) - 0.25).abs() < 0.001);
    }

    /// Stones, rings, and seats at displayed 100 match the size the dial used to call 75.
    /// Letters paint at half the prior hundred face.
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
            pan_x: 0,
            pan_y: 0,
            shift_x: 0,
            shift_y: 0,
            reach: std::collections::HashMap::new(),
            close_for: None,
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
        assert!((stone.expect("stone") - 28.0 * geom_of(100)).abs() < 0.01);
        assert!((ring.expect("ring") - intent_diameter(0) as f32 * geom_of(100)).abs() < 0.01);
        assert!((intent.expect("intent") - 10.0).abs() < 0.01);
        assert!((meat.expect("meat") - 8.0).abs() < 0.01);
    }

    #[test]
    fn pt15_slash_pad_and_shadow_rule() {
        assert_eq!(slash_pad(12), 6);
        assert_eq!(slash_pad(60), 10);
        assert_eq!(slash_thick(60), 7);
    }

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
    #[test]
    fn the_egui_thread_paints_the_field() {
        // @aa-sdd L40 aetheris-plan-f-394.001.md FINESSE:f-394
        struct Guard;
        impl Drop for Guard {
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
    #[test]
    fn the_quiet_show_paints_the_keep() {
        // @aa-sdd L40 aetheris-plan-f-395.001.md FINESSE:f-395
        struct Guard;
        impl Drop for Guard {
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
    #[test]
    fn a_stamp_miss_paints_the_last_plate() {
        struct Guard;
        impl Drop for Guard {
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
    #[test]
    fn a_rect_shift_sets_no_field_ask() {
        // @aa-sdd L40 aetheris-plan-f-429.001.md FINESSE:f-429
        struct Guard;
        impl Drop for Guard {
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
    #[test]
    fn a_seat_change_still_asks() {
        // @aa-sdd L40 aetheris-plan-f-429.001.md FINESSE:f-429
        struct Guard;
        impl Drop for Guard {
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
    #[test]
    fn a_margin_glyph_enters_on_the_shift() {
        // @aa-sdd L40 aetheris-plan-f-429.001.md FINESSE:f-429
        struct Guard;
        impl Drop for Guard {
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
    #[test]
    fn a_drag_shifts_the_mark_it_owns() {
        // @aa-sdd L40 aetheris-plan-f-430.001.md FINESSE:f-430
        struct Guard;
        impl Drop for Guard {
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
    #[test]
    fn a_drag_shifts_one_end() {
        // @aa-sdd L40 aetheris-plan-f-430.001.md FINESSE:f-430
        struct Guard;
        impl Drop for Guard {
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
    #[test]
    fn a_drag_past_the_margin_asks_once() {
        // @aa-sdd L40 aetheris-plan-f-430.001.md FINESSE:f-430
        struct Guard;
        impl Drop for Guard {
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

    fn seat_by<'a>(seats: &'a mut [Seat], id: &str) -> &'a mut Seat {
        seats.iter_mut().find(|seat| seat.id == id).expect(id)
    }

    fn word_at(shapes: &[egui::epaint::ClippedShape], word: &str) -> Option<egui::Pos2> {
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

    fn ink_line(shapes: &[egui::epaint::ClippedShape], ink: egui::Color32) -> Option<[egui::Pos2; 2]> {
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
    #[test]
    fn a_glyph_outside_the_portal_stays_out() {
        // @aa-sdd L40 aetheris-plan-f-395.001.md FINESSE:f-395
        struct Guard;
        impl Drop for Guard {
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

    fn count_ink(shapes: &[egui::epaint::ClippedShape], ink: egui::Color32) -> i32 {
        let mut lines = 0;
        for clipped in shapes {
            count_lines(&clipped.shape, ink, &mut lines);
        }
        lines
    }

    fn count_word(shapes: &[egui::epaint::ClippedShape], word: &str) -> i32 {
        let mut found = 0;
        for clipped in shapes {
            count_named(&clipped.shape, word, &mut found);
        }
        found
    }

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

    #[test]
    fn pt17_drag_threshold_is_3() {
        assert!(!is_drag(1, 2));
        assert!(is_drag(2, 2));
    }

    #[test]
    fn darker_divides_each_channel_by_3() {
        assert_eq!(darker([9, 6, 3]), [3, 2, 1]);
    }

    #[test]
    fn chip_and_intent_sizes() {
        assert_eq!(chip_size(), (56, 32));
        assert_eq!(intent_diameter(2), 64);
    }

    #[test]
    fn the_painted_name_is_part_of_the_intent() {
        let outside = GraphPicture::intent_name_hits(0.0, 0.0, "house", 32.0, -4.0);
        assert!(outside);
        assert!(32.0_f32.hypot(4.0) > 24.0);
        assert!(GraphPicture::intent_name_hits(0.0, 0.0, "house", 100.0, 0.0));
        assert!(!GraphPicture::intent_name_hits(0.0, 0.0, "house", -40.0, 40.0));
        assert!(GraphPicture::intent_name_hits(0.0, 0.0, "house", 140.0, 0.0));
        assert!(!GraphPicture::intent_name_hits(0.0, 0.0, "house", 160.0, 0.0));
    }

    #[test]
    fn the_meat_letters_match_the_doubled_face() {
        assert!(GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 80.0, 10.0));
        assert!(GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 120.0, 10.0));
        assert!(!GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 140.0, 10.0));
    }

    fn tip_at(picture: &GraphPicture, rect: egui::Rect, seat_x: i32, seat_y: i32) -> egui::Pos2 {
        let (x, y) = picture.screen_spot(seat_x, seat_y);
        egui::pos2(rect.min.x + x, rect.min.y + y)
    }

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

    fn tip_rows(shapes: &[egui::epaint::ClippedShape], text: &str) -> Option<(usize, f32, bool)> {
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

    fn letter_face(shapes: &[egui::epaint::ClippedShape], word: &str) -> f32 {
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
        assert!((intent - 10.0).abs() < 0.1, "hundred view intent {intent}");
        assert!((meat - 8.0).abs() < 0.1, "hundred view meat {meat}");
        picture.zoom = 200;
        picture.fit_canvas(&model, &seats, egui::vec2(800.0, 600.0));
        let grown = paint_letters(&mut picture, &model, &seats);
        let intent_wide = letter_face(&grown, "house");
        let meat_wide = letter_face(&grown, "bird");
        assert!((intent_wide - intent * 2.0).abs() < 0.1, "zoom intent {intent_wide}");
        assert!((meat_wide - meat * 2.0).abs() < 0.1, "zoom meat {meat_wide}");
    }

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

    #[test]
    fn a_drag_past_three_pixels_is_eleven_layout_units() {
        assert_eq!(drag_units(4.0, 100), 11);
        assert_eq!(drag_units(1.2, 100), 3);
        assert!(!super::is_drag(1, 2));
        assert!(super::is_drag(2, 2));
    }

    #[test]
    fn the_arc_at_90_degrees_moves_up() {
        let (x, y) = arc_point(0.0, 0.0, 10.0, 90.0);
        assert!(x.abs() < 0.01);
        assert!((y + 10.0).abs() < 0.01);
    }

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

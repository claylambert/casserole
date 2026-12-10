//! The picture. The field stays in screen pixels. The node layer scales by zoom / ZOOM_BASIS.
//! The orange frame is the portal. The desk paints that border on the view.

use crate::graph::layout::Seat;
use crate::graph::model::GraphModel;

pub const ORIGIN_X: f32 = 220.0;
pub const ORIGIN_Y: f32 = 160.0;
pub const GROUND: [u8; 3] = [0x0C, 0x0C, 0x0C];
pub const FIELD: [u8; 3] = [0x12, 0x12, 0x12];
pub const FRAME: [u8; 3] = [0xFF, 0x66, 0x00];
/// Swing arc 16 is the diameter. egui stores the radius.
pub const FRAME_RADIUS: u8 = 8;
/// Displayed 100 paints at the size the dial used to call 50. The dial still reads 100.
pub const ZOOM_BASIS: i32 = 200;

pub const LETTER: [u8; 3] = [0xE0, 0xF4, 0xFF];
/// Intent name, in layout units. Screen points are this times the zoom scale.
/// The hundred view paints twenty points.
const INTENT_LETTER: f32 = 40.0;
/// Meat word, in layout units. The stone stays twenty-eight.
/// The hundred view paints sixteen points.
const MEAT_LETTER: f32 = 32.0;
pub const SELECT: [u8; 3] = [0x00, 0xD7, 0xFF];
pub const JOIN: [u8; 3] = [0xFF, 0xC1, 0x4D];
const RING: [&str; 6] = [
    "#6B93FF", "#E879F9", "#00C853", "#D9F26A", "#A07BFF", "#67E8F9",
];
const PALETTE_CAP: i32 = 100;
pub const REFERENT: [u8; 3] = [0xE7, 0xE1, 0xFF];

/// Displayed percent over the basis. One hundred paints at half the old size.
pub fn scale_of(zoom: i32) -> f32 {
    zoom.max(1) as f32 / ZOOM_BASIS as f32
}

/// Integer division. A component pixel becomes a layout coordinate.
pub fn laid(pixel: i32, zoom: i32) -> i32 {
    let zoom = zoom.max(1);
    pixel * ZOOM_BASIS / zoom
}

/// Viewport pixels become layout units, rounded.
pub fn uncomp(pixel: i32, zoom: i32) -> i32 {
    let zoom = zoom.max(1);
    ((pixel as f32) * (ZOOM_BASIS as f32 / zoom as f32)).round() as i32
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
    keep_shapes: Option<Vec<egui::Shape>>,
    /// Walks that called `paint_nodes`. A quiet show leaves this still.
    paint_walks: u64,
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
            keep_shapes: None,
            paint_walks: 0,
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

/// A screen pixel becomes layout units, rounded.
pub fn drag_units(pixel: f32, zoom: i32) -> i32 {
    let zoom = zoom.max(1) as f32;
    (pixel * ZOOM_BASIS as f32 / zoom).round() as i32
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

    pub fn stop_coast(&mut self) {
        self.coast_id = None;
        self.coast_left = 0;
        self.coast_dx = 0;
        self.coast_dy = 0;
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
        let scale = scale_of(self.zoom);
        let x = (pos.x - rect.min.x) / scale - ORIGIN_X - self.pan_x as f32 - self.shift_x as f32;
        let y = (pos.y - rect.min.y) / scale - ORIGIN_Y - self.pan_y as f32 - self.shift_y as f32;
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
        let scale = scale_of(self.zoom);
        let (x, y) = self.spot(seat_x, seat_y);
        (x * scale, y * scale)
    }

    /// The canvas is at least the viewport and at least the seats. It does not shrink below the grown size.
    /// A seat above or left of the margin grows the shift, so the virtual space includes that drag.
    pub fn fit_canvas(&mut self, model: &GraphModel, seats: &[Seat], view: egui::Vec2) {
        let mut min_left = 0;
        let mut min_top = 0;
        let mut max_right = 0;
        let mut max_bottom = 0;
        for seat in seats {
            let Some((x, y)) = self.draw_at(model, seats, &seat.id) else {
                continue;
            };
            let d = self.glyph_span(model, &seat.id);
            let name = seat.id.len() as i32 * 12;
            let sx = ORIGIN_X as i32 + self.pan_x + x as i32;
            let sy = ORIGIN_Y as i32 + self.pan_y + y as i32;
            let left = sx - d / 2;
            let top = sy - d / 2;
            let right = sx + d / 2 + 8 + name;
            let bottom = sy + d / 2 + 24;
            if left < min_left {
                min_left = left;
            }
            if top < min_top {
                min_top = top;
            }
            if right > max_right {
                max_right = right;
            }
            if bottom > max_bottom {
                max_bottom = bottom;
            }
        }
        let need_x = if min_left < 32 { 32 - min_left } else { 0 };
        let need_y = if min_top < 32 { 32 - min_top } else { 0 };
        if need_x > self.shift_x {
            self.shift_x = need_x;
        }
        if need_y > self.shift_y {
            self.shift_y = need_y;
        }
        let zoom = self.zoom.max(1);
        let mut wide = (max_right + self.shift_x + 48).max(640) * zoom / ZOOM_BASIS;
        let mut high = (max_bottom + self.shift_y + 48).max(480) * zoom / ZOOM_BASIS;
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

    /// Draws the field in screen pixels, then the node layer at `zoom / ZOOM_BASIS`.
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
        let stamp = self.field_stamp(model, seats, picked, rect, painter.clip_rect());
        let quiet = self.keep_shapes.is_some() && self.keep_stamp == stamp;
        if quiet {
            if let Some(shapes) = &self.keep_shapes {
                for shape in shapes {
                    painter.add(shape.clone());
                }
            }
        } else {
            let before = paint_len(&painter);
            self.paint_nodes(&painter, rect, model, seats, picked);
            self.paint_walks = self.paint_walks.saturating_add(1);
            self.keep_stamp = stamp;
            self.keep_shapes = Some(harvest_shapes(&painter, before));
        }
        let mut nudge = None;
        let mut pan = None;
        // The disk that was painted is the drag target.
        // A discarded pass lays that disk out in the wrong place and used to freeze an empty id.
        let claimed = self.claim_glyph(ui, rect, model, seats);
        let active = claimed
            .as_ref()
            .map(|(_, glyph)| glyph.clone())
            .unwrap_or_else(|| response.clone());
        let primary_down = ui.input(|input| input.pointer.button_down(egui::PointerButton::Primary));
        if primary_down && active.is_pointer_button_down_on() && !self.press_seen {
            self.stop_coast();
            self.press_seen = true;
            // Ctrl and command are the same key the pick already uses.
            // That press scrolls the picture for the whole hold, glyph or empty ground.
            let canvas = ui.input(|input| input.modifiers.ctrl || input.modifiers.command);
            self.canvas_hold = canvas;
            if canvas {
                self.drag_id = None;
            } else if let Some((id, _)) = &claimed {
                self.drag_id = Some(id.clone());
            } else {
                self.drag_id = self.sample_glyph(ui, &active, rect, model, seats, picked);
            }
        } else if primary_down
            && active.is_pointer_button_down_on()
            && !self.canvas_hold
            && self.drag_id.is_none()
            && !self.armed
        {
            // The first pass can miss. Keep looking until the drag arms.
            if let Some((id, _)) = &claimed {
                self.drag_id = Some(id.clone());
            } else {
                self.drag_id = self.sample_glyph(ui, &active, rect, model, seats, picked);
            }
        }
        if active.dragged() {
            let delta = active.drag_delta();
            self.travel += delta.x.abs() + delta.y.abs();
            if self.travel > 3.0 {
                self.armed = true;
            }
            if self.armed {
                if self.canvas_hold {
                    if delta.x != 0.0 || delta.y != 0.0 {
                        pan = Some((delta.x, delta.y));
                    }
                } else if let Some(id) = self.drag_id.clone() {
                    let dx = drag_units(delta.x, self.zoom);
                    let dy = drag_units(delta.y, self.zoom);
                    if dx != 0 || dy != 0 {
                        nudge = Some((id, dx, dy));
                    }
                }
            }
        }
        if active.drag_stopped() {
            if self.armed {
                if let Some(id) = self.drag_id.clone() {
                    let sign_x = if nudge.as_ref().is_some_and(|(_, dx, _)| *dx < 0) { -16 } else { 16 };
                    let sign_y = if nudge.as_ref().is_some_and(|(_, _, dy)| *dy < 0) { -16 } else { 16 };
                    if nudge.as_ref().is_some_and(|(_, dx, _)| *dx != 0) {
                        self.coast_dx = sign_x;
                    }
                    if nudge.as_ref().is_some_and(|(_, _, dy)| *dy != 0) {
                        self.coast_dy = sign_y;
                    }
                    if self.coast_dx != 0 || self.coast_dy != 0 {
                        self.coast_id = Some(id);
                        self.coast_left = 6;
                    }
                }
            }
            self.drag_id = None;
            self.travel = 0.0;
            self.armed = false;
        }
        if !primary_down {
            self.press_seen = false;
            self.canvas_hold = false;
        }
        if nudge.is_none() && self.coast_left > 0 {
            if let Some(id) = self.coast_id.clone() {
                nudge = Some((id, self.coast_dx, self.coast_dy));
                self.coast_left -= 1;
                ui.ctx().request_repaint_after(std::time::Duration::from_millis(32));
            }
        }
        if self.coast_left <= 0 {
            self.coast_id = None;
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
            self.drag_id = None;
            self.armed = false;
            self.travel = 0.0;
            self.coast_id = None;
            self.coast_left = 0;
            self.coast_dx = 0;
            self.coast_dy = 0;
        }
        // Exclude and Color belong to an intent. A meat word and empty ground do not open that menu.
        let menu = if active.secondary_clicked() {
            pointer.and_then(|pos| self.intent_at(rect, pos, model, seats).map(|id| (id, pos)))
        } else {
            None
        };
        let named = if let Some((id, _)) = &claimed {
            Some(id.clone())
        } else {
            pointer.and_then(|pos| self.hit(rect, pos, model, seats, picked))
        };
        let select = if focus_name.is_some() {
            focus_name.clone()
        } else if active.clicked() && !self.armed && menu.is_none() {
            named.clone()
        } else {
            None
        };
        // A plain click reports the place on this canvas. A double-click leaves that place empty.
        let place = if active.clicked() && !self.armed && focus_name.is_none() && menu.is_none() {
            pointer.map(|pos| self.canvas_at(rect, pos))
        } else {
            None
        };
        if !primary_down {
            self.tip_node(ui, rect, model, seats);
        }
        Stroke {
            select,
            more,
            focus: focus_name.is_some(),
            menu,
            nudge,
            pan,
            place,
        }
    }

    /// The pointer, as a layout place on this canvas. The origin and the pan leave the seat.
    fn canvas_at(&self, rect: egui::Rect, pos: egui::Pos2) -> (i32, i32) {
        let scale = scale_of(self.zoom).max(0.01);
        let x = (pos.x - rect.min.x) / scale - ORIGIN_X - self.pan_x as f32 - self.shift_x as f32;
        let y = (pos.y - rect.min.y) / scale - ORIGIN_Y - self.pan_y as f32 - self.shift_y as f32;
        (x.round() as i32, y.round() as i32)
    }

    /// The press point, then the interaction point. The press point is where the button went down.
    fn sample_glyph(
        &self,
        ui: &egui::Ui,
        response: &egui::Response,
        rect: egui::Rect,
        model: &GraphModel,
        seats: &[Seat],
        picked: &[String],
    ) -> Option<String> {
        if let Some(mut pos) = ui.input(|input| input.pointer.press_origin()) {
            if let Some(from_global) = response.ctx.layer_transform_from_global(response.layer_id) {
                pos = from_global * pos;
            }
            if let Some(id) = self.hit(rect, pos, model, seats, picked) {
                return Some(id);
            }
        }
        response
            .interact_pointer_pos()
            .and_then(|pos| self.hit(rect, pos, model, seats, picked))
    }

    fn hot_square(&self, rect: egui::Rect, x: f32, y: f32, half_layout: f32) -> egui::Rect {
        let center = self.map(rect, x, y);
        let half = half_layout * scale_of(self.zoom);
        egui::Rect::from_center_size(center, egui::vec2(half * 2.0, half * 2.0))
    }

    /// Each painted disk and meat stone is its own drag target.
    /// A larger disk is registered first, so a smaller one on top keeps the pointer.
    fn claim_glyph(
        &self,
        ui: &egui::Ui,
        rect: egui::Rect,
        model: &GraphModel,
        seats: &[Seat],
    ) -> Option<(String, egui::Response)> {
        let mut spots: Vec<(String, egui::Rect, i32)> = Vec::new();
        for node in model.intent_ids() {
            let Some((sx, sy)) = self.draw_at(model, seats, &node) else {
                continue;
            };
            let d = self.glyph_span(model, &node);
            let reach = d as f32 / 2.0 + 5.0;
            spots.push((node.clone(), self.hot_square(rect, sx, sy, reach), d * d));
            let Some(intent) = model.intent(&node) else {
                continue;
            };
            for word in &intent.words {
                if spots.iter().any(|(id, _, _)| id == &word.word) {
                    continue;
                }
                let Some((wx, wy)) = self.draw_at(model, seats, &word.word) else {
                    continue;
                };
                let hot = self.hot_square(rect, wx, wy, 24.0);
                let tall = egui::Rect::from_center_size(
                    hot.center(),
                    egui::vec2(hot.width(), 32.0 * scale_of(self.zoom)),
                );
                spots.push((word.word.clone(), tall, 28 * 28));
            }
        }
        spots.sort_by(|left, right| right.2.cmp(&left.2));
        let mut claimed = None;
        for (id, hot, _) in spots {
            if !hot.is_finite() {
                continue;
            }
            let response = ui.interact(
                hot,
                ui.scope_id().with(("glyph", id.as_str())),
                egui::Sense::click_and_drag(),
            );
            if response.dragged()
                || response.drag_started()
                || response.drag_stopped()
                || response.is_pointer_button_down_on()
                || response.clicked()
                || response.secondary_clicked()
                || response.double_clicked()
            {
                claimed = Some((id, response));
            }
        }
        claimed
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
        let scale = scale_of(self.zoom);
        let x = (pos.x - rect.min.x) / scale - ORIGIN_X - self.pan_x as f32 - self.shift_x as f32;
        let y = (pos.y - rect.min.y) / scale - ORIGIN_Y - self.pan_y as f32 - self.shift_y as f32;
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

    /// A hover names the node. Empty ground shows the drop sentence. A drag leaves the tip down.
    /// An intent adds the row turns:. Each row stays on one line. The words do not wrap.
    fn tip_node(&self, ui: &mut egui::Ui, rect: egui::Rect, model: &GraphModel, seats: &[Seat]) {
        let Some(mut pos) = ui.input(|input| input.pointer.hover_pos()) else {
            return;
        };
        if let Some(from_global) = ui.ctx().layer_transform_from_global(ui.layer_id()) {
            pos = from_global * pos;
        }
        if !rect.contains(pos) {
            return;
        }
        let name = self.hover_label(rect, pos, model, seats);
        egui::Tooltip::always_open(ui.ctx().clone(), ui.layer_id(), ui.scope_id().with("node-tip"), pos)
            .at_pointer()
            .gap(12.0)
            .show(|tip| {
                tip.spacing_mut().item_spacing.y = 2.0;
                for row in name.split('\n') {
                    line_tip(tip, row);
                }
            });
    }

    /// The words under the pointer.
    /// An intent names itself, then the row turns:.
    /// A meat word names itself. Empty ground names the drop.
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
            None => "The drop keeps the position".to_string(),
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
    /// The face is forty layout units. The box is the painted name.
    /// A press there belongs to the intent.
    fn intent_name_hits(sx: f32, sy: f32, id: &str, x: f32, y: f32) -> bool {
        let size = INTENT_LETTER;
        let letters = id.chars().count().max(1) as f32;
        let left = sx + 8.0;
        let top = sy - 8.0;
        let wide = size * letters;
        let high = size + 8.0;
        x >= left && x < left + wide && y >= top && y < top + high
    }

    /// The meat letters sit eighteen units right and four down from the stone.
    /// The face is thirty-two layout units. The box covers those letters, including one extra em.
    fn meat_letter_hits(wx: f32, wy: f32, word: &str, x: f32, y: f32) -> bool {
        let size = MEAT_LETTER;
        let letters = word.chars().count().max(1) as f32;
        let left = wx + 18.0;
        let top = wy + 4.0;
        let wide = size * letters + size;
        let high = size + 8.0;
        x >= left && x < left + wide && y >= top && y < top + high
    }

    /// The stamp of one painted field. A later show with the same stamp paints the keep.
    fn field_stamp(
        &self,
        model: &GraphModel,
        seats: &[Seat],
        picked: &[String],
        rect: egui::Rect,
        clip: egui::Rect,
    ) -> u64 {
        // @aa-sdd L40 aetheris-plan-f-395.001.md FINESSE:f-395
        let mut hash = model_stamp(model);
        hash = mix(hash, self.reach_stamp);
        hash = mix(hash, if model.mood_live() { 1 } else { 0 });
        for id in model.intent_ids() {
            hash = mix_str(hash, &id);
            hash = mix(hash, flag_bits(model, &id));
            hash = mix_str(hash, model.color(&id).unwrap_or(""));
            if let Some(intent) = model.intent(&id) {
                for word in &intent.words {
                    hash = mix_str(hash, &word.word);
                    hash = mix_str(hash, &word.referent);
                    hash = mix_str(hash, model.tether(&word.word).unwrap_or(""));
                    for end in model.word_edges(&word.word) {
                        hash = mix_str(hash, &end);
                    }
                }
            }
            for relation in crate::graph::model::RELATIONS {
                hash = mix_str(hash, relation);
                for target in model.targets(&id, relation) {
                    hash = mix_str(hash, &target);
                }
            }
            for mate in model.referent_mates(&id) {
                hash = mix_str(hash, &mate);
            }
        }
        for (from_name, relation, to_name) in model.held_edges() {
            hash = mix_str(hash, &from_name);
            hash = mix_str(hash, &relation);
            hash = mix_str(hash, &to_name);
        }
        for seat in seats {
            hash = mix_str(hash, &seat.id);
            hash = mix_i(hash, seat.x);
            hash = mix_i(hash, seat.y);
        }
        hash = mix_i(hash, self.zoom);
        hash = mix_i(hash, self.pan_x);
        hash = mix_i(hash, self.pan_y);
        hash = mix_i(hash, self.shift_x);
        hash = mix_i(hash, self.shift_y);
        hash = mix_str(hash, self.close_for.as_deref().unwrap_or(""));
        for node in &self.close {
            hash = mix_str(hash, &node.id);
            hash = mix_i(hash, node.x);
            hash = mix_i(hash, node.y);
            hash = mix(hash, if node.held { 1 } else { 0 });
        }
        for id in picked {
            hash = mix_str(hash, id);
        }
        hash = mix_rect(hash, rect);
        mix_rect(hash, clip)
    }

    fn paint_nodes(&self, painter: &egui::Painter, rect: egui::Rect, model: &GraphModel, seats: &[Seat], picked: &[String]) {
        let clip = painter.clip_rect();
        for (from_name, relation, to_name) in model.held_edges() {
            if model.has_intent(&from_name) {
                continue;
            }
            let Some(from) = self.draw_at(model, seats, &from_name) else {
                continue;
            };
            let Some(to) = self.draw_at(model, seats, &to_name) else {
                continue;
            };
            if !portal_holds(clip, self.segment_mark(rect, from, to)) {
                continue;
            }
            let mut ink = relation_ink(&relation);
            if model.excluded(&from_name) || model.disabled(&from_name) || model.excluded(&to_name) || model.disabled(&to_name)
            {
                ink = darker(ink);
            }
            self.paint_link(painter, rect, model, &from_name, &to_name, from, to, ink, false);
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
                    if !portal_holds(clip, self.segment_mark(rect, from, to)) {
                        continue;
                    }
                    let mut ink = relation_ink(relation);
                    if model.excluded(&node) || model.disabled(&node) || model.excluded(&target) || model.disabled(&target)
                    {
                        ink = darker(ink);
                    }
                    self.paint_link(painter, rect, model, &node, &target, from, to, ink, false);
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
                        if !portal_holds(clip, self.segment_mark(rect, from_word, to)) {
                            continue;
                        }
                        let mut ink = ink_of(model, &end);
                        if model.excluded(&end) || model.disabled(&end) {
                            ink = darker(ink);
                        }
                        self.paint_link(painter, rect, model, &word.word, &end, from_word, to, ink, false);
                    }
                }
            }
            if picked.iter().any(|id| id == &node) {
                for mate in model.referent_mates(&node) {
                    let Some(to) = self.draw_at(model, seats, &mate) else {
                        continue;
                    };
                    if !portal_holds(clip, self.segment_mark(rect, from, to)) {
                        continue;
                    }
                    self.paint_link(painter, rect, model, &node, &mate, from, to, REFERENT, true);
                }
            }
        }
        for node in model.intent_ids() {
            let Some((sx, sy)) = self.draw_at(model, seats, &node) else {
                continue;
            };
            let d = self.glyph_span(model, &node) as f32;
            let scale = scale_of(self.zoom);
            let center = self.map(rect, sx, sy);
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
            if portal_holds(clip, self.intent_mark(rect, sx, sy, d, &node)) {
                let left = center.x - d_px / 2.0;
                let top = center.y - d_px / 2.0;
                paint_ring(
                    painter,
                    left,
                    top,
                    d_px,
                    scale,
                    ink,
                    chosen,
                    model.pinned(&node),
                    alpha,
                );
                if chosen {
                    painter.circle_stroke(
                        center,
                        d_px / 2.0 + 3.0 * scale,
                        egui::Stroke::new(2.0 * scale, with_alpha(rgb(SELECT), alpha)),
                    );
                }
                if model.rejected(&node) {
                    paint_slash(painter, center, d_px, d_px, scale);
                }
                let name_at = self.map(rect, sx + 8.0, sy - 8.0);
                painter.text(
                    name_at,
                    egui::Align2::LEFT_TOP,
                    &node,
                    egui::FontId::proportional(INTENT_LETTER * scale),
                    rgb(LETTER),
                );
            }
            if let Some(intent) = model.intent(&node) {
                for word in &intent.words {
                    let Some((wx, wy)) = self.draw_at(model, seats, &word.word) else {
                        continue;
                    };
                    if !portal_holds(clip, self.meat_mark(rect, wx, wy, &word.word)) {
                        continue;
                    }
                    let at = self.map(rect, wx, wy);
                    let word_px = 28.0 * scale;
                    let box_rect = egui::Rect::from_center_size(at, egui::vec2(word_px, word_px));
                    paint_stone(painter, box_rect, ink, chosen, scale);
                    let text_at = self.map(rect, wx + 18.0, wy + 4.0);
                    painter.text(
                        text_at,
                        egui::Align2::LEFT_TOP,
                        &word.word,
                        egui::FontId::proportional(MEAT_LETTER * scale),
                        rgb(LETTER),
                    );
                }
            }
        }
    }

    /// The intent ring and its name. A miss on both leaves the glyph out of the walk.
    fn intent_mark(&self, rect: egui::Rect, x: f32, y: f32, span: f32, label: &str) -> egui::Rect {
        let scale = scale_of(self.zoom);
        let center = self.map(rect, x, y);
        let px = span * scale;
        let disk = egui::Rect::from_center_size(center, egui::vec2(px, px));
        let name_at = self.map(rect, x + 8.0, y - 8.0);
        let wide = label.chars().count() as f32 * INTENT_LETTER * scale;
        let name = egui::Rect::from_min_size(name_at, egui::vec2(wide.max(1.0), (INTENT_LETTER * scale).max(1.0)));
        disk.union(name)
    }

    /// The meat stone and its letters.
    fn meat_mark(&self, rect: egui::Rect, x: f32, y: f32, label: &str) -> egui::Rect {
        let scale = scale_of(self.zoom);
        let at = self.map(rect, x, y);
        let word_px = 28.0 * scale;
        let stone = egui::Rect::from_center_size(at, egui::vec2(word_px, word_px));
        let text_at = self.map(rect, x + 18.0, y + 4.0);
        let wide = label.chars().count() as f32 * MEAT_LETTER * scale;
        let text = egui::Rect::from_min_size(text_at, egui::vec2(wide.max(1.0), (MEAT_LETTER * scale).max(1.0)));
        stone.union(text)
    }

    /// The segment box. A stroke that misses the portal stays out of the walk.
    fn segment_mark(&self, rect: egui::Rect, from: (f32, f32), to: (f32, f32)) -> egui::Rect {
        let start = self.map(rect, from.0, from.1);
        let end = self.map(rect, to.0, to.1);
        egui::Rect::from_two_pos(start, end).expand(4.0)
    }

    fn map(&self, rect: egui::Rect, x: f32, y: f32) -> egui::Pos2 {
        let scale = scale_of(self.zoom);
        rect.min
            + egui::vec2(
                (ORIGIN_X + self.pan_x as f32 + self.shift_x as f32 + x) * scale,
                (ORIGIN_Y + self.pan_y as f32 + self.shift_y as f32 + y) * scale,
            )
    }

    fn paint_link(
        &self,
        painter: &egui::Painter,
        rect: egui::Rect,
        model: &GraphModel,
        from_id: &str,
        to_id: &str,
        from: (f32, f32),
        to: (f32, f32),
        ink: [u8; 3],
        dotted: bool,
    ) {
        let start = self.map(rect, from.0, from.1);
        let end = self.map(rect, to.0, to.1);
        let delta = end - start;
        let len = delta.length();
        if len < 1.0 {
            return;
        }
        let ux = delta.x / len;
        let uy = delta.y / len;
        let scale = scale_of(self.zoom);
        let start_rim = self.glyph_span(model, from_id).max(16) as f32 * 0.5 * scale;
        let stop_rim = self.glyph_span(model, to_id).max(16) as f32 * 0.5 * scale;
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
                painter.line_segment(
                    [
                        egui::pos2(near.x + span.x * t0, near.y + span.y * t0),
                        egui::pos2(near.x + span.x * t1, near.y + span.y * t1),
                    ],
                    egui::Stroke::new(2.0, rgb(ink)),
                );
            }
            return;
        }
        painter.line_segment([near, far], egui::Stroke::new(2.0, rgb(ink)));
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

fn mix_rect(mut hash: u64, rect: egui::Rect) -> u64 {
    hash = mix_f(hash, rect.min.x);
    hash = mix_f(hash, rect.min.y);
    hash = mix_f(hash, rect.max.x);
    mix_f(hash, rect.max.y)
}

fn flag_bits(model: &GraphModel, id: &str) -> u64 {
    let mut bits = 0_u64;
    if model.excluded(id) {
        bits |= 1;
    }
    if model.disabled(id) {
        bits |= 2;
    }
    if model.pinned(id) {
        bits |= 4;
    }
    if model.rejected(id) {
        bits |= 8;
    }
    if model.quiet(id) {
        bits |= 16;
    }
    if model.mood_aim(id) {
        bits |= 32;
    }
    bits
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
        let ink = palette_hex(next, size);
        model.set_color(&name, Some(ink));
        cursor = next.rem_euclid(size);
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

/// One measure the picture lane runs. The stamp drops a stale map.
pub(crate) struct PictureJob {
    pub epoch: u64,
    pub stamp: u64,
    pub model: GraphModel,
}

pub(crate) struct PictureNote {
    pub epoch: u64,
    pub stamp: u64,
    pub reach: std::collections::HashMap<String, i32>,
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
        let _ = notes.send(PictureNote {
            epoch: job.epoch,
            stamp: job.stamp,
            reach,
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
        assert_eq!(laid(150, 100), 300);
        assert_eq!(laid(50, 200), 50);
        assert_eq!(laid(3, 400), 1);
    }

    #[test]
    fn displayed_hundred_is_the_old_fifty() {
        assert!((scale_of(100) - 0.5).abs() < 0.001);
        assert!((scale_of(200) - 1.0).abs() < 0.001);
        assert!((scale_of(50) - 0.25).abs() < 0.001);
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
        assert!(GraphPicture::intent_name_hits(0.0, 0.0, "house", 150.0, 0.0));
        assert!(!GraphPicture::intent_name_hits(0.0, 0.0, "house", -40.0, 40.0));
        assert!(!GraphPicture::intent_name_hits(0.0, 0.0, "house", 220.0, 0.0));
    }

    #[test]
    fn the_meat_letters_match_the_doubled_face() {
        assert!(GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 140.0, 10.0));
        assert!(!GraphPicture::meat_letter_hits(0.0, 0.0, "bird", 200.0, 10.0));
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
            "The drop keeps the position"
        );
        let far = tip_at(&picture, rect, 900, 900);
        assert_eq!(picture.node_tip(rect, far, &model, &seats), None);
        assert_eq!(picture.hover_label(rect, far, &model, &seats), "The drop keeps the position");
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
            "The drop keeps the position"
        );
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
        assert!((intent - 20.0).abs() < 0.1, "hundred view intent {intent}");
        assert!((meat - 16.0).abs() < 0.1, "hundred view meat {meat}");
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
    fn a_drag_past_three_pixels_is_eight_layout_units() {
        assert_eq!(drag_units(4.0, 100), 8);
        assert_eq!(drag_units(1.2, 100), 2);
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

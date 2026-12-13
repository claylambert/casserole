//! The divider between the picture and the inspector.
//! It is the same bar the canvas inspector uses: eleven pixels, two arrow buttons, a drag on the body.

use crate::graph::picture::hover_line;

pub const BREADTH: f32 = 11.0;
pub const DEFAULT_SHARE: f32 = 0.72;
const ARROW_H: f32 = 14.0;
const ARROW_GAP: f32 = 4.0;
const ARROW_ROUND: f32 = 2.0;
const ARROW_INSET: f32 = 2.0;
const FILL: egui::Color32 = egui::Color32::from_rgb(0x3A, 0x3A, 0x3A);
const EDGE: egui::Color32 = egui::Color32::from_rgb(0x8A, 0x8A, 0x8A);
const ARROW_FILL: egui::Color32 = egui::Color32::from_rgb(0x5C, 0x5C, 0x5C);
const ARROW_HOT: egui::Color32 = egui::Color32::from_rgb(0x6E, 0x6E, 0x6E);
const ARROW_EDGE: egui::Color32 = egui::Color32::from_rgb(0x9A, 0x9A, 0x9A);
const ARROW_ICON: egui::Color32 = egui::Color32::from_rgb(0xDC, 0xDC, 0xDC);

pub struct GraphDivider {
    pub share: f32,
    parked: Option<f32>,
    pending: Option<u16>,
    /// The bar painted this frame. A closed inspector keeps it on the right edge.
    pub placed: Option<egui::Rect>,
}

impl Default for GraphDivider {
    fn default() -> Self {
        Self {
            share: DEFAULT_SHARE,
            parked: None,
            pending: None,
            placed: None,
        }
    }
}

impl GraphDivider {
    /// A drag on the body. The room is the span minus the bar.
    pub fn drag_by(&mut self, dx: f32, span: f32) {
        let held = self.share.clamp(0.0, 1.0);
        let room = span - BREADTH;
        if room <= 0.0 {
            return;
        }
        self.share = (held + dx / room).clamp(0.0, 1.0);
    }

    /// The upper arrow hides the picture. The lower arrow hides the inspector.
    /// A press on a pane that is already hidden brings the parked share back.
    pub fn press_arrow(&mut self, hide_picture: bool) {
        let (next, parked) = arrow_share(self.share, self.parked, hide_picture);
        self.share = next;
        self.parked = parked;
        self.note_save();
    }

    /// A stored per-mille. The saver is not armed.
    pub fn recall(&mut self, per_mille: u16) {
        let capped = u16::min(per_mille, 1000);
        self.share = f32::from(capped) / 1000.0;
        self.pending = None;
    }

    /// The share the operator just set, once.
    pub fn take_save(&mut self) -> Option<u16> {
        self.pending.take()
    }

    fn note_save(&mut self) {
        self.pending = Some(per_mille(self.share));
    }

    pub fn picture_width(&self, span: f32) -> f32 {
        let room = span - BREADTH;
        if room <= 0.0 {
            return 0.0;
        }
        room * self.share.clamp(0.0, 1.0)
    }

    pub fn inspector_width(&self, span: f32) -> f32 {
        if self.share >= 1.0 {
            return 0.0;
        }
        let room = span - BREADTH;
        if room <= 0.0 {
            return 0.0;
        }
        room * (1.0 - self.share.clamp(0.0, 1.0))
    }

    pub fn qualifying(&self, span: f32) -> bool {
        span >= 32.0 && self.share > 0.0 && self.share < 1.0
    }

    pub fn ui(&mut self, ui: &mut egui::Ui, span: f32) {
        let (rect, response) = ui.allocate_exact_size(
            egui::vec2(BREADTH, ui.available_height().max(32.0)),
            egui::Sense::click_and_drag(),
        );
        self.placed = Some(rect);
        let (picture_arrow, inspector_arrow) = arrow_zones(rect);
        let hide_picture = ui.interact(picture_arrow, ui.id().with("hide-picture"), egui::Sense::click());
        let hide_inspector = ui.interact(
            inspector_arrow,
            ui.id().with("hide-inspector"),
            egui::Sense::click(),
        );
        let picture_hot = hide_picture.hovered();
        let inspector_hot = hide_inspector.hovered();
        if response.dragged() || (response.hovered() && !picture_hot && !inspector_hot) {
            ui.ctx().set_cursor_icon(egui::CursorIcon::ResizeHorizontal);
        }
        if !response.dragged() && (picture_hot || inspector_hot) {
            ui.ctx().set_cursor_icon(egui::CursorIcon::PointingHand);
        }
        let mut moved = false;
        if hide_picture.clicked() {
            self.press_arrow(true);
            moved = true;
        } else if hide_inspector.clicked() {
            self.press_arrow(false);
            moved = true;
        } else if response.dragged() {
            self.drag_by(response.drag_delta().x, span);
            moved = true;
        }
        if response.drag_stopped() {
            self.note_save();
            moved = true;
        }
        if moved {
            // The click frame still shows the seat from before the arrow. The next paint seats the bar.
            // @aa-sdd L40 aetheris-plan-f-420.001.md FINESSE:f-420
            ui.ctx().request_repaint();
        }
        hover_line(hide_picture, "Hide the picture. The inspector takes the width.");
        hover_line(hide_inspector, "Hide the inspector. The picture takes the width.");
        let painter = ui.painter();
        painter.rect_filled(rect, 0.0, FILL);
        painter.rect_stroke(rect, 0.0, egui::Stroke::new(1.0, EDGE), egui::StrokeKind::Inside);
        paint_arrow(painter, picture_arrow, true, picture_hot);
        paint_arrow(painter, inspector_arrow, false, inspector_hot);
    }
}

fn arrow_share(share: f32, parked: Option<f32>, hide_picture: bool) -> (f32, Option<f32>) {
    let share = share.clamp(0.0, 1.0);
    if hide_picture {
        if share >= 1.0 {
            return (restore_share(parked), None);
        }
        if share <= 0.0 {
            return (0.0, parked);
        }
        return (0.0, Some(share));
    }
    if share <= 0.0 {
        return (restore_share(parked), None);
    }
    if share >= 1.0 {
        return (1.0, parked);
    }
    (1.0, Some(share))
}

pub fn per_mille(share: f32) -> u16 {
    (share.clamp(0.0, 1.0) * 1000.0).round().clamp(0.0, 1000.0) as u16
}

fn restore_share(parked: Option<f32>) -> f32 {
    match parked {
        Some(value) if value > 0.0 && value < 1.0 => value,
        _ => DEFAULT_SHARE,
    }
}

fn arrow_zones(bar: egui::Rect) -> (egui::Rect, egui::Rect) {
    let mid = bar.center();
    let step = (ARROW_H + ARROW_GAP) * 0.5;
    let size = egui::vec2(BREADTH.min(bar.width()), ARROW_H);
    let picture = egui::Rect::from_center_size(egui::pos2(mid.x, mid.y - step), size);
    let inspector = egui::Rect::from_center_size(egui::pos2(mid.x, mid.y + step), size);
    (picture, inspector)
}

fn paint_arrow(painter: &egui::Painter, rect: egui::Rect, points_left: bool, hot: bool) {
    let fill = if hot { ARROW_HOT } else { ARROW_FILL };
    painter.rect_filled(rect, ARROW_ROUND, fill);
    painter.rect_stroke(
        rect,
        ARROW_ROUND,
        egui::Stroke::new(1.0, ARROW_EDGE),
        egui::StrokeKind::Inside,
    );
    let inner = rect.shrink(ARROW_INSET);
    let triangle = if points_left {
        [inner.left_center(), inner.right_bottom(), inner.right_top()]
    } else {
        [inner.left_top(), inner.right_center(), inner.left_bottom()]
    };
    painter.add(egui::Shape::convex_polygon(
        triangle.to_vec(),
        ARROW_ICON,
        egui::Stroke::NONE,
    ));
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn the_open_share_is_the_canvas_share() {
        let divider = GraphDivider::default();
        assert!((divider.share - 0.72).abs() < 0.001);
        assert!((divider.picture_width(811.0) - 800.0 * 0.72).abs() < 0.01);
    }

    #[test]
    fn the_upper_arrow_hides_the_picture_and_the_lower_arrow_brings_it_back() {
        let mut divider = GraphDivider::default();
        divider.press_arrow(true);
        assert!((divider.share - 0.0).abs() < 0.001);
        assert!((divider.inspector_width(811.0) - 800.0).abs() < 0.01);
        divider.press_arrow(false);
        assert!((divider.share - 0.72).abs() < 0.001);
    }

    #[test]
    fn the_lower_arrow_hides_the_inspector() {
        let mut divider = GraphDivider::default();
        divider.press_arrow(false);
        assert!((divider.share - 1.0).abs() < 0.001);
        assert!(divider.inspector_width(811.0).abs() < 0.001);
        divider.press_arrow(true);
        assert!((divider.share - 0.72).abs() < 0.001);
    }

    #[test]
    fn a_recalled_share_does_not_ask_to_be_saved() {
        let mut divider = GraphDivider::default();
        divider.recall(250);
        assert!((divider.share - 0.25).abs() < 0.001);
        assert!(divider.take_save().is_none());
        divider.press_arrow(true);
        assert_eq!(divider.take_save(), Some(0));
        assert!(divider.take_save().is_none());
    }

    #[test]
    fn a_drag_uses_the_room_beside_the_bar() {
        let mut divider = GraphDivider::default();
        let before = divider.share;
        divider.drag_by(40.0, 811.0);
        assert!(divider.share > before);
        let parked = divider.share;
        divider.drag_by(10.0, 11.0);
        assert!((divider.share - parked).abs() < 0.001);
    }
}

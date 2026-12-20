//! The divider between the picture and the inspector.
//! The bar is eleven pixels wide. Two arrow buttons sit on the body, and a drag on the body moves the share. The upper arrow hides the picture. The lower arrow hides the inspector.
//! It does not paint the picture and it does not paint the inspector list.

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
    /// The `default` method returns a divider at the open share.
    /// `share` is `DEFAULT_SHARE`. `parked`, `pending`, and `placed` are empty.
    /// It does not read a stored per-mille. It returns that divider.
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
    /// The `drag_by` method moves the share by one drag on the body.
    /// It clamps the current share to 0 through 1. The room is `span` minus `BREADTH`. A room of zero or less returns without a change. Otherwise the share becomes the clamped share plus `dx` divided by that room, clamped again to 0 through 1.
    /// It does not arm a save and it does not change `parked` or `placed`. It returns nothing.
    pub fn drag_by(&mut self, dx: f32, span: f32) {
        let held = self.share.clamp(0.0, 1.0);
        let room = span - BREADTH;
        if room <= 0.0 {
            return;
        }
        self.share = (held + dx / room).clamp(0.0, 1.0);
    }

    /// The `press_arrow` method applies one arrow. The upper arrow hides the picture. The lower arrow hides the inspector.
    /// `hide_picture` true asks `arrow_share` to hide the picture. False asks it to hide the inspector. A press on a pane that is already hidden brings the parked share back. The returned share and parked value replace `share` and `parked`. `note_save` then arms the save.
    /// It does not change `placed`. It returns nothing.
    pub fn press_arrow(&mut self, hide_picture: bool) {
        let (next, parked) = arrow_share(self.share, self.parked, hide_picture);
        self.share = next;
        self.parked = parked;
        self.note_save();
    }

    /// The `recall` method installs a stored per-mille. The saver is not armed.
    /// `per_mille` above 1000 is read as 1000. `share` becomes that value divided by 1000. `pending` is cleared.
    /// It does not change `parked` or `placed`. It returns nothing.
    pub fn recall(&mut self, per_mille: u16) {
        let capped = u16::min(per_mille, 1000);
        self.share = f32::from(capped) / 1000.0;
        self.pending = None;
    }

    /// The `take_save` method returns the share the operator just set, once.
    /// It takes `pending` and leaves that slot empty. A second call finds nothing until another save is armed.
    /// It does not change `share`. It returns the armed per-mille, or nothing when none is armed.
    pub fn take_save(&mut self) -> Option<u16> {
        self.pending.take()
    }

    /// The `note_save` method arms one save of the current share.
    /// It stores `per_mille` of `share` in `pending`. A later arm replaces that value.
    /// It does not change `share`, `parked`, or `placed`. It returns nothing.
    fn note_save(&mut self) {
        self.pending = Some(per_mille(self.share));
    }

    /// The `picture_width` method returns the picture width inside `span`.
    /// The room is `span` minus `BREADTH`. A room of zero or less returns 0. Otherwise the width is that room times `share` clamped to 0 through 1.
    /// It does not change `self`. It returns that width.
    pub fn picture_width(&self, span: f32) -> f32 {
        let room = span - BREADTH;
        if room <= 0.0 {
            return 0.0;
        }
        room * self.share.clamp(0.0, 1.0)
    }

    /// The `inspector_width` method returns the inspector width inside `span`.
    /// A `share` of 1 or more returns 0. The room is `span` minus `BREADTH`. A room of zero or less returns 0. Otherwise the width is that room times one minus `share` clamped to 0 through 1.
    /// It does not change `self`. It returns that width.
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

    /// The `qualifying` method reports whether both panes still have room.
    /// It is true when `span` is at least 32 and `share` is above 0 and below 1.
    /// It does not change `self`. It returns that flag.
    pub fn qualifying(&self, span: f32) -> bool {
        span >= 32.0 && self.share > 0.0 && self.share < 1.0
    }

    /// The `ui` method paints the bar and applies a drag or an arrow click.
    /// It allocates a bar `BREADTH` wide and at least 32 tall, with click-and-drag sense, and stores that rectangle in `placed`. The upper zone is the picture arrow and the lower zone is the inspector arrow. A drag, or a hover that is not on an arrow, sets the resize cursor. A hover on an arrow while the bar is not dragging sets the hand cursor. A picture-arrow click calls `press_arrow` with true. An inspector-arrow click calls `press_arrow` with false. A drag that is not an arrow click calls `drag_by` with the horizontal drag delta and `span`. A stopped drag calls `note_save`. Any of those changes asks `ui` to repaint. Each arrow receives `hover_line` with its hide sentence. The bar is filled and stroked, and both arrows are painted.
    /// It does not paint the picture or the inspector. It returns nothing.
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

/// The `arrow_share` function returns the next share and the parked share for one arrow.
/// `share` is clamped to 0 through 1. `hide_picture` true hides the picture: a share already at 1 restores `parked` and clears it, a share already at 0 stays 0 and keeps `parked`, and any other share becomes 0 and parks the current share. False hides the inspector: a share already at 0 restores `parked` and clears it, a share already at 1 stays 1 and keeps `parked`, and any other share becomes 1 and parks the current share.
/// It does not change the inputs. It returns that pair.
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

/// The `per_mille` function returns `share` as parts per thousand.
/// `share` is clamped to 0 through 1, multiplied by 1000, rounded, and clamped to 0 through 1000.
/// It does not change `share`. It returns that whole number.
pub fn per_mille(share: f32) -> u16 {
    (share.clamp(0.0, 1.0) * 1000.0).round().clamp(0.0, 1000.0) as u16
}

/// The `restore_share` function returns the share to bring back from `parked`.
/// A parked value above 0 and below 1 is returned. Any other `parked`, including none, returns `DEFAULT_SHARE`.
/// It does not change `parked`. It returns that share.
fn restore_share(parked: Option<f32>) -> f32 {
    match parked {
        Some(value) if value > 0.0 && value < 1.0 => value,
        _ => DEFAULT_SHARE,
    }
}

/// The `arrow_zones` function returns the picture arrow and the inspector arrow on `bar`.
/// Both arrows are `ARROW_H` tall and as wide as `BREADTH` or the bar, whichever is smaller. They are centered on the bar. The picture arrow's center sits above the bar center by half the sum of `ARROW_H` and `ARROW_GAP`. The inspector arrow's center sits the same distance below.
/// It does not paint. It returns the picture rectangle and then the inspector rectangle.
fn arrow_zones(bar: egui::Rect) -> (egui::Rect, egui::Rect) {
    let mid = bar.center();
    let step = (ARROW_H + ARROW_GAP) * 0.5;
    let size = egui::vec2(BREADTH.min(bar.width()), ARROW_H);
    let picture = egui::Rect::from_center_size(egui::pos2(mid.x, mid.y - step), size);
    let inspector = egui::Rect::from_center_size(egui::pos2(mid.x, mid.y + step), size);
    (picture, inspector)
}

/// The `paint_arrow` function paints one arrow button.
/// `hot` true fills `rect` with the hot color. False fills it with the rest color. The fill is rounded by `ARROW_ROUND` and stroked inside. The triangle is inset by `ARROW_INSET`. `points_left` true points the triangle left. False points it right.
/// It does not change `rect`. It returns nothing.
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

    /// The `the_open_share_is_the_canvas_share` test checks the default share.
    /// A default divider has share 0.72. `picture_width` of 811 is 800 times 0.72.
    /// It does not change the default share. It returns nothing.
    #[test]
    fn the_open_share_is_the_canvas_share() {
        let divider = GraphDivider::default();
        assert!((divider.share - 0.72).abs() < 0.001);
        assert!((divider.picture_width(811.0) - 800.0 * 0.72).abs() < 0.01);
    }

    /// The `the_upper_arrow_hides_the_picture_and_the_lower_arrow_brings_it_back` test hides the picture and restores it.
    /// `press_arrow` true sets the share to 0, and `inspector_width` of 811 is 800. `press_arrow` false then restores the share to 0.72.
    /// It does not drag the bar. It returns nothing.
    #[test]
    fn the_upper_arrow_hides_the_picture_and_the_lower_arrow_brings_it_back() {
        let mut divider = GraphDivider::default();
        divider.press_arrow(true);
        assert!((divider.share - 0.0).abs() < 0.001);
        assert!((divider.inspector_width(811.0) - 800.0).abs() < 0.01);
        divider.press_arrow(false);
        assert!((divider.share - 0.72).abs() < 0.001);
    }

    /// The `the_lower_arrow_hides_the_inspector` test hides the inspector and restores it.
    /// `press_arrow` false sets the share to 1, and `inspector_width` of 811 is 0. `press_arrow` true then restores the share to 0.72.
    /// It does not drag the bar. It returns nothing.
    #[test]
    fn the_lower_arrow_hides_the_inspector() {
        let mut divider = GraphDivider::default();
        divider.press_arrow(false);
        assert!((divider.share - 1.0).abs() < 0.001);
        assert!(divider.inspector_width(811.0).abs() < 0.001);
        divider.press_arrow(true);
        assert!((divider.share - 0.72).abs() < 0.001);
    }

    /// The `a_recalled_share_does_not_ask_to_be_saved` test recalls a share without arming a save.
    /// `recall` of 250 sets the share to 0.25, and `take_save` is empty. `press_arrow` true then arms 0, and a second `take_save` is empty.
    /// It does not write a file. It returns nothing.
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

    /// The `a_drag_uses_the_room_beside_the_bar` test drags inside the room and ignores a drag with no room.
    /// `drag_by` of 40 on a span of 811 raises the share. `drag_by` of 10 on a span of 11 leaves that share in place.
    /// It does not arm a save. It returns nothing.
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
/*****************************************************************************************
 * End of Class: divider.rs 122026
 ****************************************************************************************/

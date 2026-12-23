//! The two-row graph bar. The faces are painted here.
//! Row A carries the filter, the load, the palette, and the layout names. Row B carries the reset, the zoom marks, and the six acts. A folded parent leaves only the unfold line. ZOOM IN and ZOOM OUT are not on the bar.
//! This module does not place the picture.

pub const BB1_REST: [u8; 3] = [0x7A, 0x44, 0x7A];
pub const BB2_REST: [u8; 3] = [0x7A, 0x44, 0x44];
pub const PRESSED: [u8; 3] = [0x52, 0x2E, 0x2E];
pub const SELECTED: [u8; 3] = [0x54, 0x7A, 0xAA];
pub const GROUND: [u8; 3] = [0x44, 0x5E, 0x7C];
pub const EDGE_BB1: [u8; 3] = [0x7C, 0x2B, 0xFF];
pub const EDGE_BB2: [u8; 3] = [0xFF, 0x66, 0x00];

/// Corner radius of a bar button.
/// Swing's corner arc of twelve is the diameter, so this radius is six.
/// The canvas button uses the same radius. The pad stays ten by four.
pub const CORNER: u8 = 6;

pub const ROW_A: &[&str] = &[
    "WHOLE",
    "REICHENBACH",
    "MODEL",
    "LOAD",
    "STOP",
    "PALETTE",
    "EVERYTHING",
    "LAYERED",
    "FORCE",
    "RADIAL",
];

pub const ROW_B: &[&str] = &[
    "RESET LAYOUT",
    "PIN",
    "SPLIT",
    "MERGE",
    "REJECT",
    "PROMOTE",
    "DEMOTE",
];

/// The `layout_visible` function reports whether `page` shows the layout buttons.
/// Pages 10 through 13 return true. Any other `page` returns false.
/// It does not paint. It returns that flag.
pub fn layout_visible(page: i32) -> bool {
    (10..=13).contains(&page)
}

/// The `act_visible` function reports whether `page` shows the six acts.
/// The six acts show on pages 1 through 8 and on pages 10 through 13. Any other `page` returns false.
/// It does not paint. It returns that flag.
pub fn act_visible(page: i32) -> bool {
    (1..=8).contains(&page) || layout_visible(page)
}

/// The `bridge_visible` function reports whether `page` would show the bridge.
/// It is true only when `page` is a layout page and also a page from 1 through 8. The bridge stays hidden. A page is never both a closer page and a layout page, so the result is false.
/// It does not paint. It returns that flag.
pub fn bridge_visible(page: i32) -> bool {
    layout_visible(page) && (1..=8).contains(&page)
}

/// The `fast_reads_on` function reads the Fast flag.
/// An unstored Fast flag reads on. `stored` of `None` returns true. `Some` returns the stored bool.
/// It does not write the flag. It returns that flag.
pub fn fast_reads_on(stored: Option<bool>) -> bool {
    stored.unwrap_or(true)
}

/// The `zoom_step` function adds `delta` to `percent` and clamps the result.
/// The sum is clamped to 25 through 400. A sum below 25 becomes 25. A sum above 400 becomes 400.
/// It does not change `percent`. It returns the clamped percent.
pub fn zoom_step(percent: i32, delta: i32) -> i32 {
    (percent + delta).clamp(25, 400)
}

pub struct GraphStrip {
    pub page: i32,
    pub fast: Option<bool>,
    pub zoom: i32,
    /// The parent fold. Open shows BB1. Folded leaves only the unfold line.
    pub bars_open: bool,
    /// BB2 starts hidden. The mark at the end of BB1 shows it under BB1.
    pub tools_open: bool,
    pub bb1_rect: Option<egui::Rect>,
    pub bb2_rect: Option<egui::Rect>,
    /// The parent fold. BB1's first mark, or the unfold mark while the bar is folded.
    pub parent_rect: Option<egui::Rect>,
    /// The BB2 fold at the end of BB1. None while the parent bar is folded.
    pub tools_rect: Option<egui::Rect>,
    pub pressed: Option<String>,
    /// The opening ring marks none of the three layout buttons.
    pub layout_quiet: bool,
    /// Digits in the zoom field. A pending edit keeps this text.
    pub zoom_text: String,
    /// When a typed percent is applied. Empty means the field shows the current percent.
    zoom_due: Option<std::time::Instant>,
    /// A show is writing the field, so that write does not start another wait.
    zoom_write: bool,
}

impl Default for GraphStrip {
    /// The `default` method returns a strip on the force page with the bars open.
    /// `page` is 12. `fast` is unset. `zoom` is 100. `bars_open` is true. `tools_open` is false. The four rectangles are empty. `pressed` is empty. `layout_quiet` is false. `zoom_text` is `100`. No typed percent is waiting.
    /// It does not paint. It returns that strip.
    fn default() -> Self {
        Self {
            page: 12,
            fast: None,
            zoom: 100,
            bars_open: true,
            tools_open: false,
            bb1_rect: None,
            bb2_rect: None,
            parent_rect: None,
            tools_rect: None,
            pressed: None,
            layout_quiet: false,
            zoom_text: "100".to_string(),
            zoom_due: None,
            zoom_write: false,
        }
    }
}

impl GraphStrip {
    /// The `ui` method paints the north bar. The north panel keeps the full width. BB1 is the first row. BB2 is the row under it.
    /// While the bars are folded, a primary click inside `parent_rect` opens the bars for this pass and remembers that the open came from that click. The four rectangles and `pressed` are then cleared. The frame uses the full available width, no inner margin, item spacing of 4, and button padding of 10 by 4. Open bars paint BB1 through `paint_bb1` with `filter` and `marked`, and paint BB2 when `tools_open` is set. `pin_deep` and `reject_deep` choose the deep red fill. Folded bars paint the unfold line.
    /// `filter` is the filter name. `marked` is `LAYERED`, `FORCE`, or `RADIAL` when that layout button is marked, or nothing. `pin_deep` is true when every still-held selected intent is pinned. `reject_deep` is true when every still-held selected intent is rejected. `points` is the seated size. A size below 8 seats as 8 on this row only.
    /// It does not place the picture. It returns nothing.
    pub fn ui(
        &mut self,
        ui: &mut egui::Ui,
        filter: &str,
        marked: Option<&str>,
        pin_deep: bool,
        reject_deep: bool,
        points: i32,
    ) {
        // The folded mark is the previous frame's parent. Its click opens the
        // rows in this pass. The folded branch would otherwise leave BB2 out
        // while the flag is already open, and the user pull-down would show alone.
        // The open mark sits on that same click, so this pass does not fold again.
        let mut opened_now = false;
        if !self.bars_open {
            if let Some(rect) = self.parent_rect {
                let open = ui.input(|input| {
                    input.pointer.primary_clicked()
                        && input
                            .pointer
                            .interact_pos()
                            .is_some_and(|pos| rect.contains(pos))
                });
                if open {
                    self.bars_open = true;
                    opened_now = true;
                }
            }
        }
        self.bb1_rect = None;
        self.bb2_rect = None;
        self.parent_rect = None;
        self.tools_rect = None;
        self.pressed = None;
        let width = ui.available_width();
        ui.set_min_width(width);
        egui::Frame::new()
            .inner_margin(egui::Margin::same(0))
            .show(ui, |ui| {
                ui.set_min_width(width);
                // The seated size stays on this row. The caution under the strip keeps its own face.
                // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
                ui.style_mut().override_font_id = Some(egui::FontId::proportional(points.max(8) as f32));
                ui.spacing_mut().item_spacing = egui::vec2(4.0, 4.0);
                ui.spacing_mut().button_padding = egui::vec2(10.0, 4.0);
                if self.bars_open {
                    let row_w = ui.available_width();
                    let bb1 = full_row(ui, row_w, |ui| self.paint_bb1(ui, opened_now, filter, marked));
                    self.bb1_rect = Some(bb1);
                    if self.tools_open {
                        let bb2 = full_row(ui, row_w, |ui| self.paint_bb2(ui, pin_deep, reject_deep));
                        self.bb2_rect = Some(bb2);
                    }
                } else {
                    self.paint_fold_line(ui, width);
                }
            });
    }

    /// The `paint_bb1` method paints the first row.
    /// The leading `v` is stored as `parent_rect` and carries the fold sentence. A click on it folds the bars unless `opened_now` is true. A rail follows. Each name in `ROW_A` is visited in order. `PALETTE` paints the Fast control first. `LAYERED`, `FORCE`, and `RADIAL` are skipped when `layout_visible` of `page` is false. A layout name is selected when `marked` is that name. `WHOLE` is selected when `filter` is `WHOLE`. `REICHENBACH` is selected when `filter` is `REICHENBACH`. Each name carries its hover sentence. A click stores the name in `pressed`. A rail follows the names. The trailing mark is `^` when the tools are open and `v` when they are not. A click on that mark toggles `tools_open`, and its rectangle is stored.
    /// `opened_now` keeps a fold click from closing the bars in the same pass. `filter` selects WHOLE or REICHENBACH. `marked` selects one layout button.
    /// It does not change `page` or `filter`. It returns nothing.
    fn paint_bb1(&mut self, ui: &mut egui::Ui, opened_now: bool, filter: &str, marked: Option<&str>) {
        let parent = face(ui, "v", true, false, false).on_hover_text(parent_tip(true));
        self.parent_rect = Some(parent.rect);
        if parent.clicked() && !opened_now {
            self.bars_open = false;
        }
        rail(ui);
        for name in ROW_A {
            if matches!(*name, "LOAD" | "STOP") {
                // Fast sits after STOP and before PALETTE.
            }
            if *name == "PALETTE" {
                self.paint_fast(ui);
            }
            if matches!(*name, "LAYERED" | "FORCE" | "RADIAL") && !layout_visible(self.page) {
                continue;
            }
            let layout_on = marked == Some(*name);
            // @aa-sdd L40 aetheris-plan-f-427.001.md FINESSE:f-427
            // WHOLE and REICHENBACH wear the selected face. The click leaves the page.
            let filter_on = (*name == "WHOLE" && filter == "WHOLE")
                || (*name == "REICHENBACH" && filter == "REICHENBACH");
            let response = face(ui, name, true, layout_on || filter_on, false);
            let response = if let Some(tip) = control_tip(name) {
                response.on_hover_text(tip)
            } else {
                response
            };
            if response.clicked() {
                self.pressed = Some((*name).to_string());
            }
        }
        rail(ui);
        let mark = if self.tools_open { "^" } else { "v" };
        let tools = face(ui, mark, true, false, false).on_hover_text(tools_tip(self.tools_open));
        self.tools_rect = Some(tools.rect);
        if tools.clicked() {
            self.tools_open = !self.tools_open;
        }
    }

    /// The `paint_bb2` method paints the second row.
    /// A click on `RESET LAYOUT` stores that name in `pressed`. The zoom unit is the word Zoom, a minus mark, a digit field, and a plus mark. The word and the digits use the same face as the other bar controls. Minus and plus step `zoom` by 25 and write the digits. A typed field waits 800 milliseconds. The bridge is not painted. Each later name in `ROW_B` is painted only while `act_visible` of `page` is true. `PIN` uses the deep fill when `pin_deep` is set. `REJECT` uses the deep fill when `reject_deep` is set. A click stores that name in `pressed`.
    /// `pin_deep` is the deep fill for PIN. `reject_deep` is the deep fill for REJECT.
    /// It does not change `page`. It returns nothing.
    fn paint_bb2(&mut self, ui: &mut egui::Ui, pin_deep: bool, reject_deep: bool) {
        self.sync_zoom_field(ui);
        let reset = face(ui, "RESET LAYOUT", false, false, false)
            .on_hover_text("RESET LAYOUT. Lay the selected layout out again.");
        if reset.clicked() {
            self.pressed = Some("RESET LAYOUT".to_string());
        }
        let zoom_ink = egui::Color32::from_rgb(0xFF, 0xF8, 0xE8);
        // The word and the digits wear the bar face. A fixed 20 stays huge beside the other controls.
        // @aa-sdd L40 aetheris-plan-f-467.001.md FINESSE:f-467
        let zoom_font = bar_font(ui);
        ui.label(egui::RichText::new("Zoom").color(zoom_ink).font(zoom_font.clone()))
            .on_hover_text("Zoom. The percent is not stored.");
        let minus = face(ui, "-", false, false, false).on_hover_text("Zoom out. Make the nodes smaller.");
        if minus.clicked() {
            self.step_zoom(-25);
        }
        let field = ui
            .add(
                egui::TextEdit::singleline(&mut self.zoom_text)
                    .id_salt("graph-zoom-field")
                    .desired_width(64.0)
                    .font(zoom_font),
            )
            .on_hover_text("Zoom percent. Type a percent. The scale stays 25 through 400.");
        if field.changed() && !self.zoom_write {
            self.zoom_due = Some(std::time::Instant::now() + std::time::Duration::from_millis(800));
            ui.ctx()
                .request_repaint_after(std::time::Duration::from_millis(800));
        }
        self.zoom_write = false;
        let plus = face(ui, "+", false, false, false).on_hover_text("Zoom in. Make the nodes larger.");
        if plus.clicked() {
            self.step_zoom(25);
        }
        // @aa-sdd L40 aetheris-plan-f-465.001.md FINESSE:f-465
        // The bridge stays hidden. A page is never both a closer page and a layout page.
        for name in ROW_B.iter().skip(1) {
            if !act_visible(self.page) {
                continue;
            }
            let deep = (*name == "PIN" && pin_deep) || (*name == "REJECT" && reject_deep);
            let response = face(ui, name, false, false, deep);
            let response = if let Some(tip) = control_tip(name) {
                response.on_hover_text(tip)
            } else {
                response
            };
            if response.clicked() {
                self.pressed = Some((*name).to_string());
            }
        }
    }

    /// The `sync_zoom_field` method applies a typed percent whose wait has elapsed, then shows the current digits when no edit is waiting.
    /// A due instant that has passed calls `apply_typed_zoom`. While an edit is still waiting, the field text stays and the pass asks to paint again at that instant. While no edit is waiting, `zoom_text` becomes the digits of `zoom` when those digits differ.
    /// It does not change `page`. It returns nothing.
    fn sync_zoom_field(&mut self, ui: &mut egui::Ui) {
        if self.zoom_due.is_some_and(|due| std::time::Instant::now() >= due) {
            self.apply_typed_zoom();
        }
        if let Some(due) = self.zoom_due {
            let wait = due.saturating_duration_since(std::time::Instant::now());
            ui.ctx().request_repaint_after(wait);
            return;
        }
        let digits = self.zoom.to_string();
        if self.zoom_text != digits {
            self.zoom_text = digits;
            self.zoom_write = true;
        }
    }

    /// The `step_zoom` method steps the percent and writes the digits.
    /// The typed wait is cleared. `zoom` becomes `zoom_step` of the current percent and `delta`. `zoom_text` becomes those digits. The next field write does not start another wait.
    /// `delta` is the percent step, negative to zoom out.
    /// It does not store the percent. It returns nothing.
    fn step_zoom(&mut self, delta: i32) {
        self.zoom_due = None;
        self.zoom = zoom_step(self.zoom, delta);
        self.zoom_text = self.zoom.to_string();
        self.zoom_write = true;
    }

    /// The `apply_typed_zoom` method seats the text in the zoom field.
    /// The wait is cleared. Empty text, or text that is not an integer, restores the current digits and leaves `zoom`. Any other text is clamped from 25 through 400, stored in `zoom`, and written back as digits.
    /// It does not change `page`. It returns nothing.
    fn apply_typed_zoom(&mut self) {
        self.zoom_due = None;
        let text = self.zoom_text.trim().to_string();
        if text.is_empty() {
            self.zoom_text = self.zoom.to_string();
            self.zoom_write = true;
            return;
        }
        match text.parse::<i32>() {
            Ok(percent) => {
                self.zoom = percent.clamp(25, 400);
                self.zoom_text = self.zoom.to_string();
                self.zoom_write = true;
            }
            Err(_) => {
                self.zoom_text = self.zoom.to_string();
                self.zoom_write = true;
            }
        }
    }

    /// The `paint_fast` method paints the Fast control and the Fast or Deep word.
    /// It reads `fast` through `fast_reads_on` and allocates a 36 by 22 click target. When that rectangle is visible it fills a track and a knob. The knob sits on the right in green when the flag is on, and on the left in red when it is off. A click stores the opposite flag. The label then reads `fast` again, so it shows `Fast` or `Deep` after that click.
    /// It does not change `page`. It returns nothing.
    fn paint_fast(&mut self, ui: &mut egui::Ui) {
        let on = fast_reads_on(self.fast);
        let (rect, response) = ui.allocate_exact_size(egui::vec2(36.0, 22.0), egui::Sense::click());
        if ui.is_rect_visible(rect) {
            let painter = ui.painter();
            let track = egui::Rect::from_min_max(
                rect.min + egui::vec2(0.0, 2.0),
                rect.max - egui::vec2(1.0, 2.0),
            );
            painter.rect_filled(track, rect.height(), egui::Color32::from_white_alpha(70));
            let d = rect.height() - 6.0;
            let x = if on {
                rect.right() - d - 2.0
            } else {
                rect.left() + 2.0
            };
            let knob = if on {
                egui::Color32::from_rgb(0x00, 0xFF, 0x66)
            } else {
                egui::Color32::from_rgb(0xE5, 0x39, 0x35)
            };
            painter.circle_filled(egui::pos2(x + d * 0.5, rect.top() + 3.0 + d * 0.5), d * 0.5, knob);
        }
        let response = response.on_hover_text(FAST_TIP);
        if response.clicked() {
            self.fast = Some(!on);
        }
        let word = if fast_reads_on(self.fast) { "Fast" } else { "Deep" };
        ui.label(
            egui::RichText::new(word).color(egui::Color32::from_rgb(0xFF, 0xF8, 0xE8)),
        )
        .on_hover_text(FAST_TIP);
    }

    /// The `paint_fold_line` method paints the folded unfold mark and the line beside it.
    /// The `^` face is stored as `parent_rect`. A click on it sets `bars_open`. The line is `width` minus 48, and at least 8, long. It is drawn through the vertical center in gray.
    /// It does not paint BB1 or BB2. It returns nothing.
    fn paint_fold_line(&mut self, ui: &mut egui::Ui, width: f32) {
        ui.horizontal(|ui| {
            let unfold = face(ui, "^", true, false, false).on_hover_text(parent_tip(false));
            self.parent_rect = Some(unfold.rect);
            if unfold.clicked() {
                self.bars_open = true;
            }
            let (rect, _) = ui.allocate_exact_size(
                egui::vec2((width - 48.0).max(8.0), 18.0),
                egui::Sense::hover(),
            );
            let y = rect.center().y;
            ui.painter().line_segment(
                [egui::pos2(rect.left(), y), egui::pos2(rect.right(), y)],
                egui::Stroke::new(1.0, egui::Color32::from_rgb(0x8A, 0x8A, 0x8A)),
            );
        });
    }
}

/// The `full_row` function paints one wrapping row at `width` and returns its rectangle.
/// It sets that width, opens a horizontal layout that wraps, sets that width again, and calls `add`.
/// A face that no longer fits the width starts the next line. The row does not grow wider than `width`.
/// It does not choose the faces. It returns the layout rectangle.
// @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
fn full_row(ui: &mut egui::Ui, width: f32, add: impl FnOnce(&mut egui::Ui)) -> egui::Rect {
    ui.set_width(width);
    ui.horizontal_wrapped(|ui| {
        ui.set_min_width(width);
        add(ui);
    })
    .response
    .rect
}

/// The `rail` function paints one vertical separator.
/// It allocates an 8 by 18 hover rectangle and draws a 2-pixel gray line through its horizontal center. The hover sentence says the mark separates the graph controls.
/// It does not take a click. It returns that response.
fn rail(ui: &mut egui::Ui) -> egui::Response {
    let (rect, response) = ui.allocate_exact_size(egui::vec2(8.0, 18.0), egui::Sense::hover());
    let x = rect.center().x;
    ui.painter().line_segment(
        [egui::pos2(x, rect.top()), egui::pos2(x, rect.bottom())],
        egui::Stroke::new(2.0, egui::Color32::from_rgb(0x8A, 0x8A, 0x8A)),
    );
    response.on_hover_text("Divider. The mark separates the graph controls.")
}

/// The hover sentence for one named bar control.
/// A known name returns that sentence. Any other name returns nothing.
/// It does not paint. It returns that sentence.
fn control_tip(name: &str) -> Option<&'static str> {
    Some(match name {
        "WHOLE" => "WHOLE. Show every intent.",
        "REICHENBACH" => "REICHENBACH. Show the intents the sink allows.",
        "MODEL" => "MODEL. Leave the filter as it is.",
        "LOAD" => "LOAD. Clear this graph and infer the conversation again.",
        "STOP" => "STOP. Stop this graph load.",
        "PALETTE" => "PALETTE. Store a chosen ink.",
        "EVERYTHING" => "EVERYTHING. Leave the closer picture. Open the clustered wrap.",
        "LAYERED" => "LAYERED. Open the layered reference.",
        "FORCE" => "FORCE. Open the force reference.",
        "RADIAL" => "RADIAL. Open the radial reference.",
        "RESET LAYOUT" => "RESET LAYOUT. Lay the selected layout out again.",
        "PIN" => "PIN. Store or clear the pin on each selected intent.",
        "SPLIT" => "SPLIT. Split each selected meat word.",
        "MERGE" => "MERGE. Merge the selected meat words.",
        "REJECT" => "REJECT. Store or clear the reject on each selected intent.",
        "PROMOTE" => "PROMOTE. Promote each selected meat word.",
        "DEMOTE" => "DEMOTE. Turn each selected intent into a meat word of every intent it joins.",
        _ => return None,
    })
}

/// The hover sentence on the Fast switch and on the Fast or Deep word.
const FAST_TIP: &str = "Fast sends the fast preamble. Deep sends the deep preamble.";

/// The hover sentence on the parent fold.
/// `bars_open` true returns the fold sentence. False returns the show sentence.
/// It does not paint. It returns that sentence.
fn parent_tip(bars_open: bool) -> &'static str {
    if bars_open {
        "Fold the graph bar. BB1 and BB2 leave the window. The folded line keeps the unfold mark. The choice is not saved."
    } else {
        "Show the graph bar. The fold mark sits at the left of BB1. BB2 stays on its own mark. The choice is not saved."
    }
}

/// The hover sentence on the tools mark.
/// `tools_open` true returns the hide sentence. False returns the show sentence.
/// It does not paint. It returns that sentence.
fn tools_tip(tools_open: bool) -> &'static str {
    if tools_open {
        "Hide the second graph bar. RESET LAYOUT, Zoom, PIN, SPLIT, MERGE, REJECT, PROMOTE, and DEMOTE fold away. The choice is not saved."
    } else {
        "Show the second graph bar. RESET LAYOUT, Zoom, PIN, SPLIT, MERGE, REJECT, PROMOTE, and DEMOTE sit under this row. The bar starts hidden. The choice is not saved."
    }
}

/// The `bar_font` function returns the face the other bar controls use.
/// An override on `ui` is that face. With no override, the face is the body text style.
/// It does not paint. It returns that font.
fn bar_font(ui: &egui::Ui) -> egui::FontId {
    if let Some(font) = &ui.style().override_font_id {
        font.clone()
    } else {
        egui::TextStyle::Body.resolve(ui.style())
    }
}

/// The `face` function paints one bar button and returns its response.
/// `deep` true and `selected` false fills with `PRESSED`. `selected` true fills with `SELECTED`. Otherwise `bb1` true fills with `BB1_REST` and false fills with `BB2_REST`. The edge is `EDGE_BB2` when the button is selected and `label` is `WHOLE` or `REICHENBACH`. Otherwise `bb1` true uses `EDGE_BB1` and false uses `EDGE_BB2`. A deep button keeps the BB2 edge. The button text is white, the corner is `CORNER`, and the stroke is painted inside the laid-out rectangle when that rectangle is visible.
/// `label` is the word. `bb1` true uses the first-row colors. `selected` true uses the selected fill. `deep` true uses the deep red fill.
/// It does not store `pressed`. It returns the button response.
fn face(ui: &mut egui::Ui, label: &str, bb1: bool, selected: bool, deep: bool) -> egui::Response {
    let fill = if selected {
        SELECTED
    } else if deep {
        PRESSED
    } else if bb1 {
        BB1_REST
    } else {
        BB2_REST
    };
    let filter_face = selected && (label == "WHOLE" || label == "REICHENBACH");
    let edge = if filter_face {
        EDGE_BB2
    } else if bb1 {
        EDGE_BB1
    } else {
        EDGE_BB2
    };
    let button = egui::Button::new(egui::RichText::new(label).color(egui::Color32::WHITE))
        .fill(egui::Color32::from_rgb(fill[0], fill[1], fill[2]))
        .corner_radius(CORNER);
    let response = ui.add(button);
    // The edge is painted after layout. A stroke on the button changes its size when the pointer is hot.
    if ui.is_rect_visible(response.rect) {
        ui.painter().rect_stroke(
            response.rect,
            CORNER,
            egui::Stroke::new(1.0, egui::Color32::from_rgb(edge[0], edge[1], edge[2])),
            egui::StrokeKind::Inside,
        );
    }
    response
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The `pt9_rests_are_the_deepened_fills` test checks the rest colors.
    /// `BB1_REST` is `0x7A`, `0x44`, `0x7A`. `BB2_REST` is `0x7A`, `0x44`, `0x44`. `GROUND` is `0x44`, `0x5E`, `0x7C`.
    /// It does not paint a bar. It returns nothing.
    #[test]
    fn pt9_rests_are_the_deepened_fills() {
        assert_eq!(BB1_REST, [0x7A, 0x44, 0x7A]);
        assert_eq!(BB2_REST, [0x7A, 0x44, 0x44]);
        assert_eq!(GROUND, [0x44, 0x5E, 0x7C]);
    }

    /// The `acts_show_on_closer_and_layout_pages_and_the_bridge_stays_hidden` test checks page visibility.
    /// `act_visible` is true for 1 and for 12, and false for 9. `bridge_visible` is false for 12 and for 1.
    /// It does not paint a bar. It returns nothing.
    #[test]
    fn acts_show_on_closer_and_layout_pages_and_the_bridge_stays_hidden() {
        assert!(act_visible(1));
        assert!(act_visible(12));
        assert!(!act_visible(9));
        assert!(!bridge_visible(12));
        assert!(!bridge_visible(1));
    }

    /// The `an_unstored_fast_flag_reads_on` test checks an unset Fast flag and a stored off flag.
    /// `fast_reads_on` of `None` is true. `fast_reads_on` of `Some(false)` is false.
    /// It does not paint the control. It returns nothing.
    #[test]
    fn an_unstored_fast_flag_reads_on() {
        assert!(fast_reads_on(None));
        assert!(!fast_reads_on(Some(false)));
    }

    /// The `zoom_clamps` test checks the zoom floor, the zoom ceiling, and one step up.
    /// `zoom_step` of 25 and -25 returns 25. `zoom_step` of 400 and 25 returns 400. `zoom_step` of 100 and 25 returns 125.
    /// It does not paint the percent. It returns nothing.
    #[test]
    fn zoom_clamps() {
        assert_eq!(zoom_step(25, -25), 25);
        assert_eq!(zoom_step(400, 25), 400);
        assert_eq!(zoom_step(100, 25), 125);
    }

    /// The `paint_bar` function paints a default strip with the tools open and returns the shapes.
    /// It builds a context, opens `tools_open`, and runs `ui` with `filter` and no layout mark in a 1400 by 400 central panel. It takes the shapes and clears the texture delta.
    /// It does not change `filter`. It returns those shapes.
    fn paint_bar(filter: &str) -> Vec<egui::epaint::ClippedShape> {
        paint_flags(filter, 12, None, false, false)
    }

    /// The `paint_flags` function paints one strip and returns the shapes.
    /// `page` is the strip page. `marked` is the layout button to fill as selected. `pin_deep` and `reject_deep` choose the deep red fill. The tools are open. The panel is 1400 by 400.
    /// It does not change `filter`. It returns those shapes.
    fn paint_flags(
        filter: &str,
        page: i32,
        marked: Option<&str>,
        pin_deep: bool,
        reject_deep: bool,
    ) -> Vec<egui::epaint::ClippedShape> {
        let ctx = egui::Context::default();
        let mut strip = GraphStrip::default();
        strip.page = page;
        strip.tools_open = true;
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1400.0, 400.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    strip.ui(ui, filter, marked, pin_deep, reject_deep, 20)
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
    }

    /// The `paint_seated` function paints one open bar at `points` and returns the shapes.
    /// `points` is passed into the strip. A size below 8 seats as 8. The tools are open. The panel is 1400 by 400.
    /// It does not change the percent. It returns those shapes.
    fn paint_seated(points: i32) -> Vec<egui::epaint::ClippedShape> {
        let ctx = egui::Context::default();
        let mut strip = GraphStrip::default();
        strip.tools_open = true;
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1400.0, 400.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    strip.ui(ui, "WHOLE", None, false, false, points);
                });
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
    }

    /// The `has_text` function reports whether `word` is painted.
    /// It walks `shapes` for a text shape whose galley equals `word`.
    /// It does not change `shapes`. It returns that flag.
    fn has_text(shapes: &[egui::epaint::ClippedShape], word: &str) -> bool {
        let mut found = false;
        for clipped in shapes {
            walk_shapes(&clipped.shape, &mut |shape| {
                if let egui::Shape::Text(galley) = shape {
                    if galley.galley.text() == word {
                        found = true;
                    }
                }
            });
        }
        found
    }

    /// The `face_points` function returns the point size of `word`.
    /// It walks `shapes` for a text shape whose galley equals `word` and reads the first section's font size.
    /// It does not change `shapes`. It returns that size. A missing word stops the test.
    fn face_points(shapes: &[egui::epaint::ClippedShape], word: &str) -> f32 {
        let mut size = None;
        for clipped in shapes {
            walk_shapes(&clipped.shape, &mut |shape| {
                if let egui::Shape::Text(text) = shape {
                    if text.galley.text() == word {
                        size = text
                            .galley
                            .job
                            .sections
                            .first()
                            .map(|section| section.format.font_id.size);
                    }
                }
            });
        }
        size.unwrap_or_else(|| panic!("{word} has no face"))
    }

    /// The `vertical_rails` function counts the two-pixel vertical marks.
    /// It walks `shapes` for a line segment whose stroke width is 2 and whose ends share an x.
    /// It does not change `shapes`. It returns that count.
    fn vertical_rails(shapes: &[egui::epaint::ClippedShape]) -> usize {
        let mut count = 0;
        for clipped in shapes {
            walk_shapes(&clipped.shape, &mut |shape| {
                if let egui::Shape::LineSegment { points, stroke } = shape {
                    if stroke.width == 2.0 && (points[0].x - points[1].x).abs() < 0.5 {
                        count += 1;
                    }
                }
            });
        }
        count
    }

    /// The `walk_shapes` function visits `shape` and then any nested shapes.
    /// `visit` receives `shape` first. A vector shape then walks each child. Any other shape stops after that visit.
    /// It does not change `shape`. It returns nothing.
    fn walk_shapes(shape: &egui::Shape, visit: &mut dyn FnMut(&egui::Shape)) {
        visit(shape);
        if let egui::Shape::Vec(list) = shape {
            for child in list {
                walk_shapes(child, visit);
            }
        }
    }

    /// The `face_of` function returns the fill behind `word` and the rectangle of that word.
    /// It walks `shapes` for a text shape whose galley equals `word` and for filled rectangles. The word rectangle starts at the text position and uses the galley size. The fill is the smallest filled rectangle that contains the center of that word.
    /// It does not change `shapes`. It returns that fill and that word rectangle. A missing word or a missing fill stops the test.
    fn face_of(shapes: &[egui::epaint::ClippedShape], word: &str) -> (egui::epaint::RectShape, egui::Rect) {
        let mut text = None;
        let mut fills = Vec::new();
        for clipped in shapes {
            walk_shapes(&clipped.shape, &mut |shape| match shape {
                egui::Shape::Text(galley) if galley.galley.text() == word => {
                    let size = galley.galley.size();
                    text = Some(egui::Rect::from_min_size(galley.pos, size));
                }
                egui::Shape::Rect(rect) if rect.fill.a() > 0 => fills.push(rect.clone()),
                _ => {}
            });
        }
        let text = text.expect(word);
        let center = text.center();
        let fill = fills
            .into_iter()
            .filter(|rect| rect.rect.contains(center))
            .min_by(|a, b| {
                let area = |rect: &egui::epaint::RectShape| rect.rect.width() * rect.rect.height();
                area(a).partial_cmp(&area(b)).unwrap_or(std::cmp::Ordering::Equal)
            })
            .unwrap_or_else(|| panic!("{word} has no fill"));
        (fill, text)
    }

    /// The `reichenbach_wears_the_selected_face` test checks which filter name wears `SELECTED`.
    /// A bar filtered by `WHOLE` paints `WHOLE` in `SELECTED` and `REICHENBACH` in `BB1_REST`. A bar filtered by `REICHENBACH` paints `WHOLE` in `BB1_REST` and `REICHENBACH` in `SELECTED`.
    /// It does not change the filter constants. It returns nothing.
    #[test]
    fn reichenbach_wears_the_selected_face() {
        let whole = paint_bar("WHOLE");
        let (whole_face, _) = face_of(&whole, "WHOLE");
        let (rest_face, _) = face_of(&whole, "REICHENBACH");
        assert_eq!(
            [whole_face.fill.r(), whole_face.fill.g(), whole_face.fill.b()],
            SELECTED
        );
        assert_eq!(
            [rest_face.fill.r(), rest_face.fill.g(), rest_face.fill.b()],
            BB1_REST
        );
        let lens = paint_bar("REICHENBACH");
        let (whole_face, _) = face_of(&lens, "WHOLE");
        let (lens_face, _) = face_of(&lens, "REICHENBACH");
        assert_eq!(
            [whole_face.fill.r(), whole_face.fill.g(), whole_face.fill.b()],
            BB1_REST
        );
        assert_eq!(
            [lens_face.fill.r(), lens_face.fill.g(), lens_face.fill.b()],
            SELECTED
        );
    }

    /// The `a_graph_button_wears_the_canvas_corner` test checks the button corner and the LOAD pad.
    /// `CORNER` is 6. A bar filtered by `WHOLE` paints `LOAD`, `v`, `RESET LAYOUT`, and `+` with that corner on every corner. Each of those fills is taller and wider than twice the corner plus one. `LOAD` keeps about 10 pixels beside the word and about 4 pixels above and below it.
    /// It does not change `CORNER`. It returns nothing.
    #[test]
    fn a_graph_button_wears_the_canvas_corner() {
        assert_eq!(CORNER, 6);
        let shapes = paint_bar("WHOLE");
        for word in ["LOAD", "v", "RESET LAYOUT", "+"] {
            let (fill, text) = face_of(&shapes, word);
            assert_eq!(
                fill.corner_radius,
                egui::CornerRadius::same(CORNER),
                "{word}"
            );
            let short = fill.rect.width().min(fill.rect.height());
            assert!(
                f32::from(CORNER) * 2.0 + 1.0 < short,
                "{word} is a pill: radius {CORNER} on {short}"
            );
            if word == "LOAD" {
                let pad_x = (fill.rect.width() - text.width()) * 0.5;
                let pad_y = (fill.rect.height() - text.height()) * 0.5;
                assert!((pad_x - 10.0).abs() < 1.5, "LOAD side pad {pad_x}");
                assert!((pad_y - 4.0).abs() < 1.5, "LOAD text pad {pad_y}");
            }
        }
    }

    /// The `the_zoom_field_seats_a_typed_percent` test checks the typed zoom.
    /// Empty text and a non-integer restore the current digits and leave the percent. `10` clamps to 25. `500` clamps to 400. `150` seats 150. A step of -25 from 100 writes 75 and clears a waiting edit.
    /// It does not paint a bar. It returns nothing.
    #[test]
    fn the_zoom_field_seats_a_typed_percent() {
        let mut strip = GraphStrip::default();
        strip.zoom_text.clear();
        strip.apply_typed_zoom();
        assert_eq!(strip.zoom, 100);
        assert_eq!(strip.zoom_text, "100");
        strip.zoom_text = "nope".to_string();
        strip.apply_typed_zoom();
        assert_eq!(strip.zoom, 100);
        assert_eq!(strip.zoom_text, "100");
        strip.zoom_text = "10".to_string();
        strip.apply_typed_zoom();
        assert_eq!(strip.zoom, 25);
        assert_eq!(strip.zoom_text, "25");
        strip.zoom_text = "500".to_string();
        strip.apply_typed_zoom();
        assert_eq!(strip.zoom, 400);
        strip.zoom_text = "150".to_string();
        strip.apply_typed_zoom();
        assert_eq!(strip.zoom, 150);
        assert_eq!(strip.zoom_text, "150");
        strip.zoom_due = Some(std::time::Instant::now());
        strip.step_zoom(-25);
        assert_eq!(strip.zoom, 125);
        assert_eq!(strip.zoom_text, "125");
        assert!(strip.zoom_due.is_none());
    }

    /// The `the_zoom_unit_shows_the_word_the_digits_and_ascii_steps` test checks the zoom paint.
    /// A bar paints `Zoom`, `-`, `100`, and `+`. It does not paint `100%` and it does not paint the unicode minus.
    /// The second row paints two vertical rails, both on the first row. The bridge is not painted.
    /// It does not change the percent. It returns nothing.
    #[test]
    fn the_zoom_unit_shows_the_word_the_digits_and_ascii_steps() {
        let shapes = paint_bar("WHOLE");
        assert!(has_text(&shapes, "Zoom"));
        assert!(has_text(&shapes, "-"));
        assert!(has_text(&shapes, "100"));
        assert!(has_text(&shapes, "+"));
        assert!(!has_text(&shapes, "100%"));
        assert!(!has_text(&shapes, "\u{2212}"));
        assert_eq!(vertical_rails(&shapes), 2);
    }

    /// The `the_zoom_word_and_digits_wear_the_bar_face` test checks the zoom face.
    /// A bar seated at 20 paints `Zoom`, `100`, and `RESET LAYOUT` at 20. A bar seated at 11, 16, or 28 paints those words and `-` at that size. A bar seated at 4 paints them at 8.
    /// It does not change the percent. It returns nothing.
    #[test]
    fn the_zoom_word_and_digits_wear_the_bar_face() {
        let open = paint_bar("WHOLE");
        let word = face_points(&open, "Zoom");
        let digits = face_points(&open, "100");
        let reset = face_points(&open, "RESET LAYOUT");
        assert_eq!(word, reset);
        assert_eq!(digits, reset);
        assert!((word - 20.0).abs() < 0.01, "Zoom is {word}");
        for points in [11, 16, 28] {
            let seated = paint_seated(points);
            for name in ["Zoom", "100", "-", "RESET LAYOUT"] {
                let size = face_points(&seated, name);
                assert!(
                    (size - points as f32).abs() < 0.01,
                    "{name} is {size} at {points}"
                );
            }
        }
        let floored = paint_seated(4);
        for name in ["Zoom", "100", "-", "RESET LAYOUT"] {
            let size = face_points(&floored, name);
            assert!((size - 8.0).abs() < 0.01, "{name} is {size} at 4");
        }
    }

    /// The `pin_and_reject_wear_the_deep_red_when_every_pick_is_on` test checks the act fills.
    /// A deep pin and a deep reject paint `PIN` and `REJECT` in `PRESSED`. `SPLIT` stays `BB2_REST`. An ordinary pass paints `PIN` in `BB2_REST`.
    /// It does not change the model. It returns nothing.
    #[test]
    fn pin_and_reject_wear_the_deep_red_when_every_pick_is_on() {
        let deep = paint_flags("WHOLE", 12, None, true, true);
        let (pin, _) = face_of(&deep, "PIN");
        let (reject, _) = face_of(&deep, "REJECT");
        let (split, _) = face_of(&deep, "SPLIT");
        assert_eq!([pin.fill.r(), pin.fill.g(), pin.fill.b()], PRESSED);
        assert_eq!(
            [reject.fill.r(), reject.fill.g(), reject.fill.b()],
            PRESSED
        );
        assert_eq!([split.fill.r(), split.fill.g(), split.fill.b()], BB2_REST);
        let plain = paint_flags("WHOLE", 12, None, false, false);
        let (pin, _) = face_of(&plain, "PIN");
        assert_eq!([pin.fill.r(), pin.fill.g(), pin.fill.b()], BB2_REST);
    }

    /// The `the_layout_word_marks_the_button_on_the_everything_page` test checks the layout fill.
    /// Page 10 with `FORCE` paints `FORCE` in `SELECTED` and `LAYERED` in `BB1_REST`. Page 12 with no mark paints `FORCE` in `BB1_REST`.
    /// It does not change the page rules. It returns nothing.
    #[test]
    fn the_layout_word_marks_the_button_on_the_everything_page() {
        let marked = paint_flags("WHOLE", 10, Some("FORCE"), false, false);
        let (force, _) = face_of(&marked, "FORCE");
        let (layered, _) = face_of(&marked, "LAYERED");
        assert_eq!([force.fill.r(), force.fill.g(), force.fill.b()], SELECTED);
        assert_eq!(
            [layered.fill.r(), layered.fill.g(), layered.fill.b()],
            BB1_REST
        );
        let quiet = paint_flags("WHOLE", 12, None, false, false);
        let (force, _) = face_of(&quiet, "FORCE");
        assert_eq!([force.fill.r(), force.fill.g(), force.fill.b()], BB1_REST);
    }

    /// The `every_bar_control_has_its_hover_sentence` test checks the hover words.
    /// Each named control returns the sentence the Java bar shows. The parent fold, the tools mark, and the Fast sentence are the same words.
    /// It does not paint a bar. It returns nothing.
    #[test]
    fn every_bar_control_has_its_hover_sentence() {
        assert_eq!(control_tip("MODEL"), Some("MODEL. Leave the filter as it is."));
        assert_eq!(
            control_tip("LOAD"),
            Some("LOAD. Clear this graph and infer the conversation again.")
        );
        assert_eq!(control_tip("STOP"), Some("STOP. Stop this graph load."));
        assert_eq!(control_tip("PALETTE"), Some("PALETTE. Store a chosen ink."));
        assert_eq!(
            control_tip("EVERYTHING"),
            Some("EVERYTHING. Leave the closer picture. Open the clustered wrap.")
        );
        assert_eq!(
            control_tip("LAYERED"),
            Some("LAYERED. Open the layered reference.")
        );
        assert_eq!(control_tip("FORCE"), Some("FORCE. Open the force reference."));
        assert_eq!(control_tip("RADIAL"), Some("RADIAL. Open the radial reference."));
        assert_eq!(
            control_tip("PIN"),
            Some("PIN. Store or clear the pin on each selected intent.")
        );
        assert_eq!(
            control_tip("REJECT"),
            Some("REJECT. Store or clear the reject on each selected intent.")
        );
        assert_eq!(
            control_tip("DEMOTE"),
            Some("DEMOTE. Turn each selected intent into a meat word of every intent it joins.")
        );
        assert_eq!(FAST_TIP, "Fast sends the fast preamble. Deep sends the deep preamble.");
        assert!(parent_tip(true).starts_with("Fold the graph bar."));
        assert!(parent_tip(false).starts_with("Show the graph bar."));
        assert!(tools_tip(true).starts_with("Hide the second graph bar."));
        assert!(tools_tip(false).starts_with("Show the second graph bar."));
        assert_eq!(control_tip("missing"), None);
    }
}
/*****************************************************************************************
 * End of Class: strip.rs 122026
 ****************************************************************************************/

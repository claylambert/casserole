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
}

impl Default for GraphStrip {
    /// The `default` method returns a strip on the force page with the bars open.
    /// `page` is 12. `fast` is unset. `zoom` is 100. `bars_open` is true. `tools_open` is false. The four rectangles are empty. `pressed` is empty. `layout_quiet` is false.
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
        }
    }
}

impl GraphStrip {
    /// The `ui` method paints the north bar. The north panel keeps the full width. BB1 is the first row. BB2 is the row under it.
    /// While the bars are folded, a primary click inside `parent_rect` opens the bars for this pass and remembers that the open came from that click. The four rectangles and `pressed` are then cleared. The frame uses the full available width, no inner margin, item spacing of 4, and button padding of 10 by 4. Open bars paint BB1 through `paint_bb1` with `filter`, and paint BB2 when `tools_open` is set. Folded bars paint the unfold line.
    /// It does not place the picture. It returns nothing.
    pub fn ui(&mut self, ui: &mut egui::Ui, filter: &str) {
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
                ui.spacing_mut().item_spacing = egui::vec2(4.0, 4.0);
                ui.spacing_mut().button_padding = egui::vec2(10.0, 4.0);
                if self.bars_open {
                    let row_w = ui.available_width();
                    let bb1 = full_row(ui, row_w, |ui| self.paint_bb1(ui, opened_now, filter));
                    self.bb1_rect = Some(bb1);
                    if self.tools_open {
                        let bb2 = full_row(ui, row_w, |ui| self.paint_bb2(ui));
                        self.bb2_rect = Some(bb2);
                    }
                } else {
                    self.paint_fold_line(ui, width);
                }
            });
    }

    /// The `paint_bb1` method paints the first row.
    /// The leading `v` is stored as `parent_rect`. A click on it folds the bars unless `opened_now` is true. A rail follows. Each name in `ROW_A` is visited in order. `PALETTE` paints the Fast control first. `LAYERED`, `FORCE`, and `RADIAL` are skipped when `layout_visible` of `page` is false. A layout name is selected when `layout_quiet` is false and the name matches the page: `FORCE` on 12, `LAYERED` on 11, `RADIAL` on 13. `WHOLE` is selected when `filter` is `WHOLE`. `REICHENBACH` is selected when `filter` is `REICHENBACH`. Those two names also receive their hover sentences. A click stores the name in `pressed`. A rail follows the names. The trailing mark is `^` when the tools are open and `v` when they are not. A click on that mark toggles `tools_open`, and its rectangle is stored.
    /// It does not change `page` or `filter`. It returns nothing.
    fn paint_bb1(&mut self, ui: &mut egui::Ui, opened_now: bool, filter: &str) {
        let parent = face(ui, "v", true, false);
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
            let layout_on = !self.layout_quiet
                && (*name == "FORCE" && self.page == 12
                    || *name == "LAYERED" && self.page == 11
                    || *name == "RADIAL" && self.page == 13);
            // WHOLE and REICHENBACH wear the selected face. The click leaves the page.
            let filter_on = (*name == "WHOLE" && filter == "WHOLE")
                || (*name == "REICHENBACH" && filter == "REICHENBACH");
            let response = face(ui, name, true, layout_on || filter_on);
            let response = match *name {
                "WHOLE" => response.on_hover_text("WHOLE. Show every intent."),
                "REICHENBACH" => {
                    response.on_hover_text("REICHENBACH. Show the intents the sink allows.")
                }
                _ => response,
            };
            if response.clicked() {
                self.pressed = Some((*name).to_string());
            }
        }
        rail(ui);
        let mark = if self.tools_open { "^" } else { "v" };
        let tools = face(ui, mark, true, false);
        self.tools_rect = Some(tools.rect);
        if tools.clicked() {
            self.tools_open = !self.tools_open;
        }
    }

    /// The `paint_bb2` method paints the second row.
    /// A click on `RESET LAYOUT` stores that name in `pressed`. A click on the minus mark steps `zoom` by -25. The percent is labeled in white. A click on the plus mark steps `zoom` by 25. A rail follows. Each later name in `ROW_B` is painted only while `act_visible` of `page` is true, and a click stores that name in `pressed`.
    /// It does not change `page`. It returns nothing.
    fn paint_bb2(&mut self, ui: &mut egui::Ui) {
        if face(ui, "RESET LAYOUT", false, false).clicked() {
            self.pressed = Some("RESET LAYOUT".to_string());
        }
        if face(ui, "−", false, false).clicked() {
            self.zoom = zoom_step(self.zoom, -25);
        }
        ui.label(
            egui::RichText::new(format!("{}%", self.zoom)).color(egui::Color32::WHITE),
        );
        if face(ui, "+", false, false).clicked() {
            self.zoom = zoom_step(self.zoom, 25);
        }
        rail(ui);
        for name in ROW_B.iter().skip(1) {
            if !act_visible(self.page) {
                continue;
            }
            if face(ui, name, false, false).clicked() {
                self.pressed = Some((*name).to_string());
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
        if response.clicked() {
            self.fast = Some(!on);
        }
        let word = if fast_reads_on(self.fast) { "Fast" } else { "Deep" };
        ui.label(egui::RichText::new(word).color(egui::Color32::from_rgb(0xFF, 0xF8, 0xE8)));
    }

    /// The `paint_fold_line` method paints the folded unfold mark and the line beside it.
    /// The `^` face is stored as `parent_rect`. A click on it sets `bars_open`. The line is `width` minus 48, and at least 8, long. It is drawn through the vertical center in gray.
    /// It does not paint BB1 or BB2. It returns nothing.
    fn paint_fold_line(&mut self, ui: &mut egui::Ui, width: f32) {
        ui.horizontal(|ui| {
            let unfold = face(ui, "^", true, false);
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

/// The `full_row` function paints one horizontal row at `width` and returns its rectangle.
/// It sets the minimum width, opens a horizontal layout, sets that width again, and calls `add`.
/// It does not choose the faces. It returns the layout rectangle.
fn full_row(ui: &mut egui::Ui, width: f32, add: impl FnOnce(&mut egui::Ui)) -> egui::Rect {
    ui.set_min_width(width);
    ui.horizontal(|ui| {
        ui.set_min_width(width);
        add(ui);
    })
    .response
    .rect
}

/// The `rail` function paints one vertical separator.
/// It allocates an 8 by 18 hover rectangle and draws a 2-pixel gray line through its horizontal center.
/// It does not take a click. It returns nothing.
fn rail(ui: &mut egui::Ui) {
    let (rect, _) = ui.allocate_exact_size(egui::vec2(8.0, 18.0), egui::Sense::hover());
    let x = rect.center().x;
    ui.painter().line_segment(
        [egui::pos2(x, rect.top()), egui::pos2(x, rect.bottom())],
        egui::Stroke::new(2.0, egui::Color32::from_rgb(0x8A, 0x8A, 0x8A)),
    );
}

/// The `face` function paints one bar button and returns its response.
/// `selected` true fills with `SELECTED`. Otherwise `bb1` true fills with `BB1_REST` and false fills with `BB2_REST`. The edge is `EDGE_BB2` when the button is selected and `label` is `WHOLE` or `REICHENBACH`. Otherwise `bb1` true uses `EDGE_BB1` and false uses `EDGE_BB2`. The button text is white, the corner is `CORNER`, and the stroke is painted inside the laid-out rectangle when that rectangle is visible.
/// It does not store `pressed`. It returns the button response.
fn face(ui: &mut egui::Ui, label: &str, bb1: bool, selected: bool) -> egui::Response {
    let fill = if selected {
        SELECTED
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
    /// It builds a context, opens `tools_open`, and runs `ui` with `filter` in a 1400 by 400 central panel. It takes the shapes and clears the texture delta.
    /// It does not change `filter`. It returns those shapes.
    fn paint_bar(filter: &str) -> Vec<egui::epaint::ClippedShape> {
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
                egui::CentralPanel::default().show(ctx, |ui| strip.ui(ui, filter));
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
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
}
/*****************************************************************************************
 * End of Class: strip.rs 122026
 ****************************************************************************************/

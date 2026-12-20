//! The inspector list. The pending row sits south of the scroll.
//! The row wears the intent-label ground. A one-pixel rule sits above that fill. The face is the control-bar size.
//! It paints the names it is given. It does not change the model and it does not scroll the picture.

const PANE: egui::Color32 = egui::Color32::from_rgb(0x2A, 0x1B, 0x42);
const INK: egui::Color32 = egui::Color32::from_rgb(0xE0, 0xF4, 0xFF);
/// Selection sapphire. A mood intent name wears it. A derived intent keeps [`INK`].
const SAPPHIRE: egui::Color32 = egui::Color32::from_rgb(0x2E, 0x86, 0xFF);
/// The scroll edge above the pending strip.
const RULE: egui::Color32 = egui::Color32::from_rgb(0x82, 0x87, 0x90);
const RULE_PX: f32 = 1.0;
/// Java `typeSize` seats a size below 8 as 8.
const TYPE_FLOOR: i32 = 8;
/// Java `typePoints` starts at 20, then the control bar seats its size.
const TYPE_OPEN: i32 = 20;

pub struct GraphInspector {
    pub pending: i32,
    /// The control-bar size. The pending strip uses it.
    pub type_points: i32,
    /// The south row. None while the count is zero.
    pub foot: Option<egui::Rect>,
    /// The scroll viewport. The apple bar's right edge is this rectangle's right.
    #[cfg(test)]
    pub scroll: Option<egui::Rect>,
    /// Each intent row, in list order. The click test aims at the row.
    #[cfg(test)]
    pub rows: Vec<(String, egui::Rect)>,
}

impl Default for GraphInspector {
    /// The `default` method returns an inspector with no pending count.
    /// `pending` is 0. `type_points` is `TYPE_OPEN`. `foot` is empty. A test build also leaves `scroll` empty and `rows` empty.
    /// It does not paint. It returns that inspector.
    fn default() -> Self {
        Self {
            pending: 0,
            type_points: TYPE_OPEN,
            foot: None,
            #[cfg(test)]
            scroll: None,
            #[cfg(test)]
            rows: Vec::new(),
        }
    }
}

impl GraphInspector {
    /// The `pending_line` method returns the waiting line. A zero count hides it.
    /// `pending` above zero returns `pending updates:` plus that count. Zero or less returns nothing.
    /// It does not change `self`. It returns that line or nothing.
    pub fn pending_line(&self) -> Option<String> {
        if self.pending > 0 {
            Some(format!("pending updates: {}", self.pending))
        } else {
            None
        }
    }

    /// The `ui` method paints the intent list and the pending strip, and returns a clicked name.
    /// The list keeps the host above the pending strip. A pending count of zero leaves no strip. A test build clears `scroll` and `rows` first. A list at least one pixel wide and tall is filled with the pane color, clipped, and scrolled in both directions. Only rows inside the clip are painted. A name in `moods` is sapphire. A name in `picked` that is not a mood is `0x00D7FF` on the selection fill. Any other name is `INK`. A click returns that name and whether control or command is down. The pending line, when present, stores `foot`, paints a one-pixel rule, paints the badge gradient under that rule, and draws the line. A missing line clears `foot`. The host is then allocated for hover.
    /// It does not change `names`, `picked`, `moods`, or `pending`. It returns the click, or nothing when no row was clicked.
    pub fn ui(
        &mut self,
        ui: &mut egui::Ui,
        names: &[String],
        picked: &[String],
        moods: &[String],
    ) -> Option<(String, bool)> {
        let host = ui.available_rect_before_wrap();
        let foot_h = if self.pending > 0 {
            self.strip_height(ui)
        } else {
            0.0
        };
        let list_bottom = (host.bottom() - foot_h).max(host.top());
        let list = egui::Rect::from_min_max(host.min, egui::pos2(host.right(), list_bottom));
        let mut hit = None;
        #[cfg(test)]
        {
            self.scroll = None;
            self.rows.clear();
        }
        if list.height() >= 1.0 && list.width() >= 1.0 {
            let mut column = ui.new_child(
                egui::UiBuilder::new()
                    .id_salt("graph-inspector-list")
                    .max_rect(list)
                    .layout(egui::Layout::top_down(egui::Align::Min)),
            );
            column.set_clip_rect(list.intersect(column.clip_rect()));
            column.painter().rect_filled(list, 0.0, PANE);
            // The viewport fills the column. The apple bar is the right strip of that viewport.
            // The list is as tall as the intent count. Paint and sense only the rows inside the clip.
            let shown = crate::chrome::show_apple(
                &mut column,
                egui::ScrollArea::both()
                    .id_salt("graph-inspector")
                    .max_height(list.height())
                    .auto_shrink([false, false]),
                egui::Vec2b::TRUE,
                |ui| {
                    let more = ui.input(|input| input.modifiers.ctrl || input.modifiers.command);
                    let font = egui::TextStyle::Button.resolve(ui.style());
                    let text_h = ui.fonts_mut(|fonts| fonts.row_height(&font));
                    let row_h = text_h.max(ui.spacing().interact_size.y);
                    let gap = ui.spacing().item_spacing.y;
                    let stride = (row_h + gap).max(1.0);
                    let count = names.len();
                    let total = if count == 0 {
                        0.0
                    } else {
                        count as f32 * stride - gap
                    };
                    let width = ui.available_width().max(1.0);
                    let (rect, _) = ui.allocate_exact_size(egui::vec2(width, total), egui::Sense::hover());
                    let clip = ui.clip_rect();
                    let first = ((clip.top() - rect.top()) / stride).floor().max(0.0) as usize;
                    let last = ((clip.bottom() - rect.top()) / stride).ceil().max(0.0) as usize;
                    let last = last.min(count);
                    let first = first.min(last);
                    let mut hit = None;
                    for index in first..last {
                        let name = &names[index];
                        let top = rect.top() + index as f32 * stride;
                        let row = egui::Rect::from_min_size(egui::pos2(rect.left(), top), egui::vec2(rect.width(), row_h));
                        let chosen = picked.iter().any(|id| id == name);
                        let mood = moods.iter().any(|aim| aim == name);
                        let ink = if mood {
                            SAPPHIRE
                        } else if chosen {
                            egui::Color32::from_rgb(0x00, 0xD7, 0xFF)
                        } else {
                            INK
                        };
                        if chosen {
                            ui.painter().rect_filled(row, 0.0, ui.visuals().selection.bg_fill);
                        }
                        let galley = ui.painter().layout(name.clone(), font.clone(), ink, row.width().max(1.0));
                        ui.painter().galley(egui::pos2(row.left() + 4.0, row.top()), galley, ink);
                        let response = ui.interact(row, ui.scope_id().with(name), egui::Sense::click());
                        #[cfg(test)]
                        self.rows.push((name.clone(), row));
                        if response.clicked() {
                            hit = Some((name.clone(), more));
                        }
                    }
                    hit
                },
            );
            #[cfg(test)]
            {
                self.scroll = Some(shown.inner_rect);
            }
            hit = shown.inner;
        }
        if let Some(line) = self.pending_line() {
            let foot = egui::Rect::from_min_max(
                egui::pos2(host.left(), list_bottom),
                host.right_bottom(),
            );
            self.foot = Some(foot);
            let rule = egui::Rect::from_min_max(
                foot.min,
                egui::pos2(foot.right(), foot.top() + RULE_PX),
            );
            let band = egui::Rect::from_min_max(
                egui::pos2(foot.left(), rule.bottom()),
                foot.right_bottom(),
            );
            ui.painter().rect_filled(rule, 0.0, RULE);
            crate::graph::mark::paint_gradient(
                ui.painter(),
                band,
                0.0,
                crate::graph::mark::TOP,
                crate::graph::mark::BOTTOM,
            );
            let galley = ui.painter().layout(
                line,
                self.strip_font(),
                INK,
                (foot.width() - 16.0).max(1.0),
            );
            let pos = egui::pos2(foot.left() + 8.0, band.top() + 4.0);
            ui.painter().galley(pos, galley, INK);
        } else {
            self.foot = None;
        }
        let _ = ui.allocate_rect(host, egui::Sense::hover());
        hit
    }

    /// The `strip_font` method returns the pending-strip font. Sans serif at the control-bar size. A size below 8 seats as 8.
    /// It asks `seated_points` for the size and builds a proportional font at that size.
    /// It does not change `self`. It returns that font.
    fn strip_font(&self) -> egui::FontId {
        egui::FontId::proportional(self.seated_points() as f32)
    }

    /// The `seated_points` method returns the control-bar size used for the strip.
    /// `type_points` below `TYPE_FLOOR` returns `TYPE_FLOOR`. Any other `type_points` is returned as it stands.
    /// It does not change `self`. It returns that size.
    fn seated_points(&self) -> i32 {
        if self.type_points < TYPE_FLOOR {
            TYPE_FLOOR
        } else {
            self.type_points
        }
    }

    /// The `strip_height` method returns the pending band height.
    /// The band is the face height plus the inset of 4 above and 4 below, plus `RULE_PX`. The face height is the row height of `strip_font` from `ui`.
    /// It does not change `self`. It returns that height.
    fn strip_height(&self, ui: &egui::Ui) -> f32 {
        let font = self.strip_font();
        let row = ui.fonts_mut(|fonts| fonts.row_height(&font));
        row + 8.0 + RULE_PX
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The `paint` function paints one inspector and returns the shapes.
    /// It builds a default inspector, copies `names`, `picked`, and `moods` into owned lists, and runs `ui` in a 400 by 300 central panel. It clears the texture delta and takes the shapes.
    /// It does not keep the inspector. It returns those shapes.
    fn paint(names: &[&str], picked: &[&str], moods: &[&str]) -> Vec<egui::epaint::ClippedShape> {
        let ctx = egui::Context::default();
        let mut inspector = GraphInspector::default();
        let names: Vec<String> = names.iter().map(|name| (*name).to_string()).collect();
        let picked: Vec<String> = picked.iter().map(|name| (*name).to_string()).collect();
        let moods: Vec<String> = moods.iter().map(|name| (*name).to_string()).collect();
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(400.0, 300.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    let _ = inspector.ui(ui, &names, &picked, &moods);
                });
            },
        );
        output.textures_delta.clear();
        std::mem::take(&mut output.shapes)
    }

    /// The `letter` function returns the color of `word` in `shapes`.
    /// It walks each clipped shape. A text shape whose galley equals `word` takes the color of the first section. Nested shape lists are opened. The first color found is kept.
    /// It does not change `shapes`. It returns that color. A missing word stops the test.
    fn letter(shapes: &[egui::epaint::ClippedShape], word: &str) -> egui::Color32 {
        /// The `walk` function stores the color of `word` when `shape` draws it.
        /// A text shape whose galley equals `word` stores the first section color in `found`. A vector shape walks each child. Any other shape is left alone.
        /// It does not change `shape`. It returns nothing.
        fn walk(shape: &egui::Shape, word: &str, found: &mut Option<egui::Color32>) {
            match shape {
                egui::Shape::Text(text) if text.galley.text() == word => {
                    let section = text.galley.job.sections.first().expect("section");
                    *found = Some(section.format.color);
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

    /// The `a_mood_intent_name_is_sapphire` test checks mood ink against selection ink.
    /// `calm` as a mood and `house` unpicked paints `calm` in `SAPPHIRE` and `house` in `INK`. Adding `house` to the picked names paints `house` in `0x00D7FF` and leaves `calm` in `SAPPHIRE`. Picking `calm` while it stays a mood still paints `calm` in `SAPPHIRE` and `house` in `INK`.
    /// It does not change `SAPPHIRE` or `INK`. It returns nothing.
    #[test]
    fn a_mood_intent_name_is_sapphire() {
        let quiet = paint(&["house", "calm"], &[], &["calm"]);
        assert_eq!(letter(&quiet, "calm"), SAPPHIRE);
        assert_eq!(letter(&quiet, "house"), INK);
        let held = paint(&["house", "calm"], &["house"], &["calm"]);
        assert_eq!(letter(&held, "house"), egui::Color32::from_rgb(0x00, 0xD7, 0xFF));
        assert_eq!(letter(&held, "calm"), SAPPHIRE);
        let mood_held = paint(&["house", "calm"], &["calm"], &["calm"]);
        assert_eq!(letter(&mood_held, "calm"), SAPPHIRE);
        assert_eq!(letter(&mood_held, "house"), INK);
    }

    /// The `texts` function returns every text string painted in `shapes`.
    /// It walks each clipped shape and collects galley text in visit order.
    /// It does not change `shapes`. It returns those strings.
    fn texts(shapes: &[egui::epaint::ClippedShape]) -> Vec<String> {
        /// The `walk` function appends text from `shape` onto `found`.
        /// A text shape appends its galley text. A vector shape walks each child. Any other shape is left alone.
        /// It does not change `shape`. It returns nothing.
        fn walk(shape: &egui::Shape, found: &mut Vec<String>) {
            match shape {
                egui::Shape::Text(text) => found.push(text.galley.text().to_string()),
                egui::Shape::Vec(list) => {
                    for child in list {
                        walk(child, found);
                    }
                }
                _ => {}
            }
        }
        let mut found = Vec::new();
        for clipped in shapes {
            walk(&clipped.shape, &mut found);
        }
        found
    }

    /// The `a_long_list_paints_the_rows_inside_the_clip` test paints 200 rows and reads the clip.
    /// The names are `row-000` through `row-199`. The painted text includes `row-000`, omits `row-199`, holds fewer than 80 row lines, and is not empty.
    /// It does not pick a row. It returns nothing.
    #[test]
    fn a_long_list_paints_the_rows_inside_the_clip() {
        let names: Vec<String> = (0..200).map(|index| format!("row-{index:03}")).collect();
        let refs: Vec<&str> = names.iter().map(String::as_str).collect();
        let shapes = paint(&refs, &[], &[]);
        let lines = texts(&shapes);
        let rows: Vec<&String> = lines.iter().filter(|line| line.starts_with("row-")).collect();
        assert!(rows.iter().any(|line| line.as_str() == "row-000"), "the first row left the clip");
        assert!(rows.iter().all(|line| line.as_str() != "row-199"), "the last row was painted");
        assert!(rows.len() < 80, "painted {} of 200", rows.len());
        assert!(!rows.is_empty());
    }
}
/*****************************************************************************************
 * End of Class: inspector.rs 122026
 ****************************************************************************************/

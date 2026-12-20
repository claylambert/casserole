//! The palette chooser. The list holds one bar for each slot an intent wears.
//! The list is taken when the chooser opens. A later recolor leaves that list.
//! A selected bar edits that color.
//! Nodes that wear the old color take the new color.
//! A per-user file keeps a slot that differs from the generated color.
//! Loading that file sets the slot ink. It does not walk the model.

use crate::graph::model::GraphModel;

const SAMPLES: [&str; 8] = [
    "#6B93FF", "#E879F9", "#00C853", "#D9F26A", "#A07BFF", "#67E8F9", "#112233", "#ABCDEF",
];

/// The slot colors a seal hands to nodes.
/// Slot 0 starts as the first ring color. A later slot starts as the generated color.
pub struct GraphPalette {
    inks: Vec<String>,
    /// The slot indexes taken when the chooser opened. The paint does not rebuild this list.
    shown: Vec<i32>,
    open: bool,
    /// The next paint seats the window on the right. A title drag keeps the place after that.
    seat: bool,
    selected: i32,
    hex_buf: String,
    hex_for: i32,
    /// The login whose override file this table wears. Empty means the table is not seated.
    owner: String,
    /// The `.casserole` directory for that login. None means the table does not write.
    home: Option<std::path::PathBuf>,
    /// A file whose version is not 1 stays unread and unwritten.
    blocked: bool,
    /// The swatch a test clicks. The paint writes it.
    #[cfg(test)]
    pub(crate) sample_at: Option<egui::Pos2>,
    /// The first worn bar a test clicks. The paint writes it.
    #[cfg(test)]
    pub(crate) bar_at: Option<egui::Pos2>,
    /// The palette window a test drags. The paint writes it.
    #[cfg(test)]
    pub(crate) frame: Option<egui::Rect>,
}

impl GraphPalette {
    /// The `new` method returns a palette with one slot for each index in `span`.
    /// The chooser starts closed and unseated. `selected` is 0, the hex buffer is empty, `hex_for` is -1, the owner is empty, `home` is empty, and the file is not blocked. It then calls `fit` with `span`. A span below 1 becomes 1. A span above 100 becomes 100.
    /// It does not read a file. It returns that palette.
    pub fn new(span: i32) -> Self {
        let mut palette = Self {
            inks: Vec::new(),
            shown: Vec::new(),
            open: false,
            seat: false,
            selected: 0,
            hex_buf: String::new(),
            hex_for: -1,
            owner: String::new(),
            home: None,
            blocked: false,
            #[cfg(test)]
            sample_at: None,
            #[cfg(test)]
            bar_at: None,
            #[cfg(test)]
            frame: None,
        };
        palette.fit(span);
        palette
    }

    /// The `fit` method grows or shrinks the table. A slot that already holds a color keeps that color.
    /// `span` is clamped to 1 through 100. A longer table is truncated to that count. Each missing index is filled with `palette_hex` of that index and the clamped size. A `selected` index at or past the new size becomes 0, and `hex_for` becomes -1.
    /// It does not change `shown`, `open`, or a model. It returns nothing.
    pub fn fit(&mut self, span: i32) {
        let size = span.clamp(1, 100);
        let count = size as usize;
        if self.inks.len() > count {
            self.inks.truncate(count);
        }
        let have = self.inks.len() as i32;
        for index in have..size {
            self.inks
                .push(crate::graph::picture::palette_hex(index, size));
        }
        if self.selected >= size {
            self.selected = 0;
            self.hex_for = -1;
        }
    }

    /// The `inks` method returns the slot colors.
    /// The slice is the table in slot order.
    /// It does not clone the table and it does not change `self`. It returns that slice.
    pub fn inks(&self) -> &[String] {
        &self.inks
    }

    /// The `ink` method returns the color on one slot. An index past the span wraps.
    /// An empty table returns `palette_hex` of `index` and span 1. Any other table wraps `index` into the table length and clones that color.
    /// It does not change `self`. It returns that color.
    pub fn ink(&self, index: i32) -> String {
        if self.inks.is_empty() {
            return crate::graph::picture::palette_hex(index, 1);
        }
        let at = index.rem_euclid(self.inks.len() as i32) as usize;
        self.inks[at].clone()
    }

    /// The `open` method opens the chooser on the colors an intent in `model` wears.
    /// `shown` becomes `worn_slots` of `model`. `open` becomes true. `seat` becomes true. The list is taken once. A later recolor leaves that list until the next open. The first worn slot becomes `selected`, and `hex_for` becomes -1. The first worn slot is the chooser. No worn slot writes nothing: `selected` and `hex_for` stay as they are.
    /// It does not change the slot colors or `model`. It returns nothing.
    pub fn open(&mut self, model: &GraphModel) {
        self.shown = self.worn_slots(model);
        self.open = true;
        self.seat = true;
        if let Some(&first) = self.shown.first() {
            self.selected = first;
            self.hex_for = -1;
        }
    }

    /// The `worn_slots` method returns the slots whose ink an intent wears, in slot order.
    /// It walks every slot index. A slot is kept when `names_for` of `model` and that index is not empty. A slot that no intent wears is absent. A color that no slot holds is absent.
    /// It does not change `self` or `model`. It returns those indexes.
    fn worn_slots(&self, model: &GraphModel) -> Vec<i32> {
        let mut worn = Vec::new();
        let span = self.inks.len() as i32;
        for index in 0..span {
            if !self.names_for(model, index).is_empty() {
                worn.push(index);
            }
        }
        worn
    }

    /// The `chooser_live` method reports whether the chooser writes.
    /// The chooser writes only while a shown slot is selected. It is true when `shown` contains `selected`.
    /// It does not change `self`. It returns that flag.
    fn chooser_live(&self) -> bool {
        self.shown.iter().any(|slot| *slot == self.selected)
    }

    /// The `is_open` method reports whether the chooser is open.
    /// It reads `open`.
    /// It does not change `self`. It returns that flag.
    pub fn is_open(&self) -> bool {
        self.open
    }

    /// The `recolor` method stores a color on one slot. Each intent that wears the old color takes the new color.
    /// `normalize` of `hex` that fails returns without a write. An empty table returns without a write. `index` wraps into the table. The slot stores the new color. A new color that matches the old color, ignoring ASCII case, returns without walking `model` and without writing the file. Otherwise each intent whose stored color wears the old color takes the new color, and `store_overrides` writes the file.
    /// It does not change `shown`. It returns nothing.
    pub fn recolor(&mut self, model: &mut GraphModel, index: i32, hex: &str) {
        let Some(next) = normalize(hex) else {
            return;
        };
        if self.inks.is_empty() {
            return;
        }
        let at = index.rem_euclid(self.inks.len() as i32) as usize;
        let old = self.inks[at].clone();
        self.inks[at] = next.clone();
        if old.eq_ignore_ascii_case(&next) {
            return;
        }
        for name in model.intent_ids() {
            if let Some(stored) = model.color(&name) {
                if wears(stored, &old) {
                    model.set_color(&name, Some(next.clone()));
                }
            }
        }
        self.store_overrides();
    }

    /// The `wear_defaults` method puts every slot back on the generated color. The model is left unread.
    /// Each index is set to `palette_hex` of that index and the current table length. The length does not change.
    /// It does not write the file. It returns nothing.
    fn wear_defaults(&mut self) {
        let size = self.inks.len() as i32;
        for index in 0..size {
            self.inks[index as usize] = crate::graph::picture::palette_hex(index, size);
        }
    }

    /// The `lay` method stores one slot color. The model is left unread.
    /// `normalize` of `hex` that fails returns without a write. A color that is not six digits is left unused. An `index` below 0 or at or past the table length is left unused. Any other index stores the normalized color.
    /// It does not write the file and it does not walk a model. It returns nothing.
    pub(crate) fn lay(&mut self, index: i32, hex: &str) {
        let Some(next) = normalize(hex) else {
            return;
        };
        if index < 0 || index as usize >= self.inks.len() {
            return;
        }
        self.inks[index as usize] = next;
    }

    /// The `overrides` method returns the slots whose color differs from the generated color.
    /// Each index is compared with `palette_hex` of that index and the table length, ignoring ASCII case. A differing slot is returned as the index and its color.
    /// It does not change `self`. It returns those pairs.
    fn overrides(&self) -> Vec<(i32, String)> {
        let size = self.inks.len() as i32;
        let mut rows = Vec::new();
        for index in 0..size {
            let ink = &self.inks[index as usize];
            let generated = crate::graph::picture::palette_hex(index, size);
            if !ink.eq_ignore_ascii_case(&generated) {
                rows.push((index, ink.clone()));
            }
        }
        rows
    }

    /// The `bind_user` method seats the showing login on that user's palette overrides.
    /// It calls `seat_user` with `user` and `palette_home`. An empty login leaves the slots. A missing file leaves the generated colors.
    /// It does not take a model. It returns nothing.
    pub(crate) fn bind_user(&mut self, user: &str) {
        self.seat_user(user, palette_home());
    }

    /// The `bind_user_at` method seats the overrides from one `.casserole` directory. Tests pass a temporary directory.
    /// It calls `seat_user` with `user` and `home` owned as the directory.
    /// It does not choose the process home. It returns nothing.
    pub(crate) fn bind_user_at(&mut self, home: &std::path::Path, user: &str) {
        self.seat_user(user, Some(home.to_path_buf()));
    }

    /// The `seat_user` method stores the login and loads that user's file.
    /// An empty `user` clears `owner`, clears `home`, clears `blocked`, and returns. The slots stay as they are. Any other `user` stores `sanitize_user` of that name, stores `home`, and calls `wear_saved`.
    /// It does not walk a model. It returns nothing.
    fn seat_user(&mut self, user: &str, home: Option<std::path::PathBuf>) {
        if user.is_empty() {
            self.owner.clear();
            self.home = None;
            self.blocked = false;
            return;
        }
        self.owner = crate::vault::sanitize_user(user);
        self.home = home;
        self.wear_saved();
    }

    /// The `wear_saved` method loads the owner's file onto the generated colors.
    /// It calls `wear_defaults` and clears `blocked`. A missing `home` returns with those defaults. A missing file leaves the defaults. A blocked file sets `blocked` and leaves the defaults. A ready file calls `lay` for each stored slot.
    /// It does not walk a model. It returns nothing.
    fn wear_saved(&mut self) {
        self.wear_defaults();
        self.blocked = false;
        let Some(home) = self.home.clone() else {
            return;
        };
        match read_palette_file(&palette_path(&home, &self.owner)) {
            PaletteFile::Missing => {}
            PaletteFile::Blocked => {
                self.blocked = true;
            }
            PaletteFile::Ready(rows) => {
                for (index, hex) in rows {
                    self.lay(index, &hex);
                }
            }
        }
    }

    /// The `store_overrides` method writes the slots that differ from the generated colors.
    /// A blocked table returns without writing. An empty `owner` returns without writing. A missing `home` returns without writing. Otherwise it writes `overrides` to the owner's palette path and ignores the write result.
    /// It does not change the slot colors. It returns nothing.
    fn store_overrides(&self) {
        if self.blocked || self.owner.is_empty() {
            return;
        }
        let Some(home) = &self.home else {
            return;
        };
        let _ = write_palette_file(&palette_path(home, &self.owner), &self.overrides());
    }

    /// The `names_for` method returns the intents whose stored color matches one slot.
    /// It reads `ink` of `index`. Each intent id from `model` is kept when its stored color wears that ink. An intent with no stored color is left out.
    /// It does not change `self` or `model`. It returns those names.
    pub fn names_for(&self, model: &GraphModel, index: i32) -> Vec<String> {
        let ink = self.ink(index);
        model
            .intent_ids()
            .into_iter()
            .filter(|name| {
                model
                    .color(name)
                    .map(|stored| wears(stored, &ink))
                    .unwrap_or(false)
            })
            .collect()
    }

    /// The `ui` method paints the chooser. A closed palette paints nothing. A clicked color bar returns that slot.
    /// A test build clears the sample point and the bar point. The window is named Palette, movable, resizable, and not collapsible. Its pivot is the right top. The default place is 16 pixels in from the right and 24 pixels down from the top of the content rect, at 720 by 560, with a minimum width of 640. `seat` true places the window there for this paint and then clears `seat`. `paint` runs inside the window. A test build stores the window rectangle. `open` stays true only when the window stays open and Close was not pressed.
    /// It returns the slot `paint` clicked, or nothing.
    pub fn ui(&mut self, ctx: &egui::Context, model: &mut GraphModel) -> Option<i32> {
        #[cfg(test)]
        {
            self.sample_at = None;
            self.bar_at = None;
        }
        let mut open = self.open;
        let mut shut = false;
        let mut clicked = None;
        // The palette sits on the right. The center of the canvas stays in sight.
        // The seat is one paint. A drag on the title keeps the new place.
        let bounds = ctx.content_rect();
        let seat_at = egui::pos2(bounds.right() - 16.0, bounds.top() + 24.0);
        let mut window = egui::Window::new("Palette")
            .open(&mut open)
            .collapsible(false)
            .resizable(true)
            .movable(true)
            .pivot(egui::Align2::RIGHT_TOP)
            .default_pos(seat_at)
            .default_size(egui::vec2(720.0, 560.0))
            .min_width(640.0);
        if self.seat {
            window = window.current_pos(seat_at);
            self.seat = false;
        }
        let shown = window.show(ctx, |ui| {
            clicked = self.paint(ui, model, &mut shut);
        });
        #[cfg(test)]
        {
            self.frame = shown.as_ref().map(|inner| inner.response.rect);
        }
        let _ = shown;
        self.open = open && !shut;
        clicked
    }

    /// The `paint` method paints the slot bars and the color controls.
    /// The minimum width is 640. The left column is 200 wide and scrolls the `shown` slots, each a 190 by 28 bar labeled with the index and the hex. The selected bar is stroked. A click selects that slot, clears `hex_for`, and becomes the returned slot. A test build records the first bar's center. The right column is 400 wide. It paints a 160 by 36 preview of `selected`, then `sliders`, `hex_field`, and `swatches`. Close sets `shut`.
    /// It returns the clicked slot, or nothing when no bar was clicked.
    fn paint(&mut self, ui: &mut egui::Ui, model: &mut GraphModel, shut: &mut bool) -> Option<i32> {
        ui.set_min_width(640.0);
        let mut clicked = None;
        ui.horizontal_top(|ui| {
            ui.spacing_mut().item_spacing.x = 12.0;
            ui.vertical(|ui| {
                ui.set_width(200.0);
                clicked = egui::ScrollArea::vertical()
                    .id_salt("graph-palette-bars")
                    .max_height(440.0)
                    .show(ui, |ui| {
                        let shown = self.shown.clone();
                        let selected = self.selected;
                        let mut pick = None;
                        #[cfg(test)]
                        let mut first_bar = true;
                        for index in shown {
                            let hex = self.ink(index);
                            let color = color_of(&hex);
                            let (rect, response) = ui.allocate_exact_size(
                                egui::vec2(190.0, 28.0),
                                egui::Sense::click(),
                            );
                            ui.painter().rect_filled(rect, 2.0, color);
                            if index == selected {
                                ui.painter().rect_stroke(
                                    rect,
                                    2.0,
                                    egui::Stroke::new(2.0, egui::Color32::from_rgb(0xFF, 0x66, 0x00)),
                                    egui::StrokeKind::Inside,
                                );
                            }
                            ui.painter().text(
                                rect.left_center() + egui::vec2(8.0, 0.0),
                                egui::Align2::LEFT_CENTER,
                                format!("{index}  {hex}"),
                                egui::FontId::monospace(12.0),
                                letter_on(color),
                            );
                            if response.clicked() {
                                pick = Some(index);
                            }
                            #[cfg(test)]
                            if first_bar {
                                self.bar_at = Some(rect.center());
                                first_bar = false;
                            }
                        }
                        if let Some(index) = pick {
                            self.selected = index;
                            self.hex_for = -1;
                        }
                        pick
                    })
                    .inner;
            });
            ui.vertical(|ui| {
                ui.set_width(400.0);
                let current = self.ink(self.selected);
                let (preview, _) =
                    ui.allocate_exact_size(egui::vec2(160.0, 36.0), egui::Sense::hover());
                ui.painter().rect_filled(preview, 2.0, color_of(&current));
                self.sliders(ui, model);
                self.hex_field(ui, model);
                self.swatches(ui, model);
                if ui.button("Close").clicked() {
                    *shut = true;
                }
            });
        });
        clicked
    }

    /// The `sliders` method paints the red, green, blue, hue, saturation, and brightness sliders.
    /// The red, green, and blue sliders run from 0 through 255 and start from `ink` of `selected`. A change calls `write_rgb` with those three channels. The hue slider runs from 0 through 359. Saturation and brightness run from 0 through 100. They start from `hsb_of` of the ink after any red, green, or blue write. A change to hue, saturation, or brightness calls `write_rgb` only when the red, green, and blue sliders did not change in this call.
    /// It returns nothing.
    fn sliders(&mut self, ui: &mut egui::Ui, model: &mut GraphModel) {
        let (red0, green0, blue0) = rgb_of(&self.ink(self.selected));
        let mut red = i32::from(red0);
        let mut green = i32::from(green0);
        let mut blue = i32::from(blue0);
        let moved = ui
            .add(egui::Slider::new(&mut red, 0..=255).text("Red"))
            .changed()
            || ui
                .add(egui::Slider::new(&mut green, 0..=255).text("Green"))
                .changed()
            || ui
                .add(egui::Slider::new(&mut blue, 0..=255).text("Blue"))
                .changed();
        if moved {
            self.write_rgb(model, red, green, blue);
        }
        let (hue0, sat0, bri0) = hsb_of(&self.ink(self.selected));
        let mut hue = hue0.round() as i32;
        let mut sat = sat0.round() as i32;
        let mut bri = bri0.round() as i32;
        let turned = ui
            .add(egui::Slider::new(&mut hue, 0..=359).text("Hue"))
            .changed()
            || ui
                .add(egui::Slider::new(&mut sat, 0..=100).text("Saturation"))
                .changed()
            || ui
                .add(egui::Slider::new(&mut bri, 0..=100).text("Brightness"))
                .changed();
        if turned && !moved {
            let [r, g, b] = hsb_to_rgb(hue as f32, sat as f32, bri as f32);
            self.write_rgb(model, i32::from(r), i32::from(g), i32::from(b));
        }
    }

    /// The `write_rgb` method stores `red`, `green`, and `blue` on the selected slot.
    /// `chooser_live` false returns without a write. Otherwise each channel is clamped to 0 through 255 and formatted as `#RRGGBB`. `recolor` stores that color on `selected` in `model`. `hex_buf` becomes `ink` of `selected`, and `hex_for` becomes `selected`.
    /// It returns nothing.
    fn write_rgb(&mut self, model: &mut GraphModel, red: i32, green: i32, blue: i32) {
        if !self.chooser_live() {
            return;
        }
        let hex = format!(
            "#{:02X}{:02X}{:02X}",
            red.clamp(0, 255),
            green.clamp(0, 255),
            blue.clamp(0, 255)
        );
        self.recolor(model, self.selected, &hex);
        self.hex_buf = self.ink(self.selected);
        self.hex_for = self.selected;
    }

    /// The `hex_field` method paints the hex box for the selected slot.
    /// When `hex_for` is not `selected`, the buffer is replaced with `ink` of `selected` and `hex_for` becomes `selected`. The label is `Hex`. A change while `chooser_live` is true and `normalize` accepts the buffer calls `recolor` and stores the normalized text back in the buffer. A buffer that does not normalize leaves the slot.
    /// It returns nothing.
    fn hex_field(&mut self, ui: &mut egui::Ui, model: &mut GraphModel) {
        if self.hex_for != self.selected {
            self.hex_for = self.selected;
            self.hex_buf = self.ink(self.selected);
        }
        ui.label("Hex");
        let edit = ui.text_edit_singleline(&mut self.hex_buf);
        if edit.changed() && self.chooser_live() {
            if let Some(hex) = normalize(&self.hex_buf) {
                self.recolor(model, self.selected, &hex);
                self.hex_buf = hex;
            }
        }
    }

    /// The `swatches` method paints the eight sample colors and applies a clicked sample.
    /// The label is `Swatches`. Each sample in `SAMPLES` is a 28 by 28 click target. A test build records the center of `#112233`. A click while `chooser_live` is true calls `recolor` with that sample, then stores `ink` of `selected` in the hex buffer and sets `hex_for` to `selected`. A click while the chooser is not live does not recolor.
    /// It returns nothing.
    fn swatches(&mut self, ui: &mut egui::Ui, model: &mut GraphModel) {
        ui.label("Swatches");
        let mut chosen = None;
        ui.horizontal_wrapped(|ui| {
            ui.spacing_mut().item_spacing = egui::vec2(4.0, 4.0);
            for sample in SAMPLES {
                let (rect, response) =
                    ui.allocate_exact_size(egui::vec2(28.0, 28.0), egui::Sense::click());
                ui.painter().rect_filled(rect, 2.0, color_of(sample));
                #[cfg(test)]
                if sample == "#112233" {
                    self.sample_at = Some(rect.center());
                }
                if response.clicked() {
                    chosen = Some(sample);
                }
            }
        });
        if let Some(sample) = chosen {
            if self.chooser_live() {
                self.recolor(model, self.selected, sample);
                self.hex_buf = self.ink(self.selected);
                self.hex_for = self.selected;
            }
        }
    }
}

/// The `wears` function reports whether `stored` is the same color as `slot`.
/// Equal text, ignoring ASCII case, returns true. Otherwise both strings are normalized, and equal normalized colors return true. A string that does not normalize makes that path false.
/// It does not change the inputs. It returns that flag.
fn wears(stored: &str, slot: &str) -> bool {
    if stored.eq_ignore_ascii_case(slot) {
        return true;
    }
    matches!((normalize(stored), normalize(slot)), (Some(left), Some(right)) if left == right)
}

/// The `palette_home` function returns the `.casserole` directory for this process.
/// It reads `USERPROFILE`. When that is missing it reads `HOME`. The directory is that path plus `.casserole`. Both missing returns nothing.
/// It does not create the directory. It returns that path or nothing.
fn palette_home() -> Option<std::path::PathBuf> {
    std::env::var_os("USERPROFILE")
        .or_else(|| std::env::var_os("HOME"))
        .map(|dir| std::path::PathBuf::from(dir).join(".casserole"))
}

/// The `palette_path` function returns the palette file for `user` under `home`.
/// The file name is `aetheris-palette-` plus `user` plus `.yaml`.
/// It does not read the file. It returns that path.
fn palette_path(home: &std::path::Path, user: &str) -> std::path::PathBuf {
    home.join(format!("aetheris-palette-{user}.yaml"))
}

enum PaletteFile {
    Missing,
    Blocked,
    Ready(Vec<(i32, String)>),
}

/// The `read_palette_file` function reads one palette file.
/// A path that is not a file returns missing. A file that cannot be read returns blocked. Empty lines and lines that start with `#` are skipped. The first kept line must be `version:` with the rest equal to `1`. Any other version, a second version line, or a slot line before the version returns blocked. `slots:` is skipped. A line `parse_slot` accepts is kept. A line it rejects is skipped. A file that saw version 1 returns ready with those slots. A file that never saw a version returns blocked.
/// It does not write `path`. It returns that file state.
fn read_palette_file(path: &std::path::Path) -> PaletteFile {
    if !path.is_file() {
        return PaletteFile::Missing;
    }
    let Ok(text) = std::fs::read_to_string(path) else {
        return PaletteFile::Blocked;
    };
    let mut saw = false;
    let mut rows = Vec::new();
    for raw in text.lines() {
        let line = raw.trim();
        if line.is_empty() || line.starts_with('#') {
            continue;
        }
        if let Some(rest) = line.strip_prefix("version:") {
            if saw || rest.trim() != "1" {
                return PaletteFile::Blocked;
            }
            saw = true;
            continue;
        }
        if !saw {
            return PaletteFile::Blocked;
        }
        if line == "slots:" {
            continue;
        }
        if let Some(pair) = parse_slot(line) {
            rows.push(pair);
        }
    }
    if saw {
        PaletteFile::Ready(rows)
    } else {
        PaletteFile::Blocked
    }
}

/// The `parse_slot` function reads one slot line.
/// It splits `line` on the first colon. The left side must be an integer from 0 through 99. The right side is trimmed, and one pair of surrounding quotes is removed. `normalize` must accept the rest.
/// It does not change `line`. It returns the index and the color, or nothing.
fn parse_slot(line: &str) -> Option<(i32, String)> {
    let (left, right) = line.split_once(':')?;
    let index: i32 = left.trim().parse().ok()?;
    if !(0..100).contains(&index) {
        return None;
    }
    let mut ink = right.trim();
    if ink.len() >= 2 && ink.starts_with('"') && ink.ends_with('"') {
        ink = &ink[1..ink.len() - 1];
    }
    Some((index, normalize(ink)?))
}

/// The `write_palette_file` function writes `slots` to `path`.
/// An empty `slots` deletes `path` when it is a file and returns whether the delete worked. An empty `slots` with no file returns true. Otherwise the parent directory is created. A failed create returns false. The body is `version: 1`, then `slots:`, then one `index: "hex"` line for each pair.
/// It does not change `slots`. It returns whether the write worked.
fn write_palette_file(path: &std::path::Path, slots: &[(i32, String)]) -> bool {
    if slots.is_empty() {
        if path.is_file() {
            return std::fs::remove_file(path).is_ok();
        }
        return true;
    }
    if let Some(parent) = path.parent() {
        if std::fs::create_dir_all(parent).is_err() {
            return false;
        }
    }
    let mut body = String::from("version: 1\nslots:\n");
    for (index, hex) in slots {
        body.push_str(&format!("  {index}: \"{hex}\"\n"));
    }
    std::fs::write(path, body).is_ok()
}

/// The `normalize` function returns `hex` as `#` plus six upper-case hex digits.
/// `hex` is trimmed and leading `#` marks are removed. Six ASCII hex digits become `#` plus those digits in upper case. Any other text returns nothing.
/// It does not change `hex`. It returns that color or nothing.
pub fn normalize(hex: &str) -> Option<String> {
    let text = hex.trim().trim_start_matches('#');
    if text.len() != 6 || !text.chars().all(|c| c.is_ascii_hexdigit()) {
        return None;
    }
    Some(format!("#{}", text.to_ascii_uppercase()))
}

/// The `color_of` function returns the paint color of `hex`.
/// It reads red, green, and blue from `rgb_of` and builds that color.
/// It does not change `hex`. It returns that color.
fn color_of(hex: &str) -> egui::Color32 {
    let (red, green, blue) = rgb_of(hex);
    egui::Color32::from_rgb(red, green, blue)
}

/// The `rgb_of` function returns the red, green, and blue bytes of `hex`.
/// `normalize` of `hex` that fails returns `0x6B`, `0x93`, `0xFF`. Otherwise the pairs after `#` are read as hex bytes.
/// It does not change `hex`. It returns those three bytes.
fn rgb_of(hex: &str) -> (u8, u8, u8) {
    let Some(text) = normalize(hex) else {
        return (0x6B, 0x93, 0xFF);
    };
    let bytes = text.as_bytes();
    let channel = |at: usize| u8::from_str_radix(std::str::from_utf8(&bytes[at..at + 2]).unwrap_or("00"), 16).unwrap_or(0);
    (channel(1), channel(3), channel(5))
}

/// The `letter_on` function returns the letter color that sits on `color`.
/// The luma is red times 299, plus green times 587, plus blue times 114. A luma above 150000 returns black. Any other luma returns white.
/// It does not change `color`. It returns that letter color.
fn letter_on(color: egui::Color32) -> egui::Color32 {
    let luma = u32::from(color.r()) * 299 + u32::from(color.g()) * 587 + u32::from(color.b()) * 114;
    if luma > 150_000 {
        egui::Color32::BLACK
    } else {
        egui::Color32::WHITE
    }
}

/// The `hsb_of` function returns hue, saturation, and brightness for `hex`.
/// It reads `rgb_of` and scales each channel by 255. A zero spread has hue 0. Otherwise the hue is the 60-degree sector of the strongest channel, wrapped into 0 through 360. Saturation is 0 when the strongest channel is 0. Otherwise saturation is the spread divided by the strongest channel, then multiplied by 100. Brightness is the strongest channel times 100.
/// It does not change `hex`. It returns those three numbers.
fn hsb_of(hex: &str) -> (f32, f32, f32) {
    let (red, green, blue) = rgb_of(hex);
    let r = f32::from(red) / 255.0;
    let g = f32::from(green) / 255.0;
    let b = f32::from(blue) / 255.0;
    let max = r.max(g).max(b);
    let min = r.min(g).min(b);
    let delta = max - min;
    let hue = if delta == 0.0 {
        0.0
    } else if max == r {
        60.0 * (((g - b) / delta).rem_euclid(6.0))
    } else if max == g {
        60.0 * (((b - r) / delta) + 2.0)
    } else {
        60.0 * (((r - g) / delta) + 4.0)
    };
    let sat = if max == 0.0 { 0.0 } else { delta / max * 100.0 };
    (hue.rem_euclid(360.0), sat, max * 100.0)
}

/// The `hsb_to_rgb` function returns red, green, and blue for `hue`, `sat`, and `bri`.
/// Saturation and brightness are divided by 100 and clamped to 0 through 1. Hue is wrapped into 0 through 360. The sector picks the chroma pair, the match is added, and each channel is rounded to a byte.
/// It does not change the inputs. It returns those three bytes.
fn hsb_to_rgb(hue: f32, sat: f32, bri: f32) -> [u8; 3] {
    let s = (sat / 100.0).clamp(0.0, 1.0);
    let v = (bri / 100.0).clamp(0.0, 1.0);
    let h = hue.rem_euclid(360.0);
    let c = v * s;
    let hp = h / 60.0;
    let x = c * (1.0 - (hp % 2.0 - 1.0).abs());
    let m = v - c;
    let (r1, g1, b1) = match hp as i32 {
        0 => (c, x, 0.0),
        1 => (x, c, 0.0),
        2 => (0.0, c, x),
        3 => (0.0, x, c),
        4 => (x, 0.0, c),
        _ => (c, 0.0, x),
    };
    [
        ((r1 + m) * 255.0).round() as u8,
        ((g1 + m) * 255.0).round() as u8,
        ((b1 + m) * 255.0).round() as u8,
    ]
}

#[cfg(test)]
mod tests {
    use super::GraphPalette;
    use crate::graph::model::GraphModel;
    use crate::graph::picture::{palette_hex, seal_palette_with};

    /// The `a_palette_bar_recolors_the_nodes` test recolors one slot and leaves the other node.
    /// House wears `#6B93FF` and bird wears `#ABCDEF`. A palette of 100 slots has that many inks, slot 0 is `#6B93FF`, and slot 6 is the generated color. `recolor` of slot 0 to `112233` stores `#112233` on the slot and on house, and leaves bird. `normalize` of `zz` returns nothing. `seal_palette_with` of index -1, span 100, and those inks colors a fresh `lane` node `#112233` and returns 0.
    /// It does not read a palette file. It returns nothing.
    #[test]
    fn a_palette_bar_recolors_the_nodes() {
        let mut model = GraphModel::new("");
        model.add_intent("house");
        model.add_intent("bird");
        model.set_color("house", Some("#6B93FF".to_string()));
        model.set_color("bird", Some("#ABCDEF".to_string()));
        let mut palette = GraphPalette::new(100);
        assert_eq!(palette.inks().len(), 100);
        assert_eq!(palette.ink(0), "#6B93FF");
        assert_eq!(palette.ink(6), palette_hex(6, 100));
        palette.recolor(&mut model, 0, "112233");
        assert_eq!(palette.ink(0), "#112233");
        assert_eq!(model.color("house"), Some("#112233"));
        assert_eq!(model.color("bird"), Some("#ABCDEF"));
        assert!(super::normalize("zz").is_none());
        let mut fresh = GraphModel::new("");
        fresh.add_intent("lane");
        let last = seal_palette_with(&mut fresh, -1, 100, palette.inks());
        assert_eq!(fresh.color("lane"), Some("#112233"));
        assert_eq!(last, 0);
    }

    /// The `a_palette_override_stays_with_the_user` test keeps a changed slot with that user. A generated slot is not stored. Loading sets the slot and leaves the model color alone.
    /// It binds `ada` in a temporary directory, recolors slot 0 to `112233`, and checks the file text. A second palette bound to `ada` reads slot 0 as `#112233` and slot 6 as the generated color, while the model color of house stays `#6B93FF`. Restoring slot 0 to the generated color deletes the file, and a new palette reads the generated color. Bob's recolor of slot 6 writes bob's file and leaves ada's slot 6 generated. Ada's file stays absent.
    /// It does not bind the process home. It returns nothing.
    #[test]
    fn a_palette_override_stays_with_the_user() {
        let home = TempHome::new("aetheris-palette-ada");
        let mut model = GraphModel::new("");
        model.add_intent("house");
        model.set_color("house", Some("#6B93FF".to_string()));
        let mut palette = GraphPalette::new(100);
        palette.bind_user_at(&home.0, "ada");
        palette.recolor(&mut model, 0, "112233");
        assert_eq!(palette.ink(0), "#112233");
        assert_eq!(model.color("house").as_deref(), Some("#112233"));
        let ada = home.0.join("aetheris-palette-ada.yaml");
        let text = std::fs::read_to_string(&ada).unwrap();
        assert_eq!(text, "version: 1\nslots:\n  0: \"#112233\"\n");

        let mut reader_model = GraphModel::new("");
        reader_model.add_intent("house");
        reader_model.set_color("house", Some("#6B93FF".to_string()));
        let mut reader = GraphPalette::new(100);
        reader.bind_user_at(&home.0, "ada");
        assert_eq!(reader.ink(0), "#112233");
        assert_eq!(reader.ink(6), palette_hex(6, 100));
        assert_eq!(reader_model.color("house").as_deref(), Some("#6B93FF"));

        let mut clearing = GraphModel::new("");
        reader.recolor(&mut clearing, 0, &palette_hex(0, 100));
        assert!(!ada.is_file());
        let mut restored = GraphPalette::new(100);
        restored.bind_user_at(&home.0, "ada");
        assert_eq!(restored.ink(0), palette_hex(0, 100));

        let mut bob = GraphPalette::new(100);
        bob.bind_user_at(&home.0, "bob");
        bob.recolor(&mut GraphModel::new(""), 6, "AABBCC");
        let mut ada_again = GraphPalette::new(100);
        ada_again.bind_user_at(&home.0, "ada");
        assert_eq!(ada_again.ink(6), palette_hex(6, 100));
        assert_eq!(bob.ink(6), "#AABBCC");
        assert!(home.0.join("aetheris-palette-bob.yaml").is_file());
        assert!(!ada.is_file());
    }

    /// The `the_open_list_keeps_the_worn_slots` test keeps the open list at the slots worn when it opened. A later color does not add a bar. No worn slot leaves the chooser idle. The recolor method still writes a slot.
    /// House wears slot 0 and lamp wears `#ABCDEF`, which is not slot 1 yet. `open` shows slot 0 and selects it. Changing lamp to slot 1 leaves `shown` at slot 0 until `open` is called again, which then shows 0 and 1. A foreign model whose color matches no slot opens with an empty list. `recolor` of slot 0 still stores `#112233` on that idle palette. A new palette opened on the same foreign model stays empty, `chooser_live` is false, slot 0 is unchanged, and lamp stays `#ABCDEF`.
    /// It does not write a file. It returns nothing.
    #[test]
    fn the_open_list_keeps_the_worn_slots() {
        let mut model = GraphModel::new("");
        model.add_intent("house");
        model.add_intent("lamp");
        model.set_color("house", Some("#6B93FF".to_string()));
        model.set_color("lamp", Some("#ABCDEF".to_string()));
        let mut palette = GraphPalette::new(100);
        palette.open(&model);
        assert_eq!(palette.shown, vec![0]);
        assert_eq!(palette.selected, 0);
        let slot_one = palette.ink(1);
        model.set_color("lamp", Some(slot_one.clone()));
        assert_eq!(palette.shown, vec![0]);
        palette.open(&model);
        assert_eq!(palette.shown, vec![0, 1]);

        let mut foreign = GraphModel::new("");
        foreign.add_intent("lamp");
        foreign.set_color("lamp", Some("#ABCDEF".to_string()));
        let mut quiet = GraphPalette::new(100);
        let before = quiet.ink(0);
        quiet.open(&foreign);
        assert!(quiet.shown.is_empty());
        quiet.recolor(&mut foreign, 0, "#112233");
        assert_eq!(quiet.ink(0), "#112233");
        let mut held = GraphPalette::new(100);
        held.open(&foreign);
        assert!(held.shown.is_empty());
        assert!(!held.chooser_live());
        assert_eq!(held.ink(0), before);
        assert_eq!(foreign.color("lamp").as_deref(), Some("#ABCDEF"));
    }

    /// The `a_blocked_palette_file_stays_unread` test leaves a file whose version is not 1 unread and unwritten.
    /// The file starts at version 2 with slot 0 set to `#112233`. Binding `ada` leaves slot 0 on the generated color and leaves house at `#6B93FF`. `recolor` of slot 1 to `AABBCC` changes the table and leaves the file starting with `version: 2`.
    /// It does not delete the file. It returns nothing.
    #[test]
    fn a_blocked_palette_file_stays_unread() {
        let home = TempHome::new("aetheris-palette-block");
        let ada = home.0.join("aetheris-palette-ada.yaml");
        std::fs::write(&ada, "version: 2\nslots:\n  0: \"#112233\"\n").unwrap();
        let mut model = GraphModel::new("");
        model.add_intent("house");
        model.set_color("house", Some("#6B93FF".to_string()));
        let mut palette = GraphPalette::new(100);
        palette.bind_user_at(&home.0, "ada");
        assert_eq!(palette.ink(0), palette_hex(0, 100));
        assert_eq!(model.color("house").as_deref(), Some("#6B93FF"));
        palette.recolor(&mut model, 1, "AABBCC");
        assert_eq!(palette.ink(1), "#AABBCC");
        let text = std::fs::read_to_string(&ada).unwrap();
        assert!(text.starts_with("version: 2\n"));
    }

    /// The `a_title_drag_moves_the_palette` test drags the title and checks that the next paint keeps that place.
    /// It opens a palette on house and paints twice on an 1100 by 700 screen with no events. It moves the pointer to the title, presses the primary button, moves the pointer left 80 and down 36, and paints once more. The window's left edge is more than 40 pixels left of the start, and its top is more than 16 pixels below the start.
    /// It does not recolor a slot. It returns nothing.
    #[test]
    fn a_title_drag_moves_the_palette() {
        let ctx = egui::Context::default();
        let mut model = GraphModel::new("");
        model.add_intent("house");
        model.set_color("house", Some("#6B93FF".to_string()));
        let mut palette = GraphPalette::new(100);
        palette.open(&model);
        let screen = egui::vec2(1100.0, 700.0);
        let mut show = |palette: &mut GraphPalette, events: Vec<egui::Event>| {
            let mut output = ctx.run_ui(
                egui::RawInput {
                    screen_rect: Some(egui::Rect::from_min_size(egui::Pos2::ZERO, screen)),
                    events,
                    ..Default::default()
                },
                |ctx| {
                    let _ = palette.ui(ctx, &mut model);
                },
            );
            output.textures_delta.clear();
        };
        show(&mut palette, Vec::new());
        show(&mut palette, Vec::new());
        let before = palette.frame.expect("palette window");
        let title = egui::pos2(before.center().x, before.top() + 10.0);
        let to = title + egui::vec2(-80.0, 36.0);
        show(&mut palette, vec![egui::Event::PointerMoved(title)]);
        show(
            &mut palette,
            vec![egui::Event::PointerButton {
                pos: title,
                button: egui::PointerButton::Primary,
                pressed: true,
                modifiers: egui::Modifiers::default(),
            }],
        );
        show(&mut palette, vec![egui::Event::PointerMoved(to)]);
        show(&mut palette, Vec::new());
        let after = palette.frame.expect("palette window");
        assert!(
            after.left() < before.left() - 40.0,
            "title drag left the window at {after:?} from {before:?}"
        );
        assert!(
            after.top() > before.top() + 16.0,
            "title drag left the window at {after:?} from {before:?}"
        );
    }

    struct TempHome(std::path::PathBuf);

    impl TempHome {
        /// The `new` method returns a temporary directory named `name`.
        /// It joins `name` onto the process temp directory, deletes that directory if it is already there, and creates it again.
        /// It returns that directory. A failed create stops the test.
        fn new(name: &str) -> Self {
            let dir = std::env::temp_dir().join(name);
            let _ = std::fs::remove_dir_all(&dir);
            std::fs::create_dir_all(&dir).unwrap();
            Self(dir)
        }
    }

    impl Drop for TempHome {
        /// The `drop` method deletes the temporary directory.
        /// It removes the directory stored on `self` and ignores a failed remove.
        /// It returns nothing.
        fn drop(&mut self) {
            let _ = std::fs::remove_dir_all(&self.0);
        }
    }
}
/*****************************************************************************************
 * End of Class: palette.rs 122026
 ****************************************************************************************/

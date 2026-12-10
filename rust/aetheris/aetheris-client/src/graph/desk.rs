//! The desk. Bar on the north, share row in the center.

use crate::graph::divider::GraphDivider;
use crate::graph::inspector::GraphInspector;
use crate::graph::layout::{self, Seat};
use crate::graph::model::GraphModel;
use crate::graph::picture::{hover_line, scale_of, GraphPicture, ZOOM_BASIS};
use crate::graph::strip::GraphStrip;

/// Preferred width of the user pull-down. Java seats 160.
pub const USER_PREF: f32 = 160.0;
/// The pull-down does not grow past this width. Java seats 180.
pub const USER_MAX: f32 = 180.0;

/// The closed combo width. The column may be narrower. The ceiling is [`USER_MAX`].
pub fn user_combo_span(column: f32) -> f32 {
    column.max(0.0).min(USER_PREF).min(USER_MAX)
}

/// Hover text for the graph user pull-down.
/// An empty name says that no user is selected.
pub fn graph_user_tip(name: &str) -> String {
    if name.is_empty() {
        "No user is selected. Choosing a name switches the graph to that connected user.".to_string()
    } else {
        format!("Selected user: {name}. Choosing a name switches the graph to that connected user.")
    }
}

fn distinct_users(names: &[String]) -> Vec<String> {
    let mut out = Vec::new();
    for name in names {
        if name.is_empty() || out.iter().any(|have| have == name) {
            continue;
        }
        out.push(name.clone());
    }
    out
}

fn seats_cover(seats: &[Seat], ids: &[String]) -> bool {
    seats.len() == ids.len() && ids.iter().all(|id| seats.iter().any(|seat| seat.id == *id))
}

fn overlay_seats(mut fresh: Vec<Seat>, stored: &[Seat]) -> Vec<Seat> {
    for seat in &mut fresh {
        if let Some(old) = stored.iter().find(|row| row.id == seat.id) {
            seat.x = old.x;
            seat.y = old.y;
        }
    }
    fresh
}

fn painted_ids(model: &GraphModel) -> Vec<String> {
    let mut ids = model.intent_ids();
    for intent in model.intent_ids() {
        let Some(node) = model.intent(&intent) else {
            continue;
        };
        for word in &node.words {
            if !ids.iter().any(|id| id == &word.word) {
                ids.push(word.word.clone());
            }
        }
    }
    ids
}

pub struct GraphDesk {
    pub model: GraphModel,
    pub picture: GraphPicture,
    pub strip: GraphStrip,
    pub inspector: GraphInspector,
    pub divider: GraphDivider,
    pub seats: Vec<Seat>,
    pub share_high: f32,
    pub mark_rect: Option<egui::Rect>,
    pub bar_rect: Option<egui::Rect>,
    /// Connected names in the pull-down. Empty names are already dropped.
    pub user_names: Vec<String>,
    /// The name the combo shows. Empty means the index is clear.
    pub user_selected: String,
    /// The hover sentence. A fill writes it. A choice writes it.
    pub user_tip: String,
    /// The painted combo. None while BB2 or the parent bar is folded.
    pub user_rect: Option<egui::Rect>,
    /// True after the shell seats `focusConnectedUser`. A quiet desk records no pick.
    pub user_heard: bool,
    /// How many times a real choice called the pick. A fill does not increment this.
    pub user_picks: u32,
    /// The last name a real choice picked.
    pub user_chosen: String,
    user_pick: Option<String>,
    users_adjusting: bool,
    /// The canvas whose rows this desk has poured. It travels with the login.
    pub poured: String,
    /// A poured graph ignores the footer mood until the switch changes.
    mood_held: bool,
    pub picked: Vec<String>,
    pub note: String,
    /// WHOLE lists every intent. REICHENBACH lists the ids the host allowed.
    filter: String,
    allowed: Vec<String>,
    palette: Vec<(String, String)>,
    /// The last palette index handed to a non-mood intent. -1 means none yet.
    palette_at: i32,
    selected: Option<String>,
    words: Vec<String>,
    caution: String,
    save_ask: bool,
    /// A page-10 click on an intent waits, so a double-click can open the closer picture.
    pending_place: Option<(i32, i32, std::time::Instant)>,
    /// The next frame keeps seats an act just wrote.
    seat_hold: bool,
    /// Seats kept for each layout. The picture draws `seats` for the open layout.
    held_seats: Vec<(String, Vec<Seat>)>,
    /// A wide-picture drag has not been written yet.
    seat_dirty: bool,
    /// LOAD is laying the graph. The algorithm owns the seats until the walk ends.
    relay: bool,
    /// The walk ended. The next seat pass lays the whole graph once.
    fresh_once: bool,
    menu: Option<(String, egui::Pos2)>,
    view: egui::Vec2,
    layout_kind: layout::LayoutKind,
    home_scroll: bool,
    /// The next frame seats this offset so a drag that resized the virtual space stays in view.
    follow_scroll: Option<egui::Vec2>,
    picture_scroll_id: Option<egui::Id>,
    picture_offset: egui::Vec2,
    picture_rect: Option<egui::Rect>,
    model_ask: bool,
    load_ask: bool,
    stop_ask: bool,
    focus_id: Option<String>,
    held_layout: layout::LayoutKind,
    held_page: i32,
    focus_wave: i32,
    focus_layout: Option<String>,
}

impl Default for GraphDesk {
    fn default() -> Self {
        Self {
            model: GraphModel::new(""),
            picture: GraphPicture::default(),
            strip: GraphStrip::default(),
            inspector: GraphInspector::default(),
            divider: GraphDivider::default(),
            seats: Vec::new(),
            share_high: 0.0,
            mark_rect: None,
            bar_rect: None,
            user_names: Vec::new(),
            user_selected: String::new(),
            user_tip: graph_user_tip(""),
            user_rect: None,
            user_heard: false,
            user_picks: 0,
            user_chosen: String::new(),
            user_pick: None,
            users_adjusting: false,
            poured: String::new(),
            mood_held: false,
            picked: Vec::new(),
            note: String::new(),
            filter: "WHOLE".to_string(),
            allowed: Vec::new(),
            palette: Vec::new(),
            palette_at: -1,
            selected: None,
            words: Vec::new(),
            caution: String::new(),
            save_ask: false,
            pending_place: None,
            seat_hold: false,
            held_seats: Vec::new(),
            seat_dirty: false,
            relay: false,
            fresh_once: false,
            menu: None,
            view: egui::Vec2::ZERO,
            layout_kind: layout::LayoutKind::Force,
            home_scroll: false,
            follow_scroll: None,
            picture_scroll_id: None,
            picture_offset: egui::Vec2::ZERO,
            picture_rect: None,
            model_ask: false,
            load_ask: false,
            stop_ask: false,
            focus_id: None,
            held_layout: layout::LayoutKind::Force,
            held_page: 12,
            focus_wave: 0,
            focus_layout: None,
        }
    }
}

impl GraphDesk {
    /// A stored palette index. An index outside 0 through 99 is left as it stands.
    pub fn show_palette(&mut self, at: i32) {
        if (0..100).contains(&at) {
            self.palette_at = at;
        }
    }

    /// The last palette index. -1 means none yet.
    pub fn palette_at(&self) -> i32 {
        self.palette_at
    }

    /// A stored per-mille. The saver is not armed.
    pub fn recall_divider(&mut self, per_mille: u16) {
        self.divider.recall(per_mille);
    }

    pub fn layout_word(&self) -> &'static str {
        self.layout_kind.word()
    }

    /// The open layout, before any nodes are placed. An unknown word stays on the layout already open.
    pub fn adopt_kind(&mut self, word: &str) {
        let Some(kind) = layout::kind_of(word) else {
            return;
        };
        self.layout_kind = kind;
        let page = match kind {
            layout::LayoutKind::Layered => 11,
            layout::LayoutKind::Radial => 13,
            layout::LayoutKind::Force => 12,
        };
        self.strip.page = page;
        self.held_layout = kind;
        self.held_page = page;
    }

    /// Seats read from the vault. Each row is the layout word, the painted id, the x, and the y.
    /// The open layout's rows become the picture. The other layouts wait.
    pub fn absorb_seats(&mut self, rows: &[(String, String, i32, i32)]) {
        self.held_seats.clear();
        for (layout, name, x, y) in rows {
            let Some(kind) = layout::kind_of(layout) else {
                continue;
            };
            if name.is_empty() {
                continue;
            }
            let word = kind.word();
            let seat = Seat {
                id: name.clone(),
                x: *x,
                y: *y,
            };
            if let Some(slot) = self.held_seats.iter_mut().find(|(held, _)| held == word) {
                if let Some(found) = slot.1.iter_mut().find(|row| row.id == seat.id) {
                    found.x = seat.x;
                    found.y = seat.y;
                } else {
                    slot.1.push(seat);
                }
            } else {
                self.held_seats.push((word.to_string(), vec![seat]));
            }
        }
        let word = self.layout_kind.word();
        if let Some(rows) = self.copy_held(word) {
            self.seats = rows;
            self.seat_hold = true;
        }
    }

    pub fn seat_rows(&self) -> Vec<(String, i32, i32)> {
        self.seats.iter().map(|seat| (seat.id.clone(), seat.x, seat.y)).collect()
    }

    /// LOAD drops the stored seats. The algorithm owns the picture until [`Self::finish_load`].
    pub(crate) fn begin_load(&mut self) {
        self.relay = true;
        self.fresh_once = false;
        self.seat_dirty = false;
        self.seats.clear();
        self.held_seats.clear();
    }

    /// The load walk ended. The next seat pass lays the whole graph once and asks to store it.
    pub(crate) fn finish_load(&mut self) {
        if !self.relay {
            return;
        }
        self.relay = false;
        self.fresh_once = true;
    }

    /// The share the operator just set, once.
    pub fn take_divider_save(&mut self) -> Option<u16> {
        self.divider.take_save()
    }

    /// The control bar seats this size. The pending strip uses it. A size below 8 seats as 8.
    /// The user pull-down takes that same size.
    pub fn seat_type(&mut self, points: i32) {
        self.inspector.type_points = if points < 8 { 8 } else { points };
    }

    /// Fill the user pull-down.
    /// An empty name is skipped. A repeated name is kept once.
    /// An empty selection clears the index. The fill does not choose a user.
    pub fn show_users(&mut self, names: &[String], selected: &str) {
        self.users_adjusting = true;
        self.user_names = distinct_users(names);
        let listed = !selected.is_empty() && self.user_names.iter().any(|name| name == selected);
        if listed {
            self.user_selected = selected.to_string();
        } else {
            self.user_selected.clear();
        }
        self.user_tip = graph_user_tip(if selected.is_empty() { "" } else { selected });
        self.users_adjusting = false;
    }

    /// The combo listener. A fill does not call this.
    /// The same name does not pick again. A quiet desk changes the shown name and returns.
    pub fn choose_user(&mut self, name: &str) {
        if self.users_adjusting || name.is_empty() {
            return;
        }
        let same = self.user_selected == name;
        self.user_selected = name.to_string();
        self.user_tip = graph_user_tip(name);
        if same || !self.user_heard {
            return;
        }
        self.user_picks += 1;
        self.user_chosen = name.to_string();
        self.user_pick = Some(name.to_string());
    }

    /// The name chosen this frame, once. The shell focuses that connected user.
    pub fn take_user_pick(&mut self) -> Option<String> {
        self.user_pick.take()
    }

    /// MODEL was pressed, once. The dialog opens from this ask.
    pub fn take_model_ask(&mut self) -> bool {
        let asked = self.model_ask;
        self.model_ask = false;
        asked
    }

    /// LOAD was pressed, once. The walk starts from this ask.
    pub fn take_load_ask(&mut self) -> bool {
        let asked = self.load_ask;
        self.load_ask = false;
        asked
    }

    /// STOP was pressed, once. The walk stops from this ask.
    pub fn take_stop_ask(&mut self) -> bool {
        let asked = self.stop_ask;
        self.stop_ask = false;
        asked
    }

    /// A completed act wrote the graph, once. The window saves that snap.
    pub fn take_save_ask(&mut self) -> bool {
        let asked = self.save_ask;
        self.save_ask = false;
        asked
    }

    /// The inspector filter. WHOLE is the opening filter.
    pub fn filter(&self) -> &str {
        &self.filter
    }

    /// The host allow-list. REICHENBACH lists these ids and no others.
    pub fn allow(&mut self, ids: &[String]) {
        self.allowed.clear();
        for id in ids {
            if id.is_empty() || self.allowed.iter().any(|kept| kept == id) {
                continue;
            }
            self.allowed.push(id.clone());
        }
    }

    pub fn allowed(&self, id: &str) -> bool {
        self.allowed.iter().any(|kept| kept == id)
    }

    /// Stores one palette ink. Color reads the intent group. PALETTE does not call this.
    pub fn store(&mut self, group: &str, ink: &str) {
        if group.is_empty() || ink.is_empty() {
            return;
        }
        if let Some(row) = self.palette.iter_mut().find(|(held, _)| held == group) {
            row.1 = ink.to_string();
        } else {
            self.palette.push((group.to_string(), ink.to_string()));
        }
    }

    pub fn stored(&self, group: &str) -> Option<&str> {
        self.palette.iter().find(|(held, _)| held == group).map(|(_, ink)| ink.as_str())
    }

    /// The yellow reason under the actions. An empty line is hidden.
    pub fn caution_line(&self) -> Option<&str> {
        if self.caution.is_empty() {
            None
        } else {
            Some(self.caution.as_str())
        }
    }

    fn listed_intents(&self) -> Vec<String> {
        self.model
            .intent_ids()
            .into_iter()
            .filter(|id| self.filter != "REICHENBACH" || self.allowed(id))
            .collect()
    }

    /// The user pull-down under the intent label.
    /// It is allocated only while the parent bar and BB2 are both open.
    fn paint_user_combo(&mut self, ui: &mut egui::Ui) {
        self.user_rect = None;
        if !self.strip.bars_open || !self.strip.tools_open {
            return;
        }
        let column = ui.available_width();
        let width = user_combo_span(column);
        if width < 1.0 {
            return;
        }
        let size = self.inspector.type_points.max(8) as f32;
        ui.style_mut().override_font_id = Some(egui::FontId::proportional(size));
        let pad = ((column - width) * 0.5).max(0.0);
        let shown = self.user_selected.clone();
        let names = self.user_names.clone();
        let selected = self.user_selected.clone();
        let tip = self.user_tip.clone();
        let mut picked = None;
        ui.horizontal(|ui| {
            ui.spacing_mut().item_spacing.x = 0.0;
            if pad > 0.0 {
                ui.add_space(pad);
            }
            let opened = egui::ComboBox::from_id_salt("graph-user")
                .selected_text(shown)
                .width(width)
                .show_ui(ui, |ui| {
                    for name in &names {
                        let current = selected == *name;
                        if ui.selectable_label(current, name).clicked() && !current {
                            picked = Some(name.clone());
                        }
                    }
                });
            let response = hover_line(opened.response, &tip);
            self.user_rect = Some(response.rect);
        });
        if let Some(name) = picked {
            self.choose_user(&name);
        }
    }

    /// A poured graph keeps the stored rows. The footer mood stays off that graph.
    pub fn hold_mood(&mut self) {
        self.mood_held = true;
    }

    /// The footer switch changed. Later frames seat the mood again.
    pub fn release_mood(&mut self) {
        self.mood_held = false;
    }

    /// The footer mood seats when this graph was not poured.
    /// A poured graph ignores that mood until the switch changes.
    pub fn seat_footer_mood(&mut self, mood_on: bool, mood_line: &str) {
        if self.mood_held {
            return;
        }
        let aims = crate::graph::model::mood_words(mood_line);
        self.model.seat_mood(&aims, mood_on, mood_line);
    }

    /// A quiet Load drops the mood aims before the clear.
    /// The next frame does not seat them again.
    /// A live Load keeps the mood seat.
    // @aa-sdd L40 aetheris-plan-f-400.001.md FINESSE:f-400
    pub(crate) fn begin_quiet_load(&mut self, mood_on: bool) {
        if !mood_on {
            self.model.ignore_mood();
            // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
            self.model.arm_mood_turn();
            self.hold_mood();
        }
        self.model.vacant();
        self.begin_load();
    }

    /// An empty model still draws the page. LOAD has not been pressed.
    pub fn ui(&mut self, ui: &mut egui::Ui, mood_on: bool, mood_line: &str) {
        self.poll_place();
        self.seat_footer_mood(mood_on, mood_line);
        self.palette_at = crate::graph::picture::seal_palette(
            &mut self.model,
            self.palette_at,
            crate::graph::picture::palette_span(),
        );
        self.sync_layout_mark();
        self.reseat();
        let host = ui.available_rect_before_wrap();
        ui.allocate_ui_with_layout(
            host.size(),
            egui::Layout::top_down(egui::Align::Min),
            |ui| {
                let full = ui.available_width();
                let ground = egui::Color32::from_rgb(0x44, 0x5E, 0x7C);
                let north = egui::Frame::new()
                    .fill(ground)
                    .inner_margin(egui::Margin::same(4))
                    .show(ui, |ui| {
                        ui.set_min_width((full - 8.0).max(1.0));
                        ui.horizontal_top(|ui| {
                            ui.spacing_mut().item_spacing.x = 0.0;
                            let mark_w = 176.0;
                            let strip_w = (ui.available_width() - mark_w).max(1.0);
                            ui.vertical(|ui| {
                                ui.set_width(strip_w);
                                self.strip.ui(ui);
                                if let Some(name) = self.strip.pressed.clone() {
                                    self.press(&name);
                                }
                                self.paint_caution(ui);
                            });
                            ui.vertical(|ui| {
                                ui.set_width(mark_w);
                                ui.spacing_mut().item_spacing.y = 0.0;
                                self.mark_rect = Some(crate::graph::mark::ui(ui));
                                self.paint_user_combo(ui);
                            });
                        });
                    });
                self.bar_rect = Some(north.response.rect);
                let rows_bottom = self
                    .strip
                    .bb2_rect
                    .or(self.strip.bb1_rect)
                    .map(|row| row.bottom())
                    .unwrap_or(north.response.rect.bottom());
                let share_top = rows_bottom.max(north.response.rect.bottom());
                let cursor = ui.cursor().top();
                if share_top > cursor + 0.5 {
                    let spacer = egui::Rect::from_min_max(
                        egui::pos2(ui.max_rect().left(), cursor),
                        egui::pos2(ui.max_rect().right(), share_top),
                    );
                    let _ = ui.allocate_rect(spacer, egui::Sense::hover());
                }
                let row = ui.available_rect_before_wrap();
                let share_h = row.height().max(1.0);
                self.share_high = share_h;
                let width = row.width();
                let bar = 11.0_f32;
                let picture_w = self.divider.picture_width(width).min((width - bar).max(0.0));
                let inspector_w = (width - picture_w - bar).max(0.0);
                let view = egui::vec2(picture_w, share_h);
                self.view = view;
                let prior = self.picture.zoom;
                let next = self.strip.zoom;
                let held = if prior != next {
                    self.nodes_in_view()
                } else {
                    Vec::new()
                };
                self.picture.zoom = next;
                self.picture.fit_canvas(&self.model, &self.seats, view);
                if prior != next {
                    self.keep_zoom_place(prior, &held);
                }
                let picture_rect = egui::Rect::from_min_size(row.min, egui::vec2(picture_w, share_h));
                let bar_rect = egui::Rect::from_min_size(
                    egui::pos2(row.left() + picture_w, row.top()),
                    egui::vec2(bar.min(width), share_h),
                );
                let inspector_rect = egui::Rect::from_min_size(
                    egui::pos2(bar_rect.right(), row.top()),
                    egui::vec2(inspector_w, share_h),
                );
                let _ = ui.allocate_rect(row, egui::Sense::hover());
                if picture_rect.width() >= 1.0 {
                    ui.painter().rect_filled(
                        picture_rect,
                        0.0,
                        crate::graph::picture::rgb(crate::graph::picture::GROUND),
                    );
                    let mut picture_ui = ui.new_child(
                        egui::UiBuilder::new()
                            .id_salt("graph-picture-seat")
                            .max_rect(picture_rect)
                            .layout(egui::Layout::top_down(egui::Align::Min)),
                    );
                    picture_ui.set_clip_rect(picture_rect.intersect(picture_ui.clip_rect()));
                    let mut picture_scroll = egui::ScrollArea::both()
                        .id_salt("graph-picture")
                        .scroll_source(egui::containers::scroll_area::ScrollSource {
                            scroll_bar: true,
                            drag: egui::containers::scroll_area::DragScroll::Never,
                            mouse_wheel: true,
                        })
                        .auto_shrink([false, false])
                        .scroll_bar_visibility(egui::scroll_area::ScrollBarVisibility::VisibleWhenNeeded);
                    if self.home_scroll {
                        // Reset homes an empty picture. A picture with nodes centers that cluster.
                        // A node outside the view stays on the canvas so a drag can bring it in.
                        self.home_scroll = false;
                        self.center_graph();
                        self.open_off_view();
                        if self.follow_scroll.is_none() {
                            self.follow_scroll = Some(egui::Vec2::ZERO);
                        }
                    }
                    if let Some(offset) = self.follow_scroll.take() {
                        // scroll_offset leaves kinetic velocity, which moves the view again next frame.
                        // The drag resized the virtual space last frame. A reset centers the cluster. This frame scrolls to that size.
                        // A saved offset grows the canvas first. The portal then paints across its whole width.
                        // @aa-sdd L40 aetheris-plan-f-401.001.md FINESSE:f-401
                        let offset = self.cover_view(offset.x, offset.y);
                        if let Some(id) = self.picture_scroll_id {
                            egui::containers::scroll_area::State::default().store(ui.ctx(), id);
                        }
                        picture_scroll = picture_scroll.scroll_offset(offset);
                        self.picture_offset = offset;
                    }
                    let shown = picture_scroll.show(&mut picture_ui, |ui| {
                        let picked = self.picked.clone();
                        let stroke = self.picture.ui(ui, &self.model, &self.seats, &picked);
                        self.take_stroke(stroke);
                        if self.pending_place.is_some() {
                            ui.ctx().request_repaint_after(std::time::Duration::from_millis(500));
                        }
                    });
                    self.picture_offset = shown.state.unclamped_offset();
                    self.picture_rect = Some(shown.inner_rect);
                    self.picture_scroll_id = Some(shown.id);
                    // The orange frame is the portal. It follows the view, not the virtual canvas.
                    // A 1px stroke on the scroll clip is cut off, so the desk paints it in this clip.
                    let portal = shown.inner_rect;
                    let frame = egui::Rect::from_min_max(
                        portal.min + egui::vec2(1.0, 1.0),
                        portal.max - egui::vec2(2.0, 2.0),
                    );
                    ui.painter().rect_stroke(
                        frame,
                        crate::graph::picture::FRAME_RADIUS,
                        egui::Stroke::new(
                            1.0,
                            crate::graph::picture::rgb(crate::graph::picture::FRAME),
                        ),
                        egui::StrokeKind::Inside,
                    );
                }
                if bar_rect.width() >= 1.0 && bar_rect.height() >= 1.0 {
                    let mut bar_ui = ui.new_child(
                        egui::UiBuilder::new()
                            .id_salt("graph-divider-seat")
                            .max_rect(bar_rect)
                            .layout(egui::Layout::top_down(egui::Align::Min)),
                    );
                    bar_ui.set_clip_rect(bar_rect.intersect(bar_ui.clip_rect()));
                    self.divider.ui(&mut bar_ui, width);
                }
                if inspector_rect.width() >= 1.0 {
                    let mut inspector_ui = ui.new_child(
                        egui::UiBuilder::new()
                            .id_salt("graph-inspector-seat")
                            .max_rect(inspector_rect)
                            .layout(egui::Layout::top_down(egui::Align::Min)),
                    );
                    inspector_ui.set_clip_rect(inspector_rect.intersect(inspector_ui.clip_rect()));
                    let picked = self.picked.clone();
                    let names = self.listed_intents();
                    let moods: Vec<String> = names
                        .iter()
                        .filter(|id| self.model.mood_aim(id))
                        .cloned()
                        .collect();
                    if let Some((id, more)) =
                        self.inspector.ui(&mut inspector_ui, &names, &picked, &moods)
                    {
                        self.note.clear();
                        self.choose(&id, more);
                        self.center(&id);
                    }
                }
                self.paint_menu(ui);
                if !self.note.is_empty() {
                    ui.label(egui::RichText::new(&self.note).color(egui::Color32::from_rgb(0xFF, 0xF8, 0xE8)));
                }
            },
        );
    }

    fn take_stroke(&mut self, stroke: crate::graph::picture::Stroke) {
        if let Some((id, dx, dy)) = stroke.nudge {
            if self.focus_id.is_some() {
                self.picture.shift_close(&self.seats, &id, dx, dy);
            } else {
                crate::graph::layout::nudge_group(&mut self.seats, &self.model, &id, dx, dy);
                self.seat_dirty = true;
            }
            // The spot after the nudge. The scroll covers the fit, not the drag.
            let before = self.seat_screen(&id);
            self.picture.fit_canvas(&self.model, &self.seats, self.view);
            let after = self.seat_screen(&id);
            self.follow_scroll = Some(self.picture.reveal(before, after, self.picture_offset, self.view));
            self.note.clear();
            self.choose(&id, false);
        }
        if let Some((dx, dy)) = stroke.pan {
            // Java panView moves the viewport. The seats stay. The picture follows the pointer.
            self.pan_picture(dx, dy);
        }
        if let Some((id, pos)) = stroke.menu {
            if self.model.has_intent(&id) {
                self.menu = Some((id.clone(), pos));
                self.choose(&id, false);
            }
        }
        // Page 10 places Force at this canvas point and then shows page 1.
        // A click on an intent waits, so a double-click can still open the closer picture.
        if self.strip.page == 10 && !stroke.more && !stroke.focus {
            if let Some((x, y)) = stroke.place {
                let intent = stroke.select.as_ref().is_some_and(|id| self.model.has_intent(id));
                if intent {
                    self.pending_place = Some((
                        x,
                        y,
                        std::time::Instant::now() + std::time::Duration::from_millis(500),
                    ));
                } else {
                    self.pending_place = None;
                    self.click_canvas(x, y);
                }
                return;
            }
        }
        if let Some(id) = stroke.select {
            self.note.clear();
            if stroke.focus {
                self.pending_place = None;
                self.focus(&id);
            } else {
                let lift = !stroke.more
                    && self.picked.iter().any(|kept| kept == &id)
                    && self.model.pinned(&id);
                self.choose(&id, stroke.more);
                if lift {
                    self.model.pin(&id);
                    self.save_ask = true;
                }
            }
        }
        self.settle_drag();
    }

    /// The picture viewport. The pair is the scroll offset. Zoom is not this pair.
    pub fn view_offset(&self) -> egui::Vec2 {
        self.picture_offset
    }

    /// True when this frame already owns the scroll. A restore does not overwrite that owner.
    pub fn scroll_pending(&self) -> bool {
        self.home_scroll || self.follow_scroll.is_some()
    }

    /// The farthest scroll the canvas can hold right now.
    pub fn view_room(&self) -> egui::Vec2 {
        egui::vec2(
            (self.picture.canvas_wide as f32 - self.view.x).max(0.0),
            (self.picture.canvas_high as f32 - self.view.y).max(0.0),
        )
    }

    /// The next frame seats this offset. A negative part becomes zero. Zoom stays on the picture.
    pub fn place_view(&mut self, offset: egui::Vec2) {
        self.follow_scroll = Some(egui::vec2(offset.x.max(0.0), offset.y.max(0.0)));
    }

    /// An unpainted press scrolls the picture. The delta is in screen pixels.
    fn pan_picture(&mut self, dx: f32, dy: f32) {
        let mut nx = self.picture_offset.x - dx;
        let mut ny = self.picture_offset.y - dy;
        if nx < 0.0 {
            nx = 0.0;
        }
        if ny < 0.0 {
            ny = 0.0;
        }
        let max_x = (self.picture.canvas_wide as f32 - self.view.x).max(0.0);
        let max_y = (self.picture.canvas_high as f32 - self.view.y).max(0.0);
        if nx > max_x {
            nx = max_x;
        }
        if ny > max_y {
            ny = max_y;
        }
        self.follow_scroll = Some(egui::vec2(nx, ny));
    }

    fn seat_screen(&self, id: &str) -> (f32, f32) {
        let Some((x, y)) = self.drawn_xy(id) else {
            return (0.0, 0.0);
        };
        self.picture.screen_spot(x, y)
    }

    /// The seat the picture draws. The close ring wins while that picture is open.
    fn drawn_xy(&self, id: &str) -> Option<(i32, i32)> {
        if let Some(xy) = self.picture.close_xy(id) {
            return Some(xy);
        }
        if self.focus_id.is_some() && !self.model.shown(self.focus_id.as_deref(), id) {
            return None;
        }
        self.seats.iter().find(|seat| seat.id == id).map(|seat| (seat.x, seat.y))
    }

    /// The percent changed. The point at the center of the pane stays on that same point of the picture.
    /// A selected intent stays at that center when the nodes that were inside stay inside.
    /// A node that was inside and would sit outside centers the graph. The seats stay.
    fn keep_zoom_place(&mut self, prior: i32, held: &[String]) {
        if prior < 1 || self.view.x < 1.0 || self.view.y < 1.0 {
            return;
        }
        let selected = self
            .picked
            .first()
            .cloned()
            .filter(|id| self.model.has_intent(id));
        if let Some(id) = selected {
            self.scroll_node_to_center(&id);
        } else {
            let (nx, ny) = self.relative_offset(prior);
            self.place_scroll(nx, ny);
        }
        if self.left_the_pane(held) {
            self.center_graph();
        }
    }

    /// Component pixels. The layout point under the viewport center stays under that center.
    fn relative_offset(&self, prior: i32) -> (f32, f32) {
        let next = self.picture.zoom.max(1);
        let prior = prior.max(1);
        let half_w = (self.view.x as i32) / 2;
        let half_h = (self.view.y as i32) / 2;
        let ox = self.picture_offset.x.round() as i32;
        let oy = self.picture_offset.y.round() as i32;
        let sx = (ox + half_w) * next / prior;
        let sy = (oy + half_h) * next / prior;
        ((sx - half_w) as f32, (sy - half_h) as f32)
    }

    /// The canvas covers this offset plus the viewport. A negative part becomes zero.
    /// The grown size keeps the next fit from uncovering the portal.
    fn cover_view(&mut self, mut nx: f32, mut ny: f32) -> egui::Vec2 {
        if nx < 0.0 {
            nx = 0.0;
        }
        if ny < 0.0 {
            ny = 0.0;
        }
        let need_w = (nx + self.view.x).ceil() as i32;
        let need_h = (ny + self.view.y).ceil() as i32;
        if need_w > self.picture.canvas_wide {
            self.picture.canvas_wide = need_w;
            if need_w > self.picture.grown_wide {
                self.picture.grown_wide = need_w;
            }
        }
        if need_h > self.picture.canvas_high {
            self.picture.canvas_high = need_h;
            if need_h > self.picture.grown_high {
                self.picture.grown_high = need_h;
            }
        }
        let max_x = (self.picture.canvas_wide as f32 - self.view.x).max(0.0);
        let max_y = (self.picture.canvas_high as f32 - self.view.y).max(0.0);
        if nx > max_x {
            nx = max_x;
        }
        if ny > max_y {
            ny = max_y;
        }
        egui::vec2(nx, ny)
    }

    fn place_scroll(&mut self, nx: f32, ny: f32) {
        let offset = self.cover_view(nx, ny);
        self.follow_scroll = Some(offset);
        self.picture_offset = offset;
    }

    fn nodes_in_view(&self) -> Vec<String> {
        let mut held = Vec::new();
        if self.view.x < 1.0 || self.view.y < 1.0 {
            return held;
        }
        for seat in &self.seats {
            if self.in_view(&seat.id) {
                held.push(seat.id.clone());
            }
        }
        held
    }

    fn left_the_pane(&self, held: &[String]) -> bool {
        held.iter().any(|id| {
            self.seats.iter().any(|seat| seat.id == *id) && !self.in_view(id)
        })
    }

    /// Two pixels of slack keep a rounding step from counting as a leave.
    fn in_view(&self, id: &str) -> bool {
        let Some((x, y)) = self.drawn_xy(id) else {
            return false;
        };
        let (sx, sy) = self.picture.screen_spot(x, y);
        let x = sx - self.picture_offset.x;
        let y = sy - self.picture_offset.y;
        x >= -2.0 && y >= -2.0 && x < self.view.x + 2.0 && y < self.view.y + 2.0
    }

    fn scroll_node_to_center(&mut self, id: &str) {
        if self.view.x < 1.0 || self.view.y < 1.0 {
            return;
        }
        let zoom = self.picture.zoom.max(1);
        let half_w = self.view.x * 0.5;
        let half_h = self.view.y * 0.5;
        for _ in 0..3 {
            let Some((x, y)) = self.drawn_xy(id) else {
                return;
            };
            let (sx, sy) = self.picture.spot(x, y);
            let zx = (sx.round() as i32) * zoom / ZOOM_BASIS;
            let zy = (sy.round() as i32) * zoom / ZOOM_BASIS;
            let mut nudged = false;
            if (zx as f32) < half_w {
                let delta = half_w - zx as f32;
                let mut add = ((delta * ZOOM_BASIS as f32 + zoom as f32 - 1.0) / zoom as f32) as i32;
                if add < 1 {
                    add = 1;
                }
                self.picture.pan_x += add;
                nudged = true;
            }
            if (zy as f32) < half_h {
                let delta = half_h - zy as f32;
                let mut add = ((delta * ZOOM_BASIS as f32 + zoom as f32 - 1.0) / zoom as f32) as i32;
                if add < 1 {
                    add = 1;
                }
                self.picture.pan_y += add;
                nudged = true;
            }
            self.picture.fit_canvas(&self.model, &self.seats, self.view);
            if !nudged {
                break;
            }
        }
        let Some((x, y)) = self.drawn_xy(id) else {
            return;
        };
        let (sx, sy) = self.picture.screen_spot(x, y);
        self.place_scroll(sx - half_w, sy - half_h);
    }

    fn center_graph(&mut self) {
        if self.view.x < 1.0 || self.view.y < 1.0 || self.cluster_spot().is_none() {
            return;
        }
        let zoom = self.picture.zoom.max(1);
        let half_w = self.view.x * 0.5;
        let half_h = self.view.y * 0.5;
        for _ in 0..3 {
            let Some((spot_x, spot_y)) = self.cluster_spot() else {
                return;
            };
            let zx = spot_x * zoom / ZOOM_BASIS;
            let zy = spot_y * zoom / ZOOM_BASIS;
            let mut nudged = false;
            if (zx as f32) < half_w {
                let delta = half_w - zx as f32;
                let mut add = ((delta * ZOOM_BASIS as f32 + zoom as f32 - 1.0) / zoom as f32) as i32;
                if add < 1 {
                    add = 1;
                }
                self.picture.pan_x += add;
                nudged = true;
            }
            if (zy as f32) < half_h {
                let delta = half_h - zy as f32;
                let mut add = ((delta * ZOOM_BASIS as f32 + zoom as f32 - 1.0) / zoom as f32) as i32;
                if add < 1 {
                    add = 1;
                }
                self.picture.pan_y += add;
                nudged = true;
            }
            self.picture.fit_canvas(&self.model, &self.seats, self.view);
            if !nudged {
                break;
            }
        }
        let Some((spot_x, spot_y)) = self.cluster_spot() else {
            return;
        };
        let scale = scale_of(zoom);
        self.place_scroll(spot_x as f32 * scale - half_w, spot_y as f32 * scale - half_h);
    }

    /// A node outside the viewport grows the canvas until a drag can put that node inside.
    /// A node already inside does not grow the canvas. The grown canvas does not shrink.
    fn open_off_view(&mut self) {
        if self.view.x < 1.0 || self.view.y < 1.0 {
            return;
        }
        self.picture.fit_canvas(&self.model, &self.seats, self.view);
        let vpw = self.view.x;
        let vph = self.view.y;
        let margin = 32.0;
        let mut far_x = self.picture.canvas_wide as f32;
        let mut far_y = self.picture.canvas_high as f32;
        let spots = self.off_view_spots();
        for (sx, sy) in spots {
            let screen_x = sx - self.picture_offset.x;
            let screen_y = sy - self.picture_offset.y;
            if screen_x >= 0.0 && screen_y >= 0.0 && screen_x < vpw && screen_y < vph {
                continue;
            }
            far_x = far_x.max(sx + margin).max(sx - margin + vpw);
            far_y = far_y.max(sy + margin).max(sy - margin + vph);
        }
        let far_x_i = far_x.ceil() as i32;
        let far_y_i = far_y.ceil() as i32;
        if far_x_i > self.picture.canvas_wide {
            self.picture.canvas_wide = far_x_i;
        }
        if far_y_i > self.picture.canvas_high {
            self.picture.canvas_high = far_y_i;
        }
        if self.picture.canvas_wide > self.picture.grown_wide {
            self.picture.grown_wide = self.picture.canvas_wide;
        }
        if self.picture.canvas_high > self.picture.grown_high {
            self.picture.grown_high = self.picture.canvas_high;
        }
    }

    /// Screen spots of the seats the picture draws.
    fn off_view_spots(&self) -> Vec<(f32, f32)> {
        let mut spots = Vec::new();
        for seat in &self.seats {
            let Some((x, y)) = self.drawn_xy(&seat.id) else {
                continue;
            };
            spots.push(self.picture.screen_spot(x, y));
        }
        spots
    }

    fn cluster_spot(&self) -> Option<(i32, i32)> {
        let mut any = false;
        let mut min_x = 0;
        let mut max_x = 0;
        let mut min_y = 0;
        let mut max_y = 0;
        for seat in &self.seats {
            let Some((x, y)) = self.drawn_xy(&seat.id) else {
                continue;
            };
            let (sx, sy) = self.picture.spot(x, y);
            let x = sx.round() as i32;
            let y = sy.round() as i32;
            if !any {
                min_x = x;
                max_x = x;
                min_y = y;
                max_y = y;
                any = true;
            } else {
                min_x = min_x.min(x);
                max_x = max_x.max(x);
                min_y = min_y.min(y);
                max_y = max_y.max(y);
            }
        }
        if !any {
            return None;
        }
        Some(((min_x + max_x) / 2, (min_y + max_y) / 2))
    }

    fn choose(&mut self, id: &str, more: bool) {
        if !more {
            self.picked = vec![id.to_string()];
            self.selected = self.model.has_intent(id).then(|| id.to_string());
        } else if let Some(index) = self.picked.iter().position(|kept| kept == id) {
            self.picked.remove(index);
            if self.selected.as_deref() == Some(id) {
                self.selected = self.last_intent();
            }
        } else {
            self.picked.push(id.to_string());
            if self.model.has_intent(id) {
                self.selected = Some(id.to_string());
            }
        }
        self.sync_words();
    }

    fn last_intent(&self) -> Option<String> {
        self.picked.iter().rev().find(|id| self.model.has_intent(id)).cloned()
    }

    fn sync_words(&mut self) {
        self.words = self
            .picked
            .iter()
            .filter(|id| !self.model.has_intent(id) && self.model.is_node(id))
            .cloned()
            .collect();
    }

    /// An inspector click seats this intent at the center of the view.
    /// The zoom stays. The seats stay.
    /// The scroll moves. Pan grows only when the node sits left of or above that center.
    fn center(&mut self, id: &str) {
        if !self.model.has_intent(id) || !self.picked.iter().any(|kept| kept == id) {
            return;
        }
        self.scroll_node_to_center(id);
    }

    /// The closer picture. The intent, its meat words, and each door intent.
    /// A door intent draws alone on a ring. The zoom stays. The stored seats stay.
    fn focus(&mut self, id: &str) {
        if !self.model.has_intent(id) {
            return;
        }
        let zoom = self.picture.zoom;
        if self.focus_id.is_none() {
            self.held_layout = self.layout_kind;
            self.held_page = self.strip.page;
            self.picture.hold_frame(self.picture_offset);
        }
        if self.focus_id.as_deref() != Some(id) {
            self.focus_wave += 1;
            self.focus_layout = None;
        }
        self.focus_id = Some(id.to_string());
        self.choose(id, false);
        self.strip.page = self.held_page;
        self.picture.place_close(&self.model, &self.seats, id);
        self.picture.zoom = zoom;
        self.sync_layout_mark();
        self.center(id);
    }

    /// Clear Turns vacates this desk. Mood aims stay. Old seats go.
    /// The closer picture leaves. The zoom stays.
    pub(crate) fn zero_showing(&mut self) {
        // @aa-sdd L40 aetheris-plan-f-310.001.md FINESSE:f-310
        self.model.vacant();
        self.seats.clear();
        self.held_seats.clear();
        self.seat_dirty = false;
        self.relay = false;
        self.fresh_once = false;
        self.inspector.pending = 0;
        self.release_focus();
    }

    /// The layout that was open before the first double-click. The zoom stays.
    fn release_focus(&mut self) {
        if self.focus_id.is_none() {
            return;
        }
        let back = self.held_page;
        let kind = self.held_layout;
        self.focus_wave += 1;
        self.focus_layout = None;
        self.focus_id = None;
        if let Some(offset) = self.picture.restore_frame() {
            self.picture_offset = offset;
            self.follow_scroll = Some(offset);
        }
        self.layout_kind = kind;
        self.strip.page = back;
        self.strip.layout_quiet = false;
    }

    fn sync_layout_mark(&mut self) {
        if let Some(name) = self.focus_layout.as_deref() {
            self.strip.layout_quiet = false;
            self.strip.page = match name {
                "layered" => 11,
                "radial" => 13,
                _ => 12,
            };
        } else if self.focus_id.is_some() {
            self.strip.page = self.held_page;
            self.strip.layout_quiet = true;
        } else {
            self.strip.layout_quiet = false;
        }
    }

    fn show_focus_layout(&mut self, kind: layout::LayoutKind) {
        let Some(focus) = self.focus_id.clone() else {
            return;
        };
        self.picture.place_close(&self.model, &self.seats, &focus);
        let (anchor_x, anchor_y) = self.picture.close_xy(&focus).unwrap_or((0, 0));
        self.focus_wave += 1;
        self.focus_layout = Some(match kind {
            layout::LayoutKind::Layered => "layered",
            layout::LayoutKind::Radial => "radial",
            layout::LayoutKind::Force => "force",
        }.to_string());
        let copy = self.shown_copy();
        let placed = layout::place(kind, &copy, Some(&focus));
        let (fx, fy) = placed
            .iter()
            .find(|seat| seat.id == focus)
            .map(|seat| (seat.x, seat.y))
            .unwrap_or((0, 0));
        self.picture.seat_focus(&placed, anchor_x - fx, anchor_y - fy);
        self.sync_layout_mark();
        self.center_graph();
    }

    fn shown_copy(&self) -> GraphModel {
        let Some(focus) = self.focus_id.clone() else {
            return GraphModel::new(self.model.conversation());
        };
        let mut copy = GraphModel::new(self.model.conversation());
        let mut intents = vec![focus.clone()];
        for id in self.model.intent_ids() {
            if id != focus && self.model.shown(Some(&focus), &id) {
                intents.push(id);
            }
        }
        for id in &intents {
            copy.add_intent(id);
        }
        for id in &intents {
            let Some(node) = self.model.intent(id) else {
                continue;
            };
            for word in &node.words {
                if self.model.shown(Some(&focus), &word.word) {
                    copy.add_word(id, &word.word);
                }
            }
        }
        for id in self.model.intent_ids() {
            let Some(node) = self.model.intent(&id) else {
                continue;
            };
            for word in &node.words {
                if !self.model.shown(Some(&focus), &word.word) {
                    continue;
                }
                let already = intents.iter().any(|intent| {
                    copy.intent(intent)
                        .is_some_and(|kept| kept.words.iter().any(|meat| meat.word == word.word))
                });
                if !already {
                    copy.add_word(&focus, &word.word);
                }
            }
        }
        for id in &intents {
            for relation in crate::graph::model::RELATIONS {
                for target in self.model.targets(id, relation) {
                    if intents.iter().any(|kept| kept == &target) {
                        copy.add_edge(id, relation, &target);
                    }
                }
            }
        }
        copy
    }

    fn paint_menu(&mut self, ui: &mut egui::Ui) {
        let Some((id, pos)) = self.menu.clone() else {
            return;
        };
        let mut close = false;
        let mut act = None;
        egui::Area::new(egui::Id::new("graph-act-menu"))
            .order(egui::Order::Foreground)
            .fixed_pos(pos)
            .show(ui.ctx(), |ui| {
                egui::Frame::popup(ui.style()).show(ui, |ui| {
                    let word = if self.model.excluded(&id) { "Include" } else { "Exclude" };
                    if ui.button(word).clicked() {
                        act = Some(word.to_string());
                    }
                    if ui.button("Color").clicked() {
                        act = Some("Color".to_string());
                    }
                });
            });
        match act.as_deref() {
            Some("Exclude") | Some("Include") => {
                self.exclude_selected();
                close = true;
            }
            Some("Color") => {
                self.color_selected();
                close = true;
            }
            _ => {}
        }
        if close {
            self.menu = None;
        }
    }

    fn exclude_selected(&mut self) {
        let Some(id) = self.selected.clone() else {
            self.caution = self
                .model
                .block("exclude", None, None)
                .unwrap_or_else(|| "Exclude is not possible. Exclude acts on an intent.".to_string());
            return;
        };
        if let Some(block) = self.model.block("exclude", Some(&id), None) {
            self.caution = block;
            return;
        }
        if self.model.excluded(&id) {
            self.model.include(&id);
        } else {
            self.model.exclude(&id);
        }
        self.caution.clear();
        self.save_ask = true;
    }

    fn color_selected(&mut self) {
        let id = self.selected.clone();
        if id.as_deref().is_none_or(|id| !self.model.has_intent(id)) {
            self.caution = self
                .model
                .block("color", id.as_deref(), None)
                .unwrap_or_else(|| "Color is not possible. Color acts on an intent.".to_string());
            return;
        }
        let Some(ink) = self.stored("intent").map(str::to_string) else {
            self.caution = "Color is not possible. Choose a palette color first.".to_string();
            return;
        };
        let id = id.unwrap_or_default();
        self.model.set_color(&id, Some(ink));
        self.caution.clear();
    }

    fn split_picked(&mut self) -> bool {
        self.sync_words();
        let meat = self.words.clone();
        if meat.is_empty() {
            self.caution = self
                .model
                .block("split", None, None)
                .unwrap_or_else(|| "Split is not possible. Split acts on a meat word.".to_string());
            return false;
        }
        let mut reason = None;
        let mut any = false;
        for word in meat {
            if let Some(block) = self.model.block("split", Some(&word), None) {
                if reason.is_none() {
                    reason = Some(block);
                }
                continue;
            }
            if self.model.split(&word) {
                any = true;
            }
        }
        self.caution = reason.unwrap_or_default();
        any
    }

    fn merge_picked(&mut self) -> bool {
        self.sync_words();
        let meat = self.words.clone();
        if meat.len() < 2 {
            self.caution = self
                .model
                .block("merge", None, None)
                .unwrap_or_else(|| "Merge is not possible. Merge acts on two meat words.".to_string());
            return false;
        }
        let first = meat[0].clone();
        let mut reason = None;
        let mut any = false;
        for other in meat.iter().skip(1) {
            if let Some(block) = self.model.block("merge", Some(&first), Some(other)) {
                if reason.is_none() {
                    reason = Some(block);
                }
                continue;
            }
            if self.model.merge(&first, other) {
                any = true;
            }
        }
        self.caution = reason.unwrap_or_default();
        any
    }

    fn promote_picked(&mut self) -> bool {
        self.sync_words();
        let meat = self.words.clone();
        if meat.is_empty() {
            let mut reason = None;
            let mut saw = false;
            for id in self.picked.clone() {
                if !self.model.has_intent(&id) {
                    continue;
                }
                saw = true;
                if reason.is_none() {
                    reason = self.model.block("promote", Some(&id), None);
                }
            }
            if !saw {
                reason = self.model.block("promote", None, None);
            }
            self.caution = reason.unwrap_or_default();
            return false;
        }
        let mut reason = None;
        let mut any = false;
        for word in meat {
            if let Some(block) = self.model.block("promote", Some(&word), None) {
                if reason.is_none() {
                    reason = Some(block);
                }
                continue;
            }
            let home = self.model.tether(&word).map(str::to_string);
            if !self.model.promote(&word) {
                continue;
            }
            self.seat_apart(&word, home.as_deref());
            any = true;
        }
        self.caution = reason.unwrap_or_default();
        any
    }

    fn demote_picked(&mut self) -> bool {
        let mut any = false;
        let mut release = false;
        let mut saw = false;
        let mut reason = None;
        for id in self.picked.clone() {
            if !self.model.has_intent(&id) {
                continue;
            }
            saw = true;
            if let Some(block) = self.model.block("demote", Some(&id), None) {
                if reason.is_none() {
                    reason = Some(block);
                }
                continue;
            }
            if !self.model.demote(&id) {
                continue;
            }
            self.picked.retain(|kept| kept != &id);
            if self.selected.as_deref() == Some(id.as_str()) {
                self.selected = self.last_intent();
            }
            if self.focus_id.as_deref() == Some(id.as_str()) {
                release = true;
            }
            any = true;
        }
        self.sync_words();
        if release {
            self.release_focus();
        }
        if !saw {
            reason = self.model.block("demote", None, None);
        }
        self.caution = reason.unwrap_or_default();
        any
    }

    fn mark_intents(&mut self, pin: bool) -> bool {
        let act = if pin { "pin" } else { "reject" };
        let title = if pin { "Pin" } else { "Reject" };
        let mut reason = None;
        let mut any = false;
        let mut saw = false;
        for id in self.picked.clone() {
            if !self.model.has_intent(&id) {
                continue;
            }
            saw = true;
            if let Some(block) = self.model.block(act, Some(&id), None) {
                if reason.is_none() {
                    reason = Some(block);
                }
                continue;
            }
            if pin {
                self.model.pin(&id);
            } else {
                self.model.reject(&id);
            }
            any = true;
        }
        if !saw {
            reason = self.model.block(act, None, None).or_else(|| {
                Some(format!("{title} is not possible. {title} acts on an intent."))
            });
        }
        self.caution = reason.unwrap_or_default();
        any
    }

    /// The new intent sits outside the intent that held the word. The other seats stay.
    fn seat_apart(&mut self, id: &str, home: Option<&str>) {
        let Some(home) = home else {
            return;
        };
        if home == id {
            return;
        }
        let Some((hx, hy)) = self.seats.iter().find(|seat| seat.id == home).map(|seat| (seat.x, seat.y)) else {
            return;
        };
        let home_w = self.picture.diameter_of(&self.model, home);
        let id_w = if self.model.has_intent(id) {
            self.picture.diameter_of(&self.model, id)
        } else {
            28
        };
        let mut gap = home_w / 2 + id_w / 2 + 48;
        if gap < 96 {
            gap = 96;
        }
        if let Some(seat) = self.seats.iter_mut().find(|seat| seat.id == id) {
            seat.x = hx + gap;
            seat.y = hy;
        } else {
            self.seats.push(crate::graph::layout::Seat {
                id: id.to_string(),
                x: hx + gap,
                y: hy,
            });
        }
        self.seat_hold = true;
    }

    fn paint_caution(&self, ui: &mut egui::Ui) {
        if self.caution.is_empty() {
            return;
        }
        let points = if self.inspector.type_points < 8 { 8 } else { self.inspector.type_points };
        let fill = egui::Color32::from_rgb(0x3A, 0x2A, 0x08);
        let ink = egui::Color32::from_rgb(0xFF, 0xE1, 0x4A);
        egui::Frame::new()
            .fill(fill)
            .inner_margin(egui::Margin::symmetric(8, 4))
            .show(ui, |ui| {
                ui.label(
                    egui::RichText::new(&self.caution)
                        .color(ink)
                        .font(egui::FontId::proportional(points as f32)),
                );
            });
    }

    fn poll_place(&mut self) {
        let due = self
            .pending_place
            .as_ref()
            .is_some_and(|(_, _, when)| std::time::Instant::now() >= *when);
        if due {
            self.finish_place();
        }
    }

    fn finish_place(&mut self) {
        let Some((x, y, _)) = self.pending_place.take() else {
            return;
        };
        self.click_canvas(x, y);
    }

    /// Page 10 only. Force anchors at this canvas place, then the closer view shows page 1.
    fn click_canvas(&mut self, x: i32, y: i32) {
        if self.strip.page != 10 {
            return;
        }
        self.layout_kind = layout::LayoutKind::Force;
        self.strip.page = 1;
        self.seats = layout::place_force(&self.model, x, y, layout::TYPE_POINTS);
        self.remember_active();
        self.save_ask = true;
        self.seat_hold = true;
        self.pending_place = None;
    }

    fn layout_focus(&self, kind: layout::LayoutKind) -> Option<String> {
        let picked = self
            .picked
            .iter()
            .find(|id| self.model.has_intent(id))
            .cloned();
        if kind == layout::LayoutKind::Radial {
            picked.or_else(|| self.model.intent_ids().into_iter().next())
        } else {
            picked
        }
    }

    /// Pages 1 through 13, except 9. Layout pages 11, 12, and 13 place the graph.
    fn show_page(&mut self, next: i32) {
        if next == 9 || !(1..=13).contains(&next) {
            return;
        }
        self.focus_wave += 1;
        self.focus_layout = None;
        self.strip.page = next;
        let kind = match next {
            11 => Some(layout::LayoutKind::Layered),
            12 => Some(layout::LayoutKind::Force),
            13 => Some(layout::LayoutKind::Radial),
            _ => None,
        };
        if let Some(kind) = kind {
            self.seat_layout(kind, next);
        }
    }

    fn seat_layout(&mut self, kind: layout::LayoutKind, page: i32) {
        if self.layout_kind != kind {
            self.remember_active();
        }
        self.layout_kind = kind;
        self.strip.page = page;
        let focus = self.layout_focus(kind);
        let fresh = layout::place(kind, &self.model, focus.as_deref());
        if let Some(stored) = self.copy_held(kind.word()) {
            if !stored.is_empty() {
                self.seats = overlay_seats(fresh, &stored);
                self.note.clear();
                return;
            }
        }
        self.seats = fresh;
        self.remember_active();
        self.save_ask = true;
        self.note.clear();
    }

    fn reset_layout(&mut self) {
        if self.focus_id.is_some() {
            self.focus_wave += 1;
            self.focus_layout = None;
            self.focus_id = None;
            self.picture.drop_frame();
            self.strip.layout_quiet = false;
        }
        self.forget_word(self.layout_kind.word());
        let page = match self.layout_kind {
            layout::LayoutKind::Layered => 11,
            layout::LayoutKind::Force => 12,
            layout::LayoutKind::Radial => 13,
        };
        self.strip.page = page;
        let focus = self.layout_focus(self.layout_kind);
        self.seats = layout::place(self.layout_kind, &self.model, focus.as_deref());
        self.remember_active();
        self.save_ask = true;
        self.picture.pan_x = 0;
        self.picture.pan_y = 0;
        self.picture.shift_x = 0;
        self.picture.shift_y = 0;
        self.picture.stop_coast();
        self.seat_dirty = false;
        self.home_scroll = true;
        self.follow_scroll = None;
        self.note.clear();
    }

    /// A known seat stays. A new id takes the fresh place. Reset Layout and Load do not use this path.
    fn reseat(&mut self) {
        let ids = painted_ids(&self.model);
        if ids.is_empty() {
            if !self.seats.is_empty() {
                self.seats.clear();
                self.remember_active();
            }
            return;
        }
        let focus = self.layout_focus(self.layout_kind);
        if self.relay {
            self.seats = layout::place(self.layout_kind, &self.model, focus.as_deref());
            self.remember_active();
            return;
        }
        if self.fresh_once {
            self.fresh_once = false;
            self.seats = layout::place(self.layout_kind, &self.model, focus.as_deref());
            self.remember_active();
            self.save_ask = true;
            return;
        }
        if self.seat_hold {
            self.seat_hold = false;
            return;
        }
        if seats_cover(&self.seats, &ids) {
            return;
        }
        let fresh = layout::place(self.layout_kind, &self.model, focus.as_deref());
        let mut stored = self.seats.clone();
        if let Some(held) = self.copy_held(self.layout_kind.word()) {
            for row in held {
                if !stored.iter().any(|seat| seat.id == row.id) {
                    stored.push(row);
                }
            }
        }
        let next = overlay_seats(fresh, &stored);
        if next != self.seats {
            self.seats = next;
            self.remember_active();
        }
    }

    fn settle_drag(&mut self) {
        if !self.seat_dirty || self.picture.node_settling() {
            return;
        }
        self.seat_dirty = false;
        self.remember_active();
        self.save_ask = true;
    }

    fn remember_active(&mut self) {
        let word = self.layout_kind.word().to_string();
        let rows = self.seats.clone();
        if let Some(slot) = self.held_seats.iter_mut().find(|(held, _)| held == &word) {
            slot.1 = rows;
        } else {
            self.held_seats.push((word, rows));
        }
    }

    fn forget_word(&mut self, word: &str) {
        self.held_seats.retain(|(held, _)| held != word);
    }

    fn copy_held(&self, word: &str) -> Option<Vec<Seat>> {
        self.held_seats
            .iter()
            .find(|(held, _)| held == word)
            .map(|(_, rows)| rows.clone())
    }

    fn press(&mut self, name: &str) {
        match name {
            "LAYERED" => {
                if self.focus_id.is_some() {
                    self.show_focus_layout(layout::LayoutKind::Layered);
                } else {
                    self.seat_layout(layout::LayoutKind::Layered, 11);
                }
            }
            "FORCE" => {
                if self.focus_id.is_some() {
                    self.show_focus_layout(layout::LayoutKind::Force);
                } else {
                    self.seat_layout(layout::LayoutKind::Force, 12);
                }
            }
            "RADIAL" => {
                if self.focus_id.is_some() {
                    self.show_focus_layout(layout::LayoutKind::Radial);
                } else {
                    self.seat_layout(layout::LayoutKind::Radial, 13);
                }
            }
            "EVERYTHING" => {
                if self.focus_id.is_some() {
                    self.release_focus();
                } else {
                    self.show_page(10);
                }
            }
            "WHOLE" => self.filter = "WHOLE".to_string(),
            "REICHENBACH" => self.filter = "REICHENBACH".to_string(),
            "PIN" => {
                if self.mark_intents(true) {
                    self.save_ask = true;
                }
            }
            "REJECT" => {
                if self.mark_intents(false) {
                    self.save_ask = true;
                }
            }
            "RESET LAYOUT" => self.reset_layout(),
            "SPLIT" => {
                if self.split_picked() {
                    self.save_ask = true;
                }
            }
            "MERGE" => {
                if self.merge_picked() {
                    self.save_ask = true;
                }
            }
            "PROMOTE" => {
                if self.promote_picked() {
                    self.save_ask = true;
                }
            }
            "DEMOTE" => {
                if self.demote_picked() {
                    self.save_ask = true;
                }
            }
            "MODEL" => {
                self.model_ask = true;
                self.note.clear();
            }
            "LOAD" => {
                self.load_ask = true;
                self.note.clear();
            }
            "STOP" => {
                self.stop_ask = true;
                self.note.clear();
            }
            "PALETTE" => {}
            _ => {}
        }
    }
}

/// The shelf of graphs. The key is the username.
/// The same username returns the same desk. An empty username stores nothing.
#[derive(Default)]
pub struct GraphShelf {
    panes: std::collections::HashMap<String, GraphDesk>,
    known: Vec<String>,
    selected: String,
}

impl GraphShelf {
    /// The names every held desk shows, and the name a later desk inherits.
    pub fn known(&self) -> &[String] {
        &self.known
    }

    /// The focused name last written by [`Self::show_users`]. Empty clears every pull-down.
    pub fn selected(&self) -> &str {
        &self.selected
    }

    pub fn holds(&self, username: &str) -> bool {
        self.panes.contains_key(username)
    }

    pub fn len(&self) -> usize {
        self.panes.len()
    }

    /// Fill every held desk. A later desk keeps this list.
    /// An empty name is skipped. A repeated name is kept once.
    /// An empty selection clears every pull-down. The fill does not choose.
    pub fn show_users(&mut self, names: &[String], selected: &str) {
        self.known = distinct_users(names);
        self.selected = if selected.is_empty() {
            String::new()
        } else {
            selected.to_string()
        };
        let known = self.known.clone();
        let selected = self.selected.clone();
        for desk in self.panes.values_mut() {
            desk.show_users(&known, &selected);
        }
    }

    /// The desk for one username. The same username returns the same desk.
    /// The first call keeps `conversation`. A later call does not replace it.
    /// An empty username returns nothing and stores nothing.
    pub fn pane(&mut self, username: &str, conversation: &str) -> Option<&mut GraphDesk> {
        if username.is_empty() {
            return None;
        }
        if !self.panes.contains_key(username) {
            self.panes.insert(username.to_string(), self.fresh(conversation));
        }
        self.panes.get_mut(username)
    }

    /// Take the desk out of the shelf so the shell can show it.
    /// An empty username returns a transient desk and stores nothing.
    /// A missing username mints one desk and keeps the known users.
    pub fn lift(&mut self, username: &str, conversation: &str) -> GraphDesk {
        if username.is_empty() {
            return GraphDesk::default();
        }
        if let Some(desk) = self.panes.remove(username) {
            return desk;
        }
        self.fresh(conversation)
    }

    /// Park a desk under its username. An empty username stores nothing.
    pub fn store(&mut self, username: &str, desk: GraphDesk) {
        if username.is_empty() {
            return;
        }
        self.panes.insert(username.to_string(), desk);
    }

    fn fresh(&self, conversation: &str) -> GraphDesk {
        let mut desk = GraphDesk::default();
        desk.model = GraphModel::new(conversation);
        desk.show_users(&self.known, &self.selected);
        desk
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn an_empty_model_still_draws_the_page() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1100.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
            },
        );
        output.textures_delta.clear();
        assert!(desk.seats.is_empty());
        assert!(!desk.strip.tools_open);
        let bb1 = desk.strip.bb1_rect.expect("bb1");
        assert!(desk.strip.bb2_rect.is_none());
        assert!(bb1.width() > 600.0, "bar snapped to the buttons: {bb1:?}");
        let bar = desk.bar_rect.expect("bar");
        let mark = desk.mark_rect.expect("mark");
        assert!(mark.left() >= bar.left() && mark.right() <= bar.right() + 1.0);
        assert!(mark.top() >= bar.top() - 1.0 && mark.bottom() <= bar.bottom() + 1.0);
        assert!(desk.share_high > 500.0, "viewport {}", desk.share_high);
        assert!(desk.picture.canvas_high > 500);
    }

    #[test]
    fn a_closed_inspector_keeps_the_bar_on_the_right() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.divider.press_arrow(false);
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1100.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
            },
        );
        output.textures_delta.clear();
        let placed = desk.divider.placed.expect("bar");
        let north = desk.bar_rect.expect("north");
        assert!((placed.width() - 11.0).abs() < 1.0, "width {}", placed.width());
        assert!(
            (placed.right() - north.right()).abs() < 2.0,
            "bar {:?} north {:?}",
            placed,
            north
        );
        assert!(placed.left() > north.left() + 200.0);
    }

    #[test]
    fn a_load_shows_the_remaining_turns_under_the_inspector() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.inspector.pending = 2;
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1100.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
            },
        );
        output.textures_delta.clear();
        assert_eq!(desk.inspector.pending_line().as_deref(), Some("pending updates: 2"));
        let foot = desk.inspector.foot.expect("foot");
        let north = desk.bar_rect.expect("north");
        assert!(foot.height() > 8.0);
        assert!(foot.top() > north.bottom());
        assert!((foot.right() - north.right()).abs() < 2.0, "foot {:?}", foot);
        assert!(foot.bottom() > foot.top() + 8.0);
    }

    #[test]
    fn the_pending_updates_strip_matches_java() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.inspector.pending = 2;
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let foot = desk.inspector.foot.expect("foot");
        let ink = egui::Color32::from_rgb(0xE0, 0xF4, 0xFF);
        assert!(strip_rule(&shapes, &foot), "rule");
        let (high, low) = strip_ground(&shapes, &foot);
        assert!(high >= 0x90, "top {high}");
        assert!(low <= 0x70, "bottom {low}");
        assert!(foot.height() >= 28.0, "height {}", foot.height());
        let (size, color, pos) = strip_letters(&shapes, "pending updates: 2");
        assert!((size - 20.0).abs() < 0.1, "size {size}");
        assert_eq!(color, ink);
        assert!((pos.x - (foot.left() + 8.0)).abs() < 1.0, "x {}", pos.x);
        assert!((pos.y - (foot.top() + 5.0)).abs() < 1.0, "y {}", pos.y);
        let open_h = foot.height();
        desk.seat_type(28);
        let grown = show_quiet(&ctx, &mut desk, Vec::new());
        let (grown_size, grown_ink, _) = strip_letters(&grown, "pending updates: 2");
        assert!((grown_size - 28.0).abs() < 0.1, "grown {grown_size}");
        assert_eq!(grown_ink, ink);
        let grown_foot = desk.inspector.foot.expect("grown foot");
        assert!(grown_foot.height() > open_h, "grown {} open {open_h}", grown_foot.height());
        desk.seat_type(4);
        let floored = show_quiet(&ctx, &mut desk, Vec::new());
        let (floor_size, _, _) = strip_letters(&floored, "pending updates: 2");
        assert!((floor_size - 8.0).abs() < 0.1, "floor {floor_size}");
        desk.inspector.pending = 0;
        let quiet = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(desk.inspector.foot.is_none());
        assert!(strip_letters_missing(&quiet, "pending updates:"));
    }

    fn strip_rule(shapes: &[egui::epaint::ClippedShape], foot: &egui::Rect) -> bool {
        let rule = egui::Color32::from_rgb(0x82, 0x87, 0x90);
        let mut found = false;
        visit_shapes(shapes, &mut |shape| {
            if let egui::Shape::Rect(rect) = shape {
                if rect.fill == rule
                    && (rect.rect.top() - foot.top()).abs() < 0.5
                    && (rect.rect.height() - 1.0).abs() < 0.5
                    && (rect.rect.width() - foot.width()).abs() < 1.0
                {
                    found = true;
                }
            }
        });
        found
    }

    fn strip_ground(shapes: &[egui::epaint::ClippedShape], foot: &egui::Rect) -> (u8, u8) {
        let mut high = 0u8;
        let mut low = 255u8;
        visit_shapes(shapes, &mut |shape| {
            if let egui::Shape::Rect(rect) = shape {
                if rect.fill.a() > 0
                    && rect.rect.top() > foot.top() + 0.5
                    && rect.rect.bottom() <= foot.bottom() + 0.5
                    && rect.rect.height() < 2.0
                {
                    high = high.max(rect.fill.r());
                    low = low.min(rect.fill.r());
                }
            }
        });
        (high, low)
    }

    fn visit_shapes(shapes: &[egui::epaint::ClippedShape], visit: &mut dyn FnMut(&egui::Shape)) {
        fn walk(shape: &egui::Shape, visit: &mut dyn FnMut(&egui::Shape)) {
            match shape {
                egui::Shape::Vec(list) => {
                    for child in list {
                        walk(child, visit);
                    }
                }
                other => visit(other),
            }
        }
        for clipped in shapes {
            walk(&clipped.shape, visit);
        }
    }

    fn strip_letters(shapes: &[egui::epaint::ClippedShape], word: &str) -> (f32, egui::Color32, egui::Pos2) {
        fn walk(
            shape: &egui::Shape,
            word: &str,
            found: &mut Option<(f32, egui::Color32, egui::Pos2)>,
        ) {
            match shape {
                egui::Shape::Text(text) if text.galley.text() == word => {
                    let section = text
                        .galley
                        .job
                        .sections
                        .first()
                        .expect("section");
                    *found = Some((
                        section.format.font_id.size,
                        section.format.color,
                        text.pos,
                    ));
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
        found.expect("strip letters")
    }

    fn strip_letters_missing(shapes: &[egui::epaint::ClippedShape], needle: &str) -> bool {
        fn walk(shape: &egui::Shape, needle: &str) -> bool {
            match shape {
                egui::Shape::Text(text) if text.galley.text().contains(needle) => false,
                egui::Shape::Vec(list) => list.iter().all(|child| walk(child, needle)),
                _ => true,
            }
        }
        shapes.iter().all(|clipped| walk(&clipped.shape, needle))
    }

    #[test]
    fn the_inspector_apple_bar_stays_on_the_window_right() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        for n in 0..80 {
            desk.model.add_intent(&format!("i{n}"));
        }
        let paint = |desk: &mut GraphDesk| {
            let mut output = ctx.run_ui(
                egui::RawInput {
                    screen_rect: Some(egui::Rect::from_min_size(
                        egui::Pos2::ZERO,
                        egui::vec2(1100.0, 700.0),
                    )),
                    ..Default::default()
                },
                |ctx| {
                    egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
                },
            );
            output.textures_delta.clear();
        };
        paint(&mut desk);
        let north = desk.bar_rect.expect("north");
        let first = desk.inspector.scroll.expect("scroll");
        assert!(
            (first.right() - north.right()).abs() < 2.0,
            "scroll {:?} north {:?}",
            first,
            north
        );
        assert!(first.width() > 80.0, "viewport shrank to the labels: {first:?}");
        let left = first.left();
        desk.divider.recall(400);
        paint(&mut desk);
        let north = desk.bar_rect.expect("north");
        let wider = desk.inspector.scroll.expect("scroll");
        assert!(
            (wider.right() - north.right()).abs() < 2.0,
            "wider {:?} north {:?}",
            wider,
            north
        );
        assert!(
            (wider.right() - first.right()).abs() < 2.0,
            "right moved from {} to {}",
            first.right(),
            wider.right()
        );
        assert!(wider.left() < left - 20.0, "left stayed {left} then {}", wider.left());
    }

    #[test]
    fn the_canvas_grows_with_seats_and_does_not_shrink() {
        let mut model = GraphModel::new("talk");
        model.add_intent("house");
        let mut picture = GraphPicture::default();
        picture.fit_canvas(&model, &[], egui::vec2(400.0, 300.0));
        let floor = picture.canvas_wide;
        let floor_high = picture.canvas_high;
        let far = vec![Seat {
            id: "house".into(),
            x: 900,
            y: 700,
        }];
        picture.fit_canvas(&model, &far, egui::vec2(400.0, 300.0));
        assert!(picture.canvas_wide > floor);
        assert!(picture.canvas_high > floor_high);
        let grown = picture.canvas_wide;
        picture.fit_canvas(&model, &[], egui::vec2(400.0, 300.0));
        assert!(picture.canvas_wide >= grown);
    }

    fn walk_shapes(shape: &egui::Shape, visit: &mut dyn FnMut(&egui::Shape)) {
        match shape {
            egui::Shape::Vec(list) => {
                for child in list {
                    walk_shapes(child, visit);
                }
            }
            other => visit(other),
        }
    }

    #[test]
    fn the_canvas_frame_is_the_java_orange() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1400.0, 900.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        assert!(desk.view.x > 640.0, "view {}", desk.view.x);
        assert!(
            desk.picture.canvas_wide as f32 + 1.0 >= desk.view.x,
            "canvas {} view {}",
            desk.picture.canvas_wide,
            desk.view.x
        );
        assert!(
            desk.picture.canvas_high as f32 + 1.0 >= desk.view.y,
            "canvas {} view {}",
            desk.picture.canvas_high,
            desk.view.y
        );
        let ink = crate::graph::picture::rgb(crate::graph::picture::FRAME);
        let radius = egui::CornerRadius::same(crate::graph::picture::FRAME_RADIUS);
        let mut seen = false;
        for clipped in &shapes {
            let clip = clipped.clip_rect;
            walk_shapes(&clipped.shape, &mut |shape| {
                if let egui::Shape::Rect(rect) = shape {
                    if rect.stroke.color == ink
                        && (rect.stroke.width - 1.0).abs() < 0.01
                        && rect.corner_radius == radius
                        && clip.width() > rect.rect.width() + 4.0
                        && clip.contains_rect(rect.rect)
                    {
                        seen = true;
                    }
                }
            });
        }
        assert!(seen, "the orange frame was clipped off the canvas");
    }

    fn orange_frames(shapes: &[egui::epaint::ClippedShape]) -> Vec<egui::Rect> {
        let ink = crate::graph::picture::rgb(crate::graph::picture::FRAME);
        let radius = egui::CornerRadius::same(crate::graph::picture::FRAME_RADIUS);
        let mut found = Vec::new();
        for clipped in shapes {
            walk_shapes(&clipped.shape, &mut |shape| {
                if let egui::Shape::Rect(rect) = shape {
                    if rect.stroke.color == ink
                        && (rect.stroke.width - 1.0).abs() < 0.01
                        && rect.corner_radius == radius
                    {
                        found.push(rect.rect);
                    }
                }
            });
        }
        found
    }

    #[test]
    fn the_orange_frame_is_the_viewport() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.picture.grown_wide = 3200;
        desk.picture.grown_high = 2400;
        desk.picture.canvas_wide = 3200;
        desk.picture.canvas_high = 2400;
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let port = desk.picture_rect.expect("picture");
        assert!(
            desk.picture.canvas_wide as f32 > port.width() + 40.0,
            "canvas {} portal {}",
            desk.picture.canvas_wide,
            port.width()
        );
        let frames = orange_frames(&shapes);
        assert_eq!(frames.len(), 1, "frames {frames:?}");
        let expect = egui::Rect::from_min_max(
            port.min + egui::vec2(1.0, 1.0),
            port.max - egui::vec2(2.0, 2.0),
        );
        assert!(
            (frames[0].min - expect.min).length() < 1.5,
            "frame {:?} portal {:?}",
            frames[0],
            expect
        );
        assert!((frames[0].max - expect.max).length() < 1.5);
        assert!(frames[0].width() + 20.0 < desk.picture.canvas_wide as f32);
        let held = frames[0];
        desk.follow_scroll = Some(egui::vec2(180.0, 90.0));
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(desk.picture_offset.x > 40.0, "offset {:?}", desk.picture_offset);
        let frames = orange_frames(&shapes);
        assert_eq!(frames.len(), 1, "scrolled frames {frames:?}");
        assert!((frames[0].min - held.min).length() < 1.5, "scroll moved the frame");
        assert!((frames[0].max - held.max).length() < 1.5, "scroll resized the frame");
        desk.picture.grown_wide = 4800;
        desk.picture.grown_high = 3600;
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(desk.picture.canvas_wide >= 4800, "canvas {}", desk.picture.canvas_wide);
        let frames = orange_frames(&shapes);
        assert_eq!(frames.len(), 1, "grown frames {frames:?}");
        assert!((frames[0].min - held.min).length() < 1.5, "canvas growth moved the frame");
        assert!((frames[0].max - held.max).length() < 1.5, "canvas growth resized the frame");
        let port = desk.picture_rect.expect("picture");
        let expect = egui::Rect::from_min_max(
            port.min + egui::vec2(1.0, 1.0),
            port.max - egui::vec2(2.0, 2.0),
        );
        assert!((frames[0].min - expect.min).length() < 1.5);
        assert!((frames[0].max - expect.max).length() < 1.5);
    }

    fn field_cover(shapes: &[egui::epaint::ClippedShape]) -> Vec<egui::Rect> {
        let field = crate::graph::picture::rgb(crate::graph::picture::FIELD);
        let mut found = Vec::new();
        for clipped in shapes {
            walk_shapes(&clipped.shape, &mut |shape| {
                if let egui::Shape::Rect(rect) = shape {
                    if rect.fill == field && rect.rect.width() > 40.0 && rect.rect.height() > 40.0 {
                        let visible = rect.rect.intersect(clipped.clip_rect);
                        if visible.width() > 1.0 && visible.height() > 1.0 {
                            found.push(visible);
                        }
                    }
                }
            });
        }
        found
    }

    /// A quiet Load paints the whole picture portal.
    /// A saved offset does not leave half the portal black.
    #[test]
    fn a_quiet_load_paints_the_viewport() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.begin_quiet_load(false);
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), egui::vec2(1600.0, 1000.0));
        let port = desk.picture_rect.expect("picture");
        assert!(port.width() > 640.0, "portal {}", port.width());
        assert!(
            desk.picture.canvas_wide as f32 + 1.0 >= port.width(),
            "canvas {} portal {}",
            desk.picture.canvas_wide,
            port.width()
        );
        assert!(
            desk.picture.canvas_high as f32 + 1.0 >= port.height(),
            "canvas {} portal {}",
            desk.picture.canvas_high,
            port.height()
        );
        let cover = field_cover(&shapes);
        let need = port.shrink(12.0);
        assert!(
            cover.iter().any(|rect| rect.contains_rect(need)),
            "field {cover:?} does not cover {need:?} canvas {}x{}",
            desk.picture.canvas_wide,
            desk.picture.canvas_high
        );

        let seated = egui::vec2(port.width() * 0.5, 40.0);
        desk.place_view(seated);
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), egui::vec2(1600.0, 1000.0));
        let port = desk.picture_rect.expect("picture");
        let cover = field_cover(&shapes);
        let need = port.shrink(12.0);
        assert!(
            desk.picture_offset.x > port.width() * 0.4,
            "saved offset dropped to {:?} portal {}",
            desk.picture_offset,
            port.width()
        );
        assert!(
            cover.iter().any(|rect| rect.contains_rect(need)),
            "offset {:?} field {cover:?} portal {need:?} canvas {}x{}",
            desk.picture_offset,
            desk.picture.canvas_wide,
            desk.picture.canvas_high
        );
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), egui::vec2(1600.0, 1000.0));
        let port = desk.picture_rect.expect("picture");
        let cover = field_cover(&shapes);
        let need = port.shrink(12.0);
        assert!(
            desk.picture_offset.x > port.width() * 0.4,
            "next frame dropped the offset {:?}",
            desk.picture_offset
        );
        assert!(
            cover.iter().any(|rect| rect.contains_rect(need)),
            "next frame field {cover:?} portal {need:?} canvas {}x{}",
            desk.picture.canvas_wide,
            desk.picture.canvas_high
        );
    }

    #[test]
    fn reset_layout_uses_the_selected_layout() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.press("LAYERED");
        let fresh = desk.seats.clone();
        assert_eq!(desk.strip.page, 11);
        crate::graph::layout::nudge(&mut desk.seats, "house", 40, 0);
        desk.picture.pan_x = 30;
        desk.picture.shift_y = 48;
        desk.press("RESET LAYOUT");
        assert_eq!(desk.seats, fresh);
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        assert_eq!(desk.picture.shift_x, 0);
        assert_eq!(desk.picture.shift_y, 0);
        assert_eq!(desk.strip.page, 11);
        assert!(desk.home_scroll);
    }

    #[test]
    fn the_moved_node_returns_and_only_reset_or_load_lays_again() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.press("FORCE");
        let fresh = xy(&desk, "house");
        crate::graph::layout::nudge(&mut desk.seats, "house", 180, 40);
        desk.seat_dirty = true;
        desk.settle_drag();
        let moved = xy(&desk, "house");
        assert_ne!(moved, fresh);
        assert!(desk.take_save_ask());
        desk.press("LAYERED");
        desk.press("FORCE");
        assert_eq!(xy(&desk, "house"), moved);
        desk.reseat();
        assert_eq!(xy(&desk, "house"), moved, "a later frame laid the moved node again");
        let rows = vec![(
            "FORCE".to_string(),
            "house".to_string(),
            moved.0,
            moved.1,
        ), (
            "FORCE".to_string(),
            "bird".to_string(),
            xy(&desk, "bird").0,
            xy(&desk, "bird").1,
        )];
        let mut again = GraphDesk::default();
        again.model.add_intent("house");
        again.model.add_intent("bird");
        again.adopt_kind("FORCE");
        again.absorb_seats(&rows);
        again.reseat();
        assert_eq!(xy(&again, "house"), moved, "a restart laid the moved node again");
        desk.press("RESET LAYOUT");
        assert_eq!(xy(&desk, "house"), fresh);
        assert!(desk.take_save_ask());
        desk.press("FORCE");
        assert_eq!(xy(&desk, "house"), fresh, "the layout button laid the reset seats again");
        crate::graph::layout::nudge(&mut desk.seats, "house", 180, 40);
        desk.seat_dirty = true;
        desk.settle_drag();
        assert_eq!(xy(&desk, "house"), moved);
        desk.begin_load();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.reseat();
        assert_eq!(xy(&desk, "house"), fresh, "load left the moved seat");
        desk.finish_load();
        desk.reseat();
        assert_eq!(xy(&desk, "house"), fresh);
        assert!(desk.take_save_ask());
    }

    #[test]
    fn bb2_sits_under_bb1() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.strip.tools_open = true;
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1100.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
            },
        );
        output.textures_delta.clear();
        let bb1 = desk.strip.bb1_rect.expect("bb1");
        let bb2 = desk.strip.bb2_rect.expect("bb2");
        assert!(bb2.top() >= bb1.bottom() - 1.0, "bb2 {bb2:?} bb1 {bb1:?}");
        assert!(bb2.left() <= bb1.left() + 4.0, "bb2 smashed right of bb1");
        assert!(bb2.right() <= bb1.right() + 8.0);
        let bar = desk.bar_rect.expect("bar");
        assert!(
            bb2.bottom() <= bar.bottom() + 1.0,
            "bb2 {bb2:?} escapes the bar {bar:?}"
        );
    }

    fn show_quiet(
        ctx: &egui::Context,
        desk: &mut GraphDesk,
        events: Vec<egui::Event>,
    ) -> Vec<egui::epaint::ClippedShape> {
        show_sized(ctx, desk, events, egui::vec2(1100.0, 700.0))
    }

    fn show_sized(
        ctx: &egui::Context,
        desk: &mut GraphDesk,
        events: Vec<egui::Event>,
        size: egui::Vec2,
    ) -> Vec<egui::epaint::ClippedShape> {
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(egui::Pos2::ZERO, size)),
                events,
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
            },
        );
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        shapes
    }

    fn text_spots(shapes: &[egui::epaint::ClippedShape], word: &str) -> Vec<egui::Pos2> {
        fn walk(shape: &egui::Shape, word: &str, found: &mut Vec<egui::Pos2>) {
            match shape {
                egui::Shape::Text(text) if text.galley.text() == word => {
                    found.push(text.pos);
                }
                egui::Shape::Vec(list) => {
                    for child in list {
                        walk(child, word, found);
                    }
                }
                _ => {}
            }
        }
        let mut found = Vec::new();
        for clipped in shapes {
            walk(&clipped.shape, word, &mut found);
        }
        found
    }

    #[test]
    fn a_drag_up_off_the_frame_keeps_the_node_in_view() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.seats = vec![crate::graph::layout::Seat {
            id: "house".into(),
            x: 0,
            y: 0,
        }];
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let names = text_spots(&shapes, "house");
        let port = desk.picture_rect.expect("picture");
        let name = names
            .iter()
            .copied()
            .filter(|pos| port.contains(*pos))
            .min_by(|left, right| left.x.total_cmp(&right.x))
            .or_else(|| {
                names
                    .iter()
                    .copied()
                    .min_by(|left, right| left.x.total_cmp(&right.x))
            })
            .expect("house letter");
        let scale = crate::graph::picture::scale_of(desk.picture.zoom);
        // The letter sits 8 layout units right and 8 up from the glyph center.
        let node = name + egui::vec2(-8.0 * scale, 8.0 * scale);
        assert!(
            port.contains(node),
            "start {node:?} letter {name:?} letters {names:?} port {port:?} offset {:?}",
            desk.picture_offset
        );
        show_quiet(&ctx, &mut desk, vec![egui::Event::PointerMoved(node)]);
        show_quiet(
            &ctx,
            &mut desk,
            vec![egui::Event::PointerButton {
                pos: node,
                button: egui::PointerButton::Primary,
                pressed: true,
                modifiers: egui::Modifiers::default(),
            }],
        );
        let mut at = node;
        // The first moves stay on the glyph so the press still hits, and they clear the drag threshold.
        at.y -= 4.0;
        show_quiet(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)]);
        at.y -= 4.0;
        show_quiet(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)]);
        for _ in 0..18 {
            at.y -= 24.0;
            show_quiet(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)]);
        }
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let port = desk.picture_rect.expect("picture");
        let seat = desk.seats.iter().find(|seat| seat.id == "house").expect("house");
        assert!(seat.y < -200, "the drag did not climb, seat {}", seat.y);
        let names = text_spots(&shapes, "house");
        let name = names
            .iter()
            .copied()
            .filter(|pos| port.contains(*pos))
            .min_by(|left, right| left.x.total_cmp(&right.x))
            .expect("house letter after the drag");
        let seen = name + egui::vec2(-8.0 * scale, 8.0 * scale);
        assert!(
            seen.y >= port.min.y - 1.0 && seen.y < port.max.y,
            "node {seen:?} stayed off frame {port:?} offset {:?} shift {} high {} seat {}",
            desk.picture_offset,
            desk.picture.shift_y,
            desk.picture.canvas_high,
            seat.y
        );
        let spot = desk.picture.screen_spot(seat.x, seat.y);
        assert!(
            spot.1 >= 0.0 && (spot.1 as i32) < desk.picture.canvas_high,
            "virtual {} high {}",
            spot.1,
            desk.picture.canvas_high
        );
        assert!(desk.picture.shift_y > 0, "shift {}", desk.picture.shift_y);
    }

    fn xy(desk: &GraphDesk, id: &str) -> (i32, i32) {
        let seat = desk.seats.iter().find(|seat| seat.id == id).expect(id);
        (seat.x, seat.y)
    }

    fn lone_house() -> GraphDesk {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.seats = vec![crate::graph::layout::Seat {
            id: "house".into(),
            x: 0,
            y: 0,
        }];
        desk
    }

    fn press_drag_sized(
        ctx: &egui::Context,
        desk: &mut GraphDesk,
        from: egui::Pos2,
        to: egui::Pos2,
        size: egui::Vec2,
    ) {
        show_sized(ctx, desk, vec![egui::Event::PointerMoved(from)], size);
        show_sized(
            ctx,
            desk,
            vec![egui::Event::PointerButton {
                pos: from,
                button: egui::PointerButton::Primary,
                pressed: true,
                modifiers: egui::Modifiers::NONE,
            }],
            size,
        );
        show_sized(ctx, desk, vec![egui::Event::PointerMoved(to)], size);
    }

    fn release_sized(ctx: &egui::Context, desk: &mut GraphDesk, at: egui::Pos2, size: egui::Vec2) {
        show_sized(ctx, desk, vec![pointer_button(at, false)], size);
        desk.picture.stop_coast();
    }

    /// One intent. The virtual canvas may be larger than the view, or the same size.
    /// The node follows the pointer. The canvas grows when the node reaches the edge.
    #[test]
    fn a_lone_intent_follows_the_drag() {
        let ctx = egui::Context::default();
        let mut desk = lone_house();
        desk.picture.grown_wide = 1800;
        desk.picture.grown_high = 1400;
        let wide = egui::vec2(1100.0, 700.0);
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), wide);
        assert!(
            desk.picture.canvas_wide as f32 > desk.view.x + 40.0,
            "canvas {} view {}",
            desk.picture.canvas_wide,
            desk.view.x
        );
        let start = house_center(&desk, &shapes);
        let pull = egui::vec2(64.0, 28.0);
        press_drag_sized(&ctx, &mut desk, start, start + pull, wide);
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), wide);
        let moved = house_center(&desk, &shapes);
        let delta = moved - start;
        assert!(
            delta.x > 24.0 && delta.y > 8.0,
            "the lone node stayed on a large canvas, delta {delta:?} offset {:?} seat {:?} canvas {}x{}",
            desk.picture_offset,
            seat_at(&desk, "house"),
            desk.picture.canvas_wide,
            desk.picture.canvas_high
        );
        release_sized(&ctx, &mut desk, start + pull, wide);

        let ctx = egui::Context::default();
        let mut desk = lone_house();
        let fitted = egui::vec2(1400.0, 900.0);
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), fitted);
        assert!(
            desk.picture.canvas_wide as f32 <= desk.view.x + 1.0,
            "fitted canvas {} view {}",
            desk.picture.canvas_wide,
            desk.view.x
        );
        let start = house_center(&desk, &shapes);
        press_drag_sized(&ctx, &mut desk, start, start + pull, fitted);
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), fitted);
        let moved = house_center(&desk, &shapes);
        let delta = moved - start;
        assert!(
            delta.x > 24.0 && delta.y > 8.0,
            "the lone node stayed when the canvas matched the view, delta {delta:?} offset {:?}",
            desk.picture_offset
        );
        release_sized(&ctx, &mut desk, start + pull, fitted);

        let ctx = egui::Context::default();
        let mut desk = lone_house();
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), fitted);
        let floor_w = desk.picture.canvas_wide;
        let floor_h = desk.picture.canvas_high;
        let mut at = house_center(&desk, &shapes);
        show_sized(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)], fitted);
        show_sized(
            &ctx,
            &mut desk,
            vec![egui::Event::PointerButton {
                pos: at,
                button: egui::PointerButton::Primary,
                pressed: true,
                modifiers: egui::Modifiers::NONE,
            }],
            fitted,
        );
        for _ in 0..28 {
            at.x += 48.0;
            at.y += 36.0;
            show_sized(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)], fitted);
        }
        let _ = show_sized(&ctx, &mut desk, Vec::new(), fitted);
        assert!(
            desk.picture.canvas_wide > floor_w && desk.picture.canvas_high > floor_h,
            "canvas stayed {}x{} from {floor_w}x{floor_h}",
            desk.picture.canvas_wide,
            desk.picture.canvas_high
        );
        let port = desk.picture_rect.expect("picture");
        let (hx, hy) = seat_at(&desk, "house");
        let (sx, sy) = desk.picture.screen_spot(hx, hy);
        let seen = port.min + egui::vec2(sx - desk.picture_offset.x, sy - desk.picture_offset.y);
        assert!(
            seen.x > port.min.x && seen.x < port.max.x && seen.y > port.min.y && seen.y < port.max.y,
            "node {seen:?} left the view {port:?} offset {:?} canvas {}x{}",
            desk.picture_offset,
            desk.picture.canvas_wide,
            desk.picture.canvas_high
        );
        release_sized(&ctx, &mut desk, at, fitted);

        let mut desk = lone_house();
        desk.view = egui::vec2(200.0, 140.0);
        desk.picture.fit_canvas(&desk.model, &desk.seats, desk.view);
        let floor_w = desk.picture.canvas_wide;
        let floor_h = desk.picture.canvas_high;
        assert!(
            floor_w as f32 > desk.view.x + 8.0 && floor_h as f32 > desk.view.y + 8.0,
            "floor {floor_w}x{floor_h} view {:?}",
            desk.view
        );
        let (x0, y0) = desk.picture.screen_spot(0, 0);
        desk.take_stroke(crate::graph::picture::Stroke {
            select: None,
            more: false,
            focus: false,
            menu: None,
            place: None,
            nudge: Some(("house".into(), 40, 16)),
            pan: None,
        });
        let (hx, hy) = seat_at(&desk, "house");
        let (x1, y1) = desk.picture.screen_spot(hx, hy);
        let offset = desk.follow_scroll.expect("scroll");
        let visual_x = (x1 - offset.x) - x0;
        let visual_y = (y1 - offset.y) - y0;
        assert!(
            visual_x > 12.0 && visual_y > 4.0 && offset.x.abs() < 1.0 && offset.y.abs() < 1.0,
            "a short drag on the floor canvas scrolled instead, visual ({visual_x}, {visual_y}) offset {offset:?}"
        );
        for _ in 0..24 {
            desk.take_stroke(crate::graph::picture::Stroke {
                select: None,
                more: false,
                focus: false,
                menu: None,
                place: None,
                nudge: Some(("house".into(), 64, 48)),
                pan: None,
            });
        }
        assert!(
            desk.picture.canvas_wide > floor_w && desk.picture.canvas_high > floor_h,
            "floor canvas stayed {}x{} from {floor_w}x{floor_h}",
            desk.picture.canvas_wide,
            desk.picture.canvas_high
        );
        let (hx, hy) = seat_at(&desk, "house");
        let (sx, sy) = desk.picture.screen_spot(hx, hy);
        let offset = desk.follow_scroll.expect("grown scroll");
        let screen_x = sx - offset.x;
        let screen_y = sy - offset.y;
        assert!(
            screen_x > 4.0 && screen_x < desk.view.x - 2.0 && screen_y > 4.0 && screen_y < desk.view.y - 2.0,
            "node left the small view ({screen_x}, {screen_y}) view {:?} offset {offset:?}",
            desk.view
        );
    }

    fn house_center(desk: &GraphDesk, shapes: &[egui::epaint::ClippedShape]) -> egui::Pos2 {
        let port = desk.picture_rect.expect("picture");
        let names = text_spots(shapes, "house");
        let name = names
            .iter()
            .copied()
            .filter(|pos| port.contains(*pos))
            .min_by(|left, right| left.x.total_cmp(&right.x))
            .expect("house letter");
        let scale = crate::graph::picture::scale_of(desk.picture.zoom);
        name + egui::vec2(-8.0 * scale, 8.0 * scale)
    }

    fn pointer_button(pos: egui::Pos2, pressed: bool) -> egui::Event {
        egui::Event::PointerButton {
            pos,
            button: egui::PointerButton::Primary,
            pressed,
            modifiers: egui::Modifiers::default(),
        }
    }

    /// Ctrl and command together. The picture treats either key as the canvas hold.
    fn canvas_key() -> egui::Modifiers {
        egui::Modifiers {
            ctrl: true,
            command: true,
            ..egui::Modifiers::default()
        }
    }

    /// Press at `from` and move once to `to` while the button stays down.
    fn press_drag(ctx: &egui::Context, desk: &mut GraphDesk, from: egui::Pos2, to: egui::Pos2) {
        press_drag_key(ctx, desk, from, to, egui::Modifiers::NONE);
    }

    /// The press frame carries `key`. egui keeps modifiers from `ModifiersChanged`, not from the button.
    fn press_drag_key(
        ctx: &egui::Context,
        desk: &mut GraphDesk,
        from: egui::Pos2,
        to: egui::Pos2,
        key: egui::Modifiers,
    ) {
        show_quiet(ctx, desk, vec![egui::Event::PointerMoved(from)]);
        show_quiet(
            ctx,
            desk,
            vec![
                egui::Event::ModifiersChanged(key),
                egui::Event::PointerButton {
                    pos: from,
                    button: egui::PointerButton::Primary,
                    pressed: true,
                    modifiers: key,
                },
            ],
        );
        show_quiet(ctx, desk, vec![egui::Event::PointerMoved(to)]);
    }

    fn release_at(ctx: &egui::Context, desk: &mut GraphDesk, at: egui::Pos2) {
        show_quiet(ctx, desk, vec![pointer_button(at, false)]);
        desk.picture.stop_coast();
    }

    #[test]
    fn a_press_on_an_intent_drags_that_node() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "home");
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "home".into(),
                x: 40,
                y: 30,
            },
        ];
        assert!(desk.picked.is_empty());
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let center = house_center(&desk, &shapes);
        press_drag(&ctx, &mut desk, center, center + egui::vec2(80.0, 0.0));
        let (hx, hy) = seat_at(&desk, "house");
        let (mx, my) = seat_at(&desk, "home");
        assert!(hx >= 40, "the glyph press panned, house {hx}");
        assert_eq!(hy, 0);
        assert_eq!((mx, my), (40 + hx, 30));
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        release_at(&ctx, &mut desk, center + egui::vec2(80.0, 0.0));

        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "home".into(),
                x: 40,
                y: 30,
            },
        ];
        desk.picture.pan_x = 0;
        desk.picture.pan_y = 0;
        desk.picked.clear();
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let center = house_center(&desk, &shapes);
        let scale = crate::graph::picture::scale_of(desk.picture.zoom);
        let on_name = center + egui::vec2(24.0 * scale + 8.0, -4.0 * scale);
        press_drag(&ctx, &mut desk, on_name, on_name + egui::vec2(60.0, 0.0));
        let (hx, hy) = seat_at(&desk, "house");
        let (mx, my) = seat_at(&desk, "home");
        assert!(hx >= 30, "the name press panned, house {hx}");
        assert_eq!(hy, 0);
        assert_eq!((mx, my), (40 + hx, 30));
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        release_at(&ctx, &mut desk, on_name + egui::vec2(60.0, 0.0));

        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "home".into(),
                x: 40,
                y: 30,
            },
        ];
        desk.picture.pan_x = 0;
        desk.picture.pan_y = 0;
        desk.picked.clear();
        let _shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let port = desk.picture_rect.expect("picture");
        let empty = egui::pos2(port.max.x - 24.0, port.max.y - 24.0);
        assert!(port.contains(empty), "empty {empty:?} port {port:?}");
        press_drag(&ctx, &mut desk, empty, empty + egui::vec2(50.0, 0.0));
        assert_eq!(seat_at(&desk, "house"), (0, 0));
        assert_eq!(seat_at(&desk, "home"), (40, 30));
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        release_at(&ctx, &mut desk, empty + egui::vec2(50.0, 0.0));
    }

    #[test]
    fn an_inspector_click_centers_that_intent() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "bird".into(),
                x: 1600,
                y: 800,
            },
        ];
        desk.picture.grown_wide = 3200;
        desk.picture.grown_high = 2400;
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        desk.follow_scroll = Some(egui::vec2(120.0, 80.0));
        let _shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let zoom = desk.picture.zoom;
        let house_seat = seat_at(&desk, "house");
        let bird_seat = seat_at(&desk, "bird");
        let pan = (desk.picture.pan_x, desk.picture.pan_y);
        let seat = desk.seats.iter().find(|seat| seat.id == "bird").expect("bird");
        let (sx, sy) = desk.picture.screen_spot(seat.x, seat.y);
        let before_x = sx - desk.picture_offset.x - desk.view.x * 0.5;
        let before_y = sy - desk.picture_offset.y - desk.view.y * 0.5;
        assert!(
            before_x.abs() > 40.0 || before_y.abs() > 40.0,
            "bird already sat at the center ({before_x}, {before_y})"
        );
        let row = desk
            .inspector
            .rows
            .iter()
            .find(|(name, _)| name == "bird")
            .map(|(_, rect)| *rect)
            .expect("inspector bird");
        let at = row.center();
        show_quiet(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)]);
        show_quiet(&ctx, &mut desk, vec![pointer_button(at, true)]);
        show_quiet(&ctx, &mut desk, vec![pointer_button(at, false)]);
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(desk.picked, vec!["bird".to_string()]);
        assert_eq!(desk.picture.zoom, zoom);
        assert_eq!(seat_at(&desk, "house"), house_seat);
        assert_eq!(seat_at(&desk, "bird"), bird_seat);
        assert_eq!((desk.picture.pan_x, desk.picture.pan_y), pan);
        let seat = desk.seats.iter().find(|seat| seat.id == "bird").expect("bird");
        let (sx, sy) = desk.picture.screen_spot(seat.x, seat.y);
        let cx = desk.picture_offset.x + desk.view.x * 0.5;
        let cy = desk.picture_offset.y + desk.view.y * 0.5;
        assert!(
            (sx - cx).abs() < 2.0 && (sy - cy).abs() < 2.0,
            "bird ({sx}, {sy}) left the view center ({cx}, {cy}) offset {:?} view {:?}",
            desk.picture_offset,
            desk.view
        );
    }

    fn port_word(shapes: &[egui::epaint::ClippedShape], desk: &GraphDesk, word: &str) -> egui::Pos2 {
        let port = desk.picture_rect.expect("picture");
        text_spots(shapes, word)
            .into_iter()
            .filter(|pos| port.contains(*pos))
            .min_by(|left, right| left.x.total_cmp(&right.x))
            .unwrap_or_else(|| panic!("{word} left the picture"))
    }

    #[test]
    fn an_unpainted_pixel_drags_the_graph() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "home");
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "home".into(),
                x: 40,
                y: 30,
            },
        ];
        desk.picture.grown_wide = 2400;
        desk.picture.grown_high = 1800;
        let _shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let port = desk.picture_rect.expect("picture");
        let empty = port.center() + egui::vec2(120.0, 80.0);
        assert!(port.contains(empty), "empty {empty:?} port {port:?}");
        let pull = egui::vec2(-90.0, -50.0);
        let offset_before = desk.picture_offset;
        press_drag(&ctx, &mut desk, empty, empty + pull);
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(seat_at(&desk, "house"), (0, 0));
        assert_eq!(seat_at(&desk, "home"), (40, 30));
        assert_eq!(desk.picture_offset, offset_before, "a plain press panned");
        release_at(&ctx, &mut desk, empty + pull);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let house_before = port_word(&shapes, &desk, "house");
        let home_before = port_word(&shapes, &desk, "home");
        press_drag_key(&ctx, &mut desk, empty, empty + pull, canvas_key());
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let house_after = port_word(&shapes, &desk, "house");
        let home_after = port_word(&shapes, &desk, "home");
        let house_delta = house_after - house_before;
        let home_delta = home_after - home_before;
        assert!(
            (house_delta.x - home_delta.x).abs() < 1.0 && (house_delta.y - home_delta.y).abs() < 1.0,
            "the seats parted house {house_delta:?} home {home_delta:?}"
        );
        assert!(
            house_delta.x < -40.0 && house_delta.y < -20.0,
            "the graph did not follow the pointer {house_delta:?} offset {:?}",
            desk.picture_offset
        );
        assert_eq!(seat_at(&desk, "house"), (0, 0));
        assert_eq!(seat_at(&desk, "home"), (40, 30));
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        release_at(&ctx, &mut desk, empty + pull);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let on_glyph = house_center(&desk, &shapes);
        let held = desk.seats.clone();
        let offset_held = desk.picture_offset;
        let shove = egui::vec2(-36.0, -16.0);
        press_drag_key(&ctx, &mut desk, on_glyph, on_glyph + shove, canvas_key());
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(desk.seats, held, "a ctrl drag on the glyph moved the node");
        assert!(
            (desk.picture_offset.x - offset_held.x).abs() > 10.0
                || (desk.picture_offset.y - offset_held.y).abs() > 8.0,
            "a ctrl drag on the glyph did not pan, offset {:?} was {offset_held:?}",
            desk.picture_offset
        );
        release_at(&ctx, &mut desk, on_glyph + shove);
    }

    fn letter_end(shapes: &[egui::epaint::ClippedShape], desk: &GraphDesk, word: &str) -> egui::Pos2 {
        let port = desk.picture_rect.expect("picture");
        fn walk(shape: &egui::Shape, word: &str, port: egui::Rect, found: &mut Option<egui::Pos2>) {
            match shape {
                egui::Shape::Text(text) if text.galley.text() == word && port.contains(text.pos) => {
                    let end = text.pos
                        + egui::vec2(
                            (text.galley.rect.right() - 1.0).max(1.0),
                            text.galley.rect.height() * 0.5,
                        );
                    *found = Some(end);
                }
                egui::Shape::Vec(list) => {
                    for child in list {
                        walk(child, word, port, found);
                    }
                }
                _ => {}
            }
        }
        let mut found = None;
        for clipped in shapes {
            walk(&clipped.shape, word, port, &mut found);
        }
        found.unwrap_or_else(|| panic!("{word} letters left the picture"))
    }

    fn edge_mid(shapes: &[egui::epaint::ClippedShape], desk: &GraphDesk) -> egui::Pos2 {
        let port = desk.picture_rect.expect("picture");
        fn walk(shape: &egui::Shape, port: egui::Rect, found: &mut Option<(egui::Pos2, f32)>) {
            match shape {
                egui::Shape::LineSegment { points, .. } => {
                    let mid = egui::pos2(
                        (points[0].x + points[1].x) * 0.5,
                        (points[0].y + points[1].y) * 0.5,
                    );
                    let span = points[0].distance(points[1]);
                    if port.contains(mid) && span > 40.0 && found.as_ref().is_none_or(|(_, prior)| span > *prior)
                    {
                        *found = Some((mid, span));
                    }
                }
                egui::Shape::Vec(list) => {
                    for child in list {
                        walk(child, port, found);
                    }
                }
                _ => {}
            }
        }
        let mut found = None;
        for clipped in shapes {
            walk(&clipped.shape, port, &mut found);
        }
        found.map(|(mid, _)| mid).expect("a painted edge")
    }

    fn restore_load_view(desk: &mut GraphDesk) {
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "home".into(),
                x: 40,
                y: 30,
            },
            crate::graph::layout::Seat {
                id: "bird".into(),
                x: 280,
                y: 0,
            },
        ];
        desk.picture.pan_x = 0;
        desk.picture.pan_y = 0;
        desk.picture.shift_x = 0;
        desk.picture.shift_y = 0;
        desk.picked.clear();
        desk.follow_scroll = Some(egui::vec2(80.0, 36.0));
    }

    /// A load grows the canvas past the view. The scroll is not zero.
    /// A press on a painted node pixel moves that node.
    /// A pixel with no mark stays until the press holds ctrl or command.
    #[test]
    fn a_node_drag_during_a_load_moves_that_node() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "home");
        desk.model.add_intent("bird");
        desk.model.add_edge("house", "supports", "bird");
        restore_load_view(&mut desk);
        desk.picture.grown_wide = 3200;
        desk.picture.grown_high = 1800;
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        desk.follow_scroll = Some(egui::vec2(80.0, 36.0));
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(
            desk.picture_offset.x > 40.0,
            "the load view did not scroll, offset {:?}",
            desk.picture_offset
        );
        let house_at = house_center(&desk, &shapes);
        let (hx, hy) = seat_at(&desk, "house");
        let (bx, by) = seat_at(&desk, "bird");
        let (mx, my) = seat_at(&desk, "home");
        press_drag(
            &ctx,
            &mut desk,
            house_at,
            house_at + egui::vec2(70.0, 16.0),
        );
        let (hx2, hy2) = seat_at(&desk, "house");
        let (mx2, my2) = seat_at(&desk, "home");
        let (bx2, by2) = seat_at(&desk, "bird");
        assert!(
            hx2 != hx || hy2 != hy,
            "the node press panned, house ({hx},{hy}) stayed, offset {:?} house_at {house_at:?}",
            desk.picture_offset
        );
        assert_eq!((mx2 - hx2, my2 - hy2), (mx - hx, my - hy));
        assert_eq!((bx2, by2), (bx, by));
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        release_at(&ctx, &mut desk, house_at + egui::vec2(70.0, 16.0));

        restore_load_view(&mut desk);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let letters = letter_end(&shapes, &desk, "home");
        let (hx, hy) = seat_at(&desk, "house");
        let (bx, by) = seat_at(&desk, "bird");
        let (mx, my) = seat_at(&desk, "home");
        press_drag(&ctx, &mut desk, letters, letters + egui::vec2(48.0, 10.0));
        let (mx2, my2) = seat_at(&desk, "home");
        assert!(
            mx2 != mx || my2 != my,
            "the meat letters panned, home ({mx},{my}) stayed, offset {:?} at {letters:?}",
            desk.picture_offset
        );
        assert_eq!(seat_at(&desk, "house"), (hx, hy));
        assert_eq!(seat_at(&desk, "bird"), (bx, by));
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        release_at(&ctx, &mut desk, letters + egui::vec2(48.0, 10.0));

        restore_load_view(&mut desk);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let on_edge = edge_mid(&shapes, &desk);
        let (hx, hy) = seat_at(&desk, "house");
        let (bx, by) = seat_at(&desk, "bird");
        let (mx, my) = seat_at(&desk, "home");
        press_drag(&ctx, &mut desk, on_edge, on_edge + egui::vec2(36.0, 12.0));
        let house_moved = seat_at(&desk, "house") != (hx, hy);
        let bird_moved = seat_at(&desk, "bird") != (bx, by);
        assert!(
            house_moved || bird_moved,
            "the edge panned, seats stayed, offset {:?} at {on_edge:?}",
            desk.picture_offset
        );
        assert!(
            !(house_moved && bird_moved),
            "the edge moved both ends"
        );
        if house_moved {
            let (hx2, hy2) = seat_at(&desk, "house");
            let (mx2, my2) = seat_at(&desk, "home");
            assert_eq!((mx2 - hx2, my2 - hy2), (mx - hx, my - hy));
            assert_eq!(seat_at(&desk, "bird"), (bx, by));
        } else {
            assert_eq!(seat_at(&desk, "house"), (hx, hy));
            assert_eq!(seat_at(&desk, "home"), (mx, my));
        }
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        release_at(&ctx, &mut desk, on_edge + egui::vec2(36.0, 12.0));

        let held = desk.seats.clone();
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        let offset_before = desk.picture_offset;
        let port = desk.picture_rect.expect("picture");
        let empty = egui::pos2(port.max.x - 18.0, port.max.y - 18.0);
        assert!(port.contains(empty), "empty {empty:?} port {port:?}");
        let pull = egui::vec2(-70.0, -28.0);
        press_drag(&ctx, &mut desk, empty, empty + pull);
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(desk.seats, held, "an unmarked pixel moved a node");
        assert_eq!(
            desk.picture_offset, offset_before,
            "a plain unmarked pixel panned"
        );
        release_at(&ctx, &mut desk, empty + pull);
        press_drag_key(&ctx, &mut desk, empty, empty + pull, canvas_key());
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(desk.seats, held, "a ctrl drag moved a node");
        assert!(
            (desk.picture_offset.x - offset_before.x).abs() > 20.0
                || (desk.picture_offset.y - offset_before.y).abs() > 10.0,
            "a ctrl drag did not pan, offset {:?} was {offset_before:?}",
            desk.picture_offset
        );
        assert_eq!(desk.picture.pan_x, 0);
        assert_eq!(desk.picture.pan_y, 0);
        release_at(&ctx, &mut desk, empty + pull);
    }

    #[test]
    fn a_zoom_keeps_the_point_at_the_center_of_the_pane() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "bird".into(),
                x: 40,
                y: 20,
            },
        ];
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        let scale = crate::graph::picture::scale_of(desk.picture.zoom);
        let seat_x = (desk.view.x / (2.0 * scale) - 220.0).round() as i32;
        let seat_y = (desk.view.y / (2.0 * scale) - 160.0).round() as i32;
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: seat_x,
                y: seat_y,
            },
            crate::graph::layout::Seat {
                id: "bird".into(),
                x: seat_x + 40,
                y: seat_y + 20,
            },
        ];
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let port = desk.picture_rect.expect("picture");
        let house = port_word(&shapes, &desk, "house");
        let bird = port_word(&shapes, &desk, "bird");
        assert!(port.contains(house), "house {house:?} port {port:?}");
        assert!(port.contains(bird), "bird {bird:?} port {port:?}");
        let half_w = (desk.view.x as i32) / 2;
        let half_h = (desk.view.y as i32) / 2;
        let center_x = desk.picture_offset.x.round() as i32 + half_w;
        let center_y = desk.picture_offset.y.round() as i32 + half_h;
        let house_seat = seat_at(&desk, "house");
        let bird_seat = seat_at(&desk, "bird");
        desk.strip.zoom = 150;
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let port = desk.picture_rect.expect("picture");
        let half_w = (desk.view.x as i32) / 2;
        let half_h = (desk.view.y as i32) / 2;
        let ox = desk.picture_offset.x.round() as i32;
        let oy = desk.picture_offset.y.round() as i32;
        let zx = center_x * 150 / 100;
        let zy = center_y * 150 / 100;
        assert_eq!(half_w, zx - ox, "the center point left x offset {ox}");
        assert_eq!(half_h, zy - oy, "the center point left y offset {oy}");
        assert_eq!(seat_at(&desk, "house"), house_seat);
        assert_eq!(seat_at(&desk, "bird"), bird_seat);
        let house = port_word(&shapes, &desk, "house");
        let bird = port_word(&shapes, &desk, "bird");
        assert!(port.contains(house), "house left {house:?} {port:?}");
        assert!(port.contains(bird), "bird left {bird:?} {port:?}");
    }

    #[test]
    fn a_zoom_centers_the_graph_when_a_node_leaves() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "bird".into(),
                x: 16,
                y: 0,
            },
        ];
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        let scale = crate::graph::picture::scale_of(100);
        let seat_x = ((desk.view.x - 24.0) / scale - 220.0).round() as i32;
        let seat_y = (desk.view.y / (2.0 * scale) - 160.0).round() as i32;
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: seat_x,
                y: seat_y,
            },
            crate::graph::layout::Seat {
                id: "bird".into(),
                x: seat_x + 16,
                y: seat_y,
            },
        ];
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let port = desk.picture_rect.expect("picture");
        let house = port_word(&shapes, &desk, "house");
        assert!(
            port.contains(house),
            "start {house:?} port {port:?} seat {seat_x},{seat_y}"
        );
        let house_seat = seat_at(&desk, "house");
        let bird_seat = seat_at(&desk, "bird");
        let pan_x = desk.picture.pan_x;
        let pan_y = desk.picture.pan_y;
        desk.strip.zoom = 400;
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let _house = port_word(&shapes, &desk, "house");
        let _bird = port_word(&shapes, &desk, "bird");
        let (spot_x, spot_y) = desk.cluster_spot().expect("cluster");
        let scale = crate::graph::picture::scale_of(desk.picture.zoom);
        let mx = spot_x as f32 * scale;
        let my = spot_y as f32 * scale;
        let cx = desk.picture_offset.x + desk.view.x * 0.5;
        let cy = desk.picture_offset.y + desk.view.y * 0.5;
        assert!(
            (mx - cx).abs() < 3.0 && (my - cy).abs() < 3.0,
            "cluster {mx},{my} pane {cx},{cy} offset {:?} view {:?}",
            desk.picture_offset,
            desk.view
        );
        assert_eq!(seat_at(&desk, "house"), house_seat);
        assert_eq!(seat_at(&desk, "bird"), bird_seat);
        assert_eq!(desk.picture.pan_x, pan_x);
        assert_eq!(desk.picture.pan_y, pan_y);
    }

    fn show_desk(ctx: &egui::Context, desk: &mut GraphDesk, events: Vec<egui::Event>) {
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1100.0, 700.0),
                )),
                events,
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, true, "house bird"));
            },
        );
        output.textures_delta.clear();
    }

    #[test]
    fn a_click_on_reset_layout_homes_the_selected_layout() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.strip.tools_open = true;
        show_desk(&ctx, &mut desk, Vec::new());
        let bb2 = desk.strip.bb2_rect.expect("bb2");
        let bar = desk.bar_rect.expect("bar");
        assert!(
            bb2.bottom() <= bar.bottom() + 1.0,
            "picture can cover reset: bb2 {bb2:?} bar {bar:?}"
        );
        assert!(!desk.seats.is_empty(), "mood words should seat");
        desk.press("RADIAL");
        let fresh = desk.seats.clone();
        crate::graph::layout::nudge(&mut desk.seats, "house", 80, 40);
        desk.picture.pan_x = 50;
        desk.picture.pan_y = 30;
        let pos = egui::pos2(bb2.left() + 36.0, bb2.center().y);
        show_desk(
            &ctx,
            &mut desk,
            vec![egui::Event::PointerMoved(pos)],
        );
        show_desk(
            &ctx,
            &mut desk,
            vec![egui::Event::PointerButton {
                pos,
                button: egui::PointerButton::Primary,
                pressed: true,
                modifiers: egui::Modifiers::default(),
            }],
        );
        show_desk(
            &ctx,
            &mut desk,
            vec![egui::Event::PointerButton {
                pos,
                button: egui::PointerButton::Primary,
                pressed: false,
                modifiers: egui::Modifiers::default(),
            }],
        );
        assert_eq!(desk.seats, fresh, "reset did not re-place radial");
        assert_ne!((desk.picture.pan_x, desk.picture.pan_y), (50, 30));
        let (spot_x, spot_y) = desk.cluster_spot().expect("cluster");
        let scale = scale_of(desk.picture.zoom);
        let mx = spot_x as f32 * scale;
        let my = spot_y as f32 * scale;
        let cx = desk.picture_offset.x + desk.view.x * 0.5;
        let cy = desk.picture_offset.y + desk.view.y * 0.5;
        assert!(
            (mx - cx).abs() < 48.0 && (my - cy).abs() < 48.0,
            "cluster {mx},{my} pane {cx},{cy} offset {:?} view {:?}",
            desk.picture_offset,
            desk.view
        );
        assert_eq!(desk.strip.page, 13);
    }

    #[test]
    fn reset_layout_homes_the_scrolled_picture() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.strip.tools_open = true;
        desk.picture.grown_wide = 2400;
        desk.picture.grown_high = 2400;
        show_desk(&ctx, &mut desk, Vec::new());
        let port = desk.picture_rect.expect("picture");
        let at = port.center();
        show_desk(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)]);
        for _ in 0..6 {
            show_desk(
                &ctx,
                &mut desk,
                vec![egui::Event::MouseWheel {
                    unit: egui::MouseWheelUnit::Point,
                    delta: egui::vec2(-80.0, -240.0),
                    phase: egui::TouchPhase::Move,
                    source: egui::MouseWheelSource::Unknown,
                    modifiers: egui::Modifiers::default(),
                }],
            );
        }
        assert!(
            desk.picture_offset.x > 40.0 || desk.picture_offset.y > 40.0,
            "wheel did not scroll {:?}",
            desk.picture_offset
        );
        let bb2 = desk.strip.bb2_rect.expect("bb2");
        let pos = egui::pos2(bb2.left() + 36.0, bb2.center().y);
        let press = |pressed| egui::Event::PointerButton {
            pos,
            button: egui::PointerButton::Primary,
            pressed,
            modifiers: egui::Modifiers::default(),
        };
        show_desk(&ctx, &mut desk, vec![egui::Event::PointerMoved(pos)]);
        show_desk(&ctx, &mut desk, vec![press(true)]);
        show_desk(&ctx, &mut desk, vec![press(false)]);
        show_desk(&ctx, &mut desk, Vec::new());
        assert!(
            desk.picture_offset.length() < 1.0,
            "reset left the picture scrolled {:?}",
            desk.picture_offset
        );
    }

    /// Reset centers the cluster. A node outside that view stays on the canvas.
    /// A ctrl drag of the canvas moves the view, and the far node can come inside.
    #[test]
    fn reset_layout_centers_the_graph_and_a_drag_reaches_the_far_node() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.seats = vec![
            crate::graph::layout::Seat {
                id: "house".into(),
                x: 0,
                y: 0,
            },
            crate::graph::layout::Seat {
                id: "bird".into(),
                x: 4000,
                y: 2200,
            },
        ];
        desk.picture.pan_x = 80;
        desk.picture.pan_y = 40;
        desk.picture.shift_x = 12;
        desk.picture.shift_y = 12;
        desk.home_scroll = true;
        let size = egui::vec2(720.0, 480.0);
        let _ = show_sized(&ctx, &mut desk, Vec::new(), size);
        let (hx, hy) = desk.picture.screen_spot(0, 0);
        let (bx, by) = desk.picture.screen_spot(4000, 2200);
        let mid_x = (hx + bx) * 0.5;
        let mid_y = (hy + by) * 0.5;
        let seen_x = mid_x - desk.picture_offset.x;
        let seen_y = mid_y - desk.picture_offset.y;
        assert!(
            (seen_x - desk.view.x * 0.5).abs() < 48.0 && (seen_y - desk.view.y * 0.5).abs() < 48.0,
            "center ({seen_x}, {seen_y}) view {:?} offset {:?}",
            desk.view,
            desk.picture_offset
        );
        assert!(
            desk.picture.canvas_wide as f32 > desk.view.x + 40.0,
            "canvas {} view {}",
            desk.picture.canvas_wide,
            desk.view.x
        );
        let bird_x = bx - desk.picture_offset.x;
        assert!(
            bird_x < 0.0 || bird_x >= desk.view.x,
            "bird already in view {bird_x} view {}",
            desk.view.x
        );
        let before = desk.picture_offset;
        let port = desk.picture_rect.expect("picture");
        let at = port.center();
        let to = at + egui::vec2(-80.0, -36.0);
        let key = canvas_key();
        let _ = show_sized(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)], size);
        let _ = show_sized(
            &ctx,
            &mut desk,
            vec![
                egui::Event::ModifiersChanged(key),
                egui::Event::PointerButton {
                    pos: at,
                    button: egui::PointerButton::Primary,
                    pressed: true,
                    modifiers: key,
                },
            ],
            size,
        );
        let _ = show_sized(&ctx, &mut desk, vec![egui::Event::PointerMoved(to)], size);
        let _ = show_sized(&ctx, &mut desk, Vec::new(), size);
        desk.picture.stop_coast();
        let moved = desk.picture_offset;
        assert!(
            (moved.x - before.x).abs() > 8.0 || (moved.y - before.y).abs() > 8.0,
            "canvas drag stayed {moved:?} from {before:?} canvas {}x{}",
            desk.picture.canvas_wide,
            desk.picture.canvas_high
        );
        let (bx, by) = desk.picture.screen_spot(4000, 2200);
        let mut vx = bx - desk.view.x * 0.5;
        let mut vy = by - desk.view.y * 0.5;
        if vx < 0.0 {
            vx = 0.0;
        }
        if vy < 0.0 {
            vy = 0.0;
        }
        let room = desk.view_room();
        assert!(
            vx <= room.x + 1.0 && vy <= room.y + 1.0,
            "bird ({bx}, {by}) past room {room:?}"
        );
        desk.place_view(egui::vec2(vx, vy));
        let _ = show_sized(&ctx, &mut desk, Vec::new(), size);
        let (bx, by) = desk.picture.screen_spot(4000, 2200);
        let in_x = bx - desk.picture_offset.x;
        let in_y = by - desk.picture_offset.y;
        assert!(
            in_x >= -1.0 && in_x < desk.view.x + 1.0 && in_y >= -1.0 && in_y < desk.view.y + 1.0,
            "bird ({in_x}, {in_y}) view {:?} offset {:?}",
            desk.view,
            desk.picture_offset
        );
        assert_eq!(seat_at(&desk, "house"), (0, 0));
        assert_eq!(seat_at(&desk, "bird"), (4000, 2200));
    }

    fn label_x(shapes: &[egui::epaint::ClippedShape], word: &str) -> f32 {
        fn walk(shape: &egui::Shape, word: &str, found: &mut Option<f32>) {
            match shape {
                egui::Shape::Text(text) if text.galley.text() == word => {
                    *found = Some(text.pos.x);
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

    #[test]
    fn a_hot_button_keeps_the_row_still() {
        let ctx = egui::Context::default();
        ctx.set_zoom_factor(1.3);
        let mut desk = GraphDesk::default();
        desk.strip.tools_open = true;
        let screen = egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(1550.0, 966.0));
        let mut clock = 1.0_f64;
        let mut paint = |desk: &mut GraphDesk, events: Vec<egui::Event>| {
            clock += 1.0 / 60.0;
            let mut raw = egui::RawInput {
                screen_rect: Some(screen),
                events,
                time: Some(clock),
                ..Default::default()
            };
            raw.viewports
                .get_mut(&egui::ViewportId::ROOT)
                .unwrap()
                .native_pixels_per_point = Some(1.5);
            let mut output = ctx.run_ui(raw, |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
            });
            let shapes = std::mem::take(&mut output.shapes);
            output.textures_delta.clear();
            shapes
        };
        let rest = paint(&mut desk, Vec::new());
        let model_rest = label_x(&rest, "MODEL");
        let reset_rest = label_x(&rest, "RESET LAYOUT");
        let edge = egui::pos2(44.0, 22.0);
        for _ in 0..4 {
            let shapes = paint(&mut desk, vec![egui::Event::PointerMoved(edge)]);
            let model = label_x(&shapes, "MODEL");
            assert!(
                (model - model_rest).abs() < 0.5,
                "MODEL moved from {model_rest} to {model}"
            );
        }
        let bb2 = desk.strip.bb2_rect.expect("bb2");
        let lower = egui::pos2(bb2.left() + 8.0, bb2.center().y);
        for _ in 0..4 {
            let shapes = paint(&mut desk, vec![egui::Event::PointerMoved(lower)]);
            let reset = label_x(&shapes, "RESET LAYOUT");
            let demote = label_x(&shapes, "DEMOTE");
            assert!((reset - reset_rest).abs() < 0.5, "RESET moved to {reset}");
            let again = paint(&mut desk, vec![egui::Event::PointerMoved(lower)]);
            assert!(
                (label_x(&again, "DEMOTE") - demote).abs() < 0.5,
                "DEMOTE jumped"
            );
        }
    }

    #[test]
    fn the_model_button_asks_once() {
        let mut desk = GraphDesk::default();
        desk.note = "kept".to_string();
        desk.press("MODEL");
        assert!(desk.take_model_ask());
        assert!(desk.note.is_empty());
        assert!(!desk.take_model_ask());
        desk.press("LOAD");
        assert!(desk.take_load_ask());
        assert!(desk.note.is_empty());
        assert!(!desk.take_load_ask());
        desk.press("STOP");
        assert!(desk.take_stop_ask());
    }

    fn seat_at(desk: &GraphDesk, id: &str) -> (i32, i32) {
        let seat = desk.seats.iter().find(|seat| seat.id == id).expect(id);
        (seat.x, seat.y)
    }

    #[test]
    fn an_intent_drag_pulls_its_meat_words() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "home");
        desk.model.add_word("house", "porch");
        desk.model.add_intent("bird");
        desk.model.add_word("bird", "wing");
        desk.seats = vec![
            crate::graph::layout::Seat { id: "house".into(), x: 10, y: 20 },
            crate::graph::layout::Seat { id: "home".into(), x: 14, y: 40 },
            crate::graph::layout::Seat { id: "porch".into(), x: -6, y: 8 },
            crate::graph::layout::Seat { id: "bird".into(), x: 80, y: 20 },
            crate::graph::layout::Seat { id: "wing".into(), x: 90, y: 30 },
        ];
        desk.take_stroke(crate::graph::picture::Stroke {
            select: None,
            more: false,
            focus: false,
            menu: None,
            place: None,
            nudge: Some(("house".into(), 7, -3)),
            pan: None,
        });
        assert_eq!(seat_at(&desk, "house"), (17, 17));
        assert_eq!(seat_at(&desk, "home"), (21, 37));
        assert_eq!(seat_at(&desk, "porch"), (1, 5));
        assert_eq!(seat_at(&desk, "bird"), (80, 20));
        assert_eq!(seat_at(&desk, "wing"), (90, 30));
        desk.take_stroke(crate::graph::picture::Stroke {
            select: None,
            more: false,
            focus: false,
            menu: None,
            place: None,
            nudge: Some(("porch".into(), 4, 1)),
            pan: None,
        });
        assert_eq!(seat_at(&desk, "porch"), (5, 6));
        assert_eq!(seat_at(&desk, "house"), (17, 17));
        assert_eq!(seat_at(&desk, "home"), (21, 37));
        assert_eq!(seat_at(&desk, "wing"), (90, 30));
    }

    /// A discarded layout pass must not freeze the press as a miss.
    /// The painted glyph is the drag. The later pass still moves that seat.
    #[test]
    fn a_discarded_press_pass_still_drags_the_glyph() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.seats = vec![crate::graph::layout::Seat {
            id: "house".into(),
            x: 0,
            y: 0,
        }];
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let center = house_center(&desk, &shapes);
        let before = seat_at(&desk, "house");
        let passes = std::cell::Cell::new(0);
        let _ = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1100.0, 700.0),
                )),
                events: vec![
                    egui::Event::ModifiersChanged(egui::Modifiers::NONE),
                    egui::Event::PointerButton {
                        pos: center,
                        button: egui::PointerButton::Primary,
                        pressed: true,
                        modifiers: egui::Modifiers::NONE,
                    },
                ],
                ..Default::default()
            },
            |ctx| {
                let pass = passes.get();
                passes.set(pass + 1);
                egui::CentralPanel::default().show(ctx, |ui| {
                    if pass == 0 {
                        ui.add_space(500.0);
                        ui.ctx().request_discard("press layout");
                    }
                    desk.ui(ui, false, "");
                });
            },
        );
        show_quiet(
            &ctx,
            &mut desk,
            vec![egui::Event::PointerMoved(center + egui::vec2(80.0, 0.0))],
        );
        let moved = seat_at(&desk, "house");
        assert!(
            moved.0 > before.0,
            "a discarded press left the glyph at {before:?} -> {moved:?}"
        );
    }

    fn in_picture(desk: &GraphDesk, shapes: &[egui::epaint::ClippedShape], word: &str) -> bool {
        let port = desk.picture_rect.expect("picture");
        text_spots(shapes, word).iter().any(|pos| port.contains(*pos))
    }

    fn click_at(ctx: &egui::Context, desk: &mut GraphDesk, at: egui::Pos2) {
        show_quiet(ctx, desk, vec![egui::Event::PointerMoved(at)]);
        show_quiet(ctx, desk, vec![pointer_button(at, true)]);
        show_quiet(ctx, desk, vec![pointer_button(at, false)]);
    }

    #[test]
    fn the_action_buttons_run_on_the_canvas() {
        let mut desk = GraphDesk::default();
        let page = desk.strip.page;
        desk.press("WHOLE");
        desk.press("REICHENBACH");
        assert_eq!(desk.filter(), "REICHENBACH");
        assert_eq!(desk.strip.page, page, "the filter leaves the page");
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.model.add_word("house", "lane");
        desk.model.add_word("house", "path");
        desk.allow(&["bird".to_string()]);
        assert_eq!(desk.listed_intents(), vec!["bird".to_string()]);
        desk.press("WHOLE");
        assert_eq!(desk.listed_intents(), vec!["house".to_string(), "bird".to_string()]);
        assert_eq!(desk.strip.page, page);
        desk.press("PALETTE");
        assert!(!desk.take_model_ask());
        assert_eq!(desk.filter(), "WHOLE");
        desk.press("PIN");
        assert_eq!(
            desk.caution_line(),
            Some("Pin is not possible. Pin acts on an intent.")
        );
        assert!(!desk.take_save_ask());
        desk.choose("house", false);
        desk.press("PIN");
        assert!(desk.model.pinned("house"));
        assert!(desk.caution_line().is_none());
        assert!(desk.take_save_ask());
        desk.model.pin("house");
        desk.choose("lane", false);
        desk.choose("path", true);
        desk.press("MERGE");
        assert_eq!(desk.model.referent_of("lane"), desk.model.referent_of("path"));
        assert!(desk.take_save_ask());
        desk.choose("lane", false);
        desk.press("SPLIT");
        assert_eq!(desk.model.referent_of("lane"), Some("lane-referent"));
        desk.seats = vec![
            crate::graph::layout::Seat { id: "house".into(), x: 0, y: 0 },
            crate::graph::layout::Seat { id: "lane".into(), x: 20, y: 0 },
            crate::graph::layout::Seat { id: "path".into(), x: 40, y: 0 },
            crate::graph::layout::Seat { id: "bird".into(), x: 80, y: 0 },
        ];
        desk.press("PROMOTE");
        assert!(desk.model.has_intent("lane"));
        assert!(desk.model.targets("house", "contains").iter().any(|end| end == "lane"));
        let (hx, hy) = seat_at(&desk, "house");
        let (lx, ly) = seat_at(&desk, "lane");
        assert!(lx >= hx + 96 && ly == hy, "lane sits outside house at ({lx}, {ly})");
        desk.focus("lane");
        desk.press("DEMOTE");
        assert!(desk.focus_id.is_none());
        assert!(!desk.model.has_intent("lane"));
        assert!(desk.model.intent("house").unwrap().words.iter().any(|meat| meat.word == "lane"));
        assert!(desk.take_save_ask());
        desk.choose("house", false);
        desk.color_selected();
        assert_eq!(
            desk.caution_line(),
            Some("Color is not possible. Choose a palette color first.")
        );
        desk.store("intent", "#112233");
        desk.color_selected();
        assert_eq!(desk.model.color("house"), Some("#112233"));
        assert!(!desk.take_save_ask());
        desk.press("EVERYTHING");
        assert_eq!(desk.strip.page, 10);
        assert_eq!(desk.filter(), "WHOLE");
        desk.take_stroke(crate::graph::picture::Stroke {
            select: Some("house".into()),
            more: false,
            focus: false,
            menu: None,
            nudge: None,
            pan: None,
            place: Some((15, 25)),
        });
        assert_eq!(desk.strip.page, 10, "an intent click waits");
        desk.finish_place();
        assert_eq!(desk.strip.page, 1);
        assert_eq!(seat_at(&desk, "house"), (15, 25));
        desk.press("EVERYTHING");
        assert_eq!(desk.strip.page, 10);
        desk.take_stroke(crate::graph::picture::Stroke {
            select: None,
            more: false,
            focus: false,
            menu: None,
            nudge: None,
            pan: None,
            place: Some((40, 70)),
        });
        assert_eq!(desk.strip.page, 1);
        assert_eq!(seat_at(&desk, "house"), (40, 70));
        let before = desk.strip.page;
        desk.show_page(9);
        assert_eq!(desk.strip.page, before);
    }

    #[test]
    fn a_double_click_on_an_intent_opens_the_closer_picture() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "home");
        desk.model.add_intent("bird");
        desk.model.add_word("bird", "wing");
        desk.model.add_intent("lane");
        desk.model.add_intent("roof");
        desk.model.add_edge("house", "supports", "bird");
        desk.model.add_edge("roof", "supports", "house");
        desk.seats = vec![
            crate::graph::layout::Seat { id: "house".into(), x: 0, y: 0 },
            crate::graph::layout::Seat { id: "home".into(), x: 48, y: 36 },
            crate::graph::layout::Seat { id: "bird".into(), x: 400, y: 0 },
            crate::graph::layout::Seat { id: "wing".into(), x: 440, y: 20 },
            crate::graph::layout::Seat { id: "lane".into(), x: 80, y: 40 },
            crate::graph::layout::Seat { id: "roof".into(), x: 0, y: 400 },
        ];
        let zoom = desk.picture.zoom;
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let house = house_center(&desk, &shapes);
        click_at(&ctx, &mut desk, house);
        click_at(&ctx, &mut desk, house);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
        assert_eq!(desk.picture.zoom, zoom);
        assert_eq!(desk.strip.page, 12);
        assert!(desk.strip.layout_quiet);
        assert_eq!(seat_at(&desk, "bird"), (400, 0));
        assert_eq!(seat_at(&desk, "lane"), (80, 40));
        assert_eq!(seat_at(&desk, "roof"), (0, 400));
        assert_eq!(desk.picture.close_xy("house"), Some((0, 0)));
        assert_eq!(desk.picture.close_xy("home"), Some((48, 36)));
        assert_eq!(desk.picture.close_xy("bird"), Some((0, -124)));
        assert_eq!(desk.picture.close_xy("roof"), Some((0, 124)));
        assert_eq!(desk.picture.close_xy("lane"), None);
        assert_eq!(desk.picture.close_xy("wing"), None);
        assert!(in_picture(&desk, &shapes, "house"));
        assert!(in_picture(&desk, &shapes, "home"));
        assert!(in_picture(&desk, &shapes, "bird"));
        assert!(in_picture(&desk, &shapes, "roof"));
        assert!(!in_picture(&desk, &shapes, "lane"), "an unattached intent stayed in the close-up");
        assert!(!in_picture(&desk, &shapes, "wing"), "a door kept its meat word");
        desk.take_stroke(crate::graph::picture::Stroke {
            select: None,
            more: false,
            focus: false,
            menu: None,
            place: None,
            nudge: Some(("bird".into(), 10, 0)),
            pan: None,
        });
        assert_eq!(seat_at(&desk, "bird"), (400, 0), "the stored seat moved");
        assert_eq!(desk.picture.close_xy("bird"), Some((10, -124)));
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let bird = text_spots(&shapes, "bird")
            .into_iter()
            .find(|pos| desk.picture_rect.expect("picture").contains(*pos))
            .expect("bird letter");
        click_at(&ctx, &mut desk, bird);
        click_at(&ctx, &mut desk, bird);
        assert_eq!(desk.focus_id.as_deref(), Some("bird"));
        assert_eq!(desk.held_page, 12);
        assert_eq!(seat_at(&desk, "house"), (0, 0));
        desk.press("EVERYTHING");
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(desk.focus_id, None);
        assert_eq!(desk.picture.zoom, zoom);
        assert_eq!(seat_at(&desk, "bird"), (400, 0));
        assert!(in_picture(&desk, &shapes, "lane"));
        assert!(in_picture(&desk, &shapes, "wing"));
    }

    #[test]
    fn a_loaded_graph_ignores_mood() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.hold_mood();
        desk.seat_footer_mood(true, "warm hearth");
        assert!(desk.model.has_intent("house"));
        assert!(!desk.model.has_intent("warm"));
        assert!(!desk.model.mood_live());
        assert!(!desk.model.disabled("house"));
        desk.release_mood();
        desk.model.add_intent("warm");
        desk.seat_footer_mood(false, "warm");
        assert!(desk.model.disabled("warm"));
        assert!(!desk.model.excluded("warm"));
        assert!(!desk.model.disabled("house"));
    }

    /// A quiet Load draws no mood intent.
    /// The inspector list omits those words.
    /// A later live switch leaves them for the next turn.
    #[test]
    fn a_quiet_load_draws_no_mood_intent() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("lane");
        desk.seat_footer_mood(true, "warm hearth house");
        assert!(desk.model.has_intent("warm"));
        assert!(desk.model.mood_live());
        desk.seat_footer_mood(false, "warm hearth house");
        assert!(desk.model.disabled("warm"));
        assert!(desk.model.has_intent("hearth"));
        assert!(desk.model.has_intent("house"));
        desk.begin_quiet_load(false);
        assert!(!desk.model.has_intent("warm"));
        assert!(!desk.model.has_intent("hearth"));
        assert!(!desk.model.has_intent("house"));
        assert!(!desk.model.has_intent("lane"));
        assert!(!desk.listed_intents().iter().any(|id| id == "warm"));
        assert!(!desk.listed_intents().iter().any(|id| id == "hearth"));
        assert!(!desk.listed_intents().iter().any(|id| id == "house"));
        desk.seat_footer_mood(false, "warm hearth house");
        assert!(!desk.model.has_intent("warm"));
        assert!(!desk.model.has_intent("hearth"));
        assert!(!desk.model.has_intent("house"));
        desk.release_mood();
        desk.seat_footer_mood(true, "warm hearth house");
        assert!(!desk.model.has_intent("warm"));
        assert!(!desk.model.has_intent("hearth"));
        assert!(!desk.model.has_intent("house"));
        assert!(desk.model.mood_live());
        assert!(desk.model.mood_new());
        assert!(!desk.model.disabled("warm"));
        assert!(!desk.listed_intents().iter().any(|id| id == "warm"));

        let mut live = GraphDesk::default();
        live.seat_footer_mood(true, "warm hearth");
        live.begin_quiet_load(true);
        assert!(live.model.has_intent("warm"));
        assert!(live.model.has_intent("hearth"));
        assert!(live.model.mood_live());
        assert!(live.listed_intents().iter().any(|id| id == "warm"));
    }

    /// Clear Turns leaves the closer picture. Mood aims stay. The old aim goes. The zoom stays.
    #[test]
    fn clear_turns_leaves_the_closer_picture() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "home");
        desk.model.set_pinned("house", true);
        let aims = crate::graph::model::mood_words("warm hearth");
        desk.model.seat_mood(&aims, false, "warm hearth");
        desk.seats = vec![crate::graph::layout::Seat {
            id: "house".into(),
            x: 10,
            y: 20,
        }];
        desk.inspector.pending = 4;
        let zoom = desk.picture.zoom;
        desk.focus("house");
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
        desk.zero_showing();
        assert!(desk.focus_id.is_none());
        assert!(!desk.model.has_intent("house"));
        assert!(!desk.model.pinned("house"));
        assert!(desk.model.excluded("warm"));
        assert!(desk.seats.is_empty());
        assert_eq!(desk.inspector.pending, 0);
        assert_eq!(desk.picture.zoom, zoom);
        assert_eq!(desk.picture.close_xy("house"), None);
    }

    fn paint_user(ctx: &egui::Context, desk: &mut GraphDesk) {
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(egui::Rect::from_min_size(
                    egui::Pos2::ZERO,
                    egui::vec2(1800.0, 700.0),
                )),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
            },
        );
        output.textures_delta.clear();
    }

    fn click_rect(ctx: &egui::Context, desk: &mut GraphDesk, at: egui::Pos2) {
        let press = |pressed| egui::Event::PointerButton {
            pos: at,
            button: egui::PointerButton::Primary,
            pressed,
            modifiers: egui::Modifiers::default(),
        };
        let frame = |desk: &mut GraphDesk, events: Vec<egui::Event>| {
            let mut output = ctx.run_ui(
                egui::RawInput {
                    screen_rect: Some(egui::Rect::from_min_size(
                        egui::Pos2::ZERO,
                        egui::vec2(1800.0, 700.0),
                    )),
                    events,
                    ..Default::default()
                },
                |ctx| {
                    egui::CentralPanel::default().show(ctx, |ui| desk.ui(ui, false, ""));
                },
            );
            output.textures_delta.clear();
        };
        frame(desk, vec![egui::Event::PointerMoved(at)]);
        frame(desk, vec![press(true)]);
        frame(desk, vec![press(false)]);
    }

    /// The pull-down sits under the intent label and shows only while BB2 is open.
    #[test]
    fn the_pull_down_sits_under_the_intent_label() {
        assert_eq!(USER_PREF, 160.0);
        assert_eq!(USER_MAX, 180.0);
        assert_eq!(user_combo_span(400.0), 160.0);
        assert_eq!(user_combo_span(100.0), 100.0);
        assert!(user_combo_span(400.0) <= USER_MAX);
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.seat_type(20);
        paint_user(&ctx, &mut desk);
        assert!(desk.user_rect.is_none(), "the pull-down shows before BB2");
        assert!(desk.strip.bb2_rect.is_none());
        let tools = desk.strip.tools_rect.expect("bb2 fold");
        click_rect(&ctx, &mut desk, tools.center());
        assert!(desk.strip.tools_open);
        assert!(desk.strip.bb2_rect.is_some());
        let combo = desk.user_rect.expect("combo");
        let mark = desk.mark_rect.expect("mark");
        assert!(
            combo.top() >= mark.bottom() - 1.0,
            "combo {} under mark {}",
            combo.top(),
            mark.bottom()
        );
        let center = combo.center().x;
        assert!(center >= mark.left(), "{center} inside {}", mark.left());
        assert!(center <= mark.right(), "{center} inside mark {}", mark.right());
        assert!((combo.width() - USER_PREF).abs() < 1.5, "width {}", combo.width());
        assert!(combo.width() <= USER_MAX + 0.5, "width {}", combo.width());
        let parent = desk.strip.parent_rect.expect("parent fold");
        click_rect(&ctx, &mut desk, parent.center());
        assert!(!desk.strip.bars_open);
        assert!(desk.user_rect.is_none(), "the parent fold hid the pull-down");
        let unfold = desk.strip.parent_rect.expect("unfold");
        click_rect(&ctx, &mut desk, unfold.center());
        assert!(desk.strip.bars_open);
        assert!(desk.strip.tools_open);
        assert!(desk.user_rect.is_some(), "the parent unfold restored the pull-down");
        assert!(desk.strip.bb2_rect.is_some());
        let tools = desk.strip.tools_rect.expect("bb2 fold again");
        click_rect(&ctx, &mut desk, tools.center());
        assert!(!desk.strip.tools_open);
        assert!(desk.user_rect.is_none(), "the tools fold hid the pull-down");
        assert!(desk.strip.bb2_rect.is_none());
    }

    /// A fill does not choose. A different name picks once. An empty selection clears the index.
    #[test]
    fn a_choice_names_that_user_once() {
        let mut desk = GraphDesk::default();
        desk.user_heard = true;
        let names = vec![
            "alice".to_string(),
            String::new(),
            "alice".to_string(),
            "joe".to_string(),
        ];
        desk.show_users(&names, "alice");
        assert_eq!(desk.user_names, vec!["alice".to_string(), "joe".to_string()]);
        assert_eq!(desk.user_selected, "alice");
        assert_eq!(desk.user_picks, 0);
        assert!(desk.note.is_empty());
        assert!(desk.user_tip.starts_with("Selected user: alice."));
        desk.choose_user("joe");
        assert_eq!(desk.user_picks, 1);
        assert_eq!(desk.user_chosen, "joe");
        assert_eq!(desk.take_user_pick().as_deref(), Some("joe"));
        assert!(desk.note.is_empty());
        assert!(desk.take_user_pick().is_none());
        desk.show_users(&["alice".to_string()], "");
        assert!(desk.user_selected.is_empty());
        assert_eq!(desk.user_picks, 1);
        assert_eq!(
            desk.user_tip,
            "No user is selected. Choosing a name switches the graph to that connected user."
        );
        desk.show_users(&["alice".to_string()], "");
        assert!(desk.user_selected.is_empty());
        assert_eq!(desk.user_picks, 1);
        let mut quiet = GraphDesk::default();
        quiet.show_users(&names, "alice");
        quiet.choose_user("joe");
        assert_eq!(quiet.user_picks, 0, "a missing pick returns");
        assert_eq!(quiet.user_selected, "joe");
        quiet.choose_user("");
        assert_eq!(quiet.user_picks, 0);
    }

    /// A later desk keeps the connected names. The same username keeps the first conversation.
    #[test]
    fn a_later_pane_keeps_the_connected_users() {
        let mut shelf = GraphShelf::default();
        shelf.show_users(
            &[
                "alice".to_string(),
                "joe".to_string(),
                "alice".to_string(),
            ],
            "joe",
        );
        let later = shelf.pane("f377-later", "f377-later").expect("later");
        assert_eq!(later.user_names, vec!["alice".to_string(), "joe".to_string()]);
        assert_eq!(later.user_selected, "joe");
        assert_eq!(later.model.conversation(), "f377-later");
        shelf.pane("f377-later", "other").expect("same").note = "kept".to_string();
        let again = shelf.pane("f377-later", "other").expect("same again");
        assert_eq!(again.model.conversation(), "f377-later");
        assert_eq!(again.note, "kept");
        assert!(shelf.pane("", "nope").is_none());
        assert!(!shelf.holds(""));
        assert_eq!(shelf.len(), 1);
        shelf.show_users(&[], "");
        let cleared = shelf.pane("f377-later", "f377-later").expect("cleared");
        assert!(cleared.user_names.is_empty());
        assert!(cleared.user_selected.is_empty());
    }

    /// Two logins keep two graphs. An empty name stores nothing.
    #[test]
    fn a_login_keeps_its_graph() {
        let mut shelf = GraphShelf::default();
        let mut alice = shelf.lift("alice", "talk-a");
        alice.model.add_intent("house");
        alice.picture.zoom = 150;
        alice.strip.tools_open = true;
        shelf.store("alice", alice);
        let mut bob = shelf.lift("bob", "talk-b");
        bob.model.add_intent("bird");
        bob.picture.zoom = 50;
        shelf.store("bob", bob);
        let alice = shelf.lift("alice", "other");
        assert_eq!(alice.model.conversation(), "talk-a");
        assert_eq!(alice.model.intent_count(), 1);
        assert_eq!(alice.picture.zoom, 150);
        assert!(alice.strip.tools_open);
        shelf.store("alice", alice);
        let bob = shelf.lift("bob", "other");
        assert_eq!(bob.model.conversation(), "talk-b");
        assert_eq!(bob.model.intent_count(), 1);
        assert_eq!(bob.picture.zoom, 50);
        assert!(!bob.strip.tools_open);
        shelf.store("bob", bob);
        let ghost = shelf.lift("", "nope");
        assert!(ghost.model.conversation().is_empty());
        assert_eq!(ghost.model.intent_count(), 0);
        assert!(!shelf.holds(""));
        shelf.store("", ghost);
        assert!(!shelf.holds(""));
        assert!(shelf.holds("alice"));
        assert!(shelf.holds("bob"));
        assert_eq!(shelf.len(), 2);
    }

    /// A saved offset waits on the next frame. A home already owns the scroll. Zoom stays.
    #[test]
    fn a_place_view_seats_the_offset_and_a_home_owns_the_scroll() {
        let mut desk = GraphDesk::default();
        assert!(!desk.scroll_pending());
        assert_eq!(desk.picture.zoom, 100);
        desk.place_view(egui::vec2(-4.0, 80.0));
        assert!(desk.scroll_pending());
        assert_eq!(desk.follow_scroll, Some(egui::vec2(0.0, 80.0)));
        assert_eq!(desk.picture.zoom, 100);
        desk.view = egui::vec2(100.0, 40.0);
        desk.picture.canvas_wide = 900;
        desk.picture.canvas_high = 200;
        assert_eq!(desk.view_room(), egui::vec2(800.0, 160.0));
        desk.home_scroll = true;
        desk.follow_scroll = None;
        assert!(desk.scroll_pending());
    }
}

//! The graph desk.
//! It paints the north bar and the share row, keeps the seats for the open layout, and holds one graph for each login.
//! The north bar carries the control strip, the intent badge, and the user pull-down.
//! The share row carries the picture, the divider, and the inspector.
//! A press records an ask. This module does not open a file and does not send a host request.

use crate::graph::divider::GraphDivider;
use crate::graph::inspector::GraphInspector;
use crate::graph::layout::{self, Seat};
use crate::graph::model::GraphModel;
use crate::graph::picture::{geom_of, hover_line, GraphPicture};
use crate::graph::strip::GraphStrip;

/// Preferred width of the user pull-down. Java seats 160.
pub const USER_PREF: f32 = 160.0;
/// The pull-down does not grow past this width. Java seats 180.
pub const USER_MAX: f32 = 180.0;

/// The closed width of the user pull-down.
/// It raises a negative column to zero, then keeps the smaller of that width, USER_PREF, and USER_MAX.
/// It does not change column, USER_PREF, or USER_MAX.
/// column is the width available for the pull-down.
/// It returns that clamped width.
pub fn user_combo_span(column: f32) -> f32 {
    column.max(0.0).min(USER_PREF).min(USER_MAX)
}

/// The hover sentence for the user pull-down.
/// An empty name returns the sentence that no user is selected.
/// Any other name returns a sentence that names that user.
/// Both sentences say that choosing a name switches the graph to that connected user.
/// It does not change name.
/// name is the selected user, or an empty string when none is selected.
/// It returns the sentence.
pub fn graph_user_tip(name: &str) -> String {
    if name.is_empty() {
        "No user is selected. Choosing a name switches the graph to that connected user.".to_string()
    } else {
        format!("Selected user: {name}. Choosing a name switches the graph to that connected user.")
    }
}

/// The user names with blanks and repeats removed.
/// It walks names in order, skips an empty name, skips a name already kept, and pushes each other name.
/// It does not change names.
/// names is the list to thin.
/// It returns the kept names.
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

/// Whether the seats already hold every painted id.
/// It is true when seats and ids have the same length and every id is the id of some seat.
/// It does not change seats or ids.
/// seats is the seats already held.
/// ids is the painted ids.
/// It returns that match.
fn seats_cover(seats: &[Seat], ids: &[String]) -> bool {
    seats.len() == ids.len() && ids.iter().all(|id| seats.iter().any(|seat| seat.id == *id))
}

/// Whether two boxes overlap.
/// It is true when each box starts before the other box ends, on both axes.
/// A shared edge does not count.
/// It does not change one or two.
/// one is the first box as left, top, right, and bottom.
/// two is the second box in that same order.
/// It returns that overlap.
fn hits(one: [i32; 4], two: [i32; 4]) -> bool {
    one[0] < two[2] && two[0] < one[2] && one[1] < two[3] && two[1] < one[3]
}

/// The seat a meat word keeps when an intent moves.
/// An intent id, a word with no home, a home listed in move_ids, or a home missing from fresh or prior returns a clone of row.
/// A home whose fresh place still matches its prior place also returns a clone of row.
/// Otherwise it returns the same id shifted by the home's kept x and y delta.
/// It does not change model, prior, fresh, move_ids, or row.
/// model is the graph.
/// prior is the seats already held.
/// fresh is the newly placed seats.
/// move_ids is the ids that take a new place.
/// row is the meat word's fresh seat.
/// It returns the seat to keep.
fn kept_meat(
    model: &GraphModel,
    prior: &[Seat],
    fresh: &[Seat],
    move_ids: &[String],
    row: &Seat,
) -> Seat {
    if model.has_intent(&row.id) {
        return row.clone();
    }
    let Some(home) = model.tether(&row.id) else {
        return row.clone();
    };
    if move_ids.iter().any(|id| id == home) {
        return row.clone();
    }
    let Some(fresh_home) = fresh.iter().find(|seat| seat.id == home) else {
        return row.clone();
    };
    let Some(kept_home) = prior.iter().find(|seat| seat.id == home) else {
        return row.clone();
    };
    if fresh_home.x == kept_home.x && fresh_home.y == kept_home.y {
        return row.clone();
    }
    let dx = kept_home.x - fresh_home.x;
    let dy = kept_home.y - fresh_home.y;
    Seat {
        id: row.id.clone(),
        x: row.x + dx,
        y: row.y + dy,
    }
}

/// The fresh seats with stored places written over matching ids.
/// It walks fresh, and when stored has the same id it copies that stored x and y.
/// An id missing from stored keeps the fresh place.
/// It does not change stored.
/// fresh is the newly placed seats, and this function updates those copies.
/// stored is the places already held.
/// It returns the updated seats.
fn overlay_seats(mut fresh: Vec<Seat>, stored: &[Seat]) -> Vec<Seat> {
    for seat in &mut fresh {
        if let Some(old) = stored.iter().find(|row| row.id == seat.id) {
            seat.x = old.x;
            seat.y = old.y;
        }
    }
    fresh
}

/// The ids the picture paints.
/// It starts with the model's intent ids, then appends each meat word that is not already listed.
/// An intent the model no longer holds is skipped.
/// It does not change model.
/// model is the graph.
/// It returns those ids, intents first.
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

/// The seats to post when the picture no longer covers the painted ids.
/// An empty id list returns None when seats is empty, and an empty vector otherwise.
/// When seats already cover the ids it returns None.
/// Otherwise it places a fresh layout, copies seats, appends each stored row whose id is missing, and lays the stored places over the fresh seats.
/// It does not change model, seats, or stored.
/// model is the graph.
/// kind is the layout to place.
/// focus is the optional focus id for that place.
/// seats is the seats already showing.
/// stored is the seats kept for this layout.
/// It returns None when the current seats stay, or the seats to show.
fn covered_seats(
    model: &GraphModel,
    kind: layout::LayoutKind,
    focus: Option<&str>,
    seats: &[Seat],
    stored: &[Seat],
    points: i32,
) -> Option<Vec<Seat>> {
    let ids = painted_ids(model);
    if ids.is_empty() {
        return if seats.is_empty() { None } else { Some(Vec::new()) };
    }
    if seats_cover(seats, &ids) {
        return None;
    }
    let fresh = layout::place(kind, model, focus, points);
    let mut prior = seats.to_vec();
    for row in stored {
        if !prior.iter().any(|seat| seat.id == row.id) {
            prior.push(row.clone());
        }
    }
    Some(overlay_seats(fresh, &prior))
}

/// The focus id a layout place uses.
/// It takes the first id in picked that is an intent.
/// A radial layout uses that id, or the first intent id when none of the picked ids is an intent.
/// Any other layout uses only the picked intent.
/// It does not change model, picked, or kind.
/// model is the graph.
/// picked is the current selection.
/// kind is the layout.
/// It returns that id, or nothing when a non-radial layout has no picked intent.
fn focus_for(model: &GraphModel, picked: &[String], kind: layout::LayoutKind) -> Option<String> {
    let chosen = picked.iter().find(|id| model.has_intent(id)).cloned();
    if kind == layout::LayoutKind::Radial {
        chosen.or_else(|| model.intent_ids().into_iter().next())
    } else {
        chosen
    }
}

struct SeatJob {
    edited: u64,
    wave: u64,
    model: GraphModel,
    seats: Vec<Seat>,
    stored: Vec<Seat>,
    kind: layout::LayoutKind,
    picked: Vec<String>,
    points: i32,
}

struct SinkJob {
    edited: u64,
    window: i32,
    model: GraphModel,
    seats: Vec<crate::graph::sink::Seat>,
}

enum DeskJob {
    Seat(SeatJob),
    Sink(SinkJob),
}

enum DeskNote {
    Held { edited: u64, wave: u64 },
    Placed { edited: u64, wave: u64, seats: Vec<Seat> },
    Allowed { edited: u64, ids: Vec<String> },
}

struct SeatLane {
    tx: std::sync::mpsc::Sender<DeskJob>,
    rx: std::sync::mpsc::Receiver<DeskNote>,
}

/// The background lane that places seats and allow lists.
/// It opens a job channel and a note channel, then spawns a thread named aetheris-seat that runs the seat worker.
/// A spawn error is ignored, and the lane is still returned.
/// It does not place a seat itself.
/// It has no parameters.
/// It returns the sending end of the jobs and the receiving end of the notes.
fn open_seat_lane() -> SeatLane {
    let (job_tx, job_rx) = std::sync::mpsc::channel();
    let (note_tx, note_rx) = std::sync::mpsc::channel();
    let _ = std::thread::Builder::new()
        .name("aetheris-seat".to_string())
        .spawn(move || seat_worker(job_rx, note_tx));
    SeatLane { tx: job_tx, rx: note_rx }
}

/// The thread that turns a desk job into a note.
/// It reads jobs until the channel closes.
/// A seat job asks for the focus and the covered seats, then sends Held when the seats stay or Placed with the new seats.
/// A sink job asks for the allowed ids and sends Allowed.
/// If sending the note fails, it returns.
/// It does not change the desk.
/// rx is the job channel.
/// tx is the note channel.
/// It returns nothing.
fn seat_worker(rx: std::sync::mpsc::Receiver<DeskJob>, tx: std::sync::mpsc::Sender<DeskNote>) {
    while let Ok(job) = rx.recv() {
        let note = match job {
            DeskJob::Seat(job) => {
                let focus = focus_for(&job.model, &job.picked, job.kind);
                match covered_seats(&job.model, job.kind, focus.as_deref(), &job.seats, &job.stored, job.points) {
                    None => DeskNote::Held { edited: job.edited, wave: job.wave },
                    Some(seats) => DeskNote::Placed {
                        edited: job.edited,
                        wave: job.wave,
                        seats,
                    },
                }
            }
            DeskJob::Sink(job) => {
                let ids = crate::graph::sink::allowed_ids(&job.model, job.window, &job.seats);
                DeskNote::Allowed { edited: job.edited, ids }
            }
        };
        if tx.send(note).is_err() {
            return;
        }
    }
}

/// The page-10 wait for one double-click interval.
/// `click_ms` is that interval. Eighty is added.
/// The clock is not read. The sum is returned.
// @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
fn place_gap(click_ms: u64) -> u64 {
    click_ms.saturating_add(80)
}

/// The stored page-10 wait.
/// The system double-click interval is read once. A read of 0 uses 500. Eighty is added, and that sum is kept.
/// Later calls return the kept sum. The seats are not moved.
/// It returns that wait, in milliseconds.
fn page_wait_ms() -> u64 {
    static GAP: std::sync::OnceLock<u64> = std::sync::OnceLock::new();
    *GAP.get_or_init(|| {
        let raw = system_click_ms();
        let click = if raw == 0 { 500 } else { raw };
        place_gap(click)
    })
}

/// The system double-click interval, in milliseconds.
/// On Windows it reads the Control Panel double-click speed, which is the setting GetDoubleClickTime reports. The client forbids unsafe code, so the read is the registry value. A failed read is 500. Anywhere else it is 500.
/// It does not add the eighty. It returns that interval.
fn system_click_ms() -> u64 {
    #[cfg(windows)]
    {
        click_registry()
    }
    #[cfg(not(windows))]
    {
        500
    }
}

/// The Control Panel double-click speed, in milliseconds.
/// It asks `reg` for `HKCU\Control Panel\Mouse\DoubleClickSpeed` once per call. The last number in the reply is the interval. A missing reply, a failed command, or a value of 0 is 500.
/// It does not add the eighty. It returns that interval.
#[cfg(windows)]
fn click_registry() -> u64 {
    let output = std::process::Command::new("reg")
        .args(["query", r"HKCU\Control Panel\Mouse", "/v", "DoubleClickSpeed"])
        .output();
    let Ok(output) = output else {
        return 500;
    };
    if !output.status.success() {
        return 500;
    }
    let text = String::from_utf8_lossy(&output.stdout);
    text.split_whitespace()
        .filter_map(|word| word.parse::<u64>().ok())
        .next_back()
        .filter(|ms| *ms > 0)
        .unwrap_or(500)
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
    /// The graph generation. A vault note from an older generation does not land.
    generation: u64,
    pub picked: Vec<String>,
    pub note: String,
    /// WHOLE lists every intent. REICHENBACH lists the ids the host allowed.
    filter: String,
    allowed: Vec<String>,
    /// The selected cell's model window. Zero means the host has not seated one.
    sink_window: i32,
    /// The canvas cards the slot walk measures. Oldest is first.
    sink_seats: Vec<crate::graph::sink::Seat>,
    /// True after the host seats the cell window. A quiet desk leaves the allow list alone.
    sink_seated: bool,
    palette: Vec<(String, String)>,
    /// The last palette index handed to a non-mood intent. -1 means none yet.
    palette_at: i32,
    /// Slot colors. A seal reads the slot. PALETTE opens the chooser.
    slots: crate::graph::palette::GraphPalette,
    selected: Option<String>,
    words: Vec<String>,
    caution: String,
    save_ask: bool,
    /// A node drag ended. The window writes this layout's seats and leaves the picture if that write misses.
    keep_ask: bool,
    /// A page-10 click on an intent waits, so a double-click can open the closer picture.
    pending_place: Option<(i32, i32, std::time::Instant)>,
    /// The next frame keeps seats an act just wrote.
    seat_hold: bool,
    /// Seats kept for each layout. The picture draws `seats` for the open layout.
    held_seats: Vec<(String, Vec<Seat>)>,
    /// A wide-picture drag has not been written yet.
    seat_dirty: bool,
    /// LOAD is in flight. A frame keeps the seats the last landed turn wrote.
    relay: bool,
    /// Canonical places from the last landed turn.
    /// Absent means the next landed turn keeps the seats already held.
    walk_seats: Option<Vec<Seat>>,
    menu: Option<(String, egui::Pos2)>,
    /// The menu was stored on this frame. That click does not close it.
    menu_born: bool,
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
    /// The model edition whose seats already cover the painted ids.
    seated_edit: Option<u64>,
    /// The edition already posted. A later Graph frame does not post it again.
    seat_posted: Option<u64>,
    /// A load or a pour throws away an in-flight place.
    seat_wave: u64,
    /// The sink stamp already posted. WHOLE does not post.
    sink_posted: Option<u64>,
    await_seat: bool,
    await_sink: bool,
    lane: Option<SeatLane>,
}

impl Default for GraphDesk {
    /// A new desk with nothing loaded.
    /// It stores an empty model, a default picture, strip, inspector, and divider, and empty seats, picks, names, and held seats.
    /// The layout is force, the held page is 12, the filter is WHOLE, the palette index is -1, and the user tip is the empty-name sentence.
    /// It does not read a file and does not open the seat lane.
    /// default is not a parameter.
    /// It returns that desk.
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
            generation: 0,
            picked: Vec::new(),
            note: String::new(),
            filter: "WHOLE".to_string(),
            allowed: Vec::new(),
            sink_window: 0,
            sink_seats: Vec::new(),
            sink_seated: false,
            palette: Vec::new(),
            palette_at: -1,
            slots: crate::graph::palette::GraphPalette::new(crate::graph::picture::palette_span()),
            selected: None,
            words: Vec::new(),
            caution: String::new(),
            save_ask: false,
            keep_ask: false,
            pending_place: None,
            seat_hold: false,
            held_seats: Vec::new(),
            seat_dirty: false,
            relay: false,
            walk_seats: None,
            menu: None,
            menu_born: false,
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
            seated_edit: None,
            seat_posted: None,
            seat_wave: 0,
            sink_posted: None,
            await_seat: false,
            await_sink: false,
            lane: None,
        }
    }
}

impl GraphDesk {
    /// The stored palette index.
    /// When at is from 0 through 99 it stores at on the desk.
    /// Any other index leaves the stored index as it stands.
    /// It does not change the model, the slots, or the picture.
    /// at is the index to store.
    /// It returns nothing.
    pub fn show_palette(&mut self, at: i32) {
        if (0..100).contains(&at) {
            self.palette_at = at;
        }
    }

    /// The last palette index stored on this desk.
    /// It reads that index and does not change the desk, the model, or the slots.
    /// palette_at is not a parameter.
    /// It returns that index, and -1 means none yet.
    pub fn palette_at(&self) -> i32 {
        self.palette_at
    }

    /// The call that binds the palette slots to one login.
    /// It passes user to the slots' bind_user.
    /// It does not change the model, the seats, or the picture in this function.
    /// user is the login passed to the slots.
    /// It returns nothing.
    pub fn bind_palette_user(&mut self, user: &str) {
        // @aa-sdd L40 aetheris-plan-f-448.001.md FINESSE:f-448
        self.slots.bind_user(user);
    }

    /// The stored divider share.
    /// It passes per_mille to the divider's recall.
    /// It does not arm a save and does not change the picture or the seats.
    /// per_mille is the stored share passed to the divider.
    /// It returns nothing.
    pub fn recall_divider(&mut self, per_mille: u16) {
        self.divider.recall(per_mille);
    }

    /// The word of the open layout.
    /// It reads the layout kind's word and does not change the desk, the layout, or the seats.
    /// layout_word is not a parameter.
    /// It returns that word.
    pub fn layout_word(&self) -> &'static str {
        self.layout_kind.word()
    }

    /// The open layout, set from a word before any nodes are placed.
    /// An unknown word returns and leaves the open layout, the page, and the seats.
    /// A known word stores that kind, sets the strip page to 11 for layered, 13 for radial, or 12 for force, and stores the same kind and page as the held layout.
    /// It does not place seats and does not change the model.
    /// word is the layout name.
    /// It returns nothing.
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

    /// The seats read from stored rows.
    /// It clears the held seats.
    /// It skips an unknown layout word and skips an empty name.
    /// It groups the remaining seats by the layout word, and a repeated id in the same layout replaces that seat's x and y.
    /// It copies the open layout's held rows onto the showing seats and sets the seat hold when that copy exists.
    /// It clears the walk seats and drops the seat post.
    /// It does not change rows.
    /// rows is the list of layout word, painted id, x, and y.
    /// It returns nothing.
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
        // A loaded picture keeps the seats already held. The next walk has no canonical places yet.
        self.walk_seats = None;
        self.drop_seat_post();
    }

    /// The open seats as id, x, and y.
    /// It maps each showing seat to that triple and does not change the desk or the seats.
    /// seat_rows is not a parameter.
    /// It returns the triples.
    pub fn seat_rows(&self) -> Vec<(String, i32, i32)> {
        self.seats.iter().map(|seat| (seat.id.clone(), seat.x, seat.y)).collect()
    }

    /// The start of a load.
    /// It sets the relay flag, clears the dirty flag, clears the showing seats and the held seats, stores an empty walk list, and drops the seat post.
    /// It does not change the model or the zoom.
    /// It has no parameters.
    /// It returns nothing.
    pub(crate) fn begin_load(&mut self) {
        self.relay = true;
        self.seat_dirty = false;
        self.seats.clear();
        self.held_seats.clear();
        self.walk_seats = Some(Vec::new());
        self.drop_seat_post();
    }

    /// The end of a load.
    /// When the relay flag is clear it returns and leaves the desk.
    /// Otherwise it clears that flag and asks for a save.
    /// It does not move the seats.
    /// It has no parameters.
    /// It returns nothing.
    pub(crate) fn finish_load(&mut self) {
        if !self.relay {
            return;
        }
        self.relay = false;
        self.save_ask = true;
    }

    /// The divider share the operator just set, taken once.
    /// It returns whatever the divider's take_save returns.
    /// It does not change the seats or the picture.
    /// It has no parameters.
    /// It returns that share, or nothing when no save is waiting.
    pub fn take_divider_save(&mut self) -> Option<u16> {
        self.divider.take_save()
    }

    /// The type size the control bar seats.
    /// It stores points on the inspector and on the picture, and a value below 8 is stored as 8.
    /// It does not move the seats or change the pull-down names.
    /// points is the size the bar asked for.
    /// It returns nothing.
    pub fn seat_type(&mut self, points: i32) {
        let seated = if points < 8 { 8 } else { points };
        self.inspector.type_points = seated;
        self.picture.seat_type(seated);
    }

    /// The fill of this desk's user pull-down.
    /// It marks the fill in progress, stores the distinct names, and keeps selected only when that name is listed and is not empty.
    /// Otherwise it clears the shown name.
    /// It writes the hover tip from selected even when that name is not listed, then clears the fill mark.
    /// It does not increment the pick count and does not set a pick.
    /// names is the connected names.
    /// selected is the name to show, or empty to clear the index.
    /// It returns nothing.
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

    /// The combo listener.
    /// A fill in progress, or an empty name, returns and leaves the pick.
    /// Otherwise it stores name as the shown name and writes the hover tip.
    /// When the shown name was already name, or the desk has not heard a shell focus, it returns without a pick.
    /// Otherwise it increments the pick count, stores name as the chosen name, and sets the pick.
    /// It does not change the model or the seats.
    /// name is the name the combo reported.
    /// It returns nothing.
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

    /// The name chosen this frame, taken once.
    /// It takes the waiting pick and leaves the shown name, the tip, and the pick count.
    /// It has no parameters.
    /// It returns that name, or nothing when this frame did not choose.
    pub fn take_user_pick(&mut self) -> Option<String> {
        self.user_pick.take()
    }

    /// The model ask, taken once.
    /// It reads the model ask, clears it, and does not change the model or the note.
    /// It has no parameters.
    /// It returns whether MODEL was waiting.
    pub fn take_model_ask(&mut self) -> bool {
        let asked = self.model_ask;
        self.model_ask = false;
        asked
    }

    /// The load ask, taken once.
    /// It reads the load ask, clears it, and does not change the model or the seats.
    /// It has no parameters.
    /// It returns whether LOAD was waiting.
    pub fn take_load_ask(&mut self) -> bool {
        let asked = self.load_ask;
        self.load_ask = false;
        asked
    }

    /// The stop ask, taken once.
    /// It reads the stop ask, clears it, and does not change the model or the seats.
    /// It has no parameters.
    /// It returns whether STOP was waiting.
    pub fn take_stop_ask(&mut self) -> bool {
        let asked = self.stop_ask;
        self.stop_ask = false;
        asked
    }

    /// The save ask, taken once.
    /// It reads the save ask, clears it, and does not change the model or the seats.
    /// It has no parameters.
    /// It returns whether a completed act asked for a save.
    pub fn take_save_ask(&mut self) -> bool {
        let asked = self.save_ask;
        self.save_ask = false;
        asked
    }

    /// The keep ask, taken once.
    /// It reads the keep ask, clears it, and does not change the seats.
    /// It has no parameters.
    /// It returns whether a node drag asked to keep the seats.
    pub fn take_keep_ask(&mut self) -> bool {
        let asked = self.keep_ask;
        self.keep_ask = false;
        asked
    }

    /// The inspector filter word.
    /// It reads the filter and does not change the desk, the model, or the allow list.
    /// filter is not a parameter.
    /// It returns that word.
    pub fn filter(&self) -> &str {
        &self.filter
    }

    /// The selected cell window and the canvas cards.
    /// It stores window and seats, marks the sink seated, and fills the allow list when the filter is REICHENBACH.
    /// It does not change the picture seats or the page.
    /// window is the cell's model window.
    /// seats are the canvas cards the slot walk measures.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-428.001.md FINESSE:f-428
    // @aa-sdd L40 aetheris-plan-f-434.001.md FINESSE:f-434
    pub fn seat_sink(&mut self, window: i32, seats: Vec<crate::graph::sink::Seat>) {
        self.sink_window = window;
        self.sink_seats = seats;
        self.sink_seated = true;
        if self.filter == "REICHENBACH" {
            self.fill_reichenbach();
        }
    }

    /// The host allow list.
    /// It clears the list, then pushes each id that is not empty and not already kept.
    /// It does not change ids, the model, or the filter.
    /// ids is the list the host allowed.
    /// It returns nothing.
    pub fn allow(&mut self, ids: &[String]) {
        self.allowed.clear();
        for id in ids {
            if id.is_empty() || self.allowed.iter().any(|kept| kept == id) {
                continue;
            }
            self.allowed.push(id.clone());
        }
    }

    /// Whether one id is on the allow list.
    /// It is true when id equals a kept id.
    /// It does not change the list or the desk.
    /// id is the id to test.
    /// It returns that match.
    pub fn allowed(&self, id: &str) -> bool {
        self.allowed.iter().any(|kept| kept == id)
    }

    /// The allow list for the REICHENBACH lens.
    /// When the host has not seated a cell window it returns and leaves the list.
    /// On the egui thread it posts a sink job and leaves the last list.
    /// Otherwise it computes the allowed ids from the model, the window, and the sink seats, then stores that list.
    /// It does not change the filter or the picture seats.
    /// It has no parameters.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-434.001.md FINESSE:f-434
    fn fill_reichenbach(&mut self) {
        if !self.sink_seated {
            return;
        }
        if crate::lane::on_ui() {
            self.post_sink();
            return;
        }
        let ids = crate::graph::sink::allowed_ids(&self.model, self.sink_window, &self.sink_seats);
        self.allow(&ids);
    }

    /// One palette ink for a group.
    /// An empty group or an empty ink returns and leaves the palette.
    /// A group already stored replaces that ink.
    /// Any other pair is appended.
    /// It does not change the model colors or the slots.
    /// group is the palette group.
    /// ink is the color text.
    /// It returns nothing.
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

    /// The ink stored for one group.
    /// It finds the pair whose group equals group and does not change the palette.
    /// group is the group to read.
    /// It returns that ink, or nothing when the group is absent.
    pub fn stored(&self, group: &str) -> Option<&str> {
        self.palette.iter().find(|(held, _)| held == group).map(|(_, ink)| ink.as_str())
    }

    /// The yellow reason under the actions.
    /// It reads the caution and does not change the desk.
    /// caution_line is not a parameter.
    /// It returns that line, or nothing when the line is empty.
    pub fn caution_line(&self) -> Option<&str> {
        if self.caution.is_empty() {
            None
        } else {
            Some(self.caution.as_str())
        }
    }

    /// The intent ids the inspector lists.
    /// When the filter is REICHENBACH it keeps only ids that are in the allow list.
    /// Otherwise it keeps every intent id.
    /// It does not change the model, the filter, or the allow list.
    /// It has no parameters.
    /// It returns those ids.
    fn listed_intents(&self) -> Vec<String> {
        let reichenbach = self.filter == "REICHENBACH";
        let allowed: std::collections::HashSet<&str> = if reichenbach {
            self.allowed.iter().map(String::as_str).collect()
        } else {
            std::collections::HashSet::new()
        };
        self.model
            .intent_ids()
            .into_iter()
            .filter(|id| !reichenbach || allowed.contains(id.as_str()))
            .collect()
    }

    /// The user pull-down under the intent label.
    /// It clears the painted combo rect.
    /// When the parent bar or BB2 is closed it returns.
    /// It takes the closed combo width from the available column and returns when that width is below 1.
    /// It sets the font from the inspector type size, with a floor of 8, and centers the combo in the column.
    /// The combo lists the user names, a click on a name that is not already selected is passed to the combo listener, and the painted rect is stored.
    /// It does not change the model or the seats.
    /// ui is the column under the badge.
    /// It returns nothing.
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

    /// The graph generation a pour, a save, a clear, and a recall must match.
    /// It reads the generation and does not change the desk.
    /// generation is not a parameter.
    /// It returns that generation.
    pub(crate) fn generation(&self) -> u64 {
        self.generation
    }

    /// The next graph generation.
    /// It adds one to the generation with wrapping and does not change the model, the seats, or the mood hold.
    /// It has no parameters.
    /// It returns the generation it stored.
    // @aa-sdd L40 aetheris-plan-f-424.001.md FINESSE:f-424
    pub(crate) fn advance_generation(&mut self) -> u64 {
        self.generation = self.generation.wrapping_add(1);
        self.generation
    }

    /// A stored pour for this generation.
    /// A generation other than this desk's generation returns false before the model replace, before ignore_mood, and before the footer hold.
    /// When the stored model has at least one intent it replaces the desk model and absorbs seats.
    /// After that check, whether or not the model was replaced, it tells the model to ignore mood, holds the footer mood, and returns true.
    /// It does not change an older generation's desk.
    /// generation is the pour's generation.
    /// model is the stored graph.
    /// seats are the stored seat rows.
    /// It returns whether this pour landed.
    // @aa-sdd L40 aetheris-plan-f-424.001.md FINESSE:f-424
    pub(crate) fn land_poured(
        &mut self,
        generation: u64,
        model: GraphModel,
        seats: &[(String, String, i32, i32)],
    ) -> bool {
        if generation != self.generation {
            return false;
        }
        if model.intent_count() > 0 {
            self.model = model;
            self.absorb_seats(seats);
        }
        // @aa-sdd L40 aetheris-plan-f-399.001.md FINESSE:f-399
        self.model.ignore_mood();
        self.hold_mood();
        true
    }

    /// Whether a generation is the one this desk is on.
    /// It compares generation with the desk generation and does not change the desk or the model.
    /// generation is the generation to test.
    /// It returns that match.
    // @aa-sdd L40 aetheris-plan-f-424.001.md FINESSE:f-424
    pub(crate) fn recall_is_current(&self, generation: u64) -> bool {
        generation == self.generation
    }

    /// The hold that keeps a poured graph off the footer mood.
    /// It sets the mood hold and does not change the model or the seats.
    /// It has no parameters.
    /// It returns nothing.
    pub fn hold_mood(&mut self) {
        self.mood_held = true;
    }

    /// The release after the footer switch changes.
    /// It clears the mood hold and does not change the model.
    /// It has no parameters.
    /// It returns nothing.
    pub fn release_mood(&mut self) {
        self.mood_held = false;
    }

    /// The footer mood, seated only when this graph was not poured.
    /// When the mood hold is set it returns and leaves the model.
    /// Otherwise it splits mood_line into mood words and seats that mood on the model.
    /// It does not change the seats or the filter.
    /// mood_on is the footer switch.
    /// mood_line is the footer text.
    /// It returns nothing.
    pub fn seat_footer_mood(&mut self, mood_on: bool, mood_line: &str) {
        if self.mood_held {
            return;
        }
        let aims = crate::graph::model::mood_words(mood_line);
        self.model.seat_mood(&aims, mood_on, mood_line);
    }

    /// A quiet load.
    /// When mood_on is false it tells the model to ignore mood, arms a mood turn, and holds the footer.
    /// A true mood_on skips those three steps.
    /// It then vacates the model and begins the load.
    /// It does not change the zoom.
    /// mood_on is whether the footer mood is live.
    /// It returns nothing.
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

    /// The graph page.
    /// It polls a waiting page-10 place and the seat lane, seats the footer mood, fits the palette span, and seals palette ink onto the model.
    /// It syncs the layout mark and reseats.
    /// When a seat job or a sink job is waiting it asks egui to repaint.
    /// It paints the north bar with the strip for the current filter, runs a reported press, paints the caution, the intent badge, and the user pull-down, and records the bar rect.
    /// It opens a gap when the share row starts below the cursor.
    /// It uses the visible clip when that clip is at least one pixel in each direction, and otherwise the full row.
    /// It stores the share height, asks the divider for the picture width, and keeps eleven pixels for the bar.
    /// When the strip zoom changed it remembers the nodes in view, stores the zoom, fits the canvas, and keeps the zoom place.
    /// It fills the picture ground.
    /// On a home scroll it centers the graph, grows the canvas for off-view nodes, and queues a zero follow when none is set.
    /// A follow offset grows the canvas to cover the view, clears the stored scroll state, and scrolls to that offset.
    /// The picture paints with the REICHENBACH filter and the allow list, and this function takes the stroke.
    /// It records the scroll offset, the picture rect, and the scroll id, and paints the orange frame inset inside the portal.
    /// It paints the divider when the bar is at least one pixel, and the inspector when its width is at least one pixel.
    /// An inspector choice clears the note, chooses that id, and centers it.
    /// It paints the act menu and, when the note is not empty, the note label.
    /// When the palette chooser is open it paints that chooser and focuses a returned color index.
    /// It does not write a file.
    /// ui is the egui surface.
    /// mood_on is the footer switch.
    /// mood_line is the footer text.
    /// It returns nothing.
    pub fn ui(&mut self, ui: &mut egui::Ui, mood_on: bool, mood_line: &str) {
        self.poll_place();
        self.poll_lane();
        self.seat_footer_mood(mood_on, mood_line);
        self.slots.fit(crate::graph::picture::palette_span());
        self.palette_at = crate::graph::picture::seal_palette_with(
            &mut self.model,
            self.palette_at,
            crate::graph::picture::palette_span(),
            self.slots.inks(),
        );
        self.sync_layout_mark();
        self.reseat();
        if self.await_seat || self.await_sink {
            ui.ctx().request_repaint();
        }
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
                        let row_w = (full - 8.0).max(1.0);
                        ui.set_width(row_w);
                        ui.horizontal_top(|ui| {
                            ui.spacing_mut().item_spacing.x = 0.0;
                            let mark_w = 176.0;
                            let strip_w = (ui.available_width() - mark_w).max(1.0);
                            ui.vertical(|ui| {
                                ui.set_width(strip_w);
                                let filter = self.filter.clone();
                                let marked = self.marked_layout_word();
                                let pin_deep = self.act_deep(true);
                                let reject_deep = self.act_deep(false);
                                self.strip.ui(ui, &filter, marked, pin_deep, reject_deep, self.inspector.type_points);
                                if let Some(name) = self.strip.pressed.clone() {
                                    let before = self.filter.clone();
                                    self.press(&name);
                                    if self.filter != before {
                                        ui.ctx().request_repaint();
                                    }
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
                let full_row = ui.available_rect_before_wrap();
                let visible = full_row.intersect(ui.clip_rect());
                // The strip above can run past the window. The share row stays in the visible clip,
                // so a closed inspector keeps the 11 px bar on the right edge of the screen.
                // @aa-sdd L40 aetheris-plan-f-420.001.md FINESSE:f-420
                let row = if visible.width() >= 1.0 && visible.height() >= 1.0 {
                    visible
                } else {
                    full_row
                };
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
                        let reichenbach = self.filter == "REICHENBACH";
                        let allowed = self.allowed.clone();
                        self.picture.seat_page(self.strip.page);
                        self.picture.seat_filter(reichenbach, allowed);
                        let stroke = self.picture.ui(ui, &self.model, &self.seats, &picked);
                        self.take_stroke(stroke);
                        if self.pending_place.is_some() {
                            ui.ctx().request_repaint_after(std::time::Duration::from_millis(page_wait_ms()));
                        }
                    });
                    self.picture_offset = shown.state.unclamped_offset();
                    // The nudge lands after egui has scrolled. The pending offset is the view that holds that seat.
                    if let Some(pending) = self.follow_scroll {
                        self.picture_offset = pending;
                    }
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
                    let disabled: Vec<String> = names
                        .iter()
                        .filter(|id| self.model.disabled(id))
                        .cloned()
                        .collect();
                    if let Some((id, more)) =
                        self.inspector.ui(&mut inspector_ui, &names, &picked, &moods, &disabled)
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
        // @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
        if self.slots.is_open() {
            let ctx = ui.ctx().clone();
            // @aa-sdd L40 aetheris-plan-f-445.001.md FINESSE:f-445
            if let Some(index) = self.slots.ui(&ctx, &mut self.model) {
                self.focus_palette(index);
            }
        }
    }

    /// A color bar's selection.
    /// It asks the slots for the names that wear index.
    /// An empty name list returns and leaves the selection and the view.
    /// Otherwise it scrolls the last name to the center, then chooses each name, with the add flag set after the first.
    /// It does not change the slot inks.
    /// index is the color bar index.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-445.001.md FINESSE:f-445
    // @aa-sdd L40 aetheris-plan-f-449.001.md FINESSE:f-449
    // @aa-sdd L40 aetheris-plan-f-451.001.md FINESSE:f-451
    // @aa-sdd L40 aetheris-plan-f-452.001.md FINESSE:f-452
    // @aa-sdd L40 aetheris-plan-f-453.001.md FINESSE:f-453
    fn focus_palette(&mut self, index: i32) {
        let names = self.slots.names_for(&self.model, index);
        if names.is_empty() {
            return;
        }
        if let Some(last) = names.last() {
            let last = last.clone();
            self.scroll_node_to_center(&last);
        }
        for (at, id) in names.iter().enumerate() {
            self.choose(id, at > 0);
        }
    }

    /// One picture stroke applied to the desk.
    /// A nudge while the closer picture is open shifts that close seat.
    /// A nudge on the wide picture moves the seat group, marks the seats dirty, fits the canvas, queues a scroll that reveals the move, clears the note, and chooses the id.
    /// A pan moves the viewport and leaves the seats.
    /// A menu on an intent stores the menu point, marks that menu as born this frame, and chooses that id.
    /// On page 10, when the stroke is not an add-click and not a focus, a place on an intent waits half a second and a place elsewhere clicks the canvas, and this function then returns.
    /// A select clears the note.
    /// A focus clears the pending place and opens the closer picture.
    /// Any other select chooses the id, and a plain click on an already picked pinned intent toggles the pin and asks to save.
    /// A keep while the closer picture is closed marks the seats dirty.
    /// It then settles a finished drag.
    /// It does not write a file.
    /// stroke is the picture's report for this frame.
    /// It returns nothing.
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
                self.menu_born = true;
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
                        std::time::Instant::now() + std::time::Duration::from_millis(page_wait_ms()),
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
        if stroke.keep && self.focus_id.is_none() {
            self.seat_dirty = true;
        }
        self.settle_drag();
    }

    /// The picture's scroll offset.
    /// It reads the picture offset and does not change the desk or the zoom.
    /// view_offset is not a parameter.
    /// It returns that offset.
    pub fn view_offset(&self) -> egui::Vec2 {
        self.picture_offset
    }

    /// Whether this frame already owns the scroll.
    /// It is true when a home scroll is waiting or a follow offset is waiting.
    /// It does not change the desk.
    /// scroll_pending is not a parameter.
    /// It returns that flag.
    pub fn scroll_pending(&self) -> bool {
        self.home_scroll || self.follow_scroll.is_some()
    }

    /// The farthest scroll the canvas can hold.
    /// It subtracts the view size from the canvas size and floors each part at zero.
    /// It does not change the canvas or the view.
    /// view_room is not a parameter.
    /// It returns that room.
    pub fn view_room(&self) -> egui::Vec2 {
        egui::vec2(
            (self.picture.canvas_wide as f32 - self.view.x).max(0.0),
            (self.picture.canvas_high as f32 - self.view.y).max(0.0),
        )
    }

    /// The offset the next frame seats.
    /// It stores offset with each negative part replaced by zero.
    /// It does not change the zoom or the seats.
    /// offset is the scroll to seat.
    /// It returns nothing.
    pub fn place_view(&mut self, offset: egui::Vec2) {
        self.follow_scroll = Some(egui::vec2(offset.x.max(0.0), offset.y.max(0.0)));
    }

    /// A scroll from an unpainted press.
    /// It subtracts dx from the horizontal offset and dy from the vertical offset, floors each part at zero, and caps each part at the canvas room.
    /// It stores that offset as the next scroll.
    /// It does not change the seats.
    /// dx is the horizontal pointer move in screen pixels.
    /// dy is the vertical pointer move in screen pixels.
    /// It returns nothing.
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

    /// The screen point of one seat.
    /// It reads the drawn place and returns zero and zero when that place is missing.
    /// Otherwise it returns the picture's screen spot for that place.
    /// It does not change the desk.
    /// id is the seat to read.
    /// It returns the screen x and y.
    fn seat_screen(&self, id: &str) -> (f32, f32) {
        let Some((x, y)) = self.drawn_xy(id) else {
            return (0.0, 0.0);
        };
        self.picture.screen_spot(x, y)
    }

    /// The place the picture draws for one id.
    /// A close-ring place wins and is returned.
    /// While a closer picture is open, an id that picture does not show returns nothing.
    /// Otherwise it returns the x and y of the matching seat, or nothing when the id is not seated.
    /// It does not change the seats.
    /// id is the node to read.
    /// It returns that place.
    fn drawn_xy(&self, id: &str) -> Option<(i32, i32)> {
        if let Some(xy) = self.picture.close_xy(id) {
            return Some(xy);
        }
        if self.focus_id.is_some() && !self.model.shown(self.focus_id.as_deref(), id) {
            return None;
        }
        self.seats.iter().find(|seat| seat.id == id).map(|seat| (seat.x, seat.y))
    }

    /// The scroll after a zoom change.
    /// When prior is below 1, or the view is below one pixel in either direction, it returns.
    /// When a picked intent exists it scrolls that intent to the center.
    /// Otherwise it scrolls by the relative offset of prior.
    /// When an id in held has left the pane it centers the graph.
    /// It does not change the seats.
    /// prior is the zoom before the change.
    /// held is the ids that were inside the view.
    /// It returns nothing.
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

    /// The scroll that keeps the same picture point under the viewport center.
    /// It scales the old center by the new zoom over prior, then subtracts half the view.
    /// It does not change the offset or the zoom.
    /// prior is the zoom before the change.
    /// It returns the next horizontal and vertical offsets.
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

    /// The offset after the canvas grows to cover the view.
    /// It floors nx and ny at zero.
    /// When the offset plus the view is wider or taller than the canvas it grows the canvas, and it grows the remembered size when the new size is larger.
    /// It then caps the offset at the canvas room.
    /// It does not shrink the canvas and does not change the seats.
    /// nx is the horizontal offset.
    /// ny is the vertical offset.
    /// It returns the capped offset.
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

    /// The scroll stored for the next frame and for the current offset.
    /// It covers nx and ny, stores that vector as the follow scroll, and copies it onto the picture offset.
    /// It does not change the seats.
    /// nx is the horizontal offset.
    /// ny is the vertical offset.
    /// It returns nothing.
    fn place_scroll(&mut self, nx: f32, ny: f32) {
        let offset = self.cover_view(nx, ny);
        self.follow_scroll = Some(offset);
        self.picture_offset = offset;
    }

    /// The seat ids inside the viewport.
    /// When the view is below one pixel in either direction it returns an empty list.
    /// Otherwise it keeps each seat id that sits in the view.
    /// It does not change the seats or the offset.
    /// It has no parameters.
    /// It returns those ids.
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

    /// Whether a node that was inside has left.
    /// It is true when some id in held is still seated and is not in the view.
    /// It does not change the desk.
    /// held is the ids that were inside.
    /// It returns that test.
    fn left_the_pane(&self, held: &[String]) -> bool {
        held.iter().any(|id| {
            self.seats.iter().any(|seat| seat.id == *id) && !self.in_view(id)
        })
    }

    /// Whether a drawn seat sits in the viewport, with two pixels of slack.
    /// A missing drawn place returns false.
    /// Otherwise it subtracts the scroll offset from the screen spot and tests that point against the view, expanded by two pixels on each side.
    /// It does not change the desk.
    /// id is the seat to test.
    /// It returns that test.
    fn in_view(&self, id: &str) -> bool {
        let Some((x, y)) = self.drawn_xy(id) else {
            return false;
        };
        let (sx, sy) = self.picture.screen_spot(x, y);
        let x = sx - self.picture_offset.x;
        let y = sy - self.picture_offset.y;
        x >= -2.0 && y >= -2.0 && x < self.view.x + 2.0 && y < self.view.y + 2.0
    }

    /// The scroll that puts one node at the center of the view.
    /// When the view is below one pixel in either direction it returns.
    /// Up to three times it reads the drawn place, and when that place is left of or above the center it grows the picture pan and fits the canvas.
    /// It then scrolls so the screen spot sits at the center.
    /// It does not change the seats.
    /// id is the node to center.
    /// It returns nothing.
    fn scroll_node_to_center(&mut self, id: &str) {
        if self.view.x < 1.0 || self.view.y < 1.0 {
            return;
        }
        let zoom = self.picture.zoom.max(1);
        let half_w = self.view.x * 0.5;
        let half_h = self.view.y * 0.5;
        let scale = geom_of(zoom);
        for _ in 0..3 {
            let Some((x, y)) = self.drawn_xy(id) else {
                return;
            };
            let (sx, sy) = self.picture.spot(x, y);
            let zx = sx * scale;
            let zy = sy * scale;
            let mut nudged = false;
            if zx < half_w {
                let add = ((half_w - zx) / scale).round() as i32;
                if add >= 1 {
                    self.picture.pan_x += add;
                    nudged = true;
                }
            }
            if zy < half_h {
                let add = ((half_h - zy) / scale).round() as i32;
                if add >= 1 {
                    self.picture.pan_y += add;
                    nudged = true;
                }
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

    /// The scroll that puts the cluster midpoint at the center of the view.
    /// When the view is below one pixel, or the cluster spot is missing, it returns.
    /// Up to three times it grows the picture pan when the spot is left of or above the center, and fits the canvas.
    /// It then scrolls so that spot sits at the center.
    /// It does not change the seats.
    /// It has no parameters.
    /// It returns nothing.
    fn center_graph(&mut self) {
        if self.view.x < 1.0 || self.view.y < 1.0 || self.cluster_spot().is_none() {
            return;
        }
        let zoom = self.picture.zoom.max(1);
        let half_w = self.view.x * 0.5;
        let half_h = self.view.y * 0.5;
        let scale = geom_of(zoom);
        for _ in 0..3 {
            let Some((spot_x, spot_y)) = self.cluster_spot() else {
                return;
            };
            let zx = spot_x as f32 * scale;
            let zy = spot_y as f32 * scale;
            let mut nudged = false;
            if zx < half_w {
                let add = ((half_w - zx) / scale).round() as i32;
                if add >= 1 {
                    self.picture.pan_x += add;
                    nudged = true;
                }
            }
            if zy < half_h {
                let add = ((half_h - zy) / scale).round() as i32;
                if add >= 1 {
                    self.picture.pan_y += add;
                    nudged = true;
                }
            }
            self.picture.fit_canvas(&self.model, &self.seats, self.view);
            if !nudged {
                break;
            }
        }
        let Some((spot_x, spot_y)) = self.cluster_spot() else {
            return;
        };
        self.place_scroll(spot_x as f32 * scale - half_w, spot_y as f32 * scale - half_h);
    }

    /// The canvas growth for a node outside the viewport.
    /// When the view is below one pixel it returns.
    /// It fits the canvas, then for each drawn screen spot that is outside the view it extends the far edge by a 32 pixel margin.
    /// It raises the canvas width and height when the far edge is larger, and raises the remembered grown size to match.
    /// It does not shrink the canvas and does not move the seats.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The screen spots of the seats the picture draws.
    /// It skips a seat with no drawn place and pushes the screen spot of each other seat.
    /// It does not change the seats.
    /// It has no parameters.
    /// It returns those spots.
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

    /// The midpoint of the drawn seats.
    /// It tracks the minimum and maximum layout spots of seats that have a drawn place.
    /// When none do, it returns nothing.
    /// Otherwise it returns the average of the minimum and maximum on each axis.
    /// It does not change the seats.
    /// It has no parameters.
    /// It returns that midpoint.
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

    /// The selection change for one id.
    /// When more is false it replaces the pick with id and selects id when id is an intent.
    /// When more is true and id is already picked it removes that id and, if it was selected, selects the last remaining intent.
    /// When more is true and id is new it appends id and selects it when it is an intent.
    /// It then rebuilds the meat-word list from the pick.
    /// It does not move the seats.
    /// id is the id to choose.
    /// more is true when the click adds to the selection.
    /// It returns nothing.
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

    /// The last picked id that is an intent.
    /// It walks the pick from the end and does not change the selection.
    /// It has no parameters.
    /// It returns that id, or nothing when no picked id is an intent.
    fn last_intent(&self) -> Option<String> {
        self.picked.iter().rev().find(|id| self.model.has_intent(id)).cloned()
    }

    /// The meat words in the selection.
    /// It keeps each picked id that is not an intent and is a node, and replaces the word list with that result.
    /// It does not change the pick or the model.
    /// It has no parameters.
    /// It returns nothing.
    fn sync_words(&mut self) {
        self.words = self
            .picked
            .iter()
            .filter(|id| !self.model.has_intent(id) && self.model.is_node(id))
            .cloned()
            .collect();
    }

    /// An inspector click brought to the middle of the view.
    /// When id is not an intent, or is not picked, it returns and leaves the scroll.
    /// Otherwise it scrolls that node to the center.
    /// It does not change the zoom or the seats.
    /// id is the intent to center.
    /// It returns nothing.
    fn center(&mut self, id: &str) {
        if !self.model.has_intent(id) || !self.picked.iter().any(|kept| kept == id) {
            return;
        }
        self.scroll_node_to_center(id);
    }

    /// The closer picture for one intent.
    /// When id is not an intent it returns.
    /// It keeps the zoom.
    /// On the first open it stores the current layout and the page for that layout, and holds the picture frame.
    /// When id is a new focus it advances the focus wave and clears the focus layout name.
    /// It stores the focus, chooses id, shows the held page, and places the close ring.
    /// On an opening it lays out that neighborhood with the open layout.
    /// On the same intent it only syncs the layout mark.
    /// It then centers id.
    /// It does not change the stored wide-picture seats.
    /// id is the intent to open.
    /// It returns nothing.
    fn focus(&mut self, id: &str) {
        if !self.model.has_intent(id) {
            return;
        }
        let zoom = self.picture.zoom;
        if self.focus_id.is_none() {
            self.held_layout = self.layout_kind;
            // @aa-sdd L40 aetheris-plan-f-426.001.md FINESSE:f-426
            // Pages 1 through 8 hide layered, force, and radial. The closer picture shows them.
            self.held_page = match self.layout_kind {
                layout::LayoutKind::Layered => 11,
                layout::LayoutKind::Radial => 13,
                layout::LayoutKind::Force => 12,
            };
            self.picture.hold_frame(self.picture_offset);
        }
        let opening = self.focus_id.as_deref() != Some(id);
        if opening {
            self.focus_wave += 1;
            self.focus_layout = None;
        }
        self.focus_id = Some(id.to_string());
        self.choose(id, false);
        self.strip.page = self.held_page;
        self.picture.place_close(&self.model, &self.seats, id);
        self.picture.zoom = zoom;
        if opening {
            // @aa-sdd L40 aetheris-plan-f-436.001.md FINESSE:f-436
            // The opening seats are the held layout. A second call on the same intent keeps a drag.
            self.show_focus_layout(self.layout_kind);
        } else {
            self.sync_layout_mark();
        }
        self.center(id);
    }

    /// Clear Turns on this desk.
    /// It remembers seated bare mood intents and whether mood is live, vacates the model, and adds back each bare mood intent the vacant model dropped.
    /// A bare mood intent added back while mood is not live is excluded.
    /// It clears the showing seats and the held seats, clears the dirty and relay flags, stores an empty walk list, zeros the inspector pending count, and releases the closer picture.
    /// When the mood is not new it seats the mood line again.
    /// It does not change the zoom, the filter, or the user pull-down.
    /// It has no parameters.
    /// It returns nothing.
    pub(crate) fn zero_showing(&mut self) {
        // @aa-sdd L40 aetheris-plan-f-310.001.md FINESSE:f-310
        // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
        let kept = crate::graph::walk::seated_bare_mood(&self.model);
        let live = self.model.mood_live();
        self.model.vacant();
        for id in kept {
            if self.model.has_intent(&id) {
                continue;
            }
            self.model.add_intent(&id);
            if !live {
                let _ = self.model.set_excluded(&id, true);
            }
        }
        self.seats.clear();
        self.held_seats.clear();
        self.seat_dirty = false;
        self.relay = false;
        self.walk_seats = Some(Vec::new());
        self.inspector.pending = 0;
        self.release_focus();
        // @aa-sdd L40 aetheris-plan-f-463.001.md FINESSE:f-463
        // Clear Turns replaces a seated mood line. An unborn aim stays off. An empty line leaves none.
        if !self.model.mood_new() {
            let line = self.model.mood_line().to_string();
            let on = self.model.mood_live();
            let words = crate::graph::model::mood_words(&line);
            self.model.seat_mood(&words, on, &line);
        }
    }

    /// The return from the closer picture.
    /// When no focus is open it returns.
    /// It restores the held page and the held layout, advances the focus wave, and clears the focus layout name and the focus id.
    /// A held frame offset is restored onto the scroll.
    /// It clears the quiet layout mark.
    /// It does not change the zoom or the stored seats.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The layout button the bar marks.
    /// A page outside 10 through 13 marks none. The opening ring marks none.
    /// A closer choice marks that layout. An open picture marks the layout that stores the seats.
    /// It does not paint and it does not change the page.
    /// It returns `LAYERED`, `FORCE`, `RADIAL`, or nothing.
    fn marked_layout_word(&self) -> Option<&'static str> {
        if !(10..=13).contains(&self.strip.page) || self.strip.layout_quiet {
            return None;
        }
        if let Some(name) = self.focus_layout.as_deref() {
            return match name {
                "layered" => Some("LAYERED"),
                "force" => Some("FORCE"),
                "radial" => Some("RADIAL"),
                _ => None,
            };
        }
        Some(self.layout_kind.word())
    }

    /// Whether PIN or REJECT should wear the deep red fill.
    /// It skips a picked id the model does not still hold. An empty remaining pick is not deep.
    /// Deep is true when at least one intent remains and every remaining intent is already pinned, or already rejected.
    /// `pin` true reads the pin mark. False reads the reject mark.
    /// It does not change the model. It returns that flag.
    fn act_deep(&self, pin: bool) -> bool {
        let mut any = false;
        let mut all = true;
        for id in &self.picked {
            if !self.model.has_intent(id) {
                continue;
            }
            any = true;
            let on = if pin {
                self.model.pinned(id)
            } else {
                self.model.rejected(id)
            };
            if !on {
                all = false;
            }
        }
        any && all
    }

    /// The strip page that matches the closer picture.
    /// When a focus layout name is set it shows page 11 for layered, 13 for radial, and 12 otherwise, and clears the quiet mark.
    /// When a focus is open and no layout name is set it shows the held page and marks the layout quiet.
    /// Otherwise it clears the quiet mark.
    /// It does not change the seats or the wide layout kind.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The neighborhood laid out for the closer picture.
    /// When no focus is open it returns.
    /// It places the close ring, reads the focus anchor, advances the focus wave, and stores the layout name.
    /// It places kind on a copy of the shown neighborhood and seats the close picture so the focus stays on the anchor.
    /// It syncs the layout mark and centers the graph.
    /// It does not replace the wide-picture seats.
    /// kind is the layout to apply to the neighborhood.
    /// It returns nothing.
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
        let placed = layout::place(kind, &copy, Some(&focus), self.inspector.type_points);
        let (fx, fy) = placed
            .iter()
            .find(|seat| seat.id == focus)
            .map(|seat| (seat.x, seat.y))
            .unwrap_or((0, 0));
        self.picture.seat_focus(&placed, anchor_x - fx, anchor_y - fy);
        self.sync_layout_mark();
        self.center_graph();
    }

    /// A model of the open neighborhood.
    /// When no focus is open it returns a new empty model for the same conversation.
    /// Otherwise it copies the focus, each other intent the focus shows, the meat words those intents show, and any shown meat word that no copied intent already holds.
    /// It then copies edges whose both ends are in that set.
    /// It does not change the desk model.
    /// It has no parameters.
    /// It returns that copy.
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

    /// The act menu at the stored point.
    /// When no menu is open it returns.
    /// It paints Include or Exclude from the selected id's excluded flag, and Color.
    /// A click on Include or Exclude runs that act and closes the menu.
    /// A click on Color colors the selection and closes the menu.
    /// A click outside the menu closes it. The click that opened the menu does not close it.
    /// Escape closes the menu.
    /// ui is the egui surface.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-472.001.md FINESSE:f-472
    fn paint_menu(&mut self, ui: &mut egui::Ui) {
        let Some((id, pos)) = self.menu.clone() else {
            self.menu_born = false;
            return;
        };
        let born = self.menu_born;
        self.menu_born = false;
        let mut close = false;
        let mut act = None;
        let shown = egui::Area::new(egui::Id::new("graph-act-menu"))
            .order(egui::Order::Foreground)
            .fixed_pos(pos)
            .show(ui.ctx(), |ui| {
                egui::Frame::popup(ui.style()).show(ui, |ui| {
                    let word = if self.model.excluded(&id) { "Include" } else { "Exclude" };
                    let mut item = ui.button(word);
                    if word == "Include" {
                        // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
                        item = item.on_hover_text("Include. Seat I on the cards this include releases.");
                    }
                    if word == "Exclude" {
                        // @aa-sdd L40 aetheris-plan-f-465.001.md FINESSE:f-465
                        item = item.on_hover_text("Exclude. Seat E on the cards this intent names.");
                    }
                    if item.clicked() {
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
        if !born && shown.response.clicked_elsewhere() {
            close = true;
        }
        let escape = ui.input_mut(|input| input.consume_key(egui::Modifiers::NONE, egui::Key::Escape));
        if escape {
            close = true;
        }
        if close {
            self.menu = None;
        }
    }

    /// Include or exclude for the selected intent.
    /// When nothing is selected it stores the model's exclude block, or the sentence that exclude acts on an intent, and returns.
    /// A block from the model is stored and it returns.
    /// Otherwise it includes an excluded id or excludes the id, clears the caution, and asks to save.
    /// It does not change the seats.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The stored intent color applied to the selection.
    /// When the selection is missing or is not an intent it stores the model's color block, or the sentence that color acts on an intent, and returns.
    /// When no intent ink is stored it stores the sentence that asks for a palette color and returns.
    /// Otherwise it sets that ink on the intent and clears the caution.
    /// It does not ask to save.
    /// It has no parameters.
    /// It returns nothing.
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

    /// Split on the picked meat words.
    /// It rebuilds the meat-word list.
    /// When no meat word is picked it stores the model's split block, or the sentence that split acts on a meat word, and returns false.
    /// Otherwise it splits each word the model allows, keeps the first block as the caution, and clears the caution when none blocked.
    /// It does not move the seats.
    /// It has no parameters.
    /// It returns whether any split ran.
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

    /// Merge on the picked meat words.
    /// It rebuilds the meat-word list.
    /// When fewer than two meat words are picked it stores the model's merge block, or the sentence that merge acts on two meat words, and returns false.
    /// Otherwise it merges each later word into the first when the model allows it, keeps the first block as the caution, and clears the caution when none blocked.
    /// It does not move the seats.
    /// It has no parameters.
    /// It returns whether any merge ran.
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

    /// Promote on the picked meat words.
    /// It rebuilds the meat-word list.
    /// When no meat word is picked it stores the first block from the picked intents, or a block with no id when no intent was picked, and returns false.
    /// Otherwise it promotes each word the model allows, seats that new intent apart from its old home, keeps the first block as the caution, and clears the caution when none blocked.
    /// When a promote runs while the closer picture is open, it lays that neighborhood out again so the new intent leaves the meat seat.
    /// It has no parameters.
    /// It returns whether any promote ran.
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
        if any {
            self.reseat_close();
        }
        any
    }

    /// The closer picture after a promote.
    /// When no focus is open it returns and leaves the close ring.
    /// Otherwise it drops that ring and lays the neighborhood out again.
    /// The layout is the stored focus layout, or the wide layout when none is stored.
    /// The new intent leaves the meat seat, so the next meat word stays outside that ring.
    /// The wide seats stay. The focus stays.
    /// It has no parameters.
    /// It returns nothing.
    fn reseat_close(&mut self) {
        if self.focus_id.is_none() {
            return;
        }
        let kind = self
            .focus_layout
            .as_deref()
            .and_then(layout::kind_of)
            .unwrap_or(self.layout_kind);
        // @aa-sdd L40 aetheris-plan-f-468.001.md FINESSE:f-468
        // The promoted word is an intent still sitting on the meat seat. That ring covers the next word.
        self.picture.drop_cluster();
        self.show_focus_layout(kind);
    }

    /// Demote on the picked intents.
    /// It skips an id that is not an intent.
    /// A block is kept as the first caution and that id is skipped.
    /// A demote that runs drops the id from the pick, repairs the selection, and notes a release when that id is the focus.
    /// It rebuilds the meat-word list, releases the closer picture when needed, and stores a block when no intent was seen.
    /// It clears the caution when none blocked.
    /// It does not place seats.
    /// It has no parameters.
    /// It returns whether any demote ran.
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

    /// Pin or reject on the picked intents.
    /// A true pin uses the pin act and the Pin title.
    /// A false pin uses the reject act and the Reject title.
    /// It skips an id that is not an intent.
    /// A block is kept as the first caution.
    /// Otherwise it pins or rejects the id.
    /// When no intent was seen it stores the model's block, or a sentence that the act needs an intent.
    /// It clears the caution when none blocked.
    /// It does not move the seats and does not ask to save.
    /// pin is true to pin and false to reject.
    /// It returns whether any mark ran.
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

    /// The new intent placed beside the intent that held the word.
    /// When home is absent, or when home equals id, it returns and leaves the seats.
    /// Otherwise the gap is the two diameters plus 48, and at least 96. The same gap is used on every layout.
    /// For force, layered, and radial, a layout that has no seat for home is skipped.
    /// The open layout moves id to the home's y and to the home's x plus that gap, or appends that seat, and sets the seat hold.
    /// A held copy of a layout drops the old row for id and appends the apart seat. A layout with no held copy is left alone.
    /// id is the new intent.
    /// home is the intent that held the word.
    /// It returns nothing.
    fn seat_apart(&mut self, id: &str, home: Option<&str>) {
        let Some(home) = home else {
            return;
        };
        if home == id {
            return;
        }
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
        // @aa-sdd L40 aetheris-plan-f-465.001.md FINESSE:f-465
        let open = self.layout_kind.word();
        for word in ["FORCE", "LAYERED", "RADIAL"] {
            let home_at = if word == open {
                self.seats
                    .iter()
                    .find(|seat| seat.id == home)
                    .map(|seat| (seat.x, seat.y))
            } else {
                self.copy_held(word).and_then(|rows| {
                    rows.iter()
                        .find(|seat| seat.id == home)
                        .map(|seat| (seat.x, seat.y))
                })
            };
            let Some((hx, hy)) = home_at else {
                continue;
            };
            let px = hx + gap;
            let py = hy;
            if word == open {
                if let Some(seat) = self.seats.iter_mut().find(|seat| seat.id == id) {
                    seat.x = px;
                    seat.y = py;
                } else {
                    self.seats.push(crate::graph::layout::Seat {
                        id: id.to_string(),
                        x: px,
                        y: py,
                    });
                }
                self.seat_hold = true;
            }
            self.rewrite_held(word, id, px, py);
        }
    }

    /// One id replaced in the held rows for a layout word.
    /// A word with no held rows returns. The other rows stay in order. The id is dropped and appended at the new x and y.
    /// The showing seats are not written here.
    /// word is the layout word. id is the row to replace. px is the horizontal seat. py is the vertical seat.
    /// It returns nothing.
    fn rewrite_held(&mut self, word: &str, id: &str, px: i32, py: i32) {
        let Some(slot) = self.held_seats.iter_mut().find(|(held, _)| held == word) else {
            return;
        };
        slot.1.retain(|row| row.id != id);
        slot.1.push(crate::graph::layout::Seat {
            id: id.to_string(),
            x: px,
            y: py,
        });
    }

    /// The yellow caution under the strip.
    /// When the caution is empty it returns and paints nothing.
    /// Otherwise it paints a brown frame and the caution text at the inspector type size, and a size below 8 is painted at 8.
    /// It does not change the caution text.
    /// ui is the column under the strip.
    /// It returns nothing.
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

    /// The waiting page-10 click.
    /// When the pending time has been reached it finishes the place.
    /// Otherwise it leaves the pending click.
    /// It has no parameters.
    /// It returns nothing.
    fn poll_place(&mut self) {
        let due = self
            .pending_place
            .as_ref()
            .is_some_and(|(_, _, when)| std::time::Instant::now() >= *when);
        if due {
            self.finish_place();
        }
    }

    /// The page-10 click after the wait.
    /// It takes the pending point and, when one was stored, clicks the canvas at that x and y.
    /// It leaves the page when nothing is pending.
    /// It has no parameters.
    /// It returns nothing.
    fn finish_place(&mut self) {
        let Some((x, y, _)) = self.pending_place.take() else {
            return;
        };
        self.click_canvas(x, y);
    }

    /// A page-10 click turned into a force layout.
    /// When the page is not 10 it returns.
    /// It sets the layout to force, sets the page to 1, places force seats at x and y, remembers those seats, asks to save, holds the seats, and clears the pending place.
    /// It does not change the zoom.
    /// x is the canvas x.
    /// y is the canvas y.
    /// It returns nothing.
    fn click_canvas(&mut self, x: i32, y: i32) {
        if self.strip.page != 10 {
            return;
        }
        self.layout_kind = layout::LayoutKind::Force;
        self.strip.page = 1;
        self.seats = layout::place_force(&self.model, x, y, self.inspector.type_points);
        self.remember_active();
        self.save_ask = true;
        self.seat_hold = true;
        self.pending_place = None;
    }

    /// The focus id for a layout place.
    /// It uses the first picked intent.
    /// A radial layout uses that id, or the first intent when none is picked.
    /// Any other layout uses only the picked intent.
    /// It does not change the selection.
    /// kind is the layout.
    /// It returns that id, or nothing when a non-radial layout has no picked intent.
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

    /// A numbered page.
    /// Page 9, and any page outside 1 through 13, returns and leaves the page.
    /// Otherwise it advances the focus wave, clears the focus layout name, and stores next.
    /// Pages 11, 12, and 13 seat layered, force, and radial.
    /// Any other accepted page only changes the strip page.
    /// next is the page number.
    /// It returns nothing.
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

    /// One layout applied to the wide picture.
    /// When the open layout differs from kind it remembers the active seats first.
    /// It stores kind and page, places that layout, and when held seats for that word exist and are not empty it lays them over the fresh seats and clears the note.
    /// Otherwise it stores the fresh seats, remembers them, asks to save, and clears the note.
    /// kind is the layout.
    /// page is the strip page for that layout.
    /// It returns nothing.
    fn seat_layout(&mut self, kind: layout::LayoutKind, page: i32) {
        if self.layout_kind != kind {
            self.remember_active();
        }
        self.layout_kind = kind;
        self.strip.page = page;
        let focus = self.layout_focus(kind);
        let fresh = layout::place(kind, &self.model, focus.as_deref(), self.inspector.type_points);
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

    /// The open layout placed again.
    /// When a closer picture is open it lays that picture out again and returns.
    /// The wide picture forgets the held seats for this layout word, places the layout, and remembers the seats.
    /// It asks to save, zeros the picture pan and shift, ends a drag, clears the dirty flag, asks for a home scroll, clears a follow offset and the note, and keeps a bare mood intent.
    /// It does not change the page and it does not change the zoom.
    /// It has no parameters.
    /// It returns nothing.
    fn reset_layout(&mut self) {
        if self.focus_id.is_some() {
            // @aa-sdd L40 aetheris-plan-f-478.001.md FINESSE:f-478
            self.reset_neighborhood();
            return;
        }
        self.forget_word(self.layout_kind.word());
        // @aa-sdd L40 aetheris-plan-f-465.001.md FINESSE:f-465
        // The page stays. The open layout is placed again.
        let focus = self.layout_focus(self.layout_kind);
        self.seats = layout::place(self.layout_kind, &self.model, focus.as_deref(), self.inspector.type_points);
        self.remember_active();
        self.save_ask = true;
        self.picture.pan_x = 0;
        self.picture.pan_y = 0;
        self.picture.shift_x = 0;
        self.picture.shift_y = 0;
        self.picture.end_drag();
        self.seat_dirty = false;
        self.home_scroll = true;
        self.follow_scroll = None;
        self.note.clear();
        // @aa-sdd L40 aetheris-plan-f-418.001.md FINESSE:f-418
        self.keep_open_mood();
    }

    /// The closer picture laid out again.
    /// When no focus is open it returns.
    /// A chosen layout lays that layout on the neighborhood and keeps the focus anchor.
    /// The opening ring drops a drag and places the ring from the stored wide seats.
    /// The zoom is put back. The wide seats stay. The focus stays. The page stays.
    /// It does not ask for a home scroll and it does not forget the wide seats.
    /// It has no parameters.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-478.001.md FINESSE:f-478
    fn reset_neighborhood(&mut self) {
        let Some(focus) = self.focus_id.clone() else {
            return;
        };
        let zoom = self.picture.zoom;
        if let Some(name) = self.focus_layout.clone() {
            let kind = match name.as_str() {
                "radial" => layout::LayoutKind::Radial,
                "force" => layout::LayoutKind::Force,
                _ => layout::LayoutKind::Layered,
            };
            self.show_focus_layout(kind);
        } else {
            self.picture.drop_cluster();
            self.picture.place_close(&self.model, &self.seats, &focus);
            self.center_graph();
        }
        self.picture.zoom = zoom;
    }

    /// A bare mood intent kept after the layout is reset.
    /// When none is seated it returns.
    /// It adds each missing mood intent.
    /// When nothing was added and every kept id already has a seat it returns.
    /// Otherwise it places the open layout again and remembers those seats.
    /// It does not change the page.
    /// It has no parameters.
    /// It returns nothing.
    fn keep_open_mood(&mut self) {
        let kept = crate::graph::walk::seated_bare_mood(&self.model);
        if kept.is_empty() {
            return;
        }
        let mut added = false;
        for id in &kept {
            if !self.model.has_intent(id) {
                self.model.add_intent(id);
                added = true;
            }
        }
        let missing = kept.iter().any(|id| !self.seats.iter().any(|seat| &seat.id == id));
        if !added && !missing {
            return;
        }
        let focus = self.layout_focus(self.layout_kind);
        self.seats = layout::place(self.layout_kind, &self.model, focus.as_deref(), self.inspector.type_points);
        self.remember_active();
    }

    /// One landed turn placed on the seats.
    /// An empty painted-id list clears the seats, stores an empty walk list, remembers that, and returns.
    /// Otherwise it places the open layout.
    /// An id missing from the prior seats is marked to move.
    /// When a walk baseline exists, an id whose canonical place differs from the fresh place, or that has no canonical place, is also marked to move.
    /// Each meat word of a moved intent is marked to move as well.
    /// A moved id keeps the meat seat from that move.
    /// An unmoved id keeps its prior x and y.
    /// Any other fresh row is copied.
    /// It separates overlaps, stores the fresh places as the walk seats, and remembers the active seats.
    /// It does not change the model.
    /// It has no parameters.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-423.001.md FINESSE:f-423
    pub(crate) fn land_walk(&mut self) {
        let ids = painted_ids(&self.model);
        if ids.is_empty() {
            self.seats.clear();
            self.walk_seats = Some(Vec::new());
            self.remember_active();
            return;
        }
        let prior = self.seats.clone();
        let baseline = self.walk_seats.is_some();
        let canon = self.walk_seats.clone().unwrap_or_default();
        let focus = self.layout_focus(self.layout_kind);
        let fresh = layout::place(self.layout_kind, &self.model, focus.as_deref(), self.inspector.type_points);
        let mut move_ids = Vec::new();
        for row in &fresh {
            if !prior.iter().any(|seat| seat.id == row.id) {
                move_ids.push(row.id.clone());
                continue;
            }
            if !baseline {
                continue;
            }
            match canon.iter().find(|seat| seat.id == row.id) {
                Some(old) if old.x == row.x && old.y == row.y => {}
                _ => move_ids.push(row.id.clone()),
            }
        }
        let homes: Vec<String> = move_ids
            .iter()
            .filter(|id| self.model.has_intent(id))
            .cloned()
            .collect();
        for id in homes {
            let Some(node) = self.model.intent(&id) else {
                continue;
            };
            for word in &node.words {
                if !move_ids.iter().any(|held| held == &word.word) {
                    move_ids.push(word.word.clone());
                }
            }
        }
        let mut chosen = Vec::new();
        for row in &fresh {
            if move_ids.iter().any(|id| id == &row.id) {
                chosen.push(kept_meat(&self.model, &prior, &fresh, &move_ids, row));
                continue;
            }
            if let Some(was) = prior.iter().find(|seat| seat.id == row.id) {
                chosen.push(Seat {
                    id: row.id.clone(),
                    x: was.x,
                    y: was.y,
                });
                continue;
            }
            chosen.push(row.clone());
        }
        self.seats = chosen;
        self.separate_overlaps(&prior, &fresh);
        self.walk_seats = Some(fresh);
        self.remember_active();
    }

    /// A family that stayed on its prior point and now overlaps, moved to the fresh place.
    /// It passes at most once per fresh seat.
    /// For each fresh row that still has a prior seat, still sits on that prior point, and overlaps another node, it seats that family from fresh.
    /// It stops when a pass moves nothing.
    /// It does not change prior or fresh.
    /// prior is the seats before this place.
    /// fresh is the layout just computed.
    /// It returns nothing.
    fn separate_overlaps(&mut self, prior: &[Seat], fresh: &[Seat]) {
        let guard = fresh.len();
        for _pass in 0..guard {
            let mut moved = false;
            for row in fresh {
                let Some(was) = prior.iter().find(|seat| seat.id == row.id) else {
                    continue;
                };
                let stayed = self
                    .seats
                    .iter()
                    .find(|seat| seat.id == row.id)
                    .map(|seat| (seat.x, seat.y));
                let Some((x, y)) = stayed else {
                    continue;
                };
                if x != was.x || y != was.y {
                    continue;
                }
                if !self.overlaps_another(&row.id) {
                    continue;
                }
                self.seat_family(&row.id, fresh);
                moved = true;
            }
            if !moved {
                return;
            }
        }
    }

    /// One id and its meat words moved to the fresh places.
    /// It seats id when fresh has that id.
    /// When id is not an intent it returns.
    /// Otherwise it seats each meat word of that intent at the fresh place.
    /// It does not add a seat the seat update cannot find.
    /// id is the intent or word to move.
    /// fresh is the layout just computed.
    /// It returns nothing.
    fn seat_family(&mut self, id: &str, fresh: &[Seat]) {
        if let Some(at) = fresh.iter().find(|seat| seat.id == id) {
            self.seat_on(id, at.x, at.y);
        }
        if !self.model.has_intent(id) {
            return;
        }
        let words: Vec<(String, i32, i32)> = self
            .model
            .intent(id)
            .map(|node| {
                node.words
                    .iter()
                    .filter_map(|word| {
                        fresh
                            .iter()
                            .find(|seat| seat.id == word.word)
                            .map(|seat| (word.word.clone(), seat.x, seat.y))
                    })
                    .collect()
            })
            .unwrap_or_default();
        for (word, x, y) in words {
            self.seat_on(&word, x, y);
        }
    }

    /// One existing seat moved to a point.
    /// When id is seated it sets that seat's x and y.
    /// When id is missing it leaves the seats.
    /// It does not add a seat.
    /// id is the seat to move.
    /// x is the new x.
    /// y is the new y.
    /// It returns nothing.
    fn seat_on(&mut self, id: &str, x: i32, y: i32) {
        if let Some(seat) = self.seats.iter_mut().find(|seat| seat.id == id) {
            seat.x = x;
            seat.y = y;
        }
    }

    /// Whether one node's box hits a node outside its family.
    /// A missing span returns false.
    /// An intent's family is itself.
    /// A meat word's family is its tether.
    /// It skips that family intent, tests every other intent box, and tests every meat word except id.
    /// The first hit returns true.
    /// It does not move the seats.
    /// id is the node to test.
    /// It returns that hit.
    fn overlaps_another(&self, id: &str) -> bool {
        let Some(mine) = self.span_of(id) else {
            return false;
        };
        let home = if self.model.has_intent(id) {
            Some(id.to_string())
        } else {
            self.model.tether(id).map(str::to_string)
        };
        for intent in self.model.intent_ids() {
            if home.as_deref() == Some(intent.as_str()) {
                continue;
            }
            if intent != id {
                if let Some(other) = self.span_of(&intent) {
                    if hits(mine, other) {
                        return true;
                    }
                }
            }
            let words = self
                .model
                .intent(&intent)
                .map(|node| node.words.iter().map(|word| word.word.clone()).collect::<Vec<_>>())
                .unwrap_or_default();
            for word in words {
                if word == id {
                    continue;
                }
                if let Some(other) = self.span_of(&word) {
                    if hits(mine, other) {
                        return true;
                    }
                }
            }
        }
        false
    }

    /// The box of one seat.
    /// A missing seat returns nothing.
    /// An intent box uses the gathered reach.
    /// A meat word uses reach zero.
    /// It builds left, top, right, and bottom around the seat from that box.
    /// It does not change the seat.
    /// id is the node to measure.
    /// It returns that box.
    fn span_of(&self, id: &str) -> Option<[i32; 4]> {
        let seat = self.seats.iter().find(|seat| seat.id == id)?;
        let intent = self.model.has_intent(id);
        let reached = if intent {
            layout::gather(&self.model, id)
        } else {
            0
        };
        let box_of = layout::box_of(id, intent, reached, self.inspector.type_points);
        Some([
            seat.x - box_of[0],
            seat.y - box_of[2],
            seat.x + box_of[1],
            seat.y + box_of[3],
        ])
    }

    /// The seats brought up to the painted ids.
    /// An empty model clears a non-empty seat list, remembers that, notes the edition, and returns.
    /// During a load, a matching edition returns.
    /// When the seats do not cover the painted ids it places the landed turn.
    /// It then notes the edition and returns.
    /// A seat hold clears that flag and returns without noting the edition.
    /// A matching edition returns.
    /// On the egui thread it posts a seat job and leaves the last seats.
    /// Otherwise it places the uncovered seats.
    /// It does not use the reset-layout path.
    /// It has no parameters.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-434.001.md FINESSE:f-434
    fn reseat(&mut self) {
        if self.model.intent_count() == 0 {
            if !self.seats.is_empty() {
                self.seats.clear();
                self.remember_active();
            }
            self.note_seated();
            return;
        }
        if self.relay {
            if self.seated_matches() {
                return;
            }
            let ids = painted_ids(&self.model);
            if !seats_cover(&self.seats, &ids) {
                self.land_walk();
            }
            self.note_seated();
            return;
        }
        if self.seat_hold {
            self.seat_hold = false;
            return;
        }
        if self.seated_matches() {
            return;
        }
        if crate::lane::on_ui() {
            self.post_seat();
            return;
        }
        self.place_uncovered();
    }

    /// Whether the noted edition is the model's current edition.
    /// It compares the noted edition with the model's edition and does not change the desk.
    /// It has no parameters.
    /// It returns that match.
    fn seated_matches(&self) -> bool {
        self.seated_edit == Some(self.model.edited())
    }

    /// The edition whose seats already cover the painted ids.
    /// It stores the model's edition and clears the seat wait.
    /// It does not move the seats.
    /// It has no parameters.
    /// It returns nothing.
    fn note_seated(&mut self) {
        self.seated_edit = Some(self.model.edited());
        self.await_seat = false;
    }

    /// A load or a pour throwing away an in-flight place.
    /// It clears the noted edition and the posted edition, advances the seat wave, and clears the seat wait.
    /// It does not move the seats.
    /// It has no parameters.
    /// It returns nothing.
    fn drop_seat_post(&mut self) {
        self.seated_edit = None;
        self.seat_posted = None;
        self.seat_wave = self.seat_wave.wrapping_add(1);
        self.await_seat = false;
    }

    /// The seats placed when the picture does not cover the painted ids.
    /// It reads the held seats for the open layout and asks which seats to post.
    /// When the seats stay it notes the edition.
    /// When the new seats differ it stores them and remembers the layout, then notes the edition.
    /// It does not post a lane job.
    /// It has no parameters.
    /// It returns nothing.
    fn place_uncovered(&mut self) {
        let stored = self.copy_held(self.layout_kind.word()).unwrap_or_default();
        let focus = self.layout_focus(self.layout_kind);
        match covered_seats(
            &self.model,
            self.layout_kind,
            focus.as_deref(),
            &self.seats,
            &stored,
            self.inspector.type_points,
        ) {
            None => self.note_seated(),
            Some(next) => {
                if next != self.seats {
                    self.seats = next;
                    self.remember_active();
                }
                self.note_seated();
            }
        }
    }

    /// A seat job posted once for this edition.
    /// When this edition was already posted it returns.
    /// Otherwise it sends a seat job with the edition, the wave, the model, the seats, the held seats, the layout, and the pick.
    /// It stores the posted edition, marks the desk as waiting, and sends the job.
    /// It does not change the seats in this function.
    /// It has no parameters.
    /// It returns nothing.
    fn post_seat(&mut self) {
        let edited = self.model.edited();
        if self.seat_posted == Some(edited) {
            return;
        }
        let stored = self.copy_held(self.layout_kind.word()).unwrap_or_default();
        let job = DeskJob::Seat(SeatJob {
            edited,
            wave: self.seat_wave,
            model: self.model.clone(),
            seats: self.seats.clone(),
            stored,
            kind: self.layout_kind,
            picked: self.picked.clone(),
            points: self.inspector.type_points,
        });
        self.seat_posted = Some(edited);
        self.await_seat = true;
        self.post_job(job);
    }

    /// A sink job posted once for this stamp.
    /// When this stamp was already posted it returns.
    /// Otherwise it sends a sink job with the edition, the window, the model, and the sink seats.
    /// It stores the stamp, marks the desk as waiting, and sends the job.
    /// It does not change the allow list in this function.
    /// It has no parameters.
    /// It returns nothing.
    fn post_sink(&mut self) {
        let stamp = self.sink_stamp();
        if self.sink_posted == Some(stamp) {
            return;
        }
        let job = DeskJob::Sink(SinkJob {
            edited: self.model.edited(),
            window: self.sink_window,
            model: self.model.clone(),
            seats: self.sink_seats.clone(),
        });
        self.sink_posted = Some(stamp);
        self.await_sink = true;
        self.post_job(job);
    }

    /// The stamp of the model edition, the sink window, and the sink cards.
    /// It starts from the model edition, mixes in the window and the seat count, then mixes each card's user length, reply length, card length, and a one when the card is a head.
    /// It does not change the sink seats.
    /// It has no parameters.
    /// It returns that stamp.
    fn sink_stamp(&self) -> u64 {
        let mut stamp = self.model.edited();
        stamp = stamp
            .wrapping_mul(0x100000001B3)
            .wrapping_add(self.sink_window as u32 as u64);
        stamp = stamp
            .wrapping_mul(0x100000001B3)
            .wrapping_add(self.sink_seats.len() as u64);
        for seat in &self.sink_seats {
            stamp = stamp
                .wrapping_mul(0x100000001B3)
                .wrapping_add(seat.user.len() as u64);
            stamp = stamp
                .wrapping_mul(0x100000001B3)
                .wrapping_add(seat.reply.len() as u64);
            stamp = stamp
                .wrapping_mul(0x100000001B3)
                .wrapping_add(seat.card.len() as u64);
            if seat.head {
                stamp = stamp.wrapping_add(1);
            }
        }
        stamp
    }

    /// One job sent on the seat lane.
    /// When the lane is missing it opens one.
    /// If the send fails it opens a fresh lane and sends the job that came back.
    /// It does not apply the job on this thread.
    /// job is the seat job or the sink job.
    /// It returns nothing.
    fn post_job(&mut self, job: DeskJob) {
        if self.lane.is_none() {
            self.lane = Some(open_seat_lane());
        }
        let result = self.lane.as_ref().unwrap().tx.send(job);
        if let Err(err) = result {
            self.lane = Some(open_seat_lane());
            let _ = self.lane.as_ref().unwrap().tx.send(err.0);
        }
    }

    /// The notes waiting on the seat lane.
    /// When no lane is open it returns.
    /// It drains every note.
    /// A disconnected channel clears the lane, the posted stamps, and both wait flags.
    /// It applies each note that arrived.
    /// It does not send a new job.
    /// It has no parameters.
    /// It returns nothing.
    fn poll_lane(&mut self) {
        let (notes, dead) = {
            let Some(lane) = self.lane.as_ref() else {
                return;
            };
            let mut notes = Vec::new();
            let mut dead = false;
            loop {
                match lane.rx.try_recv() {
                    Ok(note) => notes.push(note),
                    Err(std::sync::mpsc::TryRecvError::Empty) => break,
                    Err(std::sync::mpsc::TryRecvError::Disconnected) => {
                        dead = true;
                        break;
                    }
                }
            }
            (notes, dead)
        };
        if dead {
            self.lane = None;
            self.seat_posted = None;
            self.sink_posted = None;
            self.await_seat = false;
            self.await_sink = false;
        }
        for note in notes {
            self.apply_note(note);
        }
    }

    /// One note from the seat lane.
    /// A held note notes the edition when the wave and the edition still match.
    /// A placed note returns when the wave or the edition differs.
    /// Otherwise it stores the seats when they differ, remembers them, and notes the edition.
    /// An allowed note returns when the edition differs.
    /// Otherwise it stores those ids and clears the sink wait.
    /// It does not apply a note from an older wave or an older edition.
    /// note is the lane's reply.
    /// It returns nothing.
    fn apply_note(&mut self, note: DeskNote) {
        match note {
            DeskNote::Held { edited, wave } => {
                if wave == self.seat_wave && edited == self.model.edited() {
                    self.note_seated();
                }
            }
            DeskNote::Placed { edited, wave, seats } => {
                if wave != self.seat_wave || edited != self.model.edited() {
                    return;
                }
                if seats != self.seats {
                    self.seats = seats;
                    self.remember_active();
                }
                self.note_seated();
            }
            DeskNote::Allowed { edited, ids } => {
                if edited != self.model.edited() {
                    return;
                }
                self.allow(&ids);
                self.await_sink = false;
            }
        }
    }

    /// A finished node drag recorded once.
    /// When the seats are not dirty, or the picture is still settling, it returns.
    /// Otherwise it clears the dirty flag, remembers the seats, and asks to keep them and to save.
    /// It does not move the seats.
    /// It has no parameters.
    /// It returns nothing.
    fn settle_drag(&mut self) {
        if !self.seat_dirty || self.picture.node_settling() {
            return;
        }
        self.seat_dirty = false;
        self.remember_active();
        self.keep_ask = true;
        self.save_ask = true;
    }

    /// The open layout's seats stored under that layout word.
    /// It replaces the held rows for the open word, or appends them when that word is new.
    /// It does not change the showing seats.
    /// It has no parameters.
    /// It returns nothing.
    fn remember_active(&mut self) {
        let word = self.layout_kind.word().to_string();
        let rows = self.seats.clone();
        if let Some(slot) = self.held_seats.iter_mut().find(|(held, _)| held == &word) {
            slot.1 = rows;
        } else {
            self.held_seats.push((word, rows));
        }
    }

    /// The held seats for one layout word, dropped.
    /// It keeps every other layout's rows.
    /// word is the layout word to drop.
    /// It returns nothing.
    fn forget_word(&mut self, word: &str) {
        self.held_seats.retain(|(held, _)| held != word);
    }

    /// A copy of the seats held for one layout word.
    /// It finds that word and clones the rows.
    /// It does not change the held seats.
    /// word is the layout word.
    /// It returns those seats, or nothing when the word is absent.
    fn copy_held(&self, word: &str) -> Option<Vec<Seat>> {
        self.held_seats
            .iter()
            .find(|(held, _)| held == word)
            .map(|(_, rows)| rows.clone())
    }

    /// One control-strip name.
    /// LAYERED, FORCE, and RADIAL show that layout on the closer picture when a focus is open, and otherwise seat that layout on the wide picture.
    /// EVERYTHING releases a focus, or shows page 10 when no focus is open.
    /// WHOLE sets the filter to WHOLE.
    /// REICHENBACH sets that filter and fills the allow list.
    /// PIN and REJECT mark the intents and ask to save when a mark ran.
    /// RESET LAYOUT lays the closer picture out again when a focus is open, and otherwise places the selected layout on the wide picture.
    /// SPLIT, MERGE, PROMOTE, and DEMOTE run that act and ask to save when it ran.
    /// MODEL, LOAD, and STOP set that ask and clear the note.
    /// PALETTE opens the slot chooser.
    /// Any other name does nothing.
    /// name is the button word.
    /// It returns nothing.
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
            "REICHENBACH" => {
                self.filter = "REICHENBACH".to_string();
                self.fill_reichenbach();
            }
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
            "PALETTE" => {
                // @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
                // @aa-sdd L40 aetheris-plan-f-452.001.md FINESSE:f-452
                // @aa-sdd L40 aetheris-plan-f-453.001.md FINESSE:f-453
                self.slots.open(&self.model);
            }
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
    /// The names stored for every held desk.
    /// It reads the known list and does not change the shelf.
    /// known is not a parameter.
    /// It returns that slice.
    pub fn known(&self) -> &[String] {
        &self.known
    }

    /// The focused name last written by a fill.
    /// It reads the shelf selection and does not change the shelf.
    /// selected is not a parameter.
    /// It returns that name, and an empty name means the pull-downs were cleared.
    pub fn selected(&self) -> &str {
        &self.selected
    }

    /// Whether the shelf has a desk for one username.
    /// It checks the pane map and does not change the shelf.
    /// username is the login to test.
    /// It returns that presence.
    pub fn holds(&self, username: &str) -> bool {
        self.panes.contains_key(username)
    }

    /// How many desks the shelf holds.
    /// It reads the pane-map length and does not change the shelf.
    /// len is not a parameter.
    /// It returns that count.
    pub fn len(&self) -> usize {
        self.panes.len()
    }

    /// The fill of every held desk.
    /// It stores the distinct names as the known list.
    /// An empty selected clears the shelf selection.
    /// Any other selected is stored as written, even when it is not in the list.
    /// It then fills each held desk with that known list and that selection.
    /// It does not add or remove a desk.
    /// names is the connected names.
    /// selected is the name to show, or empty to clear every pull-down.
    /// It returns nothing.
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

    /// The desk for one username.
    /// An empty username returns nothing and stores nothing.
    /// The first call for a username inserts a fresh desk that keeps conversation.
    /// A later call returns the same desk and does not replace the conversation.
    /// username is the login.
    /// conversation is the conversation used only when the desk is created.
    /// It returns that desk, or nothing for an empty username.
    pub fn pane(&mut self, username: &str, conversation: &str) -> Option<&mut GraphDesk> {
        if username.is_empty() {
            return None;
        }
        if !self.panes.contains_key(username) {
            self.panes.insert(username.to_string(), self.fresh(conversation));
        }
        self.panes.get_mut(username)
    }

    /// The desk taken off the shelf.
    /// An empty username returns a default desk and stores nothing.
    /// A stored username is removed and returned.
    /// A missing username returns a fresh desk and does not insert it.
    /// username is the login.
    /// conversation is the conversation used only when a desk is minted.
    /// It returns that desk.
    pub fn lift(&mut self, username: &str, conversation: &str) -> GraphDesk {
        if username.is_empty() {
            return GraphDesk::default();
        }
        if let Some(desk) = self.panes.remove(username) {
            return desk;
        }
        self.fresh(conversation)
    }

    /// A desk parked under its username.
    /// An empty username returns and stores nothing.
    /// Otherwise it inserts desk under that username, replacing a desk that was already there.
    /// username is the login.
    /// desk is the graph to park.
    /// It returns nothing.
    pub fn store(&mut self, username: &str, desk: GraphDesk) {
        if username.is_empty() {
            return;
        }
        self.panes.insert(username.to_string(), desk);
    }

    /// A new desk for a conversation, wearing the shelf's known users.
    /// It builds a default desk, replaces the model with a new model for conversation, and fills the pull-down from the shelf's known names and selection.
    /// It does not insert the desk into the shelf.
    /// conversation is the conversation name.
    /// It returns that desk.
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

    struct ClearUi;

    impl Drop for ClearUi {
        /// The test guard that clears the egui-thread flag.
        /// It sets that flag to false when the guard is dropped.
        /// It does not change a desk.
        /// It has no parameters.
        /// It returns nothing.
        fn drop(&mut self) {
            crate::lane::set_ui(false);
        }
    }

    /// The egui thread leaves placing to the seat lane.
    /// It sets the egui-thread flag, adds the house intent, and reseats.
    /// The seats stay empty on that call.
    /// It polls the lane until house is seated, then reseats again and checks that those seats stay.
    /// The guard clears the flag when the test ends.
    /// It does not paint a frame.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_tab_show_leaves_the_place_on_the_lane() {
        let _clear = ClearUi;
        crate::lane::set_ui(true);
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.reseat();
        assert!(desk.seats.is_empty(), "the egui thread placed the picture");
        let start = std::time::Instant::now();
        while desk.seats.is_empty() {
            desk.poll_lane();
            if start.elapsed() > std::time::Duration::from_secs(2) {
                panic!("the seat lane did not place");
            }
            std::thread::sleep(std::time::Duration::from_millis(10));
        }
        let placed = desk.seats.clone();
        assert!(placed.iter().any(|seat| seat.id == "house"));
        desk.reseat();
        assert_eq!(desk.seats, placed, "a later tab laid the picture again");
    }

    /// The egui thread leaves the sink walk to the seat lane.
    /// It presses REICHENBACH, sets the egui-thread flag, and seats a window of 128 with one card.
    /// The allow list stays empty on that call.
    /// It polls until house is allowed, seats the same window again, polls once, and checks that the list did not change.
    /// The guard clears the flag when the test ends.
    /// It does not change the page.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn the_sink_walk_leaves_the_ui() {
        let _clear = ClearUi;
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.press("REICHENBACH");
        crate::lane::set_ui(true);
        desk.seat_sink(
            128,
            vec![crate::graph::sink::Seat {
                card: "card".to_string(),
                user: "hello".to_string(),
                reply: "world".to_string(),
                head: false,
            }],
        );
        assert!(desk.allowed.is_empty(), "the egui thread walked the sink");
        let start = std::time::Instant::now();
        while !desk.allowed("house") {
            desk.poll_lane();
            if start.elapsed() > std::time::Duration::from_secs(2) {
                panic!("the seat lane did not post the allow list");
            }
            std::thread::sleep(std::time::Duration::from_millis(10));
        }
        crate::lane::set_ui(true);
        let before = desk.allowed.clone();
        desk.seat_sink(128, desk.sink_seats.clone());
        desk.poll_lane();
        assert_eq!(desk.allowed, before, "the same seat walked the sink again");
    }

    /// An empty model still paints the page.
    /// It paints a default desk at 1100 by 700 with the mood off.
    /// The seats stay empty, BB2 stays closed, BB1 is wider than 600, and the badge sits inside the north bar.
    /// The share is taller than 500 and the canvas is taller than 500.
    /// It does not add an intent and does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// A closed inspector keeps the divider on the right.
    /// It hides the inspector and paints a default desk at 1100 by 700.
    /// The divider is 11 pixels wide, its right edge matches the north bar, and its left edge is more than 200 pixels from the bar's left.
    /// It does not add an intent.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The lower arrow collapses the inspector and the next paint keeps the bar on the screen.
    /// It paints at 1100 by 700, then clicks nine pixels below the center of the open bar.
    /// The share becomes 1 and that click frame asks for an immediate repaint.
    /// The next paint puts an 11 pixel bar on the north bar's right edge, inside the screen, and the gray fill stays inside the clip.
    /// It does not add an intent.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_lower_arrow_paints_the_collapsed_bar() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        let screen = egui::vec2(1100.0, 700.0);
        let _ = show_sized(&ctx, &mut desk, Vec::new(), screen);
        let open = desk.divider.placed.expect("open bar");
        let at = open.center() + egui::vec2(0.0, 9.0);
        let _ = show_sized(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)], screen);
        let _ = show_sized(&ctx, &mut desk, vec![pointer_button(at, true)], screen);
        let (delay, shapes) = show_output(&ctx, &mut desk, vec![pointer_button(at, false)], screen);
        assert_eq!(desk.divider.share, 1.0, "the lower arrow hides the inspector");
        assert!(
            delay == std::time::Duration::ZERO,
            "the click asks for the collapsed paint, delay {delay:?}"
        );
        let _ = shapes;
        let (follow, shapes) = show_output(&ctx, &mut desk, Vec::new(), screen);
        let _ = follow;
        let placed = desk.divider.placed.expect("collapsed bar");
        let north = desk.bar_rect.expect("north");
        let screen_rect = egui::Rect::from_min_size(egui::Pos2::ZERO, screen);
        assert!((placed.width() - 11.0).abs() < 1.0, "width {}", placed.width());
        assert!(
            (placed.right() - north.right()).abs() < 2.0,
            "bar {:?} north {:?}",
            placed,
            north
        );
        assert!(
            screen_rect.contains_rect(placed),
            "bar {:?} left the screen {:?}",
            placed,
            screen_rect
        );
        assert!(
            placed.left() > north.left() + 200.0,
            "bar {:?} stayed open",
            placed
        );
        assert!(
            bar_fill_is_visible(&shapes, &placed, &screen_rect),
            "the collapsed fill is outside the clip {:?}",
            placed
        );
    }

    /// A closed bar stays inside a clip that is narrower than its parent.
    /// It hides the inspector and paints the desk in a 1116-wide child clipped to a 1000-wide screen.
    /// The divider is 11 pixels wide, the clip contains it, and its right edge sits on the clip's right edge.
    /// It does not add an intent.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_closed_bar_stays_inside_a_narrow_clip() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.divider.press_arrow(false);
        let screen = egui::vec2(1000.0, 700.0);
        let clip = egui::Rect::from_min_size(egui::Pos2::ZERO, screen);
        let wide = egui::Rect::from_min_size(egui::Pos2::ZERO, egui::vec2(1116.0, 700.0));
        let mut output = ctx.run_ui(
            egui::RawInput {
                screen_rect: Some(clip),
                ..Default::default()
            },
            |ctx| {
                egui::CentralPanel::default().show(ctx, |ui| {
                    let mut child = ui.new_child(
                        egui::UiBuilder::new()
                            .max_rect(wide)
                            .layout(egui::Layout::top_down(egui::Align::Min)),
                    );
                    child.set_clip_rect(clip);
                    desk.ui(&mut child, false, "");
                });
            },
        );
        output.textures_delta.clear();
        let placed = desk.divider.placed.expect("bar");
        assert!((placed.width() - 11.0).abs() < 1.0, "width {}", placed.width());
        assert!(
            clip.contains_rect(placed),
            "bar {:?} left the clip {:?}",
            placed,
            clip
        );
        assert!(
            (placed.right() - clip.right()).abs() < 2.0,
            "right {} clip {}",
            placed.right(),
            clip.right()
        );
    }

    /// A load count paints under the inspector.
    /// It adds house, sets the pending count to 2, and paints at 1100 by 700.
    /// The pending line reads pending updates: 2.
    /// The foot is taller than 8, sits below the north bar, and shares the north bar's right edge.
    /// It does not clear the pending count.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The pending strip's rule, ground, letters, and type size.
    /// It paints house with a pending count of 2.
    /// It checks a gray one-pixel rule on the foot, a ground whose red runs from at least 0x90 down to at most 0x70, a foot at least 28 high, and letters of size 20 in the pale ink, 8 pixels in and 5 down.
    /// Type size 28 grows the letters and the foot.
    /// Type size 4 paints the letters at 8.
    /// A pending count of 0 hides the foot and the pending letters.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The page-10 gap is the supplied interval plus 80.
    /// Five hundred becomes 580. Zero becomes 80. Three hundred fifty becomes 430.
    /// It does not read the system interval. It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-473.001.md FINESSE:f-473
    #[test]
    fn place_gap_adds_eighty() {
        assert_eq!(place_gap(500), 580);
        assert_eq!(place_gap(0), 80);
        assert_eq!(place_gap(350), 430);
    }

    /// A seated size paints the bar, the inspector name, and the caution.
    /// Size 28 paints LOAD, house, and the caution at 28. Size 4 paints them at 8.
    /// It does not change the zoom. It returns nothing.
    #[test]
    fn seated_size_paints_the_bar_the_names_and_the_caution() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.caution = "Hold the line".to_string();
        desk.seat_type(28);
        let grown = show_quiet(&ctx, &mut desk, Vec::new());
        let (load, _, _) = strip_letters(&grown, "LOAD");
        let (house, _, _) = strip_letters(&grown, "house");
        let (line, _, _) = strip_letters(&grown, "Hold the line");
        assert!((load - 28.0).abs() < 0.1, "LOAD {load}");
        assert!((house - 28.0).abs() < 0.1, "house {house}");
        assert!((line - 28.0).abs() < 0.1, "caution {line}");
        desk.seat_type(4);
        let floored = show_quiet(&ctx, &mut desk, Vec::new());
        let (load, _, _) = strip_letters(&floored, "LOAD");
        let (house, _, _) = strip_letters(&floored, "house");
        let (line, _, _) = strip_letters(&floored, "Hold the line");
        assert!((load - 8.0).abs() < 0.1, "LOAD {load}");
        assert!((house - 8.0).abs() < 0.1, "house {house}");
        assert!((line - 8.0).abs() < 0.1, "caution {line}");
    }

    /// The Include row carries its sentence.
    /// House is excluded and the menu is open. The first frame sizes the menu. The next frame paints Include. A hover on Include paints the include sentence.
    /// It does not change the seats. It returns nothing.
    #[test]
    fn include_row_carries_its_sentence() {
        let ctx = egui::Context::default();
        let mut desk = lone_house();
        assert!(desk.model.set_excluded("house", true));
        desk.menu = Some(("house".to_string(), egui::pos2(480.0, 240.0)));
        desk.menu_born = true;
        let _ = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(desk.menu.is_some(), "the sizing frame closed the menu");
        ctx.all_styles_mut(|style| {
            style.interaction.tooltip_delay = 0.0;
            style.interaction.show_tooltips_only_when_still = false;
        });
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let at = text_spots(&shapes, "Include").into_iter().next().expect("Include");
        let at = at + egui::vec2(4.0, 4.0);
        let moved = vec![egui::Event::PointerMoved(at)];
        let hovered = show_quiet(&ctx, &mut desk, moved.clone());
        let stayed = show_quiet(&ctx, &mut desk, moved);
        let sentence = "Include. Seat I on the cards this include releases.";
        assert!(
            !text_spots(&hovered, sentence).is_empty() || !text_spots(&stayed, sentence).is_empty(),
            "Include had no sentence"
        );
    }

    /// Whether the pending foot has its one-pixel rule.
    /// It looks for a rect filled 0x828790, one pixel tall, along the top of foot, and as wide as foot.
    /// It does not change shapes or foot.
    /// shapes is the painted shapes.
    /// foot is the pending strip rect.
    /// It returns whether that rule was found.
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

    /// The brightest and darkest red in the pending foot's thin rows.
    /// It looks at rects inside foot that are thinner than 2 pixels and below the foot's top, and tracks the largest and smallest red channel.
    /// It does not change shapes or foot.
    /// shapes is the painted shapes.
    /// foot is the pending strip rect.
    /// It returns that high red and that low red.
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

    /// A walk of every shape that is not a vector.
    /// It visits each clipped shape through the inner walk.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// visit is the callback for each leaf shape.
    /// It returns nothing.
    fn visit_shapes(shapes: &[egui::epaint::ClippedShape], visit: &mut dyn FnMut(&egui::Shape)) {
        /// One shape walked into visit.
        /// A vector walks each child.
        /// Any other shape is passed to visit.
        /// It does not change shape.
        /// shape is the shape to walk.
        /// visit is the callback.
        /// It returns nothing.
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

    /// The size, color, and position of one exact text galley.
    /// It walks the shapes and keeps the last galley whose text equals word.
    /// It reads that galley's first section font size and color, and the text position.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// word is the exact galley text.
    /// It returns that size, color, and position.
    fn strip_letters(shapes: &[egui::epaint::ClippedShape], word: &str) -> (f32, egui::Color32, egui::Pos2) {
        /// One shape searched for an exact galley.
        /// A matching text galley stores its font size, color, and position, replacing an earlier match.
        /// A vector walks each child.
        /// It does not change shape.
        /// shape is the shape to walk.
        /// word is the exact galley text.
        /// found is the slot that receives the last match.
        /// It returns nothing.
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

    /// Whether no galley contains a needle.
    /// It is true when every clipped shape's walk says the needle is absent.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// needle is the text to look for.
    /// It returns that absence.
    fn strip_letters_missing(shapes: &[egui::epaint::ClippedShape], needle: &str) -> bool {
        /// Whether one shape contains no needle.
        /// A text galley that contains needle returns false.
        /// A vector returns true only when every child does.
        /// Any other shape returns true.
        /// It does not change shape.
        /// shape is the shape to walk.
        /// needle is the text to look for.
        /// It returns that absence.
        fn walk(shape: &egui::Shape, needle: &str) -> bool {
            match shape {
                egui::Shape::Text(text) if text.galley.text().contains(needle) => false,
                egui::Shape::Vec(list) => list.iter().all(|child| walk(child, needle)),
                _ => true,
            }
        }
        shapes.iter().all(|clipped| walk(&clipped.shape, needle))
    }

    /// The inspector scroll stays on the window's right edge.
    /// It adds 80 intents and paints at 1100 by 700.
    /// The scroll's right edge matches the north bar and its width is greater than 80.
    /// Recalling a divider share of 400 keeps that right edge and moves the left edge left by more than 20.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The canvas grows for a far seat and does not shrink.
    /// It fits an empty seat list, then a house seat at 900 by 700, and checks that both canvas axes grew.
    /// A later empty fit keeps the grown width.
    /// It does not build a desk and does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// A walk of every shape that is not a vector.
    /// A vector walks each child.
    /// Any other shape is passed to visit.
    /// It does not change shape.
    /// shape is the shape to walk.
    /// visit is the callback.
    /// It returns nothing.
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

    /// The orange frame is a one-pixel stroke inside a larger clip.
    /// It paints an empty desk at 1400 by 900.
    /// The view is wider than 640 and the canvas covers the view on both axes.
    /// It looks for a rect with the frame ink, a one-pixel stroke, the frame corner radius, inside a clip wider than that rect.
    /// It does not add an intent.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The orange frame rects in a paint.
    /// It keeps each rect whose stroke is the frame ink, whose stroke width is 1, and whose corner radius is the frame radius.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// It returns those rects.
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

    /// The orange frame follows the portal, not the canvas scroll.
    /// It paints a canvas of 3200 by 2400, checks one frame inset by 1 and 2 from the portal, and checks that the frame is narrower than the canvas.
    /// A scroll of 180 by 90 and a later canvas of at least 4800 leave that same frame on the portal inset.
    /// It does not add an intent.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The visible field rects in a paint.
    /// It keeps a field-colored rect wider and taller than 40 when its intersection with the clip is bigger than one pixel on each axis.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// It returns those visible rects.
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

    /// A quiet load paints the whole picture portal.
    /// It begins a quiet load with the mood off and paints at 1600 by 1000.
    /// The portal is wider than 640, the canvas covers the portal, and a field rect covers the portal shrunk by 12.
    /// It then seats an offset of half the portal width and 40, paints again, and checks that the offset and the field cover remain.
    /// The next frame keeps that offset and that cover.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// Reset Layout keeps a bare mood intent that was already seated.
    /// It adds house, seats the mood word warm, presses LAYERED, and presses RESET LAYOUT.
    /// Warm and house stay as intents and as seats.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn reset_layout_keeps_an_unprocessed_mood_intent() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.seat_mood(&["warm".to_string()], true, "warm");
        assert!(desk.model.has_intent("warm"));
        assert!(!desk.model.mood_new());
        desk.press("LAYERED");
        desk.press("RESET LAYOUT");
        assert!(desk.model.has_intent("warm"));
        assert!(desk.model.has_intent("house"));
        assert!(desk.seats.iter().any(|seat| seat.id == "warm"));
        assert!(desk.seats.iter().any(|seat| seat.id == "house"));
    }

    /// Clear Turns keeps a bare mood intent and drops an unborn aim.
    /// It ignores mood, arms a mood turn, seats warm and hearth while the mood is new, then adds warm as an intent.
    /// Clear Turns keeps warm and drops hearth and house.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn clear_turns_keeps_an_unprocessed_mood_intent() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.ignore_mood();
        desk.model.arm_mood_turn();
        desk.model.seat_mood(
            &["warm".to_string(), "hearth".to_string()],
            true,
            "warm hearth",
        );
        assert!(desk.model.mood_new());
        assert!(!desk.model.has_intent("warm"));
        desk.model.add_intent("warm");
        desk.zero_showing();
        assert!(desk.model.has_intent("warm"));
        assert!(!desk.model.has_intent("hearth"));
        assert!(!desk.model.has_intent("house"));
    }

    /// Reset Layout places the layout that is already selected.
    /// It presses LAYERED, nudges house, and sets a pan and a shift.
    /// Reset restores the fresh seats, zeros the pan and the shift, stays on page 11, and asks for a home scroll.
    /// It does not change the zoom.
    /// It has no parameters.
    /// It returns nothing.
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

    /// Reset Layout in the closer picture lays that picture again and leaves the wide seats.
    /// It seats layered, focuses house, chooses layered on the neighborhood, and sets the zoom to 150.
    /// A drag of bird is put back. The focus stays house. The zoom stays 150. The wide seats stay.
    /// The pan stays. The home scroll is not asked.
    /// An opening ring with no layout name drops the drag and does not choose a layout.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-478.001.md FINESSE:f-478
    #[test]
    fn reset_layout_in_the_neighborhood_keeps_the_zoom() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.model.relate("supports", "house", &["bird"]);
        desk.press("LAYERED");
        let wide = desk.seats.clone();
        desk.focus("house");
        desk.press("LAYERED");
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
        assert_eq!(desk.focus_layout.as_deref(), Some("layered"));
        desk.picture.zoom = 150;
        desk.picture.pan_x = 30;
        let before = desk.picture.close_xy("bird").expect("bird");
        desk.picture.shift_close(&desk.seats, "bird", 80, 40);
        let nudged = desk.picture.close_xy("bird").expect("nudged");
        assert_ne!(nudged, before);
        let page = desk.strip.page;
        desk.press("RESET LAYOUT");
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
        assert_eq!(desk.focus_layout.as_deref(), Some("layered"));
        assert_eq!(desk.picture.zoom, 150);
        assert_eq!(desk.picture.pan_x, 30);
        assert_eq!(desk.seats, wide);
        assert!(!desk.home_scroll);
        assert_eq!(desk.strip.page, page);
        assert_eq!(desk.picture.close_xy("bird").expect("reset"), before);

        desk.focus_layout = None;
        desk.picture.drop_cluster();
        desk.picture.place_close(&desk.model, &desk.seats, "house");
        let fresh = desk.picture.close_xy("bird").expect("ring");
        desk.picture.shift_close(&desk.seats, "bird", 80, 40);
        assert_ne!(desk.picture.close_xy("bird").expect("ring nudge"), fresh);
        desk.picture.zoom = 160;
        desk.press("RESET LAYOUT");
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
        assert!(desk.focus_layout.is_none());
        assert_eq!(desk.picture.zoom, 160);
        assert_eq!(desk.seats, wide);
        assert!(!desk.home_scroll);
        assert_eq!(desk.picture.close_xy("bird").expect("ring reset"), fresh);
    }

    /// Reset Layout leaves the everything page on page 10.
    /// It presses EVERYTHING, then RESET LAYOUT. The page stays 10. The home scroll is asked.
    /// It does not change the zoom.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn reset_layout_stays_on_the_everything_page() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.press("EVERYTHING");
        assert_eq!(desk.strip.page, 10);
        assert_eq!(desk.marked_layout_word(), Some("FORCE"));
        desk.press("LAYERED");
        desk.press("EVERYTHING");
        assert_eq!(desk.strip.page, 10);
        assert_eq!(desk.marked_layout_word(), Some("LAYERED"));
        desk.strip.layout_quiet = true;
        assert_eq!(desk.marked_layout_word(), None);
        desk.strip.layout_quiet = false;
        desk.focus_layout = Some("radial".to_string());
        assert_eq!(desk.marked_layout_word(), Some("RADIAL"));
        desk.focus_layout = None;
        desk.press("RESET LAYOUT");
        assert_eq!(desk.strip.page, 10);
        assert!(desk.home_scroll);
    }

    /// Promote seats the new intent apart on force, layered, and radial.
    /// Force and radial are visited first, so each holds a seat for house. Promote runs on layered.
    /// Force and radial then show lane at least 96 to the right of house, on the same y.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn promote_seats_the_new_intent_apart_on_every_held_layout() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "lane");
        desk.press("FORCE");
        desk.press("RADIAL");
        desk.press("LAYERED");
        desk.choose("lane", false);
        desk.press("PROMOTE");
        assert!(desk.model.has_intent("lane"));
        let (hx, hy) = seat_at(&desk, "house");
        let (lx, ly) = seat_at(&desk, "lane");
        assert!(lx >= hx + 96 && ly == hy, "layered lane at ({lx}, {ly})");
        desk.press("FORCE");
        let (hx, hy) = seat_at(&desk, "house");
        let (lx, ly) = seat_at(&desk, "lane");
        assert!(lx >= hx + 96 && ly == hy, "force lane at ({lx}, {ly})");
        desk.press("RADIAL");
        let (hx, hy) = seat_at(&desk, "house");
        let (lx, ly) = seat_at(&desk, "lane");
        assert!(lx >= hx + 96 && ly == hy, "radial lane at ({lx}, {ly})");
    }

    /// A second meat word promotes while the closer picture stays open.
    /// House holds lane and path. Focusing house opens the closer picture.
    /// Promoting lane keeps the focus on house. Lane's ring does not cover path.
    /// Promoting path makes path an intent and keeps the focus on house.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_second_meat_word_promotes_in_the_closer_picture() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "lane");
        desk.model.add_word("house", "path");
        desk.focus("house");
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
        desk.choose("lane", false);
        desk.press("PROMOTE");
        assert!(desk.model.has_intent("lane"));
        assert!(desk.caution_line().is_none());
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
        assert!(desk.model.shown(Some("house"), "path"), "path left the closer picture");
        let (lx, ly) = desk.picture.close_xy("lane").expect("lane");
        let (px, py) = desk.picture.close_xy("path").expect("path");
        let reach = desk.picture.diameter_of(&desk.model, "lane") as f32 / 2.0 + 5.0;
        let dx = (px - lx) as f32;
        let dy = (py - ly) as f32;
        assert!(
            dx.abs() > reach || dy.abs() > reach,
            "lane covers path at ({dx}, {dy}) inside {reach}"
        );
        desk.choose("path", false);
        desk.press("PROMOTE");
        assert!(desk.model.has_intent("path"), "path stayed meat: {:?}", desk.caution_line());
        assert!(desk.caution_line().is_none());
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
    }

    /// PIN and REJECT wear the deep red only when every still-held selected intent is already on.
    /// An empty pick is not deep. A pick that mixes a pinned intent with a loud one is not deep.
    /// A pick of only pinned intents is deep for PIN. A rejected intent is deep for REJECT.
    /// An id the model does not hold is skipped.
    /// It does not paint. It returns nothing.
    #[test]
    fn pin_is_deep_only_when_every_held_pick_is_pinned() {
        let mut desk = GraphDesk::default();
        assert!(!desk.act_deep(true));
        assert!(!desk.act_deep(false));
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.picked = vec!["house".to_string(), "missing".to_string()];
        assert!(!desk.act_deep(true));
        desk.model.pin("house");
        assert!(desk.act_deep(true));
        assert!(!desk.act_deep(false));
        desk.picked.push("bird".to_string());
        assert!(!desk.act_deep(true));
        desk.model.reject("bird");
        desk.picked = vec!["bird".to_string()];
        assert!(desk.act_deep(false));
        assert!(desk.model.quiet("bird"));
    }

    /// A moved node stays until reset or load places the layout again.
    /// Force asks to save, a nudge and a settled drag ask to keep and to save, and LAYERED then FORCE keeps the moved seat.
    /// A later reseat keeps it.
    /// A new desk that adopts FORCE and absorbs those rows keeps it.
    /// Reset returns the fresh place, and FORCE does not lay the moved seat again.
    /// Another nudge, a begun load, and a reseat return the fresh place.
    /// Finishing the load and reseating stay there and ask to save.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn the_moved_node_returns_and_only_reset_or_load_lays_again() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.press("FORCE");
        assert!(desk.take_save_ask(), "the place did not store");
        let fresh = xy(&desk, "house");
        crate::graph::layout::nudge(&mut desk.seats, "house", 180, 40);
        desk.seat_dirty = true;
        desk.settle_drag();
        let moved = xy(&desk, "house");
        assert_ne!(moved, fresh);
        assert!(desk.take_keep_ask());
        assert!(desk.take_save_ask(), "the drop did not ask the window to store");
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

    /// A landed walk keeps a seat that still fits and places a new intent.
    /// It seats porch at 500 by 500 on the layered layout.
    /// Two landed turns leave porch there.
    /// Adding shelter, with shelter supports porch, adds shelter and moves porch's y.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_walk_paints_the_next_place() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("porch");
        desk.adopt_kind("LAYERED");
        desk.seats = vec![Seat {
            id: "porch".to_string(),
            x: 500,
            y: 500,
        }];
        desk.land_walk();
        assert_eq!(xy(&desk, "porch"), (500, 500));
        desk.land_walk();
        assert_eq!(xy(&desk, "porch"), (500, 500));
        desk.model.add_intent("shelter");
        assert!(desk.model.add_edge("shelter", "supports", "porch"));
        desk.land_walk();
        assert!(desk.seats.iter().any(|seat| seat.id == "shelter"));
        assert_ne!(xy(&desk, "porch").1, 500);
    }

    /// A moved intent takes its meat word to the fresh place.
    /// It seats porch and step, and the first landed turn leaves both places.
    /// Adding shelter, with shelter supports porch, moves porch and step onto the fresh places.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_moved_intent_takes_its_meat() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("porch");
        assert!(desk.model.add_word("porch", "step"));
        desk.adopt_kind("LAYERED");
        desk.seats = vec![
            Seat {
                id: "porch".to_string(),
                x: 500,
                y: 500,
            },
            Seat {
                id: "step".to_string(),
                x: 540,
                y: 500,
            },
        ];
        desk.land_walk();
        assert_eq!(xy(&desk, "porch"), (500, 500));
        assert_eq!(xy(&desk, "step"), (540, 500));
        desk.model.add_intent("shelter");
        assert!(desk.model.add_edge("shelter", "supports", "porch"));
        desk.land_walk();
        let focus = desk.layout_focus(desk.layout_kind);
        let fresh = layout::place(desk.layout_kind, &desk.model, focus.as_deref(), desk.inspector.type_points);
        let porch = fresh.iter().find(|seat| seat.id == "porch").expect("porch");
        let step = fresh.iter().find(|seat| seat.id == "step").expect("step");
        assert_eq!(xy(&desk, "porch"), (porch.x, porch.y));
        assert_eq!(xy(&desk, "step"), (step.x, step.y));
        assert_ne!(xy(&desk, "porch"), (500, 500));
    }

    /// BB2 sits under BB1 and inside the north bar.
    /// It opens the tools and paints at 1100 by 700.
    /// BB2's top is at or below BB1's bottom, BB2 is not shifted to the right of BB1, and BB2's bottom stays inside the bar.
    /// It does not add an intent.
    /// It has no parameters.
    /// It returns nothing.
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

    /// One quiet paint at 1100 by 700.
    /// It paints desk with the mood off and the given events, and returns the clipped shapes.
    /// It does not pass a mood line.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// events are the pointer events for that frame.
    /// It returns the shapes.
    fn show_quiet(
        ctx: &egui::Context,
        desk: &mut GraphDesk,
        events: Vec<egui::Event>,
    ) -> Vec<egui::epaint::ClippedShape> {
        show_sized(ctx, desk, events, egui::vec2(1100.0, 700.0))
    }

    /// One paint at a chosen size.
    /// It paints desk with the mood off and the given events, and returns the clipped shapes.
    /// It does not pass a mood line.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// events are the pointer events for that frame.
    /// size is the screen size.
    /// It returns the shapes.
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

    /// One paint together with the root repaint delay.
    /// It paints desk with the mood off and the given events.
    /// It reads the root viewport's repaint delay, or the maximum duration when that viewport output is missing.
    /// It does not pass a mood line.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// events are the pointer events for that frame.
    /// size is the screen size.
    /// It returns that delay and the shapes.
    fn show_output(
        ctx: &egui::Context,
        desk: &mut GraphDesk,
        events: Vec<egui::Event>,
        size: egui::Vec2,
    ) -> (std::time::Duration, Vec<egui::epaint::ClippedShape>) {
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
        let delay = output
            .viewport_output
            .get(&egui::ViewportId::ROOT)
            .map(|viewport| viewport.repaint_delay)
            .unwrap_or(std::time::Duration::MAX);
        let shapes = std::mem::take(&mut output.shapes);
        output.textures_delta.clear();
        (delay, shapes)
    }

    /// Whether the divider fill is visible inside the screen and inside its clip.
    /// It looks for a rect filled 0x3A3A3A whose width matches placed, whose right edge matches placed, whose clipped area is bigger than 8 pixels, and which the screen contains.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// placed is the divider rect.
    /// screen is the screen rect.
    /// It returns whether that fill was seen.
    fn bar_fill_is_visible(
        shapes: &[egui::epaint::ClippedShape],
        placed: &egui::Rect,
        screen: &egui::Rect,
    ) -> bool {
        let fill = egui::Color32::from_rgb(0x3A, 0x3A, 0x3A);
        /// Whether one shape is the visible divider fill.
        /// A vector is true when any child is.
        /// A rect is true when its fill matches, its width and right edge match placed, the clipped visible part is bigger than 8, and screen contains that part.
        /// Any other shape is false.
        /// It does not change shape.
        /// shape is the shape to test.
        /// clip is the clip rect.
        /// fill is the gray to match.
        /// placed is the divider rect.
        /// screen is the screen rect.
        /// It returns that match.
        fn walk(shape: &egui::Shape, clip: egui::Rect, fill: egui::Color32, placed: &egui::Rect, screen: &egui::Rect) -> bool {
            match shape {
                egui::Shape::Vec(list) => list.iter().any(|child| walk(child, clip, fill, placed, screen)),
                egui::Shape::Rect(rect) => {
                    let seen = rect.rect.intersect(clip);
                    rect.fill == fill
                        && (rect.rect.width() - placed.width()).abs() < 1.0
                        && (rect.rect.right() - placed.right()).abs() < 2.0
                        && seen.width() > 8.0
                        && seen.height() > 8.0
                        && screen.contains_rect(seen)
                }
                _ => false,
            }
        }
        shapes.iter().any(|clipped| walk(&clipped.shape, clipped.clip_rect, fill, placed, screen))
    }

    /// The positions of one exact galley.
    /// It walks the shapes and collects each text position whose galley equals word.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// word is the exact galley text.
    /// It returns those positions.
    fn text_spots(shapes: &[egui::epaint::ClippedShape], word: &str) -> Vec<egui::Pos2> {
        /// One shape searched for an exact galley.
        /// A matching text galley pushes its position.
        /// A vector walks each child.
        /// It does not change shape.
        /// shape is the shape to walk.
        /// word is the exact galley text.
        /// found is the list that receives the positions.
        /// It returns nothing.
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

    /// A drag upward off the frame keeps the node in the portal.
    /// It paints house, presses the glyph, and moves the pointer up past the frame.
    /// The seat's y falls below -200, the letter stays inside the portal vertically, the virtual spot stays on the canvas, and the picture shift is positive.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
        let scale = crate::graph::picture::geom_of(desk.picture.zoom);
        let face_px = crate::graph::layout::letter_face(desk.inspector.type_points) as f32
            * crate::graph::picture::scale_of(desk.picture.zoom);
        // The galley top sits 8 layout units right of the glyph, and the face plus 8 above it.
        let node = name + egui::vec2(-8.0 * scale, 8.0 * scale + face_px);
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
        let seen = name + egui::vec2(-8.0 * scale, 8.0 * scale + face_px);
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

    /// The x and y of one showing seat.
    /// It finds the seat whose id matches and reads that x and y.
    /// It does not change desk.
    /// desk is the desk to read.
    /// id is the seat id.
    /// It returns that pair.
    fn xy(desk: &GraphDesk, id: &str) -> (i32, i32) {
        let seat = desk.seats.iter().find(|seat| seat.id == id).expect(id);
        (seat.x, seat.y)
    }

    /// A desk with one intent named house at the origin.
    /// It builds a default desk, adds that intent, and seats it at 0 by 0.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns that desk.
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

    /// A press and one move at a chosen screen size.
    /// It moves the pointer to from, presses the primary button, and moves the pointer to to.
    /// It does not release the button.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// from is the press point.
    /// to is the move point.
    /// size is the screen size.
    /// It returns nothing.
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

    /// A pointer release at a chosen screen size.
    /// It paints a primary release at at, then ends the picture drag.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// at is the release point.
    /// size is the screen size.
    /// It returns nothing.
    fn release_sized(ctx: &egui::Context, desk: &mut GraphDesk, at: egui::Pos2, size: egui::Vec2) {
        show_sized(ctx, desk, vec![pointer_button(at, false)], size);
        desk.picture.end_drag();
    }

    /// One intent follows a drag, on a large canvas and on a fitted canvas.
    /// On a grown canvas larger than the view, a drag of 64 by 28 moves the house letter.
    /// On a canvas that matches the view, the same drag moves the letter.
    /// A long drag grows both canvas axes and keeps the node inside the portal.
    /// A short stroke nudge on a small view moves the visual place without scrolling, and repeated nudges grow the canvas and keep the node inside the view.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
            keep: false,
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
            keep: false,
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

    /// The glyph center read from the leftmost house letter whose x is inside the portal.
    /// The letter is the galley top. The seat is 8 zoom units left of that top and 8 zoom units plus the painted face below it.
    /// It does not change desk or shapes.
    /// desk is the desk whose zoom, seated size, and portal are used.
    /// shapes is the painted shapes.
    /// It returns that center.
    fn house_center(desk: &GraphDesk, shapes: &[egui::epaint::ClippedShape]) -> egui::Pos2 {
        let port = desk.picture_rect.expect("picture");
        let names = text_spots(shapes, "house");
        let name = names
            .iter()
            .copied()
            .filter(|pos| pos.x >= port.left() && pos.x < port.right())
            .min_by(|left, right| left.x.total_cmp(&right.x))
            .expect("house letter");
        let geom = crate::graph::picture::geom_of(desk.picture.zoom);
        let face_px = crate::graph::layout::letter_face(desk.inspector.type_points) as f32
            * crate::graph::picture::scale_of(desk.picture.zoom);
        name + egui::vec2(-8.0 * geom, 8.0 * geom + face_px)
    }

    /// A primary pointer button event.
    /// It builds the event at pos with the pressed flag and the default modifiers.
    /// It does not change a desk.
    /// pos is the pointer position.
    /// pressed is true for a press and false for a release.
    /// It returns that event.
    fn pointer_button(pos: egui::Pos2, pressed: bool) -> egui::Event {
        egui::Event::PointerButton {
            pos,
            button: egui::PointerButton::Primary,
            pressed,
            modifiers: egui::Modifiers::default(),
        }
    }

    /// A right-click on the lone house opens the act menu, and a later click away closes it.
    /// An empty frame after the right-click leaves the menu open.
    /// The click away is the corner of the picture.
    /// It does not open a window.
    /// It has no parameters.
    /// It returns nothing.
    // @aa-sdd L40 aetheris-plan-f-472.001.md FINESSE:f-472
    #[test]
    fn a_click_away_closes_the_act_menu() {
        let ctx = egui::Context::default();
        let mut desk = lone_house();
        let wide = egui::vec2(1100.0, 700.0);
        let shapes = show_sized(&ctx, &mut desk, Vec::new(), wide);
        let at = house_center(&desk, &shapes);
        let secondary = |pressed| egui::Event::PointerButton {
            pos: at,
            button: egui::PointerButton::Secondary,
            pressed,
            modifiers: egui::Modifiers::default(),
        };
        show_sized(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)], wide);
        show_sized(&ctx, &mut desk, vec![secondary(true)], wide);
        show_sized(&ctx, &mut desk, vec![secondary(false)], wide);
        assert!(desk.menu.is_some(), "the right click left the menu closed");
        show_sized(&ctx, &mut desk, Vec::new(), wide);
        assert!(desk.menu.is_some(), "the menu closed before the click");
        let port = desk.picture_rect.expect("picture");
        let away = port.min + egui::vec2(12.0, 12.0);
        show_sized(&ctx, &mut desk, vec![pointer_button(away, true)], wide);
        show_sized(&ctx, &mut desk, vec![pointer_button(away, false)], wide);
        assert!(desk.menu.is_none(), "a click away left the menu open");
    }

    /// The modifiers the picture treats as a canvas hold.
    /// It sets ctrl and command and leaves the other modifiers at their defaults.
    /// It does not change a desk.
    /// It has no parameters.
    /// It returns those modifiers.
    fn canvas_key() -> egui::Modifiers {
        egui::Modifiers {
            ctrl: true,
            command: true,
            ..egui::Modifiers::default()
        }
    }

    /// A press and one move with no modifiers.
    /// It runs the keyed drag with the empty modifiers.
    /// It does not release the button.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// from is the press point.
    /// to is the move point.
    /// It returns nothing.
    fn press_drag(ctx: &egui::Context, desk: &mut GraphDesk, from: egui::Pos2, to: egui::Pos2) {
        press_drag_key(ctx, desk, from, to, egui::Modifiers::NONE);
    }

    /// A press and one move that carries a modifier set.
    /// It moves the pointer to from, sends the modifier change and the primary press, then moves the pointer to to.
    /// It does not release the button.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// from is the press point.
    /// to is the move point.
    /// key is the modifier set sent with the press.
    /// It returns nothing.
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

    /// A pointer release on the quiet paint.
    /// It paints a primary release at at, then ends the picture drag.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// at is the release point.
    /// It returns nothing.
    fn release_at(ctx: &egui::Context, desk: &mut GraphDesk, at: egui::Pos2) {
        show_quiet(ctx, desk, vec![pointer_button(at, false)]);
        desk.picture.end_drag();
    }

    /// A press on an intent drags that node and its meat word.
    /// A drag on the house glyph moves house and home together and leaves the pan at zero.
    /// A drag on the house name does the same.
    /// A drag on an empty corner of the portal leaves both seats and the pan where they were.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
        let scale = crate::graph::picture::geom_of(desk.picture.zoom);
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

    /// An inspector click centers that intent and leaves the seats.
    /// It seats house at the origin and bird far away, scrolls the view, and checks that bird is not already centered.
    /// A click on the bird row selects bird, keeps the zoom, the seats, and the pan, and puts bird's screen spot at the view center.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The leftmost galley of one word that sits inside the portal.
    /// It filters the text spots to the portal and keeps the smallest x.
    /// It does not change desk or shapes.
    /// shapes is the painted shapes.
    /// desk is the desk whose portal is used.
    /// word is the exact galley text.
    /// It returns that position.
    fn port_word(shapes: &[egui::epaint::ClippedShape], desk: &GraphDesk, word: &str) -> egui::Pos2 {
        let port = desk.picture_rect.expect("picture");
        text_spots(shapes, word)
            .into_iter()
            .filter(|pos| port.contains(*pos))
            .min_by(|left, right| left.x.total_cmp(&right.x))
            .unwrap_or_else(|| panic!("{word} left the picture"))
    }

    /// An unmarked pixel pans only while ctrl or command is held.
    /// A plain drag on empty ground leaves the seats and the offset.
    /// A drag with the canvas key moves house and home together on the screen and leaves the seats and the pan.
    /// A canvas-key drag on the glyph pans and does not move the seats, and it does not ask to keep or to save.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
        assert!(!desk.take_keep_ask(), "a pan wrote the seats");
        assert!(!desk.take_save_ask());
    }

    /// The right-center of one word's letters inside the portal.
    /// It walks the shapes and keeps the last matching galley inside the portal.
    /// It does not change shapes or desk.
    /// shapes is the painted shapes.
    /// desk is the desk whose portal is used.
    /// word is the exact galley text.
    /// It returns that point.
    fn letter_end(shapes: &[egui::epaint::ClippedShape], desk: &GraphDesk, word: &str) -> egui::Pos2 {
        let port = desk.picture_rect.expect("picture");
        /// One shape searched for the end of a galley inside the portal.
        /// A matching text galley stores a point at the galley's right edge and vertical center, replacing an earlier match.
        /// A vector walks each child.
        /// It does not change shape.
        /// shape is the shape to walk.
        /// word is the exact galley text.
        /// port is the portal that must contain the text position.
        /// found is the slot that receives the last match.
        /// It returns nothing.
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

    /// A press point on the longest painted edge inside the portal.
    /// It walks the shapes and keeps the longest line segment whose midpoint is inside the portal and whose span is greater than 40.
    /// The midpoint is used when it misses every letter box. A seated face can cover that midpoint, so the search then steps along the segment and keeps the first point that is still in the portal and outside those boxes.
    /// A letter box is the galley top, the seated face times the character count, and the face plus eight layout units of height.
    /// It does not change shapes or desk.
    /// shapes is the painted shapes.
    /// desk is the desk whose portal and seated size are used.
    /// It returns that point.
    fn edge_mid(shapes: &[egui::epaint::ClippedShape], desk: &GraphDesk) -> egui::Pos2 {
        let port = desk.picture_rect.expect("picture");
        let face_px = crate::graph::layout::letter_face(desk.inspector.type_points) as f32
            * crate::graph::picture::scale_of(desk.picture.zoom);
        let high = face_px + 8.0 * crate::graph::picture::geom_of(desk.picture.zoom);
        let mut letters = Vec::new();
        /// One shape searched for the longest edge and for letter boxes.
        /// A line segment whose midpoint is inside the portal and whose span is greater than 40 replaces a shorter match.
        /// A text galley stores its top and its character count. A vector walks each child.
        /// It does not change shape.
        /// shape is the shape to walk.
        /// port is the portal that must contain the midpoint.
        /// letters receives each galley top and its character count.
        /// found receives the longest segment and its span.
        /// It returns nothing.
        fn walk(
            shape: &egui::Shape,
            port: egui::Rect,
            letters: &mut Vec<(egui::Pos2, usize)>,
            found: &mut Option<([egui::Pos2; 2], f32)>,
        ) {
            match shape {
                egui::Shape::LineSegment { points, .. } => {
                    let mid = egui::pos2(
                        (points[0].x + points[1].x) * 0.5,
                        (points[0].y + points[1].y) * 0.5,
                    );
                    let span = points[0].distance(points[1]);
                    if port.contains(mid) && span > 40.0 && found.as_ref().is_none_or(|(_, prior)| span > *prior)
                    {
                        *found = Some((*points, span));
                    }
                }
                egui::Shape::Text(text) => {
                    letters.push((text.pos, text.galley.text().chars().count().max(1)));
                }
                egui::Shape::Vec(list) => {
                    for child in list {
                        walk(child, port, letters, found);
                    }
                }
                _ => {}
            }
        }
        let mut found = None;
        for clipped in shapes {
            walk(&clipped.shape, port, &mut letters, &mut found);
        }
        let (points, _) = found.expect("a painted edge");
        let clear = |point: egui::Pos2| {
            if !port.contains(point) {
                return false;
            }
            letters.iter().all(|(at, chars)| {
                let right = at.x + face_px * (*chars as f32);
                let bottom = at.y + high;
                !(point.x >= at.x && point.x < right && point.y >= at.y && point.y < bottom)
            })
        };
        let start = points[0];
        let end = points[1];
        let mid = egui::pos2((start.x + end.x) * 0.5, (start.y + end.y) * 0.5);
        if clear(mid) {
            return mid;
        }
        for step in 1..24 {
            let shift = step as f32 * 0.02;
            for t in [0.5 - shift, 0.5 + shift] {
                if !(0.04..=0.96).contains(&t) {
                    continue;
                }
                let point = start + (end - start) * t;
                if clear(point) {
                    return point;
                }
            }
        }
        mid
    }

    /// The seats and scroll used for a load-view drag.
    /// It seats house, home, and bird, zeros the pan and the shift, clears the pick, and sets the follow scroll to 80 by 36.
    /// It does not change the model.
    /// desk is the desk to reset.
    /// It returns nothing.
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

    /// A drag during a scrolled view moves the painted node and not the empty ground.
    /// It grows the canvas, scrolls, and drags the house glyph. House and home move together and bird stays, and the drop asks to keep and to save.
    /// A drag on the home letters moves only home, and that drop asks to keep and to save.
    /// A drag on the long edge moves one end and that end's meat, not both ends, and that drop asks to keep and to save.
    /// A plain drag on an empty pixel leaves the seats and the offset and does not ask.
    /// A canvas-key drag on that pixel pans, leaves the seats, and does not ask.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
        assert!(desk.take_keep_ask(), "an intent drop did not keep the seats");
        assert!(desk.take_save_ask(), "an intent drop did not ask the window to store");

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
        assert!(desk.take_keep_ask(), "a meat-word drop did not keep the seats");
        assert!(desk.take_save_ask(), "a meat-word drop did not ask the window to store");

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
        assert!(desk.take_keep_ask(), "an edge drop did not keep the nearer node");
        assert!(desk.take_save_ask(), "an edge drop did not ask the window to store");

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
        assert!(!desk.take_keep_ask(), "empty ground wrote the seats");
        assert!(!desk.take_save_ask());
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
        assert!(!desk.take_keep_ask(), "a ctrl drag wrote the seats");
        assert!(!desk.take_save_ask());
    }

    /// A zoom keeps the picture point under the center of the pane.
    /// It seats house and bird inside the portal, stores the center point, and sets the strip zoom to 150.
    /// The new offset still puts that point at the center, the seats stay, and both words stay inside the portal.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
        let scale = crate::graph::picture::geom_of(desk.picture.zoom);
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

    /// A zoom centers the graph when a node would leave the pane.
    /// It seats house and bird so that a zoom of 400 would push a node out, then sets that zoom.
    /// The cluster midpoint lands at the pane center, and the seats and the pan stay.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
        let scale = crate::graph::picture::geom_of(100);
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
        let scale = crate::graph::picture::geom_of(desk.picture.zoom);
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

    /// One paint with the footer mood on.
    /// It paints desk at 1100 by 700 with the mood on and the mood line house bird.
    /// It does not return the shapes.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// events are the pointer events for that frame.
    /// It returns nothing.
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

    /// A click on Reset Layout places the selected radial layout and homes the cluster.
    /// It opens the tools, paints with the mood on, and checks that BB2 stays inside the bar and that mood words seat.
    /// It presses RADIAL, nudges house, sets a pan, and clicks near the left of BB2.
    /// The fresh radial seats return, the pan changes, the cluster sits near the pane center, and the page stays 13.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
        let scale = geom_of(desk.picture.zoom);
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

    /// Reset Layout homes a picture the wheel has scrolled.
    /// It opens the tools, grows the canvas, and scrolls with the wheel until the offset moves.
    /// A click near the left of BB2, followed by one quiet frame, brings the offset length under 1.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// Reset centers the cluster, and a canvas drag can bring a far node into view.
    /// It seats house at the origin and bird at 4000 by 2200, sets a pan and a shift, and paints with a home scroll.
    /// The midpoint is near the pane center, the canvas is larger than the view, and bird starts outside.
    /// A canvas-key drag moves the offset.
    /// Seating the view on bird brings bird inside, and both seats stay.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The x of one exact galley.
    /// It walks the shapes and keeps the last text position whose galley equals word.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// word is the exact galley text.
    /// It returns that x.
    fn label_x(shapes: &[egui::epaint::ClippedShape], word: &str) -> f32 {
        /// One shape searched for a galley's x.
        /// A matching text galley stores its x, replacing an earlier match.
        /// A vector walks each child.
        /// It does not change shape.
        /// shape is the shape to walk.
        /// word is the exact galley text.
        /// found is the slot that receives the last x.
        /// It returns nothing.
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

    /// A hot button does not move the row.
    /// It sets the context zoom to 1.3 and the native pixels per point to 1.5, and paints with the tools open.
    /// Hovering a point near the upper edge leaves the MODEL label's x in place.
    /// Hovering the lower row leaves RESET LAYOUT and DEMOTE in place across repeated moves.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// MODEL, LOAD, and STOP each ask once.
    /// It sets a note, presses MODEL, reads the model ask, checks that the note is empty, and checks that a second read is false.
    /// It presses LOAD, reads the load ask, checks that the note is empty, and checks that a second read is false.
    /// It presses STOP and reads the stop ask.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// The x and y of one showing seat.
    /// It finds the seat whose id matches and reads that x and y.
    /// It does not change desk.
    /// desk is the desk to read.
    /// id is the seat id.
    /// It returns that pair.
    fn seat_at(desk: &GraphDesk, id: &str) -> (i32, i32) {
        let seat = desk.seats.iter().find(|seat| seat.id == id).expect(id);
        (seat.x, seat.y)
    }

    /// An intent drag pulls its meat words and leaves the other intent.
    /// A nudge of house by 7 and -3 moves house, home, and porch, and leaves bird and wing.
    /// A nudge of porch by 4 and 1 moves only porch.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
            keep: false,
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
            keep: false,
        });
        assert_eq!(seat_at(&desk, "porch"), (5, 6));
        assert_eq!(seat_at(&desk, "house"), (17, 17));
        assert_eq!(seat_at(&desk, "home"), (21, 37));
        assert_eq!(seat_at(&desk, "wing"), (90, 30));
    }

    /// A discarded press pass still drags the painted glyph.
    /// The first pass adds space and asks egui to discard the layout.
    /// A later move to the right increases house's x.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// A drag widget covering the picture still follows the node.
    /// It paints an interact sense over the portal, presses the house glyph, and moves the pointer.
    /// House's x and y both change.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_cover_drag_follows_the_node() {
        let ctx = egui::Context::default();
        let mut desk = lone_house();
        let show = |ctx: &egui::Context, desk: &mut GraphDesk, events: Vec<egui::Event>| {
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
                    egui::CentralPanel::default().show(ctx, |ui| {
                        desk.ui(ui, false, "");
                        if let Some(port) = desk.picture_rect {
                            let _ = ui.interact(
                                port,
                                ui.make_persistent_id("glyph-cover"),
                                egui::Sense::click_and_drag(),
                            );
                        }
                    });
                },
            );
            let shapes = std::mem::take(&mut output.shapes);
            output.textures_delta.clear();
            shapes
        };
        let shapes = show(&ctx, &mut desk, Vec::new());
        let center = house_center(&desk, &shapes);
        let before = seat_at(&desk, "house");
        show(&ctx, &mut desk, vec![egui::Event::PointerMoved(center)]);
        show(&ctx, &mut desk, vec![pointer_button(center, true)]);
        show(
            &ctx,
            &mut desk,
            vec![egui::Event::PointerMoved(center + egui::vec2(80.0, 24.0))],
        );
        let moved = seat_at(&desk, "house");
        assert!(
            moved.0 > before.0 && moved.1 != before.1,
            "a cover over the glyph left the seat at {before:?} -> {moved:?}"
        );
    }

    /// A release holds the seat on the next quiet frame.
    /// It adds neighbor intents, drags house, and checks that the seat moved.
    /// The release and the next quiet frame both keep that dragged seat.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_release_holds_the_seat() {
        let ctx = egui::Context::default();
        let mut desk = lone_house();
        for index in 0..24 {
            let name = format!("neighbor-{index}");
            desk.model.add_intent(&name);
            desk.seats.push(crate::graph::layout::Seat {
                id: name,
                x: 80 + (index % 6) * 36,
                y: 80 + (index / 6) * 36,
            });
        }
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let center = house_center(&desk, &shapes);
        let before = seat_at(&desk, "house");
        press_drag(&ctx, &mut desk, center, center + egui::vec2(80.0, 24.0));
        let dragged = seat_at(&desk, "house");
        assert!(
            dragged.0 > before.0 && dragged.1 != before.1,
            "the press left the seat at {before:?} -> {dragged:?}"
        );
        show_quiet(
            &ctx,
            &mut desk,
            vec![pointer_button(center + egui::vec2(80.0, 24.0), false)],
        );
        let released = seat_at(&desk, "house");
        show_quiet(&ctx, &mut desk, Vec::new());
        let held = seat_at(&desk, "house");
        assert_eq!(
            released, dragged,
            "the release slid the node {dragged:?} -> {released:?}"
        );
        assert_eq!(held, dragged, "the next frame slid the node {dragged:?} -> {held:?}");
    }

    /// A drop keeps the painted place.
    /// A lone drop keeps the painted spot, the seat, and the offset, and asks to keep and to save.
    /// A force drop keeps house and home, moves porch with them, and leaves bird.
    /// A drag on the home letters moves only that meat word.
    /// A page-10 drop keeps the page, does not store a pending place, and a short drag still moves the seat.
    /// A climb off the frame keeps the climbed spot, the seat, and the offset.
    /// Layered and radial drops keep the dragged intent and its meat, leave the other intent, and ask to keep and to save.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_drop_keeps_the_painted_place() {
        let ctx = egui::Context::default();
        let mut desk = lone_house();
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let start = house_center(&desk, &shapes);
        let origin = seat_at(&desk, "house");
        let pull = egui::vec2(80.0, 24.0);
        press_drag(&ctx, &mut desk, start, start + pull);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let dragged_spot = house_center(&desk, &shapes);
        let dragged = seat_at(&desk, "house");
        let dragged_offset = desk.picture_offset;
        show_quiet(&ctx, &mut desk, vec![pointer_button(start + pull, false)]);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let dropped = house_center(&desk, &shapes);
        let seat = seat_at(&desk, "house");
        let offset = desk.picture_offset;
        assert!(
            (dropped.x - dragged_spot.x).abs() < 2.0 && (dropped.y - dragged_spot.y).abs() < 2.0,
            "the drop painted the node back, start {start:?} dragged {dragged_spot:?} dropped {dropped:?} seat {seat:?} offset {offset:?}"
        );
        assert_eq!(seat, dragged, "the drop put the seat back {dragged:?} -> {seat:?}");
        assert_ne!(seat, origin, "the drop left the origin {origin:?}");
        assert_eq!(offset, dragged_offset, "the scroll took the move back");
        assert!(desk.take_keep_ask(), "the drop did not ask to keep the seats");
        assert!(desk.take_save_ask(), "the drop did not ask the window to store");

        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "home");
        desk.model.add_word("house", "porch");
        desk.model.add_intent("bird");
        desk.press("FORCE");
        let porch_before = seat_at(&desk, "porch");
        let bird_before = seat_at(&desk, "bird");
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let start = house_center(&desk, &shapes);
        press_drag(&ctx, &mut desk, start, start + egui::vec2(90.0, -40.0));
        let dragged = seat_at(&desk, "house");
        let home_dragged = seat_at(&desk, "home");
        show_quiet(&ctx, &mut desk, vec![pointer_button(start + egui::vec2(90.0, -40.0), false)]);
        show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(seat_at(&desk, "house"), dragged, "force drop restored house");
        assert_eq!(seat_at(&desk, "home"), home_dragged, "force drop restored home");
        assert_ne!(seat_at(&desk, "porch"), porch_before, "porch stayed");
        assert_eq!(seat_at(&desk, "bird"), bird_before, "bird moved");
        assert!(desk.take_keep_ask());
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let home_at = text_spots(&shapes, "home")
            .into_iter()
            .find(|pos| desk.picture_rect.expect("picture").contains(*pos))
            .expect("home letter");
        let home_held = seat_at(&desk, "home");
        let house_held = seat_at(&desk, "house");
        let porch_held = seat_at(&desk, "porch");
        press_drag(&ctx, &mut desk, home_at, home_at + egui::vec2(36.0, 12.0));
        show_quiet(&ctx, &mut desk, vec![pointer_button(home_at + egui::vec2(36.0, 12.0), false)]);
        show_quiet(&ctx, &mut desk, Vec::new());
        assert_ne!(seat_at(&desk, "home"), home_held, "the meat word snapped back");
        assert_eq!(seat_at(&desk, "house"), house_held, "a meat word moved its intent");
        assert_eq!(seat_at(&desk, "porch"), porch_held, "a meat word moved its sibling");
        assert_eq!(seat_at(&desk, "bird"), bird_before, "a meat word moved another intent");

        let ctx = egui::Context::default();
        let mut desk = lone_house();
        desk.strip.page = 10;
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let start = house_center(&desk, &shapes);
        press_drag(&ctx, &mut desk, start, start + egui::vec2(120.0, 36.0));
        let dragged = seat_at(&desk, "house");
        show_quiet(&ctx, &mut desk, vec![pointer_button(start + egui::vec2(120.0, 36.0), false)]);
        show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(seat_at(&desk, "house"), dragged, "page 10 drop laid the node again");
        assert_eq!(desk.strip.page, 10, "page 10 drop left the page");
        assert!(desk.pending_place.is_none(), "page 10 drop waited to place");
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let start = house_center(&desk, &shapes);
        let before = seat_at(&desk, "house");
        press_drag(&ctx, &mut desk, start, start + egui::vec2(5.0, 0.0));
        show_quiet(&ctx, &mut desk, vec![pointer_button(start + egui::vec2(5.0, 0.0), false)]);
        assert_eq!(desk.strip.page, 10, "a short drag placed the page");
        assert!(desk.pending_place.is_none(), "a short drag waited to place");
        assert_ne!(seat_at(&desk, "house"), before, "a short drag snapped back");

        let ctx = egui::Context::default();
        let mut desk = lone_house();
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let mut at = house_center(&desk, &shapes);
        let start = at;
        show_quiet(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)]);
        show_quiet(&ctx, &mut desk, vec![pointer_button(at, true)]);
        for _ in 0..18 {
            at.y -= 24.0;
            show_quiet(&ctx, &mut desk, vec![egui::Event::PointerMoved(at)]);
        }
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let climbed = house_center(&desk, &shapes);
        let climbed_seat = seat_at(&desk, "house");
        let climbed_offset = desk.picture_offset;
        show_quiet(&ctx, &mut desk, vec![pointer_button(at, false)]);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let dropped = house_center(&desk, &shapes);
        assert!(
            (dropped.x - climbed.x).abs() < 2.0 && (dropped.y - climbed.y).abs() < 2.0,
            "the climb snapped, climbed {climbed:?} dropped {dropped:?} start {start:?}"
        );
        assert_eq!(seat_at(&desk, "house"), climbed_seat);
        assert_eq!(desk.picture_offset, climbed_offset);

        for word in ["LAYERED", "RADIAL"] {
            let ctx = egui::Context::default();
            let mut desk = GraphDesk::default();
            desk.model.add_intent("house");
            desk.model.add_word("house", "home");
            desk.model.add_intent("bird");
            desk.press(word);
            assert!(desk.take_save_ask(), "{word} place did not store");
            let shapes = show_quiet(&ctx, &mut desk, Vec::new());
            let start = house_center(&desk, &shapes);
            let before = seat_at(&desk, "house");
            let bird_before = seat_at(&desk, "bird");
            press_drag(&ctx, &mut desk, start, start + egui::vec2(48.0, 16.0));
            let dragged = seat_at(&desk, "house");
            let home_dragged = seat_at(&desk, "home");
            show_quiet(
                &ctx,
                &mut desk,
                vec![pointer_button(start + egui::vec2(48.0, 16.0), false)],
            );
            show_quiet(&ctx, &mut desk, Vec::new());
            assert_ne!(dragged, before, "{word} drag stayed");
            assert_eq!(seat_at(&desk, "house"), dragged, "{word} drop snapped");
            assert_eq!(seat_at(&desk, "home"), home_dragged, "{word} meat snapped");
            assert_eq!(seat_at(&desk, "bird"), bird_before, "{word} moved the other node");
            assert!(desk.take_keep_ask(), "{word} drop did not keep");
            assert!(desk.take_save_ask(), "{word} drop did not ask the window to store");
        }
    }

    /// Whether one word's letters sit inside the portal.
    /// It is true when any text spot of word lies in the picture rect.
    /// It does not change desk or shapes.
    /// desk is the desk whose portal is used.
    /// shapes is the painted shapes.
    /// word is the exact galley text.
    /// It returns that test.
    fn in_picture(desk: &GraphDesk, shapes: &[egui::epaint::ClippedShape], word: &str) -> bool {
        let port = desk.picture_rect.expect("picture");
        text_spots(shapes, word).iter().any(|pos| port.contains(*pos))
    }

    /// A click with no drag.
    /// It moves the pointer to at, presses, and releases.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// at is the click point.
    /// It returns nothing.
    fn click_at(ctx: &egui::Context, desk: &mut GraphDesk, at: egui::Pos2) {
        show_quiet(ctx, desk, vec![egui::Event::PointerMoved(at)]);
        show_quiet(ctx, desk, vec![pointer_button(at, true)]);
        show_quiet(ctx, desk, vec![pointer_button(at, false)]);
    }

    /// Whether any galley contains a word.
    /// It is true when any clipped shape's walk finds that word.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// word is the text to find.
    /// It returns that presence.
    fn shape_has(shapes: &[egui::epaint::ClippedShape], word: &str) -> bool {
        /// Whether one shape contains a word.
        /// A text galley that contains word returns true.
        /// A vector returns true when any child does.
        /// Any other shape returns false.
        /// It does not change shape.
        /// shape is the shape to walk.
        /// word is the text to find.
        /// It returns that presence.
        fn walk(shape: &egui::Shape, word: &str) -> bool {
            match shape {
                egui::Shape::Text(text) => text.galley.text().contains(word),
                egui::Shape::Vec(list) => list.iter().any(|child| walk(child, word)),
                _ => false,
            }
        }
        shapes.iter().any(|clipped| walk(&clipped.shape, word))
    }

    /// The palette chooser paints, and a swatch writes the first slot.
    /// It presses PALETTE, checks that the model ask is clear, and paints the chooser.
    /// The paint includes Palette, the first bar, Red, Hex, Swatches, and Close.
    /// House takes the first slot color and bird keeps its own color.
    /// A click on the swatch sets slot 0 and house to that swatch and leaves bird, and the model ask stays clear.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn the_palette_window_paints() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.model.set_color("bird", Some("#ABCDEF".to_string()));
        show_quiet(&ctx, &mut desk, Vec::new());
        desk.press("PALETTE");
        assert!(!desk.take_model_ask());
        assert!(desk.slots.is_open());
        show_quiet(&ctx, &mut desk, Vec::new());
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(shape_has(&shapes, "Palette"), "the chooser title is missing");
        assert!(shape_has(&shapes, "#6B93FF"), "the first bar is missing");
        assert!(shape_has(&shapes, "Red"), "the red slider is missing");
        assert!(shape_has(&shapes, "Hex"), "the hex field is missing");
        assert!(shape_has(&shapes, "Swatches"), "the swatches are missing");
        assert!(shape_has(&shapes, "Close"), "the close control is missing");
        assert_eq!(desk.model.color("house"), Some("#6B93FF"));
        assert_eq!(desk.model.color("bird"), Some("#ABCDEF"));
        let at = desk.slots.sample_at.expect("swatch");
        click_at(&ctx, &mut desk, at);
        assert_eq!(desk.slots.ink(0), "#112233");
        assert_eq!(desk.model.color("house"), Some("#112233"));
        assert_eq!(desk.model.color("bird"), Some("#ABCDEF"));
        assert!(!desk.take_model_ask());
    }

    /// A color bar selects the intents that wear that color.
    /// It colors kettle and harbor with the first slot and lamp with another color, opens the chooser, and clicks the bar.
    /// The pick is kettle then harbor, lamp is not picked, and the selection is harbor.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_color_bar_selects_the_nodes() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("kettle");
        desk.model.add_intent("harbor");
        desk.model.add_intent("lamp");
        desk.model.set_color("kettle", Some("#6B93FF".to_string()));
        desk.model.set_color("harbor", Some("#6b93ff".to_string()));
        desk.model.set_color("lamp", Some("#ABCDEF".to_string()));
        desk.press("PALETTE");
        show_quiet(&ctx, &mut desk, Vec::new());
        let at = desk.slots.bar_at.expect("bar");
        click_at(&ctx, &mut desk, at);
        assert!(desk.picked.iter().any(|id| id == "kettle"));
        assert!(desk.picked.iter().any(|id| id == "harbor"));
        assert!(!desk.picked.iter().any(|id| id == "lamp"));
        assert_eq!(desk.selected.as_deref(), Some("harbor"));
        assert_eq!(desk.picked, vec!["kettle".to_string(), "harbor".to_string()]);
    }

    /// A palette bar centers the last intent that wears that color.
    /// The first bar selects harbor, leaves lamp out, and scrolls harbor to the view center.
    /// A bar with no wearer leaves the pick, the selection, and the follow scroll.
    /// It does not paint a frame.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_palette_bar_centers_the_node() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("kettle");
        desk.model.add_intent("harbor");
        desk.model.add_intent("lamp");
        desk.model.set_color("kettle", Some("#6B93FF".to_string()));
        desk.model.set_color("harbor", Some("#6B93FF".to_string()));
        desk.model.set_color("lamp", Some("#ABCDEF".to_string()));
        desk.view = egui::vec2(400.0, 300.0);
        desk.seats = vec![
            crate::graph::layout::Seat { id: "kettle".into(), x: 40, y: 40 },
            crate::graph::layout::Seat { id: "harbor".into(), x: 900, y: 700 },
            crate::graph::layout::Seat { id: "lamp".into(), x: 20, y: 20 },
        ];
        desk.focus_palette(0);
        assert_eq!(desk.selected.as_deref(), Some("harbor"));
        assert!(!desk.picked.iter().any(|id| id == "lamp"));
        let offset = desk.follow_scroll.expect("the bar scrolls");
        let (x, y) = desk.drawn_xy("harbor").expect("harbor seat");
        let (sx, sy) = desk.picture.screen_spot(x, y);
        let dx = (sx - offset.x) - desk.view.x * 0.5;
        let dy = (sy - offset.y) - desk.view.y * 0.5;
        assert!(dx.abs() <= 2.0, "x {dx}");
        assert!(dy.abs() <= 2.0, "y {dy}");
        let kept = desk.follow_scroll;
        let kept_picked = desk.picked.clone();
        let kept_selected = desk.selected.clone();
        desk.focus_palette(2);
        assert_eq!(desk.picked, kept_picked);
        assert_eq!(desk.selected, kept_selected);
        assert_eq!(desk.follow_scroll, kept);
    }

    /// The chooser lists a worn slot and does not grow while it is open.
    /// House wears the first slot and lamp wears a color with no slot.
    /// The open list shows the worn bar, hides the unworn second slot, and hides the foreign color.
    /// Setting lamp to the second slot while the chooser is open does not add that bar.
    /// A chooser whose only color has no slot leaves slot 0 and the lamp color unchanged when a swatch is clicked.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn the_palette_lists_worn_colors() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("lamp");
        desk.model.set_color("house", Some("#6B93FF".to_string()));
        desk.model.set_color("lamp", Some("#ABCDEF".to_string()));
        desk.press("PALETTE");
        show_quiet(&ctx, &mut desk, Vec::new());
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        let slot_one = desk.slots.ink(1);
        assert!(shape_has(&shapes, "0  #6B93FF"), "the worn bar is missing");
        assert!(!shape_has(&shapes, &format!("1  {slot_one}")), "an unworn slot is listed");
        assert!(!shape_has(&shapes, "  #ABCDEF"), "a foreign color has a bar");
        desk.model.set_color("lamp", Some(slot_one.clone()));
        let again = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(!shape_has(&again, &format!("1  {slot_one}")), "the open list grew");
        assert!(shape_has(&again, "0  #6B93FF"), "the worn bar left");

        let mut quiet = GraphDesk::default();
        quiet.model.add_intent("lamp");
        quiet.model.set_color("lamp", Some("#ABCDEF".to_string()));
        quiet.press("PALETTE");
        show_quiet(&ctx, &mut quiet, Vec::new());
        show_quiet(&ctx, &mut quiet, Vec::new());
        let at = quiet.slots.sample_at.expect("swatch");
        let before = quiet.slots.ink(0);
        click_at(&ctx, &mut quiet, at);
        assert_eq!(quiet.slots.ink(0), before);
        assert_eq!(quiet.model.color("lamp").as_deref(), Some("#ABCDEF"));
    }

    /// The action buttons run on the desk and leave the page unless the button is a page.
    /// WHOLE then REICHENBACH sets the filter and keeps the page.
    /// An allow list of bird lists only bird, and WHOLE lists house and bird.
    /// PALETTE does not ask for the model.
    /// PIN with no selection cautions and does not save.
    /// PIN on house pins and saves.
    /// MERGE joins lane and path, and SPLIT separates lane.
    /// PROMOTE turns lane into an intent seated at least 96 to the right of house.
    /// DEMOTE from the closer picture clears the focus and returns lane to house.
    /// Color without stored ink cautions, and stored ink colors house without a save.
    /// EVERYTHING shows page 10.
    /// A place on an intent waits, and finishing that place goes to page 1 at that point.
    /// A place on empty ground goes to page 1 at once.
    /// Page 9 leaves the page.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
            keep: false,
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
            keep: false,
            place: Some((40, 70)),
        });
        assert_eq!(desk.strip.page, 1);
        assert_eq!(seat_at(&desk, "house"), (40, 70));
        let before = desk.strip.page;
        desk.show_page(9);
        assert_eq!(desk.strip.page, before);
    }

    /// REICHENBACH rings the intents the sink will not carry.
    /// It presses REICHENBACH, keeps the page, does not save, lists nothing, and rings house, lane, and bird.
    /// Allowing bird lists bird and clears bird's ring, and house stays ringed.
    /// WHOLE lists both intents, clears the rings, keeps the page, and does not save.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn reichenbach_marks_the_intents_the_sink_will_not_carry() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        let page = desk.strip.page;
        desk.model.add_intent("house");
        desk.model.add_word("house", "lane");
        desk.model.add_intent("bird");
        desk.press("REICHENBACH");
        assert_eq!(desk.filter(), "REICHENBACH");
        assert_eq!(desk.strip.page, page);
        assert!(!desk.take_save_ask());
        assert!(desk.listed_intents().is_empty());
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(orange_near(&shapes, "house"), "house wears the lost ring");
        assert!(orange_near(&shapes, "lane"), "lane wears the lost ring");
        assert!(orange_near(&shapes, "bird"), "bird wears the lost ring");
        desk.allow(&["bird".to_string()]);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(desk.listed_intents(), vec!["bird".to_string()]);
        assert!(orange_near(&shapes, "house"), "house stays lost");
        assert!(!orange_near(&shapes, "bird"), "an allowed intent stays clear");
        desk.press("WHOLE");
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert_eq!(desk.listed_intents(), vec!["house".to_string(), "bird".to_string()]);
        assert!(!orange_near(&shapes, "house"), "WHOLE clears the lost ring");
        assert!(!orange_near(&shapes, "bird"));
        assert_eq!(desk.strip.page, page);
        assert!(!desk.take_save_ask());
    }

    /// A cell window keeps the intents that fit and rings the ones that do not.
    /// A window of 256000 lists older, newer, and bare, and none of them wear a ring.
    /// A window of 8 lists newer and bare, rings older and dust, and leaves newer and spark clear.
    /// The page stays and it does not save.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_cell_window_keeps_the_intents_that_fit() {
        let ctx = egui::Context::default();
        let mut desk = GraphDesk::default();
        let page = desk.strip.page;
        desk.model.add_intent("older");
        desk.model.add_word("older", "dust");
        desk.model.evidence("older", "card-old", "dust");
        desk.model.add_intent("newer");
        desk.model.add_word("newer", "spark");
        desk.model.evidence("newer", "card-new", "spark");
        desk.model.add_intent("bare");
        desk.seat_sink(
            256_000,
            vec![
                crate::graph::sink::Seat {
                    card: "card-old".into(),
                    user: "x".repeat(40),
                    reply: "x".repeat(40),
                    head: false,
                },
                crate::graph::sink::Seat {
                    card: "card-new".into(),
                    user: "hi".into(),
                    reply: "yo".into(),
                    head: false,
                },
            ],
        );
        desk.press("REICHENBACH");
        assert_eq!(desk.filter(), "REICHENBACH");
        assert_eq!(desk.strip.page, page);
        assert!(!desk.take_save_ask());
        assert_eq!(
            desk.listed_intents(),
            vec!["older".to_string(), "newer".to_string(), "bare".to_string()]
        );
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(!orange_near(&shapes, "older"), "a wide window leaves the older intent clear");
        assert!(!orange_near(&shapes, "dust"));
        assert!(!orange_near(&shapes, "newer"));
        assert!(!orange_near(&shapes, "spark"));
        desk.seat_sink(
            8,
            vec![
                crate::graph::sink::Seat {
                    card: "card-old".into(),
                    user: "x".repeat(40),
                    reply: "x".repeat(40),
                    head: false,
                },
                crate::graph::sink::Seat {
                    card: "card-new".into(),
                    user: "hi".into(),
                    reply: "yo".into(),
                    head: false,
                },
            ],
        );
        assert_eq!(desk.listed_intents(), vec!["newer".to_string(), "bare".to_string()]);
        let shapes = show_quiet(&ctx, &mut desk, Vec::new());
        assert!(orange_near(&shapes, "older"), "the older intent wears the lost ring");
        assert!(orange_near(&shapes, "dust"), "the older meat word wears the lost ring");
        assert!(!orange_near(&shapes, "newer"), "the newer intent stays clear");
        assert!(!orange_near(&shapes, "spark"), "the newer meat word stays clear");
        assert_eq!(desk.strip.page, page);
        assert!(!desk.take_save_ask());
    }

    /// Whether an orange ring sits near one word.
    /// No text spot returns false.
    /// Otherwise it is true when some spot is within 48 pixels of an orange circle center.
    /// It does not change shapes.
    /// shapes is the painted shapes.
    /// word is the exact galley text.
    /// It returns that nearness.
    fn orange_near(shapes: &[egui::epaint::ClippedShape], word: &str) -> bool {
        let spots = text_spots(shapes, word);
        if spots.is_empty() {
            return false;
        }
        let mut rings = Vec::new();
        for clipped in shapes {
            walk_orange(&clipped.shape, &mut rings);
        }
        // The hundred view puts a neighbor ring near seventy pixels. The word's own ring sits under seven.
        spots.iter().any(|spot| rings.iter().any(|ring| ring.distance(*spot) < 48.0))
    }

    /// The centers of the orange rings in one shape.
    /// A circle whose stroke is red 255, green 102, blue 0, and whose alpha is above zero, pushes its center.
    /// A vector walks each child.
    /// It does not change shape.
    /// shape is the shape to walk.
    /// rings is the list that receives the centers.
    /// It returns nothing.
    fn walk_orange(shape: &egui::Shape, rings: &mut Vec<egui::Pos2>) {
        match shape {
            egui::Shape::Circle(circle) => {
                let color = circle.stroke.color;
                if color.r() == 0xFF && color.g() == 0x66 && color.b() == 0x00 && color.a() > 0 {
                    rings.push(circle.center);
                }
            }
            egui::Shape::Vec(list) => {
                for child in list {
                    walk_orange(child, rings);
                }
            }
            _ => {}
        }
    }

    /// A double-click on an intent opens the closer picture and leaves the stored seats.
    /// Two clicks on house open the force close picture, keep the zoom, show page 12, and match the force offsets.
    /// Lane and wing are not in that picture.
    /// A drag in the close picture does not write the stored seats and does not ask to keep or to save, and a second focus on house keeps the dragged close place.
    /// A nudge of bird moves only the close seat.
    /// Two clicks on bird focus bird and keep the held page.
    /// EVERYTHING clears the focus, restores the zoom, and shows lane and wing again.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
        assert!(!desk.strip.layout_quiet);
        assert_eq!(desk.focus_layout.as_deref(), Some("force"));
        assert_eq!(seat_at(&desk, "bird"), (400, 0));
        assert_eq!(seat_at(&desk, "lane"), (80, 40));
        assert_eq!(seat_at(&desk, "roof"), (0, 400));
        assert_eq!(desk.picture.close_xy("house"), Some((0, 0)));
        assert_eq!(close_offset(&desk, "home"), placed_offset(&desk, layout::LayoutKind::Force, "home"));
        assert_eq!(close_offset(&desk, "bird"), placed_offset(&desk, layout::LayoutKind::Force, "bird"));
        assert_eq!(close_offset(&desk, "roof"), placed_offset(&desk, layout::LayoutKind::Force, "roof"));
        assert_eq!(desk.picture.close_xy("lane"), None);
        assert_eq!(desk.picture.close_xy("wing"), None);
        let stored_house = seat_at(&desk, "house");
        let stored_home = seat_at(&desk, "home");
        let stored_bird = seat_at(&desk, "bird");
        let house_now = house_center(&desk, &shapes);
        press_drag(&ctx, &mut desk, house_now, house_now + egui::vec2(40.0, 12.0));
        release_at(&ctx, &mut desk, house_now + egui::vec2(40.0, 12.0));
        assert_eq!(seat_at(&desk, "house"), stored_house, "a closer drag wrote the seat");
        assert_eq!(seat_at(&desk, "home"), stored_home, "a closer drag wrote a meat word");
        assert_eq!(seat_at(&desk, "bird"), stored_bird, "a closer drag wrote another node");
        assert_ne!(
            desk.picture.close_xy("house"),
            Some((0, 0)),
            "the closer picture stayed"
        );
        let dragged = desk.picture.close_xy("house");
        desk.focus("house");
        assert_eq!(desk.picture.close_xy("house"), dragged, "the same intent kept the drag");
        assert!(!desk.take_keep_ask(), "a closer drag wrote the seats");
        assert!(!desk.take_save_ask());
        assert!(in_picture(&desk, &shapes, "house"));
        assert!(in_picture(&desk, &shapes, "home"));
        assert!(in_picture(&desk, &shapes, "bird"));
        assert!(in_picture(&desk, &shapes, "roof"));
        assert!(!in_picture(&desk, &shapes, "lane"), "an unattached intent stayed in the close-up");
        assert!(!in_picture(&desk, &shapes, "wing"), "a door kept its meat word");
        let (bird_x, bird_y) = desk.picture.close_xy("bird").expect("bird");
        desk.take_stroke(crate::graph::picture::Stroke {
            select: None,
            more: false,
            focus: false,
            menu: None,
            place: None,
            nudge: Some(("bird".into(), 10, 0)),
            pan: None,
            keep: false,
        });
        assert_eq!(seat_at(&desk, "bird"), (400, 0), "the stored seat moved");
        assert_eq!(desk.picture.close_xy("bird"), Some((bird_x + 10, bird_y)));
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

    /// A held mood ignores the footer, and a released mood can disable a mood intent.
    /// Holding the mood and seating warm hearth does not add warm and does not disable house.
    /// Releasing the mood, adding warm, and seating the footer off disables warm, does not exclude it, and does not disable house.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// A quiet load draws no mood intent, and a live load keeps one.
    /// Seating the footer on and then off, then beginning a quiet load with the mood off, drops warm, hearth, house, and lane.
    /// Later footer seats do not add those words, including after the hold is released, while the mood is live and new.
    /// A second desk that seats the footer and begins a quiet load with the mood on keeps warm and hearth and lists warm.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// A pour from an older generation does not strip the live mood.
    /// It advances the generation twice, begins a quiet load with the mood on, and keeps warm and hearth.
    /// Landing the older generation returns false, leaves warm and hearth, does not add house, and does not hold the mood.
    /// A later footer seat keeps warm.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_stale_pour_keeps_the_live_mood() {
        let mut desk = GraphDesk::default();
        desk.seat_footer_mood(true, "warm hearth");
        let opening = desk.advance_generation();
        let load = desk.advance_generation();
        assert!(load > opening);
        desk.begin_quiet_load(true);
        assert!(desk.model.has_intent("warm"));
        assert!(desk.model.has_intent("hearth"));
        assert!(desk.listed_intents().iter().any(|id| id == "warm"));
        let mut stored = GraphModel::new("vault");
        stored.add_intent("house");
        assert!(!desk.land_poured(opening, stored, &[]));
        assert!(desk.model.has_intent("warm"));
        assert!(desk.model.has_intent("hearth"));
        assert!(!desk.model.has_intent("house"));
        assert!(desk.model.mood_live());
        assert!(!desk.mood_held);
        desk.seat_footer_mood(true, "warm hearth");
        assert!(desk.model.has_intent("warm"));
    }

    /// A pour of this generation ignores the footer and keeps the stored rows.
    /// It seats warm, advances the generation, and lands a model that has house.
    /// House replaces warm, the mood is not live, and the hold is set.
    /// A later footer seat does not add warm, and house stays listed.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_poured_graph_of_this_generation_ignores_mood() {
        let mut desk = GraphDesk::default();
        desk.seat_footer_mood(true, "warm hearth");
        assert!(desk.model.has_intent("warm"));
        let generation = desk.advance_generation();
        let mut stored = GraphModel::new("vault");
        stored.add_intent("house");
        assert!(desk.land_poured(generation, stored, &[]));
        assert!(desk.model.has_intent("house"));
        assert!(!desk.model.has_intent("warm"));
        assert!(!desk.model.mood_live());
        assert!(desk.mood_held);
        desk.seat_footer_mood(true, "warm hearth");
        assert!(!desk.model.has_intent("warm"));
        assert!(desk.listed_intents().iter().any(|id| id == "house"));
    }

    /// A failed save of this generation leaves the memory model and does not hold the footer.
    /// It begins a quiet load with the mood on and advances the generation.
    /// An older generation is not current, and this generation is.
    /// Warm and hearth stay, the mood stays live, and the hold stays clear.
    /// A later footer seat still lists both words.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_failed_save_of_this_generation_leaves_the_mood() {
        let mut desk = GraphDesk::default();
        desk.seat_footer_mood(true, "warm hearth");
        desk.begin_quiet_load(true);
        let generation = desk.advance_generation();
        assert!(!desk.recall_is_current(generation.wrapping_sub(1)));
        assert!(desk.model.has_intent("warm"));
        assert!(desk.recall_is_current(generation));
        assert!(desk.model.has_intent("warm"));
        assert!(desk.model.has_intent("hearth"));
        assert!(desk.model.mood_live());
        assert!(!desk.mood_held);
        desk.seat_footer_mood(true, "warm hearth");
        assert!(desk.listed_intents().iter().any(|id| id == "warm"));
        assert!(desk.listed_intents().iter().any(|id| id == "hearth"));
    }

    /// Clear Turns leaves the closer picture and keeps the zoom.
    /// It pins house, seats a quiet mood, focuses house, and clears the desk.
    /// The focus, house, the pin, the seats, and the pending count are gone.
    /// Warm is excluded, the zoom stays, and the close place of house is gone.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// One paint wide enough for the user pull-down.
    /// It paints desk at 1800 by 700 with the mood off and no pointer events.
    /// It does not return the shapes.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// It returns nothing.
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

    /// A click at 1800 by 700.
    /// It moves the pointer to at, presses, and releases.
    /// ctx is the egui context.
    /// desk is the desk to paint.
    /// at is the click point.
    /// It returns nothing.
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

    /// The pull-down sits under the intent badge and shows only while both bars are open.
    /// The preferred width is 160, the ceiling is 180, and a wide column clamps to 160 while a narrow column keeps its own width.
    /// A closed BB2 paints no combo.
    /// Opening the tools shows the combo under the badge, centered on the badge, at the preferred width.
    /// Folding the parent hides it, unfolding the parent restores it, and folding the tools hides it again.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// A fill does not choose, and a different name picks once.
    /// A heard desk filled with alice, a blank, alice again, and joe keeps alice and joe and shows alice, with no pick.
    /// Choosing joe counts one pick, stores joe, and the taken pick is joe once.
    /// An empty selection clears the shown name, leaves the pick count, and writes the empty-user tip.
    /// A quiet desk changes the shown name to joe and does not pick, and an empty choice does not pick.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// A later pane keeps the connected names and the first conversation.
    /// The shelf fills alice and joe with joe selected.
    /// A new pane inherits those names, that selection, and its own conversation.
    /// A later call with another conversation keeps the first conversation and a note written on the desk.
    /// An empty username returns nothing and is not held.
    /// A later empty fill clears the names and the selection.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// Two logins keep two graphs, and an empty name stores nothing.
    /// Alice keeps house, zoom 150, and open tools.
    /// Bob keeps bird, zoom 50, and closed tools.
    /// Lifting each name again returns that graph, and the conversation is not replaced.
    /// An empty lift is a transient empty desk, and storing it does not hold an empty name.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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

    /// A saved offset waits on the next frame, and a home scroll already owns the scroll.
    /// A negative x is stored as zero and a positive y is kept, the scroll is pending, and the zoom stays 100.
    /// The room is the canvas minus the view.
    /// A home scroll with no follow offset is still pending.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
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
    /// A closer picture keeps its own layout and leaves the stored seats.
    /// Layered seats are nudged, the page is set to 1, and focusing house shows page 11 with layered close offsets.
    /// Barn stays outside.
    /// FORCE, RADIAL, and LAYERED change only the close picture, keep the stored seats and the focus anchor, and do not save.
    /// EVERYTHING releases the focus and keeps the seats and the layered page.
    /// A later RADIAL on the wide picture replaces the seats.
    /// A painted LAYERED click on a force close picture switches that close layout and keeps the stored seats.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_focused_view_keeps_its_own_layout() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_intent("bird");
        desk.model.add_intent("lane");
        desk.model.add_intent("barn");
        desk.model.add_word("house", "home");
        desk.model.add_edge("house", "supports", "bird");
        desk.model.add_edge("house", "supports", "lane");
        desk.press("LAYERED");
        assert!(desk.take_save_ask());
        crate::graph::layout::nudge_group(&mut desk.seats, &desk.model, "bird", 900, 0);
        crate::graph::layout::nudge_group(&mut desk.seats, &desk.model, "lane", 0, 900);
        let stored = desk.seats.clone();
        desk.strip.page = 1;
        desk.focus("house");
        assert_eq!(desk.focus_id.as_deref(), Some("house"));
        assert_eq!(desk.strip.page, 11);
        assert!(!desk.strip.layout_quiet);
        assert_eq!(desk.focus_layout.as_deref(), Some("layered"));
        assert_eq!(desk.layout_kind.word(), "LAYERED");
        assert!(desk.picture.close_xy("barn").is_none());
        assert_eq!(close_offset(&desk, "bird"), placed_offset(&desk, layout::LayoutKind::Layered, "bird"));
        assert_eq!(close_offset(&desk, "lane"), placed_offset(&desk, layout::LayoutKind::Layered, "lane"));
        let opening = close_offset(&desk, "bird");
        let anchor = desk.picture.close_xy("house");
        desk.press("FORCE");
        assert_eq!(desk.seats, stored, "a closer layout wrote the stored seats");
        assert_eq!(desk.picture.close_xy("house"), anchor, "the focus left its anchor");
        assert_eq!(desk.focus_layout.as_deref(), Some("force"));
        assert_eq!(desk.strip.page, 12);
        assert!(!desk.strip.layout_quiet);
        assert_eq!(close_offset(&desk, "bird"), placed_offset(&desk, layout::LayoutKind::Force, "bird"));
        assert_ne!(close_offset(&desk, "bird"), opening, "force left the opening layout");
        assert!(desk.picture.close_xy("barn").is_none(), "an outside intent entered the neighborhood");
        assert!(!desk.take_save_ask(), "a closer layout stored the meta seats");
        desk.press("RADIAL");
        assert_eq!(desk.seats, stored);
        assert_eq!(desk.picture.close_xy("house"), anchor);
        assert_eq!(close_offset(&desk, "bird"), placed_offset(&desk, layout::LayoutKind::Radial, "bird"));
        desk.press("LAYERED");
        assert_eq!(desk.seats, stored);
        assert_eq!(close_offset(&desk, "lane"), placed_offset(&desk, layout::LayoutKind::Layered, "lane"));
        desk.press("EVERYTHING");
        assert_eq!(desk.focus_id, None);
        assert_eq!(desk.strip.page, 11);
        assert_eq!(desk.layout_kind.word(), "LAYERED");
        assert_eq!(desk.seats, stored);
        desk.press("RADIAL");
        assert_eq!(desk.focus_id, None);
        assert_eq!(desk.strip.page, 13);
        assert_ne!(desk.seats, stored, "everything mode lays out the meta picture");

        let ctx = egui::Context::default();
        let mut clicked = GraphDesk::default();
        clicked.model.add_intent("house");
        clicked.model.add_intent("bird");
        clicked.model.add_intent("barn");
        clicked.model.add_edge("house", "supports", "bird");
        clicked.press("FORCE");
        let stored = clicked.seats.clone();
        clicked.strip.page = 1;
        clicked.focus("house");
        let shapes = show_quiet(&ctx, &mut clicked, Vec::new());
        assert_eq!(clicked.strip.page, 12);
        assert_eq!(clicked.focus_layout.as_deref(), Some("force"));
        assert_eq!(close_offset(&clicked, "bird"), placed_offset(&clicked, layout::LayoutKind::Force, "bird"));
        let button = text_spots(&shapes, "LAYERED")
            .into_iter()
            .next()
            .expect("the closer picture shows LAYERED");
        let before = clicked.picture.close_xy("bird");
        click_at(&ctx, &mut clicked, button + egui::vec2(8.0, 8.0));
        assert_eq!(clicked.focus_layout.as_deref(), Some("layered"));
        assert_eq!(clicked.seats, stored, "the button wrote the stored seats");
        assert_ne!(clicked.picture.close_xy("bird"), before, "the button left the opening layout");
        assert!(clicked.picture.close_xy("barn").is_none());
    }

    /// A closer picture opens on the layout the wide picture already holds.
    /// Focusing house from the default force layout does not write the seats, keeps the zoom, shows page 12, and gives the neighbors distinct close places.
    /// RADIAL keeps the seats, and a second focus on house keeps the bird place.
    /// A layered wide picture opens on layered.
    /// EVERYTHING keeps the seats, and FORCE then replaces them.
    /// It does not open a file.
    /// It has no parameters.
    /// It returns nothing.
    #[test]
    fn a_closer_picture_opens_on_the_held_layout() {
        let mut desk = GraphDesk::default();
        desk.model.add_intent("house");
        desk.model.add_word("house", "home");
        desk.model.add_word("house", "hearth");
        desk.model.add_intent("bird");
        desk.model.add_intent("lane");
        desk.model.add_intent("barn");
        desk.model.add_edge("house", "supports", "bird");
        desk.model.add_edge("house", "supports", "lane");
        let stored = desk.seats.clone();
        let zoom = desk.picture.zoom;
        desk.focus("house");
        assert_eq!(desk.seats, stored, "the opening layout wrote the stored seats");
        assert_eq!(desk.picture.zoom, zoom);
        assert_eq!(desk.focus_layout.as_deref(), Some("force"));
        assert!(!desk.strip.layout_quiet);
        assert_eq!(desk.strip.page, 12);
        assert!(desk.picture.close_xy("barn").is_none());
        assert_eq!(close_offset(&desk, "bird"), placed_offset(&desk, layout::LayoutKind::Force, "bird"));
        assert_eq!(close_offset(&desk, "lane"), placed_offset(&desk, layout::LayoutKind::Force, "lane"));
        assert_eq!(close_offset(&desk, "home"), placed_offset(&desk, layout::LayoutKind::Force, "home"));
        let (hx, hy) = desk.picture.close_xy("house").expect("house");
        let (bx, by) = desk.picture.close_xy("bird").expect("bird");
        let (lx, ly) = desk.picture.close_xy("lane").expect("lane");
        let (mx, my) = desk.picture.close_xy("home").expect("home");
        assert!(bx != hx || by != hy, "a door sat on the focus");
        assert!(lx != bx || ly != by, "two doors shared one seat");
        assert!(mx != hx || my != hy, "a meat word sat on the focus");
        desk.press("RADIAL");
        assert_eq!(desk.seats, stored);
        assert_eq!(desk.focus_layout.as_deref(), Some("radial"));
        assert_eq!(desk.strip.page, 13);
        assert_eq!(close_offset(&desk, "bird"), placed_offset(&desk, layout::LayoutKind::Radial, "bird"));
        let kept = desk.picture.close_xy("bird");
        desk.focus("house");
        assert_eq!(desk.picture.close_xy("bird"), kept, "the same intent laid the neighborhood out again");

        let mut wide = GraphDesk::default();
        wide.model.add_intent("house");
        wide.model.add_intent("bird");
        wide.model.add_edge("house", "supports", "bird");
        wide.press("LAYERED");
        let stored = wide.seats.clone();
        wide.focus("house");
        assert_eq!(wide.seats, stored);
        assert_eq!(wide.focus_layout.as_deref(), Some("layered"));
        assert_eq!(wide.strip.page, 11);
        assert_eq!(wide.layout_kind.word(), "LAYERED");
        assert_eq!(close_offset(&wide, "bird"), placed_offset(&wide, layout::LayoutKind::Layered, "bird"));
        wide.press("EVERYTHING");
        assert!(wide.focus_id.is_none());
        assert_eq!(wide.seats, stored);
        wide.press("FORCE");
        assert_ne!(wide.seats, stored, "everything mode lays out the open picture");
    }

    /// The close place of one id minus the close place of house.
    /// It reads both close places and subtracts house from id.
    /// It does not change desk.
    /// desk is the desk to read.
    /// id is the node whose offset is measured.
    /// It returns that x and y.
    fn close_offset(desk: &GraphDesk, id: &str) -> (i32, i32) {
        let (fx, fy) = desk.picture.close_xy("house").expect("house");
        let (x, y) = desk.picture.close_xy(id).expect(id);
        (x - fx, y - fy)
    }

    /// The fresh place of one id minus the fresh place of house.
    /// It places kind on the shown copy with house as the focus, then subtracts house from id.
    /// It does not change desk.
    /// desk is the desk to read.
    /// kind is the layout to place.
    /// id is the node whose offset is measured.
    /// It returns that x and y.
    fn placed_offset(desk: &GraphDesk, kind: layout::LayoutKind, id: &str) -> (i32, i32) {
        let placed = layout::place(kind, &desk.shown_copy(), Some("house"), desk.inspector.type_points);
        let house = placed.iter().find(|seat| seat.id == "house").expect("house");
        let node = placed.iter().find(|seat| seat.id == id).expect(id);
        (node.x - house.x, node.y - house.y)
    }
}
/*****************************************************************************************
 * End of Class: desk.rs 122026
 ****************************************************************************************/

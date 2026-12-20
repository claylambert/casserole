//! The Reichenbach view for one selected cell.
//! The window is that cell's model window. The walk is the slot walk.
//! A missing head still measures the window. The view does not post.

use std::collections::HashSet;

use super::model::GraphModel;

const ROLE_SYSTEM: u8 = 1;
const ROLE_USER: u8 = 2;
const ROLE_ASSISTANT: u8 = 3;
const ROLE_TOOL: u8 = 4;
const ROLE_TOOL_CALL: u8 = 5;

/// One canvas card the view can measure.
/// `card` is the vault id. `user` and `reply` are the two halves.
/// `head` is the packed-prefix lock on that card.
#[derive(Clone, Debug)]
pub struct Seat {
    pub card: String,
    pub user: String,
    pub reply: String,
    pub head: bool,
}

#[derive(Clone)]
struct Half {
    card: String,
    role: u8,
    tokens: i32,
    head: bool,
    stay: bool,
    live: bool,
    seq: i64,
    ordinal: usize,
}

/// The `allowed_ids` function returns the intent ids and the meat words the window keeps.
/// `kept_cards` reads `window` and `seats`. Each intent id from `model` is kept or dropped by `keeps`. A kept intent is appended, then each meat word on that intent is appended. An empty id is not appended. An id already in the list is not appended again.
/// A window of zero or less keeps every intent and every meat word. An empty seat list keeps every intent and every meat word. A refused cut keeps every intent and every meat word. Any other cut keeps an intent that cites a kept card. An intent that cites no card stays. A kept intent adds its meat words.
/// It does not change `model` or `seats`. It returns those ids.
pub fn allowed_ids(model: &GraphModel, window: i32, seats: &[Seat]) -> Vec<String> {
    let kept = kept_cards(window, seats);
    let mut ids = Vec::new();
    for intent in model.intent_ids() {
        if !keeps(model, &intent, kept.as_ref()) {
            continue;
        }
        push_id(&mut ids, &intent);
        if let Some(node) = model.intent(&intent) {
            for meat in &node.words {
                push_id(&mut ids, &meat.word);
            }
        }
    }
    ids
}

/// The `keeps` function reports whether `intent` stays in the cut.
/// `kept` of `None` returns true. An intent that cites no card returns true. Any other intent returns true when one cited card is in `kept`.
/// It does not change `model` or `kept`. It returns that flag.
fn keeps(model: &GraphModel, intent: &str, kept: Option<&HashSet<String>>) -> bool {
    let Some(cards_kept) = kept else {
        return true;
    };
    let cards = model.referenced_cards(intent);
    if cards.is_empty() {
        return true;
    }
    cards.iter().any(|card| cards_kept.contains(card))
}

/// The `kept_cards` function returns the cards the slot walk kept.
/// `None` keeps every card. A `window` of zero or less returns `None`. An empty `seats` returns `None`. Seats with no user text and no reply text return `None`. Otherwise `halves_of` builds the halves, `select_slot` picks ordinals, and each non-empty card at those ordinals is inserted. `Some` is that set.
/// It does not change `seats`. It returns `None` or that set.
fn kept_cards(window: i32, seats: &[Seat]) -> Option<HashSet<String>> {
    if window <= 0 || seats.is_empty() {
        return None;
    }
    let halves = halves_of(seats);
    if halves.is_empty() {
        return None;
    }
    let ordinals = select_slot(window, &halves);
    let mut cards = HashSet::new();
    for ordinal in ordinals {
        if let Some(half) = halves.get(ordinal) {
            if !half.card.is_empty() {
                cards.insert(half.card.clone());
            }
        }
    }
    Some(cards)
}

/// The `halves_of` function splits each seat into a user half and a reply half.
/// An empty `user` is skipped. A non-empty `user` is pushed as the user role, with `head` from the seat and `stay` true when `line_at_turn_head` of that text is present. An empty `reply` is skipped. A non-empty `reply` is pushed as the assistant role, with the seat's `head` and `stay` false. Each half then receives a sequence of its index plus one. The last user half that has no assistant half after it is marked live and its sequence becomes 0.
/// It does not change `seats`. It returns those halves.
fn halves_of(seats: &[Seat]) -> Vec<Half> {
    let mut halves = Vec::new();
    for seat in seats {
        if !seat.user.is_empty() {
            let stay = crate::mood::line_at_turn_head(&seat.user).is_some();
            push_half(&mut halves, &seat.card, &seat.user, ROLE_USER, seat.head, stay);
        }
        if !seat.reply.is_empty() {
            push_half(&mut halves, &seat.card, &seat.reply, ROLE_ASSISTANT, seat.head, false);
        }
    }
    let mut live_at = None;
    for index in 0..halves.len() {
        halves[index].seq = (index as i64) + 1;
        if halves[index].role != ROLE_USER {
            continue;
        }
        let assistant_after = halves[index + 1..].iter().any(|later| later.role == ROLE_ASSISTANT);
        if !assistant_after {
            live_at = Some(index);
        }
    }
    if let Some(index) = live_at {
        halves[index].live = true;
        halves[index].seq = 0;
    }
    halves
}

/// The `push_half` function appends one half.
/// The ordinal is the current length of `halves`. The half stores `card`, `role`, `count_tokens` of `text`, `head`, and `stay`. It is not live and its sequence is 0.
/// It does not change `text`. It returns nothing.
fn push_half(halves: &mut Vec<Half>, card: &str, text: &str, role: u8, head: bool, stay: bool) {
    let ordinal = halves.len();
    halves.push(Half {
        card: card.to_string(),
        role,
        tokens: count_tokens(text),
        head,
        stay,
        live: false,
        seq: 0,
        ordinal,
    });
}

/// The `count_tokens` function estimates the tokens in `text`.
/// Empty `text` returns 1. Any other text returns its UTF-16 length plus 3, divided by 4. A count that does not fit in `i32` returns `i32::MAX`.
/// It does not change `text`. It returns that count.
fn count_tokens(text: &str) -> i32 {
    if text.is_empty() {
        return 1;
    }
    let count = (text.encode_utf16().count() + 3) / 4;
    i32::try_from(count).unwrap_or(i32::MAX)
}

/// The `select_slot` function is the slot walk. A missing head still selects. The result is the original ordinals.
/// A `window` of zero or less, or an empty `halves`, returns an empty list. The live half is set aside. The other halves are sorted by sequence and then by ordinal. Leading system halves are pinned. When none lead, the last system half is pinned. Each `stay` half not already pinned is pinned, and the pins are sorted by sequence and ordinal. Each `head` half not already pinned is collected. When the pin tokens plus the head tokens exceed `window`, no tail is taken. Otherwise the walk starts at the end and skips pinned or headed halves. An assistant half joins the previous half when that previous half is free, the sequences are adjacent, and the previous role is user, tool, or tool call. An atom that would charge past `window` stops the walk. A fitting atom is taken from its last half back to its first, and the charge grows by that atom. The returned ordinals are the pins, then the heads, then the tail. The live half's ordinal is appended when a live half was set aside.
/// It does not change `halves`. It returns those ordinals.
fn select_slot(window: i32, halves: &[Half]) -> Vec<usize> {
    if window <= 0 || halves.is_empty() {
        return Vec::new();
    }
    let live = halves.iter().find(|half| half.live).cloned();
    let mut stored: Vec<Half> = halves.iter().filter(|half| !half.live).cloned().collect();
    stored.sort_by(|left, right| left.seq.cmp(&right.seq).then(left.ordinal.cmp(&right.ordinal)));
    let mut pin: Vec<usize> = Vec::new();
    let mut lead = 0usize;
    while lead < stored.len() && stored[lead].role == ROLE_SYSTEM {
        pin.push(lead);
        lead += 1;
    }
    if pin.is_empty() {
        if let Some(index) = stored.iter().rposition(|half| half.role == ROLE_SYSTEM) {
            pin.push(index);
        }
    }
    for index in 0..stored.len() {
        if stored[index].stay && !pin.contains(&index) {
            pin.push(index);
        }
    }
    pin.sort_by(|left, right| {
        stored[*left]
            .seq
            .cmp(&stored[*right].seq)
            .then(stored[*left].ordinal.cmp(&stored[*right].ordinal))
    });
    let mut head = Vec::new();
    for index in 0..stored.len() {
        if stored[index].head && !pin.contains(&index) {
            head.push(index);
        }
    }
    let pin_tokens: i32 = pin.iter().map(|index| stored[*index].tokens).sum();
    let head_tokens: i32 = head.iter().map(|index| stored[*index].tokens).sum();
    let head_over = pin_tokens.saturating_add(head_tokens) > window;
    let mut charged = pin_tokens
        .saturating_add(head_tokens)
        .saturating_add(live.as_ref().map(|half| half.tokens).unwrap_or(0));
    let mut tail: Vec<usize> = Vec::new();
    if !head_over {
        let mut taken = vec![false; stored.len()];
        for index in pin.iter().chain(head.iter()) {
            taken[*index] = true;
        }
        let mut n = stored.len() as isize - 1;
        while n >= 0 {
            let at = n as usize;
            if taken[at] {
                n -= 1;
                continue;
            }
            let mut atom_start = at;
            let mut atom_count = 1usize;
            if stored[at].role == ROLE_ASSISTANT && at > 0 && !taken[at - 1] {
                let previous = &stored[at - 1];
                if previous.seq + 1 == stored[at].seq
                    && (previous.role == ROLE_USER
                        || previous.role == ROLE_TOOL
                        || previous.role == ROLE_TOOL_CALL)
                {
                    atom_start = at - 1;
                    atom_count = 2;
                }
            }
            let mut atom_tokens = 0i32;
            for offset in 0..atom_count {
                atom_tokens = atom_tokens.saturating_add(stored[atom_start + offset].tokens);
            }
            if charged.saturating_add(atom_tokens) > window {
                break;
            }
            for offset in (0..atom_count).rev() {
                tail.push(atom_start + offset);
                taken[atom_start + offset] = true;
            }
            charged = charged.saturating_add(atom_tokens);
            n = atom_start as isize - 1;
        }
    }
    let mut ordinals = Vec::new();
    for index in pin.into_iter().chain(head).chain(tail) {
        ordinals.push(stored[index].ordinal);
    }
    if let Some(half) = live {
        ordinals.push(half.ordinal);
    }
    ordinals
}

/// The `push_id` function appends `id` when it is new.
/// An empty `id` is left out. An `id` already in `ids` is left out. Any other `id` is cloned onto `ids`.
/// It does not change `id`. It returns nothing.
fn push_id(ids: &mut Vec<String>, id: &str) {
    if id.is_empty() || ids.iter().any(|held| held == id) {
        return;
    }
    ids.push(id.to_string());
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The `marks` function returns `count` copies of `x`.
    /// It builds that string and does not store it. It returns the string.
    fn marks(count: usize) -> String {
        "x".repeat(count)
    }

    /// The `conversation` function builds the three-intent model the sink tests read.
    /// It adds `older` with the word `dust` and evidence on `card-old`, `newer` with the word `spark` and evidence on `card-new`, and `bare` with no word. The model name is `sink-view`.
    /// It does not open a vault. It returns that model.
    fn conversation() -> GraphModel {
        let mut model = GraphModel::new("sink-view");
        model.add_intent("older");
        model.add_word("older", "dust");
        model.evidence("older", "card-old", "dust");
        model.add_intent("newer");
        model.add_word("newer", "spark");
        model.evidence("newer", "card-new", "spark");
        model.add_intent("bare");
        model
    }

    /// The `seats` function returns the two cards the sink tests measure.
    /// `card-old` has 40 marks of user text and 40 marks of reply text. `lock_older` is that card's head. `card-new` has user text `hi` and reply text `yo`, and it is not a head.
    /// It does not change a model. It returns those seats.
    fn seats(lock_older: bool) -> Vec<Seat> {
        vec![
            Seat {
                card: "card-old".into(),
                user: marks(40),
                reply: marks(40),
                head: lock_older,
            },
            Seat {
                card: "card-new".into(),
                user: "hi".into(),
                reply: "yo".into(),
                head: false,
            },
        ]
    }

    /// The `a_wide_cell_window_keeps_a_small_conversation` test keeps every id under a wide window.
    /// `allowed_ids` uses the conversation, window 256000, and seats whose older card is not a head. The result contains `older`, `dust`, `newer`, `spark`, and `bare`.
    /// It does not change the conversation. It returns nothing.
    #[test]
    fn a_wide_cell_window_keeps_a_small_conversation() {
        let ids = allowed_ids(&conversation(), 256_000, &seats(false));
        assert!(ids.iter().any(|id| id == "older"));
        assert!(ids.iter().any(|id| id == "dust"));
        assert!(ids.iter().any(|id| id == "newer"));
        assert!(ids.iter().any(|id| id == "spark"));
        assert!(ids.iter().any(|id| id == "bare"));
    }

    /// The `a_narrow_window_keeps_the_newer_atom` test drops the older card under a window of 8.
    /// `allowed_ids` uses seats whose older card is not a head. The result omits `older` and `dust`. It keeps `newer`, `spark`, and `bare`.
    /// It does not lock a head. It returns nothing.
    #[test]
    fn a_narrow_window_keeps_the_newer_atom() {
        let ids = allowed_ids(&conversation(), 8, &seats(false));
        assert!(!ids.iter().any(|id| id == "older"));
        assert!(!ids.iter().any(|id| id == "dust"));
        assert!(ids.iter().any(|id| id == "newer"));
        assert!(ids.iter().any(|id| id == "spark"));
        assert!(ids.iter().any(|id| id == "bare"));
    }

    /// The `a_closed_window_keeps_every_intent` test keeps every intent when the window is 0.
    /// `allowed_ids` uses the conversation and seats whose older card is not a head. The result contains `older`, `newer`, and `bare`.
    /// It does not drop a meat word by itself. It returns nothing.
    #[test]
    fn a_closed_window_keeps_every_intent() {
        let ids = allowed_ids(&conversation(), 0, &seats(false));
        assert!(ids.iter().any(|id| id == "older"));
        assert!(ids.iter().any(|id| id == "newer"));
        assert!(ids.iter().any(|id| id == "bare"));
    }

    /// The `a_locked_prefix_that_exceeds_the_window_keeps_that_card` test keeps a locked card that is larger than the window.
    /// `allowed_ids` uses window 4 and seats whose older card is the head. The result contains `older`, `dust`, and `bare`. It omits `newer` and `spark`.
    /// It does not clear the head. It returns nothing.
    #[test]
    fn a_locked_prefix_that_exceeds_the_window_keeps_that_card() {
        let ids = allowed_ids(&conversation(), 4, &seats(true));
        assert!(ids.iter().any(|id| id == "older"));
        assert!(ids.iter().any(|id| id == "dust"));
        assert!(!ids.iter().any(|id| id == "newer"));
        assert!(!ids.iter().any(|id| id == "spark"));
        assert!(ids.iter().any(|id| id == "bare"));
    }
}
/*****************************************************************************************
 * End of Class: sink.rs 122026
 ****************************************************************************************/

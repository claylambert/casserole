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

/// The intent ids and the meat words the window keeps.
/// A window of zero or less keeps every intent and every meat word.
/// An empty seat list keeps every intent and every meat word.
/// A refused cut keeps every intent and every meat word.
/// Any other cut keeps an intent that cites a kept card.
/// An intent that cites no card stays.
/// A kept intent adds its meat words.
// @aa-sdd L40 aetheris-plan-f-428.001.md FINESSE:f-428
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

/// `None` keeps every card. `Some` is the cards the slot walk kept.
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

fn count_tokens(text: &str) -> i32 {
    if text.is_empty() {
        return 1;
    }
    let count = (text.encode_utf16().count() + 3) / 4;
    i32::try_from(count).unwrap_or(i32::MAX)
}

/// The slot walk. A missing head still selects. The result is the original ordinals.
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

fn push_id(ids: &mut Vec<String>, id: &str) {
    if id.is_empty() || ids.iter().any(|held| held == id) {
        return;
    }
    ids.push(id.to_string());
}

#[cfg(test)]
mod tests {
    use super::*;

    fn marks(count: usize) -> String {
        "x".repeat(count)
    }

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

    #[test]
    fn a_wide_cell_window_keeps_a_small_conversation() {
        let ids = allowed_ids(&conversation(), 256_000, &seats(false));
        assert!(ids.iter().any(|id| id == "older"));
        assert!(ids.iter().any(|id| id == "dust"));
        assert!(ids.iter().any(|id| id == "newer"));
        assert!(ids.iter().any(|id| id == "spark"));
        assert!(ids.iter().any(|id| id == "bare"));
    }

    #[test]
    fn a_narrow_window_keeps_the_newer_atom() {
        let ids = allowed_ids(&conversation(), 8, &seats(false));
        assert!(!ids.iter().any(|id| id == "older"));
        assert!(!ids.iter().any(|id| id == "dust"));
        assert!(ids.iter().any(|id| id == "newer"));
        assert!(ids.iter().any(|id| id == "spark"));
        assert!(ids.iter().any(|id| id == "bare"));
    }

    #[test]
    fn a_closed_window_keeps_every_intent() {
        let ids = allowed_ids(&conversation(), 0, &seats(false));
        assert!(ids.iter().any(|id| id == "older"));
        assert!(ids.iter().any(|id| id == "newer"));
        assert!(ids.iter().any(|id| id == "bare"));
    }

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

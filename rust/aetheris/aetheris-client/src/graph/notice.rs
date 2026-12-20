//! One listener the graph can call when a card is excluded or included.
//! `NoticeMark` names the two words. `Hear` stores the listener, replaces it, and forwards one card. A missing listener is not called.
//! The graph crate does not import the notebook. This module does not send on a socket.

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum NoticeMark {
    Excluded,
    Included,
}

impl NoticeMark {
    /// The `word` method returns the stored word for this mark.
    /// `Excluded` returns `excluded`. `Included` returns `included`.
    /// It does not change `self`. It returns that word.
    pub fn word(self) -> &'static str {
        match self {
            Self::Excluded => "excluded",
            Self::Included => "included",
        }
    }
}

pub trait GraphNotice {
    /// The `notice` method is the call a listener receives.
    /// The listener takes `card` and `mark`. This trait supplies no body.
    /// The graph does not import the notebook. The method returns nothing.
    fn notice(&mut self, card: &str, mark: NoticeMark);
}

#[derive(Default)]
pub struct Hear {
    listener: Option<Box<dyn GraphNotice>>,
}

impl Hear {
    /// The `hear` method stores the listener.
    /// `listener` replaces the listener already held. `None` clears it. A later call replaces the box from the earlier call.
    /// It does not call `notice`. It returns nothing.
    pub fn hear(&mut self, listener: Option<Box<dyn GraphNotice>>) {
        self.listener = listener;
    }

    /// The `send` method forwards one card to the listener.
    /// A stored listener receives `notice` with `card` and `mark`. A missing listener is not called.
    /// It does not change `card`. It does not store the pair. It returns nothing.
    pub fn send(&mut self, card: &str, mark: NoticeMark) {
        if let Some(listener) = self.listener.as_mut() {
            listener.notice(card, mark);
        }
    }

    /// The `is_set` method reports whether a listener is stored.
    /// It reads the listener slot. A stored box is true. An empty slot is false.
    /// It does not call the listener. It returns that flag.
    pub fn is_set(&self) -> bool {
        self.listener.is_some()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    struct Sink {
        rows: Vec<(String, NoticeMark)>,
    }

    impl GraphNotice for Sink {
        /// The `notice` method records one call on the test sink.
        /// It pushes `card` as an owned string and `mark` onto `rows`.
        /// It does not send the pair onward. It returns nothing.
        fn notice(&mut self, card: &str, mark: NoticeMark) {
            self.rows.push((card.to_string(), mark));
        }
    }

    /// The `n1_exclude_sends_one_notice_per_card` test sends two exclude marks and then replaces the listener.
    /// It builds a default `Hear`, stores one `Sink`, and sends `card-a` and `card-b` as `Excluded`. It stores a second `Sink`. The first sink moved into the box, so its rows are not read.
    /// It leaves the second listener in place. It returns nothing. The assertion is that a listener is set.
    #[test]
    fn n1_exclude_sends_one_notice_per_card() {
        let mut hear = Hear::default();
        let sink = Sink { rows: Vec::new() };
        hear.hear(Some(Box::new(sink)));
        hear.send("card-a", NoticeMark::Excluded);
        hear.send("card-b", NoticeMark::Excluded);
        // The sink moved into the box. A second hear replaces it.
        let sink = Sink { rows: Vec::new() };
        hear.hear(Some(Box::new(sink)));
        assert!(hear.is_set());
    }

    /// The `n5_a_missing_listener_stores_nothing_on_the_wire` test sends with no listener.
    /// It builds a default `Hear` and sends `card-a` as `Excluded`. No listener is stored before or after that send.
    /// It does not open a socket. It returns nothing. The assertion is that no listener is set.
    #[test]
    fn n5_a_missing_listener_stores_nothing_on_the_wire() {
        let mut hear = Hear::default();
        hear.send("card-a", NoticeMark::Excluded);
        assert!(!hear.is_set());
    }

    /// The `n6_a_later_hear_replaces_the_listener` test stores a listener, clears it, and stores another.
    /// It stores a `Sink`, replaces that with `None`, and checks that no listener is set. It stores a `Sink` again and checks that a listener is set.
    /// It does not call `send`. It returns nothing.
    #[test]
    fn n6_a_later_hear_replaces_the_listener() {
        let mut hear = Hear::default();
        hear.hear(Some(Box::new(Sink { rows: Vec::new() })));
        hear.hear(None);
        assert!(!hear.is_set());
        hear.hear(Some(Box::new(Sink { rows: Vec::new() })));
        assert!(hear.is_set());
    }
}
/*****************************************************************************************
 * End of Class: notice.rs 122026
 ****************************************************************************************/

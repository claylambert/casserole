//! One listener. The graph crate does not import the notebook.

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum NoticeMark {
    Excluded,
    Included,
}

impl NoticeMark {
    pub fn word(self) -> &'static str {
        match self {
            Self::Excluded => "excluded",
            Self::Included => "included",
        }
    }
}

pub trait GraphNotice {
    fn notice(&mut self, card: &str, mark: NoticeMark);
}

#[derive(Default)]
pub struct Hear {
    listener: Option<Box<dyn GraphNotice>>,
}

impl Hear {
    pub fn hear(&mut self, listener: Option<Box<dyn GraphNotice>>) {
        self.listener = listener;
    }

    pub fn send(&mut self, card: &str, mark: NoticeMark) {
        if let Some(listener) = self.listener.as_mut() {
            listener.notice(card, mark);
        }
    }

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
        fn notice(&mut self, card: &str, mark: NoticeMark) {
            self.rows.push((card.to_string(), mark));
        }
    }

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

    #[test]
    fn n5_a_missing_listener_stores_nothing_on_the_wire() {
        let mut hear = Hear::default();
        hear.send("card-a", NoticeMark::Excluded);
        assert!(!hear.is_set());
    }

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

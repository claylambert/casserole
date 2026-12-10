//! The paint thread. Vault work and measure work leave this thread.

use std::cell::Cell;

thread_local! {
    static UI_DEPTH: Cell<u32> = const { Cell::new(0) };
}

/// The egui callbacks hold this. A test thread leaves it at zero.
pub(crate) fn on_ui() -> bool {
    UI_DEPTH.with(|slot| slot.get() > 0)
}

/// A test seats the lane for one check. `false` clears it.
pub(crate) fn set_ui(on: bool) {
    UI_DEPTH.with(|slot| slot.set(if on { 1 } else { 0 }));
}

/// One egui callback. Nested calls stay on the lane until the outer call returns.
pub(crate) struct UiGuard;

impl Drop for UiGuard {
    fn drop(&mut self) {
        UI_DEPTH.with(|slot| {
            let depth = slot.get();
            slot.set(depth.saturating_sub(1));
        });
    }
}

/// The event-loop thread enters. The guard leaves when the callback returns.
pub(crate) fn enter_ui() -> UiGuard {
    UI_DEPTH.with(|slot| slot.set(slot.get().saturating_add(1)));
    UiGuard
}

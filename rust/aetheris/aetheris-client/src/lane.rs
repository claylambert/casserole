//! The paint-thread mark. A thread-local depth counts nested egui callbacks.
//! `enter_ui` adds one and returns a guard. The guard subtracts one when the callback returns. `on_ui` is true while the depth is above zero. `set_ui` stores one or zero for a check.
//! Vault work and measure work leave this thread. This module does not open a vault and it does not measure a layout.

use std::cell::Cell;

thread_local! {
    static UI_DEPTH: Cell<u32> = const { Cell::new(0) };
}

/// The `on_ui` function reports whether this thread is inside an egui callback.
/// It reads `UI_DEPTH`. A depth above zero is inside a callback. A depth of zero is not.
/// It does not change the depth. It takes no parameter. It returns that flag.
pub(crate) fn on_ui() -> bool {
    UI_DEPTH.with(|slot| slot.get() > 0)
}

/// The `set_ui` function seats the paint-thread mark for one check.
/// `on` true stores 1 in `UI_DEPTH`. `on` false stores 0. The new value replaces the depth. It is not added to it.
/// It does not change another thread. It returns nothing.
pub(crate) fn set_ui(on: bool) {
    UI_DEPTH.with(|slot| slot.set(if on { 1 } else { 0 }));
}

/// One egui callback. Nested calls stay on the lane until the outer call returns.
pub(crate) struct UiGuard;

impl Drop for UiGuard {
    /// The `drop` method leaves one egui callback.
    /// It reads `UI_DEPTH` and stores that depth minus one. A depth of zero stays zero.
    /// It does not read `self`. It does not change another thread. It returns nothing.
    fn drop(&mut self) {
        UI_DEPTH.with(|slot| {
            let depth = slot.get();
            slot.set(depth.saturating_sub(1));
        });
    }
}

/// The `enter_ui` function marks the event-loop thread as inside one egui callback.
/// It reads `UI_DEPTH` and stores that depth plus one. A depth already at the top of `u32` stays there.
/// It does not start vault work. It returns a new `UiGuard`. The guard leaves when the callback returns.
pub(crate) fn enter_ui() -> UiGuard {
    UI_DEPTH.with(|slot| slot.set(slot.get().saturating_add(1)));
    UiGuard
}
/*****************************************************************************************
 * End of Class: lane.rs 122026
 ****************************************************************************************/

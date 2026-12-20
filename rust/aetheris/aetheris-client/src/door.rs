// Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
// All rights reserved.
//
// Author: Clay Lambert
//
// Licensed under the MIT License.
// If you use or modify this source, you must include this copyright notice
// and the MIT License permission notice in all copies or substantial portions
// of the software, including modifications.

//! The [`Door`] type reads and writes the SSH client settings file.
//!
//! The file is `ssh-client.yaml` under `.casserole` in the home directory. Unknown keys stay in the stored map. A password is written only when the remember flag is on. A failed parse does not overwrite the file. `chrome::run` loads the home path through [`Door::load_home`]. Tests pass temporary paths to [`Door::open`].
//!
//! A missing YAML file can be filled once from `.ssh-client.properties` in the home directory. That older file is left in place. The imported map is written to the YAML path. A missing YAML file with no legacy file is written once. That map holds every key this type reads. An existing YAML file is not rewritten to fill a gap.
//!
//! @author clayl (2026-10-23)

use std::fs;
use std::path::{Path, PathBuf};

use serde_yaml::{Mapping, Value};

const HOST_KEY: &str = "ui.connection.host";
const PORT_KEY: &str = "ui.connection.port";
const USER_KEY: &str = "ui.connection.username";
const PASS_KEY: &str = "ui.connection.password";
const REMEMBER_KEY: &str = "ui.connection.rememberPassword";
const ACCOUNTS_KEY: &str = "accounts";
const DIVIDER_KEY: &str = "ui.aetheris.inspector.divider";
const GRAPH_DIVIDER_KEY: &str = "ui.graph.divider";
const GRAPH_MODEL_KEY: &str = "ui.graph.model";
const WRAP_KEY: &str = "ui.aetheris.inspector.wrap.columns";
const LINE_CHARS_KEY: &str = "ui.aetheris.inspector.line.chars";
const VIEW_ROWS_KEY: &str = "ui.aetheris.view.rows";
const PRODUCT_TAB_KEY: &str = "ui.product.tab";
const PRODUCT_TAB_SSH: &str = "ssh";
const PRODUCT_TAB_AETHERIS: &str = "aetheris";
const PRODUCT_TAB_GRAPH: &str = "graph";
const GRAPH_VIEW_X_KEY: &str = "ui.graph.view.x";
const GRAPH_VIEW_Y_KEY: &str = "ui.graph.view.y";
const GRAPH_LAYOUT_KEY: &str = "ui.graph.layout";
const PIN_BAR_KEY: &str = "ui.aetheris.pin.bar.open";
const CHOOSER_X_KEY: &str = "ui.chooser.x";
const CHOOSER_Y_KEY: &str = "ui.chooser.y";
const CHOOSER_W_KEY: &str = "ui.chooser.width";
const CHOOSER_H_KEY: &str = "ui.chooser.height";
const CHOOSER_DIR_KEY: &str = "ui.chooser.directory";
const FONT_KEY: &str = "ui.terminal.font.size";
const MODE_KEY: &str = "ui.connection.mode";
const FRAME_X_KEY: &str = "ui.frame.x";
const FRAME_Y_KEY: &str = "ui.frame.y";
const FRAME_W_KEY: &str = "ui.frame.width";
const FRAME_H_KEY: &str = "ui.frame.height";
const FRAME_MAX_KEY: &str = "ui.frame.maximized";
const EXIT_X_KEY: &str = "ui.exit.x";
const EXIT_Y_KEY: &str = "ui.exit.y";
/// `FONT_DEFAULT` is the font size used when the font key is missing or unreadable.
/// The value is 14. A stored size that parses stays as written, then `font_size` clamps it.
const FONT_DEFAULT: i32 = 14;
const FONT_MIN: i32 = 8;
const FONT_MAX: i32 = 36;
const FRAME_DEFAULT_W: i32 = 1024;
const FRAME_DEFAULT_H: i32 = 968;
const HEADER: &str = "# Casserole standalone SSH client\n";
/// `WRAP_COLUMNS` is the wrap width used when that key is missing.
/// The value is 80. Swing `getAetherisWrapColumns` uses the same number.
const WRAP_COLUMNS: u32 = 80;
/// `LINE_CHARS` is the inspector line length used when that key is missing.
/// The value is 80. Swing `getAetherisInspectorLineChars` uses the same number.
const LINE_CHARS: u32 = 80;
/// `VIEW_ROWS` is the open-card row count used when that key is missing.
/// The value is 4. Swing `getAetherisViewRows` uses the same number.
const VIEW_ROWS: u32 = 4;

/// The [`DoorError`] enum is why a [`Door`] read or write stopped.
/// The value carries no file body.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum DoorError {
    /// The `Read` variant means the YAML text could not be parsed.
    /// The file is left as it was.
    Read,
    /// The `Write` variant means the YAML text could not be written.
    /// A [`Door`] with no path also returns this variant from `save`.
    Write,
}

/// The `Account` struct is one stored user name and password.
/// A row with an empty user name is skipped on read. The password may be empty.
// @aa-sdd PK-988 docs/specs/rust/aetheris/aetheris-client/src/door.spec.md
// @aa-sdd PK-1388 docs/specs/rust/aetheris/aetheris-client/src/door.spec.md
struct Account {
    username: String,
    password: String,
}

/// @aa-sdd PK-1150 docs/specs/common/formal-plan.spec.md
/// The [`Door`] type is the SSH client settings store.
/// It holds the host text, the port, the user name, the password, the remember flag, and the account rows. It also holds the YAML map so keys this type does not edit stay in the file.
///
/// `Debug` prints the host, the port, the user name, the remember flag, and the account count. A non-empty password is printed as `<redacted>`.
pub struct Door {
    path: Option<PathBuf>,
    map: Mapping,
    host: String,
    port: u16,
    username: String,
    password: String,
    remember: bool,
    accounts: Vec<Account>,
    writable: bool,
    write_warning: Option<&'static str>,
}

impl std::fmt::Debug for Door {
    /// The `fmt` method prints a [`Door`] without the password text.
    /// A non-empty password is shown as `<redacted>`. The account list is shown as a count.
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        let mut dbg = f.debug_struct("Door");
        dbg.field("host", &self.host)
            .field("port", &self.port)
            .field("username", &self.username);
        if !self.password.is_empty() {
            dbg.field("password", &"<redacted>");
        }
        dbg.field("remember", &self.remember)
            .field("accounts", &self.accounts.len())
            .finish()
    }
}

impl Door {
    /// The `memory_only` method returns a [`Door`] that is held in memory.
    /// The host text starts as `localhost`. The port starts as 2222. `save` does not create a file.
    pub fn memory_only() -> Self {
        Self::fresh(None, true)
    }

    /// The `has_file` method reports whether this [`Door`] has a path.
    /// A value from `memory_only` has no path. That value does not read a file and does not write a file.
    pub fn has_file(&self) -> bool {
        self.path.is_some()
    }

    /// The `yaml_path` method returns the settings file path.
    /// It copies `self.path`. A door held only in memory returns none. The connect worker opens this path on its own thread.
    /// The map and the file stay. `Some` is that path. `None` means no path is stored.
    pub(crate) fn yaml_path(&self) -> Option<PathBuf> {
        self.path.clone()
    }

    /// The `load_home` method loads `ssh-client.yaml` from the home directory.
    /// The home directory is `USERPROFILE` or, if that is absent, `HOME`. A missing home directory returns [`DoorError::Read`]. Tests do not call this method. `chrome::run` does.
    pub fn load_home() -> Result<Self, DoorError> {
        let Some((yaml, legacy)) = home_paths() else {
            return Err(DoorError::Read);
        };
        Self::open(&yaml, &legacy)
    }

    /// The `open` method loads `yaml`, or imports `legacy` once when the YAML file is missing.
    /// An existing YAML file is parsed as a mapping. A parse failure returns [`DoorError::Read`] and does not write. A missing YAML file with an existing legacy file reads that file as properties, then tries to write the YAML path.
    ///
    /// A failed first write still returns the loaded value. The warning text on that failure is `door file could not be written`. Both files missing returns a fresh value aimed at the YAML path and writes that file.
    pub fn open(yaml: &Path, legacy: &Path) -> Result<Self, DoorError> {
        if yaml.exists() {
            let text = fs::read(yaml).map_err(|_| DoorError::Read)?;
            let text = String::from_utf8(text).map_err(|_| DoorError::Read)?;
            let map = parse_yaml(&text)?;
            return Ok(Self::from_map(Some(yaml.to_path_buf()), map, true, None));
        }
        if legacy.exists() {
            let text = fs::read(legacy).map_err(|_| DoorError::Read)?;
            let text = String::from_utf8(text).map_err(|_| DoorError::Read)?;
            let map = parse_properties(&text);
            let mut door = Self::from_map(Some(yaml.to_path_buf()), map, true, None);
            door.seed_supported();
            if door.save().is_err() {
                door.write_warning = Some("door file could not be written");
            }
            return Ok(door);
        }
        Ok(Self::fresh(Some(yaml.to_path_buf()), true))
    }

    /// The `host` method returns the SSH host text this [`Door`] holds.
    /// The text is the value loaded from the file or the value last passed to `set_host`.
    pub fn host(&self) -> &str {
        &self.host
    }

    /// The `port` method returns the SSH port this [`Door`] holds.
    /// The value is the port loaded from the file or the value last passed to `set_port`.
    pub fn port(&self) -> u16 {
        self.port
    }

    /// The `username` method returns the user name this [`Door`] holds.
    /// The text is the value loaded from the file or the value last passed to `set_username`.
    pub fn username(&self) -> &str {
        &self.username
    }

    /// The `password` method returns the password this [`Door`] holds.
    /// The text is empty when the remember flag was off at load. `set_password` replaces it.
    pub fn password(&self) -> &str {
        &self.password
    }

    /// The `remember` method returns the remember flag this [`Door`] holds.
    /// The flag is true only when the stored word was `true`, ignoring ASCII case.
    pub fn remember(&self) -> bool {
        self.remember
    }

    /// The `connection_mode` method reads `ui.connection.mode`.
    /// The word `pty`, ignoring ASCII case and surrounding spaces, returns `pty`. A missing key returns `vt100`. Any other token returns `vt100`.
    pub fn connection_mode(&self) -> &'static str {
        match text_of(self.map.get(MODE_KEY)) {
            Some(text) if text.trim().eq_ignore_ascii_case("pty") => "pty",
            _ => "vt100",
        }
    }

    /// The `inspector_divider` method returns the saved canvas share.
    /// The key is `ui.aetheris.inspector.divider`. The number is a per-mille from 0 through 1000. An absent key returns `None`. A negative number returns `None`. A number above 1000 returns 1000.
    pub fn inspector_divider(&self) -> Option<u16> {
        let text = text_of(self.map.get(DIVIDER_KEY))?;
        let value: i32 = text.parse().ok()?;
        if value < 0 {
            return None;
        }
        if value > 1000 {
            return Some(1000);
        }
        Some(value as u16)
    }

    /// The `wrap_columns` method returns the inspector wrap width.
    /// A missing key returns 80. Unreadable text returns 80. A value under 1 returns 1.
    pub fn wrap_columns(&self) -> u32 {
        let Some(text) = text_of(self.map.get(WRAP_KEY)) else {
            return WRAP_COLUMNS;
        };
        parse_wrap_columns(&text)
    }

    /// The `save_wrap_columns` method writes the wrap column count.
    /// A count under 1 is stored as 1. The same stored text does not rewrite the file. Other keys stay.
    ///
    /// No path returns [`DoorError::Write`]. A value that is not writable returns [`DoorError::Write`]. The key is `ui.aetheris.inspector.wrap.columns`.
    pub fn save_wrap_columns(&mut self, columns: u32) -> Result<(), DoorError> {
        let value = columns.max(1);
        let text = value.to_string();
        if text_of(self.map.get(WRAP_KEY)).as_deref() == Some(text.as_str()) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, WRAP_KEY, &text);
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `line_chars` method returns the inspector line length.
    /// A missing key returns 80. Unreadable text returns 80. A value under 1 returns 1.
    pub fn line_chars(&self) -> u32 {
        let Some(text) = text_of(self.map.get(LINE_CHARS_KEY)) else {
            return LINE_CHARS;
        };
        parse_line_chars(&text)
    }

    /// The `save_line_chars` method writes the inspector line length.
    /// A count under 1 is stored as 1. The same stored text does not rewrite the file. Other keys stay. No path returns [`DoorError::Write`].
    pub fn save_line_chars(&mut self, count: u32) -> Result<(), DoorError> {
        let value = count.max(1);
        let text = value.to_string();
        if text_of(self.map.get(LINE_CHARS_KEY)).as_deref() == Some(text.as_str()) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, LINE_CHARS_KEY, &text);
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `view_rows` method returns the open-card row count.
    /// A missing key returns 4. Unreadable text returns 4. A value under 1 returns 1.
    pub fn view_rows(&self) -> u32 {
        let Some(text) = text_of(self.map.get(VIEW_ROWS_KEY)) else {
            return VIEW_ROWS;
        };
        parse_view_rows(&text)
    }

    /// The `save_view_rows` method writes the open-card row count.
    /// A count under 1 is stored as 1. The same stored text does not rewrite the file. Other keys stay. No path returns [`DoorError::Write`].
    pub fn save_view_rows(&mut self, rows: u32) -> Result<(), DoorError> {
        let value = rows.max(1);
        let text = value.to_string();
        if text_of(self.map.get(VIEW_ROWS_KEY)).as_deref() == Some(text.as_str()) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, VIEW_ROWS_KEY, &text);
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `product_tab` method returns the stored product word.
    /// It reads `ui.product.tab` through `text_of` and trims that text.
    /// The word `aetheris` is returned only when that exact word is stored after trim.
    /// The word `graph` is returned only when that exact word is stored after trim.
    /// Every other value returns `ssh`. A missing key returns `ssh`.
    /// The map and the file stay. The return is one of those three words.
    pub fn product_tab(&self) -> &'static str {
        match text_of(self.map.get(PRODUCT_TAB_KEY)).as_deref().map(str::trim) {
            Some(PRODUCT_TAB_AETHERIS) => PRODUCT_TAB_AETHERIS,
            Some(PRODUCT_TAB_GRAPH) => PRODUCT_TAB_GRAPH,
            _ => PRODUCT_TAB_SSH,
        }
    }

    /// The `product_tab_is_aetheris` method reports the stored product tab.
    /// It returns true only when [`Self::product_tab`] is `aetheris`.
    pub fn product_tab_is_aetheris(&self) -> bool {
        self.product_tab() == PRODUCT_TAB_AETHERIS
    }

    /// The `save_product_tab` method stores `ssh`, `graph`, or `aetheris`.
    /// `word` is trimmed. Only the exact word `aetheris` after trim is stored as `aetheris`.
    /// Only the exact word `graph` after trim is stored as `graph`.
    /// Every other value is stored as `ssh`. The same stored text does not rewrite the file. Other keys stay. No path returns [`DoorError::Write`].
    /// A door that is not writable returns [`DoorError::Write`] before the map changes.
    /// Otherwise `ui.product.tab` is stored, the map is dumped, the parent directory is created, and `replace_file` writes the bytes.
    /// `Ok` is the write or the skipped rewrite. A failed dump, directory, or replace is [`DoorError::Write`].
    pub fn save_product_tab(&mut self, word: &str) -> Result<(), DoorError> {
        let text = if word.trim() == PRODUCT_TAB_AETHERIS {
            PRODUCT_TAB_AETHERIS
        } else if word.trim() == PRODUCT_TAB_GRAPH {
            PRODUCT_TAB_GRAPH
        } else {
            PRODUCT_TAB_SSH
        };
        if text_of(self.map.get(PRODUCT_TAB_KEY)).as_deref() == Some(text) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, PRODUCT_TAB_KEY, text);
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `graph_view` method returns the saved picture viewport.
    /// The keys are `ui.graph.view.x` and `ui.graph.view.y`.
    /// Each key is read with `text_of` and passed to `graph_view_px`.
    /// A missing key is `0`. A value that is not an integer is `0`. A negative value is `0`. Zoom is not read.
    /// The map and the file stay. The return is that pair.
    pub fn graph_view(&self) -> (i32, i32) {
        (
            graph_view_px(text_of(self.map.get(GRAPH_VIEW_X_KEY)).as_deref()),
            graph_view_px(text_of(self.map.get(GRAPH_VIEW_Y_KEY)).as_deref()),
        )
    }

    /// The `save_graph_view` method writes the picture viewport.
    /// `x` and `y` are clamped with `max(0)` before the compare. A negative coordinate is stored as `0`.
    /// The same pair does not rewrite the file. Other keys stay. Zoom is not written.
    /// That skip also requires both view keys to already be present.
    /// A missing path returns [`DoorError::Write`] before the map changes. A door that is not writable does the same.
    /// Otherwise both keys are stored, the map is dumped, the parent directory is created, and `replace_file` writes the bytes.
    /// `Ok` is the write or the skip. A failed dump, directory, or replace is [`DoorError::Write`].
    pub fn save_graph_view(&mut self, x: i32, y: i32) -> Result<(), DoorError> {
        let sx = x.max(0);
        let sy = y.max(0);
        if self.graph_view() == (sx, sy)
            && self.map.get(GRAPH_VIEW_X_KEY).is_some()
            && self.map.get(GRAPH_VIEW_Y_KEY).is_some()
        {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, GRAPH_VIEW_X_KEY, &sx.to_string());
        put_str(&mut self.map, GRAPH_VIEW_Y_KEY, &sy.to_string());
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `graph_layout` method returns the open graph layout.
    /// The key is `ui.graph.layout`. The stored text is trimmed and made ASCII uppercase.
    /// `LAYERED` and `RADIAL` are returned as those words. A missing or unknown word is `FORCE`.
    /// The map and the file stay. The return is one of those three words.
    pub fn graph_layout(&self) -> &'static str {
        let word = text_of(self.map.get(GRAPH_LAYOUT_KEY)).unwrap_or_default();
        let upper = word.trim().to_ascii_uppercase();
        match upper.as_str() {
            "LAYERED" => "LAYERED",
            "RADIAL" => "RADIAL",
            _ => "FORCE",
        }
    }

    /// The `save_graph_layout` method writes the open graph layout.
    /// `word` is trimmed and made ASCII uppercase. `LAYERED` and `RADIAL` stay those words. Any other text is stored as `FORCE`.
    /// The same word does not rewrite the file. Other keys stay.
    /// A missing path returns [`DoorError::Write`] before the map changes. A door that is not writable does the same.
    /// Otherwise `ui.graph.layout` is stored, the map is dumped, the parent directory is created, and `replace_file` writes the bytes.
    /// `Ok` is the write or the skip. A failed dump, directory, or replace is [`DoorError::Write`].
    pub fn save_graph_layout(&mut self, word: &str) -> Result<(), DoorError> {
        let stored = match word.trim().to_ascii_uppercase().as_str() {
            "LAYERED" => "LAYERED",
            "RADIAL" => "RADIAL",
            _ => "FORCE",
        };
        if text_of(self.map.get(GRAPH_LAYOUT_KEY)).as_deref() == Some(stored) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, GRAPH_LAYOUT_KEY, stored);
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `pin_bar_open` method reports whether the pin bar is showing.
    /// A missing key returns false, which is folded. Only the word `true`, after trim and ignoring ASCII case, returns true. Swing `getAetherisPinBarOpen` uses that rule.
    pub fn pin_bar_open(&self) -> bool {
        text_of(self.map.get(PIN_BAR_KEY))
            .as_deref()
            .is_some_and(pin_bar_flag)
    }

    /// The `save_pin_bar_open` method stores `true` or `false`.
    /// The same stored text does not rewrite the file. Other keys stay. No path returns [`DoorError::Write`].
    pub fn save_pin_bar_open(&mut self, open: bool) -> Result<(), DoorError> {
        let text = if open { "true" } else { "false" };
        if text_of(self.map.get(PIN_BAR_KEY)).as_deref() == Some(text) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, PIN_BAR_KEY, text);
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `chooser_bounds` method returns the saved dialog rectangle.
    /// The order is x, y, width, and height. Width and height must both be present and at least 1. A missing or unreadable x or y is 0. A missing width or height returns `None`.
    pub fn chooser_bounds(&self) -> Option<(i32, i32, i32, i32)> {
        let width = chooser_int(text_of(self.map.get(CHOOSER_W_KEY)).as_deref())?;
        let height = chooser_int(text_of(self.map.get(CHOOSER_H_KEY)).as_deref())?;
        if width < 1 || height < 1 {
            return None;
        }
        let x = chooser_int(text_of(self.map.get(CHOOSER_X_KEY)).as_deref()).unwrap_or(0);
        let y = chooser_int(text_of(self.map.get(CHOOSER_Y_KEY)).as_deref()).unwrap_or(0);
        Some((x, y, width, height))
    }

    /// The `chooser_directory` method returns the last approved folder.
    /// An absent key returns an empty string.
    pub fn chooser_directory(&self) -> String {
        text_of(self.map.get(CHOOSER_DIR_KEY)).unwrap_or_default()
    }

    /// The `save_chooser_bounds` method writes the four dialog bounds.
    /// The same four texts do not rewrite the file. Other keys stay. A width under 1 writes nothing and returns `Ok`. A height under 1 writes nothing and returns `Ok`. No path returns [`DoorError::Write`].
    pub fn save_chooser_bounds(
        &mut self,
        x: i32,
        y: i32,
        width: i32,
        height: i32,
    ) -> Result<(), DoorError> {
        if width < 1 || height < 1 {
            return Ok(());
        }
        let xs = x.to_string();
        let ys = y.to_string();
        let ws = width.to_string();
        let hs = height.to_string();
        if text_of(self.map.get(CHOOSER_X_KEY)).as_deref() == Some(xs.as_str())
            && text_of(self.map.get(CHOOSER_Y_KEY)).as_deref() == Some(ys.as_str())
            && text_of(self.map.get(CHOOSER_W_KEY)).as_deref() == Some(ws.as_str())
            && text_of(self.map.get(CHOOSER_H_KEY)).as_deref() == Some(hs.as_str())
        {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, CHOOSER_X_KEY, &xs);
        put_str(&mut self.map, CHOOSER_Y_KEY, &ys);
        put_str(&mut self.map, CHOOSER_W_KEY, &ws);
        put_str(&mut self.map, CHOOSER_H_KEY, &hs);
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `font_size` method returns the terminal font size.
    /// A missing or unreadable key is 14. A stored value outside 8 through 36 clamps onto that range. Swing's spinner uses that range.
    pub fn font_size(&self) -> i32 {
        let stored = chooser_int(text_of(self.map.get(FONT_KEY)).as_deref()).unwrap_or(FONT_DEFAULT);
        stored.clamp(FONT_MIN, FONT_MAX)
    }

    /// The `save_font_size` method writes the terminal font size.
    /// A value outside 8 through 36 is clamped before the write. The same stored text does not rewrite the file. Other keys stay. No path returns [`DoorError::Write`].
    pub fn save_font_size(&mut self, size: i32) -> Result<(), DoorError> {
        let size = size.clamp(FONT_MIN, FONT_MAX);
        let text = size.to_string();
        if text_of(self.map.get(FONT_KEY)).as_deref() == Some(text.as_str()) {
            return Ok(());
        }
        self.write_key(FONT_KEY, &text)
    }

    /// The `frame_bounds` method returns the saved frame rectangle.
    /// The result is absent when either origin key was never stored. A blank origin is absent. A missing width is 1024. A missing height is 968. A width under 1 is absent. A height under 1 is absent. An unreadable origin is 0.
    pub fn frame_bounds(&self) -> Option<(i32, i32, i32, i32)> {
        let x_text = text_of(self.map.get(FRAME_X_KEY))?;
        let y_text = text_of(self.map.get(FRAME_Y_KEY))?;
        if x_text.trim().is_empty() || y_text.trim().is_empty() {
            return None;
        }
        let x = chooser_int(text_of(self.map.get(FRAME_X_KEY)).as_deref()).unwrap_or(0);
        let y = chooser_int(text_of(self.map.get(FRAME_Y_KEY)).as_deref()).unwrap_or(0);
        let width = chooser_int(text_of(self.map.get(FRAME_W_KEY)).as_deref()).unwrap_or(FRAME_DEFAULT_W);
        let height = chooser_int(text_of(self.map.get(FRAME_H_KEY)).as_deref()).unwrap_or(FRAME_DEFAULT_H);
        if width < 1 || height < 1 {
            return None;
        }
        Some((x, y, width, height))
    }

    /// The `frame_maximized_word` method returns the maximized flag when that key is present.
    /// An absent key returns `None`. The word `true`, after trim and ignoring ASCII case, returns `Some(true)`. Any other stored text returns `Some(false)`.
    pub fn frame_maximized_word(&self) -> Option<bool> {
        let text = text_of(self.map.get(FRAME_MAX_KEY))?;
        Some(pin_bar_flag(&text))
    }

    /// The `save_frame` method writes the restored rectangle and the maximized flag.
    /// The same texts do not rewrite the file. Other keys stay. A width under 1 leaves the size keys as they are and still writes the flag. A height under 1 does the same. A missing `origin` does the same.
    ///
    /// No path returns [`DoorError::Write`]. A value that is not writable returns [`DoorError::Write`].
    pub fn save_frame(
        &mut self,
        origin: Option<(i32, i32, i32, i32)>,
        maximized: bool,
    ) -> Result<(), DoorError> {
        let max_text = if maximized { "true" } else { "false" };
        let size_ok = origin.is_some_and(|(_, _, width, height)| width >= 1 && height >= 1);
        let (xs, ys, ws, hs) = if size_ok {
            let (x, y, width, height) = origin.unwrap_or((0, 0, 0, 0));
            (
                Some(x.to_string()),
                Some(y.to_string()),
                Some(width.to_string()),
                Some(height.to_string()),
            )
        } else {
            (None, None, None, None)
        };
        let same_size = match (&xs, &ys, &ws, &hs) {
            (Some(xs), Some(ys), Some(ws), Some(hs)) => {
                text_of(self.map.get(FRAME_X_KEY)).as_deref() == Some(xs.as_str())
                    && text_of(self.map.get(FRAME_Y_KEY)).as_deref() == Some(ys.as_str())
                    && text_of(self.map.get(FRAME_W_KEY)).as_deref() == Some(ws.as_str())
                    && text_of(self.map.get(FRAME_H_KEY)).as_deref() == Some(hs.as_str())
            }
            _ => true,
        };
        let same_max = text_of(self.map.get(FRAME_MAX_KEY)).as_deref() == Some(max_text);
        if same_size && same_max {
            return Ok(());
        }
        if self.path.is_none() || !self.writable {
            return Err(DoorError::Write);
        }
        if let (Some(xs), Some(ys), Some(ws), Some(hs)) = (&xs, &ys, &ws, &hs) {
            put_str(&mut self.map, FRAME_X_KEY, xs);
            put_str(&mut self.map, FRAME_Y_KEY, ys);
            put_str(&mut self.map, FRAME_W_KEY, ws);
            put_str(&mut self.map, FRAME_H_KEY, hs);
        }
        put_str(&mut self.map, FRAME_MAX_KEY, max_text);
        self.write_map()
    }

    /// The `exit_pos` method returns the saved Confirm Exit origin.
    /// The result is absent when either key was never stored. An unreadable key is also absent.
    pub fn exit_pos(&self) -> Option<(i32, i32)> {
        let x = chooser_int(text_of(self.map.get(EXIT_X_KEY)).as_deref())?;
        let y = chooser_int(text_of(self.map.get(EXIT_Y_KEY)).as_deref())?;
        Some((x, y))
    }

    /// The `save_exit_pos` method writes the Confirm Exit origin.
    /// The same pair does not rewrite the file. Other keys stay. A [`Door`] that cannot write returns [`DoorError::Write`].
    pub fn save_exit_pos(&mut self, x: i32, y: i32) -> Result<(), DoorError> {
        let xs = x.to_string();
        let ys = y.to_string();
        if text_of(self.map.get(EXIT_X_KEY)).as_deref() == Some(xs.as_str())
            && text_of(self.map.get(EXIT_Y_KEY)).as_deref() == Some(ys.as_str())
        {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, EXIT_X_KEY, &xs);
        put_str(&mut self.map, EXIT_Y_KEY, &ys);
        self.write_at(&path)
    }

    /// The `write_key` method stores one string and writes the map.
    /// No path returns [`DoorError::Write`]. A value that is not writable returns [`DoorError::Write`].
    fn write_key(&mut self, key: &str, value: &str) -> Result<(), DoorError> {
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, key, value);
        self.write_at(&path)
    }

    /// The `write_map` method writes the current map.
    /// No path returns [`DoorError::Write`]. A value that is not writable returns [`DoorError::Write`]. The map is not changed by this method.
    fn write_map(&mut self) -> Result<(), DoorError> {
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        self.write_at(&path)
    }

    /// The `write_at` method dumps the map and replaces `path`.
    /// The parent directory is created when it is missing. A dump failure returns [`DoorError::Write`]. A replace failure returns [`DoorError::Write`].
    fn write_at(&mut self, path: &Path) -> Result<(), DoorError> {
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `save_chooser_directory` method writes the last approved folder.
    /// An empty string writes nothing and returns `Ok`. The same stored text does not rewrite the file. Other keys stay. No path returns [`DoorError::Write`].
    pub fn save_chooser_directory(&mut self, directory: &str) -> Result<(), DoorError> {
        if directory.is_empty() {
            return Ok(());
        }
        if text_of(self.map.get(CHOOSER_DIR_KEY)).as_deref() == Some(directory) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, CHOOSER_DIR_KEY, directory);
        let dumped = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, dumped.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `save_inspector_divider` method writes one per-mille.
    /// A value above 1000 is stored as 1000. The same value does not rewrite the file. Other keys stay. No path returns [`DoorError::Write`].
    pub fn save_inspector_divider(&mut self, per_mille: u16) -> Result<(), DoorError> {
        let value = u16::min(per_mille, 1000);
        if self.inspector_divider() == Some(value) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, DIVIDER_KEY, &value.to_string());
        let text = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, text.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `set_host` method stores the SSH host text.
    /// Surrounding spaces are removed. The file is not written until `save`.
    pub fn set_host(&mut self, host: String) {
        self.host = host.trim().to_string();
    }

    /// The `set_port` method stores the SSH port.
    /// A port of 0 is ignored. Any other port replaces the stored port. The file is not written until `save`.
    pub fn set_port(&mut self, port: u16) {
        if port > 0 {
            self.port = port;
        }
    }

    /// The `set_username` method stores the user name.
    /// Surrounding spaces are removed. The file is not written until `save`.
    pub fn set_username(&mut self, username: String) {
        self.username = username.trim().to_string();
    }

    /// The `set_password` method stores the password.
    /// The text is kept as given, including spaces. The file is not written until `save`.
    pub fn set_password(&mut self, password: String) {
        self.password = password;
    }

    /// The `set_remember` method stores the remember flag.
    /// The file is not written until `save`.
    pub fn set_remember(&mut self, remember: bool) {
        self.remember = remember;
    }

    /// The `graph_enabled` method reads whether the graph flag is on.
    /// It reads `ui.graph.enabled` through `text_of`. The text is trimmed and compared without ASCII case.
    /// Missing `ui.graph.enabled` reads off. Only the word `true` is on.
    /// The map and the file stay. The return is that flag.
    pub fn graph_enabled(&self) -> bool {
        text_of(self.map.get("ui.graph.enabled"))
            .is_some_and(|word| word.trim().eq_ignore_ascii_case("true"))
    }

    /// The `set_graph_enabled` method stores the graph flag on the map.
    /// `on` true stores the text `true`. `on` false stores the text `false`. The key is `ui.graph.enabled`.
    /// Stores the flag. Other keys stay. The file is not written until `save`.
    /// Host, port, user, password, and the account rows stay. It returns nothing.
    pub fn set_graph_enabled(&mut self, on: bool) {
        put_str(&mut self.map, "ui.graph.enabled", if on { "true" } else { "false" });
    }

    /// The `graph_divider` method returns the saved graph inspector share.
    /// The key is `ui.graph.divider`. The text is parsed as an `i32` with no trim.
    /// Text that is not an integer returns `None`.
    /// The number is a per-mille from 0 through 1000. An absent key returns `None`. A negative number returns `None`. A number above 1000 returns 1000.
    /// A value from 0 through 1000 is returned as that `u16`. The map and the file stay.
    pub fn graph_divider(&self) -> Option<u16> {
        let text = text_of(self.map.get(GRAPH_DIVIDER_KEY))?;
        let value: i32 = text.parse().ok()?;
        if value < 0 {
            return None;
        }
        if value > 1000 {
            return Some(1000);
        }
        Some(value as u16)
    }

    /// The `save_graph_divider` method writes one per-mille for the graph inspector divider.
    /// `per_mille` above 1000 is reduced to 1000. A value above 1000 is stored as 1000. The same value does not rewrite the file. Other keys stay.
    /// That skip is `graph_divider` already returning that clamped value.
    /// A missing path returns [`DoorError::Write`] before the map changes. A door that is not writable does the same.
    /// Otherwise `ui.graph.divider` is stored, the map is dumped, the parent directory is created, and `replace_file` writes the bytes.
    /// `Ok` is the write or the skip. A failed dump, directory, or replace is [`DoorError::Write`].
    pub fn save_graph_divider(&mut self, per_mille: u16) -> Result<(), DoorError> {
        let value = u16::min(per_mille, 1000);
        if self.graph_divider() == Some(value) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, GRAPH_DIVIDER_KEY, &value.to_string());
        let text = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, text.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `graph_model` method returns the stored graph model seat.
    /// The key is `ui.graph.model`. The text is read with `text_of`. An absent key returns `None`.
    /// Text that is empty after trim returns `None`. Any other text is returned as stored, including surrounding spaces.
    /// The map and the file stay.
    pub fn graph_model(&self) -> Option<String> {
        let text = text_of(self.map.get(GRAPH_MODEL_KEY))?;
        if text.trim().is_empty() {
            None
        } else {
            Some(text)
        }
    }

    /// The `save_graph_model` method writes the graph model seat.
    /// `wire` is compared with `graph_model`. The same text does not rewrite the file. Other keys stay.
    /// A blank stored value is not that text, so an empty `wire` still continues.
    /// A missing path returns [`DoorError::Write`] before the map changes. A door that is not writable does the same.
    /// Otherwise `ui.graph.model` stores `wire` as given, the map is dumped, the parent directory is created, and `replace_file` writes the bytes.
    /// `Ok` is the write or the skip. A failed dump, directory, or replace is [`DoorError::Write`].
    pub fn save_graph_model(&mut self, wire: &str) -> Result<(), DoorError> {
        if self.graph_model().as_deref() == Some(wire) {
            return Ok(());
        }
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, GRAPH_MODEL_KEY, wire);
        let text = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, text.as_bytes()).map_err(|_| DoorError::Write)?;
        Ok(())
    }

    /// The `can_save` method reports whether `save` can write a file.
    /// The result is true only when the value is writable and has a path.
    pub fn can_save(&self) -> bool {
        self.writable && self.path.is_some()
    }

    /// The `write_warning` method returns the warning from a failed import write.
    /// `None` means no warning is stored. A later successful `save` clears it.
    pub fn write_warning(&self) -> Option<&'static str> {
        self.write_warning
    }

    /// The `account_names` method returns the stored user names.
    /// The order is the order of the account rows. Passwords are not included.
    pub fn account_names(&self) -> Vec<String> {
        let mut names = Vec::with_capacity(self.accounts.len());
        for account in &self.accounts {
            names.push(account.username.clone());
        }
        names
    }

    /// The `password_for` method returns the stored password for `username`.
    /// The match is the exact user name. An empty stored password returns `None`. A missing name returns `None`.
    pub fn password_for(&self, username: &str) -> Option<&str> {
        for account in &self.accounts {
            if account.username == username && !account.password.is_empty() {
                return Some(&account.password);
            }
        }
        None
    }

    /// The `save` method writes the connection keys.
    /// The host, the port, the user name, and the remember flag are written. The password key is written only when remember is on and the password is not empty. Otherwise that key is removed.
    ///
    /// Other keys stay. Other account rows stay. The matching account row is updated. No path returns [`DoorError::Write`]. A successful write clears the warning.
    pub fn save(&mut self) -> Result<(), DoorError> {
        let Some(path) = self.path.clone() else {
            return Err(DoorError::Write);
        };
        if !self.writable {
            return Err(DoorError::Write);
        }
        put_str(&mut self.map, HOST_KEY, &self.host);
        put_str(&mut self.map, PORT_KEY, &self.port.to_string());
        put_str(&mut self.map, USER_KEY, &self.username);
        put_str(&mut self.map, REMEMBER_KEY, if self.remember { "true" } else { "false" });
        if self.remember && !self.password.is_empty() {
            put_str(&mut self.map, PASS_KEY, &self.password);
        } else {
            self.map.remove(PASS_KEY);
        }
        touch_account(&mut self.map, &self.username, &self.password, self.remember);
        self.accounts = accounts_of(&self.map);
        let text = dump_map(&self.map).map_err(|_| DoorError::Write)?;
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|_| DoorError::Write)?;
        }
        replace_file(&path, text.as_bytes()).map_err(|_| DoorError::Write)?;
        self.write_warning = None;
        Ok(())
    }

    /// The `fresh` method builds a [`Door`] with the default connection.
    /// The host text is `localhost`. The port is 2222. The user name comes from `os_user`. The password is empty. The remember flag is false. The map holds every key this type reads. A path writes that map once.
    fn fresh(path: Option<PathBuf>, writable: bool) -> Self {
        let mut door = Self {
            path,
            map: Mapping::new(),
            host: "localhost".to_string(),
            port: 2222,
            username: os_user(),
            password: String::new(),
            remember: false,
            accounts: Vec::new(),
            writable,
            write_warning: None,
        };
        door.seed_supported();
        if door.path.is_some() {
            let _ = door.save();
        }
        door
    }

    /// The `seed_supported` method stores a missing settings key.
    /// A key that is already present stays as stored. The password key is not stored.
    fn seed_supported(&mut self) {
        let host = self.host.clone();
        let port = self.port.to_string();
        let user = self.username.clone();
        seed_absent(&mut self.map, HOST_KEY, &host);
        seed_absent(&mut self.map, PORT_KEY, &port);
        seed_absent(&mut self.map, USER_KEY, &user);
        seed_absent(&mut self.map, REMEMBER_KEY, "false");
        seed_absent(&mut self.map, MODE_KEY, "vt100");
        seed_absent(&mut self.map, DIVIDER_KEY, "-1");
        seed_absent(&mut self.map, GRAPH_DIVIDER_KEY, "-1");
        seed_absent(&mut self.map, WRAP_KEY, "80");
        seed_absent(&mut self.map, LINE_CHARS_KEY, "80");
        seed_absent(&mut self.map, VIEW_ROWS_KEY, "4");
        seed_absent(&mut self.map, PRODUCT_TAB_KEY, PRODUCT_TAB_SSH);
        seed_absent(&mut self.map, PIN_BAR_KEY, "false");
        seed_absent(&mut self.map, CHOOSER_X_KEY, "0");
        seed_absent(&mut self.map, CHOOSER_Y_KEY, "0");
        seed_absent(&mut self.map, CHOOSER_W_KEY, "0");
        seed_absent(&mut self.map, CHOOSER_H_KEY, "0");
        seed_absent(&mut self.map, CHOOSER_DIR_KEY, "");
        seed_absent(&mut self.map, FONT_KEY, "14");
        seed_absent(&mut self.map, FRAME_X_KEY, "");
        seed_absent(&mut self.map, FRAME_Y_KEY, "");
        seed_absent(&mut self.map, FRAME_W_KEY, "1024");
        seed_absent(&mut self.map, FRAME_H_KEY, "968");
        seed_absent(&mut self.map, FRAME_MAX_KEY, "true");
        seed_absent(&mut self.map, EXIT_X_KEY, "");
        seed_absent(&mut self.map, EXIT_Y_KEY, "");
    }

    /// The `from_map` method builds a [`Door`] from a YAML map.
    /// An empty host becomes `localhost`. A missing or unreadable port becomes 2222. An empty user name becomes `os_user`. The remember flag is true only for the word `true`, ignoring ASCII case.
    ///
    /// The password is read only when remember is true. Otherwise the password is empty even if the key is present. Account rows are read from the map.
    fn from_map(
        path: Option<PathBuf>,
        map: Mapping,
        writable: bool,
        write_warning: Option<&'static str>,
    ) -> Self {
        let host = text_of(map.get(HOST_KEY))
            .filter(|s| !s.is_empty())
            .unwrap_or_else(|| "localhost".to_string());
        let port = text_of(map.get(PORT_KEY))
            .and_then(|s| parse_port(&s))
            .unwrap_or(2222);
        let username = text_of(map.get(USER_KEY))
            .filter(|s| !s.is_empty())
            .unwrap_or_else(os_user);
        let remember = text_of(map.get(REMEMBER_KEY))
            .map(|s| s.eq_ignore_ascii_case("true"))
            .unwrap_or(false);
        let password = if remember {
            text_of(map.get(PASS_KEY)).unwrap_or_default()
        } else {
            String::new()
        };
        let accounts = accounts_of(&map);
        Self {
            path,
            map,
            host,
            port,
            username,
            password,
            remember,
            accounts,
            writable,
            write_warning,
        }
    }
}

/// The `home_paths` function returns the YAML path and the legacy properties path.
/// The home directory is `USERPROFILE` or else `HOME`. The YAML path is `.casserole/ssh-client.yaml` under that directory. The legacy path is `.ssh-client.properties` under that directory. No home directory returns `None`.
fn home_paths() -> Option<(PathBuf, PathBuf)> {
    let home = std::env::var_os("USERPROFILE").or_else(|| std::env::var_os("HOME"))?;
    let home = PathBuf::from(home);
    let yaml = home.join(".casserole").join("ssh-client.yaml");
    let legacy = home.join(".ssh-client.properties");
    Some((yaml, legacy))
}

/// The `os_user` function returns the operating-system user name.
/// `USERNAME` is tried first. `USER` is tried next. Both missing returns `user`.
fn os_user() -> String {
    std::env::var("USERNAME")
        .or_else(|_| std::env::var("USER"))
        .unwrap_or_else(|_| "user".to_string())
}

/// The `parse_port` function reads a port from text.
/// Surrounding spaces are ignored. A whole number from 1 through 65535 returns `Some`. Any other text returns `None`.
fn parse_port(text: &str) -> Option<u16> {
    let value: u32 = text.trim().parse().ok()?;
    if (1..=65535).contains(&value) {
        Some(value as u16)
    } else {
        None
    }
}

/// The `parse_yaml` function reads a YAML mapping.
/// A parse failure returns [`DoorError::Read`]. A YAML value that is not a mapping returns [`DoorError::Read`].
fn parse_yaml(text: &str) -> Result<Mapping, DoorError> {
    let value: Value = serde_yaml::from_str(text).map_err(|_| DoorError::Read)?;
    match value {
        Value::Mapping(map) => Ok(map),
        _ => Err(DoorError::Read),
    }
}

/// The `parse_properties` function reads a Java properties file into a map.
/// A line that ends in one backslash continues onto the next line. An empty line is skipped. A line that starts with `#` or `!` is skipped. A line with no separator is skipped.
fn parse_properties(text: &str) -> Mapping {
    let mut map = Mapping::new();
    let mut continued = String::new();
    for line in text.lines() {
        let piece = if continued.is_empty() {
            line.trim().to_string()
        } else {
            let mut joined = continued.clone();
            joined.push_str(line.trim());
            continued.clear();
            joined
        };
        if piece.ends_with('\\') && !piece.ends_with("\\\\") {
            continued = piece[..piece.len() - 1].to_string();
            continue;
        }
        if piece.is_empty() || piece.starts_with('#') || piece.starts_with('!') {
            continue;
        }
        let Some((key, value)) = split_property(&piece) else {
            continue;
        };
        put_str(&mut map, &key, &value);
    }
    map
}

/// The `split_property` function splits one properties line on `=` or `:`.
/// A backslash skips the next byte, so an escaped separator is not the split. The key and the value are trimmed. An empty key returns `None`. No separator returns `None`.
fn split_property(line: &str) -> Option<(String, String)> {
    let bytes = line.as_bytes();
    let mut i = 0;
    while i < bytes.len() {
        if bytes[i] == b'\\' {
            i += 2;
            continue;
        }
        if bytes[i] == b'=' || bytes[i] == b':' {
            let key = line[..i].trim().to_string();
            let value = line[i + 1..].trim().to_string();
            if key.is_empty() {
                return None;
            }
            return Some((key, value));
        }
        i += 1;
    }
    None
}

/// The `accounts_of` function reads the `accounts` sequence.
/// A missing key returns an empty list. A value that is not a sequence returns an empty list. A row without a user name is skipped. A blank user name is skipped. A missing password is empty.
fn accounts_of(map: &Mapping) -> Vec<Account> {
    let Some(Value::Sequence(rows)) = map.get(ACCOUNTS_KEY) else {
        return Vec::new();
    };
    let mut accounts = Vec::new();
    for row in rows {
        let Value::Mapping(row) = row else {
            continue;
        };
        let Some(username) = text_of(row.get("username")) else {
            continue;
        };
        let username = username.trim().to_string();
        if username.is_empty() {
            continue;
        }
        let password = text_of(row.get("password")).unwrap_or_default();
        accounts.push(Account { username, password });
    }
    accounts
}

/// The `touch_account` function updates one account row in the map.
/// An empty user name returns without a change. A matching row stores the password only when remember is on and the password is not empty. Otherwise the password key is removed from that row.
///
/// No matching row appends a new row. The new row stores a password only under that same rule. Rows that are not mappings are left in the sequence.
fn touch_account(map: &mut Mapping, user: &str, password: &str, remember: bool) {
    if user.is_empty() {
        return;
    }
    let mut rows = match map.get(ACCOUNTS_KEY).cloned() {
        Some(Value::Sequence(rows)) => rows,
        _ => Vec::new(),
    };
    let mut found = false;
    for row in &mut rows {
        let Value::Mapping(row_map) = row else {
            continue;
        };
        let Some(name) = text_of(row_map.get("username")) else {
            continue;
        };
        if name != user {
            continue;
        }
        found = true;
        if remember && !password.is_empty() {
            put_str(row_map, "password", password);
        } else {
            row_map.remove("password");
        }
        break;
    }
    if !found {
        let mut row = Mapping::new();
        put_str(&mut row, "username", user);
        if remember && !password.is_empty() {
            put_str(&mut row, "password", password);
        }
        rows.push(Value::Mapping(row));
    }
    map.insert(Value::String(ACCOUNTS_KEY.to_string()), Value::Sequence(rows));
}

/// The `graph_view_px` function reads one picture viewport coordinate from `text`.
/// A missing `text` returns 0. A missing or unreadable text is 0. A negative value is 0.
/// The remaining text is trimmed and parsed as an `i32`. A parsed value below 0 becomes 0.
/// `text` is not changed. The return is that coordinate.
fn graph_view_px(text: Option<&str>) -> i32 {
    let Some(text) = text else {
        return 0;
    };
    text.trim().parse::<i32>().unwrap_or(0).max(0)
}

/// The `parse_view_rows` function reads an open-card row count.
/// Swing `getAetherisViewRows` is the rule. Unreadable text returns 4. A count under 1 returns 1. Any other parsed integer is returned as that count.
fn parse_view_rows(text: &str) -> u32 {
    match text.trim().parse::<i32>() {
        Ok(value) if value < 1 => 1,
        Ok(value) => value as u32,
        Err(_) => VIEW_ROWS,
    }
}

/// The `parse_wrap_columns` function reads a wrap width.
/// Swing `getAetherisWrapColumns` is the rule. Unreadable text returns 80. A count under 1 returns 1. Any other parsed integer is returned as that count.
fn parse_wrap_columns(text: &str) -> u32 {
    match text.trim().parse::<i32>() {
        Ok(value) if value < 1 => 1,
        Ok(value) => value as u32,
        Err(_) => WRAP_COLUMNS,
    }
}

/// The `parse_line_chars` function reads an inspector line length.
/// Swing `getAetherisInspectorLineChars` is the rule. Unreadable text returns 80. A count under 1 returns 1. Any other parsed integer is returned as that count.
fn parse_line_chars(text: &str) -> u32 {
    match text.trim().parse::<i32>() {
        Ok(value) if value < 1 => 1,
        Ok(value) => value as u32,
        Err(_) => LINE_CHARS,
    }
}

/// The `pin_bar_flag` function reads a boolean the way Swing `Boolean.parseBoolean` does after trim.
/// Only the word `true`, ignoring ASCII case, returns true. Every other text returns false.
fn pin_bar_flag(text: &str) -> bool {
    text.trim().eq_ignore_ascii_case("true")
}

/// The `chooser_int` function parses an optional integer.
/// `None` returns `None`. Surrounding spaces are ignored. Text that is not an `i32` returns `None`.
fn chooser_int(text: Option<&str>) -> Option<i32> {
    text?.trim().parse().ok()
}

/// The `text_of` function reads a YAML scalar as text.
/// A string is copied. A number is printed with its YAML number text. A boolean becomes `true` or `false`. Any other value, including a missing key, returns `None`.
fn text_of(value: Option<&Value>) -> Option<String> {
    match value? {
        Value::String(text) => Some(text.clone()),
        Value::Number(number) => Some(number.to_string()),
        Value::Bool(flag) => Some(if *flag { "true" } else { "false" }.to_string()),
        _ => None,
    }
}

/// The `put_str` function stores one string under `key`.
/// An existing value for that key is replaced. Other keys stay.
/// The `seed_absent` function stores `value` when `key` is missing.
/// A key that already has text stays as stored.
fn seed_absent(map: &mut Mapping, key: &str, value: &str) {
    if text_of(map.get(key)).is_none() {
        put_str(map, key, value);
    }
}

fn put_str(map: &mut Mapping, key: &str, value: &str) {
    map.insert(
        Value::String(key.to_string()),
        Value::String(value.to_string()),
    );
}

/// The `dump_map` function writes the map as YAML text.
/// A leading `---` line from the serializer is removed. The text starts with `# Casserole standalone SSH client` and a newline. A serializer failure returns `Err`.
fn dump_map(map: &Mapping) -> Result<String, ()> {
    let body = serde_yaml::to_string(&Value::Mapping(map.clone())).map_err(|_| ())?;
    let body = body.trim_start_matches("---\n");
    Ok(format!("{HEADER}{body}"))
}

/// The `replace_file` function replaces `path` by writing a temporary file and renaming it.
/// The temporary name ends in `yaml.writing`. A failed rename deletes `path` and tries the rename again. A failed write returns `Err`. A second failed rename returns `Err`.
/// On the UI thread the bytes wait on the door lane. The caller returns before the rename. A test thread writes in this call.
fn replace_file(path: &Path, bytes: &[u8]) -> Result<(), ()> {
    if crate::lane::on_ui() {
        return queue_door(path.to_path_buf(), bytes.to_vec());
    }
    write_file(path, bytes)
}

/// The `write_file` function replaces `path` with `bytes`.
/// It writes `bytes` to the path whose extension is `yaml.writing`.
/// A rename of that temporary file onto `path` returns `Ok`.
/// A failed write returns `Err` and does not rename. `path` stays.
/// A failed rename deletes `path` and tries the rename again. A second failed rename returns `Err`.
/// The door map is not touched.
fn write_file(path: &Path, bytes: &[u8]) -> Result<(), ()> {
    let tmp = path.with_extension("yaml.writing");
    fs::write(&tmp, bytes).map_err(|_| ())?;
    if fs::rename(&tmp, path).is_ok() {
        return Ok(());
    }
    let _ = fs::remove_file(path);
    fs::rename(&tmp, path).map_err(|_| ())
}

enum DoorMsg {
    Write { path: PathBuf, bytes: Vec<u8> },
    Hold(bool),
    Flush(std::sync::mpsc::Sender<()>),
}

/// The `door_sender` function returns the lane sender.
/// The first call builds a channel, starts a thread named `aetheris-door`, and that thread runs `door_worker`.
/// A later call returns the same sender and does not start another thread.
/// It takes no argument. The return is that sender.
fn door_sender() -> &'static std::sync::mpsc::Sender<DoorMsg> {
    static SENDER: std::sync::OnceLock<std::sync::mpsc::Sender<DoorMsg>> = std::sync::OnceLock::new();
    SENDER.get_or_init(|| {
        let (tx, rx) = std::sync::mpsc::channel();
        let _ = std::thread::Builder::new()
            .name("aetheris-door".to_string())
            .spawn(move || door_worker(rx));
        tx
    })
}

/// The `queue_door` function queues one settings write.
/// It sends `DoorMsg::Write` carrying `path` and `bytes` on the sender from `door_sender`.
/// A failed send returns `Err`. A queued send returns `Ok`.
/// The file is not renamed in this call. The map is not touched.
fn queue_door(path: PathBuf, bytes: Vec<u8>) -> Result<(), ()> {
    door_sender()
        .send(DoorMsg::Write { path, bytes })
        .map_err(|_| ())
}

/// The `flush_door_lane` function waits until the lane has applied the queue.
/// It takes no argument. It builds an acknowledgement channel.
/// It sends `DoorMsg::Flush` with that sender. A failed send returns without waiting.
/// Otherwise it waits until the acknowledgement arrives, or until that wait fails.
/// A received acknowledgement follows the worker write, so the queued bytes are on disk.
/// A failed send or a failed wait does not show that write. It returns nothing.
pub(crate) fn flush_door_lane() {
    let (ack_tx, ack_rx) = std::sync::mpsc::channel();
    if door_sender().send(DoorMsg::Flush(ack_tx)).is_err() {
        return;
    }
    let _ = ack_rx.recv();
}

/// The `hold_door_lane` function sets the lane hold and then flushes.
/// It sends `DoorMsg::Hold` with `held` and ignores a failed send.
/// It then calls `flush_door_lane`.
/// While held, a UI write stays queued. `false` lets the lane rename again.
/// It returns nothing.
pub(crate) fn hold_door_lane(held: bool) {
    let _ = door_sender().send(DoorMsg::Hold(held));
    flush_door_lane();
}

/// The `door_worker` function is the door-lane thread.
/// `held` starts false. `pending` starts empty.
/// Each `DoorMsg` from `rx` is passed to `door_apply` with those two.
/// A disconnected `rx` ends the loop. Pending bytes still in the map are dropped with it.
/// It returns nothing. It does not write on that disconnect.
fn door_worker(rx: std::sync::mpsc::Receiver<DoorMsg>) {
    let mut held = false;
    let mut pending: std::collections::HashMap<PathBuf, Vec<u8>> = std::collections::HashMap::new();
    while let Ok(msg) = rx.recv() {
        door_apply(&mut held, &mut pending, msg, &rx);
    }
}

/// The `door_apply` function handles one lane message.
/// `held` is the hold flag. `pending` maps each path to the latest bytes. `msg` is the message. `rx` is the lane receiver.
/// A `Write` stores `bytes` under `path`, replacing an older write for that path.
/// Further messages are taken with `try_recv`. Another `Write` is stored the same way.
/// Any other message writes `pending` when `held` is false, then this function calls itself with that message and returns.
/// When `held` is true, that other message is handled without a write first.
/// After only writes, `pending` is written when `held` is false and left in the map when `held` is true.
/// A `Hold` stores `on` in `held`. When `on` is false, `pending` is written. When `on` is true, `pending` stays.
/// A `Flush` takes further messages. A nested `Write` is stored. A nested `Hold` stores its flag and does not write by itself.
/// A nested `Flush` writes `pending` and acknowledges that extra sender, then the loop continues.
/// The outer flush then writes `pending` and acknowledges its sender, even when `held` is true.
/// It returns nothing. A write error is ignored inside `door_write`.
fn door_apply(
    held: &mut bool,
    pending: &mut std::collections::HashMap<PathBuf, Vec<u8>>,
    msg: DoorMsg,
    rx: &std::sync::mpsc::Receiver<DoorMsg>,
) {
    match msg {
        DoorMsg::Write { path, bytes } => {
            pending.insert(path, bytes);
            while let Ok(next) = rx.try_recv() {
                match next {
                    DoorMsg::Write { path, bytes } => {
                        pending.insert(path, bytes);
                    }
                    other => {
                        if !*held {
                            door_write(pending);
                        }
                        door_apply(held, pending, other, rx);
                        return;
                    }
                }
            }
            if !*held {
                door_write(pending);
            }
        }
        DoorMsg::Hold(on) => {
            *held = on;
            if !on {
                door_write(pending);
            }
        }
        DoorMsg::Flush(ack) => {
            while let Ok(next) = rx.try_recv() {
                match next {
                    DoorMsg::Write { path, bytes } => {
                        pending.insert(path, bytes);
                    }
                    DoorMsg::Hold(on) => *held = on,
                    DoorMsg::Flush(extra) => {
                        door_write(pending);
                        let _ = extra.send(());
                    }
                }
            }
            door_write(pending);
            let _ = ack.send(());
        }
    }
}

/// The `door_write` function renames every waiting file.
/// It drains `pending`. Each path is passed to `write_file` with its bytes. A write error is ignored.
/// `pending` is empty when this returns. Other maps are not touched. It returns nothing.
fn door_write(pending: &mut std::collections::HashMap<PathBuf, Vec<u8>>) {
    for (path, bytes) in pending.drain() {
        let _ = write_file(&path, &bytes);
    }
}

#[cfg(test)]
/// These functions check the SSH client settings file.
mod tests {
    use super::{Door, DoorError};
    use serde_yaml::{Mapping, Value};
    use std::fs;
    use std::sync::atomic::{AtomicU64, Ordering};

    static NEXT: AtomicU64 = AtomicU64::new(1);

    /// The `scratch` function creates a temporary directory for one test.
    /// An existing directory of that name is removed first. The name includes `name` and a counter.
    fn scratch(name: &str) -> std::path::PathBuf {
        let n = NEXT.fetch_add(1, Ordering::Relaxed);
        let dir = std::env::temp_dir().join(format!("aetheris-door-{name}-{n}"));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();
        dir
    }

    /// The `yaml_map` function parses `text` as a YAML map.
    /// A root that is not a map panics.
    fn yaml_map(text: &str) -> Mapping {
        match serde_yaml::from_str::<Value>(text).unwrap() {
            Value::Mapping(map) => map,
            other => panic!("yaml root {other:?}"),
        }
    }

    /// The `a_missing_file_stays_missing_until_save` test opens a missing YAML file.
    /// The file is written. The host is `localhost`. The port is 2222. Remember is off. The mode is `vt100`. The password is empty. The debug text does not contain `password:`. The frame origin stays unset.
    #[test]
    fn a_missing_file_stays_missing_until_save() {
        let dir = scratch("missing");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(yaml.exists());
        let text = fs::read_to_string(&yaml).unwrap();
        assert!(text.contains("ui.connection.host:"));
        assert!(text.contains("ui.connection.mode:"));
        assert!(text.contains("ui.frame.x:"));
        assert!(text.contains("ui.frame.maximized:"));
        assert!(text.contains("ui.terminal.font.size:"));
        assert!(!text.contains("ui.connection.password"));
        assert_eq!(door.host(), "localhost");
        assert_eq!(door.port(), 2222);
        assert!(!door.remember());
        assert_eq!(door.connection_mode(), "vt100");
        assert!(door.password().is_empty());
        assert!(door.frame_bounds().is_none());
        assert_eq!(door.frame_maximized_word(), Some(true));
        assert!(!format!("{door:?}").contains("password:"));
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `a_stored_port_including_22_wins_and_a_bad_port_does_not` test checks the port and the mode.
    /// A stored port of 22 is kept. A port of 70000 becomes 2222. The mode `pty` is kept in either case. The mode `nope` becomes `vt100`.
    #[test]
    fn a_stored_port_including_22_wins_and_a_bad_port_does_not() {
        let dir = scratch("port");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "ui.connection.host: h\nui.connection.port: 22\nui.connection.username: ada\n",
        )
        .unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.port(), 22);
        fs::write(&yaml, "ui.connection.port: 70000\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.port(), 2222);
        fs::write(&yaml, "ui.connection.port: 2222\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.port(), 2222);
        assert_eq!(door.connection_mode(), "vt100");
        fs::write(&yaml, "ui.connection.mode: pty\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.connection_mode(), "pty");
        fs::write(&yaml, "ui.connection.mode: PTY\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.connection_mode(), "pty");
        fs::write(&yaml, "ui.connection.mode: nope\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.connection_mode(), "vt100");
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `remember_off_removes_the_password_key_and_keeps_unrelated_keys` test turns remember off.
    /// The password key is removed. The key `theme.extra` stays. The account note `stay` stays. The debug text contains `<redacted>` and does not contain the password.
    #[test]
    fn remember_off_removes_the_password_key_and_keeps_unrelated_keys() {
        let dir = scratch("round");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        let mut seed = Mapping::new();
        seed.insert(Value::String("theme.extra".into()), Value::String("kept".into()));
        seed.insert(Value::String("ui.connection.host".into()), Value::String("h".into()));
        seed.insert(Value::String("ui.connection.port".into()), Value::String("2222".into()));
        seed.insert(Value::String("ui.connection.username".into()), Value::String("ada".into()));
        seed.insert(
            Value::String("ui.connection.rememberPassword".into()),
            Value::String("true".into()),
        );
        seed.insert(
            Value::String("ui.connection.password".into()),
            Value::String("s3cret-token".into()),
        );
        let mut bob = Mapping::new();
        bob.insert(Value::String("username".into()), Value::String("bob".into()));
        bob.insert(Value::String("note".into()), Value::String("stay".into()));
        seed.insert(Value::String("accounts".into()), Value::Sequence(vec![Value::Mapping(bob)]));
        fs::write(&yaml, serde_yaml::to_string(&Value::Mapping(seed)).unwrap()).unwrap();

        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.password().len(), "s3cret-token".len());
        assert!(format!("{door:?}").contains("<redacted>"));
        assert!(!format!("{door:?}").contains("s3cret-token"));
        door.set_remember(false);
        door.save().unwrap();

        let text = fs::read_to_string(&yaml).unwrap();
        let map = yaml_map(&text);
        assert!(map.get("ui.connection.password").is_none());
        assert_eq!(
            map.get("theme.extra").and_then(|v| v.as_str()),
            Some("kept")
        );
        let rows = map.get("accounts").and_then(|v| v.as_sequence()).unwrap();
        assert!(rows.len() >= 2);
        let bob = rows.iter().find(|row| {
            row.as_mapping()
                .and_then(|m| m.get("username"))
                .and_then(|v| v.as_str())
                == Some("bob")
        });
        assert!(bob.is_some());
        assert_eq!(
            bob.unwrap().as_mapping().unwrap().get("note").and_then(|v| v.as_str()),
            Some("stay")
        );
        let ada = rows.iter().find(|row| {
            row.as_mapping()
                .and_then(|m| m.get("username"))
                .and_then(|v| v.as_str())
                == Some("ada")
        });
        assert!(ada.unwrap().as_mapping().unwrap().get("password").is_none());
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `remember_on_writes_the_password_key_as_text` test saves with remember on.
    /// The password key is present. Remember is the text `true`. The port is the text `2222`.
    #[test]
    fn remember_on_writes_the_password_key_as_text() {
        let dir = scratch("on");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        let mut door = Door::open(&yaml, &legacy).unwrap();
        door.set_host("h".into());
        door.set_username("ada".into());
        door.set_remember(true);
        door.set_password("s3cret-token".into());
        door.save().unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert!(map.get("ui.connection.password").is_some());
        assert_eq!(
            map.get("ui.connection.rememberPassword").and_then(|v| v.as_str()),
            Some("true")
        );
        assert_eq!(
            map.get("ui.connection.port").and_then(|v| v.as_str()),
            Some("2222")
        );
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `a_bad_yaml_is_left_in_place` test opens a file whose text is `[`.
    /// The error is [`DoorError::Read`]. The file bytes stay `[` and a newline.
    #[test]
    fn a_bad_yaml_is_left_in_place() {
        let dir = scratch("bad");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        let original = b"[\n";
        fs::write(&yaml, original).unwrap();
        let err = Door::open(&yaml, &legacy).unwrap_err();
        assert_eq!(err, DoorError::Read);
        assert_eq!(fs::read(&yaml).unwrap(), original);
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `legacy_properties_import_once_and_the_legacy_file_stays` test fills a missing YAML file from a properties file.
    /// The host is `legacy-host`. The port is 22. Both files exist afterward. The password key is absent.
    #[test]
    fn legacy_properties_import_once_and_the_legacy_file_stays() {
        let dir = scratch("legacy");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &legacy,
            "ui.connection.host=legacy-host\nui.connection.port=22\nui.connection.username=ada\nui.connection.rememberPassword=false\n",
        )
        .unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.host(), "legacy-host");
        assert_eq!(door.port(), 22);
        assert!(yaml.exists());
        assert!(legacy.exists());
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert!(map.get("ui.connection.password").is_none());
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `a_number_or_bool_is_accepted_on_read` test reads a numeric port and a bool remember flag.
    /// The port is 22. Remember is on.
    #[test]
    fn a_number_or_bool_is_accepted_on_read() {
        let dir = scratch("scalar");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "ui.connection.port: 22\nui.connection.rememberPassword: true\nui.connection.username: ada\n",
        )
        .unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.port(), 22);
        assert!(door.remember());
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_graph_divider_is_read_back` test reads and writes the graph divider.
    /// The file stores `theme.extra` as `kept`, the inspector divider as 250, and `ui.graph.divider` as 400.
    /// Open reads the graph share as 400 and the inspector share as 250.
    /// Saving 180 is read back as 180. The canvas key stays.
    /// `theme.extra` stays `kept`. Saving 1800 is read as 1000 on that door.
    /// A file of `ui.graph.divider: -3` reads as none. The scratch directory is removed.
    /// The test takes no argument and returns nothing.
    #[test]
    fn the_graph_divider_is_read_back() {
        let dir = scratch("graph-divider");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.aetheris.inspector.divider: 250\nui.graph.divider: 400\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.graph_divider(), Some(400));
        assert_eq!(door.inspector_divider(), Some(250));
        door.save_graph_divider(180).unwrap();
        let again = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(again.graph_divider(), Some(180));
        assert_eq!(again.inspector_divider(), Some(250));
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        door.save_graph_divider(1800).unwrap();
        assert_eq!(door.graph_divider(), Some(1000));
        fs::write(&yaml, "ui.graph.divider: -3\n").unwrap();
        let missing = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(missing.graph_divider(), None);
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_graph_model_is_read_back` test reads and writes the graph model seat.
    /// The file stores `theme.extra` as `kept`, the graph divider as 400, and a seat of `e=pool` plus `k=1`.
    /// Open reads that seat and the divider 400.
    /// Saving `e=grok/grok-4.3` plus `k=1` is read back as that seat. The divider key stays.
    /// `theme.extra` stays `kept`. The same seat is saved again. The scratch directory is removed.
    /// The test takes no argument and returns nothing.
    #[test]
    fn the_graph_model_is_read_back() {
        let dir = scratch("graph-model");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.graph.divider: 400\nui.graph.model: \"e=pool\\nk=1\\n\"\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.graph_model().as_deref(), Some("e=pool\nk=1\n"));
        assert_eq!(door.graph_divider(), Some(400));
        door.save_graph_model("e=grok/grok-4.3\nk=1\n").unwrap();
        let mut again = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(again.graph_model().as_deref(), Some("e=grok/grok-4.3\nk=1\n"));
        assert_eq!(again.graph_divider(), Some(400));
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        again.save_graph_model("e=grok/grok-4.3\nk=1\n").unwrap();
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_divider_per_mille_stays_with_the_other_keys` test stores the inspector divider.
    /// A stored 250 is read. Saving 720 writes the text `720` and keeps the other keys. Saving the same value does not rewrite the file. A value of 1500 is read back as 1000. A value of -3 is missing. A missing key is missing.
    #[test]
    fn the_divider_per_mille_stays_with_the_other_keys() {
        let dir = scratch("divider");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.connection.host: h\nui.connection.password: kept\nui.aetheris.inspector.divider: 250\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.inspector_divider(), Some(250));
        assert_eq!(door.graph_divider(), None);
        door.save_inspector_divider(720).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(
            map.get("ui.aetheris.inspector.divider").and_then(|v| v.as_str()),
            Some("720")
        );
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(map.get("ui.connection.host").and_then(|v| v.as_str()), Some("h"));
        assert_eq!(
            map.get("ui.connection.password").and_then(|v| v.as_str()),
            Some("kept")
        );
        let bytes = fs::read(&yaml).unwrap();
        door.save_inspector_divider(720).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_inspector_divider(1500).unwrap();
        assert_eq!(door.inspector_divider(), Some(1000));
        fs::write(&yaml, "ui.aetheris.inspector.divider: -3\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.inspector_divider(), None);
        fs::write(&yaml, "ui.aetheris.inspector.divider: 1500\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.inspector_divider(), Some(1000));
        fs::write(&yaml, "theme.extra: kept\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.inspector_divider(), None);
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_wrap_columns_stay_with_the_other_keys` test stores the wrap width.
    /// A missing key reads as 80. Saving 36 is read back as 36. The word `nope` reads as 80. A value of -2 reads as 1. A value of 0 reads as 1. The other keys stay.
    #[test]
    fn the_wrap_columns_stay_with_the_other_keys() {
        let dir = scratch("wrap");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(&yaml, "theme.extra: kept\nui.connection.password: kept\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.wrap_columns(), 80);
        let mut door = door;
        door.save_wrap_columns(80).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(
            map.get("ui.aetheris.inspector.wrap.columns").and_then(|v| v.as_str()),
            Some("80")
        );
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(
            map.get("ui.connection.password").and_then(|v| v.as_str()),
            Some("kept")
        );
        assert!(map.get("ui.aetheris.inspector.softwrap").is_none());
        let bytes = fs::read(&yaml).unwrap();
        door.save_wrap_columns(80).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_wrap_columns(36).unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.wrap_columns(), 36);
        fs::write(&yaml, "ui.aetheris.inspector.wrap.columns: nope\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.wrap_columns(), 80);
        fs::write(&yaml, "ui.aetheris.inspector.wrap.columns: -2\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.wrap_columns(), 1);
        fs::write(&yaml, "ui.aetheris.inspector.wrap.columns: 0\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.wrap_columns(), 1);
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_line_chars_stay_with_the_other_keys` test stores the inspector line length.
    /// A missing key reads as 80. Saving 24 is read back as 24. The wrap width and the view rows stay. The word `nope` reads as 80. A value of 0 reads as 1.
    #[test]
    fn the_line_chars_stay_with_the_other_keys() {
        let dir = scratch("line");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.connection.password: kept\nui.aetheris.inspector.wrap.columns: 36\nui.aetheris.view.rows: 6\n",
        )
        .unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.line_chars(), 80);
        assert_eq!(door.wrap_columns(), 36);
        assert_eq!(door.view_rows(), 6);
        let mut door = door;
        door.save_line_chars(80).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(
            map.get("ui.aetheris.inspector.line.chars")
                .and_then(|v| v.as_str()),
            Some("80")
        );
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(
            map.get("ui.connection.password").and_then(|v| v.as_str()),
            Some("kept")
        );
        let wrap = map
            .get("ui.aetheris.inspector.wrap.columns")
            .map(|value| match value {
                Value::String(text) => text.clone(),
                Value::Number(number) => number.to_string(),
                _ => String::new(),
            });
        assert_eq!(wrap.as_deref(), Some("36"));
        let bytes = fs::read(&yaml).unwrap();
        door.save_line_chars(80).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_line_chars(24).unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.line_chars(), 24);
        assert_eq!(door.wrap_columns(), 36);
        assert_eq!(door.view_rows(), 6);
        fs::write(&yaml, "ui.aetheris.inspector.line.chars: 36\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.line_chars(), 36);
        fs::write(&yaml, "ui.aetheris.inspector.line.chars: nope\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.line_chars(), 80);
        fs::write(&yaml, "ui.aetheris.inspector.line.chars: -2\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.line_chars(), 1);
        fs::write(&yaml, "ui.aetheris.inspector.line.chars: 0\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.line_chars(), 1);
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_view_rows_stay_with_the_other_keys` test stores the open-card row count.
    /// A missing key reads as 4. Saving 6 is read back as 6. The wrap width stays. The word `nope` reads as 4. A value of 0 reads as 1.
    #[test]
    fn the_view_rows_stay_with_the_other_keys() {
        let dir = scratch("rows");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.connection.password: kept\nui.aetheris.inspector.wrap.columns: 36\n",
        )
        .unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.view_rows(), 4);
        assert_eq!(door.wrap_columns(), 36);
        let mut door = door;
        door.save_view_rows(4).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(
            map.get("ui.aetheris.view.rows").and_then(|v| v.as_str()),
            Some("4")
        );
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(
            map.get("ui.connection.password").and_then(|v| v.as_str()),
            Some("kept")
        );
        let wrap = map.get("ui.aetheris.inspector.wrap.columns").map(|value| match value {
            Value::String(text) => text.clone(),
            Value::Number(number) => number.to_string(),
            _ => String::new(),
        });
        assert_eq!(wrap.as_deref(), Some("36"));
        let bytes = fs::read(&yaml).unwrap();
        door.save_view_rows(4).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_view_rows(6).unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.view_rows(), 6);
        assert_eq!(door.wrap_columns(), 36);
        fs::write(&yaml, "ui.aetheris.view.rows: nope\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.view_rows(), 4);
        fs::write(&yaml, "ui.aetheris.view.rows: -2\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.view_rows(), 1);
        fs::write(&yaml, "ui.aetheris.view.rows: 0\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.view_rows(), 1);
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_product_tab_stays_with_the_other_keys` test stores the product tab.
    /// A missing key is not the Aetheris tab. Saving true writes `aetheris`. Saving false writes `ssh`. The text ` aetheris ` is the Aetheris tab. The text `Aetheris` is not. A memory-only save returns [`DoorError::Write`] and the flag stays off.
    #[test]
    fn the_product_tab_stays_with_the_other_keys() {
        let dir = scratch("tab");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.connection.password: kept\nui.aetheris.inspector.divider: 250\nui.aetheris.inspector.wrap.columns: 36\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert!(!door.product_tab_is_aetheris());
        assert_eq!(door.product_tab(), "ssh");
        door.save_product_tab("aetheris").unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(map.get("ui.product.tab").and_then(|v| v.as_str()), Some("aetheris"));
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(
            map.get("ui.connection.password").and_then(|v| v.as_str()),
            Some("kept")
        );
        assert!(map.get("ui.aetheris.inspector.divider").is_some());
        assert!(map.get("ui.aetheris.inspector.wrap.columns").is_some());
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(door.product_tab_is_aetheris());
        assert_eq!(door.inspector_divider(), Some(250));
        assert_eq!(door.wrap_columns(), 36);
        let mut door = door;
        let bytes = fs::read(&yaml).unwrap();
        door.save_product_tab("aetheris").unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_product_tab("ssh").unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(map.get("ui.product.tab").and_then(|v| v.as_str()), Some("ssh"));
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(
            map.get("ui.connection.password").and_then(|v| v.as_str()),
            Some("kept")
        );
        fs::write(&yaml, "ui.product.tab: aetheris\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(door.product_tab_is_aetheris());
        fs::write(&yaml, "ui.product.tab: nope\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(!door.product_tab_is_aetheris());
        fs::write(&yaml, "ui.product.tab: Aetheris\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(!door.product_tab_is_aetheris());
        fs::write(&yaml, "ui.product.tab: \" aetheris \"\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(door.product_tab_is_aetheris());
        let mut memory = Door::memory_only();
        assert!(!memory.product_tab_is_aetheris());
        assert_eq!(memory.save_product_tab("aetheris"), Err(DoorError::Write));
        assert!(!memory.product_tab_is_aetheris());
        fs::write(&yaml, "ui.product.tab: graph\ntheme.extra: kept\n").unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.product_tab(), "graph");
        assert!(!door.product_tab_is_aetheris());
        door.save_product_tab("graph").unwrap();
        let bytes = fs::read(&yaml).unwrap();
        door.save_product_tab(" graph ").unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_product_tab("Graph").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.product_tab(), "ssh");
        assert_eq!(
            yaml_map(&fs::read_to_string(&yaml).unwrap())
                .get("theme.extra")
                .and_then(|v| v.as_str()),
            Some("kept")
        );
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_graph_view_stays_with_the_other_keys` test stores the picture viewport.
    /// The file starts with `theme.extra` kept, the product tab `graph`, and `ui.graph.zoom` 150.
    /// Open reads the viewport as `(0, 0)`. Saving 180 and -4 stores both view keys.
    /// The picture viewport stays with the other keys. Zoom is not a key this save writes.
    /// The product tab and `theme.extra` stay. Reopen reads `(180, 0)` and the product tab `graph`.
    /// Saving 180 and 0 does not change the file bytes.
    /// A file of `nope` and `-9` reads as `(0, 0)`.
    /// A memory-only save of 3 and 4 returns [`DoorError::Write`] and the viewport stays `(0, 0)`.
    /// The scratch directory is removed. The test takes no argument and returns nothing.
    #[test]
    fn the_graph_view_stays_with_the_other_keys() {
        let dir = scratch("graph-view");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.product.tab: graph\nui.graph.zoom: 150\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.graph_view(), (0, 0));
        door.save_graph_view(180, -4).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert!(map.get("ui.graph.view.x").is_some());
        assert!(map.get("ui.graph.view.y").is_some());
        assert_eq!(map.get("ui.product.tab").and_then(|v| v.as_str()), Some("graph"));
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert!(map.get("ui.graph.zoom").is_some());
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.graph_view(), (180, 0));
        assert_eq!(door.product_tab(), "graph");
        let mut door = door;
        let bytes = fs::read(&yaml).unwrap();
        door.save_graph_view(180, 0).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        fs::write(&yaml, "ui.graph.view.x: nope\nui.graph.view.y: -9\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.graph_view(), (0, 0));
        let mut memory = Door::memory_only();
        assert_eq!(memory.save_graph_view(3, 4), Err(DoorError::Write));
        assert_eq!(memory.graph_view(), (0, 0));
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_graph_layout_stays_with_the_view` test stores the open layout.
    /// The file starts with view x 12 and view y 4. Open reads the layout as `FORCE`.
    /// Saving `layered` is read back as `LAYERED`. The open layout stays with the viewport keys. An unknown word reads as FORCE.
    /// The viewport stays `(12, 4)`. Saving `LAYERED` again does not change the file bytes.
    /// A file of `sideways` reads as `FORCE`.
    /// A memory-only save of `RADIAL` returns [`DoorError::Write`] and the layout stays `FORCE`.
    /// The scratch directory is removed. The test takes no argument and returns nothing.
    #[test]
    fn the_graph_layout_stays_with_the_view() {
        let dir = scratch("graph-layout");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(&yaml, "ui.graph.view.x: 12\nui.graph.view.y: 4\n").unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.graph_layout(), "FORCE");
        door.save_graph_layout("layered").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.graph_layout(), "LAYERED");
        assert_eq!(door.graph_view(), (12, 4));
        let mut door = door;
        let bytes = fs::read(&yaml).unwrap();
        door.save_graph_layout("LAYERED").unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        fs::write(&yaml, "ui.graph.layout: sideways\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.graph_layout(), "FORCE");
        let mut memory = Door::memory_only();
        assert_eq!(memory.save_graph_layout("RADIAL"), Err(DoorError::Write));
        assert_eq!(memory.graph_layout(), "FORCE");
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_pin_bar_starts_folded` test stores the pin-bar flag.
    /// A missing key is folded. The text `TRUE` and ` true ` are open. The word `nope` is folded. A memory-only save returns [`DoorError::Write`].
    #[test]
    fn the_pin_bar_starts_folded() {
        let dir = scratch("pin-bar");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.connection.password: kept\nui.product.tab: aetheris\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert!(!door.pin_bar_open());
        door.save_pin_bar_open(false).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(
            map.get("ui.aetheris.pin.bar.open").and_then(|v| v.as_str()),
            Some("false")
        );
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(
            map.get("ui.connection.password").and_then(|v| v.as_str()),
            Some("kept")
        );
        assert_eq!(map.get("ui.product.tab").and_then(|v| v.as_str()), Some("aetheris"));
        let bytes = fs::read(&yaml).unwrap();
        door.save_pin_bar_open(false).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_pin_bar_open(true).unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(door.pin_bar_open());
        assert!(door.product_tab_is_aetheris());
        let mut door = door;
        let bytes = fs::read(&yaml).unwrap();
        door.save_pin_bar_open(true).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_pin_bar_open(false).unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(!door.pin_bar_open());
        fs::write(&yaml, "ui.aetheris.pin.bar.open: TRUE\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(door.pin_bar_open());
        fs::write(&yaml, "ui.aetheris.pin.bar.open: true\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(door.pin_bar_open());
        fs::write(&yaml, "ui.aetheris.pin.bar.open: \" true \"\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(door.pin_bar_open());
        fs::write(&yaml, "ui.aetheris.pin.bar.open: false\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(!door.pin_bar_open());
        fs::write(&yaml, "ui.aetheris.pin.bar.open: nope\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(!door.pin_bar_open());
        fs::write(&yaml, "theme.extra: kept\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert!(!door.pin_bar_open());
        let mut memory = Door::memory_only();
        assert!(!memory.pin_bar_open());
        assert_eq!(memory.save_pin_bar_open(true), Err(DoorError::Write));
        assert!(!memory.pin_bar_open());
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_chooser_memory_stays_with_the_other_keys` test stores the chooser bounds and directory.
    /// A width of 0 or a bad width returns no bounds. A repeated save of the same bounds does not rewrite the file. A memory-only save returns [`DoorError::Write`].
    #[test]
    fn the_chooser_memory_stays_with_the_other_keys() {
        let dir = scratch("chooser");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.connection.password: kept\nui.aetheris.inspector.divider: 250\nui.chooser.width: 400\nui.chooser.height: 300\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.chooser_bounds(), Some((0, 0, 400, 300)));
        assert_eq!(door.chooser_directory(), "");
        door.save_chooser_bounds(0, 0, 400, 300).unwrap();
        let bytes = fs::read(&yaml).unwrap();
        door.save_chooser_bounds(0, 0, 400, 300).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_chooser_bounds(12, -4, 480, 320).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(map.get("ui.chooser.x").and_then(|v| v.as_str()), Some("12"));
        assert_eq!(map.get("ui.chooser.y").and_then(|v| v.as_str()), Some("-4"));
        assert_eq!(map.get("ui.chooser.width").and_then(|v| v.as_str()), Some("480"));
        assert_eq!(
            map.get("ui.chooser.height").and_then(|v| v.as_str()),
            Some("320")
        );
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(
            map.get("ui.connection.password").and_then(|v| v.as_str()),
            Some("kept")
        );
        assert!(map.get("ui.aetheris.inspector.divider").is_some());
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.chooser_bounds(), Some((12, -4, 480, 320)));
        assert_eq!(door.inspector_divider(), Some(250));
        fs::write(&yaml, "ui.chooser.width: 0\nui.chooser.height: 300\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.chooser_bounds(), None);
        fs::write(&yaml, "ui.chooser.width: nope\nui.chooser.height: 300\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.chooser_bounds(), None);
        fs::write(&yaml, "ui.chooser.height: 300\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.chooser_bounds(), None);
        let mut door = Door::open(&yaml, &legacy).unwrap();
        door.save_chooser_directory("").unwrap();
        assert_eq!(door.chooser_directory(), "");
        let folder = dir.join("papers");
        fs::create_dir_all(&folder).unwrap();
        let text = folder.to_str().unwrap();
        door.save_chooser_directory(text).unwrap();
        let bytes = fs::read(&yaml).unwrap();
        door.save_chooser_directory(text).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.chooser_directory(), text);
        assert_eq!(door.chooser_bounds(), None);
        let mut memory = Door::memory_only();
        assert_eq!(memory.chooser_bounds(), None);
        assert_eq!(memory.chooser_directory(), "");
        assert_eq!(memory.save_chooser_bounds(1, 2, 240, 180), Err(DoorError::Write));
        assert_eq!(memory.chooser_bounds(), None);
        assert_eq!(memory.save_chooser_directory(text), Err(DoorError::Write));
        assert_eq!(memory.chooser_directory(), "");
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_shell_font_and_frame_stay_with_the_other_keys` test stores the font size and the frame.
    /// A missing font reads as 14. A stored 99 reads as 36. The word `nope` reads as 14. A partial frame fills the missing size with 1024 by 968. A memory-only save returns [`DoorError::Write`].
    #[test]
    fn the_shell_font_and_frame_stay_with_the_other_keys() {
        let dir = scratch("shell-frame");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.connection.password: kept\nui.chooser.directory: C:/papers\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.font_size(), 14);
        assert_eq!(door.frame_bounds(), None);
        assert_eq!(door.frame_maximized_word(), None);
        door.save_font_size(8).unwrap();
        let bytes = fs::read(&yaml).unwrap();
        door.save_font_size(8).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_font_size(14).unwrap();
        door.save_frame(Some((48, 64, 860, 660)), true).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(map.get("ui.terminal.font.size").and_then(|v| v.as_str()), Some("14"));
        assert_eq!(map.get("ui.frame.x").and_then(|v| v.as_str()), Some("48"));
        assert_eq!(map.get("ui.frame.y").and_then(|v| v.as_str()), Some("64"));
        assert_eq!(map.get("ui.frame.width").and_then(|v| v.as_str()), Some("860"));
        assert_eq!(map.get("ui.frame.height").and_then(|v| v.as_str()), Some("660"));
        assert_eq!(map.get("ui.frame.maximized").and_then(|v| v.as_str()), Some("true"));
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(map.get("ui.connection.password").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(map.get("ui.chooser.directory").and_then(|v| v.as_str()), Some("C:/papers"));
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.font_size(), 14);
        assert_eq!(door.frame_bounds(), Some((48, 64, 860, 660)));
        assert_eq!(door.frame_maximized_word(), Some(true));
        fs::write(&yaml, "ui.terminal.font.size: 99\nui.frame.x: 1\nui.frame.y: 2\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.font_size(), 36);
        assert_eq!(door.frame_bounds(), Some((1, 2, 1024, 968)));
        fs::write(&yaml, "ui.terminal.font.size: nope\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.font_size(), 14);
        let mut memory = Door::memory_only();
        assert_eq!(memory.font_size(), 14);
        assert_eq!(memory.save_font_size(12), Err(DoorError::Write));
        assert_eq!(memory.font_size(), 14);
        assert_eq!(memory.save_frame(Some((1, 2, 400, 300)), false), Err(DoorError::Write));
        assert_eq!(memory.frame_bounds(), None);
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `the_exit_position_stays_with_the_other_keys` test stores the exit position.
    /// A missing pair reads as none. Saving 90 and 120 is read back. A file with only `ui.exit.x` reads as none. A memory-only save returns [`DoorError::Write`].
    #[test]
    fn the_exit_position_stays_with_the_other_keys() {
        let dir = scratch("exit-pos");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        fs::write(
            &yaml,
            "theme.extra: kept\nui.connection.password: kept\nui.frame.x: \"12\"\n",
        )
        .unwrap();
        let mut door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.exit_pos(), None);
        door.save_exit_pos(40, 80).unwrap();
        let bytes = fs::read(&yaml).unwrap();
        door.save_exit_pos(40, 80).unwrap();
        assert_eq!(fs::read(&yaml).unwrap(), bytes);
        door.save_exit_pos(90, 120).unwrap();
        let map = yaml_map(&fs::read_to_string(&yaml).unwrap());
        assert_eq!(map.get("ui.exit.x").and_then(|v| v.as_str()), Some("90"));
        assert_eq!(map.get("ui.exit.y").and_then(|v| v.as_str()), Some("120"));
        assert_eq!(map.get("theme.extra").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(map.get("ui.connection.password").and_then(|v| v.as_str()), Some("kept"));
        assert_eq!(map.get("ui.frame.x").and_then(|v| v.as_str()), Some("12"));
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.exit_pos(), Some((90, 120)));
        fs::write(&yaml, "ui.exit.x: 4\n").unwrap();
        let door = Door::open(&yaml, &legacy).unwrap();
        assert_eq!(door.exit_pos(), None);
        let mut memory = Door::memory_only();
        assert_eq!(memory.save_exit_pos(1, 2), Err(DoorError::Write));
        assert_eq!(memory.exit_pos(), None);
        let _ = fs::remove_dir_all(&dir);
    }

    /// The `a_tab_store_waits_for_the_lane` test stores the product tab through the door lane.
    /// A guard clears the hold and the UI flag when the test drops it.
    /// Open writes a fresh file. That text contains `ui.product.tab` and does not contain `ui.product.tab: graph`.
    /// The lane is held and the UI flag is set. Saving `graph` returns before the file bytes change.
    /// The door then reads `graph`. The file text is still the earlier text.
    /// Releasing the hold and flushing writes the word. The file then contains `ui.product.tab: graph`.
    /// A tab store on the UI thread returns before the file changes. The flush writes the word.
    /// The test opens no socket and no window.
    /// The UI flag is cleared and the scratch directory is removed. The test takes no argument and returns nothing.
    #[test]
    fn a_tab_store_waits_for_the_lane() {
        struct Guard;
        impl Drop for Guard {
            /// The `drop` method releases the lane hold for this test.
            /// It calls `hold_door_lane` with false and `lane::set_ui` with false.
            /// `self` is the guard. The scratch directory is left for the test. It returns nothing.
            fn drop(&mut self) {
                super::hold_door_lane(false);
                crate::lane::set_ui(false);
            }
        }
        let _guard = Guard;
        let dir = scratch("tab-lane");
        let yaml = dir.join("ssh-client.yaml");
        let legacy = dir.join("legacy.properties");
        let mut door = Door::open(&yaml, &legacy).unwrap();
        let before = fs::read_to_string(&yaml).unwrap();
        assert!(before.contains("ui.product.tab:"));
        assert!(!before.contains("ui.product.tab: graph"));
        super::hold_door_lane(true);
        crate::lane::set_ui(true);
        door.save_product_tab("graph").unwrap();
        assert_eq!(door.product_tab(), "graph");
        let mid = fs::read_to_string(&yaml).unwrap();
        assert_eq!(mid, before);
        super::hold_door_lane(false);
        super::flush_door_lane();
        let after = fs::read_to_string(&yaml).unwrap();
        assert!(after.contains("ui.product.tab: graph"));
        crate::lane::set_ui(false);
        let _ = fs::remove_dir_all(&dir);
    }
}
/*****************************************************************************************
 * End of Class: door.rs 122026
 ****************************************************************************************/

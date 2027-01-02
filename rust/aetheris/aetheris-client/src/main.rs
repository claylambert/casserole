// Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
// All rights reserved.
//
// Author: Clay Lambert
//
// Licensed under the MIT License.
// If you use or modify this source, you must include this copyright notice
// and the MIT License permission notice in all copies or substantial portions
// of the software, including modifications.

//! The `main` function starts the VT100 window for one Casserole session.
//!
//! The binary name is `aetheris-client`. The grid lives in the `aetheris-term` crate. The token ring reads `casserole.grok.context-windows`, `casserole.pool.context-window`, `spring.ai.llama-openapi.chat.options.num-ctx`, and `spring.ai.llama-openapi.alias` from `application.yaml`. The Grok windows and the pool window stay in that read. This crate does not open a socket to Ollama. This crate does not call the Grok API. On startup the binary writes `.aetheris.yaml` in the home directory when that file is absent. An existing file is left as it stands.
//!
//! @aa-sdd L37 rust-aetheris-client.draft.001.md
//! @author clayl (2026-10-23)

#![forbid(unsafe_code)]

/// The module encodes and decodes AMWP frames for the VT100 client.
mod amwp;
/// The module is the client window.
mod chrome;
/// The module names the paint thread.
mod lane;
/// The module writes the door and starts the session off the paint thread.
mod connect_lane;
/// The module keeps an undo stack in memory for one editor.
mod edit;
/// The module paints the composer token bar.
mod heatbar;
/// The module holds the llama-openapi seats. The paint stays in `chrome`.
mod llama;
/// The module paints one CommonMark reply as VT100 for the terminal grid.
mod markdown;
/// The module reads and writes the SSH client settings file.
mod door;
/// The module stores Model Config for one cell and the same dialog for the console.
mod model;
/// The module builds the mood invitation and chooses which turn carries it.
mod mood;
/// The module runs one SSH session.
mod session;
/// The module stores one local vault for one SSH user.
mod graph;
mod vault;
/// The module owns the vault runtime off the paint thread.
mod vault_lane;

/// The bytes are the home file written when `.aetheris.yaml` is absent.
/// `network.air-gap` is explicit `true`. The Java client writes these same bytes.
/// The text is not copied from a repository file or from an install folder.
const HOME_YAML: &str = "\
# Aetheris home configuration. The application writes this file when it is absent.\n\
aetheris:\n\
  ui:\n\
    title: Aetheris\n\
  vault:\n\
    mode: disk\n\
    path: ${user.home}/.aetheris/${user}/vault\n\
    pool-max: 4\n\
  # air-gap true refuses a cloud target. air-gap false allows that target.\n\
  network:\n\
    air-gap: true\n\
  amwp:\n\
    enabled: true\n\
  # line-cap is one ACP stdout line and one AMWP payload, in bytes. A missing key uses 8388608.\n\
  pool:\n\
    line-cap: 8388608\n\
  # mood-shape holds the shaper id. Empty means the Ollama model in use.\n\
  # burner-key allows a burner to hop to a cloud target. Missing or false denies.\n\
  notebook:\n\
    mood-shape: \"\"\n\
    burner-key: false\n\
";

/// The `ensure_home_yaml` function writes `.aetheris.yaml` in the home directory when that file is absent.
/// The home directory is `USERPROFILE` or else `HOME`. An existing file is left as it stands.
/// A file created by another start is left as it stands. A missing home directory returns without a write.
/// A write error prints `Unable to write` plus the path.
fn ensure_home_yaml() {
    let home = match std::env::var_os("USERPROFILE").or_else(|| std::env::var_os("HOME")) {
        Some(home) => home,
        None => return,
    };
    let path = std::path::PathBuf::from(home).join(".aetheris.yaml");
    if path.is_file() {
        return;
    }
    let mut file = match std::fs::OpenOptions::new()
        .write(true)
        .create_new(true)
        .open(&path)
    {
        Ok(file) => file,
        Err(err) if err.kind() == std::io::ErrorKind::AlreadyExists => return,
        Err(err) => {
            eprintln!("Unable to write {}: {err}", path.display());
            return;
        }
    };
    if let Err(err) = std::io::Write::write_all(&mut file, HOME_YAML.as_bytes()) {
        eprintln!("Unable to write {}: {err}", path.display());
    }
}

/// The `parse_line_cap` function reads `pool.line-cap` from one yaml text.
/// The count is bytes. A missing key, a value below 1, or a value that is not an integer returns [`amwp::MAX_PAYLOAD`].
/// A tab in the text returns that same default.
/// @aa-sdd L40 aetheris-plan-f-482.001.md FINESSE:f-482
fn parse_line_cap(text: &str) -> usize {
    if text.contains('\t') {
        return amwp::MAX_PAYLOAD;
    }
    let mut in_aetheris = false;
    let mut section = String::new();
    let mut cap = amwp::MAX_PAYLOAD;
    for line in text.lines() {
        let trimmed = line.trim();
        if trimmed.is_empty() || trimmed.starts_with('#') {
            continue;
        }
        let indent = line.len() - line.trim_start().len();
        if indent == 0 && trimmed.starts_with("aetheris:") {
            in_aetheris = true;
            section.clear();
            continue;
        }
        if indent == 0 {
            in_aetheris = false;
            section.clear();
            continue;
        }
        if !in_aetheris {
            continue;
        }
        if indent == 2 && trimmed.ends_with(':') && !trimmed.contains(' ') {
            section = trimmed[..trimmed.len() - 1].to_string();
            continue;
        }
        if indent < 4 || section != "pool" || !trimmed.starts_with("line-cap:") {
            continue;
        }
        let raw = trimmed["line-cap:".len()..].trim();
        let raw = raw
            .strip_prefix('"')
            .and_then(|body| body.strip_suffix('"'))
            .unwrap_or(raw);
        cap = match raw.parse::<usize>() {
            Ok(n) if n >= 1 => n,
            _ => amwp::MAX_PAYLOAD,
        };
    }
    cap
}

/// The `seat_line_cap` function reads the same three paths the Java loader uses and seats the AMWP cap.
/// The first path is the file after `--aetheris-yaml` when that argument is present and the file exists.
/// The second path is `aetheris.yaml` in the working directory.
/// The third path is `.aetheris.yaml` in `USERPROFILE` or else `HOME`.
/// A missing file keeps [`amwp::MAX_PAYLOAD`].
fn seat_line_cap() {
    let args: Vec<String> = std::env::args().collect();
    let mut chosen: Option<std::path::PathBuf> = None;
    for pair in args.windows(2) {
        if pair[0] == "--aetheris-yaml" {
            let path = std::path::PathBuf::from(&pair[1]);
            if path.is_file() {
                chosen = Some(path);
            }
            break;
        }
    }
    if chosen.is_none() {
        let cwd = std::path::PathBuf::from("aetheris.yaml");
        if cwd.is_file() {
            chosen = Some(cwd);
        }
    }
    if chosen.is_none() {
        if let Some(home) = std::env::var_os("USERPROFILE").or_else(|| std::env::var_os("HOME")) {
            let home = std::path::PathBuf::from(home).join(".aetheris.yaml");
            if home.is_file() {
                chosen = Some(home);
            }
        }
    }
    let Some(path) = chosen else {
        return;
    };
    let Ok(text) = std::fs::read_to_string(&path) else {
        return;
    };
    amwp::seat_payload_cap(parse_line_cap(&text));
}

/// The `main` function writes the home file when it is absent, seats the line cap, then opens the window by calling `chrome::run`.
fn main() {
    ensure_home_yaml();
    seat_line_cap();
    chrome::run();
}

#[cfg(test)]
mod line_cap_tests {
    use super::parse_line_cap;

    /// A file with no pool key keeps 8 mebibytes.
    #[test]
    fn a_missing_line_cap_stays_eight_mebibytes() {
        let text = "aetheris:\n  amwp:\n    enabled: true\n";
        assert_eq!(parse_line_cap(text), crate::amwp::MAX_PAYLOAD);
        assert_eq!(crate::amwp::MAX_PAYLOAD, 8 * 1024 * 1024);
    }

    /// The pool section stores the byte count.
    #[test]
    fn a_line_cap_in_the_pool_section_is_read() {
        let text = "aetheris:\n  pool:\n    line-cap: 4096\n";
        assert_eq!(parse_line_cap(text), 4096);
    }

    /// A bad token and a count below 1 keep 8 mebibytes.
    #[test]
    fn a_bad_line_cap_stays_eight_mebibytes() {
        assert_eq!(
            parse_line_cap("aetheris:\n  pool:\n    line-cap: nope\n"),
            crate::amwp::MAX_PAYLOAD
        );
        assert_eq!(
            parse_line_cap("aetheris:\n  pool:\n    line-cap: 0\n"),
            crate::amwp::MAX_PAYLOAD
        );
    }
}
/*****************************************************************************************
 * End of Class: main.rs 122026
 ****************************************************************************************/

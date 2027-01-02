# Crate aetheris-client

[Rust tree](../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/main.rs`

The `main` function starts the VT100 window for one Casserole session.

The binary name is `aetheris-client`. The grid lives in the `aetheris-term` crate. The token ring reads `casserole.grok.context-windows`, `casserole.pool.context-window`, `spring.ai.llama-openapi.chat.options.num-ctx`, and `spring.ai.llama-openapi.alias` from `application.yaml`. The Grok windows and the pool window stay in that read. This crate does not open a socket to Ollama. This crate does not call the Grok API. On startup the binary writes `.aetheris.yaml` in the home directory when that file is absent. An existing file is left as it stands.

| | |
| --- | --- |
| **Specification** | L37 rust-aetheris-client.draft.001.md |
| **Author** | clayl (2026-10-23) |

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| module | [`amwp`](amwp.md) | The module encodes and decodes AMWP frames for the VT100 client. |
| module | [`chrome`](chrome.md) | The module is the client window. |
| module | [`lane`](lane.md) | The module names the paint thread. |
| module | [`connect_lane`](connect_lane.md) | The module writes the door and starts the session off the paint thread. |
| module | [`edit`](edit.md) | The module keeps an undo stack in memory for one editor. |
| module | [`heatbar`](heatbar.md) | The module paints the composer token bar. |
| module | [`llama`](llama.md) | The module holds the llama-openapi seats. The paint stays in `chrome`. |
| module | [`markdown`](markdown.md) | The module paints one CommonMark reply as VT100 for the terminal grid. |
| module | [`door`](door.md) | The module reads and writes the SSH client settings file. |
| module | [`model`](model.md) | The module stores Model Config for one cell and the same dialog for the console. |
| module | [`mood`](mood.md) | The module builds the mood invitation and chooses which turn carries it. |
| module | [`session`](session.md) | The module runs one SSH session. |
| module | [`graph`](graph.md) | The module stores one local vault for one SSH user. |
| module | [`vault`](vault.md) |  |
| module | [`vault_lane`](vault_lane.md) | The module owns the vault runtime off the paint thread. |
| module | [`line_cap_tests`](line_cap_tests.md) |  |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`HOME_YAML`](#constant-home_yaml) | The bytes are the home file written when `.aetheris.yaml` is absent. |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`ensure_home_yaml`](#function-ensure_home_yaml) | The `ensure_home_yaml` function writes `.aetheris.yaml` in the home directory when that file is absent. |
| fn | [`parse_line_cap`](#function-parse_line_cap) | The `parse_line_cap` function reads `pool.line-cap` from one yaml text. |
| fn | [`seat_line_cap`](#function-seat_line_cap) | The `seat_line_cap` function reads the same three paths the Java loader uses and seats the AMWP cap. |
| fn | [`main`](#function-main) | The `main` function writes the home file when it is absent, seats the line cap, then opens the window by calling `chrome::run`. |

## Constant Detail

### HOME_YAML

<a id="constant-home_yaml"></a>

```rust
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
```

The bytes are the home file written when `.aetheris.yaml` is absent.
`network.air-gap` is explicit `true`. The Java client writes these same bytes.
The text is not copied from a repository file or from an install folder.

## Function Detail

### ensure_home_yaml

<a id="function-ensure_home_yaml"></a>

```rust
fn ensure_home_yaml()
```

The `ensure_home_yaml` function writes `.aetheris.yaml` in the home directory when that file is absent.
The home directory is `USERPROFILE` or else `HOME`. An existing file is left as it stands.
A file created by another start is left as it stands. A missing home directory returns without a write.
A write error prints `Unable to write` plus the path.

### parse_line_cap

<a id="function-parse_line_cap"></a>

```rust
fn parse_line_cap(text: &str) -> usize
```

The `parse_line_cap` function reads `pool.line-cap` from one yaml text.
The count is bytes. A missing key, a value below 1, or a value that is not an integer returns `amwp::MAX_PAYLOAD`.
A tab in the text returns that same default.

| | |
| --- | --- |
| **Specification** | L40 aetheris-plan-f-482.001.md FINESSE:f-482 |

### seat_line_cap

<a id="function-seat_line_cap"></a>

```rust
fn seat_line_cap()
```

The `seat_line_cap` function reads the same three paths the Java loader uses and seats the AMWP cap.
The first path is the file after `--aetheris-yaml` when that argument is present and the file exists.
The second path is `aetheris.yaml` in the working directory.
The third path is `.aetheris.yaml` in `USERPROFILE` or else `HOME`.
A missing file keeps `amwp::MAX_PAYLOAD`.

### main

<a id="function-main"></a>

```rust
fn main()
```

The `main` function writes the home file when it is absent, seats the line cap, then opens the window by calling `chrome::run`.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.

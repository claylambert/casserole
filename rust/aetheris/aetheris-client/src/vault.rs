// Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
// All rights reserved.
//
// Author: Clay Lambert
//
// Licensed under the MIT License.
// If you use or modify this source, you must include this copyright notice
// and the MIT License permission notice in all copies or substantial portions
// of the software, including modifications.

//! The module stores one local vault for one SSH user.
//!
//! Java `VaultStore` and `VaultSql` are the rule. The engine is embedded Turso. The file is `aetheris.db` beside the Java `vault` directory. This module does not open `vault.mv.db`. Cloud sync stays off. `push` stays off. `pull` stays off.
//!
//! @aa-sdd G-12 rust-aetheris-client.draft.001.md
//! @author clayl (2026-10-27)

use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicU64, Ordering};
use std::time::{SystemTime, UNIX_EPOCH};

use turso::Builder;

const DDL_WORKSPACE: &str = "CREATE TABLE IF NOT EXISTS workspace (\
     id VARCHAR(36) PRIMARY KEY,\
     username VARCHAR(128) NOT NULL,\
     name VARCHAR(256) NOT NULL,\
     created_ms BIGINT NOT NULL)";

const DDL_CANVAS: &str = "CREATE TABLE IF NOT EXISTS canvas (\
     id VARCHAR(36) PRIMARY KEY,\
     workspace_id VARCHAR(36) NOT NULL,\
     name VARCHAR(256) NOT NULL,\
     cell_order TEXT,\
     created_ms BIGINT NOT NULL)";

/// `DDL_CELL` creates the version-1 `cell` table when it is missing.
/// `group_id` and `execution_status` arrive in the version-2 step. They are not in this statement.
const DDL_CELL: &str = "CREATE TABLE IF NOT EXISTS cell (\
     id VARCHAR(36) PRIMARY KEY,\
     canvas_id VARCHAR(36) NOT NULL,\
     turn_index INT NOT NULL,\
     parent_cell_id VARCHAR(36),\
     branch_id VARCHAR(64) DEFAULT 'main',\
     column_position INT DEFAULT 0,\
     execution_target VARCHAR(256),\
     context_state VARCHAR(32) NOT NULL,\
     is_ephemeral INTEGER NOT NULL DEFAULT 0,\
     collapsed INTEGER NOT NULL DEFAULT 0,\
     head_lock INTEGER NOT NULL DEFAULT 0,\
     user_clob TEXT,\
     assistant_clob TEXT,\
     created_ms BIGINT NOT NULL)";

const DDL_TRACE: &str = "CREATE TABLE IF NOT EXISTS trace (\
     id VARCHAR(36) PRIMARY KEY,\
     cell_id VARCHAR(36) NOT NULL,\
     created_ms BIGINT NOT NULL,\
     body TEXT)";

const DDL_SCHEMA_VERSION: &str = "CREATE TABLE IF NOT EXISTS schema_version (\
     id INT PRIMARY KEY,\
     version INT NOT NULL)";

const PROBE_COLLAPSED: &str = "SELECT 1 FROM pragma_table_info('cell') WHERE name='collapsed'";
const ALTER_COLLAPSED: &str =
    "ALTER TABLE cell ADD COLUMN collapsed INTEGER NOT NULL DEFAULT 0";
const PROBE_HEAD_LOCK: &str = "SELECT 1 FROM pragma_table_info('cell') WHERE name='head_lock'";
const ALTER_HEAD_LOCK: &str =
    "ALTER TABLE cell ADD COLUMN head_lock INTEGER NOT NULL DEFAULT 0";
const SELECT_SCHEMA_VERSION: &str = "SELECT version FROM schema_version WHERE id=1";
const MERGE_SCHEMA_VERSION: &str = "INSERT INTO schema_version (id, version) VALUES (1, ?1) \
     ON CONFLICT(id) DO UPDATE SET version=excluded.version";
const PROBE_V2: &str = "SELECT group_id, execution_status FROM cell WHERE 1=0";
const ALTER_GROUP_ID: &str = "ALTER TABLE cell ADD COLUMN group_id VARCHAR(36)";
const ALTER_EXECUTION_STATUS: &str = "ALTER TABLE cell ADD COLUMN execution_status VARCHAR(32)";

const INSERT_WORKSPACE: &str =
    "INSERT INTO workspace (id, username, name, created_ms) VALUES (?1, ?2, ?3, ?4)";
const INSERT_CANVAS: &str = "INSERT INTO canvas (id, workspace_id, name, cell_order, created_ms) \
     VALUES (?1, ?2, ?3, ?4, ?5)";
const INSERT_CELL: &str = "INSERT INTO cell (id, canvas_id, turn_index, parent_cell_id, branch_id, \
     column_position, execution_target, context_state, is_ephemeral, collapsed, head_lock, user_clob, \
     assistant_clob, created_ms, group_id, execution_status) \
     VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15, ?16)";
const UPDATE_CELL: &str = "UPDATE cell SET turn_index=?1, context_state=?2, is_ephemeral=?3, \
     collapsed=?4, head_lock=?5, execution_target=?6, user_clob=?7, assistant_clob=?8, parent_cell_id=?9, \
     branch_id=?10, column_position=?11, group_id=?12, execution_status=?13 WHERE id=?14";
const UPDATE_CANVAS_ORDER: &str = "UPDATE canvas SET cell_order=?1 WHERE id=?2";
const DELETE_TRACE_FOR_CELL: &str = "DELETE FROM trace WHERE cell_id=?1";
const DELETE_CELL: &str = "DELETE FROM cell WHERE id=?1 AND canvas_id=?2";
const SELECT_WORKSPACE: &str =
    "SELECT id, username, name, created_ms FROM workspace WHERE username=?1 ORDER BY created_ms";
const SELECT_CANVAS: &str = "SELECT id, workspace_id, name, cell_order, created_ms FROM canvas \
     WHERE workspace_id=?1 ORDER BY created_ms";
const SELECT_CELLS_V2: &str = "SELECT id, canvas_id, turn_index, parent_cell_id, branch_id, \
     column_position, execution_target, context_state, is_ephemeral, collapsed, head_lock, user_clob, \
     assistant_clob, created_ms, group_id, execution_status FROM cell WHERE canvas_id=?1 \
     ORDER BY turn_index";
const SEARCH_CELLS: &str = "SELECT id FROM cell WHERE canvas_id=?1 AND (user_clob LIKE ?2 \
     ESCAPE '\\' OR assistant_clob LIKE ?3 ESCAPE '\\')";

/// The names a deck sync disabled, and the cell ids that sync removed.
#[derive(Clone, Debug, Default, PartialEq, Eq)]
pub(crate) struct DeckSync {
    pub disabled: Vec<String>,
    pub removed: Vec<String>,
}

/// @aa-sdd PK-1181 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
/// The [`CellRow`] struct is one canvas cell.
/// An ephemeral cell stores the row and writes both text payloads as null. `state` is the context word. `readable` is true when that word is a known token. `user_text` and `assistant_text` are empty when the row is ephemeral.
#[derive(Clone, Debug, PartialEq, Eq)]
pub(crate) struct CellRow {
    pub id: String,
    pub canvas_id: String,
    pub turn_index: i32,
    pub parent_cell_id: String,
    pub branch_id: String,
    pub column_position: i32,
    pub execution_target: String,
    pub state: String,
    pub collapsed: bool,
    pub head_lock: bool,
    pub ephemeral: bool,
    pub readable: bool,
    pub group_id: String,
    pub execution_status: String,
    pub user_text: String,
    pub assistant_text: String,
    pub created_ms: i64,
}

/// @aa-sdd L37 rust-aetheris-client.draft.001.md
/// The [`CanvasRow`] struct is one canvas and the cells that belong to it.
/// `cell_order` is the comma-separated id list, split and trimmed. `cells` is filled after the canvas row is read.
#[derive(Clone, Debug, PartialEq, Eq)]
pub(crate) struct CanvasRow {
    pub id: String,
    pub workspace_id: String,
    pub name: String,
    pub cell_order: Vec<String>,
    pub created_ms: i64,
    pub cells: Vec<CellRow>,
}

/// @aa-sdd PK-1182 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
/// The [`Vault`] struct is the open file for one sanitized SSH user.
/// The connection stays until this value drops. `_db` is held so the file stays open until that drop.
pub(crate) struct Vault {
    conn: turso::Connection,
    /// The `_db` field is held so the file stays open until this vault drops.
    /// The connection used for queries is `conn`.
    _db: turso::Database,
    username: String,
}

impl CellRow {
    /// The `included` method returns an empty included cell.
    /// The id is new. The branch is `main`. The state is `INCLUDED`. The turn index is `turn`. The canvas id is `canvas_id`.
    pub(crate) fn included(canvas_id: &str, turn: i32) -> Self {
        Self {
            id: mint_id(),
            canvas_id: canvas_id.to_string(),
            turn_index: turn,
            parent_cell_id: String::new(),
            branch_id: "main".to_string(),
            column_position: 0,
            execution_target: String::new(),
            state: "INCLUDED".to_string(),
            collapsed: false,
            head_lock: false,
            ephemeral: false,
            readable: true,
            group_id: String::new(),
            execution_status: String::new(),
            user_text: String::new(),
            assistant_text: String::new(),
            created_ms: now_ms(),
        }
    }
}

/// The `sanitize_user` function returns a path-safe folder name.
/// Empty text becomes `anon`. `.` becomes `anon`. `..` becomes `anon`. Any character other than an ASCII letter, a digit, `.`, `_`, or `-` makes the whole name `anon`. Any other text is kept.
pub(crate) fn sanitize_user(raw: &str) -> String {
    if raw.is_empty() || raw == "." || raw == ".." {
        return "anon".to_string();
    }
    let ok = raw.chars().all(|ch| {
        ch.is_ascii_alphanumeric() || ch == '.' || ch == '_' || ch == '-'
    });
    if ok { raw.to_string() } else { "anon".to_string() }
}

/// The `vault_file` function returns `home/.aetheris/{user}/aetheris.db`.
/// The user folder is `sanitize_user` of `username`. The Java H2 file stays in `vault/`.
pub(crate) fn vault_file(home: &Path, username: &str) -> PathBuf {
    home.join(".aetheris")
        .join(sanitize_user(username))
        .join("aetheris.db")
}

impl Vault {
    // @aa-sdd PK-601 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-602 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-603 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-604 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-605 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-606 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-607 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-608 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-609 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-610 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-744 docs/specs/common/stages.spec.md
    // @aa-sdd PK-746 docs/specs/common/stages.spec.md
    // @aa-sdd PK-611 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-753 docs/specs/common/stages.spec.md
    // @aa-sdd PK-612 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-613 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-898 docs/specs/common/stages.spec.md
    // @aa-sdd PK-1342 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-614 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-615 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-1349 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-647 docs/specs/common/formal-plan.spec.md
    // @aa-sdd PK-1164 docs/specs/java/org/aetheris/swing/swing.spec.md
    // @aa-sdd PK-651 docs/specs/common/formal-plan.spec.md
    // @aa-sdd PK-616 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-617 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-618 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-1365 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-1366 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-619 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-620 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-832 docs/specs/common/rust.spec.md
    // @aa-sdd PK-993 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-601 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-602 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-603 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-604 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-605 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-606 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-607 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-608 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-609 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-610 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-744 docs/specs/common/stages.spec.md
    // @aa-sdd PK-746 docs/specs/common/stages.spec.md
    // @aa-sdd PK-611 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-753 docs/specs/common/stages.spec.md
    // @aa-sdd PK-612 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-613 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-898 docs/specs/common/stages.spec.md
    // @aa-sdd PK-1342 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-614 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-615 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-1349 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-647 docs/specs/common/formal-plan.spec.md
    // @aa-sdd PK-1164 docs/specs/java/org/aetheris/swing/swing.spec.md
    // @aa-sdd PK-651 docs/specs/common/formal-plan.spec.md
    // @aa-sdd PK-616 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-617 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-618 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-1365 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-1366 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-619 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-620 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-832 docs/specs/common/rust.spec.md
    // @aa-sdd PK-993 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-601 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-602 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-603 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    // @aa-sdd PK-604 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    /// The `open` method opens one local file and applies the translated DDL.
    /// Sync stays off. A parent directory is created when the path is not `:memory:`. A path that is not UTF-8 returns an error. The stored user name is sanitized.
    /// @aa-sdd PK-1294 docs/specs/rust/aetheris/aetheris-client/src/vault.spec.md
    pub(crate) async fn open(path: &Path, username: &str) -> Result<Self, String> {
        if path != Path::new(":memory:") {
            if let Some(parent) = path.parent() {
                if !parent.as_os_str().is_empty() {
                    std::fs::create_dir_all(parent).map_err(|err| err.to_string())?;
                }
            }
        }
        let text = path.to_str().ok_or("vault path is not utf-8")?;
        let db = Builder::new_local(text)
            .build()
            .await
            .map_err(|err| err.to_string())?;
        let conn = db.connect().map_err(|err| err.to_string())?;
        let vault = Self {
            conn,
            _db: db,
            username: sanitize_user(username),
        };
        vault.migrate().await?;
        Ok(vault)
    }

    /// The `username` method returns the sanitized user name.
    /// That is the name stored when the vault was opened.
    pub(crate) fn username(&self) -> &str {
        &self.username
    }

    /// The `load_or_create` method loads the canvases for this user.
    /// An empty file gains one workspace named `default` and one canvas named `Canvas 1`. That canvas starts with one included cell. The cell id is the canvas order.
    pub(crate) async fn load_or_create(&self) -> Result<Vec<CanvasRow>, String> {
        let existing = self.load().await?;
        if !existing.is_empty() {
            return Ok(existing);
        }
        let now = now_ms();
        let workspace_id = mint_id();
        let canvas_id = mint_id();
        let cell = CellRow::included(&canvas_id, 1);
        self.exec(
            INSERT_WORKSPACE,
            turso::params![
                workspace_id.clone(),
                self.username.clone(),
                "default".to_string(),
                now
            ],
        )
        .await?;
        self.exec(
            INSERT_CANVAS,
            turso::params![
                canvas_id,
                workspace_id,
                "Canvas 1".to_string(),
                cell.id.clone(),
                now
            ],
        )
        .await?;
        self.insert_cell(&cell).await?;
        self.load().await
    }

    /// The `load` method reads the first workspace for this user, then its canvases, oldest first.
    /// No workspace returns an empty list. A stored `RUNNING` status is written back as `INTERRUPTED`.
    pub(crate) async fn load(&self) -> Result<Vec<CanvasRow>, String> {
        let mut rows = self
            .conn
            .query(
                SELECT_WORKSPACE,
                turso::params![self.username.clone()],
            )
            .await
            .map_err(|err| err.to_string())?;
        let Some(row) = rows.next().await.map_err(|err| err.to_string())? else {
            return Ok(Vec::new());
        };
        let workspace_id = text_col(&row, 0)?;
        drop(rows);

        let mut canvases = Vec::new();
        let mut rows = self
            .conn
            .query(SELECT_CANVAS, turso::params![workspace_id.clone()])
            .await
            .map_err(|err| err.to_string())?;
        while let Some(row) = rows.next().await.map_err(|err| err.to_string())? {
            canvases.push(CanvasRow {
                id: text_col(&row, 0)?,
                workspace_id: workspace_id.clone(),
                name: text_col(&row, 2)?,
                cell_order: parse_order(&text_col(&row, 3)?),
                created_ms: i64_col(&row, 4)?,
                cells: Vec::new(),
            });
        }
        drop(rows);

        for canvas in &mut canvases {
            canvas.cells = self.load_cells(&canvas.id).await?;
        }
        for canvas in &mut canvases {
            for cell in &mut canvas.cells {
                if cell.execution_status == "RUNNING" {
                    cell.execution_status = "INTERRUPTED".to_string();
                    let stored = cell.clone();
                    self.save_cell(&stored).await?;
                }
            }
        }
        Ok(canvases)
    }

    /// The `save_cell` method updates the row.
    /// A missing id is inserted. An ephemeral cell writes both payloads as null. Empty parent, target, group, and status texts are stored as null.
    pub(crate) async fn save_cell(&self, cell: &CellRow) -> Result<(), String> {
        let n = self
            .exec(
                UPDATE_CELL,
                turso::params![
                    cell.turn_index as i64,
                    cell.state.clone(),
                    flag(cell.ephemeral),
                    flag(cell.collapsed),
                    flag(cell.head_lock),
                    empty_to_null(&cell.execution_target),
                    payload(&cell.user_text, cell.ephemeral),
                    payload(&cell.assistant_text, cell.ephemeral),
                    empty_to_null(&cell.parent_cell_id),
                    cell.branch_id.clone(),
                    cell.column_position as i64,
                    empty_to_null(&cell.group_id),
                    empty_to_null(&cell.execution_status),
                    cell.id.clone(),
                ],
            )
            .await?;
        if n == 0 {
            self.insert_cell(cell).await?;
        }
        Ok(())
    }

    /// The `sync_deck` method writes the cells of one canvas.
    /// A cell that left is removed, and its traces go with it. The intents that cell fed are marked disabled, and those feed rows go.
    /// A missing intent writes no act. A second cell that still feeds the same intent does not keep it enabled.
    /// Turn indexes start at 1 in this order. Parent pointers stay as given. An id in `hold` stays. Another canvas stays.
    /// The reads and the writes share one transaction. A failure rolls that transaction back.
    // @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
    pub(crate) async fn sync_deck(
        &self,
        canvas_id: &str,
        cells: &[CellRow],
        hold: &[String],
    ) -> Result<DeckSync, String> {
        self.exec("BEGIN IMMEDIATE", ()).await?;
        match self.sync_deck_locked(canvas_id, cells, hold).await {
            Ok(note) => match self.exec("COMMIT", ()).await {
                Ok(_) => Ok(note),
                Err(err) => {
                    let _ = self.exec("ROLLBACK", ()).await;
                    Err(err)
                }
            },
            Err(err) => {
                let _ = self.exec("ROLLBACK", ()).await;
                Err(err)
            }
        }
    }

    /// The `sync_deck_locked` method writes one deck inside the caller's transaction.
    /// A cell that left yields its feed names. Each new name is marked disabled when the node exists and the act is not already stored.
    /// The feed rows for that cell are deleted, then the traces, then the cell. Remaining cells are saved in order. The order row is saved.
    async fn sync_deck_locked(
        &self,
        canvas_id: &str,
        cells: &[CellRow],
        hold: &[String],
    ) -> Result<DeckSync, String> {
        let existing = self.load_cells(canvas_id).await?;
        let mut disabled = Vec::new();
        let mut removed = Vec::new();
        for old in &existing {
            let kept = cells.iter().any(|cell| cell.id == old.id)
                || hold.iter().any(|id| id == &old.id);
            if kept {
                continue;
            }
            let names = self.feed_names(&old.id).await?;
            for name in names {
                if disabled.iter().any(|held| held == &name) {
                    continue;
                }
                if self.mark_disabled(canvas_id, &name).await? {
                    disabled.push(name);
                }
            }
            self.exec(
                "DELETE FROM graph_cell_feed WHERE cell_id=?1",
                turso::params![old.id.clone()],
            )
            .await?;
            self.exec(DELETE_TRACE_FOR_CELL, turso::params![old.id.clone()])
                .await?;
            self.exec(
                DELETE_CELL,
                turso::params![old.id.clone(), canvas_id.to_string()],
            )
            .await?;
            removed.push(old.id.clone());
        }
        let mut order = Vec::new();
        for (index, cell) in cells.iter().enumerate() {
            let mut stored = cell.clone();
            stored.canvas_id = canvas_id.to_string();
            stored.turn_index = (index as i32) + 1;
            self.save_cell(&stored).await?;
            order.push(stored.id);
        }
        self.save_order(canvas_id, &order).await?;
        Ok(DeckSync { disabled, removed })
    }

    /// The `feed_names` method returns the distinct intent names anchored to `cell_id`.
    /// An empty id returns an empty list. An empty name is skipped. A repeated name is kept once.
    async fn feed_names(&self, cell_id: &str) -> Result<Vec<String>, String> {
        if cell_id.is_empty() {
            return Ok(Vec::new());
        }
        let mut rows = self
            .conn
            .query(
                "SELECT node_name FROM graph_cell_feed WHERE cell_id=?1",
                turso::params![cell_id.to_string()],
            )
            .await
            .map_err(|err| err.to_string())?;
        let mut names = Vec::new();
        while let Some(row) = rows.next().await.map_err(|err| err.to_string())? {
            let name = text_col(&row, 0).unwrap_or_default();
            if name.is_empty() || names.iter().any(|held| held == &name) {
                continue;
            }
            names.push(name);
        }
        Ok(names)
    }

    /// The `mark_disabled` method stores the disabled act for `name` when that node exists.
    /// An empty name returns false. A missing node returns false and writes nothing.
    /// An act that is already stored stays one row. The method returns true when the node exists.
    async fn mark_disabled(&self, canvas_id: &str, name: &str) -> Result<bool, String> {
        if canvas_id.is_empty() || name.is_empty() {
            return Ok(false);
        }
        let mut nodes = self
            .conn
            .query(
                "SELECT name FROM graph_node WHERE canvas_id=?1 AND name=?2",
                turso::params![canvas_id.to_string(), name.to_string()],
            )
            .await
            .map_err(|err| err.to_string())?;
        let held = nodes.next().await.map_err(|err| err.to_string())?.is_some();
        drop(nodes);
        if !held {
            return Ok(false);
        }
        let mut acts = self
            .conn
            .query(
                "SELECT act FROM graph_act WHERE canvas_id=?1 AND act=?2 AND node_name=?3 AND word=?4 AND other_word=?5",
                turso::params![
                    canvas_id.to_string(),
                    "disabled".to_string(),
                    name.to_string(),
                    String::new(),
                    String::new()
                ],
            )
            .await
            .map_err(|err| err.to_string())?;
        let stored = acts.next().await.map_err(|err| err.to_string())?.is_some();
        drop(acts);
        if !stored {
            self.insert_act(canvas_id, "disabled", name).await?;
        }
        Ok(true)
    }

    /// The `save_order` method stores the cell order as comma-joined ids.
    /// An empty list stores an empty order.
    pub(crate) async fn save_order(&self, canvas_id: &str, order: &[String]) -> Result<(), String> {
        self.exec(
            UPDATE_CANVAS_ORDER,
            turso::params![join_order(order), canvas_id.to_string()],
        )
        .await?;
        Ok(())
    }

    /// The `search` method returns cell ids whose prompt or reply contains `needle`.
    /// The match is limited to one canvas. An empty canvas id returns no rows. An empty needle returns no rows. Typed `%` and `_` stay literals.
    pub(crate) async fn search(&self, canvas_id: &str, needle: &str) -> Result<Vec<String>, String> {
        if canvas_id.is_empty() || needle.is_empty() {
            return Ok(Vec::new());
        }
        let like = like_contains(needle);
        let mut rows = self
            .conn
            .query(
                SEARCH_CELLS,
                turso::params![canvas_id.to_string(), like.clone(), like],
            )
            .await
            .map_err(|err| err.to_string())?;
        let mut ids = Vec::new();
        while let Some(row) = rows.next().await.map_err(|err| err.to_string())? {
            ids.push(text_col(&row, 0)?);
        }
        Ok(ids)
    }

    /// The `migrate` method creates the tables and applies the later columns.
    /// The workspace, canvas, cell, and trace tables are created if missing. The collapsed column, the head-lock column, and schema version 2 follow.
    async fn migrate(&self) -> Result<(), String> {
        self.exec(DDL_WORKSPACE, ()).await?;
        self.exec(DDL_CANVAS, ()).await?;
        self.exec(DDL_CELL, ()).await?;
        self.exec(DDL_TRACE, ()).await?;
        self.ensure_collapsed().await?;
        self.ensure_head_lock().await?;
        self.ensure_schema_version().await?;
        Ok(())
    }

    /// The `ensure_collapsed` method adds `collapsed` when that column is missing.
    /// A column that is already present is left alone. The added column is an integer with default 0.
    async fn ensure_collapsed(&self) -> Result<(), String> {
        let mut rows = self
            .conn
            .query(PROBE_COLLAPSED, ())
            .await
            .map_err(|err| err.to_string())?;
        let present = rows.next().await.map_err(|err| err.to_string())?.is_some();
        drop(rows);
        if !present {
            self.exec(ALTER_COLLAPSED, ()).await?;
        }
        Ok(())
    }

    /// The `ensure_head_lock` method adds `head_lock` when that column is missing.
    /// A column that is already present is left alone. The added column is an integer with default 0.
    async fn ensure_head_lock(&self) -> Result<(), String> {
        let mut rows = self
            .conn
            .query(PROBE_HEAD_LOCK, ())
            .await
            .map_err(|err| err.to_string())?;
        let present = rows.next().await.map_err(|err| err.to_string())?.is_some();
        drop(rows);
        if !present {
            self.exec(ALTER_HEAD_LOCK, ()).await?;
        }
        Ok(())
    }

    /// The `ensure_schema_version` method moves the file to schema version 2.
    /// A version under 2, or missing version-2 columns, adds `group_id` and `execution_status`. Those adds ignore an error from a column that already exists. Columns still missing after that return an error. Success stores version 2.
    async fn ensure_schema_version(&self) -> Result<(), String> {
        self.exec(DDL_SCHEMA_VERSION, ()).await?;
        let version = self.schema_version().await?;
        if version < 2 || !self.v2_columns_present().await {
            self.add_column_quiet(ALTER_GROUP_ID).await;
            self.add_column_quiet(ALTER_EXECUTION_STATUS).await;
            if !self.v2_columns_present().await {
                return Err("vault version 2 columns are missing".to_string());
            }
            self.exec(MERGE_SCHEMA_VERSION, turso::params![2i64]).await?;
        }
        let version = self.schema_version().await?;
        if version >= 2 {
            for sql in crate::graph::store::ddl() {
                self.exec(sql, ()).await?;
            }
            if version < crate::graph::store::SCHEMA_STAMP {
                self.exec(
                    MERGE_SCHEMA_VERSION,
                    turso::params![crate::graph::store::SCHEMA_STAMP],
                )
                .await?;
            }
        }
        Ok(())
    }

    /// The `schema_version` method reads the stored version.
    /// No row returns 0.
    async fn schema_version(&self) -> Result<i64, String> {
        let mut rows = self
            .conn
            .query(SELECT_SCHEMA_VERSION, ())
            .await
            .map_err(|err| err.to_string())?;
        let Some(row) = rows.next().await.map_err(|err| err.to_string())? else {
            return Ok(0);
        };
        i64_col(&row, 0)
    }

    /// The `v2_columns_present` method reports whether `group_id` and `execution_status` can be selected.
    /// A failed probe returns false.
    async fn v2_columns_present(&self) -> bool {
        self.conn.query(PROBE_V2, ()).await.is_ok()
    }

    /// The `add_column_quiet` method runs `sql` and ignores the result.
    /// A duplicate column is not reported to the caller.
    async fn add_column_quiet(&self, sql: &str) {
        let _ = self.exec(sql, ()).await;
    }

    /// The `load_cells` method reads the cells of one canvas.
    /// The order is `turn_index`. Each row is parsed by `cell_from_row`.
    async fn load_cells(&self, canvas_id: &str) -> Result<Vec<CellRow>, String> {
        let mut rows = self
            .conn
            .query(SELECT_CELLS_V2, turso::params![canvas_id.to_string()])
            .await
            .map_err(|err| err.to_string())?;
        let mut cells = Vec::new();
        while let Some(row) = rows.next().await.map_err(|err| err.to_string())? {
            cells.push(cell_from_row(&row)?);
        }
        Ok(cells)
    }

    /// The `insert_cell` method inserts one cell row.
    /// An ephemeral cell writes both payloads as null. Empty optional texts are stored as null.
    async fn insert_cell(&self, cell: &CellRow) -> Result<(), String> {
        self.exec(
            INSERT_CELL,
            turso::params![
                cell.id.clone(),
                cell.canvas_id.clone(),
                cell.turn_index as i64,
                empty_to_null(&cell.parent_cell_id),
                cell.branch_id.clone(),
                cell.column_position as i64,
                empty_to_null(&cell.execution_target),
                cell.state.clone(),
                flag(cell.ephemeral),
                flag(cell.collapsed),
                flag(cell.head_lock),
                payload(&cell.user_text, cell.ephemeral),
                payload(&cell.assistant_text, cell.ephemeral),
                cell.created_ms,
                empty_to_null(&cell.group_id),
                empty_to_null(&cell.execution_status),
            ],
        )
        .await?;
        Ok(())
    }

    /// The `save_graph` method writes the graph for one canvas.
    /// `canvas_id` names the canvas. `model` is the picture. `layout` names the seat rows. `seats` are name, x, and y.
    /// A length fault or a mark fault returns before any delete and before a seat write. The file stays.
    /// It calls `same_stored_picture` after that check. A picture that still matches the stored nodes writes seats only.
    /// A painted color still matches. Word order and edge order still match.
    /// That path calls `keep_seats` and discards its result, then returns `Ok`.
    /// That seat write is what a later open reads.
    /// That fault leaves the picture. Cell rows stay on this path.
    /// A picture that does not match runs `BEGIN IMMEDIATE` and then `insert_graph`.
    /// Children are deleted before the nodes.
    /// A successful insert commits and returns `Ok`. A commit error rolls the transaction back and returns that error.
    /// A structural save rolls the transaction back. An insert error does that and returns the insert error.
    pub(crate) async fn save_graph(
        &self,
        canvas_id: &str,
        model: &crate::graph::model::GraphModel,
        layout: &str,
        seats: &[(String, i32, i32)],
    ) -> Result<(), String> {
        // @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
        graph_lengths(canvas_id, model)?;
        if self.same_stored_picture(canvas_id, model).await {
            let _ = self.keep_seats(canvas_id, layout, seats).await;
            return Ok(());
        }
        self.exec("BEGIN IMMEDIATE", ()).await?;
        match self.insert_graph(canvas_id, model, layout, seats).await {
            Ok(()) => match self.exec("COMMIT", ()).await {
                Ok(_) => Ok(()),
                Err(err) => {
                    let _ = self.exec("ROLLBACK", ()).await;
                    Err(err)
                }
            },
            Err(err) => {
                let _ = self.exec("ROLLBACK", ()).await;
                Err(err)
            }
        }
    }

    /// The `keep_seats` method replaces the seats of one layout.
    /// `canvas_id` is the canvas. `layout` is the layout name. `seats` are name, x, and y.
    /// Replace the seats of one layout. A length fault returns before the delete.
    /// An empty `canvas_id`, a `canvas_id` longer than 36, an empty `layout`, or a `layout` longer than 16 returns `length`.
    /// A name in `seats` longer than 64 returns `length`. Those returns do not start a transaction and do not delete.
    /// Otherwise it runs `BEGIN IMMEDIATE` and calls `write_kept_seats`.
    /// A success commits and returns `Ok`. A failure rolls the transaction back. The caller leaves the picture.
    /// This method does not write nodes. A commit error returns that error after the rollback.
    pub(crate) async fn keep_seats(
        &self,
        canvas_id: &str,
        layout: &str,
        seats: &[(String, i32, i32)],
    ) -> Result<(), String> {
        if canvas_id.is_empty() || canvas_id.len() > 36 || layout.is_empty() || layout.len() > 16 {
            return Err("length".to_string());
        }
        for (name, _, _) in seats {
            if name.len() > 64 {
                return Err("length".to_string());
            }
        }
        self.exec("BEGIN IMMEDIATE", ()).await?;
        match self.write_kept_seats(canvas_id, layout, seats).await {
            Ok(()) => match self.exec("COMMIT", ()).await {
                Ok(_) => Ok(()),
                Err(err) => {
                    let _ = self.exec("ROLLBACK", ()).await;
                    Err(err)
                }
            },
            Err(err) => {
                let _ = self.exec("ROLLBACK", ()).await;
                Err(err)
            }
        }
    }

    /// The `write_kept_seats` method writes one layout's seats.
    /// One layout's seats. The same layout under another case is the same layout.
    /// `canvas_id` and `layout` select the rows. `seats` are the replacements. The caller owns the transaction.
    /// It deletes `graph_seat` rows for that canvas whose layout matches `layout` without ASCII case.
    /// An empty name is skipped. A repeated name replaces x and y on the row already folded. A new name is appended.
    /// Each folded row is inserted with the canvas, `layout` as given, the name, x, and y.
    /// Other layouts stay. Node rows stay. `Ok` is every insert. A driver error returns that string.
    async fn write_kept_seats(
        &self,
        canvas_id: &str,
        layout: &str,
        seats: &[(String, i32, i32)],
    ) -> Result<(), String> {
        self.exec(
            "DELETE FROM graph_seat WHERE canvas_id=?1 AND LOWER(layout)=LOWER(?2)",
            turso::params![canvas_id.to_string(), layout.to_string()],
        )
        .await?;
        let mut folded: Vec<(String, i32, i32)> = Vec::new();
        for (name, x, y) in seats {
            if name.is_empty() {
                continue;
            }
            if let Some(found) = folded.iter_mut().find(|row| row.0 == *name) {
                found.1 = *x;
                found.2 = *y;
            } else {
                folded.push((name.clone(), *x, *y));
            }
        }
        for (name, x, y) in folded {
            self.exec(
                "INSERT INTO graph_seat (canvas_id, layout, node_name, x, y) VALUES (?1, ?2, ?3, ?4, ?5)",
                turso::params![canvas_id.to_string(), layout.to_string(), name, x as i64, y as i64],
            )
            .await?;
        }
        Ok(())
    }

    /// The `insert_graph` method inserts one canvas graph.
    /// Insert one canvas graph. The caller owns the transaction.
    /// `canvas_id` names the canvas. `model` is the picture. `layout` is the layout being written. `seats` are name, x, and y.
    /// Seats for the layout being written come from `seats`. The other layouts stay.
    /// It reads `layout_seats` first, then calls `clear_graph`.
    /// Each intent id is inserted into `graph_node` with its mark, quiet flag, excluded flag, and color. An empty color is stored as null.
    /// A pin, a reject, or a disabled intent also calls `insert_act` with that act name.
    /// Each referent row is inserted, then each of its surface words.
    /// Each held edge whose ends are both intents is written. The first pair of from-name and relation inserts `graph_relation` with a null ink.
    /// A repeated from-name and relation does not insert that row again. Every end inserts `graph_relation_end`. An edge with a missing end is skipped.
    /// Evidence rows and carry rows are inserted. Cell rows are not deleted by this method.
    /// Each seat with a non-empty name is inserted for `layout`. An empty name is skipped.
    /// A prior seat is inserted again when its layout name differs from `layout` without ASCII case and `seat_still_shown` is true.
    /// A prior seat of this layout, or a name no longer shown, is not put back. `Ok` means those inserts finished.
    async fn insert_graph(
        &self,
        canvas_id: &str,
        model: &crate::graph::model::GraphModel,
        layout: &str,
        seats: &[(String, i32, i32)],
    ) -> Result<(), String> {
        let prior = self.layout_seats(canvas_id).await?;
        self.clear_graph(canvas_id).await?;
        for name in model.intent_ids() {
            self.exec(
                "INSERT INTO graph_node (canvas_id, name, mark, quiet, excluded, color) VALUES (?1, ?2, ?3, ?4, ?5, ?6)",
                turso::params![
                    canvas_id.to_string(),
                    name.clone(),
                    model.mark(&name).to_string(),
                    flag(model.quiet(&name)),
                    flag(model.excluded(&name)),
                    empty_to_null(model.color(&name).unwrap_or("")),
                ],
            )
            .await?;
            if model.pinned(&name) {
                self.insert_act(canvas_id, "pin", &name).await?;
            }
            if model.rejected(&name) {
                self.insert_act(canvas_id, "reject", &name).await?;
            }
            if model.disabled(&name) {
                self.insert_act(canvas_id, "disabled", &name).await?;
            }
        }
        for (id, intent, surfaces) in model.referent_rows() {
            self.exec(
                "INSERT INTO graph_referent (canvas_id, referent_id, node_name) VALUES (?1, ?2, ?3)",
                turso::params![canvas_id.to_string(), id.clone(), intent],
            )
            .await?;
            for word in surfaces {
                self.exec(
                    "INSERT INTO graph_word (canvas_id, referent_id, word) VALUES (?1, ?2, ?3)",
                    turso::params![canvas_id.to_string(), id.clone(), word],
                )
                .await?;
            }
        }
        let mut seen_relation = Vec::new();
        for (from, relation, to) in model.held_edges() {
            if !model.has_intent(&from) || !model.has_intent(&to) {
                continue;
            }
            let key = format!("{from}\n{relation}");
            if !seen_relation.iter().any(|held| held == &key) {
                self.exec(
                    "INSERT INTO graph_relation (canvas_id, from_name, relation, set_ink) VALUES (?1, ?2, ?3, ?4)",
                    turso::params![canvas_id.to_string(), from.clone(), relation.clone(), None::<String>],
                )
                .await?;
                seen_relation.push(key);
            }
            self.exec(
                "INSERT INTO graph_relation_end (canvas_id, from_name, relation, to_name) VALUES (?1, ?2, ?3, ?4)",
                turso::params![canvas_id.to_string(), from, relation, to],
            )
            .await?;
        }
        for (intent, card, word) in model.evidence_rows() {
            self.exec(
                "INSERT INTO graph_evidence (canvas_id, node_name, cell_id, word) VALUES (?1, ?2, ?3, ?4)",
                turso::params![canvas_id.to_string(), intent, card, word],
            )
            .await?;
        }
        for (intent, card) in model.carry_rows() {
            self.exec(
                "INSERT INTO graph_cell_feed (cell_id, node_name, canvas_id) VALUES (?1, ?2, ?3)",
                turso::params![card, intent, canvas_id.to_string()],
            )
            .await?;
        }
        for (name, x, y) in seats {
            if name.is_empty() {
                continue;
            }
            self.exec(
                "INSERT INTO graph_seat (canvas_id, layout, node_name, x, y) VALUES (?1, ?2, ?3, ?4, ?5)",
                turso::params![canvas_id.to_string(), layout.to_string(), name.clone(), *x as i64, *y as i64],
            )
            .await?;
        }
        for (layout_name, name, x, y) in prior {
            if layout_name.eq_ignore_ascii_case(layout) || !seat_still_shown(model, &name) {
                continue;
            }
            self.exec(
                "INSERT INTO graph_seat (canvas_id, layout, node_name, x, y) VALUES (?1, ?2, ?3, ?4, ?5)",
                turso::params![canvas_id.to_string(), layout_name, name, x as i64, y as i64],
            )
            .await?;
        }
        Ok(())
    }

    /// The `same_stored_picture` method reports whether the stored nodes still match `model`.
    /// `canvas_id` selects the stored graph. The stored nodes still match. A drag has not changed the picture.
    /// It calls `load_graph`. A load error returns false and does not compare.
    /// A loaded model is passed to `same_picture` with `model`. The file is not written. The return is that flag.
    async fn same_stored_picture(
        &self,
        canvas_id: &str,
        model: &crate::graph::model::GraphModel,
    ) -> bool {
        let Ok((stored, _)) = self.load_graph(canvas_id).await else {
            return false;
        };
        same_picture(&stored, model)
    }

    /// The `load_graph` method reads the graph for one canvas.
    /// `canvas_id` selects every query. Read the graph for one canvas. An empty canvas returns an empty model.
    /// The model starts as `GraphModel::new` with the word `vault`.
    /// Node rows are read by name. Each name is added. A mark of `inferred` or `stated` is stored. Any other mark text does not call `set_mark`.
    /// `set_quiet` is called with true for `1` or `true`, and false for every other text. Excluded is set only from `1` or `true`. A non-empty color is stored.
    /// Words and referents are read. Each referent is seated with the words that share its id, in the order that word query returns.
    /// Relation ends are read by `to_name` and seated. Evidence rows and carry rows are seated.
    /// An act of `pin`, `reject`, or `disabled` sets that flag. Any other act word is skipped.
    /// `layout_seats` supplies the seat vector. The tables are not written.
    /// The return is the model and those seats. A driver error returns that string.
    pub(crate) async fn load_graph(
        &self,
        canvas_id: &str,
    ) -> Result<(crate::graph::model::GraphModel, Vec<(String, String, i32, i32)>), String> {
        let mut model = crate::graph::model::GraphModel::new("vault");
        let nodes = self.graph_rows(
            "SELECT name, mark, CAST(quiet AS TEXT), CAST(excluded AS TEXT), color FROM graph_node WHERE canvas_id=?1 ORDER BY name",
            canvas_id,
            5,
        ).await?;
        for row in &nodes {
            let name = &row[0];
            model.add_intent(name);
            if row[1] == "inferred" || row[1] == "stated" {
                model.set_mark(name, &row[1]);
            }
            let _ = model.set_quiet(name, row[2] == "1" || row[2].eq_ignore_ascii_case("true"));
            if row[3] == "1" || row[3].eq_ignore_ascii_case("true") {
                let _ = model.set_excluded(name, true);
            }
            if !row[4].is_empty() {
                let _ = model.set_color(name, Some(row[4].clone()));
            }
        }
        let words = self.graph_rows(
            "SELECT referent_id, word FROM graph_word WHERE canvas_id=?1 ORDER BY referent_id, word",
            canvas_id,
            2,
        ).await?;
        let referents = self.graph_rows(
            "SELECT referent_id, node_name FROM graph_referent WHERE canvas_id=?1 ORDER BY referent_id",
            canvas_id,
            2,
        ).await?;
        for referent in &referents {
            let surfaces: Vec<&str> = words
                .iter()
                .filter(|row| row[0] == referent[0])
                .map(|row| row[1].as_str())
                .collect();
            model.referent(&referent[0], &referent[1], &surfaces);
        }
        let ends = self.graph_rows(
            "SELECT from_name, relation, to_name FROM graph_relation_end WHERE canvas_id=?1 ORDER BY to_name",
            canvas_id,
            3,
        ).await?;
        for end in &ends {
            model.seat_edge(&end[0], &end[1], &end[2]);
        }
        let evidence = self.graph_rows(
            "SELECT node_name, cell_id, word FROM graph_evidence WHERE canvas_id=?1",
            canvas_id,
            3,
        ).await?;
        for row in &evidence {
            model.evidence(&row[0], &row[1], &row[2]);
        }
        let feeds = self.graph_rows(
            "SELECT node_name, cell_id FROM graph_cell_feed WHERE canvas_id=?1",
            canvas_id,
            2,
        ).await?;
        for row in &feeds {
            model.carry(&row[0], &row[1]);
        }
        let acts = self.graph_rows(
            "SELECT act, node_name FROM graph_act WHERE canvas_id=?1",
            canvas_id,
            2,
        ).await?;
        for row in &acts {
            if row[0] == "pin" {
                let _ = model.set_pinned(&row[1], true);
            } else if row[0] == "reject" {
                let _ = model.set_rejected(&row[1], true);
            } else if row[0] == "disabled" {
                let _ = model.set_disabled(&row[1], true);
            } else {
                // An unmatched act is skipped.
            }
        }
        let seat_rows = self.layout_seats(canvas_id).await?;
        Ok((model, seat_rows))
    }

    /// The `clear_graph` method deletes one canvas graph.
    /// `canvas_id` is the only bound parameter. Delete one canvas graph. The cell rows stay.
    /// It deletes words, referents, relation ends, relations, evidence, acts, cell feeds, seats, and then nodes.
    /// A driver error returns that string and does not run the later deletes. `Ok` means every delete ran.
    pub(crate) async fn clear_graph(&self, canvas_id: &str) -> Result<(), String> {
        for sql in [
            "DELETE FROM graph_word WHERE canvas_id=?1",
            "DELETE FROM graph_referent WHERE canvas_id=?1",
            "DELETE FROM graph_relation_end WHERE canvas_id=?1",
            "DELETE FROM graph_relation WHERE canvas_id=?1",
            "DELETE FROM graph_evidence WHERE canvas_id=?1",
            "DELETE FROM graph_act WHERE canvas_id=?1",
            "DELETE FROM graph_cell_feed WHERE canvas_id=?1",
            "DELETE FROM graph_seat WHERE canvas_id=?1",
            "DELETE FROM graph_node WHERE canvas_id=?1",
        ] {
            self.exec(sql, turso::params![canvas_id.to_string()]).await?;
        }
        Ok(())
    }

    /// The `insert_act` method stores one graph act.
    /// It inserts `canvas_id`, `act`, and `name` into `graph_act`. The word and the other word are empty strings.
    /// Other tables stay. `Ok` is the insert. A driver error returns that string.
    async fn insert_act(&self, canvas_id: &str, act: &str, name: &str) -> Result<(), String> {
        self.exec(
            "INSERT INTO graph_act (canvas_id, act, node_name, word, other_word) VALUES (?1, ?2, ?3, '', '')",
            turso::params![canvas_id.to_string(), act.to_string(), name.to_string()],
        )
        .await?;
        Ok(())
    }

    /// The `graph_rows` method runs `sql` for one canvas and reads `width` columns.
    /// `canvas_id` is the only bound parameter. Each row becomes a vector of that width.
    /// A column that does not read as text becomes an empty string. The tables are not written.
    /// A query error or a row-step error returns that string. The return is the rows.
    async fn graph_rows(&self, sql: &str, canvas_id: &str, width: usize) -> Result<Vec<Vec<String>>, String> {
        let mut rows = self
            .conn
            .query(sql, turso::params![canvas_id.to_string()])
            .await
            .map_err(|err| err.to_string())?;
        let mut out = Vec::new();
        while let Some(row) = rows.next().await.map_err(|err| err.to_string())? {
            let mut cells = Vec::with_capacity(width);
            for index in 0..width {
                cells.push(text_col(&row, index).unwrap_or_default());
            }
            out.push(cells);
        }
        Ok(out)
    }

    /// The `layout_seats` method reads every seat for `canvas_id`.
    /// Each row is layout, node name, x, and y. A missing text is empty. A missing number is 0, then cast to `i32`.
    /// The tables are not written. A query error or a row-step error returns that string. The return is those seats.
    async fn layout_seats(&self, canvas_id: &str) -> Result<Vec<(String, String, i32, i32)>, String> {
        let mut rows = self
            .conn
            .query(
                "SELECT layout, node_name, x, y FROM graph_seat WHERE canvas_id=?1",
                turso::params![canvas_id.to_string()],
            )
            .await
            .map_err(|err| err.to_string())?;
        let mut seats = Vec::new();
        while let Some(row) = rows.next().await.map_err(|err| err.to_string())? {
            seats.push((
                text_col(&row, 0).unwrap_or_default(),
                text_col(&row, 1).unwrap_or_default(),
                i64_col(&row, 2).unwrap_or(0) as i32,
                i64_col(&row, 3).unwrap_or(0) as i32,
            ));
        }
        Ok(seats)
    }

    /// The `exec` method runs one statement.
    /// The returned number is the count from the driver. A driver error becomes the error string.
    async fn exec(&self, sql: &str, params: impl turso::params::IntoParams) -> Result<u64, String> {
        self.conn
            .execute(sql, params)
            .await
            .map_err(|err| err.to_string())
    }
}

/// The `same_picture` function reports whether `stored` and `live` are the same picture.
/// The nodes, words, edges, pins, and referents still match.
/// A painted color is the same picture. Word order and edge order are the same picture.
/// Mood fields stay out of this compare.
/// Intent ids are sorted and compared. A mismatch returns false. A missing intent on either side returns false.
/// Each shared id must pass `intent_holds`. Carry rows are sorted and compared. A mismatch returns false.
/// Referent surface lists are sorted, then the referent rows are sorted and compared.
/// The models are not changed. The return is that last compare, or false from an earlier miss.
// @aa-sdd L40 aetheris-plan-f-417.001.md FINESSE:f-417
fn same_picture(stored: &crate::graph::model::GraphModel, live: &crate::graph::model::GraphModel) -> bool {
    let mut left = stored.intent_ids();
    let mut right = live.intent_ids();
    left.sort();
    right.sort();
    if left != right {
        return false;
    }
    for id in &left {
        let (Some(stored_node), Some(live_node)) = (stored.intent(id), live.intent(id)) else {
            return false;
        };
        if !intent_holds(stored_node, live_node) {
            return false;
        }
    }
    let mut carry_left = stored.carry_rows();
    let mut carry_right = live.carry_rows();
    carry_left.sort();
    carry_right.sort();
    if carry_left != carry_right {
        return false;
    }
    let mut ref_left = stored.referent_rows();
    let mut ref_right = live.referent_rows();
    for row in ref_left.iter_mut().chain(ref_right.iter_mut()) {
        row.2.sort();
    }
    ref_left.sort();
    ref_right.sort();
    ref_left == ref_right
}

/// The `intent_holds` function reports whether `stored` and `live` still hold the same picture.
/// One intent still holds the same picture. Color is paint. Row order is storage.
/// Mark, quiet, excluded, disabled, rejected, and pinned must be equal.
/// Words must pass `same_words`. Edges and evidence must pass `same_pairs`.
/// The nodes are not changed. The return is that combined flag.
fn intent_holds(stored: &crate::graph::model::IntentNode, live: &crate::graph::model::IntentNode) -> bool {
    stored.mark == live.mark
        && stored.quiet == live.quiet
        && stored.excluded == live.excluded
        && stored.disabled == live.disabled
        && stored.rejected == live.rejected
        && stored.pinned == live.pinned
        && same_words(&stored.words, &live.words)
        && same_pairs(&stored.edges, &live.edges)
        && same_pairs(&stored.evidence, &live.evidence)
}

/// The `same_words` function reports whether `left` and `right` are the same words.
/// Each meat word is copied as its word and its referent. Both lists are sorted, then compared.
/// Speech order and the SQL order are the same words.
/// The slices are not changed. The return is that compare.
fn same_words(left: &[crate::graph::model::MeatWord], right: &[crate::graph::model::MeatWord]) -> bool {
    let mut stored: Vec<(&str, &str)> = left
        .iter()
        .map(|meat| (meat.word.as_str(), meat.referent.as_str()))
        .collect();
    let mut live: Vec<(&str, &str)> = right
        .iter()
        .map(|meat| (meat.word.as_str(), meat.referent.as_str()))
        .collect();
    stored.sort_unstable();
    live.sort_unstable();
    stored == live
}

/// The `same_pairs` function reports whether `left` and `right` are the same pairs.
/// Both slices are copied, sorted, and compared.
/// Speech order and the SQL order are the same pairs.
/// The caller's slices stay. The return is that compare.
fn same_pairs(left: &[(String, String)], right: &[(String, String)]) -> bool {
    let mut stored = left.to_vec();
    let mut live = right.to_vec();
    stored.sort_unstable();
    live.sort_unstable();
    stored == live
}

/// The `seat_still_shown` function reports whether `name` is still painted on `model`.
/// An empty `name` returns false. An intent of that name returns true.
/// Otherwise any meat word equal to `name` returns true. No such word returns false.
/// A stored seat stays when the node is still painted. An intent and a meat word both count.
/// The model is not changed.
fn seat_still_shown(model: &crate::graph::model::GraphModel, name: &str) -> bool {
    if name.is_empty() {
        return false;
    }
    if model.has_intent(name) {
        return true;
    }
    model.intent_ids().iter().any(|id| {
        model
            .intent(id)
            .is_some_and(|node| node.words.iter().any(|meat| meat.word == name))
    })
}

/// The `cell_from_row` function builds a [`CellRow`] from one query row.
/// An empty branch becomes `main`. `GHOST` is stored as `EXCLUDED`. An unknown state becomes `INCLUDED` and is not readable. An ephemeral row returns empty prompt and reply text.
fn cell_from_row(row: &turso::Row) -> Result<CellRow, String> {
    let state = text_col(row, 7)?;
    let ephemeral = i64_col(row, 8)? != 0;
    let mut branch = text_col(row, 4)?;
    if branch.is_empty() {
        branch = "main".to_string();
    }
    Ok(CellRow {
        id: text_col(row, 0)?,
        canvas_id: text_col(row, 1)?,
        turn_index: i64_col(row, 2)? as i32,
        parent_cell_id: text_col(row, 3)?,
        branch_id: branch,
        column_position: i64_col(row, 5)? as i32,
        execution_target: text_col(row, 6)?,
        readable: known_token(&state),
        state: from_token(&state),
        ephemeral,
        collapsed: i64_col(row, 9)? != 0,
        head_lock: i64_col(row, 10)? != 0,
        user_text: if ephemeral {
            String::new()
        } else {
            text_col(row, 11)?
        },
        assistant_text: if ephemeral {
            String::new()
        } else {
            text_col(row, 12)?
        },
        created_ms: i64_col(row, 13)?,
        group_id: text_col(row, 14)?,
        execution_status: text_col(row, 15)?,
    })
}

/// The `known_token` function reports whether a context word is recognized.
/// Empty text is recognized. The words are `INCLUDED`, `EXCLUDED`, `GHOST`, `INPUT_ONLY`, and `OUTPUT_ONLY`, ignoring ASCII case.
fn known_token(raw: &str) -> bool {
    let token = raw.trim();
    if token.is_empty() {
        return true;
    }
    matches!(
        token.to_ascii_uppercase().as_str(),
        "INCLUDED" | "EXCLUDED" | "GHOST" | "INPUT_ONLY" | "OUTPUT_ONLY"
    )
}

/// The `from_token` function maps a stored context word to the word this crate keeps.
/// `EXCLUDED` and `GHOST` become `EXCLUDED`. `INPUT_ONLY` and `OUTPUT_ONLY` stay. Every other word, including empty text, becomes `INCLUDED`.
fn from_token(raw: &str) -> String {
    match raw.trim().to_ascii_uppercase().as_str() {
        "EXCLUDED" | "GHOST" => "EXCLUDED".to_string(),
        "INPUT_ONLY" => "INPUT_ONLY".to_string(),
        "OUTPUT_ONLY" => "OUTPUT_ONLY".to_string(),
        _ => "INCLUDED".to_string(),
    }
}

/// The `like_contains` function builds a `LIKE` pattern for a contains match.
/// The pattern starts and ends with `%`. `\`, `%`, and `_` in the needle are escaped with a backslash.
fn like_contains(needle: &str) -> String {
    let mut out = String::from("%");
    for ch in needle.chars() {
        if ch == '\\' || ch == '%' || ch == '_' {
            out.push('\\');
        }
        out.push(ch);
    }
    out.push('%');
    out
}

/// The `parse_order` function splits a comma-joined id list.
/// Each piece is trimmed. Empty pieces are dropped.
fn parse_order(raw: &str) -> Vec<String> {
    raw.split(',')
        .map(str::trim)
        .filter(|part| !part.is_empty())
        .map(str::to_string)
        .collect()
}

/// The `join_order` function joins ids with commas.
/// An empty list returns an empty string.
fn join_order(order: &[String]) -> String {
    order.join(",")
}

/// The `empty_to_null` function turns an empty string into SQL null.
/// Any other string is kept.
fn empty_to_null(raw: &str) -> Option<String> {
    if raw.is_empty() {
        None
    } else {
        Some(raw.to_string())
    }
}

/// The `payload` function chooses the text stored for a prompt or a reply.
/// An ephemeral cell returns null. Any other cell stores `raw`, including an empty string.
fn payload(raw: &str, ephemeral: bool) -> Option<String> {
    if ephemeral { None } else { Some(raw.to_string()) }
}

/// The `flag` function stores a boolean as an integer.
/// True is 1. False is 0.
fn flag(on: bool) -> i64 {
    if on { 1 } else { 0 }
}

/// The `text_col` function reads one column as text.
/// A text value is copied. Any other value, including null, returns an empty string. A driver error is returned.
fn text_col(row: &turso::Row, index: usize) -> Result<String, String> {
    let value = row.get_value(index).map_err(|err| err.to_string())?;
    if let Some(text) = value.as_text() {
        return Ok(text.clone());
    }
    Ok(String::new())
}

/// The `i64_col` function reads one column as an integer.
/// An integer value is copied. A text value is parsed. Any other value returns an error.
fn i64_col(row: &turso::Row, index: usize) -> Result<i64, String> {
    let value = row.get_value(index).map_err(|err| err.to_string())?;
    if let Some(n) = value.as_integer() {
        return Ok(*n);
    }
    if let Some(text) = value.as_text() {
        return text.parse::<i64>().map_err(|err| err.to_string());
    }
    Err("vault column is not an integer".to_string())
}

/// The `value_is_null` function reports a column that is not text, integer, or real.
/// A driver error returns false.
fn value_is_null(row: &turso::Row, index: usize) -> bool {
    let Ok(value) = row.get_value(index) else {
        return false;
    };
    value.as_text().is_none() && value.as_integer().is_none() && value.as_real().is_none()
}

/// The `now_ms` function returns the current time in milliseconds since the Unix epoch.
/// A clock error returns 0.
fn now_ms() -> i64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|dur| dur.as_millis() as i64)
        .unwrap_or(0)
}

/// The `mint_id` function returns a new id in UUID text form.
/// The time supplies the front of the id. A process counter supplies the end. The version nibble is 4.
fn mint_id() -> String {
    static N: AtomicU64 = AtomicU64::new(1);
    let n = N.fetch_add(1, Ordering::Relaxed);
    let t = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|dur| dur.as_nanos())
        .unwrap_or(0);
    format!(
        "{:08x}-{:04x}-4{:03x}-{:04x}-{:012x}",
        (t & 0xffff_ffff) as u32,
        ((t >> 32) & 0xffff) as u16,
        ((t >> 48) & 0x0fff) as u16,
        (0x8000 | (n & 0x3fff)) as u16,
        n & 0xffff_ffff_ffff
    )
}

/// The `graph_lengths` function checks the values a graph save would store.
/// The canvas id is limited to 36 UTF-16 units. Each intent id is limited to 64. The mark must be `stated` or `inferred`.
/// A color longer than 16 throws a length fault. A missing color is allowed.
/// Each meat word is limited to 64. A referent that `referent_of` holds is limited to 36.
/// Each edge checks the source, the relation, and the target. Evidence for an intent that is gone is skipped.
/// Evidence that remains checks the intent, the cell, and the word.
/// A fault returns `length` or `mark` and writes nothing. A picture that fits returns `Ok`.
// @aa-sdd L40 aetheris-plan-f-470.001.md FINESSE:f-470
fn graph_lengths(canvas_id: &str, model: &crate::graph::model::GraphModel) -> Result<(), String> {
    if !fit_units(canvas_id, 36) {
        return Err("length".to_string());
    }
    for id in model.intent_ids() {
        if !fit_units(&id, 64) {
            return Err("length".to_string());
        }
        let mark = model.mark(&id);
        if mark != "stated" && mark != "inferred" {
            return Err("mark".to_string());
        }
        if let Some(color) = model.color(&id) {
            if !fit_units(color, 16) {
                return Err("length".to_string());
            }
        }
        for word in model.meat_words(&id) {
            if !fit_units(&word, 64) {
                return Err("length".to_string());
            }
            if let Some(referent) = model.referent_of(&word) {
                if !fit_units(referent, 36) {
                    return Err("length".to_string());
                }
            }
        }
    }
    for (from, relation, to) in model.held_edges() {
        if !fit_units(&from, 64) || !fit_units(&relation, 16) || !fit_units(&to, 64) {
            return Err("length".to_string());
        }
    }
    for (intent, card, word) in model.evidence_rows() {
        if !model.has_intent(&intent) {
            continue;
        }
        if !fit_units(&intent, 64) || !fit_units(&card, 36) || !fit_units(&word, 64) {
            return Err("length".to_string());
        }
    }
    Ok(())
}

/// The `fit_units` function reports whether `text` fits in `max` UTF-16 units.
/// Java `String.length` counts those units. A text at `max` fits. A longer text does not.
fn fit_units(text: &str, max: usize) -> bool {
    text.encode_utf16().count() <= max
}

#[cfg(test)]
/// These functions check the local vault.
mod tests {
    use super::*;

    /// @aa-sdd L37 rust-aetheris-client.draft.001.md
    /// The `DirGuard` struct deletes a temporary directory when it drops.
    /// The path is the directory, not the database file.
    struct DirGuard(PathBuf);

    impl Drop for DirGuard {
        /// The `drop` method deletes the temporary directory.
        /// A delete error is ignored.
        fn drop(&mut self) {
            let _ = std::fs::remove_dir_all(&self.0);
        }
    }

    /// The `scratch` function creates a temporary directory and returns the database path inside it.
    /// An existing directory of that name is removed first. The database file is `aetheris.db`.
    fn scratch(name: &str) -> (DirGuard, PathBuf) {
        let dir = std::env::temp_dir().join(format!(
            "aetheris-vault-{name}-{}-{}",
            std::process::id(),
            now_ms()
        ));
        let _ = std::fs::remove_dir_all(&dir);
        std::fs::create_dir_all(&dir).unwrap();
        let path = dir.join("aetheris.db");
        (DirGuard(dir), path)
    }

    /// The `the_rust_file_sits_beside_the_h2_directory` test checks the database path.
    /// The file is `aetheris.db` under `.aetheris` and the user name. The path does not end in `vault.mv.db`. An empty name, `.`, `..`, and a name with a slash become `anon`.
    #[test]
    fn the_rust_file_sits_beside_the_h2_directory() {
        let home = Path::new("C:/Users/example");
        let path = vault_file(home, "ada");
        assert_eq!(
            path,
            home.join(".aetheris").join("ada").join("aetheris.db")
        );
        assert!(!path.ends_with("vault.mv.db"));
        assert_eq!(sanitize_user(""), "anon");
        assert_eq!(sanitize_user("."), "anon");
        assert_eq!(sanitize_user(".."), "anon");
        assert_eq!(sanitize_user("a/b"), "anon");
        assert_eq!(sanitize_user("a.b_c-1"), "a.b_c-1");
    }

    /// The `one_canvas_goes_in_and_comes_out` test saves one cell and loads it again.
    /// A new file has one canvas named `Canvas 1` and one cell. The saved text, group, status, and target come back. The state is `INCLUDED`. The schema version is 2. No `vault.mv.db` file is created.
    #[tokio::test]
    async fn one_canvas_goes_in_and_comes_out() {
        let (guard, path) = scratch("round");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        assert_eq!(vault.username(), "hannibal");
        let canvases = vault.load_or_create().await.unwrap();
        assert_eq!(canvases.len(), 1);
        assert_eq!(canvases[0].name, "Canvas 1");
        assert_eq!(canvases[0].cells.len(), 1);
        let mut cell = canvases[0].cells[0].clone();
        cell.user_text = "in".to_string();
        cell.assistant_text = "out".to_string();
        cell.group_id = "4".to_string();
        cell.execution_status = "COMPLETED".to_string();
        cell.execution_target = "ollama".to_string();
        vault.save_cell(&cell).await.unwrap();
        cell.user_text = "second".to_string();
        vault.save_cell(&cell).await.unwrap();
        vault
            .save_order(&canvases[0].id, &[cell.id.clone()])
            .await
            .unwrap();
        drop(vault);

        let again = Vault::open(&path, "hannibal").await.unwrap();
        let loaded = again.load().await.unwrap();
        assert_eq!(loaded.len(), 1);
        assert_eq!(loaded[0].name, "Canvas 1");
        assert_eq!(loaded[0].cells.len(), 1);
        assert_eq!(loaded[0].cells[0].id, cell.id);
        assert_eq!(loaded[0].cells[0].user_text, "second");
        assert_eq!(loaded[0].cells[0].assistant_text, "out");
        assert_eq!(loaded[0].cells[0].group_id, "4");
        assert_eq!(loaded[0].cells[0].execution_status, "COMPLETED");
        assert_eq!(loaded[0].cells[0].execution_target, "ollama");
        assert_eq!(loaded[0].cells[0].state, "INCLUDED");
        assert_eq!(loaded[0].cell_order, vec![cell.id.clone()]);
        assert!(path.is_file());
        assert!(!guard.0.join("vault.mv.db").exists());
        assert!(!guard.0.join("vault").exists());
        assert_eq!(again.schema_version().await.unwrap(), 4);
    }

    /// The `a_failed_graph_save_keeps_the_last_rows` test keeps the first graph when a later save fails.
    /// It opens a scratch vault, creates the canvases, and takes the first canvas id.
    /// The picture has `house` quiet, `bird` excluded, a supports edge from house to bird, and the word `lane` on house.
    /// The first save uses layout `FORCE` and seats house at 10,20, bird at 30,40, and lane at 50,60.
    /// A graph written for one canvas comes back with its quiet mark.
    /// The second picture has only `lane`, with two seats of that name. That save returns an error.
    /// A second save that cannot commit leaves that graph in the file.
    /// The vault is dropped and opened again. House and bird are present, house is quiet, and bird is excluded.
    /// The supports edge still reaches bird. The tether of `lane` is house. The three `FORCE` seats are the first coordinates.
    /// The test takes no argument and returns nothing.
    #[tokio::test]
    async fn a_failed_graph_save_keeps_the_last_rows() {
        let (_guard, path) = scratch("rollback");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let canvas = canvases[0].id.clone();
        let mut model = crate::graph::model::GraphModel::new("vault");
        model.add_intent("house");
        assert!(model.set_quiet("house", true));
        model.add_intent("bird");
        assert!(model.set_excluded("bird", true));
        assert!(model.add_edge("house", "supports", "bird"));
        model.referent("ref-lane", "house", &["lane"]);
        vault
            .save_graph(
                &canvas,
                &model,
                "FORCE",
                &[
                    ("house".to_string(), 10, 20),
                    ("bird".to_string(), 30, 40),
                    ("lane".to_string(), 50, 60),
                ],
            )
            .await
            .unwrap();
        let mut bad = crate::graph::model::GraphModel::new("vault");
        bad.add_intent("lane");
        let err = vault
            .save_graph(
                &canvas,
                &bad,
                "FORCE",
                &[("lane".to_string(), 1, 1), ("lane".to_string(), 2, 2)],
            )
            .await;
        assert!(err.is_err());
        drop(vault);

        let again = Vault::open(&path, "hannibal").await.unwrap();
        let (loaded, seats) = again.load_graph(&canvas).await.unwrap();
        assert!(loaded.has_intent("house"));
        assert!(loaded.has_intent("bird"));
        assert!(!loaded.has_intent("lane") || loaded.tether("lane") == Some("house"));
        assert!(loaded.quiet("house"));
        assert!(loaded.excluded("bird"));
        assert!(loaded.targets("house", "supports").iter().any(|name| name == "bird"));
        assert_eq!(loaded.tether("lane"), Some("house"));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "house" && *x == 10 && *y == 20
        }));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "bird" && *x == 30 && *y == 40
        }));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "lane" && *x == 50 && *y == 60
        }));
    }

    /// The `a_second_layout_keeps_its_seats` test keeps seats for two layouts.
    /// It opens a scratch vault and takes the first canvas. The picture has `house` and `bird`.
    /// The first save is `FORCE`, with house at 10,20 and bird at 30,40.
    /// The second save is `LAYERED`, with house at 70,80 and bird at 90,100.
    /// Both the `FORCE` house seat and the `LAYERED` house seat are present.
    /// A later save of `FORCE` moves house to 11,21 and leaves bird at 30,40 in that call.
    /// A later save of one layout leaves the other layout's seats.
    /// After that save, `FORCE` house is 11,21 and `LAYERED` bird is 90,100.
    /// The test takes no argument and returns nothing.
    #[tokio::test]
    async fn a_second_layout_keeps_its_seats() {
        let (_guard, path) = scratch("layouts");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let canvas = canvases[0].id.clone();
        let mut model = crate::graph::model::GraphModel::new("vault");
        model.add_intent("house");
        model.add_intent("bird");
        vault
            .save_graph(&canvas, &model, "FORCE", &[("house".to_string(), 10, 20), ("bird".to_string(), 30, 40)])
            .await
            .unwrap();
        vault
            .save_graph(
                &canvas,
                &model,
                "LAYERED",
                &[("house".to_string(), 70, 80), ("bird".to_string(), 90, 100)],
            )
            .await
            .unwrap();
        let (_loaded, seats) = vault.load_graph(&canvas).await.unwrap();
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "house" && *x == 10 && *y == 20
        }));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "LAYERED" && name == "house" && *x == 70 && *y == 80
        }));
        vault
            .save_graph(&canvas, &model, "FORCE", &[("house".to_string(), 11, 21), ("bird".to_string(), 30, 40)])
            .await
            .unwrap();
        let (_loaded, seats) = vault.load_graph(&canvas).await.unwrap();
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "house" && *x == 11 && *y == 21
        }));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "LAYERED" && name == "bird" && *x == 90 && *y == 100
        }));
    }

    /// The `a_sealed_drop_keeps_the_seat_across_a_restart` test reads seats after a second save.
    /// It opens a scratch vault and takes the first canvas. The picture has house, bird, and lane.
    /// House is quiet and colored `#112233`. The words `zeta` and `alpha` sit on house. House supports lane and bird.
    /// The first `FORCE` save seats house at 10,20, bird at 30,40, and lane at 50,60.
    /// The palette is sealed, then house is colored `#AABBCC`, and the second save moves house to 400,500.
    /// A poured drop writes the seats. A painted color stays off the node row.
    /// The vault is dropped and opened again. The next open of the file reads the new coordinates.
    /// House color is still `#112233`. Bird and lane have no color. House is quiet and not pinned.
    /// Both supports ends are present. `zeta` and `alpha` tether to house.
    /// House is at 400,500. Bird and lane keep 30,40 and 50,60. The test takes no argument and returns nothing.
    #[tokio::test]
    async fn a_sealed_drop_keeps_the_seat_across_a_restart() {
        let (_guard, path) = scratch("restart-seat");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let canvas = canvases[0].id.clone();
        let mut model = crate::graph::model::GraphModel::new("vault");
        model.add_intent("house");
        model.add_intent("bird");
        model.add_intent("lane");
        assert!(model.set_quiet("house", true));
        assert!(model.set_color("house", Some("#112233".to_string())));
        model.referent("ref-lane", "house", &["zeta", "alpha"]);
        assert!(model.add_edge("house", "supports", "lane"));
        assert!(model.add_edge("house", "supports", "bird"));
        vault
            .save_graph(
                &canvas,
                &model,
                "FORCE",
                &[
                    ("house".to_string(), 10, 20),
                    ("bird".to_string(), 30, 40),
                    ("lane".to_string(), 50, 60),
                ],
            )
            .await
            .unwrap();
        crate::graph::picture::seal_palette(&mut model, -1, 6);
        assert!(model.set_color("house", Some("#AABBCC".to_string())));
        vault
            .save_graph(
                &canvas,
                &model,
                "FORCE",
                &[
                    ("house".to_string(), 400, 500),
                    ("bird".to_string(), 30, 40),
                    ("lane".to_string(), 50, 60),
                ],
            )
            .await
            .unwrap();
        drop(vault);

        let again = Vault::open(&path, "hannibal").await.unwrap();
        let (loaded, seats) = again.load_graph(&canvas).await.unwrap();
        assert_eq!(loaded.color("house"), Some("#112233"));
        assert!(loaded.color("bird").is_none());
        assert!(loaded.color("lane").is_none());
        assert!(loaded.quiet("house"));
        assert!(!loaded.pinned("house"));
        assert!(loaded.targets("house", "supports").iter().any(|name| name == "bird"));
        assert!(loaded.targets("house", "supports").iter().any(|name| name == "lane"));
        assert_eq!(loaded.tether("zeta"), Some("house"));
        assert_eq!(loaded.tether("alpha"), Some("house"));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "house" && *x == 400 && *y == 500
        }));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "bird" && *x == 30 && *y == 40
        }));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "lane" && *x == 50 && *y == 60
        }));
    }

    /// The `a_pin_still_writes_the_picture_across_a_restart` test reads a pin after a restart.
    /// It opens a scratch vault and takes the first canvas. The picture has house and bird. House is colored `#112233`.
    /// The first `FORCE` save seats house at 10,20 and bird at 30,40.
    /// The palette is sealed. House is recolored `#AABBCC` and pinned. The second save moves house to 70,80.
    /// A pin is a picture change. The next open reads the pin, the color, and the seat.
    /// The vault is dropped and opened again. House is pinned, its color is `#AABBCC`, and its `FORCE` seat is 70,80.
    /// The test takes no argument and returns nothing.
    #[tokio::test]
    async fn a_pin_still_writes_the_picture_across_a_restart() {
        let (_guard, path) = scratch("restart-pin");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let canvas = canvases[0].id.clone();
        let mut model = crate::graph::model::GraphModel::new("vault");
        model.add_intent("house");
        model.add_intent("bird");
        assert!(model.set_color("house", Some("#112233".to_string())));
        vault
            .save_graph(
                &canvas,
                &model,
                "FORCE",
                &[("house".to_string(), 10, 20), ("bird".to_string(), 30, 40)],
            )
            .await
            .unwrap();
        crate::graph::picture::seal_palette(&mut model, -1, 6);
        assert!(model.set_color("house", Some("#AABBCC".to_string())));
        assert!(model.set_pinned("house", true));
        vault
            .save_graph(
                &canvas,
                &model,
                "FORCE",
                &[("house".to_string(), 70, 80), ("bird".to_string(), 30, 40)],
            )
            .await
            .unwrap();
        drop(vault);

        let again = Vault::open(&path, "hannibal").await.unwrap();
        let (loaded, seats) = again.load_graph(&canvas).await.unwrap();
        assert!(loaded.pinned("house"));
        assert_eq!(loaded.color("house"), Some("#AABBCC"));
        assert!(seats.iter().any(|(layout, name, x, y)| {
            layout == "FORCE" && name == "house" && *x == 70 && *y == 80
        }));
    }

    /// The `burner_stores_metadata_and_empty_payloads` test saves an ephemeral cell.
    /// The stored user payload is null. The stored assistant payload is null. The loaded text is empty. The target, the state `EXCLUDED`, and the turn index are kept.
    #[tokio::test]
    async fn burner_stores_metadata_and_empty_payloads() {
        let (_guard, path) = scratch("burner");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let mut cell = canvases[0].cells[0].clone();
        cell.ephemeral = true;
        cell.collapsed = true;
        cell.execution_target = "grok/grok-4.3".to_string();
        cell.state = "EXCLUDED".to_string();
        cell.user_text = "secret prompt".to_string();
        cell.assistant_text = "secret reply".to_string();
        cell.turn_index = 3;
        vault.save_cell(&cell).await.unwrap();
        drop(vault);

        let again = Vault::open(&path, "hannibal").await.unwrap();
        let mut rows = again
            .conn
            .query(
                "SELECT user_clob, assistant_clob FROM cell WHERE id=?1",
                turso::params![cell.id.clone()],
            )
            .await
            .unwrap();
        let row = rows.next().await.unwrap().unwrap();
        assert!(value_is_null(&row, 0));
        assert!(value_is_null(&row, 1));
        drop(rows);
        let loaded = again.load().await.unwrap();
        let got = &loaded[0].cells[0];
        assert!(got.ephemeral);
        assert!(got.collapsed);
        assert_eq!(got.execution_target, "grok/grok-4.3");
        assert_eq!(got.state, "EXCLUDED");
        assert_eq!(got.turn_index, 3);
        assert_eq!(got.user_text, "");
        assert_eq!(got.assistant_text, "");
        assert_eq!(got.id, cell.id);
    }

    /// The `search_keeps_wildcards_literal` test searches for `%` and `_` as literal text.
    /// `100%` matches only the percent cell. `_` matches only the underscored cell. An empty query returns nothing. A different canvas id returns nothing.
    #[tokio::test]
    async fn search_keeps_wildcards_literal() {
        let (_guard, path) = scratch("search");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let canvas_id = canvases[0].id.clone();
        let mut percent = canvases[0].cells[0].clone();
        percent.user_text = "score 100% done".to_string();
        vault.save_cell(&percent).await.unwrap();
        let mut underscored = CellRow::included(&canvas_id, 2);
        underscored.assistant_text = "a_b".to_string();
        vault.save_cell(&underscored).await.unwrap();
        let mut plain = CellRow::included(&canvas_id, 3);
        plain.user_text = "plain words".to_string();
        vault.save_cell(&plain).await.unwrap();

        let hit = vault.search(&canvas_id, "100%").await.unwrap();
        assert_eq!(hit, vec![percent.id.clone()]);
        let under = vault.search(&canvas_id, "_").await.unwrap();
        assert_eq!(under, vec![underscored.id.clone()]);
        let none = vault.search(&canvas_id, "").await.unwrap();
        assert!(none.is_empty());
        let other = vault.search("other-canvas", "plain").await.unwrap();
        assert!(other.is_empty());
        let back = vault.search(&canvas_id, "100X").await.unwrap();
        assert!(back.is_empty());
    }

    /// The `a_crash_of_running_becomes_interrupted` test reloads a cell whose status is `RUNNING`.
    /// The loaded status is `INTERRUPTED`. The user text stays. A second load stays `INTERRUPTED`.
    #[tokio::test]
    async fn a_crash_of_running_becomes_interrupted() {
        let (_guard, path) = scratch("crash");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let mut cell = canvases[0].cells[0].clone();
        cell.execution_status = "RUNNING".to_string();
        cell.user_text = "still open".to_string();
        vault.save_cell(&cell).await.unwrap();
        drop(vault);

        let again = Vault::open(&path, "hannibal").await.unwrap();
        let loaded = again.load().await.unwrap();
        assert_eq!(loaded[0].cells[0].execution_status, "INTERRUPTED");
        assert_eq!(loaded[0].cells[0].user_text, "still open");
        drop(again);

        let third = Vault::open(&path, "hannibal").await.unwrap();
        let stayed = third.load().await.unwrap();
        assert_eq!(stayed[0].cells[0].execution_status, "INTERRUPTED");
    }

    /// The `an_old_file_gains_the_version_columns` test opens a cell table that has no later columns.
    /// The schema version becomes 2. A collapsed flag and a group id can then be saved and loaded. Head lock stays false.
    #[tokio::test]
    async fn an_old_file_gains_the_version_columns() {
        let (_guard, path) = scratch("migrate");
        let db = Builder::new_local(path.to_str().unwrap()).build().await.unwrap();
        let conn = db.connect().unwrap();
        conn.execute(
            "CREATE TABLE cell (id VARCHAR(36) PRIMARY KEY, canvas_id VARCHAR(36) NOT NULL, \
             turn_index INT NOT NULL, parent_cell_id VARCHAR(36), branch_id VARCHAR(64) DEFAULT 'main', \
             column_position INT DEFAULT 0, execution_target VARCHAR(256), context_state VARCHAR(32) NOT NULL, \
             is_ephemeral INTEGER NOT NULL DEFAULT 0, user_clob TEXT, assistant_clob TEXT, \
             created_ms BIGINT NOT NULL)",
            (),
        )
        .await
        .unwrap();
        drop(conn);
        drop(db);

        let vault = Vault::open(&path, "hannibal").await.unwrap();
        assert_eq!(vault.schema_version().await.unwrap(), 4);
        let canvases = vault.load_or_create().await.unwrap();
        let mut cell = canvases[0].cells[0].clone();
        cell.collapsed = true;
        cell.group_id = "9".to_string();
        vault.save_cell(&cell).await.unwrap();
        let loaded = vault.load().await.unwrap();
        assert!(loaded[0].cells[0].collapsed);
        assert_eq!(loaded[0].cells[0].group_id, "9");
        assert!(!loaded[0].cells[0].head_lock);
    }

    /// The `a_head_lock_round_trips` test saves a cell with head lock on.
    /// The next load still has head lock. The user text is `kept`.
    #[tokio::test]
    async fn a_head_lock_round_trips() {
        let (_guard, path) = scratch("head-lock");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let mut cell = canvases[0].cells[0].clone();
        cell.head_lock = true;
        cell.user_text = "kept".to_string();
        vault.save_cell(&cell).await.unwrap();
        drop(vault);
        let again = Vault::open(&path, "hannibal").await.unwrap();
        let loaded = again.load().await.unwrap();
        assert!(loaded[0].cells[0].head_lock);
        assert_eq!(loaded[0].cells[0].user_text, "kept");
    }

    /// The `a_deleted_turn_stays_gone` test syncs a deck that omits one cell.
    /// That cell row is gone. Its trace row is gone. The child cell stays and keeps the old parent id. A second canvas stays. An ephemeral cell added by the next sync stores null payloads and is not found by search.
    #[tokio::test]
    async fn a_deleted_turn_stays_gone() {
        let (_guard, path) = scratch("delete");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let canvas_id = canvases[0].id.clone();
        let workspace_id = canvases[0].workspace_id.clone();
        let mut kept = canvases[0].cells[0].clone();
        kept.user_text = "kept".to_string();
        vault.save_cell(&kept).await.unwrap();
        let mut gone = CellRow::included(&canvas_id, 2);
        gone.user_text = "gone".to_string();
        vault.save_cell(&gone).await.unwrap();
        vault
            .exec(
                "INSERT INTO trace (id, cell_id, created_ms, body) VALUES (?1, ?2, ?3, ?4)",
                turso::params![mint_id(), gone.id.clone(), now_ms(), "trace".to_string()],
            )
            .await
            .unwrap();
        let mut child = CellRow::included(&canvas_id, 3);
        child.parent_cell_id = gone.id.clone();
        child.user_text = "child".to_string();
        vault.save_cell(&child).await.unwrap();
        let other_id = mint_id();
        let other_cell = CellRow::included(&other_id, 1);
        vault
            .exec(
                INSERT_CANVAS,
                turso::params![
                    other_id.clone(),
                    workspace_id,
                    "Canvas 2".to_string(),
                    other_cell.id.clone(),
                    canvases[0].created_ms + 1
                ],
            )
            .await
            .unwrap();
        vault.save_cell(&other_cell).await.unwrap();

        vault
            .sync_deck(&canvas_id, &[kept.clone(), child.clone()], &[])
            .await
            .unwrap();
        let loaded = vault.load().await.unwrap();
        assert_eq!(loaded.len(), 2);
        assert_eq!(loaded[0].id, canvas_id);
        assert_eq!(loaded[0].cells.len(), 2);
        assert_eq!(loaded[0].cells[0].id, kept.id);
        assert_eq!(loaded[0].cells[0].turn_index, 1);
        assert_eq!(loaded[0].cells[0].user_text, "kept");
        assert_eq!(loaded[0].cells[1].id, child.id);
        assert_eq!(loaded[0].cells[1].turn_index, 2);
        assert_eq!(loaded[0].cells[1].parent_cell_id, gone.id);
        assert_eq!(loaded[0].cells[1].user_text, "child");
        assert_eq!(loaded[1].name, "Canvas 2");
        assert_eq!(loaded[1].cells[0].id, other_cell.id);
        let mut rows = vault
            .conn
            .query(
                "SELECT id FROM cell WHERE id=?1",
                turso::params![gone.id.clone()],
            )
            .await
            .unwrap();
        assert!(rows.next().await.unwrap().is_none());
        drop(rows);
        let mut traces = vault
            .conn
            .query(
                "SELECT id FROM trace WHERE cell_id=?1",
                turso::params![gone.id.clone()],
            )
            .await
            .unwrap();
        assert!(traces.next().await.unwrap().is_none());
        drop(traces);
        let mut burner = CellRow::included(&canvas_id, 4);
        burner.ephemeral = true;
        burner.user_text = "secret prompt".to_string();
        burner.assistant_text = "secret reply".to_string();
        vault
            .sync_deck(
                &canvas_id,
                &[kept.clone(), child.clone(), burner.clone()],
                &[],
            )
            .await
            .unwrap();
        let mut raw = vault
            .conn
            .query(
                "SELECT user_clob, assistant_clob FROM cell WHERE id=?1",
                turso::params![burner.id.clone()],
            )
            .await
            .unwrap();
        let row = raw.next().await.unwrap().unwrap();
        assert!(value_is_null(&row, 0));
        assert!(value_is_null(&row, 1));
        drop(row);
        drop(raw);
        assert!(vault.search(&canvas_id, "secret").await.unwrap().is_empty());
        assert!(!path.with_file_name("vault.mv.db").exists());
    }

    /// The `a_deleted_cell_disables_the_intent_it_fed` test removes one cell that fed an intent.
    /// The disabled act is stored. The feed rows for that cell go. A name with no node is not disabled.
    /// A second cell that still feeds the same intent does not keep it enabled.
    /// Dropping that cell's carry and saving again does not bring the feed back.
    #[tokio::test]
    async fn a_deleted_cell_disables_the_intent_it_fed() {
        let (_guard, path) = scratch("feed-off");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let canvas = canvases[0].id.clone();
        let mut kept = canvases[0].cells[0].clone();
        kept.user_text = "kept".to_string();
        vault.save_cell(&kept).await.unwrap();
        let mut gone = CellRow::included(&canvas, 2);
        gone.user_text = "gone".to_string();
        vault.save_cell(&gone).await.unwrap();
        let mut model = crate::graph::model::GraphModel::new("vault");
        model.add_intent("harbor");
        model.add_intent("lane");
        model.carry("harbor", &gone.id);
        model.carry("harbor", &kept.id);
        vault
            .save_graph(&canvas, &model, "FORCE", &[])
            .await
            .unwrap();
        vault
            .exec(
                "INSERT INTO graph_cell_feed (cell_id, node_name, canvas_id) VALUES (?1, ?2, ?3)",
                turso::params![gone.id.clone(), "ghost".to_string(), canvas.clone()],
            )
            .await
            .unwrap();
        let note = vault
            .sync_deck(&canvas, &[kept.clone()], &[])
            .await
            .unwrap();
        assert_eq!(note.removed, vec![gone.id.clone()]);
        assert_eq!(note.disabled, vec!["harbor".to_string()]);
        let (loaded, _) = vault.load_graph(&canvas).await.unwrap();
        assert!(loaded.disabled("harbor"));
        assert!(!loaded.disabled("lane"));
        assert!(!loaded.carry_rows().iter().any(|(_, card)| card == &gone.id));
        assert!(loaded.carry_rows().iter().any(|(_, card)| card == &kept.id));
        assert!(model.drop_card_carries(&gone.id));
        assert!(model.set_disabled("harbor", true));
        vault
            .save_graph(&canvas, &model, "FORCE", &[])
            .await
            .unwrap();
        let (again, _) = vault.load_graph(&canvas).await.unwrap();
        assert!(again.disabled("harbor"));
        assert!(!again.carry_rows().iter().any(|(_, card)| card == &gone.id));
        assert!(again.carry_rows().iter().any(|(intent, card)| intent == "harbor" && card == &kept.id));
    }

    /// The `an_overlong_meat_word_fails_before_delete` test refuses a meat word of 65 units.
    /// The earlier house row stays. The long word is not stored. No delete runs.
    #[tokio::test]
    async fn an_overlong_meat_word_fails_before_delete() {
        let (_guard, path) = scratch("length");
        let vault = Vault::open(&path, "hannibal").await.unwrap();
        let canvases = vault.load_or_create().await.unwrap();
        let canvas = canvases[0].id.clone();
        let mut model = crate::graph::model::GraphModel::new("vault");
        model.add_intent("house");
        vault
            .save_graph(&canvas, &model, "FORCE", &[])
            .await
            .unwrap();
        let mut wide = crate::graph::model::GraphModel::new("vault");
        wide.add_intent("house");
        wide.add_word("house", &"w".repeat(65));
        let err = vault
            .save_graph(&canvas, &wide, "FORCE", &[])
            .await
            .unwrap_err();
        assert_eq!(err, "length");
        let (loaded, _) = vault.load_graph(&canvas).await.unwrap();
        assert!(loaded.has_intent("house"));
        assert!(loaded.meat_words("house").is_empty());
    }
}
/*****************************************************************************************
 * End of Class: vault.rs 122026
 ****************************************************************************************/

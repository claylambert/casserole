//! The graph table statements for the vault connection the shell already opens.
//! `ddl` returns those statements in create order. `apply_schema` raises a version below 4 to stamp 4 and leaves a later version as it stands. `name_ok` rejects an empty name and a name longer than 64 bytes.
//! This module does not own `schema_version` and it does not execute the statements.

pub const DDL_NODE: &str = "CREATE TABLE IF NOT EXISTS graph_node (\
     canvas_id VARCHAR(36) NOT NULL,\
     name VARCHAR(64) NOT NULL,\
     mark VARCHAR(16) NOT NULL,\
     quiet BOOLEAN NOT NULL DEFAULT FALSE,\
     excluded BOOLEAN NOT NULL DEFAULT FALSE,\
     color VARCHAR(16),\
     PRIMARY KEY (canvas_id, name))";

pub const DDL_REFERENT: &str = "CREATE TABLE IF NOT EXISTS graph_referent (\
     canvas_id VARCHAR(36) NOT NULL,\
     referent_id VARCHAR(36) NOT NULL,\
     node_name VARCHAR(64) NOT NULL,\
     PRIMARY KEY (canvas_id, referent_id),\
     FOREIGN KEY (canvas_id, node_name) REFERENCES graph_node (canvas_id, name))";

pub const DDL_WORD: &str = "CREATE TABLE IF NOT EXISTS graph_word (\
     canvas_id VARCHAR(36) NOT NULL,\
     referent_id VARCHAR(36) NOT NULL,\
     word VARCHAR(64) NOT NULL,\
     PRIMARY KEY (canvas_id, referent_id, word),\
     FOREIGN KEY (canvas_id, referent_id) REFERENCES graph_referent (canvas_id, referent_id))";

pub const DDL_RELATION: &str = "CREATE TABLE IF NOT EXISTS graph_relation (\
     canvas_id VARCHAR(36) NOT NULL,\
     from_name VARCHAR(64) NOT NULL,\
     relation VARCHAR(16) NOT NULL,\
     set_ink VARCHAR(16),\
     PRIMARY KEY (canvas_id, from_name, relation),\
     FOREIGN KEY (canvas_id, from_name) REFERENCES graph_node (canvas_id, name))";

pub const DDL_RELATION_END: &str = "CREATE TABLE IF NOT EXISTS graph_relation_end (\
     canvas_id VARCHAR(36) NOT NULL,\
     from_name VARCHAR(64) NOT NULL,\
     relation VARCHAR(16) NOT NULL,\
     to_name VARCHAR(64) NOT NULL,\
     PRIMARY KEY (canvas_id, from_name, relation, to_name),\
     FOREIGN KEY (canvas_id, from_name, relation) REFERENCES graph_relation (canvas_id, from_name, relation),\
     FOREIGN KEY (canvas_id, to_name) REFERENCES graph_node (canvas_id, name))";

pub const DDL_EVIDENCE: &str = "CREATE TABLE IF NOT EXISTS graph_evidence (\
     canvas_id VARCHAR(36) NOT NULL,\
     node_name VARCHAR(64) NOT NULL,\
     cell_id VARCHAR(36) NOT NULL,\
     word VARCHAR(64) NOT NULL,\
     PRIMARY KEY (canvas_id, node_name, cell_id, word),\
     FOREIGN KEY (canvas_id, node_name) REFERENCES graph_node (canvas_id, name))";

pub const DDL_CELL_FEED: &str = "CREATE TABLE IF NOT EXISTS graph_cell_feed (\
     cell_id VARCHAR(36) NOT NULL,\
     node_name VARCHAR(64) NOT NULL,\
     canvas_id VARCHAR(36) NOT NULL,\
     PRIMARY KEY (cell_id, node_name))";

pub const DDL_CELL_FEED_INDEX: &str =
    "CREATE INDEX IF NOT EXISTS graph_cell_feed_canvas ON graph_cell_feed (canvas_id)";

pub const DDL_ACT: &str = "CREATE TABLE IF NOT EXISTS graph_act (\
     canvas_id VARCHAR(36) NOT NULL,\
     act VARCHAR(16) NOT NULL,\
     node_name VARCHAR(64) NOT NULL DEFAULT '',\
     word VARCHAR(64) NOT NULL DEFAULT '',\
     other_word VARCHAR(64) NOT NULL DEFAULT '',\
     PRIMARY KEY (canvas_id, act, node_name, word, other_word))";

pub const DDL_SEAT: &str = "CREATE TABLE IF NOT EXISTS graph_seat (\
     canvas_id VARCHAR(36) NOT NULL,\
     layout VARCHAR(16) NOT NULL,\
     node_name VARCHAR(64) NOT NULL,\
     x BIGINT NOT NULL,\
     y BIGINT NOT NULL,\
     PRIMARY KEY (canvas_id, layout, node_name))";

pub const NAME_LIMIT: usize = 64;
pub const INK_LIMIT: usize = 16;
pub const ID_LIMIT: usize = 36;

/// The `name_ok` function reports whether `name` can be stored.
/// An empty `name` is rejected. A `name` whose byte length is above `NAME_LIMIT` is rejected. Any other `name` is accepted. A name past 64 bytes is a fault before the insert.
/// It does not write a row. It returns that flag.
pub fn name_ok(name: &str) -> bool {
    !name.is_empty() && name.len() <= NAME_LIMIT
}

/// The `ddl` function returns the statements that create the graph tables.
/// The slice is `DDL_NODE`, `DDL_REFERENT`, `DDL_WORD`, `DDL_RELATION`, `DDL_RELATION_END`, `DDL_EVIDENCE`, `DDL_CELL_FEED`, `DDL_CELL_FEED_INDEX`, `DDL_ACT`, and `DDL_SEAT`, in that order.
/// It does not execute the statements. The caller writes stamp 4. It returns that slice.
pub fn ddl() -> &'static [&'static str] {
    &[
        DDL_NODE,
        DDL_REFERENT,
        DDL_WORD,
        DDL_RELATION,
        DDL_RELATION_END,
        DDL_EVIDENCE,
        DDL_CELL_FEED,
        DDL_CELL_FEED_INDEX,
        DDL_ACT,
        DDL_SEAT,
    ]
}

/// The stamp the file keeps after the tables exist.
pub const SCHEMA_STAMP: i64 = 4;

/// The `apply_schema` function returns the stamp the file keeps after the tables exist.
/// A `version` below `SCHEMA_STAMP` returns `SCHEMA_STAMP`. A `version` at or above that stamp returns `version`.
/// It does not write the file. It returns that stamp.
pub fn apply_schema(version: i64) -> i64 {
    if version < SCHEMA_STAMP {
        SCHEMA_STAMP
    } else {
        version
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The `v4_there_is_no_column_named_position` test reads the joined create statements.
    /// It joins `ddl` with newlines. It checks that the text has no `position`, that it contains `graph_seat`, and that `DDL_SEAT` contains `x BIGINT`.
    /// It does not open a database. It returns nothing.
    #[test]
    fn v4_there_is_no_column_named_position() {
        let joined = ddl().join("\n");
        assert!(!joined.contains("position"));
        assert!(joined.contains("graph_seat"));
        assert!(DDL_SEAT.contains("x BIGINT"));
    }

    /// The `v5_the_landed_stamp_is_4` test checks the schema stamp.
    /// `apply_schema` of 2 returns 4. `apply_schema` of 4 returns 4.
    /// It does not write a file. It returns nothing.
    #[test]
    fn v5_the_landed_stamp_is_4() {
        assert_eq!(apply_schema(2), 4);
        assert_eq!(apply_schema(4), 4);
    }

    /// The `v6_no_foreign_key_onto_the_shell_tables` test reads the foreign keys in `ddl`.
    /// It joins the statements and checks that the text does not reference `workspace`, `canvas`, `cell`, or `trace`.
    /// It does not open a database. It returns nothing.
    #[test]
    fn v6_no_foreign_key_onto_the_shell_tables() {
        let joined = ddl().join("\n");
        assert!(!joined.contains("REFERENCES workspace"));
        assert!(!joined.contains("REFERENCES canvas"));
        assert!(!joined.contains("REFERENCES cell"));
        assert!(!joined.contains("REFERENCES trace"));
    }

    /// The `v7_names_fault_before_insert` test checks the name limit before any insert.
    /// `name_ok` of 65 `n` characters is false. `name_ok` of `house` is true.
    /// It does not insert a row. It returns nothing.
    #[test]
    fn v7_names_fault_before_insert() {
        assert!(!name_ok(&"n".repeat(65)));
        assert!(name_ok("house"));
    }
}
/*****************************************************************************************
 * End of Class: store.rs 122026
 ****************************************************************************************/

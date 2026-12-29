/*
 * Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
 * All rights reserved.
 *
 * Author: Clay Lambert
 *
 * Licensed under the MIT License.
 * If you use or modify this source, you must include this copyright notice
 * and the MIT License permission notice in all copies or substantial portions
 * of the software, including modifications.
 */

package org.aetheris.lcarsgraph;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One canvas owns one graph.
 * The store writes the rows the model holds and reads them back on the same connection.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1475 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphStore {

    private final Connection connection;

    /**
     * The constructor keeps the connection the vault already opened.
     * The connection is stored as given, including null. It is not opened, tested, or switched out of autocommit.
     *
     * @param connection The open connection. A null connection is stored and fails on a later call.
     */
    public GraphStore(Connection connection) {
        this.connection = connection;
    }

    /**
     * The method writes one canvas and removes a row the model dropped.
     * A null model or a null canvas throws a length fault before any delete.
     * The canvas id is checked for length, then every model value the tables store is checked.
     * Autocommit is turned off. The seats already stored for every layout are read.
     * Child rows are deleted, and the feed rows are left. The model is inserted.
     * A held seat whose id is still painted is written back, and the write commits.
     * A failed commit rolls the write back and reloads the last committed rows into the same model.
     * A rollback or a reload that itself fails is ignored. The original failure is thrown.
     * Autocommit is restored to the value this call found. The connection is not closed.
     *
     * @param model The model that holds the graph. A null model throws a length fault.
     * @param canvasId The canvas that owns the rows. A null canvas throws a length fault.
     * @throws SQLException The exception is a JDBC failure.
     */
    public void save(GraphModel model, String canvasId) throws SQLException {
        if (model == null || canvasId == null) {
            throw new IllegalArgumentException("length");
        }
        fit(canvasId, 36);
        check(model);
        boolean prior = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            List<String[]> heldSeats = read(GraphSql.SELECT_SEAT_ALL, canvasId, 4);
            deleteChildren(canvasId, false);
            insert(model, canvasId);
            writeSeats(canvasId, heldSeats, model);
            connection.commit();
        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
                // the thrown failure is the one the caller sees
            }
            try {
                load(model, canvasId);
            } catch (SQLException ignored) {
                // the reload matches the tables when the read succeeds
            }
            throw ex;
        } finally {
            try {
                connection.setAutoCommit(prior);
            } catch (SQLException ignored) {
                // the connection returns to the caller
            }
        }
    }

    /**
     * The method reads one canvas into the model.
     * A null model or a null canvas throws a length fault and the tables are not read.
     * The canvas is captured, mood notices on the model are ignored, and the snapshot is poured in.
     * A canvas with no rows leaves the model empty.
     * Node names are read in name order. The connection is not closed.
     *
     * @param model The model that receives the rows. A null model throws a length fault.
     * @param canvasId The canvas that owns the rows. A null canvas throws a length fault.
     * @throws SQLException The exception is a JDBC failure.
     */
    public void load(GraphModel model, String canvasId) throws SQLException {
        if (model == null || canvasId == null) {
            throw new IllegalArgumentException("length");
        }
        Shot shot = capture(canvasId);
        model.ignoreMood();
        pour(model, shot);
    }

    /**
     * The method reads one canvas into a snapshot.
     * A null canvas throws a length fault and no statement is prepared.
     * Nodes, referents, words, relations, relation ends, evidence, and acts are read, in that order.
     * The feed rows are read as cell then intent, and each carry is stored as intent then cell.
     * The snapshot is the rows the model thread pours. The model is not touched.
     * The connection stays on the caller and is not closed.
     *
     * @param canvasId The canvas that owns the rows. A null canvas throws a length fault.
     * @return The return value is that snapshot.
     * @throws SQLException The exception is a JDBC failure.
     */
    Shot capture(String canvasId) throws SQLException {
        if (canvasId == null) {
            throw new IllegalArgumentException("length");
        }
        Shot shot = new Shot();
        shot.nodes = read(GraphSql.SELECT_NODE, canvasId, 5);
        shot.referents = read(GraphSql.SELECT_REFERENT, canvasId, 2);
        shot.words = read(GraphSql.SELECT_WORD, canvasId, 2);
        shot.relations = read(GraphSql.SELECT_RELATION, canvasId, 3);
        shot.ends = read(GraphSql.SELECT_RELATION_END, canvasId, 3);
        shot.evidence = read(GraphSql.SELECT_EVIDENCE, canvasId, 3);
        shot.acts = read(GraphSql.SELECT_ACT, canvasId, 2);
        List<String[]> feeds = read(GraphSql.SELECT_FEED_CANVAS, canvasId, 2);
        shot.carries = new ArrayList<String[]>();
        for (int i = 0; i < feeds.size(); i++) {
            String[] row = feeds.get(i);
            shot.carries.add(new String[] {row[1], row[0]});
        }
        return shot;
    }

    /**
     * The method copies one model into a snapshot.
     * A null model returns an empty snapshot and does not read a connection.
     * Each intent becomes a node row: the id, the mark, quiet as 1 or 0, excluded as 1 or 0, and the color.
     * Each meat word keeps its referent, or a stable referent when the model has none.
     * A referent is inserted once. Every meat word is inserted.
     * A pinned intent, a rejected intent, and a disabled intent each add an act row.
     * Each held edge inserts its relation once, with a null ink, and inserts the end.
     * Held evidence and held carries are copied in model order.
     * The copy is the rows a later save writes. The caller keeps the model. No SQL runs.
     *
     * @param model The model that holds the graph. A null model returns an empty snapshot.
     * @return The return value is that snapshot.
     */
    static Shot snap(GraphModel model) {
        Shot shot = new Shot();
        if (model == null) {
            return shot;
        }
        List<String> seenReferent = new ArrayList<String>();
        List<String> seenRelation = new ArrayList<String>();
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            shot.nodes.add(new String[] {
                id,
                model.mark(id),
                model.quiet(id) ? "1" : "0",
                model.excluded(id) ? "1" : "0",
                model.color(id)
            });
            List<String> meat = model.meatWords(id);
            for (int w = 0; w < meat.size(); w++) {
                String word = meat.get(w);
                String referent = model.referentOf(word);
                if (referent == null) {
                    referent = stableReferent(id, word);
                }
                if (!seenReferent.contains(referent)) {
                    shot.referents.add(new String[] {referent, id});
                    seenReferent.add(referent);
                }
                shot.words.add(new String[] {referent, word});
            }
            if (model.pinned(id)) {
                shot.acts.add(new String[] {"pin", id});
            }
            if (model.rejected(id)) {
                shot.acts.add(new String[] {"reject", id});
            }
            if (model.disabled(id)) {
                shot.acts.add(new String[] {"disabled", id});
            }
        }
        List<String[]> edges = model.heldEdges();
        for (int i = 0; i < edges.size(); i++) {
            String[] edge = edges.get(i);
            String relationKey = edge[0] + "\n" + edge[1];
            if (!seenRelation.contains(relationKey)) {
                shot.relations.add(new String[] {edge[0], edge[1], null});
                seenRelation.add(relationKey);
            }
            shot.ends.add(new String[] {edge[0], edge[1], edge[2]});
        }
        List<String[]> evidence = model.heldEvidence();
        for (int i = 0; i < evidence.size(); i++) {
            String[] row = evidence.get(i);
            shot.evidence.add(new String[] {row[0], row[1], row[2]});
        }
        List<String[]> carries = model.heldCarries();
        for (int i = 0; i < carries.size(); i++) {
            String[] row = carries.get(i);
            shot.carries.add(new String[] {row[0], row[1]});
        }
        return shot;
    }

    /**
     * The method writes one snapshot.
     * A fresh model named shot is poured from the snapshot, then that copy is saved.
     * The live model stays unread.
     * A failed commit reloads the copy, not the live model.
     *
     * @param shot The snapshot the model thread handed over. A null snapshot saves an empty copy.
     * @param canvasId The canvas that owns the rows.
     * @throws SQLException The exception is a JDBC failure.
     */
    void saveShot(Shot shot, String canvasId) throws SQLException {
        GraphModel copy = new GraphModel("shot");
        pour(copy, shot);
        save(copy, canvasId);
    }

    /**
     * The method fills one model from a snapshot.
     * A null model returns and nothing is cleared.
     * A null snapshot empties the model and returns.
     * The model is emptied, then each node is added with its mark, its quiet flag, and its color.
     * Quiet accepts 1 or TRUE, ignoring case on TRUE. Excluded uses that same test, and only a true value seats the flag.
     * Words are grouped by referent. Each referent that has words is seated with those words.
     * A referent with no words is skipped. Each relation end that matches a relation is seated as an edge.
     * A relation with no ends is skipped. Evidence rows and carry rows are seated next.
     * A null carry list is skipped. A pin act, a reject act, and a disabled act seat those flags.
     * Any other act is ignored. The snapshot lists are not edited and no SQL runs.
     *
     * @param model The model that receives the rows. A null model returns.
     * @param shot The snapshot the vault thread read. A null snapshot leaves the model empty.
     */
    static void pour(GraphModel model, Shot shot) {
        if (model == null) {
            return;
        }
        if (shot == null) {
            model.vacant();
            return;
        }
        List<String[]> nodes = shot.nodes;
        List<String[]> referents = shot.referents;
        List<String[]> words = shot.words;
        List<String[]> relations = shot.relations;
        List<String[]> ends = shot.ends;
        List<String[]> evidence = shot.evidence;
        List<String[]> acts = shot.acts;
        List<String[]> carries = shot.carries;
        model.vacant();
        for (int i = 0; i < nodes.size(); i++) {
            String[] row = nodes.get(i);
            String name = row[0];
            model.addIntent(name);
            model.setMark(name, row[1]);
            model.setQuiet(name, "1".equals(row[2]) || "TRUE".equalsIgnoreCase(row[2]));
            if ("1".equals(row[3]) || "TRUE".equalsIgnoreCase(row[3])) {
                model.seatExcluded(name, true);
            }
            model.setColor(name, row[4]);
        }
        Map<String, List<String>> surfaces = new LinkedHashMap<String, List<String>>();
        for (int i = 0; i < words.size(); i++) {
            String[] row = words.get(i);
            List<String> list = surfaces.get(row[0]);
            if (list == null) {
                list = new ArrayList<String>();
                surfaces.put(row[0], list);
            }
            list.add(row[1]);
        }
        for (int i = 0; i < referents.size(); i++) {
            String[] row = referents.get(i);
            List<String> list = surfaces.get(row[0]);
            if (list == null) {
                continue;
            }
            String[] array = list.toArray(new String[list.size()]);
            model.referent(row[0], row[1], array);
        }
        for (int i = 0; i < relations.size(); i++) {
            String[] relation = relations.get(i);
            List<String> targets = new ArrayList<String>();
            for (int e = 0; e < ends.size(); e++) {
                String[] end = ends.get(e);
                if (end[0].equals(relation[0]) && end[1].equals(relation[1])) {
                    targets.add(end[2]);
                }
            }
            if (targets.isEmpty()) {
                continue;
            }
            for (int t = 0; t < targets.size(); t++) {
                model.seatEdge(relation[0], relation[1], targets.get(t));
            }
        }
        for (int i = 0; i < evidence.size(); i++) {
            String[] row = evidence.get(i);
            model.evidence(row[0], row[1], row[2]);
        }
        if (carries != null) {
            for (int i = 0; i < carries.size(); i++) {
                String[] row = carries.get(i);
                model.carry(row[0], row[1]);
            }
        }
        for (int i = 0; i < acts.size(); i++) {
            String[] row = acts.get(i);
            if ("pin".equals(row[0])) {
                model.seatPinned(row[1], true);
            } else if ("reject".equals(row[0])) {
                model.seatRejected(row[1], true);
            } else if ("disabled".equals(row[0])) {
                model.seatDisabled(row[1], true);
            } else {
                // An unmatched act is skipped.
            }
        }
    }

    /**
     * The method stores one cell feed row.
     * The cell, the intent name, and the canvas are checked for length before the insert.
     * A length fault throws before the statement is prepared. The three values are bound and the insert runs.
     * The statement is closed. This call does not commit and does not turn autocommit off.
     * The feed is not an intent node. The model is not edited.
     *
     * @param cellId The cell that owns the row.
     * @param nodeName The intent name on that cell.
     * @param canvasId The canvas that owns the cell.
     * @throws SQLException The exception is a JDBC failure.
     */
    public void insertFeed(String cellId, String nodeName, String canvasId) throws SQLException {
        fit(cellId, 36);
        fit(nodeName, 64);
        fit(canvasId, 36);
        PreparedStatement st = connection.prepareStatement(GraphSql.INSERT_FEED);
        try {
            st.setString(1, cellId);
            st.setString(2, nodeName);
            st.setString(3, canvasId);
            st.executeUpdate();
        } finally {
            st.close();
        }
    }

    /**
     * The method reports whether one feed row is present.
     * The cell and the intent name are bound, the query runs, and the result reports whether a row came back.
     * The result and the statement are closed. No row is inserted or deleted.
     *
     * @param cellId The cell id.
     * @param nodeName The intent name.
     * @return The return value is true when that row is stored.
     * @throws SQLException The exception is a JDBC failure.
     */
    public boolean feedHeld(String cellId, String nodeName) throws SQLException {
        PreparedStatement st = connection.prepareStatement(GraphSql.SELECT_FEED);
        try {
            st.setString(1, cellId);
            st.setString(2, nodeName);
            ResultSet rs = st.executeQuery();
            try {
                return rs.next();
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
    }

    /**
     * The method names the intents anchored to one cell.
     * A null cell returns an empty list. An empty cell returns an empty list. No statement is prepared in those cases.
     * Any other cell is bound, and each row is read. A null name or an empty name is skipped.
     * A repeated name is kept once. The result and the statement are closed.
     * No feed row is deleted. The model is not edited.
     *
     * @param cellId The cell whose feed rows are read.
     * @return The return value is those intent names.
     * @throws SQLException The exception is a JDBC failure.
     */
    public List<String> feedNames(String cellId) throws SQLException {
        List<String> names = new ArrayList<String>();
        if (cellId == null || cellId.length() == 0) {
            return names;
        }
        PreparedStatement st = connection.prepareStatement(GraphSql.SELECT_FEED_NAMES);
        try {
            st.setString(1, cellId);
            ResultSet rs = st.executeQuery();
            try {
                while (rs.next()) {
                    String name = rs.getString(1);
                    if (name != null && name.length() > 0 && !names.contains(name)) {
                        names.add(name);
                    }
                }
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
        return names;
    }

    /**
     * The method stores the disabled act for one intent.
     * A missing intent stores nothing.
     * An act that is already stored stays one row.
     * The call does not remove the intent.
     * The call does not speak.
     *
     * @param canvasId The canvas that owns the intent.
     * @param name The intent name.
     * @return True when that intent exists on the canvas.
     * @throws SQLException The exception is a JDBC failure.
     */
    public boolean markDisabled(String canvasId, String name) throws SQLException {
        if (canvasId == null || name == null || name.length() == 0) {
            return false;
        }
        if (!nodeHeld(canvasId, name)) {
            return false;
        }
        if (!actHeld(canvasId, "disabled", name)) {
            PreparedStatement acts = connection.prepareStatement(GraphSql.INSERT_ACT);
            try {
                bindAct(acts, canvasId, "disabled", name);
            } finally {
                acts.close();
            }
        }
        return true;
    }

    /**
     * The method removes the feed rows for one cell.
     * The cell is bound and the delete runs. The statement is closed.
     * The call joins the transaction the caller already opened. This method does not commit.
     * Intent rows are not removed.
     *
     * @param cellId The cell whose feed rows go.
     * @throws SQLException The exception is a JDBC failure.
     */
    public void deleteFeed(String cellId) throws SQLException {
        PreparedStatement st = connection.prepareStatement(GraphSql.DELETE_FEED_CELL);
        try {
            st.setString(1, cellId);
            st.executeUpdate();
        } finally {
            st.close();
        }
    }

    /**
     * The method removes the feed rows for one canvas.
     * The canvas delete is executed and the statement is closed.
     * The call joins the transaction the caller already opened. This method does not commit.
     * Intent rows are not removed.
     *
     * @param canvasId The canvas whose feed rows go.
     * @throws SQLException The exception is a JDBC failure.
     */
    public void deleteFeedForCanvas(String canvasId) throws SQLException {
        execute(GraphSql.DELETE_FEED_CANVAS, canvasId);
    }

    /**
     * The method removes every graph row for one canvas.
     * A null canvas throws a length fault and autocommit is not changed.
     * Autocommit is turned off, the child rows are deleted including the feed, and the delete commits.
     * A failed commit rolls back. A rollback that itself fails is ignored, and the original failure is thrown.
     * Autocommit is restored. The connection is not closed.
     * The caller that removes a canvas uses this method.
     *
     * @param canvasId The canvas whose graph goes. A null canvas throws a length fault.
     * @throws SQLException The exception is a JDBC failure.
     */
    public void deleteCanvas(String canvasId) throws SQLException {
        if (canvasId == null) {
            throw new IllegalArgumentException("length");
        }
        boolean prior = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            deleteChildren(canvasId, true);
            connection.commit();
        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
                // the thrown failure is the one the caller sees
            }
            throw ex;
        } finally {
            try {
                connection.setAutoCommit(prior);
            } catch (SQLException ignored) {
                // the connection returns to the caller
            }
        }
    }

    /**
     * The method checks the lengths before a save deletes anything.
     * Each intent id is limited to 64. The mark must be stated or inferred, or a mark fault is thrown.
     * A color longer than 16 throws a length fault. A null color is allowed.
     * Each meat word is limited to 64, and a referent that is present is limited to 36.
     * Each edge checks the source, the relation, and the target. Evidence for an intent that is gone is skipped.
     * Evidence that remains checks the intent, the cell, and the word.
     * No row is written and the model is not edited.
     *
     * @param model The model that holds the graph.
     */
    private void check(GraphModel model) {
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            fit(id, 64);
            String mark = model.mark(id);
            if (!"stated".equals(mark) && !"inferred".equals(mark)) {
                throw new IllegalArgumentException("mark");
            }
            fitOrNull(model.color(id), 16);
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                fit(word, 64);
                String referent = model.referentOf(word);
                if (referent != null) {
                    fit(referent, 36);
                }
            }
        }
        List<String[]> edges = model.heldEdges();
        for (int i = 0; i < edges.size(); i++) {
            String[] edge = edges.get(i);
            fit(edge[0], 64);
            fit(edge[1], 16);
            fit(edge[2], 64);
        }
        List<String[]> evidence = model.heldEvidence();
        for (int i = 0; i < evidence.size(); i++) {
            String[] row = evidence.get(i);
            if (!model.hasIntent(row[0])) {
                continue;
            }
            fit(row[0], 64);
            fit(row[1], 36);
            fit(row[2], 64);
        }
    }

    /**
     * The method inserts the model rows for one canvas.
     * Each intent is inserted with its mark, quiet flag, excluded flag, and color. A null color is stored as null.
     * Each meat word uses its referent, or a stable referent when the model has none.
     * A referent is inserted once. A word on that referent is inserted once.
     * Each held edge inserts its relation once, with a null ink, and inserts each end once.
     * Evidence whose intent is gone is skipped. A repeated evidence key is skipped. The rest are inserted.
     * A pinned, rejected, excluded, or disabled intent inserts that act with an empty word and an empty other word.
     * Every statement is closed. This method does not commit and does not delete.
     *
     * @param model The model that holds the graph.
     * @param canvasId The canvas that owns the rows.
     * @throws SQLException The exception is a JDBC failure.
     */
    private void insert(GraphModel model, String canvasId) throws SQLException {
        List<String> ids = model.intentIds();
        PreparedStatement nodes = connection.prepareStatement(GraphSql.INSERT_NODE);
        try {
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                nodes.setString(1, canvasId);
                nodes.setString(2, id);
                nodes.setString(3, model.mark(id));
                nodes.setBoolean(4, model.quiet(id));
                nodes.setBoolean(5, model.excluded(id));
                String color = model.color(id);
                if (color == null) {
                    nodes.setNull(6, Types.VARCHAR);
                } else {
                    nodes.setString(6, color);
                }
                nodes.executeUpdate();
            }
        } finally {
            nodes.close();
        }
        List<String> seenReferent = new ArrayList<String>();
        List<String> seenWord = new ArrayList<String>();
        PreparedStatement referents = connection.prepareStatement(GraphSql.INSERT_REFERENT);
        PreparedStatement words = connection.prepareStatement(GraphSql.INSERT_WORD);
        try {
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                List<String> meat = model.meatWords(id);
                for (int w = 0; w < meat.size(); w++) {
                    String word = meat.get(w);
                    String referent = model.referentOf(word);
                    if (referent == null) {
                        referent = stableReferent(id, word);
                    }
                    if (!seenReferent.contains(referent)) {
                        referents.setString(1, canvasId);
                        referents.setString(2, referent);
                        referents.setString(3, id);
                        referents.executeUpdate();
                        seenReferent.add(referent);
                    }
                    String key = referent + "\n" + word;
                    if (!seenWord.contains(key)) {
                        words.setString(1, canvasId);
                        words.setString(2, referent);
                        words.setString(3, word);
                        words.executeUpdate();
                        seenWord.add(key);
                    }
                }
            }
        } finally {
            words.close();
            referents.close();
        }
        List<String> seenRelation = new ArrayList<String>();
        List<String> seenEnd = new ArrayList<String>();
        PreparedStatement relations = connection.prepareStatement(GraphSql.INSERT_RELATION);
        PreparedStatement ends = connection.prepareStatement(GraphSql.INSERT_RELATION_END);
        try {
            List<String[]> edges = model.heldEdges();
            for (int i = 0; i < edges.size(); i++) {
                String[] edge = edges.get(i);
                String relationKey = edge[0] + "\n" + edge[1];
                if (!seenRelation.contains(relationKey)) {
                    relations.setString(1, canvasId);
                    relations.setString(2, edge[0]);
                    relations.setString(3, edge[1]);
                    relations.setNull(4, Types.VARCHAR);
                    relations.executeUpdate();
                    seenRelation.add(relationKey);
                }
                String endKey = relationKey + "\n" + edge[2];
                if (!seenEnd.contains(endKey)) {
                    ends.setString(1, canvasId);
                    ends.setString(2, edge[0]);
                    ends.setString(3, edge[1]);
                    ends.setString(4, edge[2]);
                    ends.executeUpdate();
                    seenEnd.add(endKey);
                }
            }
        } finally {
            ends.close();
            relations.close();
        }
        PreparedStatement evidence = connection.prepareStatement(GraphSql.INSERT_EVIDENCE);
        try {
            List<String> seen = new ArrayList<String>();
            List<String[]> rows = model.heldEvidence();
            for (int i = 0; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (!model.hasIntent(row[0])) {
                    continue;
                }
                String key = row[0] + "\n" + row[1] + "\n" + row[2];
                if (seen.contains(key)) {
                    continue;
                }
                evidence.setString(1, canvasId);
                evidence.setString(2, row[0]);
                evidence.setString(3, row[1]);
                evidence.setString(4, row[2]);
                evidence.executeUpdate();
                seen.add(key);
            }
        } finally {
            evidence.close();
        }
        PreparedStatement acts = connection.prepareStatement(GraphSql.INSERT_ACT);
        try {
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (model.pinned(id)) {
                    bindAct(acts, canvasId, "pin", id);
                }
                if (model.rejected(id)) {
                    bindAct(acts, canvasId, "reject", id);
                }
                if (model.excluded(id)) {
                    bindAct(acts, canvasId, "exclude", id);
                }
                if (model.disabled(id)) {
                    bindAct(acts, canvasId, "disabled", id);
                }
            }
        } finally {
            acts.close();
        }
    }

    /**
     * The method reports whether one intent row is stored.
     * The canvas and the name are bound. The result reports whether a row came back.
     * The result and the statement are closed. No row is written.
     *
     * @param canvasId The canvas that owns the intent.
     * @param name The name is the intent id.
     * @return The return value is true when that row is stored.
     * @throws SQLException The exception is a JDBC failure.
     */
    private boolean nodeHeld(String canvasId, String name) throws SQLException {
        PreparedStatement st = connection.prepareStatement(GraphSql.SELECT_NODE_NAME);
        try {
            st.setString(1, canvasId);
            st.setString(2, name);
            ResultSet rs = st.executeQuery();
            try {
                return rs.next();
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
    }

    /**
     * The method reports whether one act row is stored.
     * The canvas, the act, the intent, an empty word, and an empty other word are bound.
     * The result reports whether a row came back. The result and the statement are closed.
     * No row is written.
     *
     * @param canvasId The canvas that owns the intent.
     * @param act The act is the act name.
     * @param name The name is the intent id.
     * @return The return value is true when that row is stored.
     * @throws SQLException The exception is a JDBC failure.
     */
    private boolean actHeld(String canvasId, String act, String name) throws SQLException {
        PreparedStatement st = connection.prepareStatement(GraphSql.SELECT_ACT_NODE);
        try {
            st.setString(1, canvasId);
            st.setString(2, act);
            st.setString(3, name);
            st.setString(4, "");
            st.setString(5, "");
            ResultSet rs = st.executeQuery();
            try {
                return rs.next();
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
    }

    /**
     * The method inserts one act row on a statement the caller already opened.
     * The canvas, the act, and the intent are bound. The word and the other word are bound as empty strings.
     * The update runs. The statement is not closed and the call does not commit.
     *
     * @param acts The acts statement is the insert the caller opened.
     * @param canvasId The canvas that owns the intent.
     * @param act The act is the act name.
     * @param id The id is the intent.
     * @throws SQLException The exception is a JDBC failure.
     */
    private static void bindAct(PreparedStatement acts, String canvasId, String act, String id) throws SQLException {
        acts.setString(1, canvasId);
        acts.setString(2, act);
        acts.setString(3, id);
        acts.setString(4, "");
        acts.setString(5, "");
        acts.executeUpdate();
    }

    /**
     * The method deletes the graph rows for one canvas, children first.
     * Words, referents, relation ends, relations, evidence, and acts are deleted, in that order.
     * When the feed flag is set, the canvas feed rows are deleted too. A clear flag leaves the feed.
     * Seats are deleted, then nodes. This method does not commit.
     *
     * @param canvasId The canvas whose rows go.
     * @param feed The feed flag includes the canvas feed when true.
     * @throws SQLException The exception is a JDBC failure.
     */
    private void deleteChildren(String canvasId, boolean feed) throws SQLException {
        execute(GraphSql.DELETE_WORD, canvasId);
        execute(GraphSql.DELETE_REFERENT, canvasId);
        execute(GraphSql.DELETE_RELATION_END, canvasId);
        execute(GraphSql.DELETE_RELATION, canvasId);
        execute(GraphSql.DELETE_EVIDENCE, canvasId);
        execute(GraphSql.DELETE_ACT, canvasId);
        if (feed) {
            execute(GraphSql.DELETE_FEED_CANVAS, canvasId);
        }
        execute(GraphSql.DELETE_SEAT, canvasId);
        execute(GraphSql.DELETE_NODE, canvasId);
    }

    /**
     * The method replaces the seats of one layout.
     * A null canvas, a null layout, or a null row list throws a length fault before any delete.
     * The canvas is limited to 36 and the layout name to 16. Each row must have three cells.
     * The painted id is limited to 64, and both coordinates must parse as longs.
     * A length fault is thrown before any delete. Autocommit is then turned off.
     * The seats of that layout are deleted and the new rows are inserted.
     * The write commits. A failure rolls back, and a rollback that itself fails is ignored.
     * Autocommit is restored. Other layouts are not deleted. The model is not edited.
     *
     * @param canvasId The canvas that owns the rows. A null canvas throws a length fault.
     * @param layout The layout name is layered, force, or radial. A null layout throws a length fault.
     * @param rows Each row is the painted id, the x, and the y. A null list throws a length fault.
     * @throws SQLException The exception is a JDBC failure.
     */
    public void keep(String canvasId, String layout, List<String[]> rows) throws SQLException {
        if (canvasId == null || layout == null || rows == null) {
            throw new IllegalArgumentException("length");
        }
        fit(canvasId, 36);
        fit(layout, 16);
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (row == null || row.length < 3) {
                throw new IllegalArgumentException("length");
            }
            fit(row[0], 64);
            parseSeat(row[1]);
            parseSeat(row[2]);
        }
        boolean prior = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            PreparedStatement drop = connection.prepareStatement(GraphSql.DELETE_SEAT_LAYOUT);
            try {
                drop.setString(1, canvasId);
                drop.setString(2, layout);
                drop.executeUpdate();
            } finally {
                drop.close();
            }
            PreparedStatement insert = connection.prepareStatement(GraphSql.INSERT_SEAT);
            try {
                for (int i = 0; i < rows.size(); i++) {
                    String[] row = rows.get(i);
                    insert.setString(1, canvasId);
                    insert.setString(2, layout);
                    insert.setString(3, row[0]);
                    insert.setLong(4, parseSeat(row[1]));
                    insert.setLong(5, parseSeat(row[2]));
                    insert.executeUpdate();
                }
            } finally {
                insert.close();
            }
            connection.commit();
        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
                // the thrown failure is the one the caller sees
            }
            throw ex;
        } finally {
            try {
                connection.setAutoCommit(prior);
            } catch (SQLException ignored) {
                // the connection returns to the caller
            }
        }
    }

    /**
     * The method reads the seats of one layout.
     * A null canvas or a null layout throws a length fault and no statement is prepared.
     * The canvas and the layout are bound. Each row stores the painted id, the x, and the y as strings.
     * The result and the statement are closed. No seat is deleted.
     *
     * @param canvasId The canvas that owns the rows. A null canvas throws a length fault.
     * @param layout The layout name is layered, force, or radial. A null layout throws a length fault.
     * @return Each row is the painted id, the x, and the y.
     * @throws SQLException The exception is a JDBC failure.
     */
    public List<String[]> readSeats(String canvasId, String layout) throws SQLException {
        if (canvasId == null || layout == null) {
            throw new IllegalArgumentException("length");
        }
        List<String[]> rows = new ArrayList<String[]>();
        PreparedStatement st = connection.prepareStatement(GraphSql.SELECT_SEAT);
        try {
            st.setString(1, canvasId);
            st.setString(2, layout);
            ResultSet rs = st.executeQuery();
            try {
                while (rs.next()) {
                    rows.add(new String[] {rs.getString(1), rs.getString(2), rs.getString(3)});
                }
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
        return rows;
    }

    /**
     * The method deletes the seats of one layout.
     * A null canvas or a null layout returns and no statement is prepared.
     * Otherwise the canvas and the layout are bound, the delete runs, and the statement is closed.
     * This method does not commit. Other layouts stay. The model is not edited.
     *
     * @param canvasId The canvas that owns the rows. A null canvas deletes nothing.
     * @param layout The layout name is layered, force, or radial. A null layout deletes nothing.
     * @throws SQLException The exception is a JDBC failure.
     */
    public void dropLayout(String canvasId, String layout) throws SQLException {
        if (canvasId == null || layout == null) {
            return;
        }
        PreparedStatement st = connection.prepareStatement(GraphSql.DELETE_SEAT_LAYOUT);
        try {
            st.setString(1, canvasId);
            st.setString(2, layout);
            st.executeUpdate();
        } finally {
            st.close();
        }
    }

    /**
     * The method writes back the seats that still have something to paint.
     * A null row, a short row, a null layout, or a null painted id is skipped.
     * A name the model no longer paints is skipped. Each remaining row is inserted with its parsed coordinates.
     * The statement is closed. This method does not delete and does not commit.
     *
     * @param canvasId The canvas that owns the rows.
     * @param held The held rows are layout, painted id, x, and y.
     * @param model The model decides which painted ids remain.
     * @throws SQLException The exception is a JDBC failure.
     */
    private void writeSeats(String canvasId, List<String[]> held, GraphModel model) throws SQLException {
        PreparedStatement insert = connection.prepareStatement(GraphSql.INSERT_SEAT);
        try {
            for (int i = 0; i < held.size(); i++) {
                String[] row = held.get(i);
                if (row == null || row.length < 4 || row[0] == null || row[1] == null) {
                    continue;
                }
                if (!stillPainted(model, row[1])) {
                    continue;
                }
                insert.setString(1, canvasId);
                insert.setString(2, row[0]);
                insert.setString(3, row[1]);
                insert.setLong(4, parseSeat(row[2]));
                insert.setLong(5, parseSeat(row[3]));
                insert.executeUpdate();
            }
        } finally {
            insert.close();
        }
    }

    /**
     * The method reports whether one painted id is still in the model.
     * An intent id returns true. A meat word of any intent returns true.
     * Any other name returns false. The model is not edited.
     *
     * @param model The model holds the intents and the meat words.
     * @param name The name is the painted id.
     * @return The return value is true when that id is still painted.
     */
    private static boolean stillPainted(GraphModel model, String name) {
        if (model.hasIntent(name)) {
            return true;
        }
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            if (model.meatWords(ids.get(i)).contains(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method parses one seat coordinate.
     * A null value throws a length fault. A value that is not a long throws a length fault.
     * Any other value returns that long. No row is written.
     *
     * @param raw The raw text is the coordinate.
     * @return The return value is that long.
     */
    private static long parseSeat(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("length");
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("length");
        }
    }

    /**
     * The method runs one update bound to a canvas.
     * The canvas is the only parameter. The update runs and the statement is closed.
     * This method does not commit.
     *
     * @param sql The sql is the update text.
     * @param canvasId The canvas that owns the rows.
     * @throws SQLException The exception is a JDBC failure.
     */
    private void execute(String sql, String canvasId) throws SQLException {
        PreparedStatement st = connection.prepareStatement(sql);
        try {
            st.setString(1, canvasId);
            st.executeUpdate();
        } finally {
            st.close();
        }
    }

    /**
     * The method reads every row of one query bound to a canvas.
     * The canvas is the only parameter. Each row copies the requested number of strings, starting at column 1.
     * A database null stays null in that cell. The result and the statement are closed.
     * No row is written.
     *
     * @param sql The sql is the query text.
     * @param canvasId The canvas that owns the rows.
     * @param columns The columns are how many strings each row keeps.
     * @return The return value is those rows.
     * @throws SQLException The exception is a JDBC failure.
     */
    private List<String[]> read(String sql, String canvasId, int columns) throws SQLException {
        List<String[]> rows = new ArrayList<String[]>();
        PreparedStatement st = connection.prepareStatement(sql);
        try {
            st.setString(1, canvasId);
            ResultSet rs = st.executeQuery();
            try {
                while (rs.next()) {
                    String[] row = new String[columns];
                    for (int c = 0; c < columns; c++) {
                        row[c] = rs.getString(c + 1);
                    }
                    rows.add(row);
                }
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
        return rows;
    }

    /**
     * The method builds a stable referent id for one meat word.
     * The key is the intent id, a newline, and the word, in UTF-8.
     * The id is the name UUID of those bytes, as text. No row is written and the model is not edited.
     *
     * @param intentId The intent id owns the word.
     * @param word The word is the meat word.
     * @return The return value is that referent id.
     */
    private static String stableReferent(String intentId, String word) {
        String key = intentId + "\n" + word;
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }

    /**
     * The method rejects a value that cannot be stored.
     * A null value throws a length fault. A value longer than the maximum throws a length fault.
     * Any other value returns. No row is written.
     *
     * @param value The value is the text to store.
     * @param max The max is the largest length the column accepts.
     */
    private static void fit(String value, int max) {
        if (value == null || value.length() > max) {
            throw new IllegalArgumentException("length");
        }
    }

    /**
     * The method rejects a present value that is too long.
     * A null value returns. A value longer than the maximum throws a length fault.
     * Any other value returns. No row is written.
     *
     * @param value The value is the text to store. Null is allowed.
     * @param max The max is the largest length the column accepts.
     */
    private static void fitOrNull(String value, int max) {
        if (value != null && value.length() > max) {
            throw new IllegalArgumentException("length");
        }
    }

    /**
     * One snapshot is the rows of one canvas.
     * The vault thread reads it. The model thread pours it. The vault thread writes a copy of it.
     */
    static final class Shot {
        private List<String[]> nodes = new ArrayList<String[]>();
        private List<String[]> referents = new ArrayList<String[]>();
        private List<String[]> words = new ArrayList<String[]>();
        private List<String[]> relations = new ArrayList<String[]>();
        private List<String[]> ends = new ArrayList<String[]>();
        private List<String[]> evidence = new ArrayList<String[]>();
        private List<String[]> acts = new ArrayList<String[]>();
        private List<String[]> carries = new ArrayList<String[]>();
    }
}
/*****************************************************************************************
 * End of Class: GraphStore.java 122026
 ****************************************************************************************/

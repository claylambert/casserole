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

import java.awt.EventQueue;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

import javax.swing.SwingUtilities;

/**
 * Each login keeps one graph.
 * A different login keeps a different pane and a different model.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1474 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
// @aa-sdd L40 aetheris-plan-f-308.001.md FINESSE:f-308
// @aa-sdd L40 aetheris-plan-f-310.001.md FINESSE:f-310
// @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
public final class GraphDesk {

    private static final Map<String, GraphPane> PANES = new LinkedHashMap<>();
    private static final List<String> USERS_KNOWN = new ArrayList<String>();
    private static String usersSelected = "";
    private static final Map<String, Seat> SEATS = new LinkedHashMap<>();
    private static final Map<String, Boolean> PASSING = new LinkedHashMap<>();
    private static final Map<String, Lanes> LANES = new LinkedHashMap<>();
    private static final ThreadLocal<String> LANE = new ThreadLocal<String>();

    private GraphDesk() {
    }

    /**
     * The method marks a vault seat as on the way.
     * The event thread calls this before the vault thread borrows.
     * A walk that arrives early waits for that seat.
     *
     * @param username The login that owns the graph.
     */
    public static void hold(String username) {
        if (username == null || username.isEmpty()) {
            return;
        }
        Lanes lanes = lanes(username);
        synchronized (lanes) {
            lanes.seatPending = true;
        }
    }

    /**
     * The method runs one job on the model thread.
     * The event thread returns.
     * A call already on the model thread runs the job in line.
     *
     * @param username The login that owns the graph.
     * @param job The job reads turns, parses, or applies. It may be null.
     */
    public static void model(String username, Runnable job) {
        if (job == null || username == null || username.isEmpty()) {
            return;
        }
        submit(lanes(username).model, "model", job);
    }

    /**
     * The method runs one job on the vault thread.
     * The event thread returns.
     * A call already on the vault thread runs the job in line.
     *
     * @param username The login that owns the graph.
     * @param job The job borrows, reads, or writes. It may be null.
     */
    public static void vault(String username, Runnable job) {
        if (job == null || username == null || username.isEmpty()) {
            return;
        }
        submit(lanes(username).vault, "vault", job);
    }

    /**
     * The method runs one job after the next posted picture.
     * A picture that has already posted posts the job as the next event.
     * The caller returns first.
     * A picture that has not posted keeps one job.
     * A later call replaces that job.
     * The picture thread does not run the job.
     *
     * @param username The login that owns the graph.
     * @param job The job runs on the event thread. It may be null.
     */
    // @aa-sdd L40 aetheris-plan-f-387.001.md FINESSE:f-387
    public static void afterNextPost(String username, final Runnable job) {
        if (job == null || username == null || username.isEmpty()) {
            return;
        }
        final Lanes lanes = lanes(username);
        boolean runNow = false;
        synchronized (lanes) {
            if (lanes.landed) {
                lanes.posted = null;
                runNow = true;
            } else {
                lanes.posted = job;
            }
        }
        if (!runNow) {
            return;
        }
        // @aa-sdd L40 aetheris-plan-f-388.001.md FINESSE:f-388
        SwingUtilities.invokeLater(job);
    }

    /**
     * The method runs one settle on the picture thread.
     * A pane that is not seated still leaves the event thread.
     * A call already on the picture thread runs the job in line.
     *
     * @param pane The pane that owns the picture.
     * @param job The job places and then posts a paint.
     */
    static void place(GraphPane pane, Runnable job) {
        if (job == null) {
            return;
        }
        String username = usernameOf(pane);
        if (username == null) {
            Thread worker = new Thread(job, "graph-picture");
            worker.setDaemon(true);
            worker.start();
            return;
        }
        submit(lanes(username).picture, "picture", job);
    }

    /**
     * The method seats the open connection and the focused canvas for one login.
     * A load runs when that login already has a pane and the canvas changed.
     * The event thread enqueues the load and returns.
     * A null connection releases the hold and does not borrow.
     * The shelf stays keyed by username.
     * A different canvas takes the connection this call brought.
     * The same canvas keeps an open connection it already holds.
     * A connection another login still holds is not closed.
     * An empty model on that canvas is born for the first sealed turn.
     *
     * @param username The login that owns the graph.
     * @param connection The connection the vault already opened.
     * @param canvasId The canvas that owns the rows.
     */
    public static void seat(String username, Connection connection, String canvasId) {
        if (connection == null) {
            if (username == null || username.isEmpty()) {
                return;
            }
            Lanes lanes = lanes(username);
            synchronized (lanes) {
                lanes.seatPending = false;
                lanes.openedLoad = false;
            }
            submit(lanes.model, "model", new Runnable() {
                @Override
                public void run() {
                    flushWalk(username);
                }
            });
            return;
        }
        if (username == null || username.isEmpty() || canvasId == null || canvasId.isEmpty()) {
            closeQuiet(connection);
            return;
        }
        Seat prior = SEATS.get(username);
        Connection held = connection;
        boolean changed = true;
        if (prior != null) {
            changed = !canvasId.equals(prior.canvasId) || prior.connection == null;
            // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
            if (!changed && prior.connection != null && prior.connection != connection && open(prior.connection)) {
                closeQuiet(connection);
                held = prior.connection;
            } else if (prior.connection != null && prior.connection != connection
                    && !heldByOther(username, prior.connection)) {
                closeQuiet(prior.connection);
            }
        }
        GraphPane pane = PANES.get(username);
        boolean inline = changed && pane != null && pane.model() != null
                && !EventQueue.isDispatchThread() && !"vault".equals(LANE.get());
        Lanes lanes = lanes(username);
        final int inlineToken;
        synchronized (lanes) {
            lanes.seatPending = false;
            lanes.openedLoad = false;
            if (inline) {
                // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
                lanes.loading = true;
                lanes.loadToken = lanes.loadToken + 1;
                lanes.openedLoad = true;
            }
            inlineToken = lanes.loadToken;
            SEATS.put(username, new Seat(held, canvasId));
        }
        if (!changed || pane == null || pane.model() == null) {
            submit(lanes.model, "model", new Runnable() {
                @Override
                public void run() {
                    flushWalk(username);
                }
            });
            return;
        }
        if (inline) {
            boolean loaded = false;
            try {
                new GraphStore(held).load(pane.model(), canvasId);
                loaded = true;
            } catch (SQLException ex) {
                // the pane keeps the shelf until a later load
            }
            if (loaded) {
                // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
                if (stillFresh(username, canvasId)) {
                    pane.model().vacant();
                    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
                    seatLaneMood(username, pane.model());
                }
                // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
                noteEmpty(username, canvasId, pane);
            }
            pane.recallCanvas();
            pane.repaint();
            submit(lanes.model, "model", new Runnable() {
                @Override
                public void run() {
                    synchronized (lanes) {
                        lanes.loading = false;
                    }
                    // @aa-sdd L40 aetheris-plan-f-393.001.md FINESSE:f-393
                    noteLoadQuiet(lanes, inlineToken);
                    flushWalk(username);
                }
            });
            return;
        }
        final Connection reading = held;
        final int epoch;
        final int asyncToken;
        synchronized (lanes) {
            lanes.loading = true;
            lanes.epoch = lanes.epoch + 1;
            epoch = lanes.epoch;
            lanes.loadToken = lanes.loadToken + 1;
            lanes.openedLoad = true;
            asyncToken = lanes.loadToken;
        }
        submit(lanes.vault, "vault", new Runnable() {
            @Override
            public void run() {
                readCanvas(username, reading, canvasId, epoch, asyncToken);
            }
        });
    }

    /**
     * The method runs one job when this login's vault read is quiet.
     * A read that is already quiet runs the job on the event thread.
     * A read this seat started keeps the job until that read goes quiet.
     * A read another caller started keeps the job until the next quiet.
     * A later call replaces the job.
     * A null job clears the watch.
     * This call does not read the vault.
     *
     * @param username The login that owns the graph.
     * @param job The job runs on the event thread. It may be null.
     */
    // @aa-sdd L40 aetheris-plan-f-393.001.md FINESSE:f-393
    public static void whenThisSeatQuiets(String username, final Runnable job) {
        if (username == null || username.isEmpty()) {
            return;
        }
        final Lanes lanes = lanes(username);
        boolean runNow = false;
        synchronized (lanes) {
            lanes.quietWatch = null;
            lanes.quietToken = 0;
            if (job == null || !lanes.loading) {
                runNow = job != null && !lanes.loading;
            } else if (lanes.openedLoad) {
                lanes.quietWatch = job;
                lanes.quietToken = lanes.loadToken;
            } else {
                lanes.quietWatch = job;
                lanes.quietToken = 0;
            }
        }
        if (!runNow) {
            return;
        }
        if (EventQueue.isDispatchThread()) {
            job.run();
        } else {
            SwingUtilities.invokeLater(job);
        }
    }

    /**
     * The method runs a watched job when the matching read goes quiet.
     * A token of {@code -1} is a read this seat did not start.
     * A watch for a seat token ignores that read.
     * A watch whose token is {@code 0} accepts the next quiet.
     * The job runs on the event thread.
     *
     * @param lanes The login lanes.
     * @param token The read that went quiet.
     */
    // @aa-sdd L40 aetheris-plan-f-393.001.md FINESSE:f-393
    private static void noteLoadQuiet(final Lanes lanes, int token) {
        final Runnable job;
        synchronized (lanes) {
            boolean match = lanes.quietWatch != null
                    && (lanes.quietToken == 0 || lanes.quietToken == token);
            if (!match) {
                return;
            }
            job = lanes.quietWatch;
            lanes.quietWatch = null;
            lanes.quietToken = 0;
        }
        if (EventQueue.isDispatchThread()) {
            job.run();
        } else {
            SwingUtilities.invokeLater(job);
        }
    }

    static void written(final GraphModel model) {
        if (model == null) {
            return;
        }
        final String username = usernameOf(model);
        if (username == null) {
            return;
        }
        if (EventQueue.isDispatchThread() || "picture".equals(LANE.get())) {
            submit(lanes(username).model, "model", new Runnable() {
                @Override
                public void run() {
                    written(model);
                }
            });
            return;
        }
        if ("model".equals(LANE.get())) {
            handSave(username, GraphStore.snap(model));
            return;
        }
        Seat seat = SEATS.get(username);
        if (seat == null || seat.connection == null || seat.canvasId == null) {
            return;
        }
        try {
            new GraphStore(seat.connection).save(model, seat.canvasId);
        } catch (SQLException ex) {
            // save reloads the last committed rows
        } catch (RuntimeException ex) {
            // a length fault leaves the prior rows
        }
    }

    /**
     * The method writes every painted id on the active layout.
     *
     * @param pane The pane that holds the seats.
     */
    static void keep(final GraphPane pane) {
        final Seat seat = seatOf(pane);
        if (seat == null) {
            return;
        }
        List<String> ids = pane.paintedIds();
        final List<String[]> rows = new ArrayList<String[]>();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            rows.add(new String[] {
                id,
                Integer.toString(pane.layoutX(id)),
                Integer.toString(pane.layoutY(id))
            });
        }
        final String layout = pane.openLayout();
        pane.holdSeats(layout, rows);
        if (EventQueue.isDispatchThread() || "picture".equals(LANE.get())) {
            final String username = usernameOf(pane);
            submit(lanes(username).vault, "vault", new Runnable() {
                @Override
                public void run() {
                    writeSeats(seat, layout, rows);
                }
            });
            return;
        }
        writeSeats(seat, layout, rows);
    }

    /**
     * The method reads the stored seats of the active layout.
     *
     * @param pane The pane that owns the canvas.
     * @return Each row is the painted id, the x, and the y.
     */
    /** Counts a seat read. The event thread does not move this. */
    private static volatile int seatReads;

    /**
     * The method counts seat reads that entered the vault.
     * The event thread does not move this.
     *
     * @return The return value is that count.
     */
    static int seatReads() {
        return seatReads;
    }

    /**
     * The method reports that this pane already holds a connection.
     *
     * @param pane The pane that owns the canvas.
     * @return The return value is true when a connection is seated.
     */
    static boolean holdsSeat(GraphPane pane) {
        Seat seat = seatOf(pane);
        return seat != null && seat.connection != null;
    }

    static List<String[]> seats(GraphPane pane) {
        List<String[]> empty = new ArrayList<String[]>();
        if (pane == null) {
            return empty;
        }
        // @aa-sdd L40 aetheris-plan-f-385.001.md FINESSE:f-385
        if ("picture".equals(LANE.get())) {
            return pane.heldSeats(pane.openLayout());
        }
        if (EventQueue.isDispatchThread()) {
            if (!pane.knowsSeats(pane.openLayout()) && seatOf(pane) != null && !pane.seatsAsked()) {
                askSeatRead(pane);
            }
            return pane.heldSeats(pane.openLayout());
        }
        String layout = pane.openLayout();
        List<String[]> rows = querySeats(pane, layout);
        if (rows == null) {
            return empty;
        }
        pane.holdSeats(layout, rows);
        return rows;
    }

    /**
     * The method reads one layout on the caller.
     * A failure returns null. An empty layout returns an empty list.
     * The count moves only in this branch.
     *
     * @param pane The pane that owns the canvas.
     * @param layout The layout name is layered, force, or radial.
     * @return The rows, or null when the read fails.
     */
    private static List<String[]> querySeats(GraphPane pane, String layout) {
        Seat seat = seatOf(pane);
        if (seat == null || seat.connection == null || layout == null) {
            return new ArrayList<String[]>();
        }
        seatReads = seatReads + 1;
        try {
            return new GraphStore(seat.connection).readSeats(seat.canvasId, layout);
        } catch (SQLException ex) {
            return null;
        }
    }

    /**
     * The method posts one seat read.
     * The vault lane reads. The picture lane holds the rows and places.
     * A stale epoch drops the rows.
     *
     * @param pane The pane that owns the canvas.
     */
    private static void askSeatRead(final GraphPane pane) {
        pane.markSeatsAsked(true);
        final String username = usernameOf(pane);
        if (username == null) {
            pane.markSeatsAsked(false);
            return;
        }
        final Lanes lanes = lanes(username);
        final int epoch;
        synchronized (lanes) {
            epoch = lanes.epoch;
        }
        final String layout = pane.openLayout();
        submit(lanes.vault, "vault", new Runnable() {
            @Override
            public void run() {
                synchronized (lanes) {
                    if (epoch != lanes.epoch) {
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                pane.markSeatsAsked(false);
                            }
                        });
                        return;
                    }
                }
                List<String[]> rows = querySeats(pane, layout);
                if (rows == null) {
                    rows = new ArrayList<String[]>();
                }
                final List<String[]> landed = rows;
                submit(lanes.picture, "picture", new Runnable() {
                    @Override
                    public void run() {
                        synchronized (lanes) {
                            if (epoch != lanes.epoch) {
                                SwingUtilities.invokeLater(new Runnable() {
                                    @Override
                                    public void run() {
                                        pane.markSeatsAsked(false);
                                    }
                                });
                                return;
                            }
                        }
                        pane.landSeats(layout, landed);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                pane.markSeatsAsked(false);
                                pane.picture().revalidate();
                                pane.repaint();
                            }
                        });
                    }
                });
            }
        });
    }

    /**
     * The method deletes the stored seats of one layout.
     *
     * @param pane The pane that owns the canvas.
     * @param layout The layout name is layered, force, or radial.
     */
    static void drop(final GraphPane pane, final String layout) {
        final Seat seat = seatOf(pane);
        if (seat == null || layout == null) {
            return;
        }
        pane.holdSeats(layout, new ArrayList<String[]>());
        if (EventQueue.isDispatchThread() || "picture".equals(LANE.get())) {
            final String username = usernameOf(pane);
            submit(lanes(username).vault, "vault", new Runnable() {
                @Override
                public void run() {
                    dropSeats(seat, layout);
                }
            });
            return;
        }
        dropSeats(seat, layout);
    }

    private static Seat seatOf(GraphPane pane) {
        if (pane == null) {
            return null;
        }
        String username = null;
        for (Map.Entry<String, GraphPane> entry : PANES.entrySet()) {
            if (entry.getValue() == pane) {
                username = entry.getKey();
                break;
            }
        }
        if (username == null) {
            return null;
        }
        Seat seat = SEATS.get(username);
        if (seat == null || seat.connection == null || seat.canvasId == null) {
            return null;
        }
        return seat;
    }

    /**
     * The method returns the pane this login already keeps.
     * A missing login returns nothing.
     * An empty login returns nothing.
     * A login that has no pane returns nothing.
     * The call does not mint a pane.
     *
     * @param username The login that owns the graph.
     * @return The pane, or null when that login has none.
     */
    // @aa-sdd L40 aetheris-plan-f-346.001.md FINESSE:f-346
    public static GraphPane held(String username) {
        if (username == null || username.isEmpty()) {
            return null;
        }
        return PANES.get(username);
    }

    /**
     * The method fills every held graph with the connected users.
     * A later pane keeps that same list.
     * A null name is skipped.
     * An empty name is skipped.
     * A repeated name is kept once.
     * A null selection clears every pull-down.
     * An empty selection clears every pull-down.
     * A call off the event thread waits for that thread.
     * A call on the event thread fills in line.
     *
     * @param names The names are the connected users.
     * @param selected The selected name is the focused user.
     */
    // @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
    public static void showUsers(List<String> names, String selected) {
        final List<String> copy = new ArrayList<String>();
        if (names != null) {
            for (int i = 0; i < names.size(); i++) {
                String name = names.get(i);
                if (name == null || name.isEmpty() || copy.contains(name)) {
                    continue;
                }
                copy.add(name);
            }
        }
        final String chosen = selected == null ? "" : selected;
        Runnable job = new Runnable() {
            @Override
            public void run() {
                USERS_KNOWN.clear();
                USERS_KNOWN.addAll(copy);
                usersSelected = chosen;
                List<GraphPane> held = new ArrayList<GraphPane>(PANES.values());
                for (int i = 0; i < held.size(); i++) {
                    held.get(i).applyUsers(new ArrayList<String>(USERS_KNOWN), usersSelected);
                }
            }
        };
        if (EventQueue.isDispatchThread()) {
            job.run();
            return;
        }
        SwingUtilities.invokeLater(job);
    }

    /**
     * The method returns the pane for one username.
     * The same username returns the same pane.
     * A null or empty username returns nothing and stores nothing.
     *
     * @param username The login that owns the graph.
     * @param conversation The vault name for that login.
     * @return The pane, or null when the username is missing.
     */
    public static GraphPane pane(String username, Object conversation) {
        if (username == null || username.isEmpty()) {
            return null;
        }
        GraphPane existing = PANES.get(username);
        if (existing != null) {
            return existing;
        }
        GraphModel model = new GraphModel(conversation);
        GraphPane created = new GraphPane(model);
        PANES.put(username, created);
        // @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
        created.applyUsers(new ArrayList<String>(USERS_KNOWN), usersSelected);
        Seat seat = SEATS.get(username);
        if (seat != null && seat.connection != null && seat.canvasId != null) {
            if (EventQueue.isDispatchThread()) {
                Lanes lanes = lanes(username);
                final int epoch;
                synchronized (lanes) {
                    lanes.loading = true;
                    lanes.epoch = lanes.epoch + 1;
                    epoch = lanes.epoch;
                }
                final String canvasId = seat.canvasId;
                final Connection reading = seat.connection;
                submit(lanes.vault, "vault", new Runnable() {
                    @Override
                    public void run() {
                        readCanvas(username, reading, canvasId, epoch, -1);
                    }
                });
            } else {
                final Lanes lanes = lanes(username);
                synchronized (lanes) {
                    // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
                    lanes.loading = true;
                }
                boolean loaded = false;
                try {
                    new GraphStore(seat.connection).load(model, seat.canvasId);
                    loaded = true;
                } catch (SQLException ex) {
                    // the pane is still the login's pane
                }
                if (loaded) {
                    // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
                    if (stillFresh(username, seat.canvasId)) {
                        model.vacant();
                        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
                        seatLaneMood(username, model);
                    }
                    // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
                    noteEmpty(username, seat.canvasId, created);
                }
                created.recallCanvas();
                submit(lanes.model, "model", new Runnable() {
                    @Override
                    public void run() {
                        synchronized (lanes) {
                            lanes.loading = false;
                        }
                        // @aa-sdd L40 aetheris-plan-f-393.001.md FINESSE:f-393
                        noteLoadQuiet(lanes, -1);
                        flushWalk(username);
                    }
                });
            }
        }
        return created;
    }

    /**
     * The method fills an empty graph from the conversation.
     * A model that already holds an aim returns.
     * A model whose every intent is the map phrase is cleared and asked.
     * A pass already in flight returns.
     * The ask runs on the model thread. The first turn is fresh. Each later turn is its own ask.
     * Each passing turn is saved on the vault thread. The picture thread measures that turn.
     * The event thread paints the measured size. The picture paints before the next ask.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     */
    public static void hydrate(final String username, final List<GraphTurn> turns, final GraphDoor door) {
        if (username == null || username.isEmpty() || turns == null || turns.isEmpty()) {
            return;
        }
        if (!"model".equals(LANE.get())) {
            final Lanes lanes = lanes(username);
            final int token;
            synchronized (lanes) {
                token = lanes.haltToken;
            }
            submit(lanes.model, "model", new Runnable() {
                @Override
                public void run() {
                    int now;
                    synchronized (lanes) {
                        now = lanes.haltToken;
                    }
                    if (now != token) {
                        return;
                    }
                    hydrate(username, turns, door);
                }
            });
            return;
        }
        Lanes lanes = lanes(username);
        int token;
        synchronized (lanes) {
            token = lanes.haltToken;
        }
        pass(username, turns, door, false, token, false, false);
    }

    /**
     * The method clears this login's graph and infers the conversation again.
     * A held aim does not stop the walk.
     * Pins, rejects, and feed rows for that canvas go with the clear.
     * A pass already in flight returns.
     * An empty conversation clears the graph and does not ask.
     * A quiet switch drops the mood intents on that clear.
     * The ask runs on the model thread. The first turn is fresh. Each later turn is its own ask.
     * Each passing turn is saved on the vault thread. The picture thread measures that turn.
     * The event thread paints the measured size. The picture paints before the next ask.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     */
    public static void reload(final String username, final List<GraphTurn> turns, final GraphDoor door) {
        if (!"model".equals(LANE.get())) {
            if (username == null || username.isEmpty()) {
                return;
            }
            final Lanes lanes = lanes(username);
            final int token;
            synchronized (lanes) {
                token = lanes.haltToken;
            }
            submit(lanes.model, "model", new Runnable() {
                @Override
                public void run() {
                    int now;
                    synchronized (lanes) {
                        now = lanes.haltToken;
                    }
                    if (now != token) {
                        return;
                    }
                    reload(username, turns, door);
                }
            });
            return;
        }
        if (username == null || username.isEmpty()) {
            return;
        }
        Lanes lanes = lanes(username);
        int token;
        synchronized (lanes) {
            token = lanes.haltToken;
        }
        pass(username, turns, door, true, token, false, false);
    }

    /**
     * The method zeros one canvas graph and arms the per-turn cycle.
     * The model for that canvas is vacated. The vault rows for that canvas go.
     * A walk already in flight finishes its current ask and does not paint over the zero.
     * The next sealed turn on that canvas is opening fresh. Each later sealed turn is opening turn.
     * A read while that zero is still fresh does not pour the deleted aims.
     * A null fallback is closed only when the seat has no connection of its own.
     *
     * @param username The login that owns the graph.
     * @param canvasId The canvas whose graph goes.
     * @param fallback A connection to use when that login has no seated connection. It may be null.
     */
    public static void zero(final String username, final String canvasId, final Connection fallback) { // @aa-sdd PK-1500 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (username == null || username.isEmpty() || canvasId == null || canvasId.isEmpty()) {
            closeQuiet(fallback);
            return;
        }
        final Lanes lanes = lanes(username);
        final int token;
        final int epoch;
        synchronized (lanes) {
            lanes.haltToken = lanes.haltToken + 1;
            lanes.armedTurns = null;
            lanes.armedDoor = null;
            lanes.armedForce = false;
            lanes.armedGrow = false;
            lanes.armedFold = false;
            // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
            lanes.armedCards = new ArrayList<String>();
            lanes.walkingCards = new ArrayList<String>();
            // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
            lanes.loadLeft = 0;
            lanes.born = true;
            lanes.bornCanvas = canvasId;
            // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
            lanes.fresh = true;
            lanes.epoch = lanes.epoch + 1;
            token = lanes.haltToken;
            epoch = lanes.epoch;
        }
        // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
        showPending(username, 0);
        submit(lanes.model, "model", new Runnable() {
            @Override
            public void run() {
                int now;
                synchronized (lanes) {
                    now = lanes.haltToken;
                }
                if (now != token) {
                    closeQuiet(fallback);
                    return;
                }
                Seat seat = SEATS.get(username);
                GraphPane pane = PANES.get(username);
                boolean showing = seat != null && canvasId.equals(seat.canvasId);
                if ((showing || seat == null) && pane != null && pane.model() != null) {
                    pane.model().vacant();
                    pane.rendering(false);
                    // @aa-sdd L40 aetheris-plan-f-463.001.md FINESSE:f-463
                    // Clear Turns replaces a seated mood line. An unborn aim stays off. An empty line leaves none.
                    if (!pane.model().moodNew()) {
                        seatLaneMood(username, pane.model());
                    }
                }
                Connection mine = seat == null ? null : seat.connection;
                final Connection used = mine != null ? mine : fallback;
                final boolean closeAfter = used != null && used != mine;
                if (fallback != null && fallback != used) {
                    closeQuiet(fallback);
                }
                if (used != null) {
                    submit(lanes.vault, "vault", new Runnable() {
                        @Override
                        public void run() {
                            try {
                                new GraphStore(used).deleteCanvas(canvasId);
                            } catch (SQLException ex) {
                                // the memory graph is already empty
                            } finally {
                                if (closeAfter) {
                                    closeQuiet(used);
                                }
                            }
                        }
                    });
                }
                if (showing && pane != null) {
                    submit(lanes.picture, "picture", new Runnable() {
                        @Override
                        public void run() {
                            paintPicture(username, canvasId, epoch, new GraphModel("picture"), true);
                        }
                    });
                }
            }
        });
    }

    /**
     * The method zeros one canvas graph and arms the per-turn cycle.
     * The seated connection deletes the rows. A login with no seat only vacates a showing model.
     *
     * @param username The login that owns the graph.
     * @param canvasId The canvas whose graph goes.
     */
    public static void zero(String username, String canvasId) {
        zero(username, canvasId, null);
    }

    /**
     * The method folds the newest sealed turns into a graph that Clear Turns armed.
     * A login that was not zeroed returns. A different canvas returns.
     * An empty model walks opening fresh, then opening turn for each later turn.
     * A model that already holds an aim walks opening turn for the newest turn only.
     * The ask runs on the model thread. The import walk is not this method.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     */
    public static void grow(final String username, final List<GraphTurn> turns, final GraphDoor door) {
        if (username == null || username.isEmpty() || turns == null || turns.isEmpty() || door == null) {
            return;
        }
        Lanes held;
        synchronized (LANES) {
            held = LANES.get(username);
        }
        if (held == null) {
            return;
        }
        final List<GraphTurn> copy = new ArrayList<GraphTurn>();
        for (int i = 0; i < turns.size(); i++) {
            GraphTurn turn = turns.get(i);
            if (turn != null) {
                copy.add(turn);
            }
        }
        if (copy.isEmpty()) {
            return;
        }
        if (!"model".equals(LANE.get())) {
            final Lanes lanes = held;
            final int token;
            synchronized (lanes) {
                if (!lanes.born) {
                    return;
                }
                token = lanes.haltToken;
            }
            // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
            noteWait(username, copy);
            submit(lanes.model, "model", new Runnable() {
                @Override
                public void run() {
                    int now;
                    synchronized (lanes) {
                        now = lanes.haltToken;
                    }
                    if (now != token) {
                        return;
                    }
                    grow(username, copy, door);
                }
            });
            return;
        }
        final Lanes lanes = held;
        final int token;
        String bornCanvas;
        synchronized (lanes) {
            if (!lanes.born) {
                return;
            }
            token = lanes.haltToken;
            bornCanvas = lanes.bornCanvas;
        }
        Seat seat = SEATS.get(username);
        if (seat == null || seat.canvasId == null || !seat.canvasId.equals(bornCanvas)) {
            return;
        }
        synchronized (PASSING) {
            if (PASSING.containsKey(username)) {
                synchronized (lanes) {
                    if (lanes.haltToken != token) {
                        return;
                    }
                    lanes.armedTurns = copy;
                    lanes.armedDoor = door;
                    lanes.armedForce = false;
                    lanes.armedGrow = true;
                    lanes.armedFold = false;
                    lanes.armedToken = token;
                }
                // @aa-sdd L40 aetheris-plan-f-459.001.md FINESSE:f-459
                noteWait(username, copy);
                return;
            }
        }
        pass(username, copy, door, false, token, true, false);
    }

    /**
     * The method seats the mood line on this login's graph.
     * The footer switch gates the directives.
     * A login that has no pane yet keeps the line until the pane is seated.
     * The aims are seated on the model thread.
     * The picture places a new aim and paints after that seat.
     *
     * @param username The login that owns the graph.
     * @param on The flag is true when the footer switch is on.
     * @param line The saved mood line.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    public static void hearMood(String username, boolean on, String line) {
        if (username == null || username.isEmpty()) {
            return;
        }
        final Lanes lanes = lanes(username);
        final boolean live = on && line != null && line.trim().length() > 0;
        final String kept = line == null ? "" : line;
        synchronized (lanes) {
            lanes.moodOn = live;
            lanes.moodLine = kept;
        }
        final GraphPane pane = PANES.get(username);
        if (pane == null || pane.model() == null) {
            return;
        }
        submit(lanes.model, "model", new Runnable() {
            @Override
            public void run() {
                seatLaneMood(username, pane.model());
                written(pane.model());
                submit(lanes.picture, "picture", new Runnable() {
                    @Override
                    public void run() {
                        GraphPane showing = PANES.get(username);
                        if (showing == null || showing.model() == null) {
                            return;
                        }
                        showing.landPicture(showing.model());
                        showing.picture().measure(showing.model());
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                GraphPane painted = PANES.get(username);
                                if (painted == null) {
                                    return;
                                }
                                painted.picture().revalidate();
                                painted.picture().repaint();
                                painted.repaint();
                            }
                        });
                    }
                });
            }
        });
    }

    /**
     * The method keeps the conversation for a later mapping check.
     * The model seat stays on {@link #hearMood}.
     * A token change while the mood is live asks once.
     * The ask reads the carried window. It does not reload the graph.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief. A null door does not ask.
     */
    public static void mapMood(String username, List<GraphTurn> turns, GraphDoor door) {
        if (username == null || username.isEmpty()) {
            return;
        }
        final Lanes lanes = lanes(username);
        synchronized (lanes) {
            lanes.mapTurns = turns;
            lanes.mapDoor = door;
        }
        submit(lanes.model, "model", new Runnable() {
            @Override
            public void run() {
                considerMap(username);
            }
        });
    }

    /**
     * The method carries the sealed turn onto the model lane.
     * The event thread calls {@link #turns()} and {@link #door()} on that lane.
     * The caller returns before either call.
     * {@link #waitingIds()} may run on the caller. A null list leaves the foot alone.
     */
    public interface Sealed {
        /**
         * The method copies the cards.
         * The model lane calls it. The event thread does not.
         *
         * @return The turns are the conversation, oldest first.
         */
        List<GraphTurn> turns();

        /**
         * The method returns the door for this seal.
         *
         * @return The door sends one brief.
         */
        GraphDoor door();

        /**
         * The method lists the card ids the caller already holds.
         * A null return leaves the foot alone.
         * The card copy stays on the model lane.
         *
         * @return The ids are oldest first, or null.
         */
        // @aa-sdd L40 aetheris-plan-f-459.001.md FINESSE:f-459
        default List<String> waitingIds() {
            return null;
        }
    }

    /**
     * The method posts one sealed turn and returns.
     * The card copy runs on the model lane.
     * The caller does not wait.
     * The ask runs after that copy.
     * A caller that already holds the card ids notes the waiting count before that return.
     *
     * @param username The login that owns the graph.
     * @param sealed The sealed turn supplies the cards and the door. A null value returns.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    // @aa-sdd L40 aetheris-plan-f-459.001.md FINESSE:f-459
    public static void sealPosted(final String username, final Sealed sealed) { // @aa-sdd PK-1519 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (username == null || username.isEmpty() || sealed == null) {
            return;
        }
        List<String> ids = sealed.waitingIds();
        if (ids != null) {
            notePosted(username, ids);
        }
        submit(lanes(username).model, "model", new Runnable() {
            @Override
            public void run() {
                seal(username, sealed.turns(), sealed.door());
            }
        });
    }

    /**
     * The method chooses the walk for one sealed turn.
     * A cleared canvas keeps the fresh walk.
     * A settled graph asks for the newest turn.
     * An empty graph walks opening fresh from the first turn.
     * The ask runs on the model thread.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     */
    // @aa-sdd L40 aetheris-plan-f-342.001.md FINESSE:f-342
    public static void seal(final String username, final List<GraphTurn> turns, final GraphDoor door) {
        if (username == null || username.isEmpty() || turns == null || turns.isEmpty() || door == null) {
            return;
        }
        Lanes held;
        synchronized (LANES) {
            held = LANES.get(username);
        }
        boolean born = false;
        String bornCanvas = null;
        if (held != null) {
            synchronized (held) {
                born = held.born;
                bornCanvas = held.bornCanvas;
            }
        }
        Seat seat = SEATS.get(username);
        if (born && seat != null && seat.canvasId != null && seat.canvasId.equals(bornCanvas)) {
            grow(username, turns, door);
            return;
        }
        fold(username, turns, door);
    }

    /**
     * The method disables the named intents on the seated graph.
     * A login that is not seated returns.
     * A canvas that is not the seated canvas returns.
     * An intent the model does not hold stays as the vault stored it.
     * The ask does not run.
     * The event thread does not save.
     *
     * @param username The login that owns the graph.
     * @param canvasId The canvas whose cards were removed.
     * @param names The intent names those cards anchored.
     */
    // @aa-sdd L40 aetheris-plan-f-343.001.md FINESSE:f-343
    public static void disable(final String username, final String canvasId, final List<String> names) {
        if (username == null || username.isEmpty() || canvasId == null || canvasId.isEmpty()
                || names == null || names.isEmpty()) {
            return;
        }
        Seat seat = SEATS.get(username);
        GraphPane pane = PANES.get(username);
        if (seat == null || pane == null || seat.canvasId == null || !canvasId.equals(seat.canvasId)) {
            return;
        }
        model(username, new Runnable() {
            @Override
            public void run() {
                Seat current = SEATS.get(username);
                GraphPane held = PANES.get(username);
                if (current == null || held == null || held.model() == null
                        || current.canvasId == null || !canvasId.equals(current.canvasId)) {
                    return;
                }
                GraphModel model = held.model();
                boolean marked = false;
                for (int i = 0; i < names.size(); i++) {
                    String name = names.get(i);
                    if (name == null || !model.hasIntent(name)) {
                        continue;
                    }
                    model.seatDisabled(name, true);
                    marked = true;
                }
                if (!marked) {
                    return;
                }
                written(model);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        GraphPane showing = PANES.get(username);
                        if (showing == null) {
                            return;
                        }
                        showing.picture().repaint();
                        showing.inspector().repaint();
                    }
                });
            }
        });
    }

    /**
     * The method folds the newest turn into a graph that already holds an aim.
     * A login that has no pane yet keeps the turns until that pane exists.
     * An empty model walks opening fresh from these turns.
     * A map-phrase model returns and does not ask.
     * A pass already in flight keeps this list for the end of that walk.
     * The ask runs on the model thread. A cleared canvas is not this method.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     */
    // @aa-sdd L40 aetheris-plan-f-342.001.md FINESSE:f-342
    public static void fold(final String username, final List<GraphTurn> turns, final GraphDoor door) {
        if (username == null || username.isEmpty() || turns == null || turns.isEmpty() || door == null) {
            return;
        }
        final List<GraphTurn> copy = new ArrayList<GraphTurn>();
        for (int i = 0; i < turns.size(); i++) {
            GraphTurn turn = turns.get(i);
            if (turn != null) {
                copy.add(turn);
            }
        }
        if (copy.isEmpty()) {
            return;
        }
        final Lanes lanes = lanes(username);
        // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
        if (PANES.get(username) == null) {
            synchronized (lanes) {
                lanes.armedTurns = copy;
                lanes.armedDoor = door;
                lanes.armedForce = false;
                lanes.armedGrow = false;
                lanes.armedFold = true;
                lanes.armedToken = lanes.haltToken;
            }
            return;
        }
        if (!"model".equals(LANE.get())) {
            final int token;
            synchronized (lanes) {
                token = lanes.haltToken;
            }
            // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
            noteWait(username, copy);
            submit(lanes.model, "model", new Runnable() {
                @Override
                public void run() {
                    int now;
                    synchronized (lanes) {
                        now = lanes.haltToken;
                    }
                    if (now != token) {
                        return;
                    }
                    fold(username, copy, door);
                }
            });
            return;
        }
        final int token;
        synchronized (lanes) {
            token = lanes.haltToken;
        }
        synchronized (PASSING) {
            if (PASSING.containsKey(username)) {
                synchronized (lanes) {
                    if (lanes.haltToken != token) {
                        return;
                    }
                    lanes.armedTurns = copy;
                    lanes.armedDoor = door;
                    lanes.armedForce = false;
                    lanes.armedGrow = false;
                    lanes.armedFold = true;
                    lanes.armedToken = token;
                }
                // @aa-sdd L40 aetheris-plan-f-459.001.md FINESSE:f-459
                noteWait(username, copy);
                return;
            }
        }
        pass(username, copy, door, false, token, false, true);
    }

    /**
     * The method stops the live graph load for one login.
     * The ask already in flight is cut. The walk returns.
     * A later ask does not start.
     * The rendering spinner stops when that walk returns.
     * The event thread does not wait for the cut.
     * The three seats stay up. A later reload still asks.
     *
     * @param username The login that owns the graph.
     */
    // @aa-sdd L40 aetheris-plan-f-335.001.md FINESSE:f-335
    public static void halt(String username) {
        if (username == null || username.isEmpty()) {
            return;
        }
        Lanes lanes = lanes(username);
        final Thread walker;
        final GraphDoor live;
        synchronized (lanes) {
            lanes.haltToken = lanes.haltToken + 1;
            lanes.armedTurns = null;
            lanes.armedDoor = null;
            lanes.armedForce = false;
            lanes.armedGrow = false;
            lanes.armedFold = false;
            // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
            lanes.armedCards = new ArrayList<String>();
            lanes.walkingCards = new ArrayList<String>();
            // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
            lanes.loadLeft = 0;
            if (lanes.walking) {
                lanes.epoch = lanes.epoch + 1;
            }
            walker = lanes.walker;
            live = lanes.liveDoor;
        }
        // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
        showPending(username, 0);
        if (walker != null && walker != Thread.currentThread()) {
            walker.interrupt();
        }
        if (live != null) {
            submit(lanes.picture, "picture", new Runnable() {
                @Override
                public void run() {
                    live.halt();
                }
            });
        }
    }

    /**
     * The method stops the live graph load for the login that owns the pane.
     * A pane that is not seated returns.
     *
     * @param pane The pane is that login's graph.
     */
    static void stop(GraphPane pane) {
        halt(usernameOf(pane));
    }

    /**
     * The method reports whether a walk for this login is in flight.
     *
     * @param username The login that owns the graph.
     * @return True while that walk has the seat.
     */
    static boolean passing(String username) {
        synchronized (PASSING) {
            return username != null && PASSING.containsKey(username);
        }
    }

    /**
     * The method reports whether a walk for this pane is in flight.
     * The event thread paints the size the picture thread already measured.
     *
     * @param pane The pane is that login's graph.
     * @return True while that walk has the seat.
     */
    static boolean passing(GraphPane pane) {
        return passing(usernameOf(pane));
    }

    /**
     * The method returns the DSL window this login's graph is holding.
     * A walk in flight returns the text the model is reading.
     * A quiet graph returns the text the last walk left.
     * Another login keeps its own window.
     * An empty name returns an empty string.
     * A login that has not walked returns an empty string.
     *
     * @param username The login that owns the graph.
     * @return The DSL window, or an empty string.
     */
    public static String dslContext(String username) {
        if (username == null || username.isEmpty()) {
            return "";
        }
        Lanes lanes;
        synchronized (LANES) {
            lanes = LANES.get(username);
        }
        if (lanes == null) {
            return "";
        }
        GraphDoor door = null;
        String quiet;
        synchronized (lanes) {
            if (lanes.walking && lanes.liveDoor != null) {
                door = lanes.liveDoor;
            }
            quiet = lanes.dslWindow == null ? "" : lanes.dslWindow;
        }
        if (door != null) {
            String live = door.context();
            if (live != null) {
                return live;
            }
        }
        return quiet;
    }

    /**
     * The method returns the published token count for this login.
     * The model lane wrote it. The caller does not take the session lock.
     * The caller does not count the window.
     * An empty name returns zero.
     * A login that has not walked returns zero.
     *
     * @param username The login that owns the graph.
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    public static int dslHeat(String username) {
        return dslPulse(username)[0];
    }

    /**
     * The method returns the published token count, character count, and row count.
     * The three ints are one read. The caller does not take the session lock.
     * The caller does not count the window.
     * A walk in flight reads the door. A quiet graph reads the last walk.
     * An empty name returns three zeros.
     *
     * @param username The login that owns the graph.
     * @return The return value is tokens, then characters, then rows.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    public static int[] dslPulse(String username) {
        int[] quiet = new int[] {0, 0, 0};
        if (username == null || username.isEmpty()) {
            return quiet;
        }
        Lanes lanes;
        synchronized (LANES) {
            lanes = LANES.get(username);
        }
        if (lanes == null) {
            return quiet;
        }
        GraphDoor door = null;
        synchronized (lanes) {
            if (lanes.walking && lanes.liveDoor != null) {
                door = lanes.liveDoor;
            } else {
                quiet[0] = lanes.dslTokens;
                quiet[1] = lanes.dslChars;
                quiet[2] = lanes.dslBlocks;
            }
        }
        if (door != null) {
            return new int[] {door.heat(), door.heatChars(), door.heatBlocks()};
        }
        return quiet;
    }

    private static void pass(final String username, final List<GraphTurn> turns, final GraphDoor door,
            final boolean force, final int token, final boolean bornWalk, final boolean foldWalk) {
        if (username == null || username.isEmpty() || turns == null || door == null) {
            return;
        }
        final Lanes lanes = lanes(username);
        boolean wait;
        synchronized (lanes) {
            if (lanes.haltToken != token) {
                return;
            }
            wait = lanes.seatPending || lanes.loading;
            if (wait) {
                lanes.armedTurns = turns;
                lanes.armedDoor = door;
                lanes.armedForce = force;
                lanes.armedGrow = bornWalk;
                lanes.armedFold = foldWalk;
                lanes.armedToken = token;
            }
        }
        if (wait) {
            return;
        }
        final GraphPane pane = PANES.get(username);
        if (pane == null || pane.model() == null) {
            // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
            synchronized (lanes) {
                if (lanes.haltToken == token) {
                    lanes.armedTurns = turns;
                    lanes.armedDoor = door;
                    lanes.armedForce = force;
                    lanes.armedGrow = bornWalk;
                    lanes.armedFold = foldWalk;
                    lanes.armedToken = token;
                }
            }
            return;
        }
        final boolean phrase = GraphDslDriver.phraseGraph(pane.model());
        // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
        if (foldWalk && phrase) {
            return;
        }
        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
        if (!bornWalk && !foldWalk && !force && pane.model().intentCount() > 0 && !phrase
                && !pane.model().moodOnly()) {
            return;
        }
        final Seat seat;
        synchronized (lanes) {
            Seat found = SEATS.get(username);
            boolean missing = found == null || found.connection == null || found.canvasId == null;
            if (missing) {
                if (lanes.haltToken == token) {
                    lanes.armedTurns = turns;
                    lanes.armedDoor = door;
                    lanes.armedForce = force;
                    lanes.armedGrow = bornWalk;
                    lanes.armedFold = foldWalk;
                    lanes.armedToken = token;
                }
                return;
            }
            if (bornWalk && (found.canvasId == null || !found.canvasId.equals(lanes.bornCanvas))) {
                return;
            }
            seat = found;
        }
        synchronized (PASSING) {
            if (PASSING.containsKey(username)) {
                return;
            }
            PASSING.put(username, Boolean.TRUE);
        }
        final String canvas = seat.canvasId;
        final boolean clear = !bornWalk && (force || phrase);
        final int epoch;
        boolean committed = false;
        int waiting = 0;
        synchronized (lanes) {
            if (lanes.haltToken == token) {
                lanes.walking = true;
                committed = true;
                // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
                lanes.walkingCards = turnIds(turns);
                lanes.armedCards.removeAll(lanes.walkingCards);
                waiting = pendingCount(lanes);
                if (clear) {
                    lanes.epoch = lanes.epoch + 1;
                }
            }
            epoch = lanes.epoch;
        }
        if (!committed) {
            synchronized (PASSING) {
                PASSING.remove(username);
            }
            return;
        }
        // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
        showPending(username, waiting);
        pane.rendering(true);
        try {
            synchronized (lanes) {
                lanes.walker = Thread.currentThread();
                lanes.liveDoor = door;
            }
            if (clear) {
                // @aa-sdd L40 aetheris-plan-f-400.001.md FINESSE:f-400
                if (force && !pane.model().moodLive()) {
                    pane.model().ignoreMood();
                    // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
                    pane.model().armMoodTurn();
                }
                pane.model().vacant();
                submit(lanes.vault, "vault", new Runnable() {
                    @Override
                    public void run() {
                        try {
                            new GraphStore(seat.connection).deleteCanvas(canvas);
                        } catch (SQLException ex) {
                            // the walk still fills the model
                        }
                    }
                });
                submit(lanes.picture, "picture", new Runnable() {
                    @Override
                    public void run() {
                        paintPicture(username, canvas, epoch, new GraphModel("picture"), true);
                    }
                });
            }
            if (turns.isEmpty()) {
                paintStep(username, canvas, pane, null, epoch);
                return;
            }
            GraphDoor gate = new GraphDoor() {
                @Override
                public String ask(String brief) throws Exception {
                    synchronized (lanes) {
                        if (lanes.haltToken != token) {
                            throw new IllegalStateException("stop");
                        }
                    }
                    return door.ask(brief);
                }

                /**
                 * The method returns the thought the seated door kept.
                 * The halt check stays on the ask. This read follows that ask.
                 *
                 * @return The return value is that thought. It may be empty.
                 */
                // @aa-sdd L40 aetheris-plan-f-334.001.md FINESSE:f-334
                @Override
                public String thought() {
                    return door.thought();
                }

                /**
                 * The method selects the preamble on the door this walk already holds.
                 * The situation ask stays the same.
                 *
                 * @param on The flag is true when this walk sends the fast preamble.
                 */
                // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
                // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
                @Override
                public void fast(boolean on) {
                    door.fast(on);
                }

                /**
                 * The method opens the session on the door this walk already holds.
                 * The next ask sends that door's preamble.
                 */
                // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
                @Override
                public void begin() {
                    door.begin();
                }
            };
            GraphDslDriver.Land step = new GraphDslDriver.Land() {
                @Override
                public void land(final List<String[]> feeds) {
                    paintStep(username, canvas, pane, feeds, epoch);
                }
            };
            // @aa-sdd L40 aetheris-plan-f-325.001.md FINESSE:f-325
            // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
            final boolean fastWalk = pane.fast();
            // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
            GraphDslDriver.Remain remain = new GraphDslDriver.Remain() {
                @Override
                void left(int count) {
                    int shown;
                    synchronized (lanes) {
                        if (lanes.haltToken != token) {
                            lanes.loadLeft = 0;
                            shown = 0;
                        } else {
                            lanes.loadLeft = count;
                            shown = count > 0 ? count : pendingCount(lanes);
                        }
                    }
                    showPending(username, shown);
                }
            };
            GraphDslDriver.grow(pane.model(), turns, gate, step, fastWalk, remain);
            // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
            if (bornWalk && pane.model().intentCount() > 0 && !pane.model().moodOnly()) {
                synchronized (lanes) {
                    if (lanes.haltToken == token) {
                        lanes.fresh = false;
                    }
                }
            }
        } catch (Exception ex) {
            // a door that does not send leaves the graph as it stands
        } finally {
            int settle = -1;
            GraphDoor ended = null;
            synchronized (lanes) {
                if (lanes.walker == Thread.currentThread()) {
                    lanes.walker = null;
                }
                if (lanes.liveDoor == door) {
                    ended = door;
                }
            }
            String window = "";
            int tokens = 0;
            int chars = 0;
            int blocks = 0;
            if (ended != null) {
                // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
                String read = ended.context();
                window = read == null ? "" : read;
                tokens = ended.heat();
                chars = ended.heatChars();
                blocks = ended.heatBlocks();
            }
            synchronized (lanes) {
                if (ended != null && lanes.liveDoor == door) {
                    lanes.dslWindow = window;
                    lanes.dslTokens = tokens;
                    lanes.dslChars = chars;
                    lanes.dslBlocks = blocks;
                    lanes.liveDoor = null;
                }
                lanes.walking = false;
                // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
                lanes.loadLeft = 0;
                waiting = pendingCount(lanes);
                if (lanes.haltToken != token) {
                    settle = lanes.epoch;
                }
            }
            // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
            showPending(username, waiting);
            if (settle >= 0) {
                paintStep(username, canvas, pane, null, settle);
            }
            pane.rendering(false);
            submit(lanes.vault, "vault", new Runnable() {
                @Override
                public void run() {
                    synchronized (PASSING) {
                        PASSING.remove(username);
                    }
                    submit(lanes.model, "model", new Runnable() {
                        @Override
                        public void run() {
                            flushWalk(username);
                        }
                    });
                }
            });
            Thread.interrupted();
        }
    }

    private static void paintStep(final String username, final String canvas, final GraphPane pane,
            final List<String[]> feeds, final int epoch) {
        Lanes lanes = LANES.get(username);
        if (lanes == null) {
            return;
        }
        synchronized (lanes) {
            if (epoch != lanes.epoch) {
                return;
            }
        }
        Seat now = SEATS.get(username);
        if (now == null || !canvas.equals(now.canvasId)) {
            return;
        }
        final GraphStore.Shot shot = GraphStore.snap(pane.model());
        final GraphModel frozen = new GraphModel("picture");
        GraphStore.pour(frozen, shot);
        final List<String[]> copy = new ArrayList<String[]>();
        if (feeds != null) {
            for (int i = 0; i < feeds.size(); i++) {
                String[] row = feeds.get(i);
                if (row == null || row.length < 2) {
                    continue;
                }
                copy.add(new String[] {row[0], row[1]});
            }
        }
        final Connection connection = now.connection;
        submit(lanes.vault, "vault", new Runnable() {
            @Override
            public void run() {
                Seat current = SEATS.get(username);
                if (current == null || !canvas.equals(current.canvasId)) {
                    return;
                }
                synchronized (lanes) {
                    if (epoch != lanes.epoch) {
                        return;
                    }
                }
                try {
                    new GraphStore(connection).saveShot(shot, canvas);
                    writeFeeds(current, copy);
                } catch (SQLException ex) {
                    // the step stays in memory when the desk cannot write it
                } catch (RuntimeException ex) {
                    // a length fault leaves the prior rows
                }
            }
        });
        submit(lanes.picture, "picture", new Runnable() {
            @Override
            public void run() {
                paintPicture(username, canvas, epoch, frozen, true);
            }
        });
    }

    private static void paintPicture(final String username, final String canvas, final int epoch,
            final GraphModel frozen, final boolean shift) {
        Lanes lanes = LANES.get(username);
        final GraphPane pane = PANES.get(username);
        Seat seat = SEATS.get(username);
        if (lanes == null || pane == null || seat == null || !canvas.equals(seat.canvasId)) {
            return;
        }
        synchronized (lanes) {
            if (epoch != lanes.epoch) {
                return;
            }
        }
        if (shift) {
            // @aa-sdd L40 aetheris-plan-f-348.001.md FINESSE:f-348
            pane.landWalk(frozen);
        } else {
            pane.landPicture(frozen);
            pane.forgetWalk();
        }
        // @aa-sdd L40 aetheris-plan-f-326.001.md FINESSE:f-326
        pane.picture().measure(frozen);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Lanes current = LANES.get(username);
                Seat now = SEATS.get(username);
                if (current == null || now == null || !canvas.equals(now.canvasId)) {
                    return;
                }
                Runnable posted = null;
                synchronized (current) {
                    if (epoch != current.epoch) {
                        return;
                    }
                    // @aa-sdd L40 aetheris-plan-f-387.001.md FINESSE:f-387
                    current.landed = true;
                    posted = current.posted;
                    current.posted = null;
                }
                if (shift) {
                    pane.picture().revalidate();
                }
                pane.repaint();
                if (posted != null) {
                    // @aa-sdd L40 aetheris-plan-f-388.001.md FINESSE:f-388
                    SwingUtilities.invokeLater(posted);
                }
            }
        });
    }

    private static void writeFeeds(Seat seat, List<String[]> feeds) {
        if (seat == null || feeds == null) {
            return;
        }
        GraphStore store = new GraphStore(seat.connection);
        for (int i = 0; i < feeds.size(); i++) {
            String[] row = feeds.get(i);
            if (row == null || row.length < 2) {
                continue;
            }
            try {
                if (!store.feedHeld(row[0], row[1])) {
                    store.insertFeed(row[0], row[1], seat.canvasId);
                }
            } catch (SQLException ex) {
                // the node save already landed
            }
        }
    }

    private static void readCanvas(final String username, Connection connection, final String canvasId,
            final int epoch, final int loadToken) {
        final Lanes lanes = lanes(username);
        GraphStore.Shot shot = null;
        List<String[]> layered = new ArrayList<String[]>();
        List<String[]> force = new ArrayList<String[]>();
        List<String[]> radial = new ArrayList<String[]>();
        boolean failed = false;
        try {
            GraphStore store = new GraphStore(connection);
            shot = store.capture(canvasId);
            layered = store.readSeats(canvasId, "layered");
            force = store.readSeats(canvasId, "force");
            radial = store.readSeats(canvasId, "radial");
        } catch (SQLException ex) {
            failed = true;
        }
        final GraphStore.Shot taken = shot;
        final List<String[]> lay = layered;
        final List<String[]> foc = force;
        final List<String[]> rad = radial;
        final boolean miss = failed;
        submit(lanes.model, "model", new Runnable() {
            @Override
            public void run() {
                synchronized (lanes) {
                    lanes.loading = false;
                }
                // @aa-sdd L40 aetheris-plan-f-393.001.md FINESSE:f-393
                noteLoadQuiet(lanes, loadToken);
                boolean current;
                synchronized (lanes) {
                    current = epoch == lanes.epoch;
                }
                Seat now = SEATS.get(username);
                GraphPane pane = PANES.get(username);
                if (!miss && taken != null && current && pane != null && pane.model() != null
                        && now != null && canvasId.equals(now.canvasId)) {
                    // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
                    if (stillFresh(username, canvasId)) {
                        pane.model().vacant();
                        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
                        seatLaneMood(username, pane.model());
                    } else {
                        // @aa-sdd L40 aetheris-plan-f-399.001.md FINESSE:f-399
                        pane.model().ignoreMood();
                        GraphStore.pour(pane.model(), taken);
                    }
                    // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
                    noteEmpty(username, canvasId, pane);
                    final boolean opened = stillFresh(username, canvasId);
                    if (opened) {
                        List<String[]> none = new ArrayList<String[]>();
                        pane.holdSeats("layered", none);
                        pane.holdSeats("force", none);
                        pane.holdSeats("radial", none);
                    } else {
                        pane.holdSeats("layered", lay);
                        pane.holdSeats("force", foc);
                        pane.holdSeats("radial", rad);
                    }
                    final GraphModel frozen = new GraphModel("picture");
                    if (opened) {
                        GraphStore.pour(frozen, GraphStore.snap(pane.model()));
                    } else {
                        GraphStore.pour(frozen, taken);
                    }
                    submit(lanes.picture, "picture", new Runnable() {
                        @Override
                        public void run() {
                            paintPicture(username, canvasId, epoch, frozen, opened);
                        }
                    });
                }
                flushWalk(username);
            }
        });
    }

    private static void flushWalk(String username) {
        Lanes lanes = LANES.get(username);
        if (lanes == null) {
            return;
        }
        boolean hold;
        synchronized (lanes) {
            hold = lanes.mapHold;
        }
        if (hold) {
            considerMap(username);
        }
        tryMap(username);
        List<GraphTurn> turns;
        GraphDoor door;
        boolean force;
        boolean growWalk = false;
        boolean foldWalk = false;
        int token;
        synchronized (lanes) {
            if (lanes.seatPending || lanes.loading || lanes.armedDoor == null) {
                return;
            }
            if (lanes.armedToken != lanes.haltToken) {
                lanes.armedTurns = null;
                lanes.armedDoor = null;
                lanes.armedForce = false;
                lanes.armedGrow = false;
                lanes.armedFold = false;
                return;
            }
            turns = lanes.armedTurns;
            door = lanes.armedDoor;
            force = lanes.armedForce;
            token = lanes.armedToken;
            growWalk = lanes.armedGrow;
            foldWalk = lanes.armedFold;
            lanes.armedTurns = null;
            lanes.armedDoor = null;
            lanes.armedForce = false;
            lanes.armedGrow = false;
            lanes.armedFold = false;
        }
        if (growWalk) {
            grow(username, turns, door);
        } else if (foldWalk) {
            fold(username, turns, door);
        } else {
            pass(username, turns, door, force, token, false, false);
        }
    }

    private static void handSave(final String username, final GraphStore.Shot shot) {
        if (shot == null) {
            return;
        }
        Seat seat = SEATS.get(username);
        if (seat == null || seat.connection == null || seat.canvasId == null) {
            return;
        }
        final Lanes lanes = lanes(username);
        final Connection connection = seat.connection;
        final String canvas = seat.canvasId;
        final int epoch;
        synchronized (lanes) {
            epoch = lanes.epoch;
        }
        submit(lanes.vault, "vault", new Runnable() {
            @Override
            public void run() {
                Seat now = SEATS.get(username);
                if (now == null || !canvas.equals(now.canvasId)) {
                    return;
                }
                synchronized (lanes) {
                    if (epoch != lanes.epoch) {
                        return;
                    }
                }
                try {
                    new GraphStore(connection).saveShot(shot, canvas);
                } catch (SQLException ex) {
                    // the step stays in memory when the desk cannot write it
                } catch (RuntimeException ex) {
                    // a length fault leaves the prior rows
                }
            }
        });
    }

    private static void writeSeats(Seat seat, String layout, List<String[]> rows) {
        try {
            new GraphStore(seat.connection).keep(seat.canvasId, layout, rows);
        } catch (SQLException ex) {
            // the picture keeps the seats in memory
        } catch (RuntimeException ex) {
            // a length fault leaves the prior rows
        }
    }

    private static void dropSeats(Seat seat, String layout) {
        try {
            new GraphStore(seat.connection).dropLayout(seat.canvasId, layout);
        } catch (SQLException ex) {
            // the next place still runs
        }
    }

    private static void submit(ExecutorService exec, final String lane, final Runnable job) {
        if (job == null || exec == null) {
            return;
        }
        if (lane.equals(LANE.get())) {
            job.run();
            return;
        }
        exec.execute(new Runnable() {
            @Override
            public void run() {
                LANE.set(lane);
                try {
                    job.run();
                } finally {
                    LANE.remove();
                }
            }
        });
    }

    private static Lanes lanes(String username) {
        synchronized (LANES) {
            Lanes lanes = LANES.get(username);
            if (lanes == null) {
                lanes = new Lanes(username);
                LANES.put(username, lanes);
            }
            return lanes;
        }
    }

    private static String usernameOf(GraphPane pane) {
        if (pane == null) {
            return null;
        }
        for (Map.Entry<String, GraphPane> entry : PANES.entrySet()) {
            if (entry.getValue() == pane) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static String usernameOf(GraphModel model) {
        if (model == null) {
            return null;
        }
        for (Map.Entry<String, GraphPane> entry : PANES.entrySet()) {
            GraphPane pane = entry.getValue();
            if (pane != null && pane.model() == model) {
                return entry.getKey();
            }
        }
        return null;
    }

    /**
     * The method seats the line this login already heard.
     * A blank line leaves the aims as they stand only when none were seated.
     * The call runs on the thread that already holds the model.
     *
     * @param username The login that owns the graph.
     * @param model The model receives the mood words.
     */
    // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
    private static void seatLaneMood(String username, GraphModel model) {
        if (username == null || model == null) {
            return;
        }
        Lanes lanes = lanes(username);
        boolean on;
        String line;
        synchronized (lanes) {
            on = lanes.moodOn;
            line = lanes.moodLine;
        }
        if (line == null) {
            line = "";
        }
        model.seatMood(GraphModel.moodWords(line), on, line);
    }

    /**
     * The method asks once when the mood words changed and the switch is live.
     * The first seat records the words.
     * A quiet switch records the words and does not ask.
     * A walk already in flight keeps the check until that walk ends.
     *
     * @param username The login that owns the graph.
     */
    private static void considerMap(String username) {
        GraphPane pane = PANES.get(username);
        Lanes lanes = lanes(username);
        if (pane == null || pane.model() == null) {
            synchronized (lanes) {
                lanes.mapHold = true;
            }
            return;
        }
        List<String> aims = pane.model().moodAimIds();
        boolean live = pane.model().moodLive();
        // @aa-sdd L40 aetheris-plan-f-402.001.md FINESSE:f-402
        if (pane.model().moodNew()) {
            synchronized (lanes) {
                lanes.moodSeen = true;
                lanes.mappedAims = aims;
                lanes.mapHold = false;
                lanes.mapDue = false;
            }
            return;
        }
        boolean seen;
        List<String> prior;
        synchronized (lanes) {
            seen = lanes.moodSeen;
            prior = lanes.mappedAims;
        }
        if (!seen) {
            synchronized (lanes) {
                lanes.moodSeen = true;
                lanes.mappedAims = aims;
                lanes.mapHold = false;
                lanes.mapDue = false;
            }
            return;
        }
        boolean ask = GraphDslDriver.moodMapAsk(true, prior, aims, live);
        // @aa-sdd L40 aetheris-plan-f-463.001.md FINESSE:f-463
        // An empty graph or a mood-only graph replaces the nodes and does not ask.
        if (pane.model().intentCount() == 0 || pane.model().moodOnly()) {
            ask = false;
        }
        synchronized (lanes) {
            lanes.mappedAims = aims;
            lanes.mapDue = ask;
            lanes.mapHold = false;
        }
        if (ask) {
            tryMap(username);
        }
    }

    /**
     * The method sends the mapping check when the walk is quiet.
     * A walk already in flight leaves the check armed.
     * An empty carried window leaves the model as the seat left it.
     *
     * @param username The login that owns the graph.
     */
    private static void tryMap(String username) {
        Lanes lanes = LANES.get(username);
        if (lanes == null) {
            return;
        }
        synchronized (PASSING) {
            if (PASSING.containsKey(username)) {
                return;
            }
        }
        List<GraphTurn> turns;
        GraphDoor door;
        synchronized (lanes) {
            if (!lanes.mapDue || lanes.walking) {
                return;
            }
            lanes.mapDue = false;
            turns = lanes.mapTurns;
            door = lanes.mapDoor;
        }
        GraphPane pane = PANES.get(username);
        if (pane == null || pane.model() == null || turns == null || door == null) {
            return;
        }
        if (GraphDslDriver.mapWindow(turns).isEmpty()) {
            return;
        }
        // @aa-sdd L40 aetheris-plan-f-419.001.md FINESSE:f-419
        pane.rendering(true);
        try {
            GraphDslDriver.mapCheck(pane.model(), turns, door, null, pane.fast());
        } catch (Exception ex) {
            // a door that does not send leaves the graph as it stands
        } finally {
            pane.rendering(false);
        }
        paintMood(username);
    }

    /**
     * The method paints the picture after a mapping check.
     * The call runs off the event thread.
     *
     * @param username The login that owns the graph.
     */
    private static void paintMood(final String username) {
        final Lanes lanes = lanes(username);
        submit(lanes.picture, "picture", new Runnable() {
            @Override
            public void run() {
                GraphPane showing = PANES.get(username);
                if (showing == null || showing.model() == null) {
                    return;
                }
                showing.landPicture(showing.model());
                showing.picture().measure(showing.model());
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        GraphPane painted = PANES.get(username);
                        if (painted == null) {
                            return;
                        }
                        painted.picture().revalidate();
                        painted.picture().repaint();
                        painted.repaint();
                    }
                });
            }
        });
    }

    /**
     * The method marks an empty seated canvas as born.
     * A model that already holds an aim is not born.
     * The first sealed turn on a born canvas walks opening fresh.
     * Another login's lanes stay as they are.
     *
     * @param username The login that owns the graph.
     * @param canvasId The canvas that was just poured.
     * @param pane The pane is that login's graph.
     */
    // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
    private static void noteEmpty(String username, String canvasId, GraphPane pane) { // @aa-sdd PK-1488 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (username == null || canvasId == null || pane == null || pane.model() == null) {
            return;
        }
        // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
        boolean empty = pane.model().intentCount() == 0 || pane.model().moodOnly();
        Lanes lanes = lanes(username);
        synchronized (lanes) {
            // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
            if (lanes.fresh && canvasId.equals(lanes.bornCanvas)) {
                lanes.born = true;
                lanes.bornCanvas = canvasId;
                return;
            }
            if (lanes.fresh) {
                return;
            }
            lanes.born = empty;
            lanes.bornCanvas = empty ? canvasId : null;
        }
    }

    /**
     * The method reports a canvas whose zero is still the start.
     * A later read does not pour the aims that zero deleted.
     * Mood seeds stay when that line is seated.
     * A walk that accepts a real aim ends this hold.
     *
     * @param username The login that owns the graph.
     * @param canvasId The canvas the read is pouring.
     * @return True when that canvas is still the cleared start.
     */
    // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
    /**
     * The method keeps the turns that are waiting behind a live walk.
     * A quiet lane leaves the count alone.
     * The inspector foot shows that count.
     * A count of zero hides the row.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the sealed conversation, oldest first.
     */
    // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
    // @aa-sdd L40 aetheris-plan-f-459.001.md FINESSE:f-459
    private static void noteWait(String username, List<GraphTurn> turns) {
        notePosted(username, turnIds(turns));
    }

    /**
     * The method keeps the card ids that are waiting behind a live walk.
     * A quiet lane leaves the count alone.
     * A load that still has turns left keeps that countdown.
     * Any other live walk shows the ids that are not in that walk.
     *
     * @param username The login that owns the graph.
     * @param ids The ids are the sealed cards, oldest first. A null list returns.
     */
    // @aa-sdd L40 aetheris-plan-f-459.001.md FINESSE:f-459
    private static void notePosted(String username, List<String> ids) { // @aa-sdd PK-1510 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (username == null || username.isEmpty() || ids == null) {
            return;
        }
        Lanes lanes = lanes(username);
        boolean passing;
        synchronized (PASSING) {
            passing = PASSING.containsKey(username);
        }
        int count;
        synchronized (lanes) {
            if (!lanes.walking && !passing) {
                return;
            }
            lanes.armedCards = distinctIds(ids);
            // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
            count = lanes.loadLeft > 0 ? lanes.loadLeft : pendingCount(lanes);
        }
        showPending(username, count);
    }

    /**
     * The method keeps one copy of each id.
     * A blank id is left out.
     *
     * @param ids The ids are oldest first.
     * @return The return value is those ids.
     */
    // @aa-sdd L40 aetheris-plan-f-459.001.md FINESSE:f-459
    private static List<String> distinctIds(List<String> ids) {
        List<String> kept = new ArrayList<String>();
        if (ids == null) {
            return kept;
        }
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (id == null || id.length() == 0 || kept.contains(id)) {
                continue;
            }
            kept.add(id);
        }
        return kept;
    }

    /**
     * The method reports how many armed turns are not in the live walk.
     * The caller holds the lane lock.
     *
     * @param lanes The lanes belong to one login.
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
    private static int pendingCount(Lanes lanes) {
        int count = 0;
        for (int i = 0; i < lanes.armedCards.size(); i++) {
            if (!lanes.walkingCards.contains(lanes.armedCards.get(i))) {
                count++;
            }
        }
        return count;
    }

    /**
     * The method collects one id for each turn.
     * A card id wins. An empty card uses the protocol label.
     * A blank id is left out. A repeated id is left out.
     *
     * @param turns The turns are oldest first.
     * @return The return value is those ids.
     */
    // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
    private static List<String> turnIds(List<GraphTurn> turns) {
        List<String> ids = new ArrayList<String>();
        if (turns == null) {
            return ids;
        }
        for (int i = 0; i < turns.size(); i++) {
            GraphTurn turn = turns.get(i);
            if (turn == null) {
                continue;
            }
            String id = turn.card();
            if (id == null || id.length() == 0) {
                id = turn.label();
            }
            if (id == null || id.length() == 0 || ids.contains(id)) {
                continue;
            }
            ids.add(id);
        }
        return ids;
    }

    /**
     * The method posts the waiting count onto the login's inspector.
     * A missing pane returns.
     * The event thread seats the row.
     *
     * @param username The login that owns the graph.
     * @param count The count is the number of turns waiting for a walk.
     */
    // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
    private static void showPending(final String username, final int count) { // @aa-sdd PK-1501 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        final GraphPane pane = PANES.get(username);
        if (pane == null) {
            return;
        }
        if (EventQueue.isDispatchThread()) {
            pane.pendingUpdates(count);
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                GraphPane showing = PANES.get(username);
                if (showing == null) {
                    return;
                }
                showing.pendingUpdates(count);
            }
        });
    }

    private static boolean stillFresh(String username, String canvasId) {
        if (username == null || canvasId == null) {
            return false;
        }
        Lanes lanes = lanes(username);
        synchronized (lanes) {
            return lanes.fresh && canvasId.equals(lanes.bornCanvas);
        }
    }

    /**
     * The method reports a connection another login still holds.
     * This login's own seat is not that hold.
     * A shared connection is left open when this seat lets it go.
     *
     * @param username The login that is taking a new connection.
     * @param connection The connection this seat used to hold.
     * @return The return value is true when another login's seat is that connection.
     */
    // @aa-sdd L40 aetheris-plan-f-358.001.md FINESSE:f-358
    private static boolean heldByOther(String username, Connection connection) {
        if (connection == null) {
            return false;
        }
        for (Map.Entry<String, Seat> entry : SEATS.entrySet()) {
            if (username.equals(entry.getKey())) {
                continue;
            }
            Seat other = entry.getValue();
            if (other != null && other.connection == connection) {
                return true;
            }
        }
        return false;
    }

    private static boolean open(Connection connection) {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException ex) {
            return false;
        }
    }

    private static void closeQuiet(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException ex) {
            // the pool takes the connection back on a later borrow
        }
    }

    private static final class Seat {
        private final Connection connection;
        private final String canvasId;

        private Seat(Connection connection, String canvasId) {
            this.connection = connection;
            this.canvasId = canvasId;
        }
    }

    /**
     * One login keeps three serial seats.
     * The model seat parses and asks. The vault seat reads and writes. The picture seat places.
     * None of them is the event thread.
     */
    private static final class Lanes {
        private final ExecutorService model;
        private final ExecutorService vault;
        private final ExecutorService picture;
        private int epoch;
        private int haltToken;
        private boolean walking;
        private Thread walker;
        private GraphDoor liveDoor;
        private String dslWindow = "";
        // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
        private int dslTokens;
        private int dslChars;
        private int dslBlocks;
        private boolean loading;
        private boolean seatPending;
        private List<GraphTurn> armedTurns;
        private GraphDoor armedDoor;
        private boolean armedForce;
        private boolean armedGrow;
        private boolean armedFold;
        private int armedToken;
        private boolean born;
        private String bornCanvas;
        // @aa-sdd L40 aetheris-plan-f-370.001.md FINESSE:f-370
        private boolean fresh;
        // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
        private List<String> walkingCards = new ArrayList<String>();
        private List<String> armedCards = new ArrayList<String>();
        // @aa-sdd L40 aetheris-plan-f-380.001.md FINESSE:f-380
        private int loadLeft;
        private boolean moodOn;
        private String moodLine = "";
        private boolean moodSeen;
        private List<String> mappedAims = new ArrayList<String>();
        private boolean mapDue;
        private boolean mapHold;
        private List<GraphTurn> mapTurns;
        private GraphDoor mapDoor;
        // @aa-sdd L40 aetheris-plan-f-387.001.md FINESSE:f-387
        private Runnable posted;
        private boolean landed;
        // @aa-sdd L40 aetheris-plan-f-393.001.md FINESSE:f-393
        private int loadToken;
        private int quietToken;
        private boolean openedLoad;
        private Runnable quietWatch;

        private Lanes(String username) {
            this.model = lane("graph-model-" + username);
            this.vault = lane("graph-vault-" + username);
            this.picture = lane("graph-picture-" + username);
        }

        private static ExecutorService lane(final String name) {
            return Executors.newSingleThreadExecutor(new ThreadFactory() {
                @Override
                public Thread newThread(Runnable runnable) {
                    Thread thread = new Thread(runnable, name);
                    thread.setDaemon(true);
                    return thread;
                }
            });
        }
    }
}

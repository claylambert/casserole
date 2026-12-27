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
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import org.casserole.llm.GrokLlmService;

/**
 * Each login keeps one graph.
 * A different login keeps a different pane and a different model.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1474 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphDesk {

    private static final Map<String, GraphPane> PANES = new LinkedHashMap<>();
    private static final List<String> USERS_KNOWN = new ArrayList<String>();
    private static String usersSelected = "";
    private static final Map<String, Seat> SEATS = new LinkedHashMap<>();
    private static final Map<String, Boolean> PASSING = new LinkedHashMap<>();
    private static final Map<String, Lanes> LANES = new LinkedHashMap<>();
    private static final ThreadLocal<String> LANE = new ThreadLocal<String>();
    /** The notice paints an unhandled walk failure. A stop does not call it. */
    private static volatile Consumer<String> redNotice;

    /**
     * The constructor keeps callers from building a desk.
     * The shelves are static.
     * No pane, seat, or lane is created.
     */
    private GraphDesk() {
    }

    /**
     * The method seats the red notice for a walk that cannot handle a failure.
     * A null consumer clears the seat. A stop does not call the consumer.
     *
     * @param notice The notice paints the red line. The value may be null.
     */
    public static void seatRed(Consumer<String> notice) {
        redNotice = notice;
    }

    /**
     * The method reports a stop the walk already handles.
     * {@link GrokLlmService.CallStopped}, a cancellation, an interrupt, and the message {@code stop} are quiet.
     * The cause chain is read. Any other failure returns false.
     *
     * @param ex The exception is the caught failure. The value may be null.
     * @return The return value is true when the failure is a stop.
     */
    static boolean quietStop(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof GrokLlmService.CallStopped) {
                return true;
            }
            if (current instanceof CancellationException) {
                return true;
            }
            if (current instanceof InterruptedException) {
                return true;
            }
            if ("stop".equals(current.getMessage())) {
                return true;
            }
            Throwable next = current.getCause();
            if (next == current) {
                return false;
            }
            current = next;
        }
        return false;
    }

    /**
     * The method builds the red line for one failure.
     * A null exception, or an empty message, becomes {@code execute failed}.
     * A carriage return becomes a space. A newline becomes a space.
     *
     * @param ex The exception is the failure. The value may be null.
     * @return The return value is one line.
     */
    static String redText(Exception ex) {
        String text = ex == null || ex.getMessage() == null ? "" : ex.getMessage();
        text = text.replace('\r', ' ').replace('\n', ' ').trim();
        if (text.length() == 0) {
            text = "execute failed";
        }
        return text;
    }

    /**
     * The method paints one unhandled failure.
     * A stop returns. A missing notice returns. Any other failure is handed to the seated notice.
     *
     * @param ex The exception is the failure. The value may be null.
     */
    static void showRed(Exception ex) { // @aa-sdd PK-1524 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (quietStop(ex)) {
            return;
        }
        Consumer<String> notice = redNotice;
        if (notice == null) {
            return;
        }
        notice.accept(redText(ex));
    }

    /**
     * The method marks a vault seat as on the way.
     * A null username returns. An empty username returns. The lanes stay as they are.
     * Any other login takes its lanes and sets the pending-seat flag.
     * The event thread calls this before the vault thread borrows.
     * This call does not borrow a connection and does not start a walk.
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
     * A null job returns. A null or empty username returns. No lane is taken and the job is not run.
     * Any other call submits the job on that login's model lane.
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
     * A null job returns. A null or empty username returns. No lane is taken and the job is not run.
     * Any other call submits the job on that login's vault lane.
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
     * A null job returns. A null or empty username returns. The posted job stays as it is.
     * A picture that has already posted clears the stored job and posts this job as the next event.
     * The caller returns first.
     * A picture that has not posted keeps one job.
     * A later call replaces that job.
     * The picture thread does not run the job.
     *
     * @param username The login that owns the graph.
     * @param job The job runs on the event thread. It may be null.
     */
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
        SwingUtilities.invokeLater(job);
    }

    /**
     * The method runs one settle on the picture thread.
     * A null job returns and starts no thread.
     * A pane the desk does not keep starts one daemon thread named graph-picture and returns.
     * That call still leaves the event thread.
     * A kept pane submits the job on that login's picture lane.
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
     * A null connection and a null or empty username returns. Nothing is closed.
     * A null connection for a real login clears the pending seat and the opened-load flag, then posts a walk flush on the model lane.
     * That path releases the hold and does not borrow.
     * A null or empty username, or a null or empty canvas, closes the connection this call brought and returns. The shelf is not written.
     * The shelf stays keyed by username.
     * A login with no prior seat stores the connection this call brought and does not close it.
     * A different canvas takes the connection this call brought.
     * The prior connection is closed when it is a different object and another login does not still hold it.
     * The same canvas keeps an open connection it already holds. A different connection brought for that canvas is closed.
     * A same canvas whose prior connection is already closed takes the connection this call brought and does not load.
     * A connection another login still holds is not closed.
     * The pending seat and the opened-load flag are cleared, and the new seat is stored.
     * When the canvas did not change, or the login has no pane, or that pane has no model, a walk flush runs on the model lane and this call returns.
     * A changed canvas that already has a model, called off the event thread and off the vault lane, loads on the caller.
     * That path marks the lanes as loading, takes the next load token, and sets the opened-load flag before the read.
     * A load that lands while the canvas is still fresh vacates the model and seats the mood line.
     * A load that lands notes the born canvas, recalls the canvas, and repaints.
     * The model lane then clears the loading flag, notes the quiet read, and flushes the walk.
     * A failed load leaves the pane's shelf until a later load. The recall and the repaint still run.
     * Every other changed canvas with a model marks the lanes as loading, bumps the epoch, sets the opened-load flag, and posts the read on the vault lane.
     * The event thread enqueues that load and returns.
     * A call already on the vault lane runs that read in line.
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
                /**
                 * The method flushes an armed walk after a null connection releases the hold.
                 * It calls the flush for this login.
                 * It does not load a canvas and it does not close a connection.
                 */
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
                lanes.loading = true;
                lanes.loadToken = lanes.loadToken + 1;
                lanes.openedLoad = true;
            }
            inlineToken = lanes.loadToken;
            SEATS.put(username, new Seat(held, canvasId));
        }
        if (!changed || pane == null || pane.model() == null) {
            submit(lanes.model, "model", new Runnable() {
                /**
                 * The method flushes an armed walk after the seat is stored and no load is required.
                 * It calls the flush for this login.
                 * It does not read the vault.
                 */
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
                if (stillFresh(username, canvasId)) {
                    pane.model().vacant();
                    seatLaneMood(username, pane.model());
                }
                noteEmpty(username, canvasId, pane);
            }
            pane.recallCanvas();
            pane.repaint();
            submit(lanes.model, "model", new Runnable() {
                /**
                 * The method clears the loading flag after an inline load.
                 * It notes the quiet read for this load token and then flushes an armed walk.
                 * A watch for a different token is left in place.
                 */
                @Override
                public void run() {
                    synchronized (lanes) {
                        lanes.loading = false;
                    }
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
            /**
             * The method reads the seated canvas on the vault lane.
             * It calls the canvas read with this epoch and this load token.
             * It does not paint. The model lane pours after the read.
             */
            @Override
            public void run() {
                readCanvas(username, reading, canvasId, epoch, asyncToken);
            }
        });
    }

    /**
     * The method runs one job when this login's vault read is quiet.
     * A null or empty username returns. The watch stays as it is.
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
     * A lane with no watch returns. Nothing is posted.
     * A token of {@code -1} is a read this seat did not start.
     * A watch for a seat token ignores that read. The watch stays.
     * A watch whose token is {@code 0} accepts the next quiet.
     * A match takes the job, clears the watch, and runs the job on the event thread.
     * A call already on the event thread runs the job in line.
     *
     * @param lanes The login lanes.
     * @param token The read that went quiet.
     */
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

    /**
     * The method saves one model for the login that keeps it.
     * A null model returns. Nothing is saved.
     * A model the desk does not keep returns. Nothing is saved.
     * The event thread posts the save again on the model lane and returns.
     * The picture lane does the same. Neither thread writes the vault.
     * The model lane takes a snapshot and posts that snapshot to the vault. It does not write on the model thread.
     * Any other caller writes through the seated connection when that seat has a connection and a canvas.
     * A missing seat returns. The model stays in memory.
     * A driver failure is caught. The save reloads the last committed rows into the model.
     * A length fault is caught and leaves the prior rows.
     *
     * @param model The model that holds the graph.
     */
    public static void written(final GraphModel model) {
        if (model == null) {
            return;
        }
        final String username = usernameOf(model);
        if (username == null) {
            return;
        }
        if (EventQueue.isDispatchThread() || "picture".equals(LANE.get())) {
            submit(lanes(username).model, "model", new Runnable() {
                /**
                 * The method moves a save off the event thread or the picture lane.
                 * It calls the save again on the model lane.
                 * It does not write the vault on this thread.
                 */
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
     * A pane with no seated connection returns. The vault is not written.
     * Each painted id is stored with that id's layout x and layout y.
     * Those rows are held on the pane for the open layout.
     * The event thread posts the write on the vault lane and returns.
     * The picture lane posts the write on the vault lane and returns.
     * Any other caller writes the rows on this thread.
     * The model is not saved.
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
                /**
                 * The method writes the held seat rows on the vault lane.
                 * It calls the seat write for this layout and these rows.
                 * It does not change the pane. The pane already holds the rows.
                 */
                @Override
                public void run() {
                    writeSeats(seat, layout, rows);
                }
            });
            return;
        }
        writeSeats(seat, layout, rows);
    }

    /** Counts a seat read. The event thread does not move this. */
    private static volatile int seatReads;

    /**
     * The method returns the count of seat reads that entered the vault.
     * The call reads the counter and does not add to it.
     * The event thread does not move this.
     * The vault is not read.
     *
     * @return The return value is that count.
     */
    static int seatReads() {
        return seatReads;
    }

    /**
     * The method reports that this pane already holds a connection.
     * The seat is looked up for the pane.
     * A null pane returns false. A pane with no connection returns false.
     * The connection is not borrowed and not closed.
     *
     * @param pane The pane that owns the canvas.
     * @return The return value is true when a connection is seated.
     */
    static boolean holdsSeat(GraphPane pane) {
        Seat seat = seatOf(pane);
        return seat != null && seat.connection != null;
    }

    /**
     * The method reads the stored seats of the active layout.
     * A null pane returns an empty list.
     * The picture lane returns the rows the pane already holds. It does not read the vault.
     * The event thread returns the held rows.
     * When that thread's pane does not know the layout, a seat exists, and no read has been asked, one vault read is posted and the held rows are still what returns.
     * Any other caller reads the layout on this thread.
     * A failed read returns an empty list and does not replace the held rows.
     * A read that lands is held on the pane and returned.
     *
     * @param pane The pane that owns the canvas.
     * @return Each row is the painted id, the x, and the y. A missing pane returns an empty list.
     */
    static List<String[]> seats(GraphPane pane) {
        List<String[]> empty = new ArrayList<String[]>();
        if (pane == null) {
            return empty;
        }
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
     * A pane with no seat, or a null layout, returns an empty list and does not count.
     * The count moves before the read, including a read that fails.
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
     * The asked flag is set before the post.
     * A pane the desk does not keep clears that flag and returns. No read is posted.
     * The epoch and the open layout are captured.
     * The vault lane reads. A stale epoch posts the event thread to clear the asked flag and drops the read.
     * A null read becomes an empty list.
     * The picture lane holds the rows and places them when the epoch still matches.
     * A stale epoch on the picture lane clears the asked flag and does not land the rows.
     * The event thread clears the asked flag, revalidates, and repaints after a land.
     * This call returns before the read.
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
            /**
             * The method reads one layout on the vault lane and posts the land.
             * A stale epoch posts the event thread to clear the asked flag and returns. The rows are not read.
             * Otherwise the layout is read on this lane. A null read becomes an empty list.
             * The picture lane is posted to land those rows.
             * This lane does not land the rows and it does not repaint.
             */
            @Override
            public void run() {
                synchronized (lanes) {
                    if (epoch != lanes.epoch) {
                        SwingUtilities.invokeLater(new Runnable() {
                            /**
                             * The method clears the asked flag after a stale vault epoch.
                             * It clears that flag on the event thread and returns.
                             * It does not read the vault and it does not land rows.
                             */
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
                    /**
                     * The method lands seat rows on the picture lane.
                     * A stale epoch posts the event thread to clear the asked flag and returns. The held rows stay as they were.
                     * A current epoch lands the rows for this layout.
                     * The event thread is then posted to clear the asked flag, revalidate, and repaint.
                     * This lane does not repaint.
                     */
                    @Override
                    public void run() {
                        synchronized (lanes) {
                            if (epoch != lanes.epoch) {
                                SwingUtilities.invokeLater(new Runnable() {
                                    /**
                                     * The method clears the asked flag after a stale picture epoch.
                                     * It clears that flag on the event thread and returns.
                                     * It does not land rows and it does not repaint.
                                     */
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
                            /**
                             * The method finishes a seat land on the event thread.
                             * It clears the asked flag, revalidates the picture, and repaints the pane.
                             * It does not read the vault.
                             */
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
     * A pane with no seated connection returns. A null layout returns. The vault is not written.
     * The pane holds an empty list for that layout.
     * The event thread posts the delete on the vault lane and returns.
     * The picture lane posts the delete on the vault lane and returns.
     * Any other caller deletes on this thread.
     * Other layouts stay as they are.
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
                /**
                 * The method deletes one layout on the vault lane.
                 * It calls the layout delete for this seat.
                 * It does not clear the pane. The pane already holds an empty list.
                 */
                @Override
                public void run() {
                    dropSeats(seat, layout);
                }
            });
            return;
        }
        dropSeats(seat, layout);
    }

    /**
     * The method finds the seated connection for one pane.
     * A null pane returns null.
     * The pane map is scanned for the same pane.
     * A pane that is not in the map returns null.
     * A login with no seat, no connection, or no canvas returns null.
     * The seat is not opened and not closed.
     *
     * @param pane The pane that owns the canvas.
     * @return The seat, or null when that pane has none.
     */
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
            /**
             * The method stores the connected users and fills every pane already held.
             * It replaces the known list with the copied names and stores the selection.
             * Each pane in the map at this moment receives that list and that selection.
             * It does not create a pane and it does not change a seat.
             */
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
     * A null or empty username returns nothing and stores nothing.
     * The same username returns the same pane. That pane is not built again.
     * A new login builds a model from the conversation and a pane around that model, then stores the pane.
     * The connected-user list is applied to that new pane.
     * A login with no seated connection returns the new pane and does not load.
     * On the event thread a seated connection marks the lanes loading, moves the epoch, and posts the vault read.
     * Off the event thread a seated connection marks the lanes loading and loads on the caller.
     * A load that lands while the canvas is still fresh vacates the model and seats the mood line.
     * That path notes the born canvas, recalls the canvas, and posts the model lane to clear loading, note the quiet read, and flush the walk.
     * A failed load still returns this pane. The shelf stays the login's pane.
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
                    /**
                     * The method reads the seated canvas for a pane just created on the event thread.
                     * It calls the canvas read with a token of -1.
                     * It does not pour on this lane.
                     */
                    @Override
                    public void run() {
                        readCanvas(username, reading, canvasId, epoch, -1);
                    }
                });
            } else {
                final Lanes lanes = lanes(username);
                synchronized (lanes) {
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
                    if (stillFresh(username, seat.canvasId)) {
                        model.vacant();
                        seatLaneMood(username, model);
                    }
                    noteEmpty(username, seat.canvasId, created);
                }
                created.recallCanvas();
                submit(lanes.model, "model", new Runnable() {
                    /**
                     * The method clears the loading flag after the inline load of a new pane.
                     * It notes the quiet read with a token of -1 and then flushes an armed walk.
                     * A watch for a seat token ignores this read.
                     */
                    @Override
                    public void run() {
                        synchronized (lanes) {
                            lanes.loading = false;
                        }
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
     * A null or empty username returns. A null or empty turn list returns. No walk is armed.
     * A call off the model lane posts this method again on that lane and returns.
     * A halt that lands before the post drops the walk.
     * On the model lane the pass runs with no force, no born walk, and no fold.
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
                /**
                 * The method enters the fill again on the model lane.
                 * A halt token that changed returns. The walk is not started.
                 * The same token calls the fill again.
                 */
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
     * A null or empty username returns. No walk is armed.
     * A call off the model lane posts this method again on that lane and returns.
     * A halt that lands before the post drops the walk.
     * On the model lane the pass runs forced, with no born walk and no fold.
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
                /**
                 * The method enters the reload again on the model lane.
                 * A halt token that changed returns. The walk is not started.
                 * The same token calls the reload again.
                 */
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
     * A null or empty username, or a null or empty canvas, closes the fallback and returns. No lane is changed.
     * The halt token moves forward. An armed walk is dropped. The waiting cards and the load countdown are cleared.
     * This canvas is marked born and fresh, and the epoch moves forward.
     * A walk already in flight finishes its current ask and does not paint over the zero.
     * The waiting count is posted as zero.
     * The model lane then vacates a showing model, deletes the vault rows, and paints an empty picture.
     * The model for that canvas is vacated. The vault rows for that canvas go.
     * The next sealed turn on that canvas is opening fresh. Each later sealed turn is opening turn.
     * A read while that zero is still fresh does not pour the deleted aims.
     * The seated connection deletes the rows and stays open.
     * A fallback is used only when the seat has no connection, and that fallback is closed after the delete.
     * A different fallback is closed without being the connection that deletes, when the seat already has a connection.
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
            lanes.armedCards = new ArrayList<String>();
            lanes.walkingCards = new ArrayList<String>();
            lanes.loadLeft = 0;
            lanes.born = true;
            lanes.bornCanvas = canvasId;
            lanes.fresh = true;
            lanes.epoch = lanes.epoch + 1;
            token = lanes.haltToken;
            epoch = lanes.epoch;
        }
        showPending(username, 0);
        submit(lanes.model, "model", new Runnable() {
            /**
             * The method vacates one canvas on the model lane after a zero.
             * A halt token that changed closes the fallback and returns. The model is not vacated.
             * When the pane is showing this canvas, or the login has no seat, and the pane has a model, the model is vacated and rendering is turned off.
             * A model that is not mood-new then receives the stored mood line. A mood-new model is left without that seat.
             * A pane for a different canvas is not vacated.
             * The connection used is the seated connection when there is one, otherwise the fallback.
             * A fallback that is not that connection is closed now and is not the connection that deletes.
             * When a connection is used, the vault lane deletes the canvas. The seated connection stays open. A fallback that was used is closed after the delete.
             * When the pane is showing this canvas, the picture lane paints an empty model.
             * A login with no pane does not paint.
             */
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
                        /**
                         * The method deletes one canvas on the vault lane.
                         * It deletes that canvas through the connection this task was given.
                         * A driver failure is ignored. The memory graph is already empty.
                         * A fallback this task owns is closed afterward.
                         * A seated connection is left open.
                         */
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
                        /**
                         * The method paints an empty picture after a zero.
                         * It posts that paint for this username, canvas, and epoch, with the walk shift on.
                         * A stale epoch is left unpainted by the picture method.
                         * The vault is not written here.
                         */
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
     * It calls the three-argument zero with a null fallback.
     * This call does not open a connection.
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
     * A null or empty username, a null or empty turn list, or a null door returns.
     * A login that has no lanes yet returns. Nothing is armed.
     * Null turns are dropped. A copy with nothing left returns.
     * A call off the model lane returns when this login was not zeroed.
     * Any other off-lane call notes the waiting turns and posts this method again on the model lane.
     * A halt that lands before the post drops the walk.
     * On the model lane a login that was not zeroed returns. A different canvas returns.
     * A pass already in flight keeps this list for the end of that walk when the halt token still matches.
     * A halt that changed the token does not keep the list.
     * Otherwise the pass runs as a born walk.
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
            noteWait(username, copy);
            submit(lanes.model, "model", new Runnable() {
                /**
                 * The method enters the born walk again on the model lane.
                 * A halt token that changed returns. The walk is not started.
                 * The same token calls the born walk again.
                 */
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
                noteWait(username, copy);
                return;
            }
        }
        pass(username, copy, door, false, token, true, false);
    }

    /**
     * The method seats the mood line on this login's graph.
     * A null or empty username returns. The lanes stay as they are.
     * The footer switch gates the directives. The switch is live only when it is on and the line has text after trimming.
     * The stored line is the given line, or empty when the line is null.
     * Those two values are written on the lanes before any pane is touched.
     * A login that has no pane yet keeps the line until the pane is seated. A pane with no model does the same.
     * The aims are seated on the model thread. That thread then saves the model.
     * The picture places a new aim and paints after that seat.
     * A pane that is gone by the time the picture or the event thread runs is left unpainted.
     *
     * @param username The login that owns the graph.
     * @param on The flag is true when the footer switch is on.
     * @param line The saved mood line.
     */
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
            /**
             * The method seats the stored mood on the model lane and saves it.
             * It seats the line on the pane's model and then saves that model.
             * The picture lane is posted to land and measure the model.
             * This lane does not paint.
             */
            @Override
            public void run() {
                seatLaneMood(username, pane.model());
                written(pane.model());
                submit(lanes.picture, "picture", new Runnable() {
                    /**
                     * The method lands the mood picture.
                     * A missing pane, or a pane with no model, returns. Nothing is painted.
                     * Otherwise the picture is landed from the model and measured.
                     * The event thread is posted to revalidate and repaint.
                     * This lane does not repaint and it does not save.
                     */
                    @Override
                    public void run() {
                        GraphPane showing = PANES.get(username);
                        if (showing == null || showing.model() == null) {
                            return;
                        }
                        showing.landPicture(showing.model());
                        showing.picture().measure(showing.model());
                        SwingUtilities.invokeLater(new Runnable() {
                            /**
                             * The method repaints the pane after the mood picture is measured.
                             * A pane that is gone returns. Nothing is painted.
                             * Otherwise the picture is revalidated and both the picture and the pane are repainted.
                             * The vault is not read.
                             */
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
     * A null or empty username returns. The lanes stay as they are.
     * The turns and the door are stored, including a null list or a null door.
     * The model lane then considers the map. This call returns before that check.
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
            /**
             * The method runs the mapping check consideration on the model lane.
             * It calls that check for this login.
             * It does not send a brief on this line. The check does that when it is due.
             */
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
         * The model lane calls it after the card copy.
         * This method does not send a brief and it does not copy the cards.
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
        default List<String> waitingIds() {
            return null;
        }
    }

    /**
     * The method posts one sealed turn and returns.
     * A null or empty username returns. A null seal returns. The lanes stay as they are.
     * When the seal already holds card ids, those ids are noted before this call returns.
     * A null id list leaves the foot alone.
     * The card copy runs on the model lane.
     * The caller does not wait.
     * The ask runs after that copy.
     * A caller that already holds the card ids notes the waiting count before that return.
     *
     * @param username The login that owns the graph.
     * @param sealed The sealed turn supplies the cards and the door. A null value returns.
     */
    public static void sealPosted(final String username, final Sealed sealed) { // @aa-sdd PK-1519 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (username == null || username.isEmpty() || sealed == null) {
            return;
        }
        List<String> ids = sealed.waitingIds();
        if (ids != null) {
            notePosted(username, ids);
        }
        submit(lanes(username).model, "model", new Runnable() {
            /**
             * The method copies one sealed turn on the model lane and chooses its walk.
             * It reads the turns and the door from the seal, then calls the choice.
             * The caller of the post does not wait. This lane does the copy.
             */
            @Override
            public void run() {
                seal(username, sealed.turns(), sealed.door());
            }
        });
    }

    /**
     * The method chooses the walk for one sealed turn.
     * A null or empty username, a null or empty turn list, or a null door returns. No walk starts.
     * The born flag and the born canvas are read when this login has lanes.
     * A cleared canvas whose seat is that born canvas keeps the fresh walk. That path calls grow and returns.
     * Every other call folds.
     * A settled graph asks for the newest turn.
     * An empty graph walks opening fresh from the first turn.
     * The ask runs on the model thread.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     */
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
     * A null or empty username, canvas, or name list returns. Nothing is marked.
     * A login that is not seated returns.
     * A canvas that is not the seated canvas returns.
     * The model lane checks the seat and the pane again. A seat that moved returns. Nothing is marked.
     * Each name the model holds is marked disabled. A null name is skipped.
     * An intent the model does not hold stays as the vault stored it.
     * When none were marked, the call returns. Nothing is saved and nothing is repainted.
     * Otherwise the model is saved and the event thread repaints the picture and the inspector.
     * The ask does not run.
     * The event thread does not save.
     *
     * @param username The login that owns the graph.
     * @param canvasId The canvas whose cards were removed.
     * @param names The intent names those cards anchored.
     */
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
            /**
             * The method marks disabled intents on the model lane.
             * It reads the seat and the pane again. A missing seat, a missing model, or a different canvas returns. Nothing is marked.
             * Each name the model holds is marked disabled. A null name is skipped. A missing name is skipped.
             * When none were marked, it returns. Nothing is saved and nothing is repainted.
             * Otherwise the model is saved and the event thread is posted to repaint the picture and the inspector.
             * The ask does not run.
             */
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
                    /**
                     * The method repaints after intents were disabled.
                     * A pane that is gone returns. Nothing is painted.
                     * Otherwise the picture and the inspector are repainted.
                     * The vault is not written here.
                     */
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
     * A null or empty username, a null or empty turn list, or a null door returns.
     * Null turns are dropped. A copy with nothing left returns.
     * A login that has no pane yet keeps the turns until that pane exists. The ask does not run.
     * A call off the model lane notes the waiting turns and posts this method again on that lane.
     * A halt that lands before the post drops the walk.
     * A pass already in flight keeps this list for the end of that walk when the halt token still matches.
     * A halt that changed the token does not keep the list.
     * Otherwise the pass runs as a fold.
     * An empty model walks opening fresh from these turns.
     * A map-phrase model returns and does not ask.
     * The ask runs on the model thread. A cleared canvas is not this method.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     */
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
            noteWait(username, copy);
            submit(lanes.model, "model", new Runnable() {
                /**
                 * The method enters the fold again on the model lane.
                 * A halt token that changed returns. The walk is not started.
                 * The same token calls the fold again.
                 */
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
            lanes.armedCards = new ArrayList<String>();
            lanes.walkingCards = new ArrayList<String>();
            lanes.loadLeft = 0;
            if (lanes.walking) {
                lanes.epoch = lanes.epoch + 1;
            }
            walker = lanes.walker;
            live = lanes.liveDoor;
        }
        showPending(username, 0);
        if (walker != null && walker != Thread.currentThread()) {
            walker.interrupt();
        }
        if (live != null) {
            submit(lanes.picture, "picture", new Runnable() {
                /**
                 * The method stops the door that is serving the live ask.
                 * It calls halt on that door.
                 * It does not move the halt token. The caller already did.
                 */
                @Override
                public void run() {
                    live.halt();
                }
            });
        }
    }

    /**
     * The method stops the live graph load for the login that owns the pane.
     * The login is looked up from the pane, and that login is halted.
     * A null pane returns. A pane the desk does not keep returns. No walk is interrupted.
     *
     * @param pane The pane is that login's graph.
     */
    static void stop(GraphPane pane) {
        halt(usernameOf(pane));
    }

    /**
     * The method reports whether a walk for this login is in flight.
     * A null username returns false.
     * The call reads the passing set under that set's lock.
     * The set is not changed. The lanes are not read.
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
     * The login is the one whose pane is this object.
     * A null pane returns false. A pane the desk does not keep returns false.
     * The call reads the passing set and does not start or stop a walk.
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

    /**
     * The method runs one graph walk for one login on the caller.
     * A null or empty username returns. A null turn list returns. A null door returns. Nothing is armed.
     * A halt token that no longer matches returns. Nothing is armed.
     * A pending seat or a load in progress stores the turns, the door, and the walk flags, and returns. The ask waits.
     * A missing pane or a missing model stores that same arm when the token still matches, and returns.
     * A fold of a map-phrase model returns. The model is not asked and the arm is not stored.
     * A walk that is not born, not a fold, and not forced returns when the model already holds an aim that is not a map phrase and not mood only.
     * A missing connection or a missing canvas stores the arm when the token still matches, and returns.
     * A born walk whose seated canvas is not the born canvas returns. The arm is not stored.
     * A walk already in the passing set returns. That flag stays set.
     * The passing flag is then set for this login.
     * When the token still matches, the lane is marked walking, the walking cards are taken from the turns, those cards leave the armed list, and a clear moves the epoch.
     * A token that changed removes the passing flag and returns. Rendering is not turned on.
     * The waiting count is posted and the pane is marked rendering.
     * The current thread and the door are stored as the live walk.
     * When the clear is forced and the mood is not live, the mood is ignored and a mood turn is armed.
     * A clear vacates the model, posts the vault delete, and posts an empty picture.
     * An empty turn list posts one paint step and returns. The cleanup still runs.
     * Any other list asks through a gate. A changed halt token makes the ask throw, and the door is not called.
     * Each landed step is painted.
     * Each remaining count updates the load countdown. A remaining count of zero shows the pending cards instead. A changed token zeros that countdown.
     * The driver then grows the model from the turns.
     * A born walk that holds a real aim clears the fresh flag when the token still matches.
     * A stop leaves the graph as it stands. Any other failure shows the red notice and leaves the graph as it stands.
     * The live door's window and the three heat counts are stored when this door is still the live door.
     * The walker and the live door are cleared. Walking stops. The load countdown is cleared.
     * A token that changed posts one more paint step for the new epoch.
     * Rendering is turned off.
     * The vault lane removes the passing flag, and the model lane flushes the next armed walk.
     * The interrupt flag on this thread is cleared.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the conversation, oldest first.
     * @param door The door sends one brief.
     * @param force The flag asks even when the model already holds an aim.
     * @param token The halt token this walk must still hold.
     * @param bornWalk The flag is the fresh walk after a zero.
     * @param foldWalk The flag folds the newest turn. A map-phrase model returns.
     */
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
        if (foldWalk && phrase) {
            return;
        }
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
        showPending(username, waiting);
        pane.rendering(true);
        try {
            synchronized (lanes) {
                lanes.walker = Thread.currentThread();
                lanes.liveDoor = door;
            }
            if (clear) {
                if (force && !pane.model().moodLive()) {
                    pane.model().ignoreMood();
                    pane.model().armMoodTurn();
                }
                pane.model().vacant();
                submit(lanes.vault, "vault", new Runnable() {
                    /**
                     * The method deletes the canvas rows before a clearing walk fills the model.
                     * It deletes that canvas on the seated connection.
                     * A driver failure is ignored. The walk still fills the model.
                     * The connection is not closed.
                     */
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
                    /**
                     * The method paints an empty picture for a clearing walk.
                     * It posts that paint for this username, canvas, and epoch, with the walk shift on.
                     * A stale epoch is left unpainted by the picture method.
                     * The delete stays on the vault lane.
                     */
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
                /**
                 * The method asks the seated door when this walk has not been halted.
                 * A halt token that changed throws and does not ask.
                 * Any other brief is sent to the door this walk already holds.
                 * The graph is not changed here.
                 *
                 * @param brief The brief is one ask.
                 * @return The return value is the door's reply.
                 */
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
                @Override
                public void fast(boolean on) {
                    door.fast(on);
                }

                /**
                 * The method opens the session on the door this walk already holds.
                 * The next ask sends that door's preamble.
                 */
                @Override
                public void begin() {
                    door.begin();
                }
            };
            GraphDslDriver.Land step = new GraphDslDriver.Land() {
                /**
                 * The method paints one step that just passed.
                 * It posts that step for this username, canvas, pane, and epoch.
                 * A stale epoch is left unpainted by the step method.
                 *
                 * @param feeds The feeds are the card and node pairs that step wrote.
                 */
                @Override
                public void land(final List<String[]> feeds) {
                    paintStep(username, canvas, pane, feeds, epoch);
                }
            };
            final boolean fastWalk = pane.fast();
            GraphDslDriver.Remain remain = new GraphDslDriver.Remain() {
                /**
                 * The method posts how many turns still sit after the ask that is about to start.
                 * A halt token that changed zeros the load countdown and the shown count.
                 * A live token stores the count. A count above zero is the number shown. A count of zero shows the pending cards instead.
                 * The inspector foot is updated with that number.
                 * The model is not asked here.
                 *
                 * @param count The count is those later turns.
                 */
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
            if (bornWalk && pane.model().intentCount() > 0 && !pane.model().moodOnly()) {
                synchronized (lanes) {
                    if (lanes.haltToken == token) {
                        lanes.fresh = false;
                    }
                }
            }
        } catch (Exception ex) {
            // A stop stays quiet. Any other failure is the red notice.
            showRed(ex);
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
                lanes.loadLeft = 0;
                waiting = pendingCount(lanes);
                if (lanes.haltToken != token) {
                    settle = lanes.epoch;
                }
            }
            showPending(username, waiting);
            if (settle >= 0) {
                paintStep(username, canvas, pane, null, settle);
            }
            pane.rendering(false);
            submit(lanes.vault, "vault", new Runnable() {
                /**
                 * The method drops the passing flag after a walk and posts the next flush.
                 * It removes this login from the passing set.
                 * It then posts the flush on the model lane.
                 * It does not flush on the vault lane and it does not start the next ask here.
                 */
                @Override
                public void run() {
                    synchronized (PASSING) {
                        PASSING.remove(username);
                    }
                    submit(lanes.model, "model", new Runnable() {
                        /**
                         * The method flushes the next armed walk after the passing flag is cleared.
                         * It calls the flush for this login.
                         * It does not remove the passing flag. The vault lane already did.
                         */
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

    /**
     * The method saves one painted step and posts the picture.
     * A login with no lanes returns. Nothing is saved and nothing is painted.
     * A stale epoch returns. A missing seat or a different canvas returns. The model stays as it is.
     * The pane's model is snapped and poured into a picture model.
     * Feed rows with two cells are copied. A null feed list copies nothing. A short row is left out.
     * The vault lane writes the shot and the feeds when the canvas and the epoch still match.
     * A driver failure leaves the step in memory. A length fault leaves the prior rows.
     * The picture lane paints the frozen model as a walk shift.
     * This call returns before those lanes finish.
     *
     * @param username The login that owns the graph.
     * @param canvas The canvas this step belongs to.
     * @param pane The pane that holds the model.
     * @param feeds The feeds are card and node pairs. They may be null.
     * @param epoch The epoch this step must still match.
     */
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
            /**
             * The method writes one painted step on the vault lane.
             * A missing seat, a different canvas, or a stale epoch returns. Nothing is written.
             * Otherwise the shot is saved and the copied feeds are written.
             * A driver failure leaves the step in memory. A length fault leaves the prior rows.
             * This lane does not paint.
             */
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
            /**
             * The method paints one frozen step on the picture lane.
             * It posts that paint for this username, canvas, and epoch, with the walk shift on.
             * A stale epoch is left unpainted by the picture method.
             * The vault write stays on the vault lane.
             */
            @Override
            public void run() {
                paintPicture(username, canvas, epoch, frozen, true);
            }
        });
    }

    /**
     * The method lands a frozen model on the picture and posts the paint.
     * A missing lane, pane, or seat returns. A different canvas returns. A stale epoch returns.
     * Those paths do not measure and do not clear a job waiting for the next picture.
     * A shift lands the walk. Any other call lands the picture and forgets the walk.
     * The picture measures the frozen model.
     * The event thread then checks the canvas and the epoch again.
     * A miss on that thread returns without repainting and without clearing the waiting job.
     * A match marks the picture landed, takes one waiting job, and clears that slot.
     * A shift revalidates the picture. The pane repaints.
     * A waiting job is posted as the next event. The picture thread does not run it.
     *
     * @param username The login that owns the graph.
     * @param canvas The canvas this picture belongs to.
     * @param epoch The epoch this picture must still match.
     * @param frozen The model the picture measures.
     * @param shift The flag lands the walk instead of the settled picture.
     */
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
            pane.landWalk(frozen);
        } else {
            pane.landPicture(frozen);
            pane.forgetWalk();
        }
        pane.picture().measure(frozen);
        SwingUtilities.invokeLater(new Runnable() {
            /**
             * The method repaints after a picture lands and runs one job that was waiting for that post.
             * A missing lane or seat, a different canvas, or a stale epoch returns.
             * Those misses do not repaint and do not clear the waiting job.
             * A match marks the picture landed, takes the waiting job, and clears that slot.
             * A shift revalidates the picture. The pane repaints.
             * A waiting job is posted as the next event. This thread does not run it.
             */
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
                    current.landed = true;
                    posted = current.posted;
                    current.posted = null;
                }
                if (shift) {
                    pane.picture().revalidate();
                }
                pane.repaint();
                if (posted != null) {
                    SwingUtilities.invokeLater(posted);
                }
            }
        });
    }

    /**
     * The method inserts feed rows the store does not already hold.
     * A null seat returns. A null list returns. Nothing is inserted.
     * Each row with two cells is checked. A short row is skipped.
     * A cell the store already holds is left as it is.
     * A new cell is inserted for this canvas.
     * A driver failure on one row is ignored. Later rows are still tried.
     * The node rows are not rewritten.
     *
     * @param seat The seat that holds the connection and the canvas.
     * @param feeds The feeds are card and node pairs.
     */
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

    /**
     * The method reads one canvas on the caller and posts the pour on the model lane.
     * A store is built on the connection. The shot and the layered, force, and radial seats are read.
     * A driver failure leaves the shot unset and the three seat lists empty. The connection is not closed.
     * The model lane receives the shot, the three lists, the failure flag, the epoch, and the load token.
     * This call does not pour the model and it does not paint.
     *
     * @param username The login that owns the graph.
     * @param connection The connection the seat is holding.
     * @param canvasId The canvas that owns the rows.
     * @param epoch The epoch this read must still match.
     * @param loadToken The quiet-watch token for this read.
     */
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
            /**
             * The method pours a canvas read on the model lane.
             * It clears the loading flag and notes the quiet read before it looks at the shot.
             * A failed read, a null shot, a stale epoch, a missing pane, a missing model, or a different canvas does not pour.
             * A fresh canvas vacates the model and seats the mood line. Any other current canvas ignores the mood and pours the shot.
             * The born-canvas note runs after a pour.
             * A fresh canvas holds three empty layouts and the picture model is poured from the pane.
             * Any other pour holds the three layouts that were read and the picture model is poured from the shot.
             * The picture lane is posted to paint that result. The shift is on only for the fresh canvas.
             * The armed walk is flushed either way, including a read that did not pour.
             */
            @Override
            public void run() {
                synchronized (lanes) {
                    lanes.loading = false;
                }
                noteLoadQuiet(lanes, loadToken);
                boolean current;
                synchronized (lanes) {
                    current = epoch == lanes.epoch;
                }
                Seat now = SEATS.get(username);
                GraphPane pane = PANES.get(username);
                if (!miss && taken != null && current && pane != null && pane.model() != null
                        && now != null && canvasId.equals(now.canvasId)) {
                    if (stillFresh(username, canvasId)) {
                        pane.model().vacant();
                        seatLaneMood(username, pane.model());
                    } else {
                        pane.model().ignoreMood();
                        GraphStore.pour(pane.model(), taken);
                    }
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
                        /**
                         * The method paints the picture for a canvas that was just read.
                         * It posts that paint for this username, canvas, and epoch.
                         * The shift is on when the canvas was still fresh and off when the shot was poured.
                         * A stale epoch is left unpainted by the picture method.
                         */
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

    /**
     * The method starts the walk that was armed for this login.
     * A login with no lanes returns.
     * A held map check is considered, and the map check is tried, before the armed walk is read.
     * A pending seat, a load in progress, or a missing armed door returns. The armed list stays.
     * An armed token that does not match the halt token clears the armed fields and returns. No walk starts.
     * Otherwise the armed turns, the door, and the flags are taken and the armed fields are cleared.
     * A grow flag calls grow. A fold flag calls fold. Any other arm calls pass with the stored force and token.
     * Another login is not flushed.
     *
     * @param username The login that owns the graph.
     */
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

    /**
     * The method posts one snapshot to the vault lane.
     * A null shot returns. Nothing is written.
     * A login with no connection or no canvas returns. Nothing is written.
     * The epoch is captured, and the vault lane writes the shot when the canvas and the epoch still match.
     * A changed canvas or a changed epoch returns without writing.
     * A driver failure leaves the step in memory. A length fault leaves the prior rows.
     * This call does not paint.
     *
     * @param username The login that owns the graph.
     * @param shot The snapshot the model thread handed over.
     */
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
            /**
             * The method writes one snapshot on the vault lane.
             * A missing seat, a different canvas, or a stale epoch returns. Nothing is written.
             * Otherwise the shot is saved for this canvas.
             * A driver failure leaves the step in memory. A length fault leaves the prior rows.
             * This lane does not paint.
             */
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

    /**
     * The method replaces one layout's seats on the caller.
     * The store keeps the canvas, the layout, and the rows.
     * A driver failure leaves the picture's held seats in memory.
     * A length fault leaves the prior rows.
     * The pane is not changed.
     *
     * @param seat The seat that holds the connection and the canvas.
     * @param layout The layout name is layered, force, or radial.
     * @param rows Each row is the painted id, the x, and the y.
     */
    private static void writeSeats(Seat seat, String layout, List<String[]> rows) {
        try {
            new GraphStore(seat.connection).keep(seat.canvasId, layout, rows);
        } catch (SQLException ex) {
            // the picture keeps the seats in memory
        } catch (RuntimeException ex) {
            // a length fault leaves the prior rows
        }
    }

    /**
     * The method deletes one layout's seats on the caller.
     * The store drops that layout on the seat's canvas.
     * A driver failure is ignored. The next place still runs.
     * The pane is not changed.
     *
     * @param seat The seat that holds the connection and the canvas.
     * @param layout The layout name is layered, force, or radial.
     */
    private static void dropSeats(Seat seat, String layout) {
        try {
            new GraphStore(seat.connection).dropLayout(seat.canvasId, layout);
        } catch (SQLException ex) {
            // the next place still runs
        }
    }

    /**
     * The method runs one job on one lane.
     * A null job returns. A null lane returns. The job is not run.
     * A caller already on that lane runs the job in line and returns. The lane mark stays as it was.
     * Any other caller queues the job and returns before the job runs.
     * The queued job sets the lane mark, runs the job, and clears the mark even when the job throws.
     *
     * @param exec The lane that will run the job.
     * @param lane The lane name is model, vault, or picture.
     * @param job The job to run. It may be null.
     */
    private static void submit(ExecutorService exec, final String lane, final Runnable job) {
        if (job == null || exec == null) {
            return;
        }
        if (lane.equals(LANE.get())) {
            job.run();
            return;
        }
        exec.execute(new Runnable() {
            /**
             * The method runs one queued job under the lane mark.
             * It sets the lane name, runs the job, and clears the name afterward.
             * The name is cleared even when the job throws.
             * The job's exception is not caught here.
             */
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

    /**
     * The method returns the lanes for one login.
     * The lane map is locked. An existing record is returned.
     * A login that has no record receives a new one, stored under that login.
     * The new record builds three lanes and does not submit a job.
     * A different login's lanes stay as they are.
     *
     * @param username The login that owns the graph.
     * @return The lanes for that login.
     */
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

    /**
     * The method finds the login that keeps this pane.
     * A null pane returns null.
     * The pane map is scanned for the same pane object.
     * The first match is returned.
     * A pane the desk does not keep returns null.
     * No pane is created.
     *
     * @param pane The pane that owns the canvas.
     * @return The login, or null when the pane is not kept.
     */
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

    /**
     * The method finds the login whose pane holds this model.
     * A null model returns null.
     * The pane map is scanned. A null pane is skipped.
     * The first pane whose model is this object supplies the login.
     * A model the desk does not keep returns null.
     * No model is created.
     *
     * @param model The model that holds the graph.
     * @return The login, or null when the model is not kept.
     */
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
     * A null username returns. A null model returns. The lanes stay as they are.
     * The mood switch and the stored line are read under the lane lock.
     * A null line is seated as an empty line.
     * The model receives the mood words, the switch, and the line.
     * The call runs on the thread that already holds the model.
     * A blank line leaves the aims as they stand only when none were seated.
     * This call does not save and it does not ask.
     *
     * @param username The login that owns the graph.
     * @param model The model receives the mood words.
     */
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
     * A login with no pane, or a pane with no model, marks the map held and returns. Nothing is asked.
     * A model that is still mood-new records the aim ids, marks the mood seen, and clears the due flag. Nothing is asked.
     * The first seat records the words. The due flag stays clear and nothing is asked.
     * A later seat asks from the prior ids, the current ids, and whether the switch is live.
     * A quiet switch records the words and does not ask.
     * An empty graph or a mood-only graph records the ids and does not ask.
     * The due flag is stored, the hold is cleared, and a due check is tried.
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
     * A login with no lanes returns.
     * A walk already in the passing set returns. The due flag stays armed.
     * A lane that is not due, or a lane that is still walking, returns. The due flag stays armed when the walk is the reason.
     * Otherwise the due flag is cleared and the stored turns and door are taken.
     * A missing pane, model, turn list, or door returns. The model is not asked.
     * An empty carried window leaves the model as the seat left it.
     * The pane is marked rendering, the map check runs, and rendering is cleared even when the door throws.
     * A stop leaves the graph as it stands. Any other failure shows the red notice and leaves the graph as it stands.
     * The picture is painted after the check.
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
        pane.rendering(true);
        try {
            GraphDslDriver.mapCheck(pane.model(), turns, door, null, pane.fast());
        } catch (Exception ex) {
            // A stop stays quiet. Any other failure is the red notice.
            showRed(ex);
        } finally {
            pane.rendering(false);
        }
        paintMood(username);
    }

    /**
     * The method paints the picture after a mapping check.
     * The picture lane lands the current model and measures it.
     * A pane that is gone, or a pane with no model, returns. Nothing is painted.
     * The event thread revalidates and repaints that picture and the pane.
     * A pane that is gone by then returns.
     * The call returns before the picture lane finishes. The vault is not read.
     *
     * @param username The login that owns the graph.
     */
    private static void paintMood(final String username) {
        final Lanes lanes = lanes(username);
        submit(lanes.picture, "picture", new Runnable() {
            /**
             * The method lands the picture after a mapping check.
             * A missing pane, or a pane with no model, returns. Nothing is painted.
             * Otherwise the picture is landed from the model and measured.
             * The event thread is posted to revalidate and repaint.
             * This lane does not repaint and it does not ask.
             */
            @Override
            public void run() {
                GraphPane showing = PANES.get(username);
                if (showing == null || showing.model() == null) {
                    return;
                }
                showing.landPicture(showing.model());
                showing.picture().measure(showing.model());
                SwingUtilities.invokeLater(new Runnable() {
                    /**
                     * The method repaints the pane after a mapping check is measured.
                     * A pane that is gone returns. Nothing is painted.
                     * Otherwise the picture is revalidated and both the picture and the pane are repainted.
                     * The vault is not read.
                     */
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
     * A null username, canvas, pane, or model returns. The lanes stay as they are.
     * An empty model is a model with no intent, or a mood-only model.
     * A fresh lane whose born canvas is this canvas sets born and keeps that canvas, even when the model already holds an aim.
     * A fresh lane for a different canvas returns. The born flag stays as it is.
     * Any other lane sets born from the empty check.
     * An empty model records this canvas. A model that already holds an aim clears the born canvas.
     * The first sealed turn on a born canvas walks opening fresh.
     * Another login's lanes stay as they are.
     *
     * @param username The login that owns the graph.
     * @param canvasId The canvas that was just poured.
     * @param pane The pane is that login's graph.
     */
    private static void noteEmpty(String username, String canvasId, GraphPane pane) { // @aa-sdd PK-1488 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (username == null || canvasId == null || pane == null || pane.model() == null) {
            return;
        }
        boolean empty = pane.model().intentCount() == 0 || pane.model().moodOnly();
        Lanes lanes = lanes(username);
        synchronized (lanes) {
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
     * The method keeps the turns that are waiting behind a live walk.
     * The turns are reduced to ids and those ids are noted.
     * A quiet lane leaves the count alone.
     * The inspector foot shows that count.
     * A count of zero hides the row.
     *
     * @param username The login that owns the graph.
     * @param turns The turns are the sealed conversation, oldest first.
     */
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
            count = lanes.loadLeft > 0 ? lanes.loadLeft : pendingCount(lanes);
        }
        showPending(username, count);
    }

    /**
     * The method keeps one copy of each id.
     * A null list returns an empty list.
     * The ids are walked from oldest to newest.
     * A null id is left out. A blank id is left out. A repeated id is left out.
     * The caller's list stays as it is.
     *
     * @param ids The ids are oldest first.
     * @return The return value is those ids.
     */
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
     * The caller holds the lane lock. This call does not lock.
     * Each armed id missing from the walking cards adds one.
     * The two lists stay as they are.
     *
     * @param lanes The lanes belong to one login.
     * @return The return value is that count.
     */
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
     * A null list returns an empty list. The caller is left as it is.
     * A null turn is skipped.
     * A card id wins. An empty card uses the protocol label.
     * A blank id is left out. A repeated id is left out.
     *
     * @param turns The turns are oldest first.
     * @return The return value is those ids.
     */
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
     * A missing pane returns. Nothing is posted.
     * The event thread seats the row on the pane it read and returns.
     * Any other thread posts that seat for later.
     * A pane that is gone by the time the event thread runs returns. The row is not seated.
     *
     * @param username The login that owns the graph.
     * @param count The count is the number of turns waiting for a walk.
     */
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
            /**
             * The method seats the waiting count on the event thread.
             * It reads the pane again. A pane that is gone returns. The row is not seated.
             * Otherwise that pane receives the count.
             * The vault is not read.
             */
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

    /**
     * The method reports a canvas whose zero is still the start.
     * A null username returns false. A null canvas returns false. No lane is created for a null username.
     * Any other call takes that login's lanes and reads the fresh flag and the born canvas.
     * A login that has no lanes yet receives a lane record. The flags on an existing lane are not written.
     * The result is true only when the lane is fresh and the born canvas is this canvas.
     * A later read does not pour the aims that zero deleted.
     * Mood seeds stay when that line is seated.
     * A walk that accepts a real aim ends this hold.
     *
     * @param username The login that owns the graph.
     * @param canvasId The canvas the read is pouring.
     * @return True when that canvas is still the cleared start.
     */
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

    /**
     * The method reports whether the connection is open.
     * A null connection returns false.
     * A connection the driver reports closed returns false.
     * A driver failure returns false.
     * The connection is not closed by this call.
     *
     * @param connection The connection this seat is holding.
     * @return The return value is true when the driver reports the connection open.
     */
    private static boolean open(Connection connection) {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException ex) {
            return false;
        }
    }

    /**
     * The method closes one connection and swallows a driver failure.
     * A null connection returns.
     * Any other connection is closed.
     * A driver failure is ignored. The pool takes the connection back on a later borrow.
     * The seat map is not changed.
     *
     * @param connection The connection to close. It may be null.
     */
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

    /**
     * One login keeps the connection and the canvas the vault seated.
     * The desk reads those two fields when it loads or saves.
     * The holder does not open the connection and it does not close it.
     */
    private static final class Seat {
        private final Connection connection;
        private final String canvasId;

        /**
         * The constructor stores the connection and the canvas.
         * The two fields are assigned and nothing is opened or closed.
         *
         * @param connection The connection the vault already opened.
         * @param canvasId The canvas that owns the rows.
         */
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
        private boolean fresh;
        private List<String> walkingCards = new ArrayList<String>();
        private List<String> armedCards = new ArrayList<String>();
        private int loadLeft;
        private boolean moodOn;
        private String moodLine = "";
        private boolean moodSeen;
        private List<String> mappedAims = new ArrayList<String>();
        private boolean mapDue;
        private boolean mapHold;
        private List<GraphTurn> mapTurns;
        private GraphDoor mapDoor;
        private Runnable posted;
        private boolean landed;
        private int loadToken;
        private int quietToken;
        private boolean openedLoad;
        private Runnable quietWatch;

        /**
         * The constructor builds the model lane, the vault lane, and the picture lane.
         * Each lane is one single-thread executor named for this login.
         * No job is submitted.
         *
         * @param username The login that owns the graph.
         */
        private Lanes(String username) {
            this.model = lane("graph-model-" + username);
            this.vault = lane("graph-vault-" + username);
            this.picture = lane("graph-picture-" + username);
        }

        /**
         * The method builds one single-thread lane.
         * A task the lane accepts runs on a daemon thread of the given name.
         * This call does not submit a job.
         *
         * @param name The thread name is the lane and the login.
         * @return The return value is that lane.
         */
        private static ExecutorService lane(final String name) {
            return Executors.newSingleThreadExecutor(new ThreadFactory() {
                /**
                 * The method builds the daemon thread for one lane task.
                 * The thread takes the lane's name and is marked a daemon.
                 * This call does not start the thread.
                 *
                 * @param runnable The task the lane will run.
                 * @return The return value is that daemon thread.
                 */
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
/*****************************************************************************************
 * End of Class: GraphDesk.java 122026
 ****************************************************************************************/

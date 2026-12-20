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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

import org.aetheris.vault.VaultStore;
import org.junit.jupiter.api.Test;

/**
 * The event thread posts a sealed turn and returns.
 * The model lane copies the cards, asks, and publishes the heat.
 * A passing turn posts a plate. The event thread does not wait on that plate.
 * The door is a script in an in-memory store.
 * The proof does not call a model and does not open a window.
 */
class GraphDslSeatTest {

    /**
     * A seated user holds the model lane inside a wait, then posts one sealed turn.
     * The copy and the ask are both still zero when the post returns.
     * After the lane is released, each runs once on a thread whose name starts with graph-model-.
     * The ask births shelter from the word bird.
     * The walk is quiet once shelter is present and the user is no longer passing.
     * The caller does not run the copy or the ask.
     */
    @Test
    void theEventThreadPostsTheSealAndReturns() throws Exception {
        Connection connection = open("f433-seal");
        try {
            final String user = "f433-seal";
            GraphDesk.pane(user, "talk");
            GraphDesk.seat(user, connection, "canvas-f433-seal");
            final CountDownLatch held = new CountDownLatch(1);
            final CountDownLatch release = new CountDownLatch(1);
            GraphDesk.model(user, new Runnable() {
                @Override
                public void run() {
                    held.countDown();
                    try {
                        release.await();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            assertTrue(held.await(8, TimeUnit.SECONDS));
            final AtomicInteger copies = new AtomicInteger();
            final AtomicInteger asks = new AtomicInteger();
            final String[] copyThread = new String[1];
            final String[] askThread = new String[1];
            final List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.sealPosted(user, new GraphDesk.Sealed() {
                @Override
                public List<GraphTurn> turns() {
                    copies.incrementAndGet();
                    copyThread[0] = Thread.currentThread().getName();
                    return turns;
                }

                @Override
                public GraphDoor door() {
                    return new GraphDoor() {
                        @Override
                        public String ask(String brief) {
                            asks.incrementAndGet();
                            askThread[0] = Thread.currentThread().getName();
                            return passLine("turn-1", "shelter", "bird");
                        }
                    };
                }
            });
            assertEquals(0, copies.get());
            assertEquals(0, asks.get());
            release.countDown();
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && asks.get() < 1) {
                Thread.sleep(20L);
            }
            assertEquals(1, copies.get());
            assertEquals(1, asks.get());
            assertTrue(copyThread[0] != null && copyThread[0].startsWith("graph-model-"));
            assertTrue(askThread[0] != null && askThread[0].startsWith("graph-model-"));
            awaitQuiet(user, "shelter");
        } finally {
            connection.close();
        }
    }

    /**
     * Two turns posted while an ask is held show pending updates and that count.
     * The first held ask is already inside the door when the later posts arrive.
     * One waiting turn still shows its count.
     * That row reads pending updates: 1, and the next post reads pending updates: 2.
     * The card copy stays on the model lane until that ask returns.
     * The copy count stays 1 until the held ask is released.
     * The row hides when the walk ends.
     * Passing is false and the pending line is empty once the walk is quiet.
     */
    @Test
    void aQueuedPairShowsWhileTheAskIsHeld() throws Exception {
        Connection connection = open("f459-queue");
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        try {
            final String user = "f459-queue";
            final GraphPane pane = GraphDesk.pane(user, "talk");
            GraphDesk.seat(user, connection, "canvas-f459-queue");
            awaitModel(user);
            final AtomicInteger copies = new AtomicInteger();
            final List<GraphTurn> first = new ArrayList<GraphTurn>();
            first.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.sealPosted(user, new GraphDesk.Sealed() {
                @Override
                public List<GraphTurn> turns() {
                    copies.incrementAndGet();
                    return first;
                }

                @Override
                public GraphDoor door() {
                    return new GraphDoor() {
                        @Override
                        public String ask(String brief) throws Exception {
                            entered.countDown();
                            release.await(8L, TimeUnit.SECONDS);
                            return passLine("turn-1", "shelter", "bird");
                        }
                    };
                }
            });
            assertTrue(entered.await(8L, TimeUnit.SECONDS));
            final List<String> one = new ArrayList<String>();
            one.add("card-1");
            one.add("card-2");
            final List<String> two = new ArrayList<String>();
            two.add("card-1");
            two.add("card-2");
            two.add("card-3");
            GraphDesk.sealPosted(user, posted(one, copies));
            long end = System.currentTimeMillis() + 8000L;
            String line = null;
            while (System.currentTimeMillis() < end) {
                line = pendingLine(pane);
                if ("pending updates: 1".equals(line)) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertEquals("pending updates: 1", line);
            GraphDesk.sealPosted(user, posted(two, copies));
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                line = pendingLine(pane);
                if ("pending updates: 2".equals(line)) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertEquals("pending updates: 2", line);
            assertEquals(1, copies.get());
            release.countDown();
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing(user) && pendingLine(pane) == null) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing(user));
            assertNull(pendingLine(pane));
        } finally {
            release.countDown();
            connection.close();
        }
    }

    /**
     * The method returns a sealed source whose waiting ids are the given list.
     * A turn copy increments the counter and builds one turn per id, labeled from turn-1, with the text nest.
     * The ask returns a pass that births porch from lane on turn-2.
     * The method does not call the door.
     *
     * @param ids The ids are the waiting card ids.
     * @param copies The copies counter increments when the turns are copied.
     * @return The sealed source.
     */
    private static GraphDesk.Sealed posted(final List<String> ids, final AtomicInteger copies) {
        return new GraphDesk.Sealed() {
            @Override
            public List<String> waitingIds() {
                return ids;
            }

            @Override
            public List<GraphTurn> turns() {
                copies.incrementAndGet();
                List<GraphTurn> turns = new ArrayList<GraphTurn>();
                for (int i = 0; i < ids.size(); i++) {
                    String id = ids.get(i);
                    turns.add(new GraphTurn(id, "turn-" + (i + 1), "nest"));
                }
                return turns;
            }

            @Override
            public GraphDoor door() {
                return new GraphDoor() {
                    @Override
                    public String ask(String brief) {
                        return passLine("turn-2", "porch", "lane");
                    }
                };
            }
        };
    }

    /**
     * The method reads the pending line on the event thread and returns it.
     * It does not change the count.
     *
     * @param pane The pane owns the pending row.
     * @return The line, or null when the row is hidden.
     * @throws Exception The event thread failed.
     */
    private static String pendingLine(final GraphPane pane) throws Exception {
        final String[] held = new String[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                held[0] = pane.pendingLine();
            }
        });
        return held[0];
    }

    /**
     * A seated pane seals two turns, bird then lane.
     * The first ask returns a shelter pass.
     * When the brief names turn-2, the measure count has already grown and the user is still passing.
     * The second ask then returns a porch pass.
     * After the walk is quiet, shelter is present and the measure count has grown by at least two from the start.
     * The second ask does not return before that first plate.
     */
    @Test
    void aTwoTurnWalkPostsTwoPlates() throws Exception {
        Connection connection = open("f433-plates");
        try {
            final String user = "f433-plates";
            final GraphPane pane = GraphDesk.pane(user, "talk");
            GraphDesk.seat(user, connection, "canvas-f433-plates");
            awaitModel(user);
            final int baseline = pane.picture().measureWalks();
            final List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            turns.add(new GraphTurn("card-2", "turn-2", "lane"));
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) throws Exception {
                    if (brief.indexOf("\nturn: turn-2\n") >= 0) {
                        long end = System.currentTimeMillis() + 4000L;
                        int seen = pane.picture().measureWalks();
                        while (System.currentTimeMillis() < end
                                && pane.picture().measureWalks() == seen) {
                            Thread.sleep(10L);
                        }
                        assertTrue(pane.picture().measureWalks() > seen);
                        assertTrue(GraphDesk.passing(user));
                        return passLine("turn-2", "porch", "lane");
                    }
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            GraphDesk.seal(user, turns, door);
            awaitQuiet(user, "porch");
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(pane.picture().measureWalks() - baseline >= 2);
        } finally {
            connection.close();
        }
    }

    /**
     * A sealed ask waits, and its context call waits on a session lock.
     * Heat is 12, the character count is 4, and the block count is 1.
     * A reader takes the heat and the pulse while that context call has not been entered.
     * The read finishes within one second and matches those three numbers.
     * After the lock and the ask are released, the same heat and pulse remain and the user is no longer passing.
     * The heat read does not enter the context call and does not take the session lock.
     */
    @Test
    void aHeatReadStaysOutsideTheSessionLock() throws Exception {
        Connection connection = open("f433-heat");
        try {
            final String user = "f433-heat";
            GraphDesk.pane(user, "talk");
            GraphDesk.seat(user, connection, "canvas-f433-heat");
            awaitModel(user);
            final Object session = new Object();
            final boolean[] hold = new boolean[] {true};
            final AtomicBoolean contextEntered = new AtomicBoolean();
            final CountDownLatch inAsk = new CountDownLatch(1);
            final CountDownLatch releaseAsk = new CountDownLatch(1);
            final List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) throws Exception {
                    inAsk.countDown();
                    releaseAsk.await();
                    return passLine("turn-1", "shelter", "bird");
                }

                @Override
                public String context() {
                    contextEntered.set(true);
                    synchronized (session) {
                        while (hold[0]) {
                            try {
                                session.wait();
                            } catch (InterruptedException ex) {
                                Thread.currentThread().interrupt();
                                break;
                            }
                        }
                    }
                    return "held";
                }

                @Override
                public int heat() {
                    return 12;
                }

                @Override
                public int heatChars() {
                    return 4;
                }

                @Override
                public int heatBlocks() {
                    return 1;
                }
            };
            GraphDesk.seal(user, turns, door);
            assertTrue(inAsk.await(8, TimeUnit.SECONDS));
            final int[] heat = new int[1];
            final int[][] pulse = new int[1][];
            final CountDownLatch read = new CountDownLatch(1);
            Thread reader = new Thread(new Runnable() {
                @Override
                public void run() {
                    heat[0] = GraphDesk.dslHeat(user);
                    pulse[0] = GraphDesk.dslPulse(user);
                    read.countDown();
                }
            }, "f433-heat-read");
            reader.start();
            assertTrue(read.await(1, TimeUnit.SECONDS));
            assertEquals(12, heat[0]);
            assertEquals(12, pulse[0][0]);
            assertEquals(4, pulse[0][1]);
            assertEquals(1, pulse[0][2]);
            assertFalse(contextEntered.get());
            synchronized (session) {
                hold[0] = false;
                session.notifyAll();
            }
            releaseAsk.countDown();
            awaitQuiet(user, "shelter");
            assertEquals(12, GraphDesk.dslHeat(user));
            int[] after = GraphDesk.dslPulse(user);
            assertEquals(12, after[0]);
            assertEquals(4, after[1]);
            assertEquals(1, after[2]);
            assertFalse(GraphDesk.passing(user));
        } finally {
            connection.close();
        }
    }

    /**
     * The method posts an empty task on the model lane and waits up to eight seconds for it to run.
     * It fails when the task does not run.
     * It does not seal a turn.
     *
     * @param username The username selects the model lane.
     * @throws Exception The wait was interrupted.
     */
    private static void awaitModel(String username) throws Exception {
        final CountDownLatch ran = new CountDownLatch(1);
        GraphDesk.model(username, new Runnable() {
            @Override
            public void run() {
                ran.countDown();
            }
        });
        assertTrue(ran.await(8, TimeUnit.SECONDS));
    }

    /**
     * The method polls for up to eight seconds until the user is no longer passing and the model holds the intent.
     * It then checks both of those facts.
     * It reads the pane for that user on the talk canvas.
     * It does not clear the intent.
     *
     * @param username The username selects the pane and the passing flag.
     * @param intent The intent is the aim that must be present.
     * @throws Exception The wait was interrupted.
     */
    private static void awaitQuiet(String username, String intent) throws Exception {
        GraphPane pane = GraphDesk.pane(username, "talk");
        long end = System.currentTimeMillis() + 8000L;
        while (System.currentTimeMillis() < end) {
            if (!GraphDesk.passing(username) && pane.model().hasIntent(intent)) {
                return;
            }
            Thread.sleep(20L);
        }
        assertFalse(GraphDesk.passing(username));
        assertTrue(pane.model().hasIntent(intent));
    }

    /**
     * The method builds one intent-pass block and does not apply it.
     * The act births the aim as inferred, the shift adds it, and the meat attaches the word.
     * The evidence says the aim sees the word, and the cell names the label and the aim.
     *
     * @param label The label is the turn name.
     * @param aim The aim is the intent being born.
     * @param word The word is the meat attached to that aim.
     * @return The block text.
     */
    private static String passLine(String label, String aim, String word) {
        return "intent-pass: 1\n"
                + "turn: " + label + "\n"
                + "act:\n- " + aim + " born inferred\n"
                + "shift:\n- " + aim + " added\n"
                + "meat:\n- " + word + " on " + aim + "\n"
                + "evidence:\n- " + aim + " sees " + word + "\n"
                + "cell:\n- " + label + " " + aim + "\n";
    }

    /**
     * The method opens an in-memory database under the given name, with user sa and an empty password.
     * It creates the cell table and a schema version row of id 1 and version 2.
     * It applies the vault schema through a store with no file.
     * It does not insert a cell.
     *
     * @param name The name is the memory database name.
     * @return The open connection.
     * @throws Exception The database could not be opened or prepared.
     */
    private static Connection open(String name) throws Exception {
        Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1", "sa", "");
        Statement statement = connection.createStatement();
        try {
            statement.execute(
                    "CREATE TABLE cell (id VARCHAR(36) PRIMARY KEY, group_id VARCHAR(36),"
                            + " execution_status VARCHAR(32))");
            statement.execute("CREATE TABLE schema_version (id INT PRIMARY KEY, version INT NOT NULL)");
            statement.execute("INSERT INTO schema_version (id, version) VALUES (1, 2)");
        } finally {
            statement.close();
        }
        new VaultStore(null, "vault").applySchema(connection);
        return connection;
    }
}
/*****************************************************************************************
 * End of Class: GraphDslSeatTest.java 122026
 ****************************************************************************************/

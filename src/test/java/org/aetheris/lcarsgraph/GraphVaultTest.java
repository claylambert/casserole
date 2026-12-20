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

import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.swing.SwingUtilities;

import org.aetheris.config.AetherisYaml;
import org.aetheris.vault.CellRecord;
import org.roux.token.HeuristicTokenCounter;
import org.aetheris.vault.CellState;
import org.aetheris.vault.VaultStore;
import org.junit.jupiter.api.Test;

/**
 * The class checks graph save, load, reload, seal, mood, and stored seats.
 * A database proof opens an H2 memory connection and closes it.
 * Source proofs read the graph SQL text and the graph Java files.
 * One proof shuts down the memory database named aetheris and deletes its temporary yaml file.
 * The class does not edit the graph Java files.
 *
 * @author clayl (2026-11-24)
 */
class GraphVaultTest {

    /**
     * The test builds a talk graph on memory database {@code v1}.
     * The test adds {@code house} and {@code bird}, marks {@code bird} inferred, gives {@code house} the word {@code home}, and stores referent {@code bird-place} on {@code bird} with surface {@code wing}.
     * The test relates {@code supports} from {@code house} to {@code bird} and {@code pulls against} from {@code bird} to {@code house}.
     * The test adds evidence {@code card-1} for {@code home} on {@code house}, sets {@code house} color {@code #E4DED6}, clears the {@code bird} color, pins {@code house}, rejects {@code bird}, sets {@code bird} not quiet, excludes {@code house}, sets {@code lane} quiet, and links the word {@code and} between {@code house} and {@code bird}.
     * The test saves canvas {@code canvas-a} and loads it into a new talk model.
     * The test checks that the referent of {@code home} is present and at most 36 characters, that the intent order is {@code bird} then {@code house}, and that the marks are stated and inferred.
     * The test checks the meat word {@code home}, the same referent, the surface {@code wing}, both relation targets, the walk card {@code card-1}, the house color, a null bird color, the pin, the rejection, the excluded house, and that {@code bird} is not quiet.
     * The test checks that {@code lane} is not quiet and that the word edges of {@code and} are empty.
     * The test saves that loaded model, loads it a third time, and checks that the referent of {@code home} is unchanged.
     * The test closes the connection. It does not edit a Java source.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void v1RestartRestoresTheGraph() throws Exception {
        Connection connection = open("v1");
        try {
            GraphModel model = new GraphModel("talk");
            model.addIntent("house");
            model.addIntent("bird");
            model.setMark("bird", "inferred");
            model.takeWords("house", "home");
            model.referent("bird-place", "bird", "wing");
            model.relate("supports", "house", "bird");
            model.relate("pulls against", "bird", "house");
            model.evidence("house", "card-1", "home");
            model.setColor("house", "#E4DED6");
            model.setColor("bird", null);
            model.pin("house");
            model.reject("bird");
            model.setQuiet("bird", false);
            model.exclude("house");
            model.setQuiet("lane", true);
            model.linkWord("and", "house", "bird");
            GraphStore store = new GraphStore(connection);
            store.save(model, "canvas-a");
            GraphModel again = new GraphModel("talk");
            store.load(again, "canvas-a");
            String referent = again.referentOf("home");
            assertTrue(referent != null && referent.length() <= 36);
            assertEquals("bird", again.intentIds().get(0));
            assertEquals("house", again.intentIds().get(1));
            assertEquals("stated", again.mark("house"));
            assertEquals("inferred", again.mark("bird"));
            assertTrue(again.meatWords("house").contains("home"));
            assertEquals(referent, again.referentOf("home"));
            assertTrue(again.surfaces("bird-place").contains("wing"));
            assertEquals("bird", again.targets("house", "supports").get(0));
            assertEquals("house", again.targets("bird", "pulls against").get(0));
            assertTrue(again.walk("house").contains("card-1"));
            assertEquals("#E4DED6", again.color("house"));
            assertNull(again.color("bird"));
            assertTrue(again.pinned("house"));
            assertTrue(again.rejected("bird"));
            assertFalse(again.quiet("bird"));
            assertTrue(again.excluded("house"));
            assertFalse(again.quiet("lane"));
            assertTrue(again.wordEdges("and").isEmpty());
            store.save(again, "canvas-a");
            GraphModel third = new GraphModel("talk");
            store.load(third, "canvas-a");
            assertEquals(referent, third.referentOf("home"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code v2}, saves {@code house} on {@code canvas-a}, and then adds {@code bird}.
     * The test creates trigger {@code fail_node} before delete on {@code graph_node}. The trigger calls {@code org.aetheris.lcarsgraph.FailWrite}.
     * The test saves again, checks that the save throws {@link java.sql.SQLException}, and drops the trigger.
     * The test checks that the model still has {@code house}, no longer has {@code bird}, and that {@code graph_node} still has one row.
     * The test saves a prior model of {@code house} on {@code canvas-b}, adds an intent of 65 {@code n} characters, and checks that the save throws {@link IllegalArgumentException}.
     * The test checks that {@code canvas-b} and {@code canvas-a} each still have one node.
     * The failed saves do not keep {@code bird} and do not store the long name. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void v2FailedCommitAndALongName() throws Exception {
        Connection connection = open("v2");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel model = new GraphModel("talk");
            model.addIntent("house");
            store.save(model, "canvas-a");
            model.addIntent("bird");
            Statement block = connection.createStatement();
            try {
                block.execute(
                        "CREATE TRIGGER fail_node BEFORE DELETE ON graph_node FOR EACH ROW"
                                + " CALL \"org.aetheris.lcarsgraph.FailWrite\"");
            } finally {
                block.close();
            }
            boolean failed = false;
            try {
                store.save(model, "canvas-a");
            } catch (SQLException ex) {
                failed = true;
            }
            assertTrue(failed);
            Statement clear = connection.createStatement();
            try {
                clear.execute("DROP TRIGGER fail_node");
            } finally {
                clear.close();
            }
            assertTrue(model.hasIntent("house"));
            assertFalse(model.hasIntent("bird"));
            assertEquals(1, count(connection, "SELECT COUNT(*) FROM graph_node"));
            GraphModel prior = new GraphModel("talk");
            prior.addIntent("house");
            store.save(prior, "canvas-b");
            StringBuilder longName = new StringBuilder();
            for (int i = 0; i < 65; i++) {
                longName.append('n');
            }
            prior.addIntent(longName.toString());
            boolean length = false;
            try {
                store.save(prior, "canvas-b");
            } catch (IllegalArgumentException ex) {
                length = true;
            }
            assertTrue(length);
            assertEquals(1, count(connection, "SELECT COUNT(*) FROM graph_node WHERE canvas_id='canvas-b'"));
            assertEquals(1, count(connection, "SELECT COUNT(*) FROM graph_node WHERE canvas_id='canvas-a'"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code v3} and builds a talk model that has {@code house}.
     * The test loads canvas {@code canvas-empty} into that model.
     * The test checks that the intent count is 0.
     * The empty load clears the unsaved intent. The test does not save, and it closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void v3EmptyCanvasStaysEmpty() throws Exception {
        Connection connection = open("v3");
        try {
            GraphModel model = new GraphModel("talk");
            model.addIntent("house");
            new GraphStore(connection).load(model, "canvas-empty");
            assertEquals(0, model.intentCount());
        } finally {
            connection.close();
        }
    }

    /**
     * The test joins the graph DDL and reads {@code GraphSql.java}.
     * The test checks that neither text contains {@code position}.
     * The test does not open a connection and it does not edit the source.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void v4PictureIsNotStored() throws Exception {
        String sql = joined();
        assertFalse(sql.contains("position"));
        assertFalse(source("GraphSql.java").contains("position"));
    }

    /**
     * The test opens memory database {@code v5} and checks that {@code schema_version} id 1 is 4.
     * The test applies the vault schema again and checks that the version is still 4 and that a count of {@code graph_node} is at least 0.
     * The test reads {@code GraphStore.java} and {@code GraphSql.java} and checks that neither contains {@code schema_version}.
     * The second apply does not change the version row. The test does not edit the sources, and it closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void v5VersionMovesToFour() throws Exception {
        Connection connection = open("v5");
        try {
            assertEquals(4, count(connection, "SELECT version FROM schema_version WHERE id=1"));
            new VaultStore(null, "vault").applySchema(connection);
            assertEquals(4, count(connection, "SELECT version FROM schema_version WHERE id=1"));
            assertTrue(count(connection, "SELECT COUNT(*) FROM graph_node") >= 0);
            String store = source("GraphStore.java");
            String sql = source("GraphSql.java");
            assertFalse(store.contains("schema_version"));
            assertFalse(sql.contains("schema_version"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test joins the graph DDL.
     * The test checks that the text does not reference {@code workspace}, {@code canvas}, {@code cell}, or {@code trace}.
     * The test does not open a connection and it does not edit the SQL.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void v6GraphTablesStayAmongThemselves() throws Exception {
        String sql = joined();
        assertFalse(sql.contains("REFERENCES workspace"));
        assertFalse(sql.contains("REFERENCES canvas"));
        assertFalse(sql.contains("REFERENCES cell"));
        assertFalse(sql.contains("REFERENCES trace"));
    }

    /**
     * The test joins the graph DDL and checks that the text contains neither {@code CLOB} nor {@code BLOB}.
     * The test opens memory database {@code v7} and checks that the connection URL starts with {@code jdbc:h2:mem:}.
     * The test does not open a file database, and it closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void v7OneMemoryFile() throws Exception {
        String sql = joined();
        assertFalse(sql.contains("CLOB"));
        assertFalse(sql.contains("BLOB"));
        Connection connection = open("v7");
        try {
            assertTrue(connection.getMetaData().getURL().startsWith("jdbc:h2:mem:"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test loads {@code org.aetheris.lcarsgraph.GraphDslDriver} and reads {@code GraphStore.java}.
     * The test checks that the store source does not contain {@code GraphDslDriver}.
     * The test builds a talk model with {@code house} and calls {@code importEmpty} with turn {@code card-1}, {@code turn-1}, {@code bird}, and a door whose ask would return a shelter pass.
     * The test checks that the applied count is 0 and that {@code shelter} is not an intent.
     * The test does not save the model.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void v8StoreDoesNotAsk() throws Exception {
        Class.forName("org.aetheris.lcarsgraph.GraphDslDriver");
        String store = source("GraphStore.java");
        assertFalse(store.contains("GraphDslDriver"));
        GraphModel model = new GraphModel("talk");
        model.addIntent("house");
        int applied = GraphDslDriver.importEmpty(model, java.util.List.of(
                new GraphTurn("card-1", "turn-1", "bird")), new GraphDoor() {
                    @Override
                    public String ask(String brief) {
                        return "intent-pass: 1\nact:\n- shelter born inferred\nshift:\n- shelter added\n";
                    }
                }, null);
        assertEquals(0, applied);
        assertFalse(model.hasIntent("shelter"));
    }

    /**
     * The test opens memory database {@code feed}, saves {@code house} on {@code canvas-a}, and inserts a feed from {@code cell-1} to {@code house}.
     * The test checks that the feed is held, deletes the feed for {@code cell-1}, and checks that the feed is no longer held.
     * The test checks that {@code graph_node} still has one row.
     * Deleting the feed does not delete the intent. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void feedDeleteLeavesTheIntent() throws Exception {
        Connection connection = open("feed");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel model = new GraphModel("talk");
            model.addIntent("house");
            store.save(model, "canvas-a");
            store.insertFeed("cell-1", "house", "canvas-a");
            assertTrue(store.feedHeld("cell-1", "house"));
            store.deleteFeed("cell-1");
            assertFalse(store.feedHeld("cell-1", "house"));
            assertEquals(1, count(connection, "SELECT COUNT(*) FROM graph_node"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code referent}, saves {@code house} on {@code canvas-a}, and builds a referent id of 37 {@code r} characters.
     * The test attaches that referent to {@code house} with surface {@code home} and checks that the save throws {@link IllegalArgumentException}.
     * The test checks that {@code graph_node} still has one row and that {@code graph_referent} has none.
     * The long id is not stored. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void referentIdMustFit() throws Exception {
        Connection connection = open("referent");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel model = new GraphModel("talk");
            model.addIntent("house");
            store.save(model, "canvas-a");
            StringBuilder id = new StringBuilder();
            for (int i = 0; i < 37; i++) {
                id.append('r');
            }
            model.referent(id.toString(), "house", "home");
            boolean length = false;
            try {
                store.save(model, "canvas-a");
            } catch (IllegalArgumentException ex) {
                length = true;
            }
            assertTrue(length);
            assertEquals(1, count(connection, "SELECT COUNT(*) FROM graph_node"));
            assertEquals(0, count(connection, "SELECT COUNT(*) FROM graph_referent"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code canvases}, saves {@code house} on {@code canvas-a}, and saves {@code bird} on {@code canvas-b}.
     * The test loads {@code canvas-a} and checks that it has {@code house} and not {@code bird}.
     * The test loads {@code canvas-b} into the same model and checks that it has {@code bird} and not {@code house}.
     * The test deletes {@code canvas-a} and checks that its node count is 0 and that {@code canvas-b} still has one node.
     * The delete does not remove {@code canvas-b}. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void twoCanvasesDoNotShareRows() throws Exception {
        Connection connection = open("canvases");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel first = new GraphModel("talk");
            first.addIntent("house");
            store.save(first, "canvas-a");
            GraphModel second = new GraphModel("talk");
            second.addIntent("bird");
            store.save(second, "canvas-b");
            GraphModel loaded = new GraphModel("talk");
            store.load(loaded, "canvas-a");
            assertTrue(loaded.hasIntent("house"));
            assertFalse(loaded.hasIntent("bird"));
            store.load(loaded, "canvas-b");
            assertTrue(loaded.hasIntent("bird"));
            assertFalse(loaded.hasIntent("house"));
            store.deleteCanvas("canvas-a");
            assertEquals(0, count(connection, "SELECT COUNT(*) FROM graph_node WHERE canvas_id='canvas-a'"));
            assertEquals(1, count(connection, "SELECT COUNT(*) FROM graph_node WHERE canvas_id='canvas-b'"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code reload}, saves {@code house} on {@code canvas-r}, and inserts feed {@code card-1} for {@code house}.
     * The test saves {@code bird} on {@code canvas-b}, seats {@code reload-user} on {@code canvas-r}, and checks that the pane has {@code house}.
     * The test hydrates one turn, {@code turn-1} with word {@code bird}, through a door that would return a shelter pass.
     * The test checks that the door was not asked and that {@code house} remains.
     * The test reloads that turn and waits up to 8000 milliseconds until the walk is not passing and the pane has {@code shelter}.
     * The test checks that the door was asked once, that the pane has {@code shelter} and not {@code house}, and that the loaded {@code canvas-r} matches that.
     * The test checks that feed {@code card-1} no longer holds {@code house} and does hold {@code shelter}.
     * The test loads {@code canvas-b} and checks that it has {@code bird} and not {@code shelter}.
     * The hydrate does not ask. The reload does not change {@code canvas-b}. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aReloadClearsAHeldGraph() throws Exception {
        Connection connection = open("reload");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-r");
            store.insertFeed("card-1", "house", "canvas-r");
            GraphModel other = new GraphModel("talk");
            other.addIntent("bird");
            store.save(other, "canvas-b");
            GraphDesk.seat("reload-user", connection, "canvas-r");
            GraphPane pane = GraphDesk.pane("reload-user", "talk");
            assertTrue(pane.model().hasIntent("house"));
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            final int[] asked = new int[1];
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    asked[0]++;
                    return "intent-pass: 1\n"
                            + "turn: turn-1\n"
                            + "act:\n- shelter born inferred\n"
                            + "shift:\n- shelter added\n"
                            + "meat:\n- bird on shelter\n"
                            + "evidence:\n- shelter sees bird\n"
                            + "cell:\n- turn-1 shelter\n";
                }
            };
            GraphDesk.hydrate("reload-user", turns, door);
            assertEquals(0, asked[0]);
            assertTrue(pane.model().hasIntent("house"));
            GraphDesk.reload("reload-user", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("reload-user") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("reload-user"));
            assertEquals(1, asked[0]);
            assertTrue(pane.model().hasIntent("shelter"));
            assertFalse(pane.model().hasIntent("house"));
            GraphModel loaded = new GraphModel("talk");
            store.load(loaded, "canvas-r");
            assertTrue(loaded.hasIntent("shelter"));
            assertFalse(loaded.hasIntent("house"));
            assertFalse(store.feedHeld("card-1", "house"));
            assertTrue(store.feedHeld("card-1", "shelter"));
            GraphModel kept = new GraphModel("talk");
            store.load(kept, "canvas-b");
            assertTrue(kept.hasIntent("bird"));
            assertFalse(kept.hasIntent("shelter"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code reload-empty}, saves {@code house} on {@code canvas-e}, seats {@code reload-empty}, and checks that the pane has {@code house}.
     * The test reloads an empty turn list through a door whose ask would return an empty string and count the call.
     * The test waits up to 8000 milliseconds until the walk is not passing and the pane intent count is 0.
     * The test checks that the door was not asked, that the pane is empty, and that the loaded canvas is empty.
     * The reload does not call the door and it does not leave {@code house}. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aReloadOfAnEmptyConversationClearsTheGraph() throws Exception {
        Connection connection = open("reload-empty");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-e");
            GraphDesk.seat("reload-empty", connection, "canvas-e");
            GraphPane pane = GraphDesk.pane("reload-empty", "talk");
            assertTrue(pane.model().hasIntent("house"));
            final int[] asked = new int[1];
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    asked[0]++;
                    return "";
                }
            };
            GraphDesk.reload("reload-empty", new ArrayList<GraphTurn>(), door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("reload-empty") && pane.model().intentCount() == 0) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("reload-empty"));
            assertEquals(0, asked[0]);
            assertEquals(0, pane.model().intentCount());
            GraphModel loaded = new GraphModel("talk");
            store.load(loaded, "canvas-e");
            assertEquals(0, loaded.intentCount());
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code stop}, saves {@code house} on {@code canvas-s}, seats {@code stop-user}, and checks that the pane has {@code house}.
     * The test builds a turn of 12001 {@code a} characters and a second turn {@code bird}.
     * The first door waits inside the first ask until the test releases it, then returns a shelter pass for {@code turn-a}. A later ask would return a porch pass for {@code turn-b}.
     * The test reloads, waits until the ask count is 1, halts the login, and then releases the waiting ask.
     * The test waits up to 8000 milliseconds until the walk is not passing and the pane has {@code shelter}.
     * The test checks that the ask count is still 1, that {@code shelter} is present, and that {@code porch} and {@code house} are absent.
     * The test waits on the event thread and checks that rendering is off.
     * The test loads {@code canvas-s} and checks {@code shelter} only.
     * The test posts a model runnable and checks that it runs once.
     * The test reloads both turns through a second door and waits until the walk is not passing and the pane has {@code porch}.
     * The test checks that the second door was asked twice and that both {@code shelter} and {@code porch} are present.
     * The halted pass does not land {@code porch}. The later reload does ask. The test does not leave rendering on, and it closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aStopLeavesTheKeptStep() throws Exception {
        Connection connection = open("stop");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-s");
            GraphDesk.seat("stop-user", connection, "canvas-s");
            GraphPane pane = GraphDesk.pane("stop-user", "talk");
            assertTrue(pane.model().hasIntent("house"));
            StringBuilder longWords = new StringBuilder();
            for (int i = 0; i < 12001; i++) {
                longWords.append('a');
            }
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-a", "turn-a", longWords.toString()));
            turns.add(new GraphTurn("card-b", "turn-b", "bird"));
            final int[] asked = new int[1];
            final boolean[] release = new boolean[1];
            final Object gate = new Object();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    int n;
                    synchronized (gate) {
                        asked[0]++;
                        n = asked[0];
                        if (n == 1) {
                            while (!release[0]) {
                                try {
                                    gate.wait();
                                } catch (InterruptedException ex) {
                                    // the test releases this ask
                                }
                            }
                        }
                    }
                    if (n == 1) {
                        return passLine("turn-a", "shelter", "seed");
                    }
                    return passLine("turn-b", "porch", "bird");
                }
            };
            GraphDesk.reload("stop-user", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && asked[0] < 1) {
                Thread.sleep(20L);
            }
            assertEquals(1, asked[0]);
            GraphDesk.halt("stop-user");
            synchronized (gate) {
                release[0] = true;
                gate.notifyAll();
            }
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("stop-user") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("stop-user"));
            assertEquals(1, asked[0]);
            assertTrue(pane.model().hasIntent("shelter"));
            assertFalse(pane.model().hasIntent("porch"));
            assertFalse(pane.model().hasIntent("house"));
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    // the spinner stop posts onto the event thread
                }
            });
            assertFalse(pane.renderingOn());
            GraphModel loaded = new GraphModel("talk");
            store.load(loaded, "canvas-s");
            assertTrue(loaded.hasIntent("shelter"));
            assertFalse(loaded.hasIntent("house"));
            assertFalse(loaded.hasIntent("porch"));
            final int[] ran = new int[1];
            GraphDesk.model("stop-user", new Runnable() {
                @Override
                public void run() {
                    ran[0]++;
                }
            });
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && ran[0] < 1) {
                Thread.sleep(20L);
            }
            assertEquals(1, ran[0]);
            final int[] again = new int[1];
            GraphDoor second = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    synchronized (gate) {
                        again[0]++;
                    }
                    if (brief.indexOf("\nturn: turn-b\n") >= 0) {
                        return passLine("turn-b", "porch", "bird");
                    }
                    return passLine("turn-a", "shelter", "seed");
                }
            };
            GraphDesk.reload("stop-user", turns, second);
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("stop-user") && pane.model().hasIntent("porch")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("stop-user"));
            assertEquals(2, again[0]);
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(pane.model().hasIntent("porch"));
        } finally {
            connection.close();
        }
    }

    /**
     * The method checks Stop cuts the ask that is already waiting.
     * The test does not release that ask. The cut ask does not land.
     * The model thread is not left interrupted. A later reload still asks.
     * The test opens memory database {@code cut}, saves {@code house} on {@code canvas-c}, seats {@code cut-user}, and checks that the pane has {@code house}.
     * The test reloads turns {@code turn-a} and {@code turn-b} through a door that waits forever inside the first ask.
     * The test waits until the ask count is 1, halts the login, and waits until the walk is not passing.
     * The test checks that the ask count is still 1 and that neither {@code shelter} nor {@code porch} is on the pane.
     * The test waits on the event thread and checks that rendering is off.
     * The test loads {@code canvas-c} and checks that neither aim was stored.
     * The test posts a model runnable, checks that it runs once, and checks that the model thread is not interrupted.
     * The test reloads both turns through a second door and waits until the walk is not passing and the pane has {@code porch}.
     * The test checks that the second door was asked twice and that both {@code shelter} and {@code porch} are present.
     * The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aStopCutsTheAskInFlight() throws Exception {
        Connection connection = open("cut");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-c");
            GraphDesk.seat("cut-user", connection, "canvas-c");
            GraphPane pane = GraphDesk.pane("cut-user", "talk");
            assertTrue(pane.model().hasIntent("house"));
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-a", "turn-a", "seed"));
            turns.add(new GraphTurn("card-b", "turn-b", "bird"));
            final int[] asked = new int[1];
            final Object gate = new Object();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) throws Exception {
                    synchronized (gate) {
                        asked[0]++;
                        while (true) {
                            gate.wait();
                        }
                    }
                }
            };
            GraphDesk.reload("cut-user", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && asked[0] < 1) {
                Thread.sleep(20L);
            }
            assertEquals(1, asked[0]);
            GraphDesk.halt("cut-user");
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && GraphDesk.passing("cut-user")) {
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("cut-user"));
            assertEquals(1, asked[0]);
            assertFalse(pane.model().hasIntent("shelter"));
            assertFalse(pane.model().hasIntent("porch"));
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    // the spinner stop posts onto the event thread
                }
            });
            assertFalse(pane.renderingOn());
            GraphModel loaded = new GraphModel("talk");
            store.load(loaded, "canvas-c");
            assertFalse(loaded.hasIntent("shelter"));
            assertFalse(loaded.hasIntent("porch"));
            final int[] ran = new int[1];
            final boolean[] interrupted = new boolean[1];
            GraphDesk.model("cut-user", new Runnable() {
                @Override
                public void run() {
                    interrupted[0] = Thread.currentThread().isInterrupted();
                    ran[0]++;
                }
            });
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && ran[0] < 1) {
                Thread.sleep(20L);
            }
            assertEquals(1, ran[0]);
            assertFalse(interrupted[0]);
            final int[] again = new int[1];
            GraphDoor second = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    synchronized (gate) {
                        again[0]++;
                    }
                    if (brief.indexOf("\nturn: turn-b\n") >= 0) {
                        return passLine("turn-b", "porch", "bird");
                    }
                    return passLine("turn-a", "shelter", "seed");
                }
            };
            GraphDesk.reload("cut-user", turns, second);
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("cut-user") && pane.model().hasIntent("porch")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("cut-user"));
            assertEquals(2, again[0]);
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(pane.model().hasIntent("porch"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code zero-cycle}, saves {@code house} on {@code canvas-z}, seats {@code zero-user}, and checks that the pane has {@code house}.
     * The door records each brief. A brief for {@code turn-2} returns a porch pass. Any other brief returns a shelter pass.
     * The test grows one turn and waits until a model runnable has run.
     * The test checks that no brief was recorded and that {@code house} remains.
     * The test zeros {@code canvas-z} and waits until the pane and the loaded canvas are both empty.
     * The test grows {@code turn-1} and waits until the walk is not passing and the pane has {@code shelter}.
     * The test checks that {@code house} is gone and that the first brief contains {@code opening: fresh}.
     * The test grows {@code turn-1} and {@code turn-2} and waits until the walk is not passing and the pane has {@code porch}.
     * The test checks that both aims are present and that the last brief contains {@code opening: turn} and does not contain {@code already-read:}.
     * The quiet grow does not ask. The second grow does not send an already-read line. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aClearZerosTheGraphAndTheNextTurnIsFresh() throws Exception {
        Connection connection = open("zero-cycle");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-z");
            GraphDesk.seat("zero-user", connection, "canvas-z");
            GraphPane pane = GraphDesk.pane("zero-user", "talk");
            assertTrue(pane.model().hasIntent("house"));
            final List<String> briefs = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    if (brief.indexOf("\nturn: turn-2\n") >= 0) {
                        return passLine("turn-2", "porch", "lane");
                    }
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            List<GraphTurn> quiet = new ArrayList<GraphTurn>();
            quiet.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.grow("zero-user", quiet, door);
            final int[] ran = new int[1];
            GraphDesk.model("zero-user", new Runnable() {
                @Override
                public void run() {
                    ran[0]++;
                }
            });
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && ran[0] < 1) {
                Thread.sleep(20L);
            }
            assertEquals(1, ran[0]);
            assertEquals(0, briefs.size());
            assertTrue(pane.model().hasIntent("house"));
            GraphDesk.zero("zero-user", "canvas-z");
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                GraphModel loaded = new GraphModel("talk");
                store.load(loaded, "canvas-z");
                if (pane.model().intentCount() == 0 && loaded.intentCount() == 0) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertEquals(0, pane.model().intentCount());
            GraphModel cleared = new GraphModel("talk");
            store.load(cleared, "canvas-z");
            assertEquals(0, cleared.intentCount());
            List<GraphTurn> first = new ArrayList<GraphTurn>();
            first.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.grow("zero-user", first, door);
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("zero-user") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("zero-user"));
            assertTrue(pane.model().hasIntent("shelter"));
            assertFalse(pane.model().hasIntent("house"));
            assertTrue(briefs.get(0).contains("opening: fresh\n"));
            List<GraphTurn> second = new ArrayList<GraphTurn>();
            second.add(new GraphTurn("card-1", "turn-1", "bird"));
            second.add(new GraphTurn("card-2", "turn-2", "lane"));
            GraphDesk.grow("zero-user", second, door);
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("zero-user") && pane.model().hasIntent("porch")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("zero-user"));
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(pane.model().hasIntent("porch"));
            assertTrue(briefs.get(briefs.size() - 1).contains("opening: turn\n"));
            assertFalse(briefs.get(briefs.size() - 1).contains("already-read:"));
        } finally {
            connection.close();
        }
    }

    /**
     * A settled graph does not ask on grow.
     * A sealed turn asks once for the newest turn.
     * The aim already held stays.
     * The test opens memory database {@code fold-settled}, saves {@code house} on {@code canvas-fold}, seats {@code fold-user}, and checks that the pane has {@code house}.
     * The door records each brief and returns a porch pass for {@code turn-2}.
     * The test grows one turn and waits until a model runnable has run.
     * The test checks that no brief was recorded and that {@code house} remains.
     * The test seals {@code turn-1} and {@code turn-2} and waits until the walk is not passing and the pane has {@code porch}.
     * The test checks that one brief was recorded, that it contains {@code opening: turn} and {@code turn: turn-2}, and that it does not contain {@code already-read:}.
     * The test checks that the pane still has {@code house} and now has {@code porch}.
     * The test waits until the loaded canvas has both intents.
     * The seal does not clear {@code house}. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aSettledSealFoldsTheNewestTurn() throws Exception {
        Connection connection = open("fold-settled");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-fold");
            GraphDesk.seat("fold-user", connection, "canvas-fold");
            GraphPane pane = GraphDesk.pane("fold-user", "talk");
            assertTrue(pane.model().hasIntent("house"));
            final List<String> briefs = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    return passLine("turn-2", "porch", "lane");
                }
            };
            List<GraphTurn> quiet = new ArrayList<GraphTurn>();
            quiet.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.grow("fold-user", quiet, door);
            final int[] ran = new int[1];
            GraphDesk.model("fold-user", new Runnable() {
                @Override
                public void run() {
                    ran[0]++;
                }
            });
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && ran[0] < 1) {
                Thread.sleep(20L);
            }
            assertEquals(1, ran[0]);
            assertEquals(0, briefs.size());
            assertTrue(pane.model().hasIntent("house"));
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            turns.add(new GraphTurn("card-2", "turn-2", "lane"));
            GraphDesk.seal("fold-user", turns, door);
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("fold-user") && pane.model().hasIntent("porch")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("fold-user"));
            assertEquals(1, briefs.size());
            assertTrue(briefs.get(0).contains("opening: turn\n"));
            assertTrue(briefs.get(0).contains("\nturn: turn-2\n"));
            assertFalse(briefs.get(0).contains("already-read:"));
            assertTrue(pane.model().hasIntent("house"));
            assertTrue(pane.model().hasIntent("porch"));
            GraphModel loaded = new GraphModel("talk");
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                loaded = new GraphModel("talk");
                store.load(loaded, "canvas-fold");
                if (loaded.hasIntent("house") && loaded.hasIntent("porch")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertTrue(loaded.hasIntent("house"));
            assertTrue(loaded.hasIntent("porch"));
        } finally {
            connection.close();
        }
    }

    /**
     * An empty graph walks opening fresh from the first sealed turn.
     * The seat still does not ask until that turn.
     * The test opens memory database {@code fold-empty}, seats {@code fold-empty} on {@code canvas-fold-empty}, and checks that the intent count is 0 and the walk is not passing.
     * The test seals one turn through a door that records the brief and returns a shelter pass.
     * The test waits until the walk is not passing and the pane has {@code shelter}.
     * The test checks that one brief was recorded and that it contains {@code opening: fresh}.
     * The test does not ask before the seal, and it closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void anEmptySealWalksTheFirstTurn() throws Exception {
        Connection connection = open("fold-empty");
        try {
            GraphDesk.seat("fold-empty", connection, "canvas-fold-empty");
            GraphPane pane = GraphDesk.pane("fold-empty", "talk");
            assertEquals(0, pane.model().intentCount());
            assertFalse(GraphDesk.passing("fold-empty"));
            final List<String> briefs = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.seal("fold-empty", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("fold-empty") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("fold-empty"));
            assertEquals(1, briefs.size());
            assertTrue(briefs.get(0).contains("opening: fresh\n"));
            assertTrue(pane.model().hasIntent("shelter"));
        } finally {
            connection.close();
        }
    }

    /**
     * A second login walks its own empty canvas.
     * The login that already holds an aim keeps that aim.
     * The second door is the one that is asked.
     * The test opens memory databases {@code f358-alice} and {@code f358-joe}, saves {@code house} on {@code canvas-alice}, and seats that login.
     * The test checks that the alice pane has {@code house}, seats {@code f358-joe} on {@code canvas-joe}, and checks that the joe pane is empty.
     * The test seals one joe turn through a door that records the brief and returns a shelter pass for the word {@code matrix}.
     * The test waits until the joe walk is not passing and the joe pane has {@code shelter}.
     * The test checks one brief containing {@code opening: fresh}, that joe has {@code shelter}, and that alice still has {@code house} and not {@code shelter}.
     * The test does not write {@code shelter} onto alice. It closes both connections.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aSecondLoginWalksAFreshCanvas() throws Exception {
        Connection alice = open("f358-alice");
        Connection joe = open("f358-joe");
        try {
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            new GraphStore(alice).save(seed, "canvas-alice");
            GraphDesk.seat("f358-alice", alice, "canvas-alice");
            GraphPane alicePane = GraphDesk.pane("f358-alice", "talk");
            assertTrue(alicePane.model().hasIntent("house"));
            GraphDesk.seat("f358-joe", joe, "canvas-joe");
            GraphPane joePane = GraphDesk.pane("f358-joe", "talk");
            assertEquals(0, joePane.model().intentCount());
            final List<String> briefs = new ArrayList<String>();
            GraphDoor joeDoor = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    return passLine("turn-1", "shelter", "matrix");
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "matrix"));
            GraphDesk.seal("f358-joe", turns, joeDoor);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("f358-joe") && joePane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("f358-joe"));
            assertEquals(1, briefs.size());
            assertTrue(briefs.get(0).contains("opening: fresh\n"));
            assertTrue(joePane.model().hasIntent("shelter"));
            assertTrue(alicePane.model().hasIntent("house"));
            assertFalse(alicePane.model().hasIntent("shelter"));
        } finally {
            alice.close();
            joe.close();
        }
    }

    /**
     * A seal that arrives before the seat still walks once the seat lands.
     * The empty canvas is the one that is asked.
     * The test opens memory database {@code f358-late} and takes the pane for {@code f358-late} before seating it.
     * The test seals one turn through a door that records the brief and returns a shelter pass, and then seats {@code canvas-late}.
     * The test waits until the walk is not passing and the pane has {@code shelter}.
     * The test checks one brief containing {@code opening: fresh}.
     * The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aSealBeforeTheSeatStillWalks() throws Exception {
        Connection connection = open("f358-late");
        try {
            final GraphPane pane = GraphDesk.pane("f358-late", "talk");
            final List<String> briefs = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    return passLine("turn-1", "shelter", "matrix");
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "matrix"));
            GraphDesk.seal("f358-late", turns, door);
            GraphDesk.seat("f358-late", connection, "canvas-late");
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("f358-late") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("f358-late"));
            assertEquals(1, briefs.size());
            assertTrue(briefs.get(0).contains("opening: fresh\n"));
            assertTrue(pane.model().hasIntent("shelter"));
        } finally {
            connection.close();
        }
    }

    /**
     * A later canvas keeps the connection this seat brought.
     * The earlier database keeps the aim it already stored.
     * The new aim is written on the later database.
     * The test opens memory databases {@code f358-move-a} and {@code f358-move-b}, saves {@code house} on {@code canvas-a}, seats {@code f358-move}, and checks that the pane has {@code house}.
     * The test seats the same login on the second connection and {@code canvas-b}, and checks that the pane is empty.
     * The test seals one turn that returns a shelter pass and waits until the walk is not passing and the pane has {@code shelter}.
     * The test checks that one brief was recorded.
     * The test waits until {@code canvas-b} on the second connection loads {@code shelter}.
     * The test opens {@code jdbc:h2:mem:f358-move-a} again, loads {@code canvas-a}, and checks that {@code house} remains and {@code shelter} does not.
     * The test does not write {@code shelter} onto the first database. It closes the check connection and both seated connections.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aMovedCanvasWritesTheNewConnection() throws Exception {
        Connection first = open("f358-move-a");
        Connection second = open("f358-move-b");
        try {
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            new GraphStore(first).save(seed, "canvas-a");
            GraphDesk.seat("f358-move", first, "canvas-a");
            GraphPane pane = GraphDesk.pane("f358-move", "talk");
            assertTrue(pane.model().hasIntent("house"));
            GraphDesk.seat("f358-move", second, "canvas-b");
            assertEquals(0, pane.model().intentCount());
            final List<String> briefs = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    return passLine("turn-1", "shelter", "matrix");
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "matrix"));
            GraphDesk.seal("f358-move", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("f358-move") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("f358-move"));
            assertEquals(1, briefs.size());
            assertTrue(pane.model().hasIntent("shelter"));
            end = System.currentTimeMillis() + 8000L;
            boolean stored = false;
            while (System.currentTimeMillis() < end) {
                GraphModel loaded = new GraphModel("talk");
                new GraphStore(second).load(loaded, "canvas-b");
                if (loaded.hasIntent("shelter")) {
                    stored = true;
                    break;
                }
                Thread.sleep(20L);
            }
            assertTrue(stored);
            Connection check = DriverManager.getConnection(
                    "jdbc:h2:mem:f358-move-a;DB_CLOSE_DELAY=-1", "sa", "");
            try {
                GraphModel kept = new GraphModel("talk");
                new GraphStore(check).load(kept, "canvas-a");
                assertTrue(kept.hasIntent("house"));
                assertFalse(kept.hasIntent("shelter"));
            } finally {
                check.close();
            }
        } finally {
            first.close();
            second.close();
        }
    }

    /**
     * A cleared canvas keeps the fresh walk when the next turn is sealed.
     * The test opens memory database {@code fold-born}, saves {@code house} on {@code canvas-born}, seats {@code fold-born}, and checks that the pane has {@code house}.
     * The door records the brief and returns a shelter pass.
     * The test zeros the canvas and waits until the pane and the loaded canvas are both empty.
     * The test seals one turn and waits until the walk is not passing and the pane has {@code shelter}.
     * The test checks that {@code house} is gone, that one brief was recorded, and that the brief contains {@code opening: fresh}.
     * The seal does not keep {@code house}. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aClearedSealStillWalksFresh() throws Exception {
        Connection connection = open("fold-born");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-born");
            GraphDesk.seat("fold-born", connection, "canvas-born");
            GraphPane pane = GraphDesk.pane("fold-born", "talk");
            assertTrue(pane.model().hasIntent("house"));
            final List<String> briefs = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            GraphDesk.zero("fold-born", "canvas-born");
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                GraphModel loaded = new GraphModel("talk");
                store.load(loaded, "canvas-born");
                if (pane.model().intentCount() == 0 && loaded.intentCount() == 0) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertEquals(0, pane.model().intentCount());
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.seal("fold-born", turns, door);
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("fold-born") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("fold-born"));
            assertFalse(pane.model().hasIntent("house"));
            assertTrue(pane.model().hasIntent("shelter"));
            assertEquals(1, briefs.size());
            assertTrue(briefs.get(0).contains("opening: fresh\n"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code empty-load}, seats {@code empty-load} on {@code canvas-empty}, and checks that the intent count is 0.
     * The test hydrates {@code turn-1} word {@code bird} and {@code turn-2} word {@code lane}.
     * The door records the brief and the intent count, returns a porch pass for {@code turn-2}, and otherwise returns a shelter pass.
     * The test waits until the walk is not passing and the pane has {@code porch}.
     * The test checks two briefs, an intent count of 0 on the first ask and at least 1 on the second, {@code opening: fresh} then {@code opening: turn}, and that the second brief contains {@code shelter}.
     * The test checks that the pane and the loaded canvas both have {@code shelter} and {@code porch}.
     * The load asks each turn. The test does not leave the canvas empty, and it closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void anEmptyLoadAsksEachTurn() throws Exception {
        Connection connection = open("empty-load");
        try {
            GraphDesk.seat("empty-load", connection, "canvas-empty");
            final GraphPane pane = GraphDesk.pane("empty-load", "talk");
            assertEquals(0, pane.model().intentCount());
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            turns.add(new GraphTurn("card-2", "turn-2", "lane"));
            final List<String> briefs = new ArrayList<String>();
            final List<Integer> seen = new ArrayList<Integer>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    seen.add(Integer.valueOf(pane.model().intentCount()));
                    if (brief.indexOf("\nturn: turn-2\n") >= 0) {
                        return passLine("turn-2", "porch", "lane");
                    }
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            GraphDesk.hydrate("empty-load", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("empty-load") && pane.model().hasIntent("porch")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("empty-load"));
            assertEquals(2, briefs.size());
            assertEquals(Integer.valueOf(0), seen.get(0));
            assertTrue(seen.get(1).intValue() >= 1);
            assertTrue(briefs.get(0).contains("opening: fresh\n"));
            assertTrue(briefs.get(1).contains("opening: turn\n"));
            assertTrue(briefs.get(1).contains("shelter"));
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(pane.model().hasIntent("porch"));
            GraphModel loaded = new GraphModel("talk");
            new GraphStore(connection).load(loaded, "canvas-empty");
            assertTrue(loaded.hasIntent("shelter"));
            assertTrue(loaded.hasIntent("porch"));
        } finally {
            connection.close();
        }
    }

    /**
     * The test opens memory database {@code picture-walk} and seats {@code picture-walk} on {@code canvas-picture}.
     * The test hydrates {@code turn-1} and {@code turn-2}.
     * On {@code turn-2} the door waits up to 4000 milliseconds until the picture measure count changes, checks that the count grew, and reads the preferred width on the event thread.
     * The door checks that the measure count did not grow during that read, that the width is at least 640 times the zoom percent divided by {@code GraphPicture.ZOOM_BASIS}, and that the walk is still passing. It then returns a porch pass.
     * Any earlier ask returns a shelter pass.
     * The test waits until the walk is not passing and the pane has {@code porch}, and checks that both {@code shelter} and {@code porch} are present.
     * Reading the preferred size does not add a measure walk. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aWalkLeavesTheMeasureOnThePicture() throws Exception {
        Connection connection = open("picture-walk");
        try {
            GraphDesk.seat("picture-walk", connection, "canvas-picture");
            final GraphPane pane = GraphDesk.pane("picture-walk", "talk");
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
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
                        final int before = pane.picture().measureWalks();
                        assertTrue(before > seen);
                        final int[] wide = new int[1];
                        SwingUtilities.invokeAndWait(new Runnable() {
                            @Override
                            public void run() {
                                wide[0] = pane.picture().getPreferredSize().width;
                            }
                        });
                        assertEquals(before, pane.picture().measureWalks());
                        assertTrue(wide[0] >= 640 * pane.picture().zoomPercent() / GraphPicture.ZOOM_BASIS);
                        assertTrue(GraphDesk.passing("picture-walk"));
                        return passLine("turn-2", "porch", "lane");
                    }
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            GraphDesk.hydrate("picture-walk", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("picture-walk") && pane.model().hasIntent("porch")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("picture-walk"));
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(pane.model().hasIntent("porch"));
        } finally {
            connection.close();
        }
    }

    /**
     * A saved graph returns when the seat is poured.
     * The pour does not ask.
     * An empty canvas stays empty and does not ask.
     * The test opens memory database {@code pour-held}, saves {@code shelter} on {@code canvas-pour}, seats {@code pour-held}, and checks that the pane has {@code shelter} and the walk is not passing.
     * The test seats {@code pour-empty} on {@code canvas-none} and checks that the intent count is 0 and the walk is not passing.
     * The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aSeatPoursAndDoesNotAsk() throws Exception {
        Connection connection = open("pour-held");
        try {
            GraphModel saved = new GraphModel("talk");
            saved.addIntent("shelter");
            new GraphStore(connection).save(saved, "canvas-pour");
            GraphPane held = GraphDesk.pane("pour-held", "talk");
            GraphDesk.seat("pour-held", connection, "canvas-pour");
            assertTrue(held.model().hasIntent("shelter"));
            assertFalse(GraphDesk.passing("pour-held"));
            GraphPane empty = GraphDesk.pane("pour-empty", "talk");
            GraphDesk.seat("pour-empty", connection, "canvas-none");
            assertEquals(0, empty.model().intentCount());
            assertFalse(GraphDesk.passing("pour-empty"));
        } finally {
            connection.close();
        }
    }

    /**
     * A disabled intent stays on the graph and paints grey.
     * The mark does not speak.
     * A later grow does not clear it.
     * A second card can still anchor it.
     * The test adds {@code house} with evidence {@code card-1}, hears notices, and seats {@code house} disabled.
     * The test checks that no notice was spoken, that {@code house} is disabled, and that it is not excluded.
     * The test excludes {@code house}, checks that one notice was spoken, adds {@code house} again, and checks that it is still disabled.
     * The test opens memory database {@code grey-store} and saves {@code house}, {@code bird}, and {@code lane}, with {@code house} disabled and quiet and with the word {@code roof}.
     * The test inserts feeds for {@code cell-1} to {@code house}, {@code bird}, and {@code porch}, and for {@code cell-2} to {@code house}.
     * The test checks the three {@code cell-1} names and empty results for a missing cell and for null.
     * The test calls {@code markDisabled} on {@code house} twice, then on {@code bird} and {@code porch}, and checks true, true, true, and false.
     * The test checks two disabled acts and no excluded node.
     * The test deletes the {@code cell-1} feed and checks that {@code cell-1} no longer holds {@code house}, that {@code cell-2} still does, and that three nodes remain.
     * The test loads the canvas under a listener and checks that the load speaks nothing, that {@code house} and {@code bird} are disabled and not excluded, and that {@code porch} is not disabled.
     * The test checks dark gray fills for {@code house}, {@code roof}, and {@code bird}, alpha 1 on {@code house}, and a fill for {@code lane} that is not dark gray.
     * The test grows one turn through a door that returns a barn pass and checks that the door was asked once, that the brief does not contain {@code disabled}, that {@code house} stays disabled and not excluded, and that {@code barn} is present and not disabled.
     * The test checks that the login {@code grey-store} is not passing. It closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aDisabledIntentStaysGrey() throws Exception {
        GraphModel spoken = new GraphModel("talk");
        spoken.addIntent("house");
        spoken.evidence("house", "card-1", "roof");
        final int[] heard = new int[1];
        spoken.hear(new GraphModelListener() {
            @Override
            public void notice(String card, String mark) {
                heard[0]++;
            }
        });
        spoken.seatDisabled("house", true);
        assertEquals(0, heard[0]);
        assertTrue(spoken.disabled("house"));
        assertFalse(spoken.excluded("house"));
        spoken.exclude("house");
        assertEquals(1, heard[0]);
        spoken.addIntent("house");
        assertTrue(spoken.disabled("house"));
        Connection connection = open("grey-store");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel model = new GraphModel("talk");
            model.addIntent("house");
            model.addIntent("bird");
            model.addIntent("lane");
            model.takeWords("house", "roof");
            model.seatDisabled("house", true);
            model.setQuiet("house", true);
            store.save(model, "canvas-g");
            store.insertFeed("cell-1", "house", "canvas-g");
            store.insertFeed("cell-1", "bird", "canvas-g");
            store.insertFeed("cell-2", "house", "canvas-g");
            store.insertFeed("cell-1", "porch", "canvas-g");
            List<String> names = store.feedNames("cell-1");
            assertEquals(3, names.size());
            assertTrue(names.contains("house"));
            assertTrue(names.contains("bird"));
            assertTrue(names.contains("porch"));
            assertEquals(0, store.feedNames("cell-none").size());
            assertEquals(0, store.feedNames(null).size());
            assertTrue(store.markDisabled("canvas-g", "house"));
            assertTrue(store.markDisabled("canvas-g", "house"));
            assertTrue(store.markDisabled("canvas-g", "bird"));
            assertFalse(store.markDisabled("canvas-g", "porch"));
            assertEquals(2, count(connection, "SELECT COUNT(*) FROM graph_act WHERE act='disabled'"));
            assertEquals(0, count(connection, "SELECT COUNT(*) FROM graph_node WHERE excluded=TRUE"));
            store.deleteFeed("cell-1");
            assertFalse(store.feedHeld("cell-1", "house"));
            assertTrue(store.feedHeld("cell-2", "house"));
            assertEquals(3, count(connection, "SELECT COUNT(*) FROM graph_node"));
            final int[] poured = new int[1];
            GraphModel loaded = new GraphModel("talk");
            loaded.hear(new GraphModelListener() {
                @Override
                public void notice(String card, String mark) {
                    poured[0]++;
                }
            });
            store.load(loaded, "canvas-g");
            assertEquals(0, poured[0]);
            assertTrue(loaded.disabled("house"));
            assertTrue(loaded.disabled("bird"));
            assertFalse(loaded.disabled("porch"));
            assertFalse(loaded.excluded("house"));
            assertFalse(loaded.excluded("bird"));
            GraphPane pane = new GraphPane(loaded);
            assertEquals(Color.DARK_GRAY, pane.picture().fill("house"));
            assertEquals(Color.DARK_GRAY, pane.picture().fill("roof"));
            assertEquals(Color.DARK_GRAY, pane.picture().fill("bird"));
            assertEquals(1f, pane.picture().alpha("house"));
            assertFalse(Color.DARK_GRAY.equals(pane.picture().fill("lane")));
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("cell-2", "turn-1", "roof"));
            final int[] asked = new int[1];
            final String[] sent = new String[1];
            GraphDslDriver.grow(loaded, turns, new GraphDoor() {
                @Override
                public String ask(String brief) {
                    asked[0]++;
                    if (sent[0] == null) {
                        sent[0] = brief;
                    }
                    return passLine("turn-1", "barn", "door");
                }
            }, null);
            assertEquals(1, asked[0]);
            assertTrue(sent[0] != null && !sent[0].contains("disabled"));
            assertTrue(loaded.disabled("house"));
            assertFalse(loaded.excluded("house"));
            assertTrue(loaded.hasIntent("barn"));
            assertFalse(loaded.disabled("barn"));
            assertFalse(GraphDesk.passing("grey-store"));
        } finally {
            connection.close();
        }
    }

    /**
     * Deleting a card disables each intent that card anchored.
     * A card that still anchors the same intent does not keep it enabled.
     * The intent stays. The feed for the removed card goes.
     * The test writes a temporary yaml that sets the vault mode to ram, loads it, and opens a ram vault named {@code f343}.
     * The test inserts a workspace, canvas {@code canvas-d}, and cells {@code cell-gone}, {@code cell-stay}, and {@code cell-plain}.
     * The test saves {@code house} and {@code bird}, and inserts feeds from {@code cell-gone} to {@code house}, {@code bird}, and {@code porch}, plus {@code cell-stay} to {@code house}.
     * The test deletes {@code cell-gone}, {@code cell-plain}, an empty id, and a null id, with {@code cell-stay} remaining.
     * The test checks that the returned names are {@code house} and {@code bird} and not {@code porch}.
     * The test checks that the {@code cell-gone} feeds are gone, that {@code cell-stay} still holds {@code house}, that two nodes and two disabled acts remain, that no node is excluded, and that one cell remains.
     * The test loads the canvas and checks that the load speaks nothing, that {@code house} and {@code bird} are disabled and not excluded, and that both intents stay.
     * The test deletes {@code cell-stay} and checks that the returned name is {@code house}.
     * The test checks that the {@code cell-stay} feed is gone, that one disabled act remains for {@code house}, that two nodes remain, and that the loaded {@code house} is disabled and not excluded.
     * The test deletes with empty lists and checks that no names return.
     * The test closes the vault, shuts down {@code jdbc:h2:mem:aetheris} when the vault opened, and deletes the yaml file.
     * The test does not leave the yaml file and it does not exclude the nodes.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aDeletedCellDisablesTheAnchoredIntent() throws Exception {
        Path yamlPath = Files.createTempFile("f343-vault", ".yaml");
        VaultStore vault = null;
        boolean opened = false;
        try {
            Files.write(yamlPath, "aetheris:\n  vault:\n    mode: ram\n".getBytes(StandardCharsets.UTF_8));
            AetherisYaml yaml = AetherisYaml.load(new String[] {"--aetheris-yaml", yamlPath.toString()});
            assertTrue(yaml.isRamVault());
            vault = new VaultStore(yaml, "f343");
            assertTrue(vault.isRam());
            vault.open();
            opened = true;
            Connection setup = vault.borrow();
            try {
                Statement st = setup.createStatement();
                try {
                    st.execute(
                            "INSERT INTO workspace (id, username, name, created_ms)"
                                    + " VALUES ('ws-d', 'f343', 'desk', 1)");
                    st.execute(
                            "INSERT INTO canvas (id, workspace_id, name, cell_order, created_ms)"
                                    + " VALUES ('canvas-d', 'ws-d', 'desk', 'cell-gone,cell-stay,cell-plain', 1)");
                    st.execute(
                            "INSERT INTO cell (id, canvas_id, turn_index, branch_id, column_position,"
                                    + " context_state, is_ephemeral, collapsed, head_lock, user_clob,"
                                    + " assistant_clob, created_ms)"
                                    + " VALUES ('cell-gone', 'canvas-d', 1, 'main', 0, 'INCLUDED',"
                                    + " FALSE, FALSE, FALSE, 'a', 'b', 1)");
                    st.execute(
                            "INSERT INTO cell (id, canvas_id, turn_index, branch_id, column_position,"
                                    + " context_state, is_ephemeral, collapsed, head_lock, user_clob,"
                                    + " assistant_clob, created_ms)"
                                    + " VALUES ('cell-stay', 'canvas-d', 2, 'main', 0, 'INCLUDED',"
                                    + " FALSE, FALSE, FALSE, 'c', 'd', 2)");
                    st.execute(
                            "INSERT INTO cell (id, canvas_id, turn_index, branch_id, column_position,"
                                    + " context_state, is_ephemeral, collapsed, head_lock, user_clob,"
                                    + " assistant_clob, created_ms)"
                                    + " VALUES ('cell-plain', 'canvas-d', 3, 'main', 0, 'INCLUDED',"
                                    + " FALSE, FALSE, FALSE, 'e', 'f', 3)");
                } finally {
                    st.close();
                }
                GraphStore store = new GraphStore(setup);
                GraphModel model = new GraphModel("talk");
                model.addIntent("house");
                model.addIntent("bird");
                store.save(model, "canvas-d");
                store.insertFeed("cell-gone", "house", "canvas-d");
                store.insertFeed("cell-gone", "bird", "canvas-d");
                store.insertFeed("cell-gone", "porch", "canvas-d");
                store.insertFeed("cell-stay", "house", "canvas-d");
            } finally {
                setup.close();
            }
            ArrayList<String> removed = new ArrayList<String>();
            removed.add("cell-gone");
            removed.add("cell-plain");
            removed.add("");
            removed.add(null);
            CellRecord stay = new CellRecord();
            stay.id = "cell-stay";
            stay.state = CellState.INCLUDED;
            stay.branchId = "main";
            stay.userText = "c";
            stay.assistantText = "d";
            ArrayList<CellRecord> remaining = new ArrayList<CellRecord>();
            remaining.add(stay);
            List<String> names = vault.deleteTurns("canvas-d", removed, remaining);
            assertEquals(2, names.size());
            assertTrue(names.contains("house"));
            assertTrue(names.contains("bird"));
            assertFalse(names.contains("porch"));
            Connection check = vault.borrow();
            try {
                GraphStore store = new GraphStore(check);
                assertFalse(store.feedHeld("cell-gone", "house"));
                assertFalse(store.feedHeld("cell-gone", "bird"));
                assertTrue(store.feedHeld("cell-stay", "house"));
                assertEquals(2, count(check, "SELECT COUNT(*) FROM graph_node"));
                assertEquals(2, count(check, "SELECT COUNT(*) FROM graph_act WHERE act='disabled'"));
                assertEquals(0, count(check, "SELECT COUNT(*) FROM graph_node WHERE excluded=TRUE"));
                assertEquals(1, count(check, "SELECT COUNT(*) FROM cell WHERE canvas_id='canvas-d'"));
                GraphModel loaded = new GraphModel("talk");
                final int[] heard = new int[1];
                loaded.hear(new GraphModelListener() {
                    @Override
                    public void notice(String card, String mark) {
                        heard[0]++;
                    }
                });
                store.load(loaded, "canvas-d");
                assertEquals(0, heard[0]);
                assertTrue(loaded.disabled("house"));
                assertTrue(loaded.disabled("bird"));
                assertFalse(loaded.excluded("house"));
                assertFalse(loaded.excluded("bird"));
                assertTrue(loaded.hasIntent("house"));
                assertTrue(loaded.hasIntent("bird"));
            } finally {
                check.close();
            }
            ArrayList<String> second = new ArrayList<String>();
            second.add("cell-stay");
            List<String> again = vault.deleteTurns("canvas-d", second, new ArrayList<CellRecord>());
            assertEquals(1, again.size());
            assertEquals("house", again.get(0));
            Connection after = vault.borrow();
            try {
                GraphStore store = new GraphStore(after);
                assertFalse(store.feedHeld("cell-stay", "house"));
                assertEquals(1, count(after, "SELECT COUNT(*) FROM graph_act WHERE act='disabled' AND node_name='house'"));
                assertEquals(2, count(after, "SELECT COUNT(*) FROM graph_node"));
                GraphModel loaded = new GraphModel("talk");
                store.load(loaded, "canvas-d");
                assertTrue(loaded.disabled("house"));
                assertFalse(loaded.excluded("house"));
                List<String> none = vault.deleteTurns("canvas-d", new ArrayList<String>(), new ArrayList<CellRecord>());
                assertEquals(0, none.size());
            } finally {
                after.close();
            }
        } finally {
            if (vault != null) {
                vault.close();
            }
            if (opened) {
                Connection end = DriverManager.getConnection("jdbc:h2:mem:aetheris", "sa", "");
                Statement shut = end.createStatement();
                try {
                    shut.execute("SHUTDOWN");
                } finally {
                    shut.close();
                }
            }
            Files.deleteIfExists(yamlPath);
        }
    }

    /**
     * A seated graph for that canvas greys the intent.
     * A different canvas is left alone.
     * A login that is not seated does not ask.
     * The test opens memory database {@code disable-live}, saves {@code house} with word {@code roof} on {@code canvas-g}, seats {@code disable-live}, and checks that the pane has {@code house}.
     * The test adds {@code bird} on the pane and disables {@code bird} on {@code canvas-other}. The test checks that {@code bird} is not disabled.
     * The test disables {@code house} for login {@code disable-absent} and checks that the walk is not passing.
     * The test disables {@code house} and {@code missing} on {@code canvas-g} for the seated login.
     * The test waits up to 8000 milliseconds until the pane and the loaded canvas show {@code house} disabled and not excluded, and {@code bird} not disabled.
     * The test checks the dark gray fills of {@code house} and {@code roof}, alpha 1 on {@code house}, and that the seated login is not passing.
     * The other canvas is left alone. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aSeatedCanvasGreysTheDisabledIntent() throws Exception {
        Connection connection = open("disable-live");
        try {
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            seed.takeWords("house", "roof");
            new GraphStore(connection).save(seed, "canvas-g");
            GraphPane pane = GraphDesk.pane("disable-live", "talk");
            GraphDesk.seat("disable-live", connection, "canvas-g");
            assertTrue(pane.model().hasIntent("house"));
            pane.model().addIntent("bird");
            List<String> other = new ArrayList<String>();
            other.add("bird");
            GraphDesk.disable("disable-live", "canvas-other", other);
            assertFalse(pane.model().disabled("bird"));
            List<String> absent = new ArrayList<String>();
            absent.add("house");
            GraphDesk.disable("disable-absent", "canvas-g", absent);
            assertFalse(GraphDesk.passing("disable-absent"));
            List<String> names = new ArrayList<String>();
            names.add("house");
            names.add("missing");
            GraphDesk.disable("disable-live", "canvas-g", names);
            long end = System.currentTimeMillis() + 8000L;
            boolean stored = false;
            while (System.currentTimeMillis() < end) {
                if (pane.model().disabled("house") && !pane.model().disabled("bird")) {
                    GraphModel loaded = new GraphModel("talk");
                    try {
                        new GraphStore(connection).load(loaded, "canvas-g");
                    } catch (SQLException busy) {
                        Thread.sleep(20L);
                        continue;
                    }
                    if (loaded.disabled("house") && !loaded.excluded("house") && !loaded.disabled("bird")) {
                        stored = true;
                        break;
                    }
                }
                Thread.sleep(20L);
            }
            assertTrue(stored);
            assertTrue(pane.model().disabled("house"));
            assertFalse(pane.model().excluded("house"));
            assertEquals(Color.DARK_GRAY, pane.picture().fill("house"));
            assertEquals(Color.DARK_GRAY, pane.picture().fill("roof"));
            assertEquals(1f, pane.picture().alpha("house"));
            assertFalse(GraphDesk.passing("disable-live"));
        } finally {
            connection.close();
        }
    }

    /**
     * A saved cell feed returns as a light carry.
     * The load does not speak. A later exclude speaks that card.
     * A second save keeps the feed. An excluded reload stays silent.
     * The test opens memory database {@code carry-feed}, saves {@code house} on {@code canvas-c}, inserts feed {@code card-1}, and saves again.
     * The test checks that the feed is held, loads under a listener, and checks that the load speaks nothing.
     * The test checks that {@code house} is present and not excluded, and that the held carry is {@code house} with {@code card-1}.
     * The test excludes {@code house} and checks the notice {@code card-1 excluded}.
     * The test saves, checks that the feed is still held, and loads again under a new listener.
     * The test checks that the excluded reload speaks nothing, that {@code house} is excluded, and that the carry card is still {@code card-1}.
     * The test includes {@code house} and checks the notice {@code card-1 included}.
     * The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aLightFeedSpeaksAfterLoad() throws Exception {
        Connection connection = open("carry-feed");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel model = new GraphModel("talk");
            model.addIntent("house");
            store.save(model, "canvas-c");
            store.insertFeed("card-1", "house", "canvas-c");
            store.save(model, "canvas-c");
            assertTrue(store.feedHeld("card-1", "house"));
            final List<String> cards = new ArrayList<String>();
            GraphModel loaded = new GraphModel("talk");
            loaded.hear(new GraphModelListener() {
                @Override
                public void notice(String card, String mark) {
                    cards.add(card + " " + mark);
                }
            });
            store.load(loaded, "canvas-c");
            assertEquals(0, cards.size());
            assertTrue(loaded.hasIntent("house"));
            assertFalse(loaded.excluded("house"));
            assertEquals(1, loaded.heldCarries().size());
            assertEquals("house", loaded.heldCarries().get(0)[0]);
            assertEquals("card-1", loaded.heldCarries().get(0)[1]);
            loaded.exclude("house");
            assertEquals(List.of("card-1 excluded"), cards);
            store.save(loaded, "canvas-c");
            assertTrue(store.feedHeld("card-1", "house"));
            final List<String> againCards = new ArrayList<String>();
            GraphModel again = new GraphModel("talk");
            again.hear(new GraphModelListener() {
                @Override
                public void notice(String card, String mark) {
                    againCards.add(card + " " + mark);
                }
            });
            store.load(again, "canvas-c");
            assertEquals(0, againCards.size());
            assertTrue(again.excluded("house"));
            assertEquals("card-1", again.heldCarries().get(0)[1]);
            again.include("house");
            assertEquals(List.of("card-1 included"), againCards);
        } finally {
            connection.close();
        }
    }

    /**
     * A graph load leaves the stored rows alone.
     * The footer mood does not paint a new aim onto that graph.
     * A stored pin stays.
     * The test opens memory database {@code load-mood}, saves pinned {@code house} on {@code canvas-load-mood}, and hears mood {@code warm hearth} before the seat.
     * The test seats {@code load-mood}, waits for the model thread, and checks that the pane has pinned {@code house}.
     * The test checks that {@code warm} and {@code hearth} are absent, that the mood is not live, and that {@code house} is not disabled.
     * The test does not save after the mood line, and it closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aGraphLoadIgnoresMood() throws Exception {
        Connection connection = open("load-mood");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            seed.pin("house");
            store.save(seed, "canvas-load-mood");
            GraphDesk.hearMood("load-mood", true, "warm hearth");
            GraphDesk.seat("load-mood", connection, "canvas-load-mood");
            GraphPane pane = GraphDesk.pane("load-mood", "talk");
            awaitModel("load-mood");
            assertTrue(pane.model().hasIntent("house"));
            assertTrue(pane.model().pinned("house"));
            assertFalse(pane.model().hasIntent("warm"));
            assertFalse(pane.model().hasIntent("hearth"));
            assertFalse(pane.model().moodLive());
            assertFalse(pane.model().disabled("house"));
        } finally {
            connection.close();
        }
    }

    /**
     * A quiet Load draws no mood intent.
     * The graph and the inspector both omit those words.
     * A live Load keeps the mood intent.
     * The live line sets the mood live and new, and it does not add {@code warm} or {@code hearth}.
     * The test opens memory database {@code quiet-load}, saves {@code house} on {@code canvas-quiet-load}, seats {@code quiet-load}, and checks that the pane has {@code house}.
     * The test hears quiet mood {@code warm hearth} and waits until {@code warm} and {@code hearth} are present. The mood is not live.
     * The test reloads an empty turn list through a door that returns an empty string, and waits until the walk is not passing and {@code warm} and {@code house} are gone.
     * The test checks that {@code hearth} is also gone and that the inspector names omit {@code warm} and {@code hearth}.
     * The test hears the same words live and waits until the mood is live and new.
     * The test checks that {@code warm} and {@code hearth} are still absent from the model and from the inspector.
     * The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aQuietLoadDrawsNoMoodIntent() throws Exception {
        Connection connection = open("quiet-load");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-quiet-load");
            GraphDesk.seat("quiet-load", connection, "canvas-quiet-load");
            GraphPane pane = GraphDesk.pane("quiet-load", "talk");
            awaitModel("quiet-load");
            assertTrue(pane.model().hasIntent("house"));
            GraphDesk.hearMood("quiet-load", false, "warm hearth");
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (pane.model().hasIntent("warm") && pane.model().hasIntent("hearth")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertTrue(pane.model().hasIntent("warm"));
            assertTrue(pane.model().hasIntent("hearth"));
            assertFalse(pane.model().moodLive());
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    return "";
                }
            };
            GraphDesk.reload("quiet-load", new ArrayList<GraphTurn>(), door);
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("quiet-load") && !pane.model().hasIntent("warm")
                        && !pane.model().hasIntent("house")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("quiet-load"));
            assertFalse(pane.model().hasIntent("warm"));
            assertFalse(pane.model().hasIntent("hearth"));
            assertFalse(pane.model().hasIntent("house"));
            assertFalse(pane.inspector().names().contains("warm"));
            assertFalse(pane.inspector().names().contains("hearth"));
            GraphDesk.hearMood("quiet-load", true, "warm hearth");
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (pane.model().moodLive() && pane.model().moodNew()) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertTrue(pane.model().moodLive());
            assertTrue(pane.model().moodNew());
            assertFalse(pane.model().hasIntent("warm"));
            assertFalse(pane.model().hasIntent("hearth"));
            assertFalse(pane.inspector().names().contains("warm"));
            assertFalse(pane.inspector().names().contains("hearth"));
        } finally {
            connection.close();
        }
    }

    /**
     * Turning mood on for a poured graph asks once for the inserted aims.
     * The reasoning spinner shows while that ask is in flight.
     * The same words do not ask again. A quiet switch does not ask.
     * A window that carries nothing does not show the spinner.
     * The test opens memory database {@code mood-spin}, saves {@code house} on {@code canvas-mood-spin}, seats {@code mood-spin}, and checks that the mood is not live and rendering is off.
     * The test maps one carried turn through a door that counts asks and returns an empty string. The test checks that the door was not asked and rendering stays off.
     * The test hears live mood {@code warm hearth} and checks that the mood is live and that {@code warm} and {@code hearth} are present.
     * The test maps the carried turn through a door that waits inside the ask. The ask records the brief and returns an intent pass whose act and shift are {@code none}.
     * The test waits until the ask count is 1, waits on the event thread, and checks that rendering is on.
     * The test checks that the brief contains {@code opening: map}, {@code This is an intent mapping check.}, and {@code - warm}.
     * The test releases the ask, waits for the model thread, waits on the event thread, and checks that rendering is off and that {@code house} and {@code warm} remain.
     * The test maps the same carried turn again and checks that the ask count stays 1 and rendering stays off.
     * The test hears the mood quiet, maps again, and checks that the ask count stays 1, rendering stays off, and the mood is not live.
     * The test opens memory database {@code mood-spin-parked}, saves {@code house}, seats it, and maps a carried turn through a fresh counter.
     * The test hears live mood {@code warm} and maps a turn that is not carried.
     * The test waits on the event thread and checks that the counter is 0, rendering is off, and {@code warm} is present.
     * The test does not leave rendering on. It closes both connections.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aMoodUpdateSpinsWhileTheMapAsks() throws Exception {
        Connection connection = open("mood-spin");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-mood-spin");
            GraphDesk.seat("mood-spin", connection, "canvas-mood-spin");
            final GraphPane pane = GraphDesk.pane("mood-spin", "talk");
            awaitModel("mood-spin");
            assertTrue(pane.model().hasIntent("house"));
            assertFalse(pane.model().moodLive());
            assertFalse(pane.renderingOn());
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird on the lane", true));
            final int[] asked = new int[1];
            GraphDoor counter = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    asked[0]++;
                    return "";
                }
            };
            GraphDesk.mapMood("mood-spin", turns, counter);
            awaitModel("mood-spin");
            assertEquals(0, asked[0]);
            assertFalse(pane.renderingOn());
            final Object gate = new Object();
            final boolean[] release = new boolean[] {false};
            final String[] brief = new String[1];
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String text) throws Exception {
                    brief[0] = text;
                    synchronized (gate) {
                        asked[0]++;
                        while (!release[0]) {
                            gate.wait();
                        }
                    }
                    return "intent-pass: 1\n"
                            + "act:\n- none\n"
                            + "shift:\n- none\n";
                }
            };
            GraphDesk.hearMood("mood-spin", true, "warm hearth");
            awaitModel("mood-spin");
            assertTrue(pane.model().moodLive());
            assertTrue(pane.model().hasIntent("warm"));
            assertTrue(pane.model().hasIntent("hearth"));
            GraphDesk.mapMood("mood-spin", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && asked[0] < 1) {
                Thread.sleep(20L);
            }
            assertEquals(1, asked[0]);
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    // the spinner start posts onto the event thread
                }
            });
            assertTrue(pane.renderingOn());
            assertTrue(brief[0].contains("opening: map\n"));
            assertTrue(brief[0].contains("This is an intent mapping check."));
            assertTrue(brief[0].contains("- warm\n"));
            synchronized (gate) {
                release[0] = true;
                gate.notifyAll();
            }
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end && asked[0] < 1) {
                Thread.sleep(20L);
            }
            awaitModel("mood-spin");
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    // the spinner stop posts onto the event thread
                }
            });
            assertFalse(pane.renderingOn());
            assertTrue(pane.model().hasIntent("house"));
            assertTrue(pane.model().hasIntent("warm"));
            GraphDesk.mapMood("mood-spin", turns, counter);
            awaitModel("mood-spin");
            assertEquals(1, asked[0]);
            assertFalse(pane.renderingOn());
            GraphDesk.hearMood("mood-spin", false, "warm hearth");
            awaitModel("mood-spin");
            GraphDesk.mapMood("mood-spin", turns, counter);
            awaitModel("mood-spin");
            assertEquals(1, asked[0]);
            assertFalse(pane.renderingOn());
            assertFalse(pane.model().moodLive());
        } finally {
            connection.close();
        }
        Connection parked = open("mood-spin-parked");
        try {
            GraphStore store = new GraphStore(parked);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-mood-parked");
            GraphDesk.seat("mood-spin-parked", parked, "canvas-mood-parked");
            GraphPane pane = GraphDesk.pane("mood-spin-parked", "talk");
            awaitModel("mood-spin-parked");
            List<GraphTurn> held = new ArrayList<GraphTurn>();
            held.add(new GraphTurn("card-1", "turn-1", "bird on the lane", true));
            final int[] asked = new int[1];
            GraphDoor counter = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    asked[0]++;
                    return "";
                }
            };
            GraphDesk.mapMood("mood-spin-parked", held, counter);
            awaitModel("mood-spin-parked");
            GraphDesk.hearMood("mood-spin-parked", true, "warm");
            awaitModel("mood-spin-parked");
            List<GraphTurn> quiet = new ArrayList<GraphTurn>();
            quiet.add(new GraphTurn("card-1", "turn-1", "bird on the lane", false));
            GraphDesk.mapMood("mood-spin-parked", quiet, counter);
            awaitModel("mood-spin-parked");
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    // an empty window does not post a spinner
                }
            });
            assertEquals(0, asked[0]);
            assertFalse(pane.renderingOn());
            assertTrue(pane.model().hasIntent("warm"));
        } finally {
            parked.close();
        }
    }

    /**
     * A quiet mood line stays excluded after Clear turns.
     * The next sealed turn still walks opening fresh.
     * The old aim is gone.
     * The test opens memory database {@code clear-mood}, saves pinned {@code house} on {@code canvas-mood}, seats {@code clear-mood}, and checks that the pane has {@code house}.
     * The test hears quiet mood {@code warm hearth} and checks that {@code warm} is excluded.
     * The test zeros the canvas and waits until {@code house} is gone and {@code warm} is still excluded.
     * The test checks that the pin is gone.
     * The test seals one turn that returns a shelter pass and waits until the walk is not passing and the pane has {@code shelter}.
     * The test checks that {@code house} is gone, that {@code warm} stays excluded, and that the first brief contains {@code opening: fresh}.
     * The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aQuietMoodClearStillWalksTheFirstTurn() throws Exception {
        Connection connection = open("clear-mood");
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            seed.pin("house");
            store.save(seed, "canvas-mood");
            GraphDesk.seat("clear-mood", connection, "canvas-mood");
            GraphPane pane = GraphDesk.pane("clear-mood", "talk");
            awaitModel("clear-mood");
            assertTrue(pane.model().hasIntent("house"));
            GraphDesk.hearMood("clear-mood", false, "warm hearth");
            awaitModel("clear-mood");
            assertTrue(pane.model().excluded("warm"));
            GraphDesk.zero("clear-mood", "canvas-mood");
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!pane.model().hasIntent("house") && pane.model().excluded("warm")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(pane.model().hasIntent("house"));
            assertFalse(pane.model().pinned("house"));
            assertTrue(pane.model().excluded("warm"));
            final List<String> briefs = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.seal("clear-mood", turns, door);
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("clear-mood") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("clear-mood"));
            assertFalse(pane.model().hasIntent("house"));
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(pane.model().excluded("warm"));
            assertTrue(briefs.size() >= 1);
            assertTrue(briefs.get(0).contains("opening: fresh\n"));
        } finally {
            connection.close();
        }
    }

    /**
     * Clear turns rebuilds the tabs before the zero.
     * That rebuild seats another canvas. The cleared canvas is seated again.
     * A snapshot taken before the delete is not the start.
     * The next sealed turn walks opening fresh. The old pin is gone.
     * The test opens memory database {@code clear-return}, saves pinned {@code house} on {@code canvas-cleared} and {@code barn} on {@code canvas-other}, seats the cleared canvas, and checks the pin.
     * The test posts a vault runnable that waits until the test releases it, and checks that the runnable has entered.
     * The test holds the login, seats {@code canvas-other}, and checks that the pane has {@code barn}.
     * The test zeros {@code canvas-cleared}, waits for the model thread, holds again, and seats {@code canvas-cleared}.
     * The test releases the vault runnable, waits for the model thread, and seals one turn that returns a shelter pass.
     * The test waits until the walk is not passing and the pane has {@code shelter}.
     * The test checks that {@code house} and its pin are gone and that the first brief contains {@code opening: fresh}.
     * The test releases the latch again and closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aClearedCanvasStaysAtTheStartWhenTheSeatReturns() throws Exception {
        Connection connection = open("clear-return");
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            seed.pin("house");
            store.save(seed, "canvas-cleared");
            GraphModel other = new GraphModel("talk");
            other.addIntent("barn");
            store.save(other, "canvas-other");
            GraphDesk.seat("clear-return", connection, "canvas-cleared");
            GraphPane pane = GraphDesk.pane("clear-return", "talk");
            awaitModel("clear-return");
            assertTrue(pane.model().pinned("house"));
            GraphDesk.vault("clear-return", new Runnable() {
                @Override
                public void run() {
                    entered.countDown();
                    try {
                        release.await();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            assertTrue(entered.await(8L, TimeUnit.SECONDS));
            GraphDesk.hold("clear-return");
            GraphDesk.seat("clear-return", connection, "canvas-other");
            assertTrue(pane.model().hasIntent("barn"));
            GraphDesk.zero("clear-return", "canvas-cleared");
            awaitModel("clear-return");
            GraphDesk.hold("clear-return");
            GraphDesk.seat("clear-return", connection, "canvas-cleared");
            release.countDown();
            awaitModel("clear-return");
            final List<String> briefs = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) {
                    briefs.add(brief);
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.seal("clear-return", turns, door);
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("clear-return") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("clear-return"));
            assertFalse(pane.model().hasIntent("house"));
            assertFalse(pane.model().pinned("house"));
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(briefs.size() >= 1);
            assertTrue(briefs.get(0).contains("opening: fresh\n"));
        } finally {
            release.countDown();
            connection.close();
        }
    }

    /**
     * A sealed turn that arrives during a walk waits.
     * The inspector shows pending updates and that count.
     * The row hides when the waiting turn's walk starts.
     * The test opens memory database {@code pending-walk}, saves {@code house} on {@code canvas-pending}, seats {@code pending-walk}, and checks that the pane has {@code house}.
     * The test seals {@code turn-1} through a door that waits until the test releases it, and waits until that ask has entered.
     * The test seals {@code turn-1} and {@code turn-2} and waits until the pending line is {@code pending updates: 1}.
     * The test releases the first ask and waits until the walk is not passing and the pending line is absent.
     * The test checks that the walk is not passing and that the pending line is null.
     * The test releases the latch again and closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aWaitingTurnShowsUnderTheInspector() throws Exception {
        Connection connection = open("pending-walk");
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-pending");
            GraphDesk.seat("pending-walk", connection, "canvas-pending");
            final GraphPane pane = GraphDesk.pane("pending-walk", "talk");
            awaitModel("pending-walk");
            assertTrue(pane.model().hasIntent("house"));
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) throws Exception {
                    entered.countDown();
                    release.await(8L, TimeUnit.SECONDS);
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            List<GraphTurn> first = new ArrayList<GraphTurn>();
            first.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.seal("pending-walk", first, door);
            assertTrue(entered.await(8L, TimeUnit.SECONDS));
            List<GraphTurn> second = new ArrayList<GraphTurn>();
            second.add(new GraphTurn("card-1", "turn-1", "bird"));
            second.add(new GraphTurn("card-2", "turn-2", "nest"));
            GraphDesk.seal("pending-walk", second, door);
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
            release.countDown();
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("pending-walk") && pendingLine(pane) == null) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("pending-walk"));
            assertNull(pendingLine(pane));
        } finally {
            release.countDown();
            connection.close();
        }
    }

    /**
     * A load of several turns counts the turns that still sit after the ask in flight.
     * The inspector foot shows pending updates and that count.
     * The last turn hides the row.
     * The test opens memory database {@code load-count}, saves {@code house} on {@code canvas-load}, seats {@code load-count}, and checks that the pane has {@code house}.
     * The door records the pending line on each ask. The first ask waits for release and returns a shelter pass. The second returns a porch pass. The third returns a kettle pass.
     * The test reloads three turns. The first and third are carried. The second is not.
     * The test waits until the first ask has entered and checks the pending line {@code pending updates: 2}.
     * The test releases the ask and waits until the walk is not passing, the pending line is absent, and the pane has {@code kettle}.
     * The test checks three recorded lines: {@code pending updates: 2}, {@code pending updates: 1}, and null.
     * The test checks that {@code house} is gone and that {@code shelter} is present.
     * The test releases the latch again and closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aLoadCountsTheTurnsThatRemain() throws Exception {
        Connection connection = open("load-count");
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-load");
            GraphDesk.seat("load-count", connection, "canvas-load");
            final GraphPane pane = GraphDesk.pane("load-count", "talk");
            awaitModel("load-count");
            assertTrue(pane.model().hasIntent("house"));
            final List<String> lines = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) throws Exception {
                    lines.add(pendingLine(pane));
                    if (lines.size() == 1) {
                        entered.countDown();
                        release.await(8L, TimeUnit.SECONDS);
                        return passLine("turn-1", "shelter", "bird");
                    }
                    if (lines.size() == 2) {
                        return passLine("turn-2", "porch", "lane");
                    }
                    return passLine("turn-3", "kettle", "steam");
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird on the roof", true));
            turns.add(new GraphTurn("card-2", "turn-2", "old lane", false));
            turns.add(new GraphTurn("card-3", "turn-3", "steam rises", true));
            GraphDesk.reload("load-count", turns, door);
            assertTrue(entered.await(8L, TimeUnit.SECONDS));
            assertEquals("pending updates: 2", pendingLine(pane));
            release.countDown();
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("load-count") && pendingLine(pane) == null
                        && pane.model().hasIntent("kettle")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("load-count"));
            assertNull(pendingLine(pane));
            assertEquals(3, lines.size());
            assertEquals("pending updates: 2", lines.get(0));
            assertEquals("pending updates: 1", lines.get(1));
            assertNull(lines.get(2));
            assertFalse(pane.model().hasIntent("house"));
            assertTrue(pane.model().hasIntent("shelter"));
        } finally {
            release.countDown();
            connection.close();
        }
    }

    /**
     * A load of one turn is the last turn.
     * The inspector foot stays hidden while that ask is in flight.
     * The test opens memory database {@code load-last}, saves {@code house} on {@code canvas-last}, seats {@code load-last}, and checks that the pane has {@code house}.
     * The door records the pending line, waits for release, and returns a shelter pass.
     * The test reloads one turn, waits until the ask has entered, and checks that the pending line is null.
     * The test releases the ask and waits until the walk is not passing and the pane has {@code shelter}.
     * The test checks that the pending line is still null and that the one recorded line was null.
     * The test releases the latch again and closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void aLoadOfTheLastTurnHidesTheRow() throws Exception {
        Connection connection = open("load-last");
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-last");
            GraphDesk.seat("load-last", connection, "canvas-last");
            final GraphPane pane = GraphDesk.pane("load-last", "talk");
            awaitModel("load-last");
            assertTrue(pane.model().hasIntent("house"));
            final List<String> lines = new ArrayList<String>();
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) throws Exception {
                    lines.add(pendingLine(pane));
                    entered.countDown();
                    release.await(8L, TimeUnit.SECONDS);
                    return passLine("turn-1", "shelter", "bird");
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "bird"));
            GraphDesk.reload("load-last", turns, door);
            assertTrue(entered.await(8L, TimeUnit.SECONDS));
            assertNull(pendingLine(pane));
            release.countDown();
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("load-last") && pane.model().hasIntent("shelter")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("load-last"));
            assertNull(pendingLine(pane));
            assertEquals(1, lines.size());
            assertNull(lines.get(0));
        } finally {
            release.countDown();
            connection.close();
        }
    }

    /**
     * A load publishes the window when each turn starts.
     * An update publishes the continued window before that ask returns.
     * Another login stays empty. The test does not open a socket.
     * The test opens memory database {@code heat-live}, saves {@code house} on {@code canvas-heat}, seats {@code heat-live}, and checks that the pane has {@code house}.
     * The door keeps the text sent so far. While an ask is in flight, {@code context} returns that text including the current brief. After the reply, the held text gains an {@code assistant} block and the in-flight text is cleared. {@code begin} clears all three fields.
     * The first ask returns a shelter pass, the second a porch pass, and a later ask a kettle pass. Each ask waits until the test releases it.
     * The test reloads turns {@code porch light} and {@code harbor bell} and waits for the first ask.
     * The test checks that the desk context equals the door context, that it contains {@code porch light}, that its token count is greater than 1, and that login {@code heat-other} has an empty context.
     * The test releases the first ask, waits for the second, and checks that the context contains {@code harbor bell} and {@code assistant} and that its token count grew.
     * The test releases the second ask and waits until the walk is not passing and the pane has {@code porch}. The pane also has {@code shelter}.
     * The test records the quiet context, folds a third turn {@code kettle steam}, and waits for that ask.
     * The test checks that the live context equals the door context, that it contains {@code kettle steam} and {@code assistant}, that its token count grew, and that {@code heat-other} is still empty.
     * The test releases the update and waits until the walk is not passing and the pane has {@code kettle}.
     * The test releases every latch and closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void theWindowIsLiveWhenTheTurnStarts() throws Exception {
        Connection connection = open("heat-live");
        final CountDownLatch first = new CountDownLatch(1);
        final CountDownLatch second = new CountDownLatch(1);
        final CountDownLatch update = new CountDownLatch(1);
        final CountDownLatch releaseFirst = new CountDownLatch(1);
        final CountDownLatch releaseSecond = new CountDownLatch(1);
        final CountDownLatch releaseUpdate = new CountDownLatch(1);
        try {
            GraphStore store = new GraphStore(connection);
            GraphModel seed = new GraphModel("talk");
            seed.addIntent("house");
            store.save(seed, "canvas-heat");
            GraphDesk.seat("heat-live", connection, "canvas-heat");
            final GraphPane pane = GraphDesk.pane("heat-live", "talk");
            awaitModel("heat-live");
            assertTrue(pane.model().hasIntent("house"));
            final Object gate = new Object();
            final String[] held = new String[] { "" };
            final String[] sent = new String[] { "" };
            final boolean[] flying = new boolean[] { false };
            final int[] asks = new int[] { 0 };
            GraphDoor door = new GraphDoor() {
                @Override
                public String ask(String brief) throws Exception {
                    int at;
                    synchronized (gate) {
                        sent[0] = held[0] + (brief == null ? "" : brief);
                        flying[0] = true;
                        asks[0] = asks[0] + 1;
                        at = asks[0];
                    }
                    if (at == 1) {
                        first.countDown();
                        releaseFirst.await(8L, TimeUnit.SECONDS);
                    } else if (at == 2) {
                        second.countDown();
                        releaseSecond.await(8L, TimeUnit.SECONDS);
                    } else {
                        update.countDown();
                        releaseUpdate.await(8L, TimeUnit.SECONDS);
                    }
                    String reply = at == 1
                            ? passLine("turn-1", "shelter", "bird")
                            : at == 2
                                    ? passLine("turn-2", "porch", "lane")
                                    : passLine("turn-3", "kettle", "steam");
                    synchronized (gate) {
                        held[0] = sent[0] + "assistant\n" + reply + "\n\n";
                        flying[0] = false;
                        sent[0] = "";
                    }
                    return reply;
                }

                @Override
                public String context() {
                    synchronized (gate) {
                        return flying[0] ? sent[0] : held[0];
                    }
                }

                @Override
                public void begin() {
                    synchronized (gate) {
                        held[0] = "";
                        sent[0] = "";
                        flying[0] = false;
                    }
                }
            };
            List<GraphTurn> turns = new ArrayList<GraphTurn>();
            turns.add(new GraphTurn("card-1", "turn-1", "porch light"));
            turns.add(new GraphTurn("card-2", "turn-2", "harbor bell"));
            GraphDesk.reload("heat-live", turns, door);
            assertTrue(first.await(8L, TimeUnit.SECONDS));
            String opening = GraphDesk.dslContext("heat-live");
            assertEquals(door.context(), opening);
            assertTrue(opening.contains("porch light"));
            int openingCount = new HeuristicTokenCounter().count(opening);
            assertTrue(openingCount > 1);
            assertEquals("", GraphDesk.dslContext("heat-other"));
            releaseFirst.countDown();
            assertTrue(second.await(8L, TimeUnit.SECONDS));
            String later = GraphDesk.dslContext("heat-live");
            assertEquals(door.context(), later);
            assertTrue(later.contains("harbor bell"));
            assertTrue(later.contains("assistant\n"));
            assertTrue(new HeuristicTokenCounter().count(later) > openingCount);
            releaseSecond.countDown();
            long end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("heat-live") && pane.model().hasIntent("porch")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("heat-live"));
            assertTrue(pane.model().hasIntent("shelter"));
            assertTrue(pane.model().hasIntent("porch"));
            String quiet = GraphDesk.dslContext("heat-live");
            assertTrue(quiet.contains("assistant\n"));
            int quietCount = new HeuristicTokenCounter().count(quiet);
            List<GraphTurn> sealed = new ArrayList<GraphTurn>();
            sealed.add(new GraphTurn("card-1", "turn-1", "porch light"));
            sealed.add(new GraphTurn("card-2", "turn-2", "harbor bell"));
            sealed.add(new GraphTurn("card-3", "turn-3", "kettle steam"));
            GraphDesk.fold("heat-live", sealed, door);
            assertTrue(update.await(8L, TimeUnit.SECONDS));
            String live = GraphDesk.dslContext("heat-live");
            assertEquals(door.context(), live);
            assertTrue(live.contains("kettle steam"));
            assertTrue(live.contains("assistant\n"));
            assertTrue(new HeuristicTokenCounter().count(live) > quietCount);
            assertEquals("", GraphDesk.dslContext("heat-other"));
            releaseUpdate.countDown();
            end = System.currentTimeMillis() + 8000L;
            while (System.currentTimeMillis() < end) {
                if (!GraphDesk.passing("heat-live") && pane.model().hasIntent("kettle")) {
                    break;
                }
                Thread.sleep(20L);
            }
            assertFalse(GraphDesk.passing("heat-live"));
            assertTrue(pane.model().hasIntent("kettle"));
        } finally {
            releaseFirst.countDown();
            releaseSecond.countDown();
            releaseUpdate.countDown();
            connection.close();
        }
    }

    /**
     * The method reads the pending line on the event thread.
     * The method calls {@link GraphPane#pendingLine} and returns that text.
     * The method does not replace the pane.
     *
     * @param pane The pane is the graph whose pending line is read.
     * @return The method returns that line. The line may be null.
     * @throws Exception The method declares {@link Exception} because waiting for the event thread can throw that failure.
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
     * The method posts a runnable through {@link GraphDesk#model} for {@code username}.
     * The method waits up to 8000 milliseconds for that runnable to run once.
     * The method checks that the runnable ran once.
     * The method does not close a connection.
     *
     * @param username The username is the login whose model thread runs the check.
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    private static void awaitModel(String username) throws Exception {
        final int[] ran = new int[1];
        GraphDesk.model(username, new Runnable() {
            @Override
            public void run() {
                ran[0]++;
            }
        });
        long end = System.currentTimeMillis() + 8000L;
        while (System.currentTimeMillis() < end && ran[0] < 1) {
            Thread.sleep(20L);
        }
        assertEquals(1, ran[0]);
    }

    /**
     * The method builds one intent-pass body.
     * The lines are, in order, intent-pass 1, the turn label, an act that says the aim was born inferred, a shift that says the aim was added, meat of the word on the aim, evidence that the aim sees the word, and a cell of the label and the aim.
     * The method does not open a connection and it does not change the three arguments.
     *
     * @param label The label is the turn name written on the turn line and the cell line.
     * @param aim The aim is the intent named in the act, the shift, the meat, the evidence, and the cell.
     * @param word The word is the meat word and the evidence word.
     * @return The method returns that text.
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
     * The method opens {@code jdbc:h2:mem:} plus {@code name} plus {@code ;DB_CLOSE_DELAY=-1} as {@code sa} with an empty password.
     * The method creates {@code cell} and {@code schema_version}, inserts version 2 for id 1, and applies the vault schema.
     * The method does not close the connection.
     *
     * @param name The name is the H2 memory database name.
     * @return The method returns the open connection.
     * @throws Exception The method declares {@link Exception} because opening the database can throw that failure.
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

    /**
     * The method executes {@code sql} on {@code connection}.
     * The method reads the first column of the first row as an int, then closes the result and the statement.
     * The method does not close the connection.
     *
     * @param connection The connection is the database to query.
     * @param sql The sql is the query. Its first column is an int.
     * @return The method returns that int.
     * @throws Exception The method declares {@link Exception} because the query can throw that failure.
     */
    private static int count(Connection connection, String sql) throws Exception {
        Statement statement = connection.createStatement();
        try {
            ResultSet rs = statement.executeQuery(sql);
            try {
                rs.next();
                return rs.getInt(1);
            } finally {
                rs.close();
            }
        } finally {
            statement.close();
        }
    }

    /**
     * The method concatenates the graph DDL constants in this order: node, referent, word, relation, relation end, evidence, cell feed, cell feed index, act, and seat.
     * The method does not open a connection and it does not change those constants.
     *
     * @return The method returns the joined text.
     */
    private static String joined() {
        return GraphSql.DDL_NODE
                + GraphSql.DDL_REFERENT
                + GraphSql.DDL_WORD
                + GraphSql.DDL_RELATION
                + GraphSql.DDL_RELATION_END
                + GraphSql.DDL_EVIDENCE
                + GraphSql.DDL_CELL_FEED
                + GraphSql.DDL_CELL_FEED_INDEX
                + GraphSql.DDL_ACT
                + GraphSql.DDL_SEAT;
    }

    /**
     * The test opens memory database {@code seats}, saves {@code house} and {@code bird} with referent {@code r-roof} on {@code canvas-s}, and seats {@code seat-user}.
     * The test records the layout seats of {@code house} and {@code roof}, nudges {@code house} by 17 and 19, and keeps the seats.
     * The test checks three force rows and that {@code house} and {@code roof} moved by 17 and 19.
     * The test seats {@code seat-two} and checks those moved x values.
     * The test opens page 11, records {@code bird}, nudges {@code bird} by 4 and 6, keeps the seats, and opens page 12.
     * The test checks that the force x of {@code house} is still the moved value.
     * The test seats {@code seat-three}, opens page 11, and checks layout name layered and the moved {@code bird} seat.
     * The test marks {@code house} inferred on the model that was saved, saves that model, and checks that the force seat of {@code house} and the layered seat of {@code bird} remain.
     * The test saves {@code barn} on {@code canvas-b}, keeps a force seat of 8, 9, and deletes {@code canvas-s}.
     * The test checks that {@code canvas-s} has no seat rows, that {@code canvas-b} has one, and that the barn x is 8.
     * The later save does not drop the kept seats. Deleting {@code canvas-s} does not delete the {@code canvas-b} seat. The test closes the connection.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception}.
     */
    @Test
    void seatsStayPerLayout() throws Exception {
        Connection connection = open("seats");
        try {
            GraphModel model = new GraphModel("talk");
            model.addIntent("house");
            model.addIntent("bird");
            model.referent("r-roof", "house", "roof");
            GraphStore store = new GraphStore(connection);
            store.save(model, "canvas-s");
            GraphDesk.seat("seat-user", connection, "canvas-s");
            GraphPane pane = GraphDesk.pane("seat-user", "talk");
            int houseX = pane.layoutX("house");
            int houseY = pane.layoutY("house");
            int roofX = pane.layoutX("roof");
            int roofY = pane.layoutY("roof");
            pane.nudge("house", 17, 19);
            pane.keepSeats();
            List<String[]> force = store.readSeats("canvas-s", "force");
            assertEquals(3, force.size());
            assertEquals(houseX + 17, seatAt(force, "house", 1));
            assertEquals(houseY + 19, seatAt(force, "house", 2));
            assertEquals(roofX + 17, seatAt(force, "roof", 1));
            assertEquals(roofY + 19, seatAt(force, "roof", 2));
            GraphDesk.seat("seat-two", connection, "canvas-s");
            GraphPane again = GraphDesk.pane("seat-two", "talk");
            assertEquals(houseX + 17, again.layoutX("house"));
            assertEquals(roofX + 17, again.layoutX("roof"));
            pane.showPage(11);
            int birdX = pane.layoutX("bird");
            int birdY = pane.layoutY("bird");
            pane.nudge("bird", 4, 6);
            pane.keepSeats();
            pane.showPage(12);
            assertEquals(houseX + 17, pane.layoutX("house"));
            GraphDesk.seat("seat-three", connection, "canvas-s");
            GraphPane third = GraphDesk.pane("seat-three", "talk");
            third.showPage(11);
            assertEquals("layered", third.layoutName());
            assertEquals(birdX + 4, third.layoutX("bird"));
            assertEquals(birdY + 6, third.layoutY("bird"));
            model.setMark("house", "inferred");
            store.save(model, "canvas-s");
            assertEquals(houseX + 17, seatAt(store.readSeats("canvas-s", "force"), "house", 1));
            assertEquals(birdX + 4, seatAt(store.readSeats("canvas-s", "layered"), "bird", 1));
            GraphModel other = new GraphModel("talk");
            other.addIntent("barn");
            store.save(other, "canvas-b");
            List<String[]> barn = new ArrayList<String[]>();
            barn.add(new String[] {"barn", "8", "9"});
            store.keep("canvas-b", "force", barn);
            store.deleteCanvas("canvas-s");
            assertEquals(0, count(connection, "SELECT COUNT(*) FROM graph_seat WHERE canvas_id='canvas-s'"));
            assertEquals(1, count(connection, "SELECT COUNT(*) FROM graph_seat WHERE canvas_id='canvas-b'"));
            assertEquals(8, seatAt(store.readSeats("canvas-b", "force"), "barn", 1));
        } finally {
            connection.close();
        }
    }

    /**
     * The method walks {@code rows} in order.
     * The method returns the integer in {@code column} of the first row whose column 0 equals {@code name}.
     * The method returns -1 when no row matches.
     * The method does not change the list.
     *
     * @param rows The rows are the seat records. Column 0 is the name.
     * @param name The name is the value expected in column 0.
     * @param column The column is the index parsed as an int.
     * @return The method returns that int, or -1 when the name is missing.
     */
    private static int seatAt(List<String[]> rows, String name, int column) {
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (row != null && name.equals(row[0])) {
                return Integer.parseInt(row[column]);
            }
        }
        return -1;
    }

    /**
     * The method reads {@code src/main/java/org/aetheris/lcarsgraph/} plus {@code name} as UTF-8.
     * The method does not edit the file.
     *
     * @param name The name is the file name under the lcarsgraph source folder.
     * @return The method returns the file text.
     * @throws Exception The method declares {@link Exception} because reading the file can throw that failure.
     */
    private static String source(String name) throws Exception {
        Path path = Path.of("src", "main", "java", "org", "aetheris", "lcarsgraph", name);
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
/*****************************************************************************************
 * End of Class: GraphVaultTest.java 122026
 ****************************************************************************************/

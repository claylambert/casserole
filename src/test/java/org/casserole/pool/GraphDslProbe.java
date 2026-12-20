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

package org.casserole.pool;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.aetheris.lcarsgraph.GraphDoor;
import org.aetheris.lcarsgraph.GraphDslDriver;
import org.aetheris.lcarsgraph.GraphModel;
import org.aetheris.lcarsgraph.GraphTurn;
import org.casserole.app.ui.ssh.GraphGrokDoor;

/**
 * The class asks the graph driver through the Grok door.
 * It is a forensics probe. It is not part of the test suite.
 * The argument {@code simple} sends two short turns. The argument {@code clay} reads that login's canvas and does not write it.
 * The key is not printed. The window text is not printed.
 */
public class GraphDslProbe {

    /**
     * The method runs one probe.
     * A missing argument uses {@code simple}.
     * The method reads {@code args[0]} when an argument is present.
     * The word {@code clay} calls {@link #clay} and returns.
     * Any other word, including {@code simple}, calls {@link #simple}.
     * The method does not print the key.
     *
     * @param args The args are the optional mode.
     * @return The method returns nothing.
     * @throws Exception The method throws this exception when the door cannot send.
     */
    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0] : "simple";
        if ("clay".equals(mode)) {
            clay();
            return;
        }
        simple();
    }

    /**
     * The method builds two short turns, one about a porch light and one about a green build and movie night.
     * The method calls {@link #run} with mode {@code simple}.
     * The method does not open a database.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link #run} declares that failure.
     */
    private static void simple() throws Exception {
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        turns.add(new GraphTurn("card-1", "turn-1",
                "The porch light is out. The license file still needs a line."));
        turns.add(new GraphTurn("card-2", "turn-2",
                "GitHub shows the casserole build is green. Movie night is Friday."));
        run("simple", turns);
    }

    /**
     * The method opens the H2 file at {@code ~/.aetheris/clay/vault/vault} in read-only mode with no file lock.
     * The method asks {@link #canvasId} for the canvas with the most cells.
     * A missing canvas prints {@code clay canvas 0} and returns.
     * Otherwise the method loads the turns, prints the turn count, and calls {@link #run} with mode {@code clay}.
     * The method closes the connection.
     * The method does not write the canvas.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the driver and the query can throw that failure.
     */
    private static void clay() throws Exception {
        String home = System.getProperty("user.home");
        String path = home + "/.aetheris/clay/vault/vault";
        String url = "jdbc:h2:file:" + path + ";IFEXISTS=TRUE;ACCESS_MODE_DATA=r;FILE_LOCK=NO";
        Class.forName("org.h2.Driver");
        Connection connection = DriverManager.getConnection(url, "sa", "");
        try {
            connection.setReadOnly(true);
            String canvas = canvasId(connection);
            if (canvas == null) {
                System.out.println("clay canvas 0");
                return;
            }
            List<GraphTurn> turns = turns(connection, canvas);
            System.out.println("clay turns " + turns.size());
            run("clay", turns);
        } finally {
            connection.close();
        }
    }

    /**
     * The method builds an empty {@link GraphModel} named {@code mode} and a counting door over a {@link GraphGrokDoor} for {@code grok-4.7}.
     * The method calls {@link GraphDslDriver#importEmpty}.
     * A thrown exception prints the mode and the exception's simple name and returns.
     * Otherwise the method prints the applied count, the intent count, the ask count, the repair count, and the elapsed milliseconds.
     * The method prints each fault and each intent id with its meat-word count.
     * The method does not print the key or the window text.
     *
     * @param mode The mode is {@code simple} or {@code clay}.
     * @param turns The turns are the cards to import.
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because building the door can throw that failure.
     */
    private static void run(String mode, List<GraphTurn> turns) throws Exception {
        GraphModel model = new GraphModel(mode);
        Count door = new Count(new GraphGrokDoor("grok-4.7"));
        long started = System.currentTimeMillis();
        int applied = 0;
        try {
            applied = GraphDslDriver.importEmpty(model, turns, door, null);
        } catch (Exception ex) {
            System.out.println(mode + " door " + ex.getClass().getSimpleName());
            return;
        }
        long elapsed = System.currentTimeMillis() - started;
        List<String> ids = model.intentIds();
        System.out.println(mode + " applied " + applied + " intents " + ids.size()
                + " asks " + door.asks + " repairs " + door.repairs + " ms " + elapsed);
        for (int i = 0; i < door.faults.size(); i++) {
            System.out.println("fault " + door.faults.get(i));
        }
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            System.out.println("intent " + id + " meats " + model.meatWords(id).size());
        }
    }

    /**
     * The method groups cells by canvas id and orders the groups by count descending.
     * The first row's canvas id is returned.
     * An empty table returns null.
     * The method closes the result set and the statement.
     * The method does not update a row.
     *
     * @param connection The connection is the read-only vault.
     * @return The method returns the busiest canvas id, or null.
     * @throws Exception The method declares {@link Exception} because the query can throw that failure.
     */
    private static String canvasId(Connection connection) throws Exception {
        Statement statement = connection.createStatement();
        try {
            ResultSet rows = statement.executeQuery(
                    "SELECT canvas_id, COUNT(*) AS n FROM cell GROUP BY canvas_id ORDER BY n DESC");
            try {
                if (rows.next()) {
                    return rows.getString(1);
                }
                return null;
            } finally {
                rows.close();
            }
        } finally {
            statement.close();
        }
    }

    /**
     * The method selects cells for {@code canvas} in turn-index order.
     * A quote in the canvas id is removed before it is placed in the query text.
     * An ephemeral cell is skipped.
     * A cell whose flattened user and assistant text is empty is skipped.
     * Each kept cell becomes a turn whose card id is the cell id, or empty when that id is null, and whose turn name is {@code turn-} plus the kept count.
     * The method closes the result set and the statement.
     * The method does not update a row.
     *
     * @param connection The connection is the read-only vault.
     * @param canvas The canvas id selects the cells.
     * @return The method returns the kept turns in query order.
     * @throws Exception The method declares {@link Exception} because the query can throw that failure.
     */
    private static List<GraphTurn> turns(Connection connection, String canvas) throws Exception {
        List<GraphTurn> turns = new ArrayList<GraphTurn>();
        Statement statement = connection.createStatement();
        try {
            ResultSet rows = statement.executeQuery(
                    "SELECT id, is_ephemeral, user_clob, assistant_clob FROM cell WHERE canvas_id='"
                            + canvas.replace("'", "") + "' ORDER BY turn_index");
            try {
                while (rows.next()) {
                    if (rows.getBoolean(2)) {
                        continue;
                    }
                    String words = flat(rows.getString(3), rows.getString(4));
                    if (words.length() == 0) {
                        continue;
                    }
                    String card = rows.getString(1);
                    turns.add(new GraphTurn(card == null ? "" : card, "turn-" + (turns.size() + 1), words));
                }
            } finally {
                rows.close();
            }
        } finally {
            statement.close();
        }
        return turns;
    }

    /**
     * The method appends the user text and then the assistant text.
     * The method trims the result.
     * The method does not change the source strings.
     *
     * @param user The user text is the cell prompt.
     * @param assistant The assistant text is the cell reply.
     * @return The method returns the flattened text.
     */
    private static String flat(String user, String assistant) {
        StringBuilder sb = new StringBuilder();
        append(sb, user);
        append(sb, assistant);
        return sb.toString().trim();
    }

    /**
     * The method returns at once when {@code text} is null.
     * Otherwise the method appends each character, turning a newline, a carriage return, or a tab into a space.
     * A space that would follow a space, or a space at the start, is skipped.
     * The method does not change {@code text}.
     *
     * @param sb The builder receives the flattened characters.
     * @param text The text is one cell half.
     * @return The method returns nothing.
     */
    private static void append(StringBuilder sb, String text) {
        if (text == null) {
            return;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t') {
                c = ' ';
            }
            if (c == ' ' && (sb.length() == 0 || sb.charAt(sb.length() - 1) == ' ')) {
                continue;
            }
            sb.append(c);
        }
    }

    /**
     * The class counts asks and repair faults in front of one door.
     * The class does not print the brief.
     */
    private static final class Count implements GraphDoor {
        private final GraphDoor door;
        private int asks;
        private int repairs;
        private final List<String> faults = new ArrayList<String>();

        /**
         * The constructor stores the door that will be asked.
         * The constructor leaves the ask count, the repair count, and the fault list at zero.
         *
         * @param door The door is the Grok door under the count.
         */
        private Count(GraphDoor door) {
            this.door = door;
        }

        /**
         * The method adds one to the ask count.
         * A brief that starts with {@code intent-repair:} adds one to the repair count.
         * When that brief contains {@code fault: }, the method stores the fault text through the next newline, or through the end when there is no newline.
         * A repair brief with no fault line stores the word {@code repair}.
         * The method then calls {@link GraphDoor#ask} on the stored door.
         * The method does not print the brief.
         *
         * @param brief The brief is the text the driver is sending.
         * @return The method returns the door's reply.
         * @throws Exception The method declares {@link Exception} because {@link GraphDoor#ask} declares that failure.
         */
        @Override
        public String ask(String brief) throws Exception {
            asks++;
            if (brief != null && brief.startsWith("intent-repair:")) {
                repairs++;
                String fault = "repair";
                int at = brief.indexOf("fault: ");
                if (at >= 0) {
                    int end = brief.indexOf('\n', at);
                    fault = end < 0 ? brief.substring(at + 7) : brief.substring(at + 7, end);
                }
                faults.add(fault.trim());
            }
            return door.ask(brief);
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphDslProbe.java 122026
 ****************************************************************************************/

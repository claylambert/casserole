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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import javax.swing.SwingUtilities;

import org.aetheris.vault.VaultStore;
import org.junit.jupiter.api.Test;

/**
 * The event thread paints the posted generation.
 * It does not gather the graph and it does not read the seats.
 * The window stayed closed.
 *
 * @author clayl (2026-12-08)
 */
class GraphPostedPaintTest {

    /**
     * A posted picture is painted on the event thread without a gather walk.
     * The model holds house and bird with supports.
     * The picture is 800 by 500.
     * Preferred size and paint on the event thread leave the event-thread gather count where it was.
     * A picture lane may finish its own walk during that call. That walk is not an event-thread gather.
     * The test waits up to four seconds until the reach is posted.
     * House then has a posted count, and the gather count has moved.
     * Preferred size and paint on the event thread leave the event-thread gather count.
     * A short wait after that paint leaves the lane count as well.
     * The test does not read seats and does not open a window.
     */
    @Test
    void theEventThreadDoesNotGather() throws Exception {
        int before = GraphPicture.gatherWalks();
        GraphModel model = new GraphModel("posted");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        final GraphPane pane = new GraphPane(model);
        final GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                int seen = GraphPicture.eventGathers();
                picture.getPreferredSize();
                paint(picture);
                assertEquals(seen, GraphPicture.eventGathers());
            }
        });
        long end = System.currentTimeMillis() + 4000L;
        while (System.currentTimeMillis() < end && !picture.reachPosted()) {
            Thread.sleep(10L);
        }
        assertTrue(picture.reachPosted());
        assertTrue(picture.postedCount("house") > 0);
        assertTrue(GraphPicture.gatherWalks() > before);
        final int after = GraphPicture.gatherWalks();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                int seen = GraphPicture.eventGathers();
                picture.getPreferredSize();
                paint(picture);
                assertEquals(seen, GraphPicture.eventGathers());
                assertEquals(after, GraphPicture.gatherWalks());
            }
        });
        Thread.sleep(40L);
        assertEquals(after, GraphPicture.gatherWalks());
    }

    /**
     * The event thread reads the seats already held and does not query them again.
     * The memory database is named posted-seats.
     * Seating the user moves the seat-read count.
     * On the event thread, asking the pane for seats leaves that count.
     * A short wait after the call leaves the count as well.
     * The connection is closed. The test does not paint and does not open a window.
     */
    @Test
    void theEventThreadDoesNotReadSeats() throws Exception {
        Connection connection = open("posted-seats");
        try {
            final String user = "posted-seats";
            final GraphPane pane = GraphDesk.pane(user, "talk");
            int before = GraphDesk.seatReads();
            GraphDesk.seat(user, connection, "canvas-posted");
            assertTrue(GraphDesk.seatReads() > before);
            final int mid = GraphDesk.seatReads();
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    GraphDesk.seats(pane);
                    assertEquals(mid, GraphDesk.seatReads());
                }
            });
            Thread.sleep(40L);
            assertEquals(mid, GraphDesk.seatReads());
        } finally {
            connection.close();
        }
    }

    /**
     * The method paints the picture into a new image of the picture's size.
     * The graphics are disposed. The image is not returned.
     * The picture size is left as it was.
     *
     * @param picture The picture to paint.
     */
    private static void paint(GraphPicture picture) {
        BufferedImage image = new BufferedImage(
                picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.createGraphics();
        try {
            picture.paint(graphics);
        } finally {
            graphics.dispose();
        }
    }

    /**
     * The method opens a memory database and applies the vault schema.
     * The cell table and schema_version are created, and version 2 is inserted.
     * The connection stays open.
     *
     * @param name The name is the memory database.
     * @return The open connection.
     * @throws Exception The driver or a statement failed.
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
 * End of Class: GraphPostedPaintTest.java 122026
 ****************************************************************************************/

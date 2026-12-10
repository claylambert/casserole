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
                int seen = GraphPicture.gatherWalks();
                picture.getPreferredSize();
                paint(picture);
                assertEquals(seen, GraphPicture.gatherWalks());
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
                picture.getPreferredSize();
                paint(picture);
                assertEquals(after, GraphPicture.gatherWalks());
            }
        });
        Thread.sleep(40L);
        assertEquals(after, GraphPicture.gatherWalks());
    }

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

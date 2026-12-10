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

package org.aetheris.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BorderLayout;
import java.awt.Font;
import java.io.File;
import java.nio.file.Files;
import java.util.function.Supplier;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.aetheris.lcarsgraph.GraphModel;
import org.aetheris.lcarsgraph.GraphPane;
import org.casserole.app.ui.ssh.SshClientProperties;
import org.casserole.app.ui.ssh.SshClientTheme;
import org.junit.jupiter.api.Test;

/**
 * The graph thinking pane keeps a shut mark for one user.
 * Another user keeps a different mark.
 * A closed strip stays hidden until a chunk arrives.
 * Show Thinking opens the strip and leaves the stored mark shut.
 * The test does not open a window.
 *
 * @author clayl (2026-12-07)
 */
class GraphThinkSeatTest {

    /**
     * Ada's closed graph log comes back shut.
     * Grace's open log comes back open.
     * A later thought clears Ada's mark and leaves Grace shut as she was.
     * The canvas row already in Ada's file stays.
     */
    @Test
    void aClosedGraphPaneStaysClosedForThatUser() throws Exception {
        File dir = Files.createTempDirectory("graph-think-seat").toFile();
        try {
            ThinkSeats seats = new ThinkSeats(dir);
            ThinkSeats.ThinkPane canvas = seats.canvasLog("ada", "c1");
            canvas.text = "canvas-log";
            ThinkSeats.ThinkPane ada = seats.graphLog("ada", "grok/grok-4.7");
            ada.text = "\u2500\u2500 grok \u2500\u2500\nalpha\n";
            ada.shut = true;
            seats.saveUser("ada");
            ThinkSeats.ThinkPane grace = seats.graphLog("grace", "grok/grok-4.7");
            grace.text = "\u2500\u2500 grok \u2500\u2500\nbeta\n";
            grace.shut = false;
            seats.saveUser("grace");
            ThinkSeats.ThinkPane adaPool = seats.graphLog("ada", "pool");
            adaPool.text = "\u2500\u2500 pool \u2500\u2500\nside\n";
            adaPool.shut = false;
            seats.saveUser("ada");

            ThinkSeats again = new ThinkSeats(dir);
            ThinkSeats.ThinkPane adaAgain = again.graphLog("ada", "grok/grok-4.7");
            assertTrue(adaAgain.shut);
            assertTrue(adaAgain.text.contains("alpha"));
            ThinkSeats.ThinkPane graceAgain = again.graphLog("grace", "grok/grok-4.7");
            assertFalse(graceAgain.shut);
            assertTrue(graceAgain.text.contains("beta"));
            ThinkSeats.ThinkPane poolAgain = again.graphLog("ada", "pool");
            assertFalse(poolAgain.shut);
            assertTrue(poolAgain.text.contains("side"));
            assertTrue(again.canvasLog("ada", "c1").text.contains("canvas-log"));

            adaAgain.shut = false;
            again.saveUser("ada");
            ThinkSeats third = new ThinkSeats(dir);
            assertFalse(third.graphLog("ada", "grok/grok-4.7").shut);
            assertFalse(third.graphLog("grace", "grok/grok-4.7").shut);
        } finally {
            deleteTree(dir);
        }
    }

    /**
     * A strip born shut keeps its log hidden.
     * Show Thinking shows the strip and does not clear the mark.
     * A later chunk clears the mark and shows the strip.
     */
    @Test
    void aClosedStripStaysHiddenUntilAThought() {
        final boolean[] shut = new boolean[] { true };
        final int[] writes = new int[1];
        ThinkStrip.Host host = new ThinkStrip.Host() {
            @Override
            public int maxHeight() {
                return 480;
            }

            @Override
            public void relayout() {
            }

            @Override
            public void saveLog(String text) {
            }

            @Override
            public String loadLog() {
                return "\u2500\u2500 grok \u2500\u2500\nalpha\n";
            }

            @Override
            public void noteChrome(boolean closed, int height) {
                shut[0] = closed;
            }

            @Override
            public void saveChrome() {
                writes[0] = writes[0] + 1;
            }

            @Override
            public void cleared() {
            }

            @Override
            public void noteSeat(boolean closed, boolean folded) {
            }
        };
        SshClientTheme theme = new SshClientTheme(new SshClientProperties());
        ThinkStrip strip = new ThinkStrip(theme, new Font(Font.MONOSPACED, Font.PLAIN, 12), 12, true, 0,
                true, false, host);
        strip.loadStoredLog();
        assertTrue(strip.shut());
        assertFalse(strip.isVisible());
        assertTrue(strip.text().contains("alpha"));
        strip.revealFromMenu();
        assertTrue(strip.isVisible());
        assertTrue(strip.shut());
        assertTrue(shut[0]);
        assertEquals(0, writes[0]);
        new ThinkStream().offerLive(strip, "cell", "grok", "more");
        assertFalse(strip.shut());
        assertFalse(shut[0]);
        assertTrue(writes[0] > 0);
        assertTrue(strip.isVisible());
        assertTrue(strip.text().contains("more"));
    }

    /**
     * A closed thinking pane stays hidden until the load renders a chunk.
     * That chunk opens the pane.
     * The south of the graph takes the pane's height.
     */
    @Test
    void aClosedThinkingPaneOpensWhileTheLoadRenders() throws Exception {
        final GraphPane[] held = new GraphPane[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                held[0] = new GraphPane(new GraphModel("f403-open"));
            }
        });
        final GraphPane pane = held[0];
        final ThinkStrip[] strip = new ThinkStrip[1];
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                pane.seatFoot(new Supplier<JComponent>() {
                    @Override
                    public JComponent get() {
                        strip[0] = closedStrip();
                        return strip[0];
                    }
                });
            }
        }, "graph-load");
        worker.start();
        worker.join();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.setSize(800, 600);
                pane.doLayout();
            }
        });
        assertFalse(strip[0].isVisible());
        assertTrue(strip[0].shut());
        assertSame(pane, strip[0].getParent());
        assertTrue(strip[0].getHeight() == 0);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.validate();
                new ThinkStream().offerLive(strip[0], "graph", "grok", "alpha");
            }
        });
        assertTrue(strip[0].isVisible());
        assertFalse(strip[0].shut());
        assertFalse(pane.isValid());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.setSize(800, 600);
                pane.doLayout();
            }
        });
        assertTrue(strip[0].getHeight() > 0);
        assertSame(pane, strip[0].getParent());
        assertTrue(strip[0].text().contains("alpha"));
    }

    /**
     * A graph pane is born off the event thread.
     * The load seats a closed thinking pane, then lays the graph out while that pane is hidden.
     * A render chunk is the same band again.
     * One validate after that chunk gives the south a height.
     * The chunk text is in the pane.
     */
    @Test
    void aRenderChunkLiftsTheSouthAfterTheGraphIsLaidOut() throws Exception {
        final GraphPane[] held = new GraphPane[1];
        Thread born = new Thread(new Runnable() {
            @Override
            public void run() {
                held[0] = new GraphPane(new GraphModel("f406-render"));
            }
        }, "graph-load");
        born.start();
        born.join();
        final GraphPane pane = held[0];
        final ThinkStrip[] strip = new ThinkStrip[1];
        Thread seat = new Thread(new Runnable() {
            @Override
            public void run() {
                pane.seatFoot(new Supplier<JComponent>() {
                    @Override
                    public JComponent get() {
                        strip[0] = closedStrip();
                        return strip[0];
                    }
                });
            }
        }, "graph-load");
        seat.start();
        seat.join();
        final JPanel host = new JPanel(new BorderLayout());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                host.add(pane, BorderLayout.CENTER);
                host.setSize(800, 600);
                pane.setSize(800, 600);
                host.validate();
            }
        });
        assertFalse(strip[0].isVisible());
        assertEquals(0, strip[0].getHeight());
        final int[] pref = new int[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.foot(strip[0]);
                new ThinkStream().offerLive(strip[0], "graph", "grok", "alpha");
                pref[0] = strip[0].getPreferredSize().height;
                host.validate();
            }
        });
        assertTrue(strip[0].isVisible());
        assertFalse(strip[0].shut());
        assertTrue(strip[0].getHeight() > 0,
                "height " + strip[0].getHeight()
                        + " pref " + pref[0]
                        + " pane " + pane.getWidth() + "x" + pane.getHeight()
                        + " host " + host.getWidth() + "x" + host.getHeight()
                        + " paneValid " + pane.isValid()
                        + " hostValid " + host.isValid()
                        + " showing " + strip[0].isShowing());
        assertSame(pane, strip[0].getParent());
        assertTrue(strip[0].text().contains("alpha"));
        final int open = strip[0].getHeight();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                new ThinkStream().offerLive(strip[0], "graph", "grok", "beta");
            }
        });
        assertEquals(open, strip[0].getHeight());
        assertTrue(strip[0].text().contains("beta"));
    }

    /**
     * A render chunk arrives before the thinking pane has a parent.
     * The load then seats that same pane and lays the graph out once.
     * The south takes a height.
     * The chunk text is in the pane.
     */
    @Test
    void aChunkBeforeTheSouthIsSeatedStillOpens() throws Exception {
        final GraphPane[] held = new GraphPane[1];
        Thread born = new Thread(new Runnable() {
            @Override
            public void run() {
                held[0] = new GraphPane(new GraphModel("f406-early"));
            }
        }, "graph-load");
        born.start();
        born.join();
        final GraphPane pane = held[0];
        final ThinkStrip[] strip = new ThinkStrip[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                strip[0] = closedStrip();
                new ThinkStream().offerLive(strip[0], "graph", "grok", "early");
            }
        });
        assertTrue(strip[0].isVisible());
        assertTrue(strip[0].getParent() == null);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.setSize(800, 600);
                pane.foot(strip[0]);
            }
        });
        assertTrue(strip[0].getHeight() > 0,
                "height " + strip[0].getHeight()
                        + " pref " + strip[0].getPreferredSize().height
                        + " pane " + pane.getWidth() + "x" + pane.getHeight());
        assertSame(pane, strip[0].getParent());
        assertTrue(strip[0].text().contains("early"));
    }

    /**
     * A closed pane that has started its rise is still flat.
     * A render chunk clears that rise and opens the pane.
     * The south takes a height.
     */
    @Test
    void aFlatRiseOpensWhenTheRenderChunkArrives() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f406-flat"));
        final ThinkStrip[] strip = new ThinkStrip[1];
        final JPanel host = new JPanel(new BorderLayout());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                strip[0] = closedStrip();
                pane.foot(strip[0]);
                host.add(pane, BorderLayout.CENTER);
                host.setSize(800, 600);
                pane.setSize(800, 600);
                host.validate();
                strip[0].revealFromMenu();
                new ThinkStream().offerLive(strip[0], "graph", "grok", "rise");
                host.validate();
            }
        });
        assertTrue(strip[0].isVisible());
        assertFalse(strip[0].shut());
        assertTrue(strip[0].getHeight() > 0,
                "height " + strip[0].getHeight() + " pref " + strip[0].getPreferredSize().height);
        assertTrue(strip[0].text().contains("rise"));
    }

    /**
     * The method builds a closed thinking pane.
     * A stored log stays hidden.
     *
     * @return the pane
     */
    private static ThinkStrip closedStrip() {
        ThinkStrip.Host host = new ThinkStrip.Host() {
            @Override
            public int maxHeight() {
                return 480;
            }

            @Override
            public void relayout() {
            }

            @Override
            public void saveLog(String text) {
            }

            @Override
            public String loadLog() {
                return "\u2500\u2500 grok \u2500\u2500\nkept\n";
            }

            @Override
            public void noteChrome(boolean closed, int height) {
            }

            @Override
            public void saveChrome() {
            }

            @Override
            public void cleared() {
            }

            @Override
            public void noteSeat(boolean closed, boolean folded) {
            }
        };
        SshClientTheme theme = new SshClientTheme(new SshClientProperties());
        ThinkStrip strip = new ThinkStrip(theme, new Font(Font.MONOSPACED, Font.PLAIN, 12), 12, true, 0,
                true, false, host);
        strip.loadStoredLog();
        return strip;
    }

    /**
     * The method deletes a temporary directory.
     * A missing file is skipped.
     *
     * @param dir the directory
     */
    private static void deleteTree(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        File[] kids = dir.listFiles();
        if (kids != null) {
            for (int i = 0; i < kids.length; i++) {
                deleteTree(kids[i]);
            }
        }
        dir.delete();
    }
}

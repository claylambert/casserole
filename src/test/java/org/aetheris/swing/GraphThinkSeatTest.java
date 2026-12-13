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
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.io.File;
import java.nio.file.Files;
import java.util.function.Supplier;

import javax.swing.JButton;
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
        ThinkStrip later = new ThinkStrip(theme, new Font(Font.MONOSPACED, Font.PLAIN, 12), 12, true, 0,
                true, false, host);
        later.loadStoredLog();
        new ThinkStream().offer(later, "cell", "grok", "more");
        assertFalse(later.shut());
        assertFalse(shut[0]);
        assertTrue(writes[0] > 0);
        assertTrue(later.isVisible());
        assertTrue(later.text().contains("more"));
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
                new ThinkStream().offer(strip[0], "graph", "grok", "alpha");
            }
        });
        assertTrue(strip[0].isVisible());
        assertFalse(strip[0].shut());
        awaitOpen(strip[0], pane);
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
                new ThinkStream().offer(strip[0], "graph", "grok", "alpha");
                pref[0] = strip[0].getPreferredSize().height;
            }
        });
        awaitOpen(strip[0], host);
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
                new ThinkStream().offer(strip[0], "graph", "grok", "beta");
                host.validate();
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
                new ThinkStream().offer(strip[0], "graph", "grok", "early");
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
        awaitOpen(strip[0], pane);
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
                new ThinkStream().offer(strip[0], "graph", "grok", "rise");
            }
        });
        awaitShown(strip[0], host);
        assertTrue(strip[0].isVisible());
        assertTrue(strip[0].shut());
        assertTrue(strip[0].getHeight() > 0,
                "height " + strip[0].getHeight() + " pref " + strip[0].getPreferredSize().height);
        assertTrue(strip[0].text().contains("rise"));
    }

    /**
     * A thinking pane that already rose is closed by the user.
     * The next turn's reasoning chunk opens that same pane.
     * The south takes a height again.
     * The new chunk is in the pane.
     */
    @Test
    void aClosedPaneRisesWhenTheNextTurnThinks() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f409-rise"));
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
                new ThinkStream().offer(strip[0], "graph", "grok", "alpha");
            }
        });
        awaitOpen(strip[0], host);
        assertTrue(strip[0].isVisible());
        assertTrue(strip[0].getHeight() > 0);
        final JButton[] close = new JButton[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                close[0] = findClose(strip[0]);
                close[0].doClick();
            }
        });
        long deadline = System.currentTimeMillis() + 2000;
        while (System.currentTimeMillis() < deadline && (strip[0].isVisible() || strip[0].getHeight() > 0)) {
            Thread.sleep(20);
        }
        assertFalse(strip[0].isVisible(), "visible " + strip[0].isVisible()
                + " height " + strip[0].getHeight()
                + " shut " + strip[0].shut());
        final int[] seen = new int[3];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                ThinkStream stream = new ThinkStream();
                stream.finish(strip[0]);
                stream.offer(strip[0], "graph", "grok", "beta");
                seen[0] = strip[0].isVisible() ? 1 : 0;
                seen[1] = strip[0].getHeight();
                seen[2] = strip[0].getPreferredSize().height;
            }
        });
        awaitOpen(strip[0], host);
        assertTrue(strip[0].isVisible(), "visible after chunk height " + seen[1] + " pref " + seen[2]);
        assertFalse(strip[0].shut());
        assertTrue(strip[0].getHeight() > 0,
                "height " + strip[0].getHeight() + " pref " + strip[0].getPreferredSize().height
                        + " atChunk " + seen[1] + " prefAtChunk " + seen[2]);
        assertTrue(strip[0].text().contains("beta"));
    }

    /**
     * A thinking pane is open while a chunk is showing.
     * Close starts the slide shut.
     * The next chunk arrives before that slide finishes.
     * The pane rises to the height it had.
     * The new chunk is in the pane.
     */
    @Test
    void aClosingPaneRisesWhenTheNextChunkArrives() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f409-slide"));
        final ThinkStrip[] strip = new ThinkStrip[1];
        final JPanel host = new JPanel(new BorderLayout());
        final int[] open = new int[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                strip[0] = closedStrip();
                pane.foot(strip[0]);
                host.add(pane, BorderLayout.CENTER);
                host.setSize(800, 600);
                pane.setSize(800, 600);
                host.validate();
                new ThinkStream().offer(strip[0], "graph", "grok", "alpha");
            }
        });
        open[0] = awaitOpen(strip[0], host);
        assertTrue(open[0] > 1);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                findClose(strip[0]).doClick();
            }
        });
        long deadline = System.currentTimeMillis() + 2000;
        final int[] mid = new int[1];
        while (System.currentTimeMillis() < deadline) {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    if (!strip[0].isVisible()) {
                        mid[0] = -1;
                    } else {
                        mid[0] = strip[0].getPreferredSize().height;
                    }
                }
            });
            if (mid[0] > 0 && mid[0] < open[0]) {
                break;
            }
            Thread.sleep(16);
        }
        assertTrue(mid[0] > 0 && mid[0] < open[0],
                "slide " + mid[0] + " open " + open[0]);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                new ThinkStream().offer(strip[0], "graph", "grok", "beta");
            }
        });
        awaitOpen(strip[0], host);
        assertTrue(strip[0].isVisible());
        assertFalse(strip[0].shut());
        assertEquals(open[0], strip[0].getHeight(),
                "height " + strip[0].getHeight() + " open " + open[0]);
        assertTrue(strip[0].text().contains("beta"));
    }

    /**
     * A folded pane stays folded when the next chunk arrives.
     * The chunk is in the pane.
     * The fold mark stays the fold mark.
     */
    @Test
    void aFoldedStripStaysFoldedWhenTheNextChunkArrives() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f410-fold"));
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
                new ThinkStream().offer(strip[0], "graph", "grok", "alpha");
            }
        });
        awaitOpen(strip[0], host);
        final int[] open = new int[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                open[0] = strip[0].getHeight();
                JButton fold = findMark(strip[0], "v");
                fold.doClick();
                host.validate();
            }
        });
        assertTrue(findMark(strip[0], "^") != null);
        assertTrue(strip[0].getHeight() < open[0]);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                new ThinkStream().offer(strip[0], "graph", "grok", "beta");
                host.validate();
            }
        });
        assertTrue(findMark(strip[0], "^") != null);
        assertTrue(strip[0].getHeight() < open[0]);
        assertTrue(strip[0].text().contains("beta"));
    }

    /**
     * The graph host lays the parent out.
     * The waiter does not lay the pane out.
     * A chunk gives the south a height.
     * The chunk text is in the pane.
     */
    // @aa-sdd L40 aetheris-plan-f-415.001.md FINESSE:f-415
    @Test
    void aGraphHostLiftsTheSouthWhenTheChunkArrives() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f415-revalidate"));
        final ThinkStrip[] strip = new ThinkStrip[1];
        final JPanel host = new JPanel(new BorderLayout());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                strip[0] = graphHostStrip();
                pane.foot(strip[0]);
                host.add(pane, BorderLayout.CENTER);
                host.setSize(800, 600);
                pane.setSize(800, 600);
                host.validate();
            }
        });
        assertFalse(strip[0].isVisible());
        assertEquals(0, strip[0].getHeight());
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                new ThinkStream().offer(strip[0], "graph", "grok", "alpha");
            }
        });
        long deadline = System.currentTimeMillis() + 1500;
        int height = 0;
        while (System.currentTimeMillis() < deadline) {
            final int[] seen = new int[1];
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    seen[0] = strip[0].getHeight();
                }
            });
            height = seen[0];
            if (strip[0].isVisible() && height > 1) {
                break;
            }
            Thread.sleep(20);
        }
        assertTrue(height > 1, "height " + height
                + " visible " + strip[0].isVisible()
                + " pref " + strip[0].getPreferredSize().height
                + " shut " + strip[0].shut());
        assertTrue(strip[0].text().contains("alpha"));
    }

    /**
     * The method waits until a rising pane has settled.
     * The parent is validated on each look.
     * A height that stays above 1 for three looks is the open height.
     *
     * @param strip the pane
     * @param lay the parent to validate
     * @return the settled height
     * @throws Exception The method throws this exception when the wait is interrupted.
     */
    private static int awaitOpen(final ThinkStrip strip, final Container lay) throws Exception {
        long deadline = System.currentTimeMillis() + 3000;
        int last = -1;
        int steady = 0;
        while (System.currentTimeMillis() < deadline) {
            final int[] height = new int[1];
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    Container parent = strip.getParent();
                    if (parent != null) {
                        parent.doLayout();
                    }
                    height[0] = strip.getHeight();
                }
            });
            if (strip.isVisible() && !strip.shut() && height[0] > 1 && height[0] == last) {
                steady = steady + 1;
                if (steady >= 3) {
                    return height[0];
                }
            } else {
                steady = 0;
                last = height[0];
            }
            Thread.sleep(20);
        }
        throw new AssertionError("open height " + last + " visible " + strip.isVisible()
                + " shut " + strip.shut()
                + " pref " + strip.getPreferredSize().height
                + " natural " + strip.naturalHeight());
    }

    /**
     * The method waits until a pane that is already rising has a height.
     * The stored shut mark is left as it stands.
     *
     * @param strip the pane
     * @param lay the parent to validate
     * @return the settled height
     * @throws Exception The method throws this exception when the wait is interrupted.
     */
    private static int awaitShown(final ThinkStrip strip, final Container lay) throws Exception {
        long deadline = System.currentTimeMillis() + 3000;
        int last = -1;
        int steady = 0;
        while (System.currentTimeMillis() < deadline) {
            final int[] height = new int[1];
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    Container parent = strip.getParent();
                    if (parent != null) {
                        parent.doLayout();
                    }
                    height[0] = strip.getHeight();
                }
            });
            if (strip.isVisible() && height[0] > 1 && height[0] == last) {
                steady = steady + 1;
                if (steady >= 3) {
                    return height[0];
                }
            } else {
                steady = 0;
                last = height[0];
            }
            Thread.sleep(20);
        }
        throw new AssertionError("shown height " + last + " visible " + strip.isVisible());
    }

    /**
     * The method finds Close on a thinking pane.
     *
     * @param node the pane
     * @return the button, or null
     */
    private static JButton findClose(Component node) {
        return findMark(node, "Close");
    }

    /**
     * The method finds a button by its text.
     *
     * @param node the pane
     * @param mark the button text
     * @return the button, or null
     */
    private static JButton findMark(Component node, String mark) {
        if (node instanceof JButton && mark.equals(((JButton) node).getText())) {
            return (JButton) node;
        }
        if (node instanceof Container) {
            Component[] kids = ((Container) node).getComponents();
            for (int i = 0; i < kids.length; i++) {
                JButton found = findMark(kids[i], mark);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The method builds a closed thinking pane.
     * A stored log stays hidden.
     *
     * @return the pane
     */
    private static ThinkStrip closedStrip() {
        final ThinkStrip[] born = new ThinkStrip[1];
        ThinkStrip.Host host = new ThinkStrip.Host() {
            @Override
            public int maxHeight() {
                return 480;
            }

            @Override
            public void relayout() {
                ThinkStrip pane = born[0];
                if (pane != null && pane.getParent() != null) {
                    pane.getParent().doLayout();
                }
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
        born[0] = new ThinkStrip(theme, new Font(Font.MONOSPACED, Font.PLAIN, 12), 12, true, 0,
                true, false, host);
        born[0].loadStoredLog();
        return born[0];
    }

    /**
     * The method builds a closed thinking pane.
     * The host lays the parent out the way the graph host does.
     * The waiter does not lay the pane out.
     *
     * @return the pane
     */
    private static ThinkStrip graphHostStrip() {
        final ThinkStrip[] born = new ThinkStrip[1];
        ThinkStrip.Host host = new ThinkStrip.Host() {
            @Override
            public int maxHeight() {
                return 480;
            }

            @Override
            public void relayout() {
                ThinkStrip.liftParent(born[0]);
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
        born[0] = new ThinkStrip(theme, new Font(Font.MONOSPACED, Font.PLAIN, 12), 12, true, 0,
                true, false, host);
        born[0].loadStoredLog();
        return born[0];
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

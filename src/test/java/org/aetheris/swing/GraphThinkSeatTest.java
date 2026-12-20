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
     * The method checks that a closed graph log stays shut for that user.
     * The method writes a temporary seat directory.
     * Ada's canvas log stores {@code canvas-log}.
     * Ada's graph log for {@code grok/grok-4.7} stores {@code alpha} and is shut.
     * Grace's graph log for the same model stores {@code beta} and is open.
     * Ada's pool log stores {@code side} and is open.
     * A new seat on the same directory reads Ada shut with {@code alpha}, Grace open with {@code beta}, and the pool log open with {@code side}.
     * The canvas row still holds {@code canvas-log}.
     * Clearing Ada's shut mark and saving again leaves Grace open.
     * The method deletes the temporary directory.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link java.nio.file.Files#createTempDirectory} declares a checked failure.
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
     * The method checks that a strip born shut keeps its log hidden until a chunk arrives.
     * The host returns a grok log that contains {@code alpha}. The height cap is {@code 480}.
     * The strip is built shut. {@link ThinkStrip#loadStoredLog} keeps it hidden and shut, and the text still contains {@code alpha}.
     * {@link ThinkStrip#revealFromMenu} shows the strip. The shut mark stays true. The host closed flag stays true. The chrome write count stays {@code 0}.
     * A second strip loads the same log. {@link ThinkStream#offer} of {@code more} clears the shut mark, stores that closed flag as false, writes chrome, shows the strip, and leaves {@code more} in the text.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void aClosedStripStaysHiddenUntilAThought() {
        final boolean[] shut = new boolean[] { true };
        final int[] writes = new int[1];
        ThinkStrip.Host host = new ThinkStrip.Host() {
            /**
             * The method returns the height cap.
             * The method does not read the strip.
             *
             * @return The height is {@code 480}.
             */
            @Override
            public int maxHeight() {
                return 480;
            }

            /**
             * The method ignores the layout request.
             * The method does not move a component.
             *
             * @return The method returns nothing.
             */
            @Override
            public void relayout() {
            }

            /**
             * The method ignores the log text.
             * The method does not write a file.
             *
             * @param text The text is the log the strip offered.
             * @return The method returns nothing.
             */
            @Override
            public void saveLog(String text) {
            }

            /**
             * The method returns the stored grok log.
             * The method does not read a file.
             *
             * @return The text is the grok rule line and {@code alpha}.
             */
            @Override
            public String loadLog() {
                return "\u2500\u2500 grok \u2500\u2500\nalpha\n";
            }

            /**
             * The method stores the closed flag.
             * The method does not write a file.
             *
             * @param closed The flag is the shut mark.
             * @param height The height is the chrome height. The method does not store it.
             * @return The method returns nothing.
             */
            @Override
            public void noteChrome(boolean closed, int height) {
                shut[0] = closed;
            }

            /**
             * The method counts one chrome write.
             * The method does not write a file.
             *
             * @return The method returns nothing.
             */
            @Override
            public void saveChrome() {
                writes[0] = writes[0] + 1;
            }

            /**
             * The method ignores the clear.
             * The method does not change the shut mark.
             *
             * @return The method returns nothing.
             */
            @Override
            public void cleared() {
            }

            /**
             * The method ignores the seat note.
             * The method does not change the shut mark.
             *
             * @param closed The flag is the shut mark.
             * @param folded The flag is the fold mark.
             * @return The method returns nothing.
             */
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
     * The method checks that a closed thinking pane stays hidden until the load renders a chunk.
     * On the event thread the method builds a graph pane named {@code f403-open}.
     * A worker thread named {@code graph-load} seats a closed strip as the foot.
     * On the event thread the pane is sized to {@code 800} by {@code 600} and laid out.
     * The strip is hidden, shut, parented on the pane, and its height is {@code 0}.
     * A later event-thread pass validates the pane and offers {@code alpha}.
     * The strip is visible and not shut. {@link #awaitOpen} returns a height above {@code 0}. The parent is still the pane. The text contains {@code alpha}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aClosedThinkingPaneOpensWhileTheLoadRenders() throws Exception {
        final GraphPane[] held = new GraphPane[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method builds the graph pane on the event thread.
             * The method does not show a window.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                held[0] = new GraphPane(new GraphModel("f403-open"));
            }
        });
        final GraphPane pane = held[0];
        final ThinkStrip[] strip = new ThinkStrip[1];
        Thread worker = new Thread(new Runnable() {
            /**
             * The method seats a closed strip as the graph foot.
             * The method does not lay the pane out.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                pane.seatFoot(new Supplier<JComponent>() {
                    /**
                     * The method builds the closed strip and returns it.
                     * The method does not show a window.
                     *
                     * @return The component is the closed strip.
                     */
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
            /**
             * The method sizes the pane and lays it out.
             * The method does not offer a chunk.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method validates the pane and offers {@code alpha}.
             * The method does not click Close.
             *
             * @return The method returns nothing.
             */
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
     * The method checks that a render chunk lifts the south after the graph is laid out.
     * A thread named {@code graph-load} builds a pane named {@code f406-render}.
     * A second thread of that name seats a closed strip as the foot.
     * On the event thread the pane sits in the center of a host sized {@code 800} by {@code 600}, and the host is validated.
     * The strip is hidden and its height is {@code 0}.
     * A later event-thread pass calls {@link GraphPane#foot} with that strip, offers {@code alpha}, and records the preferred height.
     * {@link #awaitOpen} returns. The strip is visible, not shut, taller than {@code 0}, parented on the pane, and the text contains {@code alpha}.
     * A second offer of {@code beta} plus {@link JPanel#validate} leaves the height equal to the open height. The text contains {@code beta}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aRenderChunkLiftsTheSouthAfterTheGraphIsLaidOut() throws Exception {
        final GraphPane[] held = new GraphPane[1];
        Thread born = new Thread(new Runnable() {
            /**
             * The method builds the graph pane off the event thread.
             * The method does not show a window.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method seats a closed strip as the graph foot.
             * The method does not lay the pane out.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                pane.seatFoot(new Supplier<JComponent>() {
                    /**
                     * The method builds the closed strip and returns it.
                     * The method does not show a window.
                     *
                     * @return The component is the closed strip.
                     */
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
            /**
             * The method seats the pane in the host and validates the host.
             * The method does not offer a chunk.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method seats the strip, offers {@code alpha}, and records the preferred height.
             * The method does not click Close.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method offers {@code beta} and validates the host.
             * The method does not click Close.
             *
             * @return The method returns nothing.
             */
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
     * The method checks that a chunk offered before the strip has a parent still opens the south.
     * A thread named {@code graph-load} builds a pane named {@code f406-early}.
     * On the event thread the method builds a closed strip and offers {@code early}.
     * The strip is visible and its parent is null.
     * A later event-thread pass sizes the pane to {@code 800} by {@code 600} and calls {@link GraphPane#foot}.
     * {@link #awaitOpen} returns a height above {@code 0}. The parent is the pane. The text contains {@code early}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aChunkBeforeTheSouthIsSeatedStillOpens() throws Exception {
        final GraphPane[] held = new GraphPane[1];
        Thread born = new Thread(new Runnable() {
            /**
             * The method builds the graph pane off the event thread.
             * The method does not show a window.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method builds a closed strip and offers {@code early}.
             * The method does not seat the strip.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                strip[0] = closedStrip();
                new ThinkStream().offer(strip[0], "graph", "grok", "early");
            }
        });
        assertTrue(strip[0].isVisible());
        assertTrue(strip[0].getParent() == null);
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method sizes the pane and seats the strip.
             * The method does not offer another chunk.
             *
             * @return The method returns nothing.
             */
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
     * The method checks that a closed pane that has started its rise still opens when a chunk arrives.
     * On the event thread the method builds a pane named {@code f406-flat}, seats a closed strip, and validates a host sized {@code 800} by {@code 600}.
     * {@link ThinkStrip#revealFromMenu} starts the rise. The offer is {@code rise}.
     * {@link #awaitShown} returns. The strip is visible, still shut, taller than {@code 0}, and the text contains {@code rise}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aFlatRiseOpensWhenTheRenderChunkArrives() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f406-flat"));
        final ThinkStrip[] strip = new ThinkStrip[1];
        final JPanel host = new JPanel(new BorderLayout());
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method seats the closed strip, starts the rise, and offers {@code rise}.
             * The method does not click Close.
             *
             * @return The method returns nothing.
             */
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
     * The method checks that a pane the user closed rises again when the next turn thinks.
     * On the event thread the method builds a pane named {@code f409-rise}, seats a closed strip in a host sized {@code 800} by {@code 600}, and offers {@code alpha}.
     * {@link #awaitOpen} returns. The strip is visible and taller than {@code 0}.
     * The method clicks Close and waits up to {@code 2} seconds, sleeping {@code 20} milliseconds, until the strip is hidden and its height is {@code 0}.
     * A later event-thread pass finishes the stream and offers {@code beta}, recording visibility, height, and preferred height.
     * {@link #awaitOpen} returns. The strip is visible, not shut, taller than {@code 0}, and the text contains {@code beta}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aClosedPaneRisesWhenTheNextTurnThinks() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f409-rise"));
        final ThinkStrip[] strip = new ThinkStrip[1];
        final JPanel host = new JPanel(new BorderLayout());
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method seats the closed strip and offers {@code alpha}.
             * The method does not click Close.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method clicks Close.
             * The method does not offer a chunk.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method finishes the stream, offers {@code beta}, and records the strip size.
             * The method does not click Close.
             *
             * @return The method returns nothing.
             */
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
     * The method checks that a pane sliding shut rises when the next chunk arrives.
     * On the event thread the method builds a pane named {@code f409-slide}, seats a closed strip in a host sized {@code 800} by {@code 600}, and offers {@code alpha}.
     * {@link #awaitOpen} returns a height above {@code 1}.
     * The method clicks Close and polls the preferred height on the event thread, sleeping {@code 16} milliseconds, until that height is above {@code 0} and below the open height, or {@code 2} seconds pass.
     * The mid height is in that range. The method then offers {@code beta}.
     * {@link #awaitOpen} returns. The strip is visible, not shut, the height equals the open height, and the text contains {@code beta}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aClosingPaneRisesWhenTheNextChunkArrives() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f409-slide"));
        final ThinkStrip[] strip = new ThinkStrip[1];
        final JPanel host = new JPanel(new BorderLayout());
        final int[] open = new int[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method seats the closed strip and offers {@code alpha}.
             * The method does not click Close.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method clicks Close.
             * The method does not offer a chunk.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                findClose(strip[0]).doClick();
            }
        });
        long deadline = System.currentTimeMillis() + 2000;
        final int[] mid = new int[1];
        while (System.currentTimeMillis() < deadline) {
            SwingUtilities.invokeAndWait(new Runnable() {
                /**
                 * The method records the preferred height while the strip is visible.
                 * A hidden strip records {@code -1}.
                 * The method does not click a button.
                 *
                 * @return The method returns nothing.
                 */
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
            /**
             * The method offers {@code beta}.
             * The method does not click Close.
             *
             * @return The method returns nothing.
             */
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
     * The method checks that a folded pane stays folded when the next chunk arrives.
     * On the event thread the method builds a pane named {@code f410-fold}, seats a closed strip in a host sized {@code 800} by {@code 600}, and offers {@code alpha}.
     * {@link #awaitOpen} returns. The method records the height, clicks the button whose text is {@code v}, and validates the host.
     * A button whose text is {@code ^} is present. The height is below the open height.
     * A later offer of {@code beta} plus a host validate leaves the {@code ^} button in place and the height below the open height. The text contains {@code beta}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aFoldedStripStaysFoldedWhenTheNextChunkArrives() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f410-fold"));
        final ThinkStrip[] strip = new ThinkStrip[1];
        final JPanel host = new JPanel(new BorderLayout());
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method seats the closed strip and offers {@code alpha}.
             * The method does not click the fold button.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method records the open height and clicks the button whose text is {@code v}.
             * The method does not offer a chunk.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method offers {@code beta} and validates the host.
             * The method does not click the fold button.
             *
             * @return The method returns nothing.
             */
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
     * The method checks that the graph host lifts the south when a chunk arrives.
     * On the event thread the method builds a pane named {@code f415-revalidate}, seats {@link #graphHostStrip}, and validates a host sized {@code 800} by {@code 600}.
     * The strip is hidden and its height is {@code 0}.
     * The method offers {@code alpha} and polls the height on the event thread for up to {@code 1500} milliseconds, sleeping {@code 20} milliseconds, until the strip is visible and the height is above {@code 1}.
     * The height is above {@code 1}. The text contains {@code alpha}.
     * The waiter does not lay the pane out.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aGraphHostLiftsTheSouthWhenTheChunkArrives() throws Exception {
        final GraphPane pane = new GraphPane(new GraphModel("f415-revalidate"));
        final ThinkStrip[] strip = new ThinkStrip[1];
        final JPanel host = new JPanel(new BorderLayout());
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method seats the graph-host strip and validates the host.
             * The method does not offer a chunk.
             *
             * @return The method returns nothing.
             */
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
            /**
             * The method offers {@code alpha}.
             * The method does not lay the host out.
             *
             * @return The method returns nothing.
             */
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
                /**
                 * The method reads the strip height.
                 * The method does not lay the host out.
                 *
                 * @return The method returns nothing.
                 */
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
     * Each look runs on the event thread. When the strip has a parent, that parent is laid out, and the height is read.
     * A visible strip that is not shut, with a height above {@code 1} that matches the previous look, counts as one steady look.
     * Three steady looks return that height.
     * The wait sleeps {@code 20} milliseconds between looks and stops after {@code 3} seconds.
     * A timeout throws {@link AssertionError} with the last height, the visible flag, the shut flag, the preferred height, and the natural height.
     * The {@code lay} argument is not used.
     * The method does not clear the shut mark.
     *
     * @param strip The strip is the thinking pane.
     * @param lay The container is unused.
     * @return The height is the settled open height.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    private static int awaitOpen(final ThinkStrip strip, final Container lay) throws Exception {
        long deadline = System.currentTimeMillis() + 3000;
        int last = -1;
        int steady = 0;
        while (System.currentTimeMillis() < deadline) {
            final int[] height = new int[1];
            SwingUtilities.invokeAndWait(new Runnable() {
                /**
                 * The method lays the strip's parent out and reads the height.
                 * A strip with no parent is left unlaid.
                 *
                 * @return The method returns nothing.
                 */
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
     * Each look runs on the event thread. When the strip has a parent, that parent is laid out, and the height is read.
     * A visible strip with a height above {@code 1} that matches the previous look counts as one steady look.
     * Three steady looks return that height.
     * The wait sleeps {@code 20} milliseconds between looks and stops after {@code 3} seconds.
     * A timeout throws {@link AssertionError} with the last height and the visible flag.
     * The {@code lay} argument is not used.
     * The stored shut mark is left as it stands.
     *
     * @param strip The strip is the thinking pane.
     * @param lay The container is unused.
     * @return The height is the settled height.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    private static int awaitShown(final ThinkStrip strip, final Container lay) throws Exception {
        long deadline = System.currentTimeMillis() + 3000;
        int last = -1;
        int steady = 0;
        while (System.currentTimeMillis() < deadline) {
            final int[] height = new int[1];
            SwingUtilities.invokeAndWait(new Runnable() {
                /**
                 * The method lays the strip's parent out and reads the height.
                 * A strip with no parent is left unlaid.
                 * The method does not read the shut mark.
                 *
                 * @return The method returns nothing.
                 */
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
     * The method finds the button whose text is {@code Close}.
     * The method walks the component tree through {@link #findMark}.
     * The method does not click the button.
     *
     * @param node The node is the root of the walk.
     * @return The button is the Close button, or null when none is present.
     */
    private static JButton findClose(Component node) {
        return findMark(node, "Close");
    }

    /**
     * The method finds a button by its text.
     * A {@link JButton} whose text equals {@code mark} is returned.
     * A container is walked through its children, depth first.
     * The first match is returned. No match returns null.
     * The method does not click the button.
     *
     * @param node The node is the root of the walk.
     * @param mark The mark is the button text.
     * @return The button is the first match, or null.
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
     * The host height cap is {@code 480}. A layout request lays the parent out when the strip has one.
     * The stored log is the grok rule line and {@code kept}.
     * The strip is born shut, loads that log, and is returned.
     * The method does not show a window.
     *
     * @return The strip is the closed pane.
     */
    private static ThinkStrip closedStrip() {
        final ThinkStrip[] born = new ThinkStrip[1];
        ThinkStrip.Host host = new ThinkStrip.Host() {
            /**
             * The method returns the height cap.
             * The method does not read the strip.
             *
             * @return The height is {@code 480}.
             */
            @Override
            public int maxHeight() {
                return 480;
            }

            /**
             * The method lays the strip's parent out when both the strip and the parent are present.
             * A missing strip or a missing parent is left alone.
             *
             * @return The method returns nothing.
             */
            @Override
            public void relayout() {
                ThinkStrip pane = born[0];
                if (pane != null && pane.getParent() != null) {
                    pane.getParent().doLayout();
                }
            }

            /**
             * The method ignores the log text.
             * The method does not write a file.
             *
             * @param text The text is the log the strip offered.
             * @return The method returns nothing.
             */
            @Override
            public void saveLog(String text) {
            }

            /**
             * The method returns the stored grok log.
             * The method does not read a file.
             *
             * @return The text is the grok rule line and {@code kept}.
             */
            @Override
            public String loadLog() {
                return "\u2500\u2500 grok \u2500\u2500\nkept\n";
            }

            /**
             * The method ignores the chrome note.
             * The method does not write a file.
             *
             * @param closed The flag is the shut mark.
             * @param height The height is the chrome height.
             * @return The method returns nothing.
             */
            @Override
            public void noteChrome(boolean closed, int height) {
            }

            /**
             * The method ignores the chrome save.
             * The method does not write a file.
             *
             * @return The method returns nothing.
             */
            @Override
            public void saveChrome() {
            }

            /**
             * The method ignores the clear.
             * The method does not change the shut mark.
             *
             * @return The method returns nothing.
             */
            @Override
            public void cleared() {
            }

            /**
             * The method ignores the seat note.
             * The method does not change the shut mark.
             *
             * @param closed The flag is the shut mark.
             * @param folded The flag is the fold mark.
             * @return The method returns nothing.
             */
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
     * The method builds a closed thinking pane whose host lifts the parent.
     * The height cap is {@code 480}. A layout request calls {@link ThinkStrip#liftParent}.
     * The stored log is the grok rule line and {@code kept}.
     * The strip is born shut and loads that log.
     * The method does not show a window. The waiter does not lay the pane out.
     *
     * @return The strip is the closed pane.
     */
    private static ThinkStrip graphHostStrip() {
        final ThinkStrip[] born = new ThinkStrip[1];
        ThinkStrip.Host host = new ThinkStrip.Host() {
            /**
             * The method returns the height cap.
             * The method does not read the strip.
             *
             * @return The height is {@code 480}.
             */
            @Override
            public int maxHeight() {
                return 480;
            }

            /**
             * The method asks the strip to lift its parent.
             * The method does not call {@code doLayout} itself.
             *
             * @return The method returns nothing.
             */
            @Override
            public void relayout() {
                ThinkStrip.liftParent(born[0]);
            }

            /**
             * The method ignores the log text.
             * The method does not write a file.
             *
             * @param text The text is the log the strip offered.
             * @return The method returns nothing.
             */
            @Override
            public void saveLog(String text) {
            }

            /**
             * The method returns the stored grok log.
             * The method does not read a file.
             *
             * @return The text is the grok rule line and {@code kept}.
             */
            @Override
            public String loadLog() {
                return "\u2500\u2500 grok \u2500\u2500\nkept\n";
            }

            /**
             * The method ignores the chrome note.
             * The method does not write a file.
             *
             * @param closed The flag is the shut mark.
             * @param height The height is the chrome height.
             * @return The method returns nothing.
             */
            @Override
            public void noteChrome(boolean closed, int height) {
            }

            /**
             * The method ignores the chrome save.
             * The method does not write a file.
             *
             * @return The method returns nothing.
             */
            @Override
            public void saveChrome() {
            }

            /**
             * The method ignores the clear.
             * The method does not change the shut mark.
             *
             * @return The method returns nothing.
             */
            @Override
            public void cleared() {
            }

            /**
             * The method ignores the seat note.
             * The method does not change the shut mark.
             *
             * @param closed The flag is the shut mark.
             * @param folded The flag is the fold mark.
             * @return The method returns nothing.
             */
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
     * The method deletes a temporary directory and the files inside it.
     * A null directory returns. A missing directory returns.
     * Children are deleted before the directory. {@link File#delete} ignores a failed delete.
     * The method does not open a window.
     *
     * @param dir The directory is the seat root.
     * @return The method returns nothing.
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
/*****************************************************************************************
 * End of Class: GraphThinkSeatTest.java 122026
 ****************************************************************************************/

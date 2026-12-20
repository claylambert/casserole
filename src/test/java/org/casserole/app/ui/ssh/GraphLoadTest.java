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

package org.casserole.app.ui.ssh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.aetheris.lcarsgraph.GraphDesk;
import org.casserole.chat.ReasonSpinner;
import org.junit.jupiter.api.Test;

/**
 * The graph load returns before the vault read.
 * Graph waits for the posted picture.
 * A landed picture posts the reveal. The caller returns first.
 * A mood write leaves the caller. A properties save leaves the caller.
 * The window stayed closed.
 *
 * @author clayl (2026-12-08)
 */
class GraphLoadTest {

    /**
     * The method calls {@link SshClientApp#graphSelectWaits} with indexes {@code 2}, {@code 0}, and {@code 1}.
     * Index {@code 2} waits for the picture.
     * Index {@code 0} does not wait.
     * Index {@code 1} does not wait.
     * The method does not open a window and does not read a vault.
     *
     * @return The method returns nothing.
     */
    @Test
    void aGraphTabWaitsForThePicture() {
        assertTrue(SshClientApp.graphSelectWaits(2));
        assertFalse(SshClientApp.graphSelectWaits(0));
        assertFalse(SshClientApp.graphSelectWaits(1));
    }

    /**
     * The method posts a load runnable that records its thread name and then waits on a latch.
     * The method calls {@link SshClientApp#openGraphLoad} and measures the time until that call returns.
     * The runnable has entered within {@code 2} seconds.
     * The caller returns in under {@code 500} milliseconds.
     * The load thread is named {@code graph-load}.
     * The method then releases the latch.
     * The method does not open a window and does not read a vault.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the latch wait declares a checked failure.
     */
    @Test
    void theCallerReturnsWhileTheLoadBlocks() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicReference<String> threadName = new AtomicReference<String>();
        long start = System.nanoTime();
        SshClientApp.openGraphLoad(new Runnable() {
            /**
             * The method records the current thread name and signals that the load has entered.
             * The method then waits up to {@code 5} seconds for the test to release the latch.
             * An interrupt restores the interrupt flag and leaves the wait.
             * The method does not read a vault.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                threadName.set(Thread.currentThread().getName());
                entered.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        try {
            assertTrue(entered.await(2, TimeUnit.SECONDS));
            assertTrue(elapsedMs < 500);
            assertEquals("graph-load", threadName.get());
        } finally {
            release.countDown();
        }
    }

    /**
     * The method, on the event thread, calls {@link SshClientApp#seatShellThenRead} with a shell runnable and a read runnable.
     * The call returns in under {@code 500} milliseconds.
     * The order list holds one name, and that name starts with {@code AWT-EventQueue}.
     * The read thread is still unset when the call returns.
     * After the wait, the read thread is named {@code graph-load}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void theEventThreadSeatsTheShellAndReturns() throws Exception {
        final List<String> order = new ArrayList<String>();
        final AtomicReference<String> readThread = new AtomicReference<String>();
        final CountDownLatch read = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method calls {@link SshClientApp#seatShellThenRead} and checks that the call returned quickly on the event thread.
             * The method does not wait for the read runnable.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                long start = System.nanoTime();
                SshClientApp.seatShellThenRead(new Runnable() {
                    /**
                     * The method appends the current thread name to the order list.
                     * The method does not start the read.
                     *
                     * @return The method returns nothing.
                     */
                    @Override
                    public void run() {
                        order.add(Thread.currentThread().getName());
                    }
                }, new Runnable() {
                    /**
                     * The method records the current thread name and signals that the read ran.
                     * The method does not append to the order list.
                     *
                     * @return The method returns nothing.
                     */
                    @Override
                    public void run() {
                        readThread.set(Thread.currentThread().getName());
                        read.countDown();
                    }
                });
                long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                assertTrue(elapsedMs < 500);
                assertEquals(1, order.size());
                assertTrue(order.get(0).startsWith("AWT-EventQueue"), order.get(0));
                assertNull(readThread.get());
            }
        });
        assertTrue(read.await(2, TimeUnit.SECONDS));
        assertEquals("graph-load", readThread.get());
    }

    /**
     * The method, on the event thread, posts a click with {@link SwingUtilities#invokeLater} and a read with {@link SshClientApp#postGraphRead}.
     * The post returns in under {@code 500} milliseconds, and the method then appends {@code return}.
     * A following empty {@link SwingUtilities#invokeAndWait} lets the queue drain.
     * The order is {@code return}, then {@code click}, then {@code read}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void theShellReturnsBeforeTheRead() throws Exception {
        final List<String> order = new ArrayList<String>();
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method posts the click and the read, checks that the post returned quickly, and appends {@code return}.
             * The method does not run the posted tasks.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                long start = System.nanoTime();
                SwingUtilities.invokeLater(new Runnable() {
                    /**
                     * The method appends {@code click} to the order list.
                     * The method does not append {@code read}.
                     *
                     * @return The method returns nothing.
                     */
                    @Override
                    public void run() {
                        order.add("click");
                    }
                });
                SshClientApp.postGraphRead(new Runnable() {
                    /**
                     * The method appends {@code read} to the order list.
                     * The method does not append {@code click}.
                     *
                     * @return The method returns nothing.
                     */
                    @Override
                    public void run() {
                        order.add("read");
                    }
                });
                long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                assertTrue(elapsedMs < 500);
                order.add("return");
            }
        });
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method returns at once.
             * The wait lets the posted click and the posted read run before the order is checked.
             * The method does not add an order entry.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
            }
        });
        assertEquals(3, order.size());
        assertEquals("return", order.get(0));
        assertEquals("click", order.get(1));
        assertEquals("read", order.get(2));
    }

    /**
     * The method checks a reveal posted off the event thread for user {@code f388-reveal-off}.
     * The method checks a reveal posted on the event thread for user {@code f388-reveal-edt}.
     * Both checks are in {@link #assertRevealWaits}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link #assertRevealWaits} declares a checked failure.
     */
    @Test
    void theCallerReturnsWhileTheRevealWaits() throws Exception {
        assertRevealWaits("f388-reveal-off", false);
        assertRevealWaits("f388-reveal-edt", true);
    }

    /**
     * The method marks the user's picture landed, then calls {@link GraphDesk#afterNextPost} with a reveal that records its run time.
     * When {@code onEvent} is true, the call runs on the event thread, returns in under {@code 500} milliseconds, and the reveal has not run yet.
     * When {@code onEvent} is false, the call runs on the test thread, returns in under {@code 500} milliseconds, and a reveal that already ran did so after the return.
     * A following empty {@link SwingUtilities#invokeAndWait} lets the queue drain.
     * The reveal time is after the return time.
     * The method does not open a window.
     *
     * @param username The username is the graph seat.
     * @param onEvent The flag is true when the post must run on the event thread.
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link #markLanded} and {@link SwingUtilities#invokeAndWait} declare a checked failure.
     */
    private static void assertRevealWaits(final String username, final boolean onEvent) throws Exception {
        markLanded(username);
        final AtomicLong ranAt = new AtomicLong(-1L);
        final Runnable reveal = new Runnable() {
            /**
             * The method records the time at which the reveal ran.
             * The method does not open a window.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                ranAt.set(System.nanoTime());
            }
        };
        final AtomicLong returnedAt = new AtomicLong();
        if (onEvent) {
            SwingUtilities.invokeAndWait(new Runnable() {
                /**
                 * The method calls {@link GraphDesk#afterNextPost} and checks that the call returned before the reveal ran.
                 * The method does not run the reveal itself.
                 *
                 * @return The method returns nothing.
                 */
                @Override
                public void run() {
                    long start = System.nanoTime();
                    GraphDesk.afterNextPost(username, reveal);
                    returnedAt.set(System.nanoTime());
                    long elapsedMs = TimeUnit.NANOSECONDS.toMillis(returnedAt.get() - start);
                    assertTrue(elapsedMs < 500);
                    assertEquals(-1L, ranAt.get());
                }
            });
        } else {
            long start = System.nanoTime();
            GraphDesk.afterNextPost(username, reveal);
            returnedAt.set(System.nanoTime());
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(returnedAt.get() - start);
            assertTrue(elapsedMs < 500);
            if (ranAt.get() >= 0L) {
                assertTrue(ranAt.get() > returnedAt.get());
            }
        }
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method returns at once.
             * The wait lets the posted reveal run before the times are compared.
             * The method does not record a time.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
            }
        });
        assertTrue(ranAt.get() > returnedAt.get());
    }

    /**
     * The method posts a mood runnable that records its thread name and then waits on a latch.
     * The method calls {@link SshClientApp#postMoodWrite} and measures the time until that call returns.
     * The runnable has entered within {@code 2} seconds.
     * The caller returns in under {@code 500} milliseconds.
     * The thread is named {@code amwp-mood}.
     * The method then releases the latch.
     * The method does not open a window and does not write a mood file.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the latch wait declares a checked failure.
     */
    @Test
    void theCallerReturnsWhileTheMoodWriteBlocks() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicReference<String> threadName = new AtomicReference<String>();
        long start = System.nanoTime();
        SshClientApp.postMoodWrite(new Runnable() {
            /**
             * The method records the current thread name and signals that the mood write has entered.
             * The method then waits up to {@code 5} seconds for the test to release the latch.
             * An interrupt restores the interrupt flag and leaves the wait.
             * The method does not write a mood file.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                threadName.set(Thread.currentThread().getName());
                entered.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        try {
            assertTrue(entered.await(2, TimeUnit.SECONDS));
            assertTrue(elapsedMs < 500);
            assertEquals("amwp-mood", threadName.get());
        } finally {
            release.countDown();
        }
    }

    /**
     * The method takes {@link SshClientProperties#productSaveLane} and executes a runnable that records its thread name and then waits.
     * The execute call returns in under {@code 500} milliseconds.
     * The runnable has entered within {@code 2} seconds.
     * The thread is named {@code properties-save}.
     * The method then releases the latch.
     * The method does not open a window and does not write a properties file.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the latch wait declares a checked failure.
     */
    @Test
    void theCallerReturnsWhileThePropertiesSaveBlocks() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicReference<String> threadName = new AtomicReference<String>();
        Executor lane = SshClientProperties.productSaveLane();
        long start = System.nanoTime();
        lane.execute(new Runnable() {
            /**
             * The method records the current thread name and signals that the save has entered.
             * The method then waits up to {@code 5} seconds for the test to release the latch.
             * An interrupt restores the interrupt flag and leaves the wait.
             * The method does not write a properties file.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                threadName.set(Thread.currentThread().getName());
                entered.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        try {
            assertTrue(entered.await(2, TimeUnit.SECONDS));
            assertTrue(elapsedMs < 500);
            assertEquals("properties-save", threadName.get());
        } finally {
            release.countDown();
        }
    }

    /**
     * The method calls {@link SshClientApp#startupLoadWord} for a graph index that is not asking, for SSH and canvas indexes that are asking, and for a graph index with the load flags combined.
     * A graph index that is not asking returns null. SSH and canvas return null.
     * A graph index that is asking returns {@link SshClientApp#STARTUP_LOAD_WORD}, including when only one of the two middle flags is set.
     * Both middle flags together return null. The last flag set returns null.
     * {@link FoldingPanel#frontCluster} returns the loading panel for a graph index when that panel is present, the graph panel when it is null, the SSH panel for index {@code 0}, and the canvas panel for index {@code 1}.
     * The method starts a {@link ReasonSpinner} on the event thread. The spinner is visible and its words start with the load word.
     * The method stops the spinner. The spinner is not visible.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void theStartupGraphShowsLoading() throws Exception {
        assertNull(SshClientApp.startupLoadWord(2, false, false, false, false));
        assertNull(SshClientApp.startupLoadWord(0, true, false, false, false));
        assertNull(SshClientApp.startupLoadWord(1, true, false, false, false));
        assertEquals(SshClientApp.STARTUP_LOAD_WORD, SshClientApp.startupLoadWord(2, true, false, false, false));
        assertEquals(SshClientApp.STARTUP_LOAD_WORD, SshClientApp.startupLoadWord(2, true, true, false, false));
        assertEquals(SshClientApp.STARTUP_LOAD_WORD, SshClientApp.startupLoadWord(2, true, false, true, false));
        assertNull(SshClientApp.startupLoadWord(2, true, true, true, false));
        assertNull(SshClientApp.startupLoadWord(2, true, false, false, true));
        JPanel ssh = new JPanel();
        JPanel canvas = new JPanel();
        JPanel graph = new JPanel();
        JPanel loading = new JPanel();
        assertSame(loading, FoldingPanel.frontCluster(2, ssh, canvas, graph, loading));
        assertSame(graph, FoldingPanel.frontCluster(2, ssh, canvas, graph, null));
        assertSame(ssh, FoldingPanel.frontCluster(0, ssh, canvas, graph, loading));
        assertSame(canvas, FoldingPanel.frontCluster(1, ssh, canvas, graph, loading));
        final ReasonSpinner spin = new ReasonSpinner(SshClientApp.STARTUP_LOAD_WORD);
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method starts the spinner at the current time.
             * The method does not stop the spinner.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                spin.startAt(System.currentTimeMillis());
            }
        });
        assertTrue(spin.isVisible());
        assertTrue(spin.wordsLabel().getText().startsWith(SshClientApp.STARTUP_LOAD_WORD));
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method stops the spinner.
             * The method does not change the load word.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                spin.stopSpin();
            }
        });
        assertFalse(spin.isVisible());
    }

    /**
     * The method, on the event thread, calls {@link GraphDesk#whenThisSeatQuiets} for user {@code f393-quiet} with a runnable that sets a flag.
     * The flag is true when the call returns.
     * The method does not mark the seat busy and does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because {@link SwingUtilities#invokeAndWait} declares a checked failure.
     */
    @Test
    void aQuietSeatRunsTheStartupWatch() throws Exception {
        final AtomicBoolean ran = new AtomicBoolean(false);
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method asks the quiet seat to run the watch.
             * The method does not set the flag itself.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                GraphDesk.whenThisSeatQuiets("f393-quiet", new Runnable() {
                    /**
                     * The method sets the watch flag true.
                     * The method does not open a window.
                     *
                     * @return The method returns nothing.
                     */
                    @Override
                    public void run() {
                        ran.set(true);
                    }
                });
            }
        });
        assertTrue(ran.get());
    }

    /**
     * The method reflects the lane for user {@code f393-busy} and sets {@code loading} and {@code openedLoad} true and {@code loadToken} to {@code 3}.
     * The method calls {@link GraphDesk#whenThisSeatQuiets} with a runnable that sets a flag. The flag stays false.
     * The method invokes {@code noteLoadQuiet} with token {@code -1} and drains the event queue. The flag stays false.
     * The method invokes {@code noteLoadQuiet} with token {@code 3} and drains the event queue. The flag is true.
     * The method then clears {@code loading} and {@code openedLoad}.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the reflective calls and {@link SwingUtilities#invokeAndWait} declare a checked failure.
     */
    @Test
    void aBusySeatHoldsTheStartupWatch() throws Exception {
        String user = "f393-busy";
        Method lanes = GraphDesk.class.getDeclaredMethod("lanes", String.class);
        lanes.setAccessible(true);
        Object hold = lanes.invoke(null, user);
        Field loading = hold.getClass().getDeclaredField("loading");
        loading.setAccessible(true);
        loading.setBoolean(hold, true);
        Field opened = hold.getClass().getDeclaredField("openedLoad");
        opened.setAccessible(true);
        opened.setBoolean(hold, true);
        Field loadToken = hold.getClass().getDeclaredField("loadToken");
        loadToken.setAccessible(true);
        loadToken.setInt(hold, 3);
        final AtomicBoolean ran = new AtomicBoolean(false);
        GraphDesk.whenThisSeatQuiets(user, new Runnable() {
            /**
             * The method sets the watch flag true.
             * The method does not clear the loading flag.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                ran.set(true);
            }
        });
        assertFalse(ran.get());
        Method note = GraphDesk.class.getDeclaredMethod("noteLoadQuiet", hold.getClass(), int.class);
        note.setAccessible(true);
        note.invoke(null, hold, Integer.valueOf(-1));
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method returns at once.
             * The wait lets a watch posted for the wrong token run before the flag is checked.
             * The method does not set the flag.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
            }
        });
        assertFalse(ran.get());
        note.invoke(null, hold, Integer.valueOf(3));
        SwingUtilities.invokeAndWait(new Runnable() {
            /**
             * The method returns at once.
             * The wait lets the watch posted for token {@code 3} run before the flag is checked.
             * The method does not set the flag.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
            }
        });
        assertTrue(ran.get());
        loading.setBoolean(hold, false);
        opened.setBoolean(hold, false);
    }

    /**
     * The method reflects the lane for {@code username} and sets the {@code landed} field true.
     * The method does not post a reveal and does not open a window.
     *
     * @param username The username is the graph seat.
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the reflective calls declare a checked failure.
     */
    private static void markLanded(String username) throws Exception {
        Method lanes = GraphDesk.class.getDeclaredMethod("lanes", String.class);
        lanes.setAccessible(true);
        Object hold = lanes.invoke(null, username);
        Field landed = hold.getClass().getDeclaredField("landed");
        landed.setAccessible(true);
        landed.setBoolean(hold, true);
    }
}
/*****************************************************************************************
 * End of Class: GraphLoadTest.java 122026
 ****************************************************************************************/

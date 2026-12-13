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

    @Test
    void aGraphTabWaitsForThePicture() {
        assertTrue(SshClientApp.graphSelectWaits(2));
        assertFalse(SshClientApp.graphSelectWaits(0));
        assertFalse(SshClientApp.graphSelectWaits(1));
    }

    @Test
    void theCallerReturnsWhileTheLoadBlocks() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicReference<String> threadName = new AtomicReference<String>();
        long start = System.nanoTime();
        SshClientApp.openGraphLoad(new Runnable() {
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

    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    @Test
    void theEventThreadSeatsTheShellAndReturns() throws Exception {
        final List<String> order = new ArrayList<String>();
        final AtomicReference<String> readThread = new AtomicReference<String>();
        final CountDownLatch read = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                long start = System.nanoTime();
                SshClientApp.seatShellThenRead(new Runnable() {
                    @Override
                    public void run() {
                        order.add(Thread.currentThread().getName());
                    }
                }, new Runnable() {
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

    @Test
    void theShellReturnsBeforeTheRead() throws Exception {
        final List<String> order = new ArrayList<String>();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                long start = System.nanoTime();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        order.add("click");
                    }
                });
                SshClientApp.postGraphRead(new Runnable() {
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
            @Override
            public void run() {
            }
        });
        assertEquals(3, order.size());
        assertEquals("return", order.get(0));
        assertEquals("click", order.get(1));
        assertEquals("read", order.get(2));
    }

    @Test
    void theCallerReturnsWhileTheRevealWaits() throws Exception {
        assertRevealWaits("f388-reveal-off", false);
        assertRevealWaits("f388-reveal-edt", true);
    }

    private static void assertRevealWaits(final String username, final boolean onEvent) throws Exception {
        markLanded(username);
        final AtomicLong ranAt = new AtomicLong(-1L);
        final Runnable reveal = new Runnable() {
            @Override
            public void run() {
                ranAt.set(System.nanoTime());
            }
        };
        final AtomicLong returnedAt = new AtomicLong();
        if (onEvent) {
            SwingUtilities.invokeAndWait(new Runnable() {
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
            @Override
            public void run() {
            }
        });
        assertTrue(ranAt.get() > returnedAt.get());
    }

    @Test
    void theCallerReturnsWhileTheMoodWriteBlocks() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicReference<String> threadName = new AtomicReference<String>();
        long start = System.nanoTime();
        SshClientApp.postMoodWrite(new Runnable() {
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

    @Test
    void theCallerReturnsWhileThePropertiesSaveBlocks() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicReference<String> threadName = new AtomicReference<String>();
        Executor lane = SshClientProperties.productSaveLane();
        long start = System.nanoTime();
        lane.execute(new Runnable() {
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
            @Override
            public void run() {
                spin.startAt(System.currentTimeMillis());
            }
        });
        assertTrue(spin.isVisible());
        assertTrue(spin.wordsLabel().getText().startsWith(SshClientApp.STARTUP_LOAD_WORD));
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                spin.stopSpin();
            }
        });
        assertFalse(spin.isVisible());
    }

    @Test
    void aQuietSeatRunsTheStartupWatch() throws Exception {
        final AtomicBoolean ran = new AtomicBoolean(false);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                GraphDesk.whenThisSeatQuiets("f393-quiet", new Runnable() {
                    @Override
                    public void run() {
                        ran.set(true);
                    }
                });
            }
        });
        assertTrue(ran.get());
    }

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
            @Override
            public void run() {
            }
        });
        assertFalse(ran.get());
        note.invoke(null, hold, Integer.valueOf(3));
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
            }
        });
        assertTrue(ran.get());
        loading.setBoolean(hold, false);
        opened.setBoolean(hold, false);
    }

    private static void markLanded(String username) throws Exception {
        Method lanes = GraphDesk.class.getDeclaredMethod("lanes", String.class);
        lanes.setAccessible(true);
        Object hold = lanes.invoke(null, username);
        Field landed = hold.getClass().getDeclaredField("landed");
        landed.setAccessible(true);
        landed.setBoolean(hold, true);
    }
}

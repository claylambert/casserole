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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

/**
 * Connect returns before the connecting report.
 * The connecting pass does not seat the graph.
 * The connected pass does not seat the graph.
 * The window stayed closed.
 *
 * @author clayl (2026-12-08)
 */
class ConnectHopTest {

    /**
     * The method calls {@link SshClientApp#seatsOnThisPass} with connecting, connected, and disconnected.
     * Connecting does not seat the graph.
     * Connected does not seat the graph.
     * Disconnected does seat the graph.
     * The method does not open a socket and does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void connectingDoesNotSeatTheGraph() {
        assertFalse(SshClientApp.seatsOnThisPass(SshConnectionState.CONNECTING));
        assertFalse(SshClientApp.seatsOnThisPass(SshConnectionState.CONNECTED));
        assertTrue(SshClientApp.seatsOnThisPass(SshConnectionState.DISCONNECTED));
    }

    /**
     * The method builds a listener whose connecting callback records the thread name and then waits on a latch.
     * The method calls {@link SshSessionController#openConnect} and measures the time until that call returns.
     * The connecting callback has entered within {@code 2} seconds.
     * The caller returns in under {@code 500} milliseconds, before the latch is released.
     * The connecting thread is named {@code ssh-client-connect}.
     * The method then releases the latch.
     * The method does not open a socket and does not open a window.
     *
     * @return The method returns nothing.
     * @throws Exception The method declares {@link Exception} because the latch wait declares a checked failure.
     */
    @Test
    void theCallerReturnsWhileTheListenerBlocks() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicReference<String> threadName = new AtomicReference<String>();
        SshSessionController controller = new SshSessionController(new SshSessionController.Listener() {
            /**
             * The method records the current thread name and signals that connecting has entered.
             * The method then waits up to {@code 5} seconds for the test to release the latch.
             * An interrupt restores the interrupt flag and leaves the wait.
             * The method does not open a socket.
             *
             * @return The method returns nothing.
             */
            @Override
            public void onConnecting() {
                threadName.set(Thread.currentThread().getName());
                entered.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }

            /**
             * The method ignores the connector, the host, and the port.
             * The method does not record a thread name.
             *
             * @param connector The connector is unused.
             * @param host The host is unused.
             * @param port The port is unused.
             * @return The method returns nothing.
             */
            @Override
            public void onConnected(SshTtyConnector connector, String host, int port) {
            }

            /**
             * The method ignores the disconnect message.
             * The method does not record a thread name.
             *
             * @param message The message is unused.
             * @return The method returns nothing.
             */
            @Override
            public void onDisconnected(String message) {
            }

            /**
             * The method ignores the error message.
             * The method does not record a thread name.
             *
             * @param message The message is unused.
             * @return The method returns nothing.
             */
            @Override
            public void onError(String message) {
            }
        });
        long start = System.nanoTime();
        controller.openConnect();
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        try {
            assertTrue(entered.await(2, TimeUnit.SECONDS));
            assertTrue(elapsedMs < 500);
            assertEquals("ssh-client-connect", threadName.get());
        } finally {
            release.countDown();
        }
    }

    /**
     * The method builds a listener that appends {@code connecting} and a runnable that appends {@code socket}.
     * The method calls {@link SshSessionController#handOff}.
     * The order is {@code connecting} and then {@code socket}.
     * The method does not open a socket and does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void handOffRunsConnectingThenTheSocket() {
        final List<String> order = new ArrayList<String>();
        SshSessionController.Listener listener = new SshSessionController.Listener() {
            /**
             * The method appends {@code connecting} to the order list.
             * The method does not append {@code socket}.
             *
             * @return The method returns nothing.
             */
            @Override
            public void onConnecting() {
                order.add("connecting");
            }

            /**
             * The method ignores the connector, the host, and the port.
             * The method does not append an order entry.
             *
             * @param connector The connector is unused.
             * @param host The host is unused.
             * @param port The port is unused.
             * @return The method returns nothing.
             */
            @Override
            public void onConnected(SshTtyConnector connector, String host, int port) {
            }

            /**
             * The method ignores the disconnect message.
             * The method does not append an order entry.
             *
             * @param message The message is unused.
             * @return The method returns nothing.
             */
            @Override
            public void onDisconnected(String message) {
            }

            /**
             * The method ignores the error message.
             * The method does not append an order entry.
             *
             * @param message The message is unused.
             * @return The method returns nothing.
             */
            @Override
            public void onError(String message) {
            }
        };
        SshSessionController.handOff(listener, new Runnable() {
            /**
             * The method appends {@code socket} to the order list.
             * The method does not append {@code connecting}.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
                order.add("socket");
            }
        });
        assertEquals(Arrays.asList("connecting", "socket"), order);
    }
}
/*****************************************************************************************
 * End of Class: ConnectHopTest.java 122026
 ****************************************************************************************/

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

    @Test
    void connectingDoesNotSeatTheGraph() {
        assertFalse(SshClientApp.seatsOnThisPass(SshConnectionState.CONNECTING));
        assertFalse(SshClientApp.seatsOnThisPass(SshConnectionState.CONNECTED));
        assertTrue(SshClientApp.seatsOnThisPass(SshConnectionState.DISCONNECTED));
    }

    @Test
    void theCallerReturnsWhileTheListenerBlocks() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicReference<String> threadName = new AtomicReference<String>();
        SshSessionController controller = new SshSessionController(new SshSessionController.Listener() {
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

            @Override
            public void onConnected(SshTtyConnector connector, String host, int port) {
            }

            @Override
            public void onDisconnected(String message) {
            }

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

    @Test
    void handOffRunsConnectingThenTheSocket() {
        final List<String> order = new ArrayList<String>();
        SshSessionController.Listener listener = new SshSessionController.Listener() {
            @Override
            public void onConnecting() {
                order.add("connecting");
            }

            @Override
            public void onConnected(SshTtyConnector connector, String host, int port) {
            }

            @Override
            public void onDisconnected(String message) {
            }

            @Override
            public void onError(String message) {
            }
        };
        SshSessionController.handOff(listener, new Runnable() {
            @Override
            public void run() {
                order.add("socket");
            }
        });
        assertEquals(Arrays.asList("connecting", "socket"), order);
    }
}

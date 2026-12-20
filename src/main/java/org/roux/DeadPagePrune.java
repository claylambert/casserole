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

package org.roux;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * The DeadPagePrune type sweeps open regions on one thread.
 * The thread starts with the context and stops with the context.
 * A refused interval does not start the thread.
 * An enabled flag that is false does not start the thread.
 *
 *
 * @author clayl (2026-11-22)
 */
@Component
// @aa-sdd PK-1469 docs/specs/java/org/roux/roux.spec.md
class DeadPagePrune implements SmartLifecycle {

    private static final Logger LOG = LogManager.getLogger(DeadPagePrune.class);
    private static final String INTERVAL = "prune interval below 1 minute";

    private final RouxEngine engine;
    private final RouxProperties properties;
    private final Object gate;
    private final Sweep sweep;
    private volatile boolean stop;
    private volatile boolean running;
    private boolean intervalLogged;
    private Thread thread;

    /**
     * The constructor stores the engine and the settings.
     * A new gate and a new sweep are stored.
     * The stop flag and the running flag stay clear.
     * The thread is not started.
     *
     * @param engine The engine releases the dead slots.
     * @param properties The properties hold the prune block.
     */
    public DeadPagePrune(RouxEngine engine, RouxProperties properties) {
        this.engine = engine;
        this.properties = properties;
        this.gate = new Object();
        this.sweep = new Sweep();
    }

    /**
     * The method reports a stop request.
     * The method returns the stop flag.
     * The engine reads the flag between slots.
     * The flag stays.
     *
     * @return The flag is true after stop.
     */
    boolean stopRequested() {
        return stop;
    }

    /**
     * The method sweeps one region.
     * The bean lock is held for the sweep.
     * The bean lock keeps a second sweep from starting.
     * The stop flag is not read.
     * The other regions stay.
     *
     * @param regionId The region id is the conversation id.
     */
    void sweepOne(String regionId) {
        synchronized (gate) {
            engine.sweepDead(regionId);
        }
    }

    /**
     * The method starts the sweep thread when the interval is legal.
     * A thread that is already running returns.
     * A missing prune block returns without a log line.
     * A false enabled flag returns without a log line.
     * A refused interval logs once and does not start the thread.
     * A legal start attaches this bean, clears stop, and starts a daemon thread named roux-prune.
     * The running flag is set before the thread starts.
     * The open regions stay until that thread sweeps.
     */
    @Override
    public void start() {
        if (running) {
            return;
        }
        if (properties.getPrune() == null || !properties.getPrune().isEnabled()) {
            return;
        }
        int minutes = properties.getPrune().minutes();
        if (minutes < 1) {
            if (!intervalLogged) {
                LOG.error(INTERVAL);
                intervalLogged = true;
            }
            return;
        }
        engine.attachPrune(this);
        stop = false;
        thread = new Thread(sweep);
        thread.setDaemon(true);
        thread.setName("roux-prune");
        running = true;
        thread.start();
    }

    /**
     * The method stops the sweep thread.
     * The stop flag is set.
     * A stored thread is interrupted and joined for up to 5000 milliseconds.
     * An interrupt during the join restores the interrupt flag on this thread.
     * The running flag is cleared after the join.
     * The thread field stays.
     * The slot already in hand finishes.
     * The thread does not start another slot.
     */
    @Override
    public void stop() {
        stop = true;
        Thread current = thread;
        if (current != null) {
            current.interrupt();
            try {
                current.join(5000L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        running = false;
    }

    /**
     * The method reports whether the thread is running.
     * The method returns the running flag.
     * The thread stays.
     *
     * @return The flag is true after a legal start and before stop.
     */
    @Override
    public boolean isRunning() {
        return running;
    }

    /**
     * The method sweeps every open region while the bean lock is held.
     * The open ids are read once under that lock.
     * A stop flag set before a slot returns and leaves the later ids unswept.
     * Each other id is swept.
     * The id list from the engine stays.
     */
    private void sweepAll() {
        synchronized (gate) {
            List<String> ids = engine.openRegionIds();
            for (int i = 0; i < ids.size(); i++) {
                if (stop) {
                    return;
                }
                engine.sweepDead(ids.get(i));
            }
        }
    }

    /**
     * The Sweep type is the one prune thread.
     * The thread sweeps, then sleeps for the interval.
     */
    private final class Sweep implements Runnable {

        /**
         * The method sweeps until stop.
         * Each pass sweeps the open regions, then sleeps for the interval in minutes times 60000.
         * A stop flag after the sweep returns before the sleep.
         * A tick that elapses during a sweep waits until the next sleep.
         * An interrupt during the sleep sets the interrupt flag and returns.
         * The interval setting stays.
         */
        @Override
        public void run() {
            while (!stop) {
                sweepAll();
                if (stop) {
                    return;
                }
                long wait = (long) properties.getPrune().minutes() * 60000L;
                try {
                    Thread.sleep(wait);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
}
/*****************************************************************************************
 * End of Class: DeadPagePrune.java 112226
 ****************************************************************************************/

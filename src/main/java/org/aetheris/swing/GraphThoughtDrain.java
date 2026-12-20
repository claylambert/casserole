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

import javax.swing.SwingUtilities;

/**
 * The model lane keeps the reasoning text.
 * One paint waits on the event thread.
 * A later chunk joins the text that paint will write.
 * The event thread paints a coarse update.
 */
final class GraphThoughtDrain {

    /**
     * The poster places one paint on the event thread.
     * The default post queues the paint and does not run it on the caller.
     * The pending text on the drain stays.
     */
    static class Poster {
        /**
         * The method queues one paint on the event thread.
         * {@link SwingUtilities#invokeLater} receives {@code task}.
         * The caller does not run the paint.
         * The pending text on the drain stays.
         *
         * @param task the paint
         */
        void post(Runnable task) {
            SwingUtilities.invokeLater(task);
        }
    }

    private final StringBuilder pending = new StringBuilder();
    private final Runnable publish;
    private final Poster poster;
    private boolean queued;

    /**
     * The constructor stores the paint and a new event-thread poster.
     * The other constructor does the store.
     * No chunk is kept and no paint is posted.
     *
     * @param publish the paint that drains the text
     */
    GraphThoughtDrain(Runnable publish) {
        this(publish, new Poster());
    }

    /**
     * The constructor stores the paint and the poster.
     * A null paint or a null poster is stored as null.
     * No chunk is kept and no paint is posted.
     *
     * @param publish the paint that drains the text
     * @param poster the poster, or the event-thread poster
     */
    GraphThoughtDrain(Runnable publish, Poster poster) {
        this.publish = publish;
        this.poster = poster;
    }

    /**
     * The method keeps one chunk on the model lane.
     * A null or empty chunk returns without a post.
     * A null paint or a null poster returns without a post.
     * The chunk is appended to the text already waiting.
     * A paint that is already waiting is not posted again.
     * The first waiting chunk posts the paint and marks the lane queued.
     * The publish runnable and the poster stay.
     *
     * @param chunk the reasoning text
     */
    void offer(String chunk) {
        if (chunk == null || chunk.length() == 0 || publish == null || poster == null) {
            return;
        }
        boolean post;
        synchronized (pending) {
            pending.append(chunk);
            post = !queued;
            queued = true;
        }
        if (post) {
            poster.post(publish);
        }
    }

    /**
     * The method returns the text that arrived and clears the wait.
     * The buffer length is set to zero and the queued flag is cleared.
     * A later chunk can post one new paint.
     * The publish runnable and the poster stay.
     *
     * @return the text, or empty
     */
    String take() {
        synchronized (pending) {
            String text = pending.toString();
            pending.setLength(0);
            queued = false;
            return text;
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphThoughtDrain.java 122026
 ****************************************************************************************/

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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Font;
import java.util.concurrent.atomic.AtomicInteger;

import org.casserole.app.ui.ssh.SshClientProperties;
import org.casserole.app.ui.ssh.SshClientTheme;
import org.junit.jupiter.api.Test;

/**
 * The drain keeps reasoning text until one paint takes it.
 * The live strip inserts that text and leaves the log alone.
 * The test does not open a window.
 *
 * @author clayl (2026-11-26)
 */
class GraphThoughtDrainTest {

    /**
     * The method builds a drain whose paint runnable is empty and whose poster counts posts.
     * The method offers null and an empty chunk. The post count stays {@code 0}.
     * The method offers {@code al}, {@code ph}, and {@code a}.
     * Many chunks post one paint.
     * The post count is {@code 1}.
     * The paint reads every chunk in order.
     * {@link GraphThoughtDrain#take} returns {@code alpha}.
     * A chunk after that paint posts again.
     * {@code beta} raises the post count to {@code 2} and the next take returns {@code beta}.
     * A further take returns an empty string.
     * The method does not open a window and does not run the paint runnable.
     *
     * @return The method returns nothing.
     */
    @Test
    void onePaintCoversTheChunksThatArrived() {
        final AtomicInteger posts = new AtomicInteger();
        GraphThoughtDrain drain = new GraphThoughtDrain(new Runnable() {
            /**
             * The method returns at once.
             * The method does not read the drain.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
            }
        }, new GraphThoughtDrain.Poster() {
            /**
             * The method counts one post and does not run {@code task}.
             * The method leaves the drain buffer alone.
             *
             * @param task The task is the paint the drain asked to post.
             * @return The method returns nothing.
             */
            @Override
            void post(Runnable task) {
                posts.incrementAndGet();
            }
        });
        drain.offer(null);
        drain.offer("");
        assertEquals(0, posts.get());
        drain.offer("al");
        drain.offer("ph");
        drain.offer("a");
        assertEquals(1, posts.get());
        assertEquals("alpha", drain.take());
        drain.offer("beta");
        assertEquals(2, posts.get());
        assertEquals("beta", drain.take());
        assertEquals("", drain.take());
    }

    /**
     * The method builds lanes whose poster counts posts, and an empty paint runnable.
     * The method offers {@code al} and {@code ice} for {@code alice}, {@code cl} for {@code clay}, and {@code nope} for an empty login and a null login.
     * Two logins keep two buffers.
     * The post count is {@code 2}.
     * {@code alice} takes {@code alice}. {@code clay} takes {@code cl}.
     * A chunk for one login stays out of the other buffer.
     * The next take for {@code alice} is empty.
     * An empty login stores nothing.
     * The take for an empty login is empty.
     * The method does not open a window and does not run the paint runnable.
     *
     * @return The method returns nothing.
     */
    @Test
    void eachLoginKeepsItsOwnBuffer() {
        final AtomicInteger posts = new AtomicInteger();
        GraphThoughtLanes lanes = new GraphThoughtLanes(new GraphThoughtDrain.Poster() {
            /**
             * The method counts one post and does not run {@code task}.
             * The method leaves both login buffers alone.
             *
             * @param task The task is the paint the lanes asked to post.
             * @return The method returns nothing.
             */
            @Override
            void post(Runnable task) {
                posts.incrementAndGet();
            }
        });
        Runnable paint = new Runnable() {
            /**
             * The method returns at once.
             * The method does not read a login buffer.
             *
             * @return The method returns nothing.
             */
            @Override
            public void run() {
            }
        };
        lanes.offer("alice", "al", paint);
        lanes.offer("alice", "ice", paint);
        lanes.offer("clay", "cl", paint);
        lanes.offer("", "nope", paint);
        lanes.offer(null, "nope", paint);
        assertEquals(2, posts.get());
        assertEquals("alice", lanes.take("alice"));
        assertEquals("cl", lanes.take("clay"));
        assertEquals("", lanes.take("alice"));
        assertEquals("", lanes.take(""));
    }

    /**
     * The method builds a host that counts saves and layouts, a themed {@link ThinkStrip}, and a {@link ThinkStream}.
     * The method offers live chunks {@code alpha} and {@code beta} for cell {@code cell} and word {@code grok}.
     * A live block is inserted once and pinned on the strip.
     * The strip text contains both chunks and one {@code grok} banner.
     * The host does not store the log.
     * The host does not lay the picture out.
     * The method then offers {@code gamma} through the ordinary offer.
     * A later ordinary offer still stores the log.
     * The text contains {@code gamma}, the banner count stays {@code 1}, the save count is {@code 1}, and the layout count is above {@code 0}.
     * The method finishes the stream and offers live {@code delta}.
     * The next block opens its own banner.
     * The text contains {@code delta}, the banner count is {@code 2}, and the save count and the layout count stay where the ordinary offer left them.
     * The method does not open a window.
     *
     * @return The method returns nothing.
     */
    @Test
    void theLiveStripLeavesTheLogUntilTheBlockEnds() {
        final int[] saves = new int[1];
        final int[] layouts = new int[1];
        ThinkStrip.Host host = new ThinkStrip.Host() {
            /**
             * The method returns the height cap {@code 480}.
             * The method does not change the save count or the layout count.
             *
             * @return The method returns {@code 480}.
             */
            @Override
            public int maxHeight() {
                return 480;
            }

            /**
             * The method adds one to the layout count.
             * The method does not store the log.
             *
             * @return The method returns nothing.
             */
            @Override
            public void relayout() {
                layouts[0] = layouts[0] + 1;
            }

            /**
             * The method adds one to the save count.
             * The method does not keep {@code text}.
             *
             * @param text The text is the log the strip asked to store.
             * @return The method returns nothing.
             */
            @Override
            public void saveLog(String text) {
                saves[0] = saves[0] + 1;
            }

            /**
             * The method returns an empty log.
             * The method does not change the save count.
             *
             * @return The method returns an empty string.
             */
            @Override
            public String loadLog() {
                return "";
            }

            /**
             * The method ignores the closed flag and the height.
             * The method does not change the save count or the layout count.
             *
             * @param closed The closed flag is unused.
             * @param height The height is unused.
             * @return The method returns nothing.
             */
            @Override
            public void noteChrome(boolean closed, int height) {
            }

            /**
             * The method returns at once.
             * The method does not change the save count or the layout count.
             *
             * @return The method returns nothing.
             */
            @Override
            public void saveChrome() {
            }

            /**
             * The method returns at once.
             * The method does not change the save count or the layout count.
             *
             * @return The method returns nothing.
             */
            @Override
            public void cleared() {
            }

            /**
             * The method ignores the shut flag and the folded flag.
             * The method does not change the save count or the layout count.
             *
             * @param shut The shut flag is unused.
             * @param folded The folded flag is unused.
             * @return The method returns nothing.
             */
            @Override
            public void noteSeat(boolean shut, boolean folded) {
            }
        };
        SshClientTheme theme = new SshClientTheme(new SshClientProperties());
        ThinkStrip strip = new ThinkStrip(theme, new Font(Font.MONOSPACED, Font.PLAIN, 12), 12, true, 0, false,
                false, host);
        ThinkStream stream = new ThinkStream();
        stream.offerLive(strip, "cell", "grok", "alpha");
        stream.offerLive(strip, "cell", "grok", "beta");
        String text = strip.text();
        assertTrue(text.contains("alpha"));
        assertTrue(text.contains("beta"));
        assertEquals(1, banners(text, "grok"));
        assertEquals(0, saves[0]);
        assertEquals(0, layouts[0]);
        stream.offer(strip, "cell", "grok", "gamma");
        assertTrue(strip.text().contains("gamma"));
        assertEquals(1, banners(strip.text(), "grok"));
        assertEquals(1, saves[0]);
        assertTrue(layouts[0] > 0);
        int layoutsAfterOffer = layouts[0];
        stream.finish(strip);
        stream.offerLive(strip, "cell", "grok", "delta");
        assertTrue(strip.text().contains("delta"));
        assertEquals(2, banners(strip.text(), "grok"));
        assertEquals(1, saves[0]);
        assertEquals(layoutsAfterOffer, layouts[0]);
    }

    /**
     * The method counts banner lines for one word.
     * The method walks {@code text} one line at a time.
     * A line counts when it starts with a box-drawing mark, the word, and a space.
     * A line that does not start that way is left uncounted.
     * The method does not change {@code text}.
     *
     * @param text The text is the pane text.
     * @param word The word is the banner word.
     * @return The method returns the number of matching banner lines.
     */
    private static int banners(String text, String word) {
        String mark = "\u2500\u2500 " + word + " ";
        int count = 0;
        int at = 0;
        while (at < text.length()) {
            int nl = text.indexOf('\n', at);
            String line = nl < 0 ? text.substring(at) : text.substring(at, nl);
            if (line.startsWith(mark)) {
                count = count + 1;
            }
            if (nl < 0) {
                break;
            }
            at = nl + 1;
        }
        return count;
    }
}
/*****************************************************************************************
 * End of Class: GraphThoughtDrainTest.java 122026
 ****************************************************************************************/

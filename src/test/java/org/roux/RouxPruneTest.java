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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.roux.crypto.CryptoSink;
import org.roux.id.RouxIdGenerator;
import org.roux.model.DecodedFrame;
import org.roux.model.Role;
import org.roux.session.OpenResult;
import org.roux.session.RegionManifest;
import org.roux.spill.RegionPack;
import org.roux.tel.RouxCounters;

/**
 * The class checks a sweep that releases a spilled page no live span keeps.
 * The test does not open a socket and it does not boot the server.
 *
 * @author clayl (2026-11-22)
 */
class RouxPruneTest {

    private static final String USER = "clay";
    private static final long TIME = 1710000000000L;
    private static final int PAGE = 4096;
    private static final int TIGHT = 184;
    private static final int CAP = 120;
    private static final String INTERVAL = "prune interval below 1 minute";

    private final java.util.ArrayList<Path> dirs = new java.util.ArrayList<Path>();
    private final java.util.ArrayList<RouxEngine> engines = new java.util.ArrayList<RouxEngine>();

    /**
     * The class counts log records whose message is {@code prune interval below 1 minute}.
     * A record with a different message is left uncounted.
     */
    private static final class LogCatch extends AbstractAppender {

        private int count;

        /**
         * The constructor names the appender {@code roux-prune} and starts it able to receive events.
         * The constructor does not attach the appender to a logger.
         */
        private LogCatch() {
            super("roux-prune", null, null, true);
        }

        /**
         * The method counts the interval sentence.
         * A formatted message equal to {@code prune interval below 1 minute} adds one to the count.
         * Any other message is left uncounted.
         * The method does not change the log level.
         *
         * @param event The event is one log record.
         * @return The method returns nothing.
         */
        @Override
        public void append(LogEvent event) {
            if (INTERVAL.equals(event.getMessage().getFormattedMessage())) {
                count = count + 1;
            }
        }
    }

    /**
     * The method closes every engine the test opened and deletes the temporary directories.
     * The method shuts each engine down with force and then clears the engine list.
     * The method deletes each recorded directory and then clears that list.
     * An empty list deletes nothing.
     * The method does not open a socket.
     *
     * @return The method returns nothing.
     * @throws IOException The directory delete can fail.
     */
    @AfterEach
    void cleanup() throws IOException {
        for (int i = 0; i < engines.size(); i++) {
            engines.get(i).shutdown(true);
        }
        engines.clear();
        for (int i = 0; i < dirs.size(); i++) {
            deleteTree(dirs.get(i));
        }
        dirs.clear();
    }

    /**
     * The method checks a dead page and a page that still has one live frame.
     * The kept seat stores {@code one} and {@code two}, grows the hot page, stores {@code three}, edits sequence {@code 1} to {@code one-b}, and checkpoints.
     * {@link RouxEngine#sweepDead} returns {@code 0}. The released-page counter stays {@code 0}. Page {@code 0} still has the page magic. Sequence {@code 2} still reads {@code two}.
     * The dead seat stores {@code one}, grows, stores {@code two}, edits sequence {@code 1} to {@code one-b}, and checkpoints.
     * The sweep returns {@code 1}. The released-page counter is {@code 1}. The pack file keeps its length.
     * Page {@code 0} is zeros. Page {@code 1} still has the magic. Sequence {@code 1} reads {@code one-b} and sequence {@code 2} reads {@code two}.
     * The method does not shrink the pack file.
     *
     * @return The method returns nothing.
     * @throws IOException The pack read can fail.
     */
    @Test
    void p5_01_aDeadPageIsReleasedAndOneLiveFrameKeepsTheSlot() throws IOException {
        Seat kept = seat("p501keep", PAGE, 0);
        assertTrue(kept.engine.appendMessage(USER, Role.USER, TIME, 1, "one").isSuccess());
        assertTrue(kept.engine.appendMessage(USER, Role.USER, TIME, 1, "two").isSuccess());
        assertTrue(kept.engine.growHotPage(USER).isSuccess());
        assertTrue(kept.engine.appendMessage(USER, Role.USER, TIME, 1, "three").isSuccess());
        assertTrue(kept.engine.editMessage(USER, 1L, "one-b").isSuccess());
        kept.engine.checkpoint(USER);
        assertEquals(0, kept.engine.sweepDead(USER));
        assertEquals(0L, kept.counters.pagesReleased().get());
        assertTrue(magic(kept, 0));
        assertEquals("two", kept.engine.readMessage(USER, 2L).getText());

        Seat dead = seat("p501dead", PAGE, 0);
        assertTrue(dead.engine.appendMessage(USER, Role.USER, TIME, 1, "one").isSuccess());
        assertTrue(dead.engine.growHotPage(USER).isSuccess());
        assertTrue(dead.engine.appendMessage(USER, Role.USER, TIME, 1, "two").isSuccess());
        assertTrue(dead.engine.editMessage(USER, 1L, "one-b").isSuccess());
        dead.engine.checkpoint(USER);
        long length = Files.size(dead.pack.packFile(USER));
        assertEquals(1, dead.engine.sweepDead(USER));
        assertEquals(1L, dead.counters.pagesReleased().get());
        assertEquals(length, Files.size(dead.pack.packFile(USER)));
        assertTrue(cleared(dead, 0));
        assertTrue(magic(dead, 1));
        assertEquals("one-b", dead.engine.readMessage(USER, 1L).getText());
        assertEquals("two", dead.engine.readMessage(USER, 2L).getText());
    }

    /**
     * The method checks the hot page, a pin, and a region with no pack.
     * The seat stores {@code one}, grows, stores {@code two}, edits sequence {@code 1} to {@code one-b}, checkpoints, and pins page {@code 0}.
     * The sweep returns {@code 0} and page {@code 0} still has the magic.
     * After the unpin, the sweep returns {@code 1}, page {@code 0} is zeros, page {@code 1} still has the magic, and sequence {@code 2} reads {@code two}.
     * A spill-off region opens as new, stores {@code ram}, and the sweep returns {@code 0}.
     * That region has no pack file and the released-page counter stays {@code 0}.
     * The method does not release a pinned page.
     *
     * @return The method returns nothing.
     * @throws IOException The pack read can fail.
     */
    @Test
    void p5_02_hotStaysPinWaitsAndNoPackSkips() throws IOException {
        Seat seat = seat("p502", PAGE, 0);
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, "one").isSuccess());
        assertTrue(seat.engine.growHotPage(USER).isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, "two").isSuccess());
        assertTrue(seat.engine.editMessage(USER, 1L, "one-b").isSuccess());
        seat.engine.checkpoint(USER);
        seat.engine.pinPage(USER, 0);
        assertEquals(0, seat.engine.sweepDead(USER));
        assertTrue(magic(seat, 0));
        seat.engine.unpinPage(USER, 0);
        assertEquals(1, seat.engine.sweepDead(USER));
        assertTrue(cleared(seat, 0));
        assertTrue(magic(seat, 1));
        assertEquals("two", seat.engine.readMessage(USER, 2L).getText());

        Path dir = directory("p502ram");
        RouxProperties properties = new RouxProperties();
        properties.setDurability("commit");
        properties.setPageBytes(PAGE);
        properties.getSpill().setEnabled(false);
        properties.getSpill().setDir(dir.toString());
        RouxCounters counters = new RouxCounters();
        RegionPack pack = new RegionPack(properties);
        RouxEngine engine = new RouxEngine(properties, pack, counters, new CryptoSink(properties),
                new RouxIdGenerator());
        engines.add(engine);
        assertEquals(OpenResult.NEW, engine.openRegion(USER).getKind());
        assertTrue(engine.appendMessage(USER, Role.USER, TIME, 1, "ram").isSuccess());
        assertEquals(0, engine.sweepDead(USER));
        assertFalse(pack.packExists(USER));
        assertEquals(0L, counters.pagesReleased().get());
    }

    /**
     * The method checks a middle hole and a tail truncate.
     * The hole seat stores {@code a}, grows, stores {@code b}, grows, stores {@code c}, edits sequence {@code 2} to {@code b2}, and checkpoints.
     * The sweep returns {@code 1} and the pack file keeps its length.
     * Page {@code 0} and page {@code 2} keep the magic. Page {@code 1} is zeros.
     * The reads are {@code a}, {@code b2}, and {@code c}. The close succeeds and the manifest length is {@link RegionManifest#SIZE}.
     * The tail seat stores {@code a}, grows, stores {@code b}, and checkpoints. The pack is two pages long.
     * After the close, {@link RegionPack#releaseSlot} on slot {@code 1} leaves a file of one page. The manifest length stays {@link RegionManifest#SIZE}.
     * The method does not drop the live frames.
     *
     * @return The method returns nothing.
     * @throws IOException The pack read can fail.
     */
    @Test
    void p5_03_aTailTruncatesAndAMiddleSlotBecomesAHole() throws IOException {
        Seat hole = seat("p503hole", PAGE, 0);
        assertTrue(hole.engine.appendMessage(USER, Role.USER, TIME, 1, "a").isSuccess());
        assertTrue(hole.engine.growHotPage(USER).isSuccess());
        assertTrue(hole.engine.appendMessage(USER, Role.USER, TIME, 1, "b").isSuccess());
        assertTrue(hole.engine.growHotPage(USER).isSuccess());
        assertTrue(hole.engine.appendMessage(USER, Role.USER, TIME, 1, "c").isSuccess());
        assertTrue(hole.engine.editMessage(USER, 2L, "b2").isSuccess());
        hole.engine.checkpoint(USER);
        long length = Files.size(hole.pack.packFile(USER));
        assertEquals(1, hole.engine.sweepDead(USER));
        assertEquals(length, Files.size(hole.pack.packFile(USER)));
        assertTrue(magic(hole, 0));
        assertTrue(cleared(hole, 1));
        assertTrue(magic(hole, 2));
        assertEquals("a", hole.engine.readMessage(USER, 1L).getText());
        assertEquals("b2", hole.engine.readMessage(USER, 2L).getText());
        assertEquals("c", hole.engine.readMessage(USER, 3L).getText());
        assertTrue(hole.engine.persistClose(USER).isSuccess());
        assertEquals(RegionManifest.SIZE, Files.size(manifest(hole)));

        Seat tail = seat("p503tail", PAGE, 0);
        assertTrue(tail.engine.appendMessage(USER, Role.USER, TIME, 1, "a").isSuccess());
        assertTrue(tail.engine.growHotPage(USER).isSuccess());
        assertTrue(tail.engine.appendMessage(USER, Role.USER, TIME, 1, "b").isSuccess());
        tail.engine.checkpoint(USER);
        assertEquals(2L * PAGE, Files.size(tail.pack.packFile(USER)));
        assertTrue(tail.engine.persistClose(USER).isSuccess());
        assertEquals(RegionManifest.SIZE, Files.size(manifest(tail)));
        tail.pack.releaseSlot(USER, 1, true);
        assertEquals((long) PAGE, Files.size(tail.pack.packFile(USER)));
        assertEquals(RegionManifest.SIZE, Files.size(manifest(tail)));
    }

    /**
     * The method checks the interval and the sweep thread.
     * A fresh properties object reports interval {@code 20m} and {@code 20} minutes.
     * {@link DeadPagePrune#start} leaves the bean running, and {@link DeadPagePrune#stop} leaves it stopped.
     * Interval {@code 5m} reports {@code 5} minutes.
     * Interval {@code 0m} refuses to run. A second start logs {@code prune interval below 1 minute} once.
     * A disabled prune with interval {@code 20m} stays stopped and does not log again.
     * The method stops the bean and detaches the catcher.
     * The method does not sweep a page.
     *
     * @return The method returns nothing.
     */
    @Test
    void p5_04_theIntervalAndTheThread() {
        RouxProperties properties = new RouxProperties();
        assertEquals("20m", properties.getPrune().getInterval());
        assertEquals(20, properties.getPrune().minutes());
        RouxCounters counters = new RouxCounters();
        RegionPack pack = new RegionPack(properties);
        RouxEngine engine = new RouxEngine(properties, pack, counters, new CryptoSink(properties),
                new RouxIdGenerator());
        engines.add(engine);
        DeadPagePrune bean = new DeadPagePrune(engine, properties);
        LogCatch catcher = attach();
        try {
            bean.start();
            assertTrue(bean.isRunning());
            bean.stop();
            assertFalse(bean.isRunning());
            properties.getPrune().setInterval("5m");
            assertEquals(5, properties.getPrune().minutes());
            properties.getPrune().setInterval("0m");
            bean.start();
            assertFalse(bean.isRunning());
            bean.start();
            assertEquals(1, catcher.count);
            properties.getPrune().setEnabled(false);
            properties.getPrune().setInterval("20m");
            bean.start();
            assertFalse(bean.isRunning());
            assertEquals(1, catcher.count);
        } finally {
            bean.stop();
            detach(catcher);
        }
    }

    /**
     * The method checks that a stored span keeps the later page.
     * The method stores one body from {@link #spanText} on a tight page and reads a last page other than {@code 0}.
     * After the checkpoint, the sweep returns {@code 0} and the released-page counter stays {@code 0}.
     * Page {@code 0} and the last page both keep the magic. The read equals the stored body.
     * The method does not release either page.
     *
     * @return The method returns nothing.
     * @throws IOException The pack read can fail.
     */
    @Test
    void p5_05_aStoredSpanKeepsTheLaterPage() throws IOException {
        Seat seat = seat("p505", TIGHT, CAP);
        String text = spanText();
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, text).isSuccess());
        int last = seat.engine.lastPage(USER, 1L);
        assertTrue(last != 0);
        seat.engine.checkpoint(USER);
        assertEquals(0, seat.engine.sweepDead(USER));
        assertEquals(0L, seat.counters.pagesReleased().get());
        assertTrue(magic(seat, 0));
        assertTrue(magic(seat, last));
        DecodedFrame read = seat.engine.readMessage(USER, 1L);
        assertNotNull(read);
        assertEquals(text, read.getText());
    }

    /**
     * The method checks that a sweep before any retarget releases nothing.
     * The method stores {@code one}, grows, stores {@code two}, and checkpoints.
     * The sweep returns {@code 0}. The released-page counter stays {@code 0}.
     * The pack length and the pack bytes stay the same. The reads are still {@code one} and {@code two}.
     * The method does not edit a message.
     *
     * @return The method returns nothing.
     * @throws IOException The pack read can fail.
     */
    @Test
    void p5_06_beforeRetargetTheSweepIsEmpty() throws IOException {
        Seat seat = seat("p506", PAGE, 0);
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, "one").isSuccess());
        assertTrue(seat.engine.growHotPage(USER).isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, "two").isSuccess());
        seat.engine.checkpoint(USER);
        long length = Files.size(seat.pack.packFile(USER));
        byte[] before = Files.readAllBytes(seat.pack.packFile(USER));
        assertEquals(0, seat.engine.sweepDead(USER));
        assertEquals(0L, seat.counters.pagesReleased().get());
        assertEquals(length, Files.size(seat.pack.packFile(USER)));
        assertTrue(same(before, Files.readAllBytes(seat.pack.packFile(USER))));
        assertEquals("one", seat.engine.readMessage(USER, 1L).getText());
        assertEquals("two", seat.engine.readMessage(USER, 2L).getText());
    }

    /**
     * The method checks that a sweep before the checkpoint releases nothing.
     * The method stores {@code one}, grows, stores {@code two}, and edits sequence {@code 1} to {@code one-b}.
     * The sweep before the checkpoint returns {@code 0}. The released-page counter stays {@code 0}. Page {@code 0} still has the magic.
     * After the checkpoint, the sweep returns {@code 1}, page {@code 0} is zeros, and sequence {@code 1} reads {@code one-b}.
     * The method does not clear the page before the checkpoint.
     *
     * @return The method returns nothing.
     * @throws IOException The pack read can fail.
     */
    @Test
    void p5_07_aSweepBeforeTheCheckpointReleasesNothing() throws IOException {
        Seat seat = seat("p507", PAGE, 0);
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, "one").isSuccess());
        assertTrue(seat.engine.growHotPage(USER).isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, "two").isSuccess());
        assertTrue(seat.engine.editMessage(USER, 1L, "one-b").isSuccess());
        assertEquals(0, seat.engine.sweepDead(USER));
        assertEquals(0L, seat.counters.pagesReleased().get());
        assertTrue(magic(seat, 0));
        seat.engine.checkpoint(USER);
        assertEquals(1, seat.engine.sweepDead(USER));
        assertTrue(cleared(seat, 0));
        assertEquals("one-b", seat.engine.readMessage(USER, 1L).getText());
    }

    /**
     * The method checks that a region opened from a pack releases nothing.
     * The method stores {@code one}, grows, stores {@code two}, edits sequence {@code 1} to {@code one-b}, checkpoints, and closes.
     * A second engine opens the same directory as restored.
     * The sweep returns {@code 0}. Page {@code 0} still has the magic.
     * Sequence {@code 1} reads {@code one-b} and sequence {@code 2} reads {@code two}.
     * The method does not release the restored page.
     *
     * @return The method returns nothing.
     * @throws IOException The pack read can fail.
     */
    @Test
    void p5_08_aRestoredRegionReleasesNothing() throws IOException {
        Seat seat = seat("p508", PAGE, 0);
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, "one").isSuccess());
        assertTrue(seat.engine.growHotPage(USER).isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 1, "two").isSuccess());
        assertTrue(seat.engine.editMessage(USER, 1L, "one-b").isSuccess());
        seat.engine.checkpoint(USER);
        assertTrue(seat.engine.persistClose(USER).isSuccess());
        RouxEngine again = reopen(seat);
        assertEquals(OpenResult.RESTORED, again.openRegion(USER).getKind());
        assertEquals(0, again.sweepDead(USER));
        assertTrue(magic(seat, 0));
        assertEquals("one-b", again.readMessage(USER, 1L).getText());
        assertEquals("two", again.readMessage(USER, 2L).getText());
    }

    /**
     * The method builds a body that crosses one tight page.
     * The loop appends {@code a} eighty times.
     * The method does not encode the text.
     *
     * @return The text is the message body.
     */
    private static String spanText() {
        String text = "";
        for (int i = 0; i < 80; i++) {
            text = text + "a";
        }
        return text;
    }

    /**
     * The method opens a disk region.
     * The method creates a temporary directory and sets eight resident pages, durability {@code commit}, and the given page size.
     * A max frame above zero is stored. Zero leaves the page cap.
     * Spill is on, aligned to the page size, and persist and restore are on.
     * The region opens as {@link OpenResult#NEW}. The engine is recorded for cleanup.
     * The method does not append a message.
     *
     * @param name The name is the directory suffix.
     * @param pageBytes The page size is the slot length.
     * @param maxFrame The cap is the max frame, or 0 for the page cap.
     * @return The seat is the open engine.
     */
    private Seat seat(String name, int pageBytes, int maxFrame) {
        Path dir = directory(name);
        RouxProperties properties = new RouxProperties();
        properties.setResidentPages(8);
        properties.setDurability("commit");
        properties.setPageBytes(pageBytes);
        if (maxFrame > 0) {
            properties.setMaxFrameBytes(maxFrame);
        }
        properties.getSpill().setEnabled(true);
        properties.getSpill().setDir(dir.toString());
        properties.getSpill().setAlignBytes(pageBytes);
        properties.getSession().setPersist(true);
        properties.getSession().setRestore(true);
        RouxCounters counters = new RouxCounters();
        RegionPack pack = new RegionPack(properties);
        RouxEngine engine = new RouxEngine(properties, pack, counters, new CryptoSink(properties),
                new RouxIdGenerator());
        engines.add(engine);
        assertEquals(OpenResult.NEW, engine.openRegion(USER).getKind());
        return new Seat(engine, pack, counters, pageBytes);
    }

    /**
     * The method opens a second engine on the same directory.
     * The page size and the spill parent come from the seat. Spill, persist, and restore are on.
     * The engine is recorded for cleanup.
     * The method does not open the region.
     *
     * @param seat The seat holds the pack settings.
     * @return The engine is the second engine.
     */
    private RouxEngine reopen(Seat seat) {
        RouxProperties properties = new RouxProperties();
        properties.setResidentPages(8);
        properties.setDurability("commit");
        properties.setPageBytes(seat.pageBytes);
        properties.getSpill().setEnabled(true);
        properties.getSpill().setDir(seat.pack.packDir(USER).getParent().toString());
        properties.getSpill().setAlignBytes(seat.pageBytes);
        properties.getSession().setPersist(true);
        properties.getSession().setRestore(true);
        RouxEngine engine = new RouxEngine(properties, new RegionPack(properties), new RouxCounters(),
                new CryptoSink(properties), new RouxIdGenerator());
        engines.add(engine);
        return engine;
    }

    /**
     * The method creates a temporary spill directory.
     * The prefix is {@code roux-prune-} plus the suffix.
     * An {@link java.io.IOException} becomes {@link IllegalStateException}.
     * The directory is recorded for cleanup.
     * The method does not open a region.
     *
     * @param name The name is the directory suffix.
     * @return The directory is empty.
     */
    private Path directory(String name) {
        Path dir;
        try {
            dir = Files.createTempDirectory("roux-prune-" + name);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        dirs.add(dir);
        return dir;
    }

    /**
     * The method reports whether a slot still has the page magic.
     * The method reads the pack file and looks at four bytes at {@code pageId} times the page size.
     * A slot that runs past the file returns false.
     * The magic bytes are {@code R}, {@code O}, {@code U}, and {@code X}.
     * The method does not write the pack.
     *
     * @param seat The seat holds the pack.
     * @param pageId The page id is the slot.
     * @return The flag is true when the magic is present.
     * @throws IOException The read failed.
     */
    private static boolean magic(Seat seat, int pageId) throws IOException {
        byte[] raw = Files.readAllBytes(seat.pack.packFile(USER));
        int at = pageId * seat.pageBytes;
        if (at + 4 > raw.length) {
            return false;
        }
        return raw[at] == (byte) 'R'
                && raw[at + 1] == (byte) 'O'
                && raw[at + 2] == (byte) 'U'
                && raw[at + 3] == (byte) 'X';
    }

    /**
     * The method reports whether one slot is zeros.
     * The method reads the pack and checks every byte of the slot.
     * One non-zero byte returns false.
     * The method does not write the pack.
     *
     * @param seat The seat holds the pack.
     * @param pageId The page id is the slot.
     * @return The flag is true when the slot is zeros.
     * @throws IOException The read failed.
     */
    private static boolean cleared(Seat seat, int pageId) throws IOException {
        byte[] raw = Files.readAllBytes(seat.pack.packFile(USER));
        int at = pageId * seat.pageBytes;
        for (int i = 0; i < seat.pageBytes; i++) {
            if (raw[at + i] != 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * The method returns the manifest path.
     * The path is {@link RegionManifest#file} on the pack directory.
     * The method does not read the file.
     *
     * @param seat The seat holds the pack.
     * @return The path is {@code manifest.bin}.
     */
    private static Path manifest(Seat seat) {
        return RegionManifest.file(seat.pack.packDir(USER));
    }

    /**
     * The method compares two arrays.
     * A different length returns false. Each later byte is compared in order.
     * The method does not copy the arrays.
     *
     * @param left The left array is the earlier file.
     * @param right The right array is the later file.
     * @return The flag is true when the bytes match.
     */
    private static boolean same(byte[] left, byte[] right) {
        if (left.length != right.length) {
            return false;
        }
        for (int i = 0; i < left.length; i++) {
            if (left[i] != right[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * The method attaches a catcher to the prune logger.
     * The {@link DeadPagePrune} logger is set to {@link org.apache.logging.log4j.Level#ALL}.
     * The catcher is started and added.
     * The method does not log a line.
     *
     * @return The catcher is the attached appender.
     */
    private LogCatch attach() {
        org.apache.logging.log4j.core.Logger logger =
                (org.apache.logging.log4j.core.Logger) LogManager.getLogger(DeadPagePrune.class);
        Configurator.setLevel(logger.getName(), Level.ALL);
        LogCatch catcher = new LogCatch();
        catcher.start();
        logger.addAppender(catcher);
        return catcher;
    }

    /**
     * The method removes the catcher.
     * The appender is removed from the {@link DeadPagePrune} logger and then stopped.
     * The method does not change the logger level.
     *
     * @param catcher The catcher is the appender to remove.
     * @return The method returns nothing.
     */
    private void detach(LogCatch catcher) {
        org.apache.logging.log4j.core.Logger logger =
                (org.apache.logging.log4j.core.Logger) LogManager.getLogger(DeadPagePrune.class);
        logger.removeAppender(catcher);
        catcher.stop();
    }

    /**
     * The method deletes a temporary directory and the files inside it.
     * A null directory returns. A missing directory returns.
     * Children are deleted before the directory. {@link java.nio.file.Files#deleteIfExists} removes the directory.
     * The method does not open a socket.
     *
     * @param dir The directory is the spill root.
     * @return The method returns nothing.
     * @throws IOException A file delete can fail.
     */
    private static void deleteTree(Path dir) throws IOException {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        if (Files.isDirectory(dir)) {
            DirectoryStream<Path> stream = Files.newDirectoryStream(dir);
            try {
                for (Path child : stream) {
                    deleteTree(child);
                }
            } finally {
                stream.close();
            }
        }
        Files.deleteIfExists(dir);
    }

    /**
     * The class holds one engine, its pack, the counters, and the page size.
     * The class does not open a region.
     */
    private static final class Seat {
        private final RouxEngine engine;
        private final RegionPack pack;
        private final RouxCounters counters;
        private final int pageBytes;

        /**
         * The constructor stores the collaborators.
         * The four fields are assigned.
         * The constructor does not open a region.
         *
         * @param engine The engine is the open engine.
         * @param pack The pack is the region file.
         * @param counters The counters hold the released-page count.
         * @param pageBytes The page size is the slot length.
         */
        private Seat(RouxEngine engine, RegionPack pack, RouxCounters counters, int pageBytes) {
            this.engine = engine;
            this.pack = pack;
            this.counters = counters;
            this.pageBytes = pageBytes;
        }
    }
}
/*****************************************************************************************
 * End of Class: RouxPruneTest.java 112226
 ****************************************************************************************/

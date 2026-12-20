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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.jupiter.api.Test;
import org.roux.page.Page;
import org.roux.spill.RegionPack;

/**
 * The class checks the acknowledgement count.
 * A missing count and a count of 1 wait for one copy.
 * A count below 1 is refused before any byte is written.
 * A count above 1 is logged and the runtime count is 1.
 */
class RouxAckTest {

    private static final String CEILING = "only 1 copy is presently supported";
    private static final String FLOOR = "ack copies below 1";

    /**
     * The class stores one throwable message from the ack logger.
     * The count is the number of throwable events.
     * A log record with no throwable is left uncounted.
     */
    private static final class LogCatch extends AbstractAppender {

        private int count;
        private String message;

        /**
         * The constructor names the appender {@code roux-ack} and starts it able to receive events.
         * The constructor does not attach the appender to a logger.
         */
        private LogCatch() {
            super("roux-ack", null, null, true);
        }

        /**
         * The method stores the throwable message.
         * When the event carries a throwable, the method adds one to the count and keeps that throwable's message.
         * A record with no throwable is left uncounted.
         * The method does not change the log level.
         *
         * @param event The event is one log record.
         * @return The method returns nothing.
         */
        @Override
        public void append(LogEvent event) {
            Throwable thrown = event.getThrown();
            if (thrown != null) {
                count = count + 1;
                message = thrown.getMessage();
            }
        }
    }

    /**
     * The method checks a missing count and a count of 1.
     * The method attaches a catcher, builds a properties object with no count, and a second object whose count is {@code 1}.
     * Both {@link RouxProperties#ackCopies} calls return {@code 1}.
     * Neither call logs the ceiling message.
     * The catcher count stays {@code 0}.
     * The method detaches the catcher.
     * The method does not publish a page.
     *
     * @return The method returns nothing.
     */
    @Test
    void aMissingCountAndACountOfOneReturnOne() {
        LogCatch catcher = attach();
        try {
            RouxProperties missing = new RouxProperties();
            assertEquals(1, missing.ackCopies());
            RouxProperties one = new RouxProperties();
            one.getAck().setCopies(1);
            assertEquals(1, one.ackCopies());
            assertEquals(0, catcher.count);
        } finally {
            detach(catcher);
        }
    }

    /**
     * The method checks a count below 1.
     * A count of {@code 0} and a count of {@code -1} each throw {@link IllegalArgumentException} whose message is {@code ack copies below 1}.
     * The method then publishes a page whose count is {@code 0}.
     * The publish throws before pages.bin exists.
     * The thrown message is the same floor sentence, and {@code pages.bin} is not a regular file.
     * The method unmaps the page, closes the channel, and deletes the temporary directory.
     * The method does not write the page.
     *
     * @return The method returns nothing.
     * @throws IOException The method declares {@link IOException} because the temporary directory and the publish can throw that failure.
     */
    @Test
    void aCountBelowOneIsRefused() throws IOException {
        RouxProperties zero = new RouxProperties();
        zero.getAck().setCopies(0);
        IllegalArgumentException zeroEx = callAckCopies(zero);
        assertEquals(FLOOR, zeroEx.getMessage());
        RouxProperties negative = new RouxProperties();
        negative.getAck().setCopies(-1);
        IllegalArgumentException negativeEx = callAckCopies(negative);
        assertEquals(FLOOR, negativeEx.getMessage());
        Path dir = Files.createTempDirectory("roux-ack-floor");
        RouxProperties properties = new RouxProperties();
        properties.getSpill().setDir(dir.toString());
        properties.getAck().setCopies(0);
        RegionPack pack = new RegionPack(properties);
        Page page = new Page(0, properties.getPageBytes());
        try {
            IOException ex = callPublish(pack, page);
            assertEquals(FLOOR, ex.getMessage());
            assertFalse(Files.isRegularFile(pack.packFile("clay")));
        } finally {
            page.unmapRam();
            pack.closeChannel("clay");
            deleteTree(dir);
        }
    }

    /**
     * The method checks a count above 1.
     * The method sets the count to {@code 2}. The first {@link RouxProperties#ackCopies} returns {@code 1} and logs the ceiling once.
     * A second call returns {@code 1} and does not log again.
     * The catch logs the filed message once.
     * The message is {@code only 1 copy is presently supported}.
     * The publish still writes the used bytes.
     * The pack file starts with the bytes {@code R}, {@code O}, {@code U}, and {@code X}, and the file is at least as long as the used count.
     * The method detaches the catcher and deletes the temporary directory.
     * The method does not keep the runtime count at {@code 2}.
     *
     * @return The method returns nothing.
     * @throws IOException The method declares {@link IOException} because the publish and the file read can throw that failure.
     */
    @Test
    void aCountAboveOneIsLoggedAndTheRuntimeCountIsOne() throws IOException {
        LogCatch catcher = attach();
        Path dir = Files.createTempDirectory("roux-ack-ceiling");
        try {
            RouxProperties properties = new RouxProperties();
            properties.getAck().setCopies(2);
            assertEquals(1, properties.ackCopies());
            assertEquals(1, catcher.count);
            assertEquals(CEILING, catcher.message);
            assertEquals(1, properties.ackCopies());
            assertEquals(1, catcher.count);
            properties.getSpill().setDir(dir.toString());
            RegionPack pack = new RegionPack(properties);
            Page page = new Page(0, properties.getPageBytes());
            try {
                pack.publishPage("clay", page);
                assertRoux(pack.packFile("clay"), page.usedBytes());
            } finally {
                page.unmapRam();
                pack.closeChannel("clay");
            }
        } finally {
            detach(catcher);
            deleteTree(dir);
        }
    }

    /**
     * The method checks a count of 1.
     * The method publishes one page into a temporary spill directory.
     * publishPage returns with the used bytes in pages.bin.
     * The file exists, its size is at least the used count, and the first four bytes are {@code R}, {@code O}, {@code U}, and {@code X}.
     * The method unmaps the page, closes the channel, and deletes the directory.
     * The method does not log a ceiling message.
     *
     * @return The method returns nothing.
     * @throws IOException The method declares {@link IOException} because the publish and the file read can throw that failure.
     */
    @Test
    void aCountOfOnePublishesTheUsedBytes() throws IOException {
        Path dir = Files.createTempDirectory("roux-ack-one");
        RouxProperties properties = new RouxProperties();
        properties.getSpill().setDir(dir.toString());
        properties.getAck().setCopies(1);
        RegionPack pack = new RegionPack(properties);
        Page page = new Page(0, properties.getPageBytes());
        try {
            pack.publishPage("clay", page);
            assertRoux(pack.packFile("clay"), page.usedBytes());
        } finally {
            page.unmapRam();
            pack.closeChannel("clay");
            deleteTree(dir);
        }
    }

    /**
     * The method calls the resolver and returns the floor exception.
     * The method calls {@link RouxProperties#ackCopies}.
     * An {@link IllegalArgumentException} is returned.
     * A missing exception fails the row.
     * The failure is an {@link AssertionError} whose message is the floor sentence.
     * The method does not publish a page.
     *
     * @param properties The properties hold the stored count.
     * @return The exception is the refused count.
     */
    private IllegalArgumentException callAckCopies(RouxProperties properties) {
        try {
            properties.ackCopies();
        } catch (IllegalArgumentException ex) {
            return ex;
        }
        throw new AssertionError(FLOOR);
    }

    /**
     * The method publishes one page and returns the floor exception.
     * The method calls {@link RegionPack#publishPage} for user {@code clay}.
     * An {@link IOException} is returned.
     * A missing exception fails the row.
     * The failure is an {@link AssertionError} whose message is the floor sentence.
     * The method does not close the pack.
     *
     * @param pack The pack is the region file.
     * @param page The page is the hot page.
     * @return The exception is the refused publish.
     */
    private IOException callPublish(RegionPack pack, Page page) {
        try {
            pack.publishPage("clay", page);
        } catch (IOException ex) {
            return ex;
        }
        throw new AssertionError(FLOOR);
    }

    /**
     * The method attaches a catcher to the ack logger.
     * The method sets the {@link RouxProperties} logger to all levels, starts the catcher, and adds it.
     * The method does not publish a page.
     *
     * @return The catcher is the attached appender.
     */
    private LogCatch attach() {
        org.apache.logging.log4j.core.Logger logger =
                (org.apache.logging.log4j.core.Logger) LogManager.getLogger(RouxProperties.class);
        Configurator.setLevel(logger.getName(), Level.ALL);
        LogCatch catcher = new LogCatch();
        catcher.start();
        logger.addAppender(catcher);
        return catcher;
    }

    /**
     * The method removes the catcher.
     * The method removes the appender from the {@link RouxProperties} logger and stops the catcher.
     * The method does not change the log level.
     *
     * @param catcher The catcher is the appender to remove.
     * @return The method returns nothing.
     */
    private void detach(LogCatch catcher) {
        org.apache.logging.log4j.core.Logger logger =
                (org.apache.logging.log4j.core.Logger) LogManager.getLogger(RouxProperties.class);
        logger.removeAppender(catcher);
        catcher.stop();
    }

    /**
     * The method checks that {@code file} is a regular file and that its size is at least {@code used}.
     * The method reads the first four bytes and checks that they are {@code R}, {@code O}, {@code U}, and {@code X}.
     * The method closes the channel.
     * The method does not read a used-byte field past those four bytes.
     *
     * @param file The file is pages.bin.
     * @param used The used count is the minimum file size.
     * @return The method returns nothing.
     * @throws IOException The method declares {@link IOException} because opening and reading the file can throw that failure.
     */
    private void assertRoux(Path file, int used) throws IOException {
        assertTrue(Files.isRegularFile(file));
        assertTrue(Files.size(file) >= used);
        FileChannel channel = FileChannel.open(file, StandardOpenOption.READ);
        try {
            ByteBuffer buf = ByteBuffer.allocate(4);
            int n = channel.read(buf);
            assertEquals(4, n);
            buf.flip();
            assertEquals((byte) 'R', buf.get());
            assertEquals((byte) 'O', buf.get());
            assertEquals((byte) 'U', buf.get());
            assertEquals((byte) 'X', buf.get());
        } finally {
            channel.close();
        }
    }

    /**
     * The method deletes a temporary tree.
     * A path that is not a directory is left in place.
     * The method deletes each child file, deletes each child directory through the same method, and then deletes {@code dir}.
     * The method closes the directory stream.
     *
     * @param dir The directory is the tree to delete.
     * @return The method returns nothing.
     * @throws IOException The method declares {@link IOException} because a delete can throw that failure.
     */
    private void deleteTree(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return;
        }
        DirectoryStream<Path> stream = Files.newDirectoryStream(dir);
        try {
            for (Path path : stream) {
                if (Files.isDirectory(path)) {
                    deleteTree(path);
                } else {
                    Files.deleteIfExists(path);
                }
            }
        } finally {
            stream.close();
        }
        Files.deleteIfExists(dir);
    }
}
/*****************************************************************************************
 * End of Class: RouxAckTest.java 122026
 ****************************************************************************************/

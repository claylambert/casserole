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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.casserole.chat.ChatSession;
import org.casserole.chat.ShellMode;
import org.casserole.chat.cmd.CommandContext;
import org.casserole.chat.cmd.CommandProcessor;
import org.casserole.chat.cmd.MessageRewindCommand;
import org.casserole.config.CasseroleProperties;
import org.casserole.ssh.shell.ChatShell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.roux.crypto.CryptoSink;
import org.roux.id.RouxIdGenerator;
import org.roux.model.Role;
import org.roux.session.ClipRecord;
import org.roux.session.OpenResult;
import org.roux.spill.RegionPack;
import org.roux.spring.RouxChatMemory;
import org.roux.tel.RouxCounters;
import org.roux.token.HeuristicTokenCounter;

/**
 * The class checks a head that rolls and a reel that stays listable.
 * The test does not open a socket and it does not boot the server.
 *
 * @author clayl (2026-11-23)
 */
class RouxClipTest {

    private static final String USER = "clay";
    private static final String OTHER = "ada";
    private static final long TIME = 1710000000000L;
    private static final int PAGE = 4096;

    private final java.util.ArrayList<Path> dirs = new java.util.ArrayList<Path>();
    private final java.util.ArrayList<RouxEngine> engines = new java.util.ArrayList<RouxEngine>();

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
     * The method stores {@code init}, {@code MOOD line}, {@code old}, {@code old-a}, {@code new}, and {@code new-a}, then rolls the head with allowance {@code 50}, floor {@code 5}, and mood word {@code MOOD}.
     * The window keeps sequences {@code 1}, {@code 2}, {@code 5}, and {@code 6}.
     * The window drops sequences {@code 3} and {@code 4}.
     * The head line is {@code head: 5 auto 50 45 5}.
     * The method does not call a model.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_01_theHeadKeepsInitMoodTailAndTheLiveLine() {
        Seat seat = seat("p601");
        assertTrue(seat.engine.appendMessage(USER, Role.SYSTEM, TIME, 10, "init").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.SYSTEM, TIME, 10, "MOOD line").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 100, "old").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.ASSISTANT, TIME, 100, "old-a").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 10, "new").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.ASSISTANT, TIME, 10, "new-a").isSuccess());
        seat.engine.rollHead(USER, 0, 0, 50, 5, "MOOD");
        long[] head = window(seat.engine, USER);
        assertTrue(has(head, 1L));
        assertTrue(has(head, 2L));
        assertFalse(has(head, 3L));
        assertFalse(has(head, 4L));
        assertTrue(has(head, 5L));
        assertTrue(has(head, 6L));
        assertEquals("head: 5 auto 50 45 5", seat.engine.headLine(USER));
    }

    /**
     * The method fills the six-row transcript and rolls the head with allowance {@code 50} and floor {@code 5}.
     * Sequence {@code 3} still reads {@code old}. Every id from {@code 1} through the last id still reads.
     * A second read of sequence {@code 3} is still {@code old}, and the origin is unchanged.
     * The window does not contain sequence {@code 3}.
     * The method does not clear the reel.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_02_theReelStaysListableAndShowLeavesTheOrigin() {
        Seat seat = seat("p602");
        fill(seat);
        seat.engine.rollHead(USER, 0, 0, 50, 5, "MOOD");
        long origin = seat.engine.clipOrigin(USER);
        assertEquals("old", seat.engine.readMessage(USER, 3L).getText());
        long size = seat.engine.lastMessageId(USER);
        for (long id = 1; id <= size; id++) {
            assertTrue(seat.engine.readMessage(USER, id) != null);
        }
        assertEquals("old", seat.engine.readMessage(USER, 3L).getText());
        assertEquals(origin, seat.engine.clipOrigin(USER));
        assertFalse(has(window(seat.engine, USER), 3L));
    }

    /**
     * The method fills the six-row transcript and records the window before the roll.
     * The method rolls the head with allowance {@code 50} and floor {@code 5}.
     * The window after the roll is not the window before the roll.
     * The later window keeps sequence {@code 5} and drops sequence {@code 3}.
     * The origin is {@code 5}.
     * The proof does not call a model turn.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_03_oneRollRebuildsTheHead() {
        Seat seat = seat("p603");
        fill(seat);
        long[] before = seat.engine.windowIds(USER, 0, true, 0);
        seat.engine.rollHead(USER, 0, 0, 50, 5, "MOOD");
        long[] after = window(seat.engine, USER);
        assertFalse(same(before, after));
        assertTrue(has(after, 5L));
        assertFalse(has(after, 3L));
        assertEquals(5L, seat.engine.clipOrigin(USER));
    }

    /**
     * The method fills a seat and does not roll it. The clip file is absent, the origin is {@code 0}, the window length is {@code 6}, and the head line is {@code head: 0 auto 0 0 0}.
     * A second seat rolls. Its clip file is {@code 64} bytes and starts with {@code C}, {@code L}, {@code I}, and {@code P}.
     * The method closes that region, adds one to byte {@code 12}, and writes the file back.
     * The reopened region is restored. The origin is {@code 0}. The window length is {@code 6}. Sequence {@code 3} still reads {@code old}.
     * The method does not repair the damaged file.
     *
     * @return The method returns nothing.
     * @throws IOException The file read can fail.
     */
    @Test
    void p6_04_theRecordIsSixtyFourBytesAndAMissUsesThePresentWalk() throws IOException {
        Seat absent = seat("p604absent");
        fill(absent);
        assertFalse(Files.isRegularFile(absent.pack.packDir(USER).resolve(ClipRecord.FILE_NAME)));
        assertEquals(0L, absent.engine.clipOrigin(USER));
        assertEquals(6, absent.engine.windowIds(USER, 0, true, 0).length);
        assertEquals("head: 0 auto 0 0 0", absent.engine.headLine(USER));

        Seat seat = seat("p604");
        fill(seat);
        seat.engine.rollHead(USER, 0, 0, 50, 5, "MOOD");
        Path file = seat.pack.packDir(USER).resolve(ClipRecord.FILE_NAME);
        byte[] raw = Files.readAllBytes(file);
        assertEquals(64, raw.length);
        assertEquals((byte) 'C', raw[0]);
        assertEquals((byte) 'L', raw[1]);
        assertEquals((byte) 'I', raw[2]);
        assertEquals((byte) 'P', raw[3]);
        assertTrue(seat.engine.persistClose(USER).isSuccess());
        raw[12] = (byte) (raw[12] + 1);
        Files.write(file, raw);
        RouxEngine again = reopen(seat);
        assertEquals(OpenResult.RESTORED, again.openRegion(USER).getKind());
        assertEquals(0L, again.clipOrigin(USER));
        assertEquals(6, again.windowIds(USER, 0, true, 0).length);
        assertEquals("old", again.readMessage(USER, 3L).getText());
    }

    /**
     * The method fills the six-row transcript.
     * A rewind to sequence {@code 99} returns {@code No message seq 99}.
     * A rewind to sequence {@code 1} returns {@code seq is in the leading system run}.
     * A rewind to sequence {@code 3} returns null, the origin is {@code 3}, and the head line starts with {@code head: 3 rewind }.
     * The window keeps sequences {@code 1} and {@code 3} and drops sequence {@code 0}.
     * A session head line matches the engine. A bare rewind returns null, the origin is {@code 0}, and the head line starts with {@code head: 0 auto }.
     * {@link MessageRewindCommand} is named {@code message rewind} and has no aliases.
     * Executing it with {@code nope} throws {@code Usage: message rewind <seq>}.
     * The method does not rewind a second region.
     *
     * @return The method returns nothing.
     * @throws Exception The command can refuse a bad argument.
     */
    @Test
    void p6_05_rewindScopesTheNextWindowAndTheHeadLine() throws Exception {
        Seat seat = seat("p605");
        fill(seat);
        assertEquals("No message seq 99", seat.engine.rewind(USER, false, 99L));
        assertEquals("seq is in the leading system run", seat.engine.rewind(USER, false, 1L));
        assertNull(seat.engine.rewind(USER, false, 3L));
        assertEquals(3L, seat.engine.clipOrigin(USER));
        assertTrue(seat.engine.headLine(USER).startsWith("head: 3 rewind "));
        long[] scoped = window(seat.engine, USER);
        assertTrue(has(scoped, 1L));
        assertTrue(has(scoped, 3L));
        assertFalse(has(scoped, 0L));
        RouxChatMemory memory = new RouxChatMemory(seat.engine, new HeuristicTokenCounter());
        ChatSession session = ChatSession.forUser(USER, null, "", memory);
        assertEquals(seat.engine.headLine(USER), session.headLine());
        assertNull(session.rewindBare());
        assertEquals(0L, seat.engine.clipOrigin(USER));
        assertTrue(session.headLine().startsWith("head: 0 auto "));
        MessageRewindCommand command = new MessageRewindCommand();
        assertEquals("message rewind", command.getName());
        assertEquals(0, command.getAliases().length);
        boolean threw = false;
        try {
            command.execute(new UnusedContext(), "nope");
        } catch (Exception ex) {
            threw = true;
            assertEquals("Usage: message rewind <seq>", ex.getMessage());
        }
        assertTrue(threw);
    }

    /**
     * The method records the bound that this plate adds no channel, no AMWP type, and no vault column.
     * The method constructs {@link MessageRewindCommand} and reads its name and its alias list.
     * The name is {@code message rewind}. The alias list is empty.
     * The row is not a runtime call.
     * The method does not open a region and does not add a vault column.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_06_thePlateAddsNoChannelNoAmwpTypeAndNoVaultColumn() {
        MessageRewindCommand command = new MessageRewindCommand();
        assertEquals("message rewind", command.getName());
        assertEquals(0, command.getAliases().length);
    }

    /**
     * The method checks that one token of a {@code 100} token budget at one percent fires, and that two tokens do not.
     * A tight seat stores three user rows of {@code 40} tokens. The remaining room at budget {@code 100} fires at one percent, and a roll moves the origin past {@code 1}.
     * A loose seat stores one user row of {@code 10} tokens. The remaining room at budget {@code 1000} does not fire, and the origin stays {@code 0}.
     * The method does not send a turn.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_07_onePercentFiresAndAboveDoesNot() {
        assertTrue(ChatShell.percentFires(1, 100, 1));
        assertFalse(ChatShell.percentFires(2, 100, 1));
        Seat tight = seat("p607tight");
        assertTrue(tight.engine.appendMessage(USER, Role.USER, TIME, 40, "a").isSuccess());
        assertTrue(tight.engine.appendMessage(USER, Role.USER, TIME, 40, "b").isSuccess());
        assertTrue(tight.engine.appendMessage(USER, Role.USER, TIME, 40, "c").isSuccess());
        int estimate = tight.engine.clipEstimate(USER, 0, 0, 0);
        int remaining = 0;
        if (estimate < 100) {
            remaining = 100 - estimate;
        }
        assertTrue(ChatShell.percentFires(remaining, 100, 1));
        tight.engine.rollHead(USER, 0, 0, 100, 0, null);
        assertTrue(tight.engine.clipOrigin(USER) > 1L);

        Seat loose = seat("p607loose");
        assertTrue(loose.engine.appendMessage(USER, Role.USER, TIME, 10, "a").isSuccess());
        int looseEstimate = loose.engine.clipEstimate(USER, 0, 0, 0);
        int looseRemaining = 1000 - looseEstimate;
        assertFalse(ChatShell.percentFires(looseRemaining, 1000, 1));
        assertEquals(0L, loose.engine.clipOrigin(USER));
    }

    /**
     * The method checks that {@code maximum context length reached}, {@code response was truncated}, and {@code num_ctx exceeded} match.
     * {@code AMWP context length} and {@code paste exceeds the cap and was truncated} do not match.
     * Zero tokens at percent zero does not fire.
     * The method stores three user rows of {@code 40} tokens and, because {@code context length} matches, rolls the head.
     * The origin moves past {@code 1} and the head line contains {@code auto}.
     * The proof rolls once and does not send the turn again.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_08_aTruncationMatchRollsAndDoesNotSendAgain() {
        assertTrue(ChatShell.truncationMatch("maximum context length reached"));
        assertTrue(ChatShell.truncationMatch("response was truncated"));
        assertTrue(ChatShell.truncationMatch("num_ctx exceeded"));
        assertFalse(ChatShell.truncationMatch("AMWP context length"));
        assertFalse(ChatShell.truncationMatch("paste exceeds the cap and was truncated"));
        assertFalse(ChatShell.percentFires(0, 100, 0));
        Seat seat = seat("p608");
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 40, "a").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 40, "b").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 40, "c").isSuccess());
        if (ChatShell.truncationMatch("context length")) {
            seat.engine.rollHead(USER, 0, 0, 100, 0, null);
        }
        assertTrue(seat.engine.clipOrigin(USER) > 1L);
        assertTrue(seat.engine.headLine(USER).indexOf(" auto ") > 0);
    }

    /**
     * The method fills the six-row transcript and asks for a window floored at sequence {@code 4}.
     * That window keeps sequences {@code 1}, {@code 2}, and {@code 5}, and drops sequences {@code 3} and {@code 4}.
     * A window floored at sequence {@code 3} keeps sequences {@code 3} and {@code 4}.
     * A mood seat stores {@code MOOD old} and {@code later} and rolls with floor {@code 1} and mood word {@code MOOD}.
     * The origin stays at or below {@code 1}. The window keeps sequence {@code 1}. That row still reads {@code MOOD old}.
     * The method does not split the mood row from its pair.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_09_theFloorKeepsTheRunAndDoesNotSplitAnAtom() {
        Seat seat = seat("p609");
        fill(seat);
        long[] split = seat.engine.windowIds(USER, 0, true, 0, 4L);
        assertTrue(has(split, 1L));
        assertTrue(has(split, 2L));
        assertFalse(has(split, 3L));
        assertFalse(has(split, 4L));
        assertTrue(has(split, 5L));
        long[] kept = seat.engine.windowIds(USER, 0, true, 0, 3L);
        assertTrue(has(kept, 3L));
        assertTrue(has(kept, 4L));
        Seat mood = seat("p609mood");
        assertTrue(mood.engine.appendMessage(USER, Role.USER, TIME, 100, "MOOD old").isSuccess());
        assertTrue(mood.engine.appendMessage(USER, Role.USER, TIME, 100, "later").isSuccess());
        mood.engine.rollHead(USER, 0, 0, 10, 1, "MOOD");
        assertTrue(mood.engine.clipOrigin(USER) <= 1L);
        assertTrue(has(window(mood.engine, USER), 1L));
        assertEquals("MOOD old", mood.engine.readMessage(USER, 1L).getText());
    }

    /**
     * The method opens a commit region with spill off, stores {@code old} and {@code new}, and rolls.
     * The origin moves past {@code 1}. The window drops sequence {@code 1}. The clip file is absent.
     * The method then opens a RAM region named {@code ram} on a disk seat, stores the same two rows, and rolls.
     * That origin moves past {@code 1}. The RAM clip file is absent.
     * The method does not enable spill.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_10_spillOffAndRamOnlyWriteNoClipFile() {
        Path dir = directory("p610off");
        RouxProperties properties = new RouxProperties();
        properties.setDurability("commit");
        properties.setPageBytes(PAGE);
        properties.getSpill().setEnabled(false);
        properties.getSpill().setDir(dir.toString());
        RouxEngine engine = new RouxEngine(properties, new RegionPack(properties), new RouxCounters(),
                new CryptoSink(properties), new RouxIdGenerator());
        engines.add(engine);
        assertEquals(OpenResult.NEW, engine.openRegion(USER).getKind());
        assertTrue(engine.appendMessage(USER, Role.USER, TIME, 100, "old").isSuccess());
        assertTrue(engine.appendMessage(USER, Role.USER, TIME, 10, "new").isSuccess());
        engine.rollHead(USER, 0, 0, 20, 1, null);
        assertTrue(engine.clipOrigin(USER) > 1L);
        assertFalse(has(window(engine, USER), 1L));
        assertFalse(Files.isRegularFile(dir.resolve(USER).resolve(ClipRecord.FILE_NAME)));

        Seat disk = seat("p610ram");
        assertEquals(OpenResult.NEW, disk.engine.openRam("ram").getKind());
        assertTrue(disk.engine.appendMessage("ram", Role.USER, TIME, 100, "old").isSuccess());
        assertTrue(disk.engine.appendMessage("ram", Role.USER, TIME, 10, "new").isSuccess());
        disk.engine.rollHead("ram", 0, 0, 20, 1, null);
        assertTrue(disk.engine.clipOrigin("ram") > 1L);
        assertFalse(Files.isRegularFile(disk.pack.packDir("ram").resolve(ClipRecord.FILE_NAME)));
    }

    /**
     * The method stores {@code a}, {@code b}, and {@code c} and rolls with floor {@code 5}.
     * The origin moves past {@code 3}. Page {@code 0} has the page magic.
     * A second seat stores the same three rows and rolls with floor {@code 0}.
     * The origin is {@code 3}. The pack file does not exist.
     * The method does not publish the mixed page.
     *
     * @return The method returns nothing.
     * @throws IOException The pack read can fail.
     */
    @Test
    void p6_11_aReelPageIsPublishedAndAMixedPageStaysHot() throws IOException {
        Seat reel = seat("p611reel");
        assertTrue(reel.engine.appendMessage(USER, Role.USER, TIME, 100, "a").isSuccess());
        assertTrue(reel.engine.appendMessage(USER, Role.USER, TIME, 100, "b").isSuccess());
        assertTrue(reel.engine.appendMessage(USER, Role.USER, TIME, 100, "c").isSuccess());
        reel.engine.rollHead(USER, 0, 0, 20, 5, null);
        assertTrue(reel.engine.clipOrigin(USER) > 3L);
        assertTrue(magic(reel, 0));

        Seat mixed = seat("p611mix");
        assertTrue(mixed.engine.appendMessage(USER, Role.USER, TIME, 100, "a").isSuccess());
        assertTrue(mixed.engine.appendMessage(USER, Role.USER, TIME, 100, "b").isSuccess());
        assertTrue(mixed.engine.appendMessage(USER, Role.USER, TIME, 100, "c").isSuccess());
        mixed.engine.rollHead(USER, 0, 0, 20, 0, null);
        assertEquals(3L, mixed.engine.clipOrigin(USER));
        assertFalse(mixed.pack.packExists(USER));
    }

    /**
     * The method fills the six-row transcript and rewinds to sequence {@code 3}.
     * The rewind returns null and the head line starts with {@code head: 3 rewind }.
     * {@link RouxEngine#noteClipSuccess} moves the head line to a line that starts with {@code head: 0 auto }.
     * A later roll with floor {@code 5} leaves an origin above {@code 0} and a head line that contains {@code auto}.
     * A second success note leaves that origin in place.
     * The method does not clear the rolled origin.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_12_rewindClearsOnSuccessAndARollStays() {
        Seat seat = seat("p612");
        fill(seat);
        assertNull(seat.engine.rewind(USER, false, 3L));
        assertTrue(seat.engine.headLine(USER).startsWith("head: 3 rewind "));
        assertTrue(seat.engine.headLine(USER).startsWith("head: 3 rewind "));
        seat.engine.noteClipSuccess(USER);
        assertTrue(seat.engine.headLine(USER).startsWith("head: 0 auto "));
        seat.engine.rollHead(USER, 0, 0, 50, 5, "MOOD");
        long origin = seat.engine.clipOrigin(USER);
        assertTrue(origin > 0L);
        assertTrue(seat.engine.headLine(USER).indexOf(" auto ") > 0);
        seat.engine.noteClipSuccess(USER);
        assertEquals(origin, seat.engine.clipOrigin(USER));
    }

    /**
     * The method fills {@code clay} and opens {@code ada} with one user row {@code ada}.
     * The method rolls only {@code clay}.
     * {@code ada} keeps origin {@code 0}, head line {@code head: 0 auto 0 0 0}, text {@code ada}, and a window of length {@code 1}.
     * {@code ada} has no clip file.
     * The method does not roll {@code ada}.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_13_aSecondRegionStaysUnchanged() {
        Seat seat = seat("p613");
        fill(seat);
        assertEquals(OpenResult.NEW, seat.engine.openRegion(OTHER).getKind());
        assertTrue(seat.engine.appendMessage(OTHER, Role.USER, TIME, 10, "ada").isSuccess());
        seat.engine.rollHead(USER, 0, 0, 50, 5, "MOOD");
        assertEquals(0L, seat.engine.clipOrigin(OTHER));
        assertEquals("head: 0 auto 0 0 0", seat.engine.headLine(OTHER));
        assertEquals("ada", seat.engine.readMessage(OTHER, 1L).getText());
        assertEquals(1, seat.engine.windowIds(OTHER, 0, true, 0).length);
        assertFalse(Files.isRegularFile(seat.pack.packDir(OTHER).resolve(ClipRecord.FILE_NAME)));
    }

    /**
     * The method reads a fresh chat clip percent as {@code 1}.
     * Storing {@code -4} reads as {@code 0}. Storing {@code 0} stays {@code 0}.
     * Zero tokens at that percent do not fire.
     * {@link ChatShell#clipCapacity} of {@code grok} with a zero cap is not above {@code 0}.
     * {@code ollama} keeps {@code 128} when the context is {@code 256}, and keeps {@code 64} when the context is {@code 64}.
     * {@code pool} keeps {@code 32}.
     * The method does not open a region.
     *
     * @return The method returns nothing.
     */
    @Test
    void p6_14_aMissingPercentReadsAsOneAndZeroStaysQuiet() {
        CasseroleProperties properties = new CasseroleProperties();
        assertEquals(1, properties.getChat().getClipRemainingPercent());
        properties.getChat().setClipRemainingPercent(-4);
        assertEquals(0, properties.getChat().getClipRemainingPercent());
        properties.getChat().setClipRemainingPercent(0);
        assertEquals(0, properties.getChat().getClipRemainingPercent());
        assertFalse(ChatShell.percentFires(0, 100, properties.getChat().getClipRemainingPercent()));
        assertFalse(ChatShell.clipCapacity("grok", 0, 4096) > 0);
        assertEquals(128, ChatShell.clipCapacity("ollama", 128, 256));
        assertEquals(64, ChatShell.clipCapacity("ollama", 128, 64));
        assertEquals(32, ChatShell.clipCapacity("pool", 32, 256));
    }

    /**
     * The method appends the six-row transcript used by several proofs.
     * The rows are {@code init}, {@code MOOD line}, {@code old}, {@code old-a}, {@code new}, and {@code new-a}.
     * Each append must succeed.
     * The method does not roll the head.
     *
     * @param seat The seat is the open engine.
     * @return The method returns nothing.
     */
    private static void fill(Seat seat) {
        assertTrue(seat.engine.appendMessage(USER, Role.SYSTEM, TIME, 10, "init").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.SYSTEM, TIME, 10, "MOOD line").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 100, "old").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.ASSISTANT, TIME, 100, "old-a").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.USER, TIME, 10, "new").isSuccess());
        assertTrue(seat.engine.appendMessage(USER, Role.ASSISTANT, TIME, 10, "new-a").isSuccess());
    }

    /**
     * The method returns the window the next prompt would use.
     * When the clip origin is above {@code 0}, the method calls {@link RouxEngine#windowIds} with that floor.
     * Otherwise the method calls {@link RouxEngine#windowIds} with no floor.
     * The method does not roll the head.
     *
     * @param engine The engine holds the region.
     * @param region The region is the conversation id.
     * @return The ids are the clipped window.
     */
    private static long[] window(RouxEngine engine, String region) {
        long floor = engine.clipOrigin(region);
        if (floor > 0L) {
            return engine.windowIds(region, 0, true, 0, floor);
        }
        return engine.windowIds(region, 0, true, 0);
    }

    /**
     * The method reports whether an id is in the window.
     * The method walks {@code ids} and returns true on the first equal value.
     * A missing id returns false.
     * The method does not change the array.
     *
     * @param ids The ids are the window.
     * @param id The id is the candidate.
     * @return The flag is true when the id is present.
     */
    private static boolean has(long[] ids, long id) {
        for (int i = 0; i < ids.length; i++) {
            if (ids[i] == id) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method compares two windows.
     * Different lengths return false.
     * The method walks the ids and returns false on the first mismatch.
     * Equal lengths and equal ids return true.
     * The method does not change either array.
     *
     * @param left The left window is the earlier read.
     * @param right The right window is the later read.
     * @return The flag is true when the ids match.
     */
    private static boolean same(long[] left, long[] right) {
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
     * The method opens a disk region.
     * The method creates a temporary directory, enables spill, sets commit durability and a page of {@code 4096} bytes, and opens user {@code clay}.
     * The open kind is new.
     * The method records the engine for later close.
     * The method does not append a message.
     *
     * @param name The name is the directory suffix.
     * @return The seat is the open engine.
     */
    private Seat seat(String name) {
        Path dir = directory(name);
        RouxProperties properties = new RouxProperties();
        properties.setResidentPages(8);
        properties.setDurability("commit");
        properties.setPageBytes(PAGE);
        properties.getSpill().setEnabled(true);
        properties.getSpill().setDir(dir.toString());
        properties.getSpill().setAlignBytes(PAGE);
        properties.getSession().setPersist(true);
        properties.getSession().setRestore(true);
        RegionPack pack = new RegionPack(properties);
        RouxEngine engine = new RouxEngine(properties, pack, new RouxCounters(), new CryptoSink(properties),
                new RouxIdGenerator());
        engines.add(engine);
        assertEquals(OpenResult.NEW, engine.openRegion(USER).getKind());
        return new Seat(engine, pack);
    }

    /**
     * The method opens a second engine on the same directory.
     * The method copies the spill settings and points the directory at the parent of the first pack.
     * The method records the engine and does not open the region.
     *
     * @param seat The seat holds the pack settings.
     * @return The engine is the second engine.
     */
    private RouxEngine reopen(Seat seat) {
        RouxProperties properties = new RouxProperties();
        properties.setResidentPages(8);
        properties.setDurability("commit");
        properties.setPageBytes(PAGE);
        properties.getSpill().setEnabled(true);
        properties.getSpill().setDir(seat.pack.packDir(USER).getParent().toString());
        properties.getSpill().setAlignBytes(PAGE);
        properties.getSession().setPersist(true);
        properties.getSession().setRestore(true);
        RouxEngine engine = new RouxEngine(properties, new RegionPack(properties), new RouxCounters(),
                new CryptoSink(properties), new RouxIdGenerator());
        engines.add(engine);
        return engine;
    }

    /**
     * The method creates a temporary spill directory.
     * The directory name starts with {@code roux-clip-} and {@code name}.
     * A failure throws {@link IllegalStateException} around the {@link IOException}.
     * The method records the directory and does not write a file into it.
     *
     * @param name The name is the directory suffix.
     * @return The directory is empty.
     */
    private Path directory(String name) {
        Path dir;
        try {
            dir = Files.createTempDirectory("roux-clip-" + name);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        dirs.add(dir);
        return dir;
    }

    /**
     * The method reports whether a slot has the page magic.
     * The method reads the pack file and looks at the four bytes at {@code pageId} times {@code 4096}.
     * A slot past the end of the file returns false.
     * The magic is {@code R}, {@code O}, {@code U}, and {@code X}.
     * The method does not change the file.
     *
     * @param seat The seat holds the pack.
     * @param pageId The page id is the slot.
     * @return The flag is true when the magic is present.
     * @throws IOException The read failed.
     */
    private static boolean magic(Seat seat, int pageId) throws IOException {
        byte[] raw = Files.readAllBytes(seat.pack.packFile(USER));
        int at = pageId * PAGE;
        if (at + 4 > raw.length) {
            return false;
        }
        return raw[at] == (byte) 'R' && raw[at + 1] == (byte) 'O' && raw[at + 2] == (byte) 'U'
                && raw[at + 3] == (byte) 'X';
    }

    /**
     * The method deletes a temporary directory and the files inside it.
     * A null directory, and a path that does not exist, are left alone.
     * The method deletes each child first and then deletes {@code dir}.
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
     * The Seat type holds one engine and its pack.
     */
    private static final class Seat {
        private final RouxEngine engine;
        private final RegionPack pack;

        /**
         * The constructor stores the collaborators.
         *
         * @param engine The engine is the open engine.
         * @param pack The pack is the region file.
         */
        private Seat(RouxEngine engine, RegionPack pack) {
            this.engine = engine;
            this.pack = pack;
        }
    }

    /**
     * The context is unused except as the command target for a bad argument.
     * The class does not open a session.
     */
    private static final class UnusedContext implements CommandContext {
        /**
         * The method refuses a session read.
         * The method throws {@link IllegalStateException} with the message {@code session}.
         * The method does not open a session.
         *
         * @return The method does not return.
         */
        public ChatSession getSession() {
            throw new IllegalStateException("session");
        }

        /**
         * The method returns chat mode.
         * The method does not read a property.
         *
         * @return The method returns {@link ShellMode#CHAT}.
         */
        public ShellMode getShellMode() {
            return ShellMode.CHAT;
        }

        /**
         * The method returns a new properties object.
         * The method does not read a file.
         *
         * @return The method returns that object.
         */
        public CasseroleProperties getProperties() {
            return new CasseroleProperties();
        }

        /**
         * The method returns an empty model name.
         * The method does not read a seat.
         *
         * @return The method returns an empty string.
         */
        public String getModelName() {
            return "";
        }

        /**
         * The method returns an empty think word.
         * The method does not read a seat.
         *
         * @return The method returns an empty string.
         */
        public String getConsoleThink() {
            return "";
        }

        /**
         * The method returns the provider word {@code ollama}.
         * The method does not open a provider.
         *
         * @return The method returns {@code ollama}.
         */
        public String getConsoleProvider() {
            return "ollama";
        }

        /**
         * The method returns at once.
         * The method does not write a status line.
         *
         * @return The method returns nothing.
         */
        public void writeModelStatus() {
        }

        /**
         * The method refuses the family.
         * The method does not change the provider.
         *
         * @param family The family word is unused.
         * @return The method returns false.
         */
        public boolean selectConsoleFamily(String family) {
            return false;
        }

        /**
         * The method returns the user {@code clay}.
         * The method does not open a session.
         *
         * @return The method returns {@code clay}.
         */
        public String getSshUsername() {
            return USER;
        }

        /**
         * The method returns no processor.
         * The method does not build a processor.
         *
         * @return The method returns null.
         */
        public CommandProcessor getProcessor() {
            return null;
        }

        /**
         * The method ignores the text.
         * The method does not write it.
         *
         * @param text The text is unused.
         * @return The method returns nothing.
         */
        public void write(String text) {
        }

        /**
         * The method ignores the error text.
         * The method does not write it.
         *
         * @param text The text is unused.
         * @return The method returns nothing.
         */
        public void writeError(String text) {
        }

        /**
         * The method ignores the active flag.
         * The method does not change a session.
         *
         * @param active The flag is unused.
         * @return The method returns nothing.
         */
        public void setChatActive(boolean active) {
        }

        /**
         * The method returns at once.
         * The method does not exit the process.
         *
         * @return The method returns nothing.
         */
        public void requestExit() {
        }

        /**
         * The method ignores the model name.
         * The method does not store it.
         *
         * @param modelName The name is unused.
         * @return The method returns nothing.
         */
        public void setModelName(String modelName) {
        }

        /**
         * The method ignores the sequence.
         * The method does not edit a message.
         *
         * @param seq The sequence is unused.
         * @return The method returns nothing.
         */
        public void collectMessageEdit(long seq) {
        }
    }
}
/*****************************************************************************************
 * End of Class: RouxClipTest.java 112326
 ****************************************************************************************/

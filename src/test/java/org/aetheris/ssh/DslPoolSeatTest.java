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

package org.aetheris.ssh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;

import org.casserole.pool.PoolChat;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;

/**
 * The class checks the pool seat a graph load uses.
 * A boot of {@code dsl} or {@code dsl-deep} selects the DSL child.
 * Any other boot selects the canvas child.
 * The DSL body is the user text, with no role line and no system line.
 * The test does not open a pool connection.
 */
class DslPoolSeatTest {

    /**
     * The method builds the condition that a graph load names {@code dsl} or {@code dsl-deep}, and the condition that it does not.
     * The method calls {@link AmwpFacade#poolSeat} with {@code dsl}, {@code dsl-deep}, null, an empty word, and {@code canvas-boot}.
     * {@code dsl} and {@code dsl-deep} select {@link PoolChat.Seat#DSL}.
     * A null boot, an empty boot, and {@code canvas-boot} select {@link PoolChat.Seat#CANVAS}.
     * The method then builds a system message whose text is {@code porch} and a user message whose text is the graph brief.
     * The method calls {@link AmwpFacade#dslBody} on that list.
     * The body equals the user text, including the trailing newline.
     * The body does not start with {@code user} and a newline.
     * The body does not contain {@code porch}.
     * The method does not open a pool connection.
     *
     * @return The method returns nothing.
     */
    @Test
    void aDslBootUsesTheDslSeat() {
        assertEquals(PoolChat.Seat.DSL, AmwpFacade.poolSeat("dsl"));
        assertEquals(PoolChat.Seat.DSL, AmwpFacade.poolSeat("dsl-deep"));
        assertEquals(PoolChat.Seat.CANVAS, AmwpFacade.poolSeat(null));
        assertEquals(PoolChat.Seat.CANVAS, AmwpFacade.poolSeat(""));
        assertEquals(PoolChat.Seat.CANVAS, AmwpFacade.poolSeat("canvas-boot"));
        List<Message> messages = new ArrayList<Message>();
        messages.add(new SystemMessage("porch"));
        messages.add(new UserMessage("You maintain one graph\nintent-ask: 1\n"));
        String body = AmwpFacade.dslBody(messages);
        assertEquals("You maintain one graph\nintent-ask: 1\n", body);
        assertFalse(body.startsWith("user\n"));
        assertFalse(body.contains("porch"));
    }
}
/*****************************************************************************************
 * End of Class: DslPoolSeatTest.java 122026
 ****************************************************************************************/

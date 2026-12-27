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

package org.casserole.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * The class checks that the router passes the Ollama stop slot.
 * The test does not open a socket and does not open a window.
 *
 * @author clayl (2026-12-26)
 */
class OllamaSlotPassTest {

    /**
     * The method checks an Ollama target receives the same slot the caller passed.
     * The reply is {@code intent-pass: 1}. The call does not post.
     *
     * @throws Exception The method declares {@link Exception} because the router declares a checked failure.
     */
    @Test
    void theRouterPassesTheSlotToOllama() throws Exception {
        final GrokLlmService.HttpSlot[] seen = new GrokLlmService.HttpSlot[1];
        SpringAiOllamaLlmService ollama = new SpringAiOllamaLlmService(null, null, 0, "") {
            /**
             * The method stores the slot and returns a fixed reply.
             * The prompt is not posted.
             *
             * @param prompt The prompt is the assembled request.
             * @param model The model is the id after the slash.
             * @param think The think text is the level, the word true, or empty.
             * @param sink The sink would hear a thought. The value may be null.
             * @param slot The slot is the stop handle. The value may be null.
             * @return The return value is the fixed reply.
             */
            @Override
            public ChatResponse complete(Prompt prompt, String model, String think, GrokLlmService.DeltaSink sink,
                    GrokLlmService.HttpSlot slot) {
                seen[0] = slot;
                return SpringAiOllamaLlmService.replyOf("intent-pass: 1");
            }
        };
        LlmRouter router = new LlmRouter(ollama, new GrokLlmService(null), new LlamaCppLlmService(null));
        GrokLlmService.HttpSlot slot = new GrokLlmService.HttpSlot();
        ChatResponse response = router.complete("ollama/gemma4:e4b", new Prompt(new UserMessage("window")),
                new GrokCallOptions(), "true", slot, new GrokLlmService.DeltaSink() {
                    /**
                     * The method ignores one chunk. No chunk is sent.
                     *
                     * @param kind The kind is the chunk kind.
                     * @param text The text is the chunk.
                     */
                    @Override
                    public void delta(char kind, String text) {
                    }
                });
        assertSame(slot, seen[0]);
        assertEquals("intent-pass: 1", response.getResult().getOutput().getText());
    }
}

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

import org.junit.jupiter.api.Test;

/**
 * The class checks the graph prefix on the error notice.
 * The test does not open a socket and does not open a window.
 *
 * @author clayl (2026-12-27)
 */
class GraphBannerTest {

    /**
     * The method checks a graph failure line starts with {@code Graph Error:}.
     * An empty line becomes {@code Graph Error: execute failed}.
     * A line that already starts with that prefix stays one prefix.
     * The 404 line keeps the post after the prefix.
     */
    @Test
    void aGraphFailureNamesTheGraph() {
        assertEquals(
                "Graph Error: 404 Not Found from POST http://localhost:11434/api/chat",
                AetherisNotebookPanel.graphBanner(
                        "404 Not Found from POST http://localhost:11434/api/chat"));
        assertEquals("Graph Error: execute failed", AetherisNotebookPanel.graphBanner(null));
        assertEquals("Graph Error: execute failed", AetherisNotebookPanel.graphBanner("  "));
        assertEquals("Graph Error: already", AetherisNotebookPanel.graphBanner("Graph Error: already"));
        assertEquals("Graph Error: model missing", AetherisNotebookPanel.graphBanner(" model missing "));
    }
}

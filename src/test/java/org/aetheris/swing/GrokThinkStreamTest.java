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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.swing.JComboBox;

import org.junit.jupiter.api.Test;

/**
 * Thinking on for Grok sets the stream combo to true.
 * The test does not open a socket and does not open an Aetheris window.
 *
 * @author clayl (2026-12-17)
 */
class GrokThinkStreamTest {

    /**
     * The method builds a stream combo whose items are {@code false} and {@code true}, with {@code false} selected.
     * The method calls {@link AetherisNotebookPanel#armGrokStream} with thinking on and the family word {@code Grok}.
     * The call returns true.
     * Thinking on for Grok sets the combo to true.
     * The method does not open a socket and does not open an Aetheris window.
     *
     * @return The method returns nothing.
     */
    @Test
    void thinkingOnSetsTheStreamCombo() {
        JComboBox<String> stream = combo();
        assertTrue(AetherisNotebookPanel.armGrokStream(stream, true, "Grok"));
        assertEquals("true", stream.getSelectedItem());
    }

    /**
     * The method builds a stream combo whose items are {@code false} and {@code true}, with {@code false} selected.
     * The method calls {@link AetherisNotebookPanel#armGrokStream} with thinking off and the family word {@code Grok}.
     * The call returns false.
     * Thinking off for Grok leaves the combo on false.
     * The method does not open a socket and does not open an Aetheris window.
     *
     * @return The method returns nothing.
     */
    @Test
    void thinkingOffLeavesTheStreamCombo() {
        JComboBox<String> stream = combo();
        assertFalse(AetherisNotebookPanel.armGrokStream(stream, false, "Grok"));
        assertEquals("false", stream.getSelectedItem());
    }

    /**
     * The method builds a stream combo whose items are {@code false} and {@code true}, with {@code false} selected.
     * The method calls {@link AetherisNotebookPanel#armGrokStream} with thinking on and the family word {@code Pool}.
     * The call returns false.
     * Thinking on for Pool leaves the combo on false.
     * The method does not open a socket and does not open an Aetheris window.
     *
     * @return The method returns nothing.
     */
    @Test
    void anotherFamilyLeavesTheStreamCombo() {
        JComboBox<String> stream = combo();
        assertFalse(AetherisNotebookPanel.armGrokStream(stream, true, "Pool"));
        assertEquals("false", stream.getSelectedItem());
    }

    /**
     * The method passes a null combo, thinking on, and the family word {@code Grok}.
     * The method calls {@link AetherisNotebookPanel#armGrokStream}.
     * The call returns false.
     * The method does not open a socket and does not open an Aetheris window.
     * The method does not construct a combo.
     *
     * @return The method returns nothing.
     */
    @Test
    void aNullComboLeavesTheCall() {
        assertFalse(AetherisNotebookPanel.armGrokStream(null, true, "Grok"));
    }

    /**
     * The method builds a combo whose items are {@code false} and {@code true}.
     * The method selects {@code false}.
     * The method does not open a window.
     *
     * @return The method returns that combo.
     */
    private static JComboBox<String> combo() {
        JComboBox<String> stream = new JComboBox<String>(new String[] { "false", "true" });
        stream.setSelectedItem("false");
        return stream;
    }
}
/*****************************************************************************************
 * End of Class: GrokThinkStreamTest.java 122026
 ****************************************************************************************/

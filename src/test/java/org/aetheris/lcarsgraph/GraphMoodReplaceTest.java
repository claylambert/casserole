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

package org.aetheris.lcarsgraph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * A mood word that leaves the line leaves the graph and the inspector.
 * A pin does not keep that word.
 * A quiet switch on the same words disables the painted intent and keeps the pin.
 * An empty line leaves no mood intent.
 * A graph that still holds another intent is not mood-only.
 * A graph that holds only the new mood words is mood-only.
 */
// @aa-sdd L40 aetheris-plan-f-463.001.md FINESSE:f-463
class GraphMoodReplaceTest {

    @Test
    void aDepartedMoodWordLeavesTheGraphAndTheInspector() {
        GraphModel model = new GraphModel("conversation-1");
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        model.pin("warm");
        model.carry("warm", "card-1");
        model.addIntent("bird");
        model.relate("supports", "bird", "warm");
        model.seatMood(GraphModel.moodWords("quiet"), true, "quiet");
        assertFalse(model.hasIntent("warm"));
        assertFalse(model.hasIntent("hearth"));
        assertTrue(model.moodSpent("warm"));
        assertTrue(model.moodSpent("hearth"));
        assertTrue(model.hasIntent("quiet"));
        assertTrue(model.moodAim("quiet"));
        assertFalse(model.excluded("quiet"));
        assertTrue(model.hasIntent("bird"));
        assertFalse(model.moodOnly());
        assertTrue(model.intentCount() > 0);
        assertTrue(model.targets("bird", "supports").isEmpty());
        assertTrue(model.heldCarries().isEmpty());
        List<String> names = new GraphPane(model).inspector().names();
        assertFalse(names.contains("warm"));
        assertFalse(names.contains("hearth"));
        assertTrue(names.contains("quiet"));
        assertTrue(names.contains("bird"));
    }

    @Test
    void anEmptyMoodLineLeavesNoMoodIntent() {
        GraphModel model = new GraphModel("conversation-1");
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        model.pin("hearth");
        model.seatMood(GraphModel.moodWords(""), false, "");
        assertEquals(0, model.intentCount());
        assertFalse(model.hasIntent("warm"));
        assertFalse(model.hasIntent("hearth"));
        assertTrue(model.moodSpent("warm"));
        assertFalse(model.moodLive());
        assertTrue(new GraphPane(model).inspector().names().isEmpty());
    }

    @Test
    void aMoodOnlyGraphReplacesTheNodes() {
        GraphModel model = new GraphModel("conversation-1");
        model.seatMood(GraphModel.moodWords("warm"), true, "warm");
        model.seatMood(GraphModel.moodWords("quiet rain"), true, "quiet rain");
        assertFalse(model.hasIntent("warm"));
        assertTrue(model.hasIntent("quiet"));
        assertTrue(model.hasIntent("rain"));
        assertTrue(model.moodOnly());
    }

    @Test
    void aQuietSwitchOnTheSameWordsKeepsThePin() {
        GraphModel model = new GraphModel("conversation-1");
        model.seatMood(GraphModel.moodWords("warm hearth"), true, "warm hearth");
        model.pin("warm");
        model.seatMood(GraphModel.moodWords("warm hearth"), false, "warm hearth");
        assertTrue(model.hasIntent("warm"));
        assertTrue(model.hasIntent("hearth"));
        assertTrue(model.pinned("warm"));
        assertTrue(model.disabled("warm"));
        assertFalse(model.excluded("warm"));
        assertFalse(model.moodLive());
    }
}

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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * One model holds one conversation and keeps that graph off the other conversation.
 * The model holds meat, referents, edges, quiet, exclude, color, and pin.
 * It declares no cell, position, or coordinate method.
 * A fast door is a script. The proof does not call a model.
 * The proof does not open a window.
 *
 * @author clayl (2026-11-24)
 */
class GraphModelTest {

    /**
     * One model is built for conversation-1 and another for conversation-2.
     * The first model returns that same conversation object and returns itself.
     * Shelter added to the first model stays off the second.
     * The second conversation stays conversation-2.
     */
    @Test
    void m1OneInstanceHoldsOneConversation() {
        Object conversation = "conversation-1";
        GraphModel model = new GraphModel(conversation);
        GraphModel other = new GraphModel("conversation-2");

        assertSame(conversation, model.conversation());
        assertSame(model, model.model());
        model.addIntent("shelter");
        assertTrue(model.hasIntent("shelter"));
        assertFalse(other.hasIntent("shelter"));
        assertEquals("conversation-2", other.conversation());
    }

    /**
     * Shelter holds the meat word house, the referent home, a supports edge to itself, evidence on card-1, a quiet mark on house, an exclude, a color, and a pin.
     * The meat words are house and home. The referent of home is home-place.
     * The supports target is shelter. House is quiet. Shelter is excluded, colored #6B93FF, and pinned.
     * No declared method name contains cell, position, or coordinate.
     */
    @Test
    void m2TheModelHoldsTheGraphAndNoCellOrPosition() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.takeWords("shelter", "house");
        model.referent("home-place", "shelter", "house", "home");
        model.relate("supports", "shelter", "shelter");
        model.evidence("shelter", "card-1", "house");
        model.setQuiet("house", true);
        model.exclude("shelter");
        model.setColor("shelter", "#6B93FF");
        model.pin("shelter");

        assertEquals(List.of("house", "home"), model.meatWords("shelter"));
        assertEquals("home-place", model.referentOf("home"));
        assertEquals(List.of("shelter"), model.targets("shelter", "supports"));
        assertTrue(model.quiet("house"));
        assertTrue(model.excluded("shelter"));
        assertEquals("#6B93FF", model.color("shelter"));
        assertTrue(model.pinned("shelter"));
        for (Method method : GraphModel.class.getDeclaredMethods()) {
            String name = method.getName().toLowerCase();
            assertFalse(name.contains("cell"), name);
            assertFalse(name.contains("position"), name);
            assertFalse(name.contains("coordinate"), name);
        }
    }

    /**
     * Shelter is pinned. It holds the quiet meat word lane, evidence card-7, and a supports edge to place.
     * A drop of shelter is refused.
     * Shelter stays. The walk is lane, card-7, and place. Lane stays tethered to shelter.
     * The walk from place does not contain shelter.
     */
    @Test
    void m3APinnedDropIsRefused() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.takeWords("shelter", "lane");
        model.setQuiet("lane", true);
        model.evidence("shelter", "card-7", "lane");
        model.addIntent("place");
        model.relate("supports", "shelter", "place");
        assertTrue(model.pin("shelter"));

        assertFalse(model.drop("shelter"));
        assertTrue(model.hasIntent("shelter"));
        assertEquals(List.of("lane", "card-7", "place"), model.walk("shelter"));
        assertEquals("shelter", model.tether("lane"));
        assertFalse(model.walk("place").contains("shelter"));
    }

    /**
     * Shelter pulls against place.
     * The target from shelter is place.
     * The target from place is empty.
     */
    @Test
    void m4PullsAgainstHasNoReturnEdge() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.addIntent("place");
        model.relate("pulls against", "shelter", "place");

        assertEquals(List.of("place"), model.targets("shelter", "pulls against"));
        assertEquals(List.of(), model.targets("place", "pulls against"));
    }

    /**
     * A named person sits an organization.
     * Parent runs from a person to a person.
     * The block stays legal.
     */
    @Test
    void aPersonSitsAnOrganization() {
        GraphModel model = new GraphModel("talk");
        List<GraphTurn> turns = List.of(new GraphTurn("card-1", "turn-1", "bird"));
        String reply = "intent-pass: 1\n"
                + "act:\n"
                + "- [nathan rothschild] born stated\n"
                + "- [mayer rothschild] born stated\n"
                + "- [bank england] born stated\n"
                + "shift: none\n"
                + "relation:\n"
                + "- [nathan rothschild] sits [bank england]\n"
                + "- [mayer rothschild] parent [nathan rothschild]\n"
                + "cell:\n"
                + "- turn-1 [nathan rothschild]\n"
                + "- turn-1 [mayer rothschild]\n"
                + "- turn-1 [bank england]\n";
        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply, false));
        GraphDslDriver.apply(model, turns, turns, reply, null, false);
        assertEquals(List.of("bank england"), model.targets("nathan rothschild", "sits"));
        assertEquals(List.of("nathan rothschild"), model.targets("mayer rothschild", "parent"));
    }

    /**
     * Fast reads supports, refines, contains, and pulls against.
     * A sits line is dropped. The births stay.
     * The word parent stays in the aim when supports is the relation.
     * Deep still reads sits and parent.
     */
    @Test
    void aFastPathKeepsTheFourRelations() throws Exception {
        GraphModel model = new GraphModel("talk");
        List<GraphTurn> turns = List.of(new GraphTurn("card-1", "turn-1", "bird"));
        String person = "intent-pass: 1\n"
                + "act:\n"
                + "- [nathan rothschild] born stated\n"
                + "- [mayer rothschild] born stated\n"
                + "- [bank england] born stated\n"
                + "shift: none\n"
                + "relation:\n"
                + "- [nathan rothschild] sits [bank england]\n"
                + "- [mayer rothschild] parent [nathan rothschild]\n"
                + "cell:\n"
                + "- turn-1 [nathan rothschild]\n"
                + "- turn-1 [mayer rothschild]\n"
                + "- turn-1 [bank england]\n";
        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", person));
        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", person, true));
        GraphDslDriver.apply(model, turns, turns, person, null, true);
        assertEquals(3, model.intentCount());
        assertEquals(List.of(), model.targets("nathan rothschild", "sits"));
        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", person, false));

        String theme = "intent-pass: 1\n"
                + "act:\n"
                + "- [the parent] born stated\n"
                + "- child born stated\n"
                + "shift: none\n"
                + "relation:\n"
                + "- the parent supports child\n"
                + "cell:\n"
                + "- turn-1 [the parent]\n"
                + "- turn-1 child\n";
        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", theme, true));
        GraphDslDriver.apply(model, turns, turns, theme, null, true);
        assertEquals(List.of("child"), model.targets("the parent", "supports"));
        assertEquals(List.of(), model.targets("the", "parent"));

        GraphDoor door = new GraphDoor() {
            @Override
            public String ask(String brief) {
                return person;
            }
        };
        GraphModel fast = new GraphModel("fast");
        assertEquals(1, GraphDslDriver.grow(fast, turns, door, null, true));
        assertEquals(3, fast.intentCount());
        assertEquals(List.of(), fast.targets("nathan rothschild", "sits"));
        GraphModel deep = new GraphModel("deep");
        assertEquals(1, GraphDslDriver.grow(deep, turns, door, null, false));
        assertEquals(List.of("bank england"), deep.targets("nathan rothschild", "sits"));
        assertEquals(List.of("nathan rothschild"), deep.targets("mayer rothschild", "parent"));
    }

    /**
     * A relation written under meat still seats.
     * The birth lines beside it stay.
     */
    @Test
    void aRelationBulletUnderMeatStillSeats() {
        GraphModel model = new GraphModel("talk");
        List<GraphTurn> turns = List.of(new GraphTurn("card-1", "turn-1", "bird"));
        String reply = "intent-pass: 1\n"
                + "act:\n"
                + "- shelter born stated\n"
                + "- lane born stated\n"
                + "shift: none\n"
                + "meat:\n"
                + "- shelter supports lane\n"
                + "cell:\n"
                + "- turn-1 shelter\n"
                + "- turn-1 lane\n";
        assertNull(GraphDslDriver.fault(model, turns, turns, "fresh", reply, true));
        GraphDslDriver.apply(model, turns, turns, reply, null, true);
        assertEquals(List.of("lane"), model.targets("shelter", "supports"));
    }

    /**
     * Shelter is colored #6B93FF and pinned, then updated to the red barn.
     * The meat words become red and barn.
     * The color and the pin stay.
     */
    @Test
    void m5AnUpdateKeepsColorAndPin() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.setColor("shelter", "#6B93FF");
        model.pin("shelter");
        model.update("shelter", "the red barn");

        assertEquals(List.of("red", "barn"), model.meatWords("shelter"));
        assertEquals("#6B93FF", model.color("shelter"));
        assertTrue(model.pinned("shelter"));
    }

    /**
     * Shelter takes a line of glue and content words.
     * The meat words are Bird, house, lane, red, nice, and tangent. The words the and and are not nodes.
     * An update to Bird and it leaves only Bird. The word it binds to Bird and is not a node.
     * The word and stays off the graph.
     */
    @Test
    void m6GlueLeavesAndAMentionBindsFirst() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.takeWords("shelter", "the Bird and a house then lane red nice tangent");

        assertEquals(List.of("Bird", "house", "lane", "red", "nice", "tangent"), model.meatWords("shelter"));
        assertFalse(model.node("the"));
        assertFalse(model.node("and"));

        model.update("shelter", "Bird and it");
        assertEquals(List.of("Bird"), model.meatWords("shelter"));
        assertEquals("Bird", model.binding("it"));
        assertFalse(model.node("it"));
        assertFalse(model.node("and"));
    }

    /**
     * One referent named dwelling is seated on shelter for house, home, and place.
     * The intent count stays one.
     * Each surface word reports dwelling. The surfaces of dwelling are those three words.
     */
    @Test
    void m7OneReferentKeepsManySurfaceWords() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.referent("dwelling", "shelter", "house", "home", "place");

        assertEquals(1, model.intentCount());
        assertEquals("dwelling", model.referentOf("house"));
        assertEquals("dwelling", model.referentOf("home"));
        assertEquals("dwelling", model.referentOf("place"));
        assertEquals(List.of("house", "home", "place"), model.surfaces("dwelling"));
    }

    /**
     * Shelter contains place and path. Wing is present and is not a target of that relation.
     * The contains targets are place and path.
     * Wing stays. The intent count stays four.
     */
    @Test
    void m8ARelationKeepsTheNamedIntents() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.addIntent("place");
        model.addIntent("path");
        model.addIntent("wing");
        model.relate("contains", "shelter", "place", "path");

        assertEquals(List.of("place", "path"), model.targets("shelter", "contains"));
        assertTrue(model.hasIntent("wing"));
        assertEquals(4, model.intentCount());
    }

    /**
     * The word lane is linked to shelter and to place.
     * The word edges are shelter and place, in that order.
     */
    @Test
    void m9AWordKeepsOneEdgeToEachIntent() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.addIntent("place");
        model.linkWord("lane", "shelter", "place");

        assertEquals(List.of("shelter", "place"), model.wordEdges("lane"));
    }

    /**
     * Pin on shelter presses pin, and a second pin releases it.
     * Reject presses reject and quiets shelter, and a second reject releases both.
     * Split of house does not stay pressed and seats the referent house-referent.
     * Merge of house with home does not stay pressed and gives both words one referent.
     * Promote of home births the intent and does not stay pressed.
     */
    @Test
    void m10PinAndRejectStayPressed() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.referent("dwelling", "shelter", "house", "home");

        assertTrue(model.pin("shelter"));
        assertTrue(model.pressed("shelter", "pin"));
        assertFalse(model.pin("shelter"));
        assertFalse(model.pressed("shelter", "pin"));

        assertTrue(model.reject("shelter"));
        assertTrue(model.pressed("shelter", "reject"));
        assertTrue(model.quiet("shelter"));
        assertFalse(model.reject("shelter"));
        assertFalse(model.pressed("shelter", "reject"));
        assertFalse(model.quiet("shelter"));

        assertTrue(model.split("house"));
        assertFalse(model.pressed("house", "split"));
        assertEquals("house-referent", model.referentOf("house"));
        assertTrue(model.merge("house", "home"));
        assertFalse(model.pressed("house", "merge"));
        assertEquals(model.referentOf("house"), model.referentOf("home"));
        assertTrue(model.promote("home"));
        assertTrue(model.hasIntent("home"));
        assertFalse(model.pressed("home", "promote"));
    }

    /**
     * Exclude marks shelter excluded and not rejected. Include clears the exclude.
     * Reject marks shelter rejected and quiet, and not excluded.
     * Retire leaves the intent in place and leaves it quiet.
     */
    @Test
    void m11ExcludeIsNotReject() {
        GraphModel model = new GraphModel("conversation-1");
        model.addIntent("shelter");
        model.exclude("shelter");
        assertTrue(model.excluded("shelter"));
        assertFalse(model.rejected("shelter"));
        model.include("shelter");
        assertFalse(model.excluded("shelter"));

        model.reject("shelter");
        assertTrue(model.rejected("shelter"));
        assertTrue(model.quiet("shelter"));
        assertFalse(model.excluded("shelter"));

        model.retire("shelter");
        assertTrue(model.hasIntent("shelter"));
        assertTrue(model.quiet("shelter"));
    }
}
/*****************************************************************************************
 * End of Class: GraphModelTest.java 122026
 ****************************************************************************************/

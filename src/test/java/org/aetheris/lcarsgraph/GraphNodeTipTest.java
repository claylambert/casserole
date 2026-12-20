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
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;

import org.junit.jupiter.api.Test;

/**
 * A hover names the intent or the meat word.
 * The same name remains when the zoom has shrunk the letters.
 * Empty ground names ctrl-drag to move canvas.
 * That hint waits the control hover delay, shows, and then leaves.
 * The window stayed closed.
 *
 * @author clayl (2026-12-07)
 */
class GraphNodeTipTest {

    /**
     * House sits at the origin and bird sits at four hundred by two hundred. The zoom is one hundred.
     * The picture tip is the ground tip. A hover on house names house. A hover on bird names bird.
     * The ground between them and the ground far from house name the ground tip and return no node tip.
     * The zoom drops to twenty-five. House and bird keep those names. The far ground still has no node tip.
     * The test does not open a window.
     */
    @Test
    void aHoverNamesTheIntentAndTheMeatWord() throws Exception {
        GraphModel model = new GraphModel("node-tip");
        model.addIntent("house");
        model.takeWords("house", "bird");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.forceLayout().seat("house", 0, 0);
                pane.forceLayout().seat("bird", 400, 200);
                GraphPicture picture = pane.picture();
                picture.seatZoom(100);
                assertEquals(GraphPicture.GROUND_TIP, picture.getToolTipText());
                assertEquals(GraphPicture.intentTip("house", ""), tip(picture, picture.spotX("house"), picture.spotY("house")));
                assertEquals(GraphPicture.intentTip("house", ""), tip(picture, picture.spotX("house") + 40, picture.spotY("house") - 10));
                assertEquals("bird", tip(picture, picture.spotX("bird"), picture.spotY("bird")));
                int midX = (picture.spotX("house") + picture.spotX("bird")) / 2;
                int midY = (picture.spotY("house") + picture.spotY("bird")) / 2;
                assertEquals(GraphPicture.GROUND_TIP, picture.hoverWords(picture.screen(midX), picture.screen(midY)));
                assertNull(tip(picture, midX, midY));
                assertEquals(GraphPicture.GROUND_TIP, picture.hoverWords(picture.screen(picture.spotX("house") + 800), picture.screen(picture.spotY("house") + 800)));
                assertNull(tip(picture, picture.spotX("house") + 800, picture.spotY("house") + 800));
                picture.seatZoom(25);
                assertEquals(GraphPicture.intentTip("house", ""), tip(picture, picture.spotX("house"), picture.spotY("house")));
                assertEquals("bird", tip(picture, picture.spotX("bird"), picture.spotY("bird")));
                assertEquals(GraphPicture.GROUND_TIP, picture.getToolTipText());
                assertEquals(GraphPicture.GROUND_TIP, picture.hoverWords(picture.screen(picture.spotX("house") + 800), picture.screen(picture.spotY("house") + 800)));
                assertNull(tip(picture, picture.spotX("house") + 800, picture.spotY("house") + 800));
            }
        });
    }

    /**
     * House has evidence on card-1 and card-3 and a carry on card-2.
     * The turn roll names four turns. Turn 2 and turn 4 are marked carried.
     * A hover on house names turn 1, turn 2, and turn 3. A hover on bird names bird.
     * After house is excluded, the house tip names turn 2 and turn 4. Bird stays bird.
     * The test does not open a window.
     */
    @Test
    void theTurnsRowNamesTheCanvas() throws Exception {
        GraphModel model = new GraphModel("turns");
        model.addIntent("house");
        model.takeWords("house", "bird");
        model.evidence("house", "card-1", "roof");
        model.evidence("house", "card-3", "door");
        model.carry("house", "card-2");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                pane.hearTurns(new GraphPicture.TurnRoll() {
                    @Override
                    public List<GraphPicture.TurnRow> rows() {
                        List<GraphPicture.TurnRow> rows = new ArrayList<GraphPicture.TurnRow>();
                        rows.add(new GraphPicture.TurnRow("card-1", "Turn 1", false));
                        rows.add(new GraphPicture.TurnRow("card-2", "Turn 2", true));
                        rows.add(new GraphPicture.TurnRow("card-3", "Turn 3", false));
                        rows.add(new GraphPicture.TurnRow("card-4", "Turn 4", true));
                        return rows;
                    }
                });
                pane.forceLayout().seat("house", 0, 0);
                pane.forceLayout().seat("bird", 400, 200);
                GraphPicture picture = pane.picture();
                picture.seatZoom(100);
                assertEquals(
                        GraphPicture.intentTip("house", "Turn 1, Turn 2, Turn 3"),
                        tip(picture, picture.spotX("house"), picture.spotY("house")));
                assertEquals("bird", tip(picture, picture.spotX("bird"), picture.spotY("bird")));
                model.exclude("house");
                assertEquals(
                        GraphPicture.intentTip("house", "Turn 2, Turn 4"),
                        tip(picture, picture.spotX("house"), picture.spotY("house")));
                assertEquals("bird", tip(picture, picture.spotX("bird"), picture.spotY("bird")));
            }
        });
    }

    /**
     * The shared tip manager is enabled and the initial delay is five hundred fifty.
     * Empty ground shows nothing at the start and at four hundred milliseconds.
     * Five hundred fifty milliseconds shows the ground tip. A press hides it.
     * The tip stays down through one thousand one hundred forty-nine and shows at one thousand one hundred fifty.
     * It is still up at two thousand six hundred and down at two thousand six hundred fifty and at three thousand.
     * A point outside the picture, then a return, starts the wait again. The tip shows five hundred fifty later.
     * A disabled manager shows nothing.
     * A delay of thirty thousand shows nothing after the pointer returns, even at forty thousand.
     * The enabled flag and the delay are restored.
     * The test does not open a window.
     */
    @Test
    void theEmptyCanvasTipShowsAndLeaves() throws Exception {
        ToolTipManager tips = ToolTipManager.sharedInstance();
        boolean enabled = tips.isEnabled();
        int delayWas = tips.getInitialDelay();
        GraphModel model = new GraphModel("ground");
        final GraphPane pane = pane(model);
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                tips.setEnabled(true);
                tips.setInitialDelay(550);
                try {
                GraphPicture picture = pane.picture();
                picture.setSize(800, 600);
                int x = 400;
                int y = 300;
                picture.seatGround(x, y, 0L, true, false, true);
                assertNull(picture.groundShown());
                picture.seatGround(x, y, 400L, false, false, true);
                assertNull(picture.groundShown());
                picture.seatGround(x, y, 550L, false, false, true);
                assertEquals(GraphPicture.GROUND_TIP, picture.groundShown());
                picture.seatGround(x, y, 600L, false, true, true);
                assertNull(picture.groundShown());
                picture.seatGround(x, y, 600L, false, false, true);
                assertNull(picture.groundShown());
                picture.seatGround(x, y, 1149L, false, false, true);
                assertNull(picture.groundShown());
                picture.seatGround(x, y, 1150L, false, false, true);
                assertEquals(GraphPicture.GROUND_TIP, picture.groundShown());
                picture.seatGround(x, y, 2600L, false, false, true);
                assertEquals(GraphPicture.GROUND_TIP, picture.groundShown());
                picture.seatGround(x, y, 2650L, false, false, true);
                assertNull(picture.groundShown());
                picture.seatGround(x, y, 3000L, false, false, true);
                assertNull(picture.groundShown());
                picture.seatGround(-10, -10, 3100L, true, false, false);
                picture.seatGround(x, y, 3200L, true, false, true);
                assertNull(picture.groundShown());
                picture.seatGround(x, y, 3750L, false, false, true);
                assertEquals(GraphPicture.GROUND_TIP, picture.groundShown());
                tips.setEnabled(false);
                picture.seatGround(x, y, 3800L, false, false, true);
                assertNull(picture.groundShown());
                tips.setEnabled(true);
                tips.setInitialDelay(30000);
                picture.seatGround(-10, -10, 3900L, true, false, false);
                picture.seatGround(x, y, 4000L, true, false, true);
                picture.seatGround(x, y, 40000L, false, false, true);
                assertNull(picture.groundShown());
                } finally {
                    tips.setEnabled(enabled);
                    tips.setInitialDelay(delayWas);
                }
            }
        });
    }

    /**
     * The method asks for the tip at a layout point.
     * The pointer event is a move with no modifiers, mapped through the screen seat.
     *
     * @param picture The picture under the pointer.
     * @param layoutX The layout x.
     * @param layoutY The layout y.
     * @return The tip text, or null on empty ground.
     */
    private static String tip(GraphPicture picture, int layoutX, int layoutY) {
        MouseEvent event = new MouseEvent(
                picture,
                MouseEvent.MOUSE_MOVED,
                0L,
                0,
                picture.screen(layoutX),
                picture.screen(layoutY),
                0,
                false);
        return picture.getToolTipText(event);
    }

    /**
     * The method builds one graph pane on the event thread.
     *
     * @param model The graph the pane shows.
     * @return The pane.
     * @throws Exception The event thread failed.
     */
    private static GraphPane pane(final GraphModel model) throws Exception {
        final GraphPane[] held = new GraphPane[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                held[0] = new GraphPane(model);
            }
        });
        return held[0];
    }
}
/*****************************************************************************************
 * End of Class: GraphNodeTipTest.java 122026
 ****************************************************************************************/

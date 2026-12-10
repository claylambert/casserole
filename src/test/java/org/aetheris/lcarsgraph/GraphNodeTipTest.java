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

import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * A hover names the intent or the meat word.
 * The same name remains when the zoom has shrunk the letters.
 * Empty ground keeps the sentence The drop keeps the position.
 * The window stayed closed.
 *
 * @author clayl (2026-12-07)
 */
class GraphNodeTipTest {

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
                assertEquals("The drop keeps the position", picture.getToolTipText());
                assertEquals(GraphPicture.intentTip("house", ""), tip(picture, picture.spotX("house"), picture.spotY("house")));
                assertEquals(GraphPicture.intentTip("house", ""), tip(picture, picture.spotX("house") + 40, picture.spotY("house") - 10));
                assertEquals("bird", tip(picture, picture.spotX("bird"), picture.spotY("bird")));
                int midX = (picture.spotX("house") + picture.spotX("bird")) / 2;
                int midY = (picture.spotY("house") + picture.spotY("bird")) / 2;
                assertEquals("The drop keeps the position", tip(picture, midX, midY));
                assertEquals("The drop keeps the position", tip(picture, picture.spotX("house") + 800, picture.spotY("house") + 800));
                picture.seatZoom(25);
                assertEquals(GraphPicture.intentTip("house", ""), tip(picture, picture.spotX("house"), picture.spotY("house")));
                assertEquals("bird", tip(picture, picture.spotX("bird"), picture.spotY("bird")));
                assertEquals("The drop keeps the position", picture.getToolTipText());
                assertEquals("The drop keeps the position", tip(picture, picture.spotX("house") + 800, picture.spotY("house") + 800));
            }
        });
    }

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

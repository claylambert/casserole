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

import java.awt.BorderLayout;
import java.io.File;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.casserole.chat.ReasonSpinner;

/**
 * The graph is its own pane.
 * It opens on the force picture.
 * The bar ground keeps its hue.
 * Saturation and brightness are four fifths, then four fifths again.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1474 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
// @aa-sdd L40 aetheris-plan-f-308.001.md FINESSE:f-308
// @aa-sdd L40 aetheris-plan-f-309.001.md FINESSE:f-309
// @aa-sdd L40 aetheris-plan-f-311.001.md FINESSE:f-311
// @aa-sdd L40 aetheris-plan-f-313.001.md FINESSE:f-313
// @aa-sdd L40 aetheris-plan-f-320.001.md FINESSE:f-320
// @aa-sdd L40 aetheris-plan-f-321.001.md FINESSE:f-321
// @aa-sdd L40 aetheris-plan-f-331.001.md FINESSE:f-331
// @aa-sdd L40 aetheris-plan-f-333.001.md FINESSE:f-333
// @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
public final class GraphPane extends JPanel {

    public static final String LABEL = "INTENT SHAPE GRAPH";

    private final GraphModel model;
    private final LayeredLayout layered;
    private final ForceLayout force;
    private final RadialLayout radial;
    private final GraphPicture picture;
    private final GraphDivider divider;
    private final GraphInspector inspector;
    private final GraphStrip strip;
    private final JLabel pendingLabel;
    private final JLabel cautionLabel;
    private final JPanel north;
    private final ShareRow share;
    private final ReasonSpinner renderingSpin;
    private JComponent foot;
    private Runnable modelAsk;
    private Runnable reloadAsk;
    /** Opens the palette chooser. This is not the palette index saver. */
    private Runnable paletteOpenAsk;
    private Runnable sinkAsk;
    private Runnable fastAsk;
    private GraphPicture.TurnRoll turnRoll;
    private Runnable dividerAsk;
    private Consumer<String> userPick;
    private volatile boolean fast;
    private final Map<String, String> palette = new LinkedHashMap<>();
    private final List<String> allowed = new ArrayList<>();
    private final List<String> words = new ArrayList<>();
    private final LinkedHashSet<String> picks = new LinkedHashSet<>();
    private int page = 12;
    private String active = "force";
    private String filter = "WHOLE";
    private String selected;
    private volatile String focusId;
    private volatile String focusLayout;
    private volatile int focusWave;
    private String heldLayout = "force";
    private int heldPage = 12;
    private int typePoints = 20;
    private int forceX;
    private int forceY;
    private boolean nineOpened;
    private volatile boolean placing;
    private volatile int placeWave;
    private volatile int waveMode;
    private boolean placeCenters;
    private final Map<String, List<String[]>> heldSeats = new LinkedHashMap<String, List<String[]>>();
    /** One seat read is already posted. Layout does not enqueue another. */
    private volatile boolean seatsAsked;
    private List<String[]> walkSeats;
    /** The viewport to seat once the picture can hold it. Zoom is not this point. */
    private Point heldView;
    /** True while this pane is writing the viewport, so that write is not a user pan. */
    private boolean placingView;

    /**
     * The method builds the graph pane around one model.
     * The layout is a border.
     * The layered, force, and radial layouts are born empty.
     * The picture, the divider, and the inspector are born for this pane.
     * The pending row is hidden. The caution row is hidden.
     * The rendering spinner is named rendering and is not opaque.
     * The pane is opaque. The ground is {@code 0x0C0C0C}.
     * The north bar is opaque and takes the strip ground.
     * The mark sits above the user seat, on the east of that bar.
     * The strip sits in the center of the bar. The caution row sits on the south of the bar.
     * The bar is seated on the north. The share row is seated in the center.
     * A viewport change that this pane is not writing clears a waiting viewport.
     * A viewport resize seats a waiting viewport.
     * A call off the event thread places the active layout.
     * A call on the event thread does not place.
     * The strip is synced.
     * The page stays 12. The active layout stays force. The filter stays WHOLE.
     *
     * @param model The model is the conversation this pane draws.
     */
    public GraphPane(GraphModel model) {
        super(new BorderLayout());
        this.model = model;
        this.layered = new LayeredLayout();
        this.force = new ForceLayout();
        this.radial = new RadialLayout();
        this.picture = new GraphPicture(this);
        this.divider = new GraphDivider(this);
        this.inspector = new GraphInspector(this);
        this.pendingLabel = newPendingLabel();
        this.cautionLabel = newCautionLabel();
        this.strip = new GraphStrip(this);
        this.renderingSpin = new ReasonSpinner("rendering");
        this.renderingSpin.setOpaque(false);
        setOpaque(true);
        setBackground(new Color(0x0C0C0C));
        this.north = new JPanel(new BorderLayout());
        north.setOpaque(true);
        north.setBackground(GraphStrip.barGround());
        JPanel markSeat = new JPanel(new BorderLayout());
        markSeat.setOpaque(false);
        markSeat.add(new GraphMark(), BorderLayout.NORTH);
        // @aa-sdd L40 aetheris-plan-f-379.001.md FINESSE:f-379
        markSeat.add(strip.userSeat(), BorderLayout.SOUTH);
        north.add(strip, BorderLayout.CENTER);
        north.add(markSeat, BorderLayout.EAST);
        // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
        north.add(cautionLabel, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);
        this.share = new ShareRow();
        add(share, BorderLayout.CENTER);
        JViewport picturePort = canvasScroll().getViewport();
        picturePort.addChangeListener(new ChangeListener() {
            /**
             * The method clears a waiting viewport when the view moves.
             * A move this pane is writing keeps the wait.
             * A move with no waiting point does nothing.
             * The viewport position is not written here.
             *
             * @param e The event is the viewport change. The method does not read it.
             */
            @Override
            public void stateChanged(ChangeEvent e) {
                if (!placingView && heldView != null) {
                    heldView = null;
                }
            }
        });
        picturePort.addComponentListener(new ComponentAdapter() {
            /**
             * The method seats a waiting viewport after the viewport changes size.
             * A viewport that is not waiting returns inside that seat.
             * The new size is not stored on the pane.
             *
             * @param e The event is the resize. The method does not read it.
             */
            @Override
            public void componentResized(ComponentEvent e) {
                seatHeldView();
            }
        });
        // @aa-sdd L40 aetheris-plan-f-388.001.md FINESSE:f-388
        if (!EventQueue.isDispatchThread()) {
            placeActive();
        }
        strip.sync();
    }

    /**
     * The method returns the model this pane was built with.
     * The model is not copied.
     *
     * @return The return value is that model.
     */
    public GraphModel model() {
        return model;
    }

    /**
     * The method places the active layout.
     * It does that through the stored-seat place and does nothing else.
     * A layout that already holds every painted id is left as it stands.
     * The other layouts stay. The picture is not repainted.
     */
    void settle() {
        placeActive();
    }

    /**
     * The method keeps the opener for the MODEL control.
     * A null opener leaves the control quiet.
     *
     * @param ask The ask opens Model Config for the graph walk.
     */
    public void hearModel(Runnable ask) {
        modelAsk = ask;
    }

    /**
     * The method keeps the opener for the Load control.
     * A null opener leaves the control quiet.
     *
     * @param ask The ask clears this graph and infers the conversation again.
     */
    public void hearReload(Runnable ask) {
        reloadAsk = ask;
    }

    /**
     * The method keeps the reader for the REICHENBACH control.
     * A null reader leaves the allow list alone.
     * The reader fills the list from the selected cell window.
     * The click does not post.
     *
     * @param ask The ask reads the selected cell and fills the allow list.
     */
    // @aa-sdd L40 aetheris-plan-f-428.001.md FINESSE:f-428
    public void hearSink(Runnable ask) {
        sinkAsk = ask;
    }

    /**
     * The method keeps the pull-down that switches the connected user.
     * A null pick leaves the pull-down quiet.
     *
     * @param pick The pick focuses that connected user.
     */
    // @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
    public void hearUser(Consumer<String> pick) {
        userPick = pick;
    }

    /**
     * The method fills the user pull-down.
     * A call off the event thread waits for that thread.
     * A call on the event thread fills in line.
     * A repeated name is kept once.
     * A null selection clears the pull-down.
     * An empty selection clears the pull-down.
     *
     * @param names The names are the connected users.
     * @param selected The selected name is the focused user.
     */
    // @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
    public void showUsers(List<String> names, String selected) {
        final List<String> copy = distinctUsers(names);
        final String chosen = selected == null ? "" : selected;
        if (EventQueue.isDispatchThread()) {
            applyUsers(copy, chosen);
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            /**
             * The method fills the pull-down on the event thread.
             * The names and the chosen user were copied before the post.
             * The model is not changed.
             */
            @Override
            public void run() {
                applyUsers(copy, chosen);
            }
        });
    }

    /**
     * The method fills the pull-down on the calling thread.
     * A pane created off the event thread uses this fill.
     *
     * @param names The names are the connected users.
     * @param selected The selected name is the focused user.
     */
    // @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
    void applyUsers(List<String> names, String selected) {
        strip.showUsers(names, selected);
    }

    /**
     * The method returns the user pull-down the strip holds.
     * The names are not copied. The selection is not changed.
     *
     * @return The return value is that pull-down.
     */
    // @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
    public JComboBox<String> userCombo() {
        return strip.userCombo();
    }

    /**
     * The method tells the seated pick which user was chosen.
     * A missing pick returns.
     * A null name returns.
     * An empty name returns.
     * The choice is not a blocked act.
     *
     * @param name The name is the connected user.
     */
    // @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
    void pickUser(String name) {
        if (name == null || name.isEmpty()) {
            return;
        }
        Consumer<String> pick = userPick;
        if (pick == null) {
            return;
        }
        pick.accept(name);
    }

    /**
     * The method keeps one copy of each connected name.
     * A null list keeps nothing.
     * A null name is skipped.
     * An empty name is skipped.
     *
     * @param names The names are the connected users.
     * @return The return value is that copy.
     */
    // @aa-sdd L40 aetheris-plan-f-377.001.md FINESSE:f-377
    private static List<String> distinctUsers(List<String> names) {
        List<String> copy = new ArrayList<String>();
        if (names == null) {
            return copy;
        }
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            if (name == null || name.isEmpty() || copy.contains(name)) {
                continue;
            }
            copy.add(name);
        }
        return copy;
    }

    /**
     * The method reports whether this pane asks the light brief.
     * Off keeps the deep brief.
     *
     * @return The return value is true when the light brief is sent.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    public boolean fast() {
        return fast;
    }

    /**
     * The method keeps the saver for the Fast switch.
     * A null saver leaves the flag on the pane.
     *
     * @param ask The ask stores the flag for this user.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    public void hearFast(Runnable ask) {
        fastAsk = ask;
    }

    /**
     * The method keeps the reader for the canvas turns.
     * A null reader leaves the tip without turn names.
     *
     * @param roll The roll reads the canvas on each hover.
     */
    public void hearTurns(GraphPicture.TurnRoll roll) {
        turnRoll = roll;
    }

    /**
     * The method returns the canvas turns for the tip.
     * A missing reader returns an empty list.
     * A null list from the reader returns an empty list.
     *
     * @return The rows in canvas order.
     */
    List<GraphPicture.TurnRow> turnRows() {
        if (turnRoll == null) {
            return List.of();
        }
        List<GraphPicture.TurnRow> rows = turnRoll.rows();
        if (rows == null) {
            return List.of();
        }
        return rows;
    }

    /**
     * The method stores the Fast switch and tells the saver.
     * The call stays on the event thread. The walk is not started here.
     *
     * @param on The flag is true when the light brief is sent.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    void seatFast(boolean on) {
        fast = on;
        strip.showFast(on);
        if (fastAsk != null) {
            fastAsk.run();
        }
    }

    /**
     * The method shows a stored Fast flag.
     * The saver is not called.
     *
     * @param on The flag is true when the light brief is sent.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    public void showFast(boolean on) {
        fast = on;
        strip.showFast(on);
    }

    /**
     * The method keeps the saver for the palette index.
     * A null saver leaves the index on the picture.
     *
     * @param ask The ask stores the index for this user.
     */
    public void hearPalette(Runnable ask) {
        picture.hearPalette(ask);
    }

    /**
     * The method keeps the opener for the PALETTE control.
     * A null opener leaves the control quiet.
     * The opener is not the palette index saver.
     *
     * @param ask The ask opens the color chooser for this graph.
     */
    // @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
    public void hearPaletteOpen(Runnable ask) {
        paletteOpenAsk = ask;
    }

    /**
     * The method reports the palette size this picture uses.
     * The slots are not changed.
     *
     * @return The return value is from 1 through 100.
     */
    public int paletteSpan() {
        return picture.paletteSpan();
    }

    /**
     * The method returns the color stored on one palette slot.
     * The slot is not changed.
     *
     * @param index The index is the palette slot.
     * @return The return value is the hex color.
     */
    public String paletteInk(int index) {
        return picture.paletteInk(index);
    }

    /**
     * The method lists the palette slots an intent wears.
     * The order is the slot index.
     * A slot that no intent wears is absent.
     * A color that no slot holds is absent.
     *
     * @return The return value is those slot indexes.
     */
    // @aa-sdd L40 aetheris-plan-f-452.001.md FINESSE:f-452
    public List<Integer> wornPaletteSlots() {
        List<Integer> worn = new ArrayList<Integer>();
        int span = paletteSpan();
        List<String> ids = model.intentIds();
        for (int i = 0; i < span; i++) {
            String want = GraphPalette.normalize(paletteInk(i));
            if (want == null) {
                continue;
            }
            for (int n = 0; n < ids.size(); n++) {
                String id = ids.get(n);
                if (want.equals(GraphPalette.normalize(model.color(id)))) {
                    worn.add(Integer.valueOf(i));
                    break;
                }
            }
        }
        return worn;
    }

    /**
     * The method stores a color on one palette slot.
     * Each intent that wears the old color takes the new color.
     *
     * @param index The index is the palette slot.
     * @param hex The hex is the new color.
     */
    public void recolorPalette(int index, String hex) {
        picture.recolorPalette(index, hex);
    }

    /**
     * The method seats one user's palette overrides on this pane.
     * A missing file leaves the generated colors.
     * Loading sets slot ink. It does not walk the model.
     * An empty user leaves the slots and stores nothing.
     *
     * @param home The home is the {@code .casserole} directory.
     * @param user The user is the login that owns the overrides.
     */
    // @aa-sdd L40 aetheris-plan-f-448.001.md FINESSE:f-448
    public void bindPaletteUser(File home, String user) {
        picture.bindPaletteUser(home, user);
    }

    /**
     * The method selects every intent that wears one palette color.
     * A color bar calls this method.
     * The picture moves the canvas first.
     * The last of those intents sits at the center of the viewport.
     * The selection follows that move.
     * The electric blue stroke follows that set.
     * The palette window stays where it is.
     * A color with no intent leaves the selection and leaves the view.
     *
     * @param index The index is the palette slot.
     */
    // @aa-sdd L40 aetheris-plan-f-445.001.md FINESSE:f-445
    public void focusPalette(int index) {
        focusPalette(index, null);
    }

    /**
     * The method selects every intent that wears one palette color.
     * The picture moves the canvas first.
     * The last matching intent sits at the center of the viewport.
     * The palette window does not move that center.
     * The selection follows that move.
     * A color with no intent leaves the selection and leaves the view.
     *
     * @param index The index is the palette slot.
     * @param palette The palette is the open chooser. The window stays where it is.
     */
    // @aa-sdd L40 aetheris-plan-f-451.001.md FINESSE:f-451
    public void focusPalette(int index, Window palette) {
        String want = GraphPalette.normalize(paletteInk(index));
        List<String> matched = new ArrayList<String>();
        if (want != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (want.equals(GraphPalette.normalize(model.color(id)))) {
                    matched.add(id);
                }
            }
        }
        if (matched.isEmpty()) {
            return;
        }
        picture.centerPaletteStone(matched.get(matched.size() - 1));
        seatPaletteWearers(matched);
    }

    /**
     * The method seats every wearer after the canvas has moved.
     * The last intent is the selected node.
     * One repaint follows the whole set.
     *
     * @param matched The matched list is the intents that wear the bar.
     */
    private void seatPaletteWearers(List<String> matched) {
        picks.clear();
        String stone = null;
        for (int i = 0; i < matched.size(); i++) {
            String id = matched.get(i);
            picks.add(id);
            if (model.hasIntent(id)) {
                stone = id;
            }
        }
        selected = stone;
        syncWords();
        refreshPick();
    }

    /**
     * The method shows a stored palette index.
     * The saver is not called.
     *
     * @param at The index is the last color this user received. A negative index is unused.
     */
    public void showPalette(int at) {
        picture.showPalette(at);
    }

    /**
     * The method reports the last palette index this picture handed out.
     * -1 means no color has been handed out.
     *
     * @return The return value is the index, or -1.
     */
    public int paletteAt() {
        return picture.paletteAt();
    }

    /**
     * The method keeps the saver for the inspector divider.
     * A null saver leaves the share on the pane.
     *
     * @param ask The ask stores the share for this user.
     */
    // @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
    public void hearDivider(Runnable ask) {
        dividerAsk = ask;
    }

    /**
     * The method returns the picture share beside the inspector.
     * The share is per mille of the span.
     *
     * @return The return value is from 0 through 1000.
     */
    // @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
    public int dividerPerMille() {
        return divider.perMille();
    }

    /**
     * The method shows a stored divider share.
     * The saver is not called.
     *
     * @param perMille The share is from 0 through 1000.
     */
    // @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
    public void showDivider(int perMille) {
        divider.recall(perMille);
    }

    /**
     * The method tells the saver that the operator moved the divider.
     * A null saver leaves the share on the pane.
     */
    // @aa-sdd L40 aetheris-plan-f-367.001.md FINESSE:f-367
    void noteDivider() {
        if (dividerAsk != null) {
            dividerAsk.run();
        }
    }

    /**
     * The method shows the rendering spinner while a walk is in flight.
     * A call off the event thread posts itself and returns.
     *
     * @param on True shows the spinner. False hides it.
     */
    public void rendering(final boolean on) {
        if (!EventQueue.isDispatchThread()) {
            SwingUtilities.invokeLater(new Runnable() {
                /**
                 * The method shows or hides the rendering spinner on the event thread.
                 * The flag was captured before the post.
                 * The walk is not started here.
                 */
                @Override
                public void run() {
                    rendering(on);
                }
            });
            return;
        }
        if (on) {
            renderingSpin.startAt(System.currentTimeMillis());
        } else {
            renderingSpin.stopSpin();
        }
        if (renderingSpin.getParent() != null) {
            renderingSpin.getParent().revalidate();
            renderingSpin.getParent().repaint();
        }
        revalidate();
        repaint();
    }

    /**
     * The method returns the rendering spinner.
     * The host shows this spinner only while the graph tab is in front.
     * Another graph keeps its own spinner.
     * The host seats it to the right of the menu bar while the control bar is folded.
     * The host seats it on the lower button bar while the control bar is open.
     * The graph button bar does not hold it.
     *
     * @return The return value is that spinner.
     */
    public JComponent renderingCluster() {
        return renderingSpin;
    }

    /**
     * The method seats one band on the south of the graph pane.
     * The same band returns without a swap.
     * A visible band with no height is laid out when this pane has a height.
     * A null band clears the south.
     * A call off the event thread posts itself and returns.
     * A band built for a load is born on the event thread.
     * {@link #seatFoot} does that.
     *
     * @param band The band is the thinking pane, or null.
     */
    public void foot(final JComponent band) {
        if (!EventQueue.isDispatchThread()) {
            SwingUtilities.invokeLater(new Runnable() {
                /**
                 * The method seats the south band on the event thread.
                 * The band was captured before the post.
                 * A null band still clears the south on that thread.
                 */
                @Override
                public void run() {
                    foot(band);
                }
            });
            return;
        }
        if (band == foot) {
            // @aa-sdd L40 aetheris-plan-f-406.001.md FINESSE:f-406
            if (band != null && band.isVisible() && band.getHeight() < 1 && getHeight() > 0) {
                doLayout();
                repaint();
            }
            return;
        }
        if (foot != null) {
            remove(foot);
        }
        foot = band;
        if (band != null) {
            add(band, BorderLayout.SOUTH);
        }
        revalidate();
        repaint();
        // @aa-sdd L40 aetheris-plan-f-406.001.md FINESSE:f-406
        if (band != null && band.isVisible() && getHeight() > 0) {
            doLayout();
        }
    }

    /**
     * The method seats the band a load builds for the south of the graph.
     * The supplier runs on the event thread.
     * A call off the event thread posts that supplier and returns.
     * A null supplier clears the south.
     * A null band clears the south.
     * The same band returns without a swap.
     *
     * @param band The supplier builds the thinking pane, or returns null.
     */
    // @aa-sdd L40 aetheris-plan-f-403.001.md FINESSE:f-403
    public void seatFoot(final Supplier<JComponent> band) { // @aa-sdd PK-1515 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (!EventQueue.isDispatchThread()) {
            SwingUtilities.invokeLater(new Runnable() {
                /**
                 * The method seats the supplied band on the event thread.
                 * The supplier was captured before the post.
                 * The supplier runs inside that seat, on this thread.
                 */
                @Override
                public void run() {
                    seatFoot(band);
                }
            });
            return;
        }
        foot(band == null ? null : band.get());
    }

    /**
     * The method reports whether the rendering spinner is showing.
     * The spinner is not started and is not stopped.
     *
     * @return The return value is true when the spinner is visible.
     */
    boolean renderingOn() {
        return renderingSpin.isVisible();
    }

    /**
     * The method reports the width reserved for the word and the clock.
     * The width is the spinner's preferred width. The spinner is not resized.
     *
     * @return The return value is that width in pixels.
     */
    int renderingWide() {
        return renderingSpin.getPreferredSize().width;
    }

    /**
     * The method returns the band seated on the south.
     * A pane with no band returns null. The band is not removed.
     *
     * @return The return value is that band, or null.
     */
    JComponent footBand() {
        return foot;
    }

    /**
     * The method moves one node on the active layout.
     * An intent takes its meat words with it.
     *
     * @param id The id is an intent or a meat word.
     * @param dx The dx is the horizontal move.
     * @param dy The dy is the vertical move.
     */
    public void nudge(String id, int dx, int dy) {
        moveSeat(id, dx, dy);
        picture.repaint();
    }

    /**
     * The method moves one node on the active layout.
     * An intent takes its meat words with it.
     * The picture asks for its own plate.
     *
     * @param id The id is an intent or a meat word.
     * @param dx The dx is the horizontal move.
     * @param dy The dy is the vertical move.
     */
    // @aa-sdd L40 aetheris-plan-f-455.001.md FINESSE:f-455
    void moveSeat(String id, int dx, int dy) {
        if (id == null) {
            return;
        }
        nudgeOne(id, dx, dy);
        if (model.hasIntent(id)) {
            List<String> meat = model.meatWords(id);
            for (int i = 0; i < meat.size(); i++) {
                nudgeOne(meat.get(i), dx, dy);
            }
        }
    }

    /**
     * The method writes every painted id on the active layout.
     * Each intent and each meat word is seated at the point that layout already holds.
     * The desk then keeps that layout.
     * The coordinates are not moved. The other layouts stay.
     */
    public void keepSeats() {
        List<String> ids = paintedIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            seatOn(active, id, layoutX(id), layoutY(id));
        }
        GraphDesk.keep(this);
    }

    /**
     * The method clears the layered seats, then the force seats, then the radial seats.
     * It places the active layout again and repaints the picture.
     * The model stays. The page stays. The active name stays.
     */
    void recallCanvas() {
        layered.clearSeats();
        force.clearSeats();
        radial.clearSeats();
        runPlace();
        picture.repaint();
    }

    /**
     * The method keeps the seats the vault thread already read.
     * The picture thread applies this copy.
     * A null layout is ignored.
     *
     * @param layout The layout name is layered, force, or radial.
     * @param rows Each row is the painted id, the x, and the y.
     */
    void holdSeats(String layout, List<String[]> rows) {
        if (layout == null) {
            return;
        }
        List<String[]> copy = new ArrayList<String[]>();
        if (rows != null) {
            for (int i = 0; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row == null || row.length < 3) {
                    continue;
                }
                copy.add(new String[] {row[0], row[1], row[2]});
            }
        }
        heldSeats.put(layout, copy);
    }

    /**
     * The method returns the seats already held for one layout.
     * The picture thread reads this copy.
     * A missing layout returns an empty list.
     *
     * @param layout The layout name is layered, force, or radial.
     * @return Each row is the painted id, the x, and the y.
     */
    List<String[]> heldSeats(String layout) {
        List<String[]> rows = heldSeats.get(layout);
        if (rows == null) {
            return new ArrayList<String[]>();
        }
        return rows;
    }

    /**
     * The method reports whether this layout's seats were read.
     * A null layout is not a read.
     * The held rows are not copied and are not changed.
     *
     * @param layout The layout name is layered, force, or radial.
     * @return The return value is true when a read has landed.
     */
    boolean knowsSeats(String layout) {
        return layout != null && heldSeats.containsKey(layout);
    }

    /**
     * The method reports that a seat read is already posted.
     * The flag is not changed. A read is not posted here.
     *
     * @return The return value is true while that read has not landed.
     */
    boolean seatsAsked() {
        return seatsAsked;
    }

    /**
     * The method marks the posted seat read.
     * The flag takes the given value. A read is not posted here.
     *
     * @param on True while the read is in flight.
     */
    void markSeatsAsked(boolean on) {
        seatsAsked = on;
    }

    /**
     * The method holds one layout and places the active layout.
     * The picture lane calls this method. An empty list still counts as read.
     *
     * @param layout The layout name is layered, force, or radial.
     * @param rows Each row is the painted id, the x, and the y.
     */
    void landSeats(String layout, List<String[]> rows) {
        holdSeats(layout, rows);
        if (layout != null && layout.equals(active)) {
            runPlace();
        }
    }

    /**
     * The method places one frozen generation.
     * The picture thread calls this method.
     * The live model stays unread.
     * Seats already held stay. A missing id takes a fresh place.
     *
     * @param frozen The snapshot the model thread handed over.
     */
    void landPicture(GraphModel frozen) {
        if (knowsSeats(active)) {
            applySeats(heldSeats(active));
        }
        GraphModel source = frozen == null ? model : frozen;
        if (coveredModel(source)) {
            return;
        }
        List<String[]> prior = seatedNow();
        placeFresh(source);
        applySeats(prior);
    }

    /**
     * The method places one landed turn while a walk is in flight.
     * The picture thread calls this method.
     * A new id takes a fresh place.
     * A node moves when the correct place changed.
     * A node that still fits stays, including a seat the operator moved.
     * An empty generation clears the active seats.
     *
     * @param frozen The snapshot the model thread handed over.
     */
    // @aa-sdd L40 aetheris-plan-f-348.001.md FINESSE:f-348
    void landWalk(GraphModel frozen) {
        GraphModel source = frozen == null ? model : frozen;
        if (source == null || source.intentIds().isEmpty()) {
            clearActive();
            walkSeats = new ArrayList<String[]>();
            return;
        }
        List<String[]> prior = copySeats(seatedNow());
        boolean baseline = walkSeats != null;
        List<String[]> canon = walkSeats;
        placeFresh(source);
        List<String[]> fresh = copySeats(seatedNow());
        List<String> move = new ArrayList<String>();
        for (int i = 0; i < fresh.size(); i++) {
            String[] row = fresh.get(i);
            if (row == null || row.length < 3 || row[0] == null) {
                continue;
            }
            if (findSeat(prior, row[0]) == null) {
                move.add(row[0]);
                continue;
            }
            if (!baseline) {
                continue;
            }
            int[] old = findSeat(canon, row[0]);
            int fx = parseSeat(row[1]);
            int fy = parseSeat(row[2]);
            if (old == null || old[0] != fx || old[1] != fy) {
                move.add(row[0]);
            }
        }
        for (int i = 0; i < move.size(); i++) {
            String id = move.get(i);
            if (!source.hasIntent(id)) {
                continue;
            }
            List<String> words = source.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                if (!move.contains(words.get(w))) {
                    move.add(words.get(w));
                }
            }
        }
        List<String[]> chosen = new ArrayList<String[]>();
        for (int i = 0; i < fresh.size(); i++) {
            String[] row = fresh.get(i);
            if (row == null || row.length < 3 || row[0] == null) {
                continue;
            }
            if (move.contains(row[0])) {
                chosen.add(keptMeat(source, prior, fresh, move, row));
                continue;
            }
            int[] was = findSeat(prior, row[0]);
            if (was == null) {
                chosen.add(row);
                continue;
            }
            chosen.add(new String[] {row[0], Integer.toString(was[0]), Integer.toString(was[1])});
        }
        clearActive();
        applySeats(chosen);
        separateOverlaps(source, prior, fresh);
        walkSeats = fresh;
    }

    /**
     * The method forgets the correct places from the walk.
     * A loaded picture calls this method.
     * The next walk keeps the seats already held.
     */
    // @aa-sdd L40 aetheris-plan-f-348.001.md FINESSE:f-348
    void forgetWalk() {
        walkSeats = null;
    }

    /**
     * The method reports whether the active layout already holds one model.
     * A null model returns false.
     * A model with no intents returns false.
     * Each intent must already be seated, and each of its meat words must already be seated.
     * The first miss returns false. The seats are not written.
     *
     * @param source The source is the model to test. Null is not the live model.
     * @return The return value is true when every intent and every meat word is seated.
     */
    private boolean coveredModel(GraphModel source) {
        if (source == null) {
            return false;
        }
        List<String> ids = source.intentIds();
        if (ids.isEmpty()) {
            return false;
        }
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (!placedOn(active, id)) {
                return false;
            }
            List<String> meat = source.meatWords(id);
            for (int w = 0; w < meat.size(); w++) {
                if (!placedOn(active, meat.get(w))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * The method reads the seats the active layout holds.
     * Layered reads the layered ids. Radial reads the radial ids. Any other active name reads the force ids.
     * Each row is the id, the x, and the y.
     * The seats are not moved.
     *
     * @return The return value is those rows.
     */
    private List<String[]> seatedNow() {
        List<String[]> rows = new ArrayList<String[]>();
        List<String> ids;
        if ("layered".equals(active)) {
            ids = layered.seatedIds();
        } else if ("radial".equals(active)) {
            ids = radial.seatedIds();
        } else {
            ids = force.seatedIds();
        }
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            rows.add(new String[] {
                id,
                Integer.toString(layoutX(id)),
                Integer.toString(layoutY(id))
            });
        }
        return rows;
    }

    /**
     * The method lists the intents and their meat words.
     * An intent is added once. A meat word already listed is not added again.
     * The model is not changed.
     *
     * @return The return value is those ids, each intent before its words.
     */
    List<String> paintedIds() {
        List<String> ids = new ArrayList<String>();
        List<String> intents = model.intentIds();
        for (int i = 0; i < intents.size(); i++) {
            String id = intents.get(i);
            if (!ids.contains(id)) {
                ids.add(id);
            }
            List<String> meat = model.meatWords(id);
            for (int w = 0; w < meat.size(); w++) {
                String word = meat.get(w);
                if (!ids.contains(word)) {
                    ids.add(word);
                }
            }
        }
        return ids;
    }

    /**
     * The method moves one id on the active layout.
     * Layered, radial, and force each move their own seats.
     * Any other active name moves the force seat.
     * A null id is not seated. Meat words are not moved with the id. The picture is not repainted.
     *
     * @param id The id is an intent or a meat word.
     * @param dx The dx is the horizontal move.
     * @param dy The dy is the vertical move.
     */
    private void nudgeOne(String id, int dx, int dy) {
        if ("layered".equals(active)) {
            layered.nudge(id, dx, dy);
            return;
        }
        if ("radial".equals(active)) {
            radial.nudge(id, dx, dy);
            return;
        }
        force.nudge(id, dx, dy);
    }

    /**
     * The method reports the page the bar shows.
     * A choice on the closer picture reports that layout's page.
     * An open picture reports the stored page.
     *
     * @return The return value is that page.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    public int page() {
        if (focusLayout != null) {
            return pageFor(focusLayout);
        }
        return page;
    }

    /**
     * The method returns the graph name.
     * The name is the constant {@code INTENT SHAPE GRAPH}. The mark is not repainted.
     *
     * @return The return value is that name.
     */
    public String label() {
        return LABEL;
    }

    /**
     * The method reports the layout the bar shows.
     * A choice on the closer picture reports that choice.
     * An open picture reports the layout that stores the seats.
     *
     * @return The return value is layered, force, or radial.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    public String layoutName() {
        if (focusLayout != null) {
            return focusLayout;
        }
        return active;
    }

    /**
     * The method reports the layout that stores seats.
     * A choice on the closer picture does not change this name.
     *
     * @return The return value is layered, force, or radial.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    String openLayout() {
        return active;
    }

    /**
     * The method reports whether the bar marks this layout button.
     * The closer picture marks a button only after a choice.
     * The opening ring marks none of the three.
     * An open picture marks the layout that stores the seats.
     *
     * @param button The button is LAYERED, FORCE, or RADIAL.
     * @return The return value is true when that button is the choice.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    boolean layoutMarked(String button) {
        int shown = page();
        if (button == null || shown < 10 || shown > 13) {
            return false;
        }
        if (focusId != null && focusLayout == null) {
            return false;
        }
        if ("LAYERED".equals(button)) {
            return "layered".equals(layoutName());
        }
        if ("FORCE".equals(button)) {
            return "force".equals(layoutName());
        }
        if ("RADIAL".equals(button)) {
            return "radial".equals(layoutName());
        }
        return false;
    }

    /**
     * The method returns the filter the bar last set.
     * The filter starts as WHOLE. This method does not change it.
     *
     * @return The return value is that filter.
     */
    public String filter() {
        return filter;
    }

    /**
     * The method returns the selected intent.
     * A selection that holds no intent returns null. The selection is not changed.
     *
     * @return The return value is that intent id, or null.
     */
    public String selected() {
        return selected;
    }

    /**
     * The method seats one node as the only selection.
     * The call is a plain pick. A null id clears the selection. An empty id clears the selection.
     * An intent becomes the selected intent. A meat word clears the selected intent.
     * The word list follows that set. The strip syncs. The picture and the inspector repaint.
     * The layout and the zoom stay.
     *
     * @param id The id is an intent or a meat word.
     */
    public void select(String id) {
        // @aa-sdd L40 aetheris-plan-f-341.001.md FINESSE:f-341
        pick(id, false);
    }

    /**
     * The method seats one node in the group selection.
     * A plain click keeps that node and clears the others.
     * A ctrl-click adds the node, or removes it when it is already seated.
     * The blue stroke follows this set.
     * PIN, SPLIT, MERGE, REJECT, PROMOTE, and DEMOTE read this set.
     *
     * @param id The id is an intent or a meat word.
     * @param more True when the click keeps the nodes already seated.
     */
    // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
    public void pick(String id, boolean more) { // @aa-sdd PK-1491 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (id == null || id.isEmpty()) {
            if (!more) {
                picks.clear();
                selected = null;
                syncWords();
                refreshPick();
            }
            return;
        }
        if (!more) {
            picks.clear();
            picks.add(id);
            selected = model.hasIntent(id) ? id : null;
        } else if (picks.contains(id)) {
            picks.remove(id);
            if (id.equals(selected)) {
                selected = lastIntent();
            }
        } else {
            picks.add(id);
            if (model.hasIntent(id)) {
                selected = id;
            }
        }
        syncWords();
        refreshPick();
    }

    /**
     * The method lifts the pin on an intent the picture already holds.
     * A second plain click on that selected intent calls this method.
     * The intent stays selected. The disk leaves with the pin.
     *
     * @param id The id is the selected intent.
     */
    // @aa-sdd L40 aetheris-plan-f-369.001.md FINESSE:f-369
    void liftPin(String id) {
        if (id == null || !model.hasIntent(id) || !picked(id) || !model.pinned(id)) {
            return;
        }
        model.pin(id);
        GraphDesk.written(model);
        refreshPick();
    }

    /**
     * The method reports whether the group selection holds this node.
     * A null id is not in the selection.
     * The selection is not changed.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is true when the blue stroke belongs on it.
     */
    // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
    public boolean picked(String id) {
        return id != null && picks.contains(id);
    }

    /**
     * The method returns the group selection in click order.
     * The list is a copy. The selection stays.
     *
     * @return The return value is those node ids.
     */
    public List<String> pickedIds() {
        return new ArrayList<>(picks);
    }

    /**
     * The method returns the last intent in the group selection.
     * Meat words are skipped. A selection with no intent returns null.
     * The selection is not changed.
     *
     * @return The return value is that intent id, or null.
     */
    private String lastIntent() {
        String found = null;
        for (String id : picks) {
            if (model.hasIntent(id)) {
                found = id;
            }
        }
        return found;
    }

    /**
     * The method rebuilds the meat-word selection from the group.
     * The word list is cleared first.
     * An id that is not an intent, and that the model still holds as a node, is added.
     * An intent is not added. The group selection stays.
     */
    private void syncWords() {
        words.clear();
        for (String id : picks) {
            if (!model.hasIntent(id) && model.node(id)) {
                words.add(id);
            }
        }
    }

    /**
     * The method returns a copy of the meat-word selection.
     * The word list stays.
     *
     * @return The return value is those words.
     */
    private List<String> meatPicks() {
        return new ArrayList<>(words);
    }

    /**
     * The method syncs the strip and repaints the picture and the inspector.
     * The selection is not changed.
     */
    private void refreshPick() {
        strip.sync();
        picture.repaint();
        inspector.repaint();
    }

    /**
     * The method centers one intent on the canvas.
     * A click in the inspector names that intent.
     * The zoom stays. The closer picture stays.
     *
     * @param id The id is the intent.
     */
    void centerIntent(String id) {
        // @aa-sdd L40 aetheris-plan-f-339.001.md FINESSE:f-339
        if (id == null || !model.hasIntent(id)) {
            return;
        }
        centerIntent(id, false);
    }

    /**
     * The method centers one intent and seats it in the group selection.
     * A plain click keeps that intent alone.
     * A ctrl-click keeps the nodes already seated.
     * The zoom stays. The closer picture stays.
     *
     * @param id The id is the intent.
     * @param more True when the click keeps the nodes already seated.
     */
    // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
    void centerIntent(String id, boolean more) {
        if (id == null || !model.hasIntent(id)) {
            return;
        }
        pick(id, more);
        if (id.equals(selected)) {
            picture.centerSelected();
        }
        picture.repaint();
    }

    /**
     * The method opens the closer picture on one intent.
     * The picture keeps that intent, its meat words, and a door intent.
     * A referent mate comes in with the surfaces that share the referent.
     * A door intent draws alone, on a ring around the focused intent.
     * The ring is the opening layout.
     * A later choice of layered, force, or radial lays out this picture only.
     * A drag in this picture stays on the close canvas.
     * The seats of the open layout stay.
     * The zoom stays where the user set it.
     *
     * @param id The id is the intent under the double-click.
     */
    // @aa-sdd L40 aetheris-plan-f-359.001.md FINESSE:f-359
    void focusIntent(String id) { // @aa-sdd PK-1489 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (id == null || !model.hasIntent(id)) {
            return;
        }
        if (focusId == null) {
            heldLayout = active;
            heldPage = pageFor(active);
            picture.holdFrame();
        }
        if (focusId == null || !id.equals(focusId)) {
            focusWave = focusWave + 1;
            focusLayout = null;
        }
        focusId = id;
        select(id);
        page = heldPage;
        picture.frameFocus();
        // @aa-sdd L40 aetheris-plan-f-352.001.md FINESSE:f-352
        strip.sync();
        picture.repaint();
    }

    /**
     * The method leaves the closer picture.
     * The zoomed-out page of the layout that was open before the double-click returns.
     * A layout choice on the closer picture leaves with it.
     * The zoom stays where the user set it.
     */
    // @aa-sdd L40 aetheris-plan-f-359.001.md FINESSE:f-359
    void releaseFocus() {
        if (focusId == null) {
            return;
        }
        int back = heldPage;
        focusWave = focusWave + 1;
        focusLayout = null;
        focusId = null;
        picture.restoreFrame();
        showPage(back);
    }

    /**
     * The method returns the intent the closer picture is open on.
     * A picture that is not the closer picture returns null.
     * The closer picture is not released.
     *
     * @return The return value is that intent id, or null.
     */
    String focusId() {
        return focusId;
    }

    /**
     * The method reports whether a closer-picture layout is still the one in flight.
     * The wave must still be the current wave.
     * The name must be non-null and equal the layout chosen for that picture.
     * The focus must be non-null and equal the intent that picture is open on.
     * The focus is not changed.
     *
     * @param token The token is the wave that started the choice.
     * @param name The name is layered, force, or radial.
     * @param focus The focus is the intent that was open.
     * @return The return value is true when that choice is still current.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    boolean focusLive(int token, String name, String focus) {
        return token == focusWave && name != null && name.equals(focusLayout) && focus != null
                && focus.equals(focusId);
    }

    /**
     * The method reports whether the closer picture is open.
     * The closer picture is not changed.
     *
     * @return The return value is true when one intent is focused.
     */
    boolean focused() {
        return focusId != null;
    }

    /**
     * The method reports whether the closer picture draws this id.
     * An open picture draws every id.
     *
     * @param id The id is one intent or one meat word.
     * @return The return value is true when the picture draws it.
     */
    boolean shown(String id) {
        if (focusId == null) {
            return true;
        }
        if (id == null) {
            return false;
        }
        if (id.equals(focusId)) {
            return true;
        }
        if (model.hasIntent(id)) {
            // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
            return door(id) || model.referentMates(focusId).contains(id);
        }
        if (model.meatWords(focusId).contains(id)) {
            return true;
        }
        return model.referentSurface(focusId, id);
    }

    /**
     * The method copies the nodes the closer picture draws.
     * The focused intent is the first intent.
     * A hidden intent stays out.
     * A shown meat word stays on its intent.
     * A relation stays when both ends are shown.
     *
     * @return The return value is that copy.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    GraphModel shownCopy() {
        GraphModel copy = new GraphModel(model.conversation());
        if (focusId == null || !model.hasIntent(focusId)) {
            return copy;
        }
        List<String> intents = new ArrayList<String>();
        intents.add(focusId);
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (!id.equals(focusId) && shown(id)) {
                intents.add(id);
            }
        }
        for (int i = 0; i < intents.size(); i++) {
            copy.addIntent(intents.get(i));
        }
        for (int i = 0; i < intents.size(); i++) {
            String id = intents.get(i);
            StringBuilder phrase = new StringBuilder();
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                if (!shown(words.get(w))) {
                    continue;
                }
                if (phrase.length() > 0) {
                    phrase.append(' ');
                }
                phrase.append(words.get(w));
            }
            copy.takeWords(id, phrase.toString());
        }
        for (int i = 0; i < ids.size(); i++) {
            List<String> words = model.meatWords(ids.get(i));
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                if (!shown(word) || copyHasWord(copy, intents, word)) {
                    continue;
                }
                copy.takeWords(focusId, word);
            }
        }
        String[] relations = new String[] {
            "supports", "refines", "contains", "pulls against", "sits", "heads", "founded", "parent", "partner"
        };
        for (int i = 0; i < intents.size(); i++) {
            String id = intents.get(i);
            for (int r = 0; r < relations.length; r++) {
                List<String> targets = model.targets(id, relations[r]);
                List<String> keep = new ArrayList<String>();
                for (int t = 0; t < targets.size(); t++) {
                    if (intents.contains(targets.get(t))) {
                        keep.add(targets.get(t));
                    }
                }
                if (keep.isEmpty()) {
                    continue;
                }
                String[] ends = new String[keep.size()];
                for (int t = 0; t < keep.size(); t++) {
                    ends[t] = keep.get(t);
                }
                copy.relate(relations[r], id, ends);
            }
        }
        return copy;
    }

    /**
     * The method reports whether the copy already holds one word on these intents.
     * The intents are checked in order. The first hit returns true.
     * The copy is not changed. The word is not added.
     *
     * @param copy The copy is the closer-picture model.
     * @param intents The intents are the ids already copied.
     * @param word The word is one meat word.
     * @return The return value is true when one of those intents already has the word.
     */
    private static boolean copyHasWord(GraphModel copy, List<String> intents, String word) {
        for (int i = 0; i < intents.size(); i++) {
            if (copy.meatWords(intents.get(i)).contains(word)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method reports whether one intent is a door of the focused intent.
     * A door is an end of supports, refines, contains, pulls against, sits, heads, founded, parent, or partner, in either direction.
     * A meat word of the focused intent that names this intent is also a door.
     * The relations are not written.
     *
     * @param id The id is the other intent.
     * @return The return value is true when that link is present.
     */
    private boolean door(String id) {
        String[] relations = new String[] {
            "supports", "refines", "contains", "pulls against", "sits", "heads", "founded", "parent", "partner"
        };
        for (int r = 0; r < relations.length; r++) {
            if (model.targets(focusId, relations[r]).contains(id)) {
                return true;
            }
            if (model.targets(id, relations[r]).contains(focusId)) {
                return true;
            }
        }
        List<String> words = model.meatWords(focusId);
        for (int i = 0; i < words.size(); i++) {
            if (model.wordEdges(words.get(i)).contains(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method lays out the closer picture with one layout.
     * The opening ring stays until this choice.
     * The stored seats stay on the open layout.
     *
     * @param name The name is layered, force, or radial.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    private void showFocusLayout(String name) { // @aa-sdd PK-1502 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (focusId == null || name == null) {
            return;
        }
        String focus = focusId;
        picture.openClose();
        int anchorX = picture.closeX(focus);
        int anchorY = picture.closeY(focus);
        focusWave = focusWave + 1;
        final int token = focusWave;
        focusLayout = name;
        if (EventQueue.isDispatchThread()) {
            GraphDesk.place(this, new Runnable() {
                /**
                 * The method lays the closer picture out for one captured choice.
                 * The layout name, the focused intent, the anchor, and the wave were taken before the post.
                 * The call asks the picture to post the seats onto the event thread.
                 * The strip is not synced here.
                 */
                @Override
                public void run() {
                    picture.layFocus(name, focus, anchorX, anchorY, token, true);
                }
            });
            strip.sync();
            return;
        }
        picture.layFocus(name, focus, anchorX, anchorY, token, false);
        strip.sync();
        picture.revalidate();
        picture.repaint();
    }

    /**
     * The method lays the closer picture out again.
     * A chosen layout lays that layout on this picture only.
     * The opening ring clears a drag and places the ring again.
     * The stored seats stay. The zoom stays. The focus stays.
     */
    // @aa-sdd L40 aetheris-plan-f-478.001.md FINESSE:f-478
    private void resetNeighborhood() {
        if (focusId == null) {
            return;
        }
        if (focusLayout != null) {
            showFocusLayout(focusLayout);
            return;
        }
        picture.resetCloseRing();
        strip.sync();
        picture.revalidate();
        picture.repaint();
        inspector.repaint();
    }

    /**
     * The method returns the page number for one layout name.
     * Layered is 11. Radial is 13. Force, a null name, and any other name are 12.
     * The stored page is not changed.
     *
     * @param layout The layout name is layered, force, or radial.
     * @return The return value is that page.
     */
    private static int pageFor(String layout) {
        if ("layered".equals(layout)) {
            return 11;
        }
        if ("radial".equals(layout)) {
            return 13;
        }
        return 12;
    }

    /**
     * The method adds one meat word to the group selection.
     * A null word returns. An empty word returns. A word already in the selection returns.
     * The add keeps the nodes already seated.
     * The layout and the zoom stay.
     *
     * @param word The word is one meat word.
     */
    public void selectWord(String word) {
        if (word == null || word.isEmpty() || picks.contains(word)) {
            return;
        }
        pick(word, true);
    }

    /**
     * The method returns a copy of the meat-word selection.
     * The word list stays.
     *
     * @return The return value is those words.
     */
    public List<String> selectedWords() {
        return new ArrayList<>(words);
    }

    /**
     * The method replaces the allow list.
     * A null list becomes empty. A null id is skipped. A repeated id is kept once.
     * The order is the order given.
     * A list equal to the list already held returns without a repaint.
     * A different list is stored, and the inspector and the picture repaint.
     * The filter is not changed.
     *
     * @param ids The ids are the allowed intents.
     */
    public void allow(List<String> ids) {
        ArrayList<String> next = new ArrayList<String>();
        if (ids != null) {
            for (String id : ids) {
                if (id != null && !next.contains(id)) {
                    next.add(id);
                }
            }
        }
        if (next.equals(allowed)) {
            return;
        }
        allowed.clear();
        allowed.addAll(next);
        inspector.repaint();
        picture.repaint();
    }

    /**
     * The method reports whether the allow list holds this id.
     * The list is not changed.
     *
     * @param id The id is one intent.
     * @return The return value is true when the id is in the list.
     */
    public boolean allowed(String id) {
        return allowed.contains(id);
    }

    /**
     * The method reports whether this id is hidden by the Reichenbach filter.
     * A filter that is not REICHENBACH returns false.
     * An id in the allow list returns false.
     * The filter and the allow list stay.
     *
     * @param id The id is one intent.
     * @return The return value is true when the filter is REICHENBACH and the id is not allowed.
     */
    public boolean lost(String id) {
        if (!"REICHENBACH".equals(filter)) {
            return false;
        }
        return !allowed.contains(id);
    }

    /**
     * The method reports whether one numbered page is the open page.
     * Page 9 returns the nine-opened flag. This pane never sets that flag.
     * Any other number is compared with the stored page.
     * The page is not changed.
     *
     * @param number The number is the page to test.
     * @return The return value is true when that page is open.
     */
    public boolean opened(int number) {
        if (number == 9) {
            return nineOpened;
        }
        return page == number;
    }

    /**
     * The method stores one ink under a group name.
     * A null group returns. A null ink returns.
     * The picture is not recolored. The palette slots on the picture stay.
     *
     * @param group The group is the name of the ink.
     * @param ink The ink is the stored color.
     */
    public void store(String group, String ink) {
        if (group == null || ink == null) {
            return;
        }
        palette.put(group, ink);
    }

    /**
     * The method returns the ink stored under a group name.
     * A missing group returns null. The map is not changed.
     *
     * @param group The group is the name of the ink.
     * @return The return value is that ink, or null.
     */
    public String stored(String group) {
        return palette.get(group);
    }

    /**
     * The method returns the scroll pane around the node picture.
     * The bars show when the picture is larger than the view.
     *
     * @return The return value is that scroll pane.
     */
    public JScrollPane canvasScroll() {
        return share.pictureScroll;
    }

    /**
     * The method returns the picture viewport position.
     * A missing viewport returns the origin.
     * A negative coordinate is returned as zero.
     * Zoom is not part of this point.
     *
     * @return The return value is that offset in pixels.
     */
    public Point viewPosition() {
        JViewport port = canvasScroll().getViewport();
        if (port == null) {
            return new Point(0, 0);
        }
        Point at = port.getViewPosition();
        int x = at.x < 0 ? 0 : at.x;
        int y = at.y < 0 ? 0 : at.y;
        return new Point(x, y);
    }

    /**
     * The method remembers a viewport position until the picture can hold it.
     * A negative coordinate is stored as zero.
     * A user pan clears this seat.
     * A wide RESET LAYOUT clears this seat.
     * Zoom stays on the picture.
     *
     * @param x The x value is the horizontal viewport offset.
     * @param y The y value is the vertical viewport offset.
     */
    public void holdView(int x, int y) {
        int sx = x < 0 ? 0 : x;
        int sy = y < 0 ? 0 : y;
        heldView = new Point(sx, sy);
        seatHeldView();
    }

    /**
     * The method forgets a viewport that is still waiting.
     * A reset and a user pan use this seat.
     */
    void dropHeldView() {
        heldView = null;
    }

    /**
     * The method seats a waiting viewport when the picture can show it.
     * A viewport that is not yet sized returns and keeps the wait.
     * A short picture keeps the wait and seats the farthest point it can show.
     */
    void seatHeldView() {
        if (heldView == null || placingView) {
            return;
        }
        JViewport port = canvasScroll().getViewport();
        if (port == null || port.getWidth() < 1 || port.getHeight() < 1) {
            return;
        }
        int x = heldView.x;
        int y = heldView.y;
        placingView = true;
        try {
            picture.seatView(x, y);
        } finally {
            placingView = false;
        }
        Point at = port.getViewPosition();
        if (at.x == x && at.y == y) {
            heldView = null;
        }
    }

    /**
     * The method returns the scroll pane around the inspector.
     * The bars show when the list is larger than the view.
     *
     * @return The return value is that scroll pane.
     */
    public JScrollPane inspectorScroll() {
        return share.inspectorScroll;
    }

    /**
     * The method returns the node picture.
     * The picture is not rebuilt.
     *
     * @return The return value is that picture.
     */
    public GraphPicture picture() {
        return picture;
    }

    /**
     * The method returns the control strip.
     * The strip is not rebuilt.
     *
     * @return The return value is that strip.
     */
    public GraphStrip strip() {
        return strip;
    }

    /**
     * The method returns the divider between the picture and the inspector.
     * The share is not changed.
     *
     * @return The return value is that divider.
     */
    public GraphDivider divider() {
        return divider;
    }

    /**
     * The method returns the inspector.
     * The inspector is not rebuilt.
     *
     * @return The return value is that inspector.
     */
    public GraphInspector inspector() {
        return inspector;
    }

    /**
     * The method seats the waiting count on the inspector foot.
     * A count of zero hides the row.
     * A positive count shows {@code pending updates: } and that count.
     * The row stays under the scrolling list.
     *
     * @param count The count is the number of turns waiting for a walk.
     */
    // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
    void pendingUpdates(final int count) {
        if (!EventQueue.isDispatchThread()) {
            SwingUtilities.invokeLater(new Runnable() {
                /**
                 * The method seats the waiting count on the event thread.
                 * The count was captured before the post.
                 * The model is not changed.
                 */
                @Override
                public void run() {
                    pendingUpdates(count);
                }
            });
            return;
        }
        if (count <= 0) {
            pendingLabel.setVisible(false);
        } else {
            pendingLabel.setText("pending updates: " + count);
            pendingLabel.setVisible(true);
        }
        share.revalidate();
        share.repaint();
    }

    /**
     * The method returns the waiting line when that row is showing.
     * A hidden row returns null.
     *
     * @return The return value is the line, or null.
     */
    // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
    String pendingLine() {
        if (!pendingLabel.isVisible()) {
            return null;
        }
        return pendingLabel.getText();
    }

    /**
     * The method returns the waiting row.
     * The scroll pane does not hold this row.
     *
     * @return The return value is that row.
     */
    // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
    JComponent pendingRow() {
        return pendingLabel;
    }

    /**
     * The method builds the waiting row.
     * The row paints a vertical gradient from {@code 0x994444} to {@code 0x662E2E}, then the text.
     * The row is not opaque. The ground is {@code 0x994444}. The ink is {@code 0xE0F4FF}.
     * The face is sans serif, plain, 20 points. The border is 4, 8, 4, and 8.
     * The row starts hidden. It is not added to a parent.
     *
     * @return The return value is that row.
     */
    private static JLabel newPendingLabel() {
        JLabel label = new JLabel() {
            /**
             * The method paints the waiting-row ground, then the text.
             * A copy of the graphics takes a vertical gradient from {@code 0x994444} to {@code 0x662E2E} and fills the row.
             * The copy is disposed. The text is painted on the graphics Swing passed in.
             * A width or a height below 1 is painted as 1. The text is not changed.
             *
             * @param graphics The graphics Swing passed for this row.
             */
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                int width = Math.max(1, getWidth());
                int height = Math.max(1, getHeight());
                g.setPaint(new GradientPaint(0, 0, new Color(0x994444), 0, height, new Color(0x662E2E)));
                g.fillRect(0, 0, width, height);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        label.setOpaque(false);
        label.setBackground(new Color(0x994444));
        label.setForeground(new Color(0xE0F4FF));
        label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        label.setBorder(new EmptyBorder(4, 8, 4, 8));
        label.setVisible(false);
        return label;
    }

    /**
     * The method seats one yellow reason under the actions.
     * A clear act hides the line.
     * The ink stays yellow.
     *
     * @param line The line is the reason. A null line hides it.
     */
    // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
    void caution(final String line) { // @aa-sdd PK-1506 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (!EventQueue.isDispatchThread()) {
            SwingUtilities.invokeLater(new Runnable() {
                /**
                 * The method seats the yellow reason on the event thread.
                 * The line was captured before the post.
                 * The model is not changed.
                 */
                @Override
                public void run() {
                    caution(line);
                }
            });
            return;
        }
        if (line == null || line.isEmpty()) {
            cautionLabel.setText("");
            cautionLabel.setVisible(false);
        } else {
            cautionLabel.setText(line);
            cautionLabel.setVisible(true);
        }
        north.revalidate();
        north.repaint();
    }

    /**
     * The method returns the yellow reason when that row is showing.
     * A hidden row returns null.
     *
     * @return The return value is the line, or null.
     */
    // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
    String cautionLine() {
        if (!cautionLabel.isVisible()) {
            return null;
        }
        return cautionLabel.getText();
    }

    /**
     * The method returns the yellow ink.
     * The row uses that ink for the reason.
     *
     * @return The return value is that ink.
     */
    // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
    Color cautionInk() {
        return cautionLabel.getForeground();
    }

    /**
     * The method stores a palette color on the selected intent.
     * A missing intent names that block.
     * A missing palette color names that block.
     */
    // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
    void colorSelected() {
        String id = selected;
        String ink = stored("intent");
        if (id == null || !model.hasIntent(id)) {
            caution(model.block("color", id, null));
            return;
        }
        if (ink == null) {
            caution("Color is not possible. Choose a palette color first.");
            return;
        }
        model.setColor(id, ink);
        caution(null);
        picture.repaint();
    }

    /**
     * The method toggles exclude on the selected intent.
     * A missing intent names that block.
     * A stored intent changes its mark.
     */
    // @aa-sdd L40 aetheris-plan-f-376.001.md FINESSE:f-376
    void excludeSelected() {
        String id = selected;
        if (id == null || !model.hasIntent(id)) {
            caution(model.block("exclude", id, null));
            return;
        }
        if (model.excluded(id)) {
            model.include(id);
        } else {
            model.exclude(id);
        }
        caution(null);
        GraphDesk.written(model);
        picture.repaint();
    }

    /**
     * The method builds the caution row.
     * The name is {@code graph-caution}. The row is opaque.
     * The ground is {@code 0x3A2A08}. The ink is {@code 0xFFE14A}.
     * The face is sans serif, plain, 20 points. The border is 4, 8, 4, and 8.
     * The row starts hidden and has no text. It is not added to a parent.
     *
     * @return The return value is that row.
     */
    private static JLabel newCautionLabel() {
        JLabel label = new JLabel();
        label.setName("graph-caution");
        label.setOpaque(true);
        label.setBackground(new Color(0x3A2A08));
        label.setForeground(new Color(0xFFE14A));
        label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        label.setBorder(new EmptyBorder(4, 8, 4, 8));
        label.setVisible(false);
        return label;
    }

    /**
     * The method seats one point size on the graph text.
     * A size below 8 seats as 8.
     * The buttons, the zoom field, the node letters, the mark, the inspector, and the rendering word take that size.
     * The user pull-down takes that size.
     * The pending row takes that size.
     * The caution row takes that size.
     * A size that is already seated does not revalidate and does not repaint.
     *
     * @param size The size is the master font size, in points.
     */
    public void typeSize(int size) {
        int seated = size < 8 ? 8 : size;
        // @aa-sdd L40 aetheris-plan-f-386.001.md FINESSE:f-386
        boolean held = seated == typePoints;
        typePoints = seated;
        strip.seatType(seated);
        picture.seatType(seated);
        inspector.seatType(seated);
        pendingLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, seated));
        cautionLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, seated));
        renderingSpin.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, seated));
        if (held) {
            return;
        }
        north.revalidate();
        revalidate();
        repaint();
    }

    /**
     * The method reports the seated point size.
     * The size is not changed.
     *
     * @return The return value is that size.
     */
    public int typePoints() {
        return typePoints;
    }

    /**
     * The method returns the force layout.
     * The seats are not cleared and are not placed.
     *
     * @return The return value is that layout.
     */
    public ForceLayout forceLayout() {
        return force;
    }

    /**
     * The method returns the layered layout.
     * The seats are not cleared and are not placed.
     *
     * @return The return value is that layout.
     */
    public LayeredLayout layeredLayout() {
        return layered;
    }

    /**
     * The method returns the radial layout.
     * The seats are not cleared and are not placed.
     *
     * @return The return value is that layout.
     */
    public RadialLayout radialLayout() {
        return radial;
    }

    /**
     * The method returns the horizontal seat of one id on the active layout.
     * Layered and radial read their own layouts. Any other active name reads force.
     * The seat is not moved.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that x.
     */
    public int layoutX(String id) {
        if ("layered".equals(active)) {
            return layered.x(id);
        }
        if ("radial".equals(active)) {
            return radial.x(id);
        }
        return force.x(id);
    }

    /**
     * The method returns the vertical seat of one id on the active layout.
     * Layered and radial read their own layouts. Any other active name reads force.
     * The seat is not moved.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that y.
     */
    public int layoutY(String id) {
        if ("layered".equals(active)) {
            return layered.y(id);
        }
        if ("radial".equals(active)) {
            return radial.y(id);
        }
        return force.y(id);
    }

    /**
     * The method shows one page.
     * Page 9 leaves the pane as it stands. A number below 1 does the same. A number above 13 does the same.
     * The focus wave moves on. The closer-picture layout choice is cleared. The page is stored.
     * Page 11 selects layered. Page 12 selects force and clears the force point. Page 13 selects radial.
     * Those three drop the shown cluster and start a layout of mode 0.
     * On the event thread that start returns after the strip syncs.
     * Off the event thread, and for every other accepted page, the strip syncs and the picture revalidates and repaints.
     * The model stays. The group selection stays.
     *
     * @param next The next page is the page to show.
     */
    public void showPage(int next) {
        if (next == 9 || next < 1 || next > 13) {
            return;
        }
        focusWave = focusWave + 1;
        focusLayout = null;
        page = next;
        boolean layout = false;
        if (next == 11) {
            active = "layered";
            layout = true;
        } else if (next == 12) {
            active = "force";
            forceX = 0;
            forceY = 0;
            layout = true;
        } else if (next == 13) {
            active = "radial";
            layout = true;
        }
        if (layout) {
            picture.dropCluster();
            beginLayout(0);
            if (EventQueue.isDispatchThread()) {
                strip.sync();
                return;
            }
        }
        strip.sync();
        picture.revalidate();
        picture.repaint();
    }

    /**
     * The method opens one whole-graph layout from a layout button.
     * The shown cluster moves to the center of the view.
     * The stored seats stay the seats that layout writes.
     *
     * @param next The next page is layered, force, or radial.
     */
    // @aa-sdd L40 aetheris-plan-f-373.001.md FINESSE:f-373
    private void showOpenLayout(int next) {
        placeCenters = true;
        showPage(next);
    }

    /**
     * The method starts a force layout from a click on page 10.
     * Any other page leaves the pane as it stands.
     * The force point takes the click. The active layout becomes force. The page becomes 1.
     * A layout of mode 2 begins.
     * On the event thread the method returns after that start.
     * Off the event thread the strip syncs and the picture repaints.
     * The model stays.
     *
     * @param x The x is the horizontal click on the picture.
     * @param y The y is the vertical click on the picture.
     */
    public void click(int x, int y) {
        if (page != 10) {
            return;
        }
        forceX = x;
        forceY = y;
        active = "force";
        page = 1;
        beginLayout(2);
        if (EventQueue.isDispatchThread()) {
            return;
        }
        strip.sync();
        picture.repaint();
    }

    /**
     * The method runs one bar control.
     * WHOLE sets the filter to WHOLE and falls through.
     * REICHENBACH sets the filter to REICHENBACH, runs the sink reader when one is seated, and falls through.
     * MODEL runs the model opener when one is seated, syncs the strip, and returns. A null opener still syncs and returns.
     * LOAD runs the reload opener when one is seated, syncs the strip, and returns. A null opener still syncs and returns.
     * STOP stops the live load for this pane, syncs the strip, and returns.
     * PALETTE runs the palette opener when one is seated, syncs the strip, and returns. A null opener still syncs and returns.
     * EVERYTHING leaves the closer picture when one is open, and otherwise shows page 10. Either path returns.
     * LAYERED, FORCE, and RADIAL lay out the closer picture when one is open.
     * On an open picture those three open that whole-graph layout. Each returns.
     * RESET LAYOUT lays the closer picture out again when one is open, and keeps that picture and the zoom.
     * A wide picture begins a layout of mode 1.
     * On the event thread that wide reset returns after the start.
     * Off the event thread the frame is reset, the strip syncs, the picture revalidates and repaints, and the inspector repaints.
     * PIN and REJECT mark the selected intents. A mark that changes nothing refreshes and returns.
     * SPLIT, MERGE, PROMOTE, and DEMOTE do the same with their own acts.
     * A mark that changes a node tells the desk the model was written.
     * WHOLE, REICHENBACH, a changed mark, and an unknown name then sync the strip and repaint the picture and the inspector.
     * An unknown name does not change the filter.
     *
     * @param name The name is the control the bar sent.
     */
    public void onControl(String name) {
        boolean wrote = false;
        if ("WHOLE".equals(name)) {
            filter = "WHOLE";
        } else if ("REICHENBACH".equals(name)) {
            filter = "REICHENBACH";
            if (sinkAsk != null) {
                sinkAsk.run();
            }
        } else if ("MODEL".equals(name)) {
            if (modelAsk != null) {
                modelAsk.run();
            }
            strip.sync();
            return;
        // @aa-sdd L40 aetheris-plan-f-338.001.md FINESSE:f-338
        } else if ("LOAD".equals(name)) {
            if (reloadAsk != null) {
                reloadAsk.run();
            }
            strip.sync();
            return;
        } else if ("STOP".equals(name)) {
            GraphDesk.stop(this);
            strip.sync();
            return;
        } else if ("PALETTE".equals(name)) {
            // @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
            if (paletteOpenAsk != null) {
                paletteOpenAsk.run();
            }
            strip.sync();
            return;
        // @aa-sdd L40 aetheris-plan-f-352.001.md FINESSE:f-352
        } else if ("EVERYTHING".equals(name)) {
            if (focusId != null) {
                releaseFocus();
                return;
            }
            showPage(10);
            return;
        } else if ("LAYERED".equals(name)) {
            if (focusId != null) {
                showFocusLayout("layered");
                return;
            }
            showOpenLayout(11);
            return;
        } else if ("FORCE".equals(name)) {
            if (focusId != null) {
                showFocusLayout("force");
                return;
            }
            showOpenLayout(12);
            return;
        } else if ("RADIAL".equals(name)) {
            if (focusId != null) {
                showFocusLayout("radial");
                return;
            }
            showOpenLayout(13);
            return;
        } else if ("RESET LAYOUT".equals(name)) {
            // @aa-sdd L40 aetheris-plan-f-478.001.md FINESSE:f-478
            if (focusId != null) {
                resetNeighborhood();
                return;
            }
            beginLayout(1);
            if (EventQueue.isDispatchThread()) {
                return;
            }
            picture.resetFrame();
            strip.sync();
            picture.revalidate();
            picture.repaint();
            inspector.repaint();
            return;
        } else if ("PIN".equals(name)) {
            // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
            if (!markIntents(true)) {
                refreshPick();
                return;
            }
            wrote = true;
        } else if ("REJECT".equals(name)) {
            if (!markIntents(false)) {
                refreshPick();
                return;
            }
            wrote = true;
        } else if ("SPLIT".equals(name)) {
            if (!splitPicked()) {
                refreshPick();
                return;
            }
            wrote = true;
        } else if ("MERGE".equals(name)) {
            if (!mergePicked()) {
                refreshPick();
                return;
            }
            wrote = true;
        } else if ("PROMOTE".equals(name)) {
            if (!promotePicked()) {
                refreshPick();
                return;
            }
            wrote = true;
        } else if ("DEMOTE".equals(name)) {
            if (!demotePicked()) {
                refreshPick();
                return;
            }
            wrote = true;
        }
        if (wrote) {
            GraphDesk.written(model);
        }
        strip.sync();
        picture.repaint();
        inspector.repaint();
    }

    /**
     * The method pins or rejects each selected intent.
     * The walk uses a copy of the selection. A meat word is skipped.
     * An intent the model blocks is skipped, and the first block sentence is kept.
     * An intent that is clear is pinned or rejected.
     * A selection with no intent takes the block for a missing intent.
     * When that block is null, the sentence says the act is not possible and acts on an intent.
     * The caution row takes that sentence, or hides when the sentence is null.
     * The desk is not told. The selection is not cleared.
     *
     * @param pin True pins. False rejects.
     * @return The return value is true when one intent was marked.
     */
    private boolean markIntents(boolean pin) {
        String act = pin ? "pin" : "reject";
        String title = pin ? "Pin" : "Reject";
        String reason = null;
        boolean any = false;
        boolean saw = false;
        for (String id : new ArrayList<>(picks)) {
            if (!model.hasIntent(id)) {
                continue;
            }
            saw = true;
            String block = model.block(act, id, null);
            if (block != null) {
                if (reason == null) {
                    reason = block;
                }
                continue;
            }
            if (pin) {
                model.pin(id);
            } else {
                model.reject(id);
            }
            any = true;
        }
        if (!saw) {
            reason = model.block(act, null, null);
            if (reason == null) {
                reason = title + " is not possible. " + title + " acts on an intent.";
            }
        }
        caution(reason);
        return any;
    }

    /**
     * The method splits each selected meat word.
     * A selection with no meat word shows the split block and returns false.
     * A word the model blocks is skipped, and the first block sentence is kept.
     * A clear word is split when the model splits it.
     * The caution row takes that sentence, or hides when the sentence is null.
     * The desk is not told. The selection is not cleared.
     *
     * @return The return value is true when one word was split.
     */
    private boolean splitPicked() {
        List<String> meat = meatPicks();
        if (meat.isEmpty()) {
            caution(model.block("split", null, null));
            return false;
        }
        String reason = null;
        boolean any = false;
        for (int i = 0; i < meat.size(); i++) {
            String word = meat.get(i);
            String block = model.block("split", word, null);
            if (block != null) {
                if (reason == null) {
                    reason = block;
                }
                continue;
            }
            if (model.split(word)) {
                any = true;
            }
        }
        caution(reason);
        return any;
    }

    /**
     * The method merges the later selected meat words into the first.
     * Fewer than two meat words shows the merge block and returns false.
     * A pair the model blocks is skipped, and the first block sentence is kept.
     * A clear pair is merged when the model merges it.
     * The caution row takes that sentence, or hides when the sentence is null.
     * The desk is not told. The selection is not cleared.
     *
     * @return The return value is true when one merge landed.
     */
    private boolean mergePicked() {
        List<String> meat = meatPicks();
        if (meat.size() < 2) {
            caution(model.block("merge", null, null));
            return false;
        }
        String first = meat.get(0);
        String reason = null;
        boolean any = false;
        for (int i = 1; i < meat.size(); i++) {
            String block = model.block("merge", first, meat.get(i));
            if (block != null) {
                if (reason == null) {
                    reason = block;
                }
                continue;
            }
            if (model.merge(first, meat.get(i))) {
                any = true;
            }
        }
        caution(reason);
        return any;
    }

    /**
     * The method turns each selected intent into meat.
     * An intent that joins no other intent stays.
     * The focused intent leaves the closer picture when it becomes meat.
     *
     * @return The return value is true when one intent became meat.
     */
    // @aa-sdd L40 aetheris-plan-f-374.001.md FINESSE:f-374
    private boolean demotePicked() {
        boolean any = false;
        boolean release = false;
        boolean saw = false;
        String reason = null;
        for (String id : new ArrayList<String>(picks)) {
            if (!model.hasIntent(id)) {
                continue;
            }
            saw = true;
            String block = model.block("demote", id, null);
            if (block != null) {
                if (reason == null) {
                    reason = block;
                }
                continue;
            }
            if (!model.demote(id)) {
                continue;
            }
            picks.remove(id);
            if (id.equals(selected)) {
                selected = lastIntent();
            }
            if (id.equals(focusId)) {
                release = true;
            }
            any = true;
        }
        syncWords();
        if (release) {
            releaseFocus();
        }
        if (!saw) {
            reason = model.block("demote", null, null);
        }
        caution(reason);
        return any;
    }

    /**
     * The method promotes each selected meat word.
     * A selection with no meat word walks the selected intents, keeps the first promote block, and returns false.
     * A selection with neither meat nor an intent takes the promote block for a missing name.
     * A word the model blocks is skipped, and the first block sentence is kept.
     * A clear word that the model promotes is seated apart from the intent that held it.
     * The caution row takes that sentence, or hides when the sentence is null.
     * The written mark is left to the caller. The selection is not cleared.
     *
     * @return The return value is true when one word was promoted.
     */
    private boolean promotePicked() {
        List<String> meat = meatPicks();
        if (meat.isEmpty()) {
            String reason = null;
            boolean saw = false;
            for (String id : new ArrayList<String>(picks)) {
                if (!model.hasIntent(id)) {
                    continue;
                }
                saw = true;
                String block = model.block("promote", id, null);
                if (reason == null) {
                    reason = block;
                }
            }
            if (!saw) {
                reason = model.block("promote", null, null);
            }
            caution(reason);
            return false;
        }
        String reason = null;
        boolean any = false;
        for (int i = 0; i < meat.size(); i++) {
            String word = meat.get(i);
            String block = model.block("promote", word, null);
            if (block != null) {
                if (reason == null) {
                    reason = block;
                }
                continue;
            }
            String home = model.tether(word);
            if (!model.promote(word)) {
                continue;
            }
            // @aa-sdd L40 aetheris-plan-f-363.001.md FINESSE:f-363
            seatApart(word, home);
            any = true;
        }
        caution(reason);
        return any;
    }

    /**
     * The method seats a promoted intent outside the intent that held it.
     * The other seats stay.
     * A later force pass keeps this seat.
     *
     * @param id The id is the promoted intent.
     * @param home The home is the intent that held the word.
     */
    // @aa-sdd L40 aetheris-plan-f-363.001.md FINESSE:f-363
    private void seatApart(String id, String home) {
        if (id == null || home == null || home.equals(id)) {
            return;
        }
        int gap = picture.width(home) / 2 + picture.width(id) / 2 + 48;
        if (gap < 96) {
            gap = 96;
        }
        String[] layouts = new String[] {"force", "layered", "radial"};
        for (int i = 0; i < layouts.length; i++) {
            String layout = layouts[i];
            if (!placedOn(layout, home)) {
                continue;
            }
            int px = layoutSeatX(layout, home) + gap;
            int py = layoutSeatY(layout, home);
            seatOn(layout, id, px, py);
            rewriteHeld(layout, id, px, py);
        }
        GraphDesk.keep(this);
    }

    /**
     * The method returns the horizontal seat of one id on one named layout.
     * Layered and radial read their own layouts. Any other name reads force.
     * The seat is not moved.
     *
     * @param layout The layout name is layered, force, or radial.
     * @param id The id is an intent or a meat word.
     * @return The return value is that x.
     */
    private int layoutSeatX(String layout, String id) {
        if ("layered".equals(layout)) {
            return layered.x(id);
        }
        if ("radial".equals(layout)) {
            return radial.x(id);
        }
        return force.x(id);
    }

    /**
     * The method returns the vertical seat of one id on one named layout.
     * Layered and radial read their own layouts. Any other name reads force.
     * The seat is not moved.
     *
     * @param layout The layout name is layered, force, or radial.
     * @param id The id is an intent or a meat word.
     * @return The return value is that y.
     */
    private int layoutSeatY(String layout, String id) {
        if ("layered".equals(layout)) {
            return layered.y(id);
        }
        if ("radial".equals(layout)) {
            return radial.y(id);
        }
        return force.y(id);
    }

    /**
     * The method replaces one id in the held rows for a layout.
     * A layout with no held rows returns.
     * Rows for other ids are kept in order. A null row is dropped. A short row is dropped. A row for this id is dropped.
     * The id is appended with the new x and the new y.
     * The live layout seats are not written here.
     *
     * @param layout The layout name is layered, force, or radial.
     * @param id The id is the row to replace.
     * @param px The px is the horizontal seat.
     * @param py The py is the vertical seat.
     */
    private void rewriteHeld(String layout, String id, int px, int py) {
        List<String[]> rows = heldSeats.get(layout);
        if (rows == null) {
            return;
        }
        List<String[]> next = new ArrayList<String[]>();
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (row == null || row.length < 3 || id.equals(row[0])) {
                continue;
            }
            next.add(row);
        }
        next.add(new String[] {id, Integer.toString(px), Integer.toString(py)});
        heldSeats.put(layout, next);
    }

    /**
     * The method returns the intent a radial place would center.
     * The selected intent is used when it is still an intent.
     * Otherwise the first intent is used. An empty model returns null.
     * The selection is not changed.
     *
     * @return The return value is that intent id, or null.
     */
    private String radialCenter() {
        if (selected != null && model.hasIntent(selected)) {
            return selected;
        }
        List<String> ids = model.intentIds();
        if (ids.isEmpty()) {
            return null;
        }
        return ids.get(0);
    }

    /**
     * The method starts one layout pass.
     * A center is used only when the center flag is set and the mode is 0. The flag is then cleared.
     * Off the event thread the layout runs at once, and a kept center moves the shown cluster.
     * On the event thread the mode is stored, the place wave moves on, and the pass is posted.
     * A posted pass whose wave is no longer current returns without placing.
     * A current pass runs the layout, then posts the paint. The paint does not run on the picture lane.
     * The model is not edited here.
     *
     * @param mode The mode is stored and passed to the layout run. The paint uses the same mode.
     */
    private void beginLayout(final int mode) {
        final boolean center = placeCenters && mode == 0;
        placeCenters = false;
        if (!EventQueue.isDispatchThread()) {
            runLayout(mode);
            if (center) {
                picture.centerCluster();
            }
            return;
        }
        waveMode = mode;
        placeWave++;
        final int token = placeWave;
        GraphDesk.place(this, new Runnable() {
            /**
             * The method runs one posted layout when its wave is still current.
             * A later wave returns and does not place.
             * A current wave runs the layout, then posts the paint for that same wave.
             * The paint does not run on this thread.
             */
            @Override
            public void run() {
                if (token != placeWave) {
                    return;
                }
                runLayout(waveMode);
                final int seen = placeWave;
                SwingUtilities.invokeLater(new Runnable() {
                    /**
                     * The method paints one layout when its wave is still current.
                     * A later wave returns and does not paint.
                     * A current wave paints the mode captured for this pass.
                     * The seats are not placed again here.
                     */
                    @Override
                    public void run() {
                        if (seen != placeWave) {
                            return;
                        }
                        paintLayout(waveMode, center);
                    }
                });
            }
        });
    }

    /**
     * The method places for one mode.
     * Mode 1 drops the stored seats of the active layout, places fresh, and keeps the painted seats.
     * Mode 2 drops the stored force seats and places fresh. Those seats are not kept.
     * Any other mode places the active layout from stored seats or from a fresh place.
     * The picture is not painted here.
     *
     * @param mode The mode is 1 for a reset, 2 for a force click, and any other value for a stored place.
     */
    private void runLayout(int mode) {
        if (mode == 1) {
            GraphDesk.drop(this, active);
            placeFresh();
            keepSeats();
            return;
        }
        if (mode == 2) {
            GraphDesk.drop(this, "force");
            placeFresh();
            return;
        }
        runPlace();
    }

    /**
     * The method paints after a layout pass.
     * Mode 1 resets the picture frame.
     * Any other mode centers the shown cluster when center is true.
     * The strip syncs. The picture revalidates and repaints.
     * Mode 1 also repaints the inspector.
     * The seats are not moved here.
     *
     * @param mode The mode is the pass that just placed.
     * @param center True when the shown cluster should move to the center of the view.
     */
    private void paintLayout(int mode, boolean center) { // @aa-sdd PK-1503 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (mode == 1) {
            picture.resetFrame();
        } else if (center) {
            picture.centerCluster();
        }
        strip.sync();
        picture.revalidate();
        picture.repaint();
        if (mode == 1) {
            inspector.repaint();
        }
    }

    /**
     * The method places the active layout through the stored-seat place.
     * A layout that already holds every painted id is left as it stands.
     * The other layouts stay. The picture is not repainted.
     */
    private void placeActive() {
        runPlace();
    }

    /**
     * The method places the active layout from stored seats when it can.
     * A layout that already holds every painted id returns.
     * On the event thread, a layout that has not been read and a desk that holds a connection asks for those seats and returns.
     * Otherwise the stored seats are read.
     * A non-empty list is applied. A layout that is then covered returns.
     * A list that still misses an id places fresh and applies that list again.
     * An empty list places fresh.
     * The other layouts stay. The picture is not repainted.
     */
    private void runPlace() {
        if (covered(active)) {
            return;
        }
        // @aa-sdd L40 aetheris-plan-f-385.001.md FINESSE:f-385
        if (EventQueue.isDispatchThread() && !knowsSeats(active) && GraphDesk.holdsSeat(this)) {
            GraphDesk.seats(this);
            return;
        }
        List<String[]> stored = GraphDesk.seats(this);
        if (!stored.isEmpty()) {
            applySeats(stored);
            if (covered(active)) {
                return;
            }
            placeFresh();
            applySeats(stored);
            return;
        }
        placeFresh();
    }

    /**
     * The method clears the seats of the active layout.
     * Layered and radial clear their own seats. Any other active name clears force.
     * The other layouts stay. The model stays.
     */
    private void clearActive() {
        if ("layered".equals(active)) {
            layered.clearSeats();
            return;
        }
        if ("radial".equals(active)) {
            radial.clearSeats();
            return;
        }
        force.clearSeats();
    }

    /**
     * The method places the live model on the active layout.
     * The other layouts stay. Stored seats are not applied after the place.
     */
    private void placeFresh() {
        placeFresh(model);
    }

    /**
     * The method places one model on the active layout at the seated point size.
     * A null model places the live model.
     * Layered places that model.
     * Radial centers the selected intent when that model still has it, otherwise the first intent, and otherwise no intent.
     * Any other active name places force at the stored force point.
     * The other layouts stay. Stored seats are not applied after the place.
     *
     * @param source The source is the model to place. Null means the live model.
     */
    private void placeFresh(GraphModel source) {
        GraphModel use = source == null ? model : source;
        int points = typePoints;
        if ("layered".equals(active)) {
            layered.place(use, points);
            return;
        }
        if ("radial".equals(active)) {
            String center = selected;
            if (center == null || !use.hasIntent(center)) {
                List<String> ids = use.intentIds();
                center = ids.isEmpty() ? null : ids.get(0);
            }
            radial.place(use, center, points);
            return;
        }
        force.place(use, forceX, forceY, points);
    }

    /**
     * The method reports whether one layout holds every painted id.
     * An empty painted list returns false.
     * The first missing id returns false.
     * The seats are not written.
     *
     * @param layout The layout name is layered, force, or radial. Any other name is read as force.
     * @return The return value is true when every painted id is seated.
     */
    private boolean covered(String layout) {
        List<String> ids = paintedIds();
        if (ids.isEmpty()) {
            return false;
        }
        for (int i = 0; i < ids.size(); i++) {
            if (!placedOn(layout, ids.get(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * The method keeps a meat word with the intent that held it.
     * An intent row is returned as it stands. A null source returns the row as it stands.
     * A word with no home intent is returned as it stands. A home that is in the move list is returned as it stands.
     * A home missing from the fresh rows or from the prior rows is returned as it stands.
     * A home whose fresh seat matches its prior seat is returned as it stands.
     * Otherwise the word is shifted by the distance from the fresh home to the prior home.
     * The live seats are not written.
     *
     * @param source The source is the model that owns the word.
     * @param prior The prior rows are the seats before the fresh place.
     * @param fresh The fresh rows are the seats after the fresh place.
     * @param move The move list is the ids that take a new place.
     * @param row The row is the id, the x, and the y under test.
     * @return The return value is the row to keep, or the same row.
     */
    private String[] keptMeat(GraphModel source, List<String[]> prior, List<String[]> fresh,
            List<String> move, String[] row) {
        if (source == null || source.hasIntent(row[0])) {
            return row;
        }
        String home = source.tether(row[0]);
        if (home == null || move.contains(home)) {
            return row;
        }
        int[] freshHome = findSeat(fresh, home);
        int[] keptHome = findSeat(prior, home);
        if (freshHome == null || keptHome == null) {
            return row;
        }
        if (freshHome[0] == keptHome[0] && freshHome[1] == keptHome[1]) {
            return row;
        }
        int dx = keptHome[0] - freshHome[0];
        int dy = keptHome[1] - freshHome[1];
        return new String[] {
            row[0],
            Integer.toString(parseSeat(row[1]) + dx),
            Integer.toString(parseSeat(row[2]) + dy)
        };
    }

    /**
     * The method pulls a kept seat off a node it covers.
     * The pass count is the number of fresh rows.
     * A row that was not in the prior seats is skipped.
     * A row whose live seat is no longer the prior seat is skipped.
     * A row that covers another node seats that id's family at the fresh places.
     * A pass that seats nothing returns.
     * The fresh rows themselves are not rewritten.
     *
     * @param source The source is the model the spans are read from.
     * @param prior The prior rows are the seats before the fresh place.
     * @param fresh The fresh rows are the seats after the fresh place.
     */
    private void separateOverlaps(GraphModel source, List<String[]> prior, List<String[]> fresh) {
        int guard = fresh.size();
        for (int pass = 0; pass < guard; pass++) {
            boolean moved = false;
            for (int i = 0; i < fresh.size(); i++) {
                String[] row = fresh.get(i);
                if (row == null || row[0] == null || findSeat(prior, row[0]) == null) {
                    continue;
                }
                if (layoutX(row[0]) != findSeat(prior, row[0])[0]
                        || layoutY(row[0]) != findSeat(prior, row[0])[1]) {
                    continue;
                }
                if (!overlapsAnother(source, row[0])) {
                    continue;
                }
                seatFamily(source, row[0], fresh);
                moved = true;
            }
            if (!moved) {
                return;
            }
        }
    }

    /**
     * The method seats one id and its meat words at the fresh places.
     * The id is seated when the fresh rows hold it.
     * An intent then seats each meat word the fresh rows hold.
     * A word the fresh rows do not hold stays. A source that does not hold the id as an intent seats only the id.
     * The other families stay.
     *
     * @param source The source is the model that owns the meat words.
     * @param id The id is the intent or the word that overlapped.
     * @param fresh The fresh rows are the seats after the fresh place.
     */
    private void seatFamily(GraphModel source, String id, List<String[]> fresh) {
        int[] at = findSeat(fresh, id);
        if (at != null) {
            seatOn(active, id, at[0], at[1]);
        }
        if (source == null || !source.hasIntent(id)) {
            return;
        }
        List<String> words = source.meatWords(id);
        for (int i = 0; i < words.size(); i++) {
            int[] word = findSeat(fresh, words.get(i));
            if (word != null) {
                seatOn(active, words.get(i), word[0], word[1]);
            }
        }
    }

    /**
     * The method reports whether one id's box covers another node.
     * An id with no box returns false.
     * The home intent of an intent is that intent. The home of a meat word is the intent that holds it.
     * That home, including its meat words, is skipped.
     * Another intent's box, and each of that intent's meat words, can hit.
     * The id itself is not a hit. The seats are not moved.
     *
     * @param source The source is the model the boxes are read from.
     * @param id The id is the node that kept its prior seat.
     * @return The return value is true when one other box hits.
     */
    private boolean overlapsAnother(GraphModel source, String id) {
        int[] mine = spanOf(source, id);
        if (mine == null) {
            return false;
        }
        String home = source.hasIntent(id) ? id : source.tether(id);
        List<String> ids = source.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String intent = ids.get(i);
            if (home != null && home.equals(intent)) {
                continue;
            }
            if (!intent.equals(id) && hits(mine, spanOf(source, intent))) {
                return true;
            }
            List<String> words = source.meatWords(intent);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                if (word.equals(id)) {
                    continue;
                }
                if (hits(mine, spanOf(source, word))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The method returns the box of one seated id.
     * A null id returns null. An id the active layout does not hold returns null.
     * An intent gathers its reached count. A meat word gathers none.
     * The box is the glyph and the letters at the seated point size, placed on the layout point.
     * The four values are the left, the top, the right, and the bottom.
     * The seats are not moved.
     *
     * @param source The source tells an intent from a meat word.
     * @param id The id is an intent or a meat word.
     * @return The return value is that box, or null.
     */
    private int[] spanOf(GraphModel source, String id) {
        if (id == null || !placedOn(active, id)) {
            return null;
        }
        boolean intent = source.hasIntent(id);
        int reached = intent ? GraphSpan.gather(source, id) : 0;
        int[] box = GraphSpan.box(id, intent, reached, typePoints);
        int x = layoutX(id);
        int y = layoutY(id);
        return new int[] {x - box[0], y - box[2], x + box[1], y + box[3]};
    }

    /**
     * The method reports whether two boxes overlap.
     * A null box does not overlap.
     * Edges that only touch do not count.
     * The boxes are not changed.
     *
     * @param one The one box is left, top, right, and bottom.
     * @param two The two box is left, top, right, and bottom.
     * @return The return value is true when the interiors overlap.
     */
    private static boolean hits(int[] one, int[] two) {
        if (one == null || two == null) {
            return false;
        }
        return one[0] < two[2] && two[0] < one[2] && one[1] < two[3] && two[1] < one[3];
    }

    /**
     * The method copies seat rows.
     * A null list returns an empty list.
     * A null row is skipped. A row shorter than three fields is skipped. A null id is skipped.
     * Each kept row is a new three-field array of the id, the x, and the y.
     * The source rows are not changed.
     *
     * @param rows The rows are the seats to copy.
     * @return The return value is that copy.
     */
    private static List<String[]> copySeats(List<String[]> rows) {
        List<String[]> copy = new ArrayList<String[]>();
        if (rows == null) {
            return copy;
        }
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (row == null || row.length < 3 || row[0] == null) {
                continue;
            }
            copy.add(new String[] {row[0], row[1], row[2]});
        }
        return copy;
    }

    /**
     * The method finds one id in seat rows.
     * A null list returns null. A null id returns null.
     * A short row is skipped. The first matching id returns its x and its y.
     * A missing id returns null. The rows are not changed.
     *
     * @param rows The rows are the seats to search.
     * @param id The id is an intent or a meat word.
     * @return The return value is the x and the y, or null.
     */
    private static int[] findSeat(List<String[]> rows, String id) {
        if (rows == null || id == null) {
            return null;
        }
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (row == null || row.length < 3 || !id.equals(row[0])) {
                continue;
            }
            return new int[] {parseSeat(row[1]), parseSeat(row[2])};
        }
        return null;
    }

    /**
     * The method seats each stored row on the active layout.
     * A null row is skipped. A row shorter than three fields is skipped. A null id is skipped.
     * The x and the y are parsed. A value that is not an integer seats at 0.
     * The active layout is not cleared first. The other layouts stay.
     *
     * @param stored The stored rows are the id, the x, and the y.
     */
    private void applySeats(List<String[]> stored) {
        for (int i = 0; i < stored.size(); i++) {
            String[] row = stored.get(i);
            if (row == null || row.length < 3 || row[0] == null) {
                continue;
            }
            seatOn(active, row[0], parseSeat(row[1]), parseSeat(row[2]));
        }
    }

    /**
     * The method parses one seat coordinate.
     * A null value returns 0. A value that is not an integer returns 0.
     *
     * @param raw The raw value is the coordinate text.
     * @return The return value is that integer, or 0.
     */
    private static int parseSeat(String raw) {
        if (raw == null) {
            return 0;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    /**
     * The method reports whether one layout holds an id.
     * Layered and radial read their own layouts. Any other name reads force.
     * The seats are not written.
     *
     * @param layout The layout name is layered, force, or radial.
     * @param id The id is an intent or a meat word.
     * @return The return value is true when that layout has a seat for the id.
     */
    private boolean placedOn(String layout, String id) {
        if ("layered".equals(layout)) {
            return layered.placed(id);
        }
        if ("radial".equals(layout)) {
            return radial.placed(id);
        }
        return force.placed(id);
    }

    /**
     * The method seats one id on one named layout.
     * Layered and radial write their own layouts. Any other name writes force.
     * A null id is not seated. The other layouts stay. The picture is not repainted.
     *
     * @param layout The layout name is layered, force, or radial.
     * @param id The id is an intent or a meat word.
     * @param px The px is the horizontal seat.
     * @param py The py is the vertical seat.
     */
    private void seatOn(String layout, String id, int px, int py) {
        if ("layered".equals(layout)) {
            layered.seat(id, px, py);
            return;
        }
        if ("radial".equals(layout)) {
            radial.seat(id, px, py);
            return;
        }
        force.seat(id, px, py);
    }

    /**
     * The mark paints the graph name on the east of the bar.
     * The ground is a red gradient. The rim is orange. The letters are the constant name.
     * A type-size change follows the pane. The name is not edited.
     */
    private final class GraphMark extends JComponent {

        /**
         * The method returns the size of the name at the seated point size.
         * The width is the name width plus 16, and at least 176.
         * The height is the font height plus 8, and at least 24.
         * The mark is not painted.
         *
         * @return The return value is that size.
         */
        @Override
        public Dimension getPreferredSize() {
            Font font = new Font(Font.SANS_SERIF, Font.PLAIN, typePoints);
            FontMetrics metrics = getFontMetrics(font);
            int wide = metrics.stringWidth(LABEL) + 16;
            int high = metrics.getHeight() + 8;
            if (wide < 176) {
                wide = 176;
            }
            if (high < 24) {
                high = 24;
            }
            return new Dimension(wide, high);
        }

        /**
         * The method paints the mark.
         * The ground is a vertical gradient from {@code 0x994444} to {@code 0x662E2E}, in a round rectangle of radius 8.
         * The rim is {@code 0xFF6600}, inset by one pixel.
         * The name is {@code 0xE0F4FF}, sans serif, plain, at the seated point size, eight pixels from the left and centered on the height.
         * A width or a height below 1 is painted as 1. The graphics Swing passed in are used. The name is not changed.
         *
         * @param graphics The graphics Swing passed for this mark.
         */
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics;
            int width = Math.max(1, getWidth());
            int height = Math.max(1, getHeight());
            g.setPaint(new GradientPaint(0, 0, new Color(0x994444), 0, height, new Color(0x662E2E)));
            g.fillRoundRect(0, 0, width, height, 8, 8);
            g.setColor(new Color(0xFF6600));
            g.drawRoundRect(0, 0, width - 1, height - 1, 8, 8);
            g.setColor(new Color(0xE0F4FF));
            Font font = new Font(Font.SANS_SERIF, Font.PLAIN, typePoints);
            g.setFont(font);
            FontMetrics metrics = g.getFontMetrics(font);
            int baseline = (height + metrics.getAscent() - metrics.getDescent()) / 2;
            g.drawString(LABEL, 8, baseline);
        }
    }

    /**
     * The row is the center of the pane.
     * It lays the picture scroll, the divider, and the inspector column side by side.
     * The divider chooses the picture width. This row does not change that share.
     * The pending row stays on the south of the inspector column.
     */
    private final class ShareRow extends JPanel {

        private final JScrollPane pictureScroll;
        private final JScrollPane inspectorScroll;
        private final JPanel inspectorColumn;

        /**
         * The method builds the picture scroll, the inspector scroll, and the inspector column.
         * The layout is null. The row is not opaque.
         * Both scrolls show a bar when the child is larger than the view, and neither has a border.
         * The picture viewport scrolls in simple mode, so a blit does not carry the portal frame.
         * The picture viewport is opaque and the ground is {@code 0x0C0C0C}. The picture takes the wheel.
         * The inspector scroll can take focus. Its viewport is opaque and the ground is {@code 0x2A1B42}.
         * A press on the inspector asks that scroll for the focus. The selection is not changed by that press.
         * The inspector column is opaque on that same ground, with the scroll in the center and the pending row on the south.
         * The picture scroll, the divider, and the column are added. The bounds wait for a layout.
         */
        private ShareRow() {
            setOpaque(false);
            setLayout(null);
            pictureScroll = new JScrollPane(picture);
            pictureScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            pictureScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
            // A blit scroll would carry the portal frame with the picture.
            pictureScroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
            pictureScroll.setBorder(null);
            pictureScroll.setOpaque(false);
            pictureScroll.getViewport().setOpaque(true);
            pictureScroll.getViewport().setBackground(new Color(0x0C0C0C));
            // @aa-sdd L40 aetheris-plan-f-431.001.md FINESSE:f-431
            picture.seatWheel(pictureScroll);
            inspectorScroll = new JScrollPane(inspector);
            inspectorScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            inspectorScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
            inspectorScroll.setBorder(null);
            inspectorScroll.setFocusable(true);
            inspectorScroll.setRequestFocusEnabled(true);
            inspectorScroll.setOpaque(false);
            inspectorScroll.getViewport().setOpaque(true);
            inspectorScroll.getViewport().setBackground(new Color(0x2A1B42));
            inspector.addMouseListener(new MouseAdapter() {
                /**
                 * The method asks the inspector scroll for the focus.
                 * The selection is not changed. The press point is not read.
                 *
                 * @param event The event is the press on the inspector.
                 */
                @Override
                public void mousePressed(MouseEvent event) {
                    inspectorScroll.requestFocusInWindow();
                }
            });
            inspectorColumn = new JPanel(new BorderLayout());
            inspectorColumn.setOpaque(true);
            inspectorColumn.setBackground(new Color(0x2A1B42));
            inspectorColumn.add(inspectorScroll, BorderLayout.CENTER);
            // @aa-sdd L40 aetheris-plan-f-371.001.md FINESSE:f-371
            inspectorColumn.add(pendingLabel, BorderLayout.SOUTH);
            add(pictureScroll);
            add(divider);
            add(inspectorColumn);
        }

        /**
         * The method returns a fixed preferred size.
         * The width is 640. The height is 420.
         * The children are not measured.
         *
         * @return The return value is that size.
         */
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(640, 420);
        }

        /**
         * The method lays the picture, the divider, and the inspector across the row.
         * The picture width is the divider's edge for this span.
         * The divider breadth is the divider constant, and no wider than the span.
         * The inspector takes what remains, and never less than zero.
         * The picture starts at the left. The divider follows it. The inspector column takes the rest.
         * Each child is as tall as the row. The divider share is not changed.
         */
        @Override
        public void doLayout() {
            int span = getWidth();
            int height = getHeight();
            int pictureWidth = divider.pictureEdge(span);
            int bar = GraphDivider.BREADTH;
            if (bar > span) {
                bar = span;
            }
            int inspectorWidth = span - pictureWidth - bar;
            if (inspectorWidth < 0) {
                inspectorWidth = 0;
            }
            pictureScroll.setBounds(0, 0, pictureWidth, height);
            divider.setBounds(pictureWidth, 0, bar, height);
            inspectorColumn.setBounds(pictureWidth + bar, 0, inspectorWidth, height);
        }
    }
}
/*****************************************************************************************
 * End of Class: GraphPane.java 122026
 ****************************************************************************************/

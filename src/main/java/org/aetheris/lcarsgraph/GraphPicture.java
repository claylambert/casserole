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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Paint;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.yaml.snakeyaml.Yaml;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * The picture paints one graph back to front.
 * Hints do not move a coordinate.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1474 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
// @aa-sdd L40 aetheris-plan-f-309.001.md FINESSE:f-309
// @aa-sdd L40 aetheris-plan-f-313.001.md FINESSE:f-313
// @aa-sdd L40 aetheris-plan-f-314.001.md FINESSE:f-314
// @aa-sdd L40 aetheris-plan-f-317.001.md FINESSE:f-317
// @aa-sdd L40 aetheris-plan-f-318.001.md FINESSE:f-318
// @aa-sdd L40 aetheris-plan-f-319.001.md FINESSE:f-319
// @aa-sdd L40 aetheris-plan-f-320.001.md FINESSE:f-320
// @aa-sdd L40 aetheris-plan-f-321.001.md FINESSE:f-321
// @aa-sdd L40 aetheris-plan-f-322.001.md FINESSE:f-322
public final class GraphPicture extends JComponent { // @aa-sdd PK-1486 PK-1487 PK-1492 PK-1493 PK-1494 PK-1499 PK-1502 PK-1503 PK-1506 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md

    private static final Color GROUND = new Color(0x0C0C0C);
    private static final Color FIELD = new Color(0x121212);
    private static final Color FRAME = new Color(0xFF6600);
    private static final Color SELECT = new Color(0x00D7FF);
    private static final Color CHIP_FILL = new Color(0xE4DED6);
    private static final Color CHIP_EDGE = new Color(0xC8C2B8);
    private static final Color JOIN = new Color(0xFFC14D);
    /** A dotted referent edge wears this ink. It is not a relation and not the selection. */
    private static final Color REFERENT = new Color(0xE7E1FF);
    private static final Color LETTER = new Color(0xE0F4FF);
    private static final String[] RING = {
        "#6B93FF", "#E879F9", "#00C853", "#D9F26A", "#A07BFF", "#67E8F9"
    };
    /** The first six match the ring. A spent walk returns to the first of these. */
    private static final String[] PALETTE = {
        "#6B93FF", "#E879F9", "#00C853", "#D9F26A", "#A07BFF", "#67E8F9",
        "#73AEFF", "#F0A202", "#00FF66", "#2E86FF", "#FFFF55", "#C0DEFF",
        "#E05E5E", "#FF8E6B", "#BF7836", "#FFB347", "#FFD400", "#BFFF00",
        "#7DFF4A", "#6BFFA1", "#3DDC97", "#24FF8A", "#24FFC5", "#00BFB2",
        "#24FFFF", "#3696BF", "#B647FF", "#F047FF", "#FF47C5", "#FF478B"
    };
    private static final int LEGIBLE = 32;
    /** Displayed 100 paints at the size the dial used to call 50. The dial still reads 100. */
    static final int ZOOM_BASIS = 200;
    /** A graph edge is 2 screen pixels. The node layer scales by zoom / ZOOM_BASIS. */
    static final float EDGE_PX = 2f;
    /** A bare meat glyph keeps this share of its lifted span. Twenty-one percent leaves the canvas. */
    private static final int MEAT_KEEP = 79;
    private static final String PAGE_TEXT = "#F0A202";
    private static final String[] RELATIONS = {
        "supports", "refines", "contains", "pulls against"
    };
    private static final int ORIGIN_X = 220;
    private static final int ORIGIN_Y = 160;

    private final GraphPane pane;
    private boolean antialias;
    private boolean textAntialias;
    private String dragId;
    /** Ctrl or command on the press. That hold scrolls the picture. A plain press does not. */
    private boolean canvasHold;
    private int pressScreenX;
    private int pressScreenY;
    private int lastPhysicalX;
    private int lastPhysicalY;
    private int coastX;
    private int coastY;
    private Timer coast;
    private Timer placeClick;
    private boolean focusPress;
    private int pendingX;
    private int pendingY;
    private boolean frameHeld;
    private int heldPanX;
    private int heldPanY;
    private int heldShiftX;
    private int heldShiftY;
    private int heldGrownW;
    private int heldGrownH;
    private int heldViewX;
    private int heldViewY;
    private boolean heldView;
    private String closeFor;
    private final List<String> closeIds = new ArrayList<String>();
    private final List<Integer> closeX = new ArrayList<Integer>();
    private final List<Integer> closeY = new ArrayList<Integer>();
    private final List<Boolean> closeHeld = new ArrayList<Boolean>();
    private boolean dragging;
    private volatile int panX;
    private volatile int panY;
    private volatile int shiftX;
    private volatile int shiftY;
    private volatile int grownWide;
    private volatile int grownHigh;
    private volatile int canvasWide = 640;
    private volatile int canvasHigh = 480;
    private volatile int zoomPercent = 100;
    private volatile int measureWalks;
    private volatile Map<String, Integer> postedReach;
    /** The tab is up and the read has not posted. A size question does not fit. */
    private volatile boolean shellHolding;
    /** The field already painted off the event thread. The event thread blits this image. */
    private volatile BufferedImage plate;
    /** Device pixels per user pixel in the plate. One means the plate matches the component. */
    private volatile double plateScale = 1d;
    /** A plate is already queued. Another repaint does not queue a second one. */
    private volatile boolean plateAsked;
    /** A later plate is needed. The painter sees this when the current plate finishes. */
    private volatile boolean plateDirty;
    /** How many plates this picture has painted. The event thread does not move this. */
    private volatile int platePaints;
    /** One measure is already on the picture lane. Layout does not enqueue another. */
    private volatile boolean measureAsked;
    /** Counts a gather. The event thread does not move this. */
    private static volatile int gatherWalks;
    private Map<String, String> paintHex;
    private Map<String, String> paintRelation;
    private int paletteReuse;
    /** The last palette index handed to a non-mood intent. -1 means none yet. */
    private int paletteAt = -1;
    private int paletteSpan = configuredSpan();
    private boolean sealing;
    private Runnable paletteAsk;
    /** Colors this picture stored. Relation ink still walks the earlier well. */
    private final Map<String, String> paletteOwned = new HashMap<String, String>();
    private static final int PALETTE_CAP = 100;
    private static volatile int yamlSpan = -1;
    private int typePoints = 20;
    private JMenuItem excludeItem;
    private JMenuItem colorItem;

    public GraphPicture(GraphPane pane) {
        this.pane = pane;
        setOpaque(true);
        setToolTipText("The drop keeps the position");
        coast = new Timer(32, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                coastStep();
            }
        });
        coast.setRepeats(true);
        int gap = 500;
        Object clickGap = Toolkit.getDefaultToolkit().getDesktopProperty("awt.multiClickInterval");
        if (clickGap instanceof Integer) {
            gap = ((Integer) clickGap).intValue() + 80;
        }
        placeClick = new Timer(gap, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                pane.click(pendingX, pendingY);
            }
        });
        placeClick.setRepeats(false);
        JPopupMenu menu = new JPopupMenu();
        excludeItem = new JMenuItem("Exclude");
        JMenuItem exclude = excludeItem;
        exclude.setToolTipText("Exclude. Seat E on the cards this intent names.");
        exclude.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                pane.excludeSelected();
            }
        });
        colorItem = new JMenuItem("Color");
        JMenuItem color = colorItem;
        color.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                pane.colorSelected();
            }
        });
        menu.add(exclude);
        menu.add(color);
        MouseAdapter pointer = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (SwingUtilities.isRightMouseButton(event)) {
                    String hit = intentAt(laid(event.getX()), laid(event.getY()));
                    if (hit == null) {
                        return;
                    }
                    pane.select(hit);
                    if (pane.model().excluded(hit)) {
                        exclude.setText("Include");
                        exclude.setToolTipText("Include. Seat I on the cards this include releases.");
                    } else {
                        exclude.setText("Exclude");
                        exclude.setToolTipText("Exclude. Seat E on the cards this intent names.");
                    }
                    menu.show(GraphPicture.this, event.getX(), event.getY());
                    return;
                }
                if (placeClick != null) {
                    placeClick.stop();
                }
                if (event.getClickCount() >= 2) {
                    String hit = intentAt(laid(event.getX()), laid(event.getY()));
                    if (hit != null) {
                        focusPress = true;
                        dragging = false;
                        dragId = null;
                        canvasHold = false;
                        stopCoast();
                        pane.focusIntent(hit);
                        return;
                    }
                }
                Point at = pointer(event);
                pressScreenX = at.x;
                pressScreenY = at.y;
                lastPhysicalX = at.x;
                lastPhysicalY = at.y;
                dragId = nodeAt(laid(event.getX()), laid(event.getY()));
                dragging = false;
                stopCoast();
                // Ctrl and command match the pick's extra key on each side.
                // Rust treats command as that key. Java's command key is meta.
                canvasHold = event.isControlDown() || event.isMetaDown();
                if (canvasHold) {
                    dragId = null;
                }
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (SwingUtilities.isRightMouseButton(event)) {
                    return;
                }
                Point at = pointer(event);
                int physicalX = at.x;
                int physicalY = at.y;
                if (Math.abs(physicalX - pressScreenX) + Math.abs(physicalY - pressScreenY) > 3) {
                    dragging = true;
                }
                if (!dragging) {
                    return;
                }
                int ddx = physicalX - lastPhysicalX;
                int ddy = physicalY - lastPhysicalY;
                lastPhysicalX = physicalX;
                lastPhysicalY = physicalY;
                if (!canvasHold && dragId != null) {
                    follow(dragId, ddx, ddy);
                    armCoast(physicalX, physicalY);
                } else if (canvasHold) {
                    stopCoast();
                    panView(ddx, ddy);
                }
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (SwingUtilities.isRightMouseButton(event)) {
                    return;
                }
                stopCoast();
                if (focusPress) {
                    focusPress = false;
                    dragId = null;
                    dragging = false;
                    return;
                }
                if (!dragging) {
                    int x = laid(event.getX());
                    int y = laid(event.getY());
                    boolean more = event.isControlDown();
                    if (pane.page() == 10 && !more && intentAt(x, y) != null) {
                        pendingX = x;
                        pendingY = y;
                        placeClick.restart();
                    } else if (pane.page() == 10 && !more) {
                        pane.click(x, y);
                    } else {
                        // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
                        aim(x, y, more);
                    }
                } else if (dragId != null) {
                    if (!pane.focused()) {
                        pane.keepSeats();
                    }
                    repaint();
                }
                dragId = null;
                dragging = false;
                canvasHold = false;
            }
        };
        addMouseListener(pointer);
        addMouseMotionListener(pointer);
    }

    /**
     * The method moves one dragged node with the pointer.
     * The move stays on the event thread.
     * A second thread would put the pointer behind a hop.
     * The picture thread places a generation. It does not drag.
     *
     * @param id The id is the dragged node.
     * @param ddx The ddx is the pointer move in viewport pixels.
     * @param ddy The ddy is the pointer move in viewport pixels.
     */
    private void follow(String id, int ddx, int ddy) {
        int lx = uncomp(ddx);
        int ly = uncomp(ddy);
        if (lx != 0 || ly != 0) {
            if (pane.focused()) {
                shiftClose(id, lx, ly);
            } else {
                pane.nudge(id, lx, ly);
            }
        }
        reveal(id);
    }

    /**
     * The method keeps the dragged node inside the viewport.
     * A move that crosses the edge scrolls that axis.
     * A margin that grows keeps the same screen seat.
     *
     * @param id The id is the dragged node.
     */
    private void reveal(String id) {
        int cxBefore = comp(spotX(id));
        int cyBefore = comp(spotY(id));
        // A walk paints the measured size. The drag still fits the virtual space on this event.
        // A posted picture fits once for this drag. Layout does not fit on every size question.
        // @aa-sdd L40 aetheris-plan-f-389.001.md FINESSE:f-389
        if (walkPaints() || postedReach != null) {
            Map<String, Integer> reach = postedReach;
            if (reach == null) {
                reach = new HashMap<String, Integer>();
            }
            fit(pane.model(), reach);
        }
        Dimension size = getPreferredSize();
        int cx = comp(spotX(id));
        int cy = comp(spotY(id));
        JViewport port = port();
        if (port == null) {
            applySize(size);
            repaint();
            return;
        }
        int vx = port.getViewPosition().x + (cx - cxBefore);
        int vy = port.getViewPosition().y + (cy - cyBefore);
        int vpw = port.getWidth();
        int vph = port.getHeight();
        if (vpw < 1 || vph < 1) {
            applySize(size);
            repaint();
            return;
        }
        int edge = 4;
        int screenX = cx - vx;
        int screenY = cy - vy;
        if (vpw > edge * 2) {
            if (screenX < edge) {
                vx = cx - edge;
            } else if (screenX > vpw - edge) {
                vx = cx - (vpw - edge);
            }
        }
        if (vph > edge * 2) {
            if (screenY < edge) {
                vy = cy - edge;
            } else if (screenY > vph - edge) {
                vy = cy - (vph - edge);
            }
        }
        int wide = size.width;
        int high = size.height;
        if (vx + vpw > wide) {
            wide = vx + vpw;
        }
        if (vy + vph > high) {
            high = vy + vph;
        }
        if (vx < 0) {
            vx = 0;
        }
        if (vy < 0) {
            vy = 0;
        }
        Dimension next = new Dimension(wide, high);
        applySize(next);
        int maxX = Math.max(0, next.width - vpw);
        int maxY = Math.max(0, next.height - vph);
        if (vx > maxX) {
            vx = maxX;
        }
        if (vy > maxY) {
            vy = maxY;
        }
        if (vx != port.getViewPosition().x || vy != port.getViewPosition().y) {
            port.setViewPosition(new Point(vx, vy));
        }
        repaint();
    }

    private void panView(int ddx, int ddy) {
        pane.dropHeldView();
        JViewport port = port();
        if (port == null) {
            panX += ddx;
            panY += ddy;
            repaint();
            return;
        }
        Dimension size = getPreferredSize();
        int vpw = Math.max(port.getWidth(), 1);
        int vph = Math.max(port.getHeight(), 1);
        int maxX = Math.max(0, size.width - vpw);
        int maxY = Math.max(0, size.height - vph);
        int nx = port.getViewPosition().x - ddx;
        int ny = port.getViewPosition().y - ddy;
        if (nx < 0) {
            nx = 0;
        }
        if (ny < 0) {
            ny = 0;
        }
        if (nx > maxX) {
            nx = maxX;
        }
        if (ny > maxY) {
            ny = maxY;
        }
        port.setViewPosition(new Point(nx, ny));
        repaint();
    }

    private void armCoast(int physicalX, int physicalY) {
        JViewport port = port();
        coastX = 0;
        coastY = 0;
        if (port == null || dragId == null) {
            stopCoast();
            return;
        }
        int vpw = port.getWidth();
        int vph = port.getHeight();
        if (vpw > 0) {
            if (physicalX < 0) {
                coastX = -1;
            } else if (physicalX >= vpw) {
                coastX = 1;
            }
        }
        if (vph > 0) {
            if (physicalY < 0) {
                coastY = -1;
            } else if (physicalY >= vph) {
                coastY = 1;
            }
        }
        if (coastX == 0 && coastY == 0) {
            stopCoast();
            return;
        }
        if (!coast.isRunning()) {
            coast.start();
        }
    }

    private void coastStep() {
        if (!dragging || dragId == null || (coastX == 0 && coastY == 0)) {
            stopCoast();
            return;
        }
        follow(dragId, coastX * 16, coastY * 16);
    }

    private void stopCoast() {
        coastX = 0;
        coastY = 0;
        if (coast != null && coast.isRunning()) {
            coast.stop();
        }
    }

    /**
     * The method returns the picture to the origin.
     * A reset uses this seat.
     * The grown canvas stays, so the view can still scroll.
     */
    void home() {
        stopCoast();
        pane.dropHeldView();
        if (placeClick != null) {
            placeClick.stop();
        }
        frameHeld = false;
        shiftX = 0;
        shiftY = 0;
        panX = 0;
        panY = 0;
        // @aa-sdd L40 aetheris-plan-f-336.001.md FINESSE:f-336
        int wide = getWidth();
        int high = getHeight();
        if (wide > grownWide) {
            grownWide = wide;
        }
        if (high > grownHigh) {
            grownHigh = high;
        }
        JViewport port = port();
        if (port != null) {
            port.setViewPosition(new Point(0, 0));
        }
    }

    /**
     * The method seats a reset picture in the viewport.
     * The grown canvas stays.
     * The cluster sits in the middle when the viewport has a size.
     * A node that sits outside that view stays on the canvas.
     * A drag of the canvas can bring that node in.
     */
    void resetFrame() {
        home();
        centerCluster();
        openOffView();
    }

    /**
     * The method grows the canvas so a node outside the viewport can be dragged in.
     * The grown canvas does not shrink.
     * The component takes that size, so the scroll is not stuck on the viewport.
     */
    private void openOffView() {
        JViewport port = port();
        fit();
        int farX = canvasWide;
        int farY = canvasHigh;
        if (port != null && port.getWidth() > 0 && port.getHeight() > 0) {
            int vpw = port.getWidth();
            int vph = port.getHeight();
            int margin = 32;
            Point view = port.getViewPosition();
            int[] far = new int[] {farX, farY};
            reachOff(view, vpw, vph, margin, far);
            farX = far[0];
            farY = far[1];
        }
        if (farX > canvasWide) {
            canvasWide = farX;
        }
        if (farY > canvasHigh) {
            canvasHigh = farY;
        }
        if (canvasWide > grownWide) {
            grownWide = canvasWide;
        }
        if (canvasHigh > grownHigh) {
            grownHigh = canvasHigh;
        }
        Dimension size = new Dimension(canvasWide, canvasHigh);
        applySize(size);
        if (port == null) {
            return;
        }
        port.setViewSize(size);
        int maxX = canvasWide - port.getWidth();
        int maxY = canvasHigh - port.getHeight();
        if (maxX < 0) {
            maxX = 0;
        }
        if (maxY < 0) {
            maxY = 0;
        }
        Point at = port.getViewPosition();
        int vx = at.x;
        int vy = at.y;
        if (vx < 0) {
            vx = 0;
        }
        if (vy < 0) {
            vy = 0;
        }
        if (vx > maxX) {
            vx = maxX;
        }
        if (vy > maxY) {
            vy = maxY;
        }
        if (vx != at.x || vy != at.y) {
            port.setViewPosition(new Point(vx, vy));
        }
    }

    /**
     * The method extends the canvas past each node that sits outside the viewport.
     * A node already inside the view does not grow the canvas.
     *
     * @param view The view is the viewport offset.
     * @param vpw The vpw is the viewport width.
     * @param vph The vph is the viewport height.
     * @param margin The margin is the pixels kept inside the view.
     * @param far The far pair receives the canvas width and height.
     */
    private void reachOff(Point view, int vpw, int vph, int margin, int[] far) {
        GraphModel model = pane.model();
        if (model == null) {
            return;
        }
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (pane.shown(id)) {
                reachOne(id, view, vpw, vph, margin, far);
            }
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                if (pane.shown(word)) {
                    reachOne(word, view, vpw, vph, margin, far);
                }
            }
        }
    }

    /**
     * The method extends the canvas so this node can sit inside the viewport.
     *
     * @param id The id is the shown node.
     * @param view The view is the viewport offset.
     * @param vpw The vpw is the viewport width.
     * @param vph The vph is the viewport height.
     * @param margin The margin is the pixels kept inside the view.
     * @param far The far pair receives the canvas width and height.
     */
    private void reachOne(String id, Point view, int vpw, int vph, int margin, int[] far) {
        int sx = spotX(id) * zoomPercent / ZOOM_BASIS;
        int sy = spotY(id) * zoomPercent / ZOOM_BASIS;
        int screenX = sx - view.x;
        int screenY = sy - view.y;
        if (screenX >= 0 && screenY >= 0 && screenX < vpw && screenY < vph) {
            return;
        }
        int needX = sx + margin;
        int needY = sy + margin;
        int intoX = sx - margin + vpw;
        int intoY = sy - margin + vph;
        if (needX > far[0]) {
            far[0] = needX;
        }
        if (intoX > far[0]) {
            far[0] = intoX;
        }
        if (needY > far[1]) {
            far[1] = needY;
        }
        if (intoY > far[1]) {
            far[1] = intoY;
        }
    }

    /**
     * The method remembers the zoomed-out frame.
     * A later double-click keeps this frame.
     */
    void holdFrame() {
        if (frameHeld) {
            return;
        }
        frameHeld = true;
        heldPanX = panX;
        heldPanY = panY;
        heldShiftX = shiftX;
        heldShiftY = shiftY;
        heldGrownW = grownWide;
        heldGrownH = grownHigh;
        heldView = false;
        JViewport port = port();
        if (port != null) {
            Point at = port.getViewPosition();
            heldViewX = at.x;
            heldViewY = at.y;
            heldView = true;
        }
    }

    /**
     * The method seats the closer picture on the focused intent.
     * The zoom stays where the user set it.
     * A showing viewport puts that intent at the center.
     */
    // @aa-sdd L40 aetheris-plan-f-359.001.md FINESSE:f-359
    void frameFocus() {
        String id = pane.focusId();
        if (id == null) {
            return;
        }
        JViewport port = port();
        if (port != null && port.getWidth() > 0 && port.getHeight() > 0) {
            int zx = spotX(id) * zoomPercent / ZOOM_BASIS;
            int zy = spotY(id) * zoomPercent / ZOOM_BASIS;
            int vx = zx - port.getWidth() / 2;
            int vy = zy - port.getHeight() / 2;
            if (vx < 0) {
                panX = panX + (port.getWidth() / 2 - zx) * ZOOM_BASIS / zoomPercent;
                zx = spotX(id) * zoomPercent / ZOOM_BASIS;
                vx = zx - port.getWidth() / 2;
            }
            if (vy < 0) {
                panY = panY + (port.getHeight() / 2 - zy) * ZOOM_BASIS / zoomPercent;
                zy = spotY(id) * zoomPercent / ZOOM_BASIS;
                vy = zy - port.getHeight() / 2;
            }
            if (vx < 0) {
                vx = 0;
            }
            if (vy < 0) {
                vy = 0;
            }
            port.setViewPosition(new Point(vx, vy));
        }
        revalidate();
        repaint();
    }

    /**
     * The method returns the frame from before the double-click.
     * The zoom stays where the user set it.
     */
    // @aa-sdd L40 aetheris-plan-f-359.001.md FINESSE:f-359
    void restoreFrame() {
        dropCluster();
        if (!frameHeld) {
            return;
        }
        panX = heldPanX;
        panY = heldPanY;
        shiftX = heldShiftX;
        shiftY = heldShiftY;
        grownWide = heldGrownW;
        grownHigh = heldGrownH;
        frameHeld = false;
        JViewport port = port();
        if (port != null && heldView) {
            port.setViewPosition(new Point(heldViewX, heldViewY));
        }
        revalidate();
        repaint();
    }

    /**
     * The method forgets a held frame.
     * A reset lays the picture out from the origin.
     */
    void dropFrame() {
        frameHeld = false;
        dropCluster();
    }

    /**
     * The method forgets the close ring.
     * The next closer picture seats the doors again.
     */
    void dropCluster() {
        closeFor = null;
        closeIds.clear();
        closeX.clear();
        closeY.clear();
        closeHeld.clear();
    }

    /**
     * The method seats the opening ring when the closer picture has none.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    void openClose() {
        ensureClose();
    }

    /**
     * The method reads one horizontal seat on the close canvas.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that seat.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    int closeX(String id) {
        return closeSeat(id, true);
    }

    /**
     * The method reads one vertical seat on the close canvas.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that seat.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    int closeY(String id) {
        return closeSeat(id, false);
    }

    /**
     * The method lays the closer picture out with one layout.
     * The focused intent stays where the picture already put it.
     * The stored seats stay on the open layout.
     *
     * @param name The name is layered, force, or radial.
     * @param focus The focus is the open intent.
     * @param anchorX The anchorX is the focused intent's horizontal seat.
     * @param anchorY The anchorY is the focused intent's vertical seat.
     * @param token The token is the wave that started this choice.
     * @param post True when the seats land on the event thread.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    void layFocus(String name, String focus, int anchorX, int anchorY, int token, boolean post) {
        if (!pane.focusLive(token, name, focus)) {
            return;
        }
        GraphModel copy = pane.shownCopy();
        int points = pane.typePoints();
        final Map<String, Integer> xs = new HashMap<String, Integer>();
        final Map<String, Integer> ys = new HashMap<String, Integer>();
        if ("layered".equals(name)) {
            LayeredLayout layout = new LayeredLayout();
            layout.place(copy, points);
            shift(copy, layout, anchorX - layout.x(focus), anchorY - layout.y(focus), xs, ys);
        } else if ("radial".equals(name)) {
            RadialLayout layout = new RadialLayout();
            layout.place(copy, focus, points);
            shift(copy, layout, anchorX - layout.x(focus), anchorY - layout.y(focus), xs, ys);
        } else if ("force".equals(name)) {
            ForceLayout layout = new ForceLayout();
            layout.place(copy, 0, 0, points);
            shift(copy, layout, anchorX - layout.x(focus), anchorY - layout.y(focus), xs, ys);
        } else {
            return;
        }
        if (!pane.focusLive(token, name, focus)) {
            return;
        }
        Runnable apply = new Runnable() {
            @Override
            public void run() {
                if (!pane.focusLive(token, name, focus)) {
                    return;
                }
                seatFocus(xs, ys);
                // @aa-sdd L40 aetheris-plan-f-373.001.md FINESSE:f-373
                centerCluster();
                revalidate();
                repaint();
                pane.strip().sync();
            }
        };
        if (post && !EventQueue.isDispatchThread()) {
            SwingUtilities.invokeLater(apply);
            return;
        }
        apply.run();
    }

    private void shift(GraphModel copy, LayeredLayout layout, int dx, int dy,
            Map<String, Integer> xs, Map<String, Integer> ys) {
        List<String> ids = copy.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            xs.put(id, Integer.valueOf(layout.x(id) + dx));
            ys.put(id, Integer.valueOf(layout.y(id) + dy));
            List<String> words = copy.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                xs.put(word, Integer.valueOf(layout.x(word) + dx));
                ys.put(word, Integer.valueOf(layout.y(word) + dy));
            }
        }
    }

    private void shift(GraphModel copy, ForceLayout layout, int dx, int dy,
            Map<String, Integer> xs, Map<String, Integer> ys) {
        List<String> ids = copy.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            xs.put(id, Integer.valueOf(layout.x(id) + dx));
            ys.put(id, Integer.valueOf(layout.y(id) + dy));
            List<String> words = copy.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                xs.put(word, Integer.valueOf(layout.x(word) + dx));
                ys.put(word, Integer.valueOf(layout.y(word) + dy));
            }
        }
    }

    private void shift(GraphModel copy, RadialLayout layout, int dx, int dy,
            Map<String, Integer> xs, Map<String, Integer> ys) {
        List<String> ids = copy.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            xs.put(id, Integer.valueOf(layout.x(id) + dx));
            ys.put(id, Integer.valueOf(layout.y(id) + dy));
            List<String> words = copy.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                xs.put(word, Integer.valueOf(layout.x(word) + dx));
                ys.put(word, Integer.valueOf(layout.y(word) + dy));
            }
        }
    }

    private void seatFocus(Map<String, Integer> xs, Map<String, Integer> ys) {
        if (!pane.focused()) {
            return;
        }
        ensureClose();
        for (Map.Entry<String, Integer> entry : xs.entrySet()) {
            String id = entry.getKey();
            Integer y = ys.get(id);
            if (id == null || y == null) {
                continue;
            }
            int index = closeIds.indexOf(id);
            if (index < 0) {
                putClose(id, entry.getValue().intValue(), y.intValue(), false);
                continue;
            }
            closeX.set(index, entry.getValue());
            closeY.set(index, y);
            closeHeld.set(index, Boolean.FALSE);
        }
    }

    private void applySize(Dimension size) {
        if (size.width > grownWide) {
            grownWide = size.width;
        }
        if (size.height > grownHigh) {
            grownHigh = size.height;
        }
        if (getWidth() == size.width && getHeight() == size.height) {
            return;
        }
        setPreferredSize(size);
        JViewport held = port();
        if (held != null) {
            held.setViewSize(size);
        } else {
            setSize(size);
        }
        revalidate();
    }

    /**
     * The method seats a saved viewport.
     * The canvas grows so that offset is legal.
     * Zoom stays on the picture.
     *
     * @param x The x value is the horizontal viewport offset.
     * @param y The y value is the vertical viewport offset.
     */
    void seatView(int x, int y) {
        JViewport port = port();
        if (port == null) {
            return;
        }
        int sx = x < 0 ? 0 : x;
        int sy = y < 0 ? 0 : y;
        placeView(port, sx, sy);
    }

    /**
     * The method reads the pointer in viewport pixels.
     * A scroll of the picture does not move that point.
     * A hidden picture uses the component point minus the view.
     *
     * @param event The event is the pointer event.
     * @return The return value is that point.
     */
    private Point pointer(MouseEvent event) {
        JViewport held = port();
        if (held != null && isShowing() && held.isShowing()) {
            Point origin = held.getLocationOnScreen();
            return new Point(event.getXOnScreen() - origin.x, event.getYOnScreen() - origin.y);
        }
        return new Point(event.getX() - viewX(), event.getY() - viewY());
    }

    private JViewport port() {
        if (getParent() instanceof JViewport) {
            return (JViewport) getParent();
        }
        return null;
    }

    private int viewX() {
        JViewport port = port();
        if (port == null) {
            return 0;
        }
        return port.getViewPosition().x;
    }

    private int viewY() {
        JViewport port = port();
        if (port == null) {
            return 0;
        }
        return port.getViewPosition().y;
    }

    private int comp(int spot) {
        return (int) Math.round(spot * (zoomPercent / (double) ZOOM_BASIS));
    }

    private int uncomp(int pixel) {
        return (int) Math.round(pixel * ((double) ZOOM_BASIS / zoomPercent));
    }

    public boolean antialias() {
        return antialias;
    }

    public boolean textAntialias() {
        return textAntialias;
    }

    public int wordDot() {
        return 12;
    }

    public int intentDot() {
        return 10;
    }

    public String shape(String id) {
        GraphModel model = pane.model();
        if (pane.focused()) {
            if (model.hasIntent(id)) {
                return "intent";
            }
            // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
            if (model.sharedReferent(id)) {
                return "referent";
            }
            return "chip";
        }
        if (model.hasIntent(id)) {
            return "intent";
        }
        if (model.tether(id) == null && model.wordEdges(id).isEmpty()) {
            return "none";
        }
        if (model.sharedReferent(id)) {
            return "referent";
        }
        return meatShape();
    }

    /**
     * The method names the meat glyph a word would wear alone.
     * A shared referent keeps that span and changes the mark.
     *
     * @return The return value is chip or circle.
     */
    // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
    private String meatShape() {
        if (pane.focused()) {
            return "chip";
        }
        int page = pane.page();
        if (page >= 10 && page <= 13) {
            return "circle";
        }
        return "chip";
    }

    /**
     * The method names the referent stroke between two intents.
     * The stroke is drawn only while an intent is focused.
     *
     * @param from The from intent is one end.
     * @param to The to intent is the other end.
     * @return The return value is dotted or none.
     */
    // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
    public String referentLink(String from, String to) {
        if (!pane.focused() || from == null || to == null) {
            return "none";
        }
        String focus = pane.focusId();
        if (focus == null) {
            return "none";
        }
        List<String> mates = pane.model().referentMates(focus);
        if (focus.equals(from) && mates.contains(to)) {
            return "dotted";
        }
        if (focus.equals(to) && mates.contains(from)) {
            return "dotted";
        }
        return "none";
    }

    public Color fill(String id) {
        GraphModel model = pane.model();
        if (model.hasIntent(id)) {
            // @aa-sdd L40 aetheris-plan-f-343.001.md FINESSE:f-343
            if (model.excluded(id) || model.disabled(id)) {
                return Color.DARK_GRAY;
            }
            // @aa-sdd L40 aetheris-plan-f-360.001.md FINESSE:f-360
            if (model.moodLive() && model.moodAim(id)) {
                return JOIN;
            }
            return ink(id);
        }
        if (joined(id)) {
            return JOIN;
        }
        String parent = parentIntent(id);
        if (parent != null) {
            return fill(parent);
        }
        return CHIP_FILL;
    }

    public Color stroke(String id) {
        if (pane.model().hasIntent(id) || parentIntent(id) != null || joined(id)) {
            return fill(id);
        }
        return CHIP_EDGE;
    }

    public int width(String id) {
        int wide = legible(rawWide(id), rawHigh(id))[0];
        if (bareMeat(id)) {
            return kept(wide);
        }
        return wide;
    }

    public int height(String id) {
        int high = legible(rawWide(id), rawHigh(id))[1];
        if (bareMeat(id)) {
            return kept(high);
        }
        return high;
    }

    /**
     * The method reports a meat glyph that wears no ring.
     * An intent wears the ring and keeps its span.
     *
     * @param id The id is the painted name.
     * @return The return value is true when the glyph is bare meat.
     */
    // @aa-sdd L40 aetheris-plan-f-356.001.md FINESSE:f-356
    private boolean bareMeat(String id) {
        return !pane.model().hasIntent(id);
    }

    /**
     * The method keeps seventy-nine percent of a lifted span.
     * A span below one stays. A positive span stays at least one.
     *
     * @param span The span is the lifted width or height.
     * @return The return value is the canvas span.
     */
    // @aa-sdd L40 aetheris-plan-f-356.001.md FINESSE:f-356
    private static int kept(int span) {
        if (span < 1) {
            return span;
        }
        int next = span * MEAT_KEEP / 100;
        if (next < 1) {
            return 1;
        }
        return next;
    }

    private int rawWide(String id) {
        String drawn = shape(id);
        if ("referent".equals(drawn)) {
            drawn = meatShape();
        }
        if ("chip".equals(drawn)) {
            return 56;
        }
        return diameter(id);
    }

    private int rawHigh(String id) {
        String drawn = shape(id);
        if ("referent".equals(drawn)) {
            drawn = meatShape();
        }
        if ("chip".equals(drawn)) {
            return 32;
        }
        return diameter(id);
    }

    /**
     * The method lifts a glyph so the painted span stays clickable.
     * The floor is 32 screen pixels.
     * Density still widens an intent above that floor.
     * The stored seats stay.
     *
     * @param wide The wide span is the natural width.
     * @param high The high span is the natural height.
     * @return The return value is the lifted width and height.
     */
    private int[] legible(int wide, int high) {
        int floor = legibleFloor();
        int small = wide < high ? wide : high;
        if (small >= floor || small < 1) {
            return new int[] {wide, high};
        }
        int nextWide = wide * floor / small;
        int nextHigh = high * floor / small;
        if (nextWide < 1) {
            nextWide = 1;
        }
        if (nextHigh < 1) {
            nextHigh = 1;
        }
        return new int[] {nextWide, nextHigh};
    }

    /**
     * The method returns the layout span that paints as 32 screen pixels.
     *
     * @return The return value is that span.
     */
    private int legibleFloor() {
        int zoom = zoomPercent;
        if (zoom < 1) {
            zoom = 1;
        }
        return (LEGIBLE * ZOOM_BASIS + zoom - 1) / zoom;
    }

    public int diameter(String id) {
        String drawn = shape(id);
        if ("referent".equals(drawn)) {
            drawn = meatShape();
        }
        if ("dot".equals(drawn)) {
            if (pane.model().hasIntent(id)) {
                return intentDot();
            }
            return wordDot();
        }
        if ("circle".equals(drawn)) {
            return 32;
        }
        if ("chip".equals(drawn)) {
            return 56;
        }
        if (pane.model().hasIntent(id)) {
            return 48 + 8 * reach(id);
        }
        return 16;
    }

    /**
     * The method returns the reach the picture thread already counted.
     * A walk in flight does not count again on the event thread.
     *
     * @param id The id is one intent.
     * @return The return value is that count.
     */
    private int reach(String id) {
        // @aa-sdd L40 aetheris-plan-f-385.001.md FINESSE:f-385
        if (EventQueue.isDispatchThread()) {
            Map<String, Integer> held = postedReach;
            if (held != null) {
                Integer count = held.get(id);
                if (count != null) {
                    return count.intValue();
                }
            }
            return 0;
        }
        return gather(id);
    }

    public float alpha(String id) {
        if (pane.model().excluded(id) || pane.model().disabled(id)) {
            return 1f;
        }
        if (pane.model().quiet(id)) {
            return 0.28f;
        }
        return 1f;
    }

    public Color ink(String id) {
        if (!pane.model().hasIntent(id)) {
            return CHIP_FILL;
        }
        boolean opened = paintHex == null;
        if (opened) {
            openPalette();
        }
        String hex = paintHex.get(id);
        if (hex == null) {
            hex = RING[0];
        }
        Color color = decode(hex);
        if (opened) {
            closePalette();
        }
        return color;
    }

    /**
     * The method returns the color an edge wears for one node.
     * An intent edge matches the color that intent paints.
     * A meat edge matches the parent intent.
     * A mood aim keeps the join color.
     * A disabled end still darkens this color at the stroke.
     *
     * @param id The id is the node that owns the edge.
     * @return The return value is that color.
     */
    // @aa-sdd L40 aetheris-plan-f-396.001.md FINESSE:f-396
    public Color intentColor(String id) {
        GraphModel model = pane.model();
        if (model.hasIntent(id)) {
            if (model.moodLive() && model.moodAim(id)) {
                return JOIN;
            }
            return ink(id);
        }
        String parent = parentIntent(id);
        if (parent != null) {
            return intentColor(parent);
        }
        if (joined(id)) {
            return JOIN;
        }
        return CHIP_FILL;
    }

    public Color relationInk(String relation) {
        boolean opened = paintHex == null;
        if (opened) {
            openPalette();
        }
        String hex = paintRelation.get(relation);
        if (hex == null) {
            hex = paintRelation.get(RELATIONS[RELATIONS.length - 1]);
        }
        Color color = decode(hex);
        if (opened) {
            closePalette();
        }
        return color;
    }

    public int x(String id) {
        return pane.layoutX(id);
    }

    public int y(String id) {
        return pane.layoutY(id);
    }

    /**
     * The method seats one point size on the node letters and the right-click items.
     *
     * @param size The size is the seated point size.
     */
    public void seatType(int size) {
        typePoints = size;
        Font font = new Font(Font.SANS_SERIF, Font.PLAIN, size);
        setFont(font);
        if (excludeItem != null) {
            excludeItem.setFont(font);
        }
        if (colorItem != null) {
            colorItem.setFont(font);
        }
        repaint();
    }

    /**
     * The method reports the seated point size.
     *
     * @return The return value is that size.
     */
    public int typePoints() {
        return typePoints;
    }

    /**
     * The method seats the canvas scale.
     * The scale is not stored.
     * A percent below 25 seats as 25.
     * A percent above 400 seats as 400.
     * The point at the center of the pane stays on that same point of the picture.
     * A selected intent stays at that center when every node that was inside the pane stays inside.
     * When a node that was inside the pane would sit outside it, the graph centers in the pane.
     * The layout seats stay.
     *
     * @param percent The percent is the scale.
     */
    void seatZoom(int percent) {
        int prior = zoomPercent;
        int next = percent;
        if (next < 25) {
            next = 25;
        }
        if (next > 400) {
            next = 400;
        }
        List<String> held = null;
        if (next != prior) {
            held = nodesInView();
        }
        if (prior > 0 && next != prior) {
            grownWide = grownWide * next / prior;
            grownHigh = grownHigh * next / prior;
        }
        zoomPercent = next;
        if (next != prior) {
            keepZoomPlace(prior, held);
        }
        revalidate();
        repaint();
    }

    /**
     * The method keeps the picture's place when the percent changes.
     * A selected intent is seated at the center first.
     * A node that then sits outside the pane centers the graph.
     * A hidden picture leaves the view where it is.
     *
     * @param prior The prior is the percent before this seat.
     * @param held The held list is the nodes that were inside the pane.
     */
    private void keepZoomPlace(int prior, List<String> held) {
        JViewport port = port();
        boolean selected = pane.selected() != null
                && pane.model() != null
                && pane.model().hasIntent(pane.selected());
        if (port == null || port.getWidth() < 1 || port.getHeight() < 1 || prior < 1) {
            if (selected) {
                centerSelected();
            }
            return;
        }
        if (selected) {
            centerSelected();
        } else {
            int halfW = port.getWidth() / 2;
            int halfH = port.getHeight() / 2;
            Point view = port.getViewPosition();
            int layoutX = (view.x + halfW) * ZOOM_BASIS / prior;
            int layoutY = (view.y + halfH) * ZOOM_BASIS / prior;
            seatPoint(port, layoutX, layoutY);
        }
        if (leftThePane(port, held)) {
            centerCluster();
            int[] mid = new int[2];
            if (clusterMid(mid)) {
                seatPoint(port, mid[0], mid[1]);
            }
        }
    }

    /**
     * The method puts a layout point at the center of the viewport.
     * A scrollbar that appears on the first pass changes the pane.
     * The later pass uses that pane.
     *
     * @param port The port is the picture viewport.
     * @param layoutX The layoutX is the horizontal picture point.
     * @param layoutY The layoutY is the vertical picture point.
     */
    private void seatPoint(JViewport port, int layoutX, int layoutY) {
        int pass = 0;
        while (pass < 3) {
            int sx = layoutX * zoomPercent / ZOOM_BASIS;
            int sy = layoutY * zoomPercent / ZOOM_BASIS;
            placeView(port, sx - port.getWidth() / 2, sy - port.getHeight() / 2);
            if (port.getParent() != null) {
                port.getParent().validate();
            }
            pass = pass + 1;
        }
    }

    /**
     * The method scrolls the viewport to a place and grows the canvas so that place is legal.
     *
     * @param port The port is the picture viewport.
     * @param vx The vx is the horizontal view position.
     * @param vy The vy is the vertical view position.
     */
    private void placeView(JViewport port, int vx, int vy) {
        if (vx < 0) {
            vx = 0;
        }
        if (vy < 0) {
            vy = 0;
        }
        fit();
        int needW = vx + port.getWidth();
        int needH = vy + port.getHeight();
        if (needW < 1) {
            needW = 1;
        }
        if (needH < 1) {
            needH = 1;
        }
        if (canvasWide < needW) {
            grownWide = needW;
            canvasWide = needW;
        }
        if (canvasHigh < needH) {
            grownHigh = needH;
            canvasHigh = needH;
        }
        Dimension size = new Dimension(canvasWide, canvasHigh);
        applySize(size);
        port.setViewSize(size);
        int maxX = canvasWide - port.getWidth();
        int maxY = canvasHigh - port.getHeight();
        if (maxX < 0) {
            maxX = 0;
        }
        if (maxY < 0) {
            maxY = 0;
        }
        if (vx > maxX) {
            vx = maxX;
        }
        if (vy > maxY) {
            vy = maxY;
        }
        port.setViewPosition(new Point(vx, vy));
    }

    /**
     * The method lists the shown nodes whose centers sit inside the viewport.
     *
     * @return The return value is those ids.
     */
    private List<String> nodesInView() {
        List<String> held = new ArrayList<String>();
        JViewport port = port();
        GraphModel model = pane.model();
        if (port == null || port.getWidth() < 1 || port.getHeight() < 1 || model == null) {
            return held;
        }
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (pane.shown(id) && inView(port, id)) {
                held.add(id);
            }
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                if (pane.shown(word) && inView(port, word)) {
                    held.add(word);
                }
            }
        }
        return held;
    }

    /**
     * The method reports that a node which was inside the pane now sits outside it.
     *
     * @param port The port is the picture viewport.
     * @param held The held list is the nodes that were inside.
     * @return The return value is true when one of those nodes has left.
     */
    private boolean leftThePane(JViewport port, List<String> held) {
        if (held == null || port == null || port.getWidth() < 1 || port.getHeight() < 1) {
            return false;
        }
        for (int i = 0; i < held.size(); i++) {
            String id = held.get(i);
            if (pane.shown(id) && !inView(port, id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method reports that a node center sits inside the viewport.
     * Two pixels of slack keep a rounding step from counting as a leave.
     *
     * @param port The port is the picture viewport.
     * @param id The id is the shown node.
     * @return The return value is true when that center is inside.
     */
    private boolean inView(JViewport port, String id) {
        int zx = spotX(id) * zoomPercent / ZOOM_BASIS;
        int zy = spotY(id) * zoomPercent / ZOOM_BASIS;
        Point view = port.getViewPosition();
        int x = zx - view.x;
        int y = zy - view.y;
        if (x < -2 || y < -2) {
            return false;
        }
        if (x >= port.getWidth() + 2 || y >= port.getHeight() + 2) {
            return false;
        }
        return true;
    }

    /**
     * The method puts the selected intent at the center of the viewport.
     * A missing selection leaves the view where it is.
     * A hidden picture leaves the view where it is.
     * The layout seats stay.
     * An inspector click uses this seat.
     */
    void centerSelected() {
        String id = pane.selected();
        if (id == null || pane.model() == null || !pane.model().hasIntent(id)) {
            return;
        }
        JViewport port = port();
        if (port == null || port.getWidth() < 1 || port.getHeight() < 1) {
            return;
        }
        int halfW = port.getWidth() / 2;
        int halfH = port.getHeight() / 2;
        int pass = 0;
        while (pass < 3) {
            int zx = spotX(id) * zoomPercent / ZOOM_BASIS;
            int zy = spotY(id) * zoomPercent / ZOOM_BASIS;
            boolean nudged = false;
            if (zx < halfW) {
                int delta = halfW - zx;
                int add = (delta * ZOOM_BASIS + zoomPercent - 1) / zoomPercent;
                if (add < 1) {
                    add = 1;
                }
                panX = panX + add;
                nudged = true;
            }
            if (zy < halfH) {
                int delta = halfH - zy;
                int add = (delta * ZOOM_BASIS + zoomPercent - 1) / zoomPercent;
                if (add < 1) {
                    add = 1;
                }
                panY = panY + add;
                nudged = true;
            }
            fit();
            if (!nudged) {
                break;
            }
            pass = pass + 1;
        }
        int zx = spotX(id) * zoomPercent / ZOOM_BASIS;
        int zy = spotY(id) * zoomPercent / ZOOM_BASIS;
        int needW = zx + port.getWidth() - halfW;
        int needH = zy + port.getHeight() - halfH;
        if (needW < 1) {
            needW = 1;
        }
        if (needH < 1) {
            needH = 1;
        }
        if (canvasWide < needW) {
            grownWide = needW;
            canvasWide = needW;
        }
        if (canvasHigh < needH) {
            grownHigh = needH;
            canvasHigh = needH;
        }
        Dimension size = new Dimension(canvasWide, canvasHigh);
        applySize(size);
        port.setViewSize(size);
        int vx = zx - halfW;
        int vy = zy - halfH;
        if (vx < 0) {
            vx = 0;
        }
        if (vy < 0) {
            vy = 0;
        }
        port.setViewPosition(new Point(vx, vy));
    }

    /**
     * The method puts the shown cluster at the center of the viewport.
     * A layout button uses this seat.
     * An empty picture leaves the view where it is.
     * A hidden picture leaves the view where it is.
     * The layout seats stay.
     * The zoom stays.
     */
    // @aa-sdd L40 aetheris-plan-f-373.001.md FINESSE:f-373
    void centerCluster() {
        JViewport port = port();
        if (port == null || port.getWidth() < 1 || port.getHeight() < 1) {
            return;
        }
        int[] mid = new int[2];
        if (!clusterMid(mid)) {
            return;
        }
        int halfW = port.getWidth() / 2;
        int halfH = port.getHeight() / 2;
        int pass = 0;
        while (pass < 3) {
            if (!clusterMid(mid)) {
                return;
            }
            int zx = mid[0] * zoomPercent / ZOOM_BASIS;
            int zy = mid[1] * zoomPercent / ZOOM_BASIS;
            boolean nudged = false;
            if (zx < halfW) {
                int delta = halfW - zx;
                int add = (delta * ZOOM_BASIS + zoomPercent - 1) / zoomPercent;
                if (add < 1) {
                    add = 1;
                }
                panX = panX + add;
                nudged = true;
            }
            if (zy < halfH) {
                int delta = halfH - zy;
                int add = (delta * ZOOM_BASIS + zoomPercent - 1) / zoomPercent;
                if (add < 1) {
                    add = 1;
                }
                panY = panY + add;
                nudged = true;
            }
            fit();
            if (!nudged) {
                break;
            }
            pass = pass + 1;
        }
        if (!clusterMid(mid)) {
            return;
        }
        int zx = mid[0] * zoomPercent / ZOOM_BASIS;
        int zy = mid[1] * zoomPercent / ZOOM_BASIS;
        int needW = zx + port.getWidth() - halfW;
        int needH = zy + port.getHeight() - halfH;
        if (needW < 1) {
            needW = 1;
        }
        if (needH < 1) {
            needH = 1;
        }
        if (canvasWide < needW) {
            grownWide = needW;
            canvasWide = needW;
        }
        if (canvasHigh < needH) {
            grownHigh = needH;
            canvasHigh = needH;
        }
        Dimension size = new Dimension(canvasWide, canvasHigh);
        applySize(size);
        port.setViewSize(size);
        int vx = zx - halfW;
        int vy = zy - halfH;
        if (vx < 0) {
            vx = 0;
        }
        if (vy < 0) {
            vy = 0;
        }
        port.setViewPosition(new Point(vx, vy));
    }

    /**
     * The method reads the middle of the shown nodes.
     * A hidden node stays out of that middle.
     *
     * @param mid The mid receives the horizontal and vertical spot.
     * @return The return value is true when a shown node exists.
     */
    private boolean clusterMid(int[] mid) {
        GraphModel model = pane.model();
        if (model == null) {
            return false;
        }
        boolean any = false;
        int minX = 0;
        int maxX = 0;
        int minY = 0;
        int maxY = 0;
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (pane.shown(id)) {
                int x = spotX(id);
                int y = spotY(id);
                if (!any) {
                    minX = x;
                    maxX = x;
                    minY = y;
                    maxY = y;
                    any = true;
                } else {
                    if (x < minX) {
                        minX = x;
                    }
                    if (x > maxX) {
                        maxX = x;
                    }
                    if (y < minY) {
                        minY = y;
                    }
                    if (y > maxY) {
                        maxY = y;
                    }
                }
            }
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                if (!pane.shown(word)) {
                    continue;
                }
                int x = spotX(word);
                int y = spotY(word);
                if (!any) {
                    minX = x;
                    maxX = x;
                    minY = y;
                    maxY = y;
                    any = true;
                } else {
                    if (x < minX) {
                        minX = x;
                    }
                    if (x > maxX) {
                        maxX = x;
                    }
                    if (y < minY) {
                        minY = y;
                    }
                    if (y > maxY) {
                        maxY = y;
                    }
                }
            }
        }
        if (!any) {
            return false;
        }
        mid[0] = (minX + maxX) / 2;
        mid[1] = (minY + maxY) / 2;
        return true;
    }

    /**
     * The method reports the canvas scale.
     *
     * @return The return value is the percent.
     */
    int zoomPercent() {
        return zoomPercent;
    }

    /**
     * The method maps a component pixel into layout space.
     * The zoom basis divides the pixel.
     *
     * @param pixel The pixel is the component coordinate.
     * @return The return value is the layout coordinate.
     */
    private int laid(int pixel) {
        return pixel * ZOOM_BASIS / zoomPercent;
    }

    /**
     * The method maps a layout coordinate into a screen pixel.
     * Integer division matches the inverse of a component pixel.
     *
     * @param layout The layout is the picture coordinate.
     * @return The return value is the screen pixel.
     */
    int screen(int layout) {
        return layout * zoomPercent / ZOOM_BASIS;
    }

    @Override
    public Dimension getPreferredSize() {
        // @aa-sdd L40 aetheris-plan-f-326.001.md FINESSE:f-326
        // @aa-sdd L40 aetheris-plan-f-385.001.md FINESSE:f-385
        // A posted picture answers with the box the picture lane stored.
        // @aa-sdd L40 aetheris-plan-f-389.001.md FINESSE:f-389
        if (EventQueue.isDispatchThread() && postedReach != null) {
            int wide = canvasWide;
            int high = canvasHigh;
            if (wide < grownWide) {
                wide = grownWide;
            }
            if (high < grownHigh) {
                high = grownHigh;
            }
            if (wide < 1) {
                wide = 1;
            }
            if (high < 1) {
                high = 1;
            }
            return new Dimension(wide, high);
        }
        // @aa-sdd L40 aetheris-plan-f-390.001.md FINESSE:f-390
        if (EventQueue.isDispatchThread() && shellHolding) {
            return new Dimension(canvasWide, canvasHigh);
        }
        if (!walkPaints()) {
            paintPosted();
        }
        return new Dimension(canvasWide, canvasHigh);
    }

    @Override
    public void repaint() {
        // @aa-sdd L40 aetheris-plan-f-391.001.md FINESSE:f-391
        // A later repaint asks for a new plate. The first plate comes from the load.
        if (plate != null) {
            plateDirty = true;
            requestPlate(plateWide(), plateHigh());
        }
        super.repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        // @aa-sdd L40 aetheris-plan-f-391.001.md FINESSE:f-391
        // The event thread blits the plate. The field was painted off this thread.
        int width = Math.max(1, getWidth());
        int height = Math.max(1, getHeight());
        BufferedImage held = plate;
        if (held != null) {
            // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
            blitPlate(graphics, held, width, height);
        } else {
            graphics.setColor(GROUND);
            graphics.fillRect(0, 0, width, height);
            if (!shellHolding) {
                requestPlate(plateWide(), plateHigh());
            }
        }
        // @aa-sdd L40 aetheris-plan-f-405.001.md FINESSE:f-405
        // The plate is already scaled by the window. The frame is drawn after it.
        if (graphics instanceof Graphics2D) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                paintPortal(g, width, height);
            } finally {
                g.dispose();
            }
        }
    }

    /**
     * The method reports that a plate has been painted.
     *
     * @return The return value is true when the buffer holds a field.
     */
    boolean platePosted() {
        return plate != null;
    }

    /**
     * The method counts plates painted off the event thread.
     *
     * @return The return value is that count.
     */
    int platePaints() {
        return platePaints;
    }

    /**
     * The method paints one plate from the model already in memory.
     * The event thread does not paint the field. It posts this call and returns.
     * The plate does not open the vault.
     * A showing picture paints device pixels, so a curve is not scaled again.
     *
     * @param wide The plate width in user pixels.
     * @param high The plate height in user pixels.
     */
    void paintPlate(int wide, int high) {
        // @aa-sdd L40 aetheris-plan-f-391.001.md FINESSE:f-391
        // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
        if (EventQueue.isDispatchThread()) {
            final int askedWide = wide;
            final int askedHigh = high;
            requestPlate(askedWide, askedHigh);
            return;
        }
        paintPlate(wide, high, deviceScale());
    }

    /**
     * The method paints one plate at a device scale.
     * The scale is one user pixel in device pixels.
     * The field stays in user pixels. The buffer keeps the device pixels.
     *
     * @param wide The plate width in user pixels.
     * @param high The plate height in user pixels.
     * @param scale The scale is device pixels per user pixel.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    void paintPlate(int wide, int high, double scale) {
        int w = Math.max(1, wide);
        int h = Math.max(1, high);
        double used = scale;
        if (!(used > 0d)) {
            used = 1d;
        }
        int pw = Math.max(1, (int) Math.ceil(w * used));
        int ph = Math.max(1, (int) Math.ceil(h * used));
        plateDirty = false;
        BufferedImage image = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            if (used != 1d) {
                g.scale(used, used);
            }
            openPalette();
            try {
                paintField(g, w, h);
            } finally {
                closePalette();
            }
        } finally {
            g.dispose();
        }
        plateScale = used;
        plate = image;
        platePaints = platePaints + 1;
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                showPlate();
            }
        });
    }

    /**
     * The method copies the plate onto the window.
     * A device plate lands on device pixels. A user plate still fills the component.
     *
     * @param graphics The graphics is the window.
     * @param held The held image is the plate.
     * @param width The width is the component in user pixels.
     * @param height The height is the component in user pixels.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    private void blitPlate(Graphics graphics, BufferedImage held, int width, int height) {
        if (!(graphics instanceof Graphics2D)) {
            graphics.drawImage(held, 0, 0, width, height, null);
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            AffineTransform tx = g2.getTransform();
            double sx = tx.getScaleX();
            double sy = tx.getScaleY();
            double used = plateScale;
            int expectW = (int) Math.ceil(width * used);
            int expectH = (int) Math.ceil(height * used);
            boolean device = used > 1.01d
                    && Math.abs(sx - used) < 0.05d
                    && Math.abs(sy - used) < 0.05d
                    && held.getWidth() == expectW
                    && held.getHeight() == expectH;
            if (!device) {
                g2.drawImage(held, 0, 0, width, height, null);
                return;
            }
            AffineTransform place = new AffineTransform();
            place.translate(tx.getTranslateX(), tx.getTranslateY());
            g2.setTransform(place);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(held, 0, 0, null);
        } finally {
            g2.dispose();
        }
    }

    /**
     * The method reads the screen scale of a showing picture.
     * A picture with no window stays at one.
     *
     * @return The return value is device pixels per user pixel.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    private double deviceScale() {
        if (!isDisplayable()) {
            return 1d;
        }
        GraphicsConfiguration gc = getGraphicsConfiguration();
        if (gc == null) {
            GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
            if (env.isHeadlessInstance()) {
                return 1d;
            }
            gc = env.getDefaultScreenDevice().getDefaultConfiguration();
        }
        if (gc == null) {
            return 1d;
        }
        double scale = gc.getDefaultTransform().getScaleX();
        if (!(scale > 0d)) {
            return 1d;
        }
        return scale;
    }

    /**
     * The method asks Swing to blit the plate.
     * This call does not paint the field and does not queue another plate.
     */
    private void showPlate() {
        super.repaint();
    }

    private int plateWide() {
        return Math.max(1, Math.max(getWidth(), canvasWide));
    }

    private int plateHigh() {
        return Math.max(1, Math.max(getHeight(), canvasHigh));
    }

    /**
     * The method queues one plate on the picture lane.
     * A plate that is already queued is not queued again.
     *
     * @param wide The plate width in pixels.
     * @param high The plate height in pixels.
     */
    private void requestPlate(final int wide, final int high) {
        if (plateAsked) {
            return;
        }
        plateAsked = true;
        final GraphPicture picture = this;
        GraphDesk.place(pane, new Runnable() {
            @Override
            public void run() {
                try {
                    picture.paintPlate(wide, high);
                } finally {
                    plateAsked = false;
                    if (plateDirty) {
                        requestPlate(plateWide(), plateHigh());
                    }
                }
            }
        });
    }

    /**
     * The method paints the field with the colors this paint already chose.
     * The caller is off the event thread. The pixels land on a plate.
     *
     * @param graphics The graphics is the plate.
     * @param width The field width in pixels.
     * @param height The field height in pixels.
     */
    private void paintField(Graphics graphics, int width, int height) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            // @aa-sdd L40 aetheris-plan-f-385.001.md FINESSE:f-385
            // A posted picture paints the generation it already measured.
            // @aa-sdd L40 aetheris-plan-f-389.001.md FINESSE:f-389
            if (postedReach == null && !walkPaints() && !shellHolding) {
                paintPosted();
            }
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            antialias = RenderingHints.VALUE_ANTIALIAS_ON.equals(
                    g.getRenderingHint(RenderingHints.KEY_ANTIALIASING));
            textAntialias = RenderingHints.VALUE_TEXT_ANTIALIAS_ON.equals(
                    g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING));
            g.setColor(GROUND);
            g.fillRect(0, 0, width, height);
            g.setColor(FIELD);
            g.fillRoundRect(8, 8, Math.max(1, width - 16), Math.max(1, height - 16), 16, 16);
            Graphics2D nodes = (Graphics2D) g.create();
            try {
                double scale = zoomPercent / (double) ZOOM_BASIS;
                nodes.scale(scale, scale);
                paintEdges(nodes);
                paintNodes(nodes);
            } finally {
                nodes.dispose();
            }
        } finally {
            g.dispose();
        }
    }

    /**
     * The method paints the orange frame on the view.
     * The ink is #FF6600.
     * The stroke is one device pixel.
     * The corner is a round arc.
     * A larger canvas leaves the frame.
     * A scroll leaves the frame.
     * A resize of the view moves the frame.
     *
     * @param g The graphics is the screen after the plate.
     * @param width The picture width in pixels.
     * @param height The picture height in pixels.
     */
    // @aa-sdd L40 aetheris-plan-f-404.001.md FINESSE:f-404
    // @aa-sdd L40 aetheris-plan-f-405.001.md FINESSE:f-405
    private void paintPortal(Graphics2D g, int width, int height) {
        double userX = 1d;
        double userY = 1d;
        double userW = Math.max(1, width - 3);
        double userH = Math.max(1, height - 3);
        JViewport port = port();
        if (port != null && port.getWidth() > 2 && port.getHeight() > 2) {
            Point view = port.getViewPosition();
            userX = view.x + 1d;
            userY = view.y + 1d;
            userW = Math.max(1, port.getWidth() - 3);
            userH = Math.max(1, port.getHeight() - 3);
        }
        AffineTransform tx = g.getTransform();
        double sx = tx.getScaleX();
        double sy = tx.getScaleY();
        if (sx < 0.01d) {
            sx = 1d;
        }
        if (sy < 0.01d) {
            sy = 1d;
        }
        double devX = sx * userX + tx.getTranslateX();
        double devY = sy * userY + tx.getTranslateY();
        double devR = sx * (userX + userW) + tx.getTranslateX();
        double devB = sy * (userY + userH) + tx.getTranslateY();
        double left = Math.floor(devX) + 0.5d;
        double top = Math.floor(devY) + 0.5d;
        double right = Math.floor(devR) + 0.5d;
        double bottom = Math.floor(devB) + 0.5d;
        if (right <= left) {
            right = left + 1d;
        }
        if (bottom <= top) {
            bottom = top + 1d;
        }
        double ux = (left - tx.getTranslateX()) / sx;
        double uy = (top - tx.getTranslateY()) / sy;
        double uw = (right - left) / sx;
        double uh = (bottom - top) / sy;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(FRAME);
        g.setStroke(new BasicStroke((float) (1d / sx), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Double(ux, uy, uw, uh, 16d, 16d));
    }

    private void paintEdges(Graphics2D g) {
        GraphModel model = pane.model();
        boolean arrow = pane.focused() || (pane.page() >= 1 && pane.page() <= 8);
        for (String id : model.intentIds()) {
            for (String relation : RELATIONS) {
                // @aa-sdd L40 aetheris-plan-f-396.001.md FINESSE:f-396
                Color color = intentColor(id);
                for (String target : model.targets(id, relation)) {
                    boolean grey = model.excluded(id) || model.disabled(id)
                            || model.excluded(target) || model.disabled(target);
                    paintEdge(g, id, target, grey ? darker(color) : color, arrow);
                }
            }
        }
        paintKeptEdges(g, arrow);
        for (String id : model.intentIds()) {
            for (String word : model.meatWords(id)) {
                paintWordEdges(g, word, arrow);
            }
        }
        paintReferentEdges(g);
    }

    /**
     * The method draws each edge whose source is meat.
     * An intent source is already drawn.
     * The edge wears the intent color.
     *
     * @param g The graphics is the scaled picture.
     * @param arrow The arrow is drawn when the picture asks for it.
     */
    // @aa-sdd L40 aetheris-plan-f-375.001.md FINESSE:f-375
    private void paintKeptEdges(Graphics2D g, boolean arrow) {
        GraphModel model = pane.model();
        for (String[] edge : model.heldEdges()) {
            if (model.hasIntent(edge[0])) {
                continue;
            }
            // @aa-sdd L40 aetheris-plan-f-396.001.md FINESSE:f-396
            Color color = intentColor(edge[0]);
            boolean grey = model.excluded(edge[0]) || model.disabled(edge[0])
                    || model.excluded(edge[2]) || model.disabled(edge[2]);
            paintEdge(g, edge[0], edge[2], grey ? darker(color) : color, arrow);
        }
    }

    /**
     * The method draws a dotted edge from the focused intent to each referent mate.
     * An open picture leaves that stroke off. The glyph is the clue there.
     *
     * @param g The graphics is the scaled picture.
     */
    // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
    private void paintReferentEdges(Graphics2D g) {
        if (!pane.focused()) {
            return;
        }
        String focus = pane.focusId();
        if (focus == null) {
            return;
        }
        for (String mate : pane.model().referentMates(focus)) {
            paintEdge(g, focus, mate, REFERENT, false, true);
        }
    }

    private void paintWordEdges(Graphics2D g, String word, boolean arrow) {
        List<String> ends = new ArrayList<>();
        String tether = pane.model().tether(word);
        if (tether != null) {
            ends.add(tether);
        }
        for (String end : pane.model().wordEdges(word)) {
            if (!ends.contains(end)) {
                ends.add(end);
            }
        }
        for (String end : ends) {
            // @aa-sdd L40 aetheris-plan-f-396.001.md FINESSE:f-396
            Color color = intentColor(end);
            if (pane.model().excluded(end) || pane.model().disabled(end)) {
                color = darker(color);
            }
            paintEdge(g, word, end, color, arrow);
        }
    }

    private void paintEdge(Graphics2D g, String from, String to, Color color, boolean arrow) {
        paintEdge(g, from, to, color, arrow, false);
    }

    private void paintEdge(Graphics2D g, String from, String to, Color color, boolean arrow, boolean dotted) {
        if (!pane.shown(from) || !pane.shown(to)) {
            return;
        }
        Stroke kept = g.getStroke();
        Object strokeControl = g.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        Object antialias = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        float width = edgeStrokeWidth();
        try {
            // @aa-sdd L40 aetheris-plan-f-398.001.md FINESSE:f-398
            // @aa-sdd L40 aetheris-plan-f-407.001.md FINESSE:f-407
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            if (dotted) {
                g.setStroke(new BasicStroke(
                        width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] {8f, 6f}, 0f));
            } else {
                g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            }
            paintEdgeLine(g, from, to, color, arrow && !dotted);
        } finally {
            g.setStroke(kept);
            restoreHint(g, RenderingHints.KEY_STROKE_CONTROL, strokeControl,
                    RenderingHints.VALUE_STROKE_NORMALIZE);
            restoreHint(g, RenderingHints.KEY_ANTIALIASING, antialias,
                    RenderingHints.VALUE_ANTIALIAS_ON);
        }
    }

    /**
     * The method paints glyphs after the edges.
     * An edge stroke does not carry onto a glyph.
     * The edge hint does not carry onto a glyph.
     * A circle stays a circle. A corner stays a corner.
     *
     * @param g The graphics is the scaled picture.
     */
    // @aa-sdd L40 aetheris-plan-f-407.001.md FINESSE:f-407
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    private void paintNodes(Graphics2D g) {
        Stroke kept = g.getStroke();
        Object strokeControl = g.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        Object antialias = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setStroke(new BasicStroke(1f));
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        try {
            paintIntents(g);
            paintWords(g);
            paintLetters(g);
        } finally {
            g.setStroke(kept);
            restoreHint(g, RenderingHints.KEY_STROKE_CONTROL, strokeControl,
                    RenderingHints.VALUE_STROKE_NORMALIZE);
            restoreHint(g, RenderingHints.KEY_ANTIALIASING, antialias,
                    RenderingHints.VALUE_ANTIALIAS_ON);
        }
    }

    private static void restoreHint(Graphics2D g, RenderingHints.Key key, Object saved, Object fallback) {
        g.setRenderingHint(key, saved == null ? fallback : saved);
    }

    /**
     * The method returns the edge stroke in layout units.
     * The picture scales by zoom / ZOOM_BASIS, so this width lands on 2 screen pixels.
     *
     * @return The return value is the stroke width in layout units.
     */
    float edgeStrokeWidth() {
        return EDGE_PX * ZOOM_BASIS / (float) Math.max(1, zoomPercent);
    }

    private void paintEdgeLine(Graphics2D g, String from, String to, Color color, boolean arrow) {
        int x1 = spotX(from);
        int y1 = spotY(from);
        int x2 = spotX(to);
        int y2 = spotY(to);
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len = Math.hypot(dx, dy);
        if (len < 1d) {
            return;
        }
        double ux = dx / len;
        double uy = dy / len;
        double start = rim(from, ux, uy);
        double stop = len - rim(to, ux, uy);
        if (stop - start < 2d) {
            return;
        }
        double sx = x1 + ux * start;
        double sy = y1 + uy * start;
        double ex = x1 + ux * stop;
        double ey = y1 + uy * stop;
        g.setColor(color);
        g.draw(new Line2D.Double(sx, sy, ex, ey));
        if (!arrow) {
            return;
        }
        double ax = ex - ux * 12d - uy * 5d;
        double ay = ey - uy * 12d + ux * 5d;
        double bx = ex - ux * 12d + uy * 5d;
        double by = ey - uy * 12d - ux * 5d;
        g.draw(new Line2D.Double(ex, ey, ax, ay));
        g.draw(new Line2D.Double(ex, ey, bx, by));
    }

    private double rim(String id, double ux, double uy) {
        String drawn = shape(id);
        boolean meat = !pane.model().hasIntent(id);
        boolean stone = "chip".equals(drawn) || "circle".equals(drawn) || "dot".equals(drawn)
                || "referent".equals(drawn);
        if (!"intent".equals(drawn) && !(meat && stone)) {
            return 0d;
        }
        double rx = width(id) / 2.0;
        double ry = height(id) / 2.0;
        if ("referent".equals(drawn)) {
            if (rx < 0.5d || ry < 0.5d) {
                return 0d;
            }
            double span = Math.abs(ux) / rx + Math.abs(uy) / ry;
            if (span < 0.001d) {
                return 0d;
            }
            return 1d / span;
        }
        double den = Math.hypot(ry * ux, rx * uy);
        if (den < 0.001d) {
            return 0d;
        }
        return (rx * ry) / den;
    }

    private boolean joined(String id) {
        return intentEnds(id).size() >= 2;
    }

    private String parentIntent(String id) {
        List<String> ends = intentEnds(id);
        if (ends.isEmpty()) {
            return null;
        }
        return ends.get(0);
    }

    private List<String> intentEnds(String id) {
        List<String> ends = new ArrayList<>();
        GraphModel model = pane.model();
        String tether = model.tether(id);
        if (tether != null && model.hasIntent(tether)) {
            ends.add(tether);
        }
        List<String> links = model.wordEdges(id);
        for (int i = 0; i < links.size(); i++) {
            String end = links.get(i);
            if (model.hasIntent(end) && !ends.contains(end)) {
                ends.add(end);
            }
        }
        return ends;
    }

    private void paintIntents(Graphics2D g) {
        for (String id : pane.model().intentIds()) {
            if (!pane.shown(id)) {
                continue;
            }
            paintNode(g, id);
        }
    }

    private void paintWords(Graphics2D g) {
        for (String id : pane.model().intentIds()) {
            for (String word : pane.model().meatWords(id)) {
                if (!pane.shown(word)) {
                    continue;
                }
                paintNode(g, word);
            }
        }
    }

    private void paintNode(Graphics2D g, String id) {
        Composite prior = g.getComposite();
        float alpha = alpha(id);
        if (alpha < 1f) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        int cx = spotX(id);
        int cy = spotY(id);
        int w = width(id);
        int h = height(id);
        int left = cx - w / 2;
        int top = cy - h / 2;
        String drawn = shape(id);
        boolean meat = !pane.model().hasIntent(id);
        boolean chosen = pane.picked(id);
        if (meat && "referent".equals(drawn)) {
            paintReferentMark(g, left, top, w, h, fill(id), chosen);
        } else if (meat && ("chip".equals(drawn) || "circle".equals(drawn) || "dot".equals(drawn))) {
            paintMeatStone(g, left, top, w, h, fill(id), chosen);
        } else if ("intent".equals(drawn)) {
            paintIntentRing(g, left, top, w, fill(id), chosen, pane.model().pinned(id));
        } else {
            g.setColor(fill(id));
            g.fillOval(left, top, w, h);
            g.setColor(stroke(id));
            g.drawOval(left, top, w, h);
        }
        if (pane.lost(id) || chosen) {
            Stroke mark = g.getStroke();
            g.setStroke(deviceHairline(g));
            Ellipse2D.Double ring = new Ellipse2D.Double(left - 3, top - 3, w + 6, h + 6);
            if (pane.lost(id)) {
                g.setColor(FRAME);
                g.draw(ring);
            }
            if (chosen) {
                // @aa-sdd L40 aetheris-plan-f-341.001.md FINESSE:f-341
                // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
                // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
                g.setColor(SELECT);
                g.draw(ring);
            }
            g.setStroke(mark);
        }
        g.setComposite(prior);
        if (pane.model().rejected(id)) {
            // @aa-sdd L40 aetheris-plan-f-364.001.md FINESSE:f-364
            paintRejectSlash(g, left, top, w, h);
        }
    }

    /**
     * The method paints the orange slash on a rejected intent.
     * The ring stays quiet. The slash stays full.
     *
     * @param g The graphics is the picture after the quiet fade is restored.
     * @param left The left edge is the node box.
     * @param top The top edge is the node box.
     * @param w The width is the node span.
     * @param h The height is the node span.
     */
    // @aa-sdd L40 aetheris-plan-f-364.001.md FINESSE:f-364
    private void paintRejectSlash(Graphics2D g, int left, int top, int w, int h) {
        int span = Math.min(w, h);
        int pad = Math.max(6, span / 6);
        int thick = Math.max(6, span / 8);
        int x1 = left + pad;
        int y1 = top + pad;
        int x2 = left + w - pad;
        int y2 = top + h - pad;
        Stroke kept = g.getStroke();
        g.setStroke(new BasicStroke(thick, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0, 0, 0, 220));
        g.drawLine(x1 + 1, y1 + 1, x2 + 1, y2 + 1);
        g.setColor(FRAME);
        g.drawLine(x1, y1, x2, y2);
        g.setStroke(kept);
    }

    // @aa-sdd L40 aetheris-plan-f-369.001.md FINESSE:f-369
    private void paintIntentRing(Graphics2D g, int left, int top, int d, Color ink, boolean chosen, boolean pinned) {
        int band = pinned ? Math.max(3, d / 12) : d / 3;
        if (!pinned && band < 10) {
            band = 10;
        }
        int room = d / 2 - 8;
        if (room < 4) {
            room = 4;
        }
        if (band > room) {
            band = room;
        }
        int oval = d - band;
        int x = left + (d - oval) / 2;
        int y = top + (d - oval) / 2;
        Stroke keptStroke = g.getStroke();
        Paint keptPaint = g.getPaint();
        // @aa-sdd L40 aetheris-plan-f-407.001.md FINESSE:f-407
        // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
        double outer = oval + (double) band;
        double inner = oval - (double) band;
        double ringX = x - band / 2.0;
        double ringY = y - band / 2.0;
        g.setColor(new Color(0, 0, 0, chosen ? 150 : 100));
        fillRing(g, ringX + 3d, ringY + 4d, outer, inner);
        float lit = chosen ? 0.58f : 0.40f;
        float kept = chosen ? 0.50f : 0.36f;
        g.setPaint(new GradientPaint(left, top, lift(ink, lit), left + d, top + d, shade(ink, kept)));
        fillRing(g, ringX, ringY, outer, inner);
        // Java arcs start at 3 o'clock and run counter-clockwise. Light is upper left.
        int lip = Math.max(2, band / 5);
        g.setStroke(new BasicStroke(lip, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int ox = left + lip / 2;
        int oy = top + lip / 2;
        int od = d - lip;
        g.setColor(shade(ink, 0.22f));
        g.drawArc(ox, oy, od, od, 230, 120);
        Color gloss = lift(ink, chosen ? 0.94f : 0.86f);
        int glossAlpha = chosen ? 235 : 190;
        g.setColor(new Color(gloss.getRed(), gloss.getGreen(), gloss.getBlue(), glossAlpha));
        g.drawArc(ox, oy, od, od, 70, 120);
        int hole = oval - band;
        if (hole < 4) {
            hole = 4;
        }
        int hx = left + (d - hole) / 2;
        int hy = top + (d - hole) / 2;
        g.setColor(new Color(0, 0, 0, chosen ? 170 : 130));
        g.drawArc(hx, hy, hole, hole, 70, 120);
        int well = chosen ? 170 : 115;
        g.setColor(new Color(255, 255, 255, well));
        g.drawArc(hx, hy, hole, hole, 230, 120);
        int shine = Math.max(3, band / 3);
        g.setStroke(new BasicStroke(shine, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 255, 255, chosen ? 210 : 145));
        g.drawArc(x, y, oval, oval, 112, 58);
        if (pinned) {
            int disk = Math.max(8, (oval - band) / 2);
            int dx = left + (d - disk) / 2;
            int dy = top + (d - disk) / 2;
            g.setPaint(new GradientPaint(dx, dy, lift(ink, lit), dx + disk, dy + disk, shade(ink, kept)));
            g.fillOval(dx, dy, disk, disk);
        }
        g.setStroke(keptStroke);
        g.setPaint(keptPaint);
    }

    /**
     * The method fills one circular band.
     * The outer edge is a circle. The inner edge is a circle.
     *
     * @param g The graphics is the scaled picture.
     * @param x The left edge is the outer circle.
     * @param y The top edge is the outer circle.
     * @param outer The outer diameter is the band.
     * @param inner The inner diameter is the hole.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    private static void fillRing(Graphics2D g, double x, double y, double outer, double inner) {
        Ellipse2D.Double disc = new Ellipse2D.Double(x, y, outer, outer);
        if (inner < 1d) {
            g.fill(disc);
            return;
        }
        double pad = (outer - inner) / 2d;
        Area band = new Area(disc);
        band.subtract(new Area(new Ellipse2D.Double(x + pad, y + pad, inner, inner)));
        g.fill(band);
    }

    /**
     * The method builds a one-pixel ring.
     * The width follows the picture scale, so the ring stays one screen pixel.
     *
     * @param g The graphics is the scaled picture.
     * @return The return value is that stroke.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    private static Stroke deviceHairline(Graphics2D g) {
        double scale = g.getTransform().getScaleX();
        float width = 1f;
        if (scale > 0d) {
            width = (float) (1d / scale);
        }
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    /**
     * The method paints the diamond that marks a shared referent.
     * Every surface of that referent wears this mark. The fill stays the meat fill.
     *
     * @param g The graphics is the scaled picture.
     * @param left The left edge is the box.
     * @param top The top edge is the box.
     * @param w The width is the meat span.
     * @param h The height is the meat span.
     * @param ink The ink is the meat fill.
     * @param chosen The chosen flag is the seated selection.
     */
    // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
    private void paintReferentMark(Graphics2D g, int left, int top, int w, int h, Color ink, boolean chosen) {
        Stroke keptStroke = g.getStroke();
        Paint keptPaint = g.getPaint();
        double cx = left + w / 2.0;
        double cy = top + h / 2.0;
        double hw = Math.max(1d, w / 2.0);
        double hh = Math.max(1d, h / 2.0);
        int dropX = w < 12 ? 1 : 2;
        int dropY = h < 12 ? 1 : 3;
        // @aa-sdd L40 aetheris-plan-f-407.001.md FINESSE:f-407
        // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
        g.setColor(new Color(0, 0, 0, chosen ? 145 : 100));
        g.fill(diamond(cx + dropX, cy + dropY, hw, hh));
        float lit = chosen ? 0.40f : 0.22f;
        float kept = chosen ? 0.58f : 0.72f;
        g.setPaint(new GradientPaint(left, top, lift(ink, lit), left + w, top + h, shade(ink, kept)));
        Shape mark = diamond(cx, cy, hw, hh);
        g.fill(mark);
        int lip = Math.max(2, Math.min(w, h) / 8);
        g.setStroke(new BasicStroke(lip, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f));
        g.setColor(lift(ink, chosen ? 0.94f : 0.82f));
        g.draw(mark);
        g.setStroke(keptStroke);
        g.setPaint(keptPaint);
    }

    private static Shape diamond(double cx, double cy, double hw, double hh) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(cx, cy - hh);
        path.lineTo(cx + hw, cy);
        path.lineTo(cx, cy + hh);
        path.lineTo(cx - hw, cy);
        path.closePath();
        return path;
    }

    private void paintMeatStone(Graphics2D g, int left, int top, int w, int h, Color ink, boolean chosen) {
        Stroke keptStroke = g.getStroke();
        Paint keptPaint = g.getPaint();
        boolean disc = w == h;
        int arc = Math.min(w, h) / 2;
        if (arc < 8) {
            arc = 8;
        }
        int dropX = w < 12 ? 1 : 2;
        int dropY = h < 12 ? 1 : 3;
        // @aa-sdd L40 aetheris-plan-f-407.001.md FINESSE:f-407
        g.setColor(new Color(0, 0, 0, chosen ? 145 : 100));
        if (disc) {
            g.fillOval(left + dropX, top + dropY, w, h);
        } else {
            g.fillRoundRect(left + dropX, top + dropY, w, h, arc, arc);
        }
        float lit = chosen ? 0.40f : 0.22f;
        float kept = chosen ? 0.58f : 0.72f;
        g.setPaint(new GradientPaint(left, top, lift(ink, lit), left + w, top + h, shade(ink, kept)));
        if (disc) {
            g.fillOval(left, top, w, h);
        } else {
            g.fillRoundRect(left, top, w, h, arc, arc);
        }
        if (disc) {
            int lip = Math.max(1, Math.min(w, h) / 8);
            g.setStroke(new BasicStroke(lip, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int ix = left + lip / 2;
            int iy = top + lip / 2;
            int iw = w - lip;
            int ih = h - lip;
            if (iw < 2) {
                iw = 2;
            }
            if (ih < 2) {
                ih = 2;
            }
            g.setColor(shade(ink, 0.30f));
            g.drawArc(ix, iy, iw, ih, 215, 150);
            Color gloss = lift(ink, chosen ? 0.94f : 0.82f);
            int glossAlpha = chosen ? 230 : 188;
            g.setColor(new Color(gloss.getRed(), gloss.getGreen(), gloss.getBlue(), glossAlpha));
            g.drawArc(ix, iy, iw, ih, 45, 140);
            if (Math.min(w, h) >= 12) {
                int shine = Math.max(2, Math.min(w, h) / 6);
                g.setStroke(new BasicStroke(shine, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(255, 255, 255, chosen ? 200 : 145));
                int inset = Math.max(2, Math.min(w, h) / 5);
                int sw = w - inset * 2;
                int sh = h - inset * 2;
                if (sw >= 4 && sh >= 4) {
                    g.drawArc(left + inset, top + inset, sw, sh, 108, 46);
                }
            }
        } else {
            Shape priorClip = g.getClip();
            g.clip(new RoundRectangle2D.Float(left, top, w, h, arc, arc));
            Color gloss = lift(ink, chosen ? 0.94f : 0.86f);
            g.setColor(new Color(gloss.getRed(), gloss.getGreen(), gloss.getBlue(), chosen ? 170 : 125));
            g.fillOval(left + 2, top + 1, Math.max(4, w / 2), Math.max(4, h / 2));
            g.setColor(new Color(255, 255, 255, chosen ? 180 : 130));
            g.fillOval(left + 4, top + 2, Math.max(3, h / 3), Math.max(3, h / 4));
            Color deep = shade(ink, 0.28f);
            g.setColor(new Color(deep.getRed(), deep.getGreen(), deep.getBlue(), chosen ? 120 : 90));
            g.fillOval(left + 1, top + (h * 2) / 3, w - 2, Math.max(4, h / 2));
            g.setClip(priorClip);
        }
        g.setStroke(keptStroke);
        g.setPaint(keptPaint);
    }

    private static int mix(int channel, int toward, float amount) {
        int value = (int) Math.round(channel + (toward - channel) * amount);
        if (value < 0) {
            return 0;
        }
        if (value > 255) {
            return 255;
        }
        return value;
    }

    private static Color lift(Color color, float amount) {
        return new Color(
                mix(color.getRed(), 255, amount),
                mix(color.getGreen(), 255, amount),
                mix(color.getBlue(), 255, amount));
    }

    private static Color shade(Color color, float keep) {
        float toward = 1f - keep;
        return new Color(
                mix(color.getRed(), 0, toward),
                mix(color.getGreen(), 0, toward),
                mix(color.getBlue(), 0, toward));
    }

    private void paintLetters(Graphics2D g) {
        g.setColor(LETTER);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, typePoints));
        for (String id : pane.model().intentIds()) {
            if (pane.shown(id)) {
                g.drawString(id, spotX(id) + 8, spotY(id) - 8);
            }
            for (String word : pane.model().meatWords(id)) {
                if (!pane.shown(word)) {
                    continue;
                }
                g.drawString(word, spotX(word) + width(word) / 2 + 4, spotY(word) + 4);
            }
        }
    }

    /**
     * The method reports the electric blue of a selected node.
     * The stroke matches the orange active stroke.
     *
     * @return The return value is that color.
     */
    // @aa-sdd L40 aetheris-plan-f-341.001.md FINESSE:f-341
    static Color selectInk() {
        return SELECT;
    }

    int spotX(String id) {
        return ORIGIN_X + panX + shiftX + seatX(id);
    }

    int spotY(String id) {
        return ORIGIN_Y + panY + shiftY + seatY(id);
    }

    /**
     * The method reads the horizontal seat the closer picture draws.
     * A door intent sits on a ring around the focused intent.
     * A drag in that picture stays on the close canvas.
     * The stored seat stays.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is the horizontal seat.
     */
    private int seatX(String id) {
        return closeSeat(id, true);
    }

    /**
     * The method reads the vertical seat the closer picture draws.
     * A door intent sits on a ring around the focused intent.
     * A drag in that picture stays on the close canvas.
     * The stored seat stays.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is the vertical seat.
     */
    private int seatY(String id) {
        return closeSeat(id, false);
    }

    /**
     * The method moves one node on the close canvas.
     * The stored layout seat stays.
     *
     * @param id The id is an intent or a meat word.
     * @param dx The dx is the horizontal move in layout units.
     * @param dy The dy is the vertical move in layout units.
     */
    void shiftClose(String id, int dx, int dy) {
        if (!pane.focused() || id == null) {
            return;
        }
        ensureClose();
        int index = closeIds.indexOf(id);
        int x = pane.layoutX(id);
        int y = pane.layoutY(id);
        if (index >= 0) {
            x = closeX.get(index).intValue();
            y = closeY.get(index).intValue();
        }
        x += dx;
        y += dy;
        if (index < 0) {
            putClose(id, x, y, true);
            return;
        }
        closeX.set(index, Integer.valueOf(x));
        closeY.set(index, Integer.valueOf(y));
        closeHeld.set(index, Boolean.TRUE);
    }

    private int closeSeat(String id, boolean horizontal) {
        int raw = horizontal ? pane.layoutX(id) : pane.layoutY(id);
        if (!pane.focused()) {
            if (closeFor != null) {
                dropCluster();
            }
            return raw;
        }
        ensureClose();
        int index = closeIds.indexOf(id);
        if (index < 0) {
            return raw;
        }
        return horizontal ? closeX.get(index).intValue() : closeY.get(index).intValue();
    }

    private void ensureClose() {
        String focus = pane.focusId();
        if (focus == null) {
            return;
        }
        if (focus.equals(closeFor)) {
            return;
        }
        placeClose(focus);
    }

    private void placeClose(String focus) {
        List<String> priorIds = new ArrayList<String>(closeIds);
        List<Integer> priorX = new ArrayList<Integer>(closeX);
        List<Integer> priorY = new ArrayList<Integer>(closeY);
        List<Boolean> priorHeld = new ArrayList<Boolean>(closeHeld);
        closeIds.clear();
        closeX.clear();
        closeY.clear();
        closeHeld.clear();
        closeFor = focus;
        int focusX = pane.layoutX(focus);
        int focusY = pane.layoutY(focus);
        int kept = indexOf(priorIds, focus);
        boolean focusHeld = false;
        if (kept >= 0) {
            focusX = priorX.get(kept).intValue();
            focusY = priorY.get(kept).intValue();
            focusHeld = priorHeld.get(kept).booleanValue();
        }
        putClose(focus, focusX, focusY, focusHeld);
        GraphModel model = pane.model();
        int layoutX = pane.layoutX(focus);
        int layoutY = pane.layoutY(focus);
        List<String> words = model.meatWords(focus);
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            int at = indexOf(priorIds, word);
            if (at >= 0 && priorHeld.get(at).booleanValue()) {
                putClose(word, priorX.get(at).intValue(), priorY.get(at).intValue(), true);
                continue;
            }
            if (!pane.shown(word)) {
                continue;
            }
            putClose(word,
                    focusX + pane.layoutX(word) - layoutX,
                    focusY + pane.layoutY(word) - layoutY,
                    false);
        }
        List<String> doors = new ArrayList<String>();
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (id.equals(focus)) {
                continue;
            }
            if (pane.shown(id)) {
                doors.add(id);
            }
        }
        int count = doors.size();
        int radius = 96;
        for (int i = 0; i < words.size(); i++) {
            int dx = pane.layoutX(words.get(i)) - layoutX;
            int dy = pane.layoutY(words.get(i)) - layoutY;
            int need = (int) Math.round(Math.hypot(dx, dy)) + 64;
            if (need > radius) {
                radius = need;
            }
        }
        if (count > 1) {
            double sin = Math.sin(Math.PI / count);
            if (sin > 0.0) {
                int chord = (int) Math.ceil(36.0 / sin);
                if (chord > radius) {
                    radius = chord;
                }
            }
        }
        for (int i = 0; i < count; i++) {
            String door = doors.get(i);
            int at = indexOf(priorIds, door);
            if (at >= 0 && priorHeld.get(at).booleanValue()) {
                putClose(door, priorX.get(at).intValue(), priorY.get(at).intValue(), true);
                continue;
            }
            double angle = (-Math.PI / 2.0) + ((2.0 * Math.PI * i) / count);
            int ringX = (int) Math.round(Math.cos(angle) * radius);
            int ringY = (int) Math.round(Math.sin(angle) * radius);
            putClose(door, focusX + ringX, focusY + ringY, false);
        }
        for (int i = 0; i < priorIds.size(); i++) {
            if (!priorHeld.get(i).booleanValue()) {
                continue;
            }
            if (closeIds.contains(priorIds.get(i))) {
                continue;
            }
            putClose(priorIds.get(i), priorX.get(i).intValue(), priorY.get(i).intValue(), true);
        }
    }

    private void putClose(String id, int x, int y, boolean held) {
        closeIds.add(id);
        closeX.add(Integer.valueOf(x));
        closeY.add(Integer.valueOf(y));
        closeHeld.add(Boolean.valueOf(held));
    }

    private static int indexOf(List<String> ids, String id) {
        for (int i = 0; i < ids.size(); i++) {
            if (id.equals(ids.get(i))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The picture thread measures one generation.
     * The event thread paints that size while a walk is in flight.
     *
     * @param source The snapshot the model thread handed over.
     */
    void measure(GraphModel source) {
        // @aa-sdd L40 aetheris-plan-f-390.001.md FINESSE:f-390
        shellHolding = false;
        GraphModel model = source == null ? pane.model() : source;
        Map<String, Integer> reach = new HashMap<String, Integer>();
        if (model != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                gatherWalks = gatherWalks + 1;
                reach.put(id, Integer.valueOf(GraphSpan.gather(model, id)));
            }
        }
        fit(model, reach);
        postedReach = reach;
        // @aa-sdd L40 aetheris-plan-f-391.001.md FINESSE:f-391
        // The plate paints the model this measure already holds. It does not open the vault.
        paintPlate(canvasWide, canvasHigh);
    }

    /**
     * The method counts how many times this picture measured the model.
     * The picture thread measures. The event thread does not, while a walk is in flight.
     *
     * @return The return value is that count.
     */
    int measureWalks() {
        return measureWalks;
    }

    /**
     * The method counts gathers of the graph.
     * The picture lane moves this. The event thread does not.
     *
     * @return The return value is that count.
     */
    static int gatherWalks() {
        return gatherWalks;
    }

    /**
     * The method reports that a generation has been posted.
     *
     * @return The return value is true when the picture lane has stored a reach map.
     */
    public boolean reachPosted() {
        return postedReach != null;
    }

    /**
     * The method holds the empty box until a picture is posted.
     * A picture that is already posted returns.
     * A size question on the event thread does not fit.
     */
    public void holdShell() {
        // @aa-sdd L40 aetheris-plan-f-390.001.md FINESSE:f-390
        if (postedReach != null) {
            return;
        }
        shellHolding = true;
    }

    /**
     * The method reads one count the picture lane already stored.
     * A missing post returns -1. The event thread does not gather to answer.
     *
     * @param id The id is one intent.
     * @return The return value is that stored count.
     */
    int postedCount(String id) {
        Map<String, Integer> held = postedReach;
        if (held == null || id == null) {
            return -1;
        }
        Integer count = held.get(id);
        if (count == null) {
            return -1;
        }
        return count.intValue();
    }

    /**
     * The event thread paints the posted size.
     * A missing post keeps that size and sends one measure to the picture lane.
     * A caller that is not the event thread still fits in line.
     */
    private void paintPosted() {
        fit();
    }

    /**
     * The method sends one measure to the picture lane.
     * A measure that is already waiting is not posted again.
     */
    private void askPictureMeasure() {
        if (measureAsked) {
            return;
        }
        measureAsked = true;
        final GraphPicture picture = this;
        GraphDesk.place(pane, new Runnable() {
            @Override
            public void run() {
                try {
                    picture.measure(null);
                } finally {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            measureAsked = false;
                            revalidate();
                            repaint();
                        }
                    });
                }
            }
        });
    }

    /**
     * The method reports that the event thread should paint the measured size.
     * A walk in flight is that case. Any other call measures in line.
     *
     * @return True when the event thread keeps the measured size.
     */
    private boolean walkPaints() {
        return EventQueue.isDispatchThread() && GraphDesk.passing(pane);
    }

    private void fit() {
        // @aa-sdd L40 aetheris-plan-f-385.001.md FINESSE:f-385
        if (EventQueue.isDispatchThread()) {
            Map<String, Integer> held = postedReach;
            if (held == null) {
                askPictureMeasure();
                return;
            }
            fit(pane.model(), held);
            return;
        }
        fit(pane.model(), null);
    }

    private void fit(GraphModel model, Map<String, Integer> reach) {
        measureWalks = measureWalks + 1;
        int points = typePoints < 1 ? 1 : typePoints;
        int minLeft = 0;
        int minTop = 0;
        int maxRight = 0;
        int maxBottom = 0;
        if (model != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (!pane.shown(id)) {
                    continue;
                }
                int reached = 0;
                if (reach != null) {
                    Integer counted = reach.get(id);
                    if (counted != null) {
                        reached = counted.intValue();
                    }
                } else {
                    gatherWalks = gatherWalks + 1;
                    reached = GraphSpan.gather(model, id);
                }
                int[] held = hold(id, true, reached, points);
                if (held[0] < minLeft) {
                    minLeft = held[0];
                }
                if (held[1] < minTop) {
                    minTop = held[1];
                }
                if (held[2] > maxRight) {
                    maxRight = held[2];
                }
                if (held[3] > maxBottom) {
                    maxBottom = held[3];
                }
                List<String> words = model.meatWords(id);
                for (int w = 0; w < words.size(); w++) {
                    if (!pane.shown(words.get(w))) {
                        continue;
                    }
                    int[] word = hold(words.get(w), false, 0, points);
                    if (word[0] < minLeft) {
                        minLeft = word[0];
                    }
                    if (word[1] < minTop) {
                        minTop = word[1];
                    }
                    if (word[2] > maxRight) {
                        maxRight = word[2];
                    }
                    if (word[3] > maxBottom) {
                        maxBottom = word[3];
                    }
                }
            }
        }
        int needX = minLeft < 32 ? 32 - minLeft : 0;
        int needY = minTop < 32 ? 32 - minTop : 0;
        if (needX > shiftX) {
            shiftX = needX;
        }
        if (needY > shiftY) {
            shiftY = needY;
        }
        int wide = maxRight + shiftX + 48;
        int high = maxBottom + shiftY + 48;
        if (wide < 640) {
            wide = 640;
        }
        if (high < 480) {
            high = 480;
        }
        wide = wide * zoomPercent / ZOOM_BASIS;
        high = high * zoomPercent / ZOOM_BASIS;
        if (wide < 1) {
            wide = 1;
        }
        if (high < 1) {
            high = 1;
        }
        if (wide < grownWide) {
            wide = grownWide;
        }
        if (high < grownHigh) {
            high = grownHigh;
        }
        canvasWide = wide;
        canvasHigh = high;
    }

    private int[] hold(String id, boolean intent, int reached, int points) {
        int sx = ORIGIN_X + panX + seatX(id);
        int sy = ORIGIN_Y + panY + seatY(id);
        int[] box = GraphSpan.box(id, intent, reached, points);
        return new int[] {
            sx - box[0],
            sy - box[2],
            sx + box[1],
            sy + box[3]
        };
    }

    /**
     * The method seats the node under the pointer.
     * A plain aim keeps that node and clears the others.
     *
     * @param x The x is the layout coordinate.
     * @param y The y is the layout coordinate.
     */
    // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
    void aim(int x, int y) {
        aim(x, y, false);
    }

    /**
     * The method seats the node under the pointer.
     * A plain aim keeps that node and clears the others.
     * A ctrl aim adds the node, or removes it when it is already seated.
     *
     * @param x The x is the layout coordinate.
     * @param y The y is the layout coordinate.
     * @param more True when the aim keeps the nodes already seated.
     */
    // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
    void aim(int x, int y, boolean more) {
        String hit = nodeAt(x, y);
        if (hit == null) {
            return;
        }
        // @aa-sdd L40 aetheris-plan-f-369.001.md FINESSE:f-369
        boolean liftPin = !more && pane.picked(hit) && pane.model().hasIntent(hit) && pane.model().pinned(hit);
        pane.pick(hit, more);
        if (liftPin) {
            pane.liftPin(hit);
        }
    }

    /**
     * The method names the node under the pointer.
     * An intent reports its name, then the row turns:.
     * That row lists every canvas turn the intent cites.
     * An excluded intent lists the canvas turns marked excluded.
     * A meat word reports its word.
     * Empty ground keeps the sentence The drop keeps the position.
     * Each row stays on one line.
     *
     * @param event The event is the pointer.
     * @return The return value is the node, or that sentence.
     */
    @Override
    public String getToolTipText(MouseEvent event) {
        if (event == null || pane == null || pane.model() == null) {
            return getToolTipText();
        }
        String hit = nodeAt(laid(event.getX()), laid(event.getY()));
        if (hit == null) {
            return getToolTipText();
        }
        if (!pane.model().hasIntent(hit)) {
            return hit;
        }
        return intentTip(hit, turnWords(pane.model(), hit, pane.turnRows()));
    }

    /**
     * The method joins the turn labels for one intent.
     * An excluded intent uses the rows marked excluded.
     * Any other intent uses the rows whose card it cites.
     * Canvas order is kept. A label is kept once.
     *
     * @param model The model holds the citations.
     * @param intent The intent name.
     * @param rows The canvas turns.
     * @return The labels, separated by a comma and a space.
     */
    static String turnWords(GraphModel model, String intent, List<TurnRow> rows) {
        List<String> labels = new ArrayList<String>();
        if (model == null || intent == null || !model.hasIntent(intent)) {
            return "";
        }
        if (rows == null) {
            rows = List.of();
        }
        if (model.excluded(intent)) {
            for (int i = 0; i < rows.size(); i++) {
                TurnRow row = rows.get(i);
                if (row == null || !row.excluded() || row.label() == null || labels.contains(row.label())) {
                    continue;
                }
                labels.add(row.label());
            }
        } else {
            List<String> cards = model.referencedCards(intent);
            for (int i = 0; i < rows.size(); i++) {
                TurnRow row = rows.get(i);
                if (row == null || row.card() == null || row.label() == null || !cards.contains(row.card())) {
                    continue;
                }
                if (labels.contains(row.label())) {
                    continue;
                }
                labels.add(row.label());
            }
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(labels.get(i));
        }
        return text.toString();
    }

    /**
     * The method builds the intent tip.
     * The first row is the name.
     * The second row is turns:.
     * An empty list keeps the key and leaves the names off.
     *
     * @param name The intent name.
     * @param turns The joined labels.
     * @return The hover text.
     */
    public static String intentTip(String name, String turns) {
        String list = turns == null ? "" : turns;
        String row = list.isEmpty() ? "turns:" : "turns: " + list;
        return "<html><div style=\"white-space:nowrap\">" + html(name) + "<br>" + html(row) + "</div></html>";
    }

    private static String html(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * One canvas turn the tip can name.
     * The card is the vault id.
     * The label is the heading on that card.
     */
    public static final class TurnRow {
        private final String card;
        private final String label;
        private final boolean excluded;

        /**
         * The constructor keeps the card, the heading, and the excluded mark.
         *
         * @param card The vault id.
         * @param label The heading, such as Turn 1.
         * @param excluded True when the canvas marks that turn excluded.
         */
        public TurnRow(String card, String label, boolean excluded) {
            this.card = card == null ? "" : card;
            this.label = label == null ? "" : label;
            this.excluded = excluded;
        }

        /**
         * The method returns the vault id.
         *
         * @return The card.
         */
        public String card() {
            return card;
        }

        /**
         * The method returns the heading.
         *
         * @return The label.
         */
        public String label() {
            return label;
        }

        /**
         * The method reports the excluded mark.
         *
         * @return True when the canvas marks this turn excluded.
         */
        public boolean excluded() {
            return excluded;
        }
    }

    /**
     * The reader that supplies the canvas turns for one hover.
     */
    public interface TurnRoll {
        /**
         * The method returns the canvas turns in deck order.
         *
         * @return The rows.
         */
        List<TurnRow> rows();
    }

    private String nodeAt(int x, int y) {
        String intent = intentAt(x, y);
        if (intent != null) {
            return intent;
        }
        List<String> ids = pane.model().intentIds();
        for (int i = ids.size() - 1; i >= 0; i--) {
            List<String> meat = pane.model().meatWords(ids.get(i));
            for (int w = meat.size() - 1; w >= 0; w--) {
                String word = meat.get(w);
                if (covers(word, x, y)) {
                    return word;
                }
            }
        }
        return null;
    }

    private int gather(String start) {
        GraphModel model = pane.model();
        List<String> seen = new ArrayList<>();
        List<String> queue = new ArrayList<>();
        seen.add(start);
        queue.add(start);
        int count = 0;
        while (!queue.isEmpty()) {
            String id = queue.remove(0);
            for (String relation : RELATIONS) {
                for (String target : model.targets(id, relation)) {
                    if (seen.contains(target)) {
                        continue;
                    }
                    seen.add(target);
                    queue.add(target);
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * The method chooses each intent color once, then each relation color once.
     * A later intent does not recount the earlier ones.
     * A stored color stays that color.
     * The ring colors stay on the first intents.
     * When the last palette color is used, the next node takes the first color.
     * A paint keeps this choice until it ends.
     * A non-mood intent with no color takes the next palette color and stores it.
     */
    private void openPalette() {
        // @aa-sdd L40 aetheris-plan-f-328.001.md FINESSE:f-328
        // @aa-sdd L40 aetheris-plan-f-357.001.md FINESSE:f-357
        if (paintHex != null) {
            return;
        }
        paletteReuse = 0;
        GraphModel model = pane.model();
        List<String> worn = relationWorn(model);
        sealIntentColors(model);
        Map<String, String> hex = new HashMap<String, String>();
        if (model != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                String stored = model.color(id);
                if (stored != null && !stored.isEmpty()) {
                    hex.put(id, stored.toUpperCase(Locale.ROOT));
                }
            }
        }
        Map<String, String> relations = new HashMap<String, String>();
        for (int i = 0; i < RELATIONS.length; i++) {
            String chosen = takeColor(worn);
            worn.add(chosen);
            relations.put(RELATIONS[i], chosen);
        }
        paintHex = hex;
        paintRelation = relations;
    }

    /**
     * The method walks the earlier well so a relation keeps its ink.
     * A color this picture stored is treated as unworn.
     * A color the operator stored still wears that ink.
     *
     * @param model The model is the graph. A null model wears only the page text.
     * @return The return value is the worn list.
     */
    private List<String> relationWorn(GraphModel model) {
        List<String> worn = new ArrayList<String>();
        worn.add(PAGE_TEXT);
        if (model == null) {
            return worn;
        }
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            String stored = model.color(id);
            String owned = paletteOwned.get(id);
            String chosen;
            if (stored != null && !stored.isEmpty()
                    && (owned == null || !stored.equalsIgnoreCase(owned))) {
                chosen = stored.toUpperCase(Locale.ROOT);
            } else if (i < RING.length) {
                chosen = RING[i];
            } else {
                chosen = takeColor(worn);
            }
            worn.add(chosen);
        }
        return worn;
    }

    /**
     * The method stores the next palette color on each non-mood intent that has none.
     * A mood aim stays uncolored. A stored color stays that color.
     * The last index advances. A saver hears the new index once.
     *
     * @param model The model is the graph. A null model stores nothing.
     */
    private void sealIntentColors(GraphModel model) {
        if (model == null || sealing) {
            return;
        }
        sealing = true;
        try {
            int span = paletteSpan;
            boolean moved = false;
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (model.moodAim(id)) {
                    continue;
                }
                String stored = model.color(id);
                if (stored != null && !stored.isEmpty()) {
                    continue;
                }
                int next = paletteAt + 1;
                String chosen = paletteHex(next, span);
                model.setColor(id, chosen);
                paletteOwned.put(id, chosen);
                paletteAt = Math.floorMod(next, span);
                moved = true;
            }
            if (moved && paletteAsk != null) {
                paletteAsk.run();
            }
        } finally {
            sealing = false;
        }
    }

    /**
     * The method returns one palette color.
     * The first six indexes are the ring colors when the span allows them.
     * A later index rotates by hue. The span is clamped from 1 through 100.
     *
     * @param index The index is the palette slot. A value past the span wraps.
     * @param span The span is the palette size.
     * @return The return value is the hex color.
     */
    public static String paletteHex(int index, int span) {
        int size = clampSpan(span);
        int at = Math.floorMod(index, size);
        if (at < RING.length) {
            return RING[at];
        }
        return hsvHex(at);
    }

    /**
     * The method turns one hue slot into a hex color.
     * Saturation stays 72. Value stays 96. The hue step is 137 degrees.
     *
     * @param at The slot is the palette index.
     * @return The return value is the hex color.
     */
    private static String hsvHex(int at) {
        int hue = Math.floorMod(at * 137, 360);
        int sat = 72;
        int val = 96;
        int c = val * sat / 100;
        int hp = hue * 100 / 60;
        int mod = Math.floorMod(hp, 200);
        int dist = mod >= 100 ? mod - 100 : 100 - mod;
        int x = c * dist / 100;
        int m = val - c;
        int sector = hue / 60;
        int r1;
        int g1;
        int b1;
        if (sector == 0) {
            r1 = c;
            g1 = x;
            b1 = 0;
        } else if (sector == 1) {
            r1 = x;
            g1 = c;
            b1 = 0;
        } else if (sector == 2) {
            r1 = 0;
            g1 = c;
            b1 = x;
        } else if (sector == 3) {
            r1 = 0;
            g1 = x;
            b1 = c;
        } else if (sector == 4) {
            r1 = x;
            g1 = 0;
            b1 = c;
        } else {
            r1 = c;
            g1 = 0;
            b1 = x;
        }
        int red = (r1 + m) * 255 / 100;
        int green = (g1 + m) * 255 / 100;
        int blue = (b1 + m) * 255 / 100;
        return String.format(Locale.ROOT, "#%02X%02X%02X",
                Integer.valueOf(red), Integer.valueOf(green), Integer.valueOf(blue));
    }

    /**
     * The method reads the palette size from application.yaml.
     * A missing size reads 100. A size below 1 reads 1. A size above 100 reads 100.
     *
     * @return The return value is the span.
     */
    private static int configuredSpan() {
        int held = yamlSpan;
        if (held > 0) {
            return held;
        }
        held = readSpan();
        yamlSpan = held;
        return held;
    }

    /**
     * The method reads {@code casserole.graph.palette-size}.
     * A missing file reads 100. A missing key reads 100.
     *
     * @return The return value is the clamped span.
     */
    private static int readSpan() {
        try (InputStream in = GraphPicture.class.getResourceAsStream("/application.yaml")) {
            if (in == null) {
                return PALETTE_CAP;
            }
            Object root = new Yaml().load(in);
            if (!(root instanceof Map)) {
                return PALETTE_CAP;
            }
            Object casserole = ((Map<?, ?>) root).get("casserole");
            if (!(casserole instanceof Map)) {
                return PALETTE_CAP;
            }
            Object graph = ((Map<?, ?>) casserole).get("graph");
            if (!(graph instanceof Map)) {
                return PALETTE_CAP;
            }
            Object size = ((Map<?, ?>) graph).get("palette-size");
            if (!(size instanceof Number)) {
                return PALETTE_CAP;
            }
            return clampSpan(((Number) size).intValue());
        } catch (Exception ex) {
            return PALETTE_CAP;
        }
    }

    /**
     * The method clamps a palette size to 1 through 100.
     *
     * @param size The size is the configured count.
     * @return The return value is the span.
     */
    private static int clampSpan(int size) {
        if (size < 1) {
            return 1;
        }
        if (size > PALETTE_CAP) {
            return PALETTE_CAP;
        }
        return size;
    }

    /**
     * The method reports the palette size this picture uses.
     *
     * @return The return value is from 1 through 100.
     */
    public int paletteSpan() {
        return paletteSpan;
    }

    /**
     * The method sets the palette size for this picture.
     * A size below 1 becomes 1. A size above 100 becomes 100.
     *
     * @param span The span is the palette size.
     */
    public void paletteSpan(int span) {
        paletteSpan = clampSpan(span);
    }

    /**
     * The method reports the last palette index this picture handed out.
     * -1 means no color has been handed out.
     *
     * @return The return value is the index, or -1.
     */
    public int paletteAt() {
        return paletteAt;
    }

    /**
     * The method shows a stored palette index.
     * The saver is not called. An index outside 0 through 99 is left unused.
     *
     * @param at The index is the last color this user received.
     */
    public void showPalette(int at) {
        if (at >= 0 && at < PALETTE_CAP) {
            paletteAt = at;
        }
    }

    /**
     * The method keeps the saver for the palette index.
     * A null saver leaves the index on the picture.
     *
     * @param ask The ask stores the index for this user.
     */
    public void hearPalette(Runnable ask) {
        paletteAsk = ask;
    }

    /**
     * The method drops the colors this paint chose.
     * The next paint chooses again.
     */
    private void closePalette() {
        paintHex = null;
        paintRelation = null;
    }

    // @aa-sdd L40 aetheris-plan-f-357.001.md FINESSE:f-357
    private String takeColor(List<String> worn) {
        for (int i = RING.length; i < PALETTE.length; i++) {
            String ink = PALETTE[i];
            if (!wears(worn, ink)) {
                return ink;
            }
        }
        int at = paletteReuse % PALETTE.length;
        paletteReuse = paletteReuse + 1;
        return PALETTE[at];
    }

    private static boolean wears(List<String> worn, String ink) {
        for (String held : worn) {
            if (held != null && held.equalsIgnoreCase(ink)) {
                return true;
            }
        }
        return false;
    }

    private static Color decode(String hex) {
        String text = hex;
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        return new Color(Integer.parseInt(text, 16));
    }

    private static Color darker(Color color) {
        return new Color(color.getRed() / 3, color.getGreen() / 3, color.getBlue() / 3);
    }

    // @aa-sdd L40 aetheris-plan-f-363.001.md FINESSE:f-363
    private String intentAt(int x, int y) {
        List<String> ids = pane.model().intentIds();
        String best = null;
        int bestArea = Integer.MAX_VALUE;
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (!covers(id, x, y)) {
                continue;
            }
            int area = width(id) * height(id);
            if (area < 1) {
                area = 1;
            }
            if (best == null || area <= bestArea) {
                best = id;
                bestArea = area;
            }
        }
        return best;
    }

    private boolean covers(String id, int x, int y) {
        int wide = width(id);
        int high = height(id);
        int left = spotX(id) - wide / 2;
        int top = spotY(id) - high / 2;
        if (x >= left && x < left + wide && y >= top && y < top + high) {
            return true;
        }
        return nameHits(id, x, y);
    }

    /**
     * The method reports a click on the intent name.
     * The name is drawn past the ring.
     * A promoted intent keeps that click.
     *
     * @param id The id is the painted name.
     * @param x The x is the layout coordinate.
     * @param y The y is the layout coordinate.
     * @return The return value is true when the name contains the point.
     */
    // @aa-sdd L40 aetheris-plan-f-363.001.md FINESSE:f-363
    private boolean nameHits(String id, int x, int y) {
        if (id == null || !pane.model().hasIntent(id)) {
            return false;
        }
        int size = typePoints < 1 ? 1 : typePoints;
        int left = spotX(id) + 8;
        int top = spotY(id) - 8 - size;
        int wide = size * id.length();
        if (wide < size) {
            wide = size;
        }
        int high = size + 8;
        return x >= left && x < left + wide && y >= top && y < top + high;
    }
}

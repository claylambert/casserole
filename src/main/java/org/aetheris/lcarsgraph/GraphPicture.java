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
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.yaml.snakeyaml.Yaml;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JToolTip;
import javax.swing.JViewport;
import javax.swing.Popup;
import javax.swing.PopupFactory;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.ToolTipManager;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;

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
public final class GraphPicture extends JComponent {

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
        "supports", "refines", "contains", "pulls against", "sits", "heads", "founded", "parent", "partner"
    };
    private static final int ORIGIN_X = 220;
    private static final int ORIGIN_Y = 160;

    private final GraphPane pane;
    private boolean antialias;
    private boolean textAntialias;
    private String dragId;
    /** Ctrl or command on the press. That hold scrolls the picture. A plain press does not. */
    private boolean canvasHold;
    /** Empty ground names this move. The words are the hint. */
    static final String GROUND_TIP = "ctrl-drag to move canvas";
    /** The hint stays up this long after the control hover delay, then it closes. */
    private static final int GROUND_HOLD_MS = 1500;
    /** A control delay this long, or longer, means the tips are off. */
    private static final int GROUND_OFF_MS = 30000;
    /** The empty-ground hint. Idle is the wait. Open is the short show. Spent stays quiet for this rest. */
    private enum GroundTip {
        IDLE, OPEN, SPENT
    }
    private GroundTip groundTip = GroundTip.IDLE;
    private long groundSettled = Long.MIN_VALUE;
    private long groundOpened;
    private int groundX;
    private int groundY;
    private String groundPopupText;
    private Popup groundPopup;
    private Timer groundTimer;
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
    /** Marks the last plate left undrawn because they sat outside the portal. */
    private volatile int portalSkips;
    /** The skip count for the plate this thread is painting. A second plate keeps its own count. */
    private final ThreadLocal<int[]> plateSkip = new ThreadLocal<int[]>();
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
    /** How many plates this picture has queued. A wheel write does not move this. */
    private volatile int plateAsks;
    /** A bar write is moving the view. That write blits the plate and does not ask for one. */
    private volatile boolean viewMoving;
    /** The upright bar is in a thumb drag. The lift asks once. */
    private boolean verticalDrag;
    /** The bottom bar is in a thumb drag. The lift asks once. */
    private boolean horizontalDrag;
    /** User origin of the held plate. A full plate sits at zero. */
    private volatile int plateX;
    /** User origin of the held plate. A full plate sits at zero. */
    private volatile int plateY;
    /** User width of the held plate. Zero means the blit uses the component width. */
    private volatile int plateUserWide;
    /** User height of the held plate. Zero means the blit uses the component height. */
    private volatile int plateUserHigh;
    /** The viewport watch is seated. A second notify does not add another. */
    private boolean viewWatch;
    /** A newer paint wins. An older plate does not replace it. */
    private final AtomicInteger plateEpoch = new AtomicInteger();
    /** One measure is already on the picture lane. Layout does not enqueue another. */
    private volatile boolean measureAsked;
    /** Counts a gather. The picture lane moves this. */
    private static volatile int gatherWalks;
    /** Counts a gather that ran on the event thread. The picture lane does not move this. */
    private static volatile int eventGathers;
    private Map<String, String> paintHex;
    private Map<String, String> paintRelation;
    private int paletteReuse;
    /** The last palette index handed to a non-mood intent. -1 means none yet. */
    private int paletteAt = -1;
    private int paletteSpan = configuredSpan();
    /** Slot colors. A seal reads the slot. A chooser writes one slot. */
    private final GraphPalette slots = GraphPalette.open(paletteSpan);
    /** The login whose override file this picture wears. Empty means the picture is not seated. */
    private String paletteUser = "";
    /** The `.casserole` directory for that login. Null means the picture does not write. */
    private File paletteHome;
    /** A file whose version is not 1 stays unread and unwritten. */
    private boolean paletteBlocked;
    private boolean sealing;
    private Runnable paletteAsk;
    /** Colors this picture stored. Relation ink still walks the earlier well. */
    private final Map<String, String> paletteOwned = new HashMap<String, String>();
    private static final int PALETTE_CAP = 100;
    private static volatile int yamlSpan = -1;
    private int typePoints = 20;
    private JMenuItem excludeItem;
    private JMenuItem colorItem;

    /**
     * The constructor seats one picture on a graph pane.
     * It stores the pane, paints an opaque charcoal ground, and sets the empty-ground tip.
     * A one-shot timer stops itself and seats that hint at the last pointer.
     * A repeating timer steps a drag that has left the viewport.
     * The click gap is the desktop multi-click interval plus 80, or 500 when that interval is not an integer.
     * A one-shot timer then clicks the pane at the pending layout point.
     * The right-click menu holds Exclude and Color.
     * Exclude asks the pane to exclude the selection. Color asks the pane to color it.
     * The pointer listener is added for presses and for motion.
     * The constructor does not place a node and does not paint a plate.
     *
     * @param pane The pane owns the model, the selection, and the focus.
     */
    public GraphPicture(GraphPane pane) {
        this.pane = pane;
        setOpaque(true);
        setBackground(GROUND);
        setToolTipText(GROUND_TIP);
        groundTimer = new Timer(1, new ActionListener() {
            /**
             * The tick stops the ground timer and seats the hint at the last pointer.
             * The move flag is clear. The press flag is clear. The pointer counts as inside.
             * The tick does not move a node.
             *
             * @param event The event is the timer tick. The tick is not read.
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                groundTimer.stop();
                seatGround(groundX, groundY, System.currentTimeMillis(), false, false, true);
            }
        });
        groundTimer.setRepeats(false);
        coast = new Timer(32, new ActionListener() {
            /**
             * The tick takes one coast step.
             * The timer keeps repeating until the coast stops.
             * The tick does not read the pointer.
             *
             * @param event The event is the timer tick. The tick is not read.
             */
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
            /**
             * The tick clicks the pane at the pending layout point.
             * The timer does not repeat.
             * A drag does not use this tick.
             *
             * @param event The event is the timer tick. The tick is not read.
             */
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
            /**
             * The item asks the pane to exclude the selected intents.
             * The item does not change the menu text.
             *
             * @param event The event is the menu action. The event is not read.
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                pane.excludeSelected();
            }
        });
        colorItem = new JMenuItem("Color");
        JMenuItem color = colorItem;
        color.addActionListener(new ActionListener() {
            /**
             * The item asks the pane to color the selected intents.
             * The item does not write a palette slot in this call.
             *
             * @param event The event is the menu action. The event is not read.
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                pane.colorSelected();
            }
        });
        menu.add(exclude);
        menu.add(color);
        MouseAdapter pointer = new MouseAdapter() {
            /**
             * The press seats the ground hint with the button down.
             * A right press on an intent selects it, sets Include or Exclude from the model, and shows the menu.
             * A right press on empty ground returns. A right press does not start a drag.
             * The pending click timer stops when it exists.
             * A second click on an intent marks a focus press, clears the drag and the canvas hold, stops the coast, and focuses that intent.
             * Any other press stores the viewport pointer, the press point, and the node under the laid point.
             * Dragging is cleared and the coast stops.
             * Control or meta sets the canvas hold and clears the drag id. A plain press leaves the drag id.
             * The press does not move a seat.
             *
             * @param event The event is the pointer press.
             */
            @Override
            public void mousePressed(MouseEvent event) {
                seatGround(event.getX(), event.getY(), System.currentTimeMillis(), false, true, true);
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

            /**
             * The drag seats the ground hint with the button down.
             * A right drag returns and leaves the drag flags.
             * The pointer is read in viewport pixels.
             * A move of more than three pixels from the press sets dragging.
             * A press that has not crossed that distance returns.
             * The delta is this point minus the last physical point, and that point is stored.
             * A node drag that is not a canvas hold follows the node and arms the coast.
             * A canvas hold stops the coast and pans the view.
             * A drag with neither a node nor a canvas hold does not move a seat.
             *
             * @param event The event is the pointer drag.
             */
            @Override
            public void mouseDragged(MouseEvent event) {
                seatGround(event.getX(), event.getY(), System.currentTimeMillis(), false, true, true);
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

            /**
             * A right release returns and leaves the drag flags.
             * The coast stops.
             * A focus press clears that flag, the drag id, and dragging, and returns without a click.
             * A release that did not drag lays the point. Control is the more flag.
             * Page 10 with a plain press on an intent stores the point and restarts the click timer.
             * Page 10 with a plain press and no intent clicks the pane now.
             * Any other undragged release aims, and control keeps the seats already chosen.
             * A dragged node on an open picture asks the pane to keep the seats and then repaints.
             * The drag id, dragging, and the canvas hold are cleared.
             * The ground hint is seated again. Inside follows whether the point is still on the picture.
             *
             * @param event The event is the pointer release.
             */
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
                seatGround(
                        event.getX(),
                        event.getY(),
                        System.currentTimeMillis(),
                        false,
                        false,
                        contains(event.getPoint()));
            }

            /**
             * The enter seats the ground hint as a move with the button up and the pointer inside.
             * The enter does not pick a node.
             *
             * @param event The event is the pointer enter.
             */
            @Override
            public void mouseEntered(MouseEvent event) {
                seatGround(event.getX(), event.getY(), System.currentTimeMillis(), true, false, true);
            }

            /**
             * The move seats the ground hint as a move with the button up and the pointer inside.
             * The move does not pick a node.
             *
             * @param event The event is the pointer move.
             */
            @Override
            public void mouseMoved(MouseEvent event) {
                seatGround(event.getX(), event.getY(), System.currentTimeMillis(), true, false, true);
            }

            /**
             * The exit seats the ground hint as a move with the button up and the pointer outside.
             * The exit does not pick a node.
             *
             * @param event The event is the pointer exit.
             */
            @Override
            public void mouseExited(MouseEvent event) {
                seatGround(event.getX(), event.getY(), System.currentTimeMillis(), true, false, false);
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
     * The pointer deltas are converted out of the zoom.
     * A zero delta skips the seat write.
     * A focused picture shifts the close seat. Any other picture asks the pane to move the seat.
     * The node is then revealed in the viewport.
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
                pane.moveSeat(id, lx, ly);
            }
        }
        reveal(id);
    }

    /**
     * The method keeps the dragged node inside the viewport.
     * A move that crosses the edge scrolls that axis.
     * A node that leaves the canvas grows the canvas on that drag.
     * A node that stays inside the canvas does not fit again.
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
        Map<String, Integer> reach = postedReach;
        if (reach == null) {
            reach = new HashMap<String, Integer>();
        }
        // A drag paints the marks inside the portal. The full fit waits while those marks stay inside the canvas.
        // A drag that leaves the canvas still fits when no reach is posted. The empty map does not gather.
        // @aa-sdd L40 aetheris-plan-f-455.001.md FINESSE:f-455
        if (walkPaints() || !insideCanvas(id, reach)) {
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

    /**
     * The method pans the canvas by one pointer delta.
     * The held view on the pane is dropped first.
     * A picture with no viewport adds the delta to the pan and repaints.
     * A viewport reads its size, at least one pixel on each axis, and the preferred size.
     * The next view is the current view minus the delta.
     * A focused picture that would pass an edge grows the off-view canvas, then reads the size and the next view again.
     * The next view is clamped to the scroll range, the viewport takes that point, and the picture repaints.
     * The method does not move a node. A picture that is not focused does not grow for this drag.
     *
     * @param ddx The ddx is the pointer move in viewport pixels.
     * @param ddy The ddy is the pointer move in viewport pixels.
     */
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
        // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
        // A closer picture grows when the drag meets the edge and a node is still outside.
        if (pane.focused() && (nx < 0 || ny < 0 || nx > maxX || ny > maxY)) {
            openOffView();
            size = getPreferredSize();
            maxX = Math.max(0, size.width - vpw);
            maxY = Math.max(0, size.height - vph);
            nx = port.getViewPosition().x - ddx;
            ny = port.getViewPosition().y - ddy;
        }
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

    /**
     * The method arms a coast when the pointer has left the viewport during a node drag.
     * Both coast axes are cleared first.
     * A missing viewport or a missing drag id stops the coast and returns.
     * A pointer left of the viewport sets the horizontal coast to minus one. A pointer at or past the width sets it to one.
     * The same test on the height sets the vertical coast.
     * Both axes still zero stops the coast and returns.
     * The coast timer starts when it is not already running.
     * The method does not move the node. The press point stays.
     *
     * @param physicalX The physicalX is the pointer in viewport pixels.
     * @param physicalY The physicalY is the pointer in viewport pixels.
     */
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

    /**
     * The method takes one coast step for a node that is still dragging outside the viewport.
     * A drag that has ended, a missing drag id, or both coast axes at zero stops the coast and returns.
     * The drag id is followed by sixteen pixels on each live axis.
     * The method does not pan the canvas. The coast signs stay.
     */
    private void coastStep() {
        if (!dragging || dragId == null || (coastX == 0 && coastY == 0)) {
            stopCoast();
            return;
        }
        follow(dragId, coastX * 16, coastY * 16);
    }

    /**
     * The method stops the coast.
     * Both coast axes are set to zero.
     * A running coast timer stops. A null timer is left alone.
     * The method does not move a node.
     */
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
        // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
        // A node left of the origin moves onto the canvas before the scroll range is measured.
        pullIntoCanvas();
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
     * The method moves a closer-picture node that sits above or left of the canvas onto it.
     * The stored layout seat stays.
     * An open picture that already clears the pad stays where it is.
     */
    // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
    private void pullIntoCanvas() {
        if (pane == null || !pane.focused()) {
            return;
        }
        GraphModel model = pane.model();
        if (model == null) {
            return;
        }
        int edge = 32;
        int minX = edge;
        int minY = edge;
        boolean any = false;
        List<String> ids = model.intentIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (pane.shown(id)) {
                int x = spotX(id);
                int y = spotY(id);
                if (!any || x < minX) {
                    minX = x;
                }
                if (!any || y < minY) {
                    minY = y;
                }
                any = true;
            }
            List<String> words = model.meatWords(id);
            for (int w = 0; w < words.size(); w++) {
                String word = words.get(w);
                if (!pane.shown(word)) {
                    continue;
                }
                int x = spotX(word);
                int y = spotY(word);
                if (!any || x < minX) {
                    minX = x;
                }
                if (!any || y < minY) {
                    minY = y;
                }
                any = true;
            }
        }
        if (!any) {
            return;
        }
        if (minX < edge) {
            panX = panX + (edge - minX);
        }
        if (minY < edge) {
            panY = panY + (edge - minY);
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
     * The spot is scaled by the zoom.
     * A center already inside the viewport returns and leaves the far pair.
     * Otherwise the far width and height grow to the spot plus the margin, and to the spot minus the margin plus the viewport.
     * A node already inside does not grow the canvas. The node seat is not moved.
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
     * A frame that is already held returns and leaves that frame.
     * The pan, the shift, and the grown size are copied, and the held-view flag starts clear.
     * A viewport then stores its position and marks the view held.
     * A later double-click keeps this frame. The live pan is not moved.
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
     * A null focus returns and leaves the view.
     * A showing viewport ensures the ring, grows the off-view canvas, centers the intent, and grows the canvas again.
     * The picture is revalidated and repainted.
     * The zoom stays where the user set it. A hidden picture does not move the view.
     */
    // @aa-sdd L40 aetheris-plan-f-359.001.md FINESSE:f-359
    void frameFocus() { // @aa-sdd PK-1493 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        String id = pane.focusId();
        if (id == null) {
            return;
        }
        JViewport port = port();
        if (port != null && port.getWidth() > 0 && port.getHeight() > 0) {
            // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
            // The ring is seated before the canvas grows, so a door outside the view can be dragged in.
            ensureClose();
            openOffView();
            int zx = spotX(id) * zoomPercent / ZOOM_BASIS;
            int zy = spotY(id) * zoomPercent / ZOOM_BASIS;
            placeView(port, zx - port.getWidth() / 2, zy - port.getHeight() / 2);
            openOffView();
        }
        revalidate();
        repaint();
    }

    /**
     * The method returns the frame from before the double-click.
     * The close ring is dropped first.
     * A frame that was not held returns after that drop.
     * The pan, the shift, and the grown size are restored, and the held flag is cleared.
     * A viewport with a stored view returns to that point.
     * The picture is revalidated and repainted.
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
     * The held flag is cleared and the close ring is dropped.
     * The pan and the zoom stay. A reset lays the picture out from the origin.
     */
    void dropFrame() {
        frameHeld = false;
        dropCluster();
    }

    /**
     * The method forgets the close ring.
     * The focus name is cleared and the four seat lists are cleared.
     * The stored layout seats stay. The next closer picture seats the doors again.
     */
    void dropCluster() {
        closeFor = null;
        closeIds.clear();
        closeX.clear();
        closeY.clear();
        closeHeld.clear();
    }

    /**
     * The method places the opening ring again.
     * A picture that is not focused returns.
     * The close ring is dropped, then seated from the stored layout.
     * A drag on that ring is not kept.
     * The stored layout seats are not written.
     * The zoom stays.
     */
    // @aa-sdd L40 aetheris-plan-f-478.001.md FINESSE:f-478
    void resetCloseRing() {
        if (!pane.focused()) {
            return;
        }
        dropCluster();
        ensureClose();
        centerCluster();
    }

    /**
     * The method seats the opening ring when the closer picture has none.
     * It asks the close ring to be ensured.
     * A ring already stored for this focus stays.
     * A picture with no focus does not grow a ring.
     */
    // @aa-sdd L40 aetheris-plan-f-372.001.md FINESSE:f-372
    void openClose() {
        ensureClose();
    }

    /**
     * The method reads one horizontal seat on the close canvas.
     * It returns the close seat with the horizontal flag set.
     * This method does not assign a coordinate.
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
     * It returns the close seat with the horizontal flag clear.
     * This method does not assign a coordinate.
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
            /**
             * The run seats the closer layout when the focus wave is still live.
             * A stale wave returns and leaves the ring.
             * The seats are written, the cluster is centered, the picture is revalidated and repainted, and the strip syncs.
             * The stored layout on the open picture is not written.
             */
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

    /**
     * The method copies a layered layout into the seat maps, shifted so the focus stays on its anchor.
     * Each intent is written, then each of its meat words.
     * The layout object is not changed. The picture seats are not written here.
     *
     * @param copy The copy is the shown graph.
     * @param layout The layout is the layered placement.
     * @param dx The dx is the horizontal shift onto the anchor.
     * @param dy The dy is the vertical shift onto the anchor.
     * @param xs The xs map receives the horizontal seats.
     * @param ys The ys map receives the vertical seats.
     */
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

    /**
     * The method copies a force layout into the seat maps, shifted so the focus stays on its anchor.
     * Each intent is written, then each of its meat words.
     * The layout object is not changed. The picture seats are not written here.
     *
     * @param copy The copy is the shown graph.
     * @param layout The layout is the force placement.
     * @param dx The dx is the horizontal shift onto the anchor.
     * @param dy The dy is the vertical shift onto the anchor.
     * @param xs The xs map receives the horizontal seats.
     * @param ys The ys map receives the vertical seats.
     */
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

    /**
     * The method copies a radial layout into the seat maps, shifted so the focus stays on its anchor.
     * Each intent is written, then each of its meat words.
     * The layout object is not changed. The picture seats are not written here.
     *
     * @param copy The copy is the shown graph.
     * @param layout The layout is the radial placement.
     * @param dx The dx is the horizontal shift onto the anchor.
     * @param dy The dy is the vertical shift onto the anchor.
     * @param xs The xs map receives the horizontal seats.
     * @param ys The ys map receives the vertical seats.
     */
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

    /**
     * The method writes a closer-picture layout onto the close ring.
     * A picture that is not focused returns and leaves the ring.
     * The ring is seated when this focus does not already own it.
     * Each map entry with an id and a vertical seat is written.
     * A new id is appended and marked unheld. An id already on the ring replaces that seat and is marked unheld.
     * An entry with a null id or a missing vertical seat is skipped.
     * The stored layout on the pane is not written.
     *
     * @param xs The xs map is the horizontal seats.
     * @param ys The ys map is the vertical seats.
     */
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

    /**
     * The method applies one canvas size and keeps the grown size from shrinking.
     * A width or height above the grown size replaces that grown axis.
     * A component that already has this width and height returns. The preferred size stays.
     * Otherwise the preferred size is set.
     * A viewport takes that view size. A picture with no viewport takes the size on the component.
     * The picture is revalidated.
     * The zoom and the pan are not written.
     *
     * @param size The size is the next canvas.
     */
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

    /**
     * The method reads the viewport that holds this picture.
     * A parent that is a viewport is returned.
     * Any other parent returns null.
     * The method does not change the picture.
     *
     * @return The return value is that viewport, or null.
     */
    private JViewport port() {
        if (getParent() instanceof JViewport) {
            return (JViewport) getParent();
        }
        return null;
    }

    /**
     * The method reads the horizontal viewport offset.
     * A picture with no viewport returns zero.
     * The method does not change the picture.
     *
     * @return The return value is that offset.
     */
    private int viewX() {
        JViewport port = port();
        if (port == null) {
            return 0;
        }
        return port.getViewPosition().x;
    }

    /**
     * The method reads the vertical viewport offset.
     * A picture with no viewport returns zero.
     * The method does not change the picture.
     *
     * @return The return value is that offset.
     */
    private int viewY() {
        JViewport port = port();
        if (port == null) {
            return 0;
        }
        return port.getViewPosition().y;
    }

    /**
     * The method scales a layout spot into a component pixel.
     * The spot is multiplied by the zoom percent over the zoom basis and rounded.
     * The method does not change the picture.
     *
     * @param spot The spot is the layout coordinate.
     * @return The return value is the component pixel.
     */
    private int comp(int spot) {
        return (int) Math.round(spot * (zoomPercent / (double) ZOOM_BASIS));
    }

    /**
     * The method scales a component pixel back into a layout unit.
     * The pixel is multiplied by the zoom basis over the zoom percent and rounded.
     * The method does not change the picture.
     *
     * @param pixel The pixel is the component coordinate.
     * @return The return value is the layout unit.
     */
    private int uncomp(int pixel) {
        return (int) Math.round(pixel * ((double) ZOOM_BASIS / zoomPercent));
    }

    /**
     * The method reads the antialias flag from the last field paint.
     * True means that paint asked for antialiasing and the hint was on.
     * The method does not change the picture.
     *
     * @return The return value is that flag.
     */
    public boolean antialias() {
        return antialias;
    }

    /**
     * The method reads the text-antialias flag from the last field paint.
     * True means that paint asked for text antialiasing and the hint was on.
     * The method does not change the picture.
     *
     * @return The return value is that flag.
     */
    public boolean textAntialias() {
        return textAntialias;
    }

    /**
     * The method returns the meat-word dot diameter.
     * The diameter is twelve. The zoom is not applied here.
     * The method does not change the picture.
     *
     * @return The return value is twelve.
     */
    public int wordDot() {
        return 12;
    }

    /**
     * The method returns the intent dot diameter.
     * The diameter is ten. The zoom is not applied here.
     * The method does not change the picture.
     *
     * @return The return value is ten.
     */
    public int intentDot() {
        return 10;
    }

    /**
     * The method names the glyph one id paints.
     * A focused intent returns intent. A focused shared referent returns referent. Any other focused id returns chip.
     * An open intent returns intent.
     * An open word with no tether and no word edges returns none.
     * An open shared referent returns referent.
     * Any other open word returns the meat glyph for the page.
     * The method does not change the picture.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is intent, referent, chip, circle, or none.
     */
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

    /**
     * The method chooses the fill for one node.
     * An excluded or disabled intent returns dark gray.
     * A live mood aim returns the join color.
     * Any other intent returns its ink.
     * A meat word joined to two or more intents returns the join color.
     * A meat word with a parent intent returns that parent's fill.
     * Any other word returns the chip fill.
     * The method does not store the color.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that fill.
     */
    public Color fill(String id) { // @aa-sdd PK-1498 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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

    /**
     * The method chooses the stroke for one node.
     * An intent, a word with a parent intent, or a joined word returns the same color as the fill.
     * Any other word returns the chip edge.
     * The method does not store the color.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that stroke.
     */
    public Color stroke(String id) {
        if (pane.model().hasIntent(id) || parentIntent(id) != null || joined(id)) {
            return fill(id);
        }
        return CHIP_EDGE;
    }

    /**
     * The method returns the painted width of one node.
     * The natural width and height are lifted so the span stays clickable.
     * A bare meat glyph then keeps seventy-nine percent of that width.
     * An intent returns the lifted width.
     * The stored seat is not changed.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that width.
     */
    public int width(String id) {
        int wide = legible(rawWide(id), rawHigh(id))[0];
        if (bareMeat(id)) {
            return kept(wide);
        }
        return wide;
    }

    /**
     * The method returns the painted height of one node.
     * The natural width and height are lifted so the span stays clickable.
     * A bare meat glyph then keeps seventy-nine percent of that height.
     * An intent returns the lifted height.
     * The stored seat is not changed.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that height.
     */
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
    private static int kept(int span) { // @aa-sdd PK-1486 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (span < 1) {
            return span;
        }
        int next = span * MEAT_KEEP / 100;
        if (next < 1) {
            return 1;
        }
        return next;
    }

    /**
     * The method returns the natural width before the clickable lift.
     * A referent uses the meat glyph for this page.
     * A chip is fifty-six. Any other glyph uses the diameter.
     * The method does not change the picture.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that width.
     */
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

    /**
     * The method returns the natural height before the clickable lift.
     * A referent uses the meat glyph for this page.
     * A chip is thirty-two. Any other glyph uses the diameter.
     * The method does not change the picture.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that height.
     */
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
     * A zoom below one is read as one.
     * The span is 32 times the zoom basis, rounded up by the zoom.
     * The method does not change the zoom.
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

    /**
     * The method returns the natural diameter of one glyph.
     * A referent uses the meat glyph for this page.
     * A dot is the intent dot or the word dot.
     * A circle is thirty-two. A chip is fifty-six.
     * An intent uses the stone size of its reach. Any other glyph is sixteen.
     * The method does not change the picture.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that diameter.
     */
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
            // @aa-sdd L40 aetheris-plan-f-462.001.md FINESSE:f-462
            // The stone follows the square root of the reach.
            return GraphSpan.stone(reach(id));
        }
        return 16;
    }

    /**
     * The method returns the reach the picture thread already counted.
     * On the event thread a posted map returns that id's count, or zero when the id is missing.
     * A missing post on the event thread returns zero.
     * A walk in flight does not count again on the event thread.
     * Off the event thread the method gathers from the id.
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

    /**
     * The method returns the paint opacity of one node.
     * An excluded or disabled node returns fully opaque.
     * A quiet node returns 0.28. Any other node returns fully opaque.
     * The method does not change the picture.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that opacity.
     */
    public float alpha(String id) {
        if (pane.model().excluded(id) || pane.model().disabled(id)) {
            return 1f;
        }
        if (pane.model().quiet(id)) {
            return 0.28f;
        }
        return 1f;
    }

    /**
     * The method returns the stored ink of one intent.
     * A word that is not an intent returns the chip fill and does not open the palette.
     * A closed palette is opened for this read and closed before the return.
     * A missing hex uses the first ring color.
     * The hex is decoded to a color.
     * A palette that was already open stays open.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that color.
     */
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

    /**
     * The method returns the ink chosen for one relation name.
     * A closed palette is opened for this read and closed before the return.
     * A missing relation uses the ink of the last relation name.
     * The hex is decoded to a color.
     * A palette that was already open stays open. The model colors are not written.
     *
     * @param relation The relation is one relation name.
     * @return The return value is that color.
     */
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

    /**
     * The method reads the stored horizontal layout seat.
     * The read is the pane layout, not the close ring and not the zoom.
     * The method does not change the picture.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that seat.
     */
    public int x(String id) {
        return pane.layoutX(id);
    }

    /**
     * The method reads the stored vertical layout seat.
     * The read is the pane layout, not the close ring and not the zoom.
     * The method does not change the picture.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that seat.
     */
    public int y(String id) {
        return pane.layoutY(id);
    }

    /**
     * The method seats one point size on the node letters and the right-click items.
     * The size is stored.
     * A plain sans-serif font of that size is set on the picture.
     * An Exclude item that exists takes the font. A Color item that exists takes the font.
     * The picture repaints. The layout seats stay.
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
     * The read is the stored type size.
     * The method does not change the picture.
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
     * A negative view position is raised to zero.
     * The canvas is fitted.
     * The canvas and the grown size grow when the view plus the viewport passes them. A need below one becomes one.
     * That size is applied and set as the view size.
     * The view is clamped to the scroll range and then set.
     * The zoom stays. A node seat is not written here.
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
     * A missing viewport, an unsized viewport, or a missing model returns an empty list.
     * Each shown intent whose center is inside is added, then each shown meat word of that intent.
     * The method does not move a seat.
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
     * A null list, a null viewport, or an unsized viewport returns false.
     * The first held id that is still shown and no longer inside returns true.
     * Every other case returns false.
     * The method does not move the view.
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
     * The method seats the selected intent at the center and keeps that seat.
     * A scrollbar that appears on the first pass changes the pane.
     * The later pass uses that pane.
     * A missing selection leaves the view where it is.
     * A hidden picture leaves the view where it is.
     */
    // @aa-sdd L40 aetheris-plan-f-449.001.md FINESSE:f-449
    void revealSelected() {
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
        int zx = spotX(id) * zoomPercent / ZOOM_BASIS;
        int zy = spotY(id) * zoomPercent / ZOOM_BASIS;
        placeView(port, zx - halfW, zy - halfH);
        if (port.getParent() != null) {
            port.getParent().validate();
        }
        zx = spotX(id) * zoomPercent / ZOOM_BASIS;
        zy = spotY(id) * zoomPercent / ZOOM_BASIS;
        placeView(port, zx - halfW, zy - halfH);
        repaint();
    }

    /**
     * The method scrolls the canvas so one intent sits at the center of the viewport.
     * The call runs before that intent is selected.
     * The scroll is the same write a ctrl-drag uses.
     * The layout seats stay.
     * The zoom stays.
     * A stone that sits left of the center takes the same pan nudge the inspector uses.
     * A missing intent leaves the view where it is.
     * A hidden picture leaves the view where it is.
     * The scroll bars take the same seat.
     * A later layout keeps that seat.
     * The call does not paint and does not ask for a plate.
     *
     * @param id The id is the intent the view centers.
     */
    // @aa-sdd L40 aetheris-plan-f-451.001.md FINESSE:f-451
    void centerPaletteStone(String id) {
        if (!seatPaletteStone(id)) {
            return;
        }
        final String held = id;
        SwingUtilities.invokeLater(new Runnable() {
            /**
             * The later run seats the same intent again after the bars have settled.
             * A missing intent leaves the view where it is.
             * The selection is not written.
             */
            @Override
            public void run() {
                seatPaletteStone(held);
            }
        });
    }

    /**
     * The method seats one named intent at the viewport center and writes the bars.
     * The selection is not read.
     * A missing intent leaves the view where it is.
     * A hidden picture leaves the view where it is.
     *
     * @param id The id is the intent the view centers.
     * @return The return value is true when a node was seated.
     */
    private boolean seatPaletteStone(String id) {
        if (id == null || pane.model() == null || !pane.model().hasIntent(id)) {
            return false;
        }
        JViewport port = port();
        if (port == null || port.getWidth() < 1 || port.getHeight() < 1) {
            return false;
        }
        boolean moving = viewMoving;
        viewMoving = true;
        try {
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
            placeView(port, zx - halfW, zy - halfH);
            if (port.getParent() != null) {
                port.getParent().validate();
            }
            zx = spotX(id) * zoomPercent / ZOOM_BASIS;
            zy = spotY(id) * zoomPercent / ZOOM_BASIS;
            placeView(port, zx - halfW, zy - halfH);
            writePaletteBars(port);
        } finally {
            viewMoving = moving;
        }
        return true;
    }

    /**
     * The method writes the scroll bars to the viewport.
     * The wheel uses this same write.
     * A bar that already holds the value stays.
     * A caller that is already moving the view stays moving.
     *
     * @param port The port is the picture viewport.
     */
    private void writePaletteBars(JViewport port) {
        if (!(port.getParent() instanceof JScrollPane)) {
            return;
        }
        JScrollPane scroll = (JScrollPane) port.getParent();
        Point at = port.getViewPosition();
        boolean moving = viewMoving;
        viewMoving = true;
        try {
            JScrollBar horizontal = scroll.getHorizontalScrollBar();
            JScrollBar vertical = scroll.getVerticalScrollBar();
            if (horizontal != null && horizontal.getValue() != at.x) {
                horizontal.setValue(at.x);
            }
            if (vertical != null && vertical.getValue() != at.y) {
                vertical.setValue(at.y);
            }
        } finally {
            viewMoving = moving;
        }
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
    void centerCluster() { // @aa-sdd PK-1503 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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
        boolean moved = false;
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
                moved = true;
            }
            if (zy < halfH) {
                int delta = halfH - zy;
                int add = (delta * ZOOM_BASIS + zoomPercent - 1) / zoomPercent;
                if (add < 1) {
                    add = 1;
                }
                panY = panY + add;
                nudged = true;
                moved = true;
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
        if (moved) {
            zx = land(mid[0], halfW, true);
            zy = land(mid[1], halfH, false);
        }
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
        // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
        // A closer layout that leaves a node outside the view still leaves room to drag it in.
        if (pane.focused()) {
            openOffView();
        }
    }

    /**
     * The method pulls one axis so the cluster middle lands on the port center.
     * The chosen layout is the one whose screen pixel is closest to that center.
     * A screen at or past the center wins a tie, because the view can sit on that remainder.
     * A middle that is already on the center leaves the pan alone.
     * The method returns the screen position after that pull.
     *
     * @param layout The layout is the cluster middle on this axis.
     * @param half The half is the port center on this axis.
     * @param horizontal True pulls the horizontal pan. False pulls the vertical pan.
     * @return The return value is the screen position after the pull.
     */
    private int land(int layout, int half, boolean horizontal) {
        int zoom = zoomPercent < 1 ? 1 : zoomPercent;
        int aim = half < 0 ? 0 : half;
        int rise = aim * ZOOM_BASIS;
        int k = (rise + zoom - 1) / zoom;
        int best = k;
        for (int n = k - 2; n <= k + 2; n++) {
            if (closer(layout, n, best, aim, zoom)) {
                best = n;
            }
        }
        int step = layout - best;
        if (step != 0) {
            if (horizontal) {
                panX = panX - step;
            } else {
                panY = panY - step;
            }
        }
        return best * zoom / ZOOM_BASIS;
    }

    /**
     * The method reports that one layout sits closer to the port center than the current choice.
     * A smaller screen error wins.
     * An equal error prefers a screen at or past the center.
     * A second equal prefers the smaller pan change.
     * The pan is not written.
     *
     * @param layout The layout is the cluster middle before the pull.
     * @param candidate The candidate is the layout under test.
     * @param best The best is the layout chosen so far.
     * @param aim The aim is the port center in screen pixels.
     * @param zoom The zoom is the picture percent.
     * @return The return value is true when the candidate replaces the choice.
     */
    private static boolean closer(int layout, int candidate, int best, int aim, int zoom) {
        int screen = candidate * zoom / ZOOM_BASIS;
        int held = best * zoom / ZOOM_BASIS;
        int err = Math.abs(screen - aim);
        int heldErr = Math.abs(held - aim);
        if (err != heldErr) {
            return err < heldErr;
        }
        boolean past = screen >= aim;
        boolean heldPast = held >= aim;
        if (past != heldPast) {
            return past;
        }
        return Math.abs(layout - candidate) < Math.abs(layout - best);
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
     * The read is the stored zoom percent. The dial is not read again.
     * The method does not change the picture.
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

    /**
     * The method returns the preferred canvas.
     * On the event thread a posted reach returns the canvas widened to the grown size, at least one pixel on each axis.
     * That answer does not fit again.
     * On the event thread a shell that is still holding returns the stored canvas and does not fit.
     * Any other call that is not painting a walk in flight fits the posted size, then returns the stored canvas.
     * The zoom percent is not changed here.
     *
     * @return The return value is that size.
     */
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

    /**
     * The method gives the picture wheel to the scroll bars.
     * The pane no longer scrolls by one pixel units.
     * A wheel on the picture and a wheel on the pane both call this listener.
     * A null pane returns.
     *
     * @param scroll the scroll pane around this picture
     */
    // @aa-sdd L40 aetheris-plan-f-431.001.md FINESSE:f-431
    void seatWheel(JScrollPane scroll) {
        if (scroll == null) {
            return;
        }
        scroll.setWheelScrollingEnabled(false);
        MouseWheelListener wheel = new MouseWheelListener() {
            /**
             * The wheel hands the event to the drag step for this scroll pane.
             * The listener does not change the zoom.
             * The event is consumed only inside that step.
             *
             * @param event The event is the wheel event.
             */
            @Override
            public void mouseWheelMoved(MouseWheelEvent event) {
                scrollByDrag(scroll, event);
            }
        };
        addMouseWheelListener(wheel);
        scroll.addMouseWheelListener(wheel);
        // @aa-sdd L40 aetheris-plan-f-461.001.md FINESSE:f-461
        // A thumb drag blits the plate. The lift asks once.
        watchDrag(scroll.getVerticalScrollBar(), true);
        watchDrag(scroll.getHorizontalScrollBar(), false);
    }

    /**
     * The method moves one bar by one drag step.
     * A null event or a null pane returns.
     * A rotation of 0 returns.
     * Shift uses the horizontal bar when that bar is showing.
     * A hidden vertical bar uses the horizontal bar when that bar is showing.
     * Any other wheel uses the vertical bar.
     * The event is consumed.
     * One write sets the bar. The view follows that write.
     *
     * @param scroll the scroll pane around this picture
     * @param event the wheel event
     */
    // @aa-sdd L40 aetheris-plan-f-431.001.md FINESSE:f-431
    private void scrollByDrag(JScrollPane scroll, MouseWheelEvent event) {
        if (event == null || scroll == null) {
            return;
        }
        if (event.getWheelRotation() == 0 && event.getPreciseWheelRotation() == 0d) {
            return;
        }
        JScrollBar bar = wheelBar(scroll, event);
        if (bar == null) {
            return;
        }
        int delta = dragDelta(bar, event);
        if (delta == 0) {
            return;
        }
        event.consume();
        writeBar(bar, bar.getValue() + delta);
    }

    /**
     * The method chooses the bar a wheel writes.
     * Shift chooses the horizontal bar when that bar is showing.
     * A hidden vertical bar chooses the horizontal bar when that bar is showing.
     * Shift with a hidden horizontal bar returns null.
     * Any other wheel returns the vertical bar.
     *
     * @param scroll the scroll pane around this picture
     * @param event the wheel event
     * @return the bar to write, or null
     */
    private static JScrollBar wheelBar(JScrollPane scroll, MouseWheelEvent event) {
        JScrollBar vertical = scroll.getVerticalScrollBar();
        if (vertical != null && vertical.isVisible() && !event.isShiftDown()) {
            return vertical;
        }
        JScrollBar horizontal = scroll.getHorizontalScrollBar();
        if (horizontal != null && horizontal.isVisible()) {
            return horizontal;
        }
        if (event.isShiftDown()) {
            return null;
        }
        return vertical;
    }

    /**
     * The method reads one drag step from the bar the thumb uses.
     * A block wheel uses the visible amount.
     * Any other wheel uses one eighth of the visible amount.
     * A step under 16 becomes 16, and then a shorter visible amount caps it.
     * A non-positive step becomes 1.
     * The precise rotation scales that step.
     * A non-zero rotation that rounds to 0 still moves one pixel.
     *
     * @param bar the bar the wheel writes
     * @param event the wheel event
     * @return the signed distance in bar units
     */
    private static int dragDelta(JScrollBar bar, MouseWheelEvent event) {
        double clicks = event.getPreciseWheelRotation();
        if (clicks == 0d) {
            clicks = event.getWheelRotation();
        }
        if (clicks == 0d) {
            return 0;
        }
        int direction = clicks < 0d ? -1 : 1;
        int span;
        if (event.getScrollType() == MouseWheelEvent.WHEEL_BLOCK_SCROLL) {
            span = bar.getVisibleAmount();
            if (span < 1) {
                span = bar.getBlockIncrement(direction);
            }
        } else {
            int visible = bar.getVisibleAmount();
            span = visible / 8;
            if (span < 16) {
                span = 16;
            }
            if (visible > 0 && span > visible) {
                span = visible;
            }
        }
        if (span < 1) {
            span = 1;
        }
        int delta = (int) Math.round(clicks * span);
        if (delta == 0) {
            delta = direction;
        }
        return delta;
    }

    /**
     * The method writes the bar the way a thumb drag writes it.
     * The view moves with that value.
     * The write does not ask for a plate.
     *
     * @param bar the bar to write
     * @param next the next value
     */
    private void writeBar(JScrollBar bar, int next) {
        viewMoving = true;
        try {
            bar.setValue(next);
        } finally {
            viewMoving = false;
        }
        // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
        // A wheel that stays inside the margin blits the plate. A shift that leaves asks once.
        if (plate != null && !coversView()) {
            requestPortal();
        }
    }

    /**
     * The method asks for a portal plate and then repaints the component.
     * A held plate that is not in a bar write marks the plate dirty and queues the portal.
     * A missing plate does not queue. A bar write does not queue.
     * The superclass repaint still runs. This method does not paint the field.
     */
    @Override
    public void repaint() { // @aa-sdd PK-1523 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        // @aa-sdd L40 aetheris-plan-f-391.001.md FINESSE:f-391
        // A later repaint asks for a new plate. The first plate comes from the load.
        // @aa-sdd L40 aetheris-plan-f-431.001.md FINESSE:f-431
        // A bar write blits the plate it already holds.
        // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
        // A content repaint asks for the portal. It does not ask for the whole canvas.
        // @aa-sdd L40 aetheris-plan-f-461.001.md FINESSE:f-461
        // @aa-sdd L40 aetheris-plan-f-464.001.md FINESSE:f-464
        // A thumb drag asks for the portal while the thumb moves. The plate in flight is the latest view.
        if (plate != null && !viewMoving) {
            plateDirty = true;
            requestPortal();
        }
        super.repaint();
    }

    /**
     * The method seats the picture in the hierarchy and watches the viewport.
     * The superclass notify runs first.
     * The viewport watch is seated once.
     * The method does not paint the field.
     */
    @Override
    public void addNotify() {
        super.addNotify();
        seatViewWatch();
    }

    /**
     * The method blits the held plate and then draws the frame.
     * The width and the height are at least one.
     * A held plate is blitted. A missing plate fills the component with the ground.
     * A missing plate asks for the portal unless the shell is still holding.
     * A graphics object that can scale draws the portal frame and then disposes that copy.
     * The field is not painted on this thread when a plate is held.
     *
     * @param graphics The graphics is the component.
     */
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
                // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
                requestPortal();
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
     * The read is the held plate buffer.
     * The method does not change the picture.
     *
     * @return The return value is true when the buffer holds a field.
     */
    boolean platePosted() {
        return plate != null;
    }

    /**
     * The method counts plates painted off the event thread.
     * The read is the stored paint count.
     * The method does not change the picture.
     *
     * @return The return value is that count.
     */
    int platePaints() {
        return platePaints;
    }

    /**
     * The method counts plates this picture has queued.
     * A wheel write does not add to this count.
     *
     * @return The return value is that count.
     */
    int plateAsks() {
        return plateAsks;
    }

    /**
     * The method reads one pixel of a plate seated away from the canvas origin.
     * The corner of that plate is charcoal.
     *
     * @param x The plate origin in user pixels.
     * @param y The plate origin in user pixels.
     * @param wide The plate width in user pixels.
     * @param high The plate height in user pixels.
     * @param px The pixel column inside the plate.
     * @param py The pixel row inside the plate.
     * @return The return value is that pixel without the alpha byte.
     */
    // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
    int platePixel(int x, int y, int wide, int high, int px, int py) {
        int epoch = plateEpoch.incrementAndGet();
        PlateDraw drawn = drawPlate(x, y, wide, high, 1d);
        if (plateEpoch.get() == epoch) {
            portalSkips = drawn.skips;
        }
        return drawn.image.getRGB(px, py) & 0xFFFFFF;
    }

    /**
     * The method paints the field into an image the caller can read.
     * The plate is not posted. The window blit is not this call.
     * The width and the height are at least one.
     *
     * @param wide The width is the image in user pixels.
     * @param high The height is the image in user pixels.
     * @return The return value is the painted field.
     */
    BufferedImage fieldImage(int wide, int high) {
        int w = wide < 1 ? 1 : wide;
        int h = high < 1 ? 1 : high;
        return drawPlate(0, 0, w, h, 1d).image;
    }

    /**
     * The method reads one pixel of this picture after a small plate is posted.
     * A pixel outside that plate is the charcoal of the grown canvas.
     *
     * @param canvasW The canvas width in user pixels.
     * @param canvasH The canvas height in user pixels.
     * @param px The pixel column on the canvas.
     * @param py The pixel row on the canvas.
     * @return The return value is that pixel without the alpha byte.
     */
    // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
    int componentPixel(int canvasW, int canvasH, int px, int py) {
        PlateDraw drawn = drawPlate(40, 30, 80, 60, 1d);
        plateX = drawn.ox;
        plateY = drawn.oy;
        plateUserWide = drawn.wide;
        plateUserHigh = drawn.high;
        plateScale = drawn.scale;
        plate = drawn.image;
        setSize(canvasW, canvasH);
        BufferedImage image = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.createGraphics();
        try {
            paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image.getRGB(px, py) & 0xFFFFFF;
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
            requestPlate(0, 0, wide, high);
            return;
        }
        paintPlateAt(0, 0, wide, high, deviceScale());
    }

    /**
     * The method reads the user origin of the held plate.
     * The read is the stored plate x. A full plate is zero.
     * The method does not change the picture.
     *
     * @return The return value is that x.
     */
    int plateOriginX() {
        return plateX;
    }

    /**
     * The method reads the user origin of the held plate.
     * The read is the stored plate y. A full plate is zero.
     * The method does not change the picture.
     *
     * @return The return value is that y.
     */
    int plateOriginY() {
        return plateY;
    }

    /**
     * The method reads the user width of the held plate.
     * The read is the stored plate width. Zero means the blit uses the component width.
     * The method does not change the picture.
     *
     * @return The return value is that width.
     */
    int plateSpanWide() {
        return plateUserWide;
    }

    /**
     * The method reads the user height of the held plate.
     * The read is the stored plate height. Zero means the blit uses the component height.
     * The method does not change the picture.
     *
     * @return The return value is that height.
     */
    int plateSpanHigh() {
        return plateUserHigh;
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
        paintPlateAt(0, 0, wide, high, scale);
    }

    /**
     * The method paints one plate at a device scale.
     * The origin is the plate's user seat on the canvas.
     * The buffer is that seat, not the whole canvas.
     * A later blit draws the image at that origin.
     *
     * @param x The plate origin in user pixels.
     * @param y The plate origin in user pixels.
     * @param wide The plate width in user pixels.
     * @param high The plate height in user pixels.
     * @param scale The scale is device pixels per user pixel.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private void paintPlateAt(int x, int y, int wide, int high, double scale) {
        int epoch = plateEpoch.incrementAndGet();
        PlateDraw drawn = drawPlate(x, y, wide, high, scale);
        publishPlate(drawn, epoch, true);
    }

    /**
     * The method paints one plate that was queued at an epoch.
     * The call does not move the epoch.
     * A later plate that moved the epoch keeps its image.
     *
     * @param x The plate origin in user pixels.
     * @param y The plate origin in user pixels.
     * @param wide The plate width in user pixels.
     * @param high The plate height in user pixels.
     * @param scale The scale is device pixels per user pixel.
     * @param queued The epoch this plate was queued at.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private void paintPlatePinned(int x, int y, int wide, int high, double scale, int queued) {
        if (plateEpoch.get() != queued) {
            return;
        }
        PlateDraw drawn = drawPlate(x, y, wide, high, scale);
        publishPlate(drawn, queued, false);
    }

    /**
     * The method posts one drawn plate when that draw is still the current epoch.
     * A synchronous plate retires the epoch, so a portal sampled at the same epoch does not replace it.
     * The plate fields and the skip count move together.
     *
     * @param drawn The drawn plate.
     * @param epoch The epoch this draw belongs to.
     * @param retire True retires the epoch after the post. A portal leaves the epoch.
     */
    private void publishPlate(PlateDraw drawn, int epoch, boolean retire) {
        synchronized (plateEpoch) {
            if (plateEpoch.get() != epoch) {
                return;
            }
            if (retire) {
                plateEpoch.incrementAndGet();
            }
            portalSkips = drawn.skips;
            holdPlate(drawn);
        }
    }

    /**
     * The method draws one plate into an image.
     * The caller decides whether that image is posted.
     *
     * @param x The plate origin in user pixels.
     * @param y The plate origin in user pixels.
     * @param wide The plate width in user pixels.
     * @param high The plate height in user pixels.
     * @param scale The scale is device pixels per user pixel.
     * @return The return value is the drawn plate.
     */
    private PlateDraw drawPlate(int x, int y, int wide, int high, double scale) {
        int w = Math.max(1, wide);
        int h = Math.max(1, high);
        int ox = x < 0 ? 0 : x;
        int oy = y < 0 ? 0 : y;
        double used = scale;
        if (!(used > 0d)) {
            used = 1d;
        }
        int pw = Math.max(1, (int) Math.ceil(w * used));
        int ph = Math.max(1, (int) Math.ceil(h * used));
        BufferedImage image = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            if (used != 1d) {
                g.scale(used, used);
            }
            if (ox != 0 || oy != 0) {
                g.translate(-ox, -oy);
            }
            openPalette();
            int skips;
            try {
                // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
                // The fill is the plate rectangle. A canvas translate does not leave the buffer black.
                skips = paintField(g, ox, oy, w, h);
            } finally {
                closePalette();
            }
            return new PlateDraw(image, ox, oy, w, h, used, skips);
        } finally {
            g.dispose();
        }
    }

    /**
     * The method posts one drawn plate and asks the event thread to blit it.
     * The origin, the user size, the scale, and the image are stored.
     * The paint count increases by one.
     * A later run on the event thread shows the plate.
     * This method does not draw the field and does not clear a dirty plate.
     *
     * @param drawn The drawn plate.
     */
    private void holdPlate(final PlateDraw drawn) {
        plateX = drawn.ox;
        plateY = drawn.oy;
        plateUserWide = drawn.wide;
        plateUserHigh = drawn.high;
        plateScale = drawn.scale;
        plate = drawn.image;
        platePaints = platePaints + 1;
        SwingUtilities.invokeLater(new Runnable() {
            /**
             * The run asks Swing to blit the plate that was just posted.
             * The run does not paint the field and does not queue another plate.
             */
            @Override
            public void run() {
                showPlate();
            }
        });
    }

    /**
     * The strokes and the portal for one plate.
     * The bounds are left, top, right, and bottom in layout units.
     * The fields do not change after the constructor.
     * A paint reads them and does not write them.
     */
    // @aa-sdd L40 aetheris-plan-f-455.001.md FINESSE:f-455
    private static final class PlateInk {
        private final Stroke solid;
        private final Stroke dotted;
        private final double[] bounds;

        /**
         * The constructor stores the solid stroke, the dotted stroke, and the portal bounds.
         * The bounds array is stored as given. It is not copied.
         * The strokes are not changed.
         *
         * @param solid The solid stroke is a relation edge.
         * @param dotted The dotted stroke is a referent edge.
         * @param bounds The bounds are left, top, right, and bottom in layout units.
         */
        private PlateInk(Stroke solid, Stroke dotted, double[] bounds) {
            this.solid = solid;
            this.dotted = dotted;
            this.bounds = bounds;
        }
    }

    /**
     * The method groups edges by source and relation.
     * The order inside one list is the order of the edge list.
     *
     * @param model The model holds the edges.
     * @return The return value is that index.
     */
    // @aa-sdd L40 aetheris-plan-f-455.001.md FINESSE:f-455
    private static Map<String, Map<String, List<String>>> portalEdges(GraphModel model) {
        Map<String, Map<String, List<String>>> index = new HashMap<String, Map<String, List<String>>>();
        if (model == null) {
            return index;
        }
        for (String[] edge : model.heldEdges()) {
            if (edge == null || edge.length < 3 || edge[0] == null || edge[1] == null || edge[2] == null) {
                continue;
            }
            Map<String, List<String>> byRelation = index.get(edge[0]);
            if (byRelation == null) {
                byRelation = new HashMap<String, List<String>>();
                index.put(edge[0], byRelation);
            }
            List<String> ends = byRelation.get(edge[1]);
            if (ends == null) {
                ends = new ArrayList<String>();
                byRelation.put(edge[1], ends);
            }
            ends.add(edge[2]);
        }
        return index;
    }

    /**
     * The method reports that a segment can meet the portal.
     * A null ink or null bounds returns true.
     * The segment box is padded by the edge stroke plus sixteen.
     * The box meets the portal when it overlaps left, top, right, and bottom.
     * The method does not change the plate and does not count a skip.
     *
     * @param x1 The x1 is one end in layout units.
     * @param y1 The y1 is one end in layout units.
     * @param x2 The x2 is the other end in layout units.
     * @param y2 The y2 is the other end in layout units.
     * @param ink The ink carries the portal bounds.
     * @return The return value is true when the segment can be drawn.
     */
    private boolean segmentMeets(int x1, int y1, int x2, int y2, PlateInk ink) {
        if (ink == null || ink.bounds == null) {
            return true;
        }
        double pad = edgeStrokeWidth() + 16d;
        double left = Math.min(x1, x2) - pad;
        double right = Math.max(x1, x2) + pad;
        double top = Math.min(y1, y2) - pad;
        double bottom = Math.max(y1, y2) + pad;
        return right >= ink.bounds[0] && left <= ink.bounds[2]
                && bottom >= ink.bounds[1] && top <= ink.bounds[3];
    }

    /**
     * The method reports that a node can meet the portal.
     * A null ink, null bounds, or a null id returns true.
     * The box uses the spot, the painted size, and the letter box for the posted reach.
     * An intent with a posted count uses that count. Any other reach is zero.
     * The pad is the selection ring plus four.
     * The box meets the portal when it overlaps the bounds.
     * The method does not change the node and does not count a skip.
     *
     * @param id The id is an intent or a meat word.
     * @param ink The ink carries the portal bounds.
     * @return The return value is true when the node can be drawn.
     */
    private boolean nodeMeets(String id, PlateInk ink) {
        if (ink == null || ink.bounds == null || id == null) {
            return true;
        }
        int cx = spotX(id);
        int cy = spotY(id);
        int w = width(id);
        int h = height(id);
        boolean intent = pane.model().hasIntent(id);
        int reached = 0;
        if (intent && postedReach != null) {
            Integer counted = postedReach.get(id);
            if (counted != null) {
                reached = counted.intValue();
            }
        }
        int points = typePoints < 1 ? 1 : typePoints;
        int[] box = GraphSpan.box(id, intent, reached, points);
        double pad = selectionRingWidth() + 4d;
        double left = cx - Math.max(box[0], w / 2) - pad;
        double right = cx + Math.max(box[1], w / 2) + pad;
        double top = cy - Math.max(box[2], h / 2) - pad;
        double bottom = cy + Math.max(box[3], h / 2) + pad;
        return right >= ink.bounds[0] && left <= ink.bounds[2]
                && bottom >= ink.bounds[1] && top <= ink.bounds[3];
    }

    /**
     * One drawn plate. The caller posts it or drops it.
     * The image and the user seat do not change after the constructor.
     */
    private static final class PlateDraw {
        private final BufferedImage image;
        private final int ox;
        private final int oy;
        private final int wide;
        private final int high;
        private final double scale;
        private final int skips;

        /**
         * The constructor stores the image, the user origin, the user size, the device scale, and the skip count.
         * The image is not copied. The fields are not written again.
         *
         * @param image The image is the plate buffer.
         * @param ox The ox is the user origin.
         * @param oy The oy is the user origin.
         * @param wide The wide is the user width.
         * @param high The high is the user height.
         * @param scale The scale is device pixels per user pixel.
         * @param skips The skips are the marks this plate left undrawn.
         */
        private PlateDraw(BufferedImage image, int ox, int oy, int wide, int high, double scale, int skips) {
            this.image = image;
            this.ox = ox;
            this.oy = oy;
            this.wide = wide;
            this.high = high;
            this.scale = scale;
            this.skips = skips;
        }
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
        // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
        // A portal plate is drawn at its origin. It is not stretched across the canvas.
        int ox = plateX;
        int oy = plateY;
        int pw = plateUserWide > 0 ? plateUserWide : width;
        int ph = plateUserHigh > 0 ? plateUserHigh : height;
        // @aa-sdd L40 aetheris-plan-f-435.001.md FINESSE:f-435
        // A grown canvas paints charcoal on every pixel the plate does not cover.
        graphics.setColor(GROUND);
        graphics.fillRect(0, 0, width, height);
        if (!(graphics instanceof Graphics2D)) {
            graphics.drawImage(held, ox, oy, pw, ph, null);
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            AffineTransform tx = g2.getTransform();
            double sx = tx.getScaleX();
            double sy = tx.getScaleY();
            double used = plateScale;
            int expectW = (int) Math.ceil(pw * used);
            int expectH = (int) Math.ceil(ph * used);
            boolean device = used > 1.01d
                    && Math.abs(sx - used) < 0.05d
                    && Math.abs(sy - used) < 0.05d
                    && held.getWidth() == expectW
                    && held.getHeight() == expectH;
            if (!device) {
                g2.drawImage(held, ox, oy, pw, ph, null);
                return;
            }
            AffineTransform place = new AffineTransform();
            place.translate(tx.getTranslateX() + ox * sx, tx.getTranslateY() + oy * sy);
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

    /**
     * The method queues the portal plate.
     * A plate that is already queued is marked dirty and is not queued again.
     * The queue is the portal plus one viewport of margin. It is not the whole canvas.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private void requestPortal() {
        if (plateAsked) {
            plateDirty = true;
            return;
        }
        int[] box = portalBox();
        requestPlate(box[0], box[1], box[2], box[3]);
    }

    /**
     * The method queues one plate on the picture lane.
     * A plate that is already queued is marked dirty and is not queued again.
     * The event thread does not paint the field and does not allocate the image.
     *
     * @param x The plate origin in user pixels.
     * @param y The plate origin in user pixels.
     * @param wide The plate width in user pixels.
     * @param high The plate height in user pixels.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private void requestPlate(final int x, final int y, final int wide, final int high) {
        if (plateAsked) {
            plateDirty = true;
            return;
        }
        plateAsked = true;
        plateDirty = false;
        plateAsks = plateAsks + 1;
        final int queued = plateEpoch.get();
        final GraphPicture picture = this;
        GraphDesk.place(pane, new Runnable() {
            /**
             * The run paints the queued plate at the device scale.
             * The asked flag is cleared when the paint returns.
             * A plate marked dirty then clears that flag and queues the portal.
             * The run does not move the epoch.
             */
            @Override
            public void run() {
                try {
                    picture.paintPlatePinned(x, y, wide, high, picture.deviceScale(), queued);
                } finally {
                    plateAsked = false;
                    if (plateDirty) {
                        plateDirty = false;
                        requestPortal();
                    }
                }
            }
        });
    }

    /**
     * The method reads the portal plus one viewport of margin.
     * A sized viewport clips that seat to the canvas.
     * A viewport that is not sized uses the component. It does not use the whole canvas.
     *
     * @return The return value is origin x, origin y, width, and height.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private int[] portalBox() {
        int canvasW = Math.max(1, canvasWide);
        int canvasH = Math.max(1, canvasHigh);
        JViewport port = port();
        if (port != null && port.getWidth() > 1 && port.getHeight() > 1) {
            int vx = port.getViewPosition().x;
            int vy = port.getViewPosition().y;
            if (vx < 0) {
                vx = 0;
            }
            if (vy < 0) {
                vy = 0;
            }
            int vw = port.getWidth();
            int vh = port.getHeight();
            int x = vx - vw;
            int y = vy - vh;
            if (x < 0) {
                x = 0;
            }
            if (y < 0) {
                y = 0;
            }
            int right = vx + vw + vw;
            int bottom = vy + vh + vh;
            if (right > canvasW) {
                right = canvasW;
            }
            if (bottom > canvasH) {
                bottom = canvasH;
            }
            if (right < x + 1) {
                right = x + 1;
            }
            if (bottom < y + 1) {
                bottom = y + 1;
            }
            return new int[] {x, y, right - x, bottom - y};
        }
        int w = getWidth();
        int h = getHeight();
        if (w < 1) {
            w = 1;
        }
        if (h < 1) {
            h = 1;
        }
        if (w > canvasW) {
            w = canvasW;
        }
        if (h > canvasH) {
            h = canvasH;
        }
        return new int[] {0, 0, w, h};
    }

    /**
     * The method reports whether the visible rect sits inside the held plate.
     * A missing plate returns false.
     * A viewport that is not sized uses the component.
     *
     * @return The return value is true when the view is inside the plate.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private boolean coversView() {
        if (plate == null) {
            return false;
        }
        int vx;
        int vy;
        int vw;
        int vh;
        JViewport port = port();
        if (port != null && port.getWidth() > 1 && port.getHeight() > 1) {
            vx = port.getViewPosition().x;
            vy = port.getViewPosition().y;
            vw = port.getWidth();
            vh = port.getHeight();
        } else {
            vx = 0;
            vy = 0;
            vw = Math.max(1, getWidth());
            vh = Math.max(1, getHeight());
        }
        int pw = plateUserWide > 0 ? plateUserWide : Math.max(1, getWidth());
        int ph = plateUserHigh > 0 ? plateUserHigh : Math.max(1, getHeight());
        return vx >= plateX && vy >= plateY && vx + vw <= plateX + pw && vy + vh <= plateY + ph;
    }

    /**
     * The method watches the viewport.
     * A scroll that stays inside the plate blits it.
     * A shift that leaves the plate asks once.
     * A wheel write is already moving the view, so this watch stays quiet.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private void seatViewWatch() {
        if (viewWatch) {
            return;
        }
        if (!(getParent() instanceof JViewport)) {
            return;
        }
        viewWatch = true;
        JViewport port = (JViewport) getParent();
        port.addChangeListener(new ChangeListener() {
            /**
             * The change asks for a portal when a thumb is dragging or the view has left the plate.
             * A view that is already moving returns. A missing plate returns.
             * The listener does not paint the field and does not write the bars.
             *
             * @param event The event is the viewport change. The event is not read.
             */
            @Override
            public void stateChanged(ChangeEvent event) {
                if (viewMoving || plate == null) {
                    return;
                }
                // @aa-sdd L40 aetheris-plan-f-464.001.md FINESSE:f-464
                // A thumb drag asks while the bar moves. A wheel write is already moving and stays quiet.
                if (barAdjusting() || !coversView()) {
                    requestPortal();
                }
            }
        });
    }

    /**
     * The method paints the field with the colors this paint already chose.
     * The caller is off the event thread. The pixels land on a plate.
     *
     * @param graphics The graphics is the plate.
     * @param x The x is the plate origin in canvas pixels.
     * @param y The y is the plate origin in canvas pixels.
     * @param width The field width in pixels.
     * @param height The field height in pixels.
     * @return The return value is the number of marks this plate left undrawn.
     */
    private int paintField(Graphics graphics, int x, int y, int width, int height) {
        int[] count = new int[] {0};
        plateSkip.set(count);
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
            int rw = width < 1 ? 1 : width;
            int rh = height < 1 ? 1 : height;
            g.setColor(GROUND);
            g.fillRect(x, y, rw, rh);
            g.setColor(FIELD);
            g.fillRoundRect(x + 8, y + 8, Math.max(1, rw - 16), Math.max(1, rh - 16), 16, 16);
            Graphics2D nodes = (Graphics2D) g.create();
            try {
                double scale = zoomPercent / (double) ZOOM_BASIS;
                if (!(scale > 0d)) {
                    scale = 1d;
                }
                float strokeWidth = edgeStrokeWidth();
                // One solid stroke and one dotted stroke. A mark outside the portal stays off this plate.
                // @aa-sdd L40 aetheris-plan-f-455.001.md FINESSE:f-455
                PlateInk ink = new PlateInk(
                        new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND),
                        new BasicStroke(
                                strokeWidth, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] {8f, 6f}, 0f),
                        new double[] {x / scale, y / scale, (x + rw) / scale, (y + rh) / scale});
                nodes.scale(scale, scale);
                paintEdges(nodes, ink);
                paintNodes(nodes, ink);
            } finally {
                nodes.dispose();
            }
        } finally {
            g.dispose();
            plateSkip.remove();
        }
        return count[0];
    }

    /**
     * The method counts one mark this plate left undrawn.
     * A paint that is not holding a count leaves the published total alone.
     * The plate image is not changed.
     */
    private void countSkip() {
        int[] held = plateSkip.get();
        if (held != null) {
            held[0] = held[0] + 1;
        }
    }

    /**
     * The method watches one bar for the end of a thumb drag.
     * A null bar returns.
     * A drag asks while the thumb moves.
     * The lift asks when the plate is still dirty or the view has left the plate.
     * A wheel write is already moving the view, so this watch stays quiet.
     *
     * @param bar The bar is the upright bar or the bottom bar.
     * @param vertical True for the upright bar. False for the bottom bar.
     */
    // @aa-sdd L40 aetheris-plan-f-461.001.md FINESSE:f-461
    private void watchDrag(JScrollBar bar, boolean vertical) {
        if (bar == null) {
            return;
        }
        bar.getModel().addChangeListener(new ChangeListener() {
            /**
             * The change records whether this bar's thumb is down.
             * A view that is already moving returns after that record. A missing plate returns the same way.
             * A thumb that is down asks for the portal and returns.
             * A lift that was not a drag returns.
             * A lift asks when the plate is still dirty or the view has left the plate.
             * The listener does not write the bar value.
             *
             * @param event The event is the bar change. The event is not read.
             */
            @Override
            public void stateChanged(ChangeEvent event) {
                boolean adjusting = bar.getValueIsAdjusting();
                boolean held = vertical ? verticalDrag : horizontalDrag;
                if (vertical) {
                    verticalDrag = adjusting;
                } else {
                    horizontalDrag = adjusting;
                }
                if (viewMoving || plate == null) {
                    return;
                }
                // @aa-sdd L40 aetheris-plan-f-464.001.md FINESSE:f-464
                // The drag asks while the thumb moves. The lift asks when the plate is still dirty.
                if (adjusting) {
                    requestPortal();
                    return;
                }
                if (!held) {
                    return;
                }
                if (plateDirty || !coversView()) {
                    requestPortal();
                }
            }
        });
    }

    /**
     * The method reports whether a thumb drag is writing a bar.
     * The upright bar and the bottom bar are both read.
     * A missing pane reads as false.
     *
     * @return The return value is true while a thumb drag is down.
     */
    // @aa-sdd L40 aetheris-plan-f-461.001.md FINESSE:f-461
    private boolean barAdjusting() {
        JViewport port = port();
        if (port == null || !(port.getParent() instanceof JScrollPane)) {
            return false;
        }
        JScrollPane scroll = (JScrollPane) port.getParent();
        JScrollBar vertical = scroll.getVerticalScrollBar();
        if (vertical != null && vertical.getValueIsAdjusting()) {
            return true;
        }
        JScrollBar horizontal = scroll.getHorizontalScrollBar();
        return horizontal != null && horizontal.getValueIsAdjusting();
    }

    /**
     * The method reads the frame pad for one viewport.
     * The left pad is 1. The top pad is 1. The right pad is 2. The bottom pad is 2.
     * A bar that overlays one edge replaces that pad with the overlay.
     * A bar parked outside the view leaves that pad.
     *
     * @param port The port is the picture viewport.
     * @return The return value is left, top, right, and bottom.
     */
    // @aa-sdd L40 aetheris-plan-f-461.001.md FINESSE:f-461
    private static int[] framePad(JViewport port) {
        int left = 1;
        int top = 1;
        int right = 2;
        int bottom = 2;
        if (!(port.getParent() instanceof JScrollPane)) {
            return new int[] {left, top, right, bottom};
        }
        JScrollPane scroll = (JScrollPane) port.getParent();
        int viewLeft = port.getX();
        int viewTop = port.getY();
        int viewRight = viewLeft + port.getWidth();
        int viewBottom = viewTop + port.getHeight();
        JScrollBar vertical = scroll.getVerticalScrollBar();
        if (vertical != null && vertical.isVisible() && vertical.getWidth() > 0) {
            int barLeft = vertical.getX();
            int barRight = barLeft + vertical.getWidth();
            if (scroll.getComponentOrientation().isLeftToRight()) {
                if (barRight >= viewRight && barLeft < viewRight) {
                    right = viewRight - barLeft;
                }
            } else if (barLeft <= viewLeft && barRight > viewLeft) {
                left = barRight - viewLeft;
            }
        }
        JScrollBar horizontal = scroll.getHorizontalScrollBar();
        if (horizontal != null && horizontal.isVisible() && horizontal.getHeight() > 0) {
            int barTop = horizontal.getY();
            int barBottom = barTop + horizontal.getHeight();
            if (barBottom >= viewBottom && barTop < viewBottom) {
                bottom = viewBottom - barTop;
            }
        }
        if (left < 1) {
            left = 1;
        }
        if (right < 1) {
            right = 1;
        }
        if (bottom < 1) {
            bottom = 1;
        }
        return new int[] {left, top, right, bottom};
    }

    /**
     * The method paints the orange frame on the view.
     * The ink is #FF6600.
     * The stroke is one device pixel.
     * The corner is a round arc.
     * A larger canvas leaves the frame.
     * A scroll leaves the frame.
     * A resize of the view moves the frame.
     * A bar that overlays the view moves that edge to the bar's inner edge.
     *
     * @param g The graphics is the screen after the plate.
     * @param width The picture width in pixels.
     * @param height The picture height in pixels.
     */
    // @aa-sdd L40 aetheris-plan-f-404.001.md FINESSE:f-404
    // @aa-sdd L40 aetheris-plan-f-405.001.md FINESSE:f-405
    private void paintPortal(Graphics2D g, int width, int height) { // @aa-sdd PK-1520 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        double userX = 1d;
        double userY = 1d;
        double userW = Math.max(1, width - 3);
        double userH = Math.max(1, height - 3);
        JViewport port = port();
        if (port != null && port.getWidth() > 2 && port.getHeight() > 2) {
            Point view = port.getViewPosition();
            int[] pad = framePad(port);
            userX = view.x + pad[0];
            userY = view.y + pad[1];
            userW = Math.max(1, port.getWidth() - pad[0] - pad[2]);
            userH = Math.max(1, port.getHeight() - pad[1] - pad[3]);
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

    /**
     * The method paints the edges that belong on this plate.
     * An arrow is used when the picture is focused or the page is 1 through 8.
     * Each intent walks the relation order, skips a relation with no targets, and darkens an edge when either end is excluded or disabled.
     * Meat-sourced held edges are painted next, then each meat word's edges, then the referent edges.
     * The seats are not moved.
     *
     * @param g The graphics is the scaled picture.
     * @param ink The ink carries the strokes and the portal.
     */
    private void paintEdges(Graphics2D g, PlateInk ink) {
        GraphModel model = pane.model();
        boolean arrow = pane.focused() || (pane.page() >= 1 && pane.page() <= 8);
        Map<String, Map<String, List<String>>> index = portalEdges(model);
        for (String id : model.intentIds()) {
            Map<String, List<String>> byRelation = index.get(id);
            for (String relation : RELATIONS) {
                // @aa-sdd L40 aetheris-plan-f-396.001.md FINESSE:f-396
                Color color = intentColor(id);
                List<String> targets = byRelation == null ? null : byRelation.get(relation);
                if (targets == null) {
                    continue;
                }
                for (int t = 0; t < targets.size(); t++) {
                    String target = targets.get(t);
                    boolean grey = model.excluded(id) || model.disabled(id)
                            || model.excluded(target) || model.disabled(target);
                    paintEdge(g, id, target, grey ? darker(color) : color, arrow, false, ink);
                }
            }
        }
        paintKeptEdges(g, arrow, ink);
        for (String id : model.intentIds()) {
            for (String word : model.meatWords(id)) {
                paintWordEdges(g, word, arrow, ink);
            }
        }
        paintReferentEdges(g, ink);
    }

    /**
     * The method draws each edge whose source is meat.
     * An intent source is already drawn.
     * The edge wears the intent color.
     *
     * @param g The graphics is the scaled picture.
     * @param arrow The arrow is drawn when the picture asks for it.
     * @param ink The ink carries the strokes and the portal.
     */
    // @aa-sdd L40 aetheris-plan-f-375.001.md FINESSE:f-375
    private void paintKeptEdges(Graphics2D g, boolean arrow, PlateInk ink) {
        GraphModel model = pane.model();
        for (String[] edge : model.heldEdges()) {
            if (model.hasIntent(edge[0])) {
                continue;
            }
            // @aa-sdd L40 aetheris-plan-f-396.001.md FINESSE:f-396
            Color color = intentColor(edge[0]);
            boolean grey = model.excluded(edge[0]) || model.disabled(edge[0])
                    || model.excluded(edge[2]) || model.disabled(edge[2]);
            paintEdge(g, edge[0], edge[2], grey ? darker(color) : color, arrow, false, ink);
        }
    }

    /**
     * The method draws a dotted edge from the focused intent to each referent mate.
     * An open picture leaves that stroke off. The glyph is the clue there.
     *
     * @param g The graphics is the scaled picture.
     * @param ink The ink carries the strokes and the portal.
     */
    // @aa-sdd L40 aetheris-plan-f-362.001.md FINESSE:f-362
    private void paintReferentEdges(Graphics2D g, PlateInk ink) {
        if (!pane.focused()) {
            return;
        }
        String focus = pane.focusId();
        if (focus == null) {
            return;
        }
        for (String mate : pane.model().referentMates(focus)) {
            paintEdge(g, focus, mate, REFERENT, false, true, ink);
        }
    }

    /**
     * The method paints the edges of one meat word.
     * The tether is the first end when it exists.
     * Each word edge is added when that end is not already in the list.
     * Each end is drawn in the intent color of that end, darkened when that end is excluded or disabled.
     * The word glyph is not painted here.
     *
     * @param g The graphics is the scaled picture.
     * @param word The word is the meat word.
     * @param arrow The arrow is drawn when the picture asks for it.
     * @param ink The ink carries the strokes and the portal.
     */
    private void paintWordEdges(Graphics2D g, String word, boolean arrow, PlateInk ink) {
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
            paintEdge(g, word, end, color, arrow, false, ink);
        }
    }

    /**
     * The method paints one edge when both ends are shown and the segment meets the portal.
     * A hidden end returns and does not count a skip.
     * A segment outside the portal counts one skip and returns.
     * The stroke and the two render hints are saved.
     * Antialiasing and a pure stroke are set. A dotted edge uses the dotted stroke. Any other edge uses the solid stroke.
     * The line is drawn. An arrow is drawn only when the edge asks for one and the stroke is not dotted.
     * The stroke and the hints are restored.
     * The seats are not moved.
     *
     * @param g The graphics is the scaled picture.
     * @param from The from end is the source.
     * @param to The to end is the target.
     * @param color The color is the edge ink.
     * @param arrow True when the line wears an arrow.
     * @param dotted True when the stroke is dotted.
     * @param ink The ink carries the strokes and the portal.
     */
    private void paintEdge(
            Graphics2D g, String from, String to, Color color, boolean arrow, boolean dotted, PlateInk ink) {
        if (!pane.shown(from) || !pane.shown(to)) {
            return;
        }
        if (!segmentMeets(spotX(from), spotY(from), spotX(to), spotY(to), ink)) {
            countSkip();
            return;
        }
        Stroke kept = g.getStroke();
        Object strokeControl = g.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        Object antialias = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        try {
            // @aa-sdd L40 aetheris-plan-f-398.001.md FINESSE:f-398
            // @aa-sdd L40 aetheris-plan-f-407.001.md FINESSE:f-407
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setStroke(dotted ? ink.dotted : ink.solid);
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
     * @param ink The ink carries the portal.
     */
    // @aa-sdd L40 aetheris-plan-f-407.001.md FINESSE:f-407
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    private void paintNodes(Graphics2D g, PlateInk ink) {
        Stroke kept = g.getStroke();
        Object strokeControl = g.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        Object antialias = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setStroke(new BasicStroke(1f));
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        try {
            paintIntents(g, ink);
            paintWords(g, ink);
            paintLetters(g, ink);
        } finally {
            g.setStroke(kept);
            restoreHint(g, RenderingHints.KEY_STROKE_CONTROL, strokeControl,
                    RenderingHints.VALUE_STROKE_NORMALIZE);
            restoreHint(g, RenderingHints.KEY_ANTIALIASING, antialias,
                    RenderingHints.VALUE_ANTIALIAS_ON);
        }
    }

    /**
     * The method puts one render hint back.
     * A saved value is restored. A null saved value uses the fallback.
     * Other hints are left alone.
     *
     * @param g The graphics is the picture.
     * @param key The key is the hint to restore.
     * @param saved The saved value is the hint from before the paint. Null means it was unset.
     * @param fallback The fallback is used when the saved value is null.
     */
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

    /**
     * The method returns the selection ring in layout units.
     * The picture scales by zoom / ZOOM_BASIS, so this width lands on 2 screen pixels.
     * The cap and the join are round.
     *
     * @return The return value is the stroke width in layout units.
     */
    // @aa-sdd L40 aetheris-plan-f-450.001.md FINESSE:f-450
    float selectionRingWidth() {
        return 2f * ZOOM_BASIS / (float) Math.max(1, zoomPercent);
    }

    /**
     * The method paints the electric blue ring.
     * The stroke is two screen pixels.
     * The cap is round. The join is round. The curve stays smooth.
     *
     * @param g The graphics is the scaled picture.
     * @param ring The ring is the ellipse around the node.
     */
    // @aa-sdd L40 aetheris-plan-f-450.001.md FINESSE:f-450
    void markSelection(Graphics2D g, Ellipse2D.Double ring) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setStroke(new BasicStroke(selectionRingWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(SELECT);
        g.draw(ring);
    }

    /**
     * The method draws one edge from rim to rim.
     * A length below one returns and draws nothing.
     * The line starts at the source rim and stops at the target rim.
     * A gap below two returns and draws nothing.
     * The line is drawn in the given color.
     * An arrow adds two wings twelve units back and five units to each side. A line with no arrow stops after the shaft.
     * The seats are not moved.
     *
     * @param g The graphics is the scaled picture.
     * @param from The from end is the source.
     * @param to The to end is the target.
     * @param color The color is the edge ink.
     * @param arrow True when the line wears an arrow.
     */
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

    /**
     * The method returns how far an edge must stand off one node along a unit direction.
     * A glyph that is not an intent ring and not a meat stone returns zero.
     * A referent uses the diamond radius. A half span below one half returns zero, and a flat direction returns zero.
     * Any other stone uses the ellipse radius. A flat direction returns zero.
     * The method does not change the node.
     *
     * @param id The id is an intent or a meat word.
     * @param ux The ux is the unit direction.
     * @param uy The uy is the unit direction.
     * @return The return value is that distance in layout units.
     */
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

    /**
     * The method reports that a meat word meets two or more intents.
     * The count is the intent ends of the id.
     * The method does not change the model.
     *
     * @param id The id is a meat word.
     * @return The return value is true when that count is at least two.
     */
    private boolean joined(String id) {
        return intentEnds(id).size() >= 2;
    }

    /**
     * The method returns the first intent end of a meat word.
     * An empty end list returns null.
     * Later ends are not returned.
     * The method does not change the model.
     *
     * @param id The id is a meat word.
     * @return The return value is that intent, or null.
     */
    private String parentIntent(String id) {
        List<String> ends = intentEnds(id);
        if (ends.isEmpty()) {
            return null;
        }
        return ends.get(0);
    }

    /**
     * The method lists the intent ends of one id.
     * A tether that names an intent is first.
     * Each word edge that names an intent is added when it is not already in the list.
     * The method does not change the model.
     *
     * @param id The id is a meat word.
     * @return The return value is those intent ids.
     */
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

    /**
     * The method paints each shown intent that meets the portal.
     * A hidden intent is skipped and is not counted.
     * An intent outside the portal counts one skip and is not drawn.
     * Meat words are not painted here.
     *
     * @param g The graphics is the scaled picture.
     * @param ink The ink carries the portal.
     */
    private void paintIntents(Graphics2D g, PlateInk ink) {
        for (String id : pane.model().intentIds()) {
            if (!pane.shown(id)) {
                continue;
            }
            if (!nodeMeets(id, ink)) {
                countSkip();
                continue;
            }
            paintNode(g, id);
        }
    }

    /**
     * The method paints each shown meat word that meets the portal.
     * A hidden word is skipped and is not counted.
     * A word outside the portal counts one skip and is not drawn.
     * Intent rings are not painted here.
     *
     * @param g The graphics is the scaled picture.
     * @param ink The ink carries the portal.
     */
    private void paintWords(Graphics2D g, PlateInk ink) {
        for (String id : pane.model().intentIds()) {
            for (String word : pane.model().meatWords(id)) {
                if (!pane.shown(word)) {
                    continue;
                }
                if (!nodeMeets(word, ink)) {
                    countSkip();
                    continue;
                }
                paintNode(g, word);
            }
        }
    }

    /**
     * The method paints one node and the marks that sit on it.
     * An opacity below one composites the glyph. The prior composite is restored after the glyph and the selection.
     * A meat referent paints the diamond. A meat chip, circle, or dot paints the stone.
     * An intent paints the ring, and a pinned intent fills the well.
     * Any other glyph fills and strokes an oval.
     * A lost node draws an orange hairline around the glyph. A chosen node draws the selection ring. Those strokes are restored.
     * A rejected node paints the slash after the composite is restored.
     * The seat is not moved.
     *
     * @param g The graphics is the scaled picture.
     * @param id The id is an intent or a meat word.
     */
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
            Object strokeControl = g.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
            Object alias = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
            Ellipse2D.Double ring = new Ellipse2D.Double(left - 3, top - 3, w + 6, h + 6);
            try {
                if (pane.lost(id)) {
                    g.setStroke(deviceHairline(g));
                    g.setColor(FRAME);
                    g.draw(ring);
                }
                if (chosen) {
                    // @aa-sdd L40 aetheris-plan-f-341.001.md FINESSE:f-341
                    // @aa-sdd L40 aetheris-plan-f-361.001.md FINESSE:f-361
                    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
                    // @aa-sdd L40 aetheris-plan-f-450.001.md FINESSE:f-450
                    markSelection(g, ring);
                }
            } finally {
                g.setStroke(mark);
                restoreHint(g, RenderingHints.KEY_STROKE_CONTROL, strokeControl,
                        RenderingHints.VALUE_STROKE_NORMALIZE);
                restoreHint(g, RenderingHints.KEY_ANTIALIASING, alias,
                        RenderingHints.VALUE_ANTIALIAS_ON);
            }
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
    private void paintRejectSlash(Graphics2D g, int left, int top, int w, int h) { // @aa-sdd PK-1494 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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

    /**
     * The method paints one intent ring.
     * A pinned band is at least three and about a twelfth of the diameter. An open band is a third, and at least ten.
     * The band is capped so the hole keeps at least four pixels of room.
     * A shadow ring is filled down and to the right, then the ink gradient fills the ring.
     * A dark arc sits on the lower right. A light arc sits on the upper left. The hole repeats that pair.
     * A short white shine sits on the upper arc.
     * A pinned ring fills a disk in the well with the same gradient.
     * The stroke and the paint are restored. The seat is not moved.
     *
     * @param g The graphics is the scaled picture.
     * @param left The left edge is the node box.
     * @param top The top edge is the node box.
     * @param d The d is the node span.
     * @param ink The ink is the intent color.
     * @param chosen True when the node is selected.
     * @param pinned True when the intent is pinned.
     */
    // @aa-sdd L40 aetheris-plan-f-369.001.md FINESSE:f-369
    private void paintIntentRing(Graphics2D g, int left, int top, int d, Color ink, boolean chosen, boolean pinned) { // @aa-sdd PK-1499 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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
    private static Stroke deviceHairline(Graphics2D g) { // @aa-sdd PK-1516 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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
    private void paintReferentMark(Graphics2D g, int left, int top, int w, int h, Color ink, boolean chosen) { // @aa-sdd PK-1492 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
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

    /**
     * The method builds a diamond path around a center.
     * The path visits the top, the right, the bottom, and the left, then closes.
     * The path is not filled.
     *
     * @param cx The cx is the center.
     * @param cy The cy is the center.
     * @param hw The hw is the half width.
     * @param hh The hh is the half height.
     * @return The return value is that path.
     */
    private static Shape diamond(double cx, double cy, double hw, double hh) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(cx, cy - hh);
        path.lineTo(cx + hw, cy);
        path.lineTo(cx, cy + hh);
        path.lineTo(cx - hw, cy);
        path.closePath();
        return path;
    }

    /**
     * The method paints one meat stone.
     * A square span is a disc. Any other span is a round rectangle whose arc is at least eight.
     * A shadow is filled down and to the right, then the ink gradient fills the stone.
     * A disc draws a dark lower arc, a light upper arc, and a white shine when the span is at least twelve.
     * A chip clips to the round rectangle, fills two gloss ovals, and fills a deep oval along the bottom.
     * The clip, the stroke, and the paint are restored. The seat is not moved.
     *
     * @param g The graphics is the scaled picture.
     * @param left The left edge is the node box.
     * @param top The top edge is the node box.
     * @param w The width is the meat span.
     * @param h The height is the meat span.
     * @param ink The ink is the meat fill.
     * @param chosen True when the node is selected.
     */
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

    /**
     * The method mixes one color channel toward another.
     * The step is the rounded distance times the amount.
     * A result below zero becomes zero. A result above 255 becomes 255.
     * The method does not change a color object.
     *
     * @param channel The channel is the starting byte.
     * @param toward The toward value is the far byte.
     * @param amount The amount is the fraction of the way. Zero stays. One arrives.
     * @return The return value is the mixed byte.
     */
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

    /**
     * The method lifts a color toward white.
     * Each channel is mixed toward 255 by the amount.
     * The input color is not changed.
     *
     * @param color The color is the starting ink.
     * @param amount The amount is the fraction toward white.
     * @return The return value is the new color.
     */
    private static Color lift(Color color, float amount) {
        return new Color(
                mix(color.getRed(), 255, amount),
                mix(color.getGreen(), 255, amount),
                mix(color.getBlue(), 255, amount));
    }

    /**
     * The method shades a color toward black.
     * The fraction toward black is one minus the kept fraction.
     * Each channel is mixed toward zero by that fraction.
     * The input color is not changed.
     *
     * @param color The color is the starting ink.
     * @param keep The keep fraction stays in the color. One leaves it. Zero is black.
     * @return The return value is the new color.
     */
    private static Color shade(Color color, float keep) {
        float toward = 1f - keep;
        return new Color(
                mix(color.getRed(), 0, toward),
                mix(color.getGreen(), 0, toward),
                mix(color.getBlue(), 0, toward));
    }

    /**
     * The method paints the names that meet the portal.
     * The ink is the letter color. The face is the seated point size.
     * A shown intent whose box meets the portal is drawn above and to the right of its spot.
     * A shown meat word whose box meets the portal is drawn to the right of its stone.
     * A name outside the portal is skipped and is not counted here.
     * The glyphs are not painted here.
     *
     * @param g The graphics is the scaled picture.
     * @param ink The ink carries the portal.
     */
    private void paintLetters(Graphics2D g, PlateInk ink) {
        g.setColor(LETTER);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, GraphSpan.letterFace(typePoints)));
        for (String id : pane.model().intentIds()) {
            if (pane.shown(id) && nodeMeets(id, ink)) {
                g.drawString(id, spotX(id) + 8, spotY(id) - 8);
            }
            for (String word : pane.model().meatWords(id)) {
                if (!pane.shown(word) || !nodeMeets(word, ink)) {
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

    /**
     * The method reads the horizontal spot where a node is drawn.
     * The spot is the origin, the pan, the shift, and the horizontal seat.
     * The method does not change the pan or the seat.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that spot.
     */
    int spotX(String id) {
        return ORIGIN_X + panX + shiftX + seatX(id);
    }

    /**
     * The method reads the vertical spot where a node is drawn.
     * The spot is the origin, the pan, the shift, and the vertical seat.
     * The method does not change the pan or the seat.
     *
     * @param id The id is an intent or a meat word.
     * @return The return value is that spot.
     */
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

    /**
     * The method reads one close-canvas seat.
     * An open picture returns the stored layout seat. A leftover ring is dropped first.
     * A focused picture ensures the ring, then returns the stored close seat.
     * An id that is not on the ring returns the stored layout seat.
     * A focused picture does not drop the ring. This method does not assign a coordinate.
     *
     * @param id The id is an intent or a meat word.
     * @param horizontal True reads the horizontal seat. False reads the vertical seat.
     * @return The return value is that seat.
     */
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

    /**
     * The method seats the close ring when the focus has changed.
     * A null focus returns and leaves the ring.
     * A ring already stored for this focus returns and leaves those seats.
     * Any other focus places the ring again.
     */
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

    /**
     * The method places the close ring around one focus.
     * The previous ring is copied, then the four lists are cleared and the focus name is stored.
     * The focus keeps a held seat when it had one. Otherwise it uses the stored layout seat.
     * Each shown meat word keeps a held seat, or sits at the same offset from the focus as its layout seat.
     * A hidden meat word with no held seat is left off the ring.
     * Each other shown intent keeps a held seat, or sits on a ring that starts at the top and walks clockwise.
     * The radius clears the meat words and keeps neighboring doors at least a short chord apart.
     * A held id that was not seated again is appended.
     * The stored layout seats are not written.
     *
     * @param focus The focus is the open intent.
     */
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

    /**
     * The method appends one close-ring seat.
     * The id, the two coordinates, and the held flag are added at the end of the four lists.
     * An id already on the ring is not replaced.
     *
     * @param id The id is an intent or a meat word.
     * @param x The x is the horizontal seat.
     * @param y The y is the vertical seat.
     * @param held True when a drag owns this seat.
     */
    private void putClose(String id, int x, int y, boolean held) {
        closeIds.add(id);
        closeX.add(Integer.valueOf(x));
        closeY.add(Integer.valueOf(y));
        closeHeld.add(Boolean.valueOf(held));
    }

    /**
     * The method finds one id in a list.
     * The first equal id returns its index.
     * A miss returns minus one.
     * The list is not changed.
     *
     * @param ids The ids are the close-ring names.
     * @param id The id is the name to find.
     * @return The return value is the index, or minus one.
     */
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
        measureSeat(source);
        // @aa-sdd L40 aetheris-plan-f-391.001.md FINESSE:f-391
        // The plate paints the model this measure already holds. It does not open the vault.
        // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
        // The first plate is the portal plus one viewport of margin.
        paintPortalPlate();
    }

    /**
     * The picture thread stores the reach this measure gathered.
     * The plate is a separate post. A queued measure can skip that post.
     *
     * @param source The snapshot the model thread handed over.
     */
    private void measureSeat(GraphModel source) {
        // @aa-sdd L40 aetheris-plan-f-390.001.md FINESSE:f-390
        shellHolding = false;
        GraphModel model = source == null ? pane.model() : source;
        Map<String, Integer> reach = new HashMap<String, Integer>();
        if (model != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                noteGather();
                reach.put(id, Integer.valueOf(GraphSpan.gather(model, id)));
            }
        }
        fit(model, reach);
        postedReach = reach;
    }

    /**
     * The method measures a generation that was queued at an epoch.
     * The reach is stored. The plate is posted only when that epoch is still current.
     * The call does not move the epoch.
     *
     * @param queued The epoch this measure was queued at.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private void measurePinned(int queued) {
        measureSeat(null);
        if (plateEpoch.get() != queued) {
            return;
        }
        int[] box = portalBox();
        paintPlatePinned(box[0], box[1], box[2], box[3], deviceScale(), queued);
    }

    /**
     * The method paints the portal plate off the event thread.
     * The event thread queues that plate and returns.
     * A sized viewport paints the portal plus one viewport of margin.
     * A viewport that is not sized paints the component. It does not paint the whole canvas.
     */
    // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
    private void paintPortalPlate() {
        int[] box = portalBox();
        if (EventQueue.isDispatchThread()) {
            requestPlate(box[0], box[1], box[2], box[3]);
            return;
        }
        paintPlateAt(box[0], box[1], box[2], box[3], deviceScale());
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
     * The method counts marks the last plate left undrawn.
     * A mark inside the portal is not in this count.
     *
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-455.001.md FINESSE:f-455
    int portalSkips() {
        return portalSkips;
    }

    /**
     * The method counts gathers of the graph.
     * The picture lane moves this. Another picture can finish a walk while this event is still running.
     * The event thread does not move this.
     *
     * @return The return value is that count.
     */
    static int gatherWalks() {
        return gatherWalks;
    }

    /**
     * The method counts gathers that ran on the event thread.
     * A picture lane does not move this. The event thread does not gather.
     *
     * @return The return value is that count.
     */
    static int eventGathers() {
        return eventGathers;
    }

    /**
     * The method records one gather.
     * A gather on the event thread counts on both totals. A picture lane counts only the lane total.
     * The method does not read the graph.
     */
    private static void noteGather() {
        if (EventQueue.isDispatchThread()) {
            eventGathers = eventGathers + 1;
        }
        gatherWalks = gatherWalks + 1;
    }

    /**
     * The method reports that a generation has been posted.
     * The read is the posted reach map.
     * The method does not change the picture.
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
     * A measure that is already waiting returns and is not posted again.
     * The asked flag is set and the current epoch is captured.
     * The lane stores the reach and posts the plate when the epoch is still current.
     * The epoch is not moved here. The event thread does not gather.
     */
    private void askPictureMeasure() {
        if (measureAsked) {
            return;
        }
        measureAsked = true;
        final int queued = plateEpoch.get();
        final GraphPicture picture = this;
        GraphDesk.place(pane, new Runnable() {
            /**
             * The run measures the generation that was queued at this epoch.
             * The asked flag is cleared on the event thread after that measure.
             * The picture is revalidated and the held plate is shown.
             * That show does not ask for another plate.
             */
            @Override
            public void run() {
                try {
                    picture.measurePinned(queued);
                } finally {
                    SwingUtilities.invokeLater(new Runnable() {
                        /**
                         * The run clears the asked flag, revalidates, and shows the plate.
                         * The measure already painted its plate. This blit does not ask again.
                         * The epoch is not moved.
                         */
                        @Override
                        public void run() {
                            picture.measureAsked = false;
                            picture.revalidate();
                            // @aa-sdd L40 aetheris-plan-f-432.001.md FINESSE:f-432
                            // The measure already painted its plate. This blit does not ask again.
                            picture.showPlate();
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
     * The method does not measure and does not change the picture.
     *
     * @return True when the event thread keeps the measured size.
     */
    private boolean walkPaints() {
        return EventQueue.isDispatchThread() && GraphDesk.passing(pane);
    }

    /**
     * The method fits the canvas to the nodes.
     * On the event thread a missing post asks the picture lane to measure and returns. The canvas is not fitted on that call.
     * On the event thread a posted reach fits with that reach and returns. It does not gather again.
     * Off the event thread the fit gathers as it walks.
     * The component size is not set here.
     */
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

    /**
     * The method stores the canvas that holds every shown node.
     * The measure count increases by one.
     * Each shown intent contributes its box. A posted reach is used when the map has that id. A missing map gathers.
     * Each shown meat word contributes its box with a reach of zero.
     * A box that starts inside the thirty-two pixel pad grows the shift. The shift does not shrink.
     * The canvas is the far edge plus the shift plus forty-eight, at least 640 by 480, scaled by the zoom, and not below the grown size.
     * A result below one becomes one.
     * The component size is not set. The pan is not written.
     *
     * @param model The model is the graph. A null model leaves the floor size.
     * @param reach The reach is the posted generation. Null gathers each intent.
     */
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
                    noteGather();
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

    /**
     * The method reports that a dragged node and its meat words sit inside the canvas.
     * A box that would grow the shift or the canvas returns false.
     *
     * @param id The id is the dragged node.
     * @param reach The reach is the posted generation. A missing id counts as zero.
     * @return The return value is true when the full fit can wait.
     */
    // @aa-sdd L40 aetheris-plan-f-455.001.md FINESSE:f-455
    private boolean insideCanvas(String id, Map<String, Integer> reach) {
        if (id == null || pane == null || pane.model() == null) {
            return false;
        }
        if (!boxInside(id, pane.model().hasIntent(id), reach)) {
            return false;
        }
        if (!pane.model().hasIntent(id)) {
            return true;
        }
        List<String> words = pane.model().meatWords(id);
        for (int i = 0; i < words.size(); i++) {
            if (!boxInside(words.get(i), false, reach)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The method reports that one node box already fits the canvas.
     * A hidden node returns true.
     * An intent uses the posted reach when the map has that id. A word uses a reach of zero.
     * A box that would grow the shift past the thirty-two pixel pad returns false.
     * A zoomed span above the canvas on either axis returns false.
     * The shift and the canvas are not written.
     *
     * @param id The id is an intent or a meat word.
     * @param intent True when the id is an intent.
     * @param reach The reach is the posted generation. A missing id counts as zero.
     * @return The return value is true when the full fit can leave this box.
     */
    private boolean boxInside(String id, boolean intent, Map<String, Integer> reach) {
        if (!pane.shown(id)) {
            return true;
        }
        int reached = 0;
        if (intent && reach != null) {
            Integer counted = reach.get(id);
            if (counted != null) {
                reached = counted.intValue();
            }
        }
        int points = typePoints < 1 ? 1 : typePoints;
        int[] held = hold(id, intent, reached, points);
        if (held[0] < 32 - shiftX || held[1] < 32 - shiftY) {
            return false;
        }
        int spanX = held[2] + shiftX + 48;
        int spanY = held[3] + shiftY + 48;
        if (spanX < 640) {
            spanX = 640;
        }
        if (spanY < 480) {
            spanY = 480;
        }
        int wide = spanX * zoomPercent / ZOOM_BASIS;
        int high = spanY * zoomPercent / ZOOM_BASIS;
        if (wide < 1) {
            wide = 1;
        }
        if (high < 1) {
            high = 1;
        }
        return wide <= canvasWide && high <= canvasHigh;
    }

    /**
     * The method returns the box of one node before the shift is applied.
     * The spot is the origin, the pan, and the seat. The shift is not included.
     * The span comes from the graph span of this id, the intent flag, the reach, and the point size.
     * The four values are left, top, right, and bottom.
     * The method does not change the seat.
     *
     * @param id The id is an intent or a meat word.
     * @param intent True when the id is an intent.
     * @param reached The reached count sizes an intent. A word passes zero.
     * @param points The points are the seated font size.
     * @return The return value is left, top, right, and bottom.
     */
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
     * Empty ground names the canvas move.
     * That hint waits the control hover delay, shows, and then leaves.
     * The manager does not keep the empty-ground hint.
     * Each row stays on one line.
     *
     * @param event The event is the pointer.
     * @return The return value is the node. Empty ground returns null.
     */
    @Override
    public String getToolTipText(MouseEvent event) {
        if (event == null || pane == null || pane.model() == null) {
            return getToolTipText();
        }
        String words = hoverWords(event.getX(), event.getY());
        if (GROUND_TIP.equals(words)) {
            return null;
        }
        return words;
    }

    /**
     * The method names the node under the pointer.
     * Empty ground names the canvas move.
     *
     * @param x The x is a screen pixel on this picture.
     * @param y The y is a screen pixel on this picture.
     * @return The node tip, or the canvas hint.
     */
    String hoverWords(int x, int y) {
        if (pane == null || pane.model() == null) {
            return GROUND_TIP;
        }
        String hit = nodeAt(laid(x), laid(y));
        if (hit == null) {
            return GROUND_TIP;
        }
        if (!pane.model().hasIntent(hit)) {
            return hit;
        }
        return intentTip(hit, turnWords(pane.model(), hit, pane.turnRows()));
    }

    /**
     * Empty ground waits the same hover delay as a control, shows the hint, then closes.
     * The hint stays down until the pointer leaves the empty ground.
     * A press hides the hint. The wait starts again after the release.
     * A node leaves this hint idle.
     *
     * @param x The x is a screen pixel on this picture.
     * @param y The y is a screen pixel on this picture.
     * @param now The now is the clock in milliseconds.
     * @param moved True when the pointer moved on this call.
     * @param pressed True when a button is down.
     * @param inside True when the pointer is on this picture.
     */
    // @aa-sdd L40 aetheris-plan-f-422.001.md FINESSE:f-422
    void seatGround(int x, int y, long now, boolean moved, boolean pressed, boolean inside) {
        groundX = x;
        groundY = y;
        if (!inside) {
            groundTip = GroundTip.IDLE;
            groundSettled = Long.MIN_VALUE;
            stopGroundTimer();
            publishGround(null, x, y);
            return;
        }
        if (pressed) {
            if (groundTip != GroundTip.SPENT) {
                groundTip = GroundTip.IDLE;
                groundSettled = Long.MIN_VALUE;
            }
            stopGroundTimer();
            publishGround(null, x, y);
            return;
        }
        if (pane != null && pane.model() != null && nodeAt(laid(x), laid(y)) != null) {
            groundTip = GroundTip.IDLE;
            groundSettled = Long.MIN_VALUE;
            stopGroundTimer();
            publishGround(null, x, y);
            return;
        }
        ToolTipManager tips = ToolTipManager.sharedInstance();
        int delay = tips.getInitialDelay();
        if (!tips.isEnabled() || delay >= GROUND_OFF_MS) {
            groundTip = GroundTip.IDLE;
            groundSettled = Long.MIN_VALUE;
            stopGroundTimer();
            publishGround(null, x, y);
            return;
        }
        if (groundTip == GroundTip.SPENT) {
            stopGroundTimer();
            publishGround(null, x, y);
            return;
        }
        if (groundTip == GroundTip.IDLE) {
            if (moved || groundSettled == Long.MIN_VALUE) {
                groundSettled = now;
            }
            long quiet = now - groundSettled;
            if (quiet < delay) {
                armGround(delay - quiet);
                publishGround(null, x, y);
                return;
            }
            groundTip = GroundTip.OPEN;
            groundOpened = now;
        }
        long held = now - groundOpened;
        if (held >= GROUND_HOLD_MS) {
            groundTip = GroundTip.SPENT;
            stopGroundTimer();
            publishGround(null, x, y);
            return;
        }
        armGround(GROUND_HOLD_MS - held);
        publishGround(GROUND_TIP, x, y);
    }

    /**
     * The method returns the hint currently shown on empty ground.
     * Null means the hint is down.
     *
     * @return The hint, or null.
     */
    String groundShown() {
        return groundPopupText;
    }

    /**
     * The method asks for another look after the wait that remains.
     * A picture that is not on screen leaves the clock to the caller.
     *
     * @param waitMs The wait is the remaining milliseconds.
     */
    private void armGround(long waitMs) {
        if (groundTimer == null || !isDisplayable()) {
            return;
        }
        int delay = (int) Math.max(1L, Math.min(waitMs, Integer.MAX_VALUE));
        groundTimer.setInitialDelay(delay);
        groundTimer.restart();
    }

    /**
     * The method stops the ground timer.
     * A null timer is left alone.
     * The ground state is not changed.
     */
    private void stopGroundTimer() {
        if (groundTimer != null) {
            groundTimer.stop();
        }
    }

    /**
     * The method shows the hint, or takes it down.
     * A picture that is not on screen keeps the words and skips the window.
     *
     * @param text The hint. Null takes the window down.
     * @param x The x is a screen pixel on this picture.
     * @param y The y is a screen pixel on this picture.
     */
    private void publishGround(String text, int x, int y) {
        if (text == null) {
            groundPopupText = null;
            if (groundPopup != null) {
                groundPopup.hide();
                groundPopup = null;
            }
            return;
        }
        if (text.equals(groundPopupText) && (groundPopup != null || !isShowing())) {
            return;
        }
        if (groundPopup != null) {
            groundPopup.hide();
            groundPopup = null;
        }
        groundPopupText = text;
        if (!isShowing()) {
            return;
        }
        JToolTip tip = createToolTip();
        tip.setTipText(text);
        Point screen = getLocationOnScreen();
        groundPopup = PopupFactory.getSharedInstance().getPopup(this, tip, screen.x + x, screen.y + y + 20);
        groundPopup.show();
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

    /**
     * The method escapes one tip row for HTML.
     * A null text returns an empty string.
     * Ampersand, less-than, and greater-than are replaced, in that order.
     * The input string is not changed.
     *
     * @param text The text is one row.
     * @return The return value is the escaped row.
     */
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
     * The row does not change after it is built.
     */
    public static final class TurnRow {
        private final String card;
        private final String label;
        private final boolean excluded;

        /**
         * The constructor keeps the card, the heading, and the excluded mark.
         * A null card is stored as an empty string. A null heading is stored as an empty string.
         * The excluded mark is stored as given.
         * The row does not change after this return.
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
         * The read is the card stored on this row.
         * The method does not change the row.
         *
         * @return The card.
         */
        public String card() {
            return card;
        }

        /**
         * The method returns the heading.
         * The read is the label stored on this row.
         * The method does not change the row.
         *
         * @return The label.
         */
        public String label() {
            return label;
        }

        /**
         * The method reports the excluded mark.
         * The read is the excluded flag stored on this row.
         * The method does not change the row.
         *
         * @return True when the canvas marks this turn excluded.
         */
        public boolean excluded() {
            return excluded;
        }
    }

    /**
     * The reader that supplies the canvas turns for one hover.
     * The picture asks for the rows. This picture does not implement the read.
     */
    public interface TurnRoll {
        /**
         * The method returns the canvas turns in deck order.
         * The picture reads the list. This method has no body here.
         *
         * @return The rows.
         */
        List<TurnRow> rows();
    }

    /**
     * The method names the node under a layout point.
     * An intent that covers the point is returned first.
     * Otherwise the meat words are walked from the last intent backward, and from the last word backward.
     * The first word whose box or name covers the point is returned.
     * No cover returns null.
     * The method does not select a node.
     *
     * @param x The x is the layout coordinate.
     * @param y The y is the layout coordinate.
     * @return The return value is that id, or null.
     */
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

    /**
     * The method counts the intents reached from one start by a relation walk.
     * The start is seen and is not counted.
     * Each relation target that has not been seen is queued and counted.
     * The model is not changed.
     *
     * @param start The start is one intent.
     * @return The return value is the number of other intents reached.
     */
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
     * A mood aim stays uncolored and does not occupy an index.
     * A stored color stays that color and still occupies its index, so the next intent takes the next well color.
     * The walk starts at the first intent on every seal.
     * A saver hears the new index once when a color is stored.
     *
     * @param model The model is the graph. A null model stores nothing.
     */
    private void sealIntentColors(GraphModel model) { // @aa-sdd PK-1487 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        if (model == null || sealing) {
            return;
        }
        sealing = true;
        try {
            int span = paletteSpan;
            boolean moved = false;
            List<String> ids = model.intentIds();
            int cursor = -1;
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                if (model.moodAim(id)) {
                    continue;
                }
                cursor = cursor + 1;
                String stored = model.color(id);
                if (stored != null && !stored.isEmpty()) {
                    continue;
                }
                String chosen = wellInk(cursor);
                model.setColor(id, chosen);
                paletteOwned.put(id, chosen);
                moved = true;
            }
            if (cursor >= 0) {
                paletteAt = Math.floorMod(cursor, span);
            }
            if (moved && paletteAsk != null) {
                paletteAsk.run();
            }
        } finally {
            sealing = false;
        }
    }

    /**
     * The method returns the color a new intent stores for one index.
     * A slot the operator recolored returns that color.
     * A slot that still wears the generated ink returns the named well color.
     * A later index returns the generated slot.
     * The model is not written.
     *
     * @param index The index is the well slot. A negative index wraps.
     * @return The return value is the hex color.
     */
    private String wellInk(int index) {
        int span = paletteSpan < 1 ? 1 : paletteSpan;
        int at = Math.floorMod(index, span);
        String slot = slots.ink(at);
        String generated = paletteHex(at, span);
        if (slot != null && !slot.equalsIgnoreCase(generated)) {
            return slot;
        }
        if (at < PALETTE.length) {
            return PALETTE[at];
        }
        return slot;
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
     * A size below one returns one.
     * A size above 100 returns 100.
     * Any other size is returned as given.
     * The method does not change the picture.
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
     * The read is the stored span.
     * The method does not change the picture.
     *
     * @return The return value is from 1 through 100.
     */
    public int paletteSpan() {
        return paletteSpan;
    }

    /**
     * The method sets the palette size for this picture.
     * A size below 1 becomes 1. A size above 100 becomes 100.
     * The clamped size is stored, and the slot table is fitted to that size.
     * The model colors are not rewritten here.
     *
     * @param span The span is the palette size.
     */
    public void paletteSpan(int span) {
        paletteSpan = clampSpan(span);
        slots.fit(paletteSpan);
    }

    /**
     * The method returns the color stored on one palette slot.
     * An index past the span wraps.
     *
     * @param index The index is the palette slot.
     * @return The return value is the hex color.
     */
    // @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
    public String paletteInk(int index) {
        return slots.ink(index);
    }

    /**
     * The method stores a color on one palette slot.
     * Each intent that wears the old color takes the new color.
     * The next paint reads the stored colors.
     *
     * @param index The index is the palette slot.
     * @param hex The hex is the new color.
     */
    // @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
    public void recolorPalette(int index, String hex) {
        slots.recolor(pane.model(), index, hex, paletteOwned);
        storePaletteUser();
        closePalette();
        repaint();
    }

    /**
     * The method seats one user's palette overrides on this picture.
     * The generated colors are restored first.
     * A missing file leaves those colors.
     * Loading sets slot ink. It does not walk the model.
     * An empty user leaves the slots and stores nothing.
     *
     * @param home The home is the {@code .casserole} directory.
     * @param user The user is the login that owns the overrides.
     */
    // @aa-sdd L40 aetheris-plan-f-448.001.md FINESSE:f-448
    public void bindPaletteUser(File home, String user) {
        String name = GraphPaletteSeat.userName(user);
        if (home == null || name.length() == 0) {
            paletteUser = "";
            paletteHome = null;
            paletteBlocked = false;
            return;
        }
        paletteUser = name;
        paletteHome = home;
        slots.wearDefaults();
        GraphPaletteSeat.Page page = GraphPaletteSeat.read(GraphPaletteSeat.file(home, name));
        paletteBlocked = page.blocked();
        if (page.blocked()) {
            return;
        }
        for (Map.Entry<Integer, String> entry : page.slots().entrySet()) {
            slots.lay(entry.getKey().intValue(), entry.getValue());
        }
    }

    /**
     * The method writes the slots that differ from the generated color.
     * A blocked file is left untouched.
     * An empty override deletes the file.
     */
    private void storePaletteUser() {
        if (paletteBlocked || paletteUser.length() == 0 || paletteHome == null) {
            return;
        }
        GraphPaletteSeat.write(GraphPaletteSeat.file(paletteHome, paletteUser), slots.overrides());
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

    /**
     * The method takes the next palette color that is not already worn.
     * The scan starts after the ring colors.
     * The first unworn palette color is returned. The worn list is not changed.
     * When every later color is worn, the next color is the palette at the reuse index, and that index advances.
     *
     * @param worn The worn list is the inks already taken.
     * @return The return value is the hex color.
     */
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

    /**
     * The method reports that a worn list already holds one ink.
     * The compare ignores case.
     * A null entry is skipped.
     * The list is not changed.
     *
     * @param worn The worn list is the inks already taken.
     * @param ink The ink is the hex color to test.
     * @return The return value is true when the ink is already worn.
     */
    private static boolean wears(List<String> worn, String ink) {
        for (String held : worn) {
            if (held != null && held.equalsIgnoreCase(ink)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The method decodes a hex color.
     * A leading hash is removed. The remaining text is read as a base-sixteen integer.
     * The method does not store the color.
     *
     * @param hex The hex is the color text.
     * @return The return value is that color.
     */
    private static Color decode(String hex) {
        String text = hex;
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        return new Color(Integer.parseInt(text, 16));
    }

    /**
     * The method darkens a color to one third of each channel.
     * The input color is not changed.
     *
     * @param color The color is the starting ink.
     * @return The return value is the darker color.
     */
    private static Color darker(Color color) {
        return new Color(color.getRed() / 3, color.getGreen() / 3, color.getBlue() / 3);
    }

    /**
     * The method names the smallest intent whose box or name covers a layout point.
     * Each intent that covers the point is measured by width times height. An area below one is read as one.
     * The smallest area wins. An equal area replaces the earlier intent.
     * No cover returns null.
     * The method does not select an intent.
     *
     * @param x The x is the layout coordinate.
     * @param y The y is the layout coordinate.
     * @return The return value is that intent, or null.
     */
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

    /**
     * The method reports that a node box or its name covers a layout point.
     * The box is centered on the spot and uses the painted width and height.
     * A point inside that box returns true.
     * Any other point is tested against the name.
     * The method does not change the node.
     *
     * @param id The id is an intent or a meat word.
     * @param x The x is the layout coordinate.
     * @param y The y is the layout coordinate.
     * @return The return value is true when the node covers the point.
     */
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
        int size = GraphSpan.letterFace(typePoints);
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
/*****************************************************************************************
 * End of Class: GraphPicture.java 122026
 ****************************************************************************************/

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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The slot colors a graph seal hands to nodes.
 * Slot 0 starts as the first ring color. A later slot starts as the generated color.
 * A chooser stores a new color on one slot. Nodes that wear the old color take the new color.
 *
 * @author clayl (2026-12-13)
 */
public final class GraphPalette {

    private static final int CAP = 100;
    private final List<String> inks = new ArrayList<String>();

    /**
     * The constructor starts an empty slot list.
     * No color is generated and the model is not read.
     * {@link #open(int)} fills the list.
     */
    private GraphPalette() {
    }

    /**
     * The method builds one slot for each index in the span.
     * It constructs an empty table and then fits that table to the span.
     * A span below 1 becomes 1. A span above 100 becomes 100.
     * The model is not read.
     *
     * @param span The span is the palette size.
     * @return The return value is that table.
     */
    public static GraphPalette open(int span) {
        GraphPalette palette = new GraphPalette();
        palette.fit(span);
        return palette;
    }

    /**
     * The method grows or shrinks the table to the span.
     * A span below 1 is read as 1. A span above 100 is read as 100.
     * When the table is longer than that size, the tail is cleared and the method returns.
     * A slot that remains keeps its color. The model is not read.
     * When the table is shorter, each missing index takes the generated color for that index and the new size.
     * A table that is already the right size writes nothing.
     *
     * @param span The span is the palette size.
     */
    public void fit(int span) {
        int size = span < 1 ? 1 : Math.min(span, CAP);
        if (inks.size() > size) {
            inks.subList(size, inks.size()).clear();
            return;
        }
        for (int i = inks.size(); i < size; i++) {
            inks.add(GraphPicture.paletteHex(i, size));
        }
    }

    /**
     * The method reports how many slots this table holds.
     * It returns the list size and does not add or remove a slot.
     * A table that {@link #fit(int)} has shaped holds 1 through 100.
     *
     * @return The return value is that size.
     */
    public int slotCount() {
        return inks.size();
    }

    /**
     * The method returns the color stored on one slot.
     * An empty table does not wrap. It returns the generated color for that index in a span of 1.
     * Any other index is wrapped into the table with a floor modulus, including a negative index.
     * The table is not written. The model is not read.
     *
     * @param index The index is the palette slot.
     * @return The return value is the hex color.
     */
    public String ink(int index) {
        if (inks.isEmpty()) {
            return GraphPicture.paletteHex(index, 1);
        }
        return inks.get(Math.floorMod(index, inks.size()));
    }

    /**
     * The method stores a color on one slot.
     * An empty table returns before the slot, the model, and the owned map are touched.
     * A color that does not normalize returns the same way, and the slot stays.
     * The index is wrapped into the table. The old color is read, then the slot takes the new color.
     * When the old and new colors match, ignoring case, the method returns.
     * The model and the owned map are not walked in that case.
     * Each intent whose stored color matches the old slot, ignoring case, takes the new color.
     * A null model skips that walk. Meat words are not recolored.
     * An owned seal that matches the old slot, ignoring case, keeps the new color as a seal.
     * A null owned map skips that walk. A color that does not match stays.
     *
     * @param model The model is the graph. A null model stores the slot only.
     * @param index The index is the palette slot. It wraps into the table.
     * @param hex The hex is the new color. A color that is not six digits is left unused.
     * @param owned The owned map is the seals this picture stored. A null map skips that walk.
     */
    public void recolor(GraphModel model, int index, String hex, Map<String, String> owned) {
        if (inks.isEmpty()) {
            return;
        }
        String next = normalize(hex);
        if (next == null) {
            return;
        }
        int at = Math.floorMod(index, inks.size());
        String old = inks.get(at);
        inks.set(at, next);
        if (old.equalsIgnoreCase(next)) {
            return;
        }
        if (model != null) {
            List<String> ids = model.intentIds();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                String stored = model.color(id);
                if (stored != null && stored.equalsIgnoreCase(old)) {
                    model.setColor(id, next);
                }
            }
        }
        if (owned == null) {
            return;
        }
        for (Map.Entry<String, String> entry : owned.entrySet()) {
            String held = entry.getValue();
            if (held != null && held.equalsIgnoreCase(old)) {
                entry.setValue(next);
            }
        }
    }

    /**
     * The method puts every slot back on the generated color.
     * The size is the current list size. Each index is set to the generated color for that index and size.
     * An empty table writes nothing. The model is left unread.
     */
    public void wearDefaults() {
        int size = inks.size();
        for (int i = 0; i < size; i++) {
            inks.set(i, GraphPicture.paletteHex(i, size));
        }
    }

    /**
     * The method stores one slot color.
     * An index below 0 or at or past the list size returns, and the index does not wrap.
     * A color that does not normalize returns, and that slot stays.
     * Any other pair replaces that one index. Other slots stay.
     * The model is left unread.
     *
     * @param index The index is the palette slot. An index outside the span is left unused.
     * @param hex The hex is the color. A color that is not six digits is left unused.
     */
    public void lay(int index, String hex) {
        if (index < 0 || index >= inks.size()) {
            return;
        }
        String next = normalize(hex);
        if (next == null) {
            return;
        }
        inks.set(index, next);
    }

    /**
     * The method lists the slots whose color differs from the generated color.
     * A new map is built. Each stored color is compared with the generated color for that index, ignoring case.
     * A null stored color is absent. A slot that matches the generated color is absent.
     * The key is the slot index. The value is the hex color already stored.
     * The slot list is not written. The model is not read.
     *
     * @return The return value is that override reference.
     */
    public Map<Integer, String> overrides() {
        Map<Integer, String> out = new LinkedHashMap<Integer, String>();
        int size = inks.size();
        for (int i = 0; i < size; i++) {
            String ink = inks.get(i);
            String generated = GraphPicture.paletteHex(i, size);
            if (ink != null && !ink.equalsIgnoreCase(generated)) {
                out.put(Integer.valueOf(i), ink);
            }
        }
        return out;
    }

    /**
     * The method turns a typed color into #RRGGBB.
     * A null argument returns null. The text is trimmed, and one leading hash is removed.
     * A missing hash is accepted. A length other than 6 returns null.
     * Each remaining character must be a decimal digit or a hex letter. Any other character returns null.
     * The result is a hash plus those six characters in upper case.
     * No slot is written.
     *
     * @param hex The hex is the typed color. A null value returns null.
     * @return The return value is the color, or null.
     */
    public static String normalize(String hex) {
        if (hex == null) {
            return null;
        }
        String text = hex.trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        if (text.length() != 6) {
            return null;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean digit = (c >= '0' && c <= '9')
                    || (c >= 'a' && c <= 'f')
                    || (c >= 'A' && c <= 'F');
            if (!digit) {
                return null;
            }
        }
        return "#" + text.toUpperCase(Locale.ROOT);
    }
}
/*****************************************************************************************
 * End of Class: GraphPalette.java 122026
 ****************************************************************************************/

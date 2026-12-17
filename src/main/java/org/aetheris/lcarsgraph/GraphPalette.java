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
// @aa-sdd L40 aetheris-plan-f-442.001.md FINESSE:f-442
public final class GraphPalette {

    private static final int CAP = 100;
    private final List<String> inks = new ArrayList<String>();

    private GraphPalette() {
    }

    /**
     * The method builds one slot for each index in the span.
     * A span below 1 becomes 1. A span above 100 becomes 100.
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
     * A slot that already holds a color keeps that color.
     * A new slot takes the generated color.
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
     *
     * @return The return value is from 1 through 100.
     */
    public int slotCount() {
        return inks.size();
    }

    /**
     * The method returns the color stored on one slot.
     * An index past the span wraps.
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
     * Each intent whose stored color matches the old slot takes the new color.
     * An owned seal that matches the old slot keeps the new color as a seal.
     * A color that does not match stays.
     *
     * @param model The model is the graph. A null model stores the slot only.
     * @param index The index is the palette slot.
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
     * The model is left unread.
     */
    public void wearDefaults() {
        int size = inks.size();
        for (int i = 0; i < size; i++) {
            inks.set(i, GraphPicture.paletteHex(i, size));
        }
    }

    /**
     * The method stores one slot color.
     * The model is left unread.
     * A color that is not six digits is left unused.
     * An index outside the span is left unused.
     *
     * @param index The index is the palette slot.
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
     * A slot that matches the generated color is absent.
     * The key is the slot index. The value is the hex color.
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
     * A missing hash is accepted. Any other shape returns null.
     *
     * @param hex The hex is the typed color.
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

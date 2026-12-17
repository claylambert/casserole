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

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.roux.session.RegionOwner;

/**
 * The override reference for one user's palette.
 * The file keeps a slot that differs from the generated color.
 * A slot that matches the generated color is absent.
 * Loading the file sets slot ink. It does not walk the model.
 *
 * @author clayl (2026-12-14)
 */
// @aa-sdd L40 aetheris-plan-f-448.001.md FINESSE:f-448
public final class GraphPaletteSeat {

    private GraphPaletteSeat() {
    }

    /**
     * The method returns the folder name for one login.
     * An empty name stays empty.
     * A name that is not a safe folder name becomes {@code anon}.
     *
     * @param raw The raw value is the login.
     * @return The return value is the folder name, or an empty string.
     */
    public static String userName(String raw) {
        if (raw == null || raw.length() == 0) {
            return "";
        }
        if (!RegionOwner.isValid(raw)) {
            return "anon";
        }
        return raw;
    }

    /**
     * The method returns {@code aetheris-palette-{user}.yaml} inside the casserole directory.
     *
     * @param home The home is the {@code .casserole} directory.
     * @param user The user is the folder name from {@link #userName(String)}.
     * @return The return value is that file.
     */
    public static File file(File home, String user) {
        return new File(home, "aetheris-palette-" + user + ".yaml");
    }

    /**
     * One read of an override file.
     * {@code blocked} means the version is not 1.
     * A blocked file contributes no slots.
     */
    public static final class Page {
        private final boolean blocked;
        private final Map<Integer, String> slots;

        private Page(boolean blocked, Map<Integer, String> slots) {
            this.blocked = blocked;
            this.slots = slots;
        }

        /**
         * The method reports whether this file stays unread.
         *
         * @return The return value is true when the version is not 1.
         */
        public boolean blocked() {
            return blocked;
        }

        /**
         * The method returns the slot overrides.
         * A blocked file returns an empty map.
         *
         * @return The return value is the slot index and the hex color.
         */
        public Map<Integer, String> slots() {
            return slots;
        }
    }

    /**
     * The method reads one override file.
     * A missing file is an empty page and is not blocked.
     * A version other than 1 is blocked.
     * A slot line that is not an index and a six-digit color is skipped.
     *
     * @param file The file is {@link #file(File, String)}.
     * @return The return value is that page.
     */
    public static Page read(File file) {
        Map<Integer, String> empty = new LinkedHashMap<Integer, String>();
        if (file == null || !file.isFile()) {
            return new Page(false, empty);
        }
        String text;
        try {
            text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return new Page(true, empty);
        }
        boolean sawVersion = false;
        Map<Integer, String> slots = new LinkedHashMap<Integer, String>();
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].replace("\r", "").trim();
            if (line.length() == 0 || line.charAt(0) == '#') {
                continue;
            }
            if (line.startsWith("version:")) {
                if (sawVersion) {
                    return new Page(true, empty);
                }
                String rest = line.substring("version:".length()).trim();
                if (!"1".equals(rest)) {
                    return new Page(true, empty);
                }
                sawVersion = true;
                continue;
            }
            if (!sawVersion) {
                return new Page(true, empty);
            }
            if ("slots:".equals(line)) {
                continue;
            }
            int colon = line.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            int index;
            try {
                index = Integer.parseInt(line.substring(0, colon).trim());
            } catch (NumberFormatException ex) {
                continue;
            }
            if (index < 0 || index > 99) {
                continue;
            }
            String right = line.substring(colon + 1).trim();
            if (right.length() >= 2 && right.charAt(0) == '"' && right.charAt(right.length() - 1) == '"') {
                right = right.substring(1, right.length() - 1);
            }
            String hex = GraphPalette.normalize(right);
            if (hex == null) {
                continue;
            }
            slots.put(Integer.valueOf(index), hex);
        }
        if (!sawVersion) {
            return new Page(true, empty);
        }
        return new Page(false, slots);
    }

    /**
     * The method writes the override reference.
     * An empty map deletes the file.
     * The bytes are version 1 and the changed slots, in index order.
     *
     * @param file The file is {@link #file(File, String)}.
     * @param slots The slots are the overrides. A null map deletes the file.
     */
    public static void write(File file, Map<Integer, String> slots) {
        if (file == null) {
            return;
        }
        if (slots == null || slots.isEmpty()) {
            if (file.isFile()) {
                file.delete();
            }
            return;
        }
        List<Integer> keys = new ArrayList<Integer>(slots.keySet());
        Collections.sort(keys);
        StringBuilder body = new StringBuilder();
        body.append("version: 1\n");
        body.append("slots:\n");
        int written = 0;
        for (int i = 0; i < keys.size(); i++) {
            Integer key = keys.get(i);
            String hex = GraphPalette.normalize(slots.get(key));
            if (hex == null || key == null || key.intValue() < 0 || key.intValue() > 99) {
                continue;
            }
            body.append("  ");
            body.append(key.intValue());
            body.append(": \"");
            body.append(hex);
            body.append("\"\n");
            written = written + 1;
        }
        if (written == 0) {
            if (file.isFile()) {
                file.delete();
            }
            return;
        }
        try {
            File parent = file.getParentFile();
            if (parent != null) {
                Files.createDirectories(parent.toPath());
            }
            Files.write(file.toPath(), body.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            return;
        }
    }
}

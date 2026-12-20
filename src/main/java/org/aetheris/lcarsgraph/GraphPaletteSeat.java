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
public final class GraphPaletteSeat {

    /**
     * The constructor blocks an instance.
     * The file helpers are static. No palette file is read and no model is walked.
     */
    private GraphPaletteSeat() {
    }

    /**
     * The method returns the folder name for one login.
     * A null name or a name of length 0 returns an empty string.
     * A name that {@link org.roux.session.RegionOwner#isValid(String)} rejects returns {@code anon}.
     * Any other name is returned as given. No file is created and the model is not read.
     *
     * @param raw The raw value is the login. A null value returns an empty string.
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
     * The file object is built from that home and that name. The file is not created, read, or written.
     * The model is not walked.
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
     * {@code blocked} means the read rejected the file, including a version that is not 1.
     * A blocked file contributes no slots.
     * The page does not walk the model and does not reread the file.
     */
    public static final class Page {
        private final boolean blocked;
        private final Map<Integer, String> slots;

        /**
         * The constructor stores the blocked flag and the slot map.
         * The map is kept as given and is not copied.
         * The file is not read again.
         *
         * @param blocked The blocked flag is true when this page contributes no slots.
         * @param slots The slots are the overrides this page holds.
         */
        private Page(boolean blocked, Map<Integer, String> slots) {
            this.blocked = blocked;
            this.slots = slots;
        }

        /**
         * The method reports whether this page was blocked.
         * It returns the stored flag and does not read the file again.
         * A true flag means the read rejected the file. The slot map is not consulted.
         *
         * @return The return value is true when this page was blocked.
         */
        public boolean blocked() {
            return blocked;
        }

        /**
         * The method returns the slot map this page holds.
         * The same map is returned, not a copy. A later put on it changes the page.
         * The file is not read again and the blocked flag is not checked here.
         *
         * @return The return value is the slot index and the hex color.
         */
        public Map<Integer, String> slots() {
            return slots;
        }
    }

    /**
     * The method reads one override file.
     * A null file or a path that is not a file returns an empty page and is not blocked.
     * A read that throws returns an empty page and is blocked. The model is not walked.
     * Each line is split on a line feed, a carriage return is removed, and the line is trimmed.
     * An empty line or a line whose first character is {@code #} is skipped.
     * A second {@code version:} line returns an empty blocked page.
     * The first {@code version:} must be the text 1 after the colon, or the page is blocked and empty.
     * Any other line before a version line returns an empty blocked page.
     * A {@code slots:} line is skipped. A line with no colon, or a colon at the start, is skipped.
     * An index that is not an integer, or an index outside 0 through 99, is skipped.
     * A quoted value loses one pair of surrounding quotes. A value that does not normalize is skipped.
     * A kept slot stores the normalized color under that index, replacing an earlier value for the same index.
     * A file that never carried a version line returns an empty blocked page.
     * Any other file returns the slots it kept and is not blocked.
     *
     * @param file The file is {@link #file(File, String)}. A null file is an empty page.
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
     * A null file returns and does not delete. The model is not walked.
     * A null map or an empty map deletes the file when it is a file, then returns.
     * The keys are copied and sorted. The body starts with version 1 and a slots line.
     * A null key, an index outside 0 through 99, or a value that does not normalize is skipped.
     * Each kept line is two spaces, the index, a colon, and the color in quotes.
     * When no line is kept, the file is deleted if it is a file, and nothing is written.
     * Otherwise the parent directories are created when the file has a parent, and the body is written as UTF-8.
     * A write that throws returns. The bytes are version 1 and the changed slots, in index order.
     *
     * @param file The file is {@link #file(File, String)}. A null file writes nothing.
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
/*****************************************************************************************
 * End of Class: GraphPaletteSeat.java 122026
 ****************************************************************************************/

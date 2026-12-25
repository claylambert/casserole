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

package org.aetheris.swing;

import java.io.File;

/**
 * The class {@code AetherisFileName} names a canvas export file.
 * A bare name gains {@code .aetheris}.
 * A name that already ends in {@code .aetheris} stays.
 * A name that already has another extension stays.
 */
public final class AetherisFileName {

    /**
     * The suffix a bare canvas export gains.
     */
    public static final String EXTENSION = ".aetheris";

    private AetherisFileName() {
    }

    /**
     * The method withExportExtension applies {@code .aetheris} when the name does not state one.
     * A null file returns null.
     * A name that ends in {@code .aetheris}, in any letter case, returns the same file.
     * A name whose last dot sits after the first character already states an extension, and that file returns.
     * Every other name returns a file in the same folder whose name gains {@code .aetheris}.
     *
     * @param file The file the export dialog returned.
     * @return The file the export writes, or null.
     */
    public static File withExportExtension(File file) {
        if (file == null) {
            return null;
        }
        String name = file.getName();
        if (name.length() == 0 || endsWithAetheris(name)) {
            return file;
        }
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            return file;
        }
        File parent = file.getParentFile();
        if (parent == null) {
            return new File(name + EXTENSION);
        }
        return new File(parent, name + EXTENSION);
    }

    /**
     * The method endsWithAetheris reports whether a name already ends in {@code .aetheris}.
     * The match ignores letter case.
     *
     * @param name The file name, without its folder.
     * @return True when the name already ends in {@code .aetheris}.
     */
    private static boolean endsWithAetheris(String name) {
        int n = name.length();
        int m = EXTENSION.length();
        if (n < m) {
            return false;
        }
        return name.regionMatches(true, n - m, EXTENSION, 0, m);
    }
}

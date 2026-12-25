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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;

import org.junit.jupiter.api.Test;

/**
 * The class checks a canvas export name.
 * A bare name gains {@code .aetheris}. A stated extension stays. The test opens no window.
 */
class AetherisFileNameTest {

    /**
     * The method checks a bare name, a name that already ends in {@code .aetheris}, and a name with another extension.
     * A null file stays null.
     */
    @Test
    void aBareExportNameGainsAetheris() {
        assertNull(AetherisFileName.withExportExtension(null));
        assertEquals(new File("C:\\box\\canvas.aetheris"),
                AetherisFileName.withExportExtension(new File("C:\\box\\canvas")));
        assertEquals(new File("C:\\box\\canvas.aetheris"),
                AetherisFileName.withExportExtension(new File("C:\\box\\canvas.aetheris")));
        assertEquals(new File("C:\\box\\canvas.AETHERIS"),
                AetherisFileName.withExportExtension(new File("C:\\box\\canvas.AETHERIS")));
        assertEquals(new File("C:\\box\\canvas.txt"),
                AetherisFileName.withExportExtension(new File("C:\\box\\canvas.txt")));
        assertEquals(new File("canvas.aetheris"),
                AetherisFileName.withExportExtension(new File("canvas")));
    }
}

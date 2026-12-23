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

package org.aetheris.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.aetheris.wire.AmwpCodec;
import org.junit.jupiter.api.Test;

/**
 * The class checks {@code pool.line-cap}.
 * A missing key and a bad value keep 8 mebibytes. A stated count is seated. The frame check uses that cap.
 * The test opens no socket and no window.
 */
class AetherisYamlLineCapTest {

    /**
     * The method checks a missing key, a stated count, and a bad count.
     * The seated cap follows the file. A count below 1 keeps 8 mebibytes.
     *
     * @throws Exception The method throws this exception when the temporary file cannot be written.
     */
    @Test
    void theLineCapLivesInTheYaml() throws Exception {
        int prior = AetherisYaml.lineCap();
        Path missing = Files.createTempFile("line-cap-missing", ".yaml");
        Path stated = Files.createTempFile("line-cap-stated", ".yaml");
        Path bad = Files.createTempFile("line-cap-bad", ".yaml");
        try {
            Files.writeString(missing, "aetheris:\n  amwp:\n    enabled: true\n", StandardCharsets.UTF_8);
            AetherisYaml quiet = AetherisYaml.load(new String[] {"--aetheris-yaml", missing.toString()});
            assertEquals(AetherisYaml.LINE_CAP_DEFAULT, quiet.getLineCap());
            assertEquals(8 * 1024 * 1024, AetherisYaml.lineCap());
            Files.writeString(stated, "aetheris:\n  pool:\n    line-cap: 4096\n", StandardCharsets.UTF_8);
            AetherisYaml yaml = AetherisYaml.load(new String[] {"--aetheris-yaml", stated.toString()});
            assertEquals(4096, yaml.getLineCap());
            assertEquals(4096, AetherisYaml.lineCap());
            assertTrue(AmwpCodec.fits(new byte[4000]));
            assertFalse(AmwpCodec.fits(new byte[4096]));
            Files.writeString(bad, "aetheris:\n  pool:\n    line-cap: nope\n", StandardCharsets.UTF_8);
            AetherisYaml broken = AetherisYaml.load(new String[] {"--aetheris-yaml", bad.toString()});
            assertEquals(AetherisYaml.LINE_CAP_DEFAULT, broken.getLineCap());
            Files.writeString(bad, "aetheris:\n  pool:\n    line-cap: 0\n", StandardCharsets.UTF_8);
            AetherisYaml zero = AetherisYaml.load(new String[] {"--aetheris-yaml", bad.toString()});
            assertEquals(AetherisYaml.LINE_CAP_DEFAULT, zero.getLineCap());
        } finally {
            AetherisYaml.seatLineCap(prior);
            Files.deleteIfExists(missing);
            Files.deleteIfExists(stated);
            Files.deleteIfExists(bad);
        }
    }
}

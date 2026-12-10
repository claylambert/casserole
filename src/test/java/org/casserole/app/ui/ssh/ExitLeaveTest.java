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

package org.casserole.app.ui.ssh;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

/**
 * The exit path stays inside the class that is already loaded.
 */
class ExitLeaveTest {

    /**
     * The leave does not construct a numbered inner class.
     * The frame read and the widget close are methods on {@link SshClientApp}.
     */
    @Test
    void theExitPathStaysInTheLoadedClass() throws IOException {
        byte[] image;
        try (InputStream in = SshClientApp.class.getResourceAsStream("SshClientApp.class")) {
            assertNotNull(in);
            image = readFully(in);
        }
        Pool pool = Pool.read(image);
        assertTrue(pool.hasMethod("captureForLeave"));
        assertTrue(pool.hasMethod("finishLeave"));
        byte[] code = pool.code("persistAndLeave", "()V");
        assertNotNull(code);
        ArrayList<String> created = new ArrayList<String>();
        int ip = 0;
        while (ip < code.length) {
            int op = code[ip] & 0xFF;
            if (op == 0xBB) {
                int index = ((code[ip + 1] & 0xFF) << 8) | (code[ip + 2] & 0xFF);
                created.add(pool.className(index));
            }
            ip += lengthAt(code, ip);
        }
        for (int i = 0; i < created.size(); i++) {
            assertFalse(created.get(i).indexOf('$') >= 0, created.get(i));
        }
    }

    private static byte[] readFully(InputStream in) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) >= 0) {
            if (n > 0) {
                raw.write(buf, 0, n);
            }
        }
        return raw.toByteArray();
    }

    private static int lengthAt(byte[] code, int ip) {
        int op = code[ip] & 0xFF;
        if (op == 0x10 || op == 0x12 || op == 0x15 || op == 0x16 || op == 0x17 || op == 0x18
            || op == 0x19 || op == 0x36 || op == 0x37 || op == 0x38 || op == 0x39 || op == 0x3A
            || op == 0xA9) {
            return 2;
        }
        if (op == 0x11 || op == 0x13 || op == 0x14 || op == 0x84
            || (op >= 0x99 && op <= 0xA8) || (op >= 0xB2 && op <= 0xB8)
            || op == 0xBB || op == 0xBD || op == 0xC0 || op == 0xC1 || op == 0xC6 || op == 0xC7) {
            return 3;
        }
        if (op == 0xC5) {
            return 4;
        }
        if (op == 0xB9 || op == 0xBA) {
            return 5;
        }
        if (op == 0xC4) {
            int wide = code[ip + 1] & 0xFF;
            return wide == 0x84 ? 6 : 4;
        }
        if (op == 0xAA) {
            int align = (ip + 4) & ~3;
            int low = readInt(code, align + 4);
            int high = readInt(code, align + 8);
            return (align + 12 + (4 * (high - low + 1))) - ip;
        }
        if (op == 0xAB) {
            int align = (ip + 4) & ~3;
            int pairs = readInt(code, align + 4);
            return (align + 8 + (8 * pairs)) - ip;
        }
        return 1;
    }

    private static int readInt(byte[] raw, int at) {
        return ((raw[at] & 0xFF) << 24)
            | ((raw[at + 1] & 0xFF) << 16)
            | ((raw[at + 2] & 0xFF) << 8)
            | (raw[at + 3] & 0xFF);
    }

    private static int u2(byte[] raw, int at) {
        return ((raw[at] & 0xFF) << 8) | (raw[at + 1] & 0xFF);
    }

    /**
     * The constant pool and the one method body this test reads.
     */
    private static final class Pool {
        private final String[] utf8;
        private final int[] classUtf8;
        private final byte[] image;
        private final int methodsAt;

        private Pool(String[] utf8, int[] classUtf8, byte[] image, int methodsAt) {
            this.utf8 = utf8;
            this.classUtf8 = classUtf8;
            this.image = image;
            this.methodsAt = methodsAt;
        }

        static Pool read(byte[] image) {
            int count = u2(image, 8);
            String[] utf8 = new String[count];
            int[] classUtf8 = new int[count];
            int at = 10;
            int index = 1;
            while (index < count) {
                int tag = image[at] & 0xFF;
                at++;
                if (tag == 1) {
                    int len = u2(image, at);
                    at += 2;
                    utf8[index] = new String(image, at, len, StandardCharsets.UTF_8);
                    at += len;
                } else if (tag == 7) {
                    classUtf8[index] = u2(image, at);
                    at += 2;
                } else if (tag == 8 || tag == 16 || tag == 19 || tag == 20) {
                    at += 2;
                } else if (tag == 3 || tag == 4 || tag == 9 || tag == 10 || tag == 11 || tag == 12 || tag == 17 || tag == 18) {
                    at += 4;
                } else if (tag == 5 || tag == 6) {
                    at += 8;
                    index++;
                } else if (tag == 15) {
                    at += 3;
                } else {
                    throw new IllegalStateException("tag " + tag);
                }
                index++;
            }
            int interfaces = u2(image, at + 6);
            at += 8 + (2 * interfaces);
            int fields = u2(image, at);
            at += 2;
            for (int i = 0; i < fields; i++) {
                at = skipMember(image, at);
            }
            return new Pool(utf8, classUtf8, image, at);
        }

        boolean hasMethod(String name) {
            int at = methodsAt;
            int methods = u2(image, at);
            at += 2;
            for (int i = 0; i < methods; i++) {
                int nameIndex = u2(image, at + 2);
                if (name.equals(utf8[nameIndex])) {
                    return true;
                }
                at = skipMember(image, at);
            }
            return false;
        }

        byte[] code(String name, String descriptor) {
            int at = methodsAt;
            int methods = u2(image, at);
            at += 2;
            for (int i = 0; i < methods; i++) {
                int nameIndex = u2(image, at + 2);
                int descIndex = u2(image, at + 4);
                int attrs = u2(image, at + 6);
                int cursor = at + 8;
                if (name.equals(utf8[nameIndex]) && descriptor.equals(utf8[descIndex])) {
                    for (int a = 0; a < attrs; a++) {
                        int attrName = u2(image, cursor);
                        int len = readInt(image, cursor + 2);
                        if ("Code".equals(utf8[attrName])) {
                            int codeLen = readInt(image, cursor + 10);
                            byte[] body = new byte[codeLen];
                            System.arraycopy(image, cursor + 14, body, 0, codeLen);
                            return body;
                        }
                        cursor += 6 + len;
                    }
                }
                at = skipMember(image, at);
            }
            return null;
        }

        String className(int classIndex) {
            return utf8[classUtf8[classIndex]];
        }

        private static int skipMember(byte[] image, int at) {
            int attrs = u2(image, at + 6);
            at += 8;
            for (int i = 0; i < attrs; i++) {
                int len = readInt(image, at + 2);
                at += 6 + len;
            }
            return at;
        }
    }
}

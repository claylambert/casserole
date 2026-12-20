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
 * The class checks the {@code persistAndLeave} bytecode already loaded for {@link SshClientApp}.
 * The exit path stays inside the class that is already loaded.
 * The test does not call the leave and does not exit the process.
 */
class ExitLeaveTest {

    /**
     * The method reads {@code SshClientApp.class} from the class resource and parses the constant pool.
     * The frame read and the widget close are methods on {@link SshClientApp}.
     * The pool has {@code captureForLeave} and {@code finishLeave}.
     * The method reads the {@code persistAndLeave} {@code ()V} code bytes.
     * The method walks those bytes and records every {@code new} operand.
     * The leave does not construct a numbered inner class.
     * No created class name contains {@code $}.
     * The method does not call the leave and does not exit the process.
     *
     * @return The method returns nothing.
     * @throws IOException The method declares {@link IOException} because reading the class resource can throw that failure.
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

    /**
     * The method reads {@code in} into a buffer of {@code 4096} bytes until the read returns below {@code 0}.
     * A read that returns {@code 0} writes nothing for that pass.
     * The method does not close the stream.
     *
     * @param in The stream is the class resource.
     * @return The method returns the bytes that were read.
     * @throws IOException The method declares {@link IOException} because the read can throw that failure.
     */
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

    /**
     * The method reads the opcode at {@code ip} and returns the instruction length.
     * A one-byte opcode returns {@code 1}.
     * A short index or a branch returns {@code 2} or {@code 3}.
     * {@code wide} returns {@code 6} when the widened opcode is {@code iinc}, and {@code 4} otherwise.
     * {@code tableswitch} and {@code lookupswitch} return the padded length from the low, high, and pair counts.
     * The method does not change {@code code}.
     *
     * @param code The code is the method body.
     * @param ip The ip value is the instruction start.
     * @return The method returns the number of bytes in that instruction.
     */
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

    /**
     * The method reads four big-endian bytes at {@code at}.
     * The method does not change {@code raw}.
     *
     * @param raw The raw bytes are the class image or the code array.
     * @param at The at value is the first byte.
     * @return The method returns that integer.
     */
    private static int readInt(byte[] raw, int at) {
        return ((raw[at] & 0xFF) << 24)
            | ((raw[at + 1] & 0xFF) << 16)
            | ((raw[at + 2] & 0xFF) << 8)
            | (raw[at + 3] & 0xFF);
    }

    /**
     * The method reads two big-endian bytes at {@code at}.
     * The method does not change {@code raw}.
     *
     * @param raw The raw bytes are the class image.
     * @param at The at value is the first byte.
     * @return The method returns that unsigned value.
     */
    private static int u2(byte[] raw, int at) {
        return ((raw[at] & 0xFF) << 8) | (raw[at + 1] & 0xFF);
    }

    /**
     * The class holds the constant pool and the offset of the method table.
     * The class reads one class image. It does not load another class.
     */
    private static final class Pool {
        private final String[] utf8;
        private final int[] classUtf8;
        private final byte[] image;
        private final int methodsAt;

        /**
         * The constructor stores the utf8 table, the class-name indexes, the image, and the method-table offset.
         * The constructor does not copy the image.
         *
         * @param utf8 The utf8 table is the decoded constant-pool strings.
         * @param classUtf8 The class indexes point at the utf8 name of each class entry.
         * @param image The image is the class file bytes.
         * @param methodsAt The offset is the start of the method count.
         */
        private Pool(String[] utf8, int[] classUtf8, byte[] image, int methodsAt) {
            this.utf8 = utf8;
            this.classUtf8 = classUtf8;
            this.image = image;
            this.methodsAt = methodsAt;
        }

        /**
         * The method reads the constant-pool count at byte {@code 8} and walks each tag from byte {@code 10}.
         * Utf8 entries are decoded. Class entries store their name index. Other tags skip their fixed width.
         * A long or a double also skips the next pool index.
         * An unknown tag throws {@link IllegalStateException}.
         * The method then skips the interfaces and the fields and returns a pool parked at the method count.
         * The method does not change {@code image}.
         *
         * @param image The image is the class file bytes.
         * @return The method returns the parsed pool.
         */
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

        /**
         * The method walks the method table and compares each method name with {@code name}.
         * A match returns true and leaves the rest of the table unread.
         * A missing name returns false.
         * The method does not read a code attribute.
         *
         * @param name The name is the method to find.
         * @return The method returns true when that name is in the table.
         */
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

        /**
         * The method walks the method table for {@code name} and {@code descriptor}.
         * On a match, the method copies the {@code Code} attribute body.
         * A method with no code attribute, and a missing method, return null.
         * The method does not interpret the opcodes.
         *
         * @param name The name is the method to read.
         * @param descriptor The descriptor is the method type, including {@code ()V}.
         * @return The method returns the code bytes, or null.
         */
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

        /**
         * The method reads the utf8 string named by the class entry at {@code classIndex}.
         * The method does not resolve the class.
         *
         * @param classIndex The index is a constant-pool class entry.
         * @return The method returns that internal class name.
         */
        String className(int classIndex) {
            return utf8[classUtf8[classIndex]];
        }

        /**
         * The method skips one field or one method starting at {@code at}.
         * The method reads the attribute count and skips each attribute by its length.
         * The method does not decode the attributes.
         *
         * @param image The image is the class file bytes.
         * @param at The at value is the start of the member.
         * @return The method returns the offset of the next member.
         */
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
/*****************************************************************************************
 * End of Class: ExitLeaveTest.java 122026
 ****************************************************************************************/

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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * The class appends one DSL request and one DSL response to {@code logs/dsl.log}.
 * The directory sits under the working directory of the app.
 * A block names the user on its fence.
 * The request is on disk before the ask waits.
 * The response is on disk when the ask returns.
 * A write that fails leaves the ask running.
 *
 * @author clayl (2026-11-30)
 */
final class DslTrafficLog { // @aa-sdd PK-1479 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md

    private static final Object LOCK = new Object();
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static File directory;

    private DslTrafficLog() {
    }

    /**
     * The method keeps the directory a test writes.
     * A null directory returns the log to {@code logs} under the working directory.
     *
     * @param dir The directory receives {@code dsl.log}. The value may be null.
     */
    static void seat(File dir) {
        synchronized (LOCK) {
            directory = dir;
        }
    }

    /**
     * The method writes one request block and flushes it.
     * The user name sits on the fence.
     * An empty user is written as {@code -}.
     *
     * @param user The user is the open SSH name. The value may be empty.
     * @param text The text is every character sent for this ask.
     */
    // @aa-sdd L40 aetheris-plan-f-349.001.md FINESSE:f-349
    static void request(String user, String text) {
        write(user, "request", text);
    }

    /**
     * The method writes one response block and flushes it.
     * The user name sits on the fence.
     * An empty user is written as {@code -}.
     *
     * @param user The user is the open SSH name. The value may be empty.
     * @param text The text is the reply that came back. The value may be empty.
     */
    // @aa-sdd L40 aetheris-plan-f-349.001.md FINESSE:f-349
    static void response(String user, String text) {
        write(user, "response", text);
    }

    private static void write(String user, String kind, String text) {
        String name = user == null || user.length() == 0 ? "-" : user;
        String body = text == null ? "" : text;
        String block = "--- " + name + " " + kind + " " + LocalDateTime.now().format(CLOCK) + " ---\n" + body;
        if (!block.endsWith("\n")) {
            block = block + "\n";
        }
        byte[] bytes = block.getBytes(StandardCharsets.UTF_8);
        synchronized (LOCK) {
            FileOutputStream out = null;
            try {
                File dir = directory;
                if (dir == null) {
                    dir = new File(System.getProperty("user.dir"), "logs");
                }
                if (!dir.isDirectory() && !dir.mkdirs()) {
                    return;
                }
                out = new FileOutputStream(new File(dir, "dsl.log"), true);
                out.write(bytes);
                out.flush();
                out.getFD().sync();
            } catch (IOException ex) {
                // the ask still runs when the log cannot be written
            } finally {
                if (out != null) {
                    try {
                        out.close();
                    } catch (IOException ex) {
                        // the bytes already went out
                    }
                }
            }
        }
    }
}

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

/**
 * One ask sends one brief and returns the reply text.
 * The desk does not open a second wire.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1477 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public interface GraphDoor {

    /**
     * The method sends one brief on the door the selected model already uses.
     * A door that cannot send throws.
     *
     * @param brief The brief is the intent ask.
     * @return The return value is the reply text.
     * @throws Exception The exception is a door that does not send.
     */
    String ask(String brief) throws Exception;

    /**
     * The method returns the thought that arrived with the last ask.
     * A door that keeps no thought returns an empty string.
     * The driver reads this after {@link #ask} returns, on that same thread.
     *
     * @return The return value is that thought. It may be empty.
     */
    // @aa-sdd L40 aetheris-plan-f-334.001.md FINESSE:f-334
    default String thought() {
        return "";
    }

    /**
     * The method returns the DSL window this door is holding.
     * A door that keeps no session returns an empty string.
     * An ask in flight returns the text that ask sent.
     * A quiet door returns the text the last ask left.
     *
     * @return The return value is that window. It may be empty.
     */
    default String context() {
        return "";
    }

    /**
     * The method returns the published token count.
     * The model lane writes it when the window changes.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    default int heat() {
        return 0;
    }

    /**
     * The method returns the published character count.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    default int heatChars() {
        return 0;
    }

    /**
     * The method returns the published row count.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    default int heatBlocks() {
        return 0;
    }

    /**
     * The method cuts the ask already in flight.
     * A door that keeps no call returns.
     * The desk does not wait for the cut.
     */
    // @aa-sdd L40 aetheris-plan-f-335.001.md FINESSE:f-335
    default void halt() {
    }

    /**
     * The method selects the preamble for the walk that is about to start.
     * On sends the fast preamble. Off sends the deep preamble.
     * The situation ask stays the same. A door that keeps no session returns.
     *
     * @param on The flag is true when the fast preamble is sent.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    default void fast(boolean on) {
    }

    /**
     * The method opens a new DSL session.
     * The next ask sends the preamble. A later ask in that session sends the brief alone.
     * A door that keeps no session returns.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    default void begin() {
    }
}

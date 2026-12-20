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

import java.sql.Connection;
import java.sql.SQLException;

import org.h2.api.Trigger;

/**
 * The trigger blocks one delete so a commit can fail.
 * The load stores nothing.
 * The fire throws and does not write the row.
 */
public final class FailWrite implements Trigger {

    /**
     * The method loads the trigger and stores nothing.
     * The connection, the schema, the trigger name, the table, the before flag, and the type are left unread.
     *
     * @param connection The connection is the database that owns the trigger.
     * @param schema The schema is the trigger schema.
     * @param trigger The trigger is the trigger name.
     * @param table The table is the table the trigger sits on.
     * @param before The before flag is accepted and not stored.
     * @param type The type is the trigger action code, and it is not stored.
     */
    @Override
    public void init(Connection connection, String schema, String trigger, String table, boolean before, int type) {
    }

    /**
     * The method blocks the row change.
     * It throws SQLException with the text blocked.
     * It does not read the old row or the new row, and it does not write the connection.
     *
     * @param connection The connection is the database under the trigger.
     * @param oldRow The old row is the row the trigger was given.
     * @param newRow The new row is the row the trigger was given.
     * @throws SQLException The row change is blocked.
     */
    @Override
    public void fire(Connection connection, Object[] oldRow, Object[] newRow) throws SQLException {
        throw new SQLException("blocked");
    }
}
/*****************************************************************************************
 * End of Class: FailWrite.java 122026
 ****************************************************************************************/

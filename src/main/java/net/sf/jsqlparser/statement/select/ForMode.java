/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2023 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.select;

/**
 * @author jxnu-liguobin
 */
public enum ForMode {

    UPDATE("UPDATE"),

    SHARE("SHARE"),

    NO_KEY_UPDATE("NO KEY UPDATE"),

    KEY_SHARE("KEY SHARE"),

    // https://www.ibm.com/docs/en/db2-for-zos/13.0.0?topic=statement-read-only-clause
    READ_ONLY("READ ONLY"), FETCH_ONLY("FETCH ONLY"),

    // https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html
    LOCK_IN_SHARE_MODE("LOCK IN SHARE MODE");

    private final String value;

    ForMode(String s) {
        this.value = s;
    }

    public String getValue() {
        return value;
    }

    /** The clause as written in SQL: {@code FOR} and the value, or {@code LOCK IN SHARE MODE}. */
    public String getClause() {
        return this == LOCK_IN_SHARE_MODE ? value : "FOR " + value;
    }
}

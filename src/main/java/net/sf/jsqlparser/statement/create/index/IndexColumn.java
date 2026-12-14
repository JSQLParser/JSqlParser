/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.index;

import java.io.Serializable;

/** A column of an index with its ordering: the part that keys and included columns share. */
public class IndexColumn implements Serializable {
    public enum SortOrder {
        UNSPECIFIED, ASC, DESC, RANDOM
    }

    public enum NullsOrder {
        UNSPECIFIED, FIRST, LAST
    }

    private final String columnName;
    private final SortOrder sortOrder;
    private final NullsOrder nullsOrder;

    IndexColumn(String columnName, SortOrder sortOrder, NullsOrder nullsOrder) {
        this.columnName = columnName;
        this.sortOrder = sortOrder;
        this.nullsOrder = nullsOrder;
    }

    /** The column name; null for an expression key. */
    public String getColumnName() {
        return columnName;
    }

    public SortOrder getSortOrder() {
        return sortOrder;
    }

    public NullsOrder getNullsOrder() {
        return nullsOrder;
    }

    @Override
    public String toString() {
        return columnName + (sortOrder == SortOrder.UNSPECIFIED ? "" : " " + sortOrder)
                + (nullsOrder == NullsOrder.UNSPECIFIED ? "" : " NULLS_" + nullsOrder);
    }
}

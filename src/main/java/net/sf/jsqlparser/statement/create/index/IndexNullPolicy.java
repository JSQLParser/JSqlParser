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

/** How NULL keys count for uniqueness, and which rows the index holds. Two separate questions. */
public final class IndexNullPolicy implements Serializable {
    /** Whether two NULL keys are duplicates of each other in a unique index. */
    public enum Uniqueness {
        UNSPECIFIED, DISTINCT, NOT_DISTINCT, ALL_DISTINCT
    }

    /**
     * EXCLUDE_ANY_NULL leaves out a row when any key is NULL (Spanner NULL_FILTERED).
     * EXCLUDE_ALL_NULL leaves it out only when every key is NULL (Db2 EXCLUDE NULL KEYS).
     */
    public enum Inclusion {
        UNSPECIFIED, ALL_ROWS, EXCLUDE_ANY_NULL, EXCLUDE_ALL_NULL
    }

    private final Uniqueness uniqueness;
    private final Inclusion inclusion;

    IndexNullPolicy(Uniqueness uniqueness, Inclusion inclusion) {
        this.uniqueness = uniqueness;
        this.inclusion = inclusion;
    }

    public Uniqueness getUniqueness() {
        return uniqueness;
    }

    public Inclusion getInclusion() {
        return inclusion;
    }

    public boolean isUnspecified() {
        return uniqueness == Uniqueness.UNSPECIFIED && inclusion == Inclusion.UNSPECIFIED;
    }

    @Override
    public String toString() {
        return uniqueness + "/" + inclusion;
    }
}

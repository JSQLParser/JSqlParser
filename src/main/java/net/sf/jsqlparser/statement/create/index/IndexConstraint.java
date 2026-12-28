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

/**
 * The constraint that declares the index, if any. A unique index made by CREATE INDEX has kind
 * NONE. Every Boolean is null when the statement does not say.
 */
public final class IndexConstraint implements Serializable {
    public enum Kind {
        NONE, PRIMARY_KEY, UNIQUE, EXCLUDE
    }

    public enum Initially {
        IMMEDIATE, DEFERRED
    }

    static final IndexConstraint NONE =
            new IndexConstraint(Kind.NONE, null, null, null, null, null);

    private final Kind kind;
    private final String name;
    private final Boolean deferrable;
    private final Initially initially;
    private final Boolean enforced;
    private final Boolean validated;

    IndexConstraint(Kind kind, String name, Boolean deferrable, Initially initially,
            Boolean enforced, Boolean validated) {
        this.kind = kind;
        this.name = name;
        this.deferrable = deferrable;
        this.initially = initially;
        this.enforced = enforced;
        this.validated = validated;
    }

    public Kind getKind() {
        return kind;
    }

    /** The name written after CONSTRAINT, or null. Never a generated or guessed name. */
    public String getName() {
        return name;
    }

    public Boolean getDeferrable() {
        return deferrable;
    }

    public Initially getInitially() {
        return initially;
    }

    /**
     * FALSE for NOT ENFORCED or DISABLE: the constraint is declared but duplicates are not
     * rejected.
     */
    public Boolean getEnforced() {
        return enforced;
    }

    /** FALSE for NOT VALID or NOVALIDATE: existing rows were not checked. */
    public Boolean getValidated() {
        return validated;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(kind.name());
        if (name != null) {
            sb.append(' ').append(name);
        }
        if (deferrable != null) {
            sb.append(deferrable ? " DEFERRABLE" : " NOT_DEFERRABLE");
        }
        if (initially != null) {
            sb.append(" INITIALLY_").append(initially);
        }
        if (enforced != null) {
            sb.append(enforced ? " ENFORCED" : " NOT_ENFORCED");
        }
        if (validated != null) {
            sb.append(validated ? " VALID" : " NOT_VALID");
        }
        return sb.toString();
    }
}

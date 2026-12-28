/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import java.io.Serializable;

/** The attributes and states written after a constraint; null values preserve omitted clauses. */
public class ConstraintAttributes implements Serializable {
    public enum Initially {
        IMMEDIATE, DEFERRED
    }

    private Boolean deferrable;
    private Initially initially;
    private boolean notValid;
    private Boolean enforced;
    private Boolean rely;
    private Boolean enabled;
    private Boolean validated;

    public Boolean getDeferrable() {
        return deferrable;
    }

    public void setDeferrable(Boolean deferrable) {
        this.deferrable = deferrable;
    }

    public Initially getInitially() {
        return initially;
    }

    public void setInitially(Initially initially) {
        this.initially = initially;
    }

    public boolean isNotValid() {
        return notValid;
    }

    public void setNotValid(boolean notValid) {
        this.notValid = notValid;
    }

    /** Null preserves an omitted ENFORCED clause. */
    public Boolean getEnforced() {
        return enforced;
    }

    public void setEnforced(Boolean enforced) {
        this.enforced = enforced;
    }

    /**
     * Oracle's RELY or NORELY state. Directly after the columns of a key in CREATE TABLE, or before
     * USING INDEX in ALTER TABLE, the word is one of the key's
     * {@link IndexOptions#getSpecOptions()} instead.
     */
    public Boolean getRely() {
        return rely;
    }

    public void setRely(Boolean rely) {
        this.rely = rely;
    }

    /** Oracle's ENABLE or DISABLE state. */
    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    /** Oracle's VALIDATE or NOVALIDATE state. */
    public Boolean getValidated() {
        return validated;
    }

    public void setValidated(Boolean validated) {
        this.validated = validated;
    }

    public void appendTo(StringBuilder sql) {
        if (deferrable != null) {
            sql.append(deferrable ? " DEFERRABLE" : " NOT DEFERRABLE");
        }
        if (initially != null) {
            sql.append(" INITIALLY ").append(initially);
        }
        if (enforced != null) {
            sql.append(enforced ? " ENFORCED" : " NOT ENFORCED");
        }
        if (notValid) {
            sql.append(" NOT VALID");
        }
        if (rely != null) {
            sql.append(rely ? " RELY" : " NORELY");
        }
        if (enabled != null) {
            sql.append(enabled ? " ENABLE" : " DISABLE");
        }
        if (validated != null) {
            sql.append(validated ? " VALIDATE" : " NOVALIDATE");
        }
    }

    @Override
    public String toString() {
        StringBuilder sql = new StringBuilder();
        appendTo(sql);
        return sql.toString().trim();
    }
}

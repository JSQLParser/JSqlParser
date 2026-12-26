/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.alter;

import java.util.Collections;
import java.util.List;

import java.util.Objects;
import net.sf.jsqlparser.statement.create.table.ConstraintAttributes;
import net.sf.jsqlparser.statement.create.table.ConstraintKind;

/** Changes an existing constraint using the attributes shared with CREATE and ADD. */
public class AlterConstraintAttributes extends AlterExpression {
    private ConstraintAttributes attributes = new ConstraintAttributes();

    public AlterConstraintAttributes() {
        setOperation(AlterOperation.ALTER);
        super.setAlteredConstraint(ConstraintKind.OTHER, null);
    }

    public ConstraintAttributes getAttributes() {
        return attributes;
    }

    public void setAttributes(ConstraintAttributes attributes) {
        this.attributes = Objects.requireNonNull(attributes, "attributes");
    }

    @Override
    public List<ColumnIdentityAction> getColumnIdentityActions() {
        return Collections.emptyList();
    }

    @Override
    protected boolean usesColumnActionBody() {
        return false;
    }

    @Override
    public boolean hasActiveConstraintHeader() {
        return false;
    }

    @Override
    protected boolean usesGeneralBody() {
        return false;
    }

    @Override
    public String getConstraintName() {
        return getAlteredConstraintName();
    }

    @Override
    public void setConstraintName(String name) {
        setAlteredConstraint(ConstraintKind.OTHER, name);
    }

    @Override
    public boolean isEnforced() {
        return Boolean.TRUE.equals(attributes.getEnforced());
    }

    @Override
    public void setEnforced(boolean enforced) {
        attributes.setEnforced(enforced);
    }

    @Override
    public ConstraintKind getConstraintKind() {
        return ConstraintKind.OTHER;
    }

    @Override
    protected void appendBody(StringBuilder builder) {
        builder.append("ALTER CONSTRAINT ").append(getAlteredConstraintName());
        attributes.appendTo(builder);
    }
}

/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.select;

import java.util.Objects;

/**
 * A FROM item followed by a further PIVOT or UNPIVOT clause, for example the second clause of
 * {@code (SELECT * FROM t) PIVOT (...) PIVOT (...)}. A FROM item holds one clause of each kind.
 * Each clause after those works on the result of the one before it, which is the input of this
 * item.
 */
public class PivotedFromItem extends AbstractFromitem {
    private FromItem input;

    public PivotedFromItem(FromItem input) {
        setInput(input);
    }

    /**
     * @return the FROM item this clause is applied to, with the clauses before this one
     */
    public FromItem getInput() {
        return input;
    }

    public final void setInput(FromItem input) {
        this.input = Objects.requireNonNull(input, "input");
    }

    @Override
    public <T, S> T accept(FromItemVisitor<T> fromItemVisitor, S context) {
        return fromItemVisitor.visit(this, context);
    }

    @Override
    public String toString() {
        return appendTo(new StringBuilder().append(input), getAlias(), getSampleClause(),
                getPivot(), getUnPivot()).toString();
    }
}

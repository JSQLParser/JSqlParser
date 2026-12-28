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
import net.sf.jsqlparser.statement.ParenthesedStatement;

/**
 * A data change table reference of IBM Db2, which selects the rows that a statement changes, for
 * example {@code FINAL TABLE (INSERT INTO emp (name) VALUES ('a'))}.
 */
public class DataChangeTable extends AbstractFromitem {
    private ResultOption resultOption;
    private ParenthesedStatement statement;

    public DataChangeTable(ResultOption resultOption, ParenthesedStatement statement) {
        setResultOption(resultOption);
        setStatement(statement);
    }

    public ResultOption getResultOption() {
        return resultOption;
    }

    public void setResultOption(ResultOption resultOption) {
        this.resultOption = Objects.requireNonNull(resultOption, "resultOption");
    }

    /**
     * @return the parenthesized INSERT, UPDATE or DELETE statement
     */
    public ParenthesedStatement getStatement() {
        return statement;
    }

    public void setStatement(ParenthesedStatement statement) {
        this.statement = Objects.requireNonNull(statement, "statement");
    }

    @Override
    public <T, S> T accept(FromItemVisitor<T> fromItemVisitor, S context) {
        return fromItemVisitor.visit(this, context);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append(resultOption).append(" TABLE ").append(statement);
        return appendTo(builder, getAlias(), getSampleClause(), getPivot(), getUnPivot())
                .toString();
    }

    /**
     * Which version of the changed rows is selected.
     */
    public enum ResultOption {
        FINAL, NEW, OLD
    }
}

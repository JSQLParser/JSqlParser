/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.show;

import java.util.function.Consumer;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.statement.StatementVisitor;
import net.sf.jsqlparser.statement.show.ShowTablesStatement.SelectionMode;

/**
 * A MySQL {@code SHOW TABLE STATUS [{FROM | IN} db] [LIKE 'pattern' | WHERE expr]} statement.
 *
 * @see <a href="https://dev.mysql.com/doc/refman/8.4/en/show-table-status.html">MySQL SHOW TABLE
 *      STATUS</a>
 */
public class ShowTableStatusStatement extends ShowFilteredStatement {


    /** The keyword before the database name, {@code FROM} unless {@code IN} was written. */
    public SelectionMode getSelectionMode() {
        return getDbSelection() == null ? SelectionMode.FROM : getDbSelection().getSelectionMode();
    }

    /** Sets the keyword before the database name, which is kept until the name is set. */
    public void setSelectionMode(SelectionMode selectionMode) {
        setDbSelection(ShowDbSelection.updateSelectionMode(getDbSelection(), selectionMode));
    }

    @Override
    public StringBuilder appendTo(StringBuilder builder, Consumer<Expression> printer) {
        builder.append("SHOW TABLE STATUS");
        return appendClausesTo(builder, printer);
    }

    @Override
    public <T, S> T accept(StatementVisitor<T> statementVisitor, S context) {
        return statementVisitor.visit(this, context);
    }

    public ShowTableStatusStatement withSelectionMode(SelectionMode selectionMode) {
        this.setSelectionMode(selectionMode);
        return this;
    }

    public ShowTableStatusStatement withDbName(String dbName) {
        this.setDbName(dbName);
        return this;
    }

    public ShowTableStatusStatement withLikeExpression(Expression likeExpression) {
        this.setLikeExpression(likeExpression);
        return this;
    }

    public ShowTableStatusStatement withWhereCondition(Expression whereCondition) {
        this.setWhereCondition(whereCondition);
        return this;
    }

    public ShowTableStatusStatement withDbSelection(ShowDbSelection dbSelection) {
        this.setDbSelection(dbSelection);
        return this;
    }

    public ShowTableStatusStatement withFilter(ShowFilter filter) {
        this.setFilter(filter);
        return this;
    }
}

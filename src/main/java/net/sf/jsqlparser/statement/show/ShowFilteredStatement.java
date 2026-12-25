/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.show;

import java.util.function.Consumer;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.statement.Statement;

/**
 * The trailing {@code [{FROM | IN} db] [LIKE 'pattern' | WHERE expr]} clauses that MySQL's
 * {@code SHOW TABLES}, {@code SHOW COLUMNS} and {@code SHOW TABLE STATUS} share.
 */
public abstract class ShowFilteredStatement extends ASTNodeAccessImpl implements Statement {
    private ShowDbSelection dbSelection;
    private ShowFilter filter;

    /** The database of the trailing {@code FROM db} or {@code IN db} clause, or null. */
    public String getDbName() {
        return ShowDbSelection.name(dbSelection);
    }

    public void setDbName(String dbName) {
        dbSelection = ShowDbSelection.updateName(dbSelection, dbName);
    }

    /** The trailing {@code {FROM | IN} db} clause, or null. */
    public ShowDbSelection getDbSelection() {
        return dbSelection;
    }

    public void setDbSelection(ShowDbSelection dbSelection) {
        this.dbSelection = dbSelection;
    }

    /** The {@code LIKE} or {@code WHERE} filter, or null. */
    public ShowFilter getFilter() {
        return filter;
    }

    public void setFilter(ShowFilter filter) {
        this.filter = filter;
    }

    public Expression getLikeExpression() {
        return ShowFilter.likeExpression(filter);
    }

    /** Sets a {@code LIKE} filter, which replaces a {@code WHERE} filter; null removes it. */
    public void setLikeExpression(Expression likeExpression) {
        filter = ShowFilter.replace(filter, ShowFilter.Kind.LIKE, likeExpression);
    }

    public Expression getWhereCondition() {
        return ShowFilter.whereCondition(filter);
    }

    /** Sets a {@code WHERE} filter, which replaces a {@code LIKE} filter; null removes it. */
    public void setWhereCondition(Expression whereCondition) {
        filter = ShowFilter.replace(filter, ShowFilter.Kind.WHERE, whereCondition);
    }

    /** Appends the statement, printing the filter expression with the given printer. */
    public abstract StringBuilder appendTo(StringBuilder builder, Consumer<Expression> printer);

    /** Appends the database and filter clauses that are present. */
    protected StringBuilder appendClausesTo(StringBuilder builder, Consumer<Expression> printer) {
        if (ShowDbSelection.isPresent(dbSelection)) {
            builder.append(' ').append(dbSelection);
        }
        if (filter != null) {
            filter.appendTo(builder.append(' '), printer);
        }
        return builder;
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        return appendTo(builder, builder::append).toString();
    }
}

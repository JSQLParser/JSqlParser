/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util.deparser;

import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.expression.ExpressionVisitorAdapter;
import net.sf.jsqlparser.statement.select.OrderByElement;
import net.sf.jsqlparser.statement.select.OrderByVisitor;
import net.sf.jsqlparser.statement.update.Update;

public class UpdateDeParser extends AbstractDeParser<Update>
        implements OrderByVisitor<StringBuilder> {

    private ExpressionVisitor<StringBuilder> expressionVisitor = new ExpressionVisitorAdapter<>();

    private SelectDeParser selectDeParser;

    public UpdateDeParser() {
        super(new StringBuilder());
    }

    public UpdateDeParser(ExpressionVisitor<StringBuilder> expressionVisitor,
            StringBuilder buffer) {
        this(expressionVisitor, null, buffer);
    }

    public UpdateDeParser(ExpressionVisitor<StringBuilder> expressionVisitor,
            SelectDeParser selectDeParser, StringBuilder buffer) {
        super(buffer);
        this.expressionVisitor = expressionVisitor;
        this.selectDeParser = selectDeParser;
    }

    @Override
    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NPathComplexity",
            "PMD.ExcessiveMethodLength"})
    public void deParse(Update update) {
        DmlDeParserSupport sources =
                new DmlDeParserSupport(expressionVisitor, selectDeParser, builder);
        sources.deparseWithItems(update.getWithItemsList(), null);
        builder.append("UPDATE ");
        if (update.getOracleHint() != null) {
            builder.append(update.getOracleHint()).append(" ");
        }
        if (update.getTop() != null) {
            update.getTop().appendTo(builder,
                    expression -> expression.accept(expressionVisitor, null)).append(" ");
        }
        if (update.getConflictAlgorithm() != null) {
            builder.append("OR ").append(update.getConflictAlgorithm()).append(" ");
        }
        if (update.getModifierPriority() != null) {
            builder.append(update.getModifierPriority()).append(" ");
        }
        if (update.isModifierIgnore()) {
            builder.append("IGNORE ");
        }
        update.getTableReference().appendWithAliasTo(builder);
        deparseForPortionClause(update.getForPortionClause(), expressionVisitor);
        if (update.getStartJoins() != null) {
            sources.deparseJoins(update.getStartJoins());
        }
        if (update.isFromBeforeSet()) {
            sources.deparseFrom(update.getFromItem(), update.getJoins());
        }
        builder.append(" SET ");

        deparseUpdateSetsClause(update);

        if (update.getOutputClause() != null) {
            update.getOutputClause().appendTo(builder);
        }

        if (!update.isFromBeforeSet()) {
            sources.deparseFrom(update.getFromItem(), update.getJoins());
        }

        deparseWhereClause(update);

        if (update.getPreferringClause() != null) {
            builder.append(" ").append(update.getPreferringClause());
        }
        if (update.getOrderByElements() != null) {
            new OrderByDeParser(expressionVisitor, builder).deParse(update.getOrderByElements());
        }
        if (update.getLimit() != null) {
            new LimitDeparser(expressionVisitor, builder).deParse(update.getLimit());
        }

        if (update.getOption() != null) {
            builder.append(update.getOption());
        }

        deparseReturningClause(update.getReturningClause(), expressionVisitor);

        if (update.getIsolation() != null) {
            builder.append(update.getIsolation());
        }
    }

    protected void deparseWhereClause(Update update) {
        if (update.getCursorName() != null) {
            builder.append(" WHERE CURRENT OF ").append(update.getCursorName());
        } else if (update.getWhere() != null) {
            builder.append(" WHERE ");
            update.getWhere().accept(expressionVisitor, null);
        }
    }

    protected void deparseUpdateSetsClause(Update update) {
        deparseUpdateSets(update.getUpdateSets(), builder, expressionVisitor);
    }

    public ExpressionVisitor<StringBuilder> getExpressionVisitor() {
        return expressionVisitor;
    }

    public void setExpressionVisitor(ExpressionVisitor<StringBuilder> visitor) {
        expressionVisitor = visitor;
    }

    @Override
    public <S> StringBuilder visit(OrderByElement orderBy, S context) {
        orderBy.getExpression().accept(expressionVisitor, context);
        if (!orderBy.isAsc()) {
            builder.append(" DESC");
        } else if (orderBy.isAscDescPresent()) {
            builder.append(" ASC");
        }
        if (orderBy.getNullOrdering() != null) {
            builder.append(' ');
            builder.append(orderBy.getNullOrdering() == OrderByElement.NullOrdering.NULLS_FIRST
                    ? "NULLS FIRST"
                    : "NULLS LAST");
        }
        return builder;
    }
}

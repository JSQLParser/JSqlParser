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
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.delete.Delete;

import static java.util.stream.Collectors.joining;

public class DeleteDeParser extends AbstractDeParser<Delete> {

    private ExpressionVisitor<StringBuilder> expressionVisitor =
            new ExpressionVisitorAdapter<StringBuilder>();

    private SelectDeParser selectDeParser;

    public DeleteDeParser() {
        super(new StringBuilder());
    }

    public DeleteDeParser(ExpressionVisitor<StringBuilder> expressionVisitor,
            StringBuilder buffer) {
        this(expressionVisitor, null, buffer);
    }

    public DeleteDeParser(ExpressionVisitor<StringBuilder> expressionVisitor,
            SelectDeParser selectDeParser, StringBuilder buffer) {
        super(buffer);
        this.expressionVisitor = expressionVisitor;
        this.selectDeParser = selectDeParser;
    }

    @Override
    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NPathComplexity"})
    public void deParse(Delete delete) {
        DmlDeParserSupport sources =
                new DmlDeParserSupport(expressionVisitor, selectDeParser, builder);
        sources.deparseWithItems(delete.getWithItemsList(), null);
        builder.append("DELETE");
        if (delete.getOracleHint() != null) {
            builder.append(delete.getOracleHint()).append(" ");
        }
        if (delete.getTop() != null) {
            delete.getTop().appendTo(builder.append(" "),
                    expression -> expression.accept(expressionVisitor, null));
        }
        if (delete.getModifierPriority() != null) {
            builder.append(" ").append(delete.getModifierPriority());
        }
        if (delete.isModifierQuick()) {
            builder.append(" QUICK");
        }
        if (delete.isModifierIgnore()) {
            builder.append(" IGNORE");
        }
        boolean hasTableList = delete.getTables() != null && !delete.getTables().isEmpty();
        if (hasTableList) {
            // with their aliases, as in Delete.toString()
            builder.append(
                    delete.getTables().stream().map(Table::toString)
                            .collect(joining(", ", " ", "")));
        }

        // OUTPUT follows the target: the table list in front of FROM, if there is one
        if (delete.getOutputClause() != null && hasTableList) {
            delete.getOutputClause().appendTo(builder);
        }

        if (delete.isHasFrom()) {
            builder.append(" FROM");
        }
        delete.getTableReference().appendWithAliasTo(builder.append(" "));
        deparseForPortionClause(delete.getForPortionClause(), expressionVisitor);

        // the target's joins come before USING, as in the grammar
        sources.deparseJoins(delete.getJoins());

        if (delete.getOutputClause() != null && !hasTableList) {
            delete.getOutputClause().appendTo(builder);
        }
        sources.deparseUsing(delete.getUsingFromItemList(), delete.getUsingJoins());

        deparseWhereClause(delete);

        if (delete.getPreferringClause() != null) {
            builder.append(" ").append(delete.getPreferringClause());
        }
        if (delete.getOrderByElements() != null) {
            new OrderByDeParser(expressionVisitor, builder).deParse(delete.getOrderByElements());
        }
        if (delete.getLimit() != null) {
            new LimitDeparser(expressionVisitor, builder).deParse(delete.getLimit());
        }

        if (delete.getOption() != null) {
            builder.append(delete.getOption());
        }

        deparseReturningClause(delete.getReturningClause(), expressionVisitor);

        if (delete.getIsolation() != null) {
            builder.append(delete.getIsolation());
        }
    }

    protected void deparseWhereClause(Delete delete) {
        if (delete.getCursorName() != null) {
            builder.append(" WHERE CURRENT OF ").append(delete.getCursorName());
        } else if (delete.getWhere() != null) {
            builder.append(" WHERE ");
            delete.getWhere().accept(expressionVisitor, null);
        }
    }

    public ExpressionVisitor<StringBuilder> getExpressionVisitor() {
        return expressionVisitor;
    }

    public void setExpressionVisitor(ExpressionVisitor<StringBuilder> visitor) {
        expressionVisitor = visitor;
    }
}

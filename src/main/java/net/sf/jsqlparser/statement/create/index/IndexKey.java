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

import java.util.Collections;
import java.util.List;
import net.sf.jsqlparser.expression.Expression;

/** One key of an index: a column or an expression, with its ordering and matching rules. */
public final class IndexKey extends IndexColumn {
    private final Expression expression;
    private final Integer prefixLength;
    private final String collation;
    private final String operatorClass;
    private final List<IndexDefinitionOption> operatorClassParameters;
    private final String exclusionOperator;
    private final boolean withoutOverlaps;

    IndexKey(String columnName, Expression expression, SortOrder sortOrder, NullsOrder nullsOrder,
            Integer prefixLength, String collation, String operatorClass,
            List<IndexDefinitionOption> operatorClassParameters, String exclusionOperator,
            boolean withoutOverlaps) {
        super(columnName, sortOrder, nullsOrder);
        this.expression = expression;
        this.prefixLength = prefixLength;
        this.collation = collation;
        this.operatorClass = operatorClass;
        this.operatorClassParameters = Collections.unmodifiableList(operatorClassParameters);
        this.exclusionOperator = exclusionOperator;
        this.withoutOverlaps = withoutOverlaps;
    }

    /** The key expression; null for a column key. */
    public Expression getExpression() {
        return expression;
    }

    public boolean isExpression() {
        return expression != null;
    }

    /** MySQL and MariaDB prefix length, or null. */
    public Integer getPrefixLength() {
        return prefixLength;
    }

    public String getCollation() {
        return collation;
    }

    public String getOperatorClass() {
        return operatorClass;
    }

    public List<IndexDefinitionOption> getOperatorClassParameters() {
        return operatorClassParameters;
    }

    /** The operator after WITH in an EXCLUDE constraint, or null. */
    public String getExclusionOperator() {
        return exclusionOperator;
    }

    /** The key closes a temporal PRIMARY KEY or UNIQUE constraint. */
    public boolean isWithoutOverlaps() {
        return withoutOverlaps;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(expression != null ? "expr(" + expression + ")" : getColumnName());
        if (prefixLength != null) {
            sb.append(" prefix=").append(prefixLength);
        }
        if (collation != null) {
            sb.append(" collate=").append(collation);
        }
        if (operatorClass != null) {
            sb.append(" opclass=").append(operatorClass);
            if (!operatorClassParameters.isEmpty()) {
                sb.append(operatorClassParameters);
            }
        }
        if (getSortOrder() != SortOrder.UNSPECIFIED) {
            sb.append(' ').append(getSortOrder());
        }
        if (getNullsOrder() != NullsOrder.UNSPECIFIED) {
            sb.append(" NULLS_").append(getNullsOrder());
        }
        if (exclusionOperator != null) {
            sb.append(" WITH ").append(exclusionOperator);
        }
        if (withoutOverlaps) {
            sb.append(" WITHOUT_OVERLAPS");
        }
        return sb.toString();
    }
}

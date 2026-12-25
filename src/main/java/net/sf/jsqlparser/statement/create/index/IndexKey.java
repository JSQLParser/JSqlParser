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

import java.util.ArrayList;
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

    IndexKey(Builder b) {
        super(b.columnName, b.sortOrder, b.nullsOrder);
        this.expression = b.expression;
        this.prefixLength = b.prefixLength;
        this.collation = b.collation;
        this.operatorClass = b.operatorClass;
        this.operatorClassParameters =
                Collections.unmodifiableList(new ArrayList<>(b.operatorClassParameters));
        this.exclusionOperator = b.exclusionOperator;
        this.withoutOverlaps = b.withoutOverlaps;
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
        IndexDefinition.describe(sb, prefixLength != null, " prefix=", prefixLength, "");
        IndexDefinition.describe(sb, collation != null, " collate=", collation, "");
        IndexDefinition.describe(sb, operatorClass != null, " opclass=", operatorClass, "");
        IndexDefinition.describe(sb, operatorClass != null && !operatorClassParameters.isEmpty(),
                "", operatorClassParameters, "");
        IndexDefinition.describe(sb, getSortOrder() != SortOrder.UNSPECIFIED, " ", getSortOrder(),
                "");
        IndexDefinition.describe(sb, getNullsOrder() != NullsOrder.UNSPECIFIED, " NULLS_",
                getNullsOrder(), "");
        IndexDefinition.describe(sb, exclusionOperator != null, " WITH ", exclusionOperator, "");
        IndexDefinition.describe(sb, withoutOverlaps, " WITHOUT_OVERLAPS", "", "");
        return sb.toString();
    }

    static final class Builder {
        String columnName;
        Expression expression;
        SortOrder sortOrder = SortOrder.UNSPECIFIED;
        NullsOrder nullsOrder = NullsOrder.UNSPECIFIED;
        Integer prefixLength;
        String collation;
        String operatorClass;
        List<IndexDefinitionOption> operatorClassParameters = new ArrayList<>();
        String exclusionOperator;
        boolean withoutOverlaps;

        IndexKey build() {
            return new IndexKey(this);
        }
    }
}

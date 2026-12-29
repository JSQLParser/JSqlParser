/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression;

import net.sf.jsqlparser.expression.operators.relational.ExpressionList;

import java.io.Serializable;
import java.util.function.Consumer;

public class PartitionByClause extends ExpressionList<Expression> implements Serializable {
    boolean brackets = false;

    @Deprecated
    public ExpressionList<Expression> getPartitionExpressionList() {
        return this;
    }

    @Deprecated
    public void setPartitionExpressionList(ExpressionList<Expression> partitionExpressionList) {
        setPartitionExpressionList(partitionExpressionList, false);
    }

    @Deprecated
    public void setPartitionExpressionList(ExpressionList<Expression> partitionExpressionList,
            boolean brackets) {
        setExpressions(partitionExpressionList, brackets);
    }

    public PartitionByClause setExpressions(ExpressionList<Expression> partitionExpressionList,
            boolean brackets) {
        clear();
        if (partitionExpressionList != null) {
            addAll(partitionExpressionList);
        }
        this.brackets = brackets;
        return this;
    }

    public void toStringPartitionBy(StringBuilder b) {
        appendTo(b, b::append);
    }

    public void appendTo(StringBuilder builder, Consumer<Expression> renderer) {
        if (isEmpty()) {
            return;
        }
        builder.append("PARTITION BY ");
        if (brackets) {
            builder.append('(');
        }
        for (int i = 0; i < size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            renderer.accept(get(i));
        }
        if (brackets) {
            builder.append(')');
        }
        builder.append(' ');
    }

    public boolean isBrackets() {
        return brackets;
    }

    @Deprecated
    public PartitionByClause withPartitionExpressionList(
            ExpressionList<Expression> partitionExpressionList) {
        this.setPartitionExpressionList(partitionExpressionList);
        return this;
    }
}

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

/**
 * Passes the direct children of an expression to another visitor. It takes the children from
 * {@link ExpressionVisitorAdapter}, so a visitor that does not extend the adapter can walk an
 * expression without listing its children again:
 *
 * <pre>
 * children = new ExpressionChildVisitor&lt;&gt;(this);
 * ...
 * between.accept(children, context); // visits the three operands with this
 * </pre>
 *
 * Accept it only on an expression whose children are to be visited. A nested SELECT is not entered.
 */
public final class ExpressionChildVisitor<T> extends ExpressionVisitorAdapter<T> {
    private final ExpressionVisitor<T> visitor;

    public ExpressionChildVisitor(ExpressionVisitor<T> visitor) {
        this.visitor = visitor;
    }

    @Override
    protected <S> T visitChild(Expression child, S context) {
        return child.accept(visitor, context);
    }
}

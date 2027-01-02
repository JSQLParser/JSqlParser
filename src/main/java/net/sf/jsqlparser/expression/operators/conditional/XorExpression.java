/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2021 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression.operators.conditional;

import net.sf.jsqlparser.expression.BinaryExpression;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;

public class XorExpression extends BinaryExpression {

    public XorExpression() {
        // nothing
    }

    public XorExpression(Expression leftExpression, Expression rightExpression) {
        setLeftExpression(leftExpression);
        setRightExpression(rightExpression);
    }

    @Override
    public XorExpression withLeftExpression(Expression expression) {
        return (XorExpression) super.withLeftExpression(expression);
    }

    @Override
    public XorExpression withRightExpression(Expression expression) {
        return (XorExpression) super.withRightExpression(expression);
    }

    @Override
    public <T, S> T accept(ExpressionVisitor<T> expressionVisitor, S context) {
        return expressionVisitor.visit(this, context);
    }

    @Override
    public String getStringExpression() {
        return "XOR";
    }

    @Override
    public int getPrecedence() {
        return PRECEDENCE_OR;
    }

}

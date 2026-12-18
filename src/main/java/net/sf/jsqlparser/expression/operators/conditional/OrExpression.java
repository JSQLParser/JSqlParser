/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression.operators.conditional;

import net.sf.jsqlparser.expression.BinaryExpression;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;

public class OrExpression extends BinaryExpression {

    public OrExpression() {
        // nothing
    }

    public OrExpression(Expression leftExpression, Expression rightExpression) {
        setLeftExpression(leftExpression);
        setRightExpression(rightExpression);
    }

    @Override
    public OrExpression withLeftExpression(Expression expression) {
        return (OrExpression) super.withLeftExpression(expression);
    }

    @Override
    public OrExpression withRightExpression(Expression expression) {
        return (OrExpression) super.withRightExpression(expression);
    }

    @Override
    public <T, S> T accept(ExpressionVisitor<T> expressionVisitor, S context) {
        return expressionVisitor.visit(this, context);
    }

    @Override
    public String getStringExpression() {
        return "OR";
    }

    @Override
    public int getPrecedence() {
        return PRECEDENCE_OR;
    }

}

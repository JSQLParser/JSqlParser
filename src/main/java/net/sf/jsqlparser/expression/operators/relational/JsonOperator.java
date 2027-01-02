/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression.operators.relational;

import net.sf.jsqlparser.expression.BinaryExpression;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;

public class JsonOperator extends BinaryExpression {

    private String op; // "@>"

    public JsonOperator(String op) {
        this.op = op;
    }

    @Override
    public <T, S> T accept(ExpressionVisitor<T> expressionVisitor, S context) {
        return expressionVisitor.visit(this, context);
    }

    @Override
    public int getPrecedence() {
        return PRECEDENCE_BITWISE;
    }

    @Override
    public String getStringExpression() {
        return op;
    }

    @Override
    public JsonOperator withLeftExpression(Expression arg0) {
        return (JsonOperator) super.withLeftExpression(arg0);
    }

    @Override
    public JsonOperator withRightExpression(Expression arg0) {
        return (JsonOperator) super.withRightExpression(arg0);
    }
}

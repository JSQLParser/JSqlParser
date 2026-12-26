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

import net.sf.jsqlparser.parser.ASTNodeAccessImpl;

import java.math.BigInteger;
import java.util.Objects;

public class NumericBind extends ASTNodeAccessImpl implements Expression {

    private BigInteger bindId = BigInteger.ZERO;

    /**
     * @throws ArithmeticException if the bind ID does not fit in an int
     * @deprecated Use {@link #getBigIntegerBindId()} for the full bind ID.
     */
    @Deprecated
    public int getBindId() {
        return bindId.intValueExact();
    }

    public void setBindId(int bindId) {
        this.bindId = BigInteger.valueOf(bindId);
    }

    public BigInteger getBigIntegerBindId() {
        return bindId;
    }

    public void setBigIntegerBindId(BigInteger bindId) {
        this.bindId = Objects.requireNonNull(bindId, "bindId");
    }

    @Override
    public <T, S> T accept(ExpressionVisitor<T> expressionVisitor, S context) {
        return expressionVisitor.visit(this, context);
    }

    @Override
    public String toString() {
        return ":" + bindId;
    }

    public NumericBind withBindId(int bindId) {
        this.setBindId(bindId);
        return this;
    }

    public NumericBind withBigIntegerBindId(BigInteger bindId) {
        this.setBigIntegerBindId(bindId);
        return this;
    }
}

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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A '?' in a statement or a ?&lt;number&gt; e.g. ?4
 */
public class JdbcParameter extends ASTNodeAccessImpl implements Expression {

    private static final Pattern DOLLAR_PARAMETER = Pattern.compile("(\\$)(\\d*)");
    private String parameterCharacter = "?";
    private BigInteger index;
    private boolean useFixedIndex = false;

    public JdbcParameter() {}

    public JdbcParameter(Integer index, boolean useFixedIndex, String parameterCharacter) {
        this.index = toBigInteger(index);
        this.useFixedIndex = useFixedIndex;
        this.parameterCharacter = parameterCharacter;

        // For $2 the parameter token already contains the index.
        Matcher matcher = DOLLAR_PARAMETER.matcher(parameterCharacter);
        if (matcher.find()) {
            this.useFixedIndex = true;
            this.parameterCharacter = matcher.group(1);
            this.index = new BigInteger(matcher.group(2));
        }
    }

    public String getParameterCharacter() {
        return parameterCharacter;
    }

    public JdbcParameter setParameterCharacter(String parameterCharacter) {
        this.parameterCharacter = parameterCharacter;
        return this;
    }

    /**
     * @throws ArithmeticException if the index does not fit in an int
     * @deprecated Use {@link #getBigIntegerIndex()} for the full parameter index.
     */
    @Deprecated
    public Integer getIndex() {
        return index == null ? null : index.intValueExact();
    }

    public void setIndex(Integer index) {
        this.index = toBigInteger(index);
    }

    private static BigInteger toBigInteger(Integer index) {
        return index == null ? null : BigInteger.valueOf(index);
    }

    public BigInteger getBigIntegerIndex() {
        // Older subclasses may supply the index by overriding getIndex().
        return index != null && index.bitLength() >= Integer.SIZE ? index
                : toBigInteger(getIndex());
    }

    public void setBigIntegerIndex(BigInteger index) {
        this.index = index;
    }

    public boolean isUseFixedIndex() {
        return useFixedIndex;
    }

    public void setUseFixedIndex(boolean useFixedIndex) {
        this.useFixedIndex = useFixedIndex;
    }

    @Override
    public <T, S> T accept(ExpressionVisitor<T> expressionVisitor, S context) {
        return expressionVisitor.visit(this, context);
    }

    @Override
    public String toString() {
        return useFixedIndex ? parameterCharacter + getBigIntegerIndex() : parameterCharacter;
    }

    public JdbcParameter withIndex(Integer index) {
        this.setIndex(index);
        return this;
    }

    public JdbcParameter withBigIntegerIndex(BigInteger index) {
        this.setBigIntegerIndex(index);
        return this;
    }

    public JdbcParameter withUseFixedIndex(boolean useFixedIndex) {
        this.setUseFixedIndex(useFixedIndex);
        return this;
    }
}

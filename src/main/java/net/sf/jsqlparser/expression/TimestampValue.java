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

import java.sql.Timestamp;
import java.util.Objects;

/**
 * A Timestamp in the form {ts 'yyyy-mm-dd hh:mm:ss.f . . .'}
 */
public final class TimestampValue extends ASTNodeAccessImpl implements Expression {

    private static final char QUOTATION = '\'';
    private Timestamp value;
    private String rawValue;

    public TimestampValue() {
        // empty constructor
    }

    public TimestampValue(String value) {
        // if (value == null) {
        // throw new IllegalArgumentException("null string");
        // } else {
        // setRawValue(value);
        // }
        setRawValue(Objects.requireNonNull(value, "The Timestamp string value must not be null."));
    }

    @Override
    public <T, S> T accept(ExpressionVisitor<T> expressionVisitor, S context) {
        return expressionVisitor.visit(this, context);
    }

    public Timestamp getValue() {
        return value;
    }

    public void setValue(Timestamp d) {
        value = d;
        rawValue = null;
    }

    public String getRawValue() {
        return rawValue;
    }

    public void setRawValue(String rawValue) {
        this.rawValue = rawValue;
        if (rawValue.charAt(0) == QUOTATION) {
            this.value = Timestamp.valueOf(rawValue.substring(1, rawValue.length() - 1));
        } else {
            this.value = Timestamp.valueOf(rawValue.substring(0, rawValue.length()));
        }
    }

    @Override
    public String toString() {
        // The Timestamp depends on the time zone of the JVM, so print the text of the statement
        if (rawValue == null) {
            return "{ts '" + value + "'}";
        }
        return rawValue.charAt(0) == QUOTATION ? "{ts " + rawValue + "}"
                : "{ts '" + rawValue + "'}";
    }

    public TimestampValue withValue(Timestamp value) {
        this.setValue(value);
        return this;
    }
}

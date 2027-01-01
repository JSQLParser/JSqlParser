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

import java.util.Locale;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;

import java.nio.charset.StandardCharsets;

public class HexValue extends ASTNodeAccessImpl implements Expression {

    private String value;

    public HexValue() {
        // empty constructor
    }

    public HexValue(final String value) {
        String val = value;
        this.value = val;
    }

    public static byte[] hexStringToByteArray(String s) {
        // An odd number of digits is left-padded with a zero nibble, so that
        // X'123' denotes the same bytes as X'0123' (and the same value as
        // getLong()).
        int len = s.length();
        int offset = len % 2;
        byte[] data = new byte[(len + 1) / 2];
        for (int i = 0; i < data.length; i++) {
            int high = i == 0 && offset == 1 ? 0
                    : Character.digit(s.charAt(2 * i - offset), 16);
            int low = Character.digit(s.charAt(2 * i + 1 - offset), 16);
            if (high < 0 || low < 0) {
                throw new IllegalArgumentException("Invalid hex digit in: " + s);
            }
            data[i] = (byte) ((high << 4) + low);
        }
        return data;
    }

    @Override
    public <T, S> T accept(ExpressionVisitor<T> expressionVisitor, S context) {
        return expressionVisitor.visit(this, context);
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public HexValue withValue(String value) {
        this.setValue(value);
        return this;
    }

    @Override
    public String toString() {
        return value;
    }

    public String getDigits() {
        // spaces are ignored and a literal may have several quoted parts: X'61 62', X'61' '62'
        return value.toUpperCase(Locale.ROOT).startsWith("0X")
                ? value.substring(2)
                : value.substring(1).replace("'", "").replace(" ", "");
    }

    public Long getLong() {
        return Long.parseLong(
                getDigits(), 16);
    }

    public LongValue getLongValue() {
        return new LongValue(getLong());
    }

    // `X'C3BC'` --> `'ü'`
    public StringValue getStringValue() {
        return new StringValue(
                new String(hexStringToByteArray(getDigits()), StandardCharsets.UTF_8));
    }

    // `X'C3BC'` --> `\xC3\xBC`
    public StringValue getBlob() {
        StringBuilder builder = new StringBuilder();
        String digits = getDigits();
        if (digits.length() % 2 == 1) {
            digits = "0" + digits;
        }
        int len = digits.length();
        for (int i = 0; i < len; i += 2) {
            builder.append("\\x").append(digits.charAt(i)).append(digits.charAt(i + 1));
        }
        return new StringValue(builder.toString());
    }
}

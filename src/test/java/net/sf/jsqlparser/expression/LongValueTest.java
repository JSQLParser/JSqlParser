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

import java.math.BigInteger;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

/**
 *
 * @author tw
 */
public class LongValueTest {

    @Test
    public void testSimpleNumber() {
        LongValue value = new LongValue("123");

        assertEquals("123", value.getStringValue());
        assertEquals(123L, value.getValue());
        assertEquals(new BigInteger("123"), value.getBigIntegerValue());
    }

    @Test
    public void testLargeNumber() {
        final String largeNumber = "20161114000000035001";
        LongValue value = new LongValue(largeNumber);

        assertEquals(largeNumber, value.getStringValue());
        try {
            value.getValue();
            fail("should not work");
        } catch (Exception e) {
            // expected to fail
        }
        assertEquals(new BigInteger(largeNumber), value.getBigIntegerValue());
    }

    @Test
    public void testEqualsWithoutValue() {
        LongValue empty = new LongValue();
        LongValue zero = new LongValue(0);

        assertFalse(empty.equals(zero));
        assertFalse(zero.equals(empty));
        assertTrue(empty.equals(new LongValue()));
        assertEquals(empty.hashCode(), new LongValue().hashCode());
    }

    @Test
    public void testNullStringValue() {
        assertThrows(IllegalArgumentException.class, () -> {
            new LongValue((String) null);
        });
    }

    @Test
    public void testEmptyStringValue() {
        assertThrows(IllegalArgumentException.class, () -> {
            new LongValue("");
        });
    }
}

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

import java.sql.Timestamp;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;
import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

public class TimestampValueTest {

    @Test
    public void testTimestampValue_issue525() throws JSQLParserException {
        DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String currentDate = dateFormat.format(new Date());
        TimestampValue tv = new TimestampValue(currentDate);
        System.out.println(tv.toString());
        assertEquals(currentDate, tv.getRawValue());
    }

    @Test
    public void testTimestampValueWithQuotation_issue525() throws JSQLParserException {
        DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String currentDate = dateFormat.format(new Date());
        TimestampValue tv = new TimestampValue("'" + currentDate + "'");
        System.out.println(tv.toString());
        assertEquals("'" + currentDate + "'", tv.getRawValue());
    }

    @Test
    public void testTimestampKeepsItsText() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("SELECT {ts '2004-04-30 04:05:34'}");
        assertSqlCanBeParsedAndDeparsed("SELECT {ts '2004-04-30 04:05:34.120'}");
    }

    @Test
    public void testTimestampInDaylightSavingGap() throws JSQLParserException {
        TimeZone defaultZone = TimeZone.getDefault();
        try {
            // 02:30 does not exist on this day in New York, but the database may use another zone
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
            assertSqlCanBeParsedAndDeparsed("SELECT {ts '2024-03-10 02:30:00'}");
        } finally {
            TimeZone.setDefault(defaultZone);
        }
    }

    @Test
    public void testSetValueReplacesText() {
        TimestampValue tv = new TimestampValue("2004-04-30 04:05:34");
        assertEquals("{ts '2004-04-30 04:05:34'}", tv.toString());

        tv.setValue(Timestamp.valueOf("2020-01-01 00:00:00"));
        assertEquals("{ts '2020-01-01 00:00:00.0'}", tv.toString());
        assertEquals("{ts '2020-01-01 00:00:00.0'}",
                tv.accept(new ExpressionDeParser(), null).toString());
    }
}

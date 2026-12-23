/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Whitespace inside the parentheses of TIMESTAMP(n) and TIME(n) WITH or WITHOUT TIME ZONE. */
class ZonedTypeWhitespaceTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "timestamp(3) with time zone | timestamp with time zone",
            "timestamp (3) with time zone | timestamp with time zone",
            "timestamp( 3) with time zone | timestamp with time zone",
            "timestamp(3 ) with time zone | timestamp with time zone",
            "timestamp ( 3 ) with time zone | timestamp with time zone",
            "TIME( 3 ) WITHOUT TIME ZONE | TIME WITHOUT TIME ZONE",
            "TIMESTAMP( 3 ) WITH LOCAL TIME ZONE | TIMESTAMP WITH LOCAL TIME ZONE"})
    void readsTheNameAndThePrecision(String spelling, String typeName) throws JSQLParserException {
        ColDataType type = CCJSqlParserUtil.parseColDataType(spelling);

        assertEquals(typeName, type.getTypeName());
        assertEquals(List.of("3"), type.getTypeArguments());
        assertEquals(3, type.getPrecision());
        assertEquals(spelling, type.toString());
        assertEquals(type, new ColDataType(type.getDataType()));
        assertEquals(typeName, new ColDataType(type.getDataType()).getTypeName());
    }

    @ParameterizedTest(name = "[{index}]")
    @ValueSource(strings = {"timestamp(\n3\n) with time zone", "timestamp(\t3) with time zone"})
    void acceptsLineBreaksAndTabs(String spelling) throws JSQLParserException {
        ColDataType type = CCJSqlParserUtil.parseColDataType(spelling);

        assertEquals("timestamp with time zone", type.getTypeName());
        assertEquals(List.of("3"), type.getTypeArguments());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "CREATE TABLE t (a timestamp( 3 ) with time zone NOT NULL, b int)",
            "ALTER TABLE t ADD COLUMN a time( 3 ) without time zone",
            "ALTER TABLE t ALTER COLUMN a TYPE timestamp( 3 ) with time zone",
            "SELECT CAST(a AS timestamp( 3 ) with time zone) FROM t",
            "SELECT a::time( 3 ) without time zone FROM t"})
    void acceptsTheTypeInStatements(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql);
    }
}

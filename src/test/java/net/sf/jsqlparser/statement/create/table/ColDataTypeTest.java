/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2023 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.IntervalQualifier;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.parser.ParseException;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.test.TestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ColDataTypeTest {
    @Test
    void testPublicType() throws JSQLParserException {
        String sqlStr = "select 1::public.integer";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testIssue1879() throws JSQLParserException {
        String sqlStr = "CREATE TABLE public.film (\n" +
                "    film_id integer DEFAULT nextval('public.film_film_id_seq'::regclass) NOT NULL,\n"
                +
                "    title character varying(255) NOT NULL,\n" +
                "    description text,\n" +
                "    release_year public.year,\n" +
                "    language_id smallint NOT NULL,\n" +
                "    rental_duration smallint DEFAULT 3 NOT NULL,\n" +
                "    rental_rate numeric(4,2) DEFAULT 4.99 NOT NULL,\n" +
                "    length smallint,\n" +
                "    replacement_cost numeric(5,2) DEFAULT 19.99 NOT NULL,\n" +
                "    rating public.mpaa_rating DEFAULT 'G'::public.mpaa_rating,\n" +
                "    last_update timestamp without time zone DEFAULT now() NOT NULL,\n" +
                "    special_features text[],\n" +
                "    fulltext tsvector NOT NULL\n" +
                ")";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    public void testNestedCast() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("SELECT acolumn::bit(64)::int(64) FROM mytable");
    }

    @Test
    void testStruct() throws JSQLParserException {
        String sqlStr =
                "CREATE TABLE IT.u (\n" +
                        "    details struct( id varchar(255), name varchar(255)) NOT NULL,\n" +
                        "    name VARCHAR(255) NOT NULL\n" +
                        "  );\n";
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    // ---- INTERVAL column type with qualifier (issue #1728 / SQL standard) ----

    @Test
    void testIntervalColumnFieldToFieldRoundTrip() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("CREATE TABLE t (a interval hour to minute)", true);
        assertSqlCanBeParsedAndDeparsed("CREATE TABLE t (a interval year to month)", true);
        assertSqlCanBeParsedAndDeparsed("CREATE TABLE t (a interval day to second)", true);
    }

    @Test
    void testIntervalColumnBarePrecisionUnaffected() throws JSQLParserException {
        // the leading-field-less precision form must keep working
        assertSqlCanBeParsedAndDeparsed("CREATE TABLE t (a interval(2))", true);
    }

    @Test
    void testIntervalQualifierStructurallyAttachedToColumnType() throws JSQLParserException {
        CreateTable create = (CreateTable) assertSqlCanBeParsedAndDeparsed(
                "CREATE TABLE t (len interval hour to minute)", true);
        ColumnDefinition len = create.getColumnDefinitions().stream()
                .filter(c -> c.getColumnName().equalsIgnoreCase("len"))
                .findFirst()
                .orElseThrow();
        // The qualifier must be a structured property of the column type, not a bare string.
        IntervalQualifier qualifier = len.getColDataType().getIntervalQualifier();
        assertNotNull(qualifier);
        assertEquals("hour", qualifier.getLeadingField());
        assertEquals("minute", qualifier.getTrailingField());
    }

    @Test
    void testCastAsIntervalWithQualifierRoundTrip() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(
                "SELECT CAST(col AS INTERVAL DAY TO SECOND)", true);
        assertSqlCanBeParsedAndDeparsed("SELECT CAST(col AS INTERVAL HOUR)", true);
    }

    @Test
    void testStructuredPrecisionForKeywordTypes() throws JSQLParserException {
        ColDataType varchar = parseColumnType("CREATE TABLE t (a VARCHAR(255))");
        assertEquals(255, varchar.getPrecision());
        assertNull(varchar.getScale());
        // the rendered string keeps its historical shape
        assertEquals("VARCHAR (255)", varchar.getDataType());

        ColDataType decimal = parseColumnType("CREATE TABLE t (a DECIMAL(10, 2))");
        assertEquals(10, decimal.getPrecision());
        assertEquals(2, decimal.getScale());
        assertEquals("DECIMAL (10, 2)", decimal.getDataType());

        ColDataType max = parseColumnType("CREATE TABLE t (a VARCHAR(MAX))");
        assertEquals(Integer.MAX_VALUE, max.getPrecision());

        ColDataType plain = parseColumnType("CREATE TABLE t (a INT)");
        assertNull(plain.getPrecision());
        assertNull(plain.getScale());
    }

    @Test
    void testStructuredPrecisionForIdentifierTypes() throws JSQLParserException {
        ColDataType mediumInt = parseColumnType("CREATE TABLE t (a mediumint(9))");
        assertEquals(9, mediumInt.getPrecision());
        assertNull(mediumInt.getScale());
        // the string arguments stay available as before
        assertEquals(java.util.List.of("9"), mediumInt.getArgumentsStringList());

        // non-numeric arguments are not numeric parameters
        ColDataType enumType = parseColumnType("CREATE TABLE t (a ENUM('small', 'medium'))");
        assertNull(enumType.getPrecision());
        assertNull(enumType.getScale());
    }

    @Test
    void testStructuredPrecisionForZonedTypes() throws JSQLParserException {
        ColDataType zoned = parseColumnType("CREATE TABLE t (a TIMESTAMP(3) WITH TIME ZONE)");
        assertEquals(3, zoned.getPrecision());
        assertNull(zoned.getScale());
        // the token image keeps its historical shape
        assertEquals("TIMESTAMP(3) WITH TIME ZONE", zoned.getDataType());

        ColDataType unparameterized =
                parseColumnType("CREATE TABLE t (a TIMESTAMP WITH TIME ZONE)");
        assertNull(unparameterized.getPrecision());
    }

    @Test
    void testOracleNumberWithWildcardPrecision() throws JSQLParserException {
        ColDataType number =
                parseColumnType("CREATE TABLE t (a NUMBER(*, 0), b NUMBER(*), c NUMBER(*, 2))");
        assertEquals("NUMBER (*, 0)", number.getDataType());
        assertEquals("NUMBER", number.getBaseTypeName());
        assertNull(number.getPrecision());
        assertEquals(0, number.getScale());

        assertSqlCanBeParsedAndDeparsed("SELECT CAST(1.5 AS NUMBER(*, 0)) FROM dual", true);

        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parseColDataType("NUMBER(*, *)"));
    }

    @Test
    void testOracleRawType() throws JSQLParserException {
        ColDataType raw = parseColumnType("CREATE TABLE t (id RAW(16), payload raw(2000))");
        assertEquals("RAW", raw.getDataType());
        assertEquals(16, raw.getPrecision());

        assertSqlCanBeParsedAndDeparsed("ALTER TABLE t ADD payload RAW(2000)", true);
        assertSqlCanBeParsedAndDeparsed("SELECT CAST(HEXTORAW('AB') AS RAW(16)) FROM dual", true);
    }

    @Test
    void testOracleLongRawType() throws JSQLParserException {
        CreateTable create = (CreateTable) assertSqlCanBeParsedAndDeparsed(
                "CREATE TABLE t (payload LONG RAW NOT NULL, long RAW(10), raw LONG)", true);

        ColumnDefinition payload = create.getColumnDefinitions().get(0);
        assertEquals("LONG RAW", payload.getColDataType().getDataType());
        assertEquals(1, payload.getColumnOptions().size());
        assertEquals(false, payload.getColumnOptions().get(0).getNullable());
        assertEquals("RAW", create.getColumnDefinitions().get(1).getColDataType().getDataType());
        assertEquals("LONG", create.getColumnDefinitions().get(2).getColDataType().getDataType());
    }

    @Test
    void testRawAfterCastOperatorToLongIsAnAlias() throws JSQLParserException {
        PlainSelect select =
                (PlainSelect) assertSqlCanBeParsedAndDeparsed("SELECT a::long raw FROM t", true);

        assertEquals("raw", select.getSelectItem(0).getAlias().getName());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "DECIMAL(12,2147483648); 12",
            "DECIMAL(12,-2147483649); 12",
            "NUMBER(*, 2147483648); 11",
            "custom_type(12,2147483648); 16",
            "app.custom_type(12,2147483648); 20",
            "TIMESTAMP(3) WITH TIME ZONE(2147483648); 29",
            "app.TEXT(12)(2147483648); 24"
    })
    void testScaleOverflowIsReportedAsParseError(String type, int column) {
        JSQLParserException error = assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parseColDataType(type));
        ParseException cause = assertInstanceOf(ParseException.class, error.getCause());
        assertEquals("Integer out of range at line 1, column " + column + ".", cause.getMessage());

        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parseExpression("CAST(x AS " + type + ")"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DECIMAL", "custom_type"})
    void testScaleBoundaries(String name) throws JSQLParserException {
        assertEquals(Integer.MAX_VALUE,
                parseColumnType("CREATE TABLE t (a " + name + "(12, 2147483647))").getScale());
        assertEquals(Integer.MIN_VALUE,
                parseColumnType("CREATE TABLE t (a " + name + "(12, -2147483648))").getScale());

        ColDataType largePrecision =
                parseColumnType("CREATE TABLE t (a " + name + "(2147483648, 2))");
        assertEquals(List.of("2147483648", "2"), largePrecision.getTypeArguments());
        assertEquals(2, largePrecision.getScale());
    }

    @Test
    void testLargeArgumentThatIsNotAScale() throws JSQLParserException {
        ColDataType type = parseColumnType("CREATE TABLE t (a custom_type(12, 2147483648, 3))");
        assertEquals(List.of("12", "2147483648", "3"), type.getTypeArguments());
        assertNull(type.getScale());
    }

    private ColDataType parseColumnType(String sqlStr) throws JSQLParserException {
        CreateTable create = (CreateTable) assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        return create.getColumnDefinitions().get(0).getColDataType();
    }
}

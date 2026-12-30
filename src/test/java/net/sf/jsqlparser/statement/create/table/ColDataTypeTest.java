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
import net.sf.jsqlparser.test.TestUtils;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ColDataTypeTest {
    @Test
    void testBigIntegerDimensions() throws JSQLParserException {
        BigInteger large = new BigInteger("9223372036854775808");
        for (String sql : List.of("integer[99999999999]", "integer ARRAY[" + large + "]",
                "integer[2][][" + large + "]")) {
            ColDataType type = CCJSqlParserUtil.parseColDataType(sql);
            assertEquals(sql, type.toString());
            assertEquals(type, CCJSqlParserUtil.parseColDataType(type.toString()));
        }
        String cast = "SELECT CAST(1 AS integer ARRAY[" + large + "])";
        TestUtils.assertDeparse(assertSqlCanBeParsedAndDeparsed(cast), cast);
    }

    @Test
    @SuppressWarnings("deprecation")
    void testIntegerDimensionViewChecksBeforeMutating() throws JSQLParserException {
        ColDataType type = CCJSqlParserUtil.parseColDataType("integer[2][][2147483648]");
        List<Integer> view = type.getArrayData();
        assertEquals(2, view.get(0));
        assertNull(view.get(1));
        assertThrows(ArithmeticException.class, () -> view.get(2));
        assertThrows(ArithmeticException.class, () -> view.set(2, 4));
        assertThrows(ArithmeticException.class, () -> view.remove(2));
        assertEquals("integer[2][][2147483648]", type.toString());
        assertEquals(2, view.set(0, 6));
        assertNull(view.remove(1));
        view.add(0, null);
        assertEquals("integer[][6][2147483648]", type.toString());
        view.clear();
        assertEquals("integer", type.toString());
    }

    @Test
    @SuppressWarnings("deprecation")
    void testClearDimensionRangeDoesNotNarrowValues() throws JSQLParserException {
        ColDataType type = CCJSqlParserUtil.parseColDataType("integer[1][2147483648][3]");
        List<Integer> view = type.getArrayData();
        view.subList(0, 2).clear();
        assertEquals(List.of(3), view);
        assertEquals("integer[3]", type.toString());

        ColDataType keyword = CCJSqlParserUtil.parseColDataType("integer ARRAY[2147483648]");
        keyword.getArrayData().clear();
        assertEquals("integer", keyword.toString());

        List<Integer> supplied = new ArrayList<>(Arrays.asList(1, null, 3));
        type.setArrayData(supplied);
        type.getArrayData().subList(1, 3).clear();
        assertEquals(List.of(1), supplied);
        type.addBigIntegerArrayData(BigInteger.TEN.pow(24));
        type.getArrayData().subList(0, 2).clear();
        assertEquals("integer", type.toString());
    }

    @Test
    @SuppressWarnings("deprecation")
    void testInsertFromOverlappingDimensionViews() throws JSQLParserException {
        ColDataType type = CCJSqlParserUtil.parseColDataType("integer[1][2][3]");
        type.getArrayData().addAll(1, type.getArrayData().subList(0, 2));
        assertEquals("integer[1][1][2][2][3]", type.toString());

        type.setArrayData(new ArrayList<>(List.of(1, 2, 3)));
        List<BigInteger> exact = type.getBigIntegerArrayData();
        exact.addAll(1, exact.subList(0, 2));
        assertEquals("integer[1][1][2][2][3]", type.toString());
    }

    @Test
    @SuppressWarnings("deprecation")
    void testArrayAdditionsUseLegacyAccessors() {
        List<Integer> dimensions = new ArrayList<>();
        ColDataType type = new ColDataType("int") {
            @Override
            public List<Integer> getArrayData() {
                return new ArrayList<>(dimensions);
            }

            @Override
            public void setArrayData(List<Integer> values) {
                dimensions.clear();
                dimensions.addAll(values);
            }
        };
        type.addArrayData(1, 2).addArrayData(List.of(3));
        assertEquals(List.of(1, 2, 3), dimensions);
    }

    @Test
    @SuppressWarnings("deprecation")
    void testNullAndUnspecifiedArrayDimensions() {
        ColDataType type = new ColDataType("int").withArrayData(null);
        assertNull(type.getBigIntegerArrayData());
        type.addBigIntegerArrayData(BigInteger.TEN);
        assertEquals(List.of(10), type.getArrayData());
        type.withBigIntegerArrayData(null);
        assertNull(type.getArrayData());
        assertEquals("int", type.toString());
        type.addArrayData(2);
        assertEquals(List.of(BigInteger.TWO), type.getBigIntegerArrayData());
    }

    @Test
    @SuppressWarnings("deprecation")
    void testLegacyDimensionListStaysLiveUntilWidened() {
        List<Integer> supplied = new ArrayList<>(Arrays.asList(1, null));
        ColDataType type = new ColDataType("int").withArrayData(supplied);
        List<Integer> oldView = type.getArrayData();
        List<BigInteger> exact = type.getBigIntegerArrayData();
        BigInteger large = new BigInteger("2147483648");
        assertThrows(IndexOutOfBoundsException.class, () -> exact.set(2, large));
        assertThrows(IndexOutOfBoundsException.class, () -> exact.add(3, large));
        supplied.set(0, 2);
        assertEquals(BigInteger.TWO, exact.get(0));
        assertNull(exact.remove(1));
        assertEquals(List.of(2), supplied);
        exact.add(null);
        assertNull(supplied.get(1));
        assertNull(exact.set(1, BigInteger.TEN));
        type.addArrayData(3);
        assertEquals(List.of(2, 10, 3), supplied);
        type.addBigIntegerArrayData(large);
        assertEquals(List.of(2, 10, 3), supplied);
        assertEquals(large, exact.get(3));
        assertThrows(ArithmeticException.class, () -> oldView.get(3));
        oldView.set(0, 5);
        assertEquals("int[5][10][3][2147483648]", type.toString());
    }

    @Test
    @SuppressWarnings("deprecation")
    void testDimensionSubListPreservesExactValues() throws JSQLParserException {
        ColDataType type = CCJSqlParserUtil.parseColDataType("integer[3][2147483648]");
        List<BigInteger> original = type.getBigIntegerArrayData();
        List<Integer> tail = type.getArrayData().subList(1, 2);
        type.setArrayData(tail);
        assertEquals(new BigInteger("2147483648"), type.getBigIntegerArrayData().get(0));
        assertEquals("integer[2147483648]", type.toString());

        type.setArrayData(tail.subList(0, 1));
        ColDataType expected = CCJSqlParserUtil.parseColDataType("integer[2147483648]");
        assertEquals(expected, type);
        assertEquals(expected.hashCode(), type.hashCode());
        type.getBigIntegerArrayData().set(0, BigInteger.TEN);
        assertEquals(BigInteger.TEN, original.get(1));
    }

    @Test
    @SuppressWarnings("deprecation")
    void testDimensionViewsCanBePassedBackToTheType() {
        ColDataType type = new ColDataType("int").withArrayData(new ArrayList<>(List.of(2)));
        type.addArrayData(type.getArrayData());
        assertEquals(List.of(2, 2), type.getArrayData());
        type.setArrayData(type.getArrayData());
        List<BigInteger> dimensions = type.getBigIntegerArrayData();
        BigInteger large = BigInteger.TEN.pow(24);
        assertEquals(BigInteger.TWO, dimensions.set(0, large));
        assertEquals(BigInteger.TWO, dimensions.remove(1));
        type.addBigIntegerArrayData(dimensions);
        assertEquals(List.of(large, large), dimensions);
        type.getArrayData().clear();
        assertEquals(List.of(), dimensions);
    }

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

    private ColDataType parseColumnType(String sqlStr) throws JSQLParserException {
        CreateTable create = (CreateTable) assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        return create.getColumnDefinitions().get(0).getColDataType();
    }
}

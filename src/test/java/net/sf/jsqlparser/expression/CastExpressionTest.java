/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2021 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.create.table.ColDataType;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.test.TestUtils;
import net.sf.jsqlparser.util.deparser.StatementDeParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 *
 * @author <a href="mailto:andreas@manticore-projects.com">Andreas Reichel</a>
 */
public class CastExpressionTest {

    @Test
    void testCastToSingleFieldRow() throws JSQLParserException {
        String sql = "SELECT CAST(ROW(1) AS ROW(x BIGINT))";
        PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse(sql);
        CastExpression cast = Assertions.assertInstanceOf(CastExpression.class,
                select.getSelectItem(0).getExpression());
        Assertions.assertEquals(1, cast.getColumnDefinitions().size());
        Assertions.assertEquals("x", cast.getColumnDefinitions().get(0).getColumnName());
        Assertions.assertEquals("BIGINT",
                cast.getColumnDefinitions().get(0).getColDataType().getDataType());

        Assertions.assertAll(
                () -> assertSqlCanBeParsedAndDeparsed(sql),
                () -> {
                    StringBuilder builder = new StringBuilder();
                    select.accept(new StatementDeParser(builder));
                    Assertions.assertEquals(sql, builder.toString());
                });
        assertSqlCanBeParsedAndDeparsed("SELECT TRY_CAST(ROW(1) AS ROW(x BIGINT))");
    }

    @Test
    public void testCastToRowConstructorIssue1267() throws JSQLParserException {
        TestUtils.assertExpressionCanBeParsedAndDeparsed(
                "CAST(ROW(dataid, value, calcMark) AS ROW(datapointid CHAR, value CHAR, calcMark CHAR))",
                true);
        TestUtils.assertExpressionCanBeParsedAndDeparsed(
                "CAST(ROW(dataid, value, calcMark) AS testcol)", true);
    }

    @Test
    void testDataKeywordIssue1969() throws Exception {
        String sqlStr = "SELECT * FROM myschema.myfunction('test'::data.text_not_null)";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testImplicitCast() throws JSQLParserException {
        String sqlStr = "SELECT UUID '4ac7a9e9-607c-4c8a-84f3-843f0191e3fd'";
        PlainSelect select = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        Assertions.assertTrue(select.getSelectItem(0).getExpression() instanceof CastExpression);

        sqlStr = "SELECT DECIMAL(5,3) '3.2'";
        select = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        Assertions.assertTrue(select.getSelectItem(0).getExpression() instanceof CastExpression);
    }

    @Test
    void testImplicitCastJsonLiteral() throws JSQLParserException {
        String sqlStr = "SELECT JSON '{\"name\": \"Jakob\"}'";
        PlainSelect select = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        Assertions.assertTrue(select.getSelectItem(0).getExpression() instanceof CastExpression);

        // BigQuery wraps JSON literals in functions, e. g. BOOL(JSON 'true')
        sqlStr = "SELECT BOOL(JSON 'true') AS vacancy";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"bit", "box", "citext", "inet", "int4range", "jsonb", "name", "path",
            "point", "text", "tsquery", "xml", "\"MyType\""})
    void testImplicitCastPostgreSqlTypeName(String type) throws JSQLParserException {
        String sqlStr = "SELECT f(" + type + " '1', 2), " + type + " '1' AS a FROM t WHERE b = "
                + type + " '1' AND c = 2";
        PlainSelect select = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true,
                parser -> parser.withDialect(Dialect.POSTGRESQL));

        CastExpression cast =
                Assertions.assertInstanceOf(CastExpression.class,
                        select.getSelectItem(1).getExpression());
        Assertions.assertEquals(type, cast.getColDataType().getDataType());
        Assertions.assertEquals("a", select.getSelectItem(1).getAlias().getName());
    }

    @Test
    void testImplicitCastPostgreSqlJsonArray() throws JSQLParserException {
        PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse(
                "SELECT JSON_ARRAY('a', jsonb '[1]')",
                parser -> parser.withDialect(Dialect.POSTGRESQL));

        JsonFunction array = (JsonFunction) select.getSelectItem(0).getExpression();
        Assertions.assertEquals(2, array.getExpressions().size());
    }

    @Test
    void testStringAliasWithoutPostgreSqlDialect() throws JSQLParserException {
        PlainSelect select =
                (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT a 'x' FROM t",
                        true);

        Assertions.assertInstanceOf(Column.class, select.getSelectItem(0).getExpression());
        Assertions.assertEquals("'x'", select.getSelectItem(0).getAlias().getName());
    }

    @Test
    void testImplicitCastTimestampIssue1364() throws JSQLParserException {
        String sqlStr = "SELECT TIMESTAMP WITH TIME ZONE '2004-10-19 10:23:54+02'";
        PlainSelect select = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        Assertions.assertTrue(select.getSelectItem(0).getExpression() instanceof CastExpression);
    }

    @Test
    void testImplicitCastDoublePrecisionIssue1344() throws JSQLParserException {
        String sqlStr = "SELECT double precision '1'";
        PlainSelect select = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        Assertions.assertTrue(select.getSelectItem(0).getExpression() instanceof CastExpression);
    }

    @Test
    void testCastCharWithCharacterSet() throws JSQLParserException {
        String sqlStr = "SELECT CAST('abc' AS CHAR CHARACTER SET utf8mb4)";
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        CastExpression castExpression = Assertions.assertInstanceOf(CastExpression.class,
                select.getSelectItem(0).getExpression());

        Assertions.assertEquals("CHAR", castExpression.getColDataType().getDataType());
        Assertions.assertEquals("utf8mb4", castExpression.getColDataType().getCharacterSet());

        assertSqlCanBeParsedAndDeparsed(
                "SELECT CAST('abc' AS CHAR(10) CHARACTER SET utf8mb4)", true);
        assertSqlCanBeParsedAndDeparsed("SELECT CAST('abc' AS CHARACTER VARYING)", true);
    }


    @Test
    public void testCastToSigned() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(
                "SELECT CAST(contact_id AS SIGNED) A");

        assertSqlCanBeParsedAndDeparsed(
                "SELECT CAST(contact_id AS SIGNED INTEGER) A");

        assertSqlCanBeParsedAndDeparsed(
                "SELECT CAST(contact_id AS UNSIGNED) A");

        assertSqlCanBeParsedAndDeparsed(
                "SELECT CAST(contact_id AS UNSIGNED INTEGER) A");

        assertSqlCanBeParsedAndDeparsed(
                "SELECT CAST(contact_id AS TIME WITHOUT TIME ZONE) A");
    }


    @Test
    void testDataTypeFrom() {
        CastExpression.DataType float64 = CastExpression.DataType.from("FLOAT64");
        Assertions.assertEquals(CastExpression.DataType.FLOAT64, float64);

        CastExpression.DataType float128 = CastExpression.DataType.from("FLOAT128");
        Assertions.assertEquals(CastExpression.DataType.UNKNOWN, float128);
    }

    @Test
    void testParenthesisCastIssue1997() throws JSQLParserException {
        String sqlStr = "SELECT ((foo)::text = ANY((ARRAY['bar'])::text[]))";
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        sqlStr = "SELECT ((foo)::text = ANY((((ARRAY['bar'])))::text[]))";
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testDateTimeCast() throws JSQLParserException {
        String sqlStr = "SELECT\n"
                + "  TIME(15, 30, 00) as time_hms,\n"
                + "  TIME(DATETIME '2008-12-25 15:30:00') AS time_dt,\n"
                + "  TIME(TIMESTAMP '2008-12-25 15:30:00+08', 'America/Los_Angeles')\n"
                + "as time_tstz;";
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testNestedCompositeTypeCastIssue2341() throws JSQLParserException {
        String sqlStr = "SELECT\n"
                + "  (product_data::product_info_similarity).info.category AS category,\n"
                + "  COUNT(*) AS num_products\n"
                + "FROM products\n"
                + "GROUP BY (product_data::product_info_similarity).info.category;";
        PlainSelect select = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        RowGetExpression categoryAccess =
                Assertions.assertInstanceOf(RowGetExpression.class,
                        select.getSelectItem(0).getExpression());
        Assertions.assertEquals("category", categoryAccess.getColumnName());

        RowGetExpression infoAccess = Assertions.assertInstanceOf(RowGetExpression.class,
                categoryAccess.getExpression());
        Assertions.assertEquals("info", infoAccess.getColumnName());

        ParenthesedExpressionList<?> parenthesedCast =
                Assertions.assertInstanceOf(ParenthesedExpressionList.class,
                        infoAccess.getExpression());
        Assertions.assertEquals(1, parenthesedCast.size());
        Assertions.assertInstanceOf(CastExpression.class, parenthesedCast.get(0));
    }

    @Test
    public void testCastToArrayIssue2490() throws JSQLParserException {
        // MySQL casts to an array of the given type when a multi-valued index key part is
        // defined, and accepts the same cast anywhere else an expression is allowed.
        assertSqlCanBeParsedAndDeparsed("SELECT CAST(data -> '$.zips' AS UNSIGNED ARRAY) FROM t");
        assertSqlCanBeParsedAndDeparsed("SELECT CAST(x AS CHAR (10) ARRAY) FROM t");

        PlainSelect select = (PlainSelect) CCJSqlParserUtil
                .parse("SELECT CAST(data -> '$.zips' AS UNSIGNED ARRAY) FROM t");
        CastExpression cast = Assertions.assertInstanceOf(CastExpression.class,
                select.getSelectItem(0).getExpression());
        Assertions.assertEquals("UNSIGNED ARRAY", cast.getColDataType().getDataType());
    }

    @Test
    void recognizesATypeWithArgumentsByItsName() throws JSQLParserException {
        String[][] cases = {{"VARCHAR(10)", "VARCHAR"}, {"DECIMAL(10, 2)", "DECIMAL"},
                {"TIMESTAMP(3) WITH TIME ZONE", "TIMESTAMP_WITH_TIME_ZONE"}};
        for (String[] c : cases) {
            CastExpression cast = (CastExpression) CCJSqlParserUtil
                    .parseExpression("CAST(a AS " + c[0] + ")");
            Assertions.assertTrue(cast.isOf(CastExpression.DataType.valueOf(c[1])), c[0]);
        }
    }

    @Test
    void buildsCastsFromATypeObject() {
        ColDataType varchar = new ColDataType("VARCHAR").withTypeArguments("10");
        Assertions.assertEquals("CAST(a AS VARCHAR (10))",
                new CastExpression("CAST", new Column("a"), varchar).toString());
        Assertions.assertEquals("a::VARCHAR (10)",
                new CastExpression(new Column("a"), varchar).toString());
        Assertions.assertEquals("VARCHAR (10) 'x'", new CastExpression(varchar, "x").toString());
    }
}

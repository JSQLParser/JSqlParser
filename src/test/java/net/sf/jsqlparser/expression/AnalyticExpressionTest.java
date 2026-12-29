/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2024 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.test.TestUtils;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;
import net.sf.jsqlparser.util.deparser.SelectDeParser;
import net.sf.jsqlparser.util.deparser.StatementDeParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AnalyticExpressionTest {

    @Test
    void testRedshiftApproximate() throws JSQLParserException {
        String sqlStr = "select top 10 date.caldate,\n"
                + "count(totalprice), sum(totalprice),\n"
                + "approximate percentile_disc(0.5) \n"
                + "within group (order by totalprice)\n"
                + "from listing\n"
                + "join date on listing.dateid = date.dateid\n"
                + "group by date.caldate\n"
                + "order by 3 desc;";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        sqlStr = "select approximate count(distinct pricepaid) from sales;";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testDatabricks() throws JSQLParserException {
        String sqlStr = "SELECT any_value(col) IGNORE NULLS FROM test;";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        sqlStr = "SELECT any_value(col) IGNORE NULLS FROM VALUES (NULL), (5), (20) AS tab(col);";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT sum(x) OVER w FROM t WINDOW w AS (PARTITION BY (a + 7, b) "
                    + "ORDER BY c + 8 DESC NULLS LAST)",
            "SELECT sum(x) OVER w2 FROM t WINDOW w AS (PARTITION BY a + 7), "
                    + "w2 AS (w ORDER BY b ROWS 8 PRECEDING)",
            "SELECT sum(x) OVER (ORDER BY a ROWS BETWEEN 7 PRECEDING AND 8 FOLLOWING "
                    + "EXCLUDE CURRENT ROW) FROM t",
            "SELECT sum(x) OVER w FROM t WINDOW w AS (ORDER BY a + 7 "
                    + "ROWS BETWEEN UNBOUNDED PRECEDING AND 8 FOLLOWING)",
            "SELECT listagg(x, ',') WITHIN GROUP (ORDER BY a + 7 DESC) "
                    + "OVER (PARTITION BY b + 8) FROM t"})
    void rewritesWindowExpressionsInSqlOrder(String sql) throws JSQLParserException {
        var statement = TestUtils.assertSqlCanBeParsedAndDeparsed(sql);
        String original = statement.toString();
        List<Long> seen = new ArrayList<>();
        ExpressionDeParser expressions = new ExpressionDeParser() {
            @Override
            public <S> StringBuilder visit(LongValue value, S context) {
                seen.add(value.getValue());
                return getBuilder().append(value.getValue() + 100);
            }
        };
        StringBuilder output = new StringBuilder();
        statement.accept(new StatementDeParser(expressions, new SelectDeParser(), output), null);

        assertEquals(List.of(7L, 8L), seen);
        assertEquals(original.replace("7", "107").replace("8", "108"), output.toString());
        assertEquals(output.toString(), CCJSqlParserUtil.parse(output.toString()).toString());
        assertEquals(original, statement.toString());
    }

    @Test
    void testPartitionByBracketedOperand() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT SUM(x) OVER (PARTITION BY (1 + a) / 2 ORDER BY b) FROM t", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT SUM(x) OVER w FROM t WINDOW w AS (PARTITION BY (1 + a) / 2)", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT LISTAGG(x, ',') WITHIN GROUP (ORDER BY y) OVER (PARTITION BY (1 + a) / 2) FROM t",
                true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t PREFERRING HIGH x PARTITION BY (1 + a) / 2", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT SUM(x) OVER (PARTITION BY (a, b), c) FROM t", true);
    }

    @Test
    void testUniqueAggregateWithWindowClause() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT count(UNIQUE x) OVER (PARTITION BY g) FROM t", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT count(UNIQUE x) FILTER (WHERE y > 1) FROM t", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT count(UNIQUE x) WITHIN GROUP (ORDER BY x) FROM t", true);
    }

    @Test
    void testKeywordArgumentsWithWindowClause() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT group_concat(name SEPARATOR ';') OVER (PARTITION BY g) FROM t", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT group_concat(DISTINCT name ORDER BY name SEPARATOR ';') OVER () FROM t",
                true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT group_concat(name SEPARATOR ';') FILTER (WHERE y > 1) FROM t", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT group_concat(name SEPARATOR ';') WITHIN GROUP (ORDER BY name) FROM t",
                true);

        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT PREDICTION(m USING a, b) OVER (PARTITION BY g) FROM t", true);
    }
}

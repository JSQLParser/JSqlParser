/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2023 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.test.TestUtils;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FunctionTest {
    @Test
    @Disabled
    // @Todo: Implement the Prediction(... USING ...) functions
    // https://docs.oracle.com/en/database/oracle/oracle-database/19/sqlrf/PREDICTION.html
    void testNestedFunctions() throws JSQLParserException {
        String sqlStr =
                "select cust_gender, count(*) as cnt, round(avg(age)) as avg_age\n"
                        + "   from mining_data_apply_v\n"
                        + "   where prediction(dt_sh_clas_sample cost model\n"
                        + "      using cust_marital_status, education, household_size) = 1\n"
                        + "   group by cust_gender\n"
                        + "   order by cust_gender";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testCallFunction() throws JSQLParserException {
        String sqlStr =
                "call dbms_scheduler.auto_purge ( ) ";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testChainedFunctions() throws JSQLParserException {
        String sqlStr =
                "select f1(a1=1).f2 = 1";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        sqlStr =
                "select f1(a1=1).f2(b).f2 = 1";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }


    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT corr4(a, b, c, d) OVER (PARTITION BY e) FROM t",
            "SELECT corr4(a, b, c, d) FILTER (WHERE e > 1) FROM t",
            "SELECT corr5(a, b, c, d, e) FILTER (WHERE f > 1) OVER (ORDER BY g) FROM t",
            "SELECT rank(1, 2, 3, 4) WITHIN GROUP (ORDER BY a, b, c, d) FROM t",
            "SELECT count((a, b)) OVER (PARTITION BY c) FROM t",
            "SELECT count(DISTINCT (a, b)) FILTER (WHERE c > 1) FROM t",
            "SELECT f((a, b, c, d)) OVER (), f((a, b), c) OVER (), f(()) OVER () FROM t"})
    void testParametersOfAnalyticFunction(String sqlStr) throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testParametersOfAnalyticFunctionAreVisited() throws JSQLParserException {
        AnalyticExpression expression = (AnalyticExpression) CCJSqlParserUtil
                .parseExpression("f(1, 2, 3, (SELECT a FROM t1), 5)((SELECT b FROM t2)) OVER ()");

        assertEquals("(SELECT a FROM t1), 5", expression.getAdditionalParameters().toString());
        assertEquals("(SELECT b FROM t2)", expression.getChainedParameters().toString());
        assertEquals(Set.of("t1", "t2"),
                new TablesNamesFinder<Void>().getTables((Expression) expression));

        List<Long> values = new ArrayList<>();
        expression.accept(new ExpressionVisitorAdapter<Void>() {
            @Override
            public <S> Void visit(LongValue value, S context) {
                values.add(value.getValue());
                return super.visit(value, context);
            }
        }, null);
        assertEquals(List.of(1L, 2L, 3L, 5L), values);
    }

    @Test
    void testAnalyticExpressionWithoutParameters() {
        assertEquals("row_number() OVER ()",
                new AnalyticExpression(new Function("row_number")).toString());

        AnalyticExpression expression = new AnalyticExpression().withName("f")
                .withExpression(new LongValue(1)).withOffset(new LongValue(2))
                .withDefaultValue(new LongValue(3))
                .withAdditionalParameters(new ExpressionList<>());
        assertEquals("f(1, 2, 3) OVER ()", expression.toString());
        TestUtils.assertExpressionCanBeDeparsedAs(expression, "f(1, 2, 3) OVER ()");
    }

    @Test
    void testDatetimeParameter() throws JSQLParserException {
        String sqlStr = "SELECT DATE(DATETIME '2016-12-25 23:59:59')";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testFunctionArrayParameter() throws JSQLParserException {
        String sqlStr = "select unnest(ARRAY[1,2,3], nested >= true) as a";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testSubSelectArrayWithoutKeywordParameter() throws JSQLParserException {
        String sqlStr = "SELECT\n" +
                "  email,\n" +
                "  REGEXP_CONTAINS(email, r'@[a-zA-Z0-9-]+\\.[a-zA-Z0-9-.]+') AS is_valid\n" +
                "FROM\n" +
                "  (SELECT\n" +
                "    ['foo@example.com', 'bar@example.org', 'www.example.net']\n" +
                "    AS addresses),\n" +
                "  UNNEST(addresses) AS email";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testSubSelectParameterWithoutParentheses() throws JSQLParserException {
        String sqlStr = "SELECT COALESCE(SELECT mycolumn FROM mytable, 0)";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true,
                parser -> parser.withUnparenthesizedSubSelects(true));
    }

    @Test
    void testSimpleFunctionIssue2059() throws JSQLParserException {
        String sqlStr = "select count(*) from zzz";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true, parser -> {
            parser.withAllowComplexParsing(false);
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "select LISTAGG(field, ',' on overflow truncate '...') from dual",
            "select LISTAGG(field, ',' on overflow truncate '...' with count) from dual",
            "select LISTAGG(field, ',' on overflow truncate '...' without count) from dual",
            "select LISTAGG(field, ',' on overflow error) from dual", "SELECT department, \n" +
                    "       LISTAGG(name, ', ' ON OVERFLOW TRUNCATE '... (truncated)' WITH COUNT) WITHIN GROUP (ORDER BY name)\n"
                    +
                    "       AS employee_names\n" +
                    "FROM employees\n" +
                    "GROUP BY department;"
    })
    void testListAggOnOverflow(String sqlStr) throws Exception {
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "select RTRIM('string')",
            "select LTRIM('string')",
            "select RTRIM(field) from dual",
            "select LTRIM(field) from dual"
    })
    void testTrimFunctions(String sqlStr) throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void TestIntervalParameterIssue2272() throws JSQLParserException {
        String sqlStr =
                "SELECT DATE_SUB('2025-06-19', INTERVAL QUARTER(STR_TO_DATE('20250619', '%Y%m%d')) - 1 QUARTER) from dual";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testAesDecryptWithKeyExpressionParameter() throws JSQLParserException {
        String expression = "aes_decrypt(from_base64(entity), KEY chain.entity)";
        TestUtils.assertExpressionCanBeParsedAndDeparsed(expression, true);

        Function function = (Function) CCJSqlParserUtil.parseExpression(expression);
        KeyExpression keyExpression =
                assertInstanceOf(KeyExpression.class, function.getParameters().get(1));
        assertEquals("chain.entity", keyExpression.getExpression().toString());

        function.accept(new ExpressionVisitorAdapter<>(), null);
    }

    @Test
    void testAesDecryptWithKeyExpressionInSelect() throws JSQLParserException {
        String sqlStr = "SELECT t1.entity, SUM(t2.balance) AS total_balance\n"
                + "FROM (\n"
                + "    SELECT DISTINCT address, aes_decrypt(from_base64(entity), KEY chain.entity) AS entity\n"
                + "    FROM bch_entity\n"
                + ") t1\n"
                + "JOIN bch_address_token_statis t2\n"
                + "ON t1.address = t2.address\n"
                + "GROUP BY t1.entity";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DELETE FROM t WHERE id IN (SELECT id FROM m GROUP BY id HAVING count(xor(a, b)) > 0)",
            "UPDATE t SET a = f(xor(a, b)) WHERE x = f(xor(c, d))",
            "SELECT if(xor(a, b), 1, 2) FROM t",
            "SELECT f(xor(a, b) + 1), 3 FROM t",
            "SELECT f(ilike(a, 'x%')) FROM t",
            "SELECT f(g(xor(a, b))) FROM t",
            "SELECT f(USING a, b) FROM t",
            "SELECT f(HAVING MAX a) FROM t"})
    void testArgumentsStartingWithAKeywordAreKept(String sqlStr) throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"now()", "count()", "count(*)", "f(a USING b)", "f(* USING a, b)",
            "GROUP_CONCAT(a ORDER BY b SEPARATOR ',')", "ANY_VALUE(a HAVING MAX b)",
            "overlay(a PLACING b FROM 1 FOR 2)", "xmlparse(DOCUMENT a)"})
    void testOtherArgumentFormsAreUnchanged(String expression) throws JSQLParserException {
        TestUtils.assertExpressionCanBeParsedAndDeparsed(expression, true);
    }

    @Test
    void testBracketedOperandAndEmptyListArguments() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT f((1 + a) / (1 + b), (c + d) * 2) FROM t", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT f(()) FROM t", true);

        TestUtils.assertSqlCanBeParsedAndDeparsed("INSERT INTO t VALUES ()", true);
    }
}

/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util.deparser;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Limit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ExpressionContextTest {
    @ParameterizedTest
    @ValueSource(strings = {"7 + 8 * 9", "COALESCE(7, ABS(8 + 9))",
            "CASE WHEN 7 < 8 AND 9 <> 10 THEN 11 ELSE 12 END",
            "(7, 8, 9)", "7 IN (8, 9)", "7 BETWEEN 8 AND 9",
            "7 / 8 - 9 % 10", "7 || 8", "7 & 8 | 9 ^ 10",
            "sum(7) FILTER (WHERE 8 > 9) OVER (PARTITION BY 10 ORDER BY 11)",
            "array_agg(7 ORDER BY 8 LIMIT 9)"})
    void preservesCallerContextThroughNestedExpressions(String sql) throws Exception {
        Object context = new Object();
        List<Long> seen = new ArrayList<>();
        StringBuilder output = new StringBuilder();
        ExpressionDeParser visitor = visitor(output, seen, context);
        Expression expression = CCJSqlParserUtil.parseExpression(sql);
        expression.accept(visitor, context);
        assertFalse(seen.isEmpty());
        assertEquals(expression.toString(), output.toString());
        assertEquals(output.toString(),
                CCJSqlParserUtil.parseExpression(output.toString()).toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "array_agg(7 ORDER BY 8, 9 DESC) FILTER (WHERE a > 10)",
            "my_agg(7 ORDER BY 8 DESC NULLS FIRST SEPARATOR 9) OVER (ORDER BY 10)",
            "my_agg(7 SEPARATOR 8 ENCODING 9) OVER (ORDER BY 10)"})
    void visitsAggregateArgumentsBeforeFilterAndWindow(String sql) throws Exception {
        Object context = new Object();
        List<Long> seen = new ArrayList<>();
        StringBuilder output = new StringBuilder();
        CCJSqlParserUtil.parseExpression(sql).accept(visitor(output, seen, context), context);

        assertEquals(List.of(7L, 8L, 9L, 10L), seen);
        assertEquals(sql, output.toString());
    }

    @Test
    void visitsBothPeriodsOfOverlapsInOrder() throws Exception {
        String sql = "(7, 8) OVERLAPS (9, 10)";
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM periods WHERE " + sql);

        Object context = new Object();
        List<Long> seen = new ArrayList<>();
        StringBuilder output = new StringBuilder();
        CCJSqlParserUtil.parseCondExpression(sql).accept(visitor(output, seen, context), context);

        assertEquals(List.of(7L, 8L, 9L, 10L), seen);
        assertEquals(sql, output.toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "SELECT * FROM t WHERE col1 IS DISTINCT FROM col2"
                    + " | SELECT * FROM t WHERE x IS DISTINCT FROM x",
            "SELECT * FROM t WHERE col1 IS NOT DISTINCT FROM col2"
                    + " | SELECT * FROM t WHERE x IS NOT DISTINCT FROM x",
            "SELECT col1 COLLATE \"C\" FROM t | SELECT x COLLATE \"C\" FROM t",
            "SELECT * FROM t START WITH col1 = 1 CONNECT BY PRIOR col2 = col3"
                    + " | SELECT * FROM t START WITH x = 1 CONNECT BY PRIOR x = x",
            "SELECT * FROM t CONNECT BY NOCYCLE PRIOR col2 = col3 START WITH col1 = 1"
                    + " | SELECT * FROM t CONNECT BY NOCYCLE PRIOR x = x START WITH x = 1",
            "SELECT max(col1) KEEP (DENSE_RANK FIRST ORDER BY col2 DESC) FROM t"
                    + " | SELECT max(x) KEEP (DENSE_RANK FIRST ORDER BY x DESC) FROM t",
            "SELECT max(col1) KEEP (DENSE_RANK LAST ORDER BY col2) OVER (PARTITION BY col3) FROM t"
                    + " | SELECT max(x) KEEP (DENSE_RANK LAST ORDER BY x)"
                    + " OVER (PARTITION BY x ) FROM t",
            "SELECT ARRAY[col1 : col2] | SELECT ARRAY[x : x]"})
    void customExpressionPrinterReachesEveryOperand(String sql, String expected) throws Exception {
        assertSqlCanBeParsedAndDeparsed(sql);

        Statement statement = CCJSqlParserUtil.parse(sql);
        StringBuilder output = new StringBuilder();
        ExpressionDeParser expressions = new ExpressionDeParser() {
            @Override
            public <S> StringBuilder visit(Column column, S context) {
                return getBuilder().append("x");
            }
        };
        expressions.setBuilder(output);
        SelectDeParser selects = new SelectDeParser(expressions, output);
        expressions.setSelectVisitor(selects);
        statement.accept(new StatementDeParser(expressions, selects, output), null);

        assertEquals(expected, output.toString());
    }

    @Test
    void helpersRetainLegacyNullContextAndForwardExplicitContext() {
        Object context = new Object();
        List<Long> seen = new ArrayList<>();
        StringBuilder out = new StringBuilder();
        ParenthesedExpressionList<LongValue> values =
                new ParenthesedExpressionList<>(new LongValue(7), new LongValue(8));
        new ExpressionListDeParser<>(visitor(out, seen, context), out).deParse(values, context);
        assertEquals(List.of(7L, 8L), seen);
        out.setLength(0);
        seen.clear();
        new ExpressionListDeParser<>(visitor(out, seen, null), out).deParse(values);
        assertEquals("(7, 8)", out.toString());
        Limit limit = new Limit().withOffset(new LongValue(2)).withRowCount(new LongValue(3));
        out.setLength(0);
        seen.clear();
        new LimitDeparser(visitor(out, seen, context), out).deParse(limit, context);
        assertEquals(List.of(2L, 3L), seen);
        out.setLength(0);
        new LimitDeparser(visitor(out, new ArrayList<>(), null), out).deParse(limit);
        assertEquals(" LIMIT 2, 3", out.toString());
    }

    @Test
    void passesContextToNamedWindowExpressions() throws Exception {
        String sql = "SELECT sum(x) OVER w FROM t WINDOW w AS "
                + "(PARTITION BY x + 7 ORDER BY y + 8 ROWS 9 PRECEDING)";
        Object context = new Object();
        List<Long> seen = new ArrayList<>();
        StringBuilder output = new StringBuilder();
        CCJSqlParserUtil.parse(sql).accept(new StatementDeParser(visitor(output, seen, context),
                new SelectDeParser(), output), context);

        assertEquals(List.of(7L, 8L, 9L), seen);
        assertEquals(sql, output.toString());
    }

    @Test
    void legacyExpressionEntryPointStillUsesNullContext() throws Exception {
        StringBuilder out = new StringBuilder();
        List<Long> seen = new ArrayList<>();
        CCJSqlParserUtil.parseExpression("COALESCE(7 + 8, 9)")
                .accept(visitor(out, seen, null));
        assertEquals(List.of(7L, 8L, 9L), seen);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "f(7, 8, 9, 10, 11) OVER (ORDER BY 12)",
            "f(7, 8, 9, 10)(11) FILTER (WHERE a > 12)",
            "f((7, 8))(9, 10, 11) OVER (PARTITION BY 12)"})
    void visitsAllParametersOfAnalyticExpressionInOrder(String sql) throws Exception {
        Object context = new Object();
        List<Long> seen = new ArrayList<>();
        StringBuilder output = new StringBuilder();
        CCJSqlParserUtil.parseExpression(sql).accept(visitor(output, seen, context), context);

        assertEquals(List.of(7L, 8L, 9L, 10L, 11L, 12L), seen);
    }

    private static ExpressionDeParser visitor(StringBuilder out, List<Long> seen, Object expected) {
        ExpressionDeParser visitor = new ExpressionDeParser() {
            @Override
            public <S> StringBuilder visit(LongValue value, S context) {
                assertSame(expected, context);
                seen.add(value.getValue());
                return getBuilder().append(value.getValue());
            }
        };
        visitor.setBuilder(out);
        return visitor;
    }
}

/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression.operators.relational;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.ConnectByPriorOperator;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.test.TestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class OraclePriorPositionTest {

    private static Expression whereOf(String sqlStr) throws JSQLParserException {
        PlainSelect select =
                (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        return select.getWhere();
    }

    @Test
    public void testPriorBetween() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a BETWEEN 1 AND 2");
        Between between = (Between) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                between.getOraclePriorPosition());
    }

    @Test
    public void testPriorLike() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a LIKE 'x%'");
        LikeExpression like = (LikeExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                like.getOraclePriorPosition());
    }

    @Test
    public void testPriorNotLike() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a NOT LIKE 'x%'");
        LikeExpression like = (LikeExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                like.getOraclePriorPosition());
    }

    @Test
    public void testPriorSimilarTo() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a SIMILAR TO 'x'");
        LikeExpression similarTo = (LikeExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                similarTo.getOraclePriorPosition());
    }

    @Test
    public void testPriorSimilarToOnSeparateTokens() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a SIMILAR\nTO 'x'");
        SimilarToExpression similarTo = (SimilarToExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                similarTo.getOraclePriorPosition());
    }

    @Test
    public void testPriorIsNull() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a IS NULL");
        IsNullExpression isNull = (IsNullExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                isNull.getOraclePriorPosition());
    }

    @Test
    public void testPriorIsNotNull() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a IS NOT NULL");
        IsNullExpression isNull = (IsNullExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                isNull.getOraclePriorPosition());
    }

    @Test
    public void testPriorIsTrue() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a IS TRUE");
        IsBooleanExpression isBoolean = (IsBooleanExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                isBoolean.getOraclePriorPosition());
    }

    @Test
    public void testPriorIsUnknown() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a IS UNKNOWN");
        IsUnknownExpression isUnknown = (IsUnknownExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                isUnknown.getOraclePriorPosition());
    }

    @Test
    public void testPriorIsDistinctFrom() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a IS DISTINCT FROM b");
        IsDistinctExpression isDistinct = (IsDistinctExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                isDistinct.getOraclePriorPosition());
    }

    @Test
    public void testPriorMemberOf() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a MEMBER OF (1)");
        MemberOfExpression memberOf = (MemberOfExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                memberOf.getOraclePriorPosition());
    }

    @Test
    public void testPriorIn() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a IN (1, 2)");
        InExpression in = (InExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                in.getOraclePriorPosition());
    }

    @Test
    public void testPriorNotIn() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE PRIOR a NOT IN (1, 2)",
                true);
    }

    @Test
    public void testPriorOnComparisonStartIsDeparsed() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE PRIOR a = b", true);
    }

    @Test
    public void testPriorOnComparisonEndIsDeparsed() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE a = PRIOR b", true);
    }

    @Test
    public void testPriorIsNullShorthand() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a ISNULL");
        IsNullExpression isNull = (IsNullExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                isNull.getOraclePriorPosition());
    }

    @Test
    public void testPriorNotNullShorthand() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE PRIOR a NOTNULL", true);
    }

    @Test
    public void testPriorIsFalse() throws JSQLParserException {
        Expression where = whereOf("SELECT * FROM t WHERE PRIOR a IS FALSE");
        IsBooleanExpression isBoolean = (IsBooleanExpression) where;
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                isBoolean.getOraclePriorPosition());
    }

    @Test
    public void testPriorIsNotUnknown() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE PRIOR a IS NOT UNKNOWN",
                true);
    }

    @Test
    public void testPriorNotSimilarTo() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t WHERE PRIOR a NOT SIMILAR TO 'x'",
                true);
    }

    @Test
    public void testPriorInJoinOnClause() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t JOIN t2 ON PRIOR t.c = t2.c", true);
    }

    @Test
    public void testPriorBetweenEndOperandStaysIntact() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE a BETWEEN 1 AND PRIOR 2",
                true);
    }

    @Test
    public void testPlainConditionsWithoutPriorAreUnchanged() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE a = b", true);
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE a BETWEEN 1 AND 2", true);
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE a LIKE 'x%'", true);
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE a IS NULL", true);
    }

    @Test
    public void testNotPriorBetween() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t WHERE NOT PRIOR a BETWEEN 1 AND 2", true);
    }

    @Test
    public void testPriorOnSeveralConditions() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t WHERE PRIOR a = b AND PRIOR c BETWEEN 1 AND 2", true);
    }

    @Test
    public void testPriorCombinedWithOracleJoinOnBetween() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t1, t2 WHERE PRIOR t2.c(+) BETWEEN 1 AND 2", true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "pid = NVL(PRIOR id, 0)",
            "NVL(PRIOR id, 0) = pid",
            "pid = (PRIOR id)",
            "pid IN (PRIOR id, PRIOR alt_id)",
            "(pid, k) = ((PRIOR id, PRIOR k))",
            "pid = CASE PRIOR k WHEN 1 THEN id END",
            "pid = f(PRIOR id + 1, PRIOR g(id), PRIOR (id))",
            "PRIOR id = pid AND PRIOR kind <> PRIOR parent_kind",
            "PRIOR id = pid AND PRIOR doc IS JSON",
            "PRIOR id = pid AND NOT PRIOR deleted",
            "PRIOR id = pid ORDER BY PRIOR name DESC NULLS LAST",
            "PRIOR id = pid GROUP BY PRIOR name"
    })
    public void testPriorOnValueIsKept(String condition) throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT 1 FROM t CONNECT BY " + condition,
                true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "LPAD(PRIOR name, 5)",
            "SUM(PRIOR a) OVER (PARTITION BY PRIOR b ORDER BY PRIOR c)",
            "LISTAGG(PRIOR a, ',') WITHIN GROUP (ORDER BY PRIOR b)"
    })
    public void testPriorOnValueInSelectItemIsKept(String item) throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT " + item + " FROM t CONNECT BY PRIOR id = pid", true);
    }

    @Test
    public void testPriorOnFunctionArgumentInTree() throws JSQLParserException {
        EqualsTo where = (EqualsTo) whereOf("SELECT * FROM t WHERE pid = NVL(PRIOR id, 0)");
        Function function = assertInstanceOf(Function.class, where.getRightExpression());
        ConnectByPriorOperator prior = assertInstanceOf(ConnectByPriorOperator.class,
                function.getParameters().get(0));
        assertEquals("id",
                assertInstanceOf(Column.class, prior.getExpression()).getColumnName());
        assertEquals("PRIOR", prior.getASTNode().jjtGetFirstToken().image);
        assertEquals("id", prior.getASTNode().jjtGetLastToken().image);
    }

    @Test
    public void testPriorIsJsonKeepsPriorOnTheOperand() throws JSQLParserException {
        IsJsonExpression where =
                (IsJsonExpression) whereOf("SELECT * FROM t WHERE PRIOR doc IS JSON");
        assertInstanceOf(ConnectByPriorOperator.class, where.getLeftExpression());
        assertEquals("PRIOR", where.getASTNode().jjtGetFirstToken().image);
        assertEquals("JSON", where.getASTNode().jjtGetLastToken().image);
    }

    @ParameterizedTest
    @ValueSource(strings = {"(1, 2)", "(SELECT 1, 2)", "f(x)"})
    public void testPriorInUpdateColumnListIsRejected(String source) {
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse("UPDATE t SET (PRIOR a, b) = " + source));
    }

    @Test
    public void testColumnNamedPriorIsStillAColumn() throws JSQLParserException {
        EqualsTo where = (EqualsTo) whereOf("SELECT * FROM t WHERE pid = NVL(prior, 0)");
        Function function = assertInstanceOf(Function.class, where.getRightExpression());
        assertInstanceOf(Column.class, function.getParameters().get(0));
    }
}

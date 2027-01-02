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

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.operators.arithmetic.Addition;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseAnd;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseLeftShift;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseOr;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseRightShift;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseXor;
import net.sf.jsqlparser.expression.operators.arithmetic.Concat;
import net.sf.jsqlparser.expression.operators.arithmetic.Division;
import net.sf.jsqlparser.expression.operators.arithmetic.Exponentiation;
import net.sf.jsqlparser.expression.operators.arithmetic.Modulo;
import net.sf.jsqlparser.expression.operators.arithmetic.Multiplication;
import net.sf.jsqlparser.expression.operators.arithmetic.Subtraction;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.conditional.XorExpression;
import net.sf.jsqlparser.expression.operators.relational.Between;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.ExistsExpression;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.expression.operators.relational.Intersects;
import net.sf.jsqlparser.expression.operators.relational.IsNullExpression;
import net.sf.jsqlparser.expression.operators.relational.LikeExpression;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.test.TestUtils;
import net.sf.jsqlparser.util.deparser.StatementDeParser;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author tw
 */
public class ExpressionPrecedenceTest {

    @Test
    public void testGetSign() throws JSQLParserException {
        // || binds like +, so tighter than &
        Expression expr = CCJSqlParserUtil.parseExpression("1&2||3");
        Assertions.assertInstanceOf(BitwiseAnd.class, expr);
        Assertions.assertInstanceOf(LongValue.class, ((BitwiseAnd) expr).getLeftExpression());
        Assertions.assertInstanceOf(Concat.class, ((BitwiseAnd) expr).getRightExpression());

        // PostgreSQL puts || and & on one level
        expr = CCJSqlParserUtil.parseExpression("1&2||3", false,
                parser -> parser.withDialect(Dialect.POSTGRESQL));
        Assertions.assertInstanceOf(Concat.class, expr);
        Assertions.assertInstanceOf(BitwiseAnd.class, ((Concat) expr).getLeftExpression());
        Assertions.assertInstanceOf(LongValue.class, ((Concat) expr).getRightExpression());
    }

    @Test
    public void testNotNotConditionIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not not 1 = 1");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        Assertions.assertInstanceOf(EqualsTo.class, inner.getExpression());
        Assertions.assertEquals("NOT NOT 1 = 1", expr.toString());
    }

    @Test
    public void testNotNotNotConditionIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not not not 1 = 1");
        NotExpression first = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression second = Assertions.assertInstanceOf(NotExpression.class,
                first.getExpression());
        NotExpression third = Assertions.assertInstanceOf(NotExpression.class,
                second.getExpression());
        Assertions.assertInstanceOf(EqualsTo.class, third.getExpression());
        Assertions.assertEquals("NOT NOT NOT 1 = 1", expr.toString());
    }

    @Test
    public void testNotNotExistsIssue1170() throws JSQLParserException {
        Expression expr =
                CCJSqlParserUtil.parseCondExpression("not not exists (select 1 from mytable)");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        Assertions.assertInstanceOf(ExistsExpression.class, inner.getExpression());
    }

    @Test
    public void testNotNotInIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not not a in (1, 2)");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        Assertions.assertInstanceOf(InExpression.class, inner.getExpression());
    }

    @Test
    public void testNotNotNotBetweenIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not not not a between 1 and 2");
        NotExpression first = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression second = Assertions.assertInstanceOf(NotExpression.class,
                first.getExpression());
        NotExpression third = Assertions.assertInstanceOf(NotExpression.class,
                second.getExpression());
        Assertions.assertInstanceOf(Between.class, third.getExpression());
    }

    @Test
    public void testNotNotNotWhereClauseIssue1170() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM mytable WHERE NOT NOT NOT a = 1");
    }

    @Test
    public void testMixedNotAndExclamationMarkIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not !1 = 1");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        Assertions.assertFalse(outer.isExclamationMark());
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        Assertions.assertTrue(inner.isExclamationMark());
        Assertions.assertInstanceOf(EqualsTo.class, inner.getExpression());
        Assertions.assertEquals("NOT ! 1 = 1", expr.toString());
    }

    @Test
    public void testSingleNotConditionStaysFlat() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not 1 = 1");
        NotExpression not = Assertions.assertInstanceOf(NotExpression.class, expr);
        Assertions.assertInstanceOf(EqualsTo.class, not.getExpression());
    }

    @Test
    public void testNotNotLikeIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not not a like 'x'");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        LikeExpression like = Assertions.assertInstanceOf(LikeExpression.class,
                inner.getExpression());
        Assertions.assertFalse(like.isNot());
        Assertions.assertInstanceOf(Column.class, like.getLeftExpression());
    }

    @Test
    public void testNotNotIsNullIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not not a is null");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        IsNullExpression isNull = Assertions.assertInstanceOf(IsNullExpression.class,
                inner.getExpression());
        Assertions.assertFalse(isNull.isNot());
        Assertions.assertInstanceOf(Column.class, isNull.getLeftExpression());
    }

    @Test
    public void testNotNotSimilarToIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not not a similar to 'x'");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        LikeExpression similar = Assertions.assertInstanceOf(LikeExpression.class,
                inner.getExpression());
        Assertions.assertFalse(similar.isNot());
        Assertions.assertInstanceOf(Column.class, similar.getLeftExpression());
    }

    @Test
    public void testNotNotInsideAndChainIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("a and not not b = 1");
        AndExpression and = Assertions.assertInstanceOf(AndExpression.class, expr);
        Assertions.assertInstanceOf(Column.class, and.getLeftExpression());
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class,
                and.getRightExpression());
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        EqualsTo equalsTo = Assertions.assertInstanceOf(EqualsTo.class, inner.getExpression());
        Assertions.assertInstanceOf(Column.class, equalsTo.getLeftExpression());
    }

    @Test
    public void testNotNotCaseInsensitiveIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("NoT nOt 1 = 1");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        Assertions.assertInstanceOf(EqualsTo.class, inner.getExpression());
    }

    @Test
    public void testEightNotIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil
                .parseCondExpression("not not not not not not not not 1 = 1");
        int depth = 0;
        while (expr instanceof NotExpression) {
            expr = ((NotExpression) expr).getExpression();
            depth++;
        }
        Assertions.assertEquals(8, depth);
        Assertions.assertInstanceOf(EqualsTo.class, expr);
    }

    @Test
    public void testNotNotParenthesizedConditionIssue1170() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression("not not (a = 1 and b = 2)");
        NotExpression outer = Assertions.assertInstanceOf(NotExpression.class, expr);
        NotExpression inner = Assertions.assertInstanceOf(NotExpression.class,
                outer.getExpression());
        Assertions.assertInstanceOf(ParenthesedExpressionList.class, inner.getExpression());
    }

    @Test
    public void testNotNotInStatementPositionsIssue1170() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t WHERE a IN (SELECT id FROM u WHERE NOT NOT x = 1)");
        TestUtils.assertSqlCanBeParsedAndDeparsed("UPDATE t SET a = 1 WHERE NOT NOT b = 2");
        TestUtils.assertSqlCanBeParsedAndDeparsed("DELETE FROM t WHERE NOT NOT b = 2");
    }

    @Test
    public void testValuePositionNotStaysOnOperand() throws JSQLParserException {
        Expression equalsTo = CCJSqlParserUtil.parseCondExpression("a = not 1");
        EqualsTo eq = Assertions.assertInstanceOf(EqualsTo.class, equalsTo);
        Assertions.assertInstanceOf(Column.class, eq.getLeftExpression());
        Assertions.assertInstanceOf(NotExpression.class, eq.getRightExpression());

        Expression addition = CCJSqlParserUtil.parseCondExpression("1 + not 2");
        Addition add = Assertions.assertInstanceOf(Addition.class, addition);
        Assertions.assertInstanceOf(NotExpression.class, add.getRightExpression());
    }

    @Test
    public void testCaretBindsTighterThanMultiplication() throws JSQLParserException {
        // PostgreSQL's power and MySQL's XOR both evaluate 2 * 3 ^ 2 as 2 * (3 ^ 2)
        Multiplication multiplication = Assertions.assertInstanceOf(Multiplication.class,
                CCJSqlParserUtil.parseExpression("2 * 3 ^ 2"));
        Assertions.assertInstanceOf(LongValue.class, multiplication.getLeftExpression());
        Assertions.assertInstanceOf(BitwiseXor.class, multiplication.getRightExpression());

        Division division = Assertions.assertInstanceOf(Division.class,
                CCJSqlParserUtil.parseExpression("10 / 2 ^ 2"));
        Assertions.assertInstanceOf(BitwiseXor.class, division.getRightExpression());

        Modulo modulo = Assertions.assertInstanceOf(Modulo.class,
                CCJSqlParserUtil.parseExpression("18 % 4 ^ 2"));
        Assertions.assertInstanceOf(BitwiseXor.class, modulo.getRightExpression());

        multiplication = Assertions.assertInstanceOf(Multiplication.class,
                CCJSqlParserUtil.parseExpression("2 ^ 3 * 2"));
        Assertions.assertInstanceOf(BitwiseXor.class, multiplication.getLeftExpression());

        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT pi() * r ^ 2 FROM circles");
    }

    @Test
    public void testCaretIsLeftAssociative() throws JSQLParserException {
        BitwiseXor outer = Assertions.assertInstanceOf(BitwiseXor.class,
                CCJSqlParserUtil.parseExpression("2 ^ 3 ^ 2"));
        Assertions.assertInstanceOf(BitwiseXor.class, outer.getLeftExpression());
        Assertions.assertInstanceOf(LongValue.class, outer.getRightExpression());
    }

    @Test
    public void testBitwiseOperatorsBindLooserThanAddition() throws JSQLParserException {
        // PostgreSQL, MySQL and SQLite all evaluate 1 & 7 - 2 as 1 & (7 - 2)
        BitwiseAnd and = Assertions.assertInstanceOf(BitwiseAnd.class,
                CCJSqlParserUtil.parseExpression("1 & 7 - 2"));
        Assertions.assertInstanceOf(LongValue.class, and.getLeftExpression());
        Assertions.assertInstanceOf(Subtraction.class, and.getRightExpression());

        BitwiseOr or = Assertions.assertInstanceOf(BitwiseOr.class,
                CCJSqlParserUtil.parseExpression("a | b + c"));
        Assertions.assertInstanceOf(Addition.class, or.getRightExpression());

        BitwiseLeftShift leftShift = Assertions.assertInstanceOf(BitwiseLeftShift.class,
                CCJSqlParserUtil.parseExpression("1 << n - 1"));
        Assertions.assertInstanceOf(Subtraction.class, leftShift.getRightExpression());

        BitwiseRightShift rightShift = Assertions.assertInstanceOf(BitwiseRightShift.class,
                CCJSqlParserUtil.parseExpression("a + b >> 2"));
        Assertions.assertInstanceOf(Addition.class, rightShift.getLeftExpression());

        Intersects xor = Assertions.assertInstanceOf(Intersects.class,
                CCJSqlParserUtil.parseExpression("a # b + c", false,
                        parser -> parser.withDialect(Dialect.POSTGRESQL)));
        Assertions.assertInstanceOf(Addition.class, xor.getRightExpression());

        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT flags & 1 << bit - 1 FROM t");
    }

    @Test
    public void testBitwiseOperatorsShareOneLeftAssociativeLevel() throws JSQLParserException {
        // as in PostgreSQL and SQLite: 4 | 1 & 0 is (4 | 1) & 0
        BitwiseAnd and = Assertions.assertInstanceOf(BitwiseAnd.class,
                CCJSqlParserUtil.parseExpression("4 | 1 & 0"));
        Assertions.assertInstanceOf(BitwiseOr.class, and.getLeftExpression());
    }

    @Test
    public void testSpaceSeparatedConcatStillBindsLikeAddition() throws JSQLParserException {
        BitwiseAnd and = Assertions.assertInstanceOf(BitwiseAnd.class,
                CCJSqlParserUtil.parseExpression("a & b | | c"));
        Assertions.assertInstanceOf(Concat.class, and.getRightExpression());
    }

    @Test
    public void testMySqlBitwiseOperatorsAreTiered() throws JSQLParserException {
        // MySQL tiers the bitwise operators: << and >> above &, & above |
        BitwiseOr or = Assertions.assertInstanceOf(BitwiseOr.class,
                CCJSqlParserUtil.parseExpression("1 | 2 & 4", false,
                        parser -> parser.withDialect(Dialect.MYSQL)));
        Assertions.assertInstanceOf(BitwiseAnd.class, or.getRightExpression());

        BitwiseAnd and = Assertions.assertInstanceOf(BitwiseAnd.class,
                CCJSqlParserUtil.parseExpression("3 & 1 << 2", false,
                        parser -> parser.withDialect(Dialect.MYSQL)));
        Assertions.assertInstanceOf(BitwiseLeftShift.class, and.getRightExpression());

        // the whole chain still sits below + and -, as in the default dialect
        BitwiseAnd shifted = Assertions.assertInstanceOf(BitwiseAnd.class,
                CCJSqlParserUtil.parseExpression("1 & 7 - 2", false,
                        parser -> parser.withDialect(Dialect.MYSQL)));
        Assertions.assertInstanceOf(Subtraction.class, shifted.getRightExpression());
    }

    @Test
    public void testXorBindsBetweenAndAndOr() throws JSQLParserException {
        // MySQL: XOR sits between AND and OR
        OrExpression or = Assertions.assertInstanceOf(OrExpression.class,
                CCJSqlParserUtil.parseExpression("1 OR 1 XOR 1", false,
                        parser -> parser.withDialect(Dialect.MYSQL)));
        Assertions.assertInstanceOf(XorExpression.class, or.getRightExpression());

        XorExpression xor = Assertions.assertInstanceOf(XorExpression.class,
                CCJSqlParserUtil.parseExpression("1 XOR 1 AND 1", false,
                        parser -> parser.withDialect(Dialect.MYSQL)));
        Assertions.assertInstanceOf(AndExpression.class, xor.getRightExpression());
    }

    @Test
    public void testAndedOrKeepsItsGrouping() throws JSQLParserException {
        PlainSelect select = (PlainSelect) CCJSqlParserUtil
                .parse("SELECT * FROM t WHERE a = 1 OR b = 2");
        select.setWhere(new AndExpression(select.getWhere(),
                CCJSqlParserUtil.parseCondExpression("tenant_id = 42")));

        String expected = "SELECT * FROM t WHERE (a = 1 OR b = 2) AND tenant_id = 42";
        Assertions.assertEquals(expected, select.toString());

        StringBuilder builder = new StringBuilder();
        select.accept(new StatementDeParser(builder), null);
        Assertions.assertEquals(expected, builder.toString());

        PlainSelect reparsed = (PlainSelect) CCJSqlParserUtil.parse(select.toString());
        Assertions.assertInstanceOf(AndExpression.class, reparsed.getWhere());
    }

    @Test
    public void testOperandsBindingLooserAreParenthesized() throws JSQLParserException {
        Expression or = CCJSqlParserUtil.parseCondExpression("a OR b");
        Assertions.assertEquals("(a OR b) AND c",
                new AndExpression(or, new Column("c")).toString());
        Assertions.assertEquals("c AND (a OR b)",
                new AndExpression(new Column("c"), or).toString());
        Assertions.assertEquals("(a OR b) = c",
                new EqualsTo().withLeftExpression(or).withRightExpression(new Column("c"))
                        .toString());
        Assertions.assertEquals("(a OR b) & c",
                new BitwiseAnd(or, new Column("c")).toString());

        Expression sum = CCJSqlParserUtil.parseExpression("1 + 2");
        Assertions.assertEquals("(1 + 2) * 3",
                new Multiplication(sum, new LongValue(3)).toString());
        Assertions.assertEquals("(1 + 2) ** 3",
                new Exponentiation(sum, new LongValue(3)).toString());
    }

    @Test
    public void testOperandsBindingAtLeastAsTightlyStayFlat() throws JSQLParserException {
        Expression and = CCJSqlParserUtil.parseCondExpression("a AND b");
        Assertions.assertEquals("a AND b OR c", new OrExpression(and, new Column("c")).toString());

        // OR and XOR share one left associative level outside Dialect.MYSQL
        Expression or = CCJSqlParserUtil.parseCondExpression("a OR b");
        Assertions.assertEquals("a OR b XOR c",
                new XorExpression(or, new Column("c")).toString());

        Expression product = CCJSqlParserUtil.parseExpression("2 * 3");
        Assertions.assertEquals("1 + 2 * 3", new Addition(new LongValue(1), product).toString());
        Assertions.assertEquals("2 * 3 + 1", new Addition(product, new LongValue(1)).toString());

        Expression sum = CCJSqlParserUtil.parseExpression("1 + 2");
        Assertions.assertEquals("1 + 2 & 3", new BitwiseAnd(sum, new LongValue(3)).toString());

        Expression distance = CCJSqlParserUtil.parseExpression("a <-> b");
        Assertions.assertEquals("a <-> b & c",
                new BitwiseAnd(distance, new Column("c")).toString());
    }

    @Test
    public void testRightOperandOfTheSameLevelKeepsItsGrouping() throws JSQLParserException {
        Expression sum = CCJSqlParserUtil.parseExpression("20 + 5");
        Assertions.assertEquals("100 - (20 + 5)",
                new Subtraction().withLeftExpression(new LongValue(100)).withRightExpression(sum)
                        .toString());
        Assertions.assertEquals("10 - (5 - 2)",
                new Subtraction(new LongValue(10), CCJSqlParserUtil.parseExpression("5 - 2"))
                        .toString());

        Expression product = CCJSqlParserUtil.parseExpression("5 * 2");
        Assertions.assertEquals("100 / (5 * 2)",
                new Division().withLeftExpression(new LongValue(100)).withRightExpression(product)
                        .toString());
        Assertions.assertEquals("100 / (10 / 2)",
                new Division(new LongValue(100), CCJSqlParserUtil.parseExpression("10 / 2"))
                        .toString());
        Assertions.assertEquals("7 * (5 % 3)",
                new Multiplication(new LongValue(7), CCJSqlParserUtil.parseExpression("5 % 3"))
                        .toString());

        // a % inside the operand changes the result, so * within * is parenthesized too
        Expression moduloProduct = new Multiplication(
                new Modulo(new Column("b"), new Column("c")), new Column("d"));
        Assertions.assertEquals("a * (b % c * d)",
                new Multiplication(new Column("a"), moduloProduct).toString());

        PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse("SELECT 1 FROM t");
        select.setWhere(new EqualsTo().withLeftExpression(new Column("a"))
                .withRightExpression(new Subtraction(new LongValue(100), sum)));
        StringBuilder builder = new StringBuilder();
        select.accept(new StatementDeParser(builder), null);
        Assertions.assertEquals("SELECT 1 FROM t WHERE a = 100 - (20 + 5)", builder.toString());
    }

    @Test
    public void testRightOperandOfAnAdditiveChainStaysFlat() throws JSQLParserException {
        Assertions.assertEquals("1 + 2 + 3",
                new Addition(new LongValue(1), CCJSqlParserUtil.parseExpression("2 + 3"))
                        .toString());
        Assertions.assertEquals("1 + 2 - 3",
                new Addition(new LongValue(1), CCJSqlParserUtil.parseExpression("2 - 3"))
                        .toString());

        Expression and = CCJSqlParserUtil.parseCondExpression("b AND c");
        Assertions.assertEquals("a AND b AND c",
                new AndExpression(new Column("a"), and).toString());
        Expression or = CCJSqlParserUtil.parseCondExpression("b OR c");
        Assertions.assertEquals("a OR b OR c", new OrExpression(new Column("a"), or).toString());
    }

    @Test
    public void testParsedStatementsStillDeparseUnchanged() throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE a = 1 OR b = 2 AND c = 3");
        TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t WHERE (a = 1 OR b = 2) AND c = 3");
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT 1 + 2 * 3 - 4 / 5 % 6 FROM t");
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT a & b | c << d >> e FROM t");
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT a + b * c ^ d FROM t");
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT * FROM t WHERE a = b + c * d");
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT 100 - (20 + 5) FROM t");
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT 100 / (5 * 2) FROM t");
    }
}

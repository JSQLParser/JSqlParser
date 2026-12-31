/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.parser;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.sf.jsqlparser.JSQLParserException;
import org.junit.jupiter.api.Test;

/**
 * Deeply nested input recurses once per nesting level in the generated parser, so a few KB of
 * crafted SQL used to overflow the JVM stack (StackOverflowError) instead of failing as a parse
 * error. Feature.maxParseDepth bounds that recursion; these tests pin the bound for the main
 * nesting shapes and the opt-out for callers who run with a larger stack.
 */
public class MaxParseDepthTest {

    private static String nestedParentheses(int depth) {
        return "SELECT " + "(".repeat(depth) + "1" + ")".repeat(depth);
    }

    private static void assertRejectedAsParseError(String sql) {
        JSQLParserException ex = assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse(sql));
        StringBuilder chain = new StringBuilder();
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            chain.append(cause).append('\n');
            assertTrue(!(cause instanceof StackOverflowError),
                    "deep nesting must not overflow the stack: " + chain);
        }
        assertTrue(chain.toString().contains("Maximum parse depth"),
                "expected a max-depth parse error, got: " + chain);
    }

    @Test
    void deeplyNestedParenthesesAreRejected() {
        assertRejectedAsParseError(nestedParentheses(10000));
    }

    @Test
    void deeplyNestedFunctionCallsAreRejected() {
        assertRejectedAsParseError("SELECT " + "abs(".repeat(10000) + "1" + ")".repeat(10000));
    }

    @Test
    void deeplyNestedCaseExpressionsAreRejected() {
        assertRejectedAsParseError("SELECT " + "CASE WHEN 1 = 1 THEN ".repeat(10000) + "1"
                + " END".repeat(10000));
    }

    @Test
    void deeplyNestedSubSelectsAreRejected() {
        assertRejectedAsParseError(
                "SELECT * FROM " + "(SELECT * FROM ".repeat(10000) + "t" + ")".repeat(10000));
    }

    @Test
    void parseAstRejectsInsteadOfOverflowing() {
        // parseAST catches Exception only, so a StackOverflowError used to escape raw here
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parseAST(nestedParentheses(10000)));
    }

    @Test
    void moderateNestingStillParses() throws Exception {
        assertNotNull(CCJSqlParserUtil.parse(nestedParentheses(100)));
        assertNotNull(CCJSqlParserUtil.parse(
                "SELECT CASE WHEN a = 1 THEN abs(-1) ELSE (1 + 2) * 3 END FROM t "
                        + "WHERE x IN (SELECT x FROM u)"));
    }

    @Test
    void sequentialExpressionsDoNotAccumulateDepth() throws Exception {
        StringBuilder sql = new StringBuilder("SELECT ");
        for (int i = 0; i < 2000; i++) {
            sql.append("abs(").append(i).append("), ");
        }
        sql.append("1");
        assertNotNull(CCJSqlParserUtil.parse(sql.toString()));
    }

    @Test
    void limitCanBeRaisedOrDisabled() throws Exception {
        assertNotNull(CCJSqlParserUtil.parse(nestedParentheses(300),
                parser -> parser.withMaxParseDepth(-1)));
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(
                nestedParentheses(100), parser -> parser.withMaxParseDepth(10)));
    }
}

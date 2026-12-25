/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.BinaryExpression;
import net.sf.jsqlparser.expression.operators.arithmetic.Addition;
import net.sf.jsqlparser.expression.operators.arithmetic.Concat;
import net.sf.jsqlparser.parser.CCJSqlParserManager;
import net.sf.jsqlparser.statement.select.Select;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class ConnectExpressionsVisitorTest {

    private final CCJSqlParserManager parserManager = new CCJSqlParserManager();

    @Test
    public void testVisit_PlainSelect_concat() throws JSQLParserException {
        String sql = "select a,b,c from test";
        Select select = (Select) parserManager.parse(new StringReader(sql));
        ConnectExpressionsVisitor<Void> instance = new ConnectExpressionsVisitor<>() {
            @Override
            protected BinaryExpression createBinaryExpression() {
                return new Concat();
            }
        };
        select.accept(instance, null);

        assertEquals("SELECT a || b || c AS expr FROM test", select.toString());
    }

    @Test
    public void testVisit_PlainSelect_addition() throws JSQLParserException {
        String sql = "select a,b,c from test";
        Select select = (Select) parserManager.parse(new StringReader(sql));
        ConnectExpressionsVisitor<Void> instance = new ConnectExpressionsVisitor<>("testexpr") {
            @Override
            protected BinaryExpression createBinaryExpression() {
                return new Addition();
            }
        };
        select.accept(instance, null);

        assertEquals("SELECT a + b + c AS testexpr FROM test", select.toString());
    }

    @Test
    public void testVisit_SetOperationList_concat() throws JSQLParserException {
        String sql = "select a,b from test1 union select c,d from test2";
        Select select = (Select) parserManager.parse(new StringReader(sql));
        ConnectExpressionsVisitor<Void> instance = new ConnectExpressionsVisitor<>() {
            @Override
            protected BinaryExpression createBinaryExpression() {
                return new Concat();
            }
        };
        select.accept(instance, null);

        assertEquals(
                "SELECT a || b AS expr FROM test1 UNION SELECT c || d AS expr FROM test2",
                select.toString());
    }

    @Test
    public void testVisit_PlainSelect_visitorReused() throws JSQLParserException {
        ConnectExpressionsVisitor<Void> instance = new ConnectExpressionsVisitor<>() {
            @Override
            protected BinaryExpression createBinaryExpression() {
                return new Concat();
            }
        };
        Select first = (Select) parserManager.parse(new StringReader("select a,b from test1"));
        first.accept(instance, null);
        Select second = (Select) parserManager.parse(new StringReader("select c,d from test2"));
        second.accept(instance, null);

        assertEquals("SELECT a || b AS expr FROM test1", first.toString());
        assertEquals("SELECT c || d AS expr FROM test2", second.toString());
    }

    @Test
    public void testVisit_PlainSelect_manyItemsIsLinear() throws JSQLParserException {
        int itemCount = 200000;
        StringBuilder sql = new StringBuilder("select ");
        for (int i = 0; i < itemCount; i++) {
            if (i > 0) {
                sql.append(',');
            }
            sql.append('c').append(i);
        }
        sql.append(" from test");
        Select select = (Select) parserManager.parse(new StringReader(sql.toString()));
        ConnectExpressionsVisitor<Void> instance = new ConnectExpressionsVisitor<>() {
            @Override
            protected BinaryExpression createBinaryExpression() {
                return new Concat();
            }
        };
        // itemsExpr is a LinkedList; connecting the items used to index it by position (get(i)),
        // which is O(n^2) in the number of select items.
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> select.accept(instance, null));
        assertEquals(1, select.getPlainSelect().getSelectItems().size());
    }
}

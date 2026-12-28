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
import net.sf.jsqlparser.parser.CCJSqlParserManager;
import net.sf.jsqlparser.statement.select.Select;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.StringReader;
import java.time.Duration;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class AddAliasesVisitorTest {

    private final CCJSqlParserManager parserManager = new CCJSqlParserManager();

    /**
     * Test of visit method, of class AddAliasesVisitor.
     */
    @Test
    public void testVisit_PlainSelect() throws JSQLParserException {
        String sql = "select a,b,c from test";
        Select select = (Select) parserManager.parse(new StringReader(sql));
        final AddAliasesVisitor<Void> instance = new AddAliasesVisitor<>();
        select.accept(instance, null);

        assertEquals("SELECT a AS A1, b AS A2, c AS A3 FROM test", select.toString());
    }

    @Test
    public void testVisit_PlainSelect_duplicates() throws JSQLParserException {
        String sql = "select a,b as a1,c from test";
        Select select = (Select) parserManager.parse(new StringReader(sql));
        final AddAliasesVisitor<Void> instance = new AddAliasesVisitor<>();
        select.accept(instance, null);

        assertEquals("SELECT a AS A2, b AS a1, c AS A3 FROM test", select.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"A1", "\"A1\"", "`A1`"})
    public void testExistingAliasIsReserved(String alias) throws JSQLParserException {
        Select select = (Select) assertSqlCanBeParsedAndDeparsed(
                "SELECT a, b AS " + alias + " FROM t");
        select.accept(new AddAliasesVisitor<Void>(), null);

        assertEquals("SELECT a AS A2, b AS " + alias + " FROM t", select.toString());
    }

    @Test
    public void testQuotedAliasIsReservedIgnoringCase() throws JSQLParserException {
        Select select = (Select) assertSqlCanBeParsedAndDeparsed("SELECT a, b AS \"a1\", c FROM t");
        select.accept(new AddAliasesVisitor<Void>(), null);

        assertEquals("SELECT a AS A2, b AS \"a1\", c AS A3 FROM t", select.toString());
    }

    @Test
    public void testQuotedAliasWithCustomPrefix() throws JSQLParserException {
        Select select = (Select) assertSqlCanBeParsedAndDeparsed("SELECT a, b AS \"col1\" FROM t");
        final AddAliasesVisitor<Void> instance = new AddAliasesVisitor<>();
        instance.setPrefix("col");
        select.accept(instance, null);

        assertEquals("SELECT a AS COL2, b AS \"col1\" FROM t", select.toString());
    }

    @Test
    public void testWildcardsDoNotReceiveOrConsumeAliases() throws JSQLParserException {
        Select select = (Select) assertSqlCanBeParsedAndDeparsed(
                "SELECT *, t.*, COUNT(*) OVER (), t.id AS a1 FROM t");

        select.accept(new AddAliasesVisitor<Void>(), null);

        String expected = "SELECT *, t.*, COUNT(*) OVER () AS A2, t.id AS a1 FROM t";
        assertEquals(expected, select.toString());
        assertSqlCanBeParsedAndDeparsed(expected);
    }

    @Test
    public void testVisit_PlainSelect_expression() throws JSQLParserException {
        String sql = "select 3+4 from test";
        Select select = (Select) parserManager.parse(new StringReader(sql));
        final AddAliasesVisitor<Void> instance = new AddAliasesVisitor<>();
        select.accept(instance, null);

        assertEquals("SELECT 3 + 4 AS A1 FROM test", select.toString());
    }

    /**
     * Test of visit method, of class AddAliasesVisitor.
     */
    @Test
    public void testVisit_SetOperationList() throws JSQLParserException {
        String sql = "select 3+4 from test union select 7+8 from test2";
        Select setOpList = (Select) parserManager.parse(new StringReader(sql));
        final AddAliasesVisitor<Void> instance = new AddAliasesVisitor<>();
        setOpList.accept(instance, null);

        assertEquals("SELECT 3 + 4 AS A1 FROM test UNION SELECT 7 + 8 AS A1 FROM test2",
                setOpList.toString());
    }

    @Test
    public void testManySelectItemsDoNotScaleQuadratically() throws JSQLParserException {
        // Generated aliases were checked against the already-used ones with a linear
        // LinkedList.contains, so adding aliases to a select with m items cost O(m^2).
        final int m = 50000;
        final StringBuilder sb = new StringBuilder("SELECT ");
        for (int i = 0; i < m; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("c").append(i);
        }
        sb.append(" FROM t");

        // Parsing is left outside the timed region; only the alias walk is measured.
        final Select select = (Select) parserManager.parse(new StringReader(sb.toString()));
        assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> select.accept(new AddAliasesVisitor<>(), null));
    }
}

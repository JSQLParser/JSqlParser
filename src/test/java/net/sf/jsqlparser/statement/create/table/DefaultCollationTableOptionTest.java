/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.AlterExpressionTableOption;
import net.sf.jsqlparser.statement.alter.AlterOperation;
import net.sf.jsqlparser.util.deparser.StatementDeParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Oracle's DEFAULT COLLATION table option of CREATE TABLE and ALTER TABLE. */
class DefaultCollationTableOptionTest {
    private static Statement parse(String sql) throws Exception {
        return CCJSqlParserUtil.parse(sql, p -> p.withDialect(Dialect.ORACLE));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CREATE TABLE t (a VARCHAR2 (10)) DEFAULT COLLATION BINARY_CI",
            "CREATE TABLE t (a VARCHAR2 (10) COLLATE BINARY_AI) DEFAULT COLLATION USING_NLS_COMP",
            "ALTER TABLE t DEFAULT COLLATION BINARY_CI",
            "ALTER TABLE t default collation binary_ci"
    })
    void printsTheOptionAsWritten(String sql) throws Exception {
        Statement statement = parse(sql);
        assertEquals(sql, statement.toString());
        StringBuilder deparsed = new StringBuilder();
        statement.accept(new StatementDeParser(deparsed), null);
        assertEquals(sql, deparsed.toString());
        assertEquals(sql, CCJSqlParserUtil.parse(sql).toString());
    }

    @Test
    void readsACollateOptionInCreateTable() throws Exception {
        CreateTable table =
                (CreateTable) parse("CREATE TABLE t (a VARCHAR2(10)) DEFAULT COLLATION BINARY_CI");
        TableOption option = table.getTableOption(TableOption.Kind.COLLATE).orElseThrow();
        assertEquals("DEFAULT COLLATION", option.getName());
        assertEquals("BINARY_CI", option.getValue());
        assertEquals("[DEFAULT, COLLATION, BINARY_CI]", table.getTableOptionsStrings().toString());
    }

    @Test
    void readsACollateOptionInAlterTable() throws Exception {
        Alter alter = (Alter) parse("ALTER TABLE t DEFAULT COLLATION USING_NLS_COMP");
        AlterExpression expression = alter.getAlterExpressions().get(0);
        assertEquals(AlterOperation.SET_TABLE_OPTION, expression.getOperation());
        assertNull(expression.getOptionalSpecifier());
        TableOption option =
                ((AlterExpressionTableOption) expression).getStructuredTableOption();
        assertEquals(TableOption.Kind.COLLATE, option.getKind());
        assertEquals("USING_NLS_COMP", option.getValue());
    }

    @Test
    void leavesTheDefaultOfAColumnAlone() throws Exception {
        Alter alter = (Alter) parse("ALTER TABLE t MODIFY (a DEFAULT 'x')");
        assertEquals(AlterOperation.MODIFY, alter.getAlterExpressions().get(0).getOperation());
    }
}

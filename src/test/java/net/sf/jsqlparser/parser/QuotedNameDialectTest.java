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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.show.MySqlShowStatement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Only BigQuery holds a qualified name in one pair of backticks. */
class QuotedNameDialectTest {

    private static final String BACKTICKS = "SELECT `a.b`, `t.x`.`c.d` FROM `s.t`";

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = "BIGQUERY", mode = EnumSource.Mode.EXCLUDE)
    void backticksKeepTheirDots(Dialect dialect) throws JSQLParserException {
        PlainSelect select = (PlainSelect) parse(BACKTICKS, dialect);

        Column column = select.getSelectItem(0).getExpression(Column.class);
        assertEquals("`a.b`", column.getColumnName());
        assertNull(column.getTable());

        column = select.getSelectItem(1).getExpression(Column.class);
        assertEquals("`c.d`", column.getColumnName());
        assertEquals("`t.x`", column.getTable().getName());
        assertNull(column.getTable().getSchemaName());

        Table table = (Table) select.getFromItem();
        assertEquals("`s.t`", table.getName());
        assertNull(table.getSchemaName());

        assertEquals(BACKTICKS, select.toString());
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = "BIGQUERY")
    void bigQuerySplitsBackticks(Dialect dialect) throws JSQLParserException {
        assertSplit((PlainSelect) parse("SELECT `s.t`.id FROM `d.s.t`", dialect));
    }

    @Test
    void withoutDialectBackticksAreSplit() throws JSQLParserException {
        assertSplit((PlainSelect) CCJSqlParserUtil.parse("SELECT `s.t`.id FROM `d.s.t`"));
    }

    @Test
    void withoutDialectDoubleQuotesKeepTheirDots() throws JSQLParserException {
        String sql = "SELECT \"Int. Smoothing\" structure_different FROM \"s.t\"";
        PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse(sql);
        Column column = select.getSelectItem(0).getExpression(Column.class);
        assertEquals("\"Int. Smoothing\"", column.getColumnName());
        assertNull(column.getTable());
        assertEquals(sql, select.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SHOW PROCEDURE CODE `a.b`",
            "SHOW PROCEDURE CODE `d.b`.`a.b`",
            "GRANT SELECT (`a.b`, c) ON `d.b`.`t.x` TO 'u'@'h'",
            "INSERT INTO `s.t` (`a.b`) VALUES (1)",
            "UPDATE `s.t` SET `a.b` = 1 WHERE `c.d` = 2",
            "DELETE FROM `s.t` WHERE `a.b` = 1"})
    void mySqlStatementsKeepTheirDots(String sql) throws JSQLParserException {
        assertEquals(sql, parse(sql, Dialect.MYSQL).toString());
    }

    @Test
    void mySqlShowRoutineNames() throws JSQLParserException {
        Table routine = ((MySqlShowStatement) parse("SHOW FUNCTION CODE `d.b`.`a.b`",
                Dialect.MYSQL)).getRoutineName();
        assertEquals("`a.b`", routine.getName());
        assertEquals("`d.b`", routine.getSchemaName());
    }

    private static void assertSplit(PlainSelect select) {
        Column column = select.getSelectItem(0).getExpression(Column.class);
        assertEquals("id", column.getColumnName());
        assertEquals("t", column.getUnquotedTableName());
        assertEquals("s", column.getUnquotedSchemaName());
        Table table = (Table) select.getFromItem();
        assertEquals("d", table.getUnquotedDatabaseName());
        assertEquals("s", table.getUnquotedSchemaName());
        assertEquals("t", table.getUnquotedName());
    }

    private static Statement parse(String sql, Dialect dialect) throws JSQLParserException {
        return CCJSqlParserUtil.parse(sql, parser -> parser.withDialect(dialect));
    }
}

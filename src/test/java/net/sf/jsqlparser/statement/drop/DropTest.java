/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.drop;

import java.io.StringReader;
import java.util.List;
import java.util.stream.Collectors;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserManager;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.CascadeBehavior;
import net.sf.jsqlparser.statement.PurgeStatement;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import static net.sf.jsqlparser.test.TestUtils.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

public class DropTest {

    private final CCJSqlParserManager parserManager = new CCJSqlParserManager();

    @Test
    public void testDrop() throws JSQLParserException {
        String statement = "DROP TABLE mytab";
        Drop parsed = (Drop) parserManager.parse(new StringReader(statement));
        assertEquals("TABLE", parsed.getType());
        assertEquals("mytab", parsed.getName().getFullyQualifiedName());
        assertEquals(statement, "" + parsed);
        Drop created = new Drop().withType("TABLE").withName(new Table("mytab"));
        assertDeparse(created, statement);
        assertEqualsObjectTree(parsed, created);
    }

    @Test
    public void testDropIndex() throws JSQLParserException {
        String statement = "DROP INDEX myindex CASCADE";
        Drop parsed = (Drop) parserManager.parse(new StringReader(statement));
        assertEquals("INDEX", parsed.getType());
        assertEquals("myindex", parsed.getName().getFullyQualifiedName());
        assertEquals("CASCADE", parsed.getParameters().get(0));
        assertEquals(statement, "" + parsed);
        Drop created = new Drop().withType("INDEX").withName(new Table("myindex"))
                .withBehavior(CascadeBehavior.CASCADE);
        assertDeparse(created, statement);
        assertEqualsObjectTree(parsed, created);
    }

    @Test
    public void testDropIndexOnTable() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP INDEX idx ON abc");
    }

    @Test
    public void testDropIndexOnQualifiedTable() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP INDEX idx ON qual.tbl");
    }

    @Test
    public void testDropIndexOnDoubleQualifiedTable() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP INDEX idx ON dbl.qual.tbl");
    }

    @Test
    public void testDrop2() throws JSQLParserException {
        Drop drop = (Drop) parserManager.parse(new StringReader("DROP TABLE \"testtable\""));
        assertEquals("TABLE", drop.getType());
        assertEquals("\"testtable\"", drop.getName().getFullyQualifiedName());
    }

    @Test
    public void testDropIfExists() throws JSQLParserException {
        String statement = "DROP TABLE IF EXISTS my_table";
        Statement parsed = assertSqlCanBeParsedAndDeparsed(statement);
        Drop created =
                new Drop().withType("TABLE").withIfExists(true).withName(new Table("my_table"));
        assertDeparse(created, statement);
        assertEqualsObjectTree(parsed, created);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DROP MACRO simple", "DROP MACRO IF EXISTS main.named",
            "DROP MACRO TABLE rows_at", "DROP MACRO TABLE IF EXISTS main.\"user rows\""})
    void testDuckDbDropMacroRoundTrip(String statement) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(statement);
    }

    @Test
    void testDuckDbDropTableMacroTypeAndName() throws JSQLParserException {
        Drop drop = (Drop) CCJSqlParserUtil.parse("DROP MACRO TABLE IF EXISTS main.rows_at");
        assertEquals("MACRO TABLE", drop.getType());
        assertEquals("main.rows_at", drop.getName().getFullyQualifiedName());
        assertTrue(drop.isIfExists());
    }

    @Test
    public void testDropRestrictIssue510() throws JSQLParserException {
        String statement = "DROP TABLE TABLE2 RESTRICT";
        Statement parsed = assertSqlCanBeParsedAndDeparsed(statement);
        Drop created = new Drop().withType("TABLE").withName(new Table("TABLE2"))
                .withBehavior(CascadeBehavior.RESTRICT);
        assertDeparse(created, statement);
        assertEqualsObjectTree(parsed, created);
    }

    @Test
    public void testDropViewIssue545() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP VIEW myview");
    }

    @Test
    public void testDropViewIssue545_2() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP VIEW IF EXISTS myview");
    }

    @Test
    public void testDropMaterializedView() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP MATERIALIZED VIEW myview");
    }

    @Test
    public void testDropSchemaIssue855() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP SCHEMA myschema");
        assertSqlCanBeParsedAndDeparsed("DROP SCHEMA unnamed.myschema");
    }

    @Test
    public void testDropSequence() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP SEQUENCE mysequence");
    }

    @Test
    public void testOracleMultiColumnDrop() throws JSQLParserException {
        // assertSqlCanBeParsedAndDeparsed("ALTER TABLE foo DROP (bar, baz)");
        assertSqlCanBeParsedAndDeparsed("ALTER TABLE foo DROP (bar, baz) CASCADE");
    }

    @Test
    public void testUniqueFunctionDrop() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP FUNCTION myFunc");
    }

    @Test
    public void testZeroArgDropFunction() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP FUNCTION myFunc()");
    }

    @Test
    public void testDropFunctionWithSimpleType() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP FUNCTION myFunc(integer, varchar)");
    }

    @Test
    public void testDropFunctionWithNameAndType() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP FUNCTION myFunc(amount integer, name varchar)");
    }

    @Test
    public void testDropFunctionWithNameAndParameterizedType() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP FUNCTION myFunc(amount integer, name varchar(255))");
    }

    @Test
    void dropTemporaryTableTestIssue1712() throws JSQLParserException {
        String sqlStr = "drop temporary table if exists tmp_MwYT8N0z";
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    public void testDropIndexAlgorithmAndLockOptionsIssue2490() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("DROP INDEX i15 ON t ALGORITHM = INPLACE LOCK = NONE");
        assertSqlCanBeParsedAndDeparsed("DROP INDEX i16 ON t ALGORITHM INPLACE");
        assertSqlCanBeParsedAndDeparsed("DROP INDEX i17 ON t LOCK = NONE");
    }

    @Test
    public void testDropTableFollowedByLockTableIssue2490() throws JSQLParserException {
        // LOCK must not be swallowed as a DROP argument when it starts the next statement.
        Statements statements = CCJSqlParserUtil.parseStatements(
                "DROP TABLE t1; LOCK TABLE t2 IN SHARE MODE;");
        assertEquals(2, statements.size());
    }

    @Test
    public void testMySqlDropObjectTypes() throws JSQLParserException {
        Drop database = (Drop) assertSqlCanBeParsedAndDeparsed(
                "DROP DATABASE IF EXISTS database_1");
        assertEquals(Drop.ObjectType.DATABASE, database.getObjectType());

        Drop procedure = (Drop) assertSqlCanBeParsedAndDeparsed(
                "DROP PROCEDURE IF EXISTS procedure_1");
        assertEquals(Drop.ObjectType.PROCEDURE, procedure.getObjectType());

        Drop trigger = (Drop) assertSqlCanBeParsedAndDeparsed(
                "DROP TRIGGER IF EXISTS schema_1.trigger_1");
        assertEquals(Drop.ObjectType.TRIGGER, trigger.getObjectType());
        assertEquals("schema_1.trigger_1", trigger.getName().getFullyQualifiedName());
    }

    @Test
    public void testMySqlDropMultipleTables() throws JSQLParserException {
        String sql = "DROP TABLE IF EXISTS table_1, table_2, table_3 RESTRICT";
        Drop drop = (Drop) assertSqlCanBeParsedAndDeparsed(sql);

        assertEquals(List.of("table_1", "table_2", "table_3"), drop.getNames().stream()
                .map(Table::getFullyQualifiedName).collect(Collectors.toList()));
        assertEquals("table_1", drop.getName().getFullyQualifiedName());
        assertEquals(List.of("RESTRICT"), drop.getParameters());

        assertDeparse(new Drop().withObjectType(Drop.ObjectType.TABLE).withIfExists(true)
                .withNames(List.of(new Table("table_1"), new Table("table_2"),
                        new Table("table_3")))
                .addParameters("RESTRICT"), sql);
    }

    @Test
    public void testMySqlDropMultipleViews() throws JSQLParserException {
        Drop drop = (Drop) assertSqlCanBeParsedAndDeparsed(
                "DROP VIEW IF EXISTS view_1, view_2 CASCADE");

        assertEquals(Drop.ObjectType.VIEW, drop.getObjectType());
        assertEquals(List.of("view_1", "view_2"), drop.getNames().stream()
                .map(Table::getFullyQualifiedName).collect(Collectors.toList()));
        assertEquals(List.of("CASCADE"), drop.getParameters());
    }

    @ParameterizedTest
    @CsvSource(value = {"DROP TABLE hr.emp CASCADE CONSTRAINTS|CASCADE,CONSTRAINTS",
            "DROP TABLE emp PURGE|PURGE",
            "DROP TABLE emp CASCADE CONSTRAINTS PURGE|CASCADE,CONSTRAINTS,PURGE",
            "DROP VIEW emp_view CASCADE CONSTRAINTS|CASCADE,CONSTRAINTS"}, delimiter = '|')
    void testOracleDropOptions(String sql, String parameters) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql, false,
                parser -> parser.withDialect(Dialect.ORACLE));
        Drop drop = (Drop) assertSqlCanBeParsedAndDeparsed(sql);

        assertEquals(List.of(parameters.split(",")), drop.getParameters());
        assertNull(drop.getBehavior());
    }

    @Test
    void testOracleDropOptionsInScript() throws JSQLParserException {
        Statements statements = CCJSqlParserUtil.parseStatements(
                "DROP TABLE emp CASCADE CONSTRAINTS; DROP TABLE dept PURGE; PURGE TABLE dept;");

        assertEquals(3, statements.size());
        assertInstanceOf(PurgeStatement.class, statements.get(2));
    }
}

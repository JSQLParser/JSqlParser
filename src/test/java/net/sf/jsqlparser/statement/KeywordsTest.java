/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2021 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement;

import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.AnalyticExpression;
import net.sf.jsqlparser.expression.ConnectByPriorOperator;
import net.sf.jsqlparser.expression.JsonAggregateOnNullType;
import net.sf.jsqlparser.expression.JsonFunction;
import net.sf.jsqlparser.expression.TernaryExpression;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.RowConstructor;
import net.sf.jsqlparser.expression.RowPatternFunction;
import net.sf.jsqlparser.expression.WindowElement;
import net.sf.jsqlparser.expression.WindowOffset;
import net.sf.jsqlparser.expression.XMLSerializeExpr;
import net.sf.jsqlparser.statement.piped.FromQuery;
import net.sf.jsqlparser.statement.piped.SelectPipeOperator;
import net.sf.jsqlparser.expression.NotExpression;
import net.sf.jsqlparser.expression.MapExpression;
import net.sf.jsqlparser.expression.JdbcNamedParameter;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.expression.operators.relational.IsNullExpression;
import net.sf.jsqlparser.expression.operators.relational.LikeExpression;
import net.sf.jsqlparser.expression.operators.relational.ExistsExpression;
import net.sf.jsqlparser.expression.operators.relational.IsUnknownExpression;
import net.sf.jsqlparser.expression.operators.relational.SupportsOldOracleJoinSyntax;
import net.sf.jsqlparser.expression.operators.conditional.XorExpression;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParser;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.parser.ParserKeywordsUtils;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.AlterOperation;
import net.sf.jsqlparser.statement.create.index.CreateIndex;
import net.sf.jsqlparser.statement.create.schema.CreateSchema;
import net.sf.jsqlparser.statement.create.table.CreateTable;
import net.sf.jsqlparser.statement.create.table.ExcludeConstraint;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.drop.Drop;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.MySqlSelectModifier;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.SampleClause;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.statement.truncate.Truncate;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that all non-reserved keywords can be used as unquoted identifiers (schema, table,
 * column, alias, function names).
 *
 * @author <a href="mailto:andreas@manticore-projects.com">Andreas Reichel</a>
 */
public class KeywordsTest {

    public static Stream<String> nonReservedKeywords() {
        return ParserKeywordsUtils.getNonReservedKeywords().stream();
    }

    @ParameterizedTest(name = "Keyword {0}")
    @MethodSource("nonReservedKeywords")
    public void testRelObjectNameWithoutValue(String keyword) throws JSQLParserException {
        String sqlStr = String.format("SELECT %1$s.%1$s AS %1$s from %1$s.%1$s AS %1$s", keyword);
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @ParameterizedTest(name = "Keyword {0}")
    @MethodSource("nonReservedKeywords")
    public void testRelObjectNameExt(String keyword) throws JSQLParserException {
        String sqlStr = String.format(
                "SELECT %1$s.%1$s.%1$s \"%1$s\" from %1$s \"%1$s\" ORDER BY %1$s ", keyword);
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    public void testCombinedTokenKeywords() throws JSQLParserException {
        String sqlStr = "SELECT current_date(3)";
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    // #2473: GROUPS is a non-reserved keyword in PostgreSQL and must stay usable as an
    // identifier, although it also introduces the GROUPS window frame unit.
    @Test
    public void testGroupsAsIdentifier() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("SELECT groups FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM groups", true);
        assertSqlCanBeParsedAndDeparsed("SELECT a AS groups FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("SELECT a groups FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("CREATE TABLE mytable (groups INT)", true);
    }

    // sample and extend are non-reserved in the common dialects and reach the
    // parser as ordinary table and column names in downstream rewriting tools.
    @Test
    public void testSampleExtendAsIdentifier() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("SELECT sample, extend FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("SELECT mytable.extend FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM mytable WHERE extend = 'x'", true);
        assertSqlCanBeParsedAndDeparsed("UPDATE mytable SET sample = 1, extend = 'x' WHERE id = 1",
                true);
        assertSqlCanBeParsedAndDeparsed("INSERT INTO mytable (sample, extend) VALUES (1, 'x')",
                true);
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM sample", true);
        assertSqlCanBeParsedAndDeparsed("DELETE FROM sample WHERE extend = 'x'", true);
        assertSqlCanBeParsedAndDeparsed("INSERT INTO sample (extend) VALUES ('x')", true);
        assertSqlCanBeParsedAndDeparsed("SELECT a AS sample, b AS extend FROM mytable", true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"exists", "sample", "extend", "SaMpLe", "ExTeNd"})
    void testSampleExtendImplicitAliases(String keyword) throws JSQLParserException {
        // keyword is a non-reserved keyword in the common dialects and reaches the
        // parser as an ordinary column name in downstream rewriting tools.
        assertSqlCanBeParsedAndDeparsed("SELECT " + keyword + " FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("SELECT mytable.\" + keyword + \" FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM mytable WHERE \" + keyword + \" = 1", true);
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM mytable ORDER BY \" + keyword + \"", true);
        assertSqlCanBeParsedAndDeparsed("UPDATE mytable SET \" + keyword + \" = 1 WHERE id = 1",
                true);
        assertSqlCanBeParsedAndDeparsed("INSERT INTO mytable (\" + keyword + \") VALUES (1)", true);
        assertSqlCanBeParsedAndDeparsed("SELECT a AS \" + keyword + \" FROM mytable", true);
    }

    // the guarded keyword form keeps its operator meaning
    @Test
    public void testExistsPredicateStaysPredicate() throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT EXISTS (SELECT 1 FROM x) FROM mytable", true);
        assertInstanceOf(ExistsExpression.class, select.getSelectItem(0).getExpression());
        PlainSelect negated = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM mytable WHERE NOT EXISTS (SELECT 1 FROM x)", true);
        assertInstanceOf(ExistsExpression.class,
                assertInstanceOf(NotExpression.class, negated.getWhere()).getExpression());
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM mytable WHERE EXISTS (SELECT 1 FROM x)",
                true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"exists", "ExIsTs"})
    void testExistsImplicitAliases(String keyword) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT a " + keyword + " FROM mytable " + keyword, true);
        assertEquals(keyword, select.getSelectItem(0).getAlias().getName());
        assertEquals(keyword, select.getFromItem().getAlias().getName());
        assertEquals("a", assertInstanceOf(Column.class,
                select.getSelectItem(0).getExpression()).getColumnName());
    }

    @ParameterizedTest
    @ValueSource(strings = {"exists", "ExIsTs", "sample", "extend", "SaMpLe", "ExTeNd"})
    void testExistsCte(String keyword) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "WITH " + keyword + "(x) AS (SELECT 1) SELECT x FROM " + keyword, true);
        WithItem<?> withItem = select.getWithItemsList().get(0);
        assertEquals(keyword, withItem.getAliasName());
        assertNotNull(withItem.getParenthesedStatement());
        assertNull(withItem.getExpression());
        assertEquals(keyword, assertInstanceOf(Table.class, select.getFromItem()).getName());
        assertSqlCanBeParsedAndDeparsed(
                "WITH RECURSIVE " + keyword + "(x) AS (SELECT 1) SELECT * FROM " + keyword, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"exists", "ExIsTs", "sample", "extend", "SaMpLe", "ExTeNd"})
    void testExistsExpressionContexts(String keyword) throws JSQLParserException {
        PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse(
                "SELECT ALL " + keyword + " FROM mytable");
        assertEquals(keyword, assertInstanceOf(Column.class,
                select.getSelectItem(0).getExpression()).getColumnName());
        assertSqlCanBeParsedAndDeparsed("SELECT CASE " + keyword
                + " WHEN 1 THEN " + keyword + " ELSE 0 END FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("UPDATE " + keyword + " SET a = 1", true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"exists", "ExIsTs", "sample", "extend", "SaMpLe", "ExTeNd"})
    void testExistsTernaryOperand(String keyword) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT flag ? " + keyword + " : 0 FROM mytable", true);
        TernaryExpression ternary = assertInstanceOf(TernaryExpression.class,
                select.getSelectItem(0).getExpression());
        assertEquals(keyword, assertInstanceOf(Column.class, ternary.getThenExpression())
                .getColumnName());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SAMPLE (10)", "SAMPLE BLOCK (10) SEED (1)",
            "SAMPLE 0.1 OFFSET 1000", "USING SAMPLE 10 PERCENT (BERNOULLI)",
            "TABLESAMPLE SYSTEM (10)"})
    void testSampleClauseStaysClause(String clause) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM mytable " + clause, true);
        Table table = assertInstanceOf(Table.class, select.getFromItem());
        assertNull(table.getAlias());
        SampleClause sample = table.getSampleClause();
        assertNotNull(sample);
        assertEquals(" " + clause, sample.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"sample", "extend", "SaMpLe", "ExTeNd"})
    void testSampleExtendPipeExpression(String keyword) throws JSQLParserException {
        FromQuery query = (FromQuery) assertSqlCanBeParsedAndDeparsed(
                "FROM " + keyword + " |> EXTEND " + keyword + " AS x", true);
        SelectPipeOperator operator = assertInstanceOf(SelectPipeOperator.class,
                query.getPipeOperators().get(0));
        assertEquals("EXTEND", operator.getOperatorName());
        assertEquals(keyword, assertInstanceOf(Column.class,
                operator.getSelectItems().get(0).getExpression()).getColumnName());
        assertSqlCanBeParsedAndDeparsed(
                "FROM mytable |> EXTEND " + keyword + "(x) AS x", true);
        PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse(
                "SELECT ALL " + keyword + "(x) FROM mytable");
        assertEquals(keyword, assertInstanceOf(Function.class,
                select.getSelectItem(0).getExpression()).getName());
    }

    @Test
    void testExistsColumnWithOracleJoin() throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM mytable WHERE exists(+) = 1", true);
        EqualsTo equals = assertInstanceOf(EqualsTo.class, select.getWhere());
        assertEquals("exists", assertInstanceOf(Column.class, equals.getLeftExpression())
                .getColumnName());
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_JOIN_RIGHT,
                ((Column) equals.getLeftExpression()).getOldOracleJoinSyntax());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT 1", "VALUES (1)"})
    void testExistsUnparenthesizedSubSelect(String query) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT EXISTS " + query, true, p -> p.withUnparenthesizedSubSelects(true));
        assertInstanceOf(ExistsExpression.class, select.getSelectItem(0).getExpression());
        PlainSelect where = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM mytable WHERE EXISTS " + query, true,
                p -> p.withUnparenthesizedSubSelects(true));
        assertInstanceOf(ExistsExpression.class, where.getWhere());
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "t.a", "[1]", "+1", "(1)", "(+1)", ":arr", "limit", "offset"})
    void testExistsBareOperandStaysPredicate(String operand) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT EXISTS " + operand + " FROM t", true);
        ExistsExpression exists = assertInstanceOf(ExistsExpression.class,
                select.getSelectItem(0).getExpression());
        assertEquals(operand, exists.getRightExpression().toString());
        PlainSelect where = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t WHERE EXISTS " + operand, true);
        assertInstanceOf(ExistsExpression.class, where.getWhere());
    }

    @Test
    void testExistsNamedParameterInTernary() throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT flag ? EXISTS :arr : 0 FROM t", true);
        TernaryExpression ternary = assertInstanceOf(TernaryExpression.class,
                select.getSelectItem(0).getExpression());
        ExistsExpression exists = assertInstanceOf(ExistsExpression.class,
                ternary.getThenExpression());
        assertEquals("arr", assertInstanceOf(JdbcNamedParameter.class,
                exists.getRightExpression()).getName());
    }

    @Test
    void testExistsMapKey() throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT MAP {exists: 1}", true);
        MapExpression map = assertInstanceOf(MapExpression.class,
                select.getSelectItem(0).getExpression());
        assertEquals("exists", assertInstanceOf(Column.class, map.getEntries().get(0).getKey())
                .getColumnName());
    }

    @ParameterizedTest
    @ValueSource(strings = {"IN (1, 2)", "NOT IN (1, 2)"})
    void testExistsColumnInCondition(String suffix) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t WHERE exists " + suffix, true);
        InExpression in = assertInstanceOf(InExpression.class, select.getWhere());
        assertEquals("exists", assertInstanceOf(Column.class, in.getLeftExpression())
                .getColumnName());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ORDER BY id", "ORDER SIBLINGS BY id", "GROUP BY id", "LIMIT 1",
            "LIMIT 1.0", "LIMIT ALL", "LIMIT NULL", "LIMIT ?", "LIMIT $1", "LIMIT :n", "LIMIT &n",
            "OFFSET 1", "OFFSET 1.0", "OFFSET ?", "OFFSET $1", "OFFSET :n", "OFFSET &n"})
    void testExistsColumnBeforeClause(String suffix) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t WHERE exists " + suffix, true);
        assertEquals("exists", assertInstanceOf(Column.class, select.getWhere()).getColumnName());
        if (suffix.startsWith("LIMIT")) {
            assertNotNull(select.getLimit());
            assertEquals(suffix, select.getLimit().toString().trim());
        } else if (suffix.startsWith("OFFSET")) {
            assertNotNull(select.getOffset());
            assertEquals(suffix, select.getOffset().toString().trim());
        }
    }

    @Test
    void testExistsBeforeNestedTernary() throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT flag ? exists : b ? c : d FROM t", true);
        TernaryExpression ternary = assertInstanceOf(TernaryExpression.class,
                select.getSelectItem(0).getExpression());
        assertEquals("exists", assertInstanceOf(Column.class, ternary.getThenExpression())
                .getColumnName());
        assertInstanceOf(TernaryExpression.class, ternary.getElseExpression());
        PlainSelect mapSelect = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT MAP {exists: b ? c : d}", true);
        MapExpression map = assertInstanceOf(MapExpression.class,
                mapSelect.getSelectItem(0).getExpression());
        assertEquals("exists", assertInstanceOf(Column.class, map.getEntries().get(0).getKey())
                .getColumnName());
        assertInstanceOf(TernaryExpression.class, map.getEntries().get(0).getValue());
    }

    // ERRORS introduces Exasol's IMPORT/EXPORT error clauses but is an ordinary name elsewhere,
    // e.g. a DuckDB column holding the errors of an upstream step.
    @Test
    public void testErrorsAsIdentifier() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("SELECT errors FROM mytable", true);
        assertSqlCanBeParsedAndDeparsed("SELECT t.errors AS errors FROM mytable t", true);
        assertSqlCanBeParsedAndDeparsed("WITH errors AS (SELECT 1) SELECT * FROM errors", true);
        assertSqlCanBeParsedAndDeparsed("CREATE TABLE mytable (errors VARCHAR)", true);
    }

    // Dialect-specific clause words (Exasol IMPORT/EXPORT, ClickHouse PREWHERE/SETTINGS, CREATE
    // FUNCTION ... RETURNS) are ordinary names in other dialects, e.g. PostgreSQL or DuckDB.
    @Test
    public void testDialectClauseWordsAsIdentifiers() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(
                "SELECT csv, fbv, file, prewhere, returns, script, settings, verify FROM mytable",
                true);
        assertSqlCanBeParsedAndDeparsed("SELECT t.file, t.settings FROM mytable t", true);
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM settings", true);
        assertSqlCanBeParsedAndDeparsed("WITH file AS (SELECT 1) SELECT * FROM file", true);
        assertSqlCanBeParsedAndDeparsed("CREATE TABLE mytable (csv VARCHAR, settings JSON)", true);
    }

    @Test
    public void testClickHouseClausesAfterTable() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("SELECT a FROM mytable PREWHERE b = 1 WHERE c = 2", true);
        assertSqlCanBeParsedAndDeparsed("SELECT a FROM mytable SETTINGS max_threads = 8", true);
    }

    // MySQL 8.4 and PostgreSQL 18 accept these keywords as unquoted column and table names.
    public static Stream<Arguments> serverKeywordNames() {
        return Stream.of("absent", "any", "between", "current", "exclude", "force", "full",
                "grouping", "if", "import", "offset", "only", "prior", "returning", "set", "some",
                "sql_no_cache", "unbounded", "unknown", "value", "values", "xmlserialize")
                .flatMap(keyword -> Stream.of(Arguments.of(keyword, null),
                        Arguments.of(keyword, Dialect.MYSQL),
                        Arguments.of(keyword, Dialect.POSTGRESQL)));
    }

    private static Statement assertRoundTrip(String sql, Dialect dialect)
            throws JSQLParserException {
        Consumer<CCJSqlParser> consumer = parser -> {
            if (dialect != null) {
                parser.withDialect(dialect);
            }
        };
        Statement statement = assertSqlCanBeParsedAndDeparsed(sql, true, consumer);
        assertEquals(statement.toString(),
                CCJSqlParserUtil.parse(statement.toString(), consumer).toString());
        return statement;
    }

    @ParameterizedTest(name = "{0} ({1})")
    @MethodSource("serverKeywordNames")
    void testServerKeywordAsColumnAndTableName(String keyword, Dialect dialect)
            throws JSQLParserException {
        CreateTable createTable = (CreateTable) assertRoundTrip(
                "CREATE TABLE mytable (id INT, " + keyword + " INT)", dialect);
        assertEquals(keyword, createTable.getColumnDefinitions().get(1).getColumnName());

        Alter alter = (Alter) assertRoundTrip(
                "ALTER TABLE mytable ADD COLUMN " + keyword + " INT", dialect);
        assertEquals(keyword,
                alter.getAlterExpressions().get(0).getColDataTypeList().get(0).getColumnName());

        // A keyword table name made CREATE TABLE fall back to an UnsupportedStatement
        CreateTable namedTable = (CreateTable) assertRoundTrip(
                "CREATE TABLE " + keyword + " (a INT)", dialect);
        assertEquals(keyword, namedTable.getTable().getName());

        assertRoundTrip("SELECT " + keyword + ", t." + keyword + " AS " + keyword
                + " FROM mytable t WHERE " + keyword + " = 1 ORDER BY " + keyword, dialect);
        assertRoundTrip("SELECT a FROM " + keyword + " WHERE a = 1", dialect);
        assertRoundTrip("UPDATE mytable SET " + keyword + " = 1", dialect);
        assertRoundTrip("INSERT INTO mytable (" + keyword + ") VALUES (1)", dialect);
    }

    @Test
    void testTableAndColumnKeepTheirOptionalClauses() throws JSQLParserException {
        CreateTable createTable = (CreateTable) assertSqlCanBeParsedAndDeparsed(
                "CREATE TABLE IF NOT EXISTS if (a INT)", true);
        assertTrue(createTable.isIfNotExists());
        assertEquals("if", createTable.getTable().getName());

        Alter alter = (Alter) assertSqlCanBeParsedAndDeparsed(
                "ALTER TABLE IF EXISTS value ADD COLUMN IF NOT EXISTS set INT", true);
        assertTrue(alter.isUseTableIfExists());
        assertEquals("value", alter.getTable().getName());
        assertEquals("set",
                alter.getAlterExpressions().get(0).getColDataTypeList().get(0).getColumnName());
    }

    @Test
    void testJoinAndIndexHintKeywordsStayClauses() throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM a FULL JOIN b ON a.id = b.id", true);
        assertNull(((Table) select.getFromItem()).getAlias());
        assertTrue(select.getJoins().get(0).isFull());

        select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM a full FULL OUTER JOIN b ON full.id = b.id", true);
        assertEquals("full", select.getFromItem().getAlias().getName());
        Join join = select.getJoins().get(0);
        assertTrue(join.isFull() && join.isOuter());

        select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM mytable FORCE INDEX (idx) WHERE a = 1", true,
                parser -> parser.withDialect(Dialect.MYSQL));
        Table table = (Table) select.getFromItem();
        assertNull(table.getAlias());
        assertNotNull(table.getIndexHint());
    }

    @Test
    void testReturningAndAbsentStayClauses() throws JSQLParserException {
        Delete delete = (Delete) assertSqlCanBeParsedAndDeparsed(
                "DELETE FROM mytable RETURNING id", true);
        assertNull(delete.getTable().getAlias());
        assertNotNull(delete.getReturningClause());

        Insert insert = (Insert) assertSqlCanBeParsedAndDeparsed(
                "INSERT INTO mytable SELECT a FROM other RETURNING id", true);
        assertNull(((PlainSelect) insert.getSelect()).getFromItem().getAlias());
        assertNotNull(insert.getReturningClause());

        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT JSON_ARRAY(a ABSENT ON NULL RETURNING JSON) FROM mytable", true);
        JsonFunction function = (JsonFunction) select.getSelectItem(0).getExpression();
        assertEquals(1, function.getExpressions().size());
        assertEquals(JsonAggregateOnNullType.ABSENT, function.getOnNullType());
        assertEquals("JSON", function.getReturningType().getDataType());

        select = (PlainSelect) assertSqlCanBeParsedAndDeparsed("SELECT JSON_ARRAY(RETURNING JSON)",
                true);
        function = (JsonFunction) select.getSelectItem(0).getExpression();
        assertTrue(function.getExpressions().isEmpty());
        assertEquals("JSON", function.getReturningType().getDataType());

        select = (PlainSelect) assertSqlCanBeParsedAndDeparsed("SELECT JSON_OBJECT(ABSENT ON NULL)",
                true);
        function = (JsonFunction) select.getSelectItem(0).getExpression();
        assertTrue(function.getKeyValuePairs().isEmpty());
        assertEquals(JsonAggregateOnNullType.ABSENT, function.getOnNullType());
    }

    @Test
    void testModifierAndOperatorKeywordsStayKeywords() throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT SQL_NO_CACHE a FROM mytable", true);
        assertTrue(select.getMySqlSelectModifiers().contains(MySqlSelectModifier.SQL_NO_CACHE));
        assertEquals("a", ((Column) select.getSelectItem(0).getExpression()).getColumnName());

        select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT PRIOR ename FROM emp CONNECT BY PRIOR empno = mgr", true);
        assertInstanceOf(ConnectByPriorOperator.class, select.getSelectItem(0).getExpression());
        EqualsTo connect = (EqualsTo) select.getOracleHierarchical().getConnectExpression();
        assertEquals(SupportsOldOracleJoinSyntax.ORACLE_PRIOR_START,
                connect.getOraclePriorPosition());

        select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT SUM(a) OVER (ORDER BY b ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW)"
                        + " FROM mytable",
                true);
        WindowElement frame =
                ((AnalyticExpression) select.getSelectItem(0).getExpression()).getWindowElement();
        assertEquals(WindowOffset.Type.PRECEDING, frame.getRange().getStart().getType());
        assertNull(frame.getRange().getStart().getExpression());
        assertEquals(WindowOffset.Type.CURRENT, frame.getRange().getEnd().getType());

        select = (PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT XMLSERIALIZE(CONTENT x AS VARCHAR(100)) FROM mytable WHERE a IS NOT UNKNOWN",
                true);
        assertInstanceOf(XMLSerializeExpr.class, select.getSelectItem(0).getExpression());
        assertInstanceOf(IsUnknownExpression.class, select.getWhere());
    }

    @Test
    void testPostgreSqlOnlyStaysKeyword() throws JSQLParserException {
        Alter alter = (Alter) assertSqlCanBeParsedAndDeparsed(
                "ALTER TABLE ONLY public.mytable ADD COLUMN a INT", true);
        assertTrue(alter.isUseOnly());
        assertEquals("public.mytable", alter.getTable().getFullyQualifiedName());

        PlainSelect select =
                (PlainSelect) assertSqlCanBeParsedAndDeparsed("SELECT * FROM ONLY mytable", true);
        assertTrue(select.isUsingOnly());

        CreateIndex createIndex = (CreateIndex) assertSqlCanBeParsedAndDeparsed(
                "CREATE INDEX idx ON ONLY mytable (a)", true);
        assertTrue(createIndex.isOnly());

        // Still unsupported forms must not be read as a table named only
        for (String sql : new String[] {"DELETE FROM ONLY mytable",
                "SELECT * FROM a JOIN ONLY b ON a.id = b.id", "SELECT * FROM a, ONLY b",
                "UPDATE a SET x = 1 FROM ONLY b"}) {
            assertFalse(readsTableNamedOnly(sql), sql);
        }
    }

    private static boolean readsTableNamedOnly(String sql) {
        try {
            return new TablesNamesFinder<>().getTables(CCJSqlParserUtil.parse(sql)).stream()
                    .anyMatch("only"::equalsIgnoreCase);
        } catch (JSQLParserException exception) {
            return false;
        }
    }

    @Test
    void testExcludeColumnAndPathType() throws JSQLParserException {
        CreateTable createTable = (CreateTable) assertSqlCanBeParsedAndDeparsed(
                "CREATE TABLE mytable (exclude INT, p path, EXCLUDE USING gist (p WITH &&))", true,
                parser -> parser.withDialect(Dialect.POSTGRESQL));
        assertEquals("exclude", createTable.getColumnDefinitions().get(0).getColumnName());
        assertEquals("path",
                createTable.getColumnDefinitions().get(1).getColDataType().getDataType());
        assertEquals(1, createTable.getTableElements(ExcludeConstraint.class).size());

        // PATH still introduces the path of a JSON_TABLE column without a type
        assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM JSON_TABLE(doc, '$' COLUMNS (a PATH '$.a', b INT PATH '$.b')) jt",
                true);
    }

    // The lexer reads SIMILAR TO as one operator, so SIMILAR cannot be the name before TO.
    public static Stream<String> nonReservedKeywordsBeforeTo() {
        return nonReservedKeywords().filter(keyword -> !"SIMILAR".equals(keyword));
    }

    // An omitted schema name ends at AUTHORIZATION or at the word that starts a MySQL database
    // option, so these words are not schema names.
    public static Stream<String> nonReservedSchemaNames() {
        Set<String> optionWords = Set.of("AUTHORIZATION", "CHARACTER", "COLLATE", "ENCRYPTION");
        return nonReservedKeywords().filter(keyword -> !optionWords.contains(keyword));
    }

    private static AlterExpression alterExpression(String sql) throws JSQLParserException {
        Alter alter = (Alter) assertSqlCanBeParsedAndDeparsed(sql, true);
        return alter.getAlterExpressions().get(0);
    }

    // The existing column of DROP, CHANGE and AFTER takes every non-reserved keyword, like the
    // name of a new column. DROP COLUMN status used to fail.
    @ParameterizedTest(name = "Keyword {0}")
    @MethodSource("nonReservedKeywords")
    void testAlterTableExistingColumnName(String keyword) throws JSQLParserException {
        assertEquals(keyword,
                alterExpression("ALTER TABLE t DROP COLUMN " + keyword).getColumnName());

        AlterExpression dropIfExists =
                alterExpression("ALTER TABLE t DROP COLUMN IF EXISTS " + keyword);
        assertTrue(dropIfExists.isUsingIfExists());
        assertEquals(keyword, dropIfExists.getColumnName());

        assertEquals(keyword, alterExpression(
                "ALTER TABLE t CHANGE COLUMN " + keyword + " " + keyword + " INT")
                .getColumnOldName());

        assertEquals(keyword, alterExpression("ALTER TABLE t ADD COLUMN c INT AFTER " + keyword)
                .getColDataTypeList().get(0).getPosition().getColumnName());
    }

    @ParameterizedTest(name = "Keyword {0}")
    @MethodSource("nonReservedKeywords")
    void testAlterTableDropIndexAndConstraintName(String keyword) throws JSQLParserException {
        for (String type : new String[] {"INDEX", "KEY"}) {
            AlterExpression index = alterExpression("ALTER TABLE t DROP " + type + " " + keyword);
            assertNull(index.getColumnName());
            assertEquals(keyword, index.getIndex().getName());
        }

        assertEquals(keyword,
                alterExpression("ALTER TABLE t DROP CONSTRAINT " + keyword).getConstraintName());

        AlterExpression dropIfExists =
                alterExpression("ALTER TABLE t DROP CONSTRAINT IF EXISTS " + keyword);
        assertTrue(dropIfExists.isUsingIfExists());
        assertEquals(keyword, dropIfExists.getConstraintName());
    }

    @ParameterizedTest(name = "Keyword {0}")
    @MethodSource("nonReservedKeywordsBeforeTo")
    void testAlterTableRenameExistingName(String keyword) throws JSQLParserException {
        AlterExpression column =
                alterExpression("ALTER TABLE t RENAME COLUMN " + keyword + " TO " + keyword);
        assertEquals(AlterOperation.RENAME, column.getOperation());
        assertEquals(keyword, column.getColOldName());
        assertEquals(keyword, column.getColumnName());

        for (String type : new String[] {"INDEX", "KEY"}) {
            AlterExpression index = alterExpression(
                    "ALTER TABLE t RENAME " + type + " " + keyword + " TO " + keyword);
            assertEquals(AlterOperation.valueOf("RENAME_" + type), index.getOperation());
            assertEquals(keyword, index.getOldIndex().getName());
            assertEquals(keyword, index.getIndex().getName());
        }

        AlterExpression constraint =
                alterExpression("ALTER TABLE t RENAME CONSTRAINT " + keyword + " TO " + keyword);
        assertEquals(AlterOperation.RENAME_CONSTRAINT, constraint.getOperation());
        assertEquals(keyword, constraint.getConstraintName());
        assertEquals(keyword, constraint.getNewConstraintName());
    }

    @ParameterizedTest(name = "Keyword {0}")
    @MethodSource("nonReservedSchemaNames")
    void testCreateSchemaName(String keyword) throws JSQLParserException {
        CreateSchema schema = (CreateSchema) assertSqlCanBeParsedAndDeparsed(
                "CREATE SCHEMA " + keyword + "." + keyword + " AUTHORIZATION " + keyword, true);
        assertEquals(keyword, schema.getCatalogName());
        assertEquals(keyword, schema.getSchemaName());
        assertEquals(keyword, schema.getAuthorization());
    }

    // Type names such as NUMBER are separate tokens, and the old rule for these positions took
    // the reserved VALUE; both stay names.
    @ParameterizedTest
    @ValueSource(strings = {"number", "enum", "bool", "int4", "value"})
    void testAlterTableExistingNameTypeWordsAndValue(String name) throws JSQLParserException {
        assertEquals(name, alterExpression("ALTER TABLE t DROP " + name).getColumnName());
        assertEquals(name, alterExpression("ALTER TABLE t CHANGE " + name + " " + name + " INT")
                .getColumnOldName());
        assertEquals(name,
                alterExpression("ALTER TABLE t RENAME " + name + " TO " + name).getColOldName());
        assertEquals(name,
                alterExpression("ALTER TABLE t DROP INDEX " + name).getIndex().getName());
        assertEquals(name, alterExpression("ALTER TABLE t RENAME INDEX " + name + " TO " + name)
                .getOldIndex().getName());
        assertEquals(name,
                alterExpression("ALTER TABLE t DROP CONSTRAINT " + name).getConstraintName());
        assertEquals(name, ((CreateSchema) assertSqlCanBeParsedAndDeparsed(
                "CREATE SCHEMA " + name, true)).getSchemaName());
    }

    // PARTITION, INDEX, KEY and PRIMARY are not reserved: they keep their meaning when a name or
    // KEY follows and name a column otherwise.
    @Test
    void testAlterTableDropAndRenameKeepTheirTargetKeywords() throws JSQLParserException {
        assertEquals("key", alterExpression("ALTER TABLE t DROP key").getColumnName());
        assertEquals("k", alterExpression("ALTER TABLE t DROP KEY k").getIndex().getName());
        assertEquals("index", alterExpression("ALTER TABLE t DROP index").getColumnName());
        assertEquals("primary", alterExpression("ALTER TABLE t DROP primary").getColumnName());
        assertEquals(AlterOperation.DROP_PRIMARY_KEY,
                alterExpression("ALTER TABLE t DROP PRIMARY KEY").getOperation());
        assertEquals("partition", alterExpression("ALTER TABLE t DROP partition").getColumnName());
        assertEquals(AlterOperation.DROP_PARTITION,
                alterExpression("ALTER TABLE t DROP PARTITION p1, p2").getOperation());

        AlterExpression dropIfExists = alterExpression("ALTER TABLE t DROP IF EXISTS link");
        assertTrue(dropIfExists.isUsingIfExists());
        assertEquals("link", dropIfExists.getColumnName());

        AlterExpression renameColumn = alterExpression("ALTER TABLE t RENAME key TO k2");
        assertEquals(AlterOperation.RENAME, renameColumn.getOperation());
        assertEquals("key", renameColumn.getColOldName());
        assertEquals(AlterOperation.RENAME_KEY,
                alterExpression("ALTER TABLE t RENAME KEY k TO k2").getOperation());
        assertEquals(AlterOperation.RENAME_TABLE,
                alterExpression("ALTER TABLE t RENAME link").getOperation());
    }

    @Test
    void testCreateSchemaWithoutName() throws JSQLParserException {
        CreateSchema authorization = (CreateSchema) assertSqlCanBeParsedAndDeparsed(
                "CREATE SCHEMA AUTHORIZATION link", true);
        assertNull(authorization.getSchemaName());
        assertEquals("link", authorization.getAuthorization());

        CreateSchema option = (CreateSchema) assertSqlCanBeParsedAndDeparsed(
                "CREATE SCHEMA DEFAULT CHARACTER SET utf8mb4", true);
        assertNull(option.getSchemaName());
        assertEquals(1, option.getDatabaseOptions().size());

        // A plain identifier is the name even when it is an option word
        assertEquals("charset", ((CreateSchema) assertSqlCanBeParsedAndDeparsed(
                "CREATE SCHEMA charset", true)).getSchemaName());
    }

    // Keywords that only other dialects use: MySQL 8.4 and PostgreSQL 18 do not know them, so with
    // these dialects they are plain names. Without a dialect they keep their clauses.
    public static Stream<Arguments> otherDialectKeywords() {
        Stream<Arguments> mysql = Stream.of("connect_by_root", "excludes", "final", "ilike",
                "includes", "minus", "nocycle", "output", "pivot", "preferring", "semi",
                "sql_cache", "top", "unpivot").map(keyword -> Arguments.of(keyword, Dialect.MYSQL));
        Stream<Arguments> postgresql = Stream.of("connect_by_root", "distinctrow", "excludes",
                "final", "includes", "minus", "nocycle", "output", "pivot", "preferring", "qualify",
                "semi", "sql_cache", "sql_calc_found_rows", "straight_join", "top", "unpivot",
                "use", "xor").map(keyword -> Arguments.of(keyword, Dialect.POSTGRESQL));
        return Stream.concat(mysql, postgresql);
    }

    @ParameterizedTest(name = "{1} {0}")
    @MethodSource("otherDialectKeywords")
    void testOtherDialectKeywordAsName(String keyword, Dialect dialect)
            throws JSQLParserException {
        CreateTable createTable = (CreateTable) assertRoundTrip(
                "CREATE TABLE " + keyword + " (id INT, " + keyword + " INT, CONSTRAINT " + keyword
                        + " UNIQUE (" + keyword + "))",
                dialect);
        assertEquals(keyword, createTable.getTable().getName());
        assertEquals(keyword, createTable.getColumnDefinitions().get(1).getColumnName());

        Alter add = (Alter) assertRoundTrip("ALTER TABLE t ADD COLUMN " + keyword + " INT",
                dialect);
        assertEquals(keyword,
                add.getAlterExpressions().get(0).getColDataTypeList().get(0).getColumnName());
        Alter drop = (Alter) assertRoundTrip("ALTER TABLE t DROP COLUMN " + keyword, dialect);
        assertEquals(keyword, drop.getAlterExpressions().get(0).getColumnName());
        Alter rename = (Alter) assertRoundTrip(
                "ALTER TABLE t RENAME COLUMN " + keyword + " TO " + keyword, dialect);
        assertEquals(keyword, rename.getAlterExpressions().get(0).getColOldName());
        assertRoundTrip("CREATE INDEX " + keyword + " ON t (" + keyword + ")", dialect);

        PlainSelect select = (PlainSelect) assertRoundTrip("SELECT " + keyword + ", a "
                + keyword + " FROM t " + keyword + " WHERE " + keyword + " = 1", dialect);
        assertEquals(keyword, assertInstanceOf(Column.class,
                select.getSelectItem(0).getExpression()).getColumnName());
        assertEquals(keyword, select.getSelectItem(1).getAlias().getName());
        assertEquals(keyword, select.getFromItem().getAlias().getName());
        assertRoundTrip("INSERT INTO t (" + keyword + ") VALUES (1)", dialect);
        assertRoundTrip("UPDATE t SET " + keyword + " = 1", dialect);
    }

    @Test
    void testOtherDialectKeywordsKeepTheirClausesWithoutTheDialect() throws JSQLParserException {
        assertTrue(((PlainSelect) assertSqlCanBeParsedAndDeparsed("SELECT * FROM t FINAL", true))
                .isUsingFinal());
        assertInstanceOf(SetOperationList.class,
                assertSqlCanBeParsedAndDeparsed("SELECT a FROM t MINUS SELECT b FROM u", true));
        assertInstanceOf(XorExpression.class, ((PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT a XOR b FROM t", true)).getSelectItem(0).getExpression());
        assertTrue(((PlainSelect) assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM a LEFT SEMI JOIN b ON a.id = b.id", true)).getJoins().get(0)
                .isSemi());
        assertNotNull(((PlainSelect) assertSqlCanBeParsedAndDeparsed("SELECT TOP 10 a FROM t",
                true)).getTop());

        // MySQL keeps its own XOR and select modifiers
        assertInstanceOf(XorExpression.class, ((PlainSelect) assertRoundTrip(
                "SELECT a XOR b FROM t", Dialect.MYSQL)).getSelectItem(0).getExpression());
        assertTrue(((PlainSelect) assertRoundTrip("SELECT DISTINCTROW a FROM t", Dialect.MYSQL))
                .getDistinct().isUseDistinctRow());

        // With PostgreSQL, XOR names the column alias instead
        assertEquals("xor", ((PlainSelect) assertRoundTrip("SELECT a xor FROM t",
                Dialect.POSTGRESQL)).getSelectItem(0).getAlias().getName());

        // MySQL 8 has no SQL_CACHE, but it stays a modifier before a select item; before an
        // operator SQL_CACHE, and with PostgreSQL SQL_NO_CACHE, starts the expression
        assertEquals(Set.of(MySqlSelectModifier.SQL_CACHE), ((PlainSelect) assertRoundTrip(
                "SELECT SQL_CACHE a FROM t", Dialect.MYSQL)).getMySqlSelectModifiers());
        assertInstanceOf(InExpression.class, ((PlainSelect) assertRoundTrip(
                "SELECT sql_cache IN (1, 2) FROM t", Dialect.MYSQL)).getSelectItem(0)
                .getExpression());
        PlainSelect noCache = (PlainSelect) assertRoundTrip("SELECT sql_no_cache IN (1, 2) FROM t",
                Dialect.POSTGRESQL);
        assertTrue(noCache.getMySqlSelectModifiers().isEmpty());
        assertInstanceOf(InExpression.class, noCache.getSelectItem(0).getExpression());
    }

    // MySQL does not reserve OFFSET, ONLY and RETURNING, and ANY, SOME and VALUE are its index and
    // referenced table names; PostgreSQL does not reserve SET, and takes BETWEEN, IF, GROUPING and
    // VALUES as these names too.
    public static Stream<Arguments> dialectNamePositions() {
        Stream<Arguments> mySqlClauseWords = Stream.of("offset", "only", "returning")
                .flatMap(word -> Stream.of("ALTER TABLE t ADD COLUMN c INT AFTER " + word,
                        "ALTER TABLE t DROP " + word, "ALTER TABLE t ADD " + word + " INT",
                        "ALTER TABLE t MODIFY " + word + " INT NOT NULL",
                        "ALTER TABLE t ALTER " + word + " DROP DEFAULT",
                        "ALTER TABLE t RENAME COLUMN c TO " + word,
                        "ALTER TABLE t RENAME TO " + word,
                        "ALTER TABLE t ADD INDEX " + word + " (a)",
                        "ALTER TABLE t RENAME INDEX " + word + " TO ix",
                        "CREATE INDEX " + word + " ON t (a)",
                        "CREATE VIEW " + word + " AS SELECT 1"))
                .map(sql -> Arguments.of(sql, Dialect.MYSQL));
        Stream<Arguments> mySqlIndexWords = Stream.of("any", "some", "value")
                .flatMap(word -> Stream.of("CREATE TABLE t (a INT, KEY " + word + " (a))",
                        "ALTER TABLE t ADD UNIQUE INDEX " + word + " (a)",
                        "ALTER TABLE t ADD FOREIGN KEY " + word + " (a) REFERENCES p (b)",
                        "ALTER TABLE t ADD FOREIGN KEY (a) REFERENCES " + word + " (b)"))
                .map(sql -> Arguments.of(sql, Dialect.MYSQL));
        Stream<Arguments> postgreSqlWords = Stream.of("set", "between")
                .flatMap(word -> Stream.of("ALTER TABLE t ADD " + word + " INT",
                        "ALTER TABLE t ALTER " + word + " TYPE BIGINT",
                        "ALTER TABLE t DROP " + word,
                        "ALTER TABLE t RENAME COLUMN c TO " + word,
                        "ALTER INDEX " + word + " RENAME TO ix",
                        "CREATE INDEX " + word + " ON t (a)",
                        "DROP INDEX " + word, "ALTER TABLE t SET SCHEMA " + word,
                        "CREATE SEQUENCE " + word, "CREATE VIEW " + word + " AS SELECT 1",
                        "ALTER TABLE t ATTACH PARTITION " + word + " FOR VALUES IN (1)",
                        "ALTER TABLE t OWNER TO " + word))
                .map(sql -> Arguments.of(sql, Dialect.POSTGRESQL));
        Stream<Arguments> postgreSqlReferences = Stream.of("set", "between", "if", "grouping",
                "values")
                .map(word -> Arguments.of(
                        "ALTER TABLE t ADD CONSTRAINT fk FOREIGN KEY (a) REFERENCES " + word
                                + " (b)",
                        Dialect.POSTGRESQL));
        return Stream.of(mySqlClauseWords, mySqlIndexWords, postgreSqlWords, postgreSqlReferences)
                .flatMap(stream -> stream);
    }

    @ParameterizedTest(name = "{1}: {0}")
    @MethodSource("dialectNamePositions")
    void testDialectNonReservedKeywordAsName(String sql, Dialect dialect)
            throws JSQLParserException {
        assertRoundTrip(sql, dialect);
    }

    @Test
    void testDialectNonReservedKeywordsKeepTheirClauses() throws JSQLParserException {
        assertRoundTrip("SELECT a FROM t LIMIT 10 OFFSET 5", Dialect.MYSQL);
        assertRoundTrip("START TRANSACTION READ ONLY", Dialect.MYSQL);
        assertRoundTrip("SELECT JSON_VALUE(j, '$.a' RETURNING DECIMAL (10, 2)) FROM t",
                Dialect.MYSQL);
        assertRoundTrip("SELECT * FROM t WHERE a = ANY (SELECT b FROM u)", Dialect.MYSQL);
        assertRoundTrip("INSERT INTO t VALUES (1)", Dialect.MYSQL);

        assertRoundTrip("UPDATE t SET a = 1", Dialect.POSTGRESQL);
        assertRoundTrip("SELECT * FROM t WHERE a BETWEEN 1 AND 2", Dialect.POSTGRESQL);
        assertRoundTrip("CREATE INDEX ON t (a)", Dialect.POSTGRESQL);
        assertRoundTrip("CREATE INDEX IF NOT EXISTS i ON t (a)", Dialect.POSTGRESQL);
        assertRoundTrip("DROP INDEX IF EXISTS i", Dialect.POSTGRESQL);
        assertRoundTrip("ALTER TYPE ty ADD VALUE 'x'", Dialect.POSTGRESQL);
        assertRoundTrip("ALTER TABLE t ALTER COLUMN c SET DEFAULT 1", Dialect.POSTGRESQL);

        // PostgreSQL's ONLY prefix
        assertTrue(((Alter) assertRoundTrip("ALTER TABLE ONLY t ADD COLUMN c INT",
                Dialect.POSTGRESQL)).isUseOnly());
        assertTrue(((Truncate) assertRoundTrip("TRUNCATE ONLY t", Dialect.POSTGRESQL))
                .isOnly());
    }

    // MySQL's lexer reads a word directly before "." and an identifier character as an identifier,
    // so any keyword can start a qualified name there.
    @Test
    void testMySqlKeywordRightBeforeADotIsAName() throws JSQLParserException {
        assertRoundTrip("ALTER TABLE and.t ADD COLUMN c INT", Dialect.MYSQL);
        assertRoundTrip("CREATE TABLE where.where (a INT)", Dialect.MYSQL);
        assertRoundTrip("RENAME TABLE from.t TO from.u", Dialect.MYSQL);
        assertRoundTrip("UPDATE t SET and.a = 1", Dialect.MYSQL);
        Column column = assertInstanceOf(Column.class, ((PlainSelect) assertRoundTrip(
                "SELECT select.a FROM t", Dialect.MYSQL)).getSelectItem(0).getExpression());
        assertEquals("select", column.getTable().getName());

        // with a space before the dot, and with other dialects, the keyword stays a keyword
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(
                "ALTER TABLE and .t ADD COLUMN c INT",
                parser -> parser.withDialect(Dialect.MYSQL)));
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(
                "ALTER TABLE and.t ADD COLUMN c INT",
                parser -> parser.withDialect(Dialect.POSTGRESQL)));
        assertRoundTrip("SELECT a FROM t WHERE b = 1 AND c = 2", Dialect.MYSQL);
    }

    // With MySQL and PostgreSQL a keyword that the dialect reads as a name is an alias without AS
    // where the alias ends, though it starts a clause or an operator of another dialect there.
    public static Stream<Arguments> keywordAliasesWithoutAs() {
        Stream<Arguments> mysql = Stream.of("glob", "global", "match_any", "offset", "only",
                "overlaps", "prewhere", "regexp_like", "returning", "settings", "similar")
                .map(word -> Arguments.of(word, Dialect.MYSQL));
        Stream<Arguments> postgresql = Stream.of("glob", "global", "match_any", "prewhere",
                "settings").map(word -> Arguments.of(word, Dialect.POSTGRESQL));
        return Stream.concat(mysql, postgresql);
    }

    @ParameterizedTest(name = "{1} {0}")
    @MethodSource("keywordAliasesWithoutAs")
    void testKeywordAliasWithoutAs(String word, Dialect dialect) throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertRoundTrip(
                "SELECT a " + word + ", b FROM t " + word + " WHERE b = 1", dialect);
        assertEquals(word, select.getSelectItem(0).getAlias().getName());
        assertEquals(word, select.getFromItem().getAlias().getName());
        assertEquals(word, ((PlainSelect) assertRoundTrip("SELECT a " + word + " FROM t", dialect))
                .getSelectItem(0).getAlias().getName());
    }

    @Test
    void testKeywordAliasesWithoutAsKeepTheirClauses() throws JSQLParserException {
        for (Dialect dialect : new Dialect[] {Dialect.MYSQL, Dialect.POSTGRESQL}) {
            assertNotNull(((PlainSelect) assertRoundTrip("SELECT a FROM t OFFSET 5", dialect))
                    .getOffset());
            assertInstanceOf(LikeExpression.class, ((PlainSelect) assertRoundTrip(
                    "SELECT a FROM t WHERE b GLOB 'x*'", dialect)).getWhere());
            assertNotNull(((PlainSelect) assertRoundTrip("SELECT * FROM t PREWHERE a = 1",
                    dialect)).getPreWhere());
        }
        assertInstanceOf(IsNullExpression.class, ((PlainSelect) assertRoundTrip(
                "SELECT a ISNULL FROM t", Dialect.POSTGRESQL)).getSelectItem(0).getExpression());
    }

    // MySQL and PostgreSQL read these words as names where an option or a clause of another
    // dialect starts with them.
    @Test
    void testNamesWhereAnOptionOfAnotherDialectStarts() throws JSQLParserException {
        assertEquals("encryption", ((CreateSchema) assertRoundTrip("CREATE SCHEMA encryption",
                Dialect.MYSQL)).getSchemaName());
        assertEquals("authorization", ((CreateSchema) assertRoundTrip(
                "CREATE SCHEMA authorization", Dialect.MYSQL)).getSchemaName());
        assertEquals("character", ((CreateSchema) assertRoundTrip("CREATE SCHEMA character",
                Dialect.POSTGRESQL)).getSchemaName());
        assertRoundTrip("ALTER DATABASE encryption CHARACTER SET utf8mb4", Dialect.MYSQL);
        Drop drop = (Drop) assertRoundTrip("DROP INDEX concurrently ON t", Dialect.MYSQL);
        assertFalse(drop.isConcurrently());
        assertEquals("concurrently", drop.getName().getName());
        assertRoundTrip("CREATE TABLE t (identity INT, b INT GENERATED ALWAYS AS (identity + 1)"
                + " VIRTUAL)", Dialect.MYSQL);
        assertRoundTrip("ALTER TABLE t ADD COLUMN c INT GENERATED ALWAYS AS (identity + 1) STORED",
                Dialect.POSTGRESQL);
        assertRoundTrip("INSERT INTO t (nothing) VALUES (1) ON DUPLICATE KEY UPDATE nothing = 2",
                Dialect.MYSQL);

        // the options and clauses keep their readings
        assertRoundTrip("CREATE SCHEMA s DEFAULT CHARACTER SET utf8mb4 ENCRYPTION = 'Y'",
                Dialect.MYSQL);
        assertEquals("r", ((CreateSchema) assertRoundTrip("CREATE SCHEMA AUTHORIZATION r",
                Dialect.POSTGRESQL)).getAuthorization());
        assertTrue(((Drop) assertRoundTrip("DROP INDEX CONCURRENTLY i", Dialect.POSTGRESQL))
                .isConcurrently());
        assertRoundTrip("CREATE TABLE t (a INT GENERATED ALWAYS AS IDENTITY)", Dialect.POSTGRESQL);
        assertRoundTrip("INSERT INTO t (a) VALUES (1) ON DUPLICATE KEY UPDATE NOTHING", null);
    }

    // In an expression, MySQL and PostgreSQL read ROW without "(" and PostgreSQL VALUES without
    // "(" as names, and PostgreSQL its type and function name keywords as function names.
    @Test
    void testExpressionKeywordsAsNames() throws JSQLParserException {
        PlainSelect join = (PlainSelect) assertRoundTrip(
                "SELECT * FROM t JOIN row ON t.id = row.id", Dialect.POSTGRESQL);
        assertEquals("row", assertInstanceOf(Column.class, assertInstanceOf(EqualsTo.class,
                join.getJoins().get(0).getOnExpression()).getRightExpression()).getTable()
                .getName());
        assertRoundTrip("SELECT * FROM t JOIN u ON t.id = row.id", Dialect.MYSQL);
        assertRoundTrip("SELECT (values) FROM t", Dialect.POSTGRESQL);
        assertEquals("like", assertInstanceOf(Function.class, ((PlainSelect) assertRoundTrip(
                "SELECT like('a')", Dialect.POSTGRESQL)).getSelectItem(0).getExpression())
                .getName());

        // the row constructor, the VALUES list and LIKE keep their readings
        assertInstanceOf(RowConstructor.class, assertInstanceOf(EqualsTo.class,
                ((PlainSelect) assertRoundTrip("SELECT * FROM t WHERE (a, b) = ROW(1, 2)",
                        Dialect.POSTGRESQL)).getWhere())
                .getRightExpression());
        assertRoundTrip("SELECT * FROM (VALUES (1), (2)) AS v (a)", Dialect.POSTGRESQL);
        assertInstanceOf(LikeExpression.class, ((PlainSelect) assertRoundTrip(
                "SELECT * FROM t WHERE a LIKE ('x')", Dialect.POSTGRESQL)).getWhere());
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse("SELECT like('a')"));
    }

    // MySQL has no SIMILAR TO, so similar before TO is a name there.
    @Test
    void testMySqlSimilarBeforeToIsAName() throws JSQLParserException {
        Alter rename = (Alter) assertRoundTrip("ALTER TABLE t RENAME COLUMN similar TO c",
                Dialect.MYSQL);
        assertEquals("similar", rename.getAlterExpressions().get(0).getColOldName());
        assertRoundTrip("ALTER TABLE t RENAME INDEX similar TO ix", Dialect.MYSQL);
        assertRoundTrip("RENAME TABLE similar TO u", Dialect.MYSQL);

        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse("ALTER TABLE t RENAME COLUMN similar TO c"));
        assertRoundTrip("SELECT * FROM t WHERE a SIMILAR TO 'x%'", Dialect.POSTGRESQL);
    }

    // PostgreSQL's RoleSpec takes its type and function name keywords as role names, though a
    // table name (ColId) does not.
    @Test
    void testPostgreSqlRoleNameTakesTypeAndFunctionNameKeywords() throws JSQLParserException {
        assertRoundTrip("ALTER TABLE t OWNER TO cross", Dialect.POSTGRESQL);
        assertRoundTrip("GRANT SELECT ON t TO inner", Dialect.POSTGRESQL);
        assertEquals("natural", ((CreateSchema) assertRoundTrip(
                "CREATE SCHEMA s AUTHORIZATION natural", Dialect.POSTGRESQL)).getAuthorization());
        assertRoundTrip("CREATE ROLE join", Dialect.POSTGRESQL);
        assertRoundTrip("DROP OWNED BY like", Dialect.POSTGRESQL);

        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse("ALTER TABLE t OWNER TO cross"));
        assertInstanceOf(UnsupportedStatement.class, CCJSqlParserUtil.parse(
                "CREATE TABLE cross (a INT)", parser -> parser.withDialect(Dialect.POSTGRESQL)));
    }

    // SEL, which this parser reads as SELECT, is no keyword of MySQL or PostgreSQL.
    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Dialect.class, names = {"MYSQL", "POSTGRESQL"})
    void testSelIsAName(Dialect dialect) throws JSQLParserException {
        CreateTable createTable =
                (CreateTable) assertRoundTrip("CREATE TABLE sel (sel INT)", dialect);
        assertEquals("sel", createTable.getTable().getName());
        assertEquals("sel", createTable.getColumnDefinitions().get(0).getColumnName());
        PlainSelect select = (PlainSelect) assertRoundTrip(
                "SELECT sel, a sel FROM t sel WHERE sel.sel = 1", dialect);
        assertEquals("sel", assertInstanceOf(Column.class,
                select.getSelectItem(0).getExpression()).getColumnName());
        assertEquals("sel", select.getSelectItem(1).getAlias().getName());
        assertEquals("sel", select.getFromItem().getAlias().getName());

        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse("SEL a FROM t",
                parser -> parser.withDialect(dialect)));
        assertInstanceOf(PlainSelect.class, CCJSqlParserUtil.parse("SEL a FROM t"));
    }

    // RUNNING, FINAL and APPROXIMATE start a function call only before a function name.
    public static Stream<Arguments> functionPrefixWordsAsNames() {
        return Stream.of(Arguments.of("running", null), Arguments.of("running", Dialect.MYSQL),
                Arguments.of("running", Dialect.POSTGRESQL), Arguments.of("approximate", null),
                Arguments.of("approximate", Dialect.MYSQL),
                Arguments.of("approximate", Dialect.POSTGRESQL),
                Arguments.of("final", Dialect.MYSQL), Arguments.of("final", Dialect.POSTGRESQL));
    }

    @ParameterizedTest(name = "{1} {0}")
    @MethodSource("functionPrefixWordsAsNames")
    void testFunctionPrefixWordBeforeParenthesis(String word, Dialect dialect)
            throws JSQLParserException {
        PlainSelect select = (PlainSelect) assertRoundTrip(
                "SELECT * FROM t WHERE " + word + " IN (1, 2)", dialect);
        assertEquals(word, assertInstanceOf(Column.class,
                assertInstanceOf(InExpression.class, select.getWhere()).getLeftExpression())
                .getColumnName());
        assertRoundTrip("SELECT * FROM t WHERE " + word + " LIKE ('a%')", dialect);
        assertRoundTrip("SELECT " + word + " = (1) FROM t", dialect);
        assertRoundTrip("CREATE TABLE t (" + word + " INT, CHECK (" + word + " IN (1, 2)))",
                dialect);
    }

    @Test
    void testFunctionPrefixWordsKeepTheirFunctionCalls() throws JSQLParserException {
        assertRoundTrip("CREATE TABLE t (running INT) PARTITION BY RANGE (running)"
                + " (PARTITION p0 VALUES LESS THAN (10))", Dialect.MYSQL);
        assertEquals("approximate", assertInstanceOf(Function.class, ((PlainSelect) assertRoundTrip(
                "SELECT approximate(x) FROM t", null)).getSelectItem(0).getExpression()).getName());
        assertInstanceOf(Function.class, ((PlainSelect) assertRoundTrip(
                "SELECT APPROXIMATE COUNT(DISTINCT a) FROM t", null)).getSelectItem(0)
                .getExpression());
        assertSqlCanBeParsedAndDeparsed("SELECT * FROM t MATCH_RECOGNIZE (ORDER BY a"
                + " MEASURES FINAL COUNT(*) AS c, RUNNING LAST(a) AS l PATTERN (x+)"
                + " DEFINE x AS a > 0)", true);
        assertInstanceOf(RowPatternFunction.class,
                CCJSqlParserUtil.parseExpression("FINAL COUNT(*)"));
    }
}

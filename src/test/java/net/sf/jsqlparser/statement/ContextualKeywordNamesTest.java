/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.stream.Stream;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.create.table.CreateTable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Words that may start a table element or an ALTER action, but name a column, a constraint, an
 * index or a check where that element or action does not follow.
 */
public class ContextualKeywordNamesTest {

    private static Statement parse(String sql, Dialect dialect) throws JSQLParserException {
        return assertSqlCanBeParsedAndDeparsed(sql, true, parser -> {
            if (dialect != null) {
                parser.withDialect(dialect);
            }
        });
    }

    private static AlterExpression alterExpression(String sql, Dialect dialect)
            throws JSQLParserException {
        return ((Alter) parse(sql, dialect)).getAlterExpressions().get(0);
    }

    // PostgreSQL has no inline index definition: KEY, INDEX, FULLTEXT and SPATIAL name columns.
    @ParameterizedTest
    @ValueSource(strings = {"key", "index", "fulltext", "spatial"})
    void testPostgreSqlIndexWordsAsColumns(String word) throws JSQLParserException {
        CreateTable createTable = (CreateTable) parse(
                "CREATE TABLE kv (id INT, " + word + " VARCHAR (10) NOT NULL)", Dialect.POSTGRESQL);
        assertEquals(word, createTable.getColumnDefinitions().get(1).getColumnName());
        assertEquals(2, createTable.getTableElements().size());

        assertEquals(word,
                alterExpression("ALTER TABLE kv ADD " + word + " INT", Dialect.POSTGRESQL)
                        .getColDataTypeList().get(0).getColumnName());
        assertEquals(word, alterExpression("ALTER TABLE kv ALTER " + word + " TYPE BIGINT",
                Dialect.POSTGRESQL).getColDataTypeList().get(0).getColumnName());
    }

    @Test
    void testMySqlIndexDefinitionsStay() throws JSQLParserException {
        CreateTable createTable = (CreateTable) parse("CREATE TABLE t (a INT, KEY k (a),"
                + " CONSTRAINT UNIQUE KEY u (a), CONSTRAINT PRIMARY KEY (a))", Dialect.MYSQL);
        assertEquals("k", createTable.getIndexes().get(0).getName());
        assertEquals(2, createTable.getTableConstraints().size());
        assertNull(createTable.getTableConstraints().get(1).getName());
        assertEquals("k", alterExpression("ALTER TABLE t ADD INDEX k (a)", Dialect.MYSQL).getIndex()
                .getName());
        assertEquals("k", alterExpression("ALTER TABLE t ALTER INDEX k INVISIBLE", Dialect.MYSQL)
                .getIndex().getName());
        // MySQL reserves KEY, so it cannot name a column there
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(
                "ALTER TABLE t ADD key INT", parser -> parser.withDialect(Dialect.MYSQL)));
    }

    // A word that could start a constraint is its name when the constraint kind follows it.
    public static Stream<Arguments> constraintNames() {
        return Stream.of(Arguments.of("key", Dialect.POSTGRESQL),
                Arguments.of("index", Dialect.POSTGRESQL),
                Arguments.of("fulltext", Dialect.POSTGRESQL),
                Arguments.of("spatial", Dialect.POSTGRESQL),
                Arguments.of("exclude", Dialect.POSTGRESQL),
                Arguments.of("exclude", Dialect.MYSQL), Arguments.of("key", null),
                Arguments.of("exclude", null));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("constraintNames")
    void testConstraintNameBeforeConstraintKind(String word, Dialect dialect)
            throws JSQLParserException {
        CreateTable createTable = (CreateTable) parse(
                "CREATE TABLE t (a INT, CONSTRAINT " + word + " UNIQUE (a))", dialect);
        assertEquals(word, createTable.getTableConstraints().get(0).getName());

        AlterExpression add = alterExpression(
                "ALTER TABLE t ADD CONSTRAINT " + word + " PRIMARY KEY (a)", dialect);
        assertEquals(word, add.getConstraint() != null ? add.getConstraint().getName()
                : add.getIndex().getName());
    }

    // EXCLUDE starts an exclusion constraint only with USING, its elements or WHERE.
    @ParameterizedTest
    @MethodSource("excludeDialects")
    void testExcludeAsAddedColumn(Dialect dialect) throws JSQLParserException {
        assertEquals("exclude", alterExpression("ALTER TABLE t ADD exclude INT", dialect)
                .getColDataTypeList().get(0).getColumnName());
    }

    public static Stream<Dialect> excludeDialects() {
        return Stream.of(null, Dialect.MYSQL, Dialect.POSTGRESQL);
    }

    @Test
    void testExclusionConstraintStays() throws JSQLParserException {
        AlterExpression exclude = alterExpression(
                "ALTER TABLE t ADD CONSTRAINT x EXCLUDE USING gist (a WITH =)", Dialect.POSTGRESQL);
        assertEquals("x", exclude.getConstraint().getName());
    }

    // OPTIONS starts PostgreSQL's foreign-data options only before its parenthesized list.
    @Test
    void testOptionsAsIndexAndConstraintName() throws JSQLParserException {
        assertEquals("options", alterExpression("ALTER TABLE t ALTER INDEX options INVISIBLE",
                Dialect.MYSQL).getIndex().getName());
        parse("ALTER TABLE t ALTER CHECK options NOT ENFORCED", Dialect.MYSQL);
        parse("ALTER TABLE t ALTER CONSTRAINT options ENFORCED", Dialect.MYSQL);
        parse("ALTER FOREIGN TABLE t ALTER COLUMN c OPTIONS (ADD x 'y')", Dialect.POSTGRESQL);
    }
}

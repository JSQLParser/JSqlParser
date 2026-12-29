/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.create.index.IndexColumn;
import net.sf.jsqlparser.statement.create.index.IndexConstraint;
import net.sf.jsqlparser.statement.create.index.IndexDefinition;
import net.sf.jsqlparser.statement.create.index.IndexDefinitions;
import net.sf.jsqlparser.statement.create.index.IndexDiagnostic;
import net.sf.jsqlparser.statement.create.index.IndexKey;
import net.sf.jsqlparser.statement.create.index.IndexNullPolicy;
import net.sf.jsqlparser.statement.create.index.IndexOrigin;
import net.sf.jsqlparser.statement.create.index.IndexStatement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class IndexDefinitionTest {

    private static IndexStatement read(String sql) throws JSQLParserException {
        return IndexDefinitions.of(CCJSqlParserUtil.parse(sql));
    }

    private static IndexDefinition one(String sql) throws JSQLParserException {
        List<IndexDefinition> definitions = read(sql).getDefinitions();
        assertEquals(1, definitions.size(), sql);
        return definitions.get(0);
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"MYSQL", "MARIADB", "ORACLE", "SQLSERVER", "H2"})
    void alterAddUniqueReadsTheSameInEveryDialect(Dialect dialect) throws JSQLParserException {
        String sql = "ALTER TABLE t ADD UNIQUE INDEX uk (a(10) DESC) USING BTREE COMMENT 'it''s'";
        IndexDefinition expected = one(sql);
        IndexDefinition actual = IndexDefinitions
                .of(CCJSqlParserUtil.parse(sql, parser -> parser.withDialect(dialect)))
                .getDefinitions().get(0);
        assertEquals(expected.toString(), actual.toString());
        assertEquals("uk", actual.getIndexName());
        assertTrue(actual.isUnique());
        assertEquals(IndexConstraint.Kind.UNIQUE, actual.getConstraint().getKind());
        assertEquals("BTREE", actual.getUsingMethod());
        assertEquals("it's", actual.getComment());
        IndexKey key = actual.getKeys().get(0);
        assertEquals("a", key.getColumnName());
        assertEquals(Integer.valueOf(10), key.getPrefixLength());
        assertEquals(IndexColumn.SortOrder.DESC, key.getSortOrder());
    }

    @Test
    void createIndexReadsPostgreSqlClauses() throws JSQLParserException {
        IndexStatement statement = read(
                "CREATE UNIQUE INDEX CONCURRENTLY IF NOT EXISTS uk ON ONLY t USING btree "
                        + "(lower(a) COLLATE \"C\" text_pattern_ops DESC NULLS LAST) INCLUDE (b) "
                        + "NULLS NOT DISTINCT WITH (fillfactor = 70) TABLESPACE fast WHERE b > 0");
        assertTrue(statement.isConcurrently());
        assertTrue(statement.isIfNotExists());
        IndexDefinition index = statement.getDefinitions().get(0);
        assertEquals(IndexOrigin.StatementKind.CREATE_INDEX, index.getOrigin().getStatementKind());
        assertEquals(IndexDefinition.PartitionScope.PARENT_ONLY, index.getPartitionScope());
        assertEquals(IndexConstraint.Kind.NONE, index.getConstraint().getKind());
        assertEquals(IndexNullPolicy.Uniqueness.NOT_DISTINCT,
                index.getNullPolicy().getUniqueness());
        assertEquals("btree", index.getUsingMethod());
        IndexKey key = index.getKeys().get(0);
        assertTrue(key.isExpression());
        assertEquals("\"C\"", key.getCollation());
        assertEquals("text_pattern_ops", key.getOperatorClass());
        assertEquals(IndexColumn.NullsOrder.LAST, key.getNullsOrder());
        assertEquals("b", index.getIncludedColumns().get(0).getColumnName());
        assertEquals("fillfactor=70", index.getOptions().get(0).toString());
        assertEquals("TABLESPACE", index.getStorage().getLocationKind());
        assertEquals("fast", index.getStorage().getLocationName());
        assertEquals("b > 0", index.getPredicate().toString());
        assertTrue(index.getDiagnostics().isEmpty());
    }

    @Test
    void statementOptionsStayOnTheStatement() throws JSQLParserException {
        IndexStatement statement = read(
                "ALTER TABLE t ADD INDEX i1 (a), ADD INDEX i2 (b), ALGORITHM=INPLACE, LOCK=NONE");
        assertEquals(2, statement.getDefinitions().size());
        assertEquals(List.of("ALGORITHM=INPLACE", "LOCK=NONE"), statement.getStatementOptions()
                .stream().map(Object::toString).collect(Collectors.toList()));
        for (IndexDefinition definition : statement.getDefinitions()) {
            assertTrue(definition.getOptions().isEmpty());
        }
    }

    @Test
    void constraintOnAnExistingIndexDefinesNoIndex() throws JSQLParserException {
        IndexStatement statement = read("ALTER TABLE t ADD CONSTRAINT uq UNIQUE USING INDEX ix");
        assertTrue(statement.getDefinitions().isEmpty());
        assertEquals("ix", statement.getExistingIndexUses().get(0).getExistingIndexName());
        assertEquals("uq", statement.getExistingIndexUses().get(0).getConstraint().getName());
    }

    @Test
    void columnAndTablePrimaryKeysDifferInDeclarationSite() throws JSQLParserException {
        assertEquals(IndexOrigin.DeclarationSite.COLUMN,
                one("CREATE TABLE t1 (x INTEGER PRIMARY KEY)").getOrigin().getDeclarationSite());
        IndexDefinition table = one("CREATE TABLE t2 (x INTEGER, PRIMARY KEY (x DESC))");
        assertEquals(IndexOrigin.DeclarationSite.TABLE, table.getOrigin().getDeclarationSite());
        assertEquals(IndexConstraint.Kind.PRIMARY_KEY, table.getConstraint().getKind());
        assertEquals(IndexColumn.SortOrder.DESC, table.getKeys().get(0).getSortOrder());
    }

    @Test
    void excludeConstraintKeepsOperatorsAndIsNotUnique() throws JSQLParserException {
        IndexDefinition index = one(
                "ALTER TABLE r ADD CONSTRAINT ex EXCLUDE USING gist (room WITH =, period WITH &&)");
        assertFalse(index.isUnique());
        assertEquals(IndexConstraint.Kind.EXCLUDE, index.getConstraint().getKind());
        assertEquals("gist", index.getUsingMethod());
        assertEquals("&&", index.getKeys().get(1).getExclusionOperator());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ALTER TABLE t ADD CONSTRAINT c UNIQUE (id) DEFERRABLE",
            "ALTER TABLE t ADD CONSTRAINT c PRIMARY KEY (id) DEFERRABLE"})
    void deferrableIsReadWithAndWithoutADialect(String sql) throws JSQLParserException {
        assertEquals(Boolean.TRUE, one(sql).getConstraint().getDeferrable());
        assertEquals(Boolean.TRUE,
                IndexDefinitions.of(CCJSqlParserUtil.parse(sql,
                        parser -> parser.withDialect(Dialect.POSTGRESQL))).getDefinitions().get(0)
                        .getConstraint().getDeferrable());
    }

    @Test
    void oracleStatesOfTheKeyAreRead() throws JSQLParserException {
        IndexConstraint constraint =
                one("CREATE TABLE t (a INT, UNIQUE (a) DISABLE NOVALIDATE)").getConstraint();
        assertEquals(false, constraint.getEnforced());
        assertEquals(false, constraint.getValidated());
    }

    @Test
    void prefixOrFunctionCallKeyIsReported() throws JSQLParserException {
        String sql = "CREATE INDEX ix ON t (a(10))";
        IndexDefinition mySql = one(sql);
        assertEquals(Integer.valueOf(10), mySql.getKeys().get(0).getPrefixLength());
        IndexDefinition postgreSql = IndexDefinitions.of(CCJSqlParserUtil.parse(sql,
                parser -> parser.withDialect(Dialect.POSTGRESQL))).getDefinitions().get(0);
        assertTrue(postgreSql.getKeys().get(0).isExpression());
        for (IndexDefinition definition : List.of(mySql, postgreSql)) {
            IndexDiagnostic diagnostic = definition.getDiagnostics().get(0);
            assertEquals(IndexDiagnostic.Kind.AMBIGUOUS_KEY, diagnostic.getKind());
            assertEquals(Integer.valueOf(0), diagnostic.getKeyIndex());
        }
    }

    @Test
    void whatHasNoFieldIsReported() throws JSQLParserException {
        IndexDefinition index = one("CREATE INDEX ri ON t (a) REVERSE");
        assertEquals(IndexDiagnostic.Kind.UNRECOGNIZED, index.getDiagnostics().get(0).getKind());
        assertEquals(List.of("REVERSE"), index.getDiagnostics().get(0).getTokens());
        assertNull(index.getDiagnostics().get(0).getKeyIndex());
    }

    @Test
    void mySqlTableIndexesAndOptions() throws JSQLParserException {
        List<IndexDefinition> definitions = read("CREATE TABLE t (a INT, b VARCHAR(20), "
                + "INDEX idx (b(10)) USING HASH COMMENT 'x', UNIQUE KEY uk (a) INVISIBLE, "
                + "FULLTEXT KEY ft (b) WITH PARSER ngram)").getDefinitions();
        assertEquals(3, definitions.size());
        IndexDefinition fullText = definitions.stream()
                .filter(d -> "ft".equals(d.getIndexName())).findFirst().get();
        assertTrue(fullText.getIndexKinds().contains("FULLTEXT"));
        assertEquals("PARSER=ngram", fullText.getOptions().get(0).toString());
        IndexDefinition unique = definitions.stream()
                .filter(d -> "uk".equals(d.getIndexName())).findFirst().get();
        assertEquals(IndexDefinition.Visibility.INVISIBLE, unique.getVisibility());
        assertTrue(read("CREATE OR REPLACE INDEX i ON t (a)").isOrReplace());
    }
}

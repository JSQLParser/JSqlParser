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

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.create.index.CreateIndex;
import net.sf.jsqlparser.statement.create.table.CreateTable;
import net.sf.jsqlparser.statement.create.table.Index;
import net.sf.jsqlparser.statement.create.table.IndexOptions;
import net.sf.jsqlparser.statement.create.table.IndexSpecOption;
import net.sf.jsqlparser.statement.create.table.KeyElement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class IndexDeclarationFixesTest {

    @Test
    void notVisibleIsAnInvisibleIndex() throws JSQLParserException {
        String sql = "CREATE INDEX vi ON t (a) NOT VISIBLE";
        CreateIndex createIndex = (CreateIndex) CCJSqlParserUtil.parse(sql);
        List<IndexSpecOption> options = createIndex.getIndex().getSpecOptions();
        assertEquals(1, options.size());
        assertEquals(IndexSpecOption.Kind.VISIBILITY, options.get(0).getKind());
        assertEquals(Boolean.FALSE, options.get(0).getVisible());
        assertEquals(List.of("NOT", "VISIBLE"), createIndex.getTailParameters());
        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    void createOrReplaceIndexKeepsOrReplace() throws JSQLParserException {
        String sql = "CREATE OR REPLACE INDEX idx ON t (a)";
        CreateIndex createIndex = (CreateIndex) CCJSqlParserUtil.parse(sql);
        assertTrue(createIndex.isOrReplace());
        assertSqlCanBeParsedAndDeparsed(sql, true);
        assertFalse(
                ((CreateIndex) CCJSqlParserUtil.parse("CREATE INDEX idx ON t (a)")).isOrReplace());
    }

    @Test
    void sqlServerTableIndexWithClusteringIsAnIndex() throws JSQLParserException {
        String sql = "CREATE TABLE t (a INT, b INT, INDEX ix NONCLUSTERED (b))";
        CreateTable createTable = (CreateTable) CCJSqlParserUtil.parse(sql,
                parser -> parser.withDialect(Dialect.SQLSERVER));
        assertEquals(2, createTable.getColumnDefinitions().size());
        Index index = createTable.getIndexes().get(0);
        assertEquals("ix", index.getName());
        assertEquals(IndexOptions.Clustering.NONCLUSTERED, index.getClustering());
        assertEquals(sql, createTable.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ALTER TABLE t ADD CONSTRAINT uk UNIQUE (a(10) DESC)",
            "ALTER TABLE t ADD CONSTRAINT uk UNIQUE KEY (a(10) DESC)",
            "ALTER TABLE t ADD CONSTRAINT pk PRIMARY KEY (a(10) DESC)"})
    void namedAlterKeyConstraintsReadKeyParts(String sql) throws JSQLParserException {
        Alter alter = (Alter) CCJSqlParserUtil.parse(sql);
        KeyElement key = alter.getAlterExpressions().get(0).getKeyConstraint().getColumns().get(0);
        assertEquals("a", key.getColumnName());
        assertEquals(Integer.valueOf(10), key.getPrefixLength());
        assertEquals(KeyElement.SortOrder.DESC, key.getSortOrder());
        assertNull(key.getExpression());
        assertSqlCanBeParsedAndDeparsed(sql, true);
    }
}

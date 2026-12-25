/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.alter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.create.index.IndexDefinition;
import net.sf.jsqlparser.statement.create.index.IndexDefinitions;
import net.sf.jsqlparser.statement.create.index.IndexStatement;
import net.sf.jsqlparser.statement.create.table.CharsetDeclarations;
import net.sf.jsqlparser.statement.create.table.TableCharset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Reading the actions of an ALTER TABLE one by one gives what reading the statement gives. */
class AlterExpressionReaderTest {

    private static Alter parse(String sql) throws JSQLParserException {
        return (Alter) CCJSqlParserUtil.parse(sql, parser -> parser.withDialect(Dialect.MYSQL));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "ALTER TABLE s.t ADD UNIQUE INDEX uk (a(20) DESC) USING BTREE COMMENT 'x', "
                    + "ADD PRIMARY KEY (id), DROP INDEX old, ALGORITHM=INPLACE, LOCK=NONE",
            "ALTER TABLE t ADD (id INT PRIMARY KEY, code INT, UNIQUE KEY uk (code), INDEX ix (id))",
            "ALTER TABLE t MODIFY a INT UNIQUE, CHANGE b c INT PRIMARY KEY, ADD COLUMN d INT",
            "ALTER TABLE t DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin, ADD INDEX ix (a)",
            "ALTER TABLE t CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_bin, "
                    + "COLLATE utf8mb4_general_ci, MODIFY c VARCHAR(3) CHARACTER SET latin1"})
    void readsEveryActionAsTheStatementDoes(String sql) throws JSQLParserException {
        Alter alter = parse(sql);
        List<IndexDefinition> definitions = new ArrayList<>();
        List<Object> options = new ArrayList<>();
        List<TableCharset.Declaration> declarations = new ArrayList<>();
        for (AlterExpression expression : alter.getAlterExpressions()) {
            IndexStatement read = IndexDefinitions.of(alter.getTable(), expression);
            definitions.addAll(read.getDefinitions());
            options.addAll(read.getStatementOptions());
            declarations.addAll(
                    CharsetDeclarations.ofAlterExpression(expression).getDeclarations());
        }

        IndexStatement whole = IndexDefinitions.of(alter);
        assertEquals(whole.getDefinitions().toString(), definitions.toString());
        assertEquals(whole.getStatementOptions().toString(), options.toString());
        assertEquals(CharsetDeclarations.ofTable(alter).getDeclarations().toString(),
                declarations.toString());
        assertTrue(definitions.size() + declarations.size() > 0);
        for (int i = 0; i < definitions.size(); i++) {
            assertEquals(whole.getDefinitions().get(i).getTable(), definitions.get(i).getTable());
        }
    }

    @Test
    void readsAnExistingIndexUse() throws JSQLParserException {
        Alter alter = (Alter) CCJSqlParserUtil.parse(
                "ALTER TABLE t ADD CONSTRAINT pk PRIMARY KEY USING INDEX ix",
                parser -> parser.withDialect(Dialect.POSTGRESQL));

        IndexStatement read =
                IndexDefinitions.of(alter.getTable(), alter.getAlterExpressions().get(0));

        assertTrue(read.getDefinitions().isEmpty());
        assertEquals("ix", read.getExistingIndexUses().get(0).getExistingIndexName());
    }

    @Test
    void readsAnActionWithoutATable() throws JSQLParserException {
        AlterExpression expression =
                parse("ALTER TABLE t ADD INDEX ix (a)").getAlterExpressions().get(0);

        IndexDefinition index = IndexDefinitions.of(null, expression).getDefinitions().get(0);

        assertEquals("ix", index.getIndexName());
        assertNull(index.getTable());
    }
}

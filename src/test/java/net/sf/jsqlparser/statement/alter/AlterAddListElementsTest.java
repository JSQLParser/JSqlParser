/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.alter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.create.index.IndexDefinition;
import net.sf.jsqlparser.statement.create.index.IndexDefinitions;
import net.sf.jsqlparser.statement.create.table.ConstraintKind;
import net.sf.jsqlparser.statement.create.table.KeyConstraint;
import net.sf.jsqlparser.statement.create.table.NamedConstraint;
import net.sf.jsqlparser.statement.create.table.TableElement;
import net.sf.jsqlparser.util.TablesNamesFinder;
import net.sf.jsqlparser.util.deparser.StatementDeParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** SQL Server and Snowflake ADD lists without parentheses keep every column and constraint. */
class AlterAddListElementsTest {

    private static Alter parse(String sql, Dialect dialect) throws JSQLParserException {
        Alter alter = (Alter) CCJSqlParserUtil.parse(sql, parser -> parser.withDialect(dialect));
        assertEquals(sql, alter.toString());
        StringBuilder deparsed = new StringBuilder();
        alter.accept(new StatementDeParser(deparsed), null);
        assertEquals(sql, deparsed.toString());
        return alter;
    }

    private static String elements(AlterExpression action) {
        return action.getAddGroupElements().stream().map(TableElement::toString)
                .collect(Collectors.joining(" | "));
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"SQLSERVER", "SNOWFLAKE"})
    void keepsEveryConstraintInSourceOrder(Dialect dialect) throws JSQLParserException {
        AlterExpression action = parse(
                "ALTER TABLE t ADD a int, CONSTRAINT u UNIQUE (a), b int, CONSTRAINT v UNIQUE (b)",
                dialect).getAlterExpressions().get(0);

        assertTrue(action.isBareAddList());
        assertFalse(action.useBrackets());
        assertEquals("a int | CONSTRAINT u UNIQUE (a) | b int | CONSTRAINT v UNIQUE (b)",
                elements(action));
        assertEquals("[a, b]", action.getColDataTypeList().stream()
                .map(column -> column.getColumnName()).collect(Collectors.toList()).toString());
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"SQLSERVER", "SNOWFLAKE"})
    void keepsTheClausesOfEachConstraintOnIt(Dialect dialect) throws JSQLParserException {
        Alter alter = parse(
                "ALTER TABLE t ADD a int, CONSTRAINT u UNIQUE (a) USING HASH, CONSTRAINT v UNIQUE (a)",
                dialect);
        AlterExpression action = alter.getAlterExpressions().get(0);

        assertNull(action.getParameters());
        List<IndexDefinition> indexes = IndexDefinitions.of(alter).getDefinitions();
        assertEquals(2, indexes.size());
        assertEquals("u", indexes.get(0).getConstraint().getName());
        assertEquals("HASH", indexes.get(0).getUsingMethod());
        assertEquals("v", indexes.get(1).getConstraint().getName());
        assertNull(indexes.get(1).getUsingMethod());
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"SQLSERVER", "SNOWFLAKE"})
    void findsTheTablesAConstraintOfTheListReferences(Dialect dialect)
            throws JSQLParserException {
        Alter alter = parse(
                "ALTER TABLE t ADD a int, CONSTRAINT fk FOREIGN KEY (a) REFERENCES p(id)",
                dialect);

        Set<String> tables = new TreeSet<>(new TablesNamesFinder<>().getTables(alter));
        assertEquals("[p, t]", tables.toString());
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"SQLSERVER", "SNOWFLAKE"})
    void theSingleConstraintAccessorsKeepReadingTheLastConstraint(Dialect dialect)
            throws JSQLParserException {
        Alter alter = parse("ALTER TABLE t ADD a int, CONSTRAINT u UNIQUE (a), "
                + "CONSTRAINT v UNIQUE (b)", dialect);
        AlterExpression action = alter.getAlterExpressions().get(0);
        TableElement last = action.getAddGroupElements().get(2);

        assertSame(last, action.getConstraint());
        assertSame(last, action.getKeyConstraint());
        assertEquals("[b]", action.getUkColumns().toString());
        assertEquals(ConstraintKind.OTHER, action.getConstraintKind());

        action.setUkColumns(List.of("c"));
        assertEquals("ALTER TABLE t ADD a int, CONSTRAINT u UNIQUE (a), CONSTRAINT v UNIQUE (c)",
                alter.toString());

        NamedConstraint replacement = new KeyConstraint().withType("UNIQUE");
        ((KeyConstraint) replacement).setColumnsNames(List.of("d"));
        action.setConstraint(replacement);
        assertSame(replacement, action.getAddGroupElements().get(2));
        assertEquals("ALTER TABLE t ADD a int, CONSTRAINT u UNIQUE (a), UNIQUE (d)",
                alter.toString());

        action.setConstraint(null);
        assertEquals("ALTER TABLE t ADD a int, CONSTRAINT u UNIQUE (a)", alter.toString());
        assertEquals("u", action.getConstraint().getName());
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"SQLSERVER", "SNOWFLAKE"})
    void printsTheWordsBeforeTheList(Dialect dialect) throws JSQLParserException {
        parse("ALTER TABLE t ADD COLUMN a int, CONSTRAINT u UNIQUE (a)", dialect);
        parse("ALTER TABLE t ADD COLUMN IF NOT EXISTS a int, CONSTRAINT u UNIQUE (a)", dialect);
        parse("ALTER TABLE t ADD COLUMNS a int, CHECK (a > 0), b int", dialect);
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"SQLSERVER", "SNOWFLAKE"})
    void aListOfColumnsOnlyKeepsTheColumnList(Dialect dialect) throws JSQLParserException {
        AlterExpression action = parse("ALTER TABLE t ADD a int, b int", dialect)
                .getAlterExpressions().get(0);

        assertNull(action.getAddGroupElements());
        assertEquals(2, action.getColDataTypeList().size());
    }
}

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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.create.table.ColumnDefinition;
import net.sf.jsqlparser.statement.create.table.ConstraintDeclaration;
import net.sf.jsqlparser.statement.create.table.CreateTable;
import net.sf.jsqlparser.statement.create.table.TableElement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link ConstraintDeclaration#fromElement(TableElement)} reads one element the same way
 * everywhere.
 */
class ConstraintDeclarationFromElementTest {

    private static String kinds(List<ConstraintDeclaration> declarations) {
        return declarations.stream().map(declaration -> String.valueOf(declaration.getKind()))
                .collect(Collectors.joining(", ", "[", "]"));
    }

    @Test
    void readsTheConstraintOptionsOfAColumnInSourceOrder() throws Exception {
        CreateTable table = (CreateTable) CCJSqlParserUtil.parse(
                "CREATE TABLE t (a INT NOT NULL DEFAULT 0 PRIMARY KEY REFERENCES p (id) "
                        + "COMMENT 'x' CHECK (a > 0))",
                parser -> parser.withDialect(Dialect.MYSQL));
        ColumnDefinition column = table.getColumnDefinitions().get(0);

        List<ConstraintDeclaration> declarations = ConstraintDeclaration.fromElement(column);

        assertEquals("[NOT_NULL, PRIMARY_KEY, FOREIGN_KEY, CHECK]", kinds(declarations));
        for (ConstraintDeclaration declaration : declarations) {
            assertSame(column, declaration.getColumn());
        }
    }

    @Test
    void readsATableConstraintAndNothingForAnIndex() throws Exception {
        CreateTable table = (CreateTable) CCJSqlParserUtil.parse(
                "CREATE TABLE t (a INT, CONSTRAINT uk UNIQUE (a), KEY ix (a))",
                parser -> parser.withDialect(Dialect.MYSQL));
        List<TableElement> elements = table.getTableElements();

        assertEquals("[]", kinds(ConstraintDeclaration.fromElement(elements.get(0))));
        assertEquals("[UNIQUE]", kinds(ConstraintDeclaration.fromElement(elements.get(1))));
        assertSame(elements.get(1),
                ConstraintDeclaration.fromElement(elements.get(1)).get(0).getConstraint());
        assertEquals("[]", kinds(ConstraintDeclaration.fromElement(elements.get(2))));
        assertEquals("[]", kinds(ConstraintDeclaration.fromElement(null)));
    }

    @Test
    void agreesWithGetConstraintsOfCreateTable() throws Exception {
        CreateTable table = (CreateTable) CCJSqlParserUtil.parse(
                "CREATE TABLE t (a INT PRIMARY KEY, b INT UNIQUE NOT NULL, "
                        + "CONSTRAINT ck CHECK (a > b), KEY ix (b), c INT REFERENCES p (id))",
                parser -> parser.withDialect(Dialect.MYSQL));
        List<ConstraintDeclaration> perElement = new ArrayList<>();
        for (TableElement element : table.getTableElements()) {
            perElement.addAll(ConstraintDeclaration.fromElement(element));
        }

        List<ConstraintDeclaration> all = table.getConstraints();
        assertEquals(kinds(all), kinds(perElement));
        for (int i = 0; i < all.size(); i++) {
            assertSame(all.get(i).getColumnOption(), perElement.get(i).getColumnOption());
            assertSame(all.get(i).getConstraint(), perElement.get(i).getConstraint());
        }
    }

    @Test
    void readsAColumnOfAnAlterTableAction() throws Exception {
        Alter alter = (Alter) CCJSqlParserUtil.parse(
                "ALTER TABLE t ADD COLUMN id INT AUTO_INCREMENT PRIMARY KEY",
                parser -> parser.withDialect(Dialect.MYSQL));
        AlterExpression.ColumnDataType column =
                alter.getAlterExpressions().get(0).getColDataTypeList().get(0);

        List<ConstraintDeclaration> declarations = ConstraintDeclaration.fromElement(column);

        assertEquals("[PRIMARY_KEY]", kinds(declarations));
        assertSame(column, declarations.get(0).getColumn());
        assertThrows(UnsupportedOperationException.class,
                () -> declarations.add(declarations.get(0)));
    }
}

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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.create.index.CreateIndex;
import net.sf.jsqlparser.statement.create.table.CreateTable;
import net.sf.jsqlparser.statement.create.table.KeyColumnSource;
import net.sf.jsqlparser.statement.create.table.KeyElement;
import net.sf.jsqlparser.util.deparser.StatementDeParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

/** MySQL key parts {@code name(length)}, verified against MySQL 8.4. */
class MySqlKeyPartPrefixLengthTest {
    @ParameterizedTest
    @ValueSource(strings = {
            "CREATE INDEX ix ON t (label(10) DESC, code(5), id)",
            "CREATE TABLE t (id INT, label TEXT, code TEXT, KEY ix (label(10) DESC, code(5), id))",
            "CREATE TABLE t (id INT, label TEXT, code TEXT, "
                    + "UNIQUE KEY ix (label(10) DESC, code(5), id))",
            "CREATE TABLE t (id INT, label TEXT, code TEXT, PRIMARY KEY (label(10) DESC, code(5), id))",
            "ALTER TABLE t ADD INDEX ix (label(10) DESC, code(5), id)",
            "ALTER TABLE t ADD UNIQUE KEY ix (label(10) DESC, code(5), id)"})
    void keepsThePrefixLengthOfEachKeyPart(String sql) throws JSQLParserException {
        for (Dialect dialect : new Dialect[] {null, Dialect.MYSQL, Dialect.MARIADB}) {
            Statement statement = parse(sql, dialect);
            assertEquals(sql, statement.toString(), String.valueOf(dialect));
            List<KeyElement> keys = keyElements(statement);
            assertEquals(Arrays.asList(10, 5, null),
                    Arrays.asList(keys.get(0).getPrefixLength(), keys.get(1).getPrefixLength(),
                            keys.get(2).getPrefixLength()),
                    String.valueOf(dialect));
            assertEquals(List.of("DESC"), keys.get(0).getParams());
            assertEquals(KeyElement.SortOrder.DESC, keys.get(0).getSortOrder());
            assertNull(keys.get(1).getParams());
            assertEquals("label", keys.get(0).getColumnName());
            roundTrip(statement, dialect);
        }
    }

    @Test
    void rendersAChangedPrefixLength() throws JSQLParserException {
        CreateIndex index = (CreateIndex) parse("CREATE INDEX ix ON t (label(10) DESC)", null);
        KeyElement key = index.getIndex().getColumns().get(0);
        key.setPrefixLength(20);
        assertEquals("CREATE INDEX ix ON t (label(20) DESC)", index.toString());
        roundTrip(index, null);
        key.setPrefixLength(null);
        assertEquals("CREATE INDEX ix ON t (label DESC)", index.toString());
        roundTrip(index, null);
        assertEquals("code(5)", new KeyElement("code").withPrefixLength(5).toString());
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"MYSQL", "ORACLE"})
    void keepsOtherParenthesizedParametersAsBefore(Dialect dialect) throws JSQLParserException {
        CreateIndex index = (CreateIndex) parse("CREATE INDEX ix ON t (lower(label))", dialect);
        KeyElement key = index.getIndex().getColumns().get(0);
        assertNull(key.getPrefixLength());
        assertEquals(List.of("(label)"), key.getParams());
    }

    @Test
    void postgreSqlReadsTheSameTextAsAFunctionCall() throws JSQLParserException {
        CreateIndex index =
                (CreateIndex) parse("CREATE INDEX ix ON t (label(10))", Dialect.POSTGRESQL);
        KeyElement key = index.getIndex().getColumns().get(0);
        assertNull(key.getPrefixLength());
        assertInstanceOf(Function.class, key.getExpression());
    }

    private static List<KeyElement> keyElements(Statement statement) {
        List<KeyElement> keys = new ArrayList<>();
        if (statement instanceof CreateIndex) {
            keys.addAll(((CreateIndex) statement).getIndex().getColumns());
        } else if (statement instanceof CreateTable) {
            ((CreateTable) statement).getTableElements().stream()
                    .filter(KeyColumnSource.class::isInstance)
                    .forEach(element -> keys.addAll(((KeyColumnSource) element).getColumns()));
        } else {
            for (AlterExpression expression : ((Alter) statement).getAlterExpressions()) {
                if (expression.getIndex() != null) {
                    keys.addAll(expression.getIndex().getColumns());
                } else if (expression.getConstraint() instanceof KeyColumnSource) {
                    keys.addAll(((KeyColumnSource) expression.getConstraint()).getColumns());
                }
            }
        }
        return keys;
    }

    private static Statement parse(String sql, Dialect dialect) throws JSQLParserException {
        return CCJSqlParserUtil.parse(sql, parser -> {
            if (dialect != null) {
                parser.withDialect(dialect);
            }
        });
    }

    private static void roundTrip(Statement statement, Dialect dialect) throws JSQLParserException {
        StringBuilder output = new StringBuilder();
        statement.accept(new StatementDeParser(output));
        assertEquals(statement.toString(), output.toString());
        assertEquals(output.toString(), parse(output.toString(), dialect).toString());
    }
}

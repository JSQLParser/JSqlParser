/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import org.junit.jupiter.api.Test;

/** {@link ColDataType#getStringArguments()} reads the values of ENUM and SET. */
class ColDataTypeStringArgumentsTest {

    private static ColDataType parse(String type, Dialect dialect) throws JSQLParserException {
        return CCJSqlParserUtil.parseColDataType(type, parser -> {
            if (dialect != null) {
                parser.withDialect(dialect);
            }
        });
    }

    private static List<String> values(ColDataType type) {
        return type.getStringArguments().stream().map(StringValue::getNotExcapedValue)
                .collect(Collectors.toList());
    }

    @Test
    void resolvesDoubledQuotesAndKeepsTheWrittenArguments() throws JSQLParserException {
        for (Dialect dialect : new Dialect[] {null, Dialect.MYSQL, Dialect.MARIADB,
                Dialect.POSTGRESQL}) {
            ColDataType type = parse("ENUM('it''s', 'a,b', '', ' (x) ')", dialect);

            assertEquals(List.of("it's", "a,b", "", " (x) "), values(type));
            assertEquals(List.of("'it''s'", "'a,b'", "''", "' (x) '"), type.getTypeArguments());
            assertEquals(type.getTypeArguments(), type.getArgumentsStringList());
        }
    }

    @Test
    void readsBackslashesAsTheDialectDoes() throws JSQLParserException {
        ColDataType mysql = parse("set('a\\'b', 'c\\\\d', 'e\\nf')", Dialect.MYSQL);
        assertEquals(List.of("a'b", "c\\d", "e\nf"), values(mysql));

        ColDataType standard = parse("enum('c\\\\d', 'e\\nf')", null);
        assertEquals(List.of("c\\\\d", "e\\nf"), values(standard));
        assertEquals(StringValue.Escaping.STANDARD, standard.getStringArgumentEscaping());
    }

    @Test
    void readsDoubleQuotedStringsOfMySql() throws JSQLParserException {
        assertEquals(List.of("a", "it's", "say \"x\""),
                values(parse("enum(\"a\", \"it's\", \"say \"\"x\"\"\")", Dialect.MYSQL)));
    }

    @Test
    void readsTheTypeOfAColumn() throws JSQLParserException {
        CreateTable table = (CreateTable) CCJSqlParserUtil.parse(
                "CREATE TABLE t (c ENUM('x\\'y', 'z') CHARACTER SET latin1 NOT NULL)",
                parser -> parser.withDialect(Dialect.MYSQL));

        assertEquals(List.of("x'y", "z"),
                values(table.getColumnDefinitions().get(0).getColDataType()));
    }

    @Test
    void returnsNoStringsForOtherArguments() throws JSQLParserException {
        for (String type : new String[] {"int", "varchar(10)", "decimal(10, 2)", "varchar(max)",
                "MAP(VARCHAR, INTEGER)", "geometry(Point, 4326)", "timestamp(3) with time zone",
                "STRUCT(\"a\" INTEGER, \"b\" VARCHAR)"}) {
            assertTrue(parse(type, null).getStringArguments().isEmpty(), type);
        }
    }

    @Test
    void readsATypeThatWasNotParsed() {
        ColDataType type = new ColDataType("ENUM").withTypeArguments("'a''b'", "\"c\"", "N'd'");

        assertEquals(List.of("a'b", "d"), values(type));
    }

    @Test
    void escapingDoesNotChangeEquality() throws JSQLParserException {
        ColDataType mysql = parse("enum('a')", Dialect.MYSQL);
        ColDataType built = new ColDataType("enum").withTypeArguments("'a'");

        assertEquals(built, mysql);
        assertEquals(built.hashCode(), mysql.hashCode());
    }
}

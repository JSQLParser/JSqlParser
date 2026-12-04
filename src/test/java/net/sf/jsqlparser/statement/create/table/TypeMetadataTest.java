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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;
import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.CastExpression;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.util.deparser.StatementDeParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TypeMetadataTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "MYSQL | DECIMAL(65, 30) | DECIMAL | 65 | 30",
            "MYSQL | NUMERIC(1, 0) | NUMERIC | 1 | 0",
            "MYSQL | VARCHAR(255) | VARCHAR | 255 |",
            "MYSQL | NATIONAL VARCHAR(20) | NATIONAL VARCHAR | 20 |",
            "MYSQL | mediumint(9) UNSIGNED | mediumint | 9 |",
            "MYSQL | ENUM('a(b)', 'c') | ENUM | |",
            "POSTGRESQL | NUMERIC(1000, 1000) | NUMERIC | 1000 | 1000",
            "POSTGRESQL | NUMERIC(2, -1) | NUMERIC | 2 | -1",
            "POSTGRESQL | NUMERIC(1000, -1000)[] | NUMERIC | 1000 | -1000",
            "POSTGRESQL | pg_catalog.numeric(2, -3) | pg_catalog.numeric | 2 | -3",
            "POSTGRESQL | \"numeric\"(2, -3) | \"numeric\" | 2 | -3",
            "POSTGRESQL | NUMERIC(3, 5) | NUMERIC | 3 | 5",
            "POSTGRESQL | DECIMAL(10) | DECIMAL | 10 |",
            "POSTGRESQL | CHARACTER VARYING(255) | CHARACTER VARYING | 255 |",
            "POSTGRESQL | TIMESTAMP(6) WITH TIME ZONE | TIMESTAMP WITH TIME ZONE | 6 |",
            "POSTGRESQL | TIME(0) WITHOUT TIME ZONE | TIME WITHOUT TIME ZONE | 0 |",
            "POSTGRESQL | NUMERIC(10, 2)[] | NUMERIC | 10 | 2",
            "POSTGRESQL | INTERVAL(6) | INTERVAL | 6 |"})
    void exposesMetadataAcrossFragmentsDdlAndPostgreSqlCasts(Dialect dialect, String typeName,
            String base, Integer precision, Integer scale) throws JSQLParserException {
        ColDataType fragment = parseType(typeName, dialect);
        assertMetadata(fragment, base, precision, scale);
        CreateTable table = (CreateTable) CCJSqlParserUtil.parse(
                "CREATE TABLE type_case (v " + typeName + ")", p -> p.withDialect(dialect));
        assertMetadata(table.getColumnDefinitions().get(0).getColDataType(), base, precision,
                scale);
        assertMetadata(parseType(fragment.toString(), dialect), base, precision, scale);
        if (dialect == Dialect.POSTGRESQL) {
            PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse(
                    "SELECT CAST(NULL AS " + typeName + ")", p -> p.withDialect(dialect));
            CastExpression cast = select.getSelectItem(0).getExpression(CastExpression.class);
            assertMetadata(cast.getColDataType(), base, precision, scale);
        }
    }

    // MySQL BLOB/TEXT family boundaries and the signed-int boundary, verified on MySQL 8.4.
    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "255", "256", "65535", "65536", "16777215",
            "16777216", "2147483647", "2147483648", "4294967295"})
    void keepsLargeMySqlLengthsAsWrittenThroughBothRenderers(String length)
            throws JSQLParserException {
        Integer precision = new BigInteger(length).bitLength() < Integer.SIZE
                ? Integer.valueOf(length)
                : null;
        for (String name : List.of("BLOB", "TEXT")) {
            ColDataType fragment = parseType(name + "(" + length + ")", Dialect.MYSQL);
            assertMetadata(fragment, name, precision, null);
            assertEquals(List.of(length), fragment.getArgumentsStringList());
            CreateTable table = (CreateTable) CCJSqlParserUtil.parse(
                    "CREATE TABLE type_case (v " + name + "(" + length + "))",
                    p -> p.withDialect(Dialect.MYSQL));
            StringBuilder visitor = new StringBuilder();
            table.accept(new StatementDeParser(visitor));
            for (String rendered : List.of(table.toString(), visitor.toString())) {
                CreateTable reparsed = (CreateTable) CCJSqlParserUtil.parse(rendered,
                        p -> p.withDialect(Dialect.MYSQL));
                ColDataType type = reparsed.getColumnDefinitions().get(0).getColDataType();
                assertEquals(List.of(length), type.getArgumentsStringList());
                assertEquals(precision, type.getPrecision());
            }
        }
    }

    @Test
    void keepsMaxAsAnArgumentInsteadOfANumber() throws JSQLParserException {
        ColDataType max = parseType("VARCHAR(MAX)", Dialect.SQLSERVER);
        assertMetadata(max, "VARCHAR", null, null);
        assertEquals(List.of("MAX"), max.getArgumentsStringList());
        assertEquals("VARCHAR (MAX)", max.toString());
        ColDataType literal = parseType("BLOB(2147483647)", Dialect.MYSQL);
        assertMetadata(literal, "BLOB", Integer.MAX_VALUE, null);
        assertEquals("BLOB (2147483647)", literal.toString());
    }

    @Test
    void buildsATypeFromItsNameAndArguments() {
        ColDataType negative = new ColDataType("numeric").addArgumentsStringList("2", "-1");
        assertMetadata(negative, "numeric", 2, -1);
        assertEquals("numeric (2, -1)", negative.toString());

        ColDataType max = new ColDataType("VARCHAR").addArgumentsStringList("MAX");
        assertMetadata(max, "VARCHAR", null, null);
        assertEquals("VARCHAR (MAX)", max.toString());

        ColDataType zoned = new ColDataType("TIMESTAMP WITH TIME ZONE").addArgumentsStringList("3");
        assertMetadata(zoned, "TIMESTAMP WITH TIME ZONE", 3, null);
        assertEquals("TIMESTAMP(3) WITH TIME ZONE", zoned.toString());

        ColDataType omitted = new ColDataType("numeric");
        assertMetadata(omitted, "numeric", null, null);
        assertEquals("numeric", omitted.toString());
    }

    @Test
    void precisionAndScaleFollowTheArguments() throws JSQLParserException {
        ColDataType type = parseType("BLOB(4294967295)", Dialect.MYSQL);
        assertNull(type.getPrecision());
        type.setArgumentsStringList(List.of("5"));
        assertEquals(5, type.getPrecision());
        assertEquals("BLOB (5)", type.toString());
        type = parseType("DECIMAL(10, 2)", Dialect.MYSQL);
        type.setArgumentsStringList(List.of("12", "4"));
        assertMetadata(type, "DECIMAL", 12, 4);
        assertEquals("DECIMAL (12, 4)", type.toString());
        type.setArgumentsStringList(null);
        assertMetadata(type, "DECIMAL", null, null);
        assertEquals("DECIMAL", type.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"odd(type)\"", "public.\"odd(type)\"", "\"a\"\"(b)\""})
    void retainsQuotedParenthesesAndQualification(String name) throws JSQLParserException {
        assertEquals(name, parseType(name, Dialect.POSTGRESQL).getDataType());
        ColDataType manual = new ColDataType(name).addArgumentsStringList("10", "2");
        assertMetadata(manual, name, 10, 2);
        assertEquals(name + " (10, 2)", manual.toString());
        assertEquals(manual, parseType(manual.toString(), Dialect.POSTGRESQL));
    }

    @Test
    void joinsTheWordsOfAQualifiedName() {
        ColDataType type = new ColDataType();
        type.setDataType(List.of("app", "\"kind(1)\""));
        assertEquals("app.\"kind(1)\"", type.getDataType());
        assertEquals("app.\"kind(1)\"", type.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"BLOB(-)", "BLOB(1.5)", "BLOB(4294967295", "DECIMAL(10,)"})
    void rejectsMalformedNumericParameters(String type) {
        assertThrows(JSQLParserException.class, () -> parseType(type, Dialect.MYSQL));
    }

    @Test
    void leavesDatabaseSpecificRangeValidationToTheDatabase() throws JSQLParserException {
        // Syntactically numeric, but MySQL rejects this BLOB length as out of range.
        String length = "18446744073709551616";
        ColDataType type = parseType("BLOB(" + length + ")", Dialect.MYSQL);
        assertEquals(List.of(length), type.getArgumentsStringList());
        assertNull(type.getPrecision());
    }

    @Test
    void preservesSignedGenericArgumentsWithoutTreatingThemAsLengths() throws JSQLParserException {
        // The shared type-argument grammar accepts signed integers; MySQL rejects this length.
        ColDataType type = parseType("BLOB(-1)", Dialect.MYSQL);
        assertEquals(List.of("-1"), type.getArgumentsStringList());
        assertMetadata(type, "BLOB", null, null);
        assertEquals(List.of("-1"),
                parseType(type.toString(), Dialect.MYSQL).getArgumentsStringList());
    }

    private static ColDataType parseType(String sql, Dialect dialect) throws JSQLParserException {
        return CCJSqlParserUtil.parseColDataType(sql, p -> p.withDialect(dialect));
    }

    private static void assertMetadata(ColDataType type, String name, Integer precision,
            Integer scale) {
        assertEquals(name, type.getDataType());
        assertEquals(precision, type.getPrecision());
        assertEquals(scale, type.getScale());
    }
}

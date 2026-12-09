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

import java.util.Arrays;
import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.create.table.ColDataType.CharacterSetSyntax;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * {@link ColDataType#getTypeName()} and {@link ColDataType#getTypeArguments()} hold the name and
 * the arguments apart for every type, while {@link ColDataType#getDataType()} and
 * {@link ColDataType#getArgumentsStringList()} return what they returned before.
 */
class ColDataTypeNameAndArgumentsTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', nullValues = "-", value = {
            // spelling | type name | type arguments | getDataType() | getArgumentsStringList()
            "VARCHAR(255) | VARCHAR | 255 | VARCHAR (255) | -",
            "DECIMAL(10, 2) | DECIMAL | 10;2 | DECIMAL (10, 2) | -",
            "VARCHAR(MAX) | VARCHAR | MAX | VARCHAR (MAX) | -",
            "TIMESTAMP(3) WITH TIME ZONE | TIMESTAMP WITH TIME ZONE | 3"
                    + " | TIMESTAMP(3) WITH TIME ZONE | -",
            "CHAR(10 BYTE) | CHAR | 10 BYTE | CHAR (10 BYTE) | -",
            "pg_catalog.varchar(10) | pg_catalog.varchar | 10 | pg_catalog.varchar (10) | -",
            "mediumint(8) | mediumint | 8 | mediumint | 8",
            "ENUM('a', 'b') | ENUM | 'a';'b' | ENUM | 'a';'b'",
            "VARCHAR2(10 CHAR) | VARCHAR2 | 10 CHAR | VARCHAR2 | 10 CHAR",
            "INT | INT | - | INT | -"})
    void readsTheNameAndTheArgumentsApartAndKeepsTheEarlierAccessors(String spelling,
            String typeName, String typeArguments, String dataType, String argumentsStringList)
            throws JSQLParserException {
        ColDataType type = CCJSqlParserUtil.parseColDataType(spelling);

        assertEquals(typeName, type.getTypeName());
        assertEquals(list(typeArguments), type.getTypeArguments());
        assertEquals(dataType, type.getDataType());
        assertEquals(list(argumentsStringList), type.getArgumentsStringList());
    }

    @Test
    void readsAnOmittedNumberAsTheWildcardArgument() throws JSQLParserException {
        ColDataType number = CCJSqlParserUtil.parseColDataType("NUMBER(*, 0)",
                parser -> parser.withDialect(Dialect.ORACLE));

        assertEquals("NUMBER", number.getTypeName());
        assertEquals(Arrays.asList("*", "0"), number.getTypeArguments());
        assertEquals("NUMBER (*, 0)", number.getDataType());
        assertNull(number.getPrecision());
        assertEquals(0, number.getScale());
    }

    @Test
    void givesANameWithItsArgumentsTheTypeTheParserGivesIt() throws JSQLParserException {
        ColDataType parsed = CCJSqlParserUtil.parseColDataType("VARCHAR(10)");
        ColDataType named = new ColDataType("VARCHAR (10)");

        assertEquals(parsed, named);
        assertEquals("VARCHAR", named.getTypeName());
        assertEquals(List.of("10"), named.getTypeArguments());
        assertEquals("VARCHAR (10)", named.getDataType());
        assertNull(named.getArgumentsStringList());
        assertEquals("VARCHAR (10)", named.toString());

        ColDataType zoned = new ColDataType().withDataType("TIMESTAMP(3) WITH TIME ZONE");
        assertEquals("TIMESTAMP WITH TIME ZONE", zoned.getTypeName());
        assertEquals(List.of("3"), zoned.getTypeArguments());
        assertEquals("TIMESTAMP(3) WITH TIME ZONE", zoned.toString());
    }

    @Test
    void replacesTheArgumentsKeptInTheNameWithTheName() throws JSQLParserException {
        // setDataType() replaced the whole name, arguments included, before
        ColDataType renamed = CCJSqlParserUtil.parseColDataType("VARCHAR(10)");
        renamed.setDataType("STRING");
        assertEquals("STRING", renamed.toString());
        assertNull(renamed.getTypeArguments());

        // setTypeName() keeps the arguments
        ColDataType retyped = CCJSqlParserUtil.parseColDataType("VARCHAR(10)");
        retyped.setTypeName("NVARCHAR");
        assertEquals("NVARCHAR (10)", retyped.toString());
        assertEquals("NVARCHAR", retyped.getDataType());
        assertEquals(List.of("10"), retyped.getArgumentsStringList());

        // setTypeArguments() keeps the name
        ColDataType resized = CCJSqlParserUtil.parseColDataType("DECIMAL(10, 2)");
        resized.setTypeArguments(List.of("12", "4"));
        assertEquals("DECIMAL (12, 4)", resized.toString());
        assertEquals("DECIMAL", resized.getDataType());
    }

    @Test
    void buildsATypeFromItsNameAndArguments() {
        ColDataType decimal =
                new ColDataType().withTypeName("DECIMAL").withTypeArguments("10", "2");

        assertEquals("DECIMAL (10, 2)", decimal.toString());
        assertEquals("DECIMAL", decimal.getDataType());
        assertEquals(List.of("10", "2"), decimal.getArgumentsStringList());

        ColDataType zoned = new ColDataType().withTypeName("TIMESTAMP WITH TIME ZONE")
                .withTypeArguments("6");
        assertEquals("TIMESTAMP(6) WITH TIME ZONE", zoned.toString());
    }

    @Test
    void readsTheLengthOfAWeightStringCast() throws JSQLParserException {
        ColDataType type = CCJSqlParserUtil.parseColDataType("CHAR(3)");

        assertEquals("CHAR", type.getTypeName());
        assertEquals(List.of("3"), type.getTypeArguments());
        assertEquals("CHAR (3)", type.getDataType());
        assertEquals(3, type.getPrecision());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"CREATE TABLE t (c CHAR BYTE)", "CREATE TABLE t (c CHAR (16) BYTE)"})
    void readsMySqlByteAsTheBinaryCharacterSet(String sql) throws JSQLParserException {
        CreateTable create = (CreateTable) CCJSqlParserUtil.parse(sql,
                parser -> parser.withDialect(Dialect.MYSQL));
        ColDataType type = create.getColumnDefinitions().get(0).getColDataType();

        assertEquals("binary", type.getCharacterSet());
        assertEquals(CharacterSetSyntax.BYTE, type.getCharacterSetSyntax());
        assertEquals(sql, create.toString());
    }

    private static List<String> list(String values) {
        return values == null ? null : Arrays.asList(values.split(";"));
    }
}

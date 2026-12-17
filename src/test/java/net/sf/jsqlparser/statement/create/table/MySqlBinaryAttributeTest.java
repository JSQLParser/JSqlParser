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

import net.sf.jsqlparser.expression.CastExpression;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.create.table.ColDataType.BinaryAttribute;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.util.deparser.StatementDeParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * MySQL's BINARY attribute of a character type. The attribute selects the binary collation of the
 * column's character set and may stand before or after the character set; it is not the character
 * set named binary. In MySQL 8.4, {@code VARCHAR(3) CHARACTER SET latin1 BINARY} and
 * {@code VARCHAR(3) BINARY CHARACTER SET latin1} are latin1 columns with the collation latin1_bin,
 * and {@code VARCHAR(3) CHARACTER SET binary} is a VARBINARY(3) column.
 */
class MySqlBinaryAttributeTest {
    private static Statement parse(String sql) throws Exception {
        return CCJSqlParserUtil.parse(sql, p -> p.withDialect(Dialect.MYSQL));
    }

    private static ColumnDefinition column(String type) throws Exception {
        CreateTable table = (CreateTable) parse("CREATE TABLE t (c " + type + ")");
        return table.getColumnDefinitions().get(0);
    }

    /** The column type, then the attribute, type name, character set and printed type. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "-", value = {
            "VARCHAR(3) BINARY | AFTER_CHARACTER_SET | VARCHAR | - | VARCHAR (3) BINARY",
            "VARCHAR(3) binary | AFTER_CHARACTER_SET | VARCHAR | - | VARCHAR (3) BINARY",
            "CHAR BINARY | AFTER_CHARACTER_SET | CHAR | - | CHAR BINARY",
            "TEXT BINARY | AFTER_CHARACTER_SET | TEXT | - | TEXT BINARY",
            "CHARACTER VARYING(3) BINARY | AFTER_CHARACTER_SET | CHARACTER VARYING | - | CHARACTER VARYING (3) BINARY",
            "NATIONAL VARCHAR(3) BINARY | AFTER_CHARACTER_SET | NATIONAL VARCHAR | - | NATIONAL VARCHAR (3) BINARY",
            "VARCHAR(3) CHARACTER SET latin1 BINARY | AFTER_CHARACTER_SET | VARCHAR | latin1 | VARCHAR (3) CHARACTER SET latin1 BINARY",
            "VARCHAR(3) BINARY CHARACTER SET latin1 | BEFORE_CHARACTER_SET | VARCHAR | latin1 | VARCHAR (3) BINARY CHARACTER SET latin1",
            "CHAR BINARY CHARSET latin1 | BEFORE_CHARACTER_SET | CHAR | latin1 | CHAR BINARY CHARSET latin1",
            "ENUM('a') BINARY CHAR SET latin1 | BEFORE_CHARACTER_SET | ENUM | latin1 | ENUM ('a') BINARY CHAR SET latin1",
            "VARCHAR(3) BINARY ASCII | BEFORE_CHARACTER_SET | VARCHAR | latin1 | VARCHAR (3) BINARY ASCII",
            "VARCHAR(3) ASCII BINARY | AFTER_CHARACTER_SET | VARCHAR | latin1 | VARCHAR (3) ASCII BINARY",
            "VARCHAR(3) BINARY UNICODE | BEFORE_CHARACTER_SET | VARCHAR | ucs2 | VARCHAR (3) BINARY UNICODE",
            "VARCHAR(3) BINARY CHARACTER SET binary | BEFORE_CHARACTER_SET | VARCHAR | binary | VARCHAR (3) BINARY CHARACTER SET binary",
            "VARCHAR(3) CHARACTER SET binary | - | VARCHAR | binary | VARCHAR (3) CHARACTER SET binary",
            "VARCHAR(3) BYTE | - | VARCHAR | binary | VARCHAR (3) BYTE",
            "BINARY | - | BINARY | - | BINARY",
            "BINARY(3) | - | BINARY | - | BINARY (3)",
            "VARBINARY(3) | - | VARBINARY | - | VARBINARY (3)",
            "LONG VARBINARY | - | LONG VARBINARY | - | LONG VARBINARY"
    })
    void readsTheAttributeApartFromTheTypeAndTheCharacterSet(String written,
            BinaryAttribute attribute, String typeName, String characterSet, String printed)
            throws Exception {
        ColumnDefinition column = column(written);
        ColDataType type = column.getColDataType();
        assertEquals(attribute, type.getBinaryAttribute());
        assertEquals(typeName, type.getTypeName());
        assertEquals(characterSet, type.getCharacterSet());
        assertEquals(printed, type.toString());
        assertNull(column.getColumnSpecs());

        Statement statement = parse("CREATE TABLE t (c " + written + ")");
        StringBuilder deparsed = new StringBuilder();
        statement.accept(new StatementDeParser(deparsed), null);
        assertEquals("CREATE TABLE t (c " + printed + ")", deparsed.toString());
        assertEquals(statement.toString(), parse(statement.toString()).toString());
        assertEquals(type, column(printed).getColDataType());
    }

    @Test
    void keepsTheColumnOptionsThatFollow() throws Exception {
        ColumnDefinition column = column("VARCHAR(3) BINARY NOT NULL DEFAULT 'a'");
        assertEquals(BinaryAttribute.AFTER_CHARACTER_SET,
                column.getColDataType().getBinaryAttribute());
        assertEquals("[NOT, NULL, DEFAULT, 'a']", column.getColumnSpecs().toString());
        assertEquals("c VARCHAR (3) BINARY NOT NULL DEFAULT 'a'", column.toString());
    }

    /** MySQL rejects BINARY after a column attribute, so it is not the attribute of the type. */
    @Test
    void leavesBinaryAfterAColumnOptionOpaque() throws Exception {
        ColumnDefinition column = column("VARCHAR(3) COLLATE latin1_bin BINARY");
        assertNull(column.getColDataType().getBinaryAttribute());
        assertEquals("[COLLATE, latin1_bin, BINARY]", column.getColumnSpecs().toString());
    }

    @Test
    void readsTheAttributeInAlterTableAndCast() throws Exception {
        Alter alter = (Alter) parse("ALTER TABLE t MODIFY c VARCHAR(3) BINARY CHARACTER SET latin1,"
                + " ADD d CHAR(1) BINARY");
        assertEquals(BinaryAttribute.BEFORE_CHARACTER_SET, alter.getAlterExpressions().get(0)
                .getColDataTypeList().get(0).getColDataType().getBinaryAttribute());
        assertEquals(BinaryAttribute.AFTER_CHARACTER_SET, alter.getAlterExpressions().get(1)
                .getColDataTypeList().get(0).getColDataType().getBinaryAttribute());
        assertEquals("ALTER TABLE t MODIFY c VARCHAR (3) BINARY CHARACTER SET latin1,"
                + " ADD d CHAR (1) BINARY", alter.toString());

        PlainSelect select = (PlainSelect) parse("SELECT CAST(a AS CHAR(3) BINARY) FROM t");
        ColDataType type =
                ((CastExpression) select.getSelectItem(0).getExpression()).getColDataType();
        assertEquals(BinaryAttribute.AFTER_CHARACTER_SET, type.getBinaryAttribute());
        assertEquals("SELECT CAST(a AS CHAR (3) BINARY) FROM t", select.toString());
    }

    @Test
    void readsTheAttributeWithoutADialect() throws Exception {
        CreateTable table = (CreateTable) CCJSqlParserUtil
                .parse("CREATE TABLE t (c VARCHAR(3) BINARY CHARACTER SET latin1)");
        ColDataType type = table.getColumnDefinitions().get(0).getColDataType();
        assertEquals(BinaryAttribute.BEFORE_CHARACTER_SET, type.getBinaryAttribute());
        assertEquals("latin1", type.getCharacterSet());
    }

    @Test
    void printsAndComparesAnAttributeSetThroughTheApi() {
        ColDataType type = new ColDataType("VARCHAR").withCharacterSet("latin1");
        ColDataType plain = new ColDataType("VARCHAR").withCharacterSet("latin1");
        assertEquals(plain, type);
        type.setBinaryAttribute(BinaryAttribute.BEFORE_CHARACTER_SET);
        assertEquals("VARCHAR BINARY CHARACTER SET latin1", type.toString());
        assertNotEquals(plain, type);
        type.setBinaryAttribute(BinaryAttribute.AFTER_CHARACTER_SET);
        assertEquals("VARCHAR CHARACTER SET latin1 BINARY", type.toString());
        assertEquals(type, plain.withBinaryAttribute(BinaryAttribute.AFTER_CHARACTER_SET));
        assertEquals(type.hashCode(), plain.hashCode());
        type.setBinaryAttribute(null);
        assertEquals("VARCHAR CHARACTER SET latin1", type.toString());
    }
}

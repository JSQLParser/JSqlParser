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

import java.util.List;
import java.util.function.Consumer;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParser;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.create.table.ColDataType.CharacterSetSyntax;
import net.sf.jsqlparser.statement.create.table.TableCharset.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharsetDeclarationsTest {
    private static final Consumer<CCJSqlParser> MYSQL = p -> p.withDialect(Dialect.MYSQL);

    private static TableCharset table(String sql) throws Exception {
        return CharsetDeclarations.ofTable(CCJSqlParserUtil.parse(sql, MYSQL));
    }

    private static ColumnCharset column(String type) throws Exception {
        CreateTable table =
                (CreateTable) CCJSqlParserUtil.parse("CREATE TABLE t (c " + type + ")", MYSQL);
        return CharsetDeclarations.ofColumn(table.getColumnDefinitions().get(0));
    }

    /** The statement and its declarations as TableCharset prints them. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "CREATE TABLE t (a INT) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin | [DEFAULT_CHARACTER_SET utf8mb4, DEFAULT_COLLATION COLLATE utf8mb4_bin]",
            "ALTER TABLE t DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin | [DEFAULT_CHARACTER_SET utf8mb4, DEFAULT_COLLATION COLLATE utf8mb4_bin]",
            "ALTER TABLE t DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin | [DEFAULT_CHARACTER_SET utf8mb4, DEFAULT_COLLATION COLLATE utf8mb4_bin]",
            "CREATE TABLE t (a INT) CHAR SET utf8mb4 | [DEFAULT_CHARACTER_SET utf8mb4]",
            "ALTER TABLE t CHAR SET utf8mb4 | [DEFAULT_CHARACTER_SET utf8mb4]",
            "CREATE TABLE t (a INT) COLLATE utf8mb4_bin | [DEFAULT_COLLATION COLLATE utf8mb4_bin]",
            "ALTER TABLE t DEFAULT COLLATE = utf8mb4_bin | [DEFAULT_COLLATION COLLATE utf8mb4_bin]",
            "ALTER TABLE t COLLATE utf8mb4_bin, CHARACTER SET utf8mb4 | [DEFAULT_COLLATION COLLATE utf8mb4_bin, DEFAULT_CHARACTER_SET utf8mb4]",
            "ALTER TABLE t ENGINE=InnoDB, CHARSET latin1, ADD COLUMN c INT, COMMENT 'x' | [DEFAULT_CHARACTER_SET latin1]",
            "ALTER TABLE t CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_bin | [CONVERT_TO utf8mb4 COLLATE utf8mb4_bin]",
            "ALTER TABLE t CONVERT TO CHAR SET latin1, DEFAULT CHARACTER SET latin1 | [CONVERT_TO latin1, DEFAULT_CHARACTER_SET latin1]",
            "ALTER TABLE t CONVERT TO CHARACTER SET DEFAULT | [CONVERT_TO DEFAULT]",
            "CREATE TABLE t (a INT) ENGINE=InnoDB COMMENT='x' | []",
            "ALTER TABLE t ADD COLUMN c VARCHAR(3) CHARACTER SET latin1 | []",
            "CREATE INDEX i ON t (a) | []"
    })
    void readsTableDeclarationsInSourceOrder(String sql, String declarations) throws Exception {
        assertEquals(declarations, table(sql).toString());
    }

    @Test
    void returnsTheSameDeclarationsForCreateAndAlter() throws Exception {
        TableCharset create =
                table("CREATE TABLE t (a INT) DEFAULT CHARSET='utf8mb4' COLLATE `utf8mb4_bin`");
        TableCharset alter = table("ALTER TABLE t DEFAULT CHARSET='utf8mb4' COLLATE `utf8mb4_bin`");
        assertEquals(create, alter);
        assertEquals(create.hashCode(), alter.hashCode());
        assertEquals("utf8mb4", create.getDefaultCharacterSet().getUnquotedName());
        assertEquals("utf8mb4_bin", create.getDefaultCollation().getUnquotedName());
        assertNull(create.getConversion());
        assertFalse(create.isEmpty());
    }

    @Test
    void givesASingleValueOnlyForASingleDeclaration() throws Exception {
        TableCharset repeated =
                table("ALTER TABLE t COLLATE utf8mb4_bin, COLLATE utf8mb4_general_ci,"
                        + " CHARACTER SET utf8mb4");
        assertNull(repeated.getDefaultCollation());
        assertEquals(2, repeated.getDeclarations(Kind.DEFAULT_COLLATION).size());
        assertEquals("utf8mb4_general_ci",
                repeated.getDeclarations(Kind.DEFAULT_COLLATION).get(1).getCollation()
                        .getUnquotedName());
        assertEquals("utf8mb4", repeated.getDefaultCharacterSet().getUnquotedName());

        TableCharset none = table("ALTER TABLE t ADD COLUMN c INT");
        assertTrue(none.isEmpty());
        assertNull(none.getDefaultCharacterSet());
        assertNull(none.getDefaultCollation());
    }

    @Test
    void keepsTheCollationOfAConversionOnTheConversion() throws Exception {
        TableCharset charset =
                table("ALTER TABLE t CONVERT TO CHARSET utf8mb4 COLLATE utf8mb4_bin");
        TableCharset.Declaration conversion = charset.getConversion();
        assertEquals(Kind.CONVERT_TO, conversion.getKind());
        assertEquals("utf8mb4", conversion.getCharacterSet().getUnquotedName());
        assertEquals("utf8mb4_bin", conversion.getCollation().getUnquotedName());
        assertNull(charset.getDefaultCharacterSet());
        assertNull(charset.getDefaultCollation());
    }

    @Test
    void tellsTheDefaultKeywordFromAName() throws Exception {
        DeclaredName keyword = table("ALTER TABLE t CONVERT TO CHARACTER SET DEFAULT")
                .getConversion().getCharacterSet();
        assertTrue(keyword.isDefault());
        assertNull(keyword.getUnquotedName());
        assertTrue(keyword.getParts().isEmpty());
        assertEquals("DEFAULT", keyword.toString());

        DeclaredName name = DeclaredName.of("'default'");
        assertFalse(name.isDefault());
        assertEquals("default", name.getUnquotedName());
    }

    /** The written name, its unquoted form, the number of parts and the quoting of the last. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '\u0000', value = {
            "utf8mb4 | utf8mb4 | 1 | NONE",
            "'utf8mb4' | utf8mb4 | 1 | SINGLE",
            "`utf8mb4_bin` | utf8mb4_bin | 1 | BACKTICK",
            "\"C\" | C | 1 | DOUBLE",
            "pg_catalog.\"en_US\" | pg_catalog.en_US | 2 | DOUBLE",
            "\"my.schema\".\"a\"\"b\" | my.schema.a\"b | 2 | DOUBLE",
            "[Latin1_General_CI_AS] | Latin1_General_CI_AS | 1 | BRACKET"
    })
    void unquotesNamesPartByPart(String written, String name, int parts, DeclaredName.Quote quote) {
        DeclaredName charsetName = DeclaredName.of(written);
        assertEquals(name, charsetName.getUnquotedName());
        assertEquals(parts, charsetName.getParts().size());
        assertEquals(quote, charsetName.getParts().get(parts - 1).getQuote());
        assertEquals(written, charsetName.toString());
        assertEquals(charsetName, DeclaredName.of(written));
        assertNull(DeclaredName.of(null));
    }

    /** The column type and options, then character set, collation, BINARY, NATIONAL, shorthand. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "-", value = {
            "VARCHAR(3) | - | - | false | false | -",
            "VARCHAR(3) CHARACTER SET latin1 | latin1 | - | false | false | -",
            "VARCHAR(3) CHARSET 'latin1' COLLATE `latin1_bin` NOT NULL | latin1 | latin1_bin | false | false | -",
            "VARCHAR(3) CHAR SET latin1 | latin1 | - | false | false | -",
            "VARCHAR(3) DEFAULT 'N' COLLATE utf8mb4_bin | - | utf8mb4_bin | false | false | -",
            "VARCHAR(3) BINARY | - | - | true | false | -",
            "VARCHAR(3) BINARY CHARACTER SET latin1 | latin1 | - | true | false | -",
            "VARCHAR(3) CHARACTER SET latin1 BINARY | latin1 | - | true | false | -",
            "VARCHAR(3) CHARACTER SET binary | binary | - | false | false | -",
            "VARCHAR(3) ASCII | latin1 | - | false | false | ASCII",
            "VARCHAR(3) UNICODE BINARY | ucs2 | - | true | false | UNICODE",
            "VARCHAR(3) BYTE | binary | - | false | false | BYTE",
            "NATIONAL VARCHAR(3) | - | - | false | true | -",
            "NCHAR(3) BINARY | - | - | true | true | -",
            "INT NOT NULL | - | - | false | false | -"
    })
    void readsColumnDeclarations(String written, String characterSet, String collation,
            boolean binary, boolean national, CharacterSetSyntax shorthand) throws Exception {
        ColumnCharset charset = column(written);
        assertEquals(characterSet,
                charset.getCharacterSet() == null ? null
                        : charset.getCharacterSet().getUnquotedName());
        assertEquals(collation,
                charset.getCollation() == null ? null : charset.getCollation().getUnquotedName());
        assertEquals(binary, charset.hasBinaryAttribute());
        assertEquals(national, charset.isNational());
        assertEquals(shorthand, charset.getShorthand());
        assertEquals(characterSet == null && collation == null && !binary && !national,
                charset.isEmpty());
    }

    @Test
    void readsTheColumnsOfAlterTableLikeThoseOfCreateTable() throws Exception {
        Alter alter = (Alter) CCJSqlParserUtil.parse("ALTER TABLE t"
                + " ADD COLUMN a VARCHAR(3) CHARACTER SET latin1 COLLATE latin1_bin,"
                + " MODIFY b VARCHAR(3) BINARY,"
                + " CHANGE c d TEXT COLLATE utf8mb4_bin", MYSQL);
        ColumnCharset added = CharsetDeclarations
                .ofColumn(alter.getAlterExpressions().get(0).getColDataTypeList().get(0));
        assertEquals("latin1", added.getCharacterSet().getUnquotedName());
        assertEquals("latin1_bin", added.getCollation().getUnquotedName());
        assertEquals(column("VARCHAR(3) CHARACTER SET latin1 COLLATE latin1_bin").toString(),
                added.toString());
        assertTrue(CharsetDeclarations
                .ofColumn(alter.getAlterExpressions().get(1).getColDataTypeList().get(0))
                .hasBinaryAttribute());
        assertEquals("utf8mb4_bin", CharsetDeclarations
                .ofColumn(alter.getAlterExpressions().get(2).getColDataTypeList().get(0))
                .getCollation().getUnquotedName());
    }

    @Test
    void readsAQualifiedPostgreSqlCollation() throws Exception {
        Statement statement = CCJSqlParserUtil.parse(
                "CREATE TABLE t (a TEXT COLLATE pg_catalog.\"en_US\", b TEXT COLLATE \"C\")",
                p -> p.withDialect(Dialect.POSTGRESQL));
        List<ColumnDefinition> columns = ((CreateTable) statement).getColumnDefinitions();
        DeclaredName qualified = CharsetDeclarations.ofColumn(columns.get(0)).getCollation();
        assertEquals("pg_catalog.en_US", qualified.getUnquotedName());
        assertEquals("pg_catalog", qualified.getParts().get(0).getText());
        assertEquals(DeclaredName.Quote.NONE, qualified.getParts().get(0).getQuote());
        assertEquals("en_US", qualified.getParts().get(1).getText());
        assertEquals("C",
                CharsetDeclarations.ofColumn(columns.get(1)).getCollation().getUnquotedName());

        Alter alter = (Alter) CCJSqlParserUtil.parse(
                "ALTER TABLE t ALTER COLUMN a TYPE TEXT COLLATE \"C\"",
                p -> p.withDialect(Dialect.POSTGRESQL));
        assertEquals("C", CharsetDeclarations
                .ofColumn(alter.getAlterExpressions().get(0).getColDataTypeList().get(0))
                .getCollation().getUnquotedName());
        assertTrue(CharsetDeclarations.ofTable(statement).isEmpty());
    }

    @Test
    void readsOraclesDefaultCollationLikeAMySqlTableCollation() throws Exception {
        Consumer<CCJSqlParser> oracle = p -> p.withDialect(Dialect.ORACLE);
        TableCharset create = CharsetDeclarations.ofTable(CCJSqlParserUtil.parse(
                "CREATE TABLE t (a VARCHAR2(10) COLLATE BINARY_AI) DEFAULT COLLATION BINARY_CI",
                oracle));
        TableCharset alter = CharsetDeclarations.ofTable(
                CCJSqlParserUtil.parse("ALTER TABLE t DEFAULT COLLATION BINARY_CI", oracle));
        assertEquals("[DEFAULT_COLLATION COLLATE BINARY_CI]", create.toString());
        assertEquals(create, alter);
        assertEquals("BINARY_CI", alter.getDefaultCollation().getUnquotedName());
        assertEquals(alter, table("ALTER TABLE t COLLATE BINARY_CI"));
    }

    /** The dialect, the type as written and whether it is spelled as a national type. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "SQLSERVER | NCHAR(3) | true",
            "SQLSERVER | NVARCHAR(10) COLLATE Latin1_General_CI_AS | true",
            "SQLSERVER | NTEXT | true",
            "SQLSERVER | VARCHAR(10) | false",
            "ORACLE | NVARCHAR2(10) | true",
            "ORACLE | NCLOB | true",
            "ORACLE | NCHAR(3) | true",
            "ORACLE | VARCHAR2(10 CHAR) | false",
            "POSTGRESQL | NATIONAL CHARACTER VARYING(3) | true",
            "POSTGRESQL | NCHAR(3) | true",
            "POSTGRESQL | NUMERIC(3) | false",
            "MYSQL | NCHAR(3) | true",
            "MYSQL | NATIONAL VARCHAR(3) | true"
    })
    void reportsANationalTypeByItsSpellingInEveryDialect(Dialect dialect, String type,
            boolean national) throws Exception {
        CreateTable table = (CreateTable) CCJSqlParserUtil.parse("CREATE TABLE t (c " + type + ")",
                p -> p.withDialect(dialect));
        assertEquals(national,
                CharsetDeclarations.ofColumn(table.getColumnDefinitions().get(0)).isNational());
    }

    @Test
    void readsCollationsOfOtherDatabases() throws Exception {
        CreateTable sqlServer = (CreateTable) CCJSqlParserUtil.parse(
                "CREATE TABLE t (a VARCHAR(10) COLLATE [Latin1_General_CI_AS] NOT NULL)",
                p -> p.withDialect(Dialect.SQLSERVER));
        DeclaredName bracketed =
                CharsetDeclarations.ofColumn(sqlServer.getColumnDefinitions().get(0))
                        .getCollation();
        assertEquals("Latin1_General_CI_AS", bracketed.getUnquotedName());
        assertEquals("[Latin1_General_CI_AS]", bracketed.getFullyQualifiedName());

        CreateTable sqlite = (CreateTable) CCJSqlParserUtil.parse(
                "CREATE TABLE t (a TEXT NOT NULL COLLATE NOCASE DEFAULT 'x')",
                p -> p.withDialect(Dialect.SQLITE));
        assertEquals("NOCASE", CharsetDeclarations.ofColumn(sqlite.getColumnDefinitions().get(0))
                .getCollation().getUnquotedName());

        Alter oracle = (Alter) CCJSqlParserUtil.parse("ALTER TABLE t MODIFY (a COLLATE BINARY_AI)",
                p -> p.withDialect(Dialect.ORACLE));
        assertEquals("BINARY_AI", CharsetDeclarations
                .ofColumn(oracle.getAlterExpressions().get(0).getColDataTypeList().get(0))
                .getCollation().getUnquotedName());
    }

    @Test
    void doesNotDeriveWhatTheServerDecides() throws Exception {
        ColumnCharset charset = column("VARCHAR(3) BINARY COLLATE utf8mb4_general_ci");
        assertTrue(charset.hasBinaryAttribute());
        assertEquals("utf8mb4_general_ci", charset.getCollation().getUnquotedName());
        assertNull(charset.getCharacterSet());
        assertNull(column("NATIONAL CHAR(3)").getCharacterSet());
        assertNull(column("CHAR(3) CHARACTER SET utf8mb4").getCollation());
    }

    @Test
    void listsEveryCollateOfAColumn() throws Exception {
        ColumnCharset charset = column("VARCHAR(3) COLLATE utf8mb4_bin COLLATE utf8mb4_general_ci");
        assertNull(charset.getCollation());
        assertEquals("[utf8mb4_bin, utf8mb4_general_ci]", charset.getCollations().toString());
    }
}

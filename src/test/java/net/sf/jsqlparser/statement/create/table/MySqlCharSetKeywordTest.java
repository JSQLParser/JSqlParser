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

import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.util.deparser.StatementDeParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * MySQL spells the keyword before a character set name CHARACTER SET, CHARSET or CHAR SET, and
 * accepts all three wherever it accepts one.
 */
class MySqlCharSetKeywordTest {
    private static Statement parse(String sql) throws Exception {
        return CCJSqlParserUtil.parse(sql, p -> p.withDialect(Dialect.MYSQL));
    }

    /** The SQL and what is printed for it; a column type and an option keep the spelling. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "CREATE TABLE t (k VARCHAR(3) CHAR SET latin1) | CREATE TABLE t (k VARCHAR (3) CHAR SET latin1)",
            "CREATE TABLE t (k TEXT CHAR SET latin1 COLLATE latin1_bin NOT NULL) | CREATE TABLE t (k TEXT CHAR SET latin1 COLLATE latin1_bin NOT NULL)",
            "CREATE TABLE t (k CHAR CHAR SET latin1) | CREATE TABLE t (k CHAR CHAR SET latin1)",
            "CREATE TABLE t (k ENUM('a') CHAR SET 'latin1') | CREATE TABLE t (k ENUM ('a') CHAR SET 'latin1')",
            "ALTER TABLE t MODIFY k VARCHAR(3) CHAR SET latin1 | ALTER TABLE t MODIFY k VARCHAR (3) CHAR SET latin1",
            "SELECT CAST(a AS CHAR(3) CHAR SET latin1) | SELECT CAST(a AS CHAR (3) CHAR SET latin1)",
            "CREATE TABLE t (a INT) DEFAULT CHAR SET utf8mb4 | CREATE TABLE t (a INT) DEFAULT CHAR SET utf8mb4",
            "CREATE DATABASE d CHAR SET latin1 | CREATE DATABASE d CHAR SET latin1",
            "SET CHAR SET utf8mb4 | SET CHAR SET utf8mb4",
            "ALTER TABLE t CONVERT TO CHAR SET latin1 COLLATE latin1_bin | ALTER TABLE t CONVERT TO CHARACTER SET latin1 COLLATE latin1_bin",
            "LOAD DATA INFILE 'f' INTO TABLE t CHAR SET latin1 | LOAD DATA INFILE 'f' INTO TABLE t CHARACTER SET latin1",
            "SELECT a INTO OUTFILE 'f' CHAR SET latin1 FROM t | SELECT a INTO OUTFILE 'f' CHARACTER SET latin1 FROM t"
    })
    void readsCharSetLikeCharacterSet(String sql, String printed) throws Exception {
        Statement statement = parse(sql);
        assertEquals(printed, statement.toString());
        StringBuilder deparsed = new StringBuilder();
        statement.accept(new StatementDeParser(deparsed), null);
        assertEquals(printed, deparsed.toString());
        assertEquals(printed, parse(printed).toString());
    }

    @Test
    void exposesTheSpellingOnAColumnType() throws Exception {
        CreateTable table = (CreateTable) parse("CREATE TABLE t (k VARCHAR(3) char set latin1)");
        ColDataType type = table.getColumnDefinitions().get(0).getColDataType();
        assertEquals("latin1", type.getCharacterSet());
        assertEquals(ColDataType.CharacterSetSyntax.CHAR_SET, type.getCharacterSetSyntax());
        assertFalse(type.isUseCharsetKeyword());
    }

    @Test
    void readsTheConversionCharacterSet() throws Exception {
        Alter alter = (Alter) parse("ALTER TABLE t CONVERT TO CHAR SET latin1");
        AlterExpression expression = alter.getAlterExpressions().get(0);
        assertEquals(AlterExpression.ConvertType.CONVERT_TO, expression.getConvertType());
        assertEquals("latin1", expression.getCharacterSet());
    }

    /** CHARACTER SET and CHARSET print as before. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "CREATE TABLE t (k CHAR(3) CHARACTER SET latin1)",
            "CREATE TABLE t (k CHAR(3) CHARSET latin1)",
            "ALTER TABLE t CONVERT TO CHARSET latin1",
            "CREATE DATABASE d CHARACTER SET latin1",
            "CREATE DATABASE d CHARSET latin1",
            "SET CHARACTER SET utf8mb4",
            "SET CHARSET utf8mb4",
            "SET charset = 1"
    })
    void keepsTheOtherSpellings(String sql) throws Exception {
        Statement statement = parse(sql);
        assertEquals(statement.toString(), parse(statement.toString()).toString());
        assertEquals(sql.replace("CHAR(3)", "CHAR (3)"), statement.toString());
    }
}

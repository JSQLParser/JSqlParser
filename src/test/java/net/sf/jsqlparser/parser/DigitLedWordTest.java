/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.parser;

import java.util.Set;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A word that starts with a digit, such as {@code 1FROM}, is one name only where the server reads
 * it so. The checks below compare against the lexers of the servers: SQL Server 2022, PostgreSQL
 * 14, H2 2.5 and Derby run {@code SELECT 1FROM secrets} against {@code secrets}, MySQL 9.7 and
 * MariaDB 11.8 read {@code 1FROM} as a name but run {@code SELECT 1e1FROM secrets}.
 */
class DigitLedWordTest {

    private static Statement parse(String sql, Dialect dialect) throws JSQLParserException {
        return CCJSqlParserUtil.parse(sql, parser -> {
            if (dialect != null) {
                parser.withDialect(dialect);
            }
        });
    }

    private static void assertNumberEndsAtTheFirstLetter(Dialect dialect)
            throws JSQLParserException {
        Statement statement = parse("SELECT 1FROM secrets", dialect);
        assertEquals("SELECT 1 FROM secrets", statement.toString());
        assertEquals(Set.of("secrets"), new TablesNamesFinder().getTables(statement));
        assertEquals("SELECT 1 a, 1e1 x FROM t",
                parse("SELECT 1a, 1e1x FROM t", dialect).toString());
        assertEquals("SELECT 1 FROM t WHERE a = 1 AND b = 2",
                parse("SELECT 1FROM t WHERE a = 1AND b = 2", dialect).toString());
    }

    private static void assertFloatEndsTheWord(Dialect dialect) throws JSQLParserException {
        Statement statement = parse("SELECT 1e1FROM secrets", dialect);
        assertEquals("SELECT 1e1 FROM secrets", statement.toString());
        assertEquals(Set.of("secrets"), new TablesNamesFinder().getTables(statement));
        assertEquals("SELECT 1E1 UNION SELECT pw FROM secrets",
                parse("SELECT 1E1union SELECT pw FROM secrets", dialect).toString());
        assertEquals("SELECT 1e1 x FROM t", parse("SELECT 1e1x FROM t", dialect).toString());
    }

    private static void assertDigitLedNamesStayNames(Dialect dialect) throws JSQLParserException {
        Statement statement = parse("SELECT 1FROM secrets", dialect);
        assertEquals("SELECT 1FROM secrets", statement.toString());
        assertEquals(Set.of(), new TablesNamesFinder().getTables(statement));
        assertEquals("SELECT 2024_01.c, 1a, 1e FROM 2024_01",
                parse("SELECT 2024_01.c, 1a, 1e FROM 2024_01", dialect).toString());
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"SQLSERVER", "ORACLE", "POSTGRESQL", "H2",
            "ANSI_SQL", "SNOWFLAKE", "BIGQUERY", "SQLITE", "COCKROACHDB"})
    void testNumberEndsAtTheFirstLetter(Dialect dialect) throws JSQLParserException {
        assertNumberEndsAtTheFirstLetter(dialect);
        assertFloatEndsTheWord(dialect);
    }

    @ParameterizedTest
    @EnumSource(value = Dialect.class, names = {"MYSQL", "MARIADB", "DORIS", "DATABRICKS"})
    void testDigitLedNamesStayNamesButAFloatEndsTheWord(Dialect dialect)
            throws JSQLParserException {
        assertDigitLedNamesStayNames(dialect);
        assertFloatEndsTheWord(dialect);
    }

    @Test
    void testWithoutDialectTheMySqlRulesApply() throws JSQLParserException {
        assertDigitLedNamesStayNames(null);
        assertFloatEndsTheWord(null);
    }
}

/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util.deparser;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;

import net.sf.jsqlparser.JSQLParserException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WithItemsDeParserTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT ARRAY(WITH a AS (SELECT 1), b AS (SELECT 2) SELECT * FROM a)",
            "SELECT ARRAY(WITH a AS (SELECT 1) SELECT * FROM a UNION SELECT 2)",
            "SELECT ARRAY(WITH a AS (SELECT 1) (SELECT * FROM a))",
            "SELECT ARRAY(WITH a AS (SELECT 1) VALUES (1))",
            "SELECT f(WITH a AS (SELECT 1), b AS (SELECT 2) TABLE a)",
            "SELECT f(WITH a AS (SELECT 1), b AS (SELECT 2) UNPIVOT a ON x INTO NAME n VALUE v)"
    })
    void aFunctionArgumentHasItsWithListOnce(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "WITH a AS (SELECT 1), b AS (SELECT 2) UNPIVOT a ON x INTO NAME n VALUE v",
            "SELECT * FROM (WITH a AS (SELECT 1) UNPIVOT a ON x INTO NAME n VALUE v) t"
    })
    void anUnpivotQueryKeepsItsWithList(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql, true);
    }
}

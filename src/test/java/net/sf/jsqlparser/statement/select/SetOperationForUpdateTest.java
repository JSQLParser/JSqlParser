/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.select;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.parser.feature.Feature;
import net.sf.jsqlparser.util.validation.Validation;
import net.sf.jsqlparser.util.validation.feature.FeaturesAllowed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SetOperationForUpdateTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT a FROM t UNION ALL SELECT a FROM u ORDER BY a FOR UPDATE",
            "SELECT a FROM t UNION SELECT a FROM u ORDER BY a LIMIT 3 FOR SHARE",
            "SELECT a FROM t UNION SELECT a FROM u LIMIT 3 LOCK IN SHARE MODE",
            "SELECT a FROM t INTERSECT SELECT a FROM u ORDER BY a FETCH FIRST 3 ROWS ONLY FOR UPDATE",
            "SELECT a FROM t UNION SELECT a FROM u ORDER BY a FOR UPDATE OF t NOWAIT",
            "SELECT a FROM t UNION SELECT a FROM u ORDER BY a FOR UPDATE SKIP LOCKED",
            "SELECT a FROM t UNION SELECT a FROM u FOR UPDATE",
            "SELECT a FROM t UNION SELECT a FROM u FOR UPDATE ORDER BY a",
            "SELECT a FROM t UNION SELECT a FROM u ORDER BY a FOR UPDATE OF t FOR SHARE OF u",
            "SELECT a FROM t UNION SELECT a FROM u ORDER BY a FOR XML PATH('x')"})
    void lockingClauseStaysAfterOrderByAndLimit(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT a FROM t UNION SELECT a FROM u FOR UPDATE OPTIMIZE FOR 10 ROWS",
            "SELECT a FROM t UNION SELECT a FROM u FOR UPDATE SETTINGS max_threads = 1",
            "SELECT a FROM t UNION SELECT a FROM u FOR UPDATE INTO OUTFILE '/tmp/x'"})
    void lockingClauseStaysBeforeTheClausesThatFollowIt(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    void lockingClauseBeforeOrderByAndLimitIsPrintedLast() throws JSQLParserException {
        assertEquals("SELECT a FROM t UNION SELECT a FROM u ORDER BY a LIMIT 3 FOR UPDATE",
                CCJSqlParserUtil.parse(
                        "SELECT a FROM t UNION SELECT a FROM u FOR UPDATE ORDER BY a LIMIT 3")
                        .toString());
    }

    @Test
    void lockingClauseBelongsToTheSetOperation() throws JSQLParserException {
        SetOperationList list = (SetOperationList) CCJSqlParserUtil
                .parse("SELECT a FROM t UNION SELECT a FROM u ORDER BY a FOR UPDATE");
        assertEquals(ForMode.UPDATE, list.getForMode());
        assertNull(list.getSelect(1).getForMode());
    }

    @Test
    void lockingClauseOfASetOperationIsValidated() {
        String sql = "SELECT a FROM t UNION SELECT a FROM u ORDER BY a FOR UPDATE";
        assertTrue(new Validation(List.of(new FeaturesAllowed("no locks", Feature.select,
                Feature.setOperation, Feature.setOperationUnion)), sql)
                .validate().toString().contains("selectForUpdate"));
    }
}

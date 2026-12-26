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

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.create.sequence.CreateSequence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CreateOrReplaceTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "CREATE OR REPLACE SEQUENCE seq",
            "CREATE OR REPLACE TEMPORARY SEQUENCE seq INCREMENT BY 1",
            "CREATE OR REPLACE SCHEMA s",
            "CREATE OR REPLACE DATABASE db",
            "CREATE OR REPLACE USER 'u'@'localhost' IDENTIFIED BY 'p'",
            "CREATE OR REPLACE EVENT e ON SCHEDULE EVERY 1 HOUR DO DELETE FROM t"})
    void keepsOrReplace(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql);
        assertSqlCanBeParsedAndDeparsed(sql.replace("OR REPLACE ", ""));
    }

    @Test
    void sequenceKnowsOrReplace() throws JSQLParserException {
        assertTrue(((CreateSequence) CCJSqlParserUtil.parse("CREATE OR REPLACE SEQUENCE seq"))
                .isOrReplace());
        assertFalse(((CreateSequence) CCJSqlParserUtil.parse("CREATE SEQUENCE seq")).isOrReplace());
    }
}

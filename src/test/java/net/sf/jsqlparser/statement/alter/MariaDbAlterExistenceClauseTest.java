/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.alter;

import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** MariaDB's IF [NOT] EXISTS for the columns, indexes and keys of ALTER TABLE. */
class MariaDbAlterExistenceClauseTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "ALTER TABLE t CHANGE COLUMN IF EXISTS a b INT",
            "ALTER TABLE t CHANGE IF EXISTS a b INT",
            "ALTER TABLE t RENAME COLUMN IF EXISTS a TO b",
            "ALTER TABLE t RENAME INDEX IF EXISTS i TO j",
            "ALTER TABLE t RENAME KEY IF EXISTS i TO j",
            "ALTER TABLE t DROP INDEX IF EXISTS i",
            "ALTER TABLE t DROP KEY IF EXISTS i",
            "ALTER TABLE t DROP FOREIGN KEY IF EXISTS fk"})
    void ifExistsRoundTrips(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql);
        Alter alter = (Alter) CCJSqlParserUtil.parse(sql, p -> p.withDialect(Dialect.MARIADB));
        assertTrue(alter.getAlterExpressions().get(0).isUsingIfExists());
        assertEquals(sql, alter.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ALTER TABLE t ADD INDEX IF NOT EXISTS i (a)",
            "ALTER TABLE t ADD KEY IF NOT EXISTS i (a)",
            "ALTER TABLE t ADD INDEX IF NOT EXISTS (a)",
            "ALTER TABLE t ADD FULLTEXT INDEX IF NOT EXISTS i (a)",
            "ALTER TABLE t ADD SPATIAL INDEX IF NOT EXISTS i (a)"})
    void addIndexIfNotExistsRoundTrips(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql);
        Alter alter = (Alter) CCJSqlParserUtil.parse(sql, p -> p.withDialect(Dialect.MARIADB));
        assertTrue(alter.getAlterExpressions().get(0).getIndex().isIfNotExists());
        assertEquals(sql, alter.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ALTER TABLE t ADD UNIQUE INDEX IF NOT EXISTS i (a)",
            "ALTER TABLE t ADD UNIQUE IF NOT EXISTS i (a)",
            "ALTER TABLE t ADD PRIMARY KEY IF NOT EXISTS (a)",
            "ALTER TABLE t ADD FOREIGN KEY IF NOT EXISTS i (a) REFERENCES u(b)",
            "ALTER TABLE t ADD CONSTRAINT fk FOREIGN KEY IF NOT EXISTS (a) REFERENCES u(b)"})
    void addKeyIfNotExistsRoundTrips(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql);
        Alter alter = (Alter) CCJSqlParserUtil.parse(sql, p -> p.withDialect(Dialect.MARIADB));
        assertTrue(alter.getAlterExpressions().get(0).getConstraint().isIfNotExists());
        assertEquals(sql, alter.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ALTER TABLE t DROP INDEX i",
            "ALTER TABLE t DROP index",
            "ALTER TABLE t RENAME INDEX i TO j",
            "ALTER TABLE t RENAME key TO k2",
            "ALTER TABLE t ADD INDEX i (a)"})
    void actionsWithoutTheClauseAreUnchanged(String sql) throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(sql);
    }
}

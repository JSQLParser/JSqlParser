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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.create.table.ConstraintKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The structured parts of an action are readable from {@link AlterExpression} without a cast. */
class AlterStructuredAccessorsTest {

    private static AlterExpression action(String action) throws JSQLParserException {
        Alter alter = (Alter) CCJSqlParserUtil.parse("ALTER TABLE t " + action);
        assertEquals("ALTER TABLE t " + action, alter.toString());
        return alter.getAlterExpressions().get(0);
    }

    @Test
    void readsPartitionParts() throws JSQLParserException {
        AlterExpression partitionBy = action("PARTITION BY HASH (id) PARTITIONS 4");
        assertEquals("HASH", partitionBy.getPartitioning().getType().toString());
        assertEquals(Integer.valueOf(2), action("COALESCE PARTITION 2").getPartitionCount());

        AlterExpression exchange =
                action("EXCHANGE PARTITION p WITH TABLE s.t2 WITHOUT VALIDATION");
        assertEquals("s", exchange.getExchangeTable().getSchemaName());
        assertEquals(AlterExpressionPartition.ExchangeValidationMode.WITHOUT,
                exchange.getExchangeValidationMode());
    }

    @Test
    void readsTableOption() throws JSQLParserException {
        assertEquals("InnoDB",
                action("ENGINE = InnoDB").getStructuredTableOption().getValue().toString());
    }

    @Test
    void returnsNullForAnotherAction() throws JSQLParserException {
        AlterExpression action = action("DROP COLUMN a");
        assertNull(action.getPartitioning());
        assertNull(action.getPartitionCount());
        assertNull(action.getExchangeTable());
        assertNull(action.getExchangeValidationMode());
        assertNull(action.getStructuredTableOption());
        assertNull(action.getAlteredConstraintName());
    }

    @ParameterizedTest
    @CsvSource({
            "ALTER CHECK c NOT ENFORCED, CHECK, c",
            "ALTER CHECK `c` ENFORCED, CHECK, `c`",
            "ALTER CONSTRAINT c NOT ENFORCED, OTHER, c"})
    void readsTheAlteredConstraint(String sql, ConstraintKind kind, String name)
            throws JSQLParserException {
        AlterExpression action = action(sql);
        assertEquals(name, action.getAlteredConstraintName());
        assertEquals(kind, action.getConstraintKind());
        assertNull(action.getConstraint());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ADD CONSTRAINT c UNIQUE (a)", "ADD CONSTRAINT UNIQUE KEY c (a)",
            "ADD CONSTRAINT c CHECK (a > 0)"})
    void anAddedConstraintIsNotAltered(String sql) throws JSQLParserException {
        AlterExpression action = action(sql);
        assertNull(action.getAlteredConstraintName());
        assertEquals(action.getConstraintKind(), action.getConstraint().getKind());
    }

    @ParameterizedTest
    @CsvSource({"CHECK, ALTER CHECK c NOT ENFORCED", "OTHER, ALTER CONSTRAINT c NOT ENFORCED"})
    void buildsAnAlteredConstraint(ConstraintKind kind, String sql) {
        AlterExpression action = new AlterExpression();
        action.setOperation(AlterOperation.ALTER);
        action.setAlteredConstraint(kind, "c");
        action.setEnforced(false);
        assertEquals(sql, action.toString());
        assertEquals("c", action.getAlteredConstraintName());
        assertThrows(IllegalArgumentException.class,
                () -> action.setAlteredConstraint(ConstraintKind.UNIQUE, "c"));
    }

    @Test
    @SuppressWarnings("deprecation")
    void keepsTheDeprecatedValues() throws JSQLParserException {
        AlterExpression check = action("ALTER CHECK c NOT ENFORCED");
        assertEquals("c", check.getConstraintSymbol());
        assertEquals("CHECK", check.getConstraintType());
        assertNull(check.getConstraintName());

        AlterExpression key = action("ADD CONSTRAINT UNIQUE KEY c (a)");
        assertEquals("c", key.getConstraintSymbol());
        assertEquals("UNIQUE KEY", key.getConstraintType());

        assertEquals("TABLESPACE", action("DISCARD PARTITION p TABLESPACE").getTableOption());
    }
}

/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.drop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.Collections;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.CascadeBehavior;
import org.junit.jupiter.api.Test;

class DropRawParametersTest {

    private static Drop parse(String sql) throws JSQLParserException {
        return (Drop) CCJSqlParserUtil.parse(sql);
    }

    @Test
    void leavesOutTheStructuredClauses() throws JSQLParserException {
        Drop index = parse("DROP INDEX i ON t ALGORITHM = INPLACE");
        assertNull(index.getRawParameters());
        assertEquals("t", index.getTable().getName());
        assertEquals(1, index.getAlgorithmOrLockOptions().size());

        Drop table = parse("DROP TABLE t FOO CASCADE");
        assertEquals(Collections.singletonList("FOO"), table.getRawParameters());
        assertEquals(CascadeBehavior.CASCADE, table.getBehavior());
    }

    @Test
    void replacesOnlyTheRawTokens() {
        Drop drop = new Drop().withType("INDEX").withName(new Table("i"));
        drop.setRawParameters(Arrays.asList("A", "B"));
        drop.setTable(new Table("t"), 2);
        drop.setBehavior(CascadeBehavior.CASCADE);
        assertEquals("DROP INDEX i A B ON t CASCADE", drop.toString());

        drop.setRawParameters(Collections.singletonList("C"));
        assertEquals("DROP INDEX i C ON t CASCADE", drop.toString());

        drop.setRawParameters(null);
        assertEquals("DROP INDEX i ON t CASCADE", drop.toString());
    }
}

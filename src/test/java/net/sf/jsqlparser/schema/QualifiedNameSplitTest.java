/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2020 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.schema;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.create.table.DeclaredName;
import net.sf.jsqlparser.statement.drop.Drop;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The classes that read a written name agree on where its quoted parts end. */
class QualifiedNameSplitTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '~', value = {
            "a             | [a]",
            "s.a           | [s, a]",
            "s..a          | [s, , a]",
            "s.\"a.b\"     | [s, \"a.b\"]",
            "s.\"a\"\".b\" | [s, \"a\"\".b\"]",
            "s.`a.b`       | [s, `a.b`]",
            "s.[a.b]       | [s, [a.b]]",
            "s.[a]].b]     | [s, [a]].b]]",
            "s.\"a.b       | [s, \"a.b]"
    })
    void splitsAtTheDotsOutsideQuotes(String name, String expected) {
        assertEquals(expected, MultiPartName.splitQualifiedName(name).toString());
    }

    @ParameterizedTest
    @CsvSource(quoteCharacter = '~', value = {"[a]].b]", "\"a\"\".b\"", "`a.b`"})
    void columnAndDeclaredNameSplitAlike(String quoted) {
        Column column = new Column("s." + quoted);
        assertEquals("s", column.getTable().getName());
        assertEquals(quoted, column.getColumnName());
        assertEquals(2, DeclaredName.of("s." + quoted).getParts().size());
    }

    @Test
    void aDroppedRoutineKeepsAQuotedDotInItsName() throws JSQLParserException {
        Drop drop = (Drop) CCJSqlParserUtil.parse("DROP FUNCTION s.\"a\"\".b\"(INT)");
        assertEquals("s", drop.getName().getSchemaName());
        assertEquals("\"a\"\".b\"", drop.getName().getName());
    }

    @Test
    void anAtSignInsideABracketedNameIsNoDatabaseLink() {
        assertNull(new Table("[x]]@y]", false).getDBLinkName());
        assertEquals("[x]]@y]", new Table("[x]]@y]", false).getName());
        assertEquals("remote", new Table("[x]]@y]@remote", false).getDBLinkName());
    }

    @Test
    void sequenceAndSynonymShareTheirNameParts() {
        Sequence sequence = new Sequence(List.of("db", "s", "\"q\""));
        Synonym synonym = new Synonym(List.of("db", "s", "\"q\""));
        assertEquals("db.s.\"q\"", sequence.getFullyQualifiedName());
        assertEquals(sequence.getFullyQualifiedName(), synonym.toString());
        assertEquals("q", synonym.getUnquotedName());
        assertEquals("db", sequence.getDatabase().getDatabaseName());
        assertEquals("x.q", new Synonym().withName("q").withSchemaName("x").toString());
    }
}

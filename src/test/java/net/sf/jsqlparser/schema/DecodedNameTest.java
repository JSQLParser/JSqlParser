/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.schema;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.DefinitionElement;
import net.sf.jsqlparser.statement.create.table.DeclaredName;
import net.sf.jsqlparser.statement.select.PlainSelect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * {@link MultiPartName#decodeIdentifier(String)} returns the name an identifier stands for, while
 * {@link MultiPartName#unquote(String)} keeps returning what it returned before.
 */
class DecodedNameTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', quoteCharacter = '~', value = {
            // written | decodeIdentifier() | unquote()
            "Abc | Abc | Abc",
            "\"Abc\" | Abc | Abc",
            "\"a\"\"b\" | a\"b | a\"\"b",
            "\"\"\"q\"\"\" | \"q\" | q",
            "`x``y` | x`y | x``y",
            "[a]]b] | a]b | a]]b",
            "[a[b] | a[b | a[b",
            "\"a.b\" | a.b | a.b",
            "\"a`b\" | a`b | a`b",
            "'it''s' | it's | 'it''s'",
            "`a\\b` | a\\b | a\\b",
            // not enclosed in one pair of quotes
            "\"a | \"a | a",
            "a\" | a\" | a",
            "\"a] | \"a] | a",
            "\" | \" | ~~",
            "\"a\".\"b\" | \"a\".\"b\" | a\".\"b"})
    void decodesAndKeepsUnquote(String written, String decoded, String unquoted) {
        assertEquals(decoded, MultiPartName.decodeIdentifier(written));
        assertEquals(unquoted, MultiPartName.unquote(written));
    }

    @Test
    void acceptsNullAndEmptyNames() {
        assertNull(MultiPartName.decodeIdentifier(null));
        assertEquals("", MultiPartName.decodeIdentifier(""));
        assertEquals("", MultiPartName.decodeIdentifier("\"\""));
        assertNull(new Table("t").getDecodedSchemaName());
        assertNull(new Table("t").getDecodedCatalogName());
    }

    @Test
    void readsNamesOfAStatement() throws JSQLParserException {
        PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse(
                "SELECT t.\"c\"\"1\" AS \"x\"\"y\" FROM \"d\"\"b\".\"s\"\"c\".\"t\"\"1\" t");

        Table table = (Table) select.getFromItem();
        assertEquals("t\"1", table.getDecodedName());
        assertEquals("s\"c", table.getDecodedSchemaName());
        assertEquals("d\"b", table.getDecodedCatalogName());
        assertEquals("t\"\"1", table.getUnquotedName());

        Column column = select.getSelectItem(0).getExpression(Column.class);
        assertEquals("c\"1", column.getDecodedName());
        assertEquals("c\"\"1", column.getUnquotedName());

        Alias alias = select.getSelectItem(0).getAlias();
        assertEquals("x\"y", alias.getDecodedName());
        assertEquals("x\"\"y", alias.getUnquotedName());
    }

    @Test
    void readsABacktickedName() throws JSQLParserException {
        PlainSelect select =
                (PlainSelect) CCJSqlParserUtil.parse("SELECT `c``1` FROM `t``1`");

        assertEquals("t`1", ((Table) select.getFromItem()).getDecodedName());
        assertEquals("c`1",
                select.getSelectItem(0).getExpression(Column.class).getDecodedName());
    }

    @Test
    void sharesTheRuleWithDeclaredNamesAndDefinitionElements() {
        assertEquals("a\"b", DeclaredName.of("\"a\"\"b\"").getUnquotedName());
        assertEquals("s.a]b", DeclaredName.of("s.[a]]b]").getUnquotedName());
        assertEquals("A\"b", new DefinitionElement("\"A\"\"b\"", null).getFoldedName());
        assertEquals("input", new DefinitionElement("INPUT", null).getFoldedName());
    }
}

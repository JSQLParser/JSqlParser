/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2025 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.schema;

import java.time.Duration;
import java.util.List;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.select.PlainSelect;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MultiPartNameTest {

    @Test
    void replaceBackticksWithDoubleQuotes() {
        Assertions.assertThat("\"starbake\".\"customers\"").isEqualToIgnoringCase(
                MultiPartName.replaceBackticksWithDoubleQuotes("`starbake`.`customers`"));
    }

    @Test
    void unquoteMatchesQuotePattern() {
        String[] names = {"", "a", "\"a\"", "[a]", "`a`", "\"a\".\"b\"", "\"\"\"\"", "\"]",
                "[\"a\"]", "a\"", "\"a", "]a[", "``a``", "\"a\"\"b\"", "[[a]]"};
        for (String name : names) {
            assertEquals(MultiPartName.LEADING_TRAILING_QUOTES_PATTERN.matcher(name).replaceAll(""),
                    MultiPartName.unquote(name), name);
            assertEquals(MultiPartName.LEADING_TRAILING_QUOTES_PATTERN.matcher(name).find(),
                    MultiPartName.isQuoted(name), name);
        }
        assertNull(MultiPartName.unquote(null));
        assertFalse(MultiPartName.isQuoted(null));
    }

    @Test
    void unquoteIsLinearOnRunsOfEscapedQuotes() {
        // a quoted identifier with a dot and many doubled quotes used to backtrack quadratically
        String quotes = "\"\"".repeat(40000);
        String sql = "SELECT * FROM \"a" + quotes + ".b\"";
        PlainSelect select = (PlainSelect) assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> CCJSqlParserUtil.parse(sql));
        assertNotNull(select.getFromItem());
        assertEquals("a" + quotes + ".b",
                assertTimeoutPreemptively(Duration.ofSeconds(2),
                        () -> MultiPartName.unquote("\"a" + quotes + ".b\"")));
    }

    @Test
    void backtickNameWithDoubleQuoteStaysOneIdentifier() {
        // `a"b.c` is a BigQuery-style name whose first part contains a double quote;
        // re-quoting it in double quotes has to double that quote, not let it close early
        List<String> parts = MultiPartName.splitNameParts("`a\"b.c`");
        assertEquals(List.of("\"a\"\"b\"", "\"c\""), parts);
        assertEquals("a\"b", MultiPartName.decodeIdentifier(parts.get(0)));
        assertEquals("\"a\"\"b\".\"c\"",
                new Table("`a\"b.c`").getFullyQualifiedName());
        assertEquals("\"a\"\"b\"",
                MultiPartName.replaceBackticksWithDoubleQuotes("`a\"b`"));
        // a doubled backtick is one backtick in the name, and a trailing double quote
        // belongs to the name too; neither may be eaten by stripping the outer quotes
        assertEquals(List.of("\"a`b\"", "\"c\""),
                MultiPartName.splitNameParts("`a``b.c`"));
        assertEquals(List.of("\"a\"", "\"b\"\"\""),
                MultiPartName.splitNameParts("`a.b\"`"));
    }
}

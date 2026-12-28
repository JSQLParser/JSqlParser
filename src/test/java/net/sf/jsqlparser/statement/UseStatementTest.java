/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 *
 * @author toben
 */
public class UseStatementTest {

    @Test
    public void testUseSchema() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("USE SCHEMA myschema");
    }

    @Test
    public void testSimpleUse() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed("USE mydatabase");
    }

    @ParameterizedTest
    @ValueSource(strings = {"db.schema", "schema.main", "\"company.db\".\"Sales Q1\""})
    void usesQualifiedSchema(String name) throws JSQLParserException {
        UseStatement use = (UseStatement) assertSqlCanBeParsedAndDeparsed("USE " + name, false);
        assertEquals(name, use.getName());
        assertFalse(use.hasSchemaKeyword());
    }

    @Test
    void usesQualifiedSchemaWithSnowflakeKeyword() throws JSQLParserException {
        UseStatement use = (UseStatement) assertSqlCanBeParsedAndDeparsed(
                "USE SCHEMA mydb.myschema", false, parser -> parser.withDialect(Dialect.SNOWFLAKE));
        assertEquals("mydb.myschema", use.getName());
        assertTrue(use.hasSchemaKeyword());
    }

    @Test
    void rejectsInvalidQualification() {
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse("USE db."));
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse("USE a.b.c"));
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse("USE db.schema",
                parser -> parser.withDialect(Dialect.MYSQL)));
    }
}

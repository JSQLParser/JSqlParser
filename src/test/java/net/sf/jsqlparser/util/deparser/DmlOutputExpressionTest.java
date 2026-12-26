/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util.deparser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.expression.JdbcParameter;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DmlOutputExpressionTest {
    @ParameterizedTest
    @ValueSource(strings = {
            "INSERT INTO t (a) OUTPUT inserted.a + ? AS result, inserted.id "
                    + "INTO audit (v, id) VALUES (?)",
            "UPDATE t SET a = ? OUTPUT deleted.*, inserted.a + ? AS result",
            "DELETE FROM t OUTPUT deleted.a + ? AS result WHERE t.id = ?",
            "DELETE t OUTPUT deleted.id, ? INTO @changes (v, n) FROM t WHERE t.id = ?",
            "MERGE INTO t USING s ON t.id = s.id WHEN MATCHED AND s.active = ? "
                    + "THEN DELETE OUTPUT deleted.id + ? AS old_id"})
    void visitsOutputParametersInStatementOrder(String sql) throws Exception {
        var statement = CCJSqlParserUtil.parse(sql);
        String original = statement.toString();
        List<Integer> seen = new ArrayList<>();
        ExpressionDeParser expressions = new ExpressionDeParser() {
            @Override
            public <S> StringBuilder visit(JdbcParameter parameter, S context) {
                seen.add(parameter.getIndex());
                return getBuilder().append(":p").append(parameter.getIndex());
            }
        };
        StringBuilder output = new StringBuilder();
        statement.accept(new StatementDeParser(expressions, new SelectDeParser(), output), null);

        assertEquals(List.of(1, 2), seen);
        assertEquals(original.replaceFirst("[?]", ":p1").replace("?", ":p2"), output.toString());
        assertEquals(original, statement.toString());
        assertEquals(output.toString(), CCJSqlParserUtil.parse(output.toString()).toString());
    }
}

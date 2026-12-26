/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.ExpressionVisitorAdapter;
import net.sf.jsqlparser.expression.JdbcParameter;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.select.SelectVisitorAdapter;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class StatementVisitorAdapterTopTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "DELETE TOP (?) FROM t WHERE a = ?",
            "UPDATE TOP (?) t SET a = ? WHERE b = ?"
    })
    void topIsVisitedBeforeTheRestOfTheStatement(String sql) throws JSQLParserException {
        List<Integer> visited = new ArrayList<>();
        ExpressionVisitorAdapter<Void> expressions = new ExpressionVisitorAdapter<>() {
            @Override
            public <S> Void visit(JdbcParameter parameter, S context) {
                visited.add(parameter.getIndex());
                return null;
            }
        };
        CCJSqlParserUtil.parse(sql)
                .accept(new StatementVisitorAdapter<>(new SelectVisitorAdapter<>(expressions)),
                        null);

        List<Integer> expected = new ArrayList<>();
        for (int i = 1; i <= sql.chars().filter(c -> c == '?').count(); i++) {
            expected.add(i);
        }
        assertEquals(expected, visited, sql);
    }
}

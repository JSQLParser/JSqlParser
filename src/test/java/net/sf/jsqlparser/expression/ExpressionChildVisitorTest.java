/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2020 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExpressionChildVisitorTest {

    /** Records the columns it is handed and does not walk into anything itself. */
    private static final class Recorder extends ExpressionVisitorAdapter<Void> {
        private final List<String> columns = new ArrayList<>();

        @Override
        public <S> Void visit(Column column, S context) {
            columns.add(column + "/" + context);
            return null;
        }

        @Override
        public <S> Void visit(Function function, S context) {
            columns.add(function.getName() + "()/" + context);
            return null;
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "a BETWEEN b AND f(c)        | [a/x, b/x, f()/x]",
            "f(a, g(b), c)               | [a/x, g()/x, c/x]",
            "(f(a)).*                    | [f()/x]",
            "NOT a                       | [a/x]",
            "CAST(a AS INT)              | [a/x]",
            "a LIKE b ESCAPE c           | [a/x, b/x, c/x]"
    })
    void passesTheDirectChildrenAndTheContextToTheVisitor(String sql, String expected)
            throws JSQLParserException {
        Recorder recorder = new Recorder();
        CCJSqlParserUtil.parseExpression(sql)
                .accept(new ExpressionChildVisitor<>(recorder), "x");
        assertEquals(expected, recorder.columns.toString());
    }
}

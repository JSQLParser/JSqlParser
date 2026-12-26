/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2020 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util.validation.validator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.sf.jsqlparser.util.validation.Validation;
import net.sf.jsqlparser.util.validation.ValidationError;
import net.sf.jsqlparser.util.validation.feature.FeaturesAllowed;
import net.sf.jsqlparser.parser.feature.Feature;
import net.sf.jsqlparser.util.validation.metadata.DatabaseMetaDataValidation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Every operand and clause of an expression is validated, not only its main operands. */
class ExpressionValidatorChildrenTest {

    private static List<String> names(String expression) {
        List<String> names = new ArrayList<>();
        DatabaseMetaDataValidation metadata = name -> {
            names.add(name.getFqn());
            return true;
        };
        List<ValidationError> errors =
                new Validation(List.of(metadata), "SELECT " + expression + " FROM t").validate();
        assertTrue(errors.isEmpty(), errors.toString());
        return names;
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "f(a HAVING MAX zz)",
            "ARRAY_AGG(a LIMIT zz)",
            "f(a SEPARATOR g(zz))",
            "STRING_AGG(a ORDER BY zz) OVER (PARTITION BY b)",
            "ANY_VALUE(a HAVING MAX zz) OVER (PARTITION BY b)",
            "JSON_ARRAYAGG(a) OVER (ORDER BY b ROWS zz PRECEDING)",
            "f(a, b, c, d, zz) OVER (PARTITION BY e)",
            "quantile(0.95)(zz) FILTER (WHERE a > 1)",
            "a LIKE b ESCAPE zz",
            "a AT TIME ZONE zz",
            "a -> zz",
            "b[zz]",
            "b[1:zz]",
            "a && zz",
            "zz &> a",
            "a <& zz"
    })
    void findsAColumnInEveryPosition(String expression) {
        assertTrue(names(expression).contains("zz"), expression);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "a LIKE b ESCAPE danger('x')",
            "a AT TIME ZONE danger('x')",
            "a -> danger('x')",
            "a[danger('x')]",
            "a && danger('x')",
            "v:key + danger('x')"
    })
    void reportsAFunctionThatIsNotAllowedInEveryPosition(String expression) {
        List<ValidationError> errors = new Validation(
                List.of(new FeaturesAllowed("no functions", Feature.select, Feature.exprLike)),
                "SELECT " + expression + " FROM t").validate();
        assertTrue(errors.toString().contains("function not allowed"), errors.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "v:zz",
            "v:zz::INT",
            "v:zz.name[0] + 1",
            "CHAR(77 USING zz)",
            "f(a FORMAT zz)",
            "f(a).zz"
    })
    void doesNotTakeAKeyAKeywordArgumentOrAnAttributeForAColumn(String expression) {
        List<String> found = names(expression).stream()
                .filter(name -> name != null && name.contains("zz")).collect(Collectors.toList());
        assertEquals(List.of(), found);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT 1 FROM t START WITH zz = 1 CONNECT BY PRIOR a = b",
            "SELECT 1 FROM t START WITH a = 1 CONNECT BY PRIOR zz = b"})
    void validatesTheConditionsOfAHierarchicalQuery(String sql) {
        List<String> names = new ArrayList<>();
        DatabaseMetaDataValidation metadata = name -> {
            names.add(name.getFqn());
            return !"zz".equals(name.getFqn());
        };
        assertFalse(new Validation(List.of(metadata), sql).validate().isEmpty());
        assertTrue(names.contains("zz"));
    }
}

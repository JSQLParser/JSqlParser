/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2023 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.select;

import static org.junit.jupiter.api.Assertions.*;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.test.TestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TableFunctionTest {

    @Test
    void testLateralFlat() throws JSQLParserException {
        String sqlStr = "WITH t AS (\n" +
                "  SELECT \n" +
                "    'ABC' AS dim, \n" +
                "    ARRAY_CONSTRUCT('item1', 'item2', 'item3') AS user_items\n" +
                ")\n" +
                "SELECT DIM, count(value) as COUNT_\n" +
                "FROM t a,\n" +
                "LATERAL FLATTEN(input => a.user_items) b\n" +
                "group by 1";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    /**
     * A LATERAL item may be wrapped in parentheses, in which case it is a parenthesed FROM item
     * whose content happens to be lateral, not a bare LateralSubSelect.
     */
    @Test
    void testParenthesedLateralFlat() throws JSQLParserException {
        String sqlStr = "SELECT DIM, count(value) AS COUNT_\n"
                + "FROM t a,\n"
                + "(LATERAL FLATTEN(input => a.user_items)) b\n"
                + "group by 1";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    /**
     * The SQL keyword "OUTER" is a valid parameter name for Snowflake's FLATTEN table function.
     */
    @Test
    void testTableFunctionWithNamedParameterWhereNameIsOuterKeyword() throws JSQLParserException {
        String sqlStr =
                "INSERT INTO db.schema.target\n" +
                        "     (Name, FriendParent)\n" +
                        " SELECT\n" +
                        "     i.DATA_VALUE:Name AS Name,\n" +
                        "     f1.Value:Parent:Name AS FriendParent\n" +
                        " FROM\n" +
                        "     db.schema.source AS i,\n" +
                        "     lateral flatten(input => i.DATA_VALUE:Friends, outer => true) AS f1;";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "OFFSET",
            "ORDINALITY"
    })
    void testTableFunctionWithSupportedWithClauses(String withClause) throws JSQLParserException {
        String sqlStr = "SELECT * FROM UNNEST(ARRAY[1, 2, 3]) WITH " + withClause + " AS t(a, b)";
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testRowsFromTableFunction() throws JSQLParserException {
        String sqlStr = "SELECT *\n"
                + "FROM ROWS FROM (\n"
                + "    generate_series(1,3),\n"
                + "    generate_series(10,12)\n"
                + ") AS t(a,b)";

        PlainSelect select = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        TableFunction tableFunction = select.getFromItem(TableFunction.class);

        assertTrue(tableFunction.isRowsFrom());
        assertNotNull(tableFunction.getRowsFromFunctions());
        assertEquals(2, tableFunction.getRowsFromFunctions().size());
        assertEquals("generate_series", tableFunction.getRowsFromFunctions().get(0).getName());
        assertEquals("generate_series", tableFunction.getRowsFromFunctions().get(1).getName());
    }

    @Test
    void testTableFunctionWithPivotAndUnPivot() throws JSQLParserException {
        String pivotSql =
                "SELECT p.* FROM STRING_SPLIT('red,green,blue', ',', 1) AS s PIVOT (MAX(value) FOR ordinal IN ([1], [2], [3])) AS p";
        TestUtils.assertSqlCanBeParsedAndDeparsed(pivotSql, true);

        String unpivotSql =
                "SELECT u.quarter, u.amount FROM dbo.GetSales(2025) AS s UNPIVOT (amount FOR quarter IN (q1, q2)) AS u";
        TestUtils.assertSqlCanBeParsedAndDeparsed(unpivotSql, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT * FROM f(1) AS s UNPIVOT (val FOR col IN (a, b)) PIVOT (max(val) FOR name IN (1))",
            "SELECT * FROM f(1) AS s PIVOT XML (max(val) FOR name IN (ANY))",
            "SELECT * FROM f(1) AS s PIVOT (max(a) FOR b IN (1)) p1 PIVOT (max(c) FOR d IN (3)) p2"
    })
    void testTableFunctionWithSeveralPivots(String sqlStr) throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }
}

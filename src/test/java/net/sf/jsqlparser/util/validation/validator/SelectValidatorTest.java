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

import java.util.Arrays;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.feature.Feature;
import net.sf.jsqlparser.util.validation.ValidationTestAsserts;
import net.sf.jsqlparser.util.validation.feature.DatabaseType;
import net.sf.jsqlparser.util.validation.feature.FeaturesAllowed;
import net.sf.jsqlparser.util.validation.feature.MariaDbVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class SelectValidatorTest extends ValidationTestAsserts {

    /**
     * {@link FeaturesAllowed#SELECT} does not allow {@link Feature#jdbcParameter}, so a {@code ?}
     * argument must be reported wherever the function is written.
     */
    private static final FeaturesAllowed SELECT_WITH_TABLE_FUNCTIONS =
            new FeaturesAllowed("SELECT + tableFunction", Feature.tableFunction)
                    .add(FeaturesAllowed.SELECT);

    @Test
    public void testValidationSelectNotAllowed() throws JSQLParserException {
        String sql = "SELECT 1";
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.DDL, Feature.select);
    }

    @Test
    public void testValidationMySqlSelectModifiers() {
        String sql =
                "SELECT HIGH_PRIORITY SQL_SMALL_RESULT SQL_BIG_RESULT SQL_BUFFER_RESULT a FROM t";
        validateNoErrors(sql, 1, DatabaseType.MYSQL, DatabaseType.MARIADB);
        validateNotSupported(sql, 1, 1, DatabaseType.POSTGRESQL, Feature.mysqlSelectModifiers);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT a INTO OUTFILE '/tmp/a.txt' FROM t",
            "SELECT a FROM t INTO OUTFILE '/tmp/a.txt'",
            "SELECT a FROM t INTO DUMPFILE '/tmp/a.bin'",
            "SELECT a FROM t WHERE a IN (SELECT b FROM u INTO OUTFILE '/tmp/b.txt')",
            "SELECT * FROM t INTO TEMP x"})
    public void testValidationSelectIntoNotAllowed(String sql) {
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.SELECT, Feature.selectInto);
    }

    @Test
    public void testValidationMySqlSelectIntoOutfile() {
        String sql = "SELECT a FROM t INTO OUTFILE '/tmp/a.txt'";
        validateNoErrors(sql, 1, DatabaseType.MYSQL, DatabaseType.MARIADB);
    }

    @Test
    public void testValidationSelectDistinct() throws JSQLParserException {
        String sql = "SELECT DISTINCT a, b FROM tab";
        validateNoErrors(sql, 1, DatabaseType.DATABASES);
    }

    @Test
    public void testValidationSelectUnique() throws JSQLParserException {
        String sql = "SELECT UNIQUE a, b FROM tab";
        validateNoErrors(sql, 1, DatabaseType.ORACLE, MariaDbVersion.ORACLE_MODE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT SKIP ? id FROM t", "SELECT FIRST ? id FROM t",
            "SELECT LIMIT ? id FROM t"})
    void validatesLeadingRowCountParameters(String sql) {
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.SELECT, Feature.jdbcParameter);
        validateNoErrors(sql, 1, new FeaturesAllowed("SELECT with parameters")
                .add(FeaturesAllowed.SELECT, FeaturesAllowed.JDBC));
    }

    @Test
    public void testValidationFetchAndOffset() throws JSQLParserException {
        for (String sql : Arrays.asList(
                "SELECT * FROM mytable t WHERE t.col = 9 ORDER BY t.id FETCH FIRST 5 ROWS ONLY",
                "SELECT * FROM mytable t WHERE t.col = 9 ORDER BY t.id OFFSET 3 ROWS",
                "SELECT * FROM mytable t WHERE t.col = 9 ORDER BY t.id OFFSET 3 ROWS FETCH NEXT 5 ROWS ONLY")) {
            validateNoErrors(sql, 1, DatabaseType.ORACLE, DatabaseType.SQLSERVER);
        }
    }

    @Test
    public void testValidationUnion() throws JSQLParserException {
        String sql = "SELECT * FROM mytable WHERE mytable.col = 9 UNION " //
                + "SELECT * FROM mytable3 WHERE mytable3.col = ?";
        validateNoErrors(sql, 1, DatabaseType.DATABASES);
    }

    @Test
    public void testValidationSqlIntersect() throws Exception {
        String sql = "(SELECT * FROM a) INTERSECT (SELECT * FROM b)";
        validateNoErrors(sql, 1, DatabaseType.ORACLE, DatabaseType.SQLSERVER, DatabaseType.MARIADB,
                DatabaseType.POSTGRESQL, DatabaseType.H2);
    }

    @Test
    public void testValidationForUpdateWaitWithTimeout() throws JSQLParserException {
        String sql = "SELECT * FROM mytable FOR UPDATE WAIT 60";
        validateNoErrors(sql, 1, DatabaseType.ORACLE, DatabaseType.MARIADB);
    }

    @Test
    public void testValidationForShare() throws JSQLParserException {
        String sql = "SELECT * FROM mytable FOR SHARE";
        validateNoErrors(sql, 1, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
    }

    @Test
    public void testValidationLockInShareMode() throws JSQLParserException {
        String sql = "SELECT * FROM mytable LOCK IN SHARE MODE";
        validateNoErrors(sql, 1, DatabaseType.MYSQL, DatabaseType.MARIADB);
    }

    @Test
    public void testValidationForPostgresShare() throws JSQLParserException {
        String sql = "SELECT * FROM mytable FOR KEY SHARE";
        validateNoErrors(sql, 1, DatabaseType.POSTGRESQL);

        String sql2 = "SELECT * FROM mytable FOR NO KEY UPDATE";
        validateNoErrors(sql2, 1, DatabaseType.POSTGRESQL);

        // Not familiar with oracle, please modify if supported.
        validateNotSupported(sql2, 1, 1, DatabaseType.ORACLE,
                Feature.selectForNoKeyUpdate);
    }

    @Test
    public void testValidationMultipleLockingClauses() throws JSQLParserException {
        String sql = "SELECT * FROM t, u FOR UPDATE OF t FOR SHARE OF u";
        validateNoErrors(sql, 1, DatabaseType.POSTGRESQL);

        String sql2 = "SELECT * FROM t FOR UPDATE FOR NO KEY UPDATE";
        validateNotSupported(sql2, 1, 1, DatabaseType.ORACLE,
                Feature.selectForNoKeyUpdate);
    }

    @Test
    public void testValidationForUpdateNoWait() throws JSQLParserException {
        String sql = "SELECT * FROM mytable FOR UPDATE NOWAIT";
        validateNoErrors(sql, 1, DatabaseType.ORACLE, DatabaseType.MARIADB,
                DatabaseType.POSTGRESQL, DatabaseType.MYSQL);
    }

    @Test
    public void testValidationJoinOuterSimple() throws JSQLParserException {
        String sql = "SELECT * FROM foo AS f, OUTER bar AS b WHERE f.id = b.id";
        validateNotSupported(sql, 1, 1, DatabaseType.ORACLE, Feature.joinOuterSimple);
    }

    @Test
    public void testValidationJoin() throws JSQLParserException {
        for (String sql : Arrays.asList(
                "SELECT t1.col, t2.col, t1.id FROM tab1 t1, tab2 t2 WHERE t1.id = t2.id",
                "SELECT t1.col, t2.col, t1.id FROM tab1 t1 JOIN tab2 t2 ON t1.id = t2.id",
                "SELECT t1.col, t2.col, t1.id FROM tab1 t1 INNER JOIN tab2 t2 ON t1.id = t2.id")) {
            validateNoErrors(sql, 1, DatabaseType.DATABASES);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT * FROM (a JOIN b ON a.id = b.id AND b.n > ?) ab",
            "SELECT * FROM a JOIN (b JOIN c ON b.id = c.id AND c.n > ?) ON a.id = b.id",
            "SELECT * FROM (a JOIN (SELECT id FROM b WHERE n > ?) x ON a.id = x.id) ab"})
    public void testParametersInParenthesizedJoins(String sql) {
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.SELECT, Feature.jdbcParameter);
        validateNoErrors(sql, 1, DatabaseType.POSTGRESQL);
    }

    @Test
    public void testParenthesizedJoinType() {
        validateNotAllowed("SELECT * FROM (a LEFT JOIN b ON a.id = b.id) ab", 1, 1,
                new FeaturesAllowed(Feature.values()).remove(Feature.joinLeft), Feature.joinLeft);
    }

    @Test
    public void testUnpivotOnParenthesizedJoin() {
        validateNotAllowed("SELECT * FROM (a JOIN b ON a.id = b.id) UNPIVOT (v FOR k IN (x, y))",
                1, 1, FeaturesAllowed.SELECT, Feature.unpivot);
    }

    @Test
    public void testValidationNaturalJoin() throws JSQLParserException {
        for (String sql : Arrays.asList(
                "SELECT * FROM tab1 NATURAL JOIN tab2",
                "SELECT * FROM tab1 NATURAL INNER JOIN tab2")) {
            validateNoErrors(sql, 1, DatabaseType.H2, DatabaseType.MARIADB, DatabaseType.MYSQL,
                    DatabaseType.ORACLE, DatabaseType.POSTGRESQL);
            validateNotSupported(sql, 1, 1, DatabaseType.SQLSERVER, Feature.joinNatural);
        }
    }

    @Test
    public void testOracleHierarchicalQuery() throws JSQLParserException {
        String sql =
                "SELECT last_name, employee_id, manager_id, LEVEL FROM employees START WITH employee_id = 100 CONNECT BY PRIOR employee_id = manager_id ORDER SIBLINGS BY last_name";
        validateNoErrors(sql, 1, DatabaseType.ORACLE);
    }

    @Test
    public void testOracleJoin() throws JSQLParserException {
        validateNoErrors("SELECT * FROM tabelle1, tabelle2 WHERE tabelle1.a = tabelle2.b(+)", 1,
                DatabaseType.ORACLE);
    }

    @Test
    public void testValidationLeftRightJoin() throws JSQLParserException {
        for (String sql : Arrays
                .asList("SELECT t1.col, t2.col, t1.id FROM tab1 t1 LEFT JOIN tab2 t2 ON t1.id = t2.id",
                        "SELECT t1.col, t2.col, t1.id FROM tab1 t1 LEFT OUTER JOIN tab2 t2 ON t1.id = t2.id",
                        "SELECT t1.col, t2.col, t1.id FROM tab1 t1 RIGHT JOIN tab2 t2 ON t1.id = t2.id",
                        "SELECT t1.col, t2.col, t1.id FROM tab1 t1 RIGHT OUTER JOIN tab2 t2 ON t1.id = t2.id",
                        "SELECT t1.col, t2.col, t1.id FROM tab1 t1 OUTER JOIN tab2 t2 ON t1.id = t2.id")) {
            validateNoErrors(sql, 1, DatabaseType.DATABASES);
        }
    }

    @Test
    public void testValidationWith() throws JSQLParserException {
        String statement = "WITH DINFO (DEPTNO, AVGSALARY, EMPCOUNT) AS "
                + "(SELECT OTHERS.WORKDEPT, AVG(OTHERS.SALARY), COUNT(*) FROM EMPLOYEE AS OTHERS "
                + "GROUP BY OTHERS.WORKDEPT), DINFOMAX AS (SELECT MAX(AVGSALARY) AS AVGMAX FROM DINFO) "
                + "SELECT THIS_EMP.EMPNO, THIS_EMP.SALARY, DINFO.AVGSALARY, DINFO.EMPCOUNT, DINFOMAX.AVGMAX "
                + "FROM EMPLOYEE AS THIS_EMP INNER JOIN DINFO INNER JOIN DINFOMAX "
                + "WHERE THIS_EMP.JOB = 'SALESREP' AND THIS_EMP.WORKDEPT = DINFO.DEPTNO";
        validateNoErrors(statement, 1, DatabaseType.DATABASES);
    }

    @Test
    public void testValidationWithRecursive() throws JSQLParserException {
        String statement =
                "WITH RECURSIVE t (n) AS ((SELECT 1) UNION ALL (SELECT n + 1 FROM t WHERE n < 100)) SELECT sum(n) FROM t";
        validateNoErrors(statement, 1, DatabaseType.H2, DatabaseType.MARIADB, DatabaseType.MYSQL,
                DatabaseType.SQLSERVER, DatabaseType.POSTGRESQL);
        validateNotSupported(statement, 1, 1, DatabaseType.ORACLE, Feature.withItemRecursive);
    }

    @Test
    public void testSelectMulipleExpressionList() {
        String sql =
                "SELECT * FROM mytable WHERE (SSN, SSM) IN (('11111111111111', '22222222222222'))";
        validateNoErrors(sql, 1, DatabaseType.DATABASES);
    }

    @Test
    public void testValidatePivotWithAlias() throws JSQLParserException {
        validateNoErrors(
                "SELECT * FROM (SELECT * FROM mytable LEFT JOIN mytable2 ON Factor_ID = Id) f PIVOT (max(f.value) FOR f.factoryCode IN (ZD, COD, SW, PH))",
                1, DatabaseType.SQLSERVER);
    }

    @Test
    public void testValidatePivotXml() throws JSQLParserException {
        validateNoErrors("SELECT * FROM mytable PIVOT XML (count(a) FOR b IN ('val1'))", 1,
                DatabaseType.SQLSERVER);
    }

    @Test
    public void testValidateUnPivot() throws JSQLParserException {
        validateNoErrors(
                "select * from pivot_table unpivot (yearly_total for order_mode in (store as 'direct', internet as 'online')) order by year, order_mode",
                1, DatabaseType.SQLSERVER);
    }

    @Test
    public void testValidateSubJoin() throws JSQLParserException {
        validateNoErrors(
                "SELECT * FROM ((tabc c INNER JOIN tabn n ON n.ref = c.id) INNER JOIN taba a ON a.REF = c.id)",
                1, DatabaseType.SQLSERVER);
    }

    @Test
    public void testValidateTableFunction() {
        for (String sql : Arrays.asList("SELECT f2 FROM SOME_FUNCTION()",
                "SELECT f2 FROM SOME_FUNCTION(1, 'val')")) {
            validateNoErrors(sql, 1, DatabaseType.POSTGRESQL, DatabaseType.H2,
                    DatabaseType.SQLSERVER);
        }
    }

    @Test
    public void testValidateFunctionArgumentInWhere() {
        validateNotAllowed("SELECT * FROM t WHERE a = f(?)", 1, 1, SELECT_WITH_TABLE_FUNCTIONS,
                Feature.jdbcParameter);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT * FROM f(?)",
            "SELECT * FROM ROWS FROM (f(1), g(?))",
            "SELECT * FROM ROWS FROM (f(1), g(?)) WITH ORDINALITY"})
    public void testValidateTableFunctionArguments(String sql) {
        validateNotAllowed(sql, 1, 1, SELECT_WITH_TABLE_FUNCTIONS, Feature.jdbcParameter);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT upper(a) FROM t",
            "SELECT DISTINCT ON (upper(a)) a FROM t",
            "SELECT TOP (upper(a)) a FROM t",
            "SELECT a FROM t QUALIFY upper(a) = 'X'",
            "SELECT a FROM t WINDOW w AS (PARTITION BY upper(a))",
            "SELECT a FROM t WINDOW w AS (ORDER BY upper(a))",
            "SELECT a FROM t LIMIT upper(a)",
            "SELECT a FROM t LIMIT 1 OFFSET upper(a)",
            "SELECT a FROM t OFFSET upper(a) ROWS",
            "SELECT a FROM t FETCH FIRST upper(a) ROWS ONLY",
            "SELECT a FROM t UNION SELECT b FROM u LIMIT upper(a)",
            "SELECT * FROM t PIVOT (max(upper(a)) FOR b IN (1))",
            "SELECT * FROM t UNPIVOT (a FOR b IN (c)) UNPIVOT (d FOR e IN (f)) PIVOT (max(a) FOR b IN (1))",
            "SELECT * FROM (a JOIN b ON a.id = b.id) PIVOT (sum(n) FOR k IN (1, 2))",
            "SELECT a FROM t LATERAL VIEW explode(b) v AS c",
            "SELECT a FROM t JOIN u APPROX NEAREST 2 BY SIMILARITY upper(a)"})
    public void testValidateFunctionOutsideWhere(String sql) {
        validateNotAllowed(sql, 1, 1,
                new FeaturesAllowed(Feature.values()).remove(Feature.function), Feature.function);
    }

    @Test
    public void testValidateSubSelectInSelectList() {
        validateNotAllowed("SELECT (SELECT a FROM t FOR UPDATE)", 1, 1, FeaturesAllowed.SELECT,
                Feature.selectForUpdate);
    }

    @Test
    public void testValidateLateral() throws JSQLParserException {
        validateNoErrors(
                "SELECT O.ORDERID, O.CUSTNAME, OL.LINETOTAL FROM ORDERS AS O, LATERAL(SELECT SUM(NETAMT) AS LINETOTAL FROM ORDERLINES AS LINES WHERE LINES.ORDERID = O.ORDERID) AS OL",
                1, DatabaseType.POSTGRESQL, DatabaseType.ORACLE);
    }

    @Test
    public void testValidateIssue1502() throws JSQLParserException {
        validateNoErrors(
                "select b.id, name ,(select name from Blog where name = 'sadf') as name2 "
                        + ", category, owner, b.update_time "
                        + "from Blog as b "
                        + "left join Content "
                        + "ON b.id = Content.blog_id "
                        + "where name = 'sadf' order by Content.title desc",
                1, DatabaseType.POSTGRESQL);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT * FROM t |> WHERE a = evilfn(1)",
            "SELECT * FROM t |> SELECT evilfn(1)",
            "SELECT * FROM t |> EXTEND evilfn(1) AS z",
            "SELECT * FROM t |> SET a = evilfn(1)",
            "SELECT * FROM t |> AGGREGATE evilfn(1) GROUP BY b",
            "SELECT * FROM t |> AGGREGATE sum(a) GROUP BY evilfn(1)",
            "SELECT * FROM t |> ORDER BY evilfn(1)",
            "SELECT * FROM t |> LIMIT evilfn(1)",
            "SELECT * FROM t |> JOIN s ON s.a = evilfn(1)",
            "SELECT * FROM t |> CALL p(evilfn(1))",
            "SELECT * FROM t |> UNION ALL (SELECT evilfn(1))",
            "SELECT * FROM t |> PIVOT (evilfn(1) FOR b IN (1))",
            "SELECT * FROM t |> WINDOW evilfn(1) AS z",
            "FROM (SELECT evilfn(1) AS a FROM t) |> WHERE a = 1",
            "WITH c AS (SELECT evilfn(1) AS a FROM t) FROM c |> WHERE a = 1",
            "FROM t |> WHERE a IN (SELECT b FROM s WHERE b = evilfn(1))",
            "SELECT * FROM x WHERE a IN (FROM s |> SELECT evilfn(1))"})
    public void testValidateFunctionInPipeQuery(String sql) {
        validateNotAllowed(sql, 1, 1,
                new FeaturesAllowed(Feature.values()).remove(Feature.function), Feature.function);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT * FROM t |> WHERE a IN (SELECT x FROM s FOR UPDATE)",
            "SELECT * FROM t |> JOIN (SELECT x FROM s FOR UPDATE) z ON z.x = t.x",
            "SELECT * FROM t |> UNION ALL (SELECT x FROM s FOR UPDATE)"})
    public void testValidateSubSelectInPipeQuery(String sql) {
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.SELECT, Feature.selectForUpdate);
    }

    @Test
    public void testValidateDb2DataChangeTableReference() {
        String sql = "SELECT id FROM FINAL TABLE (INSERT INTO emp (name) VALUES ('a'))";
        validateNoErrors(sql, 1, DatabaseType.values());
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.SELECT, Feature.insert,
                Feature.insertValues, Feature.insertFromSelect, Feature.values);
    }
}

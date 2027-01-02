/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.OracleHint;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.conditional.XorExpression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.DescribeStatement;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.UnsupportedStatement;
import net.sf.jsqlparser.statement.comment.Comment;
import net.sf.jsqlparser.statement.select.AllColumns;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.ParenthesedSelect;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.test.TestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class TablesNamesFinderTest {

    @Test
    public void testGetTables() throws Exception {
        String sqlStr =
                "SELECT * FROM MY_TABLE1, MY_TABLE2, (SELECT * FROM MY_TABLE3) LEFT OUTER JOIN MY_TABLE4 "
                        + " WHERE ID = (SELECT MAX(ID) FROM MY_TABLE5) AND ID2 IN (SELECT * FROM MY_TABLE6)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2", "MY_TABLE3", "MY_TABLE4", "MY_TABLE5", "MY_TABLE6");
    }

    @Test
    public void testGetTablesWithAlias() throws Exception {
        String sqlStr = "SELECT * FROM MY_TABLE1 as ALIAS_TABLE1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    public void testGetTablesWithXor() throws Exception {
        String sqlStr = "SELECT * FROM MY_TABLE1 WHERE true XOR false";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    void findsTablesOnBothSidesOfLongLogicalChains() throws JSQLParserException {
        Expression left = CCJSqlParserUtil.parseExpression("id IN (SELECT id FROM first_table)");
        Expression right = CCJSqlParserUtil.parseExpression("id IN (SELECT id FROM last_table)");
        Expression term = new Column(new Table("middle_table"), "flag");
        for (int i = 0; i < 50000; i++) {
            left = new OrExpression(left, term);
            right = new AndExpression(term, right);
        }

        Expression condition = new XorExpression(left, right);
        assertThat(new TablesNamesFinder<>().getTables(condition))
                .containsExactlyInAnyOrder("first_table", "middle_table", "last_table");
    }

    @Test
    void respectsCustomVisitsInsideALogicalChain() throws JSQLParserException {
        TablesNamesFinder<Void> finder = new TablesNamesFinder<>() {
            @Override
            public <S> Void visit(AndExpression expression, S context) {
                return null;
            }
        };
        Expression condition = CCJSqlParserUtil.parseExpression(
                "t1.id = 1 OR t2.id = 2 AND t3.id = 3");
        assertThat(finder.getTables(condition)).containsExactly("t1");
    }

    @Test
    void respectsCustomExpressionsInsideALogicalChain() {
        Expression custom = new OrExpression(new Column(new Table("t1"), "id"),
                new Column(new Table("t2"), "id")) {
            @Override
            public <T, S> T accept(ExpressionVisitor<T> visitor, S context) {
                return getLeftExpression().accept(visitor, context);
            }
        };
        Expression condition = new AndExpression(custom,
                new OrExpression(new Column(new Table("t3"), "id"), new LongValue(1)));
        assertThat(new TablesNamesFinder<>().getTables(condition))
                .containsExactlyInAnyOrder("t1", "t3");
    }

    @Test
    public void testGetTablesWithPreWhere() throws Exception {
        String sqlStr =
                "SELECT * FROM MY_TABLE1 PREWHERE ID IN (SELECT ID FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    public void testGetTablesWithStmt() throws Exception {
        String sqlStr =
                "WITH TESTSTMT as (SELECT * FROM MY_TABLE1 as ALIAS_TABLE1) SELECT * FROM TESTSTMT";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    public void testGetTablesWithLateral() throws Exception {
        String sqlStr = "SELECT * FROM MY_TABLE1, LATERAL(select a from MY_TABLE2) as AL";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    public void testGetTablesFromDelete() throws Exception {
        String sqlStr = "DELETE FROM MY_TABLE1 as AL WHERE a = (SELECT a from MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    public void testGetTablesFromDelete2() throws Exception {
        String sqlStr = "DELETE FROM MY_TABLE1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    public void testGetTablesFromTruncate() throws Exception {
        String sqlStr = "TRUNCATE TABLE MY_TABLE1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    public void testGetTablesFromDeleteWithJoin() throws Exception {
        String sqlStr = "DELETE t1, t2 FROM MY_TABLE1 t1 JOIN MY_TABLE2 t2 ON t1.id = t2.id";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    public void testGetTablesFromInsert() throws Exception {
        String sqlStr = "INSERT INTO MY_TABLE1 (a) VALUES ((SELECT a from MY_TABLE2 WHERE a = 1))";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    public void testGetTablesFromInsertValues() throws Exception {
        String sqlStr = "INSERT INTO MY_TABLE1 (a) VALUES (5)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    public void testGetTablesFromOracleInsertAll() throws Exception {
        String sqlStr =
                "INSERT ALL INTO MY_TABLE1 (a) VALUES (1) INTO MY_TABLE2 (a) VALUES (2) SELECT * FROM dual";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2", "dual");
    }

    @Test
    public void testGetTablesFromOracleInsertAllWhenElse() throws Exception {
        String sqlStr =
                "INSERT ALL WHEN EXISTS (SELECT 1 FROM CHECK_TABLE c WHERE c.id = s.id) "
                        + "THEN INTO MY_TABLE1 (a) VALUES (a) "
                        + "ELSE INTO MY_TABLE2 (a) VALUES (a) "
                        + "SELECT a, id FROM SOURCE_TABLE s";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2", "CHECK_TABLE", "SOURCE_TABLE");
    }

    @Test
    public void testGetTablesFromReplace() throws Exception {
        String sqlStr = "REPLACE INTO MY_TABLE1 (a) VALUES ((SELECT a from MY_TABLE2 WHERE a = 1))";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    public void testGetTablesFromUpdate() throws Exception {
        String sqlStr = "UPDATE MY_TABLE1 SET a = (SELECT a from MY_TABLE2 WHERE a = 1)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    public void testGetTablesFromUpdate2() throws Exception {
        String sqlStr = "UPDATE MY_TABLE1 SET a = 5 WHERE 0 < (SELECT COUNT(b) FROM MY_TABLE3)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE3");
    }

    @Test
    public void testGetTablesFromUpdate3() throws Exception {
        String sqlStr =
                "UPDATE MY_TABLE1 SET a = 5 FROM MY_TABLE1 INNER JOIN MY_TABLE2 on MY_TABLE1.C = MY_TABLE2.D WHERE 0 < (SELECT COUNT(b) FROM MY_TABLE3)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2", "MY_TABLE3");
    }

    @Test
    public void testCmplxSelectProblem() throws Exception {
        String sqlStr =
                "SELECT cid, (SELECT name FROM tbl0 WHERE tbl0.id = cid) AS name, original_id AS bc_id FROM tbl WHERE crid = ? AND user_id is null START WITH ID = (SELECT original_id FROM tbl2 WHERE USER_ID = ?) CONNECT BY prior parent_id = id AND rownum = 1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("tbl0", "tbl",
                "tbl2");
    }

    @Test
    public void testInsertSelect() throws Exception {
        String sqlStr = "INSERT INTO mytable (mycolumn) SELECT mycolumn FROM mytable2";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("mytable",
                "mytable2");
    }

    @Test
    public void testCreateTableSelect() throws Exception {
        String sqlStr = "CREATE TABLE mytable AS SELECT mycolumn FROM mytable2";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("mytable",
                "mytable2");
    }

    @Test
    public void testCreateViewSelect() throws Exception {
        String sqlStr = "CREATE VIEW mytable AS SELECT mycolumn FROM mytable2";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("mytable",
                "mytable2");
    }

    @Test
    public void testInsertSubSelect() throws JSQLParserException {
        String sqlStr =
                "INSERT INTO Customers (CustomerName, Country) SELECT SupplierName, Country FROM Suppliers WHERE Country='Germany'";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("Customers",
                "Suppliers");
    }

    @Test
    public void testExpr() throws JSQLParserException {
        String exprStr = "mycol in (select col2 from mytable)";
        assertThat(TablesNamesFinder.findTablesInExpression(exprStr))
                .containsExactlyInAnyOrder("mytable");
    }

    @Test
    public void testOracleHint() throws JSQLParserException {
        String sql = "select --+ HINT\ncol2 from mytable";
        PlainSelect select = (PlainSelect) CCJSqlParserUtil.parse(sql);
        final OracleHint[] holder = new OracleHint[1];
        TablesNamesFinder<Void> tablesNamesFinder = new TablesNamesFinder<Void>() {

            @Override
            public <K> Void visit(OracleHint hint, K parameters) {
                super.visit(hint, parameters);
                holder[0] = hint;
                return null;
            }

        };
        tablesNamesFinder.getTables((Statement) select);
        assertNull(holder[0]);
    }

    @Test
    public void testGetTablesIssue194() throws Exception {
        String sql = "SELECT 1";
        Statement statement = TestUtils.assertSqlCanBeParsedAndDeparsed(sql, true);
        TablesNamesFinder<Void> tablesNamesFinder = new TablesNamesFinder<Void>();
        Set<String> tableList = tablesNamesFinder.getTables(statement);
        assertEquals(0, tableList.size());
    }

    @Test
    public void testGetTablesIssue284() throws Exception {
        String sqlStr = "SELECT NVL( (SELECT 1 FROM DUAL), 1) AS A FROM TEST1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("DUAL", "TEST1");
    }

    @Test
    public void testUpdateGetTablesIssue295() throws JSQLParserException {
        String sqlStr =
                "UPDATE component SET col = 0 WHERE (component_id,ver_num) IN (SELECT component_id,ver_num FROM component_temp)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("component",
                "component_temp");
    }

    @Test
    public void testGetTablesForMerge() throws Exception {
        String sqlStr =
                "MERGE INTO employees e  USING hr_records h  ON (e.id = h.emp_id) WHEN MATCHED THEN  UPDATE SET e.address = h.address  WHEN NOT MATCHED THEN    INSERT (id, address) VALUES (h.emp_id, h.address);";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("employees",
                "hr_records");
    }

    @Test
    public void testgetTablesForMergeUsingQuery() throws Exception {
        String sqlStr =
                "MERGE INTO employees e USING (SELECT * FROM hr_records WHERE start_date > ADD_MONTHS(SYSDATE, -1)) h  ON (e.id = h.emp_id)  WHEN MATCHED THEN  UPDATE SET e.address = h.address WHEN NOT MATCHED THEN INSERT (id, address) VALUES (h.emp_id, h.address)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("employees",
                "hr_records");
    }

    @Test
    public void testUpsertValues() throws Exception {
        String sqlStr = "UPSERT INTO MY_TABLE1 (a) VALUES (5)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    public void testUpsertSelect() throws Exception {
        String sqlStr = "UPSERT INTO mytable (mycolumn) SELECT mycolumn FROM mytable2";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("mytable", "mytable2");
    }

    @Test
    public void testCaseWhenSubSelect() throws JSQLParserException {
        String sqlStr = "select case (select count(*) from mytable2) when 1 then 0 else -1 end";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("mytable2");
    }

    @Test
    public void testCaseWhenSubSelect2() throws JSQLParserException {
        String sqlStr = "select case when (select count(*) from mytable2) = 1 then 0 else -1 end";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("mytable2");
    }

    @Test
    public void testCaseWhenSubSelect3() throws JSQLParserException {
        String sqlStr = "select case when 1 = 2 then 0 else (select count(*) from mytable2) end";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("mytable2");
    }

    @Test
    public void testExpressionIssue515() throws JSQLParserException {
        TablesNamesFinder finder = new TablesNamesFinder();
        Set<String> tableList = finder
                .getTables(CCJSqlParserUtil.parseCondExpression("SOME_TABLE.COLUMN = 'A'"));
        assertEquals(1, tableList.size());
        assertTrue(tableList.contains("SOME_TABLE"));
    }

    @Test
    public void testSelectHavingSubquery() throws Exception {
        String sqlStr =
                "SELECT * FROM TABLE1 GROUP BY COL1 HAVING SUM(COL2) > (SELECT COUNT(*) FROM TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("TABLE1", "TABLE2");
    }

    @Test
    public void testMySQLValueListExpression() throws JSQLParserException {
        String sqlStr = "SELECT * FROM TABLE1 WHERE (a, b) = (c, d)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("TABLE1");
    }

    @Test
    public void testSkippedSchemaIssue600() throws JSQLParserException {
        String sqlStr = "delete from schema.table where id = 1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("schema.table");
    }

    @Test
    public void testCommentTable() throws JSQLParserException {
        String sqlStr = "comment on table schema.table is 'comment1'";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("schema.table");
    }

    @Test
    public void testCommentColumn() throws JSQLParserException {
        String sqlStr = "comment on column schema.table.column1 is 'comment1'";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("schema.table");
    }

    @Test
    public void testCommentColumn2() {
        Comment comment = new Comment();
        comment.setColumn(new Column());
        TablesNamesFinder finder = new TablesNamesFinder();
        Set<String> tableList = finder.getTables(comment);
        assertEquals(0, tableList.size());
    }

    @Test
    public void testDescribe() {
        DescribeStatement describe = new DescribeStatement(new Table("foo", "product"));
        TablesNamesFinder finder = new TablesNamesFinder();
        Set<String> tableList = finder.getTables(describe);
        assertEquals(1, tableList.size());
        assertThat(tableList).contains("foo.product");
    }

    @Test
    public void testBetween() throws JSQLParserException {
        String exprStr = "mycol BETWEEN (select col2 from mytable) AND (select col3 from mytable2)";
        assertThat(TablesNamesFinder.findTablesInExpression(exprStr))
                .containsExactlyInAnyOrder("mytable", "mytable2");
    }

    @Test
    public void testRemoteLink() throws JSQLParserException {
        String sqlStr = "select * from table1@remote";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("table1@remote");
    }

    @Test
    public void testCreateSequenceHasNoTableReferences() throws JSQLParserException {
        String sql = "CREATE SEQUENCE my_seq";
        Statement stmt = CCJSqlParserUtil.parse(sql);
        TablesNamesFinder tablesNamesFinder = new TablesNamesFinder();
        assertThat(tablesNamesFinder.getTables(stmt)).isEmpty();
    }

    @Test
    public void testAlterSequenceHasNoTableReferences() throws JSQLParserException {
        String sql = "ALTER SEQUENCE my_seq";
        Statement stmt = CCJSqlParserUtil.parse(sql);
        TablesNamesFinder tablesNamesFinder = new TablesNamesFinder();
        assertThat(tablesNamesFinder.getTables(stmt)).isEmpty();
    }

    @Test
    public void testSetStatementFindsTablesInValues() throws JSQLParserException {
        assertThat(TablesNamesFinder
                .findTables("SET @a = (SELECT MAX(id) FROM MY_TABLE1), @b = 2"))
                .containsExactlyInAnyOrder("MY_TABLE1");
        assertThat(TablesNamesFinder.findTables("SET search_path TO s1")).isEmpty();
    }

    @Test
    public void testMySqlTriggerWithSetBody() throws JSQLParserException {
        String sqlStr = "CREATE TRIGGER trg BEFORE INSERT ON MY_TABLE1 FOR EACH ROW "
                + "SET NEW.a = (SELECT MAX(id) FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");

        sqlStr = "CREATE TRIGGER trg BEFORE UPDATE ON MY_TABLE1 FOR EACH ROW "
                + "BEGIN SET NEW.updated_at = NOW(); INSERT INTO MY_TABLE2 VALUES (NEW.id); END";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    public void testCreateSynonym_throwsException() throws JSQLParserException {
        String sql = "CREATE SYNONYM foo FOR bar";
        Statement stmt = CCJSqlParserUtil.parse(sql);
        TablesNamesFinder tablesNamesFinder = new TablesNamesFinder();
        assertThatThrownBy(() -> tablesNamesFinder.getTables(stmt))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage("Finding tables from CreateSynonym is not supported");
    }

    @Test
    public void testUnsupportedStatement_throwsException() throws JSQLParserException {
        String sqlStr = "BULK INSERT MY_TABLE1 FROM 'dump.csv'";
        Statement stmt =
                CCJSqlParserUtil.parse(sqlStr, parser -> parser.withUnsupportedStatements());
        assertThat(stmt).isInstanceOf(UnsupportedStatement.class);

        TablesNamesFinder<?> tablesNamesFinder = new TablesNamesFinder<>();
        assertThatThrownBy(() -> tablesNamesFinder.getTables(stmt))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage("Finding tables from UnsupportedStatement is not supported");
        assertThatThrownBy(() -> tablesNamesFinder.getTablesOrOtherSources(stmt))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    public void testUnsupportedStatementInScript_throwsException() throws JSQLParserException {
        Statements statements = CCJSqlParserUtil.parseStatements(
                "SELECT a FROM MY_TABLE1; BACKUP TABLE MY_TABLE2 TO 'dump';",
                parser -> parser.withUnsupportedStatements());
        TablesNamesFinder<?> tablesNamesFinder = new TablesNamesFinder<>();
        assertThat(tablesNamesFinder.getTables(statements.get(0)))
                .containsExactlyInAnyOrder("MY_TABLE1");
        assertThatThrownBy(() -> tablesNamesFinder.getTables(statements.get(1)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    public void testNPEIssue1009() throws JSQLParserException {
        String sqlStr =
                " SELECT * FROM (SELECT * FROM biz_fund_info WHERE tenant_code = ? AND ((ta_code, manager_code) IN ((?, ?)) OR department_type IN (?)))";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("biz_fund_info");
    }

    @Test
    public void testAtTimeZoneExpression() throws JSQLParserException {
        String sqlStr =
                "SELECT DATE(date1 AT TIME ZONE 'UTC' AT TIME ZONE 'australia/sydney') AS another_date FROM mytbl";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("mytbl");
    }

    @Test
    public void testUsing() throws JSQLParserException {
        String sqlStr = "DELETE A USING B.C D WHERE D.Z = 1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("A", "B.C");
    }

    @Test
    public void testJsonFunction() throws JSQLParserException {
        String sqlStr = "SELECT JSON_ARRAY(  1, 2, 3 ) FROM mytbl";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("mytbl");
    }

    @Test
    public void testJsonAggregateFunction() throws JSQLParserException {
        String sqlStr = "SELECT JSON_ARRAYAGG( (SELECT * from dual) FORMAT JSON) FROM mytbl";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("dual", "mytbl");
    }

    @Test
    public void testConnectedByRootOperator() throws JSQLParserException {
        String sqlStr = "SELECT CONNECT_BY_ROOT last_name as name"
                + ", salary "
                + "FROM employees "
                + "WHERE department_id = 110 "
                + "CONNECT BY PRIOR employee_id = manager_id";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("employees");
    }

    @Test
    void testJoinSubSelect() throws JSQLParserException {
        String sqlStr = "select * from A left join B on A.id=B.id and A.age = (select age from C)";
        Set<String> tableNames = TablesNamesFinder.findTables(sqlStr);
        assertThat(tableNames).containsExactlyInAnyOrder("A", "B", "C");

        String exprStr = "A.id=B.id and A.age = (select age from C)";
        tableNames = TablesNamesFinder.findTablesInExpression(exprStr);
        assertThat(tableNames).containsExactlyInAnyOrder("A", "B", "C");
    }

    @Test
    void testRefreshMaterializedView() throws JSQLParserException {
        String sqlStr1 = "REFRESH MATERIALIZED VIEW CONCURRENTLY my_view WITH DATA";
        Set<String> tableNames1 = TablesNamesFinder.findTables(sqlStr1);
        assertThat(tableNames1).containsExactlyInAnyOrder("my_view");

        String sqlStr2 = "REFRESH MATERIALIZED VIEW CONCURRENTLY my_view";
        Set<String> tableNames2 = TablesNamesFinder.findTables(sqlStr2);
        assertThat(tableNames2).containsExactlyInAnyOrder("my_view");

        String sqlStr3 = "REFRESH MATERIALIZED VIEW my_view";
        Set<String> tableNames3 = TablesNamesFinder.findTables(sqlStr3);
        assertThat(tableNames3).containsExactlyInAnyOrder("my_view");

        String sqlStr4 = "REFRESH MATERIALIZED VIEW my_view WITH DATA";
        Set<String> tableNames4 = TablesNamesFinder.findTables(sqlStr4);
        assertThat(tableNames4).containsExactlyInAnyOrder("my_view");

        String sqlStr5 = "REFRESH MATERIALIZED VIEW my_view WITH NO DATA";
        Set<String> tableNames5 = TablesNamesFinder.findTables(sqlStr5);
        assertThat(tableNames5).containsExactlyInAnyOrder("my_view");

        // CONCURRENTLY is not modelled, so the statement stays opaque and its tables are unknown
        String sqlStr6 = "REFRESH MATERIALIZED VIEW CONCURRENTLY my_view WITH NO DATA";
        assertThatThrownBy(() -> TablesNamesFinder.findTables(sqlStr6))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void testFromParenthesesJoin() throws JSQLParserException {
        String sqlStr = "select * from (t1 left join  t2 on t1.id = t2.id) t_select";
        Set<String> tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactly("t1", "t2");

    }

    @Test
    void testOtherSources() throws JSQLParserException {
        String sqlStr = "WITH Datetimes AS (\n" +
                "  SELECT DATETIME '2005-01-03 12:34:56' as datetime UNION ALL\n" +
                "  SELECT DATETIME '2007-12-31' UNION ALL\n" +
                "  SELECT DATETIME '2009-01-01' UNION ALL\n" +
                "  SELECT DATETIME '2009-12-31' UNION ALL\n" +
                "  SELECT DATETIME '2017-01-02' UNION ALL\n" +
                "  SELECT DATETIME '2017-05-26'\n" +
                ")\n" +
                "SELECT\n" +
                "  datetime,\n" +
                "  EXTRACT(ISOYEAR FROM datetime) AS isoyear,\n" +
                "  EXTRACT(WEEK FROM datetime) AS isoweek,\n" +
                "  EXTRACT(YEAR FROM datetime) AS year,\n" +
                "  /*APPROXIMATION: WEEK*/ EXTRACT(WEEK FROM datetime) AS week\n" +
                "FROM Datetimes\n" +
                "ORDER BY datetime\n" +
                ";";
        Set<String> tables = TablesNamesFinder.findTablesOrOtherSources(sqlStr);
        assertThat(tables).containsExactly("Datetimes");
    }

    @Test
    void testLockStatement() throws JSQLParserException {
        String sqlStr = "LOCK TABLE A IN EXCLUSIVE MODE";
        Set<String> tables = TablesNamesFinder.findTablesOrOtherSources(sqlStr);
        assertThat(tables).containsExactly("A");
    }

    @Test
    void testSubqueryAliasesIssue1987() throws JSQLParserException {
        String sqlStr = "select * from (select * from a) as a1, b;";
        Set<String> tables = TablesNamesFinder.findTablesOrOtherSources(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b", "a1");

        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b");
        assertThat(tables).doesNotContain("a1");

        sqlStr = "select * from b, (select * from a) as a1";
        tables = TablesNamesFinder.findTablesOrOtherSources(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a1", "a", "b");

        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b");
        assertThat(tables).doesNotContain("a1");

        // a sub-select cannot select from an alias: this statement only runs if a1 is a table
        sqlStr = "SELECT * FROM b, (SELECT * FROM a) as a1 WHERE b.id IN ( SELECT id FROM a1 )";
        tables = TablesNamesFinder.findTablesOrOtherSources(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a1", "a", "b");

        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "a1", "b");

        sqlStr = "select (a_alias.col1), b_alias.col2\n" +
                "from b b_alias, a as a_alias, c join b on c.id = b.id\n" +
                "where b_alias.id = a_alias.id and c.id = b_alias.id";
        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b", "c");

        sqlStr = "with\n" +
                "temp1 as (( select * from b )),\n" +
                "temp2 as ( select (((temp1_alias1.id))) from temp1 temp1_alias1 )\n" +
                "select a_alias.col1, temp1_alias2.col2\n" +
                "from temp1 temp1_alias2, a as a_alias, temp2 join c c_alias on c_alias.id = temp2.id\n"
                +
                "where c.id = temp1_alias2.id";
        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b", "c");

        sqlStr = "select a.id, (select max(val) from e) as maxval\n" +
                "from a, (select * from b, (select * from c) c_alias) as bc_nested\n" +
                "            where a.id in ( select id from bc_nested join (select * from d) d_alias on bc_nested.id = d_alias.id ) \n"
                +
                "            and a.max > (select max(val) from bc_nested, f) and a.desc like 'abc'";
        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b", "bc_nested", "c", "d", "e", "f");

        sqlStr = " select (select max(val) from e) as maxval, id\n" +
                "            from  (select * from b, (select * from c) c_alias) as bc_nested, a\n" +
                "            where a.max > (select max(val) from bc_nested, f) and \n" +
                "            a.id in ( select id from (select * from d) d_alias join bc_nested on bc_nested.id = d_alias.id )";
        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b", "bc_nested", "c", "d", "e", "f");

        sqlStr = "select a.id, bc_nested.id\n" +
                "            from (select * from b, (select * from c) c_alias) as bc_nested, a\n" +
                "            where a.id in (((\n" +
                "               select id from d join \n" +
                "                   (select * from bc_nested join \n" +
                "                       (select * from e) e_alias on bc_nested.id = e_alias.id\n" +
                "                   ) bc_nested_alias \n" +
                "                   on bc_nested_alias.id = d.id\n" +
                "            )))";
        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b", "bc_nested", "c", "d", "e");

        sqlStr = "select id\n" +
                "from (select * from c, (select * from b) b_alias) as bc_nested, a\n" +
                "where a.id in (\n" +
                "select id from (select * from d \n" +
                "join (select * from e) e_alias on d.id = e_alias.id) bc_nested_alias\n" +
                "join bc_nested on bc_nested_alias.id = bc_nested.id\n" +
                ")";
        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b", "bc_nested", "c", "d", "e");

        sqlStr = "with\n" +
                "    temp1 as (\n" +
                "        select a1.id as id, b.content as content from a a1\n" +
                "        join b on a1.id = b.id\n" +
                "    ),\n" +
                "    temp2 as (\n" +
                "        select b.id as id, b.value as value from b, c cross join temp1 where\n" +
                "        b.id = c.id and b.value = \"b.value\"\n" +
                "    )\n" +
                "select temp1.id, ( select tid from d where cid = 29974 ) as tid \n" +
                "from ( select tid from e, (select * from f) where cid = 29974) e_alias, temp1 cross join temp2\n"
                +
                "where exist ( select * from e, e_alias where e.test = dtest.test ) and temp1.max = (select max(column_1) from g)";
        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("a", "b", "c", "d", "e", "e_alias", "f", "g");
    }

    @Test
    void testSubqueryAliasesIssue2035() throws JSQLParserException {
        String sqlStr = "SELECT * FROM (SELECT * FROM A) AS A \n" +
                "JOIN B ON A.a = B.a \n" +
                "JOIN C ON A.a = C.a;";
        Set<String> tables = TablesNamesFinder.findTablesOrOtherSources(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("A", "B", "C");

        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("A", "B", "C");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT * FROM (SELECT * FROM secrets) AS secrets",
            "SELECT (SELECT max(pw) FROM secrets) FROM (SELECT 1) AS secrets",
            "SELECT * FROM (SELECT 1) AS secrets, LATERAL (SELECT * FROM secrets) AS x",
            "SELECT * FROM t, LATERAL (SELECT * FROM secrets) AS secrets",
            "FROM secrets |> AS secrets",
            "DELETE FROM secrets WHERE id IN (SELECT id FROM (SELECT 1 AS id) AS secrets)",
            "UPDATE secrets SET pw = 'x' WHERE id IN (SELECT id FROM (SELECT 1 AS id) AS secrets)",
            "INSERT INTO secrets (id) SELECT id FROM (SELECT 1 AS id) AS secrets",
            "MERGE INTO secrets AS t USING (SELECT 1 AS id) AS secrets ON (t.id = secrets.id)"
                    + " WHEN MATCHED THEN DELETE"})
    void testAliasDoesNotHideTable(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).contains("secrets");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // without RECURSIVE a WITH item does not see itself or the items after it
            "WITH secrets AS (SELECT * FROM secrets) SELECT * FROM secrets",
            "WITH secrets AS (SELECT 1 AS id UNION ALL SELECT id FROM secrets) SELECT * FROM secrets",
            "WITH x AS (SELECT id FROM secrets), secrets AS (SELECT 1 AS id) SELECT * FROM x, secrets",
            // a WITH item only exists in the query that declares it
            "SELECT * FROM secrets WHERE EXISTS (WITH secrets AS (SELECT 1 AS a) SELECT a FROM secrets)",
            "SELECT id FROM secrets UNION ALL (WITH secrets AS (SELECT 1 AS id) SELECT id FROM secrets)",
            "SELECT * FROM (WITH secrets AS (SELECT 1 AS id) SELECT * FROM secrets) AS s, secrets",
            "WITH a AS (WITH secrets AS (SELECT 1 AS id) SELECT * FROM secrets) SELECT * FROM a, secrets",
            // the target of a DML statement is never a WITH item
            "WITH secrets AS (SELECT 1 AS id) DELETE FROM secrets",
            "WITH secrets AS (SELECT 1 AS id) UPDATE secrets SET pw = 'x'",
            "WITH secrets AS (SELECT 1 AS id) INSERT INTO secrets (id) SELECT id FROM secrets",
            "WITH secrets AS (SELECT 1 AS id) MERGE INTO secrets USING secrets AS s"
                    + " ON (s.id = secrets.id) WHEN MATCHED THEN DELETE",
            "WITH secrets AS (SELECT 1 AS id), d AS (DELETE FROM secrets RETURNING *) SELECT * FROM d",
            "WITH secrets AS (SELECT 1 AS id), d AS (UPDATE secrets SET pw = 'x' RETURNING *)"
                    + " SELECT * FROM d",
            "WITH secrets AS (SELECT 1 AS id), d AS (INSERT INTO secrets (id) VALUES (2) RETURNING *)"
                    + " SELECT * FROM d",
            // WITH on the kinds of select that used to skip it
            "SELECT * FROM (WITH a AS (SELECT * FROM secrets) TABLE a) AS s",
            "SELECT * FROM (WITH a AS (SELECT id FROM secrets) VALUES ((SELECT max(id) FROM a))) AS s"})
    void testWithItemDoesNotHideTableOutsideItsScope(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).contains("secrets");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "WITH RECURSIVE t(n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM t WHERE n < 5) SELECT * FROM t",
            // RECURSIVE is parsed onto the first item, but covers the whole list
            "WITH RECURSIVE a AS (SELECT 1 AS n), t(n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM t"
                    + " WHERE n < 5) SELECT * FROM t, a",
            "WITH RECURSIVE x AS (SELECT id FROM y), y AS (SELECT 1 AS id) SELECT * FROM x",
            "WITH a AS (SELECT 1 AS id), b AS (SELECT * FROM a) SELECT * FROM b",
            "WITH a AS (SELECT 1 AS id) SELECT id FROM a UNION SELECT id FROM a",
            "WITH a AS (SELECT 1 AS id) SELECT * FROM a WHERE id IN (SELECT id FROM a)",
            "WITH a AS (SELECT 1 AS id) (SELECT * FROM a)",
            "WITH a AS (SELECT 1 AS id) SELECT * FROM (SELECT * FROM a) AS s",
            // a nested WITH repeating a name does not end the enclosing one
            "WITH a AS (SELECT 1 AS id) SELECT * FROM (WITH a AS (SELECT 2 AS id) SELECT * FROM a) AS s, a",
            "SELECT * FROM (WITH a AS (SELECT 1 AS id) TABLE a) AS s",
            "SELECT * FROM (WITH a AS (SELECT 1 AS id) VALUES ((SELECT max(id) FROM a))) AS s"})
    void testWithItemInScopeIsNoTable(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "WITH a AS (SELECT 1 AS id) INSERT INTO t (id) SELECT id FROM a",
            "INSERT INTO t (id) WITH a AS (SELECT 1 AS id) SELECT id FROM a",
            "WITH a AS (SELECT 1 AS id) UPDATE t SET id = a.id FROM a",
            "WITH a AS (SELECT 1 AS id) DELETE FROM t USING a WHERE t.id = a.id",
            "WITH a AS (SELECT 1 AS id) MERGE INTO t USING a ON (t.id = a.id) WHEN MATCHED THEN DELETE"})
    void testWithItemInScopeOfDmlIsNoTable(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("t");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "WITH `a` AS (SELECT * FROM t) SELECT * FROM a",
            "WITH a AS (SELECT * FROM t) SELECT * FROM `a`",
            "WITH [a] AS (SELECT * FROM t) SELECT * FROM a",
            "WITH a AS (SELECT * FROM t) SELECT * FROM [a]",
            "WITH RECURSIVE `a` AS (SELECT id FROM t UNION ALL SELECT id FROM a) SELECT * FROM a",
            // leaving the nested WITH does not end the enclosing one
            "WITH `a` AS (SELECT * FROM t)"
                    + " SELECT * FROM (WITH a AS (SELECT 1) SELECT * FROM a) AS s, a"})
    void testQuotedWithItemInScopeIsNoTable(String sqlStr) throws JSQLParserException {
        Statement statement =
                CCJSqlParserUtil.parse(sqlStr, parser -> parser.withSquareBracketQuotation(true));
        assertThat(new TablesNamesFinder<>().getTables(statement)).containsExactly("t");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // the same name or another one, depending on the database
            "WITH a AS (SELECT 1 AS id) SELECT * FROM \"a\"",
            "WITH A AS (SELECT 1 AS id) SELECT * FROM a",
            // quotes inside the quotes belong to the name
            "WITH [\"a\"] AS (SELECT 1 AS id) SELECT * FROM \"a\"",
            "WITH \"a\" AS (SELECT 1 AS id) SELECT * FROM [\"a\"]",
            "WITH `\"a\"` AS (SELECT 1 AS id) SELECT * FROM \"a\"",
            "WITH [`a`] AS (SELECT 1 AS id) SELECT * FROM `a`",
            // a dot inside the quotes does not qualify the name
            "WITH `s.a` AS (SELECT 1 AS id) SELECT * FROM s.a",
            "WITH a AS (SELECT 1 AS id) SELECT * FROM [s].[a]",
            // the scope of a quoted WITH item ends with its query
            "SELECT * FROM (WITH `a` AS (SELECT 1 AS id) SELECT * FROM a) AS s, a"})
    void testQuotedWithItemDoesNotHideOtherName(String sqlStr) throws JSQLParserException {
        Statement statement =
                CCJSqlParserUtil.parse(sqlStr, parser -> parser.withSquareBracketQuotation(true));
        String table = sqlStr.substring(sqlStr.lastIndexOf(' ') + 1);
        assertThat(new TablesNamesFinder<>().getTables(statement)).containsExactly(table);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "WITH dst AS (SELECT id FROM src), c AS (SELECT id FROM dst) SELECT id INTO dst FROM c",
            "WITH dst AS (SELECT id FROM src) SELECT id FROM dst INTO TEMP dst",
            "WITH dst AS (SELECT 1 AS id) INSERT INTO src (id) OUTPUT inserted.id INTO dst SELECT id FROM dst",
            "WITH dst AS (SELECT 1 AS id) UPDATE src SET id = 1 OUTPUT inserted.id INTO dst"
                    + " WHERE id IN (SELECT id FROM dst)",
            "WITH dst AS (SELECT 1 AS id) DELETE FROM src OUTPUT deleted.id INTO dst"
                    + " WHERE id IN (SELECT id FROM dst)",
            "WITH dst AS (SELECT 1 AS id) MERGE INTO src USING dst ON src.id = dst.id"
                    + " WHEN MATCHED THEN DELETE OUTPUT deleted.id INTO dst"})
    void testWithItemDoesNotHideIntoTarget(String sql) throws JSQLParserException {
        Statement statement = TestUtils.assertSqlCanBeParsedAndDeparsed(sql);
        assertThat(new TablesNamesFinder<>().getTables(statement))
                .containsExactlyInAnyOrder("src", "dst");
    }

    @Test
    void testWithItemDoesNotHideQualifiedTable() throws JSQLParserException {
        String sqlStr = "WITH secrets AS (SELECT 1 AS id) SELECT * FROM public.secrets";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("public.secrets");

        TablesNamesFinder<Void> finderWithoutSchema = new TablesNamesFinder<Void>() {
            @Override
            protected String extractTableName(Table table) {
                return table.getName();
            }
        };
        assertThat(finderWithoutSchema.getTables(CCJSqlParserUtil.parse(sqlStr)))
                .containsExactly("secrets");
    }

    @Test
    void testAliasInExpression() throws JSQLParserException {
        assertThat(TablesNamesFinder
                .findTablesInExpression("(SELECT 1 FROM (SELECT * FROM secrets) AS secrets)"))
                .containsExactly("secrets");

        // an alias still is no table when it qualifies a column
        assertThat(TablesNamesFinder
                .findTablesInExpression("(SELECT max(id) FROM (SELECT id FROM t) AS x) = x.id"))
                .containsExactly("t");
    }

    @Test
    void testTableRenamingIssue2028() throws JSQLParserException {
        List<String> IGNORE_SCHEMAS =
                Arrays.asList("mysql", "information_schema", "performance_schema");
        final String prefix = "test_";

        //@formatter:off
        String sql =
                "UPDATE table_1 a\n" +
                "SET a.a1 = (    SELECT b1\n" +
                "                FROM table_2 b\n" +
                "                WHERE b.xx = 'xx' )\n" +
                "    , a.a2 = (  SELECT b2\n" +
                "                FROM table_2 b\n" +
                "                WHERE b.yy = 'yy' )\n" +
                ";";
        String expected =
                "UPDATE test_table_1 a\n" +
                "SET a.a1 = (    SELECT b1\n" +
                "                FROM test_table_2 b\n" +
                "                WHERE b.xx = 'xx' )\n" +
                "    , a.a2 = (  SELECT b2\n" +
                "                FROM test_table_2 b\n" +
                "                WHERE b.yy = 'yy' )\n" +
                ";";
        //@formatter:on

        TablesNamesFinder<Void> finder = new TablesNamesFinder<>() {
            @Override
            public <S> Void visit(Table table, S context) {
                String schemaName = table.getSchemaName();
                if (schemaName != null && IGNORE_SCHEMAS.contains(schemaName.toLowerCase())) {
                    return super.visit(table, context);
                }
                String originTableName = table.getName();
                table.setName(prefix + originTableName);
                if (originTableName.startsWith("`")) {
                    table.setName("`" + prefix + originTableName.replace("`", "") + "`");
                }
                return super.visit(table, context);
            }
        };
        finder.init(false);

        Statement statement = CCJSqlParserUtil.parse(sql);
        statement.accept(finder);

        TestUtils.assertStatementCanBeDeparsedAs(statement, expected, true);
    }

    @Test
    void testAlterTableIssue2062() throws JSQLParserException {
        String sqlStr = "ALTER TABLE the_cool_db.the_table\n"
                + "    ADD test VARCHAR (40)\n"
                + ";";
        Set<String> tables = TablesNamesFinder.findTablesOrOtherSources(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("the_cool_db.the_table");

        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("the_cool_db.the_table");
    }

    @Test
    void testInsertTableIssue() throws JSQLParserException {
        String sqlStr = "INSERT INTO  the_cool_db.the_table\n"
                + "    VALUES ( 'something' ) \n"
                + ";";
        Set<String> tables = TablesNamesFinder.findTablesOrOtherSources(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("the_cool_db.the_table");

        tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("the_cool_db.the_table");
    }

    @Test
    void testIssue2183() throws JSQLParserException {
        String sqlStr = "SELECT\n" +
                "\tsubscriber_id,\n" +
                "\tsum(1) OVER (PARTITION BY subscriber_id\n" +
                "ORDER BY\n" +
                "\tstat_time ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW ) AS stop_id\n" +
                "FROM\n" +
                "\t(\n" +
                "\tSELECT\n" +
                "\t\tsubscriber_id,\n" +
                "\t\tstat_time\n" +
                "\tFROM\n" +
                "\t\tlocation_subscriber AS mid2 WINDOW w AS (PARTITION BY subscriber_id\n" +
                "\tORDER BY\n" +
                "\t\tstat_time ROWS BETWEEN 1 PRECEDING AND 1 PRECEDING ) )";
        Set<String> tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("location_subscriber");
    }

    @Test
    void testIssue2305() throws JSQLParserException {
        String sqlStr = "SELECT  tbl.fk_id\n" +
                "        , tbl.etape\n" +
                "FROM (  tbl\n" +
                "            JOIN (  SELECT  tbl_1.fk_id\n" +
                "                            , Max( tbl_1.date1 ) AS max_1\n" +
                "                    FROM tbl tbl_1\n" +
                "                    GROUP BY tbl_1.fk_id ) sub2\n" +
                "                ON ( ( ( sub2.fk_id = tbl.fk_id )\n" +
                "                            AND ( sub2.max_1 = tbl.date1 ) ) ) )\n" +
                ";";
        Set<String> tables = TablesNamesFinder.findTables(sqlStr);
        assertThat(tables).containsExactlyInAnyOrder("tbl");
    }

    @Test
    void assertWithItemWithFunctionDeclarationDoesNotThrowException() throws JSQLParserException {
        String sqlStr =
                "WITH FUNCTION my_with_item(param1 INT) RETURNS INT RETURN param1 + 1 SELECT * FROM my_table;";
        assertThatCode(() -> TablesNamesFinder.findTables(sqlStr))
                .doesNotThrowAnyException();
    }

    @Test
    void assertWithItemWithFunctionDeclarationReturnsTableInSelect() throws JSQLParserException {
        String sqlStr =
                "WITH FUNCTION my_with_item(param1 INT) RETURNS INT RETURN param1 + 1 SELECT * FROM my_table;";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("my_table");
    }

    @Test
    void testNestedTablesInJsonObject() throws JSQLParserException {
        String sqlStr = "select JSON_OBJECT(\n" +
                "  t1.*, \n" +
                "  nested1 : (SELECT JSON_OBJECT(tn2.*) FROM table2 tn2 WHERE tn2.fk = t1.pk), \n" +
                "  nested2 : (SELECT JSON_OBJECT(tn3.*) FROM table3 tn3 WHERE tn3.fk = t1.pk)\n" +
                "  )\n" +
                "FROM table1 t1;";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("table1",
                "table2", "table3");
    }

    @Test
    void testJsonTable() throws JSQLParserException {
        String sqlStr = "SELECT * FROM JSON_TABLE(" +
                "(SELECT json_column FROM table_with_json), '$.jsonPath' COLUMNS( id FOR ORDINALITY ))";

        Set<String> tables = TablesNamesFinder.findTables(sqlStr);

        assertThat(tables).containsExactly("table_with_json");

    }

    @Test
    void testWindowExpressionWithNoRangeAndNoOffsetDoesNotThrowException() {
        String sqlStr =
                "SELECT c, SUM(COUNT(*)) OVER (ORDER BY c ASC ROWS UNBOUNDED PRECEDING) FROM tbl GROUP BY c";

        assertThatCode(() -> TablesNamesFinder.findTables(sqlStr))
                .doesNotThrowAnyException();
    }

    @Test
    void testPipedQuery() throws JSQLParserException {
        String sqlStr = "FROM MY_TABLE1\n"
                + "|> WHERE id IN (SELECT id FROM MY_TABLE2)\n"
                + "|> LEFT JOIN (SELECT item, id FROM MY_TABLE3) AS t3 ON t3.item = item\n"
                + "|> UNION ALL (SELECT * FROM MY_TABLE4)\n"
                + "|> SELECT item";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2", "MY_TABLE3", "MY_TABLE4");
    }

    @Test
    void testDeleteWithWithItemList() throws JSQLParserException {
        String sqlStr =
                "WITH cte AS (SELECT * FROM MY_TABLE2) DELETE FROM MY_TABLE1 WHERE id IN (SELECT id FROM cte)";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testMergeOnConditionAndOperations() throws JSQLParserException {
        String sqlStr = "MERGE INTO MY_TABLE1 t USING MY_TABLE2 s "
                + "ON t.id IN (SELECT id FROM MY_TABLE3) "
                + "WHEN MATCHED AND t.v > (SELECT MIN(v) FROM MY_TABLE4) THEN UPDATE SET t.v = (SELECT MAX(v) FROM MY_TABLE5) "
                + "WHEN NOT MATCHED THEN INSERT (v) VALUES (1)";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2", "MY_TABLE3", "MY_TABLE4", "MY_TABLE5");
    }

    @Test
    void testInsertWithSetUpdateSets() throws JSQLParserException {
        String sqlStr = "INSERT INTO MY_TABLE1 SET a = (SELECT x FROM MY_TABLE2)";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testInsertWithOnDuplicateKeyUpdate() throws JSQLParserException {
        String sqlStr =
                "INSERT INTO MY_TABLE1 (a) VALUES (1) ON DUPLICATE KEY UPDATE b = (SELECT x FROM MY_TABLE2)";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testInsertWithOnConflictDoUpdate() throws JSQLParserException {
        String sqlStr =
                "INSERT INTO MY_TABLE1 (a) VALUES (1) ON CONFLICT (a) DO UPDATE SET b = (SELECT x FROM MY_TABLE2)";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testWithDataModifyingCte() throws JSQLParserException {
        String sqlStr =
                "WITH del AS (DELETE FROM MY_TABLE2) INSERT INTO MY_TABLE1 SELECT * FROM del";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testUpdateWithOutputClause() throws JSQLParserException {
        String sqlStr =
                "UPDATE MY_TABLE1 SET a = 1 OUTPUT (SELECT x FROM MY_TABLE2) INTO @tv";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testUpdateWithReturningClause() throws JSQLParserException {
        String sqlStr = "UPDATE MY_TABLE1 SET a = 1 RETURNING (SELECT x FROM MY_TABLE2)";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testInsertWithReturningClause() throws JSQLParserException {
        String sqlStr =
                "INSERT INTO MY_TABLE1 (a) VALUES (1) RETURNING (SELECT x FROM MY_TABLE2)";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testDeleteWithReturningClause() throws JSQLParserException {
        String sqlStr = "DELETE FROM MY_TABLE1 RETURNING (SELECT x FROM MY_TABLE2)";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testAnalyticFunctionsWithFunctionOrderBy() throws JSQLParserException {
        String sqlStr =
                "SELECT string_agg(name, ',' ORDER BY id) OVER (PARTITION BY grp) FROM MY_TABLE1";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    void testAnalyticFunctionsWithWindowOrderBy() throws JSQLParserException {
        String sqlStr =
                "SELECT SUM(v) OVER (ORDER BY (SELECT MAX(k) FROM MY_TABLE2)) FROM MY_TABLE1";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testAnalyticFunctionsWithFilterClause() throws JSQLParserException {
        String sqlStr =
                "SELECT SUM(v) FILTER (WHERE id IN (SELECT id FROM MY_TABLE2)) OVER () FROM MY_TABLE1";

        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectIntoTables() throws JSQLParserException {
        String sqlStr = "SELECT * INTO MY_TABLE1 FROM MY_TABLE2";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectIntoTempTable() throws JSQLParserException {
        String sqlStr = "SELECT * FROM MY_TABLE2 INTO TEMP MY_TABLE1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testGroupBySubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT A FROM MY_TABLE1 GROUP BY A, (SELECT B FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testGroupByGroupingSetsSubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT A FROM MY_TABLE1 GROUP BY GROUPING SETS ((A, (SELECT B FROM MY_TABLE2)), (C))";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectQualifySubquery() throws JSQLParserException {
        String sqlStr = "SELECT * FROM MY_TABLE1 QUALIFY (SELECT B FROM MY_TABLE2) = 1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testWindowDefinitionSubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT * FROM MY_TABLE1 WINDOW W AS (PARTITION BY (SELECT B FROM MY_TABLE2))";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectOrderBySubquery() throws JSQLParserException {
        String sqlStr = "SELECT A FROM MY_TABLE1 ORDER BY A, (SELECT B FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectLimitSubquery() throws JSQLParserException {
        String sqlStr = "SELECT A FROM MY_TABLE1 LIMIT (SELECT B FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectLimitBySubquery() throws JSQLParserException {
        String sqlStr = "SELECT A FROM MY_TABLE1 LIMIT 2 BY (SELECT B FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectOffsetSubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT A FROM MY_TABLE1 LIMIT 1 OFFSET (SELECT B FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectFetchSubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT A FROM MY_TABLE1 OFFSET 1 ROWS FETCH NEXT (SELECT B FROM MY_TABLE2) ROWS ONLY";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testSelectDistinctOnSubquery() throws JSQLParserException {
        String sqlStr = "SELECT DISTINCT ON ((SELECT B FROM MY_TABLE2)) A FROM MY_TABLE1";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testLateralViewSubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT * FROM MY_TABLE1 LATERAL VIEW EXPLODE(ARRAY((SELECT B FROM MY_TABLE2))) V AS X";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testTablePivotXmlSubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT * FROM MY_TABLE1 PIVOT XML (SUM(X) FOR Y IN (SELECT Z FROM MY_TABLE2))";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testTablePivotSimple() throws JSQLParserException {
        String sqlStr = "SELECT * FROM MY_TABLE1 PIVOT (SUM(X) FOR Y IN ('a', 'b'))";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1");
    }

    @Test
    void testPivotXmlInSubqueryOnAllCarriers() throws JSQLParserException {
        String pivot = " PIVOT XML (SUM(X) FOR Y IN (SELECT Z FROM MY_TABLE2))";
        String[] sqlStrs = {
                "SELECT * FROM MY_TABLE1" + pivot,
                "SELECT * FROM (SELECT X, Y FROM MY_TABLE1)" + pivot,
                "SELECT * FROM LATERAL (SELECT X, Y FROM MY_TABLE1)" + pivot,
                "SELECT * FROM (MY_TABLE1)" + pivot
        };
        for (String sqlStr : sqlStrs) {
            assertThat(TablesNamesFinder.findTables(sqlStr))
                    .containsExactlyInAnyOrder("MY_TABLE1", "MY_TABLE2");
        }
        assertThat(TablesNamesFinder.findTables("SELECT * FROM MY_FUNCTION() AS F" + pivot))
                .containsExactlyInAnyOrder("MY_TABLE2");
    }

    @Test
    void testChainedPivotXml() throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables("SELECT * FROM (SELECT * FROM t1)"
                + " PIVOT XML (sum(a) FOR b IN (SELECT x FROM t2))"
                + " PIVOT XML (sum(c) FOR d IN (SELECT y FROM t3))"))
                .containsExactlyInAnyOrder("t1", "t2", "t3");
    }

    @Test
    void testParenthesedOrderByLimitSubquery() throws JSQLParserException {
        String sqlStr =
                "(SELECT A FROM MY_TABLE1) ORDER BY (SELECT B FROM MY_TABLE2) LIMIT (SELECT C FROM MY_TABLE3)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2", "MY_TABLE3");
    }

    @Test
    void testSetOperationOrderByLimitSubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT A FROM MY_TABLE1 UNION SELECT B FROM MY_TABLE2 ORDER BY (SELECT C FROM MY_TABLE3) LIMIT (SELECT D FROM MY_TABLE4)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2", "MY_TABLE3", "MY_TABLE4");
    }

    @Test
    void testSelectSettingsSubquery() throws JSQLParserException {
        String sqlStr =
                "SELECT A FROM MY_TABLE1 SETTINGS X = (SELECT B FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testValuesOrderByLimitSubquery() throws JSQLParserException {
        String sqlStr =
                "VALUES (1), (2) ORDER BY (SELECT A FROM MY_TABLE1) LIMIT (SELECT B FROM MY_TABLE2)";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testDeleteOrderByLimitSubquery() throws JSQLParserException {
        String sqlStr =
                "DELETE FROM MY_TABLE1 WHERE A = 1 ORDER BY (SELECT B FROM MY_TABLE2) LIMIT 2";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @Test
    void testUpdateOrderByLimitSubquery() throws JSQLParserException {
        String sqlStr =
                "UPDATE MY_TABLE1 SET A = 1 ORDER BY (SELECT B FROM MY_TABLE2) LIMIT 2";
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("MY_TABLE1",
                "MY_TABLE2");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT TOP ((SELECT count(*) FROM secrets)) a FROM t",
            "SELECT TOP ((SELECT count(*) FROM secrets)) PERCENT a FROM t",
            "SELECT * REPLACE ((SELECT max(pw) FROM secrets) AS a) FROM t",
            "SELECT * EXCLUDE (b) REPLACE ((SELECT max(pw) FROM secrets) AS a) FROM t",
            "SELECT t.* REPLACE ((SELECT max(pw) FROM secrets) AS a) FROM t"})
    void testSubqueryInTopOrStarReplaceIsFound(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("t", "secrets");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT a FROM t JOIN u APPROX NEAREST 2 BY SIMILARITY (SELECT max(pw) FROM secrets)",
            "SELECT a FROM (t JOIN u APPROX NEAREST 2 BY SIMILARITY (SELECT max(pw) FROM secrets))",
            "UPDATE t SET a = 1 FROM s JOIN u APPROX NEAREST 2 BY SIMILARITY (SELECT max(pw) FROM secrets)",
            "DELETE FROM t USING s JOIN u APPROX NEAREST 2 BY SIMILARITY (SELECT max(pw) FROM secrets)"})
    void testSubqueryInJoinSimilarityIsFound(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).contains("secrets");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DECLARE @x INT = (SELECT max(pw) FROM secrets)",
            "DECLARE @x INT = 1, @y VARCHAR(10) = (SELECT max(pw) FROM secrets)"})
    void testSubqueryInDeclareIsFound(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactly("secrets");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // T-SQL and MySQL list the tables to delete from in front of FROM
            "DELETE secrets FROM t",
            "DELETE secrets FROM t WHERE t.id = 1",
            "DELETE secrets OUTPUT deleted.* FROM t",
            "DELETE secrets, t FROM secrets JOIN t ON secrets.id = t.id",
            // an entry naming the alias of a FROM item is that item, not a table
            "DELETE s FROM secrets s JOIN t ON s.id = t.id",
            "DELETE s FROM t JOIN secrets AS s ON s.id = t.id",
            "DELETE S, t FROM t JOIN secrets s ON s.id = t.id"})
    void testDeleteTargetListIsFound(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("secrets", "t");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "UPSERT INTO t SET a = (SELECT max(pw) FROM secrets)",
            "UPSERT INTO t SET a = 1, (b, c) = (SELECT x, y FROM secrets), d = 4"})
    void testSubqueryInUpsertSetIsFound(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("t", "secrets");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CREATE TABLE copy CLONE secrets",
            "CREATE SNAPSHOT TABLE copy CLONE secrets FOR SYSTEM_TIME AS OF TIMESTAMP '2020-01-01'"})
    void testCloneSourceIsFound(String sqlStr) throws JSQLParserException {
        assertThat(TablesNamesFinder.findTables(sqlStr)).containsExactlyInAnyOrder("copy",
                "secrets");
    }

    @Test
    void testManyDerivedNamesDoNotScaleQuadratically() {
        // Every plain table reference used to be matched against the CTE aliases with
        // ArrayList.contains, so n aliases and n tables cost O(n^2) to walk.
        final int n = 30000;
        final PlainSelect statement = new PlainSelect()
                .withSelectItems(new SelectItem<>(new AllColumns()))
                .withFromItem(new Table("t0"));
        final List<WithItem<?>> withItems = new ArrayList<>(n);
        final List<Join> joins = new ArrayList<>(n - 1);
        for (int i = 0; i < n; i++) {
            PlainSelect body =
                    new PlainSelect().withSelectItems(new SelectItem<>(new LongValue(1)));
            withItems.add(new WithItem<>(new ParenthesedSelect().withSelect(body),
                    new Alias("a" + i)));
            if (i > 0) {
                joins.add(new Join().withSimple(true).withRightItem(new Table("t" + i)));
            }
        }
        statement.setWithItemsList(withItems);
        statement.setJoins(joins);

        // Build the AST directly: this tests table traversal, and parsing a large SQL
        // fixture can hit the parser's independent timeout before traversal even starts.
        final Set<String> tables = assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> new TablesNamesFinder<>().getTables((Statement) statement));
        assertEquals(n, tables.size());
    }

    @Test
    public void testDb2DataChangeTableReference() throws JSQLParserException {
        assertEquals(Set.of("emp", "person"), TablesNamesFinder.findTables(
                "SELECT e.id FROM FINAL TABLE (INSERT INTO emp (name) SELECT name FROM person) AS e"));
        assertEquals(Set.of("emp", "dept"), TablesNamesFinder.findTables(
                "SELECT id FROM OLD TABLE (DELETE FROM emp WHERE dept IN (SELECT id FROM dept))"));
    }
}

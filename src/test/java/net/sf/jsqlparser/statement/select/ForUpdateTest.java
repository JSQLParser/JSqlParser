/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2024 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.select;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.test.TestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class ForUpdateTest {

    @Test
    void testOracleForUpdate() throws JSQLParserException {
        String sqlStr = "SELECT e.employee_id, e.salary, e.commission_pct\n"
                + "   FROM employees e, departments d\n"
                + "   WHERE job_id = 'SA_REP'\n"
                + "   AND e.department_id = d.department_id\n"
                + "   AND location_id = 2500\n"
                + "   ORDER BY e.employee_id\n"
                + "   FOR UPDATE;\n";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);

        sqlStr = "SELECT e.employee_id, e.salary, e.commission_pct\n"
                + "   FROM employees e JOIN departments d\n"
                + "   USING (department_id)\n"
                + "   WHERE job_id = 'SA_REP'\n"
                + "   AND location_id = 2500\n"
                + "   ORDER BY e.employee_id\n"
                + "   FOR UPDATE OF e.salary;";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testMySqlIssue1995() throws JSQLParserException {
        String sqlStr = "select * from t_demo where a = 1 order by b asc limit 1 for update";

        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    void testForUpdateMultipleTables() throws JSQLParserException {
        String sqlStr =
                "select employee_id from (select employee_id+1 as employee_id from employees)"
                        + " for update of a, b.c, d skip locked";

        Statement stmt = TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        PlainSelect plainSelect = (PlainSelect) stmt;

        assertThat(plainSelect.getForMode()).isEqualTo(ForMode.UPDATE);
        assertThat(plainSelect.getForUpdateTables()).hasSize(3);
        assertThat(plainSelect.isSkipLocked()).isTrue();

        ForUpdateClause forUpdate = plainSelect.getForUpdate();
        assertThat(forUpdate).isNotNull();
        assertThat(forUpdate.isForUpdate()).isTrue();
        assertThat(forUpdate.getTables()).hasSize(3);
        assertThat(forUpdate.isSkipLocked()).isTrue();
    }

    @Test
    void testForUpdateOrderByAfter() throws JSQLParserException {
        String sqlStr =
                "select su.ttype, su.cid, su.s_id, sessiontimezone from sku su"
                        + " where (nvl(su.up, 'n') = 'n' and su.ttype = :b0)"
                        + " for update of su.up order by su.d";

        Statement stmt = TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        PlainSelect plainSelect = (PlainSelect) stmt;

        assertThat(plainSelect.getForMode()).isEqualTo(ForMode.UPDATE);
        assertThat(plainSelect.getForUpdateTables()).hasSize(1);
        assertThat(plainSelect.getOrderByElements()).hasSize(1);
        assertThat(plainSelect.isForUpdateBeforeOrderBy()).isTrue();
    }

    @Test
    void testForUpdateDetection() throws JSQLParserException {
        Statement stmt = CCJSqlParserUtil.parse("SELECT * FROM users FOR UPDATE");
        PlainSelect plainSelect = (PlainSelect) stmt;

        // ForMode is set for FOR UPDATE
        assertThat(plainSelect.getForMode()).isEqualTo(ForMode.UPDATE);

        // getForUpdate() returns a ForUpdateClause
        ForUpdateClause forUpdate = plainSelect.getForUpdate();
        assertThat(forUpdate).isNotNull();
        assertThat(forUpdate.isForUpdate()).isTrue();
        assertThat(forUpdate.isForShare()).isFalse();
        assertThat(forUpdate.getTables()).isNull();
    }

    @Test
    void testForShare() throws JSQLParserException {
        Statement stmt = CCJSqlParserUtil.parse("SELECT * FROM users FOR SHARE");
        PlainSelect plainSelect = (PlainSelect) stmt;

        assertThat(plainSelect.getForMode()).isEqualTo(ForMode.SHARE);

        ForUpdateClause forUpdate = plainSelect.getForUpdate();
        assertThat(forUpdate).isNotNull();
        assertThat(forUpdate.isForShare()).isTrue();
        assertThat(forUpdate.isForUpdate()).isFalse();
    }

    @Test
    void testForUpdateNowait() throws JSQLParserException {
        String sqlStr =
                "select employee_id from (select employee_id+1 as employee_id from employees)"
                        + " for update of employee_id nowait";
        Statement stmt = TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        PlainSelect plainSelect = (PlainSelect) stmt;

        assertThat(plainSelect.getForMode()).isEqualTo(ForMode.UPDATE);
        assertThat(plainSelect.isNoWait()).isTrue();

        ForUpdateClause forUpdate = plainSelect.getForUpdate();
        assertThat(forUpdate.isNoWait()).isTrue();
        assertThat(forUpdate.isSkipLocked()).isFalse();
    }

    @Test
    void testForUpdateWait() throws JSQLParserException {
        String sqlStr =
                "select employee_id from (select employee_id+1 as employee_id from employees)"
                        + " for update of employee_id wait 10";
        Statement stmt = TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        PlainSelect plainSelect = (PlainSelect) stmt;

        assertThat(plainSelect.getWait()).isNotNull();
        assertThat(plainSelect.getWait().getTimeout()).isEqualTo(10L);

        ForUpdateClause forUpdate = plainSelect.getForUpdate();
        assertThat(forUpdate.getWait()).isNotNull();
        assertThat(forUpdate.getWait().getTimeout()).isEqualTo(10L);
    }

    @Test
    void testPostgresMultipleLockingClausesIssue2926() throws JSQLParserException {
        String sqlStr = "SELECT * FROM t JOIN u ON u.t_id = t.id FOR UPDATE OF t FOR SHARE OF u";
        Statement stmt = TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        PlainSelect plainSelect = (PlainSelect) stmt;

        assertThat(plainSelect.getForMode()).isEqualTo(ForMode.UPDATE);
        assertThat(plainSelect.getForUpdateTables()).extracting(Table::getName)
                .containsExactly("t");

        assertThat(plainSelect.getAdditionalForUpdateClauses()).hasSize(1);
        ForUpdateClause second = plainSelect.getAdditionalForUpdateClauses().get(0);
        assertThat(second.isForShare()).isTrue();
        assertThat(second.getTables()).extracting(Table::getName).containsExactly("u");
    }

    @Test
    void testPostgresMultipleLockingClausesWithOptions() throws JSQLParserException {
        String sqlStr = "SELECT * FROM a, b, c, d"
                + " FOR NO KEY UPDATE OF a NOWAIT"
                + " FOR KEY SHARE OF b, c SKIP LOCKED"
                + " FOR SHARE"
                + " FOR UPDATE OF d NOWAIT";
        Statement stmt = TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, true);
        PlainSelect plainSelect = (PlainSelect) stmt;

        assertThat(plainSelect.getForMode()).isEqualTo(ForMode.NO_KEY_UPDATE);
        assertThat(plainSelect.isNoWait()).isTrue();

        List<ForUpdateClause> more = plainSelect.getAdditionalForUpdateClauses();
        assertThat(more).extracting(ForUpdateClause::getMode)
                .containsExactly(ForMode.KEY_SHARE, ForMode.SHARE, ForMode.UPDATE);
        assertThat(more.get(0).getTables()).extracting(Table::getName)
                .containsExactly("b", "c");
        assertThat(more.get(0).isSkipLocked()).isTrue();
        assertThat(more.get(1).getTables()).isNull();
        assertThat(more.get(2).isNoWait()).isTrue();
    }

    @Test
    void testSingleLockingClauseHasNoAdditionalClauses() throws JSQLParserException {
        PlainSelect plainSelect =
                (PlainSelect) CCJSqlParserUtil.parse("SELECT * FROM t FOR UPDATE OF t");
        assertThat(plainSelect.getAdditionalForUpdateClauses()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT * FROM t LOCK IN SHARE MODE",
            "SELECT * FROM t x LOCK IN SHARE MODE",
            "SELECT * FROM t WHERE id = 1 LOCK IN SHARE MODE",
            "SELECT * FROM t JOIN u ON u.t_id = t.id ORDER BY t.id LIMIT 1 LOCK IN SHARE MODE"})
    void testMySqlLockInShareMode(String sqlStr) throws JSQLParserException {
        TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr, false,
                parser -> parser.withDialect(Dialect.MYSQL));
        PlainSelect plainSelect =
                (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(sqlStr);

        assertThat(plainSelect.getForMode()).isEqualTo(ForMode.LOCK_IN_SHARE_MODE);
        assertThat(plainSelect.getForUpdate()).hasToString(" LOCK IN SHARE MODE");
        assertThat(((Table) plainSelect.getFromItem()).getName()).isEqualTo("t");
    }

    @ParameterizedTest
    @ValueSource(strings = {"WAIT 5", "NOWAIT", "SKIP LOCKED"})
    void testMariaDbLockInShareModeOptions(String option) throws JSQLParserException {
        PlainSelect plainSelect = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT * FROM t LOCK IN SHARE MODE " + option);

        assertThat(plainSelect.getForUpdate()).hasToString(" LOCK IN SHARE MODE " + option);
    }

    @Test
    void testLockRemainsAnAlias() throws JSQLParserException {
        PlainSelect plainSelect = (PlainSelect) TestUtils.assertSqlCanBeParsedAndDeparsed(
                "SELECT lock.id FROM t lock WHERE lock.id IN (1, 2)");

        assertThat(plainSelect.getFromItem().getAlias().getName()).isEqualTo("lock");
        assertThat(plainSelect.getForMode()).isNull();
    }
}

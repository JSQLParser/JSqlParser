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

import net.sf.jsqlparser.parser.feature.Feature;
import net.sf.jsqlparser.util.validation.ValidationTestAsserts;
import net.sf.jsqlparser.util.validation.feature.DatabaseType;
import net.sf.jsqlparser.util.validation.feature.FeaturesAllowed;
import net.sf.jsqlparser.util.validation.feature.PostgresqlVersion;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

public class InsertValidatorTest extends ValidationTestAsserts {

    @Test
    public void testValidationInsert() {
        String sql = "INSERT INTO tab1 (a, b) VALUES (5, 'val')";
        validateNoErrors(sql, 1, DatabaseType.values());
    }

    @Test
    public void testValidationInsertNotAllowed() {
        String sql = "INSERT INTO tab1 (a, b, c) VALUES (5, 'val', ?)";
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.SELECT.copy().add(FeaturesAllowed.JDBC),
                Feature.insertValues, Feature.insertFromSelect, Feature.values, Feature.insert);
    }

    @Test
    public void testValidationInsertSelect() {
        String sql = "INSERT INTO tab1 (a, b, c) SELECT col1, col2, ? FROM tab2 WHERE col3 = ?";
        validateNoErrors(sql, 1, DatabaseType.DATABASES);
    }

    @Test
    public void testInsertWithReturning() {
        for (String sql : Arrays.asList("INSERT INTO mytable (mycolumn) VALUES ('1') RETURNING id",
                "INSERT INTO mytable (mycolumn) VALUES ('1') RETURNING id AS a1, id2 AS a2")) {
            validateNoErrors(sql, 1, DatabaseType.POSTGRESQL, DatabaseType.MARIADB);
        }
    }

    @Test
    public void testInsertWithReturningAll() {
        String sql = "INSERT INTO mytable (mycolumn) VALUES ('1') RETURNING *";
        validateNoErrors(sql, 1, DatabaseType.POSTGRESQL);
    }

    @Test
    public void testDuplicateKey() {
        String sql =
                "INSERT INTO Users0 (UserId, Key, Value) VALUES (51311, 'T_211', 18) ON DUPLICATE KEY UPDATE Value = 18";
        validateNoErrors(sql, 1, DatabaseType.MARIADB, DatabaseType.MYSQL);
    }

    @Test
    public void testValidateConflictAssignmentsAndPredicate() {
        String sql = "INSERT INTO t (id, name) VALUES (1, 'A') ON CONFLICT (id) "
                + "DO UPDATE SET active = 1, name = LOWER(excluded.name) WHERE t.active = ?";
        validateNotAllowed(sql, 1, 1,
                FeaturesAllowed.INSERT.copy().add(Feature.values).remove(Feature.function),
                Feature.function, Feature.jdbcParameter);
        validateNoErrors(sql, 1, PostgresqlVersion.V14);
    }

    @Test
    public void testValidateConflictSubquery() {
        String sql = "INSERT INTO t (id) SELECT 1 ON CONFLICT ON CONSTRAINT t_pkey "
                + "DO UPDATE SET (a, b) = (SELECT x, y FROM s WHERE s.id = t.id FOR UPDATE)";
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.INSERT, Feature.selectForUpdate);
        validateNoErrors(sql, 1, PostgresqlVersion.V14);
    }

    @Test
    public void testValidateConflictWithoutTarget() {
        String prefix = "INSERT INTO t (id) VALUES (1) ON CONFLICT ";
        FeaturesAllowed allowed = FeaturesAllowed.INSERT.copy().add(Feature.values);
        validateNotAllowed(prefix + "DO UPDATE SET a = ?", 1, 1, allowed, Feature.jdbcParameter);
        validateNoErrors(prefix + "DO NOTHING", 1, allowed);
    }

    @Test
    public void testInsertSetInDeparsing() {
        String sql = "INSERT INTO mytable SET col1 = 12, col2 = name1 * name2;";
        validateNoErrors(sql, 1, DatabaseType.MARIADB, DatabaseType.MYSQL);
    }

    @Test
    public void testInsertMultiRowValue() {
        String sql = "INSERT INTO mytable (col1, col2) VALUES (a, b), (d, e)";
        validateNoErrors(sql, 1, DatabaseType.SQLSERVER);
    }

    @Test
    public void testValidateSelectOfInsert() {
        validateNotAllowed("INSERT INTO t SELECT pg_read_file('/etc/passwd')", 1, 1,
                FeaturesAllowed.INSERT.copy().remove(Feature.function), Feature.function);
        validateNotAllowed("INSERT INTO t SELECT a FROM s FOR UPDATE", 1, 1,
                FeaturesAllowed.INSERT, Feature.selectForUpdate);
    }

    @Test
    public void testValidateQueryOfOracleMultiInsertClause() {
        validateNotAllowed("INSERT ALL INTO t1 (SELECT pg_read_file('/etc/passwd')) "
                + "SELECT 1 FROM dual", 1, 1,
                FeaturesAllowed.INSERT.copy().remove(Feature.function), Feature.function);
        validateNotAllowed("INSERT ALL INTO t1 (SELECT a FROM s FOR UPDATE) SELECT 1 FROM dual", 1,
                1, FeaturesAllowed.INSERT, Feature.selectForUpdate);
    }

    @Test
    public void testValidateWithItemsOfInsert() {
        String sql = "WITH d AS (DELETE FROM s RETURNING a) INSERT INTO t SELECT a FROM d";
        validateNotAllowed(sql, 1, 1, FeaturesAllowed.INSERT, Feature.withItem, Feature.delete,
                Feature.deleteReturningExpressionList);
        validateNoErrors(sql, 1, PostgresqlVersion.V14);
    }

}

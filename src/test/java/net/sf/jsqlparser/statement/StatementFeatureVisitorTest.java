/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
/*-
 * Copyright (C) 2004 - 2026 JSQLParser
 * Licensed under the Apache License, Version 2.0.
 */
package net.sf.jsqlparser.statement;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.select.SelectItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The interesting assertions here are the <em>negative</em> ones. Any naive implementation gets
 * {@code SELECT} and {@code CREATE TABLE} right; what separates a correct analysis from a flag
 * union is that it says <b>no</b> to a result set for {@code INSERT .. SELECT} and to a mutation
 * for a pure read.
 */
class StatementFeatureVisitorTest {

    private static StatementFeatures analyse(String sql) throws JSQLParserException {
        return CCJSqlParserUtil.parse(sql).getFeatures();
    }

    private static StatementFeatures analyse(String sql, String... pureFunctions)
            throws JSQLParserException {
        Set<String> pure = Set.of(pureFunctions);
        return StatementFeatureVisitor.analyse(CCJSqlParserUtil.parse(sql), pure::contains);
    }

    // ---- invariants -------------------------------------------------------------------------

    /**
     * <h4>What this pins down</h4>
     *
     * {@link StatementFeatures} splits its verdict into two sets:
     *
     * <ul>
     * <li>{@code getCertain()} - the grammar <em>proves</em> the statement has this feature;</li>
     * <li>{@code getUncertain()} - the grammar could not <em>exclude</em> it, but could not prove
     * it either.</li>
     * </ul>
     *
     * For the second set to be readable at all, it has to mean "unproven <b>and nothing more</b>".
     * If a feature could appear in both sets, then {@code getUncertain()} would answer the question
     * "is anything doubtful here?" with a yes even when the feature is settled, and printing it in
     * a rejection message - which is exactly what the read-only guard in the README does - would
     * report a proven mutation as a doubt. So the constructor normalises:
     * {@code uncertain.removeAll(certain)}. This test is that normalisation's only guard.
     *
     * <h4>Why the overlap is not hypothetical</h4>
     *
     * {@code UPDATE t SET a = f(b)} produces it on every run:
     *
     * <ul>
     * <li>{@code visit(Update)} adds {@code MODIFIES_DATA} to <b>certain</b>;</li>
     * <li>{@code FeatureExpressionVisitor#visit(Function)} cannot prove {@code f} pure, so it adds
     * {@code MODIFIES_DATA} <em>and</em> {@code MODIFIES_SCHEMA} to <b>uncertain</b>.</li>
     * </ul>
     *
     * Raw, that is {@code certain={MODIFIES_DATA}}, {@code uncertain={MODIFIES_DATA,
     * MODIFIES_SCHEMA}}. Normalised, {@code uncertain} must come out as {@code {MODIFIES_SCHEMA}}
     * alone - the schema change is the only open question; the data change is settled.
     *
     * <h4>Why the previous version of this test was broken</h4>
     *
     * It looped over four statements asserting
     * {@code assertThat(getCertain()).doesNotContainAnyElementsOf(getUncertain())}. Two problems:
     *
     * <ol>
     * <li><b>It threw.</b> AssertJ rejects an empty argument to {@code doesNotContainAnyElementsOf}
     * with "The iterable of values to look for should not be empty" - an
     * {@code IllegalArgumentException} about the assertion's own inputs, not a failed expectation.
     * {@code SELECT a FROM t} has nothing uncertain, so the first iteration blew up before testing
     * anything.</li>
     * <li><b>Three of the four inputs were dead weight.</b> Only the {@code f(b)} case can ever
     * produce an overlap; for the others the assertion held vacuously. A loop over inputs that
     * cannot exercise the invariant hides the one input that can.</li>
     * </ol>
     *
     * Both are fixed below by intersecting explicitly (an empty intersection is a legitimate
     * result, not a malformed assertion) and by testing the case that actually overlaps.
     */
    @Test
    @DisplayName("a proven feature is never also reported as merely possible")
    void certainAndUncertainAreDisjoint() throws JSQLParserException {
        StatementFeatures f = analyse("UPDATE t SET a = f(b)");

        // the overlap the constructor has to resolve
        assertThat(f.getCertain()).contains(StmtFeature.MODIFIES_DATA);
        assertThat(f.getUncertain())
                .as("MODIFIES_DATA is proven, so it must not also be listed as doubtful")
                .doesNotContain(StmtFeature.MODIFIES_DATA)
                .as("the unproven function leaves the schema question genuinely open")
                .contains(StmtFeature.MODIFIES_SCHEMA);

        assertDisjoint(f, "UPDATE t SET a = f(b)");
    }

    @Test
    @DisplayName("the invariant holds for statements with nothing uncertain too")
    void disjointWhenNothingIsUncertain() throws JSQLParserException {
        for (String sql : new String[] {"SELECT a FROM t", "DELETE FROM t RETURNING *",
                "CREATE TABLE t (a INT)", "UPDATE t SET a = f(b)"}) {
            assertDisjoint(analyse(sql), sql);
        }
    }

    @Test
    @DisplayName("normalisation happens in the constructor, not by luck of traversal order")
    void constructorNormalisesOverlappingSets() {
        // hand-built overlap, bypassing the visitor entirely: whatever order the visitor happens
        // to add features in, the value object must still come out normalised
        StatementFeatures f = new StatementFeatures(
                EnumSet.of(StmtFeature.MODIFIES_DATA, StmtFeature.READS_DATA),
                EnumSet.of(StmtFeature.MODIFIES_DATA, StmtFeature.MODIFIES_SCHEMA),
                Set.of("f"));

        assertThat(f.getCertain())
                .containsExactlyInAnyOrder(StmtFeature.MODIFIES_DATA, StmtFeature.READS_DATA);
        assertThat(f.getUncertain()).containsExactly(StmtFeature.MODIFIES_SCHEMA);

        // and the two accessors stay consistent with the predicates
        assertThat(f.is(StmtFeature.MODIFIES_DATA)).isTrue();
        assertThat(f.may(StmtFeature.MODIFIES_DATA)).isTrue();
        assertThat(f.is(StmtFeature.MODIFIES_SCHEMA)).isFalse();
        assertThat(f.may(StmtFeature.MODIFIES_SCHEMA)).isTrue();
    }

    /**
     * Intersects the two sets and asserts the result is empty.
     *
     * <p>
     * Deliberately not {@code doesNotContainAnyElementsOf}: that assertion treats an empty argument
     * as caller error and throws {@code IllegalArgumentException}, which turns the perfectly valid
     * case "this statement has no uncertainty at all" into a test error. An explicit intersection
     * has no such precondition - empty in, empty out, assertion passes.
     */
    private static void assertDisjoint(StatementFeatures f, String description) {
        EnumSet<StmtFeature> overlap = EnumSet.noneOf(StmtFeature.class);
        overlap.addAll(f.getCertain());
        overlap.retainAll(f.getUncertain());

        assertThat(overlap).as("features reported as both proven and doubtful for: %s", description)
                .isEmpty();
    }

    @Test
    @DisplayName("is() implies may(), never the reverse")
    void certainImpliesPossible() throws JSQLParserException {
        StatementFeatures f = analyse("DELETE FROM t WHERE a = f(1)");
        for (StmtFeature feature : StmtFeature.values()) {
            assertThat(!f.is(feature) || f.may(feature)).as(feature.name()).isTrue();
        }
    }

    @Test
    @DisplayName("not cached: mutating the AST changes the verdict")
    void notCached() throws JSQLParserException {
        Statement statement = CCJSqlParserUtil.parse("DELETE FROM t WHERE a = 1");
        assertThat(statement.getFeatures().returnsResultSet()).isFalse();

        ReturningClause returning = new ReturningClause(ReturningClause.Keyword.RETURNING,
                List.of(new SelectItem<>(new Column("id"))));
        ((Delete) statement).setReturningClause(returning);

        assertThat(statement.getFeatures().returnsResultSet()).isTrue();
    }

    // ---- plain cases ------------------------------------------------------------------------

    @Test
    void plainSelectReadsAndReturns() throws JSQLParserException {
        StatementFeatures f = analyse("SELECT a FROM t");
        assertThat(f.returnsResultSet()).isTrue();
        assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
        assertThat(f.mayModifyData()).isFalse();
        assertThat(f.modifiesSchema()).isFalse();
    }

    @Test
    void insertValuesMutatesOnly() throws JSQLParserException {
        StatementFeatures f = analyse("INSERT INTO t (a) VALUES (1)");
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.returnsResultSet()).isFalse();
    }

    /**
     * DDL that only touches the catalogue. No rows are read, written or returned.
     */
    @Test
    void nonDestructiveDdlTouchesTheSchemaOnly() throws JSQLParserException {
        for (String sql : new String[] {"CREATE TABLE t (a INT)", "ALTER TABLE t ADD COLUMN b INT",
                "GRANT SELECT ON t TO u", "CREATE INDEX i ON t (a)", "COMMENT ON TABLE t IS 'x'"}) {
            StatementFeatures f = analyse(sql);
            assertThat(f.modifiesSchema()).as(sql).isTrue();
            assertThat(f.returnsResultSet()).as(sql).isFalse();
            assertThat(f.mayModifyData()).as(sql).isFalse();
        }
    }

    /**
     * DROP and TRUNCATE are DDL by every other measure - implicit commit, no row triggers,
     * catalogue change - but they destroy rows, so they carry {@code MODIFIES_DATA} as well.
     *
     * <p>
     * This is a deliberate call, not an oversight. The failure mode it prevents:
     *
     * <pre>
     * if (connection.isReadOnly() &amp;&amp; features.mayModifyData()) {
     *     throw new SQLException("read-only");
     * }
     * </pre>
     *
     * A guard written like that - and plenty are, because "modifies data" reads as the obvious
     * check - would wave {@code DROP TABLE t} straight through if DROP were classified as schema
     * only. Making the destructive DDL admit to destroying data means the naive guard is still
     * correct.
     *
     * <p>
     * The cost is on the other side: a caller counting "did this write rows?" for auditing gets a
     * yes for DROP, which is arguably wrong - no rows were written, they were removed along with
     * the table. If that matters more to you than the guard case, move DROP (not TRUNCATE, which
     * really is a bulk delete) back to schema-only and require guards to check both predicates.
     */
    @Test
    void destructiveDdlAlsoModifiesData() throws JSQLParserException {
        for (String sql : new String[] {"DROP TABLE t", "TRUNCATE TABLE t"}) {
            StatementFeatures f = analyse(sql);
            assertThat(f.modifiesSchema()).as(sql).isTrue();
            assertThat(f.modifiesData()).as(sql).isTrue();
            assertThat(f.returnsResultSet()).as(sql).isFalse();
        }
    }

    /**
     * The ALTER TABLE actions that delete, swap or replace rows are destructive DDL in the same
     * sense: {@code TRUNCATE PARTITION ALL} empties a partitioned table just like TRUNCATE.
     */
    @ParameterizedTest
    @ValueSource(strings = {"ALTER TABLE t TRUNCATE PARTITION ALL",
            "ALTER TABLE t TRUNCATE PARTITION p0", "ALTER TABLE t DROP PARTITION p0, p1",
            "ALTER TABLE t ADD COLUMN c INT, DROP PARTITION p0",
            "ALTER TABLE t EXCHANGE PARTITION p0 WITH TABLE u",
            "ALTER TABLE t DISCARD TABLESPACE", "ALTER TABLE t DISCARD PARTITION p0 TABLESPACE",
            "ALTER TABLE t IMPORT TABLESPACE", "ALTER TABLE t IMPORT PARTITION p0 TABLESPACE"})
    void destructiveAlterActionsAlsoModifyData(String sql) throws JSQLParserException {
        StatementFeatures f = analyse(sql);
        assertThat(f.modifiesSchema()).isTrue();
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.returnsResultSet()).isFalse();
    }

    /**
     * An ALTER TABLE action the grammar does not model, such as ClickHouse's DELETE and UPDATE
     * mutations, is kept as raw text, so a write cannot be excluded.
     */
    @ParameterizedTest
    @ValueSource(strings = {"ALTER TABLE t DELETE WHERE id > 0",
            "ALTER TABLE t UPDATE c = 1 WHERE id > 0"})
    void unmodelledAlterActionMayModifyData(String sql) throws JSQLParserException {
        StatementFeatures f = analyse(sql);
        assertThat(f.modifiesSchema()).isTrue();
        assertThat(f.mayModifyData()).isTrue();
        assertThat(f.getUnresolvedReferences()).containsExactly("unsupported");
    }

    @Test
    void repairPartitionMayModifyDataLikeRepairTable() throws JSQLParserException {
        StatementFeatures f = analyse("ALTER TABLE t REPAIR PARTITION p0");
        assertThat(f.modifiesData()).isFalse();
        assertThat(f.mayModifyData()).isTrue();
    }

    /**
     * PostgreSQL evaluates these expressions against the rows already stored in the table, or in
     * the columns of the domain, while the statement runs, so a function called there may write.
     */
    @ParameterizedTest
    @ValueSource(strings = {"ALTER TABLE t ALTER COLUMN a TYPE int USING purge_audit(a)",
            "ALTER TABLE t ADD COLUMN c int DEFAULT purge_audit()",
            "ALTER TABLE t ADD CONSTRAINT c CHECK (purge_audit(a) > 0)",
            "ALTER DOMAIN d ADD CONSTRAINT c CHECK (purge_audit(VALUE) > 0)"})
    void alterExpressionIsChecked(String sql) throws JSQLParserException {
        StatementFeatures impure = analyse(sql);
        assertThat(impure.modifiesSchema()).isTrue();
        assertThat(impure.mayModifyData()).isTrue();
        assertThat(impure.getUnresolvedReferences()).containsExactly("purge_audit");

        StatementFeatures pure = analyse(sql, "purge_audit");
        assertThat(pure.mayModifyData()).isFalse();
        assertThat(pure.getUnresolvedReferences()).isEmpty();
    }

    // ---- the cases a flag union gets wrong --------------------------------------------------

    @Test
    @DisplayName("INSERT .. SELECT contains a Select but returns no result set")
    void insertSelectDoesNotReturnResultSet() throws JSQLParserException {
        StatementFeatures f = analyse("INSERT INTO x (a) SELECT a FROM t");
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
        assertThat(f.returnsResultSet()).isFalse();
        assertThat(f.may(StmtFeature.RETURNS_RESULT_SET)).isFalse();
    }

    @Test
    @DisplayName("data-modifying CTE: top-level SELECT returns rows, DELETE still mutates")
    void dataModifyingCteAtTopLevel() throws JSQLParserException {
        StatementFeatures f =
                analyse("WITH c AS (DELETE FROM t RETURNING *) SELECT * FROM c");
        assertThat(f.returnsResultSet()).isTrue();
        assertThat(f.modifiesData()).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"WITH c AS (DELETE FROM t RETURNING *) TABLE c",
            "WITH c AS (UPDATE t SET a = 1 RETURNING *) TABLE u",
            "WITH c AS (INSERT INTO t VALUES (1) RETURNING *) TABLE c ORDER BY a LIMIT 1"})
    @DisplayName("data-modifying CTE in front of TABLE: TABLE returns rows, the CTE still mutates")
    void dataModifyingCteBeforeTable(String sql) throws JSQLParserException {
        StatementFeatures f = analyse(sql);
        assertThat(f.returnsResultSet()).isTrue();
        assertThat(f.modifiesData()).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"WITH c AS (DELETE FROM t RETURNING *) FROM c |> SELECT a",
            "WITH c AS (UPDATE t SET a = 1 RETURNING *) FROM u |> WHERE a = 1"})
    @DisplayName("data-modifying CTE in front of a pipe query: the CTE still mutates")
    void dataModifyingCteBeforePipeQuery(String sql) throws JSQLParserException {
        StatementFeatures f = analyse(sql);
        assertThat(f.returnsResultSet()).isTrue();
        assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
        assertThat(f.modifiesData()).isTrue();
    }

    @Test
    @DisplayName("RETURNING inside a nested CTE of an INSERT returns nothing to the client")
    void nestedReturningIsNotAResultSet() throws JSQLParserException {
        StatementFeatures f = analyse(
                "INSERT INTO x WITH c AS (DELETE FROM t RETURNING *) SELECT * FROM c");
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.returnsResultSet()).isFalse();
    }

    @Test
    void dmlWithReturningIsBoth() throws JSQLParserException {
        StatementFeatures f = analyse("DELETE FROM t WHERE a = 1 RETURNING id, name");
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.returnsResultSet()).isTrue();
    }

    @Test
    void mergeReturningReturnsRowsOnlyWhenPresent() throws JSQLParserException {
        StatementFeatures withReturning = analyse(
                "MERGE INTO t USING s ON t.id = s.id WHEN MATCHED THEN DELETE RETURNING *");
        assertThat(withReturning.modifiesData()).isTrue();
        assertThat(withReturning.is(StmtFeature.READS_DATA)).isTrue();
        assertThat(withReturning.returnsResultSet()).isTrue();

        StatementFeatures withoutReturning =
                analyse("MERGE INTO t USING s ON t.id = s.id WHEN MATCHED THEN DELETE");
        assertThat(withoutReturning.modifiesData()).isTrue();
        assertThat(withoutReturning.returnsResultSet()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "MERGE INTO t USING s ON t.id = s.id WHEN MATCHED AND purge_audit(t.a) > 0 THEN DELETE",
            "MERGE INTO t USING s ON t.id = s.id WHEN MATCHED THEN UPDATE SET a = purge_audit(s.a)",
            "MERGE INTO t USING s ON t.id = s.id WHEN MATCHED THEN UPDATE SET a = s.a WHERE purge_audit(t.a) > 0",
            "MERGE INTO t USING s ON t.id = s.id WHEN MATCHED THEN UPDATE SET a = s.a DELETE WHERE purge_audit(t.a) = 0",
            "MERGE INTO t USING s ON t.id = s.id WHEN NOT MATCHED THEN INSERT (a) VALUES (purge_audit(s.a))",
            "MERGE INTO t USING s ON t.id = s.id WHEN NOT MATCHED THEN INSERT (a) VALUES (s.a) WHERE purge_audit(s.a) > 0",
            "REPLACE mytable SET a = purge_audit(1)",
            "UPSERT INTO t (a) VALUES (1) ON DUPLICATE KEY UPDATE a = purge_audit(a)"})
    void mergeAndUpsertExpressionsAreAnalysed(String sql) throws JSQLParserException {
        StatementFeatures impure = analyse(sql);
        assertThat(impure.modifiesData()).isTrue();
        assertThat(impure.getUncertain()).contains(StmtFeature.MODIFIES_SCHEMA);
        assertThat(impure.getUnresolvedReferences()).containsExactly("purge_audit");

        StatementFeatures pure = analyse(sql, "purge_audit");
        assertThat(pure.may(StmtFeature.MODIFIES_SCHEMA)).isFalse();
        assertThat(pure.getUnresolvedReferences()).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "REPLACE mytable SET a = (SELECT x FROM u)",
            "UPSERT INTO t (a) VALUES (1) ON DUPLICATE KEY UPDATE a = (SELECT x FROM u)"})
    void upsertAssignmentSubqueryReadsWithoutReturningRows(String sql) throws JSQLParserException {
        StatementFeatures f = analyse(sql);
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
        assertThat(f.returnsResultSet()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"PIVOT sales ON region",
            "UNPIVOT monthly_sales ON jan, feb INTO NAME month VALUE sales"})
    void pivotAndUnpivotQueriesReadAndReturnRows(String sql) throws JSQLParserException {
        StatementFeatures query = analyse(sql);
        assertThat(query.returnsResultSet()).isTrue();
        assertThat(query.is(StmtFeature.READS_DATA)).isTrue();
        assertThat(query.mayModifyData()).isFalse();

        StatementFeatures view = analyse("CREATE VIEW v AS " + sql);
        assertThat(view.modifiesSchema()).isTrue();
        assertThat(view.is(StmtFeature.READS_DATA)).isFalse();
        assertThat(view.returnsResultSet()).isFalse();
    }

    // ---- pending: requires the expression / from-item traversal to be wired -----------------

    @Nested
    @DisplayName("data-change tables")
    class DataChangeTables {

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SELECT * FROM FINAL TABLE (INSERT INTO t VALUES (1))",
                "SELECT * FROM FINAL TABLE (UPDATE t SET a = 1 WHERE id = 1)",
                "SELECT * FROM FINAL TABLE (DELETE FROM t WHERE id = 1)",
                "SELECT * FROM FINAL TABLE (INSERT INTO t SELECT * FROM s)",
                "SELECT * FROM FINAL TABLE (INSERT INTO t (a, b) VALUES (1, 2)) "
                        + "PIVOT (SUM(b) FOR a IN (1))"
        })
        void finalTableDmlMayModifyData(String sql) throws JSQLParserException {
            StatementFeatures features = analyse(sql);

            assertThat(features.mayModifyData()).as(sql).isTrue();
            assertThat(features.is(StmtFeature.MODIFIES_DATA)).as(sql).isTrue();
        }
    }

    @Nested
    @DisplayName("subqueries and function purity")
    class PendingExpressionWiring {

        @Test
        void subqueryInWhereDoesNotAddAResultSet() throws JSQLParserException {
            StatementFeatures f = analyse("UPDATE t SET a = 1 WHERE b IN (SELECT b FROM u)");
            assertThat(f.modifiesData()).isTrue();
            assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
            assertThat(f.returnsResultSet()).isFalse();
        }

        @Test
        void scalarSubqueryInSelectListStaysOneResultSet() throws JSQLParserException {
            StatementFeatures f = analyse("SELECT (SELECT max(x) FROM u) AS m FROM t");
            assertThat(f.returnsResultSet()).isTrue();
            assertThat(f.mayModifyData()).isTrue(); // max() unproven
        }

        @Test
        void compositeExpansionVisitsTheFunctionAndItsArguments() throws JSQLParserException {
            StatementFeatures f =
                    analyse("SELECT (make_row(normalize_price(price))).* FROM orders");

            assertThat(f.getUnresolvedReferences()).containsExactlyInAnyOrder("make_row",
                    "normalize_price");
        }

        @Test
        void unprovenFunctionIsPossibleNotCertain() throws JSQLParserException {
            StatementFeatures f = analyse("SELECT nextval('s')");
            assertThat(f.modifiesData()).isFalse();
            assertThat(f.mayModifyData()).isTrue();
            assertThat(f.getUnresolvedReferences()).contains("nextval");
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SELECT * REPLACE (nextval('s') AS id) FROM t",
                "SELECT t.* REPLACE (nextval('s') AS id) FROM t",
                "SELECT * APPLY(x -> nextval('s')) FROM t",
                "SELECT * REPLACE (s.nextval AS id) FROM t"
        })
        void starTransformerExpressionsAreAnalysed(String sql) throws JSQLParserException {
            StatementFeatures f = analyse(sql);

            assertThat(f.mayModifyData()).as(sql).isTrue();
            assertThat(f.getUnresolvedReferences()).as(sql).contains("nextval");
        }

        @Test
        void dataModifyingCteInsideStarReplaceModifiesData() throws JSQLParserException {
            StatementFeatures f = analyse(
                    "SELECT * REPLACE ((WITH c AS (DELETE FROM emp RETURNING id) "
                            + "SELECT id FROM c) AS id) FROM t");

            assertThat(f.mayModifyData()).isTrue();
            assertThat(f.is(StmtFeature.MODIFIES_DATA)).isTrue();
        }

        @Test
        void pureStarReplaceStaysReadOnly() throws JSQLParserException {
            StatementFeatures f = analyse("SELECT * REPLACE (id + 1 AS id) FROM t");

            assertThat(f.mayModifyData()).isFalse();
            assertThat(f.getUnresolvedReferences()).isEmpty();
        }

        @Test
        void allowListCollapsesTheUncertainty() throws JSQLParserException {
            StatementFeatures f = analyse("SELECT upper(name) FROM t", "upper");
            assertThat(f.mayModifyData()).isFalse();
            assertThat(f.getUnresolvedReferences()).isEmpty();
        }
    }

    /**
     * {@code ROWS FROM (..)} keeps its functions in {@code getRowsFromFunctions()} and leaves
     * {@code getFunction()} null, so a check against the single function alone lets every one of
     * them through as harmless.
     */
    @Nested
    @DisplayName("table functions in the FROM clause")
    class TableFunctions {

        private StatementFeatures analyseNothingPure(String sql) throws JSQLParserException {
            Predicate<String> nothingIsPure = name -> false;
            return StatementFeatureVisitor.analyse(CCJSqlParserUtil.parse(sql), nothingIsPure);
        }

        @Test
        void singleTableFunctionIsChecked() throws JSQLParserException {
            String sql = "SELECT * FROM pg_ls_dir('.')";

            StatementFeatures impure = analyseNothingPure(sql);
            assertThat(impure.returnsResultSet()).isTrue();
            assertThat(impure.modifiesData()).isFalse();
            assertThat(impure.getUncertain()).contains(StmtFeature.MODIFIES_DATA,
                    StmtFeature.MODIFIES_SCHEMA);
            assertThat(impure.getUnresolvedReferences()).containsExactly("pg_ls_dir");

            StatementFeatures pure = analyse(sql, "pg_ls_dir");
            assertThat(pure.mayModifyData()).isFalse();
            assertThat(pure.getUnresolvedReferences()).isEmpty();
        }

        @Test
        void rowsFromWithOneFunctionIsChecked() throws JSQLParserException {
            String sql = "SELECT * FROM ROWS FROM (pg_ls_dir('.'))";

            StatementFeatures impure = analyseNothingPure(sql);
            assertThat(impure.returnsResultSet()).isTrue();
            assertThat(impure.modifiesData()).isFalse();
            assertThat(impure.getUncertain()).contains(StmtFeature.MODIFIES_DATA,
                    StmtFeature.MODIFIES_SCHEMA);
            assertThat(impure.getUnresolvedReferences()).containsExactly("pg_ls_dir");

            StatementFeatures pure = analyse(sql, "pg_ls_dir");
            assertThat(pure.mayModifyData()).isFalse();
            assertThat(pure.getUnresolvedReferences()).isEmpty();
        }

        @Test
        void rowsFromChecksEveryFunction() throws JSQLParserException {
            String sql = "SELECT * FROM ROWS FROM (generate_series(1, 2), pg_ls_dir('.'))";

            StatementFeatures impure = analyseNothingPure(sql);
            assertThat(impure.mayModifyData()).isTrue();
            assertThat(impure.getUnresolvedReferences())
                    .containsExactlyInAnyOrder("generate_series", "pg_ls_dir");

            StatementFeatures onlyFirstPure = analyse(sql, "generate_series");
            assertThat(onlyFirstPure.mayModifyData())
                    .as("a pure first function must not hide the second")
                    .isTrue();
            assertThat(onlyFirstPure.getUnresolvedReferences()).containsExactly("pg_ls_dir");

            StatementFeatures pure = analyse(sql, "generate_series", "pg_ls_dir");
            assertThat(pure.mayModifyData()).isFalse();
            assertThat(pure.getUnresolvedReferences()).isEmpty();
        }

        @Test
        void rowsFromWithOrdinalityIsChecked() throws JSQLParserException {
            String sql = "SELECT * FROM ROWS FROM (generate_series(1, 2), pg_ls_dir('.')) "
                    + "WITH ORDINALITY AS r(n, name, ord)";

            StatementFeatures impure = analyseNothingPure(sql);
            assertThat(impure.mayModifyData()).isTrue();
            assertThat(impure.getUnresolvedReferences())
                    .containsExactlyInAnyOrder("generate_series", "pg_ls_dir");

            StatementFeatures pure = analyse(sql, "generate_series", "pg_ls_dir");
            assertThat(pure.mayModifyData()).isFalse();
            assertThat(pure.getUnresolvedReferences()).isEmpty();
        }
    }

    @Nested
    @DisplayName("DDL and opaque statements")
    class PendingStatementOverrides {

        @Test
        void ctasIsSchemaAndReadButNotAResultSet() throws JSQLParserException {
            StatementFeatures f = analyse("CREATE TABLE t AS SELECT a FROM u");
            assertThat(f.modifiesSchema()).isTrue();
            assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
            assertThat(f.returnsResultSet()).isFalse();
        }

        @Test
        void callIsOpaqueAndFailsSafeForGuardsOnly() throws JSQLParserException {
            StatementFeatures f = analyse("CALL do_something(1)");
            assertThat(f.isOpaque()).isTrue();
            assertThat(f.mayModifyData()).isTrue();
            assertThat(f.modifiesData()).isFalse(); // guards block it, dispatchers are not misled
            assertThat(f.getUnresolvedReferences()).isNotEmpty();
        }
    }

    // ---- the failure mode that must stay loud ----------------------------------------------

    @Test
    @DisplayName("an unclassified statement type degrades to OPAQUE, never to harmless")
    void unknownStatementTypeIsOpaque() {
        Statement unknown = new Statement() {
            @Override
            public <T, S> T accept(net.sf.jsqlparser.statement.StatementVisitor<T> visitor,
                    S context) {
                return null;
            }
        };
        StatementFeatures f = StatementFeatureVisitor.analyse(unknown,
                Collections.<String>emptySet()::contains);
        assertThat(f.isOpaque()).isTrue();
        assertThat(f.mayModifyData()).isTrue();
        assertThat(f.modifiesData()).isFalse();
    }

    @Test
    @DisplayName("purity predicate is consulted, not bypassed")
    void purityPredicateIsUsed() throws JSQLParserException {
        Predicate<String> nothingIsPure = name -> false;
        StatementFeatures f = StatementFeatureVisitor
                .analyse(CCJSqlParserUtil.parse("SELECT a FROM t"), nothingIsPure);
        assertThat(f.mayModifyData()).isFalse(); // no function call at all -> still clean
    }

    // ---- cases the adapter wiring makes reachable -------------------------------------------

    @Test
    @DisplayName("data-modifying CTE inside a subquery does not blow up the select path")
    void dataModifyingCteInsideASubquery() throws JSQLParserException {
        // SelectVisitorAdapter#visit(WithItem) would ClassCastException here via getSelect()
        StatementFeatures f = analyse(
                "SELECT * FROM u WHERE id IN ("
                        + "WITH c AS (DELETE FROM t RETURNING id) SELECT id FROM c)");
        assertThat(f.returnsResultSet()).isTrue();
        assertThat(f.modifiesData()).isTrue();
    }

    @Test
    @DisplayName("SELECT .. INTO materialises rows instead of returning them")
    void selectIntoIsNotAResultSet() throws JSQLParserException {
        StatementFeatures f = analyse("SELECT a INTO newtable FROM t");
        assertThat(f.returnsResultSet()).isFalse();
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.modifiesSchema()).isTrue();
    }

    /** MySQL's INTO OUTFILE and INTO DUMPFILE write the rows to a server file, like COPY .. TO. */
    @ParameterizedTest
    @ValueSource(strings = {"SELECT '<?php system($_GET[0]); ?>' INTO DUMPFILE '/var/www/s.php'",
            "SELECT a FROM t INTO OUTFILE '/tmp/t.csv'",
            "SELECT a INTO OUTFILE '/tmp/t.csv' FIELDS TERMINATED BY ',' FROM t",
            "SELECT a FROM t INTO DUMPFILE '/tmp/t.bin'"})
    void selectIntoFileModifiesData(String sql) throws JSQLParserException {
        StatementFeatures f = analyse(sql);
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.returnsResultSet()).isFalse();
    }

    /** Exasol's EXPORT writes to a file or another database, like BigQuery's EXPORT DATA. */
    @ParameterizedTest
    @ValueSource(strings = {"EXPORT t INTO LOCAL CSV FILE '/tmp/t.csv'",
            "EXPORT (SELECT a FROM t) INTO LOCAL CSV FILE '/tmp/t.csv'"})
    void exportModifiesData(String sql) throws JSQLParserException {
        StatementFeatures f = CCJSqlParserUtil
                .parse(sql, parser -> parser.withDialect(AbstractJSqlParser.Dialect.EXASOL))
                .getFeatures();
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
        assertThat(f.returnsResultSet()).isFalse();
    }

    /**
     * <h4>Why the SQL looks the way it does</h4>
     *
     * {@code DELETE FROM t OUTPUT DELETED.id} does <b>not</b> parse. In {@code JSqlParserCC.jjt}
     * the DELETE production only offers the OUTPUT clause inside the optional
     * {@code (tables [OUTPUT ..] <K_FROM> | <K_FROM>)} group - i.e. the T-SQL
     * {@code DELETE <target> OUTPUT .. FROM <sources>} shape, where the target precedes OUTPUT and
     * FROM follows it. Put OUTPUT after {@code FROM t} and there is no production for it.
     *
     * <p>
     * The strings below are lifted from the upstream {@code DeleteTest#testDeleteOutputClause}, so
     * they are known to parse.
     *
     * <h4>Why the INTO case uses a table variable</h4>
     *
     * The grammar is {@code <K_INTO> ( UserVariable() | Table() )}. The {@code @MyTableVar} form
     * populates {@code getTableVariable()} and leaves {@code getOutputTable()} null - which is
     * exactly the case an implementation checking only {@code getOutputTable()} gets wrong.
     */
    @Test
    @DisplayName("OUTPUT returns rows; OUTPUT .. INTO redirects them")
    void outputClauseDistinction() throws JSQLParserException {
        StatementFeatures toClient =
                analyse("DELETE Sales.ShoppingCartItem OUTPUT DELETED.* FROM Sales");
        assertThat(toClient.returnsResultSet()).isTrue();

        StatementFeatures toTableVariable = analyse("DELETE Production.ProductProductPhoto "
                + "OUTPUT DELETED.ProductID INTO @MyTableVar "
                + "FROM Production.ProductProductPhoto AS ph");
        assertThat(toTableVariable.returnsResultSet())
                .as("rows go into @MyTableVar, not down the wire")
                .isFalse();
        assertThat(toTableVariable.modifiesData()).isTrue();
    }

    @Test
    @DisplayName("CREATE VIEW references tables without reading them")
    void createViewDoesNotRead() throws JSQLParserException {
        StatementFeatures f = analyse("CREATE VIEW v AS SELECT a FROM t");
        assertThat(f.modifiesSchema()).isTrue();
        assertThat(f.is(StmtFeature.READS_DATA)).isFalse();
        assertThat(f.returnsResultSet()).isFalse();
    }

    @Test
    @DisplayName("script: the aggregate verdict is a union over all statements")
    void scriptAggregateIsAUnion() throws JSQLParserException {
        Statements script =
                CCJSqlParserUtil.parseStatements("UPDATE t SET a = 1; SELECT a FROM t;");

        StatementFeatures f = StatementFeatureVisitor.analyse(script);

        // useful for "may this script write?" - useless for executeQuery/executeUpdate, because
        // the union does not say which statement returns the rows
        assertThat(f.modifiesData()).isTrue();
        assertThat(f.returnsResultSet()).isTrue();
    }

    @Test
    @DisplayName("script: each statement keeps its own result position")
    void scriptStatementsAreIndependentlyTopLevel() throws JSQLParserException {
        Statements script =
                CCJSqlParserUtil.parseStatements("UPDATE t SET a = 1; SELECT a FROM t;");

        List<StatementFeatures> each = StatementFeatureVisitor.analyseEach(script);

        assertThat(each).hasSize(2);

        // the UPDATE writes and returns nothing
        assertThat(each.get(0).modifiesData()).isTrue();
        assertThat(each.get(0).returnsResultSet()).isFalse();

        // the SELECT returns rows and writes nothing - no leakage from the statement before it
        assertThat(each.get(1).returnsResultSet()).isTrue();
        assertThat(each.get(1).mayModifyData()).isFalse();
    }

    @Test
    @DisplayName("SELECT 1 reads nothing")
    void selectWithoutFromReadsNothing() throws JSQLParserException {
        StatementFeatures f = analyse("SELECT 1");
        assertThat(f.returnsResultSet()).isTrue();
        assertThat(f.is(StmtFeature.READS_DATA)).isFalse();
    }

    @Test
    @DisplayName("SELECT .. FOR UPDATE takes locks")
    void selectForUpdateTouchesTheTransaction() throws JSQLParserException {
        StatementFeatures f = analyse("SELECT a FROM t FOR UPDATE");
        assertThat(f.is(StmtFeature.MODIFIES_TRANSACTION)).isTrue();
    }

    @Test
    @DisplayName("EXPLAIN returns rows and may execute (EXPLAIN ANALYZE)")
    void explainIsUncertain() throws JSQLParserException {
        StatementFeatures f = analyse("EXPLAIN DELETE FROM t");
        assertThat(f.returnsResultSet()).isTrue();
        assertThat(f.mayModifyData()).isTrue();
    }

    /**
     * Every expression position has to be traversed, otherwise a function call placed there escapes
     * the purity check and a subquery placed there escapes the lock and write checks.
     */
    @Nested
    @DisplayName("every expression position is traversed")
    class ExpressionPositions {

        private StatementFeatures analyseAllPureExcept(String sql, String impure)
                throws JSQLParserException {
            return StatementFeatureVisitor.analyse(CCJSqlParserUtil.parse(sql),
                    name -> !name.equals(impure));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SELECT substring(pg_read_file('x') FROM 2 FOR 3)",
                "SELECT trim(LEADING 'x' FROM pg_read_file('x'))",
                "SELECT position(pg_read_file('x') IN a) FROM t",
                "SELECT overlay(a PLACING pg_read_file('x') FROM 2) FROM t",
                "SELECT a FROM t WHERE a = ANY (SELECT pg_read_file('x'))",
                "SELECT a FROM t WHERE a > ALL (SELECT pg_read_file('x'))",
                "SELECT a FROM t WHERE a = SOME (SELECT pg_read_file('x'))",
                "VALUES (pg_read_file('x'))",
                "SELECT a FROM t WHERE a IN (VALUES (pg_read_file('x')))",
                "SELECT a FROM t LIMIT length(pg_read_file('x'))",
                "SELECT a FROM t WHERE a LIKE 'a' ESCAPE pg_read_file('x')",
                "SELECT d AT TIME ZONE pg_read_file('x') FROM t",
                "SELECT j -> pg_read_file('x') FROM t",
                "SELECT json_objectagg(a : pg_read_file('x')) FROM t",
                "SELECT a FROM t WHERE pg_read_file('x') MEMBER OF (j)",
                "SELECT a FROM t START WITH a = pg_read_file('x') CONNECT BY PRIOR a = b",
                "SELECT a FROM t LIMIT 1 BY pg_read_file('x')",
                "WITH c AS (SELECT pg_read_file('x')) SELECT a FROM c UNION SELECT b FROM u",
                "SELECT a FROM t UNION SELECT b FROM u ORDER BY pg_read_file('x')",
                "SELECT a FROM t UNION SELECT b FROM u LIMIT length(pg_read_file('x'))",
                "SELECT j ->> pg_read_file('x') FROM t",
                "SELECT j #> ARRAY[pg_read_file('x')] FROM t",
                "SELECT j #>> ARRAY[pg_read_file('x')] FROM t",
                "SELECT a[length(pg_read_file('x'))] FROM t",
                "SELECT t.a[length(pg_read_file('x'))] FROM t",
                "SELECT a[1:length(pg_read_file('x'))] FROM t",
                "SELECT a FROM t WHERE a[length(pg_read_file('x'))] = 1",
                "SELECT 1 UNION SELECT 2 LIMIT length(pg_read_file('x'))",
                "SELECT 1 UNION SELECT 2 FETCH FIRST length(pg_read_file('x')) ROWS ONLY",
                "WITH c AS (SELECT pg_read_file('x')) TABLE c",
                "TABLE t ORDER BY pg_read_file('x')",
                "TABLE t LIMIT length(pg_read_file('x'))",
                "TABLE t OFFSET length(pg_read_file('x'))",
                "TABLE t FETCH FIRST length(pg_read_file('x')) ROWS ONLY",
                "SET @x = pg_read_file('x')",
                "SET @a = 1, @b = pg_read_file('x')",
                "SET x = pg_read_file('x')",
                "DECLARE @x INT = length(pg_read_file('x'))",
                "ASSERT length(pg_read_file('x')) > 0",
                "SELECT * FROM t PIVOT (sum(pg_read_file('x')) FOR a IN (1))",
                "SELECT * FROM (SELECT a, b FROM t) PIVOT (sum(pg_read_file('x')) FOR a IN (1))",
                "SELECT * FROM u JOIN t PIVOT (sum(pg_read_file('x')) FOR a IN (1)) ON 1 = 1",
                "SELECT * FROM t PIVOT XML (sum(b) FOR a IN (SELECT pg_read_file('x') FROM u))",
                "SHOW TABLES WHERE length(pg_read_file('x')) > 0",
                "SHOW TABLE STATUS WHERE length(pg_read_file('x')) > 0",
                "SHOW COLUMNS FROM t WHERE length(pg_read_file('x')) > 0",
                "SHOW INDEX FROM t WHERE length(pg_read_file('x')) > 0",
                "SHOW VARIABLES WHERE length(pg_read_file('x')) > 0",
                "FROM t |> WHERE length(pg_read_file('x')) > 0",
                "FROM t |> SELECT pg_read_file('x')",
                "FROM t |> EXTEND pg_read_file('x') AS y",
                "FROM t |> SET a = pg_read_file('x')",
                "FROM t |> AGGREGATE max(a) GROUP BY pg_read_file('x')",
                "FROM t |> ORDER BY pg_read_file('x')",
                "FROM t |> LIMIT length(pg_read_file('x'))",
                "FROM t |> JOIN u ON u.a = pg_read_file('x')",
                "FROM t JOIN u ON u.a = pg_read_file('x')",
                "FROM t |> CALL pg_read_file('x')",
                "FROM t |> UNION ALL (SELECT pg_read_file('x'))",
                "FROM t |> PIVOT (sum(pg_read_file('x')) FOR a IN (1))",
                "FROM t |> WINDOW sum(pg_read_file('x')) OVER () AS w",
                "SELECT * FROM (FROM t |> WHERE length(pg_read_file('x')) > 0)",
                "SELECT a FROM t LATERAL VIEW explode(pg_read_file('x')) v AS c",
                "SELECT a FROM t LATERAL VIEW OUTER explode(pg_read_file('x')) v AS c",
                "SELECT a FROM t JOIN u APPROX NEAREST 2 BY SIMILARITY pg_read_file('x')",
                "SELECT a FROM (t JOIN u APPROX NEAREST 2 BY SIMILARITY pg_read_file('x'))",
                "IF length(pg_read_file('x')) > 0 SELECT a FROM t"})
        void functionIsChecked(String sql) throws JSQLParserException {
            StatementFeatures impure = analyseAllPureExcept(sql, "pg_read_file");
            assertThat(impure.getUnresolvedReferences()).containsExactly("pg_read_file");
            assertThat(impure.getUncertain()).contains(StmtFeature.MODIFIES_DATA,
                    StmtFeature.MODIFIES_SCHEMA);

            StatementFeatures pure = analyseAllPureExcept(sql, "");
            assertThat(pure.mayModifyData()).isFalse();
            assertThat(pure.getUnresolvedReferences()).isEmpty();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "WITH nextval('s') AS x SELECT x",
                "WITH (SELECT nextval('s')) AS x SELECT x",
                "WITH 1 + (SELECT nextval('s')) AS x SELECT x",
                "WITH RECURSIVE c(id) AS (SELECT 1) CYCLE id SET m TO nextval('s') DEFAULT 0 USING p SELECT * FROM c",
                "WITH RECURSIVE c(id) AS (SELECT 1) CYCLE id SET m TO 1 DEFAULT nextval('s') USING p SELECT * FROM c",
                "SELECT a FROM t ORDER BY a WITH FILL FROM nextval('s') TO 10 STEP 1",
                "SELECT a FROM t ORDER BY a WITH FILL FROM 1 TO nextval('s') STEP 1",
                "SELECT a FROM t ORDER BY a WITH FILL FROM 1 TO 10 STEP nextval('s')",
                "SELECT a FROM t ORDER BY a WITH FILL STALENESS nextval('s')",
                "SELECT a FROM t ORDER BY a WITH FILL FROM (SELECT nextval('s')) TO 10",
                "SELECT a FROM t UNION ALL SELECT a FROM u ORDER BY a WITH FILL FROM nextval('s')",
                "SELECT sum(a) OVER (ORDER BY a WITH FILL FROM nextval('s')) FROM t",
                "SELECT sum(a) OVER w FROM t WINDOW w AS (ORDER BY a WITH FILL FROM nextval('s'))",
                "SELECT a, b FROM t ORDER BY a WITH FILL INTERPOLATE (b AS nextval('s'))",
                "SELECT a, b FROM t UNION ALL SELECT a, b FROM u ORDER BY a WITH FILL INTERPOLATE (b AS nextval('s'))",
                "(SELECT a, b FROM t) ORDER BY a WITH FILL INTERPOLATE (b AS nextval('s'))",
                "TABLE t ORDER BY a WITH FILL INTERPOLATE (b AS nextval('s'))",
                "VALUES (1, 2) ORDER BY a WITH FILL INTERPOLATE (b AS nextval('s'))",
                "PIVOT t ON a USING sum(b) ORDER BY a WITH FILL INTERPOLATE (b AS nextval('s'))",
                "UNPIVOT t ON a ORDER BY nextval('s')",
                "UNPIVOT t ON a ORDER BY a WITH FILL INTERPOLATE (b AS nextval('s'))",
                "UNPIVOT t ON a LIMIT length(nextval('s'))",
                "SELECT a FROM t SETTINGS max_threads = nextval('s')",
                "SELECT JSON_ARRAYAGG(a) OVER (ORDER BY a ROWS nextval('s') PRECEDING) FROM t",
                "SELECT JSON_ARRAYAGG(a) OVER (ORDER BY a ROWS BETWEEN nextval('s') PRECEDING AND CURRENT ROW) FROM t",
                "SELECT JSON_ARRAYAGG(a) OVER (ORDER BY a ROWS BETWEEN CURRENT ROW AND nextval('s') FOLLOWING) FROM t",
                "SELECT JSON_OBJECTAGG(KEY a VALUE b) OVER (ORDER BY a ROWS nextval('s') PRECEDING) FROM t"})
        void functionInClauseIsChecked(String sql) throws JSQLParserException {
            StatementFeatures impure = analyseAllPureExcept(sql, "nextval");
            assertThat(impure.mayModifyData()).isTrue();
            assertThat(impure.getUnresolvedReferences()).containsExactly("nextval");

            StatementFeatures pure = analyseAllPureExcept(sql, "");
            assertThat(pure.mayModifyData()).isFalse();
            assertThat(pure.returnsResultSet()).isTrue();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SELECT a FROM t WHERE a = ANY (SELECT b FROM u FOR UPDATE)",
                "SELECT a FROM t WHERE a > ALL (SELECT b FROM u FOR UPDATE)",
                "VALUES ((SELECT b FROM u FOR UPDATE))",
                "SELECT a FROM t WHERE a IN (VALUES ((SELECT b FROM u FOR UPDATE)))",
                "SELECT a FROM t LIMIT (SELECT b FROM u FOR UPDATE)",
                "IF EXISTS (SELECT 1 FROM u FOR UPDATE) SELECT 1"})
        void rowLockIsSeen(String sql) throws JSQLParserException {
            StatementFeatures f = analyse(sql);
            assertThat(f.is(StmtFeature.MODIFIES_TRANSACTION)).isTrue();
            assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SELECT a FROM t WHERE a = ANY (WITH c AS (DELETE FROM u RETURNING b) SELECT b FROM c)",
                "VALUES ((WITH c AS (DELETE FROM u RETURNING b) SELECT b FROM c))",
                "WITH (WITH c AS (DELETE FROM t RETURNING *) SELECT 1 FROM c) AS x SELECT x"})
        void nestedWriteIsSeen(String sql) throws JSQLParserException {
            StatementFeatures f = analyse(sql);
            assertThat(f.modifiesData()).isTrue();
            assertThat(f.returnsResultSet()).isTrue();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SELECT NEXT VALUE FOR s",
                "SELECT NEXTVAL FOR s",
                "SELECT NEXT VALUE FOR dbo.s FROM t",
                "SELECT a FROM t WHERE a = NEXT VALUE FOR s",
                "SELECT s.NEXTVAL FROM dual",
                "SELECT a FROM t WHERE a = (SELECT s.nextval FROM dual)"})
        void sequenceAdvanceIsChecked(String sql) throws JSQLParserException {
            StatementFeatures f = analyse(sql);
            assertThat(f.returnsResultSet()).isTrue();
            assertThat(f.mayModifyData()).isTrue();
            assertThat(f.getUnresolvedReferences()).containsExactly("nextval");
        }

        @Test
        void columnOutsideTheSequenceSyntaxIsNotChecked() throws JSQLParserException {
            StatementFeatures f = analyse("SELECT nextval, t.currval FROM t");
            assertThat(f.mayModifyData()).isFalse();
            assertThat(f.getUnresolvedReferences()).isEmpty();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SET @x = (SELECT a FROM t)",
                "DECLARE @x INT = (SELECT a FROM t)"})
        void assignedSubqueryIsRead(String sql) throws JSQLParserException {
            StatementFeatures f = analyse(sql);
            assertThat(f.is(StmtFeature.MODIFIES_SESSION)).isTrue();
            assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
            assertThat(f.returnsResultSet()).isFalse();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SHOW TABLES WHERE Tables_in_db IN (SELECT a FROM t)",
                "SHOW DATABASES WHERE (SELECT count(*) FROM t) > 0"})
        void showFilterSubqueryIsRead(String sql) throws JSQLParserException {
            StatementFeatures f = analyse(sql);
            assertThat(f.returnsResultSet()).isTrue();
            assertThat(f.is(StmtFeature.READS_DATA)).isTrue();
        }

        @Test
        void topLevelValuesReturnsRowsWithoutReading() throws JSQLParserException {
            StatementFeatures f = analyse("VALUES (1, 2)");
            assertThat(f.returnsResultSet()).isTrue();
            assertThat(f.is(StmtFeature.READS_DATA)).isFalse();
            assertThat(f.mayModifyData()).isFalse();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "INSTALL PLUGIN x SONAME 'x.so'",
                "INSTALL COMPONENT 'file://component_x'",
                "LOAD 'x.so'",
                "INSTALL httpfs",
                "LOAD httpfs",
                "ATTACH DATABASE 'other.db' AS other",
                "PRAGMA user_version = 5",
                "PRAGMA journal_mode = WAL",
                "PRAGMA wal_checkpoint(TRUNCATE)",
                "PRAGMA writable_schema = ON",
                "START REPLICA",
                "RESET REPLICA ALL",
                "PURGE BINARY LOGS TO 'binlog.000010'",
                "ALTER INSTANCE DISABLE INNODB REDO_LOG",
                "SELECT s.\"NEXTVAL\" FROM dual",
                "SELECT \"s\".\"NEXTVAL\" FROM dual",
                "SELECT `s`.`NEXTVAL` FROM dual"})
        void serverAndPersistentStateStatementsAreFlagged(String sql)
                throws JSQLParserException {
            StatementFeatures f = analyse(sql);
            assertThat(f.mayModifyData() || f.isOpaque())
                    .as("read-only guard must reject: %s", sql)
                    .isTrue();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SET GLOBAL max_connections = 1000",
                "SET PERSIST max_connections = 1000",
                "SET @@global.max_connections = 1000",
                "RESET PERSIST"})
        void persistentConfigurationStatementsMayModifySchema(String sql)
                throws JSQLParserException {
            StatementFeatures f = analyse(sql);
            assertThat(f.may(StmtFeature.MODIFIES_SCHEMA)).isTrue();
        }

        @Test
        void variableAssignmentModifiesSession() throws JSQLParserException {
            StatementFeatures f = analyse("SELECT @x := 1");
            assertThat(f.is(StmtFeature.MODIFIES_SESSION)).isTrue();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "SELECT * FROM t",
                "SELECT s.CURRVAL FROM dual",
                "PRAGMA foreign_keys = ON",
                "SET SESSION max_connections = 1000",
                "SET @x = 1",
                "DETACH DATABASE other",
                "SHOW TABLES",
                "WITH 1 AS x SELECT x",
                "WITH (SELECT 1) AS x SELECT x",
                "SELECT a FROM t ORDER BY a WITH FILL FROM 1 TO 10 STEP 1",
                "SELECT a, b FROM t ORDER BY a WITH FILL INTERPOLATE (b AS b + 1)",
                "SELECT JSON_ARRAYAGG(a) OVER (ORDER BY a ROWS 1 PRECEDING) FROM t",
                "SELECT a FROM t SETTINGS max_threads = 1",
                "PIVOT t ON a",
                "UNPIVOT t ON a ORDER BY a LIMIT 1",
                "IF 1 > 0 SELECT a FROM t"})
        void readOnlyControlsStayClean(String sql) throws JSQLParserException {
            StatementFeatures f = analyse(sql);
            assertThat(f.mayModifyData()).isFalse();
            assertThat(f.modifiesSchema()).isFalse();
            assertThat(f.isOpaque()).isFalse();
        }
    }
}

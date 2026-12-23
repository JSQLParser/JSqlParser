/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.merge;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static net.sf.jsqlparser.test.TestUtils.assertOracleHintExists;
import static net.sf.jsqlparser.test.TestUtils.assertSqlCanBeParsedAndDeparsed;
import static net.sf.jsqlparser.test.TestUtils.assertStatementCanBeDeparsedAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/**
 *
 * @author toben
 */
public class MergeTest {

    @Test
    public void testOracleMergeIntoStatement() throws JSQLParserException {
        String sql = "MERGE INTO bonuses B\n" + "USING (\n" + "  SELECT employee_id, salary\n"
                + "  FROM employee\n" + "  WHERE dept_no =20) E\n"
                + "ON (B.employee_id = E.employee_id)\n" + "WHEN MATCHED THEN\n"
                + "  UPDATE SET B.bonus = E.salary * 0.1\n" + "WHEN NOT MATCHED THEN\n"
                + "  INSERT (B.employee_id, B.bonus)\n"
                + "  VALUES (E.employee_id, E.salary * 0.05)  ";

        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    public void testMergeIssue232() throws JSQLParserException {
        String sql = "MERGE INTO xyz using dual " + "ON ( custom_id = ? ) " + "WHEN matched THEN "
                + "UPDATE SET abc = sysdate " + "WHEN NOT matched THEN "
                + "INSERT (custom_id) VALUES (?)";

        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    public void testMergeIssue676() throws JSQLParserException {
        String sql = "merge INTO M_KC21 USING\n"
                + "(SELECT AAA, BBB FROM I_KC21 WHERE I_KC21.aaa = 'li_kun'\n"
                + ") TEMP ON (TEMP.AAA = M_KC21.AAA)\n" + "WHEN MATCHED THEN\n"
                + "UPDATE SET M_KC21.BBB = 6 WHERE enterprise_id IN (0, 1)\n"
                + "WHEN NOT MATCHED THEN\n" + "INSERT VALUES\n" + "(TEMP.AAA,TEMP.BBB\n" + ")";

        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    public void testComplexOracleMergeIntoStatement() throws JSQLParserException {
        String sql = "MERGE INTO DestinationValue Dest USING\n" + "(SELECT TheMonth ,\n"
                + "  IdentifyingKey ,\n" + "  SUM(NetPrice) NetPrice ,\n"
                + "  SUM(NetDeductionPrice) NetDeductionPrice ,\n"
                + "  MAX(CASE RowNumberMain WHEN 1 THEN QualityIndicator ELSE NULL END) QualityIndicatorMain ,\n"
                + "  MAX(CASE RowNumberDeduction WHEN 1 THEN QualityIndicator ELSE NULL END) QualityIndicatorDeduction \n"
                + "FROM\n" + "  (SELECT pd.TheMonth ,\n"
                + "    COALESCE(pd.IdentifyingKey, 0) IdentifyingKey ,\n"
                + "    COALESCE(CASE pd.IsDeduction WHEN 1 THEN NULL ELSE ConvertedCalculatedValue END, 0) NetPrice ,\n"
                + "    COALESCE(CASE pd.IsDeduction WHEN 1 THEN ConvertedCalculatedValue ELSE NULL END, 0) NetDeductionPrice ,\n"
                + "    pd.QualityIndicator ,\n"
                + "    row_number() OVER (PARTITION BY pd.TheMonth , pd.IdentifyingKey ORDER BY COALESCE(pd.QualityMonth, to_date('18991230', 'yyyymmdd')) DESC ) RowNumberMain ,\n"
                + "    NULL RowNumberDeduction\n" + "  FROM PricingData pd\n"
                + "  WHERE pd.ThingsKey      IN (:ThingsKeys)\n"
                + "  AND pd.TheMonth       >= :startdate\n"
                + "  AND pd.TheMonth       <= :enddate\n" + "  AND pd.IsDeduction = 0\n"
                + "  UNION ALL\n" + "  SELECT pd.TheMonth ,\n"
                + "    COALESCE(pd.IdentifyingKey, 0) IdentifyingKey ,\n"
                + "    COALESCE(CASE pd.IsDeduction WHEN 1 THEN NULL ELSE ConvertedCalculatedValue END, 0) NetPrice ,\n"
                + "    COALESCE(CASE pd.IsDeduction WHEN 1 THEN ConvertedCalculatedValue ELSE NULL END, 0) NetDeductionPrice ,\n"
                + "    pd.QualityIndicator ,\n" + "    NULL RowNumberMain ,\n"
                + "    row_number() OVER (PARTITION BY pd.TheMonth , pd.IdentifyingKey ORDER BY COALESCE(pd.QualityMonth, to_date('18991230', 'yyyymmdd')) DESC ) RowNumberDeduction \n"
                + "  FROM PricingData pd\n" + "  WHERE pd.ThingsKey       IN (:ThingsKeys)\n"
                + "  AND pd.TheMonth        >= :startdate\n"
                + "  AND pd.TheMonth        <= :enddate\n" + "  AND pd.IsDeduction <> 0\n" + "  )\n"
                + "GROUP BY TheMonth ,\n" + "  IdentifyingKey\n"
                + ") Data ON ( Dest.TheMonth = Data.TheMonth \n"
                + "            AND COALESCE(Dest.IdentifyingKey,0) = Data.IdentifyingKey )\n"
                + "WHEN MATCHED THEN\n" + "  UPDATE\n"
                + "  SET NetPrice        = ROUND(Data.NetPrice, PriceDecimalScale) ,\n"
                + "    DeductionPrice    = ROUND(Data.NetDeductionPrice, PriceDecimalScale) ,\n"
                + "    SubTotalPrice     = ROUND(Data.NetPrice + (Data.NetDeductionPrice * Dest.HasDeductions), PriceDecimalScale) ,\n"
                + "    QualityIndicator  =\n" + "    CASE Dest.HasDeductions\n" + "      WHEN 0\n"
                + "      THEN Data.QualityIndicatorMain\n" + "      ELSE\n" + "        CASE\n"
                + "          WHEN COALESCE(Data.CheckMonth1, to_date('18991230', 'yyyymmdd'))> COALESCE(Data.CheckMonth2,to_date('18991230', 'yyyymmdd'))\n"
                + "          THEN Data.QualityIndicatorMain\n"
                + "          ELSE Data.QualityIndicatorDeduction\n" + "        END\n"
                + "    END ,\n" + "    RecUser = :recuser ,\n" + "    RecDate = :recdate\n"
                + "  WHERE 1 =1\n" + "  AND IsImportant = 1\n"
                + "  AND COALESCE(Data.SomeFlag,-1) <> COALESCE(ROUND(Something, 1),-1)\n"
                + "  DELETE WHERE\n" + "  IsImportant = 0\n"
                + "  OR COALESCE(Data.SomeFlag,-1) = COALESCE(ROUND(Something, 1),-1)\n"
                + " WHEN NOT MATCHED THEN \n" + "  INSERT\n" + "    (\n" + "      TheMonth ,\n"
                + "      ThingsKey ,\n" + "      IsDeduction ,\n" + "      CreatedAt \n" + "    )\n"
                + "    VALUES\n" + "    (\n" + "      Data.TheMonth ,\n"
                + "      Data.ThingsKey ,\n" + "      Data.IsDeduction ,\n" + "      SYSDATE\n"
                + "    )\n";

        Statement statement = CCJSqlParserUtil.parse(sql);
        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    public void testMergeUpdateInsertOrderIssue401() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(
                "MERGE INTO a USING dual ON (col3 = ? AND col1 = ? AND col2 = ?) WHEN NOT MATCHED THEN INSERT (col1, col2, col3, col4) VALUES (?, ?, ?, ?) WHEN MATCHED THEN UPDATE SET col4 = col4 + ?");
    }

    @Test
    public void testMergeUpdateInsertOrderIssue401_2() throws JSQLParserException {
        assertSqlCanBeParsedAndDeparsed(
                "MERGE INTO a USING dual ON (col3 = ? AND col1 = ? AND col2 = ?) WHEN MATCHED THEN UPDATE SET col4 = col4 + ? WHEN NOT MATCHED THEN INSERT (col1, col2, col3, col4) VALUES (?, ?, ?, ?)");
    }

    @Test
    public void testOracleHint() throws JSQLParserException {
        String sql = "MERGE /*+ SOMEHINT */ INTO bonuses B\n" + "USING (\n"
                + "  SELECT employee_id, salary\n" + "  FROM employee\n"
                + "  WHERE dept_no =20) E\n" + "ON (B.employee_id = E.employee_id)\n"
                + "WHEN MATCHED THEN\n" + "  UPDATE SET B.bonus = E.salary * 0.1\n"
                + "WHEN NOT MATCHED THEN\n" + "  INSERT (B.employee_id, B.bonus)\n"
                + "  VALUES (E.employee_id, E.salary * 0.05)  ";

        assertOracleHintExists(sql, true, "SOMEHINT");

        // @todo: add a testcase supposed to not finding a misplaced hint
    }

    @Test
    public void testInsertMergeWhere() throws JSQLParserException {
        String sql = "-- Both clauses present.\n" + "MERGE INTO test1 a\n"
                + "  USING all_objects b\n" + "    ON (a.object_id = b.object_id)\n"
                + "  WHEN MATCHED THEN\n" + "    UPDATE SET a.status = b.status\n"
                + "    WHERE  b.status != 'VALID'\n" + "  WHEN NOT MATCHED THEN\n"
                + "    INSERT (object_id, status)\n" + "    VALUES (b.object_id, b.status)\n" + "\n"
                + "    WHERE  b.status != 'VALID'\n";

        Statement statement = CCJSqlParserUtil.parse(sql);
        assertSqlCanBeParsedAndDeparsed(sql, true);

        Merge merge = (Merge) statement;
        MergeInsert mergeInsert = merge.getMergeInsert();
        assertThat(mergeInsert.getWhereCondition());

        MergeUpdate mergeUpdate = merge.getMergeUpdate();
        assertThat(mergeUpdate.getWhereCondition());
    }

    @Test
    public void testWith() throws JSQLParserException {
        String statement = ""
                + "WITH a\n"
                + "     AS (SELECT 1 id_instrument_ref)\n"
                + "select * from a ";
        assertSqlCanBeParsedAndDeparsed(statement, true);
    }

    @Test
    public void testOutputClause() throws JSQLParserException {
        String sqlStr = ""
                + "WITH\n"
                + "        WMachine AS\n"
                + "        (   SELECT\n"
                + "                DISTINCT \n"
                + "                ProjCode,\n"
                + "                PlantCode,\n"
                + "                BuildingCode,\n"
                + "                FloorCode,\n"
                + "                Room\n"
                + "            FROM\n"
                + "                TAB_MachineLocation\n"
                + "            WHERE\n"
                + "                TRIM(Room) <> '' AND TRIM(Room) <> '-'\n"
                + "        ) \n"
                + "    MERGE INTO\n"
                + "        TAB_RoomLocation AS TRoom\n"
                + "    USING\n"
                + "        WMachine\n"
                + "    ON\n"
                + "        (\n"
                + "            TRoom.ProjCode = WMachine.ProjCode\n"
                + "        AND TRoom.PlantCode = WMachine.PlantCode\n"
                + "        AND TRoom.BuildingCode = WMachine.BuildingCode\n"
                + "        AND TRoom.FloorCode = WMachine.FloorCode\n"
                + "        AND TRoom.Room = WMachine.Room)\n"
                + "    WHEN NOT MATCHED /* BY TARGET */ THEN\n"
                + "    INSERT\n"
                + "        (\n"
                + "            ProjCode,\n"
                + "            PlantCode,\n"
                + "            BuildingCode,\n"
                + "            FloorCode,\n"
                + "            Room\n"
                + "        )\n"
                + "        VALUES\n"
                + "        (\n"
                + "            WMachine.ProjCode,\n"
                + "            WMachine.PlantCode,\n"
                + "            WMachine.BuildingCode,\n"
                + "            WMachine.FloorCode,\n"
                + "            WMachine.Room\n"
                + "        )\n"
                + "        OUTPUT GETDATE() AS TimeAction,\n"
                + "        $action as Action,\n"
                + "        INSERTED.ProjCode,\n"
                + "        INSERTED.PlantCode,\n"
                + "        INSERTED.BuildingCode,\n"
                + "        INSERTED.FloorCode,\n"
                + "        INSERTED.Room\n"
                + "    INTO\n"
                + "        TAB_MergeActions_RoomLocation";
        assertSqlCanBeParsedAndDeparsed(sqlStr, true);
    }

    @Test
    public void testSnowflakeMergeStatementSimple() throws JSQLParserException {
        String sql = "MERGE INTO target\n" +
                "  USING src ON target.k = src.k\n" +
                "  WHEN MATCHED THEN UPDATE SET target.v = src.v";

        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    public void testSnowflakeMergeStatementWithMatchedAndPredicate() throws JSQLParserException {
        String sql = "MERGE INTO target\n" +
                "  USING src ON target.k = src.k\n" +
                "  WHEN MATCHED AND src.v = 11 THEN UPDATE SET target.v = src.v";

        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    void testSnowflakeMergeStatementWithNotMatchedAndPredicate() throws JSQLParserException {
        String sql =
                "MERGE INTO target USING (select k, max(v) as v from src group by k) AS b ON target.k = b.k\n"
                        +
                        "  WHEN MATCHED THEN UPDATE SET target.v = b.v\n" +
                        "  WHEN NOT MATCHED AND b.v != 11 THEN INSERT (k, v) VALUES (b.k, b.v)";

        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    void testSnowflakeMergeStatementWithManyWhensAndDelete() throws JSQLParserException {
        String sql =
                "MERGE INTO t1 USING t2 ON t1.t1Key = t2.t2Key\n" +
                        "    WHEN MATCHED AND t2.marked = 1 THEN DELETE\n" +
                        "    WHEN MATCHED AND t2.isNewStatus = 1 THEN UPDATE SET val = t2.newVal, status = t2.newStatus\n"
                        +
                        "    WHEN MATCHED THEN UPDATE SET val = t2.newVal\n" +
                        "    WHEN NOT MATCHED THEN INSERT (val, status) VALUES (t2.newVal, t2.newStatus)";

        assertSqlCanBeParsedAndDeparsed(sql, true);
    }

    @Test
    void testBigQueryMergeNotMatchedByTargetAndSource() throws JSQLParserException {
        // BigQuery/SQL Server allow "WHEN NOT MATCHED [BY TARGET|BY SOURCE]" (issue #2421)
        String sql =
                "MERGE INTO target_table AS tt USING (SELECT key, field FROM source_table) AS st"
                        + " ON tt.key = st.key"
                        + " WHEN NOT MATCHED BY TARGET THEN INSERT (key, field) VALUES (st.key, st.field)"
                        + " WHEN NOT MATCHED BY SOURCE THEN DELETE";

        assertSqlCanBeParsedAndDeparsed(sql, true);

        Merge merge = (Merge) CCJSqlParserUtil.parse(sql);
        assertThat(merge.getOperations()).hasSize(2);
        assertThat(merge.getOperations().get(0)).isInstanceOf(MergeInsert.class);
        assertThat(((MergeInsert) merge.getOperations().get(0)).getSide())
                .isEqualTo(MergeSide.TARGET);
        assertThat(merge.getOperations().get(1)).isInstanceOf(MergeDelete.class);
        assertThat(((MergeDelete) merge.getOperations().get(1)).getSide())
                .isEqualTo(MergeSide.SOURCE);
    }

    @Test
    void testBigQueryMergeNotMatchedBySourceUpdate() throws JSQLParserException {
        // BY SOURCE allows UPDATE/DELETE with an AND search condition
        String sql = "MERGE INTO t USING s ON t.id = s.id"
                + " WHEN NOT MATCHED BY SOURCE AND s.id IS NULL THEN UPDATE SET t.v = 0";

        assertSqlCanBeParsedAndDeparsed(sql, true);

        Merge merge = (Merge) CCJSqlParserUtil.parse(sql);
        assertThat(merge.getOperations()).hasSize(1);
        assertThat(merge.getOperations().get(0)).isInstanceOf(MergeUpdate.class);
        assertThat(((MergeUpdate) merge.getOperations().get(0)).getSide())
                .isEqualTo(MergeSide.SOURCE);
        assertThat(((MergeUpdate) merge.getOperations().get(0)).getAndPredicate()).isNotNull();
    }

    @ParameterizedTest
    @MethodSource("deriveOperationsFromStandardClausesCases")
    void testDeriveOperationsFromStandardClauses(List<MergeOperation> expectedOperations,
            MergeUpdate update, MergeInsert insert, boolean insertFirst) {
        Merge merge = new Merge();
        merge.setMergeUpdate(update);
        merge.setMergeInsert(insert);
        merge.setInsertFirst(insertFirst);

        assertThat(merge.getOperations()).isEqualTo(expectedOperations);
    }

    private static Stream<Arguments> deriveOperationsFromStandardClausesCases() {
        MergeUpdate update = mock(MergeUpdate.class);
        MergeInsert insert = mock(MergeInsert.class);

        return Stream.of(
                Arguments.of(Arrays.asList(update, insert), update, insert, false),
                Arguments.of(Arrays.asList(insert, update), update, insert, true));
    }

    @ParameterizedTest
    @MethodSource("deriveStandardClausesFromOperationsCases")
    void testDeriveStandardClausesFromOperations(List<MergeOperation> operations,
            MergeUpdate expectedUpdate, MergeInsert expectedInsert, boolean expectedInsertFirst) {
        Merge merge = new Merge();
        merge.setOperations(operations);

        assertThat(merge.getMergeUpdate()).isEqualTo(expectedUpdate);
        assertThat(merge.getMergeInsert()).isEqualTo(expectedInsert);
        assertThat(merge.isInsertFirst()).isEqualTo(expectedInsertFirst);
    }

    private static Stream<Arguments> deriveStandardClausesFromOperationsCases() {
        MergeDelete delete1 = mock(MergeDelete.class);
        MergeUpdate update1 = mock(MergeUpdate.class);
        MergeUpdate update2 = mock(MergeUpdate.class);
        MergeInsert insert1 = mock(MergeInsert.class);
        MergeInsert insert2 = mock(MergeInsert.class);

        return Stream.of(
                // just the two standard clauses present
                Arguments.of(Arrays.asList(update1, insert1), update1, insert1, false),
                Arguments.of(Arrays.asList(insert1, update1), update1, insert1, true),
                // some clause(s) missing
                Arguments.of(Collections.singletonList(update1), update1, null, false),
                Arguments.of(Collections.singletonList(insert1), null, insert1, true),
                Arguments.of(Collections.emptyList(), null, null, false),
                // many clauses (non-standard)
                Arguments.of(Arrays.asList(update1, update2, delete1, insert1, insert2), update1,
                        insert1, false),
                Arguments.of(Arrays.asList(insert1, insert2, update1, update2, delete1), update1,
                        insert1, true));
    }

    @Test
    void testMergeRejectsInvalidWhenNotMatchedClausePairings() {
        // WHEN MATCHED rows exist in the target: INSERT is not legal
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(
                "MERGE INTO t USING s ON t.id = s.id WHEN MATCHED THEN INSERT (a) VALUES (1)"));

        // WHEN NOT MATCHED [BY TARGET] rows do not exist in the target: only INSERT is legal
        assertInvalidMergePairing(
                "MERGE INTO t USING s ON t.id = s.id WHEN NOT MATCHED THEN UPDATE SET a = 1");
        assertInvalidMergePairing(
                "MERGE INTO t USING s ON t.id = s.id WHEN NOT MATCHED THEN DELETE");
        assertInvalidMergePairing(
                "MERGE INTO t USING s ON t.id = s.id WHEN NOT MATCHED BY TARGET THEN UPDATE SET a = 1");
        assertInvalidMergePairing(
                "MERGE INTO t USING s ON t.id = s.id WHEN NOT MATCHED BY TARGET THEN DELETE");

        // WHEN NOT MATCHED BY SOURCE rows exist in the target: INSERT is not legal
        assertInvalidMergePairing(
                "MERGE INTO t USING s ON t.id = s.id WHEN NOT MATCHED BY SOURCE THEN INSERT (a) VALUES (1)");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "TargetProducts AS Target USING SourceProducts AS Source "
                    + "ON Source.ProductID = Target.ProductID "
                    + "WHEN NOT MATCHED BY Target THEN INSERT (ProductID, ProductName, Price) "
                    + "VALUES (Source.ProductID, Source.ProductName, Source.Price) "
                    + "WHEN MATCHED THEN UPDATE SET Target.ProductName = Source.ProductName, "
                    + "Target.Price = Source.Price WHEN NOT MATCHED BY Source THEN DELETE",
            "dbo.t AS x USING (VALUES (@a, @b)) AS s (id, name) ON x.id = s.id "
                    + "WHEN MATCHED THEN UPDATE SET x.name = s.name "
                    + "WHEN NOT MATCHED BY TARGET THEN INSERT (id, name) VALUES (s.id, s.name) "
                    + "WHEN NOT MATCHED BY SOURCE THEN DELETE OUTPUT $action",
            "t WITH (HOLDLOCK) USING s ON t.id = s.id WHEN MATCHED THEN DELETE",
            "d.t t USING d.s s ON t.id = s.id WHEN NOT MATCHED AND s.a > 1 "
                    + "THEN INSERT (id) VALUES (id)"
    })
    void testMergeWithoutIntoIssue1831(String clauses) throws JSQLParserException {
        // INTO is optional in T-SQL and BigQuery and is always printed, like INSERT [INTO]
        Statement expected = assertSqlCanBeParsedAndDeparsed("MERGE INTO " + clauses);
        Statement merge = CCJSqlParserUtil.parse("MERGE " + clauses);

        assertThat(merge).isInstanceOf(Merge.class).hasToString(expected.toString());
        assertStatementCanBeDeparsedAs(merge, expected.toString());
    }

    private static void assertInvalidMergePairing(String sql) {
        JSQLParserException exception = assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse(sql));
        Throwable cause = exception;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        assertThat(cause).isInstanceOf(IllegalArgumentException.class);
        assertThat(cause.getMessage()).contains("WHEN NOT MATCHED");
    }
}

/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.parser;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.JdbcParameter;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.NumericBind;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.expression.operators.arithmetic.Addition;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseAnd;
import net.sf.jsqlparser.expression.operators.arithmetic.Multiplication;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.UnsupportedStatement;
import net.sf.jsqlparser.statement.create.table.ColDataType;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.TableStatement;
import net.sf.jsqlparser.test.MemoryLeakVerifier;
import net.sf.jsqlparser.test.TestUtils;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CCJSqlParserUtilTest {

    private final static String INVALID_SQL =
            "SELECT * FROM TABLE_1 t1\n"
                    + "WHERE\n"
                    + "(((t1.COL1 = 'VALUE2' )\n"
                    + "AND (t1.CAL2 = 'VALUE2' ))\n"
                    + "AND (((1 = 1 )\n"
                    + "AND ((((((t1.id IN (940550 ,940600 ,940650 ,940700 ,940750 ,940800 ,940850 ,940900 ,940950 ,941000 ,941050 ,941100 ,941150 ,941200 ,941250 ,941300 ,941350 ,941400 ,941450 ,941500 ,941550 ,941600 ,941650 ,941700 ,941750 ,941800 ,941850 ,941900 ,941950 ,942000 ,942050 ,942100 ,942150 ,942200 ,942250 ,942300 ,942350 ,942400 ,942450 ,942500 ,942550 ,942600 ,942650 ,942700 ,942750 ,942800 ,942850 ,942900 ,942950 ,943000 ,943050 ,943100 ,943150 ,943200 ,943250 ,943300 ,943350 ,943400 ,943450 ,943500 ,943550 ,943600 ,943650 ,943700 ,943750 ,943800 ,943850 ,943900 ,943950 ,944000 ,944050 ,944100 ,944150 ,944200 ,944250 ,944300 ,944350 ,944400 ,944450 ,944500 ,944550 ,944600 ,944650 ,944700 ,944750 ,944800 ,944850 ,944900 ,944950 ,945000 ,945050 ,945100 ,945150 ,945200 ,945250 ,945300 ))\n"
                    + "OR (t1.id IN (945350 ,945400 ,945450 ,945500 ,945550 ,945600 ,945650 ,945700 ,945750 ,945800 ,945850 ,945900 ,945950 ,946000 ,946050 ,946100 ,946150 ,946200 ,946250 ,946300 ,946350 ,946400 ,946450 ,946500 ,946550 ,946600 ,946650 ,946700 ,946750 ,946800 ,946850 ,946900 ,946950 ,947000 ,947050 ,947100 ,947150 ,947200 ,947250 ,947300 ,947350 ,947400 ,947450 ,947500 ,947550 ,947600 ,947650 ,947700 ,947750 ,947800 ,947850 ,947900 ,947950 ,948000 ,948050 ,948100 ,948150 ,948200 ,948250 ,948300 ,948350 ,948400 ,948450 ,948500 ,948550 ,948600 ,948650 ,948700 ,948750 ,948800 ,948850 ,948900 ,948950 ,949000 ,949050 ,949100 ,949150 ,949200 ,949250 ,949300 ,949350 ,949400 ,949450 ,949500 ,949550 ,949600 ,949650 ,949700 ,949750 ,949800 ,949850 ,949900 ,949950 ,950000 ,950050 ,950100 )))\n"
                    + "OR (t1.id IN (950150 ,950200 ,950250 ,950300 ,950350 ,950400 ,950450 ,950500 ,950550 ,950600 ,950650 ,950700 ,950750 ,950800 ,950850 ,950900 ,950950 ,951000 ,951050 ,951100 ,951150 ,951200 ,951250 ,951300 ,951350 ,951400 ,951450 ,951500 ,951550 ,951600 ,951650 ,951700 ,951750 ,951800 ,951850 ,951900 ,951950 ,952000 ,952050 ,952100 ,952150 ,952200 ,952250 ,952300 ,952350 ,952400 ,952450 ,952500 ,952550 ,952600 ,952650 ,952700 ,952750 ,952800 ,952850 ,952900 ,952950 ,953000 ,953050 ,953100 ,953150 ,953200 ,953250 ,953300 ,953350 ,953400 ,953450 ,953500 ,953550 ,953600 ,953650 ,953700 )))\n"
                    + "OR (t1.id IN (953750 ,953800 ,953850 ,953900 ,953950 ,954000 ,954050 ,954100 ,954150 ,954200 ,954250 ,954300 ,954350 ,954400 ,954450 ,954500 ,954550 ,954600 ,954650 ,954700 ,954750 ,954800 ,954850 ,954900 ,954950 ,955000 ,955050 ,955100 ,955150 ,955200 ,955250 ,955300 ,955350 ,955400 ,955450 ,955500 ,955550 ,955600 ,955650 ,955700 ,955750 ,955800 ,955850 ,955900 ,955950 ,956000 ,956050 ,956100 ,956150 ,956200 ,956250 ,956300 ,956350 ,956400 ,956450 ,956500 ,956550 ,956600 ,956650 ,956700 ,956750 ,956800 ,956850 ,956900 ,956950 ,957000 ,957050 ,957100 ,957150 ,957200 ,957250 ,957300 )))\n"
                    + "OR (t1.id IN (944100, 944150, 944200, 944250, 944300, 944350, 944400, 944450, 944500, 944550, 944600, 944650, 944700, 944750, 944800, 944850, 944900, 944950, 945000 )))\n"
                    + "OR (t1.id IN (957350 ,957400 ,957450 ,957500 ,957550 ,957600 ,957650 ,957700 ,957750 ,957800 ,957850 ,957900 ,957950 ,958000 ,958050 ,958100 ,958150 ,958200 ,958250 ,958300 ,958350 ,958400 ,958450 ,958500 ,958550 ,958600 ,958650 ,958700 ,958750 ,958800 ,958850 ,958900 ,958950 ,959000 ,959050 ,959100 ,959150 ,959200 ,959250 ,959300 ,959350 ,959400 ,959450 ,959500 ,959550 ,959600 ,959650 ,959700 ,959750 ,959800 ,959850 ,959900 ,959950 ,960000 ,960050 ,960100 ,960150 ,960200 ,960250 ,960300 ,960350 ,960400 ,960450 ,960500 ,960550 ,960600 ,960650 ,960700 ,960750 ,960800 ,960850 ,960900 ,960950 ,961000 ,961050 ,961100 ,961150 ,961200 ,961250 ,961300 ,961350 ,961400 ,961450 ,961500 ,961550 ,961600 ,961650 ,961700 ,961750 ,961800 ,961850 ,961900 ,961950 ,962000 ,962050 ,962100 ))))\n"
                    + "OR (t1.id IN (962150 ,962200 ,962250 ,962300 ,962350 ,962400 ,962450 ,962500 ,962550 ,962600 ,962650 ,962700 ,962750 ,962800 ,962850 ,962900 ,962950 ,963000 ,963050 ,963100 ,963150 ,963200 ,963250 ,963300 ,963350 ,963400 ,963450 ,963500 ,963550 ,963600 ,963650 ,963700 ,963750 ,963800 ,963850 ,963900 ,963950 ,964000 ,964050 ,964100 ,964150 ,964200 ,964250 ,964300 ,964350 ,964400 ,964450 ,964500 ,964550 ,964600 ,964650 ,964700 ,964750 ,964800 ,964850 ,964900 ,964950 ,965000 ,965050 ,965100 ,965150 ,965200 ,965250 ,965300 ,965350 ,965400 ,965450 ,965500 ))))\n"
                    + "AND t1.COL3 IN (\n"
                    + "    SELECT\n"
                    + "    t2.COL3\n"
                    + "    FROM\n"
                    + "    TABLE_6 t6,\n"
                    + "    TABLE_1 t5,\n"
                    + "    TABLE_4 t4,\n"
                    + "    TABLE_3 t3,\n"
                    + "    TABLE_1 t2\n"
                    + "    WHERE\n"
                    + "    (((((((t5.CAL3 = T6.id)\n"
                    + "    AND (t5.CAL5 = t6.CAL5))\n"
                    + "    AND (t5.CAL1 = t6.CAL1))\n"
                    + "    AND (t3.CAL1 IN (108500)))\n"
                    + "    AND (t5.id = t2.id))\n"
                    + "    AND NOT ((t6.CAL6 IN ('VALUE'))))\n"
                    + "    AND ((t2.id = t3.CAL2)\n"
                    + "    AND (t4.id = t3.CAL3))))\n" +
                    // add two redundant unmatched brackets in order to make the Simple Parser fail
                    // and get the complex parser stuck
                    " )) \n"
                    + "ORDER BY\n"
                    + "t1.id ASC";

    @Test
    public void testParseExpression() throws Exception {
        Expression result = CCJSqlParserUtil.parseExpression("a+b");
        assertEquals("a + b", result.toString());
        assertInstanceOf(Addition.class, result);
        Addition add = (Addition) result;
        assertInstanceOf(Column.class, add.getLeftExpression());
        assertInstanceOf(Column.class, add.getRightExpression());
    }

    @Test
    public void testParseExpression2() throws Exception {
        Expression result = CCJSqlParserUtil.parseExpression("2*(a+6.0)");
        assertEquals("2 * (a + 6.0)", result.toString());
        assertInstanceOf(Multiplication.class, result);
        Multiplication mult = (Multiplication) result;
        assertInstanceOf(LongValue.class, mult.getLeftExpression());
        assertInstanceOf(ParenthesedExpressionList.class, mult.getRightExpression());
    }

    @Test
    public void testParseColDataType() throws Exception {
        assertNull(CCJSqlParserUtil.parseColDataType(null));
        assertNull(CCJSqlParserUtil.parseColDataType(""));

        ColDataType arrayType = CCJSqlParserUtil.parseColDataType("integer[][]");
        assertEquals("integer", arrayType.getDataType());
        assertEquals(2, arrayType.getArrayData().size());
        assertNull(arrayType.getArrayData().get(0));
        assertNull(arrayType.getArrayData().get(1));

        AtomicBoolean configured = new AtomicBoolean();
        ColDataType enumType =
                CCJSqlParserUtil.parseColDataType("enum('small','medium')", parser -> {
                    configured.set(true);
                    parser.withDialect(AbstractJSqlParser.Dialect.MYSQL);
                });
        assertTrue(configured.get());
        assertEquals("enum", enumType.getDataType());
        assertEquals(List.of("'small'", "'medium'"), enumType.getArgumentsStringList());
    }

    @Test
    public void testParseColDataTypeRejectsTrailingTokens() {
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parseColDataType("varchar(255) NOT NULL"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"a = ?99999999999", "c = :99999999999", "a = $2147483648",
            "INTERVAL '1' DAY(99999999999)", "INTERVAL '1' SECOND(2, 2147483648)",
            "INTERVAL '1' DAY TO SECOND(9223372036854775808)", "CAST(1 AS integer[99999999999])"})
    void testLargeIntegerFragments(String sql) throws JSQLParserException {
        Expression parsed = CCJSqlParserUtil.parseExpression(sql, false);
        assertEquals(sql, parsed.toString());
        TestUtils.assertExpressionCanBeDeparsedAs(parsed, sql);
        assertEquals(sql, CCJSqlParserUtil.parseExpression(parsed.toString()).toString());
    }

    @Test
    @SuppressWarnings("deprecation")
    void testLargeParameterIndices() throws JSQLParserException {
        BigInteger large = new BigInteger("9223372036854775808");
        for (String prefix : List.of("?", "$")) {
            JdbcParameter parameter = assertInstanceOf(JdbcParameter.class,
                    CCJSqlParserUtil.parseExpression(prefix + large));
            assertTrue(parameter.isUseFixedIndex());
            assertEquals(large, parameter.getBigIntegerIndex());
            assertThrows(ArithmeticException.class, parameter::getIndex);
            assertEquals(3, parameter.withIndex(3).getIndex());
            assertEquals(prefix + large, parameter.withBigIntegerIndex(large).toString());
        }
        NumericBind bind = assertInstanceOf(NumericBind.class,
                CCJSqlParserUtil.parseExpression(":" + large));
        assertEquals(large, bind.getBigIntegerBindId());
        assertThrows(ArithmeticException.class, bind::getBindId);
        assertEquals(3, bind.withBindId(3).getBindId());
        assertEquals(":" + large, bind.withBigIntegerBindId(large).toString());
    }

    @Test
    @SuppressWarnings("deprecation")
    void testFixedParameterUsingLegacyIndexOverride() {
        JdbcParameter parameter = new JdbcParameter(null, true, "?") {
            @Override
            public Integer getIndex() {
                return 42;
            }
        };
        assertEquals(BigInteger.valueOf(42), parameter.getBigIntegerIndex());
        TestUtils.assertExpressionCanBeDeparsedAs(parameter, "?42");
    }

    @Test
    @SuppressWarnings("deprecation")
    void testParameterToStringWhenOverriddenGetterUsesToString() {
        JdbcParameter parameter = new JdbcParameter(7, true, "?") {
            @Override
            public Integer getIndex() {
                return Objects.requireNonNull(super.getIndex(), "Missing index on " + this);
            }
        };
        assertEquals("?7", parameter.toString());
        TestUtils.assertExpressionCanBeDeparsedAs(parameter, "?7");
    }

    @Test
    @SuppressWarnings("deprecation")
    void testIntegerTokenBoundaries() throws JSQLParserException {
        String sql = "SELECT ?2147483647, :2147483647, INTERVAL '1' DAY(2147483647), 99999999999";
        TestUtils.assertDeparse(TestUtils.assertSqlCanBeParsedAndDeparsed(sql), sql);
        assertEquals(List.of(Integer.MAX_VALUE),
                CCJSqlParserUtil.parseColDataType("integer[2147483647]").getArrayData());
        assertEquals(Integer.MAX_VALUE, ((JdbcParameter) CCJSqlParserUtil
                .parseExpression("?2147483647")).getIndex());
        JdbcParameter parameter = new JdbcParameter(null, false, "?");
        assertNull(parameter.getIndex());
        parameter.withBigIntegerIndex(BigInteger.TEN).setIndex(null);
        assertNull(parameter.getBigIntegerIndex());
        assertEquals("?", parameter.toString());
        assertEquals(0, new NumericBind().getBindId());
        assertThrows(NullPointerException.class, () -> new NumericBind().setBigIntegerBindId(null));
    }

    @Test
    public void testParseExpressionNonPartial() throws Exception {
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parseExpression("a+", false));

    }

    @Test
    public void testParseExpressionFromStringFail() throws Exception {
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse("whatever$"));
    }

    @Test
    public void testParseExpressionFromRaderFail() throws Exception {
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse(new StringReader("whatever$")));
    }

    @Test
    @Disabled
    public void testParseExpressionNonPartial2() throws Exception {
        Expression result = CCJSqlParserUtil.parseExpression("a+", true);
        assertEquals("a", result.toString());
    }

    @Test
    public void testParseCondExpression() throws Exception {
        Expression result = CCJSqlParserUtil.parseCondExpression("a+b>5 and c<3");
        assertEquals("a + b > 5 AND c < 3", result.toString());
    }

    @Test
    public void testParseCondExpressionFail() throws Exception {
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parseCondExpression(";"));
    }

    @Test
    public void testParseFromStreamFail() throws Exception {
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil
                        .parse(new ByteArrayInputStream("BLA".getBytes(StandardCharsets.UTF_8))));

    }

    @Test
    public void testParseFromStreamWithEncodingFail() throws Exception {
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse(
                        new ByteArrayInputStream("BLA".getBytes(StandardCharsets.UTF_8)),
                        StandardCharsets.UTF_8.name()));

    }

    @Test
    public void testParseCondExpressionNonPartial() throws Exception {
        Expression result = CCJSqlParserUtil.parseCondExpression("x=92 and y=29", false);
        assertEquals("x = 92 AND y = 29", result.toString());
    }

    @Test
    public void testParseCondExpressionNonPartial2() throws Exception {
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parseCondExpression("x=92 lasd y=29", false));
    }

    @Test
    public void testParseCondExpressionPartial2() throws Exception {
        Expression result = CCJSqlParserUtil.parseCondExpression("x=92 lasd y=29", true);
        assertEquals("x = 92", result.toString());
    }

    @Test
    public void testParseCondExpressionIssue471() throws Exception {
        Expression result = CCJSqlParserUtil
                .parseCondExpression("(SSN,SSM) IN ('11111111111111', '22222222222222')");
        assertEquals("(SSN, SSM) IN ('11111111111111', '22222222222222')", result.toString());
    }

    @Test
    public void testParseStatementsIssue691() throws Exception {
        Statements result = CCJSqlParserUtil.parseStatements(
                "select * from dual;\n"
                        + "\n"
                        + "select\n"
                        + "*\n"
                        + "from\n"
                        + "dual;\n"
                        + "\n"
                        + "select *\n"
                        + "from dual;");
        assertEquals("SELECT * FROM dual;\n"
                + "SELECT * FROM dual;\n"
                + "SELECT * FROM dual;\n", result.toString());
    }

    @Test
    public void testStreamStatementsIssue777() throws Exception {
        final List<Statement> list = new ArrayList<>();

        CCJSqlParserUtil.streamStatements(new StatementListener() {
            @Override
            public void accept(Statement statement) {
                list.add(statement);
            }
        }, new ByteArrayInputStream(("select * from dual;\n"
                + "select\n"
                + "*\n"
                + "from\n"
                + "dual;\n"
                + "\n"
                + "-- some comment\n"
                + "select *\n"
                + "from dual;").getBytes(StandardCharsets.UTF_8)), "UTF-8");

        assertEquals(3, list.size());
    }

    @Test
    public void testParseStatementsFail() throws Exception {
        String sqlStr = "select * from dual;WHATEVER!!";

        // Won't fail but return Unsupported Statement instead
        assertDoesNotThrow(new Executable() {
            @Override
            public void execute() throws Throwable {
                final Statements statements = CCJSqlParserUtil.parseStatements(
                        sqlStr,
                        parser -> parser.withErrorRecovery(true).withUnsupportedStatements(true));
                assertEquals(2, statements.size());
                assertInstanceOf(PlainSelect.class, statements.get(0));
                assertInstanceOf(UnsupportedStatement.class, statements.get(1));
            }
        });
    }

    @Test
    @Disabled
    public void testParseASTFail() throws Exception {
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parseAST("select * from dual;WHATEVER!!"));
    }

    @Test
    public void testParseStatementsIssue691_2() throws Exception {
        Statements result = CCJSqlParserUtil.parseStatements(
                "select * from dual;\n"
                        + "---test");
        assertEquals("SELECT * FROM dual;\n", result.toString());
    }

    @Test
    public void testParseStatementIssue742() throws Exception {
        Statements result = CCJSqlParserUtil.parseStatements("CREATE TABLE `table_name` (\n"
                + "  `id` bigint(20) NOT NULL AUTO_INCREMENT,\n"
                + "  `another_column_id` bigint(20) NOT NULL COMMENT 'column id as sent by SYSTEM',\n"
                + "  PRIMARY KEY (`id`),\n"
                + "  UNIQUE KEY `uk_another_column_id` (`another_column_id`)\n"
                + ")");
        assertEquals(
                "CREATE TABLE `table_name` (`id` bigint (20) NOT NULL AUTO_INCREMENT, `another_column_id` "
                        + "bigint (20) NOT NULL COMMENT 'column id as sent by SYSTEM', PRIMARY KEY (`id`), UNIQUE KEY `uk_another_column_id` "
                        + "(`another_column_id`));\n",
                result.toString());
    }

    @Test
    public void testParseExpressionIssue982() throws Exception {
        Expression result = CCJSqlParserUtil.parseExpression("tab.col");
        assertEquals("tab.col", result.toString());
    }

    @Test
    public void testParseExpressionWithBracketsIssue1159() throws Exception {
        Expression result = CCJSqlParserUtil.parseExpression("[travel_data].[travel_id]", false,
                parser -> parser.withSquareBracketQuotation(true));
        assertEquals("[travel_data].[travel_id]", result.toString());
    }

    @Test
    public void testParseExpressionWithBracketsIssue1159_2() throws Exception {
        Expression result = CCJSqlParserUtil.parseCondExpression("[travel_data].[travel_id]", false,
                parser -> parser.withSquareBracketQuotation(true));
        assertEquals("[travel_data].[travel_id]", result.toString());
    }

    @Test
    public void testNestingDepth() throws Exception {
        assertEquals(2,
                CCJSqlParserUtil.getNestingDepth("SELECT concat(concat('A','B'),'B') FROM mytbl"));
        assertEquals(20, CCJSqlParserUtil.getNestingDepth(
                "concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat(concat('A','B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B'),'B') FROM mytbl"));
        assertEquals(4, CCJSqlParserUtil.getNestingDepth(
                "-- MERGE 1\n"
                        + "MERGE INTO cfe.impairment imp\n" + "    USING ( WITH x AS (\n"
                        + "                    SELECT  a.id_instrument\n"
                        + "                            , a.id_currency\n"
                        + "                            , a.id_instrument_type\n"
                        + "                            , b.id_portfolio\n"
                        + "                            , c.attribute_value product_code\n"
                        + "                            , t.valid_date\n"
                        + "                            , t.ccf\n"
                        + "                    FROM cfe.instrument a\n"
                        + "                        INNER JOIN cfe.impairment b\n"
                        + "                            ON a.id_instrument = b.id_instrument\n"
                        + "                        LEFT JOIN cfe.instrument_attribute c\n"
                        + "                            ON a.id_instrument = c.id_instrument\n"
                        + "                                AND c.id_attribute = 'product'\n"
                        + "                        INNER JOIN cfe.ext_ccf t\n"
                        + "                            ON ( a.id_currency LIKE t.id_currency )\n"
                        + "                                AND ( a.id_instrument_type LIKE t.id_instrument_type )\n"
                        + "                                AND ( b.id_portfolio LIKE t.id_portfolio\n"
                        + "                                        OR ( b.id_portfolio IS NULL\n"
                        + "                                                AND t.id_portfolio = '%' ) )\n"
                        + "                                AND ( c.attribute_value LIKE t.product_code\n"
                        + "                                        OR ( c.attribute_value IS NULL\n"
                        + "                                                AND t.product_code = '%' ) ) )\n"
                        + "SELECT /*+ PARALLEL */ *\n" + "            FROM x x1\n"
                        + "            WHERE x1.valid_date = ( SELECT max\n"
                        + "                                    FROM x\n"
                        + "                                    WHERE id_instrument = x1.id_instrument ) ) s\n"
                        + "        ON ( imp.id_instrument = s.id_instrument )\n"
                        + "WHEN MATCHED THEN\n"
                        + "    UPDATE SET  imp.ccf = s.ccf\n" + ";"));
    }

    @Test
    public void testParseStatementIssue1250() throws Exception {
        Statement result = CCJSqlParserUtil.parse(
                "Select test.* from (Select * from sch.PERSON_TABLE // root test\n) as test",
                parser -> parser.withDoubleSlashLineComments());
        assertEquals("SELECT test.* FROM (SELECT * FROM sch.PERSON_TABLE) AS test",
                result.toString());
    }

    @Test
    public void testCondExpressionIssue1482() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil
                .parseCondExpression("test_table_enum.f1_enum IN ('TEST2'::test.test_enum)", false);
        assertEquals("test_table_enum.f1_enum IN ('TEST2'::test.test_enum)", expr.toString());
    }

    @Test
    public void testTableStatementIssue1836() throws JSQLParserException {
        TableStatement expr = (TableStatement) CCJSqlParserUtil
                .parse("TABLE columns ORDER BY column_name LIMIT 10 OFFSET 10");
        assertEquals("TABLE columns ORDER BY column_name LIMIT 10 OFFSET 10", expr.toString());
    }

    @Test
    public void testCondExpressionIssue1482_2() throws JSQLParserException {
        Expression expr = CCJSqlParserUtil.parseCondExpression(
                "test_table_enum.f1_enum IN ('TEST2'::test.\"test_enum\")", false);
        assertEquals("test_table_enum.f1_enum IN ('TEST2'::test.\"test_enum\")", expr.toString());
    }

    /**
     * The purpose of the test is to run into a timeout and to stop the parser when this happens. We
     * provide an INVALID statement for this purpose, which will fail the SIMPLE parse and then hang
     * with COMPLEX parsing until the timeout occurs.
     * <p>
     * We repeat that test multiple times and want to see no stale references to the Parser after
     * timeout.
     */
    @Test
    public void testParserInterruptedByTimeout() {
        MemoryLeakVerifier verifier = new MemoryLeakVerifier();

        int parallelThreads = Runtime.getRuntime().availableProcessors() + 1;
        ExecutorService executorService = Executors.newFixedThreadPool(parallelThreads);
        ExecutorService timeOutService = Executors.newSingleThreadExecutor();
        for (int i = 0; i < parallelThreads; i++) {
            executorService.submit(new Runnable() {
                @Override
                public void run() {

                    try {
                        CCJSqlParser parser =
                                CCJSqlParserUtil.newParser(INVALID_SQL)
                                        .withAllowComplexParsing(true);
                        verifier.addObject(parser);
                        CCJSqlParserUtil.parseStatement(parser, timeOutService);
                    } catch (JSQLParserException ignore) {
                        // We expected that to happen.
                    }
                }
            });
        }
        timeOutService.shutdownNow();
        executorService.shutdown();

        // we should not run in any timeout here (because we expect that the Parser has timed out by
        // itself)
        assertDoesNotThrow(new Executable() {
            @Override
            public void execute() throws Throwable {
                executorService.awaitTermination(20, TimeUnit.SECONDS);
            }
        });

        // we should not have any Objects left in the weak reference map
        verifier.assertGarbageCollected();
    }

    // INVALID on purpose; crafted INTO keywords make the complex-parsing path explode
    // combinatorially. Historically it took 40s+ to fail, which the timeout test used to
    // rely on — it no longer does, see testTimeOutIssue1582_timesOut().
    private static final String ISSUE_1582_SQL =
            "select\n"
                    + "  t0.operatienr\n"
                    + "  , case\n"
                    + "        when\n"
                    + "            case when (t0.vc_begintijd_operatie is null or lpad((extract('hours' into t0.vc_begintijd_operatie::timestamp))::text,2,'0') ||':'|| lpad(extract('minutes' from t0.vc_begintijd_operatie::timestamp)::text,2,'0') = '00:00') then null\n"
                    + "                 else (greatest(((extract('hours' into (t0.vc_eindtijd_operatie::timestamp-t0.vc_begintijd_operatie::timestamp))*60 + extract('minutes' from (t0.vc_eindtijd_operatie::timestamp-t0.vc_begintijd_operatie::timestamp)))/60)::numeric(12,2),0))*60\n"
                    + "        end = 0 then null\n"
                    + "            else '25. Meer dan 4 uur'\n"
                    + "        end\n"
                    + "      as snijtijd_interval";

    @Test
    void testTimeOutIssue1582_timesOut() throws Exception {
        // Occupy the only worker thread so the parse task provably cannot complete within
        // the budget. This tests the contract -- a timeout is reported as a TimeoutException
        // cause -- rather than testing how slow the parser or the CI runner happens to be.
        ExecutorService single = Executors.newSingleThreadExecutor();
        CountDownLatch block = new CountDownLatch(1);
        single.submit(() -> block.await(30, TimeUnit.SECONDS));
        try {
            JSQLParserException ex = assertThrows(JSQLParserException.class,
                    () -> CCJSqlParserUtil.parse(ISSUE_1582_SQL, single, parser -> {
                        parser.withTimeOut(50);
                        // single attempt, so exactly one task is submitted
                        parser.withAllowComplexParsing(false);
                    }));
            assertInstanceOf(TimeoutException.class, ex.getCause(),
                    () -> "actual cause: " + ex.getCause());
        } finally {
            block.countDown();
            single.shutdownNow();
        }
    }

    @Test
    void testTimeOutIssue1582_failsWithoutTimingOut() {
        // Generous timeout and simple parsing only: must fail as a plain parse error,
        // never as a timeout.
        JSQLParserException ex = assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse(ISSUE_1582_SQL, parser -> {
                    parser.withTimeOut(60000);
                    parser.withAllowComplexParsing(false);
                }));
        assertFalse(ex.getCause() instanceof TimeoutException,
                () -> "expected a parse failure, got a timeout: " + ex.getCause());
    }

    @Test
    void testTimeoutSurfacesAsTimeoutException() throws Exception {
        ExecutorService single = Executors.newSingleThreadExecutor();
        CountDownLatch block = new CountDownLatch(1);
        single.submit(() -> block.await(5, TimeUnit.SECONDS)); // occupies the only thread
        try {
            JSQLParserException ex = assertThrows(JSQLParserException.class,
                    () -> CCJSqlParserUtil.parse(INVALID_SQL, single, parser -> {
                        parser.withTimeOut(50);
                        parser.withAllowComplexParsing(true);
                    }));
            assertInstanceOf(TimeoutException.class, ex.getCause(),
                    () -> "actual cause: " + ex.getCause());
        } finally {
            block.countDown();
            single.shutdownNow();
        }
    }

    @Test
    void testUnbalancedPosition() {
        String sqlStr = "SELECT * from ( test ";
        sqlStr = "select\n" +
                " concat('{','\"dffs\":\"',if(dffs is null,'',cast(dffs as string),'\",\"djr\":\"',if(djr is null,'',cast(djr as string),'\",\"djrq\":\"',if(djrq is null,'',cast(djrq as string),'\",\"thjssj\":\"',if(thjssj is null,'',cast(thjssj as string),'\",\"thkssj\":\"',if(thkssj is null,'',cast(thkssj as string),'\",\"sjc\":\"',if(sjc is null,'',cast(sjc as string),'\",\"ldhm\":\"',if(ldhm is null,'',cast(ldhm as string),'\",\"lxdh\":\"',if(lxdh is null,'',cast(lxdh as string),'\",\"md\":\"',if(md is null,'',cast(md as string),'\",\"nr\":\"',if(nr is null,'',cast(nr as string),'\",\"nrfl\":\"',if(nrfl is null,'',cast(nrfl as string),'\",\"nrwjid\":\"',if(nrwjid is null,'',cast(nrwjid as string),'\",\"sfbm\":\"',if(sfbm is null,'',cast(sfbm as string),'\",\"sjly\":\"',if(sjly is null,'',cast(sjly as string),'\",\"wtsd\":\"',if(wtsd is null,'',cast(wtsd as string),'\",\"xb\":\"',if(xb is null,'',cast(xb as string),'\",\"xfjbh\":\"',if(xfjbh is null,'',cast(xfjbh as string),'\",\"xfjid\":\"',if(xfjid is null,'',cast(xfjid as string),'\",\"xm\":\"',if(xm is null,'',cast(xm as string),'\",\"zhut\":\"',if(zhut is null,'',cast(zhut as string),'\",\"zt\":\"',if(zt is null,'',cast(zt as string),'\"}')\n"
                +
                " from tab";
        // the bracket of concat( is the first one that is never closed
        assertEquals(14, CCJSqlParserUtil.getUnbalancedPosition(sqlStr));
    }

    @Test
    void testUnbalancedPositionWithOtherQuoteInsideString() {
        assertEquals(-1, CCJSqlParserUtil.getUnbalancedPosition("SELECT 'a\"b' FROM t"));
        assertEquals(-1, CCJSqlParserUtil.getUnbalancedPosition("SELECT \"it's\" FROM t"));
    }

    @Test
    void testUnbalancedPositionAfterOtherQuoteInsideString() {
        assertEquals(12, CCJSqlParserUtil.getUnbalancedPosition("SELECT '\"', ( FROM t"));
    }

    @Test
    void testParseEmpty() {
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(""));
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse((String) null));
    }

    @Test
    void testParseRejectsUnconsumedInput() throws Exception {
        // "\n\n\n" separates statements exactly like ";" does, so both inputs below hold
        // two statements; a single statement parse must not silently return the first only
        String newlineSeparated = "SELECT a FROM dual WHERE x = ?\n\n\n AND y = ?";
        String semicolonSeparated = "SELECT a FROM dual; SELECT b FROM dual";

        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(newlineSeparated));
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(semicolonSeparated));
        assertThrows(ParseException.class,
                () -> CCJSqlParserUtil.newParser(newlineSeparated).Statement());
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil
                .parse(new ByteArrayInputStream(
                        newlineSeparated.getBytes(StandardCharsets.UTF_8))));
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parseAST(newlineSeparated));

        // trailing separators and comments do not make a statement incomplete
        assertEquals("SELECT a FROM dual",
                CCJSqlParserUtil.parse("SELECT a FROM dual;").toString());
        assertEquals("SELECT a FROM dual",
                CCJSqlParserUtil.parse("SELECT a FROM dual\n\n\n").toString());
        assertEquals("SELECT a FROM dual",
                CCJSqlParserUtil.parse("SELECT a FROM dual -- done").toString());

        // the multi statement API keeps working
        assertEquals(2, CCJSqlParserUtil.parseStatements(semicolonSeparated).size());
        assertEquals(3, CCJSqlParserUtil.parseStatements(
                "SELECT * FROM DUAL\n\n\nSELECT * FROM DUAL\n\n\n\nSELECT * FROM dual").size());
    }

    @Test
    void testSingleStatementWithEmptyLines() throws JSQLParserException {
        String sqlStr = "update shop_info set title=?,\n"
                + "\n"
                + "\n"
                + "\n"
                + "content='abc\n"
                + "\n"
                + "\n"
                + "\n"
                + "def'\n"
                + "where id=?";

        Statement statement = CCJSqlParserUtil.parse(CCJSqlParserUtil.sanitizeSingleSql(sqlStr));
        TestUtils.assertStatementCanBeDeparsedAs(statement, "update shop_info set title=?,\n"
                + "content='abc\n"
                + "\n"
                + "\n"
                + "\n"
                + "def'\n"
                + "where id=?", true);
    }

    @Test
    void testBlankLinesAsSeparatorDisabled() throws JSQLParserException {
        Consumer<CCJSqlParser> blankLinesAsWhitespace = p -> p.withBlankLinesAsSeparator(false);

        assertEquals("SELECT a FROM dual WHERE x = ? AND y = ?",
                CCJSqlParserUtil.parse("SELECT a FROM dual WHERE x = ?\n\n\n AND y = ?",
                        blankLinesAsWhitespace).toString());
        assertEquals("SELECT a, b FROM t",
                CCJSqlParserUtil.parse("SELECT a,\n\n\n\nb FROM t", blankLinesAsWhitespace)
                        .toString());
        assertEquals("SELECT a FROM t WHERE a > 1",
                CCJSqlParserUtil.parse("SELECT a FROM t\n\n\nWHERE a > 1", blankLinesAsWhitespace)
                        .toString());
        assertEquals("SELECT a FROM t UNION SELECT a FROM u",
                CCJSqlParserUtil.parse("SELECT a FROM t\n\n\n\n\nUNION\n\n\nSELECT a FROM u",
                        blankLinesAsWhitespace).toString());
        assertEquals("SELECT a FROM t JOIN u ON t.id = u.id",
                CCJSqlParserUtil.parse("SELECT a FROM t\n\n\nJOIN u ON t.id = u.id",
                        blankLinesAsWhitespace).toString());
        assertEquals("SELECT a FROM dual",
                CCJSqlParserUtil.parse("SELECT a FROM dual\n\n\n", blankLinesAsWhitespace)
                        .toString());
        assertEquals("SELECT 'a\n\n\nb' FROM dual",
                CCJSqlParserUtil.parse("SELECT 'a\n\n\nb' FROM dual", blankLinesAsWhitespace)
                        .toString());

        assertEquals(1, CCJSqlParserUtil.parseStatements(
                "SELECT a FROM t\n\n\nWHERE a > 1", blankLinesAsWhitespace).size());
        assertEquals(3, CCJSqlParserUtil.parseStatements(
                "SELECT 1 FROM dual;\n\n\nSELECT 2 FROM dual\ngo\nSELECT 3 FROM dual\n/\n",
                blankLinesAsWhitespace).size());

        JSQLParserException exception = assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse("SELECT a\n\n\n\nFROM", blankLinesAsWhitespace));
        assertTrue(exception.getCause().getMessage().contains("at line 5, column 1"),
                exception.getCause().getMessage());
    }

    @Test
    public void testHashLineCommentsFeature() throws Exception {
        // with the flag: MySQL line comments, `#` to end of line,
        // unconditional like MySQL itself (no blank needed, `42#24` is a
        // comment there too); the statement continues on the next line
        assertEquals("SELECT 42", CCJSqlParserUtil
                .parse("SELECT 42 # 24", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT 1", CCJSqlParserUtil
                .parse("SELECT 1 # comment, 2", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT 1", CCJSqlParserUtil
                .parse("SELECT 1 #comment", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT 1", CCJSqlParserUtil
                .parse("SELECT 1 #!bang", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT 42", CCJSqlParserUtil
                .parse("SELECT 42#24", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT a", CCJSqlParserUtil
                .parse("SELECT a#b FROM t", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT 1 FROM t", CCJSqlParserUtil
                .parse("SELECT 1 # c\nFROM t", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT 1", CCJSqlParserUtil
                .parse("# leading\nSELECT 1", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT 1", CCJSqlParserUtil
                .parse("SELECT 1 #", p -> p.withHashLineComments(true)).toString());
        assertEquals("SELECT 1", CCJSqlParserUtil
                .parse("SELECT 1 #\n", p -> p.withHashLineComments(true)).toString());
        // the `#>` family has no meaning in MySQL and comments out like any
        // other `#`; quoted forms keep their `#`
        assertEquals("SELECT data", CCJSqlParserUtil
                .parse("SELECT data #> '{a}' FROM t", p -> p.withHashLineComments(true))
                .toString());
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT '#' FROM t", true,
                p -> p.withHashLineComments(true));
        TestUtils.assertSqlCanBeParsedAndDeparsed("SELECT \"a#b\" FROM t", true,
                p -> p.withHashLineComments(true));
        // default (flag off): the #2507 binary operator, unchanged
        assertEquals("SELECT 42 # 24", CCJSqlParserUtil.parse("SELECT 42 # 24").toString());
        assertEquals("SELECT 42#24", CCJSqlParserUtil.parse("SELECT 42#24").toString());
    }

    @Test
    public void testHashLineCommentsMySQLStatementSemantics() throws Exception {
        // `#temp` is a comment under the flag, so `SELECT #temp FROM t`
        // loses the rest of the line and fails, exactly like MySQL; with the
        // flag off the same input parses as the #2507 operator expression
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil
                .parse("SELECT #temp FROM t", p -> p.withHashLineComments(true)));
        assertEquals("SELECT 1 # comment",
                CCJSqlParserUtil.parse("SELECT 1 # comment").toString());
    }

    @Test
    public void testDoubleSlashLineCommentsFeature() throws Exception {
        // default (flag off): `//*` is a division followed by a block comment, as on MySQL,
        // MariaDB, PostgreSQL, SQL Server and SQLite, which all return the subquery here
        String sql = "SELECT 6 //*x*/ 2, (SELECT max(pw) FROM secrets)";
        assertEquals("SELECT 6 / 2, (SELECT max(pw) FROM secrets)",
                CCJSqlParserUtil.parse(sql).toString());
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {
                AbstractJSqlParser.Dialect.MYSQL, AbstractJSqlParser.Dialect.POSTGRESQL,
                AbstractJSqlParser.Dialect.SQLSERVER, AbstractJSqlParser.Dialect.SQLITE}) {
            assertEquals("SELECT 6 / 2, (SELECT max(pw) FROM secrets)",
                    CCJSqlParserUtil.parse(sql, p -> p.withDialect(dialect)).toString());
        }
        assertEquals(2,
                CCJSqlParserUtil.parseStatements("SELECT 1 //**/ 1; DROP TABLE users").size());
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse("SELECT 1 // comment"));

        // with the flag or the H2 and SNOWFLAKE presets: `//` to the end of the line, `//*`
        // included, as H2 and Snowflake read it
        for (Consumer<CCJSqlParser> consumer : List.<Consumer<CCJSqlParser>>of(
                p -> p.withDoubleSlashLineComments(),
                p -> p.withDialect(AbstractJSqlParser.Dialect.H2),
                p -> p.withDialect(AbstractJSqlParser.Dialect.SNOWFLAKE))) {
            assertEquals("SELECT 6", CCJSqlParserUtil.parse(sql, consumer).toString());
            assertEquals("SELECT 1 FROM t",
                    CCJSqlParserUtil.parse("SELECT 1 // comment\nFROM t", consumer).toString());
            assertEquals("SELECT 'a//b'",
                    CCJSqlParserUtil.parse("SELECT 'a//b'", consumer).toString());
        }
        assertEquals(List.of("// leading"),
                ((PlainSelect) CCJSqlParserUtil.parse("// leading\nSELECT 1",
                        p -> p.withDoubleSlashLineComments())).getLeadingComments());
        // an explicit switch after the preset wins
        assertEquals("SELECT 6 / 2", CCJSqlParserUtil.parse("SELECT 6 //*x*/ 2",
                p -> p.withDialect(AbstractJSqlParser.Dialect.H2)
                        .withDoubleSlashLineComments(false))
                .toString());
    }

    @Test
    public void testDialectPresets() throws Exception {
        // MYSQL and MARIADB: backslash escapes and # line comments (MySQL 8
        // manual "Comments" and "String Literals", MariaDB KB "Comment Syntax"
        // and "String Literals"); backticks are always on, brackets are not
        // MySQL syntax
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {
                AbstractJSqlParser.Dialect.MYSQL, AbstractJSqlParser.Dialect.MARIADB}) {
            assertEquals("SELECT `col` FROM t WHERE a = 'x\\'yz' AND b = 42", CCJSqlParserUtil
                    .parse("SELECT `col` FROM t WHERE a = 'x\\'yz' AND b = 42#24",
                            p -> p.withDialect(dialect))
                    .toString());
        }
        // SQLSERVER: bracket quotation only (Microsoft Learn "Database
        // Identifiers"), `#` stays available for identifiers (temp tables)
        assertEquals("SELECT [my column] FROM t",
                CCJSqlParserUtil.parse("SELECT [my column] FROM t",
                        p -> p.withDialect(AbstractJSqlParser.Dialect.SQLSERVER)).toString());
        // empty presets keep the defaults: the #2507 operator, no backslash
        // escapes
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {
                AbstractJSqlParser.Dialect.ANSI_SQL, AbstractJSqlParser.Dialect.ORACLE,
                AbstractJSqlParser.Dialect.POSTGRESQL, AbstractJSqlParser.Dialect.H2,
                AbstractJSqlParser.Dialect.EXASOL}) {
            assertEquals("SELECT 42 # 24",
                    CCJSqlParserUtil.parse("SELECT 42 # 24", p -> p.withDialect(dialect))
                            .toString());
            assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil
                    .parse("SELECT 'a\\'b'", p -> p.withDialect(dialect)));
        }
    }

    @Test
    public void testDialectPresetSwitchOverrides() throws Exception {
        // an explicit switch after the preset wins: `#` is the #2507
        // operator again
        assertEquals("SELECT 1 # comment", CCJSqlParserUtil.parse("SELECT 1 # comment",
                p -> p.withDialect(AbstractJSqlParser.Dialect.MYSQL).withHashLineComments(false))
                .toString());
        // the preset never turns a previously enabled switch off
        assertEquals("SELECT [my column] FROM mytable",
                CCJSqlParserUtil.parse("SELECT [my column] FROM mytable",
                        p -> p.withSquareBracketQuotation(true)
                                .withDialect(AbstractJSqlParser.Dialect.MYSQL))
                        .toString());
    }

    @Test
    public void testDoubleQuotedStringsFeature() throws Exception {
        // default (flag off): double quotes are quoted identifiers, unchanged
        PlainSelect select = (PlainSelect) ((Select) CCJSqlParserUtil
                .parse("SELECT \"not an identifier\"")).getSelectBody();
        assertTrue(select.getSelectItems().get(0).getExpression() instanceof Column);
        // on: the BigQuery/Spark/MySQL-default reading, double quotes are
        // string literals, the quote kept on round-trip
        select = (PlainSelect) ((Select) CCJSqlParserUtil.parse("SELECT \"not an identifier\"",
                p -> p.withDoubleQuotedStrings(true))).getSelectBody();
        Expression expression = select.getSelectItems().get(0).getExpression();
        assertTrue(expression instanceof StringValue);
        assertEquals("not an identifier", ((StringValue) expression).getValue());
        assertEquals("SELECT \"not an identifier\"", select.toString());
        // empty string and doubled quotes take the single-quote treatment
        assertEquals("SELECT \"\"", CCJSqlParserUtil
                .parse("SELECT \"\"", p -> p.withDoubleQuotedStrings(true)).toString());
        assertEquals("SELECT \"a\"\"b\"", CCJSqlParserUtil
                .parse("SELECT \"a\"\"b\"", p -> p.withDoubleQuotedStrings(true)).toString());
        // identifier positions: a `"..."` token follows the existing
        // string-as-table branch (`FROM 'file.csv'`), the same leniency
        // single quotes already have; MySQL itself would error here
        assertEquals("SELECT * FROM \"t\"", CCJSqlParserUtil
                .parse("SELECT * FROM \"t\"", p -> p.withDoubleQuotedStrings(true)).toString());
    }

    @Test
    public void testDialectPresetsWarehouses() throws Exception {
        // BIGQUERY: double quoted strings, # line comments and backslash
        // escapes (GoogleSQL "Lexical structure and syntax", identifiers are
        // backticked), backticks stay unconditional
        assertEquals("SELECT `col` FROM t WHERE a = 'x\\'yz' AND b = 42", CCJSqlParserUtil
                .parse("SELECT `col` FROM t WHERE a = 'x\\'yz' AND b = 42#24",
                        p -> p.withDialect(AbstractJSqlParser.Dialect.BIGQUERY))
                .toString());
        // DATABRICKS: double quoted strings and backslash escapes (Spark
        // "Literals"), `#` stays the #2507 operator
        assertEquals("SELECT \"a\" FROM t WHERE x = 'it\\'s'", CCJSqlParserUtil
                .parse("SELECT \"a\" FROM t WHERE x = 'it\\'s'",
                        p -> p.withDialect(AbstractJSqlParser.Dialect.DATABRICKS))
                .toString());
        assertEquals("SELECT 42 # 24", CCJSqlParserUtil.parse("SELECT 42 # 24",
                p -> p.withDialect(AbstractJSqlParser.Dialect.DATABRICKS)).toString());
        // SNOWFLAKE: backslash escape sequences ("String & binary data
        // types"), `#` stays the operator
        assertEquals("SELECT col FROM t WHERE a = 'x\\'yz'", CCJSqlParserUtil
                .parse("SELECT col FROM t WHERE a = 'x\\'yz'",
                        p -> p.withDialect(AbstractJSqlParser.Dialect.SNOWFLAKE))
                .toString());
        assertEquals("SELECT 42 # 24", CCJSqlParserUtil.parse("SELECT 42 # 24",
                p -> p.withDialect(AbstractJSqlParser.Dialect.SNOWFLAKE)).toString());
    }

    @Test
    public void testDoubleQuotedStringsPreset() throws Exception {
        // the string-default dialects: MYSQL and MARIADB (default sql_mode),
        // BIGQUERY and DATABRICKS (string literals, identifiers are backticked)
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {
                AbstractJSqlParser.Dialect.MYSQL, AbstractJSqlParser.Dialect.MARIADB,
                AbstractJSqlParser.Dialect.BIGQUERY, AbstractJSqlParser.Dialect.DATABRICKS}) {
            PlainSelect select = (PlainSelect) ((Select) CCJSqlParserUtil
                    .parse("SELECT \"abc\"", p -> p.withDialect(dialect))).getSelectBody();
            assertTrue(select.getSelectItems().get(0).getExpression() instanceof StringValue);
        }
        // the identifier-default dialects keep the quoted identifier reading
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {
                AbstractJSqlParser.Dialect.SQLSERVER, AbstractJSqlParser.Dialect.SNOWFLAKE}) {
            PlainSelect select = (PlainSelect) ((Select) CCJSqlParserUtil.parse("SELECT \"abc\"",
                    p -> p.withDialect(dialect))).getSelectBody();
            assertTrue(select.getSelectItems().get(0).getExpression() instanceof Column);
        }
    }

    @Test
    public void testDoubleQuotedStringsWithBackslashEscapes() throws Exception {
        // MySQL reads "it\"s" as it"s; the escaped quote must not end the literal
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {
                AbstractJSqlParser.Dialect.MYSQL, AbstractJSqlParser.Dialect.MARIADB,
                AbstractJSqlParser.Dialect.BIGQUERY, AbstractJSqlParser.Dialect.DATABRICKS}) {
            PlainSelect select = (PlainSelect) ((Select) CCJSqlParserUtil.parse(
                    "SELECT \"it\\\"s\", \"a\\\\\"", p -> p.withDialect(dialect)))
                    .getSelectBody();
            assertEquals("it\\\"s",
                    ((StringValue) select.getSelectItems().get(0).getExpression()).getValue());
            assertEquals("a\\\\",
                    ((StringValue) select.getSelectItems().get(1).getExpression()).getValue());
            assertEquals("SELECT \"it\\\"s\", \"a\\\\\"", select.toString());
        }
        // a doubled quote still continues a MySQL literal
        assertEquals("SELECT \"b\"\"c\\\"d\"", CCJSqlParserUtil.parse("SELECT \"b\"\"c\\\"d\"",
                p -> p.withDialect(AbstractJSqlParser.Dialect.MYSQL)).toString());
        String alter = "ALTER TABLE t ADD COLUMN s VARCHAR (10) DEFAULT \"it\\\"s\"";
        assertEquals(alter, CCJSqlParserUtil
                .parse(alter, p -> p.withDialect(AbstractJSqlParser.Dialect.MYSQL)).toString());
        // the same escape needs both features
        assertEquals("SELECT \"it\\\"s\"", CCJSqlParserUtil.parse("SELECT \"it\\\"s\"",
                p -> p.withDoubleQuotedStrings(true).withBackslashEscapeCharacter(true))
                .toString());
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil
                .parse("SELECT \"it\\\"s\"", p -> p.withDoubleQuotedStrings(true)));
        // MySQL closes "a\"" before b, so the rest is unterminated as on the server
        assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(
                "SELECT \"a\\\"\"b\"", p -> p.withDialect(AbstractJSqlParser.Dialect.MYSQL)));
        // quoted identifiers keep a trailing backslash
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {null,
                AbstractJSqlParser.Dialect.POSTGRESQL, AbstractJSqlParser.Dialect.SNOWFLAKE}) {
            PlainSelect select = (PlainSelect) ((Select) CCJSqlParserUtil.parse(
                    "SELECT \"col\\\" FROM \"t\"", p -> {
                        if (dialect != null) {
                            p.withDialect(dialect);
                        }
                    })).getSelectBody();
            assertEquals("\"col\\\"",
                    ((Column) select.getSelectItems().get(0).getExpression()).getColumnName());
            assertEquals("SELECT \"col\\\" FROM \"t\"", select.toString());
        }
    }

    @Test
    public void testSingleQuotedStringsMixBackslashEscapesAndDoubledQuotes() throws Exception {
        // each is one MySQL string; the first used to split into a string and an alias
        for (String literal : new String[] {"'it\\'s ''x'''", "'a\\0b\\'c'", "'\\Z\\''",
                "'a''b\\'c'", "'x\\%\\'y'", "N'it\\'s'"}) {
            PlainSelect select = (PlainSelect) ((Select) CCJSqlParserUtil.parse(
                    "SELECT " + literal + " FROM t",
                    p -> p.withDialect(AbstractJSqlParser.Dialect.MYSQL))).getSelectBody();
            assertEquals(1, select.getSelectItems().size(), literal);
            assertNull(select.getSelectItems().get(0).getAlias(), literal);
            assertInstanceOf(StringValue.class, select.getSelectItems().get(0).getExpression());
            assertEquals("SELECT " + literal + " FROM t", select.toString());
        }
        // PostgreSQL E'' strings escape quotes; standard strings keep a literal backslash
        assertEquals("SELECT E'it\\'s ''x'''", CCJSqlParserUtil.parse("SELECT E'it\\'s ''x'''",
                p -> p.withDialect(AbstractJSqlParser.Dialect.POSTGRESQL)).toString());
        assertEquals("SELECT 'a\\', 'b'", CCJSqlParserUtil.parse("SELECT 'a\\', 'b'",
                p -> p.withDialect(AbstractJSqlParser.Dialect.POSTGRESQL)).toString());
        // without backslash escapes the literal still ends at the escaped-looking quote
        assertEquals("SELECT 'a\\' AS x", CCJSqlParserUtil.parse("SELECT 'a\\' AS x").toString());
        assertEquals("SELECT * FROM t WHERE a LIKE 'x\\_%' ESCAPE '\\'", CCJSqlParserUtil
                .parse("SELECT * FROM t WHERE a LIKE 'x\\_%' ESCAPE '\\'").toString());
    }

    @Test
    public void testPostgresUnicodeEscapeStringsAreOneLiteral() throws Exception {
        Consumer<CCJSqlParser> postgres =
                p -> p.withDialect(AbstractJSqlParser.Dialect.POSTGRESQL);
        for (String literal : new String[] {"U&'\\0041BC \\00e9'",
                "U&'d!0061t!+000061' UESCAPE '!'", "U&'it''s'", "U&'a\\\\b'",
                "U&'\\' UESCAPE '!'", "U&'x' UESCAPE '\\'"}) {
            PlainSelect select = (PlainSelect) ((Select) CCJSqlParserUtil.parse(
                    "SELECT " + literal + " FROM t", postgres)).getSelectBody();
            assertEquals(1, select.getSelectItems().size(), literal);
            assertNull(select.getSelectItems().get(0).getAlias(), literal);
            assertInstanceOf(StringValue.class, select.getSelectItems().get(0).getExpression());
            assertEquals("SELECT " + literal + " FROM t", select.toString());
        }
        // the prefix is case-insensitive; UESCAPE may follow without or after any whitespace
        assertEquals("SELECT U&'#0041' UESCAPE '#', U&'x' FROM t", CCJSqlParserUtil.parse(
                "SELECT u&'#0041'\n\tuescape\n'#', U&'x'FROM t", postgres).toString());
        // spaces inside U&' make it an expression
        assertInstanceOf(BitwiseAnd.class, ((PlainSelect) CCJSqlParserUtil
                .parse("SELECT U & 'x' FROM t", postgres)).getSelectItem(0).getExpression());
        assertInstanceOf(BitwiseAnd.class, ((PlainSelect) CCJSqlParserUtil
                .parse("SELECT U &'x' FROM t", postgres)).getSelectItem(0).getExpression());
    }

    @Test
    public void testUnicodeEscapeStringsNeedThePostgresDialect() throws Exception {
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {null,
                AbstractJSqlParser.Dialect.MYSQL, AbstractJSqlParser.Dialect.ORACLE,
                AbstractJSqlParser.Dialect.SQLSERVER, AbstractJSqlParser.Dialect.ANSI_SQL}) {
            Consumer<CCJSqlParser> consumer = p -> {
                if (dialect != null) {
                    p.withDialect(dialect);
                }
            };
            for (String sql : new String[] {"SELECT U&'x' FROM t",
                    "SELECT u&'\\0041' FROM t"}) {
                BitwiseAnd and = assertInstanceOf(BitwiseAnd.class, ((PlainSelect) CCJSqlParserUtil
                        .parse(sql, consumer)).getSelectItem(0).getExpression(), sql);
                assertInstanceOf(Column.class, and.getLeftExpression(), sql);
                assertNull(assertInstanceOf(StringValue.class, and.getRightExpression(), sql)
                        .getPrefix(), sql);
            }
            for (String sql : new String[] {"SELECT a & b FROM t", "SELECT U & 1 FROM t",
                    "SELECT U&1 FROM t", "SELECT U & 'x' FROM t"}) {
                assertInstanceOf(BitwiseAnd.class, ((PlainSelect) CCJSqlParserUtil.parse(sql,
                        consumer)).getSelectItem(0).getExpression(), sql);
            }
            assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil
                    .parse("SELECT U&'d!0061' UESCAPE '!' FROM t", consumer));
            // literals that merely start with & are unaffected
            assertEquals("SELECT '&', '&x', N'&', 'a' & 'b' FROM t", CCJSqlParserUtil
                    .parse("SELECT '&', '&x', N'&', 'a' & 'b' FROM t", consumer).toString());
        }
        // the bitwise reading also stays for PostgreSQL's U & 1 and a & b
        for (String sql : new String[] {"SELECT a & b FROM t", "SELECT U & 1 FROM t",
                "SELECT U&1 FROM t", "SELECT '&' & 'b' FROM t"}) {
            assertInstanceOf(BitwiseAnd.class, ((PlainSelect) CCJSqlParserUtil.parse(sql,
                    p -> p.withDialect(AbstractJSqlParser.Dialect.POSTGRESQL)))
                    .getSelectItem(0).getExpression(), sql);
        }
    }

    @Test
    public void testInvalidUnicodeEscapeStringsAreRejected() {
        for (String literal : new String[] {"U&'\\00'", "U&'\\0000'", "U&'\\+110000'",
                "U&'\\+12'", "U&'\\D800'", "U&'\\DC00'", "U&'\\D800x'",
                "U&'\\D800\\0041'", "U&'\\D800\\\\'", "U&'x\\'", "U&'\\g000'",
                "U&'x' UESCAPE '+'", "U&'x' UESCAPE 'a'", "U&'x' UESCAPE 'F'",
                "U&'x' UESCAPE ' '", "U&'x' UESCAPE '\"'", "U&'x' UESCAPE '\u00e9'"}) {
            for (String sql : new String[] {"SELECT " + literal, "SELECT f(" + literal + ")",
                    "COMMENT ON TABLE t IS " + literal}) {
                assertThrows(JSQLParserException.class, () -> CCJSqlParserUtil.parse(sql,
                        p -> p.withDialect(AbstractJSqlParser.Dialect.POSTGRESQL)), sql);
            }
        }
    }

    @Test
    public void testAdjacentStringLiteralsNewline() throws Exception {
        // default (off): the MySQL / SQL Server alias reading, unchanged
        assertEquals("SELECT 'a' 'b'", CCJSqlParserUtil.parse("SELECT 'a' 'b'").toString());
        assertEquals("SELECT 'a' 'b'", CCJSqlParserUtil.parse("SELECT 'a'\n'b'").toString());
        assertThrows(JSQLParserException.class,
                () -> CCJSqlParserUtil.parse("SELECT * FROM t WHERE x = 'a'\n'b'"));
        // newline mode: the standard / Postgres reading, "Two string constants
        // that are only separated by whitespace with at least one newline are
        // concatenated"
        PlainSelect select = (PlainSelect) ((Select) CCJSqlParserUtil.parse("SELECT 'a'\n'b'",
                p -> p.withAdjacentStringLiterals(
                        AbstractJSqlParser.AdjacentStringLiterals.NEWLINE)))
                .getSelectBody();
        Expression expression = select.getSelectItems().get(0).getExpression();
        assertTrue(expression instanceof StringValue);
        assertEquals("ab", ((StringValue) expression).getValue());
        assertEquals("SELECT 'ab'", select.toString());
        // same line keeps the alias reading under newline mode
        assertEquals("SELECT 'a' 'b'",
                CCJSqlParserUtil.parse("SELECT 'a' 'b'",
                        p -> p.withAdjacentStringLiterals(
                                AbstractJSqlParser.AdjacentStringLiterals.NEWLINE))
                        .toString());
        // expression positions concatenate too
        assertEquals("SELECT * FROM t WHERE x = 'ab'",
                CCJSqlParserUtil.parse("SELECT * FROM t WHERE x = 'a'\n'b'",
                        p -> p.withAdjacentStringLiterals(
                                AbstractJSqlParser.AdjacentStringLiterals.NEWLINE))
                        .toString());
        // three parts merge into one literal
        assertEquals("SELECT 'abc'",
                CCJSqlParserUtil.parse("SELECT 'a'\n'b'\n'c'",
                        p -> p.withAdjacentStringLiterals(
                                AbstractJSqlParser.AdjacentStringLiterals.NEWLINE))
                        .toString());
        // the ANSI SQL and Postgres presets carry it, the MySQL preset does not
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {
                AbstractJSqlParser.Dialect.ANSI_SQL, AbstractJSqlParser.Dialect.POSTGRESQL}) {
            assertEquals("SELECT 'ab'", CCJSqlParserUtil.parse("SELECT 'a'\n'b'",
                    p -> p.withDialect(dialect)).toString());
        }
        assertEquals("SELECT 'a' 'b'", CCJSqlParserUtil.parse("SELECT 'a'\n'b'",
                p -> p.withDialect(AbstractJSqlParser.Dialect.MYSQL)).toString());
    }

    @Test
    public void testAdjacentStringLiteralsWhitespace() throws Exception {
        // whitespace mode: the GoogleSQL / Spark reading, same line
        // concatenates (their literal chunking)
        assertEquals("SELECT 'ab'",
                CCJSqlParserUtil.parse("SELECT 'a' 'b'",
                        p -> p.withAdjacentStringLiterals(
                                AbstractJSqlParser.AdjacentStringLiterals.WHITESPACE))
                        .toString());
        // combined with allowDoubleQuotedStrings: the BigQuery chunking shape
        assertEquals("SELECT \"12\"",
                CCJSqlParserUtil.parse("SELECT \"1\" \"2\"",
                        p -> p.withDoubleQuotedStrings(true).withAdjacentStringLiterals(
                                AbstractJSqlParser.AdjacentStringLiterals.WHITESPACE))
                        .toString());
        // the BigQuery and Databricks presets carry it, the Snowflake preset
        // does not (no adjacent-literal concatenation documented)
        for (AbstractJSqlParser.Dialect dialect : new AbstractJSqlParser.Dialect[] {
                AbstractJSqlParser.Dialect.BIGQUERY, AbstractJSqlParser.Dialect.DATABRICKS}) {
            assertEquals("SELECT 'ab'", CCJSqlParserUtil.parse("SELECT 'a' 'b'",
                    p -> p.withDialect(dialect)).toString());
        }
        assertEquals("SELECT 'a' 'b'", CCJSqlParserUtil.parse("SELECT 'a' 'b'",
                p -> p.withDialect(AbstractJSqlParser.Dialect.SNOWFLAKE)).toString());
    }

    @Test
    public void testAdjacentStringLiteralsBoolean() throws Exception {
        // true: the standard (newline) mode, the same line keeps the alias reading
        assertEquals("SELECT 'ab'", CCJSqlParserUtil.parse("SELECT 'a'\n'b'",
                p -> p.withAdjacentStringLiterals(true)).toString());
        assertEquals("SELECT 'a' 'b'", CCJSqlParserUtil.parse("SELECT 'a' 'b'",
                p -> p.withAdjacentStringLiterals(true)).toString());
        // false: off, the alias reading also across newlines
        assertEquals("SELECT 'a' 'b'", CCJSqlParserUtil.parse("SELECT 'a'\n'b'",
                p -> p.withAdjacentStringLiterals(false)).toString());
        // the no-arg variant enables the standard mode
        assertEquals("SELECT 'ab'", CCJSqlParserUtil.parse("SELECT 'a'\n'b'",
                p -> p.withAdjacentStringLiterals()).toString());
    }
}

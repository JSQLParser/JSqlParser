/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.AnalyticExpression;
import net.sf.jsqlparser.expression.CaseExpression;
import net.sf.jsqlparser.expression.CastExpression;
import net.sf.jsqlparser.expression.ConnectByPriorOperator;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.create.sequence.CreateSequence;
import net.sf.jsqlparser.statement.select.PlainSelect;
import org.junit.jupiter.api.Test;

/**
 * Every object a parse returns that implements {@link ASTNodeAccess} maps back to its source text.
 * Its node spans at least one character, inside the range of the object that holds it. No two
 * ranges in a statement partly overlap, and the text of an expression's range parses to that
 * expression again. The model is walked through its getters, over the SQL files of the test
 * resources.
 */
public class ASTNodeCoverageTest {
    private static final Path CORPUS = Paths.get("src/test/resources");

    @Test
    public void testEveryParsedNodeMapsBackToItsSource() throws IOException {
        Map<String, String> problems = new TreeMap<>();
        for (Path file : sqlFiles()) {
            String sql = Files.readString(file);
            Object statements;
            try {
                // a statement the parser rejects leaves the rest of its file to check, and the
                // Oracle tests parse in the dialect they are written in
                boolean oracle = file.toString().contains("oracle-tests");
                statements = CCJSqlParserUtil.parseStatements(sql, parser -> {
                    parser.withErrorRecovery();
                    if (oracle) {
                        parser.withDialect(AbstractJSqlParser.Dialect.ORACLE);
                    }
                });
            } catch (JSQLParserException e) {
                // the corpus also holds SQL the parser rejects
                continue;
            }
            new Walk(file.toString(), sql, problems).check(statements);
        }
        assertThat(problems).isEmpty();
    }

    @Test
    public void testRangesOfStatementsClausesAndTypes() throws JSQLParserException {
        String sql = "WITH t AS (SELECT 1) SELECT * FROM t;";
        assertSpans("WITH t AS (SELECT 1) SELECT * FROM t", sql, (ASTNodeAccess) statement(sql));

        sql = "UPDATE t SET a = 1 WHERE b = 2";
        assertSpans(sql, sql, (ASTNodeAccess) statement(sql));

        sql = "SELECT /*+ INDEX(t i) */ a FROM t";
        assertSpans("/*+ INDEX(t i) */", sql, ((PlainSelect) statement(sql)).getOracleHint());

        sql = "SELECT CASE WHEN a = 1 THEN 'x' END, CAST(a AS DECIMAL(10, 2)), s.t.c,"
                + " ROW_NUMBER() OVER (PARTITION BY a ORDER BY b), SUBSTRING(a FROM 2 FOR 3)"
                + " FROM t ORDER BY a DESC NULLS LAST";
        PlainSelect select = (PlainSelect) statement(sql);
        assertSpans("WHEN a = 1 THEN 'x'", sql,
                ((CaseExpression) item(select, 0)).getWhenClauses().get(0));
        assertSpans("DECIMAL(10, 2)", sql, ((CastExpression) item(select, 1)).getColDataType());
        assertSpans("s.t", sql, ((Column) item(select, 2)).getTable());
        assertSpans("PARTITION BY a", sql,
                (ASTNodeAccess) ((AnalyticExpression) item(select, 3))
                        .getPartitionExpressionList());
        // the list prints the parentheses of its function
        assertSpans("(a FROM 2 FOR 3)", sql, ((Function) item(select, 4)).getNamedParameters());
        assertSpans("a DESC NULLS LAST", sql, select.getOrderByElements().get(0));

        sql = "SELECT * FROM a, b WHERE a.id(+) = b.id";
        assertSpans("a.id(+)", sql,
                ((EqualsTo) ((PlainSelect) statement(sql)).getWhere()).getLeftExpression());

        sql = "SELECT id FROM t LIMIT 5 BY id";
        assertSpans("LIMIT 5 BY id", sql, ((PlainSelect) statement(sql)).getLimitBy());

        sql = "CREATE SEQUENCE s INCREMENT BY 1 OWNED BY t.c";
        assertSpans("s INCREMENT BY 1 OWNED BY t.c", sql,
                ((CreateSequence) statement(sql)).getSequence());

        sql = "SELECT 'a'\n'b'";
        Statement merged = CCJSqlParserUtil.parse(sql, parser -> parser.withAdjacentStringLiterals(
                AbstractJSqlParser.AdjacentStringLiterals.NEWLINE));
        assertSpans("'a'\n'b'", sql, item((PlainSelect) merged, 0));
    }

    @Test
    public void testTableRangeCoversItsAliasInEveryStatement() throws JSQLParserException {
        for (String sql : new String[] {"SELECT * FROM t AS x", "UPDATE t AS x SET a = 1",
                "UPDATE ONLY t AS x SET a = 1", "DELETE FROM t AS x WHERE a = 1",
                "INSERT INTO t AS x (a) VALUES (1)", "LOCK TABLES t AS x READ",
                "HANDLER t OPEN AS x",
                "SELECT * FROM t AS x MATCH_RECOGNIZE (ORDER BY a MEASURES 1 AS n PATTERN (b) DEFINE b AS a > 0)"}) {
            Walk walk = new Walk(sql, sql, new TreeMap<>());
            walk.check(statement(sql));
            assertThat(walk.problems).isEmpty();
            Table table = walk.ranges.stream().map(entry -> entry[1])
                    .filter(Table.class::isInstance).map(Table.class::cast)
                    .filter(candidate -> candidate.getAlias() != null).findFirst().orElseThrow();
            assertSpans(sql.contains("OPEN") ? "t OPEN AS x" : "t AS x", sql, table);
        }
    }

    @Test
    public void testRangesOfAliases() throws JSQLParserException {
        assertAliasSpans("SELECT 1 AS a FROM t", "AS a");
        assertAliasSpans("SELECT 1 FROM s.t x, (SELECT 1) AS \"y z\"", "x", "AS \"y z\"");
        assertAliasSpans("SELECT * FROM f() AS x(a, b INT)", "AS x(a, b INT)", "a", "b INT");
        assertAliasSpans("SELECT * FROM t LATERAL VIEW explode(c) x AS a, b", "x", "AS a, b", "a",
                "b");
        assertAliasSpans("SELECT * FROM a JOIN b USING (id) AS j", "AS j");
        assertAliasSpans("WITH x (a) AS (SELECT 1) SELECT * FROM x", "x");
        assertAliasSpans("WITH 1 + 1 AS x SELECT x", "x");
        assertAliasSpans("INSERT INTO t AS x (a) VALUES (1)", "AS x");
        assertAliasSpans("SELECT XMLFOREST(a AS b)", "AS b");
        assertAliasSpans("HANDLER t OPEN AS h", "AS h");
        // only PostgreSQL takes every keyword after AS
        String keyword = "SELECT 1 AS from";
        assertAliasSpans(CCJSqlParserUtil.parse(keyword,
                parser -> parser.withDialect(AbstractJSqlParser.Dialect.POSTGRESQL)), keyword,
                "AS from");
    }

    @Test
    public void testStatementsTheCorpusLacks() throws JSQLParserException {
        Map<String, String> problems = new TreeMap<>();
        for (String sql : new String[] {
                "WITH x AS (INSERT INTO t VALUES (1) RETURNING *) SELECT * FROM x",
                "WITH x AS (UPDATE t SET a = 1 RETURNING *) SELECT * FROM x",
                "WITH x AS (DELETE FROM t RETURNING *) SELECT * FROM x",
                "PREPARE TRANSACTION 'x'", "COMMIT PREPARED 'x'", "ROLLBACK PREPARED 'x'",
                "ROLLBACK WORK FORCE '1.2.3'", "XA START X'0a', B'01', 1 JOIN",
                "XA END 'x' SUSPEND FOR MIGRATE", "XA RECOVER CONVERT XID",
                "CREATE RESOURCE GROUP rg TYPE = USER VCPU = 0-3, 5 THREAD_PRIORITY = 10 ENABLE",
                "ALTER RESOURCE GROUP rg VCPU = 0 DISABLE FORCE",
                "SET RESOURCE GROUP rg FOR 14, 0x1F", "DROP RESOURCE GROUP rg FORCE",
                "CREATE SPATIAL REFERENCE SYSTEM 4120 NAME 'Greek' ORGANIZATION 'EPSG' IDENTIFIED BY 0x1018 DEFINITION 'x' DESCRIPTION 'd'",
                "DROP SPATIAL REFERENCE SYSTEM IF EXISTS 4120",
                "ALTER INSTANCE RELOAD TLS FOR CHANNEL mysql_admin NO ROLLBACK ON ERROR",
                "INSTALL PLUGIN p SONAME 'p.so'", "UNINSTALL PLUGIN p",
                "INSTALL COMPONENT 'file://c', 'file://d' SET GLOBAL c.v = 1 + 2, w = ON",
                "UNINSTALL COMPONENT 'file://c'",
                "CREATE SERVER 's' FOREIGN DATA WRAPPER mysql OPTIONS (HOST 'h', PORT 3306)",
                "ALTER SERVER s OPTIONS (PORT 0x10, SOCKET '/tmp/x')",
                "CREATE SCHEMA s CREATE TABLE t (a INT) CREATE VIEW v AS SELECT 1",
                "CREATE TABLE t AS EXECUTE p",
                "ALTER DEFAULT PRIVILEGES GRANT SELECT ON TABLES TO r",
                "IF a = 1 SELECT 1;",
                "BEGIN SELECT 1; END;",
                "DISCARD TEMPORARY", "LISTEN \"Ch 1\"", "UNLISTEN *",
                "ALTER RULE \"Rule 1\" ON s.t RENAME TO r2",
                "CREATE TYPE s.box3 (INPUT = s.box3_in, PASSEDBYVALUE, INTERNALLENGTH = - 1, "
                        + "ELEMENT = setof float8[], LIKE = t.a%TYPE, DEFAULT = E'x', x = extended)",
                "ALTER TYPE box3 SET (SEND = NONE, STORAGE = plain, x = +1.5, y = varchar(3))",
                "IMPORT FOREIGN SCHEMA r LIMIT TO (ONLY t1, s.t2 *) FROM SERVER s INTO l OPTIONS (a 'b')",
                "SHOW TRANSACTION ISOLATION LEVEL", "RESET SESSION AUTHORIZATION",
                "SHOW GLOBAL VARIABLES LIKE 'a%'",
                "SHOW STATUS WHERE Variable_name LIKE 'a%' AND Value > 0",
                "SHOW BINLOG EVENTS IN 'f' FROM 4 LIMIT 2, 3",
                "SHOW RELAYLOG EVENTS FROM 1.5 LIMIT 5 OFFSET a FOR CHANNEL 'c'",
                "SHOW GRANTS FOR 'u'@'h' USING r1, `r2`@`h`",
                "SHOW PROCEDURE CODE d.p", "SHOW PROFILE CPU, BLOCK IO FOR QUERY 2 LIMIT ?",
                "SHOW EXTENDED INDEXES IN t IN d WHERE Key_name = 'x'",
                "SHOW ENGINE 'innodb' STATUS", "SHOW TRIGGERS FROM d LIKE 't%'",
                "COPY s.t (a) TO STDOUT WITH NULL AS 'x' CSV FORCE QUOTE a, \"B\"",
                "COPY BINARY t FROM STDIN FREEZE ENCODING 'UTF8'",
                "COPY t FROM STDIN DELIMITER AS ';' CSV FORCE NOT NULL *",
                "VACUUM (VERBOSE, PARALLEL 2) ONLY s.t (a, b), u *",
                "VACUUM FULL FREEZE VERBOSE ANALYZE t",
                "ANALYZE VERBOSE t (a)",
                "ANALYZE (SKIP_LOCKED false)",
                "ANALYZE TABLE t UPDATE HISTOGRAM ON c WITH 8 BUCKETS AUTO UPDATE",
                "CLUSTER (VERBOSE) t USING i",
                "CLUSTER VERBOSE i ON t",
                "ANALYSE (\"verbose\", PARALLEL -1) t",
                "CHECKPOINT",
                "FLUSH LOCAL TABLES db1.t, s WITH READ LOCK",
                "FLUSH ERROR LOGS, RELAY LOGS FOR CHANNEL 'c1', STATUS",
                "KILL QUERY 1 + 2",
                "HANDLER db1.t OPEN AS h",
                "HANDLER h READ i1 >= (1, 2) WHERE a > 0 LIMIT 3 OFFSET 1",
                "HANDLER h CLOSE",
                "RESET PERSIST IF EXISTS max_connections",
                "DROP CAST IF EXISTS (int[] AS public.t) CASCADE",
                "DROP OPERATOR public.=== (integer, integer), ~ (NONE, bigint)",
                "DROP TRANSFORM FOR public.hstore LANGUAGE plpython3u",
                "CREATE CAST (int[] AS public.t) WITH FUNCTION s.f(IN a int[], text) AS ASSIGNMENT",
                "CREATE OR REPLACE TRANSFORM FOR public.hstore LANGUAGE plpython3u "
                        + "(TO SQL WITH FUNCTION g(internal), FROM SQL WITH FUNCTION s.f(internal))",
                "CREATE DEFAULT CONVERSION s.c FOR 'UTF8' TO E'LATIN1' FROM s.f",
                "ALTER CONVERSION s.c OWNER TO CURRENT_USER",
                "CREATE OPERATOR public.=== (FUNCTION = s.f, LEFTARG = int[], COMMUTATOR = <==>, "
                        + "NEGATOR = OPERATOR(s.!==), HASHES)",
                "ALTER OPERATOR s.@#@ (NONE, varchar(3)) SET (RESTRICT = NONE, JOIN = s.f, x = 1)",
                "ALTER OPERATOR + (int, int) OWNER TO u",
                "CREATE OPERATOR CLASS s.oc DEFAULT FOR TYPE varchar(3) USING gist FAMILY s.fam AS "
                        + "OPERATOR 1 s.< (int, int[]) FOR ORDER BY s.float_ops, OPERATOR 2 <=, "
                        + "FUNCTION 1 (int, text) s.f(IN a int, text), STORAGE double precision",
                "ALTER OPERATOR CLASS s.oc USING btree SET SCHEMA t",
                "CREATE OPERATOR FAMILY s.fam USING btree",
                "ALTER OPERATOR FAMILY s.fam USING btree ADD OPERATOR 1 < (int4, int2) FOR SEARCH, "
                        + "FUNCTION 1 (int4) cmp(int4, int2)",
                "ALTER OPERATOR FAMILY s.fam USING btree DROP OPERATOR 1 (int4, int2), "
                        + "FUNCTION 1 (varchar(3))",
                "CREATE OR REPLACE AGGREGATE s.agg (a int, VARIADIC b text[] ORDER BY c numeric(3, 1)) "
                        + "(SFUNC = s.f, STYPE = int[], SORTOP = <, INITCOND = '0', MSSPACE = 8)",
                "CREATE AGGREGATE agg (BASETYPE = varchar(3), SFUNC = f, STYPE = int)",
                "ALTER AGGREGATE s.agg (int, varchar(3)) RENAME TO agg2",
                "SELECT a FROM t AS x USE KEY (i1) FORCE INDEX FOR JOIN (i2, i3) WHERE a = 1",
                "SELECT a FROM t USE INDEX () JOIN s IGNORE INDEX FOR ORDER BY (i1) ON t.a = s.a",
                "UPDATE t USE INDEX (i1) IGNORE INDEX FOR ORDER BY (i2) SET a = 1",
                "SELECT WEIGHT_STRING('x' AS CHAR(3)), WEIGHT_STRING(a AS BINARY(4))",
                "INSERT INTO t (a, b) VALUES ROW(1, 2), ROW(3, 4)",
                "INSERT INTO t PARTITION (p0) (a) TABLE s",
                "INSERT INTO t () VALUES ()",
                "REPLACE INTO t () VALUES ()",
                "REPLACE INTO t (a, b) VALUES ROW(1, 2)",
                "DELETE FROM t1, t2 USING t1 INNER JOIN t2 INNER JOIN t3 WHERE t1.id = t2.id",
                "DELETE FROM t USING s JOIN u ON s.id = u.id, v WHERE t.id = s.id",
                "EXPLAIN ANALYZE FORMAT = TREE FOR SCHEMA s SELECT a FROM t",
                "EXPLAIN FORMAT = JSON INTO @'p' REPLACE INTO t VALUES (1)",
                "DESC FOR CONNECTION 0x1F",
                "PREPARE s FROM @'q'", "PREPARE s FROM 'SELECT ?'", "EXECUTE s USING @a, @'b'",
                "DROP PREPARE s", "DO 1 AS a, (SELECT 1)",
                "CHANGE REPLICATION SOURCE TO SOURCE_HOST = 'h', SOURCE_HEARTBEAT_PERIOD = 2.5,"
                        + " IGNORE_SERVER_IDS = (1, 2), PRIVILEGE_CHECKS_USER = 'u'@'%',"
                        + " SOURCE_TLS_CIPHERSUITES = NULL, GTID_ONLY = 1,"
                        + " REQUIRE_TABLE_PRIMARY_KEY_CHECK = OFF FOR CHANNEL 'c'",
                "CHANGE REPLICATION SOURCE TO IGNORE_SERVER_IDS = ()",
                "CHANGE REPLICATION FILTER REPLICATE_DO_DB = (d), REPLICATE_DO_TABLE = (d.t),"
                        + " REPLICATE_WILD_DO_TABLE = ('d.%'), REPLICATE_REWRITE_DB = ((a, b))",
                "START REPLICA SQL_THREAD UNTIL SOURCE_LOG_FILE = 'b', SOURCE_LOG_POS = 4"
                        + " USER = 'u' PASSWORD = 'p' FOR CHANNEL 'c'",
                "STOP REPLICA IO_THREAD, SQL_THREAD FOR CHANNEL 'c'",
                "RESET REPLICA ALL FOR CHANNEL 'c', BINARY LOGS AND GTIDS TO 5",
                "PURGE BINARY LOGS BEFORE NOW() - INTERVAL 3 DAY",
                "LOAD DATA LOCAL INFILE 'a' REPLACE INTO TABLE db1.t PARTITION (p0) CHARSET latin1"
                        + " FIELDS TERMINATED BY ',' LINES TERMINATED BY ';' IGNORE 1 LINES"
                        + " (a, @b) SET c = @b + 1, d = DEFAULT",
                "LOAD XML INFILE 'a' INTO TABLE t ROWS IDENTIFIED BY '<r>' LINES STARTING BY 'x' ()",
                "SELECT a INTO OUTFILE '/tmp/o' COLUMNS ESCAPED BY '^' FROM t",
                "SELECT a FROM t INTO OUTFILE '/tmp/o' CHARACTER SET 'utf8mb4'"
                        + " LINES TERMINATED BY ';'",
                "DECLARE c BINARY NO SCROLL CURSOR WITH HOLD FOR WITH x AS (SELECT a FROM t) "
                        + "SELECT a FROM x",
                "FETCH FORWARD -2 FROM c",
                "MOVE ALL IN c",
                "CLOSE ALL"}) {
            new Walk(sql, sql, problems).check(CCJSqlParserUtil.parseStatements(sql));
        }
        for (String sql : new String[] {"SELECT v:select FROM t", "SELECT v:select::INT FROM t",
                "SELECT v:select.x[0], v:from::INT + 1 FROM t",
                "SELECT v:a.output, v:a.b.from::INT, v:a[0].from.x[1] + 1 FROM t"}) {
            new Walk(sql, sql, problems).check(CCJSqlParserUtil.parseStatements(sql,
                    parser -> parser.withDialect(AbstractJSqlParser.Dialect.SNOWFLAKE)));
        }
        String describe = "DESC TABLE t; DO 'x'; DESCRIBE t 'a%'; EXPLAIN t a; DESC t 0x61";
        new Walk(describe, describe, problems).check(CCJSqlParserUtil.parseStatements(describe,
                parser -> parser.withDialect(AbstractJSqlParser.Dialect.MYSQL)));
        String block = "BEGIN x := 1; NULL; foo(1); END;";
        new Walk(block, block, problems).check(CCJSqlParserUtil.parseStatements(block,
                parser -> parser.withDialect(AbstractJSqlParser.Dialect.ORACLE)));
        String opaque = "FOO BAR BAZ";
        new Walk(opaque, opaque, problems).check(CCJSqlParserUtil.parseStatements(opaque,
                parser -> parser.withUnsupportedStatements(true)));
        assertThat(problems).isEmpty();
    }

    @Test
    public void testCommentBeforeEndOfInputHasPosition() throws ParseException {
        String sql = "SELECT a FROM t -- trailing";
        Statements statements = CCJSqlParserUtil.newParser(sql).Statements();
        Token endOfInput = ((ASTNodeAccess) statements.get(0)).getASTNode().jjtGetLastToken().next;
        Token comment = endOfInput.specialToken;
        assertEquals("-- trailing",
                sql.substring(comment.absoluteBegin - 1, comment.absoluteEnd - 1));
    }

    private static Statement statement(String sql) throws JSQLParserException {
        return CCJSqlParserUtil.parse(sql);
    }

    private static Expression item(PlainSelect select, int index) {
        return select.getSelectItem(index).getExpression();
    }

    private static void assertSpans(String expected, String sql, ASTNodeAccess part) {
        Node node = part.getASTNode();
        assertEquals(expected, sql.substring(node.jjtGetFirstToken().absoluteBegin - 1,
                node.jjtGetLastToken().absoluteEnd - 1), part.getClass().getSimpleName());
    }

    private static void assertAliasSpans(String sql, String... expected)
            throws JSQLParserException {
        assertAliasSpans(statement(sql), sql, expected);
    }

    /** Checks the source text of each alias and alias column of a statement, in source order. */
    private static void assertAliasSpans(Statement statement, String sql, String... expected) {
        Map<String, String> problems = new TreeMap<>();
        Walk walk = new Walk(sql, sql, problems);
        walk.check(statement);
        assertThat(problems).isEmpty();
        assertThat(walk.ranges.stream()
                .filter(entry -> entry[1] instanceof Alias
                        || entry[1] instanceof Alias.AliasColumn)
                .map(entry -> sql.substring(((int[]) entry[0])[0], ((int[]) entry[0])[1])))
                .containsExactly(expected);
    }

    private static List<Path> sqlFiles() throws IOException {
        try (Stream<Path> files = Files.walk(CORPUS)) {
            return files.filter(file -> file.toString().endsWith(".sql")).sorted()
                    .collect(Collectors.toList());
        }
    }

    private static final class Walk {
        private final String source;
        private final String sql;
        private final Map<String, String> problems;
        private final Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        private final List<Object[]> ranges = new ArrayList<>();

        Walk(String source, String sql, Map<String, String> problems) {
            this.source = source;
            this.sql = sql;
            this.problems = problems;
        }

        void check(Object statements) {
            visit(statements, null);
            checkNoPartialOverlap();
        }

        private void visit(Object value, int[] enclosing) {
            if (value == null || !visited.add(value)) {
                return;
            }
            int[] range = range(value);
            if (range != null) {
                checkRange(value, range, enclosing);
            }
            int[] inner = range != null ? range : enclosing;
            visitElements(value, inner);
            if (isModel(value)) {
                for (Method getter : value.getClass().getMethods()) {
                    if (isChildGetter(getter)) {
                        visitChild(value, getter, inner);
                    }
                }
            }
        }

        private void visitElements(Object value, int[] enclosing) {
            if (value instanceof Collection) {
                for (Object element : (Collection<?>) value) {
                    visit(element, enclosing);
                }
            } else if (value instanceof Map) {
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                    visit(entry.getKey(), enclosing);
                    visit(entry.getValue(), enclosing);
                }
            } else if (value instanceof Map.Entry) {
                visit(((Map.Entry<?, ?>) value).getKey(), enclosing);
                visit(((Map.Entry<?, ?>) value).getValue(), enclosing);
            } else if (value instanceof Optional) {
                ((Optional<?>) value).ifPresent(present -> visit(present, enclosing));
            }
        }

        private void visitChild(Object value, Method getter, int[] enclosing) {
            try {
                Object child = getter.invoke(value);
                if (isHeld(child, getter.invoke(value))) {
                    visit(child, enclosing);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // a getter that cannot answer for this object has no child to walk
            }
        }

        /**
         * The object's range, or null when it has none, reporting an object that should have one.
         */
        private int[] range(Object value) {
            // an object that prints as nothing, such as a clause left at its default, has no text
            if (!(value instanceof ASTNodeAccess) || value.toString().isBlank()) {
                return null;
            }
            Node node = ((ASTNodeAccess) value).getASTNode();
            if (node == null) {
                report("has no node", value);
                return null;
            }
            if (node.parser != null) {
                report("keeps its parser alive", value);
            }
            int begin = node.jjtGetFirstToken().absoluteBegin - 1;
            int end = node.jjtGetLastToken().absoluteEnd - 1;
            if (begin < 0 || end <= begin || end > sql.length()) {
                report("spans no text", value);
                return null;
            }
            return new int[] {begin, end};
        }

        private void checkRange(Object value, int[] range, int[] enclosing) {
            if (enclosing != null && (range[0] < enclosing[0] || range[1] > enclosing[1])) {
                report("lies outside the object that holds it", value);
            }
            checkInsideParent(value, range);
            ranges.add(new Object[] {range, value});
            String text = sql.substring(range[0], range[1]);
            // PRIOR is an operator only inside CONNECT BY
            if (value instanceof Expression && !(value instanceof ConnectByPriorOperator)) {
                checkReparses(value, text,
                        expression -> CCJSqlParserUtil.parseExpression(expression, false));
            } else if (value instanceof Statement) {
                checkReparses(value, text, CCJSqlParserUtil::parse);
            }
        }

        private void checkInsideParent(Object value, int[] range) {
            ASTNodeAccess parent = value instanceof ASTNodeAccessImpl
                    ? ((ASTNodeAccessImpl) value).getParent()
                    : null;
            Node parentNode = parent == null ? null : parent.getASTNode();
            if (parentNode != null && (parentNode.jjtGetFirstToken().absoluteBegin - 1 > range[0]
                    || parentNode.jjtGetLastToken().absoluteEnd - 1 < range[1])) {
                report("lies outside its parent " + parent.getClass().getSimpleName(), value);
            }
        }

        private void checkReparses(Object value, String text, Parse parse) {
            Object again;
            try {
                again = parse.apply(text);
            } catch (JSQLParserException e) {
                // text that needs its surroundings to parse proves nothing
                return;
            }
            if (again != null
                    && !normalized(again.toString()).equals(normalized(value.toString()))) {
                report("reparses to something else", value, value + " reparses to " + again);
            }
        }

        // sorted by start, the longer first, ranges nest when each ends inside the one still open
        private void checkNoPartialOverlap() {
            ranges.sort(Comparator.<Object[]>comparingInt(entry -> ((int[]) entry[0])[0])
                    .thenComparingInt(entry -> -((int[]) entry[0])[1]));
            Deque<Object[]> open = new ArrayDeque<>();
            for (Object[] entry : ranges) {
                int[] range = (int[]) entry[0];
                while (!open.isEmpty() && ((int[]) open.peek()[0])[1] <= range[0]) {
                    open.pop();
                }
                if (!open.isEmpty() && ((int[]) open.peek()[0])[1] < range[1]) {
                    report("partly overlaps " + open.peek()[1].getClass().getSimpleName(),
                            entry[1], entry[1]);
                }
                open.push(entry);
            }
        }

        private void report(String problem, Object value) {
            report(problem, value, value);
        }

        private void report(String problem, Object value, Object detail) {
            problems.putIfAbsent(value.getClass().getSimpleName() + " " + problem,
                    source + ": " + detail);
        }
    }

    private interface Parse {
        Object apply(String text) throws JSQLParserException;
    }

    private static String normalized(String text) {
        return text.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    // a getter that builds new objects on each call computes them rather than holding them
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private static boolean isHeld(Object child, Object again) {
        if (child instanceof ASTNodeAccess) {
            return child == again;
        }
        if (child instanceof Collection && !((Collection<?>) child).isEmpty()) {
            return again instanceof Collection && !((Collection<?>) again).isEmpty()
                    && ((Collection<?>) child).iterator().next() == ((Collection<?>) again)
                            .iterator().next();
        }
        return true;
    }

    private static boolean isModel(Object value) {
        String name = value.getClass().getName();
        return name.startsWith("net.sf.jsqlparser.")
                && !name.startsWith("net.sf.jsqlparser.parser.")
                && !(value instanceof Enum);
    }

    private static boolean isChildGetter(Method method) {
        return method.getParameterCount() == 0 && method.getName().startsWith("get")
                && !Modifier.isStatic(method.getModifiers())
                && !method.getName().equals("getParent") && !method.getName().equals("getASTNode");
    }
}

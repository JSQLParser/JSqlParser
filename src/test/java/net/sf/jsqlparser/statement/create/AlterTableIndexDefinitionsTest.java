/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.ConstraintState;
import net.sf.jsqlparser.statement.alter.DeferrableConstraint;
import net.sf.jsqlparser.statement.create.index.IndexDefinition;
import net.sf.jsqlparser.statement.create.index.IndexDefinitions;
import net.sf.jsqlparser.statement.create.index.IndexStatement;
import net.sf.jsqlparser.statement.create.table.ConstraintUsingIndex;
import net.sf.jsqlparser.statement.create.table.TableElement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Indexes an ALTER TABLE action declares, whichever way the action groups them. */
class AlterTableIndexDefinitionsTest {

    private static Statement parse(String sql, String dialect) throws JSQLParserException {
        return "NONE".equals(dialect) ? CCJSqlParserUtil.parse(sql)
                : CCJSqlParserUtil.parse(sql,
                        parser -> parser.withDialect(Dialect.valueOf(dialect)));
    }

    /** Constraint kind, index name and key columns of each definition. */
    static String summary(IndexStatement statement) {
        return statement.getDefinitions().stream().map(AlterTableIndexDefinitionsTest::summary)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    static String summary(IndexDefinition definition) {
        return definition.getConstraint().getKind() + " " + definition.getIndexName() + " "
                + definition.getKeys().stream().map(key -> key.getColumnName())
                        .collect(Collectors.joining(",", "(", ")"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "MYSQL | ADD (a INT, PRIMARY KEY (a), UNIQUE KEY uk (b), INDEX ix (c))"
                    + " | [PRIMARY_KEY null (a), UNIQUE uk (b), NONE ix (c)]",
            "NONE  | ADD (a INT, PRIMARY KEY (a), UNIQUE KEY uk (b), INDEX ix (c))"
                    + " | [PRIMARY_KEY null (a), UNIQUE uk (b), NONE ix (c)]",
            "MYSQL | ADD (INDEX i (b), UNIQUE KEY u (c), INDEX j (d))"
                    + " | [NONE i (b), UNIQUE u (c), NONE j (d)]",
            "MYSQL | ADD (CHECK (x > 0), UNIQUE KEY u (x))"
                    + " | [UNIQUE u (x)]",
            "MYSQL | ADD (a INT, CONSTRAINT fk FOREIGN KEY (a) REFERENCES p (id), UNIQUE (a))"
                    + " | [UNIQUE null (a)]",
            "MYSQL | ADD (a INT, b INT, UNIQUE KEY u1 (a), UNIQUE KEY u2 (b), PRIMARY KEY (a, b))"
                    + " | [UNIQUE u1 (a), UNIQUE u2 (b), PRIMARY_KEY null (a,b)]",
            "MYSQL | ADD (a INT, KEY k (x)), ADD INDEX j (b), ALGORITHM=INPLACE"
                    + " | [NONE k (x), NONE j (b)]"
    })
    void readsEveryIndexOfAnAddGroupInSourceOrder(String dialect, String action,
            String expected) throws JSQLParserException {
        IndexStatement statement = IndexDefinitions.of(parse("ALTER TABLE t " + action, dialect));
        assertEquals(expected, summary(statement));
        for (IndexDefinition definition : statement.getDefinitions()) {
            assertEquals("ALTER_TABLE/TABLE", definition.getOrigin().toString());
            assertEquals("t", definition.getTable().getName());
        }
    }

    @Test
    void aGroupedAddReadsLikeTheSameElementsAddedOneByOne() throws JSQLParserException {
        IndexStatement grouped = IndexDefinitions.of(parse("ALTER TABLE t ADD "
                + "(id INT, PRIMARY KEY (id), code INT, UNIQUE KEY uk (code), INDEX ix (id))",
                "MYSQL"));
        IndexStatement repeated = IndexDefinitions.of(parse("ALTER TABLE t ADD id INT, "
                + "ADD PRIMARY KEY (id), ADD code INT, ADD UNIQUE KEY uk (code), ADD INDEX ix (id)",
                "MYSQL"));
        assertEquals(repeated.getDefinitions().toString(), grouped.getDefinitions().toString());
    }

    @Test
    void clausesSetOnAGroupActionStayWithTheIndexASingleAddReads() throws JSQLParserException {
        Alter alter =
                (Alter) parse("ALTER TABLE t ADD (INDEX i (b), UNIQUE KEY u (c), INDEX j (d))",
                        "MYSQL");
        AlterExpression action = alter.getAlterExpressions().get(0);
        List<ConstraintState> states = new ArrayList<>();
        states.add(new DeferrableConstraint());
        action.setConstraints(states);
        action.addParameters("USING", "INDEX", "TABLESPACE", "ts");

        List<IndexDefinition> definitions = IndexDefinitions.of(alter).getDefinitions();

        assertEquals("[NONE i (b), UNIQUE u (c), NONE j (d)]", summary(IndexDefinitions.of(alter)));
        assertEquals(Boolean.TRUE, definitions.get(1).getConstraint().getDeferrable());
        assertEquals("ts", definitions.get(1).getStorage().getLocationName());
        for (int i : new int[] {0, 2}) {
            assertNull(definitions.get(i).getConstraint().getDeferrable());
            assertNull(definitions.get(i).getStorage().getLocationName());
        }
    }

    @Test
    void eachConstraintOnAnExistingIndexInAGroupIsAUse() throws JSQLParserException {
        Alter alter =
                (Alter) parse("ALTER TABLE t ADD (INDEX i (b), UNIQUE KEY u (c), INDEX j (d))",
                        "MYSQL");
        AlterExpression action = alter.getAlterExpressions().get(0);
        List<TableElement> elements = new ArrayList<>(action.getAddGroupElements());
        elements.add(0, new ConstraintUsingIndex().withExistingIndexName("old_a").withName("a")
                .withType("UNIQUE"));
        elements.add(new ConstraintUsingIndex().withExistingIndexName("old_b").withName("b")
                .withType("PRIMARY KEY"));
        action.setAddGroupElements(elements);

        IndexStatement statement = IndexDefinitions.of(alter);

        assertEquals("[NONE i (b), UNIQUE u (c), NONE j (d)]", summary(statement));
        assertEquals(2, statement.getExistingIndexUses().size());
        assertEquals("old_a", statement.getExistingIndexUses().get(0).getExistingIndexName());
        assertEquals("old_b", statement.getExistingIndexUses().get(1).getExistingIndexName());
        assertTrue(statement.getExistingIndexUses().get(1).getConstraint().getKind()
                .toString().startsWith("PRIMARY"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "MYSQL      | ADD COLUMN id INT PRIMARY KEY         | [PRIMARY_KEY null (id)]",
            "POSTGRESQL | ADD COLUMN id INT PRIMARY KEY         | [PRIMARY_KEY null (id)]",
            "MYSQL      | ADD id INT AUTO_INCREMENT KEY FIRST   | [PRIMARY_KEY null (id)]",
            "MYSQL      | MODIFY COLUMN code VARCHAR(10) UNIQUE | [UNIQUE null (code)]",
            "MYSQL      | CHANGE a b INT UNIQUE KEY AFTER c     | [UNIQUE null (b)]",
            "ORACLE     | MODIFY (a CONSTRAINT uq UNIQUE)       | [UNIQUE null (a)]",
            "MYSQL      | ADD (a INT PRIMARY KEY, b INT UNIQUE) | [PRIMARY_KEY null (a), UNIQUE null (b)]",
            "MYSQL      | ADD COLUMN code TEXT UNIQUE, ADD COLUMN id INT PRIMARY KEY"
                    + " | [UNIQUE null (code), PRIMARY_KEY null (id)]"
    })
    void readsAKeyWrittenOnAColumnOfTheAction(String dialect, String action, String expected)
            throws JSQLParserException {
        IndexStatement statement = IndexDefinitions.of(parse("ALTER TABLE t " + action, dialect));
        assertEquals(expected, summary(statement));
        for (IndexDefinition definition : statement.getDefinitions()) {
            assertEquals("ALTER_TABLE/COLUMN", definition.getOrigin().toString());
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "POSTGRESQL | id INT CONSTRAINT pk PRIMARY KEY",
            "POSTGRESQL | a INT CONSTRAINT u UNIQUE DEFERRABLE INITIALLY DEFERRED",
            "POSTGRESQL | a INT UNIQUE NULLS NOT DISTINCT",
            "MYSQL      | id INT AUTO_INCREMENT PRIMARY KEY COMMENT 'x'",
            "ORACLE     | a NUMBER CONSTRAINT uq UNIQUE"
    })
    void aColumnKeyReadsTheSameInCreateTableAndAlterTable(String dialect, String column)
            throws JSQLParserException {
        IndexDefinition created = IndexDefinitions
                .of(parse("CREATE TABLE t (" + column + ")", dialect)).getDefinitions().get(0);
        List<IndexDefinition> added = IndexDefinitions
                .of(parse("ALTER TABLE t ADD " + column, dialect)).getDefinitions();

        assertEquals(1, added.size());
        assertEquals(created.toString().replace("CREATE_TABLE/COLUMN", "ALTER_TABLE/COLUMN"),
                added.get(0).toString());
    }

    @Test
    void columnKeysAndTableIndexesKeepTheirOrderAcrossActions() throws JSQLParserException {
        IndexStatement statement = IndexDefinitions.of(parse("ALTER TABLE t "
                + "ADD (a INT PRIMARY KEY, KEY k (x), b INT UNIQUE), ADD INDEX j (b), "
                + "ALGORITHM=INPLACE, LOCK=NONE", "MYSQL"));

        assertEquals("[PRIMARY_KEY null (a), NONE k (x), UNIQUE null (b), NONE j (b)]",
                summary(statement));
        assertEquals("[ALGORITHM=INPLACE, LOCK=NONE]",
                statement.getStatementOptions().toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"SQLSERVER", "SNOWFLAKE"})
    void clausesOfAnAddListStayWithTheTableConstraint(String dialect) throws JSQLParserException {
        IndexStatement statement = IndexDefinitions.of(parse(
                "ALTER TABLE t ADD a INT PRIMARY KEY, CONSTRAINT uk UNIQUE (a) USING HASH",
                dialect));
        List<IndexDefinition> definitions = statement.getDefinitions();

        assertEquals("[PRIMARY_KEY null (a), UNIQUE null (a)]", summary(statement));
        assertNull(definitions.get(0).getUsingMethod());
        assertEquals("HASH", definitions.get(1).getUsingMethod());
        assertEquals("uk", definitions.get(1).getConstraint().getName());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "POSTGRESQL | ALTER COLUMN a TYPE INT UNIQUE",
            "POSTGRESQL | ALTER COLUMN a SET NOT NULL",
            "MYSQL      | ADD COLUMN a INT NOT NULL DEFAULT 0 COMMENT 'x' AFTER b",
            "MYSQL      | ADD COLUMN a INT CHECK (a > 0) REFERENCES p (id)"
    })
    void otherColumnClausesDeclareNoIndex(String dialect, String action)
            throws JSQLParserException {
        assertEquals("[]",
                summary(IndexDefinitions.of(parse("ALTER TABLE t " + action, dialect))));
    }
}

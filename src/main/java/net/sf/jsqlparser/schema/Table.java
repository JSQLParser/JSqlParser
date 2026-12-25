/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.schema;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.MySQLIndexHint;
import net.sf.jsqlparser.expression.SQLServerHints;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.statement.ErrorDestination;
import net.sf.jsqlparser.statement.select.FromItem;
import net.sf.jsqlparser.statement.select.FromItemVisitor;
import net.sf.jsqlparser.statement.select.IntoTableVisitor;
import net.sf.jsqlparser.statement.select.Pivot;
import net.sf.jsqlparser.statement.select.SampleClause;
import net.sf.jsqlparser.statement.select.UnPivot;

/**
 * A table. It can have an alias and the schema name it belongs to.
 */
public class Table extends ASTNodeAccessImpl
        implements ErrorDestination, FromItem, MultiPartName, Cloneable {

    private static final int NAME_IDX = 0;

    private static final int SCHEMA_IDX = 1;

    private static final int DATABASE_IDX = 2;

    private static final int SERVER_IDX = 3;

    private List<String> partItems = new ArrayList<>();

    private List<String> partDelimiters = new ArrayList<>();

    private boolean tableVariable;

    // holds the various `time travel` syntax for BigQuery, RedShift, Snowflake or RedShift
    private String timeTravelStr = null;

    private Alias alias;

    // thank you, Google!
    private String timeTravelStrAfterAlias = null;

    private SampleClause sampleClause;

    private Pivot pivot;

    private UnPivot unpivot;

    private List<MySQLIndexHint> mysqlIndexHints;
    private String indexedBy;
    private boolean notIndexed;

    private SQLServerHints sqlServerHints;

    // holds the physical table when resolved against an actual schema information
    private Table resolvedTable = null;

    public Table() {}

    /** Whether this reference names a local table variable rather than a catalog table. */
    public boolean isTableVariable() {
        return tableVariable;
    }

    public void setTableVariable(boolean tableVariable) {
        this.tableVariable = tableVariable;
    }

    public Table withTableVariable(boolean tableVariable) {
        setTableVariable(tableVariable);
        return this;
    }

    /**
     * Instantiates a new Table.
     *
     * Sets the table name, splitting it into parts (catalog, schema, name) on `.` dots when quoted
     * unless the system property `SPLIT_NAMES_ON_DELIMITER` points to `FALSE`
     *
     * @param name the table name, optionally quoted
     */
    public Table(String name) {
        setName(name);
    }

    public Table(String name, boolean splitNamesOnDelimiter) {
        setName(name, splitNamesOnDelimiter);
    }

    public Table(String schemaName, String name) {
        setSchemaName(schemaName);
        setName(name);
    }

    public Table(Database database, String schemaName, String name) {
        setDatabase(database);
        setSchemaName(schemaName);
        setName(name);
    }

    public Table(String catalogName, String schemaName, String tableName) {
        setSchemaName(schemaName);
        setDatabase(new Database(catalogName));
        setName(tableName);
    }

    public Table(List<String> partItems) {
        if (partItems.size() == 1) {
            setName(partItems.get(0));
        } else {
            this.partItems = new ArrayList<>(partItems);
            Collections.reverse(this.partItems);
        }
    }

    public Table(List<String> partItems, List<String> partDelimiters) {
        if (partItems.size() == 1) {
            setName(partItems.get(0));
        } else {
            if (partDelimiters.size() != partItems.size() - 1) {
                throw new IllegalArgumentException(
                        "the length of the delimiters list must be 1 less than nameParts");
            }
            this.partItems = new ArrayList<>(partItems);
            this.partDelimiters = new ArrayList<>(partDelimiters);
            Collections.reverse(this.partItems);
            Collections.reverse(this.partDelimiters);
        }
    }

    public String getCatalogName() {
        return getIndex(DATABASE_IDX);
    }

    public Database getDatabase() {
        return new Database(getIndex(DATABASE_IDX));
    }

    public String getDatabaseName() {
        return getIndex(DATABASE_IDX);
    }

    public String getUnquotedCatalogName() {
        return MultiPartName.unquote(getDatabaseName());
    }

    public String getUnquotedDatabaseName() {
        return MultiPartName.unquote(getDatabaseName());
    }

    /**
     * The catalog name without its quotes and with doubled quotes inside resolved.
     *
     * @see MultiPartName#decodeIdentifier(String)
     */
    public String getDecodedCatalogName() {
        return MultiPartName.decodeIdentifier(getCatalogName());
    }

    public void setDatabase(Database database) {
        setIndex(DATABASE_IDX, database.getDatabaseName());
        if (database.getServer() != null) {
            setIndex(SERVER_IDX, database.getServer().getFullyQualifiedName());
        }
    }

    public Table setDatabaseName(String databaseName) {
        this.setDatabase(new Database(databaseName));
        return this;
    }

    public Table withDatabase(Database database) {
        setDatabase(database);
        return this;
    }

    public String getSchemaName() {
        return getIndex(SCHEMA_IDX);
    }

    public String getUnquotedSchemaName() {
        return MultiPartName.unquote(getSchemaName());
    }

    /**
     * The schema name without its quotes and with doubled quotes inside resolved.
     *
     * @see MultiPartName#decodeIdentifier(String)
     */
    public String getDecodedSchemaName() {
        return MultiPartName.decodeIdentifier(getSchemaName());
    }

    public Table setSchemaName(String schemaName) {
        if (schemaName == null) {
            setIndex(SCHEMA_IDX, null);
            return this;
        }

        // BigQuery seems to allow things like: `catalogName.schemaName.tableName` in only one pair
        // of quotes
        // however, some people believe that Dots in Names are a good idea, so provide a switch-off
        boolean splitNamesOnDelimiter = System.getProperty("SPLIT_NAMES_ON_DELIMITER") == null ||
                !List
                        .of("0", "N", "n", "FALSE", "false", "OFF", "off")
                        .contains(System.getProperty("SPLIT_NAMES_ON_DELIMITER"));

        if (MultiPartName.isQuoted(schemaName) && schemaName.contains(".")
                && splitNamesOnDelimiter) {
            String[] parts = MultiPartName.unquote(schemaName).split("\\.");
            switch (parts.length) {
                case 2:
                    setIndex(DATABASE_IDX, "\"" + parts[0] + "\"");
                    setIndex(SCHEMA_IDX, "\"" + parts[1] + "\"");
                    break;
                case 1:
                    setIndex(SCHEMA_IDX, "\"" + parts[0] + "\"");
                    break;
                default:
                    throw new RuntimeException("Invalid schema name: " + schemaName);
            }
        } else if (schemaName.contains(".") && splitNamesOnDelimiter) {
            String[] parts = MultiPartName.unquote(schemaName).split("\\.");
            switch (parts.length) {
                case 2:
                    setIndex(DATABASE_IDX, parts[0]);
                    setIndex(SCHEMA_IDX, parts[1]);
                    break;
                case 1:
                    setIndex(SCHEMA_IDX, parts[0]);
                    break;
                default:
                    throw new RuntimeException("Invalid schema name: " + schemaName);
            }
        } else {
            this.setIndex(SCHEMA_IDX, schemaName);
        }
        return this;
    }

    public Table withSchemaName(String schemaName) {
        setSchemaName(schemaName);
        return this;
    }

    /**
     * The table name without an Oracle database link: {@code orders} for {@code orders@remote}. An
     * {@code @} inside a quoted name, as in {@code `a@b`} or {@code "a@b"}, is part of the name.
     */
    public String getName() {
        String name = getIndex(NAME_IDX);
        int separator = dbLinkSeparator(name);
        return separator > 0 ? name.substring(0, separator) : name;
    }


    /**
     * Sets the table name, splitting it into parts (catalog, schema, name) on `.` dots when quoted
     * unless the system property `SPLIT_NAMES_ON_DELIMITER` points to `FALSE`
     *
     * @param name the table name, optionally quoted
     */
    public void setName(String name) {
        // BigQuery seems to allow things like: `catalogName.schemaName.tableName` in only one pair
        // of quotes
        // however, some people believe that Dots in Names are a good idea, so provide a switch-off
        boolean splitNamesOnDelimiter = System.getProperty("SPLIT_NAMES_ON_DELIMITER") == null ||
                !List
                        .of("0", "N", "n", "FALSE", "false", "OFF", "off")
                        .contains(System.getProperty("SPLIT_NAMES_ON_DELIMITER"));

        setName(name, splitNamesOnDelimiter);
    }

    public void setName(String name, boolean splitNamesOnDelimiter) {
        if (MultiPartName.isQuoted(name) && name.contains(".") && splitNamesOnDelimiter) {
            partItems.clear();
            partDelimiters.clear();
            for (String unquotedIdentifier : MultiPartName.unquote(name).split("\\.")) {
                partItems.add("\"" + unquotedIdentifier + "\"");
            }
            Collections.reverse(partItems);
        } else if (name.contains(".") && splitNamesOnDelimiter) {
            partItems.clear();
            partDelimiters.clear();
            partItems.addAll(Arrays.asList(MultiPartName.unquote(name).split("\\.")));
            Collections.reverse(partItems);
        } else {
            setIndex(NAME_IDX, name);
        }
    }

    /**
     * The Oracle database link after the name: {@code remote} for {@code orders@remote}, or
     * {@code null} when the name has none.
     */
    public String getDBLinkName() {
        String name = getIndex(NAME_IDX);
        int separator = dbLinkSeparator(name);
        return separator > 0 ? name.substring(separator + 1) : null;
    }

    /**
     * The position of the last {@code @} outside quotes, or -1. An {@code @} at the start belongs
     * to a T-SQL table variable such as {@code @t}.
     */
    private static int dbLinkSeparator(String name) {
        int separator = -1;
        if (name == null) {
            return separator;
        }
        int i = 0;
        while (i < name.length()) {
            char c = name.charAt(i);
            if (c == '"' || c == '`' || c == '[') {
                i = MultiPartName.endOfQuoted(name, i);
            } else {
                if (c == '@' && i > 0) {
                    separator = i;
                }
                i++;
            }
        }
        return separator;
    }

    public Table withName(String name) {
        this.setName(name);
        return this;
    }

    @Override
    public Alias getAlias() {
        return alias;
    }

    @Override
    public void setAlias(Alias alias) {
        this.alias = alias;
    }

    public String getTimeTravelStrAfterAlias() {
        return timeTravelStrAfterAlias;
    }

    public Table setTimeTravelStrAfterAlias(String timeTravelStrAfterAlias) {
        this.timeTravelStrAfterAlias = timeTravelStrAfterAlias;
        return this;
    }

    public void setNameParts(List<String> nameParts) {
        this.partItems = nameParts;
        synchronizePartDelimiters();
    }

    private void setIndex(int idx, String value) {
        int size = partItems.size();
        for (int i = 0; i < idx - size + 1; i++) {
            partItems.add(null);
        }

        if (value == null && idx == partItems.size() - 1) {
            partItems.remove(idx);
        } else {
            partItems.set(idx, value);
        }
        synchronizePartDelimiters();
    }

    private void synchronizePartDelimiters() {
        int expectedSize = Math.max(0, partItems.size() - 1);
        while (partDelimiters.size() < expectedSize) {
            partDelimiters.add(".");
        }
        while (partDelimiters.size() > expectedSize) {
            partDelimiters.remove(partDelimiters.size() - 1);
        }
    }

    private String getIndex(int idx) {
        if (idx < partItems.size()) {
            return partItems.get(idx);
        } else {
            return null;
        }
    }

    @Override
    public String getFullyQualifiedName() {
        StringBuilder fqn = new StringBuilder();

        // remove any leading empty items
        // only middle items can be suppressed (e.g. dbo..MY_TABLE )
        while (!partItems.isEmpty() && (partItems.get(partItems.size() - 1) == null
                || partItems.get(partItems.size() - 1).isEmpty())) {
            partItems.remove(partItems.size() - 1);
        }

        for (int i = partItems.size() - 1; i >= 0; i--) {
            String part = partItems.get(i);
            if (part == null) {
                part = "";
            }
            fqn.append(part);
            if (i != 0) {
                fqn.append(partDelimiters.isEmpty() ? "." : partDelimiters.get(i - 1));
            }
        }

        return fqn.toString();
    }

    @Override
    public String getUnquotedName() {
        return MultiPartName.unquote(getName());
    }

    /**
     * The table name without its quotes and with doubled quotes inside resolved.
     *
     * @see MultiPartName#decodeIdentifier(String)
     */
    public String getDecodedName() {
        return MultiPartName.decodeIdentifier(getName());
    }

    @Override
    public <T, S> T accept(FromItemVisitor<T> fromItemVisitor, S context) {
        return fromItemVisitor.visit(this, context);
    }

    public <T, S> T accept(IntoTableVisitor<T> intoTableVisitor, S context) {
        return intoTableVisitor.visit(this, context);
    }

    public String getTimeTravel() {
        return timeTravelStr;
    }

    public Table setTimeTravel(String timeTravelStr) {
        this.timeTravelStr = timeTravelStr;
        return this;
    }

    @Override
    public Pivot getPivot() {
        return pivot;
    }

    @Override
    public void setPivot(Pivot pivot) {
        this.pivot = pivot;
    }

    @Override
    public UnPivot getUnPivot() {
        return this.unpivot;
    }

    @Override
    public void setUnPivot(UnPivot unpivot) {
        this.unpivot = unpivot;
    }

    /**
     * Returns the first MySQL index hint, or {@code null}. Use {@link #getIndexHints()} for a table
     * with several hints.
     *
     * @deprecated Use {@link #getIndexHints()}, which has every hint.
     */
    @Deprecated
    public MySQLIndexHint getIndexHint() {
        return mysqlIndexHints == null || mysqlIndexHints.isEmpty() ? null
                : mysqlIndexHints.get(0);
    }

    /** @deprecated Use {@link #setIndexHints(List)}. */
    @Deprecated
    public Table withHint(MySQLIndexHint hint) {
        setHint(hint);
        return this;
    }

    /**
     * Replaces the MySQL index hints with the given hint, or removes them for {@code null}.
     *
     * @deprecated Use {@link #setIndexHints(List)}.
     */
    @Deprecated
    public void setHint(MySQLIndexHint hint) {
        this.mysqlIndexHints = hint == null ? null : new ArrayList<>(Collections.singleton(hint));
    }

    /**
     * Returns the MySQL index hints in their order, for example
     * {@code USE INDEX (i1) IGNORE INDEX FOR ORDER BY (i2)}, or {@code null} when there are none.
     */
    public List<MySQLIndexHint> getIndexHints() {
        return mysqlIndexHints;
    }

    public void setIndexHints(List<MySQLIndexHint> indexHints) {
        this.mysqlIndexHints = indexHints;
    }

    public Table withIndexHints(List<MySQLIndexHint> indexHints) {
        setIndexHints(indexHints);
        return this;
    }

    public Table addIndexHint(MySQLIndexHint hint) {
        if (mysqlIndexHints == null) {
            mysqlIndexHints = new ArrayList<>();
        }
        mysqlIndexHints.add(hint);
        return this;
    }

    /** The index required by SQLite's INDEXED BY clause, or null if none is specified. */
    public String getIndexedBy() {
        return indexedBy;
    }

    public void setIndexedBy(String indexedBy) {
        this.indexedBy = indexedBy;
        if (indexedBy != null) {
            notIndexed = false;
        }
    }

    /** Whether SQLite's NOT INDEXED clause rules out using an index. */
    public boolean isNotIndexed() {
        return notIndexed;
    }

    public void setNotIndexed(boolean notIndexed) {
        this.notIndexed = notIndexed;
        if (notIndexed) {
            indexedBy = null;
        }
    }

    /** Appends SQLite index selection or MySQL index hints, each with a leading space. */
    public StringBuilder appendIndexHintsTo(StringBuilder builder) {
        if (indexedBy != null) {
            builder.append(" INDEXED BY ").append(indexedBy);
        } else if (notIndexed) {
            builder.append(" NOT INDEXED");
        }
        if (mysqlIndexHints != null) {
            for (MySQLIndexHint hint : mysqlIndexHints) {
                hint.appendTo(builder);
            }
        }
        return builder;
    }

    public SQLServerHints getSqlServerHints() {
        return sqlServerHints;
    }

    public void setSqlServerHints(SQLServerHints sqlServerHints) {
        this.sqlServerHints = sqlServerHints;
    }

    public SampleClause getSampleClause() {
        return sampleClause;
    }

    public Table setSampleClause(SampleClause sampleClause) {
        this.sampleClause = sampleClause;
        return this;
    }

    public StringBuilder appendTo(StringBuilder builder) {
        builder.append(getFullyQualifiedName());

        if (timeTravelStr != null) {
            builder.append(" ").append(timeTravelStr);
        }

        if (alias != null) {
            builder.append(alias);
        }

        if (timeTravelStrAfterAlias != null) {
            builder.append(" ").append(timeTravelStrAfterAlias);
        }

        if (sampleClause != null) {
            sampleClause.appendTo(builder);
        }

        if (pivot != null) {
            builder.append(" ").append(pivot);
        }

        if (unpivot != null) {
            builder.append(" ").append(unpivot);
        }

        appendIndexHintsTo(builder);

        if (sqlServerHints != null) {
            builder.append(sqlServerHints);
        }
        return builder;
    }

    @Override
    public String toString() {
        return appendTo(new StringBuilder()).toString();
    }

    @Override
    public Table withUnPivot(UnPivot unpivot) {
        return (Table) FromItem.super.withUnPivot(unpivot);
    }

    @Override
    public Table withAlias(Alias alias) {
        return (Table) FromItem.super.withAlias(alias);
    }

    @Override
    public Table withPivot(Pivot pivot) {
        return (Table) FromItem.super.withPivot(pivot);
    }

    public Table withSqlServerHints(SQLServerHints sqlServerHints) {
        this.setSqlServerHints(sqlServerHints);
        return this;
    }

    public List<String> getNameParts() {
        return partItems;
    }

    public List<String> getNamePartDelimiters() {
        return partDelimiters;
    }

    /**
     * Gets the actual table when resolved against a physical schema information.
     *
     * @return the actual table when resolved against a physical schema information
     */
    public Table getResolvedTable() {
        return resolvedTable;
    }

    /**
     * Stores a detached copy of the resolved table's identifier. Reference-specific flags and
     * clauses are not copied.
     *
     * @param resolvedTable the resolved table
     * @return this table
     */
    public Table setResolvedTable(Table resolvedTable) {
        if (resolvedTable != null) {
            this.resolvedTable = new Table();
            resolvedTable.copyIdentifierPartsTo(this.resolvedTable);
        }
        return this;
    }

    /**
     * Sets a table's catalog and schema only when not set. Useful for setting CURRENT_SCHEMA() and
     * CURRENT_DATABASE()
     *
     * @param currentCatalogName the catalog name
     * @param currentSchemaName the schema name
     * @return the provided table
     */
    public Table setUnsetCatalogAndSchema(String currentCatalogName, String currentSchemaName) {
        if (tableVariable) {
            return this;
        }
        String databaseName = getDatabaseName();
        if (databaseName == null || databaseName.isEmpty()) {
            setDatabaseName(currentCatalogName);
        }

        String schemaName = getSchemaName();
        if (schemaName == null || schemaName.isEmpty()) {
            setSchemaName(currentSchemaName);
        }
        return this;
    }

    /**
     * Sets a tables' catalog and schema only when not set. Useful for setting CURRENT_SCHEMA() and
     * CURRENT_DATABASE()
     *
     * @param currentCatalogName the current catalog name
     * @param currentSchemaName the current schema name
     * @param tables the tables
     * @return the tables
     */
    public static Table[] setUnsetCatalogAndSchema(String currentCatalogName,
            String currentSchemaName, Table... tables) {
        for (Table t : tables) {
            if (t != null) {
                t.setUnsetCatalogAndSchema(currentCatalogName, currentSchemaName);
            }
        }
        return tables;
    }

    /** Copies the table identifier, table-variable flag and resolved table identifier. */
    @Override
    public Table clone() {
        Table clone = new Table();
        copyIdentifierPartsTo(clone);
        clone.setTableVariable(tableVariable);
        clone.setResolvedTable(this.resolvedTable != null ? this.resolvedTable.clone() : null);
        return clone;
    }

    /** Copies identifier components and separators, leaving the target's other state unchanged. */
    private void copyIdentifierPartsTo(Table target) {
        target.partItems = new ArrayList<>(partItems);
        target.partDelimiters = new ArrayList<>(partDelimiters);
    }
}

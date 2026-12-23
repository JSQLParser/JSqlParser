/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.truncate;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.schema.TableReference;
import net.sf.jsqlparser.statement.CascadeBehavior;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.StatementVisitor;

public class Truncate extends ASTNodeAccessImpl implements Statement {
    public enum IdentityOption {
        RESTART, CONTINUE
    }

    public enum StorageOption {
        DROP, DROP_ALL, REUSE
    }

    public enum MaterializedViewLogOption {
        PRESERVE, PURGE
    }

    private boolean tableToken;
    private boolean only;
    private final List<TableReference> targets = new ArrayList<>();
    private IdentityOption identityOption;
    private CascadeBehavior dropBehavior;
    private StorageOption storageOption;
    private MaterializedViewLogOption materializedViewLogOption;

    @Override
    public <T, S> T accept(StatementVisitor<T> statementVisitor, S context) {
        return statementVisitor.visit(this, context);
    }

    public List<TableReference> getTargets() {
        return targets;
    }

    public void setTargets(List<TableReference> references) {
        List<TableReference> replacement = new ArrayList<>(references);
        targets.clear();
        targets.addAll(replacement);
    }

    /**
     * Preserves the legacy parser's singular accessor for the last target.
     *
     * @deprecated Use {@link #getTargets()}, which has every table.
     */
    @Deprecated
    public Table getTable() {
        return targets.isEmpty() ? null : targets.get(targets.size() - 1).getTable();
    }

    /** @deprecated Use {@link #setTargets(List)}. */
    @Deprecated
    public void setTable(Table table) {
        if (targets.isEmpty()) {
            TableReference target = new TableReference(table);
            target.setOnly(only);
            targets.add(target);
        } else {
            targets.get(targets.size() - 1).setTable(table);
        }
    }

    /** Mutable table projection; replacing a table preserves its target's inheritance scope. */
    public List<Table> getTables() {
        return new AbstractList<Table>() {
            @Override
            public Table get(int index) {
                return targets.get(index).getTable();
            }

            @Override
            public int size() {
                return targets.size();
            }

            @Override
            public Table set(int index, Table table) {
                Table previous = get(index);
                targets.get(index).setTable(table);
                return previous;
            }

            @Override
            public void add(int index, Table table) {
                targets.add(index, new TableReference(table));
            }

            @Override
            public Table remove(int index) {
                return targets.remove(index).getTable();
            }
        };
    }

    public void setTables(List<Table> tables) {
        List<Table> replacement = tables == null ? new ArrayList<>() : new ArrayList<>(tables);
        boolean firstOnly = isOnly();
        targets.clear();
        replacement.forEach(table -> targets.add(new TableReference(table)));
        setOnly(firstOnly);
    }

    public IdentityOption getIdentityOption() {
        return identityOption;
    }

    public void setIdentityOption(IdentityOption option) {
        identityOption = option;
    }

    public StorageOption getStorageOption() {
        return storageOption;
    }

    public void setStorageOption(StorageOption storageOption) {
        this.storageOption = storageOption;
    }

    public Truncate withStorageOption(StorageOption storageOption) {
        setStorageOption(storageOption);
        return this;
    }

    public MaterializedViewLogOption getMaterializedViewLogOption() {
        return materializedViewLogOption;
    }

    public void setMaterializedViewLogOption(MaterializedViewLogOption option) {
        materializedViewLogOption = option;
    }

    public Truncate withMaterializedViewLogOption(MaterializedViewLogOption option) {
        setMaterializedViewLogOption(option);
        return this;
    }

    public CascadeBehavior getDropBehavior() {
        return dropBehavior;
    }

    public void setDropBehavior(CascadeBehavior behavior) {
        dropBehavior = behavior;
    }

    public boolean getCascade() {
        return dropBehavior == CascadeBehavior.CASCADE;
    }

    public void setCascade(boolean cascade) {
        dropBehavior = cascade ? CascadeBehavior.CASCADE : null;
    }

    public boolean isTableToken() {
        return tableToken;
    }

    public void setTableToken(boolean tableToken) {
        this.tableToken = tableToken;
    }

    /**
     * Legacy ONLY accessor describes the first target.
     *
     * @deprecated Use {@link #getTargets()} and {@link TableReference#isOnly()}, which each table
     *             has.
     */
    @Deprecated
    public boolean isOnly() {
        return targets.isEmpty() ? only : targets.get(0).isOnly();
    }

    /**
     * @deprecated Use {@link TableReference#setOnly(boolean)} on the {@link #getTargets() targets}.
     */
    @Deprecated
    public void setOnly(boolean only) {
        this.only = only;
        if (!targets.isEmpty()) {
            targets.get(0).setOnly(only);
        }
    }

    public StringBuilder appendTo(StringBuilder builder) {
        builder.append(tableToken ? "TRUNCATE TABLE " : "TRUNCATE ");
        for (int i = 0; i < targets.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            targets.get(i).appendTo(builder);
        }
        if (materializedViewLogOption != null) {
            builder.append(' ').append(materializedViewLogOption).append(" MATERIALIZED VIEW LOG");
        }
        if (storageOption != null) {
            builder.append(' ').append(storageOption == StorageOption.DROP_ALL ? "DROP ALL"
                    : storageOption.name()).append(" STORAGE");
        }
        if (identityOption != null) {
            builder.append(' ').append(identityOption).append(" IDENTITY");
        }
        if (dropBehavior != null) {
            builder.append(' ').append(dropBehavior);
        }
        return builder;
    }

    @Override
    public String toString() {
        return appendTo(new StringBuilder()).toString();
    }

    public Truncate withTableToken(boolean value) {
        setTableToken(value);
        return this;
    }

    /** @deprecated Use {@link #setTargets(List)}. */
    @Deprecated
    public Truncate withTable(Table value) {
        setTable(value);
        return this;
    }

    public Truncate withTables(List<Table> value) {
        setTables(value);
        return this;
    }

    public Truncate withCascade(boolean value) {
        setCascade(value);
        return this;
    }

    /**
     * @deprecated Use {@link TableReference#setOnly(boolean)} on the {@link #getTargets() targets}.
     */
    @Deprecated
    public Truncate withOnly(boolean value) {
        setOnly(value);
        return this;
    }
}

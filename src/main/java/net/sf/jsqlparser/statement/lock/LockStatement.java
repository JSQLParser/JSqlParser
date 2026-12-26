/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2025 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.lock;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.StatementVisitor;

/**
 * Statement to lock one or more tables.<br>
 * Examples:<br>
 * LOCK TABLE t IN EXCLUSIVE MODE<br>
 * LOCK TABLES t READ, u AS a WRITE (MySQL and MariaDB, where each target has a
 * {@link TableLockType})<br>
 * <br>
 */
public class LockStatement extends ASTNodeAccessImpl implements Statement {

    private final List<Target> targets = new ArrayList<>();
    private boolean useTableKeyword = true;
    private boolean tablesKeyword;
    private LockMode lockMode;
    private boolean noWait;
    private Long waitSeconds;

    public enum Scope {
        DEFAULT, ONLY, INCLUDING_DESCENDANTS
    }

    /**
     * A locked table. A MySQL or MariaDB target also has a lock type and may have an alias, which
     * is the {@link Table#getAlias() alias of its table}.
     */
    public static class Target extends net.sf.jsqlparser.schema.TableReference {
        private TableLockType lockType;

        public Target(Table table) {
            super(table);
        }

        /** Returns the MySQL or MariaDB lock type, or null for a PostgreSQL or Oracle target. */
        public TableLockType getLockType() {
            return lockType;
        }

        public void setLockType(TableLockType lockType) {
            this.lockType = lockType;
        }

        public Target withLockType(TableLockType lockType) {
            setLockType(lockType);
            return this;
        }

        @Override
        public StringBuilder appendTo(StringBuilder builder) {
            super.appendTo(builder);
            Alias alias = getTable().getAlias();
            if (alias != null) {
                builder.append(alias);
            }
            if (lockType != null) {
                builder.append(' ').append(lockType.getValue());
            }
            return builder;
        }

        public Scope getScope() {
            return isOnly() ? Scope.ONLY
                    : isIncludeDescendants() ? Scope.INCLUDING_DESCENDANTS : Scope.DEFAULT;
        }

        public void setScope(Scope scope) {
            Objects.requireNonNull(scope);
            setOnly(scope == Scope.ONLY);
            setIncludeDescendants(scope == Scope.INCLUDING_DESCENDANTS);
        }
    }

    public LockStatement() {}

    /**
     * Creates a new LockStatement
     *
     * @param table The table to lock
     * @param lockMode The lock mode
     */
    public LockStatement(Table table, LockMode lockMode) {
        setTable(table);
        this.lockMode = lockMode;
    }

    public LockStatement(Table table, LockMode lockMode, boolean noWait, Long waitSeconds) {
        this(table, lockMode);
        this.noWait = noWait;
        this.waitSeconds = waitSeconds;
    }

    private void checkValidState() {
        if (noWait && waitSeconds != null) {
            throw new IllegalStateException(
                    "A LOCK statement cannot have NOWAIT and WAIT at the same time");
        }
    }

    /**
     * Returns the first target for compatibility with the single-table API.
     *
     * @deprecated Use {@link #getTargets()}, which has every table.
     */
    @Deprecated
    public Table getTable() {
        return targets.isEmpty() ? null : targets.get(0).getTable();
    }

    /**
     * Replaces the first target table while preserving its scope and any further targets.
     *
     * @deprecated Use {@link #getTargets()}, which can be edited.
     */
    @Deprecated
    public void setTable(Table table) {
        if (targets.isEmpty()) {
            targets.add(new Target(table));
        } else {
            targets.get(0).setTable(table);
        }
    }

    public List<Target> getTargets() {
        return targets;
    }

    public boolean isUseTableKeyword() {
        return useTableKeyword;
    }

    /** Setting false also clears {@link #isTablesKeyword()}. */
    public void setUseTableKeyword(boolean useTableKeyword) {
        this.useTableKeyword = useTableKeyword;
        if (!useTableKeyword) {
            tablesKeyword = false;
        }
    }

    /** Whether the statement is spelled LOCK TABLES, as MySQL and MariaDB allow. */
    public boolean isTablesKeyword() {
        return tablesKeyword;
    }

    /** Setting true also sets {@link #isUseTableKeyword()}. */
    public void setTablesKeyword(boolean tablesKeyword) {
        this.tablesKeyword = tablesKeyword;
        if (tablesKeyword) {
            useTableKeyword = true;
        }
    }

    /** Returns null when IN ... MODE was omitted. */
    public LockMode getLockMode() {
        return lockMode;
    }

    public void setLockMode(LockMode lockMode) {
        this.lockMode = lockMode;
    }

    /**
     * @return True if the statement has a NOWAIT clause
     */
    public boolean isNoWait() {
        return noWait;
    }

    /**
     * Sets the NOWAIT-Flag.
     *
     * @param noWait True if the statement should have the NOWAIT clause
     */
    public void setNoWait(boolean noWait) {
        this.noWait = noWait;
        checkValidState();
    }

    /**
     * Sets the WAIT-Timeout. If this value is set, the Statement is rendered with WAIT
     * &lt;timeoutSeconds&gt;<br>
     * If the value is set to NULL, the WAIT-clause is skipped
     *
     * @param waitSeconds The number of seconds for the WAIT timeout or NULL to skip the WAIT clause
     */
    public void setWaitSeconds(Long waitSeconds) {
        this.waitSeconds = waitSeconds;
        checkValidState();
    }

    /**
     * @return The number of seconds in the WAIT clause, or NULL if the statement has no WAIT clause
     */
    public Long getWaitSeconds() {
        return waitSeconds;
    }

    public StringBuilder appendTo(StringBuilder builder) {
        builder.append("LOCK ");
        if (tablesKeyword) {
            builder.append("TABLES ");
        } else if (useTableKeyword) {
            builder.append("TABLE ");
        }
        for (int i = 0; i < targets.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            targets.get(i).appendTo(builder);
        }
        if (lockMode != null) {
            builder.append(" IN ").append(lockMode.getValue()).append(" MODE");
        }
        if (noWait) {
            builder.append(" NOWAIT");
        } else if (waitSeconds != null) {
            builder.append(" WAIT ").append(waitSeconds);
        }
        return builder;
    }

    @Override
    public String toString() {
        return appendTo(new StringBuilder()).toString();
    }

    @Override
    public <T, S> T accept(StatementVisitor<T> statementVisitor, S context) {
        return statementVisitor.visit(this, context);
    }

}

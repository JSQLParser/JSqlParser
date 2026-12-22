/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2020 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.show;

import java.util.Locale;
import java.util.function.Consumer;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.statement.StatementVisitor;

import java.util.EnumSet;

/**
 * A {@code SHOW [EXTENDED] [FULL] TABLES [{FROM | IN} db] [LIKE 'pattern' | WHERE expr]} statement.
 *
 * <p>
 * The database and the filter are held by {@link ShowDbSelection} and {@link ShowFilter}, shared
 * with the other MySQL {@code SHOW} statements; the separate selection mode, database name,
 * {@code LIKE} and {@code WHERE} accessors read and write them.
 * </p>
 *
 * @see <a href="https://dev.mysql.com/doc/refman/8.4/en/show-tables.html">MySQL show tables</a>
 */
public class ShowTablesStatement extends ShowFilteredStatement {

    private EnumSet<Modifiers> modifiers;

    public EnumSet<Modifiers> getModifiers() {
        return modifiers;
    }

    public void setModifiers(EnumSet<Modifiers> modifiers) {
        this.modifiers = modifiers;
    }

    /** {@code FROM} or {@code IN}, or null without a database. */
    public SelectionMode getSelectionMode() {
        return getDbSelection() == null ? null : getDbSelection().getSelectionMode();
    }

    /** Sets the keyword before the database name, which is kept until the name is set. */
    public void setSelectionMode(SelectionMode selectionMode) {
        if (selectionMode == null && !ShowDbSelection.isPresent(getDbSelection())) {
            setDbSelection(null);
        } else {
            setDbSelection(ShowDbSelection.updateSelectionMode(getDbSelection(), selectionMode));
        }
    }

    @Override
    public StringBuilder appendTo(StringBuilder builder, Consumer<Expression> printer) {
        builder.append("SHOW");
        if (modifiers != null && modifiers.contains(Modifiers.EXTENDED)) {
            builder.append(" EXTENDED");
        }
        if (modifiers != null && modifiers.contains(Modifiers.FULL)) {
            builder.append(" FULL");
        }
        builder.append(" TABLES");
        return appendClausesTo(builder, printer);
    }

    @Override
    public <T, S> T accept(StatementVisitor<T> statementVisitor, S context) {
        return statementVisitor.visit(this, context);
    }

    public ShowTablesStatement withModifiers(EnumSet<Modifiers> modifiers) {
        this.setModifiers(modifiers);
        return this;
    }

    public ShowTablesStatement withDbSelection(ShowDbSelection dbSelection) {
        this.setDbSelection(dbSelection);
        return this;
    }

    public ShowTablesStatement withFilter(ShowFilter filter) {
        this.setFilter(filter);
        return this;
    }

    /**
     * The keyword before a database name in the MySQL {@code SHOW} statements, shared by all of
     * them.
     */
    public enum SelectionMode {
        FROM, IN;

        public static SelectionMode from(String mode) {
            return Enum.valueOf(SelectionMode.class, mode.toUpperCase(Locale.ROOT));
        }
    }

    public enum Modifiers {
        EXTENDED, FULL;

        public static Modifiers from(String modifier) {
            return Enum.valueOf(Modifiers.class, modifier.toUpperCase(Locale.ROOT));
        }
    }
}

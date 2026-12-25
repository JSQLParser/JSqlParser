/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A view of a constraint declared by a table element: an option of a column definition or a
 * table-level constraint, in CREATE TABLE or in an ALTER TABLE action. Its source nodes remain
 * editable; no constraint data is copied. A column declaration retains its owning column rather
 * than manufacturing a table constraint or a key-column list.
 *
 * @see CreateTable#getConstraints()
 * @see #fromElement(TableElement)
 */
public final class ConstraintDeclaration {
    private final ColumnDefinition column;
    private final ColumnOption columnOption;
    private final NamedConstraint constraint;

    ConstraintDeclaration(ColumnDefinition column, ColumnOption columnOption) {
        this.column = column;
        this.columnOption = columnOption;
        this.constraint = null;
    }

    ConstraintDeclaration(NamedConstraint constraint) {
        this.column = null;
        this.columnOption = null;
        this.constraint = constraint;
    }

    /**
     * Returns the constraints one table element declares, in source order: one declaration per
     * constraint option of a column definition, the constraint itself for a table-level constraint,
     * and none for an index or another element. A column option counts when it holds a constraint
     * node or when its kind is a constraint kind, such as REFERENCES or an explicit NOT NULL;
     * ordinary DEFAULT, NULL and raw options do not.
     *
     * <p>
     * The list is an unmodifiable membership snapshot; each view reads the original nodes.
     */
    public static List<ConstraintDeclaration> fromElement(TableElement element) {
        if (element instanceof NamedConstraint) {
            return Collections.singletonList(new ConstraintDeclaration((NamedConstraint) element));
        }
        if (!(element instanceof ColumnDefinition)
                || ((ColumnDefinition) element).getColumnOptions() == null) {
            return Collections.emptyList();
        }
        ColumnDefinition column = (ColumnDefinition) element;
        List<ConstraintDeclaration> declarations = new ArrayList<>();
        for (ColumnOption option : column.getColumnOptions()) {
            if (option.getKind() == ColumnOption.Kind.CONSTRAINT && option.getConstraint() != null
                    || option.getConstraintKind() != ConstraintKind.OTHER) {
                declarations.add(new ConstraintDeclaration(column, option));
            }
        }
        return Collections.unmodifiableList(declarations);
    }

    /**
     * Returns the current kind, or OTHER if it is unknown or an option no longer declares a
     * constraint.
     */
    public ConstraintKind getKind() {
        if (columnOption != null) {
            return columnOption.getConstraintKind();
        }
        return constraint.getKind() != null ? constraint.getKind() : ConstraintKind.OTHER;
    }

    /** Returns the original owning column, or null for a table-level declaration. */
    public ColumnDefinition getColumn() {
        return column;
    }

    /** Returns the original column option, or null for a table-level declaration. */
    public ColumnOption getColumnOption() {
        return columnOption;
    }

    /**
     * Returns the original constraint node, including a column's nested constraint. REFERENCES and
     * nullability column options have no NamedConstraint node; use getColumnOption() for them.
     */
    public NamedConstraint getConstraint() {
        return columnOption == null ? constraint : columnOption.getConstraint();
    }
}

/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.alter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.ReferentialAction;
import net.sf.jsqlparser.statement.ReferentialAction.Action;
import net.sf.jsqlparser.statement.ReferentialAction.Type;
import net.sf.jsqlparser.statement.create.table.ColDataType;
import net.sf.jsqlparser.statement.create.table.ColumnDefinition;
import net.sf.jsqlparser.statement.create.table.ForeignKeyConstraint;
import net.sf.jsqlparser.statement.create.table.Index;
import net.sf.jsqlparser.statement.create.table.NamedConstraint;
import net.sf.jsqlparser.statement.create.table.KeyConstraint;
import net.sf.jsqlparser.statement.create.table.TableElement;
import net.sf.jsqlparser.statement.create.table.TableElementList;
import net.sf.jsqlparser.statement.create.table.IndexOptionSource;
import net.sf.jsqlparser.statement.create.table.ConstraintKind;
import net.sf.jsqlparser.statement.create.table.PartitionDefinition;
import net.sf.jsqlparser.statement.create.table.TableOption;
import net.sf.jsqlparser.statement.create.table.TablePartitioning;
import net.sf.jsqlparser.statement.select.PlainSelect;

@SuppressWarnings({"PMD.CyclomaticComplexity"})
public class AlterExpression implements Serializable {

    public enum TableRenameKeyword {
        NONE, TO, AS
    }

    private AlterOperation operation;
    private String optionalSpecifier;
    private Table newTable;
    private TableRenameKeyword tableRenameKeyword = TableRenameKeyword.TO;
    private String columnName;
    // private ColDataType dataType;
    private String columnOldName;
    private List<ColumnDataType> colDataTypeList;
    private List<TableElement> addGroupElements;
    private List<ColumnDropNotNull> columnDropNotNullList;
    private List<ColumnSetNotNull> columnSetNotNullList;
    private List<ColumnDropDefault> columnDropDefaultList;
    private List<ColumnSetDefault> columnSetDefaultList;
    private List<ColumnSetVisibility> columnSetVisibilityList;

    private List<String> dropColumns;
    private Index index = null;
    private Index oldIndex = null;
    private NamedConstraint constraint;
    private String newConstraintName;
    private String constraintName;
    private boolean usingIfExists;

    private boolean useEqual;

    private List<String> partitions;
    private List<PartitionDefinition> partitionDefinitions;
    private List<ConstraintState> constraints;
    private List<String> parameters;

    private ConvertType convertType;
    private boolean useCharsetKeyword;
    private boolean hasEqualForCharacterSet;
    private boolean hasEqualForCollate;

    private String characterSet;
    private String collation;
    private boolean defaultCollateSpecified;
    private String lockOption;
    private String algorithmOption;
    private String engineOption;
    private String commentText;
    private String tableOption;

    private boolean hasColumn = false;
    private boolean hasColumns = false;


    private boolean useBrackets = false;

    // T-SQL/Snowflake ADD lists items comma-separated, without brackets.
    private boolean bareAddList = false;

    private boolean useIfNotExists = false;

    private String partitionType;
    private Expression partitionExpression;
    private List<String> partitionColumns;
    private int coalescePartitionNumber;

    private String exchangePartitionTableName;
    private boolean exchangePartitionWithValidation;
    private boolean exchangePartitionWithoutValidation;

    private int keyBlockSize;

    private String constraintSymbol;
    private boolean enforced;
    private String constraintType;
    private boolean invisible;

    /** Returns the active structured column rename, or null when no such action is exposed. */
    public ColumnRenameAction getColumnRename() {
        return null;
    }

    public Index getOldIndex() {
        return oldIndex;
    }

    public void setOldIndex(Index oldIndex) {
        this.oldIndex = oldIndex;
    }

    public boolean hasColumn() {
        return hasColumn;
    }

    public boolean hasColumns() {
        return hasColumns;
    }

    public boolean useBrackets() {
        return useBrackets;
    }

    public void useBrackets(boolean useBrackets) {
        this.useBrackets = useBrackets;
    }

    public boolean isBareAddList() {
        return bareAddList;
    }

    public void setBareAddList(boolean bareAddList) {
        this.bareAddList = bareAddList;
    }

    public void hasColumn(boolean hasColumn) {
        this.hasColumn = hasColumn;
    }

    public void hasColumns(boolean hasColumns) {
        this.hasColumns = hasColumns;
    }

    /**
     * @deprecated Use {@link #getConstraint()} with
     *             {@link net.sf.jsqlparser.statement.create.table.ForeignKeyConstraint} instead.
     */
    @Deprecated
    public String getFkSourceSchema() {
        Table table = getForeignKeyTable();
        return table == null ? null : table.getSchemaName();
    }

    /**
     * Updates only the referenced schema identifier, preserving its quoting and the table's other
     * name parts. Uses the creation and replacement policy of {@link #setFkColumns(List)}.
     *
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a
     *             {@link net.sf.jsqlparser.statement.create.table.ForeignKeyConstraint} instead.
     */
    @Deprecated
    public void setFkSourceSchema(String fkSourceSchema) {
        setForeignKeyTablePart(fkSourceSchema, 1);
    }

    public String getCommentText() {
        return commentText;
    }

    public void setCommentText(String commentText) {
        this.commentText = commentText;
    }

    /**
     * @deprecated Use {@link #getStructuredTableOption()}. The TABLESPACE of DISCARD PARTITION and
     *             IMPORT PARTITION is part of {@link #getOperation()}.
     */
    @Deprecated
    public String getTableOption() {
        return tableOption;
    }

    /**
     * @deprecated Use {@link AlterExpressionTableOption#setStructuredTableOption(TableOption)}.
     */
    @Deprecated
    public void setTableOption(String tableOption) {
        this.tableOption = tableOption;
    }

    public AlterOperation getOperation() {
        return operation;
    }

    public void setOperation(AlterOperation operation) {
        this.operation = operation;
    }

    public String getOptionalSpecifier() {
        return optionalSpecifier;
    }

    public void setOptionalSpecifier(String optionalSpecifier) {
        this.optionalSpecifier = optionalSpecifier;
    }

    /**
     * Updates the stored foreign key's referential action without replacing its object or column
     * list. A null action removes it. Uses the creation and replacement policy of
     * {@link #setFkColumns(List)}.
     *
     * @param type
     * @param action
     * @throws IllegalStateException if a non-null action would replace a different definition
     * @deprecated Standalone FK fields are deprecated. Use a
     *             {@link net.sf.jsqlparser.statement.create.table.ForeignKeyConstraint} via
     *             {@link #setConstraint(NamedConstraint)} instead.
     */
    @Deprecated
    public void setReferentialAction(Type type, Action action) {
        setReferentialAction(type, action, true);
    }

    /**
     * @deprecated Standalone FK fields are deprecated.
     */
    @Deprecated
    public AlterExpression withReferentialAction(Type type, Action action) {
        setReferentialAction(type, action);
        return this;
    }

    /**
     * @param type
     * @deprecated Standalone FK fields are deprecated.
     */
    @Deprecated
    public void removeReferentialAction(Type type) {
        setReferentialAction(type, null, false);
    }

    /**
     * Returns the action owned by the stored foreign key, or null when absent. Changes to the
     * returned object are reflected in the constraint.
     *
     * @param type
     * @return
     * @deprecated Standalone FK fields are deprecated.
     */
    @Deprecated
    public ReferentialAction getReferentialAction(Type type) {
        ForeignKeyConstraint foreignKey = getForeignKeyConstraint();
        return foreignKey == null ? null : foreignKey.getReferentialAction(type);
    }

    private void setReferentialAction(Type type, Action action, boolean set) {
        ForeignKeyConstraint foreignKey = foreignKeyForUpdate(set && action != null);
        if (foreignKey != null) {
            if (set && action != null) {
                foreignKey.setReferentialAction(type, action);
            } else {
                foreignKey.removeReferentialAction(type);
            }
        }
    }

    /**
     * @return
     * @deprecated use {@link #getReferentialAction(ReferentialAction.Type)}
     */
    @Deprecated
    public boolean isOnDeleteCascade() {
        ReferentialAction found = getReferentialAction(Type.DELETE);
        return found != null && Action.CASCADE.equals(found.getAction());
    }

    /**
     * @param onDeleteCascade
     * @deprecated use
     *             {@link #setReferentialAction(ReferentialAction.Type, ReferentialAction.Action, boolean)}
     */
    @Deprecated
    public void setOnDeleteCascade(boolean onDeleteCascade) {
        setReferentialAction(Type.DELETE, Action.CASCADE, onDeleteCascade);
    }

    /**
     * @return
     * @deprecated use {@link #getReferentialAction(ReferentialAction.Type)}
     */
    @Deprecated
    public boolean isOnDeleteRestrict() {
        ReferentialAction found = getReferentialAction(Type.DELETE);
        return found != null && Action.RESTRICT.equals(found.getAction());
    }

    /**
     * @param onDeleteRestrict
     * @deprecated use
     *             {@link #setReferentialAction(ReferentialAction.Type, ReferentialAction.Action, boolean)}
     */
    @Deprecated
    public void setOnDeleteRestrict(boolean onDeleteRestrict) {
        setReferentialAction(Type.DELETE, Action.RESTRICT, onDeleteRestrict);
    }

    /**
     * @return
     * @deprecated use {@link #getReferentialAction(ReferentialAction.Type)}
     */
    @Deprecated
    public boolean isOnDeleteSetNull() {
        ReferentialAction found = getReferentialAction(Type.DELETE);
        return found != null && Action.SET_NULL.equals(found.getAction());
    }

    /**
     * @param onDeleteSetNull
     * @deprecated use
     *             {@link #setReferentialAction(ReferentialAction.Type, ReferentialAction.Action, boolean)}
     */
    @Deprecated
    public void setOnDeleteSetNull(boolean onDeleteSetNull) {
        setReferentialAction(Type.DELETE, Action.SET_NULL, onDeleteSetNull);
    }

    /**
     * Returns a rendered snapshot of the stored foreign key's elements, or null when absent.
     * Changing the snapshot does not change the constraint; use {@link #setFkColumns(List)} to
     * replace its keys, or {@link ForeignKeyConstraint#getColumns()} for structured edits.
     *
     * @deprecated Use {@link #getConstraint()} with a {@link ForeignKeyConstraint} instead.
     */
    @Deprecated
    public List<String> getFkColumns() {
        ForeignKeyConstraint foreignKey = getForeignKeyConstraint();
        return foreignKey == null || foreignKey.getColumns() == null ? null
                : foreignKey.getColumnsNames();
    }

    /**
     * Replaces the stored foreign key's elements with opaque names without parsing or retaining
     * element attributes. A non-null value creates a foreign key when no definition exists, but
     * never replaces a different constraint or an ordinary index; use
     * {@link #setConstraint(NamedConstraint)} to replace a definition explicitly. A null value
     * clears existing foreign-key elements without creating a constraint. Other actions and their
     * rendering precedence are unchanged.
     *
     * @throws IllegalStateException if a non-null value would replace a different definition
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a
     *             {@link net.sf.jsqlparser.statement.create.table.ForeignKeyConstraint} instead.
     */
    @Deprecated
    public void setFkColumns(List<String> fkColumns) {
        ForeignKeyConstraint foreignKey = foreignKeyForUpdate(fkColumns != null);
        if (foreignKey != null) {
            if (fkColumns == null) {
                foreignKey.setColumns(null);
            } else {
                foreignKey.setColumnsNames(fkColumns);
            }
        }
    }

    /**
     * @deprecated Use {@link #getConstraint()} with
     *             {@link net.sf.jsqlparser.statement.create.table.ForeignKeyConstraint} instead.
     */
    @Deprecated
    public String getFkSourceTable() {
        Table table = getForeignKeyTable();
        return table == null ? null : table.getName();
    }

    /**
     * Updates only the referenced table identifier, preserving its quoting and the table's other
     * name parts. Uses the creation and replacement policy of {@link #setFkColumns(List)}.
     *
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a
     *             {@link net.sf.jsqlparser.statement.create.table.ForeignKeyConstraint} instead.
     */
    @Deprecated
    public void setFkSourceTable(String fkSourceTable) {
        setForeignKeyTablePart(fkSourceTable, 0);
    }

    private ForeignKeyConstraint getForeignKeyConstraint() {
        NamedConstraint stored = storedConstraint();
        return stored instanceof ForeignKeyConstraint ? (ForeignKeyConstraint) stored : null;
    }

    private ForeignKeyConstraint foreignKeyForUpdate(boolean create) {
        ForeignKeyConstraint foreignKey = getForeignKeyConstraint();
        if (foreignKey == null && create) {
            if (storedConstraint() != null || index != null || getPkColumns() != null
                    || getUkColumns() != null) {
                throw new IllegalStateException(
                        "Foreign-key setters cannot replace an existing definition; use setConstraint");
            }
            foreignKey = new ForeignKeyConstraint();
            setConstraint(foreignKey);
        }
        return foreignKey;
    }

    private Table getForeignKeyTable() {
        ForeignKeyConstraint foreignKey = getForeignKeyConstraint();
        return foreignKey == null ? null : foreignKey.getTable();
    }

    private void setForeignKeyTablePart(String value, int partIndex) {
        ForeignKeyConstraint foreignKey = foreignKeyForUpdate(value != null);
        if (foreignKey == null || foreignKey.getTable() == null && value == null) {
            return;
        }
        if (foreignKey.getTable() == null) {
            foreignKey.setTable(new Table());
        }
        Table table = foreignKey.getTable();
        // Table stores identifier parts in name-first order. Updating raw parts avoids splitting
        // quoted identifiers containing dots and leaves the existing Table object attached.
        List<String> parts = new ArrayList<>(table.getNameParts());
        while (parts.size() <= partIndex) {
            parts.add(null);
        }
        parts.set(partIndex, value);
        table.setNameParts(parts);
    }

    /**
     * Returns the mutable column list, filtering out the other declarations of a mixed ADD group.
     */
    public List<ColumnDataType> getColDataTypeList() {
        if (hasAddGroupElements()) {
            return new TableElementList<>(addGroupElements, ColumnDataType.class);
        }
        return colDataTypeList;
    }

    /**
     * Returns the mutable declarations of a mixed ADD group in source order: a parenthesized group,
     * or a SQL Server or Snowflake ADD list without parentheses that declares a table constraint.
     * Parsed columns are {@link ColumnDataType} nodes shared with {@link #getColDataTypeList()}.
     */
    public List<TableElement> getAddGroupElements() {
        return addGroupElements;
    }

    /** Copies the group membership, retaining the mutable column, index and constraint nodes. */
    public void setAddGroupElements(List<TableElement> elements) {
        addGroupElements = elements == null ? null : new ArrayList<>(elements);
        if (elements != null) {
            colDataTypeList = null;
            constraint = null;
            index = null;
            useBrackets = true;
        }
    }

    public boolean hasAddGroupElements() {
        return operation == AlterOperation.ADD && addGroupElements != null;
    }

    private <E extends TableElement> E firstAddGroupElement(Class<E> type) {
        int i = addGroupElementIndex(type, false);
        return i < 0 ? null : type.cast(addGroupElements.get(i));
    }

    private <E extends TableElement> void replaceFirstAddGroupElement(Class<E> type, E element) {
        replaceAddGroupElement(addGroupElementIndex(type, false), element);
    }

    /**
     * The constraint the single-constraint accessors read and edit in a mixed ADD group: the first
     * one in parentheses, the last one in a SQL Server or Snowflake list without parentheses, where
     * these accessors have always read the constraint written last.
     */
    private int legacyGroupConstraintIndex() {
        return addGroupElementIndex(NamedConstraint.class, bareAddList);
    }

    private int addGroupElementIndex(Class<? extends TableElement> type, boolean last) {
        int found = -1;
        for (int i = 0; i < addGroupElements.size(); i++) {
            if (type.isInstance(addGroupElements.get(i))) {
                found = i;
                if (!last) {
                    break;
                }
            }
        }
        return found;
    }

    private void replaceAddGroupElement(int i, TableElement element) {
        if (i < 0) {
            if (element != null) {
                addGroupElements.add(element);
            }
        } else if (element == null) {
            addGroupElements.remove(i);
        } else {
            addGroupElements.set(i, element);
        }
    }

    /**
     * The constraint stored for this action: the field, or the constraint a SQL Server or Snowflake
     * ADD list without parentheses wrote last.
     */
    private NamedConstraint storedConstraint() {
        if (hasAddGroupElements() && bareAddList) {
            int i = legacyGroupConstraintIndex();
            return i < 0 ? null : (NamedConstraint) addGroupElements.get(i);
        }
        return constraint;
    }

    public void addColDataType(String columnName, ColDataType colDataType) {
        addColDataType(new ColumnDataType(columnName, false, colDataType, null));
    }

    public void addColDataType(ColumnDataType columnDataType) {
        if (hasAddGroupElements()) {
            addGroupElements.add(columnDataType);
            return;
        }
        if (colDataTypeList == null) {
            colDataTypeList = new ArrayList<>();
        }
        colDataTypeList.add(columnDataType);
    }

    public void addColDropNotNull(ColumnDropNotNull columnDropNotNull) {
        if (columnDropNotNullList == null) {
            columnDropNotNullList = new ArrayList<>();
        }
        columnDropNotNullList.add(columnDropNotNull);
    }

    public void addColSetNotNull(ColumnSetNotNull columnSetNotNull) {
        if (columnSetNotNullList == null) {
            columnSetNotNullList = new ArrayList<>();
        }
        columnSetNotNullList.add(columnSetNotNull);
    }

    public List<ColumnDropDefault> getColumnDropDefaultList() {
        return columnDropDefaultList;
    }

    public void addColDropDefault(ColumnDropDefault columnDropDefault) {
        if (columnDropDefaultList == null) {
            columnDropDefaultList = new ArrayList<>();
        }
        columnDropDefaultList.add(columnDropDefault);
    }

    public void addColSetDefault(ColumnSetDefault columnSetDefault) {
        if (columnSetDefaultList == null) {
            columnSetDefaultList = new ArrayList<>();
        }
        columnSetDefaultList.add(columnSetDefault);
    }

    public List<ColumnSetDefault> getColumnSetDefaultList() {
        return columnSetDefaultList;
    }

    /**
     * Returns this action's active SET DEFAULT entries through the same API used by ALTER VIEW. The
     * list is read-only; its entries are the original mutable AST objects, not copies. Use the
     * existing action-specific API to add or remove entries.
     */
    public List<ColumnDefaultAction> getColumnDefaults() {
        if (!usesColumnActionBody() || columnSetDefaultList == null
                || columnDropDefaultList != null && !columnDropDefaultList.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(columnSetDefaultList);
    }

    /**
     * Returns active ALTER COLUMN identity actions without treating them as data-type changes. The
     * list is an unmodifiable membership snapshot; its entries are the original mutable column
     * nodes. Request a new list after adding, removing or changing actions. Subclasses that render
     * a different body override this method to exclude inactive inherited column definitions.
     */
    public List<ColumnIdentityAction> getColumnIdentityActions() {
        if (hasExplicitConstraintHeader() || isRenameOperation() || hasAlterColumnValueActions()) {
            return Collections.emptyList();
        }
        return getColumnIdentityActionsFromDefinitions();
    }

    /** Returns identity actions when this body's general column-definition branch is active. */
    protected List<ColumnIdentityAction> getColumnIdentityActionsFromDefinitions() {
        if (operation != AlterOperation.ALTER || colDataTypeList == null
                || columnName != null || commentText != null) {
            return Collections.emptyList();
        }
        List<ColumnIdentityAction> actions = new ArrayList<>();
        for (ColumnDataType column : colDataTypeList) {
            if (column.getIdentityAlterations() != null
                    && !column.getIdentityAlterations().isEmpty()) {
                actions.add(column);
            }
        }
        return Collections.unmodifiableList(actions);
    }

    public void addColSetVisibility(ColumnSetVisibility columnSetVisibility) {
        if (columnSetVisibilityList == null) {
            columnSetVisibilityList = new ArrayList<>();
        }
        columnSetVisibilityList.add(columnSetVisibility);
    }

    public List<ColumnSetVisibility> getColumnSetVisibilityList() {
        return columnSetVisibilityList;
    }

    /**
     * Returns the referenced-column list owned by the stored foreign key, or null when absent.
     * Changes to the returned list are reflected in the constraint.
     *
     * @deprecated Use {@link #getConstraint()} with a {@link ForeignKeyConstraint} instead.
     */
    @Deprecated
    public List<String> getFkSourceColumns() {
        ForeignKeyConstraint foreignKey = getForeignKeyConstraint();
        return foreignKey == null ? null : foreignKey.getReferencedColumnNames();
    }

    /**
     * Uses the creation and replacement policy of {@link #setFkColumns(List)}.
     *
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a
     *             {@link net.sf.jsqlparser.statement.create.table.ForeignKeyConstraint} instead.
     */
    @Deprecated
    public void setFkSourceColumns(List<String> fkSourceColumns) {
        ForeignKeyConstraint foreignKey = foreignKeyForUpdate(fkSourceColumns != null);
        if (foreignKey != null) {
            foreignKey.setReferencedColumnNames(fkSourceColumns);
        }
    }

    public String getNewTableName() {
        return newTable == null ? null : newTable.getFullyQualifiedName();
    }

    public void setNewTableName(String newTableName) {
        newTable = newTableName == null ? null : new Table(newTableName, false);
    }

    /** Returns the structured destination of a table rename. */
    public Table getNewTable() {
        return newTable;
    }

    public void setNewTable(Table newTable) {
        this.newTable = newTable;
    }

    public AlterExpression withNewTable(Table newTable) {
        setNewTable(newTable);
        return this;
    }

    public TableRenameKeyword getTableRenameKeyword() {
        return tableRenameKeyword;
    }

    public void setTableRenameKeyword(TableRenameKeyword tableRenameKeyword) {
        this.tableRenameKeyword = tableRenameKeyword;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    @Deprecated
    public String getColOldName() {
        return getColumnOldName();
    }

    @Deprecated
    public void setColOldName(String columnOldName) {
        setColumnOldName(columnOldName);
    }

    public String getColumnOldName() {
        return columnOldName;
    }

    public void setColumnOldName(String columnOldName) {
        this.columnOldName = columnOldName;
    }

    /**
     * Returns the constraint name, including any SQL identifier quotes. For named
     * {@link AlterOperation#DROP_FOREIGN_KEY} and {@link AlterOperation#DROP_CHECK} actions, this
     * is the deletion target; {@link #getPkColumns()} is not used.
     */
    public String getConstraintName() {
        return this.constraintName;
    }

    public void setConstraintName(final String constraintName) {
        this.constraintName = constraintName;
    }

    public boolean isUsingIfExists() {
        return usingIfExists;
    }

    public void setUsingIfExists(boolean usingIfExists) {
        this.usingIfExists = usingIfExists;
    }

    /**
     * Returns the stored key definition, or null for another definition. The returned object is
     * shared with {@link #getConstraint()} and can be edited directly.
     */
    public KeyConstraint getKeyConstraint() {
        NamedConstraint stored = storedConstraint();
        return stored instanceof KeyConstraint ? (KeyConstraint) stored : null;
    }

    /**
     * Returns the owned mutable column targets for parenthesized DROP, DROP UNIQUE or DROP FOREIGN
     * KEY syntax, or null when omitted. Stored targets are independent of any ADD definition.
     */
    public List<String> getDropColumns() {
        return dropColumns;
    }

    /** Copies the supplied targets without changing the operation or any stored definition. */
    public void setDropColumns(List<String> dropColumns) {
        this.dropColumns = dropColumns == null ? null : new ArrayList<>(dropColumns);
    }

    public AlterExpression withDropColumns(List<String> dropColumns) {
        setDropColumns(dropColumns);
        return this;
    }

    public AlterExpression addDropColumns(String... columns) {
        return addDropColumns(Arrays.asList(columns));
    }

    public AlterExpression addDropColumns(Collection<String> columns) {
        if (dropColumns == null) {
            dropColumns = new ArrayList<>();
        }
        dropColumns.addAll(columns);
        return this;
    }

    /**
     * Returns a rendered snapshot of the stored PRIMARY KEY's elements, or null when absent. For
     * DROP, DROP UNIQUE and DROP FOREIGN KEY operations this legacy accessor instead returns a
     * snapshot of {@link #getDropColumns()}. Snapshot edits never change the AST. New code should
     * use {@link #getKeyConstraint()} or {@link #getDropColumns()} explicitly.
     *
     * @deprecated Use {@link #getKeyConstraint()} for a PRIMARY KEY and {@link #getDropColumns()}
     *             for a DROP action.
     */
    @Deprecated
    public List<String> getPkColumns() {
        if (usesLegacyDropColumns()) {
            return dropColumns == null ? null : new ArrayList<>(dropColumns);
        }
        return hasKeyConstraint(ConstraintKind.PRIMARY_KEY)
                ? ((KeyConstraint) storedConstraint()).getColumnsNames()
                : null;
    }

    /**
     * Replaces PRIMARY KEY elements with opaque names, without parsing or retaining element
     * attributes. A non-null list creates a definition when none exists; a competing definition
     * must be replaced explicitly using {@link #setConstraint(NamedConstraint)}. Null clears only
     * an existing PRIMARY KEY's elements and does not create a definition. With DROP, DROP UNIQUE
     * or DROP FOREIGN KEY already selected, delegates to {@link #setDropColumns(List)} instead. Set
     * the operation first for this legacy DROP alias; new builders should use setDropColumns.
     *
     * @throws IllegalStateException if a non-null list would replace another definition
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint} for a
     *             PRIMARY KEY and {@link #setDropColumns(List)} for a DROP action.
     */
    @Deprecated
    public void setPkColumns(List<String> pkColumns) {
        if (usesLegacyDropColumns()) {
            setDropColumns(pkColumns);
            return;
        }
        KeyConstraint key = keyForUpdate(ConstraintKind.PRIMARY_KEY, pkColumns != null);
        if (key != null) {
            key.setColumnsNames(pkColumns);
        }
    }

    /**
     * Returns a snapshot of the stored UNIQUE's elements, or null when absent. Changing the
     * snapshot does not change the constraint; use {@link #setUkColumns(List)} to replace its keys,
     * or {@link KeyConstraint#getColumns()} for structured edits.
     *
     * @deprecated Use {@link #getKeyConstraint()} and {@link KeyConstraint#getColumns()}.
     */
    @Deprecated
    public List<String> getUkColumns() {
        return hasKeyConstraint(ConstraintKind.UNIQUE)
                ? ((KeyConstraint) storedConstraint()).getColumnsNames()
                : null;
    }

    /**
     * Replaces a structured UNIQUE's elements using {@link KeyConstraint#setColumnsNames(List)}.
     * The strings are not parsed and existing element attributes are not retained, even when the
     * rendered SQL is unchanged. Use {@link KeyConstraint#setColumns(List)} to preserve structured
     * elements. A non-null list creates a UNIQUE definition only when none exists; a competing
     * definition must be replaced explicitly. Null clears only an existing UNIQUE's elements.
     *
     * @throws IllegalStateException if a non-null list would replace another definition
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint}.
     */
    @Deprecated
    public void setUkColumns(List<String> ukColumns) {
        KeyConstraint key = keyForUpdate(ConstraintKind.UNIQUE, ukColumns != null);
        if (key != null) {
            key.setColumnsNames(ukColumns);
        }
    }

    private boolean usesLegacyDropColumns() {
        return operation == AlterOperation.DROP || operation == AlterOperation.DROP_UNIQUE
                || operation == AlterOperation.DROP_FOREIGN_KEY;
    }

    private boolean hasKeyConstraint(ConstraintKind kind) {
        NamedConstraint stored = storedConstraint();
        return stored instanceof KeyConstraint && stored.getKind() == kind;
    }

    private KeyConstraint keyForUpdate(ConstraintKind kind, boolean create) {
        if (hasKeyConstraint(kind)) {
            return (KeyConstraint) storedConstraint();
        }
        if (!create) {
            return null;
        }
        if (storedConstraint() != null || index != null || getFkColumns() != null) {
            throw new IllegalStateException(
                    "Key setters cannot replace an existing definition; use setConstraint");
        }
        KeyConstraint key = new KeyConstraint()
                .withType(kind == ConstraintKind.PRIMARY_KEY ? "PRIMARY KEY" : "UNIQUE");
        setConstraint(key);
        return key;
    }

    /** @deprecated Use {@link #getKeyConstraint()} and {@link KeyConstraint#getIndexName()}. */
    @Deprecated
    public String getUkName() {
        return hasKeyConstraint(ConstraintKind.UNIQUE)
                ? ((KeyConstraint) storedConstraint()).getIndexName()
                : null;
    }

    /**
     * Uses the creation and replacement policy of {@link #setUkColumns(List)}.
     *
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint}.
     */
    @Deprecated
    public void setUkName(String ukName) {
        KeyConstraint key = keyForUpdate(ConstraintKind.UNIQUE, ukName != null);
        if (key != null) {
            key.setIndexName(ukName);
        }
    }

    /** Returns the ordinary index, or the first ordinary index in a mixed ADD group. */
    public Index getIndex() {
        if (hasAddGroupElements()) {
            return firstAddGroupElement(Index.class);
        }
        return index;
    }

    /**
     * Returns the constraint kind explicitly declared or targeted by the active action. Named
     * DROP/ALTER CONSTRAINT actions return OTHER because their SQL does not identify the kind; no
     * catalogue lookup or inference from an inactive Index field is performed. Column actions
     * return OTHER: inspect their ColumnOption nodes for inline constraints.
     */
    public ConstraintKind getConstraintKind() {
        if (hasExplicitConstraintHeader()) {
            return ConstraintKind.fromType(getConstraintType());
        }
        if (operation == null || isRenameOperation()) {
            return ConstraintKind.OTHER;
        }
        switch (operation) {
            case DROP_PRIMARY_KEY:
            case ALTER_PRIMARY_KEY:
                return ConstraintKind.PRIMARY_KEY;
            case DROP_UNIQUE:
                return ConstraintKind.UNIQUE;
            case DROP_FOREIGN_KEY:
                return ConstraintKind.FOREIGN_KEY;
            case DROP_CHECK:
                return ConstraintKind.CHECK;
            case ADD:
                return getAddedConstraintKind();
            default:
                return ConstraintKind.OTHER;
        }
    }

    private boolean hasExplicitConstraintHeader() {
        return constraintType != null && constraintSymbol != null
                && (operation == AlterOperation.ADD || operation == AlterOperation.ALTER);
    }

    private ConstraintKind getAddedConstraintKind() {
        if (hasColumnOrNamedTarget()) {
            return ConstraintKind.OTHER;
        }
        if (constraint != null) {
            return constraint.getKind() != null ? constraint.getKind() : ConstraintKind.OTHER;
        }
        if (index != null) {
            return ConstraintKind.OTHER;
        }
        return ConstraintKind.OTHER;
    }

    private boolean hasColumnOrNamedTarget() {
        return oldIndex != null || hasGeneralBodyTarget();
    }

    private boolean hasGeneralBodyTarget() {
        return columnName != null || colDataTypeList != null || constraintName != null
                || commentText != null || columnSetNotNullList != null
                || columnDropNotNullList != null
                || columnDropDefaultList != null && !columnDropDefaultList.isEmpty();
    }

    /**
     * Whether the active ADD body uses the complete table-definition renderer. Legacy constraint
     * headers and specialized action bodies use their own renderers. Stored definitions remain
     * accessible even when another payload takes precedence.
     */
    public boolean hasActiveTableDefinition() {
        return operation == AlterOperation.ADD && (constraint != null || index != null)
                && usesGeneralBody() && !hasGeneralBodyTarget();
    }

    /**
     * Returns the original definition contributing to the current body, or null when another
     * payload takes precedence. A legacy constraint header renders only its key elements, not every
     * option of the returned definition. Stored definitions remain available through
     * {@link #getConstraint()} and {@link #getIndex()}.
     */
    public TableElement getActiveTableDefinition() {
        if (hasActiveConstraintHeader()) {
            return operation == AlterOperation.ADD && constraint instanceof KeyConstraint
                    ? constraint
                    : null;
        }
        if (!usesGeneralBody() || hasGeneralBodyTarget()) {
            return null;
        }
        return constraint != null ? constraint : index;
    }

    /** Whether the selected body renders the legacy constraint header. */
    public boolean hasActiveConstraintHeader() {
        return hasExplicitConstraintHeader();
    }

    /**
     * Sets an index definition or target; a non-null value replaces any constraint definition. In a
     * mixed ADD group, replaces or removes only its first ordinary index.
     */
    public void setIndex(Index index) {
        if (hasAddGroupElements()) {
            replaceFirstAddGroupElement(Index.class, index);
            return;
        }
        this.index = index;
        if (index != null) {
            clearReplacedConstraintAliases(null);
            constraint = null;
        }
    }

    /**
     * Returns the constraint definition. In a parenthesized mixed ADD group, returns its first
     * constraint; in a SQL Server or Snowflake ADD list without parentheses, its last one.
     */
    public NamedConstraint getConstraint() {
        if (hasAddGroupElements()) {
            int i = legacyGroupConstraintIndex();
            return i < 0 ? null : (NamedConstraint) addGroupElements.get(i);
        }
        return constraint;
    }

    /**
     * Sets a constraint definition; a non-null value replaces any ordinary index definition. In a
     * mixed ADD group, replaces or removes only the constraint {@link #getConstraint()} returns.
     */
    public void setConstraint(NamedConstraint constraint) {
        if (hasAddGroupElements()) {
            replaceAddGroupElement(legacyGroupConstraintIndex(), constraint);
            return;
        }
        clearReplacedConstraintAliases(constraint);
        this.constraint = constraint;
        if (constraint != null) {
            index = null;
        }
    }

    private void clearReplacedConstraintAliases(NamedConstraint replacement) {
        if (constraint != replacement && hasLegacyKeyConstraint()) {
            constraintType = null;
            constraintSymbol = null;
        }
    }

    /** Returns the target name of a RENAME CONSTRAINT operation. */
    public String getNewConstraintName() {
        return newConstraintName;
    }

    public void setNewConstraintName(String newConstraintName) {
        this.newConstraintName = newConstraintName;
    }

    public AlterExpression withConstraint(NamedConstraint constraint) {
        setConstraint(constraint);
        return this;
    }

    public List<ConstraintState> getConstraints() {
        return constraints;
    }

    public void setConstraints(List<ConstraintState> constraints) {
        this.constraints = constraints;
    }

    public List<ColumnDropNotNull> getColumnDropNotNullList() {
        return columnDropNotNullList;
    }

    public List<ColumnSetNotNull> getColumnSetNotNullList() {
        return columnSetNotNullList;
    }

    public void addParameters(String... params) {
        if (parameters == null) {
            parameters = new ArrayList<>();
        }
        parameters.addAll(Arrays.asList(params));
    }

    public List<String> getParameters() {
        return parameters;
    }

    public ConvertType getConvertType() {
        return convertType;
    }

    public void setConvertType(ConvertType convertType) {
        this.convertType = convertType;
    }

    /** Whether the character set clause uses MySQL's CHARSET abbreviation. */
    public boolean isUseCharsetKeyword() {
        return useCharsetKeyword;
    }

    public void setUseCharsetKeyword(boolean useCharsetKeyword) {
        this.useCharsetKeyword = useCharsetKeyword;
    }

    public String getCharacterSet() {
        return characterSet;
    }

    public void setCharacterSet(String characterSet) {
        this.characterSet = characterSet;
    }

    public String getCollation() {
        return collation;
    }

    public void setCollation(String collation) {
        this.collation = collation;
    }

    public void setDefaultCollateSpecified(boolean value) {
        this.defaultCollateSpecified = value;
    }

    public boolean isDefaultCollateSpecified() {
        return defaultCollateSpecified;
    }

    public String getLockOption() {
        return lockOption;
    }

    public void setLockOption(String lockOption) {
        this.lockOption = lockOption;
    }

    public String getAlgorithmOption() {
        return algorithmOption;
    }

    public void setAlgorithmOption(String algorithmOption) {
        this.algorithmOption = algorithmOption;
    }

    /**
     * The table option that this action sets, such as ENGINE, COMMENT or KEY_BLOCK_SIZE, or null
     * for another action. The parser stores it in an {@link AlterExpressionTableOption}.
     */
    public TableOption getStructuredTableOption() {
        return null;
    }

    /** @deprecated Use {@link #getStructuredTableOption()}. */
    @Deprecated
    public String getEngineOption() {
        return engineOption;
    }

    /**
     * @deprecated Use {@link AlterExpressionTableOption#setStructuredTableOption(TableOption)}.
     */
    @Deprecated
    public void setEngineOption(String engineOption) {
        this.engineOption = engineOption;
    }

    public boolean getUseEqual() {
        return useEqual;
    }

    public void setUseEqual(boolean useEqual) {
        this.useEqual = useEqual;
    }

    public boolean getUk() {
        return "KEY".equalsIgnoreCase(getUniqueIndexKeyword());
    }

    /** Selects KEY when true or INDEX when false on the stored UNIQUE definition. */
    public void setUk(boolean uk) {
        setUniqueIndexKeyword(keyForUpdate(ConstraintKind.UNIQUE, true), uk ? "KEY" : "INDEX");
    }

    public boolean isUkTypeSpecified() {
        return getUniqueIndexKeyword() != null;
    }

    /**
     * Removes the explicit KEY/INDEX spelling when false. When true, retains an existing spelling
     * or selects INDEX. Clearing an absent UNIQUE definition does not create one.
     */
    public void setUkTypeSpecified(boolean ukTypeSpecified) {
        KeyConstraint key = keyForUpdate(ConstraintKind.UNIQUE, ukTypeSpecified);
        if (key != null) {
            String keyword = getUniqueIndexKeyword();
            setUniqueIndexKeyword(key,
                    ukTypeSpecified ? keyword == null ? "INDEX" : keyword : null);
        }
    }

    private String getUniqueIndexKeyword() {
        KeyConstraint key = keyForUpdate(ConstraintKind.UNIQUE, false);
        if (key == null) {
            return null;
        }
        if (key.getIndexKeyword() != null) {
            return key.getIndexKeyword();
        }
        if ("UNIQUE KEY".equalsIgnoreCase(key.getType())) {
            return "KEY";
        }
        return "UNIQUE INDEX".equalsIgnoreCase(key.getType()) ? "INDEX" : null;
    }

    private void setUniqueIndexKeyword(KeyConstraint key, String keyword) {
        if (hasLegacyKeyConstraint() || "UNIQUE KEY".equalsIgnoreCase(key.getType())
                || "UNIQUE INDEX".equalsIgnoreCase(key.getType())) {
            key.setType("UNIQUE" + (keyword == null ? "" : " " + keyword));
            key.setIndexKeyword(null);
        } else {
            key.setIndexKeyword(keyword);
        }
    }

    public boolean isUseIfNotExists() {
        return useIfNotExists;
    }

    public void setUseIfNotExists(boolean useIfNotExists) {
        this.useIfNotExists = useIfNotExists;
    }

    public AlterExpression withUserIfNotExists(boolean userIfNotExists) {
        this.useIfNotExists = userIfNotExists;
        return this;
    }

    /**
     * The clause of {@code PARTITION BY}, or null for another action. The parser stores it, like
     * the other parts of a partition action, in an {@link AlterExpressionPartition}.
     */
    public TablePartitioning getPartitioning() {
        return null;
    }

    /**
     * The number of partitions that {@code ADD PARTITION PARTITIONS n} adds or
     * {@code COALESCE PARTITION n} removes, or null.
     */
    public Integer getPartitionCount() {
        return null;
    }

    /** The table of {@code EXCHANGE PARTITION name WITH TABLE table}, or null. */
    public Table getExchangeTable() {
        return null;
    }

    /** The {@code WITH | WITHOUT VALIDATION} mode of {@code EXCHANGE PARTITION}, or null. */
    public AlterExpressionPartition.ExchangeValidationMode getExchangeValidationMode() {
        return null;
    }

    /** @deprecated Use {@link AlterExpressionPartition#setPartitioning(TablePartitioning)}. */
    @Deprecated
    public void setPartitionType(String partitionType) {
        this.partitionType = partitionType;
    }

    /** @deprecated Use {@link #getPartitioning()} and {@link TablePartitioning#getType()}. */
    @Deprecated
    public String getPartitionType() {
        return partitionType;
    }

    /** @deprecated Use {@link AlterExpressionPartition#setPartitioning(TablePartitioning)}. */
    @Deprecated
    public void setPartitionExpression(Expression partitionExpression) {
        this.partitionExpression = partitionExpression;
    }

    /**
     * @deprecated Use {@link #getPartitioning()} and {@link TablePartitioning#getExpression()} or
     *             {@link TablePartitioning#getExpressionList()}.
     */
    @Deprecated
    public Expression getPartitionExpression() {
        return partitionExpression;
    }

    /** @deprecated Use {@link AlterExpressionPartition#setPartitioning(TablePartitioning)}. */
    @Deprecated
    public void setPartitionColumns(List<String> partitionColumns) {
        this.partitionColumns = partitionColumns;
    }

    /** @deprecated Use {@link #getPartitioning()} and {@link TablePartitioning#getColumns()}. */
    @Deprecated
    public List<String> getPartitionColumns() {
        return partitionColumns;
    }

    /** @deprecated Use {@link AlterExpressionPartition#setExchangeTable(Table)}. */
    @Deprecated
    public void setExchangePartitionTableName(String exchangePartitionTableName) {
        this.exchangePartitionTableName = exchangePartitionTableName;
    }

    /** @deprecated Use {@link #getExchangeTable()}. */
    @Deprecated
    public String getExchangePartitionTableName() {
        return exchangePartitionTableName;
    }

    /** @deprecated Use {@link AlterExpressionPartition#setPartitionCount(Integer)}. */
    @Deprecated
    public void setCoalescePartitionNumber(int coalescePartitionNumber) {
        this.coalescePartitionNumber = coalescePartitionNumber;
    }

    /**
     * @deprecated Use {@link #getPartitionCount()}, which is null when the action has no count.
     */
    @Deprecated
    public int getCoalescePartitionNumber() {
        return coalescePartitionNumber;
    }

    /** @deprecated Use {@link AlterExpressionPartition#setExchangeValidationMode}. */
    @Deprecated
    public void setExchangePartitionWithValidation(boolean exchangePartitionWithValidation) {
        this.exchangePartitionWithValidation = exchangePartitionWithValidation;
    }

    /** @deprecated Use {@link #getExchangeValidationMode()}. */
    @Deprecated
    public boolean isExchangePartitionWithValidation() {
        return exchangePartitionWithValidation;
    }

    /** @deprecated Use {@link AlterExpressionPartition#setExchangeValidationMode}. */
    @Deprecated
    public void setExchangePartitionWithoutValidation(boolean exchangePartitionWithoutValidation) {
        this.exchangePartitionWithoutValidation = exchangePartitionWithoutValidation;
    }

    /** @deprecated Use {@link #getExchangeValidationMode()}. */
    @Deprecated
    public boolean isExchangePartitionWithoutValidation() {
        return exchangePartitionWithoutValidation;
    }

    /**
     * @deprecated Use {@link AlterExpressionTableOption#setStructuredTableOption(TableOption)}.
     */
    @Deprecated
    public void setKeyBlockSize(int keyBlockSize) {
        this.keyBlockSize = keyBlockSize;
    }

    /** @deprecated Use {@link #getStructuredTableOption()}. */
    @Deprecated
    public int getKeyBlockSize() {
        return keyBlockSize;
    }

    /**
     * The constraint that {@code ALTER CONSTRAINT name}, MySQL's {@code ALTER CHECK name} or
     * {@code MODIFY CONSTRAINT name} changes, with its quotes, or null for another action. For
     * {@code ALTER CHECK}, {@link #getConstraintKind()} is {@link ConstraintKind#CHECK}. A
     * constraint that an action adds is {@link #getConstraint()}.
     */
    public String getAlteredConstraintName() {
        return operation != AlterOperation.ADD && constraint == null && constraintType != null
                ? constraintSymbol
                : null;
    }

    /**
     * Names the constraint that this action changes: {@code CHECK name} for
     * {@link ConstraintKind#CHECK}, or {@code CONSTRAINT name} for {@link ConstraintKind#OTHER}.
     * Use it with {@link AlterOperation#ALTER} and {@link #setEnforced(boolean)}.
     *
     * @throws IllegalArgumentException for another kind, which SQL cannot name in this action
     */
    public void setAlteredConstraint(ConstraintKind kind, String name) {
        if (kind != ConstraintKind.CHECK && kind != ConstraintKind.OTHER) {
            throw new IllegalArgumentException("Cannot alter a constraint by the kind " + kind);
        }
        constraint = null;
        constraintType = kind == ConstraintKind.CHECK ? "CHECK" : "CONSTRAINT";
        constraintSymbol = name;
    }

    /**
     * @deprecated Use {@link #getAlteredConstraintName()}, or {@link #getConstraint()} for a
     *             constraint that the action adds.
     */
    @Deprecated
    public String getConstraintSymbol() {
        return hasLegacyKeyConstraint() ? ((KeyConstraint) constraint).getIndexName()
                : constraintSymbol;
    }

    /**
     * @deprecated Use {@link #setAlteredConstraint(ConstraintKind, String)}, or
     *             {@link #setConstraint(NamedConstraint)} for a constraint that the action adds.
     */
    @Deprecated
    public void setConstraintSymbol(String constraintSymbol) {
        if (hasLegacyKeyConstraint()) {
            ((KeyConstraint) constraint).setIndexName(constraintSymbol);
        }
        this.constraintSymbol = constraintSymbol;
    }

    public boolean isEnforced() {
        return enforced;
    }

    public void setEnforced(boolean enforced) {
        this.enforced = enforced;
    }

    /**
     * @deprecated Use {@link #getConstraintKind()}, or {@link #getConstraint()} for a constraint
     *             that the action adds.
     */
    @Deprecated
    public String getConstraintType() {
        return hasLegacyKeyConstraint() ? constraint.getType() : constraintType;
    }

    /**
     * @deprecated Use {@link #setAlteredConstraint(ConstraintKind, String)}, or
     *             {@link #setConstraint(NamedConstraint)} for a constraint that the action adds.
     */
    @Deprecated
    public void setConstraintType(String constraintType) {
        if (hasLegacyKeyConstraint()) {
            constraint.setType(constraintType);
        }
        this.constraintType = constraintType;
    }

    private boolean hasLegacyKeyConstraint() {
        return operation == AlterOperation.ADD && constraint instanceof KeyConstraint
                && constraintType != null && constraintSymbol != null;
    }

    public boolean isInvisible() {
        return invisible;
    }

    public void setInvisible(boolean invisible) {
        this.invisible = invisible;
    }

    @Override
    public final String toString() {
        StringBuilder b = new StringBuilder();
        appendBody(b);
        appendCommonTail(b);
        return b.toString();
    }

    /**
     * Appends the main body of this ALTER expression to the builder. Subclasses override this for
     * type-specific rendering.
     */
    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NPathComplexity",
            "PMD.ExcessiveMethodLength", "PMD.SwitchStmtsShouldHaveDefault"})
    protected void appendBody(StringBuilder b) {
        if (hasAddGroupElements()) {
            appendAddGroupBody(b, b::append);
        } else if (operation == AlterOperation.UNSPECIFIC) {
            b.append(optionalSpecifier);
        } else if (hasActiveConstraintHeader()) {
            toStringConstraintAlter(b);
        } else if (usesColumnActionBody()) {
            toStringAlterColumn(b);
        } else if (isSimpleKeywordOperation()) {
            toStringSimpleKeyword(b);
        } else if (isRenameOperation()) {
            toStringRename(b);
        } else if (isDropSpecialOperation()) {
            toStringDropSpecial(b);
        } else if (operation == AlterOperation.CONVERT || operation == AlterOperation.COLLATE) {
            toStringConvert(b);
        } else if (isPartitionOperation()) {
            toStringPartition(b);
        } else {
            toStringGeneral(b);
        }
    }

    private boolean hasAlterColumnValueActions() {
        return operation == AlterOperation.ALTER
                && (columnDropDefaultList != null && !columnDropDefaultList.isEmpty()
                        || columnSetDefaultList != null && !columnSetDefaultList.isEmpty()
                        || columnSetVisibilityList != null && !columnSetVisibilityList.isEmpty());
    }

    /**
     * Whether the selected body renders ALTER COLUMN default or visibility actions. Subclasses
     * overriding {@link #appendBody(StringBuilder)} must reflect their dispatch here as well.
     */
    protected boolean usesColumnActionBody() {
        return hasAlterColumnValueActions() && !hasActiveConstraintHeader();
    }

    /**
     * Whether this action currently renders its column definitions through the general body.
     * Inactive column metadata is retained in the AST but must not select a different body when
     * deparsing. Subclasses with their own body dispatch override this method accordingly.
     */
    public boolean hasActiveColumnDefinitions() {
        return hasAddGroupElements() || hasColumnDefinitionPayload() && usesGeneralBody();
    }

    /** Appends a mixed ADD group using the supplied renderer for every declaration. */
    public void appendAddGroupTo(StringBuilder b, Consumer<TableElement> elementPrinter) {
        appendAddGroupBody(b, elementPrinter);
        appendCommonTail(b);
    }

    private void appendAddGroupBody(StringBuilder b, Consumer<TableElement> elementPrinter) {
        b.append("ADD ");
        if (hasColumn) {
            b.append("COLUMN ");
        }
        if (bareAddList) {
            // SQL Server and Snowflake: the list is written without parentheses
            if (hasColumns) {
                b.append("COLUMNS ");
            }
            if (usingIfExists) {
                b.append("IF EXISTS ");
            } else if (useIfNotExists) {
                b.append("IF NOT EXISTS ");
            }
        } else {
            b.append('(');
        }
        for (int i = 0; i < addGroupElements.size(); i++) {
            if (i > 0) {
                b.append(", ");
            }
            elementPrinter.accept(addGroupElements.get(i));
        }
        if (!bareAddList) {
            b.append(')');
        }
    }

    /** Whether this action selects the general body, before choosing its active payload. */
    protected boolean usesGeneralBody() {
        return operation != AlterOperation.UNSPECIFIC
                && !hasActiveConstraintHeader() && !usesColumnActionBody()
                && !isSimpleKeywordOperation() && !isRenameOperation() && !isDropSpecialOperation()
                && operation != AlterOperation.CONVERT && operation != AlterOperation.COLLATE
                && !isPartitionOperation();
    }

    /** Whether column definitions take precedence within the general body. */
    protected boolean hasColumnDefinitionPayload() {
        return commentText == null && columnName == null && colDataTypeList != null;
    }

    /**
     * Appends the common tail (parameters, index comment) shared by all ALTER expressions.
     */
    protected void appendCommonTail(StringBuilder b) {
        if (parameters != null && !parameters.isEmpty()) {
            b.append(' ').append(PlainSelect.getStringList(parameters, false, false));
        }
        IndexOptionSource options = constraint instanceof IndexOptionSource
                ? (IndexOptionSource) constraint
                : index;
        if (options != null && options.getCommentText() != null) {
            b.append(" COMMENT ").append(options.getCommentText());
        }
    }

    protected boolean isSimpleKeywordOperation() {
        switch (operation) {
            case SET_TABLE_OPTION:
            case DISCARD_TABLESPACE:
            case IMPORT_TABLESPACE:
            case DISABLE_KEYS:
            case ENABLE_KEYS:
            case ENGINE:
            case ALGORITHM:
            case KEY_BLOCK_SIZE:
            case LOCK:
                return true;
            default:
                return false;
        }
    }

    protected boolean isRenameOperation() {
        return getOldIndex() != null || operation == AlterOperation.RENAME_CONSTRAINT
                || operation == AlterOperation.RENAME_TABLE;
    }

    protected boolean isDropSpecialOperation() {
        switch (operation) {
            case DROP_PRIMARY_KEY:
            case DROP_UNIQUE:
            case DROP_FOREIGN_KEY:
            case DROP_CHECK:
                return true;
            case DROP:
                return columnName == null && dropColumns != null && !dropColumns.isEmpty();
            default:
                return false;
        }
    }

    protected boolean isPartitionOperation() {
        switch (operation) {
            case DISCARD_PARTITION:
            case IMPORT_PARTITION:
            case ATTACH_PARTITION:
            case DETACH_PARTITION:
            case TRUNCATE_PARTITION:
            case COALESCE_PARTITION:
            case REORGANIZE_PARTITION:
            case EXCHANGE_PARTITION:
            case ANALYZE_PARTITION:
            case CHECK_PARTITION:
            case OPTIMIZE_PARTITION:
            case REBUILD_PARTITION:
            case REPAIR_PARTITION:
            case REMOVE_PARTITIONING:
            case PARTITION_BY:
                return true;
            default:
                return false;
        }
    }

    protected void toStringConstraintAlter(StringBuilder b) {
        if (operation == AlterOperation.ALTER) {
            b.append("ALTER ").append(constraintType).append(" ").append(constraintSymbol);
            if (invisible) {
                b.append(" INVISIBLE");
            } else if (!isEnforced()) {
                b.append(" NOT ENFORCED");
            } else if (enforced) {
                b.append(" ENFORCED");
            }
        } else {
            b.append("ADD CONSTRAINT ").append(getConstraintType()).append(" ")
                    .append(getConstraintSymbol());
            if (constraint instanceof KeyConstraint) {
                b.append(" ")
                        .append(PlainSelect.getStringList(
                                ((KeyConstraint) constraint).getColumnsNames(), true, true));
            }
        }
    }

    protected void toStringAlterColumn(StringBuilder b) {
        appendAlterColumn(b, b::append);
    }

    /** Renders ALTER COLUMN default/visibility actions with their common tail. */
    public void appendColumnActionTo(StringBuilder b, Consumer<Expression> expressionPrinter) {
        appendAlterColumn(b, expressionPrinter);
        appendCommonTail(b);
    }

    private void appendAlterColumn(StringBuilder b, Consumer<Expression> expressionPrinter) {
        b.append("ALTER ");
        if (hasColumn) {
            b.append("COLUMN ");
        }
        if (usingIfExists) {
            b.append("IF EXISTS ");
        }
        if (columnDropDefaultList != null && !columnDropDefaultList.isEmpty()) {
            b.append(PlainSelect.getStringList(columnDropDefaultList));
        } else if (columnSetDefaultList != null && !columnSetDefaultList.isEmpty()) {
            for (int i = 0; i < columnSetDefaultList.size(); i++) {
                if (i > 0) {
                    b.append(", ");
                }
                columnSetDefaultList.get(i).appendTo(b, expressionPrinter);
            }
        } else {
            b.append(PlainSelect.getStringList(columnSetVisibilityList));
        }
    }

    protected void toStringSimpleKeyword(StringBuilder b) {
        switch (operation) {
            case SET_TABLE_OPTION:
                b.append(tableOption);
                break;
            case DISCARD_TABLESPACE:
                b.append("DISCARD TABLESPACE");
                break;
            case IMPORT_TABLESPACE:
                b.append("IMPORT TABLESPACE");
                break;
            case DISABLE_KEYS:
                b.append("DISABLE KEYS");
                break;
            case ENABLE_KEYS:
                b.append("ENABLE KEYS");
                break;
            case ENGINE:
                b.append("ENGINE ");
                if (useEqual) {
                    b.append("= ");
                }
                b.append(engineOption);
                break;
            case ALGORITHM:
                b.append("ALGORITHM ");
                if (useEqual) {
                    b.append("= ");
                }
                b.append(algorithmOption);
                break;
            case KEY_BLOCK_SIZE:
                b.append("KEY_BLOCK_SIZE ");
                if (useEqual) {
                    b.append("= ");
                }
                b.append(keyBlockSize);
                break;
            case LOCK:
                b.append("LOCK ");
                if (useEqual) {
                    b.append("= ");
                }
                b.append(lockOption);
                break;
        }
    }

    protected void toStringRename(StringBuilder b) {
        if (operation == AlterOperation.RENAME_CONSTRAINT) {
            b.append("RENAME CONSTRAINT ").append(constraintName).append(" TO ")
                    .append(newConstraintName);
        } else if (getOldIndex() != null) {
            b.append("RENAME");
            switch (operation) {
                case RENAME_KEY:
                    b.append(" KEY ");
                    break;
                case RENAME_INDEX:
                    b.append(" INDEX ");
                    break;
                case RENAME_CONSTRAINT:
                    b.append(" CONSTRAINT ");
                    break;
            }
            if (usingIfExists) {
                b.append("IF EXISTS ");
            }
            b.append(getOldIndex().getName()).append(" TO ").append(getIndex().getName());
        } else {
            b.append("RENAME");
            if (getTableRenameKeyword() != TableRenameKeyword.NONE) {
                b.append(" ").append(getTableRenameKeyword());
            }
            b.append(" ").append(getNewTableName());
        }
    }

    protected void toStringDropSpecial(StringBuilder b) {
        switch (operation) {
            case DROP_PRIMARY_KEY:
                b.append("DROP PRIMARY KEY");
                break;
            case DROP_UNIQUE:
                b.append("DROP UNIQUE (").append(PlainSelect.getStringList(dropColumns))
                        .append(')');
                break;
            case DROP_FOREIGN_KEY:
                b.append("DROP FOREIGN KEY ");
                if (constraintName != null) {
                    if (usingIfExists) {
                        b.append("IF EXISTS ");
                    }
                    b.append(constraintName);
                } else {
                    b.append('(').append(PlainSelect.getStringList(dropColumns)).append(')');
                }
                break;
            case DROP_CHECK:
                b.append("DROP CHECK ").append(constraintName);
                break;
            default:
                // Oracle Multi Column Drop
                b.append("DROP (").append(PlainSelect.getStringList(dropColumns)).append(')');
                break;
        }
    }

    protected void toStringConvert(StringBuilder b) {
        if (operation == AlterOperation.CONVERT) {
            String keyword = useCharsetKeyword ? "CHARSET " : "CHARACTER SET ";
            if (convertType == ConvertType.CONVERT_TO) {
                b.append("CONVERT TO ").append(keyword);
            } else if (convertType == ConvertType.DEFAULT_CHARACTER_SET) {
                b.append("DEFAULT ").append(keyword);
                if (hasEqualForCharacterSet) {
                    b.append("= ");
                }
            } else if (convertType == ConvertType.CHARACTER_SET) {
                b.append(keyword);
                if (hasEqualForCharacterSet) {
                    b.append("= ");
                }
            }
            if (getCharacterSet() != null) {
                b.append(getCharacterSet());
            }
            if (getCollation() != null) {
                b.append(" COLLATE ");
                if (hasEqualForCollate) {
                    b.append("= ");
                }
                b.append(getCollation());
            }
        } else {
            if (isDefaultCollateSpecified()) {
                b.append("DEFAULT ");
            }
            b.append("COLLATE ");
            if (hasEqualForCollate) {
                b.append("= ");
            }
            if (getCollation() != null) {
                b.append(getCollation());
            }
        }
    }

    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NPathComplexity"})
    protected void toStringPartition(StringBuilder b) {
        switch (operation) {
            case DISCARD_PARTITION:
                b.append("DISCARD PARTITION ").append(PlainSelect.getStringList(partitions));
                if (tableOption != null) {
                    b.append(" ").append(tableOption);
                }
                break;
            case IMPORT_PARTITION:
                b.append("IMPORT PARTITION ").append(PlainSelect.getStringList(partitions));
                if (tableOption != null) {
                    b.append(" ").append(tableOption);
                }
                break;
            case TRUNCATE_PARTITION:
                b.append("TRUNCATE PARTITION ").append(PlainSelect.getStringList(partitions));
                break;
            case COALESCE_PARTITION:
                b.append("COALESCE PARTITION ").append(coalescePartitionNumber);
                break;
            case REORGANIZE_PARTITION:
                b.append("REORGANIZE PARTITION ")
                        .append(PlainSelect.getStringList(partitions))
                        .append(" INTO (")
                        .append(getPartitionDefinitions().stream()
                                .map(PartitionDefinition::toString)
                                .collect(Collectors.joining(", ")))
                        .append(")");
                break;
            case EXCHANGE_PARTITION:
                b.append("EXCHANGE PARTITION ");
                b.append(partitions.get(0)).append(" WITH TABLE ")
                        .append(exchangePartitionTableName);
                if (exchangePartitionWithValidation) {
                    b.append(" WITH VALIDATION");
                } else if (exchangePartitionWithoutValidation) {
                    b.append(" WITHOUT VALIDATION");
                }
                break;
            case ANALYZE_PARTITION:
                b.append("ANALYZE PARTITION ").append(PlainSelect.getStringList(partitions));
                break;
            case CHECK_PARTITION:
                b.append("CHECK PARTITION ").append(PlainSelect.getStringList(partitions));
                break;
            case OPTIMIZE_PARTITION:
                b.append("OPTIMIZE PARTITION ").append(PlainSelect.getStringList(partitions));
                break;
            case REBUILD_PARTITION:
                b.append("REBUILD PARTITION ").append(PlainSelect.getStringList(partitions));
                break;
            case REPAIR_PARTITION:
                b.append("REPAIR PARTITION ").append(PlainSelect.getStringList(partitions));
                break;
            case REMOVE_PARTITIONING:
                b.append("REMOVE PARTITIONING");
                break;
            case PARTITION_BY:
                b.append("PARTITION BY ").append(partitionType).append(" ");
                if (partitionExpression != null) {
                    b.append("(").append(partitionExpression).append(") ");
                } else if (partitionColumns != null && !partitionColumns.isEmpty()) {
                    b.append("COLUMNS(").append(String.join(", ", partitionColumns)).append(") ");
                }
                b.append("(").append(getPartitionDefinitions().stream()
                        .map(PartitionDefinition::toString)
                        .collect(Collectors.joining(", ")))
                        .append(")");
                break;
        }
    }

    /**
     * Handles the general case for ADD, MODIFY, CHANGE, DROP (column), COMMENT, row-level security,
     * and all field-based dispatch (columns, constraints, FK, UK, PK, index).
     */
    protected void toStringGeneral(StringBuilder b) {
        toStringGeneral(b, b::append);
    }

    /** Appends a column-definition action, including its common tail. */
    public void appendColumnDefinitionsTo(StringBuilder b, Consumer<Expression> expressionPrinter) {
        toStringGeneral(b, column -> column.appendTo(b, expressionPrinter));
        appendCommonTail(b);
    }

    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NPathComplexity",
            "PMD.ExcessiveMethodLength"})
    private void toStringGeneral(StringBuilder b, Consumer<ColumnDataType> columnPrinter) {
        if (operation == AlterOperation.COMMENT_WITH_EQUAL_SIGN) {
            b.append("COMMENT =");
        } else if (operation == AlterOperation.ENABLE_ROW_LEVEL_SECURITY) {
            b.append("ENABLE ROW LEVEL SECURITY");
        } else if (operation == AlterOperation.DISABLE_ROW_LEVEL_SECURITY) {
            b.append("DISABLE ROW LEVEL SECURITY");
        } else if (operation == AlterOperation.FORCE_ROW_LEVEL_SECURITY) {
            b.append("FORCE ROW LEVEL SECURITY");
        } else if (operation == AlterOperation.NO_FORCE_ROW_LEVEL_SECURITY) {
            b.append("NO FORCE ROW LEVEL SECURITY");
        } else {
            b.append(operation);
        }
        int keywordEnd = b.length();
        b.append(' ');
        if (commentText != null) {
            if (columnName != null) {
                b.append(columnName).append(" COMMENT ");
            }
            b.append(commentText);
        } else if (columnName != null) {
            if (hasColumn) {
                b.append("COLUMN ");
            }
            if (usingIfExists) {
                b.append("IF EXISTS ");
            }
            if (operation == AlterOperation.RENAME) {
                b.append(columnOldName).append(" TO ");
            }
            b.append(columnName);
        } else if (getColDataTypeList() != null) {
            if (operation == AlterOperation.CHANGE) {
                if (optionalSpecifier != null) {
                    b.append(optionalSpecifier).append(" ");
                }
                if (usingIfExists) {
                    b.append("IF EXISTS ");
                }
                b.append(columnOldName).append(" ");
            } else {
                boolean columnList = colDataTypeList.size() > 1 && !bareAddList;
                // a list without IF [NOT] EXISTS is written without the optional COLUMN
                if (!columnList || usingIfExists || useIfNotExists) {
                    if (hasColumn) {
                        b.append("COLUMN ");
                    } else if (hasColumns) {
                        b.append("COLUMNS ");
                    }
                    if (usingIfExists) {
                        b.append("IF EXISTS ");
                    } else if (useIfNotExists) {
                        b.append("IF NOT EXISTS ");
                    }
                }
                if (columnList) {
                    b.append("(");
                }
            }
            if (useBrackets && colDataTypeList.size() == 1) {
                b.append('(');
            }
            for (int i = 0; i < colDataTypeList.size(); i++) {
                if (i > 0) {
                    b.append(", ");
                }
                columnPrinter.accept(colDataTypeList.get(i));
            }
            if (useBrackets && colDataTypeList.size() == 1) {
                b.append(')');
            }
            if (colDataTypeList.size() > 1 && !bareAddList) {
                b.append(")");
            }
            if (constraint != null && bareAddList) {
                // T-SQL/Snowflake ADD lists may append a table constraint after
                // the column definitions.
                b.append(", ").append(constraint);
            }
        } else if (getColumnSetNotNullList() != null) {
            appendColumnKeyword(b);
            b.append(PlainSelect.getStringList(columnSetNotNullList));
        } else if (getColumnDropNotNullList() != null) {
            appendColumnKeyword(b);
            b.append(PlainSelect.getStringList(columnDropNotNullList));
        } else if (columnDropDefaultList != null && !columnDropDefaultList.isEmpty()) {
            appendColumnKeyword(b);
            b.append(PlainSelect.getStringList(columnDropDefaultList));
        } else if (constraintName != null) {
            b.append("CONSTRAINT ");
            if (usingIfExists) {
                b.append("IF EXISTS ");
            }
            b.append(constraintName);
        } else if (constraint != null) {
            b.append(constraint);
        } else if (index != null) {
            if (operation == AlterOperation.DROP && usingIfExists) {
                b.append(index.getType()).append(" IF EXISTS ").append(index.getName());
            } else {
                b.append(index);
            }
        }
        if (b.length() == keywordEnd + 1) {
            // a keyword without payload, such as FORCE, ends without a separator
            b.setLength(keywordEnd);
        }

        if (getConstraints() != null && !getConstraints().isEmpty()) {
            b.append(' ').append(PlainSelect.getStringList(constraints, false, false));
        }
        if (getUseEqual()) {
            b.append('=');
        }
    }

    private void appendColumnKeyword(StringBuilder b) {
        b.append("COLUMN ");
        if (usingIfExists) {
            b.append("IF EXISTS ");
        }
    }

    public AlterExpression withOperation(AlterOperation operation) {
        this.setOperation(operation);
        return this;
    }

    public AlterExpression withOptionalSpecifier(String optionalSpecifier) {
        this.setOptionalSpecifier(optionalSpecifier);
        return this;
    }

    public AlterExpression withNewTableName(String newTableName) {
        setNewTableName(newTableName);
        return this;
    }

    public AlterExpression withTableRenameKeyword(TableRenameKeyword tableRenameKeyword) {
        setTableRenameKeyword(tableRenameKeyword);
        return this;
    }

    public AlterExpression withColumnName(String columnName) {
        this.setColumnName(columnName);
        return this;
    }

    /**
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint} for a
     *             PRIMARY KEY and {@link #setDropColumns(List)} for a DROP action.
     */
    @Deprecated
    public AlterExpression withPkColumns(List<String> pkColumns) {
        this.setPkColumns(pkColumns);
        return this;
    }

    /** @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint}. */
    @Deprecated
    public AlterExpression withUkColumns(List<String> ukColumns) {
        this.setUkColumns(ukColumns);
        return this;
    }

    /** @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint}. */
    @Deprecated
    public AlterExpression withUkName(String ukName) {
        this.setUkName(ukName);
        return this;
    }

    public AlterExpression withIndex(Index index) {
        this.setIndex(index);
        return this;
    }

    public AlterExpression withConstraintName(String constraintName) {
        this.setConstraintName(constraintName);
        return this;
    }

    public AlterExpression withUsingIfExists(boolean usingIfExists) {
        this.setUsingIfExists(usingIfExists);
        return this;
    }

    public AlterExpression withOnDeleteRestrict(boolean onDeleteRestrict) {
        this.setOnDeleteRestrict(onDeleteRestrict);
        return this;
    }

    public AlterExpression withOnDeleteSetNull(boolean onDeleteSetNull) {
        this.setOnDeleteSetNull(onDeleteSetNull);
        return this;
    }

    public AlterExpression withOnDeleteCascade(boolean onDeleteCascade) {
        this.setOnDeleteCascade(onDeleteCascade);
        return this;
    }

    @Deprecated
    public AlterExpression withFkColumns(List<String> fkColumns) {
        this.setFkColumns(fkColumns);
        return this;
    }

    @Deprecated
    public AlterExpression withFkSourceSchema(String fkSourceSchema) {
        this.setFkSourceSchema(fkSourceSchema);
        return this;
    }

    @Deprecated
    public AlterExpression withFkSourceTable(String fkSourceTable) {
        this.setFkSourceTable(fkSourceTable);
        return this;
    }

    @Deprecated
    public AlterExpression withFkSourceColumns(List<String> fkSourceColumns) {
        this.setFkSourceColumns(fkSourceColumns);
        return this;
    }

    public AlterExpression withUk(boolean uk) {
        this.setUk(uk);
        return this;
    }

    public AlterExpression withUseEqual(boolean useEqual) {
        this.setUseEqual(useEqual);
        return this;
    }

    public AlterExpression withConstraints(List<ConstraintState> constraints) {
        this.setConstraints(constraints);
        return this;
    }

    public AlterExpression withCommentText(String commentText) {
        this.setCommentText(commentText);
        return this;
    }

    public AlterExpression withColumnOldName(String columnOldName) {
        setColumnOldName(columnOldName);
        return this;
    }

    /**
     * Adds strings using the replacement semantics of {@link #setPkColumns(List)}.
     *
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint} for a
     *             PRIMARY KEY and {@link #setDropColumns(List)} for a DROP action.
     */
    @Deprecated
    public AlterExpression addPkColumns(String... pkColumns) {
        List<String> collection = Optional.ofNullable(getPkColumns()).orElseGet(ArrayList::new);
        Collections.addAll(collection, pkColumns);
        return this.withPkColumns(collection);
    }

    /**
     * Adds strings using the replacement semantics of {@link #setPkColumns(List)}.
     *
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint} for a
     *             PRIMARY KEY and {@link #setDropColumns(List)} for a DROP action.
     */
    @Deprecated
    public AlterExpression addPkColumns(Collection<String> pkColumns) {
        List<String> collection = Optional.ofNullable(getPkColumns()).orElseGet(ArrayList::new);
        collection.addAll(pkColumns);
        return this.withPkColumns(collection);
    }

    /**
     * Adds strings using the replacement semantics of {@link #setUkColumns(List)}.
     *
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint}.
     */
    @Deprecated
    public AlterExpression addUkColumns(String... ukColumns) {
        List<String> collection = Optional.ofNullable(getUkColumns()).orElseGet(ArrayList::new);
        Collections.addAll(collection, ukColumns);
        return this.withUkColumns(collection);
    }

    /**
     * Adds strings using the replacement semantics of {@link #setUkColumns(List)}.
     *
     * @deprecated Use {@link #setConstraint(NamedConstraint)} with a {@link KeyConstraint}.
     */
    @Deprecated
    public AlterExpression addUkColumns(Collection<String> ukColumns) {
        List<String> collection = Optional.ofNullable(getUkColumns()).orElseGet(ArrayList::new);
        collection.addAll(ukColumns);
        return this.withUkColumns(collection);
    }

    /** Adds strings using the replacement semantics of {@link #setFkColumns(List)}. */
    @Deprecated
    public AlterExpression addFkColumns(String... fkColumns) {
        List<String> collection = Optional.ofNullable(getFkColumns()).orElseGet(ArrayList::new);
        Collections.addAll(collection, fkColumns);
        return this.withFkColumns(collection);
    }

    /** Adds strings using the replacement semantics of {@link #setFkColumns(List)}. */
    @Deprecated
    public AlterExpression addFkColumns(Collection<String> fkColumns) {
        List<String> collection = Optional.ofNullable(getFkColumns()).orElseGet(ArrayList::new);
        collection.addAll(fkColumns);
        return this.withFkColumns(collection);
    }

    @Deprecated
    public AlterExpression addFkSourceColumns(String... fkSourceColumns) {
        List<String> collection =
                Optional.ofNullable(getFkSourceColumns()).orElseGet(ArrayList::new);
        Collections.addAll(collection, fkSourceColumns);
        return this.withFkSourceColumns(collection);
    }

    @Deprecated
    public AlterExpression addFkSourceColumns(Collection<String> fkSourceColumns) {
        List<String> collection =
                Optional.ofNullable(getFkSourceColumns()).orElseGet(ArrayList::new);
        collection.addAll(fkSourceColumns);
        return this.withFkSourceColumns(collection);
    }

    public AlterExpression addConstraints(ConstraintState... constraints) {
        List<ConstraintState> collection =
                Optional.ofNullable(getConstraints()).orElseGet(ArrayList::new);
        Collections.addAll(collection, constraints);
        return this.withConstraints(collection);
    }

    public AlterExpression addConstraints(Collection<? extends ConstraintState> constraints) {
        List<ConstraintState> collection =
                Optional.ofNullable(getConstraints()).orElseGet(ArrayList::new);
        collection.addAll(constraints);
        return this.withConstraints(collection);
    }

    public List<String> getPartitions() {
        return partitions;
    }

    public void setPartitions(List<String> partitions) {
        this.partitions = partitions;
    }

    public List<PartitionDefinition> getPartitionDefinitions() {
        return partitionDefinitions;
    }

    public void setPartitionDefinitions(List<PartitionDefinition> partitionDefinition) {
        this.partitionDefinitions = partitionDefinition;
    }

    public void setHasEqualForCharacterSet(boolean hasEqualForCharacterSet) {
        this.hasEqualForCharacterSet = hasEqualForCharacterSet;
    }

    public void setHasEqualForCollate(boolean hasEqualForCollate) {
        this.hasEqualForCollate = hasEqualForCollate;
    }

    public static final class ColumnDataType extends ColumnDefinition
            implements ColumnIdentityAction {

        private final boolean withType;
        private boolean useSetData;
        private Expression usingExpression;
        private ColumnPosition position;

        public boolean isUseSetData() {
            return useSetData;
        }

        public void setUseSetData(boolean useSetData) {
            this.useSetData = useSetData;
        }

        private List<IdentityAlteration> identityAlterations;

        public boolean isWithType() {
            return withType;
        }

        public Expression getUsingExpression() {
            return usingExpression;
        }

        public void setUsingExpression(Expression usingExpression) {
            this.usingExpression = usingExpression;
        }

        @Override
        public List<IdentityAlteration> getIdentityAlterations() {
            return identityAlterations;
        }

        @Override
        public void setIdentityAlterations(List<IdentityAlteration> identityAlterations) {
            this.identityAlterations =
                    identityAlterations == null ? null : new ArrayList<>(identityAlterations);
        }

        /**
         * Returns the MySQL FIRST/AFTER placement rendered after this definition, or null when the
         * column keeps its position.
         */
        public ColumnPosition getPosition() {
            return position;
        }

        public void setPosition(ColumnPosition position) {
            this.position = position;
        }

        public ColumnDataType withPosition(ColumnPosition position) {
            setPosition(position);
            return this;
        }

        /**
         * Returns the legacy specification snapshot: the option tokens followed by the tokens of
         * {@link #getPosition()}. Returns null only when both are unset.
         *
         * @deprecated Use {@link #getColumnOptions()} and {@link #getPosition()}.
         */
        @Override
        @Deprecated
        public List<String> getColumnSpecs() {
            List<String> specs = super.getColumnSpecs();
            if (position == null) {
                return specs;
            }
            List<String> tokens = specs == null ? new ArrayList<>() : new ArrayList<>(specs);
            tokens.addAll(position.getTokens());
            return Collections.unmodifiableList(tokens);
        }

        /**
         * Replaces every option and the position with opaque tokens, matching
         * {@link #getColumnSpecs()}. Tokens are never parsed.
         *
         * @deprecated Use {@link #setColumnOptions(List)} and {@link #setPosition(ColumnPosition)},
         *             with {@link net.sf.jsqlparser.statement.create.table.ColumnOption#raw(List)}
         *             for opaque tokens.
         */
        @Override
        @Deprecated
        public void setColumnSpecs(List<String> list) {
            super.setColumnSpecs(list);
            position = null;
        }

        public ColumnDataType(boolean withType) {
            super();
            this.withType = withType;
        }

        public ColumnDataType(
                String columnName, boolean withType, ColDataType colDataType,
                List<String> columnSpecs) {
            super(columnName, colDataType, columnSpecs);
            this.withType = withType;
        }

        @Override
        public String toString() {
            StringBuilder builder = new StringBuilder();
            appendTo(builder, builder::append);
            return builder.toString();
        }

        @Override
        public void appendTo(StringBuilder builder, Consumer<Expression> expressionPrinter) {
            builder.append(getColumnName());
            if (identityAlterations != null) {
                builder.append(' ')
                        .append(PlainSelect.getStringList(identityAlterations, false, false));
                return;
            }
            builder.append(withType ? (useSetData ? " SET DATA TYPE " : " TYPE ")
                    : getColDataType() == null ? "" : " ");
            appendDataTypeAndSpecTo(builder, expressionPrinter);
            if (usingExpression != null) {
                builder.append(" USING ");
                expressionPrinter.accept(usingExpression);
            }
            if (position != null) {
                builder.append(' ').append(position);
            }
        }

        @Override
        public ColumnDataType withColDataType(ColDataType colDataType) {
            return (ColumnDataType) super.withColDataType(colDataType);
        }

        @Override
        public ColumnDataType withColumnName(String columnName) {
            return (ColumnDataType) super.withColumnName(columnName);
        }

        /**
         * @deprecated Use {@link #addColumnOptions(ColumnOption...)}, with
         *             {@link net.sf.jsqlparser.statement.create.table.ColumnOption#raw(List)} for
         *             opaque tokens.
         */
        @Override
        @Deprecated
        public ColumnDataType addColumnSpecs(String... columnSpecs) {
            return (ColumnDataType) super.addColumnSpecs(columnSpecs);
        }

        /**
         * @deprecated Use {@link #addColumnOptions(ColumnOption...)}, with
         *             {@link net.sf.jsqlparser.statement.create.table.ColumnOption#raw(List)} for
         *             opaque tokens.
         */
        @Override
        @Deprecated
        public ColumnDataType addColumnSpecs(Collection<String> columnSpecs) {
            return (ColumnDataType) super.addColumnSpecs(columnSpecs);
        }

        /**
         * @deprecated Use {@link #setColumnOptions(List)} and {@link #setPosition(ColumnPosition)},
         *             with {@link net.sf.jsqlparser.statement.create.table.ColumnOption#raw(List)}
         *             for opaque tokens.
         */
        @Override
        @Deprecated
        public ColumnDataType withColumnSpecs(List<String> columnSpecs) {
            return (ColumnDataType) super.withColumnSpecs(columnSpecs);
        }
    }

    public static final class ColumnDropNotNull implements Serializable {

        private final String columnName;
        private final boolean withNot;

        public ColumnDropNotNull(String columnName) {
            this(columnName, false);
        }

        public ColumnDropNotNull(String columnName, boolean withNot) {
            this.columnName = columnName;
            this.withNot = withNot;
        }

        public String getColumnName() {
            return columnName;
        }

        public boolean isWithNot() {
            return withNot;
        }

        @Override
        public String toString() {
            return columnName + " DROP" + (withNot ? " NOT " : " ") + "NULL";
        }
    }

    public static final class ColumnSetNotNull implements Serializable {

        private final String columnName;

        public ColumnSetNotNull(String columnName) {
            this.columnName = columnName;
        }

        public String getColumnName() {
            return columnName;
        }

        @Override
        public String toString() {
            return columnName + " SET NOT NULL";
        }
    }

    public static final class ColumnDropDefault implements Serializable {

        private final String columnName;

        public ColumnDropDefault(String columnName) {
            this.columnName = columnName;
        }

        public String getColumnName() {
            return columnName;
        }

        @Override
        public String toString() {
            return columnName + " DROP DEFAULT";
        }
    }

    public static final class ColumnSetDefault implements ColumnDefaultAction, Serializable {
        private String columnName;
        private String defaultValue;
        private Expression defaultExpression;

        public ColumnSetDefault(String columnName, String defaultValue) {
            this.columnName = columnName;
            this.defaultValue = defaultValue;
        }

        @Override
        public String getColumnName() {
            return columnName;
        }

        @Override
        public void setColumnName(String columnName) {
            this.columnName = columnName;
        }

        /** Constructs a structured default without overloading the legacy nullable String API. */
        public static ColumnSetDefault fromExpression(String columnName, Expression expression) {
            ColumnSetDefault result = new ColumnSetDefault(columnName, null);
            result.setDefaultExpression(expression);
            return result;
        }

        @Override
        public Expression getDefaultExpression() {
            return defaultExpression;
        }

        @Override
        public void setDefaultExpression(Expression defaultExpression) {
            this.defaultExpression = defaultExpression;
            this.defaultValue = null;
        }

        @Override
        public String getDefaultValue() {
            return defaultExpression == null ? defaultValue : defaultExpression.toString();
        }

        public void appendTo(StringBuilder sql, Consumer<Expression> expressionPrinter) {
            sql.append(columnName).append(" SET DEFAULT ");
            appendDefaultValueTo(sql, expressionPrinter);
        }

        @Override
        public String toString() {
            StringBuilder sql = new StringBuilder();
            appendTo(sql, sql::append);
            return sql.toString();
        }
    }

    public static final class ColumnSetVisibility implements Serializable {
        private final String columnName;
        private final boolean visible;

        public ColumnSetVisibility(String columnName, boolean visible) {
            this.columnName = columnName;
            this.visible = visible;
        }

        public String getColumnName() {
            return columnName;
        }

        public boolean isVisible() {
            return visible;
        }

        @Override
        public String toString() {
            return columnName + " SET " + (visible ? "VISIBLE" : "INVISIBLE");
        }
    }

    public enum ConvertType {
        CONVERT_TO, DEFAULT_CHARACTER_SET, CHARACTER_SET
    }
}

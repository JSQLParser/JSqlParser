/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.index;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.AlterOperation;
import net.sf.jsqlparser.statement.alter.ConstraintState;
import net.sf.jsqlparser.statement.alter.DeferrableConstraint;
import net.sf.jsqlparser.statement.alter.EnableConstraint;
import net.sf.jsqlparser.statement.alter.ValidateConstraint;
import net.sf.jsqlparser.statement.create.table.ColumnDefinition;
import net.sf.jsqlparser.statement.create.table.ConstraintAttributes;
import net.sf.jsqlparser.statement.create.table.ConstraintDeclaration;
import net.sf.jsqlparser.statement.create.table.ConstraintKind;
import net.sf.jsqlparser.statement.create.table.ConstraintUsingIndex;
import net.sf.jsqlparser.statement.create.table.CreateTable;
import net.sf.jsqlparser.statement.create.table.ExcludeConstraint;
import net.sf.jsqlparser.statement.create.table.Index;
import net.sf.jsqlparser.statement.create.table.IndexOptions;
import net.sf.jsqlparser.statement.create.table.IndexSpecOption;
import net.sf.jsqlparser.statement.create.table.KeyConstraint;
import net.sf.jsqlparser.statement.create.table.KeyElement;
import net.sf.jsqlparser.statement.create.table.NamedConstraint;
import net.sf.jsqlparser.statement.create.table.TableElement;

/**
 * Reads index definitions from statements. The same SQL gives the same definition whichever dialect
 * parsed it and whichever statement form declares the index.
 */
public final class IndexDefinitions {
    private IndexDefinitions() {}

    /** What the statement says about indexes; no definitions for statements that declare none. */
    public static IndexStatement of(Statement statement) {
        List<IndexDefinition> definitions = new ArrayList<>();
        List<IndexStatement.ExistingIndexUse> uses = new ArrayList<>();
        List<IndexDefinitionOption> statementOptions = new ArrayList<>();
        boolean orReplace = false;
        boolean ifNotExists = false;
        boolean concurrently = false;
        if (statement instanceof CreateIndex) {
            CreateIndex createIndex = (CreateIndex) statement;
            IndexDefinition.Builder b = fromIndex(createIndex.getIndex());
            b.origin = new IndexOrigin(IndexOrigin.StatementKind.CREATE_INDEX,
                    IndexOrigin.DeclarationSite.STANDALONE);
            b.table = createIndex.getTable();
            b.predicate = createIndex.getWhere();
            if (createIndex.isOnly()) {
                b.partitionScope = IndexDefinition.PartitionScope.PARENT_ONLY;
            }
            if (createIndex.isNullFiltered()) {
                b.nullInclusion = IndexNullPolicy.Inclusion.EXCLUDE_ANY_NULL;
            }
            for (AlgorithmOrLockOption option : createIndex.getAlgorithmOrLockOptions()) {
                statementOptions
                        .add(new IndexDefinitionOption(option.getKind().name(), option.getValue()));
            }
            orReplace = createIndex.isOrReplace();
            ifNotExists = createIndex.isUsingIfNotExists();
            concurrently = createIndex.isConcurrently();
            definitions.add(b.build());
        } else if (statement instanceof CreateTable) {
            CreateTable createTable = (CreateTable) statement;
            if (createTable.getIndexes() != null) {
                for (Index index : createTable.getIndexes()) {
                    IndexDefinition.Builder b = fromIndex(index);
                    b.origin = new IndexOrigin(IndexOrigin.StatementKind.CREATE_TABLE,
                            IndexOrigin.DeclarationSite.TABLE);
                    b.table = createTable.getTable();
                    definitions.add(b.build());
                }
            }
            for (ConstraintDeclaration declaration : createTable.getConstraints()) {
                IndexDefinition.Builder b =
                        fromDeclaration(declaration, IndexOrigin.StatementKind.CREATE_TABLE);
                if (b != null) {
                    b.table = createTable.getTable();
                    definitions.add(b.build());
                }
            }
        } else if (statement instanceof Alter) {
            Alter alter = (Alter) statement;
            for (AlterExpression expression : alter.getAlterExpressions()) {
                readAlterExpression(alter.getTable(), expression, definitions, uses,
                        statementOptions);
            }
        }
        return new IndexStatement(definitions, uses, statementOptions, orReplace, ifNotExists,
                concurrently);
    }

    /**
     * What one action of an {@link Alter} says about indexes. {@link #of(Statement)} reads the
     * actions of a statement together.
     *
     * @param table the table of the statement, reported by the definitions; may be null
     */
    public static IndexStatement of(Table table, AlterExpression expression) {
        List<IndexDefinition> definitions = new ArrayList<>();
        List<IndexStatement.ExistingIndexUse> uses = new ArrayList<>();
        List<IndexDefinitionOption> statementOptions = new ArrayList<>();
        readAlterExpression(table, expression, definitions, uses, statementOptions);
        return new IndexStatement(definitions, uses, statementOptions, false, false, false);
    }

    private static void readAlterExpression(Table table, AlterExpression expression,
            List<IndexDefinition> definitions, List<IndexStatement.ExistingIndexUse> uses,
            List<IndexDefinitionOption> statementOptions) {
        if (expression.getOperation() == AlterOperation.ALGORITHM
                && expression.getAlgorithmOption() != null) {
            statementOptions.add(new IndexDefinitionOption("ALGORITHM",
                    expression.getAlgorithmOption()));
        } else if (expression.getOperation() == AlterOperation.LOCK
                && expression.getLockOption() != null) {
            statementOptions
                    .add(new IndexDefinitionOption("LOCK", expression.getLockOption()));
        } else if (expression.hasAddGroupElements()) {
            readAddGroup(table, expression, definitions, uses);
        } else if (definesColumns(expression.getOperation())) {
            readColumnDefinitionKeys(table, expression, definitions);
            if (expression.getOperation() == AlterOperation.ADD) {
                readAdd(table, expression, definitions, uses);
            }
        }
    }

    private static void readAdd(Table table, AlterExpression expression,
            List<IndexDefinition> definitions, List<IndexStatement.ExistingIndexUse> uses) {
        NamedConstraint constraint = expression.getConstraint();
        if (constraint instanceof ConstraintUsingIndex) {
            uses.add(existingIndexUse((ConstraintUsingIndex) constraint));
            return;
        }
        IndexDefinition.Builder b = addedIndex(expression);
        if (b == null || b.keys.isEmpty()) {
            return;
        }
        b.origin = new IndexOrigin(IndexOrigin.StatementKind.ALTER_TABLE,
                IndexOrigin.DeclarationSite.TABLE);
        readActionTail(b, expression);
        b.table = table;
        definitions.add(b.build());
    }

    /**
     * Reads every index of a mixed {@code ADD (...)} group in source order. The parser puts no
     * clause after the group; clauses set on the action of a built AST stay with the element a
     * single ADD would have read, so that its definition does not change.
     */
    private static void readAddGroup(Table table, AlterExpression expression,
            List<IndexDefinition> definitions, List<IndexStatement.ExistingIndexUse> uses) {
        TableElement tailOwner = singleAddChoice(expression);
        boolean tailRead = false;
        for (TableElement element : expression.getAddGroupElements()) {
            if (element instanceof ColumnDefinition) {
                readColumnKeys(table, (ColumnDefinition) element, definitions);
                continue;
            }
            if (element instanceof ConstraintUsingIndex) {
                uses.add(existingIndexUse((ConstraintUsingIndex) element));
                continue;
            }
            IndexDefinition.Builder b = groupElementIndex(element);
            if (b == null || b.keys.isEmpty()) {
                continue;
            }
            if (!tailRead && element == tailOwner) {
                readActionTail(b, expression);
                tailRead = true;
            }
            b.table = table;
            definitions.add(b.build());
        }
    }

    private static boolean definesColumns(AlterOperation operation) {
        return operation == AlterOperation.ADD || operation == AlterOperation.MODIFY
                || operation == AlterOperation.CHANGE;
    }

    /** Keys written on the columns an ADD, MODIFY or CHANGE action defines, in source order. */
    private static void readColumnDefinitionKeys(Table table, AlterExpression expression,
            List<IndexDefinition> definitions) {
        if (!expression.hasActiveColumnDefinitions()) {
            return;
        }
        for (ColumnDefinition column : expression.getColDataTypeList()) {
            readColumnKeys(table, column, definitions);
        }
    }

    /** A PRIMARY KEY or UNIQUE written on a column has that column as its key. */
    private static void readColumnKeys(Table table, ColumnDefinition column,
            List<IndexDefinition> definitions) {
        for (ConstraintDeclaration declaration : ConstraintDeclaration.fromElement(column)) {
            IndexDefinition.Builder b =
                    fromDeclaration(declaration, IndexOrigin.StatementKind.ALTER_TABLE);
            if (b != null) {
                b.table = table;
                definitions.add(b.build());
            }
        }
    }

    /** The index a table-level element of an ADD group declares, or null. */
    private static IndexDefinition.Builder groupElementIndex(TableElement element) {
        if (element instanceof Index) {
            IndexDefinition.Builder b = fromIndex((Index) element);
            b.origin = new IndexOrigin(IndexOrigin.StatementKind.ALTER_TABLE,
                    IndexOrigin.DeclarationSite.TABLE);
            return b;
        }
        if (element instanceof NamedConstraint) {
            return fromDeclaration(ConstraintDeclaration.fromElement(element).get(0),
                    IndexOrigin.StatementKind.ALTER_TABLE);
        }
        return null;
    }

    /**
     * The element {@link #readAdd} reads from an action: its first constraint, else its first
     * index.
     */
    private static TableElement singleAddChoice(AlterExpression expression) {
        NamedConstraint constraint = expression.getConstraint();
        if (constraint instanceof ConstraintUsingIndex) {
            return null;
        }
        if (constraint != null && kind(constraint.getKind()) != null) {
            return constraint;
        }
        return expression.getIndex();
    }

    /** DEFERRABLE, VALIDATE, ENABLE and the clauses after the key list kept on the action. */
    private static void readActionTail(IndexDefinition.Builder b, AlterExpression expression) {
        b.constraint = withStates(b.constraint, expression.getConstraints());
        readActionParameters(b, expression.getParameters());
    }

    private static IndexStatement.ExistingIndexUse existingIndexUse(
            ConstraintUsingIndex constraint) {
        IndexConstraint.Kind kind = kind(constraint.getKind());
        return new IndexStatement.ExistingIndexUse(
                constraint(constraint, kind == null ? IndexConstraint.Kind.NONE : kind),
                constraint.getExistingIndexName());
    }

    /**
     * The index a PRIMARY KEY, UNIQUE or EXCLUDE declaration defines, or null for another kind. A
     * key declared on a column without a key list has that column as its key.
     */
    private static IndexDefinition.Builder fromDeclaration(ConstraintDeclaration declaration,
            IndexOrigin.StatementKind statement) {
        IndexConstraint.Kind kind = kind(declaration.getKind());
        if (kind == null) {
            return null;
        }
        IndexDefinition.Builder b = fromConstraint(declaration.getConstraint(), kind);
        ColumnDefinition column = declaration.getColumn();
        b.origin = new IndexOrigin(statement, column != null
                ? IndexOrigin.DeclarationSite.COLUMN
                : IndexOrigin.DeclarationSite.TABLE);
        if (b.keys.isEmpty() && column != null) {
            IndexKey.Builder key = new IndexKey.Builder();
            key.columnName = column.getColumnName();
            b.keys.add(key.build());
        }
        return b;
    }

    /** The index an ADD action declares, or null when it declares none. */
    private static IndexDefinition.Builder addedIndex(AlterExpression expression) {
        NamedConstraint constraint = expression.getConstraint();
        if (constraint != null && kind(constraint.getKind()) != null) {
            return fromConstraint(constraint, kind(constraint.getKind()));
        }
        return expression.getIndex() == null ? null : fromIndex(expression.getIndex());
    }

    /** Some ALTER forms keep the clauses after the key list on the action itself. */
    private static void readActionParameters(IndexDefinition.Builder b, List<String> rest) {
        if (rest == null || rest.isEmpty()) {
            return;
        }
        List<String> tokens = new ArrayList<>(rest);
        if (tokens.size() >= 4 && "USING".equalsIgnoreCase(tokens.get(0))
                && "INDEX".equalsIgnoreCase(tokens.get(1))
                && "TABLESPACE".equalsIgnoreCase(tokens.get(2))) {
            b.locationKind = "TABLESPACE";
            b.locationName = tokens.get(3);
            tokens = tokens.subList(4, tokens.size());
        } else if (tokens.size() >= 2 && "USING".equalsIgnoreCase(tokens.get(0))) {
            b.usingMethod = tokens.get(1);
            tokens = tokens.subList(2, tokens.size());
        }
        unrecognized(b, tokens, null);
    }

    private static IndexConstraint.Kind kind(ConstraintKind kind) {
        if (kind == ConstraintKind.PRIMARY_KEY) {
            return IndexConstraint.Kind.PRIMARY_KEY;
        }
        if (kind == ConstraintKind.UNIQUE) {
            return IndexConstraint.Kind.UNIQUE;
        }
        return kind == ConstraintKind.EXCLUDE ? IndexConstraint.Kind.EXCLUDE : null;
    }

    private static IndexConstraint constraint(NamedConstraint constraint,
            IndexConstraint.Kind kind) {
        if (constraint == null) {
            return new IndexConstraint(kind, null, null, null, null, null);
        }
        ConstraintAttributes attributes = constraint.getConstraintAttributes();
        if (attributes == null) {
            return new IndexConstraint(kind, constraint.getName(), null, null, null, null);
        }
        Boolean enforced = attributes.getEnforced() != null ? attributes.getEnforced()
                : attributes.getEnabled();
        Boolean validated = attributes.isNotValid() ? Boolean.FALSE : attributes.getValidated();
        return new IndexConstraint(kind, constraint.getName(), attributes.getDeferrable(),
                attributes.getInitially() == null ? null
                        : IndexConstraint.Initially.valueOf(attributes.getInitially().name()),
                enforced, validated);
    }

    /** Some ALTER forms keep DEFERRABLE, VALIDATE and ENABLE on the action, not the constraint. */
    private static IndexConstraint withStates(IndexConstraint constraint,
            List<ConstraintState> states) {
        if (states == null || states.isEmpty()
                || constraint.getKind() == IndexConstraint.Kind.NONE) {
            return constraint;
        }
        Boolean deferrable = constraint.getDeferrable();
        Boolean enforced = constraint.getEnforced();
        Boolean validated = constraint.getValidated();
        for (ConstraintState state : states) {
            if (state instanceof DeferrableConstraint && deferrable == null) {
                deferrable = !((DeferrableConstraint) state).isNot();
            } else if (state instanceof EnableConstraint && enforced == null) {
                enforced = !((EnableConstraint) state).isDisable();
            } else if (state instanceof ValidateConstraint && validated == null) {
                validated = !((ValidateConstraint) state).isNot();
            }
        }
        return new IndexConstraint(constraint.getKind(), constraint.getName(), deferrable,
                constraint.getInitially(), enforced, validated);
    }

    private static IndexDefinition.Builder fromIndex(Index index) {
        IndexDefinition.Builder b = new IndexDefinition.Builder();
        b.indexNameParts.addAll(index.getNameParts());
        readHeadWords(b, index.getType());
        if (index.getKind() == Index.Kind.UNIQUE) {
            b.unique = true;
        }
        readOptions(b, index.getIndexOptions());
        if (index.getTailParameters() != null) {
            unrecognized(b, index.getTailParameters(), null);
        }
        readKeys(b, index.getColumns());
        return b;
    }

    private static IndexDefinition.Builder fromConstraint(NamedConstraint constraint,
            IndexConstraint.Kind kind) {
        IndexDefinition.Builder b = new IndexDefinition.Builder();
        b.constraint = constraint(constraint, kind);
        b.unique = kind != IndexConstraint.Kind.EXCLUDE;
        if (constraint instanceof KeyConstraint) {
            KeyConstraint key = (KeyConstraint) constraint;
            if (key.getIndexName() != null) {
                b.indexNameParts.add(key.getIndexName());
            }
            readOptions(b, key.getIndexOptions());
            readKeys(b, key.getColumns());
        } else if (constraint instanceof ExcludeConstraint) {
            ExcludeConstraint exclude = (ExcludeConstraint) constraint;
            readOptions(b, exclude.getIndexOptions());
            readKeys(b, exclude.getColumns());
            b.predicate = exclude.getExpression();
        }
        return b;
    }

    /** UNIQUE sets the flag, INDEX and KEY say nothing, every other word is a kind. */
    private static void readHeadWords(IndexDefinition.Builder b, String type) {
        if (type == null) {
            return;
        }
        for (String word : type.trim().split("\\s+")) {
            String upper = word.toUpperCase(Locale.ROOT);
            if (upper.isEmpty() || upper.equals("INDEX") || upper.equals("KEY")) {
                continue;
            }
            if (upper.equals("UNIQUE")) {
                b.unique = true;
            } else {
                b.indexKinds.add(upper);
            }
        }
    }

    private static void readOptions(IndexDefinition.Builder b, IndexOptions options) {
        if (options == null) {
            return;
        }
        b.usingMethod = options.getUsing();
        if (options.getClustering() != null) {
            b.clustering = IndexStorage.Clustering.valueOf(options.getClustering().name());
        }
        if (options.getNullsDistinct() != null) {
            b.nullUniqueness = options.getNullsDistinct() ? IndexNullPolicy.Uniqueness.DISTINCT
                    : IndexNullPolicy.Uniqueness.NOT_DISTINCT;
        }
        readIncludedAndStorage(b, options);
        if (options.getTableSpace() != null) {
            b.locationKind = "TABLESPACE";
            b.locationName = options.getTableSpace();
        }
        if (options.getCommentText() != null) {
            // some forms keep the comment as its SQL literal
            b.comment = new StringValue(options.getCommentText()).getNotExcapedValue();
        }
        readSpecOptions(b, options.getSpecOptions());
    }

    private static void readIncludedAndStorage(IndexDefinition.Builder b, IndexOptions options) {
        if (options.getIncludeColumns() != null) {
            for (String column : options.getIncludeColumns()) {
                b.includedColumns.add(new IndexColumn(column, IndexColumn.SortOrder.UNSPECIFIED,
                        IndexColumn.NullsOrder.UNSPECIFIED));
            }
        }
        if (options.getStorageParameters() != null) {
            for (net.sf.jsqlparser.statement.create.table.IndexOption option : options
                    .getStorageParameters()) {
                b.options.add(option(option));
            }
        }
    }

    private static void readSpecOptions(IndexDefinition.Builder b, List<IndexSpecOption> options) {
        if (options == null) {
            return;
        }
        List<String> rest = new ArrayList<>();
        for (IndexSpecOption option : options) {
            switch (option.getKind()) {
                case INDEX_TYPE:
                    // MySQL: when the type is written before and after the keys, the last wins
                    b.usingMethod = option.getValue();
                    break;
                case COMMENT:
                    b.comment = option.getComment().getNotExcapedValue();
                    break;
                case VISIBILITY:
                    b.visibility = Boolean.TRUE.equals(option.getVisible())
                            ? IndexDefinition.Visibility.VISIBLE
                            : IndexDefinition.Visibility.INVISIBLE;
                    break;
                case OTHER:
                    rest.addAll(option.getTokens());
                    break;
                default:
                    b.options.add(
                            new IndexDefinitionOption(option.getKind().name(), option.getValue()));
            }
        }
        unrecognized(b, rest, null);
    }

    private static IndexDefinitionOption option(
            net.sf.jsqlparser.statement.create.table.IndexOption option) {
        return new IndexDefinitionOption(option.getName(),
                option.getValue() == null ? null : option.getValue().toString());
    }

    private static void unrecognized(IndexDefinition.Builder b, List<String> tokens, Integer key) {
        if (tokens.isEmpty()) {
            return;
        }
        // one diagnostic for the index, in source order: the parser gives no clause boundaries
        if (key == null) {
            for (int i = 0; i < b.diagnostics.size(); i++) {
                IndexDiagnostic d = b.diagnostics.get(i);
                if (d.getKind() == IndexDiagnostic.Kind.UNRECOGNIZED && d.getKeyIndex() == null) {
                    List<String> merged = new ArrayList<>(d.getTokens());
                    merged.addAll(tokens);
                    b.diagnostics.set(i, new IndexDiagnostic(d.getKind(), merged, null));
                    return;
                }
            }
        }
        b.diagnostics.add(new IndexDiagnostic(IndexDiagnostic.Kind.UNRECOGNIZED,
                new ArrayList<>(tokens), key));
    }

    private static void readKeys(IndexDefinition.Builder b, List<KeyElement> elements) {
        if (elements == null) {
            return;
        }
        for (KeyElement element : elements) {
            int at = b.keys.size();
            List<String> rest = leftoverParams(element);
            b.keys.add(key(element, rest));
            unrecognized(b, rest, at);
            ambiguity(b, element, at);
        }
    }

    /** name(integer) is a prefix length to MySQL and a function call to PostgreSQL. */
    private static void ambiguity(IndexDefinition.Builder b, KeyElement element, int at) {
        String name = null;
        String number = null;
        Expression expression = element.getExpression();
        if (expression == null && element.getPrefixLength() != null) {
            name = element.getColumnName();
            number = element.getPrefixLength().toString();
        } else if (expression instanceof Function && !element.isExpressionParenthesized()) {
            Function function = (Function) expression;
            if (function.getParameters() != null && function.getParameters().size() == 1
                    && function.getParameters().get(0) instanceof LongValue) {
                name = function.getName();
                number = function.getParameters().get(0).toString();
            }
        }
        if (name != null) {
            b.diagnostics.add(new IndexDiagnostic(IndexDiagnostic.Kind.AMBIGUOUS_KEY,
                    Arrays.asList(name, "(", number, ")"), at));
        }
    }

    private static IndexKey key(KeyElement element, List<String> rest) {
        IndexKey.Builder k = new IndexKey.Builder();
        k.columnName = element.isExpression() ? null : element.getColumnName();
        k.expression = element.getExpression();
        if (element.getSortOrder() != null) {
            k.sortOrder = IndexColumn.SortOrder.valueOf(element.getSortOrder().name());
        }
        if (element.getNullOrdering() != null) {
            k.nullsOrder = IndexColumn.NullsOrder.valueOf(element.getNullOrdering().name());
        }
        if (element.getOperatorClassParameters() != null) {
            for (net.sf.jsqlparser.statement.create.table.IndexOption option : element
                    .getOperatorClassParameters()) {
                k.operatorClassParameters.add(option(option));
            }
        }
        k.prefixLength = element.getPrefixLength();
        k.collation = element.getCollation();
        k.operatorClass = element.getOperatorClass();
        k.exclusionOperator = element.getExclusionOperatorReference() == null ? null
                : element.getExclusionOperatorReference().toString();
        k.withoutOverlaps = element.isWithoutOverlaps();
        readLooseAttributes(k, rest);
        return k.build();
    }

    /** Some dialects leave the ordering and the collation in the token list only. */
    private static void readLooseAttributes(IndexKey.Builder k, List<String> rest) {
        for (int i = 0; i < rest.size();) {
            String token = rest.get(i);
            String next = i + 1 < rest.size() ? rest.get(i + 1) : null;
            if (k.sortOrder == IndexColumn.SortOrder.UNSPECIFIED
                    && (token.equalsIgnoreCase("ASC") || token.equalsIgnoreCase("DESC"))) {
                k.sortOrder = IndexColumn.SortOrder.valueOf(token.toUpperCase(Locale.ROOT));
                rest.remove(i);
            } else if (k.nullsOrder == IndexColumn.NullsOrder.UNSPECIFIED
                    && token.equalsIgnoreCase("NULLS") && next != null
                    && (next.equalsIgnoreCase("FIRST") || next.equalsIgnoreCase("LAST"))) {
                k.nullsOrder = IndexColumn.NullsOrder.valueOf(next.toUpperCase(Locale.ROOT));
                rest.remove(i + 1);
                rest.remove(i);
            } else if (k.collation == null && token.equalsIgnoreCase("COLLATE") && next != null) {
                k.collation = next;
                rest.remove(i + 1);
                rest.remove(i);
            } else {
                i++;
            }
        }
    }

    /**
     * Outside the PostgreSQL dialect the parser also writes the typed key attributes into the token
     * list. Take those back out; what is left has no field.
     */
    private static List<String> leftoverParams(KeyElement element) {
        if (element.getParams() == null) {
            return new ArrayList<>();
        }
        List<String> tokens = new ArrayList<>(element.getParams());
        if (element.getCollation() != null) {
            removePair(tokens, "COLLATE", element.getCollation());
        }
        if (element.getOperatorClass() != null) {
            int at = indexOf(tokens, element.getOperatorClass());
            if (at >= 0) {
                tokens.remove(at);
                if (element.getOperatorClassParameters() != null && at < tokens.size()
                        && tokens.get(at).startsWith("(")) {
                    tokens.remove(at);
                }
            }
        }
        if (element.getSortOrder() != null) {
            int at = indexOf(tokens, element.getSortOrder().name());
            if (at >= 0) {
                tokens.remove(at);
            }
        }
        if (element.getNullOrdering() != null) {
            removePair(tokens, "NULLS", element.getNullOrdering().name());
        }
        return tokens;
    }

    private static void removePair(List<String> tokens, String first, String second) {
        for (int i = 0; i + 1 < tokens.size(); i++) {
            if (tokens.get(i).equalsIgnoreCase(first)
                    && tokens.get(i + 1).equalsIgnoreCase(second)) {
                tokens.remove(i + 1);
                tokens.remove(i);
                return;
            }
        }
    }

    private static int indexOf(List<String> tokens, String word) {
        for (int i = 0; i < tokens.size(); i++) {
            if (tokens.get(i).equalsIgnoreCase(word)) {
                return i;
            }
        }
        return -1;
    }
}

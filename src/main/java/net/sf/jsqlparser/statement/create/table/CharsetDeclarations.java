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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.AlterExpressionTableOption;
import net.sf.jsqlparser.statement.alter.AlterOperation;

/**
 * Reads the character set and collation a DDL statement declares, in one shape for CREATE TABLE and
 * ALTER TABLE and for the columns of both. The parser stores the same declaration in different
 * places: a table default as {@link TableOption}s in CREATE TABLE and as an {@link AlterExpression}
 * with the operation CONVERT or COLLATE in ALTER TABLE, a column's character set on its
 * {@link ColDataType} and its collation among its {@link ColumnOption}s.
 *
 * <p>
 * It is not specific to one database: a column collation of PostgreSQL, SQL Server, Oracle or
 * SQLite and Oracle's table option DEFAULT COLLATION are read into the same result.
 */
public final class CharsetDeclarations {
    /** Type names that are national character types by their spelling alone. */
    private static final List<String> NATIONAL_TYPE_NAMES =
            Arrays.asList("NCHAR", "NVARCHAR", "NVARCHAR2", "NCLOB", "NTEXT");

    private CharsetDeclarations() {}

    /**
     * The table-level declarations of a {@link CreateTable} or an {@link Alter}; an empty result
     * for any other statement.
     */
    public static TableCharset ofTable(Statement statement) {
        List<TableCharset.Declaration> declarations = new ArrayList<>();
        if (statement instanceof CreateTable) {
            readTableOptions(((CreateTable) statement).getTableOptions(), declarations);
        } else if (statement instanceof Alter) {
            List<AlterExpression> expressions = ((Alter) statement).getAlterExpressions();
            if (expressions != null) {
                for (AlterExpression expression : expressions) {
                    readAlterExpression(expression, declarations);
                }
            }
        }
        return new TableCharset(declarations);
    }

    /**
     * The table-level declarations of one action of an {@link Alter}; an empty result for an action
     * that declares none. {@link #ofTable(Statement)} reads the actions of a statement together.
     */
    public static TableCharset ofAlterExpression(AlterExpression expression) {
        List<TableCharset.Declaration> declarations = new ArrayList<>();
        readAlterExpression(expression, declarations);
        return new TableCharset(declarations);
    }

    private static void readTableOptions(List<TableOption> options,
            List<TableCharset.Declaration> declarations) {
        if (options == null) {
            return;
        }
        for (TableOption option : options) {
            if (option.getKind() == TableOption.Kind.CHARACTER_SET) {
                declarations.add(defaultCharacterSet(option.getValue()));
            } else if (option.getKind() == TableOption.Kind.COLLATE) {
                declarations.add(defaultCollation(option.getValue()));
            }
        }
    }

    private static void readAlterExpression(AlterExpression expression,
            List<TableCharset.Declaration> declarations) {
        TableOption option = expression instanceof AlterExpressionTableOption
                ? ((AlterExpressionTableOption) expression).getStructuredTableOption()
                : null;
        if (option != null) {
            readTableOptions(Collections.singletonList(option), declarations);
        } else if (expression.getOperation() == AlterOperation.COLLATE) {
            declarations.add(defaultCollation(expression.getCollation()));
        } else if (expression.getOperation() == AlterOperation.CONVERT
                && expression.getCharacterSet() != null) {
            if (expression.getConvertType() == AlterExpression.ConvertType.CONVERT_TO) {
                declarations.add(new TableCharset.Declaration(TableCharset.Kind.CONVERT_TO,
                        DeclaredName.of(expression.getCharacterSet()),
                        DeclaredName.of(expression.getCollation())));
            } else {
                declarations.add(defaultCharacterSet(expression.getCharacterSet()));
                if (expression.getCollation() != null) {
                    declarations.add(defaultCollation(expression.getCollation()));
                }
            }
        }
    }

    private static TableCharset.Declaration defaultCharacterSet(String name) {
        return new TableCharset.Declaration(TableCharset.Kind.DEFAULT_CHARACTER_SET,
                DeclaredName.of(name), null);
    }

    private static TableCharset.Declaration defaultCollation(String name) {
        return new TableCharset.Declaration(TableCharset.Kind.DEFAULT_COLLATION, null,
                DeclaredName.of(name));
    }

    /**
     * The declarations of one column: a column of CREATE TABLE, or of ALTER TABLE ... ADD, MODIFY,
     * CHANGE or ALTER COLUMN ... TYPE as listed by {@link AlterExpression#getColDataTypeList()}.
     */
    public static ColumnCharset ofColumn(ColumnDefinition column) {
        ColDataType type = column.getColDataType();
        List<DeclaredName> collations = new ArrayList<>();
        if (column.getColumnOptions() != null) {
            for (ColumnOption option : column.getColumnOptions()) {
                if (option.getKind() == ColumnOption.Kind.COLLATE
                        && option.getCollation() != null) {
                    collations.add(DeclaredName.of(option.getCollation()));
                }
            }
        }
        if (type == null) {
            return new ColumnCharset(null, collations, null, false, false);
        }
        ColDataType.CharacterSetSyntax syntax = type.getCharacterSetSyntax();
        boolean shorthand = type.getCharacterSet() != null
                && (syntax == ColDataType.CharacterSetSyntax.ASCII
                        || syntax == ColDataType.CharacterSetSyntax.UNICODE
                        || syntax == ColDataType.CharacterSetSyntax.BYTE);
        return new ColumnCharset(DeclaredName.of(type.getCharacterSet()), collations,
                shorthand ? syntax : null, type.getBinaryAttribute() != null,
                isNational(type));
    }

    /**
     * Whether the type is spelled as a national character type, whatever the dialect: NATIONAL
     * CHAR, NCHAR, NVARCHAR, NVARCHAR2, NCLOB or NTEXT, also with VARYING or a LARGE OBJECT.
     */
    private static boolean isNational(ColDataType type) {
        if (type.getNationalCharacterType() != null) {
            return true;
        }
        String name = type.getTypeName();
        if (name == null) {
            return false;
        }
        String first = name.trim().split("\\s+")[0].toUpperCase(Locale.ROOT);
        return "NATIONAL".equals(first) || NATIONAL_TYPE_NAMES.contains(first);
    }
}

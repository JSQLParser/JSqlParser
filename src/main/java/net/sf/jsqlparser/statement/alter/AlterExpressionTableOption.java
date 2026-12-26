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

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import net.sf.jsqlparser.statement.create.table.TableOption;
import net.sf.jsqlparser.statement.create.table.ConstraintKind;

/**
 * Internal subclass for table-level option operations within ALTER TABLE. Handles ENGINE,
 * ALGORITHM, LOCK, KEY_BLOCK_SIZE, COMMENT, ENCRYPTION, AUTO_INCREMENT (SET_TABLE_OPTION),
 * DISCARD/IMPORT TABLESPACE, DISABLE/ENABLE KEYS, and MySQL's {@code WITH | WITHOUT VALIDATION}
 * modifier (VALIDATION).
 */
public class AlterExpressionTableOption extends AlterExpression {

    private TableOption structuredTableOption;
    private AlterExpressionPartition.ExchangeValidationMode validationMode;

    @Override
    public TableOption getStructuredTableOption() {
        return structuredTableOption;
    }

    /** Uses the same option model as CREATE TABLE, with legacy getters as live projections. */
    @SuppressWarnings("deprecation")
    public void setStructuredTableOption(TableOption option) {
        structuredTableOption = option;
        setOperation(AlterOperation.SET_TABLE_OPTION);
        super.setTableOption(null);
        super.setUseEqual(false);
    }

    /**
     * @return the mode of MySQL's {@code WITH | WITHOUT VALIDATION} modifier, which applies to the
     *         whole statement, or {@code null} for any other action. The mode written after
     *         {@code EXCHANGE PARTITION ... WITH TABLE} belongs to that action instead.
     */
    public AlterExpressionPartition.ExchangeValidationMode getValidationMode() {
        return getOperation() == AlterOperation.VALIDATION ? validationMode : null;
    }

    /** Makes this action the {@code WITH | WITHOUT VALIDATION} modifier. */
    public void setValidationMode(AlterExpressionPartition.ExchangeValidationMode validationMode) {
        this.validationMode = Objects.requireNonNull(validationMode, "validationMode");
        structuredTableOption = null;
        setOperation(AlterOperation.VALIDATION);
    }

    public AlterExpressionTableOption withValidationMode(
            AlterExpressionPartition.ExchangeValidationMode validationMode) {
        setValidationMode(validationMode);
        return this;
    }

    @Override
    public List<ColumnIdentityAction> getColumnIdentityActions() {
        return Collections.emptyList();
    }

    @Override
    protected boolean usesColumnActionBody() {
        return false;
    }

    @Override
    public boolean hasActiveConstraintHeader() {
        return false;
    }

    @Override
    protected boolean usesGeneralBody() {
        return false;
    }

    @Override
    public AlterOperation getOperation() {
        if (structuredTableOption != null) {
            switch (structuredTableOption.getKind()) {
                case ENGINE:
                    return AlterOperation.ENGINE;
                case KEY_BLOCK_SIZE:
                    return AlterOperation.KEY_BLOCK_SIZE;
                case COMMENT:
                    return structuredTableOption.isUseEquals()
                            ? AlterOperation.COMMENT_WITH_EQUAL_SIGN
                            : AlterOperation.COMMENT;
                default:
                    return AlterOperation.SET_TABLE_OPTION;
            }
        }
        return super.getOperation();
    }

    /** @deprecated Use {@link #getStructuredTableOption()}. */
    @Override
    @Deprecated
    public String getEngineOption() {
        return structuredTableOption != null
                && structuredTableOption.getKind() == TableOption.Kind.ENGINE
                        ? structuredTableOption.getValue()
                        : super.getEngineOption();
    }

    /** @deprecated Use {@link #setStructuredTableOption(TableOption)}. */
    @Override
    @Deprecated
    public void setEngineOption(String value) {
        if (structuredTableOption != null
                && structuredTableOption.getKind() == TableOption.Kind.ENGINE) {
            structuredTableOption.setValue(value);
        }
        super.setEngineOption(value);
    }

    /** @deprecated Use {@link #getStructuredTableOption()}. */
    @Override
    @Deprecated
    public int getKeyBlockSize() {
        return structuredTableOption != null
                && structuredTableOption.getKind() == TableOption.Kind.KEY_BLOCK_SIZE
                        ? Integer.parseInt(structuredTableOption.getValue())
                        : super.getKeyBlockSize();
    }

    /** @deprecated Use {@link #setStructuredTableOption(TableOption)}. */
    @Override
    @Deprecated
    public void setKeyBlockSize(int value) {
        if (structuredTableOption != null
                && structuredTableOption.getKind() == TableOption.Kind.KEY_BLOCK_SIZE) {
            structuredTableOption.setValue(Integer.toString(value));
        }
        super.setKeyBlockSize(value);
    }

    @Override
    public String getCommentText() {
        return structuredTableOption != null
                && structuredTableOption.getKind() == TableOption.Kind.COMMENT
                        ? structuredTableOption.getValue()
                        : super.getCommentText();
    }

    @Override
    public void setCommentText(String value) {
        if (structuredTableOption != null
                && structuredTableOption.getKind() == TableOption.Kind.COMMENT) {
            structuredTableOption.setValue(value);
        }
        super.setCommentText(value);
    }

    /** @deprecated Use {@link #getStructuredTableOption()}. */
    @Override
    @Deprecated
    public String getTableOption() {
        return structuredTableOption == null ? super.getTableOption()
                : structuredTableOption.toString();
    }

    /** @deprecated Use {@link #setStructuredTableOption(TableOption)}. */
    @Override
    @Deprecated
    public void setTableOption(String option) {
        structuredTableOption = null;
        super.setTableOption(option);
    }

    @Override
    public boolean getUseEqual() {
        return structuredTableOption == null ? super.getUseEqual()
                : structuredTableOption.isUseEquals();
    }

    @Override
    public void setUseEqual(boolean useEqual) {
        if (structuredTableOption != null) {
            structuredTableOption.setUseEquals(useEqual);
        }
        super.setUseEqual(useEqual);
    }

    @Override
    public ConstraintKind getConstraintKind() {
        return ConstraintKind.OTHER;
    }

    @Override
    protected void appendBody(StringBuilder b) {
        if (structuredTableOption != null) {
            b.append(structuredTableOption);
            return;
        }
        switch (getOperation()) {
            case VALIDATION:
                b.append(validationMode).append(" VALIDATION");
                break;
            case SET_TABLE_OPTION:
                b.append(getTableOption());
                break;
            case COMMENT:
                b.append("COMMENT ");
                b.append(getCommentText());
                break;
            case COMMENT_WITH_EQUAL_SIGN:
                b.append("COMMENT = ");
                b.append(getCommentText());
                break;
            default:
                toStringSimpleKeyword(b);
                break;
        }
    }
}

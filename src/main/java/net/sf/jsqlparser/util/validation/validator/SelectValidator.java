/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util.validation.validator;

import net.sf.jsqlparser.statement.select.DataChangeTable;
import net.sf.jsqlparser.statement.select.MatchRecognize;

import java.util.List;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.MySQLIndexHint;
import net.sf.jsqlparser.expression.SQLServerHints;
import net.sf.jsqlparser.expression.WindowDefinition;
import net.sf.jsqlparser.parser.feature.Feature;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.imprt.Import;
import net.sf.jsqlparser.statement.piped.AggregatePipeOperator;
import net.sf.jsqlparser.statement.piped.AsPipeOperator;
import net.sf.jsqlparser.statement.piped.CallPipeOperator;
import net.sf.jsqlparser.statement.piped.DropPipeOperator;
import net.sf.jsqlparser.statement.piped.ExtendPipeOperator;
import net.sf.jsqlparser.statement.piped.FromQuery;
import net.sf.jsqlparser.statement.piped.JoinPipeOperator;
import net.sf.jsqlparser.statement.piped.LimitPipeOperator;
import net.sf.jsqlparser.statement.piped.OrderByPipeOperator;
import net.sf.jsqlparser.statement.piped.PipeOperator;
import net.sf.jsqlparser.statement.piped.PipeOperatorVisitor;
import net.sf.jsqlparser.statement.piped.PivotPipeOperator;
import net.sf.jsqlparser.statement.piped.RenamePipeOperator;
import net.sf.jsqlparser.statement.piped.SelectPipeOperator;
import net.sf.jsqlparser.statement.piped.SetOperationPipeOperator;
import net.sf.jsqlparser.statement.piped.SetPipeOperator;
import net.sf.jsqlparser.statement.piped.TableSamplePipeOperator;
import net.sf.jsqlparser.statement.piped.UnPivotPipeOperator;
import net.sf.jsqlparser.statement.piped.WherePipeOperator;
import net.sf.jsqlparser.statement.piped.WindowPipeOperator;
import net.sf.jsqlparser.statement.select.ExceptOp;
import net.sf.jsqlparser.statement.select.Fetch;
import net.sf.jsqlparser.statement.select.ForMode;
import net.sf.jsqlparser.statement.select.ForUpdateClause;
import net.sf.jsqlparser.statement.select.FromItemVisitor;
import net.sf.jsqlparser.statement.select.InterpolateElement;
import net.sf.jsqlparser.statement.select.IntersectOp;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.LateralSubSelect;
import net.sf.jsqlparser.statement.select.MinusOp;
import net.sf.jsqlparser.statement.select.MySqlSelectIntoClause;
import net.sf.jsqlparser.statement.select.MySqlSelectModifier;
import net.sf.jsqlparser.statement.select.Offset;
import net.sf.jsqlparser.statement.select.OptionClause;
import net.sf.jsqlparser.statement.select.OptionHint;
import net.sf.jsqlparser.statement.select.ParenthesedFromItem;
import net.sf.jsqlparser.statement.select.ParenthesedSelect;
import net.sf.jsqlparser.statement.select.Pivot;
import net.sf.jsqlparser.statement.select.PivotQuery;
import net.sf.jsqlparser.statement.select.UnPivotQuery;
import net.sf.jsqlparser.statement.select.PivotVisitor;
import net.sf.jsqlparser.statement.select.PivotXml;
import net.sf.jsqlparser.statement.select.PivotedFromItem;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.SelectItemVisitor;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.TableFunction;
import net.sf.jsqlparser.statement.select.TableStatement;
import net.sf.jsqlparser.statement.select.UnPivot;
import net.sf.jsqlparser.statement.select.UnionOp;
import net.sf.jsqlparser.statement.select.Values;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.util.validation.ValidationCapability;
import net.sf.jsqlparser.util.validation.ValidationUtil;
import net.sf.jsqlparser.util.validation.metadata.NamedObject;

/**
 * @author gitmotte
 */
public class SelectValidator extends AbstractValidator<SelectItem<?>>
        implements SelectVisitor<Void>, SelectItemVisitor<Void>, FromItemVisitor<Void>,
        PivotVisitor<Void> {

    @SuppressWarnings({"PMD.CyclomaticComplexity"})
    @Override
    public <S> Void visit(DataChangeTable dataChangeTable, S context) {
        dataChangeTable.getStatement().accept(getValidator(StatementValidator.class), context);
        validateOptional(dataChangeTable.getPivot(), p -> p.accept(this, context));
        validateOptional(dataChangeTable.getUnPivot(), p -> p.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(MatchRecognize matchRecognize, S context) {
        validateFeature(Feature.matchRecognize);
        if (matchRecognize.getOptions() != null) {
            validateFeature(Feature.matchRecognizeOptions);
        }
        validateOptionalFromItem(matchRecognize.getInput());
        validateOptional(matchRecognize.getPivot(), p -> p.accept(this, context));
        validateOptional(matchRecognize.getUnPivot(), p -> p.accept(this, context));
        validateOptionalExpressions(matchRecognize.getPartitionBy());
        validateOptionalOrderByElements(matchRecognize.getOrderByElements());
        getValidator(MatchRecognizeValidator.class).validate(matchRecognize);
        getValidator(ExpressionValidator.class).validateMatchRecognizeExpressions(matchRecognize);
        return null;
    }

    @Override
    public <S> Void visit(PivotedFromItem pivotedFromItem, S context) {
        validateOptionalFromItem(pivotedFromItem.getInput());
        validateOptional(pivotedFromItem.getPivot(), p -> p.accept(this, context));
        validateOptional(pivotedFromItem.getUnPivot(), p -> p.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(PlainSelect plainSelect, S context) {
        if (isNotEmpty(plainSelect.getWithItemsList())) {
            plainSelect.getWithItemsList()
                    .forEach(withItem -> withItem.accept((SelectVisitor<Void>) this, context));
        }

        for (ValidationCapability c : getCapabilities()) {
            validateFeature(c, Feature.select);
            validateFeature(c, plainSelect.getMySqlHintStraightJoin(),
                    Feature.mySqlHintStraightJoin);
            validateOptionalFeature(c, plainSelect.getOracleHint(), Feature.oracleHint);
            validateOptionalFeature(c, plainSelect.getSkip(), Feature.skip);
            validateOptionalFeature(c, plainSelect.getFirst(), Feature.first);

            if (plainSelect.getDistinct() != null) {
                if (plainSelect.getDistinct().isUseUnique()) {
                    validateFeature(c, Feature.selectUnique);
                } else {
                    validateFeature(c, Feature.distinct);
                }
                validateOptionalFeature(c, plainSelect.getDistinct().getOnSelectItems(),
                        Feature.distinctOn);
            }

            validateOptionalFeature(c, plainSelect.getTop(), Feature.top);
            validateFeature(c, plainSelect.getMySqlSqlCacheFlag() != null,
                    Feature.mysqlSqlCacheFlag);
            validateFeature(c, plainSelect.getMySqlSqlCalcFoundRows(), Feature.mysqlCalcFoundRows);
            validateFeature(c, plainSelect.getMySqlSelectModifiers().stream()
                    .anyMatch(modifier -> modifier == MySqlSelectModifier.HIGH_PRIORITY
                            || modifier == MySqlSelectModifier.SQL_SMALL_RESULT
                            || modifier == MySqlSelectModifier.SQL_BIG_RESULT
                            || modifier == MySqlSelectModifier.SQL_BUFFER_RESULT),
                    Feature.mysqlSelectModifiers);
            validateOptionalFeature(c, plainSelect.getIntoClause(), Feature.selectInto);
            validateOptionalFeature(c, plainSelect.getMySqlSelectIntoClause(),
                    Feature.selectInto);
            validateOptionalFeature(c, plainSelect.getKsqlWindow(), Feature.kSqlWindow);
            validateFeature(c,
                    isNotEmpty(plainSelect.getOrderByElements()) && plainSelect.isOracleSiblings(),
                    Feature.oracleOrderBySiblings);

            validateForUpdate(c, plainSelect);

            validateOptionalFeature(c, plainSelect.getForXmlPath(), Feature.selectForXmlPath);
            validateOptionalFeature(c, plainSelect.getOptimizeFor(), Feature.optimizeFor);
        } // end for

        validateOptionalFromItem(plainSelect.getFromItem());
        validateOptionalFromItems(plainSelect.getIntoTables());
        validateOptionalJoins(plainSelect.getJoins());
        if (isNotEmpty(plainSelect.getLateralViews())) {
            plainSelect.getLateralViews()
                    .forEach(view -> validateOptionalExpression(view.getGeneratorFunction()));
        }

        // after the FROM items, to correctly recognize aliased tables
        if (plainSelect.getDistinct() != null
                && isNotEmpty(plainSelect.getDistinct().getOnSelectItems())) {
            plainSelect.getDistinct().getOnSelectItems()
                    .forEach(item -> item.accept(this, context));
        }
        validateOptional(plainSelect.getSkip(),
                skip -> validateOptionalExpression(skip.getJdbcParameter()));
        validateOptional(plainSelect.getFirst(),
                first -> validateOptionalExpression(first.getJdbcParameter()));
        validateOptional(plainSelect.getTop(),
                top -> validateOptionalExpression(top.getExpression()));
        if (isNotEmpty(plainSelect.getSelectItems())) {
            plainSelect.getSelectItems().forEach(item -> item.accept(this, context));
        }

        validateOptionalExpression(plainSelect.getPreWhere());
        validateOptionalExpression(plainSelect.getWhere());
        validateOptionalExpression(plainSelect.getOracleHierarchical());
        validateOptional(plainSelect.getMySqlSelectIntoClause(),
                this::validateMySqlSelectIntoClause);

        if (plainSelect.getGroupBy() != null) {
            plainSelect.getGroupBy().accept(getValidator(GroupByValidator.class), context);
        }

        validateOptionalExpression(plainSelect.getHaving());
        validateOptionalExpression(plainSelect.getQualify());
        if (isNotEmpty(plainSelect.getWindowDefinitions())) {
            for (WindowDefinition windowDefinition : plainSelect.getWindowDefinitions()) {
                validateOptionalExpressions(windowDefinition.getPartitionExpressionList());
                validateOptionalOrderByElements(windowDefinition.getOrderByElements());
            }
        }
        validateOptionalOrderByElements(plainSelect.getOrderByElements());
        validateOptionalInterpolate(plainSelect.getInterpolate());
        validateOptionalOption(plainSelect.getOption());

        if (plainSelect.getLimit() != null) {
            getValidator(LimitValidator.class).validate(plainSelect.getLimit());
        }

        if (plainSelect.getOffset() != null) {
            validateOffset(plainSelect.getOffset());
        }

        if (plainSelect.getFetch() != null) {
            validateFetch(plainSelect.getFetch());
        }

        validateOptional(plainSelect.getPivot(), p -> p.accept(this, context));

        return null;
    }

    @Override
    public <S> Void visit(UnPivotQuery unPivotQuery, S context) {
        validateFeature(Feature.pivot);
        validateOptionalFromItem(unPivotQuery.getFromItem());
        validateOptionalExpressions(unPivotQuery.getOnExpressions());
        return null;
    }

    @Override
    public <S> Void visit(PivotQuery pivotQuery, S context) {
        if (isNotEmpty(pivotQuery.getWithItemsList())) {
            pivotQuery.getWithItemsList()
                    .forEach(withItem -> withItem.accept((SelectVisitor<Void>) this, context));
        }

        validateFeature(Feature.pivot);
        validateOptionalFromItem(pivotQuery.getFromItem());
        validateOptionalExpressions(pivotQuery.getOnExpressions());
        if (isNotEmpty(pivotQuery.getUsingItems())) {
            pivotQuery.getUsingItems().forEach(item -> item.accept(this, context));
        }
        validateOptionalExpressions(pivotQuery.getGroupByExpressions());
        validateOptionalOrderByElements(pivotQuery.getOrderByElements());
        validateOptionalInterpolate(pivotQuery.getInterpolate());
        validateOptionalOption(pivotQuery.getOption());

        if (pivotQuery.getLimit() != null) {
            getValidator(LimitValidator.class).validate(pivotQuery.getLimit());
        }
        if (pivotQuery.getOffset() != null) {
            validateOffset(pivotQuery.getOffset());
        }
        if (pivotQuery.getFetch() != null) {
            validateFetch(pivotQuery.getFetch());
        }
        return null;
    }

    private void validateOptionalOption(OptionClause option) {
        if (option != null) {
            for (OptionHint optionHint : option.getOptionHints()) {
                validateOptionalExpression(optionHint.getValue());
                if (optionHint.getParameters() != null) {
                    optionHint.getParameters().forEach(this::validateOptionalExpression);
                }
            }
        }
    }

    private void validateMySqlSelectIntoClause(MySqlSelectIntoClause mySqlSelectIntoClause) {
        validateOptionalExpression(mySqlSelectIntoClause.getFileName());
        validateOptionalExpression(mySqlSelectIntoClause.getFieldsTerminatedBy());
        validateOptionalExpression(mySqlSelectIntoClause.getFieldsEnclosedBy());
        validateOptionalExpression(mySqlSelectIntoClause.getFieldsEscapedBy());
        validateOptionalExpression(mySqlSelectIntoClause.getLinesStartingBy());
        validateOptionalExpression(mySqlSelectIntoClause.getLinesTerminatedBy());
    }

    private void validateOptionalInterpolate(List<InterpolateElement> interpolate) {
        if (interpolate != null) {
            for (InterpolateElement element : interpolate) {
                validateOptionalExpression(element.getColumn());
                validateOptionalExpression(element.getExpression());
            }
        }
    }

    @Override
    public <S> Void visit(SelectItem<?> selectExpressionItem, S context) {
        selectExpressionItem.getExpression().accept(getValidator(ExpressionValidator.class),
                context);
        return null;
    }

    @Override
    public <S> Void visit(ParenthesedSelect selectBody, S context) {
        if (isNotEmpty(selectBody.getWithItemsList())) {
            selectBody.getWithItemsList()
                    .forEach(withItem -> withItem.accept((SelectVisitor<Void>) this, context));
        }
        selectBody.getSelect().accept((SelectVisitor<Void>) this, context);
        validateOptional(selectBody.getPivot(), p -> p.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(Table table, S context) {
        if (table.isTableVariable()) {
            validateFeature(Feature.tableVariable);
        } else {
            validateNameWithAlias(NamedObject.table, table.getFullyQualifiedName(),
                    ValidationUtil.getAlias(table.getAlias()));
        }

        validateOptional(table.getPivot(), p -> p.accept(this, context));
        validateOptional(table.getUnPivot(), up -> up.accept(this, context));

        if (table.getIndexedBy() != null) {
            validateName(NamedObject.index, table.getIndexedBy());
        }
        if (table.getIndexHints() != null) {
            for (MySQLIndexHint indexHint : table.getIndexHints()) {
                if (isNotEmpty(indexHint.getIndexNames())) {
                    indexHint.getIndexNames().forEach(i -> validateName(NamedObject.index, i));
                }
            }
        }
        SQLServerHints sqlServerHints = table.getSqlServerHints();
        if (sqlServerHints != null) {
            validateName(NamedObject.index, sqlServerHints.getIndexName());
        }
        return null;
    }

    @Override
    public <S> Void visit(Pivot pivot, S context) {
        validateFeature(Feature.pivot);
        validateOptionalExpressions(pivot.getForColumns());
        validatePivotFunctions(pivot, context);
        return null;
    }

    private <S> void validatePivotFunctions(Pivot pivot, S context) {
        if (isNotEmpty(pivot.getFunctionItems())) {
            ExpressionValidator v = getValidator(ExpressionValidator.class);
            pivot.getFunctionItems().forEach(f -> f.getExpression().accept(v, context));
        }
    }

    @Override
    public <S> Void visit(UnPivot unpivot, S context) {
        validateFeature(Feature.unpivot);

        validateOptionalExpressions(unpivot.getUnPivotForClause());
        validateOptionalExpressions(unpivot.getUnPivotClause());
        return null;
    }

    @Override
    public <S> Void visit(PivotXml pivot, S context) {
        validateFeature(Feature.pivotXml);
        validateOptionalExpressions(pivot.getForColumns());
        validatePivotFunctions(pivot, context);
        if (pivot.getInSelect() != null) {
            pivot.getInSelect().accept((SelectVisitor<Void>) this, context);
        }
        return null;
    }

    public void validateOffset(Offset offset) {
        for (ValidationCapability c : getCapabilities()) {
            validateFeature(c, Feature.offset);
            validateOptionalFeature(c, offset.getOffsetParam(), Feature.offsetParam);
        }

        validateOptionalExpression(offset.getOffset());
    }

    public void validateFetch(Fetch fetch) {
        for (ValidationCapability c : getCapabilities()) {
            validateFeature(c, Feature.fetch);
            validateFeature(c, fetch.isFetchParamFirst(), Feature.fetchFirst);
            validateFeature(c, !fetch.isFetchParamFirst(), Feature.fetchNext);
        }

        validateOptionalExpression(fetch.getExpression());
    }

    public void validateOptionalJoins(List<Join> joins) {
        if (joins != null) {
            for (Join join : joins) {
                validateOptionalJoin(join);
            }
        }
    }

    public void validateOptionalJoin(Join join) {
        for (ValidationCapability c : getCapabilities()) {
            validateFeature(c, Feature.join);
            validateFeature(c, join.isSimple() && join.isOuter(), Feature.joinOuterSimple);
            validateFeature(c, join.isSimple(), Feature.joinSimple);
            validateFeature(c, join.isRight(), Feature.joinRight);
            validateFeature(c, join.isNatural(), Feature.joinNatural);
            validateFeature(c, join.isFull(), Feature.joinFull);
            validateFeature(c, join.isLeft(), Feature.joinLeft);
            validateFeature(c, join.isCross(), Feature.joinCross);
            validateFeature(c, join.isOuter(), Feature.joinOuter);
            validateFeature(c, join.isInner(), Feature.joinInner);
            validateFeature(c, join.isSemi(), Feature.joinSemi);
            validateFeature(c, join.isAnti(), Feature.joinAnti);
            validateFeature(c, join.isStraight(), Feature.joinStraight);
            validateFeature(c, join.isApply(), Feature.joinApply);
            validateFeature(c, join.isAsOf(), Feature.joinAsOf);
            validateFeature(c, join.isWindowJoin(), Feature.joinWindow);
            validateOptionalFeature(c, join.getUsingColumns(), Feature.joinUsingColumns);
        }

        validateOptionalFromItem(join.getFromItem());
        validateOptionalExpression(join.getSimilarity());
        for (Expression onExpression : join.getOnExpressions()) {
            validateOptionalExpression(onExpression);
        }
        validateOptionalExpressions(join.getUsingColumns());
    }

    private void validateForUpdate(ValidationCapability c, Select select) {
        if (select.getForMode() != null) {
            validateFeature(c, Feature.selectForUpdate);
            validateFeature(c, select.getForMode() == ForMode.KEY_SHARE,
                    Feature.selectForKeyShare);
            validateFeature(c, select.getForMode() == ForMode.NO_KEY_UPDATE,
                    Feature.selectForNoKeyUpdate);
            validateFeature(c, select.getForMode() == ForMode.SHARE,
                    Feature.selectForShare);

            if (select.getForUpdateTables() != null) {
                select.getForUpdateTables()
                        .forEach(t -> validateOptionalFeature(c, t,
                                Feature.selectForUpdateOfTable));
            }
            validateOptionalFeature(c, select.getWait(), Feature.selectForUpdateWait);
            validateFeature(c, select.isNoWait(), Feature.selectForUpdateNoWait);
            validateFeature(c, select.isSkipLocked(), Feature.selectForUpdateSkipLocked);

            if (select.getAdditionalForUpdateClauses() != null) {
                for (ForUpdateClause forUpdateClause : select
                        .getAdditionalForUpdateClauses()) {
                    validateFeature(c, forUpdateClause.getMode() == ForMode.KEY_SHARE,
                            Feature.selectForKeyShare);
                    validateFeature(c, forUpdateClause.getMode() == ForMode.NO_KEY_UPDATE,
                            Feature.selectForNoKeyUpdate);
                    validateFeature(c, forUpdateClause.getMode() == ForMode.SHARE,
                            Feature.selectForShare);
                    if (forUpdateClause.getTables() != null) {
                        forUpdateClause.getTables()
                                .forEach(t -> validateOptionalFeature(c, t,
                                        Feature.selectForUpdateOfTable));
                    }
                    validateOptionalFeature(c, forUpdateClause.getWait(),
                            Feature.selectForUpdateWait);
                    validateFeature(c, forUpdateClause.isNoWait(),
                            Feature.selectForUpdateNoWait);
                    validateFeature(c, forUpdateClause.isSkipLocked(),
                            Feature.selectForUpdateSkipLocked);
                }
            }
        }
    }

    @Override
    public <S> Void visit(SetOperationList setOperation, S context) {
        if (isNotEmpty(setOperation.getWithItemsList())) {
            setOperation.getWithItemsList()
                    .forEach(withItem -> withItem.accept((SelectVisitor<Void>) this, context));
        }
        for (ValidationCapability c : getCapabilities()) {
            validateFeature(c, Feature.setOperation);
            validateFeature(c,
                    setOperation.getOperations().stream().anyMatch(o -> o instanceof UnionOp),
                    Feature.setOperationUnion);
            validateFeature(c,
                    setOperation.getOperations().stream().anyMatch(o -> o instanceof IntersectOp),
                    Feature.setOperationIntersect);
            validateFeature(c,
                    setOperation.getOperations().stream().anyMatch(o -> o instanceof ExceptOp),
                    Feature.setOperationExcept);
            validateFeature(c,
                    setOperation.getOperations().stream().anyMatch(o -> o instanceof MinusOp),
                    Feature.setOperationMinus);
            validateForUpdate(c, setOperation);
        }

        if (isNotEmpty(setOperation.getSelects())) {
            setOperation.getSelects().forEach(s -> s.accept((SelectVisitor<Void>) this, context));
        }

        validateOptionalOrderByElements(setOperation.getOrderByElements());
        validateOptionalInterpolate(setOperation.getInterpolate());
        validateOptionalOption(setOperation.getOption());

        if (setOperation.getLimit() != null) {
            getValidator(LimitValidator.class).validate(setOperation.getLimit());
        }

        if (setOperation.getOffset() != null) {
            validateOffset(setOperation.getOffset());
        }

        if (setOperation.getFetch() != null) {
            validateFetch(setOperation.getFetch());
        }
        return null;
    }

    @Override
    public <S> Void visit(WithItem<?> withItem, S context) {
        for (ValidationCapability c : getCapabilities()) {
            validateFeature(c, Feature.withItem);
            validateFeature(c, withItem.isRecursive(), Feature.withItemRecursive);
        }
        if (isNotEmpty(withItem.getWithItemList())) {
            withItem.getWithItemList().forEach(wi -> wi.accept(this, context));
        }
        if (withItem.getCycleClause() != null) {
            withItem.getCycleClause().accept(getValidator(ExpressionValidator.class), context);
        }
        if (withItem.getExpression() != null) {
            withItem.getExpression().accept(getValidator(ExpressionValidator.class), context);
        }
        withItem.accept(getValidator(StatementValidator.class), context);
        return null;
    }

    @Override
    public <S> Void visit(LateralSubSelect lateralSubSelect, S context) {
        if (isNotEmpty(lateralSubSelect.getWithItemsList())) {
            lateralSubSelect.getWithItemsList()
                    .forEach(withItem -> withItem.accept((SelectVisitor<Void>) this, context));
        }

        validateFeature(Feature.lateralSubSelect);
        validateOptional(lateralSubSelect.getPivot(), p -> p.accept(this, context));
        validateOptional(lateralSubSelect.getUnPivot(), up -> up.accept(this, context));
        validateOptional(lateralSubSelect.getSelect(),
                e -> e.accept((SelectVisitor<Void>) this, context));
        return null;
    }

    @Override
    public <S> Void visit(TableStatement tableStatement, S context) {
        if (isNotEmpty(tableStatement.getWithItemsList())) {
            tableStatement.getWithItemsList()
                    .forEach(withItem -> withItem.accept((SelectVisitor<Void>) this, context));
        }
        getValidator(TableStatementValidator.class).validate(tableStatement);
        return null;
    }

    @Override
    public <S> Void visit(TableFunction tableFunction, S context) {
        validateFeature(Feature.tableFunction);
        validateOptionalExpressions(tableFunction.getFunctions());

        validateOptional(tableFunction.getPivot(), p -> p.accept(this, context));
        validateOptional(tableFunction.getUnPivot(), up -> up.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(ParenthesedFromItem parenthesis, S context) {
        validateOptional(parenthesis.getFromItem(), e -> e.accept(this, context));
        validateOptionalJoins(parenthesis.getJoins());
        validateOptional(parenthesis.getPivot(), p -> p.accept(this, context));
        validateOptional(parenthesis.getUnPivot(), up -> up.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(Values values, S context) {
        if (isNotEmpty(values.getWithItemsList())) {
            values.getWithItemsList()
                    .forEach(withItem -> withItem.accept((SelectVisitor<Void>) this, context));
        }
        getValidator(ValuesStatementValidator.class).validate(values);
        return null;
    }

    @Override
    public <S> Void visit(Import imprt, S context) {
        validateFeature(Feature.imprt);
        return null;
    }

    @Override
    public <S> Void visit(FromQuery fromQuery, S context) {
        if (isNotEmpty(fromQuery.getWithItemsList())) {
            fromQuery.getWithItemsList()
                    .forEach(withItem -> withItem.accept((SelectVisitor<Void>) this, context));
        }

        validateOptionalFromItem(fromQuery.getFromItem());
        if (isNotEmpty(fromQuery.getLateralViews())) {
            fromQuery.getLateralViews()
                    .forEach(view -> validateOptionalExpression(view.getGeneratorFunction()));
        }
        validateOptionalJoins(fromQuery.getJoins());

        PipeOperatorWalker<S> pipeOperators = new PipeOperatorWalker<>();
        for (PipeOperator pipeOperator : fromQuery.getPipeOperators()) {
            pipeOperator.accept(pipeOperators, context);
        }
        return null;
    }

    /** Validates the expressions, joins and nested queries of the pipe operators of a FromQuery. */
    private final class PipeOperatorWalker<S> implements PipeOperatorVisitor<Void, S> {

        @Override
        public Void visit(AggregatePipeOperator aggregate, S context) {
            validateSelectItems(aggregate.getSelectItems(), context);
            validateSelectItems(aggregate.getGroupItems(), context);
            return null;
        }

        @Override
        public Void visit(AsPipeOperator as, S context) {
            return null;
        }

        @Override
        public Void visit(CallPipeOperator call, S context) {
            validateOptionalFromItem(call.getTableFunction(), SelectValidator.this);
            return null;
        }

        @Override
        public Void visit(DropPipeOperator drop, S context) {
            validateOptionalExpressions(drop.getColumns());
            return null;
        }

        @Override
        public Void visit(ExtendPipeOperator extend, S context) {
            return visit((SelectPipeOperator) extend, context);
        }

        @Override
        public Void visit(JoinPipeOperator join, S context) {
            validateOptionalJoin(join.getJoin());
            return null;
        }

        @Override
        public Void visit(LimitPipeOperator limit, S context) {
            validateOptionalExpression(limit.getLimitExpression());
            validateOptionalExpression(limit.getOffsetExpression());
            return null;
        }

        @Override
        public Void visit(OrderByPipeOperator orderBy, S context) {
            validateOptionalOrderByElements(orderBy.getOrderByElements());
            return null;
        }

        @Override
        public Void visit(PivotPipeOperator pivot, S context) {
            validateOptionalExpression(pivot.getAggregateExpression());
            validateSelectItems(pivot.getPivotColumns(), context);
            return null;
        }

        @Override
        public Void visit(RenamePipeOperator rename, S context) {
            return visit((SelectPipeOperator) rename, context);
        }

        @Override
        public Void visit(SelectPipeOperator select, S context) {
            validateSelectItems(select.getSelectItems(), context);
            return null;
        }

        @Override
        public Void visit(SetPipeOperator set, S context) {
            validateOptionalUpdateSets(set.getUpdateSets());
            return null;
        }

        @Override
        public Void visit(TableSamplePipeOperator tableSample, S context) {
            return null;
        }

        @Override
        public Void visit(SetOperationPipeOperator union, S context) {
            for (ParenthesedSelect select : union.getSelects()) {
                select.accept((SelectVisitor<Void>) SelectValidator.this, context);
            }
            return null;
        }

        @Override
        public Void visit(UnPivotPipeOperator unPivot, S context) {
            validateSelectItems(unPivot.getPivotColumns(), context);
            return null;
        }

        @Override
        public Void visit(WherePipeOperator where, S context) {
            validateOptionalExpression(where.getExpression());
            return null;
        }

        @Override
        public Void visit(WindowPipeOperator window, S context) {
            return visit((SelectPipeOperator) window, context);
        }

        private void validateSelectItems(List<SelectItem<?>> selectItems, S context) {
            if (isNotEmpty(selectItems)) {
                selectItems.forEach(item -> item.accept(SelectValidator.this, context));
            }
        }
    }

    @Override
    public void validate(SelectItem<?> statement) {
        statement.accept(this, null);
    }

    public void visit(PlainSelect plainSelect) {
        visit(plainSelect, null);
    }

    public void visit(PivotQuery pivotQuery) {
        visit(pivotQuery, null);
    }

    @Override
    public void visit(UnPivotQuery unPivotQuery) {
        visit(unPivotQuery, null);
    }

    public void visit(SelectItem<?> selectExpressionItem) {
        visit(selectExpressionItem, null);
    }

    public void visit(ParenthesedSelect selectBody) {
        visit(selectBody, null);
    }

    public void visit(Table table) {
        visit(table, null);
    }

    public void visit(Pivot pivot) {
        visit(pivot, null);
    }

    public void visit(UnPivot unpivot) {
        visit(unpivot, null);
    }

    public void visit(PivotXml pivot) {
        visit(pivot, null);
    }

    public void visit(SetOperationList setOperation) {
        visit(setOperation, null);
    }

    public void visit(WithItem<?> withItem) {
        visit(withItem, null);
    }

    public void visit(LateralSubSelect lateralSubSelect) {
        visit(lateralSubSelect, null);
    }

    public void visit(TableStatement tableStatement) {
        visit(tableStatement, null);
    }

    public void visit(TableFunction tableFunction) {
        visit(tableFunction, null);
    }

    public void visit(ParenthesedFromItem parenthesis) {
        visit(parenthesis, null);
    }

    public void visit(Values values) {
        visit(values, null);
    }

    public void visit(Import imprt) {
        visit(imprt, null);
    }



}

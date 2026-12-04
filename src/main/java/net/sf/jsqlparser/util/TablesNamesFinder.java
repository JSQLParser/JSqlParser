/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.*;
import net.sf.jsqlparser.expression.AliasedExpression;
import net.sf.jsqlparser.expression.RowPatternFunction;
import net.sf.jsqlparser.expression.operators.arithmetic.Addition;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseAnd;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseLeftShift;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseOr;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseRightShift;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseXor;
import net.sf.jsqlparser.expression.operators.arithmetic.Concat;
import net.sf.jsqlparser.expression.operators.arithmetic.Division;
import net.sf.jsqlparser.expression.operators.arithmetic.Exponentiation;
import net.sf.jsqlparser.expression.operators.arithmetic.IntegerDivision;
import net.sf.jsqlparser.expression.operators.arithmetic.Modulo;
import net.sf.jsqlparser.expression.operators.arithmetic.Multiplication;
import net.sf.jsqlparser.expression.operators.arithmetic.Subtraction;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.conditional.XorExpression;
import net.sf.jsqlparser.expression.operators.relational.Between;
import net.sf.jsqlparser.expression.operators.relational.ContainedBy;
import net.sf.jsqlparser.expression.operators.relational.Contains;
import net.sf.jsqlparser.expression.operators.relational.CosineSimilarity;
import net.sf.jsqlparser.expression.operators.relational.DoubleAnd;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.ExcludesExpression;
import net.sf.jsqlparser.expression.operators.relational.ExistsExpression;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.expression.operators.relational.FullTextSearch;
import net.sf.jsqlparser.expression.operators.relational.GeometryDistance;
import net.sf.jsqlparser.expression.operators.relational.GreaterThan;
import net.sf.jsqlparser.expression.operators.relational.GreaterThanEquals;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.expression.operators.relational.IncludesExpression;
import net.sf.jsqlparser.expression.operators.relational.Intersects;
import net.sf.jsqlparser.expression.operators.relational.IsBooleanExpression;
import net.sf.jsqlparser.expression.operators.relational.IsDistinctExpression;
import net.sf.jsqlparser.expression.operators.relational.IsJsonExpression;
import net.sf.jsqlparser.expression.operators.relational.IsNormalizedExpression;
import net.sf.jsqlparser.expression.operators.relational.IsNullExpression;
import net.sf.jsqlparser.expression.operators.relational.IsUnknownExpression;
import net.sf.jsqlparser.expression.operators.relational.JsonOperator;
import net.sf.jsqlparser.expression.operators.relational.LikeExpression;
import net.sf.jsqlparser.expression.operators.relational.Matches;
import net.sf.jsqlparser.expression.operators.relational.MemberOfExpression;
import net.sf.jsqlparser.expression.operators.relational.MinorThan;
import net.sf.jsqlparser.expression.operators.relational.MinorThanEquals;
import net.sf.jsqlparser.expression.operators.relational.NotEqualsTo;
import net.sf.jsqlparser.expression.operators.relational.Plus;
import net.sf.jsqlparser.expression.operators.relational.PriorTo;
import net.sf.jsqlparser.expression.operators.relational.RegExpMatchOperator;
import net.sf.jsqlparser.expression.operators.relational.SimilarToExpression;
import net.sf.jsqlparser.expression.operators.relational.TSQLLeftJoin;
import net.sf.jsqlparser.expression.operators.relational.TSQLRightJoin;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.AssertStatement;
import net.sf.jsqlparser.statement.AttachStatement;
import net.sf.jsqlparser.statement.Block;
import net.sf.jsqlparser.statement.Commit;
import net.sf.jsqlparser.statement.ConnectStatement;
import net.sf.jsqlparser.statement.CopyStatement;
import net.sf.jsqlparser.statement.CreateFunctionalStatement;
import net.sf.jsqlparser.statement.DeallocateStatement;
import net.sf.jsqlparser.statement.DeclareStatement;
import net.sf.jsqlparser.statement.DescribeStatement;
import net.sf.jsqlparser.statement.DiscardStatement;
import net.sf.jsqlparser.statement.DetachStatement;
import net.sf.jsqlparser.statement.DisconnectStatement;
import net.sf.jsqlparser.statement.DoStatement;
import net.sf.jsqlparser.statement.ExplainStatement;
import net.sf.jsqlparser.statement.ExtensionStatement;
import net.sf.jsqlparser.statement.IfElseStatement;
import net.sf.jsqlparser.statement.OutputClause;
import net.sf.jsqlparser.statement.PragmaStatement;
import net.sf.jsqlparser.statement.PrepareStatement;
import net.sf.jsqlparser.statement.PluginStatement;
import net.sf.jsqlparser.statement.PrepareTransactionStatement;
import net.sf.jsqlparser.statement.PurgeObjectType;
import net.sf.jsqlparser.statement.PurgeStatement;
import net.sf.jsqlparser.statement.ReleaseSavepointStatement;
import net.sf.jsqlparser.statement.ResetStatement;
import net.sf.jsqlparser.statement.ReturningClause;
import net.sf.jsqlparser.statement.RollbackStatement;
import net.sf.jsqlparser.statement.SavepointStatement;
import net.sf.jsqlparser.statement.SessionStatement;
import net.sf.jsqlparser.statement.SetIdentityInsertStatement;
import net.sf.jsqlparser.statement.SetConstraintsStatement;
import net.sf.jsqlparser.statement.SetStatement;
import net.sf.jsqlparser.statement.SetDefaultRoleStatement;
import net.sf.jsqlparser.statement.SetPasswordStatement;
import net.sf.jsqlparser.statement.SetRoleStatement;
import net.sf.jsqlparser.statement.SetTransactionStatement;
import net.sf.jsqlparser.statement.ShowColumnsStatement;
import net.sf.jsqlparser.statement.ShowStatement;
import net.sf.jsqlparser.statement.StartTransaction;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.StatementVisitor;
import net.sf.jsqlparser.statement.TableMaintenanceStatement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.UnsupportedStatement;
import net.sf.jsqlparser.statement.UseStatement;
import net.sf.jsqlparser.statement.XaStatement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterCollation;
import net.sf.jsqlparser.statement.alter.AlterRoutine;
import net.sf.jsqlparser.statement.alter.AlterTrigger;
import net.sf.jsqlparser.statement.alter.AlterDomain;
import net.sf.jsqlparser.statement.alter.AlterExtension;
import net.sf.jsqlparser.statement.alter.AlterForeignDataWrapper;
import net.sf.jsqlparser.statement.alter.AlterPolicy;
import net.sf.jsqlparser.statement.alter.AlterPublication;
import net.sf.jsqlparser.statement.alter.AlterRelation;
import net.sf.jsqlparser.statement.create.operator.CreateOperator;
import net.sf.jsqlparser.statement.create.operator.CreateOperatorClass;
import net.sf.jsqlparser.statement.create.operator.CreateOperatorFamily;
import net.sf.jsqlparser.statement.create.aggregate.CreateAggregate;
import net.sf.jsqlparser.statement.alter.AlterOperator;
import net.sf.jsqlparser.statement.alter.AlterOperatorClass;
import net.sf.jsqlparser.statement.alter.AlterOperatorFamily;
import net.sf.jsqlparser.statement.alter.AlterAggregate;
import net.sf.jsqlparser.statement.alter.AlterRule;
import net.sf.jsqlparser.statement.create.cast.CreateCast;
import net.sf.jsqlparser.statement.create.transform.CreateTransform;
import net.sf.jsqlparser.statement.create.conversion.CreateConversion;
import net.sf.jsqlparser.statement.create.language.CreateLanguage;
import net.sf.jsqlparser.statement.alter.AlterLanguage;
import net.sf.jsqlparser.statement.alter.AlterLargeObject;
import net.sf.jsqlparser.statement.create.textsearch.CreateTextSearchDictionary;
import net.sf.jsqlparser.statement.alter.AlterTextSearchDictionary;
import net.sf.jsqlparser.statement.create.textsearch.CreateTextSearchParser;
import net.sf.jsqlparser.statement.alter.AlterTextSearchParser;
import net.sf.jsqlparser.statement.create.textsearch.CreateTextSearchTemplate;
import net.sf.jsqlparser.statement.alter.AlterTextSearchTemplate;
import net.sf.jsqlparser.statement.alter.AlterConversion;
import net.sf.jsqlparser.statement.alter.AlterServer;
import net.sf.jsqlparser.statement.alter.AlterSession;
import net.sf.jsqlparser.statement.alter.AlterStatistics;
import net.sf.jsqlparser.statement.alter.AlterSubscription;
import net.sf.jsqlparser.statement.alter.AlterEventTrigger;
import net.sf.jsqlparser.statement.alter.AlterInstance;
import net.sf.jsqlparser.statement.alter.AlterSystemStatement;
import net.sf.jsqlparser.statement.alter.AlterTablespace;
import net.sf.jsqlparser.statement.alter.AlterTablespaceMove;
import net.sf.jsqlparser.statement.alter.AlterTextSearchConfiguration;
import net.sf.jsqlparser.statement.alter.AlterType;
import net.sf.jsqlparser.statement.alter.AlterUserMapping;
import net.sf.jsqlparser.statement.alter.RenameTableStatement;
import net.sf.jsqlparser.statement.alter.AlterUser;
import net.sf.jsqlparser.statement.alter.RenameUser;
import net.sf.jsqlparser.statement.alter.database.AlterDatabase;
import net.sf.jsqlparser.statement.alter.schema.AlterSchema;
import net.sf.jsqlparser.statement.alter.sequence.AlterSequence;
import net.sf.jsqlparser.statement.analyze.Analyze;
import net.sf.jsqlparser.statement.comment.Comment;
import net.sf.jsqlparser.statement.create.accessmethod.CreateAccessMethod;
import net.sf.jsqlparser.statement.create.collation.CreateCollation;
import net.sf.jsqlparser.statement.create.database.CreateDatabase;
import net.sf.jsqlparser.statement.create.domain.CreateDomain;
import net.sf.jsqlparser.statement.create.event.AlterEvent;
import net.sf.jsqlparser.statement.create.event.CreateEvent;
import net.sf.jsqlparser.statement.create.extension.CreateExtension;
import net.sf.jsqlparser.statement.create.extension.CreateExtensionRepository;
import net.sf.jsqlparser.statement.create.fdw.CreateForeignDataWrapper;
import net.sf.jsqlparser.statement.create.function.CreateFunction;
import net.sf.jsqlparser.statement.create.index.CreateIndex;
import net.sf.jsqlparser.statement.create.macro.CreateMacro;
import net.sf.jsqlparser.statement.create.policy.CreatePolicy;
import net.sf.jsqlparser.statement.create.publication.CreatePublication;
import net.sf.jsqlparser.statement.create.rule.CreateRule;
import net.sf.jsqlparser.statement.create.schema.CreateSchema;
import net.sf.jsqlparser.statement.create.sequence.CreateSequence;
import net.sf.jsqlparser.statement.create.server.CreateServer;
import net.sf.jsqlparser.statement.create.statistics.CreateStatistics;
import net.sf.jsqlparser.statement.create.subscription.CreateSubscription;
import net.sf.jsqlparser.statement.create.synonym.CreateSynonym;
import net.sf.jsqlparser.statement.create.table.CreateTable;
import net.sf.jsqlparser.statement.create.spatial.CreateSpatialReferenceSystem;
import net.sf.jsqlparser.statement.create.tablespace.CreateTablespace;
import net.sf.jsqlparser.statement.create.textsearch.CreateTextSearchConfiguration;
import net.sf.jsqlparser.statement.create.trigger.CreateEventTrigger;
import net.sf.jsqlparser.statement.create.trigger.CreateTrigger;
import net.sf.jsqlparser.statement.create.type.CreateType;
import net.sf.jsqlparser.statement.create.user.CreateUser;
import net.sf.jsqlparser.statement.create.usermapping.CreateUserMapping;
import net.sf.jsqlparser.statement.create.view.AlterView;
import net.sf.jsqlparser.statement.create.view.CreateView;
import net.sf.jsqlparser.statement.cursor.CloseCursorStatement;
import net.sf.jsqlparser.statement.cursor.DeclareCursorStatement;
import net.sf.jsqlparser.statement.cursor.FetchCursorStatement;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.delete.ParenthesedDelete;
import net.sf.jsqlparser.statement.drop.Drop;
import net.sf.jsqlparser.statement.drop.DropPolicy;
import net.sf.jsqlparser.statement.drop.DropUserMapping;
import net.sf.jsqlparser.statement.execute.Execute;
import net.sf.jsqlparser.statement.execute.ExecuteArgument;
import net.sf.jsqlparser.statement.export.Export;
import net.sf.jsqlparser.statement.foreign.ImportForeignSchema;
import net.sf.jsqlparser.statement.export.ExportDataStatement;
import net.sf.jsqlparser.statement.grant.AlterDefaultPrivileges;
import net.sf.jsqlparser.statement.grant.Grant;
import net.sf.jsqlparser.statement.grant.Revoke;
import net.sf.jsqlparser.statement.imprt.Import;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.insert.InsertBulk;
import net.sf.jsqlparser.statement.insert.InsertConflictAction;
import net.sf.jsqlparser.statement.insert.InsertDuplicateAction;
import net.sf.jsqlparser.statement.insert.OracleMultiInsertBranch;
import net.sf.jsqlparser.statement.insert.OracleMultiInsertClause;
import net.sf.jsqlparser.statement.insert.ParenthesedInsert;
import net.sf.jsqlparser.statement.load.LoadDataStatement;
import net.sf.jsqlparser.statement.load.MySqlLoadDataStatement;
import net.sf.jsqlparser.statement.admin.FlushStatement;
import net.sf.jsqlparser.statement.admin.KillStatement;
import net.sf.jsqlparser.statement.handler.HandlerStatement;
import net.sf.jsqlparser.statement.lock.BackupLockStatement;
import net.sf.jsqlparser.statement.lock.LockStatement;
import net.sf.jsqlparser.statement.lock.UnlockStatement;
import net.sf.jsqlparser.statement.replication.ChangeReplicationFilterStatement;
import net.sf.jsqlparser.statement.replication.ChangeReplicationSourceStatement;
import net.sf.jsqlparser.statement.replication.ReplicationFilter;
import net.sf.jsqlparser.statement.replication.ResetReplicationStatement;
import net.sf.jsqlparser.statement.replication.StartReplicaStatement;
import net.sf.jsqlparser.statement.replication.StopReplicaStatement;
import net.sf.jsqlparser.statement.maintenance.CheckpointStatement;
import net.sf.jsqlparser.statement.maintenance.ClusterStatement;
import net.sf.jsqlparser.statement.maintenance.VacuumStatement;
import net.sf.jsqlparser.statement.merge.Merge;
import net.sf.jsqlparser.statement.merge.MergeDelete;
import net.sf.jsqlparser.statement.merge.MergeDoNothing;
import net.sf.jsqlparser.statement.merge.MergeInsert;
import net.sf.jsqlparser.statement.merge.MergeOperation;
import net.sf.jsqlparser.statement.merge.MergeOperationVisitor;
import net.sf.jsqlparser.statement.merge.MergeUpdate;
import net.sf.jsqlparser.statement.notify.ListenStatement;
import net.sf.jsqlparser.statement.notify.NotifyStatement;
import net.sf.jsqlparser.statement.oracle.OracleAssignment;
import net.sf.jsqlparser.statement.oracle.OracleBlock;
import net.sf.jsqlparser.statement.oracle.OracleNullStatement;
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
import net.sf.jsqlparser.statement.refresh.RefreshMaterializedViewStatement;
import net.sf.jsqlparser.statement.reindex.Reindex;
import net.sf.jsqlparser.statement.resourcegroup.AlterResourceGroup;
import net.sf.jsqlparser.statement.resourcegroup.CreateResourceGroup;
import net.sf.jsqlparser.statement.resourcegroup.SetResourceGroup;
import net.sf.jsqlparser.statement.securitylabel.SecurityLabel;
import net.sf.jsqlparser.statement.role.AlterRole;
import net.sf.jsqlparser.statement.role.CreateRole;
import net.sf.jsqlparser.statement.role.ReassignOwned;
import net.sf.jsqlparser.statement.select.AllColumns;
import net.sf.jsqlparser.statement.select.AllTableColumns;
import net.sf.jsqlparser.statement.select.FromItem;
import net.sf.jsqlparser.statement.select.FromItemVisitor;
import net.sf.jsqlparser.statement.select.FunctionAllColumns;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.LateralSubSelect;
import net.sf.jsqlparser.statement.select.LateralView;
import net.sf.jsqlparser.statement.select.Limit;
import net.sf.jsqlparser.statement.select.MatchRecognize;
import net.sf.jsqlparser.statement.select.OrderByElement;
import net.sf.jsqlparser.statement.select.ParenthesedFromItem;
import net.sf.jsqlparser.statement.select.ParenthesedSelect;
import net.sf.jsqlparser.statement.select.Pivot;
import net.sf.jsqlparser.statement.select.PivotQuery;
import net.sf.jsqlparser.statement.select.PivotVisitor;
import net.sf.jsqlparser.statement.select.PivotXml;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.SelectItemVisitor;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.TableFunction;
import net.sf.jsqlparser.statement.select.TableStatement;
import net.sf.jsqlparser.statement.select.UnPivot;
import net.sf.jsqlparser.statement.select.UnPivotQuery;
import net.sf.jsqlparser.statement.select.Values;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.statement.show.MySqlShowStatement;
import net.sf.jsqlparser.statement.show.ShowCreateStatement;
import net.sf.jsqlparser.statement.show.ShowIndexStatement;
import net.sf.jsqlparser.statement.show.ShowTableStatusStatement;
import net.sf.jsqlparser.statement.show.ShowTablesStatement;
import net.sf.jsqlparser.statement.truncate.Truncate;
import net.sf.jsqlparser.statement.update.ParenthesedUpdate;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.statement.update.UpdateSet;
import net.sf.jsqlparser.statement.upsert.Upsert;


/**
 * Find all used tables within an select statement.
 *
 * <p>
 * Override extractTableName method to modify the extracted table names (e.g. without schema).
 */
@SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.UncommentedEmptyMethodBody"})
public class TablesNamesFinder<Void>
        implements SelectVisitor<Void>, FromItemVisitor<Void>, ExpressionVisitor<Void>,
        SelectItemVisitor<Void>, StatementVisitor<Void>, MergeOperationVisitor<Void>,
        PipeOperatorVisitor<Void, Void>, PivotVisitor<Void> {

    private Set<String> tables;
    private boolean allowColumnProcessing = false;
    private Set<String> rowPatternVariables = java.util.Collections.emptySet();

    private Set<String> otherItemNames;
    // the WITH items a table reference resolves to at the current position, counted because a
    // nested WITH may repeat a name of an enclosing one
    private Map<String, Integer> withItemsInScope;

    public static Set<String> findTables(String sqlStr) throws JSQLParserException {
        TablesNamesFinder<?> tablesNamesFinder = new TablesNamesFinder<>();
        return tablesNamesFinder.getTables(CCJSqlParserUtil.parse(sqlStr));
    }

    public static Set<String> findTablesOrOtherSources(String sqlStr) throws JSQLParserException {
        TablesNamesFinder<?> tablesNamesFinder = new TablesNamesFinder<>();
        return tablesNamesFinder.getTablesOrOtherSources(CCJSqlParserUtil.parse(sqlStr));
    }

    public static Set<String> findTablesInExpression(String exprStr) throws JSQLParserException {
        TablesNamesFinder<?> tablesNamesFinder = new TablesNamesFinder<>();
        return tablesNamesFinder.getTables(CCJSqlParserUtil.parseExpression(exprStr));
    }

    private static <T> void throwUnsupported(T type) {
        throw new UnsupportedOperationException(String.format(
                "Finding tables from %s is not supported", type.getClass().getSimpleName()));
    }

    @Deprecated
    public List<String> getTableList(Statement statement) {
        return new ArrayList<String>(getTables(statement));
    }

    public Set<String> getTables(Statement statement) {
        init(false);
        statement.accept(this, null);

        return tables;
    }

    public Set<String> getTablesOrOtherSources(Statement statement) {
        init(false);
        statement.accept(this, null);

        HashSet<String> tablesOrOtherSources = new HashSet<>(tables);
        tablesOrOtherSources.addAll(otherItemNames);

        return tablesOrOtherSources;
    }

    @Override
    public <S> Void visit(Select select, S context) {
        visitWithItems(select.getWithItemsList(), context);
        select.accept((SelectVisitor<?>) this, context);
        leaveWithItems(select.getWithItemsList());
        return null;
    }

    @Override
    public void visit(Select select) {
        StatementVisitor.super.visit(select);
    }

    @Override
    public <S> Void visit(TranscodingFunction transcodingFunction, S context) {
        transcodingFunction.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(TrimFunction trimFunction, S context) {
        if (trimFunction.getExpression() != null) {
            trimFunction.getExpression().accept(this, context);
        }
        if (trimFunction.getFromExpression() != null) {
            trimFunction.getFromExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(RangeExpression rangeExpression, S context) {
        for (Expression bound : new Expression[] {rangeExpression.getStartExpression(),
                rangeExpression.getEndExpression(), rangeExpression.getStepExpression()}) {
            if (bound != null) {
                bound.accept(this, context);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(TernaryExpression ternaryExpression, S context) {
        ternaryExpression.getCondition().accept(this, context);
        ternaryExpression.getThenExpression().accept(this, context);
        ternaryExpression.getElseExpression().accept(this, context);
        return null;
    }

    /**
     * Main entry for this Tool class. A list of found tables is returned.
     */
    @Deprecated
    public List<String> getTableList(Expression expr) {
        return new ArrayList<String>(getTables(expr));
    }

    public Set<String> getTables(Expression expr) {
        init(true);
        expr.accept(this, null);
        return tables;
    }

    /**
     * Visits the WITH items of a query and brings their names into scope, which the caller ends
     * with {@link #leaveWithItems(List)} after the query. An item only sees the items before it, so
     * a reference to its own or a later name is a table, unless RECURSIVE makes all of them visible
     * to each other. The parser sets RECURSIVE on the first item, but it covers the list.
     */
    @Override
    public <S> Void visitWithItems(List<WithItem<?>> withItemsList, S context) {
        if (withItemsList != null) {
            boolean recursive = withItemsList.stream().anyMatch(WithItem::isRecursive);
            if (recursive) {
                withItemsList.forEach(this::enterWithItem);
            }
            for (WithItem<?> withItem : withItemsList) {
                withItem.accept((SelectVisitor<?>) this, context);
                if (!recursive) {
                    enterWithItem(withItem);
                }
            }
        }
        return null;
    }

    private void enterWithItem(WithItem<?> withItem) {
        if (withItem.getAlias() != null) {
            withItemsInScope.merge(withItem.getAlias().getName(), 1, Integer::sum);
        }
    }

    private void leaveWithItems(List<WithItem<?>> withItemsList) {
        if (withItemsList != null) {
            for (WithItem<?> withItem : withItemsList) {
                if (withItem.getAlias() != null) {
                    withItemsInScope.computeIfPresent(withItem.getAlias().getName(),
                            (name, count) -> count > 1 ? count - 1 : null);
                }
            }
        }
    }

    /**
     * The target of a DML statement is a table even if a WITH item in scope has the same name.
     */
    private <S> void visitTargetTable(Table table, S context) {
        Map<String, Integer> scope = withItemsInScope;
        withItemsInScope = new HashMap<>();
        visit(table, context);
        withItemsInScope = scope;
    }

    /**
     * The tables listed between DELETE and FROM (T-SQL {@code DELETE t FROM t JOIN u ...}, MySQL
     * {@code DELETE t1, t2 FROM t1 JOIN t2 ...}) are the ones rows are deleted from. An entry
     * naming the alias of a FROM item stands for that item, which is visited with the FROM clause.
     */
    private <S> void visitDeleteTargets(Delete delete, S context) {
        if (delete.getTables() != null) {
            for (Table target : delete.getTables()) {
                if (!isAliasInDelete(delete, target.getFullyQualifiedName())) {
                    visitTargetTable(target, context);
                }
            }
        }
    }

    private static boolean isAliasInDelete(Delete delete, String name) {
        boolean found = hasAlias(delete.getTable(), name) || hasAlias(delete.getJoins(), name)
                || hasAlias(delete.getUsingJoins(), name);
        if (!found && delete.getUsingFromItemList() != null) {
            for (FromItem usingFromItem : delete.getUsingFromItemList()) {
                found |= hasAlias(usingFromItem, name);
            }
        }
        return found;
    }

    private static boolean hasAlias(List<Join> joins, String name) {
        boolean found = false;
        if (joins != null) {
            for (Join join : joins) {
                found |= hasAlias(join.getRightItem(), name);
            }
        }
        return found;
    }

    private static boolean hasAlias(FromItem fromItem, String name) {
        return fromItem != null && fromItem.getAlias() != null
                && name.equalsIgnoreCase(fromItem.getAlias().getName());
    }

    @Override
    public <S> Void visit(WithItem<?> withItem, S context) {
        if (withItem.getAlias() != null) {
            otherItemNames.add(withItem.getAlias().getName());
        }
        if (withItem.getCycleClause() != null) {
            withItem.getCycleClause().accept(this, context);
        }
        // dispatch any ParenthesedStatement payload (Select, Delete, Update, Insert)
        withItem.accept((StatementVisitor<?>) this, context);
        // an expression alias (WITH expr AS name) may read tables on its own
        if (withItem.getExpression() != null) {
            withItem.getExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(WithItem<?> withItem) {
        SelectVisitor.super.visit(withItem);
    }

    @Override
    public <S> Void visit(ParenthesedSelect select, S context) {
        if (select.getAlias() != null) {
            otherItemNames.add(select.getAlias().getName());
        }
        visitWithItems(select.getWithItemsList(), context);
        select.getSelect().accept((SelectVisitor<?>) this, context);
        visitOrderBy(select.getOrderByElements(), context);
        if (select.getPivot() != null) {
            select.getPivot().accept(this, context);
        }
        if (select.getUnPivot() != null) {
            select.getUnPivot().accept(this, context);
        }
        visitLimit(select.getLimit(), context);
        if (select.getOffset() != null) {
            select.getOffset().getOffset().accept(this, context);
        }
        if (select.getFetch() != null) {
            select.getFetch().getExpression().accept(this, context);
        }
        leaveWithItems(select.getWithItemsList());
        return null;
    }

    @Override
    public void visit(ParenthesedSelect parenthesedSelect) {
        SelectVisitor.super.visit(parenthesedSelect);
    }

    @Override
    public <S> Void visit(PlainSelect plainSelect, S context) {
        Set<String> previous = rowPatternVariables;
        try {
            rowPatternVariables = java.util.Collections.emptySet();
            return visitPlainSelectBody(plainSelect, context);
        } finally {
            rowPatternVariables = previous;
        }
    }

    private <S> Void visitPlainSelectBody(PlainSelect plainSelect, S context) {
        visitWithItems(plainSelect.getWithItemsList(), context);
        if (plainSelect.getDistinct() != null) {
            visitSelectItems(plainSelect.getDistinct().getOnSelectItems(), context);
        }
        if (plainSelect.getTop() != null) {
            visitExpression(plainSelect.getTop().getExpression(), context);
        }
        visitTables(plainSelect.getIntoTables(), context);

        visitSelectItems(plainSelect.getSelectItems(), context);
        visitFromItem(plainSelect.getFromItem(), context);

        if (plainSelect.getLateralViews() != null) {
            for (LateralView lateralView : plainSelect.getLateralViews()) {
                lateralView.getGeneratorFunction().accept(this, context);
            }
        }

        visitJoins(plainSelect.getJoins(), context);
        visitExpression(plainSelect.getPreWhere(), context);
        visitExpression(plainSelect.getWhere(), context);

        visitPreferringClause(plainSelect.getPreferringClause(), context);
        visit(plainSelect.getGroupBy(), context);

        visitExpression(plainSelect.getHaving(), context);

        visitExpression(plainSelect.getQualify(), context);

        visitExpression(plainSelect.getOracleHierarchical(), context);

        if (plainSelect.getWindowDefinitions() != null) {
            for (WindowDefinition windowDefinition : plainSelect.getWindowDefinitions()) {
                visitExpressions(windowDefinition.getPartitionExpressionList(), context);
                visitOrderBy(windowDefinition.getOrderByElements(), context);
            }
        }

        if (plainSelect.getPivot() != null) {
            plainSelect.getPivot().accept(this, context);
        }
        if (plainSelect.getUnPivot() != null) {
            plainSelect.getUnPivot().accept(this, context);
        }

        visitOrderBy(plainSelect.getOrderByElements(), context);
        visitLimit(plainSelect.getLimit(), context);
        visitLimit(plainSelect.getLimitBy(), context);
        visitSelectPagination(plainSelect, context);
        visitUpdateSets(plainSelect.getSettings(), context);
        visitFromItem(plainSelect.getIntoTempTable(), context);
        leaveWithItems(plainSelect.getWithItemsList());
        return null;
    }

    @Override
    public <S> Void visit(PivotQuery pivotQuery, S context) {
        visitWithItems(pivotQuery.getWithItemsList(), context);
        visitFromItem(pivotQuery.getFromItem(), context);
        visitExpressions(pivotQuery.getOnExpressions(), context);
        visitSelectItems(pivotQuery.getUsingItems(), context);
        visitExpressions(pivotQuery.getGroupByExpressions(), context);
        visitOrderBy(pivotQuery.getOrderByElements(), context);
        visitLimit(pivotQuery.getLimit(), context);

        visitSelectPagination(pivotQuery, context);
        leaveWithItems(pivotQuery.getWithItemsList());
        return null;
    }

    @Override
    public <S> Void visit(UnPivotQuery unPivotQuery, S context) {
        visitWithItems(unPivotQuery.getWithItemsList(), context);
        visitFromItem(unPivotQuery.getFromItem(), context);
        visitExpressions(unPivotQuery.getOnExpressions(), context);
        visitExpressions(unPivotQuery.getValueColumns(), context);
        leaveWithItems(unPivotQuery.getWithItemsList());
        return null;
    }

    @Override
    public void visit(UnPivotQuery unPivotQuery) {
        SelectVisitor.super.visit(unPivotQuery);
    }

    private <S> void visitSelectItems(List<? extends SelectItem<?>> selectItems, S context) {
        if (selectItems != null) {
            for (SelectItem<?> item : selectItems) {
                item.accept(this, context);
            }
        }
    }

    private <S> void visitSelectPagination(Select select, S context) {
        if (select.getOffset() != null) {
            select.getOffset().getOffset().accept(this, context);
        }
        if (select.getFetch() != null && select.getFetch().getExpression() != null) {
            select.getFetch().getExpression().accept(this, context);
        }
    }

    @Override
    public void visit(PlainSelect plainSelect) {
        SelectVisitor.super.visit(plainSelect);
    }

    @Override
    public void visit(PivotQuery pivotQuery) {
        SelectVisitor.super.visit(pivotQuery);
    }

    /**
     * Override to adapt the tableName generation (e.g. with / without schema).
     *
     * @param table
     * @return
     */
    protected String extractTableName(Table table) {
        return table.getFullyQualifiedName();
    }

    @Override
    public <S> Void visit(RowPatternFunction function, S context) {
        return function.getFunction().accept(this, context);
    }

    @Override
    public <S> Void visit(MatchRecognize matchRecognize, S context) {
        matchRecognize.getInput().accept(this, context);
        if (matchRecognize.getPivot() != null) {
            matchRecognize.getPivot().accept(this, context);
        }
        if (matchRecognize.getUnPivot() != null) {
            matchRecognize.getUnPivot().accept(this, context);
        }
        matchRecognize.getPartitionBy().forEach(expression -> expression.accept(this, context));
        matchRecognize.getOrderByElements()
                .forEach(order -> order.getExpression().accept(this, context));
        Set<String> previous = rowPatternVariables;
        try {
            rowPatternVariables = matchRecognize.getPatternVariableNames();
            matchRecognize.forEachPatternExpression(expression -> expression.accept(this, context));
        } finally {
            rowPatternVariables = previous;
        }
        return null;
    }

    @Override
    public <S> Void visit(Table table, S context) {
        String tableWholeName = extractTableName(table);
        if (table.isTableVariable()) {
            otherItemNames.add(tableWholeName);
        } else if (!withItemsInScope.containsKey(table.getFullyQualifiedName())) {
            tables.add(tableWholeName);
        }
        if (table.getPivot() != null) {
            table.getPivot().accept(this, context);
        }
        if (table.getUnPivot() != null) {
            table.getUnPivot().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(Table tableName) {
        this.visit(tableName, null);
    }

    @Override
    public <S> Void visit(Addition addition, S context) {
        visitBinaryExpression(addition);
        return null;
    }

    @Override
    public <S> Void visit(AndExpression andExpression, S context) {
        visitBinaryExpression(andExpression);
        return null;
    }

    @Override
    public <S> Void visit(Between between, S context) {
        between.getLeftExpression().accept(this, context);
        between.getBetweenExpressionStart().accept(this, context);
        between.getBetweenExpressionEnd().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(OverlapsCondition overlapsCondition, S context) {
        overlapsCondition.getLeft().accept(this, context);
        overlapsCondition.getRight().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(Column tableColumn, S context) {
        if (allowColumnProcessing && tableColumn.getTable() != null
                && tableColumn.getTable().getName() != null
                && !otherItemNames.contains(extractTableName(tableColumn.getTable()))
                && !rowPatternVariables.contains(
                        MatchRecognize.normalizeVariableName(tableColumn.getTable().getName()))) {
            visit(tableColumn.getTable(), context);
        }
        if (tableColumn.getArrayConstructor() != null) {
            tableColumn.getArrayConstructor().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(Division division, S context) {
        visitBinaryExpression(division);
        return null;
    }

    @Override
    public <S> Void visit(IntegerDivision division, S context) {
        visitBinaryExpression(division);
        return null;
    }

    @Override
    public <S> Void visit(Exponentiation exponentiation, S context) {
        visitBinaryExpression(exponentiation);
        return null;
    }

    @Override
    public <S> Void visit(DoubleValue doubleValue, S context) {

        return null;
    }

    @Override
    public <S> Void visit(EqualsTo equalsTo, S context) {
        visitBinaryExpression(equalsTo);
        return null;
    }

    @Override
    public <S> Void visit(Function function, S context) {
        ExpressionList<?> exprList = function.getParameters();
        if (exprList != null) {
            visit(exprList, context);
        }
        exprList = function.getChainedParameters();
        if (exprList != null) {
            visit(exprList, context);
        }
        exprList = function.getNamedParameters();
        if (exprList != null) {
            visit(exprList, context);
        }
        // an attribute column names a field of the result, only an attribute function is visited
        if (function.getAttribute() != function.getAttributeColumn()) {
            visitExpression((Expression) function.getAttribute(), context);
        }
        visitOrderBy(function.getOrderByElements(), context);
        visitAggregateModifiers(function.getKeep(), function.getHavingClause(),
                function.getKeywordArguments(), function.getLimit(), context);
        return null;
    }

    private <S> void visitAggregateModifiers(KeepExpression keep, Function.HavingClause having,
            List<Function.KeywordArgument> keywordArguments, Limit limit, S context) {
        visitExpression(keep, context);
        visitExpression(having, context);
        if (keywordArguments != null) {
            for (Function.KeywordArgument keywordArgument : keywordArguments) {
                visitExpression(keywordArgument.getExpression(), context);
            }
        }
        visitLimit(limit, context);
    }

    @Override
    public <S> Void visit(GreaterThan greaterThan, S context) {
        visitBinaryExpression(greaterThan);
        return null;
    }

    @Override
    public <S> Void visit(GreaterThanEquals greaterThanEquals, S context) {
        visitBinaryExpression(greaterThanEquals);
        return null;
    }

    @Override
    public <S> Void visit(InExpression inExpression, S context) {
        inExpression.getLeftExpression().accept(this, context);
        inExpression.getRightExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(IncludesExpression includesExpression, S context) {
        includesExpression.getLeftExpression().accept(this, context);
        includesExpression.getRightExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(ExcludesExpression excludesExpression, S context) {
        excludesExpression.getLeftExpression().accept(this, context);
        excludesExpression.getRightExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(FullTextSearch fullTextSearch, S context) {
        visitExpressions(fullTextSearch.getMatchColumns(), context);
        visitExpression(fullTextSearch.getAgainstValue(), context);
        return null;
    }

    @Override
    public <S> Void visit(SignedExpression signedExpression, S context) {
        signedExpression.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(IsNullExpression isNullExpression, S context) {
        isNullExpression.getLeftExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(IsBooleanExpression isBooleanExpression, S context) {
        isBooleanExpression.getLeftExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(IsJsonExpression expression, S context) {
        expression.getLeftExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(IsUnknownExpression isUnknownExpression, S context) {
        isUnknownExpression.getLeftExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(IsNormalizedExpression isNormalizedExpression, S context) {
        isNormalizedExpression.getLeftExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(JdbcParameter jdbcParameter, S context) {

        return null;
    }

    @Override
    public <S> Void visit(LikeExpression likeExpression, S context) {
        visitBinaryExpression(likeExpression);
        visitExpression(likeExpression.getEscape(), context);
        return null;
    }

    @Override
    public <S> Void visit(ExistsExpression existsExpression, S context) {
        existsExpression.getRightExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(MemberOfExpression memberOfExpression, S context) {
        memberOfExpression.getLeftExpression().accept(this, context);
        memberOfExpression.getRightExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(LongValue longValue, S context) {

        return null;
    }

    @Override
    public <S> Void visit(MinorThan minorThan, S context) {
        visitBinaryExpression(minorThan);
        return null;
    }

    @Override
    public <S> Void visit(MinorThanEquals minorThanEquals, S context) {
        visitBinaryExpression(minorThanEquals);
        return null;
    }

    @Override
    public <S> Void visit(Multiplication multiplication, S context) {
        visitBinaryExpression(multiplication);
        return null;
    }

    @Override
    public <S> Void visit(NotEqualsTo notEqualsTo, S context) {
        visitBinaryExpression(notEqualsTo);
        return null;
    }

    @Override
    public <S> Void visit(DoubleAnd doubleAnd, S context) {
        visitBinaryExpression(doubleAnd);
        return null;
    }

    @Override
    public <S> Void visit(Contains contains, S context) {
        visitBinaryExpression(contains);
        return null;
    }

    @Override
    public <S> Void visit(ContainedBy containedBy, S context) {
        visitBinaryExpression(containedBy);
        return null;
    }

    @Override
    public <S> Void visit(NullValue nullValue, S context) {

        return null;
    }

    @Override
    public <S> Void visit(OrExpression orExpression, S context) {
        visitBinaryExpression(orExpression);
        return null;
    }

    @Override
    public <S> Void visit(XorExpression xorExpression, S context) {
        visitBinaryExpression(xorExpression);
        return null;
    }

    @Override
    public <S> Void visit(StringValue stringValue, S context) {

        return null;
    }

    @Override
    public <S> Void visit(BooleanValue booleanValue, S context) {

        return null;
    }

    @Override
    public <S> Void visit(Subtraction subtraction, S context) {
        visitBinaryExpression(subtraction);
        return null;
    }

    @Override
    public <S> Void visit(NotExpression notExpr, S context) {
        notExpr.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(BitwiseRightShift expr, S context) {
        visitBinaryExpression(expr);
        return null;
    }

    @Override
    public <S> Void visit(BitwiseLeftShift expr, S context) {
        visitBinaryExpression(expr);
        return null;
    }

    public void visitBinaryExpression(BinaryExpression binaryExpression) {
        binaryExpression.getLeftExpression().accept(this, null);
        binaryExpression.getRightExpression().accept(this, null);
    }

    @Override
    public <S> Void visit(ExpressionList<?> expressionList, S context) {
        for (Expression expression : expressionList) {
            expression.accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(DateValue dateValue, S context) {

        return null;
    }

    @Override
    public <S> Void visit(TimestampValue timestampValue, S context) {

        return null;
    }

    @Override
    public <S> Void visit(TimeValue timeValue, S context) {

        return null;
    }

    /*
     * (non-Javadoc)
     *
     * @see net.sf.jsqlparser.expression.ExpressionVisitor#visit(net.sf.jsqlparser.expression.
     * CaseExpression)
     */
    @Override
    public <S> Void visit(CaseExpression caseExpression, S context) {
        if (caseExpression.getSwitchExpression() != null) {
            caseExpression.getSwitchExpression().accept(this, context);
        }
        if (caseExpression.getWhenClauses() != null) {
            for (WhenClause when : caseExpression.getWhenClauses()) {
                when.accept(this, context);
            }
        }
        if (caseExpression.getElseExpression() != null) {
            caseExpression.getElseExpression().accept(this, context);
        }
        return null;
    }

    /*
     * (non-Javadoc)
     *
     * @see
     * net.sf.jsqlparser.expression.ExpressionVisitor#visit(net.sf.jsqlparser.expression.WhenClause)
     */
    @Override
    public <S> Void visit(WhenClause whenClause, S context) {
        if (whenClause.getWhenExpression() != null) {
            whenClause.getWhenExpression().accept(this, context);
        }
        if (whenClause.getThenExpression() != null) {
            whenClause.getThenExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(AnyComparisonExpression anyComparisonExpression, S context) {
        anyComparisonExpression.getSelect().accept((ExpressionVisitor<?>) this, context);
        return null;
    }

    @Override
    public <S> Void visit(Concat concat, S context) {
        visitBinaryExpression(concat);
        return null;
    }

    @Override
    public <S> Void visit(Matches matches, S context) {
        visitBinaryExpression(matches);
        return null;
    }

    @Override
    public <S> Void visit(BitwiseAnd bitwiseAnd, S context) {
        visitBinaryExpression(bitwiseAnd);
        return null;
    }

    @Override
    public <S> Void visit(BitwiseOr bitwiseOr, S context) {
        visitBinaryExpression(bitwiseOr);
        return null;
    }

    @Override
    public <S> Void visit(BitwiseXor bitwiseXor, S context) {
        visitBinaryExpression(bitwiseXor);
        return null;
    }

    @Override
    public <S> Void visit(CastExpression cast, S context) {
        cast.getLeftExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(Modulo modulo, S context) {
        visitBinaryExpression(modulo);
        return null;
    }

    @Override
    public <S> Void visit(AnalyticExpression analytic, S context) {
        if (analytic.getExpression() != null) {
            analytic.getExpression().accept(this, context);
        }
        if (analytic.getDefaultValue() != null) {
            analytic.getDefaultValue().accept(this, context);
        }
        if (analytic.getOffset() != null) {
            analytic.getOffset().accept(this, context);
        }
        visitAggregateModifiers(analytic.getKeep(), analytic.getHavingClause(),
                analytic.getKeywordArguments(), analytic.getLimit(), context);
        if (analytic.getFilterExpression() != null) {
            analytic.getFilterExpression().accept(this, context);
        }
        if (analytic.getPartitionExpressionList() != null) {
            visit(analytic.getPartitionExpressionList(), context);
        }
        if (analytic.getFuncOrderBy() != null) {
            for (OrderByElement element : analytic.getFuncOrderBy()) {
                element.getExpression().accept(this, context);
            }
        }
        if (analytic.getOrderByElements() != null) {
            for (OrderByElement element : analytic.getOrderByElements()) {
                element.getExpression().accept(this, context);
            }
        }
        visitWindowElement(analytic.getWindowElement(), context);
        return null;
    }

    private <S> void visitWindowElement(WindowElement windowElement, S context) {
        if (windowElement != null) {
            if (windowElement.getRange() != null) {
                if (windowElement.getRange().getStart() != null) {
                    visitExpression(windowElement.getRange().getStart().getExpression(), context);
                }
                if (windowElement.getRange().getEnd() != null) {
                    visitExpression(windowElement.getRange().getEnd().getExpression(), context);
                }
            }
            if (windowElement.getOffset() != null) {
                visitExpression(windowElement.getOffset().getExpression(), context);
            }
        }
    }

    @Override
    public <S> Void visit(SetOperationList list, S context) {
        visitWithItems(list.getWithItemsList(), context);
        for (Select selectBody : list.getSelects()) {
            selectBody.accept((SelectVisitor<?>) this, context);
        }
        visitOrderBy(list.getOrderByElements(), context);
        visitLimit(list.getLimit(), context);
        if (list.getOffset() != null) {
            list.getOffset().getOffset().accept(this, context);
        }
        if (list.getFetch() != null) {
            list.getFetch().getExpression().accept(this, context);
        }
        leaveWithItems(list.getWithItemsList());
        return null;
    }

    @Override
    public void visit(SetOperationList setOpList) {
        SelectVisitor.super.visit(setOpList);
    }

    @Override
    public <S> Void visit(ExtractExpression eexpr, S context) {
        if (eexpr.getExpression() != null) {
            eexpr.getExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(LateralSubSelect lateralSubSelect, S context) {
        if (lateralSubSelect.getAlias() != null) {
            otherItemNames.add(lateralSubSelect.getAlias().getName());
        }
        lateralSubSelect.getSelect().accept((SelectVisitor<?>) this, context);
        return null;
    }

    @Override
    public void visit(LateralSubSelect lateralSubSelect) {
        SelectVisitor.super.visit(lateralSubSelect);
    }

    @Override
    public <S> Void visit(TableStatement tableStatement, S context) {
        visitWithItems(tableStatement.getWithItemsList(), context);
        tableStatement.getTable().accept(this, null);
        leaveWithItems(tableStatement.getWithItemsList());
        return null;
    }

    @Override
    public void visit(TableStatement tableStatement) {
        SelectVisitor.super.visit(tableStatement);
    }

    @Override
    public <S> Void visit(FromQuery fromQuery, S context) {
        visitWithItems(fromQuery.getWithItemsList(), context);
        if (fromQuery.getFromItem() != null) {
            fromQuery.getFromItem().accept(this, context);
        }
        if (fromQuery.getLateralViews() != null) {
            for (LateralView lateralView : fromQuery.getLateralViews()) {
                lateralView.getGeneratorFunction().accept(this, context);
            }
        }
        visitJoins(fromQuery.getJoins(), context);
        for (PipeOperator pipeOperator : fromQuery.getPipeOperators()) {
            pipeOperator.accept(this, null);
        }
        leaveWithItems(fromQuery.getWithItemsList());
        return null;
    }

    @Override
    public <S> Void visit(Pivot pivot, S context) {
        visitSelectItems(pivot.getFunctionItems(), context);
        visitExpressions(pivot.getForColumns(), context);
        visitSelectItems(pivot.getSingleInItems(), context);
        visitSelectItems(pivot.getMultiInItems(), context);
        return null;
    }

    @Override
    public <S> Void visit(PivotXml pivotXml, S context) {
        visit((Pivot) pivotXml, context);
        if (pivotXml.getInSelect() != null) {
            pivotXml.getInSelect().accept((SelectVisitor<?>) this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(UnPivot unpivot, S context) {
        for (Column column : unpivot.getUnPivotClause()) {
            column.accept(this, context);
        }
        for (Column column : unpivot.getUnPivotForClause()) {
            column.accept(this, context);
        }
        visitSelectItems(unpivot.getUnPivotInClause(), context);
        return null;
    }

    @Override
    public Void visit(AggregatePipeOperator aggregate, Void context) {
        for (SelectItem<?> selectItem : aggregate.getSelectItems()) {
            selectItem.accept(this, context);
        }
        for (SelectItem<?> groupItem : aggregate.getGroupItems()) {
            groupItem.accept(this, context);
        }
        return null;
    }

    @Override
    public Void visit(AsPipeOperator as, Void context) {
        if (as.getAlias() != null) {
            otherItemNames.add(as.getAlias().getName());
        }
        return null;
    }

    @Override
    public Void visit(CallPipeOperator call, Void context) {
        visit(call.getTableFunction(), context);
        return null;
    }

    @Override
    public Void visit(DropPipeOperator drop, Void context) {
        drop.getColumns().accept(this, context);
        return null;
    }

    @Override
    public Void visit(ExtendPipeOperator extend, Void context) {
        return visit((SelectPipeOperator) extend, context);
    }

    @Override
    public Void visit(JoinPipeOperator joinPipeOperator, Void context) {
        visitJoins(List.of(joinPipeOperator.getJoin()), context);
        return null;
    }

    @Override
    public Void visit(LimitPipeOperator limit, Void context) {
        limit.getLimitExpression().accept(this, context);
        if (limit.getOffsetExpression() != null) {
            limit.getOffsetExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public Void visit(OrderByPipeOperator orderBy, Void context) {
        for (OrderByElement element : orderBy.getOrderByElements()) {
            element.getExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public Void visit(PivotPipeOperator pivot, Void context) {
        pivot.getAggregateExpression().accept(this, context);
        for (SelectItem<?> pivotColumn : pivot.getPivotColumns()) {
            pivotColumn.accept(this, context);
        }
        return null;
    }

    @Override
    public Void visit(RenamePipeOperator rename, Void context) {
        return visit((SelectPipeOperator) rename, context);
    }

    @Override
    public Void visit(SelectPipeOperator select, Void context) {
        for (SelectItem<?> selectItem : select.getSelectItems()) {
            selectItem.accept(this, context);
        }
        return null;
    }

    @Override
    public Void visit(SetPipeOperator set, Void context) {
        for (UpdateSet updateSet : set.getUpdateSets()) {
            updateSet.getColumns().accept(this, context);
            updateSet.getValues().accept(this, context);
        }
        return null;
    }

    @Override
    public Void visit(TableSamplePipeOperator tableSample, Void context) {
        return null;
    }

    @Override
    public Void visit(SetOperationPipeOperator setOperation, Void context) {
        for (ParenthesedSelect select : setOperation.getSelects()) {
            select.accept((SelectVisitor<?>) this, context);
        }
        return null;
    }

    @Override
    public Void visit(UnPivotPipeOperator unPivot, Void context) {
        for (SelectItem<?> pivotColumn : unPivot.getPivotColumns()) {
            pivotColumn.accept(this, context);
        }
        return null;
    }

    @Override
    public Void visit(WherePipeOperator where, Void context) {
        where.getExpression().accept(this, context);
        return null;
    }

    @Override
    public Void visit(WindowPipeOperator window, Void context) {
        return visit((SelectPipeOperator) window, context);
    }

    @Override
    public <S> Void visit(DateUnitExpression dateUnitExpression, S context) {
        return null;
    }

    /**
     * Initializes table names collector. Important is the usage of Column instances to find table
     * names. This is only allowed for expression parsing, where a better place for tablenames could
     * not be there. For complete statements only from items are used to avoid some alias as
     * tablenames.
     *
     * @param allowColumnProcessing
     */
    protected void init(boolean allowColumnProcessing) {
        otherItemNames = new LinkedHashSet<String>();
        withItemsInScope = new HashMap<>();
        tables = new HashSet<>();
        this.allowColumnProcessing = allowColumnProcessing;
        this.rowPatternVariables = java.util.Collections.emptySet();
    }

    @Override
    public <S> Void visit(IntervalExpression intervalExpression, S context) {
        if (intervalExpression.getExpression() != null) {
            intervalExpression.getExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(JdbcNamedParameter jdbcNamedParameter, S context) {

        return null;
    }

    @Override
    public <S> Void visit(OracleHierarchicalExpression hierarchicalExpression, S context) {
        if (hierarchicalExpression.getStartExpression() != null) {
            hierarchicalExpression.getStartExpression().accept(this, context);
        }

        if (hierarchicalExpression.getConnectExpression() != null) {
            hierarchicalExpression.getConnectExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(RegExpMatchOperator regExpMatchOperator, S context) {
        visitBinaryExpression(regExpMatchOperator);
        return null;
    }

    @Override
    public <S> Void visit(JsonExpression jsonExpr, S context) {
        if (jsonExpr.getExpression() != null) {
            jsonExpr.getExpression().accept(this, context);
        }
        for (Expression ident : jsonExpr.getIdents()) {
            visitExpression(ident, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(JsonOperator jsonExpr, S context) {
        visitBinaryExpression(jsonExpr);
        return null;
    }

    @Override
    public <S> Void visit(Intersects intersects, S context) {
        visitBinaryExpression(intersects);
        return null;
    }

    @Override
    public <S> Void visit(AllColumns allColumns, S context) {
        visitColumnsTransformers(allColumns, context);
        return null;
    }

    @Override
    public <S> Void visit(AllTableColumns allTableColumns, S context) {
        visitColumnsTransformers(allTableColumns, context);
        return null;
    }

    private <S> void visitColumnsTransformers(AllColumns allColumns, S context) {
        for (ColumnsTransformer transformer : allColumns.getTransformers()) {
            visitExpression(transformer.getApplyExpression(), context);
            visitSelectItems(transformer.getReplaceItems(), context);
        }
    }

    @Override
    public <S> Void visit(FunctionAllColumns functionAllColumns, S context) {
        functionAllColumns.getFunction().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(AllValue allValue, S context) {

        return null;
    }

    @Override
    public <S> Void visit(IsDistinctExpression isDistinctExpression, S context) {
        visitBinaryExpression(isDistinctExpression);
        return null;
    }

    @Override
    public <S> Void visit(SelectItem<?> item, S context) {
        item.getExpression().accept(this, context);
        return null;
    }

    @Override
    public void visit(SelectItem<? extends Expression> selectItem) {
        SelectItemVisitor.super.visit(selectItem);
    }

    @Override
    public <S> Void visit(UserVariable userVariable, S context) {

        return null;
    }

    @Override
    public <S> Void visit(NumericBind numericBind, S context) {


        return null;
    }

    @Override
    public <S> Void visit(KeepExpression keepExpression, S context) {
        visitOrderBy(keepExpression.getOrderByElements(), context);
        return null;
    }

    @Override
    public <S> Void visit(MySQLGroupConcat groupConcat, S context) {
        visitExpressions(groupConcat.getExpressionList(), context);
        visitOrderBy(groupConcat.getOrderByElements(), context);
        return null;
    }

    @Override
    public <S> Void visit(Delete delete, S context) {
        visitWithItems(delete.getWithItemsList(), context);
        visitTargetTable(delete.getTable(), context);
        visitDeleteTargets(delete, context);

        if (delete.getUsingFromItemList() != null) {
            for (FromItem usingFromItem : delete.getUsingFromItemList()) {
                usingFromItem.accept(this, context);
            }
        }
        visitJoins(delete.getUsingJoins(), context);

        visitJoins(delete.getJoins(), context);

        if (delete.getForPortionClause() != null) {
            delete.getForPortionClause().accept(this, context);
        }
        if (delete.getWhere() != null) {
            delete.getWhere().accept(this, context);
        }
        visitOrderBy(delete.getOrderByElements(), context);
        visitLimit(delete.getLimit(), context);
        visitOutputClause(delete.getOutputClause(), context);
        visitReturningClause(delete.getReturningClause(), context);
        leaveWithItems(delete.getWithItemsList());
        return null;
    }

    @Override
    public void visit(Delete delete) {
        StatementVisitor.super.visit(delete);
    }

    @Override
    public <S> Void visit(ParenthesedDelete delete, S context) {
        return visit(delete.getDelete(), context);
    }

    @Override
    public <S> Void visit(SessionStatement sessionStatement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(Update update, S context) {
        visitWithItems(update.getWithItemsList(), context);

        if (!update.isTargetTableAlias()) {
            visitTargetTable(update.getTable(), context);
        }

        visitJoins(update.getStartJoins(), context);

        if (update.getUpdateSets() != null) {
            for (UpdateSet updateSet : update.getUpdateSets()) {
                updateSet.getColumns().accept(this, context);
                updateSet.getValues().accept(this, context);
            }
        }

        if (update.getFromItem() != null) {
            update.getFromItem().accept(this, context);
        }

        visitJoins(update.getJoins(), context);

        if (update.getForPortionClause() != null) {
            update.getForPortionClause().accept(this, context);
        }
        if (update.getWhere() != null) {
            update.getWhere().accept(this, context);
        }
        visitOrderBy(update.getOrderByElements(), context);
        visitLimit(update.getLimit(), context);
        visitOutputClause(update.getOutputClause(), context);
        visitReturningClause(update.getReturningClause(), context);
        leaveWithItems(update.getWithItemsList());
        return null;
    }

    @Override
    public <S> Void visit(ParenthesedUpdate update, S context) {
        return visit(update.getUpdate(), context);
    }

    @Override
    public void visit(Update update) {
        StatementVisitor.super.visit(update);
    }

    @Override
    public <S> Void visit(Insert insert, S context) {
        if (insert.isOracleMultiInsert() && insert.getOracleMultiInsertBranches() != null) {
            for (OracleMultiInsertBranch branch : insert.getOracleMultiInsertBranches()) {
                if (branch.getWhenExpression() != null) {
                    branch.getWhenExpression().accept(this, context);
                }
                if (branch.getClauses() == null) {
                    continue;
                }
                for (OracleMultiInsertClause clause : branch.getClauses()) {
                    visitTargetTable(clause.getTable(), context);
                    if (clause.getSelect() != null) {
                        visit(clause.getSelect(), context);
                    }
                }
            }
        } else if (insert.getTable() != null) {
            visitTargetTable(insert.getTable(), context);
        }
        visitWithItems(insert.getWithItemsList(), context);
        if (insert.getSetUpdateSets() != null) {
            visitUpdateSets(insert.getSetUpdateSets(), context);
        }
        if (insert.getDuplicateAction() != null) {
            visitInsertAction(insert.getDuplicateAction(), context);
        }
        if (insert.getConflictAction() != null) {
            visitInsertAction(insert.getConflictAction(), context);
        }
        if (insert.getConflictTarget() != null) {
            insert.getConflictTarget().accept(this, context);
        }
        visitOutputClause(insert.getOutputClause(), context);
        visitReturningClause(insert.getReturningClause(), context);
        if (insert.getSelect() != null) {
            visit(insert.getSelect(), context);
        }
        leaveWithItems(insert.getWithItemsList());
        return null;
    }

    private <S> void visitInsertAction(InsertDuplicateAction action, S context) {
        visitUpdateSets(action.getUpdateSets(), context);
        if (action.getWhereExpression() != null) {
            action.getWhereExpression().accept(this, context);
        }
    }

    private <S> void visitInsertAction(InsertConflictAction action, S context) {
        visitUpdateSets(action.getUpdateSets(), context);
        if (action.getWhereExpression() != null) {
            action.getWhereExpression().accept(this, context);
        }
    }

    @Override
    public <S> Void visitOutputClause(OutputClause outputClause, S context) {
        if (outputClause != null) {
            if (outputClause.getSelectItemList() != null) {
                for (SelectItem<?> selectItem : outputClause.getSelectItemList()) {
                    selectItem.accept(this, context);
                }
            }
            if (outputClause.getOutputTable() != null) {
                visit(outputClause.getOutputTable(), context);
            }
            if (outputClause.getTableVariable() != null) {
                outputClause.getTableVariable().accept(this, context);
            }
        }
        return null;
    }

    private <S> void visitReturningClause(ReturningClause returningClause, S context) {
        if (returningClause != null) {
            for (SelectItem<?> selectItem : returningClause) {
                selectItem.accept(this, context);
            }
        }
    }

    @Override
    public <S> Void visit(ParenthesedInsert insert, S context) {
        return visit(insert.getInsert(), context);
    }

    @Override
    public void visit(Insert insert) {
        StatementVisitor.super.visit(insert);
    }

    @Override
    public <S> Void visit(Analyze analyze, S context) {
        analyze.getTables().forEach(table -> visit(table, context));
        return null;
    }

    @Override
    public void visit(Analyze analyze) {
        StatementVisitor.super.visit(analyze);
    }

    @Override
    public <S> Void visit(TableMaintenanceStatement statement, S context) {
        statement.getTables().forEach(table -> visit(table, context));
        return null;
    }

    @Override
    public void visit(TableMaintenanceStatement statement) {
        StatementVisitor.super.visit(statement);
    }

    @Override
    public <S> Void visit(FlushStatement flush, S context) {
        flush.getTables().forEach(table -> visit(table, context));
        return null;
    }

    @Override
    public <S> Void visit(KillStatement kill, S context) {
        if (kill.getProcesslistId() != null) {
            kill.getProcesslistId().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(HandlerStatement handler, S context) {
        if (handler.getAction() == HandlerStatement.Action.OPEN) {
            visit(handler.getTable(), context);
        }
        // READ and CLOSE name a handler, which may be an alias that OPEN gave the table
        if (handler.getKeyValues() != null) {
            handler.getKeyValues().accept(this, context);
        }
        if (handler.getWhere() != null) {
            handler.getWhere().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(VacuumStatement vacuum, S context) {
        // the column lists name columns of these tables, not tables
        vacuum.getTargets().forEach(target -> visit(target.getTable(), context));
        return null;
    }

    @Override
    public void visit(VacuumStatement vacuum) {
        StatementVisitor.super.visit(vacuum);
    }

    @Override
    public <S> Void visit(ClusterStatement cluster, S context) {
        if (cluster.getTable() != null) {
            visit(cluster.getTable(), context);
        }
        return null;
    }

    @Override
    public void visit(ClusterStatement cluster) {
        StatementVisitor.super.visit(cluster);
    }

    @Override
    public <S> Void visit(CheckpointStatement checkpoint, S context) {
        return null;
    }

    @Override
    public void visit(CheckpointStatement checkpoint) {
        StatementVisitor.super.visit(checkpoint);
    }

    @Override
    public <S> Void visit(Drop drop, S context) {
        drop.visitTables(table -> visit(table, context));
        return null;
    }

    @Override
    public void visit(Drop drop) {
        StatementVisitor.super.visit(drop);
    }

    @Override
    public <S> Void visit(ReassignOwned statement, S context) {
        // Role names do not refer to tables.
        return null;
    }

    @Override
    public <S> Void visit(Truncate truncate, S context) {
        truncate.getTables().forEach(table -> visit(table, context));
        return null;
    }

    @Override
    public void visit(Truncate truncate) {
        StatementVisitor.super.visit(truncate);
    }

    @Override
    public <S> Void visit(CreateIndex createIndex, S context) {
        TableDefinitionTraversal.visit(createIndex,
                expression -> expression.accept(this, context),
                table -> visit(table, context));
        return null;
    }

    @Override
    public <S> Void visit(DoStatement statement, S context) {
        // a code block's table accesses are unknown; MySQL's expressions are visible
        if (statement.getSelectItems() == null) {
            throwUnsupported(statement);
        } else {
            statement.visitExpressions(expression -> expression.accept(this, context));
        }
        return null;
    }

    @Override
    public <S> Void visit(InsertBulk statement, S context) {
        visit(statement.getTable(), context);
        statement.visitExpressions(value -> value.accept(this, context));
        return null;
    }

    @Override
    public void visit(CreateIndex createIndex) {
        StatementVisitor.super.visit(createIndex);
    }

    @Override
    public <S> Void visit(CreateSchema createSchema, S context) {
        createSchema.getStatements().forEach(element -> element.accept(this, context));
        return null;
    }

    @Override
    public void visit(CreateSchema createSchema) {
        StatementVisitor.super.visit(createSchema);
    }

    @Override
    public <S> Void visit(CreateDatabase createDatabase, S context) {
        throwUnsupported(createDatabase);
        return null;
    }

    @Override
    public void visit(CreateDatabase createDatabase) {
        StatementVisitor.super.visit(createDatabase);
    }

    @Override
    public <S> Void visit(CreateUser createUser, S context) {
        return null;
    }

    @Override
    public void visit(CreateUser createUser) {
        StatementVisitor.super.visit(createUser);
    }

    // Account and role names are not tables.

    @Override
    public <S> Void visit(AlterUser alterUser, S context) {
        return null;
    }

    @Override
    public <S> Void visit(RenameUser renameUser, S context) {
        return null;
    }

    @Override
    public <S> Void visit(SetRoleStatement setRole, S context) {
        return null;
    }

    @Override
    public <S> Void visit(SetDefaultRoleStatement setDefaultRole, S context) {
        return null;
    }

    @Override
    public <S> Void visit(SetPasswordStatement setPassword, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateEvent createEvent, S context) {
        if (createEvent.getBody() != null) {
            createEvent.getBody().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(CreateEvent createEvent) {
        StatementVisitor.super.visit(createEvent);
    }

    @Override
    public <S> Void visit(CreateTable create, S context) {
        visit(create.getTable(), null);
        TableDefinitionTraversal.visit(create,
                expression -> expression.accept(this, context), table -> visit(table, context));
        if (create.getSelect() != null) {
            create.getSelect().accept((SelectVisitor<?>) this, context);
        }
        return null;
    }

    @Override
    public void visit(CreateTable createTable) {
        StatementVisitor.super.visit(createTable);
    }

    @Override
    public <S> Void visit(CreateTrigger createTrigger, S context) {
        createTrigger.visit(t -> t.accept(this, context), e -> e.accept(this, context));
        if (createTrigger.getBody() != null) {
            createTrigger.getBody().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(CreateTrigger createTrigger) {
        StatementVisitor.super.visit(createTrigger);
    }

    @Override
    public <S> Void visit(CreateEventTrigger statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(AlterEventTrigger statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(Reindex statement, S context) {
        if (statement.getTable() != null) {
            visit(statement.getTable(), context);
        }
        return null;
    }

    @Override
    public <S> Void visit(SecurityLabel statement, S context) {
        statement.visitRelations(table -> visit(table, context));
        return null;
    }

    @Override
    public <S> Void visit(CreateView create, S context) {
        visit(create.getView(), null);
        if (create.getSelect() != null) {
            create.getSelect().accept((SelectVisitor<?>) this, context);
        }
        return null;
    }

    @Override
    public void visit(CreateView createView) {
        StatementVisitor.super.visit(createView);
    }

    @Override
    public <S> Void visit(Alter alter, S context) {
        for (net.sf.jsqlparser.statement.alter.AlterExpression action : alter
                .getAlterExpressions()) {
            TableDefinitionTraversal.visit(action,
                    expression -> expression.accept(this, context),
                    table -> visit(table, context));
        }
        return alter.getTable().accept(this, context);
    }

    @Override
    public void visit(Alter alter) {
        StatementVisitor.super.visit(alter);
    }

    @Override
    public <S> Void visit(AlterEvent alterEvent, S context) {
        if (alterEvent.getBody() != null) {
            alterEvent.getBody().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(AlterEvent alterEvent) {
        StatementVisitor.super.visit(alterEvent);
    }

    @Override
    public <S> Void visit(Statements statements, S context) {
        for (Statement statement : statements) {
            statement.accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(Statements statements) {
        StatementVisitor.super.visit(statements);
    }

    @Override
    public <S> Void visit(Execute execute, S context) {
        throwUnsupported(execute);
        return null;
    }

    @Override
    public <S> Void visit(ExecuteArgument argument, S context) {
        return argument.getExpression().accept(this, context);
    }

    @Override
    public void visit(Execute execute) {
        StatementVisitor.super.visit(execute);
    }

    @Override
    public <S> Void visit(SetStatement setStatement, S context) {
        for (int i = 0; i < setStatement.getCount(); i++) {
            List<Expression> expressions = setStatement.getExpressions(i);
            if (expressions != null) {
                for (Expression expression : expressions) {
                    expression.accept(this, context);
                }
            }
        }
        return null;
    }

    @Override
    public void visit(SetStatement set) {
        StatementVisitor.super.visit(set);
    }

    @Override
    public <S> Void visit(ResetStatement reset, S context) {
        // RESET names a configuration parameter or a system variable, never a table
        return null;
    }

    @Override
    public void visit(ResetStatement reset) {
        StatementVisitor.super.visit(reset);
    }

    @Override
    public <S> Void visit(ShowColumnsStatement showColumnsStatement, S context) {
        // MySQL: the trailing FROM db names the database of the table
        Table table = showColumnsStatement.getQualifiedTable();
        if (table != null) {
            visit(table, context);
        }
        return null;
    }

    @Override
    public void visit(ShowColumnsStatement showColumns) {
        StatementVisitor.super.visit(showColumns);
    }

    @Override
    public <S> Void visit(ShowIndexStatement showIndex, S context) {
        // MySQL: the trailing FROM db names the database of the table
        Table table = showIndex.getQualifiedTable();
        if (table != null) {
            visit(table, context);
        }
        return null;
    }

    @Override
    public void visit(ShowIndexStatement showIndex) {
        StatementVisitor.super.visit(showIndex);
    }

    @Override
    public <S> Void visit(RowConstructor<?> rowConstructor, S context) {
        for (Expression expr : rowConstructor) {
            expr.accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(RowGetExpression rowGetExpression, S context) {
        rowGetExpression.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(MethodCallExpression methodCall, S context) {
        return ExpressionVisitor.super.visit(methodCall, context);
    }

    @Override
    public <S> Void visit(HexValue hexValue, S context) {
        return null;
    }

    @Override
    public <S> Void visit(Merge merge, S context) {
        visitTargetTable(merge.getTable(), context);
        visitWithItems(merge.getWithItemsList(), context);

        if (merge.getFromItem() != null) {
            merge.getFromItem().accept(this, context);
        }

        if (merge.getOnCondition() != null) {
            merge.getOnCondition().accept(this, context);
        }

        if (merge.getOperations() != null) {
            for (MergeOperation operation : merge.getOperations()) {
                operation.accept(this, context);
            }
        }
        visitOutputClause(merge.getOutputClause(), context);
        visitReturningClause(merge.getReturningClause(), context);
        leaveWithItems(merge.getWithItemsList());
        return null;
    }

    @Override
    public <S> Void visit(MergeDelete mergeDelete, S context) {
        if (mergeDelete.getAndPredicate() != null) {
            mergeDelete.getAndPredicate().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(MergeDoNothing mergeDoNothing, S context) {
        if (mergeDoNothing.getAndPredicate() != null) {
            mergeDoNothing.getAndPredicate().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(MergeInsert mergeInsert, S context) {
        if (mergeInsert.getAndPredicate() != null) {
            mergeInsert.getAndPredicate().accept(this, context);
        }
        if (mergeInsert.getValues() != null) {
            mergeInsert.getValues().accept(this, context);
        }
        if (mergeInsert.getWhereCondition() != null) {
            mergeInsert.getWhereCondition().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(MergeUpdate mergeUpdate, S context) {
        if (mergeUpdate.getAndPredicate() != null) {
            mergeUpdate.getAndPredicate().accept(this, context);
        }
        visitUpdateSets(mergeUpdate.getUpdateSets(), context);
        if (mergeUpdate.getWhereCondition() != null) {
            mergeUpdate.getWhereCondition().accept(this, context);
        }
        if (mergeUpdate.getDeleteWhereCondition() != null) {
            mergeUpdate.getDeleteWhereCondition().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(Merge merge) {
        StatementVisitor.super.visit(merge);
    }

    @Override
    public <S> Void visit(OracleHint hint, S context) {
        return null;
    }

    @Override
    public <S> Void visit(TableFunction tableFunction, S context) {
        if (tableFunction.getFunctions() != null) {
            for (var function : tableFunction.getFunctions()) {
                // dispatch dynamically, XMLTABLE and JSON_TABLE are Function subclasses
                function.accept(this, context);
            }
        }
        return null;
    }

    @Override
    public void visit(TableFunction tableFunction) {
        FromItemVisitor.super.visit(tableFunction);
    }

    @Override
    public <S> Void visit(AlterView alterView, S context) {
        visit(alterView.getView(), context);
        if (alterView.getSelect() != null) {
            alterView.getSelect().accept((SelectVisitor<?>) this, context);
        }
        return null;
    }

    @Override
    public void visit(AlterView alterView) {
        StatementVisitor.super.visit(alterView);
    }

    @Override
    public <S> Void visit(RefreshMaterializedViewStatement materializedView, S context) {
        visit(materializedView.getView(), context);
        return null;
    }

    @Override
    public void visit(RefreshMaterializedViewStatement materializedView) {
        StatementVisitor.super.visit(materializedView);
    }

    @Override
    public <S> Void visit(TimeKeyExpression timeKeyExpression, S context) {
        return null;
    }

    @Override
    public <S> Void visit(DateTimeLiteralExpression literal, S context) {
        return null;
    }

    @Override
    public <S> Void visit(StartTransaction statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(ReleaseSavepointStatement statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(SetTransactionStatement statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(SetConstraintsStatement statement, S context) {
        // names constraints, not tables
        return null;
    }

    @Override
    public <S> Void visit(PrepareTransactionStatement statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(XaStatement statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateResourceGroup statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterResourceGroup statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(SetResourceGroup statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(PluginStatement statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(Commit commit, S context) {
        return null;
    }

    @Override
    public void visit(Commit commit) {
        StatementVisitor.super.visit(commit);
    }

    @Override
    public <S> Void visit(Upsert upsert, S context) {
        visit(upsert.getTable(), context);
        visitUpdateSets(upsert.getUpdateSets(), context);
        if (upsert.getExpressions() != null) {
            upsert.getExpressions().accept(this, context);
        }
        if (upsert.getSelect() != null) {
            visit(upsert.getSelect(), context);
        }
        if (upsert.getDuplicateAction() != null) {
            visitInsertAction(upsert.getDuplicateAction(), context);
        }
        return null;
    }

    @Override
    public void visit(Upsert upsert) {
        StatementVisitor.super.visit(upsert);
    }

    @Override
    public <S> Void visit(SetIdentityInsertStatement statement, S context) {
        return statement.getTable().accept(this, context);
    }

    @Override
    public <S> Void visit(UseStatement use, S context) {
        return null;
    }

    @Override
    public void visit(UseStatement use) {
        StatementVisitor.super.visit(use);
    }

    @Override
    public <S> Void visit(ParenthesedFromItem parenthesis, S context) {
        parenthesis.getFromItem().accept(this, context);
        // support join keyword in fromItem
        visitJoins(parenthesis.getJoins(), context);
        return null;
    }

    @Override
    public void visit(ParenthesedFromItem parenthesedFromItem) {
        FromItemVisitor.super.visit(parenthesedFromItem);
    }

    /**
     * visit join block
     *
     * @param joins join sql block
     */
    private <S> void visitJoins(List<Join> joins, S context) {
        if (joins == null) {
            return;
        }
        for (Join join : joins) {
            join.getFromItem().accept(this, context);
            if (join.getSimilarity() != null) {
                join.getSimilarity().accept(this, context);
            }
            for (Expression expression : join.getOnExpressions()) {
                expression.accept(this, context);
            }
        }
    }

    @Override
    public <S> Void visit(Block block, S context) {
        if (block.getStatements() != null) {
            visit(block.getStatements(), context);
        }
        return null;
    }

    @Override
    public void visit(Block block) {
        StatementVisitor.super.visit(block);
    }

    @Override
    public <S> Void visit(Comment comment, S context) {
        comment.visitRelations(table -> visit(table, context));
        return null;
    }

    @Override
    public void visit(Comment comment) {
        StatementVisitor.super.visit(comment);
    }

    @Override
    public <S> Void visit(Values values, S context) {
        visitWithItems(values.getWithItemsList(), context);
        values.getExpressions().accept(this, context);
        visitOrderBy(values.getOrderByElements(), context);
        visitLimit(values.getLimit(), context);
        if (values.getOffset() != null) {
            values.getOffset().getOffset().accept(this, context);
        }
        if (values.getFetch() != null) {
            values.getFetch().getExpression().accept(this, context);
        }
        leaveWithItems(values.getWithItemsList());
        return null;
    }

    @Override
    public void visit(Values values) {
        SelectVisitor.super.visit(values);
    }

    @Override
    public <S> Void visit(DescribeStatement describe, S context) {
        if (describe.getSelect() != null) {
            describe.getSelect().accept((SelectVisitor<?>) this, context);
        } else {
            describe.getTable().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(DescribeStatement describe) {
        StatementVisitor.super.visit(describe);
    }

    @Override
    public <S> Void visit(ExplainStatement explainStatement, S context) {
        if (explainStatement.getStatement() != null) {
            explainStatement.getStatement().accept((StatementVisitor<?>) this, context);
        } else if (explainStatement.getTable() != null) {
            // EXPLAIN table describes it, as DESCRIBE table does
            explainStatement.getTable().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(ExplainStatement explainStatement) {
        StatementVisitor.super.visit(explainStatement);
    }

    @Override
    public <S> Void visit(NextValExpression nextVal, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CollateExpression collateExpression, S context) {
        collateExpression.getLeftExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(ShowStatement showStatement, S context) {
        return null;
    }

    @Override
    public void visit(ShowStatement showStatement) {
        StatementVisitor.super.visit(showStatement);
    }

    @Override
    public <S> Void visit(SimilarToExpression expr, S context) {
        visitBinaryExpression(expr);
        return null;
    }

    @Override
    public <S> Void visit(DeclareStatement declareStatement, S context) {
        for (DeclareStatement.TypeDefExpr typeDefExpr : declareStatement.getTypeDefExprList()) {
            visitExpression(typeDefExpr.getDefaultExpr(), context);
        }
        return null;
    }

    @Override
    public void visit(DeclareStatement declareStatement) {
        StatementVisitor.super.visit(declareStatement);
    }

    @Override
    public <S> Void visit(Grant grant, S context) {
        grant.getClause().visit(t -> t.accept(this, context), e -> e.accept(this, context));
        return null;
    }

    @Override
    public void visit(Grant grant) {
        StatementVisitor.super.visit(grant);
    }

    @Override
    public <S> Void visit(ArrayExpression array, S context) {
        array.getObjExpression().accept(this, context);
        if (array.getIndexExpression() != null) {
            array.getIndexExpression().accept(this, context);
        }
        if (array.getStartIndexExpression() != null) {
            array.getStartIndexExpression().accept(this, context);
        }
        if (array.getStopIndexExpression() != null) {
            array.getStopIndexExpression().accept(this, context);
        }
        if (array.getStepExpression() != null) {
            array.getStepExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(ArrayConstructor array, S context) {
        for (Expression expression : array.getExpressions()) {
            expression.accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(MapExpression mapExpression, S context) {
        for (Map.Entry<Expression, Expression> entry : mapExpression.getEntries()) {
            entry.getKey().accept(this, context);
            entry.getValue().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(CreateSequence createSequence, S context) {
        if (createSequence.getSequence().getOwnership() != null
                && !createSequence.getSequence().getOwnership().isNone()) {
            visit(createSequence.getSequence().getOwnership().getColumn().getTable(), context);
        }
        return null;
    }

    @Override
    public void visit(CreateSequence createSequence) {
        StatementVisitor.super.visit(createSequence);
    }

    @Override
    public <S> Void visit(AlterSequence alterSequence, S context) {
        if (alterSequence.getSequence().getOwnership() != null
                && !alterSequence.getSequence().getOwnership().isNone()) {
            visit(alterSequence.getSequence().getOwnership().getColumn().getTable(), context);
        }
        return null;
    }

    @Override
    public void visit(AlterSequence alterSequence) {
        StatementVisitor.super.visit(alterSequence);
    }

    @Override
    public <S> Void visit(CreateFunctionalStatement createFunctionalStatement, S context) {
        // a MySQL loadable function names a shared library and no table
        if (!(createFunctionalStatement instanceof CreateFunction)
                || ((CreateFunction) createFunctionalStatement).getLoadableFunction() == null) {
            throwUnsupported(createFunctionalStatement);
        }
        return null;
    }

    @Override
    public void visit(CreateFunctionalStatement createFunctionalStatement) {
        StatementVisitor.super.visit(createFunctionalStatement);
    }

    @Override
    public <S> Void visit(ShowTablesStatement showTables, S context) {
        throwUnsupported(showTables);
        return null;
    }

    @Override
    public void visit(ShowTablesStatement showTables) {
        StatementVisitor.super.visit(showTables);
    }

    @Override
    public <S> Void visit(ShowTableStatusStatement showTableStatus, S context) {
        // reads the status of the tables of a database, but names no table
        return null;
    }

    @Override
    public void visit(ShowTableStatusStatement showTableStatus) {
        StatementVisitor.super.visit(showTableStatus);
    }

    @Override
    public <S> Void visit(ShowCreateStatement showCreate, S context) {
        ShowCreateStatement.ObjectType type = showCreate.getObjectType();
        if ((type == ShowCreateStatement.ObjectType.TABLE
                || type == ShowCreateStatement.ObjectType.VIEW) && showCreate.getName() != null) {
            visit(showCreate.getName(), context);
        }
        return null;
    }

    @Override
    public void visit(ShowCreateStatement showCreate) {
        StatementVisitor.super.visit(showCreate);
    }

    @Override
    public <S> Void visit(MySqlShowStatement mySqlShow, S context) {
        // reads server settings, state or object lists, but names no table
        return null;
    }

    @Override
    public void visit(MySqlShowStatement mySqlShow) {
        StatementVisitor.super.visit(mySqlShow);
    }

    @Override
    public <S> Void visit(TSQLLeftJoin tsqlLeftJoin, S context) {
        visitBinaryExpression(tsqlLeftJoin);
        return null;
    }

    @Override
    public <S> Void visit(TSQLRightJoin tsqlRightJoin, S context) {
        visitBinaryExpression(tsqlRightJoin);
        return null;
    }

    @Override
    public <S> Void visit(StructType structType, S context) {
        if (structType.getArguments() != null) {
            for (SelectItem<?> selectItem : structType.getArguments()) {
                selectItem.getExpression().accept(this, context);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(LambdaExpression lambdaExpression, S context) {
        lambdaExpression.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(ListComprehension listComprehension, S context) {
        listComprehension.getExpression().accept(this, context);
        listComprehension.getList().accept(this, context);
        if (listComprehension.getCondition() != null) {
            listComprehension.getCondition().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(ColumnsExpression columnsExpression, S context) {
        for (Expression expression : columnsExpression.getAllExpressions()) {
            if (expression != null) {
                expression.accept(this, context);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(HighExpression highExpression, S context) {
        highExpression.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(LowExpression lowExpression, S context) {
        lowExpression.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(Plus plus, S context) {
        visitBinaryExpression(plus);
        return null;
    }

    @Override
    public <S> Void visit(PriorTo priorTo, S context) {
        visitBinaryExpression(priorTo);
        return null;
    }

    @Override
    public <S> Void visit(Inverse inverse, S context) {
        inverse.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(CosineSimilarity cosineSimilarity, S context) {
        cosineSimilarity.getLeftExpression().accept(this, context);
        cosineSimilarity.getRightExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(VariableAssignment variableAssignment, S context) {
        variableAssignment.getVariable().accept(this, context);
        variableAssignment.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(XMLSerializeExpr xmlSerializeExpr, S context) {
        for (Expression expression : xmlSerializeExpr.getExpressions()) {
            expression.accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(CreateSynonym createSynonym, S context) {
        throwUnsupported(createSynonym);
        return null;
    }

    @Override
    public void visit(CreateSynonym createSynonym) {
        StatementVisitor.super.visit(createSynonym);
    }

    @Override
    public <S> Void visit(TimezoneExpression timezoneExpression, S context) {
        timezoneExpression.getLeftExpression().accept(this, context);
        for (Expression timezone : timezoneExpression.getTimezoneExpressions()) {
            visitExpression(timezone, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(SavepointStatement savepointStatement, S context) {
        return null;
    }

    @Override
    public void visit(SavepointStatement savepointStatement) {
        StatementVisitor.super.visit(savepointStatement);
    }

    @Override
    public <S> Void visit(RollbackStatement rollbackStatement, S context) {

        return null;
    }

    @Override
    public void visit(RollbackStatement rollbackStatement) {
        StatementVisitor.super.visit(rollbackStatement);
    }

    @Override
    public <S> Void visit(AlterSession alterSession, S context) {

        return null;
    }

    @Override
    public void visit(AlterSession alterSession) {
        StatementVisitor.super.visit(alterSession);
    }

    @Override
    public <S> Void visit(JsonAggregateFunction expression, S context) {
        Expression expr = expression.getExpression();
        if (expr != null) {
            expr.accept(this, context);
        }
        if (expression.getKey() instanceof Expression) {
            ((Expression) expression.getKey()).accept(this, context);
        }
        if (expression.getValue() instanceof Expression) {
            ((Expression) expression.getValue()).accept(this, context);
        }
        visitOrderBy(expression.getExpressionOrderByElements(), context);

        expr = expression.getFilterExpression();
        if (expr != null) {
            expr.accept(this, context);
        }
        visitExpressions(expression.getPartitionExpressionList(), context);
        visitOrderBy(expression.getOrderByElements(), context);
        visitWindowElement(expression.getWindowElement(), context);
        return null;
    }

    @Override
    public <S> Void visit(JsonFunction expression, S context) {
        for (JsonKeyValuePair keyValuePair : expression.getKeyValuePairs()) {
            Object key = keyValuePair.getKey();
            Object value = keyValuePair.getValue();
            if (key instanceof Expression) {
                ((Expression) key).accept(this, context);
            }
            if (value instanceof Expression) {
                ((Expression) value).accept(this, context);
            }
        }

        for (JsonFunctionExpression expr : expression.getExpressions()) {
            expr.getExpression().accept(this, context);
        }

        if (expression.getInputExpression() != null) {
            expression.getInputExpression().getExpression().accept(this, context);
        }

        if (expression.getJsonPathExpression() != null) {
            expression.getJsonPathExpression().accept(this, context);
        }

        for (Expression passingExpression : expression.getPassingExpressions()) {
            passingExpression.accept(this, context);
        }

        if (expression.getOnEmptyBehavior() != null
                && expression.getOnEmptyBehavior().getExpression() != null) {
            expression.getOnEmptyBehavior().getExpression().accept(this, context);
        }

        if (expression.getOnErrorBehavior() != null
                && expression.getOnErrorBehavior().getExpression() != null) {
            expression.getOnErrorBehavior().getExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(JsonTableFunction expression, S context) {
        for (Expression jsonExpression : expression.getAllExpressions()) {
            if (jsonExpression != null) {
                jsonExpression.accept(this, context);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(XmlTableFunction expression, S context) {
        for (Expression xmlExpression : expression.getAllExpressions()) {
            if (xmlExpression != null) {
                xmlExpression.accept(this, context);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(ConnectByRootOperator connectByRootOperator, S context) {
        connectByRootOperator.getColumn().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(ConnectByPriorOperator connectByPriorOperator, S context) {
        connectByPriorOperator.getColumn().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(KeyExpression keyExpression, S context) {
        keyExpression.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(IfElseStatement ifElseStatement, S context) {
        ifElseStatement.getCondition().accept(this, context);
        ifElseStatement.getIfStatement().accept(this, context);
        if (ifElseStatement.getElseStatement() != null) {
            ifElseStatement.getElseStatement().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(IfElseStatement ifElseStatement) {
        StatementVisitor.super.visit(ifElseStatement);
    }

    @Override
    public <S> Void visit(AliasedExpression expression, S context) {
        return expression.getExpression().accept(this, context);
    }

    @Override
    public <S> Void visit(OracleNamedFunctionParameter oracleNamedFunctionParameter, S context) {
        oracleNamedFunctionParameter.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(PostgresNamedFunctionParameter postgresNamedFunctionParameter,
            S context) {
        postgresNamedFunctionParameter.getExpression().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(RenameTableStatement renameTableStatement, S context) {
        for (Map.Entry<Table, Table> e : renameTableStatement.getTableNames()) {
            e.getKey().accept(this, context);
            e.getValue().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(RenameTableStatement renameTableStatement) {
        StatementVisitor.super.visit(renameTableStatement);
    }

    @Override
    public <S> Void visit(PragmaStatement pragmaStatement, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public <S> Void visit(AssertStatement assertStatement, S context) {
        assertStatement.getExpression().accept(this, context);
        return null;
    }

    @Override
    public void visit(PragmaStatement pragmaStatement) {
        StatementVisitor.super.visit(pragmaStatement);
    }

    @Override
    public <S> Void visit(ExtensionStatement extensionStatement, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public void visit(AssertStatement assertStatement) {
        StatementVisitor.super.visit(assertStatement);
    }

    @Override
    public <S> Void visit(ExportDataStatement exportDataStatement, S context) {
        exportDataStatement.getSelect().accept((SelectVisitor<?>) this, context);
        return null;
    }

    @Override
    public void visit(ExtensionStatement extensionStatement) {
        StatementVisitor.super.visit(extensionStatement);
    }

    @Override
    public <S> Void visit(AttachStatement attachStatement, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public void visit(ExportDataStatement exportDataStatement) {
        StatementVisitor.super.visit(exportDataStatement);
    }

    @Override
    public <S> Void visit(LoadDataStatement loadDataStatement, S context) {
        loadDataStatement.getTable().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(MySqlLoadDataStatement loadData, S context) {
        visitTargetTable(loadData.getTable(), context);
        if (loadData.getUpdateSets() != null) {
            for (UpdateSet updateSet : loadData.getUpdateSets()) {
                updateSet.getValues().accept(this, context);
            }
        }
        return null;
    }

    @Override
    public void visit(AttachStatement attachStatement) {
        StatementVisitor.super.visit(attachStatement);
    }

    @Override
    public <S> Void visit(DetachStatement detachStatement, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public void visit(DetachStatement detachStatement) {
        StatementVisitor.super.visit(detachStatement);
    }

    @Override
    public <S> Void visit(ConnectStatement connectStatement, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public void visit(ConnectStatement connectStatement) {
        StatementVisitor.super.visit(connectStatement);
    }

    @Override
    public <S> Void visit(DisconnectStatement disconnectStatement, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public void visit(DisconnectStatement disconnectStatement) {
        StatementVisitor.super.visit(disconnectStatement);
    }

    @Override
    public <S> Void visit(PrepareStatement prepareStatement, S context) {
        Statement statement = prepareStatement.getStatement();
        if (statement == null) {
            // the tables of a statement held in a string or a variable are unknown
            throwUnsupported(prepareStatement);
        } else {
            statement.accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(PrepareStatement prepareStatement) {
        StatementVisitor.super.visit(prepareStatement);
    }

    @Override
    public <S> Void visit(DeallocateStatement deallocateStatement, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public void visit(DeallocateStatement deallocateStatement) {
        StatementVisitor.super.visit(deallocateStatement);
    }

    @Override
    public <S> Void visit(CopyStatement copyStatement, S context) {
        if (copyStatement.getSelect() != null) {
            copyStatement.getSelect().accept((SelectVisitor<?>) this, context);
        } else if (copyStatement.getTable() != null) {
            copyStatement.getTable().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(CopyStatement copyStatement) {
        StatementVisitor.super.visit(copyStatement);
    }

    @Override
    public <S> Void visit(CreateMacro createMacro, S context) {
        for (CreateMacro.Overload overload : createMacro.getOverloads()) {
            if (overload.getSelect() != null) {
                overload.getSelect().accept((SelectVisitor<?>) this, context);
            }
        }
        return null;
    }

    @Override
    public void visit(CreateMacro createMacro) {
        StatementVisitor.super.visit(createMacro);
    }

    @Override
    public <S> Void visit(CreateExtensionRepository createExtensionRepository, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public void visit(CreateExtensionRepository createExtensionRepository) {
        StatementVisitor.super.visit(createExtensionRepository);
    }

    @Override
    public void visit(LoadDataStatement loadDataStatement) {
        StatementVisitor.super.visit(loadDataStatement);
    }

    @Override
    public void visit(MySqlLoadDataStatement loadData) {
        StatementVisitor.super.visit(loadData);
    }

    @Override
    public <S> Void visit(PurgeStatement purgeStatement, S context) {
        if (purgeStatement.getPurgeObjectType() == PurgeObjectType.TABLE) {
            ((Table) purgeStatement.getObject()).accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(PurgeStatement purgeStatement) {
        StatementVisitor.super.visit(purgeStatement);
    }

    @Override
    public <S> Void visit(AlterSystemStatement alterSystemStatement, S context) {
        // no tables involved in this statement
        return null;
    }

    @Override
    public void visit(AlterSystemStatement alterSystemStatement) {
        StatementVisitor.super.visit(alterSystemStatement);
    }

    @Override
    public <S> Void visit(UnsupportedStatement unsupportedStatement, S context) {
        // its tokens are not modelled, so the tables it names are unknown
        throwUnsupported(unsupportedStatement);
        return null;
    }

    @Override
    public void visit(UnsupportedStatement unsupportedStatement) {
        StatementVisitor.super.visit(unsupportedStatement);
    }

    @Override
    public <S> Void visit(GeometryDistance geometryDistance, S context) {
        visitBinaryExpression(geometryDistance);
        return null;
    }

    @Override
    public <S> Void visit(Import imprt, S context) {
        throwUnsupported(imprt);
        return null;
    }

    @Override
    public void visit(Import imprt) {
        StatementVisitor.super.visit(imprt);
    }

    @Override
    public <S> Void visit(Export export, S context) {
        throwUnsupported(export);
        return null;
    }

    @Override
    public void visit(Export export) {
        StatementVisitor.super.visit(export);
    }

    @Override
    public <S> Void visit(LockStatement lock, S context) {
        for (LockStatement.Target target : lock.getTargets()) {
            target.getTable().accept(this, context);
        }
        return null;
    }

    @Override
    public void visit(LockStatement lock) {
        StatementVisitor.super.visit(lock);
    }

    @Override
    public <S> Void visit(UnlockStatement unlock, S context) {
        // UNLOCK TABLES releases every table lock of the session without naming a table
        return null;
    }

    @Override
    public <S> Void visit(BackupLockStatement backupLock, S context) {
        return null;
    }

    @Override
    public <S> Void visit(ChangeReplicationSourceStatement changeReplicationSource, S context) {
        return null;
    }

    @Override
    public <S> Void visit(ChangeReplicationFilterStatement changeReplicationFilter, S context) {
        // the tables that REPLICATE_DO_TABLE and REPLICATE_IGNORE_TABLE name
        for (ReplicationFilter filter : changeReplicationFilter.getFilters()) {
            filter.getTables().forEach(table -> table.accept(this, context));
        }
        return null;
    }

    @Override
    public <S> Void visit(StartReplicaStatement startReplica, S context) {
        return null;
    }

    @Override
    public <S> Void visit(StopReplicaStatement stopReplica, S context) {
        return null;
    }

    @Override
    public <S> Void visit(ResetReplicationStatement resetReplication, S context) {
        return null;
    }

    @Override
    public <S> Void visit(DeclareCursorStatement declareCursor, S context) {
        if (declareCursor.getQuery() != null) {
            visit(declareCursor.getQuery(), context);
        }
        return null;
    }

    @Override
    public <S> Void visit(FetchCursorStatement fetchCursor, S context) {
        // FETCH and MOVE name a cursor, not a table
        return null;
    }

    @Override
    public <S> Void visit(CloseCursorStatement closeCursor, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreatePolicy createPolicy, S context) {
        if (createPolicy.getTable() != null) {
            visit(createPolicy.getTable(), context);
        }

        // Visit USING expression to find tables in subqueries
        if (createPolicy.getUsingExpression() != null) {
            createPolicy.getUsingExpression().accept(this, context);
        }

        // Visit WITH CHECK expression to find tables in subqueries
        if (createPolicy.getWithCheckExpression() != null) {
            createPolicy.getWithCheckExpression().accept(this, context);
        }

        return null;
    }

    @Override
    public void visit(CreatePolicy createPolicy) {
        StatementVisitor.super.visit(createPolicy);
    }

    @Override
    public <S> Void visit(CreateRole statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterSchema statement, S context) {
        // Schema and owner names do not refer to tables.
        return null;
    }

    @Override
    public <S> Void visit(AlterRole statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(Revoke statement, S context) {
        statement.getClause().visit(t -> t.accept(this, context), e -> e.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(AlterDefaultPrivileges statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateType statement, S context) {

        return null;
    }

    @Override
    public <S> Void visit(AlterType statement, S context) {

        return null;
    }

    @Override
    public <S> Void visit(CreateDomain statement, S context) {
        if (statement.getDefaultExpression() != null) {
            statement.getDefaultExpression().accept(this, context);
        }
        statement.getConstraints().forEach(constraint -> {
            if (constraint.getExpression() != null) {
                constraint.getExpression().accept(this, context);
            }
        });
        return null;
    }

    @Override
    public <S> Void visit(AlterDomain statement, S context) {
        if (statement.getDefaultExpression() != null) {
            statement.getDefaultExpression().accept(this, context);
        }
        if (statement.getConstraint() != null
                && statement.getConstraint().getExpression() != null) {
            statement.getConstraint().getExpression().accept(this, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(CreateExtension statement, S context) {

        return null;
    }

    @Override
    public <S> Void visit(AlterExtension statement, S context) {
        if (statement.getMember() != null && statement.getMember().isTable()) {
            visit(new Table(statement.getMember().getName()), context);
        }
        return null;
    }

    @Override
    public <S> Void visit(CreatePublication statement, S context) {
        statement.getTargets().forEach(target -> target.visit(
                table -> table.accept(this, context),
                expression -> expression.accept(this, context)));
        return null;
    }

    @Override
    public <S> Void visit(AlterPublication statement, S context) {
        statement.getTargets().forEach(target -> target.visit(
                table -> table.accept(this, context),
                expression -> expression.accept(this, context)));
        return null;
    }

    @Override
    public <S> Void visit(CreateSubscription statement, S context) {

        return null;
    }

    @Override
    public <S> Void visit(AlterSubscription statement, S context) {

        return null;
    }

    @Override
    public <S> Void visit(OracleBlock block, S context) {
        block.visitChildren(expression -> expression.accept(this, context),
                statement -> statement.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(OracleAssignment assignment, S context) {
        assignment.getValue().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(OracleNullStatement statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterRelation statement, S context) {
        if (statement.getObjectType() != AlterRelation.ObjectType.INDEX) {
            visit(statement.getRelation(), context);
        }
        statement.getActions().forEach(action -> {
            action.visitExpressions(expression -> expression.accept(this, context));
            action.visitTables(table -> visit(table, context));
        });
        return null;
    }

    @Override
    public <S> Void visit(AlterDatabase statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterTablespaceMove statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateTablespace statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(CreateSpatialReferenceSystem statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterInstance statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterTablespace statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(AlterPolicy statement, S context) {
        visit(statement.getTable(), context);
        statement.getOptions().visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(DropPolicy statement, S context) {
        visit(statement.getTable(), context);
        return null;
    }

    @Override
    public <S> Void visit(CreateStatistics statement, S context) {
        visit(statement.getTable(), context);
        statement.getExpressions().accept(this, context);
        return null;
    }

    @Override
    public <S> Void visit(AlterStatistics statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateForeignDataWrapper statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(AlterForeignDataWrapper statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(CreateServer statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(AlterServer statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(CreateUserMapping statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(AlterUserMapping statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(ImportForeignSchema statement, S context) {
        // LIMIT TO and EXCEPT name tables of the remote schema, not relations of this database.
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(DropUserMapping statement, S context) {
        // User and server names do not refer to tables.
        return null;
    }

    @Override
    public <S> Void visit(CreateAccessMethod statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateTextSearchConfiguration statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterTextSearchConfiguration statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateRule statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        statement.visitTables(table -> visit(table, context));
        statement.getActions().forEach(action -> action.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(NotifyStatement statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(ListenStatement listen, S context) {
        // a notification channel is no table
        return null;
    }

    @Override
    public <S> Void visit(DiscardStatement discard, S context) {
        // DISCARD TEMP drops the temporary tables of the session without naming one
        return null;
    }

    @Override
    public <S> Void visit(CreateCollation statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(AlterCollation statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterRoutine statement, S context) {
        statement.visitExpressions(expression -> expression.accept(this, context));
        return null;
    }

    @Override
    public <S> Void visit(AlterTrigger statement, S context) {
        visit(statement.getTable(), context);
        return null;
    }

    @Override
    public <S> Void visit(AlterRule statement, S context) {
        visit(statement.getTable(), context);
        return null;
    }

    @Override
    public <S> Void visit(CreateCast statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateOperator statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateTransform statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateOperatorClass statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateConversion statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateOperatorFamily statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterConversion statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateAggregate statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterOperator statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterOperatorClass statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterOperatorFamily statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterAggregate statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateLanguage statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterLanguage statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterLargeObject statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateTextSearchDictionary statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterTextSearchDictionary statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateTextSearchParser statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterTextSearchParser statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(CreateTextSearchTemplate statement, S context) {
        return null;
    }

    @Override
    public <S> Void visit(AlterTextSearchTemplate statement, S context) {
        return null;
    }
}

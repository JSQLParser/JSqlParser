/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.AnalyticExpression;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.expression.ExpressionVisitorAdapter;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.NextValExpression;
import net.sf.jsqlparser.expression.TranscodingFunction;
import net.sf.jsqlparser.expression.VariableAssignment;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.AlterOperation;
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
import net.sf.jsqlparser.statement.create.extension.CreateExtension;
import net.sf.jsqlparser.statement.create.extension.CreateExtensionRepository;
import net.sf.jsqlparser.statement.create.fdw.CreateForeignDataWrapper;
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
import net.sf.jsqlparser.statement.create.subscription.SubscriptionOption;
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
import net.sf.jsqlparser.statement.drop.Drop;
import net.sf.jsqlparser.statement.drop.DropPolicy;
import net.sf.jsqlparser.statement.drop.DropUserMapping;
import net.sf.jsqlparser.statement.execute.Execute;
import net.sf.jsqlparser.statement.export.Export;
import net.sf.jsqlparser.statement.foreign.ImportForeignSchema;
import net.sf.jsqlparser.statement.export.ExportDataStatement;
import net.sf.jsqlparser.statement.grant.AlterDefaultPrivileges;
import net.sf.jsqlparser.statement.grant.Grant;
import net.sf.jsqlparser.statement.grant.Revoke;
import net.sf.jsqlparser.statement.imprt.Import;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.insert.InsertBulk;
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
import net.sf.jsqlparser.statement.replication.ResetReplicationStatement;
import net.sf.jsqlparser.statement.replication.StartReplicaStatement;
import net.sf.jsqlparser.statement.replication.StopReplicaStatement;
import net.sf.jsqlparser.statement.maintenance.CheckpointStatement;
import net.sf.jsqlparser.statement.maintenance.ClusterStatement;
import net.sf.jsqlparser.statement.maintenance.VacuumStatement;
import net.sf.jsqlparser.statement.merge.Merge;
import net.sf.jsqlparser.statement.notify.ListenStatement;
import net.sf.jsqlparser.statement.oracle.OracleAssignment;
import net.sf.jsqlparser.statement.oracle.OracleBlock;
import net.sf.jsqlparser.statement.oracle.OracleNullStatement;
import net.sf.jsqlparser.statement.piped.FromQuery;
import net.sf.jsqlparser.statement.refresh.RefreshMaterializedViewStatement;
import net.sf.jsqlparser.statement.reindex.Reindex;
import net.sf.jsqlparser.statement.resourcegroup.AlterResourceGroup;
import net.sf.jsqlparser.statement.resourcegroup.CreateResourceGroup;
import net.sf.jsqlparser.statement.resourcegroup.SetResourceGroup;
import net.sf.jsqlparser.statement.securitylabel.SecurityLabel;
import net.sf.jsqlparser.statement.role.AlterRole;
import net.sf.jsqlparser.statement.role.CreateRole;
import net.sf.jsqlparser.statement.role.ReassignOwned;
import net.sf.jsqlparser.statement.select.DataChangeTable;
import net.sf.jsqlparser.statement.select.FromItemVisitor;
import net.sf.jsqlparser.statement.select.FromItemVisitorAdapter;
import net.sf.jsqlparser.statement.select.MySqlSelectIntoClause;
import net.sf.jsqlparser.statement.select.PivotVisitor;
import net.sf.jsqlparser.statement.select.PivotVisitorAdapter;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.SelectItemVisitor;
import net.sf.jsqlparser.statement.select.SelectItemVisitorAdapter;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.statement.select.SelectVisitorAdapter;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.TableStatement;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.statement.show.MySqlShowStatement;
import net.sf.jsqlparser.statement.show.ShowCreateStatement;
import net.sf.jsqlparser.statement.show.ShowFilter;
import net.sf.jsqlparser.statement.show.ShowIndexStatement;
import net.sf.jsqlparser.statement.show.ShowTableStatusStatement;
import net.sf.jsqlparser.statement.show.ShowTablesStatement;
import net.sf.jsqlparser.statement.truncate.Truncate;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.statement.upsert.Upsert;

/**
 * Derives a {@link StatementFeatures} verdict from a statement tree.
 *
 * <p>
 * Built on the existing adapter chain rather than on a hand-written traversal: only the nodes that
 * <em>contribute</em> a feature are overridden, everything else is inherited from
 * {@link StatementVisitorAdapter} / {@link SelectVisitorAdapter} / {@link ExpressionVisitorAdapter}
 * / {@link FromItemVisitorAdapter}.
 *
 * <h2>Why a top-level flag and not a flag union</h2>
 *
 * {@code RETURNS_RESULT_SET} is a property of the statement's own result position, not of whatever
 * happens to appear somewhere in the tree:
 *
 * <pre>
 *   SELECT * FROM t                                        RETURNS_RESULT_SET, READS_DATA
 *   INSERT INTO x SELECT * FROM t                          READS_DATA, MODIFIES_DATA  (no result set)
 *   DELETE FROM t RETURNING *                              RETURNS_RESULT_SET, MODIFIES_DATA
 *   WITH c AS (DELETE FROM t RETURNING *) SELECT * FROM c  RETURNS_RESULT_SET, MODIFIES_DATA
 *   INSERT INTO x WITH c AS (DELETE .. RETURNING *) SELECT MODIFIES_DATA            (no result set)
 * </pre>
 *
 * The first statement visit claims the top level; every nested statement - reached through a
 * data-modifying CTE, a subquery or an IF block - finds it already claimed and can therefore
 * contribute {@code MODIFIES_DATA} but never {@code RETURNS_RESULT_SET}.
 *
 * <h2>Two upstream defects this class works around</h2>
 *
 * <ol>
 * <li>{@code SelectVisitorAdapter#visit(WithItem)} calls {@code withItem.getSelect()}, an unchecked
 * cast to {@code ParenthesedSelect}. A data-modifying CTE reached through the <em>select</em> path
 * - i.e. from a subquery, via {@code ExpressionVisitorAdapter#visit(Select)} - throws
 * ClassCastException. {@link FeatureSelectVisitor} routes through {@code getParenthesedStatement()}
 * instead. Worth fixing in the adapter itself.</li>
 * <li>{@code StatementVisitorAdapter#visit(Delete)} never calls {@code visitReturningClause},
 * unlike its Insert and Update counterparts, so expressions in {@code DELETE .. RETURNING f(x)} are
 * not traversed. Walked explicitly here.</li>
 * </ol>
 */
@SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.TooManyMethods", "PMD.ExcessiveImports"})
public class StatementFeatureVisitor extends StatementVisitorAdapter<Void> {

    /**
     * ALTER TABLE actions that delete, swap or replace the rows of a table or partition. Like
     * TRUNCATE and DROP they carry MODIFIES_DATA as well as MODIFIES_SCHEMA.
     */
    private static final Set<AlterOperation> ALTER_ACTIONS_MODIFYING_DATA =
            EnumSet.of(AlterOperation.DROP_PARTITION, AlterOperation.TRUNCATE_PARTITION,
                    AlterOperation.EXCHANGE_PARTITION, AlterOperation.DISCARD_PARTITION,
                    AlterOperation.DISCARD_TABLESPACE, AlterOperation.IMPORT_PARTITION,
                    AlterOperation.IMPORT_TABLESPACE);

    /** Pragmas that write the database, its header or a file, not just the session. */
    private static final Set<String> WRITING_PRAGMAS = Set.of("user_version", "application_id",
            "schema_version", "encoding", "journal_mode", "page_size", "auto_vacuum",
            "wal_checkpoint", "optimize", "shrink_memory", "incremental_vacuum", "vacuum_into",
            "force_checkpoint", "checkpoint", "writable_schema");

    private final Analysis analysis;

    // ---- construction -----------------------------------------------------------------------

    private StatementFeatureVisitor(Analysis analysis) {
        super(wire(analysis));
        this.analysis = analysis;
        analysis.statements = this;
    }

    /**
     * Builds the mutually recursive visitor chain. The cycle (expression -&gt; select -&gt; from
     * item -&gt; expression) is closed after construction through the adapters' setters, because
     * neither adapter can be handed a reference to something not yet constructed.
     */
    private static SelectVisitorAdapter<Void> wire(Analysis analysis) {
        FeatureExpressionVisitor expressions = new FeatureExpressionVisitor(analysis);
        FromItemVisitorAdapter<Void> fromItems = new FromItemVisitorAdapter<>();

        FeatureSelectVisitor selects = new FeatureSelectVisitor(analysis, expressions,
                new PivotVisitorAdapter<>(expressions),
                new SelectItemVisitorAdapter<>(expressions), fromItems);

        expressions.setSelectVisitor(selects);
        fromItems.setSelectVisitor((SelectVisitor<Void>) selects).setExpressionVisitor(expressions);

        analysis.expressions = expressions;
        analysis.selects = selects;
        return selects;
    }

    public static StatementFeatures analyse(Statement statement) {
        return analyse(statement, name -> false);
    }

    /**
     * @param pureFunctions names (lower case) the caller can prove side-effect free, e.g. from
     *        {@code pg_proc.provolatile} or a static allow-list. Anything not proven pure leaves
     *        {@code MODIFIES_DATA} in the <em>possible</em> set.
     */
    public static StatementFeatures analyse(Statement statement, Predicate<String> pureFunctions) {
        Analysis analysis = new Analysis(pureFunctions);
        StatementFeatureVisitor visitor = new StatementFeatureVisitor(analysis);
        statement.accept(visitor, null);
        analysis.failLoudIfSilent();
        return new StatementFeatures(analysis.certain, analysis.uncertain, analysis.unresolved);
    }

    public static StatementFeatures analyse(String sql) throws JSQLParserException {
        return analyse(CCJSqlParserUtil.parse(sql));
    }

    /**
     * Aggregate verdict over a whole script.
     *
     * <p>
     * {@link Statements} is an {@code ArrayList<Statement>}, not a {@link Statement}, so it cannot
     * go through {@link #analyse(Statement)} and has no {@code getFeatures()} default method -
     * hence this overload.
     *
     * <p>
     * <b>Read the result as a union, and only for guard purposes.</b> Each statement in the script
     * claims its own result position, so {@code UPDATE ..; SELECT ..;} yields both
     * {@code MODIFIES_DATA} and {@code RETURNS_RESULT_SET} - which is the right answer for "may
     * this script write?" and a meaningless one for "executeQuery or executeUpdate?", since the
     * union says nothing about <em>which</em> statement returns rows. Dispatchers want
     * {@link #analyseEach(Statements)}.
     */
    public static StatementFeatures analyse(Statements statements) {
        return analyse(statements, name -> false);
    }

    public static StatementFeatures analyse(Statements statements,
            Predicate<String> pureFunctions) {
        Analysis analysis = new Analysis(pureFunctions);
        StatementFeatureVisitor visitor = new StatementFeatureVisitor(analysis);
        statements.accept(visitor, null);
        analysis.failLoudIfSilent();
        return new StatementFeatures(analysis.certain, analysis.uncertain, analysis.unresolved);
    }

    /**
     * One verdict per statement, in script order. This is what a dispatcher needs: it answers "does
     * statement <i>n</i> return rows?" instead of "does anything in here return rows?". Each
     * statement is analysed independently, so no feature leaks between them.
     */
    public static List<StatementFeatures> analyseEach(Statements statements) {
        return analyseEach(statements, name -> false);
    }

    public static List<StatementFeatures> analyseEach(Statements statements,
            Predicate<String> pureFunctions) {
        List<StatementFeatures> perStatement = new ArrayList<>(statements.size());
        for (Statement statement : statements) {
            perStatement.add(analyse(statement, pureFunctions));
        }
        return perStatement;
    }

    // ---- shared state -----------------------------------------------------------------------

    /**
     * The {@code S context} argument cannot carry this state:
     * {@code StatementVisitorAdapter#visit(Insert)} passes a hardcoded {@code null} context down to
     * the select visitor, so anything threaded through the context is lost at exactly the node that
     * matters most.
     */
    static final class Analysis {
        final EnumSet<StmtFeature> certain = EnumSet.noneOf(StmtFeature.class);
        final EnumSet<StmtFeature> uncertain = EnumSet.noneOf(StmtFeature.class);
        final Set<String> unresolved = new LinkedHashSet<>();
        final Predicate<String> pureFunctions;

        StatementVisitor<Void> statements;
        ExpressionVisitor<Void> expressions;
        SelectVisitor<Void> selects;

        private boolean topLevelClaimed;
        private int readsSuppressed;

        Analysis(Predicate<String> pureFunctions) {
            this.pureFunctions = pureFunctions;
        }

        /** True exactly once per top-level statement; false for everything nested. */
        boolean claimTopLevel() {
            if (topLevelClaimed) {
                return false;
            }
            topLevelClaimed = true;
            return true;
        }

        void releaseTopLevel() {
            topLevelClaimed = false;
        }

        void certain(StmtFeature... features) {
            for (StmtFeature feature : features) {
                if (feature == StmtFeature.READS_DATA && readsSuppressed > 0) {
                    continue;
                }
                certain.add(feature);
            }
        }

        void possible(StmtFeature... features) {
            for (StmtFeature feature : features) {
                uncertain.add(feature);
            }
        }

        void unresolved(String reference) {
            unresolved.add(reference.toLowerCase(Locale.ROOT));
        }

        /** A view definition references tables without reading them. */
        void suppressReads(Runnable body) {
            readsSuppressed++;
            try {
                body.run();
            } finally {
                readsSuppressed--;
            }
        }

        void opaque(String reference) {
            opaque();
            unresolved(reference);
        }

        void opaque() {
            certain.add(StmtFeature.OPAQUE);
            uncertain.addAll(EnumSet.of(StmtFeature.READS_DATA, StmtFeature.RETURNS_RESULT_SET,
                    StmtFeature.MODIFIES_DATA, StmtFeature.MODIFIES_SCHEMA));
        }

        /**
         * A statement that contributed nothing was not classified - almost certainly a statement
         * type added to the grammar after this visitor was written, whose inherited adapter method
         * silently returns null. Degrade loudly, never to "harmless". This is what replaces a
         * hand-maintained type table; the price is that a genuinely inert statement is also
         * reported opaque, which is the right direction to be wrong in.
         */
        void failLoudIfSilent() {
            if (certain.isEmpty()) {
                opaque();
            }
        }
    }

    // ---- result-producing clauses -----------------------------------------------------------

    /**
     * RETURNING always ships rows to the client. So does OUTPUT - unless the rows are redirected,
     * which the grammar allows in two ways:
     *
     * <pre>
     *   OUTPUT DELETED.*                    -&gt; rows go to the client
     *   OUTPUT DELETED.id INTO audit        -&gt; rows go to a table       (getOutputTable())
     *   OUTPUT DELETED.id INTO @MyTableVar  -&gt; rows go to a table variable (getTableVariable())
     * </pre>
     *
     * Both redirections have to be checked. {@code OutputClause()} in the grammar is
     * {@code <K_INTO> ( UserVariable() | Table() )}, so the table-variable form leaves
     * {@code getOutputTable()} null - testing only that one would report
     * {@code OUTPUT .. INTO @MyTableVar} as returning a result set, which it does not.
     */
    private void resultClauses(boolean topLevel, ReturningClause returning, OutputClause output) {
        if (!topLevel) {
            return;
        }
        if (returning != null && !returning.isEmpty()) {
            analysis.certain(StmtFeature.RETURNS_RESULT_SET);
        }
        if (output != null && output.getSelectItemList() != null
                && output.getOutputTable() == null && output.getTableVariable() == null) {
            analysis.certain(StmtFeature.RETURNS_RESULT_SET);
        }
        if (output != null && (output.getOutputTable() != null
                || output.getTableVariable() != null)) {
            // OUTPUT .. INTO <table> writes rows somewhere else
            analysis.certain(StmtFeature.MODIFIES_DATA);
        }
    }

    /** Works around defect (2): the adapter does not walk DELETE's RETURNING expressions. */
    private void walkReturning(ReturningClause returning) {
        if (returning == null) {
            return;
        }
        for (SelectItem<?> item : returning) {
            Expression expression = item.getExpression();
            if (expression != null) {
                expression.accept(analysis.expressions, null);
            }
        }
    }

    // ---- DML --------------------------------------------------------------------------------

    @Override
    public <S> Void visit(Select select, S context) {
        if (analysis.claimTopLevel()) {
            analysis.certain(StmtFeature.RETURNS_RESULT_SET);
        }
        // READS_DATA is decided in FeatureSelectVisitor - "SELECT 1" reads nothing.
        return super.visit(select, context);
    }

    @Override
    public <S> Void visit(Insert insert, S context) {
        boolean topLevel = analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA);
        resultClauses(topLevel, insert.getReturningClause(), insert.getOutputClause());
        if (insert.getSelect() != null) {
            analysis.certain(StmtFeature.READS_DATA);
        }
        return super.visit(insert, context);
    }

    @Override
    public <S> Void visit(InsertBulk statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA);
        return super.visit(statement, context);
    }

    @Override
    public <S> Void visit(Update update, S context) {
        boolean topLevel = analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA);
        resultClauses(topLevel, update.getReturningClause(), update.getOutputClause());
        return super.visit(update, context);
    }

    @Override
    public <S> Void visit(Delete delete, S context) {
        boolean topLevel = analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA);
        resultClauses(topLevel, delete.getReturningClause(), delete.getOutputClause());
        super.visit(delete, context);
        walkReturning(delete.getReturningClause());
        return null;
    }

    @Override
    public <S> Void visit(Merge merge, S context) {
        boolean topLevel = analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA, StmtFeature.READS_DATA);
        resultClauses(topLevel, null, merge.getOutputClause());
        return super.visit(merge, context);
    }

    @Override
    public <S> Void visit(Upsert upsert, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA);
        if (upsert.getSelect() != null) {
            analysis.certain(StmtFeature.READS_DATA);
            upsert.getSelect().accept(analysis.selects, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(Import imprt, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(Export export, S context) {
        analysis.claimTopLevel();
        // writes the rows to a file or into a table of another database, like EXPORT DATA
        analysis.certain(StmtFeature.READS_DATA, StmtFeature.MODIFIES_DATA);
        if (export.getSelect() != null) {
            export.getSelect().accept(analysis.selects, context);
        }
        return null;
    }

    // ---- DDL --------------------------------------------------------------------------------

    @Override
    public <S> Void visit(CreateTable createTable, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        if (createTable.getSelect() != null) {
            // CTAS reads; it does not return a result set - the top level is already claimed
            analysis.certain(StmtFeature.READS_DATA);
        }
        return super.visit(createTable, context);
    }

    @Override
    public <S> Void visit(CreateView createView, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        if (createView.isMaterialized() && !Boolean.FALSE.equals(createView.getWithData())) {
            if (createView.getSelect() != null) {
                createView.getSelect().accept(analysis.selects, context);
            }
        } else {
            analysis.suppressReads(() -> {
                if (createView.getSelect() != null) {
                    createView.getSelect().accept(analysis.selects, null);
                }
            });
        }
        return null;
    }

    @Override
    public <S> Void visit(AlterView alterView, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        analysis.suppressReads(() -> {
            if (alterView.getSelect() != null) {
                alterView.getSelect().accept(analysis.selects, null);
            }
        });
        return null;
    }

    @Override
    public <S> Void visit(RefreshMaterializedViewStatement materializedView, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA, StmtFeature.MODIFIES_DATA,
                StmtFeature.READS_DATA);
        return null;
    }

    @Override
    public <S> Void visit(Truncate truncate, S context) {
        analysis.claimTopLevel();
        // DDL in most engines (implicit commit, no row triggers) but it destroys rows:
        // a read-only guard must see MODIFIES_DATA here
        analysis.certain(StmtFeature.MODIFIES_SCHEMA, StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(Drop drop, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA, StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(ReassignOwned statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(PragmaStatement pragmaStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        // Some pragmas write the database header, checkpoint the WAL or write a
        // file (PRAGMA user_version = 5, PRAGMA wal_checkpoint(TRUNCATE),
        // PRAGMA vacuum_into('x.db')); they are not session-only.
        String name = pragmaStatement.getName() == null ? ""
                : pragmaStatement.getName().toLowerCase(Locale.ROOT);
        if (WRITING_PRAGMAS.contains(name)) {
            analysis.possible(StmtFeature.MODIFIES_DATA);
        }
        if (pragmaStatement.getValue() != null) {
            pragmaStatement.getValue().accept(analysis.expressions, context);
        }
        if (pragmaStatement.getParameters() != null) {
            for (Expression parameter : pragmaStatement.getParameters()) {
                parameter.accept(analysis.expressions, context);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(AssertStatement assertStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.READS_DATA);
        assertStatement.getExpression().accept(analysis.expressions, context);
        return null;
    }

    @Override
    public <S> Void visit(ExtensionStatement extensionStatement, S context) {
        // INSTALL downloads and LOAD loads extension code into the server;
        // what that code does is not knowable from the grammar.
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.opaque(String.valueOf(extensionStatement.getExtensionName()));
        return null;
    }

    @Override
    public <S> Void visit(PluginStatement statement, S context) {
        // INSTALL PLUGIN / COMPONENT loads server code from a library;
        // what that code does is not knowable from the grammar.
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.opaque(String.valueOf(statement.getPluginName()));
        return null;
    }

    @Override
    public <S> Void visit(AttachStatement attachStatement, S context) {
        // ATTACH creates the database file when it does not exist and makes
        // another database writable through this connection.
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.MODIFIES_DATA, StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(DetachStatement detachStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        return null;
    }

    @Override
    public <S> Void visit(ConnectStatement connectStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        return null;
    }

    @Override
    public <S> Void visit(DisconnectStatement disconnectStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        return null;
    }

    @Override
    public <S> Void visit(PrepareStatement prepareStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        return null;
    }

    @Override
    public <S> Void visit(DeallocateStatement deallocateStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        return null;
    }

    @Override
    public <S> Void visit(CopyStatement copyStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.READS_DATA, StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(ExportDataStatement exportDataStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.READS_DATA, StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(CreateMacro createMacro, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(CreateExtensionRepository createExtensionRepository, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(LoadDataStatement loadDataStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(MySqlLoadDataStatement loadData, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_DATA);
        return super.visit(loadData, context);
    }

    @Override
    public <S> Void visit(PurgeStatement purgeStatement, S context) {
        if (purgeStatement.getLogBound() != null) {
            // PURGE BINARY LOGS deletes server files
            analysis.claimTopLevel();
            analysis.certain(StmtFeature.MODIFIES_SESSION);
            analysis.possible(StmtFeature.MODIFIES_DATA);
            return null;
        }
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA, StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(Alter alter, S context) {
        schemaOnly();
        if (alter.getAlterExpressions() == null) {
            return null;
        }
        for (AlterExpression action : alter.getAlterExpressions()) {
            AlterOperation operation = action.getOperation();
            if (ALTER_ACTIONS_MODIFYING_DATA.contains(operation)) {
                analysis.certain(StmtFeature.MODIFIES_DATA);
            } else if (operation == AlterOperation.REPAIR_PARTITION) {
                // like REPAIR TABLE, it may rewrite or discard rows
                analysis.possible(StmtFeature.MODIFIES_DATA);
            } else if (operation == AlterOperation.UNSPECIFIC) {
                // an action the grammar does not model is kept as raw tokens and may write
                // rows, e.g. ClickHouse's ALTER TABLE t DELETE WHERE ..
                analysis.possible(StmtFeature.MODIFIES_DATA);
                analysis.unresolved("unsupported");
            }
        }
        // DEFAULT, CHECK and USING expressions are evaluated against the existing rows
        return super.visit(alter, context);
    }

    @Override
    public <S> Void visit(CreateIndex createIndex, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateSchema createSchema, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateDatabase createDatabase, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateSequence createSequence, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterSequence alterSequence, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateSynonym createSynonym, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreatePolicy createPolicy, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(RenameTableStatement renameTableStatement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(Comment comment, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(Grant grant, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(Analyze analyze, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA, StmtFeature.READS_DATA); // rewrites
                                                                               // statistics
        return null;
    }

    @Override
    public <S> Void visit(TableMaintenanceStatement statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.READS_DATA, StmtFeature.RETURNS_RESULT_SET);
        if (statement.getOperation() == TableMaintenanceStatement.Operation.OPTIMIZE
                || statement.getOperation() == TableMaintenanceStatement.Operation.REPAIR) {
            // OPTIMIZE rebuilds table storage; REPAIR may also rewrite or discard rows
            analysis.certain(StmtFeature.MODIFIES_SCHEMA);
            if (statement.getOperation() == TableMaintenanceStatement.Operation.REPAIR) {
                analysis.possible(StmtFeature.MODIFIES_DATA);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(FlushStatement flush, S context) {
        // a server operation like ALTER SYSTEM FLUSH; WITH READ LOCK and FOR EXPORT also lock
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        if (flush.getTableLock() != null) {
            analysis.certain(StmtFeature.MODIFIES_TRANSACTION);
        }
        return null;
    }

    @Override
    public <S> Void visit(KillStatement kill, S context) {
        // ends another session or its statement, like ALTER SYSTEM KILL SESSION
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        return null;
    }

    @Override
    public <S> Void visit(HandlerStatement handler, S context) {
        if (handler.getAction() != HandlerStatement.Action.READ) {
            // OPEN and CLOSE change the handlers of the session
            analysis.claimTopLevel();
            analysis.certain(StmtFeature.MODIFIES_SESSION);
            return null;
        }
        if (analysis.claimTopLevel()) {
            analysis.certain(StmtFeature.RETURNS_RESULT_SET);
        }
        analysis.certain(StmtFeature.READS_DATA);
        return super.visit(handler, context);
    }

    @Override
    public <S> Void visit(VacuumStatement vacuum, S context) {
        // reclaims storage and, with ANALYZE, rewrites statistics; FULL rewrites the tables
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA, StmtFeature.READS_DATA);
        return null;
    }

    @Override
    public <S> Void visit(ClusterStatement cluster, S context) {
        // rewrites the table in index order
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA, StmtFeature.READS_DATA);
        return null;
    }

    @Override
    public <S> Void visit(CheckpointStatement checkpoint, S context) {
        // a server operation like ALTER SYSTEM CHECKPOINT; no data or schema changes
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        return null;
    }

    private Void schemaOnly() {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    // ---- opaque -----------------------------------------------------------------------------

    @Override
    public <S> Void visit(Execute execute, S context) {
        analysis.claimTopLevel();
        analysis.opaque(String.valueOf(execute.getName()));
        return null;
    }

    @Override
    public <S> Void visit(DoStatement statement, S context) {
        analysis.claimTopLevel();
        if (statement.getSelectItems() == null) {
            analysis.opaque("DO");
        } else {
            // MySQL evaluates the expressions and discards their values
            statement.visitExpressions(expression -> expression.accept(analysis.expressions, null));
        }
        return null;
    }

    @Override
    public <S> Void visit(CreateFunctionalStatement createFunctionalStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        // the body is an opaque token list - nothing about it is knowable here
        analysis.possible(StmtFeature.MODIFIES_DATA, StmtFeature.READS_DATA);
        analysis.unresolved(createFunctionalStatement.getClass().getSimpleName());
        return null;
    }

    @Override
    public <S> Void visit(UnsupportedStatement unsupportedStatement, S context) {
        analysis.claimTopLevel();
        analysis.opaque("unsupported");
        return null;
    }

    @Override
    public <S> Void visit(ExplainStatement explainStatement, S context) {
        if (analysis.claimTopLevel()) {
            // MySQL's EXPLAIN ... INTO @variable stores the plan instead of returning it
            analysis.certain(explainStatement.getIntoVariable() != null
                    ? StmtFeature.MODIFIES_SESSION
                    : StmtFeature.RETURNS_RESULT_SET);
        }
        // EXPLAIN ANALYZE executes the statement. The option set is dialect-specific, so the
        // side effects of the explained statement stay in the possible set.
        analysis.possible(StmtFeature.MODIFIES_DATA, StmtFeature.READS_DATA);
        analysis.unresolved("explain");
        if (explainStatement.getStatement() != null) {
            explainStatement.getStatement().accept(this, context);
        }
        return null;
    }

    // ---- control flow -----------------------------------------------------------------------

    @Override
    public <S> Void visit(Statements statements, S context) {
        for (Statement statement : statements) {
            analysis.releaseTopLevel(); // each statement in a script has its own result position
            statement.accept(this, context);
        }
        analysis.releaseTopLevel();
        return null;
    }

    @Override
    public <S> Void visit(Block block, S context) {
        analysis.claimTopLevel();
        // Statements is itself a List<Statement>; getStatements() is deprecated
        Statements inner = block.getStatements();
        if (inner != null) {
            for (Statement statement : inner) {
                statement.accept(this, context);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(IfElseStatement ifElseStatement, S context) {
        analysis.claimTopLevel();
        // both branches contribute: this is what the statement *may* do, not what it will do
        return super.visit(ifElseStatement, context);
    }

    // ---- session / transaction --------------------------------------------------------------

    @Override
    public <S> Void visit(StartTransaction statement, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(ReleaseSavepointStatement statement, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(SetTransactionStatement statement, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(SetConstraintsStatement statement, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(PrepareTransactionStatement statement, S context) {
        return transactionOnly();
    }

    /** XA RECOVER lists the prepared transactions; the other actions control a branch. */
    @Override
    public <S> Void visit(XaStatement statement, S context) {
        return statement.getAction() == XaStatement.Action.RECOVER ? metadataOnly()
                : transactionOnly();
    }

    @Override
    public <S> Void visit(CreateResourceGroup statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterResourceGroup statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(SetResourceGroup statement, S context) {
        return sessionOnly();
    }

    @Override
    public <S> Void visit(Commit commit, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(RollbackStatement rollbackStatement, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(SavepointStatement savepointStatement, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(LockStatement lock, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(UnlockStatement unlock, S context) {
        return transactionOnly();
    }

    @Override
    public <S> Void visit(BackupLockStatement backupLock, S context) {
        return transactionOnly();
    }

    // the replication statements change server state, like ALTER SYSTEM, and no data or schema
    @Override
    public <S> Void visit(ChangeReplicationSourceStatement changeReplicationSource, S context) {
        // Replication control decides which writes are applied to this
        // server; RESET also deletes relay logs and positions.
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(ChangeReplicationFilterStatement changeReplicationFilter, S context) {
        // Replication control decides which writes are applied to this
        // server; RESET also deletes relay logs and positions.
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(StartReplicaStatement startReplica, S context) {
        // Replication control decides which writes are applied to this
        // server; RESET also deletes relay logs and positions.
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(StopReplicaStatement stopReplica, S context) {
        // Replication control decides which writes are applied to this
        // server; RESET also deletes relay logs and positions.
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.MODIFIES_DATA);
        return null;
    }

    @Override
    public <S> Void visit(ResetReplicationStatement resetReplication, S context) {
        // Replication control decides which writes are applied to this
        // server; RESET also deletes relay logs and positions.
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.MODIFIES_DATA);
        return null;
    }

    private Void transactionOnly() {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_TRANSACTION);
        return null;
    }

    @Override
    public <S> Void visit(SetStatement set, S context) {
        sessionOnly();
        // SET GLOBAL changes the server-wide default and SET PERSIST also
        // writes the persisted configuration file; @@global./@@persist.
        // assignments do the same without the scope keyword.
        SetScope scope = set.getScope();
        String setName = String.valueOf(set.getName()).toLowerCase(Locale.ROOT);
        if (scope == SetScope.GLOBAL || scope == SetScope.PERSIST
                || scope == SetScope.PERSIST_ONLY || setName.contains("@@global.")
                || setName.contains("@@persist.") || setName.equals("global")
                || setName.equals("persist") || setName.equals("persist_only")) {
            analysis.possible(StmtFeature.MODIFIES_SCHEMA);
        }
        // the assigned values are evaluated, as in SET @x = f()
        return super.visit(set, context);
    }

    @Override
    public <S> Void visit(ResetStatement reset, S context) {
        sessionOnly();
        // RESET PERSIST deletes persisted configuration
        if (reset.isPersist() || "persist".equalsIgnoreCase(reset.getName())) {
            analysis.possible(StmtFeature.MODIFIES_SCHEMA);
        }
        return null;
    }

    @Override
    public <S> Void visit(SetIdentityInsertStatement statement, S context) {
        return sessionOnly();
    }

    @Override
    public <S> Void visit(SetRoleStatement statement, S context) {
        return sessionOnly();
    }

    @Override
    public <S> Void visit(UseStatement use, S context) {
        return sessionOnly();
    }

    @Override
    public <S> Void visit(SessionStatement sessionStatement, S context) {
        return sessionOnly();
    }

    @Override
    public <S> Void visit(AlterSession alterSession, S context) {
        return sessionOnly();
    }

    @Override
    public <S> Void visit(DeclareStatement declareStatement, S context) {
        sessionOnly();
        // the initial values are evaluated, as in DECLARE @x INT = f()
        for (DeclareStatement.TypeDefExpr typeDefExpr : declareStatement.getTypeDefExprList()) {
            if (typeDefExpr.getDefaultExpr() != null) {
                typeDefExpr.getDefaultExpr().accept(analysis.expressions, context);
            }
        }
        return null;
    }

    @Override
    public <S> Void visit(ListenStatement listen, S context) {
        return sessionOnly();
    }

    @Override
    public <S> Void visit(DiscardStatement discard, S context) {
        sessionOnly();
        if (discard.isDroppingTemporaryTables()) {
            // the temporary tables of the session, if it has any
            analysis.possible(StmtFeature.MODIFIES_SCHEMA);
        }
        return null;
    }

    @Override
    public <S> Void visit(DeclareCursorStatement declareCursor, S context) {
        // opens a cursor of the session over its query, which reads as the cursor is fetched
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        if (declareCursor.getQuery() != null) {
            declareCursor.getQuery().accept(analysis.selects, context);
        }
        return null;
    }

    @Override
    public <S> Void visit(FetchCursorStatement fetchCursor, S context) {
        // moves the cursor and runs its query that far; only FETCH returns the rows
        if (analysis.claimTopLevel() && fetchCursor.getKind() == FetchCursorStatement.Kind.FETCH) {
            analysis.certain(StmtFeature.RETURNS_RESULT_SET);
        }
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.READS_DATA);
        return null;
    }

    @Override
    public <S> Void visit(CloseCursorStatement closeCursor, S context) {
        return sessionOnly();
    }

    @Override
    public <S> Void visit(AlterSystemStatement alterSystemStatement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    private Void sessionOnly() {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        return null;
    }

    // ---- metadata readers -------------------------------------------------------------------

    @Override
    public <S> Void visit(ShowStatement showStatement, S context) {
        return metadataOnly();
    }

    @Override
    public <S> Void visit(ShowColumnsStatement showColumnsStatement, S context) {
        return metadataOnly(showColumnsStatement.getFilter());
    }

    @Override
    public <S> Void visit(ShowIndexStatement showIndexStatement, S context) {
        metadataOnly();
        return walkShowFilter(showIndexStatement.getWhereCondition());
    }

    @Override
    public <S> Void visit(ShowTablesStatement showTables, S context) {
        return metadataOnly(showTables.getFilter());
    }

    @Override
    public <S> Void visit(ShowTableStatusStatement showTableStatus, S context) {
        return metadataOnly(showTableStatus.getFilter());
    }

    @Override
    public <S> Void visit(ShowCreateStatement showCreate, S context) {
        return metadataOnly();
    }

    @Override
    public <S> Void visit(MySqlShowStatement mySqlShow, S context) {
        return metadataOnly(mySqlShow.getFilter());
    }

    @Override
    public <S> Void visit(DescribeStatement describe, S context) {
        return metadataOnly();
    }

    /** Reads the catalogue, not the data. */
    private Void metadataOnly() {
        if (analysis.claimTopLevel()) {
            analysis.certain(StmtFeature.RETURNS_RESULT_SET);
        } else {
            analysis.certain(StmtFeature.OPAQUE); // keeps failLoudIfSilent honest when nested
        }
        return null;
    }

    private Void metadataOnly(ShowFilter filter) {
        metadataOnly();
        return walkShowFilter(filter == null ? null : filter.getExpression());
    }

    /** MySQL evaluates the LIKE or WHERE filter of a SHOW, as in SHOW TABLES WHERE f() = 0. */
    private Void walkShowFilter(Expression filter) {
        if (filter != null) {
            filter.accept(analysis.expressions, null);
        }
        return null;
    }

    // ---- nested visitors --------------------------------------------------------------------

    static final class FeatureFromItemVisitor extends FromItemVisitorAdapter<Void> {
        private final Analysis analysis;

        FeatureFromItemVisitor(Analysis analysis) {
            this.analysis = analysis;
        }

        @Override
        public <S> Void visit(DataChangeTable dataChangeTable, S context) {
            // A data-change table wraps DML in a FROM item, as in
            // SELECT * FROM FINAL TABLE (INSERT INTO t VALUES (1)). Route the
            // nested statement through the statement visitor so its effects are
            // flagged, then let the adapter walk any PIVOT or UNPIVOT.
            Statement nested = dataChangeTable.getStatement();
            if (nested != null) {
                nested.accept(analysis.statements, context);
            }
            return super.visit(dataChangeTable, context);
        }
    }

    static final class FeatureSelectVisitor extends SelectVisitorAdapter<Void> {
        private final Analysis analysis;

        FeatureSelectVisitor(Analysis analysis, ExpressionVisitor<Void> expressionVisitor,
                PivotVisitor<Void> pivotVisitor, SelectItemVisitor<Void> selectItemVisitor,
                FromItemVisitor<Void> fromItemVisitor) {
            super(expressionVisitor, pivotVisitor, selectItemVisitor, fromItemVisitor);
            this.analysis = analysis;
        }

        @Override
        public <S> Void visit(PlainSelect plainSelect, S context) {
            if (plainSelect.getFromItem() != null
                    || plainSelect.getJoins() != null && !plainSelect.getJoins().isEmpty()) {
                analysis.certain(StmtFeature.READS_DATA);
            }

            // SELECT .. INTO <table> materialises rows instead of returning them, so the
            // RETURNS_RESULT_SET claimed by the statement visit has to be withdrawn
            boolean into = plainSelect.getIntoClause() != null
                    && !plainSelect.getIntoClause().getTables().isEmpty();
            if (into) {
                analysis.certain(StmtFeature.MODIFIES_DATA, StmtFeature.MODIFIES_SCHEMA);
                analysis.certain.remove(StmtFeature.RETURNS_RESULT_SET);
            }

            MySqlSelectIntoClause mySqlInto = plainSelect.getMySqlSelectIntoClause();
            if (mySqlInto != null && mySqlInto.getType() == MySqlSelectIntoClause.Type.VARIABLES) {
                analysis.certain(StmtFeature.MODIFIES_SESSION);
                analysis.certain.remove(StmtFeature.RETURNS_RESULT_SET);
            } else if (mySqlInto != null) {
                // INTO OUTFILE / DUMPFILE writes the rows to a file on the server, like COPY .. TO
                analysis.certain(StmtFeature.MODIFIES_DATA);
                analysis.certain.remove(StmtFeature.RETURNS_RESULT_SET);
            }

            if (plainSelect.getForMode() != null) {
                // FOR UPDATE / FOR SHARE take row locks
                analysis.certain(StmtFeature.MODIFIES_TRANSACTION);
            }

            return super.visit(plainSelect, context);
        }

        @Override
        public <S> Void visit(SetOperationList setOperationList, S context) {
            if (setOperationList.getForMode() != null) {
                // FOR UPDATE / FOR SHARE take row locks
                analysis.certain(StmtFeature.MODIFIES_TRANSACTION);
            }
            return super.visit(setOperationList, context);
        }

        @Override
        public <S> Void visit(TableStatement tableStatement, S context) {
            analysis.certain(StmtFeature.READS_DATA);
            return super.visit(tableStatement, context);
        }

        /** A pipe query always starts from a FROM item, as in FROM t |> WHERE a = 1. */
        @Override
        public <S> Void visit(FromQuery fromQuery, S context) {
            analysis.certain(StmtFeature.READS_DATA);
            return super.visit(fromQuery, context);
        }

        /**
         * Replaces the inherited implementation, which casts the CTE body to ParenthesedSelect and
         * therefore throws on {@code WITH c AS (DELETE .. RETURNING *)}. Routing to the statement
         * visitor is also what makes a data-modifying CTE contribute MODIFIES_DATA.
         */
        @Override
        public <S> Void visit(WithItem<?> withItem, S context) {
            ParenthesedStatement body = withItem.getParenthesedStatement();
            if (body instanceof Statement) {
                ((Statement) body).accept(analysis.statements, context);
            }
            if (withItem.getExpression() != null) {
                withItem.getExpression().accept(new FeatureExpressionVisitor(analysis), context);
            }
            return null;
        }
    }

    static final class FeatureExpressionVisitor extends ExpressionVisitorAdapter<Void> {
        private final Analysis analysis;

        FeatureExpressionVisitor(Analysis analysis) {
            this.analysis = analysis;
        }

        /** Records unproven functions consistently across their different expression models. */
        private void analyseFunction(String functionName) {
            String name = functionName == null ? "?" : functionName.toLowerCase(Locale.ROOT);
            if (!analysis.pureFunctions.test(name)) {
                analysis.possible(StmtFeature.MODIFIES_DATA, StmtFeature.MODIFIES_SCHEMA);
                analysis.unresolved(name);
            }
        }

        @Override
        public <S> Void visit(Function function, S context) {
            analyseFunction(function.getName());
            return super.visit(function, context);
        }

        @Override
        public <S> Void visit(AnalyticExpression expression, S context) {
            analyseFunction(expression.getName());
            return super.visit(expression, context);
        }

        @Override
        public <S> Void visit(TranscodingFunction expression, S context) {
            analyseFunction(expression.getKeyword());
            return super.visit(expression, context);
        }

        /** NEXT VALUE FOR s advances the sequence, like nextval('s'). */
        @Override
        public <S> Void visit(NextValExpression nextVal, S context) {
            analyseFunction("nextval");
            return super.visit(nextVal, context);
        }

        /** So does Oracle's s.NEXTVAL, which the grammar keeps as a column. */
        @Override
        public <S> Void visit(Column column, S context) {
            if (column.getTable() != null
                    && "nextval".equalsIgnoreCase(unquote(column.getColumnName()))) {
                analyseFunction("nextval");
            }
            return super.visit(column, context);
        }

        /** Quoting does not change the pseudo-column: s."NEXTVAL" advances s too. */
        private static String unquote(String name) {
            if (name == null || name.length() < 2) {
                return name;
            }
            char first = name.charAt(0);
            char last = name.charAt(name.length() - 1);
            if (first == '"' && last == '"' || first == '`' && last == '`'
                    || first == '[' && last == ']') {
                return name.substring(1, name.length() - 1)
                        .replace(String.valueOf(first) + first, String.valueOf(first));
            }
            return name;
        }

        /** MySQL's SELECT @x := 1 assigns a session variable. */
        @Override
        public <S> Void visit(VariableAssignment variableAssignment, S context) {
            analysis.certain(StmtFeature.MODIFIES_SESSION);
            return super.visit(variableAssignment, context);
        }
    }

    @Override
    public <S> Void visit(CreateRole statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterRole statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(Revoke statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterDefaultPrivileges statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateTrigger statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateEventTrigger statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterEventTrigger statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(Reindex statement, S context) {
        analysis.claimTopLevel();
        // rebuilds index storage from the indexed rows
        analysis.certain(StmtFeature.MODIFIES_SCHEMA, StmtFeature.READS_DATA);
        return null;
    }

    @Override
    public <S> Void visit(SecurityLabel statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateType statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(AlterType statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(CreateDomain statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(AlterDomain statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        // an added CHECK constraint is evaluated against every column of the domain
        return super.visit(statement, context);
    }

    @Override
    public <S> Void visit(CreateExtension statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(AlterExtension statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(CreatePublication statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);

        return null;
    }

    @Override
    public <S> Void visit(AlterPublication statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);

        return null;
    }

    @Override
    public <S> Void visit(CreateSubscription statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        if (statement.getOptions().stream()
                .noneMatch(option -> (option.getKind() == SubscriptionOption.Kind.CONNECT
                        || option.getKind() == SubscriptionOption.Kind.ENABLED)
                        && Boolean.FALSE.equals(option.getBooleanValue()))) {
            // A subscription may start asynchronous replication; the remote contents are unknown.
            analysis.possible(StmtFeature.MODIFIES_DATA);
        }
        return null;
    }

    @Override
    public <S> Void visit(AlterSubscription statement, S context) {
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SCHEMA);
        if (statement.getAction() == AlterSubscription.Action.ENABLE
                || statement.getAction() == AlterSubscription.Action.REFRESH_PUBLICATION
                || statement.getAction() == AlterSubscription.Action.SET_PUBLICATION
                || statement.getAction() == AlterSubscription.Action.ADD_PUBLICATION
                || statement.getAction() == AlterSubscription.Action.DROP_PUBLICATION) {
            analysis.possible(StmtFeature.MODIFIES_DATA);
        }
        return null;
    }

    @Override
    public <S> Void visit(OracleBlock block, S context) {
        analysis.claimTopLevel();
        return super.visit(block, context);
    }

    @Override
    public <S> Void visit(OracleAssignment assignment, S context) {
        analysis.claimTopLevel();
        // Assignment to a local variable is not a database write.
        return super.visit(assignment, context);
    }

    @Override
    public <S> Void visit(OracleNullStatement statement, S context) {
        analysis.claimTopLevel();
        return null;
    }


    @Override
    public <S> Void visit(CreateAccessMethod statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterCollation statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterRoutine statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterTrigger statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterDatabase statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterSchema statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterStatistics statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterTablespaceMove statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateTablespace statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateSpatialReferenceSystem statement, S context) {
        return schemaOnly();
    }

    /** A server operation, like ALTER SYSTEM. */
    @Override
    public <S> Void visit(AlterInstance statement, S context) {
        // ALTER INSTANCE ROTATE INNODB MASTER KEY / DISABLE INNODB REDO_LOG
        // change server state beyond the session
        analysis.claimTopLevel();
        analysis.certain(StmtFeature.MODIFIES_SESSION);
        analysis.possible(StmtFeature.MODIFIES_DATA, StmtFeature.MODIFIES_SCHEMA);
        return null;
    }

    @Override
    public <S> Void visit(AlterTablespace statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterTextSearchConfiguration statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateTextSearchConfiguration statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateUser statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterUser statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(RenameUser statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(SetDefaultRoleStatement statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(SetPasswordStatement statement, S context) {
        return schemaOnly();
    }

    // These statements store definitions; visiting their children must not make a stored
    // rule action or policy predicate appear to execute during the DDL statement itself.

    @Override
    public <S> Void visit(AlterRelation statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterPolicy statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(DropPolicy statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateStatistics statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateForeignDataWrapper statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterForeignDataWrapper statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateServer statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterServer statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateUserMapping statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterUserMapping statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(ImportForeignSchema statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(DropUserMapping statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateRule statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateCollation statement, S context) {
        return schemaOnly();
    }


    @Override
    public <S> Void visit(AlterRule statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateCast statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateOperator statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateTransform statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateOperatorClass statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateConversion statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateOperatorFamily statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterConversion statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateAggregate statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterOperator statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterOperatorClass statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterOperatorFamily statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterAggregate statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateLanguage statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterLanguage statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterLargeObject statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateTextSearchDictionary statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterTextSearchDictionary statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateTextSearchParser statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterTextSearchParser statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(CreateTextSearchTemplate statement, S context) {
        return schemaOnly();
    }

    @Override
    public <S> Void visit(AlterTextSearchTemplate statement, S context) {
        return schemaOnly();
    }
}

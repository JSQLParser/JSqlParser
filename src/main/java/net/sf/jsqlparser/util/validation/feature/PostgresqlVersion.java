/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2020 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util.validation.feature;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import net.sf.jsqlparser.parser.feature.Feature;

/**
 * Please add Features supported and place a link to public documentation
 *
 * @author gitmotte
 * @see <a href=
 *      "https://www.postgresql.org/docs/current">https://www.postgresql.org/docs/current</a>
 */
public enum PostgresqlVersion implements Version {
    V10("10",
            EnumSet.of(// supported if used with jdbc
                    Feature.jdbcParameter,
                    Feature.jdbcNamedParameter, // expressions
                    Feature.doStatement,
                    Feature.exprLike,
                    Feature.exprSimilarTo, // https://www.postgresql.org/docs/current/sql-select.html
                    Feature.select, // https://www.postgresql.org/docs/current/sql-selectinto.html
                    Feature.selectInto,
                    Feature.tableStatement,
                    Feature.selectGroupBy, Feature.function, Feature.tableFunction,
                    Feature.lateralSubSelect,
                    Feature.selectHaving, // https://www.postgresql.org/docs/current/queries-table-expressions.html#QUERIES-GROUPING-SETS
                    Feature.selectGroupByGroupingSets,

                    // https://www.postgresql.org/docs/current/sql-select.html#join_type
                    Feature.join,
                    Feature.joinSimple,
                    Feature.joinRight,
                    Feature.joinNatural,
                    Feature.joinFull,
                    Feature.joinLeft,
                    Feature.joinCross,
                    Feature.joinOuter,
                    Feature.joinInner,
                    Feature.joinUsingColumns,

                    // https://www.postgresql.org/docs/current/queries-with.html
                    Feature.withItem,
                    Feature.withItemRecursive,

                    // https://www.postgresql.org/docs/current/queries-limit.html
                    // https://www.postgresql.org/docs/current/sql-select.html#SQL-LIMIT
                    Feature.limit,
                    Feature.limitAll, //
                    Feature.limitNull,
                    Feature.offset,

                    // https://www.postgresql.org/docs/current/sql-select.html
                    Feature.fetch, //
                    Feature.fetchFirst, //
                    Feature.fetchNext,

                    // https://www.postgresql.org/docs/current/sql-select.html
                    Feature.distinct,
                    Feature.distinctOn,

                    // https://www.postgresql.org/docs/current/sql-select.html
                    Feature.orderBy,
                    Feature.orderByNullOrdering,

                    Feature.selectForNoKeyUpdate,
                    Feature.selectForKeyShare,
                    Feature.selectForShare,
                    Feature.selectForUpdate,
                    Feature.selectForUpdateOfTable,
                    Feature.selectForUpdateNoWait,
                    Feature.selectForUpdateSkipLocked,

                    // https://www.postgresql.org/docs/current/queries-union.html
                    Feature.setOperation,
                    Feature.setOperationUnion,
                    Feature.setOperationIntersect,
                    Feature.setOperationExcept,

                    // https://www.postgresql.org/docs/current/sql-comment.html
                    Feature.comment,
                    Feature.commentOnTable,
                    Feature.commentOnColumn,
                    Feature.commentOnView,
                    Feature.commentOnIndex, Feature.commentOnSchema, Feature.commentOnSequence,
                    Feature.commentOnDomain, Feature.commentOnType,
                    Feature.commentOnMaterializedView,
                    Feature.commentOnFunction, Feature.commentOnConstraint,
                    Feature.commentOnTrigger, Feature.commentOnPolicy, Feature.commentOnRule,
                    Feature.commentOnProcedure, Feature.commentOnRoutine,
                    Feature.commentOnAggregate, Feature.commentOnCast,
                    Feature.commentOnCollation, Feature.commentOnForeignTable,
                    Feature.commentOnStatistics, Feature.commentOnDatabase, Feature.commentOnRole,
                    Feature.commentOnTablespace, Feature.commentOnAccessMethod,
                    Feature.commentOnExtension, Feature.commentOnForeignDataWrapper,
                    Feature.commentOnLanguage, Feature.commentOnServer,
                    Feature.commentOnEventTrigger, Feature.commentOnPublication,
                    Feature.commentOnSubscription,
                    Feature.commentOnOperator, Feature.commentOnOperatorClass,
                    Feature.commentOnOperatorFamily, Feature.commentOnConversion,
                    Feature.commentOnLargeObject, Feature.commentOnTransform,
                    Feature.commentOnTextSearchConfiguration,
                    Feature.commentOnTextSearchDictionary, Feature.commentOnTextSearchParser,
                    Feature.commentOnTextSearchTemplate,

                    // https://www.postgresql.org/docs/current/sql-createsequence.html
                    Feature.createSequence,
                    Feature.createAccessMethod,
                    Feature.createTablespace, Feature.alterTablespace,
                    Feature.createForeignDataWrapper, Feature.alterForeignDataWrapper,
                    Feature.createServer, Feature.alterServer, Feature.createUserMapping,
                    Feature.alterUserMapping, // https://www.postgresql.org/docs/current/sql-importforeignschema.html
                    Feature.importForeignSchema,
                    Feature.createTextSearchConfiguration, Feature.alterTextSearchConfiguration,
                    Feature.createRule, Feature.notifyStatement,
                    Feature.createCollation, Feature.alterCollation,

                    // https://www.postgresql.org/docs/current/sql-createcast.html
                    // https://www.postgresql.org/docs/current/sql-createtransform.html
                    // https://www.postgresql.org/docs/current/sql-createconversion.html
                    // https://www.postgresql.org/docs/current/sql-alterconversion.html
                    Feature.createCast, Feature.createTransform, Feature.createConversion,
                    Feature.createLanguage, Feature.alterLanguage, Feature.alterLargeObject,
                    Feature.createTextSearchDictionary, Feature.alterTextSearchDictionary,
                    Feature.createTextSearchParser, Feature.alterTextSearchParser,
                    Feature.createTextSearchTemplate, Feature.alterTextSearchTemplate,
                    Feature.alterConversion, // https://www.postgresql.org/docs/current/sql-createoperator.html
                    // https://www.postgresql.org/docs/current/sql-createopclass.html
                    // https://www.postgresql.org/docs/current/sql-createopfamily.html
                    // https://www.postgresql.org/docs/current/sql-createaggregate.html
                    Feature.createOperator, Feature.alterOperator,
                    Feature.createOperatorClass, Feature.alterOperatorClass,
                    Feature.createOperatorFamily, Feature.alterOperatorFamily,
                    Feature.createAggregate, Feature.alterAggregate,
                    Feature.createPublication, Feature.alterPublication,
                    Feature.createSubscription, Feature.alterSubscription,
                    Feature.createType, Feature.alterType,
                    Feature.createDomain, Feature.alterDomain,
                    Feature.createExtension, Feature.alterExtension, // https://www.postgresql.org/docs/current/sql-altersequence.html
                    Feature.alterSequence, // https://www.postgresql.org/docs/current/sql-createschema.html
                    Feature.createSchema, Feature.alterSchema, // https://www.postgresql.org/docs/current/sql-createindex.html
                    Feature.createIndex, // https://www.postgresql.org/docs/current/sql-createtable.html
                    Feature.createTable, Feature.createTableUnlogged,
                    Feature.createTableCreateOptionStrings, Feature.createTableTableOptionStrings,
                    Feature.createTableFromSelect, Feature.createTableIfNotExists, // https://www.postgresql.org/docs/current/sql-createview.html
                    Feature.createView, Feature.createViewTemporary, Feature.createOrReplaceView,
                    Feature.createViewMaterialized, // https://www.postgresql.org/docs/current/sql-alterview.html
                    // Feature.alterView,

                    // https://www.postgresql.org/docs/current/sql-createdatabase.html
                    // https://www.postgresql.org/docs/current/sql-alterdatabase.html
                    Feature.createDatabase, Feature.alterDatabase,

                    // https://www.postgresql.org/docs/current/sql-altersystem.html
                    Feature.alterSystem,

                    // https://www.postgresql.org/docs/current/sql-createpolicy.html
                    // https://www.postgresql.org/docs/current/sql-createstatistics.html
                    Feature.createPolicy, Feature.alterPolicy, Feature.createStatistics,
                    Feature.alterStatistics,

                    // https://www.postgresql.org/docs/current/sql-copy.html
                    // https://www.postgresql.org/docs/current/sql-prepare.html
                    // https://www.postgresql.org/docs/current/sql-lock.html
                    Feature.copy, Feature.prepare, Feature.deallocate, Feature.lock,

                    // https://www.postgresql.org/docs/current/sql-show.html
                    // https://www.postgresql.org/docs/current/sql-discard.html
                    // https://www.postgresql.org/docs/current/sql-listen.html
                    // https://www.postgresql.org/docs/current/sql-unlisten.html
                    Feature.show, Feature.discard, Feature.listen,

                    // https://www.postgresql.org/docs/current/sql-declare.html
                    // https://www.postgresql.org/docs/current/sql-fetch.html
                    // https://www.postgresql.org/docs/current/sql-move.html
                    // https://www.postgresql.org/docs/current/sql-close.html
                    Feature.declareCursor, Feature.fetchCursor, Feature.closeCursor,

                    // https://www.postgresql.org/docs/current/sql-alterfunction.html
                    // https://www.postgresql.org/docs/current/sql-alterprocedure.html
                    // https://www.postgresql.org/docs/current/sql-alterroutine.html
                    // https://www.postgresql.org/docs/current/sql-altertrigger.html
                    // https://www.postgresql.org/docs/current/sql-alterrule.html
                    Feature.alterFunction, Feature.alterProcedure, Feature.alterRoutine,
                    Feature.alterTrigger, Feature.alterRule,

                    // https://www.postgresql.org/docs/16/sql-refreshmaterializedview.html
                    Feature.refreshMaterializedView,
                    Feature.refreshMaterializedWithNoDataView,
                    Feature.refreshMaterializedWithDataView,

                    // https://www.postgresql.org/docs/current/sql-insert.html
                    Feature.insert,
                    Feature.insertValues,
                    Feature.values,
                    Feature.insertFromSelect,
                    Feature.insertReturningAll,
                    Feature.insertReturningExpressionList, // https://www.postgresql.org/docs/current/sql-update.html
                    Feature.update,
                    Feature.updateFrom,
                    Feature.updateReturning, // https://www.postgresql.org/docs/current/sql-delete.html
                    Feature.delete,
                    Feature.deleteReturningExpressionList, // https://www.postgresql.org/docs/current/sql-truncate.html
                    Feature.truncate,

                    // https://www.postgresql.org/docs/current/sql-analyze.html
                    Feature.analyze, // https://www.postgresql.org/docs/current/sql-vacuum.html
                    Feature.vacuum, // https://www.postgresql.org/docs/current/sql-cluster.html
                    Feature.cluster, // https://www.postgresql.org/docs/current/sql-checkpoint.html
                    Feature.checkpoint,

                    // https://www.postgresql.org/docs/current/sql-call.html
                    Feature.execute, Feature.executeCall,

                    Feature.drop, // https://www.postgresql.org/docs/current/sql-droptable.html
                    Feature.dropTable, // https://www.postgresql.org/docs/current/sql-dropindex.html
                    Feature.dropIndex, // https://www.postgresql.org/docs/current/sql-dropview.html
                    Feature.dropView, // https://www.postgresql.org/docs/current/sql-dropschema.html
                    Feature.dropSchema, // https://www.postgresql.org/docs/current/sql-dropsequence.html
                    Feature.dropSequence,
                    Feature.dropTableIfExists, Feature.dropIndexIfExists, Feature.dropViewIfExists,
                    Feature.dropSchemaIfExists, Feature.dropSequenceIfExists, // https://www.postgresql.org/docs/current/sql-reassign-owned.html
                    Feature.reassignOwned,

                    // https://www.postgresql.org/docs/current/sql-altertable.html
                    Feature.alterTable, // https://www.postgresql.org/docs/current/using-explain.html
                    Feature.explain, // https://www.postgresql.org/docs/current/sql-grant.html
                    Feature.grant,
                    Feature.revoke, Feature.createRole, Feature.alterRole,
                    Feature.alterDefaultPrivileges, Feature.createTrigger, // https://www.postgresql.org/docs/current/sql-createeventtrigger.html
                    Feature.createEventTrigger, Feature.alterEventTrigger, // https://www.postgresql.org/docs/current/sql-reindex.html
                    Feature.reindex, // https://www.postgresql.org/docs/current/sql-security-label.html
                    Feature.securityLabel, // https://www.postgresql.org/docs/current/sql-set.html
                    Feature.set, Feature.setAssignmentTo, // https://www.postgresql.org/docs/current/sql-reset.html
                    Feature.reset, // https://www.postgresql.org/docs/current/sql-commit.html
                    Feature.commit, Feature.rollback, Feature.startTransaction,
                    Feature.savepoint, Feature.releaseSavepoint,
                    Feature.transactionIsolationLevel, Feature.transactionDeferrable,
                    Feature.transactionEndAbort, // https://www.postgresql.org/docs/current/sql-set-transaction.html
                    Feature.setTransaction, Feature.setTransactionSessionCharacteristics,
                    Feature.setTransactionSnapshot, // https://www.postgresql.org/docs/current/sql-set-constraints.html
                    Feature.setConstraints, // https://www.postgresql.org/docs/current/sql-prepare-transaction.html
                    Feature.twoPhaseCommit)), V11("11",
                            V10.copy().getFeatures()), V12("12",
                                    V11.copy()
                                            .add(Feature.createAccessMethodTable,
                                                    Feature.reindexConcurrently,
                                                    Feature.transactionChain)
                                            .getFeatures()), V13(
                                                    "13",
                                                    V12.copy().getFeatures()), V14("14",
                                                            V13.copy().getFeatures());

    private Set<Feature> features;
    private String versionString;

    /**
     * @param versionString
     * @param featuresSupported
     * @see #copy() to copy from previous version
     */
    PostgresqlVersion(String versionString, Set<Feature> featuresSupported) {
        this(versionString, featuresSupported, Collections.emptySet());
    }

    /**
     * @param versionString
     * @param featuresSupported
     * @param unsupported
     * @see #copy() to copy from previous version
     */
    PostgresqlVersion(String versionString, Set<Feature> featuresSupported,
            Set<Feature> unsupported) {
        this.versionString = versionString;
        this.features = featuresSupported;
        this.features.removeAll(unsupported);
    }

    @Override
    public String getVersionString() {
        return versionString;
    }

    @Override
    public Set<Feature> getFeatures() {
        return features;
    }

    @Override
    public String getName() {
        return DatabaseType.POSTGRESQL.getName() + " " + getVersionString();
    }

}

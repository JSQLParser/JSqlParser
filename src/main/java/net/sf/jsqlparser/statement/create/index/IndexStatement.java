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

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * Everything about indexes in one statement: the indexes it defines, the constraints it attaches to
 * indexes that already exist, and the options that apply to the statement as a whole.
 */
public final class IndexStatement implements Serializable {
    /** A constraint attached to an existing index (ADD CONSTRAINT ... USING INDEX name). */
    public static final class ExistingIndexUse implements Serializable {
        private final IndexConstraint constraint;
        private final String existingIndexName;

        ExistingIndexUse(IndexConstraint constraint, String existingIndexName) {
            this.constraint = constraint;
            this.existingIndexName = existingIndexName;
        }

        public IndexConstraint getConstraint() {
            return constraint;
        }

        public String getExistingIndexName() {
            return existingIndexName;
        }

        @Override
        public String toString() {
            return "ExistingIndexUse{" + constraint + " index=" + existingIndexName + "}";
        }
    }

    private final List<IndexDefinition> definitions;
    private final List<ExistingIndexUse> existingIndexUses;
    private final List<IndexDefinitionOption> statementOptions;
    private final boolean orReplace;
    private final boolean ifNotExists;
    private final boolean concurrently;

    IndexStatement(List<IndexDefinition> definitions, List<ExistingIndexUse> existingIndexUses,
            List<IndexDefinitionOption> statementOptions, boolean orReplace, boolean ifNotExists,
            boolean concurrently) {
        this.orReplace = orReplace;
        this.definitions = Collections.unmodifiableList(definitions);
        this.existingIndexUses = Collections.unmodifiableList(existingIndexUses);
        this.statementOptions = Collections.unmodifiableList(statementOptions);
        this.ifNotExists = ifNotExists;
        this.concurrently = concurrently;
    }

    public List<IndexDefinition> getDefinitions() {
        return definitions;
    }

    public List<ExistingIndexUse> getExistingIndexUses() {
        return existingIndexUses;
    }

    /**
     * Options that apply to the statement, not to one index: in ALTER TABLE t ADD INDEX a (x), ADD
     * INDEX b (y), ALGORITHM = INPLACE the algorithm belongs to neither index.
     */
    public List<IndexDefinitionOption> getStatementOptions() {
        return statementOptions;
    }

    public boolean isOrReplace() {
        return orReplace;
    }

    public boolean isIfNotExists() {
        return ifNotExists;
    }

    public boolean isConcurrently() {
        return concurrently;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (IndexDefinition definition : definitions) {
            sb.append(definition).append(" ;; ");
        }
        for (ExistingIndexUse use : existingIndexUses) {
            sb.append(use).append(" ;; ");
        }
        if (!statementOptions.isEmpty() || orReplace || ifNotExists || concurrently) {
            sb.append("statement=").append(statementOptions).append(orReplace ? " OR_REPLACE" : "")
                    .append(ifNotExists ? " IF_NOT_EXISTS" : "")
                    .append(concurrently ? " CONCURRENTLY" : "");
        }
        return sb.toString();
    }
}

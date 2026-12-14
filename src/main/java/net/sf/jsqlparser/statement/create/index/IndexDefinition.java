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
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.schema.Table;

/**
 * What an index is, read the same way from CREATE INDEX, a table index, and a PRIMARY KEY, UNIQUE
 * or EXCLUDE constraint, whichever dialect parsed the statement. A snapshot: it does not follow
 * later changes to the statement. It reports what the SQL says and does not guess what a DBMS
 * derives from it, such as a generated index name.
 */
public final class IndexDefinition implements Serializable {
    /**
     * PARENT_ONLY is PostgreSQL ON ONLY: partitions get no index and the parent's stays invalid.
     */
    public enum PartitionScope {
        DEFAULT, PARENT_ONLY
    }

    public enum Visibility {
        UNSPECIFIED, VISIBLE, INVISIBLE
    }

    private final IndexOrigin origin;
    private final List<String> indexNameParts;
    private final Table table;
    private final PartitionScope partitionScope;
    private final boolean unique;
    private final IndexConstraint constraint;
    private final IndexNullPolicy nullPolicy;
    private final Set<String> indexKinds;
    private final String usingMethod;
    private final List<IndexKey> keys;
    private final List<IndexColumn> includedColumns;
    private final Expression predicate;
    private final Visibility visibility;
    private final String comment;
    private final IndexStorage storage;
    private final List<IndexDefinitionOption> options;
    private final List<IndexDiagnostic> diagnostics;

    private IndexDefinition(Builder b) {
        origin = b.origin;
        indexNameParts = Collections.unmodifiableList(new ArrayList<>(b.indexNameParts));
        table = b.table;
        partitionScope = b.partitionScope;
        unique = b.unique;
        constraint = b.constraint;
        nullPolicy = new IndexNullPolicy(b.nullUniqueness, b.nullInclusion);
        indexKinds = Collections.unmodifiableSet(new LinkedHashSet<>(b.indexKinds));
        usingMethod = b.usingMethod;
        keys = Collections.unmodifiableList(new ArrayList<>(b.keys));
        includedColumns = Collections.unmodifiableList(new ArrayList<>(b.includedColumns));
        predicate = b.predicate;
        visibility = b.visibility;
        comment = b.comment;
        storage = new IndexStorage(b.clustering, b.locationKind, b.locationName);
        options = Collections.unmodifiableList(new ArrayList<>(b.options));
        diagnostics = Collections.unmodifiableList(new ArrayList<>(b.diagnostics));
    }

    public IndexOrigin getOrigin() {
        return origin;
    }

    /** The index name the statement writes, or null. A constraint name is not an index name. */
    public String getIndexName() {
        return indexNameParts.isEmpty() ? null : String.join(".", indexNameParts);
    }

    public List<String> getIndexNameParts() {
        return indexNameParts;
    }

    public Table getTable() {
        return table;
    }

    public PartitionScope getPartitionScope() {
        return partitionScope;
    }

    /**
     * The statement declares uniqueness: UNIQUE index, PRIMARY KEY or UNIQUE constraint. Whether
     * the DBMS enforces it is in getConstraint().getEnforced().
     */
    public boolean isUnique() {
        return unique;
    }

    /** Never null; kind NONE when no constraint declares the index. */
    public IndexConstraint getConstraint() {
        return constraint;
    }

    public IndexNullPolicy getNullPolicy() {
        return nullPolicy;
    }

    /** Upper-case keywords before INDEX other than UNIQUE: FULLTEXT, SPATIAL, BITMAP, ... */
    public Set<String> getIndexKinds() {
        return indexKinds;
    }

    /**
     * The name after USING, as written. What it selects depends on the DBMS: an access method in
     * PostgreSQL, an index kind in Doris, hash sharding in CockroachDB.
     */
    public String getUsingMethod() {
        return usingMethod;
    }

    public List<IndexKey> getKeys() {
        return keys;
    }

    /** Columns stored with the key: INCLUDE, STORING, COVERING. */
    public List<IndexColumn> getIncludedColumns() {
        return includedColumns;
    }

    /** The WHERE condition of a partial or filtered index, or null. */
    public Expression getPredicate() {
        return predicate;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    /** The comment text without quotes or escapes, or null. */
    public String getComment() {
        return comment;
    }

    public IndexStorage getStorage() {
        return storage;
    }

    /** Options written on this index. Options of the whole statement are on IndexStatement. */
    public List<IndexDefinitionOption> getOptions() {
        return options;
    }

    /** Empty when the definition holds everything the parser read, with nothing ambiguous. */
    public List<IndexDiagnostic> getDiagnostics() {
        return diagnostics;
    }

    /** A stable one-line description for logs and comparisons. It is not SQL. */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("IndexDefinition{").append(origin);
        if (getIndexName() != null) {
            sb.append(" index=").append(getIndexName());
        }
        if (table != null) {
            sb.append(" table=").append(table);
        }
        if (partitionScope != PartitionScope.DEFAULT) {
            sb.append(' ').append(partitionScope);
        }
        if (unique) {
            sb.append(" unique");
        }
        if (constraint.getKind() != IndexConstraint.Kind.NONE) {
            sb.append(" constraint=[").append(constraint).append(']');
        }
        if (!nullPolicy.isUnspecified()) {
            sb.append(" nulls=").append(nullPolicy);
        }
        if (!indexKinds.isEmpty()) {
            sb.append(" kinds=").append(indexKinds);
        }
        if (usingMethod != null) {
            sb.append(" using=").append(usingMethod);
        }
        sb.append(" keys=").append(keys);
        if (!includedColumns.isEmpty()) {
            sb.append(" included=").append(includedColumns);
        }
        if (predicate != null) {
            sb.append(" where=").append(predicate);
        }
        if (visibility != Visibility.UNSPECIFIED) {
            sb.append(' ').append(visibility);
        }
        if (comment != null) {
            sb.append(" comment=<").append(comment).append('>');
        }
        if (!storage.isUnspecified()) {
            sb.append(" storage=[").append(storage).append(']');
        }
        if (!options.isEmpty()) {
            sb.append(" options=").append(options);
        }
        if (!diagnostics.isEmpty()) {
            sb.append(" diagnostics=").append(diagnostics);
        }
        return sb.append('}').toString();
    }

    static final class Builder {
        IndexOrigin origin;
        List<String> indexNameParts = new ArrayList<>();
        Table table;
        PartitionScope partitionScope = PartitionScope.DEFAULT;
        boolean unique;
        IndexConstraint constraint = IndexConstraint.NONE;
        IndexNullPolicy.Uniqueness nullUniqueness = IndexNullPolicy.Uniqueness.UNSPECIFIED;
        IndexNullPolicy.Inclusion nullInclusion = IndexNullPolicy.Inclusion.UNSPECIFIED;
        Set<String> indexKinds = new LinkedHashSet<>();
        String usingMethod;
        List<IndexKey> keys = new ArrayList<>();
        List<IndexColumn> includedColumns = new ArrayList<>();
        Expression predicate;
        Visibility visibility = Visibility.UNSPECIFIED;
        String comment;
        IndexStorage.Clustering clustering = IndexStorage.Clustering.UNSPECIFIED;
        String locationKind;
        String locationName;
        List<IndexDefinitionOption> options = new ArrayList<>();
        List<IndexDiagnostic> diagnostics = new ArrayList<>();

        IndexDefinition build() {
            return new IndexDefinition(this);
        }
    }
}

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

/** Which statement declares the index, and where in that statement. */
public final class IndexOrigin implements Serializable {
    public enum StatementKind {
        CREATE_INDEX, CREATE_TABLE, ALTER_TABLE
    }

    /** COLUMN: written on a column definition. TABLE: a table element. STANDALONE: CREATE INDEX. */
    public enum DeclarationSite {
        STANDALONE, TABLE, COLUMN
    }

    private final StatementKind statementKind;
    private final DeclarationSite declarationSite;

    IndexOrigin(StatementKind statementKind, DeclarationSite declarationSite) {
        this.statementKind = statementKind;
        this.declarationSite = declarationSite;
    }

    public StatementKind getStatementKind() {
        return statementKind;
    }

    public DeclarationSite getDeclarationSite() {
        return declarationSite;
    }

    @Override
    public String toString() {
        return statementKind + "/" + declarationSite;
    }
}

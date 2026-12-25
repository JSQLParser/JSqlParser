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

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The character set and collation declarations of a CREATE TABLE or ALTER TABLE statement, read by
 * {@link CharsetDeclarations#ofTable}. The declarations are kept in the order they are written, a
 * repeated one included. It is a read-only snapshot of what the statement says: which declaration a
 * database applies when several are written is not decided here.
 */
public final class TableCharset implements Serializable {
    private final List<Declaration> declarations;

    TableCharset(List<Declaration> declarations) {
        this.declarations = Collections.unmodifiableList(declarations);
    }

    /** Every declaration in source order. */
    public List<Declaration> getDeclarations() {
        return declarations;
    }

    /** The declarations of one kind in source order. */
    public List<Declaration> getDeclarations(Kind kind) {
        List<Declaration> matching = new ArrayList<>();
        for (Declaration declaration : declarations) {
            if (declaration.getKind() == kind) {
                matching.add(declaration);
            }
        }
        return matching;
    }

    public boolean isEmpty() {
        return declarations.isEmpty();
    }

    /**
     * The default character set, when the statement declares exactly one; null when it declares
     * none or several.
     */
    public DeclaredName getDefaultCharacterSet() {
        Declaration only = only(Kind.DEFAULT_CHARACTER_SET);
        return only == null ? null : only.getCharacterSet();
    }

    /**
     * The default collation, when the statement declares exactly one; null when it declares none or
     * several.
     */
    public DeclaredName getDefaultCollation() {
        Declaration only = only(Kind.DEFAULT_COLLATION);
        return only == null ? null : only.getCollation();
    }

    /**
     * The CONVERT TO clause, when the statement has exactly one; null when it has none or several.
     */
    public Declaration getConversion() {
        return only(Kind.CONVERT_TO);
    }

    private Declaration only(Kind kind) {
        List<Declaration> matching = getDeclarations(kind);
        return matching.size() == 1 ? matching.get(0) : null;
    }

    @Override
    public String toString() {
        return declarations.toString();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TableCharset && declarations.equals(((TableCharset) o).declarations);
    }

    @Override
    public int hashCode() {
        return declarations.hashCode();
    }

    /** What a declaration sets. */
    public enum Kind {
        /** [DEFAULT] CHARACTER SET, CHARSET or CHAR SET as a table option. */
        DEFAULT_CHARACTER_SET,
        /** [DEFAULT] COLLATE as a table option, also when written after a character set. */
        DEFAULT_COLLATION,
        /** ALTER TABLE ... CONVERT TO CHARACTER SET, with the COLLATE written inside it. */
        CONVERT_TO
    }

    /**
     * One declaration. A DEFAULT_CHARACTER_SET has only a character set and a DEFAULT_COLLATION
     * only a collation, so {@code DEFAULT CHARACTER SET x COLLATE y} is two declarations. A
     * CONVERT_TO has a character set and the collation written in the same clause, if any.
     */
    public static final class Declaration implements Serializable {
        private final Kind kind;
        private final DeclaredName characterSet;
        private final DeclaredName collation;

        Declaration(Kind kind, DeclaredName characterSet, DeclaredName collation) {
            this.kind = kind;
            this.characterSet = characterSet;
            this.collation = collation;
        }

        public Kind getKind() {
            return kind;
        }

        public DeclaredName getCharacterSet() {
            return characterSet;
        }

        public DeclaredName getCollation() {
            return collation;
        }

        @Override
        public String toString() {
            return kind + (characterSet == null ? "" : " " + characterSet)
                    + (collation == null ? "" : " COLLATE " + collation);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Declaration)) {
                return false;
            }
            Declaration that = (Declaration) o;
            return kind == that.kind && Objects.equals(characterSet, that.characterSet)
                    && Objects.equals(collation, that.collation);
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind, characterSet, collation);
        }
    }
}

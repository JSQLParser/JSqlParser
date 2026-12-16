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

/** Something the definition could not state with certainty. */
public final class IndexDiagnostic implements Serializable {
    public enum Kind {
        /** The statement has tokens the definition has no field for. */
        UNRECOGNIZED,
        /**
         * A key written name(integer): a prefix length in MySQL and MariaDB, a function call in
         * PostgreSQL. The definition holds the reading the parser chose.
         */
        AMBIGUOUS_KEY
    }

    private final Kind kind;
    private final List<String> tokens;
    private final Integer keyIndex;

    IndexDiagnostic(Kind kind, List<String> tokens, Integer keyIndex) {
        this.kind = kind;
        this.tokens = Collections.unmodifiableList(tokens);
        this.keyIndex = keyIndex;
    }

    public Kind getKind() {
        return kind;
    }

    public List<String> getTokens() {
        return tokens;
    }

    /** The position in getKeys() this is about, or null when it is about the whole index. */
    public Integer getKeyIndex() {
        return keyIndex;
    }

    @Override
    public String toString() {
        return kind + (keyIndex == null ? "" : "@key" + keyIndex) + tokens;
    }
}

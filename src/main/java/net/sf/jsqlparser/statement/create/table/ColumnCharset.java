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
import java.util.Collections;
import java.util.List;

/**
 * What a column definition says about its character set and collation, read by
 * {@link CharsetDeclarations#ofColumn}. It is a read-only snapshot of the declaration. Nothing a
 * database derives is filled in: not the default collation of a character set, not the character
 * set of a NATIONAL type, not the collation MySQL's BINARY attribute selects.
 */
public final class ColumnCharset implements Serializable {
    private final DeclaredName characterSet;
    private final List<DeclaredName> collations;
    private final ColDataType.CharacterSetSyntax shorthand;
    private final boolean binaryAttribute;
    private final boolean national;

    ColumnCharset(DeclaredName characterSet, List<DeclaredName> collations,
            ColDataType.CharacterSetSyntax shorthand, boolean binaryAttribute, boolean national) {
        this.characterSet = characterSet;
        this.collations = Collections.unmodifiableList(collations);
        this.shorthand = shorthand;
        this.binaryAttribute = binaryAttribute;
        this.national = national;
    }

    /**
     * The character set of the type, or null. MySQL's ASCII, UNICODE and BYTE shorthands report
     * latin1, ucs2 and binary, as {@link ColDataType#getCharacterSet()} does.
     */
    public DeclaredName getCharacterSet() {
        return characterSet;
    }

    /** The collation, when the column has exactly one COLLATE; null when it has none or several. */
    public DeclaredName getCollation() {
        return collations.size() == 1 ? collations.get(0) : null;
    }

    /** Every COLLATE of the column in source order. */
    public List<DeclaredName> getCollations() {
        return collations;
    }

    /** ASCII, UNICODE or BYTE when the character set is written as that shorthand, else null. */
    public ColDataType.CharacterSetSyntax getShorthand() {
        return shorthand;
    }

    /**
     * Whether the type has MySQL's BINARY attribute, as in {@code VARCHAR(3) BINARY}. It is not the
     * character set named binary.
     */
    public boolean hasBinaryAttribute() {
        return binaryAttribute;
    }

    /**
     * Whether the type is spelled as a national character type: NATIONAL CHAR, NCHAR, NVARCHAR,
     * NVARCHAR2, NCLOB or NTEXT. It reports the spelling in every dialect; what the spelling means
     * is the database's to decide, and PostgreSQL treats NCHAR as CHAR.
     */
    public boolean isNational() {
        return national;
    }

    /** Whether the column says nothing about its character set or collation. */
    public boolean isEmpty() {
        return characterSet == null && collations.isEmpty() && !binaryAttribute && !national;
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        if (national) {
            text.append("NATIONAL ");
        }
        if (characterSet != null) {
            text.append("CHARACTER SET ").append(characterSet).append(' ');
        }
        if (binaryAttribute) {
            text.append("BINARY ");
        }
        for (DeclaredName collation : collations) {
            text.append("COLLATE ").append(collation).append(' ');
        }
        return text.toString().trim();
    }
}

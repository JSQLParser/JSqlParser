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

/**
 * A named option, whether the SQL writes it in a parenthesized list (WITH, OPTIONS, PROPERTIES) or
 * as a keyword (KEY_BLOCK_SIZE 4, PCTFREE 10). The value keeps its SQL spelling; null for a flag.
 */
public final class IndexDefinitionOption implements Serializable {
    private final String name;
    private final String value;

    public IndexDefinitionOption(String name, String value) {
        this.name = name;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value == null ? name : name + "=" + value;
    }
}

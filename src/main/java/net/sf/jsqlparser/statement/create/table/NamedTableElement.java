/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The optional, possibly qualified name of an index or a constraint. */
public abstract class NamedTableElement implements TableElement {
    private final List<String> name = new ArrayList<>();
    private boolean ifNotExists;

    public String getName() {
        return name.isEmpty() ? null : String.join(".", name);
    }

    public void setName(String value) {
        name.clear();
        if (value != null) {
            name.add(value);
        }
    }

    public void setName(List<String> value) {
        name.clear();
        name.addAll(value);
    }

    public List<String> getNameParts() {
        return Collections.unmodifiableList(name);
    }

    /** Whether MariaDB's IF NOT EXISTS is written before the name of an index or a key. */
    public boolean isIfNotExists() {
        return ifNotExists;
    }

    public void setIfNotExists(boolean value) {
        ifNotExists = value;
    }
}

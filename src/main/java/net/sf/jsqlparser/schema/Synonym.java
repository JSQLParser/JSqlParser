/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2020 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.schema;

import java.util.List;

public class Synonym extends AbstractSchemaObjectName {

    public Synonym() {}

    public Synonym(List<String> partItems) {
        super(partItems);
    }

    public Synonym withDatabase(Database database) {
        setDatabase(database);
        return this;
    }

    public Synonym withSchemaName(String string) {
        setSchemaName(string);
        return this;
    }

    public Synonym withName(String string) {
        setName(string);
        return this;
    }

    @Override
    public String toString() {
        return getFullyQualifiedName();
    }
}

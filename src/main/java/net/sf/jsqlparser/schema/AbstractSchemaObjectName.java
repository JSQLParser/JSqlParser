/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.schema;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;

/** The name of a sequence or synonym: server, database, schema and name, each optional but it. */
public abstract class AbstractSchemaObjectName extends ASTNodeAccessImpl implements MultiPartName {
    private static final int NAME_IDX = 0;
    private static final int SCHEMA_IDX = 1;
    private static final int DATABASE_IDX = 2;
    private static final int SERVER_IDX = 3;

    private final List<String> partItems = new ArrayList<>();

    AbstractSchemaObjectName() {}

    AbstractSchemaObjectName(List<String> partItems) {
        this.partItems.addAll(partItems);
        Collections.reverse(this.partItems);
    }

    public Database getDatabase() {
        return new Database(getIndex(DATABASE_IDX));
    }

    public void setDatabase(Database database) {
        setIndex(DATABASE_IDX, database.getDatabaseName());
        if (database.getServer() != null) {
            setIndex(SERVER_IDX, database.getServer().getFullyQualifiedName());
        }
    }

    public String getSchemaName() {
        return getIndex(SCHEMA_IDX);
    }

    public void setSchemaName(String string) {
        setIndex(SCHEMA_IDX, string);
    }

    public String getName() {
        return getIndex(NAME_IDX);
    }

    public void setName(String string) {
        setIndex(NAME_IDX, string);
    }

    private void setIndex(int idx, String value) {
        while (partItems.size() <= idx) {
            partItems.add(null);
        }
        partItems.set(idx, value);
    }

    private String getIndex(int idx) {
        return idx < partItems.size() ? partItems.get(idx) : null;
    }

    @Override
    public String getFullyQualifiedName() {
        StringBuilder fqn = new StringBuilder();
        for (int i = partItems.size() - 1; i >= 0; i--) {
            String part = partItems.get(i);
            fqn.append(part == null ? "" : part);
            if (i != 0) {
                fqn.append('.');
            }
        }
        return fqn.toString();
    }

    @Override
    public String getUnquotedName() {
        return MultiPartName.unquote(partItems.get(NAME_IDX));
    }
}

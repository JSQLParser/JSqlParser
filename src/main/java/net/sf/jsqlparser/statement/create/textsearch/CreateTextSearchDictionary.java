/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.textsearch;

import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.statement.DefinitionArgument;
import net.sf.jsqlparser.statement.DefinitionElement;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.StatementVisitor;

/**
 * PostgreSQL CREATE TEXT SEARCH DICTIONARY. Ordered options preserve names, typed values and
 * quoting.
 */
public class CreateTextSearchDictionary extends ASTNodeAccessImpl implements Statement {
    private String name;
    private List<DefinitionElement> options = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public CreateTextSearchDictionary withName(String name) {
        setName(name);
        return this;
    }

    public List<DefinitionElement> getOptions() {
        return options;
    }

    public void setOptions(List<DefinitionElement> options) {
        this.options = options;
    }

    public CreateTextSearchDictionary withOptions(List<DefinitionElement> options) {
        setOptions(options);
        return this;
    }

    /** Returns the last matching option, while the complete list retains source order. */
    public DefinitionElement getOption(String name) {
        return DefinitionElement.findLast(options, name);
    }

    /** The TEMPLATE value, represented as PostgreSQL's typed definition argument. */
    public DefinitionArgument getTemplate() {
        DefinitionElement template = getOption("TEMPLATE");
        return template == null ? null : template.getArgument();
    }

    public StringBuilder appendTo(StringBuilder sql) {
        return sql.append("CREATE TEXT SEARCH DICTIONARY ").append(name).append(' ')
                .append(DefinitionElement.toString(options));
    }

    @Override
    public String toString() {
        return appendTo(new StringBuilder()).toString();
    }

    @Override
    public <T, S> T accept(StatementVisitor<T> visitor, S context) {
        return visitor.visit(this, context);
    }
}

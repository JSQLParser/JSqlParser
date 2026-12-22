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

/** PostgreSQL CREATE TEXT SEARCH PARSER. Functions may appear in any order. */
public class CreateTextSearchParser extends ASTNodeAccessImpl implements Statement {
    private String name;
    private List<DefinitionElement> functions = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public CreateTextSearchParser withName(String name) {
        setName(name);
        return this;
    }

    public List<DefinitionElement> getFunctions() {
        return functions;
    }

    public void setFunctions(List<DefinitionElement> functions) {
        this.functions = functions;
    }

    public CreateTextSearchParser withFunctions(List<DefinitionElement> functions) {
        setFunctions(functions);
        return this;
    }

    /**
     * Returns the last matching function; the list retains all typed definitions in source order.
     */
    public DefinitionArgument getFunction(String name) {
        DefinitionElement function = DefinitionElement.findLast(functions, name);
        return function == null ? null : function.getArgument();
    }

    public DefinitionArgument getStartFunction() {
        return getFunction("START");
    }

    public DefinitionArgument getGetTokenFunction() {
        return getFunction("GETTOKEN");
    }

    public DefinitionArgument getEndFunction() {
        return getFunction("END");
    }

    public DefinitionArgument getLexTypesFunction() {
        return getFunction("LEXTYPES");
    }

    public DefinitionArgument getHeadlineFunction() {
        return getFunction("HEADLINE");
    }

    public StringBuilder appendTo(StringBuilder sql) {
        return sql.append("CREATE TEXT SEARCH PARSER ").append(name).append(' ')
                .append(DefinitionElement.toString(functions));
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

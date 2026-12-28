/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.delete;

import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.OracleHint;
import net.sf.jsqlparser.expression.PreferringClause;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.schema.TableReference;
import net.sf.jsqlparser.statement.ForPortionClause;
import net.sf.jsqlparser.statement.OutputClause;
import net.sf.jsqlparser.statement.ReturningClause;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.StatementVisitor;
import net.sf.jsqlparser.statement.select.FromItem;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.Limit;
import net.sf.jsqlparser.statement.select.OptionClause;
import net.sf.jsqlparser.statement.select.OrderByElement;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Top;
import net.sf.jsqlparser.statement.select.WithIsolation;
import net.sf.jsqlparser.statement.select.WithItem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.joining;

public class Delete extends ASTNodeAccessImpl implements Statement {

    private List<WithItem<?>> withItemsList;
    private TableReference tableReference = new TableReference(null);
    private ForPortionClause forPortionClause;
    private OracleHint oracleHint = null;
    private Top top;
    private List<Table> tables;
    private List<FromItem> usingFromItemList;
    private List<Join> usingJoins;
    private List<Join> joins;
    private Expression where;
    private String cursorName;
    private PreferringClause preferringClause;
    private Limit limit;
    private OptionClause option;
    private List<OrderByElement> orderByElements;
    private boolean hasFrom = true;
    private DeleteModifierPriority modifierPriority;
    private boolean modifierIgnore;
    private boolean modifierQuick;

    private ReturningClause returningClause;
    private WithIsolation isolation;
    private OutputClause outputClause;

    public OutputClause getOutputClause() {
        return outputClause;
    }

    public void setOutputClause(OutputClause outputClause) {
        this.outputClause = outputClause;
    }

    public ReturningClause getReturningClause() {
        return returningClause;
    }

    public Delete setReturningClause(ReturningClause returningClause) {
        this.returningClause = returningClause;
        return this;
    }

    public WithIsolation getIsolation() {
        return isolation;
    }

    public void setIsolation(WithIsolation isolation) {
        this.isolation = isolation;
    }

    public Delete withIsolation(WithIsolation isolation) {
        this.setIsolation(isolation);
        return this;
    }

    public List<WithItem<?>> getWithItemsList() {
        return withItemsList;
    }

    public void setWithItemsList(List<WithItem<?>> withItemsList) {
        this.withItemsList = withItemsList;
    }

    public Delete withWithItemsList(List<WithItem<?>> withItemsList) {
        this.setWithItemsList(withItemsList);
        return this;
    }

    public Delete addWithItemsList(WithItem<?>... withItemsList) {
        List<WithItem<?>> collection =
                Optional.ofNullable(getWithItemsList()).orElseGet(ArrayList::new);
        Collections.addAll(collection, withItemsList);
        return this.withWithItemsList(collection);
    }

    public Delete addWithItemsList(Collection<? extends WithItem<?>> withItemsList) {
        List<WithItem<?>> collection =
                Optional.ofNullable(getWithItemsList()).orElseGet(ArrayList::new);
        collection.addAll(withItemsList);
        return this.withWithItemsList(collection);
    }

    public List<OrderByElement> getOrderByElements() {
        return orderByElements;
    }

    public void setOrderByElements(List<OrderByElement> orderByElements) {
        this.orderByElements = orderByElements;
    }

    @Override
    public <T, S> T accept(StatementVisitor<T> statementVisitor, S context) {
        return statementVisitor.visit(this, context);
    }

    public ForPortionClause getForPortionClause() {
        return forPortionClause;
    }

    public void setForPortionClause(ForPortionClause forPortionClause) {
        this.forPortionClause = forPortionClause;
    }

    public Delete withForPortionClause(ForPortionClause forPortionClause) {
        setForPortionClause(forPortionClause);
        return this;
    }

    public Table getTable() {
        return tableReference.getTable();
    }

    /** Replaces the target table and keeps the inheritance scope of the target. */
    public void setTable(Table name) {
        tableReference.setTable(name);
    }

    /**
     * The target as PostgreSQL's relation_expr_opt_alias: the table of {@link #getTable()} with its
     * alias, and whether ONLY or * describes its inheritance scope.
     */
    public TableReference getTableReference() {
        return tableReference;
    }

    public void setTableReference(TableReference tableReference) {
        this.tableReference = Objects.requireNonNull(tableReference);
    }

    public Delete withTableReference(TableReference tableReference) {
        this.setTableReference(tableReference);
        return this;
    }

    /**
     * The cursor of {@code WHERE CURRENT OF cursor}, which is written in place of the condition of
     * {@link #getWhere()}.
     */
    public String getCursorName() {
        return cursorName;
    }

    public void setCursorName(String cursorName) {
        this.cursorName = cursorName;
    }

    public Delete withCursorName(String cursorName) {
        this.setCursorName(cursorName);
        return this;
    }

    public Expression getWhere() {
        return where;
    }

    public void setWhere(Expression expression) {
        where = expression;
    }

    public PreferringClause getPreferringClause() {
        return preferringClause;
    }

    public void setPreferringClause(PreferringClause preferringClause) {
        this.preferringClause = preferringClause;
    }

    /**
     * The row limit of T-SQL's {@code DELETE TOP (expression) [PERCENT] ...}, or {@code null}. Here
     * the parentheses are not optional, see {@link Top#setParenthesis(boolean)}.
     */
    public Top getTop() {
        return top;
    }

    public void setTop(Top top) {
        this.top = top;
    }

    public Delete withTop(Top top) {
        this.setTop(top);
        return this;
    }

    public OracleHint getOracleHint() {
        return oracleHint;
    }

    public void setOracleHint(OracleHint oracleHint) {
        this.oracleHint = oracleHint;
    }

    public Limit getLimit() {
        return limit;
    }

    public OptionClause getOption() {
        return option;
    }

    public Delete setOption(OptionClause option) {
        this.option = option;
        return this;
    }

    public Delete withOption(OptionClause option) {
        return setOption(option);
    }

    public void setLimit(Limit limit) {
        this.limit = limit;
    }

    public List<Table> getTables() {
        return tables;
    }

    public void setTables(List<Table> tables) {
        this.tables = tables;
    }

    /**
     * This is compatible with the old logic. When calling this method, you need to ensure that the
     * specific table is used after using.
     *
     * @return Table collection used in using.
     */
    @Deprecated
    public List<Table> getUsingList() {
        if (usingFromItemList == null || usingFromItemList.isEmpty()) {
            return new ArrayList<>();
        }
        return usingFromItemList.stream().map(ele -> (Table) ele).collect(Collectors.toList());
    }

    /**
     * This is compatible with the old logic. When calling this method, you need to ensure that the
     * specific table is used after using.
     *
     * @param usingList Table collection used in using.
     */
    @Deprecated
    public void setUsingList(List<Table> usingList) {
        this.usingFromItemList = new ArrayList<>(usingList);
    }

    public List<Join> getJoins() {
        return joins;
    }

    public void setJoins(List<Join> joins) {
        this.joins = joins;
    }

    public boolean isHasFrom() {
        return this.hasFrom;
    }

    public void setHasFrom(boolean hasFrom) {
        this.hasFrom = hasFrom;
    }

    @Override
    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NPathComplexity"})
    public String toString() {
        StringBuilder b = new StringBuilder();
        if (withItemsList != null && !withItemsList.isEmpty()) {
            b.append("WITH ");
            for (Iterator<WithItem<?>> iter = withItemsList.iterator(); iter.hasNext();) {
                WithItem<?> withItem = iter.next();
                b.append(withItem);
                if (iter.hasNext()) {
                    b.append(",");
                }
                b.append(" ");
            }
        }

        b.append("DELETE");
        if (oracleHint != null) {
            b.append(oracleHint).append(" ");
        }
        if (top != null) {
            b.append(" ").append(top);
        }
        if (modifierPriority != null) {
            b.append(" ").append(modifierPriority.name());
        }
        if (modifierQuick) {
            b.append(" QUICK");
        }
        if (modifierIgnore) {
            b.append(" IGNORE");
        }

        // T-SQL's OUTPUT follows the target: the table list in front of FROM, if there is one
        boolean hasTableList = tables != null && !tables.isEmpty();
        if (hasTableList) {
            b.append(" ");
            b.append(tables.stream()
                    .map(Table::toString)
                    .collect(joining(", ")));
        }

        if (outputClause != null && hasTableList) {
            outputClause.appendTo(b);
        }


        if (hasFrom) {
            b.append(" FROM");
        }
        tableReference.appendWithAliasTo(b.append(" "));
        if (forPortionClause != null) {
            b.append(' ').append(forPortionClause);
        }

        appendJoinsTo(b, joins);

        if (outputClause != null && !hasTableList) {
            outputClause.appendTo(b);
        }

        if (usingFromItemList != null && !usingFromItemList.isEmpty()) {
            b.append(" USING ");
            b.append(usingFromItemList.stream()
                    .map(Object::toString)
                    .collect(joining(", ")));
            appendJoinsTo(b, usingJoins);
        }

        if (cursorName != null) {
            b.append(" WHERE CURRENT OF ").append(cursorName);
        } else if (where != null) {
            b.append(" WHERE ").append(where);
        }

        if (preferringClause != null) {
            b.append(" ").append(preferringClause);
        }

        if (orderByElements != null) {
            b.append(PlainSelect.orderByToString(orderByElements));
        }

        if (limit != null) {
            b.append(limit);
        }

        if (option != null) {
            b.append(option);
        }

        if (returningClause != null) {
            returningClause.appendTo(b);
        }

        if (isolation != null) {
            b.append(isolation);
        }

        return b.toString();
    }

    public Delete withTables(List<Table> tables) {
        this.setTables(tables);
        return this;
    }

    /**
     * The old method has been replaced by withUsingFromItemList.
     *
     * @param usingList
     * @return
     * @see Delete#withUsingFromItemList
     */
    @Deprecated
    public Delete withUsingList(List<Table> usingList) {
        this.setUsingList(usingList);
        return this;
    }

    /**
     * New using syntax method.Supports the complete using syntax of pg, such as subqueries, etc.
     *
     * @param usingFromItemList
     * @return
     */
    public Delete withUsingFromItemList(List<FromItem> usingFromItemList) {
        this.setUsingFromItemList(usingFromItemList);
        return this;
    }

    public Delete withJoins(List<Join> joins) {
        this.setJoins(joins);
        return this;
    }

    public Delete withLimit(Limit limit) {
        this.setLimit(limit);
        return this;
    }

    public Delete withOrderByElements(List<OrderByElement> orderByElements) {
        this.setOrderByElements(orderByElements);
        return this;
    }

    public Delete withTable(Table table) {
        this.setTable(table);
        return this;
    }

    public Delete withWhere(Expression where) {
        this.setWhere(where);
        return this;
    }

    public Delete withPreferringClause(PreferringClause preferringClause) {
        this.setPreferringClause(preferringClause);
        return this;
    }

    public Delete withHasFrom(boolean hasFrom) {
        this.setHasFrom(hasFrom);
        return this;
    }

    public Delete withModifierPriority(DeleteModifierPriority modifierPriority) {
        this.setModifierPriority(modifierPriority);
        return this;
    }

    public Delete withModifierIgnore(boolean modifierIgnore) {
        this.setModifierIgnore(modifierIgnore);
        return this;
    }

    public Delete withModifierQuick(boolean modifierQuick) {
        this.setModifierQuick(modifierQuick);
        return this;
    }

    public DeleteModifierPriority getModifierPriority() {
        return modifierPriority;
    }

    public void setModifierPriority(DeleteModifierPriority modifierPriority) {
        this.modifierPriority = modifierPriority;
    }

    public boolean isModifierIgnore() {
        return modifierIgnore;
    }

    public void setModifierIgnore(boolean modifierIgnore) {
        this.modifierIgnore = modifierIgnore;
    }

    public boolean isModifierQuick() {
        return modifierQuick;
    }

    public void setModifierQuick(boolean modifierQuick) {
        this.modifierQuick = modifierQuick;
    }

    public Delete addTables(Table... tables) {
        List<Table> collection = Optional.ofNullable(getTables()).orElseGet(ArrayList::new);
        Collections.addAll(collection, tables);
        return this.withTables(collection);
    }

    public Delete addTables(Collection<? extends Table> tables) {
        List<Table> collection = Optional.ofNullable(getTables()).orElseGet(ArrayList::new);
        collection.addAll(tables);
        return this.withTables(collection);
    }

    /**
     * The old method has been replaced by addUsingFromItemList.
     *
     * @param usingList
     * @return
     * @see Delete#addUsingFromItemList
     */
    @Deprecated
    public Delete addUsingList(Table... usingList) {
        List<Table> collection = Optional.ofNullable(getUsingList()).orElseGet(ArrayList::new);
        Collections.addAll(collection, usingList);
        return this.withUsingList(collection);
    }

    /**
     * New using syntax method.Supports the complete using syntax of pg, such as subqueries, etc.
     *
     * @param usingFromItemList
     * @return
     */
    public Delete addUsingFromItemList(FromItem... usingFromItemList) {
        List<FromItem> collection =
                Optional.ofNullable(getUsingFromItemList()).orElseGet(ArrayList::new);
        Collections.addAll(collection, usingFromItemList);
        return this.withUsingFromItemList(collection);
    }

    /**
     * The old method has been replaced by addUsingFromItemList.
     *
     * @param usingList
     * @return
     * @see Delete#addUsingFromItemList
     */
    @Deprecated
    public Delete addUsingList(Collection<? extends Table> usingList) {
        List<Table> collection = Optional.ofNullable(getUsingList()).orElseGet(ArrayList::new);
        collection.addAll(usingList);
        return this.withUsingList(collection);
    }

    /**
     * New using syntax method. Supports the complete using syntax of pg, such as subqueries, etc.
     *
     * @param usingFromItemList
     * @return
     */
    public Delete addUsingFromItemList(Collection<? extends Table> usingFromItemList) {
        List<FromItem> collection =
                Optional.ofNullable(getUsingFromItemList()).orElseGet(ArrayList::new);
        collection.addAll(usingFromItemList);
        return this.withUsingFromItemList(collection);
    }

    public Delete addJoins(Join... joins) {
        List<Join> collection = Optional.ofNullable(getJoins()).orElseGet(ArrayList::new);
        Collections.addAll(collection, joins);
        return this.withJoins(collection);
    }

    public Delete addJoins(Collection<? extends Join> joins) {
        List<Join> collection = Optional.ofNullable(getJoins()).orElseGet(ArrayList::new);
        collection.addAll(joins);
        return this.withJoins(collection);
    }

    public Delete addOrderByElements(OrderByElement... orderByElements) {
        List<OrderByElement> collection =
                Optional.ofNullable(getOrderByElements()).orElseGet(ArrayList::new);
        Collections.addAll(collection, orderByElements);
        return this.withOrderByElements(collection);
    }

    public Delete addOrderByElements(Collection<? extends OrderByElement> orderByElements) {
        List<OrderByElement> collection =
                Optional.ofNullable(getOrderByElements()).orElseGet(ArrayList::new);
        collection.addAll(orderByElements);
        return this.withOrderByElements(collection);
    }

    public <E extends Expression> E getWhere(Class<E> type) {
        return type.cast(getWhere());
    }

    /**
     * Return the content after using. Supports the complete using syntax of pg, such as subqueries,
     * etc.
     *
     * @return
     */
    public List<FromItem> getUsingFromItemList() {
        return usingFromItemList;
    }

    /**
     * Supports the complete using syntax of pg, such as subqueries, etc.
     *
     * @param usingFromItemList The content after using.
     */
    public void setUsingFromItemList(List<FromItem> usingFromItemList) {
        this.usingFromItemList = usingFromItemList;
    }

    /**
     * Returns the joins after the USING items, as in MySQL's
     * {@code DELETE FROM t1 USING t1 JOIN t2 ON t1.id = t2.id} or PostgreSQL's
     * {@code DELETE FROM t USING s JOIN u ON s.id = u.id WHERE ...}, or {@code null}. They are
     * rendered only when {@link #getUsingFromItemList()} is not empty. {@link #getJoins()} holds
     * the joins of the target table, written before USING.
     */
    public List<Join> getUsingJoins() {
        return usingJoins;
    }

    public void setUsingJoins(List<Join> usingJoins) {
        this.usingJoins = usingJoins;
    }

    public Delete withUsingJoins(List<Join> usingJoins) {
        setUsingJoins(usingJoins);
        return this;
    }

    public Delete addUsingJoins(Join... usingJoins) {
        List<Join> collection = Optional.ofNullable(getUsingJoins()).orElseGet(ArrayList::new);
        Collections.addAll(collection, usingJoins);
        return this.withUsingJoins(collection);
    }

    private static void appendJoinsTo(StringBuilder b, List<Join> joins) {
        if (joins != null) {
            for (Join join : joins) {
                if (join.isSimple()) {
                    b.append(", ").append(join);
                } else {
                    b.append(" ").append(join);
                }
            }
        }
    }
}

/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.select;

import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.schema.Column;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

@SuppressWarnings({"PMD.CyclomaticComplexity"})
public class Join extends ASTNodeAccessImpl {

    private final LinkedList<Expression> onExpressions = new LinkedList<>();
    private final LinkedList<Column> usingColumns = new LinkedList<>();
    private Alias usingAlias;
    private boolean asOf = false;
    private boolean outer = false;
    private boolean right = false;
    private boolean left = false;
    private boolean natural = false;
    private boolean global = false;
    private boolean full = false;
    private boolean inner = false;
    private boolean simple = false;
    private boolean cross = false;
    private boolean semi = false;
    private boolean anti = false;
    private Long approxNearest;
    private Expression similarity;
    private boolean any = false;
    private boolean all = false;
    private boolean straight = false;
    private boolean apply = false;
    private boolean fetch = false;
    private boolean array = false;
    private FromItem fromItem;
    private KSQLJoinWindow joinWindow;

    private JoinHint joinHint = null;

    /** Whether the join uses nearest-match ASOF semantics. */
    public boolean isAsOf() {
        return asOf;
    }

    public void setAsOf(boolean asOf) {
        this.asOf = asOf;
    }

    public Join withAsOf(boolean asOf) {
        setAsOf(asOf);
        return this;
    }

    public boolean isSimple() {
        return simple;
    }

    public void setSimple(boolean b) {
        simple = b;
    }

    public Join withSimple(boolean b) {
        this.setSimple(b);
        return this;
    }

    /**
     * A JOIN means INNER when the INNER keyword is set or when no other qualifier has been set.
     *
     * @return Tells, if a JOIN means a qualified INNER JOIN.
     */
    public boolean isInnerJoin() {
        return inner
                || !(
                /* Qualified Joins */
                left || right || full || outer

                /* Cross Join */
                        || cross

                        /* Natural Join */
                        || natural

                        /* Array Join */
                        || array);
    }

    /**
     * @return Tells, if the INNER keyword has been set.
     */
    public boolean isInner() {
        return inner;
    }

    /**
     * Sets the INNER keyword and switches off any contradicting qualifiers automatically. NATURAL
     * is kept, since NATURAL INNER JOIN is valid.
     */
    public void setInner(boolean b) {
        if (b) {
            left = false;
            right = false;
            outer = false;
            cross = false;
        }
        inner = b;
    }

    public Join withInner(boolean b) {
        this.setInner(b);
        return this;
    }

    public boolean isStraight() {
        return straight;
    }

    public void setStraight(boolean b) {
        straight = b;
    }

    public Join withStraight(boolean b) {
        this.setStraight(b);
        return this;
    }

    /**
     * Whether is a "OUTER" join
     *
     * @return true if is a "OUTER" join
     */
    public boolean isOuter() {
        return outer;
    }

    /**
     * Sets the OUTER keyword and switches off any contradicting qualifiers automatically.
     */
    public void setOuter(boolean b) {
        if (b) {
            inner = false;
        }
        outer = b;
    }

    public Join withOuter(boolean b) {
        this.setOuter(b);
        return this;
    }

    public boolean isApply() {
        return apply;
    }

    public void setApply(boolean apply) {
        this.apply = apply;
    }

    public Join withApply(boolean apply) {
        this.setApply(apply);
        return this;
    }

    /**
     * Whether is a "FETCH" join (JPQL/HQL)
     *
     * @return true if is a "FETCH" join
     */
    public boolean isFetch() {
        return fetch;
    }

    public void setFetch(boolean b) {
        fetch = b;
    }

    public Join withFetch(boolean b) {
        this.setFetch(b);
        return this;
    }

    /**
     * Whether is a "SEMI" join
     *
     * @return true if is a "SEMI" join
     */
    /**
     * DuckDB 2.0's similarity join:
     * {@code JOIN products APPROX NEAREST 2 BY SIMILARITY array_cosine_similarity(...)}.
     */
    public Long getApproxNearest() {
        return approxNearest;
    }

    public void setApproxNearest(Long approxNearest) {
        this.approxNearest = approxNearest;
    }

    public Join withApproxNearest(Long approxNearest) {
        setApproxNearest(approxNearest);
        return this;
    }

    public Expression getSimilarity() {
        return similarity;
    }

    public void setSimilarity(Expression similarity) {
        this.similarity = similarity;
    }

    public Join withSimilarity(Expression similarity) {
        setSimilarity(similarity);
        return this;
    }

    public boolean isAnti() {
        return anti;
    }

    public void setAnti(boolean b) {
        anti = b;
    }

    public Join withAnti(boolean b) {
        this.setAnti(b);
        return this;
    }

    public boolean isSemi() {
        return semi;
    }

    public void setSemi(boolean b) {
        semi = b;
    }

    public Join withSemi(boolean b) {
        this.setSemi(b);
        return this;
    }

    /**
     * Whether is an "ANY" join
     *
     * @return true if is an "ANY" join
     */
    public boolean isAny() {
        return any;
    }

    public void setAny(boolean b) {
        if (b) {
            all = false;
        }
        any = b;
    }

    public Join withAny(boolean b) {
        this.setAny(b);
        return this;
    }

    /**
     * Whether is an "ALL" join
     *
     * @return true if is an "ALL" join
     */
    public boolean isAll() {
        return all;
    }

    public void setAll(boolean b) {
        if (b) {
            any = false;
        }
        all = b;
    }

    public Join withAll(boolean b) {
        this.setAll(b);
        return this;
    }

    /**
     * Whether is a "LEFT" join
     *
     * @return true if is a "LEFT" join
     */
    public boolean isLeft() {
        return left;
    }

    /**
     * Sets the LEFT keyword and switches off any contradicting qualifiers automatically.
     */
    public void setLeft(boolean b) {
        if (b) {
            inner = false;
            right = false;
        }
        left = b;
    }

    public Join withLeft(boolean b) {
        this.setLeft(b);
        return this;
    }

    /**
     * Whether is a "RIGHT" join
     *
     * @return true if is a "RIGHT" join
     */
    public boolean isRight() {
        return right;
    }

    /**
     * Sets the RIGHT keyword and switches off any contradicting qualifiers automatically.
     */
    public void setRight(boolean b) {
        if (b) {
            inner = false;
            left = false;
        }
        right = b;
    }

    public Join withRight(boolean b) {
        this.setRight(b);
        return this;
    }

    /**
     * Whether is a "NATURAL" join
     *
     * @return true if is a "NATURAL" join
     */
    public boolean isNatural() {
        return natural;
    }

    public void setNatural(boolean b) {
        natural = b;
    }

    public boolean isGlobal() {
        return global;
    }

    public void setGlobal(boolean b) {
        global = b;
    }

    public Join withNatural(boolean b) {
        this.setNatural(b);
        return this;
    }

    /**
     * Whether is a "FULL" join
     *
     * @return true if is a "FULL" join
     */
    public boolean isFull() {
        return full;
    }

    public void setFull(boolean b) {
        full = b;
    }

    public Join withFull(boolean b) {
        this.setFull(b);
        return this;
    }

    public boolean isCross() {
        return cross;
    }

    public void setCross(boolean cross) {
        this.cross = cross;
    }

    public Join withCross(boolean cross) {
        this.setCross(cross);
        return this;
    }

    public boolean isArray() {
        return array;
    }

    public void setArray(boolean array) {
        this.array = array;
    }

    public Join withArray(boolean array) {
        this.setArray(array);
        return this;
    }

    /**
     * Returns the right item of the join
     */
    @Deprecated
    public FromItem getRightItem() {
        return fromItem;
    }

    @Deprecated
    public void setRightItem(FromItem item) {
        fromItem = item;
    }

    @Deprecated
    public Join withRightItem(FromItem item) {
        this.setFromItem(item);
        return this;
    }

    public FromItem getFromItem() {
        return fromItem;
    }

    public Join setFromItem(FromItem fromItem) {
        this.fromItem = fromItem;
        return this;
    }

    /**
     * Returns the "ON" expression (if any)
     */
    @Deprecated
    public Expression getOnExpression() {
        return onExpressions.get(0);
    }

    @Deprecated
    public void setOnExpression(Expression expression) {
        onExpressions.add(0, expression);
    }

    public Collection<Expression> getOnExpressions() {
        return onExpressions;
    }

    public Join setOnExpressions(Collection<Expression> expressions) {
        onExpressions.clear();
        onExpressions.addAll(expressions);
        return this;
    }

    @Deprecated
    public Join withOnExpression(Expression expression) {
        this.setOnExpression(expression);
        return this;
    }

    public Join addOnExpression(Expression expression) {
        onExpressions.add(expression);
        return this;
    }

    /**
     * Returns the "USING" list of {@link net.sf.jsqlparser.schema.Column}s (if any)
     */
    public List<Column> getUsingColumns() {
        return usingColumns;
    }

    public void setUsingColumns(List<Column> list) {
        usingColumns.clear();
        usingColumns.addAll(list);
    }

    public Join withUsingColumns(List<Column> list) {
        this.setUsingColumns(list);
        return this;
    }

    /**
     * The alias of the USING columns, as in PostgreSQL's {@code a JOIN b USING (id) AS j}: a table
     * alias that exposes only the columns listed in USING. Null when there is none.
     */
    public Alias getUsingAlias() {
        return usingAlias;
    }

    public void setUsingAlias(Alias usingAlias) {
        this.usingAlias = usingAlias;
    }

    public Join withUsingAlias(Alias usingAlias) {
        this.setUsingAlias(usingAlias);
        return this;
    }

    public boolean isWindowJoin() {
        return joinWindow != null;
    }

    /**
     * Return the "WITHIN" join window (if any)
     *
     * @return
     */
    public KSQLJoinWindow getJoinWindow() {
        return joinWindow;
    }

    public void setJoinWindow(KSQLJoinWindow joinWindow) {
        this.joinWindow = joinWindow;
    }

    public Join withJoinWindow(KSQLJoinWindow joinWindow) {
        this.setJoinWindow(joinWindow);
        return this;
    }

    public JoinHint getJoinHint() {
        return joinHint;
    }

    public Join setJoinHint(JoinHint joinHint) {
        this.joinHint = joinHint;
        return this;
    }

    /** Appends the join modifiers shared by model rendering and expression deparsers. */
    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NPathComplexity"})
    public StringBuilder appendJoinTypeTo(StringBuilder builder) {
        if (isAsOf()) {
            builder.append("ASOF ");
        }
        if (isNatural()) {
            builder.append("NATURAL ");
        }

        if (isAny()) {
            builder.append("ANY ");
        } else if (isAll()) {
            builder.append("ALL ");
        }

        if (isRight()) {
            builder.append("RIGHT ");
        } else if (isFull()) {
            builder.append("FULL ");
        } else if (isLeft()) {
            builder.append("LEFT ");
        } else if (isCross()) {
            builder.append("CROSS ");
        }

        if (isOuter()) {
            builder.append("OUTER ");
        } else if (isInner()) {
            builder.append("INNER ");
        } else if (isSemi()) {
            builder.append("SEMI ");
        } else if (isAnti()) {
            builder.append("ANTI ");
        }

        if (isArray()) {
            builder.append("ARRAY ");
        }

        return builder;
    }

    /** Appends the join keyword, hint and FETCH modifier, followed by a space. */
    public StringBuilder appendJoinKeywordTo(StringBuilder builder) {
        if (isStraight()) {
            builder.append("STRAIGHT_JOIN ");
        } else if (isApply()) {
            builder.append("APPLY ");
        } else {
            if (joinHint != null && joinHint.getPosition() == JoinHint.Position.BEFORE_JOIN) {
                builder.append(joinHint).append(' ');
            }
            builder.append("JOIN ");
            if (joinHint != null && joinHint.getPosition() == JoinHint.Position.AFTER_JOIN) {
                builder.append(joinHint).append(' ');
            }
            if (fetch) {
                builder.append("FETCH ");
            }
        }
        return builder;
    }

    @Override
    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NPathComplexity"})
    public String toString() {
        StringBuilder builder = new StringBuilder();

        if (isGlobal()) {
            builder.append("GLOBAL ");
        }

        if (isSimple() && isOuter()) {
            builder.append("OUTER ").append(fromItem);
        } else if (isSimple()) {
            builder.append(fromItem);
        } else {
            appendJoinTypeTo(builder);
            appendJoinKeywordTo(builder);

            builder.append(fromItem).append((joinWindow != null) ? " WITHIN " + joinWindow : "");
        }

        if (approxNearest != null) {
            builder.append(" APPROX NEAREST ").append(approxNearest)
                    .append(" BY SIMILARITY ").append(similarity);
        }

        for (Expression onExpression : onExpressions) {
            builder.append(" ON ").append(onExpression);
        }
        appendUsingTo(builder);

        return builder.toString();
    }

    /**
     * Appends {@code USING (columns) [AS alias]} with a leading space, or nothing when the join has
     * no USING columns.
     */
    public StringBuilder appendUsingTo(StringBuilder builder) {
        if (!usingColumns.isEmpty()) {
            builder.append(PlainSelect.getFormattedList(usingColumns, "USING", true, true));
            if (usingAlias != null) {
                builder.append(" AS ").append(usingAlias.getName());
            }
        }
        return builder;
    }

    public Join addUsingColumns(Column... usingColumns) {
        List<Column> collection = Optional.ofNullable(getUsingColumns()).orElseGet(ArrayList::new);
        Collections.addAll(collection, usingColumns);
        return this.withUsingColumns(collection);
    }

    public Join addUsingColumns(Collection<? extends Column> usingColumns) {
        List<Column> collection = Optional.ofNullable(getUsingColumns()).orElseGet(ArrayList::new);
        collection.addAll(usingColumns);
        return this.withUsingColumns(collection);
    }
}

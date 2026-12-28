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

import java.util.Locale;
import net.sf.jsqlparser.expression.JdbcParameter;

import java.io.Serializable;
import java.util.function.Consumer;

public class First implements Serializable {

    private Keyword keyword;
    private Long rowCount;
    private JdbcParameter jdbcParameter;
    private String variable;

    public Long getRowCount() {
        return rowCount;
    }

    public void setRowCount(Long rowCount) {
        this.rowCount = rowCount;
    }

    public JdbcParameter getJdbcParameter() {
        return jdbcParameter;
    }

    public void setJdbcParameter(JdbcParameter jdbcParameter) {
        this.jdbcParameter = jdbcParameter;
    }

    public Keyword getKeyword() {
        return keyword;
    }

    public void setKeyword(Keyword keyword) {
        this.keyword = keyword;
    }

    public String getVariable() {
        return variable;
    }

    public void setVariable(String variable) {
        this.variable = variable;
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        return appendTo(builder, builder::append).toString();
    }

    public StringBuilder appendTo(StringBuilder builder,
            Consumer<JdbcParameter> parameterAppender) {
        builder.append(keyword.name()).append(' ');
        if (rowCount != null) {
            builder.append(rowCount);
        } else if (jdbcParameter != null) {
            parameterAppender.accept(jdbcParameter);
        } else if (variable != null) {
            builder.append(variable);
        }
        return builder;
    }

    public First withKeyword(Keyword keyword) {
        this.setKeyword(keyword);
        return this;
    }

    public First withRowCount(Long rowCount) {
        this.setRowCount(rowCount);
        return this;
    }

    public First withJdbcParameter(JdbcParameter jdbcParameter) {
        this.setJdbcParameter(jdbcParameter);
        return this;
    }

    public First withVariable(String variable) {
        this.setVariable(variable);
        return this;
    }

    public enum Keyword {
        FIRST, LIMIT;

        public static Keyword from(String keyword) {
            return Enum.valueOf(Keyword.class, keyword.toUpperCase(Locale.ROOT));
        }
    }
}

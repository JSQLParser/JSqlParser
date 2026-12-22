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

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Represents the database type for a {@code SEQUENCE}
 */
public class Sequence extends AbstractSchemaObjectName {


    private List<Parameter> parameters;
    private String dataType;
    private SequenceOwnership ownership;

    public SequenceOwnership getOwnership() {
        return ownership;
    }

    public void setOwnership(SequenceOwnership ownership) {
        this.ownership = ownership;
    }

    public Sequence() {}

    public Sequence(List<String> partItems) {
        super(partItems);
    }

    public List<Parameter> getParameters() {
        return parameters;
    }

    public void setParameters(List<Parameter> parameters) {
        this.parameters = parameters;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public Sequence withDataType(String dataType) {
        this.setDataType(dataType);
        return this;
    }

    public Sequence withDatabase(Database database) {
        setDatabase(database);
        return this;
    }

    public Sequence withSchemaName(String string) {
        setSchemaName(string);
        return this;
    }

    public Sequence withName(String string) {
        setName(string);
        return this;
    }

    @Override
    public String toString() {
        StringBuilder sql = new StringBuilder(getFullyQualifiedName());
        if (dataType != null) {
            sql.append(" AS ").append(dataType);
        }
        if (parameters != null) {
            for (Sequence.Parameter parameter : parameters) {
                sql.append(" ").append(parameter.formatParameter());
            }
        }
        if (ownership != null) {
            sql.append(' ').append(ownership);
        }
        return sql.toString();
    }

    public Sequence withParameters(List<Parameter> parameters) {
        this.setParameters(parameters);
        return this;
    }

    public Sequence addParameters(Parameter... parameters) {
        List<Parameter> collection = Optional.ofNullable(getParameters()).orElseGet(ArrayList::new);
        Collections.addAll(collection, parameters);
        return this.withParameters(collection);
    }

    public Sequence addParameters(Collection<? extends Parameter> parameters) {
        List<Parameter> collection = Optional.ofNullable(getParameters()).orElseGet(ArrayList::new);
        collection.addAll(parameters);
        return this.withParameters(collection);
    }

    /**
     * The available parameters to a sequence
     */
    public enum ParameterType {
        INCREMENT_BY, INCREMENT, START_WITH, START, RESTART_WITH, MAXVALUE, NOMAXVALUE, MINVALUE, NOMINVALUE, CYCLE, NOCYCLE, CACHE, NOCACHE, ORDER, NOORDER, KEEP, NOKEEP, SESSION, GLOBAL, NO_MINVALUE, NO_MAXVALUE, NO_CYCLE, SEQUENCE_NAME, LOGGED, UNLOGGED;

        public static ParameterType from(String type) {
            return Enum.valueOf(ParameterType.class, type.toUpperCase(Locale.ROOT));
        }
    }

    /**
     * Represents a parameter when declaring a sequence
     */
    public static class Parameter implements java.io.Serializable {

        private final ParameterType option;
        private BigInteger value;
        private Sequence sequenceName;

        public Parameter(ParameterType option) {
            this.option = option;
        }

        /**
         * Returns the numeric value of this parameter.
         *
         * @throws ArithmeticException if the value does not fit into a long, see
         *         {@link #getBigIntegerValue()}
         */
        public Long getValue() {
            return value != null ? value.longValueExact() : null;
        }

        /** Returns the numeric value of this parameter, which may exceed the range of a long. */
        public BigInteger getBigIntegerValue() {
            return value;
        }

        public void setBigIntegerValue(BigInteger value) {
            this.value = value;
        }

        public Parameter withBigIntegerValue(BigInteger value) {
            this.setBigIntegerValue(value);
            return this;
        }

        public ParameterType getOption() {
            return option;
        }

        /** The sequence named by an identity declaration's SEQUENCE NAME option. */
        public Sequence getSequenceName() {
            return sequenceName;
        }

        public void setSequenceName(Sequence sequenceName) {
            this.sequenceName = sequenceName;
        }

        public Parameter withSequenceName(Sequence sequenceName) {
            setSequenceName(sequenceName);
            return this;
        }

        @Override
        public String toString() {
            return formatParameter();
        }

        public void setValue(Long value) {
            this.value = value != null ? BigInteger.valueOf(value) : null;
        }

        public String formatParameter() {
            switch (option) {
                case SEQUENCE_NAME:
                    return "SEQUENCE NAME " + sequenceName.getFullyQualifiedName();
                case INCREMENT_BY:
                    return prefix("INCREMENT BY");
                case INCREMENT:
                    return prefix("INCREMENT");
                case START_WITH:
                    return prefix("START WITH");
                case START:
                    return prefix("START");
                case RESTART_WITH:
                    if (value != null) {
                        return prefix("RESTART WITH");
                    } else {
                        return "RESTART";
                    }
                case MAXVALUE:
                case MINVALUE:
                case CACHE:
                    return prefix(option.name());
                case NO_MINVALUE:
                case NO_MAXVALUE:
                case NO_CYCLE:
                    return option.name().replace('_', ' ');
                default:
                    // fallthrough just return option name
                    return option.name();
            }
        }

        private String prefix(String prefix) {
            return prefix + " " + value;
        }

        public Parameter withValue(Long value) {
            this.setValue(value);
            return this;
        }
    }
}

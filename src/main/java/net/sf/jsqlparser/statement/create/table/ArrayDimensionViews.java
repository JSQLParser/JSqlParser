/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import java.io.Serializable;
import java.math.BigInteger;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/** Write-through views between the original Integer and exact BigInteger array dimensions. */
abstract class ArrayDimensionViews<N extends Number> extends AbstractList<N>
        implements Serializable {
    private ArrayDimensionViews() {}

    static List<Integer> asIntegers(List<BigInteger> values) {
        return values == null ? null : new IntegerView(values);
    }

    static List<BigInteger> asBigIntegers(List<Integer> values) {
        if (values instanceof IntegerView) {
            return ((IntegerView) values).dimensions;
        }
        return values == null ? null : new BigIntegerView(values);
    }

    private static BigInteger widen(Integer value) {
        return value == null ? null : BigInteger.valueOf(value);
    }

    private static Integer narrow(BigInteger value) {
        return value == null ? null : value.intValueExact();
    }

    abstract List<?> backingList();

    @Override
    public int size() {
        return backingList().size();
    }

    @Override
    public boolean addAll(Collection<? extends N> values) {
        return addAll(size(), values);
    }

    @Override
    public boolean addAll(int index, Collection<? extends N> values) {
        // The source can be another view of this list, including a sublist.
        return super.addAll(index, new ArrayList<>(values));
    }

    @Override
    protected void removeRange(int fromIndex, int toIndex) {
        // Neither clear() nor subList(...).clear() needs to narrow the removed values.
        backingList().subList(fromIndex, toIndex).clear();
    }

    private static final class IntegerView extends ArrayDimensionViews<Integer> {
        private final List<BigInteger> dimensions;

        IntegerView(List<BigInteger> dimensions) {
            this.dimensions = dimensions;
        }

        @Override
        List<?> backingList() {
            return dimensions;
        }

        @Override
        public Integer get(int index) {
            return narrow(dimensions.get(index));
        }

        @Override
        public List<Integer> subList(int fromIndex, int toIndex) {
            return new IntegerView(dimensions.subList(fromIndex, toIndex));
        }

        @Override
        public Integer set(int index, Integer value) {
            // Check the return value before mutating the underlying list.
            Integer previous = get(index);
            dimensions.set(index, widen(value));
            return previous;
        }

        @Override
        public void add(int index, Integer value) {
            dimensions.add(index, widen(value));
        }

        @Override
        public Integer remove(int index) {
            Integer previous = get(index);
            dimensions.remove(index);
            return previous;
        }
    }

    /** Preserve the alias passed to setArrayData until a write cannot fit in that list. */
    private static final class BigIntegerView extends ArrayDimensionViews<BigInteger> {
        private List<Integer> original;
        private List<BigInteger> expanded;

        BigIntegerView(List<Integer> original) {
            this.original = original;
        }

        private void expandIfNeeded(BigInteger value) {
            if (original != null && value != null && value.bitLength() >= Integer.SIZE) {
                expanded = new ArrayList<>(this);
                original = null;
            }
        }

        @Override
        List<?> backingList() {
            return original != null ? original : expanded;
        }

        @Override
        public BigInteger get(int index) {
            return original != null ? widen(original.get(index)) : expanded.get(index);
        }

        @Override
        public BigInteger set(int index, BigInteger value) {
            Objects.checkIndex(index, size());
            expandIfNeeded(value);
            return original != null ? widen(original.set(index, narrow(value)))
                    : expanded.set(index, value);
        }

        @Override
        public void add(int index, BigInteger value) {
            Objects.checkIndex(index, size() + 1);
            expandIfNeeded(value);
            if (original != null) {
                original.add(index, narrow(value));
            } else {
                expanded.add(index, value);
            }
        }

        @Override
        public BigInteger remove(int index) {
            return original != null ? widen(original.remove(index)) : expanded.remove(index);
        }
    }
}

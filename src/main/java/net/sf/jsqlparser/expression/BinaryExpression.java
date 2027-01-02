/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.expression;

import net.sf.jsqlparser.expression.operators.arithmetic.Addition;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseAnd;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseLeftShift;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseOr;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseRightShift;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseXor;
import net.sf.jsqlparser.expression.operators.arithmetic.Concat;
import net.sf.jsqlparser.expression.operators.arithmetic.Division;
import net.sf.jsqlparser.expression.operators.arithmetic.IntegerDivision;
import net.sf.jsqlparser.expression.operators.arithmetic.Modulo;
import net.sf.jsqlparser.expression.operators.arithmetic.Multiplication;
import net.sf.jsqlparser.expression.operators.arithmetic.Subtraction;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.conditional.XorExpression;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Iterator;

/**
 * A basic class for binary expressions, that is expressions having a left member and a right member
 * which are in turn expressions.
 */
public abstract class BinaryExpression extends ASTNodeAccessImpl implements Expression {

    /** Binding strength of OR and XOR, the operators binding least tightly. */
    public static final int PRECEDENCE_OR = 1;
    /** Binding strength of AND. */
    public static final int PRECEDENCE_AND = 2;
    /** Binding strength of the comparison operators, and the default. */
    public static final int PRECEDENCE_COMPARISON = 3;
    /** Binding strength of {@code |}, {@code &}, the shifts and the distance operators. */
    public static final int PRECEDENCE_BITWISE = 4;
    /** Binding strength of {@code +}, {@code -} and {@code ||}. */
    public static final int PRECEDENCE_ADDITIVE = 5;
    /** Binding strength of {@code *}, {@code /}, {@code %} and {@code DIV}. */
    public static final int PRECEDENCE_MULTIPLICATIVE = 6;
    /** Binding strength of {@code ^} and {@code **}, the operators binding most tightly. */
    public static final int PRECEDENCE_POWER = 7;

    private Expression leftExpression;
    private Expression rightExpression;

    public BinaryExpression() {}

    public BinaryExpression(Expression leftExpression, Expression rightExpression) {
        this.leftExpression = leftExpression;
        this.rightExpression = rightExpression;
    }

    public static Expression build(Class<? extends BinaryExpression> clz, Expression... expressions)
            throws NoSuchMethodException, InvocationTargetException, InstantiationException,
            IllegalAccessException {
        switch (expressions.length) {
            case 0:
                return new NullValue();
            case 1:
                return expressions[0];
            default:
                Iterator<Expression> it = Arrays.stream(expressions).iterator();

                Expression leftExpression = it.next();
                Expression rightExpression = it.next();
                BinaryExpression binaryExpression =
                        clz.getConstructor(Expression.class, Expression.class)
                                .newInstance(leftExpression, rightExpression);

                while (it.hasNext()) {
                    rightExpression = it.next();
                    binaryExpression = clz.getConstructor(Expression.class, Expression.class)
                            .newInstance(binaryExpression, rightExpression);
                }
                return binaryExpression;
        }
    }

    public static Expression add(Expression... expressions) {
        try {
            return build(Addition.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression bitAnd(Expression... expressions) {
        try {
            return build(BitwiseAnd.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression bitShiftLeft(Expression... expressions) {
        try {
            return build(BitwiseLeftShift.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression multiply(Expression... expressions) {
        try {
            return build(Multiplication.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression bitOr(Expression... expressions) {
        try {
            return build(BitwiseOr.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression bitShiftRight(Expression... expressions) {
        try {
            return build(BitwiseRightShift.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression bitXor(Expression... expressions) {
        try {
            return build(BitwiseXor.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression concat(Expression... expressions) {
        try {
            return build(Concat.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression divide(Expression... expressions) {
        try {
            return build(Division.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression divideInt(Expression... expressions) {
        try {
            return build(IntegerDivision.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression modulo(Expression... expressions) {
        try {
            return build(Modulo.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression subtract(Expression... expressions) {
        try {
            return build(Subtraction.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression or(Expression... expressions) {
        try {
            return build(OrExpression.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression xor(Expression... expressions) {
        try {
            return build(XorExpression.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public static Expression and(Expression... expressions) {
        try {
            return build(AndExpression.class, expressions);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException
                | IllegalAccessException e) {
            // this should never happen, at least I don't see how
            throw new RuntimeException(e);
        }
    }

    public Expression getLeftExpression() {
        return leftExpression;
    }

    public void setLeftExpression(Expression expression) {
        leftExpression = expression;
    }

    public Expression getRightExpression() {
        return rightExpression;
    }

    public void setRightExpression(Expression expression) {
        rightExpression = expression;
    }

    public BinaryExpression withLeftExpression(Expression expression) {
        setLeftExpression(expression);
        return this;
    }

    public BinaryExpression withRightExpression(Expression expression) {
        setRightExpression(expression);
        return this;
    }

    @Override
    public String toString() {
        return // (not ? "NOT " : "") +
        operandToString(getLeftExpression()) + " " + getStringExpression() + " "
                + operandToString(getRightExpression(), true);
    }

    public abstract String getStringExpression();

    /**
     * How tightly this operator binds, higher binding more tightly, on the levels the grammar
     * parses with. Operators sharing a level are left associative. A dialect may re-tier single
     * operators, which the levels here do not follow.
     *
     * @return one of the {@code PRECEDENCE_} constants
     */
    public int getPrecedence() {
        return PRECEDENCE_COMPARISON;
    }

    /**
     * Whether an operand has to be written within parentheses to keep the meaning of this
     * expression. An operand binding less tightly than this operator parses back as a different
     * tree when it is written without them. Operands of the same level are left as they are, the
     * grammar reading them left to right in either case.
     *
     * @param operand the operand about to be written
     */
    public boolean operandNeedsParentheses(Expression operand) {
        return operand instanceof BinaryExpression
                && ((BinaryExpression) operand).getPrecedence() < getPrecedence();
    }

    /**
     * Whether a right operand has to be written within parentheses to keep the meaning of this
     * expression. The grammar reads one level left to right, so a right operand of the same level
     * parses back into a left nested tree. That still means the same for a chain of {@code +}, but
     * not once a {@code -} follows, and at the multiplicative level and above not at all, a
     * {@code %} or {@code /} nested inside the operand being enough to change the result.
     * {@code AND} and {@code OR} keep their chains flat either way.
     *
     * @param operand the right operand about to be written
     */
    public boolean rightOperandNeedsParentheses(Expression operand) {
        return operandNeedsParentheses(operand)
                || operand instanceof BinaryExpression
                        && ((BinaryExpression) operand).getPrecedence() == getPrecedence()
                        && (getPrecedence() >= PRECEDENCE_MULTIPLICATIVE
                                || this instanceof Subtraction);
    }

    protected String operandToString(Expression operand) {
        return operandToString(operand, false);
    }

    protected String operandToString(Expression operand, boolean rightOperand) {
        boolean parentheses = rightOperand ? rightOperandNeedsParentheses(operand)
                : operandNeedsParentheses(operand);
        return parentheses ? "(" + operand + ")" : String.valueOf(operand);
    }

    public <E extends Expression> E getLeftExpression(Class<E> type) {
        return type.cast(getLeftExpression());
    }

    public <E extends Expression> E getRightExpression(Class<E> type) {
        return type.cast(getRightExpression());
    }
}

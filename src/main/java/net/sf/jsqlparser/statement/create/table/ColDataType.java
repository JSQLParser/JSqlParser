/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.table;

import net.sf.jsqlparser.expression.IntervalQualifier;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.statement.select.PlainSelect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.util.stream.Collectors.joining;

/**
 * A data type as written: its name, the arguments in parentheses after the name, and the clauses
 * around them (MySQL modifiers, array dimensions, a character set, an INTERVAL qualifier and a SQL
 * Server XML schema collection). For VARCHAR(255) the name is VARCHAR and the arguments are [255];
 * for TIMESTAMP(3) WITH TIME ZONE the name is TIMESTAMP WITH TIME ZONE and the arguments are [3].
 */
public class ColDataType extends ASTNodeAccessImpl {

    /** A zoned date-time type, whose precision is written after its first word. */
    private static final Pattern ZONED_TYPE_NAME = Pattern.compile(
            "(?i)(DATE|DATETIME|TIME|TIMESTAMP|TIMESTAMPTZ)(\\s+WITH(?:OUT)?(?:\\s+LOCAL)?\\s+TIME\\s+ZONE)");

    public enum Signedness {
        SIGNED, UNSIGNED
    }

    public enum TypeModifier {
        SIGNED, UNSIGNED, ZEROFILL
    }

    public enum NationalCharacterType {
        CHAR, VARCHAR
    }

    /**
     * Spelling of a character set clause. The MySQL shorthands ASCII, UNICODE and BYTE also select
     * a character set: latin1, ucs2 and binary.
     */
    public enum CharacterSetSyntax {
        CHARACTER_SET, CHARSET, ASCII, UNICODE, BYTE
    }

    private String dataType;
    private List<String> argumentsStringList;
    private String characterSet;
    private CharacterSetSyntax characterSetSyntax = CharacterSetSyntax.CHARACTER_SET;
    private IntervalQualifier intervalQualifier;
    private List<Integer> arrayData = new ArrayList<Integer>();
    private boolean usingArrayKeyword;

    /** ARRAY or ARRAY[n] spelling; arrayData still contains the single dimension. */
    public boolean isUsingArrayKeyword() {
        return usingArrayKeyword;
    }

    public void setUsingArrayKeyword(boolean usingArrayKeyword) {
        this.usingArrayKeyword = usingArrayKeyword;
    }

    private Signedness signedness;
    private boolean zerofill;
    private List<TypeModifier> typeModifiers;
    private NationalCharacterType nationalCharacterType;
    private XmlTypeModifier xmlTypeModifier;

    public ColDataType() {
        // empty constructor
    }

    public ColDataType(String dataType) {
        this.dataType = dataType;
    }

    /**
     * The arguments in parentheses after the name, each as written, e.g. [255] for VARCHAR(255),
     * [10, 2] for DECIMAL(10, 2), [MAX] for VARCHAR(MAX), [10 CHAR] for VARCHAR2(10 CHAR) or ['a',
     * 'b'] for ENUM('a', 'b'). Returns null when the type has no arguments.
     */
    public List<String> getArgumentsStringList() {
        return argumentsStringList;
    }

    public void setArgumentsStringList(List<String> list) {
        argumentsStringList = list;
    }

    /**
     * The name of the type without its arguments, e.g. VARCHAR for VARCHAR(255), DOUBLE PRECISION
     * or TIMESTAMP WITH TIME ZONE. A qualified or quoted name is kept as written.
     */
    public String getDataType() {
        return dataType;
    }

    public void setDataType(String string) {
        dataType = string;
    }

    public void setDataType(List<String> list) {
        dataType = list.stream().collect(joining("."));
    }

    /**
     * Returns the character set name, resolving ASCII to latin1, UNICODE to ucs2 and BYTE to
     * binary.
     */
    public String getCharacterSet() {
        return characterSet;
    }

    public void setCharacterSet(String characterSet) {
        this.characterSet = characterSet;
        if (isShorthand(characterSetSyntax)) {
            characterSetSyntax = CharacterSetSyntax.CHARACTER_SET;
        }
    }

    public CharacterSetSyntax getCharacterSetSyntax() {
        return characterSetSyntax;
    }

    /**
     * Selects the clause spelling. ASCII selects latin1, UNICODE ucs2 and BYTE binary; the explicit
     * spellings retain the current character set. Calling {@link #setCharacterSet(String)} after a
     * shorthand switches to CHARACTER SET.
     */
    public void setCharacterSetSyntax(CharacterSetSyntax characterSetSyntax) {
        this.characterSetSyntax = Objects.requireNonNull(characterSetSyntax, "characterSetSyntax");
        if (characterSetSyntax == CharacterSetSyntax.ASCII) {
            characterSet = "latin1";
        } else if (characterSetSyntax == CharacterSetSyntax.UNICODE) {
            characterSet = "ucs2";
        } else if (characterSetSyntax == CharacterSetSyntax.BYTE) {
            characterSet = "binary";
        }
    }

    private static boolean isShorthand(CharacterSetSyntax syntax) {
        return syntax == CharacterSetSyntax.ASCII || syntax == CharacterSetSyntax.UNICODE
                || syntax == CharacterSetSyntax.BYTE;
    }

    public ColDataType withCharacterSetSyntax(CharacterSetSyntax characterSetSyntax) {
        setCharacterSetSyntax(characterSetSyntax);
        return this;
    }

    public IntervalQualifier getIntervalQualifier() {
        return intervalQualifier;
    }

    public void setIntervalQualifier(IntervalQualifier intervalQualifier) {
        this.intervalQualifier = intervalQualifier;
    }

    public List<Integer> getArrayData() {
        return arrayData;
    }

    public void setArrayData(List<Integer> arrayData) {
        this.arrayData = arrayData;
    }

    public Signedness getSignedness() {
        return signedness;
    }

    public void setSignedness(Signedness signedness) {
        this.signedness = signedness;
    }

    public boolean isZerofill() {
        return zerofill;
    }

    public void setZerofill(boolean zerofill) {
        this.zerofill = zerofill;
    }

    /** Returns MySQL numeric modifiers in their original order, including repetitions. */
    public List<TypeModifier> getTypeModifiers() {
        return typeModifiers;
    }

    public void setTypeModifiers(List<TypeModifier> typeModifiers) {
        this.typeModifiers = typeModifiers;
        signedness = null;
        zerofill = false;
        if (typeModifiers != null) {
            for (TypeModifier modifier : typeModifiers) {
                updateEffectiveModifier(modifier);
            }
        }
    }

    public void addTypeModifier(TypeModifier typeModifier) {
        if (typeModifiers == null) {
            typeModifiers = new ArrayList<>();
        }
        typeModifiers.add(typeModifier);
        updateEffectiveModifier(typeModifier);
    }

    private void updateEffectiveModifier(TypeModifier modifier) {
        switch (modifier) {
            case SIGNED:
                signedness = Signedness.SIGNED;
                break;
            case UNSIGNED:
                signedness = Signedness.UNSIGNED;
                break;
            case ZEROFILL:
                zerofill = true;
                break;
            default:
                break;
        }
    }

    public NationalCharacterType getNationalCharacterType() {
        return nationalCharacterType;
    }

    public void setNationalCharacterType(NationalCharacterType nationalCharacterType) {
        this.nationalCharacterType = nationalCharacterType;
    }

    public boolean isNational() {
        return nationalCharacterType != null;
    }

    public XmlTypeModifier getXmlTypeModifier() {
        return xmlTypeModifier;
    }

    public void setXmlTypeModifier(XmlTypeModifier xmlTypeModifier) {
        this.xmlTypeModifier = xmlTypeModifier;
    }

    public ColDataType withXmlTypeModifier(XmlTypeModifier xmlTypeModifier) {
        setXmlTypeModifier(xmlTypeModifier);
        return this;
    }

    /**
     * The first argument as a number, e.g. 255 for VARCHAR(255), 10 for DECIMAL(10, 2) and for
     * VARCHAR2(10 CHAR), or 3 for TIMESTAMP(3) WITH TIME ZONE. Returns null when the type has no
     * arguments, or when the first argument is not a number that fits an int, such as MAX, the * of
     * NUMBER(*, 2) or a name. {@link #getArgumentsStringList()} has every argument as written.
     */
    public Integer getPrecision() {
        if (argumentsStringList == null || argumentsStringList.isEmpty()) {
            return null;
        }
        String first = argumentsStringList.get(0).trim();
        int unit = first.indexOf(' ');
        if (unit > 0 && isLengthUnit(first.substring(unit + 1).trim())) {
            first = first.substring(0, unit);
        }
        return first.startsWith("-") ? null : toInteger(first);
    }

    /**
     * The second argument as a number when there are two, e.g. 2 for DECIMAL(10, 2) and for
     * NUMBER(*, 2), or -3 for PostgreSQL's NUMERIC(2, -3). Returns null otherwise.
     */
    public Integer getScale() {
        if (argumentsStringList == null || argumentsStringList.size() != 2) {
            return null;
        }
        String first = argumentsStringList.get(0).trim();
        return "*".equals(first) || getPrecision() != null
                ? toInteger(argumentsStringList.get(1).trim())
                : null;
    }

    private static boolean isLengthUnit(String word) {
        return "BYTE".equalsIgnoreCase(word) || "CHAR".equalsIgnoreCase(word);
    }

    private static Integer toInteger(String argument) {
        if (!argument.matches("-?\\d{1,10}")) {
            return null;
        }
        long value = Long.parseLong(argument);
        return value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE ? (int) value : null;
    }

    @Override
    public String toString() {
        StringBuilder arraySpec = new StringBuilder();
        if (usingArrayKeyword && !arrayData.isEmpty()) {
            arraySpec.append(" ARRAY");
        }
        for (Integer item : arrayData) {
            if (usingArrayKeyword && item == null) {
                continue;
            }
            arraySpec.append("[");
            if (item != null) {
                arraySpec.append(item);
            }
            arraySpec.append("]");
        }
        String arguments = argumentsStringList != null && !argumentsStringList.isEmpty()
                ? PlainSelect.getStringList(argumentsStringList, true, true)
                : null;
        Matcher zoned =
                arguments != null && dataType != null ? ZONED_TYPE_NAME.matcher(dataType) : null;
        String typeWithArguments = zoned != null && zoned.matches()
                ? zoned.group(1) + arguments + zoned.group(2)
                : dataType
                        + (intervalQualifier != null ? " " + intervalQualifier.toString() : "")
                        + (xmlTypeModifier != null ? " " + xmlTypeModifier : "")
                        + (arguments != null ? " " + arguments : "");
        return typeWithArguments
                + (typeModifiers != null && !typeModifiers.isEmpty()
                        ? " " + PlainSelect.getStringList(typeModifiers, false, false)
                        : (signedness != null ? " " + signedness : "")
                                + (zerofill ? " ZEROFILL" : ""))
                + arraySpec.toString()
                + characterSetClause();
    }

    private String characterSetClause() {
        if (characterSet == null) {
            return "";
        }
        switch (characterSetSyntax) {
            case ASCII:
            case UNICODE:
            case BYTE:
                return " " + characterSetSyntax;
            case CHARSET:
                return " CHARSET " + characterSet;
            default:
                return " CHARACTER SET " + characterSet;
        }
    }

    public ColDataType withDataType(String dataType) {
        this.setDataType(dataType);
        return this;
    }

    public ColDataType withArgumentsStringList(List<String> argumentsStringList) {
        this.setArgumentsStringList(argumentsStringList);
        return this;
    }

    public ColDataType withCharacterSet(String characterSet) {
        this.setCharacterSet(characterSet);
        return this;
    }

    public ColDataType withIntervalQualifier(IntervalQualifier intervalQualifier) {
        this.setIntervalQualifier(intervalQualifier);
        return this;
    }

    public ColDataType withArrayData(List<Integer> arrayData) {
        this.setArrayData(arrayData);
        return this;
    }

    public ColDataType withSignedness(Signedness signedness) {
        setSignedness(signedness);
        return this;
    }

    public ColDataType withZerofill(boolean zerofill) {
        setZerofill(zerofill);
        return this;
    }

    public ColDataType withTypeModifiers(List<TypeModifier> typeModifiers) {
        setTypeModifiers(typeModifiers);
        return this;
    }

    public ColDataType withNationalCharacterType(NationalCharacterType nationalCharacterType) {
        setNationalCharacterType(nationalCharacterType);
        return this;
    }

    public ColDataType addArgumentsStringList(String... argumentsStringList) {
        List<String> collection =
                Optional.ofNullable(getArgumentsStringList()).orElseGet(ArrayList::new);
        Collections.addAll(collection, argumentsStringList);
        return this.withArgumentsStringList(collection);
    }

    public ColDataType addArgumentsStringList(Collection<String> argumentsStringList) {
        List<String> collection =
                Optional.ofNullable(getArgumentsStringList()).orElseGet(ArrayList::new);
        collection.addAll(argumentsStringList);
        return this.withArgumentsStringList(collection);
    }

    public ColDataType addArrayData(Integer... arrayData) {
        List<Integer> collection = Optional.ofNullable(getArrayData()).orElseGet(ArrayList::new);
        Collections.addAll(collection, arrayData);
        return this.withArrayData(collection);
    }

    public ColDataType addArrayData(Collection<Integer> arrayData) {
        List<Integer> collection = Optional.ofNullable(getArrayData()).orElseGet(ArrayList::new);
        collection.addAll(arrayData);
        return this.withArrayData(collection);
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ColDataType)) {
            return false;
        }

        ColDataType that = (ColDataType) o;
        return dataType.equalsIgnoreCase(that.dataType)
                && Objects.equals(argumentsStringList, that.argumentsStringList)
                && Objects.equals(characterSet, that.characterSet)
                && characterSetSyntax == that.characterSetSyntax
                && Objects.equals(intervalQualifier, that.intervalQualifier)
                && Objects.equals(arrayData, that.arrayData)
                && usingArrayKeyword == that.usingArrayKeyword
                && signedness == that.signedness
                && zerofill == that.zerofill
                && Objects.equals(typeModifiers, that.typeModifiers)
                && Objects.equals(xmlTypeModifier, that.xmlTypeModifier)
                && nationalCharacterType == that.nationalCharacterType;
    }

    @Override
    public int hashCode() {
        // Use the same per-code-point case folding as String.equalsIgnoreCase, including Unicode.
        int result = dataType.codePoints()
                .map(c -> Character.toLowerCase(Character.toUpperCase(c)))
                .reduce(0, (hash, c) -> 31 * hash + c);
        result = 31 * result + Objects.hashCode(argumentsStringList);
        result = 31 * result + Objects.hashCode(characterSet);
        result = 31 * result + Objects.hashCode(characterSetSyntax);
        result = 31 * result + Objects.hashCode(intervalQualifier);
        result = 31 * result + Objects.hashCode(arrayData);
        result = 31 * result + Boolean.hashCode(usingArrayKeyword);
        result = 31 * result + Objects.hashCode(signedness);
        result = 31 * result + Boolean.hashCode(zerofill);
        result = 31 * result + Objects.hashCode(typeModifiers);
        result = 31 * result + Objects.hashCode(nationalCharacterType);
        result = 31 * result + Objects.hashCode(xmlTypeModifier);
        return result;
    }
}

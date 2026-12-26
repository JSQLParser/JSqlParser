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
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.parser.ASTNodeAccessImpl;
import net.sf.jsqlparser.statement.select.PlainSelect;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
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
 * Server XML schema collection).
 *
 * <p>
 * {@link #getTypeName()} and {@link #getTypeArguments()} hold the name and the arguments apart for
 * every type: for VARCHAR(255) the name is VARCHAR and the arguments are [255]; for TIMESTAMP(3)
 * WITH TIME ZONE the name is TIMESTAMP WITH TIME ZONE and the arguments are [3].
 *
 * <p>
 * {@link #getDataType()} and {@link #getArgumentsStringList()} return what they returned before
 * those accessors were added. For a built-in type whose arguments are a length, or a precision and
 * a scale, as in VARCHAR(255) or DECIMAL(10, 2), and for TIMESTAMP(3) WITH TIME ZONE, the parser
 * kept the arguments in the name, VARCHAR (255), and the argument list was null; for the other
 * types, as in MEDIUMINT(8) or ENUM('a', 'b'), they were the name and the arguments.
 */
public class ColDataType extends ASTNodeAccessImpl {

    /**
     * A name with the arguments the parser kept in it: a length, MAX or *, with a BYTE or CHAR unit
     * or not, and a scale or not, after one space, as VARCHAR (10) or DECIMAL (10, 2).
     */
    private static final Pattern FOLDED_DATA_TYPE = Pattern.compile(
            "(?i)(\\S.*?) \\(((?:\\d+|MAX|\\*)(?: (?:BYTE|CHAR))?(?:, -?\\d+)?)\\)");

    /** A zoned date-time type with its precision in the name, as TIMESTAMP(3) WITH TIME ZONE. */
    private static final Pattern ZONED_DATA_TYPE = Pattern.compile(
            "(?i)((?:DATE|DATETIME|TIME|TIMESTAMP|TIMESTAMPTZ)\\s*)\\(\\s*(\\d+)\\s*\\)"
                    + "(\\s*WITH(?:OUT)?(?:\\s+LOCAL)?\\s+TIME\\s+ZONE)");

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
     * a character set: latin1, ucs2 and binary. CHAR_SET is MySQL's CHAR SET.
     */
    public enum CharacterSetSyntax {
        CHARACTER_SET, CHARSET, ASCII, UNICODE, BYTE, CHAR_SET
    }

    /**
     * MySQL's BINARY attribute of a character type, which selects the binary collation of the
     * column's character set. It is not the character set named binary: {@code VARCHAR(3)
     * CHARACTER SET binary} is a binary string type, {@code VARCHAR(3) CHARACTER SET latin1 BINARY}
     * a character type. The value tells on which side of the character set the attribute is
     * written; without a character set it is AFTER_CHARACTER_SET.
     */
    public enum BinaryAttribute {
        BEFORE_CHARACTER_SET, AFTER_CHARACTER_SET
    }

    /** The name, without the arguments. */
    private String dataType;
    /** The arguments, or null when there are none. */
    private List<String> argumentsStringList;
    /**
     * The name with the arguments, as {@link #getDataType()} returns it for the types whose
     * arguments the parser kept in the name, or null when it returns the name.
     */
    private String legacyDataType;
    /** How the parser read the strings among the arguments, or null when it read none. */
    private StringValue.Escaping stringArgumentEscaping;
    private String characterSet;
    private CharacterSetSyntax characterSetSyntax = CharacterSetSyntax.CHARACTER_SET;
    private BinaryAttribute binaryAttribute;
    private IntervalQualifier intervalQualifier;
    private List<BigInteger> arrayData = new ArrayList<>();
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
    private BigInteger precision;
    private boolean maxPrecision;
    private Integer scale;
    private List<TypeModifier> typeModifiers;
    private NationalCharacterType nationalCharacterType;
    private XmlTypeModifier xmlTypeModifier;

    public ColDataType() {
        // empty constructor
    }

    public ColDataType(String dataType) {
        setDataType(dataType);
    }

    /**
     * Creates a type whose name includes its precision and scale, VARCHAR (10) or DECIMAL (10, 2),
     * with {@link Integer#MAX_VALUE} as MAX and a negative value for an omitted parameter.
     *
     * @deprecated Use {@code new ColDataType(name).withTypeArguments(...)}, which keeps the
     *             arguments apart from the name.
     */
    @Deprecated
    public ColDataType(String dataType, int precision, int scale) {
        this(dataType);
        setNumericTypeParameters(precision < 0 ? null
                : precision == Integer.MAX_VALUE ? "MAX" : Integer.toString(precision),
                scale < 0 ? null : Integer.valueOf(scale));
    }

    /**
     * Creates a parameterized type, using {@code null} for an omitted parameter. Unlike the legacy
     * primitive constructor, this accepts negative scales, including {@code -1}. The legacy
     * {@link Integer#MAX_VALUE} precision sentinel continues to represent MAX.
     *
     * @deprecated Use {@code new ColDataType(name).withTypeArguments(...)}, which keeps the
     *             arguments apart from the name.
     */
    @Deprecated
    public static ColDataType fromNumericParameters(String dataType, Integer precision,
            Integer scale) {
        return fromTypeParameters(dataType, precision == null ? null
                : precision == Integer.MAX_VALUE ? "MAX" : precision.toString(), scale);
    }

    /**
     * Creates a type from its numeric parameter spelling. Unlike the legacy primitive constructor,
     * a numeric 2147483647 is distinct from MAX and larger lengths are retained without narrowing.
     *
     * @deprecated Use {@code new ColDataType(name).withTypeArguments(...)}, which keeps the
     *             arguments apart from the name.
     */
    @Deprecated
    public static ColDataType fromTypeParameters(String dataType, String precision, Integer scale) {
        ColDataType type = new ColDataType(dataType);
        type.setNumericTypeParameters(precision, scale);
        return type;
    }

    private void setNumericTypeParameters(String parameter, Integer scale) {
        if (parameter != null) {
            String argument = "MAX".equalsIgnoreCase(parameter) ? "MAX"
                    : "*".equals(parameter) ? parameter : new BigInteger(parameter).toString();
            argumentsStringList = scale != null
                    ? new ArrayList<>(Arrays.asList(argument, scale.toString()))
                    : new ArrayList<>(Collections.singletonList(argument));
            withLegacyDataType(
                    dataType + " (" + argument + (scale != null ? ", " + scale : "") + ")");
        }
    }

    /**
     * The name of the type without its arguments, e.g. VARCHAR for VARCHAR(255), DOUBLE PRECISION
     * or TIMESTAMP WITH TIME ZONE. A qualified or quoted name is kept as written.
     */
    public String getTypeName() {
        return dataType;
    }

    /**
     * Sets the name of the type, keeping its arguments apart: {@link #getDataType()} returns the
     * name from now on.
     */
    public void setTypeName(String typeName) {
        legacyDataType = null;
        dataType = typeName;
    }

    public ColDataType withTypeName(String typeName) {
        setTypeName(typeName);
        return this;
    }

    /**
     * The arguments in parentheses after the name, each as written, e.g. [255] for VARCHAR(255),
     * [10, 2] for DECIMAL(10, 2), [MAX] for VARCHAR(MAX), [10 CHAR] for VARCHAR2(10 CHAR) or ['a',
     * 'b'] for ENUM('a', 'b'). Returns null when the type has no arguments.
     * {@link #getStringArguments()} reads the strings among them.
     */
    public List<String> getTypeArguments() {
        return argumentsStringList;
    }

    /**
     * Sets the arguments of the type, keeping them apart from its name:
     * {@link #getArgumentsStringList()} returns them from now on.
     */
    public void setTypeArguments(List<String> typeArguments) {
        legacyDataType = null;
        argumentsStringList = typeArguments;
    }

    /**
     * The arguments that are string literals, in order, such as the values of ENUM('a', 'b') or
     * SET('a', 'b'); empty when there are none. {@link StringValue#getNotExcapedValue()} returns
     * the value a literal stands for: {@code it's} for {@code 'it''s'}. The literals are read from
     * {@link #getTypeArguments()} at each call, so changing them does not change this type.
     */
    public List<StringValue> getStringArguments() {
        List<StringValue> strings = new ArrayList<>();
        if (argumentsStringList != null) {
            for (String argument : argumentsStringList) {
                StringValue string = stringArgument(argument);
                if (string != null) {
                    strings.add(string);
                }
            }
        }
        return strings;
    }

    private StringValue stringArgument(String argument) {
        if (argument == null) {
            return null;
        }
        StringValue string = new StringValue(argument);
        // the parser keeps an argument in double quotes only where they enclose a string
        boolean quoted = argument.endsWith("'") && !argument.equals(string.getValue())
                || stringArgumentEscaping != null && "\"".equals(string.getQuoteStr());
        if (!quoted) {
            return null;
        }
        if ("E".equalsIgnoreCase(string.getPrefix())) {
            string.setEscaping(StringValue.Escaping.POSTGRESQL_ESCAPE_STRING);
        } else if (stringArgumentEscaping != null
                && string.getEscaping() == StringValue.Escaping.STANDARD) {
            string.setEscaping(stringArgumentEscaping);
        }
        return string;
    }

    /**
     * How {@link #getStringArguments()} reads a backslash. The parser sets it from the dialect; it
     * is null for a type without string arguments and for a type that was not parsed, whose strings
     * are read as standard SQL. It does not take part in {@link #equals(Object)}.
     */
    public StringValue.Escaping getStringArgumentEscaping() {
        return stringArgumentEscaping;
    }

    public void setStringArgumentEscaping(StringValue.Escaping stringArgumentEscaping) {
        this.stringArgumentEscaping = stringArgumentEscaping;
    }

    public ColDataType withTypeArguments(List<String> typeArguments) {
        setTypeArguments(typeArguments);
        return this;
    }

    public ColDataType withTypeArguments(String... typeArguments) {
        return withTypeArguments(new ArrayList<>(Arrays.asList(typeArguments)));
    }

    /**
     * The arguments of the type, or null when the parser kept them in the name, as for VARCHAR(10):
     * see the class description. {@link #getTypeArguments()} returns them for every type.
     */
    public List<String> getArgumentsStringList() {
        return legacyDataType != null ? null : argumentsStringList;
    }

    /**
     * Sets the arguments printed after {@link #getDataType()}. For a type whose arguments the
     * parser kept in the name, that name stays with its arguments, as before.
     */
    public void setArgumentsStringList(List<String> list) {
        if (legacyDataType != null) {
            dataType = legacyDataType;
            legacyDataType = null;
        }
        argumentsStringList = list;
    }

    /**
     * The name of the type, with its arguments for the types whose arguments the parser kept in the
     * name, as VARCHAR (10) for VARCHAR(10): see the class description. {@link #getTypeName()}
     * returns the name alone for every type.
     */
    public String getDataType() {
        return legacyDataType != null ? legacyDataType : dataType;
    }

    /**
     * Records how the parser presented a type before {@link #getTypeName()} and
     * {@link #getTypeArguments()} were added, so that the accessors of that time return what they
     * returned: {@code legacyDataType} is the name with the arguments that {@link #getDataType()}
     * returns, as in VARCHAR (10), or null when it returns the name, and {@link #getPrecision()}
     * and {@link #getScale()} read the numeric arguments the way the parser did. The parser calls
     * this once it has read a type; the name and the arguments stay as they are.
     */
    public ColDataType withLegacyDataType(String legacyDataType) {
        this.legacyDataType = legacyDataType;
        if (legacyDataType != null) {
            spellArgumentsAsInTheName(legacyDataType);
        }
        readNumericArguments(legacyDataType != null);
        return this;
    }

    /**
     * Spells the arguments as the name with the arguments does, MAX in capitals and numbers without
     * zeros before them, so that the same name given to {@link #setDataType(String)} gives the same
     * type.
     */
    private void spellArgumentsAsInTheName(String spelling) {
        Matcher folded = FOLDED_DATA_TYPE.matcher(spelling);
        if (folded.matches() && folded.group(1).equals(dataType)) {
            argumentsStringList = splitArguments(folded.group(2));
        }
    }

    private static List<String> splitArguments(String arguments) {
        return new ArrayList<>(Arrays.asList(arguments.split(",\\s*")));
    }

    /**
     * Reads the precision and the scale from the arguments the way the parser did: for arguments
     * kept in the name, VARCHAR (10), DECIMAL (10, 2), VARCHAR (MAX), NUMBER (*, 2), CHAR (10 BYTE)
     * or TIMESTAMP(3) WITH TIME ZONE, and otherwise from one or two integers.
     */
    private void readNumericArguments(boolean argumentsInName) {
        precision = null;
        maxPrecision = false;
        scale = null;
        if (argumentsStringList == null || argumentsStringList.isEmpty()) {
            return;
        }
        String first = argumentsStringList.get(0).trim();
        String second = argumentsStringList.size() == 2 ? argumentsStringList.get(1).trim() : null;
        if (argumentsInName) {
            String number = first.split("\\s+")[0];
            maxPrecision = "MAX".equalsIgnoreCase(number);
            precision = number.matches("\\d+") ? new BigInteger(number) : null;
            scale = isInteger(second) ? Integer.valueOf(second) : null;
        } else if (first.matches("\\d+")
                && (argumentsStringList.size() == 1 || isInteger(second))) {
            precision = new BigInteger(first);
            scale = second != null ? Integer.valueOf(second) : null;
        }
    }

    private static boolean isInteger(String argument) {
        return argument != null && argument.matches("-?\\d+");
    }

    /**
     * Returns the type name without parenthesized parameters, retaining qualification, quoting and
     * multiword names such as TIMESTAMP WITH TIME ZONE. The legacy {@link #getDataType()} spelling
     * is unchanged. Quoted parentheses are part of an identifier and are retained.
     *
     * @deprecated Use {@link #getTypeName()}, which the parser fills without the arguments.
     */
    @Deprecated
    public String getBaseTypeName() {
        String spelling = getDataType();
        if (spelling == null) {
            return null;
        }
        StringBuilder name = new StringBuilder();
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < spelling.length(); i++) {
            char c = spelling.charAt(i);
            if (quote != 0) {
                if (depth == 0) {
                    name.append(c);
                }
                if (c == quote) {
                    if (i + 1 < spelling.length() && spelling.charAt(i + 1) == quote) {
                        if (depth == 0) {
                            name.append(quote);
                        }
                        i++;
                    } else {
                        quote = 0;
                    }
                }
            } else if (c == '\'' || c == '"' || c == '`' || c == '[') {
                quote = c == '[' ? ']' : c;
                if (depth == 0) {
                    name.append(c);
                }
            } else if (c == '(') {
                depth++;
                while (name.length() > 0
                        && Character.isWhitespace(name.charAt(name.length() - 1))) {
                    name.setLength(name.length() - 1);
                }
            } else if (c == ')' && depth > 0) {
                depth--;
            } else if (depth == 0) {
                name.append(c);
            }
        }
        return name.toString().trim();
    }

    /**
     * Sets the name printed before the arguments. For a type whose arguments the parser kept in the
     * name, the new name replaces them as well, as before.
     */
    public void setDataType(String string) {
        if (legacyDataType != null) {
            argumentsStringList = null;
            legacyDataType = null;
        }
        dataType = string;
        splitLegacyDataType();
    }

    /**
     * A name that ends with the arguments the parser kept in the name, VARCHAR (10) or TIMESTAMP(3)
     * WITH TIME ZONE, gives the same type as the parser does for it: the name and the arguments
     * apart, and the name with the arguments for {@link #getDataType()}.
     */
    private void splitLegacyDataType() {
        if (dataType == null || argumentsStringList != null) {
            return;
        }
        Matcher folded = FOLDED_DATA_TYPE.matcher(dataType);
        Matcher zoned = ZONED_DATA_TYPE.matcher(dataType);
        if (folded.matches()) {
            String spelling = dataType;
            dataType = folded.group(1);
            argumentsStringList = splitArguments(folded.group(2));
            legacyDataType = spelling;
        } else if (zoned.matches()) {
            String spelling = dataType;
            dataType = (zoned.group(1).trim() + " " + zoned.group(3).trim())
                    .replaceAll("\\s+", " ");
            argumentsStringList = new ArrayList<>(Collections.singletonList(zoned.group(2)));
            legacyDataType = spelling;
        }
    }

    public void setDataType(List<String> list) {
        setDataType(list.stream().collect(joining(".")));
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

    /** MySQL's BINARY attribute of a character type, or null when the type has none. */
    public BinaryAttribute getBinaryAttribute() {
        return binaryAttribute;
    }

    public void setBinaryAttribute(BinaryAttribute binaryAttribute) {
        this.binaryAttribute = binaryAttribute;
    }

    public ColDataType withBinaryAttribute(BinaryAttribute binaryAttribute) {
        setBinaryAttribute(binaryAttribute);
        return this;
    }

    private static boolean isShorthand(CharacterSetSyntax syntax) {
        return syntax == CharacterSetSyntax.ASCII || syntax == CharacterSetSyntax.UNICODE
                || syntax == CharacterSetSyntax.BYTE;
    }

    public ColDataType withCharacterSetSyntax(CharacterSetSyntax characterSetSyntax) {
        setCharacterSetSyntax(characterSetSyntax);
        return this;
    }

    /**
     * Whether the character set clause uses MySQL's CHARSET abbreviation.
     *
     * @deprecated Use {@link #getCharacterSetSyntax()}.
     */
    @Deprecated
    public boolean isUseCharsetKeyword() {
        return characterSetSyntax == CharacterSetSyntax.CHARSET;
    }

    /** @deprecated Use {@link #setCharacterSetSyntax(CharacterSetSyntax)}. */
    @Deprecated
    public void setUseCharsetKeyword(boolean useCharsetKeyword) {
        setCharacterSetSyntax(useCharsetKeyword
                ? CharacterSetSyntax.CHARSET
                : CharacterSetSyntax.CHARACTER_SET);
    }

    public IntervalQualifier getIntervalQualifier() {
        return intervalQualifier;
    }

    public void setIntervalQualifier(IntervalQualifier intervalQualifier) {
        this.intervalQualifier = intervalQualifier;
    }

    /**
     * A writable view of the dimensions. Reading a dimension outside the int range throws
     * {@link ArithmeticException}. An unspecified dimension is still null.
     *
     * @deprecated Use {@link #getBigIntegerArrayData()} for the full dimensions.
     */
    @Deprecated
    public List<Integer> getArrayData() {
        return ArrayDimensionViews.asIntegers(arrayData);
    }

    /**
     * Keeps the supplied list live until a dimension too large for it is written through the
     * BigInteger API.
     */
    public void setArrayData(List<Integer> arrayData) {
        this.arrayData = ArrayDimensionViews.asBigIntegers(arrayData);
    }

    /** The array dimensions in order, with null for each unspecified dimension. */
    public List<BigInteger> getBigIntegerArrayData() {
        return arrayData;
    }

    public void setBigIntegerArrayData(List<BigInteger> arrayData) {
        this.arrayData = arrayData;
    }

    /**
     * The signedness the MySQL modifiers give: the last of SIGNED and UNSIGNED, or null when there
     * is neither.
     */
    public Signedness getSignedness() {
        return signedness;
    }

    /**
     * Sets the signedness, printed when the type has no modifier list.
     *
     * @deprecated Use {@link #setTypeModifiers(List)} or {@link #addTypeModifier(TypeModifier)}.
     */
    @Deprecated
    public void setSignedness(Signedness signedness) {
        this.signedness = signedness;
    }

    /** Whether the MySQL modifiers include ZEROFILL. */
    public boolean isZerofill() {
        return zerofill;
    }

    /**
     * Sets ZEROFILL, printed when the type has no modifier list.
     *
     * @deprecated Use {@link #setTypeModifiers(List)} or {@link #addTypeModifier(TypeModifier)}.
     */
    @Deprecated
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

    /** @deprecated Use {@link #getNationalCharacterType()}, which is null for other types. */
    @Deprecated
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
     * The first numeric type parameter, e.g. {@code 255} for {@code VARCHAR(255)} or {@code 10} for
     * {@code DECIMAL(10, 2)}. {@code MAX} is reported as {@link Integer#MAX_VALUE}. Returns
     * {@code null} when the type carries no numeric parameters, e.g. {@code INT} or
     * {@code ENUM('a', 'b')}, when the precision is Oracle's {@code *} as in {@code NUMBER(*, 0)},
     * or when a numeric length exceeds the integer range. {@link #getTypeArguments()} has every
     * argument as written.
     */
    public Integer getPrecision() {
        return maxPrecision ? Integer.valueOf(Integer.MAX_VALUE)
                : precision != null && precision.bitLength() < Integer.SIZE
                        ? Integer.valueOf(precision.intValue())
                        : null;
    }

    /**
     * Updates numeric metadata without changing the rendered type spelling.
     *
     * @deprecated Use {@link #setTypeArguments(List)}, which also changes what is printed.
     */
    @Deprecated
    public void setPrecision(Integer precision) {
        setNumericPrecision(precision == null ? null : BigInteger.valueOf(precision));
    }

    /**
     * Returns the exact numeric parameter, or null for an omitted parameter or MAX.
     *
     * @deprecated Use {@link #getTypeArguments()}, which has every argument as written.
     */
    @Deprecated
    public BigInteger getNumericPrecision() {
        return precision;
    }

    /**
     * Updates numeric metadata without changing the legacy rendered type spelling.
     *
     * @deprecated Use {@link #setTypeArguments(List)}, which also changes what is printed.
     */
    @Deprecated
    public void setNumericPrecision(BigInteger precision) {
        this.precision = precision;
        maxPrecision = false;
    }

    /**
     * Distinguishes the MAX keyword from an equal numeric value in the legacy accessor.
     *
     * @deprecated Use {@link #getTypeArguments()}, which has MAX as written.
     */
    @Deprecated
    public boolean isMaxPrecision() {
        return maxPrecision;
    }

    /**
     * The second numeric type parameter, e.g. {@code 2} for {@code DECIMAL(10, 2)} or {@code -3}
     * for PostgreSQL {@code NUMERIC(2, -3)}. Returns {@code null} when absent.
     */
    public Integer getScale() {
        return scale;
    }

    /**
     * Updates numeric metadata without changing the rendered type spelling.
     *
     * @deprecated Use {@link #setTypeArguments(List)}, which also changes what is printed.
     */
    @Deprecated
    public void setScale(Integer scale) {
        this.scale = scale;
    }

    @Override
    public String toString() {
        StringBuilder arraySpec = new StringBuilder();
        List<BigInteger> dimensions = arrayData == null ? Collections.emptyList() : arrayData;
        if (usingArrayKeyword && !dimensions.isEmpty()) {
            arraySpec.append(" ARRAY");
        }
        for (BigInteger item : dimensions) {
            if (usingArrayKeyword && item == null) {
                continue;
            }
            arraySpec.append("[");
            if (item != null) {
                arraySpec.append(item);
            }
            arraySpec.append("]");
        }
        return typeWithArguments()
                + (typeModifiers != null && !typeModifiers.isEmpty()
                        ? " " + PlainSelect.getStringList(typeModifiers, false, false)
                        : (signedness != null ? " " + signedness : "")
                                + (zerofill ? " ZEROFILL" : ""))
                + arraySpec.toString()
                + characterSetClause();
    }

    /** The name with the arguments, the INTERVAL qualifier and the XML schema collection. */
    private String typeWithArguments() {
        String qualifiers = (intervalQualifier != null ? " " + intervalQualifier : "")
                + (xmlTypeModifier != null ? " " + xmlTypeModifier : "");
        if (legacyDataType != null) {
            return legacyDataType + qualifiers;
        }
        if (argumentsStringList == null) {
            return dataType + qualifiers;
        }
        String arguments = PlainSelect.getStringList(argumentsStringList, true, true);
        Matcher zoned = zonedTypeName();
        return zoned != null
                ? zoned.group(1) + arguments + zoned.group(2)
                : dataType + qualifiers + " " + arguments;
    }

    /** The parts of a zoned type name with arguments, around its precision, or null. */
    private Matcher zonedTypeName() {
        if (dataType == null || argumentsStringList.isEmpty()) {
            return null;
        }
        Matcher zoned = ZONED_TYPE_NAME.matcher(dataType);
        return zoned.matches() ? zoned : null;
    }

    private String characterSetClause() {
        String characterSetOnly = characterSetOnlyClause();
        if (binaryAttribute == null) {
            return characterSetOnly;
        }
        return binaryAttribute == BinaryAttribute.BEFORE_CHARACTER_SET
                ? " BINARY" + characterSetOnly
                : characterSetOnly + " BINARY";
    }

    private String characterSetOnlyClause() {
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
            case CHAR_SET:
                return " CHAR SET " + characterSet;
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

    public ColDataType withBigIntegerArrayData(List<BigInteger> arrayData) {
        this.setBigIntegerArrayData(arrayData);
        return this;
    }

    /** @deprecated Use {@link #withTypeModifiers(List)}. */
    @Deprecated
    public ColDataType withSignedness(Signedness signedness) {
        setSignedness(signedness);
        return this;
    }

    /** @deprecated Use {@link #withTypeModifiers(List)}. */
    @Deprecated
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

    /** @deprecated Use {@link #withTypeArguments(List)}. */
    @Deprecated
    public ColDataType withPrecision(Integer precision) {
        this.setPrecision(precision);
        return this;
    }

    /** @deprecated Use {@link #withTypeArguments(List)}. */
    @Deprecated
    public ColDataType withScale(Integer scale) {
        this.setScale(scale);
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

    public ColDataType addBigIntegerArrayData(BigInteger... arrayData) {
        return addBigIntegerArrayData(Arrays.asList(arrayData));
    }

    public ColDataType addBigIntegerArrayData(Collection<BigInteger> arrayData) {
        if (this.arrayData == null) {
            this.arrayData = new ArrayList<>();
        }
        this.arrayData.addAll(arrayData == this.arrayData ? new ArrayList<>(arrayData) : arrayData);
        return this;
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
        return getDataType().equalsIgnoreCase(that.getDataType())
                && Objects.equals(getArgumentsStringList(), that.getArgumentsStringList())
                && Objects.equals(characterSet, that.characterSet)
                && characterSetSyntax == that.characterSetSyntax
                && binaryAttribute == that.binaryAttribute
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
        int result = getDataType().codePoints()
                .map(c -> Character.toLowerCase(Character.toUpperCase(c)))
                .reduce(0, (hash, c) -> 31 * hash + c);
        result = 31 * result + Objects.hashCode(getArgumentsStringList());
        result = 31 * result + Objects.hashCode(characterSet);
        result = 31 * result + Objects.hashCode(characterSetSyntax);
        result = 31 * result + Objects.hashCode(binaryAttribute);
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

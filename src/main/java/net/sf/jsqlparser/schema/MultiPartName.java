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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public interface MultiPartName {
    Pattern LEADING_TRAILING_QUOTES_PATTERN = Pattern.compile("^[\"\\[`]+|[\"\\]`]+$");
    Pattern BACKTICK_PATTERN = Pattern.compile("`([^`]*)`");

    /**
     * Removes leading and trailing quotes from a SQL quoted identifier. Doubled quotes inside stay
     * doubled; {@link #decodeIdentifier(String)} returns the name the identifier stands for.
     *
     * @param quotedIdentifier the quoted identifier
     * @return the pure identifier without quotes
     */
    static String unquote(String quotedIdentifier) {
        if (quotedIdentifier == null) {
            return null;
        }
        // same result as LEADING_TRAILING_QUOTES_PATTERN.matcher(..).replaceAll(""), but linear:
        // the regex retries its trailing alternative at every offset of a run of quotes
        int start = 0;
        int end = quotedIdentifier.length();
        while (start < end && isLeadingQuote(quotedIdentifier.charAt(start))) {
            start++;
        }
        while (end > start && isTrailingQuote(quotedIdentifier.charAt(end - 1))) {
            end--;
        }
        return quotedIdentifier.substring(start, end);
    }

    /**
     * The name that one written identifier stands for, as the database stores it apart from case
     * folding: the text without its enclosing quotes, where a doubled closing quote stands for one,
     * so that {@code "a""b"} is {@code a"b}. The quotes are double quotes, backticks, brackets and
     * the single quotes of a name written as a string; backslashes are kept. Text that is not
     * enclosed in one pair of quotes, such as {@code "a"."b"}, is returned as written.
     *
     * @param identifier one part of a name as written, or null
     * @return the decoded name, or null for null
     */
    static String decodeIdentifier(String identifier) {
        if (identifier == null || identifier.length() < 2) {
            return identifier;
        }
        char open = identifier.charAt(0);
        char close = open == '[' ? ']' : open;
        if (open != '\'' && !isLeadingQuote(open)
                || identifier.charAt(identifier.length() - 1) != close
                || endOfQuoted(identifier, 0) != identifier.length()) {
            return identifier;
        }
        String quote = String.valueOf(close);
        return identifier.substring(1, identifier.length() - 1).replace(quote + quote, quote);
    }

    static boolean isQuoted(String identifier) {
        return identifier != null && !identifier.isEmpty()
                && (isLeadingQuote(identifier.charAt(0))
                        || isTrailingQuote(identifier.charAt(identifier.length() - 1)));
    }

    /**
     * The position after the quoted text that opens at {@code open}, or {@code open} itself when no
     * quote stands there. A doubled closing quote belongs to the text, and text without a closing
     * quote runs to the end.
     */
    static int endOfQuoted(String text, int open) {
        char quote = text.charAt(open);
        if (quote != '\'' && !isLeadingQuote(quote)) {
            return open;
        }
        char close = quote == '[' ? ']' : quote;
        int i = open + 1;
        while (i < text.length()) {
            if (text.charAt(i) != close) {
                i++;
            } else if (i + 1 < text.length() && text.charAt(i + 1) == close) {
                i += 2;
            } else {
                return i + 1;
            }
        }
        return text.length();
    }

    /** Splits a name at the dots outside quoted identifiers, keeping the quotes and empty parts. */
    static List<String> splitQualifiedName(String name) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        int i = 0;
        while (i < name.length()) {
            char c = name.charAt(i);
            if (isLeadingQuote(c)) {
                i = endOfQuoted(name, i);
            } else {
                if (c == '.') {
                    parts.add(name.substring(start, i));
                    start = i + 1;
                }
                i++;
            }
        }
        parts.add(name.substring(start));
        return parts;
    }

    private static boolean isLeadingQuote(char c) {
        return c == '"' || c == '[' || c == '`';
    }

    private static boolean isTrailingQuote(char c) {
        return c == '"' || c == ']' || c == '`';
    }

    String getFullyQualifiedName();

    String getUnquotedName();


    static String replaceBackticksWithDoubleQuotes(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        Matcher matcher = BACKTICK_PATTERN.matcher(input);
        StringBuilder sb = new StringBuilder();
        int lastEnd = 0;

        while (matcher.find()) {
            sb.append(input, lastEnd, matcher.start()); // text before match
            sb.append('"').append(matcher.group(1)).append('"'); // replace with double quotes
            lastEnd = matcher.end();
        }

        sb.append(input.substring(lastEnd)); // append remaining text
        return sb.toString();
    }


}

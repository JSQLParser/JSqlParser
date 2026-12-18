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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.sf.jsqlparser.schema.MultiPartName;

/**
 * The name written in a character set or collation clause, or the DEFAULT keyword written in its
 * place. A name is kept as its parts, so {@code pg_catalog."en_US"} has the parts
 * {@code pg_catalog} and {@code en_US}, each with the quoting it was written with.
 */
public final class DeclaredName implements MultiPartName, Serializable {
    private final String written;
    private final List<Part> parts;

    private DeclaredName(String written, List<Part> parts) {
        this.written = written;
        this.parts = Collections.unmodifiableList(parts);
    }

    /**
     * Reads a name as the parser stores it, such as {@code utf8mb4}, {@code 'utf8mb4'} or
     * {@code pg_catalog."en_US"}; null for null. An unquoted DEFAULT is the keyword, not a name.
     */
    public static DeclaredName of(String written) {
        if (written == null) {
            return null;
        }
        String text = written.trim();
        List<Part> parts = new ArrayList<>();
        if (!"DEFAULT".equalsIgnoreCase(text)) {
            int start = 0;
            while (start <= text.length()) {
                int end = partEnd(text, start);
                parts.add(Part.of(text.substring(start, end)));
                start = end + 1;
            }
        }
        return new DeclaredName(text, parts);
    }

    /** The position of the dot that ends the part starting at {@code start}, or the length. */
    private static int partEnd(String text, int start) {
        int i = start;
        if (i < text.length() && Quote.closing(text.charAt(i)) != 0) {
            i = quotedEnd(text, i);
        }
        int dot = text.indexOf('.', i);
        return dot < 0 ? text.length() : dot;
    }

    /** The position after the quote closing the one at {@code open}; a doubled quote stays open. */
    private static int quotedEnd(String text, int open) {
        char close = Quote.closing(text.charAt(open));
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

    /**
     * Whether the DEFAULT keyword stands where a name could, as in CONVERT TO CHARACTER SET
     * DEFAULT.
     */
    public boolean isDefault() {
        return parts.isEmpty();
    }

    /** The parts of the name in order; empty for the DEFAULT keyword. */
    public List<Part> getParts() {
        return parts;
    }

    /** The unquoted parts joined by dots, such as {@code pg_catalog.en_US}; null for DEFAULT. */
    @Override
    public String getUnquotedName() {
        if (parts.isEmpty()) {
            return null;
        }
        StringBuilder name = new StringBuilder();
        for (Part part : parts) {
            if (name.length() > 0) {
                name.append('.');
            }
            name.append(part.getText());
        }
        return name.toString();
    }

    /** The name as written, with its quotes; DEFAULT for the keyword. */
    @Override
    public String getFullyQualifiedName() {
        return written;
    }

    /** The name as written, with its quotes. */
    @Override
    public String toString() {
        return written;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof DeclaredName && written.equals(((DeclaredName) o).written);
    }

    @Override
    public int hashCode() {
        return written.hashCode();
    }

    /** How a part of a name is quoted. */
    public enum Quote {
        NONE, SINGLE, DOUBLE, BACKTICK, BRACKET;

        /** The character that closes a quote opened by {@code open}, or 0 when it opens none. */
        static char closing(char open) {
            switch (open) {
                case '\'':
                case '"':
                case '`':
                    return open;
                case '[':
                    return ']';
                default:
                    return 0;
            }
        }

        static Quote of(char open) {
            switch (open) {
                case '\'':
                    return SINGLE;
                case '"':
                    return DOUBLE;
                case '`':
                    return BACKTICK;
                case '[':
                    return BRACKET;
                default:
                    return NONE;
            }
        }
    }

    /** One part of a name: its text without quotes, and the quoting it was written with. */
    public static final class Part implements Serializable {
        private final String text;
        private final Quote quote;

        private Part(String text, Quote quote) {
            this.text = text;
            this.quote = quote;
        }

        static Part of(String written) {
            if (written.length() < 2) {
                return new Part(written, Quote.NONE);
            }
            char close = Quote.closing(written.charAt(0));
            if (close == 0 || written.charAt(written.length() - 1) != close) {
                return new Part(written, Quote.NONE);
            }
            String inner = written.substring(1, written.length() - 1);
            String doubled = String.valueOf(close) + close;
            return new Part(inner.replace(doubled, String.valueOf(close)),
                    Quote.of(written.charAt(0)));
        }

        /** The text without the quotes; a doubled quote character inside stands for one. */
        public String getText() {
            return text;
        }

        public Quote getQuote() {
            return quote;
        }

        @Override
        public String toString() {
            return text;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Part && text.equals(((Part) o).text) && quote == ((Part) o).quote;
        }

        @Override
        public int hashCode() {
            return Objects.hash(text, quote);
        }
    }
}

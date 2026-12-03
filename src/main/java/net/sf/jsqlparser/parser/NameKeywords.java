/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.parser;

/**
 * The keyword sets that decide which keywords the parser reads as names: in
 * {@code RelObjectName()}, and with MySQL and PostgreSQL in {@code ObjectName()} and
 * {@code AliasName()}.
 *
 * <p>
 * JavaCC needs the tokens of a choice spelled out, so the grammar lists the reserved keywords and
 * the keywords of other dialects as alternatives as well; {@code NameKeywordsTest} checks that
 * those alternatives and these sets agree. The lookahead helpers of the parser use these sets
 * rather than copies of the lists. The class is kept apart from the parser, whose constant pool is
 * close to what JaCoCo can still instrument.
 */
final class NameKeywords implements CCJSqlParserConstants {

    private NameKeywords() {}

    /**
     * Whether the token is a name as it is: an identifier, a quoted identifier, a data type word or
     * a date literal word.
     */
    static boolean isBaseName(int kind) {
        switch (kind) {
            case S_IDENTIFIER:
            case S_QUOTED_IDENTIFIER:
            case DATA_TYPE:
            case K_DATETIMELITERAL:
            case K_DATE_LITERAL:
                return true;
            default:
                return false;
        }
    }

    /** Whether the token is an identifier, quoted or not, or a non-reserved keyword. */
    static boolean isIdentifierOrNonReserved(int kind) {
        return kind == S_IDENTIFIER || kind == S_QUOTED_IDENTIFIER || isNonReserved(kind);
    }

    /**
     * Whether the token can be a name read by {@code RelObjectName()} with the dialect, where the
     * position allows it: a name as it is, a non-reserved keyword, a reserved keyword that can
     * still be a name, or a keyword of another dialect that the dialect does not know.
     */
    static boolean isName(String dialect, int kind) {
        return isBaseName(kind) || isNonReserved(kind) || isReservedName(kind)
                || isDialectName(dialect, kind);
    }

    /**
     * Whether the keyword is non-reserved, a name wherever a name may stand: the grammar declares
     * these keywords between the MIN_NON_RESERVED_WORD and MAX_NON_RESERVED_WORD tokens.
     */
    static boolean isNonReserved(int kind) {
        return kind >= MIN_NON_RESERVED_WORD && kind <= MAX_NON_RESERVED_WORD;
    }

    /**
     * Whether the reserved keyword is still a name where the parser finds a name position, as
     * {@code isReservedKeywordAsIdentifier()} decides: after AS, a delimiter or a word that is
     * always followed by a name, or before a follower that rules out the clause it would start.
     */
    static boolean isReservedName(int kind) {
        switch (kind) {
            case K_ALL:
            case K_ANY:
            case K_BETWEEN:
            case K_CASEWHEN:
            case K_CONNECT:
            case K_CREATE:
            case K_DEFAULT:
            case K_FULL:
            case K_GLOBAL:
            case K_GROUP:
            case K_GROUPING:
            case K_IF:
            case K_IIF:
            case K_IGNORE:
            case K_IN:
            case K_INTERVAL:
            case K_LEFT:
            case K_LIMIT:
            case K_NEXTVAL:
            case K_OFFSET:
            case K_ON:
            case K_ONLY:
            case K_OPTIMIZE:
            case K_ORDER:
            case K_PROCEDURE:
            case K_PUBLIC:
            case K_QUALIFY:
            case K_RETURNING:
            case K_RIGHT:
            case K_SET:
            case K_SOME:
            case K_START:
            case K_TABLES:
            case K_TOP:
            case K_VALUE:
            case K_VALUES:
                return true;
            default:
                return false;
        }
    }

    /**
     * Whether the keyword is an alias without AS only when
     * {@code isReservedKeywordSafeByFollower()} finds that its follower does not continue a clause,
     * as in {@code SELECT a left FROM t} against {@code LEFT JOIN}. These are the reserved names
     * except BETWEEN, ONLY and RETURNING, which never start such an alias, and ARRAY, which may
     * start ARRAY JOIN.
     */
    static boolean isAliasCheckedByFollower(int kind) {
        switch (kind) {
            case K_BETWEEN:
            case K_ONLY:
            case K_RETURNING:
                return false;
            case K_ARRAY_LITERAL:
                return true;
            default:
                return isReservedName(kind);
        }
    }

    /**
     * Whether the keyword is a name wherever the dialect takes one: it belongs to clauses of other
     * dialects, and the dialect does not know it as a keyword at all. MySQL 8.4 and PostgreSQL 18
     * have no PIVOT, MINUS, OUTPUT or SEMI JOIN, MySQL no ILIKE, and PostgreSQL neither XOR,
     * QUALIFY nor MySQL's select modifiers. Without a dialect these keywords stay reserved.
     */
    static boolean isDialectName(String dialect, int kind) {
        if (AbstractJSqlParser.Dialect.MYSQL.name().equals(dialect)) {
            return isMySqlName(kind);
        }
        if (AbstractJSqlParser.Dialect.POSTGRESQL.name().equals(dialect)) {
            return isPostgreSqlName(kind);
        }
        return false;
    }

    private static boolean isMySqlName(int kind) {
        switch (kind) {
            case K_CONNECT_BY_ROOT:
            case K_EXCLUDES:
            case K_FINAL:
            case K_ILIKE:
            case K_INCLUDES:
            case K_MINUS:
            case K_NOCYCLE:
            case K_OUTPUT:
            case K_PIVOT:
            case K_PREFERRING:
            case K_SEMI:
            case K_TOP:
            case K_UNPIVOT:
                return true;
            default:
                return false;
        }
    }

    private static boolean isPostgreSqlName(int kind) {
        switch (kind) {
            case K_CONNECT_BY_ROOT:
            case K_DISTINCTROW:
            case K_EXCLUDES:
            case K_FINAL:
            case K_INCLUDES:
            case K_MINUS:
            case K_NOCYCLE:
            case K_OUTPUT:
            case K_PIVOT:
            case K_PREFERRING:
            case K_QUALIFY:
            case K_SEMI:
            case K_SQL_CACHE:
            case K_SQL_CALC_FOUND_ROWS:
            case K_STRAIGHT:
            case K_TOP:
            case K_UNPIVOT:
            case K_USE:
            case K_XOR:
                return true;
            default:
                return false;
        }
    }

    /**
     * Whether the dialect reads the reserved keyword as the name of a schema object, where
     * {@code ObjectName()} stands: one of {@link #isReservedName(int)} that the dialect does not
     * reserve. These are the keywords that PostgreSQL 18's {@code pg_get_keywords()} lists as
     * unreserved or col_name, or does not list, and the keywords that MySQL 8.4 does not reserve or
     * does not know. QUALIFY is left out for MySQL: {@code INFORMATION_SCHEMA.KEYWORDS} lists it as
     * non-reserved, but MySQL rejects it as a name.
     */
    static boolean isObjectName(String dialect, int kind) {
        if (AbstractJSqlParser.Dialect.MYSQL.name().equals(dialect)) {
            switch (kind) {
                case K_ANY:
                case K_CASEWHEN:
                case K_CONNECT:
                case K_FULL:
                case K_GLOBAL:
                case K_IIF:
                case K_OFFSET:
                case K_ONLY:
                case K_PUBLIC:
                case K_RETURNING:
                case K_SOME:
                case K_START:
                case K_TABLES:
                case K_VALUE:
                    return true;
                default:
                    return false;
            }
        }
        if (AbstractJSqlParser.Dialect.POSTGRESQL.name().equals(dialect)) {
            switch (kind) {
                case K_BETWEEN:
                case K_CASEWHEN:
                case K_CONNECT:
                case K_GLOBAL:
                case K_GROUPING:
                case K_IF:
                case K_IIF:
                case K_INTERVAL:
                case K_OPTIMIZE:
                case K_PROCEDURE:
                case K_PUBLIC:
                case K_SET:
                case K_START:
                case K_TABLES:
                case K_VALUE:
                case K_VALUES:
                    return true;
                default:
                    return false;
            }
        }
        return false;
    }

}

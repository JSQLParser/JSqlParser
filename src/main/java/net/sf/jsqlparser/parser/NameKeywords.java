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
 * The keyword sets that decide which keywords {@code RelObjectName()} reads as names.
 *
 * <p>
 * JavaCC needs the tokens of a choice spelled out, so the grammar lists the reserved keywords and
 * the keywords of other dialects as alternatives of {@code RelObjectName()} as well;
 * {@code NameKeywordsTest} checks that those alternatives and these sets agree. The lookahead
 * helpers of the parser use these sets rather than copies of the lists. The class is kept apart
 * from the parser, whose constant pool is close to what JaCoCo can still instrument.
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
     * Whether the keyword is a name right after a word that DDL always follows with a name,
     * although elsewhere it starts a clause or an operator. MySQL does not reserve OFFSET, ONLY,
     * RETURNING, ANY, SOME and VALUE, as in ADD COLUMN c INT AFTER offset or KEY any (a), and
     * PostgreSQL does not reserve SET and takes BETWEEN, IF, GROUPING and VALUES as names there, as
     * in ADD set INT or REFERENCES if (b).
     */
    static boolean isNameAfter(String dialect, Token previous, int kind) {
        if (AbstractJSqlParser.Dialect.MYSQL.name().equals(dialect)) {
            switch (kind) {
                case K_OFFSET:
                case K_ONLY:
                case K_RETURNING:
                case K_ANY:
                case K_SOME:
                case K_VALUE:
                    return isMySqlNameIntroducer(previous);
                default:
                    return false;
            }
        }
        if (AbstractJSqlParser.Dialect.POSTGRESQL.name().equals(dialect)) {
            if (kind == K_SET || kind == K_BETWEEN) {
                return isPostgreSqlNameIntroducer(previous);
            }
            return (kind == K_IF || kind == K_GROUPING || kind == K_VALUES)
                    && previous.kind == K_REFERENCES;
        }
        return false;
    }

    private static boolean isMySqlNameIntroducer(Token previous) {
        switch (previous.kind) {
            case K_ADD:
            case K_ALTER:
            case K_DROP:
            case K_MODIFY:
            case K_TO:
            case K_INDEX:
            case K_KEY:
            case K_REFERENCES:
            case K_DATABASE:
            case K_SCHEMA:
            case K_VIEW:
            case K_TRIGGER:
            case K_PARTITION:
                return true;
            default:
                return "AFTER".equalsIgnoreCase(previous.image);
        }
    }

    private static boolean isPostgreSqlNameIntroducer(Token previous) {
        switch (previous.kind) {
            case K_ADD:
            case K_ALTER:
            case K_DROP:
            case K_TO:
            case K_INDEX:
            case K_PARTITION:
            case K_SCHEMA:
            case K_SEQUENCE:
            case K_VIEW:
            case K_TRIGGER:
            case K_REFERENCES:
            case K_AUTHORIZATION:
                return true;
            default:
                return "INHERIT".equalsIgnoreCase(previous.image)
                        || "ATTRIBUTE".equalsIgnoreCase(previous.image);
        }
    }
}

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

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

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

    /**
     * MySQL 8.4's reserved keywords, as {@code INFORMATION_SCHEMA.KEYWORDS} lists them (RESERVED =
     * 1).
     */
    private static final Set<String> MYSQL_RESERVED_KEYWORDS = new HashSet<String>(Arrays.asList(
            "ACCESSIBLE", "ADD", "ALL", "ALTER", "ANALYZE", "AND", "AS", "ASC", "ASENSITIVE",
            "BEFORE", "BETWEEN", "BIGINT", "BINARY", "BLOB", "BOTH", "BY", "CALL", "CASCADE",
            "CASE", "CHANGE", "CHAR", "CHARACTER", "CHECK", "CLUSTERING", "COLLATE", "COLUMN",
            "CONDITION", "CONSTRAINT", "CONTINUE", "CONVERT", "CREATE", "CROSS", "CUME_DIST",
            "CURRENT_DATE", "CURRENT_TIME", "CURRENT_TIMESTAMP", "CURRENT_USER", "CURSOR",
            "DATABASE", "DATABASES", "DAY_HOUR", "DAY_MICROSECOND", "DAY_MINUTE", "DAY_SECOND",
            "DEC", "DECIMAL", "DECLARE", "DEFAULT", "DELAYED", "DELETE", "DENSE_RANK", "DESC",
            "DESCRIBE", "DETERMINISTIC", "DISTINCT", "DISTINCTROW", "DIV", "DOUBLE", "DROP", "DUAL",
            "EACH", "ELSE", "ELSEIF", "EMPTY", "ENCLOSED", "ESCAPED", "EXCEPT", "EXISTS", "EXIT",
            "EXPLAIN", "FALSE", "FETCH", "FIRST_VALUE", "FLOAT", "FLOAT4", "FLOAT8", "FOR", "FORCE",
            "FOREIGN", "FROM", "FULLTEXT", "FUNCTION", "GENERATED", "GET", "GRANT", "GROUP",
            "GROUPING", "GROUPS", "HAVING", "HIGH_PRIORITY", "HOUR_MICROSECOND", "HOUR_MINUTE",
            "HOUR_SECOND", "IF", "IGNORE", "IN", "INDEX", "INFILE", "INNER", "INOUT", "INSENSITIVE",
            "INSERT", "INT", "INT1", "INT2", "INT3", "INT4", "INT8", "INTEGER", "INTERSECT",
            "INTERVAL", "INTO", "IO_AFTER_GTIDS", "IO_BEFORE_GTIDS", "IS", "ITERATE", "JOIN",
            "JSON_TABLE", "KEY", "KEYS", "KILL", "LAG", "LAST_VALUE", "LATERAL", "LEAD", "LEADING",
            "LEAVE", "LEFT", "LIKE", "LIMIT", "LINEAR", "LINES", "LOAD", "LOCALTIME",
            "LOCALTIMESTAMP", "LOCK", "LONG", "LONGBLOB", "LONGTEXT", "LOOP", "LOW_PRIORITY",
            "MATCH", "MAXVALUE", "MEDIUMBLOB", "MEDIUMINT", "MEDIUMTEXT", "MIDDLEINT",
            "MINUTE_MICROSECOND", "MINUTE_SECOND", "MOD", "MODIFIES", "NATURAL", "NOT",
            "NO_WRITE_TO_BINLOG", "NTH_VALUE", "NTILE", "NULL", "NUMERIC", "OF", "ON", "OPTIMIZE",
            "OPTIMIZER_COSTS", "OPTION", "OPTIONALLY", "OR", "ORDER", "OUT", "OUTER", "OUTFILE",
            "OVER", "PARTITION", "PERCENT_RANK", "PERCONA_SEQUENCE_TABLE", "PRECISION", "PRIMARY",
            "PROCEDURE", "PURGE", "RANGE", "RANK", "READ", "READS", "READ_WRITE", "REAL",
            "RECURSIVE", "REFERENCES", "REGEXP", "RELEASE", "RENAME", "REPEAT", "REPLACE",
            "REQUIRE", "RESIGNAL", "RESTRICT", "RETURN", "REVOKE", "RIGHT", "RLIKE", "ROW", "ROWS",
            "ROW_NUMBER", "SCHEMA", "SCHEMAS", "SECOND_MICROSECOND", "SELECT", "SENSITIVE",
            "SEPARATOR", "SET", "SHOW", "SIGNAL", "SMALLINT", "SPATIAL", "SPECIFIC", "SQL",
            "SQLEXCEPTION", "SQLSTATE", "SQLWARNING", "SQL_BIG_RESULT", "SQL_CALC_FOUND_ROWS",
            "SQL_SMALL_RESULT", "SSL", "STARTING", "STORED", "STRAIGHT_JOIN", "SYSTEM", "TABLE",
            "TERMINATED", "THEN", "TINYBLOB", "TINYINT", "TINYTEXT", "TO", "TRAILING", "TRIGGER",
            "TRUE", "UNDO", "UNION", "UNIQUE", "UNLOCK", "UNSIGNED", "UPDATE", "USAGE", "USE",
            "USING", "UTC_DATE", "UTC_TIME", "UTC_TIMESTAMP", "VALUES", "VARBINARY", "VARCHAR",
            "VARCHARACTER", "VARYING", "VIRTUAL", "WHEN", "WHERE", "WHILE", "WINDOW", "WITH",
            "WRITE", "XOR", "YEAR_MONTH", "ZEROFILL"));

    /**
     * Keywords that {@code INFORMATION_SCHEMA.KEYWORDS} lists as non-reserved, but that MySQL 8.4
     * rejects as the name of a table, a column or an alias.
     */
    private static final Set<String> MYSQL_REJECTED_NAMES =
            new HashSet<String>(Arrays.asList("QUALIFY", "TABLESAMPLE"));

    /**
     * PostgreSQL 18's reserved keywords. Its grammar takes none of them as the name or the word
     * value of a utility option, except ANALYZE and ANALYSE as names.
     */
    private static final Set<String> POSTGRESQL_RESERVED_KEYWORDS =
            new HashSet<String>(Arrays.asList(
                    "ALL", "ANALYSE", "ANALYZE", "AND", "ANY", "ARRAY", "AS", "ASC", "ASYMMETRIC",
                    "BOTH",
                    "CASE", "CAST", "CHECK", "COLLATE", "COLUMN", "CONSTRAINT", "CREATE",
                    "CURRENT_CATALOG",
                    "CURRENT_DATE", "CURRENT_ROLE", "CURRENT_TIME", "CURRENT_TIMESTAMP",
                    "CURRENT_USER",
                    "DEFAULT", "DEFERRABLE", "DESC", "DISTINCT", "DO", "ELSE", "END", "EXCEPT",
                    "FALSE",
                    "FETCH", "FOR", "FOREIGN", "FROM", "GRANT", "GROUP", "HAVING", "IN",
                    "INITIALLY",
                    "INTERSECT", "INTO", "LATERAL", "LEADING", "LIMIT", "LOCALTIME",
                    "LOCALTIMESTAMP", "NOT",
                    "NULL", "OFFSET", "ON", "ONLY", "OR", "ORDER", "PLACING", "PRIMARY",
                    "REFERENCES",
                    "RETURNING", "SELECT", "SESSION_USER", "SOME", "SYMMETRIC", "SYSTEM_USER",
                    "TABLE", "THEN",
                    "TO", "TRAILING", "TRUE", "UNION", "UNIQUE", "USER", "USING", "VARIADIC",
                    "WHEN", "WHERE",
                    "WINDOW", "WITH"));

    /**
     * PostgreSQL 18's type and function name keywords. Like its reserved keywords, its grammar
     * takes none of them as a column identifier (ColId).
     */
    private static final Set<String> POSTGRESQL_TYPE_FUNC_NAME_KEYWORDS =
            new HashSet<String>(Arrays.asList(
                    "AUTHORIZATION", "BINARY", "COLLATION", "CONCURRENTLY", "CROSS",
                    "CURRENT_SCHEMA",
                    "FREEZE", "FULL", "ILIKE", "INNER", "IS", "ISNULL", "JOIN", "LEFT", "LIKE",
                    "NATURAL",
                    "NOTNULL", "OUTER", "OVERLAPS", "RIGHT", "SIMILAR", "TABLESAMPLE", "VERBOSE"));

    /**
     * PostgreSQL 18's column name keywords that are not a type name by themselves, so its grammar
     * takes none of them as the single word of a definition value. NONE is one more, but a
     * definition value takes it as the keyword it is.
     */
    private static final Set<String> POSTGRESQL_NON_TYPE_COL_NAME_KEYWORDS =
            new HashSet<String>(Arrays.asList(
                    "BETWEEN", "COALESCE", "EXISTS", "EXTRACT", "GREATEST", "GROUPING", "INOUT",
                    "JSON_ARRAY",
                    "JSON_ARRAYAGG", "JSON_EXISTS", "JSON_OBJECT", "JSON_OBJECTAGG", "JSON_QUERY",
                    "JSON_SCALAR", "JSON_SERIALIZE", "JSON_TABLE", "JSON_VALUE", "LEAST",
                    "MERGE_ACTION",
                    "NATIONAL", "NORMALIZE", "NULLIF", "OUT", "OVERLAY", "POSITION", "PRECISION",
                    "ROW",
                    "SETOF", "SUBSTRING", "TREAT", "TRIM", "VALUES", "XMLATTRIBUTES", "XMLCONCAT",
                    "XMLELEMENT", "XMLEXISTS", "XMLFOREST", "XMLNAMESPACES", "XMLPARSE", "XMLPI",
                    "XMLROOT",
                    "XMLSERIALIZE", "XMLTABLE"));

    /**
     * PostgreSQL 18's unreserved keywords and its column name keywords that are type names: the
     * keywords that are in none of the sets above.
     */
    private static final Set<String> POSTGRESQL_OTHER_KEYWORDS = new HashSet<String>(Arrays.asList(
            "ABORT", "ABSENT", "ABSOLUTE", "ACCESS", "ACTION", "ADD", "ADMIN", "AFTER",
            "AGGREGATE", "ALSO", "ALTER", "ALWAYS", "ASENSITIVE", "ASSERTION", "ASSIGNMENT",
            "AT", "ATOMIC", "ATTACH", "ATTRIBUTE", "BACKWARD", "BEFORE", "BEGIN", "BIGINT",
            "BIT", "BOOLEAN", "BREADTH", "BY", "CACHE", "CALL", "CALLED", "CASCADE", "CASCADED",
            "CATALOG", "CHAIN", "CHAR", "CHARACTER", "CHARACTERISTICS", "CHECKPOINT", "CLASS",
            "CLOSE", "CLUSTER", "COLUMNS", "COMMENT", "COMMENTS", "COMMIT", "COMMITTED",
            "COMPRESSION", "CONDITIONAL", "CONFIGURATION", "CONFLICT", "CONNECTION",
            "CONSTRAINTS", "CONTENT", "CONTINUE", "CONVERSION", "COPY", "COST", "CSV", "CUBE",
            "CURRENT", "CURSOR", "CYCLE", "DATA", "DATABASE", "DAY", "DEALLOCATE", "DEC",
            "DECIMAL", "DECLARE", "DEFAULTS", "DEFERRED", "DEFINER", "DELETE", "DELIMITER",
            "DELIMITERS", "DEPENDS", "DEPTH", "DETACH", "DICTIONARY", "DISABLE", "DISCARD",
            "DOCUMENT", "DOMAIN", "DOUBLE", "DROP", "EACH", "EMPTY", "ENABLE", "ENCODING",
            "ENCRYPTED", "ENFORCED", "ENUM", "ERROR", "ESCAPE", "EVENT", "EXCLUDE", "EXCLUDING",
            "EXCLUSIVE", "EXECUTE", "EXPLAIN", "EXPRESSION", "EXTENSION", "EXTERNAL", "FAMILY",
            "FILTER", "FINALIZE", "FIRST", "FLOAT", "FOLLOWING", "FORCE", "FORMAT", "FORWARD",
            "FUNCTION", "FUNCTIONS", "GENERATED", "GLOBAL", "GRANTED", "GROUPS", "HANDLER",
            "HEADER", "HOLD", "HOUR", "IDENTITY", "IF", "IMMEDIATE", "IMMUTABLE", "IMPLICIT",
            "IMPORT", "INCLUDE", "INCLUDING", "INCREMENT", "INDENT", "INDEX", "INDEXES",
            "INHERIT", "INHERITS", "INLINE", "INPUT", "INSENSITIVE", "INSERT", "INSTEAD", "INT",
            "INTEGER", "INTERVAL", "INVOKER", "ISOLATION", "JSON", "KEEP", "KEY", "KEYS",
            "LABEL", "LANGUAGE", "LARGE", "LAST", "LEAKPROOF", "LEVEL", "LISTEN", "LOAD",
            "LOCAL", "LOCATION", "LOCK", "LOCKED", "LOGGED", "MAPPING", "MATCH", "MATCHED",
            "MATERIALIZED", "MAXVALUE", "MERGE", "METHOD", "MINUTE", "MINVALUE", "MODE",
            "MONTH", "MOVE", "NAME", "NAMES", "NCHAR", "NESTED", "NEW", "NEXT", "NFC", "NFD",
            "NFKC", "NFKD", "NO", "NONE", "NORMALIZED", "NOTHING", "NOTIFY", "NOWAIT", "NULLS",
            "NUMERIC", "OBJECT", "OBJECTS", "OF", "OFF", "OIDS", "OLD", "OMIT", "OPERATOR",
            "OPTION", "OPTIONS", "ORDINALITY", "OTHERS", "OVER", "OVERRIDING", "OWNED", "OWNER",
            "PARALLEL", "PARAMETER", "PARSER", "PARTIAL", "PARTITION", "PASSING", "PASSWORD",
            "PATH", "PERIOD", "PLAN", "PLANS", "POLICY", "PRECEDING", "PREPARE", "PREPARED",
            "PRESERVE", "PRIOR", "PRIVILEGES", "PROCEDURAL", "PROCEDURE", "PROCEDURES",
            "PROGRAM", "PUBLICATION", "QUOTE", "QUOTES", "RANGE", "READ", "REAL", "REASSIGN",
            "RECURSIVE", "REF", "REFERENCING", "REFRESH", "REINDEX", "RELATIVE", "RELEASE",
            "RENAME", "REPEATABLE", "REPLACE", "REPLICA", "RESET", "RESTART", "RESTRICT",
            "RETURN", "RETURNS", "REVOKE", "ROLE", "ROLLBACK", "ROLLUP", "ROUTINE", "ROUTINES",
            "ROWS", "RULE", "SAVEPOINT", "SCALAR", "SCHEMA", "SCHEMAS", "SCROLL", "SEARCH",
            "SECOND", "SECURITY", "SEQUENCE", "SEQUENCES", "SERIALIZABLE", "SERVER", "SESSION",
            "SET", "SETS", "SHARE", "SHOW", "SIMPLE", "SKIP", "SMALLINT", "SNAPSHOT", "SOURCE",
            "SQL", "STABLE", "STANDALONE", "START", "STATEMENT", "STATISTICS", "STDIN",
            "STDOUT", "STORAGE", "STORED", "STRICT", "STRING", "STRIP", "SUBSCRIPTION",
            "SUPPORT", "SYSID", "SYSTEM", "TABLES", "TABLESPACE", "TARGET", "TEMP", "TEMPLATE",
            "TEMPORARY", "TEXT", "TIES", "TIME", "TIMESTAMP", "TRANSACTION", "TRANSFORM",
            "TRIGGER", "TRUNCATE", "TRUSTED", "TYPE", "TYPES", "UESCAPE", "UNBOUNDED",
            "UNCOMMITTED", "UNCONDITIONAL", "UNENCRYPTED", "UNKNOWN", "UNLISTEN", "UNLOGGED",
            "UNTIL", "UPDATE", "VACUUM", "VALID", "VALIDATE", "VALIDATOR", "VALUE", "VARCHAR",
            "VARYING", "VERSION", "VIEW", "VIEWS", "VIRTUAL", "VOLATILE", "WHITESPACE",
            "WITHIN", "WITHOUT", "WORK", "WRAPPER", "WRITE", "XML", "YEAR", "YES", "ZONE"));

    /** The token kinds of {@link #isReservedKeyword(int)}, computed once from the token names. */
    private static final boolean[] RESERVED_KEYWORDS = reservedKeywords();

    private NameKeywords() {}

    private static boolean[] reservedKeywords() {
        boolean[] reserved = new boolean[tokenImage.length];
        for (int kind = 0; kind < tokenImage.length; kind++) {
            reserved[kind] = tokenImage[kind].startsWith("<K_") && !isBaseName(kind)
                    && !isNonReserved(kind);
        }
        return reserved;
    }

    /**
     * Whether the token is a reserved keyword: a keyword token that is neither a name as it is nor
     * non-reserved. With some dialects the token manager reads such a token otherwise, and it
     * leaves every other token as it is.
     */
    static boolean isReservedKeyword(int kind) {
        return RESERVED_KEYWORDS[kind];
    }

    /**
     * Whether the token is a reserved keyword of one word, a token of {@code ReservedKeyword()}:
     * the reserved keywords other than the symbols ",", "@", "@V", "=>" and ":=" and SIMILAR TO.
     * {@code NameKeywordsTest} checks that {@code ReservedKeyword()} lists every reserved keyword.
     */
    static boolean isReservedWord(Token token) {
        if (!isReservedKeyword(token.kind) || token.image.isEmpty()
                || !Character.isLetter(token.image.charAt(0))) {
            return false;
        }
        for (int i = 1; i < token.image.length(); i++) {
            char c = token.image.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_') {
                return false;
            }
        }
        return true;
    }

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
     * have no PIVOT, MINUS, OUTPUT or SEMI JOIN, MySQL no ILIKE and, since 8.0, no SQL_CACHE, and
     * PostgreSQL neither XOR, QUALIFY nor MySQL's select modifiers. Without a dialect these
     * keywords stay reserved.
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

    /**
     * Whether the keyword is a name with MySQL or with PostgreSQL ({@link #isDialectName}), so that
     * the parser asks for the dialect only then.
     */
    static boolean isAnyDialectName(int kind) {
        return isMySqlName(kind) || isPostgreSqlName(kind);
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
            case K_SQL_CACHE:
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
     * Whether the dialect reads the reserved keyword, spelled as the word it is, as the name of a
     * schema object, where {@code ObjectName()} stands: one of {@link #isReservedName(int)} that
     * the dialect does not reserve. With PostgreSQL that is a column identifier (ColId) of
     * {@link #isPostgreSqlColId(String)}, and with MySQL a word of
     * {@link #isMySqlIdentifier(String)}.
     */
    static boolean isObjectName(String dialect, Token token) {
        if (!isReservedName(token.kind)) {
            return false;
        }
        int kind = token.kind;
        String word = keywordOf(kind);
        if (!word.equalsIgnoreCase(token.image)) {
            return false;
        }
        if (AbstractJSqlParser.Dialect.MYSQL.name().equals(dialect)) {
            return isMySqlIdentifier(word);
        }
        if (AbstractJSqlParser.Dialect.POSTGRESQL.name().equals(dialect)) {
            return isPostgreSqlColId(word);
        }
        return false;
    }

    /**
     * Whether the dialect reads the reserved keyword, spelled as the word it is, as the name of a
     * role where {@code RoleName()} stands, or of a function before "(", although it is no name of
     * an object: with PostgreSQL a type or function name keyword, which RoleSpec takes as a
     * NonReservedWord and func_name as a type_function_name.
     */
    static boolean isTypeFuncName(String dialect, Token token) {
        // the dialect first: the parser asks before every function name
        if (!AbstractJSqlParser.Dialect.POSTGRESQL.name().equals(dialect)
                || isNonReserved(token.kind)) {
            return false;
        }
        String word = keywordOf(token.kind);
        return POSTGRESQL_TYPE_FUNC_NAME_KEYWORDS.contains(word)
                && word.equalsIgnoreCase(token.image);
    }

    /** The word of a keyword token, from its name: K_ALL is ALL. */
    private static String keywordOf(int kind) {
        String image = tokenImage[kind];
        return image.startsWith("<K_") ? image.substring(3, image.length() - 1) : image;
    }

    /** Whether the word is a keyword of PostgreSQL 18, of any kind. A quoted identifier is none. */
    static boolean isPostgreSqlKeyword(String word) {
        String upper = word.toUpperCase(Locale.ROOT);
        return POSTGRESQL_RESERVED_KEYWORDS.contains(upper)
                || POSTGRESQL_TYPE_FUNC_NAME_KEYWORDS.contains(upper)
                || POSTGRESQL_NON_TYPE_COL_NAME_KEYWORDS.contains(upper)
                || POSTGRESQL_OTHER_KEYWORDS.contains(upper);
    }

    /** Whether PostgreSQL 18 reserves the word. */
    static boolean isPostgreSqlReserved(String word) {
        return POSTGRESQL_RESERVED_KEYWORDS.contains(word.toUpperCase(Locale.ROOT));
    }

    /**
     * Whether the word is a column name keyword of PostgreSQL 18 that is not a type name by itself.
     */
    static boolean isPostgreSqlNonTypeColName(String word) {
        return POSTGRESQL_NON_TYPE_COL_NAME_KEYWORDS.contains(word.toUpperCase(Locale.ROOT));
    }

    /**
     * Whether PostgreSQL 18 takes the word as a column identifier (ColId), the name of a table,
     * column and most other objects: neither a reserved nor a type or function name keyword.
     */
    static boolean isPostgreSqlColId(String word) {
        String upper = word.toUpperCase(Locale.ROOT);
        return !POSTGRESQL_RESERVED_KEYWORDS.contains(upper)
                && !POSTGRESQL_TYPE_FUNC_NAME_KEYWORDS.contains(upper);
    }

    /**
     * Whether MySQL 8.4 takes the word as an unquoted identifier: a word it does not reserve, other
     * than QUALIFY and TABLESAMPLE, which it rejects as names.
     */
    static boolean isMySqlIdentifier(String word) {
        String upper = word.toUpperCase(Locale.ROOT);
        return !MYSQL_RESERVED_KEYWORDS.contains(upper) && !MYSQL_REJECTED_NAMES.contains(upper);
    }

}

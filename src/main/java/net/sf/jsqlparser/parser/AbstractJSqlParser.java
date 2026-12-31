/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2020 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.parser;

import net.sf.jsqlparser.parser.feature.Feature;
import net.sf.jsqlparser.parser.feature.FeatureConfiguration;
import net.sf.jsqlparser.statement.update.UpdateConflictAlgorithm;
import net.sf.jsqlparser.statement.upsert.UpsertType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.List;
import java.util.Set;

public abstract class AbstractJSqlParser<P> {

    protected int jdbcParameterIndex = 0;
    protected boolean errorRecovery = false;
    protected List<ParseException> parseErrors = new ArrayList<>();

    public enum AdjacentStringLiterals {
        OFF, NEWLINE, WHITESPACE
    }

    public enum Dialect {
        ANSI_SQL(AdjacentStringLiterals.NEWLINE), ORACLE, MYSQL(AdjacentStringLiterals.OFF,
                Feature.allowBackslashEscapeCharacter,
                Feature.allowHashLineComments,
                Feature.allowDoubleQuotedStrings), MARIADB(AdjacentStringLiterals.OFF,
                        Feature.allowBackslashEscapeCharacter,
                        Feature.allowHashLineComments,
                        Feature.allowDoubleQuotedStrings), SQLSERVER(AdjacentStringLiterals.OFF,
                                Feature.allowSquareBracketQuotation), POSTGRESQL(
                                        AdjacentStringLiterals.NEWLINE,
                                        Feature.allowDollarQuotedStringTags,
                                        Feature.allowDigitSeparators), H2(
                                                Feature.allowDoubleSlashLineComments), EXASOL, BIGQUERY(
                                                        AdjacentStringLiterals.WHITESPACE,
                                                        Feature.allowDoubleQuotedStrings,
                                                        Feature.allowHashLineComments,
                                                        Feature.allowBackslashEscapeCharacter), DATABRICKS(
                                                                AdjacentStringLiterals.WHITESPACE,
                                                                Feature.allowDoubleQuotedStrings,
                                                                Feature.allowBackslashEscapeCharacter), SNOWFLAKE(
                                                                        Feature.allowBackslashEscapeCharacter,
                                                                        Feature.allowDoubleSlashLineComments), INFORMIX, SPANNER, DORIS, COCKROACHDB, TERADATA, SQLITE;

        private final Set<Feature> lexerFeatures;
        private final AdjacentStringLiterals adjacentStringLiterals;

        Dialect(AdjacentStringLiterals adjacentStringLiterals, Feature... lexerFeatures) {
            this.adjacentStringLiterals = adjacentStringLiterals;
            this.lexerFeatures = lexerFeatures.length == 0 ? EnumSet.noneOf(Feature.class)
                    : EnumSet.copyOf(Arrays.asList(lexerFeatures));
        }

        Dialect(Feature... lexerFeatures) {
            this(AdjacentStringLiterals.OFF, lexerFeatures);
        }

        /** Returns the immutable lexer defaults shared by this dialect preset. */
        public Set<Feature> getLexerFeatures() {
            return Collections.unmodifiableSet(lexerFeatures);
        }

        public AdjacentStringLiterals getAdjacentStringLiterals() {
            return adjacentStringLiterals;
        }
    }

    public P withSquareBracketQuotation() {
        return withFeature(Feature.allowSquareBracketQuotation, true);
    }

    public P withSquareBracketQuotation(boolean allowSquareBracketQuotation) {
        return withFeature(Feature.allowSquareBracketQuotation, allowSquareBracketQuotation);
    }

    public P withAllowComplexParsing() {
        return withFeature(Feature.allowComplexParsing, true);
    }

    public P withAllowComplexParsing(boolean allowComplexParsing) {
        return withFeature(Feature.allowComplexParsing, allowComplexParsing);
    }

    public P withComplexParsing() {
        return withFeature(Feature.allowComplexParsing, true);
    }

    public P withComplexParsing(boolean allowComplexParsing) {
        return withFeature(Feature.allowComplexParsing, allowComplexParsing);
    }

    public P withUnsupportedStatements() {
        return withFeature(Feature.allowUnsupportedStatements, true);
    }

    public P withUnsupportedStatements(boolean allowUnsupportedStatements) {
        return withFeature(Feature.allowUnsupportedStatements, allowUnsupportedStatements);
    }

    /** Enables GROUP BY ASC/DESC for MySQL versions before 8.0.13. Requires MYSQL dialect. */
    public P withLegacyMySqlGroupBy(boolean enabled) {
        return withFeature(Feature.allowLegacyMySqlGroupBy, enabled);
    }

    /**
     * Resolves MySQL executable comments against this server version (for example 90702 for 9.7.2).
     * Requires the MYSQL dialect, or MARIADB with the MariaDB version (for example 110402 for
     * 11.4.2). Rendered SQL reflects this version, without conditional wrappers. Without an
     * explicit version, conditional executable comments raise a lexical error.
     *
     * @param version major * 10000 + minor * 100 + patch, from 0 through 999999
     * @return this parser
     */
    public P withMySqlServerVersion(int version) {
        if (version < 0 || version > 999999) {
            throw new IllegalArgumentException("MySQL server version must be between 0 and 999999");
        }
        return withFeature(Feature.mySqlServerVersion, (long) version);
    }

    public P withTimeOut(long timeOutMillSeconds) {
        return withFeature(Feature.timeOut, timeOutMillSeconds);
    }

    /**
     * Applies this dialect's enabled lexer defaults to the current configuration. Existing options
     * remain set; apply explicit overrides after this call, or use a new parser for a fresh preset.
     */
    public P withDialect(Dialect dialect) {
        withFeature(Feature.dialect, dialect.name());
        if (dialect.getAdjacentStringLiterals() != AdjacentStringLiterals.OFF) {
            withAdjacentStringLiterals(dialect.getAdjacentStringLiterals());
        }
        for (Feature lexerFeature : dialect.getLexerFeatures()) {
            withFeature(lexerFeature, true);
        }
        return me();
    }

    public P withAdjacentStringLiterals() {
        return withAdjacentStringLiterals(AdjacentStringLiterals.NEWLINE);
    }

    public P withAdjacentStringLiterals(boolean adjacentStringLiterals) {
        return withAdjacentStringLiterals(
                adjacentStringLiterals ? AdjacentStringLiterals.NEWLINE
                        : AdjacentStringLiterals.OFF);
    }

    public P withAdjacentStringLiterals(AdjacentStringLiterals adjacentStringLiterals) {
        getConfiguration().setValue(Feature.adjacentStringLiterals, adjacentStringLiterals);
        return me();
    }

    public P withAllowedNestingDepth(int allowedNestingDepth) {
        return withFeature(Feature.allowedNestingDepth, allowedNestingDepth);
    }

    public P withMaxParseDepth(int maxParseDepth) {
        return withFeature(Feature.maxParseDepth, maxParseDepth);
    }

    public P withBackslashEscapeCharacter() {
        return withFeature(Feature.allowBackslashEscapeCharacter, true);
    }

    public P withBackslashEscapeCharacter(boolean allowBackslashEscapeCharacter) {
        return withFeature(Feature.allowBackslashEscapeCharacter, allowBackslashEscapeCharacter);
    }

    /**
     * Controls tagged dollar quotes; disabled by default, enabled by the PostgreSQL dialect preset.
     * False preserves dollar-containing identifier spellings.
     */
    public P withDollarQuotedStringTags(boolean allowDollarQuotedStringTags) {
        return withFeature(Feature.allowDollarQuotedStringTags, allowDollarQuotedStringTags);
    }

    public P withDoubleQuotedStrings() {
        return withFeature(Feature.allowDoubleQuotedStrings, true);
    }

    public P withDoubleQuotedStrings(boolean allowDoubleQuotedStrings) {
        return withFeature(Feature.allowDoubleQuotedStrings, allowDoubleQuotedStrings);
    }

    public P withHashLineComments() {
        return withFeature(Feature.allowHashLineComments, true);
    }

    public P withHashLineComments(boolean allowHashLineComments) {
        return withFeature(Feature.allowHashLineComments, allowHashLineComments);
    }

    public P withDoubleSlashLineComments() {
        return withFeature(Feature.allowDoubleSlashLineComments, true);
    }

    public P withDoubleSlashLineComments(boolean allowDoubleSlashLineComments) {
        return withFeature(Feature.allowDoubleSlashLineComments, allowDoubleSlashLineComments);
    }

    public P withBlankLinesAsSeparator(boolean allowBlankLinesAsStatementSeparator) {
        return withFeature(Feature.allowBlankLinesAsStatementSeparator,
                allowBlankLinesAsStatementSeparator);
    }

    public P withDigitSeparators() {
        return withFeature(Feature.allowDigitSeparators, true);
    }

    public P withDigitSeparators(boolean allowDigitSeparators) {
        return withFeature(Feature.allowDigitSeparators, allowDigitSeparators);
    }

    public P withUnparenthesizedSubSelects() {
        return withFeature(Feature.allowUnparenthesizedSubSelects, true);
    }

    public P withUnparenthesizedSubSelects(boolean allowUnparenthesizedSubSelects) {
        return withFeature(Feature.allowUnparenthesizedSubSelects, allowUnparenthesizedSubSelects);
    }

    public P withFeature(Feature f, boolean enabled) {
        getConfiguration().setValue(f, enabled);
        return me();
    }

    public P withFeature(Feature f, long value) {
        getConfiguration().setValue(f, value);
        return me();
    }

    public P withFeature(Feature f, String value) {
        getConfiguration().setValue(f, value);
        return me();
    }

    public abstract FeatureConfiguration getConfiguration();

    public FeatureConfiguration setValue(Feature feature, Object value) {
        return getConfiguration().setValue(feature, value);
    }

    public Object getValue(Feature feature) {
        return getConfiguration().getValue(feature);
    }

    public abstract P me();

    public boolean getAsBoolean(Feature f) {
        return getConfiguration().getAsBoolean(f);
    }

    public Long getAsLong(Feature f) {
        return getConfiguration().getAsLong(f);
    }

    public int getAsInt(Feature f) {
        return getConfiguration().getAsInt(f);
    }

    public Integer getAsInteger(Feature f) {
        return getConfiguration().getAsInteger(f);
    }

    /**
     * The INSERT OR conflict algorithms other than REPLACE are SQLite syntax.
     */
    protected UpsertType insertOrType(String algorithm) throws ParseException {
        if ("REPLACE".equalsIgnoreCase(algorithm)) {
            return UpsertType.INSERT_OR_REPLACE;
        }
        if (!Dialect.SQLITE.name().equals(getAsString(Feature.dialect))) {
            throw new ParseException("INSERT OR " + algorithm + " needs Dialect.SQLITE");
        }
        switch (algorithm.toUpperCase(Locale.ROOT)) {
            case "IGNORE":
                return UpsertType.INSERT_OR_IGNORE;
            case "ROLLBACK":
                return UpsertType.INSERT_OR_ROLLBACK;
            case "ABORT":
                return UpsertType.INSERT_OR_ABORT;
            case "FAIL":
                return UpsertType.INSERT_OR_FAIL;
            default:
                throw new ParseException("Expected ABORT, FAIL, IGNORE, REPLACE or ROLLBACK");
        }
    }

    protected UpdateConflictAlgorithm updateOrAlgorithm(String algorithm) throws ParseException {
        if (!Dialect.SQLITE.name().equals(getAsString(Feature.dialect))) {
            throw new ParseException("UPDATE OR " + algorithm + " needs Dialect.SQLITE");
        }
        for (UpdateConflictAlgorithm conflictAlgorithm : UpdateConflictAlgorithm.values()) {
            if (conflictAlgorithm.name().equalsIgnoreCase(algorithm)) {
                return conflictAlgorithm;
            }
        }
        throw new ParseException("Expected ABORT, FAIL, IGNORE, REPLACE or ROLLBACK");
    }

    public String getAsString(Feature f) {
        return getConfiguration().getAsString(f);
    }

    public void setErrorRecovery(boolean errorRecovery) {
        this.errorRecovery = errorRecovery;
    }

    public P withErrorRecovery() {
        this.errorRecovery = true;
        return me();
    }

    public P withErrorRecovery(boolean errorRecovery) {
        this.errorRecovery = errorRecovery;
        return me();
    }

    public List<ParseException> getParseErrors() {
        return parseErrors;
    }
}

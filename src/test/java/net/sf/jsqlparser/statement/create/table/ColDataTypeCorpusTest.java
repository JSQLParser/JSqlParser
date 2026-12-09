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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.AbstractJSqlParser.Dialect;
import net.sf.jsqlparser.parser.CCJSqlParser;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Pins the values {@link ColDataType} exposes for a corpus of type spellings, kept in
 * {@code type-corpus.tsv}. The MySQL and PostgreSQL rows hold every type spelling of MySQL 8.4 and
 * PostgreSQL 18 in a column definition, and the spelling each server reports for that column as a
 * type fragment, so that a change in how a type is read shows up as a changed row.
 *
 * <p>
 * The values of {@code getDataType()} and {@code getArgumentsStringList()} are those of the
 * releases before {@code getTypeName()} and {@code getTypeArguments()} were added.
 */
class ColDataTypeCorpusTest {

    static final String CORPUS = "type-corpus.tsv";

    static List<Arguments> rows() throws IOException {
        List<Arguments> rows = new ArrayList<>();
        try (InputStream input = Objects.requireNonNull(
                ColDataTypeCorpusTest.class.getResourceAsStream(CORPUS), CORPUS);
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(input, StandardCharsets.UTF_8))) {
            boolean header = true;
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("#") || line.isEmpty()) {
                    continue;
                }
                if (header) {
                    header = false;
                    continue;
                }
                String[] columns = line.split("\t", 4);
                rows.add(Arguments.of(columns[0], columns[1], columns[2], columns[3]));
            }
        }
        return rows;
    }

    @ParameterizedTest(name = "{0} {1} {2}")
    @MethodSource("rows")
    void readsTheTypeAsRecorded(String dialect, String source, String spelling,
            String expected) {
        assertEquals(expected, describe(dialect, source, spelling));
    }

    /**
     * The recorded values for one row: the type's values separated by tabs, or {@code error} when
     * the spelling does not parse.
     */
    static String describe(String dialect, String source, String spelling) {
        Consumer<CCJSqlParser> options =
                "-".equals(dialect) ? null : parser -> parser.withDialect(Dialect.valueOf(dialect));
        try {
            if ("fragment".equals(source)) {
                return describe(CCJSqlParserUtil.parseColDataType(spelling, options), null);
            }
            CreateTable table = (CreateTable) CCJSqlParserUtil
                    .parse("CREATE TABLE t (c " + spelling + ")", options);
            ColumnDefinition column = table.getColumnDefinitions().get(0);
            return describe(column.getColDataType(), column.getColumnSpecs());
        } catch (JSQLParserException | RuntimeException e) {
            return "error";
        }
    }

    private static String describe(ColDataType type, List<String> columnSpecs) {
        return Arrays.asList(type.getDataType(), type.getArgumentsStringList(),
                type.getTypeName(), type.getTypeArguments(), type.getPrecision(), type.getScale(),
                type.getTypeModifiers(),
                type.getSignedness(), type.isZerofill(), type.getArrayData(),
                type.isUsingArrayKeyword(), type.getCharacterSet(),
                type.getCharacterSetSyntax(), type.getIntervalQualifier(),
                type.getNationalCharacterType(), columnSpecs, type.toString())
                .stream()
                .map(value -> value == null ? "-" : value.toString())
                .collect(Collectors.joining("\t"));
    }
}

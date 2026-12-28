package net.porplenko.sqlite.query;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

public sealed interface Query {

    Pattern FUNC_CALL =
        Pattern.compile("\\b(\\w+)\\s*\\(\\s*(.+?)\\s*\\)", Pattern.CASE_INSENSITIVE);

    static Query parse(String rawQuery) {
        String[] queryParts =
            Arrays.stream(Query.cleanRawQuery(rawQuery).split("\\s+"))
                .toArray(String[]::new);
        if (queryParts.length < 4) { // min size query: SELECT * FROM table
            throw new IllegalArgumentException("The invalid raw query: %s".formatted(rawQuery));
        }

        if ("select".equals(queryParts[0]) && queryParts[1].startsWith("count(")) {
            return SelectCountQuery.from(queryParts);
        }
        throw new UnsupportedOperationException("Query %s does not support now.".formatted(rawQuery));
    }

    static String cleanRawQuery(String rawQuery) {
        String result;

        if (rawQuery.isEmpty()) {
            throw new IllegalArgumentException("The invalid raw query: %s".formatted(rawQuery));
        }

        result = rawQuery.strip();
        if (result.isEmpty()) {
            throw new IllegalArgumentException("The invalid raw query: %s".formatted(rawQuery));
        }

        while (result.endsWith(";")) {
            result = result.substring(0, result.length() - 1);
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("The invalid raw query: %s".formatted(rawQuery));
        }
        result = FUNC_CALL.matcher(result).replaceAll("$1($2)");
        return result.toLowerCase(Locale.ROOT);
    }

    record SelectCountQuery(String table) implements Query {
        static SelectCountQuery from(String[] queryParts) {
            if (queryParts.length < 4) {
                throw new IllegalArgumentException(
                    "Invalid query. The query is too short.");
            }

            if (queryParts.length > 4) {
                throw new UnsupportedOperationException(
                    "Invalid query. Currently implementation supports only `SELECT COUNT(*) FROM <name> [;]` pattern.");
            }

            if (!queryParts[1].equals("count(*)")) {
                throw new UnsupportedOperationException(
                    "Invalid query. Only the `count(*)` is supported.");
            }
            return new SelectCountQuery(queryParts[3]);
        }

    }
}

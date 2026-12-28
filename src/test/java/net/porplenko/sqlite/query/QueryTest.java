package net.porplenko.sqlite.query;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QueryTest {

    static Stream<Arguments> providerCountSelectQueries() {
        return Stream.of(
            Arguments.of("select count(*) from table;"),
            Arguments.of("select count(    *) from table;"),
            Arguments.of("select count(*     ) from table;"),
            Arguments.of("select count(     *     ) from table;"),
            Arguments.of("select count(*) from table;"),
            Arguments.of("select count(*)       from table;"),
            Arguments.of("select        count(*)       from table;"),
            Arguments.of("select        count(*)       from         table;"),
            Arguments.of("select count(*) from table;;;;;"),
            Arguments.of("select count(*) from table"),
            Arguments.of("     select count(*) from table"),
            Arguments.of("select count(*) from table      "),
            Arguments.of("SELECT count(*) FROM table"),
            Arguments.of("SELECT COUNT(*) FROM TABLE"),
            Arguments.of("SeleCT COUNT(*) FroM TABLE")
        );
    }

    static Stream<Arguments> providerInvalidSelectQueries() {
        return Stream.of(
            Arguments.of("    "),
            Arguments.of(""),
            Arguments.of("SELECT"),
            Arguments.of("SELECT *"),
            Arguments.of("SELECT * FROM"),
            Arguments.of("SELECT FROM table")
        );
    }

    static Stream<Arguments> providerUnsupportedQueries() {
        return Stream.of(
            Arguments.of("SELECT * FROM table"),
            Arguments.of("SELECT * FROM table WHERE a=*"),
            Arguments.of("SELECT * FROM table WHERE a=* LIMIT 10"),
            Arguments.of("SELECT * FROM table WHERE a=1 LIMIT 10 ORDER BY a DESC"),
            Arguments.of("UPDATE table SET a=2")
//            Arguments.of("TRUNCATE table;"),
//            Arguments.of("DELETE FROM table"),
//            Arguments.of("DELETE FROM table WHERE a=1")
        );
    }

    static Stream<Arguments> providerInvalidSelectCountQueriesSmall() {
        return Stream.of(
            Arguments.of((Object) new String[] {}),
            Arguments.of((Object) new String[] {""}),
            Arguments.of((Object) new String[] {"select"}),
            Arguments.of((Object) new String[] {"select", "count(*)"}),
            Arguments.of((Object) new String[] {"select", "count(*)", "from"})
        );
    }

    static Stream<Arguments> providerBuildSelectCountQueryFromInvalidCountFunc() {
        return Stream.of(
            Arguments.of((Object) new String[] {"select", "count(1)", "from", "table"}),
            Arguments.of((Object) new String[] {"select", "count(name)", "from", "table"})
        );
    }

    static Stream<Arguments> providerCleanRawQuerySuccess() {
        return Stream.of(
            Arguments.of("SELECT * FROM table", "select * from table"),
            Arguments.of("SELECT * from table", "select * from table"),
            Arguments.of("select * from table", "select * from table"),
            Arguments.of("select * from table;", "select * from table"),
            Arguments.of("select * from table;;;;;;;", "select * from table"),
            Arguments.of("select COUNT(*) from table", "select count(*) from table"),
            Arguments.of("select count(    *) from table", "select count(*) from table"),
            Arguments.of("select count(    *    ) from table", "select count(*) from table"),
            Arguments.of("select count(*    ) from table", "select count(*) from table")
        );
    }

    static Stream<Arguments> providerCleanRawQueryFailureEmpty() {
        return Stream.of(
            Arguments.of(""),
            Arguments.of(" "),
            Arguments.of("       "),
            Arguments.of("  "),
            Arguments.of("\n"),
            Arguments.of(";")
        );
    }

    @ParameterizedTest
    @MethodSource("providerCountSelectQueries")
    void parseSuccess(String rawQuery) {
        Query q = Query.parse(rawQuery);
        assertThat(q).isInstanceOf(Query.SelectCountQuery.class);
    }

    @ParameterizedTest
    @MethodSource("providerInvalidSelectQueries")
    void parseFailureInvalidQuery(String rawQuery) {
        assertThatThrownBy(() -> Query.parse(rawQuery))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("The invalid raw query:");
    }

    @MethodSource("providerUnsupportedQueries")
    @ParameterizedTest
    void parseFailureUnsupported(String rawQuery) {
        assertThatThrownBy(() -> Query.parse(rawQuery))
            .isInstanceOf(UnsupportedOperationException.class)
            .hasMessageContaining("does not support now");
    }

    @MethodSource("providerCleanRawQuerySuccess")
    @ParameterizedTest
    void cleanRawQuerySuccess(String raw, String expected) {
        assertThat(Query.cleanRawQuery(raw)).isEqualTo(expected);
    }

    @MethodSource("providerCleanRawQueryFailureEmpty")
    @ParameterizedTest
    void cleanRawQueryFailureEmpty(String rawQuery) {
        assertThatThrownBy(() -> Query.cleanRawQuery(rawQuery))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("The invalid raw query:");
    }


    @Test
    void buildSelectCountQueryFromSuccess() {
        String[] queryParts = new String[] {"select", "count(*)", "from", "apples"};
        Query.SelectCountQuery query = Query.SelectCountQuery.from(queryParts);
        assertThat(query).isInstanceOf(Query.SelectCountQuery.class);
        assertThat(query.table()).isEqualTo("apples");
    }

    @MethodSource("providerInvalidSelectCountQueriesSmall")
    @ParameterizedTest
    void buildSelectCountQueryFromFailureLessParts(String[] queryParts) {
        assertThatThrownBy(() -> Query.SelectCountQuery.from(queryParts))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid query. The query is too short.");
    }

    @Test
    void buildSelectCountQueryFromInvalidNumberPartsLarge() {
        String[] queryParts = new String[] {"select", "count(*)", "from", "table", "where", "a=1"};
        assertThatThrownBy(() -> Query.SelectCountQuery.from(queryParts))
            .isInstanceOf(UnsupportedOperationException.class)
            .hasMessageContaining(
                "Invalid query. Currently implementation supports only `SELECT COUNT(*) FROM <name> [;]` pattern.");
    }

    @MethodSource("providerBuildSelectCountQueryFromInvalidCountFunc")
    @ParameterizedTest
    void buildSelectCountQueryFromInvalidCountFunc(String[] queryParts) {
        assertThatThrownBy(() -> Query.SelectCountQuery.from(queryParts))
            .isInstanceOf(UnsupportedOperationException.class)
            .hasMessageContaining("Invalid query. Only the `count(*)` is supported.");
    }
}

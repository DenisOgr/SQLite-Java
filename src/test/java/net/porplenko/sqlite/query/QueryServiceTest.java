package net.porplenko.sqlite.query;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.porplenko.sqlite.common.exceptions.InvalidTableException;
import net.porplenko.sqlite.io.FilePager;
import net.porplenko.sqlite.io.Pager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QueryServiceTest {
    private Pager pager;

    static Path resource(String fileInResource) throws URISyntaxException {
        URL url = FilePager.class.getResource(fileInResource);
        assertThat(url).isNotNull();
        return Path.of(url.toURI());
    }

    static Stream<Arguments> providerSelectCountSuccess() {
        return Stream.of(
            Arguments.of("select count(*) from sqlite_sequence", 2),
            Arguments.of("select count(*) from oranges", 6),
            Arguments.of("select count(*) from apples", 4),
            Arguments.of("SELECT COUNT(*) FROM APPLES", 4),
            Arguments.of("select count(*) from apples;", 4),
            Arguments.of("select count(*) from apples;;;;;", 4)
        );
    }

    @BeforeEach
    void setUp() throws URISyntaxException, IOException {
        pager = FilePager.open(resource("/sample-dbs/sample.db"));
    }

    @AfterEach
    void tearDown() throws IOException {
        if (pager != null) {
            pager.close();
        }
    }

    @MethodSource("providerSelectCountSuccess")
    @ParameterizedTest
    void selectCountSuccess(String rawQuery, int cn) {
        QueryService queryService = new QueryService(pager);
        assertThat(queryService.selectCount((Query.SelectCountQuery) Query.parse(rawQuery))).isEqualTo(cn);
    }

    @Test
    void selectCountFailureNoTable() {
        QueryService queryService = new QueryService(pager);
        Query query = Query.parse("select count(*) from nope");
        assertThatThrownBy(() -> queryService.selectCount((Query.SelectCountQuery) query)).isInstanceOf(
            InvalidTableException.class).hasMessageContaining("no such table: nope");
    }

    @Test
    void selectCountFailureUnsupported() throws URISyntaxException, IOException {
        pager = FilePager.open(resource("/sample-dbs/superheroes.db"));
        QueryService queryService = new QueryService(pager);
        Query query = Query.parse("select count(*) from superheroes");
        assertThatThrownBy(() -> queryService.selectCount((Query.SelectCountQuery) query)).isInstanceOf(
            UnsupportedOperationException.class).hasMessageContaining(
            "The page type is not leaf table. Current implementation can work only with  leaf table page type.");
    }

    @Test
    void selectCountSuccessEmptyTable() throws URISyntaxException, IOException {
        pager = FilePager.open(resource("/sample-dbs/empty_db.db"));
        QueryService queryService = new QueryService(pager);
        Query query = Query.parse("select count(*) from no_rows_table");
        assertThat(queryService.selectCount((Query.SelectCountQuery) query)).isEqualTo(0L);
    }
}

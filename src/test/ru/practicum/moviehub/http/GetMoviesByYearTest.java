package ru.practicum.moviehub.http;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.practicum.moviehub.model.Movie;

import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("GET /movies?year=YYYY")
public class GetMoviesByYearTest extends BaseMoviesApiTest {

    @Test
    @DisplayName("возвращает фильмы указанного года")
    void getMoviesByYear_returnsOnlyMoviesOfThatYear() throws Exception {
        Movie brother = addMovie("Брат", 1997);
        addMovie("The Matrix", 1999);
        Movie titanic = addMovie("Титаник", 1997);

        HttpResponse<String> response = get("/movies?year=1997");

        assertAll(
                () -> assertEquals(200, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(List.of(brother, titanic), parseMovies(response)));
    }

    @ParameterizedTest(name = "year = {0}")
    @ValueSource(ints = {2000, 1500})
    @DisplayName("возвращает пустой список, если фильмов с таким годом нет")
    void getMoviesByYear_whenNoMatches_returnsEmptyArray(int year) throws Exception {
        addMovie("Брат", 1997);

        HttpResponse<String> response = get("/movies?year=" + year);

        assertAll(
                () -> assertEquals(200, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(List.of(), parseMovies(response)));
    }

    @ParameterizedTest(name = "запрос: /movies?{0}")
    @ValueSource(strings = {"year=abc", "year=", "year", "year=19.97", "year=1997abc"})
    @DisplayName("возвращает ошибку, если параметр year не число")
    void getMoviesByYear_whenYearNotNumber_returnsBadRequest(String query) throws Exception {
        HttpResponse<String> response = get("/movies?" + query);

        assertAll(
                () -> assertEquals(400, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Некорректный параметр запроса — 'year'"), parseError(response)));
    }

    @Test
    @DisplayName("игнорирует посторонние параметры запроса")
    void getMovies_ignoresUnknownQueryParams() throws Exception {
        Movie brother = addMovie("Брат", 1997);
        Movie matrix = addMovie("The Matrix", 1999);

        HttpResponse<String> withoutYear = get("/movies?sort=title");
        HttpResponse<String> withYear = get("/movies?sort=title&year=1999");

        assertAll(
                () -> assertEquals(List.of(brother, matrix), parseMovies(withoutYear)),
                () -> assertEquals(List.of(matrix), parseMovies(withYear)));
    }
}

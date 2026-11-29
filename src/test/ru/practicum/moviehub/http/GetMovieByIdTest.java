package ru.practicum.moviehub.http;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.practicum.moviehub.model.Movie;

import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("GET /movies/{id}")
public class GetMovieByIdTest extends BaseMoviesApiTest {

    @Test
    @DisplayName("возвращает фильм по существующему id")
    void getMovieById_whenExists_returnsMovie() throws Exception {
        addMovie("Брат", 1997);
        Movie matrix = addMovie("The Matrix", 1999);

        HttpResponse<String> response = get("/movies/" + matrix.id());

        assertAll(
                () -> assertEquals(200, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(matrix, parseMovie(response)));
    }

    @Test
    @DisplayName("возвращает ошибку, если фильм не найден")
    void getMovieById_whenNotFound_returnsNotFound() throws Exception {
        Movie movie = addMovie("Брат", 1997);

        HttpResponse<String> response = get("/movies/" + (movie.id() + 1));

        assertAll(
                () -> assertEquals(404, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Фильм не найден"), parseError(response)));
    }

    @ParameterizedTest(name = "id = {0}")
    @ValueSource(strings = {"abc", "1.5", "1a", "99999999999999999999"})
    @DisplayName("возвращает ошибку, если id не число")
    void getMovieById_whenIdNotNumber_returnsBadRequest(String id) throws Exception {
        HttpResponse<String> response = get("/movies/" + id);

        assertAll(
                () -> assertEquals(400, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Некорректный ID"), parseError(response)));
    }
}

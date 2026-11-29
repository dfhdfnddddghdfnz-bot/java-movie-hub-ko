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

@DisplayName("DELETE /movies/{id}")
public class DeleteMovieTest extends BaseMoviesApiTest {

    @Test
    @DisplayName("удаляет фильм по существующему id, остальные фильмы остаются")
    void deleteMovie_whenExists_returnsNoContentAndRemovesMovie() throws Exception {
        Movie brother = addMovie("Брат", 1997);
        Movie matrix = addMovie("The Matrix", 1999);

        HttpResponse<String> response = delete("/movies/" + brother.id());

        assertAll(
                () -> assertEquals(204, response.statusCode()),
                () -> assertEquals("", response.body()),
                () -> assertEquals(404, get("/movies/" + brother.id()).statusCode(), "удалённый фильм не находится"),
                () -> assertEquals(List.of(matrix), storedMovies()));
    }

    @Test
    @DisplayName("возвращает ошибку, если фильм не найден, в том числе при повторном удалении")
    void deleteMovie_whenNotFound_returnsNotFound() throws Exception {
        Movie movie = addMovie("Брат", 1997);
        delete("/movies/" + movie.id());

        HttpResponse<String> response = delete("/movies/" + movie.id());

        assertAll(
                () -> assertEquals(404, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Фильм не найден"), parseError(response)));
    }

    @ParameterizedTest(name = "id = {0}")
    @ValueSource(strings = {"abc", "1.5"})
    @DisplayName("возвращает ошибку, если id не число")
    void deleteMovie_whenIdNotNumber_returnsBadRequest(String id) throws Exception {
        HttpResponse<String> response = delete("/movies/" + id);

        assertAll(
                () -> assertEquals(400, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Некорректный ID"), parseError(response)));
    }
}

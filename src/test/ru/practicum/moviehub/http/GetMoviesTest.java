package ru.practicum.moviehub.http;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.practicum.moviehub.model.Movie;

import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("GET /movies")
public class GetMoviesTest extends BaseMoviesApiTest {

    @Test
    @DisplayName("возвращает пустой массив, если фильмов нет")
    void getMovies_whenEmpty_returnsEmptyArray() throws Exception {
        HttpResponse<String> response = get("/movies");

        assertAll(
                () -> assertEquals(200, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(List.of(), parseMovies(response)));
    }

    @Test
    @DisplayName("возвращает список с ранее добавленными фильмами в порядке добавления")
    void getMovies_whenMoviesAdded_returnsThem() throws Exception {
        Movie first = addMovie("Брат", 1997);
        Movie second = addMovie("The Matrix", 1999);

        HttpResponse<String> response = get("/movies");

        assertAll(
                () -> assertEquals(200, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(List.of(first, second), parseMovies(response)));
    }
}

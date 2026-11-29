package ru.practicum.moviehub.http;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Общие правила")
public class CommonRulesTest extends BaseMoviesApiTest {

    @ParameterizedTest(name = "{0} {1} -> Allow: {2}")
    @CsvSource({
        "PUT,     /movies,     'GET, POST'",
        "PATCH,   /movies,     'GET, POST'",
        "DELETE,  /movies,     'GET, POST'",
        "OPTIONS, /movies,     'GET, POST'",
        "POST,    /movies/1,   'GET, DELETE'",
        "PUT,     /movies/1,   'GET, DELETE'",
        "PATCH,   /movies/abc, 'GET, DELETE'"
    })
    @DisplayName("при неподдерживаемом HTTP-методе возвращается 405 и заголовок Allow")
    void unsupportedMethod_returnsMethodNotAllowed(String method, String path, String allow) throws Exception {
        HttpResponse<String> response = send(method, path);

        assertAll(
                () -> assertEquals(405, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Метод не поддерживается"), parseError(response)),
                () -> assertEquals(allow, header(response, "Allow")));
    }

    @Test
    @DisplayName("HEAD тоже не поддерживается: 405 без тела")
    void headRequest_returnsMethodNotAllowedWithoutBody() throws Exception {
        HttpResponse<String> response = send("HEAD", "/movies");

        assertAll(
                () -> assertEquals(405, response.statusCode()),
                () -> assertEquals("GET, POST", header(response, "Allow")),
                () -> assertEquals("", response.body()));
    }

    @ParameterizedTest(name = "GET {0}")
    @ValueSource(strings = {"/moviesX", "/movies/", "/movies/1/2", "/", "/films"})
    @DisplayName("на неизвестный путь возвращается 404 в формате JSON")
    void unknownPath_returnsNotFound(String path) throws Exception {
        HttpResponse<String> response = get(path);

        assertAll(
                () -> assertEquals(404, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Ресурс не найден"), parseError(response)));
    }

    @Test
    @DisplayName("тело ответа — читаемый UTF-8: кириллица и спецсимволы не экранируются")
    void responseBody_isPlainUtf8() throws Exception {
        String title = "Брат <2> & 'Сёстры'";

        HttpResponse<String> created = postMovie(movieJson(title, 2000), REQUEST_CONTENT_TYPE);
        HttpResponse<String> error = get("/movies?year=abc");

        assertAll(
                () -> assertTrue(created.body().contains("\"title\":\"" + title + "\""), created.body()),
                () -> assertTrue(error.body().contains("'year'"), error.body()));
    }
}

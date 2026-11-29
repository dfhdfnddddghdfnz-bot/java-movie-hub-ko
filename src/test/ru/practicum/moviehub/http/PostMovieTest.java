package ru.practicum.moviehub.http;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.practicum.moviehub.model.Movie;

import java.net.http.HttpResponse;
import java.time.Year;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("POST /movies")
public class PostMovieTest extends BaseMoviesApiTest {
    private static final int MIN_YEAR = 1888;
    private static final int MAX_YEAR = Year.now(ZoneId.systemDefault()).getValue() + 1;
    private static final String YEAR_RANGE_ERROR = "год должен быть между " + MIN_YEAR + " и " + MAX_YEAR;
    private static final String EMPTY_TITLE_ERROR = "название не должно быть пустым";

    @Test
    @DisplayName("добавляет фильм при корректных данных и возвращает его с присвоенным id")
    void postMovie_whenValid_returnsCreatedMovie() throws Exception {
        HttpResponse<String> response = postMovie(movieJson("Брат", 1997), REQUEST_CONTENT_TYPE);

        Movie created = parseMovie(response);
        assertAll(
                () -> assertEquals(201, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertTrue(created.id() > 0, "фильму присвоен положительный id"),
                () -> assertEquals(new Movie(created.id(), "Брат", 1997), created),
                () -> assertEquals(List.of(created), storedMovies()));
    }

    @Test
    @DisplayName("присваивает каждому фильму свой id и игнорирует id из тела запроса")
    void postMovie_assignsOwnUniqueIds() throws Exception {
        String bodyWithId = "{\"id\": 999, \"title\": \"Брат 2\", \"year\": 2000}";

        Movie first = parseMovie(postMovie(bodyWithId, REQUEST_CONTENT_TYPE));
        Movie second = parseMovie(postMovie(bodyWithId, REQUEST_CONTENT_TYPE));

        assertAll(
                () -> assertNotEquals(999, first.id()),
                () -> assertNotEquals(first.id(), second.id()));
    }

    @Test
    @DisplayName("принимает название ровно из 100 символов")
    void postMovie_whenTitleHasMaxLength_returnsCreated() throws Exception {
        String title = "я".repeat(100);

        HttpResponse<String> response = postMovie(movieJson(title, 2000), REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(201, response.statusCode()),
                () -> assertEquals(title, parseMovie(response).title()));
    }

    @ParameterizedTest(name = "год {0}")
    @MethodSource("boundaryValidYears")
    @DisplayName("принимает граничные значения года")
    void postMovie_whenYearOnBoundary_returnsCreated(int year) throws Exception {
        HttpResponse<String> response = postMovie(movieJson("Фильм", year), REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(201, response.statusCode()),
                () -> assertEquals(year, parseMovie(response).year()));
    }

    static IntStream boundaryValidYears() {
        return IntStream.of(MIN_YEAR, MAX_YEAR);
    }

    @ParameterizedTest(name = "title = \"{0}\"")
    @ValueSource(strings = {"", " ", "   \t "})
    @DisplayName("возвращает ошибку при пустом title")
    void postMovie_whenTitleBlank_returnsValidationError(String title) throws Exception {
        HttpResponse<String> response = postMovie(movieJson(title, 2000), REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(422, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(validationError(EMPTY_TITLE_ERROR), parseError(response)));
    }

    @Test
    @DisplayName("возвращает ошибку, если title не передан")
    void postMovie_whenTitleMissing_returnsValidationError() throws Exception {
        HttpResponse<String> response = postMovie("{\"year\": 2000}", REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(422, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(validationError(EMPTY_TITLE_ERROR), parseError(response)));
    }

    @Test
    @DisplayName("возвращает ошибку при слишком длинном title (> 100 символов)")
    void postMovie_whenTitleTooLong_returnsValidationError() throws Exception {
        HttpResponse<String> response = postMovie(movieJson("я".repeat(101), 2000), REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(422, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(validationError("название не должно превышать 100 символов"),
                        parseError(response)));
    }

    @ParameterizedTest(name = "год {0}")
    @MethodSource("invalidYears")
    @DisplayName("возвращает ошибку при year меньше 1888 или больше текущего года + 1")
    void postMovie_whenYearOutOfRange_returnsValidationError(int year) throws Exception {
        HttpResponse<String> response = postMovie(movieJson("Фильм", year), REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(422, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(validationError(YEAR_RANGE_ERROR), parseError(response)));
    }

    static IntStream invalidYears() {
        return IntStream.of(MIN_YEAR - 1, MAX_YEAR + 1, 0, -2000);
    }

    @Test
    @DisplayName("возвращает ошибку, если year не передан")
    void postMovie_whenYearMissing_returnsValidationError() throws Exception {
        HttpResponse<String> response = postMovie("{\"title\": \"Фильм\"}", REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(422, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(validationError("год должен быть указан"), parseError(response)));
    }

    @Test
    @DisplayName("возвращает все ошибки валидации сразу и не сохраняет фильм")
    void postMovie_whenSeveralFieldsInvalid_returnsAllErrorsAndDoesNotSave() throws Exception {
        HttpResponse<String> response = postMovie(movieJson("", MIN_YEAR - 1), REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(422, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(validationError(EMPTY_TITLE_ERROR, YEAR_RANGE_ERROR), parseError(response)),
                () -> assertEquals(List.of(), storedMovies(), "невалидный фильм не должен сохраниться"));
    }

    @ParameterizedTest(name = "Content-Type: {0}")
    @ValueSource(strings = {"application/json; charset=UTF-8", "application/json;charset=utf-8", "APPLICATION/JSON"})
    @DisplayName("принимает application/json независимо от регистра и параметра charset")
    void postMovie_whenJsonContentTypeVariant_returnsCreated(String contentType) throws Exception {
        HttpResponse<String> response = postMovie(movieJson("Брат", 1997), contentType);

        assertAll(
                () -> assertEquals(201, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)));
    }

    @ParameterizedTest(name = "Content-Type: {0}")
    @NullSource
    @ValueSource(strings = {"text/plain", "application/xml", "application/jsonp"})
    @DisplayName("возвращает ошибку при неправильном или отсутствующем Content-Type")
    void postMovie_whenContentTypeNotJson_returnsUnsupportedMediaType(String contentType) throws Exception {
        HttpResponse<String> response = postMovie(movieJson("Брат", 1997), contentType);

        assertAll(
                () -> assertEquals(415, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Неподдерживаемый Content-Type"), parseError(response)),
                () -> assertEquals(List.of(), storedMovies(), "фильм не должен сохраниться"));
    }

    @ParameterizedTest(name = "тело: {0}")
    @ValueSource(strings = {
        "{\"title\": \"Брат\", \"year\": ",
        "это не JSON",
        "",
        "null",
        "[]",
        "42",
        "{\"title\": \"Брат\", \"year\": 1997} лишнее",
        "{\"title\": \"Брат\", \"year\": \"девяносто седьмой\"}",
        "{\"title\": \"Брат\", \"year\": 1997.5}"
    })
    @DisplayName("возвращает ошибку при некорректном JSON")
    void postMovie_whenBodyIsNotValidJson_returnsBadRequest(String body) throws Exception {
        HttpResponse<String> response = postMovie(body, REQUEST_CONTENT_TYPE);

        assertAll(
                () -> assertEquals(400, response.statusCode()),
                () -> assertEquals(JSON_CONTENT_TYPE, contentType(response)),
                () -> assertEquals(error("Некорректный JSON"), parseError(response)),
                () -> assertEquals(List.of(), storedMovies(), "фильм не должен сохраниться"));
    }
}
